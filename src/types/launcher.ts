export type TabId = 'play' | 'mods' | 'cosmetics' | 'logs' | 'settings';

export type SkinPose = 'idle' | 'walk' | 'wave';

export type CapePresetId =
  | 'none'
  | 'official'
  | 'horizon'
  | 'quasar'
  | 'obsidian'
  | 'migrator'
  | 'creeper'
  | 'phoenix'
  | 'amethyst'
  | 'aurora'
  | 'blizzard'
  | 'eclipse'
  | 'enderman'
  | 'nether'
  | 'diamond'
  | 'sakura'
  | 'emerald'
  | 'galaxy'
  | 'custom';

export type HeadAccessoryId = 'none' | 'halo' | 'crown' | 'visor';
export type WingsId =
  | 'none'
  | 'bp_energy'
  | 'bp_midnight'
  | 'bp_crimson'
  | 'bp_emerald'
  | 'bp_cyber'
  | 'bp_void_arch'
  | 'bp_monster'
  | 'bp_ice_volt'
  | 'void_wings'
  | 'ice_wings'
  | 'blazing_angel'
  | 'blazing_demon'
  | 'blazing_gold'
  | 'bp_dragon'
  | 'bp_galaxy'
  | 'bp_ice'
  | 'bp_sakura'
  | 'bp_gold';
export type AuraId = 'none' | 'ice_ring' | 'stardust';

export interface CosmeticState {
  capeId: CapePresetId;
  customCapeDataUrl: string | null;
  customSkinDataUrl: string | null;
  headAccessory: HeadAccessoryId;
  wings: WingsId;
  aura: AuraId;
  armModelOverride: 'auto' | 'classic' | 'slim';
}

export interface MinecraftAccount {
  id: string;
  name: string;
  model: 'classic' | 'slim';
  skinUrl: string | null;
  capeUrl: string | null;
  authMethod: 'microsoft';
  loggedInAt: number;
  offlineFallback?: boolean;
}

export interface ModrinthHit {
  project_id: string;
  slug: string;
  title: string;
  description: string;
  author: string;
  categories: string[];
  display_categories?: string[];
  versions: string[];
  downloads: number;
  follows: number;
  icon_url: string | null;
  date_created: string;
  date_modified: string;
  latest_version?: string;
  license?: string;
  project_type: 'mod' | 'shader' | 'resourcepack' | 'modpack';
  client_side?: string;
  server_side?: string;
}

export interface ModrinthVersionFile {
  url: string;
  filename: string;
  primary: boolean;
  size: number;
}

export interface ModrinthVersion {
  id: string;
  project_id: string;
  name: string;
  version_number: string;
  game_versions: string[];
  loaders: string[];
  version_type: 'release' | 'beta' | 'alpha';
  downloads: number;
  date_published: string;
  files: ModrinthVersionFile[];
}

export interface InstalledMod {
  project_id: string;
  slug: string;
  title: string;
  author: string;
  icon_url: string | null;
  project_type: 'mod' | 'shader' | 'resourcepack' | 'modpack';
  versionLabel: string;
  loader: string;
  enabled: boolean;
  installedAt: number;
  downloadUrl?: string;
  filename?: string;
}

export type LogLevel = 'INFO' | 'WARN' | 'ERROR' | 'MODS' | 'GAME';

export interface LauncherLog {
  id: string;
  timestamp: string;
  level: LogLevel;
  source: string;
  message: string;
}

export type LoaderType = 'fabric' | 'neoforge' | 'forge' | 'quilt' | 'vanilla';

export type ProfileIconId = 'sparkles' | 'sword' | 'compass' | 'cpu' | 'flame' | 'box';
export type ProfileAccentId = 'sky' | 'indigo' | 'emerald' | 'amber' | 'rose' | 'violet';

