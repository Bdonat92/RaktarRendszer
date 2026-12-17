import { describe, expect, it } from "vitest";
import { emptyModel } from "../model/mutate";
import { groupEszkozok, parseEszkozLista, type EszkozSor } from "../model/eszkoz";
import { sampleModel } from "../model/sample";
import { bimKimutatas, szakagMennyiseg } from "../bim/kimutatas/kimutatas";
import {
  NINCS_FALAZO,
  NINCS_TALALAT,
  eszkozFaAgak,
  falKetPontbol,
  falParancs,
  falStatusz,
  feluletValasztek,
  szurEszkozFa,
} from "./katalogusFa";

function row(partial: Partial<EszkozSor> & Pick<EszkozSor, "id" | "name">): EszkozSor {
  return {
    category: "Gipszkartonszerelés",
    tipus: "",
    vastagsagMm: null,
    szerep: null,
    ...partial,
  };
}

describe("eszközfa", () => {
  const lista = [
    row({ id: 1, name: "Beltéri ajtó", category: "Gipszkartonszerelés / Falak" }),
    row({ id: 2, name: "Fehér festék", category: "Gipszkartonszerelés / Festés" }),
    row({ id: 3, name: "Csempe burkolat", category: "Felület / Burkolás" }),
    row({ id: 4, name: "Mennyezeti lámpa", category: "Villamos" }),
    row({ id: 5, name: "Moduláris dugalj", category: "Villanyszerelés" }),
    row({ id: 6, name: "CW75 profil", category: "Gipszkartonszerelés" }),
    row({ id: 7, name: "Tégla fal", category: "Gipszkartonszerelés / Falazat", vastagsagMm: 380, szerep: "FAL" }),
    row({ id: 8, name: "Válaszfal", category: "Gipszkartonszerelés / Válaszfalak" }),
  ];

  it("az ajtó a Nyílászáró ágon van, a Gipszkartonszerelés gyökér az Egyéb ágon", () => {
    const agak = eszkozFaAgak(lista);
    const ag = (nev: string) => agak.find((item) => item.items.some((sor) => sor.name === nev))?.section;

    expect(ag("Beltéri ajtó")).toBe("Nyílászáró");
    expect(ag("Fehér festék")).toBe("Felület");
    expect(ag("Csempe burkolat")).toBe("Felület");
    expect(ag("Mennyezeti lámpa")).toBe("Villamos");
    expect(ag("Moduláris dugalj")).toBe("Villamos");
    expect(ag("CW75 profil")).toBe("Egyéb");
    expect(ag("Tégla fal")).toBe("Fal");
    expect(ag("Válaszfal")).toBe("Fal");
    expect(agak.map((item) => item.section)).not.toContain("Falazott fal");
    expect(agak.flatMap((item) => item.items.map((sor) => sor.name))).not.toContain("Gipszkarton fal");
    expect(feluletValasztek(lista, "festek").map((item) => item.name)).toEqual(["Fehér festék"]);
    expect(feluletValasztek(lista, "burkolat").map((item) => item.name)).toEqual(["Csempe burkolat"]);
    expect(feluletValasztek(lista, "festek").map((item) => item.name)).not.toContain("Tégla fal");
    expect(feluletValasztek([], "festek")).toEqual([]);
    expect(feluletValasztek([], "burkolat")).toEqual([]);
    expect(feluletValasztek(lista, "festek").some((item) => item.name === "Festés")).toBe(false);
    expect(feluletValasztek(lista, "burkolat").some((item) => item.name === "Burkolat")).toBe(false);
  });

  it("a termék padlóburkolat a Felület ágon választható, az eszköz id-től külön", () => {
    const marazzi = row({
      id: -4626,
      name: "MARAZZI TREVERKLOOK HONEY burkolat",
      category: "Burkolási anyagok / Hideg burkolati lapok",
      szerep: "burkolat",
      termekId: 4626,
    });
    const listaTermekkel = [...lista, marazzi];
    expect(feluletValasztek(listaTermekkel, "burkolat").map((item) => item.name)).toEqual([
      "Csempe burkolat",
      "MARAZZI TREVERKLOOK HONEY burkolat",
    ]);
    expect(feluletValasztek(listaTermekkel, "burkolat").map((item) => item.id)).toEqual([3, -4626]);
    expect(feluletValasztek(listaTermekkel, "burkolat").some((item) => item.id === 4626)).toBe(false);
    expect(feluletValasztek(listaTermekkel, "festek").map((item) => item.name)).toEqual(["Fehér festék"]);
  });

  it("a kereső a névre szűr, üres találatnál Nincs találat", () => {
    const agak = eszkozFaAgak(lista);
    const masolat = agak.map((ag) => ({ section: ag.section, items: ag.items.map((item) => ({ ...item })) }));

    expect(szurEszkozFa(agak, "ajtó").agak.map((ag) => ag.items.map((item) => item.name))).toEqual([["Beltéri ajtó"]]);
    expect(szurEszkozFa(agak, "  ").uzenet).toBeNull();
    expect(szurEszkozFa(agak, "nincs ilyen").agak).toEqual([]);
    expect(szurEszkozFa(agak, "nincs ilyen").uzenet).toBe(NINCS_TALALAT);
    expect(NINCS_TALALAT).toBe("Nincs találat.");
    expect(agak).toEqual(masolat);
  });

  it("a Java name/category és a nev/kategoria is a fában marad", () => {
    const rows = parseEszkozLista({
      eszkozok: [
        { id: 1, name: "Tégla fal", category: "Falazat", tipus: "fal", vastagsagMm: 300, szerep: "FAL" },
        { id: "2", nev: "Beltéri ajtó", kategoria: "Nyílászáró" },
      ],
    });
    expect(rows.map((item) => item.id)).toEqual([1, 2]);
    expect(groupEszkozok(rows).flatMap((group) => group.items.map((item) => item.nev))).toEqual(["Tégla fal", "Beltéri ajtó"]);
    expect(eszkozFaAgak(rows).map((ag) => ag.section)).toEqual(["Fal", "Nyílászáró"]);
  });
});

