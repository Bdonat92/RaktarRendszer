import { useEffect, useRef, useState } from "react";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { DEFAULT_VIEW3D_VISIBILITY, drawnView3d, type View3dVisibility } from "../bim/nezet3d";
import { modelBounds } from "../model/geometry";
import type { BuildingModel } from "../model/types";
import type { Butor } from "./butor";
import { addBuildingServices, addBuildingShell, addButorok, addOpenings, addSzerkezet3d, disposeObject } from "./buildingScene";
import {
  clampClipHeightMm,
  DEFAULT_SHELL_VISIBILITY,
  layerVisible,
  maxWallHeightMm,
  sectionPlane,
  type ShellVisibility,
} from "./viewLayers";

interface View3DProps {
  model: BuildingModel;
  fitToken: number;
  selectedWallId?: string | null;
  selectedButorIds?: readonly string[];
  butorok?: readonly Butor[];
  onSelectWall?: (wallId: string) => void;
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
  const wallHeight = maxWallHeightMm(model);
  const shownHeight = clipHeight === null ? wallHeight : clampClipHeightMm(clipHeight, wallHeight);

  useEffect(() => {
    const host = hostRef.current;
    if (!host) return;

    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.setSize(host.clientWidth || 1, host.clientHeight || 1, false);
    host.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    scene.background = new THREE.Color("#d9d2c5");
    const camera = new THREE.PerspectiveCamera(45, 1, 10, 1_000_000);
    camera.position.set(5000, 4500, 8000);
    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.target.set(2000, 800, 1500);

    scene.add(new THREE.AmbientLight(0xffffff, 0.72));
    const sun = new THREE.DirectionalLight(0xffffff, 0.9);
    sun.position.set(4000, 9000, 2000);
    scene.add(sun);
    scene.add(new THREE.GridHelper(40000, 40, 0x8d8376, 0xc9bfb2));

    const content = new THREE.Group();
    scene.add(content);
    const clipPlane = new THREE.Plane(new THREE.Vector3(0, -1, 0), 0);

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
    api.current = { renderer, scene, camera, controls, content, clipPlane };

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
      renderer.dispose();
      renderer.domElement.remove();
      api.current = null;
    };
  }, []);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    clearGroup(current.content);
    addBuildingShell(current.content, model);
    addOpenings(current.content, model);
    addBuildingServices(current.content, model);
    addButorok(current.content, butorok);
    addSzerkezet3d(current.content, model.lepcok, model.pillerek);
    const drawn = drawnView3d(model, visibility);
    applyVisibility(current.content, visibility, new Set(drawn.ids));
    paintSelection(current.content, selectedWallId, butorSelection.current);
  }, [model, visibility, butorok]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    paintSelection(current.content, selectedWallId, selectedButorIds);
  }, [selectedWallId, selectedButorIds, model, butorok]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    if (!clipOn) {
      current.renderer.clippingPlanes = [];
      return;
    }
    const spec = sectionPlane(shownHeight);
    current.clipPlane.normal.set(spec.nx, spec.ny, spec.nz);
    current.clipPlane.constant = spec.constant;
    if (current.renderer.clippingPlanes[0] !== current.clipPlane) {
      current.renderer.clippingPlanes = [current.clipPlane];
    }
  }, [clipOn, shownHeight]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    frameCamera(current.camera, current.controls, model);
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
            max={wallHeight > 0 ? wallHeight : 0}
            step={1}
            value={shownHeight}
            disabled={!clipOn || wallHeight <= 0}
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
  clipPlane: THREE.Plane;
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

function applyVisibility(group: THREE.Object3D, visibility: ShellVisibility, drawnIds: ReadonlySet<string>) {
  group.traverse((node) => {
    if (!node.name) return;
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
  return null;
}

function frameCamera(camera: THREE.PerspectiveCamera, controls: OrbitControls, model: BuildingModel) {
  const bounds = modelBounds(model);
  if (!bounds) {
    camera.position.set(6000, 5000, 8000);
    controls.target.set(0, 400, 0);
    controls.update();
    return;
  }
  const cx = (bounds.minX + bounds.maxX) / 2;
  const cz = (bounds.minY + bounds.maxY) / 2;
  const span = Math.max(bounds.maxX - bounds.minX, bounds.maxY - bounds.minY, 2000);
  controls.target.set(cx, 900, cz);
  camera.position.set(cx - span * 0.35, span * 0.62, cz - span * 1.05);
  camera.near = 10;
  camera.far = Math.max(200_000, span * 30);
  camera.updateProjectionMatrix();
  controls.update();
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
