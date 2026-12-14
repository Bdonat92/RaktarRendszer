import { describe, expect, it } from "vitest";
import { createButor } from "../bim/butor/model/butor";
import { createLepcso } from "../bim/lepcso";
import { createPiller } from "../bim/piller";
import { createReteg } from "../bim/retegrad";
import { round2, signedAreaMm2, wallPieces } from "./geometry";
import { buildingDocument, parseApiDocument, parseBuildingModel } from "./io";
import {
  addElectrical,
  addNode,
  addOpening,
  addPolylineWall,
  addRoute,
  addWall,
  assignSurface,
  emptyModel,
  moveNode,
  snapCloseNodes,
  withRoofs,
} from "./mutate";
import { quantities } from "./quantities";
import { detectRooms, roomIdForWalls } from "./rooms";
import { sampleModel } from "./sample";
import type { BuildingModel, QuantityLine, Roof, WallDraft } from "./types";
import { disposeObject, shellGroup } from "../ui/buildingScene";
import { buildingGlb } from "../ui/gltfExport";

const MASONRY: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

function cents(value: number): number {
  return Math.round(value * 100);
}

function sumDiscipline(lines: QuantityLine[], discipline: QuantityLine["discipline"]): number {
  return lines.filter((line) => line.discipline === discipline).reduce((sum, line) => sum + line.quantity, 0);
}

function rectangle(close = true): BuildingModel {
  let model = emptyModel("téglalap");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addNode(model, 0, 3000, "n4");
  model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
  model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
  if (close) {
    model = addWall(model, ["n4", "n1"], { ...MASONRY, id: "w4" });
  } else {
    model = addNode(model, 0, 50, "n5");
    model = addWall(model, ["n4", "n5"], { ...MASONRY, id: "w4" });
  }
  return model;
}

function withDoor(model: BuildingModel, offsetMm = 500, widthMm = 900) {
  return addOpening(model, {
    id: "o1",
    wallId: "w1",
    eszkozId: null,
    kind: "AJTO",
    offsetMm,
    widthMm,
    heightMm: 2100,
    sillMm: 0,
  });
}

describe("wall quantities", () => {
  it("sums a 4000×3000 rectangle to 37.8 m2 without openings", () => {
    const lines = quantities(rectangle());
    const walls = lines.filter((line) => line.discipline === "FALAZAT");
    expect(walls).toHaveLength(4);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3780);
    expect(walls.map((line) => cents(line.quantity)).sort((a, b) => a - b)).toEqual([810, 810, 1080, 1080]);
  });

  it("subtracts a 900×2100 door to 35.91 m2 net", () => {
    const placed = withDoor(rectangle());
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const lines = quantities(placed.model);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
    const doorWall = lines.find((line) => line.label.includes("w1"));
    expect(doorWall?.quantity).toBeCloseTo(8.91, 2);
    expect(cents(doorWall?.quantity ?? 0)).toBe(891);
    const opening = lines.find((line) => line.discipline === "NYILASZARO");
    expect(opening).toMatchObject({ unit: "db", quantity: 1, label: "Ajtó o1" });
  });

  it("treats one closed polyline as the same gross area and one room", () => {
    let model = emptyModel("hurok");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addNode(model, 4000, 3000, "n3");
    model = addNode(model, 0, 3000, "n4");
    model = addWall(model, ["n1", "n2", "n3", "n4", "n1"], { ...MASONRY, id: "w1" });
    const lines = quantities(model);
    const falak = lines.filter((line) => line.discipline === "FALAZAT");
    expect(falak).toHaveLength(1);
    expect(cents(falak[0].quantity)).toBe(3780);
    expect(lines.some((line) => line.discipline === "KONSZIGNACIO")).toBe(false);
    expect(detectRooms(model)).toHaveLength(1);
  });

  it("uses the same centreline area for drywall", () => {
    let model = rectangle();
    model = {
      ...model,
      walls: model.walls.map((wall) => ({ ...wall, discipline: "SZARAZEPITES" as const, thicknessMm: 75 })),
    };
    const lines = quantities(model);
    const falak = lines.filter((line) => line.discipline === "SZARAZEPITES");
    expect(falak).toHaveLength(4);
    expect(cents(sumDiscipline(lines, "SZARAZEPITES"))).toBe(3780);
    expect(lines.find((line) => line.discipline === "FALALLAPOT")?.label).toBe("Új fal");
    expect(cents(sumDiscipline(lines, "FALALLAPOT"))).toBe(3780);
  });
});

