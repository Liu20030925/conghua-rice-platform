"""端到端检索验证：问题 -> text-embedding-v4 向量 -> FAISS -> 命中切片"""
import json
import os
import re

import faiss
import numpy as np
import pymysql
import requests

# 读取 api-key
KEY = None
with open("../backend/src/main/resources/application-local.yml", encoding="utf-8") as f:
    for line in f:
        m = re.match(r"\s*api-key:\s*(\S+)", line)
        if m:
            KEY = m.group(1)
assert KEY, "api-key 提取失败"
print("key head:", KEY[:8])

# 建索引（内存中，不动磁盘文件）
store = {int(k): np.array(v, dtype=np.float32)
         for k, v in json.load(open("faiss_index/vectors.json", encoding="utf-8")).items()}
ids = np.array(list(store.keys()), dtype=np.int64)
vecs = np.array(list(store.values()))
faiss.normalize_L2(vecs)
index = faiss.IndexIDMap2(faiss.IndexFlatIP(1024))
index.add_with_ids(vecs, ids)
print("index total:", index.ntotal)

DB_PASSWORD = os.getenv("DB_PASSWORD")
if not DB_PASSWORD:
    raise SystemExit("DB_PASSWORD 未配置：请先设置环境变量，勿把数据库口令写进脚本")

conn = pymysql.connect(host="127.0.0.1", user="root", password=DB_PASSWORD,
                       database="conghua_rice", charset="utf8mb4")
cur = conn.cursor()

for q in ["稻瘟病是什么症状", "大米的国家标准是什么", "香米是不是加了香精", "稻田里的鸭子有什么用", "怎么储存大米不生虫"]:
    r = requests.post("https://dashscope.aliyuncs.com/compatible-mode/v1/embeddings",
                      headers={"Authorization": "Bearer " + KEY},
                      json={"model": "text-embedding-v4", "input": [q]}, timeout=60)
    r.raise_for_status()
    v = np.array(r.json()["data"][0]["embedding"], dtype=np.float32).reshape(1, -1)
    faiss.normalize_L2(v)
    D, I = index.search(v, 3)
    print("\nQ:", q)
    for s, cid in zip(D[0], I[0]):
        cur.execute("SELECT LEFT(content, 42) FROM kb_chunk WHERE id=%s", (int(cid),))
        row = cur.fetchone()
        print(f"  {s:.3f} chunk#{int(cid):3d} | {row[0] if row else 'NA'}")
conn.close()
print("\n端到端验证完成")
