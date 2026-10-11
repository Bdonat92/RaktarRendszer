package RajzKezeles;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Alaprajzi nyomvonal: derékszögű szakaszok, helyiségek között a kevesebb faláttörés.
 * Csak ha egy pont a falvonalra esne, akkor kerül a fal mellé.
 */
public final class NyomvonalPlanner {

    /** Ennél közelebb a falhoz (cm) = mellé toljuk. */
    private static final double FAL_KOZEL_CM = 18.0;
    /** Cél távolság a faltól (cm). */
    private static final double FAL_MELLETT_CM = NyomvonalRoutingEngine.FAL_MELLETT_CM;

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
        FalMentiGraf.FalEl fa = terv.graf.falById(a.falElemId);
        FalMentiGraf.FalEl fb = terv.graf.falById(b.falElemId);
        if (a.falElemId > 0 && b.falElemId > 0 && a.falElemId == b.falElemId && fa != null) {
            addFalNezetU(terv, g, el, fa, a, b, mag, marany, szerep, szin);
        } else {
            if (fa != null) {
                addFalNezetDrop(terv, g, el, fa, a, mag, marany, NyomvonalElSzerep.FAL_DROP, szin);
            }
            if (fb != null) {
                addFalNezetDrop(terv, g, el, fb, b, mag, marany, NyomvonalElSzerep.FAL_DROP, szin);
            }
        }
        NyomvonalUtEredmeny ut = NyomvonalRoutingEngine.tervez(a, b, terv, g, el);
        el.utEredmeny = ut;
        if (ut != null && ut.allapot != NyomvonalKotesAllapot.INVALID) {
            el.allapot = el.kezi ? NyomvonalKotesAllapot.MANUAL : ut.allapot;
        }
        List<int[]> ortho = ut != null && ut.pontok.size() >= 2
                ? ut.pontok
                : utMinFalAttoressel(a, b, terv);
        // A routing már beljebb / derékszögű — csak enyhe fal-közeli tippelés a végpontokon,
        // ne hozzunk létre új zig-zagot a köztes töréseknél.
        List<int[]> sima = falMelleCsakVegpontokon(ortho, terv, g, marany);
        double oszto = terv.graf != null ? terv.graf.oszto : 1.0;
        double minJog = RajzCmSzamitas.cmToLogical(25, oszto, marany > 0 ? marany : 1.0);
        List<int[]> vegso = NyomvonalRoutingEngine.osszevonKisToréseket(
                ortogonalizal(sima), minJog < 10 ? 12 : minJog);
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

    /**
     * Először helyiségről helyiségre a kevesebb faláttörés, azon belül derékszögű L.
     */
    private static List<int[]> utMinFalAttoressel(NyomvonalCsomopont a, NyomvonalCsomopont b, NyomvonalTerv terv) {
        List<int[]> egyenesL = orthoMinAttores(a.logX, a.logY, b.logX, b.logY, terv.graf);
        List<int[]> szobakkal = helyisegenkent(a, b, terv);
        if (szobakkal == null || szobakkal.size() < 2) {
            return egyenesL;
        }
        int cL = falAttoresDb(egyenesL, terv.graf);
        int cS = falAttoresDb(szobakkal, terv.graf);
        if (cS < cL) {
            return szobakkal;
        }
        if (cS == cL && polylineHossz(szobakkal) < polylineHossz(egyenesL) * 1.15) {
            return szobakkal;
        }
        return egyenesL;
    }

