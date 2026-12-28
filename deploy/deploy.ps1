# ============================================================
# 从化香米平台 · Docker 一键部署脚本（Windows + Docker Desktop）
# 用法（在 deploy 目录下，PowerShell 7）：
#   ./deploy.ps1              # 首次/更新部署
#   ./deploy.ps1 -Down        # 停止全部（数据卷保留）
#   ./deploy.ps1 -Logs        # 跟随后端日志
#   ./deploy.ps1 -Status      # 查看容器状态
# 说明：与 deploy.sh 逻辑等价，只是把 bash 步骤换成 PowerShell。
# ============================================================
param(
  [switch]$Down,
  [switch]$Logs,
  [switch]$Status
)

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$ProjectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path

# --- Docker Desktop 的 docker.exe 默认不在 PATH，显式定位 -------------------
$DockerBin = 'C:\Program Files\Docker\Docker\resources\bin'
if (Test-Path -LiteralPath (Join-Path $DockerBin 'docker.exe')) {
  $env:PATH = "$DockerBin;$env:PATH"   # 凭证助手 docker-credential-desktop 也在这里
}
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
  throw '未找到 docker 命令：请先安装并启动 Docker Desktop'
}
docker info --format '{{.ServerVersion}}' 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker 引擎未运行：请先启动 Docker Desktop，等状态变绿后重跑' }

function Invoke-DC { docker compose @args }

if ($Down)   { Invoke-DC down; Write-Host '已停止（数据卷保留；docker compose down -v 可彻底清除）'; return }
if ($Logs)   { Invoke-DC logs -f backend; return }
if ($Status) { Invoke-DC ps; return }

Write-Host '==> [1/6] 前置检查'
$Jar = Join-Path $ProjectRoot 'backend\target\conghua-rice-backend-1.0.0.jar'
$Index = Join-Path $ProjectRoot 'frontend\dist\index.html'
$Npz = Join-Path $ProjectRoot 'retrieval-service\faiss_index\vectors.npz'
if (-not (Test-Path -LiteralPath $Jar))   { throw "缺少后端 jar：$Jar（先执行 cd backend; mvn clean package -DskipTests）" }
if (-not (Test-Path -LiteralPath $Index)) { throw "缺少前端构建产物：$Index（先执行 cd frontend; npm run build）" }
if (-not (Test-Path -LiteralPath $Npz))   { throw "缺少 FAISS 向量数据：$Npz" }

Write-Host '==> [2/6] 密钥准备'
$EnvFile = Join-Path $PSScriptRoot '.env'
$EnvExample = Join-Path $PSScriptRoot '.env.example'
if (-not (Test-Path -LiteralPath $EnvFile)) {
  Copy-Item -LiteralPath $EnvExample -Destination $EnvFile
  $raw = [IO.File]::ReadAllText($EnvFile)
  foreach ($key in @('MYSQL_ROOT_PASSWORD','MYSQL_APP_PASSWORD','REDIS_PASSWORD','JWT_SECRET','INTERNAL_TOKEN')) {
    $bytes = [Security.Cryptography.RandomNumberGenerator]::GetBytes(32)
    $val = ([BitConverter]::ToString($bytes)).Replace('-','').ToLowerInvariant()
    $raw = [regex]::Replace($raw, "(?m)^$key=.*$", "$key=$val")
  }
  [IO.File]::WriteAllText($EnvFile, $raw, (New-Object Text.UTF8Encoding($false)))
  Write-Host '已生成 .env（含自动随机密钥）'
} else {
  Write-Host '.env 已存在，保留现有密钥'
}

$envText = [IO.File]::ReadAllText($EnvFile)
if ($envText -match '(?m)^LLM_API_KEY=(请填入你的DashScope API Key|__GENERATE__)?\s*$') {
  throw '.env 中 LLM_API_KEY 未填写（QA/稻事日历/语义检索依赖它）。编辑 deploy\.env 后重跑'
}

Write-Host '==> [3/6] 生成 MySQL 初始化脚本（编号排序 + 显式 USE 数据库）'
$InitDir = Join-Path $PSScriptRoot 'mysql-init'
if (-not (Test-Path -LiteralPath $InitDir)) { New-Item -ItemType Directory -Path $InitDir | Out-Null }
$Mapping = @(
  @{ Src = 'kepu.sql';                 Dst = '01-kepu.sql' },
  @{ Src = 'seed-content.sql';         Dst = '02-seed-content.sql' },
  @{ Src = 'seed-content-v2.sql';      Dst = '03-seed-content-v2.sql' },
  @{ Src = 'seed-content-v3.sql';      Dst = '04-seed-content-v3.sql' },
  @{ Src = 'migration-20261114.sql';   Dst = '05-migration.sql' },
  @{ Src = 'migration-20261115.sql';   Dst = '06-migration.sql' }
)
$Utf8NoBom = New-Object Text.UTF8Encoding($false)
foreach ($m in $Mapping) {
  $src = Join-Path (Join-Path $ProjectRoot 'database') $m.Src
  if (-not (Test-Path -LiteralPath $src)) { throw "缺少数据库脚本：$src" }
  $body = [IO.File]::ReadAllText($src, (New-Object Text.UTF8Encoding($false)))
  $header = "-- 由 deploy.ps1 生成：显式建库/选库，避免初始化时未选中数据库导致建表失败`n" +
            "CREATE DATABASE IF NOT EXISTS conghua_rice CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`n" +
            "USE conghua_rice;`n"
  $body = $body -replace "`r`n", "`n"
  [IO.File]::WriteAllText((Join-Path $InitDir $m.Dst), $header + $body, $Utf8NoBom)
}

Write-Host '==> [4/6] 构建并启动五容器（首次拉镜像+构建约 3~6 分钟）'
Invoke-DC up -d --build

Write-Host '==> [5/6] 等待服务就绪（最多 5 分钟）'
$ok = $false
for ($i = 0; $i -lt 60; $i++) {
  try {
    $r = Invoke-WebRequest -Uri 'http://127.0.0.1/api/base/list' -TimeoutSec 3 -UseBasicParsing -ErrorAction Stop
    if ($r.StatusCode -eq 200) { $ok = $true; break }
  } catch { }
  Start-Sleep -Seconds 5
}
if ($ok) { Write-Host '    全链路就绪（nginx -> backend -> mysql）' }
else { Write-Host '警告：5 分钟内未就绪。排查：docker compose logs --tail=50 backend mysql' }

Write-Host '==> [6/6] 状态总览'
Invoke-DC ps
Write-Host ''
Write-Host '部署完成。本机访问 http://localhost/ ；局域网访问 http://<本机IP>/ （需放行防火墙 80 端口）'
Write-Host '  排障日志：./deploy.ps1 -Logs      停止：./deploy.ps1 -Down（数据卷保留）'
