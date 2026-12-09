@echo off
chcp 65001 >nul
echo Compilando e testando o Comunica Zap (Maven)...
call mvn -q package
if errorlevel 1 (
  echo Erro na compilacao ou nos testes.
  exit /b 1
)
echo Pronto: api\target\comunica-zap-api.jar e cli\target\comunica-zap-cli.jar
