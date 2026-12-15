import { describe, expect, it } from "vitest";
import { moveWall } from "../mozgatas";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { kotaRajzok } from "../../ui/lapNezet";
import { lapSvg } from "../../ui/lap";
import { kozosPillanat, lepes, uresTortenet, visszavon, type KozosPillanat } from "../../ui/tortenet";
import { parseApiDocument, parseBuildingModel } from "../../model/io";
import { emptyModel, translateSelection } from "../../model/mutate";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import {
  tengelyBetu,
  tengelyHuz,
  tengelyIrany,
  tengelyKotak,
  tengelyLerak,
  tengelyTorol,
  tengelyValasztas,
  tengelyVonalak,
} from "./index";

describe("tengelyháló", () => {
  it("Shift nélkül V, Shift mellett H", () => {
    expect(tengelyIrany(false)).toBe("V");
    expect(tengelyIrany(true)).toBe("H");
    expect(tengelyBetu(0)).toBe("A");
    expect(tengelyBetu(1)).toBe("B");
    expect(tengelyBetu(25)).toBe("Z");
    expect(tengelyBetu(26)).toBe("AA");
  });

  it("két V tengely 0 és 4000 mm-nél A és B, a köztük lévő kóta 4000, a fal 4000-e megmarad", () => {
    const minta = sampleModel();
    const elobbAJobb = tengelyLerak(
      tengelyLerak(minta, { x: 4000, y: 1500 }, false, "jobb"),
      { x: 0, y: 200 },
      false,
      "bal",
    );
    const fuggoleges = (elobbAJobb.tengelyek ?? []).filter((tengely) => tengely.orientation === "V");
    expect(fuggoleges.find((tengely) => tengely.positionMm === 0)?.label).toBe("A");
    expect(fuggoleges.find((tengely) => tengely.positionMm === 4000)?.label).toBe("B");
    expect(tengelyKotak(elobbAJobb).map((kota) => kota.label)).toEqual(["4000"]);
    expect(tengelyKotak(elobbAJobb)[0]?.lengthMm).toBe(4000);

    const falKota = kotaRajzok(elobbAJobb).flatMap((rajz) => rajz.labels.map((label) => label.text));
    expect(falKota).toContain("4000");
    expect(falKota).toContain("3000");
    expect(elobbAJobb.walls).toEqual(minta.walls);
    expect(elobbAJobb.schemaVersion).toBe(1);
    expect(szakagMennyiseg(bimKimutatas(elobbAJobb), "FALAZAT", "m2")).toBe(35.91);

    const vonalak = tengelyVonalak(elobbAJobb);
    const a = vonalak.find((vonal) => vonal.id === "bal");
    expect(a).toMatchObject({ orientation: "V", label: "A", x1: 0, x2: 0 });
    expect(a?.y1).toBe(-1000);
    expect(a?.y2).toBe(4000);
    expect(a?.korX).toBe(0);
    expect(a?.korY).toBe(a?.y1);
  });

  it("a vízszintes tengely száma felülről lefelé nő, a kisebb y az 1", () => {
    const model = tengelyLerak(
      tengelyLerak(emptyModel(), { x: 100, y: 3000 }, true, "also"),
      { x: 100, y: 0 },
      true,
      "felso",
    );
    expect(model.tengelyek?.find((tengely) => tengely.id === "felso")).toMatchObject({
      orientation: "H",
      positionMm: 0,
      label: "1",
    });
    expect(model.tengelyek?.find((tengely) => tengely.id === "also")?.label).toBe("2");
    expect(tengelyKotak(model).map((kota) => kota.label)).toEqual(["3000"]);
  });

  it("a húzás a saját állás mentén megy, a vége egy visszavonás, a fal áthelyezése külön egy lépés", () => {
    const kezdet = tengelyLerak(sampleModel(), { x: 0, y: 0 }, false, "t1");
    const vizszintes = tengelyLerak(kezdet, { x: 0, y: 3000 }, true, "h1");
    expect(tengelyHuz(vizszintes, ["t1"], 500, 999).tengelyek?.find((tengely) => tengely.id === "t1")?.positionMm).toBe(500);
    expect(tengelyHuz(vizszintes, ["h1"], 999, -200).tengelyek?.find((tengely) => tengely.id === "h1")?.positionMm).toBe(2800);
    expect(tengelyHuz(vizszintes, ["t1"], 0, 400)).toBe(vizszintes);

    let tortenet = lepes(uresTortenet<KozosPillanat<BuildingModel>>(), kozosPillanat(kezdet, {}));
    const huzott = tengelyHuz(kezdet, ["t1"], 250, 80);
    tortenet = lepes(tortenet, kozosPillanat(huzott, {}));
    expect(tortenet.mult).toHaveLength(1);
    expect(visszavon(tortenet).jelen?.epulet.tengelyek?.find((tengely) => tengely.id === "t1")?.positionMm).toBe(0);

    const fal = moveWall(huzott, "w1", 100, 0);
    expect(fal.tengelyek).toEqual(huzott.tengelyek);
    expect(fal.schemaVersion).toBe(1);
    tortenet = lepes(tortenet, kozosPillanat(fal, {}));
    expect(tortenet.mult).toHaveLength(2);

    const kijeloles = translateSelection(
      huzott,
      { wallIds: ["w2"], openingIds: [], electricalIds: [], routeIds: [] },
      40,
      0,
    );
    expect(kijeloles.tengelyek).toEqual(huzott.tengelyek);
  });

  it("a húzás után a bal oldali marad az A, a törlés újraszámozza", () => {
    const ketto = tengelyLerak(tengelyLerak(emptyModel(), { x: 0, y: 0 }, false, "a"), { x: 4000, y: 0 }, false, "b");
    const at = tengelyHuz(ketto, ["a"], 5000, 0);
    expect(at.tengelyek?.find((tengely) => tengely.id === "b")?.label).toBe("A");
    expect(at.tengelyek?.find((tengely) => tengely.id === "a")?.label).toBe("B");
    const egy = tengelyTorol(ketto, ["a"]);
    expect(egy.tengelyek).toEqual([expect.objectContaining({ id: "b", label: "A", positionMm: 4000 })]);
    expect(tengelyKotak(egy)).toEqual([]);
  });

  it("a falon a fal a találat, a túlnyúláson a tengely", () => {
    const model = tengelyLerak(sampleModel(), { x: 0, y: 0 }, false, "a");
    expect(tengelyValasztas(model, 0, 1500)).toBeNull();
    expect(tengelyValasztas(model, 0, -500)).toBe("a");
  });

  it("régi modell tengely nélkül betölt, a hibás tétel kiesik, a 35,91 marad", () => {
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
    expect(regi.model.tengelyek).toBeUndefined();

    const minta = sampleModel();
    expect(minta.tengelyek).toBeUndefined();
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);

    const nyers = () => ({
      schemaVersion: 1 as const,
      unit: "mm" as const,
      name: "Tengely",
      nodes: minta.nodes,
      walls: minta.walls,
      openings: minta.openings,
      surfaces: minta.surfaces,
      electrical: minta.electrical,
      routes: minta.routes,
      tengelyek: [
        { id: "t2", orientation: "V", positionMm: 4000, label: "Z" },
        { id: "t1", orientation: "V", positionMm: 0, label: "B" },
        { id: "", orientation: "V", positionMm: 1 },
        { id: "rossz", orientation: "X", positionMm: 1 },
        { id: "nan", orientation: "H", positionMm: Number.NaN },
        null,
      ],
    });
    const fajl = parseBuildingModel(nyers());
    const api = parseApiDocument({ model: nyers(), roomNames: { r1: "Konyha" } });
    expect(fajl.ok && api.ok).toBe(true);
    if (!fajl.ok || !api.ok) return;
    expect(fajl.model.schemaVersion).toBe(1);
    expect(fajl.model.tengelyek?.map((tengely) => ({ id: tengely.id, label: tengely.label, positionMm: tengely.positionMm }))).toEqual([
      { id: "t2", label: "B", positionMm: 4000 },
      { id: "t1", label: "A", positionMm: 0 },
    ]);
    expect(api.model.tengelyek).toEqual(fajl.model.tengelyek);
    expect(api.roomNames).toEqual({ r1: "Konyha" });
    expect(szakagMennyiseg(bimKimutatas(fajl.model), "FALAZAT", "m2")).toBe(35.91);
  });

  it("a lap a tengelykört és a tengelyközi 4000-et a fal-kóta mellett rajzolja, kikapcsolt kótánál a vonal marad", () => {
    const model = tengelyLerak(
      tengelyLerak(sampleModel(), { x: 0, y: 0 }, false, "a"),
      { x: 4000, y: 0 },
      false,
      "b",
    );
    const be = lapSvg({ szintNev: "Földszint", model, kotak: true });
    expect(be).toContain("Méretarány 1:50");
    expect(be).toContain('data-szerep="tengely"');
    expect(be).toContain('data-szerep="tengely-kor"');
    expect(szerepSzoveg(be, "tengely-felirat")).toEqual(["A", "B"]);
    expect(szerepSzoveg(be, "tengely-kota")).toEqual(["4000"]);
    expect(szerepSzoveg(be, "kota")).toEqual(expect.arrayContaining(["4000", "3000"]));

    const ki = lapSvg({ szintNev: "Földszint", model, kotak: false });
    expect(ki).toContain('data-szerep="tengely"');
    expect(ki).not.toContain('data-szerep="tengely-kor"');
    expect(ki).not.toContain('data-szerep="tengely-felirat"');
    expect(ki).not.toContain('data-szerep="tengely-kota"');
    expect(ki).not.toContain(">4000<");
    expect(ki).not.toContain(">A<");
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
  });
});

function szerepSzoveg(svg: string, szerep: string): string[] {
  const talalat = svg.matchAll(new RegExp(`<text\\b[^>]*data-szerep="${szerep}"(?![\\w-])[^>]*>([^<]*)<`, "g"));
  return [...talalat].map((egyezes) => (egyezes[1] ?? "").trim()).filter((szoveg) => szoveg !== "");
}