export interface GameProfile {
  id: string;
  name: string;
  version: string;
  versionType?: 'release' | 'snapshot';
  loader: LoaderType;
  lastPlayed?: string;
  icon?: ProfileIconId;
  accent?: ProfileAccentId;
  ramGb?: number;
  isCustom?: boolean;
}

export type KillAnimationId =
  | 'none'
  | 'amethyst_burst'
  | 'lightning'
  | 'particles'
  | 'shockwave'
  | 'dissolve';

export const KILL_ANIMATION_PRESETS: Array<{
  id: KillAnimationId;
  label: string;
  description: string;
  accent: string;
}> = [
  { id: 'none', label: 'Brak', description: 'Domyślna animacja Minecrafta', accent: '#6b627d' },
  { id: 'amethyst_burst', label: 'Rozbłysk ametystu', description: 'Fioletowe kryształy i błysk po zabójstwie', accent: '#c4b5fd' },
  { id: 'lightning', label: 'Piorun', description: 'Pionowe uderzenie bez obrażeń terenu', accent: '#e9d5ff' },
  { id: 'particles', label: 'Zorza pyłu', description: 'Fioletowo-zielone iskry zorzy', accent: '#6ee7b7' },
  { id: 'shockwave', label: 'Fala uderzeniowa', description: 'Rozszerzający się pierścień wokół celu', accent: '#a78bfa' },
  { id: 'dissolve', label: 'Rozpuszczenie', description: 'Cichy zanik w gwiezdnej mgle', accent: '#86efac' },
];

export type JumpCircleStyleId =
  | 'amethyst_ring'
  | 'aurora'
  | 'neon_violet'
  | 'crystal_white'
  | 'emerald';

export const JUMP_CIRCLE_PRESETS: Array<{
  id: JumpCircleStyleId;
  label: string;
  color: string;
  glow: string;
}> = [
  { id: 'amethyst_ring', label: 'Ametystowy', color: '#c4b5fd', glow: '#8b5cf6' },
  { id: 'aurora', label: 'Zorza', color: '#6ee7b7', glow: '#a78bfa' },
  { id: 'neon_violet', label: 'Neon fiolet', color: '#d946ef', glow: '#9333ea' },
  { id: 'crystal_white', label: 'Kryształ', color: '#e2e8f0', glow: '#93c5fd' },
  { id: 'emerald', label: 'Szmaragd', color: '#34d399', glow: '#059669' },
];

export type TargetGlowId =
  | 'none'
  | 'birds'
  | 'cards'
  | 'wind'
  | 'dust'
  | 'flames'
  | 'amethyst_shards'
  | 'aurora_ring'
  | 'stars'
  | 'butterflies';

export const TARGET_GLOW_PRESETS: Array<{
  id: TargetGlowId;
  label: string;
  description: string;
  accent: string;
}> = [
  { id: 'none', label: 'Brak', description: 'Bez efektu wokół trafionego celu', accent: '#6b627d' },
  { id: 'birds', label: 'Ptaki', description: 'Białe ptaki krążące wokół gracza', accent: '#e2e8f0' },
  { id: 'cards', label: 'Karty', description: 'Obracające się karty do gry wokół celu', accent: '#f472b6' },
  { id: 'wind', label: 'Wiatr', description: 'Spiralne podmuchy powietrza', accent: '#bae6fd' },
  { id: 'dust', label: 'Piasek / Pył', description: 'Wirująca chmura pyłu i piasku', accent: '#d6b48c' },
  { id: 'flames', label: 'Płomienie', description: 'Kręcące się płomienie ognia', accent: '#fb923c' },
  { id: 'amethyst_shards', label: 'Kryształy ametystu', description: 'Odłamki ametystu na orbicie', accent: '#c4b5fd' },
  { id: 'aurora_ring', label: 'Pierścień zorzy', description: 'Fioletowo-zielona wstęga zorzy', accent: '#6ee7b7' },
  { id: 'stars', label: 'Gwiazdy', description: 'Migoczące gwiazdy krążące wokół celu', accent: '#fde047' },
  { id: 'butterflies', label: 'Motyle', description: 'Świetliste motyle nad trafionym graczem', accent: '#a78bfa' },
];

