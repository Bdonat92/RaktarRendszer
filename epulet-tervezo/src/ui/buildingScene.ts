import * as THREE from "three";
import type { Lepcso } from "../bim/lepcso";
import type { Piller } from "../bim/piller";
import { metszetVagoSik } from "../bim/metszet";
import { fodemRetegekOf, fodemRetegCsoport, type FodemRetegCsoport } from "../bim/fodem";
import { falRetegSavok, type RetegAnyag } from "../bim/retegrad";
import { falMagassag3dMm, metszetSikY } from "../bim/szint";
import {
  KIVAGAS_SZIN,
  belsoIrany,
  belsoRetegVastagsagMm,
  effektivSpalettaMm,
  eszkozVastagsagMm,
  kivagasGeometria,
  nyilasTestek,
  sokszogKozep,
  tokVastagsagMm,
  type TokEszkoz,
} from "../bim/nyilas/spaletta";
import { openingFitsOnWall, wallPieces, wallSegments } from "../model/geometry";
import { roofBaseMm, roofPlanRect, roomsForRoof } from "../model/roof";
import { detectRooms } from "../model/rooms";
import type { BuildingModel, ElectricalDevice, Roof, Room } from "../model/types";
import { butorHalo } from "../bim/butor/test3d/halo";
import { lampaFejLocalisMm, setaSpot } from "../bim/seta/feny";
import { alapMagassagMm } from "../bim/villamos/falSzerelveny";
import { butorJelenet, type Butor } from "./butor";
import { sectionPlane } from "./viewLayers";
import { padloLerakas } from "../bim/felulet";
import { anyagKepAnyag } from "../bim/textura/anyagKep";
import { anyagTexturaval, jaroFeluletEszkozId, texturaEszkozre, type BurkolatRajz } from "../bim/textura/textura";

const SLAB_MM = 160;

export function shellGroup(model: BuildingModel): THREE.Group {
  const group = new THREE.Group();
  group.name = model.name || "epulet";
  addBuildingShell(group, model);
  return group;
}

/** Walls with opening gaps, room floors, and roofs. No maps, no service routes. */
export function addBuildingShell(group: THREE.Group, model: BuildingModel): void {
  const rooms = detectRooms(model);
  addFloors(group, model, rooms);
  addWalls(group, model);
  addRoofs(group, model, rooms);
}

/** Halk kitöltés: az árnyék nem fekete folt, a napos oldal ettől még külön látszik. */
export const NEZET3D_ALAPFENY_ERO = 0.26;
export const NEZET3D_EGFENY_ERO = 0.48;
export const NEZET3D_NAP_ERO = 1.18;
export const NEZET3D_NAP_NEV = "nezet3d-nap";
export const NEZET3D_TALAJ_NEV = "nezet3d-talaj";

/**
 * A 3D háznézet fényei. A nap árnyékot vet. Az ég és a halk alapfény
 * kitölti az árnyékos oldalt, hogy a fal töve ne legyen fekete.
 */
export function nezet3dFenyek(): THREE.Group {
  const group = new THREE.Group();
  group.name = "nezet3d-fenyek";
  const eg = new THREE.HemisphereLight(0xf3eee4, 0x8a7b68, NEZET3D_EGFENY_ERO);
  eg.name = "nezet3d-egfeny";
  const alap = new THREE.AmbientLight(0xfff6ea, NEZET3D_ALAPFENY_ERO);
  alap.name = "nezet3d-alapfeny";
  const nap = new THREE.DirectionalLight(0xfff1d2, NEZET3D_NAP_ERO);
  nap.name = NEZET3D_NAP_NEV;
  nap.position.set(4000, 9000, 2000);
  nap.castShadow = true;
  nap.shadow.mapSize.set(2048, 2048);
  nap.shadow.bias = -0.00035;
  nap.shadow.normalBias = 6;
  nap.shadow.radius = 2.4;
  nap.shadow.camera.near = 20;
  nap.shadow.camera.far = 80_000;
  group.add(eg, alap, nap, nap.target);
  return group;
}

/** A ház alatti lap, hogy a fal és a tető árnyéka a rácson is látszódjon. */
export function nezet3dTalaj(): THREE.Mesh {
  const geometry = new THREE.PlaneGeometry(40_000, 40_000);
  const mesh = new THREE.Mesh(
    geometry,
    new THREE.MeshStandardMaterial({
      color: 0xd4cdc0,
      roughness: 0.94,
      metalness: 0,
    }),
  );
  mesh.rotation.x = -Math.PI / 2;
  mesh.position.y = -2;
  mesh.name = NEZET3D_TALAJ_NEV;
  mesh.receiveShadow = true;
  mesh.castShadow = false;
  return mesh;
}

/**
 * A nap árnyékkamerája a ház dobozához igazodik. Milliméteres jelenetben
 * az alap ±5-ös kamera nem fedi a falat.
 */
