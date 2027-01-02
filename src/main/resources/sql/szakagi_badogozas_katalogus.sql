-- Bádogozás katalógus családi ház magastetőjéhez.
-- MySQL-mérvadó. Java lista nem tölti. Árat ez a fájl nem ír.
-- Azonosítók 501-től. KM-KEM kéményfalazás és KM-PARKANY kő könyöklő nem ez a kör.
-- Első szállítás: mind a 18 anyag árazatlan.

INSERT INTO szakagi_anyag (id, szakag, gyarto, cikkszam, nev, kategoria, egyseg, kiszereles, adatlap_url, kereso_url, megjegyzes, aktiv) VALUES
(501, 'Bádogozás', '', 'CSAT-SZIN', 'Függőeresz csatorna, színes', 'Ereszcsatorna', 'fm', 'szál, jellemzően 4 m', '', '', 'Alapértelmezett új ház: színes 333-as függőeresz. Ár külön fájlban, ha a forrás él.', 1),
(502, 'Bádogozás', '', 'CSAT-HORG', 'Függőeresz csatorna, horganyzott', 'Ereszcsatorna', 'fm', 'fm', '', '', 'Felújítás, olcsóbb kiírás. Árazatlan: a Tondach lista színes rendszert áraz, horganyzott nettó fm nincs azonosítva.', 1),
(503, 'Bádogozás', '', 'LEFOLY-SZIN', 'Lefolyócső, színes', 'Lefolyó', 'fm', 'szál, jellemzően 3 m', '', '', 'Színes 100-as lefolyó. Ár külön fájlban, ha a forrás él.', 1),
(504, 'Bádogozás', '', 'LEFOLY-HORG', 'Lefolyócső, horganyzott', 'Lefolyó', 'fm', 'fm', '', '', 'Horganyzott lefolyó. Árazatlan: nincs azonosított nettó fm ár.', 1),
(505, 'Bádogozás', '', 'KAMPO', 'Csatornakampó', 'Ereszcsatorna', 'db', 'db', '', '', 'Ereszcsatorna tartókampó. Ár külön fájlban, ha a forrás él.', 1),
(506, 'Bádogozás', '', 'SZOGL', 'Csatornaszeglet', 'Ereszcsatorna', 'db', 'db', '', '', 'Külső vagy belső sarok. Ár külön fájlban, ha a forrás él.', 1),
(507, 'Bádogozás', '', 'BETORK', 'Betorkolló csonk', 'Ereszcsatorna', 'db', 'db', '', '', 'Lefolyó indítása. Ár külön fájlban, ha a forrás él.', 1),
(508, 'Bádogozás', '', 'BILINCS', 'Lefolyóbilincs', 'Lefolyó', 'db', 'db', '', '', 'Lefolyócső rögzítése. Ár külön fájlban, ha a forrás él.', 1),
(509, 'Bádogozás', '', 'VEGLEMEZ', 'Csatorna véglemez', 'Ereszcsatorna', 'db', 'db', '', '', 'Csatorna vége. Ár külön fájlban, ha a forrás él.', 1),
(510, 'Bádogozás', '', 'PARKANY-BADOG', 'Párkánybádog', 'Szegély', 'fm', 'fm', '', '', 'Bádogozott párkány. Nem kő könyöklő. Árazatlan: nincs gyári fm ár, kitalált fm ár tilos.', 1),
(511, 'Bádogozás', '', 'FAL-SZEG', 'Falszegély bádog', 'Szegély', 'fm', 'tekercs, fm', '', '', 'Tető-fal csatlakozás. Ár külön fájlban, ha a forrás él.', 1),
(512, 'Bádogozás', '', 'KEM-BADOG', 'Kéményszegés bádog', 'Kémény', 'db', 'db', '', '', 'Kémény körüli bádog. Típus- és méretfüggő. Árazatlan: nincs azonosított nettó db ár.', 1),
(513, 'Bádogozás', '', 'TET-BADOG', 'Tetőablak burkolókeret / bádog', 'Tetőablak', 'db', 'db', '', '', 'Tetőablak körüli kiegészítő bádog. A nyílászáró kör árazása nem helyettesíti. Árazatlan: típus- és méretfüggő.', 1),
(514, 'Bádogozás', '', 'VAPA-BADOG', 'Vápabádog', 'Vápa', 'fm', 'elem, jellemzően 2 fm', '', '', 'Alapértelmezett vápa. Ár külön fájlban, ha a forrás él.', 1),
(515, 'Bádogozás', '', 'ATTIKA-BADOG', 'Attikabádog', 'Attika', 'fm', 'fm', '', '', 'Attikás vagy lapostetős csatlakozó szegély. Árazatlan: nincs gyári fm ár.', 1),
(516, 'Bádogozás', '', 'OROM-BADOG', 'Oromszegély bádog', 'Szegély', 'fm', 'fm', '', '', 'Ha nem szegélycserép. Árazatlan: nincs gyári fm ár.', 1),
(517, 'Bádogozás', '', 'CSEPP-LEM', 'Eresz cseppentőlemez', 'Eresz', 'fm', 'szál, jellemzően 2 m', '', '', 'Fólia kivezetése az ereszcsatornába. Ár külön fájlban, ha a forrás él.', 1),
(518, 'Bádogozás', '', 'TABLA-LEM', 'Színes táblalemez egyedi szegélyhez', 'Lemez', 'm2', 'tábla 1x2 m', '', '', 'Egyedi szegély alapanyaga. Ár külön fájlban, ha a forrás él.', 1);

