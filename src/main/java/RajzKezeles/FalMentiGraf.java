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

    static final int SNAP = 8;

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
            Csúcs a = csucs(snap(el.x1), snap(el.y1));
            Csúcs b = csucs(snap(el.x2), snap(el.y2));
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
        Csúcs sa1 = csucs(snap(a.x1), snap(a.y1));
        Csúcs sa2 = csucs(snap(a.x2), snap(a.y2));
        Csúcs sb1 = csucs(snap(b.x1), snap(b.y1));
        Csúcs sb2 = csucs(snap(b.x2), snap(b.y2));
        double dA1 = alongA;
        double dA2 = a.hosszCm - alongA;
        double dB1 = alongB;
        double dB2 = b.hosszCm - alongB;

        record Cel(Csúcs start, Csúcs veg, double extra) {}
        Cel[] parok = {
            new Cel(sa1, sb1, dA1 + dB1),
            new Cel(sa1, sb2, dA1 + dB2),
            new Cel(sa2, sb1, dA2 + dB1),
            new Cel(sa2, sb2, dA2 + dB2)
        };
        double best = Double.POSITIVE_INFINITY;
        List<Csúcs> bestUt = null;
        for (Cel c : parok) {
            List<Csúcs> u = dijkstra(c.start, c.veg);
            if (u == null) {
                continue;
            }
            double cm = utHosszCm(u) + c.extra;
            if (cm < best) {
                best = cm;
                bestUt = u;
            }
        }
        List<int[]> ki = new ArrayList<>();
        ki.add(pa);
        if (bestUt != null) {
            for (Csúcs c : bestUt) {
                ki.add(new int[] {c.x, c.y});
            }
        }
        ki.add(pb);
        return ki;
    }

    private double utHosszCm(List<Csúcs> u) {
        double o = 0;
        for (int i = 1; i < u.size(); i++) {
            Csúcs p = u.get(i - 1);
            Csúcs q = u.get(i);
            o += RajzCmSzamitas.logicalHosszCm(p.x, p.y, q.x, q.y, oszto, marany);
        }
        return o;
    }

    private List<Csúcs> dijkstra(Csúcs start, Csúcs veg) {
        Map<Csúcs, Double> dist = new HashMap<>();
        Map<Csúcs, Csúcs> prev = new HashMap<>();
        java.util.PriorityQueue<Csúcs> pq = new java.util.PriorityQueue<>(
                Comparator.comparingDouble(c -> dist.getOrDefault(c, Double.POSITIVE_INFINITY)));
        dist.put(start, 0.0);
        pq.add(start);
        java.util.Set<Csúcs> kesz = new java.util.HashSet<>();
        while (!pq.isEmpty()) {
            Csúcs u = pq.poll();
            if (!kesz.add(u)) {
                continue;
            }
            if (u == veg) {
                break;
            }
            for (Csúcs v : u.szomszed) {
                double w = RajzCmSzamitas.logicalHosszCm(u.x, u.y, v.x, v.y, oszto, marany);
                double nd = dist.get(u) + w;
                if (nd < dist.getOrDefault(v, Double.POSITIVE_INFINITY)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }
        if (!dist.containsKey(veg)) {
            return null;
        }
        List<Csúcs> ut = new ArrayList<>();
        for (Csúcs c = veg; c != null; c = prev.get(c)) {
            ut.add(0, c);
            if (c == start) {
                break;
            }
        }
        return ut;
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
