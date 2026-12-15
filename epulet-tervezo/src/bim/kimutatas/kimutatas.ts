import { round2 } from "../../model/geometry";
import { quantities } from "../../model/quantities";
import type { BuildingModel, Discipline, QuantityLine } from "../../model/types";

/**
 * BIM mennyiségkimutatás a meglévő QuantityLine sorokból.
 * Egy csoport azonos szakág, helyiség, céges eszköz (eszkozId) és mértékegység.
 * A közös fal a mennyiségfüggvény helyiség-szövegén marad, nem számolódik kétszer.
 * Nyomvonalak helyiség nélkül üres roomName-mel kerülnek külön csoportba.
 * A lépcső, pillér, falállapot, réteg, berendezés és konszignáció a `lines`
 * tömbben utazik a kalkuláció felé. A szakágtábla sorrendje ezeket nem listázza,
 * mert a tervezőnek külön blokkja van rájuk: a fal m² így nem jelenik meg kétszer.
 */

export const SZAKAG_SORREND: readonly Discipline[] = [
  "FALAZAT",
  "SZARAZEPITES",
  "NYILASZARO",
  "FESTES",
  "BURKOLAS",
  "VILLAMOS",
  "GEPESZET",
  "TETO",
];

export type MennyisegEgyseg = QuantityLine["unit"];

export interface KimutatasCsoport {
  discipline: QuantityLine["discipline"];
  roomName: string;
  eszkozId: number | null;
  unit: MennyisegEgyseg;
  quantity: number;
  lines: QuantityLine[];
}

export interface MertekOsszeg {
  unit: MennyisegEgyseg;
  quantity: number;
}

export interface SzakagKimutatas {
  discipline: Discipline;
  csoportok: KimutatasCsoport[];
  mertekek: MertekOsszeg[];
}

export interface HelyisegKimutatas {
  roomName: string;
  csoportok: KimutatasCsoport[];
}

export interface BimKimutatas {
  lines: QuantityLine[];
  csoportok: KimutatasCsoport[];
  szakagok: SzakagKimutatas[];
  helyisegek: HelyisegKimutatas[];
}

const EGYSEG_SORREND: readonly MennyisegEgyseg[] = ["m2", "m3", "m", "db"];

export function bimKimutatas(
  model: BuildingModel,
  names?: Readonly<Record<string, string>>,
  eszkozNevek?: Readonly<Record<number, string>>,
): BimKimutatas {
  const lines = quantities(model, names, eszkozNevek);
  const grouped = new Map<string, KimutatasCsoport>();

  for (const line of lines) {
    const key = groupKey(line);
    const existing = grouped.get(key);
    if (existing) {
      existing.lines.push(line);
      continue;
    }
    grouped.set(key, {
      discipline: line.discipline,
      roomName: line.roomName,
      eszkozId: line.eszkozId,
      unit: line.unit,
      quantity: 0,
      lines: [line],
    });
  }

  const csoportok = [...grouped.values()];
  for (const csoport of csoportok) {
    csoport.quantity = osszeg(csoport.lines);
  }

  const szakagok: SzakagKimutatas[] = [];
  for (const discipline of SZAKAG_SORREND) {
    const rows = csoportok.filter((row) => row.discipline === discipline);
    if (rows.length === 0) continue;
    szakagok.push({
      discipline,
      csoportok: rows,
      mertekek: mertekekFor(lines.filter((line) => line.discipline === discipline)),
    });
  }

  const roomOrder: string[] = [];
  const byRoom = new Map<string, KimutatasCsoport[]>();
  for (const csoport of csoportok) {
    const list = byRoom.get(csoport.roomName);
    if (list) {
      list.push(csoport);
      continue;
    }
    byRoom.set(csoport.roomName, [csoport]);
    roomOrder.push(csoport.roomName);
  }

  const helyisegek: HelyisegKimutatas[] = roomOrder.map((roomName) => ({
    roomName,
    csoportok: byRoom.get(roomName) ?? [],
  }));

  return { lines, csoportok, szakagok, helyisegek };
}

/** Szakág összeg egy mértékegységre. Hiányzó szakágnál 0. */
export function szakagMennyiseg(
  report: BimKimutatas,
  discipline: Discipline,
  unit: MennyisegEgyseg,
): number {
  const szakag = report.szakagok.find((item) => item.discipline === discipline);
  return szakag?.mertekek.find((item) => item.unit === unit)?.quantity ?? 0;
}

function groupKey(line: QuantityLine): string {
  return JSON.stringify([line.discipline, line.roomName, line.eszkozId, line.unit]);
}

function osszeg(lines: readonly QuantityLine[]): number {
  return round2(lines.reduce((sum, line) => sum + line.quantity, 0));
}

function mertekekFor(lines: readonly QuantityLine[]): MertekOsszeg[] {
  const totals = new Map<MennyisegEgyseg, number>();
  for (const line of lines) {
    totals.set(line.unit, (totals.get(line.unit) ?? 0) + line.quantity);
  }
  return EGYSEG_SORREND.filter((unit) => totals.has(unit)).map((unit) => ({
    unit,
    quantity: round2(totals.get(unit) ?? 0),
  }));
}
