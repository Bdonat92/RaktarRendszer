/**
 * A séta háromdimenziós nézete. Ugyanaz a modell, csak ennek a helyiségnek
 * a belső fala, a nyílása, a födém teteje, a mennyezete, a bútor, a lámpa
 * és a fali szerelvény. A lámpa rúd és fej, és világít. glTF doboz nincs.
 */
import * as THREE from "three";
import { butorHalo } from "../butor/test3d/halo";
import { fodemRetegekOf } from "../fodem";
import { helyisegMezoEszkozId, padloLerakas } from "../felulet";
import { falRetegSavok } from "../retegrad";
import { alapMagassagMm } from "../villamos/falSzerelveny";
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
} from "../nyilas/spaletta";
import { openingFitsOnWall, pointInPolygon, wallPieces, wallSegments } from "../../model/geometry";
import type { BuildingModel, ElectricalDevice, Point, Room } from "../../model/types";
import { butorJelenet, type Butor } from "../../ui/butor";
import { RETEG_SZIN, addGepeszetTestek } from "../../ui/buildingScene";
import {
  belsoKontur,
  burkolatSzin,
  falFestekSzin,
  mennyezetSzin,
  setaLathato,
  type SetaSzin,
} from "./seta";
import { anyagKepAnyag } from "../textura/anyagKep";
import {
  anyagTexturaval,
  falAnyagEszkozId,
  falTexturaKulcs,
  jaroFeluletEszkozId,
  texturaEszkozre,
  type BurkolatRajz,
} from "../textura/textura";
import { ajtoSzarnyHely, type SzarnyHely } from "./szarny";
import { lampaFejLocalisMm, setaAlapfeny, setaEgfeny, setaSpot } from "./feny";

const FALAZAT_SZIN = 0xb4633a;
const SZARAZ_SZIN = 0xd5dde3;
const PADLO_VASTAGSAG_MM = 20;
const MENNYEZET_VASTAGSAG_MM = 40;
/** Festett fa, ha a nyílászáró eszközének nincs mintája. */
const SZARNY_SZIN = 0x8a6a45;

export function setaCsoport(
  model: BuildingModel,
  room: Room,
  villamos: boolean,
  szinek: readonly SetaSzin[] = [],
  katalogus?: readonly TokEszkoz[],
  nyitottSzarnyak?: ReadonlySet<string>,
): THREE.Group {
  const group = new THREE.Group();
  group.name = `seta-${room.id}`;
  group.add(setaAlapfeny());
  group.add(setaEgfeny());
  const lathato = setaLathato(model, room, villamos);
  const kontur = belsoKontur(model, room);
  const jaroszint = kontur.length >= 3 ? kontur : room.polygon;
  const magas = room.heightMm > 0 ? room.heightMm : 2700;

  addPadlo(group, model, room, jaroszint, szinek);
  addMennyezet(group, model, room, jaroszint, magas, szinek);
  addFalak(group, model, room, lathato.wallIds, szinek);
  addNyilasok(group, model, room, lathato.openingIds, katalogus, nyitottSzarnyak);
  addButorok(group, model, lathato.butorIds);
  addGepeszetTestek(group, model, gepeszetAHelyisegben(model, room));
  addSzerelvenyek(group, model, lathato.szerelvenyIds, magas);
  if (villamos) addKotesek(group, model, lathato.kotesIds);
  return group;
}

function addPadlo(
  group: THREE.Group,
  model: BuildingModel,
  room: Room,
  kontur: readonly Point[],
  szinek: readonly SetaSzin[],
): void {
  const retegek = fodemRetegekOf(model.fodemRetegek, room.id);
  const teteje = [...retegek].reverse().find((reteg) => reteg.thicknessMm > 0);
  const vastagsag = teteje?.thicknessMm ?? PADLO_VASTAGSAG_MM;
  const geometry = lap(kontur, vastagsag);
  if (!geometry) return;
  const mesh = new THREE.Mesh(
    geometry,
    anyag(
      geometry,
      burkolatSzin(model, room, szinek),
      true,
      texturaEszkozre(model, jaroFeluletEszkozId(model, room)),
      1,
      jaroFeluletEszkozId(model, room),
      padloLerakas(model, room.id),
    ),
  );
  mesh.position.y = -vastagsag;
  mesh.name = "seta-padlo";
  arnyek(mesh, false, true);
  group.add(mesh);
}

