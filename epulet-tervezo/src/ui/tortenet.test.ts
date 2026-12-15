import { describe, expect, it } from "vitest";
import { addLevel, moveElementToLevel, type SzintesEpulet } from "../bim/szint";
import { addNode, addWall, emptyModel, moveWalls } from "../model/mutate";
import { kozosPillanat, lepes, ujra, uresTortenet, visszavon, type KozosPillanat } from "./tortenet";

/** A közös alak: földszint és emelet egy lépésben. */
function kozos<T>(fold: T, emelet: T) {
  return {
    szintek: [
      { id: "sz1", model: fold },
      { id: "sz2", model: emelet },
    ],
  };
}

function falAFöldszinten(): SzintesEpulet {
  let model = emptyModel("Földszint");
  model = addNode(model, 0, 0, "n1");
  model = addNode(model, 2000, 0, "n2");
  model = addWall(model, ["n1", "n2"], {
    id: "w1",
    eszkozId: null,
    discipline: "FALAZAT",
    thicknessMm: 200,
    heightMm: 2700,
  });
  return addLevel(addLevel({ szintek: [] }, "Földszint", 0, model), "Emelet", 3000);
}

function falatHordozoSzintek(epulet: SzintesEpulet, falId: string): string[] {
  return epulet.szintek
    .filter((szint) => szint.model.walls.some((wall) => wall.id === falId))
    .map((szint) => szint.name);
}

