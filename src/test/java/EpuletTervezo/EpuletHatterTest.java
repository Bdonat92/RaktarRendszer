package EpuletTervezo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletHatterTest {

    @Test
    void mmPerPixelAMaranyTizszerese() {
        assertEquals(0.5, EpuletHatter.mmPerPixel(0.05), 1e-12);
        assertEquals(0.0, EpuletHatter.mmPerPixel(0.0), 0.0);
        assertEquals(0.0, EpuletHatter.mmPerPixel(Double.NaN), 0.0);
    }

    @Test
    void hianyzoRajzNemDob() {
        assertEquals("{\"vanHatter\":false}", EpuletHatter.json(false, 0.0));
        assertEquals("{\"vanHatter\":false}", EpuletHatter.nincs().json());
        assertFalse(EpuletHatter.nincs().json().contains("mmPerPixel"));
    }

    @Test
    void vanHatterJsonAKalibraltSkalan() {
        String json = EpuletHatter.json(true, EpuletHatter.mmPerPixel(0.05));
        assertTrue(json.contains("\"vanHatter\":true"));
        assertTrue(json.contains("\"mmPerPixel\":0.5"));
        assertTrue(json.contains("\"contentType\":\"image/png\""));
        assertTrue(json.contains("\"kepUrl\":\"/api/hatter-kep\""));
    }
}