function addMennyezet(
  group: THREE.Group,
  model: BuildingModel,
  room: Room,
  kontur: readonly Point[],
  magas: number,
  szinek: readonly SetaSzin[],
): void {
  const geometry = lap(kontur, MENNYEZET_VASTAGSAG_MM);
  if (!geometry) return;
  const mesh = new THREE.Mesh(
    geometry,
    anyag(
      geometry,
      mennyezetSzin(model, room, szinek),
      true,
      texturaEszkozre(model, helyisegMezoEszkozId(model, room.id, "MENNYEZETFESTEK")),
      1,
      helyisegMezoEszkozId(model, room.id, "MENNYEZETFESTEK"),
    ),
  );
  mesh.position.y = magas;
  mesh.name = "seta-mennyezet";
  arnyek(mesh, false, true);
  group.add(mesh);
}

function addFalak(
  group: THREE.Group,
  model: BuildingModel,
  room: Room,
  wallIds: readonly string[],
  szinek: readonly SetaSzin[],
): void {
  const falak = new Map(model.walls.map((wall) => [wall.id, wall]));
  const kell = new Set(wallIds);
  const kozep = sokszogKozep(room.polygon);
  let index = 0;
  for (const piece of wallPieces(model)) {
    if (!kell.has(piece.wallId)) continue;
    const wall = falak.get(piece.wallId);
    if (!(piece.thicknessMm > 0)) continue;
    const festek = wall ? falFestekSzin(model, room, wall, szinek) : null;
    const szin = festek ?? (piece.discipline === "FALAZAT" ? FALAZAT_SZIN : SZARAZ_SZIN);
    const kulcs = wall ? falTexturaKulcs(model, room, wall) : null;
    const falAnyagId = wall ? falAnyagEszkozId(model, room, wall) : null;
    const savok = wall ? falRetegSavok(piece.thicknessMm, wall.retegek) : [];
    if (savok.length === 0) {
      addFalDoboz(group, piece, piece.thicknessMm, 0, index, szin, kulcs, falAnyagId);
      index += 1;
      continue;
    }
    const belsoPlusz = belsoAPozitivZ(piece, kozep);
    savok.forEach((sav, savIndex) => {
      const belsoLap = belsoPlusz ? savIndex === savok.length - 1 : savIndex === 0;
      const lapSzin = belsoLap && festek != null ? festek : RETEG_SZIN[sav.anyag];
      const lapKulcs = belsoLap ? kulcs : texturaEszkozre(model, wall?.eszkozId);
      const lapAnyagId = belsoLap ? falAnyagId : (wall?.eszkozId ?? null);
      addFalDoboz(group, piece, sav.vastagsagMm, sav.eltolasMm, index, lapSzin, lapKulcs, lapAnyagId);
      index += 1;
    });
  }
}

/** Egy falsáv. Rétegrend nélkül a teljes vastagság, eltolás 0. */
function addFalDoboz(
  group: THREE.Group,
  piece: { cx: number; cy: number; cz: number; lengthMm: number; heightMm: number; rotY: number; wallId: string },
  vastagsagMm: number,
  eltolasMm: number,
  index: number,
  szin: number,
  kulcs: string | null,
  eszkozId: number | null,
): void {
  if (!(vastagsagMm > 0)) return;
  const geometry = new THREE.BoxGeometry(piece.lengthMm, piece.heightMm, vastagsagMm);
  const mesh = new THREE.Mesh(geometry, anyag(geometry, szin, false, kulcs, 1, eszkozId));
  mesh.position.set(
    piece.cx + Math.sin(piece.rotY) * eltolasMm,
    piece.cy,
    piece.cz + Math.cos(piece.rotY) * eltolasMm,
  );
  mesh.rotation.y = piece.rotY;
  mesh.name = `seta-fal-${piece.wallId}-${index}`;
  mesh.userData.wallId = piece.wallId;
  arnyek(mesh, true, true);
  const falAnyag = mesh.material as THREE.MeshStandardMaterial;
  falAnyag.shadowSide = THREE.FrontSide;
  group.add(mesh);
}

