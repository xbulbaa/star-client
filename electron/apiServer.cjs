const http = require('http');
const https = require('https');
const fs = require('fs');
const path = require('path');

const USER_AGENT = 'SingularityLauncher/1.0 (desktop)';
const USERNAME_REGEX = /^[a-zA-Z0-9_]{1,16}$/;
const MODRINTH_ID_REGEX = /^[a-zA-Z0-9_-]{2,64}$/;

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.webp': 'image/webp',
};

function createBoundedCache(maxEntries = 100) {
  const map = new Map();
  return {
    get(key) {
      const entry = map.get(key);
      if (!entry) return null;
      if (Date.now() > entry.expiresAt) {
        map.delete(key);
        return null;
      }
      return entry.value;
    },
    set(key, value, ttlMs) {
      if (map.size >= maxEntries) {
        const oldestKey = map.keys().next().value;
        if (oldestKey !== undefined) map.delete(oldestKey);
      }
      map.set(key, { value, expiresAt: Date.now() + ttlMs });
    },
  };
}

const versionsCache = createBoundedCache(6);
const profileCache = createBoundedCache(80);
const textureCache = createBoundedCache(60);
const modrinthCache = createBoundedCache(100);

function fetchBufferHttps(url, allowedHosts, maxBytes = 4 * 1024 * 1024, redirects = 0) {
  return new Promise((resolve, reject) => {
    if (redirects > 3) {
      reject(new Error('Zbyt wiele przekierowań HTTPS'));
      return;
    }
    let parsed;
    try {
      parsed = new URL(url);
    } catch {
      reject(new Error('Nieprawidłowy adres URL'));
      return;
    }
    if (parsed.protocol !== 'https:' || !allowedHosts.includes(parsed.hostname)) {
      reject(new Error('Niedozwolony host HTTPS'));
      return;
    }
    const req = https.get(
      parsed.href,
      {
        timeout: 12000,
        headers: { 'User-Agent': USER_AGENT },
      },
      (res) => {
        if (res.statusCode && res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
          res.resume();
          fetchBufferHttps(res.headers.location, allowedHosts, maxBytes, redirects + 1).then(resolve, reject);
          return;
        }
        const chunks = [];
        let total = 0;
        res.on('data', (chunk) => {
          total += chunk.length;
          if (total > maxBytes) {
            req.destroy(new Error('Odpowiedź zbyt duża'));
            return;
          }
          chunks.push(chunk);
        });
        res.on('end', () => {
          resolve({
            statusCode: res.statusCode || 500,
            contentType: res.headers['content-type'] || 'application/octet-stream',
            body: Buffer.concat(chunks),
          });
        });
      },
    );
    req.on('timeout', () => req.destroy(new Error('Przekroczono czas połączenia')));
    req.on('error', reject);
  });
}

function sendJson(res, status, data) {
  const payload = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
  });
  res.end(payload);
}

