package MunkaKezeles.gipszarajanlat;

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
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Gipszkarton árajánlat Excel: vevői lap, belső kalkuláció, anyagok.
 * A számokat a kapott eredményből írja ki, nem számol újra.
 */
public final class GipszExcel {

    private static final String[] VEVOI_FEJLEC = {
        "Megnevezés", "Mennyiség", "Egység", "Egységár", "Összesen"
    };
    private static final String[] BELSO_FEJLEC = {
        "Helyiség", "Megnevezés", "Mennyiség", "Egység", "Óra/egység",
        "Magasság m", "Magasság szorzó", "Hordás m", "Távolság szorzó", "Alak szorzó",
        "Óra", "Óradíj", "Munkadíj", "Anyag", "Összesen", "Képlet"
    };
    private static final String[] ANYAG_FEJLEC = {
        "Helyiség", "Tétel", "Anyag név", "Egység", "Mennyiség", "Egységár", "Összesen"
    };

    private static final byte[] FEJLEC_SZIN = {(byte) 226, (byte) 230, (byte) 234};
    private static final byte[] HELYISEG_SZIN = {(byte) 214, (byte) 228, (byte) 240};
    private static final byte[] KISZALLAS_SZIN = {(byte) 255, (byte) 243, (byte) 214};
    private static final byte[] BRUTTO_SZIN = {(byte) 214, (byte) 233, (byte) 214};

