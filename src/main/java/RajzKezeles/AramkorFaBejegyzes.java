package RajzKezeles;

/**
 * Egy áramkör tagja a listában: az alaprajzi/falnézeti szerelvény azonosítója és neve.
 */
public final class AramkorFaBejegyzes {

    public final int elemId;
    public final String nev;
    public final int tipus;

    public AramkorFaBejegyzes(int elemId, String nev, int tipus) {
        this.elemId = elemId;
        this.nev = nev == null ? "" : nev;
        this.tipus = tipus;
    }

    @Override
    public String toString() {
        return "↳ " + (nev.isBlank() ? ("#" + elemId) : nev);
    }
}
