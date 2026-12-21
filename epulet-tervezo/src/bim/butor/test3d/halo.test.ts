import { describe, expect, it } from "vitest";
import { butorHalo, type ButorFajta, type ButorHalo } from "./index";

const KINDS = [
  "bed",
  "sofa",
  "wardrobe",
  "lamp",
  "table",
  "chair",
  "bath",
  "cornerBath",
  "wallToilet",
  "floorToilet",
  "shower",
  "bathCabinet",
  "basin",
  "doubleBasin",
  "faucet",
] as const satisfies readonly ButorFajta[];

interface Bounds {
  minX: number;
  maxX: number;
  minY: number;
  maxY: number;
  minZ: number;
  maxZ: number;
}

function boundsOf(mesh: ButorHalo): Bounds {
  expect(mesh.positions.length).toBeGreaterThan(0);
  let minX = Infinity;
  let maxX = -Infinity;
  let minY = Infinity;
  let maxY = -Infinity;
  let minZ = Infinity;
  let maxZ = -Infinity;
  for (let i = 0; i < mesh.positions.length; i += 3) {
    const x = mesh.positions[i];
    const y = mesh.positions[i + 1];
    const z = mesh.positions[i + 2];
    minX = Math.min(minX, x);
    maxX = Math.max(maxX, x);
    minY = Math.min(minY, y);
    maxY = Math.max(maxY, y);
    minZ = Math.min(minZ, z);
    maxZ = Math.max(maxZ, z);
  }
  return { minX, maxX, minY, maxY, minZ, maxZ };
}

interface FlatTri {
  y: number;
  ny: number;
  ax: number;
  az: number;
  bx: number;
  bz: number;
  cx: number;
  cz: number;
}

function flatTriangles(mesh: ButorHalo): FlatTri[] {
  const out: FlatTri[] = [];
  for (let i = 0; i < mesh.indices.length; i += 3) {
    const ia = mesh.indices[i] * 3;
    const ib = mesh.indices[i + 1] * 3;
    const ic = mesh.indices[i + 2] * 3;
    const ax = mesh.positions[ia];
    const ay = mesh.positions[ia + 1];
    const az = mesh.positions[ia + 2];
    const bx = mesh.positions[ib];
    const by = mesh.positions[ib + 1];
    const bz = mesh.positions[ib + 2];
    const cx = mesh.positions[ic];
    const cy = mesh.positions[ic + 1];
    const cz = mesh.positions[ic + 2];
    if (Math.abs(ay - by) > 1e-5 || Math.abs(ay - cy) > 1e-5) continue;
    const ny = (bz - az) * (cx - ax) - (bx - ax) * (cz - az);
    if (Math.abs(ny) < 1e-8) continue;
    out.push({ y: ay, ny, ax, az, bx, bz, cx, cz });
  }
  return out;
}

function coversPlan(tri: FlatTri, x: number, z: number): boolean {
  const v0x = tri.cx - tri.ax;
  const v0z = tri.cz - tri.az;
  const v1x = tri.bx - tri.ax;
  const v1z = tri.bz - tri.az;
  const v2x = x - tri.ax;
  const v2z = z - tri.az;
  const dot00 = v0x * v0x + v0z * v0z;
  const dot01 = v0x * v1x + v0z * v1z;
  const dot02 = v0x * v2x + v0z * v2z;
  const dot11 = v1x * v1x + v1z * v1z;
  const dot12 = v1x * v2x + v1z * v2z;
  const den = dot00 * dot11 - dot01 * dot01;
  if (Math.abs(den) < 1e-14) return false;
  const inv = 1 / den;
  const u = (dot11 * dot02 - dot01 * dot12) * inv;
  const v = (dot00 * dot12 - dot01 * dot02) * inv;
  return u >= -1e-5 && v >= -1e-5 && u + v <= 1 + 1e-5;
}