export function igazitNapArnyekot(nap: THREE.DirectionalLight, tartalom: THREE.Object3D): void {
  tartalom.updateMatrixWorld(true);
  const doboz = new THREE.Box3().setFromObject(tartalom);
  if (doboz.isEmpty()) {
    nap.target.position.set(2000, 0, 1500);
    nap.position.set(6000, 9000, 3500);
    allitNapKamerat(nap, 8000);
    return;
  }
  const kozep = doboz.getCenter(new THREE.Vector3());
  const meret = doboz.getSize(new THREE.Vector3());
  const span = Math.max(meret.x, meret.y, meret.z, 2000);
  nap.target.position.copy(kozep);
  nap.position.set(kozep.x + span * 0.72, kozep.y + span * 1.35, kozep.z + span * 0.48);
  nap.target.updateMatrixWorld(true);
  allitNapKamerat(nap, span * 1.15);
}

function allitNapKamerat(nap: THREE.DirectionalLight, fel: number): void {
  const kamera = nap.shadow.camera;
  kamera.left = -fel;
  kamera.right = fel;
  kamera.top = fel;
  kamera.bottom = -fel;
  kamera.near = Math.max(20, fel * 0.04);
  kamera.far = Math.max(12_000, fel * 8);
  kamera.updateProjectionMatrix();
  nap.shadow.needsUpdate = true;
}

/**
 * Tömör test árnyékot vet és fogad. A vékony padlólap csak fogad.
 * A fal mindkét oldala megállítja a napot.
 */
export function jelolNezet3dArnyekot(root: THREE.Object3D): void {
  root.traverse((node) => {
    const mesh = node as THREE.Mesh;
    if (!mesh.isMesh || !mesh.geometry) return;
    if (mesh.name.startsWith("nyomvonal-") || mesh.name.startsWith("kotes-")) return;
    const vekonyPadlo = mesh.geometry instanceof THREE.ShapeGeometry;
    const lampa = mesh.userData.alak === "rud-fej";
    mesh.castShadow = !vekonyPadlo && !lampa;
    mesh.receiveShadow = true;
    const anyag = mesh.material as THREE.Material | THREE.Material[] | undefined;
    const lista = Array.isArray(anyag) ? anyag : anyag ? [anyag] : [];
    for (const item of lista) {
      if ("shadowSide" in item) {
        (item as THREE.MeshStandardMaterial).shadowSide = THREE.DoubleSide;
      }
    }
  });
}

/** One storey in the 3D view. `padloszintMm` is the up-axis Y of the floor. */
export interface Szint3DNezet {
  id: string;
  padloszintMm: number;
  belmagassagMm: number;
  model: BuildingModel;
  /** Vertical cut through these plan points. Missing: only the height slider. */
  metszet?: { x1: number; y1: number; x2: number; y2: number } | null;
  /** A nyílás eszközének vastagsagMm mezője. Hiányzó lista: 70 mm tok. */
  tokKatalogus?: readonly TokEszkoz[];
}

/**
 * Draws one storey with its floor on `padloszintMm`.
 * A wall keeps its own height. A missing wall height uses the clear height.
 * The stored model is not changed.
 */
export function addSzintNezet(parent: THREE.Object3D, szint: Szint3DNezet): THREE.Group {
  const group = new THREE.Group();
  group.name = `szint-${szint.id}`;
  group.position.y = szint.padloszintMm;
  group.userData.padloszintMm = szint.padloszintMm;
  group.userData.belmagassagMm = szint.belmagassagMm;
  group.userData.metszetVonal = metszetPontok(szint.metszet);
  const rajz = nezetFalMagassag(szint.model, szint.belmagassagMm);
  addBuildingShell(group, rajz);
  addOpenings(group, rajz, szint.tokKatalogus);
  addBuildingServices(group, rajz, szint.belmagassagMm);
  addButorok(group, rajz.butorok ?? [], rajz);
  addGepeszetTestek(group, rajz);
  addSzerkezet3d(group, rajz.lepcok, rajz.pillerek);
  jelolNezet3dArnyekot(group);
  parent.add(group);
  return group;
}

/**
 * Cuts every storey inside its own clear height, and along a section line when
 * the storey holds one. The slider stays a horizontal plane. The line is a
 * vertical plane through its two points. The two planes clip together.
 * No line: only the slider, as before.
 */
export function alkalmazMetszet(root: THREE.Object3D, bekapcsolva: boolean, vagasMm: number): void {
  root.traverse((node) => {
    if (!node.name.startsWith("szint-")) return;
    const padlo = szamVagy(node.userData.padloszintMm, 0);
    const belmag = szamVagy(node.userData.belmagassagMm, 2700);
    let vizszintes = node.userData.metszetSik as THREE.Plane | undefined;
    if (!vizszintes) {
      vizszintes = new THREE.Plane(new THREE.Vector3(0, -1, 0), 0);
      node.userData.metszetSik = vizszintes;
    }
    const spec = sectionPlane(metszetSikY(padlo, vagasMm, belmag));
    vizszintes.normal.set(spec.nx, spec.ny, spec.nz);
    vizszintes.constant = spec.constant;
    const fuggoleges = fuggolegesSik(node);
    const sikok: THREE.Plane[] = [];
    if (bekapcsolva) sikok.push(vizszintes);
    if (fuggoleges) sikok.push(fuggoleges);
    node.traverse((child) => {
      const material = (child as THREE.Mesh).material as THREE.Material | THREE.Material[] | undefined;
      if (!material) return;
      const list = Array.isArray(material) ? material : [material];
      for (const item of list) {
        const volt = item.clippingPlanes;
        if (sikok.length === 0) {
          if (volt != null && volt.length > 0) {
            item.clippingPlanes = null;
            item.needsUpdate = true;
          }
          continue;
        }
        if (volt && volt.length === sikok.length && sikok.every((sik, index) => volt[index] === sik)) continue;
        item.clippingPlanes = sikok;
        item.needsUpdate = true;
      }
    });
  });
}

