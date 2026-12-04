@echo off
rem Publica o catalogo na internet (link acessivel de qualquer celular, de qualquer lugar).
title Catalogo de Condimentos - ONLINE
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0ferramentas\iniciar-online.ps1"
