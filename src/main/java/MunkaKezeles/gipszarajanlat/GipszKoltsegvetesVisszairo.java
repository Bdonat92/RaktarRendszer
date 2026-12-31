package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;

/**
 * Árak visszaírása az árazatlan költségvetés másolatába.
 * A GipszSzamitas képleteit nem hívja újra: a már kiszámolt
 * {@link GipszSorEredmeny} egységárait és sorösszegeit írja.
 * A vevői {@link GipszExcel} exportot nem terheli.
 */
public final class GipszKoltsegvetesVisszairo {

    private GipszKoltsegvetesVisszairo() {
    }

    public static final class VisszairasHiba extends IOException {
        public final boolean zarolt;

        public VisszairasHiba(String uzenet) {
            this(uzenet, false);
        }

        public VisszairasHiba(String uzenet, boolean zarolt) {
            super(uzenet);
            this.zarolt = zarolt;
        }
    }

    public static final class SorTetel {
        public int forrasSor;
        public String felirat = "";
        public String eredetiSzoveg = "";
        public double mennyiseg;
        public Double anyagEgysegar;
        public Double dijEgysegar;
        public Double egysegar;
        public Double anyagOsszeg;
        public Double dijOsszeg;
        public Double sorosszeg;
        public String kihagyasOk = "";
    }

    public static final class Terv {
        public File olvasandoFajl;
        public File eredetiFajl;
        public File masolatCel;
        public String lapNev = "";
        public int lapIndex;
        public GipszKoltsegvetesOszlop mapping;
        public boolean kedvezmenyesArak;
        public boolean vanKitoltottAr;
        public boolean csv;
        /** A terv forintban marad. A fájlba íráskor vált euróra, ha be van kapcsolva. */
        public boolean euroKimenet;
        public double euroArfolyam;
        public final List<SorTetel> irando = new ArrayList<>();
        public final List<SorTetel> kihagyott = new ArrayList<>();
        public String oszlopFelirat = "";
    }

    public static final class Eredmeny {
        public File celFajl;
        public int irtSor;
        public int kihagyottCella;
    }

    /**
     * Forrás, lap, mapping és számolt sorok ellenőrzése. Hiány esetén kivétel,
     * a fájlhoz nem nyúl.
     */
    public static Terv terv(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny) throws VisszairasHiba {
        if (ajanlat == null) {
            throw new VisszairasHiba("Nincs megnyitott kalkuláció.");
        }
        if (eredmeny == null || eredmeny.sorok == null) {
            throw new VisszairasHiba("A visszaírás előtt a számítás nem készült el.");
        }
        String euroHiba = GipszEuroKimenet.ellenorzes(ajanlat);
        if (!euroHiba.isEmpty()) {
            throw new VisszairasHiba(euroHiba);
        }
        GipszKoltsegvetesOszlop mapping = ajanlat.koltsegvetesOszlop;
        if (mapping == null) {
            throw new VisszairasHiba("Hiányzik a költségvetés oszlopkiosztása. A visszaírás megszakadt.");
        }
        if (!mapping.vanEgysegarOszlop()) {
            throw new VisszairasHiba("Nincs kijelölt egységár oszlop. A visszaírás megszakadt.");
        }
        Integer lapIndex = ajanlat.koltsegvetesLapIndex;
        if (lapIndex == null && mapping.lapIndex >= 0) {
            lapIndex = mapping.lapIndex;
        }
        if (lapIndex == null || lapIndex < 0) {
            throw new VisszairasHiba("Hiányzik a költségvetés munkalapja. A visszaírás megszakadt.");
        }
        File olvasando = forrasFajl(ajanlat);
        Terv terv = new Terv();
        terv.olvasandoFajl = olvasando;
        terv.eredetiFajl = fajlHaVan(ajanlat.koltsegvetesForrasUt);
        terv.mapping = mapping;
        terv.lapIndex = lapIndex;
        terv.lapNev = lapNev(ajanlat, mapping);
        terv.csv = csvFajl(olvasando);
        terv.euroKimenet = ajanlat.euroKimenet;
        terv.euroArfolyam = ajanlat.euroArfolyam;
        terv.kedvezmenyesArak = kedvezmenyJelen(ajanlat, eredmeny);
        terv.masolatCel = alapMasolatUt(terv.eredetiFajl != null ? terv.eredetiFajl : olvasando);
        terv.oszlopFelirat = oszlopFelirat(mapping);
        tetelek(ajanlat, eredmeny, terv);
        if (terv.irando.isEmpty() && terv.kihagyott.isEmpty()) {
            throw new VisszairasHiba("Nincs forrásazonosítóval rendelkező, árazott tétel a visszaíráshoz.");
        }
        ellenorizLapEsSorok(terv);
        terv.vanKitoltottAr = vanKitoltottAr(terv);
        return terv;
    }