function metszetPontok(
  metszet: { x1: number; y1: number; x2: number; y2: number } | null | undefined,
): { x1: number; y1: number; x2: number; y2: number } | null {
  if (!metszet) return null;
  if (!Number.isFinite(metszet.x1) || !Number.isFinite(metszet.y1)) return null;
  if (!Number.isFinite(metszet.x2) || !Number.isFinite(metszet.y2)) return null;
  if (!(Math.hypot(metszet.x2 - metszet.x1, metszet.y2 - metszet.y1) > 1)) return null;
  return { x1: metszet.x1, y1: metszet.y1, x2: metszet.x2, y2: metszet.y2 };
}

/** Vertical plane kept on the group so a later slider move reuses it. */
function fuggolegesSik(node: THREE.Object3D): THREE.Plane | null {
  const vonal = node.userData.metszetVonal as { x1: number; y1: number; x2: number; y2: number } | null | undefined;
  const spec = vonal ? metszetVagoSik(vonal.x1, vonal.y1, vonal.x2, vonal.y2) : null;
  if (!spec) {
    node.userData.metszetFuggoleges = null;
    node.userData.metszetNormal = null;
    return null;
  }
  let plane = node.userData.metszetFuggoleges as THREE.Plane | null | undefined;
  if (!plane) {
    plane = new THREE.Plane();
    node.userData.metszetFuggoleges = plane;
  }
  plane.normal.set(spec.nx, spec.ny, spec.nz);
  plane.constant = spec.constant;
  node.userData.metszetNormal = { x: spec.nx, y: spec.ny, z: spec.nz };
  return plane;
}

/** View-only copy. A positive wall height stays; a missing one becomes the clear height. */
function nezetFalMagassag(model: BuildingModel, belmagassag: number): BuildingModel {
  const kell = model.walls.some((wall) => falMagassag3dMm(wall.heightMm, belmagassag) !== wall.heightMm);
  if (!kell) return model;
  return {
    ...model,
    walls: model.walls.map((wall) => {
      const magassag = falMagassag3dMm(wall.heightMm, belmagassag);
      return magassag === wall.heightMm ? wall : { ...wall, heightMm: magassag };
    }),
  };
}

function szamVagy(value: unknown, hiba: number): number {
  return typeof value === "number" && Number.isFinite(value) ? value : hiba;
}

/**
 * A tok a spalettában, a kivágás a teljes falvastagság. A szárny nem nyílik.
 * A rétegek a falon külön testek maradnak; a nyílás mindegyiken átmegy.
 */
export function addOpenings(
  group: THREE.Group,
  model: BuildingModel,
  katalogus?: readonly TokEszkoz[],
): void {
  const szobak = detectRooms(model);
  for (const opening of model.openings) {
    const wall = model.walls.find((item) => item.id === opening.wallId);
    if (!wall || !openingFitsOnWall(model, wall, opening)) continue;
    const szoba = szobak.find((room) => room.wallIds.includes(wall.id));
    const kozep = szoba ? sokszogKozep(szoba.polygon) : null;
    const tok = tokVastagsagMm(eszkozVastagsagMm(opening.eszkozId, katalogus), wall.thicknessMm);
    const spaletta = effektivSpalettaMm(
      opening.spalettaMm,
      wall.thicknessMm,
      belsoRetegVastagsagMm(wall.retegek),
      tok,
    );
    let tokDb = 0;
    let kivagasDb = 0;
    for (const segment of wallSegments(model, wall)) {
      const irany = kozep
        ? belsoIrany(segment.ax, segment.ay, segment.bx, segment.by, kozep.x, kozep.y)
        : 1;
      for (const test of nyilasTestek(segment, opening, wall.thicknessMm, spaletta, tok, irany)) {
        const kivagas = test.szerep === "kivagas";
        const geometry = kivagas
          ? kivagasMesh(test.szelesMm, test.magasMm, test.melyMm)
          : new THREE.BoxGeometry(test.szelesMm, test.magasMm, test.melyMm);
        const mesh = new THREE.Mesh(
          geometry,
          kivagas
            ? kivagasAnyag()
            : feluletAnyag(geometry, opening.kind === "AJTO" ? 0x6a4b38 : 0xb9c8c2, model, opening.eszkozId),
        );
        mesh.position.set(test.x, test.y, test.z);
        mesh.rotation.y = test.rotY;
        const sorszam = kivagas ? kivagasDb : tokDb;
        const elotag = kivagas ? "fal-kivagas" : "nyilas";
        mesh.name = sorszam === 0 ? `${elotag}-${opening.id}` : `${elotag}-${opening.id}-${sorszam}`;
        mesh.userData.wallId = opening.wallId;
        mesh.userData.szerep = test.szerep;
        mesh.userData.melysegMm = test.melyMm;
        if (kivagas) kivagasDb += 1;
        else tokDb += 1;
        group.add(mesh);
      }
    }
  }
}

