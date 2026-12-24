import { useEffect, useMemo, useState } from 'react';
import { createPortal } from 'react-dom';
import { X, Plus, Check, Search, Save } from 'lucide-react';
import type {
  GameProfile,
  LoaderType,
  ProfileAccentId,
  ProfileIconId,
} from '../types/launcher';
import {
  FALLBACK_VERSIONS,
  LOADER_CARDS,
  POPULAR_VERSIONS,
  formatDatePl,
  requiredJavaVersion,
  type JavaVersionEntry,
} from './VersionPicker';
import {
  PROFILE_ACCENTS,
  PROFILE_ICONS,
  getDefaultProfileStyle,
  getProfileAccent,
  getProfileIcon,
} from '../utils/profileStyles';

interface CreateProfileModalProps {
  isOpen: boolean;
  editingProfile?: GameProfile | null;
  globalRamGb: number;
  onClose: () => void;
  onSave: (profile: GameProfile, isEdit: boolean) => void;
}

export function CreateProfileModal({
  isOpen,
  editingProfile = null,
  globalRamGb,
  onClose,
  onSave,
}: CreateProfileModalProps) {
  const isEdit = Boolean(editingProfile);

  const [name, setName] = useState('');
  const [version, setVersion] = useState('1.21.4');
  const [versionType, setVersionType] = useState<'release' | 'snapshot'>('release');
  const [loader, setLoader] = useState<LoaderType>('fabric');
  const [icon, setIcon] = useState<ProfileIconId>('sparkles');
  const [accent, setAccent] = useState<ProfileAccentId>('sky');
  const [useCustomRam, setUseCustomRam] = useState(false);
  const [ramGb, setRamGb] = useState(globalRamGb);

  const [versionFilter, setVersionFilter] = useState<'popular' | 'releases' | 'snapshots'>('popular');
  const [versionQuery, setVersionQuery] = useState('');
  const [availableVersions, setAvailableVersions] = useState<JavaVersionEntry[]>(FALLBACK_VERSIONS);
  const [latestRelease, setLatestRelease] = useState('1.21.4');
  const [loadingVersions, setLoadingVersions] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Sync form state whenever opened or switching between create / edit
  useEffect(() => {
    if (!isOpen) return;
    if (editingProfile) {
      const defaults = getDefaultProfileStyle(editingProfile.id, editingProfile.loader);
      setName(editingProfile.name);
      setVersion(editingProfile.version);
      setVersionType(editingProfile.versionType ?? 'release');
      setLoader(editingProfile.loader);
      setIcon(editingProfile.icon ?? defaults.icon);
      setAccent(editingProfile.accent ?? defaults.accent);
      setUseCustomRam(typeof editingProfile.ramGb === 'number');
      setRamGb(editingProfile.ramGb ?? globalRamGb);
      setVersionFilter(editingProfile.versionType === 'snapshot' ? 'snapshots' : 'popular');
    } else {
      setName('');
      setVersion('1.21.4');
      setVersionType('release');
      setLoader('fabric');
      setIcon('sparkles');
      setAccent('sky');
      setUseCustomRam(false);
      setRamGb(globalRamGb);
      setVersionFilter('popular');
    }
    setVersionQuery('');
    setError(null);
  }, [isOpen, editingProfile, globalRamGb]);

  useEffect(() => {
    if (!isOpen) return;
    let cancelled = false;
    setLoadingVersions(true);
    fetch(`/api/minecraft/versions${versionFilter === 'snapshots' ? '?snapshots=1' : ''}`)
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (cancelled || !data) return;
        if (typeof data.latest === 'string') setLatestRelease(data.latest);
        if (Array.isArray(data.versions) && data.versions.length > 0) {
          setAvailableVersions(
            data.versions.map((v: { id: string; type?: string; releaseTime?: string }) => ({
              id: v.id,
              type: v.type === 'snapshot' ? 'snapshot' : 'release',
              releaseTime: v.releaseTime ?? '',
            })),
          );
        }
      })
      .catch(() => {
        // fallback list remains usable
      })
      .finally(() => {
        if (!cancelled) setLoadingVersions(false);
      });
    return () => {
      cancelled = true;
    };
  }, [isOpen, versionFilter]);

  useEffect(() => {
    if (!isOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [isOpen, onClose]);

  const filteredVersions = useMemo(() => {
    const q = versionQuery.trim().toLowerCase();
    let base = availableVersions;
    if (versionFilter === 'popular') {
      const byId = new Map(availableVersions.map((v) => [v.id, v]));
      base = POPULAR_VERSIONS.map(
        (id) => byId.get(id) ?? { id, type: 'release' as const, releaseTime: '' },
      );
      if (latestRelease && !POPULAR_VERSIONS.includes(latestRelease)) {
        const latest = byId.get(latestRelease);
        if (latest) base = [latest, ...base];
      }
    } else if (versionFilter === 'releases') {
      base = availableVersions.filter((v) => v.type === 'release');
    } else {
      base = availableVersions.filter((v) => v.type === 'snapshot');
    }
    if (!q) return base;
    return availableVersions.filter((v) => v.id.toLowerCase().includes(q));
  }, [availableVersions, versionFilter, versionQuery, latestRelease]);

  if (!isOpen || typeof document === 'undefined') return null;

  const accentMeta = getProfileAccent(accent);
  const PreviewIcon = getProfileIcon(icon);
  const effectiveRam = useCustomRam ? ramGb : globalRamGb;
  const reqJava = requiredJavaVersion(version);
  const displayName = name.trim() || 'Nowa instancja';
  const isBuiltInEdit = Boolean(editingProfile && !editingProfile.isCustom && !editingProfile.id.startsWith('custom-'));

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanName = name.trim();
    if (!cleanName) {
      setError('Wpisz nazwę profilu.');
      return;
    }
    if (cleanName.length < 2) {
      setError('Nazwa profilu musi mieć minimum 2 znaki.');
      return;
    }

    const profile: GameProfile = editingProfile
      ? {
          ...editingProfile,
          name: cleanName.slice(0, 32),
          version,
          versionType,
          loader,
          icon,
          accent,
          ramGb: useCustomRam ? ramGb : undefined,
        }
      : {
          id: `custom-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
          name: cleanName.slice(0, 32),
          version,
          versionType,
          loader,
          icon,
          accent,
          ramGb: useCustomRam ? ramGb : undefined,
          lastPlayed: 'Nowy',
          isCustom: true,
        };

    onSave(profile, isEdit);
    onClose();
  };

  return createPortal(
    <div
      className="fixed inset-0 z-[120] flex items-center justify-center p-4 bg-black/82"
      role="dialog"
      aria-modal="true"
      aria-labelledby="profile-modal-title"
      onClick={onClose}
    >
      <div
        className="obsidian-panel w-full max-w-2xl max-h-[90vh] rounded-2xl flex flex-col overflow-hidden relative"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Top Accent Glow */}
        <div
          className="absolute inset-x-0 top-0 h-36 pointer-events-none"
          style={{ background: accentMeta.glowStyle }}
          aria-hidden="true"
        />

        {/* Header */}
        <div className="relative px-6 pt-5 pb-4 border-b border-sky-200/12 flex items-center justify-between gap-4 shrink-0">
          <div>
            <h2
              id="profile-modal-title"
              className="text-xl font-bold text-white"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              {isEdit ? 'Edytuj profil' : 'Nowy profil'}
            </h2>
            <p className="text-xs text-slate-400 mt-0.5">
              {isEdit
                ? 'Dostosuj nazwę, ikonę, wersję Java Edition, loader oraz pamięć RAM.'
                : 'Skonfiguruj osobną instancję Minecraft: Java Edition.'}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="w-9 h-9 inline-flex items-center justify-center rounded-xl text-slate-300 hover:text-white hover:bg-white/10 transition-colors cursor-pointer shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300"
            aria-label="Zamknij okno profilu"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="relative flex-1 min-h-0 flex flex-col overflow-hidden">
          <div className="flex-1 min-h-0 overflow-y-auto px-6 py-5 space-y-6 overscroll-contain">
            {/* Live Preview Banner */}
            <div className="flex items-center gap-4 pb-5 border-b border-sky-200/10">
              <div
                className={`w-14 h-14 rounded-2xl border flex items-center justify-center shrink-0 transition-colors ${accentMeta.tileClass}`}
              >
                <PreviewIcon className={`w-6 h-6 ${accentMeta.iconColorClass}`} />
              </div>
              <div className="min-w-0 flex-1">
                <div
                  className="text-2xl font-bold text-white truncate"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  {displayName}
                </div>
                <div className="text-xs text-slate-400 mt-0.5 tabular-nums flex flex-wrap items-center gap-x-2 gap-y-0.5">
                  <span className="font-mono text-slate-200">{version}</span>
                  <span aria-hidden="true">·</span>
                  <span className="capitalize">{loader}</span>
                  <span aria-hidden="true">·</span>
                  <span>Java {reqJava}</span>
                  <span aria-hidden="true">·</span>
                  <span>{effectiveRam} GB RAM</span>
                </div>
              </div>
            </div>

            {/* Name & Style Grid */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              <label className="block space-y-2 md:col-span-2">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-slate-300">Nazwa profilu</span>
                  <span className="font-mono text-slate-500 tabular-nums">{name.length}/32</span>
                </div>
                <input
                  type="text"
                  value={name}
                  disabled={isBuiltInEdit}
                  onChange={(e) => {
                    setName(e.target.value);
                    if (error) setError(null);
                  }}
                  placeholder="np. Survival 1.21, PvP 1.8.9, Modpack..."
                  maxLength={32}
                  autoFocus={!isBuiltInEdit}
                  className="w-full px-4 py-2.5 rounded-xl bg-black/50 border border-sky-200/15 text-sm text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/65 disabled:opacity-60"
                />
                {isBuiltInEdit && (
                  <p className="text-[11px] text-slate-500">
                    Nazwa wbudowanego profilu jest stała. Możesz zmienić jego ikonę, kolor, wersję, loader oraz RAM lub zduplikować go jako własny.
                  </p>
                )}
              </label>

              {/* Icon Selector */}
              <div className="space-y-2">
                <span className="text-xs font-medium text-slate-300 block">Ikona</span>
                <div className="grid grid-cols-6 gap-2">
                  {PROFILE_ICONS.map((item) => {
                    const ItemIcon = item.Icon;
                    const active = item.id === icon;
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => setIcon(item.id)}
                        title={item.label}
                        aria-label={item.label}
                        className={`h-10 rounded-xl border flex items-center justify-center transition-colors cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300 ${
                          active
                            ? `${accentMeta.tileClass} ${accentMeta.iconColorClass}`
                            : 'bg-white/[0.03] border-sky-200/10 text-slate-400 hover:text-white hover:bg-white/[0.07]'
                        }`}
                      >
                        <ItemIcon className="w-4 h-4" />
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Accent Swatch Selector */}
              <div className="space-y-2">
                <span className="text-xs font-medium text-slate-300 block">Kolor akcentu</span>
                <div className="grid grid-cols-6 gap-2">
                  {PROFILE_ACCENTS.map((sw) => {
                    const active = sw.id === accent;
                    return (
                      <button
                        key={sw.id}
                        type="button"
                        onClick={() => setAccent(sw.id)}
                        title={sw.label}
                        aria-label={sw.label}
                        className={`h-10 rounded-xl border flex items-center justify-center transition-colors cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300 ${
                          active
                            ? 'bg-white/[0.09] border-white/55'
                            : 'bg-white/[0.03] border-sky-200/10 hover:bg-white/[0.07]'
                        }`}
                      >
                        <span className={`w-4 h-4 rounded-full ${sw.swatchClass}`} />
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>

            {/* Loader Picker */}
            <div className="space-y-2">
              <span className="text-xs font-medium text-slate-300 block">Loader</span>
              <div className="grid grid-cols-2 sm:grid-cols-5 gap-2">
                {LOADER_CARDS.map((item) => {
                  const active = item.id === loader;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setLoader(item.id)}
                      className={`px-3 py-2 rounded-xl border text-left transition-colors cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300 ${
                        active
                          ? 'bg-sky-400/18 border-sky-300/60 text-white'
                          : 'bg-white/[0.03] border-sky-200/10 text-slate-300 hover:bg-white/[0.07]'
                      }`}
                    >
                      <div className="text-xs font-semibold truncate">{item.label}</div>
                      <div className="text-[11px] text-slate-400 truncate mt-0.5">{item.note}</div>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Searchable Version List */}
            <div className="space-y-2.5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-xs font-medium text-slate-300">
                  Wersja Java Edition
                </span>
                <span className="text-xs text-slate-400 font-mono tabular-nums">
                  Wybrana: {version} · Java {reqJava}
                </span>
              </div>

              <div className="flex flex-col sm:flex-row gap-2">
                <div className="relative flex-1">
                  <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={versionQuery}
                    onChange={(e) => setVersionQuery(e.target.value)}
                    placeholder="Szukaj np. 1.21.4, 1.20.1, 1.8.9..."
                    className="w-full pl-9 pr-3 py-2 rounded-xl bg-black/50 border border-sky-200/15 text-xs text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/65"
                  />
                </div>
                <div className="flex items-center gap-1 p-1 rounded-xl bg-white/[0.04] border border-sky-200/[0.08] shrink-0">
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
                      onClick={() => setVersionFilter(tab.id)}
                      className={`px-2.5 py-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                        versionFilter === tab.id
                          ? 'bg-sky-400/20 text-sky-100'
                          : 'text-slate-400 hover:text-white'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="max-h-44 overflow-y-auto pr-1 grid grid-cols-1 sm:grid-cols-2 gap-1.5 overscroll-contain">
                {loadingVersions && filteredVersions.length === 0 ? (
                  <div className="sm:col-span-2 py-6 text-center text-xs text-slate-400">
                    Ładowanie listy wydań Mojang...
                  </div>
                ) : filteredVersions.length === 0 ? (
                  <div className="sm:col-span-2 py-6 text-center text-xs text-slate-400">
                    Brak wersji pasujących do „{versionQuery}”.
                  </div>
                ) : (
                  filteredVersions.map((entry) => {
                    const active = entry.id === version;
                    const dateLabel = formatDatePl(entry.releaseTime);
                    return (
                      <button
                        key={entry.id}
                        type="button"
                        onClick={() => {
                          setVersion(entry.id);
                          setVersionType(entry.type);
                        }}
                        className={`px-3 py-2 rounded-xl border flex items-center justify-between gap-2 transition-colors cursor-pointer text-left ${
                          active
                            ? 'bg-sky-400/18 border-sky-300/60 text-white'
                            : 'bg-white/[0.025] border-sky-200/[0.08] text-slate-200 hover:bg-white/[0.07]'
                        }`}
                      >
                        <div className="min-w-0">
                          <div className="font-mono text-xs font-semibold tabular-nums">
                            {entry.id}
                          </div>
                          <div className="text-[11px] text-slate-400 truncate">
                            {entry.type === 'snapshot' ? 'Snapshot' : 'Wydanie'}
                            {dateLabel ? ` · ${dateLabel}` : ''}
                          </div>
                        </div>
                        <div className="flex items-center gap-1.5 shrink-0">
                          <span className="text-[11px] font-mono text-sky-200/80 tabular-nums">
                            J{requiredJavaVersion(entry.id)}
                          </span>
                          {active && <Check className="w-3.5 h-3.5 text-sky-300" />}
                        </div>
                      </button>
                    );
                  })
                )}
              </div>
            </div>

            {/* Per-profile RAM Override */}
            <div className="space-y-3 pt-4 border-t border-sky-200/10">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <div className="text-xs font-medium text-slate-300">Pamięć RAM dla profilu</div>
                  <div className="text-[11px] text-slate-500 mt-0.5 tabular-nums">
                    {useCustomRam
                      ? `Niestandardowo: ${ramGb} GB tylko dla tego profilu`
                      : `Używa ustawienia globalnego (${globalRamGb} GB)`}
                  </div>
                </div>
                <div className="flex items-center gap-1 p-1 rounded-xl bg-white/[0.04] border border-sky-200/[0.08]">
                  <button
                    type="button"
                    onClick={() => setUseCustomRam(false)}
                    className={`px-3 py-1 rounded-lg text-xs font-medium cursor-pointer transition-colors ${
                      !useCustomRam ? 'bg-sky-400/20 text-sky-100' : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    Globalna
                  </button>
                  <button
                    type="button"
                    onClick={() => setUseCustomRam(true)}
                    className={`px-3 py-1 rounded-lg text-xs font-medium cursor-pointer transition-colors ${
                      useCustomRam ? 'bg-sky-400/20 text-sky-100' : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    Własna
                  </button>
                </div>
              </div>

              {useCustomRam && (
                <div className="flex items-center gap-4">
                  <input
                    type="range"
                    min={2}
                    max={16}
                    step={1}
                    value={ramGb}
                    onChange={(e) => setRamGb(Number(e.target.value))}
                    className="cosmic-slider flex-1"
                    aria-label="Przydział pamięci RAM dla profilu"
                  />
                  <span className="font-mono text-sm font-semibold text-sky-200 w-14 text-right tabular-nums">
                    {ramGb} GB
                  </span>
                </div>
              )}
            </div>

            {error && (
              <div className="text-xs text-red-100 bg-red-950/50 border border-red-500/35 rounded-xl px-4 py-2.5">
                {error}
              </div>
            )}
          </div>

          {/* Sticky Footer */}
          <div className="px-6 py-4 border-t border-sky-200/12 bg-black/25 flex items-center justify-end gap-2.5 shrink-0">
            <button
              type="button"
              onClick={onClose}
              className="h-10 px-4 rounded-xl bg-white/[0.05] hover:bg-white/[0.1] border border-sky-200/12 text-xs font-medium text-slate-300 transition-colors cursor-pointer"
            >
              Anuluj
            </button>
            <button
              type="submit"
              className="h-10 inline-flex items-center gap-1.5 px-5 rounded-xl bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-bold transition-colors cursor-pointer shadow-[0_8px_24px_rgba(56,189,248,0.24)]"
            >
              {isEdit ? <Save className="w-3.5 h-3.5" /> : <Plus className="w-3.5 h-3.5" />}
              {isEdit ? 'Zapisz zmiany' : 'Utwórz profil'}
            </button>
          </div>
        </form>
      </div>
    </div>,
    document.body,
  );
}
