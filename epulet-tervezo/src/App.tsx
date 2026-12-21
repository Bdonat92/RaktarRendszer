import { useEffect, useMemo, useRef, useState } from "react";
import { type FalAllapot } from "./bim/bontas";
import { falJelolt, falJeloltVonalak, type FalJelolt, type FalJeloltEredmeny } from "./bim/felismeres";
import { huzFogopont, type Fogopont } from "./bim/fogopont/fogopont";
import {
  meresElonezet,
  meresFelirata,
  meresHozzaad,
  meresKattintas,
  meresLezar,
  meresTorol,
  uresMeresVazlat,
  type MeresVazlat,
} from "./bim/meres/gesztus";
import { TENGELY_STATUSZ, tengelyHuz, tengelyLerak, tengelyTorol } from "./bim/tengely";
import {
  METSZET_STATUSZ,
  epuletMetszet,
  metszetAktiv,
  metszetBeolvas,
  metszetHuz,
  metszetLerak,
  metszetTorol,
  metszetVegpont,
  type MetszetVeg,
  type MetszetVonal,
} from "./bim/metszet";
import {
  LAP_IRANY_VALASZTEK,
  LERAKAS_VALASZTEK,
  alapLapIrany,
  assignFinish as feluletHozzarendel,
  helyisegMezoEszkozId,
  irHelyisegMezo,
  irPadloLerakas,
  lapIrany,
  lerakasMinta,
  padloLerakas,
  type HelyisegMezo,
} from "./bim/felulet";
import { sugo } from "./bim/sugo";
import {
  NINCS_KIVALASZTOTT_ESZKOZ,
  butorAFalra,
  butorFajtaANevbol,
  fajtaANevbol,
  isMepSystem,
  lerakGepeszet,
  mepRoute,
  mozgatButorTervben,
  mozgatSzerelvenyLista,
  routeLengthM,
  szerelvenyUjMeret,
  withMepRoute,
  type GepeszetSzerelveny,
} from "./bim/gepeszet";
import { bimKimutatas, eszkozSorok, helyisegOsszesito } from "./bim/kimutatas/kimutatas";
import {
  addLevel,
  MINDEN_RETEG_LATHATO,
  moveElementToLevel,
  padloYMm,
  RETEGEK,
  szintBelmagassagMm,
  szintMagassag,
  szintMezok,
  szoritBelmagassagMm,
  visibleElements,
  type Reteg,
  type RetegLathatosag,
  type Szint,
  type SzintesEpulet,
} from "./bim/szint";
import { allitSzereles, alapMagassagMm, kotKapcsoloLampa, lerakSzerelveny, moveDevice, olvasVillamosJelek, villamosAtvetel } from "./bim/villamos/villamos";
import { nearestWall } from "./model/geometry";
import { thicknessMmOf, parseEszkozLista, wallDisciplineOf, type EszkozSor } from "./model/eszkoz";
import { buildingDocument, parseApiDocument, parseBuildingModel, type HatterDokumentum } from "./model/io";
import {
  addOpening,
  addRoute,
  deleteSelection,
  emptyModel,
  freshId,
  irEszkozTextura,
  irNyilasSpaletta,
  moveNode,
  setFalAllapot,
  setFalRetegsorok,
  setFodemRetegek,
  snapCloseNodes,
  translateSelection,
  updateOpening,
  updateWall,
  withRoofs,
} from "./model/mutate";
import { masolKijeloles, tukrozKijeloles } from "./model/masolas";
import { detectRooms, roomAtPoint } from "./model/rooms";
import { hitPlan, type DragHit } from "./model/selection";
import { sampleModel } from "./model/sample";
import type { BuildingModel, Discipline, ElectricalDevice, Point, QuantityLine, Route, Surface } from "./model/types";
import {
  butorCimke,
  butorElforgat,
  butorTalalat,
  butorUjMeret,
  butorokAModellen,
  butorokHaHianyzik,
  lerakButor,
  readButorSzint,
  ujButor,
  type Butor,
  type ButorKind,
} from "./ui/butor";
import { mmPerPixelFromCentimeterSpan } from "./ui/hatter";
import {
  hatterKepUrl,
  hatterRajz,
  MEGJELENITETT_DPI_MAX,
  PDF_NEM_OLVASHATO,
  pdfHatterOlvasas,
  pdfHatterSzakaszok,
  type PdfHatterValasz,
} from "./ui/pdfHatter";
import {
  falRetegPanel,
  lepcokAModellen,
  lepcsoSorok,
  lepcsoTalalat,
  mozgatLepcsok,
  mozgatPillerek,
  pillerekAModellen,
  pillerTalalat,
  ujLepcso,
  ujPiller,
  type Lepcso,
  type Piller,
} from "./ui/szerkezet";
import { createLepcso, lepcsoMennyiseg } from "./bim/lepcso";
import { createPiller, type PillerKind } from "./bim/piller";
import { RETEG_ANYAGOK, RETEG_ANYAG_NEV, createReteg, type RetegAnyag } from "./bim/retegrad";
import {
  NINCS_VASTAGSAG,
  clampFodemMm,
  fodemRetegekOf,
  fodemRetegSor,
} from "./bim/fodem";
import { lapFajlnev, lapMennyisegSorok, lapSvg } from "./ui/lap";
import {
  KOTTA_ELHAGYVA,
  SRAFF_ELHAGYVA,
  jeloltElfogadas,
  jeloltLista,
  jeloltRajz,
  jeloltStatusz,
  szurkePixelek,
  type JeloltListaElem,
} from "./ui/lapNezet";
import { EszkozFa } from "./ui/EszkozFa";
import { EszkozPaletta, type EszkozGomb } from "./ui/EszkozPaletta";
import { NINCS_FALAZO, NINCS_VILLAMOS_ESZKOZ, berendezesEszkoz, falazoEszkoz, falKetPontbol, falParancs, falStatusz, feluletValasztek, gepeszetEszkoz, kabelEszkoz, villamosEszkoz, villamosFajta, villamosValasztas } from "./ui/katalogusFa";
import {
  duplaVisszavon,
  falCelPont,
  falCsomopont,
  falLancIndit,
  falLancKattintas,
  falMagassagMm,
  jelezGumivonal,
  type FalLanc,
} from "./ui/falLanc";
import { MenuSav } from "./ui/MenuSav";
import { Paletta, PalettaTer } from "./ui/PalettaTer";
import { PALETTA_KULCS, palettaBetolt, palettaMentes, type PalettaElrendezes, type PalettaId } from "./ui/paletta";
import { kozosPillanat, lepes, ujra, uresTortenet, visszavon, type KozosPillanat, type Tortenet } from "./ui/tortenet";
import { utkozesLista } from "./bim/utkozes";
import { PlanCanvas, type CalibrationUi, type DraftPoint, type PlanBackground } from "./ui/PlanCanvas";
import { View3D } from "./ui/View3D";
import { SetaNezet, type SetaNezetHandle } from "./ui/SetaNezet";
import { adatUrlBlob, bongeszoLetoltes } from "./ui/letoltes";
import { LatvanyPanel } from "./ui/LatvanyPanel";
import {
  LATVANY_NEM_KESZULT,
  LATVANY_NINCS_SETA,
  LATVANY_VEGPONT,
  latvanyKerest,
  latvanyUzenet,
  lerakottEszkozNevek,
} from "./ui/latvanyFelulet";
import { LATVANY_CSOMAG_HIBA, type LatvanyKornyezet, type LatvanyNapszak, type LatvanyStilus } from "./bim/latvany";
import {
  SETA_STATUSZ,
  setaBelepes,
  setaElhagy,
  setaEscape,
  setaKep,
  setaKepFajlnev,
  type SetaKamera,
  type SetaSzin,
} from "./bim/seta";
import { ifcFajlnev, ifcSzoveg } from "./bim/ifc";
import { nyitasSpalettaMm } from "./bim/nyilas/spaletta";
import { anyagKepekTolt } from "./bim/textura/anyagKep";
import { TEXTURA_VALASZTEK, texturaEszkozre, texturaNezet } from "./bim/textura/textura";
import { downloadBuildingGlb } from "./ui/gltfExport";

const MODEL_KEY = "epulet-modell";
const NAMES_KEY = "epulet-helyiseg-nevek";
const HATTER_KEY = "epulet-hatter";
const SZINTEK_KEY = "epulet-szintek";
const BUTOR_KEY = "epulet-butorok";
const API_MODEL = "/api/model";
const API_PDF_VONALAK = "/api/pdf-vonalak";
const PDF_HATTER_KEY = "epulet-pdf-hatter";
/** A modellmentés 5 MB. Ennél nagyobb dataUrl a kép végpontra megy. */
const HATTER_INLINE_LIMIT = 1_200_000;

type Tool = "kijeloles" | "fal" | "ajto" | "ablak" | "festes" | "burkolat" | "dugalj" | "nyomvonal" | "butor" | "szerelveny" | "lepcso" | "piller" | "tengely" | "meret" | "tolas" | "metszet";

interface Selection {
  wallIds: string[];
  openingIds: string[];
  electricalIds: string[];
  routeIds: string[];
  roomId: string | null;
  butorIds: string[];
  szerelvenyIds: string[];
  lepcsoIds: string[];
  pillerIds: string[];
  meresIds: string[];
  tengelyIds: string[];
  metszetIds: string[];
}

const URES_KIJELOLES: Selection = {
  wallIds: [],
  openingIds: [],
  electricalIds: [],
  routeIds: [],
  roomId: null,
  butorIds: [],
  szerelvenyIds: [],
  lepcsoIds: [],
  pillerIds: [],
  meresIds: [],
  tengelyIds: [],
  metszetIds: [],
};
type RouteSystem = Route["system"];
type DeviceKind = ElectricalDevice["kind"];
type HatterForras = "none" | "desktop" | "dokumentum" | "fajl";

interface Kalibracio {
  image: HTMLImageElement;
  widthPx: number;
  heightPx: number;
  dataUrl: string;
  contentType: string;
  points: Point[];
  previousBackground: PlanBackground | null;
  previousDoc: HatterDokumentum | null;
  pdf: boolean;
  elozoPdf: PdfHatterValasz | null;
}

const DISCIPLINE_LABEL: Record<Discipline, string> = {
  FALAZAT: "Falazat",
  SZARAZEPITES: "Szárazépítés",
  NYILASZARO: "Nyílászáró",
  FESTES: "Festés",
  BURKOLAS: "Burkolás",
  VILLAMOS: "Villamos",
  GEPESZET: "Gépészet",
  TETO: "Tető",
};

const SURFACE_KIND: Record<Surface["kind"], string> = {
  FAL: "Fal",
  PADLO: "Padló",
  MENNYEZET: "Mennyezet",
};

const RETEG_CIMKE: Record<Reteg, string> = {
  FAL: "Fal",
  NYILAS: "Nyílás",
  FELULET: "Felület",
  VILLAMOS: "Villamos",
  GEPESZET: "Gépészet",
  TETO: "Tető",
  BERENDEZES: "Berendezés",
};