function kivagasMesh(szelesMm: number, magasMm: number, falMm: number): THREE.BufferGeometry {
  const adat = kivagasGeometria(szelesMm, magasMm, falMm);
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute("position", new THREE.Float32BufferAttribute(adat.positions, 3));
  geometry.setAttribute("normal", new THREE.Float32BufferAttribute(adat.normals, 3));
  geometry.setIndex(adat.indices);
  return geometry;
}

function kivagasAnyag(): THREE.MeshStandardMaterial {
  return new THREE.MeshStandardMaterial({
    color: KIVAGAS_SZIN,
    roughness: 1,
    metalness: 0,
    side: THREE.DoubleSide,
  });
}

/** Devices and routes stay in the live view. The glTF file is the building shell only. */
export function addBuildingServices(group: THREE.Group, model: BuildingModel, belmagassagMm = 2700): void {
  for (const device of model.electrical) {
    const mount = szerelvenyMountMm(device, belmagassagMm);
    if (device.kind === "LAMPA") addLampaTest(group, model, device, mount);
    else addFaliLemez(group, model, device, mount);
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
    const line = new THREE.Line(geometry, new THREE.LineBasicMaterial({ color: routeColor[route.system] }));
    line.name = `nyomvonal-${route.id}`;
    group.add(line);
  }

  for (const kotes of model.kotesek ?? []) {
    const a = model.electrical.find((device) => device.id === kotes.kapcsoloId);
    const b = model.electrical.find((device) => device.id === kotes.lampaId);
    if (!a || !b) continue;
    const ay = typeof a.mountMm === "number" && Number.isFinite(a.mountMm) ? a.mountMm : alapMagassagMm(a.kind);
    const by = typeof b.mountMm === "number" && Number.isFinite(b.mountMm) ? b.mountMm : alapMagassagMm(b.kind);
    const points = [new THREE.Vector3(a.x, ay, a.y), new THREE.Vector3(b.x, by, b.y)];
    const geometry = new THREE.BufferGeometry().setFromPoints(points);
    const line = new THREE.Line(geometry, new THREE.LineBasicMaterial({ color: 0xd0892a }));
    line.name = `kotes-${kotes.id}`;
    group.add(line);
  }
}

/** Socket and switch are a thin plate on the wall face. The lamp is a rod and a head. */
function addFaliLemez(group: THREE.Group, model: BuildingModel, device: ElectricalDevice, mount: number): void {
  const szekreny = device.kind === "SZEKRENY";
  const span = szekreny ? 360 : 80;
  const tall = szekreny ? 500 : 80;
  const deep = szekreny ? 70 : 14;
  const geometry = new THREE.BoxGeometry(span, tall, deep);
  const mesh = new THREE.Mesh(
    geometry,
    feluletAnyag(geometry, szekreny ? 0x4a463f : 0x2b2926, model, device.eszkozId),
  );
  const irany = falIrany(model, device);
  if (irany) mesh.rotation.y = -Math.atan2(irany.dy, irany.dx);
  const eltolas = irany ? deep / 2 : 0;
  mesh.position.set(
    device.x + (irany?.nx ?? 0) * eltolas,
    mount,
    device.y + (irany?.ny ?? 0) * eltolas,
  );
  mesh.name = `szerelveny-${device.id}`;
  group.add(mesh);
}

function addLampaTest(group: THREE.Group, model: BuildingModel, device: ElectricalDevice, mount: number): void {
  const rod = device.ceiling ? 420 : 360;
  const halo = butorHalo("lampa", 180, 180, rod);
  if (halo.indices.length === 0 || halo.positions.length === 0) return;
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute("position", new THREE.Float32BufferAttribute(halo.positions, 3));
  geometry.setIndex(halo.indices);
  geometry.computeVertexNormals();
  const mesh = new THREE.Mesh(geometry, feluletAnyag(geometry, 0xf0d36a, model, device.eszkozId, 1000));
  mesh.scale.setScalar(1000);
  const irany = falIrany(model, device);
  const eltolas = irany ? 40 : 0;
  mesh.position.set(
    device.x + (irany?.nx ?? 0) * eltolas,
    mount - rod,
    device.y + (irany?.ny ?? 0) * eltolas,
  );
  mesh.name = `szerelveny-${device.id}`;
  mesh.userData.alak = "rud-fej";
  mesh.castShadow = false;
  group.add(mesh);
  addLampaFeny(group, model, device, mount, rod);
}

/** A mennyezeti lámpa a belmagasságon van, ha a szerelési magasság hiányzik. */
function szerelvenyMountMm(device: ElectricalDevice, belmagassagMm: number): number {
  if (typeof device.mountMm === "number" && Number.isFinite(device.mountMm)) return device.mountMm;
  if (device.ceiling) return belmagassagMm > 0 ? belmagassagMm : 2700;
  return alapMagassagMm(device.kind);
}

