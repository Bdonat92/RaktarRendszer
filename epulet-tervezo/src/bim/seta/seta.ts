/**
 * Virtuális séta egy helyiségben. Nézet: nem második modell, nem mennyiség,
 * nem történeti lépés. A kamera a helyiség padlójától 1600 mm-re néz,
 * és a fal belső síkjánál megáll.
 */
import { helyisegMezoEszkozId } from "../felulet";
import { rajzszinSzam } from "../../model/eszkoz";
import { pointInPolygon, signedAreaMm2, wallSegments } from "../../model/geometry";
import type { BuildingModel, ElectricalDevice, Point, Room, Wall } from "../../model/types";

export { rajzszinSzam };

/** Szemmagasság a helyiség padlójától. A földszint padlója 0. */
export const SZEM_MAGASSAG_MM = 1600;

/** Ennyivel a belső sík elé áll meg a kamera, hogy a pont a kontúron belül maradjon. */
export const FALNAL_MM = 1;

export const SETA_STATUSZ = "Dupla kattintás: séta";

/** Nyugodt alapszín, ha a katalógus nem ad rajzszínt. Nem Java-seed. */
export const NYUGODT_ALAP = {
  FESTES: 0xe7dfd2,
  BURKOLAS: 0xc4a574,
} as const;

export interface SetaKamera {
  roomId: string;
  x: number;
  y: number;
  /** A helyiség padlója, mm. Földszinten 0. */
  padloMm: number;
  /** Abszolút szemmagasság: padló + 1600 mm. */
  szemMm: number;
  yaw: number;
  pitch: number;
}

export interface SetaAllapot {
  seta: SetaKamera | null;
  tool: string;
}

export interface SetaSzin {
  id: number;
  rajzszine?: number | null;
}

export interface SetaLathato {
  wallIds: string[];
  openingIds: string[];
  butorIds: string[];
  szerelvenyIds: string[];
  lampaIds: string[];
  kotesIds: string[];
  padlo: true;
  mennyezet: true;
  /** A glTF doboz nincs a sétán. */
  gltf: false;
}

const PITCH_MAX = Math.PI / 2 - 0.08;

export interface SetaKameraAllas {
  x: number;
  y: number;
  z: number;
  celX: number;
  celY: number;
  celZ: number;
}

/** A séta kamerájának a helye. A kép mentése ugyanezt a pillanatot rajzolja. */
export function setaKameraAllas(kamera: SetaKamera): SetaKameraAllas {
  const szem = kamera.szemMm - kamera.padloMm;
  const cp = Math.cos(kamera.pitch);
  return {
    x: kamera.x,
    y: szem,
    z: kamera.y,
    celX: kamera.x + Math.sin(kamera.yaw) * cp,
    celY: szem + Math.sin(kamera.pitch),
    celZ: kamera.y + Math.cos(kamera.yaw) * cp,
  };
}

/**
 * Kijelölés eszközben a helyiségbe lépés. Más eszköz nullát ad, sétát nem indít.
 * A szem a padló fölött 1600 mm. A modell nem változik.
 */
export function setaBelepes(
  tool: string,
  model: BuildingModel,
  room: Room | null,
  pont: Point | null,
  padloMm: number,
): SetaKamera | null {
  if (tool !== "kijeloles" || !room || room.polygon.length < 3) return null;
  const padlo = Number.isFinite(padloMm) ? padloMm : 0;
  const kontur = belsoKontur(model, room);
  const kezdo = kezdoPont(kontur, room, pont);
  return {
    roomId: room.id,
    x: kezdo.x,
    y: kezdo.y,
    padloMm: padlo,
    szemMm: padlo + SZEM_MAGASSAG_MM,
    yaw: 0,
    pitch: 0,
  };
}

/** Dupla kattintás. Fal és minden más eszköz ugyanaz az állapot marad. */
export function setaDupla(
  allapot: SetaAllapot,
  model: BuildingModel,
  room: Room | null,
  pont: Point | null,
  padloMm: number,
): SetaAllapot {
  const kamera = setaBelepes(allapot.tool, model, room, pont, padloMm);
  if (!kamera) return allapot;
  return { ...allapot, seta: kamera };
}

/**
 * Escape a sétát zárja. A terv, az eszköz és a félbehagyott gumivonal megmarad.
 * Séta nélkül ugyanaz az objektum jön vissza.
 */
