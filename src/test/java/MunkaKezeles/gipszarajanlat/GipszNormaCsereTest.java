package MunkaKezeles.gipszarajanlat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszNormaCsereTest {

    @Test
    void normaCsereMegtartjaAMennyisegetEsAKiirast() {
        GipszFelulet felulet = beemeltNorma();
        GipszNorma regi = norma(12, "Válaszfal CW75", "m2");
        GipszNorma uj = norma(18, "Előtétfal CW50", "m2");

        assertTrue(GipszNormaCsere.normara(felulet, regi, uj, 0.05));

        assertEquals(18, felulet.normaId);
        assertFalse(felulet.egyedi);
        assertEquals("Előtétfal CW50", felulet.nev);
        assertEquals(12.5d, felulet.mennyisegKezi);
        assertEquals("03.01 Válaszfal CW 75 két oldalon 2x12,5 mm", felulet.eredetiSzoveg);
        assertEquals(45, felulet.forrasSor);
        assertEquals("Költségvetés", felulet.forrasLapNev);
        assertEquals("m2", felulet.eredetiEgyseg);
        assertNull(felulet.munkadijEgysegKezi);
        assertNull(felulet.anyagEgysegKezi);
        assertFalse(felulet.anyagEgysegVegleges);
    }

    @Test
    void kezzelAtirtMegnevezesMegmarad() {
        GipszFelulet felulet = beemeltNorma();
        felulet.nev = "Irodai válaszfal, saját szöveg";
        GipszNorma regi = norma(12, "Válaszfal CW75", "m2");
        GipszNorma uj = norma(18, "Előtétfal CW50", "m2");

        assertTrue(GipszNormaCsere.normara(felulet, regi, uj, 0.05));
        assertEquals("Irodai válaszfal, saját szöveg", felulet.nev);
        assertEquals("03.01 Válaszfal CW 75 két oldalon 2x12,5 mm", felulet.eredetiSzoveg);
    }

    @Test
    void egyediSorbolNormaLeszAMennyiseggel() {
        GipszFelulet felulet = new GipszFelulet();
        felulet.egyedi = true;
        felulet.normaId = 0;
        felulet.nev = "Bontás, sitt elszállítás";
        felulet.eredetiSzoveg = "Bontás, sitt elszállítás";
        felulet.eredetiEgyseg = "m2";
        felulet.mennyisegKezi = 8d;
        felulet.forrasSor = 12;
        felulet.egyediOra = 0.4;
        felulet.egyediAnyagAr = 200;

        assertTrue(GipszNormaCsere.normara(felulet, null, norma(7, "Bontás", "m2"), 0.05));
        assertEquals(7, felulet.normaId);
        assertFalse(felulet.egyedi);
        assertEquals("Bontás", felulet.nev);
        assertEquals(8d, felulet.mennyisegKezi);
        assertEquals(12, felulet.forrasSor);
        assertEquals("Bontás, sitt elszállítás", felulet.eredetiSzoveg);
        assertEquals(0d, felulet.egyediOra);
        assertEquals(0d, felulet.egyediAnyagAr);
    }

    @Test
    void rosszNormaVisszaallithatoEgyediTetelre() {
        GipszFelulet felulet = beemeltNorma();
        GipszNorma regi = norma(12, "Válaszfal CW75", "m2");

        assertTrue(GipszNormaCsere.egyedire(felulet, regi));
        assertTrue(felulet.egyedi);
        assertEquals(0, felulet.normaId);
        assertEquals("03.01 Válaszfal CW 75 két oldalon 2x12,5 mm", felulet.nev);
        assertEquals(12.5d, felulet.mennyisegKezi);
        assertEquals(45, felulet.forrasSor);
        assertEquals("m2", felulet.egyediEgyseg);
    }

    @Test
    void ugyanazANormaNemValtoztat() {
        GipszFelulet felulet = beemeltNorma();
        GipszNorma regi = norma(12, "Válaszfal CW75", "m2");
        assertFalse(GipszNormaCsere.normara(felulet, regi, regi, 0.05));
        assertEquals(12, felulet.normaId);
        assertEquals(12.5d, felulet.mennyisegKezi);
    }

    @Test
    void kiirasOszlopCsakKulsoFajlnalKell() {
        GipszArajanlat sajat = new GipszArajanlat();
        sajat.nev = "Saját ajánlat";
        GipszHelyiseg hely = new GipszHelyiseg();
        hely.nev = "Szoba";
        GipszFelulet sajatSor = new GipszFelulet();
        sajatSor.nev = "Válaszfal CW75";
        sajatSor.normaId = 12;
        hely.feluletek.add(sajatSor);
        sajat.helyisegek.add(hely);
        assertFalse(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(sajat));

        GipszArajanlat kulso = new GipszArajanlat();
        kulso.koltsegvetesForrasUt = "C:\\adat\\G9D_PWR Labor kialakítása.xls";
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(kulso));

        GipszArajanlat csakSor = new GipszArajanlat();
        GipszHelyiseg importHely = new GipszHelyiseg();
        importHely.feluletek.add(beemeltNorma());
        csakSor.helyisegek.add(importHely);
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(csakSor));
    }

    @Test
    void kiirasFeliratAzEredetiSzoveg() {
        GipszFelulet felulet = beemeltNorma();
        assertEquals("03.01 Válaszfal CW 75 két oldalon 2x12,5 mm",
                GipszKoltsegvetesAzonossag.kiirasFelirat(felulet));
        felulet.eredetiSzoveg = null;
        assertEquals("", GipszKoltsegvetesAzonossag.kiirasFelirat(felulet));
    }

    private static GipszFelulet beemeltNorma() {
        GipszFelulet felulet = new GipszFelulet();
        felulet.normaId = 12;
        felulet.nev = "Válaszfal CW75";
        felulet.mennyisegKezi = 12.5d;
        felulet.hosszM = 0;
        felulet.magassagM = 0;
        felulet.hulladek = 0.05;
        felulet.munkadijEgysegKezi = 4500d;
        felulet.anyagEgysegKezi = 3200d;
        felulet.anyagEgysegVegleges = true;
        felulet.forrasLapNev = "Költségvetés";
        felulet.forrasSor = 45;
        felulet.eredetiSzoveg = "03.01 Válaszfal CW 75 két oldalon 2x12,5 mm";
        felulet.eredetiEgyseg = "m2";
        return felulet;
    }

    private static GipszNorma norma(int id, String nev, String egyseg) {
        GipszNorma norma = new GipszNorma();
        norma.id = id;
        norma.nev = nev;
        norma.egyseg = egyseg;
        return norma;
    }
}
