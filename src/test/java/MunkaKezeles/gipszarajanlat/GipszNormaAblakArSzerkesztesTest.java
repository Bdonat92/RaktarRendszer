package MunkaKezeles.gipszarajanlat;

import MunkaKezeles.szakagi.SzakagiAzon;
import MunkaKezeles.szakagi.SzakagiNorma;
import MunkaKezeles.szakagi.SzakagiNormaAnyag;
import MunkaKezeles.szakagi.SzakagiTarolo;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A normafa anyaglistáján az egységár szerkeszthető, a meglévő ártárolón keresztül. */
class GipszNormaAblakArSzerkesztesTest {

    @Test
    void normaAblakEgysegarOszlopaSzerkeszthetoEsMeglevoMentestHasznal() throws IOException {
        String ablak = Files.readString(Path.of("src/main/java/MunkaKezeles/gipszarajanlat/GipszNormaAblak.java"),
                StandardCharsets.UTF_8);
        String szerkeszt = szelet(ablak, "public boolean isCellEditable", "public Object getValueAt");
        String mentes = szelet(ablak, "private void egysegarMent", "private GipszNormaAnyag kijeloltSzakagiAnyag");
        assertTrue(szerkeszt.contains("columnIndex == 4"));
        assertTrue(ablak.contains("egysegarMent"));
        assertTrue(mentes.contains("mentesKeziAr"));
        assertTrue(mentes.contains("mentesTermekNettoAr"));
        assertTrue(mentes.contains("szakagiArakFrissit"));
        assertTrue(mentes.contains("gipszArakFrissit"));
        assertFalse(mentes.toLowerCase().contains("insert into termekek"));
        assertFalse(mentes.toLowerCase().contains("insert into termek_arak"));
        String szakagiMentes = szelet(ablak, "private void szakagiEgysegarMent", "private void gipszEgysegarMent");
        assertTrue(szakagiMentes.contains("mentesKeziAr"));
        assertFalse(szakagiMentes.contains("mentesTermekNettoAr"));
        assertFalse(szakagiMentes.contains("GipszTarolo"));
        String gipszMentes = szelet(ablak, "private void gipszEgysegarMent", "private void gipszArakFrissit");
        assertTrue(gipszMentes.contains("mentesTermekNettoAr"));
        assertFalse(gipszMentes.contains("mentesKeziAr"));
        String panel = Files.readString(Path.of("src/main/java/MunkaKezeles/szakagi/SzakagiAnyagPanel.java"),
                StandardCharsets.UTF_8);
        assertTrue(panel.contains("mentesKeziAr"));
        assertTrue(ablak.contains("SzakagiAnyagPanel"));
    }

    @Test
    void keziArUtanAFaNemMaradArazatlan() {
        GipszNorma arazatlan = SzakagiTarolo.mintGipsz(foldmunkaToltes());
        GipszNorma masik = SzakagiTarolo.mintGipsz(foldmunkaAgyazatArazott());
        assertTrue(KalkulacioNormaFa.arazatlanNorma(arazatlan));
        assertTrue(KalkulacioNormaFa.arazatlanFigyelmeztetes(arazatlan).contains("árazatlan anyagot tartalmaz"));

        GipszNormaAnyag anyag = arazatlan.anyagok.get(0);
        anyag.egysegar = 4500d;
        anyag.arHianyzik = false;
        anyag.beszallitoNev = "kézi ár";

        assertFalse(KalkulacioNormaFa.arazatlanNorma(arazatlan));
        assertNull(KalkulacioNormaFa.arazatlanFigyelmeztetes(arazatlan));
        assertTrue(KalkulacioNormaFa.anyagSzukseglet(arazatlan).get(0).fuggetlen);
        assertNull(KalkulacioNormaFa.anyagSzukseglet(arazatlan).get(0).termekId);

        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(List.of(arazatlan, masik), "");
        DefaultMutableTreeNode tetel = KalkulacioNormaFa.keresUt(gyoker,
                "Gépi földmunka", "Feltöltés és terep", "GF-TOLTES");
        assertNotNull(tetel);
        assertFalse(KalkulacioNormaFa.arazatlanCsomopont(tetel));
        DefaultMutableTreeNode munkanem = KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka", "Feltöltés és terep");
        assertNotNull(munkanem);
        assertFalse(KalkulacioNormaFa.arazatlanCsomopont(munkanem));
        DefaultMutableTreeNode szakag = KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka");
        assertNotNull(szakag);
        assertFalse(KalkulacioNormaFa.arazatlanCsomopont(szakag));
    }

