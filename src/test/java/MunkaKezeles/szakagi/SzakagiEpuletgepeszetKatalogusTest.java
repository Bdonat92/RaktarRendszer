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

/** Épületgépészet katalógus: SQL, saját kapu, fa, számítás, meglévő szakágak érintetlensége. */
class SzakagiEpuletgepeszetKatalogusTest {

    private static final String[] KODOK = {
        "EG-FEL-SZALL",
        "EG-VIZ-BEKOT", "EG-VIZ-ORA", "EG-VIZ-HIDEG", "EG-VIZ-MELEG", "EG-VIZ-STRANG", "EG-VIZ-CIRK",
        "EG-VIZ-SZERV", "EG-VIZ-MOSDO", "EG-VIZ-WC", "EG-VIZ-KAD", "EG-VIZ-ZUH", "EG-VIZ-MOSOG",
        "EG-VIZ-MOSOGEP", "EG-VIZ-NYOMAS",
        "EG-CSAT-BEKOT", "EG-CSAT-BELSO", "EG-CSAT-EJTO", "EG-CSAT-AG", "EG-CSAT-PADLO",
        "EG-CSAT-WC", "EG-CSAT-MOSDO", "EG-CSAT-KAD", "EG-CSAT-ZUH", "EG-CSAT-MOSOG", "EG-CSAT-TOMOR",
        "EG-FUT-KAZAN", "EG-FUT-HOSZIV", "EG-FUT-CSO", "EG-FUT-RAD", "EG-FUT-PADLO-OSZT",
        "EG-FUT-PADLO-CSO", "EG-FUT-TERMO", "EG-FUT-TAGUL", "EG-FUT-KERING", "EG-FUT-BESZAB",
        "EG-FUT-LEGTELEN",
        "EG-HMV-TAR", "EG-HMV-IND",
        "EG-GAZ-BEKOT", "EG-GAZ-BELSO", "EG-GAZ-KAZAN", "EG-GAZ-TUZHELY", "EG-GAZ-TOMOR",
        "EG-SZEL-VIZES", "EG-SZEL-KONYHA", "EG-SZEL-HOVISSZ"
    };

    private static final String[] ANYAGOK = {
        "CSO-OT-16", "CSO-OT-20", "CSO-OT-26", "PVC-50", "PVC-110", "CSO-PF-16", "CSO-GAZ",
        "GOLYO-12", "SAROK", "BEKOTO", "T-IDOM", "VISSZA", "RAD", "RAD-SZELEP", "OSZTO", "TERMO",
        "TAGUL", "KERING", "KAZAN-KOND", "HOSZIV", "HMV-TAR", "HMV-IND", "VENT-FURDO",
        "ELSZIVO-KONYHA", "HOVISSZ", "PADLO-OSSZ", "SZIFON", "GAZ-ELZARO", "LEGCSATORNA", "CSOHEJ",
        "PVC-BEKOT", "VIZ-BEKOT"
    };

