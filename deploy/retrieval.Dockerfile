# 检索服务镜像：Flask + faiss-cpu + numpy
FROM python:3.11-slim

WORKDIR /app

COPY retrieval-service/app.py /app/app.py

# 国内服务器可在 deploy 脚本里加 --build-arg PIP_INDEX_URL=https://mirrors.aliyun.com/pypi/simple/
ARG PIP_INDEX_URL=https://pypi.org/simple
ENV PIP_INDEX_URL=${PIP_INDEX_URL} \
    PIP_DISABLE_PIP_VERSION_CHECK=1 \
    PYTHONUNBUFFERED=1 \
    TZ=Asia/Shanghai
RUN pip install --no-cache-dir flask faiss-cpu numpy

# 向量数据目录由宿主机 volume 挂载（index.faiss + vectors.npz）
ENV INDEX_DIR=/app/faiss_index \
    HOST=0.0.0.0 \
    EMBEDDING_DIM=1024

EXPOSE 5000

CMD ["python", "app.py"]
