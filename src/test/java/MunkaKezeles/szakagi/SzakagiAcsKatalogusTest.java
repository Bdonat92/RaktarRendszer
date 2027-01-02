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

/** Ács katalógus: SQL, főmappa, számítás, meglévő szakágak érintetlensége. */
class SzakagiAcsKatalogusTest {

    private static final String[] KODOK = {
        "AC-FEL-SZALL", "AC-FEL-ALLV", "AC-VED-FA",
        "AC-TALPSZ", "AC-SZARU", "AC-TAREJ", "AC-SZEL", "AC-FOGO", "AC-KOTO", "AC-SZEK", "AC-VALTO",
        "AC-FOLIA", "AC-PARA", "AC-ELLEN", "AC-LEC", "AC-DESZKA", "AC-OSB",
        "AC-HOSZ-KOZ", "AC-HOSZ-UV",
        "AC-OROM", "AC-ABLAK-KER", "AC-KEM-KER", "AC-KIBUV-KER", "AC-ERESZ", "AC-HOMLOK"
    };

    private static final String[] ANYAGOK = {
        "FA-SZARU", "FA-TALPSZ", "FA-TAREJ", "FA-SZEL", "FA-FOGO", "FA-KOTO", "FA-SZEK", "FA-VALTO",
        "FA-LEC", "FA-ELLEN", "FA-DESZKA", "FA-OSB", "FA-ERESZ", "FA-HOMLOK",
        "VED-FA", "FOL-PARA", "FOL-PARAZARO", "FOL-SZALAG", "HOSZ-KOZ", "HOSZ-UV",
        "SZEG-ACS", "CSAVAR-ACS", "KAPOCS-ACS", "RAG-PARA"
    };

    @Test
    void acsSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_acs_katalogus.sql"),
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
        assertEquals(25, KODOK.length);
        assertEquals(24, ANYAGOK.length);
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Ács'"));
        assertTrue(sql.contains("(301, 'Ács'"));
        assertTrue(sql.contains("A segéd ideje a szakmunkásórában van"));
        assertFalse(sql.contains("'NY-TET-"));
        assertFalse(sql.contains("'KM-KEM-"));
        assertFalse(sql.contains("'kg'"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_acs_arak.sql"),
                StandardCharsets.UTF_8);
        assertTrue(arSql.toLowerCase().contains("insert into szakagi_anyag_ar"));
        assertTrue(arSql.toLowerCase().contains("where not exists"));
        assertFalse(arSql.toLowerCase().contains("termekek"));
        assertTrue(arSql.contains("anyag_id=316"));
        assertTrue(arSql.contains("Strotex"));
        assertTrue(arSql.contains("nem átlagoltuk"));
    }

