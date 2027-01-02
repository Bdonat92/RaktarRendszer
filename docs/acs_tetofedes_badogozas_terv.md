# Ács, tetőfedés és bádogozás — megvalósítási terv

**Megvalósítva.** A felhasználó a tervet elfogadta, és kérte, hogy a három tetőszakág ne három külön első szintű ág legyen, hanem egy főmappa: **Ács-tetőfedés és bádogozás**. A DB-ben a szakágnevek továbbra is `Ács`, `Tetőfedés`, `Bádogozás`. A Normák fa és a tétel hozzáadása fa első szintjén a főmappa jelenik meg, alatta a három szakág, majd a munkanem és a tétel.

A vizsgálat a meglévő szakági katalógusok (gépi földmunka 1–44, kőműves 101–153, nyílászáró norma 201–272 és anyag 201–260) és a `docs/nyilaszaro_terv.md` mintája alapján történt.

A három szakág a családi ház **magastetőjét** kapja: ácsszerkezet és tetősík-előkészítés, cserép- vagy fémhéjazat, eresz- és szegélybádog. A nyílászáró tetőtéri ablaka (`NY-TET-*`) a **Nyílászáró** ágon marad. A kőműves kéménye (`KM-KEM-FAL`, `KM-KEM-REND`) a **Kőműves** ágon marad. Homlokzati hőszigetelés, födém hőszigetelése, belső tetőtéri kibélelés, festés most nem indul.

---

## 1. Ami már megvan, és újrahasználható

**Közös Normák fa.** A `GipszNormaAblak` a `KalkulacioNormaFa` fájával nyílik. A gipszkarton elöl áll. A többi szakág első szintje név szerint: **Gépi földmunka**, **Kőműves**, **Nyílászáró**, és a tetőmunka főmappája **Ács-tetőfedés és bádogozás**. A főmappa alatt **Ács**, **Tetőfedés**, **Bádogozás**, majd munkanem és tétel. Tételre kattintva a független anyagnév és a mennyiség látszik. A tételsorrend a `sorrend` mező.

**Tétel hozzáadása.** A kalkuláció a `GipszTarolo.mindenNormaKalkulaciohoz()` listát használja (gipsz + `SzakagiTarolo.normakMintGipsz()`). A `mintGipsz` az `eszkozKategoria` mezőt a `SzakagiAzon.normaFaUtvonal` szerint tölti: a tetőszakágaknál `Ács-tetőfedés és bádogozás / szakág / munkanem`, a többi szakágnál `szakág / munkanem`. A tétel hozzáadása fa a `kategoriaNev` úton ugyanezt az útvonalat kapja. Külön faépítő nem kell.

**Független anyagtörzs.** Táblák: `szakagi_anyag`, `szakagi_norma`, `szakagi_norma_anyag`, `szakagi_anyag_ar`, `szakagi_anyag_naplo`. A tetőanyag ide kerül, a `termekek` / `eszkoz_termekek` / `termek_arak` táblákba nem. Java seed tilos. Anyag szakáganként külön sor: ugyanaz a fizikai termék két szakágban két `szakagi_anyag` rekord, hogy a kapu és az árazás szakáganként független maradjon.

**Árazás.** Internetes nettó ár csak forrás-URL-lel, dátummal és nettó egységárral. A kézi ár nyer. Az árazatlan anyag látható marad. Tétel hozzáadásakor a `GipszArajanlatAblak.tetelFelvesz` figyelmeztet, ha van árazatlan anyag. A fa piros, ha a tétel, a munkanem, a szakág vagy a tető főmappa árazatlan anyagot tartalmaz. Anyag nélküli tétel (csak munkaóra) nem árazatlan. Második árazómotor nincs.

**Munkadíj.** Szakági sor: óra = mennyiség × óra/egység; munkadíj = `kerekFt(óra × óradíj)`. Helyiség óradíj, ha > 0; különben ajánlati / Alapadatok óradíj, ha > 0; különben `gipsz_beallitas.oradij`. A begépelt egységár a végleges. Haszon csak az anyag egységárán. A kedvezmény útja marad. A gipszkarton magasság-, távolság-, emelet- és alakszorzója szakági soron 1. A haszon-, kedvezmény- és óradíjképlet nem változik.

**Óramezők.** A séma: `gepora_per_egyseg`, `szakmunkas_ora_per_egyseg`, `ora_per_egyseg`. Külön segédóra mező nincs. A segéd idejét a `szakmunkas_ora_per_egyseg` tartalmazza; az `ora_indoklas` ezt kimondja. `ora_per_egyseg` = gépóra + szakmunkásóra.

**Mennyiség.** m²: Méret 1 × Méret 2, nyíláslevonással; ha csak Méret 1 van kitöltve, az a mennyiség. fm / óra / tétel: Méret 1. db: Méret 1, üresen 1. A `kg`, a `t` és az `m3` **nem** normaegység a mennyiségszámítóban; ezért a három szakágon csak `m2`, `fm`, `db`, `tétel` használható. Anyagoldalon a `db`, `fm`, `m2`, `doboz` a nyílászáró körben megengedett; a tetőnél a `liter` is kell a faanyagvédőhöz, ha a kereskedelmi egység ez. Ha a megvalósításkor a liter nem megy át a meglévő anyagegység-úton, a védőszer `doboz` / kanna egységet kap, a kanna űrtartalma a megjegyzésben.

**Katalóguskapu ma.** Földmunka: ha `szakag = 'Gépi földmunka'` szerint nincs norma, tölt. Kőműves: saját szakág. Nyílászáró: saját szakág. Kombi felvonulás: szakág + kód szerint idempotens. Az új szakágak **nem** tölthetők a régi „ha a `szakagi_norma` üres” kapuval, mert a törzs már nem üres. Mindhárom új szakág saját kaput kap.

**Azonosító.** Szakági norma a kalkulációban `1_000_000 + id`. Új tábla nem kell. Földmunka anyag 1–6, norma 1–44. Kőműves anyag 101–127, norma 101–153. Nyílászáró anyag 201–260, norma 201–272. A következő szabad sáv **301-től** indul. A három szakág külön százas sávot kap, a nyílászáró mintájára.

**Nyílászáró minta.** `szakagi_nyilaszaro_katalogus.sql`: 60 anyag, 72 norma, ár nélkül a katalógusfájlban, szakágankénti kapu. Az ár külön `szakagi_nyilaszaro_arak.sql`. A három tetőszakág ugyanezt a mintát követi. A földmunka, a kőműves és a nyílászáró SQL-hez nem nyúl.

---

## 2. Szakágak, kapu, fa, alapértelmezett tető

**Három szakágnév, nem egy összevont „Tető”.** A kivitelező, a fa és a helyiség óradíja is így különül el. Összevonásra nincs erős ok: a három munka más anyagot, más órát és más átfedést visz.

| Szakág | Konstans (később) | Azonosítósáv |
|---|---|---|
| `Ács` | `SzakagiAzon.SZAKAG_ACS = "Ács"` | norma és anyag **301–399** |
| `Tetőfedés` | `SzakagiAzon.SZAKAG_TETOFEDES = "Tetőfedés"` | norma és anyag **401–499** |
| `Bádogozás` | `SzakagiAzon.SZAKAG_BADOGOZAS = "Bádogozás"` | norma és anyag **501–599** |

A 400-as és 500-as sáv a későbbi bővítésnek marad üresen a sávon belül; más szakág 301 alatt marad.

**SQL-katalógus, MySQL-mérvadó.** Három új classpath fájl, ár nélkül:

- `src/main/resources/sql/szakagi_acs_katalogus.sql`
- `src/main/resources/sql/szakagi_tetofedes_katalogus.sql`
- `src/main/resources/sql/szakagi_badogozas_katalogus.sql`

Tartalmuk: anyagok, normák (hatókör, kizárás, egység, óra, óráindoklás, mikor kell családi háznál), norma–anyag kapcsolatok mennyiséggel. Java seed tilos.

**Szakágankénti betöltés.** `SzakagiTarolo.biztosit()` a nyílászáró kapu után hívja, ebben a sorrendben: `acsKatalogusHaHianyzik`, `tetofedesKatalogusHaHianyzik`, `badogozasKatalogusHaHianyzik`. Ha `SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Ács'` > 0, az ács nem tölt; ugyanez a másik két névre. A beszúrás a `UNIQUE (szakag, kod)` miatt is véd. A meglévő szakágak azonosítói érintetlenek.

**Faág.** A három szakág a közös főmappa **Ács-tetőfedés és bádogozás** alatt jelenik meg, sorrendben **Ács**, **Tetőfedés**, **Bádogozás**. A munkanemek a szakág alatt név szerint. A `sorrend` a munkanemen belüli tételsorrend. A többi szakág első szintje változatlan. A megjelenítési csoportosítás a `SzakagiAzon.normaFaUtvonal` leképezése; második árazómotor nincs.

