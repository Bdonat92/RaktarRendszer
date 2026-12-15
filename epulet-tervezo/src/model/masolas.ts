/**
 * Kijelölés másolása és tükrözése.
 * Egy hívás egy új állapot: a történet egy lépésben vonja vissza.
 * A másolat 200 mm-rel +X és +Y felé kerül, új azonosítóval.
 * A fal másolata saját csomópontot kap, a ki nem jelölt szomszéd a régi csomóponton marad.
 * A nyílás a kijelölt fallal együtt másolódik. Fal nélkül a nyílás a falán csúszik, a végén megáll.
 * A tükör a kijelölés befoglalójának függőleges középvonala. A fal csomópontsora és a nyílás
 * eltolása megmarad, a hely tükrözött, az azonosító új.
 */

import type { MetszetVonal } from "../bim/metszet";
import { feliratoz } from "../bim/tengely";
import { pontAFalon as szerelvenyPont } from "../bim/villamos/falSzerelveny";
import { wallLengthMm, wallSegments } from "./geometry";
import { addOpening, freshId, slideOpening } from "./mutate";
import type { BuildingModel, ElectricalDevice, Wall } from "./types";

/** A másolat eltolása mindkét tengelyen, milliméter. */
export const MASOLAS_MM = 200;

export const NINCS_KIJELOLES = "Nincs kijelölés.";

const FAL_VEGEN = "A nyílás a fal végén megáll.";
const NYILAS_A_FALON = "A nyílás a falon marad.";

export interface KijelolesMasolat {
  wallIds: readonly string[];
  openingIds: readonly string[];
  butorIds: readonly string[];
  lepcsoIds: readonly string[];
  pillerIds: readonly string[];
  meresIds: readonly string[];
  tengelyIds: readonly string[];
  metszetIds: readonly string[];
  /** A kijelölt villamos jel. Hiányzó mező: nincs villamos a másolatban. */
  electricalIds?: readonly string[];
}

export interface KijelolesParancs {
  model: BuildingModel;
  metszet: readonly MetszetVonal[];
  /** Hamis: a modell és a metszet a kapott példány, történetbe nem kerül. */
  valtozott: boolean;
  statusz: string;
}

type Transzform = (x: number, y: number) => { x: number; y: number };

export function uresKijeloles(kijeloles: KijelolesMasolat): boolean {
  return kijeloles.wallIds.length
    + kijeloles.openingIds.length
    + kijeloles.butorIds.length
    + kijeloles.lepcsoIds.length
    + kijeloles.pillerIds.length
    + kijeloles.meresIds.length
    + kijeloles.tengelyIds.length
    + kijeloles.metszetIds.length
    + (kijeloles.electricalIds?.length ?? 0) === 0;
}

/** A kijelölt elemek másolata. Üres kijelölésnél a modell ugyanaz. */
export function masolKijeloles(
  model: BuildingModel,
  kijeloles: KijelolesMasolat,
  metszet: readonly MetszetVonal[] = [],
): KijelolesParancs {
  return alkalmaz(
    model,
    kijeloles,
    metszet,
    (x, y) => ({ x: x + MASOLAS_MM, y: y + MASOLAS_MM }),
    false,
  );
}

/**
 * Tükrözés a kijelölés befoglaló függőleges középvonalára.
 * A fal iránya (csomópontsor) és a nyílás eltolása a falon megmarad.
 */
export function tukrozKijeloles(
  model: BuildingModel,
  kijeloles: KijelolesMasolat,
  metszet: readonly MetszetVonal[] = [],
): KijelolesParancs {
  if (uresKijeloles(kijeloles)) return allando(model, metszet, NINCS_KIJELOLES);
  const cx = befoglaloKozepX(model, kijeloles, metszet) ?? 0;
  return alkalmaz(
    model,
    kijeloles,
    metszet,
    (x, y) => ({ x: 2 * cx - x, y }),
    true,
  );
}

