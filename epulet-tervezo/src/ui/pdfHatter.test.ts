import { describe, expect, it } from "vitest";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import { sampleModel } from "../model/sample";
import { lapSvg } from "./lap";
import {
  PDF_NEM_OLVASHATO,
  PDF_VEKTOR_ALPHA,
  hatterKepUrl,
  hatterRajz,
  megjelenitettDpi,
  millimetertNagyitas,
  pdfHatterOlvasas,
  pdfHatterSzakaszok,
} from "./pdfHatter";

const SZAKASZ = {
  ok: true,
  lapMagassag: 200,
  pxPerPont: 2,
  vonalak: [{ x1: 10, y1: 50, x2: 40, y2: 50, szoveg: "4000" }],
};

describe("éles PDF-háttér", () => {
  it("ismert szakasz végpontja nagyítás nélkül és nagyítva ugyanaz a milliméter", () => {
    const szakasz = pdfHatterSzakaszok(SZAKASZ, 3);
    expect(szakasz).toEqual([{ x1: 60, y1: 900, x2: 240, y2: 900 }]);
    const veg = { x: szakasz[0].x2, y: szakasz[0].y2 };
    const kozel = millimetertNagyitas(veg, 0.02, true);
    const nagy = millimetertNagyitas(veg, 1.25, true);
    expect(kozel.x).toBeCloseTo(240, 3);
    expect(kozel.y).toBeCloseTo(900, 3);
    expect(nagy.x).toBeCloseTo(240, 3);
    expect(nagy.y).toBeCloseTo(900, 3);
    expect(nagy.x).toBeCloseTo(kozel.x, 3);
    expect(nagy.y).toBeCloseTo(kozel.y, 3);
  });

  it("a kótaszöveg nem kerül a vektorba, és a vonal a raszter helyett látszik", () => {
    const szakasz = pdfHatterSzakaszok(SZAKASZ, 3);
    expect(JSON.stringify(szakasz)).not.toContain("4000");
    expect(hatterRajz(szakasz)).toBe("vektor");
    expect(hatterRajz([])).toBe("raszter");
    expect(PDF_VEKTOR_ALPHA).toBeLessThan(0.5);
  });

  it("üres vagy hibás PDF a magyar hibát adja, és nem dob", () => {
    expect(pdfHatterOlvasas(null)).toEqual({ valasz: null, hiba: PDF_NEM_OLVASHATO });
    expect(pdfHatterOlvasas("")).toEqual({ valasz: null, hiba: PDF_NEM_OLVASHATO });
    expect(pdfHatterOlvasas({ ok: false, message: PDF_NEM_OLVASHATO, vonalak: [] })).toEqual({
      valasz: null,
      hiba: PDF_NEM_OLVASHATO,
    });
    expect(pdfHatterSzakaszok(pdfHatterOlvasas(null).valasz, 1)).toEqual([]);
    expect(pdfHatterOlvasas({ ok: false, vonalak: [] }).hiba).toBeNull();
    expect(() => pdfHatterSzakaszok({
      ok: true,
      lapMagassag: Number.NaN,
      pxPerPont: 0,
      vonalak: [{ x1: Number.NaN, y1: 0, x2: 1, y2: 1 }],
    }, Number.NaN)).not.toThrow();
    expect(pdfHatterSzakaszok({ ok: true, lapMagassag: 10, pxPerPont: 1, vonalak: [] }, 1)).toEqual([]);
  });

  it("a megjelenített bittérkép 300 DPI-ig megy, a tárolt előnézet útvonala külön marad", () => {
    expect(megjelenitettDpi(300)).toBe(300);
    expect(megjelenitettDpi(600)).toBe(300);
    expect(megjelenitettDpi(0)).toBe(0);
    expect(hatterKepUrl(600)).toBe("/api/hatter-kep?dpi=300");
    expect(hatterKepUrl(0)).toBe("/api/hatter-kep");
  });

  it("háttér nélkül a 4×3 m minta változatlan", () => {
    const minta = sampleModel();
    expect(minta.walls).toHaveLength(4);
    expect(minta.nodes.map((node) => node.y).sort((a, b) => a - b)).toEqual([0, 0, 3000, 3000]);
    expect(millimetertNagyitas({ x: 4000, y: 3000 }, 0.05, false).y).toBeCloseTo(3000, 3);
    expect(millimetertNagyitas({ x: 4000, y: 3000 }, 1.2, false).y).toBeCloseTo(3000, 3);
    expect(szakagMennyiseg(bimKimutatas(minta), "FALAZAT", "m2")).toBe(35.91);
    expect(minta.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
    const svg = lapSvg({ szintNev: "Földszint", model: minta, kotak: true });
    expect(svg).toContain("Méretarány 1:50");
    expect(svg).not.toContain("<image");
    const kota = vonalak(svg, (attrs) => attrs["data-szerep"] === "kota");
    const vizszintes = kota.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = kota.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) expect(Math.abs(hossz(vonal) - 80)).toBeLessThanOrEqual(1);
    for (const vonal of fuggoleges) expect(Math.abs(hossz(vonal) - 60)).toBeLessThanOrEqual(1);
    pdfHatterSzakaszok(SZAKASZ, 3);
    expect(minta.walls).toHaveLength(4);
  });
});

function hossz(vonal: { x1: number; y1: number; x2: number; y2: number }): number {
  return Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1);
}

function vonalak(
  svg: string,
  pred: (attrs: Record<string, string>) => boolean,
): { x1: number; y1: number; x2: number; y2: number }[] {
  const out: { x1: number; y1: number; x2: number; y2: number }[] = [];
  for (const match of svg.matchAll(/<line\b([^>]*)\/>/g)) {
    const attrs: Record<string, string> = {};
    for (const part of match[1].matchAll(/([\w:-]+)="([^"]*)"/g)) attrs[part[1]] = part[2];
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
