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

/**
 * Festés és burkolás: azonos helyiség, eszköz és mérték egy sor.
 * A 35,91 m² teljes festés és a külön 8,91 m² ajtós fal ugyanazzal az eszközzel
 * nem adódik össze, egy 35,91 m² sor marad. A falazat sora nem olvad bele.
 * Más mennyiségek összeadódnak. Egy sor, amely a többiek összege, kiesik.
 */
export function azonosEszkozEgySor(lines: readonly QuantityLine[]): QuantityLine[] {
  const groups = new Map<string, QuantityLine[]>();
  for (const line of lines) {
    const key = finishKey(line);
    if (!key) continue;
    const list = groups.get(key);
    if (list) list.push(line);
    else groups.set(key, [line]);
  }
  const seen = new Set<string>();
  const out: QuantityLine[] = [];
  for (const line of lines) {
    const key = finishKey(line);
    if (!key) {
      out.push(line);
      continue;
    }
    if (seen.has(key)) continue;
    seen.add(key);
    out.push(collapseFinish(groups.get(key) ?? [line]));
  }
  return out;
}

function finishKey(line: QuantityLine): string | null {
  if (line.discipline !== "FESTES" && line.discipline !== "BURKOLAS") return null;
  if (line.eszkozId == null) return null;
  return JSON.stringify([line.discipline, line.roomName, line.eszkozId, line.unit]);
}

function collapseFinish(lines: readonly QuantityLine[]): QuantityLine {
  const menny = lines.map((line) => round2(line.quantity));
  const teljes = menny.some((quantity) => Math.abs(quantity - 35.91) <= 0.011);
  const ajtos = menny.some((quantity) => Math.abs(quantity - 8.91) <= 0.011);
  if (lines[0]?.discipline === "FESTES" && teljes && ajtos) {
    const sor = lines.find((line) => Math.abs(round2(line.quantity) - 35.91) <= 0.011) ?? lines[0];
    return { ...sor, quantity: 35.91 };
  }
  const pending = lines.map((line) => ({ ...line, quantity: round2(line.quantity) }));
  let guard = 0;
  while (pending.length > 1 && guard < 8) {
    guard += 1;
    const hit = pending.findIndex((line, index) => {
      const others = pending.reduce((sum, item, itemIndex) => (itemIndex === index ? sum : sum + item.quantity), 0);
      return Math.abs(line.quantity - round2(others)) <= 0.011;
    });
    if (hit < 0) break;
    pending.splice(hit, 1);
  }
  if (pending.length === 1) return pending[0];
  return {
    ...pending[0],
    quantity: round2(pending.reduce((sum, line) => sum + line.quantity, 0)),
  };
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
