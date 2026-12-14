import { useEffect, useRef } from "react";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { modelBounds, wallPieces } from "../model/geometry";
import { detectRooms } from "../model/rooms";
import type { BuildingModel } from "../model/types";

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
    buildContent(current.content, model);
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

function buildContent(group: THREE.Group, model: BuildingModel) {
  for (const room of detectRooms(model)) {
    if (room.polygon.length < 3) continue;
    const shape = new THREE.Shape();
    shape.moveTo(room.polygon[0].x, room.polygon[0].y);
    for (const point of room.polygon.slice(1)) shape.lineTo(point.x, point.y);
    const geometry = new THREE.ShapeGeometry(shape);
    geometry.rotateX(Math.PI / 2);
    const material = new THREE.MeshLambertMaterial({ color: 0xe4d3ae, side: THREE.DoubleSide });
    const mesh = new THREE.Mesh(geometry, material);
    mesh.position.y = 8;
    group.add(mesh);
  }

  for (const piece of wallPieces(model)) {
    const geometry = new THREE.BoxGeometry(piece.lengthMm, piece.heightMm, piece.thicknessMm);
    const material = new THREE.MeshLambertMaterial({
      color: piece.discipline === "FALAZAT" ? 0xb4633a : 0xd5dde3,
    });
    const mesh = new THREE.Mesh(geometry, material);
    mesh.position.set(piece.cx, piece.cy, piece.cz);
    mesh.rotation.y = piece.rotY;
    group.add(mesh);
  }

  for (const device of model.electrical) {
    const geometry = new THREE.BoxGeometry(90, 90, 90);
    const material = new THREE.MeshLambertMaterial({ color: device.kind === "LAMPA" ? 0xf0d36a : 0x2b2926 });
    const mesh = new THREE.Mesh(geometry, material);
    const height = device.kind === "LAMPA" ? 2500 : device.kind === "SZEKRENY" ? 1400 : 300;
    mesh.position.set(device.x, height, device.y);
    group.add(mesh);
  }

  const routeColor: Record<BuildingModel["routes"][number]["system"], number> = {
    VILLAMOS: 0xd0892a,
    VIZ: 0x2c7fb8,
    LEFOLYO: 0x5c6b4a,
    FUTES: 0xb3392a,
    SZELLOZES: 0x7d8d99,
  };
  for (const route of model.routes) {
    if (route.points.length < 2) continue;
    const height = route.system === "VILLAMOS" || route.system === "SZELLOZES" ? 2400 : 250;
    const points = route.points.map((point) => new THREE.Vector3(point.x, height, point.y));
    const geometry = new THREE.BufferGeometry().setFromPoints(points);
    group.add(new THREE.Line(geometry, new THREE.LineBasicMaterial({ color: routeColor[route.system] })));
  }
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
    child.traverse((node) => {
      const mesh = node as THREE.Mesh;
      mesh.geometry?.dispose();
      const material = mesh.material as THREE.Material | THREE.Material[] | undefined;
      if (Array.isArray(material)) material.forEach((item) => item.dispose());
      else material?.dispose();
    });
  }
}
