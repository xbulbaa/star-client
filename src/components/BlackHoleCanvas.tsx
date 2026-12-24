import { useEffect, useRef } from 'react';
import * as THREE from 'three';
import type { LauncherSettings, TabId } from '../types/launcher';
import { detectSoftwareWebGL } from '../utils/skinTexture';

interface BlackHoleCanvasProps {
  activeTab: TabId;
  intensity: LauncherSettings['blackHoleIntensity'];
  isLaunching: boolean;
}

const CAMERA_TARGETS: Record<TabId, { pos: [number, number, number]; look: [number, number, number] }> = {
  play: { pos: [-1.1, 1.8, 12.2], look: [-0.55, -0.05, 0.0] },
  mods: { pos: [-2.6, 2.5, 13.6], look: [0.4, 0.0, 0.0] },
  cosmetics: { pos: [2.2, 1.2, 11.8], look: [-0.4, 0.1, 0.0] },
  logs: { pos: [3.2, -1.0, 11.4], look: [-0.2, 0.3, 0.0] },
  settings: { pos: [-0.6, 5.1, 12.9], look: [-0.4, 0.0, 0.0] },
};

const _vec3 = new THREE.Vector3();
const _dummy = new THREE.Object3D();
const _color = new THREE.Color();

const ACCRETION_VERT = /* glsl */ `
  varying vec2 vUv;
  varying vec3 vLocalPos;
  void main() {
    vUv = uv;
    vLocalPos = position;
    gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
  }
`;

const ACCRETION_FRAG = /* glsl */ `
  uniform float uTime;
  uniform float uSpeed;
  uniform float uIntensity;
  varying vec2 vUv;
  varying vec3 vLocalPos;

  float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
  }

  float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
      mix(hash(i + vec2(0.0, 0.0)), hash(i + vec2(1.0, 0.0)), u.x),
      mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
      u.y
    );
  }

  float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
      v += a * noise(p);
      p = p * 2.03 + vec2(1.7, 9.2);
      a *= 0.5;
    }
    return v;
  }

  void main() {
    float r = length(vLocalPos.xy);
    float innerR = 2.08;
    float outerR = 8.4;
    float normR = clamp((r - innerR) / (outerR - innerR), 0.0, 1.0);

    float angle = atan(vLocalPos.y, vLocalPos.x);

    // Differential Keplerian swirl (inner gas orbits faster)
    float swirl1 = angle + uTime * uSpeed * (1.9 / (0.35 + normR)) - normR * 8.2;
    float swirl2 = angle + uTime * uSpeed * (1.2 / (0.45 + normR)) - normR * 4.5;

    vec2 p1 = vec2(cos(swirl1), sin(swirl1)) * (2.6 + normR * 5.2);
    vec2 p2 = vec2(cos(swirl2), sin(swirl2)) * (5.2 + normR * 8.4);

    float n1 = fbm(p1 + vec2(normR * 2.4, uTime * 0.09));
    float n2 = fbm(p2 - vec2(uTime * 0.06, normR * 3.1));
    float rings = 0.5 + 0.5 * sin(normR * 38.0 + n1 * 4.8 - uTime * uSpeed * 1.5);

    float density = mix(n1, n2, 0.45) * (0.64 + 0.36 * rings);

    // Crisp hot inner cutoff and soft outer fade
    float innerFade = smoothstep(0.0, 0.075, normR);
    float outerFade = pow(1.0 - smoothstep(0.18, 1.0, normR), 1.4);

    // Relativistic Doppler beaming
    float doppler = 0.72 + 0.44 * cos(angle + 2.4);

    // Cold quasar astrophysical palette: glacial silver-white -> ice cyan-blue -> steel indigo -> abyssal navy
    vec3 coreWhite = vec3(0.93, 0.97, 1.0);
    vec3 iceBlue = vec3(0.38, 0.77, 0.98);
    vec3 cobalt = vec3(0.16, 0.37, 0.78);
    vec3 abyss = vec3(0.05, 0.08, 0.22);

    vec3 col = mix(coreWhite, iceBlue, smoothstep(0.0, 0.22, normR));
    col = mix(col, cobalt, smoothstep(0.18, 0.55, normR));
    col = mix(col, abyss, smoothstep(0.5, 0.98, normR));

    // Incandescent Cherenkov photon ridge close to inner ring
    float photonEdge = exp(-normR * 15.5) * 1.55;
    col = col * (0.56 + density * 1.18) * doppler + coreWhite * photonEdge;

    float alpha = (innerFade * outerFade * (0.36 + density * 0.92) + photonEdge * 0.48) * uIntensity;
    alpha = clamp(alpha, 0.0, 0.96);

    gl_FragColor = vec4(col, alpha);
  }
`;

