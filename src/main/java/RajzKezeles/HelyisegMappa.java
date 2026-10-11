package RajzKezeles;

import java.awt.Polygon;
import java.util.ArrayList;
import java.util.List;
import javax.swing.tree.DefaultMutableTreeNode;

/**
 * Helyiség-mappa: {@code tipus=0}, {@code ertek=helyiseg}. Minden szoba saját falakat kap.
 */
public final class HelyisegMappa {

    public static final String ERTEK = "helyiseg";
    public static final String HAZTARTASI_NEV = "Háztartási helyiség";

    private HelyisegMappa() {
    }

    public static boolean mappaE(RajzElem e) {
        if (e == null || e.Tipus != 0) {
            return false;
        }
        return ERTEK.equalsIgnoreCase(e.Tipus_nev)
                || ERTEK.equalsIgnoreCase(ertek(e));
    }

    public static String ertek(RajzElem e) {
        if (e == null) {
            return "";
        }
        return e.Tipus_nev == null ? "" : e.Tipus_nev;
    }

    public static int helyisegMappaDb(TervRajz rajz) {
        int n = 0;
        if (rajz == null) {
            return 0;
        }
        for (RajzElem e : rajz.Elemek) {
            if (mappaE(e)) {
                n++;
            }
        }
        return n;
    }

    public static boolean elsoHelyisegLesz(TervRajz rajz) {
        return helyisegMappaDb(rajz) == 0;
    }

    public static boolean vanHelyisegMappa(TervRajz rajz) {
        if (rajz == null) {
            return false;
        }
        for (RajzElem e : rajz.Elemek) {
            if (mappaE(e)) {
                return true;
            }
        }
        return false;
    }

