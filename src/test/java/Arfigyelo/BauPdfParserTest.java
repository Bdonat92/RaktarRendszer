package Arfigyelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.junit.jupiter.api.Test;

class BauPdfParserTest {

    @Test
    void egyszeruKnaufSor() {
        BauPdfParser.Tetel t = BauPdfParser.sorbol(
                "KN00167678      KNAUF A 13 GKB normál 12,5mm 1250x2000 mm  tábla                                                 56 db/raklap m2 804 Ft");
        assertNotNull(t);
        assertEquals("KN00167678", t.cikkszam);
        assertNull(t.altCikkszam);
        assertTrue(t.nev.toLowerCase().contains("knauf"));
        assertEquals("m2", t.egyseg);
        assertEquals(804.0, t.netto, 0.001);
        assertNotNull(t.kiszereles);
        assertTrue(t.kiszereles.toLowerCase().contains("raklap"));
    }

    @Test
    void ketCikkszamosSor() {
        BauPdfParser.Tetel t = BauPdfParser.sorbol(
                "SINIAT123375     //      SINIAT125637   GKB normál (SMART) 12,5mm 1200  // 1250x2000 mm tábla                          NEM RENDSZERMINŐSÍTETT m2 694 Ft");
        assertNotNull(t);
        assertEquals("SINIAT123375", t.cikkszam);
        assertEquals("SINIAT125637", t.altCikkszam);
        assertEquals("m2", t.egyseg);
        assertEquals(694.0, t.netto, 0.001);
    }

    @Test
    void darabArTizedessel() {
        BauPdfParser.Tetel t = BauPdfParser.sorbol(
                "RIG5200545758  Glasroc F csavar 40mm                                                                                                        1000 db/doboz    db 8,10 Ft");
        assertNotNull(t);
        assertEquals("RIG5200545758", t.cikkszam);
        assertEquals("db", t.egyseg);
        assertEquals(8.10, t.netto, 0.001);
        assertTrue(t.kiszereles.toLowerCase().contains("doboz"));
    }

    @Test
    void ezresTagolasuAr() {
        BauPdfParser.Tetel t = BauPdfParser.sorbol(
                "KN00167753    KNAUF IMPR GKB-I (impregnált) 12,5mm 1250x2000 mm tábla                                      56 db/raklap m2 1 076 Ft");
        assertNotNull(t);
        assertEquals(1076.0, t.netto, 0.001);
    }

    @Test
    void rendelésreNincsAr() {
        BauPdfParser.Tetel t = BauPdfParser.sorbol(
                "KN00002909      Fireboard F30mm 1250x2000 mm  tábla                                                                         20 db/raklap  m2 Rendelésre");
        assertNotNull(t);
        assertTrue(t.rendelésre);
        assertNull(t.netto);
        assertEquals("m2", t.egyseg);
    }

    @Test
    void fejlecNemTermek() {
        assertNull(BauPdfParser.sorbol("Cikkszám Megnevezés m.e. NETTÓ"));
        assertNull(BauPdfParser.sorbol("Szárazépítési termékek  árlistája"));
    }

    @Test
    void szovegbolDeduplikal() {
        String szoveg = ""
                + "KN00167678 KNAUF A 13 GKB m2 804 Ft\n"
                + "KN00167678 KNAUF A 13 GKB m2 999 Ft\n"
                + "KCS713610 Feinfresko board m2 2 955 Ft\n";
        List<BauPdfParser.Tetel> lista = BauPdfParser.szovegbol(szoveg);
        assertEquals(2, lista.size());
        assertEquals(804.0, lista.get(0).netto, 0.001);
        assertFalse(lista.get(1).cikkszam.isBlank());
    }
}
