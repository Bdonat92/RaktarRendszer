-- 2027-01-02-i nyilvános tetőfedés nettó árak.
-- Új anyag_id csak akkor kerül be, ha még nincs sora. Kézi árat nem ír felül.
-- Betoncserép közép: Terrán Danubia ColorSystem, Bodrogi nettó+bruttó.
-- Betoncserép prémium: Bramac Római Merito Plus, Bodrogi nettó 472 Ft/db, a lap 10 db/tető m2.
-- Kerámia: Tondach árjegyzék 2026. december 7-től, nettó. A 2025-ös BMI lista nem friss, nem használt.
-- Kúp és szegély: Terrán Bodrogi, mert az alap ház betoncserép, és a lap nettót+bruttót ír. Tondach kerámia gerinc nem kevert átlag.
-- Alap betoncserép, fémcserép, trapézlemez, fémcsavar: árazatlan.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 402, 343, 'HUF', 'db', 'https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543371-terran-danubia-alapcserep-colorsystem-tegla', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Terrán Danubia Alapcserép ColorSystem tégla. Termékoldal nettó 343 Ft/db, bruttó 435 Ft. Közép sáv, alapértelmezett új ház. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=402);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 403, 472, 'HUF', 'db', 'https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-263088-bramac-romai-merito-plus-alapcserep-barna', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Bramac Római Merito Plus alapcserép barna. Termékoldal nettó 472 Ft/db, bruttó 599 Ft. A lap 10 db/tető m2-t ír. Prémium betoncserép jelölt, mert a nettó db ár magasabb a közép Danubiánál. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=403);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 404, 735, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Contiton 9 Natur téglavörös alapcserép. Árjegyzék érvényes 2026. december 7-től, nettó 735 Ft/db, ÁFA nélkül. 9,2 db/m2. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=404);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 405, 735, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Twiston 9 Natur téglavörös alapcserép. Árjegyzék érvényes 2026. december 7-től, nettó 735 Ft/db, ÁFA nélkül. 9,2 db/m2. Közép kerámia sáv. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=405);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 406, 908, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Twiston 9 FusionProtect, árjegyzék szerinti 908 Ft/db oszlop. Árjegyzék érvényes 2026. december 7-től, nettó, ÁFA nélkül. Prémium kerámia sáv. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=406);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 407, 536, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Pilis Max ívesvágású Natur alapcserép. Árjegyzék nettó 536 Ft/db, ÁFA nélkül. 17,9 db/m2. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=407);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 410, 2779, 'HUF', 'db', 'https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543375-terran-danubia-kupcserep-colorsystem-tegla', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Terrán Danubia Kúpcserép ColorSystem tégla. Termékoldal nettó 2779 Ft/db, bruttó 3529 Ft. Egy forrás: az alap ház betoncserép, a lap nettót és bruttót ír. A Tondach hornyolt gerinc árát nem átlagoltuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=410);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 411, 2716, 'HUF', 'db', 'https://ujhazbodrogi.hu/epitoanyag/tetofedes/uh-543374-terran-danubia-szegelycserep-bal-colorsystem-tegla', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Terrán Danubia Szegélycserép bal ColorSystem tégla. Termékoldal nettó 2716 Ft/db, bruttó 3449 Ft. Egy forrás: az alap ház betoncserép. A Tondach szegő árát nem átlagoltuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=411);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 412, 4373, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Twiston 9 szellőzőcserép Natur. Árjegyzék nettó 4373 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=412);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 413, 644, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Fém hófogó Twiston 9 tetőcserepekhez D87-380, piros. Árjegyzék nettó 644 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=413);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 414, 12327, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Univerzális hófogórács garnitúra 3000x200 mm. Árjegyzék nettó 36981 Ft/garnitúra, ÁFA nélkül. Nettó fm=36981/3=12327. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=414);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 415, 45072, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: FINESTRA Professional tetőkibúvó ablak 450x550 mm, piros. Árjegyzék nettó 45072 Ft/db, ÁFA nélkül. Nem tetőtéri ablak. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=415);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 416, 667, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Fésűs eresz szellőzőelem profilos cserepekhez, 1 fm. Árjegyzék nettó 667 Ft/fm, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=416);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 417, 3090, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Alumínium ECO Plus gerincszalag 280 mm x 5 fm. Árjegyzék nettó 15450 Ft/tekercs, ÁFA nélkül. Nettó fm=15450/5=3090. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=417);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 418, 149, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Gerinccseréprögzítő kapocs hornyolt gerinchez. Árjegyzék nettó 149 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=418);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 419, 141, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Univerzális viharkapocs sajtolt cseréphez 30x50 mm tetőléc. Árjegyzék nettó 141 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=419);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 420, 28548, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Univerzális járórács garnitúra 400x250 mm, fejhornyos cserepekhez. Árjegyzék nettó 28548 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=420);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 421, 33116, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Biztosító kampó TSDH, piros. Árjegyzék nettó 33116 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=421);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 422, 405, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Vápatömítő 60 mm x 1 fm. Árjegyzék nettó 405 Ft/fm, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=422);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 424, 13373, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Hornyolt kezdő gerinccserép 17 cm, Natur. Árjegyzék nettó 13373 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=424);
