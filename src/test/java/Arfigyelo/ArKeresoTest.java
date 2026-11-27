package Arfigyelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArKeresoTest {

    @Test
    void belepesUrlapMegorziARejtettMezot() {
        String html = "<form action=\"/belepes\" method=\"post\">"
                + "<input type=\"hidden\" name=\"_token\" value=\"abc\">"
                + "<input name=\"email\" value=\"\">"
                + "<input type=\"password\" name=\"password\">"
                + "</form>";
        ArKereso.BelepesUrlap urlap = ArKereso.belepesUrlap(html, "https://bolt.hu/belepes",
                "email", "password", "ceg@bolt.hu", "titok");
        assertEquals("https://bolt.hu/belepes", urlap.action);
        assertTrue(urlap.torzs.contains("_token=abc"));
        assertTrue(urlap.torzs.contains("email=ceg%40bolt.hu"));
        assertTrue(urlap.torzs.contains("password=titok"));
    }

    @Test
    void kategoriaLinkASajatKategoriaraMutat() {
        String html = "<a href=\"/villany\">Villanyszerelés</a>"
                + "<a href=\"/gipsz\">Gipszkarton</a>";
        assertEquals("https://bolt.hu/gipsz",
                ArKereso.kategoriaLink(html, "https://bolt.hu/", "Gipszkarton lapok"));
    }

    @Test
    void aKategoriabanASajatTermeketValasztja() {
        String html = "<div><a href=\"/p/csavar\">Facsavar 4x40</a> 890 Ft</div>"
                + "<div><a href=\"/p/lap\">Gipszkarton lap 12,5 mm</a> 2 490 Ft</div>";
        ArKereso.Talalat talalat = ArKereso.legjobbTermek(html, "https://bolt.hu/", "Gipszkarton lap 12,5 mm");
        assertEquals("https://bolt.hu/p/lap", talalat.url);
        assertEquals(2490.0, talalat.ar, 0.001);
    }

    @Test
    void masikMeretetNemVesziAt() {
        String html = "<a href=\"/p/15\">Gipszkarton lap 15 mm</a> 3 100 Ft";
        assertNull(ArKereso.legjobbTermek(html, "https://bolt.hu/", "Gipszkarton lap 12,5 mm"));
    }
}
