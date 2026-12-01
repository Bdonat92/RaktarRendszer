package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

/**
 * Árazatlan költségvetés olvasása xlsx, xls vagy csv fájlból.
 * A fejlécet a magyar oszlopnevek alapján keresi, az üres és összesítő sorokat kihagyja.
 */
public final class GipszKoltsegvetesOlvaso {

    private static final int MAX_SOR = 3000;
    private static final int MAX_VIZSGALT_SOR = 5000;
    private static final int MAX_OSZLOP = 30;

    private static final int NEV = 0;
    private static final int MENNY = 1;
    private static final int EGYSEG = 2;
    private static final int TETEL = 3;
    private static final int FEJEZET = 4;

    private GipszKoltsegvetesOlvaso() {
    }

    public static final class Eredmeny {
        public final List<GipszKoltsegvetesSor> sorok;
        /** Üres, ha minden tétel befért. */
        public final String megjegyzes;

        Eredmeny(List<GipszKoltsegvetesSor> sorok, String megjegyzes) {
            this.sorok = sorok;
            this.megjegyzes = megjegyzes == null ? "" : megjegyzes;
        }
    }

    public static Eredmeny beolvas(File fajl) throws IOException {
        if (fajl == null || !fajl.isFile()) {
            throw new IOException("A fájl nem olvasható.");
        }
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        if (nev.endsWith(".csv")) {
            return lapbol(csvLap(fajl));
        }
        if (nev.endsWith(".xlsx") || nev.endsWith(".xls")) {
            return excelbol(fajl);
        }
        throw new IOException("Csak xlsx, xls vagy csv fájl olvasható.");
    }

