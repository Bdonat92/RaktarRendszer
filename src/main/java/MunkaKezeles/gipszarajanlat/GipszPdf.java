package MunkaKezeles.gipszarajanlat;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Gipszkarton árajánlat PDF: vevői oldal, majd műhelykalkuláció.
 * A számokat a kapott eredményből írja ki, nem számol újra.
 */
public final class GipszPdf {

    private static final BaseColor CIM_SZIN = new BaseColor(25, 48, 82);
    private static final BaseColor VONAL = new BaseColor(186, 194, 204);
    private static final BaseColor FEJLEC_HATTER = new BaseColor(226, 230, 234);
    private static final BaseColor HELYISEG_HATTER = new BaseColor(214, 228, 240);
    private static final BaseColor KISZALLAS_HATTER = new BaseColor(255, 243, 214);
    private static final BaseColor BRUTTO_HATTER = new BaseColor(214, 233, 214);

    private GipszPdf() {
    }

    public static void ment(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas, File file) throws Exception {
        if (file == null) {
            throw new IllegalArgumentException("Hiányzó célfájl.");
        }
        File szulo = file.getParentFile();
        if (szulo != null && !szulo.isDirectory() && !szulo.mkdirs()) {
            throw new IOException("A célmappa nem hozható létre: " + szulo.getAbsolutePath());
        }
        Adat adat = new Adat(eredmeny, beallitas);
        Document doc = new Document(PageSize.A4, 40f, 40f, 42f, 40f);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            doc.open();
            try {
                Betuk betuk = Betuk.betolt();
                String cim = ajanlat == null || ajanlat.nev == null || ajanlat.nev.isBlank() ? "Árajánlat" : ajanlat.nev.trim();
                doc.addTitle(cim);
                doc.addSubject("Gipszkarton árajánlat");
                vevoi(doc, betuk, ajanlat, adat);
                belso(doc, writer, betuk, ajanlat, adat);
            } finally {
                doc.close();
            }
        }
    }

    private static void vevoi(Document doc, Betuk betuk, GipszArajanlat ajanlat, Adat adat) throws DocumentException {
        Paragraph cim = new Paragraph(betuk.t("Árajánlat"), betuk.cim);
        cim.setAlignment(Element.ALIGN_CENTER);
        doc.add(cim);
        vonal(doc);

        PdfPTable info = new PdfPTable(new float[]{2.3f, 6.2f});
        info.setWidthPercentage(100);
        info.setSpacingBefore(4f);
        infoSor(info, betuk, "Ajánlat neve", ajanlat == null ? "" : ajanlat.nev);
        infoSor(info, betuk, "Megrendelő", ajanlat == null ? "" : ajanlat.megrendelo);
        infoSor(info, betuk, "Helyszín", ajanlat == null ? "" : ajanlat.helyszin);
        infoSor(info, betuk, "Dátum", datumSzoveg(ajanlat == null ? null : ajanlat.datum));
        int nap = ajanlat == null ? 0 : ajanlat.ervenyesNap;
        infoSor(info, betuk, "Érvényesség", ervenyesseg(ajanlat == null ? null : ajanlat.datum, nap));
        doc.add(info);

        PdfPTable tabla = new PdfPTable(new float[]{3.6f, 1.15f, 0.9f, 1.45f, 1.5f});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(12f);
        tabla.setHeaderRows(1);
        tabla.setSplitLate(false);
        tabla.addCell(fejlecCella(betuk, "Megnevezés", Element.ALIGN_LEFT));
        tabla.addCell(fejlecCella(betuk, "Mennyiség", Element.ALIGN_RIGHT));
        tabla.addCell(fejlecCella(betuk, "Egység", Element.ALIGN_CENTER));
        tabla.addCell(fejlecCella(betuk, "Egységár", Element.ALIGN_RIGHT));
        tabla.addCell(fejlecCella(betuk, "Összesen", Element.ALIGN_RIGHT));

        Map<String, List<GipszSorEredmeny>> csoportok = csoportosit(adat.sorok);
        for (Map.Entry<String, List<GipszSorEredmeny>> bejegyzes : csoportok.entrySet()) {
            if (helyisegFejlecKell(csoportok, bejegyzes.getKey())) {
                String felirat = bejegyzes.getKey().isEmpty() ? "—" : bejegyzes.getKey();
                tabla.addCell(cella(betuk, felirat, betuk.helyiseg, Element.ALIGN_LEFT, HELYISEG_HATTER, 5));
            }
            for (GipszSorEredmeny sor : bejegyzes.getValue()) {
                tabla.addCell(cella(betuk, sor.megnevezes, betuk.tabla, Element.ALIGN_LEFT, null, 1));
                tabla.addCell(cella(betuk, menny(sor.mennyiseg), betuk.tablaJobb, Element.ALIGN_RIGHT, null, 1));
                tabla.addCell(cella(betuk, sor.egyseg, betuk.tablaKozep, Element.ALIGN_CENTER, null, 1));
                tabla.addCell(cella(betuk, ft(sor.egysegar), betuk.tablaJobb, Element.ALIGN_RIGHT, null, 1));
                tabla.addCell(cella(betuk, ft(sor.osszesen), betuk.tablaVastagJobb, Element.ALIGN_RIGHT, null, 1));
            }
        }

        tabla.addCell(cella(betuk, "Kiszállás", betuk.tablaVastag, Element.ALIGN_LEFT, KISZALLAS_HATTER, 1));
        tabla.addCell(cella(betuk, adat.utazasKepletRovid, betuk.kis, Element.ALIGN_LEFT, KISZALLAS_HATTER, 3));
        tabla.addCell(cella(betuk, ft(adat.utazasDij), betuk.tablaVastagJobb, Element.ALIGN_RIGHT, KISZALLAS_HATTER, 1));
        doc.add(tabla);

        PdfPTable osszeg = new PdfPTable(new float[]{2.5f, 1.7f});
        osszeg.setWidthPercentage(48);
        osszeg.setHorizontalAlignment(Element.ALIGN_RIGHT);
        osszeg.setSpacingBefore(12f);
        osszegSor(osszeg, betuk, "Anyag nettó", ft(adat.anyagNetto), false);
        osszegSor(osszeg, betuk, "Munkadíj nettó", ft(adat.munkadijNetto), false);
        osszegSor(osszeg, betuk, "Kiszállás", ft(adat.utazasDij), false);
        osszegSor(osszeg, betuk, kedvezmenyCimke(ajanlat), ft(adat.kedvezmeny), false);
        osszegSor(osszeg, betuk, "Nettó", ft(adat.netto), true);
        osszegSor(osszeg, betuk, afaCimke(ajanlat), ft(adat.afa), true);
        osszegSor(osszeg, betuk, "Bruttó", ft(adat.brutto), true, true);
        doc.add(osszeg);

        String megjegyzes = megjegyzes(ajanlat);
        if (!megjegyzes.isBlank()) {
            Paragraph fej = new Paragraph(betuk.t("Megjegyzés"), betuk.alcim);
            fej.setSpacingBefore(14f);
            doc.add(fej);
            Paragraph szoveg = new Paragraph(betuk.t(megjegyzes), betuk.szoveg);
            szoveg.setSpacingBefore(3f);
            szoveg.setLeading(14f);
            doc.add(szoveg);
        }
    }

    private static void belso(Document doc, PdfWriter writer, Betuk betuk, GipszArajanlat ajanlat, Adat adat) throws DocumentException {
        if (writer.getVerticalPosition(false) < doc.top() - 48f) {
            doc.newPage();
        }
        Paragraph cim = new Paragraph(betuk.t("Belső kalkuláció"), betuk.cim);
        cim.setAlignment(Element.ALIGN_CENTER);
        doc.add(cim);
        vonal(doc);
        if (ajanlat != null && ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            Paragraph nev = new Paragraph(betuk.t(ajanlat.nev.trim()), betuk.alcim);
            nev.setAlignment(Element.ALIGN_CENTER);
            nev.setSpacingBefore(2f);
            doc.add(nev);
        }

        boolean voltTetel = false;
        for (GipszSorEredmeny sor : adat.sorok) {
            if (sor == null) {
                continue;
            }
            voltTetel = true;
            tetel(doc, betuk, sor);
        }
        if (!voltTetel) {
            Paragraph ures = new Paragraph(betuk.t("Nincs tétel."), betuk.szoveg);
            ures.setSpacingBefore(10f);
            doc.add(ures);
        }

        Paragraph kiszallas = new Paragraph(betuk.t("Kiszállás"), betuk.tetelCim);
        kiszallas.setSpacingBefore(14f);
        doc.add(kiszallas);
        if (!adat.utazasKeplet.isBlank()) {
            Paragraph keplet = new Paragraph(betuk.t(adat.utazasKeplet), betuk.keplet);
            keplet.setSpacingBefore(2f);
            keplet.setLeading(11f);
            doc.add(keplet);
        }
        Paragraph dij = new Paragraph(betuk.t(ft(adat.utazasDij)), betuk.tetelAr);
        dij.setSpacingBefore(2f);
        doc.add(dij);
    }

    private static void tetel(Document doc, Betuk betuk, GipszSorEredmeny sor) throws DocumentException {
        String hely = sor.helyiseg == null ? "" : sor.helyiseg.trim();
        String nev = sor.megnevezes == null ? "" : sor.megnevezes;
        String cimSzoveg = hely.isEmpty() ? nev : hely + " – " + nev;
        Paragraph cim = new Paragraph();
        cim.setSpacingBefore(11f);
        cim.add(new Chunk(betuk.t(cimSzoveg), betuk.tetelCim));
        cim.add(new Chunk(betuk.t("    " + ft(sor.osszesen)), betuk.tetelAr));
        doc.add(cim);

        String egyseg = sor.egyseg == null ? "" : sor.egyseg;
        Paragraph mennyiseg = new Paragraph(betuk.t(menny(sor.mennyiseg) + (egyseg.isEmpty() ? "" : " " + egyseg)), betuk.kis);
        mennyiseg.setSpacingBefore(1f);
        doc.add(mennyiseg);

        if (sor.keplet != null && !sor.keplet.isBlank()) {
            Paragraph keplet = new Paragraph(betuk.t(sor.keplet), betuk.keplet);
            keplet.setSpacingBefore(2f);
            keplet.setLeading(11f);
            doc.add(keplet);
        }
        anyagTabla(doc, betuk, sor);
    }

    private static void anyagTabla(Document doc, Betuk betuk, GipszSorEredmeny sor) throws DocumentException {
        if (sor.anyagSorok == null || sor.anyagSorok.isEmpty()) {
            return;
        }
        boolean van = false;
        for (GipszAnyagSor anyag : sor.anyagSorok) {
            if (anyag != null) {
                van = true;
                break;
            }
        }
        if (!van) {
            return;
        }
        PdfPTable tabla = new PdfPTable(new float[]{3.4f, 1.15f, 0.9f, 1.4f, 1.5f});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(4f);
        tabla.addCell(fejlecCella(betuk, "Anyag", Element.ALIGN_LEFT));
        tabla.addCell(fejlecCella(betuk, "Mennyiség", Element.ALIGN_RIGHT));
        tabla.addCell(fejlecCella(betuk, "Egység", Element.ALIGN_CENTER));
        tabla.addCell(fejlecCella(betuk, "Egységár", Element.ALIGN_RIGHT));
        tabla.addCell(fejlecCella(betuk, "Összesen", Element.ALIGN_RIGHT));
        for (GipszAnyagSor anyag : sor.anyagSorok) {
            if (anyag == null) {
                continue;
            }
            tabla.addCell(cella(betuk, anyag.nev, betuk.tabla, Element.ALIGN_LEFT, null, 1));
            tabla.addCell(cella(betuk, menny(anyag.mennyiseg), betuk.tablaJobb, Element.ALIGN_RIGHT, null, 1));
            tabla.addCell(cella(betuk, anyag.egyseg, betuk.tablaKozep, Element.ALIGN_CENTER, null, 1));
            tabla.addCell(cella(betuk, ft(anyag.egysegar), betuk.tablaJobb, Element.ALIGN_RIGHT, null, 1));
            tabla.addCell(cella(betuk, ft(anyag.osszesen), betuk.tablaJobb, Element.ALIGN_RIGHT, null, 1));
        }
        doc.add(tabla);
    }

    private static void vonal(Document doc) throws DocumentException {
        PdfPTable tabla = new PdfPTable(1);
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(2f);
        tabla.setSpacingAfter(2f);
        PdfPCell cella = new PdfPCell(new Phrase(""));
        cella.setBorder(Rectangle.BOTTOM);
        cella.setBorderWidthBottom(1.25f);
        cella.setBorderColor(CIM_SZIN);
        cella.setFixedHeight(5f);
        tabla.addCell(cella);
        doc.add(tabla);
    }

    private static void infoSor(PdfPTable tabla, Betuk betuk, String cimke, String ertek) {
        PdfPCell bal = cella(betuk, cimke, betuk.cimke, Element.ALIGN_LEFT, null, 1);
        bal.setBorder(Rectangle.NO_BORDER);
        bal.setPaddingTop(2f);
        bal.setPaddingBottom(2f);
        bal.setPaddingLeft(0f);
        PdfPCell jobb = cella(betuk, ertek, betuk.szoveg, Element.ALIGN_LEFT, null, 1);
        jobb.setBorder(Rectangle.NO_BORDER);
        jobb.setPaddingTop(2f);
        jobb.setPaddingBottom(2f);
        tabla.addCell(bal);
        tabla.addCell(jobb);
    }

    private static PdfPCell fejlecCella(Betuk betuk, String szoveg, int align) {
        return cella(betuk, szoveg, betuk.fejlec, align, FEJLEC_HATTER, 1);
    }

    private static void osszegSor(PdfPTable tabla, Betuk betuk, String cimke, String ertek, boolean vastag) {
        osszegSor(tabla, betuk, cimke, ertek, vastag, false);
    }

    private static void osszegSor(PdfPTable tabla, Betuk betuk, String cimke, String ertek, boolean vastag, boolean brutto) {
        Font cimkeFont = vastag ? betuk.osszegVastag : betuk.osszeg;
        Font ertekFont = vastag ? betuk.osszegVastagJobb : betuk.osszegJobb;
        BaseColor hatter = brutto ? BRUTTO_HATTER : null;
        PdfPCell bal = cella(betuk, cimke, cimkeFont, Element.ALIGN_LEFT, hatter, 1);
        PdfPCell jobb = cella(betuk, ertek, ertekFont, Element.ALIGN_RIGHT, hatter, 1);
        tabla.addCell(bal);
        tabla.addCell(jobb);
    }

    private static PdfPCell cella(Betuk betuk, String szoveg, Font font, int align, BaseColor hatter, int colspan) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg == null ? "" : szoveg), font));
        cella.setHorizontalAlignment(align);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setPadding(4f);
        cella.setPaddingLeft(5f);
        cella.setPaddingRight(5f);
        cella.setBorderColor(VONAL);
        cella.setMinimumHeight(16f);
        if (hatter != null) {
            cella.setBackgroundColor(hatter);
        }
        if (colspan > 1) {
            cella.setColspan(colspan);
        }
        return cella;
    }

    private static Map<String, List<GipszSorEredmeny>> csoportosit(List<GipszSorEredmeny> sorok) {
        Map<String, List<GipszSorEredmeny>> map = new LinkedHashMap<String, List<GipszSorEredmeny>>();
        if (sorok == null) {
            return map;
        }
        for (GipszSorEredmeny sor : sorok) {
            if (sor == null) {
                continue;
            }
            String kulcs = sor.helyiseg == null ? "" : sor.helyiseg.trim();
            map.computeIfAbsent(kulcs, k -> new ArrayList<GipszSorEredmeny>()).add(sor);
        }
        return map;
    }

    private static boolean helyisegFejlecKell(Map<String, List<GipszSorEredmeny>> csoportok, String nev) {
        if (nev != null && !nev.isEmpty()) {
            return true;
        }
        return csoportok.size() > 1;
    }

    private static String megjegyzes(GipszArajanlat ajanlat) {
        if (ajanlat == null || ajanlat.megjegyzes == null) {
            return "";
        }
        return ajanlat.megjegyzes.trim();
    }

    private static String kedvezmenyCimke(GipszArajanlat ajanlat) {
        if (ajanlat == null || Math.abs(tiszta(ajanlat.kedvezmenySzazalek)) < 0.0005) {
            return "Kedvezmény";
        }
        return "Kedvezmény (" + szazalek(ajanlat.kedvezmenySzazalek) + ")";
    }

    private static String afaCimke(GipszArajanlat ajanlat) {
        if (ajanlat == null || Math.abs(tiszta(ajanlat.afaSzazalek)) < 0.0005) {
            return "ÁFA";
        }
        return "ÁFA (" + szazalek(ajanlat.afaSzazalek) + ")";
    }

    private static String datumNyers(Object datum) {
        if (datum == null) {
            return "";
        }
        if (datum instanceof java.sql.Date) {
            return datum.toString();
        }
        if (datum instanceof java.util.Date) {
            return new SimpleDateFormat("yyyy-MM-dd").format((java.util.Date) datum);
        }
        return datum.toString().trim();
    }

    private static int[] ymd(Object datum) {
        String s = datumNyers(datum);
        if (s.length() < 10) {
            return null;
        }
        char a = s.charAt(4);
        char b = s.charAt(7);
        if (!((a == '-' && b == '-') || (a == '.' && b == '.'))) {
            return null;
        }
        try {
            int ev = Integer.parseInt(s.substring(0, 4));
            int ho = Integer.parseInt(s.substring(5, 7));
            int nap = Integer.parseInt(s.substring(8, 10));
            if (ho < 1 || ho > 12 || nap < 1 || nap > 31) {
                return null;
            }
            return new int[]{ev, ho, nap};
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String datumSzoveg(Object datum) {
        int[] nap = ymd(datum);
        if (nap == null) {
            return datum == null ? "" : datum.toString().trim();
        }
        return String.format("%04d.%02d.%02d", nap[0], nap[1], nap[2]);
    }

    private static String ervenyesseg(Object datum, int nap) {
        String alap = datumSzoveg(datum);
        int[] ymd = ymd(datum);
        if (ymd == null) {
            if (alap.isEmpty()) {
                return nap + " nap";
            }
            return alap + " + " + nap + " nap";
        }
        Calendar naptar = Calendar.getInstance();
        naptar.set(ymd[0], ymd[1] - 1, ymd[2], 12, 0, 0);
        naptar.set(Calendar.MILLISECOND, 0);
        naptar.add(Calendar.DAY_OF_MONTH, nap);
        String vege = String.format("%04d.%02d.%02d",
                naptar.get(Calendar.YEAR),
                naptar.get(Calendar.MONTH) + 1,
                naptar.get(Calendar.DAY_OF_MONTH));
        return vege + " (" + alap + " + " + nap + " nap)";
    }

    private static double tiszta(double ertek) {
        if (Double.isNaN(ertek) || Double.isInfinite(ertek)) {
            return 0;
        }
        return ertek;
    }

    private static String formazott(double ertek, String minta) {
        DecimalFormatSymbols jel = new DecimalFormatSymbols(Locale.forLanguageTag("hu-HU"));
        jel.setGroupingSeparator('\u00A0');
        jel.setDecimalSeparator(',');
        DecimalFormat formatum = new DecimalFormat(minta, jel);
        formatum.setGroupingUsed(minta.indexOf(',') >= 0);
        formatum.setRoundingMode(RoundingMode.HALF_UP);
        return formatum.format(ertek);
    }

    private static String ft(double ertek) {
        double v = tiszta(ertek);
        boolean egesz = Math.abs(v - Math.rint(v)) < 0.0005;
        return formazott(v, egesz ? "#,##0" : "#,##0.00") + "\u00A0Ft";
    }

    private static String menny(double ertek) {
        return formazott(tiszta(ertek), "#,##0.##");
    }

    private static String szazalek(double ertek) {
        double v = tiszta(ertek);
        boolean egesz = Math.abs(v - Math.rint(v)) < 0.0005;
        return formazott(v, egesz ? "#,##0" : "#,##0.##") + "%";
    }

    private static String rovid(String szoveg) {
        if (szoveg == null || szoveg.isEmpty()) {
            return "";
        }
        return szoveg.replace('\r', ' ').replace('\n', ' ').replaceAll("\\s+", " ").trim();
    }

    private static String sebessegSzoveg(GipszBeallitas beallitas) {
        if (beallitas == null || tiszta(beallitas.utazasKmPerOra) <= 0) {
            return "";
        }
        return "Sebesség " + formazott(tiszta(beallitas.utazasKmPerOra), "#,##0.##") + " km/h";
    }

    private static final class Adat {
        final List<GipszSorEredmeny> sorok;
        final double anyagNetto;
        final double munkadijNetto;
        final double utazasDij;
        final double kedvezmeny;
        final double netto;
        final double afa;
        final double brutto;
        final String utazasKeplet;
        final String utazasKepletRovid;

        Adat(GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas) {
            double anyag = 0;
            double munka = 0;
            double utazas = 0;
            double kedv = 0;
            double net = 0;
            double ado = 0;
            double bru = 0;
            String keplet = "";
            List<GipszSorEredmeny> lista = new ArrayList<GipszSorEredmeny>();
            if (eredmeny != null) {
                if (eredmeny.sorok != null) {
                    lista = eredmeny.sorok;
                }
                anyag = tiszta(eredmeny.anyagNetto);
                munka = tiszta(eredmeny.munkadijNetto);
                utazas = tiszta(eredmeny.utazasDij);
                kedv = tiszta(eredmeny.kedvezmeny);
                net = tiszta(eredmeny.netto);
                ado = tiszta(eredmeny.afa);
                bru = tiszta(eredmeny.brutto);
                keplet = eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet.trim();
            }
            if (keplet.isEmpty()) {
                keplet = sebessegSzoveg(beallitas);
            }
            this.sorok = lista;
            this.anyagNetto = anyag;
            this.munkadijNetto = munka;
            this.utazasDij = utazas;
            this.kedvezmeny = kedv;
            this.netto = net;
            this.afa = ado;
            this.brutto = bru;
            this.utazasKeplet = keplet;
            this.utazasKepletRovid = rovid(keplet);
        }
    }

    private static final class Betuk {
        final boolean unicode;
        final Font cim;
        final Font alcim;
        final Font cimke;
        final Font szoveg;
        final Font fejlec;
        final Font helyiseg;
        final Font tabla;
        final Font tablaJobb;
        final Font tablaKozep;
        final Font tablaVastag;
        final Font tablaVastagJobb;
        final Font kis;
        final Font keplet;
        final Font tetelCim;
        final Font tetelAr;
        final Font osszeg;
        final Font osszegJobb;
        final Font osszegVastag;
        final Font osszegVastagJobb;

        private Betuk(BaseFont normal, BaseFont vastag, boolean unicode) {
            this.unicode = unicode;
            this.cim = new Font(vastag, 18, Font.NORMAL, CIM_SZIN);
            this.alcim = new Font(vastag, 12, Font.NORMAL, CIM_SZIN);
            this.cimke = new Font(vastag, 10, Font.NORMAL, BaseColor.BLACK);
            this.szoveg = new Font(normal, 10, Font.NORMAL, BaseColor.BLACK);
            this.fejlec = new Font(vastag, 9, Font.NORMAL, BaseColor.BLACK);
            this.helyiseg = new Font(vastag, 9, Font.NORMAL, CIM_SZIN);
            this.tabla = new Font(normal, 9, Font.NORMAL, BaseColor.BLACK);
            this.tablaJobb = new Font(normal, 9, Font.NORMAL, BaseColor.BLACK);
            this.tablaKozep = new Font(normal, 9, Font.NORMAL, BaseColor.BLACK);
            this.tablaVastag = new Font(vastag, 9, Font.NORMAL, BaseColor.BLACK);
            this.tablaVastagJobb = new Font(vastag, 9, Font.NORMAL, BaseColor.BLACK);
            this.kis = new Font(normal, 8, Font.NORMAL, new BaseColor(55, 55, 55));
            this.keplet = new Font(normal, 8, Font.NORMAL, new BaseColor(45, 45, 45));
            this.tetelCim = new Font(vastag, 11, Font.NORMAL, BaseColor.BLACK);
            this.tetelAr = new Font(vastag, 11, Font.NORMAL, CIM_SZIN);
            this.osszeg = new Font(normal, 10, Font.NORMAL, BaseColor.BLACK);
            this.osszegJobb = new Font(normal, 10, Font.NORMAL, BaseColor.BLACK);
            this.osszegVastag = new Font(vastag, 10, Font.NORMAL, BaseColor.BLACK);
            this.osszegVastagJobb = new Font(vastag, 10, Font.NORMAL, BaseColor.BLACK);
        }

        static Betuk betolt() throws Exception {
            String windir = System.getenv("WINDIR");
            if (windir == null || windir.isBlank()) {
                windir = "C:\\Windows";
            }
            File fonts = new File(windir, "Fonts");
            String[][] parok = {
                {"arial.ttf", "arialbd.ttf"},
                {"calibri.ttf", "calibrib.ttf"},
                {"segoeui.ttf", "segoeuib.ttf"},
                {"tahoma.ttf", "tahomabd.ttf"}
            };
            for (String[] par : parok) {
                File normalF = new File(fonts, par[0]);
                File vastagF = new File(fonts, par[1]);
                if (!normalF.isFile()) {
                    continue;
                }
                try {
                    BaseFont normal = BaseFont.createFont(normalF.getAbsolutePath().replace('\\', '/'), BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                    BaseFont vastag = normal;
                    if (vastagF.isFile()) {
                        vastag = BaseFont.createFont(vastagF.getAbsolutePath().replace('\\', '/'), BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                    }
                    return new Betuk(normal, vastag, true);
                } catch (Exception ex) {
                    // A következő telepített betűtípusra váltunk.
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
                    .replace('ű', 'ü').replace('Ű', 'Ü')
                    .replace('×', 'x')
                    .replace('–', '-')
                    .replace('—', '-')
                    .replace('\u00A0', ' ');
        }
    }
}
