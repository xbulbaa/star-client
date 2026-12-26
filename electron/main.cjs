const { app, BrowserWindow, ipcMain, shell, safeStorage } = require('electron');
const { execFile } = require('child_process');
const path = require('path');
const fs = require('fs');
const https = require('https');
const os = require('os');
const { startLocalAppServer } = require('./apiServer.cjs');

let mainWindow = null;
let localServer = null;
let localAppOrigin = null;
let cachedMclcAuth = null;
let cachedProfile = null;
let activeGameProcess = null;
let isLaunchingNow = false;
let cachedJavaMajor = null;

app.setName('Singularity Launcher');

const SESSION_FILE = () => path.join(app.getPath('userData'), 'ms-session.enc');

function resolveGameDir(rawDir) {
  if (typeof rawDir !== 'string' || !rawDir.trim()) {
    return path.join(app.getPath('appData'), '.singularity-launcher');
  }
  const expanded = rawDir.startsWith('~')
    ? path.join(os.homedir(), rawDir.slice(1))
    : rawDir;
  return path.resolve(expanded);
}

function send(channel, payload) {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send(channel, payload);
  }
}

function isAllowedHost(rawUrl, allowedHosts) {
  try {
    const parsed = new URL(rawUrl);
    return parsed.protocol === 'https:' && allowedHosts.includes(parsed.hostname);
  } catch {
    return false;
  }
}

function fetchJsonHttps(url, allowedHosts) {
  return new Promise((resolve, reject) => {
    if (!isAllowedHost(url, allowedHosts)) {
      reject(new Error('Niedozwolony adres HTTPS'));
      return;
    }
    const req = https.get(
      url,
      {
        timeout: 15000,
        headers: { 'User-Agent': 'SingularityLauncher/1.0 (desktop)' },
      },
      (res) => {
        if (res.statusCode !== 200) {
          res.resume();
          reject(new Error(`HTTP ${res.statusCode}`));
          return;
        }
        let data = '';
        res.setEncoding('utf8');
        res.on('data', (chunk) => {
          data += chunk;
          if (data.length > 3 * 1024 * 1024) {
            req.destroy(new Error('Odpowiedź zbyt duża'));
          }
        });
        res.on('end', () => {
          try {
            resolve(JSON.parse(data));
          } catch (err) {
            reject(err);
          }
        });
      },
    );
    req.on('timeout', () => req.destroy(new Error('Przekroczono czas połączenia')));
    req.on('error', reject);
  });
}

function downloadModJar(url, destPath, redirects = 0) {
  return new Promise((resolve, reject) => {
    if (redirects > 3) {
      reject(new Error('Zbyt wiele przekierowań podczas pobierania moda'));
      return;
    }
    if (!isAllowedHost(url, ['cdn.modrinth.com'])) {
      reject(new Error('Zablokowano pobieranie spoza cdn.modrinth.com'));
      return;
    }
    const tmpPath = `${destPath}.part`;
    const file = fs.createWriteStream(tmpPath);
    const req = https.get(
      url,
      {
        timeout: 30000,
        headers: { 'User-Agent': 'SingularityLauncher/1.0 (desktop)' },
      },
      (res) => {
        if (res.statusCode && res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
          file.close();
          fs.unlink(tmpPath, () => {});
          downloadModJar(res.headers.location, destPath, redirects + 1).then(resolve, reject);
          return;
        }
        if (res.statusCode !== 200) {
          file.close();
          fs.unlink(tmpPath, () => {});
          reject(new Error(`HTTP ${res.statusCode}`));
          return;
        }
        res.pipe(file);
        file.on('finish', () => {
          file.close(() => {
            fs.rename(tmpPath, destPath, (err) => {
              if (err) reject(err);
              else resolve(destPath);
            });
          });
        });
      },
    );
    req.on('timeout', () => {
      file.close();
      fs.unlink(tmpPath, () => {});
      req.destroy(new Error('Przekroczono czas pobierania moda'));
    });
    req.on('error', (err) => {
      file.close();
      fs.unlink(tmpPath, () => {});
      reject(err);
    });
  });
}

