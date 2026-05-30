package RajzKezeles;

/**
 * CAD-szerű méretezés egy falnézet-elemnél (perem + padlótól).
 */
public final class FalElemMeret {

    public final String pozicioOldal;
    public final double pozicioPeremCm;
    public final double magassagPadloCm;
    public final double pozicioBalCm;
    public final String meretFelirat;

    public FalElemMeret(String pozicioOldal, double pozicioPeremCm, double magassagPadloCm,
            double pozicioBalCm, String meretFelirat) {
        this.pozicioOldal = pozicioOldal;
        this.pozicioPeremCm = pozicioPeremCm;
        this.magassagPadloCm = magassagPadloCm;
        this.pozicioBalCm = pozicioBalCm;
        this.meretFelirat = meretFelirat == null ? "" : meretFelirat;
    }
}
