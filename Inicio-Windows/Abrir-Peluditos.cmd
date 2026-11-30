@echo off
title Peluditos Pet Chile
cd /d "%~dp0"
"C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -NoExit -ExecutionPolicy Bypass -File "%~dp0Iniciar-Peluditos.ps1"