/** A 3D háznézet ugyanazt a fejet világítja, mint a séta. A rúd nem fényforrás. */
function addLampaFeny(
  group: THREE.Group,
  model: BuildingModel,
  device: ElectricalDevice,
  mount: number,
  rod: number,
): void {
  const sav = lampaFejLocalisMm(rod);
  const irany = falIrany(model, device);
  const nx = irany?.nx ?? 0;
  const nz = irany?.ny ?? 0;
  const eltolas = irany ? 40 : 0;
  const feny = setaSpot({
    id: device.id,
    x: device.x + nx * eltolas,
    y: mount - rod + sav.fejKozep,
    z: device.y + nz * eltolas,
    iranyX: device.ceiling || !irany ? 0 : nx,
    iranyY: device.ceiling || !irany ? -1 : 0,
    iranyZ: device.ceiling || !irany ? 0 : nz,
    fajta: device.ceiling ? "mennyezet" : "fal",
  });
  feny.feny.name = `nezet3d-feny-${device.id}`;
  feny.cel.name = `nezet3d-feny-cel-${device.id}`;
  group.add(feny.feny);
  group.add(feny.cel);
}

function falIrany(
  model: BuildingModel,
  device: ElectricalDevice,
): { dx: number; dy: number; nx: number; ny: number } | null {
  if (!device.wallId) return null;
  const wall = model.walls.find((item) => item.id === device.wallId);
  if (!wall) return null;
  const segments = wallSegments(model, wall);
  if (segments.length === 0) return null;
  const offset = device.offsetMm ?? 0;
  let segment = segments[segments.length - 1];
  for (const candidate of segments) {
    if (offset <= candidate.startMm + candidate.lengthMm + 1e-6) {
      segment = candidate;
      break;
    }
  }
  if (segment.lengthMm <= 1e-6) return null;
  const dx = (segment.bx - segment.ax) / segment.lengthMm;
  const dy = (segment.by - segment.ay) / segment.lengthMm;
  const side = device.faceSide ?? 1;
  return { dx, dy, nx: -dy * side, ny: dx * side };
}

const BUTOR_SZIN: Record<Butor["kind"], number> = {
  AGY: 0xc4b09a,
  KANAPE: 0x8d7358,
  SZEKRENY: 0xd8d2c8,
  LAMPATEST: 0xf0d36a,
  ASZTAL: 0x8a6a45,
  SZEK: 0x6a4b38,
  KAD: 0xf4f7fb,
  SAROKKAD: 0xf4f7fb,
  FALIWC: 0xf7f9fc,
  ALLOWC: 0xf7f9fc,
  ZUHANYZO: 0xd5e4ee,
  FURDOBUTOR: 0xd8d2c8,
  KEZMOSO: 0xf4f7fb,
  DUPLAKEZMOSO: 0xf4f7fb,
  CSAP: 0xc5ccd1,
  ALSOSZEKRENY: 0xd8d2c8,
  FELSOSZEKRENY: 0xe4ddd2,
  KAMRASZEKRENY: 0xcfc6b8,
  MUNKALAP: 0xb9a48a,
  MOSOGATO: 0xd5dde3,
  TUZHELY: 0x4a4f55,
  SUTO: 0x3f444a,
  HUTO: 0xe8eef2,
  MOSOGATOGEP: 0xd0d5d8,
  PARAELSZIVO: 0xc5ccd1,
};

/**
 * Gépészeti test. A radiátor a fal alatt, a talpa a padlón.
 * A szaniter a padlón áll. A minta a milliméteres ismétlés.
 */
export function addGepeszetTestek(
  group: THREE.Group,
  model: BuildingModel,
  ids?: ReadonlySet<string>,
): void {
  for (const item of model.szerelvenyek ?? []) {
    if (ids && !ids.has(item.id)) continue;
    if (!(item.widthMm > 0) || !(item.depthMm > 0) || !(item.heightMm > 0)) continue;
    const geometry = new THREE.BoxGeometry(item.widthMm, item.heightMm, item.depthMm);
    const szin = item.fajta === "RADIATOR" ? 0xb7c0c7 : item.fajta === "SZANITER" ? 0xf4f7fb : 0xc5ccd1;
    const mesh = new THREE.Mesh(geometry, feluletAnyag(geometry, szin, model, item.eszkozId, 1));
    mesh.position.set(finiteOrZero(item.x), item.heightMm / 2, finiteOrZero(item.y));
    mesh.rotation.y = planYaw(item.rotationDeg);
    mesh.name = `gepeszet-${item.id}`;
    mesh.userData.fajta = item.fajta;
    mesh.userData.hely = item.fajta === "SZANITER" || !item.wallId
      ? "padlo"
      : item.fajta === "RADIATOR"
        ? "fal-alatt"
        : "fal";
    mesh.castShadow = true;
    mesh.receiveShadow = true;
    group.add(mesh);
  }
}

/** Bútor a butorHalo hálójából. A lámpa rúd és fej, a nézet milliméteres skáláján. */
export function addButorok(group: THREE.Group, butorok: readonly Butor[], model?: BuildingModel): void {
  for (const butor of butorok) {
    const hely = butorJelenet(butor);
    if (hely.indices.length === 0 || hely.positions.length === 0) continue;
    const geometry = new THREE.BufferGeometry();
    geometry.setAttribute("position", new THREE.Float32BufferAttribute(hely.positions, 3));
    geometry.setIndex(hely.indices);
    geometry.computeVertexNormals();
    const mesh = new THREE.Mesh(
      geometry,
      model
        ? feluletAnyag(geometry, BUTOR_SZIN[butor.kind], model, butor.eszkozId, 1000)
        : standardMaterial(BUTOR_SZIN[butor.kind]),
    );
    mesh.scale.setScalar(hely.scale);
    mesh.position.set(hely.position[0], hely.position[1], hely.position[2]);
    mesh.rotation.y = hely.rotationY;
    mesh.name = `butor-${butor.id}`;
    mesh.userData.butorId = butor.id;
    group.add(mesh);
  }
}