/** A belső fenék +Y felé néz, a külső alj −Y felé, és a kettő nem ugyanaz a lap. */
function expectClosedTubBottom(mesh: ButorHalo, points: ReadonlyArray<readonly [number, number]>): void {
  expectSolid(mesh);
  const flats = flatTriangles(mesh);
  const interior = flats.filter((tri) => tri.ny > 0 && tri.y > 0.02 && tri.y < 0.2);
  const exterior = flats.filter((tri) => tri.ny < 0 && tri.y < 0.015);
  expect(interior.length).toBeGreaterThan(8);
  expect(exterior.length).toBeGreaterThan(8);
  for (const [x, z] of points) {
    const inner = interior.filter((tri) => coversPlan(tri, x, z));
    const outer = exterior.filter((tri) => coversPlan(tri, x, z));
    expect(inner.length, `${x},${z} belső fenék`).toBeGreaterThan(0);
    expect(outer.length, `${x},${z} külső alj`).toBeGreaterThan(0);
    expect(Math.min(...inner.map((tri) => tri.y))).toBeGreaterThan(Math.max(...outer.map((tri) => tri.y)));
  }
}

function expectSolid(mesh: ButorHalo): void {
  expect(Array.isArray(mesh.positions)).toBe(true);
  expect(Array.isArray(mesh.indices)).toBe(true);
  expect(mesh.positions.length % 3).toBe(0);
  expect(mesh.indices.length % 3).toBe(0);
  expect(mesh.indices.length).toBeGreaterThan(0);
  const vertexCount = mesh.positions.length / 3;
  for (const index of mesh.indices) {
    expect(index).toBeGreaterThanOrEqual(0);
    expect(index).toBeLessThan(vertexCount);
  }
  for (const value of mesh.positions) expect(Number.isFinite(value)).toBe(true);
}