    @Test
    void epuletgepeszetSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_epuletgepeszet_katalogus.sql"),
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
        assertEquals(47, KODOK.length);
        assertEquals(32, ANYAGOK.length);
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Épületgépészet'"));
        assertTrue(sql.contains("(701, 'Épületgépészet'"));
        assertTrue(sql.contains("Vízellátás"));
        assertTrue(sql.contains("Csatorna"));
        assertTrue(sql.contains("Fűtés"));
        assertTrue(sql.contains("Gáz"));
        assertTrue(sql.contains("Szellőzés"));
        assertTrue(sql.contains("Használati melegvíz"));
        assertTrue(sql.contains("A segéd ideje a szakmunkásórában van"));
        assertTrue(sql.contains("KM-ESZTRICH"));
        assertTrue(sql.contains("KM-ALJZAT"));
        assertTrue(sql.contains("SZ-PAD-"));
        assertTrue(sql.contains("telekhatáron belül"));
        assertTrue(sql.contains("Nem kereskedelmi VRF") || sql.contains("nem kereskedelmi VRF"));
        assertFalse(sql.contains("'KM-ESZTRICH'"));
        assertFalse(sql.contains("'KM-ALJZAT'"));
        assertFalse(sql.contains("'Villany'"));
        assertTrue(sql.contains("Nincs ipari üzem"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_epuletgepeszet_arak.sql"),
                StandardCharsets.UTF_8);
        assertTrue(arSql.toLowerCase().contains("insert into szakagi_anyag_ar"));
        assertTrue(arSql.toLowerCase().contains("where not exists"));
        assertFalse(arSql.toLowerCase().contains("termekek"));
        assertTrue(arSql.contains("anyag_id=713"));
        assertTrue(arSql.contains("Újház Bodrogi"));
        assertFalse(arSql.contains("anyag_id=701"));
        assertFalse(arSql.contains("anyag_id=719"));
        assertFalse(arSql.contains("kazanpont"));
        assertFalse(arSql.contains("megatherm"));
    }

