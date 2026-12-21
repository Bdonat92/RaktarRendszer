/**
 * Padlóburkolat lerakása. A mennyiség, a m² és az ár ettől nem függ.
 * Hiányzó mező: egyenes rakás, a lap a katalógus szélesség–magasság tengelyén.
 * schemaVersion marad 1.
 */
import type * as THREE from "three";
import type { BuildingModel, HelyisegKiosztas } from "../../model/types";

export type LerakasMinta = "HALO" | "KOTES" | "HARMAD";
/** A lap hosszanti oldala a helyiség X vagy Y tengelye felé fut. */
export type LapIrany = "X" | "Y";

export interface PadloLerakas {
  minta: LerakasMinta;
  /** Hiányzik: a régi nézet, szélesség az X, magasság a Z tengelyen. */
  irany: LapIrany | null;
}

export interface LerakasMeret {
  szelessegMm: number;
  magassagMm: number;
}

const MINTAK: ReadonlySet<string> = new Set(["HALO", "KOTES", "HARMAD"]);
const IRANYOK: ReadonlySet<string> = new Set(["X", "Y"]);

export const LERAKAS_VALASZTEK: readonly { ertek: LerakasMinta; cimke: string }[] = [
  { ertek: "HALO", cimke: "Háló" },
  { ertek: "KOTES", cimke: "Kötés" },
  { ertek: "HARMAD", cimke: "1/3 eltolás" },
];

export const LAP_IRANY_VALASZTEK: readonly { ertek: LapIrany; cimke: string }[] = [
  { ertek: "X", cimke: "Hosszanti oldal X irányban" },
  { ertek: "Y", cimke: "Hosszanti oldal Y irányban" },
];

export function lerakasMinta(value: unknown): LerakasMinta | null {
  if (typeof value !== "string") return null;
  const kulcs = value.trim().toUpperCase();
  return MINTAK.has(kulcs) ? kulcs as LerakasMinta : null;
}

export function lapIrany(value: unknown): LapIrany | null {
  if (typeof value !== "string") return null;
  const kulcs = value.trim().toUpperCase();
  return IRANYOK.has(kulcs) ? kulcs as LapIrany : null;
}

/** Hiányzó vagy ismeretlen minta: háló. Hiányzó irány: a régi tengely. Nem dob. */
export function padloLerakas(model: BuildingModel, roomId: string): PadloLerakas {
  const sor = model.helyisegKiosztas?.find((item) => item.roomId === roomId);
  return {
    minta: lerakasMinta(sor?.padloLerakas) ?? "HALO",
    irany: lapIrany(sor?.padloLapIrany),
  };
}

/**
 * A következő sor eltolása, 0..1. A sor a lap kis oldalán lép.
 * Háló: 0. Kötés: fél lap. 1/3: a sor indexe modulo 3, harmadokban.
 */
export function lerakasSorEltolas(minta: LerakasMinta, sor: number): number {
  if (!Number.isFinite(sor)) return 0;
  const index = Math.floor(sor);
  if (minta === "KOTES") return modulo(index, 2) * 0.5;
  if (minta === "HARMAD") return modulo(index, 3) / 3;
  return 0;
}

/**
 * A kis oldal UV tengelye. U a szélesség, V a magasság.
 * Ha a magasság a rövidebb, a kis oldal a V. Négyzetnél és hiányzó méretnél U.
 */
export function lerakasKisOldalTengely(
  szelessegMm?: number | null,
  magassagMm?: number | null,
): "U" | "V" {
  if (typeof szelessegMm === "number" && typeof magassagMm === "number"
    && szelessegMm > 0 && magassagMm > 0 && magassagMm < szelessegMm) {
    return "V";
  }
  return "U";
}

/**
 * A töredék UV a választott mintával. A sor a lap kis oldalán lép,
 * a kötés és az 1/3 a hosszú oldalon tolja a következő sort.
 * Méret nélkül a kis oldal az U, a sorváltás a V tengelyen tol.
 */
export function lerakasMintaUv(
  u: number,
  v: number,
  minta: LerakasMinta,
  meret?: LerakasMeret | null,
): { u: number; v: number } {
  const tengely = lerakasKisOldalTengely(meret?.szelessegMm, meret?.magassagMm);
  if (tengely === "V") return { u: u + lerakasSorEltolas(minta, v), v };
  return { u, v: v + lerakasSorEltolas(minta, u) };
}

/**
 * Irány nélkül a katalógus szélessége az U, a magassága a V.
 * Iránnyal a hosszanti oldal az X vagy az Y felé fut.
 */
export function lerakasMeret(szelessegMm: number, magassagMm: number, irany: LapIrany | null): LerakasMeret {
  if (!(szelessegMm > 0) || !(magassagMm > 0)) return { szelessegMm, magassagMm };
  if (irany !== "X" && irany !== "Y") return { szelessegMm, magassagMm };
  const hossz = Math.max(szelessegMm, magassagMm);
  const rovid = Math.min(szelessegMm, magassagMm);
  if (irany === "X") return { szelessegMm: hossz, magassagMm: rovid };
  return { szelessegMm: rovid, magassagMm: hossz };
}

/** A felület választó alapértéke, ha a terv még nem mentett irányt. */
export function alapLapIrany(szelessegMm: number | null | undefined, magassagMm: number | null | undefined): LapIrany {
  if (typeof szelessegMm === "number" && typeof magassagMm === "number" && szelessegMm > magassagMm) return "X";
  return "Y";
}

