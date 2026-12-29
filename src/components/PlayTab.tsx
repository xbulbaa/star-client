import { useMemo, useState } from 'react';
import {
  Play,
  Square,
  LogIn,
  LogOut,
  RefreshCw,
  Layers,
  FolderOpen,
  ArrowRight,
  Lock,
  AlertCircle,
  Plus,
  Trash2,
  Pencil,
  Copy,
  Search,
} from 'lucide-react';
import { VersionPicker, requiredJavaVersion } from './VersionPicker';
import { CreateProfileModal } from './CreateProfileModal';
import { CAPE_PRESETS } from '../utils/cosmetics';
import {
  getDefaultProfileStyle,
  getProfileAccent,
  getProfileIcon,
} from '../utils/profileStyles';
import {
  type CosmeticState,
  type GameProfile,
  type InstalledMod,
  type LauncherSettings,
  type LoaderType,
  type MinecraftAccount,
} from '../types/launcher';

interface PlayTabProps {
  account: MinecraftAccount | null;
  headAvatarUrl: string | null;
  cosmetics: CosmeticState;
  profiles: GameProfile[];
  selectedProfile: GameProfile;
  onSelectProfile: (profile: GameProfile) => void;
  onCreateProfile: (profile: GameProfile) => void;
  onUpdateProfile: (profile: GameProfile) => void;
  onDuplicateProfile: (profile: GameProfile) => void;
  onDeleteProfile: (profileId: string) => void;
  onChangeVersion: (version: string, type: 'release' | 'snapshot') => void;
  onChangeLoader: (loader: LoaderType) => void;
  installedMods: InstalledMod[];
  settings: LauncherSettings;
  isDesktop: boolean;
  isLaunching: boolean;
  isRunning: boolean;
  launchProgress: number;
  launchStage: string;
  launchError: string | null;
  onLaunch: () => void;
  onStop: () => void;
  onOpenModsFolder: () => void;
  onOpenLogin: () => void;
  onLogout: () => void;
  onGoToMods: () => void;
  onGoToLogs: () => void;
}