function alkalmaz(
  model: BuildingModel,
  kijeloles: KijelolesMasolat,
  metszet: readonly MetszetVonal[],
  transzform: Transzform,
  tukor: boolean,
): KijelolesParancs {
  if (uresKijeloles(kijeloles)) return allando(model, metszet, NINCS_KIJELOLES);

  let next = model;
  let megallt = false;
  let nyilasMaradt = false;

  const falMasolat = masolFalak(next, kijeloles.wallIds, transzform);
  if (falMasolat.model !== next) next = falMasolat.model;
  const villamos = masolVillamosJelek(next, kijeloles.electricalIds ?? [], falMasolat.falCsere, transzform);
  if (villamos !== next) next = villamos;

  if (tukor) {
    const nyitott = tukrozNyilas(next, kijeloles.openingIds, kijeloles.wallIds, transzform);
    if (nyitott.model !== next) next = nyitott.model;
    else if (nyitott.keresett) nyilasMaradt = true;
  } else {
    const csuszott = csusztatNyilas(next, kijeloles.openingIds, kijeloles.wallIds);
    if (csuszott.model !== next) next = csuszott.model;
    if (csuszott.megallt) megallt = true;
  }

  const butorok = masolButorok(next, kijeloles.butorIds, transzform, tukor);
  if (butorok !== next) next = butorok;
  const lepcok = masolLepcsok(next, kijeloles.lepcsoIds, transzform, tukor);
  if (lepcok !== next) next = lepcok;
  const pillerek = masolPillerek(next, kijeloles.pillerIds, transzform, tukor);
  if (pillerek !== next) next = pillerek;
  const meresek = masolMeresek(next, kijeloles.meresIds, transzform);
  if (meresek !== next) next = meresek;
  const tengelyek = masolTengelyek(next, kijeloles.tengelyIds, transzform);
  if (tengelyek !== next) next = tengelyek;

  const vonalak = masolMetszet(metszet, kijeloles.metszetIds, transzform);
  const metszetValtozott = vonalak !== metszet;
  const valtozott = next !== model || metszetValtozott;
  if (!valtozott) {
    return allando(model, metszet, !tukor && megallt ? FAL_VEGEN : tukor && nyilasMaradt ? NYILAS_A_FALON : NINCS_KIJELOLES);
  }
  return {
    model: next,
    metszet: vonalak,
    valtozott: true,
    statusz: tukor ? "Tükrözve." : "Másolva.",
  };
}

function allando(
  model: BuildingModel,
  metszet: readonly MetszetVonal[],
  statusz: string,
): KijelolesParancs {
  return { model, metszet, valtozott: false, statusz };
}

/**
 * A kijelölt falak másolata. Minden csomópont új, akkor is, ha a szomszéd osztozik rajta.
 * Két kijelölt fal közös csomópontja a másolaton is közös. A nyílások az új falra kerülnek,
 * ugyanazzal az eltolással. Az eredeti fal és a szomszéd nem mozdul.
 */
function masolFalak(
  model: BuildingModel,
  wallIds: readonly string[],
  transzform: Transzform,
): { model: BuildingModel; falCsere: Map<string, string> } {
  const valasztott = new Set(wallIds);
  const falak = model.walls.filter((wall) => valasztott.has(wall.id));
  if (falak.length === 0) return { model, falCsere: new Map() };

  const next = structuredClone(model);
  const csomopont = new Map<string, string>();
  const ujFal = new Map<string, string>();
  const hasznalt = new Set<string>([
    ...next.nodes.map((node) => node.id),
    ...next.walls.map((wall) => wall.id),
    ...next.openings.map((opening) => opening.id),
    ...next.walls.flatMap((wall) => (wall.retegek ?? []).map((reteg) => reteg.id)),
  ]);
  const uj = (prefix: string) => {
    const id = freshId(prefix, hasznalt);
    hasznalt.add(id);
    return id;
  };

  for (const wall of falak) {
    const nodeIds: string[] = [];
    const ujak: { id: string; regi: string; x: number; y: number }[] = [];
    let teljes = true;
    for (const regi of wall.nodeIds) {
      const megvan = csomopont.get(regi);
      if (megvan) {
        nodeIds.push(megvan);
        continue;
      }
      const node = model.nodes.find((item) => item.id === regi);
      if (!node) {
        teljes = false;
        break;
      }
      const id = uj("n");
      const pont = transzform(node.x, node.y);
      ujak.push({ id, regi, x: pont.x, y: pont.y });
      nodeIds.push(id);
    }
    if (!teljes || nodeIds.length < 2) continue;
    for (const pont of ujak) {
      next.nodes.push({ id: pont.id, x: pont.x, y: pont.y });
      csomopont.set(pont.regi, pont.id);
    }
    const id = uj("w");
    next.walls.push(falMasolat(wall, id, nodeIds, () => uj("rt")));
    ujFal.set(wall.id, id);
  }
  if (ujFal.size === 0) return { model, falCsere: new Map() };

  for (const opening of model.openings) {
    const wallId = ujFal.get(opening.wallId);
    if (!wallId) continue;
    next.openings.push({
      ...opening,
      id: uj("o"),
      wallId,
    });
  }
  return { model: next, falCsere: ujFal };
}

