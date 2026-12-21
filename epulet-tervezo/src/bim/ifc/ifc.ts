/**
 * A terv IFC2x3 STEP szövege (ISO-10303-21), kézzel összerakva.
 * Nincs ifc.js és nincs web-ifc. A hossz mértékegysége milliméter.
 * A schemaVersion és a quantityLines érintetlen: ez letöltés, nem árazás.
 */

import type { ButorKind } from "../butor/model";
import { fodemRetegekOf, fodemTeherhordoMm } from "../fodem";
import { wallSegments, type WallSegment } from "../../model/geometry";
import { roofBaseMm, roofPlanRect, roomsForRoof } from "../../model/roof";
import { detectRooms } from "../../model/rooms";
import type { BuildingModel, Point, Room } from "../../model/types";

/**
 * A szint megjelenített nevéből fájlnév.
 * Ékezet nélkül, kisbetű, a szóköz és az írásjel kötőjel. Üres név: szint.ifc.
 * Földszint → foldszint.ifc, Emelet → emelet.ifc, 1. emelet → 1-emelet.ifc.
 */
export function ifcFajlnev(szintNev: string): string {
  const slug = szintNev
    .toLowerCase()
    .replace(/á/g, "a")
    .replace(/é/g, "e")
    .replace(/í/g, "i")
    .replace(/ó|ö|ő/g, "o")
    .replace(/ú|ü|ű/g, "u")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  return `${slug || "szint"}.ifc`;
}

/** A földszint letöltése, ha a hívó nem ad szintnevet. */
export const IFC_FAJLNEV = ifcFajlnev("Földszint");

/** Födém vastagsága, ha a zárt helyiség padlója lesz az IFCSLAB. */
const FODEM_VASTAGSAG_MM = 200;

const GUID_ABC = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_$";

const BUTOR_NEV: Record<ButorKind, string> = {
  AGY: "Agy",
  KANAPE: "Kanape",
  SZEKRENY: "Szekreny",
  LAMPATEST: "Lampatest",
  ASZTAL: "Asztal",
  SZEK: "Szek",
  KAD: "Kad",
  SAROKKAD: "Sarokkad",
  FALIWC: "FaliWc",
  ALLOWC: "AlloWc",
  ZUHANYZO: "Zuhanyozo",
  FURDOBUTOR: "Furdobutor",
  KEZMOSO: "Kezmoso",
  DUPLAKEZMOSO: "DuplaKezmoso",
  CSAP: "Csap",
  ALSOSZEKRENY: "AlsoSzekreny",
  FELSOSZEKRENY: "FelsoSzekreny",
  KAMRASZEKRENY: "KamraSzekreny",
  MUNKALAP: "Munkalap",
  MOSOGATO: "Mosogato",
  TUZHELY: "Tuzhely",
  SUTO: "Suto",
  HUTO: "Huto",
  MOSOGATOGEP: "Mosogatogep",
  PARAELSZIVO: "Paraelszivo",
};

const EKEZET: Record<string, string> = {
  á: "a",
  é: "e",
  í: "i",
  ó: "o",
  ö: "o",
  ő: "o",
  ú: "u",
  ü: "u",
  ű: "u",
  Á: "A",
  É: "E",
  Í: "I",
  Ó: "O",
  Ö: "O",
  Ő: "O",
  Ú: "U",
  Ü: "U",
  Ű: "U",
};

/**
 * Az aktuális terv IFC szövege. A modellt nem írja.
 * Fal: középvonal, vastagság és magasság milliméterben.
 * Ajtó vagy ablak a fajta szerint, a falhoz kötve.
 * Zárt helyiség padlója egy födém. Tető, lépcső, pillér és bútor, ha van a modellen.
 * A szintfelirat a nézett szint neve. Ha a hívó nem adja meg, a modell neve; az is üresen Földszint.
 * A szint magassága az IFCBUILDINGSTOREY Elevation: a nézett szint padlója, milliméterben.
 * Hiányzó vagy nem véges padló: 0. A falak talpa a szinthez képest 0;
 * a szint elhelyezése teszi őket a világban a padló magasságára.
 */
