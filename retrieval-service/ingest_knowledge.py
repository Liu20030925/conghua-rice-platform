"""从化香米知识科普平台 - 知识库批量摄入脚本

将 knowledge/ 目录下的 Markdown 文档切片、写入 kb_document/kb_chunk 表，
调用 DashScope text-embedding-v4 生成向量，重建 FAISS 索引数据（vectors.npz）。

用法：
  .venv/Scripts/python.exe ingest_knowledge.py            # 全量摄入 knowledge/ 下文档
  .venv/Scripts/python.exe ingest_knowledge.py --reembed  # 仅对库中已有切片重新向量化

与后端口径一致性：
  切片逻辑与 backend TextChunker.chunk(text, 400, 120) 完全一致；
  向量模型 text-embedding-v4（1024 维），与检索服务 EMBEDDING_DIM=1024 匹配。
"""
import json
import os
import re
import sys
import glob
import datetime

import pymysql
import requests
import numpy as np

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
KNOWLEDGE_DIR = os.path.join(BASE_DIR, "knowledge")
INDEX_DIR = os.path.join(BASE_DIR, "faiss_index")
VECTORS_FILE = os.path.join(INDEX_DIR, "vectors.json")  # 旧格式,仅 npz 缺失时回退读取
VECTORS_NPZ = os.path.join(INDEX_DIR, "vectors.npz")
INDEX_FILE = os.path.join(INDEX_DIR, "index.faiss")

DB_PASSWORD = os.getenv("DB_PASSWORD")
if not DB_PASSWORD:
    raise SystemExit("DB_PASSWORD 未配置：请先设置环境变量，勿把数据库口令写进脚本")
DB_CONF = dict(host="127.0.0.1", port=3306, user="root",
               password=DB_PASSWORD,
               database="conghua_rice", charset="utf8mb4",
               connect_timeout=10, read_timeout=30, write_timeout=30)

# 与 application-local.yml 保持一致；优先读环境变量
LLM_BASE_URL = os.getenv("LLM_BASE_URL", "https://dashscope.aliyuncs.com/compatible-mode/v1")
EMBED_MODEL = os.getenv("EMBEDDING_MODEL", "text-embedding-v4")

MAX_LEN = 400
OVERLAP = 120

DEFAULT_SOURCE_UNIT = "从化区农业农村局"
DEFAULT_SOURCE_URL = "https://www.conghua.gov.cn/"
DEFAULT_USAGE_SCOPE = "仅站内科普引用与AI问答溯源"

SOURCES = {
    "01": ("从化区农业农村局", "https://www.conghua.gov.cn/", "2025-09-01"),
    "02": ("广州市从化区人民政府门户网站", "https://www.conghua.gov.cn/", "2025-08-15"),
    "03": ("从化区丝苗米现代农业产业园", "https://www.conghua.gov.cn/", "2025-10-10"),
    "04": ("广东省农业技术推广中心", "https://www.gdagri.gov.cn/", "2025-03-20"),
    "05": ("从化区丝苗米现代农业产业园", "https://www.conghua.gov.cn/", "2025-07-05"),
    "06": ("从化区农业农村局", "https://www.conghua.gov.cn/", "2025-11-02"),
    "07": ("从化区公共卫生科普资料库", "https://www.conghua.gov.cn/", "2025-06-18"),
    "08": ("从化区农业农村局", "https://www.conghua.gov.cn/", "2025-12-08"),
    "09": ("广州市消费者委员会科普专栏", "https://www.gz315.org/", "2026-01-15"),
    "10": ("广州市从化区人民政府门户网站", "https://www.conghua.gov.cn/", "2026-02-28"),
}


def chunk_text(text: str, max_len: int = MAX_LEN, overlap: int = OVERLAP) -> list:
    """与 backend TextChunker.chunk 保持一致。"""
    chunks = []
    if not text or not text.strip():
        return chunks
    normalized = re.sub(r"\s+", " ", text).strip()
    start, length = 0, len(normalized)

    def find_boundary(end: int) -> int:
        scan_to = max(end - 80, 0)
        for i in range(end - 1, scan_to, -1):
            if normalized[i] in "。.！!？?\n；;":
                return i + 1
        return end

    while start < length:
        end = min(start + max_len, length)
        if end < length:
            cut = find_boundary(end)
            if cut > start:
                end = cut
        chunks.append(normalized[start:end].strip())
        if end >= length:
            break
        start = max(end - overlap, start + 1)
    return chunks