**Tétel hozzáadása.** A meglévő fa és `normaHozzaad` / `tetelFelvesz` elég. Új párbeszéd nem kell. A sorokat érdemes **Ács**, **Tetőfedés**, **Bádogozás** helyiségbe tenni; a helyiség óradíja opcionális. m² tételnél Méret 1 × Méret 2 = a tetősík saját felülete. A tető m² sorra **ne** kerüljön gipszes „nyílás” levonás: a tetőablak és a kémény felülete a tetőfedő mennyiségben benne maradhat, a kivágást a keret- és bádogtételek viszik. Ha a felhasználó nyílást vesz fel, a mennyiség csökken — a tétel megjegyzése ezt kimondja.

**Ár, kitalálás nélkül.** A katalógus-SQL árat nem ír. Internetes ár csak azonosított nettó egységárra, URL-lel és dátummal, külön ár-SQL-ben. A 6. fejezet a 2027-01-02-én újraellenőrzött forrásokat rögzíti. Amihez nincs friss, nettó, egységazonos forrás, az árazatlan. Kézi ár továbbra is nyer.

**UI, minimális.** A `SzakagiAnyagPanel` szerkesztő szakág-combójába került a három konstans. A szűrő combo a főmappát és a három címkézett szakágot mutatja: `Ács-tetőfedés és bádogozás`, `Ács-tetőfedés és bádogozás / Ács`, és ugyanígy Tetőfedés, Bádogozás. A főmappa szűrő mindhárom szakág anyagát hozza. Külön anyag- vagy szakági normaablak nem kell. Az árazatlan figyelmeztetés és a piros fa a meglévő közös úton megy; a főmappa piros, ha bármely gyerek árazatlan.

**Számítás.** A meglévő szakági képlet elég. Új képlet, Ft/m² munkadíj, gipszszorzó: nem kell.

**Alapértelmezett családi ház tetője.** Új építésű, földszintes vagy tetőtér-beépítéses ház, **nyeregtető vagy kontyolt nyeregtető**, hajlás kb. 35–45°. Ács: fűrészelt fenyő fedélszék, fogópáros vagy szelemenes, a kiviteli tartószerkezeti terv felülírja a keresztmetszetet. Tetősík: páraáteresztő alátétfólia, ellenléc, tetőléc; teljes deszkázat csak ha a kiírás kéri. Tetőtérnél párazáró és **szarufák közötti** hőszigetelés az Ács ágon. Héjazat: **betoncserép, közép sáv** (azonosított minta: Terrán Danubia ColorSystem). Alternatíva, ha a kiírás kerámiát kér: **kerámia közép, hornyolt** (azonosított minta: Tondach Twiston 9 Natur téglavörös). Bádog: **színes bevonatos acél vagy alumínium**, 333-as függőeresz és 100-as lefolyó. Horganyzott a felújítás olcsóbb alternatívája. Réz családi háznál nem alap, a katalógus nem visz réz tételt. Fémcserép és trapézlemez melléképületre vagy alacsony hajlású kiírásra alternatíva, nem az alap ház.

**Fólia helye.** A páraáteresztő tetőfólia és a belső párazáró az **Ács** szakág. A tetőfedő a kész lécezésre rakja a cserepet. A gerincszalag, az ereszszellőző fésű és a vápatömítő a **Tetőfedés**. A bádog vápaelem a **Bádogozás**. Ugyanarra a tetősíkra fólia csak egyszer kerül.

**Hőszigetelés helye.** A szarufák közötti szigetelés tipikusan a tetőcsomag része, gyakran az ács vagy a tetőfedő rakja, a belső oldali párazáróval együtt. Ebben a tervben az **Ács** viszi, hogy a házajánlat ne legyen hiányos. A homlokzati hőszigetelő rendszer és a födém / padlás hőszigetelése **nem** ez a kör; későbbi szakág. Ha később önálló Hőszigetelés szakág készül, a szarufaközi tétel átköltözhet; addig az Ács ágon marad, és a Tetőfedés nem duplázza.

---

## 3. Minőségi sávok, típusok, egységek

### 3.1 Héjazat — amit a generálkivitelező külön áraz

Gyártói cikkszám a katalógus belső kódja, nem a szín- és felületkód. A sáv a magyar családi házas ajánlat nyelve. Egy házon egy héjazati rendszer.

| Sáv | Betoncserép | Kerámia | Fém |
|---|---|---|---|
| Alap | Alapfelületű betoncserép, kb. 10 db/m² | Natur hornyolt, kb. 9–10 db/m² | Horganyzott trapézlemez, melléképület |
| Közép | Színezett / ColorSystem betoncserép, ez az új ház alapja | Natur vagy FusionColor hornyolt, tipikus kerámia ház | Színes fémcserép |
| Prémium | Prémium felületű betoncserép | Engób, matt vagy mázas, jobb felület | Színes, rejtett rögzítésű fém, ha a kiírás kéri |

A sík / hódfarkú kerámia külön tétel, nem a közép hornyolt sáv. A gyártói Uw-szerű tanúsítvány itt nem értelmezett; a kiírás típusa felülírja a sávot.

### 3.2 Bádoganyag

| Sáv | Anyag | Mikor |
|---|---|---|
| Alapértelmezett | Színes alumínium vagy színes bevonatos acél | Új családi ház |
| Alternatíva | Horganyzott acél | Felújítás, melléképület, olcsóbb kiírás |
| Nem kerül a katalógusba | Réz, horgany-titán különleges rendszer | Családi háznál nem tipikus; kézi tétel, ha a kiírás kéri |

### 3.3 Egységválasztás

| Család | Egység | Miért |
|---|---|---|
| Tetősík: szaruzat, fólia, léc, deszka, szigetelés, héjazat | m2 | Méret 1 × Méret 2 = tetősík; a munka és az anyag a felülettel nő |
| Szelemen, kötő, fogó, ereszdeszka, gerinc, vápa, csatorna, szegély | fm | Méret 1 a hossz |
| Székoszlop, kibúvó, kéményszegés, tetőablak keret, szeglet | db | Darabra áraz a kivitelező |
| Felvonulás | tétel | Egyszeri állás |

Anyagfelhasználás: a gyártói anyagszükséglet a megjegyzésben. Veszteség cserépen 0,03–0,05, fólián 0,10 az átlapolás miatt, faanyagon 0,08, bádogon 0,08.

---

## 4. Javasolt tétellista munkanemenként

Az órák szakmai becslések a katalógus `ora_indoklas` mezőjéhez, a kőműves és a nyílászáró mintájára. Nem Ft/m² és nem Ft/fm. A pontos óraszám a SQL-írásakor kerül a sorba, indoklással. Anyag: **igen** = független törzs; **nem** = csak munkaóra (vagy gépóra).

A táblákban: G = gépóra/egység, Sz = szakmunkásóra/egység (segéddel), Ó = óra/egység. Ahol G = 0, a `gep_tipus` = `kézi`.

### 4.1 Ács — munkanemek

A fa munkanemei név szerint: Faanyagvédelem, Fedélszerkezet, Felvonulás és előkészítés, Hőszigetelés, Orom, eresz és kiállások, Tetősík rétegrend.

Azonosítók: norma 301-től, anyag 301-től, az 5.1 sorrendjében.

#### 4.1.1 Felvonulás és előkészítés

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 301 | AC-FEL-SZALL | Ács felvonulás, faanyag helyszínre hordása | tétel | 0.40 | 2.60 | 3.00 | nem | Minden ácsmunka elején |
| 302 | AC-FEL-ALLV | Tetőállvány, bak, létra a tetősíkhoz | m2 | 0.02 | 0.14 | 0.16 | nem | Ha a homlokzati állvány nem elég a tetősíkhoz |

Kizárás: kőműves homlokzati állvány (`KM-FEL-ALLV`), földmunkagép-felvonulás (`GF-FEL-*`).  
Tartalmazza (301): kiszállítás egyeztetése, lerakás, tetőtérbe / födémre hordás.  
Tartalmazza (302): tetőbak, tetőlétra, védőkorlát a munkához. A bádog és a tetőfedő ugyanezt az állványt használja; háromszor nem kell felvenni.  
`ora_indoklas` minta: „Szakmai becslés: családi ház ács felvonulása kb. 3 óra. Nem Ft/tétel díj.”

#### 4.1.2 Faanyagvédelem

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 303 | AC-VED-FA | Fedélszerkezet faanyagvédelme | m2 | 0 | 0.08 | 0.08 | VED-FA | Minden új fedélszék; m2 = tetősík |

Tartalmazza: gomba- és rovarölő mázolás vagy merítés a beépítés előtt.  
Nem tartalmazza: a látszó faszerkezet lazúrját, ha az festő kör.  
Anyag: 0,25 liter/m² tetősík, szakmai átlag; a kiviteli felület felülírja.

#### 4.1.3 Fedélszerkezet