const HALO_VERT = /* glsl */ `
  varying vec3 vLocalPos;
  varying vec2 vUv;
  void main() {
    vUv = uv;
    vLocalPos = position;
    gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
  }
`;

const HALO_FRAG = /* glsl */ `
  uniform float uTime;
  uniform float uIntensity;
  varying vec3 vLocalPos;
  varying vec2 vUv;

  float hash(vec2 p) {
    return fract(sin(dot(p, vec2(41.1, 289.7))) * 43758.5453);
  }

  float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
      mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
      mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
      u.y
    );
  }

  void main() {
    float r = length(vLocalPos.xy);
    float innerR = 1.98;
    float outerR = 3.92;
    float normR = clamp((r - innerR) / (outerR - innerR), 0.0, 1.0);

    float angle = atan(vLocalPos.y, vLocalPos.x);
    float streak = noise(vec2(angle * 3.5 + uTime * 0.35, normR * 9.0));
    float streak2 = noise(vec2(angle * 7.0 - uTime * 0.25, normR * 14.0));
    float combined = mix(streak, streak2, 0.45);

    float verticalBias = pow(abs(sin(angle)), 0.6);

    float innerFade = smoothstep(0.0, 0.14, normR);
    float outerFade = pow(1.0 - normR, 1.9);

    vec3 innerCol = vec3(0.90, 0.96, 1.0);
    vec3 midCol = vec3(0.32, 0.68, 0.96);
    vec3 outerCol = vec3(0.11, 0.22, 0.56);

    vec3 col = mix(innerCol, midCol, smoothstep(0.0, 0.42, normR));
    col = mix(col, outerCol, smoothstep(0.42, 1.0, normR));
    col *= (0.65 + combined * 0.85);

    float alpha = innerFade * outerFade * (0.28 + verticalBias * 0.68) * (0.65 + combined * 0.6) * uIntensity;
    gl_FragColor = vec4(col, clamp(alpha, 0.0, 0.86));
  }
`;

const FRESNEL_VERT = /* glsl */ `
  varying vec3 vNormal;
  varying vec3 vViewPos;
  void main() {
    vNormal = normalize(normalMatrix * normal);
    vec4 mvPos = modelViewMatrix * vec4(position, 1.0);
    vViewPos = mvPos.xyz;
    gl_Position = projectionMatrix * mvPos;
  }
`;

const FRESNEL_FRAG = /* glsl */ `
  uniform float uIntensity;
  varying vec3 vNormal;
  varying vec3 vViewPos;
  void main() {
    vec3 viewDir = normalize(-vViewPos);
    float fresnel = 1.0 - max(0.0, dot(viewDir, vNormal));
    float rim = pow(fresnel, 3.6);
    float innerRim = pow(fresnel, 8.5);
    vec3 col = mix(vec3(0.22, 0.62, 0.96), vec3(0.92, 0.97, 1.0), innerRim);
    gl_FragColor = vec4(col * (1.3 * uIntensity), clamp(rim * 0.95, 0.0, 1.0));
  }
`;

