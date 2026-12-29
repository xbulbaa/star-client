import { useMemo, useRef, useState } from 'react';
import { Upload, RotateCcw, Eye, LogIn, Ban } from 'lucide-react';
import { FloatingCard3D } from './FloatingCard3D';
import { SkinViewer3D } from './SkinViewer3D';
import { CAPE_PRESETS, DEFAULT_COSMETICS, getCapePreviewDataUrl } from '../utils/cosmetics';
import { WING_PRESETS, getWingPairPreviewUrl } from '../utils/wingTextures';
import type {
  AuraId,
  CosmeticState,
  HeadAccessoryId,
  LauncherSettings,
  MinecraftAccount,
  SkinPose,
} from '../types/launcher';

interface CosmeticsTabProps {
  account: MinecraftAccount | null;
  cosmetics: CosmeticState;
  settings: LauncherSettings;
  onChangeCosmetics: (next: CosmeticState) => void;
  onOpenLogin: () => void;
  onLog: (level: 'INFO' | 'WARN', source: string, message: string) => void;
}

const POSES: Array<{ id: SkinPose; label: string }> = [
  { id: 'idle', label: 'Spoczynek' },
  { id: 'walk', label: 'Chód' },
  { id: 'wave', label: 'Machanie' },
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

export function CosmeticsTab({
  account,
  cosmetics,
  settings,
  onChangeCosmetics,
  onOpenLogin,
  onLog,
}: CosmeticsTabProps) {
  const [pose, setPose] = useState<SkinPose>('idle');
  const [viewMode, setViewMode] = useState<'front' | 'back' | 'auto'>('back');
  const capeInputRef = useRef<HTMLInputElement>(null);
  const skinInputRef = useRef<HTMLInputElement>(null);

  const capePreviews = useMemo(() => {
    const map: Record<string, string | null> = {};
    for (const cape of CAPE_PRESETS) {
      map[cape.id] = getCapePreviewDataUrl(cape.id);
    }
    return map;
  }, []);

  const wingPreviews = useMemo(() => {
    const map: Record<string, string | null> = {};
    for (const wing of WING_PRESETS) {
      map[wing.id] = getWingPairPreviewUrl(wing.id);
    }
    return map;
  }, []);

  const activeCapeMeta =
    cosmetics.capeId === 'custom'
      ? { id: 'custom', name: 'Własna PNG', description: 'Przesłany plik peleryny', swatch: 'linear-gradient(135deg, #0f172a, #1e293b)' }
      : CAPE_PRESETS.find((c) => c.id === cosmetics.capeId) ?? CAPE_PRESETS[0];

  const activeCapeThumb =
    cosmetics.capeId === 'custom'
      ? cosmetics.customCapeDataUrl
      : cosmetics.capeId === 'official'
        ? account?.capeUrl ?? null
        : capePreviews[cosmetics.capeId] ?? null;

  const update = <K extends keyof CosmeticState>(key: K, value: CosmeticState[K]) => {
    onChangeCosmetics({ ...cosmetics, [key]: value });
  };

  const handleCapeFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        onChangeCosmetics({
          ...cosmetics,
          capeId: 'custom',
          customCapeDataUrl: reader.result,
        });
        setViewMode('back');
        onLog('INFO', 'Cosmetics', `Załadowano własną pelerynę: ${file.name}.`);
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  const handleSkinFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        onChangeCosmetics({
          ...cosmetics,
          customSkinDataUrl: reader.result,
        });
        setViewMode('front');
        onLog('INFO', 'Cosmetics', `Załadowano własny plik skina: ${file.name}.`);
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

  return (
    <div className="w-full h-full flex items-stretch justify-center px-4 md:px-8 pb-5 pt-2 overflow-hidden min-h-0">
      <div className="w-full max-w-[1160px] h-full min-h-0 grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch overflow-y-auto lg:overflow-hidden">
        {/* Left: Live 3D Skin Showcase */}
        <div className="lg:col-span-5 flex flex-col min-h-[400px] lg:min-h-0 lg:h-full preserve-3d">
          <FloatingCard3D
            enable3D={settings.enable3DTransitions}
            floatVariant="none"
            baseRotateY={2.5}
            maxTilt={1.8}
            wrapperClassName="w-full h-full min-h-0"
            className="w-full h-full min-h-0 p-5 flex flex-col"
          >
            <div className="flex items-center justify-between gap-2 mb-3 shrink-0">
              <div className="min-w-0">
                <h1
                  className="text-xl font-bold text-white truncate"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  Kosmetyki
                </h1>
                <p className="text-xs text-slate-400 truncate">
                  {account ? `${account.name} · Model ${effectiveModel === 'slim' ? 'Slim' : 'Classic'}` : 'Podgląd lokalny'}
                </p>
              </div>
              {!account && (
                <button
                  type="button"
                  onClick={onOpenLogin}
                  className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold cursor-pointer whitespace-nowrap shrink-0"
                >
                  <LogIn className="w-3.5 h-3.5" />
                  Zaloguj
                </button>
              )}
            </div>

            <div className="relative flex-1 min-h-[250px] rounded-xl overflow-hidden bg-gradient-to-b from-sky-400/[0.05] via-transparent to-black/40 border border-sky-200/[0.09]">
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

            {/* Active Cape Indicator Bar at Bottom */}
            <div className="mt-3 px-3 py-2 rounded-xl bg-white/[0.04] border border-sky-200/12 flex items-center gap-3 shrink-0">
              <div className="w-7 h-10 rounded-md overflow-hidden border border-sky-200/20 bg-slate-950 shrink-0 flex items-center justify-center">
                {activeCapeThumb ? (
                  <img
                    src={activeCapeThumb}
                    alt={activeCapeMeta.name}
                    className={`w-full h-full object-cover ${cosmetics.capeId === 'official' || cosmetics.capeId === 'custom' ? 'pixelated' : ''}`}
                  />
                ) : (
                  <Ban className="w-3.5 h-3.5 text-slate-500" />
                )}
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-[11px] text-sky-300/90 font-medium">Aktywna peleryna</div>
                <div className="text-sm font-semibold text-white truncate">{activeCapeMeta.name}</div>
                <div className="text-[11px] text-slate-400 truncate">{activeCapeMeta.description}</div>
              </div>
            </div>

            {/* Camera Angle & Pose Controls */}
            <div className="mt-2.5 flex flex-wrap items-center justify-between gap-2 shrink-0 relative z-10">
              <div className="flex items-center gap-1 p-1 rounded-lg bg-white/[0.04] border border-sky-200/[0.09]">
                {(['front', 'back', 'auto'] as const).map((mode) => (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => setViewMode(mode)}
                    className={`flex items-center gap-1 px-2.5 py-1 rounded-md text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                      viewMode === mode ? 'bg-sky-400/20 text-sky-100' : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    <Eye className="w-3 h-3" />
                    {mode === 'front' ? 'Przód' : mode === 'back' ? 'Tył' : 'Obrót'}
                  </button>
                ))}
              </div>

              <div className="flex items-center gap-1 p-1 rounded-lg bg-white/[0.04] border border-sky-200/[0.09]">
                {POSES.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => {
                      setPose(p.id);
                      if (p.id === 'wave' && viewMode === 'back') {
                        setViewMode('front');
                      }
                    }}
                    className={`px-2.5 py-1 rounded-md text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                      pose === p.id ? 'bg-sky-400/20 text-sky-100' : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    {p.label}
                  </button>
                ))}
              </div>
            </div>
          </FloatingCard3D>
        </div>

        {/* Right: Capes & Cosmetics Customization Panel */}
        <div className="lg:col-span-7 flex flex-col lg:min-h-0 lg:h-full lg:overflow-hidden">
          <FloatingCard3D
            enable3D={false}
            floatVariant="none"
            wrapperClassName="w-full lg:h-full min-h-0"
            className="w-full lg:h-full min-h-0 flex flex-col lg:overflow-hidden p-5 md:p-6"
          >
            <div className="flex flex-wrap items-center justify-between gap-2 pb-4 border-b border-sky-200/10 shrink-0">
              <div>
                <h2
                  className="text-lg font-semibold text-white"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  Peleryny i dodatki 3D
                </h2>
                <p className="text-xs text-slate-400 mt-0.5">
                  Wysokiej jakości tekstury peleryn · zmiany zapisują się automatycznie
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  onChangeCosmetics(DEFAULT_COSMETICS);
                  onLog('INFO', 'Cosmetics', 'Przywrócono domyślne kosmetyki.');
                }}
                className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white/[0.05] hover:bg-white/[0.1] border border-sky-200/12 text-xs font-medium text-slate-300 cursor-pointer transition-colors whitespace-nowrap"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Resetuj
              </button>
            </div>

            <div className="lg:flex-1 lg:min-h-0 lg:overflow-y-auto overscroll-contain pt-4 pb-4 pr-2 space-y-6">
              {/* Capes Section */}
              <div className="space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-semibold text-white tabular-nums">
                    Peleryny ({CAPE_PRESETS.length})
                  </span>
                  <div className="flex items-center gap-2">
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
                      className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-sky-400/15 hover:bg-sky-400/25 border border-sky-300/35 text-xs font-medium text-sky-100 cursor-pointer transition-colors whitespace-nowrap"
                    >
                      <Upload className="w-3.5 h-3.5" />
                      Wgraj własną (.png)
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3">
                  {CAPE_PRESETS.map((cape) => {
                    const active = cosmetics.capeId === cape.id;
                    const disabled = cape.id === 'official' && !account?.capeUrl;
                    const previewUrl =
                      cape.id === 'official' ? account?.capeUrl ?? null : capePreviews[cape.id];

                    return (
                      <button
                        key={cape.id}
                        type="button"
                        disabled={disabled}
                        onClick={() => {
                          update('capeId', cape.id);
                          if (cape.id !== 'none') setViewMode('back');
                          onLog('INFO', 'Cosmetics', `Wybrano pelerynę: ${cape.name}.`);
                        }}
                        className={`text-left p-2.5 rounded-xl border transition-all cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed flex flex-col ${
                          active
                            ? 'bg-sky-400/16 border-sky-300/65 shadow-[0_6px_20px_rgba(56,189,248,0.22)]'
                            : 'bg-white/[0.03] border-sky-200/[0.09] hover:bg-white/[0.07] hover:border-sky-200/25'
                        }`}
                      >
                        <div className="w-full h-28 rounded-lg border border-white/10 mb-2.5 bg-[#04070f] flex items-center justify-center p-2">
                          {previewUrl ? (
                            <img
                              src={previewUrl}
                              alt={`Peleryna ${cape.name}`}
                              className={`h-full w-auto aspect-[10/16] rounded-[4px] object-cover shadow-[0_6px_16px_rgba(0,0,0,0.6)] ${
                                cape.id === 'official' ? 'pixelated' : ''
                              }`}
                            />
                          ) : (
                            <div
                              className="h-full w-auto aspect-[10/16] rounded-[4px] border border-white/10 flex items-center justify-center"
                              style={{ background: cape.swatch }}
                            >
                              {cape.id === 'none' && <Ban className="w-5 h-5 text-slate-400" />}
                            </div>
                          )}
                        </div>
                        <div className="text-xs font-semibold text-white leading-snug">
                          {cape.name}
                        </div>
                        <div className="text-[11px] text-slate-400 leading-snug mt-0.5 line-clamp-2">
                          {disabled ? 'Brak peleryny na koncie' : cape.description}
                        </div>
                      </button>
                    );
                  })}

                  {cosmetics.customCapeDataUrl && (
                    <button
                      type="button"
                      onClick={() => {
                        update('capeId', 'custom');
                        setViewMode('back');
                      }}
                      className={`text-left p-2.5 rounded-xl border transition-all cursor-pointer flex flex-col ${
                        cosmetics.capeId === 'custom'
                          ? 'bg-sky-400/16 border-sky-300/65 shadow-[0_6px_20px_rgba(56,189,248,0.22)]'
                          : 'bg-white/[0.03] border-sky-200/[0.09] hover:bg-white/[0.07]'
                      }`}
                    >
                      <div className="w-full h-28 rounded-lg border border-white/10 mb-2.5 bg-[#04070f] flex items-center justify-center p-2">
                        <img
                          src={cosmetics.customCapeDataUrl}
                          alt="Własna peleryna"
                          className="h-full w-auto aspect-[10/16] rounded-[4px] object-cover pixelated shadow-[0_6px_16px_rgba(0,0,0,0.6)]"
                        />
                      </div>
                      <div className="text-xs font-semibold text-white leading-snug">Własna PNG</div>
                      <div className="text-[11px] text-slate-400 leading-snug mt-0.5">Przesłany plik</div>
                    </button>
                  )}
                </div>
              </div>

              {/* 3D Wings (BlazingPack-style texture gallery) */}
              <div className="space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-semibold text-white tabular-nums">
                    Skrzydła BlazingPack i 3D ({WING_PRESETS.length - 1})
                  </span>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2.5">
                  {WING_PRESETS.map((item) => {
                    const active = cosmetics.wings === item.id;
                    const previewUrl = wingPreviews[item.id];
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => {
                          update('wings', item.id);
                          if (item.id !== 'none') setViewMode('back');
                          onLog('INFO', 'Cosmetics', `Wybrano skrzydła: ${item.label}.`);
                        }}
                        className={`text-left p-2.5 rounded-xl border transition-all cursor-pointer flex flex-col ${
                          active
                            ? 'bg-sky-400/16 border-sky-300/65 shadow-[0_6px_20px_rgba(56,189,248,0.22)]'
                            : 'bg-white/[0.03] border-sky-200/[0.09] hover:bg-white/[0.07] hover:border-sky-200/25'
                        }`}
                      >
                        <div className="w-full h-20 rounded-lg border border-white/10 mb-2 bg-[#04070f] flex items-center justify-center p-1.5 overflow-hidden">
                          {previewUrl ? (
                            <img
                              src={previewUrl}
                              alt={`Skrzydła ${item.label}`}
                              className="w-full h-full object-contain pixelated drop-shadow-[0_4px_12px_rgba(0,0,0,0.7)]"
                            />
                          ) : (
                            <Ban className="w-5 h-5 text-slate-500" />
                          )}
                        </div>
                        <div className="text-xs font-semibold text-white leading-snug truncate">
                          {item.label}
                        </div>
                        <div className="text-[11px] text-slate-400 leading-snug mt-0.5 line-clamp-1">
                          {item.subtitle}
                        </div>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Head Accessories */}
              <div className="space-y-2">
                <span className="text-sm font-semibold text-white block">Nakrycie głowy 3D</span>
                <div className="flex flex-wrap gap-2">
                  {HEAD_ITEMS.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        update('headAccessory', item.id);
                        if (item.id !== 'none') setViewMode('front');
                      }}
                      className={`px-3.5 py-2 rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                        cosmetics.headAccessory === item.id
                          ? 'bg-sky-400/18 border-sky-300/55 text-sky-100'
                          : 'bg-white/[0.03] border-sky-200/10 text-slate-400 hover:text-white'
                      }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Aura & Custom Skin File */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 border-t border-sky-200/10">
                <div className="space-y-2">
                  <span className="text-sm font-semibold text-white block">Aura piedestału</span>
                  <div className="flex flex-wrap gap-1.5">
                    {AURA_ITEMS.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => update('aura', item.id)}
                        className={`px-3 py-1.5 rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                          cosmetics.aura === item.id
                            ? 'bg-sky-400/18 border-sky-300/55 text-sky-100'
                            : 'bg-white/[0.03] border-sky-200/10 text-slate-400 hover:text-white'
                        }`}
                      >
                        {item.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="space-y-2">
                  <span className="text-sm font-semibold text-white block">Model i własny skin</span>
                  <div className="flex flex-wrap items-center gap-1.5">
                    {(['auto', 'classic', 'slim'] as const).map((m) => (
                      <button
                        key={m}
                        type="button"
                        onClick={() => update('armModelOverride', m)}
                        className={`px-2.5 py-1.5 rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                          cosmetics.armModelOverride === m
                            ? 'bg-sky-400/18 border-sky-300/55 text-sky-100'
                            : 'bg-white/[0.03] border-sky-200/10 text-slate-400 hover:text-white'
                        }`}
                      >
                        {m === 'auto' ? 'Auto' : m === 'classic' ? 'Classic' : 'Slim'}
                      </button>
                    ))}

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
                      className="flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-white/[0.06] hover:bg-white/[0.12] border border-sky-200/15 text-xs text-slate-200 cursor-pointer whitespace-nowrap"
                    >
                      <Upload className="w-3 h-3" />
                      Skin .png
                    </button>
                    {cosmetics.customSkinDataUrl && (
                      <button
                        type="button"
                        onClick={() => update('customSkinDataUrl', null)}
                        className="px-2 py-1.5 text-xs text-slate-400 hover:text-sky-200 cursor-pointer"
                      >
                        Cofnij
                      </button>
                    )}
                  </div>
                </div>
              </div>
            </div>
          </FloatingCard3D>
        </div>
      </div>
    </div>
  );
}
