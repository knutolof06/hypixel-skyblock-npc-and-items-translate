# build-all.ps1 ile derlenen jar dosyalarini CurseForge'a yukler.
#   .\publish-curseforge.ps1 -Project 123456 -Check   hicbir sey gondermez, ne yapacagini yazar
#   .\publish-curseforge.ps1 -Project 123456          yukler
#   .\publish-curseforge.ps1 -Versions 26.4           yalniz bu Minecraft surumunun jar dosyasini yukler
# Proje numarasi: projenin CurseForge sayfasinda "Project ID". Ilk yuklemeden sonra hatirlanir.
# Jeton: https://authors.curseforge.com/#/settings/api-tokens
# CurseForge sayfa aciklamasini ve resimleri bu yoldan almaz, onlar sitede elle girilir.
# Yuklenenler jar klasorundeki curseforge-<proje>.json dosyasina yazilir. Yarida kalirsa tekrar calistirilabilir:
# yuklenmis olanlar atlanir. Yanit hic gelmezse betik durur ve once siteye bakilmasini ister.
param(
    [switch] $Check,
    [string] $Project,
    [string[]] $Versions,
    [string] $JarDir = "$([Environment]::GetFolderPath('Desktop'))\npc-mods",
    [string] $Api = 'https://minecraft.curseforge.com/api'
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
# Jar, calistigi Minecraft surumleri, kanal.
$Targets = @(
    @('1.21.11', @('1.21.11'), 'release'),
    @('26.1', @('26.1', '26.1.1', '26.1.2'), 'release'),
    @('26.2', @('26.2'), 'release'),
    @('26.3', @('26.3'), 'release'),
    @('26.4', @('26.4'), 'release')
)

Add-Type -AssemblyName System.Net.Http
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$ModVersion = (Select-String -Path "$PSScriptRoot\gradle.properties" -Pattern '^mod_version=(.+)$').Matches[0].Groups[1].Value.Trim()
$Changelog = [IO.File]::ReadAllText("$PSScriptRoot\modrinth_changelog.md")
if ($Changelog -notmatch [regex]::Escape("v$ModVersion")) { throw "modrinth_changelog.md $ModVersion icin yazilmamis." }

if (-not $Project) {
    $known = @(Get-ChildItem "$JarDir\curseforge-*.json" -ErrorAction SilentlyContinue)
    if ($known.Count -eq 1) { $Project = $known[0].BaseName.Substring(11) }
}
if ($Project -notmatch '^\d+$') { throw 'Proje numarasi gerekli: .\publish-curseforge.ps1 -Project 123456' }
$Record = "$JarDir\curseforge-$Project.json"
$Done = @()
if (Test-Path $Record) { $Done = @((ConvertFrom-Json ([IO.File]::ReadAllText($Record))).files) }

$Unknown = @($Versions | Where-Object { $_ -and $_ -notin $Targets.ForEach({ $_[0] }) })
if ($Unknown) { throw "Bilinmeyen surum: $($Unknown -join ', '). Olanlar: $($Targets.ForEach({ $_[0] }) -join ', ')" }

$Uploads = @(foreach ($target in $Targets) {
        $name = "npc_translator-$ModVersion-mc$($target[0]).jar"
        if ($Versions -and $Versions -notcontains $target[0]) { continue }
        if ($Done.name -contains $name) {
            Write-Host "Atlandi, daha once yuklendi: $name"
            continue
        }
        if (-not (Test-Path "$JarDir\$name")) { throw "$JarDir\$name yok. Once build-all.ps1 calistir." }
        $java = (Select-String -Path "$PSScriptRoot\versions\$($target[0]).properties" -Pattern '^java_version=(.+)$').Matches[0].Groups[1].Value.Trim()
        [pscustomobject]@{ Name = $name; Games = $target[1]; Tags = @('Fabric', "Java $java", 'Client'); Channel = $target[2] }
    })
foreach ($upload in $Uploads) { Write-Host "Dosya: $($upload.Name), $(($upload.Games + $upload.Tags) -join ', '), $($upload.Channel)" }
Write-Host "Proje: $Project"
if (-not $Uploads) { Write-Host 'Yuklenecek bir sey yok.' }
if ($Check -or -not $Uploads) { return }

$Token = "$env:CURSEFORGE_TOKEN".Trim()
if (-not $Token) {
    $secure = Read-Host 'CurseForge jetonu (yazarken gorunmez)' -AsSecureString
    $Token = (New-Object Net.NetworkCredential('', $secure)).Password.Trim()
}
# Jeton yalniz CurseForge'a gider: yonlendirme izlenmez, sifresiz adres yalniz bu bilgisayarda kabul edilir.
if ($Api -notmatch '^(https://|http://(127\.0\.0\.1|localhost)[:/])') { throw "Guvenli olmayan adres: $Api" }
$Handler = New-Object System.Net.Http.HttpClientHandler
$Handler.AllowAutoRedirect = $false
$Client = New-Object System.Net.Http.HttpClient($Handler)
$Client.Timeout = [TimeSpan]::FromMinutes(5)
$Client.DefaultRequestHeaders.TryAddWithoutValidation('User-Agent', 'npc-translator-publish/1.0') | Out-Null
$Client.DefaultRequestHeaders.TryAddWithoutValidation('X-Api-Token', $Token) | Out-Null

function Send-CurseForge([string] $Method, [string] $Path, $Content) {
    $request = New-Object System.Net.Http.HttpRequestMessage((New-Object System.Net.Http.HttpMethod $Method), "$Api/$Path")
    if ($Content) { $request.Content = $Content }
    $response = $Client.SendAsync($request).GetAwaiter().GetResult()
    $text = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    if (-not $response.IsSuccessStatusCode) { throw "CurseForge $([int] $response.StatusCode): $($text.Substring(0, [Math]::Min(500, $text.Length)))" }
    return $text
}

function Save-Record {
    [IO.File]::WriteAllText($Record, (ConvertTo-Json @{ files = @($Done) } -Depth 4))
}

function Add-Part($Form, $Part, [string] $Name, [string] $FileName) {
    $header = New-Object System.Net.Http.Headers.ContentDispositionHeaderValue 'form-data'
    $header.Name = "`"$Name`""
    if ($FileName) { $header.FileName = "`"$FileName`"" }
    $Part.Headers.ContentDisposition = $header
    $Form.Add($Part)
}

# CurseForge'un henuz tanimadigi bir surum adi yuklemeyi yarida birakirdi. Hepsine bastan bakilir.
$Names = @(ConvertFrom-Json (Send-CurseForge GET 'game/versions') | ForEach-Object { $_ } | ForEach-Object { $_.name })
$Missing = @($Uploads | ForEach-Object { $_.Games + $_.Tags } | Select-Object -Unique | Where-Object { $Names -notcontains $_ })
if ($Missing) { throw "CurseForge bu adlari tanimiyor: $($Missing -join ', '). Hicbir sey yuklenmedi." }
Save-Record # Yazilamiyorsa yuklemeden once belli olsun.

foreach ($upload in $Uploads) {
    $metadata = ConvertTo-Json @{
        changelog        = $Changelog
        changelogType    = 'markdown'
        displayName      = "v$ModVersion (MC $($upload.Games -join ', '))"
        gameVersionNames = @($upload.Games + $upload.Tags)
        releaseType      = $upload.Channel
        relations        = @{ projects = @(
                @{ slug = 'fabric-api'; type = 'requiredDependency' },
                @{ slug = 'modmenu'; type = 'optionalDependency' }
            )
        }
    } -Depth 6
    $jar = New-Object System.Net.Http.ByteArrayContent(, [IO.File]::ReadAllBytes("$JarDir\$($upload.Name)"))
    $jar.Headers.ContentType = 'application/java-archive'
    $form = New-Object System.Net.Http.MultipartFormDataContent
    Add-Part $form (New-Object System.Net.Http.StringContent($metadata, [Text.Encoding]::UTF8, 'application/json')) 'metadata'
    Add-Part $form $jar 'file' $upload.Name
    try {
        $text = Send-CurseForge POST "projects/$Project/upload-file" $form
    } catch {
        if ("$_" -match '^CurseForge \d') { throw }
        throw "$($upload.Name) icin yanit gelmedi, yuklenmis olabilir. Once siteye bak, sonra tekrar calistir. ($($_.Exception.GetBaseException().Message))"
    }
    # Kabul edildi. Yanit okunamasa da kaydedilir, yoksa ayni dosya bir daha giderdi.
    $id = $null
    try { $id = (ConvertFrom-Json $text).id } catch { }
    $Done += [pscustomobject]@{ name = $upload.Name; id = $id }
    Save-Record
    if ($id) { Write-Host "  $($upload.Name) yuklendi (dosya $id)" -ForegroundColor Green }
    else { Write-Host "  $($upload.Name) gonderildi ama yanit anlasilmadi, siteden kontrol et" -ForegroundColor Yellow }
}
Write-Host "`nDosyalar CurseForge onayindan sonra gorunur: https://authors.curseforge.com/#/projects/$Project/files" -ForegroundColor Cyan
