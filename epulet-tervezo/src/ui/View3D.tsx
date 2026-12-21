import { useEffect, useMemo, useRef, useState } from "react";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { metszetVagasMm, szintBelmagassagMm } from "../bim/szint";
import { DEFAULT_VIEW3D_VISIBILITY, drawnView3d, type View3dVisibility } from "../bim/nezet3d";
import { anyagKepRendererhez } from "../bim/textura/anyagKep";
import { modelBounds } from "../model/geometry";
import type { BuildingModel } from "../model/types";
import type { Butor } from "./butor";
import {
  addSzintNezet,
  alkalmazMetszet,
  disposeObject,
  igazitNapArnyekot,
  NEZET3D_NAP_NEV,
  nezet3dFenyek,
  nezet3dTalaj,
  type Szint3DNezet,
} from "./buildingScene";
import {
  DEFAULT_SHELL_VISIBILITY,
  layerVisible,
  type ShellVisibility,
} from "./viewLayers";

interface View3DProps {
  model: BuildingModel;
  fitToken: number;
  selectedWallId?: string | null;
  selectedButorIds?: readonly string[];
  butorok?: readonly Butor[];
  onSelectWall?: (wallId: string) => void;
  /** Every storey, each floor on its own Y. Omit to draw `model` on Y = 0. */
  szintek?: readonly Szint3DNezet[];
  /** Slider top. 0 is the floor of the active storey. Default 2700. */
  belmagassagMm?: number;
}

type SceneVisibility = ShellVisibility & Pick<View3dVisibility, "villamos" | "gepeszet">;

const LAYERS: { id: keyof SceneVisibility; label: string }[] = [
  { id: "falak", label: "Falak" },
  { id: "teto", label: "Tető" },
  { id: "padlo", label: "Padló" },
  { id: "nyilasok", label: "Nyílások" },
  { id: "villamos", label: "Villamos" },
  { id: "gepeszet", label: "Gépészet" },
];

