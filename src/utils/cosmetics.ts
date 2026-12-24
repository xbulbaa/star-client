import type { CosmeticState, CapePresetId } from '../types/launcher';

export interface CapePresetMeta {
  id: CapePresetId;
  name: string;
  description: string;
  swatch: string;
}

export const CAPE_PRESETS: CapePresetMeta[] = [
  { id: 'none', name: 'Brak', description: 'Bez peleryny', swatch: 'linear-gradient(135deg, #0f172a, #1e293b)' },
  { id: 'official', name: 'Oficjalna Mojang', description: 'Peleryna z konta Microsoft', swatch: 'linear-gradient(135deg, #334155, #64748b)' },
  { id: 'horizon', name: 'Horyzont zdarzeń', description: 'Czarna dziura i lodowa korona', swatch: 'linear-gradient(135deg, #020617, #0284c7, #e0f2fe)' },
  { id: 'quasar', name: 'Kwazar', description: 'Wiązka światła w głębi kosmosu', swatch: 'linear-gradient(135deg, #0f172a, #1d4ed8, #7dd3fc)' },
  { id: 'obsidian', name: 'Portal', description: 'Obsydianowa brama i runy', swatch: 'linear-gradient(135deg, #09061a, #4f46e5, #818cf8)' },
  { id: 'migrator', name: 'Złoty herb', description: 'Królewska czerń i złoto', swatch: 'linear-gradient(135deg, #18181b, #b45309, #fde68a)' },
  { id: 'creeper', name: 'Kriper', description: 'Szmaragdowy emblemat', swatch: 'linear-gradient(135deg, #064e3b, #10b981, #a7f3d0)' },
  { id: 'phoenix', name: 'Supernowa', description: 'Rozbłysk płonącej gwiazdy', swatch: 'linear-gradient(135deg, #450a0a, #ea580c, #fde047)' },
  { id: 'amethyst', name: 'Ametyst', description: 'Królewskie kryształy geody', swatch: 'linear-gradient(135deg, #2e1065, #7e22ce, #e9d5ff)' },
  { id: 'aurora', name: 'Zorza polarna', description: 'Szmaragdowo-błękitne fale', swatch: 'linear-gradient(135deg, #022c22, #0d9488, #38bdf8)' },
  { id: 'blizzard', name: 'Mroźna burza', description: 'Lodowa błyskawica i szron', swatch: 'linear-gradient(135deg, #082f49, #0284c7, #f0f9ff)' },
  { id: 'eclipse', name: 'Zaćmienie', description: 'Czarna tarcza i złota korona', swatch: 'linear-gradient(135deg, #09090b, #713f12, #fef08a)' },
  { id: 'enderman', name: 'Enderman', description: 'Oczy Kresu w pustce', swatch: 'linear-gradient(135deg, #0a0612, #581c87, #f0abfc)' },
  { id: 'nether', name: 'Nether', description: 'Bazalt i płynące żyły lawy', swatch: 'linear-gradient(135deg, #1c1917, #9a3412, #fb923c)' },
  { id: 'diamond', name: 'Diament', description: 'Fasetowany błękitny klejnot', swatch: 'linear-gradient(135deg, #0e7490, #22d3ee, #cffafe)' },
  { id: 'sakura', name: 'Sakura', description: 'Gałązka wiśni w blasku nocy', swatch: 'linear-gradient(135deg, #1e1b4b, #be185d, #fbcfe8)' },
  { id: 'emerald', name: 'Szmaragd', description: 'Szlifowany zielony kryształ', swatch: 'linear-gradient(135deg, #064e3b, #059669, #6ee7b7)' },
  { id: 'galaxy', name: 'Galaktyka', description: 'Spirala mgławicy i gwiazd', swatch: 'linear-gradient(135deg, #020617, #1e3a8a, #5eead4)' },
];

export const DEFAULT_COSMETICS: CosmeticState = {
  capeId: 'horizon',
  customCapeDataUrl: null,
  customSkinDataUrl: null,
  headAccessory: 'none',
  wings: 'none',
  aura: 'ice_ring',
  armModelOverride: 'auto',
};

const CAPE_SCALE = 4; // 256x128 high-res texture matching exact 64x32 Minecraft cape UV proportions
const FACE_W = 10 * CAPE_SCALE; // 40
const FACE_H = 16 * CAPE_SCALE; // 64
const EDGE_W = 1 * CAPE_SCALE; // 4

