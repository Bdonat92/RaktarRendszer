/**
 * Az eszköz anyaga. A mintát a program állítja elő, letöltött kép nélkül.
 * Az ismétlés milliméter: nagyításkor a minta a falon marad, nem a képernyőn nő.
 * Ismeretlen kulcs sík szín, nem dob. Üres lista sík színt hagy.
 */
import * as THREE from "three";
import { fodemRetegekOf } from "../fodem";
import { helyisegMezoEszkozId, lerakasAnyagra, lerakasMeret } from "../felulet";
import type { LapIrany, LerakasMinta } from "../felulet";
import type { BuildingModel, Room, Wall } from "../../model/types";

export interface BurkolatRajz {
  minta?: LerakasMinta | null;
  irany?: LapIrany | null;
}

export const TEXTURA_KULCSOK = ["vakolat", "festek", "csempe", "parketta", "tegla", "fa", "fem"] as const;

export type TexturaKulcs = (typeof TEXTURA_KULCSOK)[number];

export interface TexturaMinta {
  kulcs: TexturaKulcs;
  nev: string;
  /** Egy ismétlés milliméterben. A fa első száma a bútorlap szélessége mentén fut. */
  szelessegMm: number;
  magassagMm: number;
  erdesseg: number;
  /** 0 matt. A csempe enyhén, a fém visszafogottan tükröz. */
  femesseg: number;
  normal: number;
}

export const TEXTURA_VALASZTEK: readonly TexturaMinta[] = [
  { kulcs: "vakolat", nev: "Vakolat", szelessegMm: 8, magassagMm: 8, erdesseg: 0.85, femesseg: 0, normal: 0.85 },
  { kulcs: "festek", nev: "Festék", szelessegMm: 180, magassagMm: 180, erdesseg: 0.9, femesseg: 0, normal: 0.22 },
  { kulcs: "csempe", nev: "Csempe", szelessegMm: 300, magassagMm: 300, erdesseg: 0.25, femesseg: 0.08, normal: 0.7 },
  { kulcs: "parketta", nev: "Parketta", szelessegMm: 180, magassagMm: 1200, erdesseg: 0.45, femesseg: 0.02, normal: 0.45 },
  { kulcs: "tegla", nev: "Tégla", szelessegMm: 250, magassagMm: 65, erdesseg: 0.8, femesseg: 0, normal: 0.8 },
  { kulcs: "fa", nev: "Fa", szelessegMm: 900, magassagMm: 70, erdesseg: 0.5, femesseg: 0.02, normal: 0.4 },
  { kulcs: "fem", nev: "Fém", szelessegMm: 70, magassagMm: 3, erdesseg: 0.3, femesseg: 0.45, normal: 0.35 },
];

const TABLA = new Map<TexturaKulcs, TexturaMinta>(TEXTURA_VALASZTEK.map((minta) => [minta.kulcs, minta]));

const KEPMERET = 128;
const SIK_ERDESSEG = 0.86;

interface TexturaKep {
  szin: THREE.DataTexture;
  normal: THREE.DataTexture;
}

const kepek = new Map<TexturaKulcs, TexturaKep>();

/** Ismert kulcs, különben null. Nem dob. */
export function texturaKulcs(value: unknown): TexturaKulcs | null {
  if (typeof value !== "string") return null;
  const kulcs = value.trim().toLowerCase();
  return TABLA.has(kulcs as TexturaKulcs) ? kulcs as TexturaKulcs : null;
}

export function texturaMinta(kulcs: TexturaKulcs): TexturaMinta {
  return TABLA.get(kulcs)!;
}

export interface TexturaForras {
  eszkozTexturak?: readonly { eszkozId: number; textura: string | null }[] | null;
}

export interface KatalogusTextura {
  id: number;
  textura?: string | null;
}

/**
 * A dokumentum sora felülírja a katalógust. A sor nullja vagy ismeretlen kulcsa
 * sík szín: a katalógus nem jön vissza. Hiányzó sor a katalógus kulcsa, ha van.
 */
export function texturaEszkozre(
  model: TexturaForras,
  eszkozId: number | null | undefined,
  katalogus?: readonly KatalogusTextura[],
): TexturaKulcs | null {
  if (typeof eszkozId !== "number" || !Number.isFinite(eszkozId)) return null;
  const lista = model.eszkozTexturak;
  if (Array.isArray(lista)) {
    const sor = lista.find((item) => item && item.eszkozId === eszkozId);
    if (sor) return texturaKulcs(sor.textura);
  }
  const kat = katalogus?.find((item) => item.id === eszkozId);
  return texturaKulcs(kat?.textura);
}

