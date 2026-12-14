import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { moveWall } from "../bim/mozgatas";
import { buildingDocument, parseApiDocument, parseBuildingModel } from "../model/io";
import { moveWalls, setFalAllapot } from "../model/mutate";
import { sampleModel } from "../model/sample";
import type { BuildingModel } from "../model/types";
import { falAllapotMennyiseg, pdfVonalJeloltek, ujLepcso, ujPiller } from "./szerkezet";

describe("lépcső, pillér és falállapot a schemaVersion 1 modellen", () => {
  it("a régi modell lépcső, pillér és falállapot nélkül is betölt", () => {
    const regi = sampleModel();
    expect(regi.schemaVersion).toBe(1);
    expect(regi.lepcok).toBeUndefined();
    expect(regi.pillerek).toBeUndefined();
    expect(regi.walls.every((wall) => wall.allapot === undefined)).toBe(true);

    const parsed = parseBuildingModel(JSON.parse(JSON.stringify(regi)));
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.lepcok).toBeUndefined();
    expect(parsed.model.pillerek).toBeUndefined();
    expect(parsed.model.walls.map((wall) => wall.allapot)).toEqual([undefined, undefined, undefined, undefined]);

    const api = parseApiDocument(JSON.parse(JSON.stringify(regi)));
    expect(api.ok).toBe(true);
    if (!api.ok) return;
    expect(api.model.schemaVersion).toBe(1);
    expect(api.model.lepcok).toBeUndefined();
    expect(api.model.pillerek).toBeUndefined();
  });

  it("a lépcső és a pillér túléli a coerce-ot, a falmozgatás nem viszi magával", () => {
    const lepcso = ujLepcso("lc1", 500, 800);
    const piller = ujPiller("pl1", 1200, 900);
    if (!lepcso || !piller) throw new Error("lerakas");
    const model: BuildingModel = { ...sampleModel(), lepcok: [lepcso], pillerek: [piller] };

    const file = parseBuildingModel(JSON.parse(JSON.stringify(model)));
    expect(file.ok).toBe(true);
    if (!file.ok) return;
    expect(file.model.schemaVersion).toBe(1);
    expect(file.model.lepcok).toEqual([lepcso]);
    expect(file.model.pillerek).toEqual([piller]);

    const saved = parseApiDocument(JSON.parse(JSON.stringify(buildingDocument(model, {}, []))));
    expect(saved.ok).toBe(true);
    if (!saved.ok) return;
    expect(saved.model.schemaVersion).toBe(1);
    expect(saved.model.lepcok).toEqual([lepcso]);
    expect(saved.model.pillerek).toEqual([piller]);

    const byWall = moveWall(saved.model, "w1", 1000, 0);
    const byWalls = moveWalls(saved.model, ["w1"], 1000, 0);
    const eredetiFal = saved.model.walls.find((wall) => wall.id === "w1")?.nodeIds;
    for (const moved of [byWall, byWalls]) {
      expect(moved.schemaVersion).toBe(1);
      expect(moved.lepcok).toEqual([lepcso]);
      expect(moved.pillerek).toEqual([piller]);
      expect(moved.lepcok?.[0]).toMatchObject({ x: 500, y: 800 });
      expect(moved.pillerek?.[0]).toMatchObject({ x: 1200, y: 900, kind: "TEGLALAP" });
      expect(moved.walls.find((wall) => wall.id === "w1")?.nodeIds).not.toEqual(eredetiFal);
      expect(moved.nodes.find((node) => node.id === "n1")).toMatchObject({ x: 0, y: 0 });
    }
    expect(saved.model.lepcok).toEqual([lepcso]);
    expect(saved.model.pillerek).toEqual([piller]);
  });

  it("a hibás elem kiesik, az ismeretlen falállapot Új marad a mezőn", () => {
    const raw = {
      ...sampleModel(),
      lepcok: [
        { x: 0, y: 0 },
        { id: "rossz", x: Number.NaN, y: 0 },
        { id: "lc1", x: 10, y: 20, widthMm: 100, riseMm: 170, runMm: 270, stepCount: 16, rotationDeg: 12 },
      ],
      pillerek: [
        { id: "rossz", x: 0, y: 0, kind: "OVAL" },
        { id: "pl1", x: 30, y: 40, kind: "KOR", widthMm: 400, depthMm: 100, heightMm: 2700, rotationDeg: 0 },
      ],
      walls: sampleModel().walls.map((wall, index) => (
        index === 0 ? { ...wall, allapot: "NINCS_ILYEN" } : wall
      )),
    };

    const parsed = parseApiDocument(raw);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.lepcok).toEqual([
      expect.objectContaining({ id: "lc1", x: 10, y: 20, widthMm: 600, rotationDeg: 12 }),
    ]);
    expect(parsed.model.pillerek).toEqual([
      expect.objectContaining({ id: "pl1", kind: "KOR", widthMm: 400, depthMm: 400, heightMm: 2700 }),
    ]);
    const elso = parsed.model.walls[0];
    expect(Object.prototype.hasOwnProperty.call(elso, "allapot")).toBe(true);
    expect(elso.allapot).toBe("UJ");
    expect(parsed.model.walls.slice(1).every((wall) => wall.allapot === undefined)).toBe(true);

    const rosszLista = parseBuildingModel(JSON.parse(JSON.stringify({ ...sampleModel(), lepcok: "rossz", pillerek: 1 })));
    expect(rosszLista.ok).toBe(true);
    if (!rosszLista.ok) return;
    expect(rosszLista.model.lepcok).toBeUndefined();
    expect(rosszLista.model.pillerek).toBeUndefined();
    expect(rosszLista.model.schemaVersion).toBe(1);
  });

  it("a 35.91 m² minta állapota Új fal, az összeg a nettó terület és nem a kétszerese", () => {
    const minta = sampleModel();
    const falazat = szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2");
    expect(falazat).toBe(35.91);

    const sorok = falAllapotMennyiseg(minta);
    expect(sorok).toEqual([{ allapot: "UJ", areaM2: 35.91, label: "Új fal" }]);
    const osszeg = sorok.reduce((sum, sor) => sum + sor.areaM2, 0);
    expect(osszeg).toBe(falazat);
    expect(osszeg).toBe(35.91);
    expect(osszeg).not.toBe(35.91 * 2);

    const bontando = setFalAllapot(minta, "w1", "BONTANDO");
    const bontott = falAllapotMennyiseg(bontando);
    const bontottOsszeg = Math.round(bontott.reduce((sum, sor) => sum + sor.areaM2, 0) * 100) / 100;
    expect(bontott.map((sor) => sor.label).sort()).toEqual(["Bontandó fal", "Új fal"]);
    expect(bontott.find((sor) => sor.allapot === "MEGLEVO")).toBeUndefined();
    expect(bontottOsszeg).toBe(35.91);
    expect(szakagMennyiseg(bimKimutatas(bontando), "FALAZAT", "m2")).toBe(35.91);
    expect(moveWall(bontando, "w2", 500, 0).walls.find((wall) => wall.id === "w1")?.allapot).toBe("BONTANDO");
  });
});

describe("PDF vektorél a faljelöltek mellé", () => {
  it("a képernyő y a lapmagasság mínusz y, aztán mmPerPixel", () => {
    const jeloltek = pdfVonalJeloltek({
      ok: true,
      lapMagassag: 200,
      pxPerPont: 2,
      vonalak: [{ x1: 10, y1: 50, x2: 40, y2: 50 }],
    }, 3);
    expect(jeloltek).toEqual([
      { x1: 60, y1: 900, x2: 240, y2: 900, thicknessMm: 0, confidence: 1 },
    ]);
  });

  it("PDF nélkül üres, a hívó a raszteres listát tarthatja meg", () => {
    expect(pdfVonalJeloltek(null, 10)).toEqual([]);
    expect(pdfVonalJeloltek({ ok: false, vonalak: [] }, 10)).toEqual([]);
    expect(pdfVonalJeloltek({ ok: true, lapMagassag: 100, pxPerPont: 1, vonalak: [] }, 10)).toEqual([]);
  });
});