    public static RajzElem keres(TervRajz rajz, int id) {
        if (rajz == null || id <= 0) {
            return null;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.getId() == id) {
                return e;
            }
        }
        return null;
    }

    public static int helyisegIdElemhez(TervRajz rajz, RajzElem elem) {
        if (elem == null) {
            return 0;
        }
        if (mappaE(elem)) {
            return elem.getId();
        }
        int mappa = elem.mappa;
        int vedett = 0;
        while (mappa > 0 && vedett++ < 32) {
            RajzElem p = keres(rajz, mappa);
            if (p == null) {
                return 0;
            }
            if (mappaE(p)) {
                return p.getId();
            }
            mappa = p.mappa;
        }
        return 0;
    }

    public static int helyisegIdFalhoz(TervRajz rajz, int falElemId) {
        return helyisegIdElemhez(rajz, keres(rajz, falElemId));
    }

    /**
     * Fa kijelölés vagy az aktív helyiség-mappa.
     * Falnézeten mindig 0: az alaprajzi helyiség-mappa id ott árva lenne, és
     * {@code RajzElemekGyors} nem töltené be az alá mentett elemeket.
     */
    public static int celMappaId(Tervezo alap) {
        if (alap == null) {
            return 0;
        }
        if (alap.isFalNezetMod()) {
            return 0;
        }
        TervRajz rajz = alap.TervRajzLabel instanceof TervRajz t ? t : null;
        RajzElem sel = kijeloltElem(alap);
        int hid = helyisegIdElemhez(rajz, sel);
        if (hid > 0) {
            return hid;
        }
        return Math.max(0, alap.aktivHelyisegMappaId);
    }

    public static RajzElem kijeloltElem(Tervezo alap) {
        if (alap == null || alap.Tabla == null || alap.Tabla.fa == null || alap.Tabla.fa.tree == null) {
            return null;
        }
        Object node = alap.Tabla.fa.tree.getLastSelectedPathComponent();
        if (node instanceof DefaultMutableTreeNode n && n.getUserObject() instanceof RajzElem e) {
            return e;
        }
        return null;
    }

    public static List<RajzElem> falak(TervRajz rajz, int mappaId) {
        List<RajzElem> ki = new ArrayList<>();
        if (rajz == null || mappaId <= 0) {
            return ki;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.mappa == mappaId && PlanWallRules.isFalVonal(e)) {
                ki.add(e);
            }
        }
        return ki;
    }

    public static List<Helyiseg> helyisegek(TervRajz rajz) {
        List<Helyiseg> ki = new ArrayList<>();
        if (rajz == null) {
            return ki;
        }
        for (RajzElem e : rajz.Elemek) {
            if (!mappaE(e) || e.getId() <= 0) {
                continue;
            }
            List<RajzElem> falak = falak(rajz, e.getId());
            List<Integer> falIdk = new ArrayList<>();
            Polygon p = poligonFalakbol(falak);
            for (RajzElem f : falak) {
                falIdk.add(f.getId());
            }
            ki.add(new Helyiseg(e.getId(), e.nev, p, falIdk));
        }
        return ki;
    }

    /**
     * Helyiség kontúr a falakból: balra-forduló ciklus (nem tengelypárhuzamos AABB),
     * hogy L-alakú / többtéglalapos szobánál se lógjon túl a kék jelölés.
     */
    static Polygon poligonFalakbol(List<RajzElem> falak) {
        Polygon ciklus = poligonFalCiklusbol(falak);
        if (ciklus != null && ciklus.npoints >= 3) {
            return ciklus;
        }
        return aabbPoligon(falak);
    }

    private static Polygon aabbPoligon(List<RajzElem> falak) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        boolean van = false;
        if (falak != null) {
            for (RajzElem f : falak) {
                if (f == null) {
                    continue;
                }
                minX = Math.min(minX, Math.min(f.EgyenesX1, f.EgyenesX2));
                maxX = Math.max(maxX, Math.max(f.EgyenesX1, f.EgyenesX2));
                minY = Math.min(minY, Math.min(f.EgyenesY1, f.EgyenesY2));
                maxY = Math.max(maxY, Math.max(f.EgyenesY1, f.EgyenesY2));
                van = true;
            }
        }
        Polygon p = new Polygon();
        if (!van) {
            p.addPoint(0, 0);
            return p;
        }
        p.addPoint(minX, minY);
        p.addPoint(maxX, minY);
        p.addPoint(maxX, maxY);
        p.addPoint(minX, maxY);
        return p;
    }

    /** Falvégpont-gráf + balra forduló ciklus → zárt helyiség-poligon. */
    static Polygon poligonFalCiklusbol(List<RajzElem> falak) {
        if (falak == null || falak.isEmpty()) {
            return null;
        }
        final int SNAP = 16;
        java.util.Map<Long, int[]> csucsok = new java.util.LinkedHashMap<>();
        java.util.Map<Long, java.util.List<Long>> szomszed = new java.util.HashMap<>();
        for (RajzElem f : falak) {
            if (f == null || !PlanWallRules.isFalVonal(f)) {
                continue;
            }
            long a = snapKulcs(f.EgyenesX1, f.EgyenesY1, SNAP, csucsok);
            long b = snapKulcs(f.EgyenesX2, f.EgyenesY2, SNAP, csucsok);
            if (a == b) {
                continue;
            }
            szomszed.computeIfAbsent(a, k -> new java.util.ArrayList<>()).add(b);
            szomszed.computeIfAbsent(b, k -> new java.util.ArrayList<>()).add(a);
        }
        if (csucsok.size() < 3) {
            return null;
        }
        java.util.Set<String> hasznalt = new java.util.HashSet<>();
        Polygon best = null;
        double bestTer = -1;
        for (Long startId : csucsok.keySet()) {
            java.util.List<Long> neigh = szomszed.get(startId);
            if (neigh == null) {
                continue;
            }
            for (Long elsoId : neigh) {
                String kulcs = startId + ">" + elsoId;
                if (hasznalt.contains(kulcs)) {
                    continue;
                }
                java.util.List<Long> ciklus = bejarBalra(startId, elsoId, szomszed, csucsok, hasznalt);
                if (ciklus == null || ciklus.size() < 3) {
                    continue;
                }
                int[] xs = new int[ciklus.size()];
                int[] ys = new int[ciklus.size()];
                for (int i = 0; i < ciklus.size(); i++) {
                    int[] p = csucsok.get(ciklus.get(i));
                    xs[i] = p[0];
                    ys[i] = p[1];
                }
                double ter = Math.abs(poligonterulet(xs, ys));
                if (ter < 400) {
                    continue;
                }
                if (ter > bestTer) {
                    bestTer = ter;
                    best = new Polygon(xs, ys, xs.length);
                }
            }
        }
        return best;
    }

    private static long snapKulcs(int x, int y, int snap, java.util.Map<Long, int[]> csucsok) {
        int sx = Math.round(x / (float) snap) * snap;
        int sy = Math.round(y / (float) snap) * snap;
        long k = (((long) sx) << 32) ^ (sy & 0xffffffffL);
        for (var e : csucsok.entrySet()) {
            int[] p = e.getValue();
            if (Math.hypot(p[0] - x, p[1] - y) <= snap) {
                return e.getKey();
            }
        }
        csucsok.putIfAbsent(k, new int[] {sx, sy});
        return k;
    }

    private static java.util.List<Long> bejarBalra(Long start, Long elso,
            java.util.Map<Long, java.util.List<Long>> szomszed,
            java.util.Map<Long, int[]> csucsok,
            java.util.Set<String> hasznalt) {
        java.util.List<Long> ciklus = new java.util.ArrayList<>();
        Long prev = start;
        Long curr = elso;
        hasznalt.add(start + ">" + elso);
        ciklus.add(start);
        int ved = 0;
        while (!curr.equals(start)) {
            ciklus.add(curr);
            Long next = kovetkezoBalra(curr, prev, szomszed, csucsok);
            if (next == null) {
                return null;
            }
            hasznalt.add(curr + ">" + next);
            prev = curr;
            curr = next;
            if (++ved > 400) {
                return null;
            }
        }
        return ciklus;
    }

    private static Long kovetkezoBalra(Long curr, Long prev,
            java.util.Map<Long, java.util.List<Long>> szomszed,
            java.util.Map<Long, int[]> csucsok) {
        int[] c = csucsok.get(curr);
        int[] p = csucsok.get(prev);
        if (c == null || p == null) {
            return null;
        }
        double incoming = Math.atan2(p[1] - c[1], p[0] - c[0]);
        Long best = null;
        double bestTurn = 99;
        java.util.List<Long> neigh = szomszed.get(curr);
        if (neigh == null) {
            return null;
        }
        for (Long nId : neigh) {
            int[] n = csucsok.get(nId);
            if (n == null) {
                continue;
            }
            double out = Math.atan2(n[1] - c[1], n[0] - c[0]);
            double turn = out - incoming;
            while (turn <= 1e-9) {
                turn += Math.PI * 2;
            }
            while (turn > Math.PI * 2) {
                turn -= Math.PI * 2;
            }
            if (turn < bestTurn) {
                bestTurn = turn;
                best = nId;
            }
        }
        return best;
    }

    private static double poligonterulet(int[] xs, int[] ys) {
        double s = 0;
        int n = xs.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            s += (double) xs[i] * ys[j] - (double) xs[j] * ys[i];
        }
        return s / 2.0;
    }
}
