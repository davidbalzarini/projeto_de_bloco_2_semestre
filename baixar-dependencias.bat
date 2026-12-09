@echo off
rem Copia as bibliotecas do Maven para a pasta lib\ (usado só para eu compilar e testar remotamente).
call mvn -q dependency:copy-dependencies -DoutputDirectory=%CD%\lib -DincludeScope=test
echo Pronto. Bibliotecas em lib\
pause