describe("openings", () => {
  it("rejects an opening that sticks out and leaves the model unchanged", () => {
    const model = rectangle();
    const snapshot = JSON.stringify(model);
    const past = withDoor(model, 3500, 900);
    expect(past.ok).toBe(false);
    if (!past.ok) expect(past.error.length).toBeGreaterThan(0);
    expect(JSON.stringify(model)).toBe(snapshot);
    expect(model.openings).toHaveLength(0);

    const before = withDoor(model, 0, 900);
    expect(before.ok).toBe(true);
    if (!before.ok) return;
    const overlap = addOpening(before.model, {
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 800,
      widthMm: 900,
      heightMm: 1200,
      sillMm: 900,
    });
    expect(overlap.ok).toBe(false);
    expect(before.model.openings).toHaveLength(1);
  });

  it("accepts an opening that ends exactly on the wall", () => {
    const placed = withDoor(rectangle(), 3100, 900);
    expect(placed.ok).toBe(true);
  });

  it("rejects an opening whose sill and height pass the wall top", () => {
    const model = rectangle();
    const snapshot = JSON.stringify(model);
    const tooTall = addOpening(model, {
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 300,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 700,
    });
    expect(tooTall.ok).toBe(false);
    if (!tooTall.ok) expect(tooTall.error).toBe("A nyílás túlnyúlik a falon.");
    expect(JSON.stringify(model)).toBe(snapshot);
    expect(model.openings).toHaveLength(0);

    const exact = addOpening(model, {
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 300,
      widthMm: 900,
      heightMm: 2700,
      sillMm: 0,
    });
    expect(exact.ok).toBe(true);
  });
});

