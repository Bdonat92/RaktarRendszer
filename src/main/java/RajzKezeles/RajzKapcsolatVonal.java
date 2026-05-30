package RajzKezeles;

/**
 * Kapcsoló↔lámpa (és hasonló) jelképi kapcsolat — szaggatott kvadratikus Bezier-görbe.
 *
 * <p>A rajzelem-séma nem rendelkezik külön kontroll-pont mezővel, ezért az {@code ertek}
 * (Tipus_nev) mezőben rögzítjük: {@code "kapcsolat:cpx,cpy"} (logikai pixel-koordináta).
 * A {@code tipus} egyedi, 34-es érték, hogy ne ütközzön a háttér-réteggel (30-33).</p>
 */
public final class RajzKapcsolatVonal {

    public static final int TIPUS = 34;
    public static final String ERTEK_PREFIX = "kapcsolat";

    private RajzKapcsolatVonal() {
    }

    public static boolean isKapcsolatVonal(RajzElem e) {
        if (e == null || e.Tipus != TIPUS) {
            return false;
        }
        String v = e.Tipus_nev;
        return v != null && v.trim().toLowerCase().startsWith(ERTEK_PREFIX);
    }

    /**
     * {@code "kapcsolat:cpx,cpy"} → {@code int[]{cpx, cpy}}, vagy {@code null} ha hibás formátum.
     */
    public static int[] parseControlPoint(String ertek) {
        if (ertek == null) {
            return null;
        }
        String trimmed = ertek.trim();
        int colonIdx = trimmed.indexOf(':');
        if (colonIdx < 0) {
            return null;
        }
        String rest = trimmed.substring(colonIdx + 1).trim();
        if (rest.isEmpty()) {
            return null;
        }
        String[] parts = rest.split(",");
        if (parts.length < 2) {
            return null;
        }
        try {
            int cpx = Integer.parseInt(parts[0].trim());
            int cpy = Integer.parseInt(parts[1].trim());
            return new int[] {cpx, cpy};
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static String formatErtek(int cpx, int cpy) {
        return ERTEK_PREFIX + ":" + cpx + "," + cpy;
    }
}