function detectJavaMajor() {
  if (cachedJavaMajor) return Promise.resolve(cachedJavaMajor);
  return new Promise((resolve) => {
    execFile('java', ['-version'], { timeout: 6000 }, (_err, stdout, stderr) => {
      const output = `${stdout || ''}\n${stderr || ''}`;
      const m = output.match(/version "(\d+)(?:\.(\d+))?/i);
      if (!m) {
        resolve(null);
        return;
      }
      const first = Number(m[1]);
      const major = first === 1 && m[2] ? Number(m[2]) : first;
      if (Number.isFinite(major)) cachedJavaMajor = major;
      resolve(Number.isFinite(major) ? major : null);
    });
  });
}

function requiredJavaForVersion(mcVersion) {
  const m = String(mcVersion).match(/^1\.(\d+)(?:\.(\d+))?/);
  if (!m) return 21; // Modern snapshots require Java 21
  const minor = Number(m[1]);
  const patch = Number(m[2] || 0);
  if (minor > 20 || (minor === 20 && patch >= 5)) return 21;
  if (minor >= 17) return 17;
  return 8;
}

function stripLegacyVoidPackFromOptions(instanceDir) {
  const optionsPath = path.join(instanceDir, 'options.txt');
  if (!fs.existsSync(optionsPath)) return;
  try {
    const rawOptions = fs.readFileSync(optionsPath, 'utf8');
    const packEntry = 'file/Singularity-Void-GUI.zip';
    if (!rawOptions.includes(packEntry)) return;
    const nextLines = rawOptions.split(/\r?\n/).map((line) => {
      if (!line.startsWith('resourcePacks:')) return line;
      try {
        const parsed = JSON.parse(line.slice('resourcePacks:'.length).trim());
        if (Array.isArray(parsed)) {
          const filtered = parsed.filter((item) => item !== packEntry);
          return `resourcePacks:${JSON.stringify(filtered)}`;
        }
      } catch {
        // leave unchanged if unparseable
      }
      return line;
    });
    fs.writeFileSync(optionsPath, nextLines.join('\n'), 'utf8');
  } catch {
    // ignore cleanup failures
  }
}

function removeStaleVoidJars(instanceDir, keepFilename = null) {
  try {
    const modsDir = path.join(instanceDir, 'mods');
    if (!fs.existsSync(modsDir)) return 0;
    const keepLower = keepFilename ? keepFilename.toLowerCase() : null;
    let removed = 0;
    for (const file of fs.readdirSync(modsDir)) {
      if (
        /^(void-client|singularity-void-client)-.*\.jar$/i.test(file) &&
        (!keepLower || file.toLowerCase() !== keepLower)
      ) {
        fs.unlinkSync(path.join(modsDir, file));
        removed++;
      }
    }
    return removed;
  } catch {
    return 0;
  }
}

function getVoidClientTargetForVersion(safeVersion) {
  if (safeVersion === '1.21.4') {
    return {
      filename: 'void-client-1.2.0.jar',
      buildDir: 'void-client',
    };
  }
  if (safeVersion === '1.21.6' || safeVersion === '1.21.7' || safeVersion === '1.21.8') {
    return {
      filename: 'void-client-mc1.21.8-1.2.0.jar',
      buildDir: 'void-client-1.21.8',
    };
  }
  return null;
}

function syncVoidFabricMod(root, instanceDir, safeLoader, safeVersion, base64Bundle) {
  // Never install as a resource pack (txt); remove legacy resource pack entry if present
  stripLegacyVoidPackFromOptions(instanceDir);

  const modWorkspaceDir = path.join(root, 'singularity-void-mod');
  fs.mkdirSync(modWorkspaceDir, { recursive: true });

  if (typeof base64Bundle === 'string' && base64Bundle.length >= 16) {
    const zipBuf = Buffer.from(base64Bundle, 'base64');
    if (zipBuf.length >= 22 && zipBuf.length <= 5 * 1024 * 1024 && zipBuf[0] === 0x50 && zipBuf[1] === 0x4b) {
      fs.writeFileSync(path.join(modWorkspaceDir, 'void-client-1.2.0-fabric.zip'), zipBuf);
    }
  }

  // Pick the exact native Void Client build matching this Minecraft version (1.21.4 vs 1.21.6–1.21.8)
  const target = safeLoader === 'fabric' ? getVoidClientTargetForVersion(safeVersion) : null;
  if (!target) {
    removeStaleVoidJars(instanceDir, null);
    return safeLoader !== 'fabric' ? 'skipped_non_fabric' : 'skipped_version_mismatch';
  }

  // Always drop any stale jar from the OTHER Minecraft version before installing the matching one
  removeStaleVoidJars(instanceDir, target.filename);

  // Prefer the matching Void Client jar bundled directly inside the desktop launcher app (.exe)
  const candidates = [
    path.join(__dirname, 'void-client', target.filename),
    path.join(modWorkspaceDir, target.filename),
    path.join(modWorkspaceDir, target.buildDir, 'build', 'libs', target.filename),
    ...(safeVersion === '1.21.4'
      ? [
          path.join(modWorkspaceDir, 'singularity-void-client-1.1.0.jar'),
          path.join(modWorkspaceDir, 'singularity-void-client', 'build', 'libs', 'singularity-void-client-1.1.0.jar'),
        ]
      : []),
  ];
  const builtJar = candidates.find((p) => fs.existsSync(p));
  if (builtJar) {
    const modsDir = path.join(instanceDir, 'mods');
    fs.mkdirSync(modsDir, { recursive: true });
    const destJar = path.join(modsDir, path.basename(builtJar));
    const needsCopy =
      !fs.existsSync(destJar) ||
      fs.statSync(destJar).size !== fs.statSync(builtJar).size;
    if (needsCopy) {
      fs.copyFileSync(builtJar, destJar);
    }
    return 'installed_jar';
  }
  return 'synced_source';
}

function saveEncryptedSession(xboxParentToken, profile) {
  try {
    if (!safeStorage.isEncryptionAvailable()) return;
    const payload = JSON.stringify({ parentToken: xboxParentToken, profile });
    const encrypted = safeStorage.encryptString(payload);
    fs.writeFileSync(SESSION_FILE(), encrypted);
  } catch {
    // ignore persistence errors silently
  }
}

function clearSavedSession() {
  cachedMclcAuth = null;
  cachedProfile = null;
  try {
    if (fs.existsSync(SESSION_FILE())) fs.unlinkSync(SESSION_FILE());
  } catch {
    // ignore
  }
}

function mapProfile(token) {
  const p = token.profile || {};
  const skin = Array.isArray(p.skins) ? p.skins.find((s) => s.state === 'ACTIVE') || p.skins[0] : null;
  const cape = Array.isArray(p.capes) ? p.capes.find((c) => c.state === 'ACTIVE') || p.capes[0] : null;
  const model = skin && String(skin.variant || '').toUpperCase() === 'SLIM' ? 'slim' : 'classic';
  return {
    id: p.id || cachedMclcAuth?.uuid || 'ms-user',
    name: p.name || cachedMclcAuth?.name || 'Gracz',
    model,
    skinUrl: skin?.url || null,
    capeUrl: cape?.url || null,
    authMethod: 'microsoft',
    loggedInAt: Date.now(),
  };
}

async function performInteractiveLogin() {
  const { Auth } = require('msmc');
  const authManager = new Auth('select_account');
  const xboxManager = await authManager.launch('electron');
  const token = await xboxManager.getMinecraft();
  if (!token || !token.profile || !token.profile.id) {
    clearSavedSession();
    throw new Error('To konto Microsoft nie posiada licencji Minecraft: Java Edition.');
  }
  const mclcAuth = token.mclc();
  if (!mclcAuth || !mclcAuth.access_token) {
    clearSavedSession();
    throw new Error('Nie udało się uzyskać tokenu dostępu dla Minecraft: Java Edition.');
  }
  cachedMclcAuth = mclcAuth;
  cachedProfile = mapProfile(token);
  if (typeof xboxManager.save === 'function') {
    saveEncryptedSession(xboxManager.save(), cachedProfile);
  }
  return cachedProfile;
}

function findCachedLoaderProfile(root, prefix, mcVersion) {
  try {
    const versionsDir = path.join(root, 'versions');
    if (!fs.existsSync(versionsDir)) return null;
    const suffix = `-${mcVersion}`;
    const entries = fs
      .readdirSync(versionsDir)
      .filter((name) => name.startsWith(prefix) && name.endsWith(suffix))
      .sort()
      .reverse();
    for (const id of entries) {
      if (fs.existsSync(path.join(versionsDir, id, `${id}.json`))) {
        return id;
      }
    }
  } catch {
    // ignore scan errors
  }
  return null;
}

async function ensureFabricProfile(mcVersion, root) {
  const cached = findCachedLoaderProfile(root, 'fabric-loader-', mcVersion);
  if (cached) return cached;

  const loaders = await fetchJsonHttps(
    `https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(mcVersion)}`,
    ['meta.fabricmc.net'],
  );
  if (!Array.isArray(loaders) || loaders.length === 0) {
    throw new Error(`Nie znaleziono Fabric Loader dla Minecraft ${mcVersion}.`);
  }
  const stable = loaders.find((l) => l?.loader?.stable) || loaders[0];
  const loaderVer = stable?.loader?.version;
  if (!loaderVer || !/^[0-9a-zA-Z._-]+$/.test(loaderVer)) {
    throw new Error('Nieprawidłowa wersja Fabric Loader z API.');
  }
  const customId = `fabric-loader-${loaderVer}-${mcVersion}`;
  const versionDir = path.join(root, 'versions', customId);
  const jsonPath = path.join(versionDir, `${customId}.json`);
  if (!fs.existsSync(jsonPath)) {
    fs.mkdirSync(versionDir, { recursive: true });
    const profileJson = await fetchJsonHttps(
      `https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(mcVersion)}/${encodeURIComponent(loaderVer)}/profile/json`,
      ['meta.fabricmc.net'],
    );
    fs.writeFileSync(jsonPath, JSON.stringify(profileJson, null, 2), 'utf8');
    send('singularity:log', {
      level: 'MODS',
      source: 'Fabric',
      message: `Automatycznie pobrano i zainstalowano Fabric ${loaderVer} dla Minecraft ${mcVersion}.`,
    });
  }
  return customId;
}

async function ensureQuiltProfile(mcVersion, root) {
  const cached = findCachedLoaderProfile(root, 'quilt-loader-', mcVersion);
  if (cached) return cached;

  const loaders = await fetchJsonHttps(
    `https://meta.quiltmc.org/v3/versions/loader/${encodeURIComponent(mcVersion)}`,
    ['meta.quiltmc.org'],
  );
  if (!Array.isArray(loaders) || loaders.length === 0) {
    throw new Error(`Nie znaleziono Quilt Loader dla Minecraft ${mcVersion}.`);
  }
  const loaderVer = loaders[0]?.loader?.version;
  if (!loaderVer || !/^[0-9a-zA-Z._-]+$/.test(loaderVer)) {
    throw new Error('Nieprawidłowa wersja Quilt Loader z API.');
  }
  const customId = `quilt-loader-${loaderVer}-${mcVersion}`;
  const versionDir = path.join(root, 'versions', customId);
  const jsonPath = path.join(versionDir, `${customId}.json`);
  if (!fs.existsSync(jsonPath)) {
    fs.mkdirSync(versionDir, { recursive: true });
    const profileJson = await fetchJsonHttps(
      `https://meta.quiltmc.org/v3/versions/loader/${encodeURIComponent(mcVersion)}/${encodeURIComponent(loaderVer)}/profile/json`,
      ['meta.quiltmc.org'],
    );
    fs.writeFileSync(jsonPath, JSON.stringify(profileJson, null, 2), 'utf8');
    send('singularity:log', {
      level: 'MODS',
      source: 'Quilt',
      message: `Automatycznie pobrano i zainstalowano Quilt ${loaderVer} dla Minecraft ${mcVersion}.`,
    });
  }
  return customId;
}

async function resolveModrinthFileForVersion(projectId, mcVersion, loader) {
  if (!/^[a-zA-Z0-9_-]{2,64}$/.test(String(projectId || ''))) return null;
  const loaderList = loader === 'quilt' ? ['quilt', 'fabric'] : [loader];
  const url = `https://api.modrinth.com/v2/project/${encodeURIComponent(projectId)}/version?loaders=${encodeURIComponent(JSON.stringify(loaderList))}&game_versions=${encodeURIComponent(JSON.stringify([mcVersion]))}`;
  try {
    const versions = await fetchJsonHttps(url, ['api.modrinth.com']);
    if (!Array.isArray(versions) || versions.length === 0) return null;
    const files = versions[0]?.files || [];
    const primary = files.find((f) => f.primary) || files[0];
    if (!primary?.url || !primary?.filename) return null;
    return { url: primary.url, filename: primary.filename, version: versions[0].version_number };
  } catch {
    return null;
  }
}

async function createWindow() {
  const iconPath = path.join(__dirname, 'icon.png');
  const distDir = path.join(__dirname, '..', 'dist');
  const devUrl = process.env.SINGULARITY_DEV_URL;

  if (!devUrl && !localServer) {
    const started = await startLocalAppServer(distDir);
    localServer = started.server;
    localAppOrigin = started.url;
  }

  mainWindow = new BrowserWindow({
    title: 'Singularity Launcher',
    width: 1280,
    height: 800,
    minWidth: 960,
    minHeight: 640,
    backgroundColor: '#03050a',
    autoHideMenuBar: true,
    icon: fs.existsSync(iconPath) ? iconPath : undefined,
    webPreferences: {
      preload: path.join(__dirname, 'preload.cjs'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });

  const targetUrl = devUrl || localAppOrigin;
  await mainWindow.loadURL(targetUrl);

  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (url.startsWith('https://')) shell.openExternal(url);
    return { action: 'deny' };
  });

  mainWindow.webContents.on('will-navigate', (event, url) => {
    if (targetUrl && url.startsWith(targetUrl)) return;
    event.preventDefault();
    if (url.startsWith('https://')) shell.openExternal(url);
  });
}

ipcMain.handle('singularity:restore-session', async () => {
  try {
    if (!safeStorage.isEncryptionAvailable() || !fs.existsSync(SESSION_FILE())) return null;
    const raw = safeStorage.decryptString(fs.readFileSync(SESSION_FILE()));
    const parsed = JSON.parse(raw);
    if (!parsed?.parentToken) return null;
    const { Auth } = require('msmc');
    const authManager = new Auth('select_account');
    const xboxManager = await authManager.refresh(parsed.parentToken);
    const token = await xboxManager.getMinecraft();
    if (!token?.profile?.id) {
      clearSavedSession();
      return null;
    }
    cachedMclcAuth = token.mclc();
    cachedProfile = mapProfile(token);
    if (typeof xboxManager.save === 'function') {
      saveEncryptedSession(xboxManager.save(), cachedProfile);
    }
    return cachedProfile;
  } catch {
    clearSavedSession();
    return null;
  }
});

ipcMain.handle('singularity:login-microsoft', async () => {
  try {
    return await performInteractiveLogin();
  } catch (err) {
    const msg = err && err.message ? err.message : 'Anulowano logowanie Microsoft.';
    throw new Error(msg.includes('closed') ? 'Zamknięto okno logowania Microsoft.' : msg);
  }
});

ipcMain.handle('singularity:logout', async () => {
  clearSavedSession();
  return { ok: true };
});

function resolveInstanceDir(root, safeVersion, safeLoader, rawProfileId) {
  if (typeof rawProfileId === 'string' && /^[a-zA-Z0-9_-]{2,48}$/.test(rawProfileId)) {
    return path.join(root, 'instances', rawProfileId);
  }
  return path.join(root, 'instances', `${safeVersion}-${safeLoader}`);
}

ipcMain.handle('singularity:open-mods-folder', async (_event, payload) => {
  const isObj = payload && typeof payload === 'object';
  const rawDir = isObj ? payload.gameDir : payload;
  const rawVersion = isObj ? payload.version : null;
  const rawLoader = isObj ? payload.loader : null;
  const rawProfileId = isObj ? payload.profileId : null;
  const root = resolveGameDir(rawDir);

  let modsDir = path.join(root, 'mods');
  if (typeof rawProfileId === 'string' && /^[a-zA-Z0-9_-]{2,48}$/.test(rawProfileId)) {
    modsDir = path.join(root, 'instances', rawProfileId, 'mods');
  } else if (
    typeof rawVersion === 'string' &&
    /^[0-9a-zA-Z._-]{2,24}$/.test(rawVersion) &&
    ['vanilla', 'fabric', 'quilt', 'forge', 'neoforge'].includes(rawLoader)
  ) {
    modsDir = path.join(root, 'instances', `${rawVersion}-${rawLoader}`, 'mods');
  }

  fs.mkdirSync(modsDir, { recursive: true });
  await shell.openPath(modsDir);
  return modsDir;
});

ipcMain.handle('singularity:stop-minecraft', async () => {
  if (activeGameProcess && !activeGameProcess.killed) {
    try {
      activeGameProcess.kill('SIGTERM');
    } catch {
      // ignore
    }
    activeGameProcess = null;
    send('singularity:log', { level: 'WARN', source: 'Minecraft', message: 'Wysłano sygnał zatrzymania procesu gry.' });
    send('singularity:progress', { stage: '', percent: 0, running: false, closed: true });
    return { stopped: true };
  }
  return { stopped: false };
});

ipcMain.handle('singularity:launch-minecraft', async (_event, payload) => {
  if (isLaunchingNow) {
    throw new Error('Uruchamianie już trwa.');
  }
  if (activeGameProcess && !activeGameProcess.killed) {
    throw new Error('Minecraft: Java Edition jest już uruchomiony.');
  }

  isLaunchingNow = true;
  try {
    const { Client } = require('minecraft-launcher-core');
    const {
      version,
      versionType,
      loader,
      ramGb,
      resolution,
      jvmArgs,
      gameDir: rawDir,
      mods,
      expectedAccountId,
      expectedAccountName,
      profileId,
      enableVoidGui,
      voidModBundleBase64,
    } = payload || {};

    const safeVersion =
      typeof version === 'string' && /^[0-9a-zA-Z._-]{2,24}$/.test(version) ? version : '1.21.4';
    const safeVersionType = versionType === 'snapshot' ? 'snapshot' : 'release';
    const safeLoader = ['vanilla', 'fabric', 'quilt', 'forge', 'neoforge'].includes(loader)
      ? loader
      : 'vanilla';
    const safeRam = Number.isFinite(ramGb) ? Math.max(2, Math.min(32, Math.round(ramGb))) : 4;
    const root = resolveGameDir(rawDir);
    // Isolate mods/saves strictly per profile so two profiles never share installed mods
    const instanceDir = resolveInstanceDir(root, safeVersion, safeLoader, profileId);
    const modsDir = path.join(instanceDir, 'mods');
    fs.mkdirSync(modsDir, { recursive: true });

    // Step 1: Strictly require Microsoft OAuth session matching the selected account
    const normExpectedId = typeof expectedAccountId === 'string' ? expectedAccountId.replace(/-/g, '').toLowerCase() : '';
    const normCachedId = typeof cachedProfile?.id === 'string' ? cachedProfile.id.replace(/-/g, '').toLowerCase() : '';

    if (!cachedMclcAuth || (normExpectedId && normCachedId && normExpectedId !== normCachedId)) {
      send('singularity:progress', {
        stage: expectedAccountName
          ? `Wymagane logowanie Microsoft dla ${expectedAccountName}...`
          : 'Logowanie do konta Microsoft (Java Edition)...',
        percent: 8,
        running: false,
      });
      await performInteractiveLogin();
    }

    const activeId = typeof cachedProfile?.id === 'string' ? cachedProfile.id.replace(/-/g, '').toLowerCase() : '';
    if (normExpectedId && activeId && normExpectedId !== activeId) {
      throw new Error(
        `Zalogowano na inne konto Microsoft (${cachedProfile?.name || 'nieznane'}) niż wybrane (${expectedAccountName || expectedAccountId}).`,
      );
    }

    send('singularity:log', {
      level: 'INFO',
      source: 'Auth',
      message: `Konto Microsoft zweryfikowane (Java Edition): ${cachedProfile?.name || cachedMclcAuth.name}.`,
    });

    // Step 2: Verify Java version matching the chosen Minecraft version
    send('singularity:progress', {
      stage: `Sprawdzanie Java dla Minecraft ${safeVersion}...`,
      percent: 16,
      running: false,
    });
    const javaMajor = await detectJavaMajor();
    const minJava = requiredJavaForVersion(safeVersion);
    if (!javaMajor) {
      throw new Error(
        `Nie wykryto Java w systemie. Zainstaluj Java ${minJava} (Adoptium Temurin), aby uruchomić Minecraft ${safeVersion}.`,
      );
    }
    if (javaMajor < minJava) {
      throw new Error(
        `Wykryto Java ${javaMajor}, a Minecraft ${safeVersion} wymaga co najmniej Java ${minJava}.`,
      );
    }
    send('singularity:log', {
      level: 'INFO',
      source: 'Java',
      message: `Wykryto Java ${javaMajor} (wymagane >= ${minJava} dla ${safeVersion}).`,
    });

    // Step 3: Automatically download and install loader files for the selected version
    let customVersionId = null;
    if (safeLoader === 'fabric') {
      send('singularity:progress', {
        stage: `Pobieranie plików Fabric dla ${safeVersion}...`,
        percent: 24,
        running: false,
      });
      customVersionId = await ensureFabricProfile(safeVersion, root);
    } else if (safeLoader === 'quilt') {
      send('singularity:progress', {
        stage: `Pobieranie plików Quilt dla ${safeVersion}...`,
        percent: 24,
        running: false,
      });
      customVersionId = await ensureQuiltProfile(safeVersion, root);
    } else if (safeLoader === 'forge' || safeLoader === 'neoforge') {
      send('singularity:log', {
        level: 'WARN',
        source: 'Loader',
        message: `Automatyczny instalator wbudowany jest dla Vanilla, Fabric i Quilt. Dla „${safeLoader}” (${safeVersion}) sprawdź instalację w ${root}/versions.`,
      });
    }

    // Local mod cache avoids slow Modrinth HTTP roundtrips on repeat launches (instant start!)
    const modCachePath = path.join(instanceDir, '.void-mod-cache.json');
    let modCache = {};
    try {
      if (fs.existsSync(modCachePath)) {
        modCache = JSON.parse(fs.readFileSync(modCachePath, 'utf8')) || {};
      }
    } catch {
      modCache = {};
    }
    let modCacheDirty = false;

    // Step 4: Resolve & download version-compatible Modrinth .jar mods (cached + parallel)
    if (safeLoader !== 'vanilla' && Array.isArray(mods) && mods.length > 0) {
      const pending = mods.filter((mod) => {
        if (!mod || !mod.project_id) return false;
        const key = `${mod.project_id}:${safeVersion}:${safeLoader}`;
        const cachedFile = modCache[key];
        if (cachedFile && fs.existsSync(path.join(modsDir, cachedFile))) return false;
        if (mod.filename && fs.existsSync(path.join(modsDir, path.basename(String(mod.filename))))) {
          modCache[key] = path.basename(String(mod.filename));
          modCacheDirty = true;
          return false;
        }
        return true;
      });
      if (pending.length > 0) {
        send('singularity:progress', {
          stage: `Pobieranie modów (${pending.length})...`,
          percent: 32,
          running: false,
        });
        await Promise.allSettled(
          pending.map(async (mod) => {
            const matched = await resolveModrinthFileForVersion(mod.project_id, safeVersion, safeLoader);
            if (!matched || !matched.url || !matched.filename || !matched.filename.endsWith('.jar')) {
              send('singularity:log', {
                level: 'WARN',
                source: 'Modrinth',
                message: `Brak wersji moda „${mod.title || mod.project_id}” dla ${safeVersion} (${safeLoader}) — pomijam.`,
              });
              return;
            }
            const targetFile = path.basename(matched.filename);
            const dest = path.join(modsDir, targetFile);
            if (!fs.existsSync(dest)) {
              await downloadModJar(matched.url, dest);
              send('singularity:log', {
                level: 'MODS',
                source: 'Modrinth',
                message: `Pobrano ${targetFile} (${safeVersion} ${safeLoader}).`,
              });
            }
            modCache[`${mod.project_id}:${safeVersion}:${safeLoader}`] = targetFile;
            modCacheDirty = true;
          }),
        );
      }
    }

    // Step 4b: Sync built-in Void Client inside the desktop launcher (NOT a resource pack / txt)
    if (enableVoidGui) {
      try {
        const status = syncVoidFabricMod(root, instanceDir, safeLoader, safeVersion, voidModBundleBase64);
        if (status === 'installed_jar') {
          // Ensure Fabric API is installed automatically so Void Client starts without manual downloads
          const hasFabricApi =
            fs.existsSync(modsDir) &&
            fs.readdirSync(modsDir).some((f) => /fabric-api/i.test(f) && f.endsWith('.jar'));
          if (!hasFabricApi) {
            const fabricApi = await resolveModrinthFileForVersion('fabric-api', safeVersion, 'fabric');
            if (fabricApi && fabricApi.url && fabricApi.filename.endsWith('.jar')) {
              await downloadModJar(fabricApi.url, path.join(modsDir, path.basename(fabricApi.filename)));
              send('singularity:log', {
                level: 'MODS',
                source: 'Void Client',
                message: `Automatycznie pobrano wymaganą bibliotekę ${path.basename(fabricApi.filename)}.`,
              });
            }
          }
          send('singularity:log', {
            level: 'MODS',
            source: 'Void Client',
            message: 'Załadowano wbudowany Void Client (kosmiczne menu + bezramkowe ESC 3D + 12 modułów HUD, EQ domyślne).',
          });
        } else if (status === 'skipped_version_mismatch') {
          send('singularity:log', {
            level: 'WARN',
            source: 'Void Client',
            message: `Mod GUI Void Client (Fabric 1.21.4 oraz 1.21.6–1.21.8) został automatycznie pominięty dla Minecraft ${safeVersion}, aby uniknąć crasha — FPS Boost działa normalnie.`,
          });
        } else if (status === 'synced_source') {
          send('singularity:log', {
            level: 'INFO',
            source: 'Void Client',
            message: `Zapisano źródła Void Client w ${path.join(root, 'singularity-void-mod')} (zbuduj raz przez BUILD.bat — launcher potem sam go ładuje).`,
          });
        }
      } catch (err) {
        send('singularity:log', {
          level: 'WARN',
          source: 'Void Client',
          message: `Nie udało się zsynchronizować Void Client: ${err && err.message ? err.message : 'błąd zapisu'}.`,
        });
      }

      // Step 4c: Built-in Void FPS + Fast Startup Engine (cached & parallel — 0 ms on repeat launches!)
      if (safeLoader === 'fabric') {
        const AUTO_FPS_MODS = [
          { slug: 'sodium', label: 'Sodium', match: /sodium/i },
          { slug: 'lithium', label: 'Lithium', match: /lithium/i },
          { slug: 'ferrite-core', label: 'FerriteCore', match: /ferrite/i },
          { slug: 'modernfix', label: 'ModernFix', match: /modernfix/i },
          { slug: 'entityculling', label: 'Entity Culling', match: /entityculling|entity-culling/i },
          { slug: 'immediatelyfast', label: 'ImmediatelyFast', match: /immediatelyfast/i },
          { slug: 'krypton', label: 'Krypton', match: /krypton/i },
        ];
        const existingJars = fs.existsSync(modsDir)
          ? fs.readdirSync(modsDir).filter((f) => f.endsWith('.jar'))
          : [];
        const missing = [];
        let installedFpsCount = 0;

        for (const entry of AUTO_FPS_MODS) {
          const cacheKey = `${entry.slug}:${safeVersion}:fabric`;
          if (
            existingJars.some((f) => entry.match.test(f)) ||
            (modCache[cacheKey] && fs.existsSync(path.join(modsDir, modCache[cacheKey]))) ||
            modCache[cacheKey] === '__missing__'
          ) {
            if (modCache[cacheKey] !== '__missing__') installedFpsCount++;
          } else {
            missing.push(entry);
          }
        }

        if (missing.length > 0) {
          send('singularity:progress', {
            stage: `Pobieranie optymalizacji FPS i szybkiego startu (${missing.length})...`,
            percent: 40,
            running: false,
          });
          const results = await Promise.allSettled(
            missing.map(async (entry) => {
              const matched = await resolveModrinthFileForVersion(entry.slug, safeVersion, 'fabric');
              if (matched && matched.url && matched.filename && matched.filename.endsWith('.jar')) {
                const targetName = path.basename(matched.filename);
                const dest = path.join(modsDir, targetName);
                if (!fs.existsSync(dest)) {
                  await downloadModJar(matched.url, dest);
                }
                modCache[`${entry.slug}:${safeVersion}:fabric`] = targetName;
                modCacheDirty = true;
                return true;
              }
              modCache[`${entry.slug}:${safeVersion}:fabric`] = '__missing__';
              modCacheDirty = true;
              return false;
            }),
          );
          for (const r of results) {
            if (r.status === 'fulfilled' && r.value) installedFpsCount++;
          }
        }

        if (installedFpsCount > 0) {
          send('singularity:log', {
            level: 'MODS',
            source: 'FPS Boost',
            message: `Silnik FPS + szybki start aktywny (${installedFpsCount}/${AUTO_FPS_MODS.length}: Sodium, Lithium, FerriteCore, ModernFix, EntityCulling, ImmediatelyFast, Krypton).`,
          });
        }
      }

      if (modCacheDirty) {
        try {
          fs.writeFileSync(modCachePath, JSON.stringify(modCache, null, 2), 'utf8');
        } catch {
          // ignore cache write issues
        }
      }

      // First-run safe options.txt FPS tuning inside this profile (never overwrites user's later changes)
      try {
        const fpsMarker = path.join(instanceDir, '.void-fps-applied');
        if (!fs.existsSync(fpsMarker)) {
          const optsPath = path.join(instanceDir, 'options.txt');
          const defaults = {
            enableVsync: 'false',
            maxFps: '260',
            entityShadows: 'false',
            simulationDistance: '6',
            biomeBlendRadius: '1',
            particles: '1',
          };
          const lines = fs.existsSync(optsPath)
            ? fs.readFileSync(optsPath, 'utf8').split(/\r?\n/)
            : [];
          const seen = new Set();
          const updated = lines.map((line) => {
            const idx = line.indexOf(':');
            if (idx > 0) {
              const key = line.slice(0, idx);
              if (Object.prototype.hasOwnProperty.call(defaults, key)) {
                seen.add(key);
                return `${key}:${defaults[key]}`;
              }
            }
            return line;
          });
          for (const [k, v] of Object.entries(defaults)) {
            if (!seen.has(k)) updated.push(`${k}:${v}`);
          }
          fs.writeFileSync(optsPath, updated.filter((l, i, arr) => l !== '' || i < arr.length - 1).join('\n') + '\n', 'utf8');
          fs.writeFileSync(fpsMarker, '1\n', 'utf8');
          send('singularity:log', {
            level: 'INFO',
            source: 'FPS Boost',
            message: 'Zastosowano początkowy profil wysokiej płynności w options.txt (bez limitu VSync, bez cieni encji).',
          });
        }
      } catch {
        // ignore options write issues
      }
    } else {
      // User disabled Void Client sync — remove any stale void-client jar from this profile
      const removed = removeStaleVoidJars(instanceDir);
      if (removed > 0) {
        send('singularity:log', {
          level: 'INFO',
          source: 'Void Client',
          message: `Usunięto wyłączony mod Void Client z tego profilu (${removed}).`,
        });
      }
      if (modCacheDirty) {
        try {
          fs.writeFileSync(modCachePath, JSON.stringify(modCache, null, 2), 'utf8');
        } catch {
          // ignore cache write issues
        }
      }
    }

    // Step 5: Auto-download official Mojang version client.jar, libraries, assets, natives & launch Java
    const opts = {
      authorization: cachedMclcAuth,
      root,
      version: customVersionId
        ? { number: safeVersion, type: safeVersionType, custom: customVersionId }
        : { number: safeVersion, type: safeVersionType },
      overrides: {
        gameDirectory: instanceDir,
      },
      memory: {
        max: `${safeRam}G`,
        min: `${Math.min(1, safeRam)}G`,
      },
    };

    const userTokens =
      typeof jvmArgs === 'string' && jvmArgs.trim()
        ? jvmArgs.trim().split(/\s+/).filter((t) => t.startsWith('-'))
        : [];
    const hasCustomGc = userTokens.some((t) => t.includes('UseG1GC') || t.includes('UseZGC') || t.includes('UseShenandoahGC'));
    // Fast-start G1GC flags (removed AlwaysPreTouch which stalls startup by 3-8s; prefer IPv4 to skip slow DNS timeouts)
    const voidGcFlags = enableVoidGui && !hasCustomGc
      ? [
          '-Djava.net.preferIPv4Stack=true',
          '-XX:+UseG1GC',
          '-XX:+ParallelRefProcEnabled',
          '-XX:MaxGCPauseMillis=130',
          '-XX:+UnlockExperimentalVMOptions',
          '-XX:+DisableExplicitGC',
          '-XX:G1NewSizePercent=30',
          '-XX:G1MaxNewSizePercent=40',
          '-XX:G1HeapRegionSize=8M',
          '-XX:G1ReservePercent=20',
          '-XX:G1HeapWastePercent=5',
          '-XX:G1MixedGCCountTarget=4',
          '-XX:InitiatingHeapOccupancyPercent=15',
          '-XX:G1MixedGCLiveThresholdPercent=90',
          '-XX:G1RSetUpdatingPauseTimePercent=5',
          '-XX:SurvivorRatio=32',
          '-XX:+PerfDisableSharedMem',
          '-XX:MaxTenuringThreshold=1',
        ]
      : ['-Djava.net.preferIPv4Stack=true'];
    const combinedArgs = [...voidGcFlags, ...userTokens];
    if (combinedArgs.length > 0) {
      opts.customArgs = combinedArgs;
    }

    if (resolution === 'fullscreen') {
      opts.window = { fullscreen: true };
    } else if (typeof resolution === 'string' && /^\d+x\d+$/.test(resolution)) {
      const [w, h] = resolution.split('x').map(Number);
      opts.window = { width: w, height: h };
    }

    const launcher = new Client();

    launcher.on('debug', (e) => {
      send('singularity:log', { level: 'INFO', source: 'JVM', message: String(e) });
    });

    launcher.on('data', (e) => {
      const line = String(e).trim();
      if (line) send('singularity:log', { level: 'GAME', source: 'Minecraft', message: line });
    });

    launcher.on('progress', (e) => {
      const pct = e.total > 0 ? Math.min(98, Math.round(44 + (e.task / e.total) * 54)) : 60;
      send('singularity:progress', {
        stage: `Pobieranie plików Minecraft ${safeVersion} (${e.type || 'assets'}): ${e.task}/${e.total}`,
        percent: pct,
        running: false,
      });
    });

    launcher.on('close', (code) => {
      activeGameProcess = null;
      send('singularity:log', {
        level: code === 0 ? 'INFO' : 'WARN',
        source: 'Minecraft',
        message: `Proces gry zakończony (kod ${code}).`,
      });
      send('singularity:progress', { stage: '', percent: 0, running: false, closed: true });
    });

    send('singularity:progress', {
      stage: `Pobieranie plików i uruchamianie Minecraft ${safeVersion} (${safeLoader})...`,
      percent: 45,
      running: false,
    });
    const proc = await launcher.launch(opts);
    activeGameProcess = proc || null;
    send('singularity:progress', {
      stage: `Minecraft ${safeVersion} (${safeLoader}) uruchomiony`,
      percent: 100,
      running: true,
    });
    return { ok: true, root: instanceDir };
  } finally {
    isLaunchingNow = false;
  }
});

app.whenReady().then(() => {
  createWindow().catch((err) => {
    console.error('Failed to start Singularity Launcher:', err);
    app.quit();
  });
});

app.on('before-quit', () => {
  if (localServer) {
    try {
      localServer.close();
    } catch {
      // ignore
    }
    localServer = null;
  }
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
