/**
 * Nyomtatható alaprajzlap. Tiszta függvény: a modell milliméteréből SVG szöveg,
 * a háttér rasztere nélkül. A felirat papírarány, 1:50 vagy 1:100.
 * A mennyiséget nem számolja: a hívó kész sorait írja a táblába.
 * Ami az első oldal felirata fölötti sávjába nem fér, ugyanannak a fájlnak a második oldalára kerül.
 */
import { planSymbol } from "../bim/butor/jel";
import { teglalapSarkok } from "../bim/gepeszet/szerelveny";
import { sugo } from "../bim/sugo";
import { MINDEN_RETEG_LATHATO, RETEGEK, type RetegLathatosag } from "../bim/szint";
import { segmentFootprint, wallFootprints, wallSegments } from "../model/geometry";
import { roofPlanRect, roomsForRoof } from "../model/roof";
import { detectRooms } from "../model/rooms";
import type { BuildingModel, Opening, Point, Room, Route, Surface, Wall } from "../model/types";
import { metszetRajzok, type MetszetVonal } from "../bim/metszet";
import { tengelyKotak, tengelyVonalak, type TengelyVonal } from "../bim/tengely";
import { helyisegBelyegSorok } from "./helyisegBelyeg";
import { kotaRajzok } from "./lapNezet";
import { lepcsoRajz, pillerRajz } from "./szerkezet";

const LAP_SZELES = 297;
const LAP_MAGAS = 210;
const KERET = 6;
/** Feliratmező a kereten belül, alul: négy sor. */
const FELIRAT_SOR = 4.1;
const FELIRAT_BELUL = 1.8;
const FELIRAT_MAGAS = FELIRAT_BELUL * 2 + FELIRAT_SOR * 4;
const FELIRAT_X = KERET + 0.8;
const FELIRAT_Y = LAP_MAGAS - KERET - 0.6 - FELIRAT_MAGAS;
const FELIRAT_W = LAP_SZELES - FELIRAT_X - (KERET + 0.8);
const RAJZ_X = 12;
const RAJZ_Y = 14;
const RAJZ_W = LAP_SZELES - 24;
const RAJZ_H = FELIRAT_Y - 2 - RAJZ_Y;
/** A kótafelirat ennyi papírmillimétert kér a befoglalón kívül, körben. */
const KOTA_MARGO = 4;

/** A4 fekvő hasznos mező, papír-milliméter. A terv és a külső kóta ebbe férjen. */
export const LAP_HASZNOS_MM = {
  szeles: RAJZ_W - KOTA_MARGO * 2,
  magas: RAJZ_H - KOTA_MARGO * 2,
};

const VONAL = "#2a2a2a";
const FAL = "#3a3a3a";
const KOTA = "#4d5c6a";
const KERET_SZIN = "#b0b0b0";
const VILLAMOS_SZIN = "#6b4e16";
const TETO_SZIN = "#5c5346";
const JEL_MM = 180;

export interface LapBemenet {
  szintNev: string;
  model: BuildingModel;
  /** Nézet → Kóták. Kikapcsolva a kótafeliratok nem kerülnek a lapra. */
  kotak: boolean;
  /**
   * Háttérkalibráció, milliméter/képpont. A kép nem kerül a lapra,
   * és a felirat sem ezt írja ki: a lap papírarányt mutat.
   */
  mmPerPixel?: number | null;
  roomNames?: Readonly<Record<string, string>>;
  /**
   * Nézet → Rétegek. A kulcs a tervezőé: FAL, NYILAS, FELULET, VILLAMOS, GEPESZET, TETO, BERENDEZES.
   * BERENDEZES a bútor, a lépcső és a pillér. Ha hiányzik, mind be van kapcsolva, ahogy a nézet alapból mutatja.
   */
  retegek?: Partial<RetegLathatosag>;
  /**
   * A hívó ISO napja, YYYY-MM-DD. Ha hiányzik vagy nem ilyen alakú, a feliratmező
   * dátumhelye üres. A lap nem olvassa a gépidőt.
   */
  datum?: string | null;
  /**
   * A kiosztott felület neve az eszköz `name` mezője, az `eszkozId` szerint.
   * Név nélkül a jegyzék padló- és falcellája üres.
   */
  eszkozok?: readonly { id: number; name: string }[];
  /**
   * A hívó kész mennyiségsorai. A lap nem mér újra. Hiányzó vagy üres tömb:
   * nincs mennyiségtábla, a rajz és a felirat a régi lap.
   * A felirat fölötti sávba férő sorok az első oldalon maradnak. A többi
   * ugyanennek az SVG-nek a második oldalára kerül, a rajz méretaránya nélkül.
   */
  quantityRows?: readonly LapMennyisegSor[];
  /**
   * A szint metszetvonalai. Hiányzó lista: a lap a régi rajz.
   * A vonal és a jel (M1) a papírra kerül, a mennyiséget nem változtatja.
   */
  metszet?: readonly MetszetVonal[];
  /**
   * A szint belmagassága, milliméter. Hiányzó vagy rossz érték 2700.
   * A bélyeg harmadik sora és a jegyzék Belmagasság cellája ezt írja.
   */
  belmagassagMm?: number;
}

/** A lap táblájának egy sora. A szám és az egység már szöveg, a lap nem kerekít újra. */
export interface LapMennyisegSor {
  label: string;
  quantity: string;
  unit: string;
}

interface Transzform {
  s: number;
  ox: number;
  oy: number;
}

