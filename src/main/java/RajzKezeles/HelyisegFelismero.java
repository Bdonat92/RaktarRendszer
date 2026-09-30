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

    public static int helyisegIdSzerelvenyhez(List<Helyiseg> helyisegek, FalMentiGraf graf,
            int falElemId, double alongCm, String oldal, int logX, int logY) {
        if (graf != null && falElemId > 0) {
            FalMentiGraf.FalEl fal = graf.falById(falElemId);
            if (fal != null) {
                int[] proba = graf.belsoProbaPont(fal, alongCm, oldal);
                Helyiseg belso = legkisebbTartalmazo(helyisegek, proba[0], proba[1]);
                if (belso != null) {
                    return belso.id;
                }
            }
        }
        Helyiseg pont = legkisebbTartalmazo(helyisegek, logX, logY);
        if (pont != null) {
            return pont.id;
        }
        for (Helyiseg h : helyisegek) {
            if (h.falElemIdk.contains(falElemId)) {
                return h.id;
            }
        }
        return helyisegek.isEmpty() ? 0 : helyisegek.get(0).id;
    }

    public static Helyiseg helyisegPontnal(List<Helyiseg> helyisegek, int logX, int logY) {
        return legkisebbTartalmazo(helyisegek, logX, logY);
    }

    private static Helyiseg legkisebbTartalmazo(List<Helyiseg> helyisegek, int logX, int logY) {
        Helyiseg legjobb = null;
        double minTer = Double.POSITIVE_INFINITY;
        for (Helyiseg h : helyisegek) {
            if (!h.tartalmazLog(logX, logY)) {
                continue;
            }
            double t = h.poligon == null ? Double.MAX_VALUE
                    : Math.abs(h.poligon.getBounds2D().getWidth() * h.poligon.getBounds2D().getHeight());
            if (t < minTer) {
                minTer = t;
                legjobb = h;
            }
        }
        return legjobb;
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
