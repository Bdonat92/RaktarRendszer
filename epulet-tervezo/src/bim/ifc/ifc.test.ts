import { describe, expect, it } from "vitest";
import { createButor } from "../butor/model";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { createLepcso } from "../lepcso";
import { createPiller } from "../piller";
import { buildingDocument } from "../../model/io";
import { addNode, addOpening, addWall, emptyModel } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import { IFC_FAJLNEV, ifcFajlnev, ifcSzoveg } from "./index";

function entitas(szoveg: string, tipus: string): number {
  if (tipus === "IFCWALL") return szoveg.match(/IFCWALLSTANDARDCASE\(|IFCWALL\(/g)?.length ?? 0;
  return szoveg.match(new RegExp(`${tipus}\\(`, "g"))?.length ?? 0;
}

function ervenyesStep(szoveg: string): void {
  expect(szoveg).toMatch(/^ISO-10303-21;\nHEADER;\n[\s\S]*\nENDSEC;\nDATA;\n[\s\S]*\nENDSEC;\nEND-ISO-10303-21;\n$/);
  expect(szoveg).toContain("FILE_DESCRIPTION(");
  expect(szoveg).toContain(`FILE_NAME('${IFC_FAJLNEV}'`);
  expect(szoveg).toContain("FILE_SCHEMA(('IFC2X3'));");
}

function sor(szoveg: string, id: string): string | undefined {
  return szoveg.match(new RegExp(`#${id}=([^;]*);`))?.[1];
}

function pontZ(szoveg: string, id: string): number {
  const belso = sor(szoveg, id)?.match(/IFCCARTESIANPOINT\(\((.*)\)\)/)?.[1];
  if (!belso) return 0;
  const tag = belso.split(",");
  return tag.length >= 3 ? Number(tag[2]) : 0;
}

/** A helyi elhelyezés Z-je a világban, milliméterben. A szülő lánc összeadódik. */
function helyZ(szoveg: string, id: string, melyseg = 0): number {
  if (melyseg > 8) return Number.NaN;
  const helyi = sor(szoveg, id)?.match(/^IFCLOCALPLACEMENT\((\$|#(\d+)),#(\d+)\)$/);
  if (!helyi) return Number.NaN;
  const szulo = helyi[1] === "$" ? 0 : helyZ(szoveg, helyi[2], melyseg + 1);
  const pontId = sor(szoveg, helyi[3])?.match(/^IFCAXIS2PLACEMENT3D\(#(\d+)/)?.[1];
  return szulo + (pontId ? pontZ(szoveg, pontId) : 0);
}

function termekHely(szoveg: string, tipus: string): string[] {
  return [...szoveg.matchAll(new RegExp(`${tipus}\\('[^']*',#\\d+,'[^']*',\\$,\\$,#(\\d+)`, "g"))].map((talalat) => talalat[1]);
}

/** A szint Elevation mezője és az elhelyezés azonosítója. A fájl millimétert tárol. */
function szintSor(szoveg: string): { hely: string; elevation: string } | null {
  const talalat = szoveg.match(/IFCBUILDINGSTOREY\('[^']*',#\d+,'[^']*',\$,\$,#(\d+),\$,\$,\.ELEMENT\.,([^)]+)\)/);
  if (!talalat) return null;
  return { hely: talalat[1], elevation: talalat[2] };
}

describe("IFC letöltés", () => {
  it("a fájlnév a nézett szint neve", () => {
    expect(ifcFajlnev("Földszint")).toBe("foldszint.ifc");
    expect(ifcFajlnev("Emelet")).toBe("emelet.ifc");
    expect(ifcFajlnev("1. emelet")).toBe("1-emelet.ifc");
    expect(ifcFajlnev("")).toBe("szint.ifc");
    expect(ifcFajlnev("   ")).toBe("szint.ifc");
    expect(IFC_FAJLNEV).toBe("foldszint.ifc");
    const elso = ifcSzoveg(emptyModel("1. emelet"), "1-emelet.ifc", "1. emelet");
    expect(elso).toContain("FILE_NAME('1-emelet.ifc'");
    expect(elso).toContain("1. emelet");
    expect(elso).not.toContain("Foldszint");
    expect(elso).not.toContain("Földszint");
  });

  it("az emelet egy fala egy fal az IFC-ben, a fájlnév emelet.ifc", () => {
    const fajlnev = ifcFajlnev("Emelet");
    expect(fajlnev).toBe("emelet.ifc");
    let model = emptyModel("Emelet");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 2000, 0, "n2");
    model = addWall(model, ["n1", "n2"], {
      id: "w1",
      discipline: "FALAZAT",
      thicknessMm: 300,
      heightMm: 2700,
      eszkozId: null,
    });
    const szoveg = ifcSzoveg(model, fajlnev, "Emelet", 3000);
    expect(szoveg).toContain(`FILE_NAME('${fajlnev}'`);
    expect(szoveg).toContain("Emelet");
    expect(szoveg).not.toContain("Foldszint");
    expect(szoveg).not.toContain("Földszint");
    expect(szoveg).toMatch(/IFCBUILDINGSTOREY\('[^']*',#\d+,'Emelet',/);
    const szint = szintSor(szoveg);
    expect(szint?.elevation).toBe("3000.");
    expect(szint && helyZ(szoveg, szint.hely)).toBe(3000);
    const falHely = termekHely(szoveg, "IFCWALLSTANDARDCASE");
    expect(falHely).toHaveLength(1);
    expect(helyZ(szoveg, falHely[0]) - (szint ? helyZ(szoveg, szint.hely) : Number.NaN)).toBe(0);
    expect(helyZ(szoveg, falHely[0])).toBe(3000);
    expect(szoveg).toContain("IFCCARTESIANPOINT((0.,0.,3000.))");
    expect(szoveg).toMatch(/IFCEXTRUDEDAREASOLID\(#\d+,#\d+,#\d+,2700\.\)/);
    expect(szintSor(ifcSzoveg(model, fajlnev, "Emelet", 3200))?.elevation).toBe("3200.");
    expect(entitas(szoveg, "IFCWALL")).toBe(1);
    expect(entitas(szoveg, "IFCDOOR")).toBe(0);
    expect(entitas(szoveg, "IFCWINDOW")).toBe(0);
  });

  it("a 4×3 m minta négy falat és egy ajtót ír", () => {
    const fajlnev = ifcFajlnev("Földszint");
    expect(fajlnev).toBe("foldszint.ifc");
    const szoveg = ifcSzoveg(sampleModel(), fajlnev, "Földszint", 0);
    ervenyesStep(szoveg);
    const szint = szintSor(szoveg);
    expect(szint?.elevation).toBe("0.");
    expect(szint && helyZ(szoveg, szint.hely)).toBe(0);
    for (const fal of termekHely(szoveg, "IFCWALLSTANDARDCASE")) expect(helyZ(szoveg, fal)).toBe(0);
    expect(entitas(szoveg, "IFCWALL")).toBe(4);
    expect(entitas(szoveg, "IFCDOOR")).toBe(1);
    expect(entitas(szoveg, "IFCWINDOW")).toBe(0);
    expect(szoveg).toMatch(/IFCRELVOIDSELEMENT\(|IFCRELFILLSELEMENT\(/);
    expect(entitas(szoveg, "IFCSLAB")).toBe(1);
    expect(entitas(szoveg, "IFCROOF")).toBe(0);
    expect(szoveg.match(/IFCLENGTHMEASURE\(300\.\)/g)?.length).toBe(4);
    expect(szoveg.match(/IFCLENGTHMEASURE\(2700\.\)/g)?.length).toBe(4);
    expect(szoveg.match(/IFCRECTANGLEPROFILEDEF\(\.AREA\.,\$,#\d+,4000\.,300\.\)/g)?.length).toBe(2);
    expect(szoveg.match(/IFCRECTANGLEPROFILEDEF\(\.AREA\.,\$,#\d+,3000\.,300\.\)/g)?.length).toBe(2);
    expect(szoveg.match(/IFCEXTRUDEDAREASOLID\(#\d+,#\d+,#\d+,2700\.\)/g)?.length).toBe(4);
    expect(szoveg).toContain("IFCCARTESIANPOINT((0.,0.))");
    expect(szoveg).toContain("IFCCARTESIANPOINT((4000.,0.))");
    expect(szoveg).toContain("IFCCARTESIANPOINT((4000.,3000.))");
    expect(szoveg).toMatch(/Foldszint|Földszint/);
    expect(szoveg).toContain("IFCCARTESIANPOINT((0.,3000.))");
    expect(szoveg).toMatch(/IFCDOOR\([^;]*2100\.,900\.\)/);
  });

  it("egy bútor IFCFURNISHINGELEMENT, a négy fal és az ajtó megmarad", () => {
    const agy = createButor({ id: "agy1", kind: "AGY", x: 1500, y: 1500 });
    expect(agy).not.toBeNull();
    const szoveg = ifcSzoveg({ ...sampleModel(), butorok: agy ? [agy] : [] }, IFC_FAJLNEV, "Földszint");
    expect(entitas(szoveg, "IFCFURNISHINGELEMENT")).toBe(1);
    expect(entitas(szoveg, "IFCWALL")).toBe(4);
    expect(entitas(szoveg, "IFCDOOR")).toBe(1);
  });

  it("az ablak IFCWINDOW", () => {
    let model = emptyModel("Ablak");
    model = addNode(model, 0, 0, "n1");
    model = addNode(model, 2000, 0, "n2");
    model = addWall(model, ["n1", "n2"], {
      id: "w1",
      discipline: "FALAZAT",
      thicknessMm: 300,
      heightMm: 2700,
      eszkozId: null,
    });
    const nyitas = addOpening(model, {
      id: "o1",
      wallId: "w1",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 200,
      widthMm: 1200,
      heightMm: 1500,
      sillMm: 900,
    });
    expect(nyitas.ok).toBe(true);
    if (!nyitas.ok) return;
    const szoveg = ifcSzoveg(nyitas.model);
    expect(entitas(szoveg, "IFCWINDOW")).toBe(1);
    expect(entitas(szoveg, "IFCDOOR")).toBe(0);
    expect(entitas(szoveg, "IFCWALL")).toBe(1);
    expect(szoveg).toMatch(/IFCWINDOW\([^;]*1500\.,1200\.\)/);
  });

  it("tető, lépcső és pillér csak akkor kerül bele, ha a modellen van", () => {
    const lepcso = createLepcso({ id: "l1", x: 1500, y: 1500 });
    const piller = createPiller({ id: "p1", x: 1000, y: 1000 });
    expect(lepcso).not.toBeNull();
    expect(piller).not.toBeNull();
    const model: BuildingModel = {
      ...sampleModel(),
      roofs: [{ id: "t1", kind: "LAPOS", eszkozId: null, roomIds: [], pitchPermille: 0, eaveMm: 0 }],
      lepcok: lepcso ? [lepcso] : [],
      pillerek: piller ? [piller] : [],
    };
    const szoveg = ifcSzoveg(model, IFC_FAJLNEV, "Földszint");
    expect(entitas(szoveg, "IFCROOF")).toBe(1);
    expect(entitas(szoveg, "IFCSTAIR")).toBe(1);
    expect(entitas(szoveg, "IFCCOLUMN")).toBe(1);
    expect(entitas(szoveg, "IFCWALL")).toBe(4);
    expect(entitas(szoveg, "IFCDOOR")).toBe(1);
    expect(szoveg).toContain(".STRAIGHT_RUN_STAIR.");
  });

  it("üres modell érvényes STEP fejléc, nulla fal", () => {
    const szoveg = ifcSzoveg(emptyModel());
    ervenyesStep(szoveg);
    expect(entitas(szoveg, "IFCWALL")).toBe(0);
    expect(entitas(szoveg, "IFCDOOR")).toBe(0);
    expect(entitas(szoveg, "IFCSLAB")).toBe(0);
    expect(szoveg).not.toMatch(/IFCWALL/);
  });

  it("az IFC nem árazás: a séma és a 35,91 marad", () => {
    const model = sampleModel();
    const elotte = JSON.stringify(model);
    ifcSzoveg(model);
    expect(JSON.stringify(model)).toBe(elotte);
    expect(model.schemaVersion).toBe(1);
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
    const doc = buildingDocument(model, {}, quantities(model));
    expect(doc.model.schemaVersion).toBe(1);
    expect(doc.quantityLines.some((sor) => sor.label.includes("IFC") || sor.label.includes("falban") || sor.label.includes("túlnyúlik"))).toBe(false);
  });
});