    @Test
    void nincsJavaListaAmiEpuletgepeszetKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    String also = szoveg.toLowerCase();
                    assertFalse(szoveg.contains("EG-FUT-KAZAN") && also.contains("insert into"), p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("szakagi_epuletgepeszet_katalogus.sql"));
        assertTrue(tarolo.contains("epuletgepeszetKatalogusHaHianyzik"));
        String kapu = tarolo.substring(tarolo.indexOf("private void epuletgepeszetKatalogusHaHianyzik"),
                tarolo.indexOf("void ujraBiztositTesztnek"));
        assertTrue(kapu.contains("SZAKAG_EPULETGEPESZET"));
        assertTrue(kapu.contains("darabSzakag"));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("SZAKAG_EPULETGEPESZET"));
        String ablak = Files.readString(Path.of("src/main/java/MunkaKezeles/gipszarajanlat/GipszNormaAblak.java"),
                StandardCharsets.UTF_8);
        assertTrue(ablak.contains("szakagiEgysegarMent"));
        assertTrue(ablak.contains("mentesKeziAr"));
    }

    @Test
    void faElsoSzintjenVanAzEpuletgepeszet() {
        List<GipszNorma> lista = new ArrayList<>();
        lista.add(gipsz());
        lista.add(kazanNorma());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(lista, "");
        assertTrue(KalkulacioNormaFa.gyerekCimek(gyoker).contains("Gipszkartonszerelés"));
        assertTrue(KalkulacioNormaFa.gyerekCimek(gyoker).contains("Épületgépészet"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet", "Fűtés", "EG-FUT-KAZAN"));
        GipszNorma kazan = (GipszNorma) KalkulacioNormaFa.keresUt(gyoker,
                "Épületgépészet", "Fűtés", "EG-FUT-KAZAN").getUserObject();
        assertEquals("Épületgépészet / Fűtés", KalkulacioNormaFa.faUtvonal(kazan));
        assertTrue(KalkulacioNormaFa.arazatlanNorma(kazan));
        assertTrue(KalkulacioNormaFa.arazatlanFigyelmeztetes(kazan).contains("árazatlan"));
        DefaultMutableTreeNode szakag = KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet");
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(szakag));
    }

    @Test
    void epuletgepeszetFmEsOraDij() {
        GipszNorma norma = hidegvizNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.hosszM = 12.0;
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Épületgépészet";
        helyiseg.oradij = 0;
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 0;
        ajanlat.helyisegek.add(helyiseg);
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertTrue(sor.szakagi);
        assertEquals(12.0d, sor.mennyiseg, 1e-9);
        assertEquals(12.0d * 0.25d, sor.ora, 1e-9);
        assertEquals(10_000d, sor.oradij, 0.001);
        assertEquals(Math.round(sor.ora * 10_000d), sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
    }

    @Test
    void epuletgepeszetBetoltodikEsMasodikFutasNemDuplaz() throws Exception {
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
            assertEquals(47, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Épületgépészet'"));
            assertEquals(32, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Épületgépészet'"));
            try (ResultSet rs = st.executeQuery(
                    "SELECT n.kod FROM szakagi_norma n WHERE n.szakag='Épületgépészet' AND (n.id < 701 OR n.id > 799)")) {
                assertFalse(rs.next(), "Épületgépészet norma csak a 701-799 sávban lehet.");
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT a.id FROM szakagi_anyag a WHERE a.szakag='Épületgépészet' AND a.cikkszam='RAD'")) {
                assertTrue(rs.next());
                int anyagId = rs.getInt(1);
                try (ResultSet ar = st.executeQuery(
                        "SELECT netto_egysegar, forras_url, internetes FROM szakagi_anyag_ar "
                                + "WHERE anyag_id=" + anyagId + " AND aktiv=1 ORDER BY kezi DESC, id DESC")) {
                    assertTrue(ar.next(), "A radiátornak legyen forrására.");
                    assertEquals(16142d, ar.getDouble("netto_egysegar"), 0.01);
                    assertTrue(ar.getString("forras_url").contains("ujhazbodrogi.hu"));
                    assertEquals(1, ar.getInt("internetes"));
                }
            }
            assertEquals(0, szam(st, "SELECT COUNT(*) FROM szakagi_anyag_ar ar "
                    + "INNER JOIN szakagi_anyag a ON a.id=ar.anyag_id "
                    + "WHERE a.cikkszam IN ('CSO-OT-16','PVC-110','KAZAN-KOND','HOSZIV','TAGUL') AND ar.aktiv=1"));
        }
        List<GipszNorma> faForras = new ArrayList<>();
        faForras.add(gipsz());
        faForras.addAll(tarolo.normakMintGipsz());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(faForras, "");
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet", "Vízellátás", "EG-VIZ-HIDEG"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet", "Csatorna", "EG-CSAT-EJTO"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet", "Fűtés", "EG-FUT-PADLO-CSO"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet", "Gáz", "EG-GAZ-BELSO"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet", "Szellőzés", "EG-SZEL-VIZES"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Vízszintes szerkezet és aljzat", "KM-ESZTRICH"));
        DefaultMutableTreeNode szakag = KalkulacioNormaFa.keresUt(gyoker, "Épületgépészet");
        assertNotNull(szakag);
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(szakag));
        List<String> szakagak = tarolo.szakagak();
        assertTrue(szakagak.contains(SzakagiAzon.SZAKAG_EPULETGEPESZET));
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

    private static GipszNorma kazanNorma() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 727;
        n.szakag = SzakagiAzon.SZAKAG_EPULETGEPESZET;
        n.kategoria = "Fűtés";
        n.kod = "EG-FUT-KAZAN";
        n.nev = "Kondenzációs kombi gázkazán elhelyezése";
        n.egyseg = "db";
        n.oraPerEgyseg = 6.00;
        n.aktiv = true;
        SzakagiNormaAnyag kazan = new SzakagiNormaAnyag();
        kazan.anyagId = 719;
        kazan.anyagNev = "Kondenzációs kombi gázkazán";
        kazan.egyseg = "db";
        kazan.mennyisegPerEgyseg = 1.00;
        kazan.arHianyzik = true;
        n.anyagok.add(kazan);
        return SzakagiTarolo.mintGipsz(n);
    }

    private static GipszNorma hidegvizNorma() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 704;
        n.szakag = SzakagiAzon.SZAKAG_EPULETGEPESZET;
        n.kategoria = "Vízellátás";
        n.kod = "EG-VIZ-HIDEG";
        n.nev = "Hidegvíz alapvezeték";
        n.egyseg = "fm";
        n.oraPerEgyseg = 0.25;
        n.aktiv = true;
        return SzakagiTarolo.mintGipsz(n);
    }
}
