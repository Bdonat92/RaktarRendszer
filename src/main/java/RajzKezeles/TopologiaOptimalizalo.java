package RajzKezeles;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * MST daisy-chain vs. csillag a kötődobozhoz. Világítás: doboz–kapcsoló–lámpa, nem dugalj-lánc.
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
            if (g.kihagy) {
                continue;
            }
            if (g.keziTopologia) {
                continue;
            }
            List<NyomvonalEl> zarolt = new ArrayList<>();
            for (NyomvonalEl e : g.elek) {
                if (e.kezi || e.allapot == NyomvonalKotesAllapot.LOCKED
                        || e.allapot == NyomvonalKotesAllapot.MANUAL) {
                    zarolt.add(e);
                }
            }
            g.elek.clear();
            if (g.hub != null) {
                g.csomopontok.removeIf(c -> c == g.hub);
            }
            tisztitTapCsomopontok(g, terv);
            if (g.kihagy || g.csomopontok.isEmpty()) {
                g.elek.addAll(zarolt);
                continue;
            }
            boolean dugaljLanc = g.osztaly == SzerelvenyOsztaly.DUGALJ && !g.neLancolj
                    && g.csomopontok.size() > 1;
            if (dugaljLanc) {
                epitMstLanc(g, graf);
            } else if (g.osztaly == SzerelvenyOsztaly.KAPCSOLÓ) {
                epitVilagitas(g, graf);
            } else {
                epitCsillag(g, graf);
            }
            for (NyomvonalEl z : zarolt) {
                if (z.szerep == NyomvonalElSzerep.TAP) {
                    continue;
                }
                g.elek.removeIf(e -> e.aIndex == z.aIndex && e.bIndex == z.bIndex);
                g.elek.add(z);
            }
        }
        if (terv.engedelyezTap) {
            epitTapKotesek(terv);
        }
    }

    private static void tisztitTapCsomopontok(NyomvonalCsoport g, NyomvonalTerv terv) {
        g.csomopontok.removeIf(c -> {
            if (c == g.hub) {
                return false;
            }
            if (c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ) {
                return true;
            }
            for (NyomvonalCsoport m : terv.csoportok) {
                if (m != g && m.hub == c) {
                    return true;
                }
            }
            return false;
        });
    }

    static int biztositCsomopont(NyomvonalCsoport g, NyomvonalCsomopont c) {
        int i = g.csomopontok.indexOf(c);
        if (i >= 0) {
            return i;
        }
        g.csomopontok.add(c);
        return g.csomopontok.size() - 1;
    }

    static NyomvonalCsomopont resolveTapCel(NyomvonalCsoport g, NyomvonalTerv terv) {
        if (g == null || g.tapMod == NyomvonalTapMod.NINCS) {
            return null;
        }
        return switch (g.tapMod) {
            case ESZKOZ -> g.tapEszkoz;
            case CSOPORT -> {
                if (g.tapCsoportKulcs == null) {
                    yield null;
                }
                for (NyomvonalCsoport m : terv.csoportok) {
                    if (g.tapCsoportKulcs.equals(m.kulcs) && m != g) {
                        yield m.hub;
                    }
                }
                yield null;
            }
            case ELOSZTO -> legkozelebbiEloszto(g.hub != null ? g.hub : elsoCsomopont(g), terv);
            case NINCS -> null;
        };
    }

    private static NyomvonalCsomopont elsoCsomopont(NyomvonalCsoport g) {
        return g.csomopontok.isEmpty() ? null : g.csomopontok.get(0);
    }

    private static NyomvonalCsomopont legkozelebbiEloszto(NyomvonalCsomopont honnan, NyomvonalTerv terv) {
        NyomvonalCsomopont best = null;
        double bestD = Double.POSITIVE_INFINITY;
        for (NyomvonalCsomopont c : terv.osszesCsomopont) {
            if (c.osztaly != SzerelvenyOsztaly.ELÓSZTÓ) {
                continue;
            }
            double d;
            if (honnan == null) {
                d = 0;
            } else if (terv.graf != null) {
                d = terv.graf.tavolsagCm(honnan.falElemId, honnan.alongCm, c.falElemId, c.alongCm);
            } else {
                d = Math.hypot(honnan.logX - c.logX, honnan.logY - c.logY);
            }
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    private static void epitTapKotesek(NyomvonalTerv terv) {
        FalMentiGraf graf = terv.graf;
        for (NyomvonalCsoport g : terv.csoportok) {
            g.elek.removeIf(e -> e.szerep == NyomvonalElSzerep.TAP
                    && !e.kezi
                    && e.allapot != NyomvonalKotesAllapot.LOCKED
                    && e.allapot != NyomvonalKotesAllapot.MANUAL);
        }
        java.util.Set<String> kesz = new java.util.HashSet<>();
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g.kihagy || g.tapMod == NyomvonalTapMod.NINCS) {
                continue;
            }
            NyomvonalCsomopont from = g.hub;
            NyomvonalCsomopont to = resolveTapCel(g, terv);
            if (from == null || to == null || from == to) {
                continue;
            }
            String kulcs = from.falNezetElemId + ">" + to.falNezetElemId;
            if (vanZaroltTap(g, from, to) || !kesz.add(kulcs)) {
                continue;
            }
            int ia = biztositCsomopont(g, from);
            int ib = biztositCsomopont(g, to);
            double d = graf != null
                    ? graf.tavolsagCm(from.falElemId, from.alongCm, to.falElemId, to.alongCm)
                    : Math.hypot(from.logX - to.logX, from.logY - to.logY);
            Tervezo.TobbEszkozNyomvonalNode fa = g.tapKabelFa != null
                    ? g.tapKabelFa.masolat()
                    : (g.kabelFa != null ? g.kabelFa.masolat() : null);
            g.elek.add(new NyomvonalEl(ia, ib, NyomvonalElSzerep.TAP, d,
                    from.rovidNev() + " → " + to.rovidNev(), fa));
        }
    }

    private static boolean vanZaroltTap(NyomvonalCsoport g, NyomvonalCsomopont from, NyomvonalCsomopont to) {
        for (NyomvonalEl e : g.elek) {
            if (e.szerep != NyomvonalElSzerep.TAP) {
                continue;
            }
            if (!(e.kezi || e.allapot == NyomvonalKotesAllapot.LOCKED
                    || e.allapot == NyomvonalKotesAllapot.MANUAL)) {
                continue;
            }
            return true;
        }
        return false;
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
            addEl(g, i, j, NyomvonalElSzerep.LANC, graf);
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
            addEl(g, g.csomopontok.size() - 1, best, NyomvonalElSzerep.HUB_AG, graf);
        }
        korlatozLancHossz(g, graf);
    }

    private static void epitVilagitas(NyomvonalCsoport g, FalMentiGraf graf) {
        if (g.hub != null) {
            g.csomopontok.add(g.hub);
        }
        int n = g.csomopontok.size();
        List<Integer> kapcsolok = new ArrayList<>();
        List<Integer> lampak = new ArrayList<>();
        int hubIdx = -1;
        for (int i = 0; i < n; i++) {
            SzerelvenyOsztaly o = g.csomopontok.get(i).osztaly;
            if (o == SzerelvenyOsztaly.KÖTŐDOBOZ) {
                hubIdx = i;
            } else if (o == SzerelvenyOsztaly.LÁMPA) {
                lampak.add(i);
            } else {
                kapcsolok.add(i);
            }
        }
        if (hubIdx >= 0) {
            for (int k : kapcsolok) {
                addEl(g, hubIdx, k, NyomvonalElSzerep.HUB_AG, graf);
            }
            for (int l : lampak) {
                addEl(g, hubIdx, l, NyomvonalElSzerep.HUB_AG, graf);
            }
        } else {
            for (int l : lampak) {
                int bestK = kapcsolok.isEmpty() ? -1 : kapcsolok.get(0);
                double bestD = Double.POSITIVE_INFINITY;
                for (int k : kapcsolok) {
                    NyomvonalCsomopont a = g.csomopontok.get(k);
                    NyomvonalCsomopont b = g.csomopontok.get(l);
                    double d = graf.tavolsagCm(a.falElemId, a.alongCm, b.falElemId, b.alongCm);
                    if (d < bestD) {
                        bestD = d;
                        bestK = k;
                    }
                }
                if (bestK >= 0) {
                    addEl(g, bestK, l, NyomvonalElSzerep.LANC, graf);
                }
            }
        }
        if (g.elek.isEmpty() && n >= 2) {
            epitCsillag(g, graf);
        }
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
                addElTo(marad, g, hubIdx, leaf, NyomvonalElSzerep.HUB_AG, graf);
            }
        }
        g.elek.clear();
        g.elek.addAll(marad);
    }

    private static void epitCsillag(NyomvonalCsoport g, FalMentiGraf graf) {
        if (g.hub != null && !g.csomopontok.contains(g.hub)) {
            g.csomopontok.add(g.hub);
        }
        int hubIdx = g.hub == null ? -1 : g.csomopontok.indexOf(g.hub);
        if (hubIdx >= 0) {
            for (int i = 0; i < g.csomopontok.size(); i++) {
                if (i == hubIdx) {
                    continue;
                }
                addEl(g, hubIdx, i, NyomvonalElSzerep.HUB_AG, graf);
            }
        }
    }

    private static void addEl(NyomvonalCsoport g, int a, int b, NyomvonalElSzerep szerep, FalMentiGraf graf) {
        addElTo(g.elek, g, a, b, szerep, graf);
    }

    private static void addElTo(List<NyomvonalEl> lista, NyomvonalCsoport g, int a, int b,
            NyomvonalElSzerep szerep, FalMentiGraf graf) {
        NyomvonalCsomopont ca = g.csomopontok.get(a);
        NyomvonalCsomopont cb = g.csomopontok.get(b);
        double d = graf.tavolsagCm(ca.falElemId, ca.alongCm, cb.falElemId, cb.alongCm);
        Tervezo.TobbEszkozNyomvonalNode fa = g.kabelFa != null ? g.kabelFa.masolat() : null;
        lista.add(new NyomvonalEl(a, b, szerep, d, ca.rovidNev() + " → " + cb.rovidNev(), fa));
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
