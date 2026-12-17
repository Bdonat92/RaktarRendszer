/**
 * A séta lámpája. A fej világít, a rúd nem. A mennyezeti lámpa a saját
 * pontján lefelé néz, a fali a szoba felé. A halk alapfény lámpa nélkül is
 * bent marad. A jelenet milliméteres, ezért a spot erőssége ehhez igazodik.
 */
import * as THREE from "three";

/** Halk kitöltő fény. Nem fekete a szoba, de a lámpa foltja ettől még külön látszik. */
export const SETA_ALAPFENY_ERO = 0.22;

/** Ég és padló közötti kitöltés. Az árnyék ettől marad olvasható, nem fekete folt. */
export const SETA_EGFENY_ERO = 0.4;

/** Milliméteres távolságra hangolt spot. A fej alatt a járófelület mintája ettől világosodik. */
export const SETA_LAMPA_ERO = 9_000_000;

export const SETA_LAMPA_SZIN = 0xfff1c7;

export type SetaFenyFajta = "mennyezet" | "fal" | "test";

export interface SetaFenyLeiras {
  id: string;
  x: number;
  y: number;
  z: number;
  iranyX: number;
  iranyY: number;
  iranyZ: number;
  fajta: SetaFenyFajta;
}

/**
 * A rúd és a fej határa, a butorHalo lámpájával egy képlet.
 * A fej közepe a rúd teteje fölött van: a fény ide kerül, nem a rúdra.
 */
export function lampaFejLocalisMm(magassagMm: number): { rudTeteje: number; fejKozep: number; fejMagas: number } {
  if (!(magassagMm > 0)) return { rudTeteje: 0, fejKozep: 0, fejMagas: 0 };
  const fejMagas = Math.min(magassagMm * 0.18, 240, magassagMm * 0.35);
  return {
    fejMagas,
    rudTeteje: magassagMm - fejMagas,
    fejKozep: magassagMm - fejMagas / 2,
  };
}

/** A szoba nem fekete, ha egy lámpa sincs. A lámpák ettől külön spotok. */
export function setaAlapfeny(): THREE.AmbientLight {
  const feny = new THREE.AmbientLight(0xfff4e8, SETA_ALAPFENY_ERO);
  feny.name = "seta-alapfeny";
  return feny;
}

/** Felülről derengő kitöltés. A lámpa árnyéka ettől nem fekete folt a falon és a padlón. */
export function setaEgfeny(): THREE.HemisphereLight {
  const feny = new THREE.HemisphereLight(0xfff4e8, 0x6d5c4a, SETA_EGFENY_ERO);
  feny.name = "seta-egfeny";
  feny.position.set(0, 1, 0);
  return feny;
}

/** Egy lámpa feje. A célpontot a hívó a csoportba teszi, hogy a spot kövesse. */
export function setaSpot(leiras: SetaFenyLeiras): { feny: THREE.SpotLight; cel: THREE.Object3D } {
  const feny = new THREE.SpotLight(SETA_LAMPA_SZIN, SETA_LAMPA_ERO, 9000, Math.PI / 3, 0.55, 2);
  feny.position.set(leiras.x, leiras.y, leiras.z);
  feny.name = `seta-feny-${leiras.id}`;
  feny.castShadow = true;
  feny.shadow.mapSize.set(2048, 2048);
  feny.shadow.camera.near = 40;
  feny.shadow.camera.far = 9000;
  feny.shadow.bias = -0.0004;
  feny.shadow.normalBias = 3;
  feny.shadow.radius = 2.6;
  feny.userData.forras = "fej";
  feny.userData.rudFeny = false;
  feny.userData.fajta = leiras.fajta;
  const hossz = Math.hypot(leiras.iranyX, leiras.iranyY, leiras.iranyZ) || 1;
  const cel = feny.target;
  cel.name = `seta-feny-cel-${leiras.id}`;
  cel.position.set(
    leiras.x + (leiras.iranyX / hossz) * 1000,
    leiras.y + (leiras.iranyY / hossz) * 1000,
    leiras.z + (leiras.iranyZ / hossz) * 1000,
  );
  return { feny, cel };
}
