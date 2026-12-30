$root = Split-Path $PSScriptRoot -Parent
$config = Get-Content "$root\backend\config\application-local.yml" -Raw
if ($config -match 'internal-token:\s*(\S+)') { $env:INTERNAL_TOKEN = $Matches[1] }
$env:EMBEDDING_DIM = '1024'
$env:PORT = '5000'
Set-Location $PSScriptRoot
$py = "$PSScriptRoot\.venv\Scripts\python.exe"
if (-not (Test-Path $py)) { $py = 'python' }
& $py app.py >> "$PSScriptRoot\retrieval-run.log" 2>> "$PSScriptRoot\retrieval-err.log"
