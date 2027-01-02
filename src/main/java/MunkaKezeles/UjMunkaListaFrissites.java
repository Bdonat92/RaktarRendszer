package MunkaKezeles;

import FoSzal.KezeloFelulet;

/**
 * Új munka mentése után a munkákat megjelenítő nyitott listák újratöltése,
 * köztük a Kalkulációkészítés munka fája.
 */
public final class UjMunkaListaFrissites {

    private UjMunkaListaFrissites() {
    }

    /** Ablaknevek, amelyek {@code AblakFrissit()} metódussal töltik újra a munkalistát. */
    public static final String[] NEV_SZERINT = {
        "MunkaLista",
        "GipszArajanlatAblak"
    };

    public static void frissit(KezeloFelulet foAblak) {
        if (foAblak == null) {
            return;
        }
        for (String nev : NEV_SZERINT) {
            foAblak.AblakFrissit(nev);
        }
        foAblak.AblakFrissit("RaktarUjAnyagKi", 1);
        foAblak.AblakFrissit("MunkaKivalasztas", 2);
        foAblak.AblakFrissit("UjNapiBejegyzes", 1);
    }
}
