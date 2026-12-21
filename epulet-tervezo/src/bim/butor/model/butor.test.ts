import { describe, expect, it } from "vitest";
import { emptyModel, withRoofs } from "../../../model/mutate";
import type { Roof } from "../../../model/types";
import {
  BUTOR_DEFAULT_MM,
  BUTOR_KINDS,
  BUTOR_MAX_MM,
  BUTOR_MIN_MM,
  BUTOR_SNAP_DEG,
  createButor,
  place,
  rotate,
  setSize,
  type Butor,
  type ButorKind,
} from "./index";

function piece(kind: ButorKind, id = kind.toLowerCase()): Butor {
  const created = createButor({ id, kind, x: 100, y: 200, eszkozId: 7 });
  if (!created) throw new Error(kind);
  return created;
}

describe("bútor alapméret", () => {
  it.each(BUTOR_KINDS)("%s a katalógus millimétereivel jön létre", (kind) => {
    const butor = piece(kind);
    expect(butor).toEqual({
      id: kind.toLowerCase(),
      kind,
      eszkozId: 7,
      x: 100,
      y: 200,
      ...BUTOR_DEFAULT_MM[kind],
      rotationDeg: 0,
    });
  });

  it("ágy, kanapé, szekrény, lámpatest, asztal és szék mérete rögzített", () => {
    expect(BUTOR_DEFAULT_MM.AGY).toEqual({ widthMm: 2000, depthMm: 1600, heightMm: 450 });
    expect(BUTOR_DEFAULT_MM.KANAPE).toEqual({ widthMm: 2200, depthMm: 900, heightMm: 850 });
    expect(BUTOR_DEFAULT_MM.SZEKRENY).toEqual({ widthMm: 1200, depthMm: 600, heightMm: 2200 });
    expect(BUTOR_DEFAULT_MM.LAMPATEST).toEqual({ widthMm: 200, depthMm: 200, heightMm: 1600 });
    expect(BUTOR_DEFAULT_MM.ASZTAL).toEqual({ widthMm: 1400, depthMm: 800, heightMm: 750 });
    expect(BUTOR_DEFAULT_MM.SZEK).toEqual({ widthMm: 450, depthMm: 450, heightMm: 900 });
    expect(BUTOR_DEFAULT_MM.KAD).toEqual({ widthMm: 1700, depthMm: 750, heightMm: 580 });
    expect(BUTOR_DEFAULT_MM.SAROKKAD).toEqual({ widthMm: 1400, depthMm: 1400, heightMm: 580 });
    expect(BUTOR_DEFAULT_MM.FALIWC).toEqual({ widthMm: 370, depthMm: 540, heightMm: 400 });
    expect(BUTOR_DEFAULT_MM.ALLOWC).toEqual({ widthMm: 380, depthMm: 680, heightMm: 800 });
    expect(BUTOR_DEFAULT_MM.ZUHANYZO).toEqual({ widthMm: 900, depthMm: 900, heightMm: 2000 });
    expect(BUTOR_DEFAULT_MM.FURDOBUTOR).toEqual({ widthMm: 800, depthMm: 460, heightMm: 850 });
    expect(BUTOR_DEFAULT_MM.KEZMOSO).toEqual({ widthMm: 600, depthMm: 480, heightMm: 850 });
    expect(BUTOR_DEFAULT_MM.DUPLAKEZMOSO).toEqual({ widthMm: 1200, depthMm: 500, heightMm: 850 });
    expect(BUTOR_DEFAULT_MM.CSAP).toEqual({ widthMm: 160, depthMm: 200, heightMm: 280 });
  });

  it("hiányzó eszkozId null, a megadott nulla megmarad", () => {
    expect(createButor({ id: "a", kind: "AGY", x: 0, y: 0 })?.eszkozId).toBeNull();
    expect(createButor({ id: "a", kind: "SZEK", x: 1, y: 2, eszkozId: 0 })?.eszkozId).toBe(0);
  });

  it("hibás fajta, üres id vagy nem véges hely nélkül nincs bútor", () => {
    expect(createButor({ id: "a", kind: "ASZTAL2" as ButorKind, x: 0, y: 0 })).toBeNull();
    expect(createButor({ id: "  ", kind: "AGY", x: 0, y: 0 })).toBeNull();
    expect(createButor({ id: "a", kind: "AGY", x: Number.NaN, y: 0 })).toBeNull();
    expect(createButor({ id: "a", kind: "AGY", x: 0, y: 0, eszkozId: Number.POSITIVE_INFINITY })).toBeNull();
  });
});