    public static File alapMasolatUt(File forras) {
        if (forras == null) {
            return null;
        }
        String nev = forras.getName();
        int pont = nev.lastIndexOf('.');
        String torzs = pont > 0 ? nev.substring(0, pont) : nev;
        String kit = pont > 0 ? nev.substring(pont) : "";
        File szulo = forras.getParentFile();
        return new File(szulo == null ? new File(".") : szulo, torzs + "_arazott" + kit);
    }

    public static Eredmeny ir(Terv terv, File cel, boolean kitoltottFelulir) throws VisszairasHiba {
        if (terv == null || terv.olvasandoFajl == null || cel == null) {
            throw new VisszairasHiba("A visszaírás célfájlja hiányzik.");
        }
        File celAbs = cel.getAbsoluteFile();
        File forrasAbs = terv.olvasandoFajl.getAbsoluteFile();
        try {
            if (!celAbs.equals(forrasAbs)) {
                File szulo = celAbs.getParentFile();
                if (szulo != null && !szulo.isDirectory() && !szulo.mkdirs()) {
                    throw new VisszairasHiba("A célmappa nem hozható létre: " + szulo.getAbsolutePath());
                }
                Files.copy(forrasAbs.toPath(), celAbs.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw zaroltVagyEgyeb(celAbs, ex);
        }
        try {
            Eredmeny eredmeny = new Eredmeny();
            eredmeny.celFajl = celAbs;
            if (terv.csv) {
                csvIr(terv, celAbs, kitoltottFelulir, eredmeny);
            } else {
                excelIr(terv, celAbs, kitoltottFelulir, eredmeny);
            }
            return eredmeny;
        } catch (VisszairasHiba ex) {
            throw ex;
        } catch (IOException ex) {
            throw zaroltVagyEgyeb(celAbs, ex);
        }
    }

    static File forrasFajl(GipszArajanlat ajanlat) throws VisszairasHiba {
        if (ajanlat == null) {
            throw new VisszairasHiba("Nincs megnyitott kalkuláció.");
        }
        String forrasUt = ajanlat.koltsegvetesForrasUt;
        String masolatUt = ajanlat.koltsegvetesMasolatUt;
        boolean vanUt = (forrasUt != null && !forrasUt.isBlank())
                || (masolatUt != null && !masolatUt.isBlank());
        if (!vanUt) {
            throw new VisszairasHiba("Hiányzik a költségvetés forrásútvonala. A visszaírás megszakadt.");
        }
        File eredeti = fajlHaVan(forrasUt);
        if (eredeti != null) {
            return eredeti;
        }
        File masolat = fajlHaVan(masolatUt);
        if (masolat != null) {
            return masolat;
        }
        throw new VisszairasHiba("A költségvetés forrása és a munkamásolat sem található. A visszaírás megszakadt.");
    }

    private static void tetelek(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny, Terv terv) {
        int index = 0;
        if (ajanlat.helyisegek == null) {
            return;
        }
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely == null || hely.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : hely.feluletek) {
                if (felulet == null) {
                    continue;
                }
                GipszSorEredmeny sor = index < eredmeny.sorok.size() ? eredmeny.sorok.get(index) : null;
                index++;
                if (felulet.forrasSor == null || felulet.forrasSor < 0) {
                    continue;
                }
                SorTetel tetel = new SorTetel();
                tetel.forrasSor = felulet.forrasSor;
                tetel.felirat = GipszKoltsegvetesAzonossag.forrasSorFelirat(felulet);
                tetel.eredetiSzoveg = felulet.eredetiSzoveg == null || felulet.eredetiSzoveg.isBlank()
                        ? (felulet.nev == null ? "" : felulet.nev)
                        : felulet.eredetiSzoveg;
                if (sor == null || !vanAr(sor)) {
                    tetel.kihagyasOk = "Hiányzó ár";
                    terv.kihagyott.add(tetel);
                    continue;
                }
                // A beemelés után módosított mennyiség a kalkuláció soráé, nem a fájl régi mennyiségéé.
                tetel.mennyiseg = sor.mennyiseg;
                toltArakat(tetel, sor, ajanlat, terv.kedvezmenyesArak);
                terv.irando.add(tetel);
            }
        }
    }

