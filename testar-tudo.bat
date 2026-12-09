@echo off
chcp 65001 >nul
title Comunica Zap - roteiro de testes
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0testes\roteiro-de-testes.ps1" %*
pause
