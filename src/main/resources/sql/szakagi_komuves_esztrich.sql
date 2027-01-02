-- Már betöltött kőműves katalógusba: az esztrich beton tétel.
-- Az üres törzs kapuja ezt nem pótolja. Más KM sorokat nem ír, meglévő KM árat nem módosít.
-- Azonosítás: szakag + kod, illetve anyag cikkszám. Hiány esetén beszúr.

INSERT INTO szakagi_anyag (id, szakag, gyarto, cikkszam, nev, kategoria, egyseg, kiszereles, adatlap_url, kereso_url, megjegyzes, aktiv)
SELECT 128, 'Kőműves', 'Baumit', 'BET-ESZTRICH', 'Esztrich beton E225', 'Beton', 'kg', 'zsák, 40 kg', '', 'https://ujhazbodrogi.hu/epitoanyag/zsakos-esztrich-cement-beton-vakolat-habarcs-mesz-gips/esztrich-beton-cement/uh-006897-baumit-esztrich-e225-40-kg', 'Cementesztrich családi ház padlójához. Azonosított termék: Baumit Esztrich E225 40 kg. A termékoldal kb. 20 kg/m2/cm anyagigényt közöl. Ár külön fájlban. Nem mixer C20 aljzatbeton (BET-C20).', 1
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM szakagi_anyag WHERE szakag='Kőműves' AND cikkszam='BET-ESZTRICH'
);

INSERT INTO szakagi_norma (id, szakag, kategoria, kod, nev, ajanlat_nev, egyseg, gepora_per_egyseg, szakmunkas_ora_per_egyseg, ora_per_egyseg, gep_tipus, hulladek, megjegyzes, ora_indoklas, sorrend, aktiv)
SELECT 154, 'Kőműves', 'Vízszintes szerkezet és aljzat', 'KM-ESZTRICH', 'Esztrich beton', 'Esztrich beton készítése', 'm2', 0.04, 0.31, 0.35, 'kézi + keverő', 0.05, 'Tartalmazza: a cementesztrich bedolgozását és simítását. Anyag: BET-ESZTRICH 120 kg/m2, 6 cm vastagsághoz, a termékoldal kb. 20 kg/m2/cm alapján. Úsztatott vagy kötött esztrich családi házban. Nem a mixer m3 aljzatbeton tétel. Nem tartalmazza: a lépésálló szigetelést (SZ-PAD-*), a padlófűtés csövét, a hidegburkolatot, a parkettát. m2 = alapterület.', 'Szakmai becslés: 6 cm cementesztrich terítése és simítása kb. 0,35 szakmunkásóra/m2. Nem Ft/m2.', 6, 1
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM szakagi_norma WHERE szakag='Kőműves' AND kod='KM-ESZTRICH'
);

INSERT INTO szakagi_norma_anyag (norma_id, anyag_id, szerep, mennyiseg_per_egyseg, egyseg, veszteseg, sorrend)
SELECT n.id, a.id, 'ESZTRICH', 120.00, 'kg', 0.05, 1
FROM szakagi_norma n
INNER JOIN szakagi_anyag a ON a.szakag='Kőműves' AND a.cikkszam='BET-ESZTRICH'
WHERE n.szakag='Kőműves' AND n.kod='KM-ESZTRICH'
  AND NOT EXISTS (
    SELECT 1 FROM szakagi_norma_anyag na WHERE na.norma_id=n.id AND na.anyag_id=a.id
  );
