# build-all.ps1 ile derlenen jar dosyalarini Modrinth'e yukler, sayfa aciklamasini README.md ile yeniler.
#   .\publish-modrinth.ps1          yukler
#   .\publish-modrinth.ps1 -Versions 26.4   yalniz bu Minecraft surumunu yukler
#   .\publish-modrinth.ps1 -Check   hicbir sey gondermez, ne yapacagini yazar
# Jeton: https://modrinth.com/settings/pats ("Create versions" ve "Write projects" izinleri)
# Yarida kalirsa tekrar calistirilabilir: Modrinth'te olan surum ve resimleri atlar.
param(
    [switch] $Check,
    [string[]] $Versions,
    [string] $JarDir = "$([Environment]::GetFolderPath('Desktop'))\npc-mods",
    [string] $Api = 'https://api.modrinth.com/v2'
)

$ErrorActionPreference = 'Stop'
$Slug = 'hypixel-npc-and-items-translate'
$FabricApi = 'P7dR8mSH'
# Minecraft surumu, jar, kanal. Oyunda denenmemis surum "beta" olarak cikar.
$Targets = @(
    @('1.21.11', '1.21.11', 'release'),
    @('26.1', '26.1', 'release'),
    @('26.1.1', '26.1', 'release'),
    @('26.1.2', '26.1', 'release'),
    @('26.2', '26.2', 'release'),
    @('26.3', '26.3', 'release'),
    @('26.4', '26.4', 'release')
)

Add-Type -AssemblyName System.Net.Http
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$ModVersion = (Select-String -Path "$PSScriptRoot\gradle.properties" -Pattern '^mod_version=(.+)$').Matches[0].Groups[1].Value.Trim()
$Changelog = [IO.File]::ReadAllText("$PSScriptRoot\modrinth_changelog.md")
$Body = [IO.File]::ReadAllText("$PSScriptRoot\README.md")
if ($Changelog -notmatch [regex]::Escape("v$ModVersion")) { throw "modrinth_changelog.md $ModVersion icin yazilmamis." }

$Client = New-Object System.Net.Http.HttpClient
$Client.Timeout = [TimeSpan]::FromMinutes(5)
$Client.DefaultRequestHeaders.TryAddWithoutValidation('User-Agent', 'npc-translator-publish/1.0') | Out-Null

function Send-Modrinth([string] $Method, [string] $Path, $Content) {
    $request = New-Object System.Net.Http.HttpRequestMessage((New-Object System.Net.Http.HttpMethod $Method), "$Api/$Path")
    if ($Content) { $request.Content = $Content }
    $response = $Client.SendAsync($request).GetAwaiter().GetResult()
    $text = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    if (-not $response.IsSuccessStatusCode) { throw "Modrinth $([int] $response.StatusCode): $text" }
    if ($text) { return ConvertFrom-Json $text }
}

function New-Json($Value) {
    return New-Object System.Net.Http.StringContent((ConvertTo-Json $Value -Depth 6), [Text.Encoding]::UTF8, 'application/json')
}

function Add-Part($Form, $Part, [string] $Name, [string] $FileName) {
    $header = New-Object System.Net.Http.Headers.ContentDispositionHeaderValue 'form-data'
    $header.Name = "`"$Name`""
    if ($FileName) { $header.FileName = "`"$FileName`"" }
    $Part.Headers.ContentDisposition = $header
    $Form.Add($Part)
}

function New-FilePart([string] $Path, [string] $Type) {
    $part = New-Object System.Net.Http.ByteArrayContent(, [IO.File]::ReadAllBytes($Path))
    $part.Headers.ContentType = $Type
    return , $part
}

$Project = Send-Modrinth GET "project/$Slug"
$Known = @(Send-Modrinth GET "project/$Slug/version" | ForEach-Object { $_ }) | Where-Object { $_.version_number -eq $ModVersion } | ForEach-Object { $_.game_versions }
$Missing = @($Targets | Where-Object { $Known -notcontains $_[0] -and (-not $Versions -or $Versions -contains $_[0]) })
$Pictures = @(Get-ChildItem "$JarDir\modrinth\[0-9][0-9] *.png" -ErrorAction SilentlyContinue | Sort-Object Name | Where-Object { $_.BaseName.Substring(3) -notin $Project.gallery.title })

foreach ($target in $Missing) {
    $jar = "$JarDir\npc_translator-$ModVersion-mc$($target[1]).jar"
    if (-not (Test-Path $jar)) { throw "$jar yok. Once build-all.ps1 calistir." }
    Write-Host "Surum: $ModVersion, Minecraft $($target[0]), $($target[2])"
}
foreach ($picture in $Pictures) { Write-Host "Resim: $($picture.BaseName.Substring(3))" }
Write-Host "Sayfa aciklamasi: README.md"
if ($Check) { return }

$Token = "$env:MODRINTH_TOKEN".Trim()
if (-not $Token) {
    $secure = Read-Host 'Modrinth jetonu (yazarken gorunmez)' -AsSecureString
    $Token = (New-Object Net.NetworkCredential('', $secure)).Password.Trim()
}
$Client.DefaultRequestHeaders.TryAddWithoutValidation('Authorization', $Token) | Out-Null

foreach ($target in $Missing) {
    $jar = Get-Item "$JarDir\npc_translator-$ModVersion-mc$($target[1]).jar"
    $form = New-Object System.Net.Http.MultipartFormDataContent
    Add-Part $form (New-Json @{
            project_id     = $Project.id
            name           = "v$ModVersion (MC $($target[0]))"
            version_number = $ModVersion
            changelog      = $Changelog
            dependencies   = @(@{ project_id = $FabricApi; dependency_type = 'required' })
            game_versions  = @($target[0])
            version_type   = $target[2]
            loaders        = @('fabric')
            featured       = $false
            file_parts     = @('jar')
            primary_file   = 'jar'
        }) 'data'
    Add-Part $form (New-FilePart $jar.FullName 'application/java-archive') 'jar' $jar.Name
    Send-Modrinth POST 'version' $form | Out-Null
    Write-Host "  Minecraft $($target[0]) yuklendi" -ForegroundColor Green
}

Send-Modrinth PATCH "project/$($Project.id)" (New-Json @{ body = $Body }) | Out-Null
Write-Host '  Sayfa aciklamasi yenilendi' -ForegroundColor Green

foreach ($picture in $Pictures) {
    # "01 Ten looks.png": sayi sirasi, gerisi basligi. Modrinth en buyuk sayiyi one koyar.
    $title = $picture.BaseName.Substring(3)
    $place = 100 - [int] $picture.BaseName.Substring(0, 2)
    Send-Modrinth POST "project/$($Project.id)/gallery?ext=png&featured=false&title=$([Uri]::EscapeDataString($title))&ordering=$place" (New-FilePart $picture.FullName 'image/png') | Out-Null
    Write-Host "  Resim yuklendi: $title" -ForegroundColor Green
}
Write-Host "`nhttps://modrinth.com/mod/$Slug/versions" -ForegroundColor Cyan
