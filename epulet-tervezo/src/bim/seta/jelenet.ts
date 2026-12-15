/**
 * A séta háromdimenziós nézete. Ugyanaz a modell, csak ennek a helyiségnek
 * a belső fala, a nyílása, a födém teteje, a mennyezete, a bútor, a lámpa
 * és a fali szerelvény. A lámpa rúd és fej, és világít. glTF doboz nincs.
 */
import * as THREE from "three";
import { butorHalo } from "../butor/test3d/halo";
import { fodemRetegekOf } from "../fodem";
import { helyisegMezoEszkozId } from "../felulet";
import { alapMagassagMm } from "../villamos/falSzerelveny";
import { openingFitsOnWall, wallPieces, wallSegments } from "../../model/geometry";
import type { BuildingModel, ElectricalDevice, Point, Room } from "../../model/types";
import { butorJelenet, type Butor } from "../../ui/butor";
import {
  belsoKontur,
  burkolatSzin,
  falFestekSzin,
  mennyezetSzin,
  setaLathato,
  type SetaSzin,
} from "./seta";
import {
  anyagTexturaval,
  falTexturaKulcs,
  jaroFeluletEszkozId,
  texturaEszkozre,
} from "../textura/textura";

const FALAZAT_SZIN = 0xb4633a;
const SZARAZ_SZIN = 0xd5dde3;
const PADLO_VASTAGSAG_MM = 20;
const MENNYEZET_VASTAGSAG_MM = 40;

export function setaCsoport(
  model: BuildingModel,
  room: Room,
  villamos: boolean,
  szinek: readonly SetaSzin[] = [],
): THREE.Group {
  const group = new THREE.Group();
  group.name = `seta-${room.id}`;
  const lathato = setaLathato(model, room, villamos);
  const kontur = belsoKontur(model, room);
  const jaroszint = kontur.length >= 3 ? kontur : room.polygon;
  const magas = room.heightMm > 0 ? room.heightMm : 2700;

  addPadlo(group, model, room, jaroszint, szinek);
  addMennyezet(group, model, room, jaroszint, magas, szinek);
  addFalak(group, model, room, lathato.wallIds, szinek);
  addNyilasok(group, model, lathato.openingIds);
  addButorok(group, model, lathato.butorIds);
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
    anyag(geometry, burkolatSzin(model, room, szinek), true, texturaEszkozre(model, jaroFeluletEszkozId(model, room))),
  );
  mesh.position.y = -vastagsag;
  mesh.name = "seta-padlo";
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
    ),
  );
  mesh.position.y = magas;
  mesh.name = "seta-mennyezet";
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
  let index = 0;
  for (const piece of wallPieces(model)) {
    if (!kell.has(piece.wallId)) continue;
    const wall = falak.get(piece.wallId);
    const festek = wall ? falFestekSzin(model, room, wall, szinek) : null;
    const szin = festek ?? (piece.discipline === "FALAZAT" ? FALAZAT_SZIN : SZARAZ_SZIN);
    const kulcs = wall ? falTexturaKulcs(model, room, wall) : null;
    if (!(piece.thicknessMm > 0)) continue;
    const geometry = new THREE.BoxGeometry(piece.lengthMm, piece.heightMm, piece.thicknessMm);
    const mesh = new THREE.Mesh(geometry, anyag(geometry, szin, false, kulcs));
    mesh.position.set(piece.cx, piece.cy, piece.cz);
    mesh.rotation.y = piece.rotY;
    mesh.name = `seta-fal-${piece.wallId}-${index}`;
    mesh.userData.wallId = piece.wallId;
    group.add(mesh);
    index += 1;
  }
}

