import type { WingsId } from '../types/launcher';

export type WingStyle = 'feather' | 'dragon' | 'energy' | 'arch';

export interface WingPreset {
  id: WingsId;
  label: string;
  subtitle: string;
  style: WingStyle;
  isBlazing: boolean;
  spine: string;
  spineDark: string;
  main: string;
  secondary: string;
  tip: string;
  glow: string;
  alpha: number; // 0..255 membrane/feather opacity
  hasStars?: boolean;
  hasHorn?: boolean;
}

export const WING_PRESETS: WingPreset[] = [
  {
    id: 'none',
    label: 'Brak',
    subtitle: 'Ukryj skrzydła',
    style: 'feather',
    isBlazing: false,
    spine: '#334155',
    spineDark: '#0f172a',
    main: '#1e293b',
    secondary: '#0f172a',
    tip: '#475569',
    glow: '#38bdf8',
    alpha: 0,
  },
  // --- New Screenshot-inspired & Custom Wings ---
  {
    id: 'bp_energy',
    label: 'Energy Bull',
    subtitle: 'Red Bull 1:1 — granat, biel, czerwień',
    style: 'energy',
    isBlazing: true,
    spine: '#1e3a8a',
    spineDark: '#090d1a',
    main: '#f1f5f9',
    secondary: '#dc2626',
    tip: '#facc15',
    glow: '#ef4444',
    alpha: 255,
  },
  {
    id: 'bp_midnight',
    label: 'Midnight Arch',
    subtitle: 'Wysokie szafirowe pióra',
    style: 'arch',
    isBlazing: true,
    spine: '#1d4ed8',
    spineDark: '#020617',
    main: '#0f2557',
    secondary: '#071230',
    tip: '#3b82f6',
    glow: '#2563eb',
    alpha: 255,
  },
  {
    id: 'bp_crimson',
    label: 'Crimson Arch',
    subtitle: 'Krwiste wysokie skrzydła',
    style: 'arch',
    isBlazing: true,
    spine: '#ef4444',
    spineDark: '#0d0306',
    main: '#7f1d1d',
    secondary: '#3b070e',
    tip: '#fb923c',
    glow: '#ef4444',
    alpha: 255,
  },
  {
    id: 'bp_emerald',
    label: 'Emerald Arch',
    subtitle: 'Szmaragdowe wysokie pióra',
    style: 'arch',
    isBlazing: true,
    spine: '#10b981',
    spineDark: '#020c08',
    main: '#047857',
    secondary: '#022c22',
    tip: '#6ee7b7',
    glow: '#34d399',
    alpha: 255,
  },
  {
    id: 'bp_cyber',
    label: 'Cyber Arch',
    subtitle: 'Neonowy cyjan i magenta',
    style: 'arch',
    isBlazing: true,
    spine: '#22d3ee',
    spineDark: '#09090b',
    main: '#312e81',
    secondary: '#be185d',
    tip: '#f472b6',
    glow: '#22d3ee',
    alpha: 255,
  },
  {
    id: 'bp_void_arch',
    label: 'Void Seraph',
    subtitle: 'Obsydian i ametystowy blask',
    style: 'arch',
    isBlazing: true,
    spine: '#a855f7',
    spineDark: '#070314',
    main: '#4c1d95',
    secondary: '#1e1b4b',
    tip: '#f5d0fe',
    glow: '#c084fc',
    alpha: 255,
    hasStars: true,
  },
  {
    id: 'bp_monster',
    label: 'Toxic Energy',
    subtitle: 'Czarne z limonkowymi pazurami',
    style: 'energy',
    isBlazing: true,
    spine: '#111827',
    spineDark: '#030504',
    main: '#0a0f0c',
    secondary: '#22c55e',
    tip: '#bef264',
    glow: '#4ade80',
    alpha: 255,
  },
  {
    id: 'bp_ice_volt',
    label: 'Ice Volt',
    subtitle: 'Karbon, biel i elektryczny lód',
    style: 'energy',
    isBlazing: true,
    spine: '#0f172a',
    spineDark: '#020617',
    main: '#f8fafc',
    secondary: '#0284c7',
    tip: '#7dd3fc',
    glow: '#38bdf8',
    alpha: 255,
  },
  // --- Classic BlazingPack Feathered & Dragon ---
  {
    id: 'blazing_angel',
    label: 'Blazing Angel',
    subtitle: 'Klasyczne białe pióra',
    style: 'feather',
    isBlazing: true,
    spine: '#ffffff',
    spineDark: '#cbd5e1',
    main: '#f8fafc',
    secondary: '#dbeafe',
    tip: '#ffffff',
    glow: '#bae6fd',
    alpha: 252,
  },
  {
    id: 'blazing_demon',
    label: 'Blazing Demon',
    subtitle: 'Czarne kości i ogień',
    style: 'dragon',
    isBlazing: true,
    spine: '#18090e',
    spineDark: '#050204',
    main: '#b91c1c',
    secondary: '#7f1d1d',
    tip: '#fb923c',
    glow: '#ef4444',
    alpha: 228,
    hasHorn: true,
  },
  {
    id: 'blazing_gold',
    label: 'Blazing Phoenix',
    subtitle: 'Ogniste skrzydła feniksa',
    style: 'feather',
    isBlazing: true,
    spine: '#fef08a',
    spineDark: '#c2410c',
    main: '#f97316',
    secondary: '#dc2626',
    tip: '#fef08a',
    glow: '#fb923c',
    alpha: 248,
  },
  {
    id: 'bp_dragon',
    label: 'Ender Dragon',
    subtitle: 'Smocze fioletowe błony',
    style: 'dragon',
    isBlazing: true,
    spine: '#11071f',
    spineDark: '#040108',
    main: '#6d28d9',
    secondary: '#3b0764',
    tip: '#e879f9',
    glow: '#c084fc',
    alpha: 228,
    hasHorn: true,
    hasStars: true,
  },
  {
    id: 'bp_galaxy',
    label: 'Galaxy',
    subtitle: 'Kosmiczna mgławica i gwiazdy',
    style: 'feather',
    isBlazing: true,
    spine: '#1e1b4b',
    spineDark: '#09071a',
    main: '#4c1d95',
    secondary: '#0f172a',
    tip: '#67e8f9',
    glow: '#a78bfa',
    alpha: 245,
    hasStars: true,
  },
  {
    id: 'bp_ice',
    label: 'Frost Angel',
    subtitle: 'Kryształowe lodowe pióra',
    style: 'feather',
    isBlazing: true,
    spine: '#e0f2fe',
    spineDark: '#0284c7',
    main: '#38bdf8',
    secondary: '#0369a1',
    tip: '#f0f9ff',
    glow: '#7dd3fc',
    alpha: 220,
    hasStars: true,
  },
  {
    id: 'bp_sakura',
    label: 'Sakura',
    subtitle: 'Różowe anielskie pióra',
    style: 'feather',
    isBlazing: true,
    spine: '#fce7f3',
    spineDark: '#9d174d',
    main: '#f472b6',
    secondary: '#be185d',
    tip: '#fff1f2',
    glow: '#f9a8d4',
    alpha: 246,
    hasStars: true,
  },
  {
    id: 'bp_gold',
    label: 'Royal Gold',
    subtitle: 'Złote królewskie ostrza',
    style: 'feather',
    isBlazing: true,
    spine: '#1c1917',
    spineDark: '#0c0a09',
    main: '#eab308',
    secondary: '#a16207',
    tip: '#fef9c3',
    glow: '#fde047',
    alpha: 250,
  },
  {
    id: 'void_wings',
    label: 'Skrzydła pustki',
    subtitle: 'Klasyczny blokowy styl Void',
    style: 'dragon',
    isBlazing: false,
    spine: '#0f172a',
    spineDark: '#020617',
    main: '#111827',
    secondary: '#1e1b4b',
    tip: '#7dd3fc',
    glow: '#6366f1',
    alpha: 240,
  },
  {
    id: 'ice_wings',
    label: 'Skrzydła lodu',
    subtitle: 'Klasyczne pryzmaty lodu',
    style: 'feather',
    isBlazing: false,
    spine: '#e0f2fe',
    spineDark: '#0284c7',
    main: '#7dd3fc',
    secondary: '#38bdf8',
    tip: '#f0f9ff',
    glow: '#7dd3fc',
    alpha: 215,
  },
];

