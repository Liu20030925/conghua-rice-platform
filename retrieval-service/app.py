"""从化香米知识科普平台 - FAISS 检索服务

独立 Python 进程，通过 HTTP 接口与 Spring Boot 后端交互。
仅负责向量索引与相似度检索，业务元数据与切片内容统一由 MySQL 维护。

接口：
  POST /search   查询：输入向量 + Top-K，返回切片 ID 及相似度分数
  POST /add      批量新增向量（带 ID）
  POST /remove   按 ID 删除向量
  POST /rebuild  重建索引（传入全部向量与 ID）
  GET  /health   健康检查

安全：默认绑定 127.0.0.1（容器内用 HOST=0.0.0.0 且不映射公网端口），要求 X-Internal-Token 内部令牌。
"""
import hmac
import json
import os
import threading

import numpy as np
import faiss
from flask import Flask, jsonify, request

def _env_int(name, default):
    raw = os.getenv(name)
    if raw is None or raw == "":
        return default
    try:
        return int(raw)
    except ValueError:
        raise SystemExit(f"环境变量 {name} 必须是整数，当前值: {raw!r}")


DIM = _env_int("EMBEDDING_DIM", 1024)
INDEX_DIR = os.getenv("INDEX_DIR", "./faiss_index")
INDEX_FILE = os.path.join(INDEX_DIR, "index.faiss")
STORE_NPZ = os.path.join(INDEX_DIR, "vectors.npz")
STORE_FILE = os.path.join(INDEX_DIR, "vectors.json")  # 旧格式，仅用于一次性迁移读取
# 不设默认值：缺令牌就直接启动失败，避免"忘了注入 = 无鉴权对外服务"
INTERNAL_TOKEN = os.getenv("INTERNAL_TOKEN")
if not INTERNAL_TOKEN:
    raise SystemExit("INTERNAL_TOKEN 未配置，拒绝以无鉴权方式启动检索服务")
PORT = _env_int("PORT", 5000)
# 默认只绑回环（裸机部署安全基线）；容器内由 docker-compose 注入 HOST=0.0.0.0，
# 否则容器内的 127.0.0.1 只有自己可达，backend 容器永远连不上。
HOST = os.getenv("HOST", "127.0.0.1")

app = Flask(__name__)

# 向量源（id -> vector），作为重建索引与持久化的唯一事实来源
store = {}
index = None
write_lock = threading.Lock()


def _new_index():
    base = faiss.IndexFlatIP(DIM)
    return faiss.IndexIDMap2(base)


def _build_index():
    idx = _new_index()
    if store:
        ids = np.array(list(store.keys()), dtype=np.int64)
        vecs = np.array(list(store.values()), dtype=np.float32)
        idx.add_with_ids(vecs, ids)
    return idx


def _persist():
    # 向量源持久化为 npz（二进制，比 JSON 快一个量级以上）；索引照旧原子替换
    os.makedirs(INDEX_DIR, exist_ok=True)
    tmp_idx = INDEX_FILE + ".tmp"
    faiss.write_index(index, tmp_idx)
    os.replace(tmp_idx, INDEX_FILE)

    # 空 store 也要落盘：否则"删空后重启"会从旧 npz 把向量读回来
    ids = np.array(list(store.keys()), dtype=np.int64)
    vecs = (np.stack(list(store.values())).astype(np.float32)
            if store else np.zeros((0, DIM), dtype=np.float32))
    tmp_npz = STORE_NPZ + ".tmp"
    with open(tmp_npz, "wb") as f:
        np.savez(f, ids=ids, vectors=vecs)
    os.replace(tmp_npz, STORE_NPZ)


def _load():
    global index, store
    if os.path.exists(STORE_NPZ):
        with np.load(STORE_NPZ) as z:
            store = {int(i): v for i, v in zip(z["ids"], z["vectors"])}
    elif os.path.exists(STORE_FILE):
        # 兼容迁移：读取旧 JSON 向量源，首次 _persist() 后以 npz 为准
        with open(STORE_FILE, "r", encoding="utf-8") as f:
            raw = json.load(f)
        store = {int(k): np.array(v, dtype=np.float32) for k, v in raw.items()}
    if os.path.exists(INDEX_FILE):
        try:
            index = faiss.read_index(INDEX_FILE)
            if index.ntotal != len(store):
                index = _build_index()
        except Exception:
            app.logger.warning("index.faiss 读取失败，按向量源重建索引", exc_info=True)
            index = _build_index()
    else:
        index = _build_index()


def _check_token():
    # 常量时间比较，避免通过响应时间侧信道猜令牌
    provided = request.headers.get("X-Internal-Token") or ""
    if not hmac.compare_digest(provided, INTERNAL_TOKEN):
        return jsonify({"error": "unauthorized"}), 401
    return None


def _parse_vector(data):
    """解析并校验请求向量：缺失/格式错/维度不符统一 400，避免落到 500。
    返回 (向量数组, 错误响应元组)；校验通过时错误响应元组为 None。"""
    vec = data.get("vector")
    if not isinstance(vec, (list, tuple)) or len(vec) != DIM:
        return None, ({"error": f"vector required, length must be {DIM}"}, 400)
    try:
        arr = np.array(vec, dtype=np.float32)
    except (TypeError, ValueError):
        return None, ({"error": "vector must be numeric"}, 400)
    if not np.isfinite(arr).all():
        return None, ({"error": "vector must be finite"}, 400)
    return arr, None


