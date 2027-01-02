# Nyílászáró szakág — megvalósítási terv

**Ez terv. Kód, SQL-fájl, MySQL-adat, commit és push nem készült.** A vizsgálat a `master` ág `8219368` állapotán történt (kőműves katalógus már bent van). A munkapéldányon a kombi-traktor földmunka fájlok módosítva / újként látszanak; ez a terv azokhoz nem nyúl.

A nyílászáró a családi ház **beépített** ablakait, ajtóit, szúnyoghálóit és redőnyeit kapja, minőségi sávokkal. A kőműves nyíláskörüli munkája (`KM-NYIL-BEFAL`, `KM-NYIL-UTOLAG`, `KM-ATH-E`, `KM-ATH-MON`, `KM-PARKANY`, `KM-KUSZOB`, `KM-VAK-KAVA`) a **Kőműves** ágon marad. Festés, villany teljes hálózat, hőszigetelés, gipszkarton kibélelés most nem indul.

---

## 1. Ami már megvan, és újrahasználható

**Közös Normák fa.** A `GipszNormaAblak` a `KalkulacioNormaFa` fájával nyílik: szakág → munkanem → tétel. A gipszkarton mellett bármely `szakagi_norma.szakag` megjelenik. Tételre kattintva a független anyagnév és a mennyiség látszik. A fa első szintjén a gipszkarton elöl áll, a többi szakág név szerint: **Gépi földmunka**, **Kőműves**, később **Nyílászáró**. A munkanemek a szakág alatt szintén név szerint rendeződnek (`faUtvonal` összehasonlítás). A tételsorrend a `sorrend` mező.

**Tétel hozzáadása.** A kalkuláció a `GipszTarolo.mindenNormaKalkulaciohoz()` listát használja (gipsz + `SzakagiTarolo.normakMintGipsz()`). A `mintGipsz` az `eszkozKategoria` mezőt `szakág / kategória` alakban tölti. Ha a nyílászáró norma `szakag = Nyílászáró` és `kategoria` a munkanem, a tétel a meglévő fán megjelenik. Külön faépítő nem kell.

**Független anyagtörzs.** Táblák: `szakagi_anyag`, `szakagi_norma`, `szakagi_norma_anyag`, `szakagi_anyag_ar`, `szakagi_anyag_naplo`. A nyílászáró anyag ide kerül, a `termekek` / `eszkoz_termekek` / `termek_arak` táblákba nem. Java seed tilos.

**Árazás.** Internetes nettó ár csak forrás-URL-lel, dátummal és nettó egységárral. A kézi ár nyer. Az árazatlan anyag látható marad. Tétel hozzáadásakor a `GipszArajanlatAblak.tetelFelvesz` figyelmeztet, ha van árazatlan anyag. A fa piros, ha a tétel, a munkanem vagy a szakág árazatlan anyagot tartalmaz. Anyag nélküli tétel (csak munkaóra) nem árazatlan.

**Munkadíj.** Szakági sor: óra = mennyiség × óra/egység; munkadíj = `kerekFt(óra × óradíj)`. Helyiség óradíj, ha > 0; különben ajánlati / Alapadatok óradíj, ha > 0; különben `gipsz_beallitas.oradij`. Második árazómotor nincs. A begépelt egységár a végleges. Haszon csak az anyag egységárán. A kedvezmény útja marad. A gipszkarton magasság-, távolság-, emelet- és alakszorzója szakági soron 1. A haszon-, kedvezmény- és óradíjképlet nem változik.

**Óramezők.** A séma: `gepora_per_egyseg`, `szakmunkas_ora_per_egyseg`, `ora_per_egyseg`. Külön segédóra mező nincs. A segéd idejét a `szakmunkas_ora_per_egyseg` tartalmazza; az `ora_indoklas` ezt kimondja. `ora_per_egyseg` = gépóra + szakmunkásóra.

**Mennyiség.** m²: Méret 1 × Méret 2, nyíláslevonással; ha csak Méret 1 van kitöltve, az a mennyiség. m³: mindkét méret → szorzat, különben Méret 1. fm / óra / tétel: Méret 1. db: Méret 1, üresen 1. A `kg` és a `t` **nem** normaegység a mennyiségszámítóban (üres Méret 1 mellett 0 lenne); nyílászárónál ezért csak `m2`, `fm`, `db`, `tétel` használható. Anyagoldalon a `db`, `fm`, `m2`, `doboz` megengedett.

**Katalóguskapu ma.** Földmunka: ha `szakag = 'Gépi földmunka'` szerint nincs norma, tölt. Kőműves: ha `szakag = 'Kőműves'` szerint nincs norma, tölt. Kombi felvonulás: szakág + kód szerint idempotens. A nyílászáró **nem** tölthető a régi „ha a `szakagi_norma` üres” kapuval, mert a törzs már nem üres.

**Azonosító.** Szakági norma a kalkulációban `1_000_000 + id`. Új tábla nem kell. Földmunka anyag 1–6, norma 1–44. Kőműves anyag 101–127, norma 101–153. Nyílászáró: anyag és norma **201-től**.

**Kőműves minta.** `szakagi_komuves_katalogus.sql`: 27 anyag, 53 norma, ár nélkül, szakágankénti kapu. A nyílászáró ugyanezt a mintát követi. A földmunka és a kőműves SQL-hez nem nyúl.

---

## 2. Mi kerül be a Nyílászáróhoz

**Szakág neve:** `Nyílászáró`. Konstans: `SzakagiAzon.SZAKAG_NYILASZARO = "Nyílászáró"`.

**SQL-katalógus, MySQL-mérvadó.** Új classpath fájl: `src/main/resources/sql/szakagi_nyilaszaro_katalogus.sql`. Tartalma: anyagok, normák (hatókör, kizárás, egység, óra, óráindoklás, mikor kell családi háznál), norma–anyag kapcsolatok mennyiséggel. Árat ez a fájl nem ír. Java seed tilos.

**Szakágankénti betöltés.** `SzakagiTarolo.biztosit()` a kőműves kapu után hívja: `nyilaszaroKatalogusHaHianyzik`. Ha `SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Nyílászáró'` > 0, nem tölt. A beszúrás a `UNIQUE (szakag, kod)` miatt is véd; második indulás nem dupláz. A földmunka és a kőműves azonosítói érintetlenek.

**Faág.** A fa magától felveszi. Tizenegy munkanem a `kategoria` mező (max. 80 karakter). Sorrend a fán név szerint (lásd 3. fejezet). A `sorrend` a munkanemen belüli tételsorrend.

**Tétel hozzáadása.** A meglévő fa és `normaHozzaad` / `tetelFelvesz` elég. Új párbeszéd nem kell. A sorokat érdemes **Nyílászáró** helyiségbe tenni; a helyiség óradíja opcionális. m² tételnél Méret 1 = szélesség, Méret 2 = magasság. A nyílászáró sorra **ne** kerüljön gipszes „nyílás” levonás: a mennyiség maga a nyílászáró felülete.

