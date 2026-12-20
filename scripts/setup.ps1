$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

$python = Join-Path $env:LOCALAPPDATA "Programs\Python\Python312\python.exe"
if (-not (Test-Path -LiteralPath $python)) {
    $command = Get-Command python -ErrorAction SilentlyContinue
    if (-not $command) {
        throw "未找到 Python 3.12。请先安装 Python 3.12 并重新打开终端。"
    }
    $python = $command.Source
}

$venv = Join-Path $root ".venv"
if (-not (Test-Path -LiteralPath (Join-Path $venv "Scripts\python.exe"))) {
    & $python -m venv $venv
}

$venvPython = Join-Path $venv "Scripts\python.exe"
& $venvPython -m pip config --site set global.index-url https://pypi.tuna.tsinghua.edu.cn/simple
& $venvPython -m pip config --site set global.trusted-host pypi.tuna.tsinghua.edu.cn
& $venvPython -m pip install --disable-pip-version-check -e "$root\backend[dev]"

& pnpm --dir (Join-Path $root "frontend") install --frozen-lockfile
Write-Host "环境已就绪。运行 .\scripts\check.ps1 验证，或按 README 启动前后端。" -ForegroundColor Green