interface Keret {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

type Elem =
  | { tipus: "polygon"; pontok: Point[]; fill: string; stroke: string | null; vastagsag: number; attrs: string; vonalminta?: string }
  | { tipus: "vonal"; a: Point; b: Point; stroke: string; vastagsag: number; attrs: string }
  | { tipus: "iv"; sarka: Point; zart: Point; nyitott: Point; borites: Point[]; attrs: string }
  | { tipus: "kor"; c: Point; r: number; attrs: string; szin?: string; kitoltes?: string }
  | { tipus: "jel"; c: Point; orientation: "H" | "V" }
  | { tipus: "szoveg"; c: Point; text: string; meret: number; horgony: "middle" | "start"; forgatas: number; attrs: string; halo: boolean; eltolasY?: number };

/**
 * 1:50, ha a modell-milliméter befoglalója elfér a hasznos mezőben, különben 1:100.
 * 1 mm a papíron = ennyi milliméter a tervben.
 */
export function lapArany(szelesMm: number, magasMm: number): 50 | 100 {
  const szeles = Number.isFinite(szelesMm) && szelesMm > 0 ? szelesMm : 0;
  const magas = Number.isFinite(magasMm) && magasMm > 0 ? magasMm : 0;
  if (szeles / 50 <= LAP_HASZNOS_MM.szeles && magas / 50 <= LAP_HASZNOS_MM.magas) return 50;
  return 100;
}

/** A szint nevéből fájlnév, például Földszint → foldszint-lap.svg. */
export function lapFajlnev(szintNev: string): string {
  const slug = szintNev
    .toLowerCase()
    .replace(/á/g, "a")
    .replace(/é/g, "e")
    .replace(/í/g, "i")
    .replace(/ó|ö|ő/g, "o")
    .replace(/ú|ü|ű/g, "u")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  return `${slug || "szint"}-lap.svg`;
}

const FAL_CIM: Record<string, string> = {
  FALAZAT: "Falazat",
  SZARAZEPITES: "Szárazépítés",
};

/** Ezek a mentett sorok már nem a fal m² képlete. A lap csak kiírja őket. */
const EXTRA_SZAKAG = new Set(["KONSZIGNACIO", "BERENDEZES", "LEPCSO", "PILLER", "FALALLAPOT", "RETEGRAD"]);

const FAL_ALLAPOT = new Set(["Új fal", "Meglévő fal", "Bontandó fal"]);

/**
 * A panel már összesített fal- és szárazépítés m²-e, plusz a kész extra sorok.
 * Nem mér falat, és a berendezés darabját nem adja a falhoz.
 * Ha csak Új fal van, és az a Falazat vagy az egyetlen fal-m² értékével
 * 0,01-en belül egyezik, a lap nem írja ki kétszer ugyanazt a területet.
 */
export function lapMennyisegSorok(report: {
  szakagok: readonly { discipline: string; mertekek: readonly { unit: string; quantity: number }[] }[];
  lines: readonly { discipline: string; label: string; quantity: number; unit: string }[];
}): LapMennyisegSor[] {
  const rows: LapMennyisegSor[] = [];
  for (const szakag of report.szakagok) {
    const cim = FAL_CIM[szakag.discipline];
    if (!cim) continue;
    for (const mertek of szakag.mertekek) {
      if (mertek.unit !== "m2" || !Number.isFinite(mertek.quantity)) continue;
      rows.push({ label: cim, quantity: mertek.quantity.toFixed(2), unit: "m²" });
    }
  }
  for (const line of report.lines) {
    if (!EXTRA_SZAKAG.has(line.discipline) || !Number.isFinite(line.quantity)) continue;
    const label = typeof line.label === "string" ? line.label.trim() : "";
    if (!label) continue;
    rows.push({
      label,
      quantity: mennyisegSzam(line.quantity, line.unit),
      unit: egysegSzoveg(line.unit),
    });
  }
  return azonosUjFalKimarad(rows);
}

/**
 * A Falazat és az Új fal ugyanaz a nettó terület, ha minden fal új.
 * Meglévő vagy bontandó nem nulla sor mellett minden állapot megmarad.
 * A sorok nem adódnak össze: két fal-m² mellé az Új fal is kimegy.
 */
function azonosUjFalKimarad(rows: readonly LapMennyisegSor[]): LapMennyisegSor[] {
  const allapot = rows.filter((row) => FAL_ALLAPOT.has(row.label));
  const uj = allapot.filter((row) => row.label === "Új fal");
  const masAllapot = allapot.some((row) => row.label !== "Új fal" && !nullaMennyiseg(row.quantity));
  if (masAllapot || uj.length !== 1) return [...rows];
  const ujMenny = mennyisegErtek(uj[0].quantity);
  const fal = egyetlenFalM2(rows);
  if (ujMenny === null || fal === null || Math.abs(ujMenny - fal) > 0.01 + 1e-9) return [...rows];
  return rows.filter((row) => row !== uj[0]);
}

/** Falazat, vagy ha az nincs, az egyetlen szárazépítés m². Két ilyen sor nincs referencia. */
function egyetlenFalM2(rows: readonly LapMennyisegSor[]): number | null {
  const falak = rows.filter((row) => (row.label === "Falazat" || row.label === "Szárazépítés") && row.unit === "m²");
  if (falak.length !== 1) return null;
  return mennyisegErtek(falak[0].quantity);
}

function mennyisegErtek(value: string): number | null {
  const text = value.trim().replace(/\s/g, "").replace(",", ".");
  if (!text) return null;
  const n = Number(text);
  return Number.isFinite(n) ? n : null;
}

function nullaMennyiseg(value: string): boolean {
  const n = mennyisegErtek(value);
  return n !== null && Math.abs(n) <= 1e-9;
}

function mennyisegSzam(quantity: number, unit: string): string {
  if (unit === "db") return Number.isInteger(quantity) ? String(quantity) : quantity.toFixed(2);
  if (unit === "m3") return quantity.toFixed(3);
  return quantity.toFixed(2);
}

function egysegSzoveg(unit: string): string {
  if (unit === "m2") return "m²";
  if (unit === "m3") return "m³";
  return unit;
}

/** Fehér lap, keret, feliratmező és a nézetben látható vonalrajz. A raszter kimarad. */
export function lapSvg(input: LapBemenet): string {
  const elemek = gyujt(input);
  const keret = hatar(elemek);
  const helyezes = keret ? illeszt(keret) : null;
  const arany = helyezes?.arany ?? lapArany(0, 0);
  const jegyzek = helyisegJegyzek(input);
  const mennyiseg = lapraIrandoSorok(input.quantityRows);
  const rajz = helyezes ? papirHatar(elemek, helyezes.tr) : null;
  const sorok = [
    `<rect width="${LAP_SZELES}" height="${LAP_MAGAS}" fill="#ffffff"/>`,
    lapKeret(),
  ];
  if (helyezes) sorok.push(...elemek.map((elem) => rajzol(elem, helyezes.tr)));
  let jegyzekAlja: number | null = null;
  if (jegyzek.length > 0) {
    const blokk = jegyzekSvg(jegyzek, rajz);
    jegyzekAlja = blokk.alja;
    sorok.push(blokk.svg);
  }
  const tabla = mennyiseg.length > 0 ? mennyisegElsoOldal(mennyiseg, rajz, jegyzekAlja) : { svg: "", maradek: [] as LapMennyisegSor[] };
  if (tabla.svg) sorok.push(tabla.svg);
  if (elemek.length === 0 && jegyzek.length === 0) {
    sorok.push(
      `<text x="${LAP_SZELES / 2}" y="${LAP_MAGAS / 2}" text-anchor="middle" font-size="4.2" fill="#5c656e" data-szerep="ures">${xml(sugo.uresTerv)}</text>`,
    );
  }
  sorok.push(feliratmezo(input.szintNev, arany, lapDatum(input.datum)));
  if (tabla.maradek.length > 0) sorok.push(mennyisegMasodikOldal(input.szintNev, tabla.maradek));
  const magas = tabla.maradek.length > 0 ? LAP_MAGAS * 2 : LAP_MAGAS;
  sorok.unshift(
    `<svg xmlns="http://www.w3.org/2000/svg" width="${LAP_SZELES}mm" height="${magas}mm" viewBox="0 0 ${LAP_SZELES} ${magas}" font-family="sans-serif">`,
  );
  sorok.push("</svg>");
  return sorok.join("");
}

function lapKeret(): string {
  return `<rect x="${KERET}" y="${KERET}" width="${szam(LAP_SZELES - KERET * 2)}" height="${szam(LAP_MAGAS - KERET * 2)}" fill="none" stroke="${KERET_SZIN}" stroke-width="0.35"/>`;
}

/** A méretarány szövege egy helyen áll: a feliratmezőben. */
function feliratmezo(szintNev: string, arany: 50 | 100, datum: string): string {
  const sorok = [
    { szerep: "felirat-cim", szoveg: "Alaprajz" },
    { szerep: "felirat-szint", szoveg: szintCim(szintNev) },
    { szerep: "felirat-arany", szoveg: `Méretarány 1:${arany}` },
    { szerep: "felirat-datum", szoveg: datum },
  ];
  const x = FELIRAT_X + 2.2;
  const vonalak = [
    `<g data-szerep="feliratmezo">`,
    `<rect x="${szam(FELIRAT_X)}" y="${szam(FELIRAT_Y)}" width="${szam(FELIRAT_W)}" height="${szam(FELIRAT_MAGAS)}" fill="#ffffff" stroke="${KERET_SZIN}" stroke-width="0.3"/>`,
  ];
  sorok.forEach((sor, index) => {
    const y = FELIRAT_Y + FELIRAT_BELUL + 3.2 + index * FELIRAT_SOR;
    vonalak.push(
      `<text data-szerep="${sor.szerep}" x="${szam(x)}" y="${szam(y)}" font-size="3.2" fill="#24303a">${xml(sor.szoveg)}</text>`,
    );
  });
  vonalak.push("</g>");
  return vonalak.join("");
}

function lapDatum(datum: string | null | undefined): string {
  if (typeof datum !== "string") return "";
  const nap = datum.trim();
  return /^\d{4}-\d{2}-\d{2}$/.test(nap) ? nap : "";
}

function szintCim(nev: string): string {
  const cim = nev.trim();
  return cim || "Szint";
}

/** Hiányzó kulcs a nézet alapja: be. A felületnek nincs vonala a lapon. */
function nezetRetegek(input: LapBemenet): RetegLathatosag {
  const next: RetegLathatosag = { ...MINDEN_RETEG_LATHATO };
  if (!input.retegek) return next;
  for (const kulcs of RETEGEK) {
    const ertek = input.retegek[kulcs];
    if (typeof ertek === "boolean") next[kulcs] = ertek;
  }
  return next;
}

interface JegyzekSor {
  id: string;
  nev: string;
  terulet: string;
  padlo: string;
  fal: string;
  belmagassag: string;
}

const JEGYZEK_OSZLOP = [
  { id: "helyiseg", cim: "Helyiség", dx: 0 },
  { id: "terulet", cim: "Terület m²", dx: 36 },
  { id: "padlo", cim: "Padló", dx: 64 },
  { id: "fal", cim: "Fal", dx: 108 },
  { id: "belmagassag", cim: "Belmagasság", dx: 140 },
] as const;

const JEGYZEK_SZELES = 178;

/** Zárt helyiségek. A terület a helyiségmodul száma, két tizedre. A padló és a fal a kiosztott eszköz neve. */
function helyisegJegyzek(input: LapBemenet): JegyzekSor[] {
  const nevek = eszkozNevMap(input.eszkozok);
  return detectRooms(input.model)
    .filter((szoba) => szoba.polygon.length >= 3 && Number.isFinite(szoba.areaM2))
    .map((szoba) => {
      const nev = input.roomNames?.[szoba.id]?.trim() || szoba.name;
      const belyeg = helyisegBelyegSorok(nev, szoba.areaM2, input.belmagassagMm);
      return {
        id: szoba.id,
        nev: belyeg[0],
        terulet: szoba.areaM2.toFixed(2),
        padlo: feluletFelirat(input.model, szoba.id, "PADLO", nevek),
        fal: feluletFelirat(input.model, szoba.id, "FAL", nevek),
        belmagassag: belyeg[2],
      };
    });
}

function eszkozNevMap(eszkozok: LapBemenet["eszkozok"]): Map<number, string> {
  const map = new Map<number, string>();
  if (!eszkozok) return map;
  for (const eszkoz of eszkozok) {
    if (!eszkoz || typeof eszkoz.id !== "number" || !Number.isFinite(eszkoz.id)) continue;
    const nev = typeof eszkoz.name === "string" ? eszkoz.name.trim() : "";
    if (nev) map.set(eszkoz.id, nev);
  }
  return map;
}

/** A felület modul kiosztása. Név nélkül, vagy felület nélkül, a cella üres. */
function feluletFelirat(
  model: BuildingModel,
  roomId: string,
  kind: "PADLO" | "FAL",
  nevek: ReadonlyMap<number, string>,
): string {
  const talalt: string[] = [];
  for (const surface of feluletek(model)) {
    if (surface.roomId !== roomId || surface.kind !== kind) continue;
    if (surface.discipline !== "FESTES" && surface.discipline !== "BURKOLAS") continue;
    if (typeof surface.eszkozId !== "number" || !Number.isFinite(surface.eszkozId)) continue;
    const nev = nevek.get(surface.eszkozId);
    if (!nev || talalt.includes(nev)) continue;
    talalt.push(nev);
  }
  return talalt.join(", ");
}

function feluletek(model: BuildingModel): readonly Surface[] {
  const lista = model.surfaces;
  return Array.isArray(lista) ? lista : [];
}

function papirHatar(elemek: Elem[], tr: Transzform): Keret | null {
  const modell = hatar(elemek);
  if (!modell) return null;
  const a = hely(tr, { x: modell.minX, y: modell.minY });
  const b = hely(tr, { x: modell.maxX, y: modell.maxY });
  return {
    minX: Math.min(a.x, b.x),
    minY: Math.min(a.y, b.y),
    maxX: Math.max(a.x, b.x),
    maxY: Math.max(a.y, b.y),
  };
}

const JEGYZEK_SOR = 4.4;

/** A jegyzék papírmilliméterben áll, a rajz befoglalóján kívül, a feliratmező fölött. A méretarányt nem módosítja. */
function jegyzekSvg(sorok: readonly JegyzekSor[], rajz: Keret | null): { svg: string; alja: number } {
  const belsoBal = KERET + 3;
  const belsoJobb = LAP_SZELES - KERET - 3;
  const belsoTeto = 12;
  const belsoAlj = FELIRAT_Y - 1.2;
  const blokkMagas = (sorok.length + 2) * JEGYZEK_SOR;
  let x = belsoBal;
  let y = belsoTeto + 3.2;
  if (rajz) {
    const jobb = belsoJobb - rajz.maxX;
    const lent = belsoAlj - rajz.maxY;
    if (jobb >= JEGYZEK_SZELES + 4) {
      x = rajz.maxX + 4;
      y = Math.max(belsoTeto + 3.2, rajz.minY + 3.2);
    } else if (lent >= blokkMagas) {
      x = Math.max(belsoBal, rajz.minX);
      y = rajz.maxY + 6;
    } else {
      y = Math.max(belsoTeto + 3.2, belsoAlj - blokkMagas);
    }
  }
  if (y + blokkMagas > belsoAlj) y = Math.max(belsoTeto + 3.2, belsoAlj - blokkMagas);
  if (x + JEGYZEK_SZELES > belsoJobb) x = Math.max(belsoBal, belsoJobb - JEGYZEK_SZELES);
  const maxSor = Math.max(1, Math.floor((belsoAlj - y) / JEGYZEK_SOR) - 2);
  const lathato = sorok.slice(0, maxSor);
  const vonalak = [
    `<g data-szerep="helyisegjegyzek">`,
    `<text data-szerep="jegyzek-cim" x="${szam(x)}" y="${szam(y)}" font-size="3.2" fill="#24303a">Helyiségjegyzék</text>`,
  ];
  const fejY = y + JEGYZEK_SOR;
  for (const oszlop of JEGYZEK_OSZLOP) {
    vonalak.push(
      `<text data-szerep="jegyzek-fej" data-oszlop="${oszlop.id}" x="${szam(x + oszlop.dx)}" y="${szam(fejY)}" font-size="2.8" fill="#24303a">${xml(oszlop.cim)}</text>`,
    );
  }
  lathato.forEach((sor, index) => {
    const yy = y + (index + 2) * JEGYZEK_SOR;
    const ertek: Record<(typeof JEGYZEK_OSZLOP)[number]["id"], string> = {
      helyiseg: sor.nev,
      terulet: sor.terulet,
      padlo: sor.padlo,
      fal: sor.fal,
      belmagassag: sor.belmagassag,
    };
    for (const oszlop of JEGYZEK_OSZLOP) {
      const szoveg = ertek[oszlop.id];
      if (!szoveg) continue;
      vonalak.push(
        `<text data-szerep="jegyzek-cella" data-helyiseg="${xml(sor.id)}" data-oszlop="${oszlop.id}" x="${szam(x + oszlop.dx)}" y="${szam(yy)}" font-size="3" fill="#24303a">${xml(szoveg)}</text>`,
      );
    }
  });
  vonalak.push("</g>");
  const utolso = y + (Math.max(lathato.length, 1) + 1) * JEGYZEK_SOR;
  return { svg: vonalak.join(""), alja: utolso + 1.4 };
}

const MENNY_OSZLOP = [
  { id: "label", cim: "Megnevezés", dx: 0 },
  { id: "mennyiseg", cim: "Mennyiség", dx: 98 },
  { id: "egyseg", cim: "Egység", dx: 124 },
] as const;

const MENNY_SZELES = 148;
/** Olvasható sormagasság. Ami ennél sűrűbben férne csak be, a második oldalra kerül. */
const MENNY_PITCH = 4;

/** Üres vagy hiányzó tömb: nincs tábla. A szöveg a hívóé, a lap nem számol belőle. */
function lapraIrandoSorok(rows: LapBemenet["quantityRows"]): LapMennyisegSor[] {
  if (!rows || rows.length === 0) return [];
  const out: LapMennyisegSor[] = [];
  for (const row of rows) {
    if (!row) continue;
    const label = szovegMezo(row.label);
    const quantity = szovegMezo(row.quantity);
    const unit = szovegMezo(row.unit);
    if (!label && !quantity && !unit) continue;
    out.push({ label, quantity, unit });
  }
  return out;
}

function szovegMezo(value: unknown): string {
  return typeof value === "string" ? value : "";
}

/**
 * Az első oldal annyi sort ír, amennyi a jegyzék alatt, a felirat fölött elfér.
 * A maradék a második oldalra kerül. A rajz méretarányát ez nem módosítja.
 */
function mennyisegElsoOldal(
  sorok: readonly LapMennyisegSor[],
  rajz: Keret | null,
  jegyzekAlja: number | null,
): { svg: string; maradek: LapMennyisegSor[] } {
  const belsoBal = KERET + 3;
  const belsoJobb = LAP_SZELES - KERET - 3;
  const belsoTeto = KERET + 2.4;
  const belsoAlj = FELIRAT_Y - 1.2;
  const kezdo = jegyzekAlja != null ? jegyzekAlja + 2.2 : rajz ? rajz.maxY + 4 : belsoTeto + 3.2;
  const y = Math.max(belsoTeto + 3, kezdo);
  let db = 0;
  for (let i = 0; i < sorok.length; i++) {
    if (y + (i + 2) * MENNY_PITCH > belsoAlj + 1e-6) break;
    db++;
  }
  if (db === 0) return { svg: "", maradek: [...sorok] };
  let x = belsoBal;
  if (x + MENNY_SZELES > belsoJobb) x = belsoJobb - MENNY_SZELES;
  return {
    svg: mennyisegTabla(sorok.slice(0, db), x, { cimY: y, fejY: y + MENNY_PITCH, pitch: MENNY_PITCH }),
    maradek: sorok.slice(db),
  };
}

/**
 * A maradék sorok második A4-e. Fejléc: Mennyiség és a szint neve.
 * Nincs rajz, ezért a méretarány az első oldal 1:50 vagy 1:100 értéke marad.
 */
function mennyisegMasodikOldal(szintNev: string, sorok: readonly LapMennyisegSor[]): string {
  const belsoBal = KERET + 3;
  const belsoJobb = LAP_SZELES - KERET - 3;
  const felso = KERET + 8;
  const also = LAP_MAGAS - KERET - 3;
  const cimY = felso + 3.2;
  const szintY = cimY + 5;
  const fejY = szintY + 5.2;
  const hely = Math.max(also - fejY, 1);
  const pitch = Math.min(MENNY_PITCH, hely / Math.max(sorok.length, 1));
  let x = belsoBal;
  if (x + MENNY_SZELES > belsoJobb) x = belsoJobb - MENNY_SZELES;
  const vonalak = [
    `<g data-szerep="lap" data-lap="2" transform="translate(0 ${LAP_MAGAS})">`,
    `<rect width="${LAP_SZELES}" height="${LAP_MAGAS}" fill="#ffffff"/>`,
    lapKeret(),
    `<text data-szerep="mennyiseg-lap-cim" x="${szam(x)}" y="${szam(cimY)}" font-size="3.6" fill="#24303a">Mennyiség</text>`,
    `<text data-szerep="mennyiseg-lap-szint" x="${szam(x)}" y="${szam(szintY)}" font-size="3.2" fill="#24303a">${xml(szintCim(szintNev))}</text>`,
    mennyisegTabla(sorok, x, { fejY, pitch }),
    `</g>`,
  ];
  return vonalak.join("");
}

function mennyisegTabla(
  sorok: readonly LapMennyisegSor[],
  x: number,
  hely: { cimY?: number; fejY: number; pitch: number },
): string {
  const meret = mennyisegMeret(hely.pitch);
  const vonalak = [`<g data-szerep="mennyisegtabla">`];
  if (hely.cimY != null) {
    vonalak.push(
      `<text data-szerep="mennyiseg-cim" x="${szam(x)}" y="${szam(hely.cimY)}" font-size="${szam(meret.cim)}" fill="#24303a">Mennyiség</text>`,
    );
  }
  for (const oszlop of MENNY_OSZLOP) {
    vonalak.push(
      `<text data-szerep="mennyiseg-fej" data-oszlop="${oszlop.id}" x="${szam(x + oszlop.dx)}" y="${szam(hely.fejY)}" font-size="${szam(meret.fej)}" fill="#24303a">${xml(oszlop.cim)}</text>`,
    );
  }
  sorok.forEach((sor, index) => {
    const yy = hely.fejY + (index + 1) * hely.pitch;
    const ertek: Record<(typeof MENNY_OSZLOP)[number]["id"], string> = {
      label: sor.label,
      mennyiseg: sor.quantity,
      egyseg: sor.unit,
    };
    for (const oszlop of MENNY_OSZLOP) {
      const szoveg = ertek[oszlop.id];
      if (!szoveg) continue;
      vonalak.push(
        `<text data-szerep="mennyiseg-cella" data-oszlop="${oszlop.id}" x="${szam(x + oszlop.dx)}" y="${szam(yy)}" font-size="${szam(meret.cella)}" fill="#24303a">${xml(szoveg)}</text>`,
      );
    }
  });
  vonalak.push("</g>");
  return vonalak.join("");
}

function mennyisegMeret(pitch: number): { cim: number; fej: number; cella: number } {
  return {
    cim: Math.max(1.6, Math.min(3.1, pitch * 0.78)),
    fej: Math.max(1.5, Math.min(2.7, pitch * 0.68)),
    cella: Math.max(1.5, Math.min(2.6, pitch * 0.66)),
  };
}

function gyujt(input: LapBemenet): Elem[] {
  const { model } = input;
  const retegek = nezetRetegek(input);
  const fal = retegek.FAL;
  const elemek: Elem[] = [];
  if (fal) {
    for (const footprint of wallFootprints(model)) {
      if (footprint.polygon.length < 3) continue;
      elemek.push({
        tipus: "polygon",
        pontok: footprint.polygon,
        fill: FAL,
        stroke: null,
        vastagsag: 0,
        attrs: `data-szerep="fal" data-fal="${xml(footprint.wallId)}"`,
      });
    }
  }
  if (fal && retegek.NYILAS) {
    for (const wall of model.walls) {
      for (const opening of model.openings) {
        if (opening.wallId !== wall.id) continue;
        nyilas(elemek, model, wall, opening);
      }
    }
  }
  if (retegek.BERENDEZES) {
  for (const lepcso of model.lepcok ?? []) {
    if (!Number.isFinite(lepcso.x) || !Number.isFinite(lepcso.y) || !(lepcso.stepCount > 0)) continue;
    const rajz = lepcsoRajz(lepcso);
    if (rajz.outline.length >= 3) {
      elemek.push({
        tipus: "polygon",
        pontok: rajz.outline,
        fill: "none",
        stroke: VONAL,
        vastagsag: 0.35,
        attrs: `data-szerep="lepcso" data-lepcso="${xml(lepcso.id)}"`,
      });
    }
    for (const lepes of rajz.lepesek) {
      elemek.push({
        tipus: "vonal",
        a: { x: lepes.x1, y: lepes.y1 },
        b: { x: lepes.x2, y: lepes.y2 },
        stroke: VONAL,
        vastagsag: 0.3,
        attrs: `data-szerep="lepcso-fok" data-lepcso="${xml(lepcso.id)}"`,
      });
    }
  }
  for (const piller of model.pillerek ?? []) {
    if (!Number.isFinite(piller.x) || !Number.isFinite(piller.y)) continue;
    const rajz = pillerRajz(piller);
    if (rajz.kind === "KOR") {
      if (!(rajz.sugarMm > 0)) continue;
      elemek.push({
        tipus: "kor",
        c: { x: rajz.x, y: rajz.y },
        r: rajz.sugarMm,
        attrs: `data-szerep="piller" data-piller="${xml(piller.id)}" data-fajta="kor"`,
      });
      continue;
    }
    if (rajz.outline.length < 3) continue;
    elemek.push({
      tipus: "polygon",
      pontok: rajz.outline,
      fill: "none",
      stroke: VONAL,
      vastagsag: 0.4,
      attrs: `data-szerep="piller" data-piller="${xml(piller.id)}" data-fajta="teglalap"`,
    });
  }
  for (const butor of model.butorok ?? []) {
    const jel = planSymbol(butor);
    const azonosito = xml(butor.id);
    if (butor.kind === "LAMPATEST" && jel.segments.length > 0) {
      const elso = jel.segments[0];
      const sugar = Math.hypot(elso.x1 - jel.label.x, elso.y1 - jel.label.y);
      if (sugar > 0) {
        elemek.push({
          tipus: "kor",
          c: { x: jel.label.x, y: jel.label.y },
          r: sugar,
          attrs: `data-szerep="butor" data-butor="${azonosito}" data-fajta="kor"`,
        });
      }
    } else {
      for (const szakasz of jel.segments) {
        elemek.push({
          tipus: "vonal",
          a: { x: szakasz.x1, y: szakasz.y1 },
          b: { x: szakasz.x2, y: szakasz.y2 },
          stroke: VONAL,
          vastagsag: 0.3,
          attrs: `data-szerep="butor" data-butor="${azonosito}"`,
        });
      }
    }
    if (jel.label.text) {
      elemek.push({
        tipus: "szoveg",
        c: { x: jel.label.x, y: jel.label.y },
        text: jel.label.text,
        meret: 2.6,
        horgony: "middle",
        forgatas: jel.label.rotationDeg,
        attrs: `data-szerep="butor-felirat" data-butor="${azonosito}"`,
        halo: false,
      });
    }
  }
  }
  const szobak = fal || retegek.TETO ? detectRooms(model) : [];
  if (fal) {
    for (const szoba of szobak) {
      if (szoba.polygon.length < 3 || !Number.isFinite(szoba.areaM2)) continue;
      helyisegBelyeg(elemek, szoba, input.roomNames?.[szoba.id]?.trim() || szoba.name, input.belmagassagMm);
    }
  }
  if (retegek.TETO) tetoRajz(elemek, model, szobak);
  if (retegek.VILLAMOS) {
    for (const device of model.electrical) villamosEszkoz(elemek, device);
    for (const kotes of model.kotesek ?? []) {
      const a = model.electrical.find((device) => device.id === kotes.kapcsoloId);
      const b = model.electrical.find((device) => device.id === kotes.lampaId);
      if (!a || !b) continue;
      if (!Number.isFinite(a.x) || !Number.isFinite(a.y) || !Number.isFinite(b.x) || !Number.isFinite(b.y)) continue;
      elemek.push({
        tipus: "vonal",
        a: { x: a.x, y: a.y },
        b: { x: b.x, y: b.y },
        stroke: VILLAMOS_SZIN,
        vastagsag: 0.15,
        attrs: `data-szerep="villamos" data-fajta="kotes" data-kotes="${xml(kotes.id)}"`,
      });
    }
  }
  for (const route of model.routes) {
    const villamos = route.system === "VILLAMOS";
    if (villamos ? !retegek.VILLAMOS : !retegek.GEPESZET) continue;
    nyomvonal(elemek, route, villamos ? "villamos" : "gepeszet");
  }
  if (retegek.GEPESZET) {
    for (const szerelveny of model.szerelvenyek ?? []) {
      const sarkok = teglalapSarkok(szerelveny);
      if (sarkok.length < 3) continue;
      elemek.push({
        tipus: "polygon",
        pontok: sarkok,
        fill: "none",
        stroke: gepeszetSzin("FUTES"),
        vastagsag: 0.35,
        attrs: `data-szerep="gepeszet" data-fajta="szerelveny" data-szerelveny="${xml(szerelveny.id)}"`,
      });
    }
  }
  if (input.kotak && fal) {
    for (const rajz of kotaRajzok(model)) {
      elemek.push({
        tipus: "vonal",
        a: { x: rajz.line.x1, y: rajz.line.y1 },
        b: { x: rajz.line.x2, y: rajz.line.y2 },
        stroke: KOTA,
        vastagsag: 0.25,
        attrs: `data-szerep="kota"`,
      });
      for (const tick of rajz.ticks) {
        elemek.push({ tipus: "jel", c: { x: tick.x, y: tick.y }, orientation: rajz.orientation });
      }
      for (const label of rajz.labels) {
        elemek.push({
          tipus: "szoveg",
          c: { x: label.x, y: label.y },
          text: label.text,
          meret: 2.8,
          horgony: "middle",
          forgatas: rajz.orientation === "V" ? -90 : 0,
          attrs: `data-szerep="kota"`,
          halo: true,
        });
      }
    }
  }
  tengelyLap(elemek, model, input.kotak);
  metszetLap(elemek, input.metszet);
  return elemek;
}

/** A metszetvonal és a jel a lapra kerül. A nyíl a nézet irányába mutat. */
function metszetLap(elemek: Elem[], lista: readonly MetszetVonal[] | undefined): void {
  for (const rajz of metszetRajzok(lista)) {
    const azonosito = xml(rajz.id);
    elemek.push({
      tipus: "vonal",
      a: { x: rajz.x1, y: rajz.y1 },
      b: { x: rajz.x2, y: rajz.y2 },
      stroke: "#1d4e89",
      vastagsag: 0.45,
      attrs: `data-szerep="metszet" data-metszet="${azonosito}" data-jel="${xml(rajz.jel)}"`,
    });
    for (const nyil of rajz.nyilak) {
      elemek.push({
        tipus: "vonal",
        a: { x: nyil.x1, y: nyil.y1 },
        b: { x: nyil.x2, y: nyil.y2 },
        stroke: "#1d4e89",
        vastagsag: 0.35,
        attrs: `data-szerep="metszet-nyil" data-metszet="${azonosito}"`,
      });
    }
    for (const hely of rajz.jelek) {
      elemek.push({
        tipus: "szoveg",
        c: hely,
        text: rajz.jel,
        meret: 3.2,
        horgony: "middle",
        forgatas: 0,
        attrs: `data-szerep="metszet-jel" data-metszet="${azonosito}"`,
        halo: true,
      });
    }
  }
}

/** A tengely vonala kóta nélkül is megmarad. A kör, a betű és a tengelyközi szám a kótával együtt. */
function tengelyLap(elemek: Elem[], model: BuildingModel, kotak: boolean): void {
  for (const vonal of tengelyVonalak(model)) {
    const szakasz = kotak ? vonalAKorig(vonal) : { x1: vonal.x1, y1: vonal.y1, x2: vonal.x2, y2: vonal.y2 };
    elemek.push({
      tipus: "vonal",
      a: { x: szakasz.x1, y: szakasz.y1 },
      b: { x: szakasz.x2, y: szakasz.y2 },
      stroke: "#3d4c5c",
      vastagsag: 0.28,
      attrs: `data-szerep="tengely" data-tengely="${xml(vonal.id)}" data-irany="${vonal.orientation}" stroke-dasharray="1.6 1.1"`,
    });
    if (!kotak || !vonal.label) continue;
    elemek.push({
      tipus: "kor",
      c: { x: vonal.korX, y: vonal.korY },
      r: vonal.korR,
      attrs: `data-szerep="tengely-kor" data-tengely="${xml(vonal.id)}"`,
      szin: "#3d4c5c",
      kitoltes: "#ffffff",
    });
    elemek.push({
      tipus: "szoveg",
      c: { x: vonal.korX, y: vonal.korY },
      text: vonal.label,
      meret: 2.8,
      horgony: "middle",
      forgatas: 0,
      attrs: `data-szerep="tengely-felirat" data-tengely="${xml(vonal.id)}"`,
      halo: false,
    });
  }
  if (!kotak) return;
  for (const kota of tengelyKotak(model)) {
    elemek.push({
      tipus: "vonal",
      a: { x: kota.x1, y: kota.y1 },
      b: { x: kota.x2, y: kota.y2 },
      stroke: KOTA,
      vastagsag: 0.25,
      attrs: `data-szerep="tengely-kota" data-irany="${kota.orientation}"`,
    });
    elemek.push({
      tipus: "szoveg",
      c: { x: kota.labelX, y: kota.labelY },
      text: kota.label,
      meret: 2.8,
      horgony: "middle",
      forgatas: kota.orientation === "V" ? -90 : 0,
      attrs: `data-szerep="tengely-kota"`,
      halo: true,
    });
  }
}

function vonalAKorig(vonal: TengelyVonal): { x1: number; y1: number; x2: number; y2: number } {
  const hossz = Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1);
  if (hossz <= vonal.korR + 1) return { x1: vonal.x1, y1: vonal.y1, x2: vonal.x2, y2: vonal.y2 };
  if (vonal.orientation === "V") {
    const irany = Math.sign(vonal.y2 - vonal.y1) || 1;
    return { x1: vonal.x1, y1: vonal.y1 + irany * vonal.korR, x2: vonal.x2, y2: vonal.y2 };
  }
  const irany = Math.sign(vonal.x2 - vonal.x1) || 1;
  return { x1: vonal.x1 + irany * vonal.korR, y1: vonal.y1, x2: vonal.x2, y2: vonal.y2 };
}