export function ifcSzoveg(
  model: BuildingModel,
  fajlnev = IFC_FAJLNEV,
  szintNev?: string,
  padloszintMm = 0,
): string {
  return `${fejlec(fajlnev)}\n${osszerak(model, szintNev, padloszintMm)}\nENDSEC;\nEND-ISO-10303-21;\n`;
}

/** A megjelenített szintnév az IFC szövegben, ékezet nélkül. */
function szintFelirat(model: BuildingModel, szintNev?: string): string {
  const megadott = (szintNev ?? "").trim();
  if (megadott) return cimke(megadott, "Szint");
  return cimke(model.name, "Foldszint");
}

function fejlec(fajlnev: string): string {
  return [
    "ISO-10303-21;",
    "HEADER;",
    "FILE_DESCRIPTION(('ViewDefinition [CoordinationView]'),'2;1');",
    `FILE_NAME(${idezo(fajlnev)},'2026-12-15T00:00:00',('Epulet tervezo'),('Epulet tervezo'),'Epulet tervezo','Epulet tervezo','');`,
    "FILE_SCHEMA(('IFC2X3'));",
    "ENDSEC;",
    "DATA;",
  ].join("\n");
}

class IfcIr {
  private kov = 1;
  private readonly sorok: string[] = [];
  private guidSorszam = 1;
  owner = 0;
  fel = 0;

  ent(test: string): number {
    const id = this.kov;
    this.kov += 1;
    this.sorok.push(`#${id}=${test};`);
    return id;
  }

  guid(): string {
    const sorszam = this.guidSorszam;
    this.guidSorszam += 1;
    return ifcGuid(sorszam);
  }

  szoveg(): string {
    return this.sorok.join("\n");
  }

  pont2(x: number, y: number): number {
    return this.ent(`IFCCARTESIANPOINT((${szam(x)},${szam(y)}))`);
  }

  pont3(x: number, y: number, z: number): number {
    return this.ent(`IFCCARTESIANPOINT((${szam(x)},${szam(y)},${szam(z)}))`);
  }

  irany2(x: number, y: number): number {
    return this.ent(`IFCDIRECTION((${szam(x)},${szam(y)}))`);
  }

  irany3(x: number, y: number, z: number): number {
    return this.ent(`IFCDIRECTION((${szam(x)},${szam(y)},${szam(z)}))`);
  }

  axis2(x: number, y: number, dx: number, dy: number): number {
    const pont = this.pont2(x, y);
    const irany = this.irany2(dx, dy);
    return this.ent(`IFCAXIS2PLACEMENT2D(#${pont},#${irany})`);
  }

  axis3(x: number, y: number, z: number, dx?: number, dy?: number): number {
    const pont = this.pont3(x, y, z);
    if (dx === undefined || dy === undefined) return this.ent(`IFCAXIS2PLACEMENT3D(#${pont},$,$)`);
    if (this.fel === 0) this.fel = this.irany3(0, 0, 1);
    const ref = this.irany3(dx, dy, 0);
    return this.ent(`IFCAXIS2PLACEMENT3D(#${pont},#${this.fel},#${ref})`);
  }

  elhelyezes(axis: number, szulo?: number): number {
    const rel = szulo == null ? "$" : `#${szulo}`;
    return this.ent(`IFCLOCALPLACEMENT(${rel},#${axis})`);
  }
}