**Ár később, kitalálás nélkül.** Első szállítás: minden nyílászáró anyag árazatlan. Internetes ár csak azonosított, méretfüggetlen vagy egyértelmű nettó egységárra, URL-lel és dátummal, külön ár-SQL-ben vagy a meglévő `SzakagiArFrissito` úton. Ablak, ajtó, háló, redőny, könyöklő: a kereskedői ár méret-, szín- és vasalatfüggő, gyakran ajánlatkérés; kitalált m² ár tilos. Ha nincs megbízható forrás, árazatlan marad. Kézi ár továbbra is nyer.

**UI, minimális.** A `SzakagiAnyagPanel` szakág-combójába kerüljön a `SZAKAG_NYILASZARO`. Külön anyag- vagy szakági normaablak nem kell. A közös normaablak szakági tétele továbbra is katalógusból jön, raktári termék nélkül. Az árazatlan figyelmeztetés és a piros fa a meglévő közös úton megy; új megjelenítő nem kell.

**Számítás.** A meglévő szakági képlet elég. Új képlet, Ft/m² munkadíj, gipszszorzó a nyílászáróra: nem kell.

**Alapértelmezett családi ház.** Új építésű ház, külső nyílászáró: **műanyag, közép minőség, bukó-nyíló**. Bejárat: műanyag közép vagy fa közép. Terasz: műanyag nyíló vagy toló. Redőny új háznál: **vakolható, alumínium léc, kézi**, hacsak a kiírás motort kér. Háló: fix keretes a nyitható ablakokra. Beltéri: közép, tele ajtólap. Egy házon egy külső anyagrendszer az ablakokra; a többi sor alternatíva.

---

## 3. Minőségi sávok, típusok, egységek

### 3.1 Minőség — amit a generálkivitelező külön áraz

Gyártói cikkszám (pl. konkrét profilrendszer vagy tetőablak-méretkód) **nem** kerül a katalógusba. A sáv a magyar családi házas ajánlat nyelve.

| Sáv | Műanyag | Fa | Alumínium | Fa-alu |
|---|---|---|---|---|
| Alap | 3–4 légkamrás profil, kétrétegű hőszigetelt üveg, Uw kb. 1,3 W/m²K, fehér, alap vasalat | Rétegragasztott, kétrétegű üveg, alap felületkezelés | Családi háznál ritka; a katalógus nem visz alu alap ablakot | — |
| Közép | 5–6 légkamra, háromrétegű üveg, Uw kb. 0,9–1,1, ez az új ház alapja | Rétegragasztott, háromrétegű, ez a tipikus fa | Hőhídmegszakított, háromrétegű | Háromrétegű, fa belső, alu külső héj |
| Prémium | 6–7+ kamra vagy Uw kb. 0,75–0,85, jobb hanggátlás / rejtett vasalat, opcionális fólia | Jobb faanyag, háromréteg, jobb vasalat és felület | Jobb rendszer, nagyobb méret, rejtett szárny | Ugyanígy, prémium vasalat és üveg |

A Uw érték tájékoztató sáv, nem tanúsítvány. A kiírás Uw-je felülírja a sávot: a kalkulátor a közelebbi sáv tételét választja.

### 3.2 Nyitásmód és ajtótípus

- Ablak: bukó-nyíló, nyíló, bukó, fix. Műanyagnál mind a négy, három minőségben. Fánál a nyíló / bukó / fix a közép sávban külön tétel; alap és prémium fa a bukó-nyíló tétellel megy, a megjegyzés szerint. Alunál bukó-nyíló és fix. Fa-alunál bukó-nyíló.
- Erkélyablak: közép és prémium műanyag; közép fa; prémium alu; prémium fa-alu.
- Tetőtéri: alap / közép / prémium, m². Gyártói méretkód nincs.
- Bejárati ajtó: db, jellemző méret kb. 100×210 cm. Eltérő méret: kézi mennyiség vagy későbbi kézi ár.
- Teraszajtó: nyíló, toló, emelő-toló, m², mert a méret erősen szór.
- Beltéri: a teljes házajánlathoz kell. Ez a kör a **minimumot** viszi. A finom asztalos kör (tokborítás festése, egyedi méretasztalos) későbbi szakág lehet; a beépített beltéri ajtó itt marad, hogy az ajánlat ne legyen hiányos.

### 3.3 Szúnyogháló

Fix keretes, nyitható, rolós, pliszé, ajtóháló, tetőtéri. Egység: m².

### 3.4 Redőny

Tok / elhelyezés: vakolható (új ház alapja), külső tokos, ráépíthető, előtét. Léc: alumínium az alap; műanyag léc csak a vakolható olcsóbb alternatívája. Működtetés: kézi (gurtni vagy zsinór) és motoros, külön tétel. A motoros tétel tartalmazza a motort és a kapcsolót vagy távirányítót anyagként; a ház villamos hálózatának kiépítése nem ez a szakág. **Redőnykapu: hatókörön kívül** (garázs, nem nyílászáró).

### 3.5 Beépítés

Az ablak- és ajtótételek a **hagyományos** beépítést tartalmazzák: beállítás, ékelés, dübel, purhab, szárnyak járatása. A **RAL / rétegragasztott** beépítés külön fm tétel a kerületre: belső párafékező és külső páraáteresztő szalag. Teljes RAL mellett a külön szalagos tételek nem veendők fel. Belső és külső könyöklő, ha a nyílászáró szállítja: fm. Kő párkány és küszöb: kőműves.

### 3.6 Egységválasztás

| Család | Egység | Miért |
|---|---|---|
| Ablak, erkélyablak, tetőtéri, teraszajtó, háló, redőny | m2 | Méret 1 × Méret 2 = szélesség × magasság; a munka és az anyag a felülettel nő |
| Bejárati ajtó, beltéri ajtó, beállítás, vasalat | db | Szabványos méret, darabra áraz a kivitelező |
| RAL, szalag, takaróléc, könyöklő | fm | Kerület / párkányhossz; Méret 1 |
| Felvonulás, nagy elem beemelése | tétel | Egyszeri állás |

Anyagfelhasználás m² ablaknál: 1,00 m² termék / 1 m² norma. Purhab: 0,20 doboz / m². Tokrögzítő dübel: 4 db / m². Veszteség a terméken 0 (méretre gyártott), a purhabon és a dübelen 0,05.

---

## 4. Javasolt tétellista munkanemenként

Az órák szakmai becslések a katalógus `ora_indoklas` mezőjéhez, a kőműves mintájára. Nem Ft/m² és nem Ft/db. A pontos óraszám a SQL-írásakor kerül a sorba, indoklással. Anyag: **igen** = független törzs; **nem** = csak munkaóra (vagy gépóra).

A táblákban: G = gépóra/egység, Sz = szakmunkásóra/egység (segéddel), Ó = óra/egység. Ahol G = 0, a `gep_tipus` = `kézi`.

A fa munkanemei név szerint így jelennek meg: Alumínium ablakok, Beépítési kiegészítők, Bejárati és teraszajtók, Beltéri ajtók, Fa ablakok, Fa-alumínium ablakok, Felvonulás és előkészítés, Műanyag ablakok, Redőny, Szúnyogháló, Tetőtéri ablakok. Ez ugyanaz a névsor-szabály, mint a kőművesnél.

Azonosítók: norma 201-től, a lenti sorrendben. Anyag 201-től, az 5. fejezet sorrendjében.

