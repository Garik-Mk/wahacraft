# Compatible with Windows PowerShell 5.1. All external native commands are checked.
Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Stop'
$script:RepoUrl = 'https://github.com/Garik-Mk/wahacraft.git'
$script:RepoName = 'Garik-Mk/wahacraft'
$script:Agent = 'Garik-Mk/wahacraft-windows-launcher/1.0 (https://github.com/Garik-Mk/wahacraft)'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

function Confirm-Action {
    param([string]$Message, [bool]$Default = $true)
    $suffix = if ($Default) { '[Y/n]' } else { '[y/N]' }
    while ($true) {
        $answer = (Read-Host "$Message $suffix").Trim().ToLowerInvariant()
        if ($answer -eq '') { return $Default }
        if ($answer -in @('y','yes')) { return $true }
        if ($answer -in @('n','no')) { return $false }
    }
}

function Invoke-Native {
    param([string]$Program, [string[]]$Arguments)
    & $Program @Arguments | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "$Program exited with code $LASTEXITCODE." }
}

function Read-Native {
    param([string]$Program, [string[]]$Arguments)
    $result = & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program exited with code $LASTEXITCODE." }
    return (($result | Out-String).Trim())
}

function Refresh-ProcessPath {
    $paths = @($env:Path)
    foreach ($scope in @('Machine','User')) {
        $paths += [Environment]::GetEnvironmentVariable('Path', $scope)
    }
    $paths += @(
        (Join-Path $env:ProgramFiles 'Git\cmd'),
        (Join-Path $env:ProgramFiles 'GitHub CLI'),
        (Join-Path $env:LOCALAPPDATA 'Programs\Git\cmd'),
        (Join-Path $env:LOCALAPPDATA 'Programs\GitHub CLI')
    )
    $env:Path = (($paths | Where-Object { $_ } | ForEach-Object { $_ -split ';' } | Select-Object -Unique) -join ';')
}

function Find-Tool {
    param([string]$Name)
    $command = Get-Command $Name -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($command) { return $command.Source }
    return $null
}

function Install-Package {
    param([string]$Id)
    $winget = Find-Tool 'winget.exe'
    if (-not $winget) {
        throw "Windows Package Manager (winget) is missing. Install App Installer from Microsoft Store, then run Setup again."
    }
    Write-Host "Installing $Id through Windows Package Manager..." -ForegroundColor Cyan
    Invoke-Native $winget @('install','--id',$Id,'--exact','--source','winget','--accept-source-agreements','--accept-package-agreements')
    Refresh-ProcessPath
}

function Ensure-Tool {
    param([string]$Name, [string]$PackageId)
    Refresh-ProcessPath
    $path = Find-Tool $Name
    if (-not $path) {
        Install-Package $PackageId
        $path = Find-Tool $Name
    }
    if (-not $path) { throw "$Name was not found. Close this window and run Setup again." }
    return $path
}

