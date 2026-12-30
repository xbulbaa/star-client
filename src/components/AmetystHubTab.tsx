import { useMemo, useRef, useState } from 'react';
import {
  ShieldCheck,
  LayoutGrid,
  Wand2,
  ChevronsRight,
  SlidersHorizontal,
  User,
  Search,
  Users,
  Layers,
  ArrowLeft,
  Upload,
  RotateCcw,
  Ban,
  Eye,
  Play,
  Sparkles,
  Download,
  LogIn,
  Check,
} from 'lucide-react';
import { SkinViewer3D } from './SkinViewer3D';
import { CAPE_PRESETS, DEFAULT_COSMETICS, getCapePreviewDataUrl } from '../utils/cosmetics';
import { WING_PRESETS, getWingPairPreviewUrl } from '../utils/wingTextures';
import { DEFAULT_VOID_HUD_MODULES, downloadVoidFabricMod, type VoidHudModuleConfig } from '../utils/voidFabricMod';
import {
  KILL_ANIMATION_PRESETS,
  type AuraId,
  type CosmeticState,
  type GameProfile,
  type HeadAccessoryId,
  type KillAnimationId,
  type LauncherSettings,
  type MinecraftAccount,
  type SkinPose,
} from '../types/launcher';

interface AmetystHubTabProps {
  account: MinecraftAccount | null;
  cosmetics: CosmeticState;
  settings: LauncherSettings;
  profiles: GameProfile[];
  selectedProfile: GameProfile;
  onChangeCosmetics: (next: CosmeticState) => void;
  onChangeSettings: (next: LauncherSettings) => void;
  onSelectProfile: (profile: GameProfile) => void;
  onOpenLogin: () => void;
  onLog: (level: 'INFO' | 'WARN', source: string, message: string) => void;
  /** Optional embedded mode when used inside VoidGuiPreviewCard (ESC / Main Menu) */
  embedded?: boolean;
  onBack?: () => void;
  backLabel?: string;
}

type HubSection =
  | 'home'
  | 'pvp'
  | 'hud'
  | 'visuals'
  | 'player'
  | 'misc'
  | 'wardrobe'
  | 'search'
  | 'friends'
  | 'profiles';

const MAIN_TILES: Array<{ id: HubSection; label: string; icon: typeof ShieldCheck }> = [
  { id: 'pvp', label: 'PvP', icon: ShieldCheck },
  { id: 'hud', label: 'HUD', icon: LayoutGrid },
  { id: 'visuals', label: 'Wizualne', icon: Wand2 },
  { id: 'player', label: 'Gracz', icon: ChevronsRight },
  { id: 'misc', label: 'Różne', icon: SlidersHorizontal },
];

const UTILITY_TILES: Array<{ id: HubSection; label: string; icon: typeof User }> = [
  { id: 'wardrobe', label: 'Szafa', icon: User },
  { id: 'search', label: 'Szukaj', icon: Search },
  { id: 'friends', label: 'Znajomi', icon: Users },
  { id: 'profiles', label: 'Profile', icon: Layers },
];

const HUD_TOGGLES: Array<{ key: keyof Omit<VoidHudModuleConfig, 'customTitleScreen'>; label: string }> = [
  { key: 'showFps', label: 'FPS' },
  { key: 'showCoords', label: 'XYZ' },
  { key: 'showKeystrokes', label: 'Keys' },
  { key: 'showPing', label: 'Ping' },
  { key: 'showClock', label: 'Clock' },
  { key: 'showArmor', label: 'Armor' },
  { key: 'showCps', label: 'CPS' },
  { key: 'showSprint', label: 'Sprint' },
  { key: 'showZoom', label: 'Zoom' },
  { key: 'showPotions', label: 'FX' },
  { key: 'showBiome', label: 'Biome' },
  { key: 'showCrosshair', label: 'Aim' },
];

const HEAD_ITEMS: Array<{ id: HeadAccessoryId; label: string }> = [
  { id: 'none', label: 'Brak' },
  { id: 'halo', label: 'Aureola kwazaru' },
  { id: 'crown', label: 'Korona' },
  { id: 'visor', label: 'Wizjer 3D' },
];

const AURA_ITEMS: Array<{ id: AuraId; label: string }> = [
  { id: 'none', label: 'Brak' },
  { id: 'ice_ring', label: 'Pierścień' },
  { id: 'stardust', label: 'Gwiezdny pył' },
];

const POSES: Array<{ id: SkinPose; label: string }> = [
  { id: 'idle', label: 'Spoczynek' },
  { id: 'walk', label: 'Chód' },
  { id: 'wave', label: 'Machanie' },
];