### 4.1 Felvonulás és előkészítés

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 201 | NY-FEL-SZALL | Nyílászáró kiszállítása és helyszínre hordása | tétel | 0.40 | 1.60 | 2.00 | nem | Minden nyílászárós munka elején |
| 202 | NY-FEL-BEEM | Nagy üveg vagy emelő-toló beemelése | tétel | 1.20 | 1.80 | 3.00 | nem | Ha a kézi bevitel nem elég (nagy toló, nagy fix) |

Kizárás: kőműves állvány (`KM-FEL-ALLV`), földmunkagép-felvonulás (`GF-FEL-*`).  
Tartalmazza (201): kiszállítás, lerakás, belső helyszínre hordás.  
Tartalmazza (202): emelő vagy létszám a nagy elemhez. Gép: üvegemelő vagy kézi csörlő.  
`ora_indoklas` minta: „Szakmai becslés: családi ház nyílászáróinak egy kiszállítása kb. 2 óra. Nem Ft/tétel díj.”

### 4.2 Műanyag ablakok

Alapértelmezett külső rendszer. Egy házon egy minőség. A beépítés hagyományos purhabos.

Közös anyag m²-enként a nyílószárnyas tételeken: a sávnak megfelelő `MU-*-BN` 1,00 m² + `PURHAB` 0,20 doboz + `DUBEL-TOK` 4 db. Fix tételen a `MU-*-FIX` anyag. Erkélyen a `MU-*-ERK`.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 203 | NY-MU-ALAP-BN | Műanyag bukó-nyíló ablak, alap, beépítve | m2 | 0 | 0.95 | 0.95 | MU-ALAP-BN, PURHAB, DUBEL-TOK | Alap műanyag ház |
| 204 | NY-MU-ALAP-NY | Műanyag nyíló ablak, alap, beépítve | m2 | 0 | 0.90 | 0.90 | MU-ALAP-BN, PURHAB, DUBEL-TOK | Csak nyíló szárny, alap |
| 205 | NY-MU-ALAP-BU | Műanyag bukó ablak, alap, beépítve | m2 | 0 | 0.80 | 0.80 | MU-ALAP-BN, PURHAB, DUBEL-TOK | Csak bukó, alap |
| 206 | NY-MU-ALAP-FIX | Műanyag fix ablak, alap, beépítve | m2 | 0 | 0.65 | 0.65 | MU-ALAP-FIX, PURHAB, DUBEL-TOK | Nem nyitható, alap |
| 207 | NY-MU-KOZ-BN | Műanyag bukó-nyíló ablak, közép, beépítve | m2 | 0 | 1.05 | 1.05 | MU-KOZ-BN, PURHAB, DUBEL-TOK | **Alapértelmezett új ház** |
| 208 | NY-MU-KOZ-NY | Műanyag nyíló ablak, közép, beépítve | m2 | 0 | 1.00 | 1.00 | MU-KOZ-BN, PURHAB, DUBEL-TOK | Csak nyíló, közép |
| 209 | NY-MU-KOZ-BU | Műanyag bukó ablak, közép, beépítve | m2 | 0 | 0.88 | 0.88 | MU-KOZ-BN, PURHAB, DUBEL-TOK | Csak bukó, közép |
| 210 | NY-MU-KOZ-FIX | Műanyag fix ablak, közép, beépítve | m2 | 0 | 0.70 | 0.70 | MU-KOZ-FIX, PURHAB, DUBEL-TOK | Nem nyitható, közép |
| 211 | NY-MU-PRE-BN | Műanyag bukó-nyíló ablak, prémium, beépítve | m2 | 0 | 1.20 | 1.20 | MU-PRE-BN, PURHAB, DUBEL-TOK | Prémium műanyag |
| 212 | NY-MU-PRE-NY | Műanyag nyíló ablak, prémium, beépítve | m2 | 0 | 1.15 | 1.15 | MU-PRE-BN, PURHAB, DUBEL-TOK | Csak nyíló, prémium |
| 213 | NY-MU-PRE-BU | Műanyag bukó ablak, prémium, beépítve | m2 | 0 | 1.00 | 1.00 | MU-PRE-BN, PURHAB, DUBEL-TOK | Csak bukó, prémium |
| 214 | NY-MU-PRE-FIX | Műanyag fix ablak, prémium, beépítve | m2 | 0 | 0.80 | 0.80 | MU-PRE-FIX, PURHAB, DUBEL-TOK | Nem nyitható, prémium |
| 215 | NY-MU-KOZ-ERK | Műanyag erkélyablak, közép, beépítve | m2 | 0 | 1.15 | 1.15 | MU-KOZ-ERK, PURHAB, DUBEL-TOK | Erkély / franciaerkély, közép |
| 216 | NY-MU-PRE-ERK | Műanyag erkélyablak, prémium, beépítve | m2 | 0 | 1.30 | 1.30 | MU-PRE-ERK, PURHAB, DUBEL-TOK | Erkély, prémium |

Tartalmazza: a nyílászáró termék, beállítás, hagyományos rögzítés és purhab, vasalat járatása.  
Nem tartalmazza: káva vakolás (`KM-VAK-KAVA`), kifalazás (`KM-NYIL-BEFAL`), áthidaló (`KM-ATH-*`), kő párkány (`KM-PARKANY`), RAL (`NY-RAL`), könyöklő ha külön tétel, redőny, háló, tok belső festése.  
Nyíló és bukó ugyanazt a nyílószárnyas anyagot kapja, mint a bukó-nyíló; a munkaóra kisebb, mert a vasalat egyszerűbb.  
`ora_indoklas` minta közép bukó-nyílóra: „Szakmai becslés: közepes műanyag bukó-nyíló beépítése kb. 1,0–1,1 szakmunkásóra/m², segéddel. Nem Ft/m².”

### 4.3 Fa ablakok

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 217 | NY-FA-ALAP-BN | Fa bukó-nyíló ablak, alap, beépítve | m2 | 0 | 1.25 | 1.25 | FA-ALAP-BN, PURHAB, DUBEL-TOK | Alap fa |
| 218 | NY-FA-KOZ-BN | Fa bukó-nyíló ablak, közép, beépítve | m2 | 0 | 1.40 | 1.40 | FA-KOZ-BN, PURHAB, DUBEL-TOK | Tipikus fa ház |
| 219 | NY-FA-PRE-BN | Fa bukó-nyíló ablak, prémium, beépítve | m2 | 0 | 1.60 | 1.60 | FA-PRE-BN, PURHAB, DUBEL-TOK | Prémium fa |
| 220 | NY-FA-KOZ-NY | Fa nyíló ablak, közép, beépítve | m2 | 0 | 1.32 | 1.32 | FA-KOZ-BN, PURHAB, DUBEL-TOK | Csak nyíló, közép fa |
| 221 | NY-FA-KOZ-BU | Fa bukó ablak, közép, beépítve | m2 | 0 | 1.18 | 1.18 | FA-KOZ-BN, PURHAB, DUBEL-TOK | Csak bukó, közép fa |
| 222 | NY-FA-KOZ-FIX | Fa fix ablak, közép, beépítve | m2 | 0 | 0.95 | 0.95 | FA-KOZ-FIX, PURHAB, DUBEL-TOK | Nem nyitható, közép fa |
| 223 | NY-FA-KOZ-ERK | Fa erkélyablak, közép, beépítve | m2 | 0 | 1.50 | 1.50 | FA-KOZ-ERK, PURHAB, DUBEL-TOK | Fa erkély |

