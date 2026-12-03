param(
    [string]$Sha = '',
    [string]$Repo = '',
    [switch]$Wait,
    [int]$PollSeconds = 15,
    [int]$TimeoutSeconds = 900,
    [int]$TailLines = 120
)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot

function Resolve-GitExe {
    $portable = 'C:\Users\b3322\AppData\Local\Programs\MinGit\cmd\git.exe'
    if (Test-Path -LiteralPath $portable) { return $portable }
    return 'git'
}

$git = Resolve-GitExe
if (-not $Sha) {
    $Sha = (& $git -C $project rev-parse HEAD).Trim()
} elseif ($Sha.Length -lt 40) {
    $resolved = (& $git -C $project rev-parse $Sha 2>$null)
    if ($LASTEXITCODE -eq 0 -and $resolved) { $Sha = $resolved.Trim() }
}
if (-not $Repo) {
    $remote = (& $git -C $project remote get-url origin).Trim()
    if ($remote -match 'github\.com[:/]([^/]+/[^/.]+?)(?:\.git)?$') {
        $Repo = $Matches[1]
    } else {
        $Repo = 'a3322505a-sys/guitar-practice'
    }
}

$token = $env:GITHUB_PAT_TOKEN
if (-not $token) { $token = $env:GH_TOKEN }
if (-not $token) { $token = $env:GITHUB_TOKEN }

$headers = @{
    'User-Agent'           = 'guitar-practice-ci-watch'
    'Accept'               = 'application/vnd.github+json'
    'X-GitHub-Api-Version' = '2022-11-28'
}
if ($token) {
    $headers['Authorization'] = "Bearer $token"
}

function Invoke-GitHubApi {
    param(
        [Parameter(Mandatory)][string]$Uri,
        [int]$TimeoutSec = 25,
        [int]$MaxRetries = 3
    )
    for ($attempt = 1; $attempt -le $MaxRetries; $attempt++) {
        try {
            return Invoke-RestMethod -Uri $Uri -Headers $headers -TimeoutSec $TimeoutSec
        } catch {
            if ($attempt -ge $MaxRetries) { throw }
            Write-Host "[ci-watch] 网络瞬断重试 ($attempt/$MaxRetries): $($_.Exception.Message)"
            Start-Sleep -Seconds (2 * $attempt)
        }
    }
}

function Get-TargetRun {
    param([string]$TargetSha)
    $uri = "https://api.github.com/repos/$Repo/actions/runs?head_sha=$TargetSha&per_page=5"
    $resp = Invoke-GitHubApi -Uri $uri -TimeoutSec 20
    if ($resp.workflow_runs -and $resp.workflow_runs.Count -gt 0) {
        return $resp.workflow_runs[0]
    }
    return $null
}

function Show-FailedJobLogs {
    param([object[]]$Jobs)
    foreach ($job in ($Jobs | Where-Object { $_.conclusion -in @('failure', 'timed_out', 'cancelled') })) {
        Write-Host ""
        Write-Host "================ FAILED JOB: $($job.name) (id=$($job.id)) ================"
        $failedSteps = @($job.steps | Where-Object { $_.conclusion -eq 'failure' })
        foreach ($st in $failedSteps) {
            Write-Host "Failed step #$($st.number): $($st.name)"
        }
        if (-not $token) {
            Write-Warning "GITHUB_PAT_TOKEN 未设置，无法拉取详细日志；请打开 $($job.html_url)"
            continue
        }
        try {
            $logUri = "https://api.github.com/repos/$Repo/actions/jobs/$($job.id)/logs"
            $rawLog = Invoke-GitHubApi -Uri $logUri -TimeoutSec 30
            $lines = @($rawLog -split "`r?`n")
            $hits = @()
            for ($i = 0; $i -lt $lines.Count; $i++) {
                if ($lines[$i] -match '(^|\s)(FAILED|FAILURE:|Error:|e: file://|AssertionError|Exception|FAIL:|Process .* finished with non-zero|Execution failed for task)') {
                    $hits += $i
                }
            }
            if ($hits.Count -gt 0) {
                Write-Host "--- Key Error Matches (up to 40 lines) ---"
                $shown = [System.Collections.Generic.HashSet[int]]::new()
                $printed = 0
                foreach ($idx in $hits) {
                    $start = [math]::Max(0, $idx - 1)
                    $end = [math]::Min($lines.Count - 1, $idx + 3)
                    for ($j = $start; $j -le $end; $j++) {
                        if ($shown.Add($j)) {
                            Write-Host $lines[$j]
                            $printed++
                            if ($printed -ge 40) { break }
                        }
                    }
                    if ($printed -ge 40) { break }
                }
            }
            Write-Host "--- Log Tail (last $TailLines lines) ---"
            $tailStart = [math]::Max(0, $lines.Count - $TailLines)
            for ($k = $tailStart; $k -lt $lines.Count; $k++) {
                Write-Host $lines[$k]
            }
        } catch {
            Write-Warning "拉取 Job $($job.id) 日志失败: $($_.Exception.Message)"
        }
    }
}

