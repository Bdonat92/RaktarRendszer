package EpuletTervezo;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszFelulet;
import MunkaKezeles.gipszarajanlat.GipszHelyiseg;
import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszNyilas;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletMennyisegTest {

    @Test
    void teglalapNegyFalEgyAjtoNetto() {
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.szamol(teglalapAjtoJson());
        List<EpuletMennyisegSor> falak = mind(sorok, "SZARAZEPITES", "m2");
        assertEquals(4, falak.size());
        assertEquals(8.91, falak.get(0).quantity, 0.001);
        assertTrue(falak.get(0).label.contains("w1"));
        assertEquals("w1", falak.get(0).falId);
        assertEquals(8.10, falak.get(1).quantity, 0.001);
        assertTrue(falak.get(1).label.contains("w2"));
        assertEquals(10.80, falak.get(2).quantity, 0.001);
        assertTrue(falak.get(2).label.contains("w3"));
        assertEquals(8.10, falak.get(3).quantity, 0.001);
        assertTrue(falak.get(3).label.contains("w4"));
        assertEquals(35.91, osszeg(falak), 0.001);
        List<EpuletMennyisegSor> ajtok = mind(sorok, "NYILASZARO", "db");
        assertEquals(1, ajtok.size());
        EpuletMennyisegSor ajto = ajtok.get(0);
        assertEquals(1, ajto.quantity, 0.001);
        assertEquals(0.9, ajto.szelessegM, 0.001);
        assertEquals(2.1, ajto.magassagM, 0.001);
        assertEquals("Ajtó o1", ajto.label);
        assertEquals("w1", ajto.falId);
        assertNull(keres(sorok, "FESTES", "m2"));
        assertNull(keres(sorok, "BURKOLAS", "m2"));
    }

    @Test
    void teglalapFalankentKeziMennyisegNemVonodikLeUjra() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.importSorok(teglalapAjtoJson());
        EpuletAjanlatBeemel.Osszegzes osszeg = EpuletAjanlatBeemel.beemel(ajanlat, sorok, List.of(), 0.05);
        assertEquals(4, osszeg.szarazTetel);
        assertEquals(35.91, osszeg.szarazM2, 0.001);
        assertEquals(1, osszeg.nyilasBeirva);
        assertEquals(1, ajanlat.helyisegek.size());
        List<GipszFelulet> feluletek = ajanlat.helyisegek.get(0).feluletek;
        assertEquals(4, feluletek.size());
        double kezi = 0;
        int nyilas = 0;
        for (GipszFelulet felulet : feluletek) {
            assertNotNull(felulet.mennyisegKezi);
            assertEquals(0, felulet.hosszM, 0.001);
            assertEquals(0, felulet.magassagM, 0.001);
            kezi += felulet.mennyisegKezi;
            nyilas += felulet.nyilasok.size();
        }
        assertEquals(35.91, kezi, 0.001);
        assertEquals(1, nyilas);
        GipszFelulet ajtos = feluletek.get(0);
        assertTrue(ajtos.nev.contains("w1"));
        assertEquals(8.91, ajtos.mennyisegKezi, 0.001);
        assertEquals(1, ajtos.nyilasok.size());
        assertEquals(0.9, ajtos.nyilasok.get(0).szelessegM, 0.001);
        assertEquals(2.1, ajtos.nyilasok.get(0).magassagM, 0.001);
        assertTrue(feluletek.get(1).nyilasok.isEmpty());
        assertEquals(8.10, feluletek.get(1).mennyisegKezi, 0.001);
        assertEquals(10.80, feluletek.get(2).mennyisegKezi, 0.001);
        assertEquals(8.10, feluletek.get(3).mennyisegKezi, 0.001);
    }

    @Test
    void kilogoNyilasNemVonodikLe() {
        String json = """
                {
                  "walls": [{"id": "w1", "discipline": "FALAZAT", "lengthMm": 4000, "heightMm": 2700}],
                  "openings": [{"id": "o1", "wallId": "w1", "kind": "AJTO", "offsetMm": 3500, "widthMm": 900, "heightMm": 2100}]
                }
                """;
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.szamol(json);
        assertEquals(10.80, keres(sorok, "FALAZAT", "m2").quantity, 0.001);
        assertEquals(1, keres(sorok, "NYILASZARO", "db").quantity, 0.001);
    }

    @Test
    void szelesebbNyilasNemVonodikLe() {
        String json = """
                {"walls":[{"lengthMm":1000,"heightMm":2700,"openings":[{"widthMm":5000,"heightMm":2100}]}]}
                """;
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.szamol(json);
        EpuletMennyisegSor fal = keres(sorok, "SZARAZEPITES", "m2");
        assertNotNull(fal);
        assertEquals(2.70, fal.quantity, 0.001);
        assertEquals(1, keres(sorok, "NYILASZARO", "db").quantity, 0.001);
    }

    @Test
    void nyomvonalKetPont() {
        String json = """
                {"routes":[{"points":[{"x":0,"y":0},{"x":2000,"y":0}]}]}
                """;
        EpuletMennyisegSor ut = keres(EpuletMennyiseg.szamol(json), "GEPESZET", "m");
        assertNotNull(ut);
        assertEquals(2.00, ut.quantity, 0.001);
    }

    @Test
    void atloOtMeter() {
        String json = """
                {"routes":[{"discipline":"GEPESZET","points":[{"x":0,"y":0},{"x":3000,"y":4000}]}]}
                """;
        assertEquals(5.00, keres(EpuletMennyiseg.szamol(json), "GEPESZET", "m").quantity, 0.001);
    }

    @Test
    void villamosSzerelvenyDarab() {
        String json = """
                {"electrical":[
                  {"id":"e1","kind":"DUGALJ","x":100,"y":200,"eszkozId":null},
                  {"id":"e2","kind":"KAPCSZO","x":300,"y":200,"eszkozId":7}
                ]}
                """;
        EpuletMennyisegSor db = keres(EpuletMennyiseg.szamol(json), "VILLAMOS", "db");
        assertNotNull(db);
        assertEquals(2, db.quantity, 0.001);
    }

    @Test
    void szakagokNemAdodnakOssze() {
        String json = """
                {"walls":[
                  {"discipline":"SZARAZEPITES","lengthMm":4000,"heightMm":2700},
                  {"discipline":"FALAZAT","lengthMm":3000,"heightMm":2700}
                ]}
                """;
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.szamol(json);
        assertEquals(10.80, keres(sorok, "SZARAZEPITES", "m2").quantity, 0.001);
        assertEquals(8.10, keres(sorok, "FALAZAT", "m2").quantity, 0.001);
    }

    @Test
    void vegpontHossz() {
        String json = """
                {"walls":[{"x1":0,"y1":0,"x2":4000,"y2":0,"heightMm":2700}]}
                """;
        assertEquals(10.80, keres(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2").quantity, 0.001);
    }

    @Test
    void quantityLinesAzAjanlatForrasa() {
        String json = """
                {
                  "model": {
                    "schemaVersion": 1,
                    "walls": [{"lengthMm":4000,"heightMm":2700}]
                  },
                  "quantityLines": [
                    {"discipline":"FESTES","roomName":"Nappali","unit":"m2","quantity":12.5,"label":"Festés"},
                    {"discipline":"SZARAZEPITES","roomName":"Nappali","eszkozId":5,"unit":"m2","quantity":4,"label":"Válaszfal"}
                  ]
                }
                """;
        assertEquals(10.80, keres(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2").quantity, 0.001);
        List<EpuletMennyisegSor> be = EpuletMennyiseg.importSorok(json);
        assertEquals(2, be.size());
        assertEquals("FESTES", be.get(0).discipline);
        assertEquals(12.5, be.get(0).quantity, 0.001);
        assertEquals("Nappali", be.get(0).roomName);
        EpuletMennyisegSor fal = keres(be, "SZARAZEPITES", "m2");
        assertNotNull(fal);
        assertEquals(4, fal.quantity, 0.001);
        assertEquals(Integer.valueOf(5), fal.eszkozId);
    }

    @Test
    void termekBurkolatAzonositojaMegmarad() {
        String json = """
                {
                  "quantityLines": [
                    {"discipline":"BURKOLAS","roomName":"Nappali","eszkozId":-4626,"unit":"m2","quantity":12,"label":"MARAZZI TREVERKLOOK HONEY burkolat"}
                  ]
                }
                """;
        List<EpuletMennyisegSor> be = EpuletMennyiseg.importSorok(json);
        assertEquals(1, be.size());
        assertEquals("BURKOLAS", be.get(0).discipline);
        assertEquals(12, be.get(0).quantity, 0.001);
        assertEquals(Integer.valueOf(-4626), be.get(0).eszkozId);
        assertEquals("MARAZZI TREVERKLOOK HONEY burkolat", be.get(0).label);
    }

    @Test
    void uresQuantityLinesNemEsikVisszaAGeometriara() {
        String json = """
                {"walls":[{"lengthMm":1000,"heightMm":1000}],"quantityLines":[]}
                """;
        assertTrue(EpuletMennyiseg.importSorok(json).isEmpty());
        assertEquals(1.00, keres(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2").quantity, 0.001);
    }

    @Test
    void mennyisegNelkulAGeometriaMarad() {
        String json = """
                {"schemaVersion":1,"walls":[{"lengthMm":1000,"heightMm":1000}]}
                """;
        assertEquals(1.00, keres(EpuletMennyiseg.importSorok(json), "SZARAZEPITES", "m2").quantity, 0.001);
    }

    @Test
    void szarazepitesKeziMennyisegNyilasMerettel() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.haszonSzazalek = 12;
        ajanlat.haszonKezi = true;
        GipszNorma norma = new GipszNorma();
        norma.id = 42;
        norma.eszkozId = 5;
        norma.nev = "Norma név";
        norma.egyseg = "m2";

        EpuletMennyisegSor fal = new EpuletMennyisegSor();
        fal.discipline = "SZARAZEPITES";
        fal.unit = "m2";
        fal.quantity = 35.91;
        fal.label = "Válaszfal";
        fal.roomName = "Nappali";
        fal.eszkozId = 5;

        EpuletMennyisegSor ajto = new EpuletMennyisegSor();
        ajto.discipline = "NYILASZARO";
        ajto.unit = "db";
        ajto.quantity = 1;
        ajto.label = "Ajtó";
        ajto.roomName = "Nappali";
        ajto.szelessegM = 0.9;
        ajto.magassagM = 2.1;

        EpuletMennyisegSor komuves = new EpuletMennyisegSor();
        komuves.discipline = "FALAZAT";
        komuves.unit = "m2";
        komuves.quantity = 10;
        komuves.roomName = "Pince";
        komuves.label = "Falazás";

        EpuletAjanlatBeemel.Osszegzes osszeg = EpuletAjanlatBeemel.beemel(
                ajanlat, List.of(fal, ajto, komuves), List.of(norma), 0.05);

        assertEquals(12, ajanlat.haszonSzazalek, 0.001);
        assertTrue(ajanlat.haszonKezi);
        assertEquals(1, ajanlat.helyisegek.size());
        GipszHelyiseg hely = ajanlat.helyisegek.get(0);
        assertEquals("Nappali", hely.nev);
        assertEquals(1, hely.feluletek.size());
        GipszFelulet felulet = hely.feluletek.get(0);
        assertEquals("Válaszfal", felulet.nev);
        assertEquals(35.91, felulet.mennyisegKezi, 0.001);
        assertEquals(42, felulet.normaId);
        assertFalse(felulet.egyedi);
        assertNull(felulet.haszonSzazalekKezi);
        assertEquals(1, felulet.nyilasok.size());
        assertEquals(0.9, felulet.nyilasok.get(0).szelessegM, 0.001);
        assertEquals(2.1, felulet.nyilasok.get(0).magassagM, 0.001);
        assertEquals(10, osszeg.komuvesM2, 0.001);
        assertEquals(1, osszeg.nyilasBeirva);
    }

    @Test
    void nyilasMeretNelkulNemKeletkezikNyilas() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        EpuletMennyisegSor fal = new EpuletMennyisegSor();
        fal.discipline = "SZARAZEPITES";
        fal.unit = "m2";
        fal.quantity = 35.91;
        fal.label = "Fal";
        EpuletMennyisegSor ajto = new EpuletMennyisegSor();
        ajto.discipline = "NYILASZARO";
        ajto.unit = "db";
        ajto.quantity = 1;
        ajto.label = "Ajtó";
        EpuletAjanlatBeemel.beemel(ajanlat, List.of(fal, ajto), List.of(), 0.05);
        GipszFelulet felulet = ajanlat.helyisegek.get(0).feluletek.get(0);
        assertEquals(35.91, felulet.mennyisegKezi, 0.001);
        assertTrue(felulet.nyilasok.isEmpty());
        assertTrue(felulet.egyedi);
    }

    @Test
    void burkoltDokumentumTetovelEsIsmeretlenSzakaggalNemDob() {
        String json = """
                {
                  "model": {
                    "schemaVersion": 1,
                    "unit": "mm",
                    "name": "minta",
                    "roofs": [{
                      "id": "t1",
                      "kind": "NYEREG",
                      "eszkozId": null,
                      "roomIds": [],
                      "pitchPermille": 300,
                      "eaveMm": 0
                    }],
                    "walls": [
                      {"id": "w1", "discipline": "SZARAZEPITES", "lengthMm": 4000, "heightMm": 2700},
                      {"id": "w2", "discipline": "FALAZAT", "lengthMm": 3000, "heightMm": 2700}
                    ]
                  },
                  "roomNames": {"r1": "Konyha"},
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "roomName": "Konyha", "unit": "m2", "quantity": 8.91, "label": "Szárazépítés w1"},
                    {"discipline": "FALAZAT", "roomName": "Konyha", "unit": "m2", "quantity": 8.10, "label": "Falazat w2"},
                    {"discipline": "TETO", "roomName": "Konyha", "unit": "m2", "quantity": 12.53, "label": "Tető t1"},
                    {"discipline": "NEMLETEZO", "unit": "m2", "quantity": 99, "label": "ismeretlen"}
                  ]
                }
                """;
        EpuletMennyiseg.ellenoriz(json);
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.importSorok(json);
        assertEquals(2, sorok.size());
        EpuletMennyisegSor szaraz = keres(sorok, "SZARAZEPITES", "m2");
        EpuletMennyisegSor falazat = keres(sorok, "FALAZAT", "m2");
        assertNotNull(szaraz);
        assertNotNull(falazat);
        assertEquals(8.91, szaraz.quantity, 0.001);
        assertEquals("Konyha", szaraz.roomName);
        assertEquals(8.10, falazat.quantity, 0.001);
        assertNull(keres(sorok, "TETO", "m2"));
        assertEquals(10.80, keres(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2").quantity, 0.001);
        assertEquals(8.10, keres(EpuletMennyiseg.szamol(json), "FALAZAT", "m2").quantity, 0.001);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        EpuletAjanlatBeemel.Osszegzes osszeg = EpuletAjanlatBeemel.beemel(ajanlat, sorok, List.of(), 0.05);
        assertEquals(8.91, osszeg.szarazM2, 0.001);
        assertEquals(8.10, osszeg.komuvesM2, 0.001);
        assertTrue(osszeg.egyeb.isEmpty());
    }

    @Test
    void regiModellExtrakNelkulAFalakbolSzamol() {
        String json = teglalapAjtoJson().replace(
                "\"routes\": []",
                "\"routes\": [], \"butorok\": [{\"id\": \"a1\", \"kind\": \"AGY\"}],"
                        + " \"lepcok\": [{\"id\": \"l1\", \"widthMm\": 1000}],"
                        + " \"pillerek\": [{\"id\": \"c1\", \"widthMm\": 300}]");
        List<EpuletMennyisegSor> sorok = EpuletMennyiseg.importSorok(json);
        assertEquals(35.91, osszeg(mind(sorok, "SZARAZEPITES", "m2")), 0.001);
        assertNull(keres(sorok, "BERENDEZES", "db"));
        assertNull(keres(sorok, "LEPCSO", "m2"));
        assertNull(keres(sorok, "PILLER", "m3"));
        assertNull(keres(sorok, "FALALLAPOT", "m2"));
        assertNull(keres(sorok, "KONSZIGNACIO", "db"));

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.haszonSzazalek = 12;
        ajanlat.haszonKezi = true;
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(ajanlat, sorok, List.of(), 0.05);
        assertEquals(35.91, osszegzes.szarazM2, 0.001);
        assertEquals(1, osszegzes.nyilasBeirva);
        assertTrue(osszegzes.egyeb.isEmpty());
        assertEquals(12, ajanlat.haszonSzazalek, 0.001);
        assertTrue(ajanlat.haszonKezi);
    }

    @Test
    void berendezesEsLepcsoAzOsszesitobeKerulNemGipsz() {
        String json = """
                {
                  "schemaVersion": 1,
                  "model": {
                    "schemaVersion": 1,
                    "walls": [{"discipline": "SZARAZEPITES", "lengthMm": 4000, "heightMm": 2700}]
                  },
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 35.91, "label": "Szárazépítés w1"},
                    {"discipline": "BERENDEZES", "unit": "db", "quantity": 2, "label": "Berendezés Ágy 2000×1600"},
                    {"discipline": "LEPCSO", "unit": "m2", "quantity": 4.32, "label": "Lépcső 16 fok, 1000 mm"},
                    {"discipline": "LEPCSO", "unit": "db", "quantity": 1, "label": "Lépcső 16 fok, 1000 mm"},
                    {"discipline": "PILLER", "unit": "db", "quantity": 1, "label": "Pillér"},
                    {"discipline": "PILLER", "unit": "m3", "quantity": 0.243, "label": "Pillér"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 27.81, "label": "Új fal"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 8.10, "label": "Bontandó fal"},
                    {"discipline": "RETEGRAD", "unit": "m3", "quantity": 0.081, "label": "Vakolat 10 mm"},
                    {"discipline": "KONSZIGNACIO", "unit": "db", "quantity": 1, "label": "Ajtó 900×2100", "widthMm": 900, "heightMm": 2100},
                    {"discipline": "TETO", "unit": "m2", "quantity": 12.53, "label": "Tető t1"},
                    {"discipline": "NEMLETEZO", "unit": "m2", "quantity": 99, "label": "ismeretlen"}
                  ]
                }
                """;
        assertEquals(10.80, keres(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2").quantity, 0.001);
        List<EpuletMennyisegSor> be = EpuletMennyiseg.importSorok(json);
        assertEquals(10, be.size());
        assertEquals(35.91, keres(be, "SZARAZEPITES", "m2").quantity, 0.001);
        assertEquals(2, keres(be, "BERENDEZES", "db").quantity, 0.001);
        assertEquals(4.32, keres(be, "LEPCSO", "m2").quantity, 0.001);
        assertEquals(1, keres(be, "LEPCSO", "db").quantity, 0.001);
        assertEquals(0.243, keres(be, "PILLER", "m3").quantity, 0.0001);
        List<EpuletMennyisegSor> allapot = mind(be, "FALALLAPOT", "m2");
        assertEquals(2, allapot.size());
        assertEquals(27.81, allapot.get(0).quantity, 0.001);
        assertEquals("Új fal", allapot.get(0).label);
        assertEquals(8.10, allapot.get(1).quantity, 0.001);
        assertEquals("Bontandó fal", allapot.get(1).label);
        EpuletMennyisegSor konszig = keres(be, "KONSZIGNACIO", "db");
        assertNotNull(konszig);
        assertEquals(0.9, konszig.szelessegM, 0.001);
        assertEquals(2.1, konszig.magassagM, 0.001);
        assertNull(keres(be, "TETO", "m2"));

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.haszonSzazalek = 12;
        ajanlat.haszonKezi = true;
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(ajanlat, be, List.of(), 0.05);
        assertEquals(12, ajanlat.haszonSzazalek, 0.001);
        assertTrue(ajanlat.haszonKezi);
        assertEquals(35.91, osszegzes.szarazM2, 0.001);
        assertEquals(0, osszegzes.komuvesM2, 0.001);
        assertEquals(0, osszegzes.nyilasDb, 0.001);
        assertEquals(0, osszegzes.nyilasBeirva);
        assertEquals(1, ajanlat.helyisegek.size());
        assertEquals(1, ajanlat.helyisegek.get(0).feluletek.size());
        GipszFelulet felulet = ajanlat.helyisegek.get(0).feluletek.get(0);
        assertEquals("Szárazépítés w1", felulet.nev);
        assertEquals(35.91, felulet.mennyisegKezi, 0.001);
        assertTrue(felulet.nyilasok.isEmpty());
        assertNull(felulet.haszonSzazalekKezi);
        assertTrue(tartalmaz(osszegzes.egyeb, "Berendezés", "Ágy", "2 db"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Lépcső", "4,32", "m²"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Lépcső", "1 db"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Pillér", "1 db"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Pillér", "0,243", "m³"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Falállapot", "Új fal", "27,81"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Falállapot", "Bontandó fal", "8,10"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Falréteg", "Vakolat 10 mm", "0,081", "m³"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Konszignáció", "Ajtó 900×2100", "1 db"));
        assertTrue(osszegzes.szoveg().startsWith("Szárazépítés: 35,91 m²"));
        assertFalse(osszegzes.szoveg().contains("40,23"));
    }

    @Test
    void meretesAjtoQuantityLinesMellettEgyNyilas() {
        String json = """
                {
                  "schemaVersion": 1,
                  "model": %s,
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 8.91, "label": "Szárazépítés w1"},
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 8.10, "label": "Szárazépítés w2"},
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 10.80, "label": "Szárazépítés w3"},
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 8.10, "label": "Szárazépítés w4"},
                    {"discipline": "NYILASZARO", "unit": "db", "quantity": 1, "label": "Ajtó o1"},
                    {"discipline": "KONSZIGNACIO", "unit": "db", "quantity": 1, "label": "Ajtó 900×2100", "widthMm": 900, "heightMm": 2100}
                  ]
                }
                """.formatted(teglalapAjtoJson());
        assertEquals(35.91, osszeg(mind(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2")), 0.001);
        List<EpuletMennyisegSor> be = EpuletMennyiseg.importSorok(json);
        assertEquals(35.91, osszeg(mind(be, "SZARAZEPITES", "m2")), 0.001);
        assertEquals(4, mind(be, "SZARAZEPITES", "m2").size());
        List<EpuletMennyisegSor> ajtok = mind(be, "NYILASZARO", "db");
        assertEquals(1, ajtok.size());
        assertEquals("Ajtó o1", ajtok.get(0).label);
        assertEquals(1, ajtok.get(0).quantity, 0.001);
        assertEquals(0.9, ajtok.get(0).szelessegM, 0.001);
        assertEquals(2.1, ajtok.get(0).magassagM, 0.001);
        assertEquals("w1", ajtok.get(0).falId);
        EpuletMennyisegSor konszig = keres(be, "KONSZIGNACIO", "db");
        assertNotNull(konszig);
        assertEquals("Ajtó 900×2100", konszig.label);
        assertEquals(0.9, konszig.szelessegM, 0.001);
        assertEquals(2.1, konszig.magassagM, 0.001);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.haszonSzazalek = 12;
        ajanlat.haszonKezi = true;
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(ajanlat, be, List.of(), 0.05);
        assertEquals(12, ajanlat.haszonSzazalek, 0.001);
        assertTrue(ajanlat.haszonKezi);
        assertEquals(35.91, osszegzes.szarazM2, 0.001);
        assertEquals(1, osszegzes.nyilasDb, 0.001);
        assertEquals(1, osszegzes.nyilasBeirva);
        assertEquals(1, ajanlat.helyisegek.size());
        List<GipszFelulet> feluletek = ajanlat.helyisegek.get(0).feluletek;
        assertEquals(4, feluletek.size());
        int nyilas = 0;
        double kezi = 0;
        for (GipszFelulet felulet : feluletek) {
            kezi += felulet.mennyisegKezi;
            nyilas += felulet.nyilasok.size();
            assertFalse(felulet.nev.contains("Konszignáció"));
            assertFalse(felulet.nev.contains("900×2100"));
            for (var egy : felulet.nyilasok) {
                assertEquals("Ajtó o1", egy.nev);
                assertEquals(0.9, egy.szelessegM, 0.001);
                assertEquals(2.1, egy.magassagM, 0.001);
                assertFalse(egy.nev.contains("900×2100"));
            }
        }
        assertEquals(35.91, kezi, 0.001);
        assertEquals(1, nyilas);
        assertEquals(8.91, feluletek.get(0).mennyisegKezi, 0.001);
        assertTrue(feluletek.get(0).nev.contains("w1"));
        assertEquals(1, feluletek.get(0).nyilasok.size());
        assertTrue(feluletek.get(1).nyilasok.isEmpty());
        assertTrue(tartalmaz(osszegzes.egyeb, "Konszignáció", "Ajtó 900×2100", "1 db"));
        assertTrue(osszegzes.szoveg().contains("Nyílászáró: 1 db, 1 nyílás mérettel rögzítve."));
        assertTrue(osszegzes.szoveg().startsWith("Szárazépítés: 35,91 m²"));
    }

    @Test
    void azonosUjFalKimaradAzOsszesitoSzovegbol() {
        String json = """
                {
                  "schemaVersion": 1,
                  "model": %s,
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 8.91, "label": "Szárazépítés w1"},
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 8.10, "label": "Szárazépítés w2"},
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 10.80, "label": "Szárazépítés w3"},
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 8.10, "label": "Szárazépítés w4"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 35.91, "label": "Új fal"},
                    {"discipline": "NYILASZARO", "unit": "db", "quantity": 1, "label": "Ajtó o1"},
                    {"discipline": "KONSZIGNACIO", "unit": "db", "quantity": 1, "label": "Ajtó 900×2100", "widthMm": 900, "heightMm": 2100}
                  ]
                }
                """.formatted(teglalapAjtoJson());
        assertEquals(35.91, osszeg(mind(EpuletMennyiseg.szamol(json), "SZARAZEPITES", "m2")), 0.001);
        List<EpuletMennyisegSor> be = EpuletMennyiseg.importSorok(json);
        assertEquals(35.91, osszeg(mind(be, "SZARAZEPITES", "m2")), 0.001);
        EpuletMennyisegSor allapot = keres(be, "FALALLAPOT", "m2");
        assertNotNull(allapot);
        assertEquals("Új fal", allapot.label);
        assertEquals(35.91, allapot.quantity, 0.001);
        EpuletMennyisegSor ajto = keres(be, "NYILASZARO", "db");
        assertNotNull(ajto);
        assertEquals(0.9, ajto.szelessegM, 0.001);
        assertEquals(2.1, ajto.magassagM, 0.001);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        ajanlat.haszonSzazalek = 12;
        ajanlat.haszonKezi = true;
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(ajanlat, be, List.of(), 0.05);
        assertEquals(12, ajanlat.haszonSzazalek, 0.001);
        assertTrue(ajanlat.haszonKezi);
        assertEquals(35.91, osszegzes.szarazM2, 0.001);
        assertEquals(1, osszegzes.nyilasBeirva);
        List<GipszFelulet> feluletek = ajanlat.helyisegek.get(0).feluletek;
        assertEquals(4, feluletek.size());
        double kezi = 0;
        int nyilasDb = 0;
        GipszNyilas nyilas = null;
        for (GipszFelulet felulet : feluletek) {
            kezi += felulet.mennyisegKezi;
            nyilasDb += felulet.nyilasok.size();
            assertFalse(felulet.nev.contains("Új fal"));
            if (!felulet.nyilasok.isEmpty()) {
                nyilas = felulet.nyilasok.get(0);
            }
        }
        assertEquals(35.91, kezi, 0.001);
        assertEquals(1, nyilasDb);
        assertNotNull(nyilas);
        assertEquals("Ajtó o1", nyilas.nev);
        assertEquals(0.9, nyilas.szelessegM, 0.001);
        assertEquals(2.1, nyilas.magassagM, 0.001);
        assertEquals(1, feluletek.get(0).nyilasok.size());
        assertTrue(feluletek.get(1).nyilasok.isEmpty());
        assertFalse(osszegzes.szoveg().contains("Új fal"));
        assertFalse(tartalmaz(osszegzes.egyeb, "Új fal"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Konszignáció", "Ajtó 900×2100", "1 db"));
        String szoveg = osszegzes.szoveg();
        assertFalse(szoveg.contains("0,00"));
        assertFalse(szoveg.contains("0 db"));
        assertTrue(szoveg.contains("35,91"));
        assertTrue(szoveg.contains("Nyílászáró: 1 db"));
        assertTrue(szoveg.contains("Ajtó 900×2100"));
        assertEquals("""
                Szárazépítés: 35,91 m² bekerült az ajánlatba (4 tétel).
                Nyílászáró: 1 db, 1 nyílás mérettel rögzítve.

                Generálkivitelezői összesítő (nem kerül a szárazépítő kalkulációba):
                Konszignáció: Ajtó 900×2100 1 db
                """.stripIndent().strip(), szoveg);
    }

    @Test
    void festesSorMegjelenikNullaKomuvesNem() {
        String json = """
                {
                  "quantityLines": [
                    {"discipline": "FESTES", "unit": "m2", "quantity": 8.91, "label": "Festés nappali"}
                  ]
                }
                """;
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(
                ajanlat, EpuletMennyiseg.importSorok(json), List.of(), 0.05);
        assertEquals(8.91, osszegzes.festesM2, 0.001);
        assertEquals(0, osszegzes.komuvesM2, 0.001);
        assertTrue(ajanlat.helyisegek.isEmpty());
        String szoveg = osszegzes.szoveg();
        assertTrue(szoveg.contains("Festés: 8,91 m²"));
        assertFalse(szoveg.contains("Kőműves"));
    }

    @Test
    void ujFalEsBontandoMindkettoAzOsszesitobenMarad() {
        String json = """
                {
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 10, "label": "Szárazépítés w1"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 10, "label": "Új fal"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 5, "label": "Bontandó fal"}
                  ]
                }
                """;
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        List<EpuletMennyisegSor> be = EpuletMennyiseg.importSorok(json);
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(ajanlat, be, List.of(), 0.05);
        assertEquals(10, osszegzes.szarazM2, 0.001);
        assertEquals(1, ajanlat.helyisegek.get(0).feluletek.size());
        GipszFelulet fal = ajanlat.helyisegek.get(0).feluletek.get(0);
        assertEquals("Szárazépítés w1", fal.nev);
        assertEquals(10, fal.mennyisegKezi, 0.001);
        assertFalse(fal.nev.contains("Új fal"));
        assertFalse(fal.nev.contains("Bontandó"));
        assertTrue(fal.nyilasok.isEmpty());
        String szoveg = osszegzes.szoveg();
        assertTrue(szoveg.contains("Új fal"));
        assertTrue(szoveg.contains("Bontandó fal"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Falállapot", "Új fal", "10,00"));
        assertTrue(tartalmaz(osszegzes.egyeb, "Falállapot", "Bontandó fal", "5,00"));

        String meglevo = """
                {
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 10, "label": "Szárazépítés w1"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 10, "label": "Új fal"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 5, "label": "Meglévő fal"}
                  ]
                }
                """;
        GipszArajanlat masik = new GipszArajanlat();
        masik.helyisegek = new ArrayList<>();
        EpuletAjanlatBeemel.Osszegzes meglevoOsszeg = EpuletAjanlatBeemel.beemel(
                masik, EpuletMennyiseg.importSorok(meglevo), List.of(), 0.05);
        assertEquals(1, masik.helyisegek.get(0).feluletek.size());
        assertEquals("Szárazépítés w1", masik.helyisegek.get(0).feluletek.get(0).nev);
        assertTrue(meglevoOsszeg.szoveg().contains("Új fal"));
        assertTrue(meglevoOsszeg.szoveg().contains("Meglévő fal"));
        assertFalse(masik.helyisegek.get(0).feluletek.get(0).nev.contains("Meglévő"));
    }

    @Test
    void falazatOsszegEsKetFeleFal() {
        String falazat = """
                {
                  "quantityLines": [
                    {"discipline": "FALAZAT", "unit": "m2", "quantity": 35.91, "label": "Falazat w1"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 35.91, "label": "Új fal"}
                  ]
                }
                """;
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.helyisegek = new ArrayList<>();
        EpuletAjanlatBeemel.Osszegzes osszegzes = EpuletAjanlatBeemel.beemel(
                ajanlat, EpuletMennyiseg.importSorok(falazat), List.of(), 0.05);
        assertEquals(0, osszegzes.szarazM2, 0.001);
        assertEquals(35.91, osszegzes.komuvesM2, 0.001);
        assertTrue(ajanlat.helyisegek.isEmpty());
        assertFalse(osszegzes.szoveg().contains("Új fal"));
        assertTrue(osszegzes.szoveg().contains("Kőműves: 35,91 m²"));

        String ketFele = """
                {
                  "quantityLines": [
                    {"discipline": "SZARAZEPITES", "unit": "m2", "quantity": 10, "label": "Szárazépítés w1"},
                    {"discipline": "FALAZAT", "unit": "m2", "quantity": 5, "label": "Falazat w2"},
                    {"discipline": "FALALLAPOT", "unit": "m2", "quantity": 15, "label": "Új fal"}
                  ]
                }
                """;
        GipszArajanlat ketto = new GipszArajanlat();
        ketto.helyisegek = new ArrayList<>();
        EpuletAjanlatBeemel.Osszegzes kettoOsszeg = EpuletAjanlatBeemel.beemel(
                ketto, EpuletMennyiseg.importSorok(ketFele), List.of(), 0.05);
        assertEquals(10, kettoOsszeg.szarazM2, 0.001);
        assertEquals(5, kettoOsszeg.komuvesM2, 0.001);
        assertEquals(1, ketto.helyisegek.get(0).feluletek.size());
        assertEquals("Szárazépítés w1", ketto.helyisegek.get(0).feluletek.get(0).nev);
        assertTrue(kettoOsszeg.szoveg().contains("Új fal"));
        assertTrue(tartalmaz(kettoOsszeg.egyeb, "Falállapot", "Új fal", "15,00"));
    }

    private static String teglalapAjtoJson() {
        return """
                {
                  "schemaVersion": 1,
                  "unit": "mm",
                  "name": "téglalap",
                  "nodes": [
                    {"id": "n1", "x": 0, "y": 0},
                    {"id": "n2", "x": 4000, "y": 0},
                    {"id": "n3", "x": 4000, "y": 3000},
                    {"id": "n4", "x": 0, "y": 3000}
                  ],
                  "walls": [
                    {"id": "w1", "discipline": "SZARAZEPITES", "heightMm": 2700, "thicknessMm": 75, "nodeIds": ["n1", "n2"], "eszkozId": null},
                    {"id": "w2", "discipline": "SZARAZEPITES", "heightMm": 2700, "thicknessMm": 75, "nodeIds": ["n2", "n3"], "eszkozId": null},
                    {"id": "w3", "discipline": "SZARAZEPITES", "heightMm": 2700, "thicknessMm": 75, "nodeIds": ["n3", "n4"], "eszkozId": null},
                    {"id": "w4", "discipline": "SZARAZEPITES", "heightMm": 2700, "thicknessMm": 75, "nodeIds": ["n4", "n1"], "eszkozId": null}
                  ],
                  "openings": [
                    {"id": "o1", "wallId": "w1", "kind": "AJTO", "offsetMm": 500, "widthMm": 900, "heightMm": 2100, "sillMm": 0, "eszkozId": null}
                  ],
                  "surfaces": [],
                  "electrical": [],
                  "routes": []
                }
                """;
    }

    private static List<EpuletMennyisegSor> mind(List<EpuletMennyisegSor> sorok, String szak, String egyseg) {
        List<EpuletMennyisegSor> talalat = new ArrayList<>();
        for (EpuletMennyisegSor sor : sorok) {
            if (szak.equals(sor.discipline) && egyseg.equals(sor.unit)) {
                talalat.add(sor);
            }
        }
        return talalat;
    }

    private static double osszeg(List<EpuletMennyisegSor> sorok) {
        double osszeg = 0;
        for (EpuletMennyisegSor sor : sorok) {
            osszeg += sor.quantity;
        }
        return osszeg;
    }

    private static boolean tartalmaz(List<String> sorok, String... resz) {
        for (String sor : sorok) {
            boolean mind = true;
            for (String egy : resz) {
                if (!sor.contains(egy)) {
                    mind = false;
                    break;
                }
            }
            if (mind) {
                return true;
            }
        }
        return false;
    }

    private static EpuletMennyisegSor keres(List<EpuletMennyisegSor> sorok, String szak, String egyseg) {
        for (EpuletMennyisegSor sor : sorok) {
            if (szak.equals(sor.discipline) && egyseg.equals(sor.unit)) {
                return sor;
            }
        }
        return null;
    }
}
