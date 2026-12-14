/**
 * Procedural furniture meshes. Boxes are generated here; nothing is loaded
 * from a model file.
 *
 * Local frame, metres, three.js Y-up:
 * - the plan insertion point is the origin
 * - plan width is X, centred on the origin
 * - plan depth is Z, centred on the origin (the back faces -Z)
 * - the base sits on y = 0 and the top is at the given height
 */

export type ButorFajta =
  | "bed"
  | "sofa"
  | "wardrobe"
  | "lamp"
  | "table"
  | "chair"
  | "agy"
  | "kanape"
  | "szekreny"
  | "lampa"
  | "asztal"
  | "szek"
  | "AGY"
  | "KANAPE"
  | "SZEKRENY"
  | "LAMPATEST"
  | "ASZTAL"
  | "SZEK";

export interface ButorHalo {
  positions: number[];
  indices: number[];
}

type CanonicalKind = "agy" | "kanape" | "szekreny" | "lampa" | "asztal" | "szek";

const CANONICAL: Record<ButorFajta, CanonicalKind> = {
  bed: "agy",
  agy: "agy",
  sofa: "kanape",
  kanape: "kanape",
  wardrobe: "szekreny",
  szekreny: "szekreny",
  lamp: "lampa",
  lampa: "lampa",
  table: "asztal",
  asztal: "asztal",
  chair: "szek",
  szek: "szek",
  AGY: "agy",
  KANAPE: "kanape",
  SZEKRENY: "szekreny",
  LAMPATEST: "lampa",
  ASZTAL: "asztal",
  SZEK: "szek",
};

/** Shade stays a fixture, even when the caller passes a room-sized footprint. */
const LAMP_HEAD_MAX_MM = 380;
const LAMP_HEAD_FRACTION = 0.42;
const LAMP_POLE_MAX_MM = 48;
const LAMP_POLE_FRACTION = 0.1;

const BOX_INDICES = [
  0, 3, 2, 0, 2, 1,
  4, 5, 6, 4, 6, 7,
  0, 4, 5, 0, 5, 1,
  3, 2, 6, 3, 6, 7,
  1, 2, 6, 1, 6, 5,
  0, 4, 7, 0, 7, 3,
];

/**
 * Axis-aligned boxes for one furniture kind.
 * Width, depth and height are millimetres. The returned buffers are metres.
 * A non-positive or non-finite size, or an unknown kind, yields an empty mesh.
 */
