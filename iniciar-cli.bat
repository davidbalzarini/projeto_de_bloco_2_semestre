@echo off
chcp 65001 >nul
if not exist cli\target\comunica-zap-cli.jar call compilar.bat
title Comunica Zap - Terminal
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -jar cli\target\comunica-zap-cli.jar %*
pause
