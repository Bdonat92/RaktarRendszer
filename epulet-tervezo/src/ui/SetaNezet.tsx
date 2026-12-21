import { forwardRef, useEffect, useImperativeHandle, useRef } from "react";
import * as THREE from "three";
import { LATVANY_MAX_PX, LATVANY_MIN_PX } from "../bim/latvany";
import { belsoKontur, setaCsoport, setaKameraAllas, setaLepes, setaNez, szarnyKattintas, szarnySugar, type SetaKamera, type SetaSzin } from "../bim/seta";
import type { TokEszkoz } from "../bim/nyilas/spaletta";
import type { BuildingModel, Room } from "../model/types";
import { anyagKepRendererhez } from "../bim/textura/anyagKep";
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

export interface SetaLatvanyKepek {
  szin: string;
  melyseg: string;
  el: string;
}

export interface SetaNezetHandle {
  /** A pillanatnyi séta kamera képe, a saját Three.js jelenetből. */
  png(): { png: string; kamera: SetaKamera } | null;
  /**
   * Szín, mélység és él ugyanazzal a kamerával és ugyanazzal a mérettel.
   * A három PNG csak a hívás visszatéréséig él: a séta utána megint a színképet rajzolja.
   */
  latvanyKepek(): SetaLatvanyKepek | null;
}

const MELYSEG_CSUCS = `
varying float vTav;
void main() {
  vec4 nezet = modelViewMatrix * vec4(position, 1.0);
  vTav = -nezet.z;
  gl_Position = projectionMatrix * nezet;
}
`;

const MELYSEG_FRAGMENT = `
varying float vTav;
uniform float kozel;
uniform float tavol;
void main() {
  float hatar = max(tavol - kozel, 0.001);
  float arany = clamp((vTav - kozel) / hatar, 0.0, 1.0);
  float feny = 1.0 - arany;
  gl_FragColor = vec4(feny, feny, feny, 1.0);
}
`;

/** Fal, nyílás és bútor. A kontúr a meglévő méret, az ablakkeret nem szűkül. */
function elAlany(nev: string): boolean {
  return nev.startsWith("seta-fal-")
    || nev.startsWith("seta-nyilas-")
    || nev.startsWith("seta-kivagas-")
    || nev.startsWith("seta-szarny")
    || nev.startsWith("seta-butor-");
}

/** A rajzpuffer mérete 64 és 2048 között, a képarány megtartásával, ha belefér. */
function latvanyCelMeret(szeles: number, magas: number): { szelesseg: number; magassag: number } | null {
  if (!(szeles >= 1) || !(magas >= 1)) return null;
  if (
    szeles >= LATVANY_MIN_PX && szeles <= LATVANY_MAX_PX
    && magas >= LATVANY_MIN_PX && magas <= LATVANY_MAX_PX
  ) {
    return { szelesseg: Math.round(szeles), magassag: Math.round(magas) };
  }
  const arany = szeles / magas;
  let w = szeles;
  let h = magas;
  const szukites = Math.min(LATVANY_MAX_PX / w, LATVANY_MAX_PX / h);
  if (szukites < 1) {
    w *= szukites;
    h *= szukites;
  }
  const nyujtas = Math.max(LATVANY_MIN_PX / w, LATVANY_MIN_PX / h);
  if (nyujtas > 1) {
    w *= nyujtas;
    h *= nyujtas;
  }
  let szelesseg = Math.round(w);
  let magassag = Math.round(h);
  if (szelesseg > LATVANY_MAX_PX) {
    szelesseg = LATVANY_MAX_PX;
    magassag = Math.round(szelesseg / arany);
  }
  if (magassag > LATVANY_MAX_PX) {
    magassag = LATVANY_MAX_PX;
    szelesseg = Math.round(magassag * arany);
  }
  szelesseg = Math.min(LATVANY_MAX_PX, Math.max(LATVANY_MIN_PX, szelesseg));
  magassag = Math.min(LATVANY_MAX_PX, Math.max(LATVANY_MIN_PX, magassag));
  return { szelesseg, magassag };
}

/** A kamera előtti doboz: a közeli pont világos, a távoli sötét. A kamera helye nem változik. */
function melysegSav(scene: THREE.Scene, camera: THREE.Camera): { kozel: number; tavol: number } {
  camera.updateMatrixWorld(true);
  const doboz = new THREE.Box3();
  scene.traverse((obj) => {
    if (obj instanceof THREE.Mesh) doboz.expandByObject(obj);
  });
  if (doboz.isEmpty()) return { kozel: 400, tavol: 8000 };
  const { min, max } = doboz;
  const sarok: ReadonlyArray<readonly [number, number, number]> = [
    [min.x, min.y, min.z], [min.x, min.y, max.z], [min.x, max.y, min.z], [min.x, max.y, max.z],
    [max.x, min.y, min.z], [max.x, min.y, max.z], [max.x, max.y, min.z], [max.x, max.y, max.z],
  ];
  const nezet = new THREE.Vector3();
  let kozel = Number.POSITIVE_INFINITY;
  let tavol = 0;
  for (const [x, y, z] of sarok) {
    nezet.set(x, y, z).applyMatrix4(camera.matrixWorldInverse);
    const tav = -nezet.z;
    if (!(tav > 1)) continue;
    if (tav < kozel) kozel = tav;
    if (tav > tavol) tavol = tav;
  }
  if (!(tavol > kozel + 1)) return { kozel: 400, tavol: 8000 };
  return { kozel, tavol };
}

