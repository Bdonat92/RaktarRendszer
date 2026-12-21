import { isKonyhaFajta, type KonyhaFajta } from "./fajtak";

/** Egy helyi szakasz milliméterben, a bútor közepe a (0, 0). */
export interface KonyhaSzakasz {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
}

const KOR_LEPES = 16;
const NEGYEDIV = 8;

/**
 * Felismerhető alaprajzi jel. A kontúr a befoglaló, a belső vonal a fajta.
 * Ismeretlen fajtánál üres lista.
 */
export function konyhaJelol(kind: string, widthMm: number, depthMm: number): KonyhaSzakasz[] {
  if (!isKonyhaFajta(kind) || !(widthMm > 0) || !(depthMm > 0)) return [];
  switch (kind) {
    case "ALSOSZEKRENY":
      return alsoSzekreny(widthMm, depthMm);
    case "FELSOSZEKRENY":
      return felsoSzekreny(widthMm, depthMm);
    case "KAMRASZEKRENY":
      return kamraSzekreny(widthMm, depthMm);
    case "MUNKALAP":
      return munkalap(widthMm, depthMm);
    case "MOSOGATO":
      return mosogato(widthMm, depthMm);
    case "TUZHELY":
      return tuzhely(widthMm, depthMm);
    case "SUTO":
      return suto(widthMm, depthMm);
    case "HUTO":
      return huto(widthMm, depthMm);
    case "MOSOGATOGEP":
      return mosogatogep(widthMm, depthMm);
    case "PARAELSZIVO":
      return paraelszivo(widthMm, depthMm);
    default: {
      const unknown: never = kind;
      return unknown;
    }
  }
}

function alsoSzekreny(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  lines.push(...doorSwing(-widthMm / 2, depthMm / 2, widthMm, 0, 90));
  const fogantyu = Math.min(widthMm * 0.28, 80);
  lines.push(seg(-fogantyu / 2, depthMm / 2 - Math.min(40, depthMm * 0.12), fogantyu / 2, depthMm / 2 - Math.min(40, depthMm * 0.12)));
  return lines;
}

/** Felső szekrény: belső szaggatott keret, mert a falon függ, nem a padlón áll. */
function felsoSzekreny(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  const inset = Math.min(widthMm, depthMm) * 0.12;
  lines.push(...dashedRect(widthMm - inset * 2, depthMm - inset * 2));
  lines.push(...doorSwing(-widthMm / 2, depthMm / 2, widthMm, 0, 90));
  return lines;
}

function kamraSzekreny(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  const front = depthMm / 2;
  if (widthMm >= 500) {
    lines.push(...doorSwing(-widthMm / 2, front, widthMm / 2, 0, 90));
    lines.push(...doorSwing(widthMm / 2, front, widthMm / 2, 180, 90));
  } else {
    lines.push(...doorSwing(-widthMm / 2, front, widthMm, 0, 90));
  }
  lines.push(seg(0, -depthMm / 2, 0, depthMm / 2));
  return lines;
}

/** Munkalap: vastag homlokél a konyha felől. */
function munkalap(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  const el = Math.min(40, depthMm * 0.12);
  lines.push(seg(-widthMm / 2, depthMm / 2 - el, widthMm / 2, depthMm / 2 - el));
  return lines;
}

function mosogato(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  const bw = widthMm * 0.62;
  const bd = depthMm * 0.52;
  lines.push(...rectangleAt(0, depthMm * 0.04, bw, bd));
  lines.push(...circleAt(0, depthMm * 0.04, Math.min(bw, bd) * 0.08));
  lines.push(seg(0, -depthMm / 2, 0, -depthMm * 0.18));
  lines.push(seg(0, -depthMm * 0.18, widthMm * 0.12, -depthMm * 0.18));
  return lines;
}

function tuzhely(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  const r = Math.min(widthMm, depthMm) * 0.12;
  const dx = widthMm * 0.22;
  const dy = depthMm * 0.2;
  lines.push(...circleAt(-dx, -dy, r));
  lines.push(...circleAt(dx, -dy, r));
  lines.push(...circleAt(-dx, dy, r));
  lines.push(...circleAt(dx, dy, r));
  return lines;
}

