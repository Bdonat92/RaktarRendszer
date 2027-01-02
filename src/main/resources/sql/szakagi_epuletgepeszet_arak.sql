-- 2027-01-02-i nyilvános épületgépészet nettó árak.
-- Új anyag_id csak akkor kerül be, ha még nincs sora. Kézi árat nem ír felül.
-- Cső, kazán, hőszivattyú, tágulási tartály, PVC, padlóösszefolyó, indirekt tároló: árazatlan, mert nem volt azonosított nettó vagy +ÁFA forrás.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 708, 1338, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/furdoszoba/uh-772958-ferro-f-power-golyoscsap-pillangokarral-12-bb', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Ferro F-Power Golyóscsap pillangókarral 1/2 BB. Termékoldal nettó 1338 Ft/db, bruttó 1699 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=708);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 709, 4251, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/furdoszoba/uh-655866-ferro-kombinalt-sarokszelep-12-x-34-x-38', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Ferro Kombinált sarokszelep 1/2 x 3/4 x 3/8. Termékoldal nettó 4251 Ft/db, bruttó 5399 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=709);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 710, 944, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/furdoszoba/uh-655890-ferro-flexibilis-bekotocso-12xm10x1-hosszu-veggel-40cm', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Ferro Flexibilis bekötőcső 1/2xM10x1, hosszú véggel, 40cm. Termékoldal nettó 944 Ft/db, bruttó 1199 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=710);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 711, 676, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/furdoszoba/uh-655899-ferro-sargarez-egal-t-idom-12', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Ferro Sárgaréz egál T-idom 1/2. Termékoldal nettó 676 Ft/db, bruttó 859 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=711);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 712, 1260, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/futes/futes-kiegeszitok/bb-0457611-visszacsaposzelep-ar-vissza-12', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Visszacsapószelep AR-VISSZA 1/2. Termékoldal nettó 1260 Ft/db, bruttó 1600 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=712);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 713, 16142, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/futes/futokeszulekek/bb-0360032-egyenes-csoradiator--line-400800', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Egyenes Csőradiátor LINE 400x800. Termékoldal nettó 16142 Ft/db, bruttó 20500 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=713);

UPDATE szakagi_anyag SET kereso_url='https://ujhazbodrogi.hu/otthon/futes/futokeszulekek/bb-0360032-egyenes-csoradiator--line-400800'
WHERE id=713 AND szakag='Épületgépészet' AND cikkszam='RAD';

UPDATE szakagi_anyag_ar SET forras_url='https://ujhazbodrogi.hu/otthon/futes/futokeszulekek/bb-0360032-egyenes-csoradiator--line-400800'
WHERE anyag_id=713 AND kezi=0 AND internetes=1;

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 714, 2945, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/futes/futes-kiegeszitok/bb-0457602-egyenes-radiatorszelep-ar-rad180', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Egyenes radiátorszelep AR-RAD180. Termékoldal nettó 2945 Ft/db, bruttó 3740 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=714);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 715, 33221, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/futes/futes-kiegeszitok/bb-00058212-osztogyujto-aramlasmerovel--ar-rn-op-5', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Osztógyűjtő áramlásmérővel AR-RN-OP-5. Termékoldal nettó 33221 Ft/db, bruttó 42190 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=715);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 716, 20228, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/futes/futes-kiegeszitok/bb-0390281-somogyi-honeywell-home-t140c110aeu-digitalis-szobatermosztat-t140-5--30-c-adaptiv-szivattyuv', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Somogyi Honeywell Home T140C110AEU digitális szobatermosztát. Termékoldal nettó 20228 Ft/db, bruttó 25690 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=716);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 721, 50858, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/vizmelegitok/bb-0460411-somogyi-midea-elektromos-vizmelegito-bojler-1500-w-100-liter-zomancozott', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Somogyi MIDEA elektromos vízmelegítő 100 liter. Termékoldal nettó 50858 Ft/db, bruttó 64590 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=721);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 723, 13378, 'HUF', 'db', 'https://ujhazbodrogi.hu/otthon/legtechnika-szelloztetes/bb-0380470-cata-e-100m', '2027-01-02 20:10:00', 'Újház Bodrogi', 'nettó', 0, 1,
'Azonosított termék: Cata E-100M. Termékoldal nettó 13378 Ft/db, bruttó 16990 Ft. Lekérés 2027-01-02.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=723);