const VILLAMOS_FAJTA = {
  DUGALJ: "dugalj",
  KAPCSZO: "kapcsolo",
  LAMPA: "lampa",
  SZEKRENY: "szekreny",
  KOTODOBOZ: "kotodoboz",
} as const;

function villamosEszkoz(elemek: Elem[], device: BuildingModel["electrical"][number]): void {
  if (!Number.isFinite(device.x) || !Number.isFinite(device.y)) return;
  const fajta = VILLAMOS_FAJTA[device.kind];
  const attrs = `data-szerep="villamos" data-eszkoz="${xml(device.id)}" data-fajta="${fajta}"`;
  const c = { x: device.x, y: device.y };
  if (device.kind === "SZEKRENY") {
    const w = JEL_MM * 1.4;
    const h = JEL_MM;
    elemek.push({
      tipus: "polygon",
      pontok: [
        { x: c.x - w, y: c.y - h },
        { x: c.x + w, y: c.y - h },
        { x: c.x + w, y: c.y + h },
        { x: c.x - w, y: c.y + h },
      ],
      fill: "none",
      stroke: VILLAMOS_SZIN,
      vastagsag: 0.35,
      attrs,
    });
    elemek.push(szakasz(c.x - w, c.y - h, c.x + w, c.y + h, VILLAMOS_SZIN, attrs));
    return;
  }
  elemek.push({ tipus: "kor", c, r: JEL_MM, attrs, szin: VILLAMOS_SZIN });
  if (device.kind === "DUGALJ") {
    const dx = JEL_MM * 0.28;
    elemek.push(szakasz(c.x - dx, c.y - JEL_MM * 0.15, c.x - dx, c.y + JEL_MM * 0.45, VILLAMOS_SZIN, attrs));
    elemek.push(szakasz(c.x + dx, c.y - JEL_MM * 0.15, c.x + dx, c.y + JEL_MM * 0.45, VILLAMOS_SZIN, attrs));
    return;
  }
  if (device.kind === "KAPCSZO") {
    elemek.push(szakasz(c.x, c.y, c.x + JEL_MM * 0.95, c.y - JEL_MM * 0.7, VILLAMOS_SZIN, attrs));
    return;
  }
  if (device.kind === "KOTODOBOZ") {
    const w = JEL_MM * 0.72;
    elemek.push({
      tipus: "polygon",
      pontok: [
        { x: c.x - w, y: c.y - w },
        { x: c.x + w, y: c.y - w },
        { x: c.x + w, y: c.y + w },
        { x: c.x - w, y: c.y + w },
      ],
      fill: "none",
      stroke: VILLAMOS_SZIN,
      vastagsag: 0.35,
      attrs,
    });
    return;
  }
  elemek.push(szakasz(c.x - JEL_MM, c.y, c.x + JEL_MM, c.y, VILLAMOS_SZIN, attrs));
  elemek.push(szakasz(c.x, c.y - JEL_MM, c.x, c.y + JEL_MM, VILLAMOS_SZIN, attrs));
}

