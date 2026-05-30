package RajzKezeles;

/**
 * Fa-struktúra gyerek: falnézet elem, ami {@code rajz_elem_kapcsolat} alapján ehhez a falhoz tartozik (nem önálló alaprajz elem).
 */
public final class FalKapcsolatFaBejegyzes {

    public final int falElemId;
    public final int falNezetElemId;
    public final int tipus;
    public final String nev;
    public final String meretFelirat;
    public final String pozicioOldal;

    public FalKapcsolatFaBejegyzes(int falElemId, int falNezetElemId, int tipus,
            String nev, String meretFelirat, String pozicioOldal) {
        this.falElemId = falElemId;
        this.falNezetElemId = falNezetElemId;
        this.tipus = tipus;
        this.nev = nev == null ? "" : nev;
        this.meretFelirat = meretFelirat == null ? "" : meretFelirat;
        this.pozicioOldal = pozicioOldal == null ? "" : pozicioOldal;
    }

    @Override
    public String toString() {
        String meret = meretFelirat.isEmpty() ? "" : " · " + meretFelirat;
        return "↳ " + nev + meret;
    }
}
