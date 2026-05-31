package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Sorolt szerelvénycsoportok rajz-metaadatainak számítása. */
public final class SoroltCsoportRajzService {

    private SoroltCsoportRajzService() {
    }

    /**
     * Alaprajz: csoportos jelölők a szinkron-jelölőkből + DB (nem függ a megnyitott falnézettől).
     * Sikertelen újraszámolás esetén a korábbi lista megmarad.
     */
    public static void frissitAlaprajz(TervRajz alapRajz, Tervezo alapTervezo, double marany) {
        if (alapRajz == null || alapTervezo == null || alapTervezo.FoAblak == null) {
            return;
        }
        Mysql mysql = alapTervezo.FoAblak.mysql;
        if (mysql == null) {
            return;
        }
        double m = marany > 0 ? marany : Math.max(0.001, alapTervezo.marany);
        int alaprajzId = Funkciok.SzovegSzamma(alapTervezo.RajzId);
        if (alaprajzId <= 0 || alapRajz.falSzinkronJelolok.isEmpty()) {
            return;
        }

        Map<Integer, List<FalSzinkronJelolo>> csoportJelolok = new HashMap<>();
        Map<Integer, String> csoportErtek = new HashMap<>();

        for (FalSzinkronJelolo jel : alapRajz.falSzinkronJelolok) {
            if (jel == null || !jel.megjelenit || jel.falNezetTipus != 4 || jel.falNezetElemId <= 0) {
                continue;
            }
            int fnId = jel.falNezetElemId;
            String mappaS = mysql.Leker("rajzelem", "mappa", "WHERE id='" + fnId + "'");
            int mappaId = Funkciok.SzovegSzamma(mappaS);
            if (mappaId <= 0) {
                continue;
            }
            String szuloErtek = mysql.Leker("rajzelem", "ertek", "WHERE id='" + mappaId + "'");
            if (!SoroltCsoportService.isSoroltCsoportErtek(szuloErtek)) {
                continue;
            }
            csoportErtek.putIfAbsent(mappaId, szuloErtek);
            csoportJelolok.computeIfAbsent(mappaId, k -> new ArrayList<>()).add(jel);
        }

        List<SoroltCsoportRajzInfo> ujLista = new ArrayList<>();
        Set<Integer> ujRejett = new HashSet<>();

        for (Map.Entry<Integer, List<FalSzinkronJelolo>> bejegyzes : csoportJelolok.entrySet()) {
            int csoportId = bejegyzes.getKey();
            List<FalSzinkronJelolo> jelolok = bejegyzes.getValue();
            if (jelolok.size() < 2) {
                continue;
            }
            SoroltCsoportService.CsoportMeta meta = SoroltCsoportService.parseCsoportMeta(
                    csoportErtek.get(csoportId));
            boolean vizszintes = meta != null && meta.vizszintes;

            double tol = Double.MAX_VALUE;
            double ig = -Double.MAX_VALUE;
            double fixSum = 0.0;
            int fixDb = 0;
            int falElemId = 0;
            long sumX = 0;
            long sumY = 0;
            Set<Integer> fnIds = new HashSet<>();

            for (FalSzinkronJelolo jel : jelolok) {
                fnIds.add(jel.falNezetElemId);
                sumX += jel.screenX;
                sumY += jel.screenY;
                if (falElemId <= 0) {
                    falElemId = jel.falElemId;
                }
                double along = alongCmFromKapcsolat(mysql, alaprajzId, jel.falNezetElemId, vizszintes, jel);
                double fix = vizszintes ? jel.magassagPadloCm : jel.pozicioPeremCm;
                tol = Math.min(tol, along);
                ig = Math.max(ig, along);
                fixSum += fix;
                fixDb++;
            }
            int falNezetRajzId = falNezetRajzIdFromKapcsolat(mysql, alaprajzId, falElemId);
            if (tol == Double.MAX_VALUE) {
                continue;
            }
            double fixCm = fixDb > 0 ? fixSum / fixDb : 0.0;
            String fixCimke = vizszintes ? "padlótól" : "perem";
            String tengely = vizszintes ? "fal mentén" : "magasság";
            int cx = (int) Math.round((double) sumX / jelolok.size());
            int cy = (int) Math.round((double) sumY / jelolok.size());

            ujLista.add(new SoroltCsoportRajzInfo(
                    csoportId, jelolok.size(), vizszintes, tol, ig, fixCm, fixCimke, tengely,
                    cx, cy, falElemId, falNezetRajzId, fnIds, List.of()));
            ujRejett.addAll(fnIds);
        }

        if (ujLista.isEmpty()) {
            return;
        }
        alapRajz.soroltCsoportRajzLista.clear();
        alapRajz.soroltCsoportRajzLista.addAll(ujLista);
        alapRajz.soroltRejettFalNezetElemIds.clear();
        alapRajz.soroltRejettFalNezetElemIds.addAll(ujRejett);
        alapRajz.soroltCsoportRajzEltolas.clear();
        for (Map.Entry<Integer, String> e : csoportErtek.entrySet()) {
            int[] eltol = SoroltCsoportService.parseAlaprajzJeloloEltolas(e.getValue());
            if (eltol[0] != 0 || eltol[1] != 0) {
                alapRajz.soroltCsoportRajzEltolas.put(e.getKey(), eltol);
            }
        }
    }

