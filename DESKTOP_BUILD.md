# Jak uruchomić Singularity Launcher jako program na Windows (`.exe`)

Projekt ma już wbudowaną kompletną warstwę desktopową **Electron** z własnym lokalnym serwerem API (`electron/apiServer.cjs`), ikoną aplikacji (`electron/icon.png`), logowaniem Microsoft (`msmc`) oraz automatycznym pobieraniem i uruchamianiem **Minecraft: Java Edition** (`minecraft-launcher-core`).

## Wymagania na komputerze
- **Node.js 20+** — https://nodejs.org
- **Java 21** (Adoptium Temurin) — dla Minecraft 1.20.5+ (dla starszych wersji launcher poinformuje o wymaganej Java 17 lub 8).

## Opcja 1: Instalator `.exe` jednym kliknięciem (Windows)
1. Pobierz projekt z GitHuba (przycisk **GitHub** w AI Studio) i rozpakuj folder na komputerze.
2. Kliknij dwukrotnie **`build-exe.bat`**.
3. Skrypt automatycznie zainstaluje pakiety desktopowe (`electron`, `electron-builder`, `msmc`, `minecraft-launcher-core`), zbuduje interfejs i wygeneruje instalator w folderze **`release\Singularity-Launcher-Setup-1.0.0.exe`**.

## Opcja 2: Szybkie uruchomienie bez instalatora
- Kliknij dwukrotnie **`start-desktop.bat`** (lub w terminalu uruchom `npm install && npm run desktop:setup && npm run build && npm run desktop:start`).

## Co działa automatycznie w aplikacji desktopowej
- **Własny wbudowany serwer API** (`electron/apiServer.cjs`) — wyszukiwanie modów Modrinth, lista wydań Mojang (wydania + snapshoty) i skiny 3D działają od razu bez żadnego osobnego serwera.
- **Prawdziwe logowanie Microsoft** — otwiera okno logowania Xbox/Microsoft (`msmc`), sprawdza posiadanie **Java Edition** i bezpiecznie szyfruje sesję w systemie.
- **Automatyczne pobieranie i start gry** — sprawdza wersję Javy, sam instaluje loadery **Fabric** i **Quilt** (lub uruchamia **Vanilla**), pobiera zgodne pliki `.jar` modów z Modrinth do osobnego folderu `instances/<wersja>-<loader>/mods` i odpala prawdziwego Minecrafta.
- **Zarządzanie z jednego okna** — podgląd logów na żywo w zakładce **Logi**, zatrzymanie procesu gry oraz przycisk **Otwórz folder mods** otwierający dokładnie folder aktywnej instancji.