    private static List<int[]> helyisegenkent(NyomvonalCsomopont a, NyomvonalCsomopont b, NyomvonalTerv terv) {
        Helyiseg ha = helyisegCsomoponthoz(a, terv);
        Helyiseg hb = helyisegCsomoponthoz(b, terv);
        if (ha == null || hb == null || ha.id == hb.id) {
            return null;
        }
        Map<Integer, List<int[]>> szomszed = helyisegSzomszedok(terv);
        List<Integer> szobak = bfsHelyiseg(ha.id, hb.id, szomszed);
        if (szobak == null || szobak.size() < 2) {
            return null;
        }
        List<int[]> utvonal = new ArrayList<>();
        utvonal.add(new int[] {a.logX, a.logY});
        for (int i = 1; i < szobak.size(); i++) {
            int fromId = szobak.get(i - 1);
            int toId = szobak.get(i);
            FalMentiGraf.FalEl fal = kozosFal(fromId, toId, szomszed, terv.graf);
            Helyiseg from = HelyisegFelismero.byId(terv.helyisegek, fromId);
            Helyiseg to = HelyisegFelismero.byId(terv.helyisegek, toId);
            if (fal == null || from == null || to == null) {
                continue;
            }
            int[][] ketto = attoresKetOldalt(fal, from, to);
            utvonal.add(ketto[0]);
            utvonal.add(ketto[1]);
        }
        utvonal.add(new int[] {b.logX, b.logY});
        List<int[]> ki = new ArrayList<>();
        for (int i = 1; i < utvonal.size(); i++) {
            int[] p = utvonal.get(i - 1);
            int[] q = utvonal.get(i);
            List<int[]> darab = orthoMinAttores(p[0], p[1], q[0], q[1], terv.graf);
            if (ki.isEmpty()) {
                ki.addAll(darab);
            } else {
                for (int k = 1; k < darab.size(); k++) {
                    ki.add(darab.get(k));
                }
            }
        }
        return ki.size() >= 2 ? ki : null;
    }

