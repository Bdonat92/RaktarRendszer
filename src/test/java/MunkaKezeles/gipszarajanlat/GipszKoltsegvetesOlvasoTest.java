package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszKoltsegvetesOlvasoTest {

    @TempDir
    Path tempDir;

    @Test
    void egyszeruCsvMegnevezesMennyisegEgyseg() throws Exception {
        File fajl = csv("egyszeru.csv",
                "Megnevezés;Mennyiség;Egység\n"
                        + "Gipszkarton válaszfal;12,5;m2\n"
                        + "CW 75 profil;8;fm\n");
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals("m2", eredmeny.sorok.get(0).egyseg);
        assertEquals("fm", eredmeny.sorok.get(1).egyseg);
        assertEquals(1, eredmeny.sorok.get(0).forrasSor);
        assertEquals(0, eredmeny.lapIndex);
    }

    @Test
    void egyszeruXlsxMegnevezesMennyisegEgyseg() throws Exception {
        File fajl = xlsx("egyszeru.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(lap, 1, "Gipszkarton válaszfal", 12.5, "m2");
            tetel(lap, 2, "CW 75 profil", 8, "fm");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals("m2", eredmeny.sorok.get(0).fajlEgyseg);
        assertEquals("Költségvetés", eredmeny.sorok.get(0).lapNev);
        assertEquals(1, eredmeny.sorok.get(0).forrasSor);
    }

    @Test
    void classpathEgyszeruCsvBeolvashato() throws Exception {
        File fajl = tempDir.resolve("forras-egyszeru.csv").toFile();
        try (InputStream in = getClass().getResourceAsStream("/koltsegvetes/egyszeru.csv")) {
            assertNotNull(in);
            Files.copy(in, fajl.toPath());
        }
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.sorok.size());
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
    }

    @Test
    void egysegarNemEgysegOszlop() throws Exception {
        File fajl = xlsx("egysegar.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            fejlec(lap, 0, "Megnevezés", "Egységár", "Anyag egységár", "Díj egységár", "Ft/egység",
                    "Mennyiség", "Egység");
            Row sor = lap.createRow(1);
            sor.createCell(0).setCellValue("Gipszkarton válaszfal");
            sor.createCell(1).setCellValue(4500);
            sor.createCell(2).setCellValue(1800);
            sor.createCell(3).setCellValue(2700);
            sor.createCell(4).setCellValue(4500);
            sor.createCell(5).setCellValue(12.5);
            sor.createCell(6).setCellValue("m2");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("m2", eredmeny.sorok.get(0).egyseg);
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertFalse(GipszKoltsegvetesOlvaso.arSzeruKulcs("egyseg"));
        assertTrue(GipszKoltsegvetesOlvaso.arSzeruKulcs("egysegar"));
        assertTrue(GipszKoltsegvetesOlvaso.arSzeruKulcs("anyag egysegar"));
        assertTrue(GipszKoltsegvetesOlvaso.arSzeruKulcs("dij egysegar"));
        assertTrue(GipszKoltsegvetesOlvaso.arSzeruKulcs("ft egyseg"));
    }

    @Test
    void felarTetelMennyiseggelMegmarad() throws Exception {
        File fajl = xlsx("felar.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(lap, 1, "Gipszkarton álmennyezet", 17.42, "m2");
            tetel(lap, 2, "Impregnált gipszkarton felár a normál lap helyett", 2.48, "m2");
            Row ismetelt = lap.createRow(3);
            ismetelt.createCell(0).setCellValue("Egységár");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.sorok.size());
        assertEquals("Impregnált gipszkarton felár a normál lap helyett", eredmeny.sorok.get(1).eredeti);
        assertEquals(2.48d, eredmeny.sorok.get(1).mennyiseg, 1e-9);
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(fajl, 0, null);
        int tetel = 0;
        for (GipszKoltsegvetesSor sor : lap.sorok) {
            if (sor != null && sor.tetel()) {
                tetel++;
            }
        }
        assertEquals(2, tetel);
    }

    @Test
    void ketSorosFejlecEsOsszevontMegnevezes() throws Exception {
        File fajl = xlsx("ketsoros.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            Row elso = lap.createRow(0);
            elso.createCell(0).setCellValue("Megnevezés");
            elso.createCell(1).setCellValue("Mennyiség");
            elso.createCell(2).setCellValue("Egység");
            elso.createCell(3).setCellValue("Egységár");
            lap.addMergedRegion(new CellRangeAddress(0, 1, 0, 0));
            lap.addMergedRegion(new CellRangeAddress(0, 1, 1, 1));
            lap.addMergedRegion(new CellRangeAddress(0, 1, 2, 2));
            lap.addMergedRegion(new CellRangeAddress(0, 0, 3, 4));
            Row masodik = lap.createRow(1);
            masodik.createCell(3).setCellValue("Anyag");
            masodik.createCell(4).setCellValue("Díj");
            tetel(lap, 2, "Gipszkarton válaszfal", 12.5, "m2");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.fejlecSorok);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals("m2", eredmeny.sorok.get(0).egyseg);
        assertEquals(2, eredmeny.sorok.get(0).forrasSor);
    }

    @Test
    void osszesenSorNemKerulAzOszlopnevekbe() throws Exception {
        File fajl = xlsx("osszesen-fejlec-folott.xlsx", wb -> {
            Sheet lap = wb.createSheet("Munka1");
            Row ossz = lap.createRow(0);
            ossz.createCell(0).setCellValue("Összesen");
            ossz.createCell(7).setCellValue(0);
            lap.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));
            fejlec(lap, 1, "ssz.", "leírás", "menny.", "egys.", "Anyag", "Díj", "Anyag+Díj", "összeg");
            Row fejezet = lap.createRow(2);
            fejezet.createCell(0).setCellValue("1");
            fejezet.createCell(1).setCellValue("Előkészítés, felvonulás");
            Row tetel = lap.createRow(3);
            tetel.createCell(0).setCellValue("1.1");
            tetel.createCell(1).setCellValue("Meglévő padlóburkolatok megvédése");
            tetel.createCell(2).setCellValue(200);
            tetel.createCell(3).setCellValue("m2");
        });
        GipszKoltsegvetesOlvaso.OszlopKep kep = GipszKoltsegvetesOlvaso.oszlopKep(fajl, 0);
        assertEquals(1, kep.fejlecSor);
        assertEquals(1, kep.fejlecSorok);
        assertEquals(List.of("ssz.", "leírás", "menny.", "egys.", "Anyag", "Díj", "Anyag+Díj", "összeg"),
                kep.fejlecCimkek);
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.fejlecSorok);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("Meglévő padlóburkolatok megvédése", eredmeny.sorok.get(0).eredeti);
        assertEquals(200d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals("m2", eredmeny.sorok.get(0).egyseg);
        assertEquals(3, eredmeny.sorok.get(0).forrasSor);
    }

    @Test
    void osszevontNevEsMennyisegAdatcella() throws Exception {
        File fajl = xlsx("osszevont-adat.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
            Row sor = lap.createRow(1);
            sor.createCell(0).setCellValue("Gipszkarton válaszfal");
            sor.createCell(1).setCellValue(12.5);
            sor.createCell(2).setCellValue("m2");
            lap.createRow(2);
            lap.addMergedRegion(new CellRangeAddress(1, 2, 0, 0));
            lap.addMergedRegion(new CellRangeAddress(1, 2, 1, 1));
            tetel(lap, 3, "CW 75 profil", 8, "fm");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals("CW 75 profil", eredmeny.sorok.get(1).eredeti);
    }

    @Test
    void elsoUresLapHelyettATetelesLapJon() throws Exception {
        File fajl = xlsx("ketlap.xlsx", wb -> {
            Sheet ures = wb.createSheet("Borito");
            fejlec(ures, 0, "Megnevezés", "Mennyiség", "Egység");
            Sheet teteles = wb.createSheet("Költségvetés");
            fejlec(teteles, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(teteles, 1, "Gipszkarton válaszfal", 12.5, "m2");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("Költségvetés", eredmeny.lapNev);
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);

        List<GipszKoltsegvetesOlvaso.LapJelolt> valaszthato =
                GipszKoltsegvetesOlvaso.valaszthatoLapok(GipszKoltsegvetesOlvaso.lapJelolttek(fajl));
        assertEquals(1, valaszthato.size());
        assertEquals("Költségvetés", valaszthato.get(0).nev);
    }

    @Test
    void ketTetelesLapValaszthato() throws Exception {
        File fajl = xlsx("ket-teteles.xlsx", wb -> {
            Sheet elso = wb.createSheet("Első");
            fejlec(elso, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(elso, 1, "Gipszkarton válaszfal", 12.5, "m2");
            Sheet masodik = wb.createSheet("Második");
            fejlec(masodik, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(masodik, 1, "CW 75 profil", 8, "fm");
        });
        List<GipszKoltsegvetesOlvaso.LapJelolt> valaszthato =
                GipszKoltsegvetesOlvaso.valaszthatoLapok(GipszKoltsegvetesOlvaso.lapJelolttek(fajl));
        assertEquals(2, valaszthato.size());
        GipszKoltsegvetesOlvaso.Eredmeny masodik = GipszKoltsegvetesOlvaso.beolvas(fajl, 1);
        assertEquals("CW 75 profil", masodik.sorok.get(0).eredeti);
        assertEquals(1, masodik.lapIndex);
    }

    @Test
    void rejtettLapKimarad() throws Exception {
        File fajl = xlsx("rejtett.xlsx", wb -> {
            Sheet rejtett = wb.createSheet("Rejtett");
            fejlec(rejtett, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(rejtett, 1, "Rejtett tétel", 1, "db");
            wb.setSheetHidden(0, true);
            Sheet lathato = wb.createSheet("Látható");
            fejlec(lathato, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(lathato, 1, "Gipszkarton válaszfal", 12.5, "m2");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
        assertEquals("Látható", eredmeny.lapNev);

        GipszKoltsegvetesOlvaso.Eredmeny kert = GipszKoltsegvetesOlvaso.beolvas(fajl, 0);
        assertEquals("Rejtett tétel", kert.sorok.get(0).eredeti);
    }

    @Test
    void harmincnalTobbOszlopEsKesoiSor() throws Exception {
        File fajl = xlsx("szeles.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            Row fej = lap.createRow(0);
            fej.createCell(0).setCellValue("Megnevezés");
            for (int c = 1; c <= 30; c++) {
                fej.createCell(c).setCellValue("Oszlop " + c);
            }
            fej.createCell(31).setCellValue("Mennyiség");
            fej.createCell(32).setCellValue("Egység");
            Row tetel = lap.createRow(1);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(31).setCellValue(12.5);
            tetel.createCell(32).setCellValue("m2");
            Row kesoi = lap.createRow(5001);
            kesoi.createCell(0).setCellValue("CW 75 profil");
            kesoi.createCell(31).setCellValue(8);
            kesoi.createCell(32).setCellValue("fm");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(2, eredmeny.sorok.size());
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals("m2", eredmeny.sorok.get(0).egyseg);
        assertEquals("CW 75 profil", eredmeny.sorok.get(1).eredeti);
        assertEquals(5001, eredmeny.sorok.get(1).forrasSor);
    }

    @Test
    void tetelCsonkolasFigyelmeztet() throws Exception {
        File fajl = csv("sok-tetel.csv", sokTetelCsv(GipszKoltsegvetesOlvaso.MAX_SOR + 1));
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(GipszKoltsegvetesOlvaso.MAX_SOR, eredmeny.sorok.size());
        assertTrue(eredmeny.megjegyzes.contains("tétel"));
    }

    @Test
    void excelSorCsonkolasFigyelmeztet() throws Exception {
        File fajl = xlsx("csonka-sor.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
            tetel(lap, 1, "Gipszkarton válaszfal", 12.5, "m2");
            Row kesoi = lap.createRow(GipszKoltsegvetesOlvaso.MAX_VIZSGALT_SOR);
            kesoi.createCell(0).setCellValue("Kimaradó tétel");
            kesoi.createCell(1).setCellValue(3);
            kesoi.createCell(2).setCellValue("db");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertTrue(eredmeny.megjegyzes.contains("sort vizsgáltam"));
        assertFalse(eredmeny.sorok.stream().anyMatch(s -> "Kimaradó tétel".equals(s.eredeti)));
    }

    @Test
    void csvSorCsonkolasFigyelmeztet() throws Exception {
        StringBuilder sb = new StringBuilder("Megnevezés;Mennyiség;Egység\n");
        sb.append("Gipszkarton válaszfal;12,5;m2\n");
        for (int i = 0; i < GipszKoltsegvetesOlvaso.MAX_VIZSGALT_SOR; i++) {
            sb.append('\n');
        }
        sb.append("Kimaradó tétel;3;db\n");
        File fajl = csv("csonka.csv", sb.toString());
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertTrue(eredmeny.megjegyzes.contains("CSV"));
        assertTrue(eredmeny.megjegyzes.contains("sort vizsgáltam"));
    }

    @Test
    void kepletMennyisegKiertekelodik() throws Exception {
        File fajl = xlsx("keplet.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
            Row sor = lap.createRow(1);
            sor.createCell(0).setCellValue("Gipszkarton válaszfal");
            sor.createCell(1).setCellFormula("6+6.5");
            sor.createCell(2).setCellValue("m2");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
    }

    @Test
    void fejezetCimsorMegmaradSzakaszkent() throws Exception {
        File fajl = xlsx("fejezet.xlsx", wb -> {
            Sheet lap = wb.createSheet("Lap1");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
            Row cim = lap.createRow(1);
            cim.createCell(0).setCellValue("I. Gipszkartonozás");
            tetel(lap, 2, "Gipszkarton válaszfal", 12.5, "m2");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals(1, eredmeny.szakaszok.size());
        assertEquals("I. Gipszkartonozás", eredmeny.szakaszok.get(0).eredeti);
        assertTrue(eredmeny.szakaszok.get(0).szakasz);
        assertEquals(1, eredmeny.szakaszok.get(0).forrasSor);
        assertFalse(eredmeny.sorok.get(0).szakasz);
    }

    @Test
    void magyarSzamok() {
        assertEquals(1234.5d, GipszKoltsegvetesOlvaso.szam("1 234,5"), 1e-9);
        assertEquals(1234.5d, GipszKoltsegvetesOlvaso.szam("1.234,5"), 1e-9);
        assertEquals(12.5d, GipszKoltsegvetesOlvaso.szam("12,5"), 1e-9);
        assertEquals(1234d, GipszKoltsegvetesOlvaso.szam("1.234"), 1e-9);
        assertEquals(12.5d, GipszKoltsegvetesOlvaso.szam("12.5"), 1e-9);
    }

    @Test
    void magyarSzamEsEgysegACsvben() throws Exception {
        File fajl = csv("szamok.csv",
                "Megnevezés;Mennyiség;Egység\n"
                        + "Tétel A;1 234,5;m2\n"
                        + "Tétel B;1.234,5;m2\n"
                        + "Tétel C;12,5 m2;\n"
                        + "Tétel D;1.234;m2\n");
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(4, eredmeny.sorok.size());
        assertEquals(1234.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
        assertEquals(1234.5d, eredmeny.sorok.get(1).mennyiseg, 1e-9);
        assertEquals(12.5d, eredmeny.sorok.get(2).mennyiseg, 1e-9);
        assertEquals("m2", eredmeny.sorok.get(2).egyseg);
        assertEquals(1234d, eredmeny.sorok.get(3).mennyiseg, 1e-9);
    }

    @Test
    void osszesitoSorKimarad() throws Exception {
        File fajl = csv("osszesen.csv",
                "Megnevezés;Mennyiség;Egység\n"
                        + "Gipszkarton válaszfal;12,5;m2\n"
                        + "Összesen;12,5;m2\n"
                        + "Mindösszesen;12,5;\n");
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
    }

    @Test
    void csvPontosvesszoEsWindows1250() throws Exception {
        Path ut = tempDir.resolve("ansi.csv");
        String szoveg = "Megnevezés;Mennyiség;Egység\nGipszkarton válaszfal;12,5;m2\n";
        Files.write(ut, szoveg.getBytes(Charset.forName("windows-1250")));
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(ut.toFile());
        assertEquals(1, eredmeny.sorok.size());
        assertEquals("Gipszkarton válaszfal", eredmeny.sorok.get(0).eredeti);
        assertEquals(12.5d, eredmeny.sorok.get(0).mennyiseg, 1e-9);
    }

    @Test
    void uresOlvasasDiagnosztikatAd() throws Exception {
        File fajl = xlsx("ures.xlsx", wb -> {
            Sheet lap = wb.createSheet("Borito");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység");
        });
        GipszKoltsegvetesOlvaso.Eredmeny eredmeny = GipszKoltsegvetesOlvaso.beolvas(fajl);
        assertTrue(eredmeny.sorok.isEmpty());
        String uzenet = eredmeny.uresUzenet();
        assertTrue(uzenet.contains("Borito"));
        assertTrue(uzenet.contains("Fejléc"));
    }

    private File csv(String nev, String tartalom) throws IOException {
        Path ut = tempDir.resolve(nev);
        Files.writeString(ut, tartalom);
        return ut.toFile();
    }

    private File xlsx(String nev, Munkafuzet iro) throws IOException {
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

    private static void tetel(Sheet lap, int sor, String nev, double menny, String egyseg) {
        Row row = lap.createRow(sor);
        row.createCell(0).setCellValue(nev);
        Cell mennyCella = row.createCell(1);
        mennyCella.setCellValue(menny);
        row.createCell(2).setCellValue(egyseg);
    }

    private static String sokTetelCsv(int db) {
        StringBuilder sb = new StringBuilder("Megnevezés;Mennyiség;Egység\n");
        for (int i = 1; i <= db; i++) {
            sb.append("Tétel ").append(i).append(";1;db\n");
        }
        return sb.toString();
    }

    @FunctionalInterface
    private interface Munkafuzet {
        void ir(Workbook wb) throws IOException;
    }
}