/**
 * A nézet másolata. A katalógus kulcsa csak ott kerül bele, ahol a dokumentum
 * nem döntött. A mentett modell nem változik.
 */
export function texturaNezet<T extends BuildingModel>(model: T, katalogus?: readonly KatalogusTextura[]): T {
  if (!katalogus || katalogus.length === 0) return model;
  const foglalt = new Set((model.eszkozTexturak ?? []).map((sor) => sor.eszkozId));
  const extra: { eszkozId: number; textura: TexturaKulcs }[] = [];
  for (const sor of katalogus) {
    if (foglalt.has(sor.id)) continue;
    const kulcs = texturaKulcs(sor.textura);
    if (!kulcs) continue;
    extra.push({ eszkozId: sor.id, textura: kulcs });
  }
  if (extra.length === 0) return model;
  return { ...model, eszkozTexturak: [...(model.eszkozTexturak ?? []), ...extra] };
}

/** A járófelület eszköze: a födém teteje, különben a padlóburkolat. */
export function jaroFeluletEszkozId(model: BuildingModel, room: Room): number | null {
  const retegek = fodemRetegekOf(model.fodemRetegek, room.id);
  for (let index = retegek.length - 1; index >= 0; index -= 1) {
    const reteg = retegek[index];
    if (!(reteg.thicknessMm > 0)) continue;
    return typeof reteg.eszkozId === "number" && Number.isFinite(reteg.eszkozId) ? reteg.eszkozId : null;
  }
  return helyisegMezoEszkozId(model, room.id, "PADLOBURKOLAT");
}

/**
 * A séta belső fala. Van festék: annak a mintája, kulcs nélkül sík festék.
 * Nincs festék: a fal eszközének mintája.
 */
/** A séta belső falának eszköze. Festék, különben a fal saját eszköze. */
export function falAnyagEszkozId(model: BuildingModel, room: Room, wall: Wall): number | null {
  const sajat = model.surfaces.find((surface) => (
    surface.roomId === room.id
    && surface.kind === "FAL"
    && surface.wallId === wall.id
    && surface.discipline === "FESTES"
  ));
  const kiosztas = helyisegMezoEszkozId(model, room.id, "FALFESTEK");
  if (sajat || kiosztas != null) {
    const festek = sajat?.eszkozId ?? kiosztas;
    return typeof festek === "number" && Number.isFinite(festek) ? festek : null;
  }
  return typeof wall.eszkozId === "number" && Number.isFinite(wall.eszkozId) ? wall.eszkozId : null;
}

export function falTexturaKulcs(model: BuildingModel, room: Room, wall: Wall): TexturaKulcs | null {
  const sajat = model.surfaces.find((surface) => (
    surface.roomId === room.id
    && surface.kind === "FAL"
    && surface.wallId === wall.id
    && surface.discipline === "FESTES"
  ));
  const kiosztas = helyisegMezoEszkozId(model, room.id, "FALFESTEK");
  if (sajat || kiosztas != null) {
    const festek = sajat?.eszkozId ?? kiosztas;
    return texturaEszkozre(model, festek);
  }
  return texturaEszkozre(model, wall.eszkozId);
}

/**
 * Sík szín, ha a kulcs hiányzik vagy ismeretlen. Különben a minta, az érdesség
 * és a világos-sötét különbségből készült normál. A geometria UV-ja milliméter.
 */
export function anyagTexturaval(
  geometry: THREE.BufferGeometry,
  szin: number,
  kulcs: unknown,
  ketOldal: boolean,
  mmPerEgyseg = 1,
  rajz?: BurkolatRajz | null,
): THREE.MeshStandardMaterial {
  const ismert = texturaKulcs(kulcs);
  const anyag = new THREE.MeshStandardMaterial({
    color: szin,
    roughness: ismert ? texturaMinta(ismert).erdesseg : SIK_ERDESSEG,
    metalness: ismert ? texturaMinta(ismert).femesseg : 0,
    side: ketOldal ? THREE.DoubleSide : THREE.FrontSide,
  });
  if (!ismert) return anyag;
  const minta = texturaMinta(ismert);
  const meret = lerakasMeret(minta.szelessegMm, minta.magassagMm, rajz?.irany ?? null);
  texturaGeometriara(geometry, ismert, mmPerEgyseg, rajz);
  const kep = texturaKep(ismert);
  anyag.map = kep.szin;
  anyag.normalMap = kep.normal;
  anyag.normalScale = new THREE.Vector2(minta.normal, minta.normal);
  anyag.userData.textura = ismert;
  anyag.userData.ismetlesMm = { szelesseg: meret.szelessegMm, magassag: meret.magassagMm };
  if (rajz?.irany) anyag.userData.lapIrany = rajz.irany;
  lerakasAnyagra(anyag, rajz?.minta ?? "HALO", meret);
  return anyag;
}

