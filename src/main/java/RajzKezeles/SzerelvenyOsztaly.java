package RajzKezeles;

/**
 * Szerelvény osztály a nyomvonal-tervezőhöz (név/ikon alapján).
 */
public enum SzerelvenyOsztaly {
    DUGALJ(true, true),
    KAPCSOLÓ(false, false),
    LÁMPA(false, false),
    KÖTŐDOBOZ(false, true),
    ELÓSZTÓ(false, true),
    EGYEB(false, false);

    public final boolean lancolhato;
    public final boolean lehetHub;

    SzerelvenyOsztaly(boolean lancolhato, boolean lehetHub) {
        this.lancolhato = lancolhato;
        this.lehetHub = lehetHub;
    }
}