/** Igaz, ha a helyiség a fal helyi +Z oldala felé esik. Ott van a rétegrend utolsó sávja. */
function belsoAPozitivZ(
  piece: { cx: number; cz: number; rotY: number },
  kozep: { x: number; y: number } | null,
): boolean {
  if (!kozep) return true;
  const dx = kozep.x - piece.cx;
  const dy = kozep.y - piece.cz;
  return dx * Math.sin(piece.rotY) + dy * Math.cos(piece.rotY) >= 0;
}

/**
 * A tok a helyiség felőli spalettában ül. A kivágás a teljes falvastagság,
 * az oldala sötét, hogy a mélység a halk alapfénynél látszódjon.
 * Az ajtószárny a tok síkjából a pánt körül nyílik. Az ablaknak nincs szárnya.
 */
function addNyilasok(
  group: THREE.Group,
  model: BuildingModel,
  room: Room,
  openingIds: readonly string[],
  katalogus?: readonly TokEszkoz[],
  nyitottSzarnyak?: ReadonlySet<string>,
): void {
  const kell = new Set(openingIds);
  const kozep = sokszogKozep(room.polygon);
  for (const opening of model.openings) {
    if (!kell.has(opening.id)) continue;
    const wall = model.walls.find((item) => item.id === opening.wallId);
    if (!wall || !openingFitsOnWall(model, wall, opening)) continue;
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
          ? setaKivagasMesh(test.szelesMm, test.magasMm, test.melyMm)
          : new THREE.BoxGeometry(test.szelesMm, test.magasMm, test.melyMm);
        const mesh = new THREE.Mesh(
          geometry,
          kivagas
            ? setaKivagasAnyag()
            : anyag(geometry, opening.kind === "AJTO" ? 0x6a4b38 : 0xb9c8c2, false, texturaEszkozre(model, opening.eszkozId), 1, opening.eszkozId),
        );
        mesh.position.set(test.x, test.y, test.z);
        mesh.rotation.y = test.rotY;
        const sorszam = kivagas ? kivagasDb : tokDb;
        const elotag = kivagas ? "seta-kivagas" : "seta-nyilas";
        mesh.name = sorszam === 0 ? `${elotag}-${opening.id}` : `${elotag}-${opening.id}-${sorszam}`;
        mesh.userData.szerep = test.szerep;
        mesh.userData.kind = opening.kind;
        mesh.userData.openingId = opening.id;
        mesh.userData.melysegMm = test.melyMm;
        arnyek(mesh, true, true);
        const nyilasAnyag = mesh.material as THREE.MeshStandardMaterial;
        nyilasAnyag.shadowSide = kivagas ? THREE.DoubleSide : THREE.FrontSide;
        if (kivagas) kivagasDb += 1;
        else {
          if (opening.kind === "AJTO" && tokDb === 0) {
            group.add(ajtoSzarny(
              model,
              opening.id,
              opening.eszkozId,
              test,
              irany,
              nyitottSzarnyak?.has(opening.id) === true,
            ));
          }
          tokDb += 1;
        }
        group.add(mesh);
      }
    }
  }
}

/**
 * A szárny a pánt csoportjában ül. Zárva a tok helyiség felőli síkján,
 * nyitva a csoport 90°-kal a helyiség felé fordul. A minta az eszközé,
 * kulcs nélkül festett fa: a lap szélessége mentén ismétlődik.
 */
