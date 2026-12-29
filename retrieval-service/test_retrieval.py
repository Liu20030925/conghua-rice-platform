"""端到端检索验证：问题 -> text-embedding-v4 向量 -> FAISS -> 命中切片

用法：在 retrieval-service/ 目录下运行（路径按脚本所在目录解析，不依赖 cwd）。
依赖环境变量 DB_PASSWORD；Embedding Key 优先读 DASHSCOPE_API_KEY，
否则读 ../backend/config/application-local.yml 的 llm.api-key（与 ingest_knowledge.py 一致）。
向量源优先读 faiss_index/vectors.npz（运行时唯一数据源），旧 vectors.json 仅回退。
"""
import json
import os
import re

import faiss
import numpy as np
import pymysql
import requests

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
EMBED_URL = os.getenv(
    "LLM_BASE_URL", "https://dashscope.aliyuncs.com/compatible-mode/v1"
).rstrip("/") + "/embeddings"
EMBED_MODEL = os.getenv("EMBEDDING_MODEL", "text-embedding-v4")

QUESTIONS = ["稻瘟病是什么症状", "大米的国家标准是什么", "香米是不是加了香精",
             "稻田里的鸭子有什么用", "怎么储存大米不生虫"]


def get_api_key() -> str:
    key = os.getenv("DASHSCOPE_API_KEY")
    if key:
        return key
    yml = os.path.join(BASE_DIR, "..", "backend", "config", "application-local.yml")
    try:
        with open(yml, encoding="utf-8") as f:
            for line in f:
                m = re.match(r"\s*api-key:\s*(\S+)", line)
                if m:
                    return m.group(1)
    except OSError:
        pass
    raise SystemExit("未找到 API Key：请设置 DASHSCOPE_API_KEY 环境变量")


def load_store() -> dict:
    npz = os.path.join(BASE_DIR, "faiss_index", "vectors.npz")
    legacy = os.path.join(BASE_DIR, "faiss_index", "vectors.json")
    if os.path.exists(npz):
        with np.load(npz) as z:
            return {int(i): np.array(v, dtype=np.float32)
                    for i, v in zip(z["ids"], z["vectors"])}
    if os.path.exists(legacy):
        with open(legacy, encoding="utf-8") as f:
            return {int(k): np.array(v, dtype=np.float32)
                    for k, v in json.load(f).items()}
    raise SystemExit("未找到向量源 faiss_index/vectors.npz，请先运行 ingest_knowledge.py")


def embed_query(question: str, api_key: str) -> np.ndarray:
    try:
        resp = requests.post(EMBED_URL,
                             headers={"Authorization": "Bearer " + api_key},
                             json={"model": EMBED_MODEL, "input": [question]},
                             timeout=60)
        resp.raise_for_status()
        embedding = resp.json()["data"][0]["embedding"]
    except requests.RequestException as e:
        raise SystemExit(f"Embedding 接口请求失败: {e}") from e
    except (ValueError, KeyError, IndexError, TypeError) as e:
        raise SystemExit(f"Embedding 接口响应格式异常: {e}") from e
    vec = np.array(embedding, dtype=np.float32).reshape(1, -1)
    if vec.shape[1] != 1024:
        raise SystemExit(f"Embedding 向量维度不符: 期望 1024，实际 {vec.shape[1]}")
    return vec


def main():
    api_key = get_api_key()

    # 建索引（内存中，不动磁盘文件）
    store = load_store()
    if not store:
        raise SystemExit("向量源为空，请先运行 ingest_knowledge.py 摄入知识库")
    ids = np.array(list(store.keys()), dtype=np.int64)
    vecs = np.array(list(store.values()), dtype=np.float32)
    faiss.normalize_L2(vecs)
    index = faiss.IndexIDMap2(faiss.IndexFlatIP(1024))
    index.add_with_ids(vecs, ids)
    print("index total:", index.ntotal)

    db_password = os.getenv("DB_PASSWORD")
    if not db_password:
        raise SystemExit("DB_PASSWORD 未配置：请先设置环境变量，勿把数据库口令写进脚本")

    conn = pymysql.connect(host="127.0.0.1", user="root", password=db_password,
                           database="conghua_rice", charset="utf8mb4",
                           connect_timeout=10, read_timeout=30, write_timeout=30)
    try:
        cur = conn.cursor()
        try:
            for q in QUESTIONS:
                v = embed_query(q, api_key)
                faiss.normalize_L2(v)
                distances, hit_ids = index.search(v, 3)
                print("\nQ:", q)
                for score, cid in zip(distances[0], hit_ids[0]):
                    cur.execute("SELECT LEFT(content, 42) FROM kb_chunk WHERE id=%s",
                                (int(cid),))
                    row = cur.fetchone()
                    print(f"  {score:.3f} chunk#{int(cid):3d} | {row[0] if row else 'NA'}")
        finally:
            cur.close()
    finally:
        conn.close()
    print("\n端到端验证完成")


if __name__ == "__main__":
    main()
