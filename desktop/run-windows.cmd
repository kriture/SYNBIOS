@echo off
setlocal
cd /d "%~dp0"
java -jar SYNBIOS-Desktop.jar
if errorlevel 1 pause
endlocal