function ajtoSzarny(
  model: BuildingModel,
  openingId: string,
  eszkozId: number | null,
  tok: { x: number; y: number; z: number; rotY: number; szelesMm: number; magasMm: number; melyMm: number },
  irany: 1 | -1,
  nyitva: boolean,
): THREE.Group {
  const hely: SzarnyHely = ajtoSzarnyHely(tok, irany, nyitva);
  const pivot = new THREE.Group();
  pivot.name = `seta-szarny-${openingId}`;
  pivot.position.set(hely.pantX, hely.pantY, hely.pantZ);
  pivot.rotation.y = hely.rotY;
  pivot.userData.szerep = "szarny";
  pivot.userData.kind = "AJTO";
  pivot.userData.openingId = openingId;
  pivot.userData.nyitva = nyitva;
  pivot.userData.szogY = hely.szogY;

  const geometry = new THREE.BoxGeometry(hely.szelesMm, hely.magasMm, hely.vastagsagMm);
  const kulcs = texturaEszkozre(model, eszkozId) ?? "fa";
  const material = anyag(geometry, SZARNY_SZIN, false, kulcs, 1, eszkozId);
  material.polygonOffset = true;
  material.polygonOffsetFactor = -2;
  material.polygonOffsetUnits = -2;
  const mesh = new THREE.Mesh(geometry, material);
  mesh.position.set(hely.lapX, 0, hely.lapZ);
  mesh.name = `seta-szarny-lap-${openingId}`;
  mesh.userData.szerep = "szarny";
  mesh.userData.kind = "AJTO";
  mesh.userData.openingId = openingId;
  mesh.userData.vastagsagMm = hely.vastagsagMm;
  arnyek(mesh, true, true);
  pivot.add(mesh);
  return pivot;
}

function setaKivagasMesh(szelesMm: number, magasMm: number, falMm: number): THREE.BufferGeometry {
  const adat = kivagasGeometria(szelesMm, magasMm, falMm);
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute("position", new THREE.Float32BufferAttribute(adat.positions, 3));
  geometry.setAttribute("normal", new THREE.Float32BufferAttribute(adat.normals, 3));
  geometry.setIndex(adat.indices);
  return geometry;
}

function setaKivagasAnyag(): THREE.MeshStandardMaterial {
  return new THREE.MeshStandardMaterial({
    color: KIVAGAS_SZIN,
    roughness: 1,
    metalness: 0,
    side: THREE.DoubleSide,
  });
}

function gepeszetAHelyisegben(model: BuildingModel, room: Room): Set<string> {
  const ids = new Set<string>();
  for (const item of model.szerelvenyek ?? []) {
    const falon = item.wallId != null && room.wallIds.includes(item.wallId);
    if (falon || pointInPolygon(item.x, item.y, room.polygon)) ids.add(item.id);
  }
  return ids;
}

function addButorok(group: THREE.Group, model: BuildingModel, ids: readonly string[]): void {
  const kell = new Set(ids);
  for (const butor of model.butorok ?? []) {
    if (!kell.has(butor.id)) continue;
    const hely = butorJelenet(butor);
    if (hely.indices.length === 0 || hely.positions.length === 0) continue;
    const mesh = haloMesh(
      hely.positions,
      hely.indices,
      butorSzin(butor),
      butor.kind === "LAMPATEST",
      texturaEszkozre(model, butor.eszkozId),
      1000,
      butor.eszkozId,
    );
    mesh.scale.setScalar(hely.scale);
    mesh.position.set(hely.position[0], hely.position[1], hely.position[2]);
    mesh.rotation.y = hely.rotationY;
    mesh.name = `seta-butor-${butor.id}`;
    if (butor.kind === "LAMPATEST") {
      mesh.userData.alak = "rud-fej";
      arnyek(mesh, false, true);
      const sav = lampaFejLocalisMm(butor.heightMm);
      const lampa = setaSpot({
        id: butor.id,
        x: butor.x,
        y: sav.fejKozep,
        z: butor.y,
        iranyX: 0,
        iranyY: -1,
        iranyZ: 0,
        fajta: "test",
      });
      group.add(lampa.feny);
      group.add(lampa.cel);
    } else {
      arnyek(mesh, true, true);
    }
    group.add(mesh);
  }
}

function addSzerelvenyek(
  group: THREE.Group,
  model: BuildingModel,
  ids: readonly string[],
  magas: number,
): void {
  const kell = new Set(ids);
  for (const device of model.electrical) {
    if (!kell.has(device.id)) continue;
    const mount = szerelvenyY(device, magas);
    if (device.kind === "LAMPA") addLampa(group, model, device, mount);
    else addLemez(group, model, device, mount);
  }
}

