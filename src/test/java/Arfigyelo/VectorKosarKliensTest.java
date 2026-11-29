package Arfigyelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Arfigyelo.ArfigyeloTarolo.Webshop;
import java.util.List;
import org.junit.jupiter.api.Test;

public class VectorKosarKliensTest {

    @Test
    void balobauTamogatottNevVagyHostAlapjan() {
        Webshop a = new Webshop();
        a.nev = "BaloBau";
        a.alapUrl = "https://example.com/";
        assertTrue(VectorKosarKliens.tamogatott(a));

        Webshop b = new Webshop();
        b.nev = "Más bolt";
        b.alapUrl = "https://shop.balobau.hu/";
        assertTrue(VectorKosarKliens.tamogatott(b));

        Webshop c = new Webshop();
        c.nev = "Koelner";
        c.alapUrl = "https://webshop.koelner.hu/";
        assertTrue(VectorKosarKliens.tamogatott(c));

        Webshop d = new Webshop();
        d.nev = "Más bolt";
        d.alapUrl = "https://example.com/";
        assertFalse(VectorKosarKliens.tamogatott(d));
    }

    @Test
    void visimpexEsShopKosarTamogatott() {
        Webshop v = new Webshop();
        v.nev = "Visimpex";
        v.alapUrl = "https://visimpex.hu/";
        assertTrue(VisimpexKosarKliens.tamogatott(v));
        assertTrue(ShopKosarKliens.tamogatott(v));
        assertEquals("Visimpex", ShopKosarKliens.boltTipus(v));

        Webshop k = new Webshop();
        k.nev = "Koelner";
        k.alapUrl = "https://webshop.koelner.hu/";
        assertEquals("Koelner", ShopKosarKliens.boltTipus(k));
    }

    @Test
    void visimpexTeddKosarbaValasz() {
        VectorKosarKliens.MuveletEredmeny ok = VisimpexKosarKliens.parseMuvelet(
                "{\"data\":{\"Success\":true,\"Messages\":[{\"Message\":\"OK\"}]}}", "alap");
        assertTrue(ok.ok);
        assertEquals("OK", ok.uzenet);

        VectorKosarKliens.MuveletEredmeny hiba = VisimpexKosarKliens.parseMuvelet(
                "{\"data\":{\"Success\":false,\"Messages\":[{\"Message\":\"Nincs\"}]}}", "alap");
        assertFalse(hiba.ok);
        assertEquals("Nincs", hiba.uzenet);
    }

    @Test
    void kosarHtmlDeleteitemSorok() {
        String html = """
                <div class="cart-products">
                <a class="deleteitem" rid="55421" cikkszam="111-12VP300" keszletkod="" netto="123,50" mennyiseg="2">x</a>
                <a class="btn deleteitem clear" rid="" cikkszam="" mennyiseg="0">clear</a>
                <a class='deleteitem' rid='9' cikkszam='ABC' keszletkod='K1' netto='10' mennyiseg='1.5'>x</a>
                </div>
                """;
        List<VectorKosarKliens.KosarTetel> lista = VectorKosarKliens.parseKosarHtml(html);
        assertEquals(2, lista.size());
        assertEquals("55421", lista.get(0).id);
        assertEquals("111-12VP300", lista.get(0).cikkszam);
        assertEquals(2.0, lista.get(0).mennyiseg, 0.001);
        assertEquals(123.5, lista.get(0).netto, 0.001);
        assertEquals("9", lista.get(1).id);
        assertEquals("ABC", lista.get(1).cikkszam);
        assertEquals("K1", lista.get(1).keszletkod);
    }

    @Test
    void egyezoTetelekIdVagyCikkszamAlapjan() {
        VectorKosarKliens.KosarTetel a = new VectorKosarKliens.KosarTetel();
        a.id = "10";
        a.cikkszam = "AAA";
        VectorKosarKliens.KosarTetel b = new VectorKosarKliens.KosarTetel();
        b.id = "20";
        b.cikkszam = "BBB";
        List<VectorKosarKliens.KosarTetel> lista = List.of(a, b);
        assertEquals(1, VectorKosarKliens.egyezoTetelek(lista, "10", null).size());
        assertEquals(1, VectorKosarKliens.egyezoTetelek(lista, null, "BBB").size());
        assertEquals(0, VectorKosarKliens.egyezoTetelek(lista, "99", "ZZZ").size());
    }

    @Test
    void addToCartSikerEsHibaJson() {
        VectorKosarKliens.MuveletEredmeny ok = VectorKosarKliens.vectorValasz(
                "{\"Success\":true,\"Data\":{\"MESSAGE\":\"Rendben\"}}", "alap");
        assertTrue(ok.ok);
        assertEquals("Rendben", ok.uzenet);

        VectorKosarKliens.MuveletEredmeny hiba = VectorKosarKliens.vectorValasz(
                "{\"Success\":false,\"Data\":{\"MESSAGE\":\"Nincs készlet\"}}", "alap");
        assertFalse(hiba.ok);
        assertEquals("Nincs készlet", hiba.uzenet);
    }

