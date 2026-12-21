/**
 * Az eszköz feltöltött anyagképe. A méret milliméter: a 150×900 mm-es lap
 * ennyinként ismétlődik. Kép nélkül a hívó a rajzolt mintát vagy a sík színt kapja.
 */
import * as THREE from "three";
import { lerakasAnyagra, lerakasMeret } from "../felulet";
import { uvMillimeterre, type BurkolatRajz } from "./textura";

export interface AnyagKepMeret {
  szelessegMm: number;
  magassagMm: number;
}

interface AnyagKep {
  szin: THREE.Texture;
  meret: AnyagKepMeret;
}

const kepek = new Map<number, AnyagKep>();

export function anyagKepVan(eszkozId: number | null | undefined): boolean {
  return typeof eszkozId === "number" && kepek.has(eszkozId);
}

export function anyagKepBeallit(eszkozId: number, szin: THREE.Texture, meret: AnyagKepMeret): void {
  if (!Number.isFinite(eszkozId) || !(meret.szelessegMm > 0) || !(meret.magassagMm > 0)) return;
  const regi = kepek.get(eszkozId);
  if (regi && regi.szin !== szin) regi.szin.dispose();
  szin.wrapS = THREE.RepeatWrapping;
  szin.wrapT = THREE.RepeatWrapping;
  szin.colorSpace = THREE.SRGBColorSpace;
  szin.needsUpdate = true;
  kepek.set(eszkozId, { szin, meret: { szelessegMm: meret.szelessegMm, magassagMm: meret.magassagMm } });
}

export function anyagKepTorol(eszkozId: number): void {
  const regi = kepek.get(eszkozId);
  if (!regi) return;
  regi.szin.dispose();
  kepek.delete(eszkozId);
}

export function anyagKepAnyag(
  geometry: THREE.BufferGeometry,
  eszkozId: number | null | undefined,
  ketOldal: boolean,
  mmPerEgyseg = 1,
  rajz?: BurkolatRajz | null,
): THREE.MeshStandardMaterial | null {
  if (typeof eszkozId !== "number") return null;
  const kep = kepek.get(eszkozId);
  if (!kep) return null;
  if (!geometry.getAttribute("normal")) geometry.computeVertexNormals();
  const meret = lerakasMeret(kep.meret.szelessegMm, kep.meret.magassagMm, rajz?.irany ?? null);
  uvMillimeterre(geometry, meret.szelessegMm, meret.magassagMm, mmPerEgyseg);
  if (geometry.index && geometry.getAttribute("position") && geometry.getAttribute("normal") && geometry.getAttribute("uv")) {
    geometry.computeTangents();
  }
  const anyag = new THREE.MeshStandardMaterial({
    color: 0xffffff,
    roughness: 0.42,
    metalness: 0,
    side: ketOldal ? THREE.DoubleSide : THREE.FrontSide,
    map: kep.szin,
  });
  anyag.userData.anyagKep = eszkozId;
  anyag.userData.ismetlesMm = { szelesseg: meret.szelessegMm, magassag: meret.magassagMm };
  if (rajz?.irany) anyag.userData.lapIrany = rajz.irany;
  lerakasAnyagra(anyag, rajz?.minta ?? "HALO", meret);
  return anyag;
}

/** A feltöltött képek betöltése. Hiányzó kép kimarad, a nézet ettől nem áll meg. */
export async function anyagKepekTolt(
  sorok: readonly { id: number; anyagSzelessegMm?: number | null; anyagMagassagMm?: number | null }[],
): Promise<void> {
  const kell = new Set<number>();
  for (const sor of sorok) {
    const szel = sor.anyagSzelessegMm;
    const mag = sor.anyagMagassagMm;
    if (!(sor.id > 0) || !(typeof szel === "number" && szel > 0 && typeof mag === "number" && mag > 0)) {
      if (kepek.has(sor.id)) anyagKepTorol(sor.id);
      continue;
    }
    kell.add(sor.id);
    await egyKep(sor.id, szel, mag);
  }
  for (const id of [...kepek.keys()]) {
    if (!kell.has(id)) anyagKepTorol(id);
  }
}

async function egyKep(id: number, szelessegMm: number, magassagMm: number): Promise<void> {
  if (!(id > 0)) return;
  try {
    const valasz = await fetch(`/api/eszkoz-anyag?id=${id}`, { cache: "no-store" });
    if (!valasz.ok) return;
    const blob = await valasz.blob();
    const url = URL.createObjectURL(blob);
    try {
      const kep = await kepElem(url);
      anyagKepBeallit(id, new THREE.Texture(kep), { szelessegMm, magassagMm });
    } finally {
      URL.revokeObjectURL(url);
    }
  } catch {
    // A hiányzó kép sík színt vagy rajzolt mintát hagy.
  }
}

function kepElem(url: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const kep = new Image();
    kep.onload = () => resolve(kep);
    kep.onerror = () => reject(new Error("anyagkep"));
    kep.src = url;
  });
}

