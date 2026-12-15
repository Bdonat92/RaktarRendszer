import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { bimKimutatas, szakagMennyiseg } from "../kimutatas/kimutatas";
import { addOpening } from "../../model/mutate";
import { quantities } from "../../model/quantities";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import type { BuildingModel } from "../../model/types";
import { disposeObject } from "../../ui/buildingScene";
import { lapSvg } from "../../ui/lap";
import { kozosPillanat, lepes, uresTortenet } from "../../ui/tortenet";
import { setaCsoport } from "./jelenet";
import {
  setaElhagy,
  setaEscape,
  setaNemLepes,
  type SetaAllapot,
} from "./seta";
import {
  SZARNY_NYITOTT_RAD,
  SZARNY_VASTAGSAG_MM,
  ajtoSzarnyHely,
  szarnyKattintas,
  szarnySugar,
} from "./szarny";

function lepesSzam<T>(tortenet: { mult: readonly T[]; jelen: T | null }): number {
  return tortenet.mult.length + (tortenet.jelen ? 1 : 0);
}

function anyag(mesh: THREE.Object3D): THREE.MeshStandardMaterial {
  return (mesh as THREE.Mesh).material as THREE.MeshStandardMaterial;
}

function lap(group: THREE.Object3D, id: string): THREE.Mesh {
  const mesh = group.getObjectByName(`seta-szarny-lap-${id}`);
  if (!(mesh instanceof THREE.Mesh)) throw new Error(`nincs szárny: ${id}`);
  return mesh;
}

function vilag(mesh: THREE.Object3D): THREE.Vector3 {
  return mesh.getWorldPosition(new THREE.Vector3());
}

function doboz(mesh: THREE.Object3D): THREE.Box3 {
  return new THREE.Box3().setFromObject(mesh);
}

function metszik(a: THREE.Object3D, b: THREE.Object3D): boolean {
  const elso = doboz(a);
  const masodik = doboz(b);
  elso.expandByScalar(-1);
  masodik.expandByScalar(-1);
  if (elso.isEmpty() || masodik.isEmpty()) return false;
  return elso.intersectsBox(masodik);
}

function falak(group: THREE.Object3D): THREE.Mesh[] {
  const lista: THREE.Mesh[] = [];
  group.traverse((node) => {
    if (node instanceof THREE.Mesh && node.name.startsWith("seta-fal-")) lista.push(node);
  });
  return lista;
}

function kamera(x: number, y: number, z: number, celX: number, celY: number, celZ: number): THREE.PerspectiveCamera {
  const camera = new THREE.PerspectiveCamera(50, 1, 10, 20000);
  camera.position.set(x, y, z);
  camera.lookAt(celX, celY, celZ);
  camera.updateMatrixWorld();
  return camera;
}

