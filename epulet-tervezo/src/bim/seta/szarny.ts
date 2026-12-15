/**
 * Az ajtószárny a séta nézete. A tok és a spaletta a helyén marad.
 * A szög nem mennyiség, nem történeti lépés, és a lap ajtónyitási jelét nem írja.
 * Az ablaknak nincs szárnya.
 */
import * as THREE from "three";

/** A szárny vastagsága. A tok vastagsága ettől külön marad. */
export const SZARNY_VASTAGSAG_MM = 40;

/** Nyitva a szárny ennyit fordul a pánt körül, a helyiség felé. */
export const SZARNY_NYITOTT_RAD = Math.PI / 2;

export interface SzarnyTok {
  x: number;
  y: number;
  z: number;
  rotY: number;
  szelesMm: number;
  magasMm: number;
  /** A tok vastagsága a fal normálja mentén. */
  melyMm: number;
}

export interface SzarnyHely {
  /** A pánt a nyílás elején, a tok helyiség felőli élén. */
  pantX: number;
  pantY: number;
  pantZ: number;
  /** A fal forgása, plusz a nyitás. Zárva a falé, nyitva attól 90°. */
  rotY: number;
  /** A szárny közepe a pánt helyi terében. A pánt forgatása viszi. */
  lapX: number;
  lapZ: number;
  szelesMm: number;
  magasMm: number;
  vastagsagMm: number;
  /** 0 zárt. Nyitva a helyiség felé, előjele a belső oldal. */
  szogY: number;
}

/**
 * Zárva a szárny a tok síkjában van: a helyiség felőli lapja a toké,
 * a közepe csak a fal normálja mentén tér el, a forgása a toké.
 * Nyitva a pánt körül 90°-ot fordul a helyiség felé. A faltestbe nem megy:
 * a szabad él a belső oldalra lendül, a pánt a tok élén marad.
 */
export function ajtoSzarnyHely(tok: SzarnyTok, irany: 1 | -1, nyitva: boolean): SzarnyHely {
  const vastag = SZARNY_VASTAGSAG_MM;
  const szeles = tok.szelesMm;
  const szogY = nyitva ? -irany * SZARNY_NYITOTT_RAD : 0;
  const cos = Math.cos(tok.rotY);
  const sin = Math.sin(tok.rotY);
  const helyiX = -szeles / 2;
  const helyiZ = irany * (tok.melyMm / 2);
  return {
    pantX: tok.x + cos * helyiX + sin * helyiZ,
    pantY: tok.y,
    pantZ: tok.z - sin * helyiX + cos * helyiZ,
    rotY: tok.rotY + szogY,
    lapX: szeles / 2,
    lapZ: -irany * (vastag / 2),
    szelesMm: szeles,
    magasMm: tok.magasMm,
    vastagsagMm: vastag,
    szogY,
  };
}

/** Ajtóra kattintás vált. Ablak, üres találat és ismeretlen cél a kapott készlet. */
export function szarnyValt(nyitva: ReadonlySet<string>, openingId: string | null): ReadonlySet<string> {
  if (!openingId) return nyitva;
  const next = new Set(nyitva);
  if (next.has(openingId)) next.delete(openingId);
  else next.add(openingId);
  return next;
}

export interface SzarnyTalalat {
  szerep?: unknown;
  kind?: unknown;
  openingId?: unknown;
}

/**
 * A sugár első ajtószárnya nyílik. Ablak találatnál megáll: ablakszárny nincs.
 * A tok és a kivágás nem szárny, a sugár mögöttük még elérheti a lapot.
 */
export function szarnyATalalatbol(talalatok: readonly SzarnyTalalat[]): string | null {
  for (const talalat of talalatok) {
    if (talalat.kind === "ABLAK") return null;
    if (
      talalat.szerep === "szarny"
      && talalat.kind === "AJTO"
      && typeof talalat.openingId === "string"
      && talalat.openingId.length > 0
    ) {
      return talalat.openingId;
    }
  }
  return null;
}

/** A séta és a Bemutató ugyanazt hívja. Ablakra a készlet változatlan. */
export function szarnyKattintas(
  nyitva: ReadonlySet<string>,
  talalatok: readonly SzarnyTalalat[],
): ReadonlySet<string> {
  return szarnyValt(nyitva, szarnyATalalatbol(talalatok));
}

/** A kamera sugarának találatai, a közelitől. Az ablak a láncban megállítja. */
export function szarnySugar(
  root: THREE.Object3D,
  camera: THREE.Camera,
  ndcX: number,
  ndcY: number,
): string | null {
  const raycaster = new THREE.Raycaster();
  raycaster.setFromCamera(new THREE.Vector2(ndcX, ndcY), camera);
  root.updateWorldMatrix(true, true);
  const hits = raycaster.intersectObject(root, true);
  const adatok: SzarnyTalalat[] = [];
  for (const hit of hits) {
    let node: THREE.Object3D | null = hit.object;
    while (node && node !== root.parent) {
      adatok.push(node.userData);
      node = node.parent;
    }
  }
  return szarnyATalalatbol(adatok);
}