Tartalmazza / kizár: mint a műanyag. Fa nyíló vagy bukó alap/prémium sávban: a megfelelő `NY-FA-*-BN` tétel, megjegyzésben. A fa lassabb a műanyagnál a súly és a beállítás miatt.

### 4.4 Alumínium ablakok

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 224 | NY-AL-KOZ-BN | Alumínium bukó-nyíló ablak, közép, beépítve | m2 | 0 | 1.20 | 1.20 | AL-KOZ-BN, PURHAB, DUBEL-TOK | Alu közép |
| 225 | NY-AL-PRE-BN | Alumínium bukó-nyíló ablak, prémium, beépítve | m2 | 0 | 1.40 | 1.40 | AL-PRE-BN, PURHAB, DUBEL-TOK | Alu prémium |
| 226 | NY-AL-KOZ-FIX | Alumínium fix ablak, közép, beépítve | m2 | 0 | 0.85 | 0.85 | AL-KOZ-FIX, PURHAB, DUBEL-TOK | Alu fix, közép |
| 227 | NY-AL-PRE-FIX | Alumínium fix ablak, prémium, beépítve | m2 | 0 | 0.95 | 0.95 | AL-PRE-FIX, PURHAB, DUBEL-TOK | Alu fix, prémium |
| 228 | NY-AL-PRE-ERK | Alumínium erkélyablak, prémium, beépítve | m2 | 0 | 1.55 | 1.55 | AL-PRE-ERK, PURHAB, DUBEL-TOK | Alu erkély |

Alu alap sáv nincs: családi háznál az alu már közép vagy prémium. Nagy fix alu mellé `NY-FEL-BEEM`, ha kell.

### 4.5 Fa-alumínium ablakok

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 229 | NY-FAAL-KOZ-BN | Fa-alu bukó-nyíló ablak, közép, beépítve | m2 | 0 | 1.45 | 1.45 | FAAL-KOZ-BN, PURHAB, DUBEL-TOK | Fa-alu közép |
| 230 | NY-FAAL-PRE-BN | Fa-alu bukó-nyíló ablak, prémium, beépítve | m2 | 0 | 1.65 | 1.65 | FAAL-PRE-BN, PURHAB, DUBEL-TOK | Fa-alu prémium |
| 231 | NY-FAAL-PRE-ERK | Fa-alu erkélyablak, prémium, beépítve | m2 | 0 | 1.75 | 1.75 | FAAL-PRE-ERK, PURHAB, DUBEL-TOK | Fa-alu erkély |

Fa-alu alap sáv nincs. Nyíló / bukó / fix fa-alunál: a bukó-nyíló tétel, megjegyzésben; a mennyiség továbbra is m².

### 4.6 Tetőtéri ablakok

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 232 | NY-TET-ALAP | Tetőtéri ablak, alap, beépítve | m2 | 0 | 1.30 | 1.30 | TET-ALAP, PURHAB, DUBEL-TOK | Alap tetőtéri |
| 233 | NY-TET-KOZ | Tetőtéri ablak, közép, beépítve | m2 | 0 | 1.45 | 1.45 | TET-KOZ, PURHAB, DUBEL-TOK | Tipikus tetőtéri |
| 234 | NY-TET-PRE | Tetőtéri ablak, prémium, beépítve | m2 | 0 | 1.65 | 1.65 | TET-PRE, PURHAB, DUBEL-TOK | Prémium / jobb Uw tetőtéri |

Tartalmazza: a tetőtéri ablak, beépítőkeret ha a termék része, rögzítés, külső vízzárás a nyílászáró körében.  
Nem tartalmazza: belső kibélelés (gipszkarton / asztalos), héjazat bontása és helyreállítása ha külön tetőfedő kör, tetőtéri háló (`NY-HALO-TET`), tetőtéri redőny ha a kiírás kéri (a redőny m² tétele).  
Gyártói méretkód nincs; a mennyiség a tok külső szélesség × magasság.

### 4.7 Bejárati és teraszajtók

Bejárat: db. Terasz: m². A termék tartalmazza a saját küszöbét, ha a gyártmány része. A kőműves `KM-KUSZOB` a falazott / kő küszöb.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 235 | NY-BEJ-MU-KOZ | Műanyag bejárati ajtó, közép, beépítve | db | 0 | 4.00 | 4.00 | BEJ-MU-KOZ 1 db, PURHAB 0.40 doboz, DUBEL-TOK 8 db | Műanyag bejárat |
| 236 | NY-BEJ-FA-KOZ | Fa bejárati ajtó, közép, beépítve | db | 0 | 4.50 | 4.50 | BEJ-FA-KOZ + purhab + dübel, mint fent | Fa bejárat |
| 237 | NY-BEJ-FA-PRE | Fa bejárati ajtó, prémium, beépítve | db | 0 | 5.20 | 5.20 | BEJ-FA-PRE + purhab + dübel | Prémium fa bejárat |
| 238 | NY-BEJ-AL-PRE | Alumínium bejárati ajtó, prémium, beépítve | db | 0 | 5.00 | 5.00 | BEJ-AL-PRE + purhab + dübel | Alu bejárat |
| 239 | NY-BEJ-FAAL-PRE | Fa-alu bejárati ajtó, prémium, beépítve | db | 0 | 5.50 | 5.50 | BEJ-FAAL-PRE + purhab + dübel | Fa-alu bejárat |
| 240 | NY-TER-MU-NY | Műanyag nyíló teraszajtó, közép, beépítve | m2 | 0 | 1.25 | 1.25 | TER-MU-NY, PURHAB, DUBEL-TOK | Nyíló terasz, közép műanyag |
| 241 | NY-TER-MU-TOLO | Műanyag toló teraszajtó, közép, beépítve | m2 | 0 | 1.40 | 1.40 | TER-MU-TOLO, PURHAB, DUBEL-TOK | Toló terasz |
| 242 | NY-TER-MU-EMEL | Műanyag emelő-toló teraszajtó, közép, beépítve | m2 | 0.15 | 1.65 | 1.80 | TER-MU-EMEL, PURHAB, DUBEL-TOK | Emelő-toló; gép: üvegemelő |
| 243 | NY-TER-FAAL-EMEL | Fa-alu emelő-toló teraszajtó, prémium, beépítve | m2 | 0.20 | 1.80 | 2.00 | TER-FAAL-EMEL, PURHAB, DUBEL-TOK | Prémium emelő-toló |

Tartalmazza: ajtó, tok, vasalat, beépítés, járatás. Bejáratnál a zár és a kilincs a termék része.  
Nem tartalmazza: `KM-KUSZOB`, `KM-NYIL-BEFAL`, kaputelefon, elektromos zár bekötése, redőny, háló.  
Eltérő bejárati méret: kézi mennyiség (pl. 1,2 db) vagy kézi anyagár. Kitalált méretszorzó nincs.

### 4.8 Beltéri ajtók