export function getWingPreset(id: WingsId): WingPreset {
  return WING_PRESETS.find((w) => w.id === id) ?? WING_PRESETS[0];
}

function hexToRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '');
  const num = parseInt(clean, 16);
  return [(num >> 16) & 255, (num >> 8) & 255, num & 255];
}

function lerpRgb(
  c1: [number, number, number],
  c2: [number, number, number],
  t: number,
): [number, number, number] {
  const k = Math.max(0, Math.min(1, t));
  return [
    Math.round(c1[0] + (c2[0] - c1[0]) * k),
    Math.round(c1[1] + (c2[1] - c1[1]) * k),
    Math.round(c1[2] + (c2[2] - c1[2]) * k),
  ];
}

function packRgba(rgb: [number, number, number], a: number): [number, number, number, number] {
  return [rgb[0], rgb[1], rgb[2], Math.max(0, Math.min(255, Math.round(a)))];
}

function evalArchPlume(pIdx: number, s: number): [number, number, number] {
  if (pIdx === 0) {
    const x = 1 + 60 * s;
    const y = 33 + 11 * Math.sin(s * Math.PI * 0.92) - 31 * Math.pow(s, 1.65);
    const hw = 4.6 * (1 - s * 0.78);
    return [x, y, Math.max(0.85, hw)];
  }
  if (pIdx === 1) {
    const x = 2 + 57 * s;
    const y = 37 + 12 * Math.sin(s * Math.PI * 0.92) - 21 * Math.pow(s, 1.60);
    const hw = 4.3 * (1 - s * 0.80);
    return [x, y, Math.max(0.85, hw)];
  }
  if (pIdx === 2) {
    const x = 3 + 50 * s;
    const y = 42 + 12 * Math.sin(s * Math.PI * 0.90) - 11 * Math.pow(s, 1.50);
    const hw = 4.0 * (1 - s * 0.80);
    return [x, y, Math.max(0.85, hw)];
  }
  const x = 4 + 38 * s;
  const y = 47 + 10 * Math.sin(s * Math.PI * 0.88) - 2 * Math.pow(s, 1.40);
  const hw = 3.9 * (1 - s * 0.78);
  return [x, y, Math.max(0.85, hw)];
}