    private static boolean vanAr(GipszSorEredmeny sor) {
        return sor != null
                && !Double.isNaN(sor.vallaltAnyagEgyseg) && !Double.isInfinite(sor.vallaltAnyagEgyseg)
                && !Double.isNaN(sor.vallaltMunkaEgyseg) && !Double.isInfinite(sor.vallaltMunkaEgyseg);
    }

    private static void toltArakat(SorTetel tetel, GipszSorEredmeny sor, GipszArajanlat ajanlat,
            boolean kedvezmeny) {
        double anyagEgyseg = kedvezmeny ? sor.kedvezmenyesAnyagEgyseg : sor.vallaltAnyagEgyseg;
        double dijEgyseg = kedvezmeny ? sor.kedvezmenyesMunkaEgyseg : sor.vallaltMunkaEgyseg;
        tetel.anyagEgysegar = anyagEgyseg;
        tetel.dijEgysegar = dijEgyseg;
        tetel.egysegar = anyagEgyseg + dijEgyseg;
        if (!kedvezmeny) {
            tetel.anyagOsszeg = sor.anyag;
            tetel.dijOsszeg = sor.munkadij;
            tetel.sorosszeg = sor.osszesen;
            return;
        }
        tetel.anyagOsszeg = kedvezmenyesAnyagOsszeg(sor, ajanlat);
        tetel.dijOsszeg = kedvezmenyesDijOsszeg(sor, ajanlat);
        tetel.sorosszeg = sor.kedvezmenyesOsszesen;
    }

    /**
     * A kedvezményes sorösszeg a GipszSzamitas már kiszámolt kedvezmenyesOsszesen
     * mezőjéből jön. Az anyag/díj bontás ugyanazt a forintkerekítést követi,
     * új haszon- vagy görbeszámítás nélkül.
     */
    private static double kedvezmenyesAnyagOsszeg(GipszSorEredmeny sor, GipszArajanlat ajanlat) {
        if (sor.kedvezmenyesAnyagKezi != null) {
            return kerekFt(sor.kedvezmenyesAnyagKezi * sor.mennyiseg);
        }
        return kedvezmenyesFt(sor.anyag, GipszSzamitas.anyagKedvezmenySzazalek(ajanlat));
    }