describe("butorHalo", () => {
  it("builds a 1200x600x2200 wardrobe 2.2 m tall on the plan origin", () => {
    const mesh = butorHalo("wardrobe", 1200, 600, 2200);
    expectSolid(mesh);
    const bounds = boundsOf(mesh);
    expect(bounds.minY).toBeCloseTo(0, 6);
    expect(bounds.maxY).toBeCloseTo(2.2, 6);
    expect(bounds.maxY - bounds.minY).toBeCloseTo(2.2, 6);
    expect(bounds.minX).toBeCloseTo(-0.6, 6);
    expect(bounds.maxX).toBeCloseTo(0.6, 6);
    expect(bounds.minZ).toBeCloseTo(-0.3, 6);
    expect(bounds.maxZ).toBeCloseTo(0.3, 6);
    expect(butorHalo("szekreny", 1200, 600, 2200).positions).toEqual(mesh.positions);
    expect(butorHalo("SZEKRENY", 1200, 600, 2200).positions).toEqual(mesh.positions);
  });

  it("scales each kind to the given height in metres", () => {
    for (const kind of KINDS) {
      const bounds = boundsOf(butorHalo(kind, 1000, 800, 2200));
      if (kind !== "wallToilet") expect(bounds.minY, kind).toBeCloseTo(0, 5);
      else expect(bounds.minY, kind).toBeGreaterThan(0);
      expect(bounds.maxY, kind).toBeCloseTo(2.2, 5);
    }
  });

  it("fills the plan footprint of every kind except the lamp and the faucet", () => {
    for (const kind of KINDS) {
      if (kind === "lamp" || kind === "faucet") continue;
      const bounds = boundsOf(butorHalo(kind, 1000, 800, 900));
      expect(bounds.maxX - bounds.minX, kind).toBeCloseTo(1, 5);
      expect(bounds.maxZ - bounds.minZ, kind).toBeCloseTo(0.8, 5);
      expect(bounds.minX, kind).toBeCloseTo(-0.5, 5);
      expect(bounds.minZ, kind).toBeCloseTo(-0.4, 5);
    }
  });

  it("builds a lamp from a thin pole and a small head, not a room-sized cube", () => {
    const mesh = butorHalo("lamp", 5000, 4000, 2700);
    expect(butorHalo("LAMPATEST", 5000, 4000, 2700).positions).toEqual(mesh.positions);
    expectSolid(mesh);
    expect(mesh.indices).toHaveLength(72);
    const bounds = boundsOf(mesh);
    expect(bounds.minY).toBeCloseTo(0, 5);
    expect(bounds.maxY).toBeCloseTo(2.7, 5);
    expect(bounds.maxX - bounds.minX).toBeLessThan(0.45);
    expect(bounds.maxZ - bounds.minZ).toBeLessThan(0.45);
    expect(bounds.maxX - bounds.minX).toBeGreaterThan(0.05);

    let poleTop = 0;
    let headBottom = Infinity;
    let headSpan = 0;
    for (let i = 0; i < mesh.positions.length; i += 3) {
      const x = mesh.positions[i];
      const y = mesh.positions[i + 1];
      const z = mesh.positions[i + 2];
      const onPole = Math.abs(x) < 0.03 && Math.abs(z) < 0.03;
      if (onPole) poleTop = Math.max(poleTop, y);
      else {
        headBottom = Math.min(headBottom, y);
        headSpan = Math.max(headSpan, Math.abs(x), Math.abs(z));
      }
    }
    expect(poleTop).toBeLessThan(bounds.maxY - 0.05);
    expect(headBottom).toBeGreaterThan(1.5);
    expect(headSpan).toBeGreaterThan(0.05);
    expect(headSpan).toBeLessThan(0.25);
  });

  it("a kád és a sarokkád alja zárt háromszögeket tartalmaz", () => {
    const kadBelso: ReadonlyArray<readonly [number, number]> = [
      [0, 0],
      [0.5, 0],
      [-0.5, 0],
      [0, 0.2],
      [0, -0.2],
    ];
    expectClosedTubBottom(butorHalo("KAD", 1700, 750, 580), kadBelso);
    expectClosedTubBottom(butorHalo("bath", 1700, 750, 580), kadBelso);

    const sarok = -0.7;
    const sarokBelso: Array<[number, number]> = [];
    for (const radius of [0.4, 0.7, 1.05]) {
      for (const deg of [25, 45, 65]) {
        const angle = (deg * Math.PI) / 180;
        sarokBelso.push([sarok + Math.cos(angle) * radius, sarok + Math.sin(angle) * radius]);
      }
    }
    expectClosedTubBottom(butorHalo("SAROKKAD", 1400, 1400, 580), sarokBelso);
    expectClosedTubBottom(butorHalo("cornerBath", 1400, 1400, 580), sarokBelso);
  });

  it("a kád, a WC, a kézmosó és a zuhanyzó nem egyetlen tömör doboz", () => {
    const kad = butorHalo("KAD", 1700, 750, 580);
    const wc = butorHalo("ALLOWC", 380, 680, 800);
    const mosdo = butorHalo("DUPLAKEZMOSO", 1200, 500, 850);
    const zuhany = butorHalo("ZUHANYZO", 900, 900, 2000);
    const szekreny = butorHalo("SZEKRENY", 1200, 600, 2200);
    for (const mesh of [kad, wc, mosdo, zuhany, szekreny]) {
      expectSolid(mesh);
      expect(mesh.indices.length).toBeGreaterThan(36);
    }
    expect(butorHalo("kad", 1700, 750, 580).positions).toEqual(kad.positions);
    const kadY = kad.positions.filter((_, index) => index % 3 === 1);
    expect(Math.min(...kadY)).toBeCloseTo(0, 5);
    expect(Math.max(...kadY)).toBeCloseTo(0.58, 5);
    expect(kadY.some((y) => y > 0.02 && y < 0.4)).toBe(true);
  });

  it("returns an empty mesh for a non-positive size", () => {
    expect(butorHalo("wardrobe", 0, 600, 2200)).toEqual({ positions: [], indices: [] });
    expect(butorHalo("chair", 450, -10, 900)).toEqual({ positions: [], indices: [] });
    expect(butorHalo("table", Number.NaN, 800, 750)).toEqual({ positions: [], indices: [] });
  });
});
