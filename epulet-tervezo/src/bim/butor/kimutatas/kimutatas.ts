import type { Discipline } from "../../../model/types";

/**
 * Bútormennyiség a modell opcionális `butorok` tömbjéből.
 * A `Discipline` zárt unió (FALAZAT…TETO). A "BERENDEZES" string nem tehető bele:
 * a `Record<Discipline, …>` fogyasztók hiányzó kulcsra törnének. Ezért a szakág
 * csak ezen a soron él stringként, a címke "Berendezés" előtagot kap, az egység db.
 * Fajtánként egy sor, a mennyiség a darabszám. Az eszkozId csak akkor marad meg,
 * ha a fajta minden példánya ugyanazt viseli.
 */

export const BUTOR_FAJTAK = [
  "AGY",
  "KANAPE",
  "SZEKRENY",
  "LAMPATEST",
  "ASZTAL",
  "SZEK",
  "KAD",
  "SAROKKAD",
  "FALIWC",
  "ALLOWC",
  "ZUHANYZO",
  "FURDOBUTOR",
  "KEZMOSO",
  "DUPLAKEZMOSO",
  "CSAP",
  "ALSOSZEKRENY",
  "FELSOSZEKRENY",
  "KAMRASZEKRENY",
  "MUNKALAP",
  "MOSOGATO",
  "TUZHELY",
  "SUTO",
  "HUTO",
  "MOSOGATOGEP",
  "PARAELSZIVO",
] as const;

export type ButorFajta = (typeof BUTOR_FAJTAK)[number];

/** A kimutatás a lerakott bútorból ezeket a mezőket olvassa. */
export interface KimutathatoButor {
  id: string;
  kind: ButorFajta;
  eszkozId: number | null;
  x: number;
  y: number;
  widthMm: number;
  depthMm: number;
  heightMm: number;
  rotationDeg: number;
}

export interface ButorMennyisegSor {
  discipline: "BERENDEZES";
  roomName: string;
  eszkozId: number | null;
  unit: "db";
  quantity: number;
  label: string;
}

const FAJTA_CIMKE: Record<ButorFajta, string> = {
  AGY: "Ágy",
  KANAPE: "Kanapé",
  SZEKRENY: "Szekrény",
  LAMPATEST: "Lámpa",
  ASZTAL: "Asztal",
  SZEK: "Szék",
  KAD: "Kád",
  SAROKKAD: "Sarokkád",
  FALIWC: "Fali WC",
  ALLOWC: "Álló WC",
  ZUHANYZO: "Zuhanyzó",
  FURDOBUTOR: "Fürdőszoba tároló",
  KEZMOSO: "Kézmosó",
  DUPLAKEZMOSO: "Dupla kézmosó",
  CSAP: "Csap",
  ALSOSZEKRENY: "Alsó szekrény",
  FELSOSZEKRENY: "Felső szekrény",
  KAMRASZEKRENY: "Álló kamraszekrény",
  MUNKALAP: "Konyhapult",
  MOSOGATO: "Mosogató",
  TUZHELY: "Tűzhely",
  SUTO: "Sütő",
  HUTO: "Hűtő",
  MOSOGATOGEP: "Mosogatógép",
  PARAELSZIVO: "Páraelszívó",
};

/** Hamis, amíg a "BERENDEZES" nincs a zárt Discipline unióban. Akkor a címke előtagja elhagyható. */
const SZAKAG_A_UNIONBAN: "BERENDEZES" extends Discipline ? true : false = false;

const ELŐTAG = "Berendezés";

export function butorMennyisegek(model: { butorok?: readonly KimutathatoButor[] | null }): ButorMennyisegSor[] {
  const items = (model.butorok ?? []).filter((item): item is KimutathatoButor => isButorFajta(item?.kind));
  const groups = new Map<ButorFajta, KimutathatoButor[]>();
  for (const item of items) {
    const list = groups.get(item.kind);
    if (list) list.push(item);
    else groups.set(item.kind, [item]);
  }

  const lines: ButorMennyisegSor[] = [];
  for (const kind of BUTOR_FAJTAK) {
    const group = groups.get(kind);
    if (!group || group.length === 0) continue;
    lines.push({
      discipline: "BERENDEZES",
      roomName: "",
      eszkozId: kozosEszkozId(group),
      unit: "db",
      quantity: group.length,
      label: cimke(kind, group),
    });
  }
  return lines;
}

function isButorFajta(kind: unknown): kind is ButorFajta {
  return typeof kind === "string" && (BUTOR_FAJTAK as readonly string[]).includes(kind);
}

function kozosEszkozId(group: readonly KimutathatoButor[]): number | null {
  const first = szamVagyNull(group[0]?.eszkozId);
  for (const item of group) {
    if (szamVagyNull(item.eszkozId) !== first) return null;
  }
  return first;
}

function szamVagyNull(value: number | null | undefined): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function cimke(kind: ButorFajta, group: readonly KimutathatoButor[]): string {
  const note = meretMegjegyzes(kind, group);
  if (SZAKAG_A_UNIONBAN) return note;
  return `${ELŐTAG} ${note}`;
}

/** Közös alaprajzi méret: „Ágy 2000×1600”. Eltérő méretnél csak a fajta neve. */
function meretMegjegyzes(kind: ButorFajta, group: readonly KimutathatoButor[]): string {
  const name = FAJTA_CIMKE[kind];
  const width = group[0]?.widthMm;
  const depth = group[0]?.depthMm;
  if (
    typeof width === "number" &&
    typeof depth === "number" &&
    Number.isFinite(width) &&
    Number.isFinite(depth) &&
    group.every((item) => item.widthMm === width && item.depthMm === depth)
  ) {
    return `${name} ${width}×${depth}`;
  }
  return name;
}
