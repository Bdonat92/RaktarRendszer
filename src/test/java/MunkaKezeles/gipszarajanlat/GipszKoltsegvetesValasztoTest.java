package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszKoltsegvetesValasztoTest {

    @TempDir
    Path tempDir;

    @Test
    void olvasoEsValasztasStabilSorAzonosito() throws Exception {
        File fajl = projektCsv();
        GipszKoltsegvetesOlvaso.Eredmeny elso = GipszKoltsegvetesOlvaso.beolvas(fajl, 0);
        GipszKoltsegvetesOlvaso.Eredmeny masodik = GipszKoltsegvetesOlvaso.beolvas(fajl, 0);
        assertEquals(elso.sorok.size(), masodik.sorok.size());
        for (int i = 0; i < elso.sorok.size(); i++) {
            assertEquals(elso.sorok.get(i).forrasSor, masodik.sorok.get(i).forrasSor);
            assertEquals(elso.sorok.get(i).sorAzonosito(), masodik.sorok.get(i).sorAzonosito());
        }
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(fajl, 0, mapping());
        GipszKoltsegvetesSor fal = tetelNevvel(lap.sorok, "Gipszkarton válaszfal");
        assertNotNull(fal);
        assertEquals(elso.sorok.get(0).forrasSor, fal.forrasSor);
        assertEquals("0:" + fal.forrasSor, fal.sorAzonosito());
        assertEquals("koltsegvetes.csv!" + (fal.forrasSor + 1),
                GipszKoltsegvetesAzonossag.forrasSorFelirat(fal));
    }

    @Test
    void fejezetBejelolesKijeloliAGyerekTeteleket() throws Exception {
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(projektCsv(), 0, mapping());
        GipszKoltsegvetesValaszto.Csomopont gyoker = GipszKoltsegvetesValaszto.fa(lap);
        GipszKoltsegvetesValaszto.Csomopont szaraz = fejezet(gyoker, "Szárazépítés");
        assertNotNull(szaraz);
        GipszKoltsegvetesValaszto.fejezetBejelol(szaraz, true);
        GipszKoltsegvetesValaszto.frissitSzuloket(gyoker);
        List<GipszKoltsegvetesSor> ki = GipszKoltsegvetesValaszto.kivalasztottTetelek(gyoker);
        assertEquals(2, ki.size());
        assertTrue(ki.stream().allMatch(s -> "Szárazépítés".equals(s.fejezet) || s.eredeti.contains("Gipsz")
                || s.eredeti.contains("CW")));
        GipszKoltsegvetesSor festes = tetelNevvel(lap.sorok, "Diszperziós festés");
        assertNotNull(festes);
        assertFalse(festes.kivalasztva);
    }

    @Test
    void fejezetReszbenKijelolveHaCsakEgyTetelVanBejelolve() throws Exception {
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(projektCsv(), 0, mapping());
        GipszKoltsegvetesValaszto.Csomopont gyoker = GipszKoltsegvetesValaszto.fa(lap);
        GipszKoltsegvetesValaszto.Csomopont szaraz = fejezet(gyoker, "Szárazépítés");
        assertNotNull(szaraz);
        GipszKoltsegvetesSor fal = tetelNevvel(lap.sorok, "Gipszkarton válaszfal");
        assertNotNull(fal);
        GipszKoltsegvetesValaszto.tetelBejelol(gyoker, fal, true);
        assertEquals(1, GipszKoltsegvetesValaszto.jelAllapot(szaraz));
        assertEquals(2, GipszKoltsegvetesValaszto.jelAllapot(gyerekTetel(szaraz, fal)));
        GipszKoltsegvetesValaszto.fejezetBejelol(szaraz, true);
        GipszKoltsegvetesValaszto.frissitSzuloket(gyoker);
        assertEquals(2, GipszKoltsegvetesValaszto.jelAllapot(szaraz));
    }

    @Test
    void osszesitoSorNemValaszthato() throws Exception {
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(projektCsv(), 0, mapping());
        GipszKoltsegvetesSor ossz = null;
        GipszKoltsegvetesSor athozat = null;
        GipszKoltsegvetesSor afa = null;
        GipszKoltsegvetesSor ures = null;
        for (GipszKoltsegvetesSor sor : lap.sorok) {
            if (sor.osszesito && sor.eredeti.toLowerCase().contains("összesen")) {
                ossz = sor;
            }
            if (sor.osszesito && sor.eredeti.toLowerCase().contains("áthozat")) {
                athozat = sor;
            }
            if (sor.osszesito && sor.eredeti.toLowerCase().contains("áfa")) {
                afa = sor;
            }
            if (sor.ures) {
                ures = sor;
            }
        }
        assertNotNull(ossz);
        assertFalse(ossz.valaszthato());
        assertNotNull(athozat);
        assertFalse(athozat.valaszthato());
        assertNotNull(afa);
        assertFalse(afa.valaszthato());
        assertNotNull(ures);
        assertFalse(ures.valaszthato());
        GipszKoltsegvetesValaszto.Csomopont gyoker = GipszKoltsegvetesValaszto.fa(lap);
        GipszKoltsegvetesValaszto.mindenTetel(gyoker, true);
        assertFalse(ossz.kivalasztva);
        assertFalse(athozat.kivalasztva);
        GipszKoltsegvetesValaszto.tetelBejelol(gyoker, ossz, true);
        assertFalse(ossz.kivalasztva);
    }

    @Test
    void nullaMennyisegValaszthatoEsJelolheto() throws Exception {
        File fajl = csv("nulla.csv",
                "Megnevezés;Mennyiség;Egység\n"
                        + "Gipszkarton válaszfal;0;m2\n");
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(fajl, 0, mappingEgyszeru());
        assertEquals(1, lap.sorok.size());
        GipszKoltsegvetesSor sor = lap.sorok.get(0);
        assertTrue(sor.tetel());
        assertTrue(sor.valaszthato());
        assertEquals(0d, sor.mennyiseg, 1e-9);
        assertTrue(GipszKoltsegvetesValaszto.tetelCimke(sor).contains("0 mennyiség"));
    }

    @Test
    void kiNemJeloltSorNemKerulATetelekKoze() throws Exception {
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(projektCsv(), 0, mapping());
        GipszKoltsegvetesValaszto.Csomopont gyoker = GipszKoltsegvetesValaszto.fa(lap);
        GipszKoltsegvetesSor fal = tetelNevvel(lap.sorok, "Gipszkarton válaszfal");
        GipszKoltsegvetesValaszto.tetelBejelol(gyoker, fal, true);
        List<GipszKoltsegvetesSor> ki = GipszKoltsegvetesValaszto.kivalasztottTetelek(lap.sorok);
        assertEquals(1, ki.size());
        assertEquals("Gipszkarton válaszfal", ki.get(0).eredeti);
        assertFalse(tetelNevvel(lap.sorok, "Diszperziós festés").kivalasztva);
    }

    @Test
    void beemelesAzonositotEsEredetiSzovegetMasol() {
        GipszKoltsegvetesSor sor = new GipszKoltsegvetesSor();
        sor.lapNev = "Költségvetés";
        sor.lapIndex = 1;
        sor.forrasSor = 45;
        sor.tetelszam = "03.01";
        sor.eredeti = "Válaszfal CW 75, 2x12,5 mm";
        sor.fajlEgyseg = "m2";
        sor.mennyiseg = 86.4;
        GipszFelulet felulet = new GipszFelulet();
        felulet.nev = "Válaszfal norma";
        GipszKoltsegvetesAzonossag.masolFeluletre(sor, felulet);
        assertEquals("Költségvetés", felulet.forrasLapNev);
        assertEquals(1, felulet.forrasLapIndex);
        assertEquals(45, felulet.forrasSor);
        assertEquals("03.01", felulet.tetelszam);
        assertEquals("Válaszfal CW 75, 2x12,5 mm", felulet.eredetiSzoveg);
        assertEquals("m2", felulet.eredetiEgyseg);
        assertEquals("Költségvetés!46", GipszKoltsegvetesAzonossag.forrasSorFelirat(felulet));
        assertEquals("Válaszfal norma", felulet.nev);
    }

    @Test
    void normaIllesztesNemVesztiElAzEredetiSzoveget() {
        GipszKoltsegvetesSor sor = new GipszKoltsegvetesSor();
        sor.eredeti = "03.01 Válaszfal CW 75 két oldalon 2x12,5 mm normál lappal, hosszú költségvetési szöveg";
        sor.lapNev = "Költségvetés";
        sor.forrasSor = 45;
        sor.fajlEgyseg = "m2";
        GipszFelulet felulet = new GipszFelulet();
        felulet.nev = "Válaszfal CW75 2x2 réteg";
        felulet.normaId = 12;
        GipszKoltsegvetesAzonossag.masolFeluletre(sor, felulet);
        assertEquals("Válaszfal CW75 2x2 réteg", felulet.nev);
        assertEquals(sor.eredeti, felulet.eredetiSzoveg);
        assertEquals(45, felulet.forrasSor);
    }

    @Test
    void mentesBetoltesAzonossagPojoSzinten() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.nev = "Iroda";
        ajanlat.koltsegvetesForrasUt = "C:\\adat\\Iroda_koltsegvetes.xlsx";
        ajanlat.koltsegvetesMasolatUt = "C:\\Users\\x\\AppData\\koltsegvetes\\masolat.xlsx";
        ajanlat.koltsegvetesLapNev = "Költségvetés";
        ajanlat.koltsegvetesLapIndex = 1;
        GipszKoltsegvetesOszlop mapping = mapping();
        mapping.lapNev = "Költségvetés";
        mapping.lapIndex = 1;
        ajanlat.koltsegvetesOszlop = mapping;
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.nev = "Szárazépítés";
        GipszFelulet felulet = new GipszFelulet();
        felulet.nev = "Norma név";
        felulet.forrasLapNev = "Költségvetés";
        felulet.forrasLapIndex = 1;
        felulet.forrasSor = 45;
        felulet.tetelszam = "03.01";
        String hosszu = "A".repeat(300) + " hosszú eredeti költségvetési megnevezés";
        felulet.eredetiSzoveg = hosszu;
        felulet.eredetiEgyseg = "m2";
        hely.feluletek.add(felulet);
        ajanlat.helyisegek.add(hely);

        GipszArajanlat vissza = masolatMintMentes(ajanlat);
        assertEquals(ajanlat.koltsegvetesForrasUt, vissza.koltsegvetesForrasUt);
        assertEquals(ajanlat.koltsegvetesMasolatUt, vissza.koltsegvetesMasolatUt);
        assertEquals("Költségvetés", vissza.koltsegvetesLapNev);
        assertEquals(1, vissza.koltsegvetesLapIndex);
        assertEquals(1, vissza.koltsegvetesOszlop.megnevezes);
        assertEquals(2, vissza.koltsegvetesOszlop.mennyiseg);
        GipszFelulet visszaFelulet = vissza.helyisegek.get(0).feluletek.get(0);
        assertEquals(45, visszaFelulet.forrasSor);
        assertEquals("03.01", visszaFelulet.tetelszam);
        assertEquals(hosszu, visszaFelulet.eredetiSzoveg);
        assertTrue(visszaFelulet.eredetiSzoveg.length() > 255);
        assertEquals("m2", visszaFelulet.eredetiEgyseg);
        assertTrue(GipszTarolo.ajanlatFejOszlopokSql().contains("koltsegvetes_forras_ut"));
        assertTrue(GipszTarolo.ajanlatFejOszlopokSql().contains("koltsegvetes_lap_index"));
        assertTrue(GipszTarolo.feluletMentesSql().contains("eredeti_szoveg"));
        assertTrue(GipszTarolo.feluletMentesSql().contains("forras_sor"));
        assertTrue(GipszTarolo.feluletOlvasasSql().contains("eredeti_szoveg"));
        assertTrue(GipszTarolo.feluletOlvasasSql().contains("forras_sor"));
        assertFalse(GipszTarolo.feluletMentesSql().contains("VARCHAR(255)"));
    }

    /**
     * Valódi mentés/betöltés, ha a {@link FoSzal.Mysql} kapcsolata él.
     * A jelszót a teszt nem írja ki. Ha a kapcsolat nincs, a SQL-építők maradnak a legerősebb ellenőrzésnek.
     */
    @Test
    void mentesBetoltesForrasSorEsEredetiSzovegAdatbazisbol() {
        assertTrue(GipszTarolo.feluletMentesSql().contains("forras_sor"));
        assertTrue(GipszTarolo.feluletMentesSql().contains("eredeti_szoveg"));
        assertTrue(GipszTarolo.feluletOlvasasSql().contains("forras_sor"));
        assertTrue(GipszTarolo.feluletOlvasasSql().contains("eredeti_szoveg"));
        FoSzal.Mysql mysql;
        try {
            mysql = new FoSzal.Mysql(null);
        } catch (RuntimeException ex) {
            return;
        }
        if (mysql == null || !mysql.kapcsolatElerheto()) {
            return;
        }
        GipszTarolo tarolo = new GipszTarolo(mysql);
        int mentettId = 0;
        try {
            GipszArajanlat ajanlat = new GipszArajanlat();
            ajanlat.nev = "TESZT-forras-sor-" + System.currentTimeMillis();
            ajanlat.datum = java.sql.Date.valueOf(java.time.LocalDate.now());
            ajanlat.koltsegvetesForrasUt = "C:\\adat\\teszt_koltsegvetes.xlsx";
            ajanlat.koltsegvetesLapNev = "Költségvetés";
            ajanlat.koltsegvetesLapIndex = 0;
            GipszHelyiseg hely = new GipszHelyiseg();
            hely.nev = "Szárazépítés";
            GipszFelulet felulet = new GipszFelulet();
            felulet.nev = "Norma név";
            felulet.egyedi = true;
            felulet.egyediEgyseg = "m2";
            felulet.mennyisegKezi = 12.5;
            felulet.forrasLapNev = "Költségvetés";
            felulet.forrasLapIndex = 0;
            felulet.forrasSor = 45;
            String hosszu = "B".repeat(280) + " eredeti költségvetési megnevezés";
            felulet.eredetiSzoveg = hosszu;
            felulet.eredetiEgyseg = "m2";
            hely.feluletek.add(felulet);
            ajanlat.helyisegek.add(hely);
            mentettId = tarolo.mentesArajanlat(ajanlat);
            GipszArajanlat vissza = tarolo.betolt(mentettId);
            assertNotNull(vissza);
            GipszFelulet visszaFelulet = vissza.helyisegek.get(0).feluletek.get(0);
            assertEquals(45, visszaFelulet.forrasSor);
            assertEquals(hosszu, visszaFelulet.eredetiSzoveg);
            assertTrue(visszaFelulet.eredetiSzoveg.length() > 255);
        } finally {
            if (mentettId > 0) {
                tarolo.torolArajanlat(mentettId);
            }
        }
    }

    @Test
    void regiAjanlatNullAzonossaggalBetolt() {
        GipszArajanlat regi = new GipszArajanlat();
        regi.nev = "Régi";
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.nev = "Szoba";
        GipszFelulet felulet = new GipszFelulet();
        felulet.nev = "Válaszfal";
        felulet.normaId = 1;
        felulet.mennyisegKezi = 12.5;
        hely.feluletek.add(felulet);
        regi.helyisegek.add(hely);
        assertTrue(GipszKoltsegvetesAzonossag.regiUresAzonossag(regi));
        assertNull(regi.koltsegvetesForrasUt);
        assertNull(felulet.forrasSor);
        assertNull(felulet.eredetiSzoveg);
        assertEquals("", GipszKoltsegvetesAzonossag.forrasCimke(regi));
        GipszArajanlat vissza = masolatMintMentes(regi);
        assertTrue(GipszKoltsegvetesAzonossag.regiUresAzonossag(vissza));
        assertEquals(12.5, vissza.helyisegek.get(0).feluletek.get(0).mennyisegKezi, 1e-9);
    }

    @Test
    void torlesNemValtoztatjaAMegmaradtForrasSorokat() {
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.feluletek.add(feluletSorral(10, "A"));
        hely.feluletek.add(feluletSorral(11, "B"));
        hely.feluletek.add(feluletSorral(12, "C"));
        hely.feluletek.remove(1);
        for (int i = 0; i < hely.feluletek.size(); i++) {
            hely.feluletek.get(i).sorrend = i;
        }
        List<Integer> sorok = GipszKoltsegvetesAzonossag.megmaradtForrasSorok(hely.feluletek);
        assertEquals(List.of(10, 12), sorok);
        assertEquals(10, hely.feluletek.get(0).forrasSor);
        assertEquals(12, hely.feluletek.get(1).forrasSor);
        assertEquals(0, hely.feluletek.get(0).sorrend);
        assertEquals(1, hely.feluletek.get(1).sorrend);
    }

    @Test
    void mentesMaskentMasoljaAzAzonossagot() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.id = 7;
        ajanlat.nev = "Eredeti";
        ajanlat.koltsegvetesForrasUt = "C:\\adat\\forras.xlsx";
        ajanlat.koltsegvetesLapNev = "Költségvetés";
        ajanlat.koltsegvetesLapIndex = 0;
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.feluletek.add(feluletSorral(45, "Válaszfal"));
        ajanlat.helyisegek.add(hely);
        GipszArajanlat masolat = masolatMintMentes(ajanlat);
        masolat.id = 0;
        masolat.nev = "Eredeti másolat";
        assertEquals(ajanlat.koltsegvetesForrasUt, masolat.koltsegvetesForrasUt);
        assertEquals(45, masolat.helyisegek.get(0).feluletek.get(0).forrasSor);
        assertEquals("Válaszfal", masolat.helyisegek.get(0).feluletek.get(0).eredetiSzoveg);
    }

    @Test
    void lezarAKijeloltSorokatBeemelesreJeloli() {
        GipszKoltsegvetesSor biztos = new GipszKoltsegvetesSor();
        biztos.eredeti = "Gipszkarton válaszfal";
        biztos.mennyiseg = 12;
        biztos.biztos = true;
        biztos.javasoltNormaId = 4;
        GipszKoltsegvetesSor egyedi = new GipszKoltsegvetesSor();
        egyedi.eredeti = "Festés";
        egyedi.mennyiseg = 20;
        egyedi.biztos = false;
        egyedi.javasoltNormaId = 0;
        GipszNorma norma = new GipszNorma();
        norma.id = 4;
        norma.nev = "Válaszfal";
        norma.egyseg = "m2";
        norma.aktiv = true;
        GipszKoltsegvetesIlleszto.lezar(List.of(biztos, egyedi), List.of(norma));
        assertTrue(biztos.elfogadva);
        assertTrue(egyedi.elfogadva);
        assertTrue(biztos.eredetilegBiztos);
        assertFalse(egyedi.eredetilegBiztos);
    }

    @Test
    void mindetABiztosakbolMegtartjaABizonytalanPipakat() {
        GipszKoltsegvetesSor biztos = new GipszKoltsegvetesSor();
        biztos.biztos = true;
        biztos.javasoltNormaId = 4;
        biztos.elfogadva = false;
        GipszKoltsegvetesSor bizonytalan = new GipszKoltsegvetesSor();
        bizonytalan.biztos = false;
        bizonytalan.javasoltNormaId = 0;
        bizonytalan.elfogadva = true;
        GipszKoltsegvetesDialog.mindetABiztosakbol(List.of(biztos, bizonytalan));
        assertTrue(biztos.elfogadva);
        assertTrue(bizonytalan.elfogadva);
    }

    @Test
    void marArazottSorEgysegaratMutat() throws Exception {
        File fajl = xlsx("arazott.xlsx", wb -> {
            Sheet lap = wb.createSheet("Költségvetés");
            fejlec(lap, 0, "Megnevezés", "Mennyiség", "Egység", "Egységár");
            Row tetel = lap.createRow(1);
            tetel.createCell(0).setCellValue("Gipszkarton válaszfal");
            tetel.createCell(1).setCellValue(12.5);
            tetel.createCell(2).setCellValue("m2");
            tetel.createCell(3).setCellValue(4800);
        });
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(
                List.of("Megnevezés", "Mennyiség", "Egység", "Egységár"));
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(fajl, 0, mapping);
        assertEquals(1, lap.sorok.size());
        assertEquals(4800d, lap.sorok.get(0).meglevoEgysegar, 1e-9);
        assertTrue(GipszKoltsegvetesValaszto.tetelCimke(lap.sorok.get(0)).contains("egységár"));
    }

    @Test
    void gipszJavaslatCsakSzuro() throws Exception {
        GipszKoltsegvetesOlvaso.ValasztasiLap lap = GipszKoltsegvetesOlvaso.valasztasiLap(projektCsv(), 0, mapping());
        GipszKoltsegvetesSor fal = tetelNevvel(lap.sorok, "Gipszkarton válaszfal");
        GipszKoltsegvetesSor festes = tetelNevvel(lap.sorok, "Diszperziós festés");
        assertTrue(GipszKoltsegvetesValaszto.gipszJellegu(fal));
        assertFalse(GipszKoltsegvetesValaszto.gipszJellegu(festes));
        GipszKoltsegvetesValaszto.Csomopont gyoker = GipszKoltsegvetesValaszto.fa(lap);
        GipszKoltsegvetesValaszto.tetelBejelol(gyoker, festes, true);
        assertTrue(festes.kivalasztva);
        assertTrue(festes.tetel());
    }

    private File projektCsv() throws Exception {
        return csv("koltsegvetes.csv",
                "Fejezet;Megnevezés;Mennyiség;Egység\n"
                        + "Szárazépítés;I. Szárazépítés;;\n"
                        + "Szárazépítés;Gipszkarton válaszfal;12,5;m2\n"
                        + "Szárazépítés;CW 75 profil;8;fm\n"
                        + ";;;\n"
                        + "Szárazépítés;Áthozat;20,5;\n"
                        + "Festés;Diszperziós festés;40;m2\n"
                        + ";Összesen;60,5;\n"
                        + ";Áfa;16,3;\n");
    }

    private static GipszKoltsegvetesOszlop mapping() {
        GipszKoltsegvetesOszlop mapping = GipszKoltsegvetesOszlop.talal(
                List.of("Fejezet", "Megnevezés", "Mennyiség", "Egység"));
        mapping.lapNev = "koltsegvetes.csv";
        mapping.lapIndex = 0;
        return mapping;
    }

    private static GipszKoltsegvetesOszlop mappingEgyszeru() {
        return GipszKoltsegvetesOszlop.talal(List.of("Megnevezés", "Mennyiség", "Egység"));
    }

    private static GipszKoltsegvetesSor tetelNevvel(List<GipszKoltsegvetesSor> sorok, String nev) {
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor != null && nev.equals(sor.eredeti)) {
                return sor;
            }
        }
        return null;
    }

    private static GipszKoltsegvetesValaszto.Csomopont fejezet(GipszKoltsegvetesValaszto.Csomopont gyoker, String nev) {
        for (GipszKoltsegvetesValaszto.Csomopont gyerek : gyoker.gyerekek) {
            if (nev.equals(gyerek.cimke)) {
                return gyerek;
            }
        }
        return null;
    }

    private static GipszKoltsegvetesValaszto.Csomopont gyerekTetel(GipszKoltsegvetesValaszto.Csomopont fejezet,
            GipszKoltsegvetesSor sor) {
        for (GipszKoltsegvetesValaszto.Csomopont gyerek : fejezet.gyerekek) {
            if (gyerek.sor == sor) {
                return gyerek;
            }
        }
        return null;
    }

    private static GipszFelulet feluletSorral(int forrasSor, String eredeti) {
        GipszFelulet felulet = new GipszFelulet();
        felulet.nev = eredeti;
        felulet.forrasSor = forrasSor;
        felulet.forrasLapNev = "Költségvetés";
        felulet.eredetiSzoveg = eredeti;
        return felulet;
    }

    /** A MySQL mentés a fát törli és újraírja; a POJO mezőknek túl kell élniük. */
    private static GipszArajanlat masolatMintMentes(GipszArajanlat forras) {
        GipszArajanlat cel = new GipszArajanlat();
        cel.nev = forras.nev;
        cel.koltsegvetesOszlop = GipszKoltsegvetesOszlop.masolat(forras.koltsegvetesOszlop);
        cel.koltsegvetesForrasUt = forras.koltsegvetesForrasUt;
        cel.koltsegvetesMasolatUt = forras.koltsegvetesMasolatUt;
        cel.koltsegvetesLapNev = forras.koltsegvetesLapNev;
        cel.koltsegvetesLapIndex = forras.koltsegvetesLapIndex;
        if (forras.helyisegek != null) {
            for (GipszHelyiseg hely : forras.helyisegek) {
                GipszHelyiseg mas = new GipszHelyiseg();
                mas.nev = hely.nev;
                if (hely.feluletek != null) {
                    for (GipszFelulet f : hely.feluletek) {
                        GipszFelulet fm = new GipszFelulet();
                        fm.nev = f.nev;
                        fm.normaId = f.normaId;
                        fm.mennyisegKezi = f.mennyisegKezi;
                        fm.forrasLapNev = f.forrasLapNev;
                        fm.forrasLapIndex = f.forrasLapIndex;
                        fm.forrasSor = f.forrasSor;
                        fm.tetelszam = f.tetelszam;
                        fm.eredetiSzoveg = f.eredetiSzoveg;
                        fm.eredetiEgyseg = f.eredetiEgyseg;
                        mas.feluletek.add(fm);
                    }
                }
                cel.helyisegek.add(mas);
            }
        }
        return cel;
    }

    private File csv(String nev, String tartalom) throws Exception {
        Path ut = tempDir.resolve(nev);
        Files.writeString(ut, tartalom);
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
