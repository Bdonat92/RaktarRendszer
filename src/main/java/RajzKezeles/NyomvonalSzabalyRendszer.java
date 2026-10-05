package RajzKezeles;

import java.util.ArrayList;
import java.util.List;

/**
 * Összerakható szabályrendszer: csoportok + katalógusból hozzáadott szabályok.
 */
public final class NyomvonalSzabalyRendszer {
    public final List<NyomvonalSzabalyCsoport> csoportok = new ArrayList<>();

    public static NyomvonalSzabalyRendszer alapertelmezett() {
        NyomvonalSzabalyRendszer r = new NyomvonalSzabalyRendszer();
        r.csoportok.add(new NyomvonalSzabalyCsoport("alap", "Alap", null, false));
        r.csoportok.add(new NyomvonalSzabalyCsoport("tap", "Táp (kötődoboz→elosztó)", null, true));
        r.csoportok.add(new NyomvonalSzabalyCsoport("vilagitas", "Világítás", SzerelvenyOsztaly.KAPCSOLÓ, false));
        r.csoportok.add(new NyomvonalSzabalyCsoport("dugalj", "Dugalj", SzerelvenyOsztaly.DUGALJ, false));
        return r;
    }

    public NyomvonalSzabalyCsoport byKulcs(String kulcs) {
        if (kulcs == null) {
            return csoportok.isEmpty() ? null : csoportok.get(0);
        }
        for (NyomvonalSzabalyCsoport g : csoportok) {
            if (kulcs.equals(g.kulcs)) {
                return g;
            }
        }
        return csoportok.isEmpty() ? null : csoportok.get(0);
    }

    public NyomvonalSzabalyCsoport valassz(NyomvonalCsoport g, NyomvonalEl el) {
        if (el != null && el.szerep == NyomvonalElSzerep.TAP) {
            for (NyomvonalSzabalyCsoport s : csoportok) {
                if (s.tap) {
                    return s;
                }
            }
        }
        if (g != null && g.szabalyCsoportKulcs != null) {
            return byKulcs(g.szabalyCsoportKulcs);
        }
        if (g != null) {
            for (NyomvonalSzabalyCsoport s : csoportok) {
                if (s.osztaly == g.osztaly) {
                    return s;
                }
            }
        }
        return byKulcs("alap");
    }

    public NyomvonalSzabalyCsoport ujCsoport(String nev) {
        String kulcs = "c" + System.currentTimeMillis();
        NyomvonalSzabalyCsoport g = new NyomvonalSzabalyCsoport(kulcs, nev, null, false);
        csoportok.add(g);
        return g;
    }
}
