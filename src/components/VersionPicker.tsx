import { useEffect, useMemo, useState } from 'react';
import { createPortal } from 'react-dom';
import { Search, ChevronDown, Check, X, Sparkles } from 'lucide-react';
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

  const renderLoaderStrip = () => (
    <div className="space-y-2">
      <div className="flex items-center gap-1 overflow-x-auto border-b border-white/[0.08]">
        {LOADER_CARDS.map((item) => {
          const active = item.id === loader;
          return (
            <button
              key={item.id}
              type="button"
              disabled={disabled}
              onClick={() => onSelectLoader(item.id)}
              className={`relative px-3 pb-2.5 pt-1 text-xs font-medium transition-colors cursor-pointer disabled:opacity-45 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:text-white ${
                active ? 'text-[#faf8ff]' : 'text-[#8e82a6] hover:text-[#dfd7f0]'
              }`}
            >
              {item.label}
              <span
                aria-hidden="true"
                className={`absolute inset-x-1.5 bottom-0 h-[2px] rounded-t-full bg-[#c4b5fd] shadow-[0_0_10px_rgba(196,181,253,0.75)] transition-all duration-200 ${
                  active ? 'opacity-100 scale-x-100' : 'opacity-0 scale-x-50'
                }`}
              />
            </button>
          );
        })}
      </div>

      {!activeLoaderMeta.autoInstall && (
        <p className="text-[11px] text-[#8d81a4] leading-snug">
          Auto-instalacja działa dla <span className="text-[#d8cbff]">Vanilla, Fabric, Quilt</span>.{' '}
          <span className="text-[#e6dff5]">{activeLoaderMeta.label}</span> wymaga lokalnego profilu w katalogu gry.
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
          className="h-9 px-3.5 rounded-xl bg-white/[0.045] border border-white/[0.12] hover:border-[#c4b5fd]/55 hover:bg-white/[0.09] inline-flex items-center gap-2 text-xs font-medium text-[#f3effc] transition-all cursor-pointer disabled:opacity-50 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#c4b5fd]"
        >
          <span>Zmień wersję</span>
          <ChevronDown className="w-3.5 h-3.5 text-[#d8cbff]" />
        </button>
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-2.5">
            <div className="min-w-0">
              <div className="text-[11px] font-medium text-[#9c90b5]">Wersja Java Edition</div>
              <div className="flex flex-wrap items-baseline gap-x-2 gap-y-0.5 mt-0.5">
                <span
                  className="text-xl xl:text-2xl font-bold text-[#f8f5ff] font-mono tracking-tight tabular-nums"
                  style={{ fontFamily: 'var(--font-mono)' }}
                >
                  {version}
                </span>
                <span className="text-xs text-[#9c90b5] tabular-nums">
                  {versionType === 'snapshot'
                    ? 'Snapshot'
                    : version === latestRelease
                      ? 'Najnowsza'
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
              className="inline-flex items-center justify-center gap-2 h-9 px-3.5 rounded-xl bg-[#a875f5]/14 hover:bg-[#a875f5]/22 border border-[#c59bf0]/35 text-xs font-semibold text-[#f3eaff] transition-colors cursor-pointer disabled:opacity-50 whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#c59bf0]"
            >
              <Sparkles className="w-3.5 h-3.5 text-[#c59bf0]" />
              Zmień wersję
              <ChevronDown className="w-3.5 h-3.5 text-[#c59bf0]" />
            </button>
          </div>
          {renderLoaderStrip()}
        </>
      )}

      {/* Minimalist Frosted Version & Loader Modal */}
      {modalOpen &&
        typeof document !== 'undefined' &&
        createPortal(
          <div
            className="fixed inset-0 z-[120] flex items-center justify-center p-4 bg-[#05030a]/74 backdrop-blur-md"
            role="dialog"
            aria-modal="true"
            aria-label="Wybór wersji Minecraft: Java Edition"
            onClick={() => setModalOpen(false)}
          >
            <div
              className="soft-view-in obsidian-panel w-full max-w-lg max-h-[82vh] rounded-2xl flex flex-col overflow-hidden"
              onClick={(e) => e.stopPropagation()}
            >
              {/* Single-row minimal header */}
              <div className="px-6 py-4 border-b border-white/[0.07] flex items-center justify-between gap-3 shrink-0">
                <div className="min-w-0">
                  <h2
                    className="text-[17px] font-semibold text-[#faf8ff] leading-tight"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    Wersja i loader
                  </h2>
                  <p className="text-[11px] font-mono text-[#9488ab] mt-0.5 tabular-nums truncate">
                    {version} · {activeLoaderMeta.label} · Java {reqJava}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="w-8 h-8 inline-flex items-center justify-center rounded-full text-[#b4a7cd] hover:text-white hover:bg-white/[0.08] transition-colors cursor-pointer shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#c4b5fd]"
                  aria-label="Zamknij wybór wersji"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {/* Flat underline loader tabs */}
              {compact && (
                <div className="px-6 pt-4 shrink-0">{renderLoaderStrip()}</div>
              )}

              {/* Combined hairline search + filter row */}
              <div className="px-6 pt-4 pb-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3 shrink-0">
                <div className="relative flex-1">
                  <Search className="w-3.5 h-3.5 text-[#7d7196] absolute left-0 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={query}
                    onChange={(e) => setQuery(e.target.value)}
                    placeholder="Szukaj np. 1.21.4, 1.8.9..."
                    autoFocus
                    className="w-full pl-5 pr-2 py-1.5 bg-transparent border-0 border-b border-white/[0.12] text-xs text-[#f7f5fa] placeholder:text-[#6f6387] focus:outline-none focus:border-[#c4b5fd] transition-colors"
                  />
                </div>

                <div className="flex items-center gap-3.5 text-[11px] shrink-0">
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
                      className={`pb-0.5 border-b transition-colors cursor-pointer whitespace-nowrap ${
                        filterMode === tab.id
                          ? 'text-white border-[#c4b5fd] font-medium'
                          : 'text-[#8d82a3] border-transparent hover:text-[#dfd7f0]'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Borderless hairline version list */}
              <div className="flex-1 min-h-0 overflow-y-auto px-4 pb-4 divide-y divide-white/[0.045] overscroll-contain">
                {loading && filteredVersions.length === 0 ? (
                  <div className="py-12 text-center text-xs text-[#9c90b5]">
                    Ładowanie listy wydań...
                  </div>
                ) : filteredVersions.length === 0 ? (
                  <div className="py-12 text-center text-xs text-[#9c90b5]">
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
                        className={`w-full px-3 py-2.5 flex items-center justify-between gap-3 rounded-lg transition-colors cursor-pointer text-left ${
                          isSelected
                            ? 'bg-[#a875f5]/[0.16] text-white'
                            : 'text-[#e3dcf2] hover:bg-white/[0.045]'
                        }`}
                      >
                        <div className="flex items-center gap-3 min-w-0">
                          <span className="font-mono text-[13px] font-semibold tabular-nums shrink-0">
                            {entry.id}
                          </span>
                          <span className="text-[11px] text-[#85799c] truncate">
                            {entry.id === latestRelease
                              ? 'Najnowsza'
                              : entry.type === 'snapshot'
                                ? 'Snapshot'
                                : dateLabel || 'Wydanie'}
                          </span>
                        </div>

                        <div className="flex items-center gap-2.5 shrink-0">
                          <span className="text-[11px] font-mono text-[#a698bf] tabular-nums">
                            J{javaReq}
                          </span>
                          {isSelected && <Check className="w-3.5 h-3.5 text-[#c4b5fd]" />}
                        </div>
                      </button>
                    );
                  })
                )}
              </div>

              {/* Quiet minimal footer */}
              <div className="px-6 py-3 border-t border-white/[0.07] bg-[#090611]/55 flex items-center justify-between text-[11px] text-[#7f7396] shrink-0">
                <span className="tabular-nums">Najnowsza Mojang: {latestRelease}</span>
                <span className="font-mono tabular-nums">{filteredVersions.length} poz.</span>
              </div>
            </div>
          </div>,
          document.body,
        )}
    </div>
  );
}