Minimum a teljes házajánlathoz. Utólag szerelhető tok, kész falnyílásba. Falazott nyílás és áthidaló: kőműves.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 244 | NY-BEL-ALAP | Beltéri ajtó, alap, tele, beépítve | db | 0 | 1.80 | 1.80 | BEL-ALAP 1 db, PURHAB 0.15 doboz | Alap beltéri |
| 245 | NY-BEL-KOZ | Beltéri ajtó, közép, tele, beépítve | db | 0 | 2.20 | 2.20 | BEL-KOZ + purhab | **Alapértelmezett beltéri** |
| 246 | NY-BEL-PRE | Beltéri ajtó, prémium, tele, beépítve | db | 0 | 2.80 | 2.80 | BEL-PRE + purhab | Prémium beltéri |
| 247 | NY-BEL-UVEG | Beltéri ajtó, közép, üvegezett, beépítve | db | 0 | 2.40 | 2.40 | BEL-UVEG + purhab | Üvegezett beltéri |
| 248 | NY-BEL-TOLO | Beltéri tolóajtó, közép, beépítve | db | 0 | 3.20 | 3.20 | BEL-TOLO + purhab | Toló beltéri, ha a kiírás kéri |

Tartalmazza: lap, tok, pánt, kilincs, beépítés.  
Nem tartalmazza: falazás, káva vakolás, festés, küszöbsín burkolata ha burkoló kör.  
Minőség: alap = sík fóliás vagy alap CPL; közép = jobb CPL / festett, jobb tok; prémium = furnér vagy jobb felület, rejtett pánt ha a sáv része. Gyártói cikkszám nincs.

### 4.9 Szúnyogháló

A háló a kész nyílászáróra megy. Az ablak tétel nem tartalmazza.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 249 | NY-HALO-FIX | Fix keretes szúnyogháló, beépítve | m2 | 0 | 0.35 | 0.35 | HALO-FIX 1.00 m2 | Nyitható ablak, alap háló |
| 250 | NY-HALO-NYIT | Nyitható / zsanéros szúnyogháló, beépítve | m2 | 0 | 0.45 | 0.45 | HALO-NYIT 1.00 m2 | Ajtó vagy gyakran nyitott ablak |
| 251 | NY-HALO-ROL | Rolós szúnyogháló, beépítve | m2 | 0 | 0.50 | 0.50 | HALO-ROL 1.00 m2 | Rolós kiírás |
| 252 | NY-HALO-PLI | Pliszé szúnyogháló, beépítve | m2 | 0 | 0.55 | 0.55 | HALO-PLI 1.00 m2 | Pliszé, toló vagy nagy nyílás |
| 253 | NY-HALO-AJTO | Ajtószúnyogháló, beépítve | m2 | 0 | 0.50 | 0.50 | HALO-AJTO 1.00 m2 | Terasz- vagy bejárati ajtó |
| 254 | NY-HALO-TET | Tetőtéri szúnyogháló, beépítve | m2 | 0 | 0.60 | 0.60 | HALO-TET 1.00 m2 | Tetőtéri ablak |

Veszteség a hálón 0. Nem tartalmazza: az ablakot, a redőnyt.

### 4.10 Redőny

Mennyiség: a redőny saját szélesség × magasság, m². Alumínium léc az alap, kivéve a két műanyag léces tételt.

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 255 | NY-RED-VAK-KEZ | Vakolható redőny, alumínium léc, kézi, beépítve | m2 | 0 | 0.70 | 0.70 | RED-VAK-ALU, RED-KEZI | **Új ház alap redőnye** |
| 256 | NY-RED-VAK-MOT | Vakolható redőny, alumínium léc, motoros, beépítve | m2 | 0 | 1.05 | 1.05 | RED-VAK-ALU, RED-MOTOR, RED-KAPCS | Vakolható, motor |
| 257 | NY-RED-TOK-KEZ | Külső tokos redőny, alumínium léc, kézi, beépítve | m2 | 0 | 0.75 | 0.75 | RED-TOK-ALU, RED-KEZI | Látszó külső tok |
| 258 | NY-RED-TOK-MOT | Külső tokos redőny, alumínium léc, motoros, beépítve | m2 | 0 | 1.10 | 1.10 | RED-TOK-ALU, RED-MOTOR, RED-KAPCS | Külső tok, motor |
| 259 | NY-RED-RA-KEZ | Ráépíthető redőny, alumínium léc, kézi, beépítve | m2 | 0 | 0.65 | 0.65 | RED-RA-ALU, RED-KEZI | Tokra épített |
| 260 | NY-RED-RA-MOT | Ráépíthető redőny, alumínium léc, motoros, beépítve | m2 | 0 | 1.00 | 1.00 | RED-RA-ALU, RED-MOTOR, RED-KAPCS | Ráépíthető, motor |
| 261 | NY-RED-ELO-KEZ | Előtét redőny, alumínium léc, kézi, beépítve | m2 | 0 | 0.70 | 0.70 | RED-ELO-ALU, RED-KEZI | Előtét, felújítás vagy utólag |
| 262 | NY-RED-ELO-MOT | Előtét redőny, alumínium léc, motoros, beépítve | m2 | 0 | 1.05 | 1.05 | RED-ELO-ALU, RED-MOTOR, RED-KAPCS | Előtét, motor |
| 263 | NY-RED-VAK-MU-KEZ | Vakolható redőny, műanyag léc, kézi, beépítve | m2 | 0 | 0.68 | 0.68 | RED-VAK-MU, RED-KEZI | Olcsóbb léc, vakolható |
| 264 | NY-RED-VAK-MU-MOT | Vakolható redőny, műanyag léc, motoros, beépítve | m2 | 0 | 1.02 | 1.02 | RED-VAK-MU, RED-MOTOR, RED-KAPCS | Olcsóbb léc, motor |

Anyag m²-enként: redőnyszerkezet 1,00 m²; kézi működtetés 1,00 m² (`RED-KEZI`); motor 0,55 db/m² (átlagos családi házas nyílás, megjegyzés: a kiviteli nyílásszám felülírja); kapcsoló 0,55 db/m². Veszteség 0,03 a szerkezeten.

Tartalmazza: tok vagy vakolható kaszni, léc, tengely, kézi vagy motoros működtetés, felszerelés.  
Nem tartalmazza: az ablakot, a hálót, a vakolást a kaszni körül (`KM-VAK-KAVA` / homlokzat), a ház villamos körének kiépítését, a redőnykaput.  
Kézi = gurtni vagy zsinór; a katalógus nem bontja tovább.

### 4.11 Beépítési kiegészítők

