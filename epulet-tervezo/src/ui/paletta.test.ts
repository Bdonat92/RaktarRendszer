import { describe, expect, it } from "vitest";
import {
  ALAP_PALETTAK,
  dokkAPontbol,
  palettaDokkol,
  palettaMentes,
  palettaVissza,
} from "./paletta";

describe("paletta dokk", () => {
  it("alapból az eszközök és az eszközfa balra, a tulajdonságok és a mennyiség jobbra kerül", () => {
    expect(ALAP_PALETTAK.eszkozok).toEqual({ dokk: "bal", x: 0, y: 0, sorrend: 0 });
    expect(ALAP_PALETTAK.eszkozfa).toEqual({ dokk: "bal", x: 0, y: 0, sorrend: 1 });
    expect(ALAP_PALETTAK.tulajdonsagok).toEqual({ dokk: "jobb", x: 0, y: 0, sorrend: 0 });
    expect(ALAP_PALETTAK.mennyiseg).toEqual({ dokk: "jobb", x: 0, y: 0, sorrend: 1 });
  });

  it("a dokkolás balra, jobbra, alulra és lebegőre szerializálható és visszaolvasható", () => {
    const elotte = palettaMentes(ALAP_PALETTAK);
    let allapot = palettaDokkol(ALAP_PALETTAK, "eszkozok", "bal");
    allapot = palettaDokkol(allapot, "eszkozfa", "jobb");
    allapot = palettaDokkol(allapot, "tulajdonsagok", "alul");
    allapot = palettaDokkol(allapot, "mennyiseg", "lebeg", 40, 80);
    expect(palettaMentes(ALAP_PALETTAK)).toBe(elotte);

    const vissza = palettaVissza(palettaMentes(allapot));
    expect(vissza.eszkozok.dokk).toBe("bal");
    expect(vissza.eszkozfa.dokk).toBe("jobb");
    expect(vissza.tulajdonsagok.dokk).toBe("alul");
    expect(vissza.mennyiseg).toEqual({ dokk: "lebeg", x: 40, y: 80, sorrend: 0 });
  });

  it("a munkaterület széle dokkol, a közepe lebeg", () => {
    expect(dokkAPontbol(8, 200, 800, 600)).toBe("bal");
    expect(dokkAPontbol(790, 200, 800, 600)).toBe("jobb");
    expect(dokkAPontbol(400, 570, 800, 600)).toBe("alul");
    expect(dokkAPontbol(400, 280, 800, 600)).toBe("lebeg");
  });

  it("a hibás tárolt szöveg az alapelrendezést adja", () => {
    expect(palettaVissza(null).eszkozfa.dokk).toBe("bal");
    expect(palettaVissza("{").mennyiseg.dokk).toBe("jobb");
    expect(palettaVissza("[]").tulajdonsagok.dokk).toBe("jobb");
  });
});
