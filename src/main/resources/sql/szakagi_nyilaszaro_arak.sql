-- 2027-01-02-i nyilvános nyílászáró nettó árak.
-- Új anyag_id csak akkor kerül be, ha még nincs sora. Kézi árat nem ír felül.
-- A korábbi OBI beltéri internetes árakat a nem áruházi dekor/MDF forrás cseréli, ha a sor még internetes és nem kézi.
-- Ablak, háló, redőny: ha a termékoldal megadja a nettó db árat és a pontos szélesség x magasságot, nettó m2 = nettó db / (szélesség m x magasság m).
-- Redőnyszerkezet, motor, külső könyöklő, pliszé és a hiányzó sávok árazatlanok, mert nincs használható nettó forrás.

UPDATE szakagi_anyag_ar SET
netto_egysegar=52913, penznem='HUF', egyseg='db',
forras_url='https://ajtonet.hu/belteri-ajtok/dekorfolias/milano-d-belteri-ajto/',
lekeres_ideje='2027-01-02 18:30:00', beszallito='Ajtó Net', afa_jelleg='nettó',
megjegyzes='Azonosított termék: Milano-D dekorfóliás beltéri ajtó, szabvány, átfogó tok, tele. Termékoldal nettó 52913 Ft/db + ÁFA, bruttó 67200 Ft. Nem áruházi ajtószaküzlet. A kategória tól-árát nem használtuk. Lekérés 2027-01-02.'
WHERE anyag_id=234 AND kezi=0 AND internetes=1 AND (forras_url LIKE '%obi.hu%' OR beszallito='OBI');

UPDATE szakagi_anyag_ar SET
netto_egysegar=67717, penznem='HUF', egyseg='db',
forras_url='https://ajtonet.hu/belteri-ajtok/cpl---laminalt/milano-belteri-ajto/',
lekeres_ideje='2027-01-02 18:30:00', beszallito='Ajtó Net', afa_jelleg='nettó',
megjegyzes='Azonosított termék: Milano CPL beltéri ajtó, tele. Termékoldal nettó 67717 Ft/db + ÁFA, bruttó 86000 Ft. Közép sáv: CPL. Nem áruházi ajtószaküzlet. Lekérés 2027-01-02.'
WHERE anyag_id=235 AND kezi=0 AND internetes=1 AND (forras_url LIKE '%obi.hu%' OR beszallito='OBI');

UPDATE szakagi_anyag_ar SET
netto_egysegar=84695, penznem='HUF', egyseg='db',
forras_url='https://ajtonet.hu/belteri-ajtok/dekorfolias/cremona-d-belteri-ajto/',
lekeres_ideje='2027-01-02 18:30:00', beszallito='Ajtó Net', afa_jelleg='nettó',
megjegyzes='Azonosított termék: Cremona-D dekorfóliás beltéri ajtó, tele, magasabb dekor vonal. Termékoldal nettó 84695 Ft/db + ÁFA, bruttó 107565 Ft. Prémium sávhoz dekorfóliás magasabb vonal. Nem áruházi ajtószaküzlet. Lekérés 2027-01-02.'
WHERE anyag_id=236 AND kezi=0 AND internetes=1 AND (forras_url LIKE '%obi.hu%' OR beszallito='OBI');