/**
 * Három PNG egy kamerával. A vászon CSS-mérete marad, a puffer csak a kérés idejére áll át.
 * Utána a séta megint a színképet rajzolja.
 */
function latvanyHarom(
  renderer: THREE.WebGLRenderer,
  scene: THREE.Scene,
  camera: THREE.Camera,
): SetaLatvanyKepek | null {
  const css = new THREE.Vector2();
  renderer.getSize(css);
  const arany = renderer.getPixelRatio();
  const meret = latvanyCelMeret(renderer.domElement.width, renderer.domElement.height);
  if (!meret) return null;
  const csere = meret.szelesseg !== renderer.domElement.width || meret.magassag !== renderer.domElement.height;
  const hatter = scene.background;
  const felul = scene.overrideMaterial;
  const tone = renderer.toneMapping;
  const sav = melysegSav(scene, camera);
  const melysegAnyag = new THREE.ShaderMaterial({
    side: THREE.DoubleSide,
    uniforms: {
      kozel: { value: sav.kozel },
      tavol: { value: Math.max(sav.tavol, sav.kozel + 1) },
    },
    vertexShader: MELYSEG_CSUCS,
    fragmentShader: MELYSEG_FRAGMENT,
  });
  const elAnyag = new THREE.LineBasicMaterial({ color: 0x1c1c1c });
  const elScene = new THREE.Scene();
  elScene.background = new THREE.Color("#ffffff");
  let szin = "";
  let melyseg = "";
  let el = "";
  try {
    if (csere) {
      renderer.setPixelRatio(1);
      renderer.setSize(meret.szelesseg, meret.magassag, false);
    }
    renderer.render(scene, camera);
    szin = renderer.domElement.toDataURL("image/png");

    renderer.toneMapping = THREE.NoToneMapping;
    scene.overrideMaterial = melysegAnyag;
    scene.background = new THREE.Color("#000000");
    renderer.render(scene, camera);
    melyseg = renderer.domElement.toDataURL("image/png");
    scene.overrideMaterial = felul;
    scene.background = hatter;

    scene.updateMatrixWorld(true);
    scene.traverse((obj) => {
      if (!(obj instanceof THREE.Mesh) || !elAlany(obj.name)) return;
      const geom = new THREE.EdgesGeometry(obj.geometry, 20);
      const vonal = new THREE.LineSegments(geom, elAnyag);
      vonal.applyMatrix4(obj.matrixWorld);
      elScene.add(vonal);
    });
    renderer.render(elScene, camera);
    el = renderer.domElement.toDataURL("image/png");
  } finally {
    scene.overrideMaterial = felul;
    scene.background = hatter;
    renderer.toneMapping = tone;
    if (csere) {
      renderer.setPixelRatio(arany);
      renderer.setSize(css.x, css.y, false);
    }
    renderer.render(scene, camera);
    elScene.traverse((obj) => {
      if (obj instanceof THREE.LineSegments) obj.geometry.dispose();
    });
    elAnyag.dispose();
    melysegAnyag.dispose();
  }
  if (!szin.startsWith("data:image/png") || !melyseg.startsWith("data:image/png") || !el.startsWith("data:image/png")) {
    return null;
  }
  return { szin, melyseg, el };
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
      const kesz = setaRajz();
      if (!kesz) return null;
      kesz.renderer.render(kesz.scene, kesz.camera);
      const png = kesz.renderer.domElement.toDataURL("image/png");
      if (!png.startsWith("data:image/png")) return null;
      return { png, kamera: kameraRef.current };
    },
    latvanyKepek() {
      const kesz = setaRajz();
      if (!kesz) return null;
      return latvanyHarom(kesz.renderer, kesz.scene, kesz.camera);
    },
  }), []);

  function setaRajz(): { renderer: THREE.WebGLRenderer; scene: THREE.Scene; camera: THREE.PerspectiveCamera } | null {
    const renderer = rendererRef.current;
    const scene = sceneRef.current;
    const camera = cameraRef.current;
    if (!renderer || !scene || !camera) return null;
    const allas = setaKameraAllas(kameraRef.current);
    camera.position.set(allas.x, allas.y, allas.z);
    camera.lookAt(allas.celX, allas.celY, allas.celZ);
    camera.updateMatrixWorld(true);
    return { renderer, scene, camera };
  }

  useEffect(() => {
    const host = hostRef.current;
    if (!host) return;

    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    anyagKepRendererhez(renderer);
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.08;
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
