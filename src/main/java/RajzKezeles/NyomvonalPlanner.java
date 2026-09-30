package RajzKezeles;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Alaprajzi nyomvonal: derékszögű egyenes szakaszok. Csak ha a kábel a falra esne,
 * akkor kerül a fal mellé (párhuzamosan, beljebb).
 */
public final class NyomvonalPlanner {

    /** Ennél közelebb a falhoz = „falon generálódott”, mellé tesszük. */
    private static final double FAL_KOZEL_LOG = 10.0;
    /** Cél távolság a faltól, ha eltoljuk. */
    private static final double FAL_MELLETT_LOG = 14.0;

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
                Color elSzin = el.szerep == NyomvonalElSzerep.TAP ? new Color(44, 62, 80) : szin;
                addElGeometria(terv, g, el, a, b, el.szerep, elSzin, marany, felirat);
            }
        }
    }

    private static void addElGeometria(NyomvonalTerv terv, NyomvonalCsoport g, NyomvonalEl el,
            NyomvonalCsomopont a, NyomvonalCsomopont b, NyomvonalElSzerep szerep, Color szin,
            double marany, String felirat) {
        double mag = KabelSzabalyMotor.VEZETESI_MAGASSAG_CM;
        List<int[]> nyers = new ArrayList<>();
        if (a.falElemId == b.falElemId) {
            FalMentiGraf.FalEl fal = terv.graf.falById(a.falElemId);
            if (fal == null) {
                return;
            }
            addFalNezetU(terv, g, el, fal, a, b, mag, marany, szerep, szin);
            nyers.add(fal.pontAlongLog(a.alongCm));
            nyers.add(fal.pontAlongLog(b.alongCm));
        } else {
            FalMentiGraf.FalEl fa = terv.graf.falById(a.falElemId);
            FalMentiGraf.FalEl fb = terv.graf.falById(b.falElemId);
            if (fa != null) {
                addFalNezetDrop(terv, g, el, fa, a, mag, marany, NyomvonalElSzerep.FAL_DROP, szin);
            }
            if (fb != null) {
                addFalNezetDrop(terv, g, el, fb, b, mag, marany, NyomvonalElSzerep.FAL_DROP, szin);
            }
            List<int[]> ut = terv.graf.utLog(a.falElemId, a.alongCm, b.falElemId, b.alongCm);
            if (ut.size() < 2) {
                nyers.add(new int[] {a.logX, a.logY});
                nyers.add(new int[] {b.logX, b.logY});
            } else {
                nyers.addAll(ut);
            }
        }
        List<int[]> ortho = ortogonalizal(nyers);
        List<int[]> sima = falMelleCsakHaKozel(ortho, terv, g);
        List<int[]> vegso = ortogonalizal(sima);
        for (int i = 1; i < vegso.size(); i++) {
            int[] p = vegso.get(i - 1);
            int[] q = vegso.get(i);
            if (p[0] == q[0] && p[1] == q[1]) {
                continue;
            }
            String lab = i == 1 ? felirat : "";
            terv.geometria.add(new NyomvonalSzakasz(false, a.falElemId == b.falElemId ? a.falElemId : 0,
                    p[0], p[1], q[0], q[1], 0, szerep, szin, g, lab, el));
        }
    }

    /** Csak vízszintes / függőleges szakaszok (L-törés átló helyett). */
    private static List<int[]> ortogonalizal(List<int[]> pontok) {
        List<int[]> ki = new ArrayList<>();
        if (pontok == null || pontok.isEmpty()) {
            return ki;
        }
        ki.add(pontok.get(0).clone());
        for (int i = 1; i < pontok.size(); i++) {
            int[] p = ki.get(ki.size() - 1);
            int[] q = pontok.get(i);
            if (p[0] == q[0] && p[1] == q[1]) {
                continue;
            }
            if (p[0] == q[0] || p[1] == q[1]) {
                ki.add(q.clone());
                continue;
            }
            if (Math.abs(q[0] - p[0]) >= Math.abs(q[1] - p[1])) {
                ki.add(new int[] {q[0], p[1]});
            } else {
                ki.add(new int[] {p[0], q[1]});
            }
            ki.add(q.clone());
        }
        return ki;
    }

    /**
     * Ha a pont a falvonalra (vagy közvetlenül rá) esik, beljebb, a falra merőlegesen eltoljuk.
     * A szoba belsejében maradó szakaszt nem húzzuk a falhoz.
     */
    private static List<int[]> falMelleCsakHaKozel(List<int[]> pontok, NyomvonalTerv terv, NyomvonalCsoport g) {
        List<int[]> ki = new ArrayList<>();
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, g.helyisegId);
        for (int[] p : pontok) {
            ki.add(eltolHaFalKozeleben(p[0], p[1], terv.graf, h));
        }
        return ki;
    }

    private static int[] eltolHaFalKozeleben(int x, int y, FalMentiGraf graf, Helyiseg h) {
        if (graf == null) {
            return new int[] {x, y};
        }
        double d = graf.tavLegkozelebbiFalhoz(x, y);
        if (d >= FAL_KOZEL_LOG) {
            return new int[] {x, y};
        }
        FalMentiGraf.FalEl fal = graf.nearestFal(x, y);
        if (fal == null) {
            return new int[] {x, y};
        }
        double[] n = PlanWallRules.wallNormal(fal.x1, fal.y1, fal.x2, fal.y2);
        double nx = n[0];
        double ny = n[1];
        if (h != null) {
            int[] k = h.kozepLog();
            if (k != null && nx * (k[0] - x) + ny * (k[1] - y) < 0) {
                nx = -nx;
                ny = -ny;
            }
        }
        double kell = FAL_MELLETT_LOG - d;
        if (kell < 0.5) {
            return new int[] {x, y};
        }
        return new int[] {
                (int) Math.round(x + nx * kell),
                (int) Math.round(y + ny * kell)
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