A keresztmetszet családi házas alap: szarufa kb. 7,5×15 vagy 10×15, szelemen kb. 15×15, a tartószerkezeti terv felülírja. A mennyiség fm vagy m², nem m³.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 304 | AC-TALPSZ | Talpszelemen elhelyezése | fm | 0.02 | 0.28 | 0.30 | FA-TALPSZ, KAPOCS-ACS | Minden talpszelemenes fedélszék |
| 305 | AC-SZARU | Szaruzat készítése | m2 | 0.03 | 0.52 | 0.55 | FA-SZARU, KAPOCS-ACS, SZEG-ACS | **Alapértelmezett tetősík** |
| 306 | AC-TAREJ | Taréjszelemen elhelyezése | fm | 0.02 | 0.32 | 0.34 | FA-TAREJ, KAPOCS-ACS | Szelemenes tető |
| 307 | AC-SZEL | Középszelemen elhelyezése | fm | 0.02 | 0.34 | 0.36 | FA-SZEL, KAPOCS-ACS | Ha a fesztáv középszelement kér |
| 308 | AC-FOGO | Fogópár készítése | fm | 0 | 0.22 | 0.22 | FA-FOGO, KAPOCS-ACS | Fogópáros fedélszék |
| 309 | AC-KOTO | Kötőgerenda elhelyezése | fm | 0.03 | 0.30 | 0.33 | FA-KOTO, KAPOCS-ACS | Üres fedélszék, kötőgerendás ház |
| 310 | AC-SZEK | Székoszlop elhelyezése | db | 0.02 | 0.85 | 0.87 | FA-SZEK, KAPOCS-ACS | Székes fedélszék |
| 311 | AC-VALTO | Váltógerenda tetőkiálláshoz | fm | 0 | 0.45 | 0.45 | FA-VALTO, KAPOCS-ACS | Tetőablak, kémény, kibúvó mellett |

Tartalmazza: szabás, kötés, ideiglenes merevítés, rögzítés.  
Nem tartalmazza: a kőműves koszorút (`KM-KOSZ-*`), a héjazatot, a fóliát.  
Szaruzat anyag m²-enként: `FA-SZARU` 1,20 fm (kb. 90 cm tengelytáv, szakmai átlag). A kiviteli kiosztás felülírja.  
`ora_indoklas` minta szaruzatra: „Szakmai becslés: családi ház szaruzata kb. 0,50–0,55 szakmunkásóra/m², segéddel. Nem Ft/m².”

#### 4.1.4 Tetősík rétegrend

A fólia itt van, nem a Tetőfedésen. Teljes deszkázat vagy OSB csak ha a kiírás vagy a fémhéjazat kéri; cseréptetőn az alap a lécezés deszkázat nélkül.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 312 | AC-FOLIA | Páraáteresztő tetőfólia terítése | m2 | 0 | 0.06 | 0.06 | FOL-PARA, FOL-SZALAG | **Minden korszerű magastető** |
| 313 | AC-PARA | Párazáró fólia belső oldalon | m2 | 0 | 0.07 | 0.07 | FOL-PARAZARO, FOL-SZALAG | Tetőtér-beépítés |
| 314 | AC-ELLEN | Ellenléc / viharléc szerelése | m2 | 0 | 0.08 | 0.08 | FA-ELLEN, SZEG-ACS | Fólia fölött, minden lécezett tető |
| 315 | AC-LEC | Tetőléc szerelése | m2 | 0 | 0.12 | 0.12 | FA-LEC, SZEG-ACS | Cserépfedés alá |
| 316 | AC-DESZKA | Teljes deszkázat | m2 | 0 | 0.18 | 0.18 | FA-DESZKA, SZEG-ACS | Ha a kiírás deszkázatot kér |
| 317 | AC-OSB | Tetősík OSB borítása | m2 | 0 | 0.16 | 0.16 | FA-OSB, CSAVAR-ACS | Fémhéjazat vagy kiírás szerint |

Tartalmazza (312): terítés, átlapolás, ragasztás, ellenléc alatti rögzítés. Anyag: `FOL-PARA` 1,15 m², `FOL-SZALAG` 0,40 fm.  
Tartalmazza (315): kiosztás a cseréptípus léctávolsága szerint. Anyag: `FA-LEC` 3,40 fm/m² (kb. 33 cm átlag).  
Nem tartalmazza: a cserepet, a gerincszalagot, a bádogozást.  
Egy tetősíkon deszka **vagy** OSB, nem mindkettő, hacsak a kiírás két réteget kér.

#### 4.1.5 Hőszigetelés

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 318 | AC-HOSZ-KOZ | Szarufák közötti hőszigetelés, kőzetgyapot | m2 | 0 | 0.14 | 0.14 | HOSZ-KOZ | **Tetőtér alapértelmezett szigetelése** |
| 319 | AC-HOSZ-UV | Szarufák közötti hőszigetelés, üveggyapot | m2 | 0 | 0.13 | 0.13 | HOSZ-UV | Ha a kiírás üveggyapotot kér |

Tartalmazza: szabás, szarufaközbe helyezés, ideiglenes tartás.  
Nem tartalmazza: a párazárót (`AC-PARA`), a belső burkolatot (gipszkarton), a homlokzati rendszert, a födém szigetelését.  
Egy tetősíkon egy szigetelőanyag. Vastagság alap: 15 cm kőzetgyapot; a kiírás felülírja. Anyag 1,05 m²/m².

#### 4.1.6 Orom, eresz és kiállások

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 320 | AC-OROM | Oromfal és fedélszék kapcsolata | fm | 0 | 0.28 | 0.28 | FA-SZARU, KAPOCS-ACS | Oromfalas ház |
| 321 | AC-ABLAK-KER | Tetőablak ácskerete, kiváltás | db | 0 | 1.80 | 1.80 | FA-VALTO, FA-SZARU | Tetőtéri ablak körül; nem a nyílászáró termék |
| 322 | AC-KEM-KER | Kémény körüli ácskeret | db | 0 | 1.40 | 1.40 | FA-VALTO | Kéményáttörés; nem a kémény falazása |
| 323 | AC-KIBUV-KER | Tetőkibúvó ácskerete | db | 0 | 1.10 | 1.10 | FA-VALTO | Ha a kibúvó keretet kér |
| 324 | AC-ERESZ | Ereszdeszka felszerelése | fm | 0 | 0.18 | 0.18 | FA-ERESZ, SZEG-ACS | Ha az ács adja az ereszdeszkát |
| 325 | AC-HOMLOK | Homlokdeszka felszerelése | fm | 0 | 0.20 | 0.20 | FA-HOMLOK, SZEG-ACS | Ereszcsatorna fogadásához |

Tartalmazza (321): szarufa kiváltása, keret a nyílászáró tokjához.  
Nem tartalmazza: a tetőtéri ablakot (`NY-TET-*`), a belső kibélelést, a tetőablak körüli bádogot (`BA-TETABLAK`).  
Nem tartalmazza (322): a falazott vagy rendszerkéményt (`KM-KEM-*`), a kéményszegést (`BA-KEMENY`).  
A homlokdeszka az ácsé, ha faszerkezet; a bádogozott homlokszegély a `BA-OROM` vagy a csatornakampó fogadása.

**Ács tételszám: 25 norma** (301–325).

### 4.2 Tetőfedés — munkanemek

A fa munkanemei név szerint: Betoncserép, Felvonulás és előkészítés, Fém héjazat, Gerinc, élgerinc, vápa, szegély, Kerámia cserép, Tető kiegészítők.

Azonosítók: norma 401-től, anyag 401-től.

#### 4.2.1 Felvonulás és előkészítés

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 401 | TF-FEL-SZALL | Tetőfedő felvonulás, cserép helyszínre hordása | tétel | 0.50 | 2.50 | 3.00 | nem | Minden tetőfedés elején |

Kizárás: ács felvonulás (`AC-FEL-*`), kőműves állvány. Ha az ács állványa áll, a tetőfedő nem veszi fel újra az `AC-FEL-ALLV` tételt, hacsak a kiírás külön állványt kér.

#### 4.2.2 Betoncserép

Alapértelmezett héjazat. Egy házon egy sáv.

Közös anyag m²-enként: a sávnak megfelelő alapcserép a gyártói db/m² szerint, viharkapocs a hajlás szerint. Az alap ház 10 db/m² átlag; a Terrán Danubia oldala 9,80–10,42 db/m²-t ír.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 402 | TF-BET-ALAP | Betoncserép fedés, alap | m2 | 0.02 | 0.38 | 0.40 | CSER-BET-ALAP, VIHARKAPOCS | Alap betoncserép |
| 403 | TF-BET-KOZ | Betoncserép fedés, közép | m2 | 0.02 | 0.40 | 0.42 | CSER-BET-KOZ, VIHARKAPOCS | **Alapértelmezett új ház** |
| 404 | TF-BET-PRE | Betoncserép fedés, prémium | m2 | 0.02 | 0.44 | 0.46 | CSER-BET-PRE, VIHARKAPOCS | Prémium betoncserép |

Tartalmazza: felrakás, vágás az eresznél és a vápánál, rögzítés.  
Nem tartalmazza: a fóliát és a lécet (`AC-*`), a gerincet (`TF-GERINC`), a szegélycserepet (`TF-SZEGELY`), a bádogozást.  
`ora_indoklas` minta: „Szakmai becslés: közép betoncserép rakása kb. 0,40 szakmunkásóra/m², segéddel. Nem Ft/m².”