export function setaVissza<T extends SetaAllapot>(allapot: T): T {
  if (!allapot.seta) return allapot;
  return { ...allapot, seta: null };
}

/**
 * A lapra lépés becsukja a szárnyat. A szög a séta nézete: a mennyiség
 * és a történet nem kap belőle lépést. Séta és nyitott szárny nélkül ugyanaz az objektum.
 */
export function setaElhagy<T extends SetaAllapot & { nyitottSzarnyak?: ReadonlySet<string> }>(allapot: T): T {
  const vissza = setaVissza(allapot);
  const voltSzarny = (allapot.nyitottSzarnyak?.size ?? 0) > 0;
  if (vissza === allapot && !voltSzarny) return allapot;
  return { ...vissza, nyitottSzarnyak: new Set<string>() };
}

/**
 * Az Escape a sétából a lapra lép. A teljes képernyő ettől nem kapcsol ki,
 * és a terv nem zárul. Séta nélkül a teljes képernyő a régi úton megy tovább.
 */
export function setaEscape(setaAktiv: boolean, teljesKepernyo: boolean): "lap" | "kepernyo" | "tovabb" {
  if (setaAktiv) return "lap";
  if (teljesKepernyo) return "kepernyo";
  return "tovabb";
}

/** A séta nem történeti lépés: a kapott történet változatlan. */
export function setaNemLepes<T>(tortenet: T): T {
  return tortenet;
}

/**
 * Az Escape sorrendje. Séta közben a séta zárul, a gumivonal nem.
 * Séta nélkül a gumivonal a régi úton megy tovább.
 */
export function escapeCel(setaAktiv: boolean, gumiAktiv: boolean): "seta" | "gumi" | "tovabb" {
  if (setaAktiv) return "seta";
  if (gumiAktiv) return "gumi";
  return "tovabb";
}

/** Egér: yaw és pitch. A pitch nem fordul át. */
export function setaNez(kamera: SetaKamera, dYaw: number, dPitch: number): SetaKamera {
  let pitch = kamera.pitch + dPitch;
  if (pitch > PITCH_MAX) pitch = PITCH_MAX;
  if (pitch < -PITCH_MAX) pitch = -PITCH_MAX;
  return { ...kamera, yaw: kamera.yaw + dYaw, pitch };
}

/**
 * Egy lépés. Előbb a terv x, aztán az y, így a fal mellett el lehet siklani.
 * A falon túli pont a belső síknál megáll.
 */
export function setaLepes(kamera: SetaKamera, dx: number, dy: number, kontur: readonly Point[]): SetaKamera {
  if (!Number.isFinite(dx) || !Number.isFinite(dy)) return kamera;
  const xUtan = setaAllj(kontur, { x: kamera.x, y: kamera.y }, { x: kamera.x + dx, y: kamera.y });
  const cel = setaAllj(kontur, xUtan, { x: xUtan.x, y: xUtan.y + dy });
  if (cel.x === kamera.x && cel.y === kamera.y) return kamera;
  return { ...kamera, x: cel.x, y: cel.y };
}

/** A cél, ha belül van. Különben az első belső sík, egy milliméterrel előtte. */
export function setaAllj(kontur: readonly Point[], innen: Point, cel: Point): Point {
  if (kontur.length < 3) return { x: innen.x, y: innen.y };
  if (!Number.isFinite(cel.x) || !Number.isFinite(cel.y)) return { x: innen.x, y: innen.y };
  if (pointInPolygon(cel.x, cel.y, kontur)) return { x: cel.x, y: cel.y };
  let bestT = Number.POSITIVE_INFINITY;
  for (let i = 0; i < kontur.length; i++) {
    const a = kontur[i];
    const b = kontur[(i + 1) % kontur.length];
    const t = szakaszMetszet(innen, cel, a, b);
    if (t != null && t < bestT) bestT = t;
  }
  if (!Number.isFinite(bestT)) return { x: innen.x, y: innen.y };
  const dx = cel.x - innen.x;
  const dy = cel.y - innen.y;
  const len = Math.hypot(dx, dy);
  if (!(len > 1e-6)) return { x: innen.x, y: innen.y };
  const marad = Math.max(0, bestT * len - FALNAL_MM);
  const x = innen.x + (dx / len) * marad;
  const y = innen.y + (dy / len) * marad;
  if (pointInPolygon(x, y, kontur)) return { x, y };
  return { x: innen.x, y: innen.y };
}

