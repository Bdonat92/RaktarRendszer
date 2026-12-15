import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { createButor } from "../bim/butor/model";
import { kozosPillanat, lepes, uresTortenet, visszavon } from "../ui/tortenet";
import { addNode, addOpening, addWall, emptyModel } from "./mutate";
import { masolKijeloles, tukrozKijeloles, type KijelolesMasolat } from "./masolas";
import { sampleModel } from "./sample";
import type { BuildingModel, WallDraft } from "./types";

const URES: KijelolesMasolat = {
  wallIds: [],
  openingIds: [],
  butorIds: [],
  lepcsoIds: [],
  pillerIds: [],
  meresIds: [],
  tengelyIds: [],
  metszetIds: [],
};

const FAL: WallDraft = {
  discipline: "FALAZAT",
  thicknessMm: 300,
  heightMm: 2700,
  eszkozId: 12,
};

function agyModell(): BuildingModel {
  const agy = createButor({ id: "b1", kind: "AGY", x: 500, y: 800, eszkozId: 7, rotationDeg: 15 });
  if (!agy) throw new Error("agy");
  return { ...emptyModel("külön"), butorok: [agy] };
}

function egySzint(model: BuildingModel) {
  return kozosPillanat({
    szintek: [{ id: "sz1", name: "Földszint", elevationMm: 0, model }],
  }, {});
}