    private static double kedvezmenyesDijOsszeg(GipszSorEredmeny sor, GipszArajanlat ajanlat) {
        if (sor.kedvezmenyesMunkadijKezi != null) {
            return kerekFt(sor.kedvezmenyesMunkadijKezi * sor.mennyiseg);
        }
        return kedvezmenyesFt(sor.munkadij, GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat));
    }

    static boolean kedvezmenyJelen(GipszArajanlat ajanlat, GipszSzamitasEredmeny eredmeny) {
        if (GipszSzamitas.vanKedvezmeny(GipszSzamitas.anyagKedvezmenySzazalek(ajanlat))
                || GipszSzamitas.vanKedvezmeny(GipszSzamitas.munkadijKedvezmenySzazalek(ajanlat))) {
            return true;
        }
        if (eredmeny != null && GipszSzamitas.kedvezmenyFtLatszik(eredmeny.kedvezmeny)) {
            return true;
        }
        if (ajanlat == null || ajanlat.helyisegek == null) {
            return false;
        }
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely == null || hely.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : hely.feluletek) {
                if (felulet != null && (felulet.kedvezmenyesAnyagKezi != null
                        || felulet.kedvezmenyesMunkadijKezi != null)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void ellenorizLapEsSorok(Terv terv) throws VisszairasHiba {
        try {
            if (terv.csv) {
                List<List<String>> tabla = csvTabla(terv.olvasandoFajl);
                int max = tabla.size();
                for (SorTetel tetel : terv.irando) {
                    if (tetel.forrasSor < 0 || tetel.forrasSor >= max) {
                        throw new VisszairasHiba("A forrássor hiányzik a költségvetésből: "
                                + (tetel.forrasSor + 1) + ". A visszaírás megszakadt.");
                    }
                }
                return;
            }
            try (Workbook wb = WorkbookFactory.create(terv.olvasandoFajl, null, true)) {
                if (terv.lapIndex >= wb.getNumberOfSheets()) {
                    throw new VisszairasHiba("A költségvetés munkalapja hiányzik. A visszaírás megszakadt.");
                }
                Sheet sheet = wb.getSheetAt(terv.lapIndex);
                if (terv.lapNev != null && !terv.lapNev.isBlank()
                        && sheet.getSheetName() != null
                        && !terv.lapNev.equals(sheet.getSheetName())) {
                    throw new VisszairasHiba("A költségvetés munkalapja nem egyezik a mentett lappal. "
                            + "A visszaírás megszakadt.");
                }
                int max = sheet.getLastRowNum();
                for (SorTetel tetel : terv.irando) {
                    if (tetel.forrasSor < 0 || tetel.forrasSor > max) {
                        throw new VisszairasHiba("A forrássor hiányzik a költségvetésből: "
                                + (tetel.forrasSor + 1) + ". A visszaírás megszakadt.");
                    }
                }
            }
        } catch (VisszairasHiba ex) {
            throw ex;
        } catch (Exception ex) {
            throw new VisszairasHiba("A költségvetés nem olvasható a visszaíráshoz: " + uzenet(ex));
        }
    }

    private static boolean vanKitoltottAr(Terv terv) throws VisszairasHiba {
        try {
            if (terv.csv) {
                List<List<String>> tabla = csvTabla(terv.olvasandoFajl);
                for (SorTetel tetel : terv.irando) {
                    List<String> sor = tabla.get(tetel.forrasSor);
                    for (int oszlop : arOszlopok(terv.mapping)) {
                        if (cellaKitoltott(cellaSzoveg(sor, oszlop))) {
                            return true;
                        }
                    }
                }
                return false;
            }
            try (Workbook wb = WorkbookFactory.create(terv.olvasandoFajl, null, true)) {
                Sheet sheet = wb.getSheetAt(terv.lapIndex);
                for (SorTetel tetel : terv.irando) {
                    for (int oszlop : arOszlopok(terv.mapping)) {
                        Cell cell = origoCella(sheet, tetel.forrasSor, oszlop, false);
                        if (excelCellaKitoltott(cell)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (VisszairasHiba ex) {
            throw ex;
        } catch (Exception ex) {
            throw new VisszairasHiba("A költségvetés árai nem olvashatók: " + uzenet(ex));
        }
    }

    private static void excelIr(Terv terv, File cel, boolean kitoltottFelulir, Eredmeny eredmeny)
            throws IOException {
        Workbook wb;
        try (var in = Files.newInputStream(cel.toPath())) {
            wb = WorkbookFactory.create(in);
        }
        try (wb) {
            Sheet sheet = wb.getSheetAt(terv.lapIndex);
            for (SorTetel tetel : terv.irando) {
                boolean irt = false;
                irt |= excelAr(sheet, tetel.forrasSor, terv.mapping.anyagEgysegar,
                        kimenetiAr(terv, tetel.anyagEgysegar), false, kitoltottFelulir, eredmeny);
                irt |= excelAr(sheet, tetel.forrasSor, terv.mapping.dijEgysegar,
                        kimenetiAr(terv, tetel.dijEgysegar), false, kitoltottFelulir, eredmeny);
                irt |= excelAr(sheet, tetel.forrasSor, terv.mapping.egysegar,
                        kimenetiAr(terv, tetel.egysegar), false, kitoltottFelulir, eredmeny);
                irt |= excelAr(sheet, tetel.forrasSor, terv.mapping.anyagOsszeg,
                        kimenetiAr(terv, tetel.anyagOsszeg), true, kitoltottFelulir, eredmeny);
                irt |= excelAr(sheet, tetel.forrasSor, terv.mapping.dijOsszeg,
                        kimenetiAr(terv, tetel.dijOsszeg), true, kitoltottFelulir, eredmeny);
                irt |= excelAr(sheet, tetel.forrasSor, terv.mapping.sorosszeg,
                        kimenetiAr(terv, tetel.sorosszeg), true, kitoltottFelulir, eredmeny);
                if (irt) {
                    eredmeny.irtSor++;
                }
            }
            try (var out = Files.newOutputStream(cel.toPath())) {
                wb.write(out);
            }
        }
    }

    /**
     * Képletet nem ír felül. Összevont tartománynál csak az origó cellát írja.
     *
     * @return igaz, ha a cellába került érték
     */
    private static boolean excelAr(Sheet sheet, int sorIndex, int oszlop, Double ertek, boolean osszeg,
            boolean kitoltottFelulir, Eredmeny eredmeny) {
        if (oszlop < 0 || ertek == null) {
            return false;
        }
        Cell cell = origoCella(sheet, sorIndex, oszlop, true);
        if (cell == null) {
            return false;
        }
        if (cell.getCellType() == CellType.FORMULA) {
            return false;
        }
        if (!kitoltottFelulir && excelCellaKitoltott(cell)) {
            eredmeny.kihagyottCella++;
            return false;
        }
        cell.setCellValue(ertek);
        return true;
    }

    private static Cell origoCella(Sheet sheet, int sorIndex, int oszlop, boolean letrehoz) {
        int origoSor = sorIndex;
        int origoOszlop = oszlop;
        for (CellRangeAddress tartomany : sheet.getMergedRegions()) {
            if (tartomany.isInRange(sorIndex, oszlop)) {
                origoSor = tartomany.getFirstRow();
                origoOszlop = tartomany.getFirstColumn();
                break;
            }
        }
        Row row = sheet.getRow(origoSor);
        if (row == null) {
            if (!letrehoz) {
                return null;
            }
            row = sheet.createRow(origoSor);
        }
        Cell cell = row.getCell(origoOszlop);
        if (cell == null && letrehoz) {
            cell = row.createCell(origoOszlop);
        }
        return cell;
    }

    private static boolean excelCellaKitoltott(Cell cell) {
        if (cell == null) {
            return false;
        }
        CellType tipus = cell.getCellType();
        if (tipus == CellType.FORMULA) {
            return true;
        }
        if (tipus == CellType.NUMERIC) {
            return true;
        }
        if (tipus == CellType.STRING) {
            return cellaKitoltott(cell.getStringCellValue());
        }
        return false;
    }

    private static void csvIr(Terv terv, File cel, boolean kitoltottFelulir, Eredmeny eredmeny)
            throws IOException {
        byte[] nyers = Files.readAllBytes(cel.toPath());
        boolean bom = nyers.length >= 3 && (nyers[0] & 0xFF) == 0xEF
                && (nyers[1] & 0xFF) == 0xBB && (nyers[2] & 0xFF) == 0xBF;
        String szoveg = szovegkent(nyers);
        char elvalaszto = elvalaszto(szoveg);
        String sorveg = szoveg.contains("\r\n") ? "\r\n" : "\n";
        List<List<String>> tabla = csvBont(szoveg, elvalaszto);
        Map<Integer, SorTetel> szerint = new LinkedHashMap<>();
        for (SorTetel tetel : terv.irando) {
            szerint.put(tetel.forrasSor, tetel);
        }
        for (Map.Entry<Integer, SorTetel> bejegyzes : szerint.entrySet()) {
            int r = bejegyzes.getKey();
            SorTetel tetel = bejegyzes.getValue();
            while (tabla.size() <= r) {
                tabla.add(new ArrayList<>());
            }
            List<String> sor = tabla.get(r);
            boolean irt = false;
            irt |= csvAr(sor, terv.mapping.anyagEgysegar, kimenetiAr(terv, tetel.anyagEgysegar), false, kitoltottFelulir, eredmeny);
            irt |= csvAr(sor, terv.mapping.dijEgysegar, kimenetiAr(terv, tetel.dijEgysegar), false, kitoltottFelulir, eredmeny);
            irt |= csvAr(sor, terv.mapping.egysegar, kimenetiAr(terv, tetel.egysegar), false, kitoltottFelulir, eredmeny);
            irt |= csvAr(sor, terv.mapping.anyagOsszeg, kimenetiAr(terv, tetel.anyagOsszeg), true, kitoltottFelulir, eredmeny);
            irt |= csvAr(sor, terv.mapping.dijOsszeg, kimenetiAr(terv, tetel.dijOsszeg), true, kitoltottFelulir, eredmeny);
            irt |= csvAr(sor, terv.mapping.sorosszeg, kimenetiAr(terv, tetel.sorosszeg), true, kitoltottFelulir, eredmeny);
            if (irt) {
                eredmeny.irtSor++;
            }
        }
        String ki = csvSzoveg(tabla, elvalaszto, sorveg);
        byte[] adat = ki.getBytes(bom || utf8(nyers) ? StandardCharsets.UTF_8 : Charset.forName("windows-1250"));
        if (bom) {
            byte[] bomAdat = new byte[adat.length + 3];
            bomAdat[0] = (byte) 0xEF;
            bomAdat[1] = (byte) 0xBB;
            bomAdat[2] = (byte) 0xBF;
            System.arraycopy(adat, 0, bomAdat, 3, adat.length);
            adat = bomAdat;
        }
        Files.write(cel.toPath(), adat);
    }

    private static boolean csvAr(List<String> sor, int oszlop, Double ertek, boolean osszeg,
            boolean kitoltottFelulir, Eredmeny eredmeny) {
        if (oszlop < 0 || ertek == null || sor == null) {
            return false;
        }
        while (sor.size() <= oszlop) {
            sor.add("");
        }
        String meglevo = sor.get(oszlop);
        if (meglevo != null && meglevo.trim().startsWith("=")) {
            return false;
        }
        if (!kitoltottFelulir && cellaKitoltott(meglevo)) {
            eredmeny.kihagyottCella++;
            return false;
        }
        sor.set(oszlop, csvSzam(ertek));
        return true;
    }

    private static String csvSzam(double ertek) {
        if (Math.abs(ertek - Math.rint(ertek)) < 1e-9) {
            return Long.toString(Math.round(ertek));
        }
        String s = BigDecimal.valueOf(ertek).stripTrailingZeros().toPlainString();
        return s.replace('.', ',');
    }

    private static List<List<String>> csvTabla(File fajl) throws IOException {
        byte[] nyers = Files.readAllBytes(fajl.toPath());
        String szoveg = szovegkent(nyers);
        return csvBont(szoveg, elvalaszto(szoveg));
    }

    private static List<Integer> arOszlopok(GipszKoltsegvetesOszlop mapping) {
        List<Integer> lista = new ArrayList<>();
        if (mapping == null) {
            return lista;
        }
        addOszlop(lista, mapping.anyagEgysegar);
        addOszlop(lista, mapping.dijEgysegar);
        addOszlop(lista, mapping.egysegar);
        addOszlop(lista, mapping.anyagOsszeg);
        addOszlop(lista, mapping.dijOsszeg);
        addOszlop(lista, mapping.sorosszeg);
        return lista;
    }

    private static void addOszlop(List<Integer> lista, int oszlop) {
        if (oszlop >= 0 && !lista.contains(oszlop)) {
            lista.add(oszlop);
        }
    }

    private static boolean cellaKitoltott(String szoveg) {
        if (szoveg == null) {
            return false;
        }
        String t = szoveg.trim();
        if (t.isEmpty()) {
            return false;
        }
        return GipszKoltsegvetesOlvaso.szam(t) != null || t.startsWith("=");
    }

    private static String cellaSzoveg(List<String> sor, int oszlop) {
        if (sor == null || oszlop < 0 || oszlop >= sor.size() || sor.get(oszlop) == null) {
            return "";
        }
        return sor.get(oszlop);
    }

    private static String oszlopFelirat(GipszKoltsegvetesOszlop mapping) {
        List<String> lista = new ArrayList<>();
        for (GipszKoltsegvetesOszlop.Szerep szerep : GipszKoltsegvetesOszlop.Szerep.values()) {
            if (!szerep.arSzerep()) {
                continue;
            }
            int oszlop = mapping.oszlop(szerep);
            if (oszlop >= 0) {
                lista.add(szerep.cimke + " (" + GipszKoltsegvetesOszlop.oszlopBetu(oszlop) + ")");
            }
        }
        return String.join(", ", lista);
    }

    private static String lapNev(GipszArajanlat ajanlat, GipszKoltsegvetesOszlop mapping) {
        if (ajanlat.koltsegvetesLapNev != null && !ajanlat.koltsegvetesLapNev.isBlank()) {
            return ajanlat.koltsegvetesLapNev;
        }
        return mapping == null || mapping.lapNev == null ? "" : mapping.lapNev;
    }

    private static File fajlHaVan(String ut) {
        if (ut == null || ut.isBlank()) {
            return null;
        }
        File fajl = new File(ut);
        return fajl.isFile() ? fajl : null;
    }

    private static boolean csvFajl(File fajl) {
        return fajl != null && fajl.getName().toLowerCase(Locale.ROOT).endsWith(".csv");
    }

    private static VisszairasHiba zaroltVagyEgyeb(File cel, IOException ex) {
        if (zaroltHiba(ex) || (cel != null && cel.exists() && !cel.canWrite())) {
            return new VisszairasHiba(
                    "A fájl zárolt vagy írásvédett, ezért nem írható: "
                            + (cel == null ? "" : cel.getAbsolutePath())
                            + ". Mentse más néven.",
                    true);
        }
        return new VisszairasHiba("A költségvetés visszaírása sikertelen: " + uzenet(ex));
    }

    private static boolean zaroltHiba(IOException ex) {
        if (ex == null) {
            return false;
        }
        String u = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase(Locale.ROOT);
        return u.contains("being used") || u.contains("access is denied")
                || u.contains("permission") || u.contains("használja")
                || u.contains("megtagadva") || ex instanceof java.nio.file.FileSystemException;
    }

    private static String uzenet(Exception ex) {
        if (ex == null || ex.getMessage() == null || ex.getMessage().isBlank()) {
            return "ismeretlen hiba";
        }
        return ex.getMessage();
    }

    private static Double kimenetiAr(Terv terv, Double forint) {
        if (terv == null) {
            return forint;
        }
        return GipszEuroKimenet.kimenetiOsszeg(forint, terv.euroKimenet, terv.euroArfolyam);
    }

    private static double kerekFt(double ertek) {
        return BigDecimal.valueOf(ertek).setScale(0, RoundingMode.HALF_UP).doubleValue();
    }

    private static double kedvezmenyesFt(double vallaltFt, double szazalek) {
        if (!GipszSzamitas.vanKedvezmeny(szazalek) || vallaltFt == 0d) {
            return vallaltFt;
        }
        double kedv = BigDecimal.valueOf(vallaltFt)
                .multiply(BigDecimal.valueOf(szazalek))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .doubleValue();
        return vallaltFt - kedv;
    }

    private static boolean utf8(byte[] nyers) {
        int tol = 0;
        if (nyers.length >= 3 && (nyers[0] & 0xFF) == 0xEF && (nyers[1] & 0xFF) == 0xBB
                && (nyers[2] & 0xFF) == 0xBF) {
            tol = 3;
        }
        byte[] adat = tol == 0 ? nyers : java.util.Arrays.copyOfRange(nyers, tol, nyers.length);
        String utf = new String(adat, StandardCharsets.UTF_8);
        return utf.indexOf('\uFFFD') < 0;
    }

    private static String szovegkent(byte[] nyers) {
        int tol = 0;
        if (nyers.length >= 3 && (nyers[0] & 0xFF) == 0xEF && (nyers[1] & 0xFF) == 0xBB
                && (nyers[2] & 0xFF) == 0xBF) {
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

    private static String csvSzoveg(List<List<String>> tabla, char elvalaszto, String sorveg) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < tabla.size(); r++) {
            List<String> sor = tabla.get(r);
            if (sor != null) {
                for (int c = 0; c < sor.size(); c++) {
                    if (c > 0) {
                        sb.append(elvalaszto);
                    }
                    sb.append(csvCella(sor.get(c), elvalaszto));
                }
            }
            if (r < tabla.size() - 1) {
                sb.append(sorveg);
            }
        }
        return sb.toString();
    }

    private static String csvCella(String ertek, char elvalaszto) {
        String t = ertek == null ? "" : ertek;
        boolean kell = t.indexOf(elvalaszto) >= 0 || t.indexOf('"') >= 0
                || t.indexOf('\n') >= 0 || t.indexOf('\r') >= 0;
        if (!kell) {
            return t;
        }
        return '"' + t.replace("\"", "\"\"") + '"';
    }
}