describe("rooms", () => {
  it("detects one rectangle and ignores the outer boundary", () => {
    const rooms = detectRooms(rectangle());
    expect(rooms).toHaveLength(1);
    expect(rooms[0].areaM2).toBeCloseTo(12, 6);
    expect(rooms[0].areaM2).toBeCloseTo(Math.abs(signedAreaMm2(rooms[0].polygon)) / 1e6, 6);
    expect(rooms[0].perimeterM).toBeCloseTo(14, 6);
    expect(rooms[0].heightMm).toBe(2700);
    expect(rooms[0].id).toBe(roomIdForWalls(rooms[0].wallIds));
    expect(detectRooms(rectangle())[0].id).toBe(rooms[0].id);
  });

  it("detects the rectangle when walls are stored clockwise", () => {
    let model = emptyModel("óra");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addNode(model, 4000, 3000, "n3");
    model = addNode(model, 0, 3000, "n4");
    model = addWall(model, ["n1", "n4"], { ...MASONRY, id: "w4" });
    model = addWall(model, ["n4", "n3"], { ...MASONRY, id: "w3" });
    model = addWall(model, ["n3", "n2"], { ...MASONRY, id: "w2" });
    model = addWall(model, ["n2", "n1"], { ...MASONRY, id: "w1" });
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(1);
    expect(rooms[0].areaM2).toBeCloseTo(12, 6);
  });

  it("detects an L room once with the polygon area", () => {
    let model = emptyModel("L");
    const points = [
      [0, 0],
      [4000, 0],
      [4000, 2000],
      [2000, 2000],
      [2000, 4000],
      [0, 4000],
    ];
    points.forEach(([x, y], index) => {
      model = addNode(model, x, y, `n${index + 1}`);
    });
    for (let i = 0; i < points.length; i++) {
      const a = `n${i + 1}`;
      const b = `n${((i + 1) % points.length) + 1}`;
      model = addWall(model, [a, b], { ...MASONRY, id: `w${i + 1}` });
    }
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(1);
    expect(rooms[0].areaM2).toBeCloseTo(12, 6);
    expect(rooms[0].areaM2).toBeCloseTo(Math.abs(signedAreaMm2(rooms[0].polygon)) / 1e6, 6);
    expect(rooms[0].polygon).toHaveLength(6);
  });

  it("detects an L with one diagonal wall", () => {
    let model = emptyModel("L-átló");
    const points = [
      [0, 0],
      [4000, 0],
      [4000, 2000],
      [2000, 4000],
      [0, 4000],
    ];
    points.forEach(([x, y], index) => {
      model = addNode(model, x, y, `n${index + 1}`);
    });
    for (let i = 0; i < points.length; i++) {
      model = addWall(model, [`n${i + 1}`, `n${((i + 1) % points.length) + 1}`], { ...MASONRY, id: `w${i + 1}` });
    }
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(1);
    expect(rooms[0].areaM2).toBeCloseTo(14, 6);
    expect(rooms[0].areaM2).toBeCloseTo(signedAreaMm2(rooms[0].polygon) / 1e6, 6);
  });

  it("does not invent a room across a 50 mm gap", () => {
    expect(detectRooms(rectangle(false))).toHaveLength(0);
    expect(detectRooms(snapCloseNodes(rectangle(false), 1))).toHaveLength(0);
  });

  it("keeps a 0.5 mm gap open until an explicit 1 mm snap", () => {
    let model = emptyModel("rés");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 4000, 0, "n2");
    model = addNode(model, 4000, 3000, "n3");
    model = addNode(model, 0, 3000, "n4");
    model = addNode(model, 0, 0.5, "n5");
    model = addWall(model, ["n1", "n2"], { ...MASONRY, id: "w1" });
    model = addWall(model, ["n2", "n3"], { ...MASONRY, id: "w2" });
    model = addWall(model, ["n3", "n4"], { ...MASONRY, id: "w3" });
    model = addWall(model, ["n4", "n5"], { ...MASONRY, id: "w4" });
    expect(detectRooms(model)).toHaveLength(0);
    const snapped = snapCloseNodes(model, 1);
    expect(snapped).not.toBe(model);
    const rooms = detectRooms(snapped);
    expect(rooms).toHaveLength(1);
    expect(rooms[0].areaM2).toBeCloseTo(12, 4);
  });

  it("splits a mid-edge wall into two rooms whose areas sum to the rectangle", () => {
    let model = rectangle();
    expect(model.walls.every((wall) => wall.nodeIds.length === 2)).toBe(true);
    model = addNode(model, 2000, 0, "n5");
    model = addNode(model, 2000, 3000, "n6");
    model = addWall(model, ["n5", "n6"], { ...MASONRY, id: "w5" });
    expect(model.walls).toHaveLength(5);
    expect(model.walls.find((wall) => wall.id === "w1")?.nodeIds).toEqual(["n1", "n5", "n2"]);
    expect(model.walls.find((wall) => wall.id === "w3")?.nodeIds).toEqual(["n3", "n6", "n4"]);
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(2);
    expect(rooms.reduce((sum, room) => sum + room.areaM2, 0)).toBeCloseTo(12, 6);
    expect(rooms.map((room) => cents(room.areaM2)).sort((a, b) => a - b)).toEqual([600, 600]);
  });

  it("does not split a host when the endpoint misses the wall by 2 mm", () => {
    let model = rectangle();
    model = addNode(model, 2000, 2, "n5");
    model = addNode(model, 2000, 3000, "n6");
    model = addWall(model, ["n5", "n6"], { ...MASONRY, id: "w5" });
    expect(model.walls.find((wall) => wall.id === "w1")?.nodeIds).toEqual(["n1", "n2"]);
    expect(model.walls.find((wall) => wall.id === "w3")?.nodeIds).toEqual(["n3", "n6", "n4"]);
  });

  it("splits two rooms and does not keep the outer boundary", () => {
    let model = emptyModel("kettő");
    const coords: [string, number, number][] = [
      ["n1", 0, 0],
      ["n2", 4000, 0],
      ["n3", 4000, 1500],
      ["n4", 4000, 3000],
      ["n5", 0, 3000],
      ["n6", 0, 1500],
    ];
    for (const [id, x, y] of coords) model = addNode(model, x, y, id);
    const walls: [string, string, string][] = [
      ["w1", "n1", "n2"],
      ["w2", "n2", "n3"],
      ["w3", "n3", "n4"],
      ["w4", "n4", "n5"],
      ["w5", "n5", "n6"],
      ["w6", "n6", "n1"],
      ["w7", "n6", "n3"],
    ];
    for (const [id, a, b] of walls) model = addWall(model, [a, b], { ...MASONRY, id });
    const rooms = detectRooms(model);
    expect(rooms).toHaveLength(2);
    expect(rooms.map((room) => cents(room.areaM2)).sort((a, b) => a - b)).toEqual([600, 600]);
  });
});

