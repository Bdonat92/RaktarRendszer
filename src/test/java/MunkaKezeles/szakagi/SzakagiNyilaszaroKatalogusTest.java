package MunkaKezeles.szakagi;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszBeallitas;
import MunkaKezeles.gipszarajanlat.GipszFelulet;
import MunkaKezeles.gipszarajanlat.GipszHelyiseg;
import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszSorEredmeny;
import MunkaKezeles.gipszarajanlat.GipszSzamitas;
import MunkaKezeles.gipszarajanlat.KalkulacioNormaFa;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nyílászáró katalógus: SQL, fa, számítás, árazatlan anyag, földmunka és kőműves érintetlensége. */
class SzakagiNyilaszaroKatalogusTest {

    private static final String[] KODOK = {
        "NY-FEL-SZALL", "NY-FEL-BEEM",
        "NY-MU-ALAP-BN", "NY-MU-ALAP-NY", "NY-MU-ALAP-BU", "NY-MU-ALAP-FIX",
        "NY-MU-KOZ-BN", "NY-MU-KOZ-NY", "NY-MU-KOZ-BU", "NY-MU-KOZ-FIX",
        "NY-MU-PRE-BN", "NY-MU-PRE-NY", "NY-MU-PRE-BU", "NY-MU-PRE-FIX",
        "NY-MU-KOZ-ERK", "NY-MU-PRE-ERK",
        "NY-FA-ALAP-BN", "NY-FA-KOZ-BN", "NY-FA-PRE-BN", "NY-FA-KOZ-NY", "NY-FA-KOZ-BU",
        "NY-FA-KOZ-FIX", "NY-FA-KOZ-ERK",
        "NY-AL-KOZ-BN", "NY-AL-PRE-BN", "NY-AL-KOZ-FIX", "NY-AL-PRE-FIX", "NY-AL-PRE-ERK",
        "NY-FAAL-KOZ-BN", "NY-FAAL-PRE-BN", "NY-FAAL-PRE-ERK",
        "NY-TET-ALAP", "NY-TET-KOZ", "NY-TET-PRE",
        "NY-BEJ-MU-KOZ", "NY-BEJ-FA-KOZ", "NY-BEJ-FA-PRE", "NY-BEJ-AL-PRE", "NY-BEJ-FAAL-PRE",
        "NY-TER-MU-NY", "NY-TER-MU-TOLO", "NY-TER-MU-EMEL", "NY-TER-FAAL-EMEL",
        "NY-BEL-ALAP", "NY-BEL-KOZ", "NY-BEL-PRE", "NY-BEL-UVEG", "NY-BEL-TOLO",
        "NY-HALO-FIX", "NY-HALO-NYIT", "NY-HALO-ROL", "NY-HALO-PLI", "NY-HALO-AJTO", "NY-HALO-TET",
        "NY-RED-VAK-KEZ", "NY-RED-VAK-MOT", "NY-RED-TOK-KEZ", "NY-RED-TOK-MOT",
        "NY-RED-RA-KEZ", "NY-RED-RA-MOT", "NY-RED-ELO-KEZ", "NY-RED-ELO-MOT",
        "NY-RED-VAK-MU-KEZ", "NY-RED-VAK-MU-MOT",
        "NY-RAL", "NY-SZAL-BEL", "NY-SZAL-KUL", "NY-TAKAR", "NY-KONY-BEL", "NY-KONY-KUL",
        "NY-BEALL", "NY-VASAL"
    };

