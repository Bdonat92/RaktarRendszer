package Arfigyelo;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArLekeroTest {

    @Test
    void itempropAr() {
        String html = "<span itemprop=\"price\" content=\"1299.50\">1 299 Ft</span>";
        assertEquals(1299.50, ArLekero.arKinyer(html), 0.001);
    }

    @Test
    void magyarForint() {
        assertEquals(12990.0, ArLekero.arKinyer("<div>Akciós ár: 12 990,00 Ft</div>"), 0.001);
        assertEquals(1299.0, ArLekero.szam("1.299"), 0.001);
    }

    @Test
    void nincsAr() {
        assertNull(ArLekero.arKinyer("<html><title>Üres</title></html>"));
    }

    @Test
    void ellenorzoJeloliACikkszamotEsAKivalasztottat() {
        ArKereso.Talalat jo = new ArKereso.Talalat("FN 3,5x25 gipszkarton csavar", "https://bolt.hu/a", "FN25", 890.0, 0);
        ArKereso.Talalat mas = new ArKereso.Talalat("Facsavar 4x40", "https://bolt.hu/b", null, 120.0, 0);
        List<ArLekero.TetelInfo> infok = ArLekero.tetelInfok(
                List.of(jo, mas), "Gipszkarton csavar 3,5x25", "FN 3,5x25", jo);
        assertEquals(2, infok.size());
        assertTrue(infok.get(0).cikkszamIllik);
        assertTrue(infok.get(0).kivalasztva);
        assertFalse(infok.get(1).cikkszamIllik);
    }

    @Test
    void azonosNevuValtozatokKozulCsakAPontosanParositottKartonKijelolt() {
        var a = new ArKereso.Talalat("Csavar", "/csalad", "001-A", null, null, "8e/karton", "42", 3.5, 0);
        var b = new ArKereso.Talalat("Csavar", "/csalad", "001-B", null, null, "12e/karton", "42", 3.5, 0);
        var sorok = ArLekero.tetelInfok(List.of(a, b), "Csavar", null, b);
        assertFalse(sorok.get(0).kivalasztva);
        assertTrue(sorok.get(1).kivalasztva);
        assertEquals(12000, ArKereso.kartonDb(sorok.get(1).kiszereles));
    }

    @Test
    void visimpexUresKiszerelesHianyosCsomagolasnakSzamit() {
        ArKereso.Talalat apiOnly = new ArKereso.Talalat(
                "Gipszkarton 3,5x45",
                "https://visimpex.hu/gipszkarton-csavar/gipszkarton-csavar-femmenetes-foszfatozott-p0343835.html",
                "001-003-001-006", 3.51, 0);
        assertTrue(ArLekero.vanHianyzoVisimpexCsomagolas(List.of(apiOnly)));
        assertTrue(ArKereso.visimpexCsomagolasHianyos(List.of(apiOnly)));
    }

    @Test
    void visimpexKartonGombEgyTeljesKartontAdDarabEsDobozModban() {
        var shop = new ArfigyeloTarolo.Webshop();
        shop.alapUrl = "https://visimpex.hu/";
        for (int[] sor : new int[][]{{500, 16}, {500, 12}, {250, 12}, {200, 12}, {1000, 16}}) {
            int doboz = sor[0], dobozok = sor[1], db = doboz * dobozok;
            // A helyi termék saját doboza és a Visimpex doboza eltérhet.
            for (double dbEgyseg : new double[]{1, doboz, 1000}) {
                double lepes = ArfigyeloAblak.kartonLepes(shop, db, dbEgyseg);
                assertEquals(db / dbEgyseg, lepes, 0.000001);
                assertEquals(dobozok, ShopKosarKliens.kosarMennyiseg(shop, lepes * dbEgyseg, (double) doboz), 0.000001);
            }
        }
    }

    @Test
    void visimpexKeziSkuCsereNemMentiAtARegiKiszerelest() {
        var regi = new ArfigyeloTarolo.ArSor();
        regi.boltCikkszam = "001-003-002-005";
        regi.kiszereles = "500 db/doboz 8e/karton";
        var uj = new ArfigyeloTarolo.ArSor();
        uj.boltCikkszam = "001-003-002-007";
        uj.kiszereles = regi.kiszereles;
        ArfigyeloAblak.visimpexKeziCsomagolas(uj, regi);
        assertNull(uj.kiszereles);
        assertNull(uj.kartonDb());
        uj.kiszereles = "500 db/doboz 12 doboz/karton";
        ArfigyeloAblak.visimpexKeziCsomagolas(uj, regi);
        assertEquals(6000, uj.kartonDb());
    }

    @Test
    void ellenorzesEsMentettSorMindigAzAktualisCsomagolastMutatja() {
        var sor = new ArfigyeloTarolo.ArSor();
        sor.boltNev = "Csavar 16e/karton";
        String[] csomagolasok = {"500 db/doboz 16 doboz/karton", "500 db/doboz 12 doboz/karton",
                "500 db/doboz · 12 doboz/karton (8e/karton)", "1 db/doboz 12 doboz/karton",
                "1 db/karton", "500 db/doboz", "doboz", null};
        Integer[] vart = {8000, 6000, 6000, 12, 1, null, null, null};
        for (int i = 0; i < csomagolasok.length; i++) {
            sor.kiszereles = csomagolasok[i];
            var tetel = new ArLekero.TetelInfo(sor.boltNev, "SKU", null, null, null, sor.kiszereles,
                    null, null, true, 1, true);
            Object[] cellak = ArfigyeloAblak.ellenorzesiSor(tetel);
            assertEquals(sor.kiszereles == null ? "—" : sor.kiszereles, cellak[2]);
            assertEquals(vart[i] == null ? "—" : vart[i].toString(), cellak[3]);
            assertEquals(vart[i], sor.kartonDb());
        }
    }
}