def _json_body():
    """请求体必须是 JSON 对象;畸形 JSON/数组/空体统一返回 None,由调用方回 400,
    避免 get_json(force=True) 抛 HTML 错误页或 data.get 在非 dict 上 AttributeError 500。"""
    data = request.get_json(force=True, silent=True)
    return data if isinstance(data, dict) else None


def _parse_items(data):
    """校验 add/rebuild 的 items:须为列表,每项含整数 id 与合法向量。
    返回 (解析后 [(id, 向量数组)], 错误响应元组)。"""
    items = data.get("items", [])
    if not isinstance(items, list):
        return None, ({"error": "items must be a list"}, 400)
    parsed = []
    for it in items:
        if not isinstance(it, dict) or "id" not in it:
            return None, ({"error": "each item must be an object with id and vector"}, 400)
        if isinstance(it["id"], bool):
            return None, ({"error": "item id must be an integer"}, 400)
        try:
            item_id = int(it["id"])
        except (TypeError, ValueError):
            return None, ({"error": "item id must be an integer"}, 400)
        vector, bad = _parse_vector(it)
        if bad:
            return None, ({"error": f"each item {bad[0]['error']}"}, 400)
        parsed.append((item_id, vector))
    return parsed, None


def _apply_store(new_store):
    """整体替换向量源+索引并落盘;构建/落盘失败时回滚内存状态,返回 False。
    避免出现"接口报 500 但内存已改、重启后又变回去"的不一致。调用方须持有 write_lock。"""
    global store, index
    old_store, old_index = store, index
    try:
        store = new_store
        index = _build_index()
        _persist()
    except Exception:
        store, index = old_store, old_index
        app.logger.exception("向量索引更新/落盘失败，已回滚内存状态")
        return False
    return True


@app.post("/search")
def search():
    err = _check_token()
    if err:
        return err
    data = _json_body()
    if data is None:
        return jsonify({"error": "JSON object body required"}), 400
    vector, bad = _parse_vector(data)
    if bad:
        return jsonify(bad[0]), bad[1]
    try:
        top_k = int(data.get("top_k", 5))
    except (TypeError, ValueError):
        return jsonify({"error": "top_k must be an integer"}), 400
    top_k = max(1, top_k)
    # 快照读：在锁内只取当前 index 引用，真正检索在锁外执行——
    # index 对象本身只读（写路径总是整体替换新对象），因此并发检索互不阻塞
    with write_lock:
        snapshot = index
        total = 0 if snapshot is None else int(snapshot.ntotal)
    if total == 0:
        return jsonify({"ids": [], "scores": []})
    k = min(top_k, total)
    try:
        distances, ids = snapshot.search(vector.reshape(1, -1), k)
    except Exception:
        app.logger.exception("FAISS 检索失败")
        return jsonify({"error": "search failed"}), 500
    return jsonify({"ids": [int(i) for i in ids[0]], "scores": [float(s) for s in distances[0]]})


@app.post("/add")
def add():
    err = _check_token()
    if err:
        return err
    data = _json_body()
    if data is None:
        return jsonify({"error": "JSON object body required"}), 400
    parsed, bad = _parse_items(data)
    if bad:
        return jsonify(bad[0]), bad[1]
    with write_lock:
        new_store = dict(store)
        for item_id, vector in parsed:
            new_store[item_id] = vector
        if not _apply_store(new_store):
            return jsonify({"error": "persist failed"}), 500
    return jsonify({"ok": True, "count": len(parsed)})


@app.post("/remove")
def remove():
    err = _check_token()
    if err:
        return err
    data = _json_body()
    if data is None:
        return jsonify({"error": "JSON object body required"}), 400
    raw_ids = data.get("ids", [])
    if not isinstance(raw_ids, list):
        return jsonify({"error": "ids must be a list"}), 400
    try:
        ids = [int(i) for i in raw_ids if not isinstance(i, bool)]
    except (TypeError, ValueError):
        return jsonify({"error": "ids must be integers"}), 400
    if len(ids) != len(raw_ids):
        return jsonify({"error": "ids must be integers"}), 400
    with write_lock:
        new_store = dict(store)
        for i in ids:
            new_store.pop(i, None)
        if not _apply_store(new_store):
            return jsonify({"error": "persist failed"}), 500
    return jsonify({"ok": True, "removed": len(ids)})


@app.post("/rebuild")
def rebuild():
    err = _check_token()
    if err:
        return err
    data = _json_body()
    if data is None:
        return jsonify({"error": "JSON object body required"}), 400
    parsed, bad = _parse_items(data)
    if bad:
        return jsonify(bad[0]), bad[1]
    with write_lock:
        if not _apply_store(dict(parsed)):
            return jsonify({"error": "persist failed"}), 500
    return jsonify({"ok": True, "total": len(parsed)})


@app.get("/health")
def health():
    err = _check_token()
    if err:
        return err
    with write_lock:
        total = 0 if index is None else int(index.ntotal)
    return jsonify({"ok": True, "total": total})


_load()

if __name__ == "__main__":
    # threaded 显式写明:检索在锁外并发执行依赖多线程(Flask 默认即 True,防版本差异)
    app.run(host=HOST, port=PORT, threaded=True)
