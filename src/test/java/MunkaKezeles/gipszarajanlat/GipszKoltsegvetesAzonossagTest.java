package MunkaKezeles.gipszarajanlat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszKoltsegvetesAzonossagTest {

    @Test
    void visszairasGombCsakKulsoFajlnalKell() {
        assertFalse(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(null));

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

        GipszArajanlat forras = new GipszArajanlat();
        forras.koltsegvetesForrasUt = "C:\\adat\\G9D_PWR Labor kialakítása.xls";
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(forras));

        GipszArajanlat masolat = new GipszArajanlat();
        masolat.koltsegvetesMasolatUt = "C:\\adat\\munkamasolat.xls";
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(masolat));

        GipszArajanlat csakSor = new GipszArajanlat();
        GipszHelyiseg importHely = new GipszHelyiseg();
        GipszFelulet sor = new GipszFelulet();
        sor.forrasSor = 45;
        importHely.feluletek.add(sor);
        csakSor.helyisegek.add(importHely);
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(csakSor));

        GipszArajanlat csakSzoveg = new GipszArajanlat();
        GipszHelyiseg szovegHely = new GipszHelyiseg();
        GipszFelulet kiiras = new GipszFelulet();
        kiiras.eredetiSzoveg = "03.01 Válaszfal CW 75";
        szovegHely.feluletek.add(kiiras);
        csakSzoveg.helyisegek.add(szovegHely);
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(csakSzoveg));

        GipszArajanlat mentettKulso = new GipszArajanlat();
        mentettKulso.id = 17;
        mentettKulso.koltsegvetesForrasUt = "C:\\adat\\G9D_PWR Labor kialakítása.xls";
        GipszHelyiseg mentettHely = new GipszHelyiseg();
        GipszFelulet mentettSor = new GipszFelulet();
        mentettSor.forrasSor = 12;
        mentettSor.eredetiSzoveg = "03.02 Előtétfal";
        mentettHely.feluletek.add(mentettSor);
        mentettKulso.helyisegek.add(mentettHely);
        assertTrue(GipszKoltsegvetesAzonossag.kulsoFajlMegnyitva(mentettKulso));
    }
}
