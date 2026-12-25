@echo off
title Void Client 1.2.0 - Build Fabric Mod
echo.
echo [VOID CLIENT] Budowanie moda Fabric 1.21.4 (Lunar Title + Frameless 3D ESC + 12 HUD Modules)...
echo.
where java >nul 2>nul
if errorlevel 1 (
  echo [BLAD] Nie znaleziono Java 21 w systemie!
  pause
  exit /b 1
)
where gradle >nul 2>nul
if errorlevel 1 (
  echo [INFO] Brak globalnego Gradle - otworz folder w IntelliJ IDEA albo zainstaluj Gradle 8.11+
  pause
  exit /b 1
)
call gradle build
if errorlevel 1 (
  echo [BLAD] Kompilacja nie powiodla sie.
  pause
  exit /b 1
)
echo.
echo [OK] Gotowy mod: build\libs\void-client-1.2.0.jar
set "TARGET=%APPDATA%\.singularity-launcher\instances\1.21.4-fabric\mods"
if exist "%TARGET%" (
  copy /Y "build\libs\void-client-1.2.0.jar" "%TARGET%\" >nul
  echo [AUTO] Skopiowano do: %TARGET%
)
pause
