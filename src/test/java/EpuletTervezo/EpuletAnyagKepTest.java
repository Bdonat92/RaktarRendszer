package EpuletTervezo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletAnyagKepTest {

    @Test
    void pngEsJpegFelismerheto() {
        byte[] png = new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        byte[] jpg = new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x00, 0x00, 0x00, 0x00, 0x00};
        byte[] webp = new byte[] {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};
        assertEquals("image/png", EpuletAnyagKep.mime(png));
        assertEquals("image/jpeg", EpuletAnyagKep.mime(jpg));
        assertEquals("image/webp", EpuletAnyagKep.mime(webp));
        assertNull(EpuletAnyagKep.mime(new byte[] {1, 2, 3, 4, 5, 6, 7, 8}));
        assertNull(EpuletAnyagKep.mime(null));
    }

    @Test
    void meretMillimeterben() {
        assertTrue(EpuletAnyagKep.meretJo(150));
        assertTrue(EpuletAnyagKep.meretJo(900));
        assertFalse(EpuletAnyagKep.meretJo(0));
        assertFalse(EpuletAnyagKep.meretJo(10_001));
    }

    @Test
    void mentesAdatbazisNelkulNemIr() {
        assertEquals("Nincs adatbázis-kapcsolat.", EpuletAnyagKep.ment(null, 8, 150, 900, new byte[] {
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
        }));
        assertTrue(EpuletAnyagKep.meretek(null).isEmpty());
        assertNull(EpuletAnyagKep.olvas(null, 8));
        assertNull(EpuletAnyagKep.olvas(null, -4626));
        assertNull(EpuletAnyagKep.olvas(null, 0));
    }
}
