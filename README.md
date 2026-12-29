# 从化香米知识科普平台

基于 SpringBoot + Vue 的从化香米知识科普平台，包含科普内容浏览、产地地图可视化、答题闯关、RAG 智能问答、AI 辅助文稿生成、AI 半自动出题、知识溯源分享卡片与 AI 内容安全控制等功能。

## 技术栈

| 层级 | 技术 |
|---|---|
| 后端 | Spring Boot 3.4.x + JDK 21 + MyBatis-Plus 3.5.9 + Spring Data Redis |
| 前端 | Vue 3 + Element Plus + html2canvas + 高德地图 JS API |
| 向量检索 | Python 3.10–3.13 + Flask + FAISS（faiss-cpu） |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis 7.x（代码只用 3.0 起就有的命令，老版本 Redis 同样可跑） |
| 模型 | 通义千问（text-embedding-v4 1024 维 + qwen3.8-flash） |

## 目录结构

```
conghua-rice-platform/
├── backend/                  # Spring Boot 后端（jar 由 mvn package 生成）
│   ├── config/               # 外置密钥配置（gitignore，不随包提交）
│   └── src/main/resources/application.yml
├── frontend/                 # Vue 3 前端（.env 配置 VITE_AMAP_KEY）
├── retrieval-service/        # FAISS 检索服务（Flask）
├── database/                 # 建表、种子数据、迁移脚本
├── deploy/                   # Docker Compose 一键部署套件
├── nginx.conf                # 裸机 Nginx 反代模板
├── 部署上线指南.md
└── README.md
```

## 部署步骤（裸机）

