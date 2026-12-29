import { useEffect, useRef } from 'react';
import * as THREE from 'three';
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';
import type {
  AuraId,
  CapePresetId,
  HeadAccessoryId,
  SkinPose,
  WingsId,
} from '../types/launcher';
import { createCapeCanvas } from '../utils/cosmetics';
import { getWingPreset, renderRedBullEmblemCanvas, renderWingCanvas } from '../utils/wingTextures';
import { createFallbackSkinCanvas, detectSoftwareWebGL } from '../utils/skinTexture';

interface SkinViewer3DProps {
  skinUrl: string | null;
  capeUrl?: string | null;
  capePreset?: CapePresetId;
  customCapeDataUrl?: string | null;
  headAccessory?: HeadAccessoryId;
  wings?: WingsId;
  aura?: AuraId;
  model: 'classic' | 'slim';
  pose: SkinPose;
  loggedIn: boolean;
  cameraYawPreset?: 'front' | 'back' | 'auto';
}

type FaceUVRect = [number, number, number, number];

function applyBoxUVs(
  geometry: THREE.BoxGeometry,
  rects: {
    right: FaceUVRect;
    left: FaceUVRect;
    top: FaceUVRect;
    bottom: FaceUVRect;
    front: FaceUVRect;
    back: FaceUVRect;
  },
  texW = 64,
  texH = 64,
) {
  const uv = geometry.attributes.uv as THREE.BufferAttribute;
  const faces: FaceUVRect[] = [
    rects.right,
    rects.left,
    rects.top,
    rects.bottom,
    rects.front,
    rects.back,
  ];

  for (let i = 0; i < 6; i++) {
    const [x, y, w, h] = faces[i];
    const u0 = x / texW;
    const u1 = (x + w) / texW;
    const v0 = 1 - (y + h) / texH;
    const v1 = 1 - y / texH;
    const idx = i * 4;
    uv.setXY(idx + 0, u0, v1);
    uv.setXY(idx + 1, u1, v1);
    uv.setXY(idx + 2, u0, v0);
    uv.setXY(idx + 3, u1, v0);
  }
  uv.needsUpdate = true;
}

function makeCubePart(
  size: [number, number, number],
  material: THREE.Material,
  uvs: Parameters<typeof applyBoxUVs>[1],
  texH = 64,
) {
  const geo = new THREE.BoxGeometry(size[0], size[1], size[2]);
  applyBoxUVs(geo, uvs, 64, texH);
  return new THREE.Mesh(geo, material);
}

