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
$isControlOnly = ($Tasks | Where-Object { $_ -notmatch '^--(stop|status|version|help)$' }).Count -eq 0
$finalArgs = [System.Collections.Generic.List[string]]::new()
foreach ($t in $Tasks) { $finalArgs.Add($t) }
if (-not $isControlOnly) {
    try {
        $os = Get-CimInstance Win32_OperatingSystem
        $freeRamGb = [math]::Round($os.FreePhysicalMemory / 1MB, 2)
        $totalRamGb = [math]::Round($os.TotalVisibleMemorySize / 1MB, 2)
        $commitPct = [math]::Round((($os.TotalVirtualMemorySize - $os.FreeVirtualMemory) / $os.TotalVirtualMemorySize) * 100, 1)
        Write-Host ("[build-local] Free RAM: {0} / {1} GB | System Commit: {2}%" -f $freeRamGb, $totalRamGb, $commitPct)
        if ($freeRamGb -lt 1.5 -or $commitPct -gt 85) {
            Write-Warning "[build-local] Low memory detected (Free RAM < 1.5 GB or Commit > 85%). Prefer targeted tests locally or offload full verification to CI."
        }
    } catch {}
    $hasDaemonFlag = ($Tasks | Where-Object { $_ -in @('--daemon', '--no-daemon') }).Count -gt 0
    $hasWorkersFlag = ($Tasks | Where-Object { $_ -match '^--max-workers' }).Count -gt 0
    $hasConsoleFlag = ($Tasks | Where-Object { $_ -match '^--console' }).Count -gt 0
    $hasKotlinStrategy = ($Tasks | Where-Object { $_ -match '^-[DP]kotlin\.compiler\.execution\.strategy=' }).Count -gt 0
    $hasTestHeap = ($Tasks | Where-Object { $_ -match '^-PguitarTestMaxHeap=' }).Count -gt 0
    if (-not $hasDaemonFlag) { $finalArgs.Add('--no-daemon') }
    if (-not $hasWorkersFlag) { $finalArgs.Add('--max-workers=2') }
    if (-not $hasConsoleFlag) { $finalArgs.Add('--console=plain') }
    if (-not $hasKotlinStrategy) { $finalArgs.Add('-Pkotlin.compiler.execution.strategy=in-process') }
    if (-not $hasTestHeap) { $finalArgs.Add('-PguitarTestMaxHeap=1536m') }
}
Push-Location -LiteralPath $project
try { & .\gradlew.bat @finalArgs; $result = $LASTEXITCODE } finally { Pop-Location }
exit $result
