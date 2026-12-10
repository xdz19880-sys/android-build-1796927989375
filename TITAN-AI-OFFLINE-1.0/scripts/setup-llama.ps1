$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$ThirdParty = Join-Path $Root "third_party"
$Repo = Join-Path $ThirdParty "llama.cpp"
$Commit = "60caf03"
New-Item -ItemType Directory -Force -Path $ThirdParty | Out-Null
if (!(Test-Path (Join-Path $Repo ".git"))) {
  git clone --filter=blob:none https://github.com/ggml-org/llama.cpp.git $Repo
}
Push-Location $Repo
try {
  git fetch origin $Commit
  git checkout --detach $Commit
  Write-Host "llama.cpp pinned to $Commit"
} finally { Pop-Location }
Write-Host "Source ready. Open project in Android Studio, install NDK and CMake, then build the debug APK."
