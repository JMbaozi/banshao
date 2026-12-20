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

$javaHome = $env:JAVA_HOME
if (-not $javaHome) { $javaHome = [Environment]::GetEnvironmentVariable("JAVA_HOME", "User") }
$androidHome = $env:ANDROID_HOME
if (-not $androidHome) { $androidHome = [Environment]::GetEnvironmentVariable("ANDROID_HOME", "User") }
if ($javaHome -and $androidHome -and (Test-Path -LiteralPath (Join-Path $javaHome "bin\java.exe"))) {
    $env:JAVA_HOME = $javaHome
    $env:ANDROID_HOME = $androidHome
    $env:ANDROID_SDK_ROOT = $androidHome
    $env:Path = "$javaHome\bin;$androidHome\platform-tools;$env:Path"
    Push-Location (Join-Path $root "android")
    try {
        & .\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --console=plain
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
    finally {
        Pop-Location
    }
}
else {
    Write-Host "未检测到 Android 工具链，已跳过 Android 构建；请运行 .\scripts\setup-android.ps1。" -ForegroundColor Yellow
}

Write-Host "全部静态检查、单元测试、接口测试与生产构建通过。" -ForegroundColor Green
