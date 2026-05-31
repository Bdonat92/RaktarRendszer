package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sorolt villamos szerelvények (71 mm) csoportosítása virtuális mappában,
 * anyag-kalkulációhoz (szerelvénykeret darabszám).
 */
public final class SoroltCsoportService {

    public static final String ERTEK_PREFIX = "sorolt:";
    public static final double SOROLAS_TAV_CM = 7.1;
    private static final double SOROLAS_TOLERANCIA_ARANY = 0.45;

    private SoroltCsoportService() {
    }

    public static final class CsoportMeta {
        public final int meret;
        public final boolean vizszintes;

        public CsoportMeta(int meret, boolean vizszintes) {
            this.meret = Math.max(1, Math.min(5, meret));
            this.vizszintes = vizszintes;
        }
    }

    public static boolean isSoroltCsoportErtek(String ertek) {
        return ertek != null && ertek.startsWith(ERTEK_PREFIX);
    }

    public static boolean isSoroltCsoportElem(RajzElem e) {
        return e != null && e.Tipus == 0 && isSoroltCsoportErtek(e.Tipus_nev);
    }

    public static CsoportMeta parseCsoportMeta(String ertek) {
        if (!isSoroltCsoportErtek(ertek)) {
            return null;
        }
        String body = ertek.substring(ERTEK_PREFIX.length());
        String[] parts = body.split(";");
        int meret = 1;
        boolean vizszintes = true;
        if (parts.length >= 1 && !parts[0].isBlank()) {
            meret = Funkciok.SzovegSzamma(parts[0].trim());
        }
        if (parts.length >= 2 && !parts[1].isBlank()) {
            vizszintes = !"F".equalsIgnoreCase(parts[1].trim());
        }
        return new CsoportMeta(meret, vizszintes);
    }

    public static String formatCsoportErtek(CsoportMeta meta) {
        if (meta == null) {
            return ERTEK_PREFIX + "1;V";
        }
        return ERTEK_PREFIX + meta.meret + ";" + (meta.vizszintes ? "V" : "F");
    }

    /** Alaprajzi csoport-jelölő képpont-eltolás az {@code ertek} mező 3. részében ({@code dx,dy}). */
    public static int[] parseAlaprajzJeloloEltolas(String ertek) {
        if (!isSoroltCsoportErtek(ertek)) {
            return new int[] {0, 0};
        }
        String body = ertek.substring(ERTEK_PREFIX.length());
        String[] parts = body.split(";");
        if (parts.length < 3 || parts[2].isBlank()) {
            return new int[] {0, 0};
        }
        String[] xy = parts[2].trim().split(",");
        if (xy.length < 2) {
            return new int[] {0, 0};
        }
        return new int[] {Funkciok.SzovegSzamma(xy[0].trim()), Funkciok.SzovegSzamma(xy[1].trim())};
    }

    public static String formatCsoportErtekWithEltolas(CsoportMeta meta, int dx, int dy) {
        String alap = formatCsoportErtek(meta);
        if (dx == 0 && dy == 0) {
            return alap;
        }
        return alap + ";" + dx + "," + dy;
    }

    /** Sorolt csoport alaprajzi jelölő pozíció mentése (nem mozgatja a valós szerelvényeket). */
    public static void mentAlaprajzJeloloEltolas(Mysql mysql, int csoportElemId, int dx, int dy) {
        if (mysql == null || csoportElemId <= 0) {
            return;
        }
        String regi = mysql.Leker("rajzelem", "ertek", "WHERE id='" + csoportElemId + "'");
        if (!isSoroltCsoportErtek(regi)) {
            return;
        }
        CsoportMeta meta = parseCsoportMeta(regi);
        String uj = formatCsoportErtekWithEltolas(meta, dx, dy);
        mysql.AdatAtir("rajzelem", "ertek", uj, "WHERE id='" + csoportElemId + "'");
    }

    public static String csoportNev(CsoportMeta meta) {
        if (meta == null) {
            return "Sorolt szerelvény (1)";
        }
        return "Sorolt szerelvény (" + meta.meret + ")";
    }

    public static String keretEszkozNev(int meret) {
        int m = Math.max(1, Math.min(5, meret));
        return m + "-es szerelvénykeret";
    }

