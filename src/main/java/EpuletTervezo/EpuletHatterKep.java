package EpuletTervezo;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

/**
 * Feltöltött alaprajz PNG-re. A PDF-ből az első oldal készül, a React app
 * nem kap külön PDF-könyvtárat. A kész bájtokat a kapu tárolja.
 */
public final class EpuletHatterKep {

    public static final String CONTENT_TYPE = "image/png";
    static final int PDF_DPI = 110;

    private EpuletHatterKep() {
    }

    /**
     * PNG marad, JPG és a PDF első oldala PNG lesz. Olvashatatlan fájlnál null.
     */
    public static byte[] pngga(byte[] adat, String contentType) {
        if (adat == null || adat.length == 0) {
            return null;
        }
        try {
            if (png(adat, contentType)) {
                return adat;
            }
            if (pdf(adat, contentType)) {
                return pdfElsoOldal(adat);
            }
            return raszterPng(adat);
        } catch (RuntimeException | IOException ex) {
            return null;
        }
    }

    private static boolean png(byte[] adat, String contentType) {
        if (tartalmaz(contentType, "png")) {
            return true;
        }
        return adat.length >= 8
                && (adat[0] & 0xFF) == 0x89
                && adat[1] == 0x50
                && adat[2] == 0x4E
                && adat[3] == 0x47;
    }

    private static boolean pdf(byte[] adat, String contentType) {
        if (tartalmaz(contentType, "pdf")) {
            return true;
        }
        return adat.length >= 4 && adat[0] == '%' && adat[1] == 'P' && adat[2] == 'D' && adat[3] == 'F';
    }

    private static boolean tartalmaz(String contentType, String resz) {
        return contentType != null && contentType.toLowerCase(Locale.ROOT).contains(resz);
    }

    private static byte[] pdfElsoOldal(byte[] adat) throws IOException {
        try (PDDocument dokumentum = Loader.loadPDF(adat)) {
            if (dokumentum.getNumberOfPages() < 1) {
                return null;
            }
            BufferedImage kep = new PDFRenderer(dokumentum).renderImageWithDPI(0, PDF_DPI, ImageType.RGB);
            return pngBajtok(kep);
        }
    }

    private static byte[] raszterPng(byte[] adat) throws IOException {
        BufferedImage kep = ImageIO.read(new ByteArrayInputStream(adat));
        return pngBajtok(kep);
    }

    private static byte[] pngBajtok(BufferedImage kep) throws IOException {
        if (kep == null) {
            return null;
        }
        ByteArrayOutputStream ki = new ByteArrayOutputStream();
        if (!ImageIO.write(kep, "png", ki)) {
            return null;
        }
        byte[] png = ki.toByteArray();
        return png.length == 0 ? null : png;
    }
}