/** A csúcs UV-ja a felület millimétere / az ismétlés. A fa U tengelye a lap szélessége. */
export function texturaGeometriara(
  geometry: THREE.BufferGeometry,
  kulcs: TexturaKulcs,
  mmPerEgyseg = 1,
  rajz?: BurkolatRajz | null,
): void {
  if (!geometry.getAttribute("normal")) geometry.computeVertexNormals();
  const minta = texturaMinta(kulcs);
  const meret = lerakasMeret(minta.szelessegMm, minta.magassagMm, rajz?.irany ?? null);
  uvMillimeterre(geometry, meret.szelessegMm, meret.magassagMm, mmPerEgyseg);
  if (!geometry.index && geometry.getAttribute("position")) {
    const db = geometry.getAttribute("position").count;
    const index = new Uint32Array(db);
    for (let i = 0; i < db; i += 1) index[i] = i;
    geometry.setIndex(new THREE.BufferAttribute(index, 1));
  }
  if (geometry.index && geometry.getAttribute("position") && geometry.getAttribute("normal") && geometry.getAttribute("uv")) {
    geometry.computeTangents();
  }
}

export function uvMillimeterre(
  geometry: THREE.BufferGeometry,
  szelessegMm: number,
  magassagMm: number,
  mmPerEgyseg = 1,
): void {
  const pos = geometry.getAttribute("position");
  const normal = geometry.getAttribute("normal");
  if (!pos || !normal || !(szelessegMm > 0) || !(magassagMm > 0)) return;
  const uv = new Float32Array(pos.count * 2);
  const egyseg = Number.isFinite(mmPerEgyseg) && mmPerEgyseg > 0 ? mmPerEgyseg : 1;
  for (let i = 0; i < pos.count; i += 1) {
    const x = pos.getX(i) * egyseg;
    const y = pos.getY(i) * egyseg;
    const z = pos.getZ(i) * egyseg;
    const nx = Math.abs(normal.getX(i));
    const ny = Math.abs(normal.getY(i));
    const nz = Math.abs(normal.getZ(i));
    let u: number;
    let v: number;
    if (ny >= nx && ny >= nz) {
      u = x / szelessegMm;
      v = z / magassagMm;
    } else if (nx >= nz) {
      u = z / szelessegMm;
      v = y / magassagMm;
    } else {
      u = x / szelessegMm;
      v = y / magassagMm;
    }
    uv[i * 2] = u;
    uv[i * 2 + 1] = v;
  }
  geometry.setAttribute("uv", new THREE.BufferAttribute(uv, 2));
}

function texturaKep(kulcs: TexturaKulcs): TexturaKep {
  const kesz = kepek.get(kulcs);
  if (kesz) return kesz;
  const szinAdat = new Uint8Array(KEPMERET * KEPMERET * 4);
  const lum = new Float32Array(KEPMERET * KEPMERET);
  for (let y = 0; y < KEPMERET; y += 1) {
    for (let x = 0; x < KEPMERET; x += 1) {
      const ertek = Math.max(0, Math.min(255, mintaPixel(kulcs, x, y)));
      const i = y * KEPMERET + x;
      const c = i * 4;
      szinAdat[c] = ertek;
      szinAdat[c + 1] = ertek;
      szinAdat[c + 2] = ertek;
      szinAdat[c + 3] = 255;
      lum[i] = ertek;
    }
  }
  const normalAdat = normalAVilagosbol(lum);
  const szin = adatKep(szinAdat, THREE.SRGBColorSpace);
  const normal = adatKep(normalAdat, THREE.NoColorSpace);
  const par = { szin, normal };
  kepek.set(kulcs, par);
  return par;
}

