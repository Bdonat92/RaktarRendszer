-- 2027-01-02-i nyilvános bádogozás nettó árak.
-- Új anyag_id csak akkor kerül be, ha még nincs sora. Kézi árat nem ír felül.
-- Forrás: Tondach árjegyzék, érvényes 2026. december 7-től, nettó árak ÁFA nélkül.
-- Horganyzott csatorna és lefolyó, párkány, kémény, tetőablak, attika, orom: árazatlan.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 501, 2618, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Ereszcsatorna 333, 4 m, színes. Árjegyzék nettó 10472 Ft/db, ÁFA nélkül. Nettó fm=10472/4=2618. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=501);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 503, 3118.333333, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Lefolyócső d100, 3 m, színes. Árjegyzék nettó 9355 Ft/db, ÁFA nélkül. Nettó fm=9355/3. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=503);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 505, 1323, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Ereszkampó 333 L 30 cm. Árjegyzék nettó 1323 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=505);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 506, 7693, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Szeglet külső 333 90 fok. Árjegyzék nettó 7693 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=506);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 507, 3045, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Tölcséres betorkolló 333 d100. Árjegyzék nettó 3045 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=507);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 508, 1415, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Lefolyócső bilincs d100. Árjegyzék nettó 1415 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=508);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 509, 1782, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Véglemez gumis 333. Árjegyzék nettó 1782 Ft/db, ÁFA nélkül. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=509);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 511, 3767, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Koraflex alumínium kémény/falcsatlakozó szalag 280 mm x 5 fm. Árjegyzék nettó 18835 Ft/tekercs, ÁFA nélkül. Nettó fm=18835/5=3767. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=511);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 514, 8791, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Fém vápaelem normál vápához, 0,6x500 mm x 2 fm. Árjegyzék nettó 17582 Ft/db, ÁFA nélkül. Nettó fm=17582/2=8791. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=514);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 517, 2459.50, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Eresz cseppentőlemez 150 mm x 2 m. Árjegyzék nettó 4919 Ft/db, ÁFA nélkül. Nettó fm=4919/2=2459,50. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=517);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 518, 6678, 'HUF', 'm2', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Tondach_arjegyzek.pdf', '2027-01-02 18:10:00', 'Tondach / Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Táblalemez 1x2 m. Árjegyzék nettó 13356 Ft/db, ÁFA nélkül. Terület 2 m2. Nettó m2=13356/2=6678. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=518);
