/**
 * Betűs és számos tengelyháló. A függvény tiszta: nem ment, nem rajzol.
 * A függőleges (V) felirat A, B, C… balról jobbra.
 * A vízszintes (H) felirat 1, 2, 3… a kisebb y-tól, a terv +Y lefelé irányában felülről lefelé.
 * A kóta a fal-kóták mellett áll, nem helyettük.
 */

import { distancePointToSegment, wallSegments } from "../../model/geometry";
import type { BuildingModel, Tengely } from "../../model/types";

/** A tengely ennyivel fut túl a terv befoglalóján, mindkét irányban. */
export const TENGELY_TUL_MM = 1000;

/** A feliratkör sugara, milliméter. */
export const TENGELY_KOR_MM = 280;

/** A vonal ennyire közelről fogható. */
export const TENGELY_TALALAT_MM = 150;

/**
 * A tengelyközi kóta a befoglaló szélétől ennyire áll.
 * A 300 mm-es fal külső kótája ~550 mm, ez kijjebb van, mellé.
 */
export const TENGELY_KOTA_ELTOLAS_MM = 800;

const FELIRAT_ELTOLAS_MM = 180;

/** A státuszsor: Shift nélkül V betű, Shift mellett H szám. */
export const TENGELY_STATUSZ =
  "Tengely: első kattintás a helye. Shift nélkül függőleges (V, betű), Shift mellett vízszintes (H, szám).";

export interface Befoglalo {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

export interface TengelyVonal {
  id: string;
  orientation: "H" | "V";
  label: string;
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  korX: number;
  korY: number;
  korR: number;
}

/** H: a kótavonal vízszintes (két V tengely között). V: a kótavonal függőleges. */
export interface TengelyKota {
  orientation: "H" | "V";
  from: number;
  to: number;
  lengthMm: number;
  label: string;
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  labelX: number;
  labelY: number;
}

/**
 * Shift nélkül függőleges (V, betű). Shift mellett vízszintes (H, szám).
 */
export function tengelyIrany(shift: boolean): "H" | "V" {
  return shift ? "H" : "V";
}

/** 0 → A, 25 → Z, 26 → AA. */
export function tengelyBetu(index: number): string {
  if (!Number.isInteger(index) || index < 0) return "A";
  let n = index;
  let cimke = "";
  do {
    cimke = String.fromCharCode(65 + (n % 26)) + cimke;
    n = Math.floor(n / 26) - 1;
  } while (n >= 0);
  return cimke;
}

/** A sorrend szerinti felirat. A bemenet sorrendje marad, csak a label változik. */
export function feliratoz(tengelyek: readonly Tengely[]): Tengely[] {
  const fuggoleges = tengelyek.filter((tengely) => tengely.orientation === "V").sort(helySzerint);
  const vizszintes = tengelyek.filter((tengely) => tengely.orientation === "H").sort(helySzerint);
  const cimke = new Map<string, string>();
  fuggoleges.forEach((tengely, index) => cimke.set(tengely.id, tengelyBetu(index)));
  vizszintes.forEach((tengely, index) => cimke.set(tengely.id, String(index + 1)));
  return tengelyek.map((tengely) => {
    const label = cimke.get(tengely.id) ?? tengely.label;
    if (label === tengely.label) return tengely;
    return { ...tengely, label };
  });
}

/**
 * Egy kattintás, egy tengely. A hely a kattintás x (V) vagy y (H) koordinátája.
 * A vonal hossza nem tárolódik: a befoglalón túl 1 m-rel számolódik.
 */
export function tengelyLerak(
  model: BuildingModel,
  pont: { x: number; y: number },
  shift: boolean,
  id: string,
): BuildingModel {
  if (!szam(pont?.x) || !szam(pont?.y)) return model;
  const tiszta = id.trim();
  if (!tiszta) return model;
  const meglevo = model.tengelyek ?? [];
  if (meglevo.some((tengely) => tengely.id === tiszta)) return model;
  const orientation = tengelyIrany(shift);
  const positionMm = orientation === "V" ? pont.x : pont.y;
  const uj: Tengely = { id: tiszta, orientation, positionMm, label: "" };
  return { ...model, tengelyek: feliratoz([...meglevo, uj]) };
}

/**
 * Húzás a tengely saját állása mentén. A V csak x-et visz, a H csak y-t.
 * A másik összetevő nem mozgat. A felirat a húzás után is a sorrendet követi.
 */
export function tengelyHuz(
  model: BuildingModel,
  ids: readonly string[],
  dx: number,
  dy: number,
): BuildingModel {
  if (!model.tengelyek || ids.length === 0) return model;
  if (!Number.isFinite(dx) || !Number.isFinite(dy) || (dx === 0 && dy === 0)) return model;
  const valasztott = new Set(ids);
  let valtozott = false;
  const leptetett = model.tengelyek.map((tengely) => {
    if (!valasztott.has(tengely.id)) return tengely;
    const positionMm = tengely.orientation === "V" ? tengely.positionMm + dx : tengely.positionMm + dy;
    if (!Number.isFinite(positionMm) || positionMm === tengely.positionMm) return tengely;
    valtozott = true;
    return { ...tengely, positionMm };
  });
  if (!valtozott) return model;
  return { ...model, tengelyek: feliratoz(leptetett) };
}

/** Törlés után a megmaradó tengelyek felirata újra A, B… és 1, 2… */
export function tengelyTorol(model: BuildingModel, ids: readonly string[]): BuildingModel {
  if (!model.tengelyek || ids.length === 0) return model;
  const eldob = new Set(ids);
  const maradt = model.tengelyek.filter((tengely) => !eldob.has(tengely.id));
  if (maradt.length === model.tengelyek.length) return model;
  return { ...model, tengelyek: feliratoz(maradt) };
}

/** A terv befoglalója csomópontból, nyomvonalból, szerelvényből és a lerakott elemek helyéből. A tengely nem növeli. */
export function tervBefoglalo(model: BuildingModel): Befoglalo | null {
  const pontok: { x: number; y: number }[] = [];
  const hozza = (x: number, y: number) => {
    if (Number.isFinite(x) && Number.isFinite(y)) pontok.push({ x, y });
  };
  for (const node of model.nodes) hozza(node.x, node.y);
  for (const route of model.routes) {
    for (const pont of route.points) hozza(pont.x, pont.y);
  }
  for (const device of model.electrical) hozza(device.x, device.y);
  for (const butor of model.butorok ?? []) hozza(butor.x, butor.y);
  for (const lepcso of model.lepcok ?? []) hozza(lepcso.x, lepcso.y);
  for (const piller of model.pillerek ?? []) hozza(piller.x, piller.y);
  if (pontok.length === 0) return null;
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const pont of pontok) {
    minX = Math.min(minX, pont.x);
    minY = Math.min(minY, pont.y);
    maxX = Math.max(maxX, pont.x);
    maxY = Math.max(maxY, pont.y);
  }
  return { minX, minY, maxX, maxY };
}

