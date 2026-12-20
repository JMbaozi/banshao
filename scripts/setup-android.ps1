$ErrorActionPreference = "Stop"
$root = Join-Path $env:USERPROFILE "AndroidDev"
New-Item -ItemType Directory -Force -Path $root | Out-Null

$jdk = Join-Path $root "jdk-17.0.2"
if (-not (Test-Path -LiteralPath (Join-Path $jdk "bin\java.exe"))) {
    $jdkZip = Join-Path $root "openjdk-17.0.2_windows-x64_bin.zip"
    & curl.exe -L --fail --retry 3 -o $jdkZip "https://mirrors.huaweicloud.com/openjdk/17.0.2/openjdk-17.0.2_windows-x64_bin.zip"
    if ($LASTEXITCODE -ne 0) { throw "JDK 下载失败" }
    & tar.exe -xf $jdkZip -C $root
}

$sdk = Join-Path $root "Android\Sdk"
$sdkManager = Join-Path $sdk "cmdline-tools\latest\bin\sdkmanager.bat"
if (-not (Test-Path -LiteralPath $sdkManager)) {
    $toolsZip = Join-Path $root "commandlinetools-win-13114758_latest.zip"
    & curl.exe -L --fail --retry 3 -o $toolsZip "https://mirrors.cloud.tencent.com/AndroidSDK/commandlinetools-win-13114758_latest.zip"
    if ($LASTEXITCODE -ne 0) { throw "Android 命令行工具下载失败" }
    $extract = Join-Path $root "cmdline-extract"
    New-Item -ItemType Directory -Force -Path $extract,(Join-Path $sdk "cmdline-tools") | Out-Null
    & tar.exe -xf $toolsZip -C $extract
    Move-Item -LiteralPath (Join-Path $extract "cmdline-tools") -Destination (Join-Path $sdk "cmdline-tools\latest")
}

[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk, "User")
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $sdk, "User")
$entries = (Get-ItemProperty "HKCU:\Environment").Path -split ";" | Where-Object { $_ }
foreach ($path in @("$jdk\bin", "$sdk\cmdline-tools\latest\bin", "$sdk\platform-tools")) {
    if ($entries -notcontains $path) { $entries += $path }
}
[Environment]::SetEnvironmentVariable("Path", ($entries -join ";"), "User")

$env:JAVA_HOME = $jdk
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:Path = "$jdk\bin;$sdk\cmdline-tools\latest\bin;$sdk\platform-tools;$env:Path"
$answers = ((1..30 | ForEach-Object { "y" }) -join "`n")
$answers | & $sdkManager "--sdk_root=$sdk" --licenses | Out-Null
& $sdkManager "--sdk_root=$sdk" "platform-tools" "platforms;android-37.2" "build-tools;37.0.0"
Write-Host "Android 工具链已就绪：JDK 17 + SDK API 37.2 + Build Tools 37.0.0。" -ForegroundColor Green