/**
 * Generates a crisp 64x64 pixel-art BlazingPack-style wing texture (SINGLE wing, attached at x=0, sweeping right to x=63).
 * Identical mathematical silhouette to VoidCosmeticsManager.generateWingImage() in all 6 Fabric Java mods!
 */
export function renderWingCanvas(id: WingsId, flipText = false): HTMLCanvasElement {
  const W = 64;
  const H = 64;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d')!;
  const img = ctx.createImageData(W, H);
  const data = img.data;

  const preset = getWingPreset(id);
  if (id === 'none') {
    ctx.putImageData(img, 0, 0);
    return canvas;
  }

  const spine = hexToRgb(preset.spine);
  const spineDark = hexToRgb(preset.spineDark);
  const main = hexToRgb(preset.main);
  const sec = hexToRgb(preset.secondary);
  const tip = hexToRgb(preset.tip);
  const glow = hexToRgb(preset.glow);
  const baseAlpha = preset.alpha;

  const setPx = (x: number, y: number, rgb: [number, number, number], a: number) => {
    if (x < 0 || x >= W || y < 0 || y >= H) return;
    const idx = (y * W + x) * 4;
    const p = packRgba(rgb, a);
    data[idx] = p[0];
    data[idx + 1] = p[1];
    data[idx + 2] = p[2];
    data[idx + 3] = p[3];
  };

  // --- STYLE 1: High-arch soaring multi-plume layered wings (Midnight Arch & original variants) ---
  if (preset.style === 'arch') {
    const mask = new Uint8Array(W * H);
    const sMap = new Float32Array(W * H);
    const dMap = new Float32Array(W * H);

    // Dense inner shoulder hub attaching cleanly to player's upper back
    for (let y = 28; y <= 52; y++) {
      for (let x = 0; x <= 14; x++) {
        const dx = (x - 2) / 11.5;
        const dy = (y - 40.5) / 10.5;
        if (dx * dx + dy * dy <= 1.0) {
          const i = y * W + x;
          mask[i] = 1;
          sMap[i] = x / 64;
          dMap[i] = (y - 40.5) / 10.5;
        }
      }
    }

    // 4 sweeping separated tapering feather plumes
    for (let p = 0; p < 4; p++) {
      for (let step = 0; step < 260; step++) {
        const s = step / 259;
        const [cx, cy, hw] = evalArchPlume(p, s);
        let barb = 0;
        if (s > 0.22 && s < 0.92) {
          const bw = Math.sin(s * Math.PI * (12 - p * 2));
          if (bw < -0.45) barb = -1.0;
        }
        const yMin = Math.max(0, Math.floor(cy - hw - 1));
        const yMax = Math.min(H - 1, Math.ceil(cy + hw + 2));
        const xMin = Math.max(0, Math.floor(cx - 1));
        const xMax = Math.min(W - 1, Math.ceil(cx + 2));
        for (let y = yMin; y <= yMax; y++) {
          const dy = y - cy;
          if (dy >= -hw && dy <= hw + barb) {
            for (let x = xMin; x <= xMax; x++) {
              const i = y * W + x;
              mask[i] = p + 1;
              sMap[i] = s;
              dMap[i] = dy / Math.max(1, hw);
            }
          }
        }
      }
    }

    for (let y = 0; y < H; y++) {
      for (let x = 0; x < W; x++) {
        const i = y * W + x;
        const pId = mask[i];
        if (!pId) continue;

        let isOuterEdge = false;
        let isPlumeSeam = false;
        const dirs = [[-1, 0], [1, 0], [0, -1], [0, 1]];
        for (const [ox, oy] of dirs) {
          const nx = x + ox;
          const ny = y + oy;
          if (nx < 0 || nx >= W || ny < 0 || ny >= H || mask[ny * W + nx] === 0) {
            isOuterEdge = true;
            break;
          }
          if (mask[ny * W + nx] !== pId) {
            isPlumeSeam = true;
          }
        }

        if (isOuterEdge) {
          setPx(x, y, spineDark, 255);
          continue;
        }

        const s = sMap[i];
        const dn = dMap[i]; // -1 top edge .. +1 bottom edge
        const isCyberSplit = id === 'bp_cyber' && pId >= 3;
        const activeSpine = isCyberSplit ? tip : spine;
        const activeMain = isCyberSplit ? sec : main;

        if (isPlumeSeam) {
          setPx(x, y, lerpRgb(spineDark, activeMain, 0.25), 255);
          continue;
        }

        // Layered chevron feather scales + glowing central quill ridge
        const scaleWave = Math.sin(s * 28 - Math.abs(dn) * 3.4);
        const isScaleDark = scaleWave < -0.58;
        const isQuill = Math.abs(dn + 0.12) < 0.22;
        const isUpperHighlight = dn < -0.45 && s > 0.15;

        let col = lerpRgb(sec, activeMain, 0.35 + (1 - Math.abs(dn)) * 0.65);
        if (isQuill) {
          col = lerpRgb(activeSpine, tip, Math.min(1, s * 0.85));
        } else if (isUpperHighlight) {
          col = lerpRgb(activeMain, activeSpine, 0.55);
        } else if (isScaleDark) {
          col = lerpRgb(col, spineDark, 0.45);
        }

        // Outer feather tip glow boost
        if (s > 0.72) {
          col = lerpRgb(col, isCyberSplit ? glow : tip, (s - 0.72) / 0.28 * 0.65);
        }

        if (preset.hasStars) {
          const hash = ((x * 73856093) ^ (y * 19349663)) >>> 0;
          if (hash % 47 === 0) col = tip;
        }

        setPx(x, y, col, baseAlpha);
      }
    }

    ctx.putImageData(img, 0, 0);
    return canvas;
  }

  // --- STYLE 2: Bold graphic Energy wings (Red Bull / Toxic Energy / Ice Volt) ---
  if (preset.style === 'energy') {
    // --- Exact 1:1 Screenshot Red Bull Wing Bitmap (bp_energy) ---
    if (id === 'bp_energy') {
      const BG: string[] = [
        '................................................................',
        '................................................................',
        '................................................................',
        '................................................................',
        '................................................................',
        '................................................................',
        '................................................................',
        '..........................................................######',
        '....................................................######RRRRX#',
        '..............................................######BBBBBRRRRRX#',
        '........................................######BBBBBBBBBBRRRRRXX#',
        '..................................######BBBBBBBBBBBBBBBRRRRRRXX#',
        '............................######BBBBBBBBBBBBBBBBBBBBRRRRRRRX#.',
        '......................######BBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRRXX#.',
        '..................####BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRRXX#..',
        '...............###BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRXX#...',
        '............###WWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRXX#...',
        '..........##WWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRXX#....',
        '........##WWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRXX#....',
        '......##WWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRXX#.....',
        '.....#WWWWWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBRRRRXX#......',
        '....#WWWWWWWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBWWWWWRX#.......',
        '...#WWWWWWWWWWWWWWWWWWWWWWWWBBYYYYYBBBBBBBBBBBBWWWWWWWW#........',
        '..#WWWWWWWWWWWWWWWWWWWWWWWWWYYYYYYYYYBBBBBBBBWWWWWWWWWW#........',
        '..#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGYBBBBBWWWWWWWWWWWWW#........',
        '.#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWWWWWWRR#.........',
        '.#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWWWWWRRR#.........',
        '.#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWWWRRRRX#.........',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWRRRRRXX#.........',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWRRRRRRXX#..........',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGYYWWWWWRRRRRRRXX#...........',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWWYYYYYYYYYYWWWWWRRRRRRRXX#............',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWWWWYYYYYYYWRRRRRRRRRRRXX#.............',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWWWWBYYYYYRRRRRRRRRRRXXX#..............',
        '#WWWWWWWWWWWWWWWWWWWWWWWWWBBBBBBBBBRRRRRRRRRXXX##...............',
        '#WWWWWWWWWWWWWWWWWWWWWWBBBBBBBBBBBRRRRRRRRXXX##.................',
        '#WWWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBRRRRRRRRXX#....................',
        '#WWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBRRRRRRRRXX#.....................',
        '#WWWWWWWWWWWWWBBBBBBBBBBBBBBBBBRRRRRRRXX##......................',
        '#WWWWWWWWWWBBBBBBBBBBBBBBBBBBBRRRRRRXX##........................',
        '#WWWWWWWBBBBBBBBBBBBBBBBBBBBBRRRRRXX##..........................',
        '#WWWWBBBBBBBBBBBBBBBBBBBBBBBRRRRXX##............................',
        '#WBBBBBBBBBBBBBBBBBBBBBBBBBRRRXX##..............................',
        '#BBBBBBBBBBBBBBBBBBBBBBBBBRRRX#.................................',
        '#BBBBBBBBBBBBBBBBBBBBBBBBBRX##..................................',
        '#BBBBBBBBBBBBBBBBBBBBBBBB###....................................',
        '#BBBBBBBBBBBBBBBBBBBB#####......................................',
        '#####################...........................................',
      ];
      const PAL: Record<string, [number, number, number]> = {
        '#': [10, 12, 22],
        B: [29, 78, 216],
        W: [248, 250, 252],
        R: [225, 29, 36],
        X: [175, 18, 26],
        Y: [250, 204, 21],
        G: [254, 238, 95],
      };
      const yOff = 8;
      for (let ry = 0; ry < BG.length; ry++) {
        const row = BG[ry];
        for (let x = 0; x < 64; x++) {
          const ch = row[x];
          if (ch === '.') continue;
          const rgb = PAL[ch];
          if (rgb) setPx(x, ry + yOff, rgb, 255);
        }
      }
      // Crisp 4x7 Red Bull letters matching exact screenshot placement
      const F: Record<string, string[]> = {
        R: ['####', '#  #', '####', '# # ', '#  #', '#  #', '#  #'],
        E: ['####', '#   ', '#   ', '### ', '#   ', '#   ', '####'],
        D: ['### ', '#  #', '#  #', '#  #', '#  #', '#  #', '### '],
        B: ['### ', '#  #', '#  #', '### ', '#  #', '#  #', '### '],
        U: ['#  #', '#  #', '#  #', '#  #', '#  #', '#  #', '####'],
        L: ['#   ', '#   ', '#   ', '#   ', '#   ', '#   ', '####'],
      };
      const stamp = (word: string, x0: number, y0: number) => {
        const tw = word.length * 5 - 1;
        for (let ci = 0; ci < word.length; ci++) {
          const bmp = F[word[ci]];
          if (!bmp) continue;
          for (let r = 0; r < 7; r++) {
            for (let c = 0; c < 4; c++) {
              if (bmp[r][c] !== '#') continue;
              const lx = flipText ? tw - 1 - (ci * 5 + c) : ci * 5 + c;
              const px = x0 + lx;
              const py = y0 + r + yOff;
              if (px >= 0 && px < 64 && py >= 0 && py < 64) {
                setPx(px, py, [235, 28, 38], 255);
              }
            }
          }
        }
      };
      stamp('RED', 31, 15);
      stamp('BULL', 4, 25);

      ctx.putImageData(img, 0, 0);
      return canvas;
    }

    const mask = new Uint8Array(W * H);
    const ytArr = new Float32Array(W);
    const ybArr = new Float32Array(W);

    for (let x = 0; x < W; x++) {
      const u = x / 63;
      let yt: number;
      if (u < 0.44) {
        const k = u / 0.44;
        yt = 26 - Math.sin(k * Math.PI * 0.5) * 14;
      } else {
        const k = (u - 0.44) / 0.56;
        yt = 12 - k * 3.5;
      }
      let yb: number;
      if (u < 0.36) {
        const k = u / 0.36;
        yb = 46 + Math.sin(k * Math.PI) * 4.5;
      } else if (u < 0.72) {
        const k = (u - 0.36) / 0.36;
        yb = 49 - k * 14 + Math.sin(k * Math.PI * 3) * 1.9;
      } else {
        const k = (u - 0.72) / 0.28;
        yb = 35 - k * 19 + Math.sin(k * Math.PI * 2) * 1.6;
      }
      if (x >= 62) {
        yt += 1.5;
        yb -= 1.5;
      }
      ytArr[x] = yt;
      ybArr[x] = yb;
      for (let y = Math.round(yt); y <= Math.round(yb); y++) {
        if (y >= 0 && y < H) mask[y * W + x] = 1;
      }
    }

    const isMonster = id === 'bp_monster';
    const isIceVolt = id === 'bp_ice_volt';

    for (let y = 0; y < H; y++) {
      for (let x = 0; x < W; x++) {
        if (!mask[y * W + x]) continue;

        let isEdge = false;
        let isOuterThick = false;
        for (const [ox, oy] of [[-1, 0], [1, 0], [0, -1], [0, 1]]) {
          const nx = x + ox;
          const ny = y + oy;
          if (nx < 0 || nx >= W || ny < 0 || ny >= H || !mask[ny * W + nx]) {
            isEdge = true;
            break;
          }
        }
        const yt = ytArr[x];
        const yb = ybArr[x];
        if (!isEdge && (y - yt < 1.8 || yb - y < 1.8 || x <= 1)) {
          isOuterThick = true;
        }
        if (isEdge || isOuterThick) {
          setPx(x, y, spineDark, 255);
          continue;
        }

        const u = x / 63;
        const v = (y - yt) / Math.max(1, yb - yt);

        if (isMonster) {
          // Matte black body with 3 jagged neon lime energy claw slashes
          let col: [number, number, number] = lerpRgb(main, spine, v * 0.4);
          const s1 = Math.abs((x - 16) * 0.9 - (y - 26) * 0.55);
          const s2 = Math.abs((x - 28) * 0.9 - (y - 22) * 0.55);
          const s3 = Math.abs((x - 40) * 0.9 - (y - 19) * 0.55);
          const inSlash =
            (x > 10 && x < 24 && s1 < 2.2) ||
            (x > 20 && x < 38 && s2 < 2.5) ||
            (x > 33 && x < 50 && s3 < 2.1);
          if (inSlash) {
            col = lerpRgb(sec, tip, 0.45 + 0.5 * (1 - v));
          } else if (u > 0.78 || v > 0.80) {
            col = lerpRgb(sec, glow, 0.5);
          } else if (v < 0.20) {
            col = lerpRgb(main, sec, 0.55);
          }
          // Chunky dark feather step cuts on outer lower tips
          if (u > 0.56 && v > 0.62 && Math.sin(u * Math.PI * 12) < -0.55) {
            col = spineDark;
          }
          setPx(x, y, col, 255);
        } else {
          // Ice Volt energy wing
          const sunCx = 18;
          const sunCy = 30;
          const sunDist = Math.hypot(x - sunCx, y - sunCy);
          const sunR = 9.5;
          const isBottomAccent = v > 0.85 || (u > 0.85 && v > 0.34);
          const isUpperBand = v < 0.25 - (u - 0.3) * 0.08;
          const isShoulderSlash = x >= 4 && x <= 12 && Math.abs((y - 26) - (x - 4) * 1.15) < 1.8 && v > 0.56;

          let col: [number, number, number];
          if (sunDist < sunR) {
            col = sunDist < sunR - 2.6 ? [224, 242, 254] : lerpRgb(tip, glow, 0.45);
          } else if (isBottomAccent || isShoulderSlash) {
            col = yb - y < 4.2 || x >= 58 ? lerpRgb(sec, spineDark, 0.22) : sec;
            if (u > 0.54 && Math.sin(u * Math.PI * 13) < -0.72) col = spineDark;
          } else if (isUpperBand) {
            col = lerpRgb(spine, [30, 41, 59], v * 1.6);
            if (y - yt < 4.0) col = lerpRgb(col, glow, 0.42);
          } else {
            col = lerpRgb([255, 255, 255], [226, 232, 240], Math.max(0, v - 0.42) * 0.75);
          }
          setPx(x, y, col, 255);
        }
      }
    }

    if (isIceVolt) {
      const bullRows = [
        '#    #                  ##',
        '##  #                   # ',
        ' ###     #######       #  ',
        ' ####  ###########    ##  ',
        '###################   #   ',
        ' #####################    ',
        '  ####################    ',
        '   ###################    ',
        '   ####   ####  ######    ',
        '  ###      ##   ### ###   ',
        '  ##            ##   ###  ',
        '   ##          ##     ##  ',
        '    ##         ##     ##  ',
      ];
      const bx0 = 20;
      const by0 = 21;
      for (let r = 0; r < bullRows.length; r++) {
        for (let c = 0; c < bullRows[r].length; c++) {
          if (bullRows[r][c] !== '#') continue;
          const px = bx0 + c;
          const py = by0 + r;
          if (px < 0 || px >= W || py < 0 || py >= H || !mask[py * W + px]) continue;
          const col: [number, number, number] = r <= 3 ? [125, 211, 252] : r >= 8 ? [12, 74, 110] : [2, 132, 199];
          setPx(px, py, col, 255);
        }
      }
    }

    ctx.putImageData(img, 0, 0);
    return canvas;
  }

  // --- STYLE 3 & 4: Classic BlazingPack Feathered & Dragon-Bat wings ---
  const topEdge = (x: number): number => {
    const u = x / 63;
    if (preset.style === 'dragon') {
      if (u < 0.40) {
        const k = u / 0.40;
        return 30 - Math.sin(k * Math.PI * 0.5) * 24;
      }
      const k = (u - 0.40) / 0.60;
      return 6 + k * k * 14;
    }
    if (u < 0.46) {
      const k = u / 0.46;
      return 29 - Math.sin(k * Math.PI * 0.5) * 25;
    }
    const k = (u - 0.46) / 0.54;
    return 4 + Math.pow(k, 1.35) * 18;
  };

  const botEdge = (x: number): number => {
    const u = x / 63;
    if (preset.style === 'dragon') {
      if (u < 0.34) {
        const k = u / 0.34;
        return 46 + Math.sin(k * Math.PI) * 10 - k * 2;
      } else if (u < 0.67) {
        const k = (u - 0.34) / 0.33;
        return 52 - Math.sin(k * Math.PI) * 14 + (1 - k) * 4;
      } else {
        const k = (u - 0.67) / 0.33;
        return 44 - Math.sin(k * Math.PI) * 13 - k * 19;
      }
    }
    const env = Math.sin(Math.min(1, u * 0.96) * Math.PI * 0.88 + 0.16);
    let base = 24 + env * 34;
    if (u > 0.72) {
      base -= Math.pow((u - 0.72) / 0.28, 1.2) * 26;
    }
    const toothWave = Math.sin(u * Math.PI * 13.0);
    const notch = toothWave < -0.55 ? (toothWave + 0.55) * 10.5 : toothWave * 3.0;
    return Math.min(62, Math.max(topEdge(x) + 4, base + notch));
  };

  for (let x = 0; x < W; x++) {
    const u = x / 63;
    const yt = topEdge(x);
    const yb = botEdge(x);
    if (yb <= yt) continue;
    const span = Math.max(1, yb - yt);

    for (let y = Math.floor(yt); y <= Math.ceil(yb); y++) {
      if (y < 0 || y >= H) continue;
      const v = Math.max(0, Math.min(1, (y - yt) / span));

      if (preset.style === 'dragon') {
        const boneThick = u < 0.42 ? 4.2 : 3.4 - (u - 0.42) * 2.2;
        const isTopBone = y - yt < boneThick;
        const dFinger1 = Math.abs((x - 25) * 0.92 - (y - 6) * 0.18);
        const dFinger2 = Math.abs((x - 25) * 0.70 - (y - 6) * 0.72);
        const dFinger3 = Math.abs((x - 25) * 0.25 - (y - 6) * 0.96);
        const isFinger =
          x >= 23 && y >= 6 && (dFinger1 < 1.35 || dFinger2 < 1.25 || (x < 42 && dFinger3 < 1.2));
        const isBottomRim = yb - y < 1.65;
        const isInnerBorder = x <= 1 && y >= yt && y <= yb;

        if (isTopBone || isFinger || isInnerBorder) {
          const ridge = y - yt < 1.5 || isFinger ? spine : spineDark;
          const rim = y - yt < 1.1 ? lerpRgb(spine, glow, 0.35) : ridge;
          setPx(x, y, rim, 255);
        } else if (isBottomRim) {
          setPx(x, y, lerpRgb(tip, glow, 0.55), 248);
        } else {
          const vein = Math.sin(u * 38 + v * 12) * 0.5 + 0.5;
          let col = lerpRgb(sec, main, Math.pow(v, 0.75) * 0.85 + 0.15);
          if (v > 0.72) col = lerpRgb(col, tip, ((v - 0.72) / 0.28) * 0.75);
          if (vein > 0.90) col = lerpRgb(col, glow, 0.28);
          if (y - yt < boneThick + 2.5) col = lerpRgb(col, spineDark, 0.45);
          setPx(x, y, col, baseAlpha);
        }
      } else {
        const boneThick = 4.2 - u * 1.8;
        const isTopEdge = y - yt < boneThick;
        const featherIdx = u * 7.2 + v * 1.35;
        const frac = featherIdx - Math.floor(featherIdx);
        const isFeatherSeam = frac < 0.08 || frac > 0.93;
        const tierMid = Math.abs(v - 0.34) < 0.06 || Math.abs(v - 0.62) < 0.05;
        const isBottomTip = yb - y < 2.8;
        const isOuterHighlight = x >= W - 3 || y - yt < 1.3;

        if (isOuterHighlight) {
          setPx(x, y, lerpRgb(tip, glow, 0.5), Math.min(255, baseAlpha + 12));
        } else if (isTopEdge) {
          const boneCol = lerpRgb(spine, spineDark, (y - yt) / Math.max(1, boneThick));
          setPx(x, y, boneCol, 255);
        } else if (isBottomTip) {
          setPx(x, y, lerpRgb(tip, glow, 0.35), Math.min(255, baseAlpha + 8));
        } else {
          let col = v < 0.36 ? lerpRgb(spine, main, v / 0.36) : lerpRgb(main, sec, (v - 0.36) / 0.64);
          if (v > 0.68) col = lerpRgb(col, tip, ((v - 0.68) / 0.32) * 0.55);
          if (isFeatherSeam) col = lerpRgb(col, spineDark, 0.46);
          else if (tierMid) col = lerpRgb(col, glow, 0.25);
          if (Math.abs(frac - 0.5) < 0.09 && v > 0.14 && v < 0.90) {
            col = lerpRgb(col, tip, 0.38);
          }
          setPx(x, y, col, baseAlpha);
        }
      }

      if (preset.hasStars) {
        const hash = ((x * 73856093) ^ (y * 19349663)) >>> 0;
        if (hash % 53 === 0 && v > 0.15 && v < 0.88) {
          setPx(x, y, tip, 255);
        } else if (hash % 97 === 0 && v > 0.2 && v < 0.82) {
          setPx(x, y, glow, 240);
        }
      }
    }
  }

  if (preset.hasHorn) {
    const hx = 25;
    const hy = Math.round(topEdge(hx));
    for (let i = 0; i < 6; i++) {
      setPx(hx - Math.floor(i * 0.35), hy - i, i >= 4 ? tip : spine, 255);
      setPx(hx + 1 - Math.floor(i * 0.35), hy - i, i >= 3 ? tip : spineDark, 255);
    }
  }

  ctx.putImageData(img, 0, 0);
  return canvas;
}