export function SkinViewer3D({
  skinUrl,
  capeUrl = null,
  capePreset = 'official',
  customCapeDataUrl = null,
  headAccessory = 'none',
  wings = 'none',
  aura = 'ice_ring',
  model,
  pose,
  loggedIn,
  cameraYawPreset = 'auto',
}: SkinViewer3DProps) {
  const mountRef = useRef<HTMLDivElement>(null);
  const poseRef = useRef<SkinPose>(pose);
  const modelRef = useRef<'classic' | 'slim'>(model);
  const skinUrlRef = useRef<string | null>(skinUrl);
  const capeUrlRef = useRef<string | null>(capeUrl);
  const capePresetRef = useRef<CapePresetId>(capePreset);
  const customCapeRef = useRef<string | null>(customCapeDataUrl);
  const headAccRef = useRef<HeadAccessoryId>(headAccessory);
  const wingsRef = useRef<WingsId>(wings);
  const auraRef = useRef<AuraId>(aura);
  const loggedInRef = useRef<boolean>(loggedIn);
  const yawPresetRef = useRef<'front' | 'back' | 'auto'>(cameraYawPreset);
  const rebuildRef = useRef<(() => void) | null>(null);
  const setYawTargetRef = useRef<((yaw: number) => void) | null>(null);

  useEffect(() => {
    poseRef.current = pose;
  }, [pose]);

  useEffect(() => {
    yawPresetRef.current = cameraYawPreset;
    if (cameraYawPreset === 'front') setYawTargetRef.current?.(0.22);
    if (cameraYawPreset === 'back') setYawTargetRef.current?.(Math.PI - 0.25);
  }, [cameraYawPreset]);

  useEffect(() => {
    modelRef.current = model;
    skinUrlRef.current = skinUrl;
    capeUrlRef.current = capeUrl;
    capePresetRef.current = capePreset;
    customCapeRef.current = customCapeDataUrl;
    headAccRef.current = headAccessory;
    wingsRef.current = wings;
    auraRef.current = aura;
    loggedInRef.current = loggedIn;
    rebuildRef.current?.();
  }, [model, skinUrl, capeUrl, capePreset, customCapeDataUrl, headAccessory, wings, aura, loggedIn]);

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const isSoftwareGl = detectSoftwareWebGL();
    const width = container.clientWidth || 320;
    const height = container.clientHeight || 380;

    const scene = new THREE.Scene();

    const camera = new THREE.PerspectiveCamera(34, width / height, 0.1, 60);
    camera.position.set(0, 0.35, 6.25);
    camera.lookAt(0, -0.02, 0);

    const renderer = new THREE.WebGLRenderer({
      antialias: !isSoftwareGl,
      alpha: true,
      powerPreference: 'high-performance',
    });
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.12;
    renderer.setPixelRatio(isSoftwareGl ? 1 : Math.min(window.devicePixelRatio, 2));
    renderer.setSize(width, height);
    renderer.setClearColor(0x000000, 0);
    container.appendChild(renderer.domElement);

    const pmrem = new THREE.PMREMGenerator(renderer);
    scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
    pmrem.dispose();

    // 3-point cool/frost studio lighting
    const hemi = new THREE.HemisphereLight('#d8eeff', '#0b132b', 1.2);
    scene.add(hemi);
    const keyLight = new THREE.DirectionalLight('#f0f9ff', 1.95);
    keyLight.position.set(4, 6, 5);
    scene.add(keyLight);
    const rimLight = new THREE.DirectionalLight('#38bdf8', 1.5);
    rimLight.position.set(-4, 2, -4);
    scene.add(rimLight);
    const fillLight = new THREE.DirectionalLight('#93c5fd', 0.72);
    fillLight.position.set(-3, -1, 4);
    scene.add(fillLight);

    // Floating obsidian & glacial-blue gravitational pedestal
    const pedestalGroup = new THREE.Group();
    pedestalGroup.position.y = -1.52;
    scene.add(pedestalGroup);

    const baseGeo = new THREE.CylinderGeometry(1.12, 1.28, 0.14, 48);
    const baseMat = new THREE.MeshStandardMaterial({
      color: '#0c1222',
      roughness: 0.26,
      metalness: 0.88,
    });
    const baseMesh = new THREE.Mesh(baseGeo, baseMat);
    pedestalGroup.add(baseMesh);

    const ringGeo = new THREE.TorusGeometry(1.18, 0.025, 16, 64);
    const ringMat = new THREE.MeshStandardMaterial({
      color: '#7dd3fc',
      emissive: '#38bdf8',
      emissiveIntensity: 1.05,
      roughness: 0.18,
      metalness: 0.92,
    });
    const ringMesh = new THREE.Mesh(ringGeo, ringMat);
    ringMesh.rotation.x = Math.PI / 2;
    ringMesh.position.y = 0.08;
    pedestalGroup.add(ringMesh);

    const outerRingGeo = new THREE.TorusGeometry(1.48, 0.012, 12, 72);
    const outerRingMat = new THREE.MeshStandardMaterial({
      color: '#e0f2fe',
      emissive: '#0284c7',
      emissiveIntensity: 0.6,
      roughness: 0.28,
      metalness: 0.9,
      transparent: true,
      opacity: 0.65,
    });
    const outerRing = new THREE.Mesh(outerRingGeo, outerRingMat);
    outerRing.rotation.x = Math.PI / 2 - 0.18;
    outerRing.position.y = 0.2;
    pedestalGroup.add(outerRing);

    // Orbiting stardust aura voxels
    const stardustGroup = new THREE.Group();
    pedestalGroup.add(stardustGroup);
    const dustGeo = new THREE.BoxGeometry(0.08, 0.08, 0.08);
    const dustMat = new THREE.MeshStandardMaterial({
      color: '#e0f2fe',
      emissive: '#38bdf8',
      emissiveIntensity: 1.4,
      roughness: 0.2,
      metalness: 0.8,
    });
    const dustItems: Array<{ mesh: THREE.Mesh; radius: number; angle: number; speed: number; y: number }> = [];
    for (let i = 0; i < 16; i++) {
      const m = new THREE.Mesh(dustGeo, dustMat);
      const radius = 1.15 + (i % 3) * 0.24;
      const angle = (i / 16) * Math.PI * 2;
      const speed = 0.7 + (i % 4) * 0.22;
      const y = 0.25 + (i % 5) * 0.55;
      m.scale.setScalar(0.65 + (i % 3) * 0.35);
      stardustGroup.add(m);
      dustItems.push({ mesh: m, radius, angle, speed, y });
    }

    // Character root
    const charRoot = new THREE.Group();
    charRoot.position.y = -1.42;
    scene.add(charRoot);

    let headPivot: THREE.Group | null = null;
    let rightArmPivot: THREE.Group | null = null;
    let leftArmPivot: THREE.Group | null = null;
    let rightLegPivot: THREE.Group | null = null;
    let leftLegPivot: THREE.Group | null = null;
    let capePivot: THREE.Group | null = null;
    let haloMesh: THREE.Mesh | null = null;
    let leftWingPivot: THREE.Group | null = null;
    let rightWingPivot: THREE.Group | null = null;
    let leftWingOuterPivot: THREE.Group | null = null;
    let rightWingOuterPivot: THREE.Group | null = null;

    let currentTextures: THREE.Texture[] = [];
    let currentGeos: THREE.BufferGeometry[] = [];
    let currentMats: THREE.Material[] = [];

    const clearCharacter = () => {
      while (charRoot.children.length > 0) {
        charRoot.remove(charRoot.children[0]);
      }
      currentGeos.forEach((g) => g.dispose());
      currentMats.forEach((m) => m.dispose());
      currentTextures.forEach((t) => t.dispose());
      currentGeos = [];
      currentMats = [];
      currentTextures = [];
      headPivot = null;
      rightArmPivot = null;
      leftArmPivot = null;
      rightLegPivot = null;
      leftLegPivot = null;
      capePivot = null;
      haloMesh = null;
      leftWingPivot = null;
      rightWingPivot = null;
      leftWingOuterPivot = null;
      rightWingOuterPivot = null;
    };

    const addTrackedMesh = (parent: THREE.Object3D, geo: THREE.BufferGeometry, mat: THREE.Material) => {
      const m = new THREE.Mesh(geo, mat);
      currentGeos.push(geo);
      currentMats.push(mat);
      parent.add(m);
      return m;
    };

    const buildCharacter = (
      skinTex: THREE.Texture,
      isSlim: boolean,
      isLegacy64x32: boolean,
      capeTex: THREE.Texture | null,
      isLoggedIn: boolean,
    ) => {
      clearCharacter();
      skinTex.magFilter = THREE.NearestFilter;
      skinTex.minFilter = THREE.NearestFilter;
      skinTex.colorSpace = THREE.SRGBColorSpace;
      skinTex.generateMipmaps = false;
      skinTex.needsUpdate = true;
      currentTextures.push(skinTex);

      const baseMat = new THREE.MeshStandardMaterial({
        map: skinTex,
        roughness: isLoggedIn ? 0.72 : 0.42,
        metalness: isLoggedIn ? 0.05 : 0.65,
        transparent: !isLoggedIn,
        opacity: isLoggedIn ? 1.0 : 0.85,
      });
      const overlayMat = new THREE.MeshStandardMaterial({
        map: skinTex,
        roughness: isLoggedIn ? 0.72 : 0.42,
        metalness: isLoggedIn ? 0.05 : 0.65,
        transparent: true,
        alphaTest: 0.45,
        side: THREE.DoubleSide,
      });
      currentMats.push(baseMat, overlayMat);

      const scale = 0.088;
      const texH = isLegacy64x32 ? 32 : 64;
      const armW = isSlim ? 3 : 4;

      const bodyGroup = new THREE.Group();
      charRoot.add(bodyGroup);

      // Legs
      const legY = 12 * scale;
      rightLegPivot = new THREE.Group();
      rightLegPivot.position.set(-2 * scale, legY, 0);
      const rLeg = makeCubePart(
        [4 * scale, 12 * scale, 4 * scale],
        baseMat,
        { right: [0, 20, 4, 12], left: [8, 20, 4, 12], top: [4, 16, 4, 4], bottom: [8, 16, 4, 4], front: [4, 20, 4, 12], back: [12, 20, 4, 12] },
        texH,
      );
      rLeg.position.y = -6 * scale;
      rightLegPivot.add(rLeg);
      currentGeos.push(rLeg.geometry);
      if (!isLegacy64x32) {
        const rPant = makeCubePart(
          [4.5 * scale, 12.5 * scale, 4.5 * scale],
          overlayMat,
          { right: [0, 36, 4, 12], left: [8, 36, 4, 12], top: [4, 32, 4, 4], bottom: [8, 32, 4, 4], front: [4, 36, 4, 12], back: [12, 36, 4, 12] },
          64,
        );
        rPant.position.y = -6 * scale;
        rightLegPivot.add(rPant);
        currentGeos.push(rPant.geometry);
      }
      bodyGroup.add(rightLegPivot);

      leftLegPivot = new THREE.Group();
      leftLegPivot.position.set(2 * scale, legY, 0);
      const lLeg = makeCubePart(
        [4 * scale, 12 * scale, 4 * scale],
        baseMat,
        isLegacy64x32
          ? { right: [0, 20, 4, 12], left: [8, 20, 4, 12], top: [4, 16, 4, 4], bottom: [8, 16, 4, 4], front: [4, 20, 4, 12], back: [12, 20, 4, 12] }
          : { right: [16, 52, 4, 12], left: [24, 52, 4, 12], top: [20, 48, 4, 4], bottom: [24, 48, 4, 4], front: [20, 52, 4, 12], back: [28, 52, 4, 12] },
        texH,
      );
      lLeg.position.y = -6 * scale;
      leftLegPivot.add(lLeg);
      currentGeos.push(lLeg.geometry);
      if (!isLegacy64x32) {
        const lPant = makeCubePart(
          [4.5 * scale, 12.5 * scale, 4.5 * scale],
          overlayMat,
          { right: [0, 52, 4, 12], left: [8, 52, 4, 12], top: [4, 48, 4, 4], bottom: [8, 48, 4, 4], front: [4, 52, 4, 12], back: [12, 52, 4, 12] },
          64,
        );
        lPant.position.y = -6 * scale;
        leftLegPivot.add(lPant);
        currentGeos.push(lPant.geometry);
      }
      bodyGroup.add(leftLegPivot);

      // Torso
      const torsoCenterY = 18 * scale;
      const torso = makeCubePart(
        [8 * scale, 12 * scale, 4 * scale],
        baseMat,
        { right: [16, 20, 4, 12], left: [28, 20, 4, 12], top: [20, 16, 8, 4], bottom: [28, 16, 8, 4], front: [20, 20, 8, 12], back: [32, 20, 8, 12] },
        texH,
      );
      torso.position.y = torsoCenterY;
      bodyGroup.add(torso);
      currentGeos.push(torso.geometry);
      if (!isLegacy64x32) {
        const jacket = makeCubePart(
          [8.5 * scale, 12.5 * scale, 4.5 * scale],
          overlayMat,
          { right: [16, 36, 4, 12], left: [28, 36, 4, 12], top: [20, 32, 8, 4], bottom: [28, 32, 8, 4], front: [20, 36, 8, 12], back: [32, 36, 8, 12] },
          64,
        );
        jacket.position.y = torsoCenterY;
        bodyGroup.add(jacket);
        currentGeos.push(jacket.geometry);
      }

      // Arms
      const armOffsetX = (4 + armW / 2) * scale;
      const shoulderY = 23 * scale;

      rightArmPivot = new THREE.Group();
      rightArmPivot.position.set(-armOffsetX, shoulderY, 0);
      const rArm = makeCubePart(
        [armW * scale, 12 * scale, 4 * scale],
        baseMat,
        { right: [40, 20, 4, 12], left: [44 + armW, 20, 4, 12], top: [44, 16, armW, 4], bottom: [44 + armW, 16, armW, 4], front: [44, 20, armW, 12], back: [48 + armW, 20, armW, 12] },
        texH,
      );
      rArm.position.y = -5 * scale;
      rightArmPivot.add(rArm);
      currentGeos.push(rArm.geometry);
      if (!isLegacy64x32) {
        const rSleeve = makeCubePart(
          [(armW + 0.5) * scale, 12.5 * scale, 4.5 * scale],
          overlayMat,
          { right: [40, 36, 4, 12], left: [44 + armW, 36, 4, 12], top: [44, 32, armW, 4], bottom: [44 + armW, 32, armW, 4], front: [44, 36, armW, 12], back: [48 + armW, 36, armW, 12] },
          64,
        );
        rSleeve.position.y = -5 * scale;
        rightArmPivot.add(rSleeve);
        currentGeos.push(rSleeve.geometry);
      }
      bodyGroup.add(rightArmPivot);

      leftArmPivot = new THREE.Group();
      leftArmPivot.position.set(armOffsetX, shoulderY, 0);
      const lArm = makeCubePart(
        [armW * scale, 12 * scale, 4 * scale],
        baseMat,
        isLegacy64x32
          ? { right: [40, 20, 4, 12], left: [44 + armW, 20, 4, 12], top: [44, 16, armW, 4], bottom: [44 + armW, 16, armW, 4], front: [44, 20, armW, 12], back: [48 + armW, 20, armW, 12] }
          : { right: [32, 52, 4, 12], left: [36 + armW, 52, 4, 12], top: [36, 48, armW, 4], bottom: [36 + armW, 48, armW, 4], front: [36, 52, armW, 12], back: [40 + armW, 52, armW, 12] },
        texH,
      );
      lArm.position.y = -5 * scale;
      leftArmPivot.add(lArm);
      currentGeos.push(lArm.geometry);
      if (!isLegacy64x32) {
        const lSleeve = makeCubePart(
          [(armW + 0.5) * scale, 12.5 * scale, 4.5 * scale],
          overlayMat,
          { right: [48, 52, 4, 12], left: [52 + armW, 52, 4, 12], top: [52, 48, armW, 4], bottom: [52 + armW, 48, armW, 4], front: [52, 52, armW, 12], back: [56 + armW, 52, armW, 12] },
          64,
        );
        lSleeve.position.y = -5 * scale;
        leftArmPivot.add(lSleeve);
        currentGeos.push(lSleeve.geometry);
      }
      bodyGroup.add(leftArmPivot);

      // Head + Hat
      headPivot = new THREE.Group();
      headPivot.position.set(0, 24 * scale, 0);
      const head = makeCubePart(
        [8 * scale, 8 * scale, 8 * scale],
        baseMat,
        { right: [0, 8, 8, 8], left: [16, 8, 8, 8], top: [8, 0, 8, 8], bottom: [16, 0, 8, 8], front: [8, 8, 8, 8], back: [24, 8, 8, 8] },
        texH,
      );
      head.position.y = 4 * scale;
      headPivot.add(head);
      currentGeos.push(head.geometry);

      const hat = makeCubePart(
        [8.9 * scale, 8.9 * scale, 8.9 * scale],
        overlayMat,
        { right: [32, 8, 8, 8], left: [48, 8, 8, 8], top: [40, 0, 8, 8], bottom: [48, 0, 8, 8], front: [40, 8, 8, 8], back: [56, 8, 8, 8] },
        texH,
      );
      hat.position.y = 4 * scale;
      headPivot.add(hat);
      currentGeos.push(hat.geometry);

      // 3D Head Cosmetics
      const acc = headAccRef.current;
      if (acc === 'halo') {
        haloMesh = addTrackedMesh(
          headPivot,
          new THREE.TorusGeometry(0.42, 0.032, 12, 48),
          new THREE.MeshStandardMaterial({
            color: '#e0f2fe',
            emissive: '#38bdf8',
            emissiveIntensity: 1.6,
            roughness: 0.15,
            metalness: 0.9,
          }),
        );
        haloMesh.rotation.x = Math.PI / 2;
        haloMesh.position.y = 10.6 * scale;
      } else if (acc === 'crown') {
        const crownGroup = new THREE.Group();
        crownGroup.position.y = 8.45 * scale;
        const goldMat = new THREE.MeshStandardMaterial({
          color: '#fbbf24',
          emissive: '#92400e',
          emissiveIntensity: 0.25,
          roughness: 0.22,
          metalness: 0.92,
        });
        const gemMat = new THREE.MeshStandardMaterial({
          color: '#7dd3fc',
          emissive: '#38bdf8',
          emissiveIntensity: 1.1,
          roughness: 0.12,
          metalness: 0.8,
        });
        currentMats.push(goldMat, gemMat);
        // 4 band sides
        const bandW = 9.0 * scale;
        const bandH = 1.4 * scale;
        const bandT = 0.7 * scale;
        const bFront = new THREE.Mesh(new THREE.BoxGeometry(bandW, bandH, bandT), goldMat);
        bFront.position.set(0, bandH / 2, bandW / 2 - bandT / 2);
        const bBack = bFront.clone();
        bBack.position.z = -(bandW / 2 - bandT / 2);
        const bLeft = new THREE.Mesh(new THREE.BoxGeometry(bandT, bandH, bandW), goldMat);
        bLeft.position.set(bandW / 2 - bandT / 2, bandH / 2, 0);
        const bRight = bLeft.clone();
        bRight.position.x = -(bandW / 2 - bandT / 2);
        crownGroup.add(bFront, bBack, bLeft, bRight);
        currentGeos.push(bFront.geometry, bLeft.geometry);
        // Peaks
        const spikeGeo = new THREE.BoxGeometry(1.4 * scale, 1.5 * scale, bandT);
        currentGeos.push(spikeGeo);
        [-2.8, 0, 2.8].forEach((ox) => {
          const sf = new THREE.Mesh(spikeGeo, goldMat);
          sf.position.set(ox * scale, bandH + 0.7 * scale, bandW / 2 - bandT / 2);
          const sb = sf.clone();
          sb.position.z = -(bandW / 2 - bandT / 2);
          crownGroup.add(sf, sb);
        });
        const gem = new THREE.Mesh(new THREE.BoxGeometry(1.2 * scale, 1.0 * scale, 0.35 * scale), gemMat);
        gem.position.set(0, bandH * 0.65, bandW / 2 + 0.05 * scale);
        currentGeos.push(gem.geometry);
        crownGroup.add(gem);
        headPivot.add(crownGroup);
      } else if (acc === 'visor') {
        const visorFrame = addTrackedMesh(
          headPivot,
          new THREE.BoxGeometry(9.2 * scale, 2.1 * scale, 0.9 * scale),
          new THREE.MeshStandardMaterial({
            color: '#0b1224',
            emissive: '#38bdf8',
            emissiveIntensity: 0.45,
            roughness: 0.12,
            metalness: 0.95,
          }),
        );
        visorFrame.position.set(0, 4.3 * scale, 4.45 * scale);
      }

      bodyGroup.add(headPivot);

      // Cape
      if (capeTex) {
        const imgW = (capeTex.image as { width?: number; naturalWidth?: number } | undefined)?.naturalWidth
          ?? (capeTex.image as { width?: number } | undefined)?.width
          ?? 64;
        const isHighRes = imgW >= 128;
        capeTex.magFilter = isHighRes ? THREE.LinearFilter : THREE.NearestFilter;
        capeTex.minFilter = isHighRes ? THREE.LinearMipmapLinearFilter : THREE.NearestFilter;
        capeTex.generateMipmaps = isHighRes;
        capeTex.anisotropy = isHighRes ? Math.min(8, renderer.capabilities.getMaxAnisotropy()) : 1;
        capeTex.colorSpace = THREE.SRGBColorSpace;
        capeTex.needsUpdate = true;
        currentTextures.push(capeTex);

        const capeMat = new THREE.MeshStandardMaterial({
          map: capeTex,
          roughness: 0.62,
          metalness: 0.14,
        });
        currentMats.push(capeMat);

        capePivot = new THREE.Group();
        capePivot.position.set(0, 23.6 * scale, -2.3 * scale);
        const capeMesh = makeCubePart(
          [10 * scale, 16 * scale, 1 * scale],
          capeMat,
          { right: [0, 1, 1, 16], left: [11, 1, 1, 16], top: [1, 0, 10, 1], bottom: [11, 0, 10, 1], front: [12, 1, 10, 16], back: [1, 1, 10, 16] },
          32,
        );
        capeMesh.position.y = -8 * scale;
        capeMesh.position.z = -0.5 * scale;
        capePivot.add(capeMesh);
        currentGeos.push(capeMesh.geometry);
        bodyGroup.add(capePivot);
      }

      // 3D Articulated Wings (1:1 textured BlazingPack 2-segment feathered/dragon wings!)
      const wType = wingsRef.current;
      if (wType !== 'none') {
        const wPreset = getWingPreset(wType);
        if (wPreset.isBlazing) {
          const wingCanvas = renderWingCanvas(wType, false);
          const wingTex = new THREE.CanvasTexture(wingCanvas);
          wingTex.magFilter = THREE.NearestFilter;
          wingTex.minFilter = THREE.NearestFilter;
          wingTex.colorSpace = THREE.SRGBColorSpace;
          wingTex.generateMipmaps = false;
          currentTextures.push(wingTex);

          // Separate forward-readable texture for the opposite mirrored wing on bp_energy
          let wingTexFlipped: THREE.CanvasTexture | null = null;
          if (wType === 'bp_energy') {
            wingTexFlipped = new THREE.CanvasTexture(renderWingCanvas(wType, true));
            wingTexFlipped.magFilter = THREE.NearestFilter;
            wingTexFlipped.minFilter = THREE.NearestFilter;
            wingTexFlipped.colorSpace = THREE.SRGBColorSpace;
            wingTexFlipped.generateMipmaps = false;
            currentTextures.push(wingTexFlipped);
          }

          // Split UV at elbow (x = 28 / 64 = 0.4375) for true BlazingPack 2-joint wing animation!
          const isArch = wPreset.style === 'arch';
          const isEnergy = wPreset.style === 'energy';
          const elbowU = isArch ? 0.375 : 0.4375;
          const totalW = (isArch ? 28.0 : isEnergy ? 25.5 : 24.5) * scale;
          const totalH = (isArch ? 28.0 : isEnergy ? 25.5 : 24.5) * scale;
          const innerW = totalW * elbowU;
          const outerW = totalW * (1 - elbowU);
          const yOffset = isArch ? 0.09 * totalH : -0.12 * totalH;

          const makeWingMat = (tex: THREE.CanvasTexture) => {
            const mat = new THREE.MeshStandardMaterial({
              map: tex,
              emissive: new THREE.Color(wPreset.glow),
              emissiveMap: tex,
              emissiveIntensity:
                wType === 'blazing_angel'
                  ? 0.25
                  : isEnergy
                    ? 0.16
                    : isArch
                      ? 0.36
                      : 0.42,
              transparent: true,
              alphaTest: 0.12,
              roughness: wPreset.style === 'dragon' ? 0.35 : 0.44,
              metalness: wType === 'bp_gold' ? 0.65 : isEnergy ? 0.08 : 0.12,
              side: THREE.DoubleSide,
            });
            currentMats.push(mat);
            return mat;
          };

          const wingMatRight = makeWingMat(wingTex);
          const wingMatLeft = wingTexFlipped ? makeWingMat(wingTexFlipped) : wingMatRight;

          const buildTexturedSegment = (
            segW: number,
            u0: number,
            u1: number,
            dir: 1 | -1,
            mat: THREE.MeshStandardMaterial,
          ) => {
            const g = new THREE.PlaneGeometry(segW, totalH);
            const uv = g.attributes.uv;
            // PlaneGeometry UV order: (0,1), (1,1), (0,0), (1,0)
            uv.setXY(0, dir > 0 ? u0 : u1, 1);
            uv.setXY(1, dir > 0 ? u1 : u0, 1);
            uv.setXY(2, dir > 0 ? u0 : u1, 0);
            uv.setXY(3, dir > 0 ? u1 : u0, 0);
            uv.needsUpdate = true;
            currentGeos.push(g);

            // Slight dual-layer offset gives authentic crisp 3D thickness from side angles
            const holder = new THREE.Group();
            const mFront = new THREE.Mesh(g, mat);
            mFront.position.set(dir * segW * 0.5, yOffset, -0.14 * scale);
            const mBack = new THREE.Mesh(g, mat);
            mBack.position.set(dir * segW * 0.5, yOffset, 0.14 * scale);
            holder.add(mFront, mBack);
            return holder;
          };

          const buildBlazingPairSide = (dir: 1 | -1) => {
            const mat = dir > 0 ? wingMatLeft : wingMatRight;
            const shoulder = new THREE.Group();
            shoulder.position.set(
              dir * (isArch ? 0.95 : 1.15) * scale,
              (isArch ? 21.8 : 20.6) * scale,
              -2.55 * scale,
            );
            const innerSeg = buildTexturedSegment(innerW, 0, elbowU, dir, mat);
            shoulder.add(innerSeg);

            const elbow = new THREE.Group();
            elbow.position.set(dir * innerW, 0, 0);
            const outerSeg = buildTexturedSegment(outerW, elbowU, 1, dir, mat);
            elbow.add(outerSeg);
            shoulder.add(elbow);

            return { shoulder, elbow };
          };

          const left = buildBlazingPairSide(1);
          const right = buildBlazingPairSide(-1);
          leftWingPivot = left.shoulder;
          rightWingPivot = right.shoulder;
          leftWingOuterPivot = left.elbow;
          rightWingOuterPivot = right.elbow;
          bodyGroup.add(leftWingPivot, rightWingPivot);

          // Spanning twin-bull + golden-sun Red Bull back emblem bridging both wing shoulders!
          if (wType === 'bp_energy') {
            const embTex = new THREE.CanvasTexture(renderRedBullEmblemCanvas());
            embTex.magFilter = THREE.NearestFilter;
            embTex.minFilter = THREE.NearestFilter;
            embTex.colorSpace = THREE.SRGBColorSpace;
            embTex.generateMipmaps = false;
            currentTextures.push(embTex);

            const embMat = new THREE.MeshStandardMaterial({
              map: embTex,
              emissive: new THREE.Color('#facc15'),
              emissiveMap: embTex,
              emissiveIntensity: 0.14,
              transparent: true,
              alphaTest: 0.25,
              roughness: 0.42,
              metalness: 0.08,
              side: THREE.DoubleSide,
            });
            const embW = 14.4 * scale;
            const embH = 6.0 * scale;
            const embGeo = new THREE.PlaneGeometry(embW, embH);
            const embZ = capeTex ? -3.45 * scale : -2.62 * scale;
            currentMats.push(embMat);
            currentGeos.push(embGeo);

            const embBack = new THREE.Mesh(embGeo, embMat);
            embBack.position.set(0, 16.0 * scale, embZ - 0.10 * scale);
            embBack.rotation.y = Math.PI;
            const embFront = new THREE.Mesh(embGeo, embMat);
            embFront.position.set(0, 16.0 * scale, embZ + 0.10 * scale);
            embFront.rotation.y = Math.PI;
            bodyGroup.add(embBack, embFront);
          }
        } else {
          const isIce = wType === 'ice_wings';
          const wingMat = new THREE.MeshStandardMaterial({
            color: isIce ? '#bae6fd' : '#111827',
            emissive: isIce ? '#38bdf8' : '#312e81',
            emissiveIntensity: isIce ? 0.65 : 0.45,
            roughness: isIce ? 0.18 : 0.42,
            metalness: 0.82,
            transparent: true,
            opacity: isIce ? 0.85 : 0.94,
          });
          const wingTrimMat = new THREE.MeshStandardMaterial({
            color: isIce ? '#f0f9ff' : '#7dd3fc',
            emissive: isIce ? '#7dd3fc' : '#6366f1',
            emissiveIntensity: 1.0,
            roughness: 0.2,
            metalness: 0.9,
          });
          currentMats.push(wingMat, wingTrimMat);

          const buildWingSide = (dir: 1 | -1) => {
            const pivot = new THREE.Group();
            pivot.position.set(dir * 2.2 * scale, 21.5 * scale, -2.5 * scale);
            const featherSpecs = [
              { x: 4.5, y: 1.8, w: 9, h: 2.2, zRot: dir * 0.28 },
              { x: 5.5, y: -0.6, w: 11, h: 2.0, zRot: dir * 0.12 },
              { x: 4.6, y: -3.0, w: 9, h: 1.9, zRot: dir * -0.06 },
              { x: 3.4, y: -5.2, w: 6.5, h: 1.7, zRot: dir * -0.22 },
            ];
            featherSpecs.forEach((f, idx) => {
              const g = new THREE.BoxGeometry(f.w * scale, f.h * scale, 0.55 * scale);
              currentGeos.push(g);
              const m = new THREE.Mesh(g, idx === 0 ? wingTrimMat : wingMat);
              m.position.set(dir * f.x * scale, f.y * scale, -0.4 * scale);
              m.rotation.z = f.zRot;
              pivot.add(m);
            });
            return pivot;
          };

          leftWingPivot = buildWingSide(1);
          rightWingPivot = buildWingSide(-1);
          bodyGroup.add(leftWingPivot, rightWingPivot);
        }
      }
    };

    const resolveCapeAndBuild = (
      skinTex: THREE.Texture,
      isSlim: boolean,
      isLegacy: boolean,
      isLogged: boolean,
      token: number,
    ) => {
      const preset = capePresetRef.current;
      const officialUrl = capeUrlRef.current;
      const customData = customCapeRef.current;

      if (preset === 'none') {
        buildCharacter(skinTex, isSlim, isLegacy, null, isLogged);
        return;
      }

      if (preset === 'official') {
        if (!officialUrl) {
          buildCharacter(skinTex, isSlim, isLegacy, null, isLogged);
          return;
        }
        const img = new Image();
        img.crossOrigin = 'anonymous';
        img.onload = () => {
          if (token !== loadToken) return;
          buildCharacter(skinTex, isSlim, isLegacy, new THREE.Texture(img), isLogged);
        };
        img.onerror = () => {
          if (token !== loadToken) return;
          buildCharacter(skinTex, isSlim, isLegacy, null, isLogged);
        };
        img.src = officialUrl;
        return;
      }

      if (preset === 'custom' && customData) {
        const img = new Image();
        img.onload = () => {
          if (token !== loadToken) return;
          buildCharacter(skinTex, isSlim, isLegacy, new THREE.Texture(img), isLogged);
        };
        img.onerror = () => {
          if (token !== loadToken) return;
          buildCharacter(skinTex, isSlim, isLegacy, null, isLogged);
        };
        img.src = customData;
        return;
      }

      const proceduralCape = createCapeCanvas(preset);
      const capeTex = proceduralCape ? new THREE.CanvasTexture(proceduralCape) : null;
      buildCharacter(skinTex, isSlim, isLegacy, capeTex, isLogged);
    };

    let loadToken = 0;
    const loadAndBuild = () => {
      const token = ++loadToken;
      const url = skinUrlRef.current;
      const isSlim = modelRef.current === 'slim';
      const isLogged = loggedInRef.current;

      if (!isLogged || !url) {
        const fallbackCanvas = createFallbackSkinCanvas(isLogged ? 'classic' : 'cosmic');
        resolveCapeAndBuild(new THREE.CanvasTexture(fallbackCanvas), isSlim, false, isLogged, token);
        return;
      }

      const img = new Image();
      img.crossOrigin = 'anonymous';
      img.onload = () => {
        if (token !== loadToken) return;
        const isLegacy = img.naturalHeight <= img.naturalWidth / 2;
        resolveCapeAndBuild(new THREE.Texture(img), isSlim, isLegacy, true, token);
      };
      img.onerror = () => {
        if (token !== loadToken) return;
        const fallbackCanvas = createFallbackSkinCanvas('classic');
        resolveCapeAndBuild(new THREE.CanvasTexture(fallbackCanvas), isSlim, false, true, token);
      };
      img.src = url;
    };

    rebuildRef.current = loadAndBuild;
    loadAndBuild();

    // Drag to orbit
    let isDragging = false;
    let lastX = 0;
    let lastY = 0;
    let targetYaw = yawPresetRef.current === 'back' ? Math.PI - 0.25 : 0.25;
    let currentYaw = targetYaw;
    let targetPitch = 0.0;
    let currentPitch = 0.0;
    let headMouseX = 0;
    let headMouseY = 0;

    setYawTargetRef.current = (y: number) => {
      targetYaw = y;
    };

    const dom = renderer.domElement;
    dom.style.cursor = 'grab';
    dom.style.touchAction = 'none';

    const onPointerDown = (e: PointerEvent) => {
      isDragging = true;
      lastX = e.clientX;
      lastY = e.clientY;
      dom.style.cursor = 'grabbing';
      dom.setPointerCapture(e.pointerId);
    };

    const onPointerMove = (e: PointerEvent) => {
      const rect = dom.getBoundingClientRect();
      headMouseX = ((e.clientX - rect.left) / Math.max(rect.width, 1) - 0.5) * 2;
      headMouseY = ((e.clientY - rect.top) / Math.max(rect.height, 1) - 0.5) * 2;

      if (!isDragging) return;
      const dx = e.clientX - lastX;
      const dy = e.clientY - lastY;
      lastX = e.clientX;
      lastY = e.clientY;
      targetYaw += dx * 0.012;
      targetPitch = THREE.MathUtils.clamp(targetPitch + dy * 0.006, -0.35, 0.35);
    };

    const onPointerUp = (e: PointerEvent) => {
      isDragging = false;
      dom.style.cursor = 'grab';
      try {
        dom.releasePointerCapture(e.pointerId);
      } catch {
        // ignore
      }
    };

    dom.addEventListener('pointerdown', onPointerDown);
    dom.addEventListener('pointermove', onPointerMove);
    dom.addEventListener('pointerup', onPointerUp);
    dom.addEventListener('pointercancel', onPointerUp);

    const resizeObserver = new ResizeObserver(() => {
      if (!container) return;
      const w = container.clientWidth || 320;
      const h = container.clientHeight || 380;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    });
    resizeObserver.observe(container);

    let disposed = false;
    let frameId = 0;
    let lastTime = performance.now();
    let t = 0;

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
      if (disposed) return;
      const now = performance.now();
      const dt = Math.min((now - lastTime) / 1000, 0.08);
      lastTime = now;
      t += dt;

      if (!isDragging && yawPresetRef.current === 'auto') {
        targetYaw += dt * (loggedInRef.current ? 0.24 : 0.42);
      }

      currentYaw = THREE.MathUtils.damp(currentYaw, targetYaw, 6.5, dt);
      currentPitch = THREE.MathUtils.damp(currentPitch, targetPitch, 6.5, dt);
      charRoot.rotation.y = currentYaw;
      charRoot.rotation.x = currentPitch;

      charRoot.position.y = -1.36 + (poseRef.current === 'walk' ? Math.abs(Math.sin(t * 5.6)) * 0.085 : Math.sin(t * 2.1) * 0.045);

      // Aura visibility
      const currentAura = auraRef.current;
      outerRing.visible = currentAura === 'ice_ring';
      stardustGroup.visible = currentAura === 'stardust';
      outerRing.rotation.z = t * 0.55;

      if (currentAura === 'stardust') {
        for (const item of dustItems) {
          const a = item.angle + t * item.speed;
          item.mesh.position.set(
            Math.cos(a) * item.radius,
            item.y + Math.sin(t * 2 + item.angle) * 0.14,
            Math.sin(a) * item.radius,
          );
          item.mesh.rotation.set(t * 1.2, t * 0.9, 0);
        }
      }

      if (haloMesh) {
        haloMesh.rotation.z = t * 0.9;
        haloMesh.position.y = 0.94 + Math.sin(t * 3.0) * 0.035;
      }

      if (leftWingPivot && rightWingPivot) {
        const wingSpeed = poseRef.current === 'walk' ? 5.2 : 2.3;
        const innerFlap = 0.42 + Math.sin(t * wingSpeed) * 0.24;
        leftWingPivot.rotation.y = innerFlap;
        rightWingPivot.rotation.y = -innerFlap;
        if (leftWingOuterPivot && rightWingOuterPivot) {
          // Authentic BlazingPack secondary elbow joint bend (phase lag!)
          const elbowBend = 0.18 + Math.sin(t * wingSpeed - 0.65) * 0.28;
          leftWingOuterPivot.rotation.y = elbowBend;
          rightWingOuterPivot.rotation.y = -elbowBend;
        }
      }

      const currentPose = poseRef.current;
      if (headPivot && rightArmPivot && leftArmPivot && rightLegPivot && leftLegPivot) {
        if (currentPose === 'walk') {
          const swing = Math.sin(t * 5.6) * 0.78;
          rightLegPivot.rotation.x = swing;
          leftLegPivot.rotation.x = -swing;
          rightArmPivot.rotation.x = -swing * 0.95;
          leftArmPivot.rotation.x = swing * 0.95;
          rightArmPivot.rotation.z = THREE.MathUtils.damp(rightArmPivot.rotation.z, -0.06, 8, dt);
          leftArmPivot.rotation.z = THREE.MathUtils.damp(leftArmPivot.rotation.z, 0.06, 8, dt);
          headPivot.rotation.y = THREE.MathUtils.damp(headPivot.rotation.y, Math.sin(t * 2.8) * 0.16, 6, dt);
          headPivot.rotation.x = THREE.MathUtils.damp(headPivot.rotation.x, 0.04, 6, dt);
        } else if (currentPose === 'wave') {
          rightLegPivot.rotation.x = THREE.MathUtils.damp(rightLegPivot.rotation.x, 0, 8, dt);
          leftLegPivot.rotation.x = THREE.MathUtils.damp(leftLegPivot.rotation.x, 0, 8, dt);
          rightArmPivot.rotation.x = THREE.MathUtils.damp(rightArmPivot.rotation.x, -0.05, 8, dt);
          rightArmPivot.rotation.z = THREE.MathUtils.damp(rightArmPivot.rotation.z, -0.1 + Math.sin(t * 2.2) * 0.03, 8, dt);
          // Positive Z rotates +X (left) arm outward and upward cleanly above shoulder
          leftArmPivot.rotation.x = THREE.MathUtils.damp(leftArmPivot.rotation.x, -0.12, 8, dt);
          leftArmPivot.rotation.z = THREE.MathUtils.damp(leftArmPivot.rotation.z, 2.38 + Math.sin(t * 9.0) * 0.32, 12, dt);
          headPivot.rotation.y = THREE.MathUtils.damp(headPivot.rotation.y, headMouseX * 0.3 + 0.12, 6, dt);
          headPivot.rotation.x = THREE.MathUtils.damp(headPivot.rotation.x, headMouseY * 0.14 - 0.05, 6, dt);
        } else {
          rightLegPivot.rotation.x = THREE.MathUtils.damp(rightLegPivot.rotation.x, 0, 7, dt);
          leftLegPivot.rotation.x = THREE.MathUtils.damp(leftLegPivot.rotation.x, 0, 7, dt);
          rightArmPivot.rotation.x = THREE.MathUtils.damp(rightArmPivot.rotation.x, Math.sin(t * 1.6) * 0.06, 7, dt);
          leftArmPivot.rotation.x = THREE.MathUtils.damp(leftArmPivot.rotation.x, -Math.sin(t * 1.6) * 0.06, 7, dt);
          rightArmPivot.rotation.z = THREE.MathUtils.damp(rightArmPivot.rotation.z, -0.05 - Math.sin(t * 2.1) * 0.03, 7, dt);
          leftArmPivot.rotation.z = THREE.MathUtils.damp(leftArmPivot.rotation.z, 0.05 + Math.sin(t * 2.1) * 0.03, 7, dt);
          headPivot.rotation.y = THREE.MathUtils.damp(headPivot.rotation.y, headMouseX * 0.32, 4, dt);
          headPivot.rotation.x = THREE.MathUtils.damp(headPivot.rotation.x, headMouseY * 0.18, 4, dt);
        }

        if (capePivot) {
          capePivot.rotation.x =
            0.18 +
            (currentPose === 'walk' ? 0.44 + Math.abs(Math.sin(t * 5.6)) * 0.14 : 0.07) +
            Math.sin(t * 2.4) * 0.06;
        }
      }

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
      resizeObserver.disconnect();
      dom.removeEventListener('pointerdown', onPointerDown);
      dom.removeEventListener('pointermove', onPointerMove);
      dom.removeEventListener('pointerup', onPointerUp);
      dom.removeEventListener('pointercancel', onPointerUp);
      clearCharacter();
      baseGeo.dispose();
      baseMat.dispose();
      ringGeo.dispose();
      ringMat.dispose();
      outerRingGeo.dispose();
      outerRingMat.dispose();
      dustGeo.dispose();
      dustMat.dispose();
      renderer.dispose();
      if (dom.parentNode === container) {
        container.removeChild(dom);
      }
    };
  }, []);

  return <div ref={mountRef} className="w-full h-full relative select-none" />;
}
