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
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;

/**
 * Árazatlan költségvetés olvasása xlsx, xls vagy csv fájlból.
 * A fejlécet a magyar oszlopnevek alapján keresi, az üres és összesítő sorokat kihagyja.
 */
public final class GipszKoltsegvetesOlvaso {

    static final int MAX_SOR = 3000;
    static final int MAX_VIZSGALT_SOR = 20000;
    static final int MAX_OSZLOP = 256;

    private static final int NEV = 0;
    private static final int MENNY = 1;
    private static final int EGYSEG = 2;
    private static final int TETEL = 3;
    private static final int FEJEZET = 4;

    private GipszKoltsegvetesOlvaso() {
    }

    public static final class Eredmeny {
        public final List<GipszKoltsegvetesSor> sorok;
        /** Fejezet- és címsorok mennyiség nélkül. Nem árazandó tételek. */
        public final List<GipszKoltsegvetesSor> szakaszok;
        /** Üres, ha minden tétel befért és nem volt csonkolás. */
        public final String megjegyzes;
        public final String lapNev;
        public final int lapIndex;
        /** 0-alapú fejlécsor, vagy -1. */
        public final int fejlecSor;
        /** 1 vagy 2 fejlécsor. */
        public final int fejlecSorok;

        Eredmeny(List<GipszKoltsegvetesSor> sorok, List<GipszKoltsegvetesSor> szakaszok, String megjegyzes,
                String lapNev, int lapIndex, int fejlecSor, int fejlecSorok) {
            this.sorok = sorok;
            this.szakaszok = szakaszok == null ? List.of() : szakaszok;
            this.megjegyzes = megjegyzes == null ? "" : megjegyzes;
            this.lapNev = lapNev == null ? "" : lapNev;
            this.lapIndex = lapIndex;
            this.fejlecSor = fejlecSor;
            this.fejlecSorok = fejlecSorok;
        }

        /** Üres beolvasás emberi diagnosztikája: munkalap, fejléc, figyelmeztetés. */
        public String uresUzenet() {
            StringBuilder sb = new StringBuilder("A fájlban nincs mennyiséggel rendelkező tétel.");
            if (lapNev != null && !lapNev.isBlank()) {
                sb.append(" Munkalap: ").append(lapNev).append('.');
            }
            if (fejlecSor >= 0) {
                sb.append(" Fejléc a(z) ").append(fejlecSor + 1).append(". sorban");
                if (fejlecSorok > 1) {
                    sb.append(" (").append(fejlecSorok).append(" soros fejléc)");
                }
                sb.append('.');
            } else {
                sb.append(" Fejlécet nem találtam.");
            }
            if (megjegyzes != null && !megjegyzes.isBlank()) {
                sb.append(' ').append(megjegyzes);
            }
            return sb.toString();
        }
    }

    /** Egy munkalap vagy a CSV jelöltje a választóhoz és a diagnosztikához. */
    public static final class LapJelolt {
        public final int index;
        public final String nev;
        public final boolean rejtett;
        public final boolean fejlecVan;
        public final int tetelDb;
        public final String hiba;

        LapJelolt(int index, String nev, boolean rejtett, boolean fejlecVan, int tetelDb, String hiba) {
            this.index = index;
            this.nev = nev == null ? "" : nev;
            this.rejtett = rejtett;
            this.fejlecVan = fejlecVan;
            this.tetelDb = tetelDb;
            this.hiba = hiba == null ? "" : hiba;
        }

        public boolean hasznalhato() {
            return fejlecVan;
        }
    }

    /**
     * Fejléc címkék, előnézet és tételsorok az oszlopszerep-választóhoz.
     * Az árakat csak megjeleníti; a kalkulációt nem árazza.
     */
    public static final class OszlopKep {
        public final String lapNev;
        public final int lapIndex;
        public final int fejlecSor;
        public final int fejlecSorok;
        public final List<String> fejlecCimkek;
        /** Az első adatsorok, oszloponként a megjelenő szöveg. */
        public final List<List<String>> elonezet;
        /** Mennyiséggel rendelkező tételsorok cellaszövegei az árkitöltéshez. */
        public final List<List<String>> tetelCellak;
        public final int tetelDb;
        public final String megjegyzes;

        OszlopKep(String lapNev, int lapIndex, int fejlecSor, int fejlecSorok, List<String> fejlecCimkek,
                List<List<String>> elonezet, List<List<String>> tetelCellak, String megjegyzes) {
            this.lapNev = lapNev == null ? "" : lapNev;
            this.lapIndex = lapIndex;
            this.fejlecSor = fejlecSor;
            this.fejlecSorok = fejlecSorok;
            this.fejlecCimkek = fejlecCimkek == null ? List.of() : List.copyOf(fejlecCimkek);
            this.elonezet = elonezet == null ? List.of() : List.copyOf(elonezet);
            this.tetelCellak = tetelCellak == null ? List.of() : List.copyOf(tetelCellak);
            this.tetelDb = this.tetelCellak.size();
            this.megjegyzes = megjegyzes == null ? "" : megjegyzes;
        }
    }

    public static Eredmeny beolvas(File fajl) throws IOException {
        return beolvas(fajl, -1);
    }

    /**
     * @param lapIndex 0-alapú munkalap, vagy -1 az automatikus választáshoz.
     *                 Rejtett lap csak kifejezett indexszel olvasható.
     */
    public static Eredmeny beolvas(File fajl, int lapIndex) throws IOException {
        return beolvas(fajl, lapIndex, null);
    }

    /**
     * A felhasználó által megerősített oszlopszerepekkel olvas.
     * {@code mapping} null esetén a fejléc automatikus kiosztása marad.
     */
    public static Eredmeny beolvas(File fajl, int lapIndex, GipszKoltsegvetesOszlop mapping) throws IOException {
        if (fajl == null || !fajl.isFile()) {
            throw new IOException("A fájl nem olvasható.");
        }
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        if (nev.endsWith(".csv")) {
            if (lapIndex > 0) {
                throw new IOException("A CSV fájlnak csak egy lapja van.");
            }
            OlvasottLap olvasott = csvLap(fajl);
            return lapbol(olvasott.lap, fajl.getName(), 0, olvasott.figyelmeztetesek, mapping);
        }
        if (nev.endsWith(".xlsx") || nev.endsWith(".xls")) {
            return excelbol(fajl, lapIndex, mapping);
        }
        throw new IOException("Csak xlsx, xls vagy csv fájl olvasható.");
    }