function adatKep(adat: Uint8Array, colorSpace: THREE.ColorSpace): THREE.DataTexture {
  const buffer = new ArrayBuffer(adat.byteLength);
  const masolat = new Uint8Array(buffer);
  masolat.set(adat);
  const kep = new THREE.DataTexture(masolat, KEPMERET, KEPMERET);
  kep.wrapS = THREE.RepeatWrapping;
  kep.wrapT = THREE.RepeatWrapping;
  kep.magFilter = THREE.LinearFilter;
  kep.minFilter = THREE.LinearMipmapLinearFilter;
  kep.generateMipmaps = true;
  kep.colorSpace = colorSpace;
  kep.needsUpdate = true;
  return kep;
}

/** A minta világos-sötét lépése a normál. A széleken átfordul, hogy az ismétlés ne üssön varratot. */
function normalAVilagosbol(lum: Float32Array): Uint8Array {
  const adat = new Uint8Array(KEPMERET * KEPMERET * 4);
  const ero = 2.4;
  for (let y = 0; y < KEPMERET; y += 1) {
    for (let x = 0; x < KEPMERET; x += 1) {
      const bal = lum[y * KEPMERET + ((x + KEPMERET - 1) % KEPMERET)];
      const jobb = lum[y * KEPMERET + ((x + 1) % KEPMERET)];
      const fent = lum[((y + KEPMERET - 1) % KEPMERET) * KEPMERET + x];
      const lent = lum[((y + 1) % KEPMERET) * KEPMERET + x];
      const nx = (bal - jobb) * ero;
      const ny = (fent - lent) * ero;
      const nz = 48;
      const hossza = Math.hypot(nx, ny, nz) || 1;
      const i = (y * KEPMERET + x) * 4;
      adat[i] = Math.round((nx / hossza) * 127.5 + 127.5);
      adat[i + 1] = Math.round((ny / hossza) * 127.5 + 127.5);
      adat[i + 2] = Math.round((nz / hossza) * 127.5 + 127.5);
      adat[i + 3] = 255;
    }
  }
  return adat;
}

function mintaPixel(kulcs: TexturaKulcs, x: number, y: number): number {
  const n = KEPMERET;
  if (kulcs === "csempe") {
    const margo = n * 0.045;
    const fugaban = x < margo || y < margo || x >= n - margo || y >= n - margo;
    return fugaban ? 72 : 214 + sima(x / 16, y / 16) * 26;
  }
  if (kulcs === "tegla") {
    const fugaban = x < n * 0.06 || y < n * 0.14 || x >= n - n * 0.04;
    return fugaban ? 86 : 176 + sima(x / 12, y / 8) * 34;
  }
  if (kulcs === "parketta") {
    const el = x < n * 0.035 || x >= n - n * 0.035;
    const erezet = Math.sin((y / n) * Math.PI * 8 + sima(x / 24, y / 10) * 4);
    return el ? 68 : 162 + erezet * 26 + sima(x / 14, y / 30) * 14;
  }
  if (kulcs === "vakolat") {
    return 168 + sima(x / 2.1, y / 2.1) * 52 + hash(x, y) * 22;
  }
  if (kulcs === "festek") {
    return 228 + sima(x / 28, y / 28) * 18;
  }
  if (kulcs === "fa") {
    const gyuru = Math.sin((y / n) * Math.PI * 7 + sima(x / 36, y / 8) * 3);
    return 148 + gyuru * 34 + sima(x / 18, y / 14) * 12;
  }
  const szal = Math.sin((y / n) * Math.PI * 42);
  return 158 + szal * 24 + hash(x, y) * 10;
}

function hash(x: number, y: number): number {
  const n = Math.sin(x * 127.1 + y * 311.7) * 43758.5453;
  return n - Math.floor(n);
}

function sima(x: number, y: number): number {
  const x0 = Math.floor(x);
  const y0 = Math.floor(y);
  const tx = x - x0;
  const ty = y - y0;
  const sx = tx * tx * (3 - 2 * tx);
  const sy = ty * ty * (3 - 2 * ty);
  const a = hash(x0, y0);
  const b = hash(x0 + 1, y0);
  const c = hash(x0, y0 + 1);
  const d = hash(x0 + 1, y0 + 1);
  return a + (b - a) * sx + (c - a) * sy + (a - b - c + d) * sx * sy;
}
