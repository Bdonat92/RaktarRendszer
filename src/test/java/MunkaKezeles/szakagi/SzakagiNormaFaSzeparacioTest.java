package MunkaKezeles.szakagi;

import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszNormaAnyag;
import MunkaKezeles.gipszarajanlat.KalkulacioNormaFa;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A közös normaablak a szakági anyagot nem viszi a raktári törzsbe. */
class SzakagiNormaFaSzeparacioTest {

    @Test
    void mintGipszFuggetlenMaradEsNincsTermekId() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 35;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kod = "GF-AGY-ZK";
        n.nev = "Zúzottkő ágyazat terítése";
        SzakagiNormaAnyag a = new SzakagiNormaAnyag();
        a.anyagId = 1;
        a.anyagNev = "Zúzottkő 0/32 mm ágyazathoz";
        a.egyseg = "t";
        a.mennyisegPerEgyseg = 1.70;
        n.anyagok.add(a);

        GipszNorma g = SzakagiTarolo.mintGipsz(n);
        assertTrue(g.szakagi());
        assertEqualsAnyag(g);
        KalkulacioNormaFa.AnyagSzukseglet sor = KalkulacioNormaFa.anyagSzukseglet(g).get(0);
        assertTrue(sor.fuggetlen);
        assertNull(sor.termekId);
        assertTrue(sor.szakagiAnyagId != null && sor.szakagiAnyagId == 1);
    }

    @Test
    void kozosAblakNemIrRaktariTermeketASzakagiAgon() throws IOException {
        String ablak = Files.readString(Path.of("src/main/java/MunkaKezeles/gipszarajanlat/GipszNormaAblak.java"),
                StandardCharsets.UTF_8).toLowerCase();
        String fa = Files.readString(Path.of("src/main/java/MunkaKezeles/gipszarajanlat/KalkulacioNormaFa.java"),
                StandardCharsets.UTF_8).toLowerCase();
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8).toLowerCase();
        assertTrue(ablak.contains("normakmintgipsz"));
        assertTrue(ablak.contains("szakagianyagpanel"));
        assertTrue(ablak.contains("a szakági anyag a független törzsből jön"));
        assertFalse(fa.contains("insert into termekek"));
        assertFalse(fa.contains("insert into eszkoz_termekek"));
        assertFalse(fa.contains("insert into termek_arak"));
        assertFalse(panel.contains("insert into termekek"));
        assertFalse(panel.contains("from termekek"));
        assertFalse(panel.contains("gipsztarolo"));
        String tarolo = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiTarolo.java"),
                StandardCharsets.UTF_8).toLowerCase();
        assertFalse(tarolo.contains("insert into termekek"));
        assertFalse(tarolo.contains("insert into eszkoz_termekek"));
        assertFalse(tarolo.contains("insert into termek_arak"));
    }

    private static void assertEqualsAnyag(GipszNorma g) {
        List<GipszNormaAnyag> anyagok = g.anyagok;
        assertTrue(anyagok != null && anyagok.size() == 1);
        GipszNormaAnyag a = anyagok.get(0);
        assertTrue(a.fuggetlen);
        assertNull(a.termekId);
        assertTrue(a.szakagiAnyagId != null && a.szakagiAnyagId == 1);
        assertTrue(a.termekNev.contains("Zúzottkő"));
    }
}