UPDATE szakagi_anyag_ar SET
netto_egysegar=93622, penznem='HUF', egyseg='db',
forras_url='https://www.tiszaajto.hu/premier-dekorfolias-belteri-ajto',
lekeres_ideje='2027-01-02 18:30:00', beszallito='Tisza Ajtó', afa_jelleg='nettó',
megjegyzes='Azonosított termék: Tisza Premier dekorfóliás beltéri ajtó üveg betétes Hydra. Termékkártya nettó 93622 Ft, bruttó 118900 Ft. Nem áruházi gyártói/szakkereskedői oldal. A kategória tól-árát nem használtuk. Lekérés 2027-01-02.'
WHERE anyag_id=237 AND kezi=0 AND internetes=1 AND (forras_url LIKE '%obi.hu%' OR beszallito='OBI');

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 201, 41698.009051, 'HUF', 'm2', 'https://www.obi.hu/muanyag-nyilaszarok/muanyag-ablak-88-cm-x-118-cm-jobbos-feher/p/4087110', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Műanyag ablak 88x118 cm jobbos fehér, 4 légkamrás, 60 mm, 4-16-4 Ug=1.2, bukó-nyíló. Oldal bruttó 54990 Ft, Áfával növelt, Áfa 27%. Nettó db=54990/1.27=43299.212598. Méret 0.88x1.18 m, terület 1.0384 m2. Nettó m2=43299.212598/1.0384. Alap sáv. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=201);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 203, 62929.946738, 'HUF', 'm2', 'https://www.obi.hu/muanyag-nyilaszarok/pvc-ablak-feher-88-cm-x-118-cm-b-ny-jobb-3-retegu-ueveg/p/5070107', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: PVC ablak fehér 88x118 cm B-NY jobb 3 rétegű üveg, 6 légkamrás 81 mm CanDo Deluxe Iso Plus, Uw 0.9. Oldal bruttó 82990 Ft, Áfával növelt, Áfa 27%. Nettó db=82990/1.27=65346.456693. Méret 0.88x1.18 m, terület 1.0384 m2. Nettó m2=65346.456693/1.0384. Közép sáv. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=203);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 204, 70286.973057, 'HUF', 'm2', 'https://www.obi.hu/muanyag-nyilaszarok/pvc-feluelvilagito-ablak-fix-98-cm-x-48-cm/p/3927811', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: PVC felülvilágító ablak fix 98x48 cm, 6 légkamrás, Ug=1.1, nem nyitható. Oldal bruttó 41990 Ft, Áfával növelt, Áfa 27%. Nettó db=41990/1.27=33062.992126. Méret 0.98x0.48 m, terület 0.4704 m2. Nettó m2=33062.992126/0.4704. Közép fix, kis felülvilágító minta. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=204);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 207, 52477.665051, 'HUF', 'm2', 'https://www.obi.hu/muanyag-nyilaszarok/pvc-erkelyajto-feher-88-cm-x-208-cm-b-ny-jobb-3-retegu-ueveg/p/5070222', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: PVC erkélyajtó fehér 88x208 cm B-NY jobb 3 rétegű üveg, 6 légkamrás 81 mm CanDo Deluxe Iso Plus, Uw 0.9, bukó-nyíló. Oldal bruttó 121990 Ft, Áfával növelt, Áfa 27%. Nettó db=121990/1.27=96055.118110. Méret 0.88x2.08 m, terület 1.8304 m2. Nettó m2=96055.118110/1.8304. Közép erkély. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=207);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 209, 73264.800233, 'HUF', 'm2', 'https://www.obi.hu/faablakok/borovi-fa-ablak-balos-buko-nyilo-90-cm-x-120-cm/p/3924008', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Borovi fa ablak balos bukó-nyíló 90x120 cm, Delta-Therm 68, DSP üveg. Oldal bruttó 100490 Ft, Áfával növelt, Áfa 27%. Nettó db=100490/1.27=79125.984252. Méret 0.90x1.20 m, terület 1.08 m2. Nettó m2=79125.984252/1.08. Alap fa. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=209);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 213, 74569.845436, 'HUF', 'm2', 'https://www.obi.hu/teraszajtok/borovi-fa-erkelyajto-90-cm-x-210-cm/p/3924024', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Borovi fa erkélyajtó 90x210 cm, rétegragasztott, 68-as EURO falcos, bukó-nyíló jobbos. Oldal bruttó 178990 Ft, Áfával növelt, Áfa 27%. Nettó db=178990/1.27=140937.007874. Méret 0.90x2.10 m, terület 1.89 m2. Nettó m2=140937.007874/1.89. Közép fa erkély. Az üvegrétegszám a termékoldalon nincs kiírva. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=213);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 222, 74419.885911, 'HUF', 'm2', 'https://www.obi.hu/tetoablakok/wertplus-tetoablak-fa-m6a-78-cm-x-118-cm/p/2808038', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: WertPLUS tetőablak fa M6A 78x118 cm, hőátbocsátás 1.1 W/m2K. Oldal bruttó 86990 Ft, Áfával növelt, Áfa 27%. Nettó db=86990/1.27=68496.062992. Átváltás a termékcím szerinti 0.78x1.18 m mérettel, terület 0.9204 m2. Nettó m2=68496.062992/0.9204. A műszaki tábla külső mérete 80x124 cm. Alap tető. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=222);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 223, 97336.390643, 'HUF', 'm2', 'https://www.obi.hu/tetoablakok/velux-tetoteri-ablak-gzl-mk08-78-cm-x-140-cm-also-kilincs/p/3983640', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: VELUX GZL MK08 78x140 cm alsó kilincs, Ug=1.0, Uw=1.3. Oldal bruttó 134990 Ft, Áfával növelt, Áfa 27%. Nettó db=134990/1.27=106291.338583. Méret 0.78x1.40 m, terület 1.092 m2. Nettó m2=106291.338583/1.092. Közép tető. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=223);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 224, 115362.983473, 'HUF', 'm2', 'https://www.obi.hu/tetoablakok/velux-gll-tetoteri-ablak-also-kilinccsel-haromretegu-ueveggel-78-cm-x-140-cm/p/3983681', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: VELUX GLL 78x140 cm alsó kilincs, háromrétegű üveg, Ug=0.6, Uw=1.1. Oldal bruttó 159990 Ft, Áfával növelt, Áfa 27%. Nettó db=159990/1.27=125976.377953. Méret 0.78x1.40 m, terület 1.092 m2. Nettó m2=125976.377953/1.092. Prémium tető. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=224);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 225, 78732, 'HUF', 'db', 'https://www.obi.hu/bejarati-ajtok/pvc-bejarati-ajto-ibiza-jobbos-98-cm-x-208-cm/p/3084225', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: PVC bejárati ajtó Ibiza jobbos 98x208 cm, 6 légkamrás CanDo. Oldal nettó 78732 Ft/db, bruttó 99990 Ft, Áfa 27%. Zárbetét nincs a csomagban. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=225);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 226, 199205, 'HUF', 'db', 'https://www.obi.hu/bejarati-ajtok/borovi-fenyo-kuelteri-bejarati-ajto-100-cm-x-210-cm/p/1899251', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Borovi fenyő kültéri bejárati ajtó 100x210 cm, rétegragasztott. Oldal nettó 199205 Ft/db, bruttó 252990 Ft, Áfa 27%. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=226);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 230, 52477.665051, 'HUF', 'm2', 'https://www.obi.hu/muanyag-nyilaszarok/pvc-erkelyajto-feher-88-cm-x-208-cm-b-ny-jobb-3-retegu-ueveg/p/5070222', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: PVC erkélyajtó fehér 88x208 cm B-NY jobb 3 rétegű üveg, 6 légkamrás 81 mm CanDo Deluxe Iso Plus, Uw 0.9, bukó-nyíló. Oldal bruttó 121990 Ft, Áfával növelt, Áfa 27%. Nettó db=121990/1.27=96055.118110. Méret 0.88x2.08 m, terület 1.8304 m2. Nettó m2=96055.118110/1.8304. Közép műanyag nyíló teraszajtó. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=230);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 234, 52913, 'HUF', 'db', 'https://ajtonet.hu/belteri-ajtok/dekorfolias/milano-d-belteri-ajto/', '2027-01-02 18:30:00', 'Ajtó Net', 'nettó', 0, 1,
'Azonosított termék: Milano-D dekorfóliás beltéri ajtó, szabvány, átfogó tok, tele. Termékoldal nettó 52913 Ft/db + ÁFA, bruttó 67200 Ft. Nem áruházi ajtószaküzlet. A kategória tól-árát nem használtuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=234);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 235, 67717, 'HUF', 'db', 'https://ajtonet.hu/belteri-ajtok/cpl---laminalt/milano-belteri-ajto/', '2027-01-02 18:30:00', 'Ajtó Net', 'nettó', 0, 1,
'Azonosított termék: Milano CPL beltéri ajtó, tele. Termékoldal nettó 67717 Ft/db + ÁFA, bruttó 86000 Ft. Közép sáv: CPL. Nem áruházi ajtószaküzlet. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=235);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 236, 84695, 'HUF', 'db', 'https://ajtonet.hu/belteri-ajtok/dekorfolias/cremona-d-belteri-ajto/', '2027-01-02 18:30:00', 'Ajtó Net', 'nettó', 0, 1,
'Azonosított termék: Cremona-D dekorfóliás beltéri ajtó, tele, magasabb dekor vonal. Termékoldal nettó 84695 Ft/db + ÁFA, bruttó 107565 Ft. Prémium sávhoz dekorfóliás magasabb vonal. Nem áruházi ajtószaküzlet. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=236);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 237, 93622, 'HUF', 'db', 'https://www.tiszaajto.hu/premier-dekorfolias-belteri-ajto', '2027-01-02 18:30:00', 'Tisza Ajtó', 'nettó', 0, 1,
'Azonosított termék: Tisza Premier dekorfóliás beltéri ajtó üveg betétes Hydra. Termékkártya nettó 93622 Ft, bruttó 118900 Ft. Nem áruházi gyártói/szakkereskedői oldal. A kategória tól-árát nem használtuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=237);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 238, 78661, 'HUF', 'db', 'https://www.unicspot.hu/country-fa-toloajto-feher', '2027-01-02 18:30:00', 'Unic Spot', 'nettó', 0, 1,
'Azonosított termék: Country fa tolóajtó fehér, 3.5 cm MDF ajtólap PVC fólia bevonattal, görgős fali konzol, méret 213x96.5x3.5 cm. Oldal 99900 Ft, 78661 Ft + ÁFA. Nem OBI/Praktiker/Bauhaus. Közép toló. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=238);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 239, 9400.699913, 'HUF', 'm2', 'https://www.obi.hu/keretes-szunyoghalo/obi-aluminium-keretes-szunyoghalo-ablakokhoz-120-cm-x-150-cm-feher/p/3748167', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: OBI alumínium keretes szúnyogháló ablakokhoz 120x150 cm fehér. Oldal bruttó 21490 Ft, Áfával növelt, Áfa 27%. Nettó db=21490/1.27=16921.259843. Méret 1.20x1.50 m, terület 1.80 m2. Nettó m2=16921.259843/1.80. Fix keretes. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=239);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 241, 16727.362205, 'HUF', 'm2', 'https://www.obi.hu/rolos-szunyoghalo/obi-aluminium-ablakrolo-feher-160-cm-x-100-cm-x-4-5-cm/p/2784593', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: OBI alumínium ablakroló fehér 160x100x4.5 cm, rolós szúnyogháló. Oldal bruttó 33990 Ft, Áfával növelt, Áfa 27%. Nettó db=33990/1.27=26763.779528. Méret 1.60x1.00 m, terület 1.60 m2. Nettó m2=26763.779528/1.60. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=241);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 243, 9152.169932, 'HUF', 'm2', 'https://www.obi.hu/keretes-szunyoghalo/obi-aluminium-keretes-szunyoghalo-ajtokhoz-100-cm-x-215-cm-feher/p/3748225', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: OBI alumínium keretes szúnyogháló ajtókhoz 100x215 cm fehér. Oldal bruttó 24990 Ft, Áfával növelt, Áfa 27%. Nettó db=24990/1.27=19677.165354. Átváltás a termékcím szerinti 1.00x2.15 m mérettel, terület 2.15 m2. Nettó m2=19677.165354/2.15. A műszaki tábla csomagolási mérete eltér. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=243);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 244, 2694.506937, 'HUF', 'm2', 'https://www.obi.hu/szunyoghalo-ablakra/tesa-szunyoghalo-tetoablakokhoz-feher-140-cm-x-120-cm/p/4083812', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: tesa szúnyogháló tetőablakokhoz fehér 140x120 cm. Oldal bruttó 5749 Ft, Áfával növelt, Áfa 27%. Nettó db=5749/1.27=4526.771654. Átváltás a termékcím szerinti 1.40x1.20 m mérettel, terület 1.68 m2. Nettó m2=4526.771654/1.68. A műszaki tábla csomagolási mérete eltér. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=244);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 252, 2440, 'HUF', 'db', 'https://www.obi.hu/redony-alkatreszek/mentavill-redonynyomokapcsolo-ton-feher/p/2802536', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Mentavill redőnynyomókapcsoló Ton fehér. Oldal nettó 2440 Ft/db, bruttó 3099 Ft, Áfa 27%. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=252);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 253, 2361, 'HUF', 'doboz', 'https://www.obi.hu/purhabok/purhab-750-ml/p/1813633', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Purhab 750 ml, Soudal, nyílászáróhoz. Oldal nettó 2361 Ft/doboz, bruttó 2999 Ft, Áfa 27%. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=253);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 254, 577.333333, 'HUF', 'db', 'https://www.obi.hu/tiplik/fischer-ablaktokduebel-f-10-m-152-k-6-db/p/1101815', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Fischer ablaktokdübel F 10 M 152 K, 6 db. Csomag nettó 3464 Ft, bruttó 4399 Ft, Áfa 27%. Nettó db=3464/6. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=254);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 255, 642.766667, 'HUF', 'fm', 'https://www.obi.hu/muanyag-nyilaszarok/sws-vario-extra-szalag-70-mm-x-30-m/p/5422357', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: SWS Vario Extra szalag 70 mm x 30 m, bel- és kültéren, RAL. Tekercs nettó 19283 Ft, bruttó 24490 Ft, Áfa 27%. Nettó fm=19283/30. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=255);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 256, 642.766667, 'HUF', 'fm', 'https://www.obi.hu/muanyag-nyilaszarok/sws-vario-extra-szalag-70-mm-x-30-m/p/5422357', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: SWS Vario Extra szalag 70 mm x 30 m, páraáteresztő, bel- és kültéren. Tekercs nettó 19283 Ft, bruttó 24490 Ft, Áfa 27%. Nettó fm=19283/30. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=256);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 257, 536.363636, 'HUF', 'fm', 'https://www.obi.hu/ablaktartozekok/feher-pvc-takarolec-50x1-3-mm-220-cm-hosszu/p/5377742', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Fehér PVC takaróléc 50x1,3 mm, 220 cm, ajtó és ablak hézag. Szál nettó 1180 Ft, bruttó 1499 Ft, Áfa 27%. Nettó fm=1180/2.20. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=257);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 258, 7873, 'HUF', 'fm', 'https://www.obi.hu/ablakparkanyok/kaindl-ablakparkany-20-cm-x-1-8-cm-tibur-max-hossz-4-1-m-meteraru/p/4671129', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Kaindl ablakpárkány 20x1,8 cm Tibur méteráru, beltér. Oldal nettó 7873 Ft/m, bruttó 9999 Ft/m, Áfa 27%. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=258);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 260, 1180.314961, 'HUF', 'db', 'https://www.obi.hu/ablaktartozekok/ablakkilincs-muanyag-feher/p/4087383', '2027-01-02 18:30:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Ablakkilincs műanyag fehér, PVC, szabványos ablakhoz. Oldal bruttó 1499 Ft, Áfával növelt, Áfa 27%. Nettó db=1499/1.27. Vasalatpótlás azonosított ablakkilincs mintája. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=260);