/**
 * A helyiség belső kontúrja: a középvonal fél falvastagsággal befelé.
 * A járófelület és a falnál megállás ezt a síkot használja.
 */
export function belsoKontur(model: BuildingModel, room: Room): Point[] {
  const polygon = room.polygon;
  if (polygon.length < 3) return [];
  const ccw = signedAreaMm2(polygon) > 0;
  const vonalak = polygon.map((a, index) => {
    const b = polygon[(index + 1) % polygon.length];
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    const length = Math.hypot(dx, dy);
    if (!(length > 1e-6)) return null;
    const wall = falAzElhez(model, room, a, b);
    const half = wall && Number.isFinite(wall.thicknessMm) && wall.thicknessMm > 0 ? wall.thicknessMm / 2 : 0;
    const nx = (ccw ? -dy : dy) / length;
    const ny = (ccw ? dx : -dx) / length;
    return { x: a.x + nx * half, y: a.y + ny * half, dx, dy };
  });
  const pontok: Point[] = [];
  for (let i = 0; i < vonalak.length; i++) {
    const elozo = vonalak[(i - 1 + vonalak.length) % vonalak.length];
    const jelen = vonalak[i];
    const t = vonalMetszet(elozo, jelen);
    if (elozo && t != null) pontok.push({ x: elozo.x + elozo.dx * t, y: elozo.y + elozo.dy * t });
    else if (jelen) pontok.push({ x: jelen.x, y: jelen.y });
  }
  return pontok.length >= 3 ? pontok : polygon.map((point) => ({ x: point.x, y: point.y }));
}

/** Amit a séta rajzol. A kötés csak bekapcsolt Villamos rétegnél. A glTF nincs benne. */
export function setaLathato(model: BuildingModel, room: Room, villamos: boolean): SetaLathato {
  const wallIds = room.wallIds.filter((id) => model.walls.some((wall) => wall.id === id));
  const fal = new Set(wallIds);
  const openingIds = model.openings.filter((opening) => fal.has(opening.wallId)).map((opening) => opening.id);
  const butorok = (model.butorok ?? []).filter((butor) => pointInPolygon(butor.x, butor.y, room.polygon));
  const szerelvenyek = model.electrical.filter((device) => szerelvenyBent(room, fal, device));
  const bent = new Set(szerelvenyek.map((device) => device.id));
  const kotesIds = villamos
    ? (model.kotesek ?? [])
      .filter((kotes) => bent.has(kotes.kapcsoloId) && bent.has(kotes.lampaId))
      .map((kotes) => kotes.id)
    : [];
  const lampaIds = [
    ...szerelvenyek.filter((device) => device.kind === "LAMPA").map((device) => device.id),
    ...butorok.filter((butor) => butor.kind === "LAMPATEST").map((butor) => butor.id),
  ];
  return {
    wallIds,
    openingIds,
    butorIds: butorok.map((butor) => butor.id),
    szerelvenyIds: szerelvenyek.map((device) => device.id),
    lampaIds,
    kotesIds,
    padlo: true,
    mennyezet: true,
    gltf: false,
  };
}

/**
 * Festék vagy burkolat. Van rajzszín az eszközön: az. Nincs mező vagy nincs eszköz:
 * a szakág nyugodt alapszíne.
 */
export function feluletSzin(
  eszkozId: number | null | undefined,
  szakag: keyof typeof NYUGODT_ALAP,
  szinek: readonly SetaSzin[],
): number {
  if (typeof eszkozId === "number" && Number.isFinite(eszkozId)) {
    const talalat = szinek.find((sor) => sor.id === eszkozId);
    if (typeof talalat?.rajzszine === "number") return talalat.rajzszine;
  }
  return NYUGODT_ALAP[szakag];
}

export function falFestekSzin(model: BuildingModel, room: Room, wall: Wall, szinek: readonly SetaSzin[]): number | null {
  const sajat = model.surfaces.find((surface) => (
    surface.roomId === room.id
    && surface.kind === "FAL"
    && surface.wallId === wall.id
    && surface.discipline === "FESTES"
  ));
  if (!sajat && helyisegMezoEszkozId(model, room.id, "FALFESTEK") == null) return null;
  return feluletSzin(sajat?.eszkozId ?? helyisegMezoEszkozId(model, room.id, "FALFESTEK"), "FESTES", szinek);
}