export function View3D({
  model,
  fitToken,
  selectedWallId = null,
  selectedButorIds = [],
  butorok = [],
  onSelectWall,
  szintek,
  belmagassagMm = 2700,
}: View3DProps) {
  const hostRef = useRef<HTMLDivElement>(null);
  const api = useRef<SceneApi | null>(null);
  const selectRef = useRef(onSelectWall);
  selectRef.current = onSelectWall;
  const butorSelection = useRef(selectedButorIds);
  butorSelection.current = selectedButorIds;
  const [visibility, setVisibility] = useState<SceneVisibility>({
    ...DEFAULT_SHELL_VISIBILITY,
    villamos: DEFAULT_VIEW3D_VISIBILITY.villamos,
    gepeszet: DEFAULT_VIEW3D_VISIBILITY.gepeszet,
  });
  const [clipOn, setClipOn] = useState(false);
  const [clipHeight, setClipHeight] = useState<number | null>(null);
  const magassag = szintBelmagassagMm({ belmagassagMm });
  const shownHeight = clipHeight === null ? magassag : metszetVagasMm(clipHeight, magassag);
  const rajzolt = useMemo(
    () => megjelenoSzintek(model, butorok, szintek, magassag),
    [model, butorok, szintek, magassag],
  );

  useEffect(() => {
    const host = hostRef.current;
    if (!host) return;

    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    anyagKepRendererhez(renderer);
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.05;
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.setSize(host.clientWidth || 1, host.clientHeight || 1, false);
    host.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    scene.background = new THREE.Color("#d9d2c5");
    const camera = new THREE.PerspectiveCamera(45, 1, 10, 1_000_000);
    camera.position.set(5000, 4500, 8000);
    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.target.set(2000, 800, 1500);

    const fenyek = nezet3dFenyek();
    scene.add(fenyek);
    const sun = fenyek.getObjectByName(NEZET3D_NAP_NEV) as THREE.DirectionalLight;
    const talaj = nezet3dTalaj();
    scene.add(talaj);
    scene.add(new THREE.GridHelper(40000, 40, 0x8d8376, 0xc9bfb2));

    const content = new THREE.Group();
    scene.add(content);

    const resize = () => {
      const width = host.clientWidth || 1;
      const height = host.clientHeight || 1;
      renderer.setSize(width, height, false);
      camera.aspect = width / height;
      camera.updateProjectionMatrix();
    };
    resize();
    const observer = new ResizeObserver(resize);
    observer.observe(host);

    let frame = 0;
    const loop = () => {
      frame = requestAnimationFrame(loop);
      controls.update();
      renderer.render(scene, camera);
    };
    loop();
    api.current = { renderer, scene, camera, controls, content, nap: sun };

    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();
    let downX = 0;
    let downY = 0;
    const onDown = (event: PointerEvent) => {
      downX = event.clientX;
      downY = event.clientY;
    };
    const onUp = (event: PointerEvent) => {
      if (event.button !== 0) return;
      if (Math.hypot(event.clientX - downX, event.clientY - downY) > 5) return;
      const rect = renderer.domElement.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return;
      pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
      pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1;
      raycaster.setFromCamera(pointer, camera);
      const hits = raycaster.intersectObjects(content.children, true);
      for (const hit of hits) {
        const wallId = hit.object.userData.wallId;
        if (typeof wallId === "string" && wallId) {
          selectRef.current?.(wallId);
          return;
        }
      }
    };
    renderer.domElement.addEventListener("pointerdown", onDown);
    renderer.domElement.addEventListener("pointerup", onUp);

    return () => {
      cancelAnimationFrame(frame);
      renderer.domElement.removeEventListener("pointerdown", onDown);
      renderer.domElement.removeEventListener("pointerup", onUp);
      observer.disconnect();
      controls.dispose();
      clearGroup(content);
      disposeObject(fenyek);
      disposeObject(talaj);
      renderer.dispose();
      renderer.domElement.remove();
      api.current = null;
    };
  }, []);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    clearGroup(current.content);
    const ids = new Set<string>();
    for (const szint of rajzolt) {
      addSzintNezet(current.content, szint);
      for (const id of drawnView3d(szint.model, visibility).ids) ids.add(id);
    }
    applyVisibility(current.content, visibility, ids);
    paintSelection(current.content, selectedWallId, butorSelection.current);
    igazitNapArnyekot(current.nap, current.content);
  }, [rajzolt, visibility]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    const vanVonal = rajzolt.some((szint) => szint.metszet != null);
    current.renderer.localClippingEnabled = clipOn || vanVonal;
    alkalmazMetszet(current.content, clipOn, shownHeight);
  }, [clipOn, shownHeight, rajzolt, visibility]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    paintSelection(current.content, selectedWallId, selectedButorIds);
  }, [selectedWallId, selectedButorIds, rajzolt]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    frameCamera(current.camera, current.controls, rajzolt);
  }, [fitToken]);

  function downloadClay() {
    const current = api.current;
    if (!current) return;
    current.controls.update();
    current.renderer.render(current.scene, current.camera);
    const link = document.createElement("a");
    link.href = current.renderer.domElement.toDataURL("image/png");
    link.download = clayPngName(model.name);
    document.body.appendChild(link);
    link.click();
    link.remove();
  }

  return (
    <>
      <div ref={hostRef} className="view3d" />
      <div className="view-tools">
        {LAYERS.map((layer) => (
          <label key={layer.id}>
            <input
              type="checkbox"
              checked={visibility[layer.id]}
              onChange={() => setVisibility((current) => ({ ...current, [layer.id]: !current[layer.id] }))}
            />
            {layer.label}
          </label>
        ))}
        <label>
          <input type="checkbox" checked={clipOn} onChange={(event) => setClipOn(event.target.checked)} />
          Metszet
        </label>
        <label>
          Magasság
          <input
            type="range"
            min={0}
            max={magassag}
            step={1}
            value={shownHeight}
            disabled={!clipOn}
            aria-label="Metszet magassága"
            onChange={(event) => setClipHeight(Number(event.target.value))}
          />
          <span>{Math.round(shownHeight)} mm</span>
        </label>
        <button type="button" onClick={downloadClay}>Agyagkép</button>
      </div>
    </>
  );
}

interface SceneApi {
  renderer: THREE.WebGLRenderer;
  scene: THREE.Scene;
  camera: THREE.PerspectiveCamera;
  controls: OrbitControls;
  content: THREE.Group;
  nap: THREE.DirectionalLight;
}