export function BlackHoleCanvas({ activeTab, intensity, isLaunching }: BlackHoleCanvasProps) {
  const mountRef = useRef<HTMLDivElement>(null);
  const tabRef = useRef<TabId>(activeTab);
  const intensityRef = useRef<LauncherSettings['blackHoleIntensity']>(intensity);
  const launchingRef = useRef<boolean>(isLaunching);

  useEffect(() => {
    tabRef.current = activeTab;
  }, [activeTab]);

  useEffect(() => {
    intensityRef.current = intensity;
  }, [intensity]);

  useEffect(() => {
    launchingRef.current = isLaunching;
  }, [isLaunching]);

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const isSoftwareGl = detectSoftwareWebGL();
    const width = container.clientWidth || window.innerWidth;
    const height = container.clientHeight || window.innerHeight;

    const scene = new THREE.Scene();
    scene.background = new THREE.Color('#03050a');
    scene.fog = new THREE.FogExp2('#03050a', 0.016);

    const camera = new THREE.PerspectiveCamera(44, width / height, 0.1, 220);
    const initTarget = CAMERA_TARGETS[tabRef.current];
    camera.position.set(...initTarget.pos);
    camera.lookAt(...initTarget.look);

    const renderer = new THREE.WebGLRenderer({
      antialias: !isSoftwareGl,
      powerPreference: 'high-performance',
      alpha: false,
    });
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.1;
    renderer.setPixelRatio(isSoftwareGl ? 1 : Math.min(window.devicePixelRatio, 2));
    renderer.setSize(width, height);
    container.appendChild(renderer.domElement);

    // Cold deep-space ambient + Cherenkov core glow light for orbiting voxel shards
    const hemiLight = new THREE.HemisphereLight('#7dd3fc', '#090e24', 0.52);
    scene.add(hemiLight);
    const coreLight = new THREE.PointLight('#60b8ff', 60, 48, 1.45);
    coreLight.position.set(0, 0, 0);
    scene.add(coreLight);
    const rimLight = new THREE.DirectionalLight('#e0f2fe', 0.65);
    rimLight.position.set(-10, 6, -8);
    scene.add(rimLight);

    // Root black hole group (opposite dramatic diagonal tilt for fresh silhouette)
    const bhGroup = new THREE.Group();
    bhGroup.rotation.z = 0.22;
    bhGroup.rotation.x = 0.09;
    scene.add(bhGroup);

    // 1. Event Horizon Pitch-Black Sphere
    const horizonGeo = new THREE.SphereGeometry(1.92, 64, 64);
    const horizonMat = new THREE.MeshBasicMaterial({ color: 0x000000 });
    const horizonMesh = new THREE.Mesh(horizonGeo, horizonMat);
    horizonMesh.renderOrder = 2;
    bhGroup.add(horizonMesh);

    // 2. Relativistic Photon Ring Fresnel Shell
    const photonGeo = new THREE.SphereGeometry(2.04, 64, 64);
    const photonMat = new THREE.ShaderMaterial({
      uniforms: {
        uIntensity: { value: 1.0 },
      },
      vertexShader: FRESNEL_VERT,
      fragmentShader: FRESNEL_FRAG,
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      side: THREE.FrontSide,
    });
    const photonMesh = new THREE.Mesh(photonGeo, photonMat);
    photonMesh.renderOrder = 3;
    bhGroup.add(photonMesh);

    // 3. Main Swirling Accretion Disk
    const diskGeo = new THREE.RingGeometry(2.05, 8.6, 160, 12);
    const diskMat = new THREE.ShaderMaterial({
      uniforms: {
        uTime: { value: 0 },
        uSpeed: { value: 0.42 },
        uIntensity: { value: 1.0 },
      },
      vertexShader: ACCRETION_VERT,
      fragmentShader: ACCRETION_FRAG,
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      side: THREE.DoubleSide,
    });
    const diskMesh = new THREE.Mesh(diskGeo, diskMat);
    diskMesh.rotation.x = Math.PI / 2 - 0.16;
    diskMesh.renderOrder = 4;
    bhGroup.add(diskMesh);

    // Secondary thin hot plasma layer for volumetric depth
    const diskInnerGeo = new THREE.RingGeometry(2.05, 5.2, 128, 6);
    const diskInnerMat = diskMat.clone();
    diskInnerMat.uniforms = {
      uTime: diskMat.uniforms.uTime,
      uSpeed: { value: 0.64 },
      uIntensity: { value: 0.55 },
    };
    const diskInner = new THREE.Mesh(diskInnerGeo, diskInnerMat);
    diskInner.rotation.x = Math.PI / 2 - 0.08;
    diskInner.rotation.z = 1.2;
    diskInner.renderOrder = 5;
    bhGroup.add(diskInner);

    // 4. Gravitational Lensing Arch (vertical halo billboard facing camera)
    const haloGeo = new THREE.RingGeometry(1.96, 3.92, 128, 6);
    const haloMat = new THREE.ShaderMaterial({
      uniforms: {
        uTime: { value: 0 },
        uIntensity: { value: 0.95 },
      },
      vertexShader: HALO_VERT,
      fragmentShader: HALO_FRAG,
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      side: THREE.DoubleSide,
    });
    const haloMesh = new THREE.Mesh(haloGeo, haloMat);
    haloMesh.renderOrder = 1;
    scene.add(haloMesh);

    // Soft cold nebula glow behind the black hole
    const glowCanvas = document.createElement('canvas');
    glowCanvas.width = 256;
    glowCanvas.height = 256;
    const gctx = glowCanvas.getContext('2d')!;
    const grad = gctx.createRadialGradient(128, 128, 12, 128, 128, 126);
    grad.addColorStop(0, 'rgba(125, 211, 252, 0.30)');
    grad.addColorStop(0.32, 'rgba(37, 99, 235, 0.16)');
    grad.addColorStop(0.66, 'rgba(15, 23, 58, 0.09)');
    grad.addColorStop(1, 'rgba(0, 0, 0, 0)');
    gctx.fillStyle = grad;
    gctx.fillRect(0, 0, 256, 256);
    const glowTex = new THREE.CanvasTexture(glowCanvas);
    glowTex.colorSpace = THREE.SRGBColorSpace;
    const glowSprite = new THREE.Sprite(
      new THREE.SpriteMaterial({
        map: glowTex,
        transparent: true,
        depthWrite: false,
        blending: THREE.AdditiveBlending,
      }),
    );
    glowSprite.scale.set(23, 17, 1);
    glowSprite.position.set(0, 0, -2.5);
    scene.add(glowSprite);

    // 5. Instanced Cosmic Starfield
    const STAR_COUNT = 1150;
    const starGeo = new THREE.OctahedronGeometry(0.06, 0);
    const starMat = new THREE.MeshBasicMaterial({ color: 0xffffff });
    const starMesh = new THREE.InstancedMesh(starGeo, starMat, STAR_COUNT);
    starMesh.frustumCulled = false;

    const palette = ['#f8fafc', '#e0f2fe', '#bae6fd', '#c7d2fe', '#93c5fd'];
    for (let i = 0; i < STAR_COUNT; i++) {
      const dist = 28 + Math.random() * 75;
      const theta = Math.random() * Math.PI * 2;
      const phi = Math.acos(2 * Math.random() - 1);
      _dummy.position.set(
        dist * Math.sin(phi) * Math.cos(theta),
        dist * Math.sin(phi) * Math.sin(theta),
        dist * Math.cos(phi),
      );
      const s = 0.35 + Math.pow(Math.random(), 2.2) * 2.1;
      _dummy.scale.set(s, s, s);
      _dummy.rotation.set(Math.random() * 3, Math.random() * 3, 0);
      _dummy.updateMatrix();
      starMesh.setMatrixAt(i, _dummy.matrix);
      _color.set(palette[i % palette.length]);
      starMesh.setColorAt(i, _color);
    }
    starMesh.instanceMatrix.needsUpdate = true;
    if (starMesh.instanceColor) starMesh.instanceColor.needsUpdate = true;
    starMesh.computeBoundingSphere();
    scene.add(starMesh);

    // 6. Instanced Orbiting Obsidian & Glacial-Silver Voxel Shards (Minecraft nod)
    const SHARD_COUNT = 96;
    const shardGeo = new THREE.BoxGeometry(0.14, 0.14, 0.14);
    const shardMat = new THREE.MeshStandardMaterial({
      color: 0xffffff,
      roughness: 0.34,
      metalness: 0.78,
    });
    const shardMesh = new THREE.InstancedMesh(shardGeo, shardMat, SHARD_COUNT);
    shardMesh.frustumCulled = false;

    const shardData = Array.from({ length: SHARD_COUNT }, (_, i) => {
      const radius = 3.6 + Math.random() * 6.8;
      const angle = Math.random() * Math.PI * 2;
      const yOffset = (Math.random() - 0.5) * 1.4;
      const speed = (0.14 + Math.random() * 0.24) * (4.8 / radius);
      const scale = 0.5 + Math.random() * 1.45;
      const rotSpeed = (Math.random() - 0.5) * 1.6;
      const isIce = i % 4 === 0;
      _color.set(isIce ? '#7dd3fc' : i % 3 === 0 ? '#475569' : '#131b2f');
      shardMesh.setColorAt(i, _color);
      return { radius, angle, yOffset, speed, scale, rotSpeed };
    });
    if (shardMesh.instanceColor) shardMesh.instanceColor.needsUpdate = true;
    bhGroup.add(shardMesh);

    // Pointer parallax tracking
    const pointer = { x: 0, y: 0, tx: 0, ty: 0 };
    const onPointerMove = (e: PointerEvent) => {
      pointer.tx = (e.clientX / window.innerWidth - 0.5) * 2;
      pointer.ty = (e.clientY / window.innerHeight - 0.5) * 2;
    };
    window.addEventListener('pointermove', onPointerMove, { passive: true });

    const onResize = () => {
      if (!container) return;
      const w = container.clientWidth || window.innerWidth;
      const h = container.clientHeight || window.innerHeight;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    };
    window.addEventListener('resize', onResize);

    // Context loss safety
    let contextLost = false;
    const onContextLost = (e: Event) => {
      e.preventDefault();
      contextLost = true;
    };
    const onContextRestored = () => {
      contextLost = false;
    };
    renderer.domElement.addEventListener('webglcontextlost', onContextLost);
    renderer.domElement.addEventListener('webglcontextrestored', onContextRestored);

    const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const currentLook = new THREE.Vector3(...initTarget.look);

    let frameId = 0;
    let disposed = false;
    let lastTime = performance.now();
    let simTime = 0;

    if (!isSoftwareGl) {
      renderer.compile(scene, camera);
    }

    function afterDraw(cb: () => void) {
      const gl = renderer.getContext() as WebGL2RenderingContext;
      const sync = gl.fenceSync?.(gl.SYNC_GPU_COMMANDS_COMPLETE, 0);
      gl.flush();
      const poll = () => {
        if (disposed) return;
        if (!sync) {
          frameId = window.setTimeout(cb, 80);
          return;
        }
        const state = gl.getSyncParameter(sync, gl.SYNC_STATUS);
        if (state === gl.UNSIGNALED) {
          frameId = window.setTimeout(poll, 5);
        } else {
          gl.deleteSync(sync);
          frameId = window.setTimeout(cb, 80);
        }
      };
      frameId = window.setTimeout(poll, 5);
    }

    function tick() {
      if (disposed || contextLost) return;

      const now = performance.now();
      const dt = Math.min((now - lastTime) / 1000, 0.08);
      lastTime = now;

      const level = intensityRef.current;
      const levelMult = level === 'ultra' ? 1.18 : level === 'low' ? 0.72 : 1.0;
      const launchBoost = launchingRef.current ? 2.15 : 1.0;
      const speedFactor = prefersReduced ? 0.25 : levelMult * launchBoost;

      simTime += dt * speedFactor;

      // Update shaders
      diskMat.uniforms.uTime.value = simTime;
      diskMat.uniforms.uIntensity.value = level === 'low' ? 0.78 : level === 'ultra' ? 1.18 : 1.0;
      diskInnerMat.uniforms.uIntensity.value = level === 'low' ? 0.35 : level === 'ultra' ? 0.7 : 0.52;
      haloMat.uniforms.uTime.value = simTime;
      haloMat.uniforms.uIntensity.value = level === 'low' ? 0.65 : level === 'ultra' ? 1.12 : 0.92;
      photonMat.uniforms.uIntensity.value = level === 'low' ? 0.8 : level === 'ultra' ? 1.25 : 1.0;

      // Smooth pointer damping
      pointer.x = THREE.MathUtils.damp(pointer.x, pointer.tx, 3.2, dt);
      pointer.y = THREE.MathUtils.damp(pointer.y, pointer.ty, 3.2, dt);

      // Camera target per active tab
      const preset = CAMERA_TARGETS[tabRef.current];
      const launchZoom = launchingRef.current ? -2.2 : 0;
      const targetX = preset.pos[0] + pointer.x * 0.95;
      const targetY = preset.pos[1] - pointer.y * 0.55;
      const targetZ = preset.pos[2] + launchZoom;

      camera.position.x = THREE.MathUtils.damp(camera.position.x, targetX, 2.8, dt);
      camera.position.y = THREE.MathUtils.damp(camera.position.y, targetY, 2.8, dt);
      camera.position.z = THREE.MathUtils.damp(camera.position.z, targetZ, 2.8, dt);

      _vec3.set(preset.look[0], preset.look[1], preset.look[2]);
      currentLook.x = THREE.MathUtils.damp(currentLook.x, _vec3.x, 3.2, dt);
      currentLook.y = THREE.MathUtils.damp(currentLook.y, _vec3.y, 3.2, dt);
      currentLook.z = THREE.MathUtils.damp(currentLook.z, _vec3.z, 3.2, dt);
      camera.lookAt(currentLook);

      // Keep gravitational lensing arch oriented toward the camera
      haloMesh.quaternion.copy(camera.quaternion);

      // Gentle starfield drift
      starMesh.rotation.y += dt * 0.008 * speedFactor;

      // Update orbiting voxel debris shards
      for (let i = 0; i < SHARD_COUNT; i++) {
        const s = shardData[i];
        const a = s.angle + simTime * s.speed;
        _dummy.position.set(
          Math.cos(a) * s.radius,
          s.yOffset * Math.cos(a * 0.5) + Math.sin(simTime * 0.6 + i) * 0.08,
          Math.sin(a) * s.radius,
        );
        _dummy.rotation.set(
          simTime * s.rotSpeed + i,
          simTime * s.rotSpeed * 0.7,
          0,
        );
        _dummy.scale.setScalar(s.scale);
        _dummy.updateMatrix();
        shardMesh.setMatrixAt(i, _dummy.matrix);
      }
      shardMesh.instanceMatrix.needsUpdate = true;

      renderer.render(scene, camera);

      if (isSoftwareGl) {
        afterDraw(tick);
      } else {
        frameId = requestAnimationFrame(tick);
      }
    }

    tick();

    return () => {
      disposed = true;
      cancelAnimationFrame(frameId);
      clearTimeout(frameId);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('resize', onResize);
      renderer.domElement.removeEventListener('webglcontextlost', onContextLost);
      renderer.domElement.removeEventListener('webglcontextrestored', onContextRestored);

      horizonGeo.dispose();
      horizonMat.dispose();
      photonGeo.dispose();
      photonMat.dispose();
      diskGeo.dispose();
      diskMat.dispose();
      diskInnerGeo.dispose();
      diskInnerMat.dispose();
      haloGeo.dispose();
      haloMat.dispose();
      glowTex.dispose();
      glowSprite.material.dispose();
      starGeo.dispose();
      starMat.dispose();
      shardGeo.dispose();
      shardMat.dispose();

      renderer.dispose();
      if (renderer.domElement.parentNode === container) {
        container.removeChild(renderer.domElement);
      }
    };
  }, []);

  return (
    <div
      ref={mountRef}
      className="fixed inset-0 z-0 w-full h-full pointer-events-none select-none"
      aria-hidden="true"
    />
  );
}
