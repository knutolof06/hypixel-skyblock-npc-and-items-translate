# Modu versions/ klasorundeki her Minecraft surumu icin derler, jar dosyalarini tek klasore toplar.
#   .\build-all.ps1
#   .\build-all.ps1 -Versions 26.3 -OutputDir D:\jarlar
param(
    [string[]] $Versions = (Get-ChildItem "$PSScriptRoot\versions\*.properties").BaseName,
    [string] $OutputDir = "$([Environment]::GetFolderPath('Desktop'))\npc-mods"
)

if (Test-Path "$PSScriptRoot\oracleJdk-26\bin\java.exe") { $env:JAVA_HOME = "$PSScriptRoot\oracleJdk-26" }
$ModVersion = (Select-String -Path "$PSScriptRoot\gradle.properties" -Pattern '^mod_version=(.+)$').Matches[0].Groups[1].Value.Trim()

# Windows masaustundeki klasorleri "salt okunur" isaretliyor ve Gradle bunlari silemiyor.
# Ara dosyalar bu yuzden masaustunun disinda tutulur.
$Work = "$env:LOCALAPPDATA\npc-translator-build"
New-Item -ItemType Directory -Force $OutputDir, $Work | Out-Null

$Failed = @()
foreach ($mc in $Versions) {
    Write-Host "`nMinecraft $mc" -ForegroundColor Cyan
    & "$PSScriptRoot\gradlew.bat" -p $PSScriptRoot clean build "-Pmc=$mc" "-PbuildRoot=$Work\out" --project-cache-dir "$Work\cache" --console=plain -q
    if ($LASTEXITCODE -ne 0) {
        $Failed += $mc
        continue
    }
    Copy-Item "$Work\out\$mc\libs\npc_translator-$ModVersion.jar" "$OutputDir\npc_translator-$ModVersion-mc$mc.jar" -Force
    Write-Host "  $OutputDir\npc_translator-$ModVersion-mc$mc.jar" -ForegroundColor Green
}

if ($Failed) {
    Write-Host "`nDerlenemedi: $($Failed -join ', ')" -ForegroundColor Red
    exit 1
}