function addNyilasok(group: THREE.Group, model: BuildingModel, openingIds: readonly string[]): void {
  const kell = new Set(openingIds);
  for (const opening of model.openings) {
    if (!kell.has(opening.id)) continue;
    const wall = model.walls.find((item) => item.id === opening.wallId);
    if (!wall || !openingFitsOnWall(model, wall, opening)) continue;
    const start = opening.offsetMm;
    const end = opening.offsetMm + opening.widthMm;
    const sill = Math.max(0, opening.sillMm);
    const head = sill + opening.heightMm;
    const height = head - sill;
    if (!(height > 0.5)) continue;
    let part = 0;
    for (const segment of wallSegments(model, wall)) {
      const localStart = Math.max(start, segment.startMm);
      const localEnd = Math.min(end, segment.startMm + segment.lengthMm);
      const length = localEnd - localStart;
      if (length <= 0.5) continue;
      const mid = (localStart + localEnd) / 2 - segment.startMm;
      const t = mid / segment.lengthMm;
      const dx = segment.bx - segment.ax;
      const dz = segment.by - segment.ay;
      const thickness = Math.max(24, wall.thicknessMm - 40);
      const geometry = new THREE.BoxGeometry(length, height, thickness);
      const mesh = new THREE.Mesh(
        geometry,
        anyag(geometry, opening.kind === "AJTO" ? 0x6a4b38 : 0xb9c8c2, false, texturaEszkozre(model, opening.eszkozId)),
      );
      mesh.position.set(segment.ax + dx * t, (sill + head) / 2, segment.ay + dz * t);
      mesh.rotation.y = -Math.atan2(dz, dx);
      mesh.name = part === 0 ? `seta-nyilas-${opening.id}` : `seta-nyilas-${opening.id}-${part}`;
      group.add(mesh);
      part += 1;
    }
  }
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
    );
    mesh.scale.setScalar(hely.scale);
    mesh.position.set(hely.position[0], hely.position[1], hely.position[2]);
    mesh.rotation.y = hely.rotationY;
    mesh.name = `seta-butor-${butor.id}`;
    if (butor.kind === "LAMPATEST") mesh.userData.alak = "rud-fej";
    group.add(mesh);
    if (butor.kind === "LAMPATEST") {
      group.add(feny(butor.id, butor.x, butor.heightMm * 0.82, butor.y));
    }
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
  const mesh = haloMesh(halo.positions, halo.indices, 0xf0d36a, true, texturaEszkozre(model, device.eszkozId), 1000);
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
  group.add(mesh);
  group.add(feny(device.id, mesh.position.x, mount - 80, mesh.position.z));
}

function addLemez(group: THREE.Group, model: BuildingModel, device: ElectricalDevice, mount: number): void {
  const szekreny = device.kind === "SZEKRENY";
  const span = szekreny ? 360 : 80;
  const tall = szekreny ? 500 : 80;
  const deep = szekreny ? 70 : 14;
  const geometry = new THREE.BoxGeometry(span, tall, deep);
  const mesh = new THREE.Mesh(
    geometry,
    anyag(geometry, szekreny ? 0x4a463f : 0x2b2926, false, texturaEszkozre(model, device.eszkozId)),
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

function feny(id: string, x: number, y: number, z: number): THREE.PointLight {
  const light = new THREE.PointLight(0xfff1c7, 4, 8000, 2);
  light.position.set(x, y, z);
  light.name = `seta-feny-${id}`;
  return light;
}

function haloMesh(
  positions: number[],
  indices: number[],
  color: number,
  vilagit: boolean,
  kulcs: string | null,
  mmPerEgyseg: number,
): THREE.Mesh {
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute("position", new THREE.Float32BufferAttribute(positions, 3));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  const material = anyag(geometry, color, false, kulcs, mmPerEgyseg);
  if (vilagit) {
    material.emissive = new THREE.Color(color);
    material.emissiveIntensity = 0.7;
  }
  return new THREE.Mesh(geometry, material);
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
): THREE.MeshStandardMaterial {
  return anyagTexturaval(geometry, color, kulcs, ketOldal, mmPerEgyseg);
}
