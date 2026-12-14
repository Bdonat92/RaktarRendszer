import { describe, expect, it } from "vitest";
import { planSymbol } from "../bim/butor/jel";
import { createButor } from "../bim/butor/model";
import { createLepcso } from "../bim/lepcso";
import { createPiller } from "../bim/piller";
import { sugo } from "../bim/sugo";
import { addNode, addOpening, addWall, emptyModel } from "../model/mutate";
import { sampleModel } from "../model/sample";
import { lepcsoRajz } from "./szerkezet";
import { lapFajlnev, lapSvg } from "./lap";

describe("lapSvg", () => {
  it("a 4×3 m mintán a 4000 és a 3000 csak bekapcsolt kótánál van a lapon", () => {
    const be = lapSvg({ szintNev: "Földszint", model: sampleModel(), kotak: true });
    expect(be).toContain("4000");
    expect(be).toContain("3000");
    expect(szovegek(be)).toEqual(expect.arrayContaining(["4000", "3000"]));
    expect(be).toContain("Földszint");
    expect(be).toContain("Méretarány a terv millimétere.");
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
    expect(svg).toContain("Méretarány: 2.5 mm/képpont");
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
    expect(svg).toContain("Méretarány a terv millimétere.");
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

  it("a letöltött fájl neve a szintből készül", () => {
    expect(lapFajlnev("Földszint")).toBe("foldszint-lap.svg");
    expect(lapFajlnev("Emelet")).toBe("emelet-lap.svg");
  });
});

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
