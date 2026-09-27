package RajzKezeles;

/**
 * Szerkezeti segédvonal (tipus 30, ertek=segedvonal) – nem háttérréteg (tipus 30 háttér mappa).
 */
public final class RajzSegedvonal {

    public static final String ERTEK = "segedvonal";
    public static final int TIPUS = 30;

    private RajzSegedvonal() {
    }

    public static boolean isSegedvonal(RajzElem e) {
        if (e == null || e.Tipus != TIPUS) {
            return false;
        }
        String v = e.Tipus_nev;
        return v != null && ERTEK.equalsIgnoreCase(v.trim());
    }

    public static boolean isHatterRajzElem(RajzElem e) {
        if (e == null || isSegedvonal(e) || RajzMeretvonal.isMeretvonal(e)) {
            return false;
        }
        int t = e.Tipus;
        return t >= TervRajz.TIPUS_HATTER_VONAL && t <= TervRajz.TIPUS_HATTER_SZOVEG;
    }

    /** Legközelebbi pont a segédvonalakon (logikai koordináta). */
    public static double[] snapToGuide(TervRajz rajz, double lx, double ly, double snapDistLog) {
        if (rajz == null || snapDistLog <= 0) {
            return null;
        }
        double bestDist = snapDistLog;
        double bestX = 0;
        double bestY = 0;
        boolean found = false;
        for (RajzElem g : rajz.Elemek) {
            if (!isSegedvonal(g) || !g.Megjelenit) {
                continue;
            }
            double x1 = g.EgyenesX1;
            double y1 = g.EgyenesY1;
            double x2 = g.EgyenesX2;
            double y2 = g.EgyenesY2;
            double dx = x2 - x1;
            double dy = y2 - y1;
            double lenSq = dx * dx + dy * dy;
            if (lenSq < 1e-6) {
                continue;
            }
            double t = ((lx - x1) * dx + (ly - y1) * dy) / lenSq;
            t = Math.max(0, Math.min(1, t));
            double qx = x1 + t * dx;
            double qy = y1 + t * dy;
            double d = Math.hypot(lx - qx, ly - qy);
            if (d <= snapDistLog && (!found || d < bestDist)) {
                bestDist = d;
                bestX = qx;
                bestY = qy;
                found = true;
            }
        }
        return found ? new double[] {bestX, bestY} : null;
    }
}
