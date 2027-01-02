package MunkaKezeles.szakagi;

/**
 * A szakági normák a kalkuláció {@code norma_id} mezőjében eltolt azonosítót kapnak,
 * hogy a gipszkarton {@code gipsz_norma.id} tartománnyal ne ütközzenek.
 */
public final class SzakagiAzon {

    public static final int ELTOLAS = 1_000_000;
    public static final String SZAKAG_GEPI_FOLDMUNKA = "Gépi földmunka";
    public static final String SZAKAG_KOMUVES = "Kőműves";
    public static final String SZAKAG_NYILASZARO = "Nyílászáró";

    private SzakagiAzon() {
    }

    public static boolean szakagiNormaId(int normaId) {
        return normaId >= ELTOLAS;
    }

    public static int kalkulacioId(int szakagiNormaId) {
        return ELTOLAS + szakagiNormaId;
    }

    public static int szakagiId(int kalkulacioId) {
        return kalkulacioId - ELTOLAS;
    }
}