/**
 * A kijelölt villamos jel másolata, és a másolt falon ülő jel az új falra.
 * Egy hívás, a történet egy lépése. A mennyezeti lámpa csak kijelölve másolódik.
 */
function masolVillamosJelek(
  model: BuildingModel,
  ids: readonly string[],
  falCsere: ReadonlyMap<string, string>,
  transzform: Transzform,
): BuildingModel {
  const kiv = new Set(ids);
  const falon = new Set<string>();
  const idCsere = new Map<string, string>();
  const hozza: ElectricalDevice[] = [];
  const hasznalt = new Set(model.electrical.map((device) => device.id));
  const ujId = () => {
    const id = freshId("e", hasznalt);
    hasznalt.add(id);
    return id;
  };

  for (const device of model.electrical) {
    if (device.ceiling || !device.wallId) continue;
    const ujFal = falCsere.get(device.wallId);
    if (!ujFal) continue;
    falon.add(device.id);
    const id = ujId();
    idCsere.set(device.id, id);
    const face = device.faceSide === -1 ? -1 : 1;
    const offset = typeof device.offsetMm === "number" ? device.offsetMm : undefined;
    const pont = offset != null ? szerelvenyPont(model, ujFal, offset, face) : null;
    const xy = pont ?? transzform(device.x, device.y);
    const copy: ElectricalDevice = {
      ...device,
      id,
      wallId: ujFal,
      x: xy.x,
      y: xy.y,
      faceSide: face,
    };
    delete copy.forrasId;
    if (offset != null) copy.offsetMm = offset;
    hozza.push(copy);
  }

  for (const device of model.electrical) {
    if (!kiv.has(device.id) || falon.has(device.id)) continue;
    const id = ujId();
    idCsere.set(device.id, id);
    const pont = transzform(device.x, device.y);
    const copy: ElectricalDevice = { ...device, id, x: pont.x, y: pont.y };
    delete copy.forrasId;
    if (device.wallId && !falCsere.has(device.wallId)) {
      delete copy.wallId;
      delete copy.offsetMm;
      delete copy.faceSide;
    }
    hozza.push(copy);
  }

  if (hozza.length === 0) return model;
  const next = structuredClone(model);
  next.electrical.push(...hozza);
  const regi = model.kotesek ?? [];
  if (regi.length === 0) return next;
  const kotesId = new Set(regi.map((kotes) => kotes.id));
  const ujKotes = [];
  for (const kotes of regi) {
    const kapcsoloId = idCsere.get(kotes.kapcsoloId);
    const lampaId = idCsere.get(kotes.lampaId);
    if (!kapcsoloId || !lampaId) continue;
    const id = freshId("k", kotesId);
    kotesId.add(id);
    ujKotes.push({ id, kapcsoloId, lampaId });
  }
  if (ujKotes.length > 0) next.kotesek = [...(next.kotesek ?? []), ...ujKotes];
  return next;
}

