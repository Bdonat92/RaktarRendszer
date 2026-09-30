package RajzKezeles;

import java.util.List;

/**
 * Zárt fali-szerelés poligonok + szerelvény hozzárendelés.
 */
public final class HelyisegFelismero {

    private HelyisegFelismero() {
    }

    public static List<Helyiseg> felismer(TervRajz rajz, double marany) {
        FalMentiGraf graf = new FalMentiGraf(rajz, marany);
        return graf.helyisegek();
    }

    public static int helyisegIdSzerelvenyhez(List<Helyiseg> helyisegek, int logX, int logY, int falElemId) {
        Helyiseg legjobb = null;
        double minTer = Double.POSITIVE_INFINITY;
        for (Helyiseg h : helyisegek) {
            if (h.tartalmazLog(logX, logY)) {
                double t = h.poligon == null ? Double.MAX_VALUE
                        : Math.abs(h.poligon.getBounds2D().getWidth() * h.poligon.getBounds2D().getHeight());
                if (t < minTer) {
                    minTer = t;
                    legjobb = h;
                }
            }
        }
        if (legjobb != null) {
            return legjobb.id;
        }
        for (Helyiseg h : helyisegek) {
            if (h.falElemIdk.contains(falElemId)) {
                return h.id;
            }
        }
        return helyisegek.isEmpty() ? 0 : helyisegek.get(0).id;
    }

    public static Helyiseg byId(List<Helyiseg> helyisegek, int id) {
        for (Helyiseg h : helyisegek) {
            if (h.id == id) {
                return h;
            }
        }
        return null;
    }
}
