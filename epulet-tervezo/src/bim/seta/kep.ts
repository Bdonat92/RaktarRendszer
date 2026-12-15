/**
 * A séta pillanatnyi kamerájának a képe. A kép a saját Three.js jelenetből jön.
 * A mentés nem modell, nem quantityLines, és nem történeti lépés.
 */
import { setaKameraAllas, type SetaKamera, type SetaKameraAllas } from "./seta";

/** A helyiség nevéből fájlnév, például Nappali → nappali.png. */
export function setaKepFajlnev(helyisegNev: string): string {
  const slug = helyisegNev
    .trim()
    .toLowerCase()
    .replace(/á/g, "a")
    .replace(/é/g, "e")
    .replace(/í/g, "i")
    .replace(/ó|ö|ő/g, "o")
    .replace(/ú|ü|ű/g, "u")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  return `${slug || "helyiseg"}.png`;
}

/**
 * A kapott PNG a séta kamerájának a képe. A függvény a bájtokat nem cseréli ki,
 * és semmit nem ír a modellbe.
 */
export function setaKep(bemenet: {
  kamera: SetaKamera;
  helyisegNev: string;
  png: string;
}): { fajlnev: string; png: string; allas: SetaKameraAllas } {
  return {
    fajlnev: setaKepFajlnev(bemenet.helyisegNev),
    png: bemenet.png,
    allas: setaKameraAllas(bemenet.kamera),
  };
}