function falMasolat(wall: Wall, id: string, nodeIds: string[], retegId: () => string): Wall {
  const next: Wall = {
    id,
    eszkozId: wall.eszkozId,
    discipline: wall.discipline,
    thicknessMm: wall.thicknessMm,
    heightMm: wall.heightMm,
    nodeIds,
  };
  if (wall.allapot === "UJ" || wall.allapot === "MEGLEVO" || wall.allapot === "BONTANDO") {
    next.allapot = wall.allapot;
  }
  if (wall.retegek && wall.retegek.length > 0) {
    next.retegek = wall.retegek.map((reteg) => ({ ...reteg, id: retegId() }));
  }
  return next;
}

/** Fal nélkül kijelölt nyílás: a saját falán csúszik +X/+Y felé, a fal végén megáll. */
function csusztatNyilas(
  model: BuildingModel,
  openingIds: readonly string[],
  wallIds: readonly string[],
): { model: BuildingModel; megallt: boolean } {
  const falak = new Set(wallIds);
  let next = model;
  let megallt = false;
  for (const id of openingIds) {
    const opening = next.openings.find((item) => item.id === id);
    if (!opening || falak.has(opening.wallId)) continue;
    const leptetett = slideOpening(next, id, MASOLAS_MM, MASOLAS_MM);
    if (leptetett === next) megallt = true;
    else next = leptetett;
  }
  return { model: next, megallt };
}

/**
 * Fal nélkül kijelölt nyílás tükörképe ugyanazon a falon, új azonosítóval.
 * Ha a hely a falon kívülre esne, a végén megáll. Átfedésnél a nyílás a falon marad.
 */
function tukrozNyilas(
  model: BuildingModel,
  openingIds: readonly string[],
  wallIds: readonly string[],
  transzform: Transzform,
): { model: BuildingModel; keresett: boolean } {
  const falak = new Set(wallIds);
  const keresettek = model.openings.filter((opening) => openingIds.includes(opening.id) && !falak.has(opening.wallId));
  if (keresettek.length === 0) return { model, keresett: false };
  let next = model;
  let kerult = false;
  for (const opening of keresettek) {
    const wall = next.walls.find((item) => item.id === opening.wallId);
    if (!wall) continue;
    const kozep = pontAFalon(next, wall, opening.offsetMm + opening.widthMm / 2);
    if (!kozep) continue;
    const tukrozott = transzform(kozep.x, kozep.y);
    const tav = offsetAPonthoz(next, wall, tukrozott);
    const max = Math.max(0, wallLengthMm(next, wall) - opening.widthMm);
    const offsetMm = Math.min(max, Math.max(0, tav - opening.widthMm / 2));
    const hozzaadva = addOpening(next, {
      wallId: opening.wallId,
      eszkozId: opening.eszkozId,
      kind: opening.kind,
      offsetMm,
      widthMm: opening.widthMm,
      heightMm: opening.heightMm,
      sillMm: opening.sillMm,
    });
    if (hozzaadva.ok) {
      next = hozzaadva.model;
      kerult = true;
    }
  }
  return { model: next, keresett: !kerult };
}

function masolButorok(
  model: BuildingModel,
  ids: readonly string[],
  transzform: Transzform,
  tukor: boolean,
): BuildingModel {
  const forras = (model.butorok ?? []).filter((butor) => ids.includes(butor.id));
  if (forras.length === 0) return model;
  const next = structuredClone(model);
  const butorok = [...(next.butorok ?? [])];
  const hasznalt = new Set(butorok.map((butor) => butor.id));
  for (const butor of forras) {
    const id = freshId("b", hasznalt);
    hasznalt.add(id);
    const pont = transzform(butor.x, butor.y);
    butorok.push({
      ...butor,
      id,
      x: pont.x,
      y: pont.y,
      rotationDeg: tukor ? -butor.rotationDeg : butor.rotationDeg,
    });
  }
  next.butorok = butorok;
  return next;
}