    /**
     * Sorolt lerakás vagy 71 mm-es illesztés után: újraszámolja az érintett csoportokat.
     */
    public static void syncAfterIkonValtozas(Tervezo t, RajzElem ikon) {
        if (t == null) {
            return;
        }
        if (ikon != null && (ikon.Tipus != 4 || ikon.getId() <= 0)) {
            return;
        }
        TervRajz rajz = (TervRajz) t.TervRajzLabel;
        Mysql mysql = t.FoAblak != null ? t.FoAblak.mysql : null;
        String rajzId = t.RajzId;
        if (rajz == null || mysql == null || rajzId == null || rajzId.isBlank()) {
            return;
        }
        double marany = t.isFalNezetMod() && t.getFalNezetKontext() != null
                ? Math.max(0.001, t.getFalNezetKontext().marany())
                : Math.max(0.001, t.marany);

        List<RajzElem> ikonok = new ArrayList<>();
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.Tipus == 4 && e.getId() > 0 && e.Megjelenit) {
                ikonok.add(e);
            }
        }
        if (ikonok.isEmpty()) {
            torolUresSoroltCsoportok(rajz, mysql, rajzId);
            return;
        }

        Map<Integer, Integer> szulo = new HashMap<>();
        for (RajzElem ikonElem : ikonok) {
            szulo.put(ikonElem.getId(), ikonElem.getId());
        }
        for (int i = 0; i < ikonok.size(); i++) {
            RajzElem a = ikonok.get(i);
            for (int j = i + 1; j < ikonok.size(); j++) {
                RajzElem b = ikonok.get(j);
                if (soroltSzomszedok(a, b, marany)) {
                    egyesit(szulo, a.getId(), b.getId());
                }
            }
        }

        Map<Integer, List<RajzElem>> komponensek = new HashMap<>();
        for (RajzElem ikonElem : ikonok) {
            int gyoker = keresGyoker(szulo, ikonElem.getId());
            komponensek.computeIfAbsent(gyoker, k -> new ArrayList<>()).add(ikonElem);
        }

        Set<Integer> hasznaltCsoportIds = new HashSet<>();
        for (List<RajzElem> csoportIkonok : komponensek.values()) {
            if (csoportIkonok.size() <= 1) {
                RajzElem egyeduli = csoportIkonok.get(0);
                RajzElem regiCsoport = csoportSzulo(egyeduli, rajz);
                if (regiCsoport != null) {
                    int parent = regiCsoport.mappa;
                    atrendelIkonMappahoz(egyeduli, parent, mysql);
                    torolCsoportot(regiCsoport, rajz, mysql);
                }
                continue;
            }
            CsoportMeta meta = metaIkonokbol(csoportIkonok, marany);
            int parentMappa = szuloMappa(csoportIkonok, rajz);
            RajzElem meglévőCsoport = meglévőCsoportKeresése(csoportIkonok, rajz);
            RajzElem csoportElem;
            if (meglévőCsoport != null) {
                csoportElem = meglévőCsoport;
                frissitCsoportMeta(csoportElem, meta, mysql);
                hasznaltCsoportIds.add(csoportElem.getId());
            } else {
                csoportElem = ujCsoportLetrehozasa(rajz, mysql, rajzId, parentMappa, meta);
                if (csoportElem == null) {
                    continue;
                }
                hasznaltCsoportIds.add(csoportElem.getId());
            }
            for (RajzElem ikonElem : csoportIkonok) {
                if (ikonElem.mappa != csoportElem.getId()) {
                    atrendelIkonMappahoz(ikonElem, csoportElem.getId(), mysql);
                }
            }
        }

        for (RajzElem e : new ArrayList<>(rajz.Elemek)) {
            if (e == null || e.Tipus != 0 || !isSoroltCsoportErtek(e.Tipus_nev)) {
                continue;
            }
            if (!hasznaltCsoportIds.contains(e.getId())) {
                torolCsoportot(e, rajz, mysql);
            }
        }
    }

    private static boolean soroltSzomszedok(RajzElem a, RajzElem b, double marany) {
        double cxA = a.EgyenesX1 + Math.max(1, a.EgyenesX2) / 2.0;
        double cyA = a.EgyenesY1 + Math.max(1, a.EgyenesY2) / 2.0;
        double cxB = b.EgyenesX1 + Math.max(1, b.EgyenesX2) / 2.0;
        double cyB = b.EgyenesY1 + Math.max(1, b.EgyenesY2) / 2.0;
        double dxCm = Math.abs(cxA - cxB) * marany;
        double dyCm = Math.abs(cyA - cyB) * marany;
        double tol = Math.min(SOROLAS_TAV_CM * SOROLAS_TOLERANCIA_ARANY, 3.5);
        boolean vizszintes = dxCm >= dyCm;
        if (vizszintes) {
            return Math.abs(dxCm - SOROLAS_TAV_CM) <= tol && dyCm <= tol;
        }
        return Math.abs(dyCm - SOROLAS_TAV_CM) <= tol && dxCm <= tol;
    }

    private static CsoportMeta metaIkonokbol(List<RajzElem> ikonok, double marany) {
        if (ikonok == null || ikonok.isEmpty()) {
            return new CsoportMeta(1, true);
        }
        double dxSum = 0.0;
        double dySum = 0.0;
        int parok = 0;
        for (int i = 0; i < ikonok.size(); i++) {
            RajzElem a = ikonok.get(i);
            for (int j = i + 1; j < ikonok.size(); j++) {
                RajzElem b = ikonok.get(j);
                if (!soroltSzomszedok(a, b, marany)) {
                    continue;
                }
                double cxA = a.EgyenesX1 + Math.max(1, a.EgyenesX2) / 2.0;
                double cyA = a.EgyenesY1 + Math.max(1, a.EgyenesY2) / 2.0;
                double cxB = b.EgyenesX1 + Math.max(1, b.EgyenesX2) / 2.0;
                double cyB = b.EgyenesY1 + Math.max(1, b.EgyenesY2) / 2.0;
                dxSum += Math.abs(cxA - cxB) * marany;
                dySum += Math.abs(cyA - cyB) * marany;
                parok++;
            }
        }
        boolean vizszintes = parok == 0 || dxSum >= dySum;
        return new CsoportMeta(Math.min(5, ikonok.size()), vizszintes);
    }

    private static int szuloMappa(List<RajzElem> ikonok, TervRajz rajz) {
        Map<Integer, Integer> gyakorisag = new HashMap<>();
        for (RajzElem ikon : ikonok) {
            int parent = ikon.mappa;
            RajzElem parentElem = keresElem(rajz, parent);
            if (parentElem != null && isSoroltCsoportErtek(parentElem.Tipus_nev)) {
                parent = parentElem.mappa;
            }
            gyakorisag.merge(parent, 1, Integer::sum);
        }
        int best = 0;
        int bestCount = -1;
        for (Map.Entry<Integer, Integer> e : gyakorisag.entrySet()) {
            if (e.getValue() > bestCount) {
                bestCount = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    private static RajzElem meglévőCsoportKeresése(List<RajzElem> ikonok, TervRajz rajz) {
        for (RajzElem ikon : ikonok) {
            RajzElem csoport = csoportSzulo(ikon, rajz);
            if (csoport != null) {
                return csoport;
            }
        }
        return null;
    }

    private static RajzElem csoportSzulo(RajzElem ikon, TervRajz rajz) {
        if (ikon == null || ikon.mappa <= 0) {
            return null;
        }
        RajzElem parent = keresElem(rajz, ikon.mappa);
        if (parent != null && isSoroltCsoportErtek(parent.Tipus_nev)) {
            return parent;
        }
        return null;
    }

    private static RajzElem ujCsoportLetrehozasa(TervRajz rajz, Mysql mysql, String rajzId,
            int parentMappa, CsoportMeta meta) {
        String ertek = formatCsoportErtek(meta);
        String nev = csoportNev(meta);
        int id = mysql.UjAlaprajzElem(rajzId, "0", nev, ertek, "0", "0", "0", "0",
                String.valueOf(Math.max(0, parentMappa)), 0.0, "0,0,0");
        if (id <= 0) {
            return null;
        }
        RajzElem csoport = new RajzElem(id, nev, rajz, Math.max(0, parentMappa));
        csoport.Tipus_nev = ertek;
        csoport.Megjelenit = true;
        return csoport;
    }

    private static void frissitCsoportMeta(RajzElem csoport, CsoportMeta meta, Mysql mysql) {
        if (csoport == null || meta == null) {
            return;
        }
        int[] eltol = parseAlaprajzJeloloEltolas(csoport.Tipus_nev);
        String ertek = formatCsoportErtekWithEltolas(meta, eltol[0], eltol[1]);
        String nev = csoportNev(meta);
        csoport.nev = nev;
        csoport.Tipus_nev = ertek;
        mysql.AdatAtir("rajzelem", "ertek", ertek, "WHERE id='" + csoport.getId() + "'");
        mysql.AdatAtir("rajzelem", "nev", nev, "WHERE id='" + csoport.getId() + "'");
    }

    private static void atrendelIkonMappahoz(RajzElem ikon, int ujMappa, Mysql mysql) {
        if (ikon == null || ikon.getId() <= 0) {
            return;
        }
        ikon.mappa = ujMappa;
        mysql.AdatAtir("rajzelem", "mappa", String.valueOf(ujMappa), "WHERE id='" + ikon.getId() + "'");
    }

    private static void torolCsoportot(RajzElem csoport, TervRajz rajz, Mysql mysql) {
        if (csoport == null || csoport.getId() <= 0) {
            return;
        }
        rajz.Elemek.removeIf(e -> e != null && e.getId() == csoport.getId());
        mysql.AdatTorol("rajzelem", "WHERE id='" + csoport.getId() + "'");
    }

    private static void torolUresSoroltCsoportok(TervRajz rajz, Mysql mysql, String rajzId) {
        if (rajz == null || mysql == null) {
            return;
        }
        for (RajzElem e : new ArrayList<>(rajz.Elemek)) {
            if (e != null && e.Tipus == 0 && isSoroltCsoportErtek(e.Tipus_nev)) {
                torolCsoportot(e, rajz, mysql);
            }
        }
    }

    private static RajzElem keresElem(TervRajz rajz, int id) {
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

    private static int keresGyoker(Map<Integer, Integer> szulo, int id) {
        int root = id;
        while (szulo.getOrDefault(root, root) != root) {
            root = szulo.get(root);
        }
        int aktualis = id;
        while (szulo.getOrDefault(aktualis, aktualis) != aktualis) {
            int kov = szulo.get(aktualis);
            szulo.put(aktualis, root);
            aktualis = kov;
        }
        return root;
    }

    private static void egyesit(Map<Integer, Integer> szulo, int a, int b) {
        int ra = keresGyoker(szulo, a);
        int rb = keresGyoker(szulo, b);
        if (ra != rb) {
            szulo.put(rb, ra);
        }
    }
}
