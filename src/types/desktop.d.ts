import type { LoaderType, LogLevel, MinecraftAccount } from './launcher';

export interface DesktopLaunchPayload {
  version: string;
  versionType?: 'release' | 'snapshot';
  loader: LoaderType;
  ramGb: number;
  resolution: string;
  jvmArgs?: string;
  gameDir: string;
  expectedAccountId?: string;
  expectedAccountName?: string;
  profileId?: string;
  enableVoidGui?: boolean;
  enableFpsBoost?: boolean;
  autoUpdateMods?: boolean;
  classicEscGui?: boolean;
  auroraSky?: boolean;
  auroraStyle?: string;
  auroraIntensity?: number;
  auroraHeight?: number;
  auroraSpeed?: number;
  killAnimation?: string;
  genieAnimations?: boolean;
  jumpCirclesEnabled?: boolean;
  jumpCircleStyle?: string;
  jumpCircleSize?: number;
  jumpCircleDuration?: number;
  targetGlowEffect?: string;
  cosmetics?: {
    capeId: string;
    customCapeDataUrl: string | null;
    headAccessory: string;
    wings: string;
    aura: string;
  };
  voidModBundleBase64?: string;
  mods: Array<{
    project_id: string;
    slug?: string;
    title?: string;
    filename?: string;
    downloadUrl?: string;
  }>;
}

export interface ModUpdateItem {
  projectId: string | null;
  oldFilename: string;
  newFilename: string;
  versionNumber: string;
  gameVersion?: string;
  loader?: string;
  downloadUrl?: string;
}

export interface ModUpdateResult {
  ok: boolean;
  busy?: boolean;
  offline?: boolean;
  skippedRunning?: boolean;
  checked: number;
  updated: ModUpdateItem[];
  pendingUpdates: Array<{
    projectId: string | null;
    oldFilename: string;
    newFilename: string;
    versionNumber: string;
  }>;
  checkedAt: number;
  error?: string;
}

export interface SingularityDesktopBridge {
  isDesktop: true;
  restoreSession: () => Promise<MinecraftAccount | null>;
  loadState: () => Promise<Record<string, unknown> | null>;
  saveState: (state: Record<string, unknown>) => Promise<{ ok: boolean }>;
  loginMicrosoft: () => Promise<MinecraftAccount>;
  logout: () => Promise<{ ok: boolean }>;
  openModsFolder: (
    gameDir: string,
    version?: string,
    loader?: LoaderType,
    profileId?: string,
  ) => Promise<string>;
  stopMinecraft: () => Promise<{ stopped: boolean }>;
  launchMinecraft: (payload: DesktopLaunchPayload) => Promise<{ ok: boolean; root: string }>;
  checkModUpdates: (payload: {
    gameDir: string;
    version: string;
    loader: LoaderType;
    profileId?: string;
    mods: Array<{ project_id: string; filename?: string }>;
  }) => Promise<ModUpdateResult>;
  onModsUpdated: (
    cb: (data: {
      profileId: string | null;
      version: string;
      loader: LoaderType;
      updated: ModUpdateItem[];
      checkedAt: number;
    }) => void,
  ) => () => void;
  onProgress: (
    cb: (data: { stage: string; percent: number; running?: boolean; closed?: boolean }) => void,
  ) => () => void;
  onLog: (cb: (data: { level: LogLevel; source: string; message: string }) => void) => () => void;
}

declare global {
  interface Window {
    singularityDesktop?: SingularityDesktopBridge;
  }
}

export {};
