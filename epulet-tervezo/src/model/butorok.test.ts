import { describe, expect, it } from "vitest";
import { createButor, type Butor } from "../bim/butor/model";
import { moveWall } from "../bim/mozgatas";
import { buildingDocument, parseApiDocument, parseBuildingModel } from "./io";
import { addNode, addWall, emptyModel, moveWalls, translateSelection } from "./mutate";
import { sampleModel } from "./sample";
import type { BuildingModel, WallDraft } from "./types";

const WALL: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: null,
};

function chainWithBed(): { model: BuildingModel; bed: Butor } {
  let model = emptyModel("szoba");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addNode(model, 4000, 3000, "n3");
  model = addWall(model, ["n1", "n2"], { ...WALL, id: "w1" });
  model = addWall(model, ["n2", "n3"], { ...WALL, id: "w2" });
  const bed = createButor({ id: "agy1", kind: "AGY", x: 500, y: 800, eszkozId: 3, rotationDeg: 15 });
  if (!bed) throw new Error("agy");
  return { model: { ...model, butorok: [bed] }, bed };
}

describe("butorok a schemaVersion 1 modellen", () => {
  it("a régi modell butorok nélkül is betölt", () => {
    const bare = sampleModel();
    expect(bare.schemaVersion).toBe(1);
    expect(bare.butorok).toBeUndefined();

    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(bare)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.butorok).toBeUndefined();
    expect(parsed.model).toEqual(bare);

    const api = parseApiDocument(JSON.parse(JSON.stringify(bare)));
    expect(api.ok).toBe(true);
    if (!api.ok) return;
    expect(api.model.schemaVersion).toBe(1);
    expect(api.model.butorok).toBeUndefined();
    expect(api.model.walls).toHaveLength(bare.walls.length);

    const emptyList = parseApiDocument({ ...emptyModel("üres"), butorok: [] });
    expect(emptyList.ok).toBe(true);
    if (!emptyList.ok) return;
    expect(emptyList.model.schemaVersion).toBe(1);
    expect(emptyList.model.butorok).toEqual([]);
  });

  it("egy ágy túléli a coerce-ot és a falmozgatást, a helye nem változik", () => {
    const { model, bed } = chainWithBed();
    const file = parseBuildingModel(JSON.parse(JSON.stringify(model)));
    expect(file.ok).toBe(true);
    if (!file.ok) return;
    expect(file.model.schemaVersion).toBe(1);
    expect(file.model.butorok).toEqual([bed]);

    const saved = parseApiDocument(JSON.parse(JSON.stringify(buildingDocument(model, {}, []))));
    expect(saved.ok).toBe(true);
    if (!saved.ok) return;
    expect(saved.model.schemaVersion).toBe(1);
    expect(saved.model.butorok).toEqual([bed]);

    const byWall = moveWall(saved.model, "w1", 1000, 0);
    const byWalls = moveWalls(saved.model, ["w1"], 1000, 0);
    const translated = translateSelection(
      saved.model,
      { wallIds: ["w1"], openingIds: [], electricalIds: [], routeIds: [] },
      1000,
      0,
    );

    for (const moved of [byWall, byWalls, translated]) {
      expect(moved.schemaVersion).toBe(1);
      expect(moved.butorok).toEqual([bed]);
      expect(moved.butorok?.[0]).toMatchObject({ x: 500, y: 800, rotationDeg: 15 });
      expect(moved.nodes.find((node) => node.id === "n1")).toMatchObject({ x: 1000, y: 0 });
    }
    expect(saved.model.butorok).toEqual([bed]);
    expect(saved.model.nodes.find((node) => node.id === "n1")).toMatchObject({ x: 0, y: 0 });
  });

  it("a hibás elem kiesik, az érvényes ágy mérete 50..6000 mm-re szorul", () => {
    const raw = {
      ...emptyModel("szoba"),
      butorok: [
        { kind: "AGY", eszkozId: null, x: 0, y: 0, widthMm: 2000, depthMm: 1600, heightMm: 450, rotationDeg: 0 },
        { id: "   ", kind: "SZEK", eszkozId: null, x: 0, y: 0, widthMm: 450, depthMm: 450, heightMm: 900, rotationDeg: 0 },
        { id: "rossz", kind: "PAD", eszkozId: null, x: 0, y: 0, widthMm: 450, depthMm: 450, heightMm: 900, rotationDeg: 0 },
        { id: "nan", kind: "SZEK", eszkozId: null, x: Number.NaN, y: 0, widthMm: 450, depthMm: 450, heightMm: 900, rotationDeg: 0 },
        { id: "vegtelen", kind: "ASZTAL", eszkozId: Number.POSITIVE_INFINITY, x: 0, y: 0, widthMm: 1400, depthMm: 800, heightMm: 750, rotationDeg: 0 },
        {
          id: "agy1",
          kind: "AGY",
          eszkozId: null,
          x: 100,
          y: 200,
          widthMm: 10,
          depthMm: 9000,
          heightMm: 450,
          rotationDeg: 12,
        },
        { id: "szek1", kind: "SZEK", x: 10, y: 20, widthMm: 450, depthMm: 450, heightMm: 900, rotationDeg: 90 },
      ],
    };

    const parsed = parseApiDocument(raw);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.butorok).toEqual([
      {
        id: "agy1",
        kind: "AGY",
        eszkozId: null,
        x: 100,
        y: 200,
        widthMm: 50,
        depthMm: 6000,
        heightMm: 450,
        rotationDeg: 12,
      },
      {
        id: "szek1",
        kind: "SZEK",
        eszkozId: null,
        x: 10,
        y: 20,
        widthMm: 450,
        depthMm: 450,
        heightMm: 900,
        rotationDeg: 90,
      },
    ]);

    const broken = parseBuildingModel(JSON.parse(JSON.stringify({ ...emptyModel("regi"), butorok: "rossz" })));
    expect(broken.ok).toBe(true);
    if (!broken.ok) return;
    expect(broken.model.schemaVersion).toBe(1);
    expect(broken.model.butorok).toBeUndefined();
    expect(broken.model.name).toBe("regi");
  });
});