INSERT INTO szakagi_norma (id, szakag, kategoria, kod, nev, ajanlat_nev, egyseg, gepora_per_egyseg, szakmunkas_ora_per_egyseg, ora_per_egyseg, gep_tipus, hulladek, megjegyzes, ora_indoklas, sorrend, aktiv) VALUES
(501, 'Bádogozás', 'Felvonulás és előkészítés', 'BA-FEL-SZALL', 'Bádogos felvonulás, anyag helyszínre hordása', 'Bádogos felvonulás, anyag helyszínre hordása', 'tétel', 0.30, 1.70, 2.00, 'teherautó', 0, 'Tartalmazza: kiszállítás, lerakás, helyszínre hordás. Nem tartalmazza: az ács állványt, ha az már áll. Minden bádogmunka elején.', 'Szakmai becslés: családi ház bádogos felvonulása kb. 2 óra. A segéd ideje a szakmunkásórában van. Nem Ft/tétel díj.', 1, 1),

(502, 'Bádogozás', 'Ereszcsatorna és lefolyó', 'BA-ERESZ-SZIN', 'Függőeresz csatorna, színes', 'Függőeresz csatorna, színes', 'fm', 0.00, 0.28, 0.28, 'kézi', 0.08, 'Tartalmazza: csatorna, kampó kb. 1,5 db/fm, véglemez a végeken átlagolva 0,08 db/fm, lejtés, toldás. Anyag: CSAT-SZIN, KAMPO, VEGLEMEZ. Alapértelmezett új ház. Nem tartalmazza: a homlokdeszkát, a telken belüli elvezetést. Egy házon színes vagy horganyzott rendszer.', 'Szakmai becslés: színes függőeresz kb. 0,28 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 1, 1),
(503, 'Bádogozás', 'Ereszcsatorna és lefolyó', 'BA-ERESZ-HORG', 'Függőeresz csatorna, horganyzott', 'Függőeresz csatorna, horganyzott', 'fm', 0.00, 0.30, 0.30, 'kézi', 0.08, 'Tartalmazza: horganyzott csatorna, kampó. Anyag: CSAT-HORG, KAMPO. Felújítás, olcsóbb kiírás.', 'Szakmai becslés: horganyzott függőeresz kb. 0,30 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 2, 1),
(504, 'Bádogozás', 'Ereszcsatorna és lefolyó', 'BA-LEFOLYO-SZIN', 'Lefolyócső, színes', 'Lefolyócső, színes', 'fm', 0.00, 0.22, 0.22, 'kézi', 0.08, 'Tartalmazza: színes lefolyó, bilincs. Anyag: LEFOLY-SZIN, BILINCS. Színes rendszer.', 'Szakmai becslés: színes lefolyó kb. 0,22 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 3, 1),
(505, 'Bádogozás', 'Ereszcsatorna és lefolyó', 'BA-LEFOLYO-HORG', 'Lefolyócső, horganyzott', 'Lefolyócső, horganyzott', 'fm', 0.00, 0.24, 0.24, 'kézi', 0.08, 'Tartalmazza: horganyzott lefolyó, bilincs. Anyag: LEFOLY-HORG, BILINCS. Horganyzott rendszer.', 'Szakmai becslés: horganyzott lefolyó kb. 0,24 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 4, 1),
(506, 'Bádogozás', 'Ereszcsatorna és lefolyó', 'BA-SZOGLET', 'Csatornaszeglet', 'Csatornaszeglet', 'db', 0.00, 0.35, 0.35, 'kézi', 0, 'Tartalmazza: a szeglet beépítését. Anyag: SZOGL 1 db. Külső vagy belső sarok.', 'Szakmai becslés: csatornaszeglet kb. 0,35 szakmunkásóra/db, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/db.', 5, 1),
(507, 'Bádogozás', 'Ereszcsatorna és lefolyó', 'BA-BETORK', 'Betorkolló csonk', 'Betorkolló csonk', 'db', 0.00, 0.30, 0.30, 'kézi', 0, 'Tartalmazza: a betorkolló beépítését. Anyag: BETORK 1 db. Lefolyó indítása.', 'Szakmai becslés: betorkolló csonk kb. 0,30 szakmunkásóra/db, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/db.', 6, 1),

(508, 'Bádogozás', 'Párkány és falszegély', 'BA-PARKANY', 'Párkánybádog', 'Párkánybádog', 'fm', 0.00, 0.32, 0.32, 'kézi', 0.08, 'Tartalmazza: a bádogozott párkányt. Anyag: PARKANY-BADOG 1,05 fm. A kőműves KM-PARKANY a kő / falazott könyöklő. Egy párkányon egy anyag.', 'Szakmai becslés: párkánybádog kb. 0,32 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 1, 1),
(509, 'Bádogozás', 'Párkány és falszegély', 'BA-FAL', 'Falszegély', 'Falszegély', 'fm', 0.00, 0.30, 0.30, 'kézi', 0.08, 'Tartalmazza: a tető-fal csatlakozó szegélyt. Anyag: FAL-SZEG 1,05 fm.', 'Szakmai becslés: falszegély kb. 0,30 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 2, 1),
(510, 'Bádogozás', 'Párkány és falszegély', 'BA-CSEPPEM', 'Eresz cseppentőlemez', 'Eresz cseppentőlemez', 'fm', 0.00, 0.12, 0.12, 'kézi', 0.05, 'Tartalmazza: a cseppentőlemez elhelyezését. Anyag: CSEPP-LEM 1,05 fm. Fólia kivezetése az ereszcsatornába.', 'Szakmai becslés: cseppentőlemez kb. 0,12 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 3, 1),

(511, 'Bádogozás', 'Kémény és tetőablak', 'BA-KEMENY', 'Kéményszegés, kémény körüli bádog', 'Kéményszegés, kémény körüli bádog', 'db', 0.00, 2.40, 2.40, 'kézi', 0.08, 'Tartalmazza: kémény körüli bádog, hátszegély, oldalszegély. Anyag: KEM-BADOG, FAL-SZEG. Nem tartalmazza: a kémény falazását vagy rendszerkéményét, az ácskeretet. Kéményáttörés a héjazaton.', 'Szakmai becslés: kéményszegés kb. 2,40 szakmunkásóra/db, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/db.', 1, 1),
(512, 'Bádogozás', 'Kémény és tetőablak', 'BA-TETABLAK', 'Tetőablak körüli bádog / burkolókeret', 'Tetőablak körüli bádog vagy burkolókeret', 'db', 0.00, 1.60, 1.60, 'kézi', 0, 'Tartalmazza: a tetőablak körüli kiegészítő bádogot, ha a nyílászáró tétel külső vízzárása nem fedi a teljes burkolókeretet. Anyag: TET-BADOG 1 db. A tetőtéri ablak termékét nem duplázza.', 'Szakmai becslés: tetőablak körüli bádog kb. 1,60 szakmunkásóra/db, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/db.', 2, 1),

(513, 'Bádogozás', 'Vápa, attika, oromszegély', 'BA-VAPA', 'Vápa bádog', 'Vápa bádog', 'fm', 0.00, 0.38, 0.38, 'kézi', 0.08, 'Tartalmazza: a bádog vápa kialakítását. Anyag: VAPA-BADOG 1,05 fm. Alapértelmezett vápa. Egy vápán BA-VAPA vagy TF-VAPA-CS.', 'Szakmai becslés: vápa bádog kb. 0,38 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 1, 1),
(514, 'Bádogozás', 'Vápa, attika, oromszegély', 'BA-ATTIKA', 'Attikafal bádogozása', 'Attikafal bádogozása', 'fm', 0.00, 0.42, 0.42, 'kézi', 0.08, 'Tartalmazza: az attika bádogozását. Anyag: ATTIKA-BADOG 1,05 fm. Attikás vagy lapostetős csatlakozás. A lapostető teljes vízszigetelése nem ez a kör.', 'Szakmai becslés: attikabádog kb. 0,42 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 2, 1),
(515, 'Bádogozás', 'Vápa, attika, oromszegély', 'BA-OROM', 'Oromszegély bádog', 'Oromszegély bádog', 'fm', 0.00, 0.28, 0.28, 'kézi', 0.08, 'Tartalmazza: a bádog oromszegélyt. Anyag: OROM-BADOG 1,05 fm. Ha nem szegélycserép. Egy ormon BA-OROM vagy TF-SZEGELY.', 'Szakmai becslés: oromszegély bádog kb. 0,28 szakmunkásóra/fm, segéddel. A segéd ideje a szakmunkásórában van. Nem Ft/fm.', 3, 1);

INSERT INTO szakagi_norma_anyag (norma_id, anyag_id, szerep, mennyiseg_per_egyseg, egyseg, veszteseg, sorrend) VALUES
(502, 501, 'CSAT-SZIN', 1.05, 'fm', 0.08, 1),
(502, 505, 'KAMPO', 1.50, 'db', 0.05, 2),
(502, 509, 'VEGLEMEZ', 0.08, 'db', 0, 3),
(503, 502, 'CSAT-HORG', 1.05, 'fm', 0.08, 1),
(503, 505, 'KAMPO', 1.50, 'db', 0.05, 2),
(504, 503, 'LEFOLY-SZIN', 1.05, 'fm', 0.08, 1),
(504, 508, 'BILINCS', 0.67, 'db', 0.05, 2),
(505, 504, 'LEFOLY-HORG', 1.05, 'fm', 0.08, 1),
(505, 508, 'BILINCS', 0.67, 'db', 0.05, 2),
(506, 506, 'SZOGL', 1.00, 'db', 0, 1),
(507, 507, 'BETORK', 1.00, 'db', 0, 1),
(508, 510, 'PARKANY-BADOG', 1.05, 'fm', 0.08, 1),
(509, 511, 'FAL-SZEG', 1.05, 'fm', 0.08, 1),
(510, 517, 'CSEPP-LEM', 1.05, 'fm', 0.05, 1),
(511, 512, 'KEM-BADOG', 1.00, 'db', 0, 1),
(511, 511, 'FAL-SZEG', 4.00, 'fm', 0.08, 2),
(512, 513, 'TET-BADOG', 1.00, 'db', 0, 1),
(513, 514, 'VAPA-BADOG', 1.05, 'fm', 0.08, 1),
(514, 515, 'ATTIKA-BADOG', 1.05, 'fm', 0.08, 1),
(515, 516, 'OROM-BADOG', 1.05, 'fm', 0.08, 1);