function osszerak(model: BuildingModel, szintNev?: string, padloszintMm = 0): string {
  const ir = new IfcIr();
  const magassag = Number.isFinite(padloszintMm) ? padloszintMm : 0;
  const origo = ir.pont3(0, 0, 0);
  ir.fel = ir.irany3(0, 0, 1);
  const helyzet0 = ir.ent(`IFCAXIS2PLACEMENT3D(#${origo},$,$)`);
  const vilag = ir.elhelyezes(helyzet0);
  const szemely = ir.ent(`IFCPERSON($,'Tervezo',$,$,$,$,$,$)`);
  const szervezet = ir.ent(`IFCORGANIZATION($,'Epulet tervezo',$,$,$)`);
  const szemelySzervezet = ir.ent(`IFCPERSONANDORGANIZATION(#${szemely},#${szervezet},$)`);
  const alkalmazas = ir.ent(`IFCAPPLICATION(#${szervezet},'0.1','Epulet tervezo','EpuletTervezo')`);
  ir.owner = ir.ent(`IFCOWNERHISTORY(#${szemelySzervezet},#${alkalmazas},$,.ADDED.,$,$,$,0)`);
  const kontextus = ir.ent(`IFCGEOMETRICREPRESENTATIONCONTEXT($,'Model',3,1.E-05,#${helyzet0},$)`);
  const hossz = ir.ent(`IFCSIUNIT(*,.LENGTHUNIT.,.MILLI.,.METRE.)`);
  const szog = ir.ent(`IFCSIUNIT(*,.PLANEANGLEUNIT.,$,.RADIAN.)`);
  const egysegek = ir.ent(`IFCUNITASSIGNMENT((#${hossz},#${szog}))`);
  const felirat = szintFelirat(model, szintNev);
  const projekt = ir.ent(
    `IFCPROJECT('${ir.guid()}',#${ir.owner},${idezo(cimke(model.name, felirat))},$,$,$,$,(#${kontextus}),#${egysegek})`,
  );
  const telek = ir.ent(`IFCSITE('${ir.guid()}',#${ir.owner},'Telek',$,$,#${vilag},$,$,.ELEMENT.,$,$,$,$,$)`);
  const epulet = ir.ent(`IFCBUILDING('${ir.guid()}',#${ir.owner},'Epulet',$,$,#${vilag},$,$,.ELEMENT.,$,$,$)`);
  const szintAxis = magassag === 0 ? helyzet0 : ir.axis3(0, 0, magassag);
  const szintHely = ir.elhelyezes(szintAxis, vilag);
  const elemekHely = ir.elhelyezes(helyzet0, szintHely);
  const szint = ir.ent(
    `IFCBUILDINGSTOREY('${ir.guid()}',#${ir.owner},${idezo(felirat)},$,$,#${szintHely},$,$,.ELEMENT.,${szam(magassag)})`,
  );
  ir.ent(`IFCRELAGGREGATES('${ir.guid()}',#${ir.owner},$,$,#${projekt},(#${telek}))`);
  ir.ent(`IFCRELAGGREGATES('${ir.guid()}',#${ir.owner},$,$,#${telek},(#${epulet}))`);
  ir.ent(`IFCRELAGGREGATES('${ir.guid()}',#${ir.owner},$,$,#${epulet},(#${szint}))`);

  const szobak = detectRooms(model);
  const elemek: number[] = [];
  const falMap = falak(ir, model, kontextus, elemekHely, helyzet0, elemek);
  nyilasok(ir, model, kontextus, helyzet0, falMap, elemek, szintHely);
  fodemek(ir, model, szobak, kontextus, elemekHely, helyzet0, elemek);
  tetok(ir, model, szobak, kontextus, elemekHely, elemek);
  lepcsok(ir, model, kontextus, helyzet0, elemek, szintHely);
  pillerek(ir, model, kontextus, helyzet0, elemek, szintHely);
  butorok(ir, model, kontextus, helyzet0, elemek, szintHely);
  if (elemek.length > 0) {
    const lista = elemek.map((id) => `#${id}`).join(",");
    ir.ent(`IFCRELCONTAINEDINSPATIALSTRUCTURE('${ir.guid()}',#${ir.owner},$,$,(${lista}),#${szint})`);
  }
  return ir.szoveg();
}