#### 4.2.3 Kerámia cserép

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 405 | TF-KER-ALAP | Kerámia cserép fedés, alap, hornyolt | m2 | 0.02 | 0.42 | 0.44 | CSER-KER-ALAP, VIHARKAPOCS | Alap kerámia |
| 406 | TF-KER-KOZ | Kerámia cserép fedés, közép, hornyolt | m2 | 0.02 | 0.45 | 0.47 | CSER-KER-KOZ, VIHARKAPOCS | Tipikus kerámia ház |
| 407 | TF-KER-PRE | Kerámia cserép fedés, prémium | m2 | 0.02 | 0.50 | 0.52 | CSER-KER-PRE, VIHARKAPOCS | Engób / mázas |
| 408 | TF-KER-SIK | Sík / hódfarkú kerámia fedés | m2 | 0.02 | 0.70 | 0.72 | CSER-KER-SIK, VIHARKAPOCS | Hagyományos kettős vagy koronafedés |

Tartalmazza / kizár: mint a betoncserép. A sík cserép lassabb a nagyobb darabszám miatt (Tondach Pilis Max 17,9 db/m²).  
Anyag közép hornyoltnál: 9,2 db/m² a Tondach Twiston 9 / Contiton 9 / Renoton 9 árjegyzék szerint.

#### 4.2.4 Fém héjazat

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 409 | TF-FEM | Fémcserép fedés | m2 | 0.02 | 0.32 | 0.34 | CSER-FEM, CSAVAR-FEM | Ha a kiírás fémcserepet kér |
| 410 | TF-TRAP | Trapézlemez fedés | m2 | 0.02 | 0.28 | 0.30 | LEM-TRAP, CSAVAR-FEM | Melléképület, alacsony hajlás |

Fémhéjazat alatt gyakran OSB vagy deszka kell (`AC-OSB` / `AC-DESZKA`). A fólia továbbra is ács. A fém saját gerince külön fm, a `TF-GERINC` tétel megjegyzésében fém gerincelem, ha a kiírás fém tetőt kér; külön fémgerinc-tétel nincs, hogy a fa ne duplázzon. Ha a megvalósításkor a cserégerinc anyag nem illik a fémhez, a `TF-GERINC` megjegyzése két anyagot enged, a mennyiség fm.

#### 4.2.5 Gerinc, élgerinc, vápa, szegély

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 411 | TF-GERINC | Taréjgerinc készítése kúpcseréppel | fm | 0 | 0.35 | 0.35 | KUP, KEZDO-KUP, GERINC-SZAL, KUP-ROGZ | Minden cseréptető taréja |
| 412 | TF-ELGERINC | Élgerinc készítése | fm | 0 | 0.40 | 0.40 | KUP, KEZDO-KUP, GERINC-SZAL, KUP-ROGZ | Kontyolt tető |
| 413 | TF-VAPA-CS | Vápa kialakítása cseréppel, vápaelem nélkül | fm | 0 | 0.45 | 0.45 | VAPA-TOMITO | Csak ha nincs bádog vápa |
| 414 | TF-SZEGELY | Szegélycserép / oromszegély cserép | fm | 0 | 0.28 | 0.28 | SZEGELY-CS | Oromszegély, ha nem bádog |

Tartalmazza (411): kúpcserép, kezdő kúp, gerincszalag, rögzítés. Anyag: `KUP` 2,7 db/fm (Terrán / Tondach átlag 2,5–3), `KEZDO-KUP` 0,05 db/fm, `GERINC-SZAL` 1,05 fm, `KUP-ROGZ` 2,7 db.  
A kúpcserép rögzítése a gerinctétel része, külön norma nincs.  
Egy vápán vagy cserépes vápa (`TF-VAPA-CS`), vagy bádog vápa (`BA-VAPA`). Alapértelmezett családi ház: **bádog vápa**.  
Egy ormon vagy szegélycserép, vagy bádog oromszegély (`BA-OROM`).

#### 4.2.6 Tető kiegészítők

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 415 | TF-HOFOGO | Fém hófogó elhelyezése | db | 0 | 0.08 | 0.08 | HOFOGO | Felületi hófogás |
| 416 | TF-RACCS | Hófogórács szerelése | fm | 0 | 0.22 | 0.22 | HOFOGO-RACS | Ha a kiírás rácsot kér |
| 417 | TF-KIBUVO | Tetőkibúvó beépítése | db | 0 | 1.20 | 1.20 | KIBUVO | Kijárás a tetőre; nem tetőtéri ablak |
| 418 | TF-SZELL | Szellőzőcserép elhelyezése | db | 0 | 0.25 | 0.25 | SZELL-CS | Tetőtér szellőzés |
| 419 | TF-ERESZSZELL | Ereszszellőző fésű / elem | fm | 0 | 0.10 | 0.10 | ERESZ-SZELL | Ereszbeszellőzés |
| 420 | TF-JARO | Járórács elhelyezése | db | 0 | 0.45 | 0.45 | JARO | Kémény megközelítése |
| 421 | TF-BIZT | Tetőbiztonsági kampó | db | 0 | 0.40 | 0.40 | BIZT-KAMPO | Ha a kiírás kéri |
| 422 | TF-ATTOR | Héjazat igazítása áttörés körül | fm | 0 | 0.30 | 0.30 | nem | Kémény vagy tetőablak körüli cserépvágás |

Tartalmazza (417): a kibúvó termék és beépítése. Nem tetőtéri ablak.  
Tartalmazza (422): csak a cserép igazítása. A keret ács, a bádog bádogos, a nyílászáró termék nyílászáró.  
Hófogó anyag: 1,4–2,5 db/m² a BMI lista szerint felületi hófogásnál; a tétel egysége db, a mennyiség a kiviteli darabszám.

**Tetőfedés tételszám: 22 norma** (401–422).

### 4.3 Bádogozás — munkanemek

A fa munkanemei név szerint: Ereszcsatorna és lefolyó, Felvonulás és előkészítés, Kémény és tetőablak, Párkány és falszegély, Vápa, attika, oromszegély.

Azonosítók: norma 501-től, anyag 501-től.

Gyakorlati családi házas alap: színes 333/100 rendszer. A Tondach árjegyzék ezt a méretet viszi; a Lindab és más gyártó hasonló családi házas méret.

#### 4.3.1 Felvonulás és előkészítés

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 501 | BA-FEL-SZALL | Bádogos felvonulás, anyag helyszínre hordása | tétel | 0.30 | 1.70 | 2.00 | nem | Minden bádogmunka elején |

#### 4.3.2 Ereszcsatorna és lefolyó

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 502 | BA-ERESZ-SZIN | Függőeresz csatorna, színes | fm | 0 | 0.28 | 0.28 | CSAT-SZIN, KAMPO, VEGLEMEZ | **Alapértelmezett új ház** |
| 503 | BA-ERESZ-HORG | Függőeresz csatorna, horganyzott | fm | 0 | 0.30 | 0.30 | CSAT-HORG, KAMPO | Felújítás, olcsóbb kiírás |
| 504 | BA-LEFOLYO-SZIN | Lefolyócső, színes | fm | 0 | 0.22 | 0.22 | LEFOLY-SZIN, BILINCS | Színes rendszer |
| 505 | BA-LEFOLYO-HORG | Lefolyócső, horganyzott | fm | 0 | 0.24 | 0.24 | LEFOLY-HORG, BILINCS | Horganyzott rendszer |
| 506 | BA-SZOGLET | Csatornaszeglet | db | 0 | 0.35 | 0.35 | SZOGL | Külső vagy belső sarok |
| 507 | BA-BETORK | Betorkolló csonk | db | 0 | 0.30 | 0.30 | BETORK | Lefolyó indítása |

Tartalmazza (502): csatorna, kampó kb. 1,5 db/fm, véglemez a végeken átlagolva 0,08 db/fm, lejtés, toldás.  
Nem tartalmazza: a homlokdeszkát (`AC-HOMLOK`), a térburkolati bekötést, a csapadékvíz telken belüli elvezetését ha mélyépítés.  
Egy házon színes **vagy** horganyzott rendszer.

#### 4.3.3 Párkány és falszegély

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 508 | BA-PARKANY | Párkánybádog | fm | 0 | 0.32 | 0.32 | PARKANY-BADOG | Párkány, attika alatti párkány |
| 509 | BA-FAL | Falszegély | fm | 0 | 0.30 | 0.30 | FAL-SZEG | Tető–fal csatlakozás |
| 510 | BA-CSEPPEM | Eresz cseppentőlemez | fm | 0 | 0.12 | 0.12 | CSEPP-LEM | Fólia kivezetése az ereszcsatornába |

A kőműves `KM-PARKANY` a kő / falazott könyöklő. A `BA-PARKANY` a bádogozott párkány. Egy párkányon egy anyag.

#### 4.3.4 Kémény és tetőablak

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 511 | BA-KEMENY | Kéményszegés, kémény körüli bádog | db | 0 | 2.40 | 2.40 | KEM-BADOG, FAL-SZEG | Kéményáttörés a héjazaton |
| 512 | BA-TETABLAK | Tetőablak körüli bádog / burkolókeret | db | 0 | 1.60 | 1.60 | TET-BADOG | Ha a nyílászáró kör nem tartalmazza a teljes külső bádogot |

Tartalmazza (511): kémény körüli bádog, hátszegély, oldalszegély.  
Nem tartalmazza: a kémény falazását vagy rendszerkéményét (`KM-KEM-*`), az ácskeretet (`AC-KEM-KER`).  
Tartalmazza (512): a tetőablak körüli kiegészítő bádogot, ha a `NY-TET-*` tétel külső vízzárása nem fedi a teljes burkolókeretet. Ha a nyílászáró tétel már tartalmazza a külső vízzárást, a `BA-TETABLAK` csak a kiírás szerinti többlet. A tetőtéri ablak termékét nem duplázza.

