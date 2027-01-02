-- Már betöltött gépi földmunka katalógusba: a kombi-traktor ki-be állás tétele.
-- Az üres törzs kapuja ezt nem pótolja. Más GF sorokat nem ír, árat nem módosít.
-- Azonosítás: szakag + kod. Hiány esetén beszúr, meglévő sornál a javított tartalmat írja.

INSERT INTO szakagi_norma (szakag, kategoria, kod, nev, ajanlat_nev, egyseg, gepora_per_egyseg, szakmunkas_ora_per_egyseg, ora_per_egyseg, gep_tipus, hulladek, megjegyzes, ora_indoklas, sorrend, aktiv)
SELECT 'Gépi földmunka', 'Felvonulás és gép', 'GF-FEL-KOMBI', 'Kombi-traktor ki-be állás', 'Kombi-traktor kiállása és beállása', 'tétel', 1.60, 0.20, 1.80, 'kombi-traktor / árokásó-rakodó', 0, 'Tartalmazza: a kombi-traktor saját lábon történő kiállását és beállását. Nem tartalmazza: tréleres szállítást, a földmunka tételeit, a további telken belüli átállást (GF-ATALL), a minikotró, forgókotró vagy homlokrakodó felvonulását. Családi háznál akkor kell, ha a földmunkát kombi-traktorral (árokásó-rakodóval) végzik, nem minikotróval.', 'Szakmai becslés: a gép saját lábán jön, nincs tréleres rakodás. Kiállás kb. 0,8 óra, beállás kb. 0,8 óra, + kísérő. Kevesebb, mint a szállított gép felvonulása. Nem Ft/tétel díj.', 3, 1
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-KOMBI'
);

UPDATE szakagi_norma SET
  kategoria='Felvonulás és gép',
  nev='Kombi-traktor ki-be állás',
  ajanlat_nev='Kombi-traktor kiállása és beállása',
  egyseg='tétel',
  gepora_per_egyseg=1.60,
  szakmunkas_ora_per_egyseg=0.20,
  ora_per_egyseg=1.80,
  gep_tipus='kombi-traktor / árokásó-rakodó',
  megjegyzes='Tartalmazza: a kombi-traktor saját lábon történő kiállását és beállását. Nem tartalmazza: tréleres szállítást, a földmunka tételeit, a további telken belüli átállást (GF-ATALL), a minikotró, forgókotró vagy homlokrakodó felvonulását. Családi háznál akkor kell, ha a földmunkát kombi-traktorral (árokásó-rakodóval) végzik, nem minikotróval.',
  ora_indoklas='Szakmai becslés: a gép saját lábán jön, nincs tréleres rakodás. Kiállás kb. 0,8 óra, beállás kb. 0,8 óra, + kísérő. Kevesebb, mint a szállított gép felvonulása. Nem Ft/tétel díj.',
  sorrend=3,
  aktiv=1
WHERE szakag='Gépi földmunka' AND kod='GF-FEL-KOMBI';