    private static final String[] ANYAGOK = {
        "MU-ALAP-BN", "MU-ALAP-FIX", "MU-KOZ-BN", "MU-KOZ-FIX", "MU-PRE-BN", "MU-PRE-FIX",
        "MU-KOZ-ERK", "MU-PRE-ERK",
        "FA-ALAP-BN", "FA-KOZ-BN", "FA-PRE-BN", "FA-KOZ-FIX", "FA-KOZ-ERK",
        "AL-KOZ-BN", "AL-PRE-BN", "AL-KOZ-FIX", "AL-PRE-FIX", "AL-PRE-ERK",
        "FAAL-KOZ-BN", "FAAL-PRE-BN", "FAAL-PRE-ERK",
        "TET-ALAP", "TET-KOZ", "TET-PRE",
        "BEJ-MU-KOZ", "BEJ-FA-KOZ", "BEJ-FA-PRE", "BEJ-AL-PRE", "BEJ-FAAL-PRE",
        "TER-MU-NY", "TER-MU-TOLO", "TER-MU-EMEL", "TER-FAAL-EMEL",
        "BEL-ALAP", "BEL-KOZ", "BEL-PRE", "BEL-UVEG", "BEL-TOLO",
        "HALO-FIX", "HALO-NYIT", "HALO-ROL", "HALO-PLI", "HALO-AJTO", "HALO-TET",
        "RED-VAK-ALU", "RED-TOK-ALU", "RED-RA-ALU", "RED-ELO-ALU", "RED-VAK-MU",
        "RED-KEZI", "RED-MOTOR", "RED-KAPCS",
        "PURHAB", "DUBEL-TOK", "SZAL-BEL", "SZAL-KUL", "TAKAR", "KONY-BEL", "KONY-KUL", "VASAL-POT"
    };