export type AuroraStyleId =
  | 'violet_mint'
  | 'emerald'
  | 'cosmic'
  | 'rose'
  | 'gold';

export const AURORA_STYLE_PRESETS: Array<{
  id: AuroraStyleId;
  label: string;
  colors: [string, string];
}> = [
  { id: 'violet_mint', label: 'Fiolet i mięta', colors: ['#a78bfa', '#6ee7b7'] },
  { id: 'emerald', label: 'Szmaragd', colors: ['#34d399', '#38bdf8'] },
  { id: 'cosmic', label: 'Kosmos', colors: ['#6366f1', '#f472b6'] },
  { id: 'rose', label: 'Róż', colors: ['#f472b6', '#c4b5fd'] },
  { id: 'gold', label: 'Złoto', colors: ['#fbbf24', '#c4b5fd'] },
];

export interface LauncherSettings {
  ramGb: number;
  resolution: '1280x720' | '1920x1080' | '2560x1440' | 'fullscreen';
  defaultLoader: LoaderType;
  jvmArgs: string;
  gameDir: string;
  blackHoleIntensity: 'low' | 'balanced' | 'ultra';
  enable3DTransitions: boolean;
  autoSwitchLogs: boolean;
  enableVoidGui: boolean;
  enableFpsBoost: boolean;
  autoUpdateMods: boolean;
  classicEscGui: boolean;
  auroraSky: boolean;
  auroraStyle: AuroraStyleId;
  auroraIntensity: number;
  auroraHeight: number;
  auroraSpeed: number;
  killAnimation: KillAnimationId;
  jumpCirclesEnabled: boolean;
  jumpCircleStyle: JumpCircleStyleId;
  jumpCircleSize: number;
  jumpCircleDuration: number;
  targetGlowEffect: TargetGlowId;
}

export const DEFAULT_SETTINGS: LauncherSettings = {
  ramGb: 4,
  resolution: '1920x1080',
  defaultLoader: 'fabric',
  jvmArgs:
    '-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=60 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:+UseStringDeduplication',
  gameDir: '~/Ametyst/instances/default',
  blackHoleIntensity: 'balanced',
  enable3DTransitions: true,
  autoSwitchLogs: false,
  enableVoidGui: true,
  enableFpsBoost: true,
  autoUpdateMods: true,
  classicEscGui: false,
  auroraSky: true,
  auroraStyle: 'violet_mint',
  auroraIntensity: 0.85,
  auroraHeight: 62,
  auroraSpeed: 1.0,
  killAnimation: 'amethyst_burst',
  jumpCirclesEnabled: true,
  jumpCircleStyle: 'amethyst_ring',
  jumpCircleSize: 1.0,
  jumpCircleDuration: 1.2,
  targetGlowEffect: 'birds',
};

export const GAME_PROFILES: GameProfile[] = [
  {
    id: 'fabric-1-21-4',
    name: 'Główny profil',
    version: '1.21.4',
    loader: 'fabric',
    lastPlayed: 'Dzisiaj',
    icon: 'sparkles',
    accent: 'violet',
  },
  {
    id: 'neoforge-1-21-1',
    name: 'Technologia',
    version: '1.21.1',
    loader: 'neoforge',
    lastPlayed: '2 dni temu',
    icon: 'cpu',
    accent: 'indigo',
  },
  {
    id: 'forge-1-20-1',
    name: 'Przygoda',
    version: '1.20.1',
    loader: 'forge',
    lastPlayed: 'Tydzień temu',
    icon: 'compass',
    accent: 'amber',
  },
  {
    id: 'vanilla-1-21-4',
    name: 'Czysta gra',
    version: '1.21.4',
    loader: 'vanilla',
    icon: 'box',
    accent: 'emerald',
  },
];