function masolLepcsok(
  model: BuildingModel,
  ids: readonly string[],
  transzform: Transzform,
  tukor: boolean,
): BuildingModel {
  const forras = (model.lepcok ?? []).filter((lepcso) => ids.includes(lepcso.id));
  if (forras.length === 0) return model;
  const next = structuredClone(model);
  const lepcok = [...(next.lepcok ?? [])];
  const hasznalt = new Set(lepcok.map((lepcso) => lepcso.id));
  for (const lepcso of forras) {
    const id = freshId("lc", hasznalt);
    hasznalt.add(id);
    const pont = transzform(lepcso.x, lepcso.y);
    lepcok.push({
      ...lepcso,
      id,
      x: pont.x,
      y: pont.y,
      rotationDeg: tukor ? -lepcso.rotationDeg : lepcso.rotationDeg,
    });
  }
  next.lepcok = lepcok;
  return next;
}

function masolPillerek(
  model: BuildingModel,
  ids: readonly string[],
  transzform: Transzform,
  tukor: boolean,
): BuildingModel {
  const forras = (model.pillerek ?? []).filter((piller) => ids.includes(piller.id));
  if (forras.length === 0) return model;
  const next = structuredClone(model);
  const pillerek = [...(next.pillerek ?? [])];
  const hasznalt = new Set(pillerek.map((piller) => piller.id));
  for (const piller of forras) {
    const id = freshId("pl", hasznalt);
    hasznalt.add(id);
    const pont = transzform(piller.x, piller.y);
    pillerek.push({
      ...piller,
      id,
      x: pont.x,
      y: pont.y,
      rotationDeg: tukor ? -piller.rotationDeg : piller.rotationDeg,
    });
  }
  next.pillerek = pillerek;
  return next;
}

function masolMeresek(model: BuildingModel, ids: readonly string[], transzform: Transzform): BuildingModel {
  const forras = (model.meresek ?? []).filter((meres) => ids.includes(meres.id));
  if (forras.length === 0) return model;
  const next = structuredClone(model);
  const meresek = [...(next.meresek ?? [])];
  const hasznalt = new Set(meresek.map((meres) => meres.id));
  for (const meres of forras) {
    const id = freshId("m", hasznalt);
    hasznalt.add(id);
    meresek.push({
      ...meres,
      id,
      pontok: meres.pontok.map((pont) => transzform(pont.x, pont.y)),
    });
  }
  next.meresek = meresek;
  return next;
}

function masolTengelyek(model: BuildingModel, ids: readonly string[], transzform: Transzform): BuildingModel {
  const forras = (model.tengelyek ?? []).filter((tengely) => ids.includes(tengely.id));
  if (forras.length === 0) return model;
  const next = structuredClone(model);
  const tengelyek = [...(next.tengelyek ?? [])];
  const hasznalt = new Set(tengelyek.map((tengely) => tengely.id));
  for (const tengely of forras) {
    const id = freshId("t", hasznalt);
    hasznalt.add(id);
    const positionMm = tengely.orientation === "V"
      ? transzform(tengely.positionMm, 0).x
      : transzform(0, tengely.positionMm).y;
    tengelyek.push({ ...tengely, id, positionMm, label: "" });
  }
  next.tengelyek = feliratoz(tengelyek);
  return next;
}

function masolMetszet(
  metszet: readonly MetszetVonal[],
  ids: readonly string[],
  transzform: Transzform,
): readonly MetszetVonal[] {
  const forras = metszet.filter((vonal) => ids.includes(vonal.id));
  if (forras.length === 0) return metszet;
  const lista = metszet.map((vonal) => ({ ...vonal }));
  const hasznalt = new Set(lista.map((vonal) => vonal.id));
  for (const vonal of forras) {
    const id = freshId("mv", hasznalt);
    hasznalt.add(id);
    const a = transzform(vonal.x1, vonal.y1);
    const b = transzform(vonal.x2, vonal.y2);
    lista.push({ ...vonal, id, x1: a.x, y1: a.y, x2: b.x, y2: b.y, jel: "" });
  }
  return lista;
}

