package EpuletTervezo;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpuletHatterKepTest {

    @Test
    void pngValtozatlanulMarad() throws Exception {
        byte[] png = egyPixel("png");
        byte[] ki = EpuletHatterKep.pngga(png, "image/png");
        assertNotNull(ki);
        assertEquals(png.length, ki.length);
        assertTrue((ki[0] & 0xFF) == 0x89);
    }

    @Test
    void jpegPnggeAlakul() throws Exception {
        byte[] jpeg = egyPixel("jpg");
        byte[] ki = EpuletHatterKep.pngga(jpeg, "image/jpeg");
        assertNotNull(ki);
        assertTrue((ki[0] & 0xFF) == 0x89);
        BufferedImage kep = ImageIO.read(new ByteArrayInputStream(ki));
        assertNotNull(kep);
        assertEquals(1, kep.getWidth());
    }

    @Test
    void pdfElsoOldalaPng() throws Exception {
        byte[] pdf;
        try (PDDocument doc = new PDDocument()) {
            doc.addPage(new PDPage(PDRectangle.A4));
            ByteArrayOutputStream ki = new ByteArrayOutputStream();
            doc.save(ki);
            pdf = ki.toByteArray();
        }
        byte[] png = EpuletHatterKep.pngga(pdf, "application/pdf");
        assertNotNull(png);
        assertTrue((png[0] & 0xFF) == 0x89);
        BufferedImage kep = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(kep);
        assertTrue(kep.getWidth() > 10);
    }

    @Test
    void uresFajlNull() {
        assertEquals(null, EpuletHatterKep.pngga(new byte[0], "image/png"));
        assertEquals(null, EpuletHatterKep.pngga(null, "image/png"));
    }

    private static byte[] egyPixel(String formatum) throws Exception {
        BufferedImage kep = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        kep.setRGB(0, 0, 0x336699);
        ByteArrayOutputStream ki = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(kep, formatum, ki));
        return ki.toByteArray();
    }
}
