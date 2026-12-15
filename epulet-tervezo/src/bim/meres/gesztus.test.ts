import { describe, expect, it } from "vitest";
import { moveWall } from "../mozgatas";
import { addNode, addWall, emptyModel, moveWalls, translateSelection } from "../../model/mutate";
import { buildingDocument, parseApiDocument, parseBuildingModel } from "../../model/io";
import { quantities } from "../../model/quantities";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, QuantityLine } from "../../model/types";
import { kozosPillanat, lepes, uresTortenet, visszavon } from "../../ui/tortenet";
import {
  meresDupla,
  meresElonezet,
  meresElvet,
  meresEnter,
  meresFelirata,
  meresKattint,
  meresLezar,
  meresMunka,
  meresTalalat,
  meresTorol,
} from "./gesztus";

/**
 * Gesztus: első kattintás a kezdőpont, második a végpont, a felirat a távolság.
 * Enter vagy dupla kattintás lezárja.
 * További sarkok után az Enter a visszazárt alak területét adja,
 * nyitott törtvonalnál az utolsó szakasz távolságát,
 * pontosan három pontnál visszazárás nélkül a szöget. A középső pont a csúcs.
 */

const FAL = {
  discipline: "FALAZAT" as const,
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: 8,
};

function falModell(): BuildingModel {
  let model = emptyModel("szoba");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  return addWall(model, ["n1", "n2"], { ...FAL, id: "w1" });
}

function cent(ertek: number): number {
  return Math.round(ertek * 100);
}

function falOsszeg(lines: readonly QuantityLine[]): number {
  return cent(lines.filter((line) => line.discipline === "FALAZAT").reduce((sum, line) => sum + line.quantity, 0));
}