describe("történet", () => {
  it("A majd B: a visszavonás A, az újra B", () => {
    const a = kozos("A", "E");
    const b = kozos("B", "E");
    const tortenet = lepes(lepes(uresTortenet(), a), b);
    const vissza = visszavon(tortenet);
    expect(vissza.jelen).toEqual(a);
    expect(ujra(vissza).jelen).toEqual(b);
  });

  it("üres történet visszavonása ugyanaz az állapot", () => {
    const ures = uresTortenet<ReturnType<typeof kozos<string>>>();
    expect(visszavon(ures)).toBe(ures);
    expect(ujra(ures)).toBe(ures);
    expect(ures.jelen).toBeNull();
  });

  it("az 51. lépés után az első nincs meg", () => {
    let tortenet = uresTortenet<ReturnType<typeof kozos<number>>>();
    for (let i = 1; i <= 51; i += 1) tortenet = lepes(tortenet, kozos(i, 0));
    const megmaradt: ReturnType<typeof kozos<number>>[] = [];
    while (tortenet.jelen != null) {
      megmaradt.push(tortenet.jelen);
      const elozo = visszavon(tortenet);
      if (elozo === tortenet) break;
      tortenet = elozo;
    }
    expect(megmaradt).toHaveLength(50);
    expect(megmaradt.some((allapot) => allapot.szintek[0].model === 1)).toBe(false);
    expect(megmaradt[megmaradt.length - 1]).toEqual(kozos(2, 0));
    expect(megmaradt[0]).toEqual(kozos(51, 0));
  });

  it("új módosítás a visszavonás után eldobja az újra ágat", () => {
    const vissza = visszavon(lepes(lepes(uresTortenet(), kozos("A", "E")), kozos("B", "E")));
    const tovabb = lepes(vissza, kozos("C", "E"));
    expect(tovabb.jelen).toEqual(kozos("C", "E"));
    expect(ujra(tovabb)).toBe(tovabb);
    expect(visszavon(tovabb).jelen).toEqual(kozos("A", "E"));
  });

  it("a bútor, a lépcső, a pillér és a fal állapota a pillanatképpel jön vissza", () => {
    const a = kozos(
      {
        butorok: [{ id: "b1" }],
        lepcok: [{ id: "l0" }],
        pillerek: [{ id: "p0" }],
        fal: { allapot: "UJ", retegek: [{ id: "r1", anyag: "VAKOLAT" }] },
      },
      {
        butorok: [{ id: "b9" }],
        lepcok: [] as { id: string }[],
        pillerek: [] as { id: string }[],
        fal: { allapot: "UJ", retegek: [] as { id: string; anyag: string }[] },
      },
    );
    const b = kozos(
      {
        butorok: [{ id: "b2" }],
        lepcok: [{ id: "l1" }],
        pillerek: [{ id: "p1" }],
        fal: { allapot: "BONTANDO", retegek: [] as { id: string; anyag: string }[] },
      },
      a.szintek[1].model,
    );
    const tarolt = lepes(lepes(uresTortenet(), a), b);
    a.szintek[0].model.butorok.push({ id: "kesobb" });
    const vissza = visszavon(tarolt);
    expect(vissza.jelen).toEqual(kozos(
      {
        butorok: [{ id: "b1" }],
        lepcok: [{ id: "l0" }],
        pillerek: [{ id: "p0" }],
        fal: { allapot: "UJ", retegek: [{ id: "r1", anyag: "VAKOLAT" }] },
      },
      {
        butorok: [{ id: "b9" }],
        lepcok: [],
        pillerek: [],
        fal: { allapot: "UJ", retegek: [] },
      },
    ));
    expect(ujra(vissza).jelen).toEqual(b);
  });

  it("két szint, a fal csak a földszinten mozog, egy visszavonás mindkettőt adja", () => {
    const elotte = falAFöldszinten();
    const fold = elotte.szintek[0];
    const emelet = elotte.szintek[1];
    const mozgatott = moveWalls(fold.model, ["w1"], 1000, 0);
    const utana: SzintesEpulet = {
      szintek: [{ ...fold, model: mozgatott }, emelet],
    };
    const tortenet = lepes(lepes(uresTortenet<SzintesEpulet>(), elotte), utana);
    expect(tortenet.mult).toHaveLength(1);
    expect(falatHordozoSzintek(utana, "w1")).toEqual(["Földszint"]);

    const vissza = visszavon(tortenet);
    const jelen = vissza.jelen;
    expect(jelen).not.toBeNull();
    if (!jelen) return;
    expect(jelen.szintek[0].model.nodes).toEqual(fold.model.nodes);
    expect(jelen.szintek[0].model.walls.map((wall) => wall.id)).toEqual(["w1"]);
    expect(jelen.szintek[1]).toEqual(emelet);
    expect(falatHordozoSzintek(jelen, "w1")).toEqual(["Földszint"]);
  });

  it("a fal áthelyezése egy lépés, a visszavonás nem hagyja mindkét szinten", () => {
    const elotte = falAFöldszinten();
    const utana = moveElementToLevel(elotte, "w1", elotte.szintek[1].id);
    const tortenet = lepes(lepes(uresTortenet<SzintesEpulet>(), elotte), utana);
    expect(tortenet.mult).toHaveLength(1);
    expect(falatHordozoSzintek(utana, "w1")).toEqual(["Emelet"]);

    const vissza = visszavon(tortenet);
    expect(vissza.jelen).not.toBeNull();
    if (!vissza.jelen) return;
    expect(falatHordozoSzintek(vissza.jelen, "w1")).toEqual(["Földszint"]);
    expect(vissza.jelen.szintek[1].model.walls).toEqual([]);
  });

  it("a helyiségnév Szoba majd Konyha, a visszavonás és az újra a szintekkel együtt megy", () => {
    const elotte = falAFöldszinten();
    const fold = elotte.szintek[0];
    const emelet = elotte.szintek[1];
    const mozgatott = moveWalls(fold.model, ["w1"], 1000, 0);
    const utana: SzintesEpulet = {
      szintek: [{ ...fold, model: mozgatott }, emelet],
    };
    const szobaNevek: Record<string, string> = { r1: "Szoba" };
    const konyhaNevek: Record<string, string> = { r1: "Konyha" };
    const szoba = kozosPillanat(elotte, szobaNevek);
    szobaNevek.r1 = "Nappali";
    const konyha = kozosPillanat(utana, konyhaNevek);
    const tortenet = lepes(lepes(uresTortenet<KozosPillanat<SzintesEpulet>>(), szoba), konyha);
    konyhaNevek.r1 = "Fürdő";
    expect(tortenet.mult).toHaveLength(1);
    expect(tortenet.jelen).not.toBeNull();
    if (!tortenet.jelen) return;
    expect(Object.keys(tortenet.jelen).sort()).toEqual(["epulet", "roomNames"]);

    const vissza = visszavon(tortenet);
    expect(vissza.jelen).not.toBeNull();
    if (!vissza.jelen) return;
    expect(vissza.jelen.roomNames).toEqual({ r1: "Szoba" });
    expect(vissza.jelen.epulet.szintek[0].model.nodes).toEqual(fold.model.nodes);
    expect(vissza.jelen.epulet.szintek[1]).toEqual(emelet);
    expect(falatHordozoSzintek(vissza.jelen.epulet, "w1")).toEqual(["Földszint"]);

    const megint = ujra(vissza);
    expect(megint.jelen).not.toBeNull();
    if (!megint.jelen) return;
    expect(megint.jelen.roomNames).toEqual({ r1: "Konyha" });
    expect(megint.jelen.epulet.szintek[0].model.nodes).toEqual(mozgatott.nodes);
    expect(megint.jelen.epulet.szintek[1]).toEqual(emelet);
    expect(falatHordozoSzintek(megint.jelen.epulet, "w1")).toEqual(["Földszint"]);
  });

  it("a fal áthelyezése a névvel együtt is egy lépés, a visszavonás után nincs mindkét szinten", () => {
    const elotte = falAFöldszinten();
    const utana = moveElementToLevel(elotte, "w1", elotte.szintek[1].id);
    const tortenet = lepes(
      lepes(uresTortenet<KozosPillanat<SzintesEpulet>>(), kozosPillanat(elotte, { r1: "Szoba" })),
      kozosPillanat(utana, { r1: "Szoba" }),
    );
    expect(tortenet.mult).toHaveLength(1);
    expect(falatHordozoSzintek(utana, "w1")).toEqual(["Emelet"]);

    const vissza = visszavon(tortenet);
    expect(vissza.jelen).not.toBeNull();
    if (!vissza.jelen) return;
    expect(falatHordozoSzintek(vissza.jelen.epulet, "w1")).toEqual(["Földszint"]);
    expect(vissza.jelen.epulet.szintek[1].model.walls).toEqual([]);
    expect(vissza.jelen.roomNames).toEqual({ r1: "Szoba" });
    expect(ujra(vissza).jelen?.roomNames).toEqual({ r1: "Szoba" });
  });
});
