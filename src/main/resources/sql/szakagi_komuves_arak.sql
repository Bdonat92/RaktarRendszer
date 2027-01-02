-- 2027-01-02-i nyilvános kőműves nettó árak. Csak hiányzó anyag_id sor kerül be.
-- Kézi vagy már rögzített árat nem ír felül. Mixerbeton, zsaludeszka, élvédő, kémény, párkány, küszöb árazatlan.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 104, 370.798898, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/vasanyagok/uh-113248-betonacel-b500b-14-mm-x-6-m', '2027-01-02 17:30:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Betonacél B500B 14 mm x 6 m. Nettó ár 2692 Ft/db, Nettó súly 7.26 kg. Átváltás: 2692/7.26. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=104);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 105, 369.166667, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/vasanyagok/uh-113186-hegesztett-sikhalo-b500a-6x5000x2150x150x150-mm', '2027-01-02 17:30:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Hegesztett síkháló B500A 6x5000x2150x150x150 mm. Nettó ár 11961 Ft/db, Nettó súly 32.4 kg. Átváltás: 11961/32.4. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=105);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 107, 670, 'HUF', 'db', 'https://leier.hu/uploads/files/Arlista-magasepites-2026-6981a1daebe63.pdf', '2027-01-02 17:30:00', 'Leier Hungária Kft.', 'nettó', 0, 1,
'Azonosított termék: Leier Zsaluzóelem ZS 20, 20x50x23. Nettó egységár 670 Ft/db. Árlista érvényes 2026. január 1-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=107);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 108, 870, 'HUF', 'db', 'https://leier.hu/uploads/files/Arlista-magasepites-2026-6981a1daebe63.pdf', '2027-01-02 17:30:00', 'Leier Hungária Kft.', 'nettó', 0, 1,
'Azonosított termék: Leier Zsaluzóelem ZS 30, 30x50x23. Nettó egységár 870 Ft/db. Árlista érvényes 2026. január 1-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=108);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 109, 719, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH 30 N+F neo. Nettó listaár 719 Ft/db. Árjegyzék érvényes 2026. december 7-től. A listaár a norma szerinti kötőanyag árát is tartalmazza. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=109);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 110, 982, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH 38 N+F. Nettó listaár 982 Ft/db. Árjegyzék érvényes 2026. december 7-től. A listaár a norma szerinti kötőanyag árát is tartalmazza. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=110);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 111, 1113, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH 25 N+F neo. Nettó listaár 1113 Ft/db. Árjegyzék érvényes 2026. december 7-től. A listaár a norma szerinti kötőanyag árát is tartalmazza. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=111);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 112, 661, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH 10 N+F neo, 50x10x23,8. Nettó listaár 661 Ft/db. Árjegyzék érvényes 2026. december 7-től. A listaár a norma szerinti kötőanyag árát is tartalmazza. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=112);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 113, 1787, 'HUF', 'db', 'https://ujhazbodrogi.hu/epitoanyag/szerkezetepites/ytong/uh-002099-xella-ytong-classic-gt-falazoelem-600x200x300-mm-40-dbrkl', '2027-01-02 17:30:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Xella Ytong Classic GT Falazóelem 600x200x300 mm. Nettó ár 1787 Ft/db. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=113);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 114, 590, 'HUF', 'db', 'https://ujhazbodrogi.hu/epitoanyag/szerkezetepites/ytong/uh-001982-xella-ytong-pve-valaszfalelem-600x200x100-mm-120-dbrkl', '2027-01-02 17:30:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Xella Ytong Pve Válaszfalelem 600x200x100 mm. Nettó ár 590 Ft/db. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=114);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 115, 474, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: Nagyszilárdságú tömör tégla 25x12x6,5. Nettó listaár 474 Ft/db. Árjegyzék érvényes 2026. december 7-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=115);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 116, 51.075, 'HUF', 'kg', 'https://teglacentrum.hu/baumit-falazohabarcs-30-40kg-mauermortel-rt3-14546', '2027-01-02 17:30:00', 'Hufbau Téglacentrum Pécs', 'nettó', 0, 1,
'Azonosított termék: Baumit Falazóhabarcs MM30 40 kg. A bolt 2043 Ft + ÁFA zsákárat közölt. Átváltás: 2043/40. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=116);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 117, 103.16, 'HUF', 'kg', 'https://teglacentrum.hu/cemix-m5-poren-porusbeton-ragaszto-hf-25-kg', '2027-01-02 17:30:00', 'Hufbau Téglacentrum Pécs', 'nettó', 0, 1,
'Azonosított termék: Cemix M5 Poren pórusbeton ragasztó 25 kg. A bolt 2579 Ft + ÁFA zsákárat közölt. Átváltás: 2579/25. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=117);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 118, 4501, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH A-12 áthidaló 150. Nettó listaár 4501 Ft/db. Árjegyzék érvényes 2026. december 7-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=118);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 119, 3363.25, 'HUF', 'fm', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH Födémgerenda F 400. Nettó listaár 13453 Ft/db, elemhossz 400 cm. Átváltás: 13453/4. Árjegyzék érvényes 2026. december 7-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=119);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 120, 724, 'HUF', 'db', 'https://www.wienerberger.hu/content/dam/wienerberger/hungary/marketing/documents-magazines/brochures/Porotherm_arjegyzek.pdf', '2027-01-02 17:30:00', 'Wienerberger', 'nettó', 0, 1,
'Azonosított termék: PTH 60/17 béléstest. Nettó listaár 724 Ft/db. Árjegyzék érvényes 2026. december 7-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=120);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 121, 84.68, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/zsakos-esztrich-cement-beton-vakolat-habarcs-mesz-gips/falazohabarcs-vakolat-mesz/uh-528048-baumit-uni-kezi-vakolat-uniputz-25-kg-1200-kgraklap', '2027-01-02 17:30:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Baumit Uni Kézi vakolat (Uniputz) 25 kg. Nettó ár 2117 Ft/zsák. Átváltás: 2117/25. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=121);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 122, 86.3, 'HUF', 'kg', 'https://teglacentrum.hu/baumit-gv-35-kulso-gepi-vakolat-mpa35-40kg-rt1t3-14552', '2027-01-02 17:30:00', 'Hufbau Téglacentrum Pécs', 'nettó', 0, 1,
'Azonosított termék: Baumit MPA 35 külső gépi vakolat 40 kg. A bolt 3452 Ft + ÁFA zsákárat közölt. Átváltás: 3452/40. Az MPI 25 belső vakolat, ezért nem ez került be. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=122);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 123, 97.825, 'HUF', 'kg', 'https://teglacentrum.hu/cemix-labazati-alapvakolat-sockelputz-40kg-14486', '2027-01-02 17:30:00', 'Hufbau Téglacentrum Pécs', 'nettó', 0, 1,
'Azonosított termék: Cemix lábazati alapvakolat SOCKELPUTZ 40 kg. A bolt 3913 Ft + ÁFA zsákárat közölt. Átváltás: 3913/40. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=123);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 128, 51.95, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/zsakos-esztrich-cement-beton-vakolat-habarcs-mesz-gips/esztrich-beton-cement/uh-006897-baumit-esztrich-e225-40-kg', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Baumit Esztrich E225 40 kg. Termékoldal nettó 2078 Ft/zsák, bruttó 2639 Ft. Nettó kg=2078/40=51,95. Az oldal dátumot nem közölt, lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=128);
