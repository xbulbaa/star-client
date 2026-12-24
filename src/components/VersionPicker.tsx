import { useEffect, useMemo, useState } from 'react';
import { createPortal } from 'react-dom';
import { Search, ChevronDown, Check, X, Sparkles, Box, Layers, Wrench } from 'lucide-react';
import type { LoaderType } from '../types/launcher';

export interface JavaVersionEntry {
  id: string;
  type: 'release' | 'snapshot';
  releaseTime: string;
}

export const POPULAR_VERSIONS = [
  '1.21.4',
  '1.21.1',
  '1.20.4',
  '1.20.1',
  '1.19.4',
  '1.19.2',
  '1.18.2',
  '1.16.5',
  '1.12.2',
  '1.8.9',
];

export const FALLBACK_VERSIONS: JavaVersionEntry[] = [
  { id: '1.21.5', type: 'release', releaseTime: '2025-03-25T12:00:00+00:00' },
  { id: '1.21.4', type: 'release', releaseTime: '2024-12-03T10:12:57+00:00' },
  { id: '1.21.3', type: 'release', releaseTime: '2024-10-23T13:19:16+00:00' },
  { id: '1.21.1', type: 'release', releaseTime: '2024-08-08T12:24:45+00:00' },
  { id: '1.20.6', type: 'release', releaseTime: '2024-04-29T13:16:00+00:00' },
  { id: '1.20.4', type: 'release', releaseTime: '2023-12-07T12:56:20+00:00' },
  { id: '1.20.1', type: 'release', releaseTime: '2023-06-12T13:25:51+00:00' },
  { id: '1.19.4', type: 'release', releaseTime: '2023-03-14T12:56:18+00:00' },
  { id: '1.19.2', type: 'release', releaseTime: '2022-08-05T11:57:05+00:00' },
  { id: '1.18.2', type: 'release', releaseTime: '2022-02-28T10:42:45+00:00' },
  { id: '1.16.5', type: 'release', releaseTime: '2021-01-14T16:05:32+00:00' },
  { id: '1.12.2', type: 'release', releaseTime: '2017-09-18T08:39:46+00:00' },
  { id: '1.8.9', type: 'release', releaseTime: '2015-12-03T09:24:39+00:00' },
];

export const LOADER_CARDS: Array<{
  id: LoaderType;
  label: string;
  note: string;
  autoInstall: boolean;
}> = [
  { id: 'vanilla', label: 'Vanilla', note: 'Czysta gra', autoInstall: true },
  { id: 'fabric', label: 'Fabric', note: 'Auto-instalacja', autoInstall: true },
  { id: 'quilt', label: 'Quilt', note: 'Auto-instalacja', autoInstall: true },
  { id: 'neoforge', label: 'NeoForge', note: 'Własny profil', autoInstall: false },
  { id: 'forge', label: 'Forge', note: 'Własny profil', autoInstall: false },
];

export function requiredJavaVersion(versionId: string): number {
  const m = versionId.match(/^1\.(\d+)(?:\.(\d+))?/);
  if (!m) {
    return 21;
  }
  const minor = Number(m[1]);
  const patch = Number(m[2] || 0);
  if (minor > 20 || (minor === 20 && patch >= 5)) return 21;
  if (minor >= 17) return 17;
  return 8;
}

export function formatDatePl(iso: string): string {
  try {
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return '';
    return d.toLocaleDateString('pl-PL', { month: 'short', year: 'numeric' });
  } catch {
    return '';
  }
}

interface VersionPickerProps {
  version: string;
  versionType?: 'release' | 'snapshot';
  loader: LoaderType;
  disabled?: boolean;
  compact?: boolean;
  onSelectVersion: (version: string, type: 'release' | 'snapshot') => void;
  onSelectLoader: (loader: LoaderType) => void;
}

