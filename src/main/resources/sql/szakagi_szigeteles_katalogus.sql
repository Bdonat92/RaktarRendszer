-- Szigetelés katalógus családi ház homlokzati hőszigeteléséhez és belső lépésálló szigeteléséhez.
-- MySQL-mérvadó. Java lista nem tölti. Árat ez a fájl nem ír.
-- Azonosítók 601-től. A földmunka, a kőműves, a nyílászáró és a tetőszakágak sávja érintetlen.
-- Homlokzati állvány: KM-FEL-ALLV. Lábazati vakolat: KM-VAK-LAB. Káva vakolás: KM-VAK-KAVA.
-- Úsztatott / aljzatbeton: KM-ALJZAT. Párkány: KM-PARKANY. Könyöklő: NY-KONY-*.
-- Szarufaközi szigetelés: AC-HOSZ-*. Talajnedvesség elleni vízszigetelés későbbi szakág.
-- Első szállítás: minden anyag árazatlan a katalógusfájlban.

INSERT INTO szakagi_anyag (id, szakag, gyarto, cikkszam, nev, kategoria, egyseg, kiszereles, adatlap_url, kereso_url, megjegyzes, aktiv) VALUES
(601, 'Szigetelés', '', 'ALAPOZO', 'Homlokzati alapozó a színvakolat alá', 'Homlokzat', 'kg', 'vödör, kg', '', '', 'Színvakolat előtti alapozó. Ár külön fájlban, ha a forrás él.', 1),
(602, 'Szigetelés', '', 'RAG-EPS', 'EPS ragasztó és ágyazóhabarcs', 'Homlokzat', 'kg', 'zsák, kg', '', '', 'EPS lap ragasztása és üvegszövet ágyazása. Ár külön fájlban, ha a forrás él.', 1),
(603, 'Szigetelés', '', 'RAG-KOZET', 'Kőzetgyapot ragasztó és ágyazóhabarcs', 'Homlokzat', 'kg', 'zsák, kg', '', '', 'Kőzetgyapot homlokzati lap ragasztása és ágyazása. Ár külön fájlban, ha a forrás él.', 1),
(604, 'Szigetelés', '', 'EPS-HOM-10', 'EPS homlokzati hőszigetelő lap 10 cm', 'Homlokzat', 'm2', 'm2, 10 cm', '', '', 'Homlokzati EPS 10 cm. Ár külön fájlban, ha a forrás él.', 1),
(605, 'Szigetelés', '', 'EPS-HOM-12', 'EPS homlokzati hőszigetelő lap 12 cm', 'Homlokzat', 'm2', 'm2, 12 cm', '', '', 'Homlokzati EPS 12 cm. Ár külön fájlban, ha a forrás él.', 1),
(606, 'Szigetelés', '', 'EPS-HOM-15', 'EPS homlokzati hőszigetelő lap 15 cm', 'Homlokzat', 'm2', 'm2, 15 cm', '', '', 'Homlokzati EPS 15 cm. Új ház gyakori vastagsága. Ár külön fájlban, ha a forrás él.', 1),
(607, 'Szigetelés', '', 'EPS-HOM-16', 'EPS homlokzati hőszigetelő lap 16 cm', 'Homlokzat', 'm2', 'm2, 16 cm', '', '', 'Homlokzati EPS 16 cm. Ár külön fájlban, ha a forrás él.', 1),
(608, 'Szigetelés', '', 'EPS-HOM-G15', 'Grafitos EPS homlokzati hőszigetelő lap 15 cm', 'Homlokzat', 'm2', 'm2, 15 cm', '', '', 'Grafitos homlokzati EPS 15 cm, ha a kiírás kéri. Árazatlan: nincs azonosított nettó m2 ár.', 1),
(609, 'Szigetelés', '', 'KOZET-HOM-10', 'Kőzetgyapot homlokzati hőszigetelő lap 10 cm', 'Homlokzat', 'm2', 'm2, 10 cm', '', '', 'Vakolható homlokzati kőzetgyapot 10 cm. Árazatlan: nincs azonosított 10 cm-es homlokzati lap nettó m2 árral.', 1),
(610, 'Szigetelés', '', 'KOZET-HOM-15', 'Kőzetgyapot homlokzati hőszigetelő lap 15 cm', 'Homlokzat', 'm2', 'csomag, m2, 15 cm', '', '', 'Vakolható homlokzati kőzetgyapot 15 cm. Ár külön fájlban, ha a forrás él.', 1),
(611, 'Szigetelés', '', 'DUBEL-HOM', 'Homlokzati hőszigetelő dübel', 'Homlokzat', 'db', 'db', '', '', 'Mechanikai rögzítés. A hossz a lapvastagsághoz igazodik. Ár külön fájlban, ha a forrás él.', 1),
(612, 'Szigetelés', '', 'HALO-UV', 'Üvegszövet háló homlokzati rendszerhez', 'Homlokzat', 'm2', 'tekercs, m2', '', '', 'Ágyazórétegbe kerülő üvegszövet. Ár külön fájlban, ha a forrás él.', 1),
(613, 'Szigetelés', '', 'ELVEDO-HOSZ', 'Hálós élvédő hőszigetelő rendszerhez', 'Homlokzat', 'fm', 'szál vagy tekercs, fm', '', '', 'Homlokzati rendszer élvédője. Nem a kőműves vakoló élvédője. Ár külön fájlban, ha a forrás él.', 1),
(614, 'Szigetelés', '', 'INDITO', 'Lábazati indítóprofil', 'Homlokzat', 'fm', 'szál, fm', '', '', 'EPS vagy kőzetgyapot indítása. Árazatlan: a talált profil Egyedi ár jelzést kapott.', 1),
(615, 'Szigetelés', '', 'SZINVAK', 'Színvakolat / nemesvakolat', 'Homlokzat', 'kg', 'vödör, kg', '', '', 'Homlokzati záróvakolat. Ár külön fájlban, ha a forrás él.', 1),
(616, 'Szigetelés', '', 'XPS-LAB', 'Lábazati XPS hőszigetelő lap', 'Lábazat', 'm2', 'm2, jellemzően 8-10 cm', '', '', 'Lábazati XPS. A lábazati vakolat KM-VAK-LAB. Ár külön fájlban, ha a forrás él.', 1),
(617, 'Szigetelés', '', 'PEREM', 'Peremszigetelő sáv', 'Padló', 'fm', 'tekercs, fm', '', '', 'Úsztatott aljzat peremszigetelése. Ár külön fájlban, ha a forrás él.', 1),
(618, 'Szigetelés', '', 'FOL-PADLO', 'Padló technológiai / párazáró fólia', 'Padló', 'm2', 'tekercs, m2', '', '', 'Lépésálló réteg fölötti technológiai fólia. Nem talajnedvesség elleni vízszigetelés. Ár külön fájlban, ha a forrás él.', 1),
(619, 'Szigetelés', '', 'EPS-LEP-5', 'Lépésálló EPS 5 cm', 'Padló', 'm2', 'm2, 5 cm', '', '', 'Padló / födém lépésálló EPS 5 cm. Árazatlan: nincs azonosított nettó m2 ár.', 1),
(620, 'Szigetelés', '', 'EPS-LEP-8', 'Lépésálló EPS 8 cm', 'Padló', 'm2', 'm2, 8 cm', '', '', 'Padló / födém lépésálló EPS 8 cm. Árazatlan: nincs azonosított nettó m2 ár.', 1),
(621, 'Szigetelés', '', 'EPS-LEP-10', 'Lépésálló EPS 10 cm', 'Padló', 'm2', 'm2, 10 cm', '', '', 'Padló / födém lépésálló EPS 10 cm. Árazatlan: nincs azonosított nettó m2 ár.', 1),
(622, 'Szigetelés', '', 'XPS-PADLO', 'XPS padló hőszigetelő lap', 'Padló', 'm2', 'm2, jellemzően 8-10 cm', '', '', 'Lépésálló XPS, ha a kiírás XPS-t kér. Ár külön fájlban, ha a forrás él.', 1),
(623, 'Szigetelés', '', 'LEPHANG', 'Lépéshang-szigetelő lemez', 'Padló', 'm2', 'tekercs, m2', '', '', 'Födém lépéshang-szigetelése, ha a kiírás kéri. Ár külön fájlban, ha a forrás él.', 1);

