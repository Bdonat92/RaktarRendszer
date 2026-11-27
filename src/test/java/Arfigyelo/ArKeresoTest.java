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

    @Test
    void cikkszamCsakAVeleKezdodoCikknevetEngedi() {
        String html = "<a href=\"/p/25\">FN 3,5x25 gipszkarton csavar</a> 890 Ft"
                + "<a href=\"/p/35\">FN 3,5x35 gipszkarton csavar</a> 990 Ft"
                + "<a href=\"/p/mas\">Facsavar 4x40</a> 120 Ft";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.termekLista(html, "https://bolt.hu/"), "Gipszkarton csavar 3,5x25", "FN 3,5x25");
        assertEquals("https://bolt.hu/p/25", valasztas.talalat.url);
        assertEquals(890.0, valasztas.talalat.ar, 0.001);
    }

    @Test
    void cikkszamNelkulASajatNevAzonosit() {
        String html = "<a href=\"/p/25\">FN 3,5x25 gipszkarton csavar</a> 890 Ft"
                + "<a href=\"/p/35\">FN 3,5x35 gipszkarton csavar</a> 990 Ft";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.termekLista(html, "https://bolt.hu/"), "Gipszkarton csavar 3,5x25", "");
        assertEquals("https://bolt.hu/p/25", valasztas.talalat.url);
    }

    @Test
    void tobbAzonosElotagbolAMasikMeretetElveti() {
        String html = "<a href=\"/p/35\">FN 3,5x35 gipszkarton csavar</a> 990 Ft"
                + "<a href=\"/p/45\">FN 3,5x45 gipszkarton csavar</a> 1 100 Ft";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.termekLista(html, "https://bolt.hu/"), "Gipszkarton csavar 3,5x25", "FN");
        assertNull(valasztas.talalat);
        assertEquals(2, valasztas.szurt);
    }

    @Test
    void egyetlenCikkszamTalalatotElfogad() {
        String html = "<a href=\"/p/egy\">WK-SD 4,2x70 önmetsző csavar</a> 15 Ft"
                + "<a href=\"/p/mas\">Dübel 8x40</a> 20 Ft";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.termekLista(html, "https://bolt.hu/"), "Raktári csavar", "WK-SD 4,2x70");
        assertEquals("https://bolt.hu/p/egy", valasztas.talalat.url);
    }

    @Test
    void tablazatOszlopokbolAMeretetEsANettoAratVeszi() {
        String html = "<a href=\"/akcio\">Gipszkarton csavar 3,5x25</a> 1 Ft"
                + "<table><tr>"
                + "<th>Cikkszám</th><th>Megnevezés</th><th>Átmérő</th><th>Hossz</th>"
                + "<th>Kiszerelés</th><th>Nettó egységár</th></tr>"
                + "<tr><td>FN-25</td><td><a href=\"/p/25\">Gipszkarton csavar</a></td>"
                + "<td>3,5</td><td>25</td><td>1000 db</td><td>8,90 Ft</td></tr>"
                + "<tr><td>FN-35</td><td><a href=\"/p/35\">Gipszkarton csavar</a></td>"
                + "<td>3,5</td><td>35</td><td>500 db</td><td>9,90 Ft</td></tr>"
                + "</table>";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.termekLista(html, "https://bolt.hu/"), "Gipszkarton csavar 3,5x25", "FN");
        assertEquals("https://bolt.hu/p/25", valasztas.talalat.url);
        assertEquals(8.90, valasztas.talalat.ar, 0.001);
        assertEquals("3,5", valasztas.talalat.atmero);
        assertEquals("25", valasztas.talalat.hossz);
        assertEquals("1000 db", valasztas.talalat.kiszereles);
        assertEquals(2, ArKereso.termekLista(html, "https://bolt.hu/").size());
    }

    @Test
    void egymásAlattiMezokbolIsKiolvassaASort() {
        String html = "<div>Cikkszám</div><div>Megnevezés</div><div>Átmérő</div><div>Hossz</div>"
                + "<div>Kiszerelés</div><div>Nettó egységár</div>"
                + "<div>WK-70</div><div>Önmetsző csavar</div><div>4,2</div><div>70</div>"
                + "<div>200 db</div><div>15,50 Ft</div>";
        ArKereso.Talalat talalat = ArKereso.legjobbTermek(html, "https://bolt.hu/", "Önmetsző csavar 4,2x70");
        assertEquals(15.50, talalat.ar, 0.001);
        assertEquals("WK-70", talalat.sku);
        assertEquals("4,2", talalat.atmero);
        assertEquals("70", talalat.hossz);
    }

    @Test
    void kovetkezoListaoldal() {
        String html = "<link rel=\"next\" href=\"/csavar?page=2\">";
        assertEquals("https://bolt.hu/csavar?page=2",
                ArKereso.kovetkezoOldal(html, "https://bolt.hu/csavar"));
    }
}
