-- 2027-01-02-i nyilvános nettó árak. Csak üres ártáblába kerül.
-- Kézi árat nem ír. A töltőföld szándékosan árazatlan.

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 1, 5890, 'HUF', 't', 'http://www.koeshomokkft.hu/hu/termekeink.html', '2027-01-02 14:00:00', 'Kő és Homok Kft.', 'nettó', 0, 1,
'Azonosított termék: Zúzottkő 0/32, nettó 5890 Ft/t. Szabály: azonos anyag, azonos egység, a rögzített forrás nettó ára.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 2, 3345, 'HUF', 't', 'http://www.koeshomokkft.hu/hu/termekeink.html', '2027-01-02 14:00:00', 'Kő és Homok Kft.', 'nettó', 0, 1,
'Azonosított termék: Homok OH 0/4 PTT, nettó 3345 Ft/t. Szabály: azonos anyag, azonos egység, a rögzített forrás nettó ára.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=2);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 3, 2635, 'HUF', 't', 'http://www.koeshomokkft.hu/hu/termekeink.html', '2027-01-02 14:00:00', 'Kő és Homok Kft.', 'nettó', 0, 1,
'Azonosított termék: Homokos kavics EHK 0/24 PTT, nettó 2635 Ft/t. Szabály: azonos anyag, azonos egység, a rögzített forrás nettó ára.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=3);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 5, 3700, 'HUF', 'm3', 'https://www.cleanwaykft.hu/hu/gyali-telephely', '2027-01-02 14:00:00', 'Clean-Way Kft.', 'nettó', 0, 1,
'Azonosított tétel: FÖLD ÉS KÖVEK HAK 170504, nettó 3700 Ft/m3. Szabály: azonos anyag, azonos egység, a rögzített forrás nettó ára.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=5);

INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv)
SELECT 6, 5300, 'HUF', 'm3', 'https://www.cleanwaykft.hu/hu/gyali-telephely', '2027-01-02 14:00:00', 'Clean-Way Kft.', 'nettó', 0, 1,
'Azonosított tétel: VEGYES ÉPÍTÉSI ÉS BONTÁSI TÖRMELÉK HAK 170904, nettó 5300 Ft/m3. Szabály: azonos anyag, azonos egység, a rögzített forrás nettó ára.', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM szakagi_anyag_ar WHERE anyag_id=6);