export function PlayTab({
  account,
  headAvatarUrl,
  cosmetics,
  profiles,
  selectedProfile,
  onSelectProfile,
  onCreateProfile,
  onUpdateProfile,
  onDuplicateProfile,
  onDeleteProfile,
  onChangeVersion,
  onChangeLoader,
  installedMods,
  settings,
  isDesktop,
  isLaunching,
  isRunning,
  launchProgress,
  launchStage,
  launchError,
  onLaunch,
  onStop,
  onOpenModsFolder,
  onOpenLogin,
  onLogout,
  onGoToMods,
  onGoToLogs,
}: PlayTabProps) {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingProfile, setEditingProfile] = useState<GameProfile | null>(null);
  const [profileQuery, setProfileQuery] = useState('');

  const activeModsCount = installedMods.filter((m) => m.enabled).length;
  const activeCapeName =
    cosmetics.capeId === 'custom'
      ? 'Własna PNG'
      : CAPE_PRESETS.find((c) => c.id === cosmetics.capeId)?.name ?? cosmetics.capeId;

  const selectedStyle = getDefaultProfileStyle(selectedProfile.id, selectedProfile.loader);
  const selectedAccent = getProfileAccent(selectedProfile.accent ?? selectedStyle.accent);
  const SelectedIcon = getProfileIcon(selectedProfile.icon ?? selectedStyle.icon);
  const effectiveRam = selectedProfile.ramGb ?? settings.ramGb;
  const requiredJava = requiredJavaVersion(selectedProfile.version);
  const selectedIsCustom = Boolean(
    selectedProfile.isCustom || selectedProfile.id.startsWith('custom-'),
  );

  const filteredProfiles = useMemo(() => {
    const q = profileQuery.trim().toLowerCase();
    if (!q) return profiles;
    return profiles.filter(
      (p) =>
        p.name.toLowerCase().includes(q) ||
        p.version.toLowerCase().includes(q) ||
        p.loader.toLowerCase().includes(q),
    );
  }, [profiles, profileQuery]);

  const openCreateModal = () => {
    setEditingProfile(null);
    setModalOpen(true);
  };

  const openEditModal = (profile: GameProfile) => {
    setEditingProfile(profile);
    setModalOpen(true);
  };

  return (
    <>
      <div className="boot-scroll-stage w-full h-full overflow-y-auto px-4 md:px-8 py-3 md:py-5 flex flex-col items-center">
        <div className="boot-chassis w-full max-w-[780px] my-auto obsidian-panel rounded-2xl relative overflow-hidden">
          {/* Subtle Ambient Accent Glow */}
          <div
            className="absolute inset-0 rounded-2xl pointer-events-none transition-all duration-300"
            style={{ background: selectedAccent.glowStyle }}
            aria-hidden="true"
          />
          <div className="absolute inset-0 rounded-2xl overflow-hidden pointer-events-none" aria-hidden="true">
            <div className="boot-sheen-layer boot-sheen-chassis absolute inset-0" />
          </div>
          <span className="boot-corner-bracket boot-cb-tl" aria-hidden="true" />
          <span className="boot-corner-bracket boot-cb-tr" aria-hidden="true" />
          <span className="boot-corner-bracket boot-cb-bl" aria-hidden="true" />
          <span className="boot-corner-bracket boot-cb-br" aria-hidden="true" />

          <div className="relative p-5 sm:p-6 space-y-4">
            {/* TOP: Kicker + Account Widget, then Active Profile Identity */}
            <div className="space-y-3">
              <div className="boot-from-top flex flex-wrap items-center justify-between gap-2.5">
                <p className="text-xs font-medium text-sky-300/90 tracking-wide">
                  Minecraft: Java Edition
                  <span aria-hidden="true"> · </span>
                  {selectedProfile.versionType === 'snapshot' ? 'Snapshot' : 'Wydanie'}
                  {selectedProfile.lastPlayed ? (
                    <>
                      <span aria-hidden="true"> · </span>
                      {selectedProfile.lastPlayed}
                    </>
                  ) : null}
                </p>

                {account ? (
                  <div className="flex items-center gap-2 px-2.5 py-1.5 rounded-xl bg-black/35 border border-sky-200/14 shrink-0">
                    {headAvatarUrl ? (
                      <img
                        src={headAvatarUrl}
                        alt={account.name}
                        className="w-7 h-7 rounded-md pixelated bg-slate-900 border border-white/10"
                      />
                    ) : (
                      <div className="w-7 h-7 rounded-md bg-sky-400/20 border border-sky-300/30" />
                    )}
                    <div className="min-w-0">
                      <div className="text-xs font-semibold text-white truncate max-w-[128px] leading-tight">
                        {account.name}
                      </div>
                      <div className="text-[10px] text-sky-300/85 leading-tight">
                        {isDesktop ? 'Microsoft OAuth' : 'Konto Microsoft'}
                      </div>
                    </div>
                    <div className="flex items-center gap-0.5 ml-0.5">
                      <button
                        type="button"
                        onClick={onOpenLogin}
                        className="w-7 h-7 inline-flex items-center justify-center rounded-lg text-slate-300 hover:text-white hover:bg-white/10 transition-colors cursor-pointer"
                        title="Zmień konto"
                        aria-label="Zmień konto"
                      >
                        <RefreshCw className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={onLogout}
                        className="w-7 h-7 inline-flex items-center justify-center rounded-lg text-slate-300 hover:text-red-300 hover:bg-red-500/15 transition-colors cursor-pointer"
                        title="Wyloguj"
                        aria-label="Wyloguj"
                      >
                        <LogOut className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={onOpenLogin}
                    className="h-8 flex items-center gap-1.5 px-3 rounded-xl bg-white/[0.06] hover:bg-white/[0.12] border border-sky-200/20 text-xs font-semibold text-sky-100 transition-colors cursor-pointer whitespace-nowrap shrink-0"
                  >
                    <LogIn className="w-3.5 h-3.5 text-sky-300" />
                    Zaloguj Microsoft
                  </button>
                )}
              </div>

              <div className="boot-from-left flex items-center gap-3.5 min-w-0">
                <div
                  className={`w-12 h-12 sm:w-14 sm:h-14 rounded-2xl border flex items-center justify-center shrink-0 ${selectedAccent.tileClass}`}
                >
                  <SelectedIcon className={`w-6 h-6 sm:w-7 sm:h-7 ${selectedAccent.iconColorClass}`} />
                </div>
                <div className="min-w-0 flex-1">
                  <h1
                    className="text-2xl sm:text-4xl font-bold text-white leading-[1.08] tracking-tight break-words"
                    style={{ fontFamily: 'var(--font-display)', textWrap: 'balance' }}
                  >
                    {selectedProfile.name}
                  </h1>
                  <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 mt-1 text-xs text-slate-300 tabular-nums">
                    <span className="font-mono text-white font-medium">
                      {selectedProfile.version}
                    </span>
                    <span className="text-slate-600" aria-hidden="true">·</span>
                    <span className="capitalize">{selectedProfile.loader}</span>
                    <span className="text-slate-600" aria-hidden="true">·</span>
                    <span>Java {requiredJava}</span>
                    <span className="text-slate-600" aria-hidden="true">·</span>
                    <span>
                      {effectiveRam} GB RAM
                      {typeof selectedProfile.ramGb === 'number' ? ' (własne)' : ''}
                    </span>
                    <span className="text-slate-600" aria-hidden="true">·</span>
                    <span>
                      {settings.resolution === 'fullscreen' ? 'Pełny ekran' : settings.resolution}
                    </span>
                    {cosmetics.capeId !== 'none' && (
                      <>
                        <span className="text-slate-600" aria-hidden="true">·</span>
                        <span>Peleryna: {activeCapeName}</span>
                      </>
                    )}
                  </div>
                </div>
              </div>
            </div>

            {/* MIDDLE: Centered Profiles Section */}
            <div className="pt-4 border-t border-sky-200/10 space-y-2.5">
              <div className="boot-from-right flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-baseline gap-2">
                  <span className="text-xs font-semibold text-slate-200">Profile</span>
                  <span className="text-xs text-slate-400 tabular-nums">
                    {profiles.length}{' '}
                    {profiles.length === 1
                      ? 'instancja'
                      : profiles.length < 5
                        ? 'instancje'
                        : 'instancji'}
                  </span>
                </div>

                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    disabled={isLaunching || isRunning}
                    onClick={() => openEditModal(selectedProfile)}
                    className="inline-flex items-center gap-1 h-8 px-2.5 rounded-lg bg-white/[0.04] hover:bg-white/[0.1] border border-sky-200/12 text-xs font-medium text-slate-300 hover:text-white transition-colors cursor-pointer disabled:opacity-45"
                    title="Edytuj aktywny profil"
                  >
                    <Pencil className="w-3 h-3" />
                    <span className="hidden sm:inline">Edytuj</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => onDuplicateProfile(selectedProfile)}
                    className="inline-flex items-center gap-1 h-8 px-2.5 rounded-lg bg-white/[0.04] hover:bg-white/[0.1] border border-sky-200/12 text-xs font-medium text-slate-300 hover:text-white transition-colors cursor-pointer"
                    title="Duplikuj aktywny profil"
                  >
                    <Copy className="w-3 h-3" />
                    <span className="hidden sm:inline">Duplikuj</span>
                  </button>
                  {selectedIsCustom && (
                    <button
                      type="button"
                      disabled={isLaunching || isRunning}
                      onClick={() => onDeleteProfile(selectedProfile.id)}
                      className="inline-flex items-center gap-1 h-8 px-2.5 rounded-lg bg-white/[0.04] hover:bg-red-500/18 border border-sky-200/12 hover:border-red-400/35 text-xs font-medium text-slate-400 hover:text-red-200 transition-colors cursor-pointer disabled:opacity-45"
                      title="Usuń aktywny profil"
                    >
                      <Trash2 className="w-3 h-3" />
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={openCreateModal}
                    className="inline-flex items-center gap-1.5 h-8 px-3 rounded-lg bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-bold transition-colors cursor-pointer whitespace-nowrap shadow-[0_6px_18px_rgba(56,189,248,0.2)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
                  >
                    <Plus className="w-3.5 h-3.5 stroke-[2.5]" />
                    Nowy profil
                  </button>
                </div>
              </div>

              {profiles.length >= 7 && (
                <div className="relative">
                  <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="text"
                    value={profileQuery}
                    onChange={(e) => setProfileQuery(e.target.value)}
                    placeholder="Filtruj profile..."
                    className="w-full pl-9 pr-3 py-1.5 rounded-xl bg-black/45 border border-sky-200/12 text-xs text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/60"
                  />
                </div>
              )}

              <div className="boot-profiles-grid grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-[146px] overflow-y-auto pr-0.5 overscroll-contain">
                {filteredProfiles.length === 0 ? (
                  <div className="sm:col-span-2 py-4 text-center space-y-1">
                    <p className="text-xs text-slate-400">
                      Brak profili pasujących do „{profileQuery}”.
                    </p>
                    <button
                      type="button"
                      onClick={() => setProfileQuery('')}
                      className="text-xs font-medium text-sky-300 hover:text-sky-200 cursor-pointer"
                    >
                      Wyczyść filtr
                    </button>
                  </div>
                ) : (
                  filteredProfiles.map((profile, idx) => {
                    const active = profile.id === selectedProfile.id;
                    const styleFallback = getDefaultProfileStyle(profile.id, profile.loader);
                    const accent = getProfileAccent(profile.accent ?? styleFallback.accent);
                    const Icon = getProfileIcon(profile.icon ?? styleFallback.icon);
                    const profRam = profile.ramGb ?? settings.ramGb;
                    const bootDirClass = idx % 2 === 0 ? 'boot-card-l' : 'boot-card-r';
                    const bootDelayMs = 340 + Math.min(idx, 6) * 58;

                    return (
                      <button
                        key={profile.id}
                        type="button"
                        disabled={isLaunching || isRunning}
                        onClick={() => onSelectProfile(profile)}
                        style={{ animationDelay: `${bootDelayMs}ms` }}
                        className={`${bootDirClass} w-full flex items-center gap-3 px-3 py-2 rounded-xl border text-left transition-colors cursor-pointer disabled:opacity-55 disabled:cursor-not-allowed focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300 ${
                          active
                            ? `${accent.bgActiveClass} ${accent.borderActiveClass}`
                            : 'bg-white/[0.025] border-sky-200/[0.08] hover:bg-white/[0.06] hover:border-sky-200/20'
                        }`}
                      >
                        <div
                          className={`w-9 h-9 rounded-lg border flex items-center justify-center shrink-0 ${accent.tileClass}`}
                        >
                          <Icon className={`w-4 h-4 ${accent.iconColorClass}`} />
                        </div>
                        <div className="min-w-0 flex-1">
                          <div
                            className={`text-xs sm:text-sm font-semibold truncate ${
                              active ? 'text-white' : 'text-slate-200'
                            }`}
                          >
                            {profile.name}
                          </div>
                          <div className="text-[11px] text-slate-400 truncate mt-0.5 tabular-nums">
                            <span className="font-mono text-slate-300">{profile.version}</span>
                            <span aria-hidden="true"> · </span>
                            <span className="capitalize">{profile.loader}</span>
                            <span aria-hidden="true"> · </span>
                            <span>{profRam} GB</span>
                          </div>
                        </div>
                      </button>
                    );
                  })
                )}
              </div>
            </div>

            {/* Version & Loader Picker */}
            <div className="boot-from-br pt-4 border-t border-sky-200/10">
              <VersionPicker
                version={selectedProfile.version}
                versionType={selectedProfile.versionType}
                loader={selectedProfile.loader}
                disabled={isLaunching || isRunning}
                onSelectVersion={onChangeVersion}
                onSelectLoader={onChangeLoader}
              />
            </div>

            {/* Launch Action Area */}
            <div className="pt-4 border-t border-sky-200/10 space-y-3">
              {(isLaunching || isRunning) && (
                <div className="space-y-1.5">
                  <div className="flex items-center justify-between text-xs gap-2">
                    <span className="text-sky-100 font-medium truncate">
                      {isRunning ? `Minecraft ${selectedProfile.version} działa` : launchStage}
                    </span>
                    <span className="font-mono tabular-nums text-slate-300 shrink-0">
                      {isRunning ? '100%' : `${Math.round(launchProgress)}%`}
                    </span>
                  </div>
                  <div className="w-full h-1.5 rounded-full bg-white/10 overflow-hidden">
                    <div
                      className="h-full rounded-full bg-sky-300 transition-all duration-300"
                      style={{ width: `${isRunning ? 100 : launchProgress}%` }}
                    />
                  </div>
                </div>
              )}

              {launchError && (
                <div className="px-3.5 py-2.5 rounded-xl bg-red-950/50 border border-red-500/35 flex items-start gap-2.5 text-xs text-red-100">
                  <AlertCircle className="w-4 h-4 text-red-300 shrink-0 mt-0.5" />
                  <span>{launchError}</span>
                </div>
              )}

              {!account && (
                <div className="flex items-center gap-2 text-xs text-slate-400">
                  <Lock className="w-3.5 h-3.5 text-sky-300 shrink-0" />
                  <span>
                    Uruchomienie prawdziwego Minecrafta wymaga zalogowania na konto Microsoft.
                  </span>
                </div>
              )}

              <div className="boot-launch relative flex flex-wrap items-center gap-2.5">
                <div className="absolute inset-0 rounded-xl overflow-hidden pointer-events-none z-10" aria-hidden="true">
                  <div className="boot-sheen-layer boot-sheen-launch absolute inset-0" />
                </div>
                {account ? (
                  isRunning ? (
                    <button
                      type="button"
                      onClick={onStop}
                      className="flex-1 min-w-[200px] h-12 px-6 rounded-xl bg-red-600/85 hover:bg-red-500 text-white font-bold text-sm sm:text-base tracking-wide flex items-center justify-center gap-2 transition-colors cursor-pointer whitespace-nowrap"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      <Square className="w-4 h-4 fill-current" />
                      Zatrzymaj grę
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={onLaunch}
                      disabled={isLaunching}
                      className="flex-1 min-w-[210px] h-12 px-6 rounded-xl bg-sky-400 hover:bg-sky-300 disabled:opacity-65 text-[#030712] font-bold text-sm sm:text-base tracking-wide flex items-center justify-center gap-2 shadow-[0_10px_30px_rgba(56,189,248,0.28)] transition-colors cursor-pointer whitespace-nowrap focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      <Play className="w-4 h-4 sm:w-5 sm:h-5 fill-current" />
                      {isLaunching ? 'Przygotowywanie...' : `Graj ${selectedProfile.version}`}
                    </button>
                  )
                ) : (
                  <button
                    type="button"
                    onClick={onOpenLogin}
                    className="flex-1 min-w-[210px] h-12 px-6 rounded-xl bg-sky-400 hover:bg-sky-300 text-[#030712] font-bold text-sm tracking-wide flex items-center justify-center gap-2 shadow-[0_10px_30px_rgba(56,189,248,0.24)] transition-colors cursor-pointer whitespace-nowrap focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    <LogIn className="w-4 h-4" />
                    Zaloguj przez Microsoft, aby grać
                  </button>
                )}

                <button
                  type="button"
                  onClick={onGoToMods}
                  className="h-12 px-5 rounded-xl bg-white/[0.05] hover:bg-white/[0.11] border border-sky-200/12 text-slate-100 text-xs sm:text-sm font-medium flex items-center gap-1.5 transition-colors cursor-pointer whitespace-nowrap tabular-nums"
                >
                  <Layers className="w-4 h-4 text-sky-200" />
                  Mody ({activeModsCount})
                </button>
              </div>

              {/* Quick links row */}
              <div className="boot-links flex flex-wrap items-center justify-between gap-2 text-xs text-slate-400">
                {isDesktop ? (
                  <button
                    type="button"
                    onClick={onOpenModsFolder}
                    className="flex items-center gap-1.5 text-slate-300 hover:text-sky-200 transition-colors cursor-pointer truncate max-w-[360px]"
                  >
                    <FolderOpen className="w-3.5 h-3.5 shrink-0 text-sky-300" />
                    <span className="truncate font-mono">Otwórz folder mods</span>
                  </button>
                ) : (
                  <span className="flex items-center gap-1.5 truncate max-w-[360px]">
                    <FolderOpen className="w-3.5 h-3.5 shrink-0 text-slate-500" />
                    <span className="truncate font-mono">{settings.gameDir}</span>
                  </span>
                )}
                <button
                  type="button"
                  onClick={onGoToLogs}
                  className="flex items-center gap-1 text-slate-300 hover:text-sky-200 transition-colors cursor-pointer whitespace-nowrap"
                >
                  Zobacz logi
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Create / Edit Profile Modal (portaled directly to document.body outside 3D stage) */}
      <CreateProfileModal
        isOpen={modalOpen}
        editingProfile={editingProfile}
        globalRamGb={settings.ramGb}
        onClose={() => {
          setModalOpen(false);
          setEditingProfile(null);
        }}
        onSave={(profile, isEdit) => {
          if (isEdit) onUpdateProfile(profile);
          else onCreateProfile(profile);
        }}
      />
    </>
  );
}
