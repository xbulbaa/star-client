import { useCallback, useEffect, useState } from 'react';
import {
  Search,
  Download,
  Check,
  Trash2,
  Loader2,
  ExternalLink,
  X,
  Package,
  Power,
  RefreshCw,
} from 'lucide-react';
import type {
  InstalledMod,
  LauncherSettings,
  LoaderType,
  ModrinthHit,
  ModrinthVersion,
} from '../types/launcher';

interface ModsTabProps {
  installedMods: InstalledMod[];
  settings: LauncherSettings;
  profileId: string;
  profileName: string;
  profileLoader: LoaderType;
  defaultVersion: string;
  onInstallMod: (mod: InstalledMod) => void;
  onRemoveMod: (projectId: string) => void;
  onToggleMod: (projectId: string) => void;
  onToggleAutoUpdateMods: (next: boolean) => void;
  onCheckUpdates: () => void;
  isCheckingUpdates: boolean;
  lastUpdateCheck: number | null;
  lastUpdateSummary: string | null;
  onLog: (level: 'INFO' | 'WARN' | 'ERROR' | 'MODS', source: string, message: string) => void;
}

type ProjectTypeFilter = 'mod' | 'shader' | 'resourcepack' | 'modpack' | 'installed';

function formatCount(num: number): string {
  if (num >= 1_000_000) return `${(num / 1_000_000).toFixed(1)} mln`;
  if (num >= 1_000) return `${(num / 1_000).toFixed(1)} tys.`;
  return String(num);
}

