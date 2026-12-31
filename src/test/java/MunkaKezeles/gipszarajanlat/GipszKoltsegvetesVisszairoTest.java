package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszKoltsegvetesVisszairoTest {

    @TempDir
    Path tempDir;

    @Test
    void masolatKeszulEsEredetiByteValtozatlan() throws Exception {
        File eredeti = xlsxAlap("koltsegvetes.xlsx", false, false);
        byte[] elotte = Files.readAllBytes(eredeti.toPath());
        GipszArajanlat ajanlat = ajanlat(eredeti, mappingKulon(), 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        File masolat = terv.masolatCel;
        GipszKoltsegvetesVisszairo.ir(terv, masolat, true);
        assertTrue(masolat.isFile());
        assertEquals("koltsegvetes_arazott.xlsx", masolat.getName());
        assertTrue(Files.isSameFile(eredeti.toPath(), eredeti.toPath()));
        byte[] utana = Files.readAllBytes(eredeti.toPath());
        assertEquals(elotte.length, utana.length);
        for (int i = 0; i < elotte.length; i++) {
            assertEquals(elotte[i], utana[i]);
        }
        try (Workbook wb = WorkbookFactory.create(masolat)) {
            Sheet lap = wb.getSheetAt(0);
            assertEquals(szamolt.sorok.get(0).vallaltAnyagEgyseg, lap.getRow(1).getCell(3).getNumericCellValue(), 0.01);
        }
    }

    @Test
    void euroKimenetAFajlbaKerulATervForintMarad() throws Exception {
        File eredeti = xlsxAlap("euro.xlsx", false, false);
        GipszArajanlat ajanlat = ajanlat(eredeti, mappingKulon(), 1, false);
        ajanlat.euroKimenet = true;
        ajanlat.euroArfolyam = 400d;
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        double forint = szamolt.sorok.get(0).vallaltAnyagEgyseg;
        assertEquals(forint, terv.irando.get(0).anyagEgysegar, 0.01);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            double euro = wb.getSheetAt(0).getRow(1).getCell(3).getNumericCellValue();
            assertEquals(GipszEuroKimenet.euro(forint, 400d), euro, 0.001);
            assertNotEquals(forint, euro, 0.01);
        }
    }

    @Test
    void kepletOsszegValtozatlanEgysegarUtan() throws Exception {
        File eredeti = xlsxAlap("keplet.xlsx", true, false);
        GipszArajanlat ajanlat = ajanlat(eredeti, mappingKulon(), 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Cell osszeg = wb.getSheetAt(0).getRow(1).getCell(7);
            assertEquals(CellType.FORMULA, osszeg.getCellType());
            assertEquals("B2*D2+B2*E2", osszeg.getCellFormula());
            assertEquals(szamolt.sorok.get(0).vallaltAnyagEgyseg,
                    wb.getSheetAt(0).getRow(1).getCell(3).getNumericCellValue(), 0.01);
        }
    }

    @Test
    void egysegarKepletValtozatlan() throws Exception {
        File eredeti = xlsx("egysegar-keplet.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység", "Anyag", "Díj", "Anyag+Díj", "összeg");
            Row tetel = lap.createRow(1);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(10);
            tetel.createCell(2).setCellValue("m2");
            tetel.createCell(5).setCellFormula("D2+E2");
            tetel.createCell(6).setCellFormula("B2*F2");
        });
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Anyag", "Díj", "Anyag+Díj", "összeg"));
        mapping.lapNev = "Költségvetés";
        mapping.lapIndex = 0;
        GipszArajanlat ajanlat = ajanlat(eredeti, mapping, 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Sheet lap = wb.getSheetAt(0);
            assertEquals(szamolt.sorok.get(0).vallaltAnyagEgyseg, lap.getRow(1).getCell(3).getNumericCellValue(), 0.01);
            assertEquals(szamolt.sorok.get(0).vallaltMunkaEgyseg, lap.getRow(1).getCell(4).getNumericCellValue(), 0.01);
            assertEquals(CellType.FORMULA, lap.getRow(1).getCell(5).getCellType());
            assertEquals("D2+E2", lap.getRow(1).getCell(5).getCellFormula());
            assertEquals(CellType.FORMULA, lap.getRow(1).getCell(6).getCellType());
            assertEquals("B2*F2", lap.getRow(1).getCell(6).getCellFormula());
        }
    }

    @Test
    void ertekOsszegFrissul() throws Exception {
        File eredeti = xlsxAlap("ertek.xlsx", false, false);
        GipszArajanlat ajanlat = ajanlat(eredeti, mappingKulon(), 1, false);
        ajanlat.helyisegek.get(0).feluletek.get(0).mennyisegKezi = 8d;
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Sheet lap = wb.getSheetAt(0);
            assertEquals(szamolt.sorok.get(0).anyag, lap.getRow(1).getCell(5).getNumericCellValue(), 0.01);
            assertEquals(szamolt.sorok.get(0).munkadij, lap.getRow(1).getCell(6).getNumericCellValue(), 0.01);
            assertEquals(szamolt.sorok.get(0).osszesen, lap.getRow(1).getCell(7).getNumericCellValue(), 0.01);
            assertEquals(8d, szamolt.sorok.get(0).mennyiseg, 1e-9);
        }
    }

    @Test
    void osszesitoSorValtozatlan() throws Exception {
        File eredeti = xlsxAlap("ossz.xlsx", false, false);
        GipszArajanlat ajanlat = ajanlat(eredeti, mappingKulon(), 1, false);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamol(ajanlat));
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Row ossz = wb.getSheetAt(0).getRow(3);
            assertEquals("Összesen", ossz.getCell(0).getStringCellValue());
            assertEquals(999d, ossz.getCell(7).getNumericCellValue(), 1e-9);
            Row athozat = wb.getSheetAt(0).getRow(4);
            assertEquals("Áthozat", athozat.getCell(0).getStringCellValue());
            assertEquals(111d, athozat.getCell(7).getNumericCellValue(), 1e-9);
        }
    }

    @Test
    void kiNemJeloltSorValtozatlan() throws Exception {
        File eredeti = xlsxAlap("ket.xlsx", false, false);
        GipszArajanlat ajanlat = ajanlat(eredeti, mappingKulon(), 1, false);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamol(ajanlat));
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Row masik = wb.getSheetAt(0).getRow(2);
            assertEquals("Diszperziós festés", masik.getCell(0).getStringCellValue());
            assertTrue(uresCella(masik.getCell(3)));
            assertTrue(uresCella(masik.getCell(4)));
            assertTrue(uresCella(masik.getCell(7)));
        }
    }

    @Test
    void osszevontArnakCsakAzOrigojatIrja() throws Exception {
        File fajl = xlsx("merge.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Díj egységár",
                    "Anyag összeg", "Díj összeg", "Sorösszeg");
            Row tetel = lap.createRow(1);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(10);
            tetel.createCell(2).setCellValue("m2");
            tetel.createCell(3);
            Row kovetkezo = lap.createRow(2);
            kovetkezo.createCell(0).setCellValue("összevont folytatás");
            lap.addMergedRegion(new CellRangeAddress(1, 2, 3, 3));
        });
        GipszKoltsegvetesOszlop mapping = mappingKulon();
        GipszArajanlat ajanlat = ajanlat(fajl, mapping, 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Sheet lap = wb.getSheetAt(0);
            assertEquals(1, lap.getNumMergedRegions());
            assertEquals(szamolt.sorok.get(0).vallaltAnyagEgyseg, lap.getRow(1).getCell(3).getNumericCellValue(), 0.01);
            Cell folytatas = lap.getRow(2) == null ? null : lap.getRow(2).getCell(3);
            assertTrue(folytatas == null || folytatas.getCellType() == CellType.BLANK);
        }
    }

    @Test
    void reszlegesKitoltottKihagyasa() throws Exception {
        File fajl = xlsx("resz.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Díj egységár",
                    "Anyag összeg", "Díj összeg", "Sorösszeg");
            tetelSor(lap, 1, "Gipszkarton válaszfal", 10, 1234);
            tetelSor(lap, 2, "CW 75 profil", 8, null);
        });
        GipszArajanlat ajanlat = ketTetel(fajl, mappingKulon());
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        assertTrue(terv.vanKitoltottAr);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, false);
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            Sheet lap = wb.getSheetAt(0);
            assertEquals(1234d, lap.getRow(1).getCell(3).getNumericCellValue(), 1e-9);
            assertEquals(szamolt.sorok.get(1).vallaltAnyagEgyseg, lap.getRow(2).getCell(3).getNumericCellValue(), 0.01);
        }
    }

    @Test
    void csvKepletOsszegValtozatlanEgysegarUtan() throws Exception {
        File csv = csv("keplet.csv",
                "Megnevezés;Mennyiség;Egység;Anyag egységár;Sorösszeg\n"
                        + "Gipszkarton válaszfal;10;m2;;=B2*D2\n");
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(
                List.of("Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Sorösszeg"));
        mapping.lapNev = "keplet.csv";
        mapping.lapIndex = 0;
        GipszArajanlat ajanlat = ajanlat(csv, mapping, 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        String ki = Files.readString(terv.masolatCel.toPath(), StandardCharsets.UTF_8);
        String[] sorok = ki.split("\\R");
        String[] mezok = sorok[1].split(";", -1);
        assertEquals(szamolt.sorok.get(0).vallaltAnyagEgyseg, Double.parseDouble(mezok[3].replace(',', '.')), 0.01);
        assertEquals("=B2*D2", mezok[4]);
    }

    @Test
    void csvElvalasztoEsCsakArMezokValtoznak() throws Exception {
        File csv = csv("koltsegvetes.csv",
                "Megnevezés;Mennyiség;Egység;Anyag egységár;Díj egységár;Sorösszeg\n"
                        + "Gipszkarton válaszfal;10;m2;;;\n"
                        + "Diszperziós festés;40;m2;;;\n"
                        + "Összesen;50;;;;777\n");
        byte[] elotte = Files.readAllBytes(csv.toPath());
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(
                List.of("Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Díj egységár", "Sorösszeg"));
        mapping.lapNev = "koltsegvetes.csv";
        mapping.lapIndex = 0;
        GipszArajanlat ajanlat = ajanlat(csv, mapping, 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        byte[] eredetiUtana = Files.readAllBytes(csv.toPath());
        assertEquals(elotte.length, eredetiUtana.length);
        String ki = Files.readString(terv.masolatCel.toPath(), StandardCharsets.UTF_8);
        assertTrue(ki.contains(";"));
        assertFalse(ki.contains("Gipszkarton válaszfal,"));
        String[] sorok = ki.split("\\R");
        assertTrue(sorok[1].startsWith("Gipszkarton válaszfal;10;m2;"));
        assertTrue(sorok[2].startsWith("Diszperziós festés;40;m2;"));
        assertEquals("Összesen;50;;;;777", sorok[3]);
        String[] mezok = sorok[1].split(";", -1);
        assertEquals(szamolt.sorok.get(0).vallaltAnyagEgyseg, Double.parseDouble(mezok[3].replace(',', '.')), 0.01);
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(terv.masolatCel, 0, mapping);
        assertEquals("Diszperziós festés", tetelNev(lap, "Diszperziós festés").eredeti);
    }

    @Test
    void hianyzoForrasFailClosed() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.koltsegvetesOszlop = mappingKulon();
        ajanlat.koltsegvetesLapIndex = 0;
        ajanlat.koltsegvetesForrasUt = tempDir.resolve("nincs.xlsx").toString();
        ajanlat.koltsegvetesMasolatUt = tempDir.resolve("nincs-masolat.xlsx").toString();
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.feluletek.add(felulet(1, "Fal"));
        ajanlat.helyisegek.add(hely);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.VisszairasHiba hiba = assertThrows(
                GipszKoltsegvetesVisszairo.VisszairasHiba.class,
                () -> GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt));
        assertTrue(hiba.getMessage().contains("munkamásolat") || hiba.getMessage().contains("forrás"));
    }

    @Test
    void kedvezmenyesVagyVallaltValasztas() throws Exception {
        File fajl = xlsxAlap("kedv.xlsx", false, false);
        GipszArajanlat vallalt = ajanlat(fajl, mappingKulon(), 1, false);
        GipszSzamitasEredmeny vallaltSzam = szamol(vallalt);
        GipszKoltsegvetesVisszairo.Terv vallaltTerv = GipszKoltsegvetesVisszairo.terv(vallalt, vallaltSzam);
        assertFalse(vallaltTerv.kedvezmenyesArak);
        GipszKoltsegvetesVisszairo.ir(vallaltTerv, vallaltTerv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(vallaltTerv.masolatCel)) {
            assertEquals(vallaltSzam.sorok.get(0).vallaltAnyagEgyseg,
                    wb.getSheetAt(0).getRow(1).getCell(3).getNumericCellValue(), 0.01);
            assertEquals(vallaltSzam.sorok.get(0).vallaltMunkaEgyseg,
                    wb.getSheetAt(0).getRow(1).getCell(4).getNumericCellValue(), 0.01);
        }

        File fajl2 = xlsxAlap("kedv2.xlsx", false, false);
        GipszArajanlat kedv = ajanlat(fajl2, mappingKulon(), 1, true);
        GipszSzamitasEredmeny kedvSzam = szamol(kedv);
        GipszKoltsegvetesVisszairo.Terv kedvTerv = GipszKoltsegvetesVisszairo.terv(kedv, kedvSzam);
        assertTrue(kedvTerv.kedvezmenyesArak);
        GipszKoltsegvetesVisszairo.ir(kedvTerv, kedvTerv.masolatCel, true);
        try (Workbook wb = WorkbookFactory.create(kedvTerv.masolatCel)) {
            assertEquals(kedvSzam.sorok.get(0).kedvezmenyesAnyagEgyseg,
                    wb.getSheetAt(0).getRow(1).getCell(3).getNumericCellValue(), 0.01);
            assertEquals(kedvSzam.sorok.get(0).kedvezmenyesMunkaEgyseg,
                    wb.getSheetAt(0).getRow(1).getCell(4).getNumericCellValue(), 0.01);
            assertEquals(kedvSzam.sorok.get(0).kedvezmenyesOsszesen,
                    wb.getSheetAt(0).getRow(1).getCell(7).getNumericCellValue(), 0.01);
        }
        assertNotEquals(vallaltSzam.sorok.get(0).vallaltAnyagEgyseg,
                kedvSzam.sorok.get(0).kedvezmenyesAnyagEgyseg, 0.5);
    }

    @Test
    void egyetlenEgysegarOszlopKombináltAratKap() throws Exception {
        File fajl = xlsx("egy.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység", "Egységár", "Sorösszeg");
            Row tetel = lap.createRow(1);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(10);
            tetel.createCell(2).setCellValue("m2");
        });
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(
                List.of("Megnevezés", "Mennyiség", "Egység", "Egységár", "Sorösszeg"));
        mapping.lapNev = "Költségvetés";
        mapping.lapIndex = 0;
        GipszArajanlat ajanlat = ajanlat(fajl, mapping, 1, false);
        GipszSzamitasEredmeny szamolt = szamol(ajanlat);
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamolt);
        GipszKoltsegvetesVisszairo.ir(terv, terv.masolatCel, true);
        double vart = szamolt.sorok.get(0).vallaltAnyagEgyseg + szamolt.sorok.get(0).vallaltMunkaEgyseg;
        try (Workbook wb = WorkbookFactory.create(terv.masolatCel)) {
            assertEquals(vart, wb.getSheetAt(0).getRow(1).getCell(3).getNumericCellValue(), 0.01);
            assertEquals(szamolt.sorok.get(0).osszesen,
                    wb.getSheetAt(0).getRow(1).getCell(4).getNumericCellValue(), 0.01);
        }
    }

    @Test
    void eltuntEredetiHelyettMunkamasolatotHasznal() throws Exception {
        File eredeti = xlsxAlap("mozgott.xlsx", false, false);
        File masolat = tempDir.resolve("munka.xlsx").toFile();
        Files.copy(eredeti.toPath(), masolat.toPath());
        assertTrue(eredeti.delete());
        GipszArajanlat ajanlat = ajanlat(masolat, mappingKulon(), 1, false);
        ajanlat.koltsegvetesForrasUt = eredeti.getAbsolutePath();
        ajanlat.koltsegvetesMasolatUt = masolat.getAbsolutePath();
        GipszKoltsegvetesVisszairo.Terv terv = GipszKoltsegvetesVisszairo.terv(ajanlat, szamol(ajanlat));
        assertEquals(masolat.getAbsoluteFile(), terv.olvasandoFajl.getAbsoluteFile());
        GipszKoltsegvetesVisszairo.ir(terv, tempDir.resolve("ki.xlsx").toFile(), true);
        assertTrue(tempDir.resolve("ki.xlsx").toFile().isFile());
    }

    @Test
    void munkamasolatNelkulEsEredetiNelkulMegall() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.koltsegvetesForrasUt = "";
        ajanlat.koltsegvetesMasolatUt = "";
        ajanlat.koltsegvetesOszlop = mappingKulon();
        ajanlat.koltsegvetesLapIndex = 0;
        GipszSzamitasEredmeny ures = new GipszSzamitasEredmeny();
        assertThrows(GipszKoltsegvetesVisszairo.VisszairasHiba.class,
                () -> GipszKoltsegvetesVisszairo.terv(ajanlat, ures));
    }

    private File xlsxAlap(String nev, boolean kepletOsszeg, boolean kitoltott) throws Exception {
        return xlsx(nev, wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Díj egységár",
                    "Anyag összeg", "Díj összeg", "Sorösszeg");
            Row tetel = lap.createRow(1);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(10);
            tetel.createCell(2).setCellValue("m2");
            if (kitoltott) {
                tetel.createCell(3).setCellValue(1);
            }
            if (kepletOsszeg) {
                tetel.createCell(7).setCellFormula("B2*D2+B2*E2");
            } else {
                tetel.createCell(5).setCellValue(0);
                tetel.createCell(6).setCellValue(0);
                tetel.createCell(7).setCellValue(0);
            }
            Row festes = lap.createRow(2);
            festes.createCell(0).setCellValue("Diszperziós festés");
            festes.createCell(1).setCellValue(40);
            festes.createCell(2).setCellValue("m2");
            Row ossz = lap.createRow(3);
            ossz.createCell(0).setCellValue("Összesen");
            ossz.createCell(7).setCellValue(999);
            Row athozat = lap.createRow(4);
            athozat.createCell(0).setCellValue("Áthozat");
            athozat.createCell(7).setCellValue(111);
            Row afa = lap.createRow(5);
            afa.createCell(0).setCellValue("Áfa");
            afa.createCell(7).setCellValue(50);
        });
    }

    private static void tetelSor(Sheet lap, int sor, String nev, double menny, Integer anyagAr) {
        Row tetel = lap.createRow(sor);
        tetel.createCell(0).setCellValue(nev);
        tetel.createCell(1).setCellValue(menny);
        tetel.createCell(2).setCellValue("m2");
        if (anyagAr != null) {
            tetel.createCell(3).setCellValue(anyagAr);
        }
    }

    private GipszArajanlat ajanlat(File fajl, GipszKoltsegvetesOszlop mapping, int forrasSor, boolean kedvezmeny) {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.nev = "Visszaírás";
        ajanlat.oradij = 10_000d;
        ajanlat.afaSzazalek = 27;
        ajanlat.haszonKezi = true;
        ajanlat.haszonSzazalek = 20;
        ajanlat.utazasKm = 0;
        if (kedvezmeny) {
            ajanlat.anyagKedvezmenySzazalek = 10d;
            ajanlat.munkadijKedvezmenySzazalek = 10d;
        }
        ajanlat.koltsegvetesForrasUt = fajl.getAbsolutePath();
        ajanlat.koltsegvetesMasolatUt = fajl.getAbsolutePath();
        ajanlat.koltsegvetesLapNev = mapping.lapNev;
        ajanlat.koltsegvetesLapIndex = mapping.lapIndex;
        ajanlat.koltsegvetesOszlop = mapping;
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.nev = "Szárazépítés";
        hely.feluletek.add(felulet(forrasSor, "Gipszkarton válaszfal"));
        ajanlat.helyisegek.add(hely);
        return ajanlat;
    }

    private GipszArajanlat ketTetel(File fajl, GipszKoltsegvetesOszlop mapping) {
        GipszArajanlat ajanlat = ajanlat(fajl, mapping, 1, false);
        ajanlat.helyisegek.get(0).feluletek.add(felulet(2, "CW 75 profil"));
        return ajanlat;
    }

    private static GipszFelulet felulet(int forrasSor, String nev) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.egyedi = true;
        felulet.nev = nev;
        felulet.egyediEgyseg = "m2";
        felulet.egyediOra = 1;
        felulet.mennyisegKezi = 10d;
        felulet.munkamagassagM = 2.5d;
        felulet.hordasiTavolsagM = 0d;
        felulet.alakSzorzo = 1;
        felulet.hulladek = 0;
        felulet.anyagEgysegKezi = 1000d;
        felulet.anyagEgysegVegleges = true;
        felulet.forrasLapNev = "Költségvetés";
        felulet.forrasLapIndex = 0;
        felulet.forrasSor = forrasSor;
        felulet.eredetiSzoveg = nev;
        felulet.eredetiEgyseg = "m2";
        return felulet;
    }

    private static GipszSzamitasEredmeny szamol(GipszArajanlat ajanlat) {
        GipszBeallitas beallitas = new GipszBeallitas();
        beallitas.emeletPotlek = 0.10d;
        return GipszSzamitas.szamol(ajanlat, beallitas, List.of());
    }

    private static GipszKoltsegvetesOszlop mappingKulon() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Díj egységár",
                "Anyag összeg", "Díj összeg", "Sorösszeg"));
        mapping.lapNev = "Költségvetés";
        mapping.lapIndex = 0;
        return mapping;
    }

    private static boolean uresCella(Cell cell) {
        return cell == null || cell.getCellType() == CellType.BLANK
                || (cell.getCellType() == CellType.STRING && cell.getStringCellValue().isBlank());
    }

    private static GipszKoltsegvetesSor tetelNev(GipszKoltsegvetesOlvaso.ValasztasiLap lap, String nev) {
        for (GipszKoltsegvetesSor sor : lap.sorok) {
            if (nev.equals(sor.eredeti)) {
                return sor;
            }
        }
        return null;
    }

    private File csv(String nev, String tartalom) throws Exception {
        Path ut = tempDir.resolve(nev);
        Files.writeString(ut, tartalom, StandardCharsets.UTF_8);
        return ut.toFile();
    }

    private File xlsx(String nev, Munkafuzet iro) throws Exception {
        Path ut = tempDir.resolve(nev);
        try (Workbook wb = new XSSFWorkbook()) {
            iro.ir(wb);
            try (var out = Files.newOutputStream(ut)) {
                wb.write(out);
            }
        }
        return ut.toFile();
    }

    private static void fejlec(Sheet lap, int sor, String... cellak) {
        Row row = lap.createRow(sor);
        for (int i = 0; i < cellak.length; i++) {
            row.createCell(i).setCellValue(cellak[i]);
        }
    }

    @FunctionalInterface
    private interface Munkafuzet {
        void ir(Workbook wb) throws Exception;
    }
}