function seedRand(seedInit: number) {
  let s = seedInit;
  return () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };
}

function addStars(
  ctx: CanvasRenderingContext2D,
  ox: number,
  oy: number,
  count: number,
  seed: number,
  palette = ['#ffffff', '#e0f2fe', '#bae6fd', '#7dd3fc'],
) {
  const rand = seedRand(seed);
  for (let i = 0; i < count; i++) {
    const sx = ox + 2 + rand() * (FACE_W - 4);
    const sy = oy + 2 + rand() * (FACE_H - 4);
    const size = rand() > 0.8 ? 1.8 : 0.9 + rand() * 0.5;
    ctx.fillStyle = palette[Math.floor(rand() * palette.length)];
    ctx.globalAlpha = 0.45 + rand() * 0.55;
    ctx.beginPath();
    ctx.arc(sx, sy, size * 0.5, 0, Math.PI * 2);
    ctx.fill();
    if (size > 1.55) {
      ctx.globalAlpha = 0.35;
      ctx.fillRect(sx - 2.2, sy - 0.3, 4.4, 0.6);
      ctx.fillRect(sx - 0.3, sy - 2.2, 0.6, 4.4);
    }
  }
  ctx.globalAlpha = 1;
}

function addFabricWeave(ctx: CanvasRenderingContext2D, ox: number, oy: number) {
  ctx.save();
  ctx.globalAlpha = 0.045;
  for (let y = 0; y < FACE_H; y += 2) {
    ctx.fillStyle = y % 4 === 0 ? '#ffffff' : '#000000';
    ctx.fillRect(ox, oy + y, FACE_W, 1);
  }
  // Subtle vertical cloth fold shading
  const fold = ctx.createLinearGradient(ox, oy, ox + FACE_W, oy);
  fold.addColorStop(0, 'rgba(0,0,0,0.22)');
  fold.addColorStop(0.22, 'rgba(255,255,255,0.06)');
  fold.addColorStop(0.5, 'rgba(255,255,255,0.1)');
  fold.addColorStop(0.78, 'rgba(0,0,0,0.06)');
  fold.addColorStop(1, 'rgba(0,0,0,0.26)');
  ctx.globalAlpha = 1;
  ctx.fillStyle = fold;
  ctx.fillRect(ox, oy, FACE_W, FACE_H);
  ctx.restore();
}

function addTrimBorder(ctx: CanvasRenderingContext2D, ox: number, oy: number, colorA: string, colorB: string) {
  const g = ctx.createLinearGradient(ox, oy, ox + FACE_W, oy + FACE_H);
  g.addColorStop(0, colorA);
  g.addColorStop(0.5, colorB);
  g.addColorStop(1, colorA);
  ctx.save();
  ctx.strokeStyle = g;
  ctx.lineWidth = 1.6;
  ctx.strokeRect(ox + 1.5, oy + 1.5, FACE_W - 3, FACE_H - 3);
  ctx.globalAlpha = 0.35;
  ctx.strokeStyle = '#ffffff';
  ctx.lineWidth = 0.6;
  ctx.strokeRect(ox + 3.2, oy + 3.2, FACE_W - 6.4, FACE_H - 6.4);
  ctx.restore();
}

