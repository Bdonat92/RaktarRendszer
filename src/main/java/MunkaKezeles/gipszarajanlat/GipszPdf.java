package MunkaKezeles.gipszarajanlat;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.ColumnText;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfPageEventHelper;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.RoundingMode;
import java.nio.file.Files;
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
 * Gipszkarton árajánlat PDF: vevői oldal, majd belső kalkuláció.
 * A számokat a kapott eredményből írja ki, nem számol újra.
 */
public final class GipszPdf {

    private static final BaseColor NARANCS = new BaseColor(232, 106, 23);
    private static final BaseColor SOTET = new BaseColor(58, 58, 58);
    private static final BaseColor KOZEP = new BaseColor(110, 110, 110);
    private static final BaseColor VILAGOS_NARANCS = new BaseColor(255, 244, 236);
    private static final BaseColor HAJSZAL = new BaseColor(228, 228, 228);
    private static final BaseColor VILAGOS_SZURKE = new BaseColor(247, 247, 247);

    /** A4, 16 pt oldalsó margó mellett az oszlopnevek egy sorban férnek el. */
    private static final float[] OSZLOP = {210f, 64f, 50f, 90f, 104f, 58f};
    /** Egy kedvezményes oszlop a munkadíj és az összesen között. */
    private static final float[] OSZLOP_EGY = {168f, 50f, 40f, 72f, 82f, 100f, 52f};
    /** Kedvezményes anyagár és kedvezményes munkadíj is. */
    private static final float[] OSZLOP_KETTO = {140f, 42f, 32f, 62f, 68f, 78f, 82f, 48f};
    private static final float MARGO_BAL = 16f;
    private static final float MARGO_JOBB = 16f;
    private static final float MARGO_FELSO = 28f;
    private static final float MARGO_ALSO = 50f;

    private static final ThreadLocal<GipszArajanlat> KIMENET = new ThreadLocal<>();

    private GipszPdf() {
    }