#### 4.3.5 Vápa, attika, oromszegély

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 513 | BA-VAPA | Vápa bádog | fm | 0 | 0.38 | 0.38 | VAPA-BADOG | **Alapértelmezett vápa** |
| 514 | BA-ATTIKA | Attikafal bádogozása | fm | 0 | 0.42 | 0.42 | ATTIKA-BADOG | Attikás vagy lapostetős csatlakozás |
| 515 | BA-OROM | Oromszegély bádog | fm | 0 | 0.28 | 0.28 | OROM-BADOG | Ha nem szegélycserép |

Egy vápán `BA-VAPA` vagy `TF-VAPA-CS`. Egy ormon `BA-OROM` vagy `TF-SZEGELY`.

**Bádogozás tételszám: 15 norma** (501–515).

**Három szakág összesen: 62 norma** (25 + 22 + 15).

---

## 5. Javasolt független anyaglista

Ár nincs a listában. Egység a kereskedelmi / kalkulációs egység. `szakag` a saját szakág. Gyártó üres, kivéve ha a 6. fejezet azonosított terméket jelöl. Cikkszám a lenti belső kód. Árazatlan megjegyzés: nincs azonosított nettó egységár, vagy a forrás ajánlatkérés.

### 5.1 Ács anyagok (301–324)

| Id | Cikkszám | Név | Kategória | Egység |
|---|---|---|---|---|
| 301 | FA-SZARU | Fenyő szarufa | Faanyag | fm |
| 302 | FA-TALPSZ | Fenyő talpszelemen | Faanyag | fm |
| 303 | FA-TAREJ | Fenyő taréjszelemen | Faanyag | fm |
| 304 | FA-SZEL | Fenyő középszelemen | Faanyag | fm |
| 305 | FA-FOGO | Fenyő fogópár | Faanyag | fm |
| 306 | FA-KOTO | Fenyő kötőgerenda | Faanyag | fm |
| 307 | FA-SZEK | Fenyő székoszlop | Faanyag | fm |
| 308 | FA-VALTO | Fenyő váltógerenda | Faanyag | fm |
| 309 | FA-LEC | Tetőléc 30×50 mm | Faanyag | fm |
| 310 | FA-ELLEN | Ellenléc | Faanyag | fm |
| 311 | FA-DESZKA | Tetődeszka | Faanyag | m2 |
| 312 | FA-OSB | OSB-3 lap tetősíkra | Faanyag | m2 |
| 313 | FA-ERESZ | Ereszdeszka | Faanyag | fm |
| 314 | FA-HOMLOK | Homlokdeszka | Faanyag | fm |
| 315 | VED-FA | Faanyagvédő szer | Faanyagvédelem | liter |
| 316 | FOL-PARA | Páraáteresztő tetőfólia | Fólia | m2 |
| 317 | FOL-PARAZARO | Párazáró fólia | Fólia | m2 |
| 318 | FOL-SZALAG | Fóliaragasztó szalag | Fólia | fm |
| 319 | HOSZ-KOZ | Kőzetgyapot szarufák közé | Hőszigetelés | m2 |
| 320 | HOSZ-UV | Üveggyapot szarufák közé | Hőszigetelés | m2 |
| 321 | SZEG-ACS | Ácsszeg | Rögzítés | db |
| 322 | CSAVAR-ACS | Facsavar OSB-hez | Rögzítés | db |
| 323 | KAPOCS-ACS | Ácskapocs / szeglemez | Rögzítés | db |
| 324 | RAG-PARA | Párazáró ragasztó | Fólia | doboz |

**Ács anyagszám: 24.**

### 5.2 Tetőfedés anyagok (401–424)

| Id | Cikkszám | Név | Kategória | Egység |
|---|---|---|---|---|
| 401 | CSER-BET-ALAP | Betoncserép, alap | Betoncserép | db |
| 402 | CSER-BET-KOZ | Betoncserép, közép | Betoncserép | db |
| 403 | CSER-BET-PRE | Betoncserép, prémium | Betoncserép | db |
| 404 | CSER-KER-ALAP | Kerámia cserép, alap, hornyolt | Kerámia cserép | db |
| 405 | CSER-KER-KOZ | Kerámia cserép, közép, hornyolt | Kerámia cserép | db |
| 406 | CSER-KER-PRE | Kerámia cserép, prémium | Kerámia cserép | db |
| 407 | CSER-KER-SIK | Sík / hódfarkú kerámia cserép | Kerámia cserép | db |
| 408 | CSER-FEM | Fémcserép | Fém héjazat | m2 |
| 409 | LEM-TRAP | Trapézlemez | Fém héjazat | m2 |
| 410 | KUP | Kúpcserép | Gerinc | db |
| 411 | SZEGELY-CS | Szegélycserép | Szegély | db |
| 412 | SZELL-CS | Szellőzőcserép | Szellőzés | db |
| 413 | HOFOGO | Fém hófogó | Hófogás | db |
| 414 | HOFOGO-RACS | Hófogórács | Hófogás | fm |
| 415 | KIBUVO | Tetőkibúvó | Kibúvó | db |
| 416 | ERESZ-SZELL | Ereszszellőző elem | Szellőzés | fm |
| 417 | GERINC-SZAL | Gerincszalag | Gerinc | fm |
| 418 | KUP-ROGZ | Kúpcseréprögzítő | Gerinc | db |
| 419 | VIHARKAPOCS | Viharkapocs | Rögzítés | db |
| 420 | JARO | Járórács | Tetőbiztonság | db |
| 421 | BIZT-KAMPO | Tetőbiztonsági kampó | Tetőbiztonság | db |
| 422 | VAPA-TOMITO | Vápatömítő | Vápa | fm |
| 423 | CSAVAR-FEM | Fémlemez csavar | Rögzítés | db |
| 424 | KEZDO-KUP | Kezdő kúpcserép | Gerinc | db |

**Tetőfedés anyagszám: 24.**

A gerinc tétel anyaga: `KUP` 2,7 db/fm, `GERINC-SZAL` 1,05 fm, `KUP-ROGZ` 2,7 db. A `KEZDO-KUP` külön anyag: a gerinc fm sor 0,05 db/fm kezdőt visz, családi házas átlag. A SQL-írásakor a gerincsor ezt a négy anyagot kapja.

### 5.3 Bádogozás anyagok (501–518)

| Id | Cikkszám | Név | Kategória | Egység |
|---|---|---|---|---|
| 501 | CSAT-SZIN | Függőeresz csatorna, színes | Ereszcsatorna | fm |
| 502 | CSAT-HORG | Függőeresz csatorna, horganyzott | Ereszcsatorna | fm |
| 503 | LEFOLY-SZIN | Lefolyócső, színes | Lefolyó | fm |
| 504 | LEFOLY-HORG | Lefolyócső, horganyzott | Lefolyó | fm |
| 505 | KAMPO | Csatornakampó | Ereszcsatorna | db |
| 506 | SZOGL | Csatornaszeglet | Ereszcsatorna | db |
| 507 | BETORK | Betorkolló csonk | Ereszcsatorna | db |
| 508 | BILINCS | Lefolyóbilincs | Lefolyó | db |
| 509 | VEGLEMEZ | Csatorna véglemez | Ereszcsatorna | db |
| 510 | PARKANY-BADOG | Párkánybádog | Szegély | fm |
| 511 | FAL-SZEG | Falszegély bádog | Szegély | fm |
| 512 | KEM-BADOG | Kéményszegés bádog | Kémény | db |
| 513 | TET-BADOG | Tetőablak burkolókeret / bádog | Tetőablak | db |
| 514 | VAPA-BADOG | Vápabádog | Vápa | fm |
| 515 | ATTIKA-BADOG | Attikabádog | Attika | fm |
| 516 | OROM-BADOG | Oromszegély bádog | Szegély | fm |
| 517 | CSEPP-LEM | Eresz cseppentőlemez | Eresz | fm |
| 518 | TABLA-LEM | Színes táblalemez egyedi szegélyhez | Lemez | m2 |

**Bádogozás anyagszám: 18.**

**Három szakág összesen: 66 anyag** (24 + 24 + 18).

A raktári `termekek` sorok nem forrásai ennek a törzsnek. A nyílászáró `TET-*` és a kőműves `KEM-REND` nem tetőanyag.

---

## 6. Internetes árazás — 2027-01-02-én újraellenőrzött források

**A katalógus-SQL mind a 66 anyagot árazatlanul tölti.** Az ár külön fájlba került, a kőműves és a nyílászáró mintájára, csak ha a forrás élt, a nettó jelleg olvasható volt, és az egység egyezett vagy a lapon lévő kiszerelésből pontosan átváltható volt.

