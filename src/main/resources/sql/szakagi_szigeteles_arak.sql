-- 2027-01-02-i nyilvános szigetelés nettó árak.
-- Új anyag_id csak akkor kerül be, ha még nincs sora. Kézi árat nem ír felül.
-- EPS homlokzat: Bodrogi Carboland CH80, nettó m3, vastagsággal m2-re váltva. Nem átlagolt.
-- Lépésálló EPS, grafitos EPS, 10 cm homlokzati kőzetgyapot, indítóprofil: árazatlan.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 601, 897.32, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/festekek/alapozok/bb-0333935-caparol-putzgrund-605-feher-alapozo-25-kg', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Caparol putzgrund 605 fehér alapozó 25 kg. Termékoldal nettó 22433 Ft/db, bruttó 28490 Ft. Nettó kg=22433/25=897,32. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=601);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 602, 117.76, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/legkeresetebb-epitoanyag/uh-535586-baumit-duocontact-eps-ragaszto-es-agyazo-habarcs-25-kg', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Baumit DuoContact EPS ragasztó és ágyazó habarcs 25 kg. Termékoldal nettó 2944 Ft/zsák, bruttó 3739 Ft. Nettó kg=2944/25=117,76. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=602);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 603, 190.84, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/hoszigeteles-kiegeszitok/uh-089676-mapei-mapetherm-kozetgyapot-ragaszto-25-kg', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Mapei Mapetherm Kőzetgyapot ragasztó 25 kg. Termékoldal nettó 4771 Ft/db, bruttó 6059 Ft. Nettó kg=4771/25=190,84. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=603);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 604, 3025.70, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/polisztirol-eps/ch-080100-carboland-eps-ch80-fokozott-hoszigetelo-kepessegu-homlokzati-hoszigetelo-lemez-500x1000x100mm', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: CARBOLAND EPS CH80 homlokzati hőszigetelő lemez 500x1000x100mm. Termékoldal nettó 30257 Ft, bruttó 38426 Ft, bruttó egységár / m3. Nettó m2=30257*0,10=3025,70. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=604);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 605, 3630.84, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/polisztirol-eps/ch-080120-carboland-eps-ch80-fokozott-hoszigetelo-kepessegu-homlokzati-hoszigetelo-lemez-500x1000x120mm', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: CARBOLAND EPS CH80 homlokzati hőszigetelő lemez 500x1000x120mm. Termékoldal nettó 30257 Ft, bruttó 38426 Ft, bruttó egységár / m3. Nettó m2=30257*0,12=3630,84. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=605);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 606, 4538.55, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/polisztirol-eps/ch-080150-carboland-eps-ch80-fokozott-hoszigetelo-kepessegu-homlokzati-hoszigetelo-lemez-500x1000x150mm', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: CARBOLAND EPS CH80 homlokzati hőszigetelő lemez 500x1000x150mm. Termékoldal nettó 30257 Ft, bruttó 38426 Ft, bruttó egységár / m3. Nettó m2=30257*0,15=4538,55. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=606);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 607, 4841.12, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/polisztirol-eps/ch-080160-carboland-eps-ch80-fokozott-hoszigetelo-kepessegu-homlokzati-hoszigetelo-lemez-500x1000x160mm', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: CARBOLAND EPS CH80 homlokzati hőszigetelő lemez 500x1000x160mm. Termékoldal nettó 30257 Ft, bruttó 38426 Ft, bruttó egységár / m3. Nettó m2=30257*0,16=4841,12. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=607);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 610, 5681.25, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/kozetgyapotok/uh-472083-gutta-technofacade-35-kozetgyapot-homlokzati-szigetelolemez-15-cm-144-m2cs', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Gutta Technofacade 35 kőzetgyapot homlokzati szigetelőlemez 15 cm (1,44 m2/cs). Termékoldal nettó 8181 Ft/cs, bruttó 10390 Ft. Nettó m2=8181/1,44=5681,25. A Frontrock Super 15 cm csomag m2 tartalma a lapon nem volt kiírva, ezért nem azt választottuk. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=610);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 611, 188, 'HUF', 'db', 'https://ujhazbodrogi.hu/outlet/uh-819224-jub-ejot-str-h-csavaros-onsullyeszto-dubel-160-mm', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: JUB EJOT STR H Csavaros Önsüllyesztő Dübel 160 mm. Termékoldal nettó 188 Ft/db, bruttó 239 Ft. 15 cm körüli laphoz. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=611);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 612, 196, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/hoszigeteles-kiegeszitok/uh-473322-hemala-uvegszovet-halo-rte-145-g-1x50-m', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Hemala Üvegszövet háló RTE 145 g, 1x50 m. Termékoldal nettó 196 Ft/m2, bruttó 249 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=612);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 613, 220, 'HUF', 'fm', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/hoszigeteles-kiegeszitok/uh-435160-bb-standard-halos-muanyag-elvedo-10x10-cm-x-25-m', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: BB Standard Hálós műanyag élvédő 10x10 cm x 2,5 m. Termékoldal nettó 550 Ft/db, bruttó 699 Ft. Nettó fm=550/2,5=220. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=613);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 615, 626.44, 'HUF', 'kg', 'https://ujhazbodrogi.hu/epitoanyag/zsakos-esztrich-cement-beton-vakolat-habarcs-mesz-gips/falazohabarcs-vakolat-mesz/bb-0338270-caparol-szilikonos-fs-putz-vekonyvakolat-feher-25-kg-k15', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Caparol Szilikonos FS-putz Vékonyvakolat Fehér 25 kg K15. Termékoldal nettó 15661 Ft/db, bruttó 19890 Ft. Nettó kg=15661/25=626,44. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=615);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 616, 5062, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/xps/uh-099231-ravatherm-xps-300-wb-hoszigetelo-lemez-egyenes-el-10-cm-3m2cs', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Ravatherm XPS 300 WB Hőszigetelő lemez, egyenes él 10 cm, (3m2/cs). Termékoldal nettó 5062 Ft, bruttó 6429 Ft, bruttó egységár / m2. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=616);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 617, 225.16, 'HUF', 'fm', 'https://ujhazbodrogi.hu/epitoanyag/burkolas-feluletkezeles/melegburkolas/uh-098965-murexin-peremszigetelo-szalag-10x100-mm-x25-m', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Murexin Peremszigetelő Szalag 10x100 mm x25 m. Termékoldal nettó 5629 Ft/tek, bruttó 7149 Ft. Nettó fm=5629/25=225,16. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=617);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 618, 118.03, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/foliak-szovetek/foliak-filcek/uh-001499-bb-pe-epitesi-ujrahasznositott-folia-015-mm-x-4x25-m', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: BB PE Építési újrahasznosított fólia 0,15 mm x 4x25 m. Termékoldal nettó 11803 Ft/tek, bruttó 14990 Ft. Terület 4*25=100 m2. Nettó m2=11803/100=118,03. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=618);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 622, 5062, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/hoszigeteles/xps/uh-099231-ravatherm-xps-300-wb-hoszigetelo-lemez-egyenes-el-10-cm-3m2cs', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Ravatherm XPS 300 WB Hőszigetelő lemez, egyenes él 10 cm, (3m2/cs). Termékoldal nettó 5062 Ft, bruttó 6429 Ft, bruttó egységár / m2. Padló XPS, külön anyag a lábazati XPS-től. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=622);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 623, 9842, 'HUF', 'm2', 'https://ujhazbodrogi.hu/epitoanyag/burkolas-feluletkezeles/melegburkolas/uh-098230-murexin-lepeshangcsokkento-lemez-5-mm-x-1x16-m', '2027-01-02 19:20:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Murexin Lépéshangcsökkentő lemez 5 mm x 1x16 m. Termékoldal nettó 157472 Ft/tek, bruttó 199989 Ft. Terület 1*16=16 m2. Nettó m2=157472/16=9842. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=623);
