@echo off
chcp 65001 >nul
if not exist api\target\comunica-zap-api.jar call compilar.bat
title Comunica Zap - API REST (Spring Boot)
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -jar api\target\comunica-zap-api.jar
pause
