package EpuletTervezo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import EpuletTervezo.EpuletVillamosJelek.NyersIkon;
import RajzKezeles.SzerelvenyOsztaly;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EpuletVillamosJelekTest {

    @Test
    void mindenRajzoltOsztalyAtjonAKotodobozEsAKapcsolocsaladIs() {
        List<NyersIkon> ikonok = new ArrayList<>();
        ikonok.add(ikon("elem-1", "Dugalj", 10, 20, null));
        ikonok.add(ikon("elem-2", "Kapcsoló", 30, 20, 110.0));
        ikonok.add(ikon("elem-3", "Kapcsolócsalád 3-as", 50, 20, null));
        ikonok.add(ikon("elem-4", "Mennyezeti lámpa", 70, 20, null));
        ikonok.add(ikon("elem-5", "Lakáselosztó", 90, 20, 140.0));
        ikonok.add(ikon("fal-6", "Kötődoboz", 110, 40, 35.0));
        ikonok.add(ikon("elem-7", "Internet aljzat", 130, 20, null));
        ikonok.add(ikon("elem-8", "TV", 150, 20, null));

        String json = EpuletVillamosJelek.osztalyozottJson(5.0, ikonok);

        assertTrue(json.contains("\"kind\":\"DUGALJ\""));
        assertTrue(json.contains("\"kind\":\"KAPCSZO\""));
        assertTrue(json.contains("Kapcsolócsalád"));
        assertTrue(json.contains("\"kind\":\"LAMPA\""));
        assertTrue(json.contains("\"kind\":\"SZEKRENY\""));
        assertTrue(json.contains("\"kind\":\"KOTODOBOZ\""));
        assertTrue(json.contains("\"id\":\"fal-6\""));
        assertTrue(json.contains("\"mountMm\":350.0"));
        assertTrue(json.contains("\"mountMm\":1400.0"));
        assertFalse(json.contains("\"mountMm\":1100.0"));
        assertFalse(json.contains("Internet"));
        assertFalse(json.contains("\"TV\""));
        assertFalse(json.contains("\"kind\":\"EGYEB\""));
        int kapcsolo = json.split("\"kind\":\"KAPCSZO\"", -1).length - 1;
        assertEquals(2, kapcsolo);
    }

    @Test
    void uresRajzUresLista() {
        String json = EpuletVillamosJelek.osztalyozottJson(5.0, List.of());
        assertTrue(json.contains("\"jelek\":[]"));
        assertTrue(json.contains("\"mmPerPixel\":5.0"));
    }

    @Test
    void fajtaARajzoloOsztalyaitAdja() {
        assertEquals("DUGALJ", EpuletVillamosJelek.fajta(SzerelvenyOsztaly.DUGALJ));
        assertEquals("KAPCSZO", EpuletVillamosJelek.fajta(SzerelvenyOsztaly.KAPCSOLÓ));
        assertEquals("LAMPA", EpuletVillamosJelek.fajta(SzerelvenyOsztaly.LÁMPA));
        assertEquals("SZEKRENY", EpuletVillamosJelek.fajta(SzerelvenyOsztaly.ELÓSZTÓ));
        assertEquals("KOTODOBOZ", EpuletVillamosJelek.fajta(SzerelvenyOsztaly.KÖTŐDOBOZ));
        assertNull(EpuletVillamosJelek.fajta(SzerelvenyOsztaly.EGYEB));
        assertNull(EpuletVillamosJelek.fajta(null));
    }

    private static NyersIkon ikon(String id, String nev, double x, double y, Double mountCm) {
        Double mountMm = mountCm == null ? null : mountCm * 10.0;
        return new NyersIkon(id, nev, nev, nev, x, y, mountMm);
    }
}
