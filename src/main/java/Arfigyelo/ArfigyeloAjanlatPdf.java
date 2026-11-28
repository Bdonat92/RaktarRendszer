package Arfigyelo;

import MunkaKezeles.gipszarajanlat.GipszCegAdat;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.draw.LineSeparator;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Árajánlatkérő PDF a rendelés tételeiből — minta: Borota Kft fejléc + tábla
 * (Termék / Mennyiség / Nettó egységár / Megjegyzés).
 */
public final class ArfigyeloAjanlatPdf {

    private static final BaseColor VONAL = new BaseColor(139, 105, 70);
    private static final BaseColor FEJLEC_HATTER = new BaseColor(232, 220, 200);
    private static final BaseColor KERET = new BaseColor(160, 160, 160);

    private ArfigyeloAjanlatPdf() {
    }

    public static final class Tetel {
        public final String termekNev;
        public final String mennyisegSzoveg;
        public final String megjegyzes;

        public Tetel(String termekNev, String mennyisegSzoveg, String megjegyzes) {
            this.termekNev = termekNev == null ? "" : termekNev;
            this.mennyisegSzoveg = mennyisegSzoveg == null ? "" : mennyisegSzoveg;
            this.megjegyzes = megjegyzes == null ? "" : megjegyzes;
        }
    }

    public static void ir(File cel, List<Tetel> tetelek) throws Exception {
        if (cel == null) {
            throw new IllegalArgumentException("Nincs célfájl.");
        }
        if (tetelek == null || tetelek.isEmpty()) {
            throw new IllegalArgumentException("Nincs tétel az ajánlatkérőhöz.");
        }
        Betuk betu = Betuk.betolt();
        Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
        PdfWriter.getInstance(doc, new FileOutputStream(cel));
        doc.open();
        try {
            Paragraph ceg = new Paragraph(betu.t("Borota Kft"), betu.cegNev);
            ceg.setSpacingAfter(6f);
            doc.add(ceg);

            LineSeparator vonal = new LineSeparator(1.2f, 100f, VONAL, Element.ALIGN_LEFT, 0);
            doc.add(vonal);

            Paragraph cim = new Paragraph(betu.t("Árajánlatkérés"), betu.cim);
            cim.setSpacingBefore(14f);
            cim.setSpacingAfter(4f);
            doc.add(cim);

            String datum = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy. MM. dd.", Locale.ROOT));
            Paragraph datumP = new Paragraph(datum, betu.normal);
            datumP.setSpacingAfter(8f);
            doc.add(datumP);

            Paragraph megj = new Paragraph(
                    betu.t("Ez nem megrendelés. Kérjük a nettó egységárat és a szállítási feltételeket."),
                    betu.megjegyzes);
            megj.setSpacingAfter(16f);
            doc.add(megj);

            PdfPTable tabla = new PdfPTable(new float[]{4.2f, 2.2f, 1.8f, 2.2f});
            tabla.setWidthPercentage(100f);
            tabla.setHeaderRows(1);

            tabla.addCell(fejCella(betu.t("Termék"), betu.fejlec));
            tabla.addCell(fejCella(betu.t("Mennyiség"), betu.fejlec));
            tabla.addCell(fejCella(betu.t("Nettó egységár (Ft)"), betu.fejlec));
            tabla.addCell(fejCella(betu.t("Megjegyzés"), betu.fejlec));

            for (Tetel t : tetelek) {
                tabla.addCell(adatCella(betu.t(t.termekNev), betu.normal, Element.ALIGN_LEFT));
                tabla.addCell(adatCella(betu.t(t.mennyisegSzoveg), betu.normal, Element.ALIGN_LEFT));
                tabla.addCell(adatCella("", betu.normal, Element.ALIGN_CENTER));
                tabla.addCell(adatCella(betu.t(t.megjegyzes), betu.normal, Element.ALIGN_LEFT));
            }
            doc.add(tabla);

            Paragraph lablec = new Paragraph(
                    betu.t(GipszCegAdat.CIM + "  ·  " + GipszCegAdat.EMAIL + "  ·  " + GipszCegAdat.WEB),
                    betu.lablec);
            lablec.setSpacingBefore(28f);
            doc.add(lablec);
        } finally {
            doc.close();
        }
    }

    private static PdfPCell fejCella(String szoveg, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(szoveg, font));
        cell.setBackgroundColor(FEJLEC_HATTER);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(7f);
        cell.setBorderColor(KERET);
        cell.setBorderWidth(0.6f);
        return cell;
    }

    private static PdfPCell adatCella(String szoveg, Font font, int igazitas) {
        PdfPCell cell = new PdfPCell(new Phrase(szoveg, font));
        cell.setHorizontalAlignment(igazitas);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        cell.setPadding(7f);
        cell.setMinimumHeight(28f);
        cell.setBorderColor(KERET);
        cell.setBorderWidth(0.5f);
        return cell;
    }

    private static final class Betuk {
        final Font cegNev;
        final Font cim;
        final Font normal;
        final Font megjegyzes;
        final Font fejlec;
        final Font lablec;
        final boolean unicode;

        private Betuk(BaseFont normalBf, BaseFont vastagBf, boolean unicode) {
            this.unicode = unicode;
            this.cegNev = new Font(vastagBf, 16, Font.NORMAL, BaseColor.BLACK);
            this.cim = new Font(vastagBf, 14, Font.NORMAL, BaseColor.BLACK);
            this.normal = new Font(normalBf, 10, Font.NORMAL, BaseColor.BLACK);
            this.megjegyzes = new Font(normalBf, 10, Font.NORMAL, BaseColor.DARK_GRAY);
            this.fejlec = new Font(vastagBf, 10, Font.NORMAL, BaseColor.BLACK);
            this.lablec = new Font(normalBf, 8, Font.NORMAL, BaseColor.GRAY);
        }

        static Betuk betolt() throws DocumentException, java.io.IOException {
            String windir = System.getenv("WINDIR");
            if (windir == null || windir.isBlank()) {
                windir = "C:\\Windows";
            }
            File fonts = new File(windir, "Fonts");
            String[][] parok = {
                {"arial.ttf", "arialbd.ttf"},
                {"calibri.ttf", "calibrib.ttf"},
                {"segoeui.ttf", "segoeuib.ttf"}
            };
            for (String[] par : parok) {
                File normalF = new File(fonts, par[0]);
                File vastagF = new File(fonts, par[1]);
                if (!normalF.isFile()) {
                    continue;
                }
                try {
                    BaseFont normal = BaseFont.createFont(
                            normalF.getAbsolutePath().replace('\\', '/'),
                            BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                    BaseFont vastag = vastagF.isFile()
                            ? BaseFont.createFont(vastagF.getAbsolutePath().replace('\\', '/'),
                            BaseFont.IDENTITY_H, BaseFont.EMBEDDED)
                            : normal;
                    return new Betuk(normal, vastag, true);
                } catch (Exception ignored) {
                }
            }
            BaseFont normal = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            BaseFont vastag = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            return new Betuk(normal, vastag, false);
        }

        String t(String s) {
            if (s == null) {
                return "";
            }
            if (unicode) {
                return s;
            }
            return s.replace('ő', 'ö').replace('Ő', 'Ö')
                    .replace('ű', 'ü').replace('Ű', 'Ü');
        }
    }
}
