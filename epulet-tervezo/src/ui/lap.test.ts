import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { planSymbol } from "../bim/butor/jel";
import { createButor } from "../bim/butor/model";
import { assignFinish } from "../bim/felulet";
import { createLepcso } from "../bim/lepcso";
import { createPiller } from "../bim/piller";
import { sugo } from "../bim/sugo";
import { MINDEN_RETEG_LATHATO, type Reteg } from "../bim/szint";
import { parseApiDocument } from "../model/io";
import { addElectrical, addNode, addOpening, addRoute, addWall, emptyModel, withRoofs } from "../model/mutate";
import { detectRooms } from "../model/rooms";
import { sampleModel } from "../model/sample";
import type { BuildingModel, Route } from "../model/types";
import { lepcsoRajz } from "./szerkezet";
import { LAP_HASZNOS_MM, lapFajlnev, lapMennyisegSorok, lapSvg } from "./lap";

describe("lapSvg", () => {
  it("a 4×3 m mintán a 4000 és a 3000 csak bekapcsolt kótánál van a lapon", () => {
    const be = lapSvg({ szintNev: "Földszint", model: sampleModel(), kotak: true });
    expect(be).toContain("4000");
    expect(be).toContain("3000");
    expect(szovegek(be)).toEqual(expect.arrayContaining(["4000", "3000"]));
    expect(be).toContain("Földszint");
    const befoglaloSzeles = 4000 + 550 * 2;
    const befoglaloMagas = 3000 + 550 * 2;
    const papir: 50 | 100 = befoglaloSzeles / 50 <= LAP_HASZNOS_MM.szeles
      && befoglaloMagas / 50 <= LAP_HASZNOS_MM.magas
      ? 50
      : 100;
    expect(be).toContain(`Méretarány 1:${papir}`);
    expect(be.match(/Méretarány 1:/g)).toHaveLength(1);
    expect(be).not.toContain(`Méretarány 1:${papir === 50 ? 100 : 50}`);
    expect(szerepSzoveg(be, "felirat-cim")).toEqual(["Alaprajz"]);
    expect(szerepSzoveg(be, "felirat-szint")).toEqual(["Földszint"]);
    expect(szerepSzoveg(be, "felirat-arany")).toEqual([`Méretarány 1:${papir}`]);
    expect(szerepSzoveg(be, "felirat-datum")).toEqual([""]);
    expect(be).not.toContain("mm/képpont");
    expect(be).not.toContain("Méretearány");
    const kota = vonalak(be, (a) => a["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) {
      expect(Math.abs(szakaszHossz(vonal) - 4000 / papir)).toBeLessThanOrEqual(1);
    }
    for (const vonal of fuggoleges) {
      expect(Math.abs(szakaszHossz(vonal) - 3000 / papir)).toBeLessThanOrEqual(1);
    }
    expect(be).toContain("Helyiség 1");
    expect(be).toContain("12.00 m²");
    expect(be).not.toContain("<image");
    expect(be).not.toContain("data:image");

    const ki = lapSvg({ szintNev: "Földszint", model: sampleModel(), kotak: false });
    expect(ki).not.toContain("4000");
    expect(ki).not.toContain("3000");
    for (const id of ["w1", "w2", "w3", "w4"]) {
      expect(ki).toContain(`data-szerep="fal" data-fal="${id}"`);
    }
    const fal = sokszog(ki, (a) => a["data-szerep"] === "fal" && a["data-fal"] === "w1");
    const ajto = sokszog(ki, (a) => a["data-fajta"] === "ajto" && a["data-fal"] === "w1");
    expect(fal.length).toBe(1);
    expect(ajto.length).toBe(1);
    const falKeret = doboz(fal[0]);
    const ajtoKeret = doboz(ajto[0]);
    expect(ajtoKeret.minX).toBeGreaterThan(falKeret.minX - 0.2);
    expect(ajtoKeret.maxX).toBeLessThan(falKeret.maxX + 0.2);
    expect(ajtoKeret.minY).toBeGreaterThanOrEqual(falKeret.minY - 0.3);
    expect(ajtoKeret.maxY).toBeLessThanOrEqual(falKeret.maxY + 0.3);
    const arany = (ajtoKeret.maxX - ajtoKeret.minX) / (falKeret.maxX - falKeret.minX);
    expect(arany).toBeGreaterThan(0.1);
    expect(arany).toBeLessThan(0.5);
    expect(ki).toMatch(/<path\b[^>]*data-szerep="ajto-iv"[^>]*data-fal="w1"[^>]*\bd="M [^"]*\bA /);
  });

  it("az ablak két vonal a falon, a raszter nélkül", () => {
    const nyitott = addOpening(sampleModel(), {
      id: "o2",
      wallId: "w2",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 400,
      widthMm: 1200,
      heightMm: 1200,
      sillMm: 900,
    });
    expect(nyitott.ok).toBe(true);
    if (!nyitott.ok) return;
    const svg = lapSvg({ szintNev: "Földszint", model: nyitott.model, kotak: false, mmPerPixel: 2.5 });
    const vonal = vonalak(svg, (a) => a["data-fajta"] === "ablak" && a["data-fal"] === "w2");
    expect(vonal).toHaveLength(2);
    expect(svg).toMatch(/Méretarány 1:(50|100)/);
    expect(svg).not.toContain("mm/képpont");
    expect(svg).not.toContain("Méretarány a terv millimétere.");
    expect(svg).not.toContain("<image");
    expect(svg).not.toContain(".png");
  });

  it("az ágy planSymbolja a matrac élét adja, nem csak az Ágy szót", () => {
    const agy = createButor({ id: "agy1", kind: "AGY", x: 1000, y: 1000 });
    expect(agy).not.toBeNull();
    if (!agy) return;
    const model = { ...emptyModel("Ágy"), butorok: [agy] };
    const symbol = planSymbol(agy);
    const svg = lapSvg({ szintNev: "Földszint", model, kotak: false });
    expect(svg).toContain("Ágy");
    const rajz = vonalak(svg, (a) => a["data-butor"] === "agy1" && a["data-szerep"] === "butor");
    expect(rajz.length).toBe(symbol.segments.length);
    expect(rajz.length).toBeGreaterThan(4);
    expect(alak(rajz)).toBe(alak(symbol.segments));
  });

  it("a lámpa kör, nem téglalap", () => {
    const lampa = createButor({ id: "l1", kind: "LAMPATEST", x: 400, y: 400 });
    expect(lampa).not.toBeNull();
    if (!lampa) return;
    const svg = lapSvg({
      szintNev: "Földszint",
      model: { ...emptyModel("Lámpa"), butorok: [lampa] },
      kotak: false,
    });
    expect(svg).toMatch(/<circle\b[^>]*data-butor="l1"[^>]*data-fajta="kor"[^>]*\/>/);
    expect(svg).not.toMatch(/<(polygon|rect)\b[^>]*data-butor="l1"/);
    const kor = svg.match(/<circle\b([^>]*)\/>/);
    expect(kor).not.toBeNull();
    const r = Number(attributumok(kor?.[1] ?? "").r);
    expect(r).toBeGreaterThan(0);
  });

  it("a lépcső fokvonalai és a pillér téglalapja vagy köre felkerül", () => {
    const lepcso = createLepcso({ id: "s1", x: 800, y: 800, stepCount: 5 });
    const kor = createPiller({ id: "k1", x: 200, y: 200, kind: "KOR" });
    const teglalap = createPiller({ id: "t1", x: 200, y: 900, kind: "TEGLALAP" });
    expect(lepcso).not.toBeNull();
    expect(kor).not.toBeNull();
    expect(teglalap).not.toBeNull();
    if (!lepcso || !kor || !teglalap) return;
    const svg = lapSvg({
      szintNev: "Emelet",
      model: { ...emptyModel("Szerkezet"), lepcok: [lepcso], pillerek: [kor, teglalap] },
      kotak: false,
    });
    const fokok = vonalak(svg, (a) => a["data-lepcso"] === "s1" && a["data-szerep"] === "lepcso-fok");
    expect(fokok).toHaveLength(lepcsoRajz(lepcso).lepesek.length);
    expect(fokok.length).toBeGreaterThan(1);
    expect(svg).toMatch(/<circle\b[^>]*data-piller="k1"[^>]*data-fajta="kor"/);
    expect(svg).toMatch(/<polygon\b[^>]*data-piller="t1"[^>]*data-fajta="teglalap"/);
  });

  it("üres modell érvényes SVG, a súgó üres terv szövegével", () => {
    const svg = lapSvg({ szintNev: "Földszint", model: emptyModel(), kotak: true });
    expect(svg.startsWith("<svg ")).toBe(true);
    expect(svg.endsWith("</svg>")).toBe(true);
    expect(svg).toContain('xmlns="http://www.w3.org/2000/svg"');
    expect(svg).toContain(sugo.uresTerv);
    expect(svg).not.toContain('data-szerep="helyisegjegyzek"');
    expect(svg).toContain("Méretarány 1:50");
    expect(svg).not.toContain("mm/képpont");
    expect(svg).not.toContain("4000");
    expect(svg).not.toContain("<image");
  });

  it("nyitott falon nincs helyiségfelirat", () => {
    let model = addNode(emptyModel(), 0, 0, "n1");
    model = addNode(model, 1000, 0, "n2");
    model = addWall(model, ["n1", "n2"], {
      id: "w1",
      discipline: "FALAZAT",
      thicknessMm: 200,
      heightMm: 2700,
      eszkozId: null,
    });
    const svg = lapSvg({ szintNev: "Földszint", model, kotak: false });
    expect(svg).toContain('data-fal="w1"');
    expect(svg).not.toContain("m²");
    expect(svg).not.toContain(sugo.uresTerv);
  });

  it("villamos pont: réteg ki nincs a lapon, réteg be rajta van", () => {
    let model = sampleModel();
    model = addElectrical(model, { id: "sw1", roomId: null, eszkozId: null, kind: "KAPCSZO", x: 600, y: 600 });
    model = addElectrical(model, { id: "la1", roomId: null, eszkozId: null, kind: "LAMPA", x: 900, y: 900 });
    model = addElectrical(model, { id: "sk1", roomId: null, eszkozId: null, kind: "SZEKRENY", x: 1200, y: 1200 });
    model = addRoute(model, {
      id: "pv",
      eszkozId: null,
      system: "VILLAMOS",
      points: [{ x: 400, y: 400 }, { x: 1600, y: 400 }],
    });
    const ki = lapSvg({ szintNev: "Földszint", model, kotak: false, retegek: retegKi("VILLAMOS") });
    expect(ki).not.toContain('data-szerep="villamos"');
    expect(ki).not.toContain('data-fajta="dugalj"');
    expect(ki).not.toContain('data-fajta="kapcsolo"');
    expect(ki).not.toContain('data-fajta="lampa"');
    expect(ki).not.toContain('data-fajta="szekreny"');
    expect(ki).not.toContain('data-nyomvonal="pv"');

    const be = lapSvg({ szintNev: "Földszint", model, kotak: false, retegek: { ...MINDEN_RETEG_LATHATO } });
    expect(be).toContain('data-szerep="villamos"');
    expect(be).toContain('data-fajta="dugalj"');
    expect(be).toContain('data-fajta="kapcsolo"');
    expect(be).toContain('data-fajta="lampa"');
    expect(be).toContain('data-fajta="szekreny"');
    expect(vonalak(be, (a) => a["data-szerep"] === "villamos" && a["data-fajta"] === "nyomvonal").length).toBeGreaterThan(0);
  });

  it("kikapcsolt falrétegen nincs fal és nincs nyílás", () => {
    const svg = lapSvg({
      szintNev: "Földszint",
      model: sampleModel(),
      kotak: true,
      retegek: retegKi("FAL"),
    });
    expect(svg).not.toContain('data-szerep="fal"');
    expect(svg).not.toContain('data-szerep="nyilas"');
    expect(svg).not.toContain('data-szerep="ajto-iv"');
    expect(svg).not.toContain('data-szerep="ablak"');
    expect(svg).not.toContain("4000");
    expect(svg).not.toContain("3000");

    const nyilasKi = lapSvg({
      szintNev: "Földszint",
      model: sampleModel(),
      kotak: false,
      retegek: retegKi("NYILAS"),
    });
    expect(nyilasKi).toContain('data-szerep="fal"');
    expect(nyilasKi).not.toContain('data-szerep="nyilas"');
    expect(nyilasKi).not.toContain('data-szerep="ajto-iv"');
  });

  it("a gépészet réteg a víz, lefolyó, fűtés és szellőzés nyomvonalat rajzolja", () => {
    let model = sampleModel();
    const szakaszok: { id: string; system: Route["system"] }[] = [
      { id: "le1", system: "LEFOLYO" },
      { id: "fu1", system: "FUTES" },
      { id: "sz1", system: "SZELLOZES" },
    ];
    szakaszok.forEach((szakasz, index) => {
      model = addRoute(model, {
        id: szakasz.id,
        eszkozId: null,
        system: szakasz.system,
        points: [{ x: 400, y: 1400 + index * 200 }, { x: 1800, y: 1400 + index * 200 }],
      });
    });
    const ki = lapSvg({ szintNev: "Földszint", model, kotak: false, retegek: retegKi("GEPESZET") });
    expect(ki).not.toContain('data-szerep="gepeszet"');
    expect(ki).toContain('data-szerep="villamos"');
    const be = lapSvg({ szintNev: "Földszint", model, kotak: false });
    for (const rendszer of ["VIZ", "LEFOLYO", "FUTES", "SZELLOZES"]) {
      expect(be).toContain(`data-rendszer="${rendszer}"`);
      expect(be).toContain('data-szerep="gepeszet"');
    }
  });

  it("a tető réteg a körvonalat vagy az élvonalat rajzolja, a modell mennyisége nélkül", () => {
    const model = withRoofs(sampleModel(), [
      { id: "t1", kind: "LAPOS", eszkozId: null, roomIds: [], pitchPermille: 0, eaveMm: 0 },
      { id: "t2", kind: "NYEREG", eszkozId: null, roomIds: [], pitchPermille: 300, eaveMm: 0 },
    ]);
    const before = JSON.stringify(model);
    const be = lapSvg({ szintNev: "Földszint", model, kotak: false });
    expect(JSON.stringify(model)).toBe(before);
    expect(be).toContain('data-szerep="teto"');
    expect(be).toContain('data-fajta="korvonal"');
    expect(be).toContain('data-fajta="el"');
    expect(be).toContain("12.00 m²");
    const ki = lapSvg({ szintNev: "Földszint", model, kotak: false, retegek: retegKi("TETO") });
    expect(ki).not.toContain('data-szerep="teto"');
    expect(ki).toContain("12.00 m²");
  });

  it("a berendezés réteg ki rejti az ágy planSymbolját, be kirajzolja", () => {
    const agy = createButor({ id: "agy1", kind: "AGY", x: 1000, y: 1000 });
    const lepcso = createLepcso({ id: "s1", x: 800, y: 800, stepCount: 5 });
    const piller = createPiller({ id: "k1", x: 200, y: 200, kind: "KOR" });
    expect(agy && lepcso && piller).toBeTruthy();
    if (!agy || !lepcso || !piller) return;
    const model = { ...sampleModel(), butorok: [agy], lepcok: [lepcso], pillerek: [piller] };
    const symbol = planSymbol(agy);
    const ki = lapSvg({ szintNev: "Földszint", model, kotak: true, retegek: retegKi("BERENDEZES") });
    expect(vonalak(ki, (a) => a["data-butor"] === "agy1" && a["data-szerep"] === "butor")).toHaveLength(0);
    expect(ki).not.toContain('data-szerep="butor"');
    expect(ki).not.toContain('data-lepcso="s1"');
    expect(ki).not.toContain('data-piller="k1"');
    expect(ki).toContain("Méretarány 1:50");
    expect(ki).toContain("4000");
    expect(ki).toContain("3000");

    const be = lapSvg({ szintNev: "Földszint", model, kotak: false });
    const rajz = vonalak(be, (a) => a["data-butor"] === "agy1" && a["data-szerep"] === "butor");
    expect(rajz.length).toBe(symbol.segments.length);
    expect(rajz.length).toBeGreaterThan(4);
    expect(alak(rajz)).toBe(alak(symbol.segments));
    expect(be).toContain('data-lepcso="s1"');
    expect(be).toContain('data-piller="k1"');
  });

  it("a zárt minta helyiségjegyzéke a nevet és a területet írja", () => {
    const model = sampleModel();
    const szobak = detectRooms(model).filter((szoba) => szoba.polygon.length >= 3 && Number.isFinite(szoba.areaM2));
    expect(szobak).toHaveLength(1);
    const szoba = szobak[0];
    const svg = lapSvg({ szintNev: "Földszint", model, kotak: true, datum: "2026-12-15" });
    const blokk = jegyzekBlokk(svg);
    expect(blokk).toContain(szoba.name);
    expect(blokk).toContain("Helyiség");
    expect(blokk).toContain("Terület m²");
    expect(blokk).toContain("Padló");
    expect(blokk).toContain("Fal");
    expect(jegyzekCellak(svg, "helyiseg")).toEqual([szoba.name]);
    expect(jegyzekCellak(svg, "terulet")).toEqual([szoba.areaM2.toFixed(2)]);
    expect(jegyzekCellak(svg, "padlo")).toEqual([]);
    expect(jegyzekCellak(svg, "fal")).toEqual([]);
    expect(svg).not.toContain("Festés");
    expect(svg).not.toContain("Burkol");
    expect(szerepSzoveg(svg, "felirat-cim")).toEqual(["Alaprajz"]);
    expect(szerepSzoveg(svg, "felirat-szint")).toEqual(["Földszint"]);
    expect(szerepSzoveg(svg, "felirat-arany")).toEqual(["Méretarány 1:50"]);
    expect(szerepSzoveg(svg, "felirat-datum")).toEqual(["2026-12-15"]);
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    const felirat = feliratDoboz(svg);
    expect(felirat.y).toBeGreaterThan(210 / 2);
    expect(felirat.x).toBeGreaterThanOrEqual(6);
    expect(felirat.y).toBeGreaterThanOrEqual(6);
    expect(felirat.x + felirat.w).toBeLessThanOrEqual(297 - 6 + 0.05);
    expect(felirat.y + felirat.h).toBeLessThanOrEqual(210 - 6 + 0.05);
    const jegyzekY = szovegY(blokk);
    expect(jegyzekY.length).toBeGreaterThan(0);
    expect(Math.max(...jegyzekY)).toBeLessThan(felirat.y);
    expect(svg).toContain("Méretarány 1:50");
    const kota = vonalak(svg, (a) => a["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(szakaszHossz(vonal) - 60)).toBeLessThanOrEqual(1);
  });

  it("a jegyzék a kiosztott padlóburkolat és falfestés nevét írja", () => {
    const forras = sampleModel();
    const szoba = detectRooms(forras).find((room) => room.polygon.length >= 3);
    expect(szoba).toBeDefined();
    if (!szoba) return;
    const padloNev = "Tölgy svédpadló";
    const falNev = "Fehér diszperziós festék";
    let model = assignFinish(forras, szoba, { kind: "PADLO" }, { eszkozId: 41, discipline: "BURKOLAS" });
    model = assignFinish(model, szoba, { kind: "FAL", wallId: "w1" }, { eszkozId: 42, discipline: "FESTES" });
    const svg = lapSvg({
      szintNev: "Földszint",
      model,
      kotak: true,
      datum: "2026-12-15",
      eszkozok: [
        { id: 41, name: padloNev },
        { id: 42, name: falNev },
      ],
    });
    expect(jegyzekCellak(svg, "padlo")).toEqual([padloNev]);
    expect(jegyzekCellak(svg, "fal")).toEqual([falNev]);
    expect(jegyzekCellak(svg, "terulet")).toEqual(["12.00"]);
    expect(svg).toContain(padloNev);
    expect(svg).toContain(falNev);
    expect(szerepSzoveg(svg, "felirat-datum")).toEqual(["2026-12-15"]);
    const kota = vonalak(svg, (a) => a["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(szakaszHossz(vonal) - 60)).toBeLessThanOrEqual(1);
  });

  it("régi modell felület nélkül betölt, a jegyzék két cellája üres", () => {
    const minta = sampleModel();
    const torzs: Record<string, unknown> = { ...minta };
    delete torzs.surfaces;
    const parsed = parseApiDocument(torzs);
    expect(parsed.ok).toBe(true);
    if (!parsed.ok) return;
    expect(parsed.model.schemaVersion).toBe(1);
    expect(parsed.model.surfaces).toEqual([]);
    const svg = lapSvg({ szintNev: "Földszint", model: parsed.model, kotak: false });
    expect(jegyzekCellak(svg, "helyiseg")).toEqual(["Helyiség 1"]);
    expect(jegyzekCellak(svg, "terulet")).toEqual(["12.00"]);
    expect(jegyzekCellak(svg, "padlo")).toEqual([]);
    expect(jegyzekCellak(svg, "fal")).toEqual([]);
    expect(szerepSzoveg(svg, "felirat-datum")).toEqual([""]);

    const uresFeluletek = { ...minta, surfaces: undefined } as unknown as BuildingModel;
    const svg2 = lapSvg({ szintNev: "Emelet", model: uresFeluletek, kotak: false });
    expect(jegyzekCellak(svg2, "padlo")).toEqual([]);
    expect(jegyzekCellak(svg2, "fal")).toEqual([]);
    expect(szerepSzoveg(svg2, "felirat-szint")).toEqual(["Emelet"]);
  });

  it("quantityRows nélkül nincs mennyiségtábla, a méretarány 1:50 és a 80 mm kóta megmarad", () => {
    const nelkul = lapSvg({ szintNev: "Földszint", model: sampleModel(), kotak: true, datum: "2026-12-15" });
    const ures = lapSvg({ szintNev: "Földszint", model: sampleModel(), kotak: true, quantityRows: [] });
    for (const svg of [nelkul, ures]) {
      expect(svg).not.toContain('data-szerep="mennyisegtabla"');
      expect(svg).not.toContain(">Mennyiség<");
      expect(svg).toContain("Méretarány 1:50");
      const kota = vonalak(svg, (a) => a["data-szerep"] === "kota");
      const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
      expect(vizszintes.length).toBeGreaterThan(0);
      for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    }
  });

  it("egy átadott sor a mennyiségtáblában jelenik meg, a rajz 1:50 marad", () => {
    const svg = lapSvg({
      szintNev: "Földszint",
      model: sampleModel(),
      kotak: true,
      datum: "2026-12-15",
      quantityRows: [{ label: "Új fal", quantity: "35.91", unit: "m²" }],
    });
    expect(svg).toContain('data-szerep="mennyisegtabla"');
    expect(mennyisegCellak(svg, "label")).toEqual(["Új fal"]);
    expect(mennyisegCellak(svg, "mennyiseg")).toEqual(["35.91"]);
    expect(mennyisegCellak(svg, "egyseg")).toEqual(["m²"]);
    expect(szerepSzoveg(svg, "mennyiseg-cim")).toEqual(["Mennyiség"]);
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    const kota = vonalak(svg, (a) => a["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(szakaszHossz(vonal) - 60)).toBeLessThanOrEqual(1);
    const tablaY = szovegY(mennyisegBlokk(svg));
    const jegyzekY = szovegY(jegyzekBlokk(svg));
    const felirat = feliratDoboz(svg);
    expect(tablaY.length).toBeGreaterThan(0);
    expect(Math.min(...tablaY)).toBeGreaterThan(Math.max(...jegyzekY));
    expect(Math.max(...tablaY)).toBeLessThan(felirat.y);
    expect(Math.min(...tablaY)).toBeGreaterThanOrEqual(6);
    const tablaX = szovegX(mennyisegBlokk(svg));
    expect(Math.min(...tablaX)).toBeGreaterThanOrEqual(6);
    expect(Math.max(...tablaX)).toBeLessThanOrEqual(297 - 6);
  });

  it("a 4×3 m lap táblája a Falazatot írja, az azonos Új falat nem", () => {
    const sima = lapMennyisegSorok(bimKimutatas(sampleModel()));
    expect(sima).toEqual([
      { label: "Falazat", quantity: "35.91", unit: "m²" },
      { label: "Ajtó 900×2100", quantity: "1", unit: "db" },
    ]);
    const svg = lapSvg({
      szintNev: "Földszint",
      model: sampleModel(),
      kotak: true,
      datum: "2026-12-15",
      quantityRows: sima,
    });
    expect(mennyisegCellak(svg, "label")).toEqual(["Falazat", "Ajtó 900×2100"]);
    expect(mennyisegCellak(svg, "mennyiseg")).toEqual(["35.91", "1"]);
    expect(mennyisegCellak(svg, "egyseg")).toEqual(["m²", "db"]);
    expect(mennyisegBlokk(svg)).toContain("Falazat");
    expect(mennyisegBlokk(svg)).toContain("35.91");
    expect(mennyisegBlokk(svg)).toContain("Ajtó 900×2100");
    expect(mennyisegBlokk(svg)).not.toContain("Új fal");
    expect(svg).not.toContain("Új fal");
    expect(svg).not.toContain('data-lap="2"');
    expect(svg.match(/<svg\b/g)).toHaveLength(1);
    expect(svg.match(/<\/svg>/g)).toHaveLength(1);
    expect(svg).toContain('height="210mm"');
    expect(svg).toContain('viewBox="0 0 297 210"');
    expect(svg).toContain('data-szerep="helyisegjegyzek"');
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    const kota = vonalak(svg, (a) => a["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);

    const agy = createButor({ id: "a1", kind: "AGY", x: 1500, y: 1500 });
    expect(agy).not.toBeNull();
    if (!agy) return;
    const butorral = lapMennyisegSorok(bimKimutatas({ ...sampleModel(), butorok: [agy] }));
    expect(butorral.find((sor) => sor.label === "Falazat")).toEqual({ label: "Falazat", quantity: "35.91", unit: "m²" });
    expect(butorral.find((sor) => sor.label === "Új fal")).toBeUndefined();
    expect(butorral.some((sor) => sor.label === "Berendezés Ágy 2000×1600" && sor.quantity === "1" && sor.unit === "db")).toBe(true);
    const fal = butorral.filter((sor) => sor.unit === "m²").map((sor) => sor.quantity);
    expect(fal).toEqual(["35.91"]);
  });

  it("a hosszú mennyiséglista maradéka a második oldalra kerül, a rajz 1:50 marad", () => {
    const sorok = Array.from({ length: 40 }, (_, index) => ({
      label: `Tétel-${String(index + 1).padStart(3, "0")}`,
      quantity: String(index + 1),
      unit: "db",
    }));
    const svg = lapSvg({
      szintNev: "Földszint",
      model: sampleModel(),
      kotak: true,
      datum: "2026-12-15",
      quantityRows: sorok,
    });
    expect(svg.startsWith("<svg ")).toBe(true);
    expect(svg.endsWith("</svg>")).toBe(true);
    expect(svg.match(/<svg\b/g)).toHaveLength(1);
    expect(svg).toContain('width="297mm" height="420mm"');
    expect(svg).toContain('viewBox="0 0 297 420"');
    const reszek = svg.split('data-lap="2"');
    expect(reszek).toHaveLength(2);
    const elso = reszek[0];
    const masodik = reszek[1];
    expect(mennyisegCellak(elso, "label")).toContain("Tétel-001");
    expect(elso).not.toContain("Tétel-040");
    expect(masodik).toContain("Tétel-040");
    expect(masodik).not.toContain("Tétel-001");
    expect(szerepSzoveg(masodik, "mennyiseg-lap-cim")).toEqual(["Mennyiség"]);
    expect(szerepSzoveg(masodik, "mennyiseg-lap-szint")).toEqual(["Földszint"]);
    expect(masodik).not.toContain("Méretarány");
    expect(masodik).not.toContain('data-szerep="fal"');
    expect(masodik).not.toContain('data-szerep="kota"');
    expect(elso).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);
    expect(elso).toContain('data-szerep="helyisegjegyzek"');
    expect(elso).toContain("Helyiség 1");
    const kota = vonalak(elso, (a) => a["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) expect(Math.abs(szakaszHossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(szakaszHossz(vonal) - 60)).toBeLessThanOrEqual(1);
    expect(lapFajlnev("Földszint")).toBe("foldszint-lap.svg");
  });

  it("Új fal és Bontandó együtt kimegy, az egyező szárazépítés Új fala nem", () => {
    const vegyes = lapMennyisegSorok({
      szakagok: [{ discipline: "FALAZAT", mertekek: [{ unit: "m2", quantity: 15 }] }],
      lines: [
        { discipline: "FALALLAPOT", label: "Új fal", quantity: 10, unit: "m2" },
        { discipline: "FALALLAPOT", label: "Bontandó fal", quantity: 5, unit: "m2" },
      ],
    });
    expect(vegyes.map((sor) => sor.label)).toEqual(["Falazat", "Új fal", "Bontandó fal"]);
    expect(vegyes.find((sor) => sor.label === "Új fal")?.quantity).toBe("10.00");
    expect(vegyes.find((sor) => sor.label === "Bontandó fal")?.quantity).toBe("5.00");

    const meglevo = lapMennyisegSorok({
      szakagok: [{ discipline: "FALAZAT", mertekek: [{ unit: "m2", quantity: 15 }] }],
      lines: [
        { discipline: "FALALLAPOT", label: "Új fal", quantity: 10, unit: "m2" },
        { discipline: "FALALLAPOT", label: "Meglévő fal", quantity: 5, unit: "m2" },
      ],
    });
    expect(meglevo.map((sor) => sor.label)).toEqual(["Falazat", "Új fal", "Meglévő fal"]);

    const szaraz = lapMennyisegSorok({
      szakagok: [{ discipline: "SZARAZEPITES", mertekek: [{ unit: "m2", quantity: 12.5 }] }],
      lines: [
        { discipline: "FALALLAPOT", label: "Új fal", quantity: 12.5, unit: "m2" },
        { discipline: "KONSZIGNACIO", label: "Ajtó 900×2100", quantity: 1, unit: "db" },
      ],
    });
    expect(szaraz).toEqual([
      { label: "Szárazépítés", quantity: "12.50", unit: "m²" },
      { label: "Ajtó 900×2100", quantity: "1", unit: "db" },
    ]);

    const ketFal = lapMennyisegSorok({
      szakagok: [
        { discipline: "FALAZAT", mertekek: [{ unit: "m2", quantity: 10 }] },
        { discipline: "SZARAZEPITES", mertekek: [{ unit: "m2", quantity: 5 }] },
      ],
      lines: [{ discipline: "FALALLAPOT", label: "Új fal", quantity: 15, unit: "m2" }],
    });
    expect(ketFal.map((sor) => sor.label)).toEqual(["Falazat", "Szárazépítés", "Új fal"]);
  });

  it("a 4×3 m bélyeg a nevet, a területet és a 2700 mm belmagasságot írja", () => {
    const model = sampleModel();
    const szoba = detectRooms(model).find((room) => room.polygon.length >= 3);
    expect(szoba).toBeDefined();
    if (!szoba) return;
    const terulet = szoba.areaM2.toFixed(2);
    expect(terulet).toBe("12.00");
    const svg = lapSvg({
      szintNev: "Földszint",
      model,
      kotak: true,
      datum: "2026-12-15",
      roomNames: { [szoba.id]: "Nappali" },
      quantityRows: lapMennyisegSorok(bimKimutatas(model)),
    });
    expect(szerepSzoveg(svg, "helyiseg")).toEqual(["Nappali", `${terulet} m²`, "2700 mm"]);
    expect(jegyzekCellak(svg, "helyiseg")).toEqual(["Nappali"]);
    expect(jegyzekCellak(svg, "terulet")).toEqual([terulet]);
    expect(jegyzekCellak(svg, "padlo")).toEqual([]);
    expect(jegyzekCellak(svg, "fal")).toEqual([]);
    expect(jegyzekCellak(svg, "belmagassag")).toEqual(["2700 mm"]);
    expect(jegyzekBlokk(svg)).toContain("Belmagasság");
    expect(mennyisegCellak(svg, "mennyiseg")).toEqual(["35.91", "1"]);
    expect(mennyisegBlokk(svg)).not.toContain("2700");
    expect(mennyisegBlokk(svg)).not.toContain("Nappali");
    expect(svg).toContain("Méretarány 1:50");
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);

    const hianyzo = lapSvg({
      szintNev: "Földszint",
      model,
      kotak: false,
      roomNames: { [szoba.id]: "  " },
    });
    expect(szerepSzoveg(hianyzo, "helyiseg")).toEqual(["Helyiség 1", `${terulet} m²`, "2700 mm"]);
    expect(jegyzekCellak(hianyzo, "padlo")).toEqual([]);
    expect(hianyzo).toContain("Méretarány 1:50");
    expect(hianyzo).not.toContain("4000");
  });

  it("a letöltött fájl neve a szintből készül", () => {
    expect(lapFajlnev("Földszint")).toBe("foldszint-lap.svg");
    expect(lapFajlnev("Emelet")).toBe("emelet-lap.svg");
  });
});

function retegKi(reteg: Reteg) {
  return { ...MINDEN_RETEG_LATHATO, [reteg]: false };
}

function jegyzekBlokk(svg: string): string {
  return svg.match(/<g\b[^>]*data-szerep="helyisegjegyzek"[\s\S]*?<\/g>/)?.[0] ?? "";
}

function mennyisegBlokk(svg: string): string {
  return svg.match(/<g\b[^>]*data-szerep="mennyisegtabla"[\s\S]*?<\/g>/)?.[0] ?? "";
}

function mennyisegCellak(svg: string, oszlop: string): string[] {
  const out: string[] = [];
  for (const match of mennyisegBlokk(svg).matchAll(/<text\b([^>]*)>([^<]*)<\/text>/g)) {
    const attrs = attributumok(match[1]);
    if (attrs["data-szerep"] === "mennyiseg-cella" && attrs["data-oszlop"] === oszlop) out.push(match[2]);
  }
  return out;
}

function szerepSzoveg(svg: string, szerep: string): string[] {
  const out: string[] = [];
  for (const match of svg.matchAll(/<text\b([^>]*)>([^<]*)<\/text>/g)) {
    if (attributumok(match[1])["data-szerep"] === szerep) out.push(match[2]);
  }
  return out;
}

function jegyzekCellak(svg: string, oszlop: string): string[] {
  const out: string[] = [];
  for (const match of jegyzekBlokk(svg).matchAll(/<text\b([^>]*)>([^<]*)<\/text>/g)) {
    const attrs = attributumok(match[1]);
    if (attrs["data-szerep"] === "jegyzek-cella" && attrs["data-oszlop"] === oszlop) out.push(match[2]);
  }
  return out;
}

function feliratDoboz(svg: string): { x: number; y: number; w: number; h: number } {
  const csoport = svg.match(/<g\b[^>]*data-szerep="feliratmezo"[\s\S]*?<\/g>/)?.[0] ?? "";
  const rect = attributumok(csoport.match(/<rect\b([^>]*)\/>/)?.[1] ?? "");
  return {
    x: Number(rect.x),
    y: Number(rect.y),
    w: Number(rect.width),
    h: Number(rect.height),
  };
}

function szovegY(blokk: string): number[] {
  return [...blokk.matchAll(/<text\b([^>]*)>/g)].map((match) => Number(attributumok(match[1]).y));
}

function szovegX(blokk: string): number[] {
  return [...blokk.matchAll(/<text\b([^>]*)>/g)].map((match) => Number(attributumok(match[1]).x));
}

function szakaszHossz(vonal: { x1: number; y1: number; x2: number; y2: number }): number {
  return Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1);
}

function attributumok(source: string): Record<string, string> {
  const out: Record<string, string> = {};
  for (const match of source.matchAll(/([\w:-]+)="([^"]*)"/g)) out[match[1]] = match[2];
  return out;
}

function szovegek(svg: string): string[] {
  return [...svg.matchAll(/<text\b[^>]*>([^<]*)<\/text>/g)].map((match) => match[1]);
}

function sokszog(svg: string, pred: (attrs: Record<string, string>) => boolean): { x: number; y: number }[][] {
  const out: { x: number; y: number }[][] = [];
  for (const match of svg.matchAll(/<polygon\b([^>]*)\/>/g)) {
    const attrs = attributumok(match[1]);
    if (!pred(attrs) || !attrs.points) continue;
    const szamok = attrs.points.split(/[\s,]+/).map(Number);
    const pontok: { x: number; y: number }[] = [];
    for (let i = 0; i + 1 < szamok.length; i += 2) pontok.push({ x: szamok[i], y: szamok[i + 1] });
    out.push(pontok);
  }
  return out;
}

function vonalak(
  svg: string,
  pred: (attrs: Record<string, string>) => boolean,
): { x1: number; y1: number; x2: number; y2: number }[] {
  const out: { x1: number; y1: number; x2: number; y2: number }[] = [];
  for (const match of svg.matchAll(/<line\b([^>]*)\/>/g)) {
    const attrs = attributumok(match[1]);
    if (!pred(attrs)) continue;
    out.push({
      x1: Number(attrs.x1),
      y1: Number(attrs.y1),
      x2: Number(attrs.x2),
      y2: Number(attrs.y2),
    });
  }
  return out;
}

function doboz(pontok: { x: number; y: number }[]): { minX: number; minY: number; maxX: number; maxY: number } {
  return {
    minX: Math.min(...pontok.map((p) => p.x)),
    minY: Math.min(...pontok.map((p) => p.y)),
    maxX: Math.max(...pontok.map((p) => p.x)),
    maxY: Math.max(...pontok.map((p) => p.y)),
  };
}

function alak(szakaszok: { x1: number; y1: number; x2: number; y2: number }[]): string {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const szakasz of szakaszok) {
    minX = Math.min(minX, szakasz.x1, szakasz.x2);
    minY = Math.min(minY, szakasz.y1, szakasz.y2);
    maxX = Math.max(maxX, szakasz.x1, szakasz.x2);
    maxY = Math.max(maxY, szakasz.y1, szakasz.y2);
  }
  const meret = Math.max(maxX - minX, maxY - minY) || 1;
  const sorok = szakaszok.map((szakasz) => {
    const a = { x: (szakasz.x1 - minX) / meret, y: (szakasz.y1 - minY) / meret };
    const b = { x: (szakasz.x2 - minX) / meret, y: (szakasz.y2 - minY) / meret };
    const csere = a.x > b.x + 1e-9 || (Math.abs(a.x - b.x) <= 1e-9 && a.y > b.y);
    const elso = csere ? b : a;
    const masodik = csere ? a : b;
    return `${tized(elso.x)},${tized(elso.y)} ${tized(masodik.x)},${tized(masodik.y)}`;
  });
  sorok.sort();
  return sorok.join("|");
}

function tized(value: number): string {
  return (Math.round(value * 1000) / 1000).toFixed(3);
}