/** A tengely vonala és a végén a kör. Üres tervnél a vonal 2 m, a 0 pont körül. */
export function tengelyVonalak(model: BuildingModel): TengelyVonal[] {
  const tengelyek = model.tengelyek ?? [];
  if (tengelyek.length === 0) return [];
  const keret = rajzKeret(model);
  return tengelyek.map((tengely) => vonal(tengely, keret));
}

/**
 * Két azonos irányú tengely között a távolság, kerekített milliméter, ezres tagolás nélkül.
 * Egy tengelynél üres. A fal kótáját nem számolja.
 */
export function tengelyKotak(model: BuildingModel): TengelyKota[] {
  const tengelyek = model.tengelyek ?? [];
  if (tengelyek.length < 2) return [];
  const keret = rajzKeret(model);
  return [
    ...kotaIranybol(tengelyek, "V", keret),
    ...kotaIranybol(tengelyek, "H", keret),
  ];
}

/** A nézet befoglalója a tengely vonalával, a körrel és a tengelyközi felirattal együtt. */
export function tengelyNezetKeret(model: BuildingModel): Befoglalo | null {
  const alap = tervBefoglalo(model);
  const vonalak = tengelyVonalak(model);
  const kotak = tengelyKotak(model);
  if (!alap && vonalak.length === 0) return null;
  let minX = alap?.minX ?? Infinity;
  let minY = alap?.minY ?? Infinity;
  let maxX = alap?.maxX ?? -Infinity;
  let maxY = alap?.maxY ?? -Infinity;
  const hozza = (x: number, y: number) => {
    if (!Number.isFinite(x) || !Number.isFinite(y)) return;
    minX = Math.min(minX, x);
    minY = Math.min(minY, y);
    maxX = Math.max(maxX, x);
    maxY = Math.max(maxY, y);
  };
  for (const vonal of vonalak) {
    hozza(vonal.x1, vonal.y1);
    hozza(vonal.x2, vonal.y2);
    hozza(vonal.korX - vonal.korR, vonal.korY - vonal.korR);
    hozza(vonal.korX + vonal.korR, vonal.korY + vonal.korR);
  }
  for (const kota of kotak) {
    hozza(kota.x1, kota.y1);
    hozza(kota.x2, kota.y2);
    hozza(kota.labelX, kota.labelY);
  }
  if (!Number.isFinite(minX) || !Number.isFinite(minY)) return null;
  return { minX, minY, maxX, maxY };
}

