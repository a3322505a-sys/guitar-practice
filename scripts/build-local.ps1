param([Parameter(ValueFromRemainingArguments=$true)][string[]]$Tasks)
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    $toolchainRoot = 'C:\Users\b3322\Documents\Codex\projects\001\work\toolchain\jdk17'
    $candidates = @($toolchainRoot)
    if (Test-Path $toolchainRoot) {
        $candidates += (Get-ChildItem -Path $toolchainRoot -Directory -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName)
    }
    $found = $candidates | Where-Object { Test-Path (Join-Path $_ 'bin\java.exe') } | Select-Object -First 1
    if ($found) { $env:JAVA_HOME = $found }
}
if ($env:JAVA_HOME) { $env:PATH = "$env:JAVA_HOME\bin;$env:PATH" }
if (-not $env:ANDROID_HOME -and $env:ANDROID_SDK_ROOT) { $env:ANDROID_HOME = $env:ANDROID_SDK_ROOT }
if (-not $Tasks) { $Tasks = @(':app:assembleRelease') }
Push-Location -LiteralPath $project
try { & .\gradlew.bat @Tasks; $result = $LASTEXITCODE } finally { Pop-Location }
exit $result