describe("kijelölés másolása és tükrözése", () => {
  it("egy bútor másolata új id, a közép 200 mm-rel odébb, az eredeti a helyén", () => {
    const model = agyModell();
    const eredmeny = masolKijeloles(model, { ...URES, butorIds: ["b1"] });
    const masolat = eredmeny.model.butorok?.find((butor) => butor.id !== "b1");

    expect(eredmeny.valtozott).toBe(true);
    expect(eredmeny.model.schemaVersion).toBe(1);
    expect(model.butorok).toHaveLength(1);
    expect(model.butorok?.[0]).toMatchObject({ id: "b1", x: 500, y: 800 });
    expect(eredmeny.model.butorok).toHaveLength(2);
    expect(eredmeny.model.butorok?.find((butor) => butor.id === "b1")).toMatchObject({ x: 500, y: 800, eszkozId: 7 });
    expect(masolat?.id).not.toBe("b1");
    expect(masolat).toMatchObject({ x: 700, y: 1000, eszkozId: 7, rotationDeg: 15 });
  });

  it("üres kijelölés nem ad új elemet", () => {
    const model = agyModell();
    const masolas = masolKijeloles(model, URES);
    const tukor = tukrozKijeloles(model, URES);

    expect(masolas.valtozott).toBe(false);
    expect(tukor.valtozott).toBe(false);
    expect(masolas.statusz).toBe("Nincs kijelölés.");
    expect(tukor.statusz).toBe("Nincs kijelölés.");
    expect(masolas.model).toBe(model);
    expect(tukor.model).toBe(model);
    expect(model.butorok).toHaveLength(1);
    expect(model.walls).toHaveLength(0);
  });

  it("egy függőleges fal tükrözése a befoglaló középvonalára a várt x-re kerül", () => {
    let model = emptyModel("tükör");
    model = addNode(model, 1500, 200, "n1");
    model = addNode(model, 1500, 2800, "n2");
    model = addWall(model, ["n1", "n2"], { ...FAL, id: "w1" });
    const nyitas = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: 4,
      kind: "AJTO",
      offsetMm: 400,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    if (!nyitas.ok) throw new Error(nyitas.error);
    model = nyitas.model;

    const xs = [1500, 1500];
    const cx = (Math.min(...xs) + Math.max(...xs)) / 2;
    const vartX = 2 * cx - 1500;
    const eredmeny = tukrozKijeloles(model, { ...URES, wallIds: ["w1"] });
    const masolat = eredmeny.model.walls.find((wall) => wall.id !== "w1");
    const hely = (id: string) => eredmeny.model.nodes.find((node) => node.id === id);

    expect(masolat).toBeDefined();
    expect(masolat?.id).not.toBe("w1");
    expect(masolat?.eszkozId).toBe(12);
    expect(masolat?.nodeIds.map((id) => hely(id)?.x)).toEqual([vartX, vartX]);
    expect(masolat?.nodeIds.map((id) => hely(id)?.y)).toEqual([200, 2800]);
    expect(hely("n1")).toMatchObject({ x: 1500, y: 200 });
    expect(hely("n2")).toMatchObject({ x: 1500, y: 2800 });
    const nyilas = eredmeny.model.openings.find((opening) => opening.wallId === masolat?.id);
    expect(nyilas?.id).not.toBe("o1");
    expect(nyilas?.offsetMm).toBe(400);
    expect(eredmeny.model.openings.find((opening) => opening.id === "o1")).toMatchObject({ wallId: "w1", offsetMm: 400 });
    expect(model.walls).toHaveLength(1);
    expect(eredmeny.model.schemaVersion).toBe(1);
  });

  it("a másolás egy visszavonással eltűnik", () => {
    const elotte = agyModell();
    const utana = masolKijeloles(elotte, { ...URES, butorIds: ["b1"] }).model;
    type Allapot = ReturnType<typeof egySzint>;
    const tortenet = lepes(lepes(uresTortenet<Allapot>(), egySzint(elotte)), egySzint(utana));

    expect(tortenet.mult).toHaveLength(1);
    expect(utana.butorok).toHaveLength(2);
    const vissza = visszavon(tortenet).jelen;
    expect(vissza?.epulet.szintek[0].model.butorok).toHaveLength(1);
    expect(vissza?.epulet.szintek[0].model.butorok?.[0]).toMatchObject({ id: "b1", x: 500, y: 800 });
  });

  it("a 35,91 minta falai másolás nélkül maradnak", () => {
    const minta = sampleModel();
    const kulon = agyModell();
    masolKijeloles(kulon, { ...URES, butorIds: ["b1"] });

    expect(minta.schemaVersion).toBe(1);
    expect(minta.walls).toHaveLength(4);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(kulon.walls).toHaveLength(0);
  });

  it("a fal másolata a csomópontokat viszi, a szomszéd és a nyílás a falon marad", () => {
    let model = emptyModel("szomszéd");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 0, 3000, "n2");
    model = addNode(model, 2000, 3000, "n3");
    model = addWall(model, ["n1", "n2"], { ...FAL, id: "w1" });
    model = addWall(model, ["n2", "n3"], { ...FAL, id: "w2", eszkozId: null });
    const nyitas = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: 4,
      kind: "AJTO",
      offsetMm: 500,
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    });
    if (!nyitas.ok) throw new Error(nyitas.error);
    model = nyitas.model;

    const eredmeny = masolKijeloles(model, { ...URES, wallIds: ["w1"] });
    const szomszed = eredmeny.model.walls.find((wall) => wall.id === "w2");
    const masolat = eredmeny.model.walls.find((wall) => wall.id !== "w1" && wall.id !== "w2");
    const hely = (id: string) => eredmeny.model.nodes.find((node) => node.id === id);

    expect(szomszed?.nodeIds).toEqual(["n2", "n3"]);
    expect(hely("n1")).toMatchObject({ x: 0, y: 0 });
    expect(hely("n2")).toMatchObject({ x: 0, y: 3000 });
    expect(hely("n3")).toMatchObject({ x: 2000, y: 3000 });
    expect(masolat?.eszkozId).toBe(12);
    expect(masolat?.nodeIds.every((id) => id !== "n1" && id !== "n2")).toBe(true);
    expect(masolat?.nodeIds.map((id) => hely(id))).toEqual([
      { id: masolat?.nodeIds[0], x: 200, y: 200 },
      { id: masolat?.nodeIds[1], x: 200, y: 3200 },
    ]);
    expect(eredmeny.model.openings.find((opening) => opening.id === "o1")).toMatchObject({ wallId: "w1", offsetMm: 500 });
    expect(eredmeny.model.openings.find((opening) => opening.wallId === masolat?.id)).toMatchObject({ offsetMm: 500, eszkozId: 4 });
    expect(model.nodes).toHaveLength(3);
    expect(model.walls).toHaveLength(2);
  });

  it("fal nélkül kijelölt nyílás a falán csúszik, a fal végén megáll", () => {
    let model = emptyModel("nyílás");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 5000, 0, "n2");
    model = addWall(model, ["n1", "n2"], { ...FAL, id: "w1" });
    const nyitas = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "AJTO",
      offsetMm: 100,
      widthMm: 200,
      heightMm: 2100,
      sillMm: 0,
    });
    if (!nyitas.ok) throw new Error(nyitas.error);
    const csuszott = masolKijeloles(nyitas.model, { ...URES, openingIds: ["o1"] });
    expect(csuszott.model.openings).toHaveLength(1);
    expect(csuszott.model.openings[0]).toMatchObject({ id: "o1", wallId: "w1", offsetMm: 300 });
    expect(nyitas.model.openings[0].offsetMm).toBe(100);

    let rovid = emptyModel("vég");
    rovid = addNode(rovid, 0, 0, "n1");
    rovid = addNode(rovid, 1000, 0, "n2");
    rovid = addWall(rovid, ["n1", "n2"], { ...FAL, id: "w1" });
    const aVegen = addOpening(rovid, {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 200,
      widthMm: 800,
      heightMm: 1200,
      sillMm: 900,
    });
    if (!aVegen.ok) throw new Error(aVegen.error);
    const megallt = masolKijeloles(aVegen.model, { ...URES, openingIds: ["o1"] });
    expect(megallt.valtozott).toBe(false);
    expect(megallt.model).toBe(aVegen.model);
    expect(megallt.statusz).toBe("A nyílás a fal végén megáll.");
    expect(megallt.model.openings).toHaveLength(1);
    expect(megallt.model.openings[0].offsetMm).toBe(200);
  });
});
