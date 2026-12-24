/**
 * Shared GPU detection and procedural 64x64 Minecraft skin utilities.
 */

let cachedSoftwareGl: boolean | null = null;

export function detectSoftwareWebGL(): boolean {
  if (cachedSoftwareGl !== null) return cachedSoftwareGl;
  try {
    const canvas = document.createElement('canvas');
    const gl = canvas.getContext('webgl2') || canvas.getContext('webgl');
    if (!gl) {
      cachedSoftwareGl = true;
      return true;
    }
    const ext = gl.getExtension('WEBGL_debug_renderer_info');
    const param = ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER;
    const gpu = String(gl.getParameter(param) || '');
    gl.getExtension('WEBGL_lose_context')?.loseContext();
    cachedSoftwareGl = /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(gpu);
    return cachedSoftwareGl;
  } catch {
    cachedSoftwareGl = true;
    return true;
  }
}

function px(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  color: string,
) {
  ctx.fillStyle = color;
  ctx.fillRect(x, y, w, h);
}

/**
 * Generates a crisp, high-contrast 64x64 cosmic-obsidian Minecraft explorer skin
 * used as fallback when offline or before a user signs in.
 */
export function createFallbackSkinCanvas(variant: 'cosmic' | 'classic' = 'cosmic'): HTMLCanvasElement {
  const canvas = document.createElement('canvas');
  canvas.width = 64;
  canvas.height = 64;
  const ctx = canvas.getContext('2d')!;
  ctx.imageSmoothingEnabled = false;

  if (variant === 'cosmic') {
    // Deep obsidian & glacial ice astronaut/explorer
    const dark1 = '#0f1628';
    const dark2 = '#172238';
    const dark3 = '#0a0f1c';
    const visor = '#38bdf8';
    const visorBright = '#e0f2fe';
    const trim = '#7dd3fc';
    const steel = '#334155';

    // Head base (0..32, 0..16)
    px(ctx, 8, 0, 8, 8, dark2); // top
    px(ctx, 16, 0, 8, 8, dark3); // bottom
    px(ctx, 0, 8, 8, 8, dark1); // right
    px(ctx, 8, 8, 8, 8, dark1); // front
    px(ctx, 16, 8, 8, 8, dark1); // left
    px(ctx, 24, 8, 8, 8, dark2); // back
    // Glowing amber visor band on front face
    px(ctx, 9, 11, 6, 2, visor);
    px(ctx, 10, 11, 2, 1, visorBright);
    px(ctx, 8, 10, 8, 1, steel);
    px(ctx, 8, 13, 8, 1, steel);
    // Side ear details
    px(ctx, 2, 11, 3, 2, trim);
    px(ctx, 19, 11, 3, 2, trim);
    // Hat rim (32..64, 0..16)
    px(ctx, 40, 8, 8, 1, trim);
    px(ctx, 40, 15, 8, 1, steel);
    px(ctx, 40, 10, 1, 4, trim);
    px(ctx, 47, 10, 1, 4, trim);

    // Torso (16..40, 16..32)
    px(ctx, 20, 16, 8, 4, dark2); // top
    px(ctx, 28, 16, 8, 4, dark3); // bottom
    px(ctx, 16, 20, 4, 12, dark1); // right
    px(ctx, 20, 20, 8, 12, dark2); // front
    px(ctx, 28, 20, 4, 12, dark1); // left
    px(ctx, 32, 20, 8, 12, dark1); // back
    // Chest singularity core
    px(ctx, 22, 22, 4, 4, dark3);
    px(ctx, 23, 23, 2, 2, visor);
    px(ctx, 23, 23, 1, 1, visorBright);
    // Belt
    px(ctx, 20, 29, 8, 2, steel);
    px(ctx, 23, 29, 2, 2, trim);
    // Back pack glow strip
    px(ctx, 34, 22, 4, 6, steel);
    px(ctx, 35, 24, 2, 2, visor);

    // Right arm (40..56, 16..32)
    px(ctx, 44, 16, 4, 4, dark2);
    px(ctx, 48, 16, 4, 4, dark3);
    px(ctx, 40, 20, 16, 12, dark1);
    px(ctx, 40, 28, 16, 2, trim);
    px(ctx, 40, 30, 16, 2, steel);

    // Left arm (32..48, 48..64)
    px(ctx, 36, 48, 4, 4, dark2);
    px(ctx, 40, 48, 4, 4, dark3);
    px(ctx, 32, 52, 16, 12, dark1);
    px(ctx, 32, 60, 16, 2, trim);
    px(ctx, 32, 62, 16, 2, steel);

    // Right leg (0..16, 16..32)
    px(ctx, 4, 16, 4, 4, dark2);
    px(ctx, 8, 16, 4, 4, dark3);
    px(ctx, 0, 20, 16, 12, dark2);
    px(ctx, 0, 28, 16, 4, dark3);
    px(ctx, 4, 27, 4, 1, steel);

    // Left leg (16..32, 48..64)
    px(ctx, 20, 48, 4, 4, dark2);
    px(ctx, 24, 48, 4, 4, dark3);
    px(ctx, 16, 52, 16, 12, dark2);
    px(ctx, 16, 60, 16, 4, dark3);
    px(ctx, 20, 59, 4, 1, steel);
  } else {
    // Classic Steve-inspired fallback
    const skin = '#c68c64';
    const skinDark = '#a8704a';
    const hair = '#3b2416';
    const shirt = '#1e788f';
    const shirtDark = '#155a6c';
    const pants = '#2c3a8c';
    const shoes = '#4b4b4f';

    px(ctx, 8, 0, 8, 8, hair);
    px(ctx, 16, 0, 8, 8, skinDark);
    px(ctx, 0, 8, 8, 8, skin);
    px(ctx, 0, 8, 8, 2, hair);
    px(ctx, 8, 8, 8, 8, skin);
    px(ctx, 8, 8, 8, 2, hair);
    px(ctx, 9, 12, 2, 1, '#ffffff');
    px(ctx, 10, 12, 1, 1, '#312e81');
    px(ctx, 13, 12, 2, 1, '#ffffff');
    px(ctx, 13, 12, 1, 1, '#312e81');
    px(ctx, 11, 13, 2, 1, skinDark);
    px(ctx, 10, 14, 4, 1, '#6b3e2e');
    px(ctx, 16, 8, 8, 8, skin);
    px(ctx, 16, 8, 8, 2, hair);
    px(ctx, 24, 8, 8, 8, hair);

    // Torso
    px(ctx, 20, 16, 8, 4, shirtDark);
    px(ctx, 28, 16, 8, 4, pants);
    px(ctx, 16, 20, 24, 12, shirt);
    px(ctx, 22, 20, 4, 2, skin);

    // Arms
    px(ctx, 44, 16, 4, 4, shirtDark);
    px(ctx, 48, 16, 4, 4, skinDark);
    px(ctx, 40, 20, 16, 4, shirt);
    px(ctx, 40, 24, 16, 8, skin);

    px(ctx, 36, 48, 4, 4, shirtDark);
    px(ctx, 40, 48, 4, 4, skinDark);
    px(ctx, 32, 52, 16, 4, shirt);
    px(ctx, 32, 56, 16, 8, skin);

    // Legs
    px(ctx, 4, 16, 4, 4, pants);
    px(ctx, 8, 16, 4, 4, shoes);
    px(ctx, 0, 20, 16, 10, pants);
    px(ctx, 0, 30, 16, 2, shoes);

    px(ctx, 20, 48, 4, 4, pants);
    px(ctx, 24, 48, 4, 4, shoes);
    px(ctx, 16, 52, 16, 10, pants);
    px(ctx, 16, 62, 16, 2, shoes);
  }

  return canvas;
}

/**
 * Extracts a crisp 64x64 avatar head (with hat overlay) as a data URL
 * from a loaded HTMLImageElement or canvas.
 */
export function extractHeadAvatarDataUrl(source: HTMLImageElement | HTMLCanvasElement): string {
  const c = document.createElement('canvas');
  c.width = 64;
  c.height = 64;
  const ctx = c.getContext('2d')!;
  ctx.imageSmoothingEnabled = false;

  const w = source instanceof HTMLImageElement ? source.naturalWidth : source.width;
  const scale = Math.max(1, w / 64);

  // Base head face (8,8,8,8)
  ctx.drawImage(source, 8 * scale, 8 * scale, 8 * scale, 8 * scale, 0, 0, 64, 64);
  // Hat overlay (40,8,8,8)
  ctx.drawImage(source, 40 * scale, 8 * scale, 8 * scale, 8 * scale, 0, 0, 64, 64);

  return c.toDataURL('image/png');
}