export function VersionPicker({
  version,
  versionType = 'release',
  loader,
  disabled = false,
  compact = false,
  onSelectVersion,
  onSelectLoader,
}: VersionPickerProps) {
  const [modalOpen, setModalOpen] = useState(false);
  const [filterMode, setFilterMode] = useState<'popular' | 'releases' | 'snapshots'>('popular');
  const [query, setQuery] = useState('');
  const [versions, setVersions] = useState<JavaVersionEntry[]>(FALLBACK_VERSIONS);
  const [latestRelease, setLatestRelease] = useState<string>('1.21.4');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let cancelled = false;
    const includeSnapshots = filterMode === 'snapshots';
    setLoading(true);
    fetch(`/api/minecraft/versions${includeSnapshots ? '?snapshots=1' : ''}`)
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (cancelled || !data) return;
        if (typeof data.latest === 'string') setLatestRelease(data.latest);
        if (Array.isArray(data.versions) && data.versions.length > 0) {
          setVersions(data.versions);
        } else if (Array.isArray(data.releases) && data.releases.length > 0) {
          setVersions(
            data.releases.map((r: { id: string; releaseTime: string }) => ({
              id: r.id,
              type: 'release' as const,
              releaseTime: r.releaseTime,
            })),
          );
        }
      })
      .catch(() => {
        // fallback remains active
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [filterMode]);

  useEffect(() => {
    if (!modalOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setModalOpen(false);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [modalOpen]);

  const filteredVersions = useMemo(() => {
    const q = query.trim().toLowerCase();
    let base = versions;
    if (filterMode === 'popular') {
      const byId = new Map(versions.map((v) => [v.id, v]));
      base = POPULAR_VERSIONS.map(
        (id) => byId.get(id) ?? { id, type: 'release' as const, releaseTime: '' },
      );
      if (latestRelease && !POPULAR_VERSIONS.includes(latestRelease)) {
        const latestEntry = byId.get(latestRelease);
        if (latestEntry) base = [latestEntry, ...base];
      }
    } else if (filterMode === 'releases') {
      base = versions.filter((v) => v.type === 'release');
    } else {
      base = versions.filter((v) => v.type === 'snapshot');
    }
    if (!q) return base;
    return versions.filter((v) => v.id.toLowerCase().includes(q));
  }, [versions, filterMode, query, latestRelease]);

  const selectedEntry = versions.find((v) => v.id === version);
  const reqJava = requiredJavaVersion(version);
  const activeLoaderMeta = LOADER_CARDS.find((l) => l.id === loader) ?? LOADER_CARDS[0];

  const renderLoaderGrid = () => (
    <div className="space-y-1.5">
      <div className="text-[11px] font-medium text-slate-400">Loader</div>
      <div className="grid grid-cols-2 sm:grid-cols-5 gap-1.5">
        {LOADER_CARDS.map((item) => {
          const active = item.id === loader;
          return (
            <button
              key={item.id}
              type="button"
              disabled={disabled}
              onClick={() => onSelectLoader(item.id)}
              className={`px-2.5 py-2 rounded-xl border text-left transition-colors cursor-pointer disabled:opacity-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300 ${
                active
                  ? 'bg-sky-400/18 border-sky-300/60 text-white shadow-[0_4px_16px_rgba(56,189,248,0.14)]'
                  : 'bg-white/[0.03] border-sky-200/[0.09] text-slate-300 hover:bg-white/[0.07] hover:border-sky-200/24'
              }`}
            >
              <div className="flex items-center justify-between gap-1">
                <span className="text-xs font-semibold truncate">{item.label}</span>
                {item.id === 'vanilla' ? (
                  <Box className="w-3 h-3 text-slate-400 shrink-0" />
                ) : item.autoInstall ? (
                  <Layers className="w-3 h-3 text-sky-300 shrink-0" />
                ) : (
                  <Wrench className="w-3 h-3 text-slate-400 shrink-0" />
                )}
              </div>
              <div className="text-[10px] text-slate-400 truncate mt-0.5">{item.note}</div>
            </button>
          );
        })}
      </div>

      {!activeLoaderMeta.autoInstall && (
        <p className="text-[11px] text-slate-400 leading-snug">
          Auto-instalacja: <span className="text-sky-200">Vanilla, Fabric, Quilt</span>. Dla{' '}
          <span className="text-slate-200">{activeLoaderMeta.label}</span> wymagany jest lokalny
          profil w katalogu gry.
        </p>
      )}
    </div>
  );

  return (
    <div className={compact ? '' : 'space-y-3'}>
      {/* Main Selected Version Row */}
      {compact ? (
        <button
          type="button"
          disabled={disabled}
          onClick={() => setModalOpen(true)}
          className="w-full h-12 px-4 rounded-xl bg-white/[0.035] hover:bg-white/[0.07] border border-sky-200/12 hover:border-sky-300/35 flex items-center justify-between gap-3 transition-colors cursor-pointer disabled:opacity-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300"
        >
          <div className="flex items-center gap-2.5 min-w-0 text-left">
            <Sparkles className="w-4 h-4 text-sky-300 shrink-0" />
            <span className="text-sm font-semibold text-white font-mono tabular-nums shrink-0">
              {version}
            </span>
            <span className="text-xs text-slate-400 truncate tabular-nums">
              {activeLoaderMeta.label}
              <span aria-hidden="true"> · </span>
              Java {reqJava}
              {versionType === 'snapshot' ? ' · Snapshot' : ''}
            </span>
          </div>
          <span className="inline-flex items-center gap-1 text-xs font-medium text-sky-200 whitespace-nowrap shrink-0">
            Zmień wersję
            <ChevronDown className="w-3.5 h-3.5 text-sky-300" />
          </span>
        </button>
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-2.5">
            <div className="min-w-0">
              <div className="text-[11px] font-medium text-slate-400">Wersja Java Edition</div>
              <div className="flex flex-wrap items-baseline gap-x-2 gap-y-0.5 mt-0.5">
                <span
                  className="text-xl xl:text-2xl font-bold text-white font-mono tracking-tight tabular-nums"
                  style={{ fontFamily: 'var(--font-mono)' }}
                >
                  {version}
                </span>
                <span className="text-xs text-slate-400 tabular-nums">
                  {versionType === 'snapshot'
                    ? 'Snapshot'
                    : version === latestRelease
                      ? 'Najnowsze wydanie'
                      : 'Wydanie'}
                  <span aria-hidden="true"> · </span>
                  Java {reqJava}
                  {selectedEntry?.releaseTime ? (
                    <>
                      <span aria-hidden="true"> · </span>
                      {formatDatePl(selectedEntry.releaseTime)}
                    </>
                  ) : null}
                </span>
              </div>
            </div>

            <button
              type="button"
              disabled={disabled}
              onClick={() => setModalOpen(true)}
              className="inline-flex items-center justify-center gap-2 h-9 px-3.5 rounded-xl bg-sky-400/14 hover:bg-sky-400/24 border border-sky-300/40 text-xs font-semibold text-sky-100 transition-colors cursor-pointer disabled:opacity-50 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300"
            >
              <Sparkles className="w-3.5 h-3.5 text-sky-300" />
              Zmień wersję
              <ChevronDown className="w-3.5 h-3.5 text-sky-300" />
            </button>
          </div>
          {renderLoaderGrid()}
        </>
      )}

      {/* Searchable Floating Version Picker Modal */}
      {modalOpen &&
        typeof document !== 'undefined' &&
        createPortal(
          <div
            className="fixed inset-0 z-[120] flex items-center justify-center p-4 bg-black/80"
            role="dialog"
            aria-modal="true"
            aria-label="Wybór wersji Minecraft: Java Edition"
            onClick={() => setModalOpen(false)}
          >
            <div
              className="obsidian-panel w-full max-w-xl max-h-[84vh] rounded-2xl flex flex-col overflow-hidden"
              onClick={(e) => e.stopPropagation()}
            >
              {/* Header */}
              <div className="px-6 pt-5 pb-4 border-b border-sky-200/12 flex items-center justify-between gap-3 shrink-0">
                <div>
                  <h2
                    className="text-lg font-bold text-white"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    Wersja i loader
                  </h2>
                  <p className="text-xs text-slate-400 mt-0.5 tabular-nums">
                    Oficjalna lista wydań Mojang · najnowsza: {latestRelease}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="w-9 h-9 inline-flex items-center justify-center rounded-xl text-slate-300 hover:text-white hover:bg-white/10 transition-colors cursor-pointer shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300"
                  aria-label="Zamknij wybór wersji"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {/* Loader Grid inside modal when compact */}
              {compact && (
                <div className="px-6 pt-4 pb-1 shrink-0">{renderLoaderGrid()}</div>
              )}

              {/* Search & Filter Controls */}
              <div className="px-6 pt-4 pb-3 space-y-3 shrink-0">
                <div className="relative">
                  <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={query}
                    onChange={(e) => setQuery(e.target.value)}
                    placeholder="Szukaj wersji np. 1.21.4, 1.20.1, 1.8.9..."
                    autoFocus
                    className="w-full pl-10 pr-4 py-2.5 rounded-xl bg-black/50 border border-sky-200/15 text-sm text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/65"
                  />
                </div>

                <div className="flex items-center gap-1 p-1 rounded-xl bg-white/[0.04] border border-sky-200/[0.08]">
                  {(
                    [
                      { id: 'popular', label: 'Popularne' },
                      { id: 'releases', label: 'Wydania' },
                      { id: 'snapshots', label: 'Snapshoty' },
                    ] as const
                  ).map((tab) => (
                    <button
                      key={tab.id}
                      type="button"
                      onClick={() => setFilterMode(tab.id)}
                      className={`flex-1 px-3 py-2 rounded-lg text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                        filterMode === tab.id
                          ? 'bg-sky-400/20 text-sky-100'
                          : 'text-slate-400 hover:text-white'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Scrollable Version List */}
              <div className="flex-1 min-h-0 overflow-y-auto px-6 pb-6 space-y-1.5 overscroll-contain">
                {loading && filteredVersions.length === 0 ? (
                  <div className="py-10 text-center text-xs text-slate-400">
                    Ładowanie wersji z serwerów Mojang...
                  </div>
                ) : filteredVersions.length === 0 ? (
                  <div className="py-10 text-center text-xs text-slate-400">
                    Brak wersji pasujących do „{query}”.
                  </div>
                ) : (
                  filteredVersions.map((entry) => {
                    const isSelected = entry.id === version;
                    const javaReq = requiredJavaVersion(entry.id);
                    const dateLabel = formatDatePl(entry.releaseTime);
                    return (
                      <button
                        key={entry.id}
                        type="button"
                        onClick={() => {
                          onSelectVersion(entry.id, entry.type);
                          setModalOpen(false);
                          setQuery('');
                        }}
                        className={`w-full px-4 py-2.5 rounded-xl border flex items-center justify-between gap-3 transition-colors cursor-pointer ${
                          isSelected
                            ? 'bg-sky-400/16 border-sky-300/60 text-white'
                            : 'bg-white/[0.025] border-sky-200/[0.08] text-slate-200 hover:bg-white/[0.07] hover:border-sky-200/22'
                        }`}
                      >
                        <div className="flex items-center gap-3 min-w-0">
                          <span className="font-mono text-sm font-semibold text-white shrink-0 tabular-nums">
                            {entry.id}
                          </span>
                          <span className="text-xs text-slate-400 truncate">
                            {entry.id === latestRelease
                              ? 'Najnowsza'
                              : entry.type === 'snapshot'
                                ? 'Snapshot'
                                : 'Wydanie'}
                            {dateLabel ? ` · ${dateLabel}` : ''}
                          </span>
                        </div>

                        <div className="flex items-center gap-2.5 shrink-0">
                          <span className="text-xs font-mono text-sky-200/85 tabular-nums">
                            Java {javaReq}
                          </span>
                          {isSelected && <Check className="w-4 h-4 text-sky-300" />}
                        </div>
                      </button>
                    );
                  })
                )}
              </div>
            </div>
          </div>,
          document.body,
        )}
    </div>
  );
}
