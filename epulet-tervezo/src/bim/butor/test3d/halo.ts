/**
 * Procedural furniture meshes. The program draws every body; nothing is loaded
 * from a model file.
 *
 * Local frame, metres, three.js Y-up:
 * - the plan insertion point is the origin
 * - plan width is X, centred on the origin
 * - plan depth is Z, centred on the origin (the back faces -Z)
 * - the base sits on y = 0 and the top is at the given height
 */

import { isKonyhaFajta } from "../konyha/fajtak";
import { konyhaHalo } from "../konyha/halo";

export type ButorFajta =
  | "bed"
  | "sofa"
  | "wardrobe"
  | "lamp"
  | "table"
  | "chair"
  | "bath"
  | "cornerBath"
  | "wallToilet"
  | "floorToilet"
  | "shower"
  | "bathCabinet"
  | "basin"
  | "doubleBasin"
  | "faucet"
  | "agy"
  | "kanape"
  | "szekreny"
  | "lampa"
  | "asztal"
  | "szek"
  | "kad"
  | "sarokkad"
  | "faliwc"
  | "allowc"
  | "zuhanyzo"
  | "furdobutor"
  | "kezmoso"
  | "duplakezmoso"
  | "csap"
  | "AGY"
  | "KANAPE"
  | "SZEKRENY"
  | "LAMPATEST"
  | "ASZTAL"
  | "SZEK"
  | "KAD"
  | "SAROKKAD"
  | "FALIWC"
  | "ALLOWC"
  | "ZUHANYZO"
  | "FURDOBUTOR"
  | "KEZMOSO"
  | "DUPLAKEZMOSO"
  | "CSAP"
  | "ALSOSZEKRENY"
  | "FELSOSZEKRENY"
  | "KAMRASZEKRENY"
  | "MUNKALAP"
  | "MOSOGATO"
  | "TUZHELY"
  | "SUTO"
  | "HUTO"
  | "MOSOGATOGEP"
  | "PARAELSZIVO";

export interface ButorHalo {
  positions: number[];
  indices: number[];
}

type CanonicalKind =
  | "agy"
  | "kanape"
  | "szekreny"
  | "lampa"
  | "asztal"
  | "szek"
  | "kad"
  | "sarokkad"
  | "faliwc"
  | "allowc"
  | "zuhanyzo"
  | "furdobutor"
  | "kezmoso"
  | "duplakezmoso"
  | "csap";

const CANONICAL: Partial<Record<ButorFajta, CanonicalKind>> = {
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
  bath: "kad",
  kad: "kad",
  cornerBath: "sarokkad",
  sarokkad: "sarokkad",
  wallToilet: "faliwc",
  faliwc: "faliwc",
  floorToilet: "allowc",
  allowc: "allowc",
  shower: "zuhanyzo",
  zuhanyzo: "zuhanyzo",
  bathCabinet: "furdobutor",
  furdobutor: "furdobutor",
  basin: "kezmoso",
  kezmoso: "kezmoso",
  doubleBasin: "duplakezmoso",
  duplakezmoso: "duplakezmoso",
  faucet: "csap",
  csap: "csap",
  AGY: "agy",
  KANAPE: "kanape",
  SZEKRENY: "szekreny",
  LAMPATEST: "lampa",
  ASZTAL: "asztal",
  SZEK: "szek",
  KAD: "kad",
  SAROKKAD: "sarokkad",
  FALIWC: "faliwc",
  ALLOWC: "allowc",
  ZUHANYZO: "zuhanyzo",
  FURDOBUTOR: "furdobutor",
  KEZMOSO: "kezmoso",
  DUPLAKEZMOSO: "duplakezmoso",
  CSAP: "csap",
};

/** Shade stays a fixture, even when the caller passes a room-sized footprint. */
const LAMP_HEAD_MAX_MM = 380;
const LAMP_HEAD_FRACTION = 0.42;
const LAMP_POLE_MAX_MM = 48;
const LAMP_POLE_FRACTION = 0.1;

const FAUCET_STEM_MAX_MM = 36;
const FAUCET_SPOUT_MAX_MM = 28;

const BOX_INDICES = [
  0, 3, 2, 0, 2, 1,
  4, 5, 6, 4, 6, 7,
  0, 4, 5, 0, 5, 1,
  3, 2, 6, 3, 6, 7,
  1, 2, 6, 1, 6, 5,
  0, 4, 7, 0, 7, 3,
];

