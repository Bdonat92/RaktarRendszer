/**
 * A Fal parancs lánca. Egy kattintás egy szakasz: a lerakás a meglévő falKetPontbol.
 * A derékszög alapból bekapcsolt, a Shift egy szakaszra feloldja.
 * A kezdőpont közelébe kattintás a helyiséget zárja. Enter, dupla kattintás és Escape
 * új szakaszt nem rak: az Escape csak a gumivonalat dobja el.
 */
import { szintBelmagassagMm } from "../bim/szint";
import type { BuildingModel } from "../model/types";

/** Csomópont, tengely és a saját kezdőpont ennyire közelről fogható. */
export const FAL_FOGAS_MM = 150;

/** A dupla kattintás első kattintása ennyi időn belül még nem szakasz. */
export const FAL_DUPLA_MS = 700;

const RACSOK_MM = 100;

export interface FalPont {
  x: number;
  y: number;
  nodeId: string | null;
}

export interface FalLanc {
  kezdo: FalPont;
  utolso: FalPont;
  /** Igaz, ha már legalább egy szakasz lerakódott. */
  szakasz: boolean;
}

export interface FalLancLepes {
  /** Új fal a két pont között, vagy null, ha nulla hosszú lenne. */
  szakasz: { a: FalPont; b: FalPont } | null;
  /** Null, ha a lánc az utolsó ponton abbamaradt vagy a helyiség bezárult. */
  lanc: FalLanc | null;
  /** A kezdőpontra zárás. */
  zart: boolean;
}

export function falLancIndit(pont: FalPont): FalLanc {
  const masolat = masol(pont);
  return { kezdo: masolat, utolso: masolat, szakasz: false };
}

/**
 * A következő kattintás. Az első ponttal azonos cél nulla hosszú szakaszt nem ad.
 * A kezdőpont, ha már van szakasz, lezárja a láncot.
 */
export function falLancKattintas(lanc: FalLanc, pont: FalPont): FalLancLepes {
  const cel = masol(pont);
  if (azonos(cel, lanc.utolso)) return { szakasz: null, lanc, zart: false };
  if (lanc.szakasz && azonos(cel, lanc.kezdo)) {
    return {
      szakasz: { a: masol(lanc.utolso), b: masol(lanc.kezdo) },
      lanc: null,
      zart: true,
    };
  }
  return {
    szakasz: { a: masol(lanc.utolso), b: cel },
    lanc: { kezdo: masol(lanc.kezdo), utolso: cel, szakasz: true },
    zart: false,
  };
}

/** Enter vagy dupla kattintás: a nyitott lánc az utolsó ponton abbamarad, új szakasz nélkül. */
export function falLancBefejez(): FalLancLepes {
  return { szakasz: null, lanc: null, zart: false };
}

/**
 * A dupla kattintás első, már lerakott kattintását vissza kell vonni,
 * hogy a dupla ne hagyjon új szakaszt.
 */
export function duplaVisszavon(szakasztRakott: boolean, elteltMs: number, hatar = FAL_DUPLA_MS): boolean {
  return szakasztRakott && Number.isFinite(elteltMs) && elteltMs >= 0 && elteltMs < hatar;
}

/**
 * A fal magassága. Üres vagy hibás mező: a szint belmagassága.
 * A tulajdonság panelen beírt pozitív szám ezt felülírja.
 */
export function falMagassagMm(belmagassagMm: number | null | undefined, irtSzoveg: string | null | undefined): number {
  const szoveg = (irtSzoveg ?? "").trim().replace(",", ".");
  if (szoveg) {
    const szam = Number(szoveg);
    if (Number.isFinite(szam) && szam > 0) return szam;
  }
  return szintBelmagassagMm(typeof belmagassagMm === "number" ? { belmagassagMm } : undefined);
}

/**
 * Fogás: meglévő csomópont, a saját kezdőpont, majd a tengely.
 * Derékszög a rácsra, ha nincs fogás. A Shift a derékszöget egy szakaszra feloldja.
 */