    @Test
    void csomagMennyisegCsakVisimpex() {
        Webshop v = new Webshop();
        v.nev = "Visimpex";
        v.alapUrl = "https://visimpex.hu/";
        assertTrue(ShopKosarKliens.csomagMennyiseg(v));
        assertEquals(1.0, ShopKosarKliens.kosarMennyiseg(v, 1000, 1000.0), 0.001);

        Webshop k = new Webshop();
        k.nev = "Koelner";
        k.alapUrl = "https://webshop.koelner.hu/";
        assertFalse(ShopKosarKliens.csomagMennyiseg(k));
        assertEquals(1000.0, ShopKosarKliens.kosarMennyiseg(k, 1000, 1000.0), 0.001);

        Webshop b = new Webshop();
        b.nev = "BaloBau";
        b.alapUrl = "https://shop.balobau.hu/";
        assertFalse(ShopKosarKliens.csomagMennyiseg(b));
        assertEquals(1000.0, ShopKosarKliens.kosarMennyiseg(b, 1000, 1000.0), 0.001);
    }

    @Test
    void egyezoTetelekVisimpexCsaladfejAbs() {
        VectorKosarKliens.KosarTetel t = new VectorKosarKliens.KosarTetel();
        t.id = "4622";
        t.cikkszam = "001-003-001-001";
        assertEquals(1, VectorKosarKliens.egyezoTetelek(List.of(t), "-4622", null).size());
        assertEquals(1, VectorKosarKliens.egyezoTetelek(List.of(t), "4622", null).size());
    }

    @Test
    void visimpexGetKosarParse() throws Exception {
        String json = """
                {"data":{"Rows":[
                  {"CIKKID":8243,"CIKKSZAM":"001-003","MENNY":1,"TSZAM":55,"CIKKNEV":"csavar"},
                  {"Fej":{"CIKKID":9},"InsideRows":[{"CikkID":10,"cikkszam":"ABC","Menny":2,"KosarTszam":7}]}
                ]}}
                """;
        List<VectorKosarKliens.KosarTetel> lista = VisimpexKosarKliens.parseGetKosar(json);
        assertEquals(3, lista.size());
        assertEquals("8243", lista.get(0).id);
        assertEquals("55", lista.get(0).kosarTszam);
        assertEquals("10", lista.get(1).id);
        assertEquals("7", lista.get(1).kosarTszam);
    }

    @Test
    void visimpexGetKosarPozitivCikkId() throws Exception {
        String json = """
                {"data":{"Rows":[{"Tipus":0,"InsideRows":[
                  {"CIKKID":-343835,"POZITIV_CIKKID":4624,"CIKKSZAM":"001-003-001-003","MENNY":1,"TSZAM":2}
                ],"Fej":null}]}}
                """;
        List<VectorKosarKliens.KosarTetel> lista = VisimpexKosarKliens.parseGetKosar(json);
        assertEquals(1, lista.size());
        assertEquals("4624", lista.get(0).id);
        assertEquals("001-003-001-003", lista.get(0).cikkszam);
        assertEquals("2", lista.get(0).kosarTszam);
        assertTrue(VisimpexKosarKliens.visimpexValodiCikkszam("001-003-001-003"));
        assertFalse(VisimpexKosarKliens.visimpexValodiCikkszam("gk_fem_ph_pho"));
        assertFalse(VisimpexKosarKliens.visimpexValodiCikkszam("abc"));
    }

    @Test
    void visimpexGetKosarNegativOldalIdNemAbszolut() throws Exception {
        String json = """
                {"data":{"Rows":[{"Tipus":0,"InsideRows":[
                  {"CIKKID":-343835,"CIKKSZAM":"001-003-001-003","MENNY":1,"TSZAM":2}
                ],"Fej":null}]}}
                """;
        List<VectorKosarKliens.KosarTetel> lista = VisimpexKosarKliens.parseGetKosar(json);
        assertEquals(1, lista.size());
        // POZITIV nélkül ne legyen 343835 — csak cikkszám alapján egyezhet.
        assertTrue(lista.get(0).id == null || !"343835".equals(lista.get(0).id));
        assertEquals("001-003-001-003", lista.get(0).cikkszam);
    }

    @Test
    void visimpexSummaNettoText() {
        assertEquals(2780.38, VisimpexKosarKliens.parseSummaNetto(
                "{\"nettoTextDnemNelkul\":\"2 780,38\",\"Tetelszam\":\"1\"}"), 0.01);
        assertEquals(2050.0, VisimpexKosarKliens.parseSummaNetto(
                "{\"nettoTextDnemNelkul\":\"&nbsp;2&nbsp;050\",\"Tetelszam\":\"1\"}"), 0.01);
        assertEquals(0.0, VisimpexKosarKliens.parseSummaNetto(
                "{\"nettoTextDnemNelkul\":\"0&nbsp;Ft\",\"Tetelszam\":\"0\"}"), 0.001);
    }
}
