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
}