    private GipszExcel() {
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
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Stilusok st = new Stilusok(wb);
            vevoi(wb, st, ajanlat, adat);
            belso(wb, st, ajanlat, adat);
            anyagok(wb, st, ajanlat, adat);
            String cim = ajanlat == null || ajanlat.nev == null || ajanlat.nev.isBlank() ? "Árajánlat" : ajanlat.nev.trim();
            wb.getProperties().getCoreProperties().setTitle(cim);
            wb.getProperties().getCoreProperties().setSubjectProperty("Gipszkarton árajánlat");
            wb.setActiveSheet(0);
            try (FileOutputStream out = new FileOutputStream(file)) {
                wb.write(out);
            }
        }
    }

    private static void vevoi(XSSFWorkbook wb, Stilusok st, GipszArajanlat ajanlat, Adat adat) {
        XSSFSheet sheet = wb.createSheet("Vevői");
        fulSzin(sheet, 47, 84, 150);
        lap(sheet, false);
        szelesseg(sheet, 42, 14, 12, 18, 18);

        int r = 0;
        r = cimSor(sheet, r, "Árajánlat", st.cim, 5);
        r = meta(sheet, r, "Ajánlat neve", ajanlat == null ? "" : ajanlat.nev, st.metaCimke, st.metaErtek);
        r = meta(sheet, r, "Megrendelő", ajanlat == null ? "" : ajanlat.megrendelo, st.metaCimke, st.metaErtek);
        r = meta(sheet, r, "Helyszín", ajanlat == null ? "" : ajanlat.helyszin, st.metaCimke, st.metaErtek);
        r = meta(sheet, r, "Dátum", datumSzoveg(ajanlat == null ? null : ajanlat.datum), st.metaCimke, st.metaErtek);
        int nap = ajanlat == null ? 0 : ajanlat.ervenyesNap;
        r = meta(sheet, r, "Érvényesség", ervenyesseg(ajanlat == null ? null : ajanlat.datum, nap), st.metaCimke, st.metaErtek);
        r++;

        int fejlecSor = r;
        r = fejlec(sheet, r, VEVOI_FEJLEC, st.fejlec);

        Map<String, List<GipszSorEredmeny>> csoportok = csoportosit(adat.sorok);
        for (Map.Entry<String, List<GipszSorEredmeny>> bejegyzes : csoportok.entrySet()) {
            if (helyisegFejlecKell(csoportok, bejegyzes.getKey())) {
                String felirat = bejegyzes.getKey().isEmpty() ? "—" : bejegyzes.getKey();
                r = helyisegSor(sheet, r, felirat, st.helyiseg, 5);
            }
            for (GipszSorEredmeny sor : bejegyzes.getValue()) {
                Row row = sheet.createRow(r);
                szovegCella(row, 0, sor.megnevezes, st.szoveg);
                szamCella(row, 1, sor.mennyiseg, st.mennyiseg);
                szovegCella(row, 2, sor.egyseg, st.kozep);
                szamCella(row, 3, sor.egysegar, st.penz);
                szamCella(row, 4, sor.osszesen, st.penz);
                r++;
            }
        }

        Row kiszallas = sheet.createRow(r);
        szovegCella(kiszallas, 0, "Kiszállás", st.kiszallasSzoveg);
        szovegCella(kiszallas, 1, adat.utazasKepletRovid, st.kiszallasKeplet);
        uresCella(kiszallas, 2, st.kiszallasKeplet);
        uresCella(kiszallas, 3, st.kiszallasKeplet);
        szamCella(kiszallas, 4, adat.utazasDij, st.kiszallasPenz);
        osszevon(sheet, r, 1, 3);
        if (adat.utazasKepletRovid.length() > 70) {
            kiszallas.setHeightInPoints(32f);
        }
        r += 2;

        r = osszegSor(sheet, r, "Anyag nettó", adat.anyagNetto, st.osszegCimke, st.osszegPenz);
        r = osszegSor(sheet, r, "Munkadíj nettó", adat.munkadijNetto, st.osszegCimke, st.osszegPenz);
        r = osszegSor(sheet, r, "Kiszállás", adat.utazasDij, st.osszegCimke, st.osszegPenz);
        r = osszegSor(sheet, r, kedvezmenyCimke(ajanlat), adat.kedvezmeny, st.osszegCimke, st.osszegPenz);
        r = osszegSor(sheet, r, "Nettó", adat.netto, st.osszegCimkeVastag, st.osszegPenzVastag);
        r = osszegSor(sheet, r, afaCimke(ajanlat), adat.afa, st.osszegCimke, st.osszegPenz);
        osszegSor(sheet, r, "Bruttó", adat.brutto, st.bruttoCimke, st.bruttoPenz);
        r += 2;

        String megjegyzes = megjegyzes(ajanlat);
        if (!megjegyzes.isBlank()) {
            Row fej = sheet.createRow(r);
            szovegCella(fej, 0, "Megjegyzés", st.metaCimke);
            osszevon(sheet, r, 0, 4);
            r++;
            Row szoveg = sheet.createRow(r);
            szovegCella(szoveg, 0, megjegyzes, st.megjegyzes);
            uresCella(szoveg, 1, st.megjegyzes);
            uresCella(szoveg, 2, st.megjegyzes);
            uresCella(szoveg, 3, st.megjegyzes);
            uresCella(szoveg, 4, st.megjegyzes);
            osszevon(sheet, r, 0, 4);
            int sorok = 1 + megjegyzes.length() / 90;
            for (int i = 0; i < megjegyzes.length(); i++) {
                if (megjegyzes.charAt(i) == '\n') {
                    sorok++;
                }
            }
            szoveg.setHeightInPoints(Math.min(120f, sorok * 16f));
        }

        sheet.createFreezePane(0, fejlecSor + 1);
        sheet.setRepeatingRows(new CellRangeAddress(fejlecSor, fejlecSor, 0, 4));
    }

    private static void belso(XSSFWorkbook wb, Stilusok st, GipszArajanlat ajanlat, Adat adat) {
        XSSFSheet sheet = wb.createSheet("Belső");
        fulSzin(sheet, 196, 122, 48);
        lap(sheet, true);
        szelesseg(sheet, 18, 32, 12, 10, 13, 12, 14, 12, 14, 12, 10, 14, 14, 14, 14, 62);

        int r = 0;
        r = cimSor(sheet, r, "Belső kalkuláció", st.cim, BELSO_FEJLEC.length);
        if (ajanlat != null && ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            r = cimSor(sheet, r, ajanlat.nev.trim(), st.alcim, BELSO_FEJLEC.length);
        }
        r++;
        int fejlecSor = r;
        r = fejlec(sheet, r, BELSO_FEJLEC, st.fejlec);

        for (GipszSorEredmeny sor : adat.sorok) {
            if (sor == null) {
                continue;
            }
            Row row = sheet.createRow(r);
            szovegCella(row, 0, sor.helyiseg, st.szoveg);
            szovegCella(row, 1, sor.megnevezes, st.szoveg);
            szamCella(row, 2, sor.mennyiseg, st.mennyiseg);
            szovegCella(row, 3, sor.egyseg, st.kozep);
            szamCella(row, 4, sor.oraPerEgyseg, st.szorzo);
            szamCella(row, 5, sor.magassagM, st.szorzo);
            szamCella(row, 6, sor.magassagSzorzo, st.szorzo);
            szamCella(row, 7, sor.tavolsagM, st.szorzo);
            szamCella(row, 8, sor.tavolsagSzorzo, st.szorzo);
            szamCella(row, 9, sor.alakSzorzo, st.szorzo);
            szamCella(row, 10, sor.ora, st.szorzo);
            szamCella(row, 11, sor.oradij, st.penz);
            szamCella(row, 12, sor.munkadij, st.penz);
            szamCella(row, 13, sor.anyag, st.penz);
            szamCella(row, 14, sor.osszesen, st.penz);
            szovegCella(row, 15, sor.keplet, st.keplet);
            kepletMagassag(row, sor.keplet);
            r++;
        }

        Row kiszallas = sheet.createRow(r);
        uresCella(kiszallas, 0, st.kiszallasSzoveg);
        szovegCella(kiszallas, 1, "Kiszállás", st.kiszallasSzoveg);
        szamCella(kiszallas, 2, adat.utazasKm, st.kiszallasMennyiseg);
        szovegCella(kiszallas, 3, "km", st.kiszallasKozep);
        uresCella(kiszallas, 4, st.kiszallasSzoveg);
        uresCella(kiszallas, 5, st.kiszallasSzoveg);
        uresCella(kiszallas, 6, st.kiszallasSzoveg);
        uresCella(kiszallas, 7, st.kiszallasSzoveg);
        uresCella(kiszallas, 8, st.kiszallasSzoveg);
        uresCella(kiszallas, 9, st.kiszallasSzoveg);
        szamCella(kiszallas, 10, adat.utazasOra, st.kiszallasSzorzo);
        szamCella(kiszallas, 11, adat.oradij, st.kiszallasPenz);
        szamCella(kiszallas, 12, adat.utazasDij, st.kiszallasPenz);
        uresCella(kiszallas, 13, st.kiszallasSzoveg);
        szamCella(kiszallas, 14, adat.utazasDij, st.kiszallasPenz);
        szovegCella(kiszallas, 15, adat.utazasKeplet, st.kiszallasKeplet);
        kepletMagassag(kiszallas, adat.utazasKeplet);

        sheet.createFreezePane(0, fejlecSor + 1);
        sheet.setRepeatingRows(new CellRangeAddress(fejlecSor, fejlecSor, 0, BELSO_FEJLEC.length - 1));
    }

    private static void anyagok(XSSFWorkbook wb, Stilusok st, GipszArajanlat ajanlat, Adat adat) {
        XSSFSheet sheet = wb.createSheet("Anyagok");
        fulSzin(sheet, 70, 130, 80);
        lap(sheet, false);
        szelesseg(sheet, 20, 34, 34, 12, 14, 16, 16);

        int r = 0;
        r = cimSor(sheet, r, "Anyagok", st.cim, ANYAG_FEJLEC.length);
        if (ajanlat != null && ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            r = cimSor(sheet, r, ajanlat.nev.trim(), st.alcim, ANYAG_FEJLEC.length);
        }
        r++;
        int fejlecSor = r;
        r = fejlec(sheet, r, ANYAG_FEJLEC, st.fejlec);

        for (GipszSorEredmeny sor : adat.sorok) {
            if (sor == null || sor.anyagSorok == null) {
                continue;
            }
            for (GipszAnyagSor anyag : sor.anyagSorok) {
                if (anyag == null) {
                    continue;
                }
                Row row = sheet.createRow(r);
                szovegCella(row, 0, sor.helyiseg, st.szoveg);
                szovegCella(row, 1, sor.megnevezes, st.szoveg);
                szovegCella(row, 2, anyag.nev, st.szoveg);
                szovegCella(row, 3, anyag.egyseg, st.kozep);
                szamCella(row, 4, anyag.mennyiseg, st.mennyiseg);
                szamCella(row, 5, anyag.egysegar, st.penz);
                szamCella(row, 6, anyag.osszesen, st.penz);
                r++;
            }
        }

        sheet.createFreezePane(0, fejlecSor + 1);
        sheet.setRepeatingRows(new CellRangeAddress(fejlecSor, fejlecSor, 0, ANYAG_FEJLEC.length - 1));
    }

    private static void lap(XSSFSheet sheet, boolean fekvo) {
        PrintSetup nyomtatas = sheet.getPrintSetup();
        nyomtatas.setPaperSize(PrintSetup.A4_PAPERSIZE);
        nyomtatas.setLandscape(fekvo);
        nyomtatas.setFitWidth((short) 1);
        nyomtatas.setFitHeight((short) 0);
        sheet.setFitToPage(true);
        sheet.setMargin(PageMargin.LEFT, 0.5);
        sheet.setMargin(PageMargin.RIGHT, 0.5);
        sheet.setMargin(PageMargin.TOP, 0.6);
        sheet.setMargin(PageMargin.BOTTOM, 0.6);
    }

    private static void fulSzin(XSSFSheet sheet, int r, int g, int b) {
        sheet.setTabColor(new XSSFColor(new byte[]{(byte) r, (byte) g, (byte) b}, null));
    }

    private static void szelesseg(Sheet sheet, int... karakter) {
        for (int i = 0; i < karakter.length; i++) {
            sheet.setColumnWidth(i, karakter[i] * 256);
        }
    }

    private static int cimSor(Sheet sheet, int rowIdx, String cim, CellStyle stilus, int oszlopok) {
        Row row = sheet.createRow(rowIdx);
        row.setHeightInPoints(28f);
        szovegCella(row, 0, cim, stilus);
        for (int i = 1; i < oszlopok; i++) {
            uresCella(row, i, stilus);
        }
        osszevon(sheet, rowIdx, 0, oszlopok - 1);
        return rowIdx + 1;
    }

    private static int meta(Sheet sheet, int rowIdx, String cimke, String ertek, CellStyle cimkeSt, CellStyle ertekSt) {
        Row row = sheet.createRow(rowIdx);
        szovegCella(row, 0, cimke, cimkeSt);
        szovegCella(row, 1, ertek, ertekSt);
        uresCella(row, 2, ertekSt);
        uresCella(row, 3, ertekSt);
        uresCella(row, 4, ertekSt);
        osszevon(sheet, rowIdx, 1, 4);
        return rowIdx + 1;
    }

    private static int fejlec(Sheet sheet, int rowIdx, String[] oszlopok, CellStyle stilus) {
        Row row = sheet.createRow(rowIdx);
        row.setHeightInPoints(oszlopok.length > 8 ? 32f : 20f);
        for (int i = 0; i < oszlopok.length; i++) {
            szovegCella(row, i, oszlopok[i], stilus);
        }
        return rowIdx + 1;
    }

    private static int helyisegSor(Sheet sheet, int rowIdx, String nev, CellStyle stilus, int oszlopok) {
        Row row = sheet.createRow(rowIdx);
        szovegCella(row, 0, nev, stilus);
        for (int i = 1; i < oszlopok; i++) {
            uresCella(row, i, stilus);
        }
        osszevon(sheet, rowIdx, 0, oszlopok - 1);
        return rowIdx + 1;
    }

    private static int osszegSor(Sheet sheet, int rowIdx, String cimke, double ertek, CellStyle cimkeSt, CellStyle penzSt) {
        Row row = sheet.createRow(rowIdx);
        szovegCella(row, 0, cimke, cimkeSt);
        uresCella(row, 1, cimkeSt);
        uresCella(row, 2, cimkeSt);
        uresCella(row, 3, cimkeSt);
        szamCella(row, 4, ertek, penzSt);
        osszevon(sheet, rowIdx, 0, 3);
        return rowIdx + 1;
    }

    private static void osszevon(Sheet sheet, int row, int tol, int ig) {
        if (ig > tol) {
            sheet.addMergedRegion(new CellRangeAddress(row, row, tol, ig));
        }
    }

    private static void szovegCella(Row row, int col, String ertek, CellStyle stilus) {
        Cell cella = row.createCell(col);
        cella.setCellValue(ertek == null ? "" : ertek);
        if (stilus != null) {
            cella.setCellStyle(stilus);
        }
    }

    private static void szamCella(Row row, int col, double ertek, CellStyle stilus) {
        Cell cella = row.createCell(col);
        cella.setCellValue(tiszta(ertek));
        if (stilus != null) {
            cella.setCellStyle(stilus);
        }
    }

    private static void uresCella(Row row, int col, CellStyle stilus) {
        Cell cella = row.createCell(col);
        if (stilus != null) {
            cella.setCellStyle(stilus);
        }
    }

    private static void kepletMagassag(Row row, String keplet) {
        if (keplet == null || keplet.isEmpty()) {
            return;
        }
        int sorok = 1;
        int hossz = 0;
        for (int i = 0; i < keplet.length(); i++) {
            if (keplet.charAt(i) == '\n' || hossz >= 70) {
                sorok++;
                hossz = 0;
            } else {
                hossz++;
            }
        }
        if (sorok > 1) {
            row.setHeightInPoints(Math.min(6, sorok) * 15f);
        }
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
        final double utazasKm;
        final double utazasOra;
        final double utazasDij;
        final double kedvezmeny;
        final double netto;
        final double afa;
        final double brutto;
        final double oradij;
        final String utazasKeplet;
        final String utazasKepletRovid;

        Adat(GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas) {
            double anyag = 0;
            double munka = 0;
            double km = 0;
            double ora = 0;
            double utazas = 0;
            double kedv = 0;
            double net = 0;
            double ado = 0;
            double bru = 0;
            double dij = 0;
            String keplet = "";
            List<GipszSorEredmeny> lista = new ArrayList<GipszSorEredmeny>();
            if (eredmeny != null) {
                if (eredmeny.sorok != null) {
                    lista = eredmeny.sorok;
                }
                anyag = tiszta(eredmeny.anyagNetto);
                munka = tiszta(eredmeny.munkadijNetto);
                km = tiszta(eredmeny.utazasKm);
                ora = tiszta(eredmeny.utazasOra);
                utazas = tiszta(eredmeny.utazasDij);
                kedv = tiszta(eredmeny.kedvezmeny);
                net = tiszta(eredmeny.netto);
                ado = tiszta(eredmeny.afa);
                bru = tiszta(eredmeny.brutto);
                dij = tiszta(eredmeny.oradij);
                keplet = eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet.trim();
            }
            if (keplet.isEmpty()) {
                keplet = sebessegSzoveg(beallitas);
            }
            this.sorok = lista;
            this.anyagNetto = anyag;
            this.munkadijNetto = munka;
            this.utazasKm = km;
            this.utazasOra = ora;
            this.utazasDij = utazas;
            this.kedvezmeny = kedv;
            this.netto = net;
            this.afa = ado;
            this.brutto = bru;
            this.oradij = dij;
            this.utazasKeplet = keplet;
            this.utazasKepletRovid = rovid(keplet);
        }
    }

    private static final class Stilusok {
        final CellStyle cim;
        final CellStyle alcim;
        final CellStyle metaCimke;
        final CellStyle metaErtek;
        final CellStyle fejlec;
        final CellStyle helyiseg;
        final CellStyle szoveg;
        final CellStyle kozep;
        final CellStyle mennyiseg;
        final CellStyle penz;
        final CellStyle szorzo;
        final CellStyle keplet;
        final CellStyle kiszallasSzoveg;
        final CellStyle kiszallasKozep;
        final CellStyle kiszallasMennyiseg;
        final CellStyle kiszallasPenz;
        final CellStyle kiszallasSzorzo;
        final CellStyle kiszallasKeplet;
        final CellStyle osszegCimke;
        final CellStyle osszegPenz;
        final CellStyle osszegCimkeVastag;
        final CellStyle osszegPenzVastag;
        final CellStyle bruttoCimke;
        final CellStyle bruttoPenz;
        final CellStyle megjegyzes;

        Stilusok(XSSFWorkbook wb) {
            DataFormat df = wb.createDataFormat();
            short penzFmt = df.getFormat("#,##0.## \"Ft\"");
            short mennyFmt = df.getFormat("#,##0.##");
            short szorzoFmt = df.getFormat("0.00");

            XSSFFont cimFont = betu(wb, true, (short) 18);
            cimFont.setColor(new XSSFColor(new byte[]{25, 48, 82}, null));
            XSSFFont alcimFont = betu(wb, true, (short) 12);
            alcimFont.setColor(new XSSFColor(new byte[]{25, 48, 82}, null));
            XSSFFont vastag = betu(wb, true, (short) 10);
            XSSFFont normal = betu(wb, false, (short) 10);
            XSSFFont fejFont = betu(wb, true, (short) 9);
            XSSFFont kis = betu(wb, false, (short) 9);

            cim = wb.createCellStyle();
            cim.setFont(cimFont);
            cim.setVerticalAlignment(VerticalAlignment.CENTER);

            alcim = wb.createCellStyle();
            alcim.setFont(alcimFont);
            alcim.setVerticalAlignment(VerticalAlignment.CENTER);

            metaCimke = wb.createCellStyle();
            metaCimke.setFont(vastag);
            metaCimke.setVerticalAlignment(VerticalAlignment.CENTER);

            metaErtek = wb.createCellStyle();
            metaErtek.setFont(normal);
            metaErtek.setVerticalAlignment(VerticalAlignment.CENTER);

            fejlec = keretes(wb, fejFont, HorizontalAlignment.CENTER, FEJLEC_SZIN, (short) 0, true);

            helyiseg = keretes(wb, vastag, HorizontalAlignment.LEFT, HELYISEG_SZIN, (short) 0, false);
            XSSFFont helyFont = betu(wb, true, (short) 10);
            helyFont.setColor(new XSSFColor(new byte[]{25, 48, 82}, null));
            helyiseg.setFont(helyFont);

            szoveg = keretes(wb, normal, HorizontalAlignment.LEFT, null, (short) 0, true);
            kozep = keretes(wb, normal, HorizontalAlignment.CENTER, null, (short) 0, false);
            mennyiseg = keretes(wb, normal, HorizontalAlignment.RIGHT, null, mennyFmt, false);
            penz = keretes(wb, normal, HorizontalAlignment.RIGHT, null, penzFmt, false);
            szorzo = keretes(wb, normal, HorizontalAlignment.RIGHT, null, szorzoFmt, false);
            keplet = keretes(wb, kis, HorizontalAlignment.LEFT, null, (short) 0, true);

            XSSFFont kiszFont = betu(wb, true, (short) 10);
            kiszallasSzoveg = keretes(wb, kiszFont, HorizontalAlignment.LEFT, KISZALLAS_SZIN, (short) 0, true);
            kiszallasKozep = keretes(wb, normal, HorizontalAlignment.CENTER, KISZALLAS_SZIN, (short) 0, false);
            kiszallasMennyiseg = keretes(wb, normal, HorizontalAlignment.RIGHT, KISZALLAS_SZIN, mennyFmt, false);
            kiszallasPenz = keretes(wb, vastag, HorizontalAlignment.RIGHT, KISZALLAS_SZIN, penzFmt, false);
            kiszallasSzorzo = keretes(wb, normal, HorizontalAlignment.RIGHT, KISZALLAS_SZIN, szorzoFmt, false);
            kiszallasKeplet = keretes(wb, kis, HorizontalAlignment.LEFT, KISZALLAS_SZIN, (short) 0, true);

            osszegCimke = keretes(wb, normal, HorizontalAlignment.LEFT, null, (short) 0, false);
            osszegPenz = keretes(wb, normal, HorizontalAlignment.RIGHT, null, penzFmt, false);
            osszegCimkeVastag = keretes(wb, vastag, HorizontalAlignment.LEFT, null, (short) 0, false);
            osszegPenzVastag = keretes(wb, vastag, HorizontalAlignment.RIGHT, null, penzFmt, false);
            bruttoCimke = keretes(wb, vastag, HorizontalAlignment.LEFT, BRUTTO_SZIN, (short) 0, false);
            bruttoPenz = keretes(wb, vastag, HorizontalAlignment.RIGHT, BRUTTO_SZIN, penzFmt, false);

            megjegyzes = wb.createCellStyle();
            megjegyzes.setFont(normal);
            megjegyzes.setWrapText(true);
            megjegyzes.setVerticalAlignment(VerticalAlignment.TOP);
        }

        private static XSSFFont betu(XSSFWorkbook wb, boolean vastag, short pont) {
            XSSFFont font = wb.createFont();
            font.setFontName("Calibri");
            font.setBold(vastag);
            font.setFontHeightInPoints(pont);
            return font;
        }

        private static CellStyle keretes(XSSFWorkbook wb, XSSFFont font, HorizontalAlignment align, byte[] rgb, short formatum, boolean tores) {
            XSSFCellStyle st = wb.createCellStyle();
            st.setFont(font);
            st.setAlignment(align);
            st.setVerticalAlignment(VerticalAlignment.CENTER);
            st.setBorderBottom(BorderStyle.THIN);
            st.setBorderTop(BorderStyle.THIN);
            st.setBorderLeft(BorderStyle.THIN);
            st.setBorderRight(BorderStyle.THIN);
            st.setBottomBorderColor(IndexedColors.GREY_40_PERCENT.getIndex());
            st.setTopBorderColor(IndexedColors.GREY_40_PERCENT.getIndex());
            st.setLeftBorderColor(IndexedColors.GREY_40_PERCENT.getIndex());
            st.setRightBorderColor(IndexedColors.GREY_40_PERCENT.getIndex());
            st.setWrapText(tores);
            if (formatum != 0) {
                st.setDataFormat(formatum);
            }
            if (rgb != null) {
                st.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                st.setFillForegroundColor(new XSSFColor(rgb, null));
            }
            return st;
        }
    }
}