describe("surfaces, devices and routes", () => {
  it("paints only the net area of the assigned wall", () => {
    const placed = withDoor(rectangle());
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const rooms = detectRooms(placed.model);
    const painted = assignSurface(placed.model, {
      id: "s1",
      roomId: rooms[0].id,
      kind: "FAL",
      wallId: "w1",
      eszkozId: 5,
      discipline: "FESTES",
    });
    const paint = quantities(painted).filter((line) => line.discipline === "FESTES");
    expect(paint).toHaveLength(1);
    expect(cents(paint[0].quantity)).toBe(891);
    expect(paint[0].unit).toBe("m2");
    expect(paint[0].eszkozId).toBe(5);
    expect(paint[0].label).toContain("w1");
    expect(cents(paint[0].quantity)).not.toBe(3780);
  });

  it("measures a 2000 mm route as 2.00 m", () => {
    let model = emptyModel("nyomvonal");
    model = addRoute(model, {
      id: "p1",
      eszkozId: null,
      system: "VIZ",
      points: [
        { x: 0, y: 0 },
        { x: 2000, y: 0 },
      ],
    });
    model = addRoute(model, {
      id: "p2",
      eszkozId: 9,
      system: "VILLAMOS",
      points: [
        { x: 0, y: 0 },
        { x: 0, y: 1500 },
      ],
    });
    const lines = quantities(model);
    const water = lines.find((line) => line.label.includes("p1"));
    const power = lines.find((line) => line.label.includes("p2"));
    expect(water).toMatchObject({ discipline: "GEPESZET", unit: "m", quantity: 2, eszkozId: null });
    expect(power).toMatchObject({ discipline: "VILLAMOS", unit: "m", quantity: 1.5, eszkozId: 9 });
  });

  it("counts electrical devices per piece", () => {
    let model = emptyModel("villany");
    model = addElectrical(model, { id: "e1", roomId: null, eszkozId: null, kind: "DUGALJ", x: 100, y: 200 });
    const lines = quantities(model);
    expect(lines).toEqual([
      expect.objectContaining({ discipline: "VILLAMOS", unit: "db", quantity: 1, label: "Dugalj e1" }),
    ]);
  });
});

describe("sample fixture and json", () => {
  it("roundtrips schemaVersion 1", () => {
    const model = sampleModel();
    const json = JSON.stringify(model);
    const parsed = parseBuildingModel(JSON.parse(json));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.unit).toBe("mm");
    expect(parsed.model).toEqual(model);
  });

  it("exposes the sample quantities", () => {
    const lines = quantities(sampleModel());
    const byLabel = (part: string) => lines.find((line) => line.label.includes(part));
    expect(cents(byLabel("w1")?.quantity ?? 0)).toBe(891);
    expect(cents(byLabel("w2")?.quantity ?? 0)).toBe(810);
    expect(cents(byLabel("w3")?.quantity ?? 0)).toBe(1080);
    expect(cents(byLabel("w4")?.quantity ?? 0)).toBe(810);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
    expect(byLabel("o1")).toMatchObject({ discipline: "NYILASZARO", quantity: 1, unit: "db" });
    expect(cents(lines.find((line) => line.discipline === "FESTES")?.quantity ?? 0)).toBe(891);
    expect(cents(lines.find((line) => line.discipline === "BURKOLAS")?.quantity ?? 0)).toBe(1200);
    expect(lines.find((line) => line.label.includes("e1"))).toMatchObject({ discipline: "VILLAMOS", quantity: 1, unit: "db" });
    expect(lines.find((line) => line.label.includes("p1"))).toMatchObject({ discipline: "GEPESZET", quantity: 2, unit: "m" });
  });
});