export function irPadloLerakas(
  model: BuildingModel,
  roomId: string,
  patch: { minta?: LerakasMinta | null; irany?: LapIrany | null },
): BuildingModel {
  if (!roomId) return model;
  const lista = (model.helyisegKiosztas ?? []).map((sor) => ({ ...sor }));
  const index = lista.findIndex((sor) => sor.roomId === roomId);
  const sor: HelyisegKiosztas = index >= 0 ? { ...lista[index] } : { roomId };
  if (patch.minta !== undefined) {
    const minta = patch.minta == null ? null : lerakasMinta(patch.minta);
    if (patch.minta != null && minta == null) return model;
    if (minta == null || minta === "HALO") delete sor.padloLerakas;
    else sor.padloLerakas = minta;
  }
  if (patch.irany !== undefined) {
    const irany = patch.irany == null ? null : lapIrany(patch.irany);
    if (patch.irany != null && irany == null) return model;
    if (irany == null) delete sor.padloLapIrany;
    else sor.padloLapIrany = irany;
  }
  if (index >= 0 && azonosKiosztas(lista[index], sor)) return model;
  if (kiosztasUres(sor)) {
    if (index >= 0) lista.splice(index, 1);
  } else if (index >= 0) lista[index] = sor;
  else lista.push(sor);
  if (lista.length === 0) {
    if (!model.helyisegKiosztas) return model;
    const next = { ...model };
    delete next.helyisegKiosztas;
    return next;
  }
  return { ...model, helyisegKiosztas: lista };
}

export function kiosztasUres(sor: HelyisegKiosztas): boolean {
  return sor.falFestekId == null
    && sor.mennyezetFestekId == null
    && sor.padloBurkolatId == null
    && lerakasMinta(sor.padloLerakas) == null
    && lapIrany(sor.padloLapIrany) == null;
}

/**
 * A kötés és az 1/3 a töredékben tolja el a következő sort.
 * A sor a lap kis oldalán lép, ezért a 900 mm-es végek nem maradnak egy vonalban.
 * A csúcs UV marad milliméter / lapméret, hogy a háló a régi rács legyen.
 */
export function lerakasAnyagra(
  anyag: THREE.MeshStandardMaterial,
  minta: LerakasMinta,
  meret?: LerakasMeret | null,
): void {
  anyag.userData.lerakas = minta;
  const tengely = lerakasKisOldalTengely(meret?.szelessegMm, meret?.magassagMm);
  anyag.userData.lerakasTengely = minta === "HALO" ? null : tengely;
  if (minta === "HALO") return;
  const period = minta === "KOTES" ? 2 : 3;
  const lepes = minta === "KOTES" ? 0.5 : 1 / 3;
  const kis = tengely === "V" ? "y" : "x";
  const hosszu = tengely === "V" ? "x" : "y";
  anyag.customProgramCacheKey = () => `lerakas-${minta}-${tengely}-sor`;
  anyag.onBeforeCompile = (shader) => {
    const eltolt = `
	vec2 lerakasUv = vMapUv;
	lerakasUv.${hosszu} += mod(floor(lerakasUv.${kis}), ${period}.0) * ${lepes};
`;
    shader.fragmentShader = shader.fragmentShader.replace(
      "#include <map_fragment>",
      `#ifdef USE_MAP
${eltolt}
	vec4 sampledDiffuseColor = texture2D( map, lerakasUv );
	#ifdef DECODE_VIDEO_TEXTURE
		sampledDiffuseColor = sRGBTransferEOTF( sampledDiffuseColor );
	#endif
	diffuseColor *= sampledDiffuseColor;
#endif`,
    );
    shader.fragmentShader = shader.fragmentShader.replace(
      "#include <normal_fragment_maps>",
      `#ifdef USE_NORMALMAP_OBJECTSPACE
	vec2 lerakasNormalUv = vNormalMapUv;
	lerakasNormalUv.${hosszu} += mod(floor(lerakasNormalUv.${kis}), ${period}.0) * ${lepes};
	normal = texture2D( normalMap, lerakasNormalUv ).xyz * 2.0 - 1.0;
	#ifdef FLIP_SIDED
		normal = - normal;
	#endif
	#ifdef DOUBLE_SIDED
		normal = normal * faceDirection;
	#endif
	normal = normalize( normalMatrix * normal );
#elif defined( USE_NORMALMAP_TANGENTSPACE )
	vec2 lerakasNormalUv = vNormalMapUv;
	lerakasNormalUv.${hosszu} += mod(floor(lerakasNormalUv.${kis}), ${period}.0) * ${lepes};
	vec3 mapN = texture2D( normalMap, lerakasNormalUv ).xyz * 2.0 - 1.0;
	mapN.xy *= normalScale;
	normal = normalize( tbn * mapN );
#elif defined( USE_BUMPMAP )
	normal = perturbNormalArb( - vViewPosition, normal, dHdxy_fwd(), faceDirection );
#endif`,
    );
  };
  anyag.needsUpdate = true;
}

function modulo(value: number, oszto: number): number {
  return ((value % oszto) + oszto) % oszto;
}

function azonosKiosztas(a: HelyisegKiosztas, b: HelyisegKiosztas): boolean {
  return a.roomId === b.roomId
    && a.falFestekId === b.falFestekId
    && a.mennyezetFestekId === b.mennyezetFestekId
    && a.padloBurkolatId === b.padloBurkolatId
    && a.padloLerakas === b.padloLerakas
    && a.padloLapIrany === b.padloLapIrany;
}
