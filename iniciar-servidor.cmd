@echo off
rem Inicia o catalogo e mostra os enderecos para abrir no celular (mesmo Wi-Fi).
chcp 65001 >nul
cd /d "%~dp0"

rem Endereco secreto do painel, lido do .env (ADMIN_CAMINHO).
set "PAINEL=/admin"
for /f "tokens=1,* delims==" %%a in ('findstr /b /c:"ADMIN_CAMINHO=" .env 2^>nul') do set "PAINEL=%%b"

echo.
echo ============================================================
echo   Catalogo de Condimentos - servidor local
echo ============================================================
echo   Neste computador:
echo     Catalogo:  http://localhost:8080/
echo     Painel:    http://localhost:8080%PAINEL%
echo.
echo   No celular (conectado no MESMO Wi-Fi):
for /f "usebackq delims=" %%i in (`powershell -NoProfile -Command "(Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254*' }).IPAddress"`) do (
    echo     Catalogo:  http://%%i:8080/
    echo     Painel:    http://%%i:8080%PAINEL%
)
echo.
echo   O endereco do painel e secreto: nao envie para clientes.
echo.

findstr /r /c:"^ADMIN_SENHA=..*" /c:"^ADMIN_TOKEN=..*" .env >nul 2>&1
if errorlevel 1 (
    echo   AVISO: ADMIN_SENHA nao definida no arquivo .env: o painel fica DESATIVADO.
    echo.
)

echo   Para desligar o servidor: feche esta janela ou pressione Ctrl+C.
echo ============================================================
echo.

rem Modelo de IA da remocao de fundo (baixa so na primeira vez; sem ele o resto funciona normalmente).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0ferramentas\baixar-modelo.ps1"
if errorlevel 1 echo   Aviso: remocao de fundo indisponivel nesta execucao.

rem ".\" explicito: alguns Windows nao procuram programas na pasta atual.
call .\mvnw.cmd -q spring-boot:run
pause