function nyomvonal(elemek: Elem[], route: Route, szerep: "villamos" | "gepeszet"): void {
  const pontok = route.points.filter((pont) => Number.isFinite(pont.x) && Number.isFinite(pont.y));
  if (pontok.length < 2) return;
  const szin = szerep === "villamos" ? VILLAMOS_SZIN : gepeszetSzin(route.system);
  const attrs = `data-szerep="${szerep}" data-fajta="nyomvonal" data-nyomvonal="${xml(route.id)}" data-rendszer="${route.system}"`;
  for (let i = 1; i < pontok.length; i++) {
    const a = pontok[i - 1];
    const b = pontok[i];
    if (Math.hypot(b.x - a.x, b.y - a.y) <= 0.5) continue;
    elemek.push(szakasz(a.x, a.y, b.x, b.y, szin, attrs));
  }
}

function gepeszetSzin(system: Route["system"]): string {
  switch (system) {
    case "VIZ":
      return "#1f4e79";
    case "LEFOLYO":
      return "#3d5c4a";
    case "FUTES":
      return "#8a3a2a";
    case "SZELLOZES":
      return "#3d4c5c";
    case "VILLAMOS":
      return VILLAMOS_SZIN;
    default: {
      const ismeretlen: never = system;
      return ismeretlen;
    }
  }
}