A lekérés napja: **2027-01-02**. Az alábbi, betöltött árak a `szakagi_acs_arak.sql`, `szakagi_tetofedes_arak.sql`, `szakagi_badogozas_arak.sql` fájlokban vannak. Ahol a lap csak bruttót ír, vagy a nettó jelleg hiányzik, árazatlan maradt. Kitalált ár nincs. Fólia és párazáró: egy forrás, Bodrogi, mert a termékoldal nettót és bruttót is kiír. Kúp és szegély: Terrán Bodrogi, mert az alap ház betoncserép. HOSZ-UV árazatlan: a Bodrogi lap 10 cm-t ír, a kiírás 15 cm. FA-SZEK 12×12 nem alap szelvény. FA-DESZKA m² ára hézagos deszkázatnál nem pontos.

### 6.1 Tervezéskor letöltött, használhatónak látszó források

**Gyártói nettó árjegyzék — Tondach / Wienerberger**  
URL: `https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf`  
A PDF 1. oldala: „Árjegyzék, Érvényes: 2026. december 7-től”. A 6. oldal: „Az árjegyzékben található árak ÁFÁ-t nem tartalmazó (nettó) árak”. Lekérés: 2027-01-02.

| Anyag | Azonosított termék | Nettó a lapon | Egység | Átváltás |
|---|---|---|---|---|
| CSER-KER-KOZ | Twiston 9 Natur téglavörös alapcserép | 735 Ft | db | nincs; 9,2 db/m² a norma anyagsora |
| CSER-KER-ALAP | Contiton 9 Natur téglavörös | 735 Ft | db | nincs |
| CSER-KER-PRE | Twiston 9 FusionProtect barna | 908 Ft | db | nincs |
| CSER-KER-SIK | Pilis Max ívesvágású Natur | 536 Ft | db | nincs; 17,9 db/m² |
| KUP | Hornyolt XXL gerinccserép gerincrögzítővel, Natur | 4 479 Ft | db | nincs |
| SZEGELY-CS | Twiston 9 szegőcserép bal, Natur | 4 357 Ft | db | nincs |
| SZELL-CS | Twiston 9 szellőzőcserép, Natur | 4 373 Ft | db | nincs |
| HOFOGO | Fém hófogó Twiston 9, piros | 644 Ft | db | nincs |
| KIBUVO | FINESTRA Professional 450×550 mm, piros | 45 072 Ft | db | nincs |
| VIHARKAPOCS | Univerzális viharkapocs sajtolt cseréphez 30×50 | 141 Ft | db | nincs |
| KUP-ROGZ | Gerinccseréprögzítő kapocs | 149 Ft | db | nincs |
| GERINC-SZAL | Alumínium ECO Plus gerincszalag 280 mm × 5 fm | 15 450 Ft | tekercs | 15 450 / 5 = 3 090 Ft/fm |
| ERESZ-SZELL | Fésűs eresz szellőzőelem, 1 fm | 667 Ft | fm | nincs |
| FOL-PARA | FOL N páraáteresztő, 75 m² tekercs | 54 597 Ft | tekercs | 54 597 / 75 = 727,96 Ft/m² |
| FOL-PARAZARO | VAPOUR STOP REFLEX, 75 m² | 55 919 Ft | tekercs | 55 919 / 75 = 745,586667 Ft/m² |
| CSAT-SZIN | Ereszcsatorna 333, 4 m, színes | 10 472 Ft | db | 10 472 / 4 = 2 618 Ft/fm |
| LEFOLY-SZIN | Lefolyócső d100, 3 m | 9 355 Ft | db | 9 355 / 3 = 3 118,333333 Ft/fm |
| KAMPO | Ereszkampó 333 L 30 cm | 1 323 Ft | db | nincs |
| SZOGL | Szeglet külső 333 90° | 7 693 Ft | db | nincs |
| BETORK | Tölcséres betorkolló 333 d100 | 3 045 Ft | db | nincs |
| BILINCS | Lefolyócső bilincs d100 | 1 415 Ft | db | nincs |
| VEGLEMEZ | Véglemez gumis 333 | 1 782 Ft | db | nincs |
| CSEPP-LEM | Eresz cseppentőlemez 150 mm × 2 m | 4 919 Ft | db | 4 919 / 2 = 2 459,50 Ft/fm |
| VAPA-BADOG | Fém vápaelem 0,6×500 mm × 2 fm | 17 582 Ft | db | 17 582 / 2 = 8 791 Ft/fm |
| FAL-SZEG | Koraflex alumínium kémény/falcsatlakozó 280 mm × 5 fm | 18 835 Ft | tekercs | 18 835 / 5 = 3 767 Ft/fm |
| TABLA-LEM | Táblalemez 1×2 m | 13 356 Ft | db | 13 356 / 2 = 6 678 Ft/m² |
| JARO | Univerzális járórács 400×250, fejhornyos | 28 548 Ft | db | nincs |
| BIZT-KAMPO | Biztosító kampó TSDH | 33 116 Ft | db | nincs |
| HOFOGO-RACS | Univerzális hófogórács garnitúra 3000×200 | 36 981 Ft | db | 36 981 / 3 = 12 327 Ft/fm |
| VAPA-TOMITO | Vápatömítő 60 mm × 1 fm | 405 Ft | fm | nincs |

A FOL N az Ács `FOL-PARA` anyagához tartozik, nem a Tetőfedéshez. A Tondach lista a saját rendszerét árazza; a közép kerámia sáv azonosított mintája a Twiston 9 Natur.

**Kereskedői nettó + bruttó — Újház Bodrogi**  
A termékoldal kiírja a „Nettó ár” és a „Bruttó ár” sort. Lekérés: 2027-01-02. Az oldal dátumot nem közölt.

| Anyag | URL | Nettó | Bruttó | Egység | Átváltás |
|---|---|---|---|---|---|
| CSER-BET-KOZ | `https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543371-terran-danubia-alapcserep-colorsystem-tegla` | 343 Ft | 435 Ft | db | nincs; 9,80–10,42 db/m² |
| CSER-BET-KOZ (színváltozat) | `https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543395-terran-danubia-alapcserep-colorsystem-barna` | 343 Ft | 435 Ft | db | ugyanaz a sáv |
| KUP (Terrán) | `https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543375-terran-danubia-kupcserep-colorsystem-tegla` | 2 779 Ft | 3 529 Ft | db | nincs |
| SZEGELY-CS (Terrán) | `https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543374-terran-danubia-szegelycserep-bal-colorsystem-tegla` | 2 716 Ft | 3 449 Ft | db | nincs |
| CSER-BET-PRE jelölt | `https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-263088-bramac-romai-merito-plus-alapcserep-barna` | 472 Ft | 599 Ft | db | 10 db/tető m² a lapon |
| FA-LEC | `https://ujhazbodrogi.hu/epitoanyag/faaruk/epuletfak/bb-020311-fenyo-fureszaru-bramac-tetolec-csereplec-30x50mm-4-fm` | 1 023 Ft | 1 299 Ft | db = 4 fm | 1 023 / 4 = 255,75 Ft/fm |
| FA-OSB | `https://ujhazbodrogi.hu/epitoanyag/faaruk/osb-lapok/uh-528176-falco-osb-3-lap-egyenes-el-2500x1250x18-mm` | 8 504 Ft | 10 800 Ft | tábla | 2,50 × 1,25 = 3,125 m²; 8 504 / 3,125 = 2 721,28 Ft/m² |
| FOL-PARA (kereskedői) | `https://ujhazbodrogi.hu/epitoanyag/foliak-szovetek/foliak-filcek/uh-749940-bb-strotex-v-paraatereszto-tetofolia--135-gm2--15-x-50-m` | 338 Ft | 429 Ft | m² | nincs |
| FOL-PARAZARO (kereskedői) | `https://ujhazbodrogi.hu/epitoanyag/foliak-szovetek/foliak-filcek/uh-001520-bb-reflex-hotukros-parazaro-folia-120-cm-50-m2tekercs` | 8 339 Ft | 10 590 Ft | tekercs 50 m² | 8 339 / 50 = 166,78 Ft/m² |
| HOSZ-KOZ | `https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/kozetgyapotok/uh-702981-rockwool-multirock-super-kozetgyapot-lemez-100x61x15-cm-305-m2cs` | 10 543 Ft | 13 390 Ft | csomag 3,05 m² | 10 543 / 3,05 = 3 456,721311 Ft/m² |
| HOSZ-UV | `https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/uveggyapotok/uh-594787-isover-integra-zkf-1-035-uveggyapot-filc-560x120x10-cm-672-m2cs` | 16 291 Ft | 20 690 Ft | csomag 6,72 m² | 16 291 / 6,72 = 2 424,255952 Ft/m²; a lap 10 cm vastagságot ír, a 15 cm-es kiírás más termék |
| FA-SZEK jelölt | `https://ujhazbodrogi.hu/epitoanyag/faaruk/epuletfak/bb-020356-fenyo-fureszaru-gerenda-12x12-4m` | 8 654 Ft | 10 990 Ft | db = 4 m | 8 654 / 4 = 2 163,50 Ft/fm; csak ha a terv 12×12 székoszlopot enged |
| FA-DESZKA jelölt | `https://ujhazbodrogi.hu/epitoanyag/faaruk/epuletfak/bb-020327-fenyo-fureszaru-deszka-25x15-4m` | 2 243 Ft | 2 849 Ft | db = 4 m, 2,5×15 cm | fm ár 2 243 / 4 = 560,75 Ft/fm; m²-hez a deszkaszélesség kell: 0,15 m × 4 m = 0,60 m², 2 243 / 0,60 = 3 738,333333 Ft/m² hézag nélkül. A hézagos deszkázatnál ez nem pontos fedési m²; a megvalósításkor vagy fm anyagegység, vagy árazatlan |