| Id | Kód | Tétel | Egység | G | Sz | Ó | Anyag | Mikor |
|---|---|---|---|---|---|---|---|---|
| 265 | NY-RAL | RAL / rétegragasztott beépítés | fm | 0 | 0.18 | 0.18 | SZAL-BEL 1.00 fm, SZAL-KUL 1.00 fm | Ha a kiírás RAL-t kér; kerület |
| 266 | NY-SZAL-BEL | Belső párafék / párazáró szalag | fm | 0 | 0.08 | 0.08 | SZAL-BEL 1.00 fm | Csak ha nem teljes RAL, és a szalag külön kell |
| 267 | NY-SZAL-KUL | Külső páraáteresztő szalag | fm | 0 | 0.08 | 0.08 | SZAL-KUL 1.00 fm | Ugyanígy, külső oldal |
| 268 | NY-TAKAR | Takaróléc elhelyezése | fm | 0 | 0.12 | 0.12 | TAKAR 1.00 fm | Belső vagy külső takarás, ha nem része a terméknek |
| 269 | NY-KONY-BEL | Belső könyöklő elhelyezése | fm | 0 | 0.22 | 0.22 | KONY-BEL 1.00 fm | Ha a nyílászáró szállítja; nem kő párkány |
| 270 | NY-KONY-KUL | Külső könyöklő elhelyezése | fm | 0 | 0.25 | 0.25 | KONY-KUL 1.00 fm | Alu vagy műanyag külső könyöklő; nem `KM-PARKANY` |
| 271 | NY-BEALL | Nyílászáró utólagos beállítása | db | 0 | 0.45 | 0.45 | nem | Átadás előtti vagy későbbi állítás |
| 272 | NY-VASAL | Vasalat állítása vagy pótlása | db | 0 | 0.60 | 0.60 | VASAL-POT 1 db | Ha a vasalat külön munka |

RAL mellett a 266–267 nem kell. Hagyományos beépítésnél a purhab az ablak/ajtó tételben van; külön purhab tétel nincs.  
`NY-KONY-*` és `KM-PARKANY` ugyanarra a nyílásra csak akkor kerülhet együtt, ha a kiírás két különböző könyöklőt kér (pl. belső műanyag + külső kő). Alapeset: vagy kőműves párkány, vagy nyílászárós könyöklő.

**Tételszám: 72 norma** (201–272).

---

## 5. Javasolt független anyaglista

Ár nincs a listában. Egység a kereskedelmi / kalkulációs egység. Azonosító 201-től. `szakag = 'Nyílászáró'`. Gyártó üres, cikkszám a lenti belső kód (nem gyártói SKU). Árazatlan megjegyzés minden sorban: nincs azonosított, méretfüggetlen nettó egységár, vagy a forrás ajánlatkérés.

### 5.1 Ablak és ajtó termékek

| Id | Cikkszám | Név | Kategória | Egység |
|---|---|---|---|---|
| 201 | MU-ALAP-BN | Műanyag nyílószárnyas ablak, alap | Műanyag ablak | m2 |
| 202 | MU-ALAP-FIX | Műanyag fix ablak, alap | Műanyag ablak | m2 |
| 203 | MU-KOZ-BN | Műanyag nyílószárnyas ablak, közép | Műanyag ablak | m2 |
| 204 | MU-KOZ-FIX | Műanyag fix ablak, közép | Műanyag ablak | m2 |
| 205 | MU-PRE-BN | Műanyag nyílószárnyas ablak, prémium | Műanyag ablak | m2 |
| 206 | MU-PRE-FIX | Műanyag fix ablak, prémium | Műanyag ablak | m2 |
| 207 | MU-KOZ-ERK | Műanyag erkélyablak, közép | Műanyag ablak | m2 |
| 208 | MU-PRE-ERK | Műanyag erkélyablak, prémium | Műanyag ablak | m2 |
| 209 | FA-ALAP-BN | Fa nyílószárnyas ablak, alap | Fa ablak | m2 |
| 210 | FA-KOZ-BN | Fa nyílószárnyas ablak, közép | Fa ablak | m2 |
| 211 | FA-PRE-BN | Fa nyílószárnyas ablak, prémium | Fa ablak | m2 |
| 212 | FA-KOZ-FIX | Fa fix ablak, közép | Fa ablak | m2 |
| 213 | FA-KOZ-ERK | Fa erkélyablak, közép | Fa ablak | m2 |
| 214 | AL-KOZ-BN | Alumínium nyílószárnyas ablak, közép | Alumínium ablak | m2 |
| 215 | AL-PRE-BN | Alumínium nyílószárnyas ablak, prémium | Alumínium ablak | m2 |
| 216 | AL-KOZ-FIX | Alumínium fix ablak, közép | Alumínium ablak | m2 |
| 217 | AL-PRE-FIX | Alumínium fix ablak, prémium | Alumínium ablak | m2 |
| 218 | AL-PRE-ERK | Alumínium erkélyablak, prémium | Alumínium ablak | m2 |
| 219 | FAAL-KOZ-BN | Fa-alu nyílószárnyas ablak, közép | Fa-alu ablak | m2 |
| 220 | FAAL-PRE-BN | Fa-alu nyílószárnyas ablak, prémium | Fa-alu ablak | m2 |
| 221 | FAAL-PRE-ERK | Fa-alu erkélyablak, prémium | Fa-alu ablak | m2 |
| 222 | TET-ALAP | Tetőtéri ablak, alap | Tetőtéri ablak | m2 |
| 223 | TET-KOZ | Tetőtéri ablak, közép | Tetőtéri ablak | m2 |
| 224 | TET-PRE | Tetőtéri ablak, prémium | Tetőtéri ablak | m2 |
| 225 | BEJ-MU-KOZ | Műanyag bejárati ajtó, közép | Bejárati ajtó | db |
| 226 | BEJ-FA-KOZ | Fa bejárati ajtó, közép | Bejárati ajtó | db |
| 227 | BEJ-FA-PRE | Fa bejárati ajtó, prémium | Bejárati ajtó | db |
| 228 | BEJ-AL-PRE | Alumínium bejárati ajtó, prémium | Bejárati ajtó | db |
| 229 | BEJ-FAAL-PRE | Fa-alu bejárati ajtó, prémium | Bejárati ajtó | db |
| 230 | TER-MU-NY | Műanyag nyíló teraszajtó, közép | Teraszajtó | m2 |
| 231 | TER-MU-TOLO | Műanyag toló teraszajtó, közép | Teraszajtó | m2 |
| 232 | TER-MU-EMEL | Műanyag emelő-toló teraszajtó, közép | Teraszajtó | m2 |
| 233 | TER-FAAL-EMEL | Fa-alu emelő-toló teraszajtó, prémium | Teraszajtó | m2 |
| 234 | BEL-ALAP | Beltéri ajtó, alap, tele | Beltéri ajtó | db |
| 235 | BEL-KOZ | Beltéri ajtó, közép, tele | Beltéri ajtó | db |
| 236 | BEL-PRE | Beltéri ajtó, prémium, tele | Beltéri ajtó | db |
| 237 | BEL-UVEG | Beltéri ajtó, közép, üvegezett | Beltéri ajtó | db |
| 238 | BEL-TOLO | Beltéri tolóajtó, közép | Beltéri ajtó | db |

### 5.2 Háló, redőny, beépítés