export function App() {
  const [kezdet] = useState(beolvasKezdet);
  const [model, setModel] = useState<BuildingModel>(kezdet.model);
  const [epulet, setEpulet] = useState<SzintesEpulet>(kezdet.epulet);
  const [aktivSzintId, setAktivSzintId] = useState(kezdet.aktivId);
  const [retegek, setRetegek] = useState<RetegLathatosag>(kezdet.retegek);
  const [roomNames, setRoomNames] = useState<Record<string, string>>(() => readStoredNames());
  const [hatterDoc, setHatterDoc] = useState<HatterDokumentum | null>(() => readStoredHatter());
  const [tool, setTool] = useState<Tool>("kijeloles");
  const [palettak, setPalettak] = useState<PalettaElrendezes>(() => palettaBetolt((kulcs) => {
    try {
      return localStorage.getItem(kulcs);
    } catch {
      return null;
    }
  }));
  const [anyagFajl, setAnyagFajl] = useState<File | null>(null);
  const [anyagSzel, setAnyagSzel] = useState("");
  const [anyagMag, setAnyagMag] = useState("");
  const [butorKind, setButorKind] = useState<ButorKind | null>(null);
  const [butorSzelesseg, setButorSzelesseg] = useState("");
  const [butorMelyseg, setButorMelyseg] = useState("");
  const [butorMagassag, setButorMagassag] = useState("");
  const [butorNev, setButorNev] = useState("");
  const [butorForgatas, setButorForgatas] = useState("");
  const [szerelvenySzelesseg, setSzerelvenySzelesseg] = useState("");
  const [szerelvenyMelyseg, setSzerelvenyMelyseg] = useState("");
  const [szerelvenyMagassag, setSzerelvenyMagassag] = useState("");
  const [szerelvenyNev, setSzerelvenyNev] = useState("");
  const [szerelvenyForgatas, setSzerelvenyForgatas] = useState("");
  const [lepcsoSzelesseg, setLepcsoSzelesseg] = useState("");
  const [lepcsoFellepes, setLepcsoFellepes] = useState("");
  const [lepcsoBelepes, setLepcsoBelepes] = useState("");
  const [lepcsoFok, setLepcsoFok] = useState("");
  const [pillerOldal, setPillerOldal] = useState("");
  const [pillerMagassag, setPillerMagassag] = useState("");
  const [pillerFajta, setPillerFajta] = useState<PillerKind>("TEGLALAP");
  const [ujRetegAnyag, setUjRetegAnyag] = useState<RetegAnyag>("VAKOLAT");
  const [ujRetegMm, setUjRetegMm] = useState("");
  const [ujFodemEszkoz, setUjFodemEszkoz] = useState("");
  const [falhozIllesztes, setFalhozIllesztes] = useState(true);
  const [mutat3d, setMutat3d] = useState(true);
  const [seta, setSeta] = useState<SetaKamera | null>(null);
  const [latvanyPanel, setLatvanyPanel] = useState(false);
  const [latvanyStilus, setLatvanyStilus] = useState<LatvanyStilus>("modern");
  const [latvanyNapszak, setLatvanyNapszak] = useState<LatvanyNapszak>("del");
  const [latvanyKornyezet, setLatvanyKornyezet] = useState<LatvanyKornyezet>("udvar");
  const [latvanyKep, setLatvanyKep] = useState<string | null>(null);
  const [latvanyBlob, setLatvanyBlob] = useState<Blob | null>(null);
  const [latvanyFajl, setLatvanyFajl] = useState("helyiseg.png");
  const [nyitottSzarnyak, setNyitottSzarnyak] = useState<ReadonlySet<string>>(() => new Set());
  const [bemutato, setBemutato] = useState(false);
  const [draft, setDraft] = useState<DraftPoint[]>([]);
  const [gumi, setGumi] = useState<DraftPoint | null>(null);
  const [falLanc, setFalLanc] = useState<FalLanc | null>(null);
  const [falMagassagSzoveg, setFalMagassagSzoveg] = useState("");
  const [selection, setSelection] = useState<Selection>(URES_KIJELOLES);
  const [eszkozId, setEszkozId] = useState<number | null>(null);
  const [eszkozok, setEszkozok] = useState<EszkozSor[]>([]);
  const [nyitottAg, setNyitottAg] = useState<ReadonlySet<string>>(() => new Set());
  const [csukottPaletta, setCsukottPaletta] = useState<Partial<Record<PalettaId, boolean>>>({});
  const [thicknessText, setThicknessText] = useState("");
  const [wallHeightText, setWallHeightText] = useState("");
  const [padloSzoveg, setPadloSzoveg] = useState(() => szintSzoveg(kezdet.epulet, kezdet.aktivId).padlo);
  const [belmagSzoveg, setBelmagSzoveg] = useState(() => szintSzoveg(kezdet.epulet, kezdet.aktivId).belmag);
  const [openingKind, setOpeningKind] = useState<BuildingModel["openings"][number]["kind"]>("AJTO");
  const [offsetText, setOffsetText] = useState("300");
  const [widthText, setWidthText] = useState("900");
  const [heightText, setHeightText] = useState("2100");
  const [sillText, setSillText] = useState("0");
  const [spalettaText, setSpalettaText] = useState("0");
  const [electricalKind, setElectricalKind] = useState<DeviceKind>("DUGALJ");
  const [mountText, setMountText] = useState("");
  const [routeSystem, setRouteSystem] = useState<RouteSystem>("VILLAMOS");
  const [pitchText, setPitchText] = useState("300");
  const [eaveText, setEaveText] = useState("0");
  const [status, setStatus] = useState("Kijelölés: kattintson egy falra, vagy egy helyiség belsejébe.");
  const [fitToken, setFitToken] = useState(0);
  const [apiReady, setApiReady] = useState<"unknown" | "off" | "on">("unknown");
  const [background, setBackground] = useState<PlanBackground | null>(null);
  const [pdfValasz, setPdfValasz] = useState<PdfHatterValasz | null>(null);
  const pdfVonalak = useMemo(
    () => (background ? pdfHatterSzakaszok(pdfValasz, background.mmPerPixel) : []),
    [background, pdfValasz],
  );
  const [kalibralas, setKalibralas] = useState<Kalibracio | null>(null);
  const [kotak, setKotak] = useState(true);
  const [jeloltek, setJeloltek] = useState<JeloltListaElem[]>([]);
  const [jeloltIndex, setJeloltIndex] = useState(0);
  const [kottaElhagyva, setKottaElhagyva] = useState(0);
  const [sraffElhagyva, setSraffElhagyva] = useState(0);
  const [lengthText, setLengthText] = useState("");
  const skipSave = useRef(true);
  const hatterForras = useRef<HatterForras>("none");
  const uploadedKey = useRef("");
  const modelRef = useRef(model);
  const selectionRef = useRef(selection);
  const dragBase = useRef<BuildingModel | null>(null);
  const dragButor = useRef<Butor[] | null>(null);
  const dragSzerelveny = useRef<GepeszetSzerelveny[] | null>(null);
  const dragLepcso = useRef<Lepcso[] | null>(null);
  const dragPiller = useRef<Piller[] | null>(null);
  const dragMetszet = useRef<MetszetVonal[] | null>(null);
  const pdfHatter = useRef(typeof sessionStorage !== "undefined" && sessionStorage.getItem(PDF_HATTER_KEY) === "1");
  const butorRef = useRef<Butor[]>([]);
  modelRef.current = model;
  selectionRef.current = selection;
  const roomNamesRef = useRef(roomNames);
  roomNamesRef.current = roomNames;
  const nevFokusz = useRef("");
  const tortenetRef = useRef<Tortenet<KozosPillanat<SzintesEpulet>> | null>(null);
  if (tortenetRef.current === null) {
    tortenetRef.current = lepes(uresTortenet(), kozosPillanat(kezdet.epulet, roomNames));
  }
  const epuletRef = useRef(kezdet.epulet);
  epuletRef.current = epulet;
  const aktivSzintRef = useRef(kezdet.aktivId);
  aktivSzintRef.current = aktivSzintId;
  const meresVazlatRef = useRef<MeresVazlat>(uresMeresVazlat());
  const [meresZart, setMeresZart] = useState(false);
  const falLancRef = useRef<FalLanc | null>(null);
  const setaRef = useRef<SetaKamera | null>(null);
  const setaNezetRef = useRef<SetaNezetHandle>(null);
  const latvanyUrlRef = useRef<string | null>(null);
  const latvanySorszam = useRef(0);
  useEffect(() => () => {
    if (latvanyUrlRef.current) URL.revokeObjectURL(latvanyUrlRef.current);
  }, []);
  const nyitottSzarnyakRef = useRef<ReadonlySet<string>>(new Set());
  const bemutatoRef = useRef(false);
  const szobakRef = useRef<ReturnType<typeof detectRooms>>([]);
  setaRef.current = seta;
  nyitottSzarnyakRef.current = nyitottSzarnyak;
  bemutatoRef.current = bemutato;
  const kurzorRef = useRef<Point | null>(null);
  const shiftRef = useRef(false);
  const utolsoFalKattintas = useRef<{ ido: number; szakasztRakott: boolean } | null>(null);

  function irMeresVazlat(kov: MeresVazlat) {
    meresVazlatRef.current = kov;
    setMeresZart(kov.zart);
    setDraft(kov.pontok.map((pont) => ({ x: pont.x, y: pont.y, nodeId: null })));
  }

  function uresitRajz() {
    meresVazlatRef.current = uresMeresVazlat();
    setMeresZart(false);
    irFalLanc(null);
  }

  function irFalLanc(kov: FalLanc | null) {
    falLancRef.current = kov;
    setFalLanc(kov);
    jelezGumivonal(kov != null || setaRef.current != null || bemutatoRef.current);
    if (!kov) {
      setGumi(null);
      setDraft([]);
      return;
    }
    setDraft([kov.utolso]);
    const raw = kurzorRef.current;
    if (!raw) {
      setGumi(null);
      return;
    }
    setGumi(falCelPont(modelRef.current, raw.x, raw.y, kov, shiftRef.current));
  }

  function elvetGumivonal() {
    irFalLanc(null);
    setStatus("A gumivonal elvetve.");
  }

  function zarSeta() {
    const kov = setaElhagy({
      seta: setaRef.current,
      tool: "kijeloles",
      nyitottSzarnyak: nyitottSzarnyakRef.current,
    });
    setaRef.current = null;
    bemutatoRef.current = false;
    nyitottSzarnyakRef.current = kov.nyitottSzarnyak ?? new Set();
    setSeta(null);
    setBemutato(false);
    setNyitottSzarnyak(nyitottSzarnyakRef.current);
    jelezGumivonal(falLancRef.current != null);
    setStatus("Kijelölés: kattintson egy falra, vagy egy helyiség belsejébe.");
  }

  function helyisegDupla(pont: Point): boolean {
    if (tool !== "kijeloles") return false;
    const room = roomAtPoint(szobakRef.current, pont.x, pont.y);
    if (!room) return false;
    const index = epuletRef.current.szintek.findIndex((szint) => szint.id === aktivSzintRef.current);
    const szint = index >= 0 ? epuletRef.current.szintek[index] : undefined;
    const padlo = szint ? padloYMm(szint, Math.max(index, 0)) : 0;
    const kamera = setaBelepes("kijeloles", modelRef.current, room, pont, padlo);
    if (!kamera) return false;
    setaRef.current = kamera;
    nyitottSzarnyakRef.current = new Set();
    setSeta(kamera);
    setNyitottSzarnyak(nyitottSzarnyakRef.current);
    jelezGumivonal(true);
    setStatus("Séta. WASD léptet, az egér néz. Az ajtószárny kattintásra nyílik. Escape a lapra.");
    return true;
  }

  function mutatHelyiseg(pont: Point) {
    if (tool !== "kijeloles" || setaRef.current) return;
    const room = Number.isFinite(pont.x) && Number.isFinite(pont.y)
      ? roomAtPoint(szobakRef.current, pont.x, pont.y)
      : null;
    setStatus((elozo) => {
      if (room) return elozo === SETA_STATUSZ ? elozo : SETA_STATUSZ;
      return elozo === SETA_STATUSZ ? "Kijelölés: kattintson egy falra, vagy egy helyiség belsejébe." : elozo;
    });
  }

  function befejezFalLanc(dupla: boolean) {
    const volt = falLancRef.current != null;
    const utolso = utolsoFalKattintas.current;
    utolsoFalKattintas.current = null;
    const visszavonjuk = dupla && duplaVisszavon(
      Boolean(utolso?.szakasztRakott),
      utolso ? Date.now() - utolso.ido : Number.POSITIVE_INFINITY,
    );
    if (visszavonjuk) tortenetAllapot("vissza");
    if (!volt && !visszavonjuk) return;
    irFalLanc(null);
    setStatus("A lánc az utolsó ponton abbamaradt.");
  }

  function aktivBelmagassagMost(): number {
    const szint = epuletRef.current.szintek.find((item) => item.id === aktivSzintRef.current);
    return szintBelmagassagMm(szint);
  }

  function aktivEpulet(utana: BuildingModel): SzintesEpulet {
    const szintId = aktivSzintRef.current;
    return {
      szintek: epuletRef.current.szintek.map((szint) => (
        szint.id === szintId ? { ...szint, model: utana } : szint
      )),
    };
  }

  function jegyezEpulet(utana: SzintesEpulet, nevek: Readonly<Record<string, string>> = roomNamesRef.current) {
    const tar = tortenetRef.current;
    if (!tar) return;
    const allapot = kozosPillanat(utana, nevek);
    if (tar.jelen !== null && allapotAzonos(tar.jelen, allapot)) return;
    tortenetRef.current = lepes(tar, allapot);
  }

  function jegyez(utana: BuildingModel) {
    jegyezEpulet(aktivEpulet(utana));
  }

  function rogzit(utana: BuildingModel, nevek?: Readonly<Record<string, string>>) {
    if (nevek) {
      const masolat = { ...nevek };
      roomNamesRef.current = masolat;
      setRoomNames(masolat);
    }
    jegyez(utana);
    modelRef.current = utana;
    setModel(utana);
  }

  function csereAlap(utana: BuildingModel, nevek: Readonly<Record<string, string>> = roomNamesRef.current) {
    const masoltNevek = { ...nevek };
    roomNamesRef.current = masoltNevek;
    const kovetkezo = aktivEpulet(utana);
    tortenetRef.current = lepes(uresTortenet(), kozosPillanat(kovetkezo, masoltNevek));
    epuletRef.current = kovetkezo;
    modelRef.current = utana;
    setEpulet(kovetkezo);
    setModel(utana);
    setRoomNames(masoltNevek);
  }

  function tortenetAllapot(irany: "vissza" | "ujra") {
    const tar = tortenetRef.current;
    if (!tar) return;
    const next = irany === "vissza" ? visszavon(tar) : ujra(tar);
    if (next === tar || next.jelen === null) return;
    tortenetRef.current = next;
    const masolat = structuredClone(next.jelen);
    const aktiv = masolat.epulet.szintek.find((szint) => szint.id === aktivSzintRef.current) ?? masolat.epulet.szintek[0];
    if (!aktiv) return;
    const nevek = { ...masolat.roomNames };
    epuletRef.current = masolat.epulet;
    modelRef.current = aktiv.model;
    roomNamesRef.current = nevek;
    setEpulet(masolat.epulet);
    setModel(aktiv.model);
    setRoomNames(nevek);
    if (falLancRef.current) irFalLanc(null);
    setStatus(irany === "vissza" ? "Visszavonva." : "Újra.");
  }

  const rooms = useMemo(() => detectRooms(model), [model]);
  const namedRooms = useMemo(
    () => rooms.map((room) => ({ ...room, name: roomNames[room.id]?.trim() || room.name })),
    [rooms, roomNames],
  );
  const eszkozNevek = useMemo(() => {
    const nevek: Record<number, string> = {};
    for (const eszkoz of eszkozok) {
      const nev = eszkoz.name.trim();
      if (nev) nevek[eszkoz.id] = nev;
    }
    return nevek;
  }, [eszkozok]);
  const falfestekek = useMemo(() => feluletValasztek(eszkozok, "festek"), [eszkozok]);
  const padloburkolatok = useMemo(() => feluletValasztek(eszkozok, "burkolat"), [eszkozok]);
  const kimutatas = useMemo(() => bimKimutatas(model, roomNames, eszkozNevek), [model, roomNames, eszkozNevek]);
  const tervSorok = useMemo(() => eszkozSorok(kimutatas.lines), [kimutatas]);
  const nezetModell = useMemo(
    () => visibleElements({ szintek: [{ id: aktivSzintId, name: "", elevationMm: 0, model }] }, aktivSzintId, retegek),
    [model, aktivSzintId, retegek],
  );
  const szintek3d = useMemo(
    () => {
      const aktiv = epulet.szintek.find((szint) => szint.id === aktivSzintId);
      const vonal = metszetAktiv(aktiv?.metszet, selection.metszetIds);
      return epulet.szintek.map((szint, index) => {
        const forras = szint.id === aktivSzintId ? model : szint.model;
        const lathato = texturaNezet(visibleElements(
          { szintek: [{ id: szint.id, name: szint.name, elevationMm: szint.elevationMm, model: forras }] },
          szint.id,
          retegek,
        ), eszkozok);
        return {
          id: szint.id,
          padloszintMm: padloYMm(szint, index),
          belmagassagMm: szintBelmagassagMm(szint),
          model: lathato,
          metszet: vonal,
          tokKatalogus: eszkozok,
        };
      });
    },
    [epulet, model, aktivSzintId, retegek, selection.metszetIds, eszkozok],
  );
  const aktivMetszetek = epulet.szintek.find((szint) => szint.id === aktivSzintId)?.metszet ?? [];
  const aktivBelmagassag = szintBelmagassagMm(epulet.szintek.find((szint) => szint.id === aktivSzintId));
  const nezetSzobak = useMemo(
    () => detectRooms(nezetModell).map((room) => ({ ...room, name: roomNames[room.id]?.trim() || room.name })),
    [nezetModell, roomNames],
  );
  szobakRef.current = nezetSzobak;
  const setaSzoba = useMemo(
    () => (seta ? detectRooms(model).find((room) => room.id === seta.roomId) ?? null : null),
    [seta, model],
  );
  const setaSzinek = useMemo<SetaSzin[]>(
    () => eszkozok.map((eszkoz) => ({ id: eszkoz.id, rajzszine: eszkoz.rajzszine ?? null })),
    [eszkozok],
  );
  const setaModell = useMemo(() => texturaNezet(model, eszkozok), [model, eszkozok]);
  const masikSzintek = epulet.szintek.filter((szint) => szint.id !== aktivSzintId);
  const selectedOpening = selection.openingIds.length === 1
    ? model.openings.find((opening) => opening.id === selection.openingIds[0]) ?? null
    : null;
  const butorok = useMemo(() => model.butorok ?? [], [model.butorok]);
  const szerelvenyek = useMemo(() => model.szerelvenyek ?? [], [model.szerelvenyek]);
  const lepcok = useMemo(() => model.lepcok ?? [], [model.lepcok]);
  const pillerek = useMemo(() => model.pillerek ?? [], [model.pillerek]);
  const lepcsoMenny = useMemo(() => lepcsoSorok(lepcok), [lepcok]);
  const utkozesek = useMemo(() => utkozesLista(model), [model]);
  butorRef.current = butorok;
  const objectCount = selection.wallIds.length + selection.openingIds.length + selection.electricalIds.length + selection.routeIds.length + selection.butorIds.length + selection.szerelvenyIds.length + selection.lepcsoIds.length + selection.pillerIds.length;
  const egyebKijeloles = selection.wallIds.length + selection.openingIds.length + selection.electricalIds.length + selection.routeIds.length;
  const selectedSzerelveny = selection.szerelvenyIds.length === 1
    && egyebKijeloles + selection.butorIds.length + selection.lepcsoIds.length + selection.pillerIds.length === 0
    ? szerelvenyek.find((item) => item.id === selection.szerelvenyIds[0]) ?? null
    : null;
  const selectedButor = selection.butorIds.length === 1
    && egyebKijeloles + selection.szerelvenyIds.length + selection.lepcsoIds.length + selection.pillerIds.length === 0
    ? butorok.find((item) => item.id === selection.butorIds[0]) ?? null
    : null;
  const selectedLepcso = selection.lepcsoIds.length === 1
    && egyebKijeloles + selection.butorIds.length + selection.szerelvenyIds.length + selection.pillerIds.length === 0
    ? lepcok.find((item) => item.id === selection.lepcsoIds[0]) ?? null
    : null;
  const selectedPiller = selection.pillerIds.length === 1
    && egyebKijeloles + selection.butorIds.length + selection.szerelvenyIds.length + selection.lepcsoIds.length === 0
    ? pillerek.find((item) => item.id === selection.pillerIds[0]) ?? null
    : null;
  const selectedWall = objectCount === 1 && selection.wallIds.length === 1
    ? model.walls.find((wall) => wall.id === selection.wallIds[0]) ?? null
    : null;
  const selectedElectrical = objectCount === 1 && selection.electricalIds.length === 1
    ? model.electrical.find((device) => device.id === selection.electricalIds[0]) ?? null
    : null;
  const falRetegAdat = selectedWall ? falRetegPanel(selectedWall) : null;
  const selectedRoom = objectCount === 0
    ? namedRooms.find((room) => room.id === selection.roomId) ?? null
    : null;
  const fodemLista = selectedRoom ? fodemRetegekOf(model.fodemRetegek, selectedRoom.id) : [];
  const helyisegSorok = useMemo(
    () => (selectedRoom ? helyisegOsszesito(kimutatas.lines, selectedRoom.name) : []),
    [kimutatas, selectedRoom],
  );

  useEffect(() => {
    localStorage.setItem(MODEL_KEY, JSON.stringify(model));
  }, [model]);

  useEffect(() => {
    try {
      localStorage.setItem(PALETTA_KULCS, palettaMentes(palettak));
    } catch {
      /* a böngésző kvótája megtelt */
    }
  }, [palettak]);

  useEffect(() => {
    setEpulet((current) => {
      const index = current.szintek.findIndex((szint) => szint.id === aktivSzintId);
      if (index < 0 || current.szintek[index].model === model) return current;
      const szintek = current.szintek.slice();
      szintek[index] = { ...szintek[index], model };
      return { szintek };
    });
  }, [model, aktivSzintId]);

  useEffect(() => {
    const szintek = epulet.szintek.map((szint) => (
      szint.id === aktivSzintId ? { ...szint, model } : szint
    ));
    try {
      localStorage.setItem(SZINTEK_KEY, JSON.stringify({ aktivId: aktivSzintId, retegek, szintek }));
    } catch {
      /* a böngésző kvótája megtelt */
    }
  }, [epulet, aktivSzintId, retegek, model]);

  useEffect(() => {
    localStorage.setItem(NAMES_KEY, JSON.stringify(roomNames));
  }, [roomNames]);

  useEffect(() => {
    const szoveg = szintSzoveg(epulet, aktivSzintId);
    setPadloSzoveg(szoveg.padlo);
    setBelmagSzoveg(szoveg.belmag);
  }, [epulet, aktivSzintId]);

  useEffect(() => {
    if (!selectedButor) return;
    setButorSzelesseg(String(selectedButor.widthMm));
    setButorMelyseg(String(selectedButor.depthMm));
    setButorMagassag(String(selectedButor.heightMm));
    setButorNev(selectedButor.name ?? butorCimke(selectedButor.kind));
    setButorForgatas(String(selectedButor.rotationDeg));
  }, [selectedButor]);

  useEffect(() => {
    if (!selectedSzerelveny) return;
    setSzerelvenySzelesseg(String(selectedSzerelveny.widthMm));
    setSzerelvenyMelyseg(String(selectedSzerelveny.depthMm));
    setSzerelvenyMagassag(String(selectedSzerelveny.heightMm));
    setSzerelvenyNev(selectedSzerelveny.name);
    setSzerelvenyForgatas(String(selectedSzerelveny.rotationDeg));
  }, [selectedSzerelveny]);

  useEffect(() => {
    if (!selectedLepcso) return;
    setLepcsoSzelesseg(String(selectedLepcso.widthMm));
    setLepcsoFellepes(String(selectedLepcso.riseMm));
    setLepcsoBelepes(String(selectedLepcso.runMm));
    setLepcsoFok(String(selectedLepcso.stepCount));
  }, [selectedLepcso]);

  useEffect(() => {
    if (!selectedPiller) return;
    setPillerOldal(String(selectedPiller.widthMm));
    setPillerMagassag(String(selectedPiller.heightMm));
    setPillerFajta(selectedPiller.kind);
  }, [selectedPiller]);

  useEffect(() => {
    if (!hatterDoc) {
      localStorage.removeItem(HATTER_KEY);
      return;
    }
    try {
      localStorage.setItem(HATTER_KEY, JSON.stringify(hatterDoc));
    } catch {
      const meta = { mmPerPixel: hatterDoc.mmPerPixel, contentType: hatterDoc.contentType };
      try {
        localStorage.setItem(HATTER_KEY, JSON.stringify(meta));
      } catch {
        /* a böngésző kvótája megtelt */
      }
    }
  }, [hatterDoc]);

  useEffect(() => {
    const stored = readStoredHatter();
    if (!stored?.dataUrl) return;
    let cancelled = false;
    void loadHtmlImage(stored.dataUrl).then(async (image) => {
      if (cancelled || hatterForras.current !== "none") return;
      if (image.naturalWidth <= 0 || image.naturalHeight <= 0) return;
      let megjelenito = image;
      if (pdfHatter.current) {
        const allapot = await pdfHatterAllapot(stored.mmPerPixel);
        if (cancelled || hatterForras.current !== "none") return;
        if (allapot.valasz) setPdfValasz(allapot.valasz);
        if (allapot.eles) megjelenito = allapot.eles;
        if (allapot.hiba) setStatus(allapot.hiba);
      }
      setBackground({
        image: megjelenito,
        widthPx: image.naturalWidth,
        heightPx: image.naturalHeight,
        mmPerPixel: stored.mmPerPixel,
      });
    }).catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    setThicknessText(selectedWall ? String(selectedWall.thicknessMm) : "");
    setWallHeightText(selectedWall ? String(selectedWall.heightMm) : "");
  }, [selectedWall, selectedWall?.thicknessMm, selectedWall?.heightMm]);

  useEffect(() => {
    if (!selectedElectrical) return;
    const mount = selectedElectrical.mountMm ?? alapMagassagMm(selectedElectrical.kind);
    setMountText(String(Math.round(mount)));
  }, [selectedElectrical, selectedElectrical?.mountMm, selectedElectrical?.kind]);

  useEffect(() => {
    if (!selectedOpening) return;
    setOpeningKind(selectedOpening.kind);
    setOffsetText(String(Math.round(selectedOpening.offsetMm)));
    setWidthText(String(selectedOpening.widthMm));
    setHeightText(String(selectedOpening.heightMm));
    setSillText(String(selectedOpening.sillMm));
    const wall = model.walls.find((item) => item.id === selectedOpening.wallId);
    if (wall) setSpalettaText(String(Math.round(nyitasSpalettaMm(wall, selectedOpening, eszkozok))));
  }, [selectedOpening, model.walls, eszkozok]);

  useEffect(() => {
    valtTeljesKepernyo("be");
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 4000);
    let cancelled = false;
    (async () => {
      try {
        const response = await fetch(API_MODEL, {
          signal: controller.signal,
          cache: "no-store",
          headers: { Accept: "application/json" },
        });
        if (!response.ok) throw new Error(String(response.status));
        const parsed = parseApiDocument(await response.json());
        if (!parsed.ok) throw new Error(parsed.error);
        if (cancelled) return;
        const betoltott = butorokHaHianyzik(parsed.model, modelRef.current.butorok);
        if (betoltott === parsed.model) skipSave.current = true;
        csereAlap(betoltott, parsed.roomNames);
        setFitToken((value) => value + 1);
        setApiReady("on");
        if (parsed.hatter && hatterForras.current !== "fajl") {
          hatterForras.current = "dokumentum";
          const image = await imageFromHatter(parsed.hatter, controller.signal);
          if (!cancelled && image && hatterForras.current === "dokumentum") {
            let kep = image.image;
            if (pdfHatter.current) {
              const allapot = await pdfHatterAllapot(parsed.hatter.mmPerPixel);
              if (cancelled || hatterForras.current !== "dokumentum") return;
              setPdfValasz(allapot.valasz);
              if (allapot.eles) kep = allapot.eles;
              if (allapot.hiba) setStatus(allapot.hiba);
            }
            setHatterDoc(parsed.hatter);
            setBackground({
              image: kep,
              widthPx: image.widthPx,
              heightPx: image.heightPx,
              mmPerPixel: parsed.hatter.mmPerPixel,
            });
          }
        }
      } catch {
        if (!cancelled) setApiReady("off");
      } finally {
        window.clearTimeout(timer);
      }
    })();
    return () => {
      cancelled = true;
      controller.abort();
      window.clearTimeout(timer);
    };
  }, []);

  useEffect(() => {
    if (apiReady !== "on") return;
    let cancelled = false;
    void fetch("/api/eszkozok", { cache: "no-store", headers: { Accept: "application/json" } })
      .then((response) => (response.ok ? response.json() : null))
      .then(async (body) => {
        if (cancelled || !body) return;
        const lista = parseEszkozLista(body);
        await anyagKepekTolt(lista);
        if (!cancelled) setEszkozok(lista);
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [apiReady]);

  useEffect(() => {
    if (tool !== "fal" || eszkozId != null || eszkozok.length === 0) return;
    const parancs = falParancs(eszkozok, null);
    if (!parancs.eszkoz) return;
    setEszkozId(parancs.eszkoz.id);
    setStatus(parancs.status);
    setNyitottAg((prev) => (prev.has("Fal") ? prev : new Set(prev).add("Fal")));
  }, [eszkozok, tool, eszkozId]);

  useEffect(() => {
    if (apiReady !== "on" || kalibralas) return;
    if (skipSave.current) {
      skipSave.current = false;
      return;
    }
    const snapshot = hatterDoc;
    const timer = window.setTimeout(() => {
      void (async () => {
        let stored = snapshot;
        if (stored?.dataUrl && stored.dataUrl.length > HATTER_INLINE_LIMIT) {
          const key = hatterKulcs(stored);
          if (uploadedKey.current !== key) {
            try {
              const blob = await (await fetch(stored.dataUrl)).blob();
              const response = await fetch("/api/hatter-kep", {
                method: "PUT",
                headers: { "Content-Type": blob.type || stored.contentType || "application/octet-stream" },
                body: blob,
              });
              if (!response.ok) return;
              uploadedKey.current = key;
            } catch {
              return;
            }
          }
          stored = { mmPerPixel: stored.mmPerPixel, contentType: "image/png" };
        }
        const body = JSON.stringify(buildingDocument(model, roomNames, tervSorok, stored));
        await fetch(API_MODEL, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body,
        }).catch(() => undefined);
      })();
    }, 400);
    return () => window.clearTimeout(timer);
  }, [apiReady, model, roomNames, hatterDoc, kalibralas, tervSorok]);

  useEffect(() => {
    if (hatterForras.current === "dokumentum" || hatterForras.current === "fajl") return;
    const controller = new AbortController();
    let cancelled = false;
    let objectUrl = "";
    (async () => {
      try {
        const response = await fetch("/api/hatter", {
          signal: controller.signal,
          cache: "no-store",
          headers: { Accept: "application/json" },
        });
        if (!response.ok) return;
        const body = await response.json() as { vanHatter?: unknown; mmPerPixel?: unknown; kepUrl?: unknown };
        if (body.vanHatter !== true || typeof body.mmPerPixel !== "number" || !(body.mmPerPixel > 0)) return;
        const kepUrl = typeof body.kepUrl === "string" && body.kepUrl.startsWith("/") && !body.kepUrl.startsWith("//")
          ? body.kepUrl
          : "/api/hatter-kep";
        const imageResponse = await fetch(kepUrl, { signal: controller.signal, cache: "no-store" });
        if (!imageResponse.ok) return;
        const blob = await imageResponse.blob();
        objectUrl = URL.createObjectURL(blob);
        const image = await loadHtmlImage(objectUrl);
        if (cancelled || hatterForras.current === "dokumentum" || hatterForras.current === "fajl") return;
        if (image.naturalWidth <= 0 || image.naturalHeight <= 0) return;
        hatterForras.current = "desktop";
        setBackground({
          image,
          widthPx: image.naturalWidth,
          heightPx: image.naturalHeight,
          mmPerPixel: body.mmPerPixel,
        });
        setHatterDoc({ mmPerPixel: body.mmPerPixel, contentType: "image/png" });
      } catch {
        /* nincs asztali háttér */
      } finally {
        if (objectUrl) URL.revokeObjectURL(objectUrl);
      }
    })();
    return () => {
      cancelled = true;
      controller.abort();
    };
  }, []);

  useEffect(() => {
    jelezGumivonal(falLanc != null || seta != null || bemutato);
  }, [falLanc, seta, bemutato]);

  useEffect(() => {
    jelezGumivonal(falLancRef.current != null || setaRef.current != null || bemutatoRef.current);
    const onShift = (event: KeyboardEvent) => {
      if (event.key !== "Shift") return;
      const raw = kurzorRef.current;
      const lanc = falLancRef.current;
      if (!raw || !lanc) return;
      const shift = event.type === "keydown";
      shiftRef.current = shift;
      const cel = falCelPont(modelRef.current, raw.x, raw.y, lanc, shift);
      setGumi((prev) => (prev && prev.x === cel.x && prev.y === cel.y && prev.nodeId === cel.nodeId ? prev : cel));
    };
    window.addEventListener("keydown", onShift);
    window.addEventListener("keyup", onShift);
    return () => {
      window.removeEventListener("keydown", onShift);
      window.removeEventListener("keyup", onShift);
    };
  }, []);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape" && setaEscape(Boolean(setaRef.current || bemutatoRef.current), Boolean(document.fullscreenElement)) === "lap") {
        event.preventDefault();
        event.stopPropagation();
        zarSeta();
        return;
      }
      if (event.key === "Escape" && falLancRef.current) {
        event.preventDefault();
        event.stopPropagation();
        elvetGumivonal();
        return;
      }
      const tag = (event.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "SELECT" || tag === "TEXTAREA") return;
      if (event.ctrlKey && !event.altKey && !event.shiftKey) {
        const key = event.key.toLowerCase();
        if (key === "z") {
          event.preventDefault();
          tortenetAllapot("vissza");
          return;
        }
        if (key === "y") {
          event.preventDefault();
          tortenetAllapot("ujra");
          return;
        }
      }
      if (event.key === "F11") {
        event.preventDefault();
        valtTeljesKepernyo("valt");
        return;
      }
      if (event.key === "Enter") commitDraft();
      if (event.key === "Escape") {
        if (document.fullscreenElement) {
          event.preventDefault();
          valtTeljesKepernyo("ki");
          return;
        }
        if (nativKepernyo("ki")) {
          event.preventDefault();
          return;
        }
        if (tool === "meret") {
          if (meresVazlatRef.current.pontok.length > 0 || meresVazlatRef.current.zart) {
            uresitRajz();
            setStatus("A félkész mérés elvetve.");
          }
        } else {
          uresitRajz();
        }
        if (kalibralas) cancelCalibration();
      }
      if ((setaRef.current || bemutatoRef.current) && event.key === "Delete") {
        event.preventDefault();
        return;
      }
      if (event.key === "Delete" && !kalibralas && kijelolesSzam(selectionRef.current) > 0) {
        event.preventDefault();
        torolKijelolt();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  function eszkozCimke(id: number | null): string {
    if (id == null) return "";
    return eszkozok.find((item) => item.id === id)?.name ?? `eszköz ${id}`;
  }

  function aktivFalEszkoz(): EszkozSor | null {
    if (eszkozId == null) return null;
    const eszkoz = eszkozok.find((item) => item.id === eszkozId) ?? null;
    if (!eszkoz || !falazoEszkoz(eszkoz)) return null;
    return eszkoz;
  }

  function onEszkoz(id: number) {
    setEszkozId(id);
    const eszkoz = eszkozok.find((item) => item.id === id);
    if (!eszkoz) return;
    if (gepeszetEszkoz(eszkoz)) {
      setTool("szerelveny");
      uresitRajz();
      setStatus(eszkoz.name);
      return;
    }
    if (berendezesEszkoz(eszkoz)) {
      setButorKind(butorFajtaANevbol(eszkoz.name) ?? "SZEKRENY");
      setTool("butor");
      uresitRajz();
      setStatus(eszkoz.name);
      return;
    }
    if (villamosEszkoz(eszkoz)) {
      if (kabelEszkoz(eszkoz)) {
        setRouteSystem("VILLAMOS");
        chooseTool("nyomvonal");
        setStatus(`${eszkoz.name}: a Szakág, Villamos, Nyomvonal pontjai. Enter rögzíti.`);
        return;
      }
      setElectricalKind(villamosFajta(eszkoz));
      setTool("dugalj");
      uresitRajz();
      setStatus(eszkoz.name);
      return;
    }
    const discipline = wallDisciplineOf(eszkoz);
    const thickness = thicknessMmOf(eszkoz);
    if (selectedWall) {
      rogzit(updateWall(modelRef.current, selectedWall.id, {
        eszkozId: id,
        ...(discipline ? { discipline } : {}),
        ...(thickness ? { thicknessMm: thickness } : {}),
      }));
      setStatus(discipline
        ? `A fal eszköze: ${eszkoz.name}. A többi fal nem változott.`
        : "Az eszköz a kijelölt falra került.");
      return;
    }
    setStatus(falazoEszkoz(eszkoz) ? falStatusz(eszkoz) : `Eszköz: ${eszkoz.name}.`);
  }

  function valtAg(section: string) {
    setNyitottAg((prev) => {
      const next = new Set(prev);
      if (next.has(section)) next.delete(section);
      else next.add(section);
      return next;
    });
  }

  function palettaNyit(id: PalettaId) {
    setCsukottPaletta((prev) => (prev[id] ? { ...prev, [id]: false } : prev));
  }

  function palettaCsuk(id: PalettaId) {
    setCsukottPaletta((prev) => ({ ...prev, [id]: !prev[id] }));
  }

  function inditFal() {
    palettaNyit("eszkozfa");
    setNyitottAg((prev) => (prev.has("Fal") ? prev : new Set(prev).add("Fal")));
    const parancs = falParancs(eszkozok, eszkozId);
    if (parancs.eszkoz) setEszkozId(parancs.eszkoz.id);
    setTool("fal");
    uresitRajz();
    setStatus(parancs.status);
  }

  function inditVillamos(kind?: DeviceKind) {
    palettaNyit("eszkozfa");
    setNyitottAg((prev) => (prev.has("Villamos") ? prev : new Set(prev).add("Villamos")));
    setTool("dugalj");
    uresitRajz();
    const valasztott = villamosValasztas(eszkozok, eszkozId, kind ?? null);
    if (!valasztott) {
      setStatus(NINCS_VILLAMOS_ESZKOZ);
      return;
    }
    setEszkozId(valasztott.id);
    setElectricalKind(villamosFajta(valasztott));
    setStatus(valasztott.name);
  }

  async function atveszVillamost() {
    let body: unknown = null;
    try {
      const response = await fetch("/api/villamos-jelek", { cache: "no-store", headers: { Accept: "application/json" } });
      if (response.ok) body = await response.json();
    } catch {
      body = null;
    }
    const olvasott = olvasVillamosJelek(body);
    if (olvasott.jelek.length === 0) {
      setStatus("A régi tervben nincs villamos jel.");
      return;
    }
    const elfogad = window.confirm("A régi villamos jeleket milliméterbe tesszük a rajz méretarányával. A régi réteg megmarad.");
    const eredmeny = villamosAtvetel(
      modelRef.current,
      olvasott.jelek,
      olvasott.mmPerPixel,
      elfogad,
      aktivBelmagassagMost(),
      eszkozok,
    );
    if (!eredmeny.irt) {
      setStatus(eredmeny.uzenet);
      return;
    }
    rogzit(eredmeny.model);
    setStatus(eredmeny.uzenet);
  }

  function commitSzereles() {
    if (!selectedElectrical) return;
    const value = Number(mountText.trim().replace(",", "."));
    const next = allitSzereles(modelRef.current, selectedElectrical.id, value, aktivBelmagassagMost());
    if (next === modelRef.current) return;
    rogzit(next);
    const mentett = next.electrical.find((device) => device.id === selectedElectrical.id);
    if (mentett?.mountMm != null) setMountText(String(Math.round(mentett.mountMm)));
    setStatus(`Szerelési magasság ${Math.round(mentett?.mountMm ?? value)} mm.`);
  }

  function chooseTool(next: Tool) {
    setTool(next);
    uresitRajz();
    if (next === "ajto") {
      setOpeningKind("AJTO");
      setOffsetText("300");
      setWidthText("900");
      setHeightText("2100");
      setSillText("0");
    }
    if (next === "ablak") {
      setOpeningKind("ABLAK");
      setOffsetText("300");
      setWidthText("1200");
      setHeightText("1500");
      setSillText("900");
    }
    if (next === "kijeloles") {
      setStatus("Kijelölés: kattintson egy falra, vagy egy helyiség belsejébe.");
    }
    if (next === "meret") setStatus("Méret: első kattintás a kezdőpont, a második a végpont. Enter vagy dupla kattintás zárja.");
    if (next === "tengely") setStatus(TENGELY_STATUSZ);
    if (next === "metszet") setStatus(METSZET_STATUSZ);
    if (next === "tolas") setStatus("Tolás: húzd a rajzot.");
  }

  function applySelection(next: Selection, statusText?: string) {
    selectionRef.current = next;
    setSelection(next);
    if (statusText) setStatus(statusText);
  }

  function selectWall(id: string) {
    const wall = model.walls.find((item) => item.id === id);
    if (wall) setEszkozId(wall.eszkozId);
    applySelection({ ...URES_KIJELOLES, wallIds: [id] }, "Húzd a kijelölt elemet.");
  }

  function selectRoom(id: string) {
    const room = namedRooms.find((item) => item.id === id);
    applySelection({ ...URES_KIJELOLES, roomId: id }, room ? `Terület kijelölve: ${room.name}.` : "Terület kijelölve.");
  }

  function clearSelection() {
    applySelection(URES_KIJELOLES, "Nincs kijelölés.");
  }

  function setAktivButorok(next: readonly Butor[]) {
    rogzit(butorokAModellen(modelRef.current, next));
  }

  function setAktivLepcsok(next: readonly Lepcso[]) {
    rogzit(lepcokAModellen(modelRef.current, next));
  }

  function setAktivPillerek(next: readonly Piller[]) {
    rogzit(pillerekAModellen(modelRef.current, next));
  }

  function kezdoHuzas() {
    dragBase.current = modelRef.current;
    dragButor.current = butorRef.current.map((item) => ({ ...item }));
    dragSzerelveny.current = (modelRef.current.szerelvenyek ?? []).map((item) => ({ ...item }));
    dragLepcso.current = (modelRef.current.lepcok ?? []).map((item) => ({ ...item }));
    dragPiller.current = (modelRef.current.pillerek ?? []).map((item) => ({ ...item }));
  }

  function removeSelection() {
    torolKijelolt();
  }

  function aktivMetszetLista(epuletMost: SzintesEpulet = epuletRef.current): MetszetVonal[] {
    return epuletMost.szintek.find((szint) => szint.id === aktivSzintRef.current)?.metszet ?? [];
  }

  function irMetszet(lista: readonly MetszetVonal[], tortenelbe: boolean) {
    const id = aktivSzintRef.current;
    const model = modelRef.current;
    let forras = epuletRef.current;
    const index = forras.szintek.findIndex((szint) => szint.id === id);
    if (index >= 0 && forras.szintek[index].model !== model) {
      const szintek = forras.szintek.slice();
      szintek[index] = { ...szintek[index], model };
      forras = { szintek };
    }
    const kov = epuletMetszet(forras, id, lista) as SzintesEpulet;
    if (kov === epuletRef.current) return;
    if (tortenelbe) jegyezEpulet(kov);
    epuletRef.current = kov;
    setEpulet(kov);
  }

  function kijelolesParancs(muvelet: "masol" | "tukroz") {
    const sel = selectionRef.current;
    const lista = aktivMetszetLista();
    const eredmeny = muvelet === "masol"
      ? masolKijeloles(modelRef.current, sel, lista)
      : tukrozKijeloles(modelRef.current, sel, lista);
    if (!eredmeny.valtozott) {
      setStatus(eredmeny.statusz);
      return;
    }
    const szintId = aktivSzintRef.current;
    const alap = {
      szintek: epuletRef.current.szintek.map((szint) => (
        szint.id === szintId ? { ...szint, model: eredmeny.model } : szint
      )),
    };
    const building = epuletMetszet(alap, szintId, eredmeny.metszet) as SzintesEpulet;
    const aktiv = building.szintek.find((szint) => szint.id === szintId);
    const modell = aktiv?.model ?? eredmeny.model;
    jegyezEpulet(building);
    epuletRef.current = building;
    modelRef.current = modell;
    setEpulet(building);
    setModel(modell);
    setStatus(eredmeny.statusz);
  }

  function torolKijelolt() {
    const current = selectionRef.current;
    const id = aktivSzintRef.current;
    let building = epuletRef.current;
    let nextModel = modelRef.current;
    if (current.metszetIds.length > 0) {
      building = epuletMetszet(building, id, metszetTorol(aktivMetszetLista(building), current.metszetIds)) as SzintesEpulet;
    }
    const vanMas = kijelolesSzam(current) > current.metszetIds.length;
    if (vanMas) {
      nextModel = listaNelkul(deleteSelection(nextModel, current), current);
      building = {
        szintek: building.szintek.map((szint) => (
          szint.id === id ? { ...szint, model: nextModel } : szint
        )),
      };
    }
    if (building === epuletRef.current && nextModel === modelRef.current) {
      applySelection(URES_KIJELOLES, "Kijelölés törölve.");
      return;
    }
    jegyezEpulet(building);
    epuletRef.current = building;
    modelRef.current = nextModel;
    setEpulet(building);
    setModel(nextModel);
    applySelection(URES_KIJELOLES, "Kijelölés törölve.");
  }

  function onDragStart(hit: DragHit, shift: boolean) {
    const current = selectionRef.current;
    let next = current;
    if (hit && hit.kind !== "room" && shift) next = toggleHit(current, hit);
    else if (hit && hit.kind !== "room" && !hasHit(current, hit)) next = onlyHit(hit);
    selectionRef.current = next;
    setSelection(next);
    kezdoHuzas();
    if (kijelolesSzam(next) > 0) setStatus("Húzd a kijelölt elemet.");
  }

  function onSzerelvenyPointerDown(id: string, shift: boolean) {
    const current = selectionRef.current;
    const next: Selection = shift
      ? {
        ...current,
        roomId: null,
        szerelvenyIds: current.szerelvenyIds.includes(id)
          ? current.szerelvenyIds.filter((item) => item !== id)
          : [...current.szerelvenyIds, id],
      }
      : { ...URES_KIJELOLES, szerelvenyIds: [id] };
    selectionRef.current = next;
    setSelection(next);
    kezdoHuzas();
    if (next.szerelvenyIds.length > 0) setStatus("Húzd a szerelvényt a falon vagy a helyiségben.");
  }

  function onButorPointerDown(id: string, shift: boolean) {
    const current = selectionRef.current;
    const next: Selection = shift
      ? {
        ...current,
        roomId: null,
        butorIds: current.butorIds.includes(id)
          ? current.butorIds.filter((item) => item !== id)
          : [...current.butorIds, id],
      }
      : { ...URES_KIJELOLES, butorIds: [id] };
    selectionRef.current = next;
    setSelection(next);
    kezdoHuzas();
    if (next.butorIds.length > 0) setStatus(sugo.butorKijelolve);
  }

  function onSzerkezetPointerDown(kind: "lepcso" | "piller", id: string, shift: boolean) {
    const current = selectionRef.current;
    const next: Selection = kind === "lepcso"
      ? shift
        ? {
          ...current,
          roomId: null,
          lepcsoIds: current.lepcsoIds.includes(id)
            ? current.lepcsoIds.filter((item) => item !== id)
            : [...current.lepcsoIds, id],
        }
        : { ...URES_KIJELOLES, lepcsoIds: [id] }
      : shift
        ? {
          ...current,
          roomId: null,
          pillerIds: current.pillerIds.includes(id)
            ? current.pillerIds.filter((item) => item !== id)
            : [...current.pillerIds, id],
        }
        : { ...URES_KIJELOLES, pillerIds: [id] };
    selectionRef.current = next;
    setSelection(next);
    kezdoHuzas();
    setStatus(kind === "lepcso" ? "Lépcső kijelölve." : "Pillér kijelölve.");
  }

  function onMeresPointerDown(id: string, shift: boolean) {
    const current = selectionRef.current;
    const next: Selection = shift
      ? {
        ...current,
        roomId: null,
        meresIds: current.meresIds.includes(id)
          ? current.meresIds.filter((item) => item !== id)
          : [...current.meresIds, id],
      }
      : { ...URES_KIJELOLES, meresIds: [id] };
    const meres = (modelRef.current.meresek ?? []).find((item) => item.id === id);
    const felirat = meres ? meresFelirata(meres) : "";
    applySelection(next, felirat ? `Mérővonal: ${felirat}` : "Mérővonal kijelölve.");
  }

  function onTengelyPointerDown(id: string, shift: boolean) {
    const current = selectionRef.current;
    const next: Selection = shift
      ? {
        ...current,
        roomId: null,
        tengelyIds: current.tengelyIds.includes(id)
          ? current.tengelyIds.filter((item) => item !== id)
          : [...current.tengelyIds, id],
      }
      : { ...URES_KIJELOLES, tengelyIds: [id] };
    const tengely = (modelRef.current.tengelyek ?? []).find((item) => item.id === id);
    applySelection(
      next,
      tengely
        ? `Tengely ${tengely.label} kijelölve. Húzd a tengelye mentén. Delete törli.`
        : "Tengely kijelölve. Húzd a tengelye mentén. Delete törli.",
    );
    kezdoHuzas();
  }

  function onMetszetPointerDown(id: string, shift: boolean) {
    const current = selectionRef.current;
    const next: Selection = shift
      ? {
        ...current,
        roomId: null,
        metszetIds: current.metszetIds.includes(id)
          ? current.metszetIds.filter((item) => item !== id)
          : [...current.metszetIds, id],
      }
      : { ...URES_KIJELOLES, metszetIds: [id] };
    const vonal = aktivMetszetLista().find((item) => item.id === id);
    applySelection(
      next,
      vonal
        ? `Metszetvonal ${vonal.jel} kijelölve. A végpont fogópont, Delete törli.`
        : "Metszetvonal kijelölve. A végpont fogópont, Delete törli.",
    );
    kezdoHuzas();
    dragMetszet.current = aktivMetszetLista().map((item) => ({ ...item }));
  }

  function onMetszetFogStart() {
    dragMetszet.current = aktivMetszetLista().map((vonal) => ({ ...vonal }));
  }

  function onMetszetFogMove(id: string, veg: MetszetVeg, x: number, y: number) {
    if (!dragMetszet.current) return;
    irMetszet(metszetVegpont(dragMetszet.current, id, veg, x, y), false);
  }

  function onMetszetFogEnd() {
    jegyezEpulet(epuletRef.current);
  }

  function onDragMove(dx: number, dy: number) {
    const base = dragBase.current;
    if (!base) return;
    const sel = selectionRef.current;
    let next = translateSelection(base, sel, dx, dy);
    const mozgoFal = new Set(sel.wallIds);
    if (dragButor.current && sel.butorIds.length > 0) {
      next = butorokAModellen(next, mozgatButorTervben(base, dragButor.current, sel.butorIds, dx, dy, mozgoFal));
    }
    if (dragSzerelveny.current && sel.szerelvenyIds.length > 0) {
      next = { ...next, szerelvenyek: mozgatSzerelvenyLista(base, dragSzerelveny.current, sel.szerelvenyIds, dx, dy, mozgoFal) };
    }
    if (dragLepcso.current && sel.lepcsoIds.length > 0) {
      next = lepcokAModellen(next, mozgatLepcsok(dragLepcso.current, sel.lepcsoIds, dx, dy));
    }
    if (dragPiller.current && sel.pillerIds.length > 0) {
      next = pillerekAModellen(next, mozgatPillerek(dragPiller.current, sel.pillerIds, dx, dy));
    }
    if (sel.tengelyIds.length > 0) {
      const mozgatott = tengelyHuz(base, sel.tengelyIds, dx, dy);
      if (mozgatott !== base) next = { ...next, tengelyek: mozgatott.tengelyek };
    }
    modelRef.current = next;
    setModel(next);
    if (sel.metszetIds.length > 0 && dragMetszet.current) {
      irMetszet(metszetHuz(dragMetszet.current, sel.metszetIds, dx, dy), false);
    }
  }

  function onDragEnd() {
    let next = modelRef.current;
    for (const id of selectionRef.current.electricalIds) {
      const device = next.electrical.find((item) => item.id === id);
      if (!device || device.wallId || device.ceiling) continue;
      next = moveDevice(next, id, device.x, device.y);
    }
    rogzit(next);
  }

  function onFogopontStart() {
    kezdoHuzas();
  }

  function onFogopontMove(grip: Fogopont, x: number, y: number, dx: number, dy: number) {
    const base = dragBase.current;
    if (!base) return;
    let eredmeny;
    try {
      eredmeny = huzFogopont(base, grip, x, y, dx, dy);
    } catch {
      setStatus("A nyílás a fal végén megáll.");
      return;
    }
    modelRef.current = eredmeny.model;
    setModel(eredmeny.model);
    if (eredmeny.status) setStatus(eredmeny.status);
    else if (grip.elem === "nyilas") setStatus("A nyílás a falon marad.");
  }

  function onFogopontEnd() {
    jegyez(modelRef.current);
  }

  function commitWallSize() {
    if (!selectedWall) return;
    const thickness = Number(thicknessText.trim().replace(",", "."));
    const height = Number(wallHeightText.trim().replace(",", "."));
    if (!(thickness > 0) || !(height > 0)) {
      setStatus("A vastagság és a magasság legyen pozitív.");
      return;
    }
    rogzit(updateWall(modelRef.current, selectedWall.id, { thicknessMm: thickness, heightMm: height }));
    setStatus("A fal mérete frissült. A többi fal nem mozdult.");
  }

  function commitFalAllapot(allapot: FalAllapot) {
    if (!selectedWall) return;
    rogzit(setFalAllapot(modelRef.current, selectedWall.id, allapot));
    const cimke = allapot === "BONTANDO" ? "Bontandó" : allapot === "MEGLEVO" ? "Meglévő" : "Új";
    setStatus(`A fal állapota: ${cimke}.`);
  }

  function hozzaadFalReteg() {
    if (!selectedWall) return;
    const wallId = selectedWall.id;
    const thicknessMm = Number(ujRetegMm.trim().replace(",", "."));
    const current = modelRef.current;
    const wall = current.walls.find((item) => item.id === wallId);
    if (!wall) return;
    const ids = current.walls.flatMap((item) => (item.retegek ?? []).map((reteg) => reteg.id));
    const reteg = createReteg({ id: freshId("rt", ids), anyag: ujRetegAnyag, thicknessMm, nev: "" });
    if (!reteg) return;
    rogzit(setFalRetegsorok(current, wallId, [...(wall.retegek ?? []), reteg]));
  }

  function torolFalReteg(retegId: string) {
    if (!selectedWall) return;
    const wallId = selectedWall.id;
    const current = modelRef.current;
    const wall = current.walls.find((item) => item.id === wallId);
    if (!wall) return;
    rogzit(setFalRetegsorok(current, wallId, (wall.retegek ?? []).filter((reteg) => reteg.id !== retegId)));
  }

  function commitButorMeret() {
    if (!selectedButor) return;
    const widthMm = Number(butorSzelesseg.trim().replace(",", "."));
    const depthMm = Number(butorMelyseg.trim().replace(",", "."));
    const heightMm = Number(butorMagassag.trim().replace(",", "."));
    const forgatas = Number(butorForgatas.trim().replace(",", "."));
    let next = butorUjMeret(selectedButor, { widthMm, depthMm, heightMm });
    if (Number.isFinite(forgatas)) next = butorElforgat(next, forgatas);
    const nev = butorNev.trim();
    next = nev ? { ...next, name: nev } : { ...next, name: undefined };
    setAktivButorok(butorok.map((item) => (item.id === selectedButor.id ? next : item)));
    setStatus(`${next.name || butorCimke(next.kind)}: ${next.widthMm} × ${next.depthMm} × ${next.heightMm} mm.`);
  }

  function commitSzerelvenyMeret() {
    if (!selectedSzerelveny) return;
    const widthMm = Number(szerelvenySzelesseg.trim().replace(",", "."));
    const depthMm = Number(szerelvenyMelyseg.trim().replace(",", "."));
    const heightMm = Number(szerelvenyMagassag.trim().replace(",", "."));
    const forgatas = Number(szerelvenyForgatas.trim().replace(",", "."));
    let next = szerelvenyUjMeret(selectedSzerelveny, widthMm, depthMm, heightMm);
    if (Number.isFinite(forgatas)) next = { ...next, rotationDeg: forgatas };
    const nev = szerelvenyNev.trim();
    if (nev) next = { ...next, name: nev };
    const lista = szerelvenyek.map((item) => (item.id === next.id ? next : item));
    rogzit({ ...modelRef.current, szerelvenyek: lista });
    setStatus(`${next.name}: ${next.widthMm} × ${next.depthMm} × ${next.heightMm} mm.`);
  }

  function irElemEszkoz(fajta: "butor" | "szerelveny", idSzoveg: string) {
    const id = idSzoveg === "" ? null : Number(idSzoveg);
    const eszkoz = id == null ? null : eszkozok.find((item) => item.id === id) ?? null;
    if (fajta === "butor" && selectedButor) {
      const kind = eszkoz && berendezesEszkoz(eszkoz) ? butorFajtaANevbol(eszkoz.name) ?? selectedButor.kind : selectedButor.kind;
      const next: Butor = {
        ...selectedButor,
        eszkozId: id,
        kind,
        ...(eszkoz ? { name: eszkoz.name } : {}),
      };
      setAktivButorok(butorok.map((item) => (item.id === next.id ? next : item)));
      return;
    }
    if (fajta === "szerelveny" && selectedSzerelveny && eszkoz && gepeszetEszkoz(eszkoz)) {
      const next: GepeszetSzerelveny = {
        ...selectedSzerelveny,
        eszkozId: eszkoz.id,
        name: eszkoz.name,
        fajta: fajtaANevbol(eszkoz.name),
      };
      rogzit({
        ...modelRef.current,
        szerelvenyek: szerelvenyek.map((item) => (item.id === next.id ? next : item)),
      });
    }
  }

  function commitLepcsoMeret() {
    if (!selectedLepcso) return;
    const next = createLepcso({
      ...selectedLepcso,
      widthMm: szam(lepcsoSzelesseg),
      riseMm: szam(lepcsoFellepes),
      runMm: szam(lepcsoBelepes),
      stepCount: szam(lepcsoFok),
    });
    if (!next) {
      setStatus("A lépcső mérete szám legyen.");
      return;
    }
    setAktivLepcsok(lepcok.map((item) => (item.id === next.id ? next : item)));
    const menny = lepcsoMennyiseg(next);
    setStatus(menny.warning ?? `Lépcső: ${next.widthMm} mm széles, ${next.stepCount} fok.`);
  }

  function commitPillerMeret(kind: PillerKind = pillerFajta) {
    if (!selectedPiller) return;
    const oldal = szam(pillerOldal);
    const next = createPiller({
      id: selectedPiller.id,
      x: selectedPiller.x,
      y: selectedPiller.y,
      rotationDeg: selectedPiller.rotationDeg,
      kind,
      widthMm: oldal,
      depthMm: kind === "KOR" ? oldal : oldal,
      heightMm: szam(pillerMagassag),
    });
    if (!next) {
      setStatus("A pillér mérete szám legyen.");
      return;
    }
    setAktivPillerek(pillerek.map((item) => (item.id === next.id ? next : item)));
    setPillerFajta(next.kind);
    setStatus(next.kind === "KOR"
      ? `Pillér: Ø${next.widthMm} mm, ${next.heightMm} mm magas.`
      : `Pillér: ${next.widthMm} mm oldal, ${next.heightMm} mm magas.`);
  }

  function chooseButor(kind: ButorKind) {
    setButorKind(kind);
    setTool("butor");
    uresitRajz();
    setNyitottAg((prev) => (prev.has("Berendezés") ? prev : new Set(prev).add("Berendezés")));
    setStatus(`${butorCimke(kind)}: kattintson a falra vagy a helyiségbe.`);
  }

  function inditGepeszetSzakag() {
    palettaNyit("eszkozfa");
    setNyitottAg((prev) => (prev.has("Gépészet") ? prev : new Set(prev).add("Gépészet")));
    setTool("szerelveny");
    uresitRajz();
    const eszkoz = eszkozok.find((item) => item.id === eszkozId) ?? null;
    if (eszkoz && gepeszetEszkoz(eszkoz)) setStatus(eszkoz.name);
    else setStatus(NINCS_KIVALASZTOTT_ESZKOZ);
  }

  function chooseLepcso() {
    chooseTool("lepcso");
    setStatus("Lépcső: kattintson a közepére.");
  }

  function choosePiller() {
    chooseTool("piller");
    setStatus("Pillér: kattintson a közepére.");
  }

  function placeButorAt(x: number, y: number) {
    if (!butorKind) {
      setStatus(NINCS_KIVALASZTOTT_ESZKOZ);
      return;
    }
    const ids = epulet.szintek.flatMap((szint) => {
      const forras = szint.id === aktivSzintId ? model : szint.model;
      return (forras.butorok ?? []).map((item) => item.id);
    });
    const eszkoz = eszkozok.find((item) => item.id === eszkozId) ?? null;
    const berendezes = eszkoz && berendezesEszkoz(eszkoz) ? eszkoz : null;
    const draft = ujButor(freshId("b", ids), butorKind, x, y, berendezes ? berendezes.id : eszkozId);
    const named = berendezes ? { ...draft, name: berendezes.name } : draft;
    const falon = butorAFalra(model, named, x, y);
    const szobak = detectRooms(model);
    const padlon = !falon && roomAtPoint(szobak, x, y);
    const butor = falon ?? (padlon ? named : falhozIllesztes ? lerakButor(model, named, model.walls.length > 0) : null);
    if (!butor) {
      setStatus("A bútor a falra vagy a helyiségbe tehető.");
      return;
    }
    setAktivButorok([...butorok, butor]);
    applySelection(
      { ...URES_KIJELOLES, butorIds: [butor.id] },
      `${butor.name || butorCimke(butor.kind)} elhelyezve. A szélesség, a mélység és a magasság milliméterben szerkeszthető.`,
    );
  }

  function placeSzerelvenyAt(x: number, y: number) {
    const eszkoz = eszkozok.find((item) => item.id === eszkozId) ?? null;
    if (!eszkoz || !gepeszetEszkoz(eszkoz)) {
      setStatus(NINCS_KIVALASZTOTT_ESZKOZ);
      return;
    }
    const elozo = modelRef.current;
    const next = lerakGepeszet(elozo, { eszkoz, x, y });
    if (next === elozo) {
      setStatus("A szerelvény a falra vagy a helyiségbe tehető.");
      return;
    }
    const uj = (next.szerelvenyek ?? []).find((item) => !(elozo.szerelvenyek ?? []).some((regi) => regi.id === item.id));
    rogzit(next);
    if (uj) applySelection({ ...URES_KIJELOLES, szerelvenyIds: [uj.id] }, `${eszkoz.name} lerakva.`);
    else setStatus(`${eszkoz.name} lerakva.`);
  }

  function placeLepcsoAt(x: number, y: number) {
    const ids = epulet.szintek.flatMap((szint) => {
      const forras = szint.id === aktivSzintId ? model : szint.model;
      return (forras.lepcok ?? []).map((item) => item.id);
    });
    const lepcso = ujLepcso(freshId("lc", ids), x, y);
    if (!lepcso) return;
    setAktivLepcsok([...lepcok, lepcso]);
    const menny = lepcsoMennyiseg(lepcso);
    applySelection(
      { ...URES_KIJELOLES, lepcsoIds: [lepcso.id] },
      menny.warning ?? "Lépcső elhelyezve. A szélesség, a fellépés, a belépés és a fokszám szerkeszthető.",
    );
  }

  function placePillerAt(x: number, y: number) {
    const ids = epulet.szintek.flatMap((szint) => {
      const forras = szint.id === aktivSzintId ? model : szint.model;
      return (forras.pillerek ?? []).map((item) => item.id);
    });
    const piller = ujPiller(freshId("pl", ids), x, y);
    if (!piller) return;
    setAktivPillerek([...pillerek, piller]);
    applySelection(
      { ...URES_KIJELOLES, pillerIds: [piller.id] },
      "Pillér elhelyezve. Az oldal vagy az átmérő, a magasság és a forma szerkeszthető.",
    );
  }

  function rogzitKetPontFal(
    a: { x: number; y: number },
    b: { x: number; y: number },
    eszkoz: EszkozSor,
  ): boolean {
    const before = new Set(detectRooms(modelRef.current).map((room) => room.id));
    const next = falKetPontbol(modelRef.current, a, b, eszkoz);
    if (next === modelRef.current) {
      setStatus("A pontok egybeesnek.");
      return false;
    }
    rogzit(next);
    uresitRajz();
    const created = detectRooms(next).filter((room) => !before.has(room.id));
    if (created.length > 0) {
      const room = created[0];
      setStatus(`Helyiség: ${room.name}, ${room.areaM2.toFixed(2)} m².`);
      return true;
    }
    setStatus("Fal rögzítve. A vonallánc egy fal; a T-csatlakozás kettévágja a fogadó falat.");
    return true;
  }

  function rogzitHelyiseg(falak: readonly FalJelolt[], eszkoz: EszkozSor): boolean {
    let next = modelRef.current;
    const before = new Set(detectRooms(next).map((room) => room.id));
    for (const fal of falak) {
      const step = falKetPontbol(next, { x: fal.x1, y: fal.y1 }, { x: fal.x2, y: fal.y2 }, eszkoz);
      if (step === next) {
        setStatus("A pontok egybeesnek.");
        return false;
      }
      next = step;
    }
    rogzit(next);
    uresitRajz();
    const created = detectRooms(next).filter((room) => !before.has(room.id));
    if (created[0]) {
      setStatus(`Helyiség: ${created[0].name}, ${created[0].areaM2.toFixed(2)} m².`);
      return true;
    }
    setStatus(`${falak.length} fal rögzítve a kiválasztott eszközzel.`);
    return true;
  }

  function meresRogzit() {
    const lezar = meresLezar(meresVazlatRef.current);
    if (!lezar) {
      setStatus("A méréshez legalább két pont kell.");
      return;
    }
    const id = freshId("m", (modelRef.current.meresek ?? []).map((item) => item.id));
    rogzit(meresHozzaad(modelRef.current, { id, fajta: lezar.fajta, pontok: lezar.pontok }));
    uresitRajz();
    applySelection(
      { ...URES_KIJELOLES, meresIds: [id] },
      lezar.felirat ? `Mérés: ${lezar.felirat}` : "Mérés rögzítve, területfelirat nélkül.",
    );
  }

  function falKattintas(raw: Point, shift: boolean) {
    shiftRef.current = shift;
    const eszkoz = aktivFalEszkoz();
    if (!eszkoz) {
      setStatus(NINCS_FALAZO);
      return;
    }
    const lanc = falLancRef.current;
    const cel = falCelPont(modelRef.current, raw.x, raw.y, lanc, shift);
    if (!lanc) {
      utolsoFalKattintas.current = { ido: Date.now(), szakasztRakott: false };
      irFalLanc(falLancIndit(cel));
      setStatus(`${eszkoz.name}: a következő pont. A kezdőpont zárja a helyiséget.`);
      return;
    }
    const kov = falLancKattintas(lanc, cel);
    if (!kov.szakasz) {
      utolsoFalKattintas.current = { ido: Date.now(), szakasztRakott: false };
      setStatus("A pontok egybeesnek.");
      return;
    }
    const elotte = modelRef.current;
    const szobak = new Set(detectRooms(elotte).map((room) => room.id));
    const next = falKetPontbol(
      elotte,
      kov.szakasz.a,
      kov.szakasz.b,
      eszkoz,
      falMagassagMm(aktivBelmagassagMost(), falMagassagSzoveg),
    );
    if (next === elotte) {
      utolsoFalKattintas.current = { ido: Date.now(), szakasztRakott: false };
      setStatus("A pontok egybeesnek.");
      return;
    }
    rogzit(next);
    utolsoFalKattintas.current = { ido: Date.now(), szakasztRakott: true };
    const friss = kov.lanc
      ? {
          ...kov.lanc,
          kezdo: falCsomopont(next, kov.lanc.kezdo),
          utolso: falCsomopont(next, kov.lanc.utolso),
        }
      : null;
    irFalLanc(friss);
    const uj = detectRooms(next).filter((room) => !szobak.has(room.id));
    if (uj[0]) {
      const nev = roomNamesRef.current[uj[0].id]?.trim() || uj[0].name;
      setStatus(`Helyiség: ${nev}, ${uj[0].areaM2.toFixed(2)} m².`);
      return;
    }
    setStatus(friss
      ? `${eszkoz.name}: a következő pont. A kezdőpont zárja a helyiséget.`
      : "Fal rögzítve.");
  }

  function commitDraft(points?: DraftPoint[]) {
    if (tool === "meret") {
      meresRogzit();
      return;
    }
    const source = points ?? draft;
    if (tool !== "fal" && tool !== "nyomvonal") return;
    if (tool === "fal") {
      if (!aktivFalEszkoz()) {
        setStatus(NINCS_FALAZO);
        return;
      }
      if (!falLancRef.current) return;
      befejezFalLanc(false);
      return;
    }
    if (source.length < 2) {
      setStatus("A nyomvonalhoz legalább két pont kell.");
      return;
    }
    if (tool === "nyomvonal") {
      const points = source.map((point) => ({ x: point.x, y: point.y }));
      if (isMepSystem(routeSystem)) {
        const route = mepRoute({
          id: freshId("p", model.routes.map((item) => item.id)),
          eszkozId,
          system: routeSystem,
          points,
        });
        rogzit(withMepRoute(modelRef.current, route));
        uresitRajz();
        setStatus(`Nyomvonal rögzítve, ${routeLengthM(route).toFixed(2)} m.`);
        return;
      }
      rogzit(addRoute(modelRef.current, { eszkozId, system: routeSystem, points }));
      uresitRajz();
      setStatus(`Nyomvonal rögzítve, ${routeLengthM({ points }).toFixed(2)} m.`);
    }
  }

  function vanAlaprajz(): boolean {
    return background != null && background.mmPerPixel > 0 && kalibralas == null;
  }

  async function keresJelolteket() {
    if (!vanAlaprajz() || !background) {
      setStatus(kalibralas ? "Előbb adja meg a rajz méretarányát." : "Nincs betöltött alaprajz.");
      return;
    }
    let szakaszok = pdfHatter.current ? await pdfFalSzakaszok(background.mmPerPixel) : [];
    if (szakaszok.length === 0 && pdfHatter.current && pdfVonalak.length > 0) szakaszok = pdfVonalak;
    if (szakaszok.length > 0) {
      alkalmazJelolteket(falJeloltVonalak(szakaszok));
      return;
    }
    const pixels = alaprajzPixelek(background.image, background.widthPx, background.heightPx);
    if (!pixels) {
      setJeloltek([]);
      setJeloltIndex(0);
      setKottaElhagyva(0);
      setSraffElhagyva(0);
      setStatus("A rajz képpontjai nem olvashatók.");
      return;
    }
    alkalmazJelolteket(falJelolt({
      width: background.widthPx,
      height: background.heightPx,
      pixels,
      mmPerPixel: background.mmPerPixel,
    }));
  }

  function alkalmazJelolteket(eredmeny: FalJeloltEredmeny) {
    const lista = jeloltLista(eredmeny);
    setJeloltek(lista);
    setJeloltIndex(0);
    setKottaElhagyva(eredmeny.kottaElhagyva);
    setSraffElhagyva(eredmeny.sraffElhagyva);
    setStatus(jeloltStatusz(lista, eredmeny.kottaElhagyva, eredmeny.sraffElhagyva));
  }

  function torolKijeloltJeloltet(): JeloltListaElem | null {
    const jelolt = jeloltek[jeloltIndex];
    if (!jelolt) return null;
    const next = jeloltek.filter((_, index) => index !== jeloltIndex);
    setJeloltek(next);
    setJeloltIndex(Math.min(jeloltIndex, Math.max(0, next.length - 1)));
    return jelolt;
  }

  function elfogadJelolt() {
    const elem = jeloltek[jeloltIndex];
    if (!elem) return;
    const eszkoz = aktivFalEszkoz();
    const dontes = jeloltElfogadas(vanAlaprajz(), eszkoz != null);
    if (dontes === "nincs-eszkoz") {
      setStatus(sugo.nincsEszkoz);
      return;
    }
    if (dontes !== "fal" || !eszkoz) return;
    const fal = elem.falak[0];
    if (!fal) return;
    const kesz = elem.fajta === "helyiseg"
      ? rogzitHelyiseg(elem.falak, eszkoz)
      : rogzitKetPontFal({ x: fal.x1, y: fal.y1 }, { x: fal.x2, y: fal.y2 }, eszkoz);
    if (kesz) torolKijeloltJeloltet();
  }

  function elvetJelolt() {
    if (!torolKijeloltJeloltet()) return;
    setStatus("A jelölt elvetve.");
  }

  function placeRoof(kind: "LAPOS" | "NYEREG") {
    const pitch = Number(pitchText.trim().replace(",", "."));
    const eave = Number(eaveText.trim().replace(",", "."));
    if (!Number.isFinite(pitch) || pitch < 0 || !Number.isFinite(eave) || eave < 0) {
      setStatus("A lejtés és az eresz nem lehet negatív szám.");
      return;
    }
    const id = freshId("t", []);
    rogzit(withRoofs(modelRef.current, [{
      id,
      kind,
      eszkozId,
      roomIds: [],
      pitchPermille: pitch,
      eaveMm: eave,
    }]));
    const empty = rooms.length === 0 ? " Nincs zárt helyiség, a felület 0 m²." : "";
    setStatus(kind === "LAPOS" ? `Lapostető rögzítve.${empty}` : `Nyeregtető rögzítve.${empty}`);
  }

  function downloadGltf() {
    void downloadBuildingGlb(model).then(
      () => setStatus("glTF letöltve."),
      () => setStatus("A glTF export nem sikerült."),
    );
  }

  function commitKijeloltNyilas() {
    const openingId = selectionRef.current.openingIds.length === 1 ? selectionRef.current.openingIds[0] : null;
    if (!openingId) return;
    const opening = modelRef.current.openings.find((item) => item.id === openingId);
    if (!opening) return;
    const offsetMm = szam(offsetText);
    const widthMm = szam(widthText);
    const heightMm = szam(heightText);
    const sillMm = szam(sillText);
    if (
      offsetMm === opening.offsetMm
      && widthMm === opening.widthMm
      && heightMm === opening.heightMm
      && sillMm === opening.sillMm
      && openingKind === opening.kind
    ) return;
    const result = updateOpening(modelRef.current, opening.id, {
      offsetMm,
      widthMm,
      heightMm,
      sillMm,
      kind: openingKind,
    });
    if (!result.ok) {
      setStatus(result.error);
      return;
    }
    rogzit(result.model);
    setStatus("A nyílás mérete frissült.");
  }

  function commitSpaletta() {
    const openingId = selectionRef.current.openingIds.length === 1 ? selectionRef.current.openingIds[0] : null;
    if (!openingId) return;
    const opening = modelRef.current.openings.find((item) => item.id === openingId);
    if (!opening) return;
    const wall = modelRef.current.walls.find((item) => item.id === opening.wallId);
    if (!wall) return;
    const irt = szam(spalettaText);
    const most = nyitasSpalettaMm(wall, opening, eszkozok);
    if (Number.isFinite(irt) && Math.abs(irt - most) < 0.5 && (
      opening.spalettaMm === undefined || Math.abs(opening.spalettaMm - Math.round(irt)) < 0.5
    )) return;
    const result = irNyilasSpaletta(modelRef.current, opening.id, irt);
    if (!result.ok) {
      setStatus(result.error);
      return;
    }
    if (result.model === modelRef.current) return;
    rogzit(result.model);
    setStatus("A spaletta frissült.");
  }

  function placeOpening() {
    const wallId = selection.wallIds[0] ?? null;
    if (!wallId) {
      setStatus("Először jelöljön ki egy falat.");
      return;
    }
    const result = addOpening(modelRef.current, {
      wallId,
      eszkozId,
      kind: openingKind,
      offsetMm: Number(offsetText),
      widthMm: Number(widthText),
      heightMm: Number(heightText),
      sillMm: Number(sillText),
    });
    if (!result.ok) {
      setStatus(result.error);
      return;
    }
    rogzit(result.model);
    setStatus("Nyílászáró elhelyezve.");
  }

  function irMezo(roomId: string, mezo: HelyisegMezo, nyers: string) {
    const room = detectRooms(modelRef.current).find((item) => item.id === roomId);
    if (!room) return;
    const eszkozId = nyers === "" ? null : Number(nyers);
    if (eszkozId !== null && !Number.isFinite(eszkozId)) return;
    const next = irHelyisegMezo(modelRef.current, room, mezo, eszkozId);
    if (next === modelRef.current) return;
    rogzit(next);
    setStatus(eszkozId === null ? "A mező üres, nincs mennyiségsor." : "A helyiség eszköze frissült.");
  }

  function irPadloMinta(roomId: string, nyers: string) {
    const minta = lerakasMinta(nyers);
    if (!minta) return;
    const next = irPadloLerakas(modelRef.current, roomId, { minta });
    if (next === modelRef.current) return;
    rogzit(next);
    setStatus("A padló lerakása frissült.");
  }

  function irPadloIrany(roomId: string, nyers: string) {
    const irany = lapIrany(nyers);
    if (!irany) return;
    const next = irPadloLerakas(modelRef.current, roomId, { irany });
    if (next === modelRef.current) return;
    rogzit(next);
    setStatus("A lap iránya frissült.");
  }

  function padloIranyErtek(roomId: string): string {
    const mentett = padloLerakas(model, roomId).irany;
    if (mentett) return mentett;
    const id = helyisegMezoEszkozId(model, roomId, "PADLOBURKOLAT");
    const eszkoz = id == null ? undefined : eszkozok.find((item) => item.id === id);
    return alapLapIrany(eszkoz?.anyagSzelessegMm, eszkoz?.anyagMagassagMm);
  }

  function hozzaadFodemReteg(roomId: string) {
    const room = detectRooms(modelRef.current).find((item) => item.id === roomId);
    if (!room) return;
    const eszkoz = eszkozok.find((item) => String(item.id) === ujFodemEszkoz);
    if (!eszkoz) {
      setStatus("Válasszon eszközt a katalógusból.");
      return;
    }
    const current = modelRef.current;
    const ids = (current.fodemRetegek ?? []).flatMap((sor) => sor.retegek.map((reteg) => reteg.id));
    const kesz = fodemRetegSor({
      id: freshId("fr", ids),
      eszkozId: eszkoz.id,
      nev: eszkoz.name,
      vastagsagMm: eszkoz.vastagsagMm,
      szerep: eszkoz.szerep,
    });
    if (!kesz) return;
    const meglevo = fodemRetegekOf(current.fodemRetegek, roomId);
    rogzit(setFodemRetegek(current, roomId, [...meglevo, kesz.reteg]));
    setStatus(kesz.hianyzoVastagsag ? NINCS_VASTAGSAG : `${eszkoz.name} a födém rétegrendjében.`);
  }

  function commitFodemVastagsag(roomId: string, retegId: string, nyers: string) {
    const current = modelRef.current;
    const lista = fodemRetegekOf(current.fodemRetegek, roomId);
    const sor = lista.find((reteg) => reteg.id === retegId);
    if (!sor) return;
    const thicknessMm = clampFodemMm(Number(nyers.trim().replace(",", ".")));
    if (thicknessMm === sor.thicknessMm) return;
    rogzit(setFodemRetegek(current, roomId, lista.map((reteg) => (
      reteg.id === retegId ? { ...reteg, thicknessMm } : reteg
    ))));
  }

  function torolFodemReteg(roomId: string, retegId: string) {
    const current = modelRef.current;
    const lista = fodemRetegekOf(current.fodemRetegek, roomId).filter((reteg) => reteg.id !== retegId);
    rogzit(setFodemRetegek(current, roomId, lista));
  }

  function mezoErtek(roomId: string, mezo: HelyisegMezo, lista: readonly { id: number }[]): string {
    const id = helyisegMezoEszkozId(model, roomId, mezo);
    if (id === null || !lista.some((item) => item.id === id)) return "";
    return String(id);
  }

  function irSzint(patch: { padloszintMm?: number; belmagassagMm?: number }) {
    const id = aktivSzintRef.current;
    const alap: SzintesEpulet = {
      szintek: epuletRef.current.szintek.map((szint) => (
        szint.id === id ? { ...szint, model: modelRef.current } : szint
      )),
    };
    const kovetkezo = szintMagassag(alap, id, patch);
    if (kovetkezo === alap) return;
    jegyezEpulet(kovetkezo);
    epuletRef.current = kovetkezo;
    setEpulet(kovetkezo);
  }

  function commitPadloszint() {
    const index = epuletRef.current.szintek.findIndex((szint) => szint.id === aktivSzintRef.current);
    const szint = index >= 0 ? epuletRef.current.szintek[index] : undefined;
    if (!szint) return;
    const eddig = padloYMm(szint, index);
    const nyers = szam(padloSzoveg);
    if (!Number.isFinite(nyers)) {
      setPadloSzoveg(String(eddig));
      return;
    }
    if (nyers === eddig) {
      setPadloSzoveg(String(eddig));
      return;
    }
    setPadloSzoveg(String(nyers));
    irSzint({ padloszintMm: nyers });
    setStatus("A szint padlója frissült.");
  }

  function commitBelmagassag() {
    const szint = epuletRef.current.szintek.find((item) => item.id === aktivSzintRef.current);
    if (!szint) return;
    const eddig = szintBelmagassagMm(szint);
    const nyers = szam(belmagSzoveg);
    if (!Number.isFinite(nyers)) {
      setBelmagSzoveg(String(eddig));
      return;
    }
    const ertek = szoritBelmagassagMm(nyers);
    setBelmagSzoveg(String(ertek));
    if (ertek === eddig) return;
    irSzint({ belmagassagMm: nyers });
    setStatus("A szint belmagassága frissült.");
  }

  function valtsSzint(id: string) {
    if (id === aktivSzintId) return;
    const szintek = epulet.szintek.map((szint) => (
      szint.id === aktivSzintId ? { ...szint, model: modelRef.current } : szint
    ));
    const cel = szintek.find((szint) => szint.id === id);
    if (!cel) return;
    const kovetkezo = { szintek };
    jegyezEpulet(kovetkezo);
    epuletRef.current = kovetkezo;
    setEpulet(kovetkezo);
    aktivSzintRef.current = id;
    setAktivSzintId(id);
    modelRef.current = cel.model;
    setModel(cel.model);
    uresitRajz();
    applySelection(URES_KIJELOLES, `${cel.name} szint.`);
    setFitToken((value) => value + 1);
  }

  function valtReteg(reteg: Reteg) {
    setRetegek((current) => ({ ...current, [reteg]: !current[reteg] }));
  }

  function falakAthelyez(ids: readonly string[], celId: string) {
    if (ids.length === 0 || celId === aktivSzintId) return;
    const cel = epulet.szintek.find((szint) => szint.id === celId);
    if (!cel) return;
    const forrasElotte = modelRef.current;
    let building: SzintesEpulet = {
      szintek: epulet.szintek.map((szint) => (
        szint.id === aktivSzintId ? { ...szint, model: forrasElotte } : szint
      )),
    };
    for (const id of ids) {
      const moved = moveElementToLevel(building, id, celId);
      if (moved !== building) building = moved;
    }
    const aktiv = building.szintek.find((szint) => szint.id === aktivSzintId);
    const celUtan = building.szintek.find((szint) => szint.id === celId);
    if (!aktiv || !celUtan) return;
    const maradt = ids.filter((id) => aktiv.model.walls.some((wall) => wall.id === id));
    if (maradt.length === ids.length) {
      setStatus("A fal maradt ezen a szinten.");
      return;
    }
    jegyezEpulet(building);
    epuletRef.current = building;
    modelRef.current = aktiv.model;
    setEpulet(building);
    setModel(aktiv.model);
    applySelection(
      URES_KIJELOLES,
      ids.length === 1
        ? `A fal átkerült: ${cel.name}.`
        : `${ids.length - maradt.length} fal átkerült: ${cel.name}.`,
    );
  }

  function onPrimary(raw: Point, snapped: DraftPoint, shift = false) {
    if (kalibralas) {
      if (kalibralas.points.length >= 2) return;
      const points = [...kalibralas.points, { x: raw.x, y: raw.y }];
      setKalibralas({ ...kalibralas, points });
      setStatus(points.length < 2
        ? "Első pont megvan. Kattintson a másodikra."
        : "Adja meg a két pont távolságát centiméterben.");
      return;
    }
    if (tool === "metszet") {
      if (draft.length === 0) {
        setDraft([snapped]);
        setStatus("Metszetvonal: a másik vége.");
        return;
      }
      const id = freshId("mv", aktivMetszetLista().map((vonal) => vonal.id));
      const lista = metszetLerak(aktivMetszetLista(), draft[0], snapped, id);
      if (!lista) {
        setStatus("A két pont legyen külön helyen.");
        return;
      }
      irMetszet(lista, true);
      uresitRajz();
      const jel = lista.find((vonal) => vonal.id === id)?.jel ?? "M1";
      applySelection(
        { ...URES_KIJELOLES, metszetIds: [id] },
        `Metszetvonal ${jel}. ${METSZET_STATUSZ}`,
      );
      return;
    }
    if (tool === "tengely") {
      const id = freshId("t", (modelRef.current.tengelyek ?? []).map((tengely) => tengely.id));
      const kov = tengelyLerak(modelRef.current, { x: snapped.x, y: snapped.y }, shift, id);
      if (kov === modelRef.current) {
        setStatus(TENGELY_STATUSZ);
        return;
      }
      rogzit(kov);
      const lerakott = kov.tengelyek?.find((tengely) => tengely.id === id);
      applySelection(
        { ...URES_KIJELOLES, tengelyIds: [id] },
        lerakott ? `Tengely ${lerakott.label}. ${TENGELY_STATUSZ}` : TENGELY_STATUSZ,
      );
      return;
    }
    if (tool === "meret") {
      const kov = meresKattintas(meresVazlatRef.current, { x: snapped.x, y: snapped.y });
      irMeresVazlat(kov);
      const szoveg = meresElonezet(kov);
      setStatus(szoveg
        ? `Méret: ${szoveg}. Enter vagy dupla kattintás zárja.`
        : "Méret: a másik pont.");
      return;
    }
    if (tool === "tolas") return;
    if (tool === "butor") {
      placeButorAt(raw.x, raw.y);
      return;
    }
    if (tool === "szerelveny") {
      placeSzerelvenyAt(raw.x, raw.y);
      return;
    }
    if (tool === "lepcso") {
      placeLepcsoAt(raw.x, raw.y);
      return;
    }
    if (tool === "piller") {
      placePillerAt(raw.x, raw.y);
      return;
    }
    if (tool === "kijeloles") {
      const butor = butorTalalat(butorok, raw.x, raw.y);
      if (butor) {
        if (shift) {
          const ids = selection.butorIds.includes(butor.id)
            ? selection.butorIds.filter((id) => id !== butor.id)
            : [...selection.butorIds, butor.id];
          applySelection({ ...selection, butorIds: ids, roomId: null }, sugo.butorKijelolve);
          return;
        }
        applySelection({ ...URES_KIJELOLES, butorIds: [butor.id] }, sugo.butorKijelolve);
        return;
      }
      const lepcso = lepcsoTalalat(lepcok, raw.x, raw.y);
      if (lepcso) {
        if (shift) {
          const ids = selection.lepcsoIds.includes(lepcso.id)
            ? selection.lepcsoIds.filter((id) => id !== lepcso.id)
            : [...selection.lepcsoIds, lepcso.id];
          applySelection({ ...selection, lepcsoIds: ids, roomId: null }, "Lépcső kijelölve.");
          return;
        }
        applySelection({ ...URES_KIJELOLES, lepcsoIds: [lepcso.id] }, "Lépcső kijelölve.");
        return;
      }
      const piller = pillerTalalat(pillerek, raw.x, raw.y);
      if (piller) {
        if (shift) {
          const ids = selection.pillerIds.includes(piller.id)
            ? selection.pillerIds.filter((id) => id !== piller.id)
            : [...selection.pillerIds, piller.id];
          applySelection({ ...selection, pillerIds: ids, roomId: null }, "Pillér kijelölve.");
          return;
        }
        applySelection({ ...URES_KIJELOLES, pillerIds: [piller.id] }, "Pillér kijelölve.");
        return;
      }
      const hit = hitPlan(nezetModell, nezetSzobak, raw.x, raw.y);
      if (shift && hit && hit.kind !== "room") {
        applySelection(toggleHit(selection, hit), "Húzd a kijelölt elemet.");
        return;
      }
      if (!hit) {
        clearSelection();
        return;
      }
      if (hit.kind === "room") {
        selectRoom(hit.id);
        return;
      }
      if (hit.kind === "electrical") {
        const aktualis = modelRef.current;
        const cel = aktualis.electrical.find((device) => device.id === hit.id);
        const kijeloltId = selection.electricalIds.length === 1 ? selection.electricalIds[0] : null;
        const kapcsolo = kijeloltId ? aktualis.electrical.find((device) => device.id === kijeloltId) : undefined;
        if (kapcsolo?.kind === "KAPCSZO" && cel?.kind === "LAMPA" && kapcsolo.id !== cel.id) {
          const kov = kotKapcsoloLampa(aktualis, kapcsolo.id, cel.id);
          if (kov === aktualis) {
            setStatus("Ez a kötés már a nézeten van.");
            return;
          }
          rogzit(kov);
          setStatus("Kötés a kapcsoló és a lámpa között.");
          return;
        }
      }
      if (hit.kind === "wall") {
        const wall = model.walls.find((item) => item.id === hit.id);
        if (wall) setEszkozId(wall.eszkozId);
      }
      applySelection(onlyHit(hit), "Húzd a kijelölt elemet.");
      return;
    }
    if (tool === "fal" || tool === "nyomvonal") {
      if (tool === "fal") {
        falKattintas(raw, shift);
        return;
      }
      const last = draft[draft.length - 1];
      if (last && last.x === snapped.x && last.y === snapped.y) return;
      setDraft([...draft, snapped]);
      return;
    }
    if (tool === "ajto" || tool === "ablak") {
      const hit = hitPlan(nezetModell, nezetSzobak, raw.x, raw.y);
      const wallId = hit?.kind === "wall"
        ? hit.id
        : hit?.kind === "opening"
          ? model.openings.find((opening) => opening.id === hit.id)?.wallId ?? null
          : null;
      if (!wallId) {
        setStatus("Kattintson egy falra.");
        return;
      }
      selectWall(wallId);
      setStatus(`Fal kijelölve: ${wallId}. Adja meg az eltolást és a méretet.`);
      return;
    }
    if (tool === "festes" || tool === "burkolat") {
      const discipline = tool === "festes" ? "FESTES" : "BURKOLAS";
      const hit = nearestWall(nezetModell, raw.x, raw.y, 80);
      const lathatoSzobak = detectRooms(nezetModell);
      const room = roomAtPoint(lathatoSzobak, raw.x, raw.y);
      const wall = hit ? model.walls.find((item) => item.id === hit.id) : undefined;
      const onWall = Boolean(hit && wall && hit.distanceMm <= wall.thicknessMm / 2 + 40);
      if (onWall && hit) {
        const seen = room && room.wallIds.includes(hit.id) ? room : lathatoSzobak.find((item) => item.wallIds.includes(hit.id));
        const host = seen ? rooms.find((item) => item.id === seen.id) ?? seen : undefined;
        if (!host) {
          setStatus("Ehhez a falhoz nincs zárt helyiség.");
          return;
        }
        rogzit(feluletHozzarendel(modelRef.current, host, { kind: "FAL", wallId: hit.id }, { eszkozId, discipline }));
        setStatus("Falfelület hozzárendelve. A többi oldal megmaradt.");
        return;
      }
      if (room) {
        const host = rooms.find((item) => item.id === room.id) ?? room;
        rogzit(feluletHozzarendel(modelRef.current, host, { kind: "PADLO" }, { eszkozId, discipline }));
        setStatus(discipline === "FESTES" ? "Padló festése hozzárendelve." : "Padló burkolata hozzárendelve.");
        return;
      }
      setStatus("Kattintson egy zárt helyiségbe vagy annak falára.");
      return;
    }
    const eszkoz = eszkozId == null ? undefined : eszkozok.find((item) => item.id === eszkozId);
    if (!eszkoz || !villamosEszkoz(eszkoz)) {
      setStatus(NINCS_VILLAMOS_ESZKOZ);
      return;
    }
    if (kabelEszkoz(eszkoz)) {
      setRouteSystem("VILLAMOS");
      chooseTool("nyomvonal");
      setStatus(`${eszkoz.name}: a Szakág, Villamos, Nyomvonal pontjai. Enter rögzíti.`);
      return;
    }
    const next = lerakSzerelveny(modelRef.current, {
      kind: villamosFajta(eszkoz),
      x: raw.x,
      y: raw.y,
      eszkozId: eszkoz.id,
      name: eszkoz.name,
      belmagassagMm: aktivBelmagassagMost(),
    });
    if (next === modelRef.current) {
      setStatus("A szerelvény nem fér el a falon.");
      return;
    }
    rogzit(next);
    const placed = next.electrical[next.electrical.length - 1];
    if (placed?.ceiling) setStatus(`${eszkoz.name} a mennyezeten, ${Math.round(placed.mountMm ?? 0)} mm.`);
    else if (placed?.wallId) setStatus(`${eszkoz.name} a fal síkján, ${Math.round(placed.mountMm ?? 0)} mm.`);
    else setStatus(`${eszkoz.name} elhelyezve.`);
  }

  function applyScale() {
    if (!kalibralas || kalibralas.points.length < 2) {
      setStatus("Kattintson két pontra az alaprajzon.");
      return;
    }
    const cm = Number(lengthText.trim().replace(",", "."));
    const [a, b] = kalibralas.points;
    const pixels = Math.hypot(b.x - a.x, b.y - a.y);
    const mm = mmPerPixelFromCentimeterSpan(cm, pixels);
    if (!(mm > 0)) {
      setStatus("A hossz legyen pozitív centiméter.");
      return;
    }
    const doc: HatterDokumentum = {
      mmPerPixel: mm,
      contentType: kalibralas.contentType,
      dataUrl: kalibralas.dataUrl,
    };
    hatterForras.current = "fajl";
    setHatterDoc(doc);
    setBackground({
      image: kalibralas.image,
      widthPx: kalibralas.widthPx,
      heightPx: kalibralas.heightPx,
      mmPerPixel: mm,
    });
    pdfHatter.current = kalibralas.pdf;
    pdfHatterMent(kalibralas.pdf);
    setKalibralas(null);
    setFitToken((value) => value + 1);
    setStatus("Alaprajz a falak alatt. A bal felső sarok a (0, 0), a +Y lefelé mutat.");
  }

  function cancelCalibration() {
    if (!kalibralas) return;
    hatterForras.current = kalibralas.previousBackground ? "fajl" : "none";
    setPdfValasz(kalibralas.elozoPdf);
    setBackground(kalibralas.previousBackground);
    setHatterDoc(kalibralas.previousDoc);
    setKalibralas(null);
    setFitToken((value) => value + 1);
    setStatus("Az alaprajz betöltése megszakítva.");
  }

  async function onAlaprajz(file: File) {
    const name = file.name.toLowerCase();
    const pdf = file.type === "application/pdf" || name.endsWith(".pdf");
    const raster = file.type === "image/png"
      || file.type === "image/jpeg"
      || name.endsWith(".png")
      || name.endsWith(".jpg")
      || name.endsWith(".jpeg");
    if (!pdf && !raster) {
      setStatus("PNG, JPG vagy PDF tölthető be.");
      return;
    }
    const before = hatterForras.current;
    hatterForras.current = "fajl";
    try {
      const dataUrl = pdf ? await pdfToDataUrl(file) : await readFileAsDataUrl(file);
      const contentType = pdf ? "image/png" : (file.type || (name.endsWith(".png") ? "image/png" : "image/jpeg"));
      const image = await loadHtmlImage(dataUrl);
      if (image.naturalWidth <= 0 || image.naturalHeight <= 0) throw new Error("kep");
      let megjelenito = image;
      let valasz: PdfHatterValasz | null = null;
      let hiba: string | null = null;
      if (pdf) {
        const allapot = await pdfHatterAllapot(1);
        valasz = allapot.valasz;
        hiba = allapot.hiba;
        if (allapot.eles) megjelenito = allapot.eles;
      }
      setLengthText("");
      uresitRajz();
      setJeloltek([]);
      setJeloltIndex(0);
      setKottaElhagyva(0);
      setSraffElhagyva(0);
      setPdfValasz(valasz);
      setKalibralas({
        image: megjelenito,
        widthPx: image.naturalWidth,
        heightPx: image.naturalHeight,
        dataUrl,
        contentType,
        points: [],
        previousBackground: background,
        previousDoc: hatterDoc,
        pdf,
        elozoPdf: pdfValasz,
      });
      setBackground({
        image: megjelenito,
        widthPx: image.naturalWidth,
        heightPx: image.naturalHeight,
        mmPerPixel: 1,
      });
      setFitToken((value) => value + 1);
      setStatus(hiba ?? "Kattintson két pontra az alaprajzon, majd adja meg a távolságot centiméterben.");
    } catch {
      hatterForras.current = before;
      setStatus(pdf ? "A PDF első oldala nem lett kép." : "Az alaprajz nem olvasható.");
    }
  }

  function loadSample() {
    rogzit(sampleModel(), {});
    uresitRajz();
    applySelection({ ...URES_KIJELOLES, wallIds: ["w1"] });
    setFitToken((value) => value + 1);
    setStatus("Minta betöltve: 4×3 m szoba, ajtó, festés, burkolat, dugalj, mennyezeti lámpa, vízvezeték.");
  }

  function newModel() {
    rogzit(emptyModel("Új épület"), {});
    uresitRajz();
    applySelection(URES_KIJELOLES);
    setFitToken((value) => value + 1);
    setStatus(sugo.uresTerv);
  }

  function lapLetoltes() {
    const szintNev = epulet.szintek.find((szint) => szint.id === aktivSzintId)?.name || "Szint";
    const mmPerPixel = background && kalibralas == null && background.mmPerPixel > 0 ? background.mmPerPixel : null;
    const most = new Date();
    const datum = `${most.getFullYear()}-${String(most.getMonth() + 1).padStart(2, "0")}-${String(most.getDate()).padStart(2, "0")}`;
    const svg = lapSvg({
      szintNev,
      model,
      kotak,
      mmPerPixel,
      roomNames,
      retegek,
      eszkozok,
      datum,
      quantityRows: lapMennyisegSorok(kimutatas),
      metszet: epulet.szintek.find((szint) => szint.id === aktivSzintId)?.metszet,
      belmagassagMm: aktivBelmagassag,
    });
    const fajlnev = lapFajlnev(szintNev);
    bongeszoLetoltes(new Blob([svg], { type: "image/svg+xml" }), fajlnev);
    setStatus(`Lap letöltve: ${fajlnev}`);
  }

  function mentSetaKep() {
    const kep = setaNezetRef.current?.png() ?? null;
    const szoba = setaSzoba;
    if (!kep || !szoba) {
      setStatus("A kép a séta kamerájából készül.");
      return;
    }
    const nev = roomNamesRef.current[szoba.id]?.trim() || szoba.name;
    const mentett = setaKep({ kamera: kep.kamera, helyisegNev: nev, png: kep.png });
    bongeszoLetoltes(adatUrlBlob(mentett.png, "image/png"), mentett.fajlnev);
    setStatus(`Kép mentve: ${mentett.fajlnev}`);
  }

  function nyitLatvany() {
    if (!setaRef.current) {
      setStatus(LATVANY_NINCS_SETA);
      return;
    }
    setLatvanyPanel(true);
    palettaNyit("tulajdonsagok");
    void kerLatvany(latvanyStilus, latvanyNapszak, latvanyKornyezet);
  }

  /**
   * A séta három képe csak a POST idejére él. A válasz a palettára kerül.
   * A hívás nem ír modellt, quantityLines-t és történetet, a sétát nem zárja.
   */
  async function kerLatvany(stilus: LatvanyStilus, napszak: LatvanyNapszak, kornyezet: LatvanyKornyezet) {
    if (!setaRef.current) {
      setStatus(LATVANY_NINCS_SETA);
      return;
    }
    const kepek = setaNezetRef.current?.latvanyKepek() ?? null;
    if (!kepek) {
      setStatus(LATVANY_CSOMAG_HIBA);
      return;
    }
    let body: string;
    try {
      const keres = latvanyKerest({
        seta: true,
        stilus,
        napszak,
        kornyezet,
        eszkozNevek: lerakottEszkozNevek(modelRef.current, eszkozNevek),
        szin: kepek.szin,
        melyseg: kepek.melyseg,
        el: kepek.el,
      });
      if (!keres) {
        setStatus(LATVANY_NINCS_SETA);
        return;
      }
      body = JSON.stringify(keres);
    } catch (error) {
      setStatus(error instanceof Error ? error.message : LATVANY_CSOMAG_HIBA);
      return;
    }
    const sorszam = ++latvanySorszam.current;
    const szoba = detectRooms(modelRef.current).find((room) => room.id === setaRef.current?.roomId);
    const helyisegNev = szoba ? (roomNamesRef.current[szoba.id]?.trim() || szoba.name) : "helyiseg";
    try {
      const response = await fetch(LATVANY_VEGPONT, {
        method: "POST",
        cache: "no-store",
        headers: {
          "Content-Type": "application/json",
          Accept: "image/png, application/json",
        },
        body,
      });
      if (sorszam !== latvanySorszam.current) return;
      const tipus = (response.headers.get("content-type") ?? "").toLowerCase();
      if (response.ok && tipus.includes("image/png")) {
        const blob = await response.blob();
        if (sorszam !== latvanySorszam.current) return;
        const url = URL.createObjectURL(blob);
        if (latvanyUrlRef.current) URL.revokeObjectURL(latvanyUrlRef.current);
        latvanyUrlRef.current = url;
        setLatvanyKep(url);
        setLatvanyBlob(blob);
        setLatvanyFajl(setaKepFajlnev(helyisegNev));
        setStatus("Séta. WASD léptet, az egér néz. Az ajtószárny kattintásra nyílik. Escape a lapra.");
        return;
      }
      let uzenet = LATVANY_NEM_KESZULT;
      try {
        const json: unknown = await response.json();
        const olvasott = latvanyUzenet(json);
        if (olvasott) uzenet = olvasott;
      } catch {
        uzenet = LATVANY_NEM_KESZULT;
      }
      if (sorszam !== latvanySorszam.current) return;
      setStatus(uzenet);
    } catch {
      if (sorszam !== latvanySorszam.current) return;
      setStatus(LATVANY_NEM_KESZULT);
    }
  }

  function ifcLetoltes() {
    const index = epulet.szintek.findIndex((szint) => szint.id === aktivSzintId);
    const szint = index >= 0 ? epulet.szintek[index] : undefined;
    const szintNev = szint?.name ?? "";
    const fajlnev = ifcFajlnev(szintNev);
    const szoveg = ifcSzoveg(model, fajlnev, szintNev, szint ? padloYMm(szint, index) : 0);
    bongeszoLetoltes(new Blob([szoveg], { type: "application/octet-stream" }), fajlnev);
    setStatus(`IFC letöltve: ${fajlnev}`);
  }

  function exportJson() {
    const body = JSON.stringify(buildingDocument(model, roomNames, tervSorok, hatterDoc), null, 2);
    bongeszoLetoltes(new Blob([body], { type: "application/json" }), "epulet-modell.json");
    setStatus("JSON letöltve: modell, helyiségnevek és mennyiségek.");
  }

  async function importJson(file: File) {
    try {
      const parsed = parseApiDocument(JSON.parse(await file.text()));
      if (!parsed.ok) {
        setStatus(parsed.error);
        return;
      }
      rogzit(parsed.model, parsed.roomNames);
      uresitRajz();
      applySelection(URES_KIJELOLES);
      setPdfValasz(null);
      setFitToken((value) => value + 1);
      if (parsed.hatter) {
        hatterForras.current = "dokumentum";
        pdfHatter.current = false;
        pdfHatterMent(false);
        const image = await imageFromHatter(parsed.hatter);
        if (image) {
          setHatterDoc(parsed.hatter);
          setBackground(image);
        }
      }
      setStatus("Modell betöltve.");
    } catch {
      setStatus("A JSON nem olvasható.");
    }
  }

  useEffect(() => {
    const eszkoz = eszkozId == null ? undefined : eszkozok.find((item) => item.id === eszkozId);
    setAnyagFajl(null);
    setAnyagSzel(eszkoz?.anyagSzelessegMm != null ? String(eszkoz.anyagSzelessegMm) : "");
    setAnyagMag(eszkoz?.anyagMagassagMm != null ? String(eszkoz.anyagMagassagMm) : "");
  }, [eszkozId, eszkozok]);

  if (apiReady === "unknown") {
    return (
      <div className="app">
        <header className="menu-sav">
          <span className="brand">Épület tervező</span>
          <span className="status">Modell betöltése…</span>
        </header>
      </div>
    );
  }

  const drawing = tool === "fal" || tool === "nyomvonal";
  const eszkozAktiv: EszkozGomb | null = tool === "ajto" || tool === "ablak"
    ? "nyilaszaro"
    : tool === "kijeloles" || tool === "fal" || tool === "meret" || tool === "tolas"
      ? tool
      : null;
  const kijelolve = kijelolesSzam(selection) > 0 || selection.roomId != null;
  const hint = kalibralas
    ? "Két pont az alaprajzon, majd a valós hossz centiméterben. A kép bal felső sarka a (0, 0)."
    : tool === "meret"
      ? "Méret: kattintás pontot rak. Enter vagy dupla kattintás zárja. Az első pontra kattintás területet zár."
      : tool === "tolas"
        ? "Tolás: húzd a rajzot."
        : tool === "butor"
      ? "Kattintson a falra vagy a helyiségbe. A kijelölt darab neve, eszköze, textúrája és mérete írható."
      : tool === "szerelveny"
        ? "Kattintson a falra vagy a helyiségbe. Eszköz nélkül a státusz jelzi, hogy nincs kiválasztott eszköz."
      : tool === "lepcso"
        ? "Kattintson a lépcső közepére. A szélesség, a fellépés, a belépés és a fokszám a Tulajdonságok palettán szerkeszthető."
        : tool === "piller"
          ? "Kattintson a pillér közepére. Az oldal vagy az átmérő, a magasság és a forma a Tulajdonságok palettán szerkeszthető."
      : tool === "metszet"
        ? draft.length === 0
          ? METSZET_STATUSZ
          : "Metszetvonal: a másik vége."
      : tool === "tengely"
        ? TENGELY_STATUSZ
      : tool === "kijeloles" && selection.butorIds.length > 0
        ? sugo.butorKijelolve
      : tool === "fal" && !aktivFalEszkoz()
      ? NINCS_FALAZO
      : tool === "fal"
        ? "Kattintás új szakaszt zár. A derékszög bekapcsolt, a Shift feloldja. A kezdőpont zárja a helyiséget. Enter vagy dupla kattintás abbahagyja."
      : tool === "kijeloles" && selection.meresIds.length > 0 && kijelolesSzam(selection) === selection.meresIds.length
        ? "Mérővonal kijelölve. Delete törli, a visszavonás visszaadja."
      : tool === "kijeloles" && selection.tengelyIds.length > 0 && kijelolesSzam(selection) === selection.tengelyIds.length
        ? "Tengely kijelölve. Húzd a tengelye mentén. Delete törli."
      : tool === "kijeloles" && selection.metszetIds.length > 0 && kijelolesSzam(selection) === selection.metszetIds.length
        ? "Metszetvonal kijelölve. A végpont fogópont, Delete törli."
      : tool === "kijeloles" && kijelolve
        ? "Húzd a kijelölt elemet."
        : drawing
          ? "100 mm rács, csomóponthoz 150 mm. Jobb gomb: mozgatás. Dupla kattintás vagy Enter: kész."
          : tool === "kijeloles"
            ? "Fal: a középvonal 150 mm-es sávja. Shift: több fal vagy nyílás. Helyiség: a belseje."
            : "Jobb gombbal mozgatható a rajz, görgővel nagyítható.";
  const canvasDraft = kalibralas
    ? kalibralas.points.map((point) => ({ x: point.x, y: point.y, nodeId: null }))
    : draft;
  const calibrationUi: CalibrationUi | null = kalibralas
    ? {
      pointCount: kalibralas.points.length,
      lengthText,
      onLength: setLengthText,
      onApply: applyScale,
      onCancel: cancelCalibration,
    }
    : null;
  const roomSurfaces = selectedRoom
    ? nezetModell.surfaces.filter((surface) => surface.roomId === selectedRoom.id)
    : [];
  const kivalasztottEszkoz = eszkozId == null ? undefined : eszkozok.find((item) => item.id === eszkozId);

  async function eszkozListaFrissit(): Promise<void> {
    const response = await fetch("/api/eszkozok", { cache: "no-store", headers: { Accept: "application/json" } });
    if (!response.ok) return;
    const lista = parseEszkozLista(await response.json());
    await anyagKepekTolt(lista);
    setEszkozok(lista);
  }

  async function anyagKepMent(): Promise<void> {
    if (!kivalasztottEszkoz) return;
    const szel = Math.round(Number(anyagSzel));
    const mag = Math.round(Number(anyagMag));
    if (!anyagFajl) {
      setStatus("Válassz PNG, JPG vagy WEBP anyagképet.");
      return;
    }
    if (!anyagKepFajlJo(anyagFajl)) {
      setStatus("A fájl nem PNG, JPG vagy WEBP.");
      return;
    }
    if (!(szel >= 1 && szel <= 10000 && mag >= 1 && mag <= 10000)) {
      setStatus("A minta mérete 1 és 10000 mm között legyen.");
      return;
    }
    const response = await fetch(
      `/api/eszkoz-anyag?id=${kivalasztottEszkoz.id}&szelessegMm=${szel}&magassagMm=${mag}`,
      { method: "PUT", headers: { "Content-Type": anyagFajl.type || "application/octet-stream" }, body: anyagFajl },
    );
    const body = await response.json().catch(() => null) as { message?: string } | null;
    if (!response.ok) {
      setStatus(body?.message || "Az anyagkép nem mentődött.");
      return;
    }
    await eszkozListaFrissit();
    setStatus("Az anyagkép az eszközön van.");
  }

  async function anyagKepTorol(): Promise<void> {
    if (!kivalasztottEszkoz) return;
    const response = await fetch(`/api/eszkoz-anyag?id=${kivalasztottEszkoz.id}`, { method: "DELETE" });
    if (!response.ok) {
      setStatus("Az anyagkép nem törlődött.");
      return;
    }
    await eszkozListaFrissit();
    setStatus("Az anyagkép törölve.");
  }
  const jeloltVaszon = jeloltRajz(jeloltek, jeloltIndex);

  return (
    <div className={["app", mutat3d ? "" : "nezet-3d-ki", bemutato ? "bemutato" : ""].filter(Boolean).join(" ")}>
      <MenuSav
        status={status}
        tool={tool}
        butorKind={butorKind}
        electricalKind={electricalKind}
        routeSystem={routeSystem}
        szintek={epulet.szintek}
        aktivSzintId={aktivSzintId}
        retegek={retegek}
        mutat3d={mutat3d}
        kotak={kotak}
        alaprajzVan={vanAlaprajz()}
        rajzol={drawing}
        draftHossz={draft.length}
        gumiAktiv={tool === "fal" && falLanc !== null}
        setaAktiv={seta !== null || bemutato}
        bemutato={bemutato}
        kepMentes={seta !== null}
        onKepMentes={mentSetaKep}
        onKijeloles={() => chooseTool("kijeloles")}
        onFal={inditFal}
        onNyilaszaro={(id) => chooseTool(id)}
        onFelulet={(id) => chooseTool(id)}
        onButor={chooseButor}
        onLepcso={chooseLepcso}
        onPiller={choosePiller}
        onTengely={() => chooseTool("tengely")}
        onVillamos={(kind) => inditVillamos(kind)}
        onVillamosSzakag={() => inditVillamos()}
        onVillamosAtvetel={() => { void atveszVillamost(); }}
        onVillamosNyomvonal={() => { setRouteSystem("VILLAMOS"); chooseTool("nyomvonal"); }}
        onGepeszet={(system) => { setRouteSystem(system); chooseTool("nyomvonal"); }}
        onGepeszetSzakag={inditGepeszetSzakag}
        onKesz={() => commitDraft()}
        onMegse={() => {
          if (tool === "fal" && falLancRef.current) elvetGumivonal();
          else uresitRajz();
        }}
        onAlaprajz={(file) => void onAlaprajz(file)}
        onExportJson={exportJson}
        onExportGltf={downloadGltf}
        onLapLetoltes={lapLetoltes}
        onIfcLetoltes={ifcLetoltes}
        onImportJson={(file) => void importJson(file)}
        onMinta={loadSample}
        onUj={newModel}
        onIllesztes={() => { rogzit(snapCloseNodes(modelRef.current, 1)); setStatus("1 mm-en belüli csomópontok illesztve."); }}
        onVisszavon={() => tortenetAllapot("vissza")}
        onUjra={() => tortenetAllapot("ujra")}
        onMasolas={() => kijelolesParancs("masol")}
        onTukrozes={() => kijelolesParancs("tukroz")}
        onTeljesKepernyo={() => valtTeljesKepernyo("valt")}
        onSzint={valtsSzint}
        onReteg={valtReteg}
        on3d={() => setMutat3d((value) => !value)}
        onBemutato={() => setBemutato(true)}
        onLatvany={nyitLatvany}
        onVissza={zarSeta}
        onKotak={() => setKotak((value) => !value)}
        onMetszet={() => chooseTool("metszet")}
        onFalJelolt={keresJelolteket}
      />
      <PalettaTer elrendezes={palettak} onElrendezes={setPalettak}>
        <Paletta id="eszkozok" cim="Eszközök" csukva={csukottPaletta.eszkozok} onCsuk={() => palettaCsuk("eszkozok")}>
          <EszkozPaletta
            aktiv={eszkozAktiv}
            onKijeloles={() => chooseTool("kijeloles")}
            onFal={inditFal}
            onNyilaszaro={() => chooseTool("ajto")}
            onMeret={() => chooseTool("meret")}
            onTolas={() => chooseTool("tolas")}
          />
        </Paletta>
        <Paletta id="eszkozfa" cim="Eszközfa" csukva={csukottPaletta.eszkozfa} onCsuk={() => palettaCsuk("eszkozfa")}>
          <EszkozFa
            eszkozok={eszkozok}
            value={eszkozId}
            nyitott={nyitottAg}
            onChange={onEszkoz}
            onAg={valtAg}
          />
          {apiReady === "on" && eszkozok.length === 0 ? (
            <p className="muted">Az eszközlista üres, vagy a program katalógusa nem érhető el.</p>
          ) : null}
        </Paletta>
      <PlanCanvas
        model={nezetModell}
        rooms={nezetSzobak}
        belmagassagMm={aktivBelmagassag}
        draft={canvasDraft}
        selectedWallIds={selection.wallIds}
        selectedOpeningIds={selection.openingIds}
        selectedElectricalIds={selection.electricalIds}
        selectedRouteIds={selection.routeIds}
        selectedRoomId={selection.roomId}
        butorok={nezetModell.butorok ?? []}
        selectedButorIds={selection.butorIds}
        selectedSzerelvenyIds={selection.szerelvenyIds}
        lepcok={nezetModell.lepcok ?? []}
        pillerek={nezetModell.pillerek ?? []}
        selectedLepcsoIds={selection.lepcsoIds}
        selectedPillerIds={selection.pillerIds}
        selectedMeresIds={selection.meresIds}
        selectedTengelyIds={selection.tengelyIds}
        metszetek={aktivMetszetek}
        selectedMetszetIds={selection.metszetIds}
        meretVazlat={tool === "meret"}
        draftZart={meresZart}
        gumi={gumi}
        falEszkoz={tool === "fal"}
        setaEszkoz={tool === "kijeloles"}
        dragEnabled={tool === "kijeloles" && !kalibralas}
        panTool={tool === "tolas"}
        fitToken={fitToken}
        hint={hint}
        background={background}
        pdfVonalak={pdfVonalak}
        calibration={calibrationUi}
        kotak={kotak}
        jeloltek={jeloltVaszon.falak}
        jeloltIndex={jeloltVaszon.index}
        onPrimary={onPrimary}
        onCommit={commitDraft}
        onFalDupla={() => befejezFalLanc(true)}
        onHelyisegDupla={helyisegDupla}
        onMutat={mutatHelyiseg}
        onKurzor={(raw, shift) => {
          kurzorRef.current = raw;
          shiftRef.current = shift;
          const lanc = falLancRef.current;
          if (tool !== "fal" || !lanc) return;
          const cel = falCelPont(modelRef.current, raw.x, raw.y, lanc, shift);
          setGumi((prev) => (prev && prev.x === cel.x && prev.y === cel.y && prev.nodeId === cel.nodeId ? prev : cel));
        }}
        onDragStart={onDragStart}
        onDragMove={onDragMove}
        onDragEnd={onDragEnd}
        onFogopontStart={onFogopontStart}
        onFogopontMove={onFogopontMove}
        onFogopontEnd={onFogopontEnd}
        onButorPointerDown={onButorPointerDown}
        onSzerelvenyPointerDown={onSzerelvenyPointerDown}
        onSzerkezetPointerDown={onSzerkezetPointerDown}
        onMeresPointerDown={onMeresPointerDown}
        onTengelyPointerDown={onTengelyPointerDown}
        onMetszetPointerDown={onMetszetPointerDown}
        onMetszetFogStart={onMetszetFogStart}
        onMetszetFogMove={onMetszetFogMove}
        onMetszetFogEnd={onMetszetFogEnd}
      />
      {seta && setaSzoba ? (
        <SetaNezet
          ref={setaNezetRef}
          key={`${seta.roomId}:${seta.padloMm}`}
          model={setaModell}
          room={setaSzoba}
          kamera={seta}
          villamos={retegek.VILLAMOS}
          szinek={setaSzinek}
          tokKatalogus={eszkozok}
          nyitottSzarnyak={nyitottSzarnyak}
          onSzarny={(kov) => {
            nyitottSzarnyakRef.current = kov;
            setNyitottSzarnyak(kov);
          }}
        />
      ) : null}

      {mutat3d ? (
      <div className="view-wrap">
        <View3D
          model={nezetModell}
          szintek={szintek3d}
          belmagassagMm={aktivBelmagassag}
          butorok={nezetModell.butorok ?? []}
          fitToken={fitToken}
          selectedWallId={selection.wallIds[0] ?? null}
          selectedButorIds={selection.butorIds}
          onSelectWall={selectWall}
        />
        <div className="hint">3D nézet — falra kattintás kijelöli a 2D falat. Forgatás húzással, nagyítás görgővel</div>
      </div>
      ) : null}

      <Paletta id="tulajdonsagok" cim="Tulajdonságok" csukva={csukottPaletta.tulajdonsagok} onCsuk={() => palettaCsuk("tulajdonsagok")}>
        {latvanyPanel ? (
          <LatvanyPanel
            stilus={latvanyStilus}
            napszak={latvanyNapszak}
            kornyezet={latvanyKornyezet}
            kepUrl={latvanyKep}
            onStilus={(stilus) => {
              setLatvanyStilus(stilus);
              void kerLatvany(stilus, latvanyNapszak, latvanyKornyezet);
            }}
            onNapszak={(napszak) => {
              setLatvanyNapszak(napszak);
              void kerLatvany(latvanyStilus, napszak, latvanyKornyezet);
            }}
            onKornyezet={(kornyezet) => {
              setLatvanyKornyezet(kornyezet);
              void kerLatvany(latvanyStilus, latvanyNapszak, kornyezet);
            }}
            onLetolt={latvanyBlob ? () => bongeszoLetoltes(latvanyBlob, latvanyFajl) : undefined}
          />
        ) : null}
        {kivalasztottEszkoz ? (
          <section className="room" aria-label="Eszköz">
            <h2>Eszköz</h2>
            <p>{kivalasztottEszkoz.name}</p>
            {kivalasztottEszkoz.vastagsagMm != null ? <p>Vastagság: {kivalasztottEszkoz.vastagsagMm} mm</p> : null}
            {kivalasztottEszkoz.szerep ? <p>Szerep: {kivalasztottEszkoz.szerep}</p> : null}
            <label>
              Textúra
              <select
                aria-label="Textúra"
                value={texturaEszkozre(model, kivalasztottEszkoz.id, eszkozok) ?? ""}
                onChange={(event) => {
                  const ertek = event.target.value;
                  rogzit(irEszkozTextura(modelRef.current, kivalasztottEszkoz.id, ertek === "" ? null : ertek));
                }}
              >
                <option value="">Sík szín</option>
                {TEXTURA_VALASZTEK.map((minta) => (
                  <option key={minta.kulcs} value={minta.kulcs}>{minta.nev}</option>
                ))}
              </select>
            </label>
            <label>
              Anyagkép
              <input
                aria-label="Anyagkép"
                type="file"
                accept="image/png,image/jpeg,image/webp,.png,.jpg,.jpeg,.webp"
                onChange={(event) => setAnyagFajl(event.target.files?.[0] ?? null)}
              />
            </label>
            <label>
              Minta szélessége mm
              <input
                aria-label="Minta szélessége mm"
                type="number"
                min={1}
                max={10000}
                value={anyagSzel}
                onChange={(event) => setAnyagSzel(event.target.value)}
              />
            </label>
            <label>
              Minta magassága mm
              <input
                aria-label="Minta magassága mm"
                type="number"
                min={1}
                max={10000}
                value={anyagMag}
                onChange={(event) => setAnyagMag(event.target.value)}
              />
            </label>
            <button type="button" onClick={() => { void anyagKepMent(); }}>Anyagkép mentése</button>
            {kivalasztottEszkoz.anyagSzelessegMm != null ? (
              <button type="button" onClick={() => { void anyagKepTorol(); }}>Anyagkép törlése</button>
            ) : null}
          </section>
        ) : null}
        {jeloltek.length > 0 || kottaElhagyva > 0 || sraffElhagyva > 0 ? (
          <section className="room" aria-label="Faljelöltek">
            <h2>Faljelöltek</h2>
            {jeloltek.length > 0 ? (
              <ul className="jelolt-lista">
                {jeloltek.map((jelolt, index) => (
                  <li key={`${jelolt.fajta}-${jelolt.szoveg}-${index}`}>
                    <button
                      type="button"
                      className={index === jeloltIndex ? "aktiv" : ""}
                      aria-pressed={index === jeloltIndex}
                      onClick={() => setJeloltIndex(index)}
                    >
                      {jelolt.szoveg}
                    </button>
                  </li>
                ))}
              </ul>
            ) : null}
            {kottaElhagyva > 0 ? <p>{KOTTA_ELHAGYVA}</p> : null}
            {sraffElhagyva > 0 ? <p>{SRAFF_ELHAGYVA}</p> : null}
            {jeloltek.length > 0 ? (
              <div className="room-actions">
                <button type="button" onClick={elfogadJelolt}>Elfogadás</button>
                <button type="button" onClick={elvetJelolt}>Elvetés</button>
              </div>
            ) : null}
          </section>
        ) : null}
        <h2>Szintek</h2>
        <div className="room-actions">
          {epulet.szintek.map((szint, index) => {
            const padlo = padloYMm(szint, index);
            return (
              <button
                key={szint.id}
                type="button"
                className={szint.id === aktivSzintId ? "aktiv" : ""}
                onClick={() => valtsSzint(szint.id)}
              >
                {szint.name}
                {padlo ? ` · ${padlo} mm` : ""}
              </button>
            );
          })}
        </div>
        <section className="room" aria-label="Szint">
          <h2>Szint</h2>
          <div className="opening-form">
            <label>
              Padlószint (mm)
              <input
                aria-label="Padlószint milliméterben"
                value={padloSzoveg}
                onChange={(event) => setPadloSzoveg(event.target.value)}
                onBlur={commitPadloszint}
              />
            </label>
            <label>
              Belmagasság (mm)
              <input
                aria-label="Belmagasság milliméterben"
                value={belmagSzoveg}
                onChange={(event) => setBelmagSzoveg(event.target.value)}
                onBlur={commitBelmagassag}
              />
            </label>
          </div>
        </section>
        <h3>Rétegek</h3>
        <div className="reteg-sor">
          {RETEGEK.map((reteg) => (
            <label key={reteg}>
              <input
                type="checkbox"
                checked={retegek[reteg]}
                onChange={() => valtReteg(reteg)}
              />
              {RETEG_CIMKE[reteg]}
            </label>
          ))}
        </div>
        <label className="field">
          Modellnév
          <input
            value={model.name}
            onChange={(event) => {
              const next = { ...modelRef.current, name: event.target.value };
              modelRef.current = next;
              setModel(next);
            }}
            onBlur={() => jegyez(modelRef.current)}
          />
        </label>
        {tool === "fal" ? (
          <label className="field">
            Magasság (mm)
            <input
              aria-label="Fal magassága milliméterben"
              value={falMagassagSzoveg}
              placeholder={String(aktivBelmagassag)}
              onChange={(event) => setFalMagassagSzoveg(event.target.value)}
            />
          </label>
        ) : null}
        <h2>Kijelölés</h2>
        {objectCount > 1 ? (
          <section className="room">
            <p>{objectCount} elem kijelölve</p>
            <p className="muted">Húzd a kijelölt elemet. A Shift hozzáad a kijelöléshez.</p>
            {selection.wallIds.length > 0 ? masikSzintek.map((szint) => (
              <button key={szint.id} type="button" onClick={() => falakAthelyez(selection.wallIds, szint.id)}>
                Áthelyezés: {szint.name}
              </button>
            )) : null}
            <button type="button" onClick={removeSelection}>Kijelölés törlése</button>
          </section>
        ) : selectedElectrical ? (
          <section className="room" aria-label="Villamos szerelvény">
            <p>{eszkozCimke(selectedElectrical.eszkozId) || selectedElectrical.kind}</p>
            <p className="muted">{selectedElectrical.ceiling ? "Mennyezeti lámpa" : selectedElectrical.wallId ? "A fal síkján" : "Szabad pont"}</p>
            <label>
              Szerelési magasság (mm)
              <input
                aria-label="Szerelési magasság milliméterben"
                value={mountText}
                onChange={(event) => setMountText(event.target.value)}
                onBlur={commitSzereles}
              />
            </label>
            <p className="muted">0–{aktivBelmagassag} mm a padlótól</p>
            <button type="button" onClick={removeSelection}>Szerelvény törlése</button>
          </section>
        ) : selectedWall ? (
          <section className="room">
            <p>Fal {selectedWall.id} · {DISCIPLINE_LABEL[selectedWall.discipline]}</p>
            <p className="muted">{selectedWall.eszkozId != null ? eszkozCimke(selectedWall.eszkozId) : "Nincs eszköz"}</p>
            <fieldset className="opening-form">
              <legend>Állapot</legend>
              {(["UJ", "MEGLEVO", "BONTANDO"] as const).map((allapot) => (
                <label key={allapot}>
                  <input
                    type="radio"
                    name={`fal-allapot-${selectedWall.id}`}
                    checked={(selectedWall.allapot ?? "UJ") === allapot}
                    onChange={() => commitFalAllapot(allapot)}
                  />
                  {allapot === "UJ" ? "Új" : allapot === "MEGLEVO" ? "Meglévő" : "Bontandó"}
                </label>
              ))}
            </fieldset>
            <div className="opening-form">
              <label>
                Vastagság (mm)
                <input value={thicknessText} onChange={(event) => setThicknessText(event.target.value)} onBlur={commitWallSize} />
              </label>
              <label>
                Magasság (mm)
                <input
                  value={wallHeightText}
                  onChange={(event) => {
                    setWallHeightText(event.target.value);
                    setFalMagassagSzoveg(event.target.value);
                  }}
                  onBlur={commitWallSize}
                />
              </label>
              <button type="button" onClick={removeSelection}>Fal törlése</button>
              {falRetegAdat ? (
                <fieldset className="opening-form">
                  <legend>Rétegrend</legend>
                  <label>
                    Anyag
                    <select
                      aria-label="Réteg anyaga"
                      value={ujRetegAnyag}
                      onChange={(event) => setUjRetegAnyag(event.target.value as RetegAnyag)}
                    >
                      {RETEG_ANYAGOK.map((anyag) => (
                        <option key={anyag} value={anyag}>{RETEG_ANYAG_NEV[anyag]}</option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Vastagság (mm)
                    <input
                      aria-label="Réteg vastagsága milliméterben"
                      value={ujRetegMm}
                      onChange={(event) => setUjRetegMm(event.target.value)}
                    />
                  </label>
                  <button type="button" onClick={hozzaadFalReteg}>Réteg hozzáadása</button>
                  {falRetegAdat.retegek.map((reteg) => (
                    <div className="inline" key={reteg.id}>
                      <span>{reteg.nev} · {reteg.thicknessMm} mm</span>
                      <button type="button" onClick={() => torolFalReteg(reteg.id)}>Törlés</button>
                    </div>
                  ))}
                  {falRetegAdat.retegek.length > 0 && !falRetegAdat.rendben ? (
                    <p>Eltérés: {falRetegAdat.elteresMm} mm</p>
                  ) : null}
                </fieldset>
              ) : null}
              {masikSzintek.map((szint) => (
                <button key={szint.id} type="button" onClick={() => falakAthelyez([selectedWall.id], szint.id)}>
                  Áthelyezés: {szint.name}
                </button>
              ))}
            </div>
            {selectedWall.nodeIds.map((nodeId) => {
              const node = model.nodes.find((item) => item.id === nodeId);
              if (!node) return null;
              return (
                <div className="inline" key={nodeId}>
                  <span>{nodeId}</span>
                  <input
                    key={`${nodeId}-x-${node.x}`}
                    aria-label={`${nodeId} X`}
                    defaultValue={node.x}
                    onBlur={(event) => {
                      const x = Number(event.target.value.replace(",", "."));
                      if (!Number.isFinite(x)) return;
                      const live = modelRef.current.nodes.find((item) => item.id === nodeId);
                      if (live) rogzit(moveNode(modelRef.current, nodeId, x, live.y));
                    }}
                  />
                  <input
                    key={`${nodeId}-y-${node.y}`}
                    aria-label={`${nodeId} Y`}
                    defaultValue={node.y}
                    onBlur={(event) => {
                      const y = Number(event.target.value.replace(",", "."));
                      if (!Number.isFinite(y)) return;
                      const live = modelRef.current.nodes.find((item) => item.id === nodeId);
                      if (live) rogzit(moveNode(modelRef.current, nodeId, live.x, y));
                    }}
                  />
                </div>
              );
            })}
            <p className="muted">Húzd a kijelölt elemet. A kék fogó a fal két vége: a húzás ezt a véget mozgatja, a másik vég marad. Közös csomópontot a szomszéd fal is követi. A vastagság itt írható.</p>
          </section>
        ) : selectedSzerelveny ? (
          <section className="room selected">
            <p>{selectedSzerelveny.name}</p>
            <div className="opening-form">
              <label>
                Név
                <input aria-label="Szerelvény neve" value={szerelvenyNev} onChange={(event) => setSzerelvenyNev(event.target.value)} onBlur={commitSzerelvenyMeret} />
              </label>
              <label>
                Eszköz
                <select aria-label="Szerelvény eszköze" value={selectedSzerelveny.eszkozId} onChange={(event) => irElemEszkoz("szerelveny", event.target.value)}>
                  {eszkozok.filter(gepeszetEszkoz).map((eszkoz) => (
                    <option key={eszkoz.id} value={eszkoz.id}>{eszkoz.name}</option>
                  ))}
                </select>
              </label>
              <label>
                Textúra
                <select
                  aria-label="Szerelvény textúrája"
                  value={texturaEszkozre(model, selectedSzerelveny.eszkozId, eszkozok) ?? ""}
                  onChange={(event) => {
                    const ertek = event.target.value;
                    rogzit(irEszkozTextura(modelRef.current, selectedSzerelveny.eszkozId, ertek === "" ? null : ertek));
                  }}
                >
                  <option value="">Sík szín</option>
                  {TEXTURA_VALASZTEK.map((minta) => (
                    <option key={minta.kulcs} value={minta.kulcs}>{minta.nev}</option>
                  ))}
                </select>
              </label>
              <label>
                Szélesség (mm)
                <input aria-label="Szerelvény szélessége" value={szerelvenySzelesseg} onChange={(event) => setSzerelvenySzelesseg(event.target.value)} onBlur={commitSzerelvenyMeret} />
              </label>
              <label>
                Mélység (mm)
                <input aria-label="Szerelvény mélysége" value={szerelvenyMelyseg} onChange={(event) => setSzerelvenyMelyseg(event.target.value)} onBlur={commitSzerelvenyMeret} />
              </label>
              <label>
                Magasság (mm)
                <input aria-label="Szerelvény magassága" value={szerelvenyMagassag} onChange={(event) => setSzerelvenyMagassag(event.target.value)} onBlur={commitSzerelvenyMeret} />
              </label>
              <label>
                Elforgatás (°)
                <input aria-label="Szerelvény elforgatása" value={szerelvenyForgatas} onChange={(event) => setSzerelvenyForgatas(event.target.value)} onBlur={commitSzerelvenyMeret} />
              </label>
              <button type="button" onClick={removeSelection}>Szerelvény törlése</button>
            </div>
          </section>
        ) : selectedButor ? (
          <section className="room selected">
            <p>{selectedButor.name || butorCimke(selectedButor.kind)}</p>
            <div className="opening-form">
              <label>
                Név
                <input aria-label="Bútor neve" value={butorNev} onChange={(event) => setButorNev(event.target.value)} onBlur={commitButorMeret} />
              </label>
              <label>
                Eszköz
                <select
                  aria-label="Bútor eszköze"
                  value={selectedButor.eszkozId ?? ""}
                  onChange={(event) => irElemEszkoz("butor", event.target.value)}
                >
                  <option value="">Nincs eszköz</option>
                  {eszkozok.filter(berendezesEszkoz).map((eszkoz) => (
                    <option key={eszkoz.id} value={eszkoz.id}>{eszkoz.name}</option>
                  ))}
                </select>
              </label>
              <label>
                Textúra
                <select
                  aria-label="Bútor textúrája"
                  value={selectedButor.eszkozId == null ? "" : texturaEszkozre(model, selectedButor.eszkozId, eszkozok) ?? ""}
                  disabled={selectedButor.eszkozId == null}
                  onChange={(event) => {
                    if (selectedButor.eszkozId == null) return;
                    const ertek = event.target.value;
                    rogzit(irEszkozTextura(modelRef.current, selectedButor.eszkozId, ertek === "" ? null : ertek));
                  }}
                >
                  <option value="">Sík szín</option>
                  {TEXTURA_VALASZTEK.map((minta) => (
                    <option key={minta.kulcs} value={minta.kulcs}>{minta.nev}</option>
                  ))}
                </select>
              </label>
              <label>
                Szélesség (mm)
                <input aria-label="Szélesség milliméterben" value={butorSzelesseg} onChange={(event) => setButorSzelesseg(event.target.value)} onBlur={commitButorMeret} />
              </label>
              <label>
                Mélység (mm)
                <input aria-label="Mélység milliméterben" value={butorMelyseg} onChange={(event) => setButorMelyseg(event.target.value)} onBlur={commitButorMeret} />
              </label>
              <label>
                Magasság (mm)
                <input aria-label="Magasság milliméterben" value={butorMagassag} onChange={(event) => setButorMagassag(event.target.value)} onBlur={commitButorMeret} />
              </label>
              <label>
                Elforgatás (°)
                <input aria-label="Bútor elforgatása" value={butorForgatas} onChange={(event) => setButorForgatas(event.target.value)} onBlur={commitButorMeret} />
              </label>
              <label className="illesztes">
                <input
                  type="checkbox"
                  checked={falhozIllesztes}
                  onChange={(event) => setFalhozIllesztes(event.target.checked)}
                />
                Falhoz illesztés
              </label>
              <button type="button" onClick={removeSelection}>Bútor törlése</button>
            </div>
            <p className="muted">{sugo.butorKijelolve}</p>
          </section>
        ) : selectedLepcso ? (
          <section className="room selected">
            <p>Lépcső</p>
            <div className="opening-form">
              <label>
                Szélesség (mm)
                <input aria-label="Lépcső szélessége milliméterben" value={lepcsoSzelesseg} onChange={(event) => setLepcsoSzelesseg(event.target.value)} onBlur={commitLepcsoMeret} />
              </label>
              <label>
                Fellépés (mm)
                <input aria-label="Fellépés milliméterben" value={lepcsoFellepes} onChange={(event) => setLepcsoFellepes(event.target.value)} onBlur={commitLepcsoMeret} />
              </label>
              <label>
                Belépés (mm)
                <input aria-label="Belépés milliméterben" value={lepcsoBelepes} onChange={(event) => setLepcsoBelepes(event.target.value)} onBlur={commitLepcsoMeret} />
              </label>
              <label>
                Fokszám
                <input aria-label="Fokszám" value={lepcsoFok} onChange={(event) => setLepcsoFok(event.target.value)} onBlur={commitLepcsoMeret} />
              </label>
              <button type="button" onClick={removeSelection}>Lépcső törlése</button>
            </div>
            {lepcsoMennyiseg(selectedLepcso).warning ? <p className="muted">{lepcsoMennyiseg(selectedLepcso).warning}</p> : null}
          </section>
        ) : selectedPiller ? (
          <section className="room selected">
            <p>Pillér</p>
            <div className="opening-form">
              <label>
                {pillerFajta === "KOR" ? "Átmérő (mm)" : "Oldal (mm)"}
                <input aria-label={pillerFajta === "KOR" ? "Átmérő milliméterben" : "Oldal milliméterben"} value={pillerOldal} onChange={(event) => setPillerOldal(event.target.value)} onBlur={() => commitPillerMeret()} />
              </label>
              <label>
                Magasság (mm)
                <input aria-label="Pillér magassága milliméterben" value={pillerMagassag} onChange={(event) => setPillerMagassag(event.target.value)} onBlur={() => commitPillerMeret()} />
              </label>
              <label>
                Forma
                <select
                  aria-label="Pillér formája"
                  value={pillerFajta}
                  onChange={(event) => commitPillerMeret(event.target.value as PillerKind)}
                >
                  <option value="TEGLALAP">Téglalap</option>
                  <option value="KOR">Kör</option>
                </select>
              </label>
              <button type="button" onClick={removeSelection}>Pillér törlése</button>
            </div>
          </section>
        ) : selectedRoom ? (
          <section className="room selected">
            <p>{selectedRoom.name}</p>
            <p className="muted">{selectedRoom.areaM2.toFixed(2)} m² · kerület {selectedRoom.perimeterM.toFixed(2)} m</p>
            <div className="opening-form">
              <label>
                Falfesték
                <select
                  aria-label="Falfesték"
                  value={mezoErtek(selectedRoom.id, "FALFESTEK", falfestekek)}
                  onChange={(event) => irMezo(selectedRoom.id, "FALFESTEK", event.target.value)}
                >
                  <option value="">—</option>
                  {falfestekek.map((eszkoz) => (
                    <option key={eszkoz.id} value={eszkoz.id}>{eszkoz.name}</option>
                  ))}
                </select>
              </label>
              <label>
                Mennyezetfesték
                <select
                  aria-label="Mennyezetfesték"
                  value={mezoErtek(selectedRoom.id, "MENNYEZETFESTEK", falfestekek)}
                  onChange={(event) => irMezo(selectedRoom.id, "MENNYEZETFESTEK", event.target.value)}
                >
                  <option value="">—</option>
                  {falfestekek.map((eszkoz) => (
                    <option key={eszkoz.id} value={eszkoz.id}>{eszkoz.name}</option>
                  ))}
                </select>
              </label>
              <label>
                Padlóburkolat
                <select
                  aria-label="Padlóburkolat"
                  value={mezoErtek(selectedRoom.id, "PADLOBURKOLAT", padloburkolatok)}
                  onChange={(event) => irMezo(selectedRoom.id, "PADLOBURKOLAT", event.target.value)}
                >
                  <option value="">—</option>
                  {padloburkolatok.map((eszkoz) => (
                    <option key={eszkoz.id} value={eszkoz.id}>{eszkoz.name}</option>
                  ))}
                </select>
              </label>
              <label>
                Lerakás
                <select
                  aria-label="Lerakás"
                  value={padloLerakas(model, selectedRoom.id).minta}
                  onChange={(event) => irPadloMinta(selectedRoom.id, event.target.value)}
                >
                  {LERAKAS_VALASZTEK.map((item) => (
                    <option key={item.ertek} value={item.ertek}>{item.cimke}</option>
                  ))}
                </select>
              </label>
              <label>
                Lap iránya
                <select
                  aria-label="Lap iránya"
                  value={padloIranyErtek(selectedRoom.id)}
                  onChange={(event) => irPadloIrany(selectedRoom.id, event.target.value)}
                >
                  {LAP_IRANY_VALASZTEK.map((item) => (
                    <option key={item.ertek} value={item.ertek}>{item.cimke}</option>
                  ))}
                </select>
              </label>
              <fieldset className="opening-form">
                <legend>Rétegrend</legend>
                <p className="muted">Alulról felfelé. A legfelső a járófelület.</p>
                <label>
                  Eszköz
                  <select
                    aria-label="Födém réteg eszköze"
                    value={ujFodemEszkoz}
                    onChange={(event) => setUjFodemEszkoz(event.target.value)}
                  >
                    <option value="">—</option>
                    {eszkozok.map((eszkoz) => (
                      <option key={eszkoz.id} value={eszkoz.id}>{eszkoz.name}</option>
                    ))}
                  </select>
                </label>
                <button type="button" onClick={() => hozzaadFodemReteg(selectedRoom.id)}>Réteg hozzáadása</button>
                {fodemLista.map((reteg, index) => (
                  <div className="inline" key={reteg.id}>
                    <span>
                      {reteg.nev} · {reteg.thicknessMm} mm
                      {index === fodemLista.length - 1 ? " · járófelület" : ""}
                    </span>
                    <input
                      key={`${reteg.id}-${reteg.thicknessMm}`}
                      aria-label={`${reteg.nev} vastagsága milliméterben`}
                      defaultValue={reteg.thicknessMm}
                      onBlur={(event) => commitFodemVastagsag(selectedRoom.id, reteg.id, event.target.value)}
                    />
                    <button type="button" onClick={() => torolFodemReteg(selectedRoom.id, reteg.id)}>Törlés</button>
                  </div>
                ))}
              </fieldset>
            </div>
            <h3>Felületek</h3>
            {roomSurfaces.length === 0 ? <p className="muted">Nincs hozzárendelt felület.</p> : roomSurfaces.map((surface) => (
              <p key={surface.id} className="muted">
                {SURFACE_KIND[surface.kind]} · {DISCIPLINE_LABEL[surface.discipline]}
                {surface.wallId ? ` · ${surface.wallId}` : ""}
                {surface.eszkozId != null ? ` · ${eszkozCimke(surface.eszkozId)}` : ""}
              </p>
            ))}
          </section>
        ) : objectCount === 1 ? (
          <section className="room">
            <p>1 elem kijelölve</p>
            <p className="muted">Húzd a kijelölt elemet.</p>
            <button type="button" onClick={removeSelection}>Törlés</button>
          </section>
        ) : (
          <p className="muted">
            Kattintson egy falra, nyílásra, szerelvényre vagy nyomvonalra. Shift hozzáad. Üres hely törli a kijelölést.
            Húzd a kijelölt elemet.
          </p>
        )}

        <h2>Nyílászáró</h2>
        <p className="muted">{selection.wallIds[0] ? `Kijelölt fal: ${selection.wallIds[0]}` : selectedOpening ? "A kijelölt nyílás két széle fogópont. A méret itt is írható." : "Ajtó vagy ablak eszközzel kattintson egy falra. A lerakott nyílás a falon húzható."}</p>
        <div className="opening-form">
          <label>
            Típus
            <select
              value={openingKind}
              onChange={(event) => {
                const kind = event.target.value as "AJTO" | "ABLAK";
                setOpeningKind(kind);
                const openingId = selectionRef.current.openingIds.length === 1 ? selectionRef.current.openingIds[0] : null;
                if (!openingId) return;
                const result = updateOpening(modelRef.current, openingId, { kind });
                if (!result.ok) {
                  setStatus(result.error);
                  return;
                }
                rogzit(result.model);
                setStatus("A nyílás mérete frissült.");
              }}
            >
              <option value="AJTO">Ajtó</option>
              <option value="ABLAK">Ablak</option>
            </select>
          </label>
          <label>
            Eltolás (mm)
            <input value={offsetText} onChange={(event) => setOffsetText(event.target.value)} onBlur={commitKijeloltNyilas} />
          </label>
          <label>
            Szélesség (mm)
            <input value={widthText} onChange={(event) => setWidthText(event.target.value)} onBlur={commitKijeloltNyilas} />
          </label>
          <label>
            Magasság (mm)
            <input value={heightText} onChange={(event) => setHeightText(event.target.value)} onBlur={commitKijeloltNyilas} />
          </label>
          <label>
            Parapet (mm)
            <input value={sillText} onChange={(event) => setSillText(event.target.value)} onBlur={commitKijeloltNyilas} />
          </label>
          <label>
            Spaletta (mm)
            <input
              aria-label="Spaletta"
              value={spalettaText}
              onChange={(event) => setSpalettaText(event.target.value)}
              onBlur={commitSpaletta}
            />
          </label>
          <button onClick={placeOpening}>Nyílászáró elhelyezése</button>
        </div>

        <h2>Helyiségek</h2>
        {namedRooms.length === 0 ? (
          <p className="muted">Nincs zárt helyiség. A falaknak közös csomóponttal kell körbezárniuk; rés esetén nem keletkezik helyiség.</p>
        ) : namedRooms.map((room) => (
          <section className={room.id === selection.roomId ? "room selected" : "room"} key={room.id}>
            <input
              aria-label="Helyiség neve"
              value={roomNames[room.id] ?? room.name}
              onFocus={(event) => {
                nevFokusz.current = event.currentTarget.value;
              }}
              onChange={(event) => {
                const next = { ...roomNamesRef.current, [room.id]: event.target.value };
                roomNamesRef.current = next;
                setRoomNames(next);
              }}
              onBlur={(event) => {
                const nev = event.currentTarget.value;
                if (nev === nevFokusz.current) return;
                const next = { ...roomNamesRef.current, [room.id]: nev };
                roomNamesRef.current = next;
                setRoomNames(next);
                jegyezEpulet(aktivEpulet(modelRef.current), next);
              }}
            />
            <p className="muted">{room.areaM2.toFixed(2)} m² · kerület {room.perimeterM.toFixed(2)} m · belmagasság {room.heightMm} mm</p>
          </section>
        ))}

        <h2>Tető</h2>
        <div className="opening-form">
          <label>
            Lejtés ‰
            <input inputMode="decimal" value={pitchText} onChange={(event) => setPitchText(event.target.value)} />
          </label>
          <label>
            Eresz mm
            <input inputMode="decimal" value={eaveText} onChange={(event) => setEaveText(event.target.value)} />
          </label>
          <button type="button" onClick={() => placeRoof("LAPOS")}>Lapostető</button>
          <button type="button" onClick={() => placeRoof("NYEREG")}>Nyeregtető</button>
        </div>

      </Paletta>
      <Paletta id="mennyiseg" cim="Mennyiség" csukva={csukottPaletta.mennyiseg} onCsuk={() => palettaCsuk("mennyiseg")}>
        <h2>Mennyiségek</h2>
        {tervSorok.length === 0 ? <p className="muted">Még nincs mennyiség.</p> : (
          <MennyisegTabla
            sorok={tervSorok}
            cimke={eszkozCimke}
            figyelmeztetes={(line) => (line.discipline === "LEPCSO" && line.unit === "m2"
              ? lepcsoMenny.find((sor) => sor.label === line.label)?.warning ?? null
              : null)}
          />
        )}
        {selectedRoom ? (
          <section className="berendezes-blokk" aria-label="Helyiség összesítő">
            <h3>{selectedRoom.name}</h3>
            {helyisegSorok.length === 0 ? <p className="muted">Ebben a helyiségben nincs összesíthető mennyiség.</p> : (
              <MennyisegTabla sorok={helyisegSorok} cimke={eszkozCimke} />
            )}
          </section>
        ) : null}
        <p className="muted">Csomópont: {model.nodes.length} · Fal: {model.walls.length}</p>
        {utkozesek.length === 0 ? null : (
          <section className="utkozes-blokk" aria-label="Ütközések">
            <h3>Ütközések</h3>
            <ul>
              {utkozesek.map((sor) => (
                <li key={sor.id}>{sor.szoveg}</li>
              ))}
            </ul>
          </section>
        )}
      </Paletta>
      </PalettaTer>
    </div>
  );
}

let kepernyoTiltas = 0;

function nativKepernyo(muvelet: string): boolean {
  const hid = (window as Window & { epuletTeljesKepernyo?: (m?: string) => unknown }).epuletTeljesKepernyo;
  if (typeof hid !== "function") return false;
  const valasz = hid(muvelet);
  if (muvelet === "ki") return valasz === true;
  return true;
}

function valtTeljesKepernyo(muvelet: "be" | "ki" | "valt") {
  if (muvelet === "valt") {
    const most = Date.now();
    if (most - kepernyoTiltas < 350) return;
    kepernyoTiltas = most;
  }
  if (nativKepernyo(muvelet)) return;
  if (muvelet === "ki" || (muvelet === "valt" && document.fullscreenElement)) {
    void document.exitFullscreen?.();
    return;
  }
  void document.documentElement.requestFullscreen?.().catch(() => undefined);
}

function kijelolesSzam(selection: Selection): number {
  return selection.wallIds.length
    + selection.openingIds.length
    + selection.electricalIds.length
    + selection.routeIds.length
    + selection.butorIds.length
    + selection.szerelvenyIds.length
    + selection.lepcsoIds.length
    + selection.pillerIds.length
    + selection.meresIds.length
    + selection.tengelyIds.length
    + selection.metszetIds.length;
}

function szam(value: string): number {
  return Number(value.trim().replace(",", "."));
}

function allapotAzonos(a: unknown, b: unknown): boolean {
  return kanonikus(a) === kanonikus(b);
}

function kanonikus(value: unknown): string {
  return JSON.stringify(rendezett(value));
}

function rendezett(value: unknown): unknown {
  if (Array.isArray(value)) return value.map(rendezett);
  if (value && typeof value === "object") {
    const obj = value as Record<string, unknown>;
    const out: Record<string, unknown> = {};
    for (const key of Object.keys(obj).sort()) out[key] = rendezett(obj[key]);
    return out;
  }
  return value;
}

function listaNelkul(model: BuildingModel, selection: Selection): BuildingModel {
  let next = model;
  if (selection.butorIds.length > 0) {
    const drop = new Set(selection.butorIds);
    next = butorokAModellen(next, (next.butorok ?? []).filter((item) => !drop.has(item.id)));
  }
  if (selection.szerelvenyIds.length > 0) {
    const drop = new Set(selection.szerelvenyIds);
    next = { ...next, szerelvenyek: (next.szerelvenyek ?? []).filter((item) => !drop.has(item.id)) };
  }
  if (selection.lepcsoIds.length > 0) {
    const drop = new Set(selection.lepcsoIds);
    next = lepcokAModellen(next, (next.lepcok ?? []).filter((item) => !drop.has(item.id)));
  }
  if (selection.pillerIds.length > 0) {
    const drop = new Set(selection.pillerIds);
    next = pillerekAModellen(next, (next.pillerek ?? []).filter((item) => !drop.has(item.id)));
  }
  if (selection.meresIds.length > 0) next = meresTorol(next, selection.meresIds);
  if (selection.tengelyIds.length > 0) next = tengelyTorol(next, selection.tengelyIds);
  return next;
}

function pdfHatterMent(pdf: boolean) {
  try {
    if (pdf) sessionStorage.setItem(PDF_HATTER_KEY, "1");
    else sessionStorage.removeItem(PDF_HATTER_KEY);
  } catch {
    /* a böngésző nem engedi a sessionStorage-t */
  }
}

function onlyHit(hit: DragHit): Selection {
  if (hit?.kind === "wall") return { ...URES_KIJELOLES, wallIds: [hit.id] };
  if (hit?.kind === "opening") return { ...URES_KIJELOLES, openingIds: [hit.id] };
  if (hit?.kind === "electrical") return { ...URES_KIJELOLES, electricalIds: [hit.id] };
  if (hit?.kind === "route") return { ...URES_KIJELOLES, routeIds: [hit.id] };
  if (hit?.kind === "room") return { ...URES_KIJELOLES, roomId: hit.id };
  return URES_KIJELOLES;
}

function hasHit(selection: Selection, hit: DragHit): boolean {
  if (!hit || hit.kind === "room") return false;
  if (hit.kind === "wall") return selection.wallIds.includes(hit.id);
  if (hit.kind === "opening") return selection.openingIds.includes(hit.id);
  if (hit.kind === "electrical") return selection.electricalIds.includes(hit.id);
  return selection.routeIds.includes(hit.id);
}

function toggleHit(selection: Selection, hit: DragHit): Selection {
  if (!hit || hit.kind === "room") return selection;
  const key = hit.kind === "wall"
    ? "wallIds"
    : hit.kind === "opening"
      ? "openingIds"
      : hit.kind === "electrical"
        ? "electricalIds"
        : "routeIds";
  const list = selection[key];
  const next = list.includes(hit.id) ? list.filter((id) => id !== hit.id) : [...list, hit.id];
  return { ...selection, [key]: next, roomId: null };
}

function hatterKulcs(hatter: HatterDokumentum): string {
  return `${hatter.mmPerPixel}:${hatter.dataUrl?.length ?? 0}:${hatter.contentType}`;
}

interface Kezdet {
  model: BuildingModel;
  epulet: SzintesEpulet;
  aktivId: string;
  retegek: RetegLathatosag;
}

function beolvasKezdet(): Kezdet {
  const legacy = takeLegacyButor();
  const mentett = readStoredLevels();
  const kezdet = mentett ?? alapKezdet(readStoredModel());
  return legacyButorAModellbe(kezdet, legacy);
}

function alapKezdet(model: BuildingModel): Kezdet {
  const epulet = ketAlapSzint(model);
  const elso = epulet.szintek[0];
  return {
    model: elso.model,
    epulet,
    aktivId: elso.id,
    retegek: { ...MINDEN_RETEG_LATHATO },
  };
}

function takeLegacyButor(): Record<string, Butor[]> {
  try {
    const raw = localStorage.getItem(BUTOR_KEY);
    if (!raw) return {};
    localStorage.removeItem(BUTOR_KEY);
    return readButorSzint(JSON.parse(raw));
  } catch {
    return {};
  }
}

function legacyButorAModellbe(kezdet: Kezdet, legacy: Record<string, Butor[]>): Kezdet {
  if (Object.keys(legacy).length === 0) return kezdet;
  let changed = false;
  const szintek = kezdet.epulet.szintek.map((szint) => {
    if (Object.prototype.hasOwnProperty.call(szint.model, "butorok")) return szint;
    const list = legacy[szint.id];
    if (!list || list.length === 0) return szint;
    changed = true;
    return { ...szint, model: butorokAModellen(szint.model, list) };
  });
  if (!changed) return kezdet;
  const aktiv = szintek.find((szint) => szint.id === kezdet.aktivId) ?? szintek[0];
  return {
    model: aktiv.model,
    epulet: { szintek },
    aktivId: aktiv.id,
    retegek: kezdet.retegek,
  };
}

function ketAlapSzint(foldszint: BuildingModel): SzintesEpulet {
  return addLevel(addLevel({ szintek: [] }, "Földszint", 0, foldszint), "Emelet", 3000);
}

function readStoredLevels(): Kezdet | null {
  try {
    const raw = localStorage.getItem(SZINTEK_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object") return null;
    const row = parsed as { aktivId?: unknown; retegek?: unknown; szintek?: unknown };
    if (!Array.isArray(row.szintek)) return null;
    const szintek: Szint[] = [];
    for (const item of row.szintek) {
      const szint = szintFromStored(item);
      if (szint) szintek.push(szint);
    }
    let epulet: SzintesEpulet = { szintek };
    if (!epulet.szintek.some((szint) => szint.name === "Földszint")) {
      const minta = epulet.szintek.length === 0 ? readStoredModel() : undefined;
      epulet = addLevel(epulet, "Földszint", 0, minta);
    }
    if (!epulet.szintek.some((szint) => szint.name === "Emelet")) {
      epulet = addLevel(epulet, "Emelet", 3000);
    }
    if (epulet.szintek.length < 2) return null;
    const aktiv = epulet.szintek.find((szint) => szint.id === row.aktivId) ?? epulet.szintek[0];
    return {
      model: aktiv.model,
      epulet,
      aktivId: aktiv.id,
      retegek: retegekOrDefault(row.retegek),
    };
  } catch {
    return null;
  }
}

function szintFromStored(item: unknown): Szint | null {
  if (!item || typeof item !== "object") return null;
  const row = item as {
    id?: unknown;
    name?: unknown;
    elevationMm?: unknown;
    padloszintMm?: unknown;
    belmagassagMm?: unknown;
    metszet?: unknown;
    model?: unknown;
  };
  if (typeof row.id !== "string" || !row.id.trim()) return null;
  if (typeof row.name !== "string" || !row.name.trim()) return null;
  if (typeof row.elevationMm !== "number" || !Number.isFinite(row.elevationMm)) return null;
  const parsed = parseBuildingModel(row.model);
  if (!parsed.ok || parsed.model.schemaVersion !== 1) return null;
  return {
    id: row.id,
    name: row.name.trim(),
    elevationMm: row.elevationMm,
    ...szintMezok(row),
    ...metszetMezo(row.metszet),
    model: parsed.model,
  };
}

function metszetMezo(value: unknown): { metszet?: MetszetVonal[] } {
  const metszet = metszetBeolvas(value);
  return metszet ? { metszet } : {};
}

function szintSzoveg(epulet: SzintesEpulet, aktivId: string): { padlo: string; belmag: string } {
  const index = epulet.szintek.findIndex((szint) => szint.id === aktivId);
  const szint = index >= 0 ? epulet.szintek[index] : epulet.szintek[0];
  if (!szint) return { padlo: "0", belmag: "2700" };
  return {
    padlo: String(padloYMm(szint, Math.max(index, 0))),
    belmag: String(szintBelmagassagMm(szint)),
  };
}

function retegekOrDefault(value: unknown): RetegLathatosag {
  const next: RetegLathatosag = { ...MINDEN_RETEG_LATHATO };
  if (!value || typeof value !== "object") return next;
  const row = value as Partial<Record<Reteg, unknown>>;
  for (const reteg of RETEGEK) {
    if (typeof row[reteg] === "boolean") next[reteg] = row[reteg];
  }
  return next;
}

const MENNYISEG_SORREND: readonly QuantityLine["discipline"][] = [
  "FALAZAT",
  "SZARAZEPITES",
  "NYILASZARO",
  "FESTES",
  "BURKOLAS",
  "RETEGRAD",
  "VILLAMOS",
  "GEPESZET",
  "TETO",
  "BERENDEZES",
  "LEPCSO",
  "PILLER",
  "FALALLAPOT",
  "KONSZIGNACIO",
];

const MENNYISEG_CIM: Record<QuantityLine["discipline"], string> = {
  FALAZAT: "Falazat",
  SZARAZEPITES: "Szárazépítés",
  NYILASZARO: "Nyílászáró",
  FESTES: "Festés",
  BURKOLAS: "Burkolás",
  RETEGRAD: "Rétegrend",
  VILLAMOS: "Villamos",
  GEPESZET: "Gépészet",
  TETO: "Tető",
  BERENDEZES: "Berendezés",
  LEPCSO: "Lépcső",
  PILLER: "Pillér",
  FALALLAPOT: "Falállapot",
  KONSZIGNACIO: "Konszignáció",
};

function panelSzakagok(sorok: readonly QuantityLine[]) {
  return MENNYISEG_SORREND
    .map((discipline) => ({ discipline, sorok: sorok.filter((line) => line.discipline === discipline) }))
    .filter((szakag) => szakag.sorok.length > 0);
}

function MennyisegTabla({
  sorok,
  cimke,
  figyelmeztetes,
}: {
  sorok: readonly QuantityLine[];
  cimke: (id: number | null) => string;
  figyelmeztetes?: (line: QuantityLine) => string | null;
}) {
  return (
    <table>
      <thead>
        <tr>
          <th>Szakág</th>
          <th>Megnevezés</th>
          <th className="num">Mennyiség</th>
        </tr>
      </thead>
      {panelSzakagok(sorok).map((szakag) => (
        <tbody key={szakag.discipline}>
          <tr className="kimutatas-szakag">
            <td>{MENNYISEG_CIM[szakag.discipline]}</td>
            <td />
            <td />
          </tr>
          {szakag.sorok.map((line, index) => {
            const nev = eszkozMegnevezes(line, cimke(line.eszkozId));
            const jelzes = figyelmeztetes?.(line);
            return (
              <tr key={`${szakag.discipline}-${line.eszkozId ?? "nincs"}-${line.unit}-${line.label}-${index}`}>
                <td />
                <td>
                  {nev}
                  {jelzes ? <span className="muted"> · {jelzes}</span> : null}
                </td>
                <td className="num">{mennyisegSzoveg(line.quantity, line.unit)}</td>
              </tr>
            );
          })}
        </tbody>
      ))}
    </table>
  );
}

function eszkozMegnevezes(line: QuantityLine, cimke: string): string {
  if (!cimke || line.label === cimke || line.label.includes(cimke)) return line.label;
  return `${line.label} · ${cimke}`;
}

function mennyisegSzoveg(quantity: number, unit: string): string {
  if (unit === "db") return `${Number.isInteger(quantity) ? String(quantity) : quantity.toFixed(2)} db`;
  if (unit === "m3") return `${quantity.toFixed(3)} m³`;
  if (unit === "m2") return `${quantity.toFixed(2)} m²`;
  return `${quantity.toFixed(2)} ${unit}`;
}

function readStoredModel(): BuildingModel {
  try {
    const raw = localStorage.getItem(MODEL_KEY);
    if (!raw) return emptyModel();
    const parsed = parseBuildingModel(JSON.parse(raw));
    return parsed.ok ? parsed.model : emptyModel();
  } catch {
    return emptyModel();
  }
}

function readStoredNames(): Record<string, string> {
  try {
    const raw = localStorage.getItem(NAMES_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return {};
    const names: Record<string, string> = {};
    for (const [key, value] of Object.entries(parsed)) {
      if (typeof value === "string") names[key] = value;
    }
    return names;
  } catch {
    return {};
  }
}

function readStoredHatter(): HatterDokumentum | null {
  try {
    const raw = localStorage.getItem(HATTER_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return null;
    const row = parsed as Partial<HatterDokumentum>;
    if (typeof row.mmPerPixel !== "number" || !(row.mmPerPixel > 0)) return null;
    const contentType = typeof row.contentType === "string" && row.contentType ? row.contentType : "image/png";
    const dataUrl = typeof row.dataUrl === "string" && row.dataUrl.startsWith("data:image/") ? row.dataUrl : undefined;
    return dataUrl ? { mmPerPixel: row.mmPerPixel, contentType, dataUrl } : { mmPerPixel: row.mmPerPixel, contentType };
  } catch {
    return null;
  }
}

function alaprajzPixelek(image: CanvasImageSource, widthPx: number, heightPx: number): Uint8Array | null {
  if (!Number.isSafeInteger(widthPx) || !Number.isSafeInteger(heightPx) || widthPx <= 0 || heightPx <= 0) return null;
  const cells = widthPx * heightPx;
  if (!Number.isSafeInteger(cells) || cells > 40_000_000) return null;
  try {
    const canvas = document.createElement("canvas");
    canvas.width = widthPx;
    canvas.height = heightPx;
    const ctx = canvas.getContext("2d", { willReadFrequently: true });
    if (!ctx) return null;
    ctx.drawImage(image, 0, 0, widthPx, heightPx);
    return szurkePixelek(ctx.getImageData(0, 0, widthPx, heightPx).data, cells);
  } catch {
    return null;
  }
}

function loadHtmlImage(src: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const image = new Image();
    image.onload = () => resolve(image);
    image.onerror = () => reject(new Error("kep"));
    image.src = src;
  });
}

function anyagKepFajlJo(file: File): boolean {
  const tipus = (file.type || "").toLowerCase();
  if (tipus === "image/png" || tipus === "image/jpeg" || tipus === "image/webp") return true;
  const nev = file.name.toLowerCase();
  return nev.endsWith(".png") || nev.endsWith(".jpg") || nev.endsWith(".jpeg") || nev.endsWith(".webp");
}

function readFileAsDataUrl(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error ?? new Error("fajl"));
    reader.readAsDataURL(file);
  });
}

/** A vektor csak háttér. Üres válasz nem fal, és nem dob. */
async function pdfHatterAllapot(mmPerPixel: number): Promise<{
  valasz: PdfHatterValasz | null;
  eles: HTMLImageElement | null;
  hiba: string | null;
}> {
  try {
    const response = await fetch(API_PDF_VONALAK, { cache: "no-store" });
    if (!response.ok) return { valasz: null, eles: null, hiba: PDF_NEM_OLVASHATO };
    const olvasott = pdfHatterOlvasas(await response.json());
    if (olvasott.hiba || !olvasott.valasz) {
      return { valasz: null, eles: null, hiba: olvasott.hiba };
    }
    if (hatterRajz(pdfHatterSzakaszok(olvasott.valasz, mmPerPixel)) === "vektor") {
      return { valasz: olvasott.valasz, eles: null, hiba: null };
    }
    return { valasz: null, eles: await pdfElesKep(), hiba: null };
  } catch {
    return { valasz: null, eles: null, hiba: PDF_NEM_OLVASHATO };
  }
}

async function pdfElesKep(): Promise<HTMLImageElement | null> {
  let url = "";
  try {
    const response = await fetch(hatterKepUrl(MEGJELENITETT_DPI_MAX), { cache: "no-store" });
    if (!response.ok) return null;
    const blob = await response.blob();
    if (blob.size < 8) return null;
    url = URL.createObjectURL(blob);
    const image = await loadHtmlImage(url);
    return image.naturalWidth > 0 && image.naturalHeight > 0 ? image : null;
  } catch {
    return null;
  } finally {
    if (url) URL.revokeObjectURL(url);
  }
}

async function pdfFalSzakaszok(mmPerPixel: number) {
  try {
    const response = await fetch(API_PDF_VONALAK, { cache: "no-store" });
    if (!response.ok) return [];
    const olvasott = pdfHatterOlvasas(await response.json());
    return pdfHatterSzakaszok(olvasott.valasz, mmPerPixel);
  } catch {
    return [];
  }
}

async function pdfToDataUrl(file: File): Promise<string> {
  const response = await fetch("/api/hatter-kep", {
    method: "PUT",
    headers: { "Content-Type": "application/pdf", "X-Hatter-Tarol": "0" },
    body: await file.arrayBuffer(),
  });
  if (!response.ok) throw new Error("pdf");
  const blob = await response.blob();
  if (blob.size < 8) throw new Error("pdf");
  return readFileAsDataUrl(new File([blob], "alaprajz.png", { type: "image/png" }));
}

async function imageFromHatter(doc: HatterDokumentum, signal?: AbortSignal): Promise<PlanBackground | null> {
  let revoke = "";
  try {
    let src = doc.dataUrl ?? "";
    if (!src) {
      const response = await fetch("/api/hatter-kep", { cache: "no-store", signal });
      if (!response.ok) return null;
      revoke = URL.createObjectURL(await response.blob());
      src = revoke;
    }
    const image = await loadHtmlImage(src);
    if (image.naturalWidth <= 0 || image.naturalHeight <= 0) return null;
    return {
      image,
      widthPx: image.naturalWidth,
      heightPx: image.naturalHeight,
      mmPerPixel: doc.mmPerPixel,
    };
  } catch {
    return null;
  } finally {
    if (revoke) URL.revokeObjectURL(revoke);
  }
}