A betoncserép közép sávhoz a Terrán Danubia ColorSystem a tervezett minta. A Bramac Római Merito Plus a prémium betoncserép jelöltje, mert a Bodrogi nettó db ára magasabb; a sávba sorolás a megvalósításkor a kiírás és a felület alapján dől el, kitalált sávár nélkül.

A párazáró két forrása eltér (gyártói 745,59 Ft/m² vs kereskedői 166,78 Ft/m²). A megvalósítás **egy** forrást választ: vagy a Tondach VAPOUR STOP, vagy a Bodrogi BB Reflex. Kevert átlag tilos. Ajánlás: a kereskedői Bodrogi sor, mert a termékoldal nettót és bruttót is kiír, és a 2027-01-02-i lekérés frissebb, mint egy árjegyzék „visszavonásig” mondata; a választást az ár-SQL megjegyzése kimondja.

A fólia két forrása: Tondach FOL N 727,96 Ft/m² és Bodrogi Strotex V 338 Ft/m². Ugyanígy egy forrás. Ajánlás: Bodrogi Strotex V, mert a lap m² nettót ír.

### 6.2 Régebbi gyártói lista — csak újraellenőrzés után

BMI Bramac kerámia árkatalógus 2025:  
`https://dxb-hungary.payloadcms.app/api/document/file/BMI_Bramac_Keramia_arjegyzek_2025_WEBre_OK.pdf`  
A PDF 8. oldala: „2025/04”. A 6. oldal „Egységár nettó/bruttó” párokat ír. Rubin 9V natúrvörös alapcserép nettó 826,77 Ft/db, bruttó 1 050 Ft. Lekérés: 2027-01-02. **2025. áprilisi lista, 2027 januárjában nem friss.** A megvalósításkor újra le kell tölteni a BMI aktuális árjegyzékét. Addig a kerámia közép sáv tervezett forrása a Tondach 2026. december 7-től érvényes listája, nem ez a 2025-ös PDF.

### 6.3 Anyagonkénti keresési terv, ha a fenti forrás a megvalósításkor hiányzik

| Anyag | Tervezett keresés | Ha nincs nettó egység |
|---|---|---|
| FA-SZARU, FA-TALPSZ, FA-TAREJ, FA-SZEL, FA-FOGO, FA-KOTO, FA-VALTO | Tüzép épületfa, a tartószerkezeti keresztmetszet (pl. 7,5×15, 15×15). Bodrogi épületfa listáján 2027-01-02-én 10×10 és 12×12 gerenda látszott, 15 cm magas szarufa nem | árazatlan |
| FA-ELLEN | 5×5 vagy 3×5 ellenléc, fm vagy szálhossz | árazatlan, amíg a szál hossza és a nettó megvan |
| FA-ERESZ, FA-HOMLOK | Gyalult vagy fűrészelt deszka, a kiírás keresztmetszete | árazatlan |
| VED-FA | Faanyagvédő kanna, liter vagy doboz, nettó | árazatlan; a Bodrogi lazúrlista bútorápolót mutatott, nem szerkezeti védőszert |
| FOL-SZALAG, RAG-PARA | Tekercs fm a lapon | árazatlan, ha csak tekercsár van hossz nélkül |
| SZEG-ACS, CSAVAR-ACS, KAPOCS-ACS | Doboz db-számmal | árazatlan, ha a doboz darabszáma hiányzik |
| CSER-BET-ALAP | Alapfelületű betoncserép db, nettó | árazatlan |
| CSER-FEM, LEM-TRAP | m² vagy tábla mérettel | árazatlan; a tervezéskor nem volt letöltött nettó fémcserép-lap |
| CSAT-HORG, LEFOLY-HORG | Horganyzott 333/100, fm vagy szálhossz | árazatlan; a Tondach lista színes rendszert áraz |
| PARKANY-BADOG, KEM-BADOG, TET-BADOG, ATTIKA-BADOG, OROM-BADOG | Gyári fm vagy db, vagy táblalemez m² + hajlítás munka a normában | ha csak táblalemez van, a szegély anyag a `TABLA-LEM` lehet, a norma megjegyzésével; kitalált fm ár tilos |
| KEZDO-KUP | Gyártói db nettó | árazatlan, vagy a gerinc megjegyzése |

### 6.4 Ami várhatóan árazatlan marad a megvalósításkor

- szerkezeti fenyő a tartószerkezeti keresztmetszetre (szarufa, szelemen, kötő, fogó, váltó), amíg a tüzép nem ír nettó fm árat a megfelelő szelvényre
- ellenléc, ereszdeszka, homlokdeszka, ha nincs azonosított szelvény
- faanyagvédő
- ácskapocs, szeg, facsavar, ha a doboz darabszáma hiányzik
- alap betoncserép, ha nincs külön alap termék nettó db árral
- fémcserép, trapézlemez
- horganyzott csatorna és lefolyó
- egyedi kémény-, attika-, orom- és tetőablak-bádog, ha nincs gyári db/fm
- tetőablak burkolókeret, mert típus- és méretfüggő; a nyílászáró kör árazása nem helyettesíti

Kézi ár a felhasználóé, és nyer.

---

## 7. Átfedés a meglévő szakágakkal

Ugyanarra a csomópontra a szakágak **más munkát** visznek. Tilos ugyanazt a munkát két kóddal felvenni.

| Meglévő kód | Meglévő munka | Tetőszakág, ami mellé kerülhet | Tilos összekeverni |
|---|---|---|---|
| NY-TET-ALAP / KOZ / PRE | Tetőtéri ablak beépítve, külső vízzárás a nyílászáró körében | AC-ABLAK-KER, TF-ATTOR, BA-TETABLAK ha a kiírás többlet bádogot kér | A tetőszakág nem visz tetőtéri ablak terméket |
| NY-HALO-TET | Tetőtéri háló | — | Nem tetőfedés |
| KM-KEM-FAL, KM-KEM-REND | Falazott vagy rendszerkémény | AC-KEM-KER, TF-ATTOR, BA-KEMENY | A bádog nem falaz kéményt |
| KM-KOSZ-* | Koszorú | AC-TALPSZ a kész koszorúra | A talpszelemen nem koszorú |
| KM-FEL-ALLV | Homlokzati állvány | AC-FEL-ALLV csak a tetősíkhoz | Két állvány csak akkor, ha mindkettő kell |
| KM-PARKANY | Kő / falazott könyöklő | BA-PARKANY ha bádogozott párkány | Egy párkányon egy anyag |
| KM-FAL-* oromfal | Falazott orom | AC-OROM a kapcsolat | Az oromfal falazása kőműves |
| GF-* | Földmunka | — | Nincs közös tétel |

Belső átfedés a három új szakág között:

| Csomópont | Egyik | Másik | Alapértelmezés |
|---|---|---|---|
| Fólia | AC-FOLIA | Tetőfedés nem visz fóliát | Ács |
| Lécezés | AC-LEC, AC-ELLEN | Tetőfedés a kész lécre rak | Ács |
| Vápa | TF-VAPA-CS | BA-VAPA | Bádog vápa |
| Orom | TF-SZEGELY | BA-OROM | Szegélycserép, ha a rendszer része; különben bádog |
| Állvány | AC-FEL-ALLV | TF / BA felvonulás | Egyszer, az ácsnál |
| Hőszigetelés | AC-HOSZ-* | Későbbi szigetelő szakág | Most Ács |

---

## 8. Megvalósítási lépések

A terv elfogadása után, a felhasználó főmappa-korrekciójával:

1. **Explorer (kész, ez a terv).** Belépési pontok: `SzakagiTarolo.biztosit` kapuk, `KalkulacioNormaFa`, `GipszSzamitas` szakági ág, nyílászáró SQL-minta.
2. **Katalóguskapu (kész).** Három konstans. Három `*KatalogusHaHianyzik`: csak ha annak a szakágnak nincs normája. A meglévő kapuk maradtak.
3. **SQL (kész).** Három katalógusfájl: 24+24+18 anyag, 25+22+15 norma, kapcsolatok, órák indoklással. Ár-SQL a 6. fejezet 2027-01-02-én élő, nettó forrásaira, külön fájlokban. Ami nem volt ellenőrizhető, árazatlan.
4. **UI igazítás (kész).** A fa és a tétel hozzáadása a főmappa **Ács-tetőfedés és bádogozás** alatt mutatja a három szakágot. `SzakagiAnyagPanel` szűrő: főmappa plusz a három címkézett szakág.
5. **Reviewer.** Raktárszétválasztás, meglévő szakágak érintetlensége, óra×óradíj, árazatlan láthatóság, m² Méret 1×2, nincs Java seed, nincs második árazómotor, `NY-TET-*` és `KM-KEM-*` nincs az új SQL-ben tételként.
6. **Lead.** `mvn clean package`; commit + push a `raktarrendszer` remote `master` ágára.

