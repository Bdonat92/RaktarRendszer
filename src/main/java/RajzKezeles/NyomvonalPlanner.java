package RajzKezeles;

import java.awt.Color;
import java.util.List;

/**
 * Falnézeti U-drop + alaprajzi szakaszok a fal mellett (nem a falvonalon).
 */
public final class NyomvonalPlanner {

    private static final int FAL_MELLETT_LOG = 16;

    private NyomvonalPlanner() {
    }

    public static void tervezGeometriat(NyomvonalTerv terv, TervRajz alapRajz, double marany) {
        terv.geometria.clear();
        if (terv.graf == null) {
            return;
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g.kihagy) {
                continue;
            }
            Color szin = g.szin();
            for (NyomvonalEl el : g.elek) {
                if (el.aIndex < 0 || el.bIndex < 0
                        || el.aIndex >= g.csomopontok.size() || el.bIndex >= g.csomopontok.size()) {
                    continue;
                }
                NyomvonalCsomopont a = g.csomopontok.get(el.aIndex);
                NyomvonalCsomopont b = g.csomopontok.get(el.bIndex);
                String felirat = el.cimke;
                String esz = el.eszkozSzoveg();
                if (!esz.isEmpty()) {
                    felirat = (felirat == null || felirat.isBlank() ? "" : felirat + " · ") + esz;
                }
                addElGeometria(terv, g, el, a, b, el.szerep, szin, marany, felirat);
            }
        }
    }

    private static void addElGeometria(NyomvonalTerv terv, NyomvonalCsoport g, NyomvonalEl el,
            NyomvonalCsomopont a, NyomvonalCsomopont b, NyomvonalElSzerep szerep, Color szin,
            double marany, String felirat) {
        double mag = KabelSzabalyMotor.VEZETESI_MAGASSAG_CM;
        if (a.falElemId == b.falElemId) {
            FalMentiGraf.FalEl fal = terv.graf.falById(a.falElemId);
            if (fal == null) {
                return;
            }
            addFalNezetU(terv, g, el, fal, a, b, mag, marany, szerep, szin);
            int[] pa = fal.pontAlongLog(a.alongCm);
            int[] pb = fal.pontAlongLog(b.alongCm);
            addAlaprajzSzakasz(terv, g, el, a.falElemId, pa[0], pa[1], pb[0], pb[1], szerep, szin, felirat);
            return;
        }
        FalMentiGraf.FalEl fa = terv.graf.falById(a.falElemId);
        FalMentiGraf.FalEl fb = terv.graf.falById(b.falElemId);
        if (fa != null) {
            addFalNezetDrop(terv, g, el, fa, a, mag, marany, NyomvonalElSzerep.FAL_DROP, szin);
        }
        if (fb != null) {
            addFalNezetDrop(terv, g, el, fb, b, mag, marany, NyomvonalElSzerep.FAL_DROP, szin);
        }
        List<int[]> ut = terv.graf.utLog(a.falElemId, a.alongCm, b.falElemId, b.alongCm);
        for (int i = 1; i < ut.size(); i++) {
            int[] p = ut.get(i - 1);
            int[] q = ut.get(i);
            String lab = i == 1 ? felirat : "";
            addAlaprajzSzakasz(terv, g, el, 0, p[0], p[1], q[0], q[1], szerep, szin, lab);
        }
    }

    private static void addAlaprajzSzakasz(NyomvonalTerv terv, NyomvonalCsoport g, NyomvonalEl el,
            int falElemId, int x1, int y1, int x2, int y2, NyomvonalElSzerep szerep, Color szin, String felirat) {
        int[] p = falMellett(x1, y1, g, terv);
        int[] q = falMellett(x2, y2, g, terv);
        terv.geometria.add(new NyomvonalSzakasz(false, falElemId, p[0], p[1], q[0], q[1],
                0, szerep, szin, g, felirat, el));
    }

    /** A falvonal belseje felé, a helyiség közepe irányába. */
    private static int[] falMellett(int x, int y, NyomvonalCsoport g, NyomvonalTerv terv) {
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, g.helyisegId);
        if (h == null) {
            return new int[] {x, y};
        }
        int[] k = h.kozepLog();
        if (k == null) {
            return new int[] {x, y};
        }
        double dx = k[0] - x;
        double dy = k[1] - y;
        double len = Math.hypot(dx, dy);
        if (len < 1.0) {
            return new int[] {x, y};
        }
        return new int[] {
                (int) Math.round(x + dx / len * FAL_MELLETT_LOG),
                (int) Math.round(y + dy / len * FAL_MELLETT_LOG)
        };
    }

    private static void addFalNezetU(NyomvonalTerv terv, NyomvonalCsoport g, NyomvonalEl el, FalMentiGraf.FalEl fal,
            NyomvonalCsomopont a, NyomvonalCsomopont b, double mag, double marany,
            NyomvonalElSzerep szerep, Color szin) {
        int[] aPad = falNezetPont(a.alongCm, a.padloCm, marany);
        int[] aMag = falNezetPont(a.alongCm, mag, marany);
        int[] bMag = falNezetPont(b.alongCm, mag, marany);
        int[] bPad = falNezetPont(b.alongCm, b.padloCm, marany);
        terv.geometria.add(new NyomvonalSzakasz(true, fal.falElemId, aPad[0], aPad[1], aMag[0], aMag[1],
                mag, NyomvonalElSzerep.FAL_DROP, szin, g, "", el));
        terv.geometria.add(new NyomvonalSzakasz(true, fal.falElemId, aMag[0], aMag[1], bMag[0], bMag[1],
                mag, szerep, szin, g, "", el));
        terv.geometria.add(new NyomvonalSzakasz(true, fal.falElemId, bMag[0], bMag[1], bPad[0], bPad[1],
                mag, NyomvonalElSzerep.FAL_DROP, szin, g, "", el));
    }

    private static void addFalNezetDrop(NyomvonalTerv terv, NyomvonalCsoport g, NyomvonalEl el, FalMentiGraf.FalEl fal,
            NyomvonalCsomopont c, double mag, double marany, NyomvonalElSzerep szerep, Color szin) {
        int[] pad = falNezetPont(c.alongCm, c.padloCm, marany);
        int[] fel = falNezetPont(c.alongCm, mag, marany);
        terv.geometria.add(new NyomvonalSzakasz(true, fal.falElemId, pad[0], pad[1], fel[0], fel[1],
                mag, szerep, szin, g, "", el));
    }

    static int[] falNezetPont(double alongCm, double padloCm, double marany) {
        double m = marany > 0 ? marany : 1.0;
        int x = (int) Math.round(alongCm / m);
        int y = (int) Math.round(Math.max(0.0, padloCm) / m);
        return new int[] {x, y};
    }
}