const RING = 16;
const TUB_RING = 20;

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
  if (isKonyhaFajta(fajta)) {
    if (!positiveMm(szelessegMm) || !positiveMm(melysegMm) || !positiveMm(magassagMm)) return emptyMesh();
    return konyhaHalo(fajta, szelessegMm, melysegMm, magassagMm);
  }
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
      addWardrobe(mesh, szelessegMm, melysegMm, magassagMm);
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
    case "kad":
      addBath(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "sarokkad":
      addCornerBath(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "faliwc":
      addWallToilet(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "allowc":
      addFloorToilet(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "zuhanyzo":
      addShower(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "furdobutor":
      addBathCabinet(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "kezmoso":
      addBasinUnit(mesh, szelessegMm, melysegMm, magassagMm, 1);
      break;
    case "duplakezmoso":
      addBasinUnit(mesh, szelessegMm, melysegMm, magassagMm, 2);
      break;
    case "csap":
      addFaucet(mesh, szelessegMm, melysegMm, magassagMm);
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

function addWardrobe(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const plinth = Math.min(Math.max(heightMm * 0.04, 40), heightMm * 0.12);
  const cornice = Math.min(Math.max(heightMm * 0.03, 20), heightMm * 0.08);
  const doorT = Math.min(Math.max(depthMm * 0.06, 16), depthMm * 0.14);
  const gap = Math.min(widthMm * 0.02, 12);
  addBox(mesh, -halfW, 0, -halfD, halfW, plinth, halfD);
  addBox(mesh, -halfW, plinth, -halfD, halfW, heightMm - cornice, halfD - doorT);
  addBox(mesh, -halfW, heightMm - cornice, -halfD, halfW, heightMm, halfD);
  const doorY0 = plinth;
  const doorY1 = heightMm - cornice;
  if (widthMm >= 800) {
    addBox(mesh, -halfW, doorY0, halfD - doorT, -gap / 2, doorY1, halfD);
    addBox(mesh, gap / 2, doorY0, halfD - doorT, halfW, doorY1, halfD);
    const handleH = Math.min(80, (doorY1 - doorY0) * 0.08);
    const handleY = (doorY0 + doorY1) / 2;
    const handleT = Math.min(8, doorT * 0.4);
    addBox(mesh, -gap / 2 - 18, handleY - handleH / 2, halfD - handleT, -gap / 2 - 8, handleY + handleH / 2, halfD);
    addBox(mesh, gap / 2 + 8, handleY - handleH / 2, halfD - handleT, gap / 2 + 18, handleY + handleH / 2, halfD);
  } else {
    addBox(mesh, -halfW, doorY0, halfD - doorT, halfW, doorY1, halfD);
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

function addBath(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const wall = Math.min(Math.max(Math.min(widthMm, depthMm) * 0.08, 28), 70);
  const floorT = Math.min(Math.max(heightMm * 0.08, 24), heightMm * 0.18);
  const rim = Math.min(Math.max(heightMm * 0.08, 22), heightMm * 0.16);
  addRoundedTub(mesh, 0, 0, widthMm / 2, depthMm / 2, 0, heightMm, wall, floorT, rim, TUB_RING);
}

function addCornerBath(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const wall = Math.min(Math.max(Math.min(widthMm, depthMm) * 0.08, 28), 70);
  const floorT = Math.min(Math.max(heightMm * 0.08, 24), heightMm * 0.18);
  const rim = Math.min(Math.max(heightMm * 0.08, 22), heightMm * 0.16);
  addQuarterTub(mesh, -widthMm / 2, -depthMm / 2, widthMm, depthMm, 0, heightMm, wall, floorT, rim, TUB_RING);
}

function addWallToilet(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const plateT = Math.min(Math.max(depthMm * 0.08, 18), 40);
  const bowlY0 = heightMm * 0.18;
  const bowlY1 = heightMm * 0.72;
  addBox(mesh, -halfW, heightMm * 0.35, -halfD, halfW, heightMm, -halfD + plateT);
  addEllipsoid(mesh, 0, (bowlY0 + bowlY1) / 2, 0, halfW, (bowlY1 - bowlY0) / 2, halfD, RING);
  addCylinder(mesh, 0, bowlY1, 0, Math.min(halfW, halfD) * 0.9, bowlY1, Math.min(heightMm, bowlY1 + heightMm * 0.08), RING);
}

function addFloorToilet(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const tankD = Math.min(depthMm * 0.28, 180);
  const tankH = heightMm * 0.42;
  const bowlH = heightMm * 0.48;
  addBox(mesh, -halfW, heightMm - tankH, -halfD, halfW, heightMm, -halfD + tankD);
  addBox(mesh, -halfW * 0.28, 0, -halfD + tankD * 0.35, halfW * 0.28, bowlH * 0.35, halfD * 0.15);
  addEllipsoid(mesh, 0, bowlH * 0.42, 0, halfW, bowlH * 0.42, halfD, RING);
  addCylinder(mesh, 0, bowlH * 0.78, 0, Math.min(halfW, halfD) * 0.9, bowlH * 0.78, bowlH * 0.9, RING);
}

function addShower(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const trayH = Math.min(Math.max(heightMm * 0.06, 40), 90, heightMm * 0.2);
  const glassT = Math.min(Math.max(Math.min(widthMm, depthMm) * 0.02, 8), 18);
  const curb = Math.min(Math.max(Math.min(widthMm, depthMm) * 0.04, 16), 40);
  addBox(mesh, -halfW, 0, -halfD, halfW, trayH, halfD);
  addBox(mesh, -halfW, trayH, -halfD, halfW, trayH + curb * 0.35, -halfD + curb);
  addBox(mesh, -halfW, trayH, -halfD, -halfW + curb, trayH + curb * 0.35, halfD);
  addCylinder(mesh, 0, trayH, 0, Math.min(widthMm, depthMm) * 0.06, trayH, trayH + 8, 12);
  if (heightMm > trayH + 40) {
    addBox(mesh, -halfW, trayH, halfD - glassT, halfW, heightMm, halfD);
    addBox(mesh, halfW - glassT, trayH, -halfD, halfW, heightMm, halfD);
  }
}

function addBathCabinet(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const plinth = Math.min(Math.max(heightMm * 0.08, 40), heightMm * 0.16);
  const topT = Math.min(Math.max(heightMm * 0.05, 18), 36);
  const doorT = Math.min(Math.max(depthMm * 0.07, 14), 28);
  addBox(mesh, -halfW + 8, 0, -halfD + 8, halfW - 8, plinth, halfD - 8);
  addBox(mesh, -halfW, plinth, -halfD, halfW, heightMm - topT, halfD - doorT);
  addBox(mesh, -halfW, heightMm - topT, -halfD, halfW, heightMm, halfD);
  const mid = 0;
  addBox(mesh, -halfW, plinth, halfD - doorT, mid - 4, heightMm - topT, halfD);
  addBox(mesh, mid + 4, plinth, halfD - doorT, halfW, heightMm - topT, halfD);
}

function addBasinUnit(
  mesh: ButorHalo,
  widthMm: number,
  depthMm: number,
  heightMm: number,
  basins: 1 | 2,
): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const topT = Math.min(Math.max(heightMm * 0.06, 24), 40);
  const bowlDepth = Math.min(heightMm * 0.16, 140);
  const pedestal = basins === 1 && widthMm < 700;
  if (pedestal) {
    addCylinder(mesh, 0, 0, 0, Math.min(widthMm, depthMm) * 0.16, 0, heightMm - topT - bowlDepth * 0.3, RING);
  } else {
    addBox(mesh, -halfW, 0, -halfD, halfW, heightMm - topT, halfD);
  }
  addBox(mesh, -halfW, heightMm - topT, -halfD, halfW, heightMm, halfD);
  const bowlY = heightMm - topT - bowlDepth * 0.35;
  const bowlRy = Math.min(bowlDepth * 0.5, heightMm - bowlY);
  if (basins === 1) {
    addEllipsoid(mesh, 0, bowlY, 0, widthMm * 0.32, bowlRy, depthMm * 0.3, RING);
  } else {
    addEllipsoid(mesh, -widthMm * 0.22, bowlY, 0, widthMm * 0.18, bowlRy, depthMm * 0.3, RING);
    addEllipsoid(mesh, widthMm * 0.22, bowlY, 0, widthMm * 0.18, bowlRy, depthMm * 0.3, RING);
  }
}

function addFaucet(mesh: ButorHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const stem = Math.min(Math.min(widthMm, depthMm) * 0.18, FAUCET_STEM_MAX_MM, widthMm * 0.4, depthMm * 0.4);
  const spout = Math.min(stem * 0.7, FAUCET_SPOUT_MAX_MM);
  const baseH = Math.min(heightMm * 0.12, 28);
  const neckH = heightMm * 0.72;
  if (!(stem > 0) || !(spout > 0) || !(baseH > 0) || !(neckH > baseH)) return;
  addCylinder(mesh, 0, 0, -depthMm * 0.12, stem * 0.85, 0, baseH, 12);
  addCylinder(mesh, 0, baseH, -depthMm * 0.12, stem * 0.45, baseH, heightMm, 12);
  addCylinderX(mesh, 0, neckH - spout * 0.4, -depthMm * 0.12, spout * 0.45, 0, depthMm * 0.38, 10);
  addCylinder(mesh, 0, neckH - spout * 1.6, depthMm * 0.32, spout * 0.4, neckH - spout * 0.4, neckH - spout * 0.2, 10);
  const handle = stem * 0.55;
  addCylinderX(mesh, -widthMm * 0.28, neckH * 0.55, -depthMm * 0.12, handle * 0.35, -widthMm * 0.08, widthMm * 0.08, 8);
  addCylinderX(mesh, widthMm * 0.28, neckH * 0.55, -depthMm * 0.12, handle * 0.35, -widthMm * 0.08, widthMm * 0.08, 8);
}

function addRoundedTub(
  mesh: ButorHalo,
  cx: number,
  cz: number,
  rx: number,
  rz: number,
  y0: number,
  y1: number,
  wall: number,
  floorT: number,
  rim: number,
  segments: number,
): void {
  const innerRx = Math.max(rx - wall, rx * 0.55);
  const innerRz = Math.max(rz - wall, rz * 0.55);
  addEllipticRing(mesh, cx, cz, rx, rz, innerRx, innerRz, y1 - rim, y1, segments);
  addEllipticWall(mesh, cx, cz, rx, rz, y0, y1 - rim, segments, false);
  addEllipticWall(mesh, cx, cz, innerRx, innerRz, y0 + floorT, y1 - rim, segments, true);
  addEllipseDisk(mesh, cx, y0, cz, rx, rz, segments, false);
  addEllipseDisk(mesh, cx, y0 + floorT, cz, innerRx, innerRz, segments, true);
}

function addQuarterTub(
  mesh: ButorHalo,
  cx: number,
  cz: number,
  rx: number,
  rz: number,
  y0: number,
  y1: number,
  wall: number,
  floorT: number,
  rim: number,
  segments: number,
): void {
  const innerRx = Math.max(rx - wall, rx * 0.55);
  const innerRz = Math.max(rz - wall, rz * 0.55);
  addQuarterWall(mesh, cx, cz, rx, rz, y0, y1 - rim, segments, false);
  addQuarterWall(mesh, cx, cz, innerRx, innerRz, y0 + floorT, y1 - rim, segments, true);
  addBox(mesh, cx, y0, cz, cx + rx, y1 - rim, cz + wall);
  addBox(mesh, cx, y0, cz, cx + wall, y1 - rim, cz + rz);
  addQuarterRim(mesh, cx, cz, rx, rz, innerRx, innerRz, y1 - rim, y1, segments);
  addQuarterDisk(mesh, cx, y0, cz, rx, rz, segments, false);
  addQuarterDisk(mesh, cx, y0 + floorT, cz, innerRx, innerRz, segments, true);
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

function addCylinder(
  mesh: ButorHalo,
  cx: number,
  y0: number,
  cz: number,
  radius: number,
  yBottom: number,
  yTop: number,
  segments: number,
): void {
  if (!(radius > 0) || !(yTop > yBottom) || segments < 3) return;
  const base = mesh.positions.length / 3;
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * Math.PI * 2;
    const x = cx + Math.cos(a) * radius;
    const z = cz + Math.sin(a) * radius;
    mesh.positions.push(x / 1000, yBottom / 1000, z / 1000);
    mesh.positions.push(x / 1000, yTop / 1000, z / 1000);
  }
  for (let i = 0; i < segments; i++) {
    const i0 = base + i * 2;
    mesh.indices.push(i0, i0 + 1, i0 + 3, i0, i0 + 3, i0 + 2);
  }
  const bottom = mesh.positions.length / 3;
  mesh.positions.push(cx / 1000, yBottom / 1000, cz / 1000);
  const top = mesh.positions.length / 3;
  mesh.positions.push(cx / 1000, yTop / 1000, cz / 1000);
  for (let i = 0; i < segments; i++) {
    const a0 = base + i * 2;
    const a1 = base + (i + 1) * 2;
    mesh.indices.push(bottom, a1, a0);
    mesh.indices.push(top, a0 + 1, a1 + 1);
  }
  void y0;
}

function addCylinderX(
  mesh: ButorHalo,
  cx: number,
  cy: number,
  cz: number,
  radius: number,
  x0: number,
  x1: number,
  segments: number,
): void {
  if (!(radius > 0) || !(x1 > x0) || segments < 3) return;
  const base = mesh.positions.length / 3;
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * Math.PI * 2;
    const y = cy + Math.cos(a) * radius;
    const z = cz + Math.sin(a) * radius;
    mesh.positions.push(x0 / 1000, y / 1000, z / 1000);
    mesh.positions.push(x1 / 1000, y / 1000, z / 1000);
  }
  for (let i = 0; i < segments; i++) {
    const i0 = base + i * 2;
    mesh.indices.push(i0, i0 + 2, i0 + 3, i0, i0 + 3, i0 + 1);
  }
  void cx;
}

function addEllipsoid(
  mesh: ButorHalo,
  cx: number,
  cy: number,
  cz: number,
  rx: number,
  ry: number,
  rz: number,
  segments: number,
): void {
  if (!(rx > 0) || !(ry > 0) || !(rz > 0) || segments < 3) return;
  const rings = Math.max(6, Math.round(segments / 2));
  const base = mesh.positions.length / 3;
  for (let iy = 0; iy <= rings; iy++) {
    const v = iy / rings;
    const phi = v * Math.PI;
    const sy = Math.cos(phi);
    const sr = Math.sin(phi);
    for (let ix = 0; ix <= segments; ix++) {
      const u = ix / segments;
      const th = u * Math.PI * 2;
      mesh.positions.push(
        (cx + Math.cos(th) * sr * rx) / 1000,
        (cy + sy * ry) / 1000,
        (cz + Math.sin(th) * sr * rz) / 1000,
      );
    }
  }
  const stride = segments + 1;
  for (let iy = 0; iy < rings; iy++) {
    for (let ix = 0; ix < segments; ix++) {
      const a = base + iy * stride + ix;
      const b = a + stride;
      mesh.indices.push(a, b, a + 1, a + 1, b, b + 1);
    }
  }
}

function addEllipticWall(
  mesh: ButorHalo,
  cx: number,
  cz: number,
  rx: number,
  rz: number,
  y0: number,
  y1: number,
  segments: number,
  inward: boolean,
): void {
  if (!(rx > 0) || !(rz > 0) || !(y1 > y0)) return;
  const base = mesh.positions.length / 3;
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * Math.PI * 2;
    const x = cx + Math.cos(a) * rx;
    const z = cz + Math.sin(a) * rz;
    mesh.positions.push(x / 1000, y0 / 1000, z / 1000);
    mesh.positions.push(x / 1000, y1 / 1000, z / 1000);
  }
  for (let i = 0; i < segments; i++) {
    const i0 = base + i * 2;
    if (inward) mesh.indices.push(i0, i0 + 3, i0 + 1, i0, i0 + 2, i0 + 3);
    else mesh.indices.push(i0, i0 + 1, i0 + 3, i0, i0 + 3, i0 + 2);
  }
}

function addEllipticRing(
  mesh: ButorHalo,
  cx: number,
  cz: number,
  rx: number,
  rz: number,
  innerRx: number,
  innerRz: number,
  y0: number,
  y1: number,
  segments: number,
): void {
  addEllipticWall(mesh, cx, cz, rx, rz, y0, y1, segments, false);
  addEllipticWall(mesh, cx, cz, innerRx, innerRz, y0, y1, segments, true);
  const base = mesh.positions.length / 3;
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * Math.PI * 2;
    const c = Math.cos(a);
    const s = Math.sin(a);
    mesh.positions.push((cx + c * rx) / 1000, y1 / 1000, (cz + s * rz) / 1000);
    mesh.positions.push((cx + c * innerRx) / 1000, y1 / 1000, (cz + s * innerRz) / 1000);
  }
  for (let i = 0; i < segments; i++) {
    const i0 = base + i * 2;
    mesh.indices.push(i0, i0 + 1, i0 + 3, i0, i0 + 3, i0 + 2);
  }
}

function addEllipseDisk(
  mesh: ButorHalo,
  cx: number,
  y: number,
  cz: number,
  rx: number,
  rz: number,
  segments: number,
  up: boolean,
): void {
  if (!(rx > 0) || !(rz > 0)) return;
  const center = mesh.positions.length / 3;
  mesh.positions.push(cx / 1000, y / 1000, cz / 1000);
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * Math.PI * 2;
    mesh.positions.push((cx + Math.cos(a) * rx) / 1000, y / 1000, (cz + Math.sin(a) * rz) / 1000);
  }
  for (let i = 0; i < segments; i++) {
    if (up) mesh.indices.push(center, center + 1 + i, center + 2 + i);
    else mesh.indices.push(center, center + 2 + i, center + 1 + i);
  }
}

function addQuarterWall(
  mesh: ButorHalo,
  cx: number,
  cz: number,
  rx: number,
  rz: number,
  y0: number,
  y1: number,
  segments: number,
  inward: boolean,
): void {
  if (!(rx > 0) || !(rz > 0) || !(y1 > y0)) return;
  const base = mesh.positions.length / 3;
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * (Math.PI / 2);
    const x = cx + Math.cos(a) * rx;
    const z = cz + Math.sin(a) * rz;
    mesh.positions.push(x / 1000, y0 / 1000, z / 1000);
    mesh.positions.push(x / 1000, y1 / 1000, z / 1000);
  }
  for (let i = 0; i < segments; i++) {
    const i0 = base + i * 2;
    if (inward) mesh.indices.push(i0, i0 + 3, i0 + 1, i0, i0 + 2, i0 + 3);
    else mesh.indices.push(i0, i0 + 1, i0 + 3, i0, i0 + 3, i0 + 2);
  }
}

function addQuarterRim(
  mesh: ButorHalo,
  cx: number,
  cz: number,
  rx: number,
  rz: number,
  innerRx: number,
  innerRz: number,
  y0: number,
  y1: number,
  segments: number,
): void {
  addQuarterWall(mesh, cx, cz, rx, rz, y0, y1, segments, false);
  addQuarterWall(mesh, cx, cz, innerRx, innerRz, y0, y1, segments, true);
  const base = mesh.positions.length / 3;
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * (Math.PI / 2);
    const c = Math.cos(a);
    const s = Math.sin(a);
    mesh.positions.push((cx + c * rx) / 1000, y1 / 1000, (cz + s * rz) / 1000);
    mesh.positions.push((cx + c * innerRx) / 1000, y1 / 1000, (cz + s * innerRz) / 1000);
  }
  for (let i = 0; i < segments; i++) {
    const i0 = base + i * 2;
    mesh.indices.push(i0, i0 + 1, i0 + 3, i0, i0 + 3, i0 + 2);
  }
}

function addQuarterDisk(
  mesh: ButorHalo,
  cx: number,
  y: number,
  cz: number,
  rx: number,
  rz: number,
  segments: number,
  up: boolean,
): void {
  if (!(rx > 0) || !(rz > 0)) return;
  const center = mesh.positions.length / 3;
  mesh.positions.push(cx / 1000, y / 1000, cz / 1000);
  for (let i = 0; i <= segments; i++) {
    const a = (i / segments) * (Math.PI / 2);
    mesh.positions.push((cx + Math.cos(a) * rx) / 1000, y / 1000, (cz + Math.sin(a) * rz) / 1000);
  }
  for (let i = 0; i < segments; i++) {
    if (up) mesh.indices.push(center, center + 1 + i, center + 2 + i);
    else mesh.indices.push(center, center + 2 + i, center + 1 + i);
  }
}

function positiveMm(value: number): boolean {
  return Number.isFinite(value) && value > 0;
}

function emptyMesh(): ButorHalo {
  return { positions: [], indices: [] };
}
