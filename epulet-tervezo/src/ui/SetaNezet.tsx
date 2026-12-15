import { forwardRef, useEffect, useImperativeHandle, useRef } from "react";
import * as THREE from "three";
import { belsoKontur, setaCsoport, setaKameraAllas, setaLepes, setaNez, szarnyKattintas, szarnySugar, type SetaKamera, type SetaSzin } from "../bim/seta";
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
  /** Nyitott ajtók. A séta tartja, a lapra lépés üríti. Ablak nincs benne. */
  nyitottSzarnyak?: ReadonlySet<string>;
  /** Szárnykattintás. A Bemutató ugyan ezt a nézetet használja. */
  onSzarny?: (nyitva: ReadonlySet<string>) => void;
}

export interface SetaNezetHandle {
  /** A pillanatnyi séta kamera képe, a saját Three.js jelenetből. */
  png(): { png: string; kamera: SetaKamera } | null;
}

const SEBESSEG_MM = 1600;
const EGER = 0.0022;

function kattintasNdc(event: MouseEvent, canvas: HTMLCanvasElement): { x: number; y: number } {
  if (document.pointerLockElement === canvas) return { x: 0, y: 0 };
  const rect = canvas.getBoundingClientRect();
  if (rect.width <= 0 || rect.height <= 0) return { x: 0, y: 0 };
  return {
    x: ((event.clientX - rect.left) / rect.width) * 2 - 1,
    y: -((event.clientY - rect.top) / rect.height) * 2 + 1,
  };
}

/**
 * Első személyű nézet. A WASD léptet, az egér néz, a fal a belső síknál megállít.
 * A kamera itt él: a terv és a történet nem kap belőle lépést.
 */
export const SetaNezet = forwardRef<SetaNezetHandle, SetaNezetProps>(function SetaNezet({
  model,
  room,
  kamera,
  villamos,
  szinek,
  tokKatalogus,
  nyitottSzarnyak,
  onSzarny,
}, ref) {
  const hostRef = useRef<HTMLDivElement>(null);
  const kameraRef = useRef(kamera);
  const modelRef = useRef(model);
  const roomRef = useRef(room);
  const tartalomRef = useRef<THREE.Group | null>(null);
  const cameraRef = useRef<THREE.PerspectiveCamera | null>(null);
  const sceneRef = useRef<THREE.Scene | null>(null);
  const rendererRef = useRef<THREE.WebGLRenderer | null>(null);
  const szarnyRef = useRef(nyitottSzarnyak);
  const onSzarnyRef = useRef(onSzarny);
  modelRef.current = model;
  roomRef.current = room;
  szarnyRef.current = nyitottSzarnyak;
  onSzarnyRef.current = onSzarny;

  useImperativeHandle(ref, () => ({
    png() {
      const renderer = rendererRef.current;
      const scene = sceneRef.current;
      const camera = cameraRef.current;
      if (!renderer || !scene || !camera) return null;
      const allas = setaKameraAllas(kameraRef.current);
      camera.position.set(allas.x, allas.y, allas.z);
      camera.lookAt(allas.celX, allas.celY, allas.celZ);
      renderer.render(scene, camera);
      const png = renderer.domElement.toDataURL("image/png");
      if (!png.startsWith("data:image/png")) return null;
      return { png, kamera: kameraRef.current };
    },
  }), []);

  useEffect(() => {
    const host = hostRef.current;
    if (!host) return;

    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1;
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.setSize(host.clientWidth || 1, host.clientHeight || 1, false);
    host.appendChild(renderer.domElement);
    rendererRef.current = renderer;

    const scene = new THREE.Scene();
    scene.background = new THREE.Color("#cfc6b8");
    sceneRef.current = scene;
    const camera = new THREE.PerspectiveCamera(68, 1, 0.5, 200_000);
    cameraRef.current = camera;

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
    const onClick = (event: MouseEvent) => {
      const nez = cameraRef.current;
      const tartalom = tartalomRef.current;
      if (nez && tartalom) {
        const ndc = kattintasNdc(event, renderer.domElement);
        const id = szarnySugar(tartalom, nez, ndc.x, ndc.y);
        if (id) {
          const kov = szarnyKattintas(szarnyRef.current ?? new Set<string>(), [{
            szerep: "szarny",
            kind: "AJTO",
            openingId: id,
          }]);
          szarnyRef.current = kov;
          onSzarnyRef.current?.(kov);
        }
      }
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
      const allas = setaKameraAllas(kameraRef.current);
      camera.position.set(allas.x, allas.y, allas.z);
      camera.lookAt(allas.celX, allas.celY, allas.celZ);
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
      rendererRef.current = null;
      sceneRef.current = null;
      cameraRef.current = null;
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
    tartalom.add(setaCsoport(model, room, villamos, szinek, tokKatalogus, nyitottSzarnyak));
  }, [model, room, villamos, szinek, tokKatalogus, nyitottSzarnyak]);

  return (
    <div className="seta-nezet" ref={hostRef}>
      <p className="seta-seged">WASD léptet, az egér néz. Az ajtószárny kattintásra nyílik. A Fájl menü Kép mentése a kamerát menti. Escape a lapra.</p>
    </div>
  );
});