    private static double alongCmFromKapcsolat(Mysql mysql, int alaprajzId, int fnId,
            boolean vizszintes, FalSzinkronJelolo jel) {
        String alongS = mysql.Leker("rajz_elem_kapcsolat", "pozicio_along_fal_cm",
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_nezet_elem_id='" + fnId + "'");
        double along = Funkciok.SzovegDoublera(alongS);
        if (along > 0.0) {
            return along;
        }
        if (vizszintes) {
            double falHossz = 400.0;
            String fnRajzIdS = mysql.Leker("rajz_elem_kapcsolat", "fal_nezet_rajz_id",
                    "WHERE alaprajz_id='" + alaprajzId + "' AND fal_nezet_elem_id='" + fnId + "' LIMIT 1");
            int fnRajzId = Funkciok.SzovegSzamma(fnRajzIdS);
            if (fnRajzId > 0) {
                double db = Funkciok.SzovegDoublera(mysql.Leker("rajzok", "fal_hossz_cm", "WHERE id='" + fnRajzId + "'"));
                if (db > 0.0) {
                    falHossz = db;
                }
            }
            if (FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(jel.pozicioOldal)) {
                return Math.max(0.0, falHossz - jel.pozicioPeremCm);
            }
            return jel.pozicioPeremCm;
        }
        return jel.magassagPadloCm;
    }

    private static int falNezetRajzIdFromKapcsolat(Mysql mysql, int alaprajzId, int falElemId) {
        String where = "WHERE alaprajz_id='" + alaprajzId + "'";
        if (falElemId > 0) {
            where += " AND fal_elem_id='" + falElemId + "'";
        }
        String rid = mysql.Leker("rajz_elem_kapcsolat", "fal_nezet_rajz_id", where + " LIMIT 1");
        return Funkciok.SzovegSzamma(rid);
    }

    private static RajzElem keresFalNezetIkonMemoriaban(Tervezo alapTervezo, int alaprajzId,
            int falElemId, int fnId) {
        if (alapTervezo.FoAblak == null || alapTervezo.FoAblak.ValtoAblak == null) {
            return null;
        }
        for (int i = 0; i < alapTervezo.FoAblak.ValtoAblak.getTabCount(); i++) {
            java.awt.Component comp = alapTervezo.FoAblak.ValtoAblak.getComponentAt(i);
            if (!(comp instanceof Tervezo falTab) || !falTab.isFalNezetMod()) {
                continue;
            }
            FalNezetKontext fk = falTab.getFalNezetKontext();
            if (fk == null || fk.alaprajzRajzId() != alaprajzId) {
                continue;
            }
            if (falElemId > 0 && fk.falElemId() != falElemId) {
                continue;
            }
            if (falTab.TervRajzLabel instanceof TervRajz falRajz) {
                for (RajzElem e : falRajz.Elemek) {
                    if (e != null && e.getId() == fnId) {
                        return e;
                    }
                }
            }
        }
        return null;
    }

    private static RajzElem rajzElemFromDb(Mysql mysql, int elemId, TervRajz falRajz) {
        if (elemId <= 0 || mysql == null) {
            return null;
        }
        List<Map<String, Object>> sorok = mysql.lekerAdatok(
                "rajzelem",
                java.util.Arrays.asList("tipus", "nev", "ertek", "x1", "y1", "x2", "y2", "mappa", "megjelenit"),
                "WHERE id='" + elemId + "'");
        if (sorok == null || sorok.isEmpty() || falRajz == null) {
            return null;
        }
        Map<String, Object> rec = sorok.get(0);
        int mappa = Funkciok.SzovegSzamma(String.valueOf(rec.get("mappa")));
        String nev = rec.get("nev") != null ? String.valueOf(rec.get("nev")) : "";
        RajzElem e = new RajzElem(elemId, nev, falRajz, mappa);
        falRajz.Elemek.remove(e);
        e.Tipus = Funkciok.SzovegSzamma(String.valueOf(rec.get("tipus")));
        e.Tipus_nev = rec.get("ertek") != null ? String.valueOf(rec.get("ertek")) : "";
        e.EgyenesX1 = Funkciok.SzovegSzamma(String.valueOf(rec.get("x1")));
        e.EgyenesY1 = Funkciok.SzovegSzamma(String.valueOf(rec.get("y1")));
        e.EgyenesX2 = Funkciok.SzovegSzamma(String.valueOf(rec.get("x2")));
        e.EgyenesY2 = Funkciok.SzovegSzamma(String.valueOf(rec.get("y2")));
        e.Megjelenit = !"0".equals(String.valueOf(rec.get("megjelenit")));
        return e;
    }

    /** Falnézet vászon: sorolt adatok nem használtak (eredeti ikonok maradnak). */
    public static void frissitFalNezetUres(TervRajz falRajz) {
        if (falRajz == null) {
            return;
        }
        falRajz.soroltCsoportRajzLista.clear();
        falRajz.soroltRejettFalNezetElemIds.clear();
    }

    public static SoroltCsoportRajzInfo talalKepponton(TervRajz rajz, int x, int y) {
        if (rajz == null) {
            return null;
        }
        SoroltCsoportRajzInfo best = null;
        double bestD = Double.MAX_VALUE;
        for (SoroltCsoportRajzInfo info : rajz.soroltCsoportRajzLista) {
            double d = Math.hypot(x - rajz.soroltRajzX(info), y - rajz.soroltRajzY(info));
            if (d <= 36 && d < bestD) {
                bestD = d;
                best = info;
            }
        }
        return best;
    }

    /**
     * Csoport tagjai falnézet lerakási sorrendben (pozicio_along_fal_cm, különben x1/y1).
     */
    public static List<RajzElem> gyujtSoroltCsoportIkonokRendezve(Tervezo alapTervezo, SoroltCsoportRajzInfo info,
            Mysql mysql) {
        List<RajzElem> lista = new ArrayList<>();
        if (info == null || mysql == null || alapTervezo == null || info.falNezetElemIds.isEmpty()) {
            return lista;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alapTervezo.RajzId);
        if (alaprajzId <= 0) {
            return lista;
        }
        TervRajz parentRajz = alapTervezo.TervRajzLabel instanceof TervRajz tr ? tr : null;
        if (parentRajz == null) {
            return lista;
        }
        Map<Integer, Double> sorrend = new HashMap<>();
        String idLista = info.falNezetElemIds.stream()
                .map(String::valueOf)
                .reduce((a, b) -> a + "," + b)
                .orElse("0");
        List<Map<String, Object>> kapSorok = mysql.lekerAdatok(
                "rajz_elem_kapcsolat",
                java.util.Arrays.asList("fal_nezet_elem_id", "pozicio_along_fal_cm", "magassag_padlo_cm"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_nezet_elem_id IN (" + idLista + ")");
        if (kapSorok != null) {
            for (Map<String, Object> rec : kapSorok) {
                int fnId = Funkciok.SzovegSzamma(String.valueOf(rec.get("fal_nezet_elem_id")));
                double along = Funkciok.SzovegDoublera(String.valueOf(rec.get("pozicio_along_fal_cm")));
                if (along > 0.0) {
                    sorrend.put(fnId, along);
                } else if (!info.vizszintes) {
                    double mag = Funkciok.SzovegDoublera(String.valueOf(rec.get("magassag_padlo_cm")));
                    if (mag > 0.0) {
                        sorrend.put(fnId, mag);
                    }
                }
            }
        }
        List<Integer> ids = new ArrayList<>(info.falNezetElemIds);
        ids.sort(Comparator.comparingDouble(id -> {
            Double k = sorrend.get(id);
            if (k != null && k > 0.0) {
                return k;
            }
            RajzElem e = keresFalNezetIkonMemoriaban(alapTervezo, alaprajzId, info.falElemId, id);
            if (e == null) {
                e = rajzElemFromDb(mysql, id, parentRajz);
            }
            if (e == null) {
                return id;
            }
            return info.vizszintes ? e.EgyenesX1 + e.EgyenesX2 / 2.0 : e.EgyenesY1 + e.EgyenesY2 / 2.0;
        }));
        for (Integer fnId : ids) {
            RajzElem mem = keresFalNezetIkonMemoriaban(alapTervezo, alaprajzId, info.falElemId, fnId);
            if (mem != null && mem.Megjelenit) {
                lista.add(mem);
                continue;
            }
            RajzElem e = rajzElemFromDb(mysql, fnId, parentRajz);
            if (e != null && e.Megjelenit) {
                lista.add(e);
            }
        }
        return lista;
    }

    public static TervRajz keresNyitottFalNezetRajz(Tervezo alapTervezo, SoroltCsoportRajzInfo info) {
        if (info.falNezetRajzId > 0) {
            Tervezo falTab = alapTervezo.findNyitottTervezoRajzId(info.falNezetRajzId);
            if (falTab != null && falTab.TervRajzLabel instanceof TervRajz tr) {
                return tr;
            }
        }
        int alaprajzId = Funkciok.SzovegSzamma(alapTervezo.RajzId);
        Tervezo falTab = alapTervezo.findNyitottFalNezetAblak(alaprajzId, info.falElemId);
        if (falTab != null && falTab.TervRajzLabel instanceof TervRajz tr) {
            return tr;
        }
        return null;
    }
}
