package RajzKezeles;

import java.awt.Polygon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Falvonal-gráf: helyiség-ciklusok és fal-menti távolság / út.
 */
public final class FalMentiGraf {

    static final int SNAP = 16;
    static final int OSSZEVON_PX = 36;

    public static final class FalEl {
        public final RajzElem fal;
        public final int falElemId;
        public final int x1;
        public final int y1;
        public final int x2;
        public final int y2;
        public final double hosszCm;

        FalEl(RajzElem fal, double hosszCm) {
            this.fal = fal;
            this.falElemId = fal.getId();
            this.x1 = fal.EgyenesX1;
            this.y1 = fal.EgyenesY1;
            this.x2 = fal.EgyenesX2;
            this.y2 = fal.EgyenesY2;
            this.hosszCm = hosszCm > 0 ? hosszCm : 1.0;
        }

        public int[] pontAlongLog(double alongCm) {
            double t = Math.max(0.0, Math.min(1.0, alongCm / hosszCm));
            int x = (int) Math.round(x1 + t * (x2 - x1));
            int y = (int) Math.round(y1 + t * (y2 - y1));
            return new int[] {x, y};
        }
    }

    private static final class Csúcs {
        final int x;
        final int y;
        final List<Csúcs> szomszed = new ArrayList<>();
        final List<FalEl> falak = new ArrayList<>();