### 1. 初始化数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS conghua_rice DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -uroot -p conghua_rice < database/kepu.sql
mysql -uroot -p conghua_rice < database/seed-content.sql
mysql -uroot -p conghua_rice < database/seed-content-v2.sql
mysql -uroot -p conghua_rice < database/seed-content-v3.sql
mysql -uroot -p conghua_rice < database/migration-20261114.sql   # qa_record 复合索引
mysql -uroot -p conghua_rice < database/migration-20261115.sql   # 首登改密字段 + 3 条复合索引
```

初始演示账号：`admin`、`user`（口令见交付说明）。两个账号的 `must_change_pwd` 已置 1，
**首次登录后系统会要求修改密码**，新密码至少 8 位且同时包含字母与数字。

### 2. 启动 Redis

默认 `127.0.0.1:6379`；有密码时在 `application-local.yml` 配置 `spring.data.redis.password`。

### 3. 启动检索服务（RAG 需要）

```bash
cd retrieval-service
pip install -r requirements.txt
export INTERNAL_TOKEN='与后端一致的强随机串'   # 缺失会直接拒绝启动
export EMBEDDING_DIM=1024
python app.py                          # 默认监听 127.0.0.1:5000
```

`faiss_index/vectors.npz` 是唯一数据源，缺失时服务以空索引启动。
`requirements.txt` 同时覆盖 `ingest_knowledge.py` / `test_retrieval.py` 的依赖（pymysql、requests）；
两个脚本另需环境变量 `DB_PASSWORD`，且 Embedding Key 优先读 `DASHSCOPE_API_KEY`、否则读 `backend/config/application-local.yml`。

### 4. 启动后端

```bash
cd backend
cp src/main/resources/application-local.example.yml config/application-local.yml
# 编辑 config/application-local.yml：数据库密码、JWT secret（≥32 位）、LLM API Key、internal-token
mvn package
java -jar target/conghua-rice-backend-1.0.0.jar --server.port=8080
```

- **工作目录必须是 `backend/`**：外置配置与 `./uploads` 都相对工作目录。
- **必须显式写 `--server.port=8080`**：宿主环境的 `SERVER__PORT` 会被 Spring 宽松绑定识别并覆盖端口。

### 5. 启动前端

```bash
cd frontend
npm install
# 在 frontend/.env 配置 VITE_AMAP_KEY（见 .env.example），未配置时地图页会显示提示
npm run dev -- --host 127.0.0.1   # 开发模式 5173，/api 代理到 8080
```

生产构建：`npm run build` 生成 `dist/`，用 Nginx 部署（见 `nginx.conf`）。

## Docker 一键部署

```bash
cd deploy
cp .env.example .env      # 至少填写 LLM_API_KEY，其余 __GENERATE__ 由脚本生成
./deploy.sh               # Windows：./deploy.ps1
```

五容器（web / backend / retrieval / mysql / redis），公网只暴露 web 的 80 端口。
**注意：该套件尚未在真实 Docker daemon 上完成首启验证**，首次使用请按《部署上线指南》第九章清单逐项核对。

## 关键配置项

| 配置 | 说明 |
|---|---|
| `spring.datasource.*` | MySQL 连接 |
| `spring.data.redis.*` | Redis 连接 |
| `jwt.secret` / `jwt.expiration` | JWT 密钥与过期时间（默认 2 小时） |
| `llm.*` | 模型：`base-url`、`api-key`、`chat-model`、`embedding-model` |
| `retrieval.*` | 检索服务地址与超时 |
| `app.upload-dir` | 上传目录（默认 `./uploads`，相对工作目录） |
| `app.internal-token` | 后端与检索服务互信令牌，必须两端一致 |
| `app.embedding-dim` | Embedding 维度（1024，须与模型一致） |
| `app.vector-retry.*` | 向量删除失败补偿：首次延迟 60s、之后每 120s 扫一次队列（一般无需改） |

环境变量可覆盖：`DB_PASSWORD`、`REDIS_PASSWORD`、`JWT_SECRET`、`LLM_API_KEY`、`LLM_BASE_URL`、`INTERNAL_TOKEN` 等。

## RAG 说明

提问 → Embedding → FAISS Top-K → 回源 MySQL 取切片正文 → 组装 Prompt → 大模型生成 → 回显引用与"AI 生成"标识 → 落库并缓存。

不配置 `LLM_API_KEY` 或检索服务不可用时，文章、地图、答题、评论仍可用；问答自动降级为全文检索基线，AI 生成类接口返回可读错误提示。

两条一致性保障：

- **批量向量化**：知识库上传/重建、文章语义搜索都按 10 条一批调用 Embedding 接口，避免逐条串行把请求拖到十几秒。
- **删除补偿**：下架/重建文档时若向量库删除失败（检索服务重启、超时），切片 ID 会写入 Redis 队列 `kb:vector:retry`，由 `VectorCleanupTask` 定时重试，防止"库里已删、索引还在"导致用户搜到已下架内容。可用 `redis-cli scard kb:vector:retry` 查看积压。

## 前端地图

高德 Key 通过 `frontend/.env` 的 `VITE_AMAP_KEY` 注入（构建期替换）；2021-12-02 之后申请的 Key 还需配置 `VITE_AMAP_JSCODE` 并在控制台添加域名白名单。

## 交付前自测

```bash
python .workbuddy/tests/bb_test.py        # 黑盒功能 60 项，全通过才返回 0
INTERNAL_TOKEN=xxx python .workbuddy/tests/perf_test.py   # 性能/并发
cd backend && mvn -o test                  # 单测 24 项
```

两个脚本位于 `.workbuddy/`（已被 .gitignore 忽略，克隆仓库不含，属本地 QA 产物）。
两个脚本都支持 `BB_BASE` 指定目标地址，可直接打 nginx 入口以同时验证反代与限流。注意：两次连跑黑盒会触发登录 IP 限流（同一 IP 60 秒内多次失败登录），属预期，间隔 1 分钟再跑。

## 已知简化点

- 平台访问量仅按日 Redis 计数，未建归档表；敏感词表存 Redis。
- `ai_generation_log` / `qa_record` 无"复核人"字段，安全复核只更新 `safety_status`。
- 文章正文使用多行文本框，未集成富文本编辑器。
- 密码策略为 8–64 位且含字母与数字，暂无找回密码邮件通道。
- Docker 套件已修复合规性缺陷但未做容器实测；`deploy/` 下的日志与 `.env` 不入库。
- 前端 Element Plus 为全量引入（`vendor-element` 约 256 KB gzip），已用长缓存 + immutable 抵消首屏成本，未做按需自动导入。
