package Arfigyelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
}