async function handleApi(reqUrl, res) {
  const pathname = reqUrl.pathname;

  // 1. Mojang Java Edition Version Manifest
  if (pathname === '/api/minecraft/versions') {
    const includeSnapshots =
      reqUrl.searchParams.get('snapshots') === '1' || reqUrl.searchParams.get('snapshots') === 'true';
    const cacheKey = includeSnapshots ? 'all_with_snapshots' : 'releases';
    const cached = versionsCache.get(cacheKey);
    if (cached) {
      sendJson(res, 200, cached);
      return true;
    }
    try {
      const mRes = await fetchBufferHttps(
        'https://launchermeta.mojang.com/mc/game/version_manifest_v2.json',
        ['launchermeta.mojang.com'],
      );
      if (mRes.statusCode !== 200) {
        sendJson(res, 502, { error: 'Nie udało się pobrać listy wersji z Mojang.' });
        return true;
      }
      const data = JSON.parse(mRes.body.toString('utf8'));
      const all = Array.isArray(data.versions) ? data.versions : [];
      const releases = all.filter((v) => v.type === 'release');
      const classicKeep = new Set(['1.12.2', '1.8.9', '1.7.10']);
      const selectedReleases = releases.filter((v, idx) => idx < 60 || classicKeep.has(v.id));
      const snapshots = includeSnapshots ? all.filter((v) => v.type === 'snapshot').slice(0, 25) : [];

      const merged = [...selectedReleases, ...snapshots]
        .sort((a, b) => new Date(b.releaseTime).getTime() - new Date(a.releaseTime).getTime())
        .map((v) => ({
          id: v.id,
          type: v.type === 'snapshot' ? 'snapshot' : 'release',
          releaseTime: v.releaseTime,
        }));

      const payload = {
        latest: data.latest?.release || releases[0]?.id || '1.21.4',
        latestSnapshot: data.latest?.snapshot || null,
        versions: merged,
        releases: selectedReleases.map((v) => ({ id: v.id, releaseTime: v.releaseTime })),
      };
      versionsCache.set(cacheKey, payload, 60 * 60 * 1000);
      sendJson(res, 200, payload);
    } catch {
      sendJson(res, 504, { error: 'Przekroczono czas pobierania listy wersji Mojang.' });
    }
    return true;
  }

  // 2. Mojang Profile & Skin Lookup
  if (pathname.startsWith('/api/minecraft/profile/')) {
    const username = decodeURIComponent(pathname.slice('/api/minecraft/profile/'.length)).trim();
    if (!USERNAME_REGEX.test(username)) {
      sendJson(res, 400, { error: 'Nieprawidłowa nazwa użytkownika Minecraft.' });
      return true;
    }
    const cacheKey = username.toLowerCase();
    const cached = profileCache.get(cacheKey);
    if (cached) {
      sendJson(res, 200, cached);
      return true;
    }
    try {
      const uuidRes = await fetchBufferHttps(
        `https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(username)}`,
        ['api.mojang.com'],
      );
      if (uuidRes.statusCode === 404 || uuidRes.statusCode === 204) {
        sendJson(res, 404, { error: `Nie znaleziono konta Minecraft o nazwie „${username}”.` });
        return true;
      }
      if (uuidRes.statusCode !== 200) {
        sendJson(res, 502, { error: 'API Mojang nie odpowiedziało poprawnie.' });
        return true;
      }
      const uuidData = JSON.parse(uuidRes.body.toString('utf8'));
      const sessionRes = await fetchBufferHttps(
        `https://sessionserver.mojang.com/session/minecraft/profile/${encodeURIComponent(uuidData.id)}`,
        ['sessionserver.mojang.com'],
      );
      if (sessionRes.statusCode !== 200) {
        sendJson(res, 502, { error: 'Nie udało się pobrać tekstury skina z serwerów Mojang.' });
        return true;
      }
      const sessionData = JSON.parse(sessionRes.body.toString('utf8'));
      const texProp = Array.isArray(sessionData.properties)
        ? sessionData.properties.find((p) => p.name === 'textures')
        : null;
      let skinUrl = null;
      let capeUrl = null;
      let model = 'classic';
      if (texProp?.value) {
        try {
          const decoded = JSON.parse(Buffer.from(texProp.value, 'base64').toString('utf8'));
          const rawSkin = decoded.textures?.SKIN?.url;
          const rawCape = decoded.textures?.CAPE?.url;
          if (rawSkin) skinUrl = String(rawSkin).replace(/^http:\/\//i, 'https://');
          if (rawCape) capeUrl = String(rawCape).replace(/^http:\/\//i, 'https://');
          if (decoded.textures?.SKIN?.metadata?.model === 'slim') model = 'slim';
        } catch {
          // ignore malformed metadata
        }
      }
      const payload = {
        id: sessionData.id,
        name: sessionData.name,
        model,
        skinUrl: skinUrl ? `/api/minecraft/texture?url=${encodeURIComponent(skinUrl)}` : null,
        capeUrl: capeUrl ? `/api/minecraft/texture?url=${encodeURIComponent(capeUrl)}` : null,
        fetchedAt: Date.now(),
      };
      profileCache.set(cacheKey, payload, 5 * 60 * 1000);
      sendJson(res, 200, payload);
    } catch {
      sendJson(res, 504, { error: 'Przekroczono czas połączenia z serwerami Mojang.' });
    }
    return true;
  }

  // 3. Whitelisted Texture Proxy (WebGL CORS-safe)
  if (pathname === '/api/minecraft/texture') {
    const rawUrl = reqUrl.searchParams.get('url') || '';
    let parsed;
    try {
      parsed = new URL(rawUrl);
    } catch {
      res.writeHead(400);
      res.end('Invalid URL');
      return true;
    }
    if (
      parsed.protocol !== 'https:' ||
      parsed.hostname !== 'textures.minecraft.net' ||
      !parsed.pathname.startsWith('/texture/')
    ) {
      res.writeHead(403);
      res.end('Forbidden texture host');
      return true;
    }
    const cached = textureCache.get(parsed.href);
    if (cached) {
      res.writeHead(200, {
        'Content-Type': cached.contentType,
        'Cache-Control': 'public, max-age=3600',
      });
      res.end(cached.body);
      return true;
    }
    try {
      const texRes = await fetchBufferHttps(parsed.href, ['textures.minecraft.net'], 2 * 1024 * 1024);
      if (texRes.statusCode !== 200) {
        res.writeHead(404);
        res.end('Texture not found');
        return true;
      }
      textureCache.set(parsed.href, { body: texRes.body, contentType: texRes.contentType }, 30 * 60 * 1000);
      res.writeHead(200, {
        'Content-Type': texRes.contentType,
        'Cache-Control': 'public, max-age=3600',
      });
      res.end(texRes.body);
    } catch {
      res.writeHead(504);
      res.end('Texture fetch timeout');
    }
    return true;
  }

  // 4. Modrinth v2 Search Proxy
  if (pathname === '/api/modrinth/search') {
    const query = String(reqUrl.searchParams.get('query') || '').slice(0, 120);
    const rawIndex = String(reqUrl.searchParams.get('index') || '');
    const index = ['relevance', 'downloads', 'follows', 'newest', 'updated'].includes(rawIndex)
      ? rawIndex
      : 'downloads';
    const limit = Math.min(Math.max(Number(reqUrl.searchParams.get('limit')) || 18, 1), 40);
    const offset = Math.min(Math.max(Number(reqUrl.searchParams.get('offset')) || 0, 0), 500);
    const rawType = String(reqUrl.searchParams.get('projectType') || '');
    const projectType = ['mod', 'shader', 'resourcepack', 'modpack'].includes(rawType)
      ? rawType
      : 'mod';
    const loader = String(reqUrl.searchParams.get('loader') || '').trim().toLowerCase();
    const version = String(reqUrl.searchParams.get('version') || '').trim();

    const facets = [[`project_type:${projectType}`]];
    if (loader && ['fabric', 'forge', 'neoforge', 'quilt', 'iris', 'optifine'].includes(loader)) {
      facets.push([`categories:${loader}`]);
    }
    if (version && /^[0-9.a-zA-Z_-]{2,20}$/.test(version)) {
      facets.push([`versions:${version}`]);
    }

    const apiUrl = new URL('https://api.modrinth.com/v2/search');
    apiUrl.searchParams.set('query', query);
    apiUrl.searchParams.set('index', index);
    apiUrl.searchParams.set('limit', String(limit));
    apiUrl.searchParams.set('offset', String(offset));
    apiUrl.searchParams.set('facets', JSON.stringify(facets));

    const cached = modrinthCache.get(apiUrl.href);
    if (cached) {
      sendJson(res, 200, cached);
      return true;
    }
    try {
      const mRes = await fetchBufferHttps(apiUrl.href, ['api.modrinth.com']);
      if (mRes.statusCode !== 200) {
        sendJson(res, 502, { error: 'API Modrinth zwróciło błąd.' });
        return true;
      }
      const data = JSON.parse(mRes.body.toString('utf8'));
      modrinthCache.set(apiUrl.href, data, 3 * 60 * 1000);
      sendJson(res, 200, data);
    } catch {
      sendJson(res, 504, { error: 'Nie udało się połączyć z Modrinth.' });
    }
    return true;
  }

  // 5. Modrinth v2 Project Versions Proxy
  const verMatch = pathname.match(/^\/api\/modrinth\/project\/([^/]+)\/version$/);
  if (verMatch) {
    const id = decodeURIComponent(verMatch[1]).trim();
    if (!MODRINTH_ID_REGEX.test(id)) {
      sendJson(res, 400, { error: 'Nieprawidłowy identyfikator projektu.' });
      return true;
    }
    const loader = String(reqUrl.searchParams.get('loader') || '').trim().toLowerCase();
    const version = String(reqUrl.searchParams.get('version') || '').trim();

    const apiUrl = new URL(`https://api.modrinth.com/v2/project/${encodeURIComponent(id)}/version`);
    if (loader && ['fabric', 'forge', 'neoforge', 'quilt', 'iris', 'optifine'].includes(loader)) {
      apiUrl.searchParams.set('loaders', JSON.stringify([loader]));
    }
    if (version && /^[0-9.a-zA-Z_-]{2,20}$/.test(version)) {
      apiUrl.searchParams.set('game_versions', JSON.stringify([version]));
    }

    const cached = modrinthCache.get(apiUrl.href);
    if (cached) {
      sendJson(res, 200, cached);
      return true;
    }
    try {
      const mRes = await fetchBufferHttps(apiUrl.href, ['api.modrinth.com']);
      if (mRes.statusCode !== 200) {
        sendJson(res, mRes.statusCode, { error: 'Nie udało się pobrać wersji z Modrinth.' });
        return true;
      }
      const data = JSON.parse(mRes.body.toString('utf8'));
      modrinthCache.set(apiUrl.href, data, 5 * 60 * 1000);
      sendJson(res, 200, data);
    } catch {
      sendJson(res, 504, { error: 'Przekroczono czas odpowiedzi Modrinth.' });
    }
    return true;
  }

  return false;
}

function startLocalAppServer(distDir, preferredPort = 47831) {
  return new Promise((resolve, reject) => {
    const resolvedDist = path.resolve(distDir);

    const server = http.createServer(async (req, res) => {
      try {
        const reqUrl = new URL(req.url || '/', 'http://127.0.0.1');
        if (reqUrl.pathname.startsWith('/api/')) {
          const handled = await handleApi(reqUrl, res);
          if (!handled) sendJson(res, 404, { error: 'Nie znaleziono endpointu API.' });
          return;
        }

        // Static SPA serving from dist/ with path traversal protection
        let relPath = decodeURIComponent(reqUrl.pathname);
        if (relPath === '/') relPath = '/index.html';
        const candidate = path.resolve(resolvedDist, `.${relPath}`);
        if (!candidate.startsWith(resolvedDist + path.sep) && candidate !== resolvedDist) {
          res.writeHead(403);
          res.end('Forbidden');
          return;
        }

        let targetFile = candidate;
        if (!fs.existsSync(targetFile) || fs.statSync(targetFile).isDirectory()) {
          targetFile = path.join(resolvedDist, 'index.html');
        }
        const ext = path.extname(targetFile).toLowerCase();
        const contentType = MIME_TYPES[ext] || 'application/octet-stream';
        fs.readFile(targetFile, (err, content) => {
          if (err) {
            res.writeHead(404);
            res.end('Not Found');
            return;
          }
          res.writeHead(200, { 'Content-Type': contentType });
          res.end(content);
        });
      } catch {
        res.writeHead(500);
        res.end('Internal Error');
      }
    });

    const onListening = () => {
      server.removeListener('error', onError);
      const addr = server.address();
      if (!addr || typeof addr === 'string') {
        reject(new Error('Nie udało się uruchomić lokalnego serwera Electron.'));
        return;
      }
      resolve({
        server,
        url: `http://127.0.0.1:${addr.port}`,
        port: addr.port,
      });
    };

    let triedFallback = false;
    const onError = (err) => {
      if (!triedFallback && err && err.code === 'EADDRINUSE' && preferredPort > 0) {
        triedFallback = true;
        server.listen(0, '127.0.0.1', onListening);
        return;
      }
      reject(err);
    };

    server.on('error', onError);
    server.listen(preferredPort, '127.0.0.1', onListening);
  });
}

module.exports = { startLocalAppServer };
