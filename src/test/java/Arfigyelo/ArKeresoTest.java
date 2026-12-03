package Arfigyelo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void ketKulonTermekNemEgyertelmu() {
        String html = "<div><a href=\"/p/csavar\">Facsavar 4x40</a> 890 Ft</div>"
                + "<div><a href=\"/p/lap\">Gipszkarton lap 12,5 mm</a> 2 490 Ft</div>";
        assertNull(ArKereso.legjobbTermek(html, "https://bolt.hu/", "Gipszkarton lap 12,5 mm"));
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
        assertEquals("1000 db/doboz", valasztas.talalat.kiszereles);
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
    void gyujtoListaACikkszamotEsANettoAratAdja() {
        String html = "<div class=\"GyujtoListaData\" data-moduledata=\"{&quot;cid&quot;:&quot;12&quot;,"
                + "&quot;afakulcs&quot;:1.27,&quot;columnList&quot;:&quot;[]&quot;,&quot;jellemzoIDs&quot;:&quot;[3]&quot;,"
                + "&quot;columns&quot;:[{&quot;name&quot;:&quot;Átmérő&quot;,&quot;data&quot;:&quot;jellemzo.0&quot;},"
                + "{&quot;name&quot;:&quot;Hossz&quot;,&quot;data&quot;:&quot;jellemzo.1&quot;}]}\"></div>";
        ArKereso.Gyujto gyujto = ArKereso.gyujtoModul(html);
        assertEquals("12", gyujto.cid);
        assertEquals(Integer.valueOf(0), gyujto.atmeroIndex);
        assertEquals(Integer.valueOf(1), gyujto.hosszIndex);
        String json = "{\"Data\":{\"items\":["
                + "{\"megnevezes\":\"Gipszkarton csavar\",\"cikkszam\":\"FN-25\",\"kiszereles\":\"1000 db\",\"netto\":8.9,\"jellemzo\":[\"3,5\",\"25\"]},"
                + "{\"megnevezes\":\"Gipszkarton csavar\",\"cikkszam\":\"FN-35\",\"kiszereles\":\"500 db\",\"netto\":9.9,\"jellemzo\":[\"3,5\",\"35\"]}"
                + "]}}";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.gyujtoTetelek(json, gyujto, "https://webshop.koelner.hu/csavar"),
                "Gipszkarton csavar 3,5x25", "FN");
        assertEquals("FN-25", valasztas.talalat.sku);
        assertEquals(8.9, valasztas.talalat.ar, 0.001);
        assertEquals("3,5", valasztas.talalat.atmero);
        assertEquals("25", valasztas.talalat.hossz);
        assertEquals("1000 db/doboz", valasztas.talalat.kiszereles);
    }

    @Test
    void visimpexMerettablaEsEgyTermek() {
        String tabla = "<div class=\"variant-item\" title=\"Gipszkarton csavar\">"
                + "<span class=\"variant-no\">FN-25</span>"
                + "<span class=\"variant-size\">3,5 x 25</span>"
                + "<span class=\"variant-package\">1000 db</span>"
                + "<span class=\"variant-price\">8,90 Ft</span></div>"
                + "<div class=\"variant-item\" title=\"Gipszkarton csavar\">"
                + "<span class=\"variant-no\">FN-35</span>"
                + "<span class=\"variant-size\">3,5 x 35</span>"
                + "<span class=\"variant-price\">9,90 Ft</span></div>";
        ArKereso.Valasztas valasztas = ArKereso.azonositas(
                ArKereso.termekLista(tabla, "https://visimpex.hu/csavar"), "Gipszkarton csavar 3,5x25", "FN");
        assertEquals(8.90, valasztas.talalat.ar, 0.001);
        assertEquals("FN-25", valasztas.talalat.sku);
        assertEquals("1000 db", valasztas.talalat.kiszereles);
        assertEquals(1000, ArKereso.kiszerelesDb(valasztas.talalat.kiszereles));

        // Belépett Visimpex: a -netto mező kötőjel, a dobozár a plain variant-price-ban van.
        String belepett = "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x25 (EU)\" id=\"4645\">"
                + "<span class=\"variant-no\">001-003-001-024</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz</div>"
                + "<div class=\"variant-price -netto\">-</div>"
                + "<div class=\"variant-price\">1&nbsp;971,79&nbsp;Ft</div></tr>";
        ArKereso.Talalat sor = ArKereso.termekLista(belepett, "https://visimpex.hu/csavar").get(0);
        assertEquals("001-003-001-024", sor.sku);
        assertEquals("4645", sor.belsoId);
        assertEquals(1.9718, sor.ar, 0.0001);
        assertEquals("1 971,79 Ft", ArKereso.visimpexVariantArSzoveg(belepett).replace('\u00a0', ' '));
        assertEquals(1.9718, ArKereso.visimpexEgysegar("1 971,79 Ft", "1000 db/doboz"), 0.0001);

        String egy = "<div class=\"p-item -details\"><h1>CD keresztösszekötő HOR K2x60mm</h1>"
                + "<div>Cikkszám: <span></span></div>"
                + "<div class=\"pd-package-data\">100 db/doboz</div>"
                + "<div class=\"price -normal\">4 553,33 Ft</div>"
                + "<div class=\"price -netto\">45,5333 Ft /db</div></div>"
                + "<script type=\"application/ld+json\">{\"sku\":\"004-004-007-003\"}</script>";
        ArKereso.Talalat talalat = ArKereso.legjobbTermek(egy, "https://visimpex.hu/termek", "CD keresztösszekötő");
        assertEquals("004-004-007-003", talalat.sku);
        assertEquals(45.5333, talalat.ar, 0.001);
        assertEquals("100 db/doboz", talalat.kiszereles);
    }

    @Test
    void unasKartyaACikkszamotEsAzAratAdja() {
        String html = "<div class=\"product js-product\" data-sku=\"203030015\">"
                + "<a class=\"product__name-link product_link_normal\" href=\"https://elektrikstore.hu/mbcu\">MBCU kábel</a>"
                + "<span class=\"price-gross\">330</span>"
                + "<span class=\"price-quantity-unit\">fm</span></div>";
        ArKereso.Talalat talalat = ArKereso.legjobbTermek(html, "https://elektrikstore.hu/", "MBCU kábel");
        assertEquals("203030015", talalat.sku);
        assertEquals(330.0, talalat.ar, 0.001);
        assertEquals("bruttó / fm", talalat.kiszereles);
    }

    @Test
    void visimpexKeresesANettoPartneraratAdja() {
        String json = "{\"Rows\":["
                + "{\"CIKKNEV\":\"Gipszkarton cs. fémmenetű 3,5x25\",\"CIKKSZAM\":\"001-003-001-024\","
                + "\"URL\":\"/gipszkarton-csavar.html\",\"KEDVARNETTO\":\"1,97\",\"CIKKID\":\"8243\",\"ar_me\":\"db\"},"
                + "{\"CIKKNEV\":\"Gipszkarton cs. fémmenetű 3,5x35\",\"CIKKSZAM\":\"001-003-001-025\","
                + "\"URL\":\"/gipszkarton-csavar-35.html\",\"LISTAARNETTO\":\"2,10\"}"
                + "]}";
        List<ArKereso.Talalat> talalatok = ArKereso.visimpexKereses(json, "https://visimpex.hu/");
        assertEquals(2, talalatok.size());
        assertEquals(1.97, talalatok.get(0).ar, 0.001);
        assertEquals("001-003-001-024", talalatok.get(0).sku);
        assertEquals("8243", talalatok.get(0).belsoId);

        ArKereso.Talalat htmlSor = new ArKereso.Talalat("Gipszkarton csavar", "https://visimpex.hu/csavar",
                "001-003-001-024", "3,5", "25", "1000 db/doboz", null, null, 0);
        List<ArKereso.Talalat> kiegeszitett = ArKereso.visimpexArakkal(List.of(htmlSor), talalatok);
        assertEquals(1.97, kiegeszitett.get(0).ar, 0.001);
        assertEquals("1000 db/doboz", kiegeszitett.get(0).kiszereles);

        ArKereso.Talalat arNelkul = new ArKereso.Talalat("Csak név a HTML-ből", "https://visimpex.hu/x",
                null, null, null, null, null, null, 0);
        List<ArKereso.Talalat> keresobol = ArKereso.visimpexArakkal(List.of(arNelkul), talalatok);
        assertEquals(1.97, keresobol.get(0).ar, 0.001);
        assertEquals("001-003-001-024", keresobol.get(0).sku);
    }

    @Test
    void visimpexKeresesCsaladfejbolPozitivValtozatotAd() {
        String json = "{\"Rows\":[{"
                + "\"CIKKID\":-4622,\"CIKKNEV\":\"Gipszkarton csavar család\",\"CIKKSZAM\":\"gk_fem\","
                + "\"KOSARBARAKHATO\":false,\"URL\":\"/csalad.html\","
                + "\"KosarbaAdatok\":{\"CIKKID\":4622,\"Table\":["
                + "{\"CIKKID\":4622,\"CIKKNEV\":\"Gipszkarton cs. 3,5x25\",\"CIKKSZAM\":\"001-003-001-001\","
                + "\"KEDVARNETTO\":\"2,78\",\"ME\":\"doboz\"}"
                + "]}}]}";
        List<ArKereso.Talalat> talalatok = ArKereso.visimpexKereses(json, "https://visimpex.hu/");
        assertEquals(1, talalatok.size());
        assertEquals("4622", talalatok.get(0).belsoId);
        assertEquals("001-003-001-001", talalatok.get(0).sku);
        assertEquals(2.78, talalatok.get(0).ar, 0.001);
        assertEquals("4622", ArKereso.pozitivCikkIdSzoveg("-4622"));
        assertEquals("4622", ArKereso.pozitivCikkIdSzoveg("4622"));
        assertNull(ArKereso.pozitivCikkIdSzoveg("0"));
        // GetKosar oldal-CIKKID — ne legyen abs(−343835)=343835.
        assertNull(ArKereso.pozitivCikkIdSzoveg("-343835"));
    }

    @Test
    void beirtCikkszamotABoltiCikkszamTartalmazza() {
        assertTrue(ArKereso.cikkszamBenneVan(
                "KO FS-3525 ....Gipszkarton csavar (fémhez) 3,5x25 mm", "01821", "KO FS"));
        assertTrue(ArKereso.cikkszamBenneVan(
                "KO FS-3535 KOELNER ....Gipszkarton csavar", "01822", "KO FS"));
        assertTrue(ArKereso.cikkszamBenneVan(
                "KO FS-3535 KOELNER ....Gipszkarton csavar", "01822", "KO FS-3535"));
        assertFalse(ArKereso.cikkszamBenneVan(
                "KO FSC-3525 TÁR ....Gipszkarton csavar fémhez, tárazott", "01900", "KO FS"));
        assertFalse(ArKereso.cikkszamBenneVan("Gipszkarton csavar", "01821", "KO FS"));
        assertTrue(ArKereso.cikkszamBenneVan("Gipszkarton csavar", "KOFT-3525", "KO FT"));
        assertFalse(ArKereso.cikkszamBenneVan("KO FS-3535", "01821", "KO FS-3535 KOELNER"));
    }

    @Test
    void koelnerVegzodesKulonTermekEsABelsoAzonositoKoti() {
        ArKereso.Talalat rovid = new ArKereso.Talalat("Fémmenetes csavar 35 mm", "https://bolt.hu/a",
                "KO FS-3535", null, "35", "100 db", "11", 8.0, 0);
        ArKereso.Talalat teljes = new ArKereso.Talalat("Fémmenetes csavar 35 mm", "https://bolt.hu/b",
                "KO FS-3535 KOELNER", null, "35", "200 db", "99", 9.0, 0);
        ArKereso.Valasztas bizonytalan = ArKereso.azonositas(
                List.of(rovid, teljes), "35 mm-es fémmenetes csavar", "KO FS-3535");
        assertNull(bizonytalan.talalat);
        assertFalse(bizonytalan.egyertelmu);

        ArKereso.Valasztas pontos = ArKereso.azonositas(
                List.of(rovid, teljes), "35 mm-es fémmenetes csavar", "KO FS-3535 KOELNER");
        assertEquals("KO FS-3535 KOELNER", pontos.talalat.sku);
        assertEquals("200 db", pontos.talalat.kiszereles);

        ArKereso.Talalat kotott = ArKereso.kotes(List.of(rovid, teljes), "99", null);
        assertEquals("KO FS-3535 KOELNER", kotott.sku);
        assertEquals("99", kotott.belsoId);
        assertEquals("KO FS-3535", ArKereso.kotes(List.of(rovid, teljes), null, "KO FS-3535").sku);
        assertNull(ArKereso.kotes(List.of(teljes), "11", null));
    }

    @Test
    void kovetkezoListaoldal() {
        String html = "<link rel=\"next\" href=\"/csavar?page=2\">";
        assertEquals("https://bolt.hu/csavar?page=2",
                ArKereso.kovetkezoOldal(html, "https://bolt.hu/csavar"));
    }

    @Test
    void kartonDbFelismeriAzEzerEsDbFormakat() {
        assertEquals(12000, ArKereso.kartonDb("12e db./karton"));
        assertEquals(12000, ArKereso.kartonDb("12e db/karton"));
        assertEquals(12000, ArKereso.kartonDb("12e./karton"));
        assertEquals(8000, ArKereso.kartonDb("8e/karton"));
        assertEquals(6000, ArKereso.kartonDb("6e /karton"));
        assertEquals(12000, ArKereso.kartonDb("12.000 db/kart"));
        assertEquals(9000, ArKereso.kartonDb("9000 db/kart"));
        assertEquals(12000, ArKereso.kartonDb(
                "KO FT-3535 KOELNER ....Gipszkarton csavar (fához) 3.5x35 mm (1000 db/dob. 12e db./karton)"));
        assertEquals(20000, ArKereso.kartonDb("20 000 db/krt"));
        assertEquals(20000, ArKereso.kartonDb("Karton mennyiség: 20000 db / Karton"));
        assertNull(ArKereso.kartonDb("1000 db/doboz"));
    }

    @Test
    void kiszerelesKiegeszitVisimpexEsBalobauNevbol() {
        assertEquals(1000, ArKereso.kiszerelesDb("1000 db/dob."));
        assertEquals("1000 db/doboz 12e/karton", ArKereso.kiszerelesKiegeszit("db",
                "Gipszkarton cs. 3,5x35 (1000 db/dob. 12e db./karton)"));
        assertEquals("1000 db/doboz 20e/karton", ArKereso.kiszerelesKiegeszit(null,
                "Önmetsző csavar", "Karton mennyiség: 20000 db / Karton 1000 db/doboz"));
        assertEquals(12000, ArKereso.kartonDb(null, "db",
                "KO FT-3535 KOELNER ....Gipszkarton csavar (fához) 3.5x35 mm (1000 db/dob. 12e db./karton)"));
        List<ArKereso.Talalat> visi = ArKereso.visimpexKereses(
                "{\"Rows\":[{\"CIKKNEV\":\"Gipszkarton cs. 3,5x35 (1000 db/dob. 12e db./karton)\","
                        + "\"CIKKSZAM\":\"001-003-001-025\",\"URL\":\"/g.htm\",\"KEDVARNETTO\":\"2,10\","
                        + "\"CIKKID\":\"8250\",\"ME\":\"db\",\"DOBOZ\":\"1000\"}]}",
                "https://visimpex.hu/");
        assertEquals(1, visi.size());
        // A Visimpex strukturált sora csak dobozméretet tartalmaz, a név nem Csomagolás.
        assertEquals("1000 db/doboz", visi.get(0).kiszereles);
        assertNull(ArKereso.kartonDb(visi.get(0).kiszereles));
    }

    @Test
    void visimpexCsomagolasOszlopDobozPerKarton() {
        assertEquals(16000, ArKereso.kartonDb("1000 db/doboz 16 doboz/karton"));
        assertEquals(12000, ArKereso.kartonDb("1000 db/doboz", "12 doboz/karton"));
        assertEquals(8000, ArKereso.kartonDb("500 db/doboz 16 doboz/karton"));
        assertEquals("1000 db/doboz 16e/karton",
                ArKereso.kiszerelesKiegeszit("1000 db/doboz 16 doboz/karton"));
        assertEquals("1000 db/doboz 12e/karton",
                ArKereso.kiszerelesKiegeszit("1000 db/doboz", "12 doboz/karton"));

        String tabla = "<tr class=\"variant-item\" title=\"Gipszkarton cs. 3,5x25\" id=\"4622\">"
                + "<span class=\"variant-no\">001-003-001-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 16 doboz/karton</div>"
                + "<div class=\"variant-price -netto\">1,97 Ft</div></tr>";
        ArKereso.Talalat sor = ArKereso.termekLista(tabla, "https://visimpex.hu/csavar").get(0);
        assertEquals("001-003-001-001", sor.sku);
        assertEquals("4622", sor.belsoId);
        assertEquals("1000 db/doboz 16 doboz/karton", sor.kiszereles);
        assertEquals(16000, ArKereso.kartonDb(sor.kiszereles));
    }

    @Test
    void visimpexArakkalPotoljaAHianyzoCikkszamotBelsoIdAlapjan() {
        ArKereso.Talalat htmlSor = new ArKereso.Talalat(
                "Gipszkarton cs. 3,5x25", "https://visimpex.hu/csavar", null,
                "3,5", "25", "1000 db/doboz", "4622", null, 0);
        List<ArKereso.Talalat> kereses = ArKereso.visimpexKereses(
                "{\"Rows\":[{\"CIKKNEV\":\"Gipszkarton cs. 3,5x25\",\"CIKKSZAM\":\"001-003-001-001\","
                        + "\"URL\":\"/g.htm\",\"KEDVARNETTO\":\"1,97\",\"CIKKID\":\"4622\","
                        + "\"MESTRING\":\"1000 db/doboz\",\"GYUJTOMESTRING\":\"16 doboz/karton\"}]}",
                "https://visimpex.hu/");
        assertEquals("001-003-001-001", kereses.get(0).sku);
        assertEquals("1000 db/doboz 16e/karton", kereses.get(0).kiszereles);
        List<ArKereso.Talalat> kiegeszitett = ArKereso.visimpexArakkal(List.of(htmlSor), kereses);
        assertEquals(1, kiegeszitett.size());
        assertEquals("001-003-001-001", kiegeszitett.get(0).sku);
        assertEquals("4622", kiegeszitett.get(0).belsoId);
        assertEquals(1.97, kiegeszitett.get(0).ar, 0.001);
        assertEquals("1000 db/doboz 16e/karton", kiegeszitett.get(0).kiszereles);
    }

    @Test
    void visimpexMeDbNemNyeliElAMestringKartont() {
        // Gyakori API: ME=„db” + MESTRING + GYUJTOMESTRING — korábban a ME=db miatt null lett.
        List<ArKereso.Talalat> talalatok = ArKereso.visimpexKereses(
                "{\"Rows\":[{\"CIKKNEV\":\"Gipszkarton cs. 3,5x25\",\"CIKKSZAM\":\"001-003-001-001\","
                        + "\"URL\":\"/g.htm\",\"KEDVARNETTO\":\"1,97\",\"CIKKID\":\"4622\","
                        + "\"ME\":\"db\",\"MESTRING\":\"1000 db/doboz\","
                        + "\"GYUJTOMESTRING\":\"16 doboz/karton\"}]}",
                "https://visimpex.hu/");
        assertEquals(1, talalatok.size());
        assertEquals("1000 db/doboz 16e/karton", talalatok.get(0).kiszereles);
        assertEquals(16000, ArKereso.kartonDb(talalatok.get(0).kiszereles));

        List<ArKereso.Talalat> arMe = ArKereso.visimpexKereses(
                "{\"Rows\":[{\"CIKKNEV\":\"Gipszkarton cs. 3,5x35\",\"CIKKSZAM\":\"001-003-001-025\","
                        + "\"URL\":\"/g.htm\",\"KEDVARNETTO\":\"2,10\",\"CIKKID\":\"8250\","
                        + "\"ar_me\":\"db\",\"MESTRING\":\"1000 db/doboz\","
                        + "\"GyujtoMeString\":\"12 doboz/karton\"}]}",
                "https://visimpex.hu/");
        assertEquals("1000 db/doboz 12e/karton", arMe.get(0).kiszereles);
        assertEquals(12000, ArKereso.kartonDb(arMe.get(0).kiszereles));
    }

    @Test
    void visimpexKartonFormakEsSiblingPackage() {
        assertEquals(16000, ArKereso.kartonDb("1000 db", "16 doboz/karton"));
        assertEquals(1000, ArKereso.kartonDb("1000 db/doboz 1 doboz/karton"));
        assertEquals(1000, ArKereso.kartonDb("500 db/doboz 2 dob./karton"));
        assertEquals(16000, ArKereso.kartonDb("1000\u00a0db/doboz 16\u00a0doboz/karton"));
        assertEquals("1000 db/doboz 16e/karton",
                ArKereso.kiszerelesKiegeszit(null, "16 doboz/karton", "1000 db/doboz"));
        assertEquals("16 doboz/karton", ArKereso.kiszerelesKiegeszit(null, "16 doboz/karton"));
        assertEquals("1000 db/doboz 16e/karton",
                ArKereso.leggazdagabbKiszereles("1000 db/doboz", "1000 db/doboz 16e/karton"));
        assertEquals("1000 db/doboz 16e/karton",
                ArKereso.leggazdagabbKiszereles("1000 db/doboz 16e/karton", "1000 db/doboz"));

        // Vue: külön package-mestring / package-gyujtome classok.
        String vue = "<tr class=\"variant-item\" title=\"Gipszkarton cs. 3,5x25\" id=\"4622\">"
                + "<span class=\"variant-no\">001-003-001-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">"
                + "<div class=\"package-mestring\">1000 db/doboz</div>"
                + "<div class=\"package-gyujtome\">16 doboz/karton</div>"
                + "</div>"
                + "<div class=\"variant-price -netto\">1,97 Ft</div></tr>";
        ArKereso.Talalat vueSor = ArKereso.termekLista(vue, "https://visimpex.hu/csavar").get(0);
        assertEquals("1000 db/doboz 16 doboz/karton", vueSor.kiszereles);
        assertEquals(16000, ArKereso.kartonDb(vueSor.kiszereles));

        // Sibling variant-package sorok + hex/dec NBSP entitások.
        String sibling = "<tr class=\"variant-item\" title=\"Gipszkarton cs. 3,5x25\" id=\"4622\">"
                + "<span class=\"variant-no\">001-003-001-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000&#xA0;db/doboz</div>"
                + "<div class=\"variant-package\">16&#160;doboz/karton</div>"
                + "<div class=\"variant-price -netto\">1,97 Ft</div></tr>";
        ArKereso.Talalat siblingSor = ArKereso.termekLista(sibling, "https://visimpex.hu/csavar").get(0);
        assertEquals("1000 db/doboz 16 doboz/karton", siblingSor.kiszereles);
        assertEquals(16000, ArKereso.kartonDb(siblingSor.kiszereles));
    }

    @Test
    void visimpexArakkalAGazdagabbKartonosKiszerelestTartja() {
        ArKereso.Talalat htmlSor = new ArKereso.Talalat(
                "Gipszkarton cs. 3,5x25", "https://visimpex.hu/csavar",
                "001-003-001-001", "3,5", "25", "1000 db/doboz", "4622", 1.97, 0);
        List<ArKereso.Talalat> kereses = ArKereso.visimpexKereses(
                "{\"Rows\":[{\"CIKKNEV\":\"Gipszkarton cs. 3,5x25\",\"CIKKSZAM\":\"001-003-001-001\","
                        + "\"URL\":\"/g.htm\",\"CIKKID\":\"4622\",\"ME\":\"db\","
                        + "\"MESTRING\":\"1000 db/doboz\",\"GYUJTOMESTRING\":\"16 doboz/karton\"}]}",
                "https://visimpex.hu/");
        // Keresőben nincs ár — a HTML ára megmarad, a karton mégis bejön.
        assertNull(kereses.get(0).ar);
        assertEquals("1000 db/doboz 16e/karton", kereses.get(0).kiszereles);
        List<ArKereso.Talalat> kiegeszitett = ArKereso.visimpexArakkal(List.of(htmlSor), kereses);
        assertEquals(1.97, kiegeszitett.get(0).ar, 0.001);
        assertEquals("1000 db/doboz 16e/karton", kiegeszitett.get(0).kiszereles);
        assertEquals(16000, ArKereso.kartonDb(kiegeszitett.get(0).kiszereles));
    }

    @Test
    void visimpexFamenetesCsomagolasOszlopValosHtml() {
        // Élő oldal: gipszkarton-csavar-famenettel-foszfatozott-p0343832 + kis kiszerelés p0344473.
        String tabla = ""
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x25\" id=\"4650\">"
                + "<span class=\"variant-no\">001-003-002-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 16 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x35\" id=\"4652\">"
                + "<span class=\"variant-no\">001-003-002-003</span>"
                + "<div class=\"variant-size\">3,5x35</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 12 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x25 250db\" id=\"4651\">"
                + "<span class=\"variant-no\">001-003-002-002</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">250 db/doboz <br /> 36 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Foszfátozott famenetű gipszkarton csavar PH 3,5x45 (200 db/doboz)\" id=\"16386\">"
                + "<span class=\"variant-no\">001-003-002-014</span>"
                + "<div class=\"variant-size\">3,5x45</div>"
                + "<div class=\"variant-package\">200 db/doboz <br /> 36 doboz/karton</div></tr>";
        List<ArKereso.Talalat> lista = ArKereso.termekLista(tabla, "https://visimpex.hu/fa");
        assertEquals(4, lista.size());
        assertEquals("1000 db/doboz 16 doboz/karton", lista.get(0).kiszereles);
        assertEquals(16000, ArKereso.kartonDb(lista.get(0).kiszereles));
        assertEquals("1000 db/doboz 12 doboz/karton", lista.get(1).kiszereles);
        assertEquals(12000, ArKereso.kartonDb(lista.get(1).kiszereles));
        assertEquals("250 db/doboz 36 doboz/karton", lista.get(2).kiszereles);
        assertEquals(9000, ArKereso.kartonDb(lista.get(2).kiszereles));
        assertEquals("200 db/doboz 36 doboz/karton", lista.get(3).kiszereles);
        assertEquals(7200, ArKereso.kartonDb(lista.get(3).kiszereles));
    }

    @Test
    void visimpexFemmenetesCsomagolasOszlopValosHtml() {
        // Élő oldal: gipszkarton-csavar-femmenetes-foszfatozott-p0343835 — vegyes kartonos / csak dobozos sorok.
        String tabla = ""
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x25 (EU)\" id=\"4645\">"
                + "<span class=\"variant-no\">001-003-001-024</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /></div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x25\" id=\"4622\">"
                + "<span class=\"variant-no\">001-003-001-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 16 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x35\" id=\"4624\">"
                + "<span class=\"variant-no\">001-003-001-003</span>"
                + "<div class=\"variant-size\">3,5x35</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 12 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x45\" id=\"4627\">"
                + "<span class=\"variant-no\">001-003-001-006</span>"
                + "<div class=\"variant-size\">3,5x45</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 16 doboz/karton</div></tr>";
        List<ArKereso.Talalat> lista = ArKereso.termekLista(tabla, "https://visimpex.hu/fem");
        assertEquals(4, lista.size());
        assertEquals("1000 db/doboz", lista.get(0).kiszereles);
        assertNull(ArKereso.kartonDb(lista.get(0).kiszereles));
        assertEquals("1000 db/doboz 16 doboz/karton", lista.get(1).kiszereles);
        assertEquals(16000, ArKereso.kartonDb(lista.get(1).kiszereles));
        assertEquals("1000 db/doboz 12 doboz/karton", lista.get(2).kiszereles);
        assertEquals(12000, ArKereso.kartonDb(lista.get(2).kiszereles));
        assertEquals("500 db/doboz 16 doboz/karton", lista.get(3).kiszereles);
        assertEquals(8000, ArKereso.kartonDb(lista.get(3).kiszereles));
    }

    @Test
    void visimpexFamenetesKepernyokepSoronkentiCsomagolas() {
        // Screenshot 2: minden famenetes sornak saját Csomagolás cellája — ne örököljön 8000-et.
        String tabla = ""
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x45\" id=\"4654\">"
                + "<span class=\"variant-no\">001-003-002-005</span>"
                + "<div class=\"variant-size\">3,5x45</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 16 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x55\" id=\"4656\">"
                + "<span class=\"variant-no\">001-003-002-007</span>"
                + "<div class=\"variant-size\">3,5x55</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 12 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 4,2x65\" id=\"4657\">"
                + "<span class=\"variant-no\">001-003-002-008</span>"
                + "<div class=\"variant-size\">4,2x65</div>"
                + "<div class=\"variant-package\">250 db/doboz <br /></div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 4,2x75\" id=\"4658\">"
                + "<span class=\"variant-no\">001-003-002-009</span>"
                + "<div class=\"variant-size\">4,2x75</div>"
                + "<div class=\"variant-package\">250 db/doboz <br /> 12 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 4,2x90\" id=\"4659\">"
                + "<span class=\"variant-no\">001-003-002-010</span>"
                + "<div class=\"variant-size\">4,2x90</div>"
                + "<div class=\"variant-package\">200 db/doboz <br /> 12 doboz/karton</div></tr>";
        List<ArKereso.Talalat> lista = ArKereso.termekLista(tabla, "https://visimpex.hu/fa");
        assertEquals(5, lista.size());

        ArKereso.Talalat s005 = lista.stream().filter(t -> "001-003-002-005".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat s007 = lista.stream().filter(t -> "001-003-002-007".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat s008 = lista.stream().filter(t -> "001-003-002-008".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat s009 = lista.stream().filter(t -> "001-003-002-009".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat s010 = lista.stream().filter(t -> "001-003-002-010".equals(t.sku)).findFirst().orElseThrow();

        assertEquals("500 db/doboz 16 doboz/karton", s005.kiszereles);
        assertEquals(8000, ArKereso.kartonDb(s005.kiszereles));
        assertEquals("500 db/doboz 12 doboz/karton", s007.kiszereles);
        assertEquals(6000, ArKereso.kartonDb(s007.kiszereles));
        assertEquals("250 db/doboz", s008.kiszereles);
        assertNull(ArKereso.kartonDb(s008.kiszereles));
        assertEquals("250 db/doboz 12 doboz/karton", s009.kiszereles);
        assertEquals(3000, ArKereso.kartonDb(s009.kiszereles));
        assertEquals("200 db/doboz 12 doboz/karton", s010.kiszereles);
        assertEquals(2400, ArKereso.kartonDb(s010.kiszereles));
    }

    @Test
    void visimpexFemmenetes006KartonNyolcezerDarabNemDoboz() {
        // Screenshot 1: 001-003-001-006 → 500×16 = 8000 db/karton (darab, nem 16 doboz).
        String tabla = ""
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x25\" id=\"4622\">"
                + "<span class=\"variant-no\">001-003-001-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 16 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x45\" id=\"4627\">"
                + "<span class=\"variant-no\">001-003-001-006</span>"
                + "<div class=\"variant-size\">3,5x45</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 16 doboz/karton</div></tr>";
        List<ArKereso.Talalat> lista = ArKereso.termekLista(tabla, "https://visimpex.hu/fem");
        ArKereso.Talalat s006 = lista.stream().filter(t -> "001-003-001-006".equals(t.sku)).findFirst().orElseThrow();
        assertEquals("500 db/doboz 16 doboz/karton", s006.kiszereles);
        assertEquals(8000, ArKereso.kartonDb(s006.kiszereles));
        assertEquals(500, ArKereso.kiszerelesDb(s006.kiszereles));
        // Sibling 16000 ne kerüljön a 006-ra.
        assertEquals(16000, ArKereso.kartonDb(lista.get(0).kiszereles));
        assertFalse(Objects.equals(16000, ArKereso.kartonDb(s006.kiszereles)));
    }

    @Test
    void jovahagyasCsomagolasNemOrokolSajatNevbol() {
        // Saját névben lévő 8e/karton ne írja felül a sor Csomagolás celláját.
        String sor = "250 db/doboz";
        String sajat = "Gipszkarton famenetes 4,2x65 8e/karton";
        assertEquals("250 db/doboz", ArKereso.kiszerelesJovahagyashoz(sor, "Visimpex 4,2x65", sajat));
        assertNull(ArKereso.kartonDbCsomagolasElsodleges(sor, sajat));

        String sorKartonos = "500 db/doboz 12 doboz/karton";
        assertEquals("500 db/doboz 6e/karton",
                ArKereso.kiszerelesJovahagyashoz(sorKartonos, "x", "másik termék 8e/karton"));
        assertEquals(6000, ArKereso.kartonDbCsomagolasElsodleges(sorKartonos, "8e/karton"));
        assertEquals(8000, ArKereso.kartonDbCsomagolasElsodleges(
                "500 db/doboz 16 doboz/karton", "rossz név 16e/karton"));
    }

    @Test
    void visimpexCsomagolasOszlopNemCsereledApiMeDobozra() {
        // Valós CikkKereses: gyakran csak ME=„doboz”, MESTRING/GYUJTOMESTRING nélkül.
        // Ha a SKU nem egyezik (vagy egyezik), a HTML Csomagolás oszlop akkor is megmarad.
        String tabla = ""
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x25 250db\" id=\"4651\">"
                + "<span class=\"variant-no\">001-003-002-002</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">250 db/doboz <br /> 36 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x25\" id=\"4622\">"
                + "<span class=\"variant-no\">001-003-001-001</span>"
                + "<div class=\"variant-size\">3,5x25</div>"
                + "<div class=\"variant-package\">1000 db/doboz <br /> 16 doboz/karton</div></tr>";
        List<ArKereso.Talalat> html = ArKereso.termekLista(tabla, "https://visimpex.hu/csavar");
        List<ArKereso.Talalat> api = ArKereso.visimpexKereses(
                "{\"Rows\":[{\"CIKKNEV\":\"Gipszkarton\",\"CIKKSZAM\":\"gk_x\",\"CIKKID\":\"-1\","
                        + "\"KEDVARNETTO\":\"1,97\",\"ME\":\"doboz\",\"KosarbaAdatok\":{\"Table\":[{"
                        + "\"CIKKNEV\":\"Gipszkarton cs. fémmenetű PH PHO 3,5x25\",\"CIKKSZAM\":\"001-003-001-001\","
                        + "\"CIKKID\":\"4622\",\"ME\":\"doboz\",\"KEDVARNETTO\":\"1,97\"}]}}]}",
                "https://visimpex.hu/");
        assertEquals(1, api.size());
        assertNull(api.get(0).kiszereles);

        List<ArKereso.Talalat> merged = ArKereso.visimpexArakkal(html, api);
        assertEquals(2, merged.size());
        ArKereso.Talalat fa = merged.stream().filter(t -> "001-003-002-002".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat fem = merged.stream().filter(t -> "001-003-001-001".equals(t.sku)).findFirst().orElseThrow();
        assertEquals("250 db/doboz 36 doboz/karton", fa.kiszereles);
        assertEquals(9000, ArKereso.kartonDb(fa.kiszereles));
        assertNull(fa.ar);
        assertEquals("1000 db/doboz 16 doboz/karton", fem.kiszereles);
        assertEquals(16000, ArKereso.kartonDb(fem.kiszereles));
        assertEquals(1.97, fem.ar, 0.001);
    }

    @Test
    void visimpexCsomagolasHianyosUresKiszerelesnelIs() {
        // Korábbi bug: üres kiszerelésű áras CikkKereses sorokat „késznek” nézte a lekérés.
        ArKereso.Talalat aras = new ArKereso.Talalat(
                "Gipszkarton cs. fémmenetű PH PHO 3,5x45",
                "https://visimpex.hu/gipszkarton-csavar/gipszkarton-csavar-femmenetes-foszfatozott-p0343835.html",
                "001-003-001-006", "3,5", "45", null, "4627", 3.51, 0);
        assertTrue(ArKereso.visimpexCsomagolasHianyos(List.of(aras)));
        assertTrue(ArLekero.vanHianyzoVisimpexCsomagolas(List.of(aras)));

        ArKereso.Talalat teljes = new ArKereso.Talalat(
                aras.nev, aras.url, aras.sku, aras.atmero, aras.hossz,
                "500 db/doboz 8e/karton", aras.belsoId, aras.ar, 0);
        assertFalse(ArKereso.visimpexCsomagolasHianyos(List.of(teljes)));
    }

    @Test
    void visimpexCsomagolasFeltoltApiArraCsaladHtmlbol() {
        // Runtime: CikkKereses ad árat MESTRING nélkül → családoldal HTML tölti a Csomagolást SKU szerint.
        ArKereso.Talalat api006 = new ArKereso.Talalat(
                "Gipszkarton cs. fémmenetű PH PHO 3,5x45",
                "https://visimpex.hu/gipszkarton-csavar/gipszkarton-csavar-femmenetes-foszfatozott-p0343835.html",
                "001-003-001-006", "3,5", "45", null, "4627", 3.51, 0);
        ArKereso.Talalat api005 = new ArKereso.Talalat(
                "Gipszkarton cs. famenetű PH PHO 3,5x45",
                "https://visimpex.hu/fa",
                "001-003-002-005", "3,5", "45", null, "4654", 3.51, 0);

        String tabla = ""
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. fémmenetű PH PHO 3,5x45\" id=\"4627\">"
                + "<span class=\"variant-no\">001-003-001-006</span>"
                + "<div class=\"variant-size\">3,5x45</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 16 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x45\" id=\"4654\">"
                + "<span class=\"variant-no\">001-003-002-005</span>"
                + "<div class=\"variant-size\">3,5x45</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 16 doboz/karton</div></tr>"
                + "<tr class=\"variant-item\" title=\"Gipszkarton cs. famenetű PH PHO 3,5x55\" id=\"4656\">"
                + "<span class=\"variant-no\">001-003-002-007</span>"
                + "<div class=\"variant-size\">3,5x55</div>"
                + "<div class=\"variant-package\">500 db/doboz <br /> 12 doboz/karton</div></tr>";
        List<ArKereso.Talalat> html = ArKereso.termekLista(tabla, "https://visimpex.hu/csalad");
        List<ArKereso.Talalat> feltoltott = ArKereso.visimpexCsomagolasFeltolt(List.of(api006, api005), html);

        ArKereso.Talalat s006 = feltoltott.stream().filter(t -> "001-003-001-006".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat s005 = feltoltott.stream().filter(t -> "001-003-002-005".equals(t.sku)).findFirst().orElseThrow();
        ArKereso.Talalat s007 = feltoltott.stream().filter(t -> "001-003-002-007".equals(t.sku)).findFirst().orElseThrow();

        assertEquals(3.51, s006.ar, 0.001);
        assertEquals("500 db/doboz 16 doboz/karton", s006.kiszereles);
        assertEquals(8000, ArKereso.kartonDb(s006.kiszereles));
        assertEquals(3.51, s005.ar, 0.001);
        assertEquals("500 db/doboz 16 doboz/karton", s005.kiszereles);
        assertEquals(8000, ArKereso.kartonDb(s005.kiszereles));
        assertEquals("500 db/doboz 12 doboz/karton", s007.kiszereles);
        assertEquals(6000, ArKereso.kartonDb(s007.kiszereles));
        assertNull(s007.ar);
        assertFalse(ArKereso.visimpexCsomagolasHianyos(List.of(s006, s005, s007)));
    }

    @Test
    void visimpexCsaladCsomagolasaNemValtozate() {
        var lista = ArKereso.visimpexKereses("""
                {"Rows":[{"MESTRING":"1000 db/doboz","GYUJTOMESTRING":"16 doboz/karton",
                "Table":[{"CIKKSZAM":"001-003-001-006","CIKKID":4627,"MESTRING":"500 db/doboz"}]}]}
                """, "https://visimpex.hu/");
        assertEquals("500 db/doboz", lista.get(0).kiszereles);
        assertEquals("500 db/doboz 8e/karton", ArKereso.csomagolasOszlopElsodleges(
                "500 db/doboz 8e/karton", "1000 db/doboz 16e/karton"));
    }

    @Test
    void visimpexCsomagolasFelulirjaANevApiEsMentettKartonAdatait() {
        var api = ArKereso.visimpexKereses("""
                {"Rows":[{"CIKKSZAM":"001-003-001-006","CIKKNEV":"Csavar 12e/karton",
                "MESTRING":"500 db/doboz","DOBOZ":"1000","GYUJTOMESTRING":"24 doboz/karton",
                "KEDVARNETTO":"3,51"}]}
                """, "https://visimpex.hu/");
        assertEquals(12000, ArKereso.kartonDb(api.get(0).kiszereles));
        var mentett = new ArfigyeloTarolo.ArSor();
        mentett.kartonDb = 16000;
        mentett.boltNev = "Csavar 16e/karton";
        for (String cella : List.of("500 db/doboz × 16 doboz/karton", "500 db/doboz", "")) {
            String html = "<tr class='variant-item' title='Csavar 12e/karton'>"
                    + "<td class='variant-no'>001-003-001-006</td>"
                    + "<td class='variant-package'>" + cella + "</td></tr>";
            var sorok = ArKereso.visimpexCsomagolasFeltolt(api, ArKereso.termekLista(html, "https://visimpex.hu/"));
            var sor = ArKereso.kotes(sorok, null, "001-003-001-006");
            assertEquals(3.51, sor.ar, 0.001);
            Integer vart = cella.contains("×") ? 8000 : null;
            assertEquals(vart, ArKereso.kartonDb(sor.kiszereles));
            ArfigyeloAblak.visimpexCsomagolastAtvesz(mentett, sor.kiszereles);
            assertEquals(sor.kiszereles, mentett.kiszereles);
            assertEquals(vart, mentett.kartonDb);
        }
    }

    @Test
    void eloVisimpexFemHtml006Csomagolas() throws Exception {
        Path fajl = Path.of("src/test/resources/visimpex_fem_csomagolas.html");
        String html = Files.readString(fajl);
        List<ArKereso.Talalat> lista = ArKereso.termekLista(html,
                "https://visimpex.hu/gipszkarton-csavar/gipszkarton-csavar-femmenetes-foszfatozott-p0343835.html");
        ArKereso.Talalat s006 = lista.stream().filter(t -> "001-003-001-006".equals(t.sku)).findFirst().orElseThrow();
        assertEquals("500 db/doboz 16 doboz/karton", s006.kiszereles);
        assertEquals(8000, ArKereso.kartonDb(s006.kiszereles));
        assertEquals(500, ArKereso.kiszerelesDb(s006.kiszereles));
        assertEquals(10, lista.size());
        var s009 = ArKereso.kotes(lista, null, "001-003-001-009");
        assertNull(ArKereso.kartonDbCsomagolasElsodleges(s009.kiszereles, "8e/karton"));
    }
}