    /**
     * A választófa sorai: tétel, fejezet, összesítő, üres. A {@link #beolvas} továbbra is
     * csak az árazható tételeket adja, az összesítőt kihagyja.
     */
    public static final class ValasztasiLap {
        public final List<GipszKoltsegvetesSor> sorok;
        public final String lapNev;
        public final int lapIndex;
        public final String fajlNev;

        ValasztasiLap(List<GipszKoltsegvetesSor> sorok, String lapNev, int lapIndex, String fajlNev) {
            this.sorok = sorok == null ? List.of() : sorok;
            this.lapNev = lapNev == null ? "" : lapNev;
            this.lapIndex = lapIndex;
            this.fajlNev = fajlNev == null ? "" : fajlNev;
        }
    }

    public static ValasztasiLap valasztasiLap(File fajl, int lapIndex, GipszKoltsegvetesOszlop mapping)
            throws IOException {
        if (fajl == null || !fajl.isFile()) {
            throw new IOException("A fájl nem olvasható.");
        }
        if (lapIndex < 0) {
            throw new IOException("A munkalap nincs kiválasztva.");
        }
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        if (nev.endsWith(".csv")) {
            if (lapIndex > 0) {
                throw new IOException("A CSV fájlnak csak egy lapja van.");
            }
            OlvasottLap olvasott = csvLap(fajl);
            return valasztasiLapbol(olvasott.lap, fajl.getName(), 0, fajl.getName(), mapping);
        }
        if (!nev.endsWith(".xlsx") && !nev.endsWith(".xls")) {
            throw new IOException("Csak xlsx, xls vagy csv fájl olvasható.");
        }
        DataFormatter formatter = new DataFormatter(new Locale("hu", "HU"));
        try (Workbook wb = WorkbookFactory.create(fajl)) {
            if (lapIndex >= wb.getNumberOfSheets()) {
                throw new IOException("A kért munkalap nem található.");
            }
            Sheet sheet = wb.getSheetAt(lapIndex);
            if (sheet == null) {
                throw new IOException("A kért munkalap nem olvasható.");
            }
            OlvasottLap olvasott = excelLap(sheet, formatter, evaluator(wb));
            return valasztasiLapbol(olvasott.lap, sheet.getSheetName(), lapIndex, fajl.getName(), mapping);
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            String uzenet = ex.getMessage() == null ? "" : ex.getMessage();
            throw new IOException(uzenet.isBlank() ? "A táblázat nem olvasható." : "A táblázat nem olvasható: " + uzenet, ex);
        }
    }

    /**
     * A kiválasztott lap fejléce, első adatsorai és tételcellái.
     * {@code lapIndex} kötelező, 0-alapú.
     */
    public static OszlopKep oszlopKep(File fajl, int lapIndex) throws IOException {
        if (fajl == null || !fajl.isFile()) {
            throw new IOException("A fájl nem olvasható.");
        }
        if (lapIndex < 0) {
            throw new IOException("A munkalap nincs kiválasztva.");
        }
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        if (nev.endsWith(".csv")) {
            if (lapIndex > 0) {
                throw new IOException("A CSV fájlnak csak egy lapja van.");
            }
            OlvasottLap olvasott = csvLap(fajl);
            return kepLapbol(olvasott.lap, fajl.getName(), 0, olvasott.figyelmeztetesek);
        }
        if (!nev.endsWith(".xlsx") && !nev.endsWith(".xls")) {
            throw new IOException("Csak xlsx, xls vagy csv fájl olvasható.");
        }
        DataFormatter formatter = new DataFormatter(new Locale("hu", "HU"));
        try (Workbook wb = WorkbookFactory.create(fajl)) {
            if (lapIndex >= wb.getNumberOfSheets()) {
                throw new IOException("A kért munkalap nem található.");
            }
            Sheet sheet = wb.getSheetAt(lapIndex);
            if (sheet == null) {
                throw new IOException("A kért munkalap nem olvasható.");
            }
            OlvasottLap olvasott = excelLap(sheet, formatter, evaluator(wb));
            return kepLapbol(olvasott.lap, sheet.getSheetName(), lapIndex, olvasott.figyelmeztetesek);
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            String uzenet = ex.getMessage() == null ? "" : ex.getMessage();
            throw new IOException(uzenet.isBlank() ? "A táblázat nem olvasható." : "A táblázat nem olvasható: " + uzenet, ex);
        }
    }