function paintCapeFace(ctx: CanvasRenderingContext2D, presetId: CapePresetId, ox: number, oy: number) {
  const cx = ox + FACE_W / 2;
  const cy = oy + FACE_H / 2;

  ctx.save();
  ctx.beginPath();
  ctx.rect(ox, oy, FACE_W, FACE_H);
  ctx.clip();

  if (presetId === 'horizon') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#02040a');
    bg.addColorStop(0.48, '#061229');
    bg.addColorStop(1, '#0b2548');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);
    addStars(ctx, ox, oy, 28, 101);

    // Gravitational halo glow
    const halo = ctx.createRadialGradient(cx, cy - 2, 4, cx, cy - 2, 18);
    halo.addColorStop(0, 'rgba(224,242,254,0.95)');
    halo.addColorStop(0.35, 'rgba(56,189,248,0.65)');
    halo.addColorStop(0.7, 'rgba(14,165,233,0.18)');
    halo.addColorStop(1, 'rgba(2,6,23,0)');
    ctx.fillStyle = halo;
    ctx.beginPath();
    ctx.arc(cx, cy - 2, 18, 0, Math.PI * 2);
    ctx.fill();

    // Accretion disk back sweep
    ctx.strokeStyle = 'rgba(125,211,252,0.55)';
    ctx.lineWidth = 3.2;
    ctx.beginPath();
    ctx.ellipse(cx, cy - 2, 16.5, 4.4, -0.22, 0, Math.PI * 2);
    ctx.stroke();

    // Event horizon sphere
    ctx.fillStyle = '#010205';
    ctx.beginPath();
    ctx.arc(cx, cy - 2, 8.2, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#e0f2fe';
    ctx.lineWidth = 1.25;
    ctx.stroke();

    // Front bright disk band
    ctx.strokeStyle = '#f0f9ff';
    ctx.lineWidth = 2.0;
    ctx.beginPath();
    ctx.ellipse(cx, cy - 2, 16.8, 4.2, -0.22, 0.1, Math.PI - 0.1);
    ctx.stroke();

    addTrimBorder(ctx, ox, oy, '#38bdf8', '#e0f2fe');
  } else if (presetId === 'quasar') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#04091a');
    bg.addColorStop(0.5, '#0c2356');
    bg.addColorStop(1, '#04091a');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);
    addStars(ctx, ox, oy, 32, 202);

    // Relativistic vertical jet
    const jet = ctx.createLinearGradient(cx - 8, oy, cx + 8, oy);
    jet.addColorStop(0, 'rgba(56,189,248,0)');
    jet.addColorStop(0.35, 'rgba(56,189,248,0.55)');
    jet.addColorStop(0.5, 'rgba(240,249,255,0.95)');
    jet.addColorStop(0.65, 'rgba(56,189,248,0.55)');
    jet.addColorStop(1, 'rgba(56,189,248,0)');
    ctx.fillStyle = jet;
    ctx.fillRect(cx - 9, oy, 18, FACE_H);

    // Bright quasar star core
    const core = ctx.createRadialGradient(cx, cy, 1, cx, cy, 14);
    core.addColorStop(0, '#ffffff');
    core.addColorStop(0.28, '#bae6fd');
    core.addColorStop(0.65, 'rgba(56,189,248,0.28)');
    core.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = core;
    ctx.beginPath();
    ctx.arc(cx, cy, 14, 0, Math.PI * 2);
    ctx.fill();

    ctx.strokeStyle = '#e0f2fe';
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.moveTo(ox + 6, cy);
    ctx.lineTo(ox + FACE_W - 6, cy);
    ctx.stroke();

    addTrimBorder(ctx, ox, oy, '#60a5fa', '#e0f2fe');
  } else if (presetId === 'obsidian') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#0b061d');
    bg.addColorStop(1, '#180d3a');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Portal vortex layers
    const glow = ctx.createRadialGradient(cx, cy, 2, cx, cy, 20);
    glow.addColorStop(0, '#e0e7ff');
    glow.addColorStop(0.28, '#818cf8');
    glow.addColorStop(0.6, '#4338ca');
    glow.addColorStop(1, 'rgba(15,10,40,0)');
    ctx.fillStyle = glow;
    ctx.fillRect(ox + 5, oy + 7, FACE_W - 10, FACE_H - 14);

    // Spiral rings
    ctx.strokeStyle = 'rgba(199,210,254,0.6)';
    ctx.lineWidth = 1.4;
    for (let rad = 5; rad <= 14; rad += 4.5) {
      ctx.beginPath();
      ctx.ellipse(cx, cy, rad, rad * 1.45, 0, 0, Math.PI * 2);
      ctx.stroke();
    }

    // Obsidian carved frame
    ctx.strokeStyle = '#312e81';
    ctx.lineWidth = 5;
    ctx.strokeRect(ox + 2.5, oy + 2.5, FACE_W - 5, FACE_H - 5);
    addTrimBorder(ctx, ox, oy, '#6366f1', '#c7d2fe');
  } else if (presetId === 'migrator') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#121216');
    bg.addColorStop(0.5, '#1f1d24');
    bg.addColorStop(1, '#0c0c0f');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Diagonal gold sheen
    const sheen = ctx.createLinearGradient(ox, oy, ox + FACE_W, oy + FACE_H);
    sheen.addColorStop(0, 'rgba(251,191,36,0.12)');
    sheen.addColorStop(0.5, 'rgba(253,230,138,0)');
    sheen.addColorStop(1, 'rgba(217,119,6,0.18)');
    ctx.fillStyle = sheen;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Ornate golden crest / pickaxe chevron
    const gold = ctx.createLinearGradient(ox + 8, oy + 14, ox + FACE_W - 8, oy + FACE_H - 14);
    gold.addColorStop(0, '#fef08a');
    gold.addColorStop(0.45, '#f59e0b');
    gold.addColorStop(1, '#b45309');

    ctx.fillStyle = gold;
    ctx.beginPath();
    ctx.moveTo(cx, oy + 15);
    ctx.lineTo(ox + FACE_W - 9, oy + 24);
    ctx.lineTo(ox + FACE_W - 11, oy + 41);
    ctx.lineTo(cx, oy + 51);
    ctx.lineTo(ox + 11, oy + 41);
    ctx.lineTo(ox + 9, oy + 24);
    ctx.closePath();
    ctx.fill();

    // Inner dark shield inset
    ctx.fillStyle = '#18181b';
    ctx.beginPath();
    ctx.moveTo(cx, oy + 19);
    ctx.lineTo(ox + FACE_W - 12.5, oy + 26);
    ctx.lineTo(ox + FACE_W - 14, oy + 39);
    ctx.lineTo(cx, oy + 47);
    ctx.lineTo(ox + 14, oy + 39);
    ctx.lineTo(ox + 12.5, oy + 26);
    ctx.closePath();
    ctx.fill();

    // Central gold emblem bar
    ctx.fillStyle = gold;
    ctx.fillRect(cx - 2.2, oy + 24, 4.4, 17);
    ctx.fillRect(cx - 7, oy + 29, 14, 3.6);

    addTrimBorder(ctx, ox, oy, '#b45309', '#fef08a');
  } else if (presetId === 'creeper') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#065f46');
    bg.addColorStop(0.5, '#059669');
    bg.addColorStop(1, '#022c22');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Subtle mossy pixel texture grid
    const rand = seedRand(505);
    for (let gy = 0; gy < 16; gy++) {
      for (let gx = 0; gx < 10; gx++) {
        ctx.fillStyle = rand() > 0.5 ? 'rgba(167,243,208,0.1)' : 'rgba(2,44,34,0.14)';
        ctx.fillRect(ox + gx * 4, oy + gy * 4, 4, 4);
      }
    }

    // Crisp Creeper emblem
    ctx.fillStyle = '#022c22';
    ctx.fillRect(ox + 8, oy + 16, 8, 8);
    ctx.fillRect(ox + 24, oy + 16, 8, 8);
    ctx.fillRect(ox + 16, oy + 24, 8, 12);
    ctx.fillRect(ox + 12, oy + 28, 4, 16);
    ctx.fillRect(ox + 24, oy + 28, 4, 16);

    // Subtle neon green edge highlight
    ctx.strokeStyle = 'rgba(110,231,183,0.4)';
    ctx.lineWidth = 1.2;
    ctx.strokeRect(ox + 7.5, oy + 15.5, 9, 9);
    ctx.strokeRect(ox + 23.5, oy + 15.5, 9, 9);

    addTrimBorder(ctx, ox, oy, '#10b981', '#a7f3d0');
  } else if (presetId === 'phoenix') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#1e0507');
    bg.addColorStop(0.55, '#7c2d12');
    bg.addColorStop(1, '#ea580c');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    const flameGlow = ctx.createRadialGradient(cx, cy + 8, 2, cx, cy + 4, 24);
    flameGlow.addColorStop(0, '#fef9c3');
    flameGlow.addColorStop(0.3, '#fb923c');
    flameGlow.addColorStop(0.65, 'rgba(220,38,38,0.55)');
    flameGlow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = flameGlow;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Sculpted flame silhouette
    const fGrad = ctx.createLinearGradient(cx, oy + 10, cx, oy + FACE_H - 6);
    fGrad.addColorStop(0, '#fef08a');
    fGrad.addColorStop(0.45, '#f97316');
    fGrad.addColorStop(1, '#b91c1c');
    ctx.fillStyle = fGrad;
    ctx.beginPath();
    ctx.moveTo(cx, oy + 10);
    ctx.bezierCurveTo(ox + 34, oy + 26, ox + 36, oy + 46, cx, oy + 56);
    ctx.bezierCurveTo(ox + 4, oy + 46, ox + 6, oy + 26, cx, oy + 10);
    ctx.fill();

    ctx.fillStyle = '#fef9c3';
    ctx.beginPath();
    ctx.moveTo(cx, oy + 24);
    ctx.bezierCurveTo(ox + 26, oy + 36, ox + 28, oy + 48, cx, oy + 53);
    ctx.bezierCurveTo(ox + 12, oy + 48, ox + 14, oy + 36, cx, oy + 24);
    ctx.fill();

    addStars(ctx, ox, oy, 14, 606, ['#fde047', '#fdba74', '#ffffff']);
    addTrimBorder(ctx, ox, oy, '#ea580c', '#fef08a');
  } else if (presetId === 'amethyst') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#14082b');
    bg.addColorStop(1, '#3b0764');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    const drawCrystal = (x: number, y: number, w: number, h: number, light: string, dark: string) => {
      const g = ctx.createLinearGradient(x - w / 2, y, x + w / 2, y + h);
      g.addColorStop(0, light);
      g.addColorStop(1, dark);
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.moveTo(x, y);
      ctx.lineTo(x + w / 2, y + h * 0.25);
      ctx.lineTo(x + w / 2, y + h * 0.8);
      ctx.lineTo(x, y + h);
      ctx.lineTo(x - w / 2, y + h * 0.8);
      ctx.lineTo(x - w / 2, y + h * 0.25);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = 'rgba(250,245,255,0.45)';
      ctx.beginPath();
      ctx.moveTo(x, y);
      ctx.lineTo(x, y + h);
      ctx.lineTo(x - w / 2, y + h * 0.8);
      ctx.lineTo(x - w / 2, y + h * 0.25);
      ctx.closePath();
      ctx.fill();
    };

    drawCrystal(cx - 8, oy + 26, 10, 26, '#e9d5ff', '#6b21a8');
    drawCrystal(cx + 8, oy + 22, 10, 28, '#d8b4fe', '#581c87');
    drawCrystal(cx, oy + 10, 14, 42, '#f3e8ff', '#7e22ce');
    addStars(ctx, ox, oy, 16, 707, ['#f5d0fe', '#ffffff', '#c084fc']);
    addTrimBorder(ctx, ox, oy, '#a855f7', '#f3e8ff');
  } else if (presetId === 'aurora') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#020617');
    bg.addColorStop(0.6, '#052e2b');
    bg.addColorStop(1, '#082f49');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);
    addStars(ctx, ox, oy, 22, 808);

    const drawRibbon = (yBase: number, amp: number, c1: string, c2: string) => {
      const g = ctx.createLinearGradient(ox, yBase - 14, ox, yBase + 14);
      g.addColorStop(0, 'rgba(0,0,0,0)');
      g.addColorStop(0.4, c1);
      g.addColorStop(0.75, c2);
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.moveTo(ox, yBase + 14);
      for (let x = 0; x <= FACE_W; x += 2) {
        const y = yBase + Math.sin((x / FACE_W) * Math.PI * 2 + yBase * 0.1) * amp;
        ctx.lineTo(ox + x, y - 10);
      }
      ctx.lineTo(ox + FACE_W, yBase + 18);
      ctx.closePath();
      ctx.fill();
    };

    drawRibbon(oy + 22, 6, 'rgba(45,212,191,0.75)', 'rgba(56,189,248,0.2)');
    drawRibbon(oy + 38, 7, 'rgba(56,189,248,0.75)', 'rgba(110,231,183,0.2)');
    addTrimBorder(ctx, ox, oy, '#2dd4bf', '#bae6fd');
  } else if (presetId === 'blizzard') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#04182b');
    bg.addColorStop(0.5, '#0369a1');
    bg.addColorStop(1, '#082f49');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Frost radial halo
    const glow = ctx.createRadialGradient(cx, cy, 2, cx, cy, 24);
    glow.addColorStop(0, 'rgba(240,249,255,0.6)');
    glow.addColorStop(1, 'rgba(12,74,110,0)');
    ctx.fillStyle = glow;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Sharp glowing lightning bolt
    ctx.shadowColor = '#7dd3fc';
    ctx.shadowBlur = 8;
    ctx.fillStyle = '#f0f9ff';
    ctx.beginPath();
    ctx.moveTo(cx + 8, oy + 7);
    ctx.lineTo(cx - 8, oy + 31);
    ctx.lineTo(cx + 2, oy + 31);
    ctx.lineTo(cx - 9, oy + 56);
    ctx.lineTo(cx + 10, oy + 26);
    ctx.lineTo(cx, oy + 26);
    ctx.closePath();
    ctx.fill();
    ctx.shadowBlur = 0;

    addStars(ctx, ox, oy, 20, 909, ['#ffffff', '#e0f2fe']);
    addTrimBorder(ctx, ox, oy, '#38bdf8', '#f0f9ff');
  } else if (presetId === 'eclipse') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#050507');
    bg.addColorStop(1, '#121016');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);
    addStars(ctx, ox, oy, 18, 1010, ['#fef9c3', '#ffffff', '#fde68a']);

    const corona = ctx.createRadialGradient(cx, cy - 2, 7, cx, cy - 2, 18);
    corona.addColorStop(0, '#fef9c3');
    corona.addColorStop(0.35, '#f59e0b');
    corona.addColorStop(0.75, 'rgba(180,83,9,0.2)');
    corona.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = corona;
    ctx.beginPath();
    ctx.arc(cx, cy - 2, 18, 0, Math.PI * 2);
    ctx.fill();

    // Diamond ring flare
    ctx.fillStyle = '#fefce8';
    ctx.beginPath();
    ctx.arc(cx + 7.5, cy - 8.5, 2.8, 0, Math.PI * 2);
    ctx.fill();

    // Dark moon disc
    ctx.fillStyle = '#050507';
    ctx.beginPath();
    ctx.arc(cx, cy - 2, 9.5, 0, Math.PI * 2);
    ctx.fill();

    addTrimBorder(ctx, ox, oy, '#a16207', '#fef08a');
  } else if (presetId === 'enderman') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#090412');
    bg.addColorStop(1, '#170a2b');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Floating ender particles
    addStars(ctx, ox, oy, 22, 1111, ['#f0abfc', '#c026d3', '#e879f9']);

    // Iconic glowing eyes
    const drawEye = (ex: number, ey: number) => {
      ctx.shadowColor = '#e879f9';
      ctx.shadowBlur = 10;
      ctx.fillStyle = '#e879f9';
      ctx.fillRect(ex, ey, 11, 4.5);
      ctx.fillStyle = '#fdf4ff';
      ctx.fillRect(ex + 3.5, ey, 4, 4.5);
      ctx.shadowBlur = 0;
    };
    drawEye(ox + 6, cy - 4);
    drawEye(ox + 23, cy - 4);

    addTrimBorder(ctx, ox, oy, '#9333ea', '#f5d0fe');
  } else if (presetId === 'nether') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#1c1917');
    bg.addColorStop(0.6, '#292524');
    bg.addColorStop(1, '#431407');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Molten bottom glow
    const magma = ctx.createLinearGradient(ox, oy + 36, ox, oy + FACE_H);
    magma.addColorStop(0, 'rgba(234,88,12,0)');
    magma.addColorStop(1, 'rgba(249,115,22,0.75)');
    ctx.fillStyle = magma;
    ctx.fillRect(ox, oy + 36, FACE_W, FACE_H - 36);

    // Glowing basalt cracks / lava veins
    ctx.strokeStyle = '#fb923c';
    ctx.lineWidth = 2.4;
    ctx.shadowColor = '#f97316';
    ctx.shadowBlur = 6;
    const drawVein = (pts: Array<[number, number]>) => {
      ctx.beginPath();
      pts.forEach(([px, py], i) => (i === 0 ? ctx.moveTo(ox + px, oy + py) : ctx.lineTo(ox + px, oy + py)));
      ctx.stroke();
    };
    drawVein([[8, 0], [11, 16], [7, 29], [14, 46], [11, 64]]);
    drawVein([[29, 0], [25, 19], [31, 34], [24, 50], [28, 64]]);
    ctx.strokeStyle = '#fef08a';
    ctx.lineWidth = 0.9;
    drawVein([[8, 0], [11, 16], [7, 29], [14, 46], [11, 64]]);
    ctx.shadowBlur = 0;

    addTrimBorder(ctx, ox, oy, '#ea580c', '#fde047');
  } else if (presetId === 'diamond') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#083344');
    bg.addColorStop(0.5, '#0e7490');
    bg.addColorStop(1, '#083344');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Faceted giant diamond
    const dGrad = ctx.createLinearGradient(ox + 6, oy + 12, ox + 34, oy + 52);
    dGrad.addColorStop(0, '#ecfeff');
    dGrad.addColorStop(0.4, '#22d3ee');
    dGrad.addColorStop(1, '#0284c7');
    ctx.fillStyle = dGrad;
    ctx.beginPath();
    ctx.moveTo(cx, oy + 11);
    ctx.lineTo(ox + 33, oy + 26);
    ctx.lineTo(cx, oy + 53);
    ctx.lineTo(ox + 7, oy + 26);
    ctx.closePath();
    ctx.fill();

    // Specular facets
    ctx.fillStyle = 'rgba(255,255,255,0.48)';
    ctx.beginPath();
    ctx.moveTo(cx, oy + 11);
    ctx.lineTo(cx, oy + 26);
    ctx.lineTo(ox + 7, oy + 26);
    ctx.closePath();
    ctx.fill();
    ctx.fillStyle = 'rgba(8,51,68,0.22)';
    ctx.beginPath();
    ctx.moveTo(cx, oy + 53);
    ctx.lineTo(ox + 33, oy + 26);
    ctx.lineTo(cx, oy + 26);
    ctx.closePath();
    ctx.fill();

    addStars(ctx, ox, oy, 12, 1313, ['#ffffff', '#cffafe']);
    addTrimBorder(ctx, ox, oy, '#22d3ee', '#ecfeff');
  } else if (presetId === 'sakura') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#1e1b4b');
    bg.addColorStop(0.65, '#3b1c4a');
    bg.addColorStop(1, '#831843');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Moon glow
    ctx.fillStyle = 'rgba(252,231,243,0.9)';
    ctx.beginPath();
    ctx.arc(ox + 30, oy + 13, 6.2, 0, Math.PI * 2);
    ctx.fill();

    // Dark cherry branch
    ctx.strokeStyle = '#3b0764';
    ctx.lineWidth = 2.6;
    ctx.beginPath();
    ctx.moveTo(ox, oy + 20);
    ctx.quadraticCurveTo(cx - 2, oy + 16, ox + 31, oy + 24);
    ctx.stroke();

    // Soft blossom petals
    const drawBlossom = (bx: number, by: number, rad: number) => {
      for (let i = 0; i < 5; i++) {
        const a = (i / 5) * Math.PI * 2;
        ctx.fillStyle = i % 2 === 0 ? '#fbcfe8' : '#f472b6';
        ctx.beginPath();
        ctx.arc(bx + Math.cos(a) * rad, by + Math.sin(a) * rad, rad * 0.72, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.fillStyle = '#fdf2f8';
      ctx.beginPath();
      ctx.arc(bx, by, rad * 0.45, 0, Math.PI * 2);
      ctx.fill();
    };
    drawBlossom(ox + 11, oy + 19, 3.0);
    drawBlossom(ox + 21, oy + 15, 2.8);
    drawBlossom(ox + 28, oy + 23, 2.5);

    // Falling petals
    const rand = seedRand(1414);
    for (let i = 0; i < 12; i++) {
      ctx.fillStyle = rand() > 0.5 ? '#fbcfe8' : '#f9a8d4';
      ctx.beginPath();
      ctx.ellipse(ox + 4 + rand() * 32, oy + 28 + rand() * 30, 2.2, 1.1, rand() * Math.PI, 0, Math.PI * 2);
      ctx.fill();
    }

    addTrimBorder(ctx, ox, oy, '#f472b6', '#fce7f3');
  } else if (presetId === 'emerald') {
    const bg = ctx.createLinearGradient(ox, oy, ox, oy + FACE_H);
    bg.addColorStop(0, '#022c22');
    bg.addColorStop(0.5, '#047857');
    bg.addColorStop(1, '#022c22');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    // Octagonal emerald cut gem
    const eGrad = ctx.createLinearGradient(ox + 9, oy + 12, ox + 31, oy + 52);
    eGrad.addColorStop(0, '#d1fae5');
    eGrad.addColorStop(0.35, '#10b981');
    eGrad.addColorStop(1, '#064e3b');
    ctx.fillStyle = eGrad;
    ctx.beginPath();
    ctx.moveTo(ox + 15, oy + 12);
    ctx.lineTo(ox + 25, oy + 12);
    ctx.lineTo(ox + 32, oy + 20);
    ctx.lineTo(ox + 32, oy + 44);
    ctx.lineTo(ox + 25, oy + 52);
    ctx.lineTo(ox + 15, oy + 52);
    ctx.lineTo(ox + 8, oy + 44);
    ctx.lineTo(ox + 8, oy + 20);
    ctx.closePath();
    ctx.fill();

    // Inner bright table facet
    ctx.strokeStyle = 'rgba(209,250,229,0.75)';
    ctx.lineWidth = 1.4;
    ctx.strokeRect(ox + 13, oy + 18, 14, 28);
    ctx.fillStyle = 'rgba(255,255,255,0.22)';
    ctx.fillRect(ox + 13, oy + 18, 6.5, 28);

    addTrimBorder(ctx, ox, oy, '#10b981', '#a7f3d0');
  } else if (presetId === 'galaxy') {
    const bg = ctx.createLinearGradient(ox, oy, ox + FACE_W, oy + FACE_H);
    bg.addColorStop(0, '#020617');
    bg.addColorStop(0.5, '#0f172a');
    bg.addColorStop(1, '#020617');
    ctx.fillStyle = bg;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    const nebA = ctx.createRadialGradient(ox + 12, oy + 22, 2, ox + 14, oy + 24, 20);
    nebA.addColorStop(0, 'rgba(94,234,212,0.7)');
    nebA.addColorStop(0.45, 'rgba(56,189,248,0.35)');
    nebA.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = nebA;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    const nebB = ctx.createRadialGradient(ox + 28, oy + 44, 2, ox + 26, oy + 42, 22);
    nebB.addColorStop(0, 'rgba(167,139,250,0.65)');
    nebB.addColorStop(0.5, 'rgba(30,64,175,0.38)');
    nebB.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = nebB;
    ctx.fillRect(ox, oy, FACE_W, FACE_H);

    addStars(ctx, ox, oy, 38, 1616, ['#ffffff', '#ccfbf1', '#e0f2fe', '#c4b5fd']);
    addTrimBorder(ctx, ox, oy, '#2dd4bf', '#a5f3fc');
  }

  addFabricWeave(ctx, ox, oy);
  ctx.restore();
}