function szakasz(x1: number, y1: number, x2: number, y2: number, stroke: string, attrs: string): Elem {
  return {
    tipus: "vonal",
    a: { x: x1, y: y1 },
    b: { x: x2, y: y2 },
    stroke,
    vastagsag: 0.35,
    attrs,
  };
}

/** A tető körvonala vagy élvonala. A mennyiséget nem számolja, a fal m² változatlan. */
function tetoRajz(elemek: Elem[], model: BuildingModel, szobak: readonly Room[]): void {
  for (const roof of model.roofs ?? []) {
    if (roof.kind !== "LAPOS" && roof.kind !== "NYEREG") continue;
    const selected = roomsForRoof(szobak, roof.roomIds);
    if (selected.length === 0) continue;
    const eave = Number.isFinite(roof.eaveMm) && roof.eaveMm > 0 ? roof.eaveMm : 0;
    const lapos = roof.kind === "LAPOS" || !(roof.pitchPermille > 0);
    if (lapos && eave === 0) {
      for (const room of selected) {
        if (room.polygon.length < 3) continue;
        elemek.push(tetoKorvonal(room.polygon, roof.id));
      }
      continue;
    }
    const rect = roofPlanRect(selected, eave);
    if (!rect || rect.maxX - rect.minX < 1 || rect.maxY - rect.minY < 1) continue;
    elemek.push(tetoKorvonal([
      { x: rect.minX, y: rect.minY },
      { x: rect.maxX, y: rect.minY },
      { x: rect.maxX, y: rect.maxY },
      { x: rect.minX, y: rect.maxY },
    ], roof.id));
    if (lapos) continue;
    const spanX = rect.maxX - rect.minX;
    const spanY = rect.maxY - rect.minY;
    if (spanX >= spanY) {
      const y = (rect.minY + rect.maxY) / 2;
      elemek.push(szakasz(rect.minX, y, rect.maxX, y, TETO_SZIN, tetoAttrs(roof.id, "el")));
    } else {
      const x = (rect.minX + rect.maxX) / 2;
      elemek.push(szakasz(x, rect.minY, x, rect.maxY, TETO_SZIN, tetoAttrs(roof.id, "el")));
    }
  }
}

