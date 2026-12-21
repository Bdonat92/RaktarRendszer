import {
  ELSZIVO_ALJA_MM,
  FELSO_ALJA_MM,
  MOSOGATO_PEREM_MM,
  MUNKALAP_TETO_MM,
  SUTO_ALJA_MM,
  isKonyhaFajta,
} from "./fajtak";

export interface KonyhaHalo {
  positions: number[];
  indices: number[];
}

const BOX_INDICES = [
  0, 3, 2, 0, 2, 1,
  4, 5, 6, 4, 6, 7,
  0, 4, 5, 0, 5, 1,
  3, 2, 6, 3, 6, 7,
  1, 2, 6, 1, 6, 5,
  0, 4, 7, 0, 7, 3,
];

/**
 * Konyhai test dobozokból, méterben. A padlón álló darab alja y = 0.
 * A felső szekrény, a páraelszívó, a munkalap, a mosogató és a sütő a saját magasságán ül.
 * Ismeretlen fajta vagy nem pozitív méret üres háló.
 */
export function konyhaHalo(
  fajta: string,
  szelessegMm: number,
  melysegMm: number,
  magassagMm: number,
): KonyhaHalo {
  const mesh = emptyMesh();
  if (!isKonyhaFajta(fajta) || !positiveMm(szelessegMm) || !positiveMm(melysegMm) || !positiveMm(magassagMm)) {
    return mesh;
  }
  switch (fajta) {
    case "ALSOSZEKRENY":
      addAlsoSzekreny(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "FELSOSZEKRENY":
      addFelsoSzekreny(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "KAMRASZEKRENY":
      addKamraSzekreny(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "MUNKALAP":
      addMunkalap(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "MOSOGATO":
      addMosogato(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "TUZHELY":
      addTuzhely(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "SUTO":
      addSuto(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "HUTO":
      addHuto(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "MOSOGATOGEP":
      addMosogatogep(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    case "PARAELSZIVO":
      addParaelszivo(mesh, szelessegMm, melysegMm, magassagMm);
      break;
    default: {
      const unknown: never = fajta;
      return unknown;
    }
  }
  return mesh;
}

function addAlsoSzekreny(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const plinth = Math.min(80, heightMm * 0.12);
  const topT = Math.min(30, heightMm * 0.06);
  const inset = Math.min(20, widthMm * 0.04, depthMm * 0.04);
  addBox(mesh, -halfW + inset, 0, -halfD + inset, halfW - inset, plinth, halfD - inset);
  addBox(mesh, -halfW, plinth, -halfD, halfW, heightMm - topT, halfD);
  addBox(mesh, -halfW, heightMm - topT, -halfD, halfW, heightMm, halfD);
  const doorT = Math.min(18, depthMm * 0.06);
  addBox(mesh, -halfW + 8, plinth + 8, halfD - doorT, halfW - 8, heightMm - topT - 8, halfD);
  const handleW = Math.min(widthMm * 0.28, 90);
  addBox(mesh, -handleW / 2, heightMm * 0.55, halfD, handleW / 2, heightMm * 0.55 + 12, halfD + 16);
}

function addFelsoSzekreny(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const y0 = FELSO_ALJA_MM;
  const y1 = y0 + heightMm;
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, y0, -halfD, halfW, y1, halfD);
  const doorT = Math.min(16, depthMm * 0.08);
  addBox(mesh, -halfW + 6, y0 + 6, halfD - doorT, halfW - 6, y1 - 6, halfD);
  const handleW = Math.min(widthMm * 0.26, 80);
  addBox(mesh, -handleW / 2, y0 + heightMm * 0.18, halfD, handleW / 2, y0 + heightMm * 0.18 + 10, halfD + 14);
}

function addKamraSzekreny(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const plinth = Math.min(80, heightMm * 0.05);
  addBox(mesh, -halfW + 10, 0, -halfD + 10, halfW - 10, plinth, halfD - 10);
  addBox(mesh, -halfW, plinth, -halfD, halfW, heightMm, halfD);
  const doorT = Math.min(18, depthMm * 0.06);
  const gap = Math.min(8, widthMm * 0.02);
  addBox(mesh, -halfW + 6, plinth + 8, halfD - doorT, -gap, heightMm - 8, halfD);
  addBox(mesh, gap, plinth + 8, halfD - doorT, halfW - 6, heightMm - 8, halfD);
  addBox(mesh, -gap - 14, heightMm * 0.48, halfD, -gap - 4, heightMm * 0.48 + 80, halfD + 14);
  addBox(mesh, gap + 4, heightMm * 0.48, halfD, gap + 14, heightMm * 0.48 + 80, halfD + 14);
}

function addMunkalap(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const thickness = Math.min(heightMm, MUNKALAP_TETO_MM);
  const top = MUNKALAP_TETO_MM;
  const y0 = Math.max(0, top - thickness);
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, y0, -halfD, halfW, top, halfD);
  const lip = Math.min(18, thickness);
  addBox(mesh, -halfW, y0 - lip, halfD - Math.min(24, depthMm * 0.08), halfW, y0, halfD);
}

function addMosogato(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const rim = MOSOGATO_PEREM_MM;
  const basinH = Math.min(Math.max(heightMm * 0.7, 80), 220);
  const y0 = Math.max(0, rim - basinH);
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const wall = Math.min(40, widthMm * 0.08, depthMm * 0.08);
  addBox(mesh, -halfW, rim - 20, -halfD, halfW, rim, halfD);
  addBox(mesh, -halfW + wall, y0, -halfD + wall, halfW - wall, y0 + 12, halfD - wall);
  addBox(mesh, -halfW + wall, y0, -halfD + wall, -halfW + wall + 12, rim - 20, halfD - wall);
  addBox(mesh, halfW - wall - 12, y0, -halfD + wall, halfW - wall, rim - 20, halfD - wall);
  addBox(mesh, -halfW + wall, y0, -halfD + wall, halfW - wall, rim - 20, -halfD + wall + 12);
  addBox(mesh, -halfW + wall, y0, halfD - wall - 12, halfW - wall, rim - 20, halfD - wall);
  const tapH = Math.min(Math.max(heightMm * 0.3, 80), 180);
  addBox(mesh, -12, rim, -halfD + 20, 12, rim + tapH, -halfD + 44);
  addBox(mesh, -10, rim + tapH - 16, -halfD + 20, 10, rim + tapH, 20);
}

function addTuzhely(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const topT = Math.min(40, heightMm * 0.08);
  addBox(mesh, -halfW, 0, -halfD, halfW, heightMm - topT, halfD);
  addBox(mesh, -halfW, heightMm - topT, -halfD, halfW, heightMm, halfD);
  const burner = Math.min(widthMm, depthMm) * 0.16;
  const dx = widthMm * 0.22;
  const dz = depthMm * 0.2;
  const yb = heightMm;
  const yt = heightMm + Math.min(12, topT);
  for (const x of [-dx, dx]) {
    for (const z of [-dz, dz]) {
      addBox(mesh, x - burner / 2, yb, z - burner / 2, x + burner / 2, yt, z + burner / 2);
    }
  }
  const doorT = Math.min(16, depthMm * 0.05);
  addBox(mesh, -halfW + 10, heightMm * 0.12, halfD - doorT, halfW - 10, heightMm * 0.62, halfD);
  addBox(mesh, -widthMm * 0.2, heightMm * 0.58, halfD, widthMm * 0.2, heightMm * 0.58 + 12, halfD + 14);
}

function addSuto(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const y0 = SUTO_ALJA_MM;
  const y1 = y0 + heightMm;
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, y0, -halfD, halfW, y1, halfD);
  const doorT = Math.min(18, depthMm * 0.06);
  addBox(mesh, -halfW + 8, y0 + 8, halfD - doorT, halfW - 8, y1 - heightMm * 0.18, halfD);
  addBox(mesh, -widthMm * 0.28, y0 + heightMm * 0.28, halfD, widthMm * 0.28, y0 + heightMm * 0.62, halfD + 6);
  addBox(mesh, -widthMm * 0.22, y1 - heightMm * 0.12, halfD, widthMm * 0.22, y1 - heightMm * 0.12 + 10, halfD + 14);
  addBox(mesh, -halfW + 12, y1 - heightMm * 0.16, halfD - doorT, halfW - 12, y1 - 6, halfD);
}

function addHuto(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, 0, -halfD, halfW, heightMm, halfD);
  const split = heightMm * 0.68;
  const doorT = Math.min(20, depthMm * 0.05);
  addBox(mesh, -halfW + 6, 8, halfD - doorT, halfW - 6, split - 6, halfD);
  addBox(mesh, -halfW + 6, split + 6, halfD - doorT, halfW - 6, heightMm - 8, halfD);
  addBox(mesh, halfW - 28, heightMm * 0.28, halfD, halfW - 16, heightMm * 0.52, halfD + 16);
  addBox(mesh, halfW - 28, split + heightMm * 0.08, halfD, halfW - 16, split + heightMm * 0.2, halfD + 16);
}

function addMosogatogep(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  const plinth = Math.min(40, heightMm * 0.06);
  addBox(mesh, -halfW + 8, 0, -halfD + 8, halfW - 8, plinth, halfD - 8);
  addBox(mesh, -halfW, plinth, -halfD, halfW, heightMm, halfD);
  const doorT = Math.min(16, depthMm * 0.05);
  addBox(mesh, -halfW + 8, plinth + 8, halfD - doorT, halfW - 8, heightMm - heightMm * 0.14, halfD);
  addBox(mesh, -widthMm * 0.22, heightMm - heightMm * 0.1, halfD, widthMm * 0.22, heightMm - heightMm * 0.1 + 10, halfD + 14);
  addBox(mesh, -halfW + 10, heightMm - heightMm * 0.12, halfD - doorT, halfW - 10, heightMm - 6, halfD);
}

function addParaelszivo(mesh: KonyhaHalo, widthMm: number, depthMm: number, heightMm: number): void {
  const y0 = ELSZIVO_ALJA_MM;
  const canopy = Math.min(heightMm, Math.max(40, heightMm * 0.55));
  const halfW = widthMm / 2;
  const halfD = depthMm / 2;
  addBox(mesh, -halfW, y0, -halfD, halfW, y0 + canopy, halfD);
  const chimW = widthMm * 0.36;
  const chimD = depthMm * 0.4;
  addBox(mesh, -chimW / 2, y0 + canopy, -halfD, chimW / 2, y0 + heightMm, -halfD + chimD);
}

function addBox(
  mesh: KonyhaHalo,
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

function emptyMesh(): KonyhaHalo {
  return { positions: [], indices: [] };
}