INSERT INTO szakagi_norma (id, szakag, kategoria, kod, nev, ajanlat_nev, egyseg, gepora_per_egyseg, szakmunkas_ora_per_egyseg, ora_per_egyseg, gep_tipus, hulladek, megjegyzes, ora_indoklas, sorrend, aktiv) VALUES
(601, 'Szigetelés', 'Felvonulás és előkészítés', 'SZ-FEL-SZALL', 'Szigetelő felvonulás, anyag helyszínre hordása', 'Szigetelő felvonulás, anyag helyszínre hordása', 'tétel', 0.30, 2.20, 2.50, 'teherautó', 0, 'Tartalmazza: kiszállítás egyeztetése, lerakás, helyszínre hordás. Nem tartalmazza: a homlokzati állványt (KM-FEL-ALLV) és a tetőállványt (AC-FEL-ALLV). Az állványt nem kell háromszor felvenni. Minden szigetelő munka elején.', 'Szakmai becslés: családi ház szigetelő felvonulása kb. 2,5 óra. A segéd ideje a szakmunkásórában van. Nem Ft/tétel díj.', 1, 1),

(602, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-ALAP', 'Homlokzati alapozás hőszigetelés előtt', 'Homlokzati alapozás hőszigetelés előtt', 'm2', 0.00, 0.06, 0.06, 'kézi', 0.05, 'Tartalmazza: a fogadófelület alapozását. Anyag: ALAPOZO 0,20 kg/m2. m2: Méret 1 x Méret 2 = homlokfelület. Ha a sorra nyílást vesznek fel, a mennyiség csökken. Nem tartalmazza: a kőműves homlokzati alapvakolatot, ha az külön kör.', 'Szakmai becslés: homlokzati alapozás kb. 0,06 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 1, 1),
(603, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-EPS-10', 'Homlokzati EPS hőszigetelés 10 cm', 'Homlokzati EPS hőszigetelés 10 cm', 'm2', 0.00, 0.28, 0.28, 'kézi', 0.05, 'Tartalmazza: EPS lap ragasztását. Anyag: EPS-HOM-10 1,05 m2, RAG-EPS 5,00 kg. Egy homlokzaton egy vastagság és egy anyag. Nem tartalmazza: a dübelezést, a hálózást, a színvakolatot, az állványt.', 'Szakmai becslés: 10 cm EPS ragasztása kb. 0,28 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 2, 1),
(604, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-EPS-12', 'Homlokzati EPS hőszigetelés 12 cm', 'Homlokzati EPS hőszigetelés 12 cm', 'm2', 0.00, 0.30, 0.30, 'kézi', 0.05, 'Tartalmazza: EPS lap ragasztását. Anyag: EPS-HOM-12 1,05 m2, RAG-EPS 5,00 kg. Egy homlokzaton egy vastagság.', 'Szakmai becslés: 12 cm EPS ragasztása kb. 0,30 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 3, 1),
(605, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-EPS-15', 'Homlokzati EPS hőszigetelés 15 cm', 'Homlokzati EPS hőszigetelés 15 cm', 'm2', 0.00, 0.32, 0.32, 'kézi', 0.05, 'Tartalmazza: EPS lap ragasztását. Anyag: EPS-HOM-15 1,05 m2, RAG-EPS 5,00 kg. Alapértelmezett új családi ház, ha a kiírás nem kér grafitos lapot vagy kőzetgyapotot. Egy homlokzaton egy vastagság.', 'Szakmai becslés: 15 cm EPS ragasztása kb. 0,32 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 4, 1),
(606, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-EPS-16', 'Homlokzati EPS hőszigetelés 16 cm', 'Homlokzati EPS hőszigetelés 16 cm', 'm2', 0.00, 0.34, 0.34, 'kézi', 0.05, 'Tartalmazza: EPS lap ragasztását. Anyag: EPS-HOM-16 1,05 m2, RAG-EPS 5,00 kg. Egy homlokzaton egy vastagság.', 'Szakmai becslés: 16 cm EPS ragasztása kb. 0,34 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 5, 1),
(607, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-EPS-G15', 'Homlokzati grafitos EPS hőszigetelés 15 cm', 'Homlokzati grafitos EPS hőszigetelés 15 cm', 'm2', 0.00, 0.34, 0.34, 'kézi', 0.05, 'Tartalmazza: grafitos EPS lap ragasztását. Anyag: EPS-HOM-G15 1,05 m2, RAG-EPS 5,00 kg. Ha a kiírás grafitos lapot kér. Egy homlokzaton egy anyag.', 'Szakmai becslés: 15 cm grafitos EPS ragasztása kb. 0,34 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 6, 1),
(608, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-KOZ-10', 'Homlokzati kőzetgyapot hőszigetelés 10 cm', 'Homlokzati kőzetgyapot hőszigetelés 10 cm', 'm2', 0.00, 0.36, 0.36, 'kézi', 0.05, 'Tartalmazza: kőzetgyapot lap ragasztását. Anyag: KOZET-HOM-10 1,05 m2, RAG-KOZET 6,00 kg. Ha a kiírás kőzetgyapotot kér. Nem szarufaközi szigetelés, az AC-HOSZ-KOZ.', 'Szakmai becslés: 10 cm homlokzati kőzetgyapot kb. 0,36 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 7, 1),
(609, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-KOZ-15', 'Homlokzati kőzetgyapot hőszigetelés 15 cm', 'Homlokzati kőzetgyapot hőszigetelés 15 cm', 'm2', 0.00, 0.40, 0.40, 'kézi', 0.05, 'Tartalmazza: kőzetgyapot lap ragasztását. Anyag: KOZET-HOM-15 1,05 m2, RAG-KOZET 6,00 kg. Ha a kiírás kőzetgyapotot kér. Nem AC-HOSZ-*.', 'Szakmai becslés: 15 cm homlokzati kőzetgyapot kb. 0,40 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 8, 1),
(610, 'Szigetelés', 'Homlokzati hőszigetelés', 'SZ-HOM-DUBEL', 'Homlokzati hőszigetelés mechanikai rögzítése', 'Homlokzati hőszigetelés mechanikai rögzítése, dübelezés', 'm2', 0.00, 0.12, 0.12, 'kézi', 0.05, 'Tartalmazza: a dübelek kiosztását és beütését. Anyag: DUBEL-HOM 6 db/m2. A kiviteli dübelkiosztás felülírja. m2 = hőszigetelt homlokfelület.', 'Szakmai becslés: dübelezés kb. 0,12 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 9, 1),

(611, 'Szigetelés', 'Homlokzati kiegészítők', 'SZ-HOM-INDITO', 'Lábazati indítóprofil elhelyezése', 'Lábazati indítóprofil elhelyezése', 'fm', 0.00, 0.10, 0.10, 'kézi', 0.05, 'Tartalmazza: az indítóprofil vízszintezését és rögzítését. Anyag: INDITO 1,00 fm. Homlokzati rendszer indítása.', 'Szakmai becslés: indítóprofil kb. 0,10 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 1, 1),
(612, 'Szigetelés', 'Homlokzati kiegészítők', 'SZ-HOM-ELVEDO', 'Hálós élvédő elhelyezése hőszigetelő rendszeren', 'Hálós élvédő elhelyezése hőszigetelő rendszeren', 'fm', 0.00, 0.08, 0.08, 'kézi', 0.05, 'Tartalmazza: a hálós élvédő felragasztását. Anyag: ELVEDO-HOSZ 1,05 fm. Nem a kőműves KM-VAK-KAVA élvédője.', 'Szakmai becslés: hálós élvédő kb. 0,08 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 2, 1),
(613, 'Szigetelés', 'Homlokzati kiegészítők', 'SZ-HOM-TUZ', 'Tűzvédelmi sáv kőzetgyapotból', 'Tűzvédelmi sáv kőzetgyapotból', 'fm', 0.00, 0.18, 0.18, 'kézi', 0.05, 'Tartalmazza: a vízszintes vagy nyílás körüli tűzvédelmi kőzetgyapot sávot. Anyag: KOZET-HOM-15 0,25 m2/fm (kb. 20-25 cm sáv), RAG-KOZET 1,50 kg. Családi háznál akkor kell, ha a kiírás vagy a tűzvédelmi előírás kéri. EPS homlokzaton tipikus a nyílászáró fölötti sáv.', 'Szakmai becslés: tűzvédelmi sáv kb. 0,18 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 3, 1),
(614, 'Szigetelés', 'Homlokzati kiegészítők', 'SZ-HOM-KAVA', 'Nyílászáró körüli EPS kávázás / ék', 'Nyílászáró körüli EPS kávázás vagy ék', 'fm', 0.00, 0.16, 0.16, 'kézi', 0.08, 'Tartalmazza: a nyílászáró körüli EPS káva / ék szabását és ragasztását. Anyag: EPS-HOM-10 0,30 m2/fm, RAG-EPS 1,20 kg. Nem a kőműves kávavakolat (KM-VAK-KAVA). Nem a nyílászáró termék. Párkány: KM-PARKANY. Könyöklő: NY-KONY-*.', 'Szakmai becslés: EPS kávázás kb. 0,16 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 4, 1),

(615, 'Szigetelés', 'Homlokzati vakolat', 'SZ-HOM-HALO', 'Üvegszövet háló és ágyazóréteg', 'Üvegszövet háló és ágyazóréteg', 'm2', 0.00, 0.22, 0.22, 'kézi', 0.08, 'Tartalmazza: az ágyazóréteget és az üvegszövet beágyazását. Anyag: HALO-UV 1,10 m2, RAG-EPS 4,00 kg. Kőzetgyapot homlokzaton a RAG-KOZET a kiírás szerint cserélhető. m2 = hőszigetelt felület.', 'Szakmai becslés: hálózás és ágyazás kb. 0,22 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 1, 1),
(616, 'Szigetelés', 'Homlokzati vakolat', 'SZ-HOM-SZIN', 'Színvakolat / nemesvakolat hőszigetelő rendszeren', 'Színvakolat vagy nemesvakolat hőszigetelő rendszeren', 'm2', 0.00, 0.18, 0.18, 'kézi', 0.08, 'Tartalmazza: az alapozást a színvakolat előtt és a színvakolat felhordását. Anyag: ALAPOZO 0,20 kg/m2, SZINVAK 2,50 kg/m2. Nem a kőműves KM-VAK-HOM hagyományos homlokzati vakolata. m2 = hőszigetelt felület.', 'Szakmai becslés: színvakolat kb. 0,18 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 2, 1),

(617, 'Szigetelés', 'Lábazat', 'SZ-LAB-XPS', 'Lábazati XPS hőszigetelés', 'Lábazati XPS hőszigetelés', 'm2', 0.00, 0.30, 0.30, 'kézi', 0.05, 'Tartalmazza: a lábazati XPS ragasztását. Anyag: XPS-LAB 1,05 m2, RAG-EPS 5,00 kg. Nem tartalmazza: a lábazati vakolatot (KM-VAK-LAB) és a talajnedvesség elleni vízszigetelést. m2 = lábazati sáv.', 'Szakmai becslés: lábazati XPS kb. 0,30 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 1, 1),

(618, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-PEREM', 'Peremszigetelő sáv elhelyezése', 'Peremszigetelő sáv elhelyezése', 'fm', 0.00, 0.05, 0.05, 'kézi', 0.05, 'Tartalmazza: a peremszigetelő sáv felhelyezését a fal tövében. Anyag: PEREM 1,05 fm. Úsztatott aljzat előtt. Nem tartalmazza: az aljzatbetont (KM-ALJZAT).', 'Szakmai becslés: peremszigetelő sáv kb. 0,05 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 1, 1),
(619, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-FOLIA', 'Padló technológiai fólia terítése', 'Padló technológiai vagy párazáró fólia terítése', 'm2', 0.00, 0.04, 0.04, 'kézi', 0.10, 'Tartalmazza: a fólia terítését és átlapolását. Anyag: FOL-PADLO 1,10 m2. Lépésálló réteg fölött, aljzat előtt. Nem talajnedvesség elleni vízszigetelés. m2: Méret 1 x Méret 2 = helyiség alapterület.', 'Szakmai becslés: technológiai fólia kb. 0,04 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 2, 1),
(620, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-EPS-5', 'Lépésálló EPS 5 cm fektetése', 'Lépésálló EPS 5 cm fektetése', 'm2', 0.00, 0.08, 0.08, 'kézi', 0.05, 'Tartalmazza: a lépésálló EPS fektetését. Anyag: EPS-LEP-5 1,05 m2. Nem tartalmazza: az aljzatbetont (KM-ALJZAT). Egy padlón egy vastagság. m2 = alapterület.', 'Szakmai becslés: 5 cm lépésálló EPS kb. 0,08 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 3, 1),
(621, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-EPS-8', 'Lépésálló EPS 8 cm fektetése', 'Lépésálló EPS 8 cm fektetése', 'm2', 0.00, 0.09, 0.09, 'kézi', 0.05, 'Tartalmazza: a lépésálló EPS fektetését. Anyag: EPS-LEP-8 1,05 m2. Nem tartalmazza: a KM-ALJZAT aljzatot. Egy padlón egy vastagság.', 'Szakmai becslés: 8 cm lépésálló EPS kb. 0,09 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 4, 1),
(622, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-EPS-10', 'Lépésálló EPS 10 cm fektetése', 'Lépésálló EPS 10 cm fektetése', 'm2', 0.00, 0.10, 0.10, 'kézi', 0.05, 'Tartalmazza: a lépésálló EPS fektetését. Anyag: EPS-LEP-10 1,05 m2. Alapértelmezett földszinti lépésálló réteg, ha a kiírás nem kér mást. Nem tartalmazza: a KM-ALJZAT aljzatot.', 'Szakmai becslés: 10 cm lépésálló EPS kb. 0,10 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 5, 1),
(623, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-XPS', 'XPS padlószigetelés fektetése', 'XPS padlószigetelés fektetése', 'm2', 0.00, 0.12, 0.12, 'kézi', 0.05, 'Tartalmazza: az XPS fektetését. Anyag: XPS-PADLO 1,05 m2. Ha a kiírás XPS-t kér nedves vagy nagyobb terhelésű padlóra. Nem tartalmazza: a KM-ALJZAT aljzatot.', 'Szakmai becslés: XPS padlószigetelés kb. 0,12 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 6, 1),
(624, 'Szigetelés', 'Belső lépésálló', 'SZ-PAD-LEPHANG', 'Lépéshang-szigetelés fektetése', 'Lépéshang-szigetelés fektetése', 'm2', 0.00, 0.07, 0.07, 'kézi', 0.05, 'Tartalmazza: a lépéshang-szigetelő lemez fektetését. Anyag: LEPHANG 1,05 m2. Emeleti födémnél tipikus, ha a kiírás kéri. Nem tartalmazza: a KM-ALJZAT aljzatot. m2 = alapterület.', 'Szakmai becslés: lépéshang-szigetelés kb. 0,07 szakmunkásóra/m2, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/m2.', 7, 1);

INSERT INTO szakagi_norma_anyag (norma_id, anyag_id, szerep, mennyiseg_per_egyseg, egyseg, veszteseg, sorrend) VALUES
(602, 601, 'ALAPOZO', 0.20, 'kg', 0.05, 1),
(603, 604, 'EPS-HOM-10', 1.05, 'm2', 0.05, 1),
(603, 602, 'RAG-EPS', 5.00, 'kg', 0.05, 2),
(604, 605, 'EPS-HOM-12', 1.05, 'm2', 0.05, 1),
(604, 602, 'RAG-EPS', 5.00, 'kg', 0.05, 2),
(605, 606, 'EPS-HOM-15', 1.05, 'm2', 0.05, 1),
(605, 602, 'RAG-EPS', 5.00, 'kg', 0.05, 2),
(606, 607, 'EPS-HOM-16', 1.05, 'm2', 0.05, 1),
(606, 602, 'RAG-EPS', 5.00, 'kg', 0.05, 2),
(607, 608, 'EPS-HOM-G15', 1.05, 'm2', 0.05, 1),
(607, 602, 'RAG-EPS', 5.00, 'kg', 0.05, 2),
(608, 609, 'KOZET-HOM-10', 1.05, 'm2', 0.05, 1),
(608, 603, 'RAG-KOZET', 6.00, 'kg', 0.05, 2),
(609, 610, 'KOZET-HOM-15', 1.05, 'm2', 0.05, 1),
(609, 603, 'RAG-KOZET', 6.00, 'kg', 0.05, 2),
(610, 611, 'DUBEL-HOM', 6.00, 'db', 0.05, 1),
(611, 614, 'INDITO', 1.00, 'fm', 0.05, 1),
(612, 613, 'ELVEDO-HOSZ', 1.05, 'fm', 0.05, 1),
(613, 610, 'KOZET-HOM-15', 0.25, 'm2', 0.05, 1),
(613, 603, 'RAG-KOZET', 1.50, 'kg', 0.05, 2),
(614, 604, 'EPS-HOM-10', 0.30, 'm2', 0.08, 1),
(614, 602, 'RAG-EPS', 1.20, 'kg', 0.05, 2),
(615, 612, 'HALO-UV', 1.10, 'm2', 0.08, 1),
(615, 602, 'RAG-EPS', 4.00, 'kg', 0.05, 2),
(616, 601, 'ALAPOZO', 0.20, 'kg', 0.05, 1),
(616, 615, 'SZINVAK', 2.50, 'kg', 0.08, 2),
(617, 616, 'XPS-LAB', 1.05, 'm2', 0.05, 1),
(617, 602, 'RAG-EPS', 5.00, 'kg', 0.05, 2),
(618, 617, 'PEREM', 1.05, 'fm', 0.05, 1),
(619, 618, 'FOL-PADLO', 1.10, 'm2', 0.10, 1),
(620, 619, 'EPS-LEP-5', 1.05, 'm2', 0.05, 1),
(621, 620, 'EPS-LEP-8', 1.05, 'm2', 0.05, 1),
(622, 621, 'EPS-LEP-10', 1.05, 'm2', 0.05, 1),
(623, 622, 'XPS-PADLO', 1.05, 'm2', 0.05, 1),
(624, 623, 'LEPHANG', 1.05, 'm2', 0.05, 1);