export function KillAnimationPreview({ animId, trigger }: { animId: KillAnimationId; trigger: number }) {
  const shards = useMemo(
    () => [
      { dx: '-34px', dy: '-22px', c: '#c4b5fd' },
      { dx: '32px', dy: '-24px', c: '#6ee7b7' },
      { dx: '-28px', dy: '26px', c: '#a78bfa' },
      { dx: '30px', dy: '22px', c: '#e9d5ff' },
      { dx: '0px', dy: '-36px', c: '#86efac' },
      { dx: '0px', dy: '34px', c: '#c4b5fd' },
      { dx: '-42px', dy: '4px', c: '#ddd6fe' },
      { dx: '40px', dy: '-4px', c: '#a7f3d0' },
    ],
    [],
  );

  return (
    <div
      key={`${animId}-${trigger}`}
      className="relative h-24 w-full rounded-xl overflow-hidden bg-[#07050c]/85 border border-white/[0.08] flex items-center justify-center"
    >
      <div className="w-5 h-5 rounded-sm bg-white/15 border border-white/25" />

      {animId === 'lightning' && (
        <div
          className="absolute top-0 bottom-1/2 w-[3px] bg-gradient-to-b from-white via-[#d8b4fe] to-[#6ee7b7] shadow-[0_0_20px_#c4b5fd]"
          style={{ animation: 'killBoltFlash 720ms ease-out both' }}
        />
      )}

      {animId === 'shockwave' && (
        <div
          className="absolute w-12 h-12 rounded-full border-2 border-[#c4b5fd] shadow-[0_0_18px_#a78bfa]"
          style={{ animation: 'killShockRing 780ms cubic-bezier(0.16, 1, 0.3, 1) both' }}
        />
      )}

      {(animId === 'amethyst_burst' || animId === 'particles' || animId === 'dissolve') &&
        shards.map((s, i) => (
          <span
            key={i}
            className="absolute w-2 h-2 rounded-[2px]"
            style={{
              backgroundColor:
                animId === 'particles' ? (i % 2 === 0 ? '#6ee7b7' : '#c4b5fd') : animId === 'dissolve' ? '#a7f3d0' : s.c,
              boxShadow: `0 0 10px ${s.c}`,
              ['--dx' as string]: s.dx,
              ['--dy' as string]: s.dy,
              animation: `killShardOut ${animId === 'dissolve' ? 980 : 720}ms cubic-bezier(0.16, 1, 0.3, 1) both`,
            }}
          />
        ))}

      {animId === 'none' && (
        <span className="absolute bottom-2 text-[10px] font-mono text-[#786f88]">
          Brak dodatkowego efektu
        </span>
      )}
    </div>
  );
}

