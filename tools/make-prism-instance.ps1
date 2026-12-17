# Creates (or refreshes) a Prism Launcher instance "Spirit Arts (Fabric 1.21.1)" with this mod and Fabric API.
# Run again after a rebuild to copy the new mod jar in. Worlds and settings in the instance are kept.
$ErrorActionPreference = 'Stop'
$inst = Join-Path $env:APPDATA 'PrismLauncher\instances\SpiritArts'
$mods = Join-Path $inst 'minecraft\mods'
$version = ((Get-Content (Join-Path $PSScriptRoot '..\gradle.properties')) -match '^mod_version=' -replace 'mod_version=','').Trim()
$modJar = Join-Path $PSScriptRoot "..\build\libs\spirit-arts-$version.jar"
$fabricApi = Join-Path $env:USERPROFILE '.gradle\caches\modules-2\files-2.1\net.fabricmc.fabric-api\fabric-api\0.116.8+1.21.1\7bb69655470af3afa456bb2b6e984c87fdfacf47\fabric-api-0.116.8+1.21.1.jar'

foreach ($f in @($modJar, $fabricApi)) { if (-not (Test-Path $f)) { throw "Missing: $f" } }
New-Item -ItemType Directory -Force $mods | Out-Null

$cfg = Join-Path $inst 'instance.cfg'
if (-not (Test-Path $cfg)) {
    $javaPath = Join-Path $env:APPDATA 'PrismLauncher\java\java-runtime-delta\bin\javaw.exe'
    $lines = @(
        '[General]',
        'InstanceType=OneSix',
        'ConfigVersion=1.3',
        'name=Spirit Arts (Fabric 1.21.1)',
        'iconKey=default',
        'OverrideMemory=true',
        'MinMemAlloc=1024',
        'MaxMemAlloc=4096'
    )
    if (Test-Path $javaPath) {
        $lines += 'OverrideJavaLocation=true'
        $lines += 'JavaPath=' + ($javaPath -replace '\\', '/')
    }
    [IO.File]::WriteAllText($cfg, ($lines -join "`n") + "`n")
    $pack = @'
{
    "components": [
        { "uid": "net.minecraft", "version": "1.21.1", "important": true },
        { "uid": "net.fabricmc.intermediary", "version": "1.21.1", "dependencyOnly": true },
        { "uid": "net.fabricmc.fabric-loader", "version": "0.19.4" }
    ],
    "formatVersion": 1
}
'@
    [IO.File]::WriteAllText((Join-Path $inst 'mmc-pack.json'), $pack)
    Write-Host 'Created instance: Spirit Arts (Fabric 1.21.1)'
}

# Keep an existing instance's Fabric Loader up to date (All the Heads needs 0.19.4 or later).
$packFile = Join-Path $inst 'mmc-pack.json'
$packText = [IO.File]::ReadAllText($packFile)
$newPack = [regex]::Replace($packText, '("uid":\s*"net\.fabricmc\.fabric-loader",\s*"version":\s*")[^"]+(")', '${1}0.19.4${2}')
if ($newPack -ne $packText) { [IO.File]::WriteAllText($packFile, $newPack); Write-Host 'Fabric Loader set to 0.19.4' }

Get-ChildItem $mods -Filter 'spirit-arts-*.jar' | Remove-Item -Force
Copy-Item $modJar $mods -Force
Copy-Item $fabricApi $mods -Force
Write-Host "Mods folder: $mods"
Get-ChildItem $mods | ForEach-Object { Write-Host ('  ' + $_.Name) }