function Find-Java21 {
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    foreach ($root in @(
        (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
        (Join-Path $env:ProgramFiles 'Java'),
        (Join-Path $env:ProgramFiles 'Microsoft'),
        (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium')
    )) {
        if (Test-Path -LiteralPath $root) {
            $candidates += @(Get-ChildItem -LiteralPath $root -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object FullName)
        }
    }
    $javac = Find-Tool 'javac.exe'
    if ($javac) { $candidates += (Split-Path -Parent (Split-Path -Parent $javac)) }
    foreach ($jdkHome in ($candidates | Select-Object -Unique)) {
        $compiler = Join-Path $jdkHome 'bin\javac.exe'
        if (-not (Test-Path -LiteralPath $compiler)) { continue }
        # Older PowerShell treats redirected native stderr as an error with Stop.
        $old = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            $version = (& $compiler -version 2>&1 | Out-String).Trim()
            $ok = ($LASTEXITCODE -eq 0 -and $version -match '(?m)^javac 21(?:\.|\s|$)')
        } finally { $ErrorActionPreference = $old }
        if ($ok -and (Test-Path -LiteralPath (Join-Path $jdkHome 'bin\java.exe'))) { return $jdkHome }
    }
    return $null
}

function Use-Java21 {
    param([switch]$Install)
    Refresh-ProcessPath
    $jdkHome = Find-Java21
    if (-not $jdkHome -and $Install) {
        Install-Package 'EclipseAdoptium.Temurin.21.JDK'
        $jdkHome = Find-Java21
    }
    if (-not $jdkHome) { throw 'Java 21 JDK was not found. Run Install-Wahacraft.cmd to repair the installation.' }
    $env:JAVA_HOME = $jdkHome
    $env:Path = "$(Join-Path $jdkHome 'bin');$env:Path"
    Write-Host "Java 21: $jdkHome" -ForegroundColor DarkGray
}

function Assert-Project {
    param([string]$Git, [string]$Project)
    if (-not (Test-Path -LiteralPath (Join-Path $Project '.git'))) { throw 'This directory is not a Wahacraft Git checkout.' }
    $origin = Read-Native $Git @('-C',$Project,'remote','get-url','origin')
    if ($origin -notmatch '^https://github\.com/Garik-Mk/wahacraft(?:\.git)?/?$') {
        throw "Unexpected origin: $origin. Expected $script:RepoUrl."
    }
    if (-not (Test-Path -LiteralPath (Join-Path $Project 'gradlew.bat'))) { throw 'Gradle wrapper is missing from the checkout.' }
}

function Get-UpdateStatus {
    param([string]$Git, [string]$Project, [string]$Upstream)
    $counts = (Read-Native $Git @('-C',$Project,'rev-list','--left-right','--count',"HEAD...${Upstream}")) -split '\s+'
    $ahead = [int]$counts[0]
    $behind = [int]$counts[1]
    $dirty = [bool](Read-Native $Git @('-C',$Project,'status','--porcelain','--untracked-files=normal'))
    $mode = if ($ahead -eq 0 -and $behind -eq 0) { 'current' }
        elseif ($ahead -eq 0 -and $behind -gt 0 -and -not $dirty) { 'fast-forward' }
        else { 'manual' }
    return [pscustomobject]@{ ahead = $ahead; behind = $behind; dirty = $dirty; mode = $mode }
}

function Enter-ProjectLock {
    param([string]$Project)
    $run = Join-Path $Project 'run'
    [void](New-Item -ItemType Directory -Path $run -Force)
    try {
        return [System.IO.File]::Open((Join-Path $run '.wahacraft-launch.lock'), 'OpenOrCreate', 'ReadWrite', 'None')
    } catch { throw 'Another Wahacraft setup or launcher is running, or its run directory is not writable. Close it and try again.' }
}

function Get-FileSha {
    param([string]$Path)
    return (Get-FileHash -LiteralPath $Path -Algorithm SHA512).Hash.ToLowerInvariant()
}

function Get-JsonFile {
    param([string]$Path)
    return (Get-Content -LiteralPath $Path -Raw | ConvertFrom-Json)
}

function Test-SafeJarName {
    param([string]$Name)
    return ($Name -match '^[a-zA-Z0-9][a-zA-Z0-9_.+\-]*\.jar$')
}

function Test-InstalledMods {
    param($State, [string]$ManifestHash, [string]$ModDir)
    if (-not $State -or $State.manifestHash -ne $ManifestHash) { return $false }
    foreach ($entry in @($State.files)) {
        if (-not (Test-SafeJarName $entry.filename)) { return $false }
        $target = Join-Path $ModDir $entry.filename
        if (-not (Test-Path -LiteralPath $target -PathType Leaf) -or (Get-FileSha $target) -ne $entry.sha512) { return $false }
    }
    return (@($State.files).Count -gt 0)
}

function Assert-NoDuplicateMods {
    param($Manifest, [string]$ModDir, [string[]]$Allowed)
    foreach ($file in @(Get-ChildItem -LiteralPath $ModDir -File -Filter '*.jar')) {
        foreach ($mod in @($Manifest.mods)) {
            if ($file.Name -match ('^' + [Regex]::Escape([string]$mod.filenamePrefix) + '[0-9]') -and $file.Name -notin $Allowed) {
                throw "An unmanaged or conflicting mod exists: $($file.FullName). Move it out of run\mods and retry. Setup will not delete your files."
            }
        }
        if ($file.Name -like 'geckolib*.jar') {
            throw "Duplicate GeckoLib JAR: $($file.FullName). Move it out of run\mods; Gradle already provides GeckoLib."
        }
    }
}

function Sync-RuntimeMods {
    param([string]$Project)
    $manifestPath = Join-Path $Project 'tools\windows\mods.lock.json'
    $manifest = Get-JsonFile $manifestPath
    $manifestHash = Get-FileSha $manifestPath
    $run = Join-Path $Project 'run'
    $modDir = Join-Path $run 'mods'
    $statePath = Join-Path $run '.wahacraft-mods.json'
    [void](New-Item -ItemType Directory -Path $modDir -Force)
    $state = $null
    if (Test-Path -LiteralPath $statePath) {
        try { $state = Get-JsonFile $statePath } catch { Write-Warning 'Dependency state is unreadable; verified files will be adopted again.' }
    }
    if (Test-InstalledMods $state $manifestHash $modDir) {
        Assert-NoDuplicateMods $manifest $modDir @($state.files | ForEach-Object filename)
        Write-Host 'Runtime mods are up to date.' -ForegroundColor Green
        return
    }

    Write-Host 'Checking pinned Create / Copycats+ dependencies...' -ForegroundColor Cyan
    $resolved = @()
    foreach ($mod in @($manifest.mods)) {
        $projectId = [Uri]::EscapeDataString([string]$mod.project)
        $versionId = [Uri]::EscapeDataString([string]$mod.version)
        $version = Invoke-RestMethod -Uri "https://api.modrinth.com/v2/project/$projectId/version/$versionId" -UserAgent $script:Agent -TimeoutSec 60
        if (($version.id -ne $mod.version -and $version.version_number -ne $mod.version) -or
            $manifest.minecraft -notin @($version.game_versions) -or $manifest.loader -notin @($version.loaders)) {
            throw "Incompatible or unexpected Modrinth version for $($mod.project). Update the pinned manifest."
        }
        $primary = @($version.files | Where-Object { $_.primary -and $_.filename -like '*.jar' })
        if ($primary.Count -ne 1) { throw "Expected exactly one primary JAR for $($mod.project)." }
        $jar = $primary[0]
        $uri = [Uri]$jar.url
        if (-not (Test-SafeJarName $jar.filename) -or $uri.Scheme -ne 'https' -or $uri.Host -ne 'cdn.modrinth.com' -or
            $jar.hashes.sha512 -notmatch '^[0-9a-fA-F]{128}$') { throw "Invalid file metadata for $($mod.project)." }
        $resolved += [pscustomobject]@{ version = $version; jar = $jar }
    }
    foreach ($entry in $resolved) {
        foreach ($dep in @($entry.version.dependencies | Where-Object { $_.dependency_type -eq 'required' })) {
            $present = @($resolved | Where-Object {
                if ($dep.version_id) { $_.version.id -eq $dep.version_id }
                else { $dep.project_id -and $_.version.project_id -eq $dep.project_id }
            })
            if ($present.Count -eq 0) {
                throw "A required dependency is not pinned for $($entry.version.name): project=$($dep.project_id), version=$($dep.version_id). Ask the maintainer to update mods.lock.json."
            }
        }
    }

    $oldNames = @()
    if ($state) {
        foreach ($entry in @($state.files)) {
            if (Test-SafeJarName $entry.filename) {
                $oldPath = Join-Path $modDir $entry.filename
                if (Test-Path -LiteralPath $oldPath -PathType Leaf) {
                    if ((Get-FileSha $oldPath) -eq $entry.sha512) { $oldNames += $entry.filename }
                }
            }
        }
    }
    $newNames = @($resolved | ForEach-Object { $_.jar.filename })
    Assert-NoDuplicateMods $manifest $modDir @($oldNames + $newNames)
    $temp = Join-Path $run ("mod-stage-" + [Guid]::NewGuid().ToString('N'))
    [void](New-Item -ItemType Directory -Path $temp)
    try {
        $records = @()
        foreach ($entry in $resolved) {
            $jar = $entry.jar
            $hash = $jar.hashes.sha512.ToLowerInvariant()
            $target = Join-Path $modDir $jar.filename
            if (Test-Path -LiteralPath $target -PathType Leaf) {
                if ((Get-FileSha $target) -ne $hash) {
                    throw "Unexpected contents for $target. Move it out of the mods folder and retry."
                }
            } else {
                Write-Host "Downloading $($jar.filename)..."
                $download = Join-Path $temp $jar.filename
                Invoke-WebRequest -Uri $jar.url -UserAgent $script:Agent -UseBasicParsing -OutFile $download -TimeoutSec 600
                if ((Get-FileSha $download) -ne $hash) { throw "SHA-512 verification failed for $($jar.filename)." }
            }
            $records += [pscustomobject]@{ filename = $jar.filename; sha512 = $hash; versionId = $entry.version.id }
        }
        # Download and verify all files before moving any previous managed JARs.
        # Keep old versions outside mods; never touch arbitrary user-installed JARs.
        $backup = Join-Path $run ('mod-backups\' + [Guid]::NewGuid().ToString('N'))
        $moved = @()
        $installed = @()
        try {
            foreach ($name in @($oldNames | Where-Object { $_ -notin $newNames })) {
                [void](New-Item -ItemType Directory -Path $backup -Force)
                Move-Item -LiteralPath (Join-Path $modDir $name) -Destination (Join-Path $backup $name)
                $moved += $name
            }
            foreach ($jar in @(Get-ChildItem -LiteralPath $temp -File)) {
                Move-Item -LiteralPath $jar.FullName -Destination (Join-Path $modDir $jar.Name)
                $installed += $jar.Name
            }
            $newState = [pscustomobject]@{ manifestHash = $manifestHash; files = $records }
            $newState | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath (Join-Path $temp 'state.json') -Encoding UTF8
            Move-Item -LiteralPath (Join-Path $temp 'state.json') -Destination $statePath -Force
        } catch {
            foreach ($name in $installed) { Remove-Item -LiteralPath (Join-Path $modDir $name) -Force -ErrorAction SilentlyContinue }
            foreach ($name in $moved) { Move-Item -LiteralPath (Join-Path $backup $name) -Destination (Join-Path $modDir $name) -ErrorAction SilentlyContinue }
            throw
        }
        Write-Host 'Runtime dependencies installed and verified.' -ForegroundColor Green
    } finally {
        Remove-Item -LiteralPath $temp -Recurse -Force -ErrorAction SilentlyContinue
    }
}
