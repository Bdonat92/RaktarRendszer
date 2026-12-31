package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszKoltsegvetesOszlopTest {

    @TempDir
    Path tempDir;

    @Test
    void fejlecTippelAnyagDijEgysegarOsszeg() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység",
                "Anyag egységár", "Díj egységár", "Anyag összesen", "Díj összesen", "Összesen"));
        assertEquals(0, mapping.megnevezes);
        assertEquals(1, mapping.mennyiseg);
        assertEquals(2, mapping.egyseg);
        assertEquals(3, mapping.anyagEgysegar);
        assertEquals(4, mapping.dijEgysegar);
        assertEquals(5, mapping.anyagOsszeg);
        assertEquals(6, mapping.dijOsszeg);
        assertEquals(7, mapping.sorosszeg);
        assertEquals(-1, mapping.egysegar);
        assertFalse(mapping.bizonytalan);
        assertTrue(mapping.folytathato());
    }

    @Test
    void fejlecTippelAnyagarEsMunkadij() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Anyagár", "Anyag eár", "Munkadíj", "Díj"));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Anyagár"));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Anyag eár"));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.DIJ_EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Munkadíj"));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.DIJ_EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Díj"));
        assertTrue(mapping.bizonytalan);
        assertEquals(-1, mapping.anyagEgysegar);
        assertEquals(-1, mapping.dijEgysegar);
    }

    @Test
    void egyetlenEgysegarArSzerep() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár"));
        assertEquals(2, mapping.egyseg);
        assertEquals(3, mapping.egysegar);
        assertEquals(GipszKoltsegvetesOszlop.Szerep.EGYSEGAR, mapping.szerep(3));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.EGYSEG, mapping.szerep(2));
        assertFalse(GipszKoltsegvetesOlvaso.arSzeruKulcs("egyseg"));
        assertTrue(GipszKoltsegvetesOlvaso.arSzeruKulcs("egysegar"));
        assertTrue(mapping.folytathato());
    }

    @Test
    void ketEgysegarBizonytalanKeziValasztas() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár", "Egységár"));
        assertTrue(mapping.bizonytalan);
        assertEquals(-1, mapping.egysegar);
        assertFalse(mapping.folytathato());
        mapping.oszlopSzerep(3, GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR);
        mapping.oszlopSzerep(4, GipszKoltsegvetesOszlop.Szerep.DIJ_EGYSEGAR);
        assertTrue(mapping.kezi);
        assertTrue(mapping.folytathato());
        assertEquals(3, mapping.anyagEgysegar);
        assertEquals(4, mapping.dijEgysegar);
    }

    @Test
    void keziFelulirasNyer() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Anyag egységár", "Díj egységár"));
        assertEquals(3, mapping.anyagEgysegar);
        mapping.oszlopSzerep(3, GipszKoltsegvetesOszlop.Szerep.EGYSEGAR);
        mapping.oszlopSzerep(4, GipszKoltsegvetesOszlop.Szerep.NINCS);
        assertTrue(mapping.kezi);
        assertEquals(3, mapping.egysegar);
        assertEquals(-1, mapping.anyagEgysegar);
        assertEquals(-1, mapping.dijEgysegar);
        assertEquals(GipszKoltsegvetesOszlop.Szerep.EGYSEGAR, mapping.szerep(3));
        assertTrue(mapping.folytathato());
    }

    @Test
    void ketSorosAnyagDijCimkek() throws Exception {
        File fajl = xlsx("ketsoros-ar.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            Row elso = lap.createRow(0);
            elso.createCell(0).setCellValue("Megnevezés");
            elso.createCell(1).setCellValue("Mennyiség");
            elso.createCell(2).setCellValue("Egység");
            elso.createCell(3).setCellValue("Anyag");
            elso.createCell(5).setCellValue("Díj");
            lap.addMergedRegion(new CellRangeAddress(0, 1, 0, 0));
            lap.addMergedRegion(new CellRangeAddress(0, 1, 1, 1));
            lap.addMergedRegion(new CellRangeAddress(0, 1, 2, 2));
            lap.addMergedRegion(new CellRangeAddress(0, 0, 3, 4));
            lap.addMergedRegion(new CellRangeAddress(0, 0, 5, 6));
            Row masodik = lap.createRow(1);
            masodik.createCell(3).setCellValue("Egységár");
            masodik.createCell(4).setCellValue("Összeg");
            masodik.createCell(5).setCellValue("Egységár");
            masodik.createCell(6).setCellValue("Összeg");
            Row tetel = lap.createRow(2);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(12.5);
            tetel.createCell(2).setCellValue("m2");
        });
        GipszKoltsegvetesOlvaso.OszlopKep kep = GipszKoltsegvetesOlvaso.oszlopKep(fajl, 0);
        assertEquals(2, kep.fejlecSorok);
        assertTrue(kep.fejlecCimkek.get(3).toLowerCase().contains("anyag"));
        assertTrue(kep.fejlecCimkek.get(3).toLowerCase().contains("egységár")
                || kep.fejlecCimkek.get(3).toLowerCase().contains("egysegar")
                || GipszKoltsegvetesIlleszto.fejlecKulcs(kep.fejlecCimkek.get(3)).contains("egysegar"));
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        assertEquals(0, mapping.megnevezes);
        assertEquals(1, mapping.mennyiseg);
        assertEquals(2, mapping.egyseg);
        assertEquals(3, mapping.anyagEgysegar);
        assertEquals(4, mapping.anyagOsszeg);
        assertEquals(5, mapping.dijEgysegar);
        assertEquals(6, mapping.dijOsszeg);
        assertEquals(1, kep.tetelDb);
        assertEquals("Árazatlan költségvetés.", mapping.arAllapot(kep));
        assertFalse(kep.elonezet.isEmpty());
        assertEquals("Gipszkarton válaszfal", kep.elonezet.get(0).get(0));
    }

    @Test
    void osszevontEgysegarAnyagDijAlsoSor() throws Exception {
        File fajl = xlsx("egysegar-bontas.xlsx", wb -> {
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
            Row tetel = lap.createRow(2);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(12.5);
            tetel.createCell(2).setCellValue("m2");
            tetel.createCell(3).setCellValue(1800);
            tetel.createCell(4).setCellValue(2700);
        });
        GipszKoltsegvetesOlvaso.OszlopKep kep = GipszKoltsegvetesOlvaso.oszlopKep(fajl, 0);
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        assertEquals(3, mapping.anyagEgysegar);
        assertEquals(4, mapping.dijEgysegar);
        assertEquals(1, mapping.arazottSorDb(kep));
        assertEquals("1 tételben már van ár.", mapping.arAllapot(kep));
    }

    @Test
    void mappingJsonOdaVisszaAjanlaton() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár", "Összesen"));
        mapping.lapNev = "Költségvetés";
        mapping.lapIndex = 1;
        mapping.fejlecSor = 0;
        mapping.fejlecSorok = 2;
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.nev = "Próba";
        ajanlat.koltsegvetesOszlop = mapping;
        String json = ajanlat.koltsegvetesOszlop.json();
        assertNotNull(json);
        GipszKoltsegvetesOszlop vissza = GipszKoltsegvetesOszlop.jsonbol(json);
        assertNotNull(vissza);
        assertEquals("Költségvetés", vissza.lapNev);
        assertEquals(1, vissza.lapIndex);
        assertEquals(2, vissza.fejlecSorok);
        assertEquals(0, vissza.megnevezes);
        assertEquals(1, vissza.mennyiseg);
        assertEquals(3, vissza.egysegar);
        assertEquals(4, vissza.sorosszeg);
        GipszArajanlat masik = new GipszArajanlat();
        masik.koltsegvetesOszlop = GipszTarolo.koltsegvetesOszlopJsonbol(json);
        assertEquals(3, masik.koltsegvetesOszlop.egysegar);
    }

    @Test
    void regiAjanlatNullMappinggelBetolt() {
        GipszArajanlat regi = new GipszArajanlat();
        regi.nev = "Régi";
        regi.koltsegvetesOszlop = GipszTarolo.koltsegvetesOszlopJsonbol(null);
        assertNull(regi.koltsegvetesOszlop);
        assertNull(GipszKoltsegvetesOszlop.jsonbol(""));
        assertNull(GipszKoltsegvetesOszlop.jsonbol("{nem json"));
        assertTrue(GipszTarolo.ajanlatFejOszlopokSql().contains("koltsegvetes_oszlop_json"));
        GipszArajanlat mentett = new GipszArajanlat();
        mentett.koltsegvetesOszlop = null;
        String json = mentett.koltsegvetesOszlop == null ? null : mentett.koltsegvetesOszlop.json();
        assertNull(GipszTarolo.koltsegvetesOszlopJsonbol(json));
    }

    @Test
    void nincsArOszlopFolytathatoFigyelmeztetessel() throws Exception {
        File fajl = tempDir.resolve("egyszeru.csv").toFile();
        try (InputStream in = getClass().getResourceAsStream("/koltsegvetes/egyszeru.csv")) {
            assertNotNull(in);
            Files.copy(in, fajl.toPath());
        }
        GipszKoltsegvetesOlvaso.OszlopKep kep = GipszKoltsegvetesOlvaso.oszlopKep(fajl, 0);
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        mapping.fejlecCimkek = new java.util.ArrayList<>(kep.fejlecCimkek);
        assertEquals(0, mapping.megnevezes);
        assertEquals(1, mapping.mennyiseg);
        assertEquals(2, mapping.egyseg);
        assertFalse(mapping.vanEgysegarOszlop());
        assertTrue(mapping.folytathato());
        assertTrue(mapping.visszaIrasiFigyelmeztetes().contains("visszaírás"));
        assertEquals("Árazatlan költségvetés.", mapping.arAllapot(kep));
    }

    @Test
    void uresEgysegarOszlopFolytathato() throws Exception {
        File fajl = csv("ures-egysegar.csv",
                "Megnevezés;Mennyiség;Egység;Egységár\n"
                        + "Gipszkarton válaszfal;12,5;m2;\n"
                        + "CW 75 profil;8;fm;\n");
        GipszKoltsegvetesOlvaso.OszlopKep kep = GipszKoltsegvetesOlvaso.oszlopKep(fajl, 0);
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        mapping.fejlecCimkek = new java.util.ArrayList<>(kep.fejlecCimkek);
        assertEquals(3, mapping.egysegar);
        assertTrue(mapping.vanEgysegarOszlop());
        assertTrue(mapping.folytathato());
        assertEquals("", mapping.visszaIrasiFigyelmeztetes());
        assertEquals("Árazatlan költségvetés.", mapping.arAllapot(kep));
    }

    @Test
    void rovidAnyagDijEsEgysegCimkek() {
        assertEquals(GipszKoltsegvetesOszlop.Szerep.EGYSEG,
                GipszKoltsegvetesOszlop.szerepACimkebol("egys."));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Anyag"));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.DIJ_EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Díj"));
        assertEquals(GipszKoltsegvetesOszlop.Szerep.EGYSEGAR,
                GipszKoltsegvetesOszlop.szerepACimkebol("Anyag+Díj"));
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "ssz.", "leírás", "menny.", "egys.", "Anyag", "Díj", "Anyag+Díj", "összeg"));
        assertEquals(1, mapping.megnevezes);
        assertEquals(2, mapping.mennyiseg);
        assertEquals(3, mapping.egyseg);
        assertEquals(4, mapping.anyagEgysegar);
        assertEquals(5, mapping.dijEgysegar);
        assertEquals(6, mapping.egysegar);
        assertEquals(7, mapping.sorosszeg);
        assertTrue(mapping.vanEgysegarOszlop());
        assertTrue(mapping.folytathato());
    }

    @Test
    void csakOsszesenOszlopFolytathato() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Összesen"));
        mapping.fejlecCimkek = new java.util.ArrayList<>(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Összesen"));
        assertEquals(3, mapping.sorosszeg);
        assertFalse(mapping.vanEgysegarOszlop());
        assertTrue(mapping.folytathato());
        assertTrue(mapping.visszaIrasiFigyelmeztetes().contains("egységár"));
    }

    @Test
    void egyOszlopEgySzerep() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(List.of(
                "Megnevezés", "Mennyiség", "Egység", "Egységár"));
        mapping.oszlopSzerep(3, GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR);
        mapping.oszlopSzerep(2, GipszKoltsegvetesOszlop.Szerep.ANYAG_EGYSEGAR);
        assertEquals(2, mapping.anyagEgysegar);
        assertEquals(-1, mapping.egysegar);
        assertEquals(GipszKoltsegvetesOszlop.Szerep.NINCS, mapping.szerep(3));
        assertEquals(-1, mapping.egyseg);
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

    @FunctionalInterface
    private interface Munkafuzet {
        void ir(Workbook wb) throws IOException;
    }
}
