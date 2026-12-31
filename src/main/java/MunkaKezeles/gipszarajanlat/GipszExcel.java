package MunkaKezeles.gipszarajanlat;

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
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Footer;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Gipszkarton árajánlat Excel: vevői lap, belső kalkuláció, anyagok.
 * A számokat a kapott eredményből írja ki, nem számol újra.
 */
public final class GipszExcel {

    private static final String[] VEVOI_FEJLEC = {
        "Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Munkadíj egységár", "Összesen"
    };
    private static final String[] BELSO_FEJLEC = {
        "Helyiség", "Megnevezés", "Mennyiség", "Egység", "Óra/egység",
        "Magasság m", "Magasság szorzó", "Vízszintes m", "Vízszintes szorzó", "Emelet", "Emelet szorzó", "Alak szorzó",
        "Óra", "Óradíj", "Munkadíj", "Anyag", "Összesen", "Képlet"
    };
    private static final String[] ANYAG_FEJLEC = {
        "Helyiség", "Tétel", "Anyag név", "Egység", "Mennyiség", "Egységár", "Összesen"
    };
    private static final int IGAZ_BAL = 0;
    private static final int IGAZ_KOZEP = 1;
    private static final int IGAZ_JOBB = 2;
    private static final int[] BELSO_IGAZ = {
        IGAZ_BAL, IGAZ_BAL, IGAZ_JOBB, IGAZ_KOZEP, IGAZ_JOBB,
        IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB,
        IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB, IGAZ_BAL
    };
    private static final int[] ANYAG_IGAZ = {
        IGAZ_BAL, IGAZ_BAL, IGAZ_BAL, IGAZ_KOZEP, IGAZ_JOBB, IGAZ_JOBB, IGAZ_JOBB
    };

    private static final byte[] NARANCS = {(byte) 232, 106, 23};
    private static final byte[] VILAGOS_NARANCS = {(byte) 255, (byte) 244, (byte) 236};
    private static final byte[] SOTET = {58, 58, 58};
    private static final byte[] KOZEP = {110, 110, 110};
    private static final byte[] HAJSZAL = {(byte) 228, (byte) 228, (byte) 228};
    private static final byte[] SAV = {(byte) 247, (byte) 247, (byte) 247};

    private static final int EMU_MM = 36000;
    private static final int V_UTOLSO = 6;

    private static final ThreadLocal<GipszArajanlat> KIMENET = new ThreadLocal<>();

    private GipszExcel() {
    }

