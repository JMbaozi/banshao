$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$python = Join-Path $root ".venv\Scripts\python.exe"
if (-not (Test-Path -LiteralPath $python)) {
    throw "缺少 .venv，请先运行 .\scripts\setup.ps1。"
}

Push-Location (Join-Path $root "backend")
try {
    & (Join-Path $root ".venv\Scripts\ruff.exe") check app tests alembic
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & (Join-Path $root ".venv\Scripts\mypy.exe") app
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & $python -m pytest
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
finally {
    Pop-Location
}

Push-Location (Join-Path $root "frontend")
try {
    & pnpm lint
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & pnpm typecheck
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & pnpm test
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & pnpm build
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
finally {
    Pop-Location
}

Write-Host "全部静态检查、单元测试、接口测试与生产构建通过。" -ForegroundColor Green