    private static Helyiseg helyisegCsomoponthoz(NyomvonalCsomopont c, NyomvonalTerv terv) {
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, c.helyisegId);
        if (h != null) {
            return h;
        }
        return HelyisegFelismero.helyisegPontnal(terv.helyisegek, c.logX, c.logY);
    }

    /** szobaId → lista [szomszedId, falElemId] */
    private static Map<Integer, List<int[]>> helyisegSzomszedok(NyomvonalTerv terv) {
        Map<Integer, List<int[]>> m = new HashMap<>();
        List<Helyiseg> hs = terv.helyisegek;
        for (int i = 0; i < hs.size(); i++) {
            Helyiseg a = hs.get(i);
            for (int j = i + 1; j < hs.size(); j++) {
                Helyiseg b = hs.get(j);
                int falId = 0;
                double best = Double.POSITIVE_INFINITY;
                for (int fid : a.falElemIdk) {
                    if (!b.falElemIdk.contains(fid)) {
                        continue;
                    }
                    FalMentiGraf.FalEl fal = terv.graf != null ? terv.graf.falById(fid) : null;
                    if (fal == null) {
                        continue;
                    }
                    int[] ka = a.kozepLog();
                    int[] kb = b.kozepLog();
                    int[] kp = new int[] {(fal.x1 + fal.x2) / 2, (fal.y1 + fal.y2) / 2};
                    double d = 0;
                    if (ka != null) {
                        d += Math.hypot(ka[0] - kp[0], ka[1] - kp[1]);
                    }
                    if (kb != null) {
                        d += Math.hypot(kb[0] - kp[0], kb[1] - kp[1]);
                    }
                    if (d < best) {
                        best = d;
                        falId = fid;
                    }
                }
                if (falId > 0) {
                    m.computeIfAbsent(a.id, k -> new ArrayList<>()).add(new int[] {b.id, falId});
                    m.computeIfAbsent(b.id, k -> new ArrayList<>()).add(new int[] {a.id, falId});
                }
            }
        }
        return m;
    }

    private static List<Integer> bfsHelyiseg(int start, int cel, Map<Integer, List<int[]>> szomszed) {
        Map<Integer, Integer> prev = new HashMap<>();
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        q.add(start);
        prev.put(start, start);
        while (!q.isEmpty()) {
            int u = q.poll();
            if (u == cel) {
                break;
            }
            List<int[]> ki = szomszed.get(u);
            if (ki == null) {
                continue;
            }
            for (int[] e : ki) {
                int v = e[0];
                if (!prev.containsKey(v)) {
                    prev.put(v, u);
                    q.add(v);
                }
            }
        }
        if (!prev.containsKey(cel)) {
            return null;
        }
        List<Integer> rev = new ArrayList<>();
        int c = cel;
        while (true) {
            rev.add(c);
            if (c == start) {
                break;
            }
            c = prev.get(c);
        }
        java.util.Collections.reverse(rev);
        return rev;
    }

    private static FalMentiGraf.FalEl kozosFal(int fromId, int toId, Map<Integer, List<int[]>> szomszed,
            FalMentiGraf graf) {
        List<int[]> ki = szomszed.get(fromId);
        if (ki == null || graf == null) {
            return null;
        }
        for (int[] e : ki) {
            if (e[0] == toId) {
                return graf.falById(e[1]);
            }
        }
        return null;
    }

    private static int[][] attoresKetOldalt(FalMentiGraf.FalEl fal, Helyiseg from, Helyiseg to) {
        int mx = (fal.x1 + fal.x2) / 2;
        int my = (fal.y1 + fal.y2) / 2;
        int[] kf = from.kozepLog();
        int[] kt = to.kozepLog();
        if (kf != null && kt != null) {
            int px = (kf[0] + kt[0]) / 2;
            int py = (kf[1] + kt[1]) / 2;
            int[] proj = projektFalra(fal, px, py);
            mx = proj[0];
            my = proj[1];
        }
        double[] n = PlanWallRules.wallNormal(fal.x1, fal.y1, fal.x2, fal.y2);
        double nx = n[0];
        double ny = n[1];
        if (kf != null && nx * (kf[0] - mx) + ny * (kf[1] - my) < 0) {
            nx = -nx;
            ny = -ny;
        }
        double off = 14.0;
        int[] pFrom = new int[] {
                (int) Math.round(mx + nx * off),
                (int) Math.round(my + ny * off)
        };
        int[] pTo = new int[] {
                (int) Math.round(mx - nx * off),
                (int) Math.round(my - ny * off)
        };
        return new int[][] {pFrom, pTo};
    }

    private static int[] projektFalra(FalMentiGraf.FalEl fal, int x, int y) {
        double dx = fal.x2 - fal.x1;
        double dy = fal.y2 - fal.y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1) {
            return new int[] {(fal.x1 + fal.x2) / 2, (fal.y1 + fal.y2) / 2};
        }
        double t = ((x - fal.x1) * dx + (y - fal.y1) * dy) / len2;
        t = Math.max(0.15, Math.min(0.85, t));
        return new int[] {(int) Math.round(fal.x1 + t * dx), (int) Math.round(fal.y1 + t * dy)};
    }

    private static double polylineHossz(List<int[]> p) {
        double s = 0;
        for (int i = 1; i < p.size(); i++) {
            s += Math.hypot(p.get(i)[0] - p.get(i - 1)[0], p.get(i)[1] - p.get(i - 1)[1]);
        }
        return s;
    }

    private static int falAttoresDb(List<int[]> pontok, FalMentiGraf graf) {
        if (graf == null || pontok == null || pontok.size() < 2) {
            return 0;
        }
        int db = 0;
        for (int i = 1; i < pontok.size(); i++) {
            int[] p = pontok.get(i - 1);
            int[] q = pontok.get(i);
            for (FalMentiGraf.FalEl f : graf.falak) {
                if (szakaszMetsziFalat(p[0], p[1], q[0], q[1], f)) {
                    db++;
                }
            }
        }
        return db;
    }

    private static boolean szakaszMetsziFalat(int x1, int y1, int x2, int y2, FalMentiGraf.FalEl f) {
        if (!szakaszokMetszik(x1, y1, x2, y2, f.x1, f.y1, f.x2, f.y2)) {
            return false;
        }
        int[] m = metszespont(x1, y1, x2, y2, f.x1, f.y1, f.x2, f.y2);
        if (m == null) {
            return true;
        }
        double d1 = Math.hypot(m[0] - x1, m[1] - y1);
        double d2 = Math.hypot(m[0] - x2, m[1] - y2);
        return d1 > 6 && d2 > 6;
    }

    private static boolean szakaszokMetszik(int ax, int ay, int bx, int by, int cx, int cy, int dx, int dy) {
        long d1 = irany(cx, cy, dx, dy, ax, ay);
        long d2 = irany(cx, cy, dx, dy, bx, by);
        long d3 = irany(ax, ay, bx, by, cx, cy);
        long d4 = irany(ax, ay, bx, by, dx, dy);
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0));
    }

    private static long irany(int ax, int ay, int bx, int by, int px, int py) {
        return (long) (px - ax) * (by - ay) - (long) (py - ay) * (bx - ax);
    }

    private static int[] metszespont(int x1, int y1, int x2, int y2, int x3, int y3, int x4, int y4) {
        double den = (double) (x1 - x2) * (y3 - y4) - (double) (y1 - y2) * (x3 - x4);
        if (Math.abs(den) < 1e-6) {
            return null;
        }
        double t = ((x1 - x3) * (y3 - y4) - (y1 - y3) * (x3 - x4)) / den;
        return new int[] {(int) Math.round(x1 + t * (x2 - x1)), (int) Math.round(y1 + t * (y2 - y1))};
    }

    /**
     * Derékszögű L; a két L közül a kevesebb faláttörésű.
     */
    private static List<int[]> orthoMinAttores(int x1, int y1, int x2, int y2, FalMentiGraf graf) {
        List<int[]> hv = new ArrayList<>();
        hv.add(new int[] {x1, y1});
        if (x1 != x2) {
            hv.add(new int[] {x2, y1});
        }
        if (y1 != y2) {
            hv.add(new int[] {x2, y2});
        }
        List<int[]> vh = new ArrayList<>();
        vh.add(new int[] {x1, y1});
        if (y1 != y2) {
            vh.add(new int[] {x1, y2});
        }
        if (x1 != x2) {
            vh.add(new int[] {x2, y2});
        }
        if (hv.size() < 2) {
            return List.of(new int[] {x1, y1}, new int[] {x2, y2});
        }
        int ch = falAttoresDb(hv, graf);
        int cv = falAttoresDb(vh, graf);
        if (ch < cv) {
            return hv;
        }
        if (cv < ch) {
            return vh;
        }
        return Math.abs(x2 - x1) >= Math.abs(y2 - y1) ? hv : vh;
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
    private static List<int[]> falMelleCsakVegpontokon(List<int[]> pontok, NyomvonalTerv terv,
            NyomvonalCsoport g, double marany) {
        List<int[]> ki = new ArrayList<>();
        if (pontok == null || pontok.isEmpty()) {
            return ki;
        }
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, g.helyisegId);
        double oszto = terv.graf != null ? terv.graf.oszto : 1.0;
        double m = marany > 0 ? marany : (terv.graf != null ? terv.graf.marany : 1.0);
        double kozelLog = RajzCmSzamitas.cmToLogical(FAL_KOZEL_CM, oszto, m);
        double mellettLog = RajzCmSzamitas.cmToLogical(FAL_MELLETT_CM, oszto, m);
        if (kozelLog < 6) {
            kozelLog = 10;
        }
        if (mellettLog < 8) {
            mellettLog = 14;
        }
        for (int i = 0; i < pontok.size(); i++) {
            int[] p = pontok.get(i);
            boolean vegpont = i == 0 || i == pontok.size() - 1;
            if (vegpont) {
                ki.add(eltolHaFalKozeleben(p[0], p[1], terv.graf, h, kozelLog, mellettLog));
            } else {
                ki.add(p.clone());
            }
        }
        return ki;
    }

    private static int[] eltolHaFalKozeleben(int x, int y, FalMentiGraf graf, Helyiseg h,
            double kozelLog, double mellettLog) {
        if (graf == null) {
            return new int[] {x, y};
        }
        double d = graf.tavLegkozelebbiFalhoz(x, y);
        if (d >= kozelLog) {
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
        double kell = mellettLog - d;
        if (kell < 0.5) {
            return new int[] {x, y};
        }
        int[] p = new int[] {
                (int) Math.round(x + nx * kell),
                (int) Math.round(y + ny * kell)
        };
        if (h != null && h.poligon != null && !h.poligon.contains(p[0], p[1])) {
            p = new int[] {
                    (int) Math.round(x - nx * kell),
                    (int) Math.round(y - ny * kell)
            };
        }
        return p;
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