    @Test
    void nincsJavaListaAmiAcsKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    String also = szoveg.toLowerCase();
                    assertFalse(szoveg.contains("AC-SZARU") && also.contains("insert into"), p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("szakagi_acs_katalogus.sql"));
        assertTrue(tarolo.contains("acsKatalogusHaHianyzik"));
        String kapu = tarolo.substring(tarolo.indexOf("private void acsKatalogusHaHianyzik"),
                tarolo.indexOf("private void tetofedesKatalogusHaHianyzik"));
        assertTrue(kapu.contains("SZAKAG_ACS"));
        assertTrue(kapu.contains("darabSzakag"));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("SZAKAG_ACS"));
        assertTrue(panel.contains("CSOPORT_ACS_TETO_BADOG"));
    }

    @Test
    void faFomappaAlattVanAzAcs() {
        List<GipszNorma> lista = new ArrayList<>();
        lista.add(gipsz());
        lista.add(szaruNorma());
        lista.add(SzakagiTarolo.mintGipsz(tetoMinta(403, "Betoncserép", "TF-BET-KOZ")));
        lista.add(SzakagiTarolo.mintGipsz(badogMinta(502, "Ereszcsatorna és lefolyó", "BA-ERESZ-SZIN")));
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(lista, "");
        assertTrue(KalkulacioNormaFa.gyerekCimek(gyoker).contains("Gipszkartonszerelés"));
        assertTrue(KalkulacioNormaFa.gyerekCimek(gyoker).contains(SzakagiAzon.CSOPORT_ACS_TETO_BADOG));
        assertFalse(KalkulacioNormaFa.gyerekCimek(gyoker).contains("Ács"));
        DefaultMutableTreeNode csoport = KalkulacioNormaFa.keresUt(gyoker, SzakagiAzon.CSOPORT_ACS_TETO_BADOG);
        assertNotNull(csoport);
        assertEquals(List.of("Ács", "Tetőfedés", "Bádogozás"), KalkulacioNormaFa.gyerekCimek(csoport));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker,
                SzakagiAzon.CSOPORT_ACS_TETO_BADOG, "Ács", "Fedélszerkezet", "AC-SZARU"));
        GipszNorma szaru = (GipszNorma) KalkulacioNormaFa.keresUt(gyoker,
                SzakagiAzon.CSOPORT_ACS_TETO_BADOG, "Ács", "Fedélszerkezet", "AC-SZARU").getUserObject();
        assertEquals(SzakagiAzon.CSOPORT_ACS_TETO_BADOG + " / Ács / Fedélszerkezet",
                KalkulacioNormaFa.faUtvonal(szaru));
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(csoport));
    }

    @Test
    void acsM2EsOraDij() {
        GipszNorma norma = szaruNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.hosszM = 8.0;
        felulet.magassagM = 5.0;
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.nev = "Ács";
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
        assertEquals(40.0d * 0.55d, sor.ora, 1e-9);
        assertEquals(10_000d, sor.oradij, 0.001);
        assertEquals(Math.round(sor.ora * 10_000d), sor.munkadij, 0.001);
        assertEquals(1d, sor.magassagSzorzo, 1e-9);
    }

    @Test
    void acsBetoltodikEsMasodikFutasNemDuplaz() throws Exception {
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
            assertEquals(53, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Kőműves'"));
            assertEquals(72, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Nyílászáró'"));
            assertEquals(25, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Ács'"));
            assertEquals(24, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Ács'"));
            assertEquals(22, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Tetőfedés'"));
            assertEquals(24, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Tetőfedés'"));
            assertEquals(15, szam(st, "SELECT COUNT(*) FROM szakagi_norma WHERE szakag='Bádogozás'"));
            assertEquals(18, szam(st, "SELECT COUNT(*) FROM szakagi_anyag WHERE szakag='Bádogozás'"));
            try (ResultSet rs = st.executeQuery(
                    "SELECT n.kod FROM szakagi_norma n WHERE n.szakag='Ács' AND (n.id < 301 OR n.id > 399)")) {
                assertFalse(rs.next(), "Ács norma csak a 301-399 sávban lehet.");
            }
        }
        List<GipszNorma> faForras = new ArrayList<>();
        faForras.add(gipsz());
        faForras.addAll(tarolo.normakMintGipsz());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(faForras, "");
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker,
                SzakagiAzon.CSOPORT_ACS_TETO_BADOG, "Ács", "Tetősík rétegrend", "AC-FOLIA"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Nyílászáró", "Tetőtéri ablakok", "NY-TET-KOZ"));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Válaszfal és kémény", "KM-KEM-REND"));
        DefaultMutableTreeNode csoport = KalkulacioNormaFa.keresUt(gyoker, SzakagiAzon.CSOPORT_ACS_TETO_BADOG);
        assertNotNull(csoport);
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(csoport));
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

    private static GipszNorma szaruNorma() {
        SzakagiNorma n = minta(305, "Fedélszerkezet", "AC-SZARU", "m2", 0.55);
        SzakagiNormaAnyag fa = new SzakagiNormaAnyag();
        fa.anyagId = 301;
        fa.anyagNev = "Fenyő szarufa";
        fa.egyseg = "fm";
        fa.mennyisegPerEgyseg = 1.20;
        fa.arHianyzik = true;
        n.anyagok.add(fa);
        return SzakagiTarolo.mintGipsz(n);
    }

    private static SzakagiNorma minta(int id, String kat, String kod, String egyseg, double ora) {
        SzakagiNorma n = new SzakagiNorma();
        n.id = id;
        n.szakag = SzakagiAzon.SZAKAG_ACS;
        n.kategoria = kat;
        n.kod = kod;
        n.nev = kod;
        n.egyseg = egyseg;
        n.oraPerEgyseg = ora;
        n.aktiv = true;
        return n;
    }

    private static SzakagiNorma tetoMinta(int id, String kat, String kod) {
        SzakagiNorma n = minta(id, kat, kod, "m2", 0.42);
        n.szakag = SzakagiAzon.SZAKAG_TETOFEDES;
        return n;
    }

    private static SzakagiNorma badogMinta(int id, String kat, String kod) {
        SzakagiNorma n = minta(id, kat, kod, "fm", 0.28);
        n.szakag = SzakagiAzon.SZAKAG_BADOGOZAS;
        return n;
    }
}
