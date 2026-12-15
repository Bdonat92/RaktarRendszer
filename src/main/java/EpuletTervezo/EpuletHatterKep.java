package EpuletTervezo;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

/**
 * Feltöltött alaprajz PNG-re. A PDF-ből az első oldal készül, a React app
 * nem kap külön PDF-könyvtárat. A kész előnézet bájtjait a kapu tárolja.
 * Megjelenítéskor, ha nincs vektorvonal, a bittérkép legfeljebb 300 DPI,
 * a tárolt előnézet a kisebb {@link #PDF_DPI} marad.
 */
public final class EpuletHatterKep {

    public static final String CONTENT_TYPE = "image/png";
    /** A tárolt előnézet. A megjelenített kép ettől élesebb lehet. */
    static final int PDF_DPI = 110;
    public static final int MEGJELENITETT_DPI_MAX = 300;
    /** Hosszú lapnál a megjelenítés eddig a képpontig megy, 300 DPI alatt. */
    static final int MEGJELENITETT_MAX_PX = 12000;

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

    /**
     * A {@code dpi} query. Hiányzó, nulla vagy nem szám: 0, a tárolt előnézet marad.
     * A pozitív érték legfeljebb {@link #MEGJELENITETT_DPI_MAX}.
     */
    public static int megjelenitettDpi(String query) {
        if (query == null || query.isBlank()) {
            return 0;
        }
        int kert = 0;
        boolean volt = false;
        for (String resz : query.split("&")) {
            int eq = resz.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            if (!"dpi".equals(resz.substring(0, eq))) {
                continue;
            }
            volt = true;
            try {
                kert = Integer.parseInt(resz.substring(eq + 1).trim());
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
        if (!volt || kert <= 0) {
            return 0;
        }
        return Math.min(MEGJELENITETT_DPI_MAX, kert);
    }

    /**
     * Az első oldal megjelenítő bittérképe. A kért DPI legfeljebb 300, a hosszú
     * oldal pedig {@link #MEGJELENITETT_MAX_PX} képpont. Hibás PDF-nél null, nem dob.
     * A tárolt előnézetet nem cseréli.
     */
    public static byte[] megjelenites(byte[] pdf, int dpi) {
        if (pdf == null || pdf.length == 0 || dpi <= 0) {
            return null;
        }
        int kert = Math.min(MEGJELENITETT_DPI_MAX, dpi);
        try (PDDocument dokumentum = Loader.loadPDF(pdf)) {
            if (dokumentum.getNumberOfPages() < 1) {
                return null;
            }
            PDPage oldal = dokumentum.getPage(0);
            PDRectangle box = oldal.getMediaBox();
            float szeles = box == null ? 0f : box.getWidth();
            float magas = box == null ? 0f : box.getHeight();
            int használt = oldalDpi(szeles, magas, kert);
            BufferedImage kep = new PDFRenderer(dokumentum).renderImageWithDPI(0, használt, ImageType.RGB);
            return pngBajtok(kep);
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    /** A laphoz tartozó megjelenítési DPI: a kérés, de legfeljebb 300 és a képpontplafon. */
    public static int oldalDpi(float szelesPont, float magasPont, int kert) {
        int dpi = Math.min(MEGJELENITETT_DPI_MAX, Math.max(1, kert));
        float hosszabb = Math.max(szelesPont, magasPont);
        if (!(hosszabb > 0f)) {
            return dpi;
        }
        double inch = hosszabb / 72.0;
        if (inch * dpi <= MEGJELENITETT_MAX_PX) {
            return dpi;
        }
        return Math.max(1, (int) Math.floor(MEGJELENITETT_MAX_PX / inch));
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
