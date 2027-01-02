-- 2027-01-02-i nyilvános ács nettó árak.
-- Új anyag_id csak akkor kerül be, ha még nincs sora. Kézi árat nem ír felül.
-- Fólia: Bodrogi Strotex V, mert a termékoldal m2 nettót és bruttót is kiír. Tondach FOL N nem kevert átlag.
-- Párazáró: Bodrogi BB Reflex, mert a termékoldal nettót és bruttót is kiír. Tondach VAPOUR STOP nem kevert átlag.
-- Szerkezeti fenyő, ellenléc, deszka, védőszer, szeg, kapocs: árazatlan, nincs azonosított nettó egység.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 309, 255.75, 'HUF', 'fm', 'https://ujhazbodrogi.hu/epitoanyag/faaruk/epuletfak/bb-020311-fenyo-fureszaru-bramac-tetolec-csereplec-30x50mm-4-fm', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Fenyő fűrészáru Bramac tetőléc cserépléc 30x50mm 4 fm. Termékoldal nettó 1023 Ft/szál, bruttó 1299 Ft. Nettó fm=1023/4=255,75. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=309);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 312, 2721.28, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/faaruk/osb-lapok/uh-528176-falco-osb-3-lap-egyenes-el-2500x1250x18-mm', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Falco OSB-3 lap egyenes él 2500x1250x18 mm. Termékoldal nettó 8504 Ft/tábla, bruttó 10800 Ft. Terület 2,50x1,25=3,125 m2. Nettó m2=8504/3,125=2721,28. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=312);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 316, 338, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/foliak-szovetek/foliak-filcek/uh-749940-bb-strotex-v-paraatereszto-tetofolia--135-gm2--15-x-50-m', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: BB Strotex V páraáteresztő tetőfólia 135 g/m2, 1,5x50 m. Termékoldal nettó 338 Ft/m2, bruttó 429 Ft. Egy forrás: a kereskedői lap m2 nettót ír. A Tondach FOL N 75 m2 tekercs árát nem átlagoltuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=316);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 317, 166.78, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/foliak-szovetek/foliak-filcek/uh-001520-bb-reflex-hotukros-parazaro-folia-120-cm-50-m2tekercs', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: BB Reflex hőtükrös párazáró fólia 120 cm, 50 m2 tekercs. Termékoldal nettó 8339 Ft/tekercs, bruttó 10590 Ft. Nettó m2=8339/50=166,78. Egy forrás: a kereskedői lap nettót és bruttót ír. A Tondach VAPOUR STOP árát nem átlagoltuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=317);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 318, 263.84, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Univerzális ragasztószalag átlapolások lezárásához, 60 mm x 25 m, cikkszám 6180006. Árjegyzék nettó 6596 Ft/tekercs, ÁFA nélkül. Nettó fm=6596/25=263,84. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=318);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 319, 3456.721311, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/kozetgyapotok/uh-702981-rockwool-multirock-super-kozetgyapot-lemez-100x61x15-cm-305-m2cs', '2027-01-02 18:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Rockwool Multirock Super kőzetgyapot lemez 100x61x15 cm, 3,05 m2/cs. Termékoldal nettó 10543 Ft/csomag, bruttó 13390 Ft. Nettó m2=10543/3,05. 15 cm, a katalógus alapvastagsága. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=319);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 324, 2779, 'HUF', 'doboz', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Multi-Fix fóliaragasztó 290 ml, cikkszám 6180005. Árjegyzék nettó 2779 Ft/db, ÁFA nélkül. Egység: doboz/kartus. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=324);