function formatBytes(bytes: number): string {
  if (bytes >= 1_048_576) return `${(bytes / 1_048_576).toFixed(1)} MB`;
  if (bytes >= 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${bytes} B`;
}

function ModIcon({ url, title }: { url: string | null; title: string }) {
  const [failed, setFailed] = useState(false);

  if (!url || failed) {
    return (
      <div className="w-10 h-10 rounded-lg bg-white/[0.04] border border-white/[0.08] flex items-center justify-center shrink-0">
        <Package className="w-4 h-4 text-[#c4b5fd]" />
      </div>
    );
  }

  return (
    <img
      src={url}
      alt={title}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className="w-10 h-10 rounded-lg object-cover bg-[#151021] border border-white/[0.07] shrink-0"
    />
  );
}

export function ModsTab({
  installedMods,
  settings,
  profileId,
  profileName,
  profileLoader,
  defaultVersion,
  onInstallMod,
  onRemoveMod,
  onToggleMod,
  onToggleAutoUpdateMods,
  onCheckUpdates,
  isCheckingUpdates,
  lastUpdateCheck,
  lastUpdateSummary,
  onLog,
}: ModsTabProps) {
  const [projectType, setProjectType] = useState<ProjectTypeFilter>('mod');
  const [query, setQuery] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [loader, setLoader] = useState<string>(
    profileLoader === 'vanilla' ? '' : profileLoader,
  );
  const [version, setVersion] = useState<string>(defaultVersion || '');
  const [sortBy, setSortBy] = useState<string>('downloads');

  useEffect(() => {
    setVersion(defaultVersion || '');
    setLoader(profileLoader === 'vanilla' ? '' : profileLoader);
  }, [profileId, defaultVersion, profileLoader]);

  const [hits, setHits] = useState<ModrinthHit[]>([]);
  const [totalHits, setTotalHits] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [selectedMod, setSelectedMod] = useState<ModrinthHit | null>(null);
  const [modVersions, setModVersions] = useState<ModrinthVersion[]>([]);
  const [versionsLoading, setVersionsLoading] = useState(false);

  useEffect(() => {
    const id = window.setTimeout(() => setDebouncedQuery(query.trim()), 280);
    return () => window.clearTimeout(id);
  }, [query]);

  const fetchMods = useCallback(async () => {
    if (projectType === 'installed') return;
    setLoading(true);
    setError(null);
    try {
      const params = new URLSearchParams({
        query: debouncedQuery,
        index: sortBy,
        limit: '18',
        projectType,
      });
      if (loader && projectType === 'mod') params.set('loader', loader);
      if (version) params.set('version', version);

      const res = await fetch(`/api/modrinth/search?${params.toString()}`);
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data?.error || 'Nie udało się pobrać listy z Modrinth.');
      }
      setHits(Array.isArray(data.hits) ? data.hits : []);
      setTotalHits(typeof data.total_hits === 'number' ? data.total_hits : 0);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Błąd połączenia z Modrinth.';
      setError(msg);
      onLog('ERROR', 'Modrinth', msg);
    } finally {
      setLoading(false);
    }
  }, [debouncedQuery, loader, onLog, projectType, sortBy, version]);

  useEffect(() => {
    fetchMods();
  }, [fetchMods]);

  const openDetails = async (mod: ModrinthHit) => {
    setSelectedMod(mod);
    setModVersions([]);
    setVersionsLoading(true);
    try {
      const params = new URLSearchParams();
      if (loader && mod.project_type === 'mod') params.set('loader', loader);
      if (version) params.set('version', version);
      const res = await fetch(`/api/modrinth/project/${encodeURIComponent(mod.project_id)}/version?${params.toString()}`);
      if (!res.ok) throw new Error('Brak wersji');
      const data = (await res.json()) as ModrinthVersion[];
      setModVersions(Array.isArray(data) ? data.slice(0, 10) : []);
    } catch {
      setModVersions([]);
    } finally {
      setVersionsLoading(false);
    }
  };

  const quickInstall = (mod: ModrinthHit) => {
    const installed: InstalledMod = {
      project_id: mod.project_id,
      slug: mod.slug,
      title: mod.title,
      author: mod.author,
      icon_url: mod.icon_url,
      project_type: mod.project_type,
      versionLabel: version || mod.versions?.[mod.versions.length - 1] || 'Najnowsza',
      loader: loader || mod.categories?.find((c) => ['fabric', 'forge', 'neoforge', 'quilt'].includes(c)) || 'uniwersalny',
      enabled: true,
      installedAt: Date.now(),
    };
    onInstallMod(installed);
  };

  const installSpecificVersion = (mod: ModrinthHit, ver: ModrinthVersion) => {
    const primaryFile = ver.files.find((f) => f.primary) || ver.files[0];
    onInstallMod({
      project_id: mod.project_id,
      slug: mod.slug,
      title: mod.title,
      author: mod.author,
      icon_url: mod.icon_url,
      project_type: mod.project_type,
      versionLabel: `${ver.version_number} (${ver.game_versions[0] || ''})`,
      loader: ver.loaders[0] || 'fabric',
      enabled: true,
      installedAt: Date.now(),
      downloadUrl: primaryFile?.url,
      filename: primaryFile?.filename,
    });
    setSelectedMod(null);
  };

  const installedIds = new Set(installedMods.map((m) => m.project_id));

  const PROJECT_TABS: Array<{ id: ProjectTypeFilter; label: string }> = [
    { id: 'mod', label: 'Mody' },
    { id: 'shader', label: 'Shadery' },
    { id: 'resourcepack', label: 'Tekstury' },
    { id: 'modpack', label: 'Modpacki' },
    { id: 'installed', label: `Zainstalowane (${installedMods.length})` },
  ];

  return (
    <div className="w-full h-full flex flex-col overflow-hidden">
      {/* Frosted Header Band */}
      <div className="px-6 md:px-10 pt-7 border-b border-white/[0.08] bg-[#0a0712]/58 backdrop-blur-xl shrink-0">
        <div className="max-w-[1280px] mx-auto space-y-5">
          <div className="flex flex-wrap items-baseline justify-between gap-4">
            <div className="flex items-baseline gap-4">
              <h1
                className="text-3xl font-semibold text-[#f7f5fa] tracking-tight"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Mody
              </h1>
              <span className="text-xs font-mono text-[#786f88] tabular-nums">
                {profileName}
                {projectType !== 'installed' && totalHits > 0 ? ` · ${formatCount(totalHits)}` : ''}
              </span>
            </div>

            {projectType !== 'installed' && (
              <div className="flex flex-wrap items-center gap-4">
                <div className="relative w-52 sm:w-64">
                  <Search className="w-3.5 h-3.5 text-[#7d7196] absolute left-0 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={query}
                    onChange={(e) => setQuery(e.target.value)}
                    placeholder="Szukaj na Modrinth..."
                    className="w-full pl-5 pr-2 py-1.5 bg-transparent border-0 border-b border-white/[0.12] text-xs text-[#f7f5fa] placeholder:text-[#6f6387] focus:outline-none focus:border-[#c4b5fd] transition-colors"
                  />
                </div>

                {projectType === 'mod' && (
                  <select
                    value={loader}
                    onChange={(e) => setLoader(e.target.value)}
                    aria-label="Loader"
                    className="px-1 py-1.5 bg-transparent border-0 border-b border-white/[0.1] text-xs text-[#dfd8ec] focus:outline-none focus:border-[#c4b5fd] cursor-pointer [&>option]:bg-[#140e20]"
                  >
                    <option value="">Wszystkie loadery</option>
                    <option value="fabric">Fabric</option>
                    <option value="neoforge">NeoForge</option>
                    <option value="forge">Forge</option>
                    <option value="quilt">Quilt</option>
                  </select>
                )}

                <select
                  value={version}
                  onChange={(e) => setVersion(e.target.value)}
                  aria-label="Wersja Minecraft"
                  className="px-1 py-1.5 bg-transparent border-0 border-b border-white/[0.1] text-xs text-[#dfd8ec] focus:outline-none focus:border-[#c4b5fd] cursor-pointer [&>option]:bg-[#140e20]"
                >
                  <option value="">Wszystkie wersje</option>
                  <option value="1.21.4">1.21.4</option>
                  <option value="1.21.1">1.21.1</option>
                  <option value="1.20.4">1.20.4</option>
                  <option value="1.20.1">1.20.1</option>
                  <option value="1.19.4">1.19.4</option>
                </select>

                <select
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value)}
                  aria-label="Sortowanie"
                  className="px-1 py-1.5 bg-transparent border-0 border-b border-white/[0.1] text-xs text-[#dfd8ec] focus:outline-none focus:border-[#c4b5fd] cursor-pointer [&>option]:bg-[#140e20]"
                >
                  <option value="downloads">Popularne</option>
                  <option value="follows">Obserwowane</option>
                  <option value="relevance">Trafność</option>
                  <option value="updated">Aktualizacje</option>
                  <option value="newest">Najnowsze</option>
                </select>
              </div>
            )}
          </div>

          {/* Horizontal Underline Category Tabs */}
          <div className="flex items-center gap-6 overflow-x-auto">
            {PROJECT_TABS.map((t) => {
              const active = projectType === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setProjectType(t.id)}
                  className={`relative pb-3 text-[13px] font-medium transition-colors cursor-pointer whitespace-nowrap shrink-0 ${
                    active ? 'text-[#f7f5fa]' : 'text-[#8e859f] hover:text-[#dfd8ec]'
                  }`}
                >
                  {t.label}
                  {active && (
                    <span
                      aria-hidden="true"
                      className="absolute inset-x-0 bottom-0 h-[2px] bg-[#d8cbff] shadow-[0_0_12px_rgba(196,181,253,0.85)] rounded-t-full"
                    />
                  )}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Scrollable Frosted Catalog Body */}
      <div className="flex-1 overflow-y-auto px-6 md:px-10 py-6 bg-[#08060e]/38 backdrop-blur-md">
        <div className="max-w-[1280px] mx-auto">
          {projectType === 'installed' ? (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3 py-3 border-b border-white/[0.08]">
                <div className="space-y-0.5 min-w-0">
                  <div className="flex items-center gap-3">
                    <span className="text-xs font-medium text-[#f7f5fa]">
                      Aktualizacje na bieżąco
                    </span>
                    <label className="inline-flex items-center gap-1.5 text-[11px] text-[#c4b5fd] cursor-pointer">
                      <input
                        type="checkbox"
                        checked={settings.autoUpdateMods !== false}
                        onChange={(e) => onToggleAutoUpdateMods(e.target.checked)}
                        className="w-3.5 h-3.5 accent-[#c4b5fd] cursor-pointer"
                      />
                      Auto
                    </label>
                  </div>
                  <p className="text-[11px] font-mono text-[#786f88] truncate">
                    {isCheckingUpdates
                      ? 'Sprawdzanie najnowszych wersji na Modrinth...'
                      : lastUpdateSummary
                        ? `${lastUpdateSummary}${
                            lastUpdateCheck
                              ? ` · ${new Date(lastUpdateCheck).toLocaleTimeString('pl-PL', {
                                  hour: '2-digit',
                                  minute: '2-digit',
                                })}`
                              : ''
                          }`
                        : 'Automatyczne sprawdzanie co 15 min i przed startem gry.'}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={onCheckUpdates}
                  disabled={isCheckingUpdates}
                  className="px-3 py-1.5 rounded-lg border border-white/[0.12] hover:bg-white/[0.06] disabled:opacity-50 text-xs text-[#f7f5fa] inline-flex items-center gap-1.5 cursor-pointer shrink-0 transition-colors"
                >
                  <RefreshCw className={`w-3.5 h-3.5 text-[#c4b5fd] ${isCheckingUpdates ? 'animate-spin' : ''}`} />
                  {isCheckingUpdates ? 'Sprawdzam...' : 'Sprawdź teraz'}
                </button>
              </div>

              {installedMods.length === 0 ? (
                <div className="py-16 text-center space-y-3">
                  <Package className="w-8 h-8 text-[#5c536d] mx-auto" />
                  <p className="text-sm text-[#dfd8ec]">
                    Brak zainstalowanych modów w „{profileName}”
                  </p>
                  <p className="text-xs text-[#786f88] max-w-sm mx-auto">
                    Mody instalują się osobno dla każdej instancji.
                  </p>
                  <button
                    type="button"
                    onClick={() => setProjectType('mod')}
                    className="btn-amethyst mt-2 px-4 py-2 rounded-lg text-xs font-semibold cursor-pointer"
                  >
                    Przeglądaj katalog
                  </button>
                </div>
              ) : (
                <div className="divide-y divide-white/[0.06] border-b border-white/[0.06]">
                  {installedMods.map((mod) => (
                  <div
                    key={mod.project_id}
                    className="flex items-center gap-4 py-3.5 hover:bg-white/[0.02] px-2 transition-colors"
                  >
                    <ModIcon url={mod.icon_url} title={mod.title} />
                    <div className="min-w-0 flex-1">
                      <h3
                        className={`text-sm font-medium truncate ${
                          mod.enabled ? 'text-[#f7f5fa]' : 'text-[#6a617a] line-through'
                        }`}
                      >
                        {mod.title}
                      </h3>
                      <div className="text-xs text-[#786f88] font-mono mt-0.5 truncate">
                        {mod.author} · {mod.loader} · {mod.versionLabel}
                      </div>
                    </div>
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() => onToggleMod(mod.project_id)}
                        className={`p-2 rounded-full transition-colors cursor-pointer ${
                          mod.enabled
                            ? 'text-[#d8cbff] hover:bg-white/[0.07]'
                            : 'text-[#6a617a] hover:text-white hover:bg-white/[0.05]'
                        }`}
                        title={mod.enabled ? 'Wyłącz' : 'Włącz'}
                        aria-label={mod.enabled ? 'Wyłącz mod' : 'Włącz mod'}
                      >
                        <Power className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => onRemoveMod(mod.project_id)}
                        className="p-2 rounded-full text-[#8e859f] hover:text-rose-200 hover:bg-rose-400/[0.14] transition-colors cursor-pointer"
                        title="Usuń"
                        aria-label="Usuń mod"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
                </div>
              )}
            </div>
          ) : loading ? (
            <div className="py-24 flex flex-col items-center justify-center gap-2.5 text-[#8e859f]">
              <Loader2 className="w-5 h-5 animate-spin text-[#c4b5fd]" />
              <span className="text-xs">Ładowanie z Modrinth...</span>
            </div>
          ) : error ? (
            <div className="py-24 text-center space-y-3">
              <p className="text-sm text-[#e9e3ff]">{error}</p>
              <button
                type="button"
                onClick={fetchMods}
                className="px-4 py-2 rounded-lg border border-white/[0.12] hover:bg-white/[0.06] text-xs text-white cursor-pointer"
              >
                Spróbuj ponownie
              </button>
            </div>
          ) : hits.length === 0 ? (
            <div className="py-24 text-center text-[#786f88] text-sm">
              Brak wyników dla podanych filtrów.
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-x-6 gap-y-2">
              {hits.map((mod) => {
                const isInstalled = installedIds.has(mod.project_id);
                return (
                  <div
                    key={mod.project_id}
                    onClick={() => openDetails(mod)}
                    className="group border-b border-white/[0.06] py-4 flex flex-col gap-2.5 hover:border-[#c4b5fd]/35 transition-colors cursor-pointer"
                  >
                    <div className="flex items-start gap-3">
                      <ModIcon url={mod.icon_url} title={mod.title} />
                      <div className="min-w-0 flex-1">
                        <h3 className="text-sm font-medium text-[#f7f5fa] group-hover:text-[#ddd6fe] transition-colors truncate">
                          {mod.title}
                        </h3>
                        <p className="text-xs text-[#786f88] truncate">{mod.author}</p>
                      </div>
                      {isInstalled ? (
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            onRemoveMod(mod.project_id);
                          }}
                          className="h-7 px-2.5 rounded-md bg-white/[0.06] hover:bg-red-500/20 text-[#d5cee3] hover:text-red-200 text-[11px] font-medium inline-flex items-center gap-1 cursor-pointer shrink-0 transition-colors"
                        >
                          <Check className="w-3 h-3" />
                          Dodano
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            quickInstall(mod);
                          }}
                          className="btn-amethyst h-7 px-2.5 rounded-md text-[11px] font-semibold inline-flex items-center gap-1 cursor-pointer shrink-0"
                        >
                          <Download className="w-3 h-3" />
                          Dodaj
                        </button>
                      )}
                    </div>
                    <p className="text-xs text-[#9c94ab] leading-relaxed line-clamp-2">
                      {mod.description}
                    </p>
                    <div className="text-[11px] font-mono text-[#6a617a] tabular-nums">
                      {formatCount(mod.downloads)} pobrań · {formatCount(mod.follows)} obs.
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Details Modal */}
      {selectedMod && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#05030a]/72 backdrop-blur-md"
          onClick={() => setSelectedMod(null)}
          role="dialog"
          aria-modal="true"
        >
          <div
            className="soft-view-in obsidian-panel w-full max-w-xl max-h-[82vh] rounded-2xl p-6 flex flex-col overflow-hidden relative"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={() => setSelectedMod(null)}
              className="absolute top-4 right-4 w-8 h-8 inline-flex items-center justify-center rounded-full text-[#a698bf] hover:text-white hover:bg-white/[0.08] transition-colors cursor-pointer"
              aria-label="Zamknij"
            >
              <X className="w-4 h-4" />
            </button>

            <div className="flex items-start gap-4 pr-8 pb-4 border-b border-white/[0.08] shrink-0">
              <ModIcon url={selectedMod.icon_url} title={selectedMod.title} />
              <div className="min-w-0 flex-1">
                <h2
                  className="text-xl font-semibold text-[#f7f5fa] truncate"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  {selectedMod.title}
                </h2>
                <p className="text-xs text-[#786f88] mt-1 font-mono tabular-nums">
                  {selectedMod.author} · {formatCount(selectedMod.downloads)} · {selectedMod.license || 'Modrinth'}
                </p>
                <p className="text-sm text-[#c7bfd6] mt-2 leading-relaxed">
                  {selectedMod.description}
                </p>
              </div>
            </div>

            <div className="flex-1 overflow-y-auto pt-4 divide-y divide-white/[0.06]">
              <div className="flex items-center justify-between pb-3">
                <h3 className="text-xs font-medium text-[#cbc3db]">Dostępne wersje</h3>
                <a
                  href={`https://modrinth.com/${selectedMod.project_type}/${selectedMod.slug}`}
                  target="_blank"
                  rel="noreferrer"
                  className="text-xs text-[#c4b5fd] hover:underline flex items-center gap-1"
                >
                  Modrinth
                  <ExternalLink className="w-3 h-3" />
                </a>
              </div>

              {versionsLoading ? (
                <div className="py-10 flex items-center justify-center gap-2 text-xs text-[#8e859f]">
                  <Loader2 className="w-4 h-4 animate-spin text-[#c4b5fd]" />
                  Pobieranie wersji...
                </div>
              ) : modVersions.length === 0 ? (
                <div className="py-8 text-center text-xs text-[#786f88]">
                  Nie znaleziono pasujących wersji.
                </div>
              ) : (
                modVersions.map((ver) => {
                  const file = ver.files.find((f) => f.primary) || ver.files[0];
                  return (
                    <div key={ver.id} className="py-3 flex items-center justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <div className="text-sm font-medium text-[#f7f5fa] truncate">
                          {ver.name || ver.version_number}
                        </div>
                        <div className="text-xs text-[#786f88] font-mono tabular-nums mt-0.5 truncate">
                          {ver.loaders.join(', ')} · {ver.game_versions.slice(0, 4).join(', ')}
                          {file ? ` · ${formatBytes(file.size)}` : ''}
                        </div>
                      </div>
                      <div className="flex items-center gap-2 shrink-0">
                        {file?.url && (
                          <a
                            href={file.url}
                            target="_blank"
                            rel="noreferrer"
                            className="px-2.5 py-1.5 rounded-md border border-white/[0.1] hover:bg-white/[0.06] text-xs text-[#d5cee3]"
                          >
                            .jar
                          </a>
                        )}
                        <button
                          type="button"
                          onClick={() => installSpecificVersion(selectedMod, ver)}
                          className="btn-amethyst px-3 py-1.5 rounded-md text-xs font-semibold cursor-pointer"
                        >
                          Zainstaluj
                        </button>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
