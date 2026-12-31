package MunkaKezeles.gipszarajanlat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GipszEuroKimenetTest {

    @Test
    void forintMaradHaNincsEuroKimenet() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.euroKimenet = false;
        ajanlat.euroArfolyam = 400;
        assertEquals(12500d, GipszEuroKimenet.kimenetiOsszeg(12500d, ajanlat), 1e-9);
        assertEquals("", GipszEuroKimenet.ellenorzes(ajanlat));
        assertFalse(GipszEuroKimenet.aktiv(ajanlat));
    }

    @Test
    void aMegadottArfolyammalValtEsKetTizedesreKerekit() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.euroKimenet = true;
        ajanlat.euroArfolyam = 400;
        assertTrue(GipszEuroKimenet.aktiv(ajanlat));
        assertEquals("", GipszEuroKimenet.ellenorzes(ajanlat));
        assertEquals(31.25d, GipszEuroKimenet.kimenetiOsszeg(12500d, ajanlat), 1e-9);
        assertEquals(10.01d, GipszEuroKimenet.euro(4005d, 400d), 1e-9);
        assertEquals(10.00d, GipszEuroKimenet.euro(4001d, 400d), 1e-9);
    }

    @Test
    void hianyzoArfolyamMegallitjaAKimenetet() {
        GipszArajanlat ajanlat = new GipszArajanlat();
        ajanlat.euroKimenet = true;
        ajanlat.euroArfolyam = 0;
        assertFalse(GipszEuroKimenet.aktiv(ajanlat));
        assertTrue(GipszEuroKimenet.ellenorzes(ajanlat).contains("árfolyam"));
        assertEquals(12500d, GipszEuroKimenet.kimenetiOsszeg(12500d, ajanlat), 1e-9);
    }

    @Test
    void aMentesSqlTartalmazzaAzEuroMezoket() {
        assertTrue(GipszTarolo.ajanlatFejOszlopokSql().contains("euro_kimenet"));
        assertTrue(GipszTarolo.ajanlatFejOszlopokSql().contains("euro_arfolyam"));
    }
}
