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
import java.util.List;
import java.util.stream.Stream;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tetőfedés katalógus: SQL, főmappa, m2 mennyiség. */
class SzakagiTetofedesKatalogusTest {

    private static final String[] KODOK = {
        "TF-FEL-SZALL",
        "TF-BET-ALAP", "TF-BET-KOZ", "TF-BET-PRE",
        "TF-KER-ALAP", "TF-KER-KOZ", "TF-KER-PRE", "TF-KER-SIK",
        "TF-FEM", "TF-TRAP",
        "TF-GERINC", "TF-ELGERINC", "TF-VAPA-CS", "TF-SZEGELY",
        "TF-HOFOGO", "TF-RACCS", "TF-KIBUVO", "TF-SZELL", "TF-ERESZSZELL", "TF-JARO", "TF-BIZT", "TF-ATTOR"
    };

    private static final String[] ANYAGOK = {
        "CSER-BET-ALAP", "CSER-BET-KOZ", "CSER-BET-PRE",
        "CSER-KER-ALAP", "CSER-KER-KOZ", "CSER-KER-PRE", "CSER-KER-SIK",
        "CSER-FEM", "LEM-TRAP", "KUP", "SZEGELY-CS", "SZELL-CS", "HOFOGO", "HOFOGO-RACS",
        "KIBUVO", "ERESZ-SZELL", "GERINC-SZAL", "KUP-ROGZ", "VIHARKAPOCS", "JARO", "BIZT-KAMPO",
        "VAPA-TOMITO", "CSAVAR-FEM", "KEZDO-KUP"
    };

    @Test
    void tetofedesSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_tetofedes_katalogus.sql"),
                StandardCharsets.UTF_8);
        String also = sql.toLowerCase();
        assertTrue(also.contains("insert into szakagi_anyag"));
        assertTrue(also.contains("insert into szakagi_norma"));
        assertTrue(also.contains("insert into szakagi_norma_anyag"));
        assertFalse(also.contains("insert into szakagi_anyag_ar"));
        assertFalse(also.contains("termekek"));
        assertFalse(also.contains("gipsz_"));
        assertEquals(22, KODOK.length);
        assertEquals(24, ANYAGOK.length);
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Tetőfedés'"));
        assertTrue(sql.contains("(401, 'Tetőfedés'"));
        assertFalse(sql.contains("'NY-TET-"));
        assertFalse(sql.contains("'AC-FOLIA'"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_tetofedes_arak.sql"),
                StandardCharsets.UTF_8);
        assertTrue(arSql.contains("anyag_id=402"));
        assertTrue(arSql.contains("ujhazbodrogi.hu"));
        assertTrue(arSql.toLowerCase().contains("where not exists"));
        assertFalse(arSql.contains("BMI_Bramac"));
    }

    @Test
    void nincsJavaListaAmiTetofedesKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    assertFalse(szoveg.contains("TF-BET-KOZ") && szoveg.toLowerCase().contains("insert into"),
                            p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("tetofedesKatalogusHaHianyzik"));
        String kapu = tarolo.substring(tarolo.indexOf("private void tetofedesKatalogusHaHianyzik"),
                tarolo.indexOf("private void badogozasKatalogusHaHianyzik"));
        assertTrue(kapu.contains("SZAKAG_TETOFEDES"));
        assertTrue(kapu.contains("darabSzakag"));
    }

    @Test
    void faFomappaAlattVanATetofedes() {
        GipszNorma beton = betonNorma();
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(List.of(beton), "");
        assertEquals(List.of(SzakagiAzon.CSOPORT_ACS_TETO_BADOG), KalkulacioNormaFa.gyerekCimek(gyoker));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker,
                SzakagiAzon.CSOPORT_ACS_TETO_BADOG, "Tetőfedés", "Betoncserép", "TF-BET-KOZ"));
        assertTrue(KalkulacioNormaFa.arazatlanNorma(beton));
        assertTrue(KalkulacioNormaFa.arazatlanFigyelmeztetes(beton).contains("árazatlan"));
        DefaultMutableTreeNode csoport = KalkulacioNormaFa.keresUt(gyoker, SzakagiAzon.CSOPORT_ACS_TETO_BADOG);
        assertTrue(KalkulacioNormaFa.arazatlanCsomopont(csoport));
    }

    @Test
    void betonM2MeretSzorzat() {
        GipszNorma norma = betonNorma();
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = norma.id;
        felulet.hosszM = 10.0;
        felulet.magassagM = 6.0;
        GipszHelyiseg helyiseg = new GipszHelyiseg();
        helyiseg.feluletek.add(felulet);
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.oradij = 10_000;
        ajanlat.haszonKezi = true;
        ajanlat.helyisegek.add(helyiseg);
        GipszSorEredmeny sor = GipszSzamitas.szamol(ajanlat, new GipszBeallitas(), List.of(norma)).sorok.get(0);
        assertEquals(60.0d, sor.mennyiseg, 1e-9);
        assertEquals(60.0d * 0.42d, sor.ora, 1e-9);
    }

    @Test
    void kibuvoDbUresenEgy() {
        GipszNorma kibuvo = SzakagiTarolo.mintGipsz(minta(417, "Tető kiegészítők", "TF-KIBUVO", "db", 1.20));
        GipszFelulet ures = new GipszFelulet();
        ures.normaId = kibuvo.id;
        GipszHelyiseg h = new GipszHelyiseg();
        h.feluletek.add(ures);
        GipszArajanlat a = new GipszArajanlat();
        a.oradij = 10_000;
        a.haszonKezi = true;
        a.helyisegek.add(h);
        assertEquals(1d, GipszSzamitas.szamol(a, new GipszBeallitas(), List.of(kibuvo)).sorok.get(0).mennyiseg, 1e-9);
    }

    private static GipszNorma betonNorma() {
        SzakagiNorma n = minta(403, "Betoncserép", "TF-BET-KOZ", "m2", 0.42);
        n.nev = "Betoncserép fedés, közép";
        SzakagiNormaAnyag cser = new SzakagiNormaAnyag();
        cser.anyagId = 402;
        cser.anyagNev = "Betoncserép, közép";
        cser.egyseg = "db";
        cser.mennyisegPerEgyseg = 10.00;
        cser.arHianyzik = true;
        n.anyagok.add(cser);
        return SzakagiTarolo.mintGipsz(n);
    }

    private static SzakagiNorma minta(int id, String kat, String kod, String egyseg, double ora) {
        SzakagiNorma n = new SzakagiNorma();
        n.id = id;
        n.szakag = SzakagiAzon.SZAKAG_TETOFEDES;
        n.kategoria = kat;
        n.kod = kod;
        n.nev = kod;
        n.egyseg = egyseg;
        n.oraPerEgyseg = ora;
        n.aktiv = true;
        return n;
    }
}
