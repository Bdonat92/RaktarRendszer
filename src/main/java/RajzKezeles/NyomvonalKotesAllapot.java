package RajzKezeles;

/** Logikai kötés / fizikai út tervezési állapota. */
public enum NyomvonalKotesAllapot {
    AUTO("Automatikus"),
    REVIEW("Ellenőrzendő"),
    APPROVED("Jóváhagyott"),
    MANUAL("Kézi"),
    LOCKED("Zárolt"),
    INVALID("Nincs megfelelő út");

    public final String cimke;

    NyomvonalKotesAllapot(String cimke) {
        this.cimke = cimke;
    }

    @Override
    public String toString() {
        return cimke;
    }
}
