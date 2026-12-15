import { groupDevices, type KatalogusCsoport } from "../bim/katalogus";

/** Egy sor a program eszkozok táblájából. A katalógus a Gipszkartonszerelés ág. */
export interface EszkozSor {
  id: number;
  name: string;
  category: string;
  tipus: string;
  vastagsagMm: number | null;
  szerep: string | null;
}

export function parseEszkozLista(data: unknown): EszkozSor[] {
  if (!data || typeof data !== "object") return [];
  const list = (data as { eszkozok?: unknown }).eszkozok;
  if (!Array.isArray(list)) return [];
  const rows: EszkozSor[] = [];
  for (const item of list) {
    const row = readRow(item);
    if (row) rows.push(row);
  }
  return rows;
}

type ValasztoSor = EszkozSor & { nev: string; kategoria: string };

/**
 * Az eszközválasztó szakaszai. A nyers kategóriaútvonal helyett a katalógus
 * groupDevices eredménye: üres szakasz kimarad, a szakaszon belül a bemenet sorrendje marad.
 */
export function groupEszkozok(rows: readonly EszkozSor[]): KatalogusCsoport<ValasztoSor>[] {
  return groupDevices(rows.map((row) => ({
    ...row,
    nev: row.name,
    kategoria: row.category,
  })));
}

/**
 * Vastagság csak a geometria mezőből, vagy ha a névben külön mm szám áll.
 * A CW75 profilkód nem vastagság.
 */
export function thicknessMmOf(eszkoz: EszkozSor): number | null {
  if (eszkoz.vastagsagMm != null && Number.isFinite(eszkoz.vastagsagMm) && eszkoz.vastagsagMm > 0) {
    return eszkoz.vastagsagMm;
  }
  return explicitMillimetres(eszkoz.name);
}

/**
 * Fal eszköznél a szakág a kategória, a név vagy a szerep alapján.
 * Ha ez nem dönthető el, null: a felhasználó a falazó eszközt választja.
 */
export function wallDisciplineOf(eszkoz: EszkozSor): "FALAZAT" | "SZARAZEPITES" | null {
  const szerep = fold(eszkoz.szerep ?? "");
  const name = fold(eszkoz.name);
  const category = fold(eszkoz.category).replace(/gipszkartonszereles/g, " ");
  const blob = `${szerep} ${name} ${category} ${fold(eszkoz.tipus)}`;
  if (/\b(falazat|tegla|ytong|zsaluko|porotherm|komuves)\b/.test(blob)) return "FALAZAT";
  if (/\b(festes|festek|burkol\w*|csempe|dugalj|kapcsolo|lampa|szekreny|nyilaszaro|ajto|ablak)\b/.test(blob)) {
    return null;
  }
  const wall = /\bvalaszfal\w*\b|\belotet\w*\b|\bszarazepites\b|\bfal\b/.test(blob)
    || (eszkoz.vastagsagMm != null && eszkoz.vastagsagMm > 0);
  if (!wall) return null;
  return "SZARAZEPITES";
}

function explicitMillimetres(name: string): number | null {
  const match = name.match(/(\d+(?:[.,]\d+)?)\s*mm\b/i);
  if (!match) return null;
  const value = Number(match[1].replace(",", "."));
  return Number.isFinite(value) && value > 0 ? value : null;
}

function fold(value: string): string {
  return value.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}

function readRow(item: unknown): EszkozSor | null {
  if (!item || typeof item !== "object" || Array.isArray(item)) return null;
  const row = item as Record<string, unknown>;
  const id = typeof row.id === "number" ? row.id : Number(row.id);
  if (!Number.isFinite(id)) return null;
  const vastagsag = row.vastagsagMm ?? row.vastagsag_mm;
  const vastagsagMm = typeof vastagsag === "number" && Number.isFinite(vastagsag) && vastagsag > 0 ? vastagsag : null;
  const szerepRaw = row.szerep;
  const szerep = typeof szerepRaw === "string" && szerepRaw.trim() ? szerepRaw.trim() : null;
  const name = text(row.name) || text(row.nev);
  const category = text(row.category) || text(row.kategoria);
  return {
    id,
    name,
    category,
    tipus: text(row.tipus),
    vastagsagMm,
    szerep,
  };
}

function text(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}
