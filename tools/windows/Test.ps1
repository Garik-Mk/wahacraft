# Lightweight tests using a temporary Git repo; optional real downloads.
param([switch]$Online)
. (Join-Path $PSScriptRoot 'Common.ps1')

function Assert-Equal {
    param($Actual, $Expected, [string]$Label)
    if ($Actual -ne $Expected) { throw "$Label expected [$Expected], got [$Actual]." }
    Write-Host "PASS: $Label" -ForegroundColor Green
}

$git = Find-Tool 'git.exe'
if (-not $git) { throw 'Git for Windows is required for these tests.' }
foreach ($file in @(Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.ps1' -File)) {
    $tokens = $null
    $errors = $null
    [void][System.Management.Automation.Language.Parser]::ParseFile($file.FullName, [ref]$tokens, [ref]$errors)
    Assert-Equal @($errors).Count 0 "PowerShell parses $($file.Name)"
}
$root = Join-Path ([IO.Path]::GetTempPath()) ('wahacraft-test-' + [Guid]::NewGuid().ToString('N'))
[void](New-Item -ItemType Directory -Path $root)
try {
    Invoke-Native $git @('-C',$root,'init','-b','main')
    Invoke-Native $git @('-C',$root,'config','user.name','Test')
    Invoke-Native $git @('-C',$root,'config','user.email','test@example.invalid')
    Invoke-Native $git @('-C',$root,'config','commit.gpgsign','false')
    'one' | Set-Content -LiteralPath (Join-Path $root 'one.txt')
    Invoke-Native $git @('-C',$root,'add','one.txt')
    Invoke-Native $git @('-C',$root,'commit','-m','first')
    Invoke-Native $git @('-C',$root,'branch','remote-test')
    Assert-Equal (Get-UpdateStatus $git $root 'remote-test').mode 'current' 'Equal commits'
    Invoke-Native $git @('-C',$root,'switch','remote-test')
    'two' | Set-Content -LiteralPath (Join-Path $root 'two.txt')
    Invoke-Native $git @('-C',$root,'add','two.txt')
    Invoke-Native $git @('-C',$root,'commit','-m','remote update')
    Invoke-Native $git @('-C',$root,'switch','main')
    Assert-Equal (Get-UpdateStatus $git $root 'remote-test').mode 'fast-forward' 'Clean branch behind upstream'
    'unsaved work' | Set-Content -LiteralPath (Join-Path $root 'one.txt')
    Assert-Equal (Get-UpdateStatus $git $root 'remote-test').mode 'manual' 'Tracked local edits block update'
    Invoke-Native $git @('-C',$root,'restore','one.txt')
    'new work' | Set-Content -LiteralPath (Join-Path $root 'local.txt')
    Assert-Equal (Get-UpdateStatus $git $root 'remote-test').mode 'manual' 'Untracked files block update'
    Invoke-Native $git @('-C',$root,'add','local.txt')
    Invoke-Native $git @('-C',$root,'commit','-m','local edit')
    Assert-Equal (Get-UpdateStatus $git $root 'remote-test').mode 'manual' 'Diverged branch blocks update'

    $modDir = Join-Path $root 'mods'
    [void](New-Item -ItemType Directory -Path $modDir)
    $jar = Join-Path $modDir 'create-test.jar'
    'stub' | Set-Content -LiteralPath $jar
    $state = [pscustomobject]@{
        manifestHash = 'test'
        files = @([pscustomobject]@{ filename = 'create-test.jar'; sha512 = (Get-FileSha $jar) })
    }
    Assert-Equal (Test-InstalledMods $state 'test' $modDir) $true 'Matching local dependency cache'
    Assert-Equal (Test-InstalledMods $state 'changed' $modDir) $false 'Updated manifest invalidates cache'
    'corrupted' | Set-Content -LiteralPath $jar
    Assert-Equal (Test-InstalledMods $state 'test' $modDir) $false 'Changed JAR invalidates cache'
    Assert-Equal (Test-SafeJarName '..\escape.jar') $false 'Unsafe JAR filename rejected'
    if ($Online) {
        $downloadProject = Join-Path $root 'download-test'
        $manifestDir = Join-Path $downloadProject 'tools\windows'
        [void](New-Item -ItemType Directory -Path $manifestDir -Force)
        Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'mods.lock.json') -Destination $manifestDir
        Sync-RuntimeMods $downloadProject
        $downloadState = Get-JsonFile (Join-Path $downloadProject 'run\.wahacraft-mods.json')
        $manifest = Get-JsonFile (Join-Path $manifestDir 'mods.lock.json')
        Assert-Equal @($downloadState.files).Count @($manifest.mods).Count 'All pinned Modrinth runtime mods installed'
        Sync-RuntimeMods $downloadProject
        Write-Host 'PASS: Real Modrinth downloads and cache reuse' -ForegroundColor Green
    }
    Write-Host 'All tests passed.' -ForegroundColor Green
} finally {
    Remove-Item -LiteralPath $root -Recurse -Force -ErrorAction SilentlyContinue
}