    private static Eredmeny excelbol(File fajl) throws IOException {
        DataFormatter formatter = new DataFormatter(new Locale("hu", "HU"));
        try (Workbook wb = WorkbookFactory.create(fajl)) {
            IOException utolso = null;
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                Sheet sheet = wb.getSheetAt(i);
                if (sheet == null) {
                    continue;
                }
                List<List<Cella>> lap = excelLap(sheet, formatter);
                try {
                    return lapbol(lap);
                } catch (IOException ex) {
                    utolso = ex;
                }
            }
            if (utolso != null) {
                throw utolso;
            }
            throw new IOException("A fájlban nem találtam fejlécet (megnevezés, mennyiség vagy egység).");
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            String uzenet = ex.getMessage() == null ? "" : ex.getMessage();
            throw new IOException(uzenet.isBlank() ? "A táblázat nem olvasható." : "A táblázat nem olvasható: " + uzenet, ex);
        }
    }

    private static List<List<Cella>> excelLap(Sheet sheet, DataFormatter formatter) {
        List<List<Cella>> lap = new ArrayList<>();
        int vege = Math.min(sheet.getLastRowNum(), MAX_VIZSGALT_SOR);
        for (int r = 0; r <= vege; r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                lap.add(new ArrayList<>());
                continue;
            }
            int db = Math.min(row.getLastCellNum(), MAX_OSZLOP);
            List<Cella> sor = new ArrayList<>();
            for (int c = 0; c < db; c++) {
                sor.add(cella(row.getCell(c), formatter));
            }
            lap.add(sor);
        }
        return lap;
    }

    private static Cella cella(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return new Cella("", null);
        }
        CellType tipus = cell.getCellType();
        if (tipus == CellType.FORMULA) {
            tipus = cell.getCachedFormulaResultType();
        }
        if (tipus == CellType.BLANK || tipus == CellType.ERROR) {
            return new Cella("", null);
        }
        String szoveg;
        try {
            szoveg = formatter.formatCellValue(cell);
        } catch (Exception ex) {
            szoveg = "";
        }
        if (szoveg == null) {
            szoveg = "";
        }
        szoveg = szoveg.trim();
        if (tipus == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            return new Cella(szoveg, cell.getNumericCellValue());
        }
        return new Cella(szoveg, null);
    }

    private static List<List<Cella>> csvLap(File fajl) throws IOException {
        byte[] nyers = Files.readAllBytes(fajl.toPath());
        String szoveg = szovegkent(nyers);
        char elvalaszto = elvalaszto(szoveg);
        List<List<String>> tabla = csvBont(szoveg, elvalaszto);
        List<List<Cella>> lap = new ArrayList<>();
        for (List<String> sor : tabla) {
            List<Cella> cellak = new ArrayList<>();
            int db = Math.min(sor.size(), MAX_OSZLOP);
            for (int i = 0; i < db; i++) {
                String ertek = sor.get(i) == null ? "" : sor.get(i).trim();
                cellak.add(new Cella(ertek, null));
            }
            lap.add(cellak);
        }
        return lap;
    }

    private static String szovegkent(byte[] nyers) {
        int tol = 0;
        if (nyers.length >= 3 && (nyers[0] & 0xFF) == 0xEF && (nyers[1] & 0xFF) == 0xBB && (nyers[2] & 0xFF) == 0xBF) {
            tol = 3;
        }
        byte[] adat = tol == 0 ? nyers : java.util.Arrays.copyOfRange(nyers, tol, nyers.length);
        String utf = new String(adat, StandardCharsets.UTF_8);
        if (utf.indexOf('\uFFFD') < 0) {
            return utf;
        }
        return new String(adat, Charset.forName("windows-1250"));
    }

    private static char elvalaszto(String szoveg) {
        int pontos = 0;
        int vesszo = 0;
        int tab = 0;
        boolean idezet = false;
        int sorok = 0;
        for (int i = 0; i < szoveg.length() && sorok < 8; i++) {
            char ch = szoveg.charAt(i);
            if (ch == '"') {
                idezet = !idezet;
            } else if (!idezet && ch == ';') {
                pontos++;
            } else if (!idezet && ch == ',') {
                vesszo++;
            } else if (!idezet && ch == '\t') {
                tab++;
            } else if (!idezet && (ch == '\n' || ch == '\r')) {
                sorok++;
            }
        }
        if (pontos >= vesszo && pontos >= tab && pontos > 0) {
            return ';';
        }
        if (tab > vesszo) {
            return '\t';
        }
        return ',';
    }

    private static List<List<String>> csvBont(String szoveg, char elvalaszto) {
        List<List<String>> tabla = new ArrayList<>();
        List<String> sor = new ArrayList<>();
        StringBuilder cella = new StringBuilder();
        boolean idezet = false;
        for (int i = 0; i < szoveg.length(); i++) {
            char ch = szoveg.charAt(i);
            if (idezet) {
                if (ch == '"') {
                    if (i + 1 < szoveg.length() && szoveg.charAt(i + 1) == '"') {
                        cella.append('"');
                        i++;
                    } else {
                        idezet = false;
                    }
                } else {
                    cella.append(ch);
                }
            } else if (ch == '"') {
                idezet = true;
            } else if (ch == elvalaszto) {
                sor.add(cella.toString());
                cella.setLength(0);
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && i + 1 < szoveg.length() && szoveg.charAt(i + 1) == '\n') {
                    i++;
                }
                sor.add(cella.toString());
                cella.setLength(0);
                tabla.add(sor);
                sor = new ArrayList<>();
            } else {
                cella.append(ch);
            }
        }
        if (cella.length() > 0 || !sor.isEmpty()) {
            sor.add(cella.toString());
            tabla.add(sor);
        }
        return tabla;
    }

    private static Eredmeny lapbol(List<List<Cella>> lap) throws IOException {
        int fej = fejlecSor(lap);
        if (fej < 0) {
            throw new IOException("A fájlban nem találtam fejlécet (megnevezés, mennyiség vagy egység).");
        }
        int[] oszlop = oszlopok(lap.get(fej));
        if (oszlop[MENNY] < 0 && oszlop[EGYSEG] > oszlop[NEV]) {
            for (int i = oszlop[NEV] + 1; i < oszlop[EGYSEG]; i++) {
                if (szerep(lap.get(fej), i) < 0) {
                    oszlop[MENNY] = i;
                    break;
                }
            }
        }
        List<GipszKoltsegvetesSor> sorok = new ArrayList<>();
        String fejezet = "";
        boolean csonka = false;
        for (int r = fej + 1; r < lap.size(); r++) {
            if (sorok.size() >= MAX_SOR) {
                csonka = true;
                break;
            }
            List<Cella> row = lap.get(r);
            String nev = szoveg(row, oszlop[NEV]);
            if (nev.isEmpty() || osszesito(nev) || fejlecSzoveg(nev)) {
                continue;
            }
            if (oszlop[FEJEZET] >= 0) {
                String f = szoveg(row, oszlop[FEJEZET]);
                if (!f.isEmpty() && !osszesito(f) && !fejlecSzoveg(f)) {
                    fejezet = f;
                }
            }
            Cella mennyCella = cella(row, oszlop[MENNY]);
            String egysegNyers = szoveg(row, oszlop[EGYSEG]);
            Double menny = mennyiseg(mennyCella);
            if (menny == null && mennyCella != null && !mennyCella.szoveg.isBlank()) {
                Bontott bont = bontottMennyiseg(mennyCella.szoveg);
                menny = bont.szam;
                if (egysegNyers.isEmpty()) {
                    egysegNyers = bont.egyseg;
                }
            }
            if (menny == null) {
                continue;
            }
            GipszKoltsegvetesSor sor = new GipszKoltsegvetesSor();
            sor.eredeti = nev;
            sor.tetelszam = szoveg(row, oszlop[TETEL]);
            sor.fejezet = oszlop[FEJEZET] >= 0 ? fejezet : "";
            sor.mennyiseg = menny;
            sor.fajlEgyseg = egysegNyers;
            sor.egyseg = egysegNyers.isBlank() ? "" : egysegNyers.trim();
            sorok.add(sor);
        }
        String megjegyzes = csonka ? "Az első " + MAX_SOR + " tétel került beolvasásra." : "";
        return new Eredmeny(sorok, megjegyzes);
    }

    private static int fejlecSor(List<List<Cella>> lap) {
        int vege = Math.min(lap.size(), 40);
        for (int r = 0; r < vege; r++) {
            int[] oszlop = oszlopok(lap.get(r));
            if (oszlop[NEV] >= 0 && (oszlop[MENNY] >= 0 || oszlop[EGYSEG] >= 0)) {
                return r;
            }
        }
        return -1;
    }

    private static int[] oszlopok(List<Cella> sor) {
        int[] oszlop = {-1, -1, -1, -1, -1};
        if (sor == null) {
            return oszlop;
        }
        for (int i = 0; i < sor.size(); i++) {
            int szerep = szerep(sor, i);
            if (szerep >= 0 && oszlop[szerep] < 0) {
                oszlop[szerep] = i;
            }
        }
        return oszlop;
    }

    private static int szerep(List<Cella> sor, int index) {
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(szoveg(sor, index));
        if (kulcs.isEmpty()) {
            return -1;
        }
        if (kulcs.contains("tetelszam") || kulcs.contains("sorszam")) {
            return TETEL;
        }
        if (kulcs.contains("mertekegyseg") || kulcs.contains("egyseg") || kulcs.equals("me")
                || kulcs.equals("m e") || kulcs.startsWith("egys")) {
            return EGYSEG;
        }
        if (kulcs.contains("menny")) {
            return MENNY;
        }
        if (kulcs.contains("fejezet") || kulcs.contains("munkanem") || kulcs.contains("helyiseg")) {
            return FEJEZET;
        }
        if (kulcs.contains("megnevez") || kulcs.contains("leiras") || kulcs.contains("munkatetel") || kulcs.equals("tetel")) {
            return NEV;
        }
        return -1;
    }

    private static boolean fejlecSzoveg(String nev) {
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(nev);
        return kulcs.equals("megnevezes") || kulcs.equals("leiras") || kulcs.equals("tetel")
                || kulcs.equals("mennyiseg") || kulcs.equals("egyseg");
    }

    private static boolean osszesito(String nev) {
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(nev);
        if (kulcs.isEmpty()) {
            return false;
        }
        if (kulcs.equals("osszesen") || kulcs.equals("mindosszesen") || kulcs.equals("reszosszesen")
                || kulcs.equals("vegosszesen") || kulcs.equals("osszesenben") || kulcs.equals("atvitel")
                || kulcs.equals("afa") || kulcs.equals("osszesen netto") || kulcs.equals("osszesen brutto")) {
            return true;
        }
        return kulcs.startsWith("osszesen ") || kulcs.startsWith("mindosszesen")
                || kulcs.endsWith(" osszesen") || kulcs.contains("mindosszesen")
                || kulcs.startsWith("atvitel ") || kulcs.contains("netto osszesen")
                || kulcs.contains("brutto osszesen");
    }

    private static Double mennyiseg(Cella cella) {
        if (cella == null) {
            return null;
        }
        if (cella.szam != null && !cella.szam.isNaN() && !cella.szam.isInfinite()) {
            return cella.szam;
        }
        if (cella.szoveg == null || cella.szoveg.isBlank()) {
            return null;
        }
        return szam(cella.szoveg);
    }

    private static Bontott bontottMennyiseg(String szoveg) {
        String t = szoveg == null ? "" : szoveg.trim();
        int i = 0;
        while (i < t.length() && (Character.isDigit(t.charAt(i)) || t.charAt(i) == ' ' || t.charAt(i) == '\u00a0'
                || t.charAt(i) == ',' || t.charAt(i) == '.' || t.charAt(i) == '-' || t.charAt(i) == '+')) {
            i++;
        }
        Double szam = szam(t.substring(0, i));
        String egyseg = t.substring(i).trim();
        return new Bontott(szam, egyseg);
    }

    static Double szam(String szoveg) {
        if (szoveg == null) {
            return null;
        }
        String t = szoveg.trim().replace('\u00a0', ' ').replace(" ", "");
        if (t.isEmpty() || t.equals("-") || t.equals("–")) {
            return null;
        }
        int vesszo = t.lastIndexOf(',');
        int pont = t.lastIndexOf('.');
        if (vesszo >= 0 && pont >= 0) {
            if (vesszo > pont) {
                t = t.replace(".", "").replace(',', '.');
            } else {
                t = t.replace(",", "");
            }
        } else if (vesszo >= 0) {
            t = t.replace(',', '.');
        }
        StringBuilder szam = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (Character.isDigit(ch) || ch == '.' || (ch == '-' && szam.length() == 0)) {
                szam.append(ch);
            } else {
                break;
            }
        }
        if (szam.length() == 0 || szam.toString().equals("-") || szam.toString().equals(".")) {
            return null;
        }
        try {
            return Double.valueOf(szam.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String szoveg(List<Cella> sor, int index) {
        Cella cella = cella(sor, index);
        if (cella == null || cella.szoveg == null) {
            return "";
        }
        return cella.szoveg.trim();
    }

    private static Cella cella(List<Cella> sor, int index) {
        if (sor == null || index < 0 || index >= sor.size()) {
            return null;
        }
        return sor.get(index);
    }

    private static final class Cella {
        final String szoveg;
        final Double szam;

        Cella(String szoveg, Double szam) {
            this.szoveg = szoveg == null ? "" : szoveg;
            this.szam = szam;
        }
    }

    private static final class Bontott {
        final Double szam;
        final String egyseg;

        Bontott(Double szam, String egyseg) {
            this.szam = szam;
            this.egyseg = egyseg == null ? "" : egyseg;
        }
    }
}