function tetoKorvonal(pontok: readonly Point[], id: string): Elem {
  return {
    tipus: "polygon",
    pontok: pontok.map((pont) => ({ x: pont.x, y: pont.y })),
    fill: "none",
    stroke: TETO_SZIN,
    vastagsag: 0.35,
    vonalminta: "1.8 0.9",
    attrs: tetoAttrs(id, "korvonal"),
  };
}

function tetoAttrs(id: string, fajta: "korvonal" | "el"): string {
  return `data-szerep="teto" data-teto="${xml(id)}" data-fajta="${fajta}"`;
}

function nyilas(elemek: Elem[], model: BuildingModel, wall: Wall, opening: Opening): void {
  const fajta = opening.kind === "AJTO" ? "ajto" : "ablak";
  for (const segment of wallSegments(model, wall)) {
    const localStart = Math.max(opening.offsetMm, segment.startMm) - segment.startMm;
    const localEnd = Math.min(opening.offsetMm + opening.widthMm, segment.startMm + segment.lengthMm) - segment.startMm;
    if (localEnd - localStart <= 0.5) continue;
    const t0 = localStart / segment.lengthMm;
    const t1 = localEnd / segment.lengthMm;
    const x0 = lerp(segment.ax, segment.bx, t0);
    const y0 = lerp(segment.ay, segment.by, t0);
    const x1 = lerp(segment.ax, segment.bx, t1);
    const y1 = lerp(segment.ay, segment.by, t1);
    const hossz = Math.hypot(x1 - x0, y1 - y0);
    if (hossz <= 0.5) continue;
    const res = segmentFootprint(x0, y0, x1, y1, wall.thicknessMm + 2);
    if (res.length >= 3) {
      elemek.push({
        tipus: "polygon",
        pontok: res,
        fill: "#ffffff",
        stroke: null,
        vastagsag: 0,
        attrs: `data-szerep="nyilas" data-fal="${xml(wall.id)}" data-nyilas="${xml(opening.id)}" data-fajta="${fajta}"`,
      });
    }
    const ux = (x1 - x0) / hossz;
    const uy = (y1 - y0) / hossz;
    const nx = -uy;
    const ny = ux;
    if (opening.kind === "AJTO") {
      const zart = { x: x1, y: y1 };
      const nyitott = { x: x0 + nx * hossz, y: y0 + ny * hossz };
      elemek.push({
        tipus: "iv",
        sarka: { x: x0, y: y0 },
        zart,
        nyitott,
        borites: ivBorites({ x: x0, y: y0 }, ux, uy, nx, ny, hossz),
        attrs: `data-szerep="ajto-iv" data-fal="${xml(wall.id)}" data-nyilas="${xml(opening.id)}" data-fajta="ajto"`,
      });
      continue;
    }
    const el = Math.min(Math.max(wall.thicknessMm * 0.22, 1), Math.max(wall.thicknessMm / 2 - 1, 1));
    elemek.push(parhuzamos(x0, y0, x1, y1, nx * el, ny * el, wall.id, opening.id));
    elemek.push(parhuzamos(x0, y0, x1, y1, -nx * el, -ny * el, wall.id, opening.id));
  }
}

