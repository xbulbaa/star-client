import express from 'express';
import path from 'path';
import { fileURLToPath } from 'url';
import fs from 'fs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT) || 3000;
const isProd = process.env.NODE_ENV === 'production';

// Lightweight bounded in-memory cache
interface CacheEntry<T> {
  value: T;
  expiresAt: number;
}

class BoundedCache<T> {
  private map = new Map<string, CacheEntry<T>>();
  constructor(private maxEntries = 120) {}

  get(key: string): T | null {
    const entry = this.map.get(key);
    if (!entry) return null;
    if (Date.now() > entry.expiresAt) {
      this.map.delete(key);
      return null;
    }
    return entry.value;
  }

  set(key: string, value: T, ttlMs: number): void {
    if (this.map.size >= this.maxEntries) {
      const oldestKey = this.map.keys().next().value;
      if (oldestKey !== undefined) this.map.delete(oldestKey);
    }
    this.map.set(key, { value, expiresAt: Date.now() + ttlMs });
  }
}

const profileCache = new BoundedCache<unknown>(80);
const textureCache = new BoundedCache<{ data: Buffer; contentType: string }>(60);
const modrinthCache = new BoundedCache<unknown>(100);
const versionsCache = new BoundedCache<unknown>(4);

const MODRINTH_USER_AGENT = 'SingularityLauncher/1.0 (minecraft-web-launcher)';
const USERNAME_REGEX = /^[a-zA-Z0-9_]{1,16}$/;
const MODRINTH_ID_REGEX = /^[a-zA-Z0-9_-]{2,64}$/;