    public static void ment(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas, File file) throws Exception {
        euroEllenoriz(ajanlat);
        if (file == null) {
            throw new IllegalArgumentException("Hiányzó célfájl.");
        }
        File szulo = file.getParentFile();
        if (szulo != null && !szulo.isDirectory() && !szulo.mkdirs()) {
            throw new IOException("A célmappa nem hozható létre: " + szulo.getAbsolutePath());
        }
        Adat adat = new Adat(eredmeny, beallitas);
        Betuk betuk = Betuk.betolt();
        byte[] logo = logoBajtok();
        Document doc = new Document(PageSize.A4, MARGO_BAL, MARGO_JOBB, MARGO_FELSO, MARGO_ALSO);
        KIMENET.set(ajanlat);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new Lablec(betuk));
            doc.open();
            try {
                String cim = ajanlat == null ? "Árajánlat" : ajanlat.dokumentumCim();
                String nev = ajanlat == null || ajanlat.nev == null ? "" : ajanlat.nev.trim();
                doc.addTitle(nev.isEmpty() ? cim : nev);
                doc.addSubject(cim);
                vevoi(doc, betuk, logo, ajanlat, adat);
            } finally {
                doc.close();
            }
        } finally {
            KIMENET.remove();
        }
    }

    public static void mentBelso(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas, File file) throws Exception {
        euroEllenoriz(ajanlat);
        if (file == null) {
            throw new IllegalArgumentException("Hiányzó célfájl.");
        }
        File szulo = file.getParentFile();
        if (szulo != null && !szulo.isDirectory() && !szulo.mkdirs()) {
            throw new IOException("A célmappa nem hozható létre: " + szulo.getAbsolutePath());
        }
        Adat adat = new Adat(eredmeny, beallitas);
        Betuk betuk = Betuk.betolt();
        byte[] logo = logoBajtok();
        Document doc = new Document(PageSize.A4, MARGO_BAL, MARGO_JOBB, MARGO_FELSO, MARGO_ALSO);
        KIMENET.set(ajanlat);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new Lablec(betuk));
            doc.open();
            try {
                doc.addTitle("Belső kalkuláció");
                doc.addSubject("Belső kalkuláció");
                belso(doc, betuk, logo, ajanlat, adat);
            } finally {
                doc.close();
            }
        } finally {
            KIMENET.remove();
        }
    }

    private static void vevoi(Document doc, Betuk betuk, byte[] logo, GipszArajanlat ajanlat, Adat adat) throws DocumentException {
        String nev = ajanlat == null || ajanlat.nev == null ? "" : ajanlat.nev.trim();
        String datum = datumSzoveg(ajanlat == null ? null : ajanlat.datum);
        String erv = felmeresiNaplo(ajanlat) ? "" : ervenyessegSzoveg(ajanlat);
        String cim = ajanlat == null ? "Árajánlat" : ajanlat.dokumentumCim();
        fejlec(doc, betuk, logo, 28f, cim, nev, datum, erv);
        adatBlokk(doc, betuk,
                ajanlat == null ? "" : ajanlat.megrendelo,
                ajanlat == null ? "" : ajanlat.helyszin);
        if (adat.lift) {
            liftFelirat(doc, betuk);
        }
        vevoiTabla(doc, betuk, ajanlat, adat);
        osszesito(doc, betuk, ajanlat, adat);
        String euroMegjegyzes = GipszEuroKimenet.megjegyzes(ajanlat);
        if (!euroMegjegyzes.isEmpty()) {
            megjegyzesBlokk(doc, betuk, euroMegjegyzes);
        }
        megjegyzesBlokk(doc, betuk, megjegyzes(ajanlat));
    }

    private static void belso(Document doc, Betuk betuk, byte[] logo, GipszArajanlat ajanlat, Adat adat) throws DocumentException {
        String nev = ajanlat == null || ajanlat.nev == null ? "" : ajanlat.nev.trim();
        String datum = datumSzoveg(ajanlat == null ? null : ajanlat.datum);
        String erv = felmeresiNaplo(ajanlat) ? "" : ervenyessegSzoveg(ajanlat);
        fejlec(doc, betuk, logo, 18f, "Belső kalkuláció", nev, datum, erv);
        String euroMegjegyzes = GipszEuroKimenet.megjegyzes(ajanlat);
        if (!euroMegjegyzes.isEmpty()) {
            Paragraph euro = new Paragraph(betuk.t(euroMegjegyzes), betuk.kis);
            euro.setSpacingBefore(6f);
            doc.add(euro);
        }

        boolean voltTetel = false;
        for (GipszSorEredmeny sor : adat.belsoSorok) {
            if (sor == null) {
                continue;
            }
            voltTetel = true;
            tetel(doc, betuk, sor);
        }
        if (!voltTetel) {
            Paragraph ures = new Paragraph(betuk.t("Nincs tétel."), betuk.kis);
            ures.setSpacingBefore(12f);
            doc.add(ures);
        }
        belsoOsszeg(doc, betuk, adat);
        belsoKiszallas(doc, betuk, adat.utazasKeplet);
        belsoHulladek(doc, betuk, adat);
    }

    private static void belsoOsszeg(Document doc, Betuk betuk, Adat adat) throws DocumentException {
        String emelet = adat.emelet <= 0 ? "földszint" : adat.emelet + ". emelet";
        if (adat.lift) {
            emelet = emelet + ", lift";
        }
        String szoveg = "Létszám: " + adat.letszam + " fő. Napi óra: " + menny(adat.napiOra)
                + ". Összes óra: " + menny(adat.osszOra) + ". Munkanap: " + adat.munkanap
                + ". Emelet: " + emelet + ", szorzó " + menny(adat.emeletSzorzo) + ".";
        Paragraph sor = new Paragraph(betuk.t(szoveg), betuk.kis);
        sor.setSpacingBefore(14f);
        sor.setLeading(14f);
        doc.add(sor);
    }

    private static void belsoHulladek(Document doc, Betuk betuk, Adat adat) throws DocumentException {
        String szoveg = "Hulladék: " + menny(adat.hulladekM3) + " m3 (bontásból " + menny(adat.bontasM3)
                + ", építésből " + menny(adat.epitesM3) + "). Konténer: " + adat.kontenerDb + " db, "
                + ft(adat.kontenerDij) + ". Pakolás: " + ft(adat.pakolasDij) + ". Elszállítás: " + ft(adat.elszallitasDij) + ".";
        if (!adat.hulladekElszallitas) {
            szoveg = szoveg + " A kapcsoló ki van, a vevői ajánlaton nincs hulladéksor.";
        }
        Paragraph sor = new Paragraph(betuk.t(szoveg), betuk.kis);
        sor.setSpacingBefore(6f);
        sor.setLeading(14f);
        doc.add(sor);
    }

    private static void belsoKiszallas(Document doc, Betuk betuk, String szoveg) throws DocumentException {
        Paragraph cim = new Paragraph(betuk.t("Beépített kiszállás"), betuk.cimke);
        cim.setSpacingBefore(12f);
        cim.setSpacingAfter(2f);
        doc.add(cim);
        String sorSzoveg = szoveg == null || szoveg.isBlank() ? "Nincs beépített kiszállás." : szoveg;
        Paragraph sor = new Paragraph(betuk.t(sorSzoveg), betuk.kis);
        sor.setLeading(14f);
        doc.add(sor);
    }

    private static void fejlec(Document doc, Betuk betuk, byte[] logo, float logoMm,
            String cim, String nev, String datum, String erv) throws DocumentException {
        Image kep = logoKep(logo, logoMm);
        float teljes = doc.getPageSize().getWidth() - doc.leftMargin() - doc.rightMargin();
        float logoOszlop = kep == null ? 1f : logoMm * 72f / 25.4f + 10f;
        float jobbOszlop = erv == null || erv.isBlank() ? 118f : 188f;
        float kozep = Math.max(80f, teljes - logoOszlop - jobbOszlop);
        PdfPTable tabla = new PdfPTable(new float[]{logoOszlop, kozep, jobbOszlop});
        tabla.setTotalWidth(teljes);
        tabla.setLockedWidth(true);

        PdfPCell bal;
        if (kep == null) {
            bal = new PdfPCell(new Phrase(""));
        } else {
            bal = new PdfPCell(kep, false);
        }
        bal.setBorder(Rectangle.NO_BORDER);
        bal.setVerticalAlignment(Element.ALIGN_MIDDLE);
        bal.setHorizontalAlignment(Element.ALIGN_LEFT);
        bal.setPadding(0f);
        bal.setPaddingRight(6f);
        tabla.addCell(bal);

        Paragraph cimBek = new Paragraph();
        cimBek.setLeading(0f, 1.12f);
        cimBek.setSpacingBefore(0f);
        cimBek.setSpacingAfter(0f);
        cimBek.add(new Chunk(betuk.t(cim), betuk.cim));
        if (nev != null && !nev.isBlank()) {
            cimBek.add(Chunk.NEWLINE);
            cimBek.add(new Chunk(betuk.t(nev), betuk.nev));
        }
        PdfPCell kozepCella = new PdfPCell(cimBek);
        kozepCella.setBorder(Rectangle.NO_BORDER);
        kozepCella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        kozepCella.setPadding(0f);
        kozepCella.setPaddingRight(8f);
        kozepCella.setUseAscender(true);
        kozepCella.setUseDescender(true);
        tabla.addCell(kozepCella);

        tabla.addCell(jobbFejlec(betuk, datum, erv));
        doc.add(tabla);
        cegBlokk(doc, betuk);
        vonal(doc);
    }

    private static void cegBlokk(Document doc, Betuk betuk) throws DocumentException {
        Paragraph nev = new Paragraph(betuk.t(GipszCegAdat.NEV), betuk.cegNev);
        nev.setSpacingBefore(5f);
        nev.setSpacingAfter(1f);
        nev.setLeading(12f);
        doc.add(nev);
        Paragraph sorok = new Paragraph();
        sorok.setLeading(11f);
        sorok.setSpacingBefore(0f);
        sorok.setSpacingAfter(0f);
        sorok.add(new Chunk(betuk.t(GipszCegAdat.CIM + "    " + GipszCegAdat.ADOSZAM), betuk.cegSor));
        sorok.add(Chunk.NEWLINE);
        sorok.add(new Chunk(betuk.t(GipszCegAdat.EMAIL + "    " + GipszCegAdat.MOBIL + "    " + GipszCegAdat.WEB), betuk.cegSor));
        doc.add(sorok);
    }

    private static PdfPCell jobbFejlec(Betuk betuk, String datum, String erv) {
        PdfPTable belso = new PdfPTable(1);
        belso.setWidthPercentage(100);
        belso.addCell(jobbSor(betuk, "Dátum", betuk.metaCimke));
        belso.addCell(jobbSor(betuk, uresVonal(datum), betuk.metaErtek));
        if (erv != null && !erv.isBlank()) {
            belso.addCell(jobbSor(betuk, "Érvényesség", betuk.metaCimke));
            belso.addCell(jobbSor(betuk, uresVonal(erv), betuk.metaErtek));
        }
        PdfPCell cella = new PdfPCell(belso);
        cella.setBorder(Rectangle.NO_BORDER);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setPadding(0f);
        return cella;
    }

    private static PdfPCell jobbSor(Betuk betuk, String szoveg, Font font) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg), font));
        cella.setBorder(Rectangle.NO_BORDER);
        cella.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setPadding(0f);
        cella.setPaddingTop(0.5f);
        cella.setPaddingBottom(0.5f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        return cella;
    }

    private static void vonal(Document doc) throws DocumentException {
        PdfPTable tabla = new PdfPTable(1);
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(4f);
        tabla.setSpacingAfter(2f);
        PdfPCell cella = new PdfPCell(new Phrase(""));
        cella.setBorder(Rectangle.BOTTOM);
        cella.setBorderWidthBottom(1.4f);
        cella.setBorderColor(NARANCS);
        cella.setFixedHeight(3f);
        cella.setPadding(0f);
        tabla.addCell(cella);
        doc.add(tabla);
    }

    private static void adatBlokk(Document doc, Betuk betuk, String megrendelo, String helyszin) throws DocumentException {
        PdfPTable tabla = new PdfPTable(new float[]{1f, 1f});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(10f);
        tabla.setSpacingAfter(2f);
        tabla.addCell(adatCella(betuk, "Megrendelő", megrendelo));
        tabla.addCell(adatCella(betuk, "Helyszín", helyszin));
        doc.add(tabla);
    }

    /** Vevői lapon csak akkor, ha a lift be van jelölve. */
    private static void liftFelirat(Document doc, Betuk betuk) throws DocumentException {
        Paragraph sor = new Paragraph(betuk.t("Lift"), betuk.ertek);
        sor.setSpacingBefore(0f);
        sor.setSpacingAfter(2f);
        sor.setLeading(13f);
        doc.add(sor);
    }

    private static PdfPCell adatCella(Betuk betuk, String cimke, String ertek) {
        String ertekSzoveg = ertek == null ? "" : ertek.trim();
        boolean ures = ertekSzoveg.isEmpty();
        Paragraph bekezd = new Paragraph();
        bekezd.setLeading(13f);
        bekezd.setSpacingBefore(0f);
        bekezd.setSpacingAfter(0f);
        bekezd.add(new Chunk(betuk.t(cimke), betuk.cimke));
        bekezd.add(Chunk.NEWLINE);
        bekezd.add(new Chunk(betuk.t(ures ? "—" : ertekSzoveg), ures ? betuk.cimke : betuk.ertek));
        PdfPCell cella = new PdfPCell(bekezd);
        cella.setBorder(Rectangle.NO_BORDER);
        cella.setPadding(0f);
        cella.setPaddingTop(2f);
        cella.setPaddingBottom(2f);
        cella.setPaddingRight(18f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        cella.setMinimumHeight(30f);
        return cella;
    }

    private static void vevoiSor(PdfPTable tabla, Betuk betuk, String nev, double mennyiseg, String egyseg,
            double anyagAr, double munkaAr, double osszesen, boolean anyagOszlop, boolean munkaOszlop,
            boolean sorElter, double kedvAnyag, double kedvMunka, BaseColor hatter) {
        tabla.addCell(adatSor(betuk, nev, betuk.tabla, Element.ALIGN_LEFT, hatter));
        tabla.addCell(adatSor(betuk, menny(mennyiseg), betuk.tablaJobb, Element.ALIGN_RIGHT, hatter));
        tabla.addCell(adatSor(betuk, egyseg == null ? "" : egyseg, betuk.tablaKozep, Element.ALIGN_CENTER, hatter));
        tabla.addCell(adatSor(betuk, ft(anyagAr), betuk.tablaJobb, Element.ALIGN_RIGHT, hatter));
        tabla.addCell(adatSor(betuk, ft(munkaAr), betuk.tablaJobb, Element.ALIGN_RIGHT, hatter));
        if (anyagOszlop) {
            tabla.addCell(adatSor(betuk, sorElter ? ft(kedvAnyag) : "", betuk.tablaJobb, Element.ALIGN_RIGHT, hatter));
        }
        if (munkaOszlop) {
            tabla.addCell(adatSor(betuk, sorElter ? ft(kedvMunka) : "", betuk.tablaJobb, Element.ALIGN_RIGHT, hatter));
        }
        tabla.addCell(adatSor(betuk, ft(osszesen), betuk.tablaJobb, Element.ALIGN_RIGHT, hatter));
    }

    private static void vevoiTabla(Document doc, Betuk betuk, GipszArajanlat ajanlat, Adat adat) throws DocumentException {
        boolean anyagOszlop = adat.anyagKedvezmenyOszlop;
        boolean munkaOszlop = adat.munkaKedvezmenyOszlop;
        float[] oszlop = anyagOszlop && munkaOszlop ? OSZLOP_KETTO : (anyagOszlop || munkaOszlop ? OSZLOP_EGY : OSZLOP);
        PdfPTable tabla = new PdfPTable(oszlop);
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(8f);
        tabla.setHeaderRows(1);
        tabla.setSplitLate(false);
        tabla.getDefaultCell().setBorder(Rectangle.NO_BORDER);
        tabla.addCell(fejlecCella(betuk, "Megnevezés", Element.ALIGN_LEFT));
        tabla.addCell(fejlecCella(betuk, "Mennyiség", Element.ALIGN_RIGHT));
        tabla.addCell(fejlecCella(betuk, "Egység", Element.ALIGN_CENTER));
        tabla.addCell(fejlecCella(betuk, "Anyag egységár", Element.ALIGN_RIGHT));
        tabla.addCell(fejlecCella(betuk, "Munkadíj egységár", Element.ALIGN_RIGHT));
        if (anyagOszlop) {
            tabla.addCell(fejlecCella(betuk, "Kedvezményes anyagár", Element.ALIGN_RIGHT, false));
        }
        if (munkaOszlop) {
            tabla.addCell(fejlecCella(betuk, "Kedvezményes munkadíj", Element.ALIGN_RIGHT, false));
        }
        tabla.addCell(fejlecCella(betuk, "Összesen", Element.ALIGN_RIGHT));

        double anyagSzazalek = GipszSzamitas.anyagKedvezmenySzazalek(ajanlat);
        double munkaSzazalek = GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat);
        Map<String, List<GipszSorEredmeny>> csoportok = csoportosit(adat.sorok);
        boolean feher = true;
        boolean volt = false;
        for (Map.Entry<String, List<GipszSorEredmeny>> bejegyzes : csoportok.entrySet()) {
            if (helyisegFejlecKell(csoportok, bejegyzes.getKey())) {
                String felirat = bejegyzes.getKey().isEmpty() ? "—" : bejegyzes.getKey();
                tabla.addCell(helyisegCella(betuk, felirat, oszlop.length));
            }
            for (GipszSorEredmeny sor : GipszVevoiOsszevon.osszevonHelyisegenBelul(bejegyzes.getValue())) {
                volt = true;
                BaseColor hatter = feher ? BaseColor.WHITE : VILAGOS_SZURKE;
                feher = !feher;
                vevoiSor(tabla, betuk, GipszVevoiOsszevon.vevoiNev(sor), sor.mennyiseg, sor.egyseg,
                        GipszVevoiOsszevon.anyagEgyseg(sor), GipszVevoiOsszevon.munkaEgyseg(sor),
                        sor.osszesen, anyagOszlop, munkaOszlop, GipszSzamitas.sorKedvezmenyElter(sor),
                        sor.kedvezmenyesAnyagEgyseg, sor.kedvezmenyesMunkaEgyseg, hatter);
            }
        }
        if (adat.hulladekElszallitas) {
            volt = true;
            double munka = adat.pakolasDij + adat.elszallitasDij;
            double osszesen = adat.kontenerDij + munka;
            double kedvAnyag = GipszSzamitas.kedvezmenyesEgysegar(adat.kontenerDij, anyagSzazalek);
            double kedvMunka = GipszSzamitas.kedvezmenyesEgysegar(munka, munkaSzazalek);
            boolean elter = Math.abs(osszesen - (kedvAnyag + kedvMunka)) >= 1d;
            vevoiSor(tabla, betuk, "Keletkezett hulladék elszállítása", 1, "db",
                    adat.kontenerDij, munka, osszesen, anyagOszlop, munkaOszlop, elter,
                    kedvAnyag, kedvMunka, BaseColor.WHITE);
        }
        if (!volt) {
            tabla.addCell(adatSor(betuk, "Nincs tétel.", betuk.kis, Element.ALIGN_LEFT, BaseColor.WHITE, oszlop.length));
        }
        doc.add(tabla);
    }

    private static void kiszallasBlokk(Document doc, Betuk betuk, String keplet, double dij) throws DocumentException {
        float osszesen = OSZLOP[0] + OSZLOP[1] + OSZLOP[2] + OSZLOP[3];
        PdfPTable tabla = new PdfPTable(new float[]{osszesen, OSZLOP[4]});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(12f);
        tabla.setKeepTogether(true);

        PdfPCell cim = new PdfPCell(new Phrase(betuk.t("Kiszállás"), betuk.kiszCim));
        cim.setBorder(Rectangle.NO_BORDER);
        cim.setPadding(0f);
        cim.setPaddingLeft(2f);
        cim.setUseAscender(true);
        cim.setUseDescender(true);
        PdfPCell ar = new PdfPCell(new Phrase(betuk.t(ft(dij)), betuk.kiszAr));
        ar.setBorder(Rectangle.NO_BORDER);
        ar.setHorizontalAlignment(Element.ALIGN_RIGHT);
        ar.setPadding(0f);
        ar.setPaddingRight(6f);
        ar.setUseAscender(true);
        ar.setUseDescender(true);
        tabla.addCell(cim);
        tabla.addCell(ar);

        if (keplet != null && !keplet.isBlank()) {
            PdfPCell sor = new PdfPCell(new Phrase(betuk.t(keplet), betuk.keplet));
            sor.setColspan(2);
            sor.setBorder(Rectangle.NO_BORDER);
            sor.setPadding(0f);
            sor.setPaddingTop(2f);
            sor.setPaddingLeft(2f);
            sor.setUseAscender(true);
            sor.setUseDescender(true);
            tabla.addCell(sor);
        }
        doc.add(tabla);
    }

    private static void osszesito(Document doc, Betuk betuk, GipszArajanlat ajanlat, Adat adat) throws DocumentException {
        PdfPTable belso = new PdfPTable(new float[]{1.45f, 1.05f});
        belso.setWidthPercentage(100);
        osszegSor(belso, betuk, "Anyag nettó", ft(adat.anyagNetto), false, false);
        osszegSor(belso, betuk, "Munkadíj", ft(adat.munkadijNetto), false, false);
        if (GipszSzamitas.kedvezmenyFtLatszik(adat.anyagKedvezmeny)) {
            osszegSor(belso, betuk, kedvezmenyCimke("Anyag kedvezmény", GipszSzamitas.anyagKedvezmenySzazalek(ajanlat)),
                    ft(adat.anyagKedvezmeny), false, false);
        }
        if (GipszSzamitas.kedvezmenyFtLatszik(adat.munkadijKedvezmeny)) {
            osszegSor(belso, betuk, kedvezmenyCimke("Munkadíj kedvezmény", GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat)),
                    ft(adat.munkadijKedvezmeny), false, false);
        }
        osszegSor(belso, betuk, "Nettó", ft(adat.netto), true, false);
        osszegSor(belso, betuk, afaCimke(ajanlat), ft(adat.afa), true, false);
        osszegSor(belso, betuk, "Bruttó", ft(adat.brutto), true, true);

        PdfPTable kulso = new PdfPTable(new float[]{1.25f, 1f});
        kulso.setWidthPercentage(100);
        kulso.setSpacingBefore(16f);
        kulso.setKeepTogether(true);
        PdfPCell ures = new PdfPCell(new Phrase(""));
        ures.setBorder(Rectangle.NO_BORDER);
        PdfPCell tartalom = new PdfPCell(belso);
        tartalom.setBorder(Rectangle.NO_BORDER);
        tartalom.setPadding(0f);
        kulso.addCell(ures);
        kulso.addCell(tartalom);
        doc.add(kulso);
    }

    private static void megjegyzesBlokk(Document doc, Betuk betuk, String szoveg) throws DocumentException {
        if (szoveg == null || szoveg.isBlank()) {
            return;
        }
        Paragraph cim = new Paragraph(betuk.t("Megjegyzés"), betuk.cimke);
        cim.setSpacingBefore(16f);
        cim.setSpacingAfter(3f);
        doc.add(cim);
        Paragraph bekezd = new Paragraph(betuk.t(szoveg), betuk.szoveg);
        bekezd.setLeading(14f);
        bekezd.setSpacingBefore(0f);
        doc.add(bekezd);
    }

    private static void tetel(Document doc, Betuk betuk, GipszSorEredmeny sor) throws DocumentException {
        String hely = sor.helyiseg == null ? "" : sor.helyiseg.trim();
        String nev = sor.megnevezes == null ? "" : sor.megnevezes;
        String cimSzoveg = hely.isEmpty() ? nev : hely + " – " + nev;

        PdfPTable fej = new PdfPTable(new float[]{4.4f, 1.6f});
        fej.setWidthPercentage(100);
        fej.setSpacingBefore(12f);
        PdfPCell cim = new PdfPCell(new Phrase(betuk.t(cimSzoveg), betuk.tetelCim));
        cim.setBorder(Rectangle.NO_BORDER);
        cim.setPadding(0f);
        cim.setPaddingBottom(1f);
        cim.setUseAscender(true);
        cim.setUseDescender(true);
        PdfPCell ar = new PdfPCell(new Phrase(betuk.t(ft(sor.osszesen)), betuk.tetelAr));
        ar.setBorder(Rectangle.NO_BORDER);
        ar.setHorizontalAlignment(Element.ALIGN_RIGHT);
        ar.setVerticalAlignment(Element.ALIGN_TOP);
        ar.setPadding(0f);
        ar.setUseAscender(true);
        ar.setUseDescender(true);
        fej.addCell(cim);
        fej.addCell(ar);
        doc.add(fej);

        String egyseg = sor.egyseg == null ? "" : sor.egyseg.trim();
        Paragraph mennyiseg = new Paragraph(betuk.t(menny(sor.mennyiseg) + (egyseg.isEmpty() ? "" : " " + egyseg)), betuk.kis);
        mennyiseg.setSpacingBefore(1f);
        mennyiseg.setSpacingAfter(0f);
        doc.add(mennyiseg);

        String meret = "Óra: " + menny(sor.ora)
                + ". Magasság: " + menny(sor.magassagM) + " m × " + menny(sor.magassagSzorzo)
                + ". Vízszintes hordás: " + menny(sor.tavolsagM) + " m × " + menny(sor.tavolsagSzorzo)
                + ". Emelet szorzó: " + menny(sor.emeletSzorzo) + (sor.lift ? " (lift)" : "")
                + ". Alak: " + menny(sor.alakSzorzo) + ".";
        Paragraph meretSor = new Paragraph(betuk.t(meret), betuk.kis);
        meretSor.setSpacingBefore(1f);
        meretSor.setLeading(12f);
        doc.add(meretSor);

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
        PdfPTable tabla = new PdfPTable(new float[]{3.4f, 1.15f, 0.9f, 1.35f, 1.45f});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(4f);
        tabla.getDefaultCell().setBorder(Rectangle.NO_BORDER);
        tabla.addCell(csendesFej(betuk, "Anyag", Element.ALIGN_LEFT));
        tabla.addCell(csendesFej(betuk, "Mennyiség", Element.ALIGN_RIGHT));
        tabla.addCell(csendesFej(betuk, "Egység", Element.ALIGN_CENTER));
        tabla.addCell(csendesFej(betuk, "Egységár", Element.ALIGN_RIGHT));
        tabla.addCell(csendesFej(betuk, "Összesen", Element.ALIGN_RIGHT));
        for (GipszAnyagSor anyag : sor.anyagSorok) {
            if (anyag == null) {
                continue;
            }
            tabla.addCell(csendesSor(betuk, anyag.nev, Element.ALIGN_LEFT));
            tabla.addCell(csendesSor(betuk, menny(anyag.mennyiseg), Element.ALIGN_RIGHT));
            tabla.addCell(csendesSor(betuk, anyag.egyseg, Element.ALIGN_CENTER));
            tabla.addCell(csendesSor(betuk, ft(anyag.egysegar), Element.ALIGN_RIGHT));
            tabla.addCell(csendesSor(betuk, ft(anyag.osszesen), Element.ALIGN_RIGHT));
        }
        doc.add(tabla);
    }

    private static PdfPCell fejlecCella(Betuk betuk, String szoveg, int align) {
        return fejlecCella(betuk, szoveg, align, true);
    }

    private static PdfPCell fejlecCella(Betuk betuk, String szoveg, int align, boolean egySor) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg), betuk.fejlec));
        cella.setHorizontalAlignment(align);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setBackgroundColor(NARANCS);
        cella.setBorder(Rectangle.NO_BORDER);
        cella.setPaddingTop(5f);
        cella.setPaddingBottom(5f);
        cella.setPaddingLeft(3f);
        cella.setPaddingRight(3f);
        cella.setNoWrap(egySor);
        cella.setMinimumHeight(egySor ? 18f : 28f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        return cella;
    }

    private static PdfPCell helyisegCella(Betuk betuk, String szoveg, int oszlopok) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg), betuk.helyiseg));
        cella.setColspan(oszlopok);
        cella.setHorizontalAlignment(Element.ALIGN_LEFT);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setBackgroundColor(VILAGOS_NARANCS);
        cella.setBorder(Rectangle.NO_BORDER);
        cella.setPaddingTop(6f);
        cella.setPaddingBottom(6f);
        cella.setPaddingLeft(6f);
        cella.setPaddingRight(6f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        return cella;
    }

    private static PdfPCell adatSor(Betuk betuk, String szoveg, Font font, int align, BaseColor hatter) {
        return adatSor(betuk, szoveg, font, align, hatter, 1);
    }

    private static PdfPCell adatSor(Betuk betuk, String szoveg, Font font, int align, BaseColor hatter, int colspan) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg == null ? "" : szoveg), font));
        cella.setHorizontalAlignment(align);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setBorder(Rectangle.BOTTOM);
        cella.setBorderWidthBottom(0.6f);
        cella.setBorderColor(HAJSZAL);
        cella.setPaddingTop(5f);
        cella.setPaddingBottom(5f);
        cella.setPaddingLeft(6f);
        cella.setPaddingRight(6f);
        cella.setMinimumHeight(18f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        if (hatter != null) {
            cella.setBackgroundColor(hatter);
        }
        if (colspan > 1) {
            cella.setColspan(colspan);
        }
        return cella;
    }

    private static PdfPCell csendesFej(Betuk betuk, String szoveg, int align) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg), betuk.anyagFej));
        cella.setHorizontalAlignment(align);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setBorder(Rectangle.BOTTOM);
        cella.setBorderWidthBottom(0.5f);
        cella.setBorderColor(HAJSZAL);
        cella.setPaddingTop(2f);
        cella.setPaddingBottom(2f);
        cella.setPaddingLeft(2f);
        cella.setPaddingRight(4f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        return cella;
    }

    private static PdfPCell csendesSor(Betuk betuk, String szoveg, int align) {
        PdfPCell cella = new PdfPCell(new Phrase(betuk.t(szoveg == null ? "" : szoveg), betuk.anyag));
        cella.setHorizontalAlignment(align);
        cella.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cella.setBorder(Rectangle.BOTTOM);
        cella.setBorderWidthBottom(0.4f);
        cella.setBorderColor(HAJSZAL);
        cella.setPaddingTop(2f);
        cella.setPaddingBottom(2f);
        cella.setPaddingLeft(2f);
        cella.setPaddingRight(4f);
        cella.setUseAscender(true);
        cella.setUseDescender(true);
        return cella;
    }

    private static void osszegSor(PdfPTable tabla, Betuk betuk, String cimke, String ertek, boolean vastag, boolean brutto) {
        Font cimkeFont = brutto ? betuk.brutto : (vastag ? betuk.osszegVastag : betuk.osszeg);
        Font ertekFont = brutto ? betuk.bruttoJobb : (vastag ? betuk.osszegVastagJobb : betuk.osszegJobb);
        PdfPCell bal = new PdfPCell(new Phrase(betuk.t(cimke), cimkeFont));
        PdfPCell jobb = new PdfPCell(new Phrase(betuk.t(ertek), ertekFont));
        bal.setHorizontalAlignment(Element.ALIGN_LEFT);
        jobb.setHorizontalAlignment(Element.ALIGN_RIGHT);
        bal.setVerticalAlignment(Element.ALIGN_MIDDLE);
        jobb.setVerticalAlignment(Element.ALIGN_MIDDLE);
        bal.setUseAscender(true);
        jobb.setUseAscender(true);
        bal.setUseDescender(true);
        jobb.setUseDescender(true);
        if (brutto) {
            bal.setBackgroundColor(NARANCS);
            jobb.setBackgroundColor(NARANCS);
            bal.setBorder(Rectangle.NO_BORDER);
            jobb.setBorder(Rectangle.NO_BORDER);
            bal.setPaddingTop(7f);
            bal.setPaddingBottom(7f);
            jobb.setPaddingTop(7f);
            jobb.setPaddingBottom(7f);
        } else {
            bal.setBorder(Rectangle.BOTTOM);
            jobb.setBorder(Rectangle.BOTTOM);
            bal.setBorderWidthBottom(0.6f);
            jobb.setBorderWidthBottom(0.6f);
            bal.setBorderColor(HAJSZAL);
            jobb.setBorderColor(HAJSZAL);
            bal.setPaddingTop(4f);
            bal.setPaddingBottom(4f);
            jobb.setPaddingTop(4f);
            jobb.setPaddingBottom(4f);
        }
        bal.setPaddingLeft(8f);
        jobb.setPaddingRight(8f);
        tabla.addCell(bal);
        tabla.addCell(jobb);
    }

    private static String uresVonal(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return "—";
        }
        return szoveg.trim();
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
        return nev != null && !nev.isEmpty();
    }

    private static String megjegyzes(GipszArajanlat ajanlat) {
        if (ajanlat == null || ajanlat.megjegyzes == null) {
            return "";
        }
        return ajanlat.megjegyzes.trim();
    }

    private static boolean kedvezmenyOszlop(List<GipszSorEredmeny> sorok, double osszegFt, boolean anyag) {
        if (GipszSzamitas.kedvezmenyFtLatszik(osszegFt)) {
            return true;
        }
        if (sorok == null) {
            return false;
        }
        for (GipszSorEredmeny sor : sorok) {
            if (anyag ? GipszSzamitas.anyagKedvezmenyElter(sor) : GipszSzamitas.munkaKedvezmenyElter(sor)) {
                return true;
            }
        }
        return false;
    }

    private static String kedvezmenyCimke(String nev, double szazalek) {
        if (!GipszSzamitas.vanKedvezmeny(szazalek)) {
            return nev;
        }
        return nev + " (" + szazalek(szazalek) + ")";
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

    private static boolean felmeresiNaplo(GipszArajanlat ajanlat) {
        return ajanlat != null && "Felmérési napló".equals(ajanlat.dokumentumCim());
    }

    private static String ervenyessegSzoveg(GipszArajanlat ajanlat) {
        int nap = ajanlat == null ? 0 : ajanlat.ervenyesNap;
        return ervenyesseg(ajanlat == null ? null : ajanlat.datum, nap);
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

    private static void euroEllenoriz(GipszArajanlat ajanlat) {
        String hiba = GipszEuroKimenet.ellenorzes(ajanlat);
        if (!hiba.isEmpty()) {
            throw new IllegalArgumentException(hiba);
        }
    }

    private static String ft(double ertek) {
        GipszArajanlat ajanlat = KIMENET.get();
        if (GipszEuroKimenet.aktiv(ajanlat)) {
            double euro = GipszEuroKimenet.kimenetiOsszeg(tiszta(ertek), ajanlat);
            return formazott(euro, "#,##0.00") + "\u00A0€";
        }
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

    private static byte[] logoBajtok() {
        try (InputStream in = GipszPdf.class.getResourceAsStream("/borota-logo.png")) {
            if (in != null) {
                return in.readAllBytes();
            }
        } catch (IOException ex) {
            // A fájlútvonal a tartalék.
        }
        File fajl = new File(System.getProperty("user.dir", "."), "src/main/resources/borota-logo.png");
        if (!fajl.isFile()) {
            fajl = new File("src/main/resources/borota-logo.png");
        }
        if (!fajl.isFile()) {
            return null;
        }
        try {
            return Files.readAllBytes(fajl.toPath());
        } catch (IOException ex) {
            return null;
        }
    }

    private static Image logoKep(byte[] bajtok, float mm) {
        if (bajtok == null || bajtok.length == 0) {
            return null;
        }
        try {
            Image kep = Image.getInstance(bajtok);
            if (kep.getWidth() <= 0f) {
                return null;
            }
            float szeles = mm * 72f / 25.4f;
            float magas = szeles * kep.getHeight() / kep.getWidth();
            kep.scaleAbsolute(szeles, magas);
            kep.setSpacingBefore(0f);
            kep.setSpacingAfter(0f);
            return kep;
        } catch (Exception ex) {
            return null;
        }
    }

    private static final class Adat {
        final List<GipszSorEredmeny> sorok;
        /** Vevői tételek és a felületek nyílásai. Csak a belső kalkuláció használja. */
        final List<GipszSorEredmeny> belsoSorok;
        final double anyagNetto;
        final double munkadijNetto;
        final double utazasDij;
        final double kedvezmeny;
        final double anyagKedvezmeny;
        final double munkadijKedvezmeny;
        final boolean anyagKedvezmenyOszlop;
        final boolean munkaKedvezmenyOszlop;
        final double netto;
        final double afa;
        final double brutto;
        final boolean hulladekElszallitas;
        final double hulladekM3;
        final int kontenerDb;
        final double kontenerDij;
        final double pakolasDij;
        final double elszallitasDij;
        final String utazasKeplet;
        final String utazasKepletRovid;
        final int letszam;
        final double napiOra;
        final double osszOra;
        final int munkanap;
        final int emelet;
        final double emeletSzorzo;
        final boolean lift;
        final double bontasM3;
        final double epitesM3;

        Adat(GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas) {
            double anyag = 0;
            double munka = 0;
            double utazas = 0;
            double kedv = 0;
            double anyagKedv = 0;
            double munkaKedv = 0;
            double net = 0;
            double ado = 0;
            double bru = 0;
            boolean hulladek = false;
            double hulladekM3 = 0;
            int kontenerDb = 0;
            double kontenerDij = 0;
            double pakolasDij = 0;
            double elszallitasDij = 0;
            String keplet = "";
            int letszam = 2;
            double napiOra = 8;
            double osszOra = 0;
            int munkanap = 0;
            int emelet = 0;
            double emeletSzorzo = 1;
            boolean lift = false;
            double bontasM3 = 0;
            double epitesM3 = 0;
            List<GipszSorEredmeny> lista = new ArrayList<GipszSorEredmeny>();
            List<GipszSorEredmeny> belsoLista = null;
            if (eredmeny != null) {
                if (eredmeny.sorok != null) {
                    lista = eredmeny.sorok;
                }
                if (eredmeny.belsoSorok != null && !eredmeny.belsoSorok.isEmpty()) {
                    belsoLista = eredmeny.belsoSorok;
                }
                anyag = tiszta(eredmeny.anyagNetto);
                munka = tiszta(eredmeny.munkadijNetto);
                utazas = tiszta(eredmeny.utazasDij);
                kedv = tiszta(eredmeny.kedvezmeny);
                anyagKedv = tiszta(eredmeny.anyagKedvezmeny);
                munkaKedv = tiszta(eredmeny.munkadijKedvezmeny);
                net = tiszta(eredmeny.netto);
                ado = tiszta(eredmeny.afa);
                bru = tiszta(eredmeny.brutto);
                hulladek = eredmeny.hulladekElszallitas;
                hulladekM3 = tiszta(eredmeny.hulladekM3);
                kontenerDb = eredmeny.kontenerDb;
                kontenerDij = tiszta(eredmeny.kontenerDij);
                pakolasDij = tiszta(eredmeny.pakolasDij);
                elszallitasDij = tiszta(eredmeny.elszallitasDij);
                keplet = eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet.trim();
                letszam = eredmeny.letszam;
                napiOra = tiszta(eredmeny.napiOra);
                osszOra = tiszta(eredmeny.osszOra);
                munkanap = eredmeny.munkanap;
                emelet = eredmeny.emelet;
                emeletSzorzo = tiszta(eredmeny.emeletSzorzo);
                lift = eredmeny.lift;
                bontasM3 = tiszta(eredmeny.bontasM3);
                epitesM3 = tiszta(eredmeny.epitesM3);
            }
            if (keplet.isEmpty()) {
                keplet = sebessegSzoveg(beallitas);
            }
            this.sorok = lista;
            this.belsoSorok = belsoLista == null ? lista : belsoLista;
            this.anyagNetto = anyag;
            this.munkadijNetto = munka;
            this.utazasDij = utazas;
            this.kedvezmeny = kedv;
            this.anyagKedvezmeny = anyagKedv;
            this.munkadijKedvezmeny = munkaKedv;
            this.anyagKedvezmenyOszlop = kedvezmenyOszlop(lista, anyagKedv, true);
            this.munkaKedvezmenyOszlop = kedvezmenyOszlop(lista, munkaKedv, false);
            this.netto = net;
            this.afa = ado;
            this.brutto = bru;
            this.hulladekElszallitas = hulladek;
            this.hulladekM3 = hulladekM3;
            this.kontenerDb = kontenerDb;
            this.kontenerDij = kontenerDij;
            this.pakolasDij = pakolasDij;
            this.elszallitasDij = elszallitasDij;
            this.utazasKeplet = keplet;
            this.utazasKepletRovid = rovid(keplet);
            this.letszam = letszam;
            this.napiOra = napiOra;
            this.osszOra = osszOra;
            this.munkanap = munkanap;
            this.emelet = emelet;
            this.emeletSzorzo = emeletSzorzo;
            this.lift = lift;
            this.bontasM3 = bontasM3;
            this.epitesM3 = epitesM3;
        }
    }

    private static final class Betuk {
        final boolean unicode;
        final Font cim;
        final Font nev;
        final Font cimke;
        final Font ertek;
        final Font metaCimke;
        final Font metaErtek;
        final Font szoveg;
        final Font fejlec;
        final Font helyiseg;
        final Font tabla;
        final Font tablaJobb;
        final Font tablaKozep;
        final Font kis;
        final Font keplet;
        final Font kiszCim;
        final Font kiszAr;
        final Font tetelCim;
        final Font tetelAr;
        final Font anyagFej;
        final Font anyag;
        final Font osszeg;
        final Font osszegJobb;
        final Font osszegVastag;
        final Font osszegVastagJobb;
        final Font brutto;
        final Font bruttoJobb;
        final Font lablec;
        final Font lablecOldal;
        final Font cegNev;
        final Font cegSor;

        private Betuk(BaseFont normal, BaseFont vastag, boolean unicode) {
            this.unicode = unicode;
            this.cim = new Font(vastag, 20, Font.NORMAL, SOTET);
            this.nev = new Font(vastag, 12, Font.NORMAL, NARANCS);
            this.cimke = new Font(normal, 8, Font.NORMAL, KOZEP);
            this.ertek = new Font(vastag, 11, Font.NORMAL, SOTET);
            this.metaCimke = new Font(normal, 7.5f, Font.NORMAL, KOZEP);
            this.metaErtek = new Font(normal, 8.5f, Font.NORMAL, KOZEP);
            this.szoveg = new Font(normal, 9.5f, Font.NORMAL, SOTET);
            this.fejlec = new Font(vastag, 9, Font.NORMAL, BaseColor.WHITE);
            this.helyiseg = new Font(vastag, 9.5f, Font.NORMAL, SOTET);
            this.tabla = new Font(normal, 9, Font.NORMAL, SOTET);
            this.tablaJobb = new Font(normal, 9, Font.NORMAL, SOTET);
            this.tablaKozep = new Font(normal, 9, Font.NORMAL, SOTET);
            this.kis = new Font(normal, 8, Font.NORMAL, KOZEP);
            this.keplet = new Font(normal, 8, Font.NORMAL, KOZEP);
            this.kiszCim = new Font(vastag, 10, Font.NORMAL, SOTET);
            this.kiszAr = new Font(vastag, 10, Font.NORMAL, SOTET);
            this.tetelCim = new Font(vastag, 11, Font.NORMAL, SOTET);
            this.tetelAr = new Font(vastag, 11, Font.NORMAL, NARANCS);
            this.anyagFej = new Font(vastag, 7.5f, Font.NORMAL, KOZEP);
            this.anyag = new Font(normal, 8, Font.NORMAL, KOZEP);
            this.osszeg = new Font(normal, 9, Font.NORMAL, SOTET);
            this.osszegJobb = new Font(normal, 9, Font.NORMAL, SOTET);
            this.osszegVastag = new Font(vastag, 9.5f, Font.NORMAL, SOTET);
            this.osszegVastagJobb = new Font(vastag, 9.5f, Font.NORMAL, SOTET);
            this.brutto = new Font(vastag, 11, Font.NORMAL, BaseColor.WHITE);
            this.bruttoJobb = new Font(vastag, 11, Font.NORMAL, BaseColor.WHITE);
            this.lablec = new Font(vastag, 8, Font.NORMAL, SOTET);
            this.lablecOldal = new Font(normal, 8, Font.NORMAL, KOZEP);
            this.cegNev = new Font(vastag, 10, Font.NORMAL, SOTET);
            this.cegSor = new Font(normal, 8, Font.NORMAL, KOZEP);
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

    private static final class Lablec extends PdfPageEventHelper {
        private final Betuk betuk;

        Lablec(Betuk betuk) {
            this.betuk = betuk;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float bal = document.left();
            float jobb = document.right();
            float y = 32f;
            cb.saveState();
            cb.setColorStroke(NARANCS);
            cb.setLineWidth(1.05f);
            cb.moveTo(bal, y);
            cb.lineTo(jobb, y);
            cb.stroke();
            cb.restoreState();
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase(betuk.t("BOROTA"), betuk.lablec), bal, 16f, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase(String.valueOf(writer.getPageNumber()), betuk.lablecOldal), jobb, 16f, 0);
        }
    }
}