function parhuzamos(
  x0: number,
  y0: number,
  x1: number,
  y1: number,
  dx: number,
  dy: number,
  wallId: string,
  openingId: string,
): Elem {
  return {
    tipus: "vonal",
    a: { x: x0 + dx, y: y0 + dy },
    b: { x: x1 + dx, y: y1 + dy },
    stroke: VONAL,
    vastagsag: 0.3,
    attrs: `data-szerep="ablak" data-fal="${xml(wallId)}" data-nyilas="${xml(openingId)}" data-fajta="ablak"`,
  };
}

function ivBorites(sarka: Point, ux: number, uy: number, nx: number, ny: number, sugar: number): Point[] {
  const pontok: Point[] = [];
  for (let i = 0; i <= 8; i++) {
    const t = i / 8;
    const c = Math.cos((t * Math.PI) / 2);
    const s = Math.sin((t * Math.PI) / 2);
    pontok.push({
      x: sarka.x + (c * ux + s * nx) * sugar,
      y: sarka.y + (c * uy + s * ny) * sugar,
    });
  }
  pontok.push(sarka);
  return pontok;
}

function hatar(elemek: Elem[]): Keret | null {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  const hozza = (p: Point) => {
    if (!Number.isFinite(p.x) || !Number.isFinite(p.y)) return;
    minX = Math.min(minX, p.x);
    minY = Math.min(minY, p.y);
    maxX = Math.max(maxX, p.x);
    maxY = Math.max(maxY, p.y);
  };
  for (const elem of elemek) {
    if (elem.tipus === "polygon") elem.pontok.forEach(hozza);
    else if (elem.tipus === "vonal") {
      hozza(elem.a);
      hozza(elem.b);
    } else if (elem.tipus === "iv") elem.borites.forEach(hozza);
    else if (elem.tipus === "kor") {
      hozza({ x: elem.c.x - elem.r, y: elem.c.y - elem.r });
      hozza({ x: elem.c.x + elem.r, y: elem.c.y + elem.r });
    } else hozza(elem.c);
  }
  if (!Number.isFinite(minX) || !Number.isFinite(minY)) return null;
  return { minX, minY, maxX, maxY };
}