function addLampa(group: THREE.Group, model: BuildingModel, device: ElectricalDevice, mount: number): void {
  const rod = device.ceiling ? 420 : 360;
  const halo = butorHalo("lampa", 180, 180, rod);
  if (halo.indices.length === 0 || halo.positions.length === 0) return;
  const mesh = haloMesh(halo.positions, halo.indices, 0xf0d36a, true, texturaEszkozre(model, device.eszkozId), 1000, device.eszkozId);
  mesh.scale.setScalar(1000);
  const irany = falIrany(model, device);
  const eltolas = irany ? 40 : 0;
  mesh.position.set(
    device.x + (irany?.nx ?? 0) * eltolas,
    mount - rod,
    device.y + (irany?.ny ?? 0) * eltolas,
  );
  mesh.name = `seta-szerelveny-${device.id}`;
  mesh.userData.alak = "rud-fej";
  arnyek(mesh, false, true);
  group.add(mesh);
  const sav = lampaFejLocalisMm(rod);
  const nx = irany?.nx ?? 0;
  const nz = irany?.ny ?? 0;
  const lampa = setaSpot({
    id: device.id,
    x: mesh.position.x,
    y: mount - rod + sav.fejKozep,
    z: mesh.position.z,
    iranyX: device.ceiling || !irany ? 0 : nx,
    iranyY: device.ceiling || !irany ? -1 : 0,
    iranyZ: device.ceiling || !irany ? 0 : nz,
    fajta: device.ceiling ? "mennyezet" : "fal",
  });
  group.add(lampa.feny);
  group.add(lampa.cel);
}

function addLemez(group: THREE.Group, model: BuildingModel, device: ElectricalDevice, mount: number): void {
  const szekreny = device.kind === "SZEKRENY";
  const span = szekreny ? 360 : 80;
  const tall = szekreny ? 500 : 80;
  const deep = szekreny ? 70 : 14;
  const geometry = new THREE.BoxGeometry(span, tall, deep);
  const mesh = new THREE.Mesh(
    geometry,
    anyag(geometry, szekreny ? 0x4a463f : 0x2b2926, false, texturaEszkozre(model, device.eszkozId), 1, device.eszkozId),
  );
  const irany = falIrany(model, device);
  if (irany) mesh.rotation.y = -Math.atan2(irany.dy, irany.dx);
  const eltolas = irany ? deep / 2 : 0;
  mesh.position.set(
    device.x + (irany?.nx ?? 0) * eltolas,
    mount,
    device.y + (irany?.ny ?? 0) * eltolas,
  );
  mesh.name = `seta-szerelveny-${device.id}`;
  arnyek(mesh, true, true);
  group.add(mesh);
}

function addKotesek(group: THREE.Group, model: BuildingModel, ids: readonly string[]): void {
  const kell = new Set(ids);
  for (const kotes of model.kotesek ?? []) {
    if (!kell.has(kotes.id)) continue;
    const a = model.electrical.find((device) => device.id === kotes.kapcsoloId);
    const b = model.electrical.find((device) => device.id === kotes.lampaId);
    if (!a || !b) continue;
    const ay = typeof a.mountMm === "number" && Number.isFinite(a.mountMm) ? a.mountMm : alapMagassagMm(a.kind);
    const by = typeof b.mountMm === "number" && Number.isFinite(b.mountMm) ? b.mountMm : alapMagassagMm(b.kind);
    const points = [new THREE.Vector3(a.x, ay, a.y), new THREE.Vector3(b.x, by, b.y)];
    const geometry = new THREE.BufferGeometry().setFromPoints(points);
    const line = new THREE.Line(geometry, new THREE.LineBasicMaterial({ color: 0xd0892a }));
    line.name = `seta-kotes-${kotes.id}`;
    group.add(line);
  }
}

