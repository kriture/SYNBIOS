@echo off
setlocal
cd /d "%~dp0"
where ollama >nul 2>&1
if errorlevel 1 (
  echo Install and start Ollama first.
  pause
  exit /b 1
)
powershell -NoProfile -Command "if ((Get-FileHash -LiteralPath 'starter.gguf' -Algorithm SHA256).Hash -ne '2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d') { exit 1 }"
if errorlevel 1 (
  echo Bundled model checksum mismatch. Do not use this file.
  pause
  exit /b 1
)
ollama create synbios-starter -f Modelfile
if errorlevel 1 (
  echo Could not register the local model. Check that Ollama is running.
  pause
  exit /b 1
)
echo Local model registered. Open run-windows.cmd.
pause
