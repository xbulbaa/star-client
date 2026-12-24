# Jak zbudować Singularity Launcher jako program na Windows (`.exe`)

W przeglądarce żadna strona nie może bezpośrednio uruchomić `javaw.exe`.  
Aby ten dokładnie launcher odpalał **prawdziwego Minecrafta jednym kliknięciem**, dołączyliśmy gotowy mostek Electron (`electron/main.cjs` i `electron/preload.cjs`).

## Wymagania na komputerze
- Node.js 20+
- Java 21 (dla Minecraft 1.20.5+)

## Kroki uruchomienia lokalnie
1. Pobierz projekt z AI Studio (lub wypchnij do GitHuba i sklonuj).
2. Zainstaluj zależności projektu:
   ```bash
   npm install
   ```
3. Zainstaluj pakiety desktopowe i bibliotekę do uruchamiania Minecrafta:
   ```bash
   npm install minecraft-launcher-core msmc
   npm install --save-dev electron electron-builder
   ```
4. Zbuduj frontend:
   ```bash
   npm run build
   ```
5. Uruchom Singularity Launcher jako prawdziwą aplikację desktopową:
   ```bash
   npx electron electron/main.cjs
   ```

## Budowanie instalatora `.exe`
Dodaj w `package.json`:
```json
"main": "electron/main.cjs",
"build": {
  "appId": "com.singularity.launcher",
  "productName": "Singularity Launcher",
  "files": ["dist/**/*", "electron/**/*"],
  "win": { "target": "nsis" }
}
```
I uruchom:
```bash
npx electron-builder --win
```

Po uruchomieniu `.exe`:
- Logowanie Microsoft otworzy prawdziwe okno logowania Xbox/Microsoft (`msmc`) i bezpiecznie zapamięta sesję w systemie.
- Launcher sam wykryje zainstalowaną Javę (17/21), automatycznie przygotuje loader **Fabric** (lub Vanilla), pobierze zaznaczone mody z Modrinth do folderu `mods` i uruchomi prawdziwy proces Minecraft Java Edition bezpośrednio z tego okna.
- Logi na żywo trafią prosto do zakładki **Logi**, a działającą grę możesz zatrzymać przyciskiem **Zatrzymaj grę**.