| Id | Cikkszám | Név | Kategória | Egység |
|---|---|---|---|---|
| 239 | HALO-FIX | Fix keretes szúnyogháló | Szúnyogháló | m2 |
| 240 | HALO-NYIT | Nyitható szúnyogháló | Szúnyogháló | m2 |
| 241 | HALO-ROL | Rolós szúnyogháló | Szúnyogháló | m2 |
| 242 | HALO-PLI | Pliszé szúnyogháló | Szúnyogháló | m2 |
| 243 | HALO-AJTO | Ajtószúnyogháló | Szúnyogháló | m2 |
| 244 | HALO-TET | Tetőtéri szúnyogháló | Szúnyogháló | m2 |
| 245 | RED-VAK-ALU | Vakolható redőny, alumínium léc | Redőny | m2 |
| 246 | RED-TOK-ALU | Külső tokos redőny, alumínium léc | Redőny | m2 |
| 247 | RED-RA-ALU | Ráépíthető redőny, alumínium léc | Redőny | m2 |
| 248 | RED-ELO-ALU | Előtét redőny, alumínium léc | Redőny | m2 |
| 249 | RED-VAK-MU | Vakolható redőny, műanyag léc | Redőny | m2 |
| 250 | RED-KEZI | Redőny kézi működtetés (gurtni vagy zsinór) | Redőny | m2 |
| 251 | RED-MOTOR | Redőnymotor | Redőny | db |
| 252 | RED-KAPCS | Redőnykapcsoló vagy távirányító | Redőny | db |
| 253 | PURHAB | Purhab nyílászáró beépítéshez | Beépítés | doboz |
| 254 | DUBEL-TOK | Tokrögzítő dübel | Beépítés | db |
| 255 | SZAL-BEL | Belső párafék / párazáró szalag | Beépítés | fm |
| 256 | SZAL-KUL | Külső páraáteresztő szalag | Beépítés | fm |
| 257 | TAKAR | Takaróléc | Beépítés | fm |
| 258 | KONY-BEL | Belső könyöklő | Könyöklő | fm |
| 259 | KONY-KUL | Külső könyöklő | Könyöklő | fm |
| 260 | VASAL-POT | Nyílászáró vasalat, pótlás | Vasalat | db |

**Anyagszám: 60** (201–260).

A kőműves `PARKANY` és `KUSZOB` nem nyílászáró anyag. A raktári `termekek` sorok nem forrásai ennek a törzsnek.

### 5.3 Árazás — mi marad árazatlan, mit lehet később forrásozni

**Első szállítás: mind a 60 anyag árazatlan.** A katalógus-SQL nem ír `szakagi_anyag_ar` sort.

**Később internetről, csak ha nettó + URL + dátum megvan, és az egység egyértelmű:**

- `PURHAB` — tüzép / barkács, doboz nettó, ha az ÁFA-jelleg olvasható
- `DUBEL-TOK` — db vagy doboz, doboznál egyértelmű db-átváltás kell
- `SZAL-BEL`, `SZAL-KUL` — fm vagy tekercs, tekercsnél fm-átváltás
- `TAKAR` — fm, ha a profil azonosítható
- `RED-KAPCS` — db, ha a típus egyszerű kapcsoló és a nettó ki van írva

Jelölt nyilvános helyek későbbi ellenőrzésre (árat most nem írunk): tüzép webshopok, ismert barkácsláncok, szalaggyártók adatlapjai. A kőműves kör tanulsága: a kiírt ár gyakran nem jelöli a nettó jelleget; ilyenkor árazatlan marad.

**Maradjon árazatlan, amíg nincs valódi nettó forrás vagy kézi ár:**

- minden ablak, tetőtéri, bejárat, terasz, beltéri (`MU-*` … `BEL-*`) — méret, szín, vasalat, üveg miatt m² vagy db listaár családi házra nem vehető át kitalálás nélkül; a gyártók többsége ajánlatot kér
- minden szúnyogháló — méretre készül
- redőnyszerkezet és motor — méret és típus függő
- könyöklő — anyag és mélység függő
- `VASAL-POT` — típusfüggő

Kézi ár a felhasználóé, és nyer. Begépelt tétel-egységár a kalkulációban végleges.

---

## 6. Átfedés a kőművessel

Ugyanarra a nyílásra a két szakág **más munkát** visz. Tilos ugyanazt a munkát mindkét kóddal felvenni.

| Kőműves kód | Kőműves munka | Nyílászáró, ami mellé kerülhet | Tilos összekeverni |
|---|---|---|---|
| KM-NYIL-BEFAL | Beépítés utáni kifalazás, hézag | Ablak / ajtó beépítve | A nyílászáró tétel nem tartalmaz kifalazást |
| KM-NYIL-UTOLAG | Utólagos nyílás falazott falban | Az új nyílászáró | A nyílászáró tétel nem vág nyílást |
| KM-ATH-E, KM-ATH-MON | Áthidaló | A nyílászáró a kész nyílásba | Áthidaló nem nyílászáró anyag |
| KM-PARKANY | Kő / falazott könyöklő, párkány | NY-KONY-BEL / NY-KONY-KUL, ha a nyílászáró szállítja | Egy nyíláson egy külső párkányelv, hacsak a kiírás két különbözőt kér |
| KM-KUSZOB | Kő / falazott küszöb | Bejárat vagy terasz saját küszöbe a termékben | KM-KUSZOB nem NY tétel |
| KM-VAK-KAVA | Káva vakolás, élvédő | Beépítés, RAL, takaróléc | Vakolás nem NY tétel |
| KM-FAL-* | Fal nyílással | A nyílászáró a kész nyílásba | A fal m² nyíláslevonása a kőműves soron van; a NY m² a nyílászáró saját felülete |

A kőműves katalógus megjegyzése ma is ezt mondja: nyílászáró termék nem része. Ez a kör a terméket és a beépítést hozza.

---

## 7. Megvalósítási lépések (később, nem ebben a körben)

A terv elfogadása után, tiszta vagy a kombi-munkától elválasztott `master` mellett:

1. **Explorer (kész, ez a terv).** Belépési pontok: `SzakagiTarolo.biztosit` / `komuvesKatalogusHaHianyzik`, `KalkulacioNormaFa`, `GipszArajanlatAblak.tetelFelvesz`, `GipszSzamitas` szakági ág, kőműves SQL-minta.
2. **Implementer — katalóguskapu.** `SZAKAG_NYILASZARO`. `nyilaszaroKatalogusHaHianyzik`: csak ha ennek a szakágnak nincs normája. Földmunka és kőműves kapu marad. A globális „üres törzs” kapuhoz nem nyúlunk vissza.
3. **Implementer — SQL.** `szakagi_nyilaszaro_katalogus.sql`: 60 anyag, 72 norma, kapcsolatok, órák indoklással. Ár-SQL első körben nincs.
4. **Implementer — UI igazítás.** `SzakagiAnyagPanel` combo: `SZAKAG_NYILASZARO`. Fa és tétel hozzáadása a meglévő úton. Külön képernyő nincs.
5. **Reviewer.** Raktárszétválasztás, földmunka és kőműves érintetlensége, óra×óradíj, árazatlan láthatóság, m² Méret 1×2, nincs Java seed, nincs második árazómotor, kőműves nyíláskódok nincsenek a NY SQL-ben.
6. **Lead.** `mvn test` / `mvn clean package`; utána a szokásos commit + push, ha a feladat kódváltozás. **Ez a mostani kör nem implementál.**

Érintett fájlok később:

- `src/main/resources/sql/szakagi_nyilaszaro_katalogus.sql` (új)
- `src/main/java/MunkaKezeles/szakagi/SzakagiAzon.java`
- `src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java`
- `src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java`
- `src/test/java/MunkaKezeles/szakagi/SzakagiNyilaszaroKatalogusTest.java` (új)
- `src/test/java/MunkaKezeles/szakagi/SzakagiRaktarSzeparacioTest.java`
- `src/test/java/MunkaKezeles/szakagi/SzakagiKomuvesKatalogusTest.java` — a fa első szintje bővül; a kőműves 53/27 szám marad