    /** Munkalapjelöltek. CSV-nél egyetlen lap. A rejtett lapok is szerepelnek. */
    public static List<LapJelolt> lapJelolttek(File fajl) throws IOException {
        if (fajl == null || !fajl.isFile()) {
            throw new IOException("A fájl nem olvasható.");
        }
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        if (nev.endsWith(".csv")) {
            try {
                Eredmeny eredmeny = beolvas(fajl, 0);
                return List.of(new LapJelolt(0, fajl.getName(), false, true, tetelDb(eredmeny), ""));
            } catch (IOException ex) {
                return List.of(new LapJelolt(0, fajl.getName(), false, false, 0, uzenet(ex)));
            }
        }
        if (!nev.endsWith(".xlsx") && !nev.endsWith(".xls")) {
            throw new IOException("Csak xlsx, xls vagy csv fájl olvasható.");
        }
        DataFormatter formatter = new DataFormatter(new Locale("hu", "HU"));
        List<LapJelolt> jeloltek = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(fajl)) {
            FormulaEvaluator evaluator = evaluator(wb);
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                Sheet sheet = wb.getSheetAt(i);
                boolean rejtett = wb.isSheetHidden(i) || wb.isSheetVeryHidden(i);
                String lapNev = sheet == null ? ("Lap " + (i + 1)) : sheet.getSheetName();
                if (sheet == null) {
                    jeloltek.add(new LapJelolt(i, lapNev, rejtett, false, 0, "A munkalap nem olvasható."));
                    continue;
                }
                try {
                    OlvasottLap olvasott = excelLap(sheet, formatter, evaluator);
                    Eredmeny eredmeny = lapbol(olvasott.lap, lapNev, i, olvasott.figyelmeztetesek, null);
                    jeloltek.add(new LapJelolt(i, lapNev, rejtett, true, tetelDb(eredmeny), ""));
                } catch (IOException ex) {
                    jeloltek.add(new LapJelolt(i, lapNev, rejtett, false, 0, uzenet(ex)));
                }
            }
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            String uzenet = ex.getMessage() == null ? "" : ex.getMessage();
            throw new IOException(uzenet.isBlank() ? "A táblázat nem olvasható." : "A táblázat nem olvasható: " + uzenet, ex);
        }
        return jeloltek;
    }

    /**
     * Látható, fejlécet tartalmazó lapok. Ha van tételes lap, a csak fejlécet
     * tartalmazó üres lapok kimaradnak. Több tételes lapnál a hívó választ.
     */
    public static List<LapJelolt> valaszthatoLapok(List<LapJelolt> jeloltek) {
        List<LapJelolt> lathato = new ArrayList<>();
        List<LapJelolt> teteles = new ArrayList<>();
        List<LapJelolt> rejtettTeteles = new ArrayList<>();
        if (jeloltek == null) {
            return lathato;
        }
        for (LapJelolt jelolt : jeloltek) {
            if (jelolt == null || !jelolt.hasznalhato()) {
                continue;
            }
            if (jelolt.rejtett) {
                if (jelolt.tetelDb > 0) {
                    rejtettTeteles.add(jelolt);
                }
                continue;
            }
            lathato.add(jelolt);
            if (jelolt.tetelDb > 0) {
                teteles.add(jelolt);
            }
        }
        if (!teteles.isEmpty()) {
            return teteles;
        }
        if (!lathato.isEmpty()) {
            return lathato;
        }
        return rejtettTeteles;
    }

    private static Eredmeny excelbol(File fajl, int kertLap) throws IOException {
        return excelbol(fajl, kertLap, null);
    }

    private static Eredmeny excelbol(File fajl, int kertLap, GipszKoltsegvetesOszlop mapping) throws IOException {
        DataFormatter formatter = new DataFormatter(new Locale("hu", "HU"));
        try (Workbook wb = WorkbookFactory.create(fajl)) {
            FormulaEvaluator evaluator = evaluator(wb);
            if (kertLap >= 0) {
                if (kertLap >= wb.getNumberOfSheets()) {
                    throw new IOException("A kért munkalap nem található.");
                }
                Sheet sheet = wb.getSheetAt(kertLap);
                if (sheet == null) {
                    throw new IOException("A kért munkalap nem olvasható.");
                }
                OlvasottLap olvasott = excelLap(sheet, formatter, evaluator);
                return lapbol(olvasott.lap, sheet.getSheetName(), kertLap, olvasott.figyelmeztetesek, mapping);
            }
            IOException utolso = null;
            Eredmeny uresFejlec = null;
            Eredmeny elsoTeteles = null;
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                if (wb.isSheetHidden(i) || wb.isSheetVeryHidden(i)) {
                    continue;
                }
                Sheet sheet = wb.getSheetAt(i);
                if (sheet == null) {
                    continue;
                }
                try {
                    OlvasottLap olvasott = excelLap(sheet, formatter, evaluator);
                    Eredmeny eredmeny = lapbol(olvasott.lap, sheet.getSheetName(), i, olvasott.figyelmeztetesek, mapping);
                    if (tetelDb(eredmeny) > 0) {
                        if (elsoTeteles == null) {
                            elsoTeteles = eredmeny;
                        }
                    } else if (uresFejlec == null) {
                        uresFejlec = eredmeny;
                    }
                } catch (IOException ex) {
                    utolso = ex;
                }
            }
            if (elsoTeteles != null) {
                return elsoTeteles;
            }
            if (uresFejlec != null) {
                return uresFejlec;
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

    private static FormulaEvaluator evaluator(Workbook wb) {
        try {
            return wb.getCreationHelper().createFormulaEvaluator();
        } catch (Exception ex) {
            return null;
        }
    }

    private static OlvasottLap excelLap(Sheet sheet, DataFormatter formatter, FormulaEvaluator evaluator) {
        List<List<Cella>> lap = new ArrayList<>();
        List<String> figyelmeztetesek = new ArrayList<>();
        boolean[] formulaHiany = {false};
        int utolsoSor = sheet.getLastRowNum();
        if (utolsoSor >= MAX_VIZSGALT_SOR) {
            figyelmeztetesek.add("A munkalap " + (utolsoSor + 1) + " sora közül csak az első "
                    + MAX_VIZSGALT_SOR + " sort vizsgáltam.");
        }
        int vege = Math.min(utolsoSor, MAX_VIZSGALT_SOR - 1);
        int szelesseg = hasznaltSzelesseg(sheet, vege);
        if (szelesseg > MAX_OSZLOP) {
            figyelmeztetesek.add("A munkalap " + szelesseg + " oszlopa közül csak az első "
                    + MAX_OSZLOP + " oszlopot olvastam.");
            szelesseg = MAX_OSZLOP;
        }
        for (int r = 0; r <= vege; r++) {
            List<Cella> sor = new ArrayList<>();
            for (int c = 0; c < szelesseg; c++) {
                sor.add(cella(origoCella(sheet, r, c), formatter, evaluator, formulaHiany, origoSor(sheet, r, c)));
            }
            lap.add(sor);
        }
        if (formulaHiany[0]) {
            figyelmeztetesek.add("Egyes képleteknek nem volt kiértékelhető vagy gyorsítótárazott értéke.");
        }
        return new OlvasottLap(lap, figyelmeztetesek);
    }

    private static int hasznaltSzelesseg(Sheet sheet, int vegeSor) {
        int szelesseg = 0;
        for (int r = 0; r <= vegeSor; r++) {
            Row row = sheet.getRow(r);
            if (row != null && row.getLastCellNum() > szelesseg) {
                szelesseg = row.getLastCellNum();
            }
        }
        for (CellRangeAddress tartomany : sheet.getMergedRegions()) {
            if (tartomany.getFirstRow() <= vegeSor && tartomany.getLastColumn() + 1 > szelesseg) {
                szelesseg = tartomany.getLastColumn() + 1;
            }
        }
        return Math.max(szelesseg, 0);
    }

    private static Cell origoCella(Sheet sheet, int sor, int oszlop) {
        for (CellRangeAddress tartomany : sheet.getMergedRegions()) {
            if (tartomany.isInRange(sor, oszlop)) {
                Row originSor = sheet.getRow(tartomany.getFirstRow());
                return originSor == null ? null : originSor.getCell(tartomany.getFirstColumn());
            }
        }
        Row row = sheet.getRow(sor);
        return row == null ? null : row.getCell(oszlop);
    }

    private static int origoSor(Sheet sheet, int sor, int oszlop) {
        for (CellRangeAddress tartomany : sheet.getMergedRegions()) {
            if (tartomany.isInRange(sor, oszlop)) {
                return tartomany.getFirstRow();
            }
        }
        return sor;
    }

    private static Cella cella(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator, boolean[] formulaHiany) {
        return cella(cell, formatter, evaluator, formulaHiany, -1);
    }

    private static Cella cella(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator, boolean[] formulaHiany,
            int origoSor) {
        if (cell == null) {
            return new Cella("", null, origoSor);
        }
        CellType tipus = cell.getCellType();
        if (tipus == CellType.FORMULA) {
            Cella kiertekelt = kepletCella(cell, formatter, evaluator);
            if (kiertekelt != null) {
                return new Cella(kiertekelt.szoveg, kiertekelt.szam, origoSor);
            }
            tipus = cell.getCachedFormulaResultType();
            if (tipus == CellType.BLANK || tipus == CellType.ERROR || tipus == CellType.FORMULA) {
                if (formulaHiany != null) {
                    formulaHiany[0] = true;
                }
                return new Cella("", null, origoSor);
            }
        }
        Cella ertek = ertekCella(cell, tipus, formatter, evaluator);
        return new Cella(ertek.szoveg, ertek.szam, origoSor);
    }

    private static Cella kepletCella(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (evaluator == null) {
            return null;
        }
        try {
            CellValue ertek = evaluator.evaluate(cell);
            if (ertek == null) {
                return null;
            }
            CellType tipus = ertek.getCellType();
            if (tipus == CellType.BLANK || tipus == CellType.ERROR) {
                return new Cella("", null);
            }
            String szoveg;
            try {
                szoveg = formatter.formatCellValue(cell, evaluator);
            } catch (Exception ex) {
                szoveg = "";
            }
            if (szoveg == null) {
                szoveg = "";
            }
            szoveg = szoveg.trim();
            if (tipus == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
                return new Cella(szoveg, ertek.getNumberValue());
            }
            if (tipus == CellType.BOOLEAN) {
                return new Cella(szoveg.isEmpty() ? String.valueOf(ertek.getBooleanValue()) : szoveg, null);
            }
            return new Cella(szoveg, null);
        } catch (Exception ex) {
            return null;
        }
    }

    private static Cella ertekCella(Cell cell, CellType tipus, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (tipus == CellType.BLANK || tipus == CellType.ERROR) {
            return new Cella("", null);
        }
        String szoveg;
        try {
            szoveg = evaluator == null ? formatter.formatCellValue(cell) : formatter.formatCellValue(cell, evaluator);
        } catch (Exception ex) {
            try {
                szoveg = formatter.formatCellValue(cell);
            } catch (Exception ignored) {
                szoveg = "";
            }
        }
        if (szoveg == null) {
            szoveg = "";
        }
        szoveg = szoveg.trim();
        if (tipus == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            double szam = cell.getCellType() == CellType.FORMULA
                    ? cell.getNumericCellValue()
                    : cell.getNumericCellValue();
            return new Cella(szoveg, szam);
        }
        return new Cella(szoveg, null);
    }

    private static OlvasottLap csvLap(File fajl) throws IOException {
        byte[] nyers = Files.readAllBytes(fajl.toPath());
        String szoveg = szovegkent(nyers);
        char elvalaszto = elvalaszto(szoveg);
        List<List<String>> tabla = csvBont(szoveg, elvalaszto);
        List<String> figyelmeztetesek = new ArrayList<>();
        if (tabla.size() > MAX_VIZSGALT_SOR) {
            figyelmeztetesek.add("A CSV " + tabla.size() + " sora közül csak az első "
                    + MAX_VIZSGALT_SOR + " sort vizsgáltam.");
        }
        int vege = Math.min(tabla.size(), MAX_VIZSGALT_SOR);
        List<List<Cella>> lap = new ArrayList<>();
        int maxOszlop = 0;
        for (int r = 0; r < vege; r++) {
            List<String> nyersSor = tabla.get(r);
            if (nyersSor != null && nyersSor.size() > maxOszlop) {
                maxOszlop = nyersSor.size();
            }
        }
        int oszlopDb = maxOszlop;
        if (oszlopDb > MAX_OSZLOP) {
            figyelmeztetesek.add("A CSV " + oszlopDb + " oszlopa közül csak az első "
                    + MAX_OSZLOP + " oszlopot olvastam.");
            oszlopDb = MAX_OSZLOP;
        }
        for (int r = 0; r < vege; r++) {
            List<String> nyersSor = tabla.get(r);
            List<Cella> cellak = new ArrayList<>();
            int db = nyersSor == null ? 0 : Math.min(nyersSor.size(), oszlopDb);
            for (int i = 0; i < db; i++) {
                String ertek = nyersSor.get(i) == null ? "" : nyersSor.get(i).trim();
                cellak.add(new Cella(ertek, null, r));
            }
            lap.add(cellak);
        }
        return new OlvasottLap(lap, figyelmeztetesek);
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

    private static Eredmeny lapbol(List<List<Cella>> lap, String lapNev, int lapIndex, List<String> figyelmeztetesek)
            throws IOException {
        return lapbol(lap, lapNev, lapIndex, figyelmeztetesek, null);
    }

    private static Eredmeny lapbol(List<List<Cella>> lap, String lapNev, int lapIndex, List<String> figyelmeztetesek,
            GipszKoltsegvetesOszlop mapping) throws IOException {
        FejlecTalalat fej = fejlecTalalat(lap);
        if (fej == null) {
            throw new IOException(fejlecHianyUzenet(lapNev));
        }
        int[] oszlop = oszlopKiosztas(fej.cellak, mapping);
        List<GipszKoltsegvetesSor> sorok = new ArrayList<>();
        List<GipszKoltsegvetesSor> szakaszok = new ArrayList<>();
        String fejezet = "";
        boolean csonka = false;
        int adatKezdet = fej.sor + fej.sorok;
        for (int r = adatKezdet; r < lap.size(); r++) {
            if (sorok.size() >= MAX_SOR) {
                csonka = true;
                break;
            }
            List<Cella> row = lap.get(r);
            String nev = szoveg(row, oszlop[NEV]);
            if (nev.isEmpty() || osszesito(nev) || ismeteltFejlec(nev, row, oszlop)
                    || osszevontFolytatas(row, oszlop[NEV], r)) {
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
            if (mennyCella != null && !mennyCella.szoveg.isBlank()) {
                Bontott bont = bontottMennyiseg(mennyCella.szoveg);
                if (menny == null) {
                    menny = bont.szam;
                }
                if (egysegNyers.isEmpty() && !bont.egyseg.isEmpty()) {
                    egysegNyers = bont.egyseg;
                }
            }
            if (menny == null) {
                GipszKoltsegvetesSor szakasz = ujSor(nev, row, oszlop, fejezet, 0, egysegNyers, lapNev, lapIndex, r);
                szakasz.szakasz = true;
                arakatRa(szakasz, row, mapping);
                szakaszok.add(szakasz);
                if (oszlop[FEJEZET] < 0) {
                    fejezet = nev;
                }
                continue;
            }
            String fejezetErtek = oszlop[FEJEZET] >= 0 ? fejezet : fejezet;
            GipszKoltsegvetesSor sor = ujSor(nev, row, oszlop, fejezetErtek,
                    menny, egysegNyers, lapNev, lapIndex, r);
            arakatRa(sor, row, mapping);
            sorok.add(sor);
        }
        List<String> megjegyzesek = new ArrayList<>();
        if (figyelmeztetesek != null) {
            megjegyzesek.addAll(figyelmeztetesek);
        }
        if (csonka) {
            megjegyzesek.add("Az első " + MAX_SOR + " tétel került beolvasásra.");
        }
        return new Eredmeny(sorok, szakaszok, String.join(" ", megjegyzesek), lapNev, lapIndex, fej.sor, fej.sorok);
    }

    private static ValasztasiLap valasztasiLapbol(List<List<Cella>> lap, String lapNev, int lapIndex, String fajlNev,
            GipszKoltsegvetesOszlop mapping) throws IOException {
        FejlecTalalat fej = fejlecTalalat(lap);
        if (fej == null) {
            throw new IOException(fejlecHianyUzenet(lapNev));
        }
        int[] oszlop = oszlopKiosztas(fej.cellak, mapping);
        List<GipszKoltsegvetesSor> sorok = new ArrayList<>();
        String fejezet = "";
        int adatKezdet = fej.sor + fej.sorok;
        int utolso = adatKezdet - 1;
        for (int r = lap.size() - 1; r >= adatKezdet; r--) {
            if (!uresCellaSor(lap.get(r))) {
                utolso = r;
                break;
            }
        }
        int tetelDb = 0;
        for (int r = adatKezdet; r <= utolso; r++) {
            if (tetelDb >= MAX_SOR) {
                break;
            }
            List<Cella> row = r < lap.size() ? lap.get(r) : List.of();
            String nev = szoveg(row, oszlop[NEV]);
            if (ismeteltFejlec(nev, row, oszlop) || osszevontFolytatas(row, oszlop[NEV], r)) {
                continue;
            }
            if (oszlop[FEJEZET] >= 0) {
                String f = szoveg(row, oszlop[FEJEZET]);
                if (!f.isEmpty() && !osszesito(f) && !fejlecSzoveg(f)) {
                    fejezet = f;
                }
            }
            if (uresCellaSor(row) || nev.isEmpty()) {
                GipszKoltsegvetesSor ures = ujSor(nev, row, oszlop, fejezet, 0, "", lapNev, lapIndex, r);
                ures.ures = true;
                sorok.add(ures);
                continue;
            }
            if (osszesito(nev)) {
                GipszKoltsegvetesSor ossz = ujSor(nev, row, oszlop, fejezet, 0, szoveg(row, oszlop[EGYSEG]),
                        lapNev, lapIndex, r);
                ossz.osszesito = true;
                arakatRa(ossz, row, mapping);
                sorok.add(ossz);
                continue;
            }
            Cella mennyCella = cella(row, oszlop[MENNY]);
            String egysegNyers = szoveg(row, oszlop[EGYSEG]);
            Double menny = mennyiseg(mennyCella);
            if (mennyCella != null && !mennyCella.szoveg.isBlank()) {
                Bontott bont = bontottMennyiseg(mennyCella.szoveg);
                if (menny == null) {
                    menny = bont.szam;
                }
                if (egysegNyers.isEmpty() && !bont.egyseg.isEmpty()) {
                    egysegNyers = bont.egyseg;
                }
            }
            if (menny == null) {
                GipszKoltsegvetesSor szakasz = ujSor(nev, row, oszlop, fejezet, 0, egysegNyers, lapNev, lapIndex, r);
                szakasz.szakasz = true;
                arakatRa(szakasz, row, mapping);
                sorok.add(szakasz);
                if (oszlop[FEJEZET] < 0) {
                    fejezet = nev;
                }
                continue;
            }
            GipszKoltsegvetesSor sor = ujSor(nev, row, oszlop, fejezet, menny, egysegNyers, lapNev, lapIndex, r);
            arakatRa(sor, row, mapping);
            sorok.add(sor);
            tetelDb++;
        }
        return new ValasztasiLap(sorok, lapNev, lapIndex, fajlNev);
    }

    private static int[] oszlopKiosztas(List<Cella> fejlec, GipszKoltsegvetesOszlop mapping) {
        int[] oszlop = oszlopok(fejlec);
        if (oszlop[MENNY] < 0 && oszlop[EGYSEG] > oszlop[NEV]) {
            for (int i = oszlop[NEV] + 1; i < oszlop[EGYSEG]; i++) {
                if (szerep(fejlec, i) < 0 && !arSzeru(fejlec, i)) {
                    oszlop[MENNY] = i;
                    break;
                }
            }
        }
        if (mapping == null) {
            return oszlop;
        }
        if (mapping.megnevezes >= 0) {
            oszlop[NEV] = mapping.megnevezes;
        }
        if (mapping.mennyiseg >= 0) {
            oszlop[MENNY] = mapping.mennyiseg;
        }
        if (mapping.egyseg >= 0) {
            oszlop[EGYSEG] = mapping.egyseg;
        }
        oszlop[TETEL] = mapping.tetelszam;
        oszlop[FEJEZET] = mapping.fejezet;
        return oszlop;
    }

    private static void arakatRa(GipszKoltsegvetesSor sor, List<Cella> row, GipszKoltsegvetesOszlop mapping) {
        if (sor == null || mapping == null) {
            return;
        }
        sor.meglevoEgysegar = cellaSzam(row, mapping.egysegar);
        sor.meglevoAnyagEgysegar = cellaSzam(row, mapping.anyagEgysegar);
        sor.meglevoDijEgysegar = cellaSzam(row, mapping.dijEgysegar);
        if (sor.meglevoEgysegar == null && sor.meglevoAnyagEgysegar != null && sor.meglevoDijEgysegar != null) {
            sor.meglevoEgysegar = sor.meglevoAnyagEgysegar + sor.meglevoDijEgysegar;
        } else if (sor.meglevoEgysegar == null && sor.meglevoAnyagEgysegar != null) {
            sor.meglevoEgysegar = sor.meglevoAnyagEgysegar;
        } else if (sor.meglevoEgysegar == null && sor.meglevoDijEgysegar != null) {
            sor.meglevoEgysegar = sor.meglevoDijEgysegar;
        }
    }

    private static Double cellaSzam(List<Cella> row, int oszlop) {
        if (oszlop < 0) {
            return null;
        }
        Cella cella = cella(row, oszlop);
        Double menny = mennyiseg(cella);
        if (menny != null) {
            return menny;
        }
        if (cella != null && cella.szoveg != null && !cella.szoveg.isBlank()) {
            return szam(cella.szoveg);
        }
        return null;
    }

    private static boolean uresCellaSor(List<Cella> row) {
        if (row == null || row.isEmpty()) {
            return true;
        }
        for (Cella cella : row) {
            if (cella != null && cella.szoveg != null && !cella.szoveg.isBlank()) {
                return false;
            }
        }
        return true;
    }

    static boolean osszesito(String nev) {
        return osszesitoBelso(nev);
    }

    private static final int ELONEZET_SOR = 8;

    private static OszlopKep kepLapbol(List<List<Cella>> lap, String lapNev, int lapIndex, List<String> figyelmeztetesek)
            throws IOException {
        FejlecTalalat fej = fejlecTalalat(lap);
        if (fej == null) {
            throw new IOException(fejlecHianyUzenet(lapNev));
        }
        int[] oszlop = oszlopok(fej.cellak);
        if (oszlop[MENNY] < 0 && oszlop[EGYSEG] > oszlop[NEV]) {
            for (int i = oszlop[NEV] + 1; i < oszlop[EGYSEG]; i++) {
                if (szerep(fej.cellak, i) < 0 && !arSzeru(fej.cellak, i)) {
                    oszlop[MENNY] = i;
                    break;
                }
            }
        }
        int szelesseg = 0;
        for (List<Cella> sor : lap) {
            if (sor != null && sor.size() > szelesseg) {
                szelesseg = sor.size();
            }
        }
        if (fej.cellak != null && fej.cellak.size() > szelesseg) {
            szelesseg = fej.cellak.size();
        }
        List<String> cimkek = new ArrayList<>();
        for (int i = 0; i < szelesseg; i++) {
            String cimke = szoveg(fej.cellak, i);
            if (cimke.isEmpty()) {
                cimke = "Oszlop " + GipszKoltsegvetesOszlop.oszlopBetu(i);
            }
            cimkek.add(cimke);
        }
        List<List<String>> elonezet = new ArrayList<>();
        List<List<String>> tetelCellak = new ArrayList<>();
        int adatKezdet = fej.sor + fej.sorok;
        for (int r = adatKezdet; r < lap.size(); r++) {
            List<Cella> row = lap.get(r);
            List<String> szovegek = sorSzovegek(row, szelesseg);
            if (elonezet.size() < ELONEZET_SOR && !uresSor(szovegek)) {
                elonezet.add(szovegek);
            }
            if (tetelCellak.size() >= MAX_SOR) {
                continue;
            }
            String nev = szoveg(row, oszlop[NEV]);
            if (nev.isEmpty() || osszesito(nev) || ismeteltFejlec(nev, row, oszlop)
                    || osszevontFolytatas(row, oszlop[NEV], r)) {
                continue;
            }
            Cella mennyCella = cella(row, oszlop[MENNY]);
            Double menny = mennyiseg(mennyCella);
            if (mennyCella != null && !mennyCella.szoveg.isBlank() && menny == null) {
                menny = bontottMennyiseg(mennyCella.szoveg).szam;
            }
            if (menny == null) {
                continue;
            }
            tetelCellak.add(szovegek);
        }
        String megjegyzes = figyelmeztetesek == null || figyelmeztetesek.isEmpty()
                ? "" : String.join(" ", figyelmeztetesek);
        return new OszlopKep(lapNev, lapIndex, fej.sor, fej.sorok, cimkek, elonezet, tetelCellak, megjegyzes);
    }

    private static List<String> sorSzovegek(List<Cella> row, int szelesseg) {
        List<String> szovegek = new ArrayList<>();
        for (int i = 0; i < szelesseg; i++) {
            szovegek.add(szoveg(row, i));
        }
        return szovegek;
    }

    private static boolean uresSor(List<String> szovegek) {
        if (szovegek == null) {
            return true;
        }
        for (String szoveg : szovegek) {
            if (szoveg != null && !szoveg.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private static GipszKoltsegvetesSor ujSor(String nev, List<Cella> row, int[] oszlop, String fejezet,
            double menny, String egysegNyers, String lapNev, int lapIndex, int forrasSor) {
        GipszKoltsegvetesSor sor = new GipszKoltsegvetesSor();
        sor.eredeti = nev;
        sor.tetelszam = szoveg(row, oszlop[TETEL]);
        sor.fejezet = fejezet == null ? "" : fejezet;
        sor.mennyiseg = menny;
        sor.fajlEgyseg = egysegNyers == null ? "" : egysegNyers;
        sor.egyseg = sor.fajlEgyseg.isBlank() ? "" : sor.fajlEgyseg.trim();
        sor.lapNev = lapNev == null ? "" : lapNev;
        sor.lapIndex = lapIndex;
        sor.forrasSor = forrasSor;
        return sor;
    }

    private static FejlecTalalat fejlecTalalat(List<List<Cella>> lap) {
        int vege = Math.min(lap.size(), 40);
        for (int r = 0; r < vege; r++) {
            if (r + 1 < lap.size()) {
                List<Cella> egyutt = osszefuz(lap.get(r), lap.get(r + 1));
                if (fejlecE(egyutt) && ketSorosFejlec(lap.get(r), lap.get(r + 1), egyutt)) {
                    return new FejlecTalalat(r, 2, egyutt);
                }
            }
            if (fejlecE(lap.get(r))) {
                return new FejlecTalalat(r, 1, lap.get(r));
            }
        }
        return null;
    }

    private static boolean ketSorosFejlec(List<Cella> elso, List<Cella> masodik, List<Cella> egyutt) {
        if (adatSor(masodik)) {
            return false;
        }
        // Az összesítő sor, például a fejléc fölötti „Összesen”, nem oszlopnév.
        if (osszesitoSor(elso)) {
            return false;
        }
        // Ha a második sor már teljes fejléc, az előző sor csak akkor tartozik hozzá,
        // ha maga is fejléc vagy oszlopcsoport (Anyag / Díj), nem cím vagy összegsor.
        if (fejlecE(masodik) && !fejlecCsoportSor(elso)) {
            return false;
        }
        if (!fejlecE(elso)) {
            return true;
        }
        return fejlecFolytatas(masodik) || fejlecE(masodik);
    }

    /** Összesítő sor: van „Összesen” vagy hasonló felirat, és a sor nem fejléc. */
    private static boolean osszesitoSor(List<Cella> sor) {
        if (sor == null || fejlecE(sor)) {
            return false;
        }
        for (Cella cella : sor) {
            if (cella != null && osszesitoBelso(cella.szoveg)) {
                return true;
            }
        }
        return false;
    }

    /** A felső sor fejléc vagy árcsoport, ezért a következő sorral összevonható. */
    private static boolean fejlecCsoportSor(List<Cella> sor) {
        if (sor == null || osszesitoSor(sor)) {
            return false;
        }
        if (fejlecE(sor) || fejlecFolytatas(sor)) {
            return true;
        }
        for (Cella cella : sor) {
            if (cella == null || cella.szoveg == null || cella.szoveg.isBlank()) {
                continue;
            }
            String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(cella.szoveg);
            if (kulcs.contains("anyag") || kulcs.contains("dij") || kulcs.contains("munkadij")) {
                return true;
            }
        }
        return false;
    }

    private static boolean fejlecE(List<Cella> sor) {
        int[] oszlop = oszlopok(sor);
        return oszlop[NEV] >= 0 && (oszlop[MENNY] >= 0 || oszlop[EGYSEG] >= 0);
    }

    private static boolean adatSor(List<Cella> sor) {
        if (sor == null) {
            return false;
        }
        boolean vanNev = false;
        boolean vanSzam = false;
        for (Cella cella : sor) {
            if (cella == null || cella.szoveg == null || cella.szoveg.isBlank()) {
                continue;
            }
            String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(cella.szoveg);
            if (fejlecJellegu(kulcs) || arSzeruKulcs(kulcs)) {
                continue;
            }
            if (cella.szam != null || szam(cella.szoveg) != null) {
                vanSzam = true;
            } else {
                vanNev = true;
            }
        }
        return vanNev && vanSzam;
    }

    private static boolean fejlecFolytatas(List<Cella> sor) {
        if (sor == null || adatSor(sor)) {
            return false;
        }
        for (Cella cella : sor) {
            if (cella == null || cella.szoveg == null || cella.szoveg.isBlank()) {
                continue;
            }
            String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(cella.szoveg);
            if (fejlecJellegu(kulcs) || arSzeruKulcs(kulcs) || kulcs.equals("anyag") || kulcs.equals("dij")
                    || kulcs.equals("munkadij") || kulcs.equals("netto") || kulcs.equals("brutto")) {
                return true;
            }
        }
        return false;
    }

    private static boolean fejlecJellegu(String kulcs) {
        if (kulcs == null || kulcs.isEmpty()) {
            return false;
        }
        return kulcs.contains("megnevez") || kulcs.contains("leiras") || kulcs.contains("menny")
                || kulcs.contains("mertekegyseg") || kulcs.equals("egyseg") || kulcs.equals("me")
                || kulcs.contains("tetelszam") || kulcs.contains("sorszam") || kulcs.contains("fejezet")
                || kulcs.contains("munkanem") || kulcs.equals("tetel");
    }

    private static List<Cella> osszefuz(List<Cella> elso, List<Cella> masodik) {
        int db = Math.max(elso == null ? 0 : elso.size(), masodik == null ? 0 : masodik.size());
        List<Cella> egyutt = new ArrayList<>();
        for (int i = 0; i < db; i++) {
            String a = szoveg(elso, i);
            String b = szoveg(masodik, i);
            String szoveg;
            if (a.isEmpty()) {
                szoveg = b;
            } else if (b.isEmpty() || a.equalsIgnoreCase(b)) {
                szoveg = a;
            } else {
                szoveg = a + " " + b;
            }
            egyutt.add(new Cella(szoveg, null, -1));
        }
        return egyutt;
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
        if (arSzeruKulcs(kulcs)) {
            return -1;
        }
        if (egysegOszlop(kulcs)) {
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

    static boolean arSzeruKulcs(String kulcs) {
        if (kulcs == null || kulcs.isEmpty()) {
            return false;
        }
        if (kulcs.contains("egysegar") || kulcs.contains("osszeg")) {
            return true;
        }
        for (String token : kulcs.split(" ")) {
            if (token.equals("ar") || token.equals("dij") || token.equals("ft")
                    || token.equals("netto") || token.equals("brutto")
                    || token.endsWith("dij") || (token.endsWith("ar") && token.length() > 2
                    && !token.equals("szam") && !token.contains("hatar"))) {
                return true;
            }
        }
        return false;
    }

    private static boolean arSzeru(List<Cella> sor, int index) {
        return arSzeruKulcs(GipszKoltsegvetesIlleszto.fejlecKulcs(szoveg(sor, index)));
    }

    private static boolean egysegOszlop(String kulcs) {
        return kulcs.equals("egyseg") || kulcs.equals("egys") || kulcs.equals("mertekegyseg") || kulcs.equals("me")
                || kulcs.equals("m e") || kulcs.equals("egyseg me") || kulcs.startsWith("egyseg ")
                || kulcs.contains("mertekegyseg");
    }

    private static boolean fejlecSzoveg(String nev) {
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(nev);
        return kulcs.equals("megnevezes") || kulcs.equals("leiras") || kulcs.equals("tetel")
                || kulcs.equals("mennyiseg") || kulcs.equals("egyseg") || arSzeruKulcs(kulcs);
    }

    /**
     * Ismételt fejléc csak mennyiség nélkül. A „felár” és a hasonló tételnév
     * az árszerű szóra még tétel marad, ha van mennyisége.
     */
    private static boolean ismeteltFejlec(String nev, List<Cella> row, int[] oszlop) {
        if (!fejlecSzoveg(nev)) {
            return false;
        }
        return !vanMennyiseg(row, oszlop);
    }

    private static boolean vanMennyiseg(List<Cella> row, int[] oszlop) {
        if (oszlop == null || oszlop.length <= MENNY) {
            return false;
        }
        Cella mennyCella = cella(row, oszlop[MENNY]);
        if (mennyiseg(mennyCella) != null) {
            return true;
        }
        return mennyCella != null && !mennyCella.szoveg.isBlank()
                && bontottMennyiseg(mennyCella.szoveg).szam != null;
    }

    private static boolean osszesitoBelso(String nev) {
        String kulcs = GipszKoltsegvetesIlleszto.fejlecKulcs(nev);
        if (kulcs.isEmpty()) {
            return false;
        }
        if (kulcs.equals("osszesen") || kulcs.equals("mindosszesen") || kulcs.equals("reszosszesen")
                || kulcs.equals("vegosszesen") || kulcs.equals("osszesenben") || kulcs.equals("atvitel")
                || kulcs.equals("athozat") || kulcs.equals("afa") || kulcs.equals("afa osszeg")
                || kulcs.equals("osszesen netto") || kulcs.equals("osszesen brutto")) {
            return true;
        }
        return kulcs.startsWith("osszesen ") || kulcs.startsWith("mindosszesen")
                || kulcs.endsWith(" osszesen") || kulcs.contains("mindosszesen")
                || kulcs.startsWith("atvitel ") || kulcs.startsWith("athozat ")
                || kulcs.contains("netto osszesen") || kulcs.contains("brutto osszesen")
                || kulcs.startsWith("afa ");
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
        } else if (pont >= 0) {
            t = pontEzresVagyTizedes(t);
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

    /** Egy pont és pontosan 3 számjegy utána, vessző nélkül: magyar ezres tagolás. */
    private static String pontEzresVagyTizedes(String t) {
        int elso = t.indexOf('.');
        int utolso = t.lastIndexOf('.');
        if (elso != utolso) {
            return t.replace(".", "");
        }
        String egesz = t.substring(0, elso).replace("-", "").replace("+", "");
        String tort = t.substring(elso + 1);
        if (tort.length() == 3 && csakSzamjegy(tort) && !egesz.isEmpty() && csakSzamjegy(egesz)) {
            return t.replace(".", "");
        }
        return t;
    }

    private static boolean csakSzamjegy(String t) {
        for (int i = 0; i < t.length(); i++) {
            if (!Character.isDigit(t.charAt(i))) {
                return false;
            }
        }
        return !t.isEmpty();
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

    /** Függőlegesen összevont név/mennyiség: csak az origó sor a tétel. */
    private static boolean osszevontFolytatas(List<Cella> row, int nevOszlop, int sorIndex) {
        Cella nev = cella(row, nevOszlop);
        return nev != null && nev.origoSor >= 0 && nev.origoSor < sorIndex;
    }

    private static int tetelDb(Eredmeny eredmeny) {
        return eredmeny == null || eredmeny.sorok == null ? 0 : eredmeny.sorok.size();
    }

    private static String fejlecHianyUzenet(String lapNev) {
        if (lapNev == null || lapNev.isBlank()) {
            return "A fájlban nem találtam fejlécet (megnevezés, mennyiség vagy egység).";
        }
        return "A(z) \"" + lapNev + "\" munkalapon nem találtam fejlécet (megnevezés, mennyiség vagy egység).";
    }

    private static String uzenet(Exception ex) {
        if (ex == null || ex.getMessage() == null || ex.getMessage().isBlank()) {
            return "A táblázat nem olvasható.";
        }
        return ex.getMessage();
    }

    private static final class Cella {
        final String szoveg;
        final Double szam;
        final int origoSor;

        Cella(String szoveg, Double szam) {
            this(szoveg, szam, -1);
        }

        Cella(String szoveg, Double szam, int origoSor) {
            this.szoveg = szoveg == null ? "" : szoveg;
            this.szam = szam;
            this.origoSor = origoSor;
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

    private static final class OlvasottLap {
        final List<List<Cella>> lap;
        final List<String> figyelmeztetesek;

        OlvasottLap(List<List<Cella>> lap, List<String> figyelmeztetesek) {
            this.lap = lap;
            this.figyelmeztetesek = figyelmeztetesek == null ? List.of() : figyelmeztetesek;
        }
    }

    private static final class FejlecTalalat {
        final int sor;
        final int sorok;
        final List<Cella> cellak;

        FejlecTalalat(int sor, int sorok, List<Cella> cellak) {
            this.sor = sor;
            this.sorok = sorok;
            this.cellak = cellak;
        }
    }
}
