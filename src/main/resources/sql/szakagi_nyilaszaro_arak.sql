-- 2027-01-02-i nyilvános nyílászáró nettó árak. Csak hiányzó anyag_id sor kerül be.
-- Kézi vagy már rögzített árat nem ír felül. Ablak, háló, redőnyszerkezet, motor, külső könyöklő árazatlan.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 225, 78732, 'HUF', 'db', 'https://www.obi.hu/bejarati-ajtok/pvc-bejarati-ajto-ibiza-jobbos-98-cm-x-208-cm/p/3084225', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: PVC bejárati ajtó Ibiza jobbos 98x208 cm, 6 légkamrás CanDo. Oldal nettó 78732 Ft/db, bruttó 99990 Ft, Áfa 27%. Zárbetét nincs a csomagban. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=225);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 226, 199205, 'HUF', 'db', 'https://www.obi.hu/bejarati-ajtok/borovi-fenyo-kuelteri-bejarati-ajto-100-cm-x-210-cm/p/1899251', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Borovi fenyő kültéri bejárati ajtó 100x210 cm, rétegragasztott. Oldal nettó 199205 Ft/db, bruttó 252990 Ft, Áfa 27%. Oldal dátum nélkül, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=226);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 234, 55110, 'HUF', 'db', 'https://www.obi.hu/belteri-ajtok/belteri-ajto-patras-festett-ajtolappal-es-dekorfoliazott-gerebtokkal-73-x-207-cm/p/4983730', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Beltéri ajtó Patras, festett HDF lap és dekorfóliázott tok, 73x207 cm, tele. Oldal nettó 55110 Ft/db, bruttó 69990 Ft, Áfa 27%. Kilincs nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=234);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 235, 64559, 'HUF', 'db', 'https://www.obi.hu/belteri-ajtok/tarra-feher-belteri-dekorfolias-mdf-ajto-7-cm-es-blokk-tokkal-88-cm-x-207-cm/p/4738365', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Tarra fehér dekorfóliás MDF ajtó szett blokk tokkal, 88x207 cm, tele. Oldal nettó 64559 Ft/db, bruttó 81990 Ft, Áfa 27%. Kilincs nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=235);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 236, 58260, 'HUF', 'db', 'https://www.obi.hu/belteri-ajtok/radex-belteri-toemoerfenyo-ajto-8p-jobbos-90-cm-x-210-cm/p/4058491', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Radex beltéri tömörfenyő ajtó 8P jobbos 90x210 cm, 8 cm tokkal. Oldal nettó 58260 Ft/db, bruttó 73990 Ft, Áfa 27%. Kilincs és küszöb nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=236);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 237, 64559, 'HUF', 'db', 'https://www.obi.hu/belteri-ajtok/tisza-uevegbetetes-pezsgoszuerke-belteri-dekorfolias-mdf-ajto-7-cm-es-blokk-tokkal/p/4738506', '2027-01-02 18:00:00', 'OBI', 'nettó', 0, 1,
'Azonosított termék: Tisza üvegbetétes dekorfóliás MDF ajtó 7 cm blokk tokkal, 88x207 cm. Oldal nettó 64559 Ft/db, bruttó 81990 Ft, Áfa 27%. Kilincs nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=237);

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