export function falCelPont(
  model: BuildingModel,
  x: number,
  y: number,
  lanc: FalLanc | null,
  shift: boolean,
): FalPont {
  if (!Number.isFinite(x) || !Number.isFinite(y)) {
    return lanc ? masol(lanc.utolso) : { x: 0, y: 0, nodeId: null };
  }
  const fogas = pontFogas(model, x, y, lanc);
  if (fogas) return fogas;
  const tengely = tengelyFogas(model, x, y);
  let px = tengely?.x ?? racs(x);
  let py = tengely?.y ?? racs(y);
  if (lanc && !shift) {
    const dx = Math.abs(px - lanc.utolso.x);
    const dy = Math.abs(py - lanc.utolso.y);
    if (dx >= dy) py = lanc.utolso.y;
    else px = lanc.utolso.x;
  }
  const node = model.nodes.find((item) => item.x === px && item.y === py);
  return { x: px, y: py, nodeId: node?.id ?? null };
}

/** A lerakott vég csomópontja, hogy a következő szakasz gérvágott sarok legyen. */
export function falCsomopont(model: BuildingModel, pont: FalPont): FalPont {
  if (pont.nodeId) {
    const sajat = model.nodes.find((node) => node.id === pont.nodeId);
    if (sajat && sajat.x === pont.x && sajat.y === pont.y) return masol(pont);
  }
  const node = model.nodes.find((item) => item.x === pont.x && item.y === pont.y);
  return node ? { x: node.x, y: node.y, nodeId: node.id } : masol(pont);
}

/** A beágyazott ablak ettől tudja, hogy az Escape a gumivonalé, nem a teljes képernyőé. */
export function jelezGumivonal(aktiv: boolean): void {
  if (typeof window === "undefined") return;
  const w = window as Window & {
    epuletGumivonal?: boolean;
    epuletGumiJelez?: (aktiv: boolean) => unknown;
  };
  w.epuletGumivonal = aktiv;
  try {
    w.epuletGumiJelez?.(aktiv);
  } catch {
    /* a beágyazott ablak nélkül a felület magában is él */
  }
}

function pontFogas(model: BuildingModel, x: number, y: number, lanc: FalLanc | null): FalPont | null {
  const jeloltek: FalPont[] = model.nodes.map((node) => ({ x: node.x, y: node.y, nodeId: node.id }));
  if (lanc) jeloltek.push(lanc.kezdo);
  let best: FalPont | null = null;
  let bestD = FAL_FOGAS_MM;
  for (const jelolt of jeloltek) {
    const d = Math.hypot(jelolt.x - x, jelolt.y - y);
    if (d > FAL_FOGAS_MM) continue;
    const kozelebb = d < bestD - 1e-9;
    const azonosTav = Math.abs(d - bestD) <= 1e-9;
    const startEz = lanc != null && azonos(jelolt, lanc.kezdo);
    const startVolt = best != null && lanc != null && azonos(best, lanc.kezdo);
    if (kozelebb || (azonosTav && startEz && !startVolt)) {
      best = jelolt;
      bestD = d;
    }
  }
  return best ? masol(best) : null;
}

function tengelyFogas(model: BuildingModel, x: number, y: number): { x: number; y: number } | null {
  let vx: number | null = null;
  let vy: number | null = null;
  let dx = FAL_FOGAS_MM;
  let dy = FAL_FOGAS_MM;
  let voltX = false;
  let voltY = false;
  for (const tengely of model.tengelyek ?? []) {
    if (tengely.orientation === "V") {
      const d = Math.abs(tengely.positionMm - x);
      if (d <= dx) {
        dx = d;
        vx = tengely.positionMm;
        voltX = true;
      }
    } else {
      const d = Math.abs(tengely.positionMm - y);
      if (d <= dy) {
        dy = d;
        vy = tengely.positionMm;
        voltY = true;
      }
    }
  }
  if (!voltX && !voltY) return null;
  return { x: voltX && vx != null ? vx : racs(x), y: voltY && vy != null ? vy : racs(y) };
}

function racs(ertek: number): number {
  return Math.round(ertek / RACSOK_MM) * RACSOK_MM;
}

function azonos(a: { x: number; y: number }, b: { x: number; y: number }): boolean {
  return Math.abs(a.x - b.x) <= 1e-6 && Math.abs(a.y - b.y) <= 1e-6;
}

function masol(pont: FalPont): FalPont {
  return { x: pont.x, y: pont.y, nodeId: pont.nodeId };
}
