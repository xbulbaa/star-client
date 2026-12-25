@echo off
chcp 65001 >nul
title Singularity Launcher - Budowanie instalatora EXE
echo ======================================================
echo   Singularity Launcher - Instalator Windows (.exe)
echo ======================================================
echo.
where node >nul 2>nul
if errorlevel 1 (
  echo [BLAD] Nie wykryto Node.js! Zainstaluj Node.js 20+ ze strony https://nodejs.org
  pause
  exit /b 1
)

echo [1/3] Instalowanie zaleznosci projektu i pakietow Electron...
call npm install
if errorlevel 1 goto :err
call npm run desktop:setup
if errorlevel 1 goto :err

echo.
echo [2/3] Budowanie interfejsu launchera...
call npm run build
if errorlevel 1 goto :err

echo.
echo [3/3] Tworzenie instalatora Windows (.exe)...
call npm run desktop:build
if errorlevel 1 goto :err

echo.
echo [GOTOWE] Plik instalatora znajdziesz w folderze: release\
if exist release explorer release
pause
exit /b 0

:err
echo.
echo [BLAD] Budowanie nie powiodlo sie. Sprawdz komunikat powyzej.
pause
exit /b 1
