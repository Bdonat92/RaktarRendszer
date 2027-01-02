package MunkaKezeles.szakagi;

import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.KalkulacioNormaFa;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A kombi-traktor felvonulás a földmunka katalógusban, a közös fában és a már betöltött törzs pótlásában. */
class SzakagiKombiFelvonulasTest {

    @Test
    void katalogusSqlTartalmazzaAKombiFelvonulastOraAlapon() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/sql/szakagi_gepi_foldmunka_katalogus.sql"),
                StandardCharsets.UTF_8);
        assertTrue(sql.contains("'GF-FEL-KOMBI'"));
        assertTrue(sql.contains("'Kombi-traktor ki-be állás'"));
        assertTrue(sql.contains("'tétel'"));
        assertTrue(sql.contains("Kombi-traktor kiállása és beállása"));
        assertTrue(sql.contains("saját lábon"));
        assertTrue(sql.contains("Családi háznál akkor kell"));
        assertTrue(sql.contains("Nem Ft/tétel díj"));
        assertTrue(sql.contains("1.60, 0.20, 1.80, 'kombi-traktor / árokásó-rakodó'"));
        assertFalse(sql.contains("Kombi-traktor kiszállítása, átállása és elszállítása"));
        assertTrue(sql.contains("'GF-FEL-MINI'"));
        assertTrue(sql.contains("3.20, 0.30, 3.50, 'minikotró 1,5–3,5 t'"));
        assertFalse(sql.toLowerCase().contains("insert into termekek"));
    }

    @Test
    void hianyzoKombiPotlasIdempotensSzakagEsKodAlapjan() throws IOException {
        String potlas = Files.readString(
                Path.of("src/main/resources/sql/szakagi_gepi_foldmunka_kombi_felvonulas.sql"),
                StandardCharsets.UTF_8);
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        assertTrue(potlas.contains("WHERE NOT EXISTS"));
        assertTrue(potlas.contains("szakag='Gépi földmunka' AND kod='GF-FEL-KOMBI'"));
        assertTrue(potlas.contains("'GF-FEL-KOMBI'"));
        assertTrue(potlas.contains("UPDATE szakagi_norma SET"));
        assertTrue(potlas.contains("Kombi-traktor ki-be állás"));
        assertTrue(potlas.contains("1.80"));
        assertFalse(potlas.contains("GF-FEL-MINI"));
        assertFalse(potlas.contains("GF-FEL-HOMLOK"));
        assertTrue(tarolo.contains("kombiFelvonulasHaHianyzik"));
        assertTrue(tarolo.contains("szakagi_gepi_foldmunka_kombi_felvonulas.sql"));
        assertTrue(tarolo.contains("futtatSqlHa(conn, KOMBI_FELVONULAS_SQL, false)"));
        String biztosit = tarolo.substring(tarolo.indexOf("public void biztosit()"),
                tarolo.indexOf("public List<SzakagiAnyag> anyagok"));
        assertTrue(biztosit.contains("katalogusSqlHaUres"));
        assertTrue(biztosit.contains("kombiFelvonulasHaHianyzik"));
        assertTrue(biztosit.contains("komuvesKatalogusHaHianyzik"));
    }

    @Test
    void kozosFaEsAjanlatTetelMutatjaAKombiFelvonulast() {
        GipszNorma kombi = SzakagiTarolo.mintGipsz(kombiFelvonulas());
        GipszNorma mini = SzakagiTarolo.mintGipsz(miniFelvonulas());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(List.of(kombi, mini), "");
        DefaultMutableTreeNode tetel = KalkulacioNormaFa.keresUt(gyoker,
                "Gépi földmunka", "Felvonulás és gép", "GF-FEL-KOMBI");
        assertNotNull(tetel);
        assertTrue(tetel.getUserObject() instanceof GipszNorma);
        GipszNorma aFan = (GipszNorma) tetel.getUserObject();
        assertEquals("GF-FEL-KOMBI", aFan.kod);
        assertEquals("tétel", aFan.egyseg);
        assertEquals(1.80d, aFan.oraPerEgyseg, 1e-9);
        assertEquals("Kombi-traktor ki-be állás", aFan.nev);
        assertEquals("Gépi földmunka / Felvonulás és gép", aFan.eszkozKategoria);
        assertEquals("Gépi földmunka / Felvonulás és gép", KalkulacioNormaFa.faUtvonal(aFan));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka", "Felvonulás és gép", "GF-FEL-MINI"));

        DefaultMutableTreeNode keresett = KalkulacioNormaFa.gyoker(List.of(kombi, mini), "kombi");
        assertEquals(List.of("Gépi földmunka"), KalkulacioNormaFa.gyerekCimek(keresett));
        assertNotNull(KalkulacioNormaFa.keresUt(keresett, "Gépi földmunka", "Felvonulás és gép", "GF-FEL-KOMBI"));
    }

    private static SzakagiNorma kombiFelvonulas() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 44;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kategoria = "Felvonulás és gép";
        n.kod = "GF-FEL-KOMBI";
        n.nev = "Kombi-traktor ki-be állás";
        n.ajanlatNev = "Kombi-traktor kiállása és beállása";
        n.egyseg = "tétel";
        n.geporaPerEgyseg = 1.60;
        n.szakmunkasOraPerEgyseg = 0.20;
        n.oraPerEgyseg = 1.80;
        n.gepTipus = "kombi-traktor / árokásó-rakodó";
        n.sorrend = 3;
        return n;
    }

    private static SzakagiNorma miniFelvonulas() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 1;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kategoria = "Felvonulás és gép";
        n.kod = "GF-FEL-MINI";
        n.nev = "Minikotró felvonulás";
        n.egyseg = "tétel";
        n.oraPerEgyseg = 3.50;
        n.sorrend = 1;
        return n;
    }
}