function paintSelection(group: THREE.Object3D, wallId: string | null, butorIds: readonly string[]) {
  const chosen = new Set(butorIds);
  group.traverse((node) => {
    const mesh = node as THREE.Mesh;
    const material = mesh.material;
    if (!material || Array.isArray(material) || !("emissive" in material)) return;
    const butorId = mesh.userData.butorId;
    const selected = (Boolean(wallId) && mesh.userData.wallId === wallId)
      || (typeof butorId === "string" && chosen.has(butorId));
    const standard = material as THREE.MeshStandardMaterial;
    standard.emissive.set(selected ? 0x1d4e89 : 0x000000);
    standard.emissiveIntensity = selected ? 0.55 : 0;
  });
}

function applyVisibility(group: THREE.Object3D, visibility: SceneVisibility, drawnIds: ReadonlySet<string>) {
  group.traverse((node) => {
    if (!node.name) return;
    if (node.name.startsWith("nezet3d-feny")) {
      node.visible = visibility.villamos;
      return;
    }
    const serviceId = serviceElementId(node.name);
    if (serviceId !== null) {
      node.visible = drawnIds.has(serviceId);
      return;
    }
    node.visible = layerVisible(node.name, visibility);
  });
}

function serviceElementId(name: string): string | null {
  if (name.startsWith("szerelveny-")) return name.slice("szerelveny-".length);
  if (name.startsWith("nyomvonal-")) return name.slice("nyomvonal-".length);
  if (name.startsWith("kotes-")) return name.slice("kotes-".length);
  return null;
}

function frameCamera(
  camera: THREE.PerspectiveCamera,
  controls: OrbitControls,
  szintek: readonly Szint3DNezet[],
) {
  const bounds = egyesitettHatok(szintek.map((szint) => szint.model));
  const minUp = szintek.length > 0 ? Math.min(...szintek.map((szint) => szint.padloszintMm)) : 0;
  const maxUp = szintek.length > 0
    ? Math.max(...szintek.map((szint) => szint.padloszintMm + szint.belmagassagMm))
    : 2700;
  const midY = (minUp + maxUp) / 2;
  if (!bounds) {
    camera.position.set(6000, midY + 4000, 8000);
    controls.target.set(0, midY, 0);
    controls.update();
    return;
  }
  const cx = (bounds.minX + bounds.maxX) / 2;
  const cz = (bounds.minY + bounds.maxY) / 2;
  const plan = Math.max(bounds.maxX - bounds.minX, bounds.maxY - bounds.minY, 2000);
  const span = Math.max(plan, maxUp - minUp, 2000);
  controls.target.set(cx, midY, cz);
  camera.position.set(cx - span * 0.35, midY + span * 0.55, cz - span * 1.05);
  camera.near = 10;
  camera.far = Math.max(200_000, span * 30);
  camera.updateProjectionMatrix();
  controls.update();
}

function egyesitettHatok(modellek: readonly BuildingModel[]) {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  let van = false;
  for (const model of modellek) {
    const bounds = modelBounds(model);
    if (!bounds) continue;
    van = true;
    minX = Math.min(minX, bounds.minX);
    minY = Math.min(minY, bounds.minY);
    maxX = Math.max(maxX, bounds.maxX);
    maxY = Math.max(maxY, bounds.maxY);
  }
  return van ? { minX, minY, maxX, maxY } : null;
}

function megjelenoSzintek(
  model: BuildingModel,
  butorok: readonly Butor[],
  szintek: readonly Szint3DNezet[] | undefined,
  belmagassagMm: number,
): Szint3DNezet[] {
  if (szintek && szintek.length > 0) return [...szintek];
  const lista = butorok.length > 0 ? [...butorok] : (model.butorok ?? []);
  const rajz = lista.length > 0 && model.butorok !== lista ? { ...model, butorok: lista } : model;
  return [{ id: "aktiv", padloszintMm: 0, belmagassagMm, model: rajz }];
}

function clearGroup(group: THREE.Group) {
  for (const child of [...group.children]) {
    group.remove(child);
    disposeObject(child);
  }
}

function clayPngName(name: string): string {
  const stem = name.replace(/[\\/:*?"<>|]+/g, " ").trim() || "epulet";
  return `${stem}-agyag.png`;
}
