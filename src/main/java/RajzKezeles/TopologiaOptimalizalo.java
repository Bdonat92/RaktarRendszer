package RajzKezeles;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * MST daisy-chain vs. csillag a kötődobozhoz.
 */
public final class TopologiaOptimalizalo {

    private TopologiaOptimalizalo() {
    }

    public static void optimalizal(NyomvonalTerv terv) {
        FalMentiGraf graf = terv.graf;
        if (graf == null) {
            return;
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            g.elek.clear();
            if (g.hub != null) {
                g.csomopontok.removeIf(c -> c == g.hub);
            }
            if (g.kihagy || g.csomopontok.isEmpty()) {
                continue;
            }
            boolean lanc = g.osztaly == SzerelvenyOsztaly.DUGALJ && !g.neLancolj
                    && g.csomopontok.size() > 1;
            if (lanc) {
                epitMstLanc(g, graf);
            } else {
                epitCsillag(g, graf);
            }
        }
    }

    private static void epitMstLanc(NyomvonalCsoport g, FalMentiGraf graf) {
        int n = g.csomopontok.size();
        List<double[]> elek = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                NyomvonalCsomopont a = g.csomopontok.get(i);
                NyomvonalCsomopont b = g.csomopontok.get(j);
                double d = graf.tavolsagCm(a.falElemId, a.alongCm, b.falElemId, b.alongCm);
                if (d > KabelSzabalyMotor.MAX_EL_HOSSZ_CM) {
                    continue;
                }
                elek.add(new double[] {d, i, j});
            }
        }
        elek.sort(Comparator.comparingDouble(e -> e[0]));
        int[] parent = new int[n];
        Arrays.fill(parent, -1);
        int[] fok = new int[n];
        for (double[] e : elek) {
            int i = (int) e[1];
            int j = (int) e[2];
            if (find(parent, i) == find(parent, j)) {
                continue;
            }
            if (fok[i] >= 2 && fok[j] >= 2) {
                continue;
            }
            union(parent, i, j);
            fok[i]++;
            fok[j]++;
            g.elek.add(new NyomvonalEl(i, j, NyomvonalElSzerep.LANC, e[0]));
        }
        if (g.hub != null) {
            int best = 0;
            double bestD = Double.POSITIVE_INFINITY;
            for (int i = 0; i < n; i++) {
                NyomvonalCsomopont a = g.csomopontok.get(i);
                double d = graf.tavolsagCm(g.hub.falElemId, g.hub.alongCm, a.falElemId, a.alongCm);
                if (d < bestD) {
                    bestD = d;
                    best = i;
                }
            }
            g.csomopontok.add(g.hub);
            int hubIdx = g.csomopontok.size() - 1;
            g.elek.add(new NyomvonalEl(hubIdx, best, NyomvonalElSzerep.HUB_AG, bestD));
        }
        korlatozLancHossz(g, graf);
    }

    private static void korlatozLancHossz(NyomvonalCsoport g, FalMentiGraf graf) {
        int fogyasztok = 0;
        for (NyomvonalCsomopont c : g.csomopontok) {
            if (c.osztaly == SzerelvenyOsztaly.DUGALJ) {
                fogyasztok++;
            }
        }
        if (fogyasztok <= KabelSzabalyMotor.MAX_LANC_DUGALJ || g.hub == null) {
            return;
        }
        int hubIdx = g.csomopontok.size() - 1;
        List<NyomvonalEl> marad = new ArrayList<>();
        int lancDb = 0;
        for (NyomvonalEl e : g.elek) {
            if (e.szerep == NyomvonalElSzerep.HUB_AG) {
                marad.add(e);
                continue;
            }
            if (lancDb + 1 < KabelSzabalyMotor.MAX_LANC_DUGALJ) {
                marad.add(e);
                lancDb++;
            } else {
                int leaf = e.aIndex == hubIdx ? e.bIndex : e.aIndex;
                NyomvonalCsomopont a = g.csomopontok.get(leaf);
                double d = graf.tavolsagCm(g.hub.falElemId, g.hub.alongCm, a.falElemId, a.alongCm);
                marad.add(new NyomvonalEl(hubIdx, leaf, NyomvonalElSzerep.HUB_AG, d));
            }
        }
        g.elek.clear();
        g.elek.addAll(marad);
    }

    private static void epitCsillag(NyomvonalCsoport g, FalMentiGraf graf) {
        if (g.hub != null) {
            g.csomopontok.add(g.hub);
            int hubIdx = g.csomopontok.size() - 1;
            for (int i = 0; i < hubIdx; i++) {
                NyomvonalCsomopont a = g.csomopontok.get(i);
                double d = graf.tavolsagCm(g.hub.falElemId, g.hub.alongCm, a.falElemId, a.alongCm);
                g.elek.add(new NyomvonalEl(hubIdx, i, NyomvonalElSzerep.HUB_AG, d));
            }
            return;
        }
        if (g.csomopontok.size() < 2) {
            return;
        }
        NyomvonalCsomopont kapcs = null;
        int ki = -1;
        for (int i = 0; i < g.csomopontok.size(); i++) {
            if (g.csomopontok.get(i).osztaly == SzerelvenyOsztaly.KAPCSOLÓ) {
                kapcs = g.csomopontok.get(i);
                ki = i;
                break;
            }
        }
        int gyoker = ki >= 0 ? ki : 0;
        for (int i = 0; i < g.csomopontok.size(); i++) {
            if (i == gyoker) {
                continue;
            }
            NyomvonalCsomopont a = g.csomopontok.get(gyoker);
            NyomvonalCsomopont b = g.csomopontok.get(i);
            double d = graf.tavolsagCm(a.falElemId, a.alongCm, b.falElemId, b.alongCm);
            NyomvonalElSzerep sz = (kapcs != null && b.osztaly == SzerelvenyOsztaly.LÁMPA)
                    ? NyomvonalElSzerep.LANC
                    : NyomvonalElSzerep.HUB_AG;
            g.elek.add(new NyomvonalEl(gyoker, i, sz, d));
        }
    }

    private static int find(int[] p, int i) {
        if (p[i] < 0) {
            return i;
        }
        p[i] = find(p, p[i]);
        return p[i];
    }

    private static void union(int[] p, int a, int b) {
        int ra = find(p, a);
        int rb = find(p, b);
        if (ra != rb) {
            p[ra] = rb;
        }
    }
}
