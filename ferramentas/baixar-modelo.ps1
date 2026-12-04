# Baixa o modelo de IA usado para remover o fundo das fotos (somente se ainda nao existir).
# Modelo: IS-Net "isnet-general-use" (licenca Apache-2.0), distribuido pelo projeto rembg.
$ErrorActionPreference = 'Stop'
$projeto = Split-Path $PSScriptRoot -Parent
$destino = Join-Path $projeto 'modelos\isnet-general-use.onnx'
$url = 'https://github.com/danielgatis/rembg/releases/download/v0.0.0/isnet-general-use.onnx'
$sha256Esperado = '60920E99C45464F2BA57BEE2AD08C919A52BBF852739E96947FBB4358C0D964A'

if (Test-Path $destino) { exit 0 }

Write-Host ''
Write-Host '  Baixando o modelo de remocao de fundo (~170 MB, somente na primeira vez)...' -ForegroundColor Yellow
New-Item -ItemType Directory -Force (Split-Path $destino) | Out-Null
$temporario = "$destino.part"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$ProgressPreference = 'SilentlyContinue'  # deixa o download bem mais rapido no Windows PowerShell
Invoke-WebRequest $url -OutFile $temporario -UseBasicParsing

# Confere a integridade antes de usar o arquivo.
$hash = (Get-FileHash $temporario -Algorithm SHA256).Hash
if ($hash -ne $sha256Esperado) {
    Remove-Item $temporario -Force
    throw "O modelo baixado esta corrompido (hash diferente). Tente novamente."
}
Move-Item $temporario $destino
Write-Host '  Modelo instalado.' -ForegroundColor Green
