import { describe, expect, it } from "vitest";
import { kotazas, type Kotalanc, type KotazhatoFal } from "./index";

function fal(id: string, x1: number, y1: number, x2: number, y2: number, thicknessMm = 300): KotazhatoFal {
  return { id, x1, y1, x2, y2, thicknessMm };
}

/** Középvonalas téglalap. A magasság előjele a terv Y-ja, a függvény nem feltételezi. */
function teglalap(x: number, y: number, szeles: number, magas: number, thicknessMm = 300): KotazhatoFal[] {
  const x2 = x + szeles;
  const y2 = y + magas;
  return [
    fal("alj", x, y, x2, y, thicknessMm),
    fal("jobb", x2, y, x2, y2, thicknessMm),
    fal("felso", x2, y2, x, y2, thicknessMm),
    fal("bal", x, y2, x, y, thicknessMm),
  ];
}

function fordit(wall: KotazhatoFal): KotazhatoFal {
  return { ...wall, x1: wall.x2, y1: wall.y2, x2: wall.x1, y2: wall.y1 };
}

function expectMm(actual: number, expected: number): void {
  expect(Math.abs(actual - expected)).toBeLessThanOrEqual(1);
}

function lanc(chains: Kotalanc[], orientation: "H" | "V", hely: number): Kotalanc {
  const found = chains.find((chain) => {
    if (chain.orientation !== orientation) return false;
    const koord = orientation === "H" ? chain.line.y1 : chain.line.x1;
    return Math.abs(koord - hely) <= 1;
  });
  expect(found).toBeDefined();
  if (!found) throw new Error(`nincs ${orientation} lánc ${hely} körül`);
  return found;
}

