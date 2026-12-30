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
  const [accent, setAccent] = useState<ProfileAccentId>('violet');
  const [useCustomRam, setUseCustomRam] = useState(false);
  const [ramGb, setRamGb] = useState(globalRamGb);

  const [versionFilter, setVersionFilter] = useState<'popular' | 'releases' | 'snapshots'>('popular');
  const [versionQuery, setVersionQuery] = useState('');
  const [availableVersions, setAvailableVersions] = useState<JavaVersionEntry[]>(FALLBACK_VERSIONS);
  const [latestRelease, setLatestRelease] = useState('1.21.4');
  const [loadingVersions, setLoadingVersions] = useState(false);
  const [error, setError] = useState<string | null>(null);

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
      setAccent('violet');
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
  const displayName = name.trim() || 'Nowy profil';
  const isBuiltInEdit = Boolean(
    editingProfile && !editingProfile.isCustom && !editingProfile.id.startsWith('custom-'),
  );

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
      className="fixed inset-0 z-[120] flex items-center justify-center p-4 bg-[#05030a]/74 backdrop-blur-md"
      role="dialog"
      aria-modal="true"
      aria-labelledby="profile-modal-title"
      onClick={onClose}
    >
      <div
        className="soft-view-in obsidian-panel w-full max-w-xl max-h-[88vh] rounded-2xl flex flex-col overflow-hidden relative"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Minimal single-row header with live preview */}
        <div className="px-6 py-4 border-b border-white/[0.07] flex items-center justify-between gap-4 shrink-0">
          <div className="flex items-center gap-3.5 min-w-0">
            <div
              className={`w-10 h-10 rounded-xl border flex items-center justify-center shrink-0 transition-colors ${accentMeta.tileClass}`}
            >
              <PreviewIcon className={`w-4 h-4 ${accentMeta.iconColorClass}`} />
            </div>
            <div className="min-w-0">
              <h2
                id="profile-modal-title"
                className="text-[17px] font-semibold text-[#f8f5ff] leading-tight truncate"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                {displayName}
              </h2>
              <div className="text-[11px] font-mono text-[#9c90b5] mt-0.5 tabular-nums truncate">
                {version} · {loader} · Java {reqJava} · {effectiveRam} GB
              </div>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="w-8 h-8 inline-flex items-center justify-center rounded-full text-[#b9add1] hover:text-white hover:bg-white/[0.08] transition-colors cursor-pointer shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#c59bf0]"
            aria-label="Zamknij okno profilu"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="flex-1 min-h-0 flex flex-col overflow-hidden">
          <div className="flex-1 min-h-0 overflow-y-auto px-6 divide-y divide-white/[0.07] overscroll-contain">
            {/* Name + Icon & Color dots */}
            <div className="py-5 space-y-4">
              <div className="space-y-1.5">
                <div className="flex items-center justify-between text-[11px]">
                  <label htmlFor="profile-name-input" className="text-[#a89cc0] font-medium">
                    Nazwa
                  </label>
                  <span className="font-mono text-[#736789] tabular-nums">{name.length}/32</span>
                </div>
                <input
                  id="profile-name-input"
                  type="text"
                  value={name}
                  disabled={isBuiltInEdit}
                  onChange={(e) => {
                    setName(e.target.value);
                    if (error) setError(null);
                  }}
                  placeholder="np. Survival 1.21, PvP..."
                  maxLength={32}
                  autoFocus={!isBuiltInEdit}
                  className="w-full px-0 py-2 bg-transparent border-0 border-b border-white/[0.14] text-sm text-[#f7f5fa] placeholder:text-[#6f6387] focus:outline-none focus:border-[#c4b5fd] transition-colors disabled:opacity-55"
                />
                {isBuiltInEdit && (
                  <p className="text-[11px] text-[#7d7196] pt-0.5">
                    Nazwa wbudowanego profilu jest stała.
                  </p>
                )}
              </div>

              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pt-1">
                <div className="flex items-center gap-1.5 flex-wrap">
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
                        className={`w-8 h-8 rounded-lg flex items-center justify-center transition-all cursor-pointer ${
                          active
                            ? `${accentMeta.tileClass} ${accentMeta.iconColorClass} border`
                            : 'text-[#8e82a6] hover:text-white hover:bg-white/[0.06] border border-transparent'
                        }`}
                      >
                        <ItemIcon className="w-3.5 h-3.5" />
                      </button>
                    );
                  })}
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  {PROFILE_ACCENTS.map((sw) => {
                    const active = sw.id === accent;
                    return (
                      <button
                        key={sw.id}
                        type="button"
                        onClick={() => setAccent(sw.id)}
                        title={sw.label}
                        aria-label={sw.label}
                        className={`w-5 h-5 rounded-full flex items-center justify-center transition-transform cursor-pointer ${
                          active ? 'scale-125 ring-2 ring-white/50 ring-offset-2 ring-offset-[#120c1c]' : 'opacity-70 hover:opacity-100'
                        }`}
                      >
                        <span className={`w-3.5 h-3.5 rounded-full ${sw.swatchClass}`} />
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>

            {/* Flat underline loader switcher */}
            <div className="py-4 space-y-2.5">
              <span className="text-[11px] font-medium text-[#a89cc0] block">Loader</span>
              <div className="flex items-center gap-1 overflow-x-auto pb-0.5 border-b border-white/[0.07]">
                {LOADER_CARDS.map((item) => {
                  const active = item.id === loader;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setLoader(item.id)}
                      className={`relative px-3 pb-2.5 pt-1 text-xs font-medium whitespace-nowrap transition-colors cursor-pointer ${
                        active ? 'text-white' : 'text-[#8d82a3] hover:text-[#dfd7f0]'
                      }`}
                    >
                      {item.label}
                      <span
                        aria-hidden="true"
                        className={`absolute inset-x-1 bottom-0 h-[2px] rounded-t-full bg-[#c4b5fd] transition-all duration-200 ${
                          active ? 'opacity-100 scale-x-100' : 'opacity-0 scale-x-50'
                        }`}
                      />
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Minimal searchable version list */}
            <div className="py-5 space-y-3">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
                <div className="relative flex-1">
                  <Search className="w-3.5 h-3.5 text-[#7d7196] absolute left-0 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={versionQuery}
                    onChange={(e) => setVersionQuery(e.target.value)}
                    placeholder="Szukaj wersji (np. 1.21.4)..."
                    className="w-full pl-5 pr-2 py-1 bg-transparent border-0 border-b border-white/[0.1] text-xs text-[#f3effa] placeholder:text-[#6f6387] focus:outline-none focus:border-[#c4b5fd] transition-colors"
                  />
                </div>

                <div className="flex items-center gap-3 text-[11px] shrink-0">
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
                      className={`pb-0.5 transition-colors cursor-pointer border-b ${
                        versionFilter === tab.id
                          ? 'text-white border-[#c4b5fd] font-medium'
                          : 'text-[#8d82a3] border-transparent hover:text-[#dfd7f0]'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="max-h-44 overflow-y-auto -mx-2 px-2 divide-y divide-white/[0.045] overscroll-contain">
                {loadingVersions && filteredVersions.length === 0 ? (
                  <div className="py-6 text-center text-xs text-[#9c90b5]">
                    Ładowanie listy wydań...
                  </div>
                ) : filteredVersions.length === 0 ? (
                  <div className="py-6 text-center text-xs text-[#9c90b5]">
                    Brak wersji dla „{versionQuery}”.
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
                        className={`w-full px-2.5 py-2 flex items-center justify-between gap-3 rounded-lg transition-colors cursor-pointer text-left ${
                          active
                            ? 'bg-[#a875f5]/[0.15] text-white'
                            : 'text-[#ddd6ee] hover:bg-white/[0.04]'
                        }`}
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span className="font-mono text-xs font-semibold tabular-nums">
                            {entry.id}
                          </span>
                          {dateLabel && (
                            <span className="text-[11px] text-[#7f7396] truncate">{dateLabel}</span>
                          )}
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <span className="text-[10px] font-mono text-[#a89cc0] tabular-nums">
                            J{requiredJavaVersion(entry.id)}
                          </span>
                          {active && <Check className="w-3.5 h-3.5 text-[#c4b5fd]" />}
                        </div>
                      </button>
                    );
                  })
                )}
              </div>
            </div>

            {/* Minimal inline RAM override */}
            <div className="py-4 space-y-3">
              <div className="flex items-center justify-between gap-3">
                <div>
                  <div className="text-xs font-medium text-[#e4dbf4]">Pamięć RAM</div>
                  <div className="text-[11px] text-[#7d7196] tabular-nums">
                    {useCustomRam ? `${ramGb} GB dla tego profilu` : `Globalna (${globalRamGb} GB)`}
                  </div>
                </div>

                <div className="flex items-center gap-3 text-[11px]">
                  <button
                    type="button"
                    onClick={() => setUseCustomRam(false)}
                    className={`pb-0.5 cursor-pointer border-b transition-colors ${
                      !useCustomRam
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8d82a3] border-transparent hover:text-white'
                    }`}
                  >
                    Globalna
                  </button>
                  <button
                    type="button"
                    onClick={() => setUseCustomRam(true)}
                    className={`pb-0.5 cursor-pointer border-b transition-colors ${
                      useCustomRam
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8d82a3] border-transparent hover:text-white'
                    }`}
                  >
                    Własna
                  </button>
                </div>
              </div>

              {useCustomRam && (
                <div className="flex items-center gap-4 pt-1">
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
                  <span className="font-mono text-xs font-semibold text-[#d8b4fe] w-11 text-right tabular-nums">
                    {ramGb} GB
                  </span>
                </div>
              )}
            </div>

            {error && (
              <div className="py-3">
                <div className="text-xs text-red-100 bg-red-950/45 border border-red-500/30 rounded-lg px-3.5 py-2">
                  {error}
                </div>
              </div>
            )}
          </div>

          {/* Minimal Footer */}
          <div className="px-6 py-3.5 border-t border-white/[0.07] bg-[#0a0712]/55 backdrop-blur-xl flex items-center justify-end gap-2 shrink-0">
            <button
              type="button"
              onClick={onClose}
              className="h-9 px-4 rounded-xl text-xs font-medium text-[#b9add1] hover:text-white hover:bg-white/[0.06] transition-colors cursor-pointer"
            >
              Anuluj
            </button>
            <button
              type="submit"
              className="btn-amethyst h-9 inline-flex items-center gap-1.5 px-5 rounded-xl text-xs font-semibold cursor-pointer"
            >
              {isEdit ? <Save className="w-3.5 h-3.5" /> : <Plus className="w-3.5 h-3.5" />}
              {isEdit ? 'Zapisz' : 'Utwórz'}
            </button>
          </div>
        </form>
      </div>
    </div>,
    document.body,
  );
}
