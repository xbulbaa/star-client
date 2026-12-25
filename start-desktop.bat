@echo off
chcp 65001 >nul
title Singularity Launcher - Uruchamianie Desktop
where node >nul 2>nul
if errorlevel 1 (
  echo [BLAD] Nie wykryto Node.js! Zainstaluj Node.js 20+ ze strony https://nodejs.org
  pause
  exit /b 1
)

if not exist node_modules\electron (
  echo Pierwsze uruchomienie - instaluje pakiety desktopowe...
  call npm install
  call npm run desktop:setup
)

if not exist dist\index.html (
  echo Buduje interfejs launchera...
  call npm run build
)

echo Uruchamiam Singularity Launcher...
call npm run desktop:start