def get_api_key() -> str:
    key = os.getenv("DASHSCOPE_API_KEY")
    if key:
        return key
    # 从 application-local.yml 读取 llm.api-key
    yml = os.path.join(BASE_DIR, "..", "backend", "config", "application-local.yml")
    try:
        with open(yml, encoding="utf-8") as f:
            for line in f:
                m = re.match(r"\s*api-key:\s*(\S+)", line)
                if m:
                    return m.group(1)
    except OSError:
        pass
    raise RuntimeError("未找到 API Key：请设置 DASHSCOPE_API_KEY 环境变量")


def embed_texts(texts: list, api_key: str) -> list:
    """批量向量化，每批最多 10 条，返回向量列表。"""
    vectors = []
    url = LLM_BASE_URL.rstrip("/") + "/embeddings"
    for i in range(0, len(texts), 10):
        batch = texts[i:i + 10]
        try:
            resp = requests.post(url, headers={"Authorization": f"Bearer {api_key}"},
                                 json={"model": EMBED_MODEL, "input": batch}, timeout=60)
            resp.raise_for_status()
            data = resp.json()["data"]
        except requests.RequestException as e:
            raise RuntimeError(f"Embedding 接口请求失败（{url}）: {e}") from e
        except (ValueError, KeyError, TypeError) as e:
            raise RuntimeError(f"Embedding 接口响应格式异常: {e}") from e
        if not isinstance(data, list) or len(data) != len(batch):
            raise RuntimeError(
                f"Embedding 返回条数不符: 期望 {len(batch)}, 实际 {len(data) if isinstance(data, list) else type(data).__name__}")
        data.sort(key=lambda d: d["index"])
        for d in data:
            emb = d.get("embedding") if isinstance(d, dict) else None
            if not isinstance(emb, list) or len(emb) != 1024:
                raise RuntimeError("Embedding 向量维度不符: 期望 1024")
            vectors.append(emb)
        print(f"  embedded {min(i + 10, len(texts))}/{len(texts)}")
    return vectors


def parse_doc(path: str):
    """读取 markdown，返回 (title, plain_text)。"""
    with open(path, encoding="utf-8") as f:
        raw = f.read()
    title = os.path.splitext(os.path.basename(path))[0]
    title = re.sub(r"^\d+-", "", title)
    lines = [ln for ln in raw.splitlines()]
    body_lines = []
    for ln in lines:
        if ln.startswith("#"):
            continue
        body_lines.append(ln)
    text = "\n".join(body_lines).strip()
    return title, text


def main():
    api_key = get_api_key()
    conn = pymysql.connect(**DB_CONF)
    try:
        _run(conn, api_key)
    except Exception:
        # 中途失败回滚未提交事务,避免半成品文档/切片留在库里
        try:
            conn.rollback()
        except Exception:
            pass
        raise
    finally:
        conn.close()


