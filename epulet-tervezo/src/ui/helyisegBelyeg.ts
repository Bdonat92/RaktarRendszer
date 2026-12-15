/**
 * A zárt helyiség bélyege a terv közepén és a lapon.
 * Három sor: név, a helyiségmodul területe, a szint belmagassága.
 * Nem mennyiség: a kimutatás sorait nem bővíti.
 */
import { szintBelmagassagMm } from "../bim/szint";

export function helyisegBelyegSorok(
  nev: string | null | undefined,
  teruletM2: number,
  belmagassagMm?: number,
): [string, string, string] {
  const cim = typeof nev === "string" && nev.trim() ? nev.trim() : "Helyiség 1";
  const terulet = Number.isFinite(teruletM2) ? teruletM2 : 0;
  const magas = szintBelmagassagMm(typeof belmagassagMm === "number" ? { belmagassagMm } : undefined);
  return [cim, `${terulet.toFixed(2)} m²`, `${Math.round(magas)} mm`];
}