    @Test
    void nyilaszaroSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_nyilaszaro_katalogus.sql"),
                StandardCharsets.UTF_8);
        String also = sql.toLowerCase();
        assertTrue(also.contains("insert into szakagi_anyag"));
        assertTrue(also.contains("insert into szakagi_norma"));
        assertTrue(also.contains("insert into szakagi_norma_anyag"));
        assertFalse(also.contains("insert into szakagi_anyag_ar"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_nyilaszaro_arak.sql"),
                StandardCharsets.UTF_8);
        String arAlso = arSql.toLowerCase();
        assertTrue(arAlso.contains("insert into szakagi_anyag_ar"));
        assertTrue(arAlso.contains("where not exists"));
        assertFalse(arAlso.contains("termekek"));
        assertFalse(arAlso.contains("termek_arak"));
        assertTrue(arSql.contains("anyag_id=253"));
        assertTrue(arSql.contains("https://www.obi.hu/purhabok/purhab-750-ml/p/1813633"));
        assertTrue(arAlso.contains("update szakagi_anyag_ar"));
        assertTrue(arAlso.contains("kezi=0"));
        assertTrue(arSql.contains("https://ajtonet.hu/belteri-ajtok/dekorfolias/milano-d-belteri-ajto/"));
        assertTrue(arSql.contains("https://www.tiszaajto.hu/premier-dekorfolias-belteri-ajto"));
        assertTrue(arSql.contains("https://www.unicspot.hu/country-fa-toloajto-feher"));
        assertFalse(arSql.contains("belteri-ajto-patras"));
        assertFalse(arSql.contains("tarra-feher-belteri"));
        assertFalse(arSql.contains("radex-belteri"));
        assertFalse(arSql.contains("tisza-uevegbetetes"));
        assertFalse(also.contains("termekek"));
        assertFalse(also.contains("eszkozok"));
        assertFalse(also.contains("termek_arak"));
        assertFalse(also.contains("gipsz_"));
        assertEquals(72, KODOK.length);
        assertEquals(60, ANYAGOK.length);
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Nyílászáró'"));
        assertTrue(sql.contains("Felvonulás és előkészítés"));
        assertTrue(sql.contains("Műanyag ablakok"));
        assertTrue(sql.contains("Fa ablakok"));
        assertTrue(sql.contains("Alumínium ablakok"));
        assertTrue(sql.contains("Fa-alumínium ablakok"));
        assertTrue(sql.contains("Tetőtéri ablakok"));
        assertTrue(sql.contains("Bejárati és teraszajtók"));
        assertTrue(sql.contains("Beltéri ajtók"));
        assertTrue(sql.contains("Szúnyogháló"));
        assertTrue(sql.contains("Redőny"));
        assertTrue(sql.contains("Beépítési kiegészítők"));
        assertFalse(sql.contains("'KM-NYIL-BEFAL'"));
        assertFalse(sql.contains("'KM-NYIL-UTOLAG'"));
        assertFalse(sql.contains("'KM-ATH-E'"));
        assertFalse(sql.contains("'KM-ATH-MON'"));
        assertFalse(sql.contains("'KM-PARKANY'"));
        assertFalse(sql.contains("'KM-KUSZOB'"));
        assertFalse(sql.contains("'KM-VAK-KAVA'"));
        assertFalse(sql.contains("'NY-RED-MOTOR'"));
        assertFalse(sql.contains("'NY-AL-ALAP"));
        assertFalse(sql.contains("'NY-FAAL-ALAP"));
        assertFalse(sql.contains("'GF-"));
        assertFalse(sql.contains("'kg'"));
        assertFalse(sql.contains("'t'"));
        assertTrue(sql.contains("(201, 'Nyílászáró'"));
        assertTrue(sql.contains("A segéd ideje a szakmunkásórában van"));
        assertTrue(sql.contains("Nem Ft/m2") || sql.contains("nem Ft/m2"));
        assertTrue(sql.contains("'m2'"));
        assertTrue(sql.contains("'fm'"));
        assertTrue(sql.contains("'db'"));
        assertTrue(sql.contains("'tétel'"));
    }

    @Test
    void nincsJavaListaAmiNyilaszaroKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    String also = szoveg.toLowerCase();
                    assertFalse(also.contains("insert into szakagi_anyag") && szoveg.contains("MU-KOZ-BN"),
                            p.toString());
                    assertFalse(szoveg.contains("NY-MU-KOZ-BN") && also.contains("insert into"), p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("szakagi_nyilaszaro_katalogus.sql"));
        assertTrue(tarolo.contains("szakagi_nyilaszaro_arak.sql"));
        assertTrue(tarolo.contains("nyilaszaroKatalogusHaHianyzik"));
        assertTrue(tarolo.contains("SZAKAG_NYILASZARO"));
        String biztosit = tarolo.substring(tarolo.indexOf("public void biztosit()"),
                tarolo.indexOf("public List<SzakagiAnyag> anyagok"));
        assertTrue(biztosit.contains("komuvesKatalogusHaHianyzik"));
        assertTrue(biztosit.contains("nyilaszaroKatalogusHaHianyzik"));
        int komuves = biztosit.indexOf("komuvesKatalogusHaHianyzik");
        int nyilaszaro = biztosit.indexOf("nyilaszaroKatalogusHaHianyzik");
        assertTrue(nyilaszaro > komuves);
        String kapu = tarolo.substring(tarolo.indexOf("private void nyilaszaroKatalogusHaHianyzik"),
                tarolo.indexOf("void ujraBiztositTesztnek"));
        assertTrue(kapu.contains("SZAKAG_NYILASZARO"));
        assertTrue(kapu.contains("darabSzakag"));
        assertFalse(kapu.contains("szakagi_norma\") == 0") || kapu.contains("COUNT(*) FROM szakagi_norma\""));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("SZAKAG_NYILASZARO"));
        assertFalse(panel.contains("a.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA"));
    }

    @Test
    void faElsoSzintEsNyilaszaroMunkanemek() {
        GipszNorma gipsz = new GipszNorma();
        gipsz.id = 12;
        gipsz.kod = "CW75";
        gipsz.nev = "Válaszfal CW75";
        gipsz.eszkozKategoria = "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal";
        gipsz.kategoria = "75-ös válaszfal";

        List<GipszNorma> lista = new ArrayList<>();
        lista.add(gipsz);
        lista.add(SzakagiTarolo.mintGipsz(foldMinta()));
        lista.add(SzakagiTarolo.mintGipsz(komuvesMinta()));
        lista.addAll(nyilaszaroMintak());

        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(lista, "");
        assertEquals(List.of("Gipszkartonszerelés", "Gépi földmunka", "Kőműves", "Nyílászáró"),
                KalkulacioNormaFa.gyerekCimek(gyoker));

        DefaultMutableTreeNode ny = KalkulacioNormaFa.keresUt(gyoker, "Nyílászáró");
        assertNotNull(ny);
        List<String> munkanemek = KalkulacioNormaFa.gyerekCimek(ny);
        assertEquals(11, munkanemek.size());
        assertTrue(munkanemek.contains("Alumínium ablakok"));
        assertTrue(munkanemek.contains("Beépítési kiegészítők"));
        assertTrue(munkanemek.contains("Bejárati és teraszajtók"));
        assertTrue(munkanemek.contains("Beltéri ajtók"));
        assertTrue(munkanemek.contains("Fa ablakok"));
        assertTrue(munkanemek.contains("Fa-alumínium ablakok"));
        assertTrue(munkanemek.contains("Felvonulás és előkészítés"));
        assertTrue(munkanemek.contains("Műanyag ablakok"));
        assertTrue(munkanemek.contains("Redőny"));
        assertTrue(munkanemek.contains("Szúnyogháló"));
        assertTrue(munkanemek.contains("Tetőtéri ablakok"));

        DefaultMutableTreeNode ablak = KalkulacioNormaFa.keresUt(gyoker,
                "Nyílászáró", "Műanyag ablakok", "NY-MU-KOZ-BN");
        assertNotNull(ablak);
        GipszNorma ablakNorma = (GipszNorma) ablak.getUserObject();
        List<KalkulacioNormaFa.AnyagSzukseglet> anyagok = KalkulacioNormaFa.anyagSzukseglet(ablakNorma);
        assertEquals(3, anyagok.size());
        assertTrue(anyagok.get(0).fuggetlen);
        assertNull(anyagok.get(0).termekId);
        assertEquals(203, anyagok.get(0).szakagiAnyagId);
        assertTrue(KalkulacioNormaFa.arazatlanNorma(ablakNorma));
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(ablak));
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(ny));
        assertTrue(KalkulacioNormaFa.arazatlanFigyelmeztetes(ablakNorma).contains("árazatlan"));
    }

    @Test
    void nyilaszaroOraDijEsGipszSzorzokEgyek() {
        GipszNorma norma = muanyagAblakNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.nev = norma.nev;
        felulet.hosszM = 1.2;
        felulet.magassagM = 1.5;
        felulet.munkamagassagM = 4.0;
        felulet.hordasiTavolsagM = 40.0;
        felulet.alakSzorzo = 1.4;

        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Nyílászáró";
        helyiseg.oradij = 0;
        helyiseg.feluletek.add(felulet);

        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.emelet = 2;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);

        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertTrue(sor.szakagi);
        assertEquals(1.2d * 1.5d, sor.mennyiseg, 1e-9);
        assertEquals(sor.mennyiseg * 1.05d, sor.ora, 1e-9);
        assertEquals(10_000d, sor.oradij, 0.001);
        assertEquals(Math.round(sor.ora * 10_000d), sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
        assertEquals(1d, sor.tavolsagSzorzo, 1e-9);
        assertEquals(1d, sor.emeletSzorzo, 1e-9);
        assertEquals(1d, sor.alakSzorzo, 1e-9);
        assertEquals(0d, sor.anyag, 0.001);
        assertTrue(sor.anyagSorok.get(0).nev.contains("árazatlan"));
        assertTrue(sor.anyagSorok.get(0).nev.contains("MU-KOZ-BN")
                || sor.anyagSorok.get(0).nev.contains("Műanyag"));
    }

    @Test
    void helyisegOradijHaNagyobbMintNulla() {
        GipszNorma norma = muanyagAblakNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.mennyisegKezi = 2d;
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.oradij = 16_000d;
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000d;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertEquals(2.1d, sor.ora, 1e-9);
        assertEquals(16_000d, sor.oradij, 0.001);
        assertEquals(33_600d, sor.munkadij, 0.001);
    }

    @Test
    void dbBejaratEsFmRalMennyiseg() {
        GipszNorma bejarat = new GipszNorma();
        bejarat.id = SzakagiAzon.kalkulacioId(235);
        bejarat.szakagi = true;
        bejarat.szakag = SzakagiAzon.SZAKAG_NYILASZARO;
        bejarat.kod = "NY-BEJ-MU-KOZ";
        bejarat.nev = "Műanyag bejárati ajtó, közép, beépítve";
        bejarat.egyseg = "db";
        bejarat.oraPerEgyseg = 4.00;
        bejarat.hulladekSajat = true;

        GipszFelulet ures = new GipszFelulet();
        ures.normaId = bejarat.id;
        ures.hosszM = 0;
        GipszHelyiseg h1 = new GipszHelyiseg();
        h1.feluletek.add(ures);
        GipszArajanlat a1 = new GipszArajanlat();
        a1.oradij = 10_000;
        a1.haszonKezi = true;
        a1.helyisegek.add(h1);
        assertEquals(1d, GipszSzamitas.szamol(a1, new GipszBeallitas(), List.of(bejarat)).sorok.get(0).mennyiseg, 1e-9);

        GipszFelulet ketto = new GipszFelulet();
        ketto.normaId = bejarat.id;
        ketto.hosszM = 2;
        GipszHelyiseg h2 = new GipszHelyiseg();
        h2.feluletek.add(ketto);
        GipszArajanlat a2 = new GipszArajanlat();
        a2.oradij = 10_000;
        a2.haszonKezi = true;
        a2.helyisegek.add(h2);
        assertEquals(2d, GipszSzamitas.szamol(a2, new GipszBeallitas(), List.of(bejarat)).sorok.get(0).mennyiseg, 1e-9);

        GipszNorma ral = new GipszNorma();
        ral.id = SzakagiAzon.kalkulacioId(265);
        ral.szakagi = true;
        ral.szakag = SzakagiAzon.SZAKAG_NYILASZARO;
        ral.kod = "NY-RAL";
        ral.nev = "RAL / rétegragasztott beépítés";
        ral.egyseg = "fm";
        ral.oraPerEgyseg = 0.18;
        ral.hulladekSajat = true;
        GipszFelulet fm = new GipszFelulet();
        fm.normaId = ral.id;
        fm.hosszM = 5.4;
        GipszHelyiseg h3 = new GipszHelyiseg();
        h3.feluletek.add(fm);
        GipszArajanlat a3 = new GipszArajanlat();
        a3.oradij = 10_000;
        a3.haszonKezi = true;
        a3.helyisegek.add(h3);
        assertEquals(5.4d, GipszSzamitas.szamol(a3, new GipszBeallitas(), List.of(ral)).sorok.get(0).mennyiseg, 1e-9);
    }

    @Test
    void nyilaszaroBetoltodikAFoldmunkaEsKomuvesMellettEsMasodikFutasNemDuplaz() throws Exception {
        FoSzal.Mysql mysql;
        try {
            mysql = new FoSzal.Mysql(null);
        } catch (RuntimeException ex) {
            return;
        }
        if (mysql == null || !mysql.kapcsolatElerheto()) {
            return;
        }
        SzakagiTarolo tarolo = new SzakagiTarolo(mysql);
        tarolo.biztosit();

        int foldElotte;
        int komuvesElotte;
        int anyagKomuves;
        int nyElotte;
        int anyagNy;
        int kombi;
        String miniNev;
        try (Connection conn = mysql.getConnection(); Statement st = conn.createStatement()) {
            foldElotte = szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka'");
            komuvesElotte = szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves'");
            anyagKomuves = szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Kőműves'");
            nyElotte = szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Nyílászáró'");
            anyagNy = szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Nyílászáró'");
            kombi = szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-KOMBI'");
            miniNev = szoveg(st, "SELECT nev FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-MINI'");
        }
        assertTrue(foldElotte >= 43, "A gépi földmunka katalógus hiányzik.");
        assertEquals("Minikotró felvonulás", miniNev);
        assertEquals(53, komuvesElotte);
        assertEquals(27, anyagKomuves);
        assertEquals(72, nyElotte);
        assertEquals(60, anyagNy);
        assertEquals(1, kombi);

        tarolo.ujraBiztositTesztnek();
        try (Connection conn = mysql.getConnection(); Statement st = conn.createStatement()) {
            assertEquals(foldElotte, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka'"));
            assertEquals(53, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves'"));
            assertEquals(27, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Kőműves'"));
            assertEquals(72, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Nyílászáró'"));
            assertEquals(60, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Nyílászáró'"));
            assertEquals(1, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-KOMBI'"));
            assertEquals(miniNev, szoveg(st,
                    "SELECT nev FROM szakagi_norma WHERE szakag='Gépi földmunka' AND kod='GF-FEL-MINI'"));
            assertEquals(29, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.szakag='Nyílászáró' AND ar.internetes=1 AND ar.aktiv=1"));
            assertEquals(0, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.cikkszam IN ('RED-VAK-ALU','RED-MOTOR','KONY-KUL','HALO-PLI','MU-PRE-BN') "
                    + "AND ar.aktiv=1"));
            assertEquals(0, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.cikkszam IN ('BEL-ALAP','BEL-KOZ','BEL-PRE','BEL-UVEG') "
                    + "AND ar.aktiv=1 AND ar.kezi=0 AND ar.forras_url LIKE '%obi.hu%'"));
            assertEquals(1, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.cikkszam='MU-KOZ-BN' AND ar.aktiv=1"));
            assertEquals(1, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.cikkszam='HALO-FIX' AND ar.aktiv=1"));
            assertEquals(6, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar WHERE anyag_id BETWEEN 1 AND 6 AND aktiv=1"));
            assertEquals(19, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.szakag='Kőműves' AND ar.internetes=1 AND ar.aktiv=1"));
            try (ResultSet rs = st.executeQuery(
                    "SELECT a.cikkszam FROM szakagi_anyag a WHERE a.szakag='Nyílászáró' AND a.id < 201")) {
                assertFalse(rs.next(), "Nyílászáró anyag nem kerülhet a korábbi azonosítósávba.");
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT n.kod FROM szakagi_norma n WHERE n.szakag='Nyílászáró' AND n.id < 201")) {
                assertFalse(rs.next(), "Nyílászáró norma nem kerülhet a korábbi azonosítósávba.");
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT n.kod FROM szakagi_norma n WHERE n.szakag='Kőműves' AND n.id >= 201")) {
                assertFalse(rs.next(), "Kőműves norma nem kerülhet a nyílászáró sávjába.");
            }
        }

        List<SzakagiNorma> normak = tarolo.normak(true);
        Set<String> szakagak = new LinkedHashSet<>();
        boolean kozep = false;
        for (SzakagiNorma n : normak) {
            szakagak.add(n.szakag);
            if ("NY-MU-KOZ-BN".equals(n.kod)) {
                kozep = true;
                assertEquals(SzakagiAzon.SZAKAG_NYILASZARO, n.szakag);
                assertFalse(n.anyagok.isEmpty());
                assertFalse(n.anyagok.get(0).arHianyzik);
                GipszNorma g = SzakagiTarolo.mintGipsz(n);
                assertTrue(g.anyagok.get(0).fuggetlen);
                assertNull(g.anyagok.get(0).termekId);
                assertEquals(203, g.anyagok.get(0).szakagiAnyagId);
            }
        }
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA));
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_KOMUVES));
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_NYILASZARO));
        assertTrue(kozep);

        List<GipszNorma> faForras = new ArrayList<>();
        GipszNorma gipsz = new GipszNorma();
        gipsz.id = 1;
        gipsz.kod = "GIPSZ";
        gipsz.nev = "Gipsz";
        gipsz.eszkozKategoria = "Gipszkartonszerelés / Egyéb";
        faForras.add(gipsz);
        faForras.addAll(tarolo.normakMintGipsz());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(faForras, "");
        List<String> elso = KalkulacioNormaFa.gyerekCimek(gyoker);
        assertTrue(elso.contains("Gipszkartonszerelés"));
        assertTrue(elso.contains("Gépi földmunka"));
        assertTrue(elso.contains("Kőműves"));
        assertTrue(elso.contains("Nyílászáró"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Nyílászáró", "Műanyag ablakok", "NY-MU-KOZ-BN"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Nyílászáró és extra", "KM-NYIL-BEFAL"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka", "Felvonulás és gép", "GF-FEL-MINI"));
    }

    private static int szam(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static String szoveg(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getString(1) : "";
        }
    }

    private static SzakagiNorma foldMinta() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 1;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kategoria = "Felvonulás és gép";
        n.kod = "GF-FEL-MINI";
        n.nev = "Minikotró felvonulás";
        n.egyseg = "tétel";
        n.oraPerEgyseg = 3.50;
        n.aktiv = true;
        return n;
    }

    private static SzakagiNorma komuvesMinta() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 120;
        n.szakag = SzakagiAzon.SZAKAG_KOMUVES;
        n.kategoria = "Függőleges teherhordó";
        n.kod = "KM-FAL-PTH30";
        n.nev = "Külső teherhordó fal 30 cm kerámia";
        n.egyseg = "m2";
        n.oraPerEgyseg = 0.95;
        n.aktiv = true;
        return n;
    }

    private static List<GipszNorma> nyilaszaroMintak() {
        List<GipszNorma> lista = new ArrayList<>();
        lista.add(SzakagiTarolo.mintGipsz(minta(201, "Felvonulás és előkészítés", "NY-FEL-SZALL", "tétel", 2.00)));
        lista.add(muanyagAblakNorma());
        lista.add(SzakagiTarolo.mintGipsz(minta(218, "Fa ablakok", "NY-FA-KOZ-BN", "m2", 1.40)));
        lista.add(SzakagiTarolo.mintGipsz(minta(224, "Alumínium ablakok", "NY-AL-KOZ-BN", "m2", 1.20)));
        lista.add(SzakagiTarolo.mintGipsz(minta(229, "Fa-alumínium ablakok", "NY-FAAL-KOZ-BN", "m2", 1.45)));
        lista.add(SzakagiTarolo.mintGipsz(minta(233, "Tetőtéri ablakok", "NY-TET-KOZ", "m2", 1.45)));
        lista.add(SzakagiTarolo.mintGipsz(minta(235, "Bejárati és teraszajtók", "NY-BEJ-MU-KOZ", "db", 4.00)));
        lista.add(SzakagiTarolo.mintGipsz(minta(245, "Beltéri ajtók", "NY-BEL-KOZ", "db", 2.20)));
        lista.add(SzakagiTarolo.mintGipsz(minta(249, "Szúnyogháló", "NY-HALO-FIX", "m2", 0.35)));
        lista.add(SzakagiTarolo.mintGipsz(minta(255, "Redőny", "NY-RED-VAK-KEZ", "m2", 0.70)));
        lista.add(SzakagiTarolo.mintGipsz(minta(265, "Beépítési kiegészítők", "NY-RAL", "fm", 0.18)));
        return lista;
    }

    private static GipszNorma muanyagAblakNorma() {
        SzakagiNorma n = minta(207, "Műanyag ablakok", "NY-MU-KOZ-BN", "m2", 1.05);
        n.nev = "Műanyag bukó-nyíló ablak, közép, beépítve";
        SzakagiNormaAnyag ablak = new SzakagiNormaAnyag();
        ablak.anyagId = 203;
        ablak.anyagNev = "Műanyag nyílószárnyas ablak, közép";
        ablak.egyseg = "m2";
        ablak.mennyisegPerEgyseg = 1.00;
        ablak.veszteseg = 0;
        ablak.arHianyzik = true;
        n.anyagok.add(ablak);
        SzakagiNormaAnyag purhab = new SzakagiNormaAnyag();
        purhab.anyagId = 253;
        purhab.anyagNev = "Purhab nyílászáró beépítéshez";
        purhab.egyseg = "doboz";
        purhab.mennyisegPerEgyseg = 0.20;
        purhab.veszteseg = 0.05;
        purhab.arHianyzik = true;
        n.anyagok.add(purhab);
        SzakagiNormaAnyag dubel = new SzakagiNormaAnyag();
        dubel.anyagId = 254;
        dubel.anyagNev = "Tokrögzítő dübel";
        dubel.egyseg = "db";
        dubel.mennyisegPerEgyseg = 4.00;
        dubel.veszteseg = 0.05;
        dubel.arHianyzik = true;
        n.anyagok.add(dubel);
        return SzakagiTarolo.mintGipsz(n);
    }

    private static SzakagiNorma minta(int id, String kat, String kod, String egyseg, double ora) {
        SzakagiNorma n = new SzakagiNorma();
        n.id = id;
        n.szakag = SzakagiAzon.SZAKAG_NYILASZARO;
        n.kategoria = kat;
        n.kod = kod;
        n.nev = kod;
        n.egyseg = egyseg;
        n.oraPerEgyseg = ora;
        n.aktiv = true;
        return n;
    }
}
