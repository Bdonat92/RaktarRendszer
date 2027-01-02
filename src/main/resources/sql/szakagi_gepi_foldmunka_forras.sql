-- Meglévő gépi földmunka anyagok forrásának kitöltése, ha a kereső URL még üres.
-- Árat ez a fájl nem ír.

UPDATE szakagi_anyag SET
  gyarto='Kő és Homok Kft.',
  nev='Zúzottkő 0/32 mm ágyazathoz',
  adatlap_url='https://koeshomokkft.hu/uploads/files/shares/__rlista_20260301.pdf',
  kereso_url='http://www.koeshomokkft.hu/hu/termekeink.html',
  megjegyzes='Lemez- vagy sávalap alatti ágyazat. Azonosított bányaüzemi termék: Zúzottkő 0/32. Nem raktári termék.'
WHERE id=1 AND cikkszam='ZK-032' AND (kereso_url IS NULL OR kereso_url='');

UPDATE szakagi_anyag SET
  gyarto='Kő és Homok Kft.',
  nev='Ágyazati homok OH 0/4 mm',
  adatlap_url='https://koeshomokkft.hu/uploads/files/shares/__rlista_20260301.pdf',
  kereso_url='http://www.koeshomokkft.hu/hu/termekeink.html',
  megjegyzes='Homokos ágyazat, ha a kiírás homokot kér zúzottkő helyett. Azonosított termék: Homok OH 0/4 PTT.'
WHERE id=2 AND cikkszam='HOMOK-04' AND (kereso_url IS NULL OR kereso_url='');

UPDATE szakagi_anyag SET
  gyarto='Kő és Homok Kft.',
  nev='Homokos kavics EHK 0/24 mm',
  adatlap_url='https://koeshomokkft.hu/uploads/files/shares/__rlista_20260301.pdf',
  kereso_url='http://www.koeshomokkft.hu/hu/termekeink.html',
  megjegyzes='Hozott visszatöltő vagy ágyazó adalék, ha a kiírás kavicsot kér. Azonosított termék: Homokos kavics EHK 0/24 PTT.'
WHERE id=3 AND cikkszam='HK-024' AND (kereso_url IS NULL OR kereso_url='');

UPDATE szakagi_anyag SET
  megjegyzes='Visszatöltéshez vagy terepfeltöltéshez hozott föld. A kitermelt helyi föld nem ez a tétel. Árazatlan: a bányai töltésföld tonnában szerepel, a köbméteres kereskedői listákon pedig eltérő vagy ÁFA-jelöletlen ár van, ezért megbízható m3 nettó ár nincs.'
WHERE id=4 AND cikkszam='TOLTO-FOLD' AND (kereso_url IS NULL OR kereso_url='');

UPDATE szakagi_anyag SET
  gyarto='Clean-Way Kft.',
  cikkszam='170504',
  adatlap_url='',
  kereso_url='https://www.cleanwaykft.hu/hu/gyali-telephely',
  megjegyzes='A föld elszállításától külön lerakói díj, ha a szállítás nem tartalmazza. Azonosított tétel: FÖLD ÉS KÖVEK, HAK 170504, gyáli telep.'
WHERE id=5 AND cikkszam='LERAKO-FOLD' AND (kereso_url IS NULL OR kereso_url='');

UPDATE szakagi_anyag SET
  gyarto='Clean-Way Kft.',
  kereso_url='https://www.cleanwaykft.hu/hu/gyali-telephely',
  megjegyzes='Sitt vagy vegyes kitermelt anyag lerakója, ha a földmunkához tartozik. Azonosított tétel: VEGYES ÉPÍTÉSI ÉS BONTÁSI TÖRMELÉK, HAK 170904, szennyezetlen sor.'
WHERE id=6 AND cikkszam='LERAKO-SITT' AND (kereso_url IS NULL OR kereso_url='');
