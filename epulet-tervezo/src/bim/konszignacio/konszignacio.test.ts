import { describe, expect, it } from "vitest";
import { nyilaszaroKonszignacio, type KonszignacioNyilas, type KonszignacioSor } from "./index";

function nyilas(partial: Partial<KonszignacioNyilas> & Pick<KonszignacioNyilas, "id">): KonszignacioNyilas {
  return {
    kind: "AJTO",
    widthMm: 900,
    heightMm: 2100,
    sillMm: 0,
    ...partial,
  };
}

function sor(partial: KonszignacioSor): KonszignacioSor {
  return partial;
}

describe("nyílászáró konszignáció", () => {
  it("két egyforma 900×2100 ajtó egy sor, db 2, jel A1", () => {
    const rows = nyilaszaroKonszignacio([
      nyilas({ id: "a2", widthMm: 900, heightMm: 2100 }),
      nyilas({ id: "a1", widthMm: 900, heightMm: 2100 }),
    ]);

    expect(rows).toEqual([
      sor({
        jel: "A1",
        kind: "AJTO",
        widthMm: 900,
        heightMm: 2100,
        sillMm: 0,
        db: 2,
        label: "Ajtó 900×2100",
      }),
    ]);
  });

  it("a kisebb ajtószélesség kapja az A1 jelet", () => {
    const rows = nyilaszaroKonszignacio([
      nyilas({ id: "szeles", widthMm: 900, heightMm: 2100 }),
      nyilas({ id: "szuk", widthMm: 800, heightMm: 2100 }),
    ]);

    expect(rows.map((row) => [row.jel, row.widthMm, row.db])).toEqual([
      ["A1", 800, 1],
      ["A2", 900, 1],
    ]);
    expect(rows[0]?.label).toBe("Ajtó 800×2100");
    expect(rows[1]?.label).toBe("Ajtó 900×2100");
  });

  it("előbb az ajtó, aztán az ablak, a jel típuson belül indul", () => {
    const rows = nyilaszaroKonszignacio([
      nyilas({ id: "ab", kind: "ABLAK", widthMm: 600, heightMm: 900, sillMm: 900 }),
      nyilas({ id: "ajto", kind: "AJTO", widthMm: 2000, heightMm: 2100, sillMm: 0 }),
      nyilas({ id: "ab2", kind: "ABLAK", widthMm: 1200, heightMm: 1500, sillMm: 900 }),
    ]);

    expect(rows).toEqual([
      sor({
        jel: "A1",
        kind: "AJTO",
        widthMm: 2000,
        heightMm: 2100,
        sillMm: 0,
        db: 1,
        label: "Ajtó 2000×2100",
      }),
      sor({
        jel: "AB1",
        kind: "ABLAK",
        widthMm: 600,
        heightMm: 900,
        sillMm: 900,
        db: 1,
        label: "Ablak 600×900, parapet 900",
      }),
      sor({
        jel: "AB2",
        kind: "ABLAK",
        widthMm: 1200,
        heightMm: 1500,
        sillMm: 900,
        db: 1,
        label: "Ablak 1200×1500, parapet 900",
      }),
    ]);
  });

  it("azonos szélesség és magasság mellett a kisebb parapet áll elöl", () => {
    const rows = nyilaszaroKonszignacio([
      nyilas({ id: "magas", kind: "ABLAK", widthMm: 1200, heightMm: 1500, sillMm: 900 }),
      nyilas({ id: "alacsony", kind: "ABLAK", widthMm: 1200, heightMm: 1500, sillMm: 800 }),
      nyilas({ id: "masik-magas", kind: "ABLAK", widthMm: 1200, heightMm: 1500, sillMm: 900 }),
      nyilas({ id: "alacsonyabb-ablak", kind: "ABLAK", widthMm: 1200, heightMm: 1200, sillMm: 1100 }),
    ]);

    expect(rows.map((row) => [row.jel, row.heightMm, row.sillMm, row.db])).toEqual([
      ["AB1", 1200, 1100, 1],
      ["AB2", 1500, 800, 1],
      ["AB3", 1500, 900, 2],
    ]);
  });

  it("az ajtófelirat nem ír parapetet, az eltérő küszöb külön sor", () => {
    const rows = nyilaszaroKonszignacio([
      nyilas({ id: "kuszob", sillMm: 100 }),
      nyilas({ id: "sik", sillMm: 0 }),
    ]);

    expect(rows).toEqual([
      sor({ jel: "A1", kind: "AJTO", widthMm: 900, heightMm: 2100, sillMm: 0, db: 1, label: "Ajtó 900×2100" }),
      sor({ jel: "A2", kind: "AJTO", widthMm: 900, heightMm: 2100, sillMm: 100, db: 1, label: "Ajtó 900×2100" }),
    ]);
  });

  it("a nulla parapetű ablak kiírja a parapet 0-t", () => {
    expect(nyilaszaroKonszignacio([
      nyilas({ id: "fold", kind: "ABLAK", widthMm: 1200, heightMm: 1500, sillMm: 0 }),
    ])).toEqual([
      sor({
        jel: "AB1",
        kind: "ABLAK",
        widthMm: 1200,
        heightMm: 1500,
        sillMm: 0,
        db: 1,
        label: "Ablak 1200×1500, parapet 0",
      }),
    ]);
  });

  it("üres lista üres sorokat ad", () => {
    expect(nyilaszaroKonszignacio([])).toEqual([]);
  });

  it("a hibás méret kimarad, és nem dob", () => {
    const rosszFajta = {
      id: "kapu",
      kind: "KAPU",
      widthMm: 900,
      heightMm: 2100,
      sillMm: 0,
    } as unknown as KonszignacioNyilas;

    const nyilasok = [
      nyilas({ id: "nan-szeles", widthMm: Number.NaN }),
      nyilas({ id: "vegtelen", widthMm: Number.POSITIVE_INFINITY }),
      nyilas({ id: "minusz-vegtelen", heightMm: Number.NEGATIVE_INFINITY }),
      nyilas({ id: "nulla", widthMm: 0 }),
      nyilas({ id: "negativ", heightMm: -2100 }),
      nyilas({ id: "rossz-parapet", sillMm: Number.NaN }),
      nyilas({ id: "negativ-parapet", sillMm: -1 }),
      rosszFajta,
      nyilas({ id: "jo", widthMm: 900, heightMm: 2100, sillMm: 0 }),
    ];

    expect(() => nyilaszaroKonszignacio(nyilasok)).not.toThrow();
    expect(nyilaszaroKonszignacio(nyilasok)).toEqual([
      sor({ jel: "A1", kind: "AJTO", widthMm: 900, heightMm: 2100, sillMm: 0, db: 1, label: "Ajtó 900×2100" }),
    ]);
  });

  it("a bemeneti tömböt és a nyílásokat nem módosítja", () => {
    const input = [
      nyilas({ id: "b", kind: "ABLAK", widthMm: 1200, heightMm: 1500, sillMm: 900 }),
      nyilas({ id: "a", widthMm: 800, heightMm: 2100, sillMm: 0 }),
    ];
    const masolat = input.map((item) => ({ ...item }));

    nyilaszaroKonszignacio(input);

    expect(input).toEqual(masolat);
  });
});