    public static void ment(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas, File file) throws Exception {
        String euroHiba = GipszEuroKimenet.ellenorzes(ajanlat);
        if (!euroHiba.isEmpty()) {
            throw new IllegalArgumentException(euroHiba);
        }
        if (file == null) {
            throw new IllegalArgumentException("Hiányzó célfájl.");
        }
        File szulo = file.getParentFile();
        if (szulo != null && !szulo.isDirectory() && !szulo.mkdirs()) {
            throw new IOException("A célmappa nem hozható létre: " + szulo.getAbsolutePath());
        }
        Adat adat = new Adat(eredmeny, beallitas);
        byte[] logo = logoBajtok();
        KIMENET.set(ajanlat);
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Stilusok st = new Stilusok(wb, GipszEuroKimenet.aktiv(ajanlat));
            vevoi(wb, st, ajanlat, adat, logo);
            anyagok(wb, st, ajanlat, adat);
            String cim = ajanlat == null || ajanlat.nev == null || ajanlat.nev.isBlank() ? "Árajánlat" : ajanlat.nev.trim();
            wb.getProperties().getCoreProperties().setTitle(cim);
            wb.getProperties().getCoreProperties().setSubjectProperty("Gipszkarton árajánlat");
            wb.setActiveSheet(0);
            try (FileOutputStream out = new FileOutputStream(file)) {
                wb.write(out);
            }
        } finally {
            KIMENET.remove();
        }
    }

    private static void vevoi(XSSFWorkbook wb, Stilusok st, GipszArajanlat ajanlat, Adat adat, byte[] logo) {
        XSSFSheet sheet = wb.createSheet("Vevői");
        fulSzin(sheet, NARANCS);
        lap(sheet, true);
        boolean anyagOszlop = adat.anyagKedvezmenyOszlop;
        boolean munkaOszlop = adat.munkaKedvezmenyOszlop;
        int extra = (anyagOszlop ? 1 : 0) + (munkaOszlop ? 1 : 0);
        int utolso = V_UTOLSO + extra;
        if (extra == 2) {
            szelesseg(sheet, 16, 12, 10, 9, 14, 16, 18, 18, 14);
        } else if (extra == 1) {
            szelesseg(sheet, 16, 14, 11, 10, 16, 18, 22, 14);
        } else {
            szelesseg(sheet, 18, 16, 12, 10, 18, 20, 16);
        }
        boolean vanLogo = logo != null && logo.length > 0;
        int tol = vanLogo ? 1 : 0;

        String nev = ajanlat == null || ajanlat.nev == null ? "" : ajanlat.nev.trim();
        String datum = fejlecJobb(ajanlat);

        Row cim = sheet.createRow(0);
        cim.setHeightInPoints(vanLogo ? 34f : 28f);
        String dokumentum = ajanlat == null ? "Árajánlat" : ajanlat.dokumentumCim();
        sav(cim, tol, utolso, dokumentum, st.cim);

        Row alcim = sheet.createRow(1);
        alcim.setHeightInPoints(vanLogo ? 22f : 18f);
        sav(alcim, tol, utolso, nev, st.alcim);
        magassag(alcim, nev, 70);

        Row jobb = sheet.createRow(2);
        jobb.setHeightInPoints(vanLogo ? 26f : 20f);
        if (vanLogo) {
            uresCella(jobb, 0, st.vonalJobb);
            sav(jobb, 1, utolso, datum, st.vonalJobb);
        } else {
            sav(jobb, 0, utolso, datum, st.vonalJobb);
        }
        if (vanLogo) {
            logoBeszur(sheet, logo);
        }

        int r = cegSorok(sheet, 3, st, utolso);
        r++;
        Row cimkek = sheet.createRow(r);
        cimkek.setHeightInPoints(15f);
        sav(cimkek, 0, 2, "Megrendelő", st.metaCimke);
        sav(cimkek, 3, utolso, "Helyszín", st.metaCimke);
        r++;
        String megrendelo = ajanlat == null || ajanlat.megrendelo == null ? "" : ajanlat.megrendelo;
        String helyszin = ajanlat == null || ajanlat.helyszin == null ? "" : ajanlat.helyszin;
        Row ertekek = sheet.createRow(r);
        ertekek.setHeightInPoints(20f);
        sav(ertekek, 0, 2, megrendelo, st.metaErtek);
        sav(ertekek, 3, utolso, helyszin, st.metaErtek);
        magassag(ertekek, megrendelo, 58);
        magassag(ertekek, helyszin, 48);
        r++;
        if (ajanlat != null && ajanlat.lift) {
            Row lift = sheet.createRow(r);
            lift.setHeightInPoints(18f);
            sav(lift, 0, utolso, "Lift", st.metaErtek);
            r++;
        }
        String euroMegjegyzes = GipszEuroKimenet.megjegyzes(ajanlat);
        if (!euroMegjegyzes.isEmpty()) {
            Row euro = sheet.createRow(r);
            euro.setHeightInPoints(18f);
            sav(euro, 0, utolso, euroMegjegyzes, st.metaErtek);
            r++;
        }
        r++;

        int fejlecSor = r;
        r = vevoiFejlec(sheet, r, st, anyagOszlop, munkaOszlop);

        Map<String, List<GipszSorEredmeny>> csoportok = csoportosit(adat.sorok);
        boolean feher = true;
        boolean volt = false;
        for (Map.Entry<String, List<GipszSorEredmeny>> bejegyzes : csoportok.entrySet()) {
            if (helyisegFejlecKell(csoportok, bejegyzes.getKey())) {
                String felirat = bejegyzes.getKey().isEmpty() ? "—" : bejegyzes.getKey();
                Row hely = sheet.createRow(r);
                hely.setHeightInPoints(20f);
                sav(hely, 0, utolso, felirat, st.helyiseg);
                r++;
            }
            for (GipszSorEredmeny sor : GipszVevoiOsszevon.osszevonHelyisegenBelul(bejegyzes.getValue())) {
                volt = true;
                boolean savos = !feher;
                feher = !feher;
                Row row = sheet.createRow(r);
                row.setHeightInPoints(20f);
                CellStyle szoveg = savos ? st.szovegSav : st.szoveg;
                CellStyle kozep = savos ? st.kozepSav : st.kozep;
                CellStyle menny = savos ? st.mennySav : st.menny;
                CellStyle penz = savos ? st.penzSav : st.penz;
                String vevoiNev = GipszVevoiOsszevon.vevoiNev(sor);
                vevoiSor(sheet, r, vevoiNev, sor.mennyiseg, sor.egyseg,
                        GipszVevoiOsszevon.anyagEgyseg(sor), GipszVevoiOsszevon.munkaEgyseg(sor),
                        sor.osszesen, anyagOszlop, munkaOszlop, GipszSzamitas.sorKedvezmenyElter(sor),
                        sor.kedvezmenyesAnyagEgyseg, sor.kedvezmenyesMunkaEgyseg,
                        szoveg, kozep, menny, penz);
                magassag(row, vevoiNev, 46);
                r++;
            }
        }
        if (adat.hulladekElszallitas) {
            volt = true;
            double munka = adat.pakolasDij + adat.elszallitasDij;
            double osszesen = adat.kontenerDij + munka;
            double kedvAnyag = GipszSzamitas.kedvezmenyesEgysegar(adat.kontenerDij, GipszSzamitas.anyagKedvezmenySzazalek(ajanlat));
            double kedvMunka = GipszSzamitas.kedvezmenyesEgysegar(munka, GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat));
            boolean elter = Math.abs(osszesen - (kedvAnyag + kedvMunka)) >= 1d;
            Row row = sheet.createRow(r);
            row.setHeightInPoints(20f);
            vevoiSor(sheet, r, "Keletkezett hulladék elszállítása", 1, "db",
                    adat.kontenerDij, munka, osszesen, anyagOszlop, munkaOszlop, elter,
                    kedvAnyag, kedvMunka, st.szoveg, st.kozep, st.menny, st.penz);
            r++;
        }
        if (!volt) {
            Row ures = sheet.createRow(r);
            ures.setHeightInPoints(20f);
            sav(ures, 0, utolso, "Nincs tétel.", st.kis);
            r++;
        }

        r++;
        r = osszegSor(sheet, r, "Anyag nettó", adat.anyagNetto, st.osszegCimke, st.osszegPenz, false, utolso);
        r = osszegSor(sheet, r, "Munkadíj", adat.munkadijNetto, st.osszegCimke, st.osszegPenz, false, utolso);
        if (GipszSzamitas.kedvezmenyFtLatszik(adat.anyagKedvezmeny)) {
            r = osszegSor(sheet, r, kedvezmenyCimke("Anyag kedvezmény", GipszSzamitas.anyagKedvezmenySzazalek(ajanlat)),
                    adat.anyagKedvezmeny, st.osszegCimke, st.osszegPenz, false, utolso);
        }
        if (GipszSzamitas.kedvezmenyFtLatszik(adat.munkadijKedvezmeny)) {
            r = osszegSor(sheet, r, kedvezmenyCimke("Munkadíj kedvezmény", GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat)),
                    adat.munkadijKedvezmeny, st.osszegCimke, st.osszegPenz, false, utolso);
        }
        r = osszegSor(sheet, r, "Nettó", adat.netto, st.osszegCimkeVastag, st.osszegPenzVastag, false, utolso);
        r = osszegSor(sheet, r, afaCimke(ajanlat), adat.afa, st.osszegCimkeVastag, st.osszegPenzVastag, false, utolso);
        r = osszegSor(sheet, r, "Bruttó", adat.brutto, st.bruttoCimke, st.bruttoPenz, true, utolso);
        r++;

        String megjegyzes = megjegyzes(ajanlat);
        if (!megjegyzes.isBlank()) {
            Row fej = sheet.createRow(r);
            fej.setHeightInPoints(16f);
            sav(fej, 0, utolso, "Megjegyzés", st.metaCimke);
            r++;
            Row szoveg = sheet.createRow(r);
            szoveg.setHeightInPoints(20f);
            sav(szoveg, 0, utolso, megjegyzes, st.megjegyzes);
            magassag(szoveg, megjegyzes, 100);
            r++;
        }

        sheet.createFreezePane(0, fejlecSor + 1);
        sheet.setRepeatingRows(new CellRangeAddress(fejlecSor, fejlecSor, 0, utolso));
        nyomtatasiTerulet(sheet, r - 1);
    }

    private static void belso(XSSFWorkbook wb, Stilusok st, GipszArajanlat ajanlat, Adat adat) {
        XSSFSheet sheet = wb.createSheet("Belső");
        fulSzin(sheet, SOTET);
        lap(sheet, true);
        szelesseg(sheet, 18, 32, 12, 10, 13, 12, 14, 12, 14, 10, 14, 12, 10, 14, 14, 14, 14, 62);
        int utolso = BELSO_FEJLEC.length - 1;

        int r = 0;
        Row ceg = sheet.createRow(r);
        ceg.setHeightInPoints(16f);
        sav(ceg, 0, utolso, GipszCegAdat.ROVID, st.cegSor);
        r++;
        Row cim = sheet.createRow(r);
        cim.setHeightInPoints(24f);
        sav(cim, 0, utolso, "BOROTA — belső kalkuláció", st.belsoCim);
        r++;
        if (ajanlat != null && ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            Row nev = sheet.createRow(r);
            nev.setHeightInPoints(18f);
            sav(nev, 0, utolso, ajanlat.nev.trim(), st.belsoNev);
            r++;
        }
        r++;

        int fejlecSor = r;
        r = fejlec(sheet, r, BELSO_FEJLEC, BELSO_IGAZ, st);

        boolean volt = false;
        for (GipszSorEredmeny sor : adat.belsoSorok) {
            if (sor == null) {
                continue;
            }
            volt = true;
            Row row = sheet.createRow(r);
            szovegCella(row, 0, sor.helyiseg, st.szoveg);
            szovegCella(row, 1, sor.megnevezes, st.szoveg);
            szamCella(row, 2, sor.mennyiseg, st.menny);
            szovegCella(row, 3, sor.egyseg, st.kozep);
            szamCella(row, 4, sor.oraPerEgyseg, st.menny);
            szamCella(row, 5, sor.magassagM, st.menny);
            szamCella(row, 6, sor.magassagSzorzo, st.menny);
            szamCella(row, 7, sor.tavolsagM, st.menny);
            szamCella(row, 8, sor.tavolsagSzorzo, st.menny);
            szamCella(row, 9, sor.emelet, st.menny);
            szamCella(row, 10, sor.emeletSzorzo, st.menny);
            szamCella(row, 11, sor.alakSzorzo, st.menny);
            szamCella(row, 12, sor.ora, st.menny);
            penzCella(row, 13, sor.oradij, st.penz);
            penzCella(row, 14, sor.munkadij, st.penz);
            penzCella(row, 15, sor.anyag, st.penz);
            penzCella(row, 16, sor.osszesen, st.penz);
            szovegCella(row, 17, sor.keplet, st.keplet);
            kepletMagassag(row, sor.keplet);
            r++;
        }
        if (!volt) {
            Row ures = sheet.createRow(r);
            sav(ures, 0, utolso, "Nincs tétel.", st.kis);
            r++;
        }

        Row kiszallas = sheet.createRow(r);
        kiszallas.setHeightInPoints(36f);
        szovegCella(kiszallas, 0, "Beépített kiszállás", st.kiSzoveg);
        String keplet = adat.utazasKeplet == null ? "" : adat.utazasKeplet;
        szovegCella(kiszallas, 1, keplet, st.kiKeplet);
        for (int oszlop = 2; oszlop <= utolso; oszlop++) {
            uresCella(kiszallas, oszlop, st.kiSzoveg);
        }
        osszevon(sheet, r, 1, utolso);
        kepletMagassag(kiszallas, keplet);
        r++;

        sheet.createFreezePane(0, fejlecSor + 1);
        sheet.setRepeatingRows(new CellRangeAddress(fejlecSor, fejlecSor, 0, utolso));
        nyomtatasiTerulet(sheet, r - 1);
    }

    private static void anyagok(XSSFWorkbook wb, Stilusok st, GipszArajanlat ajanlat, Adat adat) {
        XSSFSheet sheet = wb.createSheet("Anyagok");
        fulSzin(sheet, KOZEP);
        lap(sheet, true);
        szelesseg(sheet, 22, 34, 36, 12, 14, 16, 18);
        int utolso = ANYAG_FEJLEC.length - 1;

        int r = 0;
        Row ceg = sheet.createRow(r);
        ceg.setHeightInPoints(16f);
        sav(ceg, 0, utolso, GipszCegAdat.ROVID, st.cegSor);
        r++;
        Row cim = sheet.createRow(r);
        cim.setHeightInPoints(24f);
        sav(cim, 0, utolso, "Anyagok", st.belsoCim);
        r++;
        if (ajanlat != null && ajanlat.nev != null && !ajanlat.nev.isBlank()) {
            Row nev = sheet.createRow(r);
            nev.setHeightInPoints(18f);
            sav(nev, 0, utolso, ajanlat.nev.trim(), st.belsoNev);
            r++;
        }
        String euroMegjegyzes = GipszEuroKimenet.megjegyzes(ajanlat);
        if (!euroMegjegyzes.isEmpty()) {
            Row euro = sheet.createRow(r);
            euro.setHeightInPoints(18f);
            sav(euro, 0, utolso, euroMegjegyzes, st.metaErtek);
            r++;
        }
        r++;

        int fejlecSor = r;
        r = fejlec(sheet, r, ANYAG_FEJLEC, ANYAG_IGAZ, st);

        boolean feher = true;
        boolean volt = false;
        for (GipszSorEredmeny sor : adat.sorok) {
            if (sor == null || sor.anyagSorok == null) {
                continue;
            }
            for (GipszAnyagSor anyag : sor.anyagSorok) {
                if (anyag == null) {
                    continue;
                }
                volt = true;
                boolean savos = !feher;
                feher = !feher;
                Row row = sheet.createRow(r);
                row.setHeightInPoints(18f);
                szovegCella(row, 0, sor.helyiseg, savos ? st.szovegSav : st.szoveg);
                szovegCella(row, 1, sor.megnevezes, savos ? st.szovegSav : st.szoveg);
                szovegCella(row, 2, anyag.nev, savos ? st.szovegSav : st.szoveg);
                szovegCella(row, 3, anyag.egyseg, savos ? st.kozepSav : st.kozep);
                szamCella(row, 4, anyag.mennyiseg, savos ? st.mennySav : st.menny);
                penzCella(row, 5, anyag.egysegar, savos ? st.penzSav : st.penz);
                penzCella(row, 6, anyag.osszesen, savos ? st.penzSav : st.penz);
                r++;
            }
        }
        if (!volt) {
            Row ures = sheet.createRow(r);
            sav(ures, 0, utolso, "Nincs tétel.", st.kis);
            r++;
        }

        sheet.createFreezePane(0, fejlecSor + 1);
        sheet.setRepeatingRows(new CellRangeAddress(fejlecSor, fejlecSor, 0, utolso));
        nyomtatasiTerulet(sheet, r - 1);
    }

    private static int cegSorok(Sheet sheet, int rowIdx, Stilusok st, int utolso) {
        Row nev = sheet.createRow(rowIdx);
        nev.setHeightInPoints(16f);
        sav(nev, 0, utolso, GipszCegAdat.NEV, st.cegNev);
        rowIdx++;
        Row cim = sheet.createRow(rowIdx);
        cim.setHeightInPoints(15f);
        sav(cim, 0, utolso, GipszCegAdat.CIM, st.cegSor);
        rowIdx++;
        Row ado = sheet.createRow(rowIdx);
        ado.setHeightInPoints(15f);
        sav(ado, 0, utolso, GipszCegAdat.ADOSZAM, st.cegSor);
        rowIdx++;
        Row eler = sheet.createRow(rowIdx);
        eler.setHeightInPoints(15f);
        sav(eler, 0, utolso, GipszCegAdat.EMAIL + "    " + GipszCegAdat.MOBIL + "    " + GipszCegAdat.WEB, st.cegSor);
        return rowIdx + 1;
    }

    private static void vevoiSor(Sheet sheet, int sor, String nev, double mennyiseg, String egyseg,
            double anyagAr, double munkaAr, double osszesen, boolean anyagOszlop, boolean munkaOszlop,
            boolean sorElter, double kedvAnyag, double kedvMunka,
            CellStyle szoveg, CellStyle kozep, CellStyle menny, CellStyle penz) {
        Row row = sheet.getRow(sor);
        szovegCella(row, 0, nev, szoveg);
        uresCella(row, 1, szoveg);
        osszevon(sheet, sor, 0, 1);
        szamCella(row, 2, mennyiseg, menny);
        szovegCella(row, 3, egyseg == null ? "" : egyseg, kozep);
        penzCella(row, 4, anyagAr, penz);
        penzCella(row, 5, munkaAr, penz);
        int col = 6;
        if (anyagOszlop) {
            if (sorElter) {
                penzCella(row, col, kedvAnyag, penz);
            } else {
                szovegCella(row, col, "", penz);
            }
            col++;
        }
        if (munkaOszlop) {
            if (sorElter) {
                penzCella(row, col, kedvMunka, penz);
            } else {
                szovegCella(row, col, "", penz);
            }
            col++;
        }
        penzCella(row, col, osszesen, penz);
    }

    private static int vevoiFejlec(Sheet sheet, int rowIdx, Stilusok st, boolean anyagOszlop, boolean munkaOszlop) {
        Row row = sheet.createRow(rowIdx);
        row.setHeightInPoints(anyagOszlop || munkaOszlop ? 32f : 22f);
        szovegCella(row, 0, VEVOI_FEJLEC[0], st.fejBal);
        uresCella(row, 1, st.fejBal);
        osszevon(sheet, rowIdx, 0, 1);
        szovegCella(row, 2, VEVOI_FEJLEC[1], st.fejJobb);
        szovegCella(row, 3, VEVOI_FEJLEC[2], st.fejKozep);
        szovegCella(row, 4, VEVOI_FEJLEC[3], st.fejJobb);
        szovegCella(row, 5, VEVOI_FEJLEC[4], st.fejJobb);
        int col = 6;
        if (anyagOszlop) {
            szovegCella(row, col, "Kedvezményes anyagár", st.fejJobb);
            col++;
        }
        if (munkaOszlop) {
            szovegCella(row, col, "Kedvezményes munkadíj", st.fejJobb);
            col++;
        }
        szovegCella(row, col, VEVOI_FEJLEC[5], st.fejJobb);
        return rowIdx + 1;
    }

    private static void logoBeszur(XSSFSheet sheet, byte[] logo) {
        try {
            int idx = sheet.getWorkbook().addPicture(logo, Workbook.PICTURE_TYPE_PNG);
            XSSFDrawing rajz = sheet.createDrawingPatriarch();
            int x1 = 2 * EMU_MM;
            int y1 = Math.round(1.5f * EMU_MM);
            int szeles = 28 * EMU_MM;
            int magas = Math.round(28f * 222f / 248f * EMU_MM);
            int sor0 = pontEmu(34f);
            int sor1 = pontEmu(22f);
            int yVege = y1 + magas - sor0 - sor1;
            XSSFClientAnchor horgony = new XSSFClientAnchor(x1, y1, x1 + szeles, yVege, 0, 0, 0, 2);
            horgony.setAnchorType(ClientAnchor.AnchorType.MOVE_DONT_RESIZE);
            rajz.createPicture(horgony, idx);
        } catch (Exception ex) {
            // A lap logó nélkül is érvényes.
        }
    }

    private static int pontEmu(float pont) {
        return Math.round(pont * 12700f);
    }

    private static void lap(XSSFSheet sheet, boolean fekvo) {
        PrintSetup nyomtatas = sheet.getPrintSetup();
        nyomtatas.setPaperSize(PrintSetup.A4_PAPERSIZE);
        nyomtatas.setLandscape(fekvo);
        nyomtatas.setFitWidth((short) 1);
        nyomtatas.setFitHeight((short) 0);
        sheet.setFitToPage(true);
        sheet.setDisplayGridlines(false);
        sheet.setPrintGridlines(false);
        sheet.setHorizontallyCenter(true);
        sheet.setMargin(PageMargin.LEFT, 0.5);
        sheet.setMargin(PageMargin.RIGHT, 0.5);
        sheet.setMargin(PageMargin.TOP, 0.55);
        sheet.setMargin(PageMargin.BOTTOM, 0.6);
        sheet.setMargin(PageMargin.FOOTER, 0.3);
        Footer lablec = sheet.getFooter();
        lablec.setLeft("BOROTA");
        lablec.setRight("&P");
    }

    private static void fulSzin(XSSFSheet sheet, byte[] rgb) {
        sheet.setTabColor(new XSSFColor(rgb, null));
    }

    private static void szelesseg(Sheet sheet, int... karakter) {
        for (int i = 0; i < karakter.length; i++) {
            sheet.setColumnWidth(i, karakter[i] * 256);
        }
    }

    private static void nyomtatasiTerulet(XSSFSheet sheet, int utolsoSor) {
        int sor = Math.max(0, utolsoSor);
        int oszlop = 0;
        Row elso = sheet.getRow(0);
        if (elso != null && elso.getLastCellNum() > 1) {
            oszlop = elso.getLastCellNum() - 1;
        }
        sheet.getWorkbook().setPrintArea(sheet.getWorkbook().getSheetIndex(sheet), 0, oszlop, 0, sor);
    }

    private static int fejlec(Sheet sheet, int rowIdx, String[] oszlopok, int[] igazitas, Stilusok st) {
        Row row = sheet.createRow(rowIdx);
        row.setHeightInPoints(oszlopok.length > 8 ? 36f : 22f);
        for (int i = 0; i < oszlopok.length; i++) {
            int igaz = igazitas == null || i >= igazitas.length ? IGAZ_KOZEP : igazitas[i];
            CellStyle stilus = igaz == IGAZ_BAL ? st.fejBal : igaz == IGAZ_JOBB ? st.fejJobb : st.fejKozep;
            szovegCella(row, i, oszlopok[i], stilus);
        }
        return rowIdx + 1;
    }

    private static int osszegSor(Sheet sheet, int rowIdx, String cimke, double ertek, CellStyle cimkeSt, CellStyle penzSt,
            boolean brutto, int utolso) {
        Row row = sheet.createRow(rowIdx);
        row.setHeightInPoints(brutto ? 24f : 18f);
        int ertekOszlop = Math.max(1, utolso);
        int cimkeOszlop = Math.min(5, ertekOszlop - 1);
        szovegCella(row, cimkeOszlop, cimke, cimkeSt);
        for (int i = cimkeOszlop + 1; i < ertekOszlop; i++) {
            uresCella(row, i, cimkeSt);
        }
        if (ertekOszlop - 1 > cimkeOszlop) {
            osszevon(sheet, rowIdx, cimkeOszlop, ertekOszlop - 1);
        }
        penzCella(row, ertekOszlop, ertek, penzSt);
        return rowIdx + 1;
    }

    private static void sav(Row row, int tol, int ig, String szoveg, CellStyle stilus) {
        for (int i = tol; i <= ig; i++) {
            if (i == tol) {
                szovegCella(row, i, szoveg, stilus);
            } else {
                uresCella(row, i, stilus);
            }
        }
        osszevon(row.getSheet(), row.getRowNum(), tol, ig);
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

    private static void penzCella(Row row, int col, double forint, CellStyle stilus) {
        szamCella(row, col, GipszEuroKimenet.kimenetiOsszeg(forint, KIMENET.get()), stilus);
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

    private static void magassag(Row row, String szoveg, int szelesseg) {
        if (szoveg == null || szoveg.isEmpty() || szelesseg < 8) {
            return;
        }
        int sorok = 1;
        int n = 0;
        for (int i = 0; i < szoveg.length(); i++) {
            char ch = szoveg.charAt(i);
            if (ch == '\n') {
                sorok++;
                n = 0;
            } else if (n >= szelesseg) {
                sorok++;
                n = 1;
            } else {
                n++;
            }
        }
        float kell = Math.min(sorok, 6) * 16f;
        if (kell > row.getHeightInPoints()) {
            row.setHeightInPoints(kell);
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
        return nev != null && !nev.isEmpty();
    }

    private static String megjegyzes(GipszArajanlat ajanlat) {
        if (ajanlat == null || ajanlat.megjegyzes == null) {
            return "";
        }
        return ajanlat.megjegyzes.trim();
    }

    private static String kedvezmenyCimke(String nev, double szazalek) {
        if (!GipszSzamitas.vanKedvezmeny(szazalek)) {
            return nev;
        }
        return nev + " (" + szazalek(szazalek) + ")";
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

    private static String afaCimke(GipszArajanlat ajanlat) {
        if (ajanlat == null || Math.abs(tiszta(ajanlat.afaSzazalek)) < 0.0005) {
            return "ÁFA";
        }
        return "ÁFA (" + szazalek(ajanlat.afaSzazalek) + ")";
    }

    private static String fejlecJobb(GipszArajanlat ajanlat) {
        String datum = datumSzoveg(ajanlat == null ? null : ajanlat.datum);
        boolean felmeresi = ajanlat != null && "Felmérési napló".equals(ajanlat.dokumentumCim());
        String erv = felmeresi ? "" : ervenyesseg(ajanlat == null ? null : ajanlat.datum,
                ajanlat == null ? 0 : ajanlat.ervenyesNap);
        StringBuilder sb = new StringBuilder();
        if (!datum.isEmpty()) {
            sb.append("Dátum: ").append(datum);
        }
        if (!erv.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("     ");
            }
            sb.append("Érvényes: ").append(erv);
        }
        return sb.toString();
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

    private static byte[] logoBajtok() {
        try (InputStream in = GipszExcel.class.getResourceAsStream("/borota-logo.png")) {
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

    private static final class Adat {
        final List<GipszSorEredmeny> sorok;
        /** Vevői tételek és a felületek nyílásai. Csak a belső lap használja. */
        final List<GipszSorEredmeny> belsoSorok;
        final double anyagNetto;
        final double munkadijNetto;
        final double utazasKm;
        final double utazasOra;
        final double utazasDij;
        final double kedvezmeny;
        final double anyagKedvezmeny;
        final double munkadijKedvezmeny;
        final boolean anyagKedvezmenyOszlop;
        final boolean munkaKedvezmenyOszlop;
        final double netto;
        final double afa;
        final double brutto;
        final double oradij;
        final boolean hulladekElszallitas;
        final double hulladekM3;
        final int kontenerDb;
        final double kontenerDij;
        final double pakolasDij;
        final double elszallitasDij;
        final String utazasKeplet;
        final String utazasKepletRovid;

        Adat(GipszSzamitasEredmeny eredmeny, GipszBeallitas beallitas) {
            double anyag = 0;
            double munka = 0;
            double km = 0;
            double ora = 0;
            double utazas = 0;
            double kedv = 0;
            double anyagKedv = 0;
            double munkaKedv = 0;
            double net = 0;
            double ado = 0;
            double bru = 0;
            double dij = 0;
            boolean hulladek = false;
            double hulladekM3 = 0;
            int kontenerDb = 0;
            double kontenerDij = 0;
            double pakolasDij = 0;
            double elszallitasDij = 0;
            String keplet = "";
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
                km = tiszta(eredmeny.utazasKm);
                ora = tiszta(eredmeny.utazasOra);
                utazas = tiszta(eredmeny.utazasDij);
                kedv = tiszta(eredmeny.kedvezmeny);
                anyagKedv = tiszta(eredmeny.anyagKedvezmeny);
                munkaKedv = tiszta(eredmeny.munkadijKedvezmeny);
                net = tiszta(eredmeny.netto);
                ado = tiszta(eredmeny.afa);
                bru = tiszta(eredmeny.brutto);
                dij = tiszta(eredmeny.oradij);
                hulladek = eredmeny.hulladekElszallitas;
                hulladekM3 = tiszta(eredmeny.hulladekM3);
                kontenerDb = eredmeny.kontenerDb;
                kontenerDij = tiszta(eredmeny.kontenerDij);
                pakolasDij = tiszta(eredmeny.pakolasDij);
                elszallitasDij = tiszta(eredmeny.elszallitasDij);
                keplet = eredmeny.utazasKeplet == null ? "" : eredmeny.utazasKeplet.trim();
            }
            if (keplet.isEmpty()) {
                keplet = sebessegSzoveg(beallitas);
            }
            this.sorok = lista;
            this.belsoSorok = belsoLista == null ? lista : belsoLista;
            this.anyagNetto = anyag;
            this.munkadijNetto = munka;
            this.utazasKm = km;
            this.utazasOra = ora;
            this.utazasDij = utazas;
            this.kedvezmeny = kedv;
            this.anyagKedvezmeny = anyagKedv;
            this.munkadijKedvezmeny = munkaKedv;
            this.anyagKedvezmenyOszlop = kedvezmenyOszlop(lista, anyagKedv, true);
            this.munkaKedvezmenyOszlop = kedvezmenyOszlop(lista, munkaKedv, false);
            this.netto = net;
            this.afa = ado;
            this.brutto = bru;
            this.oradij = dij;
            this.hulladekElszallitas = hulladek;
            this.hulladekM3 = hulladekM3;
            this.kontenerDb = kontenerDb;
            this.kontenerDij = kontenerDij;
            this.pakolasDij = pakolasDij;
            this.elszallitasDij = elszallitasDij;
            this.utazasKeplet = keplet;
            this.utazasKepletRovid = rovid(keplet);
        }
    }

    private static final class Stilusok {
        final CellStyle cim;
        final CellStyle alcim;
        final CellStyle vonalJobb;
        final CellStyle metaCimke;
        final CellStyle metaErtek;
        final CellStyle belsoCim;
        final CellStyle belsoNev;
        final CellStyle fejBal;
        final CellStyle fejKozep;
        final CellStyle fejJobb;
        final CellStyle helyiseg;
        final CellStyle szoveg;
        final CellStyle szovegSav;
        final CellStyle kozep;
        final CellStyle kozepSav;
        final CellStyle menny;
        final CellStyle mennySav;
        final CellStyle penz;
        final CellStyle penzSav;
        final CellStyle keplet;
        final CellStyle kis;
        final CellStyle kiszCim;
        final CellStyle kiszCimVonal;
        final CellStyle kiszPenz;
        final CellStyle kiszPenzVonal;
        final CellStyle kiszKeplet;
        final CellStyle kiSzoveg;
        final CellStyle kiKozep;
        final CellStyle kiMenny;
        final CellStyle kiPenz;
        final CellStyle kiKeplet;
        final CellStyle osszegCimke;
        final CellStyle osszegPenz;
        final CellStyle osszegCimkeVastag;
        final CellStyle osszegPenzVastag;
        final CellStyle bruttoCimke;
        final CellStyle bruttoPenz;
        final CellStyle megjegyzes;
        final CellStyle cegNev;
        final CellStyle cegSor;

        Stilusok(XSSFWorkbook wb, boolean euro) {
            DataFormat df = wb.createDataFormat();
            short penzFmt = df.getFormat(euro ? "#,##0.00 \"€\"" : "#,##0 \"Ft\"");
            short mennyFmt = df.getFormat("#,##0.00");

            XSSFFont cimFont = betu(wb, true, (short) 20, SOTET);
            XSSFFont nevFont = betu(wb, true, (short) 13, NARANCS);
            XSSFFont belsoCimFont = betu(wb, true, (short) 14, SOTET);
            XSSFFont belsoNevFont = betu(wb, true, (short) 12, NARANCS);
            XSSFFont vastag = betu(wb, true, (short) 10, SOTET);
            XSSFFont vastagNagy = betu(wb, true, (short) 11, SOTET);
            XSSFFont normal = betu(wb, false, (short) 10, SOTET);
            XSSFFont fejFont = betu(wb, true, (short) 9, null);
            fejFont.setColor(IndexedColors.WHITE.getIndex());
            XSSFFont bruttoFont = betu(wb, true, (short) 12, null);
            bruttoFont.setColor(IndexedColors.WHITE.getIndex());
            XSSFFont szurke = betu(wb, false, (short) 9, KOZEP);
            XSSFFont szurkeKis = betu(wb, false, (short) 8, KOZEP);
            XSSFFont helyFont = betu(wb, true, (short) 10, SOTET);

            cim = lapos(wb, cimFont, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            alcim = lapos(wb, nevFont, HorizontalAlignment.LEFT, null, (short) 0, true, false);
            vonalJobb = lapos(wb, szurke, HorizontalAlignment.RIGHT, null, (short) 0, false, true);
            metaCimke = lapos(wb, szurkeKis, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            metaErtek = lapos(wb, vastagNagy, HorizontalAlignment.LEFT, null, (short) 0, true, false);
            XSSFFont cegNevFont = betu(wb, true, (short) 12, SOTET);
            XSSFFont cegSorFont = betu(wb, false, (short) 9, KOZEP);
            cegNev = lapos(wb, cegNevFont, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            cegSor = lapos(wb, cegSorFont, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            belsoCim = lapos(wb, belsoCimFont, HorizontalAlignment.LEFT, null, (short) 0, false, true);
            belsoNev = lapos(wb, belsoNevFont, HorizontalAlignment.LEFT, null, (short) 0, false, false);

            fejBal = lapos(wb, fejFont, HorizontalAlignment.LEFT, NARANCS, (short) 0, true, false);
            fejKozep = lapos(wb, fejFont, HorizontalAlignment.CENTER, NARANCS, (short) 0, true, false);
            fejJobb = lapos(wb, fejFont, HorizontalAlignment.RIGHT, NARANCS, (short) 0, true, false);
            fejBal.setIndention((short) 1);
            fejJobb.setIndention((short) 1);

            helyiseg = lapos(wb, helyFont, HorizontalAlignment.LEFT, VILAGOS_NARANCS, (short) 0, false, false);
            helyiseg.setIndention((short) 1);

            szoveg = lapos(wb, normal, HorizontalAlignment.LEFT, null, (short) 0, true, false);
            szovegSav = lapos(wb, normal, HorizontalAlignment.LEFT, SAV, (short) 0, true, false);
            kozep = lapos(wb, normal, HorizontalAlignment.CENTER, null, (short) 0, false, false);
            kozepSav = lapos(wb, normal, HorizontalAlignment.CENTER, SAV, (short) 0, false, false);
            menny = lapos(wb, normal, HorizontalAlignment.RIGHT, null, mennyFmt, false, false);
            mennySav = lapos(wb, normal, HorizontalAlignment.RIGHT, SAV, mennyFmt, false, false);
            penz = lapos(wb, normal, HorizontalAlignment.RIGHT, null, penzFmt, false, false);
            penzSav = lapos(wb, normal, HorizontalAlignment.RIGHT, SAV, penzFmt, false, false);
            hajszal(szoveg);
            hajszal(szovegSav);
            hajszal(kozep);
            hajszal(kozepSav);
            hajszal(menny);
            hajszal(mennySav);
            hajszal(penz);
            hajszal(penzSav);
            szoveg.setIndention((short) 1);
            szovegSav.setIndention((short) 1);
            menny.setIndention((short) 1);
            mennySav.setIndention((short) 1);
            penz.setIndention((short) 1);
            penzSav.setIndention((short) 1);

            keplet = lapos(wb, szurke, HorizontalAlignment.LEFT, null, (short) 0, true, false);
            hajszal(keplet);
            kis = lapos(wb, szurke, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            hajszal(kis);
            kis.setIndention((short) 1);

            kiszCim = lapos(wb, vastag, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            kiszCim.setIndention((short) 1);
            kiszCimVonal = lapos(wb, vastag, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            hajszal(kiszCimVonal);
            kiszCimVonal.setIndention((short) 1);
            kiszPenz = lapos(wb, vastag, HorizontalAlignment.RIGHT, null, penzFmt, false, false);
            kiszPenz.setIndention((short) 1);
            kiszPenzVonal = lapos(wb, vastag, HorizontalAlignment.RIGHT, null, penzFmt, false, false);
            hajszal(kiszPenzVonal);
            kiszPenzVonal.setIndention((short) 1);
            kiszKeplet = lapos(wb, szurke, HorizontalAlignment.LEFT, null, (short) 0, true, false);
            hajszal(kiszKeplet);
            kiszKeplet.setIndention((short) 1);

            kiSzoveg = lapos(wb, vastag, HorizontalAlignment.LEFT, VILAGOS_NARANCS, (short) 0, true, false);
            kiKozep = lapos(wb, normal, HorizontalAlignment.CENTER, VILAGOS_NARANCS, (short) 0, false, false);
            kiMenny = lapos(wb, normal, HorizontalAlignment.RIGHT, VILAGOS_NARANCS, mennyFmt, false, false);
            kiPenz = lapos(wb, vastag, HorizontalAlignment.RIGHT, VILAGOS_NARANCS, penzFmt, false, false);
            kiKeplet = lapos(wb, szurke, HorizontalAlignment.LEFT, VILAGOS_NARANCS, (short) 0, true, false);

            osszegCimke = lapos(wb, normal, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            hajszal(osszegCimke);
            osszegCimke.setIndention((short) 1);
            osszegPenz = lapos(wb, normal, HorizontalAlignment.RIGHT, null, penzFmt, false, false);
            hajszal(osszegPenz);
            osszegPenz.setIndention((short) 1);
            osszegCimkeVastag = lapos(wb, vastag, HorizontalAlignment.LEFT, null, (short) 0, false, false);
            hajszal(osszegCimkeVastag);
            osszegCimkeVastag.setIndention((short) 1);
            osszegPenzVastag = lapos(wb, vastag, HorizontalAlignment.RIGHT, null, penzFmt, false, false);
            hajszal(osszegPenzVastag);
            osszegPenzVastag.setIndention((short) 1);
            bruttoCimke = lapos(wb, bruttoFont, HorizontalAlignment.LEFT, NARANCS, (short) 0, false, false);
            bruttoCimke.setIndention((short) 1);
            bruttoPenz = lapos(wb, bruttoFont, HorizontalAlignment.RIGHT, NARANCS, penzFmt, false, false);
            bruttoPenz.setIndention((short) 1);

            megjegyzes = lapos(wb, normal, HorizontalAlignment.LEFT, null, (short) 0, true, false);
            megjegyzes.setVerticalAlignment(VerticalAlignment.TOP);
        }

        private static XSSFFont betu(XSSFWorkbook wb, boolean vastag, short pont, byte[] szin) {
            XSSFFont font = wb.createFont();
            font.setFontName("Arial");
            font.setBold(vastag);
            font.setFontHeightInPoints(pont);
            if (szin != null) {
                font.setColor(new XSSFColor(szin, null));
            }
            return font;
        }

        private static XSSFCellStyle lapos(XSSFWorkbook wb, XSSFFont font, HorizontalAlignment align, byte[] rgb, short formatum, boolean tores, boolean narancsVonal) {
            XSSFCellStyle st = wb.createCellStyle();
            st.setFont(font);
            st.setAlignment(align);
            st.setVerticalAlignment(VerticalAlignment.CENTER);
            st.setWrapText(tores);
            if (formatum != 0) {
                st.setDataFormat(formatum);
            }
            if (rgb != null) {
                st.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                st.setFillForegroundColor(new XSSFColor(rgb, null));
            }
            if (narancsVonal) {
                st.setBorderBottom(BorderStyle.MEDIUM);
                st.setBottomBorderColor(new XSSFColor(NARANCS, null));
            }
            return st;
        }

        private static void hajszal(CellStyle stilus) {
            XSSFCellStyle st = (XSSFCellStyle) stilus;
            st.setBorderBottom(BorderStyle.THIN);
            st.setBottomBorderColor(new XSSFColor(HAJSZAL, null));
            st.setBorderTop(BorderStyle.NONE);
            st.setBorderLeft(BorderStyle.NONE);
            st.setBorderRight(BorderStyle.NONE);
        }
    }
}
