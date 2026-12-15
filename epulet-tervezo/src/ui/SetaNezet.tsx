import { useEffect, useRef } from "react";
import * as THREE from "three";
import { belsoKontur, setaCsoport, setaLepes, setaNez, type SetaKamera, type SetaSzin } from "../bim/seta";
import type { TokEszkoz } from "../bim/nyilas/spaletta";
import type { BuildingModel, Room } from "../model/types";
import { disposeObject } from "./buildingScene";

interface SetaNezetProps {
  model: BuildingModel;
  room: Room;
  kamera: SetaKamera;
  villamos: boolean;
  szinek: readonly SetaSzin[];
  /** A nyílás eszközének vastagsagMm mezője. Hiányzó lista: 70 mm tok. */
  tokKatalogus?: readonly TokEszkoz[];
}

const SEBESSEG_MM = 1600;
const EGER = 0.0022;

/**
 * Első személyű nézet. A WASD léptet, az egér néz, a fal a belső síknál megállít.
 * A kamera itt él: a terv és a történet nem kap belőle lépést.
 */
export function SetaNezet({ model, room, kamera, villamos, szinek, tokKatalogus }: SetaNezetProps) {
  const hostRef = useRef<HTMLDivElement>(null);
  const kameraRef = useRef(kamera);
  const modelRef = useRef(model);
  const roomRef = useRef(room);
  const tartalomRef = useRef<THREE.Group | null>(null);
  modelRef.current = model;
  roomRef.current = room;

  useEffect(() => {
    const host = hostRef.current;
    if (!host) return;

    const renderer = new THREE.WebGLRenderer({ antialias: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.setSize(host.clientWidth || 1, host.clientHeight || 1, false);
    host.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    scene.background = new THREE.Color("#cfc6b8");
    const camera = new THREE.PerspectiveCamera(68, 1, 0.5, 200_000);
    scene.add(new THREE.AmbientLight(0xffffff, 0.42));
    scene.add(new THREE.HemisphereLight(0xf4efe6, 0x8a8175, 0.35));

    const tartalom = new THREE.Group();
    tartalom.name = "seta-tartalom";
    scene.add(tartalom);
    tartalomRef.current = tartalom;

    const billentyu = new Set<string>();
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

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.code === "KeyW" || event.code === "KeyA" || event.code === "KeyS" || event.code === "KeyD") {
        billentyu.add(event.code);
        event.preventDefault();
      }
    };
    const onKeyUp = (event: KeyboardEvent) => {
      billentyu.delete(event.code);
    };
    const onBlur = () => billentyu.clear();
    const onMouse = (event: MouseEvent) => {
      if (document.pointerLockElement !== renderer.domElement) return;
      kameraRef.current = setaNez(kameraRef.current, -event.movementX * EGER, -event.movementY * EGER);
    };
    const onClick = () => {
      if (document.pointerLockElement !== renderer.domElement) void renderer.domElement.requestPointerLock();
    };

    window.addEventListener("keydown", onKeyDown);
    window.addEventListener("keyup", onKeyUp);
    window.addEventListener("blur", onBlur);
    document.addEventListener("mousemove", onMouse);
    renderer.domElement.addEventListener("click", onClick);

    let frame = 0;
    let elozo = performance.now();
    const loop = (now: number) => {
      frame = requestAnimationFrame(loop);
      const dt = Math.min(0.05, (now - elozo) / 1000);
      elozo = now;
      const kontur = belsoKontur(modelRef.current, roomRef.current);
      let lepesX = 0;
      let lepesY = 0;
      const yaw = kameraRef.current.yaw;
      const sin = Math.sin(yaw);
      const cos = Math.cos(yaw);
      if (billentyu.has("KeyW")) {
        lepesX += sin;
        lepesY += cos;
      }
      if (billentyu.has("KeyS")) {
        lepesX -= sin;
        lepesY -= cos;
      }
      if (billentyu.has("KeyA")) {
        lepesX -= cos;
        lepesY += sin;
      }
      if (billentyu.has("KeyD")) {
        lepesX += cos;
        lepesY -= sin;
      }
      const hossz = Math.hypot(lepesX, lepesY);
      if (hossz > 0 && kontur.length >= 3) {
        const tav = (SEBESSEG_MM * dt) / hossz;
        kameraRef.current = setaLepes(kameraRef.current, lepesX * tav, lepesY * tav, kontur);
      }
      const cam = kameraRef.current;
      const szem = cam.szemMm - cam.padloMm;
      camera.position.set(cam.x, szem, cam.y);
      const cp = Math.cos(cam.pitch);
      camera.lookAt(
        cam.x + Math.sin(cam.yaw) * cp,
        szem + Math.sin(cam.pitch),
        cam.y + Math.cos(cam.yaw) * cp,
      );
      renderer.render(scene, camera);
    };
    frame = requestAnimationFrame(loop);

    return () => {
      cancelAnimationFrame(frame);
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("keyup", onKeyUp);
      window.removeEventListener("blur", onBlur);
      document.removeEventListener("mousemove", onMouse);
      renderer.domElement.removeEventListener("click", onClick);
      if (document.pointerLockElement === renderer.domElement) document.exitPointerLock();
      observer.disconnect();
      disposeObject(tartalom);
      tartalomRef.current = null;
      renderer.dispose();
      renderer.domElement.remove();
    };
  }, [room.id]);

  useEffect(() => {
    const tartalom = tartalomRef.current;
    if (!tartalom) return;
    while (tartalom.children.length > 0) {
      const child = tartalom.children[0];
      tartalom.remove(child);
      disposeObject(child);
    }
    tartalom.add(setaCsoport(model, room, villamos, szinek, tokKatalogus));
  }, [model, room, villamos, szinek, tokKatalogus]);

  return (
    <div className="seta-nezet" ref={hostRef}>
      <p className="seta-seged">WASD léptet, kattintás után az egér néz. Escape a lapra.</p>
    </div>
  );
}