export function burkolatSzin(model: BuildingModel, room: Room, szinek: readonly SetaSzin[]): number {
  return feluletSzin(helyisegMezoEszkozId(model, room.id, "PADLOBURKOLAT"), "BURKOLAS", szinek);
}

export function mennyezetSzin(model: BuildingModel, room: Room, szinek: readonly SetaSzin[]): number {
  return feluletSzin(helyisegMezoEszkozId(model, room.id, "MENNYEZETFESTEK"), "FESTES", szinek);
}

function szerelvenyBent(room: Room, fal: ReadonlySet<string>, device: ElectricalDevice): boolean {
  if (device.roomId === room.id) return true;
  if (device.wallId && fal.has(device.wallId)) return true;
  return pointInPolygon(device.x, device.y, room.polygon);
}

function kezdoPont(kontur: readonly Point[], room: Room, pont: Point | null): Point {
  const cel = pont && pointInPolygon(pont.x, pont.y, room.polygon) ? pont : polygonKozep(room.polygon);
  if (kontur.length >= 3 && pointInPolygon(cel.x, cel.y, kontur)) return { x: cel.x, y: cel.y };
  const kozep = polygonKozep(kontur.length >= 3 ? kontur : room.polygon);
  if (kontur.length >= 3 && pointInPolygon(kozep.x, kozep.y, kontur)) return kozep;
  return polygonKozep(room.polygon);
}

function polygonKozep(polygon: readonly Point[]): Point {
  let area = 0;
  let x = 0;
  let y = 0;
  for (let i = 0; i < polygon.length; i++) {
    const a = polygon[i];
    const b = polygon[(i + 1) % polygon.length];
    const cross = a.x * b.y - b.x * a.y;
    area += cross;
    x += (a.x + b.x) * cross;
    y += (a.y + b.y) * cross;
  }
  if (Math.abs(area) < 1e-6) {
    const n = polygon.length || 1;
    return {
      x: polygon.reduce((sum, point) => sum + point.x, 0) / n,
      y: polygon.reduce((sum, point) => sum + point.y, 0) / n,
    };
  }
  return { x: x / (3 * area), y: y / (3 * area) };
}

function falAzElhez(model: BuildingModel, room: Room, a: Point, b: Point): Wall | null {
  for (const wall of model.walls) {
    if (!room.wallIds.includes(wall.id)) continue;
    for (const segment of wallSegments(model, wall)) {
      const elore = kozel(segment.ax, segment.ay, a.x, a.y) && kozel(segment.bx, segment.by, b.x, b.y);
      const vissza = kozel(segment.ax, segment.ay, b.x, b.y) && kozel(segment.bx, segment.by, a.x, a.y);
      if (elore || vissza) return wall;
    }
  }
  return null;
}

interface Vonal {
  x: number;
  y: number;
  dx: number;
  dy: number;
}

function vonalMetszet(first: Vonal | null, second: Vonal | null): number | null {
  if (!first || !second) return null;
  const cross = first.dx * second.dy - first.dy * second.dx;
  const scale = Math.hypot(first.dx, first.dy) * Math.hypot(second.dx, second.dy);
  if (!(scale > 0) || Math.abs(cross) <= 1e-9 * scale) return null;
  const ox = second.x - first.x;
  const oy = second.y - first.y;
  return (ox * second.dy - oy * second.dx) / cross;
}

function szakaszMetszet(p: Point, q: Point, a: Point, b: Point): number | null {
  const rx = q.x - p.x;
  const ry = q.y - p.y;
  const sx = b.x - a.x;
  const sy = b.y - a.y;
  const cross = rx * sy - ry * sx;
  const scale = Math.hypot(rx, ry) * Math.hypot(sx, sy);
  if (!(scale > 0) || Math.abs(cross) <= 1e-9 * scale) return null;
  const ox = a.x - p.x;
  const oy = a.y - p.y;
  const t = (ox * sy - oy * sx) / cross;
  const u = (ox * ry - oy * rx) / cross;
  if (t < 1e-6 || t > 1 || u < -1e-6 || u > 1 + 1e-6) return null;
  return t;
}

function kozel(ax: number, ay: number, bx: number, by: number): boolean {
  return Math.abs(ax - bx) <= 0.5 && Math.abs(ay - by) <= 0.5;
}
