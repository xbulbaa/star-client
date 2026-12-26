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
} from 'lucide-react';
import { FloatingCard3D } from './FloatingCard3D';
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
      <div className="w-11 h-11 rounded-xl bg-gradient-to-br from-sky-400/25 via-slate-800 to-slate-900 border border-white/10 flex items-center justify-center shrink-0">
        <Package className="w-5 h-5 text-sky-200/90" />
      </div>
    );
  }

  return (
    <img
      src={url}
      alt={title}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className="w-11 h-11 rounded-xl object-cover bg-slate-900 border border-white/10 shrink-0"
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

  // Detail modal state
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
    { id: 'resourcepack', label: 'Paczki tekstur' },
    { id: 'modpack', label: 'Modpacki' },
    { id: 'installed', label: `Zainstalowane (${installedMods.length})` },
  ];

  return (
    <div className="w-full h-full min-h-0 flex items-stretch justify-center px-5 md:px-10 pb-5 pt-2 overflow-hidden">
      <div className="w-full max-w-[1200px] h-full min-h-0 preserve-3d flex flex-col">
        <FloatingCard3D
          enable3D={settings.enable3DTransitions}
          floatVariant="none"
          maxTilt={0.8}
          wrapperClassName="w-full h-full min-h-0"
          className="w-full h-full min-h-0 flex flex-col overflow-hidden p-5 md:p-6"
        >
          {/* Header & Segmented Category Tabs */}
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-4 border-b border-white/10 shrink-0">
            <div>
              <h1
                className="text-2xl font-bold text-white tracking-tight"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Modrinth
              </h1>
              <p className="text-xs text-slate-400 mt-0.5 tabular-nums">
                {projectType === 'installed'
                  ? `Profil: ${profileName} · ${installedMods.length} zainstalowanych dodatków`
                  : `Profil: ${profileName} · ${formatCount(totalHits)} projektów z API Modrinth`}
              </p>
            </div>

            <div className="flex items-center gap-1 p-1 rounded-xl bg-white/[0.04] border border-white/[0.08] overflow-x-auto max-w-full">
              {PROJECT_TABS.map((t) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setProjectType(t.id)}
                  className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer whitespace-nowrap shrink-0 ${
                    projectType === t.id
                      ? 'bg-sky-400/20 text-sky-100'
                      : 'text-slate-400 hover:text-white'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </div>

          {/* Filter Toolbar */}
          {projectType !== 'installed' && (
            <div className="flex flex-wrap items-center gap-2.5 py-3.5 border-b border-white/[0.07] shrink-0">
              <div className="relative flex-1 min-w-[200px]">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="text"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Szukaj modów na Modrinth (np. Sodium, Iris, Create)..."
                  className="w-full pl-9 pr-3 py-2 rounded-xl bg-black/40 border border-white/12 text-sm text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/65 transition-colors"
                />
              </div>

              {projectType === 'mod' && (
                <select
                  value={loader}
                  onChange={(e) => setLoader(e.target.value)}
                  aria-label="Loader"
                  className="px-3 py-2 rounded-xl bg-[#0c0f18] border border-white/12 text-xs text-slate-200 focus:outline-none focus:border-sky-300/65 cursor-pointer"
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
                className="px-3 py-2 rounded-xl bg-[#0c0f18] border border-white/12 text-xs text-slate-200 focus:outline-none focus:border-sky-300/65 cursor-pointer"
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
                className="px-3 py-2 rounded-xl bg-[#0c0f18] border border-white/12 text-xs text-slate-200 focus:outline-none focus:border-sky-300/65 cursor-pointer"
              >
                <option value="downloads">Najwięcej pobrań</option>
                <option value="follows">Najwięcej obserwujących</option>
                <option value="relevance">Trafność</option>
                <option value="updated">Ostatnio aktualizowane</option>
                <option value="newest">Najnowsze</option>
              </select>
            </div>
          )}

          {/* Content List */}
          <div className="flex-1 overflow-y-auto pt-4 pr-1">
            {projectType === 'installed' ? (
              installedMods.length === 0 ? (
                <div className="h-full flex flex-col items-center justify-center text-center py-12 text-slate-400">
                  <Package className="w-10 h-10 text-slate-600 mb-3" />
                  <p className="text-sm font-medium text-slate-300">
                    Brak zainstalowanych modów w profilu „{profileName}”
                  </p>
                  <p className="text-xs text-slate-500 mt-1 max-w-sm">
                    Mody instalują się osobno dla każdego profilu. Przejdź do zakładki Mody i dodaj dodatki tylko do „{profileName}”.
                  </p>
                  <button
                    type="button"
                    onClick={() => setProjectType('mod')}
                    className="mt-4 px-4 py-2 rounded-xl bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold cursor-pointer transition-colors"
                  >
                    Przeglądaj Modrinth
                  </button>
                </div>
              ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pb-2">
                  {installedMods.map((mod) => (
                    <div
                      key={mod.project_id}
                      className="obsidian-sub rounded-xl p-3.5 flex items-center gap-3.5 hover:border-white/18 transition-colors"
                    >
                      <ModIcon url={mod.icon_url} title={mod.title} />
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2">
                          <h3 className={`text-sm font-semibold truncate ${mod.enabled ? 'text-white' : 'text-slate-500 line-through'}`}>
                            {mod.title}
                          </h3>
                        </div>
                        <div className="text-xs text-slate-400 mt-0.5 truncate">
                          {mod.author} · {mod.loader} · {mod.versionLabel}
                        </div>
                      </div>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <button
                          type="button"
                          onClick={() => onToggleMod(mod.project_id)}
                          className={`p-2 rounded-lg border transition-colors cursor-pointer ${
                            mod.enabled
                              ? 'bg-sky-400/15 border-sky-300/35 text-sky-100 hover:bg-sky-400/25'
                              : 'bg-white/[0.03] border-white/10 text-slate-500 hover:text-white'
                          }`}
                          title={mod.enabled ? 'Wyłącz mod' : 'Włącz mod'}
                          aria-label={mod.enabled ? 'Wyłącz mod' : 'Włącz mod'}
                        >
                          <Power className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => onRemoveMod(mod.project_id)}
                          className="p-2 rounded-lg border border-white/10 bg-white/[0.03] text-slate-400 hover:text-red-300 hover:border-red-500/35 hover:bg-red-500/15 transition-colors cursor-pointer"
                          title="Usuń mod"
                          aria-label="Usuń mod"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )
            ) : loading ? (
              <div className="h-64 flex flex-col items-center justify-center gap-2.5 text-slate-400">
                <Loader2 className="w-6 h-6 animate-spin text-sky-300" />
                <span className="text-xs">Ładowanie projektów z Modrinth...</span>
              </div>
            ) : error ? (
              <div className="h-64 flex flex-col items-center justify-center gap-3 text-center px-4">
                <p className="text-sm text-sky-100">{error}</p>
                <button
                  type="button"
                  onClick={fetchMods}
                  className="px-4 py-2 rounded-xl bg-white/10 hover:bg-white/15 text-xs text-white font-medium cursor-pointer transition-colors"
                >
                  Spróbuj ponownie
                </button>
              </div>
            ) : hits.length === 0 ? (
              <div className="h-64 flex flex-col items-center justify-center text-slate-400 text-sm">
                Brak wyników dla podanych filtrów.
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3 pb-2">
                {hits.map((mod) => {
                  const isInstalled = installedIds.has(mod.project_id);
                  return (
                    <div
                      key={mod.project_id}
                      onClick={() => openDetails(mod)}
                      className="obsidian-sub rounded-xl p-4 flex flex-col gap-3 hover:border-sky-300/35 hover:bg-white/[0.055] transition-all duration-200 cursor-pointer group"
                    >
                      <div className="flex items-start gap-3">
                        <ModIcon url={mod.icon_url} title={mod.title} />
                        <div className="min-w-0 flex-1">
                          <h3 className="text-sm font-semibold text-white group-hover:text-sky-100 transition-colors truncate">
                            {mod.title}
                          </h3>
                          <p className="text-xs text-slate-400 truncate mt-0.5">
                            {mod.author}
                          </p>
                        </div>
                      </div>

                      <p className="text-xs text-slate-300/90 leading-relaxed line-clamp-2 flex-1">
                        {mod.description}
                      </p>

                      <div className="flex items-center justify-between gap-2 pt-2 border-t border-white/[0.07]">
                        <span className="text-[11px] text-slate-400 tabular-nums truncate">
                          {formatCount(mod.downloads)} pobrań · {formatCount(mod.follows)} obs.
                        </span>

                        {isInstalled ? (
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              onRemoveMod(mod.project_id);
                            }}
                            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white/10 hover:bg-red-500/20 text-sky-100 hover:text-red-200 text-xs font-medium transition-colors cursor-pointer whitespace-nowrap shrink-0"
                          >
                            <Check className="w-3.5 h-3.5" />
                            Dodano
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              quickInstall(mod);
                            }}
                            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap shrink-0"
                          >
                            <Download className="w-3.5 h-3.5" />
                            Dodaj
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </FloatingCard3D>
      </div>

      {/* Modrinth Project Details & Versions Modal */}
      {selectedMod && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75"
          onClick={() => setSelectedMod(null)}
          role="dialog"
          aria-modal="true"
        >
          <div
            className="obsidian-panel w-full max-w-2xl max-h-[85vh] rounded-2xl p-6 flex flex-col overflow-hidden relative"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={() => setSelectedMod(null)}
              className="absolute top-4 right-4 p-2 rounded-lg text-slate-400 hover:text-white hover:bg-white/10 cursor-pointer"
              aria-label="Zamknij szczegóły modu"
            >
              <X className="w-4 h-4" />
            </button>

            <div className="flex items-start gap-4 pr-8 pb-4 border-b border-white/10 shrink-0">
              <ModIcon url={selectedMod.icon_url} title={selectedMod.title} />
              <div className="min-w-0 flex-1">
                <h2
                  className="text-xl font-bold text-white truncate"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  {selectedMod.title}
                </h2>
                <p className="text-xs text-slate-400 mt-1 tabular-nums">
                  {selectedMod.author} · {formatCount(selectedMod.downloads)} pobrań ·{' '}
                  {selectedMod.license || 'Modrinth'}
                </p>
                <p className="text-sm text-slate-300 mt-2.5 leading-relaxed">
                  {selectedMod.description}
                </p>
              </div>
            </div>

            <div className="flex-1 overflow-y-auto py-4 space-y-2">
              <div className="flex items-center justify-between mb-2">
                <h3 className="text-xs font-semibold text-slate-300">Dostępne wersje plików</h3>
                <a
                  href={`https://modrinth.com/${selectedMod.project_type}/${selectedMod.slug}`}
                  target="_blank"
                  rel="noreferrer"
                  className="text-xs text-sky-200 hover:text-sky-100 flex items-center gap-1"
                >
                  Otwórz na Modrinth
                  <ExternalLink className="w-3 h-3" />
                </a>
              </div>

              {versionsLoading ? (
                <div className="py-10 flex items-center justify-center gap-2 text-xs text-slate-400">
                  <Loader2 className="w-4 h-4 animate-spin text-sky-300" />
                  Pobieranie wersji z Modrinth...
                </div>
              ) : modVersions.length === 0 ? (
                <div className="py-8 text-center text-xs text-slate-500">
                  Nie znaleziono pasujących wersji dla wybranych filtrów.
                </div>
              ) : (
                modVersions.map((ver) => {
                  const file = ver.files.find((f) => f.primary) || ver.files[0];
                  return (
                    <div
                      key={ver.id}
                      className="obsidian-sub rounded-xl px-4 py-3 flex items-center justify-between gap-3"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="text-sm font-medium text-white truncate">
                          {ver.name || ver.version_number}
                        </div>
                        <div className="text-xs text-slate-400 tabular-nums mt-0.5 truncate">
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
                            className="px-3 py-1.5 rounded-lg bg-white/[0.06] hover:bg-white/[0.12] border border-white/10 text-xs text-slate-200 transition-colors whitespace-nowrap"
                          >
                            .jar
                          </a>
                        )}
                        <button
                          type="button"
                          onClick={() => installSpecificVersion(selectedMod, ver)}
                          className="px-3 py-1.5 rounded-lg bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap"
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