function suto(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  lines.push(...rectangleAt(0, 0, widthMm * 0.62, depthMm * 0.42));
  const fogantyu = Math.min(widthMm * 0.4, 180);
  lines.push(seg(-fogantyu / 2, depthMm / 2 - Math.min(36, depthMm * 0.1), fogantyu / 2, depthMm / 2 - Math.min(36, depthMm * 0.1)));
  return lines;
}

function huto(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  lines.push(seg(-widthMm / 2, depthMm * 0.12, widthMm / 2, depthMm * 0.12));
  lines.push(seg(widthMm / 2 - Math.min(50, widthMm * 0.12), -depthMm * 0.28, widthMm / 2 - Math.min(50, widthMm * 0.12), -depthMm * 0.08));
  lines.push(seg(widthMm / 2 - Math.min(50, widthMm * 0.12), depthMm * 0.22, widthMm / 2 - Math.min(50, widthMm * 0.12), depthMm * 0.4));
  return lines;
}

function mosogatogep(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  lines.push(...rectangleAt(0, depthMm * 0.06, widthMm * 0.7, depthMm * 0.55));
  lines.push(seg(-widthMm * 0.28, -depthMm / 2 + Math.min(50, depthMm * 0.12), widthMm * 0.28, -depthMm / 2 + Math.min(50, depthMm * 0.12)));
  return lines;
}

/** Páraelszívó: külső ernyő és a kémény téglalapja. */
function paraelszivo(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const lines = rectangle(widthMm, depthMm);
  lines.push(...rectangleAt(0, -depthMm * 0.08, widthMm * 0.38, depthMm * 0.42));
  return lines;
}

function rectangle(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  return rectangleAt(0, 0, widthMm, depthMm);
}

function rectangleAt(cx: number, cy: number, widthMm: number, depthMm: number): KonyhaSzakasz[] {
  const x = widthMm / 2;
  const y = depthMm / 2;
  return [
    seg(cx - x, cy - y, cx + x, cy - y),
    seg(cx + x, cy - y, cx + x, cy + y),
    seg(cx + x, cy + y, cx - x, cy + y),
    seg(cx - x, cy + y, cx - x, cy - y),
  ];
}

function dashedRect(widthMm: number, depthMm: number): KonyhaSzakasz[] {
  if (!(widthMm > 0) || !(depthMm > 0)) return [];
  const x = widthMm / 2;
  const y = depthMm / 2;
  return [
    ...dash(-x, -y, x, -y),
    ...dash(x, -y, x, y),
    ...dash(x, y, -x, y),
    ...dash(-x, y, -x, -y),
  ];
}

function dash(x1: number, y1: number, x2: number, y2: number): KonyhaSzakasz[] {
  const lines: KonyhaSzakasz[] = [];
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len = Math.hypot(dx, dy);
  if (!(len > 0)) return lines;
  const steps = Math.max(2, Math.round(len / 80));
  for (let i = 0; i < steps; i += 2) {
    const a = i / steps;
    const b = Math.min(1, (i + 1) / steps);
    lines.push(seg(x1 + dx * a, y1 + dy * a, x1 + dx * b, y1 + dy * b));
  }
  return lines;
}

function doorSwing(
  hingeX: number,
  hingeY: number,
  radius: number,
  closedDeg: number,
  openDeg: number,
): KonyhaSzakasz[] {
  const lines = arc(hingeX, hingeY, radius, closedDeg, openDeg, NEGYEDIV);
  lines.push(seg(
    hingeX,
    hingeY,
    hingeX + radius * cosDeg(openDeg),
    hingeY + radius * sinDeg(openDeg),
  ));
  return lines;
}

function circleAt(cx: number, cy: number, radius: number): KonyhaSzakasz[] {
  if (!(radius > 0)) return [];
  return arc(cx, cy, radius, 0, 360, KOR_LEPES);
}

function arc(
  cx: number,
  cy: number,
  radius: number,
  startDeg: number,
  endDeg: number,
  steps: number,
): KonyhaSzakasz[] {
  const lines: KonyhaSzakasz[] = [];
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

function seg(x1: number, y1: number, x2: number, y2: number): KonyhaSzakasz {
  return { x1, y1, x2, y2 };
}

function cosDeg(deg: number): number {
  return Math.cos((deg * Math.PI) / 180);
}

function sinDeg(deg: number): number {
  return Math.sin((deg * Math.PI) / 180);
}

export type { KonyhaFajta };