describe("wall solids", () => {
  it("splits the door wall into side pieces and a piece above the opening", () => {
    const placed = withDoor(rectangle());
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const pieces = wallPieces(placed.model).filter((piece) => piece.wallId === "w1");
    const full = pieces.filter((piece) => piece.heightMm === 2700);
    const above = pieces.filter((piece) => Math.abs(piece.heightMm - 600) < 0.01);
    expect(full.reduce((sum, piece) => sum + piece.lengthMm, 0)).toBeCloseTo(3100, 3);
    expect(above.reduce((sum, piece) => sum + piece.lengthMm, 0)).toBeCloseTo(900, 3);
    expect(above[0]?.cy).toBeCloseTo(2400, 3);
  });
});

describe("drawing", () => {
  it("stores a drawn polyline as one wall", () => {
    const model = addPolylineWall(emptyModel(), [
      { x: 0, y: 0 },
      { x: 4000, y: 0 },
      { x: 4000, y: 3000 },
      { x: 0, y: 3000 },
      { x: 0, y: 0 },
    ], MASONRY);
    expect(model.walls).toHaveLength(1);
    expect(model.walls[0].nodeIds).toEqual(["n1", "n2", "n3", "n4", "n1"]);
    expect(detectRooms(model)).toHaveLength(1);
    expect(detectRooms(model)[0].areaM2).toBeCloseTo(12, 6);
  });
});

describe("api document", () => {
  it("keeps room names in the api document and accepts a bare model", () => {
    const model = sampleModel();
    const roomId = detectRooms(model)[0].id;
    const names = { [roomId]: "Konyha" };
    const lines = quantities(model, names);
    const doc = buildingDocument(model, names, lines);
    expect(doc.model).toEqual(model);
    expect(doc.model).not.toHaveProperty("roomNames");
    expect(doc.roomNames[roomId]).toBe("Konyha");
    expect(doc.quantityLines.find((line) => line.discipline === "FESTES")?.roomName).toBe("Konyha");

    const parsed = parseApiDocument(doc);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model).toEqual(model);
    expect(parsed.roomNames).toEqual(names);

    const bare = parseApiDocument(model);
    expect(bare.ok).toBe(true);
    if (!bare.ok) return;
    expect(bare.model).toEqual(model);
    expect(bare.roomNames).toEqual({});

    const onModel = parseApiDocument({ ...model, roomNames: names });
    expect(onModel.ok).toBe(true);
    if (!onModel.ok) return;
    expect(onModel.roomNames).toEqual(names);
    expect(onModel.model).not.toHaveProperty("roomNames");

    const empty = parseApiDocument({ schemaVersion: 1, walls: [], routes: [], devices: [] });
    expect(empty.ok).toBe(true);
    if (!empty.ok) return;
    expect(empty.model.schemaVersion).toBe(1);
    expect(empty.model.unit).toBe("mm");
    expect(empty.model.walls).toEqual([]);
    expect(empty.model.routes).toEqual([]);
    expect(empty.model.electrical).toEqual([]);
    expect(empty.hatter).toBeNull();
  });

  it("keeps a background beside schemaVersion 1", () => {
    const model = emptyModel();
    const doc = buildingDocument(model, {}, [], {
      mmPerPixel: 2.5,
      contentType: "image/png",
      dataUrl: "data:image/png;base64,aaaa",
    });
    expect(doc.model.schemaVersion).toBe(1);
    expect(doc.model).not.toHaveProperty("hatter");
    expect(doc.hatter?.mmPerPixel).toBe(2.5);
    const parsed = parseApiDocument(doc);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.hatter).toEqual(doc.hatter);
  });
});