describe("építészeti kótázás", () => {
  it("üres fallistán üres chains", () => {
    expect(kotazas([]).chains).toEqual([]);
  });

  it("4000×3000 középvonal, 300 mm fal: a vízszintes kóta 4000, a függőleges 3000, kívül", () => {
    const result = kotazas(teglalap(0, 0, 4000, 3000));
    const vizszintes = result.chains.filter((chain) => chain.orientation === "H");
    const fuggoleges = result.chains.filter((chain) => chain.orientation === "V");

    expect(vizszintes).toHaveLength(2);
    expect(fuggoleges).toHaveLength(2);

    for (const chain of vizszintes) {
      expect(chain.segments).toHaveLength(1);
      expectMm(chain.segments[0].lengthMm, 4000);
      expect(chain.segments[0].label).toBe("4000");
      expectMm(Math.abs(chain.line.x2 - chain.line.x1), 4000);
    }
    for (const chain of fuggoleges) {
      expect(chain.segments).toHaveLength(1);
      expectMm(chain.segments[0].lengthMm, 3000);
      expect(chain.segments[0].label).toBe("3000");
      expectMm(Math.abs(chain.line.y2 - chain.line.y1), 3000);
    }

    const alj = lanc(result.chains, "H", -550);
    const felso = lanc(result.chains, "H", 3550);
    const bal = lanc(result.chains, "V", -550);
    const jobb = lanc(result.chains, "V", 4550);
    expectMm(alj.line.y1, -550);
    expectMm(felso.line.y1, 3550);
    expectMm(bal.line.x1, -550);
    expectMm(jobb.line.x1, 4550);
    expectMm(alj.segments[0].from, 0);
    expectMm(alj.segments[0].to, 4000);
    expectMm(bal.segments[0].from, 0);
    expectMm(bal.segments[0].to, 3000);
  });

  it("negatív Y-nál is a kontúr külseje kapja a 4000 és 3000 kótát", () => {
    const result = kotazas(teglalap(0, 0, 4000, -3000));
    const alj = lanc(result.chains, "H", 550);
    const tavoli = lanc(result.chains, "H", -3550);
    const bal = lanc(result.chains, "V", -550);
    const jobb = lanc(result.chains, "V", 4550);

    expect(alj.segments[0].label).toBe("4000");
    expect(tavoli.segments[0].label).toBe("4000");
    expect(bal.segments[0].label).toBe("3000");
    expect(jobb.segments[0].label).toBe("3000");
    expectMm(Math.abs(bal.segments[0].to - bal.segments[0].from), 3000);
    expectMm(alj.line.y1, 550);
    expectMm(tavoli.line.y1, -3550);
  });

  it("két párhuzamos fal kótája a másik faltól el mutató oldalon van", () => {
    const result = kotazas([fal("a", 0, 0, 4000, 0), fal("b", 0, 3000, 4000, 3000)]);
    expect(result.chains).toHaveLength(2);
    const also = lanc(result.chains, "H", -550);
    const felso = lanc(result.chains, "H", 3550);
    expect(also.segments[0].label).toBe("4000");
    expect(felso.segments[0].label).toBe("4000");
  });

  it("két 2000-es fal egy vonalban: két részméret és a lánc végein külön 4000-es összegző szegmens", () => {
    const walls = [fal("a", 0, 0, 2000, 0), fal("b", 2000, 0, 4000, 0)];
    const result = kotazas(walls);

    expect(result).toEqual({
      chains: [
        {
          orientation: "H",
          segments: [
            { from: 0, to: 2000, lengthMm: 2000, label: "2000" },
            { from: 2000, to: 4000, lengthMm: 2000, label: "2000" },
            { from: 0, to: 4000, lengthMm: 4000, label: "4000" },
          ],
          line: { x1: 0, y1: 550, x2: 4000, y2: 550 },
        },
      ],
    });

    const lancEgy = result.chains[0];
    const osszeg = lancEgy.segments[2];
    expect(osszeg.from).toBe(lancEgy.line.x1);
    expect(osszeg.to).toBe(lancEgy.line.x2);
    expect(osszeg.from).toBe(lancEgy.segments[0].from);
    expect(osszeg.to).toBe(lancEgy.segments[1].to);
  });

  it("a téglalap alján két fal kívül marad, és nem olvad egyetlen 4000-essé", () => {
    const walls = [
      fal("a1", 0, 0, 2000, 0),
      fal("a2", 2000, 0, 4000, 0),
      fal("jobb", 4000, 0, 4000, 3000),
      fal("felso", 4000, 3000, 0, 3000),
      fal("bal", 0, 3000, 0, 0),
    ];
    const alj = lanc(kotazas(walls).chains, "H", -550);
    expect(alj.segments.map((szelveny) => szelveny.label)).toEqual(["2000", "2000", "4000"]);
    expectMm(alj.line.y1, -550);
    expect(alj.segments[2].from).toBe(alj.line.x1);
    expect(alj.segments[2].to).toBe(alj.line.x2);
  });

  it("rés a két egyenes fal között: nincs közös lánc és nincs átfogó összeg", () => {
    const result = kotazas([fal("a", 0, 0, 2000, 0), fal("b", 2500, 0, 4500, 0)]);
    expect(result.chains).toHaveLength(2);
    for (const chain of result.chains) {
      expect(chain.segments).toHaveLength(1);
      expect(chain.segments[0].label).toBe("2000");
      expectMm(Math.abs(chain.line.x2 - chain.line.x1), 2000);
    }
  });

  it("a lánc a vastagabb fal félvastagságán túl fut", () => {
    const result = kotazas([fal("a", 0, 0, 2000, 0, 100), fal("b", 2000, 0, 4000, 0, 300)]);
    expectMm(result.chains[0].line.y1, 550);
    expect(result.chains[0].segments.map((szelveny) => szelveny.label)).toEqual(["2000", "2000", "4000"]);
  });

  it("a szakasz rajzolt iránya nem fordítja meg a kótát", () => {
    const zart = teglalap(0, 0, 4000, 3000);
    const nyitott = [fal("a", 0, 0, 2000, 0), fal("b", 2000, 0, 4000, 0)];
    expect(kotazas(zart.map(fordit))).toEqual(kotazas(zart));
    expect(kotazas(nyitott.map(fordit))).toEqual(kotazas(nyitott));
  });

  it("nem módosítja a bemenetet", () => {
    const walls = Object.freeze([
      Object.freeze(fal("jobb", 4000, 0, 4000, 3000)),
      Object.freeze(fal("alj", 0, 0, 4000, 0)),
    ]);
    const before = JSON.stringify(walls);
    kotazas(walls);
    expect(JSON.stringify(walls)).toBe(before);
    expect(walls.map((wall) => wall.id)).toEqual(["jobb", "alj"]);
  });

  it("a felirat milliméter, ezres tagolás nélkül", () => {
    const result = kotazas([fal("h", 0, 0, 1_000_000, 0)]);
    expect(result.chains[0].segments[0].label).toBe("1000000");
    expect(result.chains[0].segments[0].label).not.toMatch(/[\s.,]/);
  });

  it("ferde fal kimarad", () => {
    expect(kotazas([fal("f", 0, 0, 3000, 4000)]).chains).toEqual([]);
  });

  it("az alap eltolás 400 mm a külső síkon túl", () => {
    const walls = teglalap(0, 0, 4000, 3000);
    expect(kotazas(walls)).toEqual(kotazas(walls, 400));
    expectMm(lanc(kotazas(walls, 0).chains, "H", -150).line.y1, -150);
  });
});