const JELENET_METER = 1000;
const LEPCSO_SZIN = 0xc4a574;
const PILLER_SZIN = 0x9aa0a6;
const FALAZAT_SZIN = 0xb4633a;
const SZARAZ_SZIN = 0xd5dde3;

/** Rétegszínek a nézetben. Nem a katalógusból jönnek. */
export const RETEG_SZIN: Record<RetegAnyag, number> = {
  VAKOLAT: 0xe7dfd2,
  TEGLA: 0x8e3a2a,
  HOSZIGETELLES: 0xe6c34a,
  GIPSZKARTON: 0xf7f4ee,
  EGYEB: 0x9aa0a6,
};

/**
 * Lépcső és pillér a falakkal egy nézetben. A háló méter (mm/1000),
 * a csoport skálája 1000, hogy a falak milliméteres terébe essen.
 * A terv y a Z, Y felfelé, a talp y = 0. A rotationDeg az alaprajz iránya.
 * A lépcső stepCount külön fellépés, nem egy doboz. Körpillérnél a widthMm az átmérő.
 */
export function addSzerkezet3d(
  group: THREE.Group,
  lepcok: readonly Lepcso[] | undefined,
  pillerek: readonly Piller[] | undefined,
): void {
  for (const lepcso of lepcok ?? []) addLepcsoMesh(group, lepcso);
  for (const piller of pillerek ?? []) addPillerMesh(group, piller);
}

function addLepcsoMesh(group: THREE.Group, lepcso: Lepcso): void {
  const width = lepcso.widthMm / JELENET_METER;
  const rise = lepcso.riseMm / JELENET_METER;
  const run = lepcso.runMm / JELENET_METER;
  if (!(lepcso.stepCount >= 1) || !(width > 0) || !(rise > 0) || !(run > 0)) return;
  const holder = new THREE.Group();
  holder.name = `lepcso-${lepcso.id}`;
  holder.position.set(finiteOrZero(lepcso.x), 0, finiteOrZero(lepcso.y));
  holder.rotation.y = planYaw(lepcso.rotationDeg);
  holder.scale.setScalar(JELENET_METER);
  const halfLength = (run * lepcso.stepCount) / 2;
  for (let index = 0; index < lepcso.stepCount; index += 1) {
    const mesh = new THREE.Mesh(new THREE.BoxGeometry(width, rise, run), standardMaterial(LEPCSO_SZIN));
    mesh.position.set(0, (index + 0.5) * rise, -halfLength + (index + 0.5) * run);
    mesh.name = `lepcso-${lepcso.id}-fok-${index}`;
    holder.add(mesh);
  }
  group.add(holder);
}

function addPillerMesh(group: THREE.Group, piller: Piller): void {
  const height = piller.heightMm / JELENET_METER;
  if (!(height > 0)) return;
  const holder = new THREE.Group();
  holder.name = `piller-${piller.id}`;
  holder.position.set(finiteOrZero(piller.x), 0, finiteOrZero(piller.y));
  holder.rotation.y = planYaw(piller.rotationDeg);
  holder.scale.setScalar(JELENET_METER);
  if (piller.kind === "KOR") {
    const radius = piller.widthMm / 2 / JELENET_METER;
    if (!(radius > 0)) return;
    const mesh = new THREE.Mesh(new THREE.CylinderGeometry(radius, radius, height, 32), standardMaterial(PILLER_SZIN));
    mesh.position.y = height / 2;
    mesh.name = `piller-${piller.id}-henger`;
    holder.add(mesh);
  } else {
    const width = piller.widthMm / JELENET_METER;
    const depth = piller.depthMm / JELENET_METER;
    if (!(width > 0) || !(depth > 0)) return;
    const mesh = new THREE.Mesh(new THREE.BoxGeometry(width, height, depth), standardMaterial(PILLER_SZIN));
    mesh.position.y = height / 2;
    mesh.name = `piller-${piller.id}-hasab`;
    holder.add(mesh);
  }
  group.add(holder);
}

function finiteOrZero(value: number): number {
  return Number.isFinite(value) ? value : 0;
}

/** Óramutató járásával ellentétes alaprajzi szög → negatív Y-forgás, radián. */
function planYaw(deg: number): number {
  if (!Number.isFinite(deg)) return 0;
  const turns = ((deg % 360) + 360) % 360;
  if (turns < 1e-8 || 360 - turns < 1e-8) return 0;
  return (-turns * Math.PI) / 180;
}

export function disposeObject(object: THREE.Object3D): void {
  object.traverse((node) => {
    const mesh = node as THREE.Mesh;
    const feny = node as THREE.SpotLight;
    if ((feny.isSpotLight || (node as THREE.PointLight).isPointLight || (node as THREE.DirectionalLight).isDirectionalLight) && typeof feny.dispose === "function") {
      feny.dispose();
    }
    mesh.geometry?.dispose();
    const material = mesh.material as THREE.Material | THREE.Material[] | undefined;
    if (Array.isArray(material)) material.forEach((item) => item.dispose());
    else material?.dispose();
  });
}