const previewCache = new Map<WingsId, string>();

/**
 * Generates the crisp 48x20 transparent-background iconic twin-bull + golden-sun Red Bull emblem
 * that spans across the player's back from one wing shoulder to the other!
 */
export function renderRedBullEmblemCanvas(): HTMLCanvasElement {
  const W = 48;
  const H = 20;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d')!;
  const img = ctx.createImageData(W, H);
  const data = img.data;

  const setP = (x: number, y: number, r: number, g: number, b: number, a: number) => {
    if (x < 0 || x >= W || y < 0 || y >= H) return;
    const idx = (y * W + x) * 4;
    data[idx] = r;
    data[idx + 1] = g;
    data[idx + 2] = b;
    data[idx + 3] = a;
  };

  // Right bull charging LEFT toward center golden sun (mirrored to left half!)
  const HALF_BULL = [
    '                     ',
    '                     ',
    '                     ',
    '                     ',
    '            #       #',
    '      ###  ##      # ',
    '   ##### ####     ## ',
    '  ###########     #  ',
    '  ############## ##  ',
    '  ################   ',
    '   ###############   ',
    '    ##############   ',
    '   #### ### #####    ',
    '  ###        # ###   ',
    '  ##          #  ##  ',
    '              #   ## ',
    '                     ',
    '                     ',
    '                     ',
    '                     ',
  ];

  // Silhouette mask: 0=empty, 1=sun, 2=bull
  const mask = new Uint8Array(W * H);
  for (let y = 0; y < H; y++) {
    for (let x = 0; x < W; x++) {
      if (Math.hypot(x - 23.5, y - 9.5) <= 6.8) {
        mask[y * W + x] = 1;
      }
    }
  }
  for (let y = 0; y < H; y++) {
    const row = HALF_BULL[y];
    for (let c = 0; c < row.length; c++) {
      if (row[c] !== '#') continue;
      const rx = 24 + c;
      const lx = 23 - c;
      if (rx >= 0 && rx < W) mask[y * W + rx] = 2;
      if (lx >= 0 && lx < W) mask[y * W + lx] = 2;
    }
  }

  // Paint subtle crisp 1px dark contour on outer boundary so emblem pops on any skin color
  for (let y = 0; y < H; y++) {
    for (let x = 0; x < W; x++) {
      if (mask[y * W + x] !== 0) continue;
      let touches = false;
      for (const [ox, oy] of [[-1, 0], [1, 0], [0, -1], [0, 1]]) {
        const nx = x + ox;
        const ny = y + oy;
        if (nx >= 0 && nx < W && ny >= 0 && ny < H && mask[ny * W + nx] !== 0) {
          touches = true;
          break;
        }
      }
      if (touches) setP(x, y, 12, 10, 24, 210);
    }
  }

  // Paint golden sun & bold crimson-red charging bulls
  for (let y = 0; y < H; y++) {
    for (let x = 0; x < W; x++) {
      const m = mask[y * W + x];
      if (m === 1) {
        const d = Math.hypot(x - 23.5, y - 9.5);
        if (d < 4.5) setP(x, y, 254, 235, 90, 255);
        else setP(x, y, 250, 204, 21, 255);
      } else if (m === 2) {
        if (y <= 6) setP(x, y, 239, 52, 62, 255);
        else if (y >= 13) setP(x, y, 168, 18, 32, 255);
        else setP(x, y, 220, 28, 38, 255);
      }
    }
  }

  ctx.putImageData(img, 0, 0);
  return canvas;
}

/** Returns a mirrored pair-of-wings data URL preview for the Cosmetics card grid. */
export function getWingPairPreviewUrl(id: WingsId): string | null {
  if (id === 'none') return null;
  const cached = previewCache.get(id);
  if (cached) return cached;
  if (typeof document === 'undefined') return null;

  const singleRight = renderWingCanvas(id, false);
  const singleLeft = id === 'bp_energy' ? renderWingCanvas(id, true) : singleRight;
  const out = document.createElement('canvas');
  out.width = 136;
  out.height = 68;
  const ctx = out.getContext('2d');
  if (!ctx) return null;
  ctx.imageSmoothingEnabled = false;

  // Right wing (sweeps right)
  ctx.drawImage(singleRight, 70, 2, 64, 64);
  // Left wing (mirrored, sweeps left — text stays forward/readable!)
  ctx.save();
  ctx.translate(66, 2);
  ctx.scale(-1, 1);
  ctx.drawImage(singleLeft, 0, 0, 64, 64);
  ctx.restore();


  const url = out.toDataURL('image/png');
  previewCache.set(id, url);
  return url;
}
