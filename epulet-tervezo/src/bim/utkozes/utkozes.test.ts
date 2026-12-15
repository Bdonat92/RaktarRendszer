import { describe, expect, it } from "vitest";
import { illesztButor } from "../butor/illesztes";
import { createButor } from "../butor/model/butor";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { buildingDocument } from "../../model/io";
import { addNode, addWall, emptyModel } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { sampleModel } from "../../model/sample";
import type { BuildingModel, Opening } from "../../model/types";
import { utkozesLista } from "./index";

function falNegyMeter(): BuildingModel {
  let model = emptyModel("egy fal");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 4000, 0, "n2");
  model = addWall(model, ["n1", "n2"], {
    id: "w1",
    discipline: "FALAZAT",
    thicknessMm: 300,
    heightMm: 2700,
    eszkozId: null,
  });
  return model;
}

function ajto(over: Partial<Opening> & { id: string }): Opening {
  return {
    wallId: "w1",
    eszkozId: null,
    kind: "AJTO",
    offsetMm: 500,
    widthMm: 900,
    heightMm: 2100,
    sillMm: 0,
    ...over,
  };
}

function nincsMennyisegSor(model: BuildingModel): void {
  const doc = buildingDocument(model, {}, quantities(model));
  expect(doc.model.schemaVersion).toBe(1);
  expect(doc.quantityLines.some((line) => line.label.includes("falban") || line.label.includes("túlnyúlik"))).toBe(false);
  expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
}

describe("ütközéslista", () => {
  it("ágy a fal középvonalán: egy sor", () => {
    const model = sampleModel();
    const agy = createButor({ id: "agy1", kind: "AGY", x: 2000, y: 0 });
    expect(agy).not.toBeNull();
    model.butorok = [agy!];
    const elotte = JSON.stringify(model);

    expect(utkozesLista(model)).toEqual([
      { id: "butor:agy1", szoveg: "Az ágy a falban áll." },
    ]);
    expect(JSON.stringify(model)).toBe(elotte);
    expect(model.schemaVersion).toBe(1);
    nincsMennyisegSor(model);
  });

  it("szekrény hátéle a belső síkon, 300 mm-es illesztésen belül: nincs sor", () => {
    const model = sampleModel();
    const szekreny = createButor({ id: "sz1", kind: "SZEKRENY", x: 2000, y: 600 });
    expect(szekreny).not.toBeNull();
    const illesztett = illesztButor(model, szekreny!);
    expect(illesztett.y).toBe(450);
    model.butorok = [illesztett];
    const elotte = JSON.stringify(model);

    expect(utkozesLista(model)).toEqual([]);
    expect(JSON.stringify(model)).toBe(elotte);
    nincsMennyisegSor(model);
  });

  it("ajtó a fal végén 100 mm-rel túlér: egy sor", () => {
    const model = sampleModel();
    model.openings = [
      ...model.openings,
      ajto({ id: "tul", offsetMm: 3200, widthMm: 900 }),
    ];
    const elotte = JSON.stringify(model);

    expect(utkozesLista(model)).toEqual([
      { id: "nyilas:tul", szoveg: "Az ajtó túlnyúlik a falon." },
    ]);
    expect(JSON.stringify(model)).toBe(elotte);
    nincsMennyisegSor(model);
  });

  it("szabályos 900×2100 ajtó a 4 m-es falon: nincs nyílás-ütközés, a 35,91 marad", () => {
    const model = sampleModel();
    expect(model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100, offsetMm: 500, sillMm: 0 }),
    ]);
    expect(utkozesLista(model)).toEqual([]);
    expect(model.schemaVersion).toBe(1);
    nincsMennyisegSor(model);
  });

  it("a fal végéig érő ajtó nem ütközés", () => {
    const model = falNegyMeter();
    model.openings = [ajto({ id: "veg", offsetMm: 3100, widthMm: 900 })];
    expect(utkozesLista(model)).toEqual([]);
  });

  it("a parapet és a magasság a fal fölé ér: egy sor", () => {
    const model = sampleModel();
    model.openings = [
      ...model.openings,
      {
        id: "magas",
        wallId: "w1",
        eszkozId: null,
        kind: "ABLAK",
        offsetMm: 2000,
        widthMm: 900,
        heightMm: 1500,
        sillMm: 1300,
      },
    ];
    expect(utkozesLista(model)).toEqual([
      { id: "nyilas:magas", szoveg: "Az ablak túlnyúlik a falon." },
    ]);
    nincsMennyisegSor(model);
  });

  it("a nyílás jele a sorban, ha van", () => {
    const model = falNegyMeter();
    const jelolt = { ...ajto({ id: "a1", offsetMm: -100 }), jel: "A1" };
    model.openings = [jelolt];
    expect(utkozesLista(model)).toEqual([
      { id: "nyilas:a1", szoveg: "Az A1 túlnyúlik a falon." },
    ]);
    expect(jelolt.offsetMm).toBe(-100);
  });

  it("üres terv üres lista, a falba tolt szekrény külön sor", () => {
    expect(utkozesLista(emptyModel())).toEqual([]);
    const model = sampleModel();
    const szekreny = createButor({ id: "sz2", kind: "SZEKRENY", x: 2000, y: 430 });
    expect(szekreny).not.toBeNull();
    model.butorok = [szekreny!];
    expect(utkozesLista(model)).toEqual([
      { id: "butor:sz2", szoveg: "A szekrény a falban áll." },
    ]);
  });
});
