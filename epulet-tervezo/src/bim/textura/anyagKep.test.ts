import { describe, expect, it } from "vitest";
import * as THREE from "three";
import { parseEszkozLista } from "../../model/eszkoz";
import { detectRooms } from "../../model/rooms";
import { sampleModel } from "../../model/sample";
import { setaCsoport } from "../seta/jelenet";
import { anyagKepAnyag, anyagKepBeallit, anyagKepRendererhez, anyagKepTorol, anyagKepVan } from "./anyagKep";

describe("feltöltött anyagkép", () => {
  it("a lista a minta milliméterét olvassa", () => {
    const lista = parseEszkozLista({
      eszkozok: [{ id: 8, name: "Padlóburkolat", category: "Gipszkartonszerelés", tipus: "", anyagSzelessegMm: 150, anyagMagassagMm: 900 }],
    });
    expect(lista[0]?.anyagSzelessegMm).toBe(150);
    expect(lista[0]?.anyagMagassagMm).toBe(900);
    expect(parseEszkozLista({ eszkozok: [{ id: 8, name: "Lap", category: "", tipus: "" }] })[0]?.anyagSzelessegMm).toBeUndefined();
  });

  it("a padló a feltöltött képet a megadott milliméterrel ismétli", () => {
    const adat = new Uint8Array([180, 140, 90, 255]);
    const kep = new THREE.DataTexture(adat, 1, 1);
    kep.needsUpdate = true;
    anyagKepBeallit(8, kep, { szelessegMm: 150, magassagMm: 900 });
    try {
      const alap = sampleModel();
      const room = detectRooms(alap)[0];
      const model = {
        ...alap,
        surfaces: alap.surfaces.map((surface) => (
          surface.kind === "PADLO" ? { ...surface, eszkozId: 8 } : surface
        )),
      };
      const csoport = setaCsoport(model, room, false, []);
      const padlo = csoport.getObjectByName("seta-padlo") as THREE.Mesh;
      const anyag = padlo.material as THREE.MeshStandardMaterial;
      expect(anyagKepVan(8)).toBe(true);
      expect(anyag.userData.anyagKep).toBe(8);
      expect(anyag.userData.ismetlesMm).toEqual({ szelesseg: 150, magassag: 900 });
      expect(anyag.map).toBe(kep);
      expect(kep.colorSpace).toBe(THREE.SRGBColorSpace);
      expect(kep.wrapS).toBe(THREE.RepeatWrapping);
      expect(kep.wrapT).toBe(THREE.RepeatWrapping);
      expect(kep.generateMipmaps).toBe(true);
      expect(kep.minFilter).toBe(THREE.LinearMipmapLinearFilter);
      expect(kep.magFilter).toBe(THREE.LinearFilter);
      const geometry = new THREE.BoxGeometry(150, 20, 900);
      const kulon = anyagKepAnyag(geometry, 8, true);
      expect(kulon?.map).toBe(kep);
      geometry.dispose();
      kulon?.dispose();
    } finally {
      anyagKepTorol(8);
    }
  });

  it("a termék azonosítója nem kapja meg az eszköz anyagképét", () => {
    const adat = new Uint8Array([180, 140, 90, 255]);
    const kep = new THREE.DataTexture(adat, 1, 1);
    kep.needsUpdate = true;
    anyagKepBeallit(8, kep, { szelessegMm: 150, magassagMm: 900 });
    try {
      expect(anyagKepVan(8)).toBe(true);
      expect(anyagKepVan(-8)).toBe(false);
      expect(anyagKepVan(-4626)).toBe(false);
      const lista = parseEszkozLista({
        eszkozok: [{
          id: -4626,
          name: "MARAZZI TREVERKLOOK HONEY burkolat",
          category: "Burkolási anyagok / Hideg burkolati lapok",
          tipus: "",
          termekId: 4626,
        }],
      });
      expect(lista[0]?.id).toBe(-4626);
      expect(lista[0]?.anyagSzelessegMm).toBeUndefined();
      const geometry = new THREE.BoxGeometry(150, 20, 900);
      expect(anyagKepAnyag(geometry, -8, true)).toBeNull();
      expect(anyagKepAnyag(geometry, -4626, true)).toBeNull();
      geometry.dispose();
    } finally {
      anyagKepTorol(8);
    }
  });

  it("a renderer maximumáig emeli az anizotrópiát, a milliméteres ismétlés marad", () => {
    const adat = new Uint8Array([180, 140, 90, 255]);
    const kep = new THREE.DataTexture(adat, 1, 1);
    kep.needsUpdate = true;
    anyagKepBeallit(8, kep, { szelessegMm: 145, magassagMm: 900 });
    try {
      anyagKepRendererhez({ capabilities: { getMaxAnisotropy: () => 16 } } as THREE.WebGLRenderer);
      expect(kep.anisotropy).toBe(16);
      expect(kep.colorSpace).toBe(THREE.SRGBColorSpace);
      const geometry = new THREE.BoxGeometry(145, 20, 900);
      const anyag = anyagKepAnyag(geometry, 8, true);
      expect(anyag?.userData.ismetlesMm).toEqual({ szelesseg: 145, magassag: 900 });
      geometry.dispose();
      anyag?.dispose();
    } finally {
      anyagKepTorol(8);
    }
  });
});