export function AmetystHubTab({
  account,
  cosmetics,
  settings,
  profiles,
  selectedProfile,
  onChangeCosmetics,
  onChangeSettings,
  onSelectProfile,
  onOpenLogin,
  onLog,
  embedded = false,
  onBack,
  backLabel = 'Wróć',
}: AmetystHubTabProps) {
  const [section, setSection] = useState<HubSection>('home');
  const [hudModules, setHudModules] = useState<VoidHudModuleConfig>(DEFAULT_VOID_HUD_MODULES);
  const [killPreviewTick, setKillPreviewTick] = useState(0);
  const [searchQuery, setSearchQuery] = useState('');
  const [wardrobeTab, setWardrobeTab] = useState<'capes' | 'wings' | 'style'>('capes');
  const [pose, setPose] = useState<SkinPose>('idle');
  const [viewMode, setViewMode] = useState<'front' | 'back' | 'auto'>('back');
  const skinInputRef = useRef<HTMLInputElement>(null);
  const capeInputRef = useRef<HTMLInputElement>(null);

  const capePreviews = useMemo(() => {
    const map: Record<string, string | null> = {};
    for (const c of CAPE_PRESETS) map[c.id] = getCapePreviewDataUrl(c.id);
    return map;
  }, []);

  const wingPreviews = useMemo(() => {
    const map: Record<string, string | null> = {};
    for (const w of WING_PRESETS) map[w.id] = getWingPairPreviewUrl(w.id);
    return map;
  }, []);

  const updateSettings = <K extends keyof LauncherSettings>(key: K, value: LauncherSettings[K]) => {
    onChangeSettings({ ...settings, [key]: value });
  };

  const updateCosmetics = <K extends keyof CosmeticState>(key: K, value: CosmeticState[K]) => {
    onChangeCosmetics({ ...cosmetics, [key]: value });
  };

  const handleSkinFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        updateCosmetics('customSkinDataUrl', reader.result);
        setViewMode('front');
        onLog('INFO', 'Szafa', `Załadowano własny skin: ${file.name}.`);
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  const handleCapeFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        onChangeCosmetics({ ...cosmetics, capeId: 'custom', customCapeDataUrl: reader.result });
        setViewMode('back');
        onLog('INFO', 'Szafa', `Załadowano własną pelerynę: ${file.name}.`);
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  const effectiveModel: 'classic' | 'slim' =
    cosmetics.armModelOverride === 'auto'
      ? account?.model ?? 'classic'
      : cosmetics.armModelOverride;
  const effectiveSkinUrl = cosmetics.customSkinDataUrl || account?.skinUrl || null;

  const searchItems = useMemo(
    () => [
      { id: 'kill', label: 'Animacja zabójstwa', meta: 'PvP · Wizualne', go: 'pvp' as HubSection },
      { id: 'aurora', label: 'Niebo zorzy (fioletowo-zielone)', meta: 'Wizualne', go: 'visuals' as HubSection },
      { id: 'skin', label: 'Zmiana skina (.png)', meta: 'Szafa · Kosmetyki', go: 'wardrobe' as HubSection },
      { id: 'cape', label: 'Peleryny', meta: 'Szafa · Kosmetyki', go: 'wardrobe' as HubSection },
      { id: 'wings', label: 'Skrzydła', meta: 'Szafa · Kosmetyki', go: 'wardrobe' as HubSection },
      { id: 'aura', label: 'Aury i nakrycia głowy', meta: 'Szafa · Kosmetyki', go: 'wardrobe' as HubSection },
      { id: 'hud', label: 'Moduły HUD (12 kart)', meta: 'HUD', go: 'hud' as HubSection },
      { id: 'esc', label: 'Klasyczne menu ESC', meta: 'Różne', go: 'misc' as HubSection },
      { id: 'fps', label: 'FPS Boost & optymalizacja', meta: 'Różne', go: 'misc' as HubSection },
      { id: 'profiles', label: 'Profile i instancje', meta: 'Profile', go: 'profiles' as HubSection },
    ],
    [],
  );

  const filteredSearch = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return searchItems;
    return searchItems.filter(
      (i) => i.label.toLowerCase().includes(q) || i.meta.toLowerCase().includes(q),
    );
  }, [searchItems, searchQuery]);

  const handleSelectKill = (id: KillAnimationId) => {
    updateSettings('killAnimation', id);
    setKillPreviewTick((t) => t + 1);
    const label = KILL_ANIMATION_PRESETS.find((k) => k.id === id)?.label ?? id;
    onLog('INFO', 'Ametyst', `Ustawiono animację zabójstwa: ${label}.`);
  };

  return (
    <div
      className={`relative w-full h-full flex flex-col overflow-hidden ${
        embedded ? 'p-4' : 'px-5 sm:px-10 py-6'
      }`}
    >
      {/* Subtle embedded aurora layer when shown inside the Minecraft preview window */}
      {embedded && settings.auroraSky && (
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 overflow-hidden opacity-85"
        >
          <div className="aurora-band aurora-band-1" />
          <div className="aurora-band aurora-band-2" />
          <div className="aurora-rays" />
        </div>
      )}

      {/* Top back bar when inside a sub-panel or embedded screen */}
      {(section !== 'home' || onBack) && (
        <div className="relative z-20 flex items-center justify-between gap-3 shrink-0 mb-3">
          <button
            type="button"
            onClick={() => (section !== 'home' ? setSection('home') : onBack?.())}
            className="nav-morph inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.12] text-xs font-medium text-[#ede9fe] cursor-pointer"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            {section !== 'home' ? 'Ametyst' : backLabel}
          </button>

          {section !== 'home' && (
            <span className="text-[11px] font-mono uppercase tracking-[0.2em] text-[#c4b5fd]/80">
              {[...MAIN_TILES, ...UTILITY_TILES].find((t) => t.id === section)?.label}
            </span>
          )}
        </div>
      )}

      {/* ─── HOME HUB (Aurora-style 5 + 4 Glass Square Grid) ─── */}
      {section === 'home' && (
        <div
          key="hub-home"
          className="soft-view-in relative z-10 flex-1 min-h-0 flex flex-col items-center justify-center gap-6 sm:gap-8"
        >
          <div className="text-center">
            <h1
              className={`font-semibold tracking-[0.04em] text-[#faf8ff] drop-shadow-[0_6px_30px_rgba(167,139,250,0.45)] ${
                embedded ? 'text-2xl sm:text-3xl' : 'text-4xl sm:text-[52px]'
              }`}
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Ametyst
            </h1>
            <p className="text-[10px] font-mono uppercase tracking-[0.38em] text-[#6ee7b7]/80 mt-1">
              {settings.auroraSky ? 'aurora · client' : 'client'}
            </p>
          </div>

          {/* 5 Large Square Category Tiles */}
          <div
            className={`w-full flex flex-wrap items-center justify-center ${
              embedded ? 'gap-2.5 max-w-[540px]' : 'gap-4 sm:gap-5 max-w-[820px]'
            }`}
          >
            {MAIN_TILES.map((tile) => {
              const Icon = tile.icon;
              return (
                <button
                  key={tile.id}
                  type="button"
                  onClick={() => setSection(tile.id)}
                  className={`ametyst-tile group flex flex-col items-center justify-center gap-2.5 cursor-pointer ${
                    embedded
                      ? 'w-[86px] h-[86px] rounded-[18px]'
                      : 'w-[116px] h-[116px] sm:w-[138px] sm:h-[138px] rounded-[24px]'
                  }`}
                >
                  <Icon
                    className={`text-[#f7f5fa] group-hover:text-[#e9d5ff] transition-transform duration-200 group-hover:scale-110 ${
                      embedded ? 'w-6 h-6' : 'w-8 h-8 sm:w-9 sm:h-9'
                    }`}
                    strokeWidth={1.65}
                  />
                  <span
                    className={`font-medium tracking-tight text-[#dfd8ec] group-hover:text-white group-hover:font-semibold transition-all ${
                      embedded ? 'text-[11px]' : 'text-[13px]'
                    }`}
                  >
                    {tile.label}
                  </span>
                </button>
              );
            })}
          </div>

          {/* 4 Smaller Square Utility Tiles */}
          <div
            className={`flex flex-wrap items-center justify-center ${
              embedded ? 'gap-2' : 'gap-3'
            }`}
          >
            {UTILITY_TILES.map((tile) => {
              const Icon = tile.icon;
              return (
                <button
                  key={tile.id}
                  type="button"
                  onClick={() => setSection(tile.id)}
                  className={`ametyst-tile group flex flex-col items-center justify-center gap-1.5 cursor-pointer ${
                    embedded
                      ? 'w-[60px] h-[54px] rounded-[13px]'
                      : 'w-[78px] h-[70px] sm:w-[86px] sm:h-[76px] rounded-[16px]'
                  }`}
                >
                  <Icon
                    className={`text-[#d8d0e6] group-hover:text-[#a7f3d0] transition-colors ${
                      embedded ? 'w-4 h-4' : 'w-[18px] h-[18px]'
                    }`}
                    strokeWidth={1.7}
                  />
                  <span
                    className={`text-[#b7adc8] group-hover:text-white font-medium ${
                      embedded ? 'text-[9px]' : 'text-[11px]'
                    }`}
                  >
                    {tile.label}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* ─── PVP (KILL ANIMATION PICKER + LIVE PREVIEW) ─── */}
      {section === 'pvp' && (
        <div
          key="hub-pvp"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-3xl w-full mx-auto space-y-5 pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 space-y-4">
            <div className="flex items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold text-[#faf8ff]" style={{ fontFamily: 'var(--font-display)' }}>
                  Animacja zabójstwa
                </h2>
                <p className="text-xs text-[#9c92b0] mt-0.5">
                  Synchronizowana z config/void-client.json oraz pod menu ESC → Ametyst.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setKillPreviewTick((t) => t + 1)}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.1] text-xs text-[#e9d5ff] cursor-pointer"
              >
                <Play className="w-3 h-3 fill-current" />
                Odtwórz
              </button>
            </div>

            <KillAnimationPreview animId={settings.killAnimation} trigger={killPreviewTick} />

            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2.5">
              {KILL_ANIMATION_PRESETS.map((preset) => {
                const active = settings.killAnimation === preset.id;
                return (
                  <button
                    key={preset.id}
                    type="button"
                    onClick={() => handleSelectKill(preset.id)}
                    className={`p-3 rounded-xl text-left transition-all cursor-pointer border ${
                      active
                        ? 'bg-[#c4b5fd]/[0.16] border-[#c4b5fd]/60 shadow-[0_0_24px_rgba(167,139,250,0.18)]'
                        : 'bg-white/[0.025] border-white/[0.07] hover:bg-white/[0.06]'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-[#faf8ff]">{preset.label}</span>
                      <span
                        className="w-2 h-2 rounded-full shrink-0"
                        style={{ backgroundColor: preset.accent }}
                      />
                    </div>
                    <p className="text-[11px] text-[#9c92b0] mt-1 leading-snug">{preset.description}</p>
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* ─── VISUALS (AURORA SKY, KILL ANIM, MACOS GENIE, ESC STYLE) ─── */}
      {section === 'visuals' && (
        <div
          key="hub-visuals"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-2xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 divide-y divide-white/[0.07]">
            <label className="py-4 first:pt-1 flex items-center justify-between gap-5 cursor-pointer">
              <div>
                <div className="text-sm font-medium text-[#faf8ff] flex items-center gap-2">
                  <Sparkles className="w-3.5 h-3.5 text-[#6ee7b7]" />
                  Niebo zorzy (fioletowo-zielone)
                </div>
                <div className="text-xs text-[#9c92b0] mt-0.5">
                  Płynąca zorza polarna nad launcherem oraz w menu Minecrafta.
                </div>
              </div>
              <input
                type="checkbox"
                checked={settings.auroraSky}
                onChange={(e) => {
                  updateSettings('auroraSky', e.target.checked);
                  onLog('INFO', 'Ametyst', `Niebo zorzy: ${e.target.checked ? 'WŁĄCZONE' : 'WYŁĄCZONE'}.`);
                }}
                className="w-4 h-4 accent-[#6ee7b7] cursor-pointer shrink-0"
              />
            </label>

            <label className="py-4 flex items-center justify-between gap-5 cursor-pointer">
              <div>
                <div className="text-sm font-medium text-[#faf8ff]">Animacja okien macOS (Genie)</div>
                <div className="text-xs text-[#9c92b0] mt-0.5">
                  Płynny efekt wsysania i wysuwania przy wchodzeniu do każdego GUI.
                </div>
              </div>
              <input
                type="checkbox"
                checked={settings.enable3DTransitions}
                onChange={(e) => updateSettings('enable3DTransitions', e.target.checked)}
                className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
              />
            </label>

            <div className="py-4 flex flex-wrap items-center justify-between gap-3">
              <div>
                <div className="text-sm font-medium text-[#faf8ff]">Poświata tła</div>
                <div className="text-xs text-[#9c92b0] mt-0.5">Intensywność zorzy i cząsteczek.</div>
              </div>
              <div className="flex gap-4">
                {(
                  [
                    { id: 'low', label: 'Minimalne' },
                    { id: 'balanced', label: 'Standard' },
                    { id: 'ultra', label: 'Pełne' },
                  ] as const
                ).map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => updateSettings('blackHoleIntensity', item.id)}
                    className={`pb-0.5 text-xs border-b cursor-pointer transition-colors ${
                      settings.blackHoleIntensity === item.id
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8e859f] border-transparent hover:text-white'
                    }`}
                  >
                    {item.label}
                  </button>
                ))}
              </div>
            </div>

            <div className="py-4 last:pb-1 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium text-[#faf8ff]">Animacja zabójstwa</span>
                <button
                  type="button"
                  onClick={() => setSection('pvp')}
                  className="text-xs text-[#c4b5fd] hover:underline cursor-pointer"
                >
                  Podgląd →
                </button>
              </div>
              <div className="flex flex-wrap gap-3">
                {KILL_ANIMATION_PRESETS.map((k) => (
                  <button
                    key={k.id}
                    type="button"
                    onClick={() => handleSelectKill(k.id)}
                    className={`pb-0.5 text-xs border-b cursor-pointer transition-colors ${
                      settings.killAnimation === k.id
                        ? 'text-white border-[#6ee7b7] font-medium'
                        : 'text-[#8e859f] border-transparent hover:text-white'
                    }`}
                  >
                    {k.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* ─── HUD (12 MODULE TOGGLES) ─── */}
      {section === 'hud' && (
        <div
          key="hub-hud"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-2xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 space-y-4">
            <h2 className="text-base font-semibold text-[#faf8ff]" style={{ fontFamily: 'var(--font-display)' }}>
              Moduły HUD (Prawy Shift)
            </h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2.5">
              {HUD_TOGGLES.map((m) => {
                const on = hudModules[m.key];
                return (
                  <button
                    key={m.key}
                    type="button"
                    onClick={() => setHudModules((prev) => ({ ...prev, [m.key]: !prev[m.key] }))}
                    className={`p-3 rounded-xl border flex items-center justify-between gap-2 transition-all cursor-pointer ${
                      on
                        ? 'bg-[#c4b5fd]/[0.16] border-[#c4b5fd]/45 text-white'
                        : 'bg-white/[0.025] border-white/[0.07] text-[#8e859f]'
                    }`}
                  >
                    <span className="text-xs font-medium">{m.label}</span>
                    <span
                      className={`w-6 h-3.5 rounded-full relative transition-colors ${
                        on ? 'bg-[#a78bfa]' : 'bg-white/[0.12]'
                      }`}
                    >
                      <span
                        className={`absolute top-0.5 w-2.5 h-2.5 rounded-full bg-white transition-all ${
                          on ? 'left-3' : 'left-0.5'
                        }`}
                      />
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* ─── PLAYER QUICK PANEL ─── */}
      {section === 'player' && (
        <div
          key="hub-player"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 space-y-5">
            <div className="flex items-center justify-between gap-4">
              <div>
                <h2 className="text-base font-semibold text-[#faf8ff]" style={{ fontFamily: 'var(--font-display)' }}>
                  {account ? account.name : 'Brak zalogowanego konta'}
                </h2>
                <p className="text-xs text-[#9c92b0] mt-0.5">
                  Model: {effectiveModel === 'slim' ? 'Slim (Alex)' : 'Classic (Steve)'} · Peleryna: {cosmetics.capeId}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSection('wardrobe')}
                className="btn-amethyst px-4 py-2 rounded-xl text-xs font-semibold cursor-pointer"
              >
                Otwórz Szafę
              </button>
            </div>

            <div className="flex flex-wrap gap-3 pt-4 border-t border-white/[0.08]">
              {(['auto', 'classic', 'slim'] as const).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => updateCosmetics('armModelOverride', m)}
                  className={`pb-0.5 text-xs border-b cursor-pointer ${
                    cosmetics.armModelOverride === m
                      ? 'text-white border-[#c4b5fd] font-medium'
                      : 'text-[#8e859f] border-transparent hover:text-white'
                  }`}
                >
                  {m === 'auto' ? 'Auto' : m === 'classic' ? 'Classic' : 'Slim'}
                </button>
              ))}
              <button
                type="button"
                onClick={onOpenLogin}
                className="ml-auto inline-flex items-center gap-1.5 text-xs text-[#c4b5fd] hover:text-white cursor-pointer"
              >
                <LogIn className="w-3.5 h-3.5" />
                Zarządzaj kontem
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ─── MISC (ESC GUI, FPS BOOST, EXPORT) ─── */}
      {section === 'misc' && (
        <div
          key="hub-misc"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-2xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 divide-y divide-white/[0.07]">
            <label className="py-4 first:pt-1 flex items-center justify-between gap-5 cursor-pointer">
              <div>
                <div className="text-sm font-medium text-[#faf8ff]">FPS Boost &amp; szybki start</div>
                <div className="text-xs text-[#9c92b0] mt-0.5">
                  Sodium, Lithium, FerriteCore, EntityCulling i flagi G1GC.
                </div>
              </div>
              <input
                type="checkbox"
                checked={settings.enableFpsBoost}
                onChange={(e) => updateSettings('enableFpsBoost', e.target.checked)}
                className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
              />
            </label>

            <label className="py-4 flex items-center justify-between gap-5 cursor-pointer">
              <div>
                <div className="text-sm font-medium text-[#faf8ff]">Klasyczne menu ESC</div>
                <div className="text-xs text-[#9c92b0] mt-0.5">
                  Wyłącz, aby używać kompaktowego menu ESC Ametyst z przyciskiem „Ametyst”.
                </div>
              </div>
              <input
                type="checkbox"
                checked={settings.classicEscGui}
                onChange={(e) => updateSettings('classicEscGui', e.target.checked)}
                className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
              />
            </label>

            <div className="py-4 last:pb-1 flex items-center justify-between gap-4">
              <div>
                <div className="text-sm font-medium text-[#faf8ff]">Paczka moda Fabric</div>
                <div className="text-xs text-[#9c92b0] mt-0.5">
                  Eksportuj źródła z aktualną konfiguracją HUD i Ametyst.
                </div>
              </div>
              <button
                type="button"
                onClick={() => {
                  downloadVoidFabricMod(hudModules);
                  onLog('INFO', 'Ametyst', 'Pobrano projekt moda Fabric z konfiguracją Ametyst.');
                }}
                className="btn-amethyst px-3.5 py-2 rounded-xl text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer shrink-0"
              >
                <Download className="w-3.5 h-3.5" />
                Pobierz .zip
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ─── WARDROBE / SZAFA (FULL SKIN, CAPES, WINGS, AURAS, HEAD) ─── */}
      {section === 'wardrobe' && (
        <div
          key="hub-wardrobe"
          className={`soft-view-in relative z-10 flex-1 min-h-0 grid gap-4 overflow-hidden ${
            embedded ? 'grid-cols-1 md:grid-cols-[200px_1fr]' : 'grid-cols-1 lg:grid-cols-[360px_1fr]'
          }`}
        >
          {/* Left: 3D Live Skin Viewer */}
          <div className="glass-dock rounded-2xl flex flex-col overflow-hidden min-h-[210px]">
            <div className="flex-1 min-h-[140px] relative">
              <SkinViewer3D
                skinUrl={effectiveSkinUrl}
                capeUrl={account?.capeUrl ?? null}
                capePreset={cosmetics.capeId}
                customCapeDataUrl={cosmetics.customCapeDataUrl}
                headAccessory={cosmetics.headAccessory}
                wings={cosmetics.wings}
                aura={cosmetics.aura}
                model={effectiveModel}
                pose={pose}
                loggedIn={Boolean(account) || Boolean(cosmetics.customSkinDataUrl)}
                cameraYawPreset={viewMode}
              />
            </div>
            <div className="px-3 py-2.5 border-t border-white/[0.08] flex flex-wrap items-center justify-between gap-2 text-[11px]">
              <div className="flex gap-1">
                {(['front', 'back', 'auto'] as const).map((m) => (
                  <button
                    key={m}
                    type="button"
                    onClick={() => setViewMode(m)}
                    className={`inline-flex items-center gap-1 px-2 py-1 rounded-md cursor-pointer ${
                      viewMode === m ? 'bg-white/[0.1] text-white' : 'text-[#8e859f] hover:text-white'
                    }`}
                  >
                    <Eye className="w-3 h-3" />
                    {m === 'front' ? 'Przód' : m === 'back' ? 'Tył' : 'Obrót'}
                  </button>
                ))}
              </div>
              <div className="flex gap-1">
                {POSES.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => {
                      setPose(p.id);
                      if (p.id === 'wave' && viewMode === 'back') setViewMode('front');
                    }}
                    className={`px-1.5 py-1 rounded-md cursor-pointer ${
                      pose === p.id ? 'bg-white/[0.1] text-white' : 'text-[#8e859f] hover:text-white'
                    }`}
                  >
                    {p.label}
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* Right: Full Cosmetics Editor */}
          <div className="glass-dock rounded-2xl flex flex-col min-h-0 overflow-hidden">
            <div className="px-4 pt-3.5 pb-2.5 border-b border-white/[0.08] flex flex-wrap items-center justify-between gap-2 shrink-0">
              <div className="flex items-center gap-4">
                {(
                  [
                    { id: 'capes', label: `Peleryny (${CAPE_PRESETS.length})` },
                    { id: 'wings', label: `Skrzydła (${WING_PRESETS.length - 1})` },
                    { id: 'style', label: 'Skin, aura i dodatki' },
                  ] as const
                ).map((t) => (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => setWardrobeTab(t.id)}
                    className={`pb-1 text-xs border-b transition-colors cursor-pointer ${
                      wardrobeTab === t.id
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8e859f] border-transparent hover:text-white'
                    }`}
                  >
                    {t.label}
                  </button>
                ))}
              </div>
              <button
                type="button"
                onClick={() => {
                  onChangeCosmetics(DEFAULT_COSMETICS);
                  onLog('INFO', 'Szafa', 'Przywrócono domyślne kosmetyki.');
                }}
                className="inline-flex items-center gap-1 text-[11px] text-[#8e859f] hover:text-white cursor-pointer"
              >
                <RotateCcw className="w-3 h-3" />
                Resetuj
              </button>
            </div>

            <div className="flex-1 overflow-y-auto p-4 space-y-4">
              {wardrobeTab === 'capes' && (
                <div className="space-y-3">
                  <div className="flex justify-end">
                    <input
                      ref={capeInputRef}
                      type="file"
                      accept="image/png"
                      className="hidden"
                      onChange={handleCapeFile}
                    />
                    <button
                      type="button"
                      onClick={() => capeInputRef.current?.click()}
                      className="inline-flex items-center gap-1.5 text-xs text-[#d8cbff] hover:text-white cursor-pointer"
                    >
                      <Upload className="w-3.5 h-3.5" />
                      Wgraj własną pelerynę (.png)
                    </button>
                  </div>
                  <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2.5">
                    {CAPE_PRESETS.map((cape) => {
                      const active = cosmetics.capeId === cape.id;
                      const previewUrl =
                        cape.id === 'official' ? account?.capeUrl ?? null : capePreviews[cape.id];
                      const disabled = cape.id === 'official' && !account?.capeUrl;
                      return (
                        <button
                          key={cape.id}
                          type="button"
                          disabled={disabled}
                          onClick={() => {
                            updateCosmetics('capeId', cape.id);
                            if (cape.id !== 'none') setViewMode('back');
                          }}
                          className={`p-2 rounded-xl text-left transition-all cursor-pointer disabled:opacity-40 ${
                            active
                              ? 'bg-[#c4b5fd]/[0.16] ring-1 ring-[#c4b5fd]/65'
                              : 'bg-white/[0.025] hover:bg-white/[0.06]'
                          }`}
                        >
                          <div className="h-16 rounded-md bg-[#09070e] flex items-center justify-center p-1.5 mb-1.5">
                            {previewUrl ? (
                              <img
                                src={previewUrl}
                                alt={cape.name}
                                className={`h-full w-auto aspect-[10/16] rounded-[2px] object-cover ${
                                  cape.id === 'official' ? 'pixelated' : ''
                                }`}
                              />
                            ) : (
                              <Ban className="w-3.5 h-3.5 text-[#6a617a]" />
                            )}
                          </div>
                          <div className="text-[11px] font-medium text-[#f7f5fa] truncate">{cape.name}</div>
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {wardrobeTab === 'wings' && (
                <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2.5">
                  {WING_PRESETS.map((w) => {
                    const active = cosmetics.wings === w.id;
                    const previewUrl = wingPreviews[w.id];
                    return (
                      <button
                        key={w.id}
                        type="button"
                        onClick={() => {
                          updateCosmetics('wings', w.id);
                          if (w.id !== 'none') setViewMode('back');
                        }}
                        className={`p-2 rounded-xl text-left transition-all cursor-pointer ${
                          active
                            ? 'bg-[#c4b5fd]/[0.16] ring-1 ring-[#c4b5fd]/65'
                            : 'bg-white/[0.025] hover:bg-white/[0.06]'
                        }`}
                      >
                        <div className="h-14 rounded-md bg-[#09070e] flex items-center justify-center p-1 mb-1.5">
                          {previewUrl ? (
                            <img src={previewUrl} alt={w.label} className="w-full h-full object-contain pixelated" />
                          ) : (
                            <Ban className="w-3.5 h-3.5 text-[#6a617a]" />
                          )}
                        </div>
                        <div className="text-[11px] font-medium text-[#f7f5fa] truncate">{w.label}</div>
                      </button>
                    );
                  })}
                </div>
              )}

              {wardrobeTab === 'style' && (
                <div className="divide-y divide-white/[0.07]">
                  <div className="py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <span className="text-xs font-medium text-[#faf8ff]">Własny skin (.png)</span>
                    <div className="flex items-center gap-3">
                      <input
                        ref={skinInputRef}
                        type="file"
                        accept="image/png"
                        className="hidden"
                        onChange={handleSkinFile}
                      />
                      <button
                        type="button"
                        onClick={() => skinInputRef.current?.click()}
                        className="btn-amethyst px-3 py-1.5 rounded-lg text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer"
                      >
                        <Upload className="w-3.5 h-3.5" />
                        Zmień skin
                      </button>
                      {cosmetics.customSkinDataUrl && (
                        <button
                          type="button"
                          onClick={() => updateCosmetics('customSkinDataUrl', null)}
                          className="text-xs text-[#9c92b0] hover:text-rose-200 cursor-pointer"
                        >
                          Cofnij
                        </button>
                      )}
                    </div>
                  </div>

                  <div className="py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <span className="text-xs font-medium text-[#faf8ff]">Model ramion</span>
                    <div className="flex gap-4">
                      {(['auto', 'classic', 'slim'] as const).map((m) => (
                        <button
                          key={m}
                          type="button"
                          onClick={() => updateCosmetics('armModelOverride', m)}
                          className={`pb-0.5 text-xs border-b cursor-pointer ${
                            cosmetics.armModelOverride === m
                              ? 'text-white border-[#c4b5fd] font-medium'
                              : 'text-[#8e859f] border-transparent hover:text-white'
                          }`}
                        >
                          {m === 'auto' ? 'Auto' : m === 'classic' ? 'Classic' : 'Slim'}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <span className="text-xs font-medium text-[#faf8ff]">Aura</span>
                    <div className="flex gap-4">
                      {AURA_ITEMS.map((item) => (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => updateCosmetics('aura', item.id)}
                          className={`pb-0.5 text-xs border-b cursor-pointer ${
                            cosmetics.aura === item.id
                              ? 'text-white border-[#6ee7b7] font-medium'
                              : 'text-[#8e859f] border-transparent hover:text-white'
                          }`}
                        >
                          {item.label}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <span className="text-xs font-medium text-[#faf8ff]">Nakrycie głowy 3D</span>
                    <div className="flex flex-wrap gap-4">
                      {HEAD_ITEMS.map((item) => (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => {
                            updateCosmetics('headAccessory', item.id);
                            if (item.id !== 'none') setViewMode('front');
                          }}
                          className={`pb-0.5 text-xs border-b cursor-pointer ${
                            cosmetics.headAccessory === item.id
                              ? 'text-white border-[#c4b5fd] font-medium'
                              : 'text-[#8e859f] border-transparent hover:text-white'
                          }`}
                        >
                          {item.label}
                        </button>
                      ))}
                    </div>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* ─── SEARCH ─── */}
      {section === 'search' && (
        <div
          key="hub-search"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 space-y-4">
            <div className="relative flex items-center">
              <Search className="w-4 h-4 text-[#8e859f] absolute left-0 pointer-events-none" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Szukaj modułu, animacji zabójstwa, zorzy, skina..."
                className="w-full pl-6 py-2 bg-transparent border-0 border-b border-white/[0.14] focus:border-[#c4b5fd] text-sm text-white placeholder:text-[#786f88] focus:outline-none"
              />
            </div>
            <div className="divide-y divide-white/[0.06]">
              {filteredSearch.map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setSection(item.go)}
                  className="w-full py-3 flex items-center justify-between text-left hover:text-white text-[#e4ddf2] transition-colors cursor-pointer"
                >
                  <span className="text-xs font-medium">{item.label}</span>
                  <span className="text-[11px] font-mono text-[#8e859f]">{item.meta}</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* ─── FRIENDS / ACCOUNTS ─── */}
      {section === 'friends' && (
        <div
          key="hub-friends"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-sm font-semibold text-[#faf8ff]">Znajomi i konto</h2>
                <p className="text-xs text-[#9c92b0] mt-0.5">
                  {account ? `Aktywne konto: ${account.name}` : 'Zaloguj się, aby połączyć konto Microsoft.'}
                </p>
              </div>
              <button
                type="button"
                onClick={onOpenLogin}
                className="btn-amethyst px-3.5 py-1.5 rounded-lg text-xs font-semibold cursor-pointer"
              >
                {account ? 'Zmień konto' : 'Zaloguj'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ─── PROFILES ─── */}
      {section === 'profiles' && (
        <div
          key="hub-profiles"
          className="soft-view-in relative z-10 flex-1 min-h-0 overflow-y-auto max-w-xl w-full mx-auto pb-4"
        >
          <div className="glass-dock rounded-2xl p-5 divide-y divide-white/[0.06]">
            {profiles.map((p) => {
              const active = p.id === selectedProfile.id;
              return (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => onSelectProfile(p)}
                  className="w-full py-3 flex items-center justify-between gap-3 text-left cursor-pointer hover:bg-white/[0.03] px-2 rounded-lg transition-colors"
                >
                  <div>
                    <div className={`text-sm font-medium ${active ? 'text-[#e9d5ff]' : 'text-[#e4ddf2]'}`}>
                      {p.name}
                    </div>
                    <div className="text-[11px] font-mono text-[#8e859f]">
                      {p.version} · {p.loader}
                    </div>
                  </div>
                  {active && <Check className="w-4 h-4 text-[#6ee7b7]" />}
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