$deadline = (Get-Date).AddSeconds($TimeoutSeconds)
$run = $null
while ($true) {
    $run = Get-TargetRun -TargetSha $Sha
    if ($null -eq $run) {
        if (-not $Wait -or (Get-Date) -ge $deadline) {
            Write-Error "未找到提交 $($Sha.Substring(0, [math]::Min(7, $Sha.Length))) 对应的 GitHub Actions 运行记录。"
            exit 2
        }
        Write-Host "[ci-watch] 等待 GitHub Actions 触发 run (sha=$($Sha.Substring(0,7)))..."
        Start-Sleep -Seconds $PollSeconds
        continue
    }

    $jobsResp = Invoke-GitHubApi -Uri "https://api.github.com/repos/$Repo/actions/runs/$($run.id)/jobs" -TimeoutSec 20
    $jobs = @($jobsResp.jobs)
    $jobSummary = ($jobs | ForEach-Object {
        $st = if ($_.conclusion) { $_.conclusion } else { $_.status }
        "$($_.name)=$st"
    }) -join ', '
    Write-Host ("[ci-watch] Run {0} | sha={1} | status={2} | conclusion={3} | jobs: {4}" -f $run.id, $Sha.Substring(0,7), $run.status, ($run.conclusion ?? '-'), $jobSummary)

    if ($run.status -eq 'completed' -or -not $Wait) {
        break
    }
    if ((Get-Date) -ge $deadline) {
        Write-Warning "[ci-watch] 等待超时（${TimeoutSeconds}s），当前链接：$($run.html_url)"
        exit 3
    }
    Start-Sleep -Seconds $PollSeconds
}

Write-Host "Run URL: $($run.html_url)"
foreach ($j in $jobs) {
    $dur = ''
    if ($j.started_at -and $j.completed_at) {
        $dur = " ($([math]::Round(([datetime]$j.completed_at - [datetime]$j.started_at).TotalSeconds, 0))s)"
    }
    Write-Host ("  - {0}: {1}/{2}{3}" -f $j.name, $j.status, ($j.conclusion ?? '-'), $dur)
}

if ($run.status -ne 'completed') {
    exit 0
}

if ($run.conclusion -eq 'success') {
    try {
        $rel = Invoke-GitHubApi -Uri "https://api.github.com/repos/$Repo/releases/latest" -TimeoutSec 15
        Write-Host ""
        Write-Host "Latest Release: $($rel.tag_name) ($($rel.html_url))"
        foreach ($asset in @($rel.assets)) {
            $mb = [math]::Round($asset.size / 1MB, 2)
            Write-Host "  APK 直链 ($mb MB): $($asset.browser_download_url)"
        }
    } catch {
        Write-Host "提示：尚未查询到 Latest Release（可能尚未发布或为非 main 分支）。"
    }
    exit 0
}

Show-FailedJobLogs -Jobs $jobs
exit 1