        Csúcs(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    public final List<FalEl> falak = new ArrayList<>();
    private final Map<Long, Csúcs> csucsok = new HashMap<>();
    private final double oszto;
    private final double marany;

    public FalMentiGraf(TervRajz rajz, double marany) {
        this.oszto = rajz != null && rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        this.marany = marany > 0 ? marany : 1.0;
        if (rajz == null) {
            return;
        }
        for (RajzElem e : rajz.Elemek) {
            if (!PlanWallRules.isFalVonal(e)) {
                continue;
            }
            double cm = RajzFalNezetService.wallLengthCm(e, this.marany, this.oszto);
            if (cm < 1.0) {
                continue;
            }
            FalEl el = new FalEl(e, cm);
            falak.add(el);
            Csúcs a = csucsKozelevo(el.x1, el.y1);
            Csúcs b = csucsKozelevo(el.x2, el.y2);
            if (a == b) {
                continue;
            }
            if (!a.szomszed.contains(b)) {
                a.szomszed.add(b);
                b.szomszed.add(a);
            }
            a.falak.add(el);
            b.falak.add(el);
        }
    }

    public double tavLegkozelebbiFalhoz(int logX, int logY) {
        FalEl f = nearestFal(logX, logY);
        if (f == null) {
            return Double.POSITIVE_INFINITY;
        }
        return tavPontSzakasztol(logX, logY, f.x1, f.y1, f.x2, f.y2);
    }

    public FalEl nearestFal(int logX, int logY) {
        FalEl best = null;
        double bestD = Double.POSITIVE_INFINITY;
        for (FalEl f : falak) {
            double d = tavPontSzakasztol(logX, logY, f.x1, f.y1, f.x2, f.y2);
            if (d < bestD) {
                bestD = d;
                best = f;
            }
        }
        return best;
    }

    public double alongCmAPonton(FalEl fal, int logX, int logY) {
        if (fal == null) {
            return 0;
        }
        double dx = fal.x2 - fal.x1;
        double dy = fal.y2 - fal.y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return 0;
        }
        double t = ((logX - fal.x1) * dx + (logY - fal.y1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        return t * fal.hosszCm;
    }

    public int[] belsoProbaPont(FalEl fal, double alongCm, String oldal) {
        int[] p = fal.pontAlongLog(alongCm);
        double[] n = PlanWallRules.wallNormal(fal.x1, fal.y1, fal.x2, fal.y2);
        double irany = FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(oldal == null ? "" : oldal) ? -1.0 : 1.0;
        return new int[] {
                (int) Math.round(p[0] + n[0] * 14 * irany),
                (int) Math.round(p[1] + n[1] * 14 * irany)
        };
    }

    public FalEl falById(int falElemId) {
        for (FalEl e : falak) {
            if (e.falElemId == falElemId) {
                return e;
            }
        }
        return null;
    }

    public List<Helyiseg> helyisegek() {
        List<Helyiseg> ki = new ArrayList<>();
        java.util.Set<String> hasznalt = new java.util.HashSet<>();
        List<int[][]> ciklusok = new ArrayList<>();
        for (Csúcs start : csucsok.values()) {
            for (Csúcs elso : start.szomszed) {
                String kulcs = dir(start, elso);
                if (hasznalt.contains(kulcs)) {
                    continue;
                }
                List<Csúcs> ciklus = bejarCiklus(start, elso, hasznalt);
                if (ciklus == null || ciklus.size() < 3) {
                    continue;
                }
                int[] xs = new int[ciklus.size()];
                int[] ys = new int[ciklus.size()];
                for (int i = 0; i < ciklus.size(); i++) {
                    xs[i] = ciklus.get(i).x;
                    ys[i] = ciklus.get(i).y;
                }
                ciklusok.add(new int[][] {xs, ys});
            }
        }
        int idx = 1;
        double maxTer = -1;
        int maxI = -1;
        List<Double> terek = new ArrayList<>();
        for (int[][] c : ciklusok) {
            double t = Math.abs(terulet(c[0], c[1]));
            terek.add(t);
            if (t > maxTer) {
                maxTer = t;
                maxI = terek.size() - 1;
            }
        }
        for (int i = 0; i < ciklusok.size(); i++) {
            if (i == maxI && ciklusok.size() > 1) {
                continue;
            }
            double t = terek.get(i);
            if (t < 400) {
                continue;
            }
            int[] xs = ciklusok.get(i)[0];
            int[] ys = ciklusok.get(i)[1];
            Polygon p = new Polygon(xs, ys, xs.length);
            List<Integer> falIdk = falakAPoligonban(p);
            ki.add(new Helyiseg(idx++, "Helyiség " + (ki.size() + 1), p, falIdk));
        }
        if (ki.isEmpty() && !falak.isEmpty()) {
            ki.add(new Helyiseg(1, "Helyiség 1", null, falak.stream().map(f -> f.falElemId).toList()));
        }
        return ki;
    }

    public double tavolsagCm(int falA, double alongA, int falB, double alongB) {
        if (falA == falB) {
            return Math.abs(alongA - alongB);
        }
        List<int[]> ut = utLog(falA, alongA, falB, alongB);
        if (ut == null || ut.size() < 2) {
            FalEl a = falById(falA);
            FalEl b = falById(falB);
            if (a == null || b == null) {
                return Double.POSITIVE_INFINITY;
            }
            int[] pa = a.pontAlongLog(alongA);
            int[] pb = b.pontAlongLog(alongB);
            return RajzCmSzamitas.logicalHosszCm(pa[0], pa[1], pb[0], pb[1], oszto, marany);
        }
        double ossz = 0;
        for (int i = 1; i < ut.size(); i++) {
            int[] p = ut.get(i - 1);
            int[] q = ut.get(i);
            ossz += RajzCmSzamitas.logicalHosszCm(p[0], p[1], q[0], q[1], oszto, marany);
        }
        return ossz;
    }

    public List<int[]> utLog(int falA, double alongA, int falB, double alongB) {
        FalEl a = falById(falA);
        FalEl b = falById(falB);
        if (a == null || b == null) {
            return List.of();
        }
        int[] pa = a.pontAlongLog(alongA);
        int[] pb = b.pontAlongLog(alongB);
        if (falA == falB) {
            return List.of(pa, pb);
        }
        List<int[]> falMenti = dijkstraSteiner(a, alongA, pa, b, alongB, pb, null);
        if (falMenti != null && falMenti.size() >= 2) {
            return falMenti;
        }
        return List.of();
    }

    /** Fal-menti út csak a megadott falakon (helyiségen belül, ne a ház körül). */
    public List<int[]> utLogSzobaban(int falA, double alongA, int falB, double alongB,
            java.util.Collection<Integer> csakFalIdk) {
        FalEl a = falById(falA);
        FalEl b = falById(falB);
        if (a == null || b == null) {
            return List.of();
        }
        int[] pa = a.pontAlongLog(alongA);
        int[] pb = b.pontAlongLog(alongB);
        if (falA == falB) {
            return List.of(pa, pb);
        }
        java.util.Set<Integer> set = csakFalIdk == null ? null : new java.util.HashSet<>(csakFalIdk);
        if (set != null) {
            set.add(falA);
            set.add(falB);
        }
        List<int[]> falMenti = dijkstraSteiner(a, alongA, pa, b, alongB, pb, set);
        return falMenti != null && falMenti.size() >= 2 ? falMenti : List.of(pa, pb);
    }

    /**
     * Fal-menti út: a szerelvény a saját falán a sarokig, onnan a falvonal-gráfon, soha nem szeli át a szobát.
     */
    private List<int[]> dijkstraSteiner(FalEl a, double alongA, int[] pa, FalEl b, double alongB, int[] pb,
            java.util.Set<Integer> csakFalIdk) {
        List<Csúcs> sarkok = new ArrayList<>(csucsok.values());
        int n = sarkok.size();
        int idxA = n;
        int idxB = n + 1;
        int ossz = n + 2;
        List<int[]>[] adj = new ArrayList[ossz];
        List<Double>[] wgh = new ArrayList[ossz];
        for (int i = 0; i < ossz; i++) {
            adj[i] = new ArrayList<>();
            wgh[i] = new ArrayList<>();
        }
        java.util.IdentityHashMap<Csúcs, Integer> idx = new java.util.IdentityHashMap<>();
        for (int i = 0; i < n; i++) {
            idx.put(sarkok.get(i), i);
        }
        for (Csúcs u : sarkok) {
            int ui = idx.get(u);
            for (Csúcs v : u.szomszed) {
                Integer vi = idx.get(v);
                if (vi == null) {
                    continue;
                }
                if (!falElEngedett(u, v, csakFalIdk)) {
                    continue;
                }
                double w = RajzCmSzamitas.logicalHosszCm(u.x, u.y, v.x, v.y, oszto, marany);
                adj[ui].add(new int[] {vi});
                wgh[ui].add(w);
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                Csúcs u = sarkok.get(i);
                Csúcs v = sarkok.get(j);
                double px = Math.hypot(u.x - v.x, u.y - v.y);
                if (px > 0 && px <= OSSZEVON_PX) {
                    if (!falElEngedett(u, v, csakFalIdk)) {
                        continue;
                    }
                    double w = RajzCmSzamitas.logicalHosszCm(u.x, u.y, v.x, v.y, oszto, marany);
                    adj[i].add(new int[] {j});
                    wgh[i].add(w);
                    adj[j].add(new int[] {i});
                    wgh[j].add(w);
                }
            }
        }
        Csúcs a1 = csucsKozelevo(a.x1, a.y1);
        Csúcs a2 = csucsKozelevo(a.x2, a.y2);
        Csúcs b1 = csucsKozelevo(b.x1, b.y1);
        Csúcs b2 = csucsKozelevo(b.x2, b.y2);
        kotes(adj, wgh, idxA, idx.get(a1), alongA);
        kotes(adj, wgh, idxA, idx.get(a2), Math.max(0, a.hosszCm - alongA));
        kotes(adj, wgh, idxB, idx.get(b1), alongB);
        kotes(adj, wgh, idxB, idx.get(b2), Math.max(0, b.hosszCm - alongB));

        double[] dist = new double[ossz];
        int[] prev = new int[ossz];
        java.util.Arrays.fill(dist, Double.POSITIVE_INFINITY);
        java.util.Arrays.fill(prev, -1);
        dist[idxA] = 0;
        record Q(int i, double d) {}
        java.util.PriorityQueue<Q> pq = new java.util.PriorityQueue<>(Comparator.comparingDouble(Q::d));
        pq.add(new Q(idxA, 0));
        boolean[] kesz = new boolean[ossz];
        while (!pq.isEmpty()) {
            Q cur = pq.poll();
            int u = cur.i;
            if (kesz[u]) {
                continue;
            }
            kesz[u] = true;
            if (u == idxB) {
                break;
            }
            for (int i = 0; i < adj[u].size(); i++) {
                int v = adj[u].get(i)[0];
                double nd = dist[u] + wgh[u].get(i);
                if (nd < dist[v]) {
                    dist[v] = nd;
                    prev[v] = u;
                    pq.add(new Q(v, nd));
                }
            }
        }
        if (dist[idxB] == Double.POSITIVE_INFINITY) {
            return null;
        }
        List<Integer> rev = new ArrayList<>();
        for (int c = idxB; c >= 0; c = prev[c]) {
            rev.add(c);
            if (c == idxA) {
                break;
            }
        }
        java.util.Collections.reverse(rev);
        List<int[]> ki = new ArrayList<>();
        for (int id : rev) {
            if (id == idxA) {
                ki.add(pa);
            } else if (id == idxB) {
                ki.add(pb);
            } else {
                Csúcs cs = sarkok.get(id);
                ki.add(new int[] {cs.x, cs.y});
            }
        }
        return ki;
    }

    private boolean falElEngedett(Csúcs u, Csúcs v, java.util.Set<Integer> csakFalIdk) {
        if (csakFalIdk == null) {
            return true;
        }
        for (FalEl f : u.falak) {
            if (v.falak.contains(f) && csakFalIdk.contains(f.falElemId)) {
                return true;
            }
        }
        boolean uOk = false;
        boolean vOk = false;
        for (FalEl f : u.falak) {
            if (csakFalIdk.contains(f.falElemId)) {
                uOk = true;
            }
        }
        for (FalEl f : v.falak) {
            if (csakFalIdk.contains(f.falElemId)) {
                vOk = true;
            }
        }
        return uOk && vOk;
    }

    private static void kotes(List<int[]>[] adj, List<Double>[] wgh, int a, Integer b, double w) {
        if (b == null) {
            return;
        }
        adj[a].add(new int[] {b});
        wgh[a].add(w);
        adj[b].add(new int[] {a});
        wgh[b].add(w);
    }

    private List<Csúcs> bejarCiklus(Csúcs start, Csúcs elso, java.util.Set<String> hasznalt) {
        List<Csúcs> ciklus = new ArrayList<>();
        Csúcs prev = start;
        Csúcs curr = elso;
        hasznalt.add(dir(start, elso));
        ciklus.add(start);
        int ved = 0;
        while (curr != start) {
            ciklus.add(curr);
            Csúcs next = kovetkezoBalra(curr, prev);
            if (next == null) {
                return null;
            }
            hasznalt.add(dir(curr, next));
            prev = curr;
            curr = next;
            if (++ved > 400) {
                return null;
            }
        }
        return ciklus;
    }

    private Csúcs kovetkezoBalra(Csúcs curr, Csúcs prev) {
        double incoming = Math.atan2(prev.y - curr.y, prev.x - curr.x);
        Csúcs best = null;
        double bestTurn = 99;
        for (Csúcs n : curr.szomszed) {
            double out = Math.atan2(n.y - curr.y, n.x - curr.x);
            double turn = out - incoming;
            while (turn <= 1e-9) {
                turn += Math.PI * 2;
            }
            while (turn > Math.PI * 2) {
                turn -= Math.PI * 2;
            }
            if (turn < bestTurn) {
                bestTurn = turn;
                best = n;
            }
        }
        return best;
    }

    private List<Integer> falakAPoligonban(Polygon p) {
        List<Integer> idk = new ArrayList<>();
        for (FalEl f : falak) {
            int mx = (f.x1 + f.x2) / 2;
            int my = (f.y1 + f.y2) / 2;
            if (p.contains(mx, my) || p.contains(f.x1, f.y1) || p.contains(f.x2, f.y2)) {
                idk.add(f.falElemId);
            }
        }
        return idk;
    }

    private static double terulet(int[] xs, int[] ys) {
        double s = 0;
        int n = xs.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            s += (double) xs[i] * ys[j] - (double) xs[j] * ys[i];
        }
        return s / 2.0;
    }

    private Csúcs csucsKozelevo(int x, int y) {
        Csúcs snapped = csucs(snap(x), snap(y));
        Csúcs best = snapped;
        double bestD = Math.hypot(snapped.x - x, snapped.y - y);
        for (Csúcs c : csucsok.values()) {
            double d = Math.hypot(c.x - x, c.y - y);
            if (d <= OSSZEVON_PX && d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    private static double tavPontSzakasztol(int px, int py, int x1, int y1, int x2, int y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return Math.hypot(px - x1, py - y1);
        }
        double t = ((px - x1) * dx + (py - y1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    private Csúcs csucs(int x, int y) {
        long k = kulcs(x, y);
        return csucsok.computeIfAbsent(k, ign -> new Csúcs(x, y));
    }

    private static int snap(int v) {
        return (int) Math.round(v / (double) SNAP) * SNAP;
    }

    private static long kulcs(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }

    private static String dir(Csúcs a, Csúcs b) {
        return a.x + "," + a.y + ">" + b.x + "," + b.y;
    }
}