describe("setSize", () => {
  it("minden oldalt 50 és 6000 mm közé szorít, a többi mezőt hagyja", () => {
    const bed = piece("AGY");
    const sized = setSize(bed, 10, 7000, 800);
    expect(BUTOR_MIN_MM).toBe(50);
    expect(BUTOR_MAX_MM).toBe(6000);
    expect(sized).toEqual({ ...bed, widthMm: 50, depthMm: 6000, heightMm: 800 });
    expect(bed.widthMm).toBe(2000);
  });

  it("a határokat megtartja, a sávon belüli értéket nem cseréli le", () => {
    const chair = piece("SZEK");
    expect(setSize(chair, 50, 6000, 450)).toMatchObject({ widthMm: 50, depthMm: 6000, heightMm: 450 });
    expect(setSize(chair, 450, 450, 900)).toBe(chair);
  });

  it("nem véges oldal esetén a bútor maga jön vissza", () => {
    const table = piece("ASZTAL");
    expect(setSize(table, Number.NaN, 800, 750)).toBe(table);
    expect(setSize(table, 1400, Number.POSITIVE_INFINITY, 750)).toBe(table);
  });
});

describe("rotate", () => {
  it("szabad szöget tárol, ha nem kérünk rácsot", () => {
    const lamp = piece("LAMPATEST");
    const turned = rotate(lamp, 22.4);
    expect(turned.rotationDeg).toBe(22.4);
    expect(rotate(lamp, 22.4, false).rotationDeg).toBe(22.4);
    expect(lamp.rotationDeg).toBe(0);
    expect(turned.kind).toBe("LAMPATEST");
    expect(turned.widthMm).toBe(200);
  });

  it("kérésre 15 fokra kerekít, és nem tekeri 0..360 közé", () => {
    const sofa = piece("KANAPE");
    expect(BUTOR_SNAP_DEG).toBe(15);
    expect(rotate(sofa, 7, true).rotationDeg).toBe(0);
    expect(rotate(sofa, 7.5, true).rotationDeg).toBe(15);
    expect(rotate(sofa, 10, true).rotationDeg).toBe(15);
    expect(rotate(sofa, 22.4, true).rotationDeg).toBe(15);
    expect(rotate(sofa, 22.6, true).rotationDeg).toBe(30);
    expect(rotate(sofa, -7.5, true).rotationDeg).toBe(0);
    expect(rotate(sofa, -8, true).rotationDeg).toBe(-15);
    expect(rotate(sofa, 370, true).rotationDeg).toBe(375);
    const at15 = rotate(sofa, 15, true);
    expect(at15.rotationDeg).toBe(15);
    expect(rotate(at15, 15, true)).toBe(at15);
  });

  it("nem véges szög nem forgat", () => {
    const wardrobe = piece("SZEKRENY");
    expect(rotate(wardrobe, Number.NaN, true)).toBe(wardrobe);
  });
});

describe("place", () => {
  const roof: Roof = {
    id: "r1",
    kind: "LAPOS",
    eszkozId: null,
    roomIds: [],
    pitchPermille: 0,
    eaveMm: 0,
  };

  it("a butorok opcionális listára fűz, a schemaVersion 1 marad", () => {
    const source = withRoofs(emptyModel("nappali"), [roof]);
    const bed = piece("AGY", "agy1");
    const placed = place(source, bed);
    expect(Object.prototype.hasOwnProperty.call(source, "butorok")).toBe(false);
    expect(source.schemaVersion).toBe(1);
    expect(placed).not.toBe(source);
    expect(placed.schemaVersion).toBe(1);
    expect(placed.unit).toBe("mm");
    expect(placed.name).toBe("nappali");
    expect(placed.walls).toEqual([]);
    expect(placed.roofs).toEqual([roof]);
    expect(placed.butorok).toEqual([bed]);
  });

  it("a második bútort a lista végére teszi, az első modellt nem írja", () => {
    const first = place(emptyModel(), piece("ASZTAL", "a1"));
    const second = place(first, piece("SZEK", "sz1"));
    expect(first.butorok?.map((item) => item.id)).toEqual(["a1"]);
    expect(second.butorok?.map((item) => item.id)).toEqual(["a1", "sz1"]);
    expect(second.schemaVersion).toBe(1);
    expect(second.butorok?.[1]).toMatchObject({ kind: "SZEK", widthMm: 450, depthMm: 450, heightMm: 900 });
  });

  it("foglalt id, hibás bútor vagy idegen séma esetén a modell ugyanaz", () => {
    const placed = place(emptyModel(), piece("AGY", "agy1"));
    expect(place(placed, piece("SZEK", "agy1"))).toBe(placed);
    const broken = { ...piece("AGY", "x"), kind: "PAD" as ButorKind };
    expect(place(placed, broken)).toBe(placed);
    const foreign = { schemaVersion: 2 as 1, butorok: [] as Butor[] };
    expect(place(foreign, piece("SZEK", "sz1"))).toBe(foreign);
  });

  it("a lista nélküli 1-es modell JSON-ja butorok nélkül is 1-es marad", () => {
    const bare = emptyModel();
    const saved = JSON.parse(JSON.stringify(bare)) as { schemaVersion: number; butorok?: unknown };
    expect(saved.schemaVersion).toBe(1);
    expect(saved.butorok).toBeUndefined();
    const placed = place(bare, piece("KANAPE", "k1"));
    const roundTrip = JSON.parse(JSON.stringify(placed)) as { schemaVersion: number; butorok: { id: string }[] };
    expect(roundTrip.schemaVersion).toBe(1);
    expect(roundTrip.butorok.map((item) => item.id)).toEqual(["k1"]);
  });
});
