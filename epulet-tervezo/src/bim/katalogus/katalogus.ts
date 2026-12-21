/**
 * Eszközmenü szakaszai. A sorrend a menü sorrendje.
 * A felismerés a kategóriaútvonal és a név kulcsszavain megy,
 * ugyanazokon, mint a tervező (gipszkarton, fal, ajtó, ablak, festék, burkolat, lámpa, dugalj).
 * A Gipszkartonszerelés gyökér önmagában nem fal: ismeretlen tétel Egyéb.
 */
export const KATALOGUS_SZEKCIOK = [
  "Fal",
  "Nyílászáró",
  "Felület",
  "Villamos",
  "Gépészet",
  "Berendezés",
  "Egyéb",
] as const;

export type KatalogusSzekcio = (typeof KATALOGUS_SZEKCIOK)[number];

export interface KatalogusEszkoz {
  id: number;
  nev: string;
  kategoria: string;
}

export interface KatalogusCsoport<T extends KatalogusEszkoz = KatalogusEszkoz> {
  section: KatalogusSzekcio;
  items: T[];
}

/** Konkrétabb szakág a fal előtt, ahogy a fal-szakág sem nyeli le az ajtót, a festéket és a dugaljat. */
const SZABALYOK: readonly { section: Exclude<KatalogusSzekcio, "Egyéb">; minta: RegExp }[] = [
  { section: "Nyílászáró", minta: /nyilaszaro|ajto|ablak/ },
  { section: "Felület", minta: /felulet|festes|festek|burkol|csempe/ },
  { section: "Villamos", minta: /villamos|dugalj|kapcsolo|lampa|kabel|kotodoboz|kotesdoboz|eloszto/ },
  { section: "Gépészet", minta: /eldobozol|elotetfal|installacio/ },
  { section: "Berendezés", minta: /\bkad\b|sarokkad|\bwc\b|zuhany|kezmoso|\bmosdo\b|\bcsap\b|csaptelep|furdoszoba|furdobutor|ruhasszekreny|mosogatogep|paraelszivo|hutogep|\bhuto\b|fozolap|tuzhely|\bsuto\b|munkalap|konyhapult|mosogato|kamra|konyhaszekreny/ },
  { section: "Gépészet", minta: /gepeszet|vizvezetek|lefolyo|futes|szelloz|\bviz\b|radiator|szaniter|bide/ },
  { section: "Berendezés", minta: /berendezes|\bagy\b|kanape|szekreny|\basztal\b|\bszek\b|\bbutor\b|komod/ },
  {
    section: "Fal",
    minta: /gipszkarton|valaszfal|elotet|szarazepites|falazat|tegla|ytong|zsaluko|porotherm|komuves|\bfalak\b|\bfal\b/,
  },
];

/**
 * Tiszta csoportosítás menüszakaszokba. Üres szakaszt nem ad vissza.
 * A tételek sorrendje a bemenet sorrendje; a szakaszok a menü sorrendjében jönnek.
 */
export function groupDevices<T extends KatalogusEszkoz>(list: readonly T[]): KatalogusCsoport<T>[] {
  const buckets = new Map<KatalogusSzekcio, T[]>();
  if (!Array.isArray(list)) return [];
  for (const item of list) {
    if (!usable(item)) continue;
    const section = sectionOf(item);
    const items = buckets.get(section);
    if (items) items.push(item);
    else buckets.set(section, [item]);
  }
  const groups: KatalogusCsoport<T>[] = [];
  for (const section of KATALOGUS_SZEKCIOK) {
    const items = buckets.get(section);
    if (items && items.length > 0) groups.push({ section, items });
  }
  return groups;
}

function sectionOf(item: KatalogusEszkoz): KatalogusSzekcio {
  const text = `${fold(item.nev)} ${fold(item.kategoria).replace(/gipszkartonszereles/g, " ")}`;
  for (const rule of SZABALYOK) {
    if (rule.minta.test(text)) return rule.section;
  }
  return "Egyéb";
}

function usable(item: KatalogusEszkoz): boolean {
  return !!item
    && typeof item.id === "number" && Number.isFinite(item.id)
    && typeof item.nev === "string"
    && typeof item.kategoria === "string";
}

function fold(value: string): string {
  return value.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}
