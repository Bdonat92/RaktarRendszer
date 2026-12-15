/**
 * A Méret eszköz gesztusa. A szám a bim/meres modulé; ez a fájl csak a pontokat gyűjti.
 *
 * Első kattintás: kezdőpont. Második kattintás: végpont, a felirat a távolság.
 * Enter vagy dupla kattintás lezárja, egy történeti lépésként.
 * További sarkok után az Enter:
 * - az első pontra visszazárt alak területe, ha a gyűrű érvényes;
 * - pontosan három pont, visszazárás nélkül: szög, a középső a csúcs;
 * - nyitott törtvonal: az utolsó szakasz távolsága.
 * Önmetsző vagy háromnál kevesebb pont területnél üres a területfelirat.
 * Az Escape csak a félkész pontokat dobja el.
 */

import { distancePointToSegment } from "../../model/geometry";
import type { BuildingModel, Meres } from "../../model/types";
import { meresFelirat, szogFok, tavolsagMm, teruletM2, type MeresFajta, type Pont } from "./meres";

/** A mérővonal ennyire közelről fogható, milliméterben. */
export const MERES_TALALAT_MM = 150;

const EPS = 1e-6;
const FELIRAT_MELLETT_MM = 220;

export interface MeresVazlat {
  readonly pontok: readonly Pont[];
  /** Igaz, ha a felhasználó az első pontra kattintott vissza. */
  readonly zart: boolean;
}

export interface MeresMunka {
  readonly model: BuildingModel;
  readonly vazlat: MeresVazlat;
}

export interface MeresLezaras {
  readonly fajta: MeresFajta;
  readonly pontok: Pont[];
  readonly felirat: string;
}

export function uresMeresVazlat(): MeresVazlat {
  return { pontok: [], zart: false };
}

export function meresMunka(model: BuildingModel): MeresMunka {
  return { model, vazlat: uresMeresVazlat() };
}

/** Egy kattintás. A kész mérővonalat nem írja, falat nem hoz létre. */
export function meresKattintas(vazlat: MeresVazlat, pont: Pont): MeresVazlat {
  if (vazlat.zart || !pontJo(pont)) return vazlat;
  const kov = { x: pont.x, y: pont.y };
  if (vazlat.pontok.length === 0) return { pontok: [kov], zart: false };
  const utolso = vazlat.pontok[vazlat.pontok.length - 1];
  if (azonos(utolso, kov)) return vazlat;
  if (vazlat.pontok.length >= 3 && azonos(vazlat.pontok[0], kov)) {
    return { pontok: vazlat.pontok, zart: true };
  }
  return { pontok: [...vazlat.pontok, kov], zart: false };
}

export function meresKattint(munka: MeresMunka, pont: Pont): MeresMunka {
  return { model: munka.model, vazlat: meresKattintas(munka.vazlat, pont) };
}

/**
 * Enter lezárja a vázlatot. Kettőnél kevesebb ponton a munka változatlan.
 * A visszaadott modell új, a falak másolata a régié.
 */
export function meresLezar(vazlat: MeresVazlat): MeresLezaras | null {
  if (vazlat.pontok.length < 2) return null;
  const pontok = vazlat.pontok.map((pont) => ({ x: pont.x, y: pont.y }));
  if (vazlat.zart) {
    return { fajta: "terulet", pontok, felirat: meresFelirat("terulet", teruletM2(pontok)) };
  }
  if (pontok.length === 3) {
    return {
      fajta: "szog",
      pontok,
      felirat: meresFelirat("szog", szogFok(pontok[0], pontok[1], pontok[2])),
    };
  }
  const a = pontok[pontok.length - 2];
  const b = pontok[pontok.length - 1];
  return { fajta: "tavolsag", pontok, felirat: meresFelirat("tavolsag", tavolsagMm(a, b)) };
}

/** Élő felirat a még le nem zárt vonalon. Két pontnál a távolság. */
export function meresElonezet(vazlat: MeresVazlat): string {
  return meresLezar(vazlat)?.felirat ?? "";
}

export function meresElonezetRajz(vazlat: MeresVazlat): { felirat: string; hely: Pont } | null {
  const lezar = meresLezar(vazlat);
  if (!lezar?.felirat) return null;
  const hely = meresFeliratHelye(lezar);
  if (!hely) return null;
  return { felirat: lezar.felirat, hely };
}

export function meresEnter(munka: MeresMunka, id: string): MeresMunka {
  const lezar = meresLezar(munka.vazlat);
  if (!lezar) return munka;
  return {
    model: meresHozzaad(munka.model, { id, fajta: lezar.fajta, pontok: lezar.pontok }),
    vazlat: uresMeresVazlat(),
  };
}

/** A dupla kattintás ugyanazt a lezárást jelenti, mint az Enter. */
export function meresDupla(munka: MeresMunka, id: string): MeresMunka {
  return meresEnter(munka, id);
}