def _run(conn, api_key):
    cur = conn.cursor()

    store = {}
    if os.path.exists(VECTORS_NPZ):
        with np.load(VECTORS_NPZ) as z:
            store = {int(i): v.tolist() for i, v in zip(z["ids"], z["vectors"])}
    elif os.path.exists(VECTORS_FILE):
        with open(VECTORS_FILE, encoding="utf-8") as f:
            raw = json.load(f)
        store = {int(k): v for k, v in raw.items()}
    print(f"现有向量 {len(store)} 条")

    today = datetime.date.today().isoformat()

    if "--reembed" not in sys.argv:
        files = sorted(glob.glob(os.path.join(KNOWLEDGE_DIR, "*.md")))
        # 幂等：按标题去重，已入库的文档跳过
        cur.execute("SELECT title FROM kb_document")
        existing_titles = {r[0] for r in cur.fetchall()}
        print(f"待摄入文档 {len(files)} 篇")
        for path in files:
            title, text = parse_doc(path)
            if title in existing_titles:
                print(f"  跳过已入库: {title}")
                continue
            chunks = chunk_text(text)
            if not chunks:
                print(f"  跳过空文档: {title}")
                continue
            key = os.path.basename(path)[:2]
            source_unit, source_url, publish_date = SOURCES.get(key, (DEFAULT_SOURCE_UNIT, DEFAULT_SOURCE_URL, today))
            rel_path = "knowledge/" + os.path.basename(path)

            cur.execute(
                """INSERT INTO kb_document (title, source_unit, source_url, file_path, uploader_id,
                     chunk_count, status, publish_date, collect_date, usage_scope, audit_status,
                     auditor_id, audit_time)
                   VALUES (%s,%s,%s,%s,1,0,1,%s,%s,%s,1,1,NOW())""",
                (title, source_unit, source_url, rel_path, publish_date, today, DEFAULT_USAGE_SCOPE))
            doc_id = cur.lastrowid

            cur.executemany(
                """INSERT INTO kb_chunk (document_id, chunk_index, content, char_count, is_valid)
                   VALUES (%s,%s,%s,%s,1)""",
                [(doc_id, i, c, len(c)) for i, c in enumerate(chunks)])
            cur.execute("UPDATE kb_document SET chunk_count=%s WHERE id=%s", (len(chunks), doc_id))
            conn.commit()

            cur.execute("SELECT id, content FROM kb_chunk WHERE document_id=%s ORDER BY chunk_index", (doc_id,))
            rows = cur.fetchall()
            vecs = embed_texts([r[1] for r in rows], api_key)
            for (cid, _), v in zip(rows, vecs):
                store[int(cid)] = v
            print(f"  文档#{doc_id}《{title}》{len(chunks)} 切片完成")

        # 修复旧演示文档的来源与审核字段
        cur.execute("""UPDATE kb_document SET source_unit=%s, source_url=%s,
                       audit_status=1, auditor_id=1, audit_time=NOW(),
                       collect_date=%s, usage_scope=%s
                       WHERE source_unit='' OR audit_status=0""",
                    (DEFAULT_SOURCE_UNIT, DEFAULT_SOURCE_URL, today, DEFAULT_USAGE_SCOPE))
        conn.commit()

    # 对库中所有有效切片（含旧数据）确保有 v4 向量：缺向量或维数不符的重新嵌入
    cur.execute("""SELECT id, content, CHAR_LENGTH(content) FROM kb_chunk WHERE is_valid=1""")
    rows = cur.fetchall()
    need = [r for r in rows if int(r[0]) not in store or len(store[int(r[0])]) != 1024]
    if need:
        print(f"重新向量化 {len(need)} 条旧切片")
        vecs = embed_texts([r[1] for r in need], api_key)
        for (cid, _content, _len), v in zip(need, vecs):
            store[int(cid)] = v

    # 落盘 vectors.npz（与检索服务运行时唯一数据源一致）；
    # 旧 index.faiss 删除，服务下次启动会按 npz 重建。写 JSON 会导致向量被运行时忽略。
    os.makedirs(INDEX_DIR, exist_ok=True)
    ids = np.array(list(store.keys()), dtype=np.int64)
    vecs = (np.stack(list(store.values())).astype(np.float32)
            if store else np.zeros((0, 1024), dtype=np.float32))
    npz_tmp = os.path.join(INDEX_DIR, "vectors.npz.tmp")
    with open(npz_tmp, "wb") as f:
        np.savez(f, ids=ids, vectors=vecs)
    os.replace(npz_tmp, os.path.join(INDEX_DIR, "vectors.npz"))
    if os.path.exists(INDEX_FILE):
        os.remove(INDEX_FILE)

    cur.execute("SELECT COUNT(*) FROM kb_document")
    docs = cur.fetchone()[0]
    cur.execute("SELECT COUNT(*) FROM kb_chunk WHERE is_valid=1")
    nchunks = cur.fetchone()[0]
    cur.close()
    print(f"完成：文档 {docs} 篇，有效切片 {nchunks} 条，向量 {len(store)} 条已写入 vectors.npz")
    print("提示：启动 retrieval-service 后索引将自动重建（python app.py）")


if __name__ == "__main__":
    main()