function haloMesh(
  positions: number[],
  indices: number[],
  color: number,
  vilagit: boolean,
  kulcs: string | null,
  mmPerEgyseg: number,
  eszkozId: number | null,
): THREE.Mesh {
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute("position", new THREE.Float32BufferAttribute(positions, 3));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  const material = anyag(geometry, color, false, kulcs, mmPerEgyseg, eszkozId);
  if (vilagit) {
    material.emissive = new THREE.Color(0x000000);
    material.emissiveIntensity = 0;
    const db = geometry.getAttribute("position").count;
    if (db >= 16) {
      const szinek = new Float32Array(db * 3);
      const fejTol = db - 8;
      for (let i = 0; i < db; i += 1) {
        const ertek = i < fejTol ? 0.16 : 1;
        szinek[i * 3] = ertek;
        szinek[i * 3 + 1] = ertek;
        szinek[i * 3 + 2] = ertek;
      }
      geometry.setAttribute("color", new THREE.BufferAttribute(szinek, 3));
      material.vertexColors = true;
    }
  }
  const mesh = new THREE.Mesh(geometry, material);
  if (vilagit) mesh.userData.rudFeny = false;
  return mesh;
}

function arnyek(mesh: THREE.Object3D, vet: boolean, kap: boolean): void {
  mesh.castShadow = vet;
  mesh.receiveShadow = kap;
}

function szerelvenyY(device: ElectricalDevice, magas: number): number {
  if (device.ceiling) {
    return typeof device.mountMm === "number" && Number.isFinite(device.mountMm) ? device.mountMm : magas;
  }
  if (typeof device.mountMm === "number" && Number.isFinite(device.mountMm)) return device.mountMm;
  return alapMagassagMm(device.kind);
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

function butorSzin(butor: Butor): number {
  switch (butor.kind) {
    case "AGY":
      return 0xc4b09a;
    case "KANAPE":
      return 0x8d7358;
    case "SZEKRENY":
      return 0xd8d2c8;
    case "LAMPATEST":
      return 0xf0d36a;
    case "ASZTAL":
      return 0x8a6a45;
    case "SZEK":
      return 0x6a4b38;
    case "KAD":
    case "SAROKKAD":
    case "KEZMOSO":
    case "DUPLAKEZMOSO":
      return 0xf4f7fb;
    case "FALIWC":
    case "ALLOWC":
      return 0xf7f9fc;
    case "ZUHANYZO":
      return 0xd5e4ee;
    case "FURDOBUTOR":
      return 0xd8d2c8;
    case "CSAP":
      return 0xc5ccd1;
    case "ALSOSZEKRENY":
      return 0xd8d2c8;
    case "FELSOSZEKRENY":
      return 0xe4ddd2;
    case "KAMRASZEKRENY":
      return 0xcfc6b8;
    case "MUNKALAP":
      return 0xb9a48a;
    case "MOSOGATO":
      return 0xd5dde3;
    case "TUZHELY":
      return 0x4a4f55;
    case "SUTO":
      return 0x3f444a;
    case "HUTO":
      return 0xe8eef2;
    case "MOSOGATOGEP":
      return 0xd0d5d8;
    case "PARAELSZIVO":
      return 0xc5ccd1;
    default: {
      const unknown: never = butor.kind;
      return unknown;
    }
  }
}

/** A lap teteje a geometria y = vastagság síkja. A hívó a tetejét a padlóra vagy a belmagasságra teszi. */
function lap(polygon: readonly Point[], vastagsag: number): THREE.BufferGeometry | null {
  if (polygon.length < 3 || !(vastagsag > 0)) return null;
  const shape = new THREE.Shape();
  shape.moveTo(polygon[0].x, polygon[0].y);
  for (const point of polygon.slice(1)) shape.lineTo(point.x, point.y);
  const geometry = new THREE.ExtrudeGeometry(shape, { depth: vastagsag, bevelEnabled: false });
  geometry.rotateX(Math.PI / 2);
  geometry.translate(0, vastagsag, 0);
  return geometry;
}

function anyag(
  geometry: THREE.BufferGeometry,
  color: number,
  ketOldal: boolean,
  kulcs: unknown,
  mmPerEgyseg = 1,
  eszkozId: number | null = null,
  rajz: BurkolatRajz | null = null,
): THREE.MeshStandardMaterial {
  return anyagKepAnyag(geometry, eszkozId, ketOldal, mmPerEgyseg, rajz)
    ?? anyagTexturaval(geometry, color, kulcs, ketOldal, mmPerEgyseg, rajz);
}