async function createServer() {
  const app = express();
  app.use(express.json({ limit: '1mb' }));

  // --- Mojang Official Java Edition Version Manifest ---
  app.get('/api/minecraft/versions', async (req, res) => {
    const includeSnapshots = req.query.snapshots === '1' || req.query.snapshots === 'true';
    const cacheKey = includeSnapshots ? 'all_with_snapshots' : 'releases';
    const cached = versionsCache.get(cacheKey);
    if (cached) {
      res.json(cached);
      return;
    }

    try {
      const mRes = await fetch('https://launchermeta.mojang.com/mc/game/version_manifest_v2.json', {
        headers: { 'User-Agent': MODRINTH_USER_AGENT },
        signal: AbortSignal.timeout(8000),
      });
      if (!mRes.ok) {
        res.status(502).json({ error: 'Nie udało się pobrać listy wersji z Mojang.' });
        return;
      }
      const data = (await mRes.json()) as {
        latest?: { release?: string; snapshot?: string };
        versions?: Array<{ id: string; type: string; releaseTime: string }>;
      };
      const all = data.versions || [];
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
      res.json(payload);
    } catch {
      res.status(504).json({ error: 'Przekroczono czas pobierania listy wersji Mojang.' });
    }
  });

  // --- Mojang / Minecraft Profile & Skin Proxy ---
  app.get('/api/minecraft/profile/:username', async (req, res) => {
    const username = String(req.params.username || '').trim();
    if (!USERNAME_REGEX.test(username)) {
      res.status(400).json({ error: 'Nieprawidłowa nazwa użytkownika Minecraft (1-16 znaków, litery/cyfry/_).' });
      return;
    }

    const cacheKey = username.toLowerCase();
    const cached = profileCache.get(cacheKey);
    if (cached) {
      res.json(cached);
      return;
    }

    try {
      const uuidRes = await fetch(
        `https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(username)}`,
        {
          headers: { 'User-Agent': MODRINTH_USER_AGENT },
          signal: AbortSignal.timeout(8000),
        },
      );

      if (uuidRes.status === 404 || uuidRes.status === 204) {
        res.status(404).json({ error: `Nie znaleziono konta Minecraft o nazwie „${username}”.` });
        return;
      }

      if (!uuidRes.ok) {
        res.status(502).json({ error: 'API Mojang nie odpowiedziało poprawnie.' });
        return;
      }

      const uuidData = (await uuidRes.json()) as { id: string; name: string };
      const sessionRes = await fetch(
        `https://sessionserver.mojang.com/session/minecraft/profile/${encodeURIComponent(uuidData.id)}`,
        {
          headers: { 'User-Agent': MODRINTH_USER_AGENT },
          signal: AbortSignal.timeout(8000),
        },
      );

      if (!sessionRes.ok) {
        res.status(502).json({ error: 'Nie udało się pobrać tekstury skina z serwerów Mojang.' });
        return;
      }

      const sessionData = (await sessionRes.json()) as {
        id: string;
        name: string;
        properties?: Array<{ name: string; value: string }>;
      };

      const texProp = sessionData.properties?.find((p) => p.name === 'textures');
      let skinUrl: string | null = null;
      let capeUrl: string | null = null;
      let model: 'classic' | 'slim' = 'classic';

      if (texProp?.value) {
        try {
          const decoded = JSON.parse(Buffer.from(texProp.value, 'base64').toString('utf8')) as {
            textures?: {
              SKIN?: { url?: string; metadata?: { model?: string } };
              CAPE?: { url?: string };
            };
          };
          const rawSkin = decoded.textures?.SKIN?.url;
          const rawCape = decoded.textures?.CAPE?.url;
          if (rawSkin) {
            skinUrl = rawSkin.replace(/^http:\/\//i, 'https://');
          }
          if (rawCape) {
            capeUrl = rawCape.replace(/^http:\/\//i, 'https://');
          }
          if (decoded.textures?.SKIN?.metadata?.model === 'slim') {
            model = 'slim';
          }
        } catch {
          // ignore malformed texture metadata
        }
      }

      const payload = {
        id: sessionData.id,
        name: sessionData.name,
        model,
        skinUrl: skinUrl
          ? `/api/minecraft/texture?url=${encodeURIComponent(skinUrl)}`
          : null,
        capeUrl: capeUrl
          ? `/api/minecraft/texture?url=${encodeURIComponent(capeUrl)}`
          : null,
        fetchedAt: Date.now(),
      };

      profileCache.set(cacheKey, payload, 5 * 60 * 1000);
      res.json(payload);
    } catch {
      res.status(504).json({ error: 'Przekroczono czas połączenia z serwerami Mojang.' });
    }
  });

  // Strictly whitelisted Minecraft texture proxy (prevents SSRF & CORS issues in WebGL)
  app.get('/api/minecraft/texture', async (req, res) => {
    const rawUrl = String(req.query.url || '');
    let parsed: URL;
    try {
      parsed = new URL(rawUrl);
    } catch {
      res.status(400).send('Invalid URL');
      return;
    }

    if (
      parsed.protocol !== 'https:' ||
      parsed.hostname !== 'textures.minecraft.net' ||
      !parsed.pathname.startsWith('/texture/')
    ) {
      res.status(403).send('Forbidden texture host');
      return;
    }

    const cached = textureCache.get(parsed.href);
    if (cached) {
      res.setHeader('Content-Type', cached.contentType);
      res.setHeader('Cache-Control', 'public, max-age=3600');
      res.send(cached.data);
      return;
    }

    try {
      const texRes = await fetch(parsed.href, {
        headers: { 'User-Agent': MODRINTH_USER_AGENT },
        signal: AbortSignal.timeout(8000),
      });

      if (!texRes.ok) {
        res.status(404).send('Texture not found');
        return;
      }

      const contentType = texRes.headers.get('content-type') || 'image/png';
      const arrayBuffer = await texRes.arrayBuffer();
      const buffer = Buffer.from(arrayBuffer);

      textureCache.set(parsed.href, { data: buffer, contentType }, 30 * 60 * 1000);
      res.setHeader('Content-Type', contentType);
      res.setHeader('Cache-Control', 'public, max-age=3600');
      res.send(buffer);
    } catch {
      res.status(504).send('Texture fetch timeout');
    }
  });

  // --- Modrinth v2 API Proxy ---
  app.get('/api/modrinth/search', async (req, res) => {
    const query = String(req.query.query || '').slice(0, 120);
    const index = ['relevance', 'downloads', 'follows', 'newest', 'updated'].includes(
      String(req.query.index || ''),
    )
      ? String(req.query.index)
      : 'downloads';
    const limit = Math.min(Math.max(Number(req.query.limit) || 18, 1), 40);
    const offset = Math.min(Math.max(Number(req.query.offset) || 0, 0), 500);
    const projectType = ['mod', 'shader', 'resourcepack', 'modpack'].includes(
      String(req.query.projectType || ''),
    )
      ? String(req.query.projectType)
      : 'mod';
    const loader = String(req.query.loader || '').trim().toLowerCase();
    const version = String(req.query.version || '').trim();

    const facets: string[][] = [[`project_type:${projectType}`]];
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

    const cacheKey = apiUrl.href;
    const cached = modrinthCache.get(cacheKey);
    if (cached) {
      res.json(cached);
      return;
    }

    try {
      const mRes = await fetch(apiUrl.href, {
        headers: { 'User-Agent': MODRINTH_USER_AGENT },
        signal: AbortSignal.timeout(10000),
      });

      if (!mRes.ok) {
        res.status(502).json({ error: 'API Modrinth zwróciło błąd.' });
        return;
      }

      const data = await mRes.json();
      modrinthCache.set(cacheKey, data, 3 * 60 * 1000);
      res.json(data);
    } catch {
      res.status(504).json({ error: 'Nie udało się połączyć z Modrinth.' });
    }
  });

  app.get('/api/modrinth/project/:id/version', async (req, res) => {
    const id = String(req.params.id || '').trim();
    if (!MODRINTH_ID_REGEX.test(id)) {
      res.status(400).json({ error: 'Nieprawidłowy identyfikator projektu.' });
      return;
    }

    const loader = String(req.query.loader || '').trim().toLowerCase();
    const version = String(req.query.version || '').trim();

    const apiUrl = new URL(`https://api.modrinth.com/v2/project/${encodeURIComponent(id)}/version`);
    if (loader && ['fabric', 'forge', 'neoforge', 'quilt', 'iris', 'optifine'].includes(loader)) {
      apiUrl.searchParams.set('loaders', JSON.stringify([loader]));
    }
    if (version && /^[0-9.a-zA-Z_-]{2,20}$/.test(version)) {
      apiUrl.searchParams.set('game_versions', JSON.stringify([version]));
    }

    const cacheKey = apiUrl.href;
    const cached = modrinthCache.get(cacheKey);
    if (cached) {
      res.json(cached);
      return;
    }

    try {
      const mRes = await fetch(apiUrl.href, {
        headers: { 'User-Agent': MODRINTH_USER_AGENT },
        signal: AbortSignal.timeout(10000),
      });

      if (!mRes.ok) {
        res.status(mRes.status).json({ error: 'Nie udało się pobrać wersji z Modrinth.' });
        return;
      }

      const data = await mRes.json();
      modrinthCache.set(cacheKey, data, 5 * 60 * 1000);
      res.json(data);
    } catch {
      res.status(504).json({ error: 'Przekroczono czas odpowiedzi Modrinth.' });
    }
  });

  // --- Vite dev middleware or static dist serving ---
  if (!isProd) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    if (fs.existsSync(distDir)) {
      app.use(express.static(distDir));
      app.get('*', (_req, res) => {
        res.sendFile(path.join(distDir, 'index.html'));
      });
    }
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Singularity Launcher server listening on http://localhost:${PORT}`);
  });
}

createServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
