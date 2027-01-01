const { app, BrowserWindow, ipcMain, screen, shell, safeStorage } = require('electron');
const { execFile } = require('child_process');
const path = require('path');
const fs = require('fs');
const https = require('https');
const crypto = require('crypto');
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

app.setName('Ametyst');

const SESSION_FILE = () => path.join(app.getPath('userData'), 'ms-session.enc');
const STATE_FILE = () => path.join(app.getPath('userData'), 'launcher-state.json');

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

function postJsonHttps(url, payload, allowedHosts, timeoutMs = 12000) {
  return new Promise((resolve, reject) => {
    if (!isAllowedHost(url, allowedHosts)) {
      reject(new Error('Niedozwolony adres HTTPS'));
      return;
    }
    const body = JSON.stringify(payload);
    const parsed = new URL(url);
    const req = https.request(
      {
        hostname: parsed.hostname,
        path: `${parsed.pathname}${parsed.search}`,
        method: 'POST',
        timeout: timeoutMs,
        headers: {
          'User-Agent': 'AmetystLauncher/1.3 (desktop)',
          'Content-Type': 'application/json',
          'Content-Length': Buffer.byteLength(body),
        },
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
          if (data.length > 4 * 1024 * 1024) {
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
    req.write(body);
    req.end();
  });
}

function computeFileSha1(filePath) {
  return new Promise((resolve, reject) => {
    const hash = crypto.createHash('sha1');
    const stream = fs.createReadStream(filePath);
    stream.on('data', (chunk) => hash.update(chunk));
    stream.on('end', () => resolve(hash.digest('hex')));
    stream.on('error', reject);
  });
}

function computeFileSha1Sync(filePath) {
  return crypto.createHash('sha1').update(fs.readFileSync(filePath)).digest('hex');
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

function getJavaMajorAtPath(javaBin) {
  return new Promise((resolve) => {
    execFile(javaBin, ['-version'], { timeout: 6000 }, (_err, stdout, stderr) => {
      const output = `${stdout || ''}\n${stderr || ''}`;
      const m = output.match(/version "(\d+)(?:\.(\d+))?/i);
      if (!m) {
        resolve(null);
        return;
      }
      const first = Number(m[1]);
      const major = first === 1 && m[2] ? Number(m[2]) : first;
      resolve(Number.isFinite(major) ? major : null);
    });
  });
}

function findJavaExecutable(dir, depth = 0) {
  if (depth > 4 || !fs.existsSync(dir)) return null;
  const binName = process.platform === 'win32' ? 'java.exe' : 'java';
  const direct = path.join(dir, 'bin', binName);
  if (fs.existsSync(direct)) return direct;
  try {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      if (!entry.isDirectory()) continue;
      const found = findJavaExecutable(path.join(dir, entry.name), depth + 1);
      if (found) return found;
    }
  } catch {
    // ignore unreadable dirs
  }
  return null;
}

function downloadFileWithRedirects(url, destPath, allowedHosts, onProgress, redirects = 0) {
  return new Promise((resolve, reject) => {
    if (redirects > 6) {
      reject(new Error('Zbyt wiele przekierowań podczas pobierania Java.'));
      return;
    }
    if (!isAllowedHost(url, allowedHosts)) {
      reject(new Error('Zablokowano pobieranie Java z nieznanego hosta.'));
      return;
    }
    const tmpPath = `${destPath}.part`;
    const file = fs.createWriteStream(tmpPath);
    const req = https.get(
      url,
      {
        timeout: 60000,
        headers: { 'User-Agent': 'AmetystLauncher/1.0 (desktop)' },
      },
      (res) => {
        if (res.statusCode && res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
          file.close();
          fs.unlink(tmpPath, () => {});
          downloadFileWithRedirects(res.headers.location, destPath, allowedHosts, onProgress, redirects + 1).then(resolve, reject);
          return;
        }
        if (res.statusCode !== 200) {
          file.close();
          fs.unlink(tmpPath, () => {});
          reject(new Error(`Nie udało się pobrać Java (HTTP ${res.statusCode}).`));
          return;
        }
        const total = Number(res.headers['content-length'] || 0);
        let received = 0;
        let lastPct = -1;
        res.on('data', (chunk) => {
          received += chunk.length;
          if (total > 0 && typeof onProgress === 'function') {
            const pct = Math.min(100, Math.round((received / total) * 100));
            if (pct !== lastPct && (pct % 5 === 0 || pct === 100)) {
              lastPct = pct;
              onProgress(pct, received, total);
            }
          }
        });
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
      req.destroy(new Error('Przekroczono czas pobierania Java.'));
    });
    req.on('error', (err) => {
      file.close();
      fs.unlink(tmpPath, () => {});
      reject(err);
    });
  });
}

function extractJavaArchive(archivePath, targetDir) {
  return new Promise((resolve, reject) => {
    fs.mkdirSync(targetDir, { recursive: true });
    if (process.platform === 'win32') {
      execFile(
        'powershell.exe',
        [
          '-NoProfile',
          '-NonInteractive',
          '-Command',
          `Expand-Archive -LiteralPath '${archivePath.replace(/'/g, "''")}' -DestinationPath '${targetDir.replace(/'/g, "''")}' -Force`,
        ],
        { timeout: 180000 },
        (err) => {
          if (err) reject(err);
          else resolve();
        },
      );
    } else {
      execFile('tar', ['-xzf', archivePath, '-C', targetDir], { timeout: 180000 }, (err) => {
        if (err) reject(err);
        else resolve();
      });
    }
  });
}

async function ensureJavaForVersion(minJava, root, send) {
  const sysMajor = await detectJavaMajor();
  if (sysMajor && sysMajor >= minJava) {
    return { javaPath: null, major: sysMajor, managed: false };
  }

  const runtimeDir = path.join(root, 'runtime', `java-${minJava}`);
  const existing = findJavaExecutable(runtimeDir);
  if (existing) {
    const existingMajor = await getJavaMajorAtPath(existing);
    if (existingMajor && existingMajor >= minJava) {
      return { javaPath: existing, major: existingMajor, managed: true };
    }
  }

  const platform =
    process.platform === 'win32'
      ? 'windows'
      : process.platform === 'darwin'
        ? 'mac'
        : 'linux';
  const arch = process.arch === 'arm64' ? 'aarch64' : 'x64';
  const ext = platform === 'windows' ? 'zip' : 'tar.gz';
  const url = `https://api.adoptium.net/v3/binary/latest/${minJava}/ga/${platform}/${arch}/jre/hotspot/normal/eclipse`;

  send('singularity:log', {
    level: 'INFO',
    source: 'Java',
    message: sysMajor
      ? `Systemowa Java ${sysMajor} jest za stara — pobieram automatycznie Eclipse Temurin Java ${minJava}...`
      : `Brak Java w systemie — pobieram automatycznie Eclipse Temurin Java ${minJava}...`,
  });
  send('singularity:progress', {
    stage: `Pobieranie Java ${minJava} (Eclipse Temurin)...`,
    percent: 20,
    running: false,
  });

  const archivePath = path.join(root, 'runtime', `temurin-jre-${minJava}-${platform}-${arch}.${ext}`);
  fs.mkdirSync(path.dirname(archivePath), { recursive: true });
  const allowedHosts = [
    'api.adoptium.net',
    'github.com',
    'objects.githubusercontent.com',
    'release-assets.githubusercontent.com',
  ];

  try {
    await downloadFileWithRedirects(url, archivePath, allowedHosts, (pct) => {
      send('singularity:progress', {
        stage: `Pobieranie Java ${minJava}: ${pct}%`,
        percent: 20 + Math.round(pct * 0.14),
        running: false,
      });
    });

    send('singularity:progress', {
      stage: `Rozpakowywanie Java ${minJava}...`,
      percent: 35,
      running: false,
    });
    fs.rmSync(runtimeDir, { recursive: true, force: true });
    await extractJavaArchive(archivePath, runtimeDir);

    const installedBin = findJavaExecutable(runtimeDir);
    if (!installedBin) {
      throw new Error(`Nie znaleziono pliku wykonywalnego Java po rozpakowaniu w ${runtimeDir}.`);
    }
    if (process.platform !== 'win32') {
      try {
        fs.chmodSync(installedBin, 0o755);
      } catch {
        // ignore chmod errors
      }
    }
    const installedMajor = (await getJavaMajorAtPath(installedBin)) || minJava;
    send('singularity:log', {
      level: 'INFO',
      source: 'Java',
      message: `Pobrano i zainstalowano lokalnie Java ${installedMajor} (${installedBin}).`,
    });
    return { javaPath: installedBin, major: installedMajor, managed: true };
  } finally {
    try {
      if (fs.existsSync(archivePath)) fs.unlinkSync(archivePath);
    } catch {
      // ignore cleanup error
    }
  }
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
  if (safeVersion === '1.20' || safeVersion === '1.20.1') {
    return {
      filename: 'void-client-mc1.20.1-1.2.0.jar',
      buildDir: 'void-client-1.20.1',
    };
  }
  if (safeVersion === '1.20.3' || safeVersion === '1.20.4') {
    return {
      filename: 'void-client-mc1.20.4-1.2.0.jar',
      buildDir: 'void-client-1.20.4',
    };
  }
  if (safeVersion === '1.21' || safeVersion === '1.21.1') {
    return {
      filename: 'void-client-mc1.21.1-1.2.0.jar',
      buildDir: 'void-client-1.21.1',
    };
  }
  if (safeVersion === '1.21.4') {
    return {
      filename: 'void-client-1.2.0.jar',
      buildDir: 'void-client',
    };
  }
  if (safeVersion === '1.21.5') {
    return {
      filename: 'void-client-mc1.21.5-1.2.0.jar',
      buildDir: 'void-client-1.21.5',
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

  // Pick the exact native Void Client build matching this Minecraft version (1.20.x–1.21.8)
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
    let needsCopy = !fs.existsSync(destJar);
    if (!needsCopy) {
      const srcStat = fs.statSync(builtJar);
      const dstStat = fs.statSync(destJar);
      needsCopy =
        srcStat.size !== dstStat.size ||
        computeFileSha1Sync(builtJar) !== computeFileSha1Sync(destJar);
    }
    if (needsCopy) {
      const tmpDest = `${destJar}.part`;
      fs.copyFileSync(builtJar, tmpDest);
      fs.renameSync(tmpDest, destJar);
    }
    return 'installed_jar';
  }
  return 'synced_source';
}

async function checkAndUpdateModsInInstance({
  instanceDir,
  safeVersion,
  safeLoader,
  profileId,
  modCache = null,
  trackedFpsJars = null,
  userMods = [],
  dryRun = false,
}) {
  const checkedAt = Date.now();
  if (!['fabric', 'quilt', 'forge', 'neoforge'].includes(safeLoader)) {
    return { ok: true, checked: 0, updated: [], pendingUpdates: [], checkedAt, skippedLoader: true };
  }
  const modsDir = path.join(instanceDir, 'mods');
  if (!fs.existsSync(modsDir)) {
    return { ok: true, checked: 0, updated: [], pendingUpdates: [], checkedAt };
  }

  const jarFiles = fs
    .readdirSync(modsDir)
    .filter((f) => f.endsWith('.jar') && !/^(void-client|singularity-void-client)-.*\.jar$/i.test(f));

  if (jarFiles.length === 0) {
    return { ok: true, checked: 0, updated: [], pendingUpdates: [], checkedAt };
  }

  const hashToFile = new Map();
  for (const file of jarFiles) {
    try {
      const sha1 = (await computeFileSha1(path.join(modsDir, file))).toLowerCase();
      hashToFile.set(sha1, file);
    } catch {
      // ignore unreadable jar
    }
  }
  if (hashToFile.size === 0) {
    return { ok: true, checked: 0, updated: [], pendingUpdates: [], checkedAt };
  }

  const loaderList = safeLoader === 'quilt' ? ['quilt', 'fabric'] : [safeLoader];
  let updatesMap = {};
  try {
    updatesMap = await postJsonHttps(
      'https://api.modrinth.com/v2/version_files/update',
      {
        hashes: Array.from(hashToFile.keys()),
        algorithm: 'sha1',
        loaders: loaderList,
        game_versions: [safeVersion],
      },
      ['api.modrinth.com'],
      12000,
    );
  } catch (err) {
    return {
      ok: false,
      offline: true,
      checked: hashToFile.size,
      updated: [],
      pendingUpdates: [],
      checkedAt,
      error: err && err.message ? err.message : 'Brak połączenia z Modrinth',
    };
  }

  if (!updatesMap || typeof updatesMap !== 'object') {
    return { ok: true, checked: hashToFile.size, updated: [], pendingUpdates: [], checkedAt };
  }

  // Load cache files if caller didn't supply them
  const modCachePath = path.join(instanceDir, '.void-mod-cache.json');
  const fpsJarsPath = path.join(instanceDir, '.void-fps-jars.json');
  let cacheObj = modCache;
  let ownsCache = false;
  if (!cacheObj) {
    ownsCache = true;
    try {
      cacheObj = fs.existsSync(modCachePath) ? JSON.parse(fs.readFileSync(modCachePath, 'utf8')) || {} : {};
    } catch {
      cacheObj = {};
    }
  }
  let fpsList = trackedFpsJars;
  let ownsFps = false;
  if (!fpsList) {
    ownsFps = true;
    try {
      const parsed = fs.existsSync(fpsJarsPath) ? JSON.parse(fs.readFileSync(fpsJarsPath, 'utf8')) : [];
      fpsList = Array.isArray(parsed) ? parsed.filter((x) => typeof x === 'string') : [];
    } catch {
      fpsList = [];
    }
  }

  let cacheDirty = false;
  let fpsDirty = false;
  const updated = [];
  const pendingUpdates = [];

  for (const [oldHashRaw, latestVer] of Object.entries(updatesMap)) {
    const oldHash = oldHashRaw.toLowerCase();
    const oldFilename = hashToFile.get(oldHash);
    if (!oldFilename || !latestVer || !Array.isArray(latestVer.files)) continue;
    // Skip unstable alpha builds automatically
    if (latestVer.version_type === 'alpha') continue;
    const primary = latestVer.files.find((f) => f && f.primary) || latestVer.files[0];
    if (!primary || !primary.url || !primary.filename || !primary.filename.endsWith('.jar')) continue;
    if (!isAllowedHost(primary.url, ['cdn.modrinth.com'])) continue;

    const newHash = primary.hashes && typeof primary.hashes.sha1 === 'string'
      ? primary.hashes.sha1.toLowerCase()
      : null;
    if (newHash && newHash === oldHash) continue;

    const newFilename = path.basename(String(primary.filename));
    if (newFilename === oldFilename && !newHash) continue;

    if (dryRun) {
      pendingUpdates.push({
        projectId: latestVer.project_id || null,
        oldFilename,
        newFilename,
        versionNumber: latestVer.version_number || '',
      });
      continue;
    }

    const oldPath = path.join(modsDir, oldFilename);
    const destPath = path.join(modsDir, newFilename);
    try {
      const tmpDownload = `${destPath}.upd`;
      await downloadModJar(primary.url, tmpDownload);
      if (newHash) {
        const gotHash = (await computeFileSha1(tmpDownload)).toLowerCase();
        if (gotHash !== newHash) {
          fs.unlinkSync(tmpDownload);
          continue;
        }
      }
      fs.renameSync(tmpDownload, destPath);
      if (oldFilename.toLowerCase() !== newFilename.toLowerCase() && fs.existsSync(oldPath)) {
        try {
          fs.unlinkSync(oldPath);
        } catch {
          // ignore if locked
        }
      }

      // Keep cache mappings pointing at the new filename
      for (const [k, v] of Object.entries(cacheObj)) {
        if (typeof v === 'string' && v.toLowerCase() === oldFilename.toLowerCase()) {
          cacheObj[k] = newFilename;
          cacheDirty = true;
        }
      }
      const fpsIdx = fpsList.findIndex((f) => f.toLowerCase() === oldFilename.toLowerCase());
      if (fpsIdx >= 0) {
        fpsList[fpsIdx] = newFilename;
        fpsDirty = true;
      }

      const matchedUserMod = Array.isArray(userMods)
        ? userMods.find(
            (m) =>
              m &&
              ((m.project_id && latestVer.project_id && m.project_id === latestVer.project_id) ||
                (m.filename && path.basename(String(m.filename)).toLowerCase() === oldFilename.toLowerCase())),
          )
        : null;

      updated.push({
        projectId: latestVer.project_id || matchedUserMod?.project_id || null,
        oldFilename,
        newFilename,
        versionNumber: latestVer.version_number || '',
        gameVersion: safeVersion,
        loader: safeLoader,
        downloadUrl: primary.url,
      });
      send('singularity:log', {
        level: 'MODS',
        source: 'AutoUpdate',
        message: `Zaktualizowano ${oldFilename} -> ${newFilename} (${latestVer.version_number || 'najnowsza'}).`,
      });
    } catch {
      // keep existing working jar if update download fails
    }
  }

  if (ownsCache && cacheDirty) {
    try {
      fs.writeFileSync(modCachePath, JSON.stringify(cacheObj, null, 2), 'utf8');
    } catch {
      // ignore
    }
  }
  if (ownsFps && fpsDirty) {
    try {
      fs.writeFileSync(fpsJarsPath, JSON.stringify(fpsList, null, 2), 'utf8');
    } catch {
      // ignore
    }
  }

  try {
    fs.writeFileSync(
      path.join(instanceDir, '.void-mod-updates.json'),
      JSON.stringify({ checkedAt, lastUpdatedCount: updated.length }, null, 2),
      'utf8',
    );
  } catch {
    // ignore
  }

  if (updated.length > 0) {
    send('singularity:mods-updated', {
      profileId: profileId || null,
      version: safeVersion,
      loader: safeLoader,
      updated,
      checkedAt,
    });
  }

  return {
    ok: true,
    checked: hashToFile.size,
    updated,
    pendingUpdates,
    checkedAt,
    cacheDirty,
    fpsDirty,
  };
}

function updateOptionsTxtKeys(instanceDir, updates, onlyIfMissing = false) {
  const optsPath = path.join(instanceDir, 'options.txt');
  const lines = fs.existsSync(optsPath)
    ? fs.readFileSync(optsPath, 'utf8').split(/\r?\n/)
    : [];
  const seen = new Set();
  const updated = lines.map((line) => {
    const idx = line.indexOf(':');
    if (idx > 0) {
      const key = line.slice(0, idx);
      if (Object.prototype.hasOwnProperty.call(updates, key)) {
        seen.add(key);
        return onlyIfMissing ? line : `${key}:${updates[key]}`;
      }
    }
    return line;
  });
  for (const [k, v] of Object.entries(updates)) {
    if (!seen.has(k)) updated.push(`${k}:${v}`);
  }
  const next = updated.filter((l, i, arr) => l !== '' || i < arr.length - 1).join('\n') + '\n';
  fs.writeFileSync(optsPath, next, 'utf8');
}

function applyOpenAlAudioFix(instanceDir) {
  try {
    const cfgDir = path.join(instanceDir, 'config');
    fs.mkdirSync(cfgDir, { recursive: true });
    // Fixes Windows 11 WASAPI/WinMM crackling & robotic OpenAL Soft distortion (OpenAL Soft #849)
    // and enlarges audio period buffers to prevent underruns during chunk/GC spikes.
    const alsoftPath = path.join(cfgDir, 'void-alsoft.ini');
    const desired = [
      '[general]',
      'drivers = dsound,wasapi,wave',
      'hrtf = false',
      'stereo-mode = auto',
      'cf_level = 0',
      'period_size = 1024',
      'periods = 4',
      '',
    ].join('\n');
    if (!fs.existsSync(alsoftPath) || fs.readFileSync(alsoftPath, 'utf8') !== desired) {
      fs.writeFileSync(alsoftPath, desired, 'utf8');
    }

    // One-time cleanup of buggy directionalAudio/narrator/stale soundDevice in options.txt
    const audioMarker = path.join(instanceDir, '.void-audio-fix-v1');
    if (!fs.existsSync(audioMarker)) {
      updateOptionsTxtKeys(instanceDir, {
        directionalAudio: 'false',
        narrator: '0',
        onboardAccessibility: 'false',
        soundDevice: '',
      });
      fs.writeFileSync(audioMarker, '1\n', 'utf8');
    }
    return alsoftPath;
  } catch {
    return null;
  }
}

function applyModernFixFastStartConfig(instanceDir) {
  try {
    const marker = path.join(instanceDir, '.void-modernfix-v2');
    if (fs.existsSync(marker)) return;
    const cfgDir = path.join(instanceDir, 'config');
    fs.mkdirSync(cfgDir, { recursive: true });
    const cfgPath = path.join(cfgDir, 'modernfix-mixins.properties');
    const props = [
      '# Managed by Ametyst FPS Boost & Fast Startup',
      'mixin.perf.dynamic_resources=true',
      'mixin.perf.faster_item_rendering=true',
      'mixin.perf.deduplicate_location=true',
      'mixin.perf.thread_priorities=true',
      'mixin.perf.blast_search_trees=true',
      'mixin.perf.compact_bit_storage=true',
      'mixin.launch.class_search_cache=true',
      '',
    ].join('\n');
    fs.writeFileSync(cfgPath, props, 'utf8');
    fs.writeFileSync(marker, '1\n', 'utf8');
  } catch {
    // ignore config write issues
  }
}

function applySodiumFpsConfig(instanceDir) {
  try {
    const marker = path.join(instanceDir, '.void-sodium-v1');
    if (fs.existsSync(marker)) return;
    const cfgDir = path.join(instanceDir, 'config');
    fs.mkdirSync(cfgDir, { recursive: true });
    const cfgPath = path.join(cfgDir, 'sodium-options.json');
    let cfg = {};
    if (fs.existsSync(cfgPath)) {
      try {
        cfg = JSON.parse(fs.readFileSync(cfgPath, 'utf8')) || {};
      } catch {
        cfg = {};
      }
    }
    cfg.quality = {
      ...(cfg.quality || {}),
      weather_quality: 'FAST',
      leaves_quality: 'FAST',
      enable_vignette: false,
    };
    cfg.performance = {
      ...(cfg.performance || {}),
      chunk_builder_threads: 0,
      always_defer_chunk_updates_v2: true,
      animate_only_visible_textures: true,
      use_entity_culling: true,
      use_fog_occlusion: true,
      use_block_face_culling: true,
      use_no_error_g_l_context: true,
    };
    cfg.advanced = {
      ...(cfg.advanced || {}),
      enable_memory_tracing: false,
      use_advanced_staging_buffers: true,
      cpu_render_ahead_limit: 3,
    };
    fs.writeFileSync(cfgPath, JSON.stringify(cfg, null, 2), 'utf8');
    fs.writeFileSync(marker, '1\n', 'utf8');
  } catch {
    // ignore config write issues
  }
}

function syncVoidClientBoostFlag(
  instanceDir,
  fpsBoostEnabled,
  classicEscGui = false,
  auroraSky = true,
  killAnimation = 'amethyst_burst',
  genieAnimations = true,
  extraVisuals = {},
) {
  try {
    const cfgDir = path.join(instanceDir, 'config');
    fs.mkdirSync(cfgDir, { recursive: true });
    const cfgPath = path.join(cfgDir, 'void-client.json');
    const raw = fs.existsSync(cfgPath) ? JSON.parse(fs.readFileSync(cfgPath, 'utf8')) : {};
    if (raw && typeof raw === 'object') {
      const nextBoost = Boolean(fpsBoostEnabled);
      const nextReplaceEsc = !Boolean(classicEscGui);
      const nextAurora = Boolean(auroraSky);
      const nextGenie = Boolean(genieAnimations);
      const validKill = new Set(['none', 'amethyst_burst', 'lightning', 'particles', 'shockwave', 'dissolve']);
      const nextKill = typeof killAnimation === 'string' && validKill.has(killAnimation) ? killAnimation : 'amethyst_burst';
      const validJumpStyles = new Set(['amethyst_ring', 'aurora', 'neon_violet', 'crystal_white', 'emerald']);
      const nextJumpEnabled = extraVisuals.jumpCirclesEnabled !== false;
      const nextJumpStyle = typeof extraVisuals.jumpCircleStyle === 'string' && validJumpStyles.has(extraVisuals.jumpCircleStyle)
        ? extraVisuals.jumpCircleStyle
        : 'amethyst_ring';
      const nextJumpSize = typeof extraVisuals.jumpCircleSize === 'number' && Number.isFinite(extraVisuals.jumpCircleSize)
        ? Math.max(0.5, Math.min(2.0, extraVisuals.jumpCircleSize))
        : 1.0;
      const nextJumpDuration = typeof extraVisuals.jumpCircleDuration === 'number' && Number.isFinite(extraVisuals.jumpCircleDuration)
        ? Math.max(0.5, Math.min(2.5, extraVisuals.jumpCircleDuration))
        : 1.2;
      const validGlows = new Set(['none', 'birds', 'cards', 'wind', 'dust', 'flames', 'amethyst_shards', 'aurora_ring', 'stars', 'butterflies']);
      const nextGlow = typeof extraVisuals.targetGlowEffect === 'string' && validGlows.has(extraVisuals.targetGlowEffect)
        ? extraVisuals.targetGlowEffect
        : 'birds';
      const validAuroraStyles = new Set(['violet_mint', 'emerald', 'cosmic', 'rose', 'gold']);
      const nextAuroraStyle = typeof extraVisuals.auroraStyle === 'string' && validAuroraStyles.has(extraVisuals.auroraStyle)
        ? extraVisuals.auroraStyle
        : 'violet_mint';
      const nextAuroraIntensity = typeof extraVisuals.auroraIntensity === 'number' && Number.isFinite(extraVisuals.auroraIntensity)
        ? Math.max(0.2, Math.min(1.5, extraVisuals.auroraIntensity))
        : 0.85;
      const nextAuroraHeight = typeof extraVisuals.auroraHeight === 'number' && Number.isFinite(extraVisuals.auroraHeight)
        ? Math.max(35, Math.min(115, extraVisuals.auroraHeight))
        : 62;
      const nextAuroraSpeed = typeof extraVisuals.auroraSpeed === 'number' && Number.isFinite(extraVisuals.auroraSpeed)
        ? Math.max(0.2, Math.min(2.5, extraVisuals.auroraSpeed))
        : 1.0;

      let changed = false;
      if (raw.fpsBoostEnabled !== nextBoost) {
        raw.fpsBoostEnabled = nextBoost;
        changed = true;
      }
      if (raw.replaceEscMenu !== nextReplaceEsc) {
        raw.replaceEscMenu = nextReplaceEsc;
        changed = true;
      }
      if (raw.auroraSky !== nextAurora) {
        raw.auroraSky = nextAurora;
        changed = true;
      }
      if (raw.killAnimation !== nextKill) {
        raw.killAnimation = nextKill;
        changed = true;
      }
      if (raw.genieAnimations !== nextGenie) {
        raw.genieAnimations = nextGenie;
        changed = true;
      }
      if (raw.jumpCirclesEnabled !== nextJumpEnabled) {
        raw.jumpCirclesEnabled = nextJumpEnabled;
        changed = true;
      }
      if (raw.jumpCircleStyle !== nextJumpStyle) {
        raw.jumpCircleStyle = nextJumpStyle;
        changed = true;
      }
      if (raw.jumpCircleSize !== nextJumpSize) {
        raw.jumpCircleSize = nextJumpSize;
        changed = true;
      }
      if (raw.jumpCircleDuration !== nextJumpDuration) {
        raw.jumpCircleDuration = nextJumpDuration;
        changed = true;
      }
      if (raw.targetGlowEffect !== nextGlow) {
        raw.targetGlowEffect = nextGlow;
        changed = true;
      }
      if (raw.auroraStyle !== nextAuroraStyle) {
        raw.auroraStyle = nextAuroraStyle;
        changed = true;
      }
      if (raw.auroraIntensity !== nextAuroraIntensity) {
        raw.auroraIntensity = nextAuroraIntensity;
        changed = true;
      }
      if (raw.auroraHeight !== nextAuroraHeight) {
        raw.auroraHeight = nextAuroraHeight;
        changed = true;
      }
      if (raw.auroraSpeed !== nextAuroraSpeed) {
        raw.auroraSpeed = nextAuroraSpeed;
        changed = true;
      }
      if (changed || !fs.existsSync(cfgPath)) {
        fs.writeFileSync(cfgPath, JSON.stringify(raw, null, 2), 'utf8');
      }
    }
  } catch {
    // ignore json sync issues
  }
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
    // Prefer stable releases first to avoid unstable alpha/beta surprises
    const picked = versions.find((v) => v && v.version_type === 'release') || versions[0];
    const files = picked?.files || [];
    const primary = files.find((f) => f.primary) || files[0];
    if (!primary?.url || !primary?.filename) return null;
    return {
      url: primary.url,
      filename: primary.filename,
      version: picked.version_number,
      dependencies: Array.isArray(picked.dependencies) ? picked.dependencies : [],
    };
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
    title: 'Ametyst',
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

ipcMain.handle('singularity:load-state', async () => {
  try {
    const file = STATE_FILE();
    if (!fs.existsSync(file)) return null;
    const raw = fs.readFileSync(file, 'utf8');
    if (!raw || raw.length > 5 * 1024 * 1024) return null;
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return null;
    return parsed;
  } catch {
    return null;
  }
});

ipcMain.handle('singularity:save-state', async (_event, state) => {
  if (!state || typeof state !== 'object' || Array.isArray(state)) {
    return { ok: false };
  }
  try {
    const serialized = JSON.stringify(state);
    if (serialized.length > 5 * 1024 * 1024) {
      return { ok: false };
    }
    const file = STATE_FILE();
    fs.mkdirSync(path.dirname(file), { recursive: true });
    const tmpFile = `${file}.tmp`;
    fs.writeFileSync(tmpFile, serialized, 'utf8');
    fs.renameSync(tmpFile, file);
    return { ok: true };
  } catch {
    return { ok: false };
  }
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

let modUpdateInFlight = false;
ipcMain.handle('singularity:check-mod-updates', async (_event, payload) => {
  if (modUpdateInFlight) {
    return { ok: true, busy: true, checked: 0, updated: [], pendingUpdates: [], checkedAt: Date.now() };
  }
  modUpdateInFlight = true;
  try {
    const isObj = payload && typeof payload === 'object';
    const root = resolveGameDir(isObj ? payload.gameDir : null);
    const safeVersion =
      isObj && typeof payload.version === 'string' && /^[0-9a-zA-Z._-]{2,24}$/.test(payload.version)
        ? payload.version
        : '1.21.4';
    const safeLoader =
      isObj && ['vanilla', 'fabric', 'quilt', 'forge', 'neoforge'].includes(payload.loader)
        ? payload.loader
        : 'fabric';
    const profileId = isObj && typeof payload.profileId === 'string' ? payload.profileId : null;
    const userMods = isObj && Array.isArray(payload.mods) ? payload.mods : [];
    const instanceDir = resolveInstanceDir(root, safeVersion, safeLoader, profileId);
    const gameRunning = Boolean(activeGameProcess && !activeGameProcess.killed);

    const result = await checkAndUpdateModsInInstance({
      instanceDir,
      safeVersion,
      safeLoader,
      profileId,
      userMods,
      dryRun: gameRunning,
    });
    return { ...result, skippedRunning: gameRunning };
  } finally {
    modUpdateInFlight = false;
  }
});

function syncVoidCosmetics(instanceDir, cosmetics) {
  if (!cosmetics || typeof cosmetics !== 'object') return false;
  try {
    const configDir = path.join(instanceDir, 'config');
    fs.mkdirSync(configDir, { recursive: true });
    const capeId = typeof cosmetics.capeId === 'string' && /^[a-z0-9_]{1,24}$/i.test(cosmetics.capeId)
      ? cosmetics.capeId
      : 'horizon';
    const headAccessory = typeof cosmetics.headAccessory === 'string' && /^[a-z0-9_]{1,24}$/i.test(cosmetics.headAccessory)
      ? cosmetics.headAccessory
      : 'none';
    const wings = typeof cosmetics.wings === 'string' && /^[a-z0-9_]{1,24}$/i.test(cosmetics.wings)
      ? cosmetics.wings
      : 'none';
    const aura = typeof cosmetics.aura === 'string' && /^[a-z0-9_]{1,24}$/i.test(cosmetics.aura)
      ? cosmetics.aura
      : 'none';

    let hasCustomCape = false;
    if (
      typeof cosmetics.customCapeDataUrl === 'string' &&
      cosmetics.customCapeDataUrl.startsWith('data:image/png;base64,')
    ) {
      const b64 = cosmetics.customCapeDataUrl.slice('data:image/png;base64,'.length);
      const buf = Buffer.from(b64, 'base64');
      if (buf.length > 0 && buf.length <= 1024 * 1024) {
        fs.writeFileSync(path.join(configDir, 'void-cape.png'), buf);
        hasCustomCape = true;
      }
    }

    const payload = {
      capeId,
      headAccessory,
      wings,
      aura,
      hasCustomCape,
      updatedAt: Date.now(),
    };
    const tmpPath = path.join(configDir, 'void-cosmetics.json.tmp');
    const finalPath = path.join(configDir, 'void-cosmetics.json');
    fs.writeFileSync(tmpPath, JSON.stringify(payload, null, 2), 'utf8');
    fs.renameSync(tmpPath, finalPath);
    return true;
  } catch {
    return false;
  }
}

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
      enableFpsBoost,
      classicEscGui,
      cosmetics,
      voidModBundleBase64,
    } = payload || {};

    const fpsBoostActive = enableFpsBoost !== false;
    const useClassicEsc = classicEscGui === true;
    const safeVersion =
      typeof version === 'string' && /^[0-9a-zA-Z._-]{2,24}$/.test(version) ? version : '1.21.4';
    const safeVersionType = versionType === 'snapshot' ? 'snapshot' : 'release';
    const safeLoader = ['vanilla', 'fabric', 'quilt', 'forge', 'neoforge'].includes(loader)
      ? loader
      : 'vanilla';
    const requestedRam = Number.isFinite(ramGb) ? Math.max(2, Math.min(32, Math.round(ramGb))) : 4;
    const totalSystemRamGb = Math.max(4, Math.floor(os.totalmem() / (1024 * 1024 * 1024)));
    // Keep at least 2 GB free for Windows + OpenAL audio + GPU drivers so audio never crackles or swaps
    const maxSafeRam = Math.max(2, totalSystemRamGb - 2);
    const safeRam = Math.min(requestedRam, maxSafeRam);
    const root = resolveGameDir(rawDir);
    // Isolate mods/saves strictly per profile so two profiles never share installed mods
    const instanceDir = resolveInstanceDir(root, safeVersion, safeLoader, profileId);
    const modsDir = path.join(instanceDir, 'mods');
    fs.mkdirSync(modsDir, { recursive: true });

    // Apply OpenAL audio fix immediately so every launch gets clean, crackle-free audio
    const alsoftPath = applyOpenAlAudioFix(instanceDir);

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

    if (safeRam < requestedRam) {
      send('singularity:log', {
        level: 'INFO',
        source: 'Audio/RAM',
        message: `Dostosowano RAM z ${requestedRam} GB do ${safeRam} GB (system ma ${totalSystemRamGb} GB) — chroni to Windows i dźwięk przed przycinaniem.`,
      });
    }

    // Step 2 & 3 in PARALLEL: Verify Java + resolve loader profile simultaneously for faster startup
    send('singularity:progress', {
      stage: `Sprawdzanie Java i plików ${safeLoader} dla ${safeVersion}...`,
      percent: 18,
      running: false,
    });
    const loaderPromise =
      safeLoader === 'fabric'
        ? ensureFabricProfile(safeVersion, root)
        : safeLoader === 'quilt'
          ? ensureQuiltProfile(safeVersion, root)
          : Promise.resolve(null);

    const minJava = requiredJavaForVersion(safeVersion);
    const [javaInfo, customVersionId] = await Promise.all([
      ensureJavaForVersion(minJava, root, send),
      loaderPromise,
    ]);
    send('singularity:log', {
      level: 'INFO',
      source: 'Java',
      message: javaInfo.managed
        ? `Używam automatycznie pobranej Java ${javaInfo.major} (wymagane >= ${minJava} dla ${safeVersion}).`
        : `Wykryto Java ${javaInfo.major} (wymagane >= ${minJava} dla ${safeVersion}).`,
    });
    if (safeLoader === 'forge' || safeLoader === 'neoforge') {
      send('singularity:log', {
        level: 'WARN',
        source: 'Loader',
        message: `Automatyczny instalator wbudowany jest dla Vanilla, Fabric i Quilt. Dla „${safeLoader}” (${safeVersion}) sprawdź instalację w ${root}/versions.`,
      });
    }

    // Local mod cache avoids slow Modrinth HTTP roundtrips on repeat launches (instant start!)
    const modCachePath = path.join(instanceDir, '.void-mod-cache.json');
    const fpsJarsPath = path.join(instanceDir, '.void-fps-jars.json');
    let modCache = {};
    try {
      if (fs.existsSync(modCachePath)) {
        modCache = JSON.parse(fs.readFileSync(modCachePath, 'utf8')) || {};
      }
    } catch {
      modCache = {};
    }
    let trackedFpsJars = [];
    try {
      if (fs.existsSync(fpsJarsPath)) {
        const parsed = JSON.parse(fs.readFileSync(fpsJarsPath, 'utf8'));
        if (Array.isArray(parsed)) trackedFpsJars = parsed.filter((x) => typeof x === 'string');
      }
    } catch {
      trackedFpsJars = [];
    }
    let modCacheDirty = false;
    let fpsJarsDirty = false;

    const ALWAYS_PROFILE_MODS = [
      { slug: 'modmenu', label: 'Mod Menu', match: /modmenu/i },
      { slug: 'in-game-account-switcher', label: 'In-Game Account Switcher', match: /in[-_]?game[-_]?account[-_]?switcher|^ias[-_.]/i },
    ];

    const AUTO_FPS_MODS = [
      { slug: 'sodium', label: 'Sodium', match: /sodium(?![-_]extra)/i },
      { slug: 'sodium-extra', label: 'Sodium Extra', match: /sodium[-_]?extra/i },
      { slug: 'reeses-sodium-options', label: "Reese's Sodium Options", match: /reeses[-_]?sodium/i },
      { slug: 'lithium', label: 'Lithium', match: /lithium/i },
      { slug: 'ferrite-core', label: 'FerriteCore', match: /ferrite/i },
      { slug: 'modernfix', label: 'ModernFix', match: /modernfix/i },
      { slug: 'entityculling', label: 'Entity Culling', match: /entityculling|entity-culling/i },
      { slug: 'cloth-config', label: 'Cloth Config', match: /cloth[-_]?config/i },
      { slug: 'moreculling', label: 'MoreCulling', match: /moreculling/i },
      { slug: 'badoptimizations', label: 'BadOptimizations', match: /badoptimizations/i },
      { slug: 'immediatelyfast', label: 'ImmediatelyFast', match: /immediatelyfast/i },
      { slug: 'krypton', label: 'Krypton', match: /krypton/i },
      { slug: 'dynamic-fps', label: 'Dynamic FPS', match: /dynamic-?fps/i },
    ];

    // Step 4b: Sync built-in Void Client jar (instant file check, NOT a resource pack)
    let needsFabricApi = false;
    if (safeLoader === 'fabric') {
      const fabricApiKey = `fabric-api:${safeVersion}:fabric`;
      const existingList = fs.existsSync(modsDir) ? fs.readdirSync(modsDir) : [];
      needsFabricApi = !(
        existingList.some((f) => /fabric-api/i.test(f) && f.endsWith('.jar')) ||
        (modCache[fabricApiKey] && fs.existsSync(path.join(modsDir, modCache[fabricApiKey])))
      );
    }
    if (enableVoidGui) {
      try {
        const status = syncVoidFabricMod(root, instanceDir, safeLoader, safeVersion, voidModBundleBase64);
        if (status === 'installed_jar') {
          send('singularity:log', {
            level: 'MODS',
            source: 'AMETYST',
            message: 'Załadowano wbudowany Ametyst Client (minimalne menu + ESC + Moduły HUD + tekstury 3D).',
          });
        } else if (status === 'skipped_version_mismatch') {
          send('singularity:log', {
            level: 'WARN',
            source: 'AMETYST',
            message: `Mod Ametyst (Fabric 1.21.4 oraz 1.21.6–1.21.8) został automatycznie pominięty dla Minecraft ${safeVersion}, aby uniknąć crasha.`,
          });
        } else if (status === 'synced_source') {
          send('singularity:log', {
            level: 'INFO',
            source: 'AMETYST',
            message: `Zapisano źródła Ametyst w ${path.join(root, 'singularity-void-mod')}.`,
          });
        }
      } catch (err) {
        send('singularity:log', {
          level: 'WARN',
          source: 'AMETYST',
          message: `Nie udało się zsynchronizować Ametyst: ${err && err.message ? err.message : 'błąd zapisu'}.`,
        });
      }
    } else {
      const removed = removeStaleVoidJars(instanceDir);
      if (removed > 0) {
        send('singularity:log', {
          level: 'INFO',
          source: 'AMETYST',
          message: `Usunięto wyłączony mod Ametyst z tego profilu (${removed}).`,
        });
      }
    }

    // Step 4 & 4c: Gather ALL missing Modrinth downloads (user mods + fabric-api + FPS Boost) into ONE parallel batch!
    const parallelTasks = [];
    const existingJars = fs.existsSync(modsDir)
      ? fs.readdirSync(modsDir).filter((f) => f.endsWith('.jar'))
      : [];

    // Collect required Modrinth dependency project IDs automatically so zero "missing dependency" popups ever occur
    const discoveredDepIds = new Set();
    const recordRequiredDeps = (matched) => {
      if (!matched || !Array.isArray(matched.dependencies)) return;
      for (const dep of matched.dependencies) {
        if (dep && dep.dependency_type === 'required' && typeof dep.project_id === 'string') {
          discoveredDepIds.add(dep.project_id);
        }
      }
    };

    if (safeLoader !== 'vanilla' && Array.isArray(mods) && mods.length > 0) {
      for (const mod of mods) {
        if (!mod || !mod.project_id) continue;
        const key = `${mod.project_id}:${safeVersion}:${safeLoader}`;
        const cachedFile = modCache[key];
        if (cachedFile && fs.existsSync(path.join(modsDir, cachedFile))) continue;
        if (mod.filename && fs.existsSync(path.join(modsDir, path.basename(String(mod.filename))))) {
          modCache[key] = path.basename(String(mod.filename));
          modCacheDirty = true;
          continue;
        }
        parallelTasks.push(
          (async () => {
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
            modCache[key] = targetFile;
            modCacheDirty = true;
            recordRequiredDeps(matched);
          })(),
        );
      }
    }

    if (needsFabricApi) {
      parallelTasks.push(
        (async () => {
          const fabricApi = await resolveModrinthFileForVersion('fabric-api', safeVersion, 'fabric');
          if (fabricApi && fabricApi.url && fabricApi.filename && fabricApi.filename.endsWith('.jar')) {
            const targetFile = path.basename(fabricApi.filename);
            const dest = path.join(modsDir, targetFile);
            if (!fs.existsSync(dest)) {
              await downloadModJar(fabricApi.url, dest);
            }
            modCache[`fabric-api:${safeVersion}:fabric`] = targetFile;
            modCacheDirty = true;
            send('singularity:log', {
              level: 'MODS',
              source: 'AMETYST',
              message: `Automatycznie pobrano wymaganą bibliotekę ${targetFile}.`,
            });
          }
        })(),
      );
    }

    // Always install Mod Menu on EVERY Fabric & Quilt profile (even if FPS Boost or Void GUI is turned off)
    if (safeLoader === 'fabric' || safeLoader === 'quilt') {
      for (const entry of ALWAYS_PROFILE_MODS) {
        const cacheKey = `${entry.slug}:${safeVersion}:${safeLoader}`;
        const alreadyPresent = existingJars.find((f) => entry.match.test(f));
        if (alreadyPresent || (modCache[cacheKey] && fs.existsSync(path.join(modsDir, modCache[cacheKey])))) {
          continue;
        }
        parallelTasks.push(
          (async () => {
            const matched = await resolveModrinthFileForVersion(entry.slug, safeVersion, safeLoader);
            if (matched && matched.url && matched.filename && matched.filename.endsWith('.jar')) {
              const targetName = path.basename(matched.filename);
              const dest = path.join(modsDir, targetName);
              if (!fs.existsSync(dest)) {
                await downloadModJar(matched.url, dest);
              }
              modCache[cacheKey] = targetName;
              modCacheDirty = true;
              recordRequiredDeps(matched);
              send('singularity:log', {
                level: 'MODS',
                source: 'Mod Menu',
                message: `Automatycznie zainstalowano ${targetName} dla profilu ${safeVersion} (${safeLoader}).`,
              });
            }
          })(),
        );
      }
    }

    let installedFpsCount = 0;
    if (fpsBoostActive && safeLoader === 'fabric') {
      const missingFps = [];
      for (const entry of AUTO_FPS_MODS) {
        const cacheKey = `${entry.slug}:${safeVersion}:fabric`;
        const alreadyPresent = existingJars.find((f) => entry.match.test(f));
        if (
          alreadyPresent ||
          (modCache[cacheKey] && fs.existsSync(path.join(modsDir, modCache[cacheKey]))) ||
          modCache[cacheKey] === '__missing__'
        ) {
          if (modCache[cacheKey] !== '__missing__') installedFpsCount++;
        } else {
          missingFps.push(entry);
        }
      }
      for (const entry of missingFps) {
        parallelTasks.push(
          (async () => {
            const matched = await resolveModrinthFileForVersion(entry.slug, safeVersion, 'fabric');
            if (matched && matched.url && matched.filename && matched.filename.endsWith('.jar')) {
              const targetName = path.basename(matched.filename);
              const dest = path.join(modsDir, targetName);
              if (!fs.existsSync(dest)) {
                await downloadModJar(matched.url, dest);
                if (!trackedFpsJars.includes(targetName)) {
                  trackedFpsJars.push(targetName);
                  fpsJarsDirty = true;
                }
              }
              modCache[`${entry.slug}:${safeVersion}:fabric`] = targetName;
              modCacheDirty = true;
              installedFpsCount++;
              recordRequiredDeps(matched);
              return;
            }
            modCache[`${entry.slug}:${safeVersion}:fabric`] = '__missing__';
            modCacheDirty = true;
          })(),
        );
      }
    } else if (!fpsBoostActive && trackedFpsJars.length > 0) {
      // User toggled FPS Boost OFF — remove only launcher-installed auto-FPS jars, never user mods or Mod Menu
      let removedFps = 0;
      const userModFilenames = new Set(
        Array.isArray(mods)
          ? mods.map((m) => (m?.filename ? path.basename(String(m.filename)).toLowerCase() : '')).filter(Boolean)
          : [],
      );
      for (const file of trackedFpsJars) {
        if (userModFilenames.has(file.toLowerCase()) || /modmenu|fabric-api/i.test(file)) continue;
        const p = path.join(modsDir, path.basename(file));
        if (fs.existsSync(p)) {
          try {
            fs.unlinkSync(p);
            removedFps++;
          } catch {
            // ignore
          }
        }
      }
      trackedFpsJars = [];
      fpsJarsDirty = true;
      for (const entry of AUTO_FPS_MODS) {
        const k = `${entry.slug}:${safeVersion}:fabric`;
        if (modCache[k]) {
          delete modCache[k];
          modCacheDirty = true;
        }
      }
      if (removedFps > 0) {
        send('singularity:log', {
          level: 'INFO',
          source: 'FPS Boost',
          message: `Wyłączono FPS Boost — usunięto ${removedFps} automatycznych modów optymalizacyjnych.`,
        });
      }
    }

    if (parallelTasks.length > 0) {
      send('singularity:progress', {
        stage: `Równoległe pobieranie modów i optymalizacji (${parallelTasks.length})...`,
        percent: 36,
        running: false,
      });
      await Promise.allSettled(parallelTasks);
    }

    // Auto-install any required Modrinth dependencies discovered during the batch above
    if (discoveredDepIds.size > 0 && (safeLoader === 'fabric' || safeLoader === 'quilt')) {
      const knownSlugs = new Set([
        'P7dR8mSH', // fabric-api project_id
        'mOgUt4GM', // modmenu project_id
        ...Object.keys(modCache).map((k) => k.split(':')[0]),
      ]);
      const depTasks = [];
      for (const depId of discoveredDepIds) {
        if (knownSlugs.has(depId)) continue;
        const depKey = `${depId}:${safeVersion}:${safeLoader}`;
        if (modCache[depKey] && fs.existsSync(path.join(modsDir, modCache[depKey]))) continue;
        depTasks.push(
          (async () => {
            const matched = await resolveModrinthFileForVersion(depId, safeVersion, safeLoader);
            if (matched && matched.url && matched.filename && matched.filename.endsWith('.jar')) {
              const targetName = path.basename(matched.filename);
              const dest = path.join(modsDir, targetName);
              if (!fs.existsSync(dest)) {
                await downloadModJar(matched.url, dest);
                send('singularity:log', {
                  level: 'MODS',
                  source: 'Dependencies',
                  message: `Automatycznie pobrano wymaganą bibliotekę ${targetName}.`,
                });
              }
              modCache[depKey] = targetName;
              modCacheDirty = true;
            }
          })(),
        );
      }
      if (depTasks.length > 0) {
        await Promise.allSettled(depTasks);
      }
    }

    // Step 4d: Live Modrinth SHA-1 auto-updater for ALL installed mods (offline-safe, non-blocking fallback)
    if (payload?.autoUpdateMods !== false && (safeLoader === 'fabric' || safeLoader === 'quilt' || safeLoader === 'forge' || safeLoader === 'neoforge')) {
      try {
        send('singularity:progress', {
          stage: 'Sprawdzanie aktualizacji modów na bieżąco...',
          percent: 42,
          running: false,
        });
        const updRes = await checkAndUpdateModsInInstance({
          instanceDir,
          safeVersion,
          safeLoader,
          profileId,
          modCache,
          trackedFpsJars,
          userMods: Array.isArray(mods) ? mods : [],
          dryRun: false,
        });
        if (updRes.cacheDirty) modCacheDirty = true;
        if (updRes.fpsDirty) fpsJarsDirty = true;
        if (updRes.ok && updRes.updated.length === 0 && updRes.checked > 0) {
          send('singularity:log', {
            level: 'INFO',
            source: 'AutoUpdate',
            message: `Wszystkie mody (${updRes.checked}) są aktualne.`,
          });
        }
      } catch {
        // continue launch offline
      }
    }

    if (modCacheDirty) {
      try {
        fs.writeFileSync(modCachePath, JSON.stringify(modCache, null, 2), 'utf8');
      } catch {
        // ignore cache write issues
      }
    }
    if (fpsJarsDirty) {
      try {
        fs.writeFileSync(fpsJarsPath, JSON.stringify(trackedFpsJars, null, 2), 'utf8');
      } catch {
        // ignore tracker write issues
      }
    }

    if (fpsBoostActive) {
      if (safeLoader === 'fabric') {
        applyModernFixFastStartConfig(instanceDir);
        applySodiumFpsConfig(instanceDir);
        send('singularity:log', {
          level: 'MODS',
          source: 'FPS Boost',
          message: `Maksymalny silnik FPS aktywny (${installedFpsCount}/${AUTO_FPS_MODS.length}: Sodium, Extra, Reese's, Lithium, FerriteCore, ModernFix, C2ME, EntityCulling, MoreCulling, BadOptimizations, ImmediatelyFast, Krypton, Dynamic FPS, Cloth Config).`,
        });
      }
      try {
        const fpsMarker = path.join(instanceDir, '.void-fps-applied-v3');
        if (!fs.existsSync(fpsMarker)) {
          updateOptionsTxtKeys(instanceDir, {
            enableVsync: 'false',
            maxFps: '260',
            entityShadows: 'false',
            simulationDistance: '6',
            biomeBlendRadius: '1',
            particles: '1',
            entityDistanceScaling: '0.75',
            mipmapLevels: '2',
            renderClouds: 'fast',
            menuBackgroundBlurriness: '3',
            onboardAccessibility: 'false',
            narrator: '0',
          });
          fs.writeFileSync(fpsMarker, '1\n', 'utf8');
          send('singularity:log', {
            level: 'INFO',
            source: 'FPS Boost',
            message: 'Zastosowano ulepszony profil płynności i szybkiego startu w options.txt.',
          });
        }
      } catch {
        // ignore options write issues
      }
    } else {
      send('singularity:log', {
        level: 'INFO',
        source: 'FPS Boost',
        message: 'FPS Boost jest wyłączony w ustawieniach (czyste uruchamianie).',
      });
    }

    // Keep in-game VOID CLIENT badge, aurora sky, kill animation, genie animations & cosmetics synced with the launcher
    syncVoidClientBoostFlag(
      instanceDir,
      fpsBoostActive,
      useClassicEsc,
      payload?.auroraSky !== false,
      payload?.killAnimation || 'amethyst_burst',
      payload?.genieAnimations !== false,
      {
        jumpCirclesEnabled: payload?.jumpCirclesEnabled !== false,
        jumpCircleStyle: payload?.jumpCircleStyle || 'amethyst_ring',
        jumpCircleSize: typeof payload?.jumpCircleSize === 'number' ? payload.jumpCircleSize : 1.0,
        jumpCircleDuration: typeof payload?.jumpCircleDuration === 'number' ? payload.jumpCircleDuration : 1.2,
        targetGlowEffect: payload?.targetGlowEffect || 'birds',
        auroraStyle: payload?.auroraStyle || 'violet_mint',
        auroraIntensity: typeof payload?.auroraIntensity === 'number' ? payload.auroraIntensity : 0.85,
        auroraHeight: typeof payload?.auroraHeight === 'number' ? payload.auroraHeight : 62,
        auroraSpeed: typeof payload?.auroraSpeed === 'number' ? payload.auroraSpeed : 1.0,
      },
    );
    if (syncVoidCosmetics(instanceDir, cosmetics)) {
      send('singularity:log', {
        level: 'INFO',
        source: 'Kosmetyki',
        message: 'Zsynchronizowano pelerynkę, czapkę, skrzydła i aurę z grą (config/void-cosmetics.json).',
      });
    }

    // Step 5: Auto-download official Mojang version client.jar, libraries, assets, natives & launch Java
    const opts = {
      authorization: cachedMclcAuth,
      root,
      maxSockets: 16,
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
      ...(javaInfo.javaPath ? { javaPath: javaInfo.javaPath } : {}),
    };

    const userTokens =
      typeof jvmArgs === 'string' && jvmArgs.trim()
        ? jvmArgs.trim().split(/\s+/).filter((t) => t.startsWith('-'))
        : [];
    const hasCustomGc = userTokens.some((t) => t.includes('UseZGC') || t.includes('UseShenandoahGC'));
    // Stable, fast-start, audio-safe G1GC flags (no AlwaysPreTouch, no aggressive TenuringThreshold=1 that stalls OpenAL)
    const voidBaseFlags = [
      '-Djava.net.preferIPv4Stack=true',
      '-Dfile.encoding=UTF-8',
      '-Dfml.readTimeout=60',
    ];
    const voidBoostFlags = fpsBoostActive && !hasCustomGc
      ? [
          '-XX:+UnlockExperimentalVMOptions',
          '-XX:+UseG1GC',
          '-XX:+ParallelRefProcEnabled',
          '-XX:MaxGCPauseMillis=50',
          '-XX:+DisableExplicitGC',
          '-XX:+UseStringDeduplication',
          '-XX:G1NewSizePercent=25',
          '-XX:G1MaxNewSizePercent=40',
          '-XX:G1HeapRegionSize=8M',
          '-XX:G1ReservePercent=15',
          '-XX:G1HeapWastePercent=5',
          '-XX:G1MixedGCCountTarget=4',
          '-XX:InitiatingHeapOccupancyPercent=15',
          '-XX:SurvivorRatio=32',
          '-XX:+PerfDisableSharedMem',
          ...(safeLoader === 'fabric'
            ? [
                '-Dmodernfix.mixin.perf.dynamic_resources=true',
                '-Dsodium.checks.issue2561=false',
              ]
            : []),
        ]
      : [];
    // Deduplicate flags cleanly so user defaults don't duplicate our tuned flags
    const seenFlags = new Set();
    const combinedArgs = [];
    for (const flag of [...voidBaseFlags, ...voidBoostFlags, ...userTokens]) {
      if (!seenFlags.has(flag)) {
        seenFlags.add(flag);
        combinedArgs.push(flag);
      }
    }
    if (combinedArgs.length > 0) {
      opts.customArgs = combinedArgs;
    }

    if (resolution === 'fullscreen') {
      opts.window = { fullscreen: true };
    } else if (typeof resolution === 'string' && /^\d+x\d+$/.test(resolution)) {
      const [rawW, rawH] = resolution.split('x').map(Number);
      try {
        const area = screen.getPrimaryDisplay().workAreaSize;
        if (rawW >= area.width || rawH >= area.height) {
          // Avoid awkward clipped border window larger than desktop work area
          opts.window = {
            width: Math.max(854, Math.min(rawW, area.width - 16)),
            height: Math.max(480, Math.min(rawH, area.height - 40)),
          };
        } else {
          opts.window = { width: rawW, height: rawH };
        }
      } catch {
        opts.window = { width: rawW, height: rawH };
      }
    }

    const launcher = new Client();
    let markedReady = false;
    let lastBootPercent = 48;
    let readyFallbackTimer = null;

    const markGameReady = (reasonText) => {
      if (markedReady) return;
      markedReady = true;
      if (readyFallbackTimer) {
        clearTimeout(readyFallbackTimer);
        readyFallbackTimer = null;
      }
      send('singularity:progress', {
        stage: reasonText || `Minecraft ${safeVersion} (${safeLoader}) uruchomiony`,
        percent: 100,
        running: true,
      });
      if (mainWindow && !mainWindow.isDestroyed() && !mainWindow.isMinimized()) {
        mainWindow.minimize();
      }
    };

    launcher.on('debug', (e) => {
      const text = String(e).trim();
      if (text) send('singularity:log', { level: 'INFO', source: 'JVM', message: text });
    });

    launcher.on('data', (e) => {
      const line = String(e).trim();
      if (!line) return;
      send('singularity:log', { level: 'GAME', source: 'Minecraft', message: line });
      if (!markedReady) {
        if (line.includes('Setting user:') && lastBootPercent < 58) {
          lastBootPercent = 58;
          send('singularity:progress', {
            stage: `Uruchamianie silnika Minecraft ${safeVersion}...`,
            percent: 58,
            running: false,
          });
        } else if (line.includes('Backend library: LWJGL') && lastBootPercent < 72) {
          lastBootPercent = 72;
          send('singularity:progress', {
            stage: 'Tworzenie okna gry (LWJGL)...',
            percent: 72,
            running: false,
          });
        } else if ((line.includes('Created:') || line.includes('Reloading ResourceManager')) && lastBootPercent < 88) {
          lastBootPercent = 88;
          send('singularity:progress', {
            stage: 'Ładowanie zasobów i tekstur...',
            percent: 88,
            running: false,
          });
        } else if (line.includes('Sound engine started') || line.includes('OpenAL initialized')) {
          markGameReady(`Minecraft ${safeVersion} (${safeLoader}) gotowy do gry`);
        }
      }
    });

    launcher.on('progress', (e) => {
      if (markedReady) return;
      const pct = e.total > 0 ? Math.min(54, Math.round(36 + (e.task / e.total) * 18)) : 45;
      if (pct >= lastBootPercent) lastBootPercent = pct;
      send('singularity:progress', {
        stage: `Pobieranie plików Minecraft ${safeVersion} (${e.type || 'assets'}): ${e.task}/${e.total}`,
        percent: lastBootPercent,
        running: false,
      });
    });

    launcher.on('close', (code) => {
      activeGameProcess = null;
      if (readyFallbackTimer) {
        clearTimeout(readyFallbackTimer);
        readyFallbackTimer = null;
      }
      send('singularity:log', {
        level: code === 0 ? 'INFO' : 'WARN',
        source: 'Minecraft',
        message: `Proces gry zakończony (kod ${code}).`,
      });
      send('singularity:progress', { stage: '', percent: 0, running: false, closed: true });
      if (mainWindow && !mainWindow.isDestroyed()) {
        if (mainWindow.isMinimized()) mainWindow.restore();
        mainWindow.focus();
      }
    });

    send('singularity:progress', {
      stage: `Startowanie procesu Java (${safeVersion} ${safeLoader})...`,
      percent: 48,
      running: false,
    });
    if (alsoftPath) {
      send('singularity:log', {
        level: 'INFO',
        source: 'Audio',
        message: 'Aktywowano poprawkę dźwięku OpenAL (DirectSound + bufor 1024×4, bez HRTF).',
      });
    }
    const prevAlsoftConf = process.env.ALSOFT_CONF;
    if (alsoftPath) {
      process.env.ALSOFT_CONF = alsoftPath;
    }
    let proc;
    try {
      proc = await launcher.launch(opts);
    } finally {
      if (prevAlsoftConf === undefined) {
        delete process.env.ALSOFT_CONF;
      } else {
        process.env.ALSOFT_CONF = prevAlsoftConf;
      }
    }
    activeGameProcess = proc || null;
    if (!markedReady) {
      send('singularity:progress', {
        stage: `Oczekiwanie na okno Minecraft ${safeVersion}...`,
        percent: Math.max(lastBootPercent, 62),
        running: true,
      });
      readyFallbackTimer = setTimeout(() => {
        markGameReady(`Minecraft ${safeVersion} (${safeLoader}) uruchomiony`);
      }, 18000);
    }
    return { ok: true, root: instanceDir };
  } finally {
    isLaunchingNow = false;
  }
});

app.whenReady().then(() => {
  createWindow().catch((err) => {
    console.error('Failed to start Ametyst:', err);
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