Érintett fájlok később:

- `src/main/resources/sql/szakagi_acs_katalogus.sql` (új)
- `src/main/resources/sql/szakagi_tetofedes_katalogus.sql` (új)
- `src/main/resources/sql/szakagi_badogozas_katalogus.sql` (új)
- `src/main/resources/sql/szakagi_acs_arak.sql` (új, csak ellenőrzött nettó forrás)
- `src/main/resources/sql/szakagi_tetofedes_arak.sql` (új, ugyanígy)
- `src/main/resources/sql/szakagi_badogozas_arak.sql` (új, ugyanígy)
- `src/main/java/MunkaKezeles/szakagi/SzakagiAzon.java`
- `src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java`
- `src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java`
- `src/test/java/MunkaKezeles/szakagi/SzakagiAcsKatalogusTest.java` (új)
- `src/test/java/MunkaKezeles/szakagi/SzakagiTetofedesKatalogusTest.java` (új)
- `src/test/java/MunkaKezeles/szakagi/SzakagiBadogozasKatalogusTest.java` (új)
- `src/test/java/MunkaKezeles/szakagi/SzakagiRaktarSzeparacioTest.java`
- a meglévő szakági tesztek fa-első-szint elvárása bővül; a 44 / 53 / 72 darabszám marad

Nem érintendő: `GipszSzamitas` képletek, haszon, kedvezmény, óradíj; `termekek`; meglévő katalógus-SQL tartalma; élő MySQL kézi írása (a kapu tölti induláskor); a folyamatban lévő norma-fa egységár-szerkesztés.

---

## 9. Tesztek és elfogadás (később)

**Automatikus**

- Mindhárom katalógus-SQL csak `szakagi_*` táblát ír; `termekek` / `eszkozok` / `termek_arak` / `gipsz_` nincs benne; `insert into szakagi_anyag_ar` nincs a katalógusfájlban.
- Meglévő három szakág mellett a három új betöltődik; második futás nem dupláz. Számok: Ács 25/24, Tetőfedés 22/24, Bádogozás 15/18.
- Azonosítók: Ács `id` 301–399, Tetőfedés 401–499, Bádogozás 501–599; nyílászáró `id < 301` a saját sávjában marad.
- A fa első szintjén megjelenik a főmappa **Ács-tetőfedés és bádogozás**; alatta Ács, Tetőfedés, Bádogozás. A meglévő szakágak első szintje változatlan.
- `TF-BET-KOZ` anyagsora független; a közép betoncserép ára a Bodrogi Terrán Danubia nettó db forrásból jön.
- Számítás: óra = mennyiség × óra/egység; munkadíj = óra × óradíj; helyiség 0 óradíj → ajánlati díj; gipszszorzók = 1.
- m² héjazat: Méret 1 × Méret 2. fm gerinc: Méret 1. db kibúvó: Méret 1, üresen 1.
- Árazatlan anyag: figyelmeztető szöveg tartalmazza az „árazatlan” szót; a fa csomópont árazatlan.
- Meglévő tesztek zöldek; `GF-*`, `KM-*`, `NY-*` sorok száma változatlan.
- Nincs Java lista, amely tetőanyagot vagy `TF-BET-KOZ` normát szúr be.
- Az új SQL nem tartalmazza a `NY-TET-KOZ`, `KM-KEM-REND` kódokat tételként.
- Ár-SQL, ha készül: csak `internetes=1`, URL, dátum, nettó; kézi árat nem ír felül.

**Kézi elfogadás**

- Normák: a főmappa **Ács-tetőfedés és bádogozás**, alatta a három szakág, tételre kattintva anyagnév + mennyiség.
- Tétel hozzáadása: ugyanaz a főmappa; tetősor a kalkulációba; árazatlan figyelmeztetés megjelenik; a tétel ettől még felvehető.
- Árazatlan anyag nem tűnik el; a fa piros a főmappán, ha bármely gyerek árazatlan.
- Nyílászáró tetőtéri ablak a Nyílászáró ágon marad.
- Kőműves kémény a Kőműves ágon marad.

---

## 10. Kockázatok és döntések (ajánlott alapértelmezés)

| Kérdés | Ajánlás |
|---|---|
| Szakágak | DB-ben három név: `Ács`, `Tetőfedés`, `Bádogozás`. A fán egy főmappa: `Ács-tetőfedés és bádogozás`. |
| Katalóguskapu | Szakáganként töltsön; a régi „üres törzs” kapu kihagyná |
| Azonosítók | 301 / 401 / 501 sáv; korábbi sávok érintetlenek |
| Alap ház | Betoncserép közép; kerámia közép ha a kiírás kéri; színes 333/100 bádog; fólia és lécezés az ácsnál |
| Fólia | Ács |
| Szarufaközi szigetelés | Ács, amíg nincs külön szigetelő szakág |
| Egység | Héjazat, fólia, léc, szigetelés: m². Gerinc, csatorna, szelemen: fm. Kibúvó, kéményszegés: db |
| m² nyíláslevonás | A tető sorra ne kerüljön gipszes nyílás |
| Segédóra | Nincs külön mező; a szakmunkásórában van, indoklással |
| Tetőablak | Termék: Nyílászáró. Keret: Ács. Többlet bádog: Bádogozás, ha kell |
| Kémény | Falazás: Kőműves. Keret: Ács. Szegés: Bádogozás |
| Vápa | Alap: bádog. Cserépes vápa csak ha nincs bádog |
| Réz | Nincs a katalógusban |
| Ár | Katalógus-SQL árazatlan. Internetes ár csak újraellenőrzött nettó forrás. Kitalált ár tilos |
| Párazáró / fólia két forrás | Egy forrás, megjegyzéssel; átlag tilos |
| 2025-ös BMI lista | Nem friss; újraellenőrzés kell |
| Egy óradíj | Szakági helyiség saját díjat kaphat; 0 → ajánlati díj |
| `kategoria` 80 karakter | A munkanemek beleférnek |
| Párhuzamos egységár-szerkesztés | A tetőimplementáció ne keveredjen azokkal a fájlokkal |

Kockázat: a norma–anyag kapcsolat rossz id-re mutat, ha a tető a nyílászáró 201-es sávját használná. A 301/401/501 sáv ezt elkerüli.  
Kockázat: m² nyíláslevonás, ha a felhasználó a héjazat sorra nyílást vesz fel.  
Kockázat: a szarufa fm/m² átlag (1,20) eltér a kiviteli kiosztástól; a megjegyzés szerint a tartószerkezeti terv felülírja.  
Kockázat: a gyártói m² listaár „minimális anyagszükséglettel” készül; a katalógus db anyagot visz, a norma szoroz.  
Kockázat: a fa névsor-rendezése a Felvonulást nem teszi első munkanemmé.  
Kockázat: a Bodrogi épületfa nem listáz 7,5×15 szarufát; a szerkezeti fa nagy része árazatlan maradhat.  
Kockázat: a 10 cm-es üveggyapot m² ára nem a 15 cm-es kiírás ára.

---

## 11. Hatókörön kívül

- Nyílászáró tetőtéri ablak termék és beépítése (`NY-TET-*`).
- Kőműves kémény, koszorú, oromfal falazása, kő párkány.
- Homlokzati hőszigetelő rendszer, födém / padlás szigetelése.
- Belső tetőtéri kibélelés, gipszkarton ferde sík, festés, lazúr a látszó fán ha festő kör.
- Lapostető teljes vízszigetelő rendszere; az attikabádog csak a csatlakozó szegély.
- Napelem tartószerkezet, villámvédelem, antenna teljes rendszere.
- Csapadékvíz telken belüli csatornája, szikkasztó.
- Réz és különleges fémlemez rendszerek.
- Raktári `termekek` / `eszkoz_termekek` / `termek_arak`.
- Java seed, második árazómotor, haszon/kedvezmény/óradíj képlet módosítása.
- Élő MySQL kézi feltöltése: a kapu tölti induláskor.
- Gyártói konfigurátor bekötése.
- A norma-fa egységár-szerkesztésének módosítása.

---

## 12. Nyitott kérdések

A felhasználó tervet kért, nem kérdőívet. A fenti alapértelmezésekkel a megvalósító dolgozhat. Csak ezeket érdemes később felülírni, ha a kiírás más:

1. Az alap héjazat betoncserép közép maradjon-e, vagy kerámia közép legyen az új ház alapja? A terv a betoncserepet választja, mert a Bodrogi lapon ez a leggyakoribb, nettó db áras családi házas tétel; a kerámia a kiírás szerinti alternatíva.
2. A szarufaközi szigetelés maradjon-e az Ács ágon? A terv szerint igen, hogy a házajánlat teljes legyen.
3. A `KEZDO-KUP` külön anyag. A gerinc fm sor 0,05 db/fm kezdőt visz. Ha a kiírás a tényleges darabszámot adja, a kézi mennyiség felülírja.

---

## 13. Zárás

**Megvalósítva a felhasználó főmappa-korrekciójával.** A katalógus-SQL árat nem ír. Az ár-SQL csak a 2027-01-02-én újraellenőrzött, nettó, egységazonos forrásokat tölti. Amihez nincs ilyen forrás, árazatlan marad. Kézi ár nyer.