/** A kijelölés befoglalójának függőleges közepe. Vízszintes tengely nem húzza el az x-et. */
function befoglaloKozepX(
  model: BuildingModel,
  kijeloles: KijelolesMasolat,
  metszet: readonly MetszetVonal[],
): number | null {
  const xs: number[] = [];
  const falak = new Set(kijeloles.wallIds);
  for (const wall of model.walls) {
    if (!falak.has(wall.id)) continue;
    for (const id of wall.nodeIds) {
      const node = model.nodes.find((item) => item.id === id);
      if (node) xs.push(node.x);
    }
  }
  for (const opening of model.openings) {
    if (!kijeloles.openingIds.includes(opening.id) || falak.has(opening.wallId)) continue;
    const wall = model.walls.find((item) => item.id === opening.wallId);
    if (!wall) continue;
    const kezdet = pontAFalon(model, wall, opening.offsetMm);
    const veg = pontAFalon(model, wall, opening.offsetMm + opening.widthMm);
    if (kezdet) xs.push(kezdet.x);
    if (veg) xs.push(veg.x);
  }
  for (const device of model.electrical) {
    if ((kijeloles.electricalIds ?? []).includes(device.id)) xs.push(device.x);
  }
  for (const butor of model.butorok ?? []) {
    if (kijeloles.butorIds.includes(butor.id)) xs.push(butor.x);
  }
  for (const lepcso of model.lepcok ?? []) {
    if (kijeloles.lepcsoIds.includes(lepcso.id)) xs.push(lepcso.x);
  }
  for (const piller of model.pillerek ?? []) {
    if (kijeloles.pillerIds.includes(piller.id)) xs.push(piller.x);
  }
  for (const meres of model.meresek ?? []) {
    if (!kijeloles.meresIds.includes(meres.id)) continue;
    for (const pont of meres.pontok) xs.push(pont.x);
  }
  for (const tengely of model.tengelyek ?? []) {
    if (kijeloles.tengelyIds.includes(tengely.id) && tengely.orientation === "V") xs.push(tengely.positionMm);
  }
  for (const vonal of metszet) {
    if (!kijeloles.metszetIds.includes(vonal.id)) continue;
    xs.push(vonal.x1, vonal.x2);
  }
  if (xs.length === 0) return null;
  return (Math.min(...xs) + Math.max(...xs)) / 2;
}

function pontAFalon(model: BuildingModel, wall: Wall, offsetMm: number): { x: number; y: number } | null {
  const szakaszok = wallSegments(model, wall);
  if (szakaszok.length === 0) return null;
  for (const szakasz of szakaszok) {
    if (offsetMm <= szakasz.startMm + szakasz.lengthMm + 1e-6) {
      const t = szakasz.lengthMm === 0 ? 0 : Math.min(1, Math.max(0, (offsetMm - szakasz.startMm) / szakasz.lengthMm));
      return {
        x: szakasz.ax + (szakasz.bx - szakasz.ax) * t,
        y: szakasz.ay + (szakasz.by - szakasz.ay) * t,
      };
    }
  }
  const utolso = szakaszok[szakaszok.length - 1];
  return { x: utolso.bx, y: utolso.by };
}

function offsetAPonthoz(model: BuildingModel, wall: Wall, pont: { x: number; y: number }): number {
  let legjobb = 0;
  let tav = Infinity;
  for (const szakasz of wallSegments(model, wall)) {
    const dx = szakasz.bx - szakasz.ax;
    const dy = szakasz.by - szakasz.ay;
    const hossz2 = dx * dx + dy * dy;
    const arany = hossz2 === 0
      ? 0
      : Math.min(1, Math.max(0, ((pont.x - szakasz.ax) * dx + (pont.y - szakasz.ay) * dy) / hossz2));
    const x = szakasz.ax + dx * arany;
    const y = szakasz.ay + dy * arany;
    const messze = Math.hypot(pont.x - x, pont.y - y);
    if (messze < tav) {
      tav = messze;
      legjobb = szakasz.startMm + arany * szakasz.lengthMm;
    }
  }
  return legjobb;
}