function illeszt(keret: Keret): { tr: Transzform; arany: 50 | 100 } {
  const szeles = Math.max(keret.maxX - keret.minX, 0);
  const magas = Math.max(keret.maxY - keret.minY, 0);
  const arany = lapArany(szeles, magas);
  const s = 1 / arany;
  return {
    arany,
    tr: {
      s,
      ox: RAJZ_X + (RAJZ_W - szeles * s) / 2 - keret.minX * s,
      oy: RAJZ_Y + (RAJZ_H - magas * s) / 2 - keret.minY * s,
    },
  };
}

function rajzol(elem: Elem, tr: Transzform): string {
  if (elem.tipus === "polygon") {
    const points = elem.pontok.map((p) => koordinata(tr, p)).join(" ");
    const minta = elem.vonalminta ? ` stroke-dasharray="${elem.vonalminta}"` : "";
    const stroke = elem.stroke
      ? ` fill="${elem.fill}" stroke="${elem.stroke}" stroke-width="${szam(elem.vastagsag)}"${minta}`
      : ` fill="${elem.fill}"`;
    return `<polygon ${elem.attrs} points="${points}"${stroke}/>`;
  }
  if (elem.tipus === "vonal") {
    const a = hely(tr, elem.a);
    const b = hely(tr, elem.b);
    return `<line ${elem.attrs} x1="${szam(a.x)}" y1="${szam(a.y)}" x2="${szam(b.x)}" y2="${szam(b.y)}" stroke="${elem.stroke}" stroke-width="${szam(elem.vastagsag)}"/>`;
  }
  if (elem.tipus === "iv") {
    const zart = hely(tr, elem.zart);
    const nyitott = hely(tr, elem.nyitott);
    const sarka = hely(tr, elem.sarka);
    const sugar = Math.hypot(zart.x - sarka.x, zart.y - sarka.y);
    const r = szam(sugar);
    return `<path ${elem.attrs} d="M ${szam(zart.x)} ${szam(zart.y)} A ${r} ${r} 0 0 1 ${szam(nyitott.x)} ${szam(nyitott.y)} M ${szam(sarka.x)} ${szam(sarka.y)} L ${szam(nyitott.x)} ${szam(nyitott.y)}" fill="none" stroke="${VONAL}" stroke-width="0.35"/>`;
  }
  if (elem.tipus === "kor") {
    const c = hely(tr, elem.c);
    return `<circle ${elem.attrs} cx="${szam(c.x)}" cy="${szam(c.y)}" r="${szam(elem.r * tr.s)}" fill="${elem.kitoltes ?? "none"}" stroke="${elem.szin ?? VONAL}" stroke-width="0.35"/>`;
  }
  if (elem.tipus === "jel") {
    const c = hely(tr, elem.c);
    const fel = 1.3;
    const x1 = elem.orientation === "H" ? c.x : c.x - fel;
    const x2 = elem.orientation === "H" ? c.x : c.x + fel;
    const y1 = elem.orientation === "H" ? c.y - fel : c.y;
    const y2 = elem.orientation === "H" ? c.y + fel : c.y;
    return `<line data-szerep="kota-jel" x1="${szam(x1)}" y1="${szam(y1)}" x2="${szam(x2)}" y2="${szam(y2)}" stroke="${KOTA}" stroke-width="0.25"/>`;
  }
  const c = hely(tr, elem.c);
  const y = c.y + (elem.eltolasY ?? 0);
  const forgat = elem.forgatas
    ? ` transform="rotate(${szam(elem.forgatas)} ${szam(c.x)} ${szam(y)})"`
    : "";
  const halo = elem.halo ? ` stroke="#ffffff" stroke-width="0.5" paint-order="stroke"` : "";
  return `<text ${elem.attrs} x="${szam(c.x)}" y="${szam(y)}" text-anchor="${elem.horgony}" font-size="${szam(elem.meret)}" fill="#24303a"${halo}${forgat}>${xml(elem.text)}</text>`;
}

function koordinata(tr: Transzform, p: Point): string {
  const q = hely(tr, p);
  return `${szam(q.x)},${szam(q.y)}`;
}

function hely(tr: Transzform, p: Point): Point {
  return { x: tr.ox + p.x * tr.s, y: tr.oy + p.y * tr.s };
}

const BELYEG_SOR = ["nev", "terulet", "belmagassag"] as const;
const BELYEG_KOZ = 3.6;

/** A helyiség közepén három sor. A papír eltolás nem módosítja a méretarányt. */
function helyisegBelyeg(elemek: Elem[], szoba: Room, nev: string, belmagassagMm: number | undefined): void {
  const sorok = helyisegBelyegSorok(nev, szoba.areaM2, belmagassagMm);
  const kozep = sulypont(szoba.polygon);
  const eltolas0 = -((sorok.length - 1) * BELYEG_KOZ) / 2;
  sorok.forEach((text, index) => {
    elemek.push({
      tipus: "szoveg",
      c: kozep,
      text,
      meret: 3.2,
      horgony: "middle",
      forgatas: 0,
      attrs: `data-szerep="helyiseg" data-helyiseg="${xml(szoba.id)}" data-sor="${BELYEG_SOR[index]}"`,
      halo: false,
      eltolasY: eltolas0 + index * BELYEG_KOZ,
    });
  });
}

function sulypont(polygon: readonly Point[]): Point {
  let x = 0;
  let y = 0;
  for (const pont of polygon) {
    x += pont.x;
    y += pont.y;
  }
  const n = polygon.length || 1;
  return { x: x / n, y: y / n };
}

function lerp(a: number, b: number, t: number): number {
  return a + (b - a) * t;
}

function szam(value: number): string {
  if (!Number.isFinite(value)) return "0";
  const rounded = Math.round(value * 100) / 100;
  if (rounded === 0) return "0";
  return rounded.toFixed(2).replace(/\.?0+$/, "");
}

function xml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}
