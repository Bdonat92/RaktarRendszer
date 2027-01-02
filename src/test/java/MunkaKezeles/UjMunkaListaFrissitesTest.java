package MunkaKezeles;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Új munka után a Kalkulációkészítés és a Munkák listája is frissüljön.
 */
class UjMunkaListaFrissitesTest {

    @Test
    void kalkulacioEsMunkalistaSzerepelAFrissitendoAblakokKozott() {
        List<String> nevek = Arrays.asList(UjMunkaListaFrissites.NEV_SZERINT);
        assertTrue(nevek.contains("GipszArajanlatAblak"));
        assertTrue(nevek.contains("MunkaLista"));
    }
}
