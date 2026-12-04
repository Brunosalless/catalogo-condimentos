# Inicia o catalogo neste computador e publica na internet via Cloudflare Tunnel.
# Gera um link https://....trycloudflare.com que abre em qualquer celular, de qualquer lugar.
$ErrorActionPreference = 'Stop'
$projeto = Split-Path $PSScriptRoot -Parent
Set-Location $projeto

$porta = 8080
$urlLocal = "http://localhost:$porta"
$cloudflared = Join-Path $PSScriptRoot 'cloudflared.exe'

function Titulo($texto) {
    Write-Host ''
    Write-Host ('=' * 64) -ForegroundColor DarkYellow
    Write-Host "  $texto" -ForegroundColor Yellow
    Write-Host ('=' * 64) -ForegroundColor DarkYellow
}

function Servidor-Respondendo {
    try {
        Invoke-WebRequest "$urlLocal/api/info" -UseBasicParsing -TimeoutSec 2 | Out-Null
        return $true
    } catch {
        return $false
    }
}

# Le um valor do arquivo .env (vazio se nao existir).
function Valor-Env($nome) {
    $linha = Select-String -Path (Join-Path $projeto '.env') -Pattern "^$nome=(.+)$" -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($linha) { return $linha.Matches[0].Groups[1].Value.Trim() }
    return ''
}

# 1. Sem senha e sem endereco secreto, o painel ficaria exposto na internet.
if (-not (Valor-Env 'ADMIN_SENHA') -and -not (Valor-Env 'ADMIN_TOKEN')) {
    Write-Host 'ERRO: defina ADMIN_SENHA no arquivo .env antes de publicar na internet.' -ForegroundColor Red
    exit 1
}
$caminhoPainel = Valor-Env 'ADMIN_CAMINHO'
if (-not $caminhoPainel -or $caminhoPainel -eq '/admin') {
    Write-Host 'ERRO: defina ADMIN_CAMINHO no .env com um endereco secreto (ex.: /painel-k3x9q2m7wd).' -ForegroundColor Red
    exit 1
}

# 2. Baixa o cloudflared (somente na primeira vez).
if (-not (Test-Path $cloudflared)) {
    Titulo 'Baixando o cloudflared (somente na primeira vez)...'
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest 'https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-windows-amd64.exe' `
        -OutFile $cloudflared -UseBasicParsing
}

# 2b. Modelo de IA da remocao de fundo (sem ele o sistema funciona, so sem essa opcao).
try {
    & (Join-Path $PSScriptRoot 'baixar-modelo.ps1')
} catch {
    Write-Host "Aviso: remocao de fundo indisponivel ($($_.Exception.Message))" -ForegroundColor DarkYellow
}

$servidor = $null
$tunel = $null
$log = Join-Path $env:TEMP 'catalogo-tunel.log'
$logServidor = Join-Path $env:TEMP 'catalogo-servidor.log'

try {
    # 3. Sobe o sistema (se ainda nao estiver rodando) em outra janela.
    if (Servidor-Respondendo) {
        Write-Host 'Servidor ja estava rodando.' -ForegroundColor Green
    } else {
        Titulo 'Iniciando o catalogo... (pode levar ate 1 minuto)'
        # ".\" explicito: alguns Windows nao procuram programas na pasta atual (NoDefaultCurrentDirectoryInExePath).
        Remove-Item $logServidor -ErrorAction SilentlyContinue
        $servidor = Start-Process cmd -ArgumentList '/c', ".\mvnw.cmd -q spring-boot:run > `"$logServidor`" 2>&1" `
            -WorkingDirectory $projeto -WindowStyle Hidden -PassThru
        $limite = (Get-Date).AddMinutes(3)
        while (-not (Servidor-Respondendo)) {
            if ($servidor.HasExited -or (Get-Date) -gt $limite) {
                Write-Host ''
                Write-Host 'Ultimas linhas do log do servidor:' -ForegroundColor DarkGray
                Get-Content $logServidor -Tail 15 -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "  $_" -ForegroundColor DarkGray }
                throw "O servidor nao iniciou. Log completo: $logServidor"
            }
            Start-Sleep -Seconds 2
        }
    }

    # 4. Abre o tunel e captura o link publico.
    Titulo 'Publicando na internet...'
    Remove-Item $log -ErrorAction SilentlyContinue
    $tunel = Start-Process $cloudflared -ArgumentList 'tunnel', '--no-autoupdate', '--url', $urlLocal `
        -RedirectStandardError $log -WindowStyle Hidden -PassThru

    $link = $null
    $limite = (Get-Date).AddSeconds(60)
    while (-not $link) {
        if ($tunel.HasExited -or (Get-Date) -gt $limite) {
            throw "Nao foi possivel abrir o tunel. Veja o log: $log"
        }
        Start-Sleep -Seconds 1
        # [regex]::Match em vez de -match/$Matches: nao depende de variavel automatica,
        # que pode ficar nula no Windows PowerShell 5.1 e gerar "indexar em uma matriz nula".
        $conteudo = [string](Get-Content $log -Raw -ErrorAction SilentlyContinue)
        $achado = [regex]::Match($conteudo, 'https://(?!api\.)[a-z0-9-]+\.trycloudflare\.com')
        if ($achado.Success) {
            $link = $achado.Value
        }
    }

    Set-Clipboard -Value $link
    Titulo 'CATALOGO ONLINE!'
    Write-Host ''
    Write-Host "  Catalogo (clientes):  $link" -ForegroundColor Green
    Write-Host "  Painel (cadastro):    $link$caminhoPainel" -ForegroundColor Green
    Write-Host '                        (endereco secreto: nao envie para clientes)' -ForegroundColor DarkGray
    Write-Host ''
    Write-Host '  O link do catalogo foi copiado. Envie por WhatsApp para abrir no celular.'
    Write-Host '  Atencao: o link muda toda vez que este script e iniciado.'
    Write-Host ''
    Write-Host '  Para tirar do ar: feche esta janela ou pressione Ctrl+C.' -ForegroundColor DarkGray
    Write-Host ''

    Wait-Process -Id $tunel.Id
} catch {
    Write-Host ''
    Write-Host "ERRO: $($_.Exception.Message)" -ForegroundColor Red
    Read-Host 'Pressione Enter para sair'
} finally {
    # Encerra o tunel e o servidor iniciados por este script.
    if ($tunel -and -not $tunel.HasExited) { Stop-Process -Id $tunel.Id -Force -ErrorAction SilentlyContinue }
    if ($servidor -and -not $servidor.HasExited) { taskkill /T /F /PID $servidor.Id | Out-Null }
}
