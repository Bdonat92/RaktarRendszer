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
