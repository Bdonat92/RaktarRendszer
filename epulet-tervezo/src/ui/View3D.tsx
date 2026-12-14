import { useEffect, useRef } from "react";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { modelBounds } from "../model/geometry";
import type { BuildingModel } from "../model/types";
import { addBuildingServices, addBuildingShell, disposeObject } from "./buildingScene";

interface View3DProps {
  model: BuildingModel;
  fitToken: number;
}

export function View3D({ model, fitToken }: View3DProps) {
  const hostRef = useRef<HTMLDivElement>(null);
  const api = useRef<SceneApi | null>(null);

  useEffect(() => {
    const host = hostRef.current;
    if (!host) return;

    const renderer = new THREE.WebGLRenderer({ antialias: true });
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
    api.current = { renderer, camera, controls, content };

    return () => {
      cancelAnimationFrame(frame);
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
    addBuildingServices(current.content, model);
  }, [model]);

  useEffect(() => {
    const current = api.current;
    if (!current) return;
    frameCamera(current.camera, current.controls, model);
  }, [fitToken]);

  return <div ref={hostRef} className="view3d" />;
}

interface SceneApi {
  renderer: THREE.WebGLRenderer;
  camera: THREE.PerspectiveCamera;
  controls: OrbitControls;
  content: THREE.Group;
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
