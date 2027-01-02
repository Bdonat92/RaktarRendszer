package MunkaKezeles.szakagi;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SzakagiKeziArTest {

    @Test
    void keziArFelulirjaAzInternetest() {
        SzakagiAnyagAr internet = ar(1, 5000, false, true, LocalDateTime.of(2026, 1, 1, 10, 0));
        SzakagiAnyagAr kezi = ar(2, 6200, true, false, LocalDateTime.of(2026, 1, 2, 10, 0));
        SzakagiAnyagAr valasztott = SzakagiArValaszto.valaszt(List.of(internet, kezi), "t");
        assertEquals(6200d, valasztott.nettoEgysegar, 0.001);
        assertTrue(valasztott.kezi);
    }

    @Test
    void internetesFrissitesNemIrjaFelulAKeziArat() {
        SzakagiAnyagAr kezi = ar(2, 6200, true, false, LocalDateTime.now());
        assertFalse(SzakagiArValaszto.internetesFrissitesIrhat(List.of(kezi)));
        SzakagiAnyagAr internet = ar(1, 5000, false, true, LocalDateTime.now());
        assertTrue(SzakagiArValaszto.internetesFrissitesIrhat(List.of(internet)));
    }

    @Test
    void kesobbiInternetesArNyeroHaNincsKezi() {
        SzakagiAnyagAr regi = ar(1, 5000, false, true, LocalDateTime.of(2026, 1, 1, 8, 0));
        SzakagiAnyagAr uj = ar(2, 5400, false, true, LocalDateTime.of(2026, 6, 1, 8, 0));
        SzakagiAnyagAr valasztott = SzakagiArValaszto.valaszt(List.of(regi, uj), "t");
        assertEquals(5400d, valasztott.nettoEgysegar, 0.001);
        assertFalse(valasztott.kezi);
    }

    private static SzakagiAnyagAr ar(int id, double netto, boolean kezi, boolean internet, LocalDateTime mikor) {
        SzakagiAnyagAr a = new SzakagiAnyagAr();
        a.id = id;
        a.nettoEgysegar = netto;
        a.egyseg = "t";
        a.kezi = kezi;
        a.internetes = internet;
        a.aktiv = true;
        a.lekeresIdeje = mikor;
        a.forrasUrl = internet ? "https://example.invalid/ar" : "";
        return a;
    }
}