const GABLE: Roof = {
  id: "t1",
  kind: "NYEREG",
  eszkozId: null,
  roomIds: [],
  pitchPermille: 300,
  eaveMm: 0,
};

describe("roofs", () => {
  it("loads schemaVersion 1 without roofs and keeps a roof on the model", () => {
    const bare = sampleModel();
    expect(bare.roofs).toBeUndefined();
    expect(bare.schemaVersion).toBe(1);
    const parsedBare = parseBuildingModel(JSON.parse(JSON.stringify(bare)));
    expect(parsedBare.ok).toBe(true);
    if (!parsedBare.ok) return;
    expect(parsedBare.model).toEqual(bare);
    expect(parsedBare.model.roofs).toBeUndefined();

    const roofed = withRoofs(bare, [GABLE]);
    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(roofed)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.roofs).toEqual([GABLE]);
    const api = parseApiDocument({ model: roofed, roomNames: { r1: "Konyha" }, quantityLines: [] });
    expect(api.ok).toBe(true);
    if (!api.ok) return;
    expect(api.model.roofs).toEqual([GABLE]);
    expect(api.model).not.toHaveProperty("roomNames");

    const broken = parseBuildingModel(JSON.parse(JSON.stringify({ ...bare, roofs: "rossz" })));
    expect(broken.ok).toBe(true);
    if (!broken.ok) return;
    expect(broken.model.roofs).toBeUndefined();
    expect(broken.model.walls).toHaveLength(bare.walls.length);
  });

  it("uses 12 / cos(atan(0.3)) for a 4×3 m gable at 300‰ and 0 eave", () => {
    const model = withRoofs(sampleModel(), [GABLE]);
    const lines = quantities(model);
    const roof = lines.find((line) => line.label.startsWith("Tető"));
    const expected = 12 / Math.cos(Math.atan(0.3));
    expect(roof).toMatchObject({ discipline: "TETO", unit: "m2", quantity: round2(expected), eszkozId: null, label: "Tető t1" });
    expect(roof?.quantity).toBeCloseTo(expected, 2);
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3591);
    expect(lines.find((line) => line.discipline === "NYILASZARO")).toMatchObject({ quantity: 1, unit: "db" });
    expect(cents(lines.find((line) => line.discipline === "FESTES")?.quantity ?? 0)).toBe(891);
    expect(cents(lines.find((line) => line.discipline === "BURKOLAS")?.quantity ?? 0)).toBe(1200);
    expect(lines.find((line) => line.label.includes("e1"))).toMatchObject({ quantity: 1, unit: "db" });
    expect(lines.find((line) => line.label.includes("p1"))).toMatchObject({ quantity: 2, unit: "m" });
  });

  it("treats a flat roof and a zero-pitch gable as the floor area, and expands the eave rectangle", () => {
    const sample = sampleModel();
    const flat = quantities(withRoofs(sample, [{ ...GABLE, kind: "LAPOS", pitchPermille: 0 }]));
    expect(flat.find((line) => line.discipline === "TETO")?.quantity).toBeCloseTo(12, 2);
    const zeroPitch = quantities(withRoofs(sample, [{ ...GABLE, pitchPermille: 0 }]));
    expect(zeroPitch.find((line) => line.discipline === "TETO")?.quantity).toBeCloseTo(12, 2);
    const overhang = quantities(withRoofs(sample, [{ ...GABLE, kind: "LAPOS", eaveMm: 500 }]));
    expect(overhang.find((line) => line.discipline === "TETO")?.quantity).toBeCloseTo(20, 2);
    const slopedEave = quantities(withRoofs(sample, [{ ...GABLE, eaveMm: 500 }]));
    expect(slopedEave.find((line) => line.discipline === "TETO")?.quantity).toBeCloseTo(20 / Math.cos(Math.atan(0.3)), 2);

    const roomId = detectRooms(sample)[0].id;
    const named = quantities(withRoofs(sample, [{ ...GABLE, roomIds: [roomId] }]));
    expect(named.find((line) => line.discipline === "TETO")?.quantity).toBeCloseTo(12 / Math.cos(Math.atan(0.3)), 2);
    const missing = quantities(withRoofs(sample, [{ ...GABLE, roomIds: ["nincs"] }]));
    expect(missing.find((line) => line.discipline === "TETO")?.quantity).toBe(0);

    let lRoom = emptyModel("L");
    const points = [[0, 0], [4000, 0], [4000, 2000], [2000, 2000], [2000, 4000], [0, 4000]];
    points.forEach(([x, y], index) => {
      lRoom = addNode(lRoom, x, y, `n${index + 1}`);
    });
    for (let i = 0; i < points.length; i++) {
      lRoom = addWall(lRoom, [`n${i + 1}`, `n${((i + 1) % points.length) + 1}`], { ...MASONRY, id: `w${i + 1}` });
    }
    const lFlat = quantities(withRoofs(lRoom, [{ ...GABLE, kind: "LAPOS", pitchPermille: 0, eaveMm: 0 }]));
    expect(lFlat.find((line) => line.discipline === "TETO")?.quantity).toBeCloseTo(12, 2);
    const moved = moveNode(withRoofs(sample, [GABLE]), "n2", 4000, 0);
    expect(moved.roofs).toEqual([GABLE]);
  });
});

