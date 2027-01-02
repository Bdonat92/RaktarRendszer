package MunkaKezeles.szakagi;

import MunkaKezeles.gipszarajanlat.GipszArajanlat;
import MunkaKezeles.gipszarajanlat.GipszBeallitas;
import MunkaKezeles.gipszarajanlat.GipszFelulet;
import MunkaKezeles.gipszarajanlat.GipszHelyiseg;
import MunkaKezeles.gipszarajanlat.GipszNorma;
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

/** Bádogozás katalógus: SQL, főmappa, fm mennyiség. */
class SzakagiBadogozasKatalogusTest {

    private static final String[] KODOK = {
        "BA-FEL-SZALL",
        "BA-ERESZ-SZIN", "BA-ERESZ-HORG", "BA-LEFOLYO-SZIN", "BA-LEFOLYO-HORG", "BA-SZOGLET", "BA-BETORK",
        "BA-PARKANY", "BA-FAL", "BA-CSEPPEM",
        "BA-KEMENY", "BA-TETABLAK",
        "BA-VAPA", "BA-ATTIKA", "BA-OROM"
    };

    private static final String[] ANYAGOK = {
        "CSAT-SZIN", "CSAT-HORG", "LEFOLY-SZIN", "LEFOLY-HORG", "KAMPO", "SZOGL", "BETORK", "BILINCS",
        "VEGLEMEZ", "PARKANY-BADOG", "FAL-SZEG", "KEM-BADOG", "TET-BADOG", "VAPA-BADOG", "ATTIKA-BADOG",
        "OROM-BADOG", "CSEPP-LEM", "TABLA-LEM"
    };

    @Test
    void badogozasSqlCsakSzakagiTablatIrEsNincsAr() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_badogozas_katalogus.sql"),
                StandardCharsets.UTF_8);
        String also = sql.toLowerCase();
        assertTrue(also.contains("insert into szakagi_anyag"));
        assertTrue(also.contains("insert into szakagi_norma"));
        assertTrue(also.contains("insert into szakagi_norma_anyag"));
        assertFalse(also.contains("insert into szakagi_anyag_ar"));
        assertFalse(also.contains("termekek"));
        assertEquals(15, KODOK.length);
        assertEquals(18, ANYAGOK.length);
        for (String kod : KODOK) {
            assertTrue(sql.contains("'" + kod + "'"), kod);
        }
        for (String cikk : ANYAGOK) {
            assertTrue(sql.contains("'" + cikk + "'"), cikk);
        }
        assertTrue(sql.contains("'Bádogozás'"));
        assertTrue(sql.contains("(501, 'Bádogozás'"));
        assertFalse(sql.contains("'KM-KEM-"));
        assertFalse(sql.contains("'NY-TET-"));
        String arSql = Files.readString(Path.of("src/main/resources/sql/szakagi_badogozas_arak.sql"),
                StandardCharsets.UTF_8);
        assertTrue(arSql.contains("anyag_id=501"));
        assertTrue(arSql.toLowerCase().contains("where not exists"));
        assertFalse(arSql.toLowerCase().contains("termekek"));
    }

    @Test
    void nincsJavaListaAmiBadogKatalogustSzurna() throws IOException {
        Path gyoker = Path.of("src/main/java");
        try (Stream<Path> fajlok = Files.walk(gyoker)) {
            fajlok.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                try {
                    String szoveg = Files.readString(p, StandardCharsets.UTF_8);
                    assertFalse(szoveg.contains("BA-ERESZ-SZIN") && szoveg.toLowerCase().contains("insert into"),
                            p.toString());
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(tarolo.contains("badogozasKatalogusHaHianyzik"));
        String kapu = tarolo.substring(tarolo.indexOf("private void badogozasKatalogusHaHianyzik"),
                tarolo.indexOf("void ujraBiztositTesztnek"));
        assertTrue(kapu.contains("SZAKAG_BADOGOZAS"));
        assertTrue(kapu.contains("darabSzakag"));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("SZAKAG_BADOGOZAS"));
    }

    @Test
    void faFomappaAlattVanABadogozas() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 502;
        n.szakag = SzakagiAzon.SZAKAG_BADOGOZAS;
        n.kategoria = "Ereszcsatorna és lefolyó";
        n.kod = "BA-ERESZ-SZIN";
        n.nev = "Függőeresz csatorna, színes";
        n.egyseg = "fm";
        n.oraPerEgyseg = 0.28;
        n.aktiv = true;
        GipszNorma g = SzakagiTarolo.mintGipsz(n);
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(List.of(g), "");
        assertEquals(List.of(SzakagiAzon.CSOPORT_ACS_TETO_BADOG), KalkulacioNormaFa.gyerekCimek(gyoker));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker,
                SzakagiAzon.CSOPORT_ACS_TETO_BADOG, "Bádogozás", "Ereszcsatorna és lefolyó", "BA-ERESZ-SZIN"));
        assertEquals(SzakagiAzon.CSOPORT_ACS_TETO_BADOG + " / Bádogozás / Ereszcsatorna és lefolyó",
                g.eszkozKategoria);
    }

    @Test
    void fmCsatornaMeret1() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 502;
        n.szakag = SzakagiAzon.SZAKAG_BADOGOZAS;
        n.kod = "BA-ERESZ-SZIN";
        n.nev = "Függőeresz csatorna, színes";
        n.egyseg = "fm";
        n.oraPerEgyseg = 0.28;
        n.aktiv = true;
        GipszNorma norma = SzakagiTarolo.mintGipsz(n);
        GipszFelulet fm = new GipszFelulet();
        fm.normaId = norma.id;
        fm.hosszM = 12.5;
        GipszHelyiseg h = new GipszHelyiseg();
        h.feluletek.add(fm);
        GipszArajanlat a = new GipszArajanlat();
        a.oradij = 10_000;
        a.haszonKezi = true;
        a.helyisegek.add(h);
        assertEquals(12.5d, GipszSzamitas.szamol(a, new GipszBeallitas(), List.of(norma)).sorok.get(0).mennyiseg, 1e-9);
    }
}