function falak(
  ir: IfcIr,
  model: BuildingModel,
  kontextus: number,
  hely: number,
  helyzet0: number,
  elemek: number[],
): Map<string, number> {
  const map = new Map<string, number>();
  for (const wall of model.walls) {
    const szakaszok = wallSegments(model, wall);
    if (szakaszok.length === 0) continue;
    const pontok: Point[] = [{ x: szakaszok[0].ax, y: szakaszok[0].ay }];
    for (const szakasz of szakaszok) pontok.push({ x: szakasz.bx, y: szakasz.by });
    const testek: number[] = [];
    for (const szakasz of szakaszok) {
      const profil = teglalap(
        ir,
        (szakasz.ax + szakasz.bx) / 2,
        (szakasz.ay + szakasz.by) / 2,
        szakasz.bx - szakasz.ax,
        szakasz.by - szakasz.ay,
        szakasz.lengthMm,
        wall.thicknessMm,
      );
      if (profil == null) continue;
      const test = extrudalt(ir, profil, helyzet0, wall.heightMm);
      if (test != null) testek.push(test);
    }
    const alak = alakzat(ir, kontextus, [
      { nev: "Axis", tipus: "Curve2D", elemek: [vonal(ir, pontok, false)] },
      { nev: "Body", tipus: "SweptSolid", elemek: testek },
    ]);
    const id = termek(ir, "IFCWALLSTANDARDCASE", `Fal ${wall.id}`, hely, alak);
    falMeret(ir, id, wall.thicknessMm, wall.heightMm);
    map.set(wall.id, id);
    elemek.push(id);
  }
  return map;
}

