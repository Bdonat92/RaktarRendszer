import { konyhaJelol } from "../konyha/jel";
import { isKonyhaFajta } from "../konyha/fajtak";

/**
 * Alaprajzi bútorjel milliméterben. Tiszta függvény: nem módosítja a bútort.
 * Az (x, y) a téglalap középpontja, a forgatás e körül történik.
 * A szélesség a helyi +X, a mélység a helyi +Y. A pozitív szög az óramutató
 * járásával ellentétes. 0°-nál a homlokzat a +Y él, a hátlap a −Y él.
 * A 0/90/180/270 fok egész szögön a tengelyek cseréje kerekítés nélkül pontos.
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

/** A berendezés szerződése. A jel a magasságot nem rajzolja. */
export interface Butor {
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

/** Amit a jel kirajzol: fajta, középpont, alaprajzi méret, forgatás. */
export type ButorRajz = Pick<Butor, "kind" | "x" | "y" | "widthMm" | "depthMm" | "rotationDeg">;

/** Egy egyenes szakasz a forgatás után, milliméterben. */
export interface SymbolSegment {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

/** Felirat a középponton. A hely milliméter, a szög a bútoré, [0, 360). */
export interface SymbolLabel {
  text: string;
  x: number;
  y: number;
  rotationDeg: number;
}

export interface PlanSymbol {
  segments: SymbolSegment[];
  label: SymbolLabel;
}

const FELIRAT: Record<ButorFajta, string> = {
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

/** Párnasáv a matrac hátlapjától, építészeti méret, nem rajzfilm-párna. */
const PARNA_MM = 400;

/** Kanapé háttámla sávja a hátlap felől. */
const HATLAP_MM = 200;

/** Ennél szélesebb szekrény két ajtószárnyat kap. */
const KET_AJTO_MM = 800;

const NEGYEDIV_LEPES = 8;
const KOR_LEPES = 24;

interface LocalSegment {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

/**
 * Vonalak és egy felirat milliméterben. Az ágy matrac és párnasáv,
 * a kanapé ülőlap és háttámla, a szekrény téglalap ajtónyílási ívvel,
 * az asztal téglalap, a szék négyzet, a lámpa kör.
 */
export function planSymbol(butor: ButorRajz): PlanSymbol {
  const label: SymbolLabel = {
    text: FELIRAT[butor.kind],
    x: Number.isFinite(butor.x) ? butor.x : 0,
    y: Number.isFinite(butor.y) ? butor.y : 0,
    rotationDeg: wrapDeg(butor.rotationDeg),
  };
  if (!drawable(butor)) return { segments: [], label };
  return {
    segments: localSymbol(butor.kind, butor.widthMm, butor.depthMm).map((line) => toWorld(line, butor)),
    label,
  };
}

function drawable(butor: ButorRajz): boolean {
  return Number.isFinite(butor.x)
    && Number.isFinite(butor.y)
    && Number.isFinite(butor.widthMm)
    && Number.isFinite(butor.depthMm)
    && butor.widthMm > 0
    && butor.depthMm > 0;
}

function localSymbol(kind: ButorFajta, widthMm: number, depthMm: number): LocalSegment[] {
  switch (kind) {
    case "AGY":
      return bed(widthMm, depthMm);
    case "KANAPE":
      return sofa(widthMm, depthMm);
    case "SZEKRENY":
      return wardrobe(widthMm, depthMm);
    case "ASZTAL":
      return rectangle(widthMm, depthMm);
    case "SZEK":
      return rectangle(widthMm, depthMm);
    case "LAMPATEST":
      return circle(Math.min(widthMm, depthMm) / 2);
    case "KAD":
      return bathtub(widthMm, depthMm);
    case "SAROKKAD":
      return cornerTub(widthMm, depthMm);
    case "FALIWC":
      return wallToilet(widthMm, depthMm);
    case "ALLOWC":
      return floorToilet(widthMm, depthMm);
    case "ZUHANYZO":
      return shower(widthMm, depthMm);
    case "FURDOBUTOR":
      return bathCabinet(widthMm, depthMm);
    case "KEZMOSO":
      return basin(widthMm, depthMm, 1);
    case "DUPLAKEZMOSO":
      return basin(widthMm, depthMm, 2);
    case "CSAP":
      return faucet(widthMm, depthMm);
    case "ALSOSZEKRENY":
    case "FELSOSZEKRENY":
    case "KAMRASZEKRENY":
    case "MUNKALAP":
    case "MOSOGATO":
    case "TUZHELY":
    case "SUTO":
    case "HUTO":
    case "MOSOGATOGEP":
    case "PARAELSZIVO":
      return isKonyhaFajta(kind) ? konyhaJelol(kind, widthMm, depthMm) : [];
    default: {
      const _never: never = kind;
      return _never;
    }
  }
}

/** Matrac kontúr, a hátlapon egy párnasáv a teljes szélességben. */
function bed(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const band = backBand(widthMm, depthMm, PARNA_MM);
  if (band) lines.push(band);
  return lines;
}

/** Ülőfelület kontúrja és a háttámla vonala a hátlap felől. */
function sofa(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const band = backBand(widthMm, depthMm, HATLAP_MM);
  if (band) lines.push(band);
  return lines;
}

/**
 * Szekrénytest és az ajtószárnyak nyílási íve a homlokzattól kifelé.
 * A szárny a nyitott állás egyenese, az ív a söprés.
 */
function wardrobe(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const front = depthMm / 2;
  if (widthMm >= KET_AJTO_MM) {
    const radius = widthMm / 2;
    lines.push(...doorSwing(-widthMm / 2, front, radius, 0, 90));
    lines.push(...doorSwing(widthMm / 2, front, radius, 180, 90));
  } else {
    lines.push(...doorSwing(-widthMm / 2, front, widthMm, 0, 90));
  }
  return lines;
}

/** Kád: külső perem és a belső medence oválisa. */
function bathtub(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const rx = Math.max(widthMm * 0.38, 1);
  const ry = Math.max(depthMm * 0.32, 1);
  lines.push(...ellipse(0, 0, rx, ry));
  return lines;
}

/** Sarokkád: a két hátél a sarok, a homlokzat negyedív. */
function cornerTub(widthMm: number, depthMm: number): LocalSegment[] {
  const x = widthMm / 2;
  const y = depthMm / 2;
  const lines = [
    seg(-x, -y, x, -y),
    seg(-x, -y, -x, y),
    ...arc(-x, -y, Math.min(widthMm, depthMm), 0, 90, KOR_LEPES),
  ];
  const inner = Math.min(widthMm, depthMm) * 0.62;
  if (inner > 0) lines.push(...arc(-x, -y, inner, 8, 82, 10));
  return lines;
}

/** Fali WC: a csésze oválisa a hátlap felől, tartály nélkül. */
function wallToilet(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  lines.push(...ellipse(0, depthMm * 0.08, widthMm * 0.32, depthMm * 0.34));
  lines.push(seg(-widthMm / 2, -depthMm / 2, widthMm / 2, -depthMm / 2));
  return lines;
}

/** Álló WC: tartály a hátlapon, csésze előtte. */
function floorToilet(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const tank = Math.min(depthMm * 0.28, 180);
  const y = -depthMm / 2 + tank;
  lines.push(seg(-widthMm / 2, y, widthMm / 2, y));
  lines.push(...ellipse(0, depthMm * 0.12, widthMm * 0.34, depthMm * 0.3));
  return lines;
}

/** Zuhanytálca, lefolyó kör, és a két üvegfal a homlokzat felől. */
function shower(widthMm: number, depthMm: number): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const drain = Math.min(widthMm, depthMm) * 0.08;
  lines.push(...circle(Math.max(drain, 20)));
  const inset = Math.min(widthMm, depthMm) * 0.06;
  lines.push(seg(-widthMm / 2 + inset, depthMm / 2, widthMm / 2 - inset, depthMm / 2));
  lines.push(seg(widthMm / 2, -depthMm / 2 + inset, widthMm / 2, depthMm / 2 - inset));
  return lines;
}

/** Fürdőszobaszekrény: test és ajtónyílás, alacsonyabb, mint a ruhásszekrény. */
function bathCabinet(widthMm: number, depthMm: number): LocalSegment[] {
  return wardrobe(widthMm, depthMm);
}

/** Egy vagy két ovális medence a pulton. */
function basin(widthMm: number, depthMm: number, count: 1 | 2): LocalSegment[] {
  const lines = rectangle(widthMm, depthMm);
  const ry = Math.max(depthMm * 0.28, 1);
  if (count === 1) {
    lines.push(...ellipse(0, 0, Math.max(widthMm * 0.32, 1), ry));
    return lines;
  }
  const rx = Math.max(widthMm * 0.18, 1);
  lines.push(...ellipse(-widthMm * 0.22, 0, rx, ry));
  lines.push(...ellipse(widthMm * 0.22, 0, rx, ry));
  return lines;
}

/** Csaptelep: kör a talp, a kifolyó a homlokzat felé. */
function faucet(widthMm: number, depthMm: number): LocalSegment[] {
  const radius = Math.min(widthMm, depthMm) * 0.28;
  const lines = circle(Math.max(radius, 8));
  lines.push(seg(0, 0, 0, depthMm / 2));
  return lines;
}

function ellipse(cx: number, cy: number, rx: number, ry: number): LocalSegment[] {
  if (!(rx > 0) || !(ry > 0)) return [];
  const lines: LocalSegment[] = [];
  let previous = { x: cx + rx, y: cy };
  for (let i = 1; i <= KOR_LEPES; i++) {
    const deg = (360 * i) / KOR_LEPES;
    const next = { x: cx + rx * cosDeg(deg), y: cy + ry * sinDeg(deg) };
    lines.push(seg(previous.x, previous.y, next.x, next.y));
    previous = next;
  }
  return lines;
}

function rectangle(widthMm: number, depthMm: number): LocalSegment[] {
  const x = widthMm / 2;
  const y = depthMm / 2;
  return [
    seg(-x, -y, x, -y),
    seg(x, -y, x, y),
    seg(x, y, -x, y),
    seg(-x, y, -x, -y),
  ];
}

/** Hátlap felőli sáv belső éle. A kontúron belül marad, a keretet nem növeli. */
function backBand(widthMm: number, depthMm: number, maxMm: number): LocalSegment | null {
  const band = Math.min(maxMm, depthMm * 0.25);
  if (!(band > 0) || band >= depthMm) return null;
  const y = -depthMm / 2 + band;
  const x = widthMm / 2;
  return seg(-x, y, x, y);
}

function doorSwing(
  hingeX: number,
  hingeY: number,
  radius: number,
  closedDeg: number,
  openDeg: number,
): LocalSegment[] {
  const lines = arc(hingeX, hingeY, radius, closedDeg, openDeg, NEGYEDIV_LEPES);
  lines.push(seg(
    hingeX,
    hingeY,
    hingeX + radius * cosDeg(openDeg),
    hingeY + radius * sinDeg(openDeg),
  ));
  return lines;
}

function circle(radius: number): LocalSegment[] {
  if (!(radius > 0)) return [];
  return arc(0, 0, radius, 0, 360, KOR_LEPES);
}

function arc(
  cx: number,
  cy: number,
  radius: number,
  startDeg: number,
  endDeg: number,
  steps: number,
): LocalSegment[] {
  const lines: LocalSegment[] = [];
  let previous = pointOnArc(cx, cy, radius, startDeg);
  for (let i = 1; i <= steps; i++) {
    const next = pointOnArc(cx, cy, radius, startDeg + ((endDeg - startDeg) * i) / steps);
    lines.push(seg(previous.x, previous.y, next.x, next.y));
    previous = next;
  }
  return lines;
}

function pointOnArc(cx: number, cy: number, radius: number, deg: number): { x: number; y: number } {
  return { x: cx + radius * cosDeg(deg), y: cy + radius * sinDeg(deg) };
}

function seg(x1: number, y1: number, x2: number, y2: number): LocalSegment {
  return { x1, y1, x2, y2 };
}

function toWorld(line: LocalSegment, butor: ButorRajz): SymbolSegment {
  const a = place(line.x1, line.y1, butor);
  const b = place(line.x2, line.y2, butor);
  return { x1: a.x, y1: a.y, x2: b.x, y2: b.y };
}

function place(localX: number, localY: number, butor: ButorRajz): { x: number; y: number } {
  const rotated = rotateLocal(localX, localY, butor.rotationDeg);
  return { x: butor.x + rotated.x, y: butor.y + rotated.y };
}

function rotateLocal(x: number, y: number, deg: number): { x: number; y: number } {
  const n = wrapDeg(deg);
  if (n === 0) return { x, y };
  if (n === 90) return { x: -y, y: x };
  if (n === 180) return { x: -x, y: -y };
  if (n === 270) return { x: y, y: -x };
  const c = Math.cos((n * Math.PI) / 180);
  const s = Math.sin((n * Math.PI) / 180);
  return { x: x * c - y * s, y: x * s + y * c };
}

function cosDeg(deg: number): number {
  const n = wrapDeg(deg);
  if (n === 0) return 1;
  if (n === 90 || n === 270) return 0;
  if (n === 180) return -1;
  return Math.cos((n * Math.PI) / 180);
}

function sinDeg(deg: number): number {
  const n = wrapDeg(deg);
  if (n === 0 || n === 180) return 0;
  if (n === 90) return 1;
  if (n === 270) return -1;
  return Math.sin((n * Math.PI) / 180);
}

function wrapDeg(deg: number): number {
  if (!Number.isFinite(deg)) return 0;
  const wrapped = ((deg % 360) + 360) % 360;
  return wrapped === 0 ? 0 : wrapped;
}
