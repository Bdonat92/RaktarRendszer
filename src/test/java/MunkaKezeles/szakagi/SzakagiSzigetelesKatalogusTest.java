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
import java.util.List;
import java.util.stream.Stream;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Szigetelés katalógus: SQL, saját kapu, fa, számítás, meglévő szakágak érintetlensége. */
class SzakagiSzigetelesKatalogusTest {

    private static final String[] KODOK = {
        "SZ-FEL-SZALL",
        "SZ-HOM-ALAP", "SZ-HOM-EPS-10", "SZ-HOM-EPS-12", "SZ-HOM-EPS-15", "SZ-HOM-EPS-16",
        "SZ-HOM-EPS-G15", "SZ-HOM-KOZ-10", "SZ-HOM-KOZ-15", "SZ-HOM-DUBEL",
        "SZ-HOM-INDITO", "SZ-HOM-ELVEDO", "SZ-HOM-TUZ", "SZ-HOM-KAVA",
        "SZ-HOM-HALO", "SZ-HOM-SZIN",
        "SZ-LAB-XPS",
        "SZ-PAD-PEREM", "SZ-PAD-FOLIA", "SZ-PAD-EPS-5", "SZ-PAD-EPS-8", "SZ-PAD-EPS-10",
        "SZ-PAD-XPS", "SZ-PAD-LEPHANG"
    };

    private static final String[] ANYAGOK = {
        "ALAPOZO", "RAG-EPS", "RAG-KOZET",
        "EPS-HOM-10", "EPS-HOM-12", "EPS-HOM-15", "EPS-HOM-16", "EPS-HOM-G15",
        "KOZET-HOM-10", "KOZET-HOM-15", "DUBEL-HOM", "HALO-UV", "ELVEDO-HOSZ", "INDITO", "SZINVAK",
        "XPS-LAB", "PEREM", "FOL-PADLO", "EPS-LEP-5", "EPS-LEP-8", "EPS-LEP-10", "XPS-PADLO", "LEPHANG"
    };

