#!/usr/bin/env bash
# ============================================================
# 从化香米平台 · Docker 一键部署脚本（Linux 服务器）
# 用法：
#   cd deploy
#   ./deploy.sh              # 首次/更新部署
#   ./deploy.sh --down       # 停止全部（数据卷保留）
#   ./deploy.sh --logs       # 跟随后端日志
#   ./deploy.sh --status     # 查看容器状态
# ============================================================
set -euo pipefail

cd "$(dirname "$0")"
PROJECT_ROOT="$(cd .. && pwd)"

# docker compose v2 优先，回退 docker-compose v1
if docker compose version >/dev/null 2>&1; then
  DC="docker compose"
elif command -v docker-compose >/dev/null 2>&1; then
  DC="docker-compose"
else
  echo "错误：未安装 Docker / docker compose（curl -fsSL https://get.docker.com | sh）"; exit 1
fi

case "${1:-}" in
  --down)   $DC down; echo "已停止（数据卷保留；加 --volumes 可彻底清除）"; exit 0 ;;
  --logs)   exec $DC logs -f backend ;;
  --status) $DC ps; exit 0 ;;
esac

echo "==> [1/6] 前置检查"
command -v docker >/dev/null || { echo "错误：未安装 Docker（curl -fsSL https://get.docker.com | sh）"; exit 1; }
[ -f "$PROJECT_ROOT/backend/target/conghua-rice-backend-1.0.0.jar" ] || {
  echo "错误：缺少后端 jar。请先构建后随项目上传：cd backend && mvn clean package -DskipTests"
  exit 1; }
[ -f "$PROJECT_ROOT/frontend/dist/index.html" ] || {
  echo "错误：缺少前端构建产物。请先构建后随项目上传：cd frontend && npm run build"
  exit 1; }
[ -f "$PROJECT_ROOT/retrieval-service/faiss_index/vectors.npz" ] || {
  echo "错误：缺少 FAISS 向量数据 retrieval-service/faiss_index/vectors.npz"; exit 1; }

echo "==> [2/6] 密钥准备"
if [ ! -f .env ]; then
  cp .env.example .env
  for key in MYSQL_ROOT_PASSWORD MYSQL_APP_PASSWORD REDIS_PASSWORD JWT_SECRET INTERNAL_TOKEN; do
    val=$(openssl rand -hex 32 2>/dev/null || head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n')
    sed -i.bak "s|^${key}=.*|${key}=${val}|" .env && rm -f .env.bak
  done
  chmod 600 .env
  echo "已生成 .env（含自动随机密钥）"
else
  echo ".env 已存在，保留现有密钥"
  chmod 600 .env 2>/dev/null || true
fi

# LLM_API_KEY 必须为真实值（QA / 稻事日历 / 语义检索都依赖它）
if grep -qE '^LLM_API_KEY=(请填入你的DashScope API Key|__GENERATE__|)\s*$' .env; then
  echo "错误：.env 中 LLM_API_KEY 未填写（QA/稻事日历依赖它）。编辑 deploy/.env 后重跑。"
  exit 1
fi

echo "==> [3/6] 生成 MySQL 初始化脚本（编号排序 + 显式 USE 数据库）"
mkdir -p mysql-init
prepare_sql() { # $1=源文件 $2=目标文件
  { echo "-- 由 deploy.sh 生成：显式建库/选库，避免初始化时未选中数据库导致建表失败"
    echo "CREATE DATABASE IF NOT EXISTS conghua_rice CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
    echo "USE conghua_rice;"
    cat "$1"; } > "$2"
}
prepare_sql "$PROJECT_ROOT/database/kepu.sql"                 mysql-init/01-kepu.sql
prepare_sql "$PROJECT_ROOT/database/seed-content.sql"         mysql-init/02-seed-content.sql
prepare_sql "$PROJECT_ROOT/database/seed-content-v2.sql"      mysql-init/03-seed-content-v2.sql
prepare_sql "$PROJECT_ROOT/database/seed-content-v3.sql"      mysql-init/04-seed-content-v3.sql
prepare_sql "$PROJECT_ROOT/database/migration-20261114.sql"   mysql-init/05-migration.sql
prepare_sql "$PROJECT_ROOT/database/migration-20261115.sql"   mysql-init/06-migration.sql

echo "==> [4/6] 构建并启动五容器（首次拉镜像+构建约 3~6 分钟）"
$DC up -d --build

echo "==> [5/6] 等待服务就绪（最多 5 分钟）"
ok=0
for i in $(seq 1 60); do
  code=$(curl -s -o /dev/null -w '%{http_code}' -m 3 http://127.0.0.1/api/base/list || true)
  if [ "$code" = "200" ]; then ok=1; break; fi
  sleep 5
done
if [ "$ok" = "1" ]; then
  echo "    全链路就绪（nginx -> backend -> mysql）"
else
  echo "警告：5 分钟内未就绪。排查：$DC logs --tail=50 backend mysql"
fi

echo "==> [6/6] 状态总览"
$DC ps
echo
echo "✅ 部署完成。访问 http://<服务器IP>/"
echo "   - 排障日志：./deploy.sh --logs"
echo "   - 停止：./deploy.sh --down（数据卷保留）"