const FODEM_SZIN: Record<FodemRetegCsoport, number> = {
  burkolat: 0xc4a574,
  felulet: 0xe7dfd2,
  teherhordo: 0x8d8f93,
  retegrad: 0xb7a48a,
};

/**
 * Rétegrend nélkül a régi lap. Rétegekkel külön testek, alulról felfelé,
 * a járófelület teteje a régi padló síkján.
 */
function addFloors(group: THREE.Group, model: BuildingModel, rooms: readonly Room[]): void {
  for (const room of rooms) {
    if (room.polygon.length < 3) continue;
    const retegek = fodemRetegekOf(model.fodemRetegek, room.id);
    if (retegek.length === 0) {
      const shape = new THREE.Shape();
      shape.moveTo(room.polygon[0].x, room.polygon[0].y);
      for (const point of room.polygon.slice(1)) shape.lineTo(point.x, point.y);
      const geometry = new THREE.ShapeGeometry(shape);
      geometry.rotateX(Math.PI / 2);
      const mesh = new THREE.Mesh(
        geometry,
        feluletAnyag(geometry, 0xe4d3ae, model, jaroFeluletEszkozId(model, room), 1, padloLerakas(model, room.id)),
      );
      mesh.position.y = 8;
      mesh.name = `padlo-${room.id}`;
      group.add(mesh);
      continue;
    }
    let top = 8;
    let jaro = true;
    for (let index = retegek.length - 1; index >= 0; index -= 1) {
      const reteg = retegek[index];
      if (!(reteg.thicknessMm > 0)) continue;
      const geometry = shapeSlab(room.polygon, reteg.thicknessMm);
      if (!geometry) continue;
      const mesh = new THREE.Mesh(
        geometry,
        feluletAnyag(
          geometry,
          FODEM_SZIN[fodemRetegCsoport(reteg.szerep)],
          model,
          reteg.eszkozId,
          1,
          jaro ? padloLerakas(model, room.id) : null,
        ),
      );
      jaro = false;
      mesh.position.y = top - reteg.thicknessMm;
      mesh.name = `padlo-${room.id}-${reteg.id}`;
      group.add(mesh);
      top -= reteg.thicknessMm;
    }
  }
}

function addWalls(group: THREE.Group, model: BuildingModel): void {
  const falak = new Map(model.walls.map((wall) => [wall.id, wall]));
  let index = 0;
  for (const piece of wallPieces(model)) {
    const savok = falRetegSavok(piece.thicknessMm, falak.get(piece.wallId)?.retegek);
    const eszkozId = falak.get(piece.wallId)?.eszkozId ?? null;
    if (savok.length === 0) {
      addFalTest(group, piece, piece.thicknessMm, 0, index, piece.discipline === "FALAZAT" ? FALAZAT_SZIN : SZARAZ_SZIN, model, eszkozId);
      index += 1;
      continue;
    }
    for (const sav of savok) {
      addFalTest(group, piece, sav.vastagsagMm, sav.eltolasMm, index, RETEG_SZIN[sav.anyag], model, eszkozId);
      index += 1;
    }
  }
}

/** Egy falsáv. Az eltolás a vastagság mentén, a középvonaltól, a helyi Z tengelyen. */
function addFalTest(
  group: THREE.Group,
  piece: { cx: number; cy: number; cz: number; lengthMm: number; heightMm: number; rotY: number; wallId: string },
  vastagsagMm: number,
  eltolasMm: number,
  index: number,
  szin: number,
  model: BuildingModel,
  eszkozId: number | null,
): void {
  if (!(vastagsagMm > 0)) return;
  const geometry = new THREE.BoxGeometry(piece.lengthMm, piece.heightMm, vastagsagMm);
  const mesh = new THREE.Mesh(geometry, feluletAnyag(geometry, szin, model, eszkozId));
  mesh.position.set(
    piece.cx + Math.sin(piece.rotY) * eltolasMm,
    piece.cy,
    piece.cz + Math.cos(piece.rotY) * eltolasMm,
  );
  mesh.rotation.y = piece.rotY;
  mesh.name = `fal-${piece.wallId}-${index}`;
  mesh.userData.wallId = piece.wallId;
  group.add(mesh);
}

function addRoofs(group: THREE.Group, model: BuildingModel, rooms: readonly Room[]): void {
  for (const roof of model.roofs ?? []) {
    if (roof.kind !== "LAPOS" && roof.kind !== "NYEREG") continue;
    const selected = roomsForRoof(rooms, roof.roomIds);
    if (selected.length === 0) continue;
    const flat = roof.kind === "LAPOS" || !(roof.pitchPermille > 0);
    if (flat) addFlatRoof(group, model, roof, selected);
    else addGableRoof(group, model, roof, selected);
  }
}