describe("fal két pontból", () => {
  const tegla = row({
    id: 7,
    name: "Tégla fal",
    category: "Gipszkartonszerelés / Falazat",
    vastagsagMm: 380,
    szerep: "FAL",
  });
  const valaszfal = row({ id: 8, name: "Válaszfal", category: "Gipszkartonszerelés / Válaszfalak" });
  const ajto = row({ id: 1, name: "Beltéri ajtó", category: "Gipszkartonszerelés / Falak" });

  it("falazó eszközzel a kiválasztott eszköz azonosítóját írja a falra", () => {
    const parancs = falParancs([ajto, tegla, valaszfal], 8);
    expect(parancs.eszkoz?.id).toBe(8);
    expect(parancs.ag).toBe("Fal");
    expect(falStatusz(valaszfal)).toBe("Válaszfal. Vastagság 300 mm, magasság 2700 mm.");

    const model = emptyModel();
    const next = falKetPontbol(model, { x: 0, y: 0 }, { x: 4000, y: 0 }, parancs.eszkoz);
    expect(next).not.toBe(model);
    expect(next.walls).toHaveLength(1);
    expect(next.walls[0]).toMatchObject({
      eszkozId: 8,
      discipline: "SZARAZEPITES",
      thicknessMm: 300,
      heightMm: 2700,
    });
    expect(next.schemaVersion).toBe(1);
    expect(model.walls).toHaveLength(0);
  });

  it("a vastagsagMm a fal vastagsága, a státusz a név", () => {
    const parancs = falParancs([tegla], null);
    expect(parancs.eszkoz?.id).toBe(7);
    expect(parancs.status).toBe("Tégla fal");
    const next = falKetPontbol(emptyModel(), { x: 0, y: 0 }, { x: 2000, y: 0 }, tegla);
    expect(next.walls[0]).toMatchObject({ eszkozId: 7, thicknessMm: 380, heightMm: 2700, discipline: "FALAZAT" });
  });

  it("falazó eszköz nélkül nincs új fal", () => {
    const model = emptyModel();
    expect(falParancs([ajto], null).status).toBe(NINCS_FALAZO);
    expect(falParancs([ajto], null).eszkoz).toBeNull();
    expect(falKetPontbol(model, { x: 0, y: 0 }, { x: 4000, y: 0 }, null)).toBe(model);
    expect(falKetPontbol(model, { x: 0, y: 0 }, { x: 4000, y: 0 }, ajto)).toBe(model);
    expect(model.walls).toHaveLength(0);
    expect(NINCS_FALAZO).toBe("Nincs falazó eszköz.");
  });

  it("a 4×3 m minta fala 35.91 m² marad", () => {
    expect(szakagMennyiseg(bimKimutatas(sampleModel()), "FALAZAT", "m2")).toBe(35.91);
  });
});
