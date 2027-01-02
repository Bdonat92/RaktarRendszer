package MunkaKezeles.szakagi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A szakági anyagablak betöltése ne legyen N+1, és megnyitáskor ne fusson internetes árfrissítés. */
class SzakagiAblakBetoltTest {

    @Test
    void csoportositottArakbolTomegesenValaszt() {
        SzakagiAnyagAr internet = ar(1, 1, 5890, false, true);
        SzakagiAnyagAr kezi = ar(2, 1, 6100, true, false);
        SzakagiAnyagAr masik = ar(3, 2, 3345, false, true);
        Map<Integer, List<SzakagiAnyagAr>> csoport = SzakagiArValaszto.csoportosit(List.of(internet, kezi, masik));
        assertEquals(2, csoport.size());
        SzakagiAnyagAr elso = SzakagiArValaszto.valaszt(csoport.get(1), "t");
        assertEquals(6100d, elso.nettoEgysegar, 0.001);
        assertTrue(elso.kezi);
        SzakagiAnyagAr masodik = SzakagiArValaszto.valaszt(csoport.get(2), "t");
        assertEquals(3345d, masodik.nettoEgysegar, 0.001);
        assertFalse(masodik.kezi);
    }

    @Test
    void ablakMegnyitasaNemKerInternetesAratEsNemKerdezAnyagonkent() throws IOException {
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        String konstruktor = szelet(panel, "public SzakagiAnyagPanel", "private void felepit");
        String betolt = szelet(panel, "private void betolt()", "private void comboFrissit");
        String ertek = szelet(panel, "public Object getValueAt", "default:");
        assertFalse(konstruktor.contains("SzakagiArFrissito"));
        assertFalse(betolt.contains("SzakagiArFrissito"));
        assertFalse(betolt.contains("GipszTarolo"));
        assertFalse(betolt.contains("biztositTablakEsAlapadatok"));
        assertTrue(betolt.contains("valasztottArak"));
        assertFalse(ertek.contains("valasztottAr"));
        assertFalse(ertek.contains("tarolo"));
        String ablak = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagAblak.java"),
                StandardCharsets.UTF_8);
        String ablakKonstruktor = szelet(ablak, "public SzakagiAnyagAblak", "public SzakagiAnyagPanel panel");
        assertFalse(ablakKonstruktor.contains("SzakagiArFrissito"));
        assertTrue(ablak.contains("SzakagiAnyagPanel"));
    }

    @Test
    void taroloBiztositasGyorsitotarazottEsNincsAnyagonkentiAr() throws IOException {
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8);
        String biztosit = szelet(tarolo, "public void biztosit()", "public List<SzakagiAnyag> anyagok");
        String normaAnyag = szelet(tarolo, "private void olvasNormaAnyagok", "private List<SzakagiAnyagAr> arakMindNyers");
        String kapcsolt = szelet(tarolo, "public List<SzakagiNorma> normakAnyaghoz", "public void mentesNorma");
        assertTrue(biztosit.contains("if (biztositva)"));
        assertTrue(tarolo.contains("valasztottArak"));
        assertTrue(tarolo.contains("arakMindNyers"));
        assertFalse(normaAnyag.contains("arakNyers"));
        assertFalse(kapcsolt.contains("normak(false)"));
        assertFalse(tarolo.toLowerCase().contains("insert into termekek"));
        assertFalse(tarolo.toLowerCase().contains("insert into eszkozok"));
    }

    private static String szelet(String szoveg, String kezdet, String veg) {
        int i = szoveg.indexOf(kezdet);
        int j = szoveg.indexOf(veg, i + kezdet.length());
        assertTrue(i >= 0, "Hiányzó rész: " + kezdet);
        assertTrue(j > i, "Hiányzó rész: " + veg);
        return szoveg.substring(i, j);
    }

    private static SzakagiAnyagAr ar(int id, int anyagId, double netto, boolean kezi, boolean internet) {
        SzakagiAnyagAr a = new SzakagiAnyagAr();
        a.id = id;
        a.anyagId = anyagId;
        a.nettoEgysegar = netto;
        a.egyseg = "t";
        a.kezi = kezi;
        a.internetes = internet;
        a.aktiv = true;
        a.lekeresIdeje = LocalDateTime.of(2027, 1, 2, 14, 0);
        a.forrasUrl = internet ? "https://example.invalid/ar" : "";
        return a;
    }
}
