import { describe, expect, it } from "vitest";
import { lepes, ujra, uresTortenet, visszavon } from "./tortenet";

describe("történet", () => {
  it("A majd B: a visszavonás A, az újra B", () => {
    const tortenet = lepes(lepes(uresTortenet(), "A"), "B");
    const vissza = visszavon(tortenet);
    expect(vissza.jelen).toBe("A");
    expect(ujra(vissza).jelen).toBe("B");
  });

  it("üres történet visszavonása ugyanaz az állapot", () => {
    const ures = uresTortenet<string>();
    expect(visszavon(ures)).toBe(ures);
    expect(ujra(ures)).toBe(ures);
    expect(ures.jelen).toBeNull();
  });

  it("az 51. lépés után az első nincs meg", () => {
    let tortenet = uresTortenet<number>();
    for (let i = 1; i <= 51; i += 1) tortenet = lepes(tortenet, i);
    const megmaradt: number[] = [];
    while (tortenet.jelen != null) {
      megmaradt.push(tortenet.jelen);
      const elozo = visszavon(tortenet);
      if (elozo === tortenet) break;
      tortenet = elozo;
    }
    expect(megmaradt).toHaveLength(50);
    expect(megmaradt).not.toContain(1);
    expect(megmaradt[megmaradt.length - 1]).toBe(2);
    expect(megmaradt[0]).toBe(51);
  });

  it("új módosítás a visszavonás után eldobja az újra ágat", () => {
    const vissza = visszavon(lepes(lepes(uresTortenet(), "A"), "B"));
    const tovabb = lepes(vissza, "C");
    expect(tovabb.jelen).toBe("C");
    expect(ujra(tovabb)).toBe(tovabb);
    expect(visszavon(tovabb).jelen).toBe("A");
  });

  it("a bútor, a lépcső, a pillér és a fal állapota a pillanatképpel jön vissza", () => {
    const a = {
      butorok: [{ id: "b1" }],
      lepcok: [{ id: "l0" }],
      pillerek: [{ id: "p0" }],
      fal: { allapot: "UJ", retegek: [{ id: "r1", anyag: "VAKOLAT" }] },
    };
    const b = {
      butorok: [{ id: "b2" }],
      lepcok: [{ id: "l1" }],
      pillerek: [{ id: "p1" }],
      fal: { allapot: "BONTANDO", retegek: [] as { id: string; anyag: string }[] },
    };
    const tarolt = lepes(lepes(uresTortenet(), a), b);
    a.butorok.push({ id: "kesobb" });
    const vissza = visszavon(tarolt);
    expect(vissza.jelen).toEqual({
      butorok: [{ id: "b1" }],
      lepcok: [{ id: "l0" }],
      pillerek: [{ id: "p0" }],
      fal: { allapot: "UJ", retegek: [{ id: "r1", anyag: "VAKOLAT" }] },
    });
    expect(ujra(vissza).jelen).toEqual(b);
  });
});