const EDGE_COLORS: Partial<Record<CapePresetId, string>> = {
  horizon: '#38bdf8',
  quasar: '#60a5fa',
  obsidian: '#6366f1',
  migrator: '#d97706',
  creeper: '#10b981',
  phoenix: '#ea580c',
  amethyst: '#a855f7',
  aurora: '#2dd4bf',
  blizzard: '#7dd3fc',
  eclipse: '#eab308',
  enderman: '#c026d3',
  nether: '#ea580c',
  diamond: '#22d3ee',
  sakura: '#f472b6',
  emerald: '#10b981',
  galaxy: '#5eead4',
};

const canvasCache = new Map<CapePresetId, HTMLCanvasElement>();
const previewCache = new Map<CapePresetId, string>();

export function createCapeCanvas(presetId: CapePresetId): HTMLCanvasElement | null {
  if (presetId === 'none' || presetId === 'official' || presetId === 'custom') return null;

  const cached = canvasCache.get(presetId);
  if (cached) return cached;

  const canvas = document.createElement('canvas');
  canvas.width = 64 * CAPE_SCALE; // 256
  canvas.height = 32 * CAPE_SCALE; // 128
  const ctx = canvas.getContext('2d')!;
  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = 'high';

  const edge = EDGE_COLORS[presetId] ?? '#38bdf8';

  // Side / Top / Bottom edges matching Minecraft UV layout scaled 4x
  ctx.fillStyle = edge;
  ctx.fillRect(0, EDGE_W, EDGE_W, FACE_H); // right side
  ctx.fillRect(EDGE_W + FACE_W, EDGE_W, EDGE_W, FACE_H); // left side
  ctx.fillRect(EDGE_W, 0, FACE_W, EDGE_W); // top
  ctx.fillRect(EDGE_W + FACE_W, 0, FACE_W, EDGE_W); // bottom

  // Back of cape (visible when facing character's back) & inner side
  paintCapeFace(ctx, presetId, EDGE_W, EDGE_W);
  paintCapeFace(ctx, presetId, EDGE_W * 2 + FACE_W, EDGE_W);

  canvasCache.set(presetId, canvas);
  return canvas;
}

export function getCapePreviewDataUrl(presetId: CapePresetId): string | null {
  const cached = previewCache.get(presetId);
  if (cached) return cached;

  const source = createCapeCanvas(presetId);
  if (!source) return null;

  const thumb = document.createElement('canvas');
  thumb.width = FACE_W * 3; // 120
  thumb.height = FACE_H * 3; // 192
  const tctx = thumb.getContext('2d')!;
  tctx.imageSmoothingEnabled = true;
  tctx.imageSmoothingQuality = 'high';
  tctx.drawImage(source, EDGE_W, EDGE_W, FACE_W, FACE_H, 0, 0, thumb.width, thumb.height);

  const url = thumb.toDataURL('image/png');
  previewCache.set(presetId, url);
  return url;
}