Nem érintendő: `GipszSzamitas` képletek, haszon, kedvezmény, óradíj; `termekek`; kőműves és földmunka katalógus-SQL tartalma; élő MySQL kézi írása (a kapu tölti induláskor).

---

## 8. Tesztek és elfogadás (később)

**Automatikus**

- Katalógus-SQL csak `szakagi_*` táblát ír; `termekek` / `eszkozok` / `termek_arak` / `gipsz_` nincs benne; `insert into szakagi_anyag_ar` nincs.
- Meglévő földmunka és kőműves mellett a nyílászáró betöltődik; második futás nem dupláz. Számok: 72 norma, 60 anyag, `szakag='Nyílászáró'`.
- Azonosítók: nyílászáró anyag és norma `id >= 201`; kőműves `id < 201` a saját sávjában marad.
- A fa első szintjén: Gipszkartonszerelés, Gépi földmunka, Kőműves, Nyílászáró; a nyílászáró alatt a tizenegy munkanem.
- `NY-MU-KOZ-BN` anyagsora független (`szakagiAnyagId`, `termekId` üres); árazatlan, amíg nincs ár.
- Számítás: óra = mennyiség × óra/egység; munkadíj = óra × óradíj; helyiség 0 óradíj → ajánlati díj; gipszszorzók = 1.
- m² ablak: Méret 1 × Méret 2. db bejárat: Méret 1, üresen 1. fm RAL: Méret 1.
- Árazatlan anyag: figyelmeztető szöveg tartalmazza az „árazatlan” szót; a fa csomópont árazatlan.
- Földmunka és kőműves meglévő tesztjei zöldek; `GF-*` és `KM-*` sorok száma változatlan.
- Nincs Java lista, amely nyílászáró anyagot vagy `NY-MU-KOZ-BN` normát szúr be.
- A NY SQL nem tartalmazza a `KM-NYIL-BEFAL`, `KM-PARKANY`, `KM-KUSZOB` kódokat tételként.

**Kézi elfogadás**

- Normák: Nyílászáró ág, tételre kattintva anyagnév + mennyiség.
- Tétel hozzáadása: nyílászáró sor a kalkulációba; árazatlan figyelmeztetés megjelenik; a tétel ettől még felvehető.
- Árazatlan anyag nem tűnik el; a fa piros a szakágon.
- Kőműves nyíláskódok a Kőműves ágon maradnak.
- Gépi földmunka és kőműves tételei megmaradnak.

---

## 9. Kockázatok és döntések (ajánlott alapértelmezés)

| Kérdés | Ajánlás |
|---|---|
| Szakág neve | `Nyílászáró` |
| Katalóguskapu | Szakáganként töltsön; a régi „üres törzs” kapu kihagyná. |
| Azonosítók | 201-től; földmunka és kőműves sáv érintetlen. |
| Alap ház | Műanyag közép bukó-nyíló; beltéri közép tele; redőny vakolható alu kézi; háló fix. |
| Minőség | Alap / közép / prémium sáv, gyártói SKU nélkül. |
| Egység | Ablak, háló, redőny, terasz: m². Bejárat, beltéri: db. RAL, könyöklő: fm. |
| m² nyíláslevonás | A NY sorra ne kerüljön gipszes nyílás. A mennyiség a nyílászáró felülete. |
| Segédóra | Nincs külön mező; a szakmunkásórában van, indoklással. |
| Beépítés | Hagyományos purhab az ablak/ajtó tételben. RAL külön fm. |
| Könyöklő | Kő: kőműves. Nyílászáró által szállított: NY-KONY-*. |
| Beltéri | Minimum ebben a szakágban, hogy a házajánlat teljes legyen. |
| Redőnykapu | Hatókörön kívül. |
| Ár | Első körben mind árazatlan. Kitalált internetes ár tilos. |
| Motoros redőny | Motor + kapcsoló a tételben. Ház villamos hálózata nem NY. |
| Egy óradíj | Nyílászáró helyiség saját díjat kaphat; 0 → ajánlati díj. |
| `kategoria` 80 karakter | A tizenegy munkanem belefér. |
| Párhuzamos kombi-munka | A nyílászáró implementáció ne keveredjen a kombi fájlokkal. |

Kockázat: a norma–anyag kapcsolat rossz id-re mutat, ha a nyílászáró a kőműves 101-es sávját használná. A 201-es sáv ezt elkerüli.  
Kockázat: m² nyíláslevonás, ha a felhasználó a nyílászáró sorra nyílást vesz fel — a mennyiség csökken. A tétel megjegyzése és a kézi elfogadás ezt kimondja.  
Kockázat: motor db/m² átlag (0,55) eltér a tényleges nyílásszámtól; a megjegyzés szerint a kiviteli darabszám felülírja, kézi mennyiséggel.  
Kockázat: méretre gyártott termék m² anyagára később sem jön egyetlen webshop-sorból; a kézi ár a rendes út.  
Kockázat: a fa névsor-rendezése a Felvonulást nem teszi első munkanemmé; ez a kőművesnél is így van, külön rendezőt nem írunk.

---

## 10. Hatókörön kívül

- Kőműves nyíláskörüli munka, áthidaló, káva, kő párkány, kő küszöb (meglévő KM tételek).
- Redőnykapu, garázskapu, kertkapu.
- Napellenző, zsaluzia, reluxa (ha később kell, külön kör).
- Homlokzati hőszigetelés, ablak körüli EPS kávázás mint hőszigetelő rendszer.
- Belső tetőtéri kibélelés, festés, mázolás.
- Teljes villanyszerelés; kaputelefon; okosotthon.
- Raktári `termekek` / `eszkoz_termekek` / `termek_arak`.
- Java seed, második árazómotor, haszon/kedvezmény/óradíj képlet módosítása.
- Élő MySQL kézi feltöltése ebben a tervező körben.
- Gyártói konfigurátor bekötése.

---

## 11. Nyitott kérdések

A felhasználó tervet kért, nem kérdőívet. A fenti alapértelmezésekkel a megvalósító dolgozhat. Csak ezeket érdemes később felülírni, ha a kiírás más:

1. Kell-e alu vagy fa-alu **alap** sáv? A terv szerint nem: családi háznál ezek közép vagy prémium.
2. A beltéri ajtó maradjon-e a Nyílászáró szakágban? A terv szerint igen, minimum öt tétellel.
3. A motor db/m² átlag helyett kell-e külön `NY-RED-MOTOR` db tétel? A terv a motoros m² tételbe teszi a motort; külön db tétel nincs, hogy a fa ne duplázzon.

---

## 12. Zárás

**Ez megvalósítási terv. A programkód, a katalógusfájlok és az adatbázis változatlan.** Nincs implementáció, nincs commit, nincs adatbázis-írás. A következő lépés a terv elfogadása után a szakágankénti SQL-kapu és a nyílászáró katalógus megírása, a földmunka, a kőműves és a folyamatban lévő kombi-felvonulás érintése nélkül.