function falMeret(ir: IfcIr, fal: number, vastagsag: number, magassag: number): void {
  const mezok: number[] = [];
  if (pozitiv(vastagsag)) mezok.push(ir.ent(`IFCPROPERTYSINGLEVALUE('Thickness',$,IFCLENGTHMEASURE(${szam(vastagsag)}),$)`));
  if (pozitiv(magassag)) mezok.push(ir.ent(`IFCPROPERTYSINGLEVALUE('Height',$,IFCLENGTHMEASURE(${szam(magassag)}),$)`));
  if (mezok.length === 0) return;
  const pset = ir.ent(`IFCPROPERTYSET('${ir.guid()}',#${ir.owner},'Pset_WallCommon',$,(${mezok.map((id) => `#${id}`).join(",")}))`);
  ir.ent(`IFCRELDEFINESBYPROPERTIES('${ir.guid()}',#${ir.owner},$,$,(#${fal}),#${pset})`);
}

function nyilasok(
  ir: IfcIr,
  model: BuildingModel,
  kontextus: number,
  helyzet0: number,
  falMap: ReadonlyMap<string, number>,
  elemek: number[],
  szintHely: number,
): void {
  for (const opening of model.openings) {
    const wall = model.walls.find((jelolt) => jelolt.id === opening.wallId);
    const szakaszok = wall ? wallSegments(model, wall) : [];
    const kozep = szakaszok.length > 0 ? nyilasKozep(szakaszok, opening.offsetMm + opening.widthMm / 2) : null;
    const axis = ir.axis3(
      kozep?.x ?? 0,
      kozep?.y ?? 0,
      Number.isFinite(opening.sillMm) ? opening.sillMm : 0,
      kozep?.dx ?? 1,
      kozep?.dy ?? 0,
    );
    const placement = ir.elhelyezes(axis, szintHely);
    const vastagsag = wall && pozitiv(wall.thicknessMm) ? wall.thicknessMm : 100;
    const testek: number[] = [];
    const profil = teglalap(ir, 0, 0, 1, 0, opening.widthMm, vastagsag);
    if (profil != null) {
      const test = extrudalt(ir, profil, helyzet0, opening.heightMm);
      if (test != null) testek.push(test);
    }
    const alak = alakzat(ir, kontextus, [{ nev: "Body", tipus: "SweptSolid", elemek: testek }]);
    const ablak = opening.kind === "ABLAK";
    const mag = pozitiv(opening.heightMm) ? szam(opening.heightMm) : "$";
    const szel = pozitiv(opening.widthMm) ? szam(opening.widthMm) : "$";
    const elem = termek(
      ir,
      ablak ? "IFCWINDOW" : "IFCDOOR",
      ablak ? `Ablak ${opening.id}` : `Ajto ${opening.id}`,
      placement,
      alak,
      `,${mag},${szel}`,
    );
    elemek.push(elem);
    const fal = falMap.get(opening.wallId);
    if (fal == null) continue;
    const nyilas = termek(ir, "IFCOPENINGELEMENT", `Nyilas ${opening.id}`, placement, alak);
    ir.ent(`IFCRELVOIDSELEMENT('${ir.guid()}',#${ir.owner},$,$,#${fal},#${nyilas})`);
    ir.ent(`IFCRELFILLSELEMENT('${ir.guid()}',#${ir.owner},$,$,#${nyilas},#${elem})`);
  }
}

/**
 * A zárt helyiség padlója egy födém. Üres modellen nincs helyiség, ezért nincs födém sem.
 * A vastagság a teherhordó rétegé. Ha ilyen réteg nincs, marad a 200 mm.
 */
function fodemek(
  ir: IfcIr,
  model: BuildingModel,
  szobak: readonly Room[],
  kontextus: number,
  hely: number,
  helyzet0: number,
  elemek: number[],
): void {
  for (const szoba of szobak) {
    if (szoba.polygon.length < 3 || !(szoba.areaM2 > 0)) continue;
    const profil = ir.ent(`IFCARBITRARYCLOSEDPROFILEDEF(.AREA.,$,#${vonal(ir, szoba.polygon, true)})`);
    const teher = fodemTeherhordoMm(fodemRetegekOf(model.fodemRetegek, szoba.id));
    const vastagsag = teher ?? FODEM_VASTAGSAG_MM;
    const test = extrudalt(ir, profil, helyzet0, vastagsag);
    const alak = alakzat(ir, kontextus, [{ nev: "Body", tipus: "SweptSolid", elemek: test == null ? [] : [test] }]);
    elemek.push(termek(ir, "IFCSLAB", `Fodem ${szoba.id}`, hely, alak, ",.FLOOR."));
  }
}

function tetok(
  ir: IfcIr,
  model: BuildingModel,
  szobak: readonly Room[],
  kontextus: number,
  hely: number,
  elemek: number[],
): void {
  for (const teto of model.roofs ?? []) {
    const kijelolt = roomsForRoof(szobak, teto.roomIds);
    const alap = roofPlanRect(kijelolt, teto.eaveMm);
    const testek: number[] = [];
    if (alap && alap.maxX - alap.minX > 0 && alap.maxY - alap.minY > 0) {
      const profil = ir.ent(
        `IFCARBITRARYCLOSEDPROFILEDEF(.AREA.,$,#${vonal(ir, [
          { x: alap.minX, y: alap.minY },
          { x: alap.maxX, y: alap.minY },
          { x: alap.maxX, y: alap.maxY },
          { x: alap.minX, y: alap.maxY },
        ], true)})`,
      );
      const helyzet = ir.axis3(0, 0, roofBaseMm(model, kijelolt));
      const test = extrudalt(ir, profil, helyzet, FODEM_VASTAGSAG_MM);
      if (test != null) testek.push(test);
    }
    const alak = alakzat(ir, kontextus, [{ nev: "Body", tipus: "SweptSolid", elemek: testek }]);
    const nev = teto.kind === "NYEREG" ? `Teto ${teto.id} nyereg` : `Teto ${teto.id} lapos`;
    elemek.push(termek(ir, "IFCROOF", nev, hely, alak));
  }
}

function lepcsok(
  ir: IfcIr,
  model: BuildingModel,
  kontextus: number,
  helyzet0: number,
  elemek: number[],
  szintHely: number,
): void {
  for (const lepcso of model.lepcok ?? []) {
    if (!lepcso?.id) continue;
    const test = doboz(
      ir,
      kontextus,
      helyzet0,
      lepcso.x,
      lepcso.y,
      0,
      lepcso.rotationDeg,
      lepcso.runMm * lepcso.stepCount,
      lepcso.widthMm,
      lepcso.riseMm * lepcso.stepCount,
      szintHely,
    );
    elemek.push(termek(ir, "IFCSTAIR", `Lepcso ${lepcso.id}`, test.placement, test.alak, ",.STRAIGHT_RUN_STAIR."));
  }
}

function pillerek(
  ir: IfcIr,
  model: BuildingModel,
  kontextus: number,
  helyzet0: number,
  elemek: number[],
  szintHely: number,
): void {
  for (const piller of model.pillerek ?? []) {
    if (!piller?.id) continue;
    const kor = piller.kind === "KOR";
    const test = doboz(
      ir,
      kontextus,
      helyzet0,
      piller.x,
      piller.y,
      0,
      piller.rotationDeg,
      piller.widthMm,
      kor ? piller.widthMm : piller.depthMm,
      piller.heightMm,
      szintHely,
      kor ? piller.widthMm / 2 : undefined,
    );
    elemek.push(termek(ir, "IFCCOLUMN", `Piller ${piller.id}`, test.placement, test.alak));
  }
}

function butorok(
  ir: IfcIr,
  model: BuildingModel,
  kontextus: number,
  helyzet0: number,
  elemek: number[],
  szintHely: number,
): void {
  for (const butor of model.butorok ?? []) {
    if (!butor?.id) continue;
    const test = doboz(
      ir,
      kontextus,
      helyzet0,
      butor.x,
      butor.y,
      0,
      butor.rotationDeg,
      butor.widthMm,
      butor.depthMm,
      butor.heightMm,
      szintHely,
    );
    elemek.push(termek(ir, "IFCFURNISHINGELEMENT", `${BUTOR_NEV[butor.kind] ?? "Butor"} ${butor.id}`, test.placement, test.alak));
  }
}

function doboz(
  ir: IfcIr,
  kontextus: number,
  helyzet0: number,
  x: number,
  y: number,
  z: number,
  forgatasFok: number,
  xDim: number,
  yDim: number,
  zDim: number,
  szintHely: number,
  korSugar?: number,
): { placement: number; alak: number | null } {
  const szog = (forgatasFok * Math.PI) / 180;
  const irany = egyseg(Math.cos(szog), Math.sin(szog)) ?? { dx: 1, dy: 0 };
  const placement = ir.elhelyezes(ir.axis3(x, y, z, irany.dx, irany.dy), szintHely);
  const profil = korSugar != null && pozitiv(korSugar)
    ? ir.ent(`IFCCIRCLEPROFILEDEF(.AREA.,$,#${ir.axis2(0, 0, 1, 0)},${szam(korSugar)})`)
    : teglalap(ir, 0, 0, 1, 0, xDim, yDim);
  const testek: number[] = [];
  if (profil != null) {
    const test = extrudalt(ir, profil, helyzet0, zDim);
    if (test != null) testek.push(test);
  }
  return { placement, alak: alakzat(ir, kontextus, [{ nev: "Body", tipus: "SweptSolid", elemek: testek }]) };
}

function teglalap(
  ir: IfcIr,
  x: number,
  y: number,
  dx: number,
  dy: number,
  xDim: number,
  yDim: number,
): number | null {
  if (!pozitiv(xDim) || !pozitiv(yDim)) return null;
  const irany = egyseg(dx, dy) ?? { dx: 1, dy: 0 };
  const helyzet = ir.axis2(x, y, irany.dx, irany.dy);
  return ir.ent(`IFCRECTANGLEPROFILEDEF(.AREA.,$,#${helyzet},${szam(xDim)},${szam(yDim)})`);
}

function extrudalt(ir: IfcIr, profil: number, helyzet: number, melyseg: number): number | null {
  if (!pozitiv(melyseg)) return null;
  return ir.ent(`IFCEXTRUDEDAREASOLID(#${profil},#${helyzet},#${ir.fel},${szam(melyseg)})`);
}

function alakzat(
  ir: IfcIr,
  kontextus: number,
  reps: readonly { nev: string; tipus: string; elemek: readonly number[] }[],
): number | null {
  const kesz: number[] = [];
  for (const rep of reps) {
    if (rep.elemek.length === 0) continue;
    const lista = rep.elemek.map((id) => `#${id}`).join(",");
    kesz.push(ir.ent(`IFCSHAPEREPRESENTATION(#${kontextus},${idezo(rep.nev)},${idezo(rep.tipus)},(${lista}))`));
  }
  if (kesz.length === 0) return null;
  return ir.ent(`IFCPRODUCTDEFINITIONSHAPE($,$,(${kesz.map((id) => `#${id}`).join(",")}))`);
}

function termek(ir: IfcIr, tipus: string, nev: string, placement: number, alak: number | null, tovabb = ""): number {
  const forma = alak == null ? "$" : `#${alak}`;
  return ir.ent(`${tipus}('${ir.guid()}',#${ir.owner},${idezo(cimke(nev, tipus))},$,$,#${placement},${forma},$${tovabb})`);
}

function vonal(ir: IfcIr, pontok: readonly Point[], zart: boolean): number {
  const ids = pontok.map((pont) => ir.pont2(pont.x, pont.y));
  if (zart && ids.length > 0) ids.push(ids[0]);
  return ir.ent(`IFCPOLYLINE((${ids.map((id) => `#${id}`).join(",")}))`);
}

function nyilasKozep(szakaszok: readonly WallSegment[], offsetMm: number): { x: number; y: number; dx: number; dy: number } {
  let maradek = Number.isFinite(offsetMm) ? Math.max(0, offsetMm) : 0;
  for (const szakasz of szakaszok) {
    const irany = egyseg(szakasz.bx - szakasz.ax, szakasz.by - szakasz.ay);
    if (!irany) continue;
    if (maradek <= szakasz.lengthMm) {
      return {
        x: szakasz.ax + irany.dx * maradek,
        y: szakasz.ay + irany.dy * maradek,
        dx: irany.dx,
        dy: irany.dy,
      };
    }
    maradek -= szakasz.lengthMm;
  }
  const utolso = szakaszok[szakaszok.length - 1];
  const irany = egyseg(utolso.bx - utolso.ax, utolso.by - utolso.ay) ?? { dx: 1, dy: 0 };
  return { x: utolso.bx, y: utolso.by, dx: irany.dx, dy: irany.dy };
}

function egyseg(dx: number, dy: number): { dx: number; dy: number } | null {
  const hossz = Math.hypot(dx, dy);
  if (!(hossz > 1e-9)) return null;
  return { dx: dx / hossz, dy: dy / hossz };
}

function pozitiv(value: number): boolean {
  return Number.isFinite(value) && value > 0;
}

function szam(value: number): string {
  if (!Number.isFinite(value)) return "0.";
  const kerekitett = Math.round(value * 1000) / 1000;
  if (kerekitett === 0) return "0.";
  if (Number.isInteger(kerekitett)) return `${kerekitett}.`;
  return String(kerekitett);
}

function cimke(value: string, tartalek: string): string {
  const csere = value.replace(/[áéíóöőúüűÁÉÍÓÖŐÚÜŰ]/g, (betu) => EKEZET[betu] ?? "");
  const ascii = csere.replace(/[^\x20-\x7E]/g, " ").replace(/\s+/g, " ").trim();
  return ascii.length > 0 ? ascii : tartalek;
}

function idezo(value: string): string {
  return `'${value.replace(/'/g, "''")}'`;
}

function ifcGuid(sorszam: number): string {
  let ertek = sorszam;
  let ki = "";
  for (let i = 0; i < 22; i += 1) {
    ki += GUID_ABC[ertek % 64];
    ertek = Math.floor(ertek / 64);
  }
  return ki;
}
