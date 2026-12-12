param(
    [string]$Mensagem = "Atualização do Gestify"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not $env:GITHUB_TOKEN) {
    throw "Defina a variável GITHUB_TOKEN com permissão Contents: Read and write."
}

$repo = "eliteiptvpel/Gestify"
$branch = "main"

# versionCode crescente (segundos desde 2020) e nome legível por data/hora.
$epoch2020 = [DateTimeOffset]::new(2020, 1, 1, 0, 0, 0, [TimeSpan]::Zero).ToUnixTimeSeconds()
$versionCode = [int]([DateTimeOffset]::UtcNow.ToUnixTimeSeconds() - $epoch2020)
$versionName = "1.0." + (Get-Date -Format "yyyyMMdd.HHmmss")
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
$apkNome = "Gestify-$versionName.apk"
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

$env:GIT_TERMINAL_PROMPT = "0"
$credHelper = '!f() { echo "username=x-access-token"; echo "password=$GITHUB_TOKEN"; }; f'
git -c credential.helper= -c "credential.helper=$credHelper" push origin $branch
if ($LASTEXITCODE -ne 0) { throw "Falha ao enviar o código para o GitHub." }

# Cria a release e envia o APK assinado.
$headers = @{
    Authorization          = "Bearer $env:GITHUB_TOKEN"
    Accept                 = "application/vnd.github+json"
    "X-GitHub-Api-Version" = "2022-11-28"
}

$corpo = @{
    tag_name   = $tag
    name       = "Gestify $versionName"
    body       = @"
APK assinado do Gestify (Gestor de Clientes), versão $versionName.

**Como instalar**
1. Baixe o APK abaixo.
2. Permita instalar apps desconhecidos no Android.
3. Instale por cima da versão anterior; os dados são preservados.

Dados locais, sem servidor e sem permissão de internet.
"@
    make_latest = "true"
} | ConvertTo-Json

Write-Host "Criando release $tag..."
$release = Invoke-RestMethod -Method Post `
    -Uri "https://api.github.com/repos/$repo/releases" `
    -Headers $headers -Body $corpo -ContentType "application/json"

$uploadUrl = ($release.upload_url -replace "\{.*$", "") +
    "?name=" + [uri]::EscapeDataString($apkNome)

Write-Host "Enviando APK para a release..."
Invoke-RestMethod -Method Post -Uri $uploadUrl -Headers $headers `
    -InFile $apkDestino -ContentType "application/vnd.android.package-archive" | Out-Null

Write-Host ""
Write-Host "Release publicada: $($release.html_url)"
Write-Host "APK local: $apkDestino"