    @Test
    void gipszEgysegarBeirasaUtanATetelArazott() {
        GipszNorma gipsz = gipszHianyzoAr();
        assertTrue(KalkulacioNormaFa.arazatlanNorma(gipsz));
        GipszNormaAnyag lap = gipsz.anyagok.get(0);
        lap.egysegar = 850d;
        lap.nettoAr2 = 850d;
        assertFalse(KalkulacioNormaFa.arazatlanNorma(gipsz));
        assertNull(KalkulacioNormaFa.arazatlanFigyelmeztetes(gipsz));
        assertFalse(KalkulacioNormaFa.anyagSzukseglet(gipsz).get(0).fuggetlen);
    }

    private static String szelet(String szoveg, String kezdet, String veg) {
        int i = szoveg.indexOf(kezdet);
        int j = szoveg.indexOf(veg, i + kezdet.length());
        assertTrue(i >= 0, "Hiányzó rész: " + kezdet);
        assertTrue(j > i, "Hiányzó rész: " + veg);
        return szoveg.substring(i, j);
    }

    private static SzakagiNorma foldmunkaToltes() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 37;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kategoria = "Feltöltés és terep";
        n.kod = "GF-TOLTES";
        n.nev = "Hozott föld vagy töltőanyag terítése";
        n.egyseg = "m3";
        n.oraPerEgyseg = 0.08;
        SzakagiNormaAnyag a = new SzakagiNormaAnyag();
        a.anyagId = 4;
        a.anyagNev = "Töltőföld / hozott föld";
        a.egyseg = "m3";
        a.mennyisegPerEgyseg = 1.15;
        a.veszteseg = 0.05;
        a.arHianyzik = true;
        n.anyagok.add(a);
        return n;
    }

    private static SzakagiNorma foldmunkaAgyazatArazott() {
        SzakagiNorma n = new SzakagiNorma();
        n.id = 35;
        n.szakag = SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA;
        n.kategoria = "Visszatöltés és tömörítés";
        n.kod = "GF-AGY-ZK";
        n.nev = "Zúzottkő ágyazat terítése";
        n.egyseg = "m3";
        n.oraPerEgyseg = 0.12;
        SzakagiNormaAnyag a = new SzakagiNormaAnyag();
        a.anyagId = 1;
        a.anyagNev = "Zúzottkő 0/32 mm ágyazathoz";
        a.egyseg = "t";
        a.mennyisegPerEgyseg = 1.70;
        a.veszteseg = 0.05;
        a.arHianyzik = false;
        a.nettoEgysegar = 8000d;
        a.arForras = "teszt";
        n.anyagok.add(a);
        return n;
    }

    private static GipszNorma gipszHianyzoAr() {
        GipszNorma n = new GipszNorma();
        n.id = 12;
        n.kod = "CW75";
        n.nev = "Válaszfal CW75";
        n.eszkozKategoria = "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal";
        n.kategoria = "75-ös válaszfal";
        n.egyseg = "m2";
        n.anyagFeloldva = true;
        GipszNormaAnyag lap = new GipszNormaAnyag();
        lap.termekId = 42;
        lap.termekNev = "Gipszkarton lap 12,5 mm";
        lap.nev = lap.termekNev;
        lap.egyseg = "m2";
        lap.mennyisegPerEgyseg = 2.1;
        lap.egysegar = 0;
        lap.nettoAr = 0;
        lap.nettoAr2 = 0;
        n.anyagok.add(lap);
        return n;
    }
}
