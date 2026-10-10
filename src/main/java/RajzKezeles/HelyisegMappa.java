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

    static Polygon poligonFalakbol(List<RajzElem> falak) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        boolean van = false;
        if (falak != null) {
            for (RajzElem f : falak) {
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
}
