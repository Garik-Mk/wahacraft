param([switch]$SkipUpdate)

. (Join-Path $PSScriptRoot 'Common.ps1')
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$lock = $null
try {
    Write-Host '=== WAHACRAFT / LAUNCHER ===' -ForegroundColor Cyan
    Refresh-ProcessPath
    $git = Find-Tool 'git.exe'
    if (-not $git) { throw 'Git is missing. Run Install-Wahacraft.cmd.' }
    Assert-Project $git $project
    $lock = Enter-ProjectLock $project
    Use-Java21

    $localHead = Read-Native $git @('-C',$project,'rev-parse','--short','HEAD')
    Write-Host "Installed revision: $localHead"

    if (-not $SkipUpdate) {
        $upstream = $null
        try {
            $check = Read-Native $git @('-C',$project,'rev-parse','--abbrev-ref','--symbolic-full-name','@{upstream}')
            if ($check -match '^origin/.+') { $upstream = $check }
        } catch { $upstream = $null }
        if (-not $upstream) {
            Write-Warning 'No origin tracking branch is configured. Automatic updates are disabled for this checkout.'
            if (-not (Confirm-Action 'Launch the current local version?' $true)) { exit 0 }
        } else {
            Write-Host "Checking GitHub ($upstream)..."
            $online = $true
            $previousPrompt = $env:GIT_TERMINAL_PROMPT
            try {
                $env:GIT_TERMINAL_PROMPT = '0'
                Invoke-Native $git @('-C',$project,'fetch','--no-tags','origin')
            } catch {
                Write-Warning "Cannot check GitHub: $($_.Exception.Message)"
                $online = $false
            } finally { $env:GIT_TERMINAL_PROMPT = $previousPrompt }
            if (-not $online) {
                if (-not (Confirm-Action 'Launch the current local version without updating?' $true)) { exit 0 }
            } else {
                $remoteHead = Read-Native $git @('-C',$project,'rev-parse','--short',$upstream)
                $status = Get-UpdateStatus $git $project $upstream
                $ahead = $status.ahead
                $behind = $status.behind
                $dirty = $status.dirty
                Write-Host "GitHub revision: $remoteHead"
                if ($status.mode -eq 'current') {
                    Write-Host 'You are on the latest GitHub revision.' -ForegroundColor Green
                    if ($dirty) { Write-Warning 'There are local uncommitted changes. They will not be modified.' }
                } elseif ($status.mode -eq 'fast-forward') {
                    Write-Host "Update available: $behind new commit(s)." -ForegroundColor Yellow
                    if (Confirm-Action 'Update now? Existing run/saves will not be deleted; back up valuable worlds before changing versions.' $true) {
                        Invoke-Native $git @('-C',$project,'merge','--ff-only',$upstream)
                        Write-Host 'Project updated successfully.' -ForegroundColor Green
                        # Load the fresh dependency code/manifest after updating.
                        . (Join-Path $PSScriptRoot 'Common.ps1')
                    } else {
                        Write-Host 'Keeping the installed revision.'
                    }
                } else {
                    Write-Warning "Local changes or commits prevent automatic update (ahead=$ahead, behind=$behind, dirty=$dirty)."
                    Write-Host 'No reset, stash, pull or force-push will be performed. Commit/push your work or resolve divergence manually.'
                    if (-not (Confirm-Action 'Launch your local working version?' $true)) { exit 0 }
                }
            }
        }
    }

    Sync-RuntimeMods $project
    Write-Host
    Write-Host 'Starting Minecraft...' -ForegroundColor Cyan
    Push-Location -LiteralPath $project
    try {
        Invoke-Native (Join-Path $project 'gradlew.bat') @('runClient')
    } finally { Pop-Location }
    exit 0
} catch {
    Write-Host
    Write-Host "Launcher error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "Game logs: $(Join-Path $project 'run\logs')"
    exit 1
} finally {
    if ($lock) { $lock.Dispose() }
}