describe("Méret eszköz", () => {
  it("a (0,0)–(4000,0) mérővonal felirata 4000 mm", () => {
    const ketto = meresKattint(meresKattint(meresMunka(emptyModel()), { x: 0, y: 0 }), { x: 4000, y: 0 });
    expect(meresElonezet(ketto.vazlat)).toBe("4000 mm");
    expect(ketto.model.walls).toEqual([]);

    const enter = meresEnter(ketto, "m1");
    const dupla = meresDupla(ketto, "m1");
    expect(enter.model.meresek).toEqual(dupla.model.meresek);
    expect(enter.model.walls).toEqual([]);
    expect(enter.model.meresek).toHaveLength(1);
    expect(meresFelirata(enter.model.meresek![0])).toBe("4000 mm");
    expect(enter.vazlat.pontok).toEqual([]);
  });

  it("a 4×3 m téglalap, az első pontra zárva, területfelirata 12.00 m²", () => {
    let munka = meresMunka(emptyModel());
    for (const pont of [
      { x: 0, y: 0 },
      { x: 4000, y: 0 },
      { x: 4000, y: 3000 },
      { x: 0, y: 3000 },
    ]) {
      munka = meresKattint(munka, pont);
    }
    expect(munka.vazlat.zart).toBe(false);
    munka = meresKattint(munka, { x: 0, y: 0 });
    expect(munka.vazlat.zart).toBe(true);
    expect(meresElonezet(munka.vazlat)).toBe("12.00 m²");

    const lezart = meresEnter(munka, "m1");
    expect(lezart.model.meresek?.[0].fajta).toBe("terulet");
    expect(meresFelirata(lezart.model.meresek![0])).toBe("12.00 m²");
    expect(lezart.model.walls).toEqual([]);
  });

  it("három pont Enterrel, visszazárás nélkül, a középső csúcs szöge", () => {
    let munka = meresMunka(emptyModel());
    munka = meresKattint(munka, { x: 0, y: 1000 });
    munka = meresKattint(munka, { x: 0, y: 0 });
    munka = meresKattint(munka, { x: 2000, y: 0 });
    expect(munka.vazlat.zart).toBe(false);
    const lezart = meresEnter(munka, "m1");
    expect(lezart.model.meresek?.[0]).toMatchObject({
      fajta: "szog",
      pontok: [
        { x: 0, y: 1000 },
        { x: 0, y: 0 },
        { x: 2000, y: 0 },
      ],
    });
    expect(meresFelirata(lezart.model.meresek![0])).toBe("90.0°");
  });

  it("nyitott törtvonalnál az utolsó szakasz távolsága marad", () => {
    let munka = meresMunka(emptyModel());
    for (const pont of [
      { x: 0, y: 0 },
      { x: 4000, y: 0 },
      { x: 4000, y: 3000 },
      { x: 1000, y: 3000 },
    ]) {
      munka = meresKattint(munka, pont);
    }
    const lezart = meresEnter(munka, "m1");
    expect(lezart.model.meresek?.[0].fajta).toBe("tavolsag");
    expect(meresFelirata(lezart.model.meresek![0])).toBe("3000 mm");
  });

  it("önmetsző vagy háromnál kevesebb pont területnél nincs területfelirat", () => {
    let munka = meresMunka(emptyModel());
    for (const pont of [
      { x: 0, y: 0 },
      { x: 6000, y: 1000 },
      { x: 0, y: 2000 },
      { x: 2000, y: 0 },
    ]) {
      munka = meresKattint(munka, pont);
    }
    munka = meresKattint(munka, { x: 0, y: 0 });
    const lezart = meresEnter(munka, "m1");
    expect(lezart.model.meresek?.[0].fajta).toBe("terulet");
    expect(meresFelirata(lezart.model.meresek![0])).toBe("");

    expect(meresLezar({
      pontok: [{ x: 0, y: 0 }, { x: 4000, y: 0 }],
      zart: true,
    })?.felirat).toBe("");
  });

  it("az Escape a félkész mérést üríti, a falat nem törli", () => {
    const modell = falModell();
    const felkesz = meresKattint(meresKattint(meresMunka(modell), { x: 0, y: 0 }), { x: 4000, y: 0 });
    expect(felkesz.vazlat.pontok).toHaveLength(2);
    const utana = meresElvet(felkesz);
    expect(utana.vazlat.pontok).toEqual([]);
    expect(utana.vazlat.zart).toBe(false);
    expect(utana.model).toBe(modell);
    expect(utana.model.walls.map((wall) => wall.id)).toEqual(["w1"]);
    expect(utana.model.meresek).toBeUndefined();
  });

  it("a kész mérővonal kijelölhető, törölhető, a visszavonás visszaadja", () => {
    const modell = falModell();
    const nevek = { r1: "Konyha" };
    let tortenet = lepes(uresTortenet<ReturnType<typeof kozosPillanat<BuildingModel>>>(), kozosPillanat(modell, nevek));
    const lezart = meresEnter(
      meresKattint(meresKattint(meresMunka(modell), { x: 0, y: 0 }), { x: 4000, y: 0 }),
      "m1",
    );
    tortenet = lepes(tortenet, kozosPillanat(lezart.model, nevek));
    expect(tortenet.mult).toHaveLength(1);
    expect(meresTalalat(lezart.model.meresek, 2000, 0)).toBe("m1");

    const torolt = meresTorol(lezart.model, ["m1"]);
    expect(torolt.meresek).toEqual([]);
    expect(torolt.walls.map((wall) => wall.id)).toEqual(["w1"]);
    tortenet = lepes(tortenet, kozosPillanat(torolt, nevek));
    const vissza = visszavon(tortenet);
    expect(vissza.jelen?.epulet.meresek?.map((meres) => meresFelirata(meres))).toEqual(["4000 mm"]);
    expect(vissza.jelen?.roomNames).toEqual(nevek);
    expect(vissza.jelen?.epulet.walls.map((wall) => wall.id)).toEqual(["w1"]);
    expect(vissza.mult).toHaveLength(1);
  });

  it("a mérés nincs a quantityLines fal m²-ében, a 35,91 megmarad", () => {
    const minta = sampleModel();
    const lezart = meresEnter(
      meresKattint(meresKattint(meresMunka(minta), { x: 0, y: 0 }), { x: 4000, y: 0 }),
      "m-meret",
    );
    const doc = buildingDocument(lezart.model, { r1: "Konyha" }, quantities(lezart.model));
    expect(doc.model.schemaVersion).toBe(1);
    expect(falOsszeg(doc.quantityLines)).toBe(3591);
    expect(doc.quantityLines.some((line) => line.label === "4000 mm" || line.label === "12.00 m²" || line.label === "90.0°")).toBe(false);
    expect(doc.model.walls).toEqual(minta.walls);
    expect(doc.model.meresek).toHaveLength(1);
  });

  it("a fal mozgatása a mérővonalat nem viszi magával", () => {
    const lezart = meresEnter(
      meresKattint(meresKattint(meresMunka(falModell()), { x: 100, y: 800 }), { x: 2500, y: 800 }),
      "m1",
    );
    const eredeti = lezart.model.meresek;
    const egyFal = moveWall(lezart.model, "w1", 1000, 0);
    const tobbFal = moveWalls(lezart.model, ["w1"], 1000, 0);
    const kijeloles = translateSelection(
      lezart.model,
      { wallIds: ["w1"], openingIds: [], electricalIds: [], routeIds: [] },
      1000,
      0,
    );
    for (const mozgatott of [egyFal, tobbFal, kijeloles]) {
      expect(mozgatott.schemaVersion).toBe(1);
      expect(mozgatott.meresek).toEqual(eredeti);
      expect(mozgatott.nodes.find((node) => node.id === "n1")).toMatchObject({ x: 1000, y: 0 });
    }
    expect(lezart.model.nodes.find((node) => node.id === "n1")).toMatchObject({ x: 0, y: 0 });
  });

  it("régi terv meresek nélkül betölt, a coerce az érvényes mérővonalat tartja", () => {
    const regi = parseApiDocument({
      schemaVersion: 1,
      unit: "mm",
      name: "Régi",
      nodes: [],
      walls: [],
      openings: [],
      surfaces: [],
      electrical: [],
      routes: [],
    });
    expect(regi.ok).toBe(true);
    if (!regi.ok) return;
    expect(regi.model.schemaVersion).toBe(1);
    expect(regi.model.meresek).toBeUndefined();

    const nyers = () => ({
      schemaVersion: 1 as const,
      unit: "mm" as const,
      name: "Mérés",
      nodes: [],
      walls: [],
      openings: [],
      surfaces: [],
      electrical: [],
      routes: [],
      meresek: [
        { id: "m1", fajta: "tavolsag", pontok: [{ x: 0, y: 0 }, { x: 4000, y: 0 }] },
        { id: "rossz", fajta: "fal", pontok: [{ x: 0, y: 0 }, { x: 1, y: 0 }] },
        { id: "nan", fajta: "tavolsag", pontok: [{ x: Number.NaN, y: 0 }, { x: 1, y: 0 }] },
        { fajta: "szog", pontok: [{ x: 0, y: 0 }, { x: 0, y: 1 }, { x: 1, y: 1 }] },
        { id: "rovid", fajta: "terulet", pontok: [{ x: 0, y: 0 }, { x: 1, y: 0 }] },
        null,
      ],
    });
    const fajl = parseBuildingModel(nyers());
    const api = parseApiDocument({ model: nyers(), roomNames: { r1: "Konyha" }, quantityLines: [] });
    expect(fajl.ok && api.ok).toBe(true);
    if (!fajl.ok || !api.ok) return;
    const vart = [{ id: "m1", fajta: "tavolsag", pontok: [{ x: 0, y: 0 }, { x: 4000, y: 0 }] }];
    expect(fajl.model.schemaVersion).toBe(1);
    expect(fajl.model.meresek).toEqual(vart);
    expect(api.model.schemaVersion).toBe(1);
    expect(api.model.meresek).toEqual(vart);
    expect(api.roomNames).toEqual({ r1: "Konyha" });
  });
});
