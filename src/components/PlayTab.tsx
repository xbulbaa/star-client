import { useMemo, useState } from 'react';
import {
  Play,
  Square,
  LogIn,
  Layers,
  FolderOpen,
  ArrowUpRight,
  Lock,
  AlertCircle,
  Plus,
  Trash2,
  Pencil,
  Copy,
  Search,
} from 'lucide-react';
import { LOADER_CARDS, VersionPicker, requiredJavaVersion } from './VersionPicker';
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
      <div className="w-full h-full flex flex-col lg:flex-row overflow-y-auto lg:overflow-hidden">
        {/* LEFT: Spacious Open Editorial Hero Stage floating above the amethyst geode cavern */}
        <section className="boot-hero-zone relative flex-1 min-w-0 flex flex-col justify-between px-6 sm:px-10 lg:px-14 py-5 lg:py-7 overflow-hidden">
          {/* Top subtle kicker */}
          <div className="boot-hero-kicker relative flex items-center text-[11px] font-mono text-[#d8cbff] uppercase tracking-[0.16em]">
            <span className="inline-flex items-center gap-2">
              <SelectedIcon className="w-3.5 h-3.5 drop-shadow-[0_0_8px_rgba(196,181,253,0.6)]" />
              Java Edition
            </span>
          </div>

          {/* Centerpiece Typography + Floating Frosted Control Dock */}
          <div className="relative my-4 lg:my-auto max-w-[630px] space-y-5">
            <div className="boot-hero-title space-y-2.5">
              <h1
                className="text-4xl sm:text-5xl lg:text-[56px] font-semibold text-[#faf8ff] leading-[1.04] tracking-[-0.032em] drop-shadow-[0_10px_32px_rgba(0,0,0,0.6)]"
                style={{ fontFamily: 'var(--font-display)', textWrap: 'balance' }}
              >
                {selectedProfile.name}
              </h1>
              <p className="text-sm sm:text-[14.5px] text-[#c2b9d4] max-w-md leading-relaxed drop-shadow-[0_2px_14px_rgba(0,0,0,0.65)]">
                {account
                  ? `Gotowe do uruchomienia dla ${account.name}. Wybierz wersję, loader lub instancję po prawej.`
                  : 'Zaloguj się przez Microsoft, aby uruchomić Minecraft: Java Edition z tego profilu.'}
              </p>
            </div>

            {/* Frosted Glass Launch & Spec Control Dock */}
            <div className="boot-hero-specs glass-dock rounded-2xl p-5 space-y-4">
              <div className="flex flex-wrap items-end justify-between gap-6">
                <div className="flex flex-wrap items-end gap-7 sm:gap-9 tabular-nums">
                  <div>
                    <div className="text-[10px] font-mono uppercase tracking-[0.14em] text-[#9c92b0] mb-1">
                      Wersja
                    </div>
                    <div className="font-mono text-xl sm:text-2xl font-medium text-[#faf8ff]">
                      {selectedProfile.version}
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] font-mono uppercase tracking-[0.14em] text-[#9c92b0] mb-1">
                      Java
                    </div>
                    <div className="font-mono text-xl sm:text-2xl font-medium text-[#e4ddf2]">
                      {requiredJava}
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] font-mono uppercase tracking-[0.14em] text-[#9c92b0] mb-1">
                      RAM
                    </div>
                    <div className="font-mono text-xl sm:text-2xl font-medium text-[#e4ddf2]">
                      {effectiveRam} GB
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] font-mono uppercase tracking-[0.14em] text-[#9c92b0] mb-1">
                      Obraz
                    </div>
                    <div className="font-mono text-sm font-medium text-[#cdc5de] leading-7">
                      {settings.resolution === 'fullscreen' ? 'Fullscreen' : settings.resolution}
                    </div>
                  </div>
                </div>

                {/* Inline VersionPicker trigger modal */}
                <div className="shrink-0">
                  <VersionPicker
                    version={selectedProfile.version}
                    versionType={selectedProfile.versionType}
                    loader={selectedProfile.loader}
                    disabled={isLaunching || isRunning}
                    compact
                    onSelectVersion={onChangeVersion}
                    onSelectLoader={onChangeLoader}
                  />
                </div>
              </div>

              {/* Flat Horizontal Loader Selector Strip */}
              <div className="flex flex-wrap items-center gap-1 pt-4 border-t border-white/[0.08]">
                <span className="text-[10px] font-mono uppercase tracking-[0.14em] text-[#9c92b0] mr-3">
                  Loader
                </span>
                {LOADER_CARDS.map((item) => {
                  const active = item.id === selectedProfile.loader;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      disabled={isLaunching || isRunning}
                      onClick={() => onChangeLoader(item.id)}
                      className={`relative px-3 py-1.5 text-xs font-medium transition-all cursor-pointer disabled:opacity-45 whitespace-nowrap rounded-lg ${
                        active
                          ? 'bg-white/[0.11] text-[#faf8ff] shadow-[inset_0_1px_0_rgba(255,255,255,0.14)]'
                          : 'text-[#a39ab5] hover:text-[#f0ebf8] hover:bg-white/[0.04]'
                      }`}
                    >
                      {item.label}
                      {active && (
                        <span
                          aria-hidden="true"
                          className="absolute inset-x-2.5 bottom-0 h-[1.5px] rounded-full bg-[#d8cbff] shadow-[0_0_10px_rgba(196,181,253,0.9)]"
                        />
                      )}
                    </button>
                  );
                })}
              </div>

              {/* Primary Action Cluster inside Dock */}
              <div className="boot-hero-actions space-y-3.5 pt-4 border-t border-white/[0.08]">
                {launchError && (
                  <div className="px-4 py-3 rounded-xl bg-rose-950/35 border border-rose-300/20 flex items-start gap-2.5 text-xs text-rose-100/90">
                    <AlertCircle className="w-4 h-4 text-rose-300/80 shrink-0 mt-0.5" />
                    <span>{launchError}</span>
                  </div>
                )}

                {(isLaunching || isRunning) && (
                  <div className="space-y-2">
                    <div className="flex items-center justify-between text-xs gap-3">
                      <span className="text-[#f3effc] font-medium truncate">
                        {isRunning ? `Minecraft ${selectedProfile.version} działa` : launchStage}
                      </span>
                      <span className="font-mono tabular-nums text-[#d8cbff] shrink-0">
                        {isRunning ? '100%' : `${Math.round(launchProgress)}%`}
                      </span>
                    </div>
                    <div className="w-full h-[3px] rounded-full bg-white/[0.1] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-gradient-to-r from-[#a78bfa] via-[#d8cbff] to-[#f5d0fe] shadow-[0_0_12px_rgba(196,181,253,0.85)] transition-all duration-300"
                        style={{ width: `${isRunning ? 100 : launchProgress}%` }}
                      />
                    </div>
                  </div>
                )}

                <div className="flex flex-wrap items-center gap-3">
                  {account ? (
                    isRunning ? (
                      <button
                        type="button"
                        onClick={onStop}
                        className="h-12 px-8 rounded-xl bg-rose-400/[0.16] hover:bg-rose-400/[0.26] border border-rose-300/25 text-rose-100 text-sm font-semibold flex items-center gap-2.5 transition-all cursor-pointer whitespace-nowrap"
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
                        className="btn-amethyst h-12 px-9 rounded-xl disabled:opacity-60 text-sm font-semibold flex items-center gap-2.5 cursor-pointer whitespace-nowrap"
                        style={{ fontFamily: 'var(--font-display)' }}
                      >
                        <Play className="w-4 h-4 fill-current" />
                        {isLaunching ? 'Przygotowywanie...' : `Graj ${selectedProfile.version}`}
                      </button>
                    )
                  ) : (
                    <button
                      type="button"
                      onClick={onOpenLogin}
                      className="btn-amethyst h-12 px-7 rounded-xl text-sm font-semibold flex items-center gap-2 cursor-pointer whitespace-nowrap"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      <LogIn className="w-4 h-4" />
                      Zaloguj przez Microsoft
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={onGoToMods}
                    className="h-12 px-5 rounded-xl bg-white/[0.05] hover:bg-white/[0.1] border border-white/[0.12] hover:border-[#c4b5fd]/40 text-[#f3effc] text-sm font-medium flex items-center gap-2 transition-all cursor-pointer whitespace-nowrap tabular-nums"
                  >
                    <Layers className="w-4 h-4 text-[#d8cbff]" />
                    Mody ({activeModsCount})
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Bottom Clean Utility Footer */}
          <div className="relative flex flex-wrap items-center justify-between gap-4 pt-4 border-t border-white/[0.08] text-xs text-[#a9a0bb]">
            <div className="flex flex-wrap items-center gap-5">
              {!account && (
                <span className="inline-flex items-center gap-1.5 text-[#c2b9d4]">
                  <Lock className="w-3.5 h-3.5 text-[#d8cbff]" />
                  Wymagane konto Microsoft
                </span>
              )}
              {cosmetics.capeId !== 'none' && (
                <span className="text-[#c2b9d4]">
                  Peleryna: <span className="text-[#faf8ff]">{activeCapeName}</span>
                </span>
              )}
              {isDesktop ? (
                <button
                  type="button"
                  onClick={onOpenModsFolder}
                  className="inline-flex items-center gap-1.5 hover:text-[#faf8ff] transition-colors cursor-pointer font-mono"
                >
                  <FolderOpen className="w-3.5 h-3.5 text-[#d8cbff]" />
                  Folder mods
                </button>
              ) : (
                <span className="inline-flex items-center gap-1.5 font-mono truncate max-w-[320px]">
                  <FolderOpen className="w-3.5 h-3.5 text-[#9c92b0]" />
                  {settings.gameDir}
                </span>
              )}
            </div>

            <button
              type="button"
              onClick={onGoToLogs}
              className="inline-flex items-center gap-1 hover:text-[#faf8ff] transition-colors cursor-pointer whitespace-nowrap"
            >
              Otwórz logi
              <ArrowUpRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </section>

        {/* RIGHT: Frosted Translucent Instances Drawer letting crystals softly shine through */}
        <aside
          aria-label="Lista instancji"
          className="boot-instances-col glass-drawer w-full lg:w-[348px] shrink-0 border-t lg:border-t-0 lg:border-l border-white/[0.09] flex flex-col min-h-[260px] lg:min-h-0"
        >
          <div className="px-5 py-4 border-b border-white/[0.08] flex items-center justify-between gap-2 shrink-0">
            <div className="flex items-baseline gap-2.5">
              <h2
                className="text-sm font-semibold text-[#faf8ff]"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Instancje
              </h2>
              <span className="text-xs font-mono text-[#9c92b0] tabular-nums">
                {profiles.length}
              </span>
            </div>

            <button
              type="button"
              onClick={openCreateModal}
              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-white/[0.04] hover:bg-[#c4b5fd]/[0.16] text-xs font-medium text-[#e4ddf2] hover:text-white transition-all cursor-pointer whitespace-nowrap"
            >
              <Plus className="w-3.5 h-3.5" />
              Nowa
            </button>
          </div>

          {profiles.length >= 7 && (
            <div className="px-5 py-2.5 border-b border-white/[0.06] shrink-0">
              <div className="relative flex items-center">
                <Search className="w-3.5 h-3.5 text-[#8e859f] absolute left-0 pointer-events-none" />
                <input
                  type="text"
                  value={profileQuery}
                  onChange={(e) => setProfileQuery(e.target.value)}
                  placeholder="Szukaj instancji..."
                  className="w-full pl-5 pr-2 py-1.5 bg-transparent border-0 border-b border-white/[0.12] focus:border-[#c4b5fd]/65 text-xs text-[#faf8ff] placeholder:text-[#7f7593] focus:outline-none transition-colors"
                />
              </div>
            </div>
          )}

          <div className="flex-1 overflow-y-auto divide-y divide-white/[0.055]">
            {filteredProfiles.length === 0 ? (
              <div className="p-6 text-center space-y-1.5">
                <p className="text-xs text-[#a39ab5]">
                  Brak instancji dla „{profileQuery}”.
                </p>
                <button
                  type="button"
                  onClick={() => setProfileQuery('')}
                  className="text-xs text-[#d8cbff] hover:underline cursor-pointer"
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
                const isCustom = Boolean(profile.isCustom || profile.id.startsWith('custom-'));

                return (
                  <div
                    key={profile.id}
                    style={{ animationDelay: `${220 + Math.min(idx, 6) * 45}ms` }}
                    className={`boot-instance-row group relative transition-colors ${
                      active
                        ? 'bg-gradient-to-r from-[#c4b5fd]/[0.13] to-white/[0.02]'
                        : 'hover:bg-white/[0.04]'
                    }`}
                  >
                    {/* Luminous 2.5px left active marker */}
                    {active && (
                      <span
                        aria-hidden="true"
                        className="absolute left-0 inset-y-0 w-[2.5px] bg-[#d8cbff] shadow-[0_0_12px_rgba(196,181,253,0.9)]"
                      />
                    )}

                    <div className="flex items-center gap-3 px-5 py-3.5">
                      <button
                        type="button"
                        disabled={isLaunching || isRunning}
                        onClick={() => onSelectProfile(profile)}
                        className="flex-1 min-w-0 flex items-center gap-3 text-left cursor-pointer disabled:opacity-55"
                      >
                        <span
                          className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 transition-transform group-hover:scale-[1.03] ${
                            active
                              ? accent.tileClass
                              : 'bg-white/[0.045] border border-white/[0.08]'
                          }`}
                        >
                          <Icon
                            className={`w-4 h-4 ${
                              active
                                ? accent.iconColorClass
                                : 'text-[#9c92b0] group-hover:text-[#e4ddf2]'
                            }`}
                          />
                        </span>
                        <div className="min-w-0 flex-1">
                          <div
                            className={`text-[13.5px] font-medium truncate ${
                              active ? 'text-[#faf8ff]' : 'text-[#d8d0e6] group-hover:text-white'
                            }`}
                          >
                            {profile.name}
                          </div>
                          <div className="text-[11px] font-mono text-[#9086a4] truncate tabular-nums mt-0.5">
                            {profile.version} · {profile.loader} · {profRam}G
                          </div>
                        </div>
                      </button>

                      {/* Inline Quick Actions */}
                      <div
                        className={`flex items-center gap-0.5 shrink-0 transition-opacity ${
                          active ? 'opacity-100' : 'opacity-0 group-hover:opacity-100 focus-within:opacity-100'
                        }`}
                      >
                        <button
                          type="button"
                          disabled={isLaunching || isRunning}
                          onClick={() => openEditModal(profile)}
                          className="w-7 h-7 inline-flex items-center justify-center rounded-md text-[#8e859f] hover:text-white hover:bg-white/[0.08] cursor-pointer disabled:opacity-40"
                          title="Edytuj"
                          aria-label={`Edytuj ${profile.name}`}
                        >
                          <Pencil className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => onDuplicateProfile(profile)}
                          className="w-7 h-7 inline-flex items-center justify-center rounded-md text-[#8e859f] hover:text-white hover:bg-white/[0.08] cursor-pointer"
                          title="Duplikuj"
                          aria-label={`Duplikuj ${profile.name}`}
                        >
                          <Copy className="w-3.5 h-3.5" />
                        </button>
                        {isCustom && (
                          <button
                            type="button"
                            disabled={isLaunching || isRunning}
                            onClick={() => onDeleteProfile(profile.id)}
                            className="w-7 h-7 inline-flex items-center justify-center rounded-md text-[#8e859f] hover:text-rose-200/90 hover:bg-rose-400/[0.12] cursor-pointer disabled:opacity-40"
                            title="Usuń"
                            aria-label={`Usuń ${profile.name}`}
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </aside>
      </div>

      {/* Subtle compiler-safe accent reference */}
      <span className="hidden" data-accent={selectedAccent.id} />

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