describe("quantityLines a kalkuláció felé", () => {
  it("a minta falösszege 35,91, az üres extrák hiányoznak, a meglévő ajtó konszignációja megvan", () => {
    const model = sampleModel();
    const doc = buildingDocument(model, {}, quantities(model));
    expect(doc.model.schemaVersion).toBe(1);
    expect(cents(sumDiscipline(doc.quantityLines, "FALAZAT"))).toBe(3591);
    expect(doc.quantityLines.filter((line) => line.discipline === "SZARAZEPITES")).toEqual([]);
    for (const discipline of ["LEPCSO", "PILLER", "RETEGRAD", "BERENDEZES"] as const) {
      expect(doc.quantityLines.some((line) => line.discipline === discipline)).toBe(false);
    }
    expect(doc.quantityLines.find((line) => line.discipline === "KONSZIGNACIO")).toMatchObject({
      unit: "db",
      quantity: 1,
      label: "Ajtó 900×2100",
    });
    expect(doc.quantityLines.find((line) => line.discipline === "FALALLAPOT")).toMatchObject({
      unit: "m2",
      quantity: 35.91,
      label: "Új fal",
    });
  });

  it("üres extrák: nyílás, bútor, lépcső, pillér és réteg nélkül ezek a sorok hiányoznak", () => {
    const lines = quantities(rectangle());
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3780);
    expect(cents(sumDiscipline(lines, "SZARAZEPITES"))).toBe(0);
    for (const discipline of ["LEPCSO", "PILLER", "RETEGRAD", "BERENDEZES", "KONSZIGNACIO"] as const) {
      expect(lines.some((line) => line.discipline === discipline)).toBe(false);
    }
    expect(cents(sumDiscipline(lines, "FALALLAPOT"))).toBe(3780);
    expect(lines.find((line) => line.discipline === "FALALLAPOT")?.label).toBe("Új fal");
  });

  it("a lépcső, pillér, réteg, bútor és konszignáció bekerül, a fal 35,91 marad", () => {
    const lepcso = createLepcso({ id: "l1", x: 1000, y: 1000 });
    const piller = createPiller({ id: "c1", x: 2000, y: 1500 });
    const reteg = createReteg({ id: "r1", anyag: "VAKOLAT", thicknessMm: 10 });
    const agy = createButor({ id: "a1", kind: "AGY", x: 1500, y: 1500 });
    expect(lepcso && piller && reteg && agy).toBeTruthy();
    if (!lepcso || !piller || !reteg || !agy) return;

    const model = sampleModel();
    model.walls = model.walls.map((wall) => {
      if (wall.id === "w4") return { ...wall, allapot: "BONTANDO" as const };
      if (wall.id === "w2") return { ...wall, retegek: [reteg] };
      return wall;
    });
    model.lepcok = [lepcso];
    model.pillerek = [piller];
    model.butorok = [agy];

    const lines = quantities(model);
    const doc = buildingDocument(model, {}, lines);
    expect(doc.model.schemaVersion).toBe(1);
    expect(cents(sumDiscipline(doc.quantityLines, "FALAZAT"))).toBe(3591);
    expect(lines.filter((line) => line.discipline === "SZARAZEPITES")).toEqual([]);
    expect(cents(sumDiscipline(lines, "FALALLAPOT"))).toBe(3591);
    expect(lines.filter((line) => line.discipline === "LEPCSO")).toEqual([
      expect.objectContaining({ unit: "m2", quantity: 4.32, label: "Lépcső 16 fok, 1000 mm" }),
      expect.objectContaining({ unit: "db", quantity: 1, label: "Lépcső 16 fok, 1000 mm" }),
    ]);
    expect(lines.filter((line) => line.discipline === "PILLER")).toEqual([
      expect.objectContaining({ unit: "db", quantity: 1, label: "Pillér" }),
      expect.objectContaining({ unit: "m3", quantity: 0.243, label: "Pillér" }),
    ]);
    expect(lines.find((line) => line.discipline === "RETEGRAD")).toMatchObject({
      unit: "m3",
      quantity: 0.081,
      label: "Vakolat 10 mm",
    });
    expect(lines.find((line) => line.discipline === "BERENDEZES")).toMatchObject({
      unit: "db",
      quantity: 1,
      label: "Berendezés Ágy 2000×1600",
    });
    expect(lines.find((line) => line.discipline === "KONSZIGNACIO")).toMatchObject({
      unit: "db",
      quantity: 1,
      label: "Ajtó 900×2100",
    });
    expect(cents(lines.find((line) => line.label === "Bontandó fal")?.quantity ?? 0)).toBe(810);
    expect(cents(lines.find((line) => line.label === "Új fal")?.quantity ?? 0)).toBe(2781);
  });

  it("az ablak konszignációja a parapet felirata, és nem szárazépítés", () => {
    const placed = addOpening(sampleModel(), {
      id: "o2",
      wallId: "w3",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 500,
      widthMm: 1200,
      heightMm: 1500,
      sillMm: 900,
    });
    expect(placed.ok).toBe(true);
    if (!placed.ok) return;
    const lines = quantities(placed.model);
    expect(lines.find((line) => line.discipline === "KONSZIGNACIO" && line.label.startsWith("Ablak"))).toMatchObject({
      unit: "db",
      quantity: 1,
      label: "Ablak 1200×1500, parapet 900",
    });
    expect(cents(sumDiscipline(lines, "FALAZAT"))).toBe(3411);
    expect(lines.some((line) => line.discipline === "SZARAZEPITES")).toBe(false);
    expect(lines.some((line) => line.discipline === "BERENDEZES")).toBe(false);
  });
});

describe("gltf", () => {
  it("writes a glb of wall boxes, the floor and the roof", async () => {
    const model = withRoofs(sampleModel(), [GABLE]);
    const group = shellGroup(model);
    const names: string[] = [];
    group.traverse((node) => {
      if (node.name) names.push(node.name);
    });
    disposeObject(group);
    expect(names.some((name) => name.startsWith("padlo-"))).toBe(true);
    expect(names.some((name) => name.startsWith("teto-"))).toBe(true);
    expect(names.filter((name) => name.startsWith("fal-")).length).toBeGreaterThan(model.walls.length);
    const buffer = await buildingGlb(model);
    expect(buffer.byteLength).toBeGreaterThan(200);
    expect(String.fromCharCode(...new Uint8Array(buffer.slice(0, 4)))).toBe("glTF");
  });
});

describe("mutators", () => {
  it("moves a node without changing the previous model", () => {
    const model = addNode(emptyModel(), 0, 0, "n1");
    const moved = moveNode(model, "n1", 10, 20);
    expect(model.nodes[0]).toEqual({ id: "n1", x: 0, y: 0 });
    expect(moved.nodes[0]).toEqual({ id: "n1", x: 10, y: 20 });
  });
});
