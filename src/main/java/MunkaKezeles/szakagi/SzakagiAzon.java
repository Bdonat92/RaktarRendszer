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
    public static final String SZAKAG_ACS = "Ács";
    public static final String SZAKAG_TETOFEDES = "Tetőfedés";
    public static final String SZAKAG_BADOGOZAS = "Bádogozás";
    public static final String SZAKAG_SZIGETELES = "Szigetelés";
    public static final String SZAKAG_EPULETGEPESZET = "Épületgépészet";
    /** Megjelenítési főmappa: a három tetőszakág egy munkakör. A DB szakágneve külön marad. */
    public static final String CSOPORT_ACS_TETO_BADOG = "Ács-tetőfedés és bádogozás";

    private SzakagiAzon() {
    }

    public static boolean tetoCsoportSzakag(String szakag) {
        if (szakag == null) {
            return false;
        }
        String s = szakag.trim();
        return SZAKAG_ACS.equals(s) || SZAKAG_TETOFEDES.equals(s) || SZAKAG_BADOGOZAS.equals(s);
    }

    /** A fa első szintjén megjelenő név: a tetőszakágak a közös főmappa alatt vannak. */
    public static String faGyokerNev(String szakag) {
        if (tetoCsoportSzakag(szakag)) {
            return CSOPORT_ACS_TETO_BADOG;
        }
        return szakag == null ? "" : szakag.trim();
    }

    /**
     * Norma-fa útvonal. Tetőszakág: főmappa / szakág / munkanem.
     * A többi szakág marad szakág / munkanem.
     */
    public static String normaFaUtvonal(String szakag, String kategoria) {
        String szak = szakag == null ? "" : szakag.trim();
        String kat = kategoria == null || kategoria.isBlank() ? "Egyéb" : kategoria.trim();
        if (tetoCsoportSzakag(szak)) {
            return CSOPORT_ACS_TETO_BADOG + " / " + szak + " / " + kat;
        }
        return szak + " / " + kat;
    }

    /** Anyaglista szűrőcímke: a három tetőszakág a főmappa alatt, egyértelmű névvel. */
    public static String anyagSzuroCimke(String szakag) {
        if (tetoCsoportSzakag(szakag)) {
            return CSOPORT_ACS_TETO_BADOG + " / " + szakag.trim();
        }
        return szakag == null ? "" : szakag.trim();
    }

    /** A szűrőcímkéből a DB szakágnév. Főmappa esetén üres, mert az a három szakág együtt. */
    public static String szakagSzurobol(String cimke) {
        if (cimke == null || cimke.isBlank() || "(mind)".equals(cimke)) {
            return "";
        }
        String s = cimke.trim();
        if (CSOPORT_ACS_TETO_BADOG.equals(s)) {
            return "";
        }
        String elotag = CSOPORT_ACS_TETO_BADOG + " / ";
        if (s.regionMatches(true, 0, elotag, 0, elotag.length())) {
            return s.substring(elotag.length()).trim();
        }
        return s;
    }

    public static boolean tetoCsoportSzuro(String cimke) {
        return cimke != null && CSOPORT_ACS_TETO_BADOG.equals(cimke.trim());
    }

    /** Tetőszakágak sorrendje a főmappában: Ács, Tetőfedés, Bádogozás. */
    public static int tetoSzakagSorrend(String szakag) {
        if (SZAKAG_ACS.equals(szakag)) {
            return 0;
        }
        if (SZAKAG_TETOFEDES.equals(szakag)) {
            return 1;
        }
        if (SZAKAG_BADOGOZAS.equals(szakag)) {
            return 2;
        }
        return 3;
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