function addFlatRoof(group: THREE.Group, model: BuildingModel, roof: Roof, rooms: readonly Room[]): void {
  const base = roofBaseMm(model, rooms) + 2;
  if (roof.eaveMm > 0) {
    const rect = roofPlanRect(rooms, roof.eaveMm);
    if (!rect) return;
    const width = rect.maxX - rect.minX;
    const depth = rect.maxY - rect.minY;
    if (width < 1 || depth < 1) return;
    const geometry = new THREE.BoxGeometry(width, SLAB_MM, depth);
    const mesh = new THREE.Mesh(geometry, feluletAnyag(geometry, 0x8d5a3c, model, roof.eszkozId));
    mesh.position.set((rect.minX + rect.maxX) / 2, base + SLAB_MM / 2, (rect.minY + rect.maxY) / 2);
    mesh.name = `teto-${roof.id}`;
    group.add(mesh);
    return;
  }
  rooms.forEach((room, index) => {
    const geometry = shapeSlab(room.polygon, SLAB_MM);
    if (!geometry) return;
    geometry.translate(0, base, 0);
    const mesh = new THREE.Mesh(geometry, feluletAnyag(geometry, 0x8d5a3c, model, roof.eszkozId));
    mesh.name = index === 0 ? `teto-${roof.id}` : `teto-${roof.id}-${index}`;
    group.add(mesh);
  });
}

function addGableRoof(group: THREE.Group, model: BuildingModel, roof: Roof, rooms: readonly Room[]): void {
  const rect = roofPlanRect(rooms, roof.eaveMm);
  if (!rect) return;
  const spanX = rect.maxX - rect.minX;
  const spanZ = rect.maxY - rect.minY;
  if (spanX < 1 || spanZ < 1) return;
  const ridgeAlongX = spanX >= spanZ;
  const run = (ridgeAlongX ? spanZ : spanX) / 2;
  const rise = run * (roof.pitchPermille / 1000);
  const y0 = roofBaseMm(model, rooms) + 2;
  const geometry = gableGeometry(rect.minX, rect.maxX, rect.minY, rect.maxY, y0, y0 + rise, ridgeAlongX);
  const mesh = new THREE.Mesh(geometry, feluletAnyag(geometry, 0x8d5a3c, model, roof.eszkozId));
  mesh.name = `teto-${roof.id}`;
  group.add(mesh);
}

/**
 * Triangular prism. The ridge runs along the longer plan side.
 * Plan Y is the 3D Z axis, matching the wall boxes.
 */
function gableGeometry(
  minX: number,
  maxX: number,
  minZ: number,
  maxZ: number,
  y0: number,
  y1: number,
  ridgeAlongX: boolean,
): THREE.BufferGeometry {
  const geometry = new THREE.BufferGeometry();
  let vertices: number[];
  let indices: number[];
  if (ridgeAlongX) {
    const midZ = (minZ + maxZ) / 2;
    vertices = [
      minX, y0, minZ,
      maxX, y0, minZ,
      minX, y0, maxZ,
      maxX, y0, maxZ,
      minX, y1, midZ,
      maxX, y1, midZ,
    ];
    indices = [
      0, 5, 1, 0, 4, 5,
      2, 3, 5, 2, 5, 4,
      0, 2, 4,
      1, 5, 3,
      0, 1, 3, 0, 3, 2,
    ];
  } else {
    const midX = (minX + maxX) / 2;
    vertices = [
      minX, y0, minZ,
      maxX, y0, minZ,
      minX, y0, maxZ,
      maxX, y0, maxZ,
      midX, y1, minZ,
      midX, y1, maxZ,
    ];
    indices = [
      0, 4, 2, 2, 4, 5,
      1, 3, 5, 1, 5, 4,
      0, 1, 4,
      2, 5, 3,
      0, 2, 3, 0, 3, 1,
    ];
  }
  geometry.setAttribute("position", new THREE.Float32BufferAttribute(vertices, 3));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  return geometry;
}

/** Horizontal slab. After rotateX, the solid occupies y in [-depth, 0], then we lift it. */
function shapeSlab(polygon: readonly { x: number; y: number }[], depth: number): THREE.BufferGeometry | null {
  if (polygon.length < 3 || depth <= 0) return null;
  const shape = new THREE.Shape();
  shape.moveTo(polygon[0].x, polygon[0].y);
  for (const point of polygon.slice(1)) shape.lineTo(point.x, point.y);
  const geometry = new THREE.ExtrudeGeometry(shape, { depth, bevelEnabled: false });
  geometry.rotateX(Math.PI / 2);
  geometry.translate(0, depth, 0);
  return geometry;
}

function standardMaterial(color: number): THREE.MeshStandardMaterial {
  return new THREE.MeshStandardMaterial({
    color,
    roughness: 0.86,
    metalness: 0,
    side: THREE.DoubleSide,
  });
}

/** Kulcs nélkül a régi sík szín. A minta a geometria milliméterére ül. */
function feluletAnyag(
  geometry: THREE.BufferGeometry,
  szin: number,
  model: BuildingModel,
  eszkozId: number | null | undefined,
  mmPerEgyseg = 1,
  rajz: BurkolatRajz | null = null,
): THREE.MeshStandardMaterial {
  const sajat = anyagKepAnyag(geometry, eszkozId, true, mmPerEgyseg, rajz);
  if (sajat) return sajat;
  const kulcs = texturaEszkozre(model, eszkozId);
  if (!kulcs) return standardMaterial(szin);
  return anyagTexturaval(geometry, szin, kulcs, true, mmPerEgyseg, rajz);
}