    @Test
    void szigetelesSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_szigeteles_katalogus.sql"),
                StandardCharsets.UTF_8);
        String also = sql.toLowerCase();
        assertTrue(also.contains("insert into szakagi_anyag"));
        assertTrue(also.contains("insert into szakagi_norma"));
        assertTrue(also.contains("insert into szakagi_norma_anyag"));
        assertFalse(also.contains("insert into szakagi_anyag_ar"));
        assertFalse(also.contains("termekek"));
        assertFalse(also.contains("eszkozok"));
        assertFalse(also.contains("termek_arak"));
        assertFalse(also.contains("gipsz_"));
        assertEquals(24, KODOK.length);
        assertEquals(23, ANYAGOK.length);
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Szigetelés'"));
        assertTrue(sql.contains("(601, 'Szigetelés'"));
        assertTrue(sql.contains("A segéd ideje a szakmunkásórában van"));
        assertTrue(sql.contains("KM-FEL-ALLV"));
        assertTrue(sql.contains("KM-VAK-LAB"));
        assertTrue(sql.contains("KM-VAK-KAVA"));
        assertTrue(sql.contains("KM-ALJZAT"));
        assertTrue(sql.contains("AC-HOSZ-"));
        assertFalse(sql.contains("'KM-FEL-ALLV'"));
        assertFalse(sql.contains("'KM-VAK-LAB'"));
        assertFalse(sql.contains("'KM-ALJZAT'"));
        assertFalse(sql.contains("'AC-HOSZ-KOZ'"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_szigeteles_arak.sql"),
                StandardCharsets.UTF_8);
        assertTrue(arSql.toLowerCase().contains("insert into szakagi_anyag_ar"));
        assertTrue(arSql.toLowerCase().contains("where not exists"));
        assertFalse(arSql.toLowerCase().contains("termekek"));
        assertTrue(arSql.contains("anyag_id=606"));
        assertTrue(arSql.contains("Carboland"));
        assertFalse(arSql.contains("anyag_id=619"));
        assertFalse(arSql.contains("anyag_id=608"));
    }

    @Test
    void nincsJavaListaAmiSzigetelesKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    String also = szoveg.toLowerCase();
                    assertFalse(szoveg.contains("SZ-HOM-EPS-15") && also.contains("insert into"), p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("szakagi_szigeteles_katalogus.sql"));
        assertTrue(tarolo.contains("szigetelesKatalogusHaHianyzik"));
        String kapu = tarolo.substring(tarolo.indexOf("private void szigetelesKatalogusHaHianyzik"),
                tarolo.indexOf("private void epuletgepeszetKatalogusHaHianyzik"));
        assertTrue(kapu.contains("SZAKAG_SZIGETELES"));
        assertTrue(kapu.contains("darabSzakag"));
        assertFalse(kapu.contains("szakagi_norma üres"));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("SZAKAG_SZIGETELES"));
        String ablak = Files.readString(Path.of("src/main/java/MunkaKezeles/gipszarajanlat/GipszNormaAblak.java"),
                StandardCharsets.UTF_8);
        assertTrue(ablak.contains("szakagiEgysegarMent"));
        assertTrue(ablak.contains("mentesKeziAr"));
    }

    @Test
    void faElsoSzintjenVanASzigeteles() {
        List<GipszNorma> lista = new ArrayList<>();
        lista.add(gipsz());
        lista.add(epsNorma());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(lista, "");
        assertTrue(KalkulacioNormaFa.gyerekCimek(gyoker).contains("Gipszkartonszerelés"));
        assertTrue(KalkulacioNormaFa.gyerekCimek(gyoker).contains("Szigetelés"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Szigetelés", "Homlokzati hőszigetelés", "SZ-HOM-EPS-15"));
        GipszNorma eps = (GipszNorma) KalkulacioNormaFa.keresUt(gyoker,
                "Szigetelés", "Homlokzati hőszigetelés", "SZ-HOM-EPS-15").getUserObject();
        assertEquals("Szigetelés / Homlokzati hőszigetelés", KalkulacioNormaFa.faUtvonal(eps));
        assertTrue(KalkulacioNormaFa.arazatlanNorma(eps));
        assertTrue(KalkulacioNormaFa.arazatlanFigyelmeztetes(eps).contains("árazatlan"));
        DefaultMutableTreeNode szakag = KalkulacioNormaFa.keresUt(gyoker, "Szigetelés");
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(szakag));
    }

    @Test
    void szigetelesM2EsOraDij() {
        GipszNorma norma = epsNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.hosszM = 10.0;
        felulet.magassagM = 4.0;
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Szigetelés";
        helyiseg.oradij = 0;
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertTrue(sor.szakagi);
        assertEquals(40.0d, sor.mennyiseg, 1e-9);
        assertEquals(40.0d * 0.32d, sor.ora, 1e-9);
        assertEquals(10_000d, sor.oradij, 0.001);
        assertEquals(Math.round(sor.ora * 10_000d), sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
    }

    @Test
    void szigetelesBetoltodikEsMasodikFutasNemDuplaz() throws Exception {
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
        tarolo.ujraBiztositTesztnek();
        try (Connection conn = mysql.getConnection(); Statement st = conn.createStatement()) {
            assertEquals(44, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Gépi földmunka'"));
            assertEquals(54, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves'"));
            assertEquals(72, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Nyílászáró'"));
            assertEquals(25, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Ács'"));
            assertEquals(22, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Tetőfedés'"));
            assertEquals(15, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Bádogozás'"));
            assertEquals(24, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Szigetelés'"));
            assertEquals(23, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Szigetelés'"));
            try (ResultSet rs = st.executeQuery(
                    "SELECT n.kod FROM szakagi_norma n WHERE n.szakag='Szigetelés' AND (n.id < 601 OR n.id > 699)")) {
                assertFalse(rs.next(), "Szigetelés norma csak a 601-699 sávban lehet.");
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT a.id FROM szakagi_anyag a WHERE a.szakag='Szigetelés' AND a.cikkszam='EPS-HOM-15'")) {
                assertTrue(rs.next());
                int anyagId = rs.getInt(1);
                try (ResultSet ar = st.executeQuery(
                        "SELECT netto_egysegar, forras_url, internetes FROM szakagi_anyag_ar "
                                + "WHERE anyag_id=" + anyagId + " AND aktiv=1 ORDER BY kezi DESC, id DESC")) {
                    assertTrue(ar.next(), "A 15 cm EPS-nek legyen forrására.");
                    assertEquals(4538.55d, ar.getDouble("netto_egysegar"), 0.01);
                    assertTrue(ar.getString("forras_url").contains("ujhazbodrogi.hu"));
                    assertEquals(1, ar.getInt("internetes"));
                }
            }
        }
        List<GipszNorma> faForras = new ArrayList<>();
        faForras.add(gipsz());
        faForras.addAll(tarolo.normakMintGipsz());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(faForras, "");
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Szigetelés", "Belső lépésálló", "SZ-PAD-EPS-10"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Felvonulás és előkészítés", "KM-FEL-ALLV"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker,
                SzakagiAzon.CSOPORT_ACS_TETO_BADOG, "Ács", "Hőszigetelés", "AC-HOSZ-KOZ"));
        DefaultMutableTreeNode szakag = KalkulacioNormaFa.keresUt(gyoker, "Szigetelés");
        assertNotNull(szakag);
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(szakag));
        List<String> szakagak = tarolo.szakagak();
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_SZIGETELES));
    }

    private static int szam(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static GipszNorma gipsz() {
        GipszNorma gipsz = new GipszNorma();
        gipsz.id = 12;
        gipsz.kod = "CW75";
        gipsz.nev = "Válaszfal CW75";
        gipsz.eszkozKategoria = "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal";
        gipsz.kategoria = "75-ös válaszfal";
        return gipsz;
    }

    private static GipszNorma epsNorma() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 605;
        n.szakag = SzakagiAzon.SZAKAG_SZIGETELES;
        n.kategoria = "Homlokzati hőszigetelés";
        n.kod = "SZ-HOM-EPS-15";
        n.nev = "Homlokzati EPS hőszigetelés 15 cm";
        n.egyseg = "m2";
        n.oraPerEgyseg = 0.32;
        n.aktiv = true;
        SzakagiNormaAnyag lap = new SzakagiNormaAnyag();
        lap.anyagId = 606;
        lap.anyagNev = "EPS homlokzati hőszigetelő lap 15 cm";
        lap.egyseg = "m2";
        lap.mennyisegPerEgyseg = 1.05;
        lap.arHianyzik = true;
        n.anyagok.add(lap);
        return SzakagiTarolo.mintGipsz(n);
    }
}
