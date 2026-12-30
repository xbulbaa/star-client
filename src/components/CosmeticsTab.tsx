import { useMemo, useRef, useState } from 'react';
import { Upload, RotateCcw, Eye, LogIn, Ban } from 'lucide-react';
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
      ? { id: 'custom', name: 'Własna PNG', description: 'Przesłany plik peleryny', swatch: 'linear-gradient(135deg, #1b132b, #2e1f4a)' }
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
    <div className="w-full h-full flex flex-col lg:flex-row overflow-y-auto lg:overflow-hidden">
      {/* LEFT: Open Full-Height Frosted 3D Showcase Studio */}
      <section className="relative lg:w-[44%] min-h-[420px] lg:min-h-0 flex flex-col border-b lg:border-b-0 lg:border-r border-white/[0.08] bg-[radial-gradient(65%_55%_at_50%_46%,rgba(139,92,246,0.16),rgba(8,6,14,0.52)_72%)] backdrop-blur-md">
        {/* Top bar */}
        <div className="px-6 pt-6 flex items-center justify-between gap-2 shrink-0">
          <div>
            <h1
              className="text-xl font-semibold text-[#f7f5fa]"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Kosmetyki
            </h1>
            <p className="text-xs text-[#786f88]">
              {account ? `${account.name} · ${effectiveModel === 'slim' ? 'Slim' : 'Classic'}` : 'Podgląd lokalny'}
            </p>
          </div>
          {!account && (
            <button
              type="button"
              onClick={onOpenLogin}
              className="btn-amethyst flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold cursor-pointer whitespace-nowrap"
            >
              <LogIn className="w-3.5 h-3.5" />
              Zaloguj
            </button>
          )}
        </div>

        {/* Floating 3D Skin Canvas straight on stage */}
        <div className="relative flex-1 min-h-[260px]">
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

        {/* Bottom Hairline Studio Controls */}
        <div className="px-6 py-4 border-t border-white/[0.08] flex flex-wrap items-center justify-between gap-3 shrink-0 bg-[#0a0712]/60 backdrop-blur-xl">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-6 h-9 rounded-sm overflow-hidden border border-white/[0.12] bg-[#0b0910] shrink-0 flex items-center justify-center">
              {activeCapeThumb ? (
                <img
                  src={activeCapeThumb}
                  alt={activeCapeMeta.name}
                  className={`w-full h-full object-cover ${cosmetics.capeId === 'official' || cosmetics.capeId === 'custom' ? 'pixelated' : ''}`}
                />
              ) : (
                <Ban className="w-3 h-3 text-[#6a617a]" />
              )}
            </div>
            <div className="min-w-0">
              <div className="text-[10px] uppercase tracking-[0.1em] text-[#786f88]">Peleryna</div>
              <div className="text-xs font-medium text-[#f7f5fa] truncate">{activeCapeMeta.name}</div>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <div className="flex items-center gap-0.5">
              {(['front', 'back', 'auto'] as const).map((mode) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => setViewMode(mode)}
                  className={`flex items-center gap-1 px-2 py-1 rounded-md text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                    viewMode === mode ? 'bg-white/[0.09] text-[#f7f5fa]' : 'text-[#8e859f] hover:text-white'
                  }`}
                >
                  <Eye className="w-3 h-3" />
                  {mode === 'front' ? 'Przód' : mode === 'back' ? 'Tył' : 'Obrót'}
                </button>
              ))}
            </div>
            <span className="h-3.5 w-[1px] bg-white/[0.1]" aria-hidden="true" />
            <div className="flex items-center gap-0.5">
              {POSES.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => {
                    setPose(p.id);
                    if (p.id === 'wave' && viewMode === 'back') setViewMode('front');
                  }}
                  className={`px-2 py-1 rounded-md text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                    pose === p.id ? 'bg-white/[0.09] text-[#f7f5fa]' : 'text-[#8e859f] hover:text-white'
                  }`}
                >
                  {p.label}
                </button>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* RIGHT: Clean Open Scrollable Frosted Cosmetics Wardrobe */}
      <section className="flex-1 min-h-0 lg:overflow-y-auto px-6 md:px-10 py-6 space-y-8 bg-[#090710]/48 backdrop-blur-xl">
        <div className="flex items-center justify-between gap-2 pb-4 border-b border-white/[0.06]">
          <p className="text-xs text-[#9c94ab]">Zmiany zapisują się automatycznie.</p>
          <button
            type="button"
            onClick={() => {
              onChangeCosmetics(DEFAULT_COSMETICS);
              onLog('INFO', 'Cosmetics', 'Przywrócono domyślne kosmetyki.');
            }}
            className="flex items-center gap-1.5 text-xs text-[#8e859f] hover:text-[#f7f5fa] cursor-pointer transition-colors"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Resetuj wszystko
          </button>
        </div>

        {/* Capes */}
        <div className="space-y-4">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-sm font-semibold text-[#f7f5fa] tabular-nums">
              Peleryny <span className="text-[#786f88] font-normal ml-1">{CAPE_PRESETS.length}</span>
            </h2>
            <div>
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
                className="flex items-center gap-1.5 px-3 py-1.5 rounded-md border border-white/[0.1] hover:border-[#c4b5fd]/50 hover:bg-white/[0.04] text-xs font-medium text-[#ede9f8] cursor-pointer transition-colors"
              >
                <Upload className="w-3.5 h-3.5 text-[#c4b5fd]" />
                Wgraj PNG
              </button>
            </div>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-3">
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
                  className={`text-left p-2 rounded-xl transition-all cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed flex flex-col ${
                    active
                      ? 'bg-[#c4b5fd]/[0.13] ring-1 ring-[#c4b5fd]/65 shadow-[0_0_20px_rgba(167,139,250,0.14)]'
                      : 'bg-white/[0.02] hover:bg-white/[0.055]'
                  }`}
                >
                  <div className="w-full h-24 rounded-md bg-[#09070e] flex items-center justify-center p-2 mb-2">
                    {previewUrl ? (
                      <img
                        src={previewUrl}
                        alt={cape.name}
                        className={`h-full w-auto aspect-[10/16] rounded-[2px] object-cover ${
                          cape.id === 'official' ? 'pixelated' : ''
                        }`}
                      />
                    ) : (
                      <div
                        className="h-full w-auto aspect-[10/16] rounded-[2px] border border-white/10 flex items-center justify-center"
                        style={{ background: cape.swatch }}
                      >
                        {cape.id === 'none' && <Ban className="w-4 h-4 text-[#6a617a]" />}
                      </div>
                    )}
                  </div>
                  <div className="text-xs font-medium text-[#f7f5fa] truncate">{cape.name}</div>
                  <div className="text-[11px] text-[#786f88] truncate mt-0.5">
                    {disabled ? 'Brak na koncie' : cape.description}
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
                className={`text-left p-2 rounded-lg border transition-all cursor-pointer flex flex-col ${
                  cosmetics.capeId === 'custom'
                    ? 'bg-[#c4b5fd]/10 border-[#c4b5fd]/60'
                    : 'bg-white/[0.02] border-white/[0.06] hover:border-white/[0.18]'
                }`}
              >
                <div className="w-full h-24 rounded-md bg-[#09070e] flex items-center justify-center p-2 mb-2">
                  <img
                    src={cosmetics.customCapeDataUrl}
                    alt="Własna peleryna"
                    className="h-full w-auto aspect-[10/16] rounded-[2px] object-cover pixelated"
                  />
                </div>
                <div className="text-xs font-medium text-[#f7f5fa] truncate">Własna PNG</div>
                <div className="text-[11px] text-[#786f88] truncate mt-0.5">Przesłany plik</div>
              </button>
            )}
          </div>
        </div>

        {/* Wings */}
        <div className="space-y-4 pt-6 border-t border-white/[0.06]">
          <h2 className="text-sm font-semibold text-[#f7f5fa] tabular-nums">
            Skrzydła <span className="text-[#786f88] font-normal ml-1">{WING_PRESETS.length - 1}</span>
          </h2>
          <div className="grid grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-3">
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
                  className={`text-left p-2 rounded-xl transition-all cursor-pointer flex flex-col ${
                    active
                      ? 'bg-[#c4b5fd]/[0.13] ring-1 ring-[#c4b5fd]/65 shadow-[0_0_20px_rgba(167,139,250,0.14)]'
                      : 'bg-white/[0.02] hover:bg-white/[0.055]'
                  }`}
                >
                  <div className="w-full h-18 rounded-md bg-[#09070e] flex items-center justify-center p-1.5 mb-2 overflow-hidden">
                    {previewUrl ? (
                      <img
                        src={previewUrl}
                        alt={item.label}
                        className="w-full h-full object-contain pixelated"
                      />
                    ) : (
                      <Ban className="w-4 h-4 text-[#6a617a]" />
                    )}
                  </div>
                  <div className="text-xs font-medium text-[#f7f5fa] truncate">{item.label}</div>
                  <div className="text-[11px] text-[#786f88] truncate mt-0.5">{item.subtitle}</div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Hairline Options Rows: Head / Aura / Skin */}
        <div className="divide-y divide-white/[0.06] border-t border-white/[0.06] pb-6">
          <div className="py-4 flex flex-wrap items-center justify-between gap-3">
            <span className="text-sm font-medium text-[#f7f5fa]">Nakrycie głowy 3D</span>
            <div className="flex flex-wrap gap-4">
              {HEAD_ITEMS.map((item) => {
                const active = cosmetics.headAccessory === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      update('headAccessory', item.id);
                      if (item.id !== 'none') setViewMode('front');
                    }}
                    className={`pb-0.5 text-xs border-b transition-colors cursor-pointer ${
                      active
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8e859f] border-transparent hover:text-white'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="py-4 flex flex-wrap items-center justify-between gap-3">
            <span className="text-sm font-medium text-[#f7f5fa]">Aura piedestału</span>
            <div className="flex flex-wrap gap-4">
              {AURA_ITEMS.map((item) => {
                const active = cosmetics.aura === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => update('aura', item.id)}
                    className={`pb-0.5 text-xs border-b transition-colors cursor-pointer ${
                      active
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8e859f] border-transparent hover:text-white'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="py-4 flex flex-wrap items-center justify-between gap-3">
            <span className="text-sm font-medium text-[#f7f5fa]">Model i własny skin</span>
            <div className="flex flex-wrap items-center gap-4">
              {(['auto', 'classic', 'slim'] as const).map((m) => {
                const active = cosmetics.armModelOverride === m;
                return (
                  <button
                    key={m}
                    type="button"
                    onClick={() => update('armModelOverride', m)}
                    className={`pb-0.5 text-xs border-b transition-colors cursor-pointer ${
                      active
                        ? 'text-white border-[#c4b5fd] font-medium'
                        : 'text-[#8e859f] border-transparent hover:text-white'
                    }`}
                  >
                    {m === 'auto' ? 'Auto' : m === 'classic' ? 'Classic' : 'Slim'}
                  </button>
                );
              })}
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
                className="flex items-center gap-1.5 text-xs text-[#d8cbff] hover:text-white transition-colors cursor-pointer"
              >
                <Upload className="w-3.5 h-3.5 text-[#c4b5fd]" />
                Skin .png
              </button>
              {cosmetics.customSkinDataUrl && (
                <button
                  type="button"
                  onClick={() => update('customSkinDataUrl', null)}
                  className="text-xs text-[#8e859f] hover:text-rose-200 cursor-pointer"
                >
                  Cofnij
                </button>
              )}
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
