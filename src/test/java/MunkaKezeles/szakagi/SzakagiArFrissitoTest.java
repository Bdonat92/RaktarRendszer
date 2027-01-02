package MunkaKezeles.szakagi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SzakagiArFrissitoTest {

    @Test
    void listabolCsakAMegnevezettTermekNettoAraJon() {
        String html = ""
                + "<h5 class=\"card-title\">Nyerskavics NHK 0/126</h5>"
                + "<h6>Nettó ár: 1685 Ft / tonna <br>Bruttó ár: 2140 Ft / tonna</h6>"
                + "<h5 class=\"card-title\">Homok OH 0/4 PTT</h5>"
                + "<h6>Nettó ár: 3345 Ft / tonna <br>Bruttó ár: 4250 Ft / tonna</h6>";
        SzakagiAnyag anyag = new SzakagiAnyag();
        anyag.nev = "Ágyazati homok OH 0/4 mm";
        anyag.cikkszam = "HOMOK-04";
        anyag.egyseg = "t";
        SzakagiArFrissito.Eredmeny e = SzakagiArFrissito.ertelmez(html, anyag, "http://example.invalid/lista");
        assertTrue(e.siker);
        assertEquals(3345d, e.netto, 0.001);
        assertEquals("nettó", e.afaJelleg);
    }

    @Test
    void ismeretlenTermekreNemIrArat() {
        String html = "<h5>Nyerskavics NHK 0/126</h5><h6>Nettó ár: 1685 Ft / tonna</h6>";
        SzakagiAnyag anyag = new SzakagiAnyag();
        anyag.nev = "Zúzottkő 0/32 mm ágyazathoz";
        anyag.cikkszam = "ZK-032";
        anyag.egyseg = "t";
        SzakagiArFrissito.Eredmeny e = SzakagiArFrissito.ertelmez(html, anyag, "http://example.invalid/lista");
        assertFalse(e.siker);
    }

    @Test
    void lerakonalAKértM3OszlopJon() {
        String html = ""
                + "<p>Gyáli árlista (nettó árak)</p>"
                + "<table><tr><td>FÖLD ÉS KÖVEK</td><td>9</td><td>HAK 170504</td>"
                + "<td class=\"text-center\">2300</td><td class=\"text-center\">3700</td></tr></table>";
        SzakagiAnyag anyag = new SzakagiAnyag();
        anyag.nev = "Inert föld lerakói díj";
        anyag.cikkszam = "170504";
        anyag.egyseg = "m3";
        SzakagiArFrissito.Eredmeny e = SzakagiArFrissito.ertelmez(html, anyag, "http://example.invalid/lerako");
        assertTrue(e.siker, e.uzenet);
        assertEquals(3700d, e.netto, 0.001);
    }
}