/**
 * Találat a vonalon vagy a körön. Ha egy fal középvonala legalább ilyen közel van, null:
 * a fal marad a kijelölés.
 */
export function tengelyValasztas(
  model: BuildingModel,
  x: number,
  y: number,
  limit = TENGELY_TALALAT_MM,
): string | null {
  const talalat = legkozelebbi(model, x, y, limit);
  if (!talalat) return null;
  const fal = falTavolsag(model, x, y);
  if (fal <= talalat.tavolsag + 1) return null;
  return talalat.id;
}

function vonal(tengely: Tengely, keret: Befoglalo): TengelyVonal {
  if (tengely.orientation === "V") {
    const x = tengely.positionMm;
    const y1 = keret.minY - TENGELY_TUL_MM;
    const y2 = keret.maxY + TENGELY_TUL_MM;
    return {
      id: tengely.id,
      orientation: "V",
      label: tengely.label,
      x1: x,
      y1,
      x2: x,
      y2,
      korX: x,
      korY: y1,
      korR: TENGELY_KOR_MM,
    };
  }
  const y = tengely.positionMm;
  const x1 = keret.minX - TENGELY_TUL_MM;
  const x2 = keret.maxX + TENGELY_TUL_MM;
  return {
    id: tengely.id,
    orientation: "H",
    label: tengely.label,
    x1,
    y1: y,
    x2,
    y2: y,
    korX: x1,
    korY: y,
    korR: TENGELY_KOR_MM,
  };
}

function kotaIranybol(tengelyek: readonly Tengely[], orientation: "H" | "V", keret: Befoglalo): TengelyKota[] {
  const azonos = tengelyek.filter((tengely) => tengely.orientation === orientation).sort(helySzerint);
  if (azonos.length < 2) return [];
  const kotak: TengelyKota[] = [];
  for (let i = 0; i < azonos.length - 1; i += 1) {
    const from = azonos[i].positionMm;
    const to = azonos[i + 1].positionMm;
    const lengthMm = Math.round(to - from);
    if (lengthMm <= 0) continue;
    const label = String(lengthMm);
    if (orientation === "V") {
      const y = keret.minY - TENGELY_KOTA_ELTOLAS_MM;
      kotak.push({
        orientation: "H",
        from,
        to,
        lengthMm,
        label,
        x1: from,
        y1: y,
        x2: to,
        y2: y,
        labelX: (from + to) / 2,
        labelY: y - FELIRAT_ELTOLAS_MM,
      });
    } else {
      const x = keret.minX - TENGELY_KOTA_ELTOLAS_MM;
      kotak.push({
        orientation: "V",
        from,
        to,
        lengthMm,
        label,
        x1: x,
        y1: from,
        x2: x,
        y2: to,
        labelX: x - FELIRAT_ELTOLAS_MM,
        labelY: (from + to) / 2,
      });
    }
  }
  return kotak;
}

function legkozelebbi(
  model: BuildingModel,
  x: number,
  y: number,
  limit: number,
): { id: string; tavolsag: number } | null {
  if (!Number.isFinite(x) || !Number.isFinite(y) || !(limit >= 0)) return null;
  let best: { id: string; tavolsag: number } | null = null;
  for (const vonal of tengelyVonalak(model)) {
    const szakasz = distancePointToSegment(x, y, vonal.x1, vonal.y1, vonal.x2, vonal.y2);
    const kor = Math.max(0, Math.hypot(x - vonal.korX, y - vonal.korY) - vonal.korR);
    const tavolsag = Math.min(szakasz, kor);
    if (tavolsag <= limit && (!best || tavolsag < best.tavolsag)) best = { id: vonal.id, tavolsag };
  }
  return best;
}

function falTavolsag(model: BuildingModel, x: number, y: number): number {
  let best = Infinity;
  for (const wall of model.walls) {
    for (const segment of wallSegments(model, wall)) {
      best = Math.min(best, distancePointToSegment(x, y, segment.ax, segment.ay, segment.bx, segment.by));
    }
  }
  return best;
}

function rajzKeret(model: BuildingModel): Befoglalo {
  return tervBefoglalo(model) ?? { minX: 0, minY: 0, maxX: 0, maxY: 0 };
}

function helySzerint(a: Tengely, b: Tengely): number {
  if (a.positionMm !== b.positionMm) return a.positionMm - b.positionMm;
  if (a.id < b.id) return -1;
  if (a.id > b.id) return 1;
  return 0;
}

function szam(value: number): boolean {
  return typeof value === "number" && Number.isFinite(value);
}
