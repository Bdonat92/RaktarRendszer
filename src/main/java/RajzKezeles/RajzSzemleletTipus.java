package RajzKezeles;

/**
 * {@code rajzok.szemlelet_tipus} – későbbi BIM / szinkron bővítésekhez stabil kódok.
 */
public final class RajzSzemleletTipus {

    public static final String ALAPRAJZ = "ALAPRAJZ";
    public static final String FALNEZET = "FALNEZET";

    private RajzSzemleletTipus() {
    }

    public static boolean isFalNezet(String tipus) {
        return FALNEZET.equalsIgnoreCase(tipus == null ? "" : tipus.trim());
    }
}
