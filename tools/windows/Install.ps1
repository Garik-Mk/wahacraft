param(
    [string]$InstallPath,
    [string]$Branch
)

. (Join-Path $PSScriptRoot 'Common.ps1')
$lock = $null
try {
    Write-Host '=== WAHACRAFT / SETUP ===' -ForegroundColor Cyan
    Write-Host 'Installs a source checkout and prepares the Minecraft development client.'
    Write-Host 'GitHub login is optional for download, required for collaborator push access.'
    Write-Host

    if (-not $InstallPath) {
        $defaultPath = Join-Path $env:USERPROFILE 'Wahacraft'
        $answer = Read-Host "Installation folder [$defaultPath]"
        $InstallPath = if ($answer.Trim()) { $answer.Trim().Trim('"') } else { $defaultPath }
    }
    $InstallPath = [IO.Path]::GetFullPath([Environment]::ExpandEnvironmentVariables($InstallPath))
    if (-not $Branch) {
        $answer = Read-Host 'Git branch [main] (enter a test branch only if requested by the maintainer)'
        $Branch = if ($answer.Trim()) { $answer.Trim() } else { 'main' }
    }
    if ($Branch.StartsWith('-')) { throw 'Invalid branch name.' }

    $git = Ensure-Tool 'git.exe' 'Git.Git'
    Invoke-Native $git @('check-ref-format','--branch',$Branch)
    Use-Java21 -Install

    $account = $null
    $canPush = $false
    if (Confirm-Action 'Sign in to GitHub to check collaborator access?' $true) {
        $gh = Ensure-Tool 'gh.exe' 'GitHub.cli'
        # Do not select an unrelated token supplied to the parent shell.
        Remove-Item Env:GH_TOKEN, Env:GITHUB_TOKEN -ErrorAction SilentlyContinue
        $env:GH_HOST = 'github.com'
        Remove-Item Env:GH_PROMPT_DISABLED -ErrorAction SilentlyContinue
        $signedIn = $false
        try {
            & $gh auth status --hostname github.com *> $null
            $signedIn = ($LASTEXITCODE -eq 0)
        } catch { $signedIn = $false }
        if ($signedIn) {
            $currentUser = Read-Native $gh @('api','--hostname','github.com','user','--jq','.login')
            Write-Host "GitHub account on this computer: $currentUser"
            if (-not (Confirm-Action "Use $currentUser?" $true)) { $signedIn = $false }
        }
        if (-not $signedIn) {
            Write-Host 'Complete the one-time code / sign-in in the official GitHub browser page.'
            Invoke-Native $gh @('auth','login','--hostname','github.com','--git-protocol','https','--web')
        }
        $account = (Read-Native $gh @('api','--hostname','github.com','user')) | ConvertFrom-Json
        $permission = Read-Native $gh @('api','--hostname','github.com',"repos/$script:RepoName",'--jq','.permissions.push')
        if ($permission -notin @('true','false')) { throw 'GitHub did not return a valid push permission. Retry login or install without signing in.' }
        $canPush = ($permission -eq 'true')
        if ($canPush) {
            Write-Host "Collaborator detected: $($account.login)" -ForegroundColor Green
            Write-Host 'GitHub CLI will configure the Git credential helper for github.com on this Windows account.'
            if (-not (Confirm-Action 'Configure authenticated Git push access?' $true)) { $canPush = $false }
            else { Invoke-Native $gh @('auth','setup-git','--hostname','github.com') }
        } else {
            Write-Host "Read-only repository access: $($account.login)" -ForegroundColor Yellow
        }
    } else {
        Write-Host 'Guest installation: public repository, pull/launch only.'
    }

    if (Test-Path -LiteralPath $InstallPath) {
        if (-not (Test-Path -LiteralPath $InstallPath -PathType Container)) { throw 'Installation location is a file.' }
        if (Test-Path -LiteralPath (Join-Path $InstallPath '.git')) {
            Assert-Project $git $InstallPath
            Write-Host 'Using existing checkout. No reset, branch switch or automatic pull will be performed.' -ForegroundColor Yellow
        } elseif (@(Get-ChildItem -LiteralPath $InstallPath -Force).Count -gt 0) {
            throw 'The selected folder is not empty and is not a Wahacraft Git checkout. Choose a different folder.'
        } else {
            Invoke-Native $git @('clone','--branch',$Branch,'--',$script:RepoUrl,$InstallPath)
        }
    } else {
        $parent = Split-Path -Parent $InstallPath
        [void](New-Item -ItemType Directory -Path $parent -Force)
        Invoke-Native $git @('clone','--branch',$Branch,'--',$script:RepoUrl,$InstallPath)
    }
    Assert-Project $git $InstallPath
    if (-not (Test-Path -LiteralPath (Join-Path $InstallPath 'Launch-Wahacraft.cmd'))) {
        throw 'This checkout does not yet contain the launcher. Choose the launcher test branch, or update after it is merged into main.'
    }
    $lock = Enter-ProjectLock $InstallPath

    # Identity and push policy apply only to this repository.
    if ($canPush) {
        Invoke-Native $git @('-C',$InstallPath,'config','--local','user.name',[string]$account.login)
        $email = "$($account.id)+$($account.login)@users.noreply.github.com"
        Invoke-Native $git @('-C',$InstallPath,'config','--local','user.email',$email)
        Invoke-Native $git @('-C',$InstallPath,'config','--local','push.default','simple')
        Invoke-Native $git @('-C',$InstallPath,'config','--local','--replace-all','remote.origin.pushurl',$script:RepoUrl)
        $access = 'collaborator'
    } else {
        # This is only a local accident-prevention guard. GitHub enforces actual permissions.
        Invoke-Native $git @('-C',$InstallPath,'config','--local','--replace-all','remote.origin.pushurl','disabled://wahacraft-read-only')
        $access = 'read-only'
    }
    Invoke-Native $git @('-C',$InstallPath,'config','--local','wahacraft.access',$access)

    # Use the checked-out manifest so install and launcher share the same pins.
    Sync-RuntimeMods $InstallPath
    Write-Host 'Preparing the project. First-time Gradle downloads can take several minutes.' -ForegroundColor Cyan
    Push-Location -LiteralPath $InstallPath
    try {
        Invoke-Native (Join-Path $InstallPath 'gradlew.bat') @('classes')
    } finally { Pop-Location }

    $desktop = [Environment]::GetFolderPath('Desktop')
    if ($desktop -and (Test-Path -LiteralPath $desktop -PathType Container)) {
        try {
            $shell = New-Object -ComObject WScript.Shell
            $shortcut = $shell.CreateShortcut((Join-Path $desktop 'Wahacraft.lnk'))
            $shortcut.TargetPath = Join-Path $InstallPath 'Launch-Wahacraft.cmd'
            $shortcut.WorkingDirectory = $InstallPath
            $shortcut.Description = 'Launch Wahacraft and check GitHub updates'
            $shortcut.Save()
            Write-Host 'Created desktop shortcut: Wahacraft' -ForegroundColor Green
        } catch { Write-Warning "Could not create the optional desktop shortcut: $_" }
    }

    Write-Host
    Write-Host "Setup complete: $InstallPath" -ForegroundColor Green
    Write-Host "Repository access: $access"
    Write-Host 'Use the Wahacraft desktop shortcut or Launch-Wahacraft.cmd.'
    Write-Host 'The first game launch may download additional Minecraft assets.'
    $lock.Dispose()
    $lock = $null
    if (Confirm-Action 'Launch the game now?' $true) {
        & (Join-Path $InstallPath 'Launch-Wahacraft.cmd')
        if ($LASTEXITCODE -ne 0) { throw 'Launcher finished with an error.' }
    }
    exit 0
} catch {
    Write-Host
    Write-Host "Setup error: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
} finally {
    if ($lock) { $lock.Dispose() }
}
