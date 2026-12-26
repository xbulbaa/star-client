@echo off
chcp 65001 >nul
title Singularity Launcher - Budowanie pelnej aplikacji Windows (.exe)
echo ======================================================
echo   Singularity Launcher - Pelna aplikacja Windows (.exe)
echo ======================================================
echo.
where node >nul 2>nul
if errorlevel 1 (
  echo [BLAD] Nie wykryto Node.js! Zainstaluj Node.js 20+ ze strony https://nodejs.org
  pause
  exit /b 1
)

echo [1/4] Instalowanie zaleznosci projektu i pakietow Electron...
call npm install --legacy-peer-deps
if errorlevel 1 goto :err
call npm run desktop:setup
if errorlevel 1 goto :err

echo.
echo [2/4] Sprawdzanie wbudowanego modulu Void Client (Java)...
if exist "void-client\build.gradle" (
  where java >nul 2>nul
  if not errorlevel 1 (
    where gradle >nul 2>nul
    if not errorlevel 1 (
      pushd void-client
      call gradle build
      popd
      if exist "void-client\build\libs\void-client-1.2.0.jar" (
        if not exist "electron\void-client" mkdir "electron\void-client"
        copy /Y "void-client\build\libs\void-client-1.2.0.jar" "electron\void-client\void-client-1.2.0.jar" >nul
        echo [OK] Wbudowano Void Client 1.2.0 (1.21.4) prosto do instalatora launchera!
      )
      if exist "void-client-1.21.8\build.gradle" (
        pushd void-client-1.21.8
        call gradle build
        popd
        if exist "void-client-1.21.8\build\libs\void-client-mc1.21.8-1.2.0.jar" (
          if not exist "electron\void-client" mkdir "electron\void-client"
          copy /Y "void-client-1.21.8\build\libs\void-client-mc1.21.8-1.2.0.jar" "electron\void-client\void-client-mc1.21.8-1.2.0.jar" >nul
          echo [OK] Wbudowano Void Client 1.2.0 (1.21.6-1.21.8) prosto do instalatora launchera!
        )
      )
    ) else (
      echo [INFO] Brak Gradle - launcher zbuduje sie bez prekompilowanego void-client.jar.
    )
  ) else (
    echo [INFO] Brak Java 21 - launcher zbuduje sie bez prekompilowanego void-client.jar.
  )
)

echo.
echo [3/4] Budowanie interfejsu launchera...
call npm run build
if errorlevel 1 goto :err

echo.
echo [4/4] Tworzenie instalatora Windows (.exe)...
call npm run desktop:build
if errorlevel 1 goto :err

echo.
echo [GOTOWE] Instalator launchera znajdziesz w folderze: release\
echo          Po zainstalowaniu uruchamiaj skrot z pulpitu.
if exist release explorer release
pause
exit /b 0

:err
echo.
echo [BLAD] Budowanie nie powiodlo sie. Sprawdz komunikat powyzej.
pause
exit /b 1
