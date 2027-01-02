package MunkaKezeles.gipszarajanlat;

import MunkaKezeles.szakagi.SzakagiAzon;
import MunkaKezeles.szakagi.SzakagiNorma;
import MunkaKezeles.szakagi.SzakagiNormaAnyag;
import MunkaKezeles.szakagi.SzakagiTarolo;
import java.util.List;
import javax.swing.tree.DefaultMutableTreeNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A közös normafa szakáganként csoportosít, a földmunka tétel a gyári anyagszükségletet mutatja. */
class KalkulacioNormaFaTest {

    @Test
    void faSzakagankentValikSzét() {
        GipszNorma gipsz = gipsz("CW75", "Válaszfal CW75", "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal");
        GipszNorma fold = SzakagiTarolo.mintGipsz(foldmunkaAgyazat());
        GipszNorma kesobbi = kesobbiSzakag();

        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(List.of(fold, kesobbi, gipsz), "");
        assertEquals(List.of("Gipszkartonszerelés", "Gépi földmunka", "Kőműves"),
                KalkulacioNormaFa.gyerekCimek(gyoker));

        DefaultMutableTreeNode gipszAg = KalkulacioNormaFa.keresUt(gyoker, "Gipszkartonszerelés");
        assertNotNull(gipszAg);
        assertTrue(KalkulacioNormaFa.gyerekCimek(gipszAg).contains("Válaszfal"));

        DefaultMutableTreeNode foldAg = KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka");
        assertNotNull(foldAg);
        assertEquals(List.of("Visszatöltés és tömörítés"), KalkulacioNormaFa.gyerekCimek(foldAg));
        DefaultMutableTreeNode tetel = KalkulacioNormaFa.keresUt(gyoker,
                "Gépi földmunka", "Visszatöltés és tömörítés", "GF-AGY-ZK");
        assertNotNull(tetel);
        assertTrue(tetel.getUserObject() instanceof GipszNorma);
        assertEquals("GF-AGY-ZK", ((GipszNorma) tetel.getUserObject()).kod);

        DefaultMutableTreeNode komuves = KalkulacioNormaFa.keresUt(gyoker, "Kőműves", "Falazás", "KM-FAL");
        assertNotNull(komuves);
    }

    @Test
    void foldmunkaTetelGyariAnyagszuksegletetMutat() {
        GipszNorma fold = SzakagiTarolo.mintGipsz(foldmunkaAgyazat());
        List<KalkulacioNormaFa.AnyagSzukseglet> sorok = KalkulacioNormaFa.anyagSzukseglet(fold);
        assertEquals(1, sorok.size());
        KalkulacioNormaFa.AnyagSzukseglet sor = sorok.get(0);
        assertEquals("Zúzottkő 0/32 mm ágyazathoz", sor.nev);
        assertEquals("t", sor.egyseg);
        assertEquals(1.70d, sor.mennyisegPerEgyseg, 1e-9);
        assertEquals(0.05d, sor.veszteseg, 1e-9);
        assertTrue(sor.fuggetlen);
        assertEquals(1, sor.szakagiAnyagId);
        assertNull(sor.termekId);
    }

    @Test
    void gipszAnyagMegmaradRaktariTermeknek() {
        GipszNorma gipsz = gipsz("CW75", "Válaszfal CW75", "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal");
        GipszNormaAnyag lap = new GipszNormaAnyag();
        lap.termekId = 42;
        lap.termekNev = "Gipszkarton lap 12,5 mm";
        lap.nev = lap.termekNev;
        lap.egyseg = "m2";
        lap.mennyisegPerEgyseg = 2.1;
        gipsz.anyagok.add(lap);

        List<KalkulacioNormaFa.AnyagSzukseglet> sorok = KalkulacioNormaFa.anyagSzukseglet(gipsz);
        assertEquals(1, sorok.size());
        assertEquals("Gipszkarton lap 12,5 mm", sorok.get(0).nev);
        assertEquals(2.1d, sorok.get(0).mennyisegPerEgyseg, 1e-9);
        assertFalse(sorok.get(0).fuggetlen);
        assertEquals(42, sorok.get(0).termekId);
        assertNull(sorok.get(0).szakagiAnyagId);
    }

    @Test
    void keresesSzukitiAFat() {
        GipszNorma gipsz = gipsz("CW75", "Válaszfal CW75", "Gipszkartonszerelés / Válaszfal / 75-ös válaszfal");
        GipszNorma fold = SzakagiTarolo.mintGipsz(foldmunkaAgyazat());
        DefaultMutableTreeNode gyoker = KalkulacioNormaFa.gyoker(List.of(gipsz, fold), "ágyazat");
        assertEquals(List.of("Gépi földmunka"), KalkulacioNormaFa.gyerekCimek(gyoker));
        assertNotNull(KalkulacioNormaFa.keresUt(gyoker, "Gépi földmunka", "Visszatöltés és tömörítés", "GF-AGY-ZK"));
    }

    private static GipszNorma gipsz(String kod, String nev, String ut) {
        GipszNorma n = new GipszNorma();
        n.id = 12;
        n.kod = kod;
        n.nev = nev;
        n.eszkozKategoria = ut;
        n.kategoria = "75-ös válaszfal";
        n.egyseg = "m2";
        n.anyagok.add(new GipszNormaAnyag());
        n.anyagok.clear();
        return n;
    }

    private static SzakagiNorma foldmunkaAgyazat() {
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
        a.arHianyzik = true;
        n.anyagok.add(a);
        return n;
    }

    private static GipszNorma kesobbiSzakag() {
        GipszNorma n = new GipszNorma();
        n.id = SzakagiAzon.kalkulacioId(900);
        n.szakagi = true;
        n.szakag = "Kőműves";
        n.kategoria = "Falazás";
        n.kod = "KM-FAL";
        n.nev = "Tégla falazat";
        n.egyseg = "m2";
        n.eszkozKategoria = "Kőműves / Falazás";
        return n;
    }
}
