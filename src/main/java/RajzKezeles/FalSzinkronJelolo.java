package RajzKezeles;

/**
 * Falnézetből származó jelölés az alaprajzon (nem perzisztált, {@code rajz_elem_kapcsolat} alapján).
 */
public final class FalSzinkronJelolo {

    public final int falElemId;
    public final int falNezetElemId;
    public final int screenX;
    public final int screenY;
    public final String cimke;
    public final String meretFelirat;
    public final String pozicioOldal;
    public final double pozicioPeremCm;
    public final double magassagPadloCm;
    /** Falnézet elem tipus (4 = ikon). */
    public final int falNezetTipus;
    /** Ikon fájl / ertek (tipus 4). */
    public final String iconRef;
    /** Alaprajzi jelölő merőleges eltartása px-ben (+ = BAL, - = JOBB). */
    public final double alaprajzMerolegesOffsetPx;
    /** Alaprajzi jelölő kézi méret felülírás px-ben (<=0: automatikus). */
    public final int alaprajzJeloloMeretPx;
    /** A kapcsolt falnézeti elem láthatósága (rajzelem.megjelenit). */
    public boolean megjelenit = true;

    public FalSzinkronJelolo(int falElemId, int falNezetElemId, int screenX, int screenY, String cimke,
            String meretFelirat, String pozicioOldal, double pozicioPeremCm, double magassagPadloCm) {
        this(falElemId, falNezetElemId, screenX, screenY, cimke, meretFelirat, pozicioOldal, pozicioPeremCm,
                magassagPadloCm, 0, "", 18.0, 0);
    }

    public FalSzinkronJelolo(int falElemId, int falNezetElemId, int screenX, int screenY, String cimke,
            String meretFelirat, String pozicioOldal, double pozicioPeremCm, double magassagPadloCm,
            int falNezetTipus, String iconRef, double alaprajzMerolegesOffsetPx, int alaprajzJeloloMeretPx) {
        this.falElemId = falElemId;
        this.falNezetElemId = falNezetElemId;
        this.screenX = screenX;
        this.screenY = screenY;
        this.cimke = cimke == null ? "" : cimke;
        this.meretFelirat = meretFelirat == null ? "" : meretFelirat;
        this.pozicioOldal = pozicioOldal == null ? "" : pozicioOldal;
        this.pozicioPeremCm = pozicioPeremCm;
        this.magassagPadloCm = magassagPadloCm;
        this.falNezetTipus = falNezetTipus;
        this.iconRef = iconRef == null ? "" : iconRef;
        this.alaprajzMerolegesOffsetPx = alaprajzMerolegesOffsetPx;
        this.alaprajzJeloloMeretPx = alaprajzJeloloMeretPx;
    }
}