/** Félkész pontok eldobása. A modellt, tehát a falat nem módosítja. */
export function meresElvet(munka: MeresMunka): MeresMunka {
  return { model: munka.model, vazlat: uresMeresVazlat() };
}

export function meresHozzaad(model: BuildingModel, meres: Meres): BuildingModel {
  const masolat: Meres = {
    id: meres.id,
    fajta: meres.fajta,
    pontok: meres.pontok.map((pont) => ({ x: pont.x, y: pont.y })),
  };
  return { ...model, meresek: [...(model.meresek ?? []), masolat] };
}

export function meresTorol(model: BuildingModel, ids: readonly string[]): BuildingModel {
  if (!model.meresek || ids.length === 0) return model;
  const drop = new Set(ids);
  const meresek = model.meresek.filter((item) => !drop.has(item.id));
  if (meresek.length === model.meresek.length) return model;
  return { ...model, meresek };
}

/** A tárolt mérővonal felirata a bim/meres számításából. */
export function meresFelirata(meres: { fajta: MeresFajta; pontok: readonly Pont[] }): string {
  if (meres.fajta === "terulet") return meresFelirat("terulet", teruletM2(meres.pontok));
  if (meres.fajta === "szog") {
    if (meres.pontok.length < 3) return "";
    const n = meres.pontok.length;
    return meresFelirat("szog", szogFok(meres.pontok[n - 3], meres.pontok[n - 2], meres.pontok[n - 1]));
  }
  if (meres.pontok.length < 2) return "";
  const a = meres.pontok[meres.pontok.length - 2];
  const b = meres.pontok[meres.pontok.length - 1];
  return meresFelirat("tavolsag", tavolsagMm(a, b));
}

/** A felirat a vonal mellett, a terület a közepén, a szög a csúcsnál. */
export function meresFeliratHelye(meres: { fajta: MeresFajta; pontok: readonly Pont[] }): Pont | null {
  const pontok = meres.pontok;
  if (pontok.length < 2) return null;
  if (meres.fajta === "terulet" && pontok.length >= 3) return sulypont(pontok);
  if (meres.fajta === "szog" && pontok.length >= 3) {
    const n = pontok.length;
    return szogFele(pontok[n - 3], pontok[n - 2], pontok[n - 1], FELIRAT_MELLETT_MM);
  }
  const a = pontok[pontok.length - 2];
  const b = pontok[pontok.length - 1];
  const kozep = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
  const dx = b.x - a.x;
  const dy = b.y - a.y;
  const hossz = Math.hypot(dx, dy) || 1;
  return {
    x: kozep.x + (-dy / hossz) * FELIRAT_MELLETT_MM,
    y: kozep.y + (dx / hossz) * FELIRAT_MELLETT_MM,
  };
}

export function meresTalalat(
  meresek: readonly Meres[] | undefined,
  x: number,
  y: number,
  limit = MERES_TALALAT_MM,
): string | null {
  if (!meresek || !Number.isFinite(x) || !Number.isFinite(y)) return null;
  let best: { id: string; tavolsag: number } | null = null;
  for (const meres of meresek) {
    const n = meres.pontok.length;
    if (n < 2) continue;
    const szakasz = meres.fajta === "terulet" ? n : n - 1;
    for (let i = 0; i < szakasz; i += 1) {
      const a = meres.pontok[i];
      const b = meres.pontok[(i + 1) % n];
      const tavolsag = distancePointToSegment(x, y, a.x, a.y, b.x, b.y);
      if (tavolsag <= limit && (!best || tavolsag < best.tavolsag)) best = { id: meres.id, tavolsag };
    }
  }
  return best?.id ?? null;
}

function pontJo(pont: Pont | null | undefined): pont is Pont {
  return !!pont && Number.isFinite(pont.x) && Number.isFinite(pont.y);
}

function azonos(a: Pont, b: Pont): boolean {
  return Math.abs(a.x - b.x) <= EPS && Math.abs(a.y - b.y) <= EPS;
}

function sulypont(pontok: readonly Pont[]): Pont {
  let x = 0;
  let y = 0;
  for (const pont of pontok) {
    x += pont.x;
    y += pont.y;
  }
  return { x: x / pontok.length, y: y / pontok.length };
}

function szogFele(a: Pont, csucs: Pont, c: Pont, tav: number): Pont {
  let ux = a.x - csucs.x;
  let uy = a.y - csucs.y;
  let vx = c.x - csucs.x;
  let vy = c.y - csucs.y;
  const lu = Math.hypot(ux, uy) || 1;
  const lv = Math.hypot(vx, vy) || 1;
  ux /= lu;
  uy /= lu;
  vx /= lv;
  vy /= lv;
  let bx = ux + vx;
  let by = uy + vy;
  const lb = Math.hypot(bx, by);
  if (lb < 1e-6) return { x: csucs.x - uy * tav, y: csucs.y + ux * tav };
  return { x: csucs.x + (bx / lb) * tav, y: csucs.y + (by / lb) * tav };
}