export function butorHalo(
  fajta: ButorFajta,
  szelessegMm: number,
  melysegMm: number,
  magassagMm: number,
): ButorHalo {
  const kind = CANONICAL[fajta];
  if (!kind || !positiveMm(szelessegMm) || !positiveMm(melysegMm) || !positiveMm(magassagMm)) {
    return emptyMesh();
  }
  const mesh = emptyMesh();
  switch (kind) {
    case "agy":
      addBed(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "kanape":
      addSofa(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "szekreny":
      addBox(mesh, -szelessegMm / 2, 0, -melysegMm / 2, szelessegMm / 2, magassagMm, melysegMm / 2);
      break;
    case "lampa":
      addLamp(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "asztal":
      addTable(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "szek":
      addChair(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    default: {
      const unknown: never = kind;
      return unknown;
    }
  }
  return mesh;
}

function addBed(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const headT = Math.min(Math.max(depthMm * 0.08, 30), depthMm * 0.22, 120);
  const baseH = Math.min(Math.max(heightMm * 0.18, Math.min(40, heightMm * 0.3)), heightMm * 0.34);
  const mattressTop = Math.min(Math.max(heightMm * 0.42, baseH), heightMm * 0.62);
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, 0, -halfD, halfW, heightMm, -halfD + headT);
  addBox(mesh, -halfW, 0, -halfD + headT, halfW, baseH, halfD);
  const insetX = Math.min(widthMm * 0.04, 40);
  addBox(mesh, -halfW + insetX, baseH, -halfD + headT, halfW - insetX, mattressTop, halfD);
}

function addSofa(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const backT = Math.min(Math.max(depthMm * 0.18, Math.min(40, depthMm * 0.3)), depthMm * 0.34);
  const armT = Math.min(Math.max(widthMm * 0.1, Math.min(40, widthMm * 0.18)), widthMm * 0.2);
  const seatBase = heightMm * 0.32;
  const seatTop = Math.min(Math.max(seatBase + heightMm * 0.08, heightMm * 0.42), heightMm * 0.58);
  const armTop = Math.min(Math.max(seatTop, heightMm * 0.7), heightMm * 0.86);
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, 0, -halfD, halfW, seatBase, halfD);
  addBox(mesh, -halfW, seatBase, -halfD, halfW, heightMm, -halfD + backT);
  addBox(mesh, -halfW, seatBase, -halfD + backT, -halfW + armT, armTop, halfD);
  addBox(mesh, halfW - armT, seatBase, -halfD + backT, halfW, armTop, halfD);
  if (widthMm > armT * 2) {
    addBox(mesh, -halfW + armT, seatBase, -halfD + backT, halfW - armT, seatTop, halfD);
  }
}

function addLamp(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const headW = Math.min(widthMm * LAMP_HEAD_FRACTION, LAMP_HEAD_MAX_MM, widthMm);
  const headD = Math.min(depthMm * LAMP_HEAD_FRACTION, LAMP_HEAD_MAX_MM, depthMm);
  const headH = Math.min(heightMm * 0.18, 240, heightMm * 0.35);
  const poleH = heightMm - headH;
  const pole = Math.min(
    Math.min(widthMm, depthMm) * LAMP_POLE_FRACTION,
    LAMP_POLE_MAX_MM,
    headW * 0.4,
    headD * 0.4,
  );
  if (!(headW > 0) || !(headD > 0) || !(headH > 0) || !(pole > 0) || !(poleH > 0)) return;
  addBox(mesh, -pole / 2, 0, -pole / 2, pole / 2, poleH, pole / 2);
  addBox(mesh, -headW / 2, poleH, -headD / 2, headW / 2, heightMm, headD / 2);
}

function addTable(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const topT = topThickness(heightMm);
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, heightMm - topT, -halfD, halfW, heightMm, halfD);
  addCornerPosts(mesh, widthMm, depthMm, 0, heightMm - topT, postSize(widthMm, depthMm));
}

function addChair(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const backT = Math.min(Math.max(depthMm * 0.1, Math.min(18, depthMm * 0.2)), depthMm * 0.28);
  const seatTop = Math.min(Math.max(heightMm * 0.46, heightMm * 0.32), heightMm * 0.62);
  const seatT = Math.min(Math.max(heightMm * 0.07, Math.min(16, heightMm * 0.2)), seatTop * 0.45);
  const seatY0 = seatTop - seatT;
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, seatY0, -halfD, halfW, heightMm, -halfD + backT);
  addBox(mesh, -halfW, seatY0, -halfD + backT, halfW, seatTop, halfD);
  addCornerPosts(mesh, widthMm, depthMm, 0, seatY0, postSize(widthMm, depthMm));
}

function addCornerPosts(
  mesh: ButorHalo,
  widthMm: number,
  depthMm: number,
  y0: number,
  y1: number,
  postMm: number,
): void {
  if (!(postMm > 0) || !(y1 > y0)) return;
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const inset = Math.min(postMm * 0.35, Math.max(0, (widthMm - postMm) / 2), Math.max(0, (depthMm - postMm) / 2));
  const xs = [-halfW + inset, halfW - inset - postMm];
  const zs = [-halfD + inset, halfD - inset - postMm];
  for (const x of xs) {
    for (const z of zs) addBox(mesh, x, y0, z, x + postMm, y1, z + postMm);
  }
}

function topThickness(heightMm: number): number {
  const preferred = Math.min(heightMm * 0.08, 40);
  const floor = Math.min(16, heightMm * 0.28);
  return Math.min(Math.max(preferred, floor), heightMm * 0.3);
}

function postSize(widthMm: number, depthMm: number): number {
  const span = Math.min(widthMm, depthMm);
  return Math.min(Math.max(span * 0.08, Math.min(18, span * 0.3)), 60, span * 0.42);
}

/** One box in millimetres, written as metres. Outward faces are counter-clockwise. */
function addBox(
  mesh: ButorHalo,
  x0: number,
  y0: number,
  z0: number,
  x1: number,
  y1: number,
  z1: number,
): void {
  const xa = Math.min(x0, x1);
  const xb = Math.max(x0, x1);
  const ya = Math.min(y0, y1);
  const yb = Math.max(y0, y1);
  const za = Math.min(z0, z1);
  const zb = Math.max(z0, z1);
  if (!(xb > xa) || !(yb > ya) || !(zb > za)) return;
  const base = mesh.positions.length / 3;
  const corners: readonly (readonly [number, number, number])[] = [
    [xa, ya, za],
    [xb, ya, za],
    [xb, yb, za],
    [xa, yb, za],
    [xa, ya, zb],
    [xb, ya, zb],
    [xb, yb, zb],
    [xa, yb, zb],
  ];
  for (const [x, y, z] of corners) {
    mesh.positions.push(x / 1000, y / 1000, z / 1000);
  }
  for (const index of BOX_INDICES) mesh.indices.push(base + index);
}

function positiveMm(value: number): boolean {
  return Number.isFinite(value) && value > 0;
}

function emptyMesh(): ButorHalo {
  return { positions: [], indices: [] };
}
