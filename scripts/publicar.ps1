param(
    [string]$Mensagem = "Atualização do Gestify",
    [string]$Versao = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$repo = "eliteiptvpel/Gestify"
$branch = "main"

$env:GIT_TERMINAL_PROMPT = "0"
$entradaCredencial = "protocol=https`nhost=github.com`n`n"
$credencial = $entradaCredencial | git credential fill 2>$null
$token = (($credencial | Where-Object { $_ -like "password=*" }) | Select-Object -First 1)
if ($token) { $token = ($token -replace "^password=", "").Trim() }
if (-not $token) { $token = $env:GITHUB_TOKEN }
if (-not $token) {
    throw "Autentique-se no GitHub (git push) ou defina GITHUB_TOKEN com permissão de escrita."
}

# Versão do app: inicia em 0.0.1 e sobe o patch a cada publicação.
# Use -Versao "1.0.0" para publicar uma versão específica.
$versionFile = Join-Path $root "version.txt"
if ($Versao) {
    if ($Versao -notmatch '^\d+\.\d+\.\d+$') {
        throw "Versão inválida: $Versao"
    }
    $versionName = $Versao
    $partes = $Versao.Split(".")
    $versionCode = 220000000 + ([int]$partes[0] * 10000000) + ([int]$partes[1] * 100000) + [int]$partes[2]
} else {
    $versaoAtual = if (Test-Path $versionFile) { (Get-Content $versionFile -Raw).Trim() } else { "0.0.0" }
    if ($versaoAtual -notmatch '^(\d+\.\d+\.)(\d+)$') {
        throw "version.txt inválido: $versaoAtual"
    }
    $prefixo = $Matches[1]
    $patch = [int]$Matches[2] + 1
    $versionName = "$prefixo$patch"
    $versionCode = 220000000 + $patch
}
Set-Content -Path $versionFile -Value $versionName -NoNewline
$tag = "v$versionName"

Write-Host "Compilando Gestify $versionName (versionCode $versionCode)..."
$env:VERSION_CODE = "$versionCode"
$env:VERSION_NAME = $versionName
& "$root\android\gradlew.bat" -p "$root\android" :app:assembleRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw "Falha no build do APK." }

$apkOrigem = "$root\android\app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkOrigem)) { throw "APK não encontrado após o build." }

$pastaReleases = Join-Path $root "releases"
New-Item -ItemType Directory -Force -Path $pastaReleases | Out-Null
$apkNome = "Gestify.$versionName.apk"
$apkDestino = Join-Path $pastaReleases $apkNome
Copy-Item $apkOrigem $apkDestino -Force
Copy-Item $apkOrigem (Join-Path $root $apkNome) -Force

# Commit e push do código.
git config user.name "eliteiptvpel"
git config user.email "293929172+eliteiptvpel@users.noreply.github.com"
git add -A
if (Test-Path "$root\android\gradlew") {
    git update-index --chmod=+x android/gradlew 2>$null
}
$status = git status --porcelain
if (@($status).Count -gt 0) {
    git commit -m "$Mensagem" | Out-Null
} else {
    Write-Host "Sem alterações de código para commitar."
}

git push origin $branch
if ($LASTEXITCODE -ne 0) {
    $basic = [Convert]::ToBase64String(
        [Text.Encoding]::ASCII.GetBytes("x-access-token:$token")
    )
    git -c "http.extraHeader=Authorization: Basic $basic" push origin $branch
    if ($LASTEXITCODE -ne 0) { throw "Falha ao enviar o código para o GitHub." }
}

# Cria a release e envia o APK assinado.
$headers = @{
    Authorization          = "Bearer $token"
    Accept                 = "application/vnd.github+json"
    "X-GitHub-Api-Version" = "2022-11-28"
}

$nota = "APK assinado do Gestify, versão $versionName.`n`n**Como instalar**`n1. Baixe o APK abaixo.`n2. Permita instalar apps desconhecidos no Android.`n3. Instale por cima da versão anterior; os dados são preservados.`n`nDados locais, sem servidor e sem permissão de internet."

$corpo = @{
    tag_name    = $tag
    name        = "Gestify $versionName"
    body        = $nota
    make_latest = "true"
} | ConvertTo-Json

Write-Host "Criando release $tag..."
$release = Invoke-RestMethod -Method Post `
    -Uri "https://api.github.com/repos/$repo/releases" `
    -Headers $headers -Body ([Text.Encoding]::UTF8.GetBytes($corpo)) `
    -ContentType "application/json; charset=utf-8"

$uploadUrl = ($release.upload_url -replace "\{.*$", "") +
    "?name=" + [uri]::EscapeDataString($apkNome)

Write-Host "Enviando APK para a release..."
Invoke-RestMethod -Method Post -Uri $uploadUrl -Headers $headers `
    -InFile $apkDestino -ContentType "application/vnd.android.package-archive" | Out-Null

Write-Host ""
Write-Host "Release publicada: $($release.html_url)"
Write-Host "APK local: $apkDestino"
exit 0