describe("ajtószárny a sétában", () => {
  it("zárt szárny a tok síkjában, 40 mm vastag, nyitva 90 fok a helyiség felé, a faltesten kívül", () => {
    const model = sampleModel();
    const room = detectRooms(model)[0];
    const zart = setaCsoport(model, room, false, []);
    zart.updateMatrixWorld(true);

    const tok = zart.getObjectByName("seta-nyilas-o1") as THREE.Mesh;
    const szarny = lap(zart, "o1");
    const pant = zart.getObjectByName("seta-szarny-o1") as THREE.Object3D;
    expect(tok).toBeTruthy();
    expect((szarny.geometry as THREE.BoxGeometry).parameters.depth).toBe(SZARNY_VASTAGSAG_MM);
    expect(szarny.userData.vastagsagMm).toBe(40);
    expect(pant.userData.nyitva).toBe(false);
    expect(pant.rotation.y).toBeCloseTo(tok.rotation.y, 5);

    const tokDoboz = doboz(tok);
    const szarnyDoboz = doboz(szarny);
    expect(szarnyDoboz.min.x).toBeGreaterThanOrEqual(tokDoboz.min.x - 0.1);
    expect(szarnyDoboz.max.x).toBeLessThanOrEqual(tokDoboz.max.x + 0.1);
    expect(szarnyDoboz.min.y).toBeGreaterThanOrEqual(tokDoboz.min.y - 0.1);
    expect(szarnyDoboz.max.y).toBeLessThanOrEqual(tokDoboz.max.y + 0.1);
    expect(szarnyDoboz.min.z).toBeGreaterThanOrEqual(tokDoboz.min.z - 0.1);
    expect(szarnyDoboz.max.z).toBeLessThanOrEqual(tokDoboz.max.z + 0.1);
    expect(szarnyDoboz.max.z).toBeCloseTo(tokDoboz.max.z, 3);
    expect(szarnyDoboz.max.z - szarnyDoboz.min.z).toBeCloseTo(40, 3);
    expect(vilag(szarny).x).toBeCloseTo(950, 3);
    expect(vilag(szarny).y).toBeCloseTo(1050, 3);
    expect(vilag(szarny).z).toBeCloseTo(30, 3);

    const fa = anyag(szarny);
    expect(fa.userData.textura).toBe("fa");
    expect(fa.roughness).toBeCloseTo(0.5, 5);
    const pos = szarny.geometry.getAttribute("position");
    const normal = szarny.geometry.getAttribute("normal");
    const uv = szarny.geometry.getAttribute("uv");
    let minU = Infinity;
    let maxU = -Infinity;
    for (let i = 0; i < pos.count; i += 1) {
      if (Math.abs(normal.getZ(i)) < 0.9) continue;
      expect(uv.getX(i)).toBeCloseTo(pos.getX(i) / 900, 3);
      minU = Math.min(minU, uv.getX(i));
      maxU = Math.max(maxU, uv.getX(i));
    }
    expect(maxU - minU).toBeCloseTo(1, 3);

    const nyitva = setaCsoport(model, room, false, [], undefined, new Set(["o1"]));
    nyitva.updateMatrixWorld(true);
    const nyitottLap = lap(nyitva, "o1");
    const nyitottPant = nyitva.getObjectByName("seta-szarny-o1") as THREE.Object3D;
    expect(nyitottPant.userData.nyitva).toBe(true);
    expect(nyitottPant.rotation.y).toBeCloseTo(tok.rotation.y - SZARNY_NYITOTT_RAD, 5);
    expect((nyitottLap.geometry as THREE.BoxGeometry).parameters.depth).toBe(40);
    const nyitottKozep = vilag(nyitottLap);
    expect(nyitottKozep.x).toBeCloseTo(520, 3);
    expect(nyitottKozep.y).toBeCloseTo(1050, 3);
    expect(nyitottKozep.z).toBeCloseTo(500, 3);
    expect(nyitottKozep.z).toBeGreaterThan(150);
    const nyitottDoboz = doboz(nyitottLap);
    expect(nyitottDoboz.max.x - nyitottDoboz.min.x).toBeCloseTo(40, 3);
    expect(nyitottDoboz.max.z - nyitottDoboz.min.z).toBeCloseTo(900, 3);
    expect(nyitottDoboz.max.z - 150).toBeGreaterThan(150 - nyitottDoboz.min.z);
    expect(falak(nyitva).some((fal) => metszik(nyitottLap, fal))).toBe(false);
    expect(nyitva.getObjectByName("seta-kivagas-o1")?.userData.melysegMm).toBe(300);
    expect((nyitva.getObjectByName("seta-nyilas-o1") as THREE.Mesh).position.z).toBeCloseTo(15, 3);

    const forditott = ajtoSzarnyHely(
      { x: 0, y: 1050, z: 0, rotY: 0, szelesMm: 900, magasMm: 2100, melyMm: 70 },
      -1,
      true,
    );
    expect(forditott.szogY).toBeCloseTo(SZARNY_NYITOTT_RAD, 5);
    expect(forditott.pantZ).toBeCloseTo(-35, 5);
    expect(forditott.lapZ).toBeCloseTo(20, 5);

    disposeObject(zart);
    disposeObject(nyitva);
  });

  it("ablakra kattintás nem nyit szárnyat, az ajtó második kattintása becsuk", () => {
    const betett = addOpening(sampleModel(), {
      id: "ablak",
      wallId: "w2",
      eszkozId: null,
      kind: "ABLAK",
      offsetMm: 600,
      widthMm: 1200,
      heightMm: 1500,
      sillMm: 900,
    });
    expect(betett.ok).toBe(true);
    if (!betett.ok) return;
    const model = betett.model;
    const room = detectRooms(model)[0];
    const group = setaCsoport(model, room, false, []);
    group.updateMatrixWorld(true);
    expect(group.getObjectByName("seta-szarny-ablak")).toBeUndefined();
    expect(group.getObjectByName("seta-nyilas-ablak")?.userData.kind).toBe("ABLAK");
    expect(lap(group, "o1")).toBeTruthy();

    const ures = new Set<string>();
    const ablakNezet = kamera(2000, 1650, 1200, 4000, 1650, 1200);
    const ablakSugar = new THREE.Raycaster();
    ablakSugar.setFromCamera(new THREE.Vector2(0, 0), ablakNezet);
    const ablakTalalat = ablakSugar.intersectObject(group, true);
    expect(ablakTalalat.length).toBeGreaterThan(0);
    expect(ablakTalalat.some((hit) => hit.object.userData.kind === "ABLAK")).toBe(true);
    expect(ablakTalalat.some((hit) => hit.object.userData.szerep === "szarny")).toBe(false);
    const ablakCel = szarnySugar(group, ablakNezet, 0, 0);
    expect(ablakCel).toBeNull();
    expect(szarnyKattintas(ures, [{ szerep: "tok", kind: "ABLAK", openingId: "ablak" }])).toBe(ures);

    const ajtoNezet = kamera(950, 1050, 800, 950, 1050, 0);
    const ajtoCel = szarnySugar(group, ajtoNezet, 0, 0);
    expect(ajtoCel).toBe("o1");
    const nyitva = szarnyKattintas(ures, [{ szerep: "szarny", kind: "AJTO", openingId: ajtoCel }]);
    expect([...nyitva]).toEqual(["o1"]);
    const csukva = szarnyKattintas(nyitva, [{ szerep: "szarny", kind: "AJTO", openingId: "o1" }]);
    expect(csukva.size).toBe(0);

    const mintas = {
      ...model,
      openings: model.openings.map((opening) => (
        opening.id === "o1" ? { ...opening, eszkozId: 4 } : opening
      )),
      eszkozTexturak: [{ eszkozId: 4, textura: "csempe" }],
    } satisfies BuildingModel;
    const festett = setaCsoport(mintas, room, false, []);
    const csempe = anyag(lap(festett, "o1"));
    expect(csempe.userData.textura).toBe("csempe");
    expect(csempe.roughness).toBeCloseTo(0.25, 5);

    disposeObject(group);
    disposeObject(festett);
  });

  it("Escape a lapra lép, a kijelölés kattintható, a mennyiség és a történet marad", () => {
    const model = sampleModel();
    const elotte = JSON.stringify(model);
    const sorok = quantities(model);
    const tortenet = lepes(uresTortenet(), kozosPillanat(model, {}));
    const szam = lepesSzam(tortenet);
    const svg = lapSvg({ szintNev: "Földszint", model, kotak: true });
    const room = detectRooms(model)[0];
    const allapot: SetaAllapot & { nyitottSzarnyak: ReadonlySet<string> } = {
      seta: {
        roomId: room.id,
        x: 2000,
        y: 1500,
        padloMm: 0,
        szemMm: 1600,
        yaw: 0,
        pitch: 0,
      },
      tool: "kijeloles",
      nyitottSzarnyak: szarnyKattintas(new Set(), [{ szerep: "szarny", kind: "AJTO", openingId: "o1" }]),
    };

    expect(setaEscape(true, true)).toBe("lap");
    expect(setaEscape(false, true)).toBe("kepernyo");
    const lapra = setaElhagy(allapot);
    expect(lapra.seta).toBeNull();
    expect(lapra.tool).toBe("kijeloles");
    expect(lapra.nyitottSzarnyak?.size).toBe(0);
    expect(setaNemLepes(tortenet)).toBe(tortenet);
    expect(lepesSzam(tortenet)).toBe(szam);
    expect(quantities(model)).toHaveLength(sorok.length);
    expect(quantities(model)).toEqual(sorok);
    expect(szakagMennyiseg(bimKimutatas(model), "FALAZAT", "m2")).toBe(35.91);
    expect(model.openings).toEqual([
      expect.objectContaining({ kind: "AJTO", widthMm: 900, heightMm: 2100 }),
    ]);
    expect(model.openings[0].spalettaMm).toBeUndefined();
    expect(JSON.stringify(model)).toBe(elotte);
    expect(lapSvg({ szintNev: "Földszint", model, kotak: true })).toBe(svg);
    expect(svg).toContain('data-szerep="ajto-iv"');
    expect(svg).toContain("Méretarány 1:50");
    expect(svg.match(/Méretarány 1:/g)).toHaveLength(1);

    const vonalak = [...svg.matchAll(/<line\b([^>]*)\/>/g)].map((match) => {
      const attrs: Record<string, string> = {};
      for (const attr of match[1].matchAll(/([\w:-]+)="([^"]*)"/g)) attrs[attr[1]] = attr[2];
      return {
        szerep: attrs["data-szerep"],
        x1: Number(attrs.x1),
        y1: Number(attrs.y1),
        x2: Number(attrs.x2),
        y2: Number(attrs.y2),
      };
    }).filter((vonal) => vonal.szerep === "kota");
    const vizszintes = vonalak.filter((vonal) => Math.abs(vonal.y1 - vonal.y2) <= 0.05);
    const fuggoleges = vonalak.filter((vonal) => Math.abs(vonal.x1 - vonal.x2) <= 0.05);
    expect(vizszintes.length).toBeGreaterThan(0);
    expect(fuggoleges.length).toBeGreaterThan(0);
    for (const vonal of vizszintes) {
      expect(Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1)).toBeCloseTo(80, 0);
    }
    for (const vonal of fuggoleges) {
      expect(Math.hypot(vonal.x2 - vonal.x1, vonal.y2 - vonal.y1)).toBeCloseTo(60, 0);
    }

    const csoport = setaCsoport(model, room, false, []);
    expect(csoport.getObjectByName("seta-kivagas-o1")?.userData.melysegMm).toBe(300);
    expect((csoport.getObjectByName("seta-nyilas-o1") as THREE.Mesh).position.z).toBeCloseTo(15, 3);
    disposeObject(csoport);
  });
});
