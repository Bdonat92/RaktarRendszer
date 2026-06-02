package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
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
        int alaprajzId = Funkciok.SzovegSzamma(alapTervezo.RajzId);
        if (alaprajzId <= 0 || alapRajz.falSzinkronJelolok.isEmpty()) {
            return;
        }

        // Csak látható ikon-jelölők (fnId-vel). A teljes számítás batch-elt lekérdezésekkel megy (nincs N+1 az EDT-n).
        List<FalSzinkronJelolo> lathato = new ArrayList<>();
        List<Integer> osszesFnId = new ArrayList<>();
        for (FalSzinkronJelolo jel : alapRajz.falSzinkronJelolok) {
            if (jel == null || !jel.megjelenit || jel.falNezetTipus != 4 || jel.falNezetElemId <= 0) {
                continue;
            }
            lathato.add(jel);
            osszesFnId.add(jel.falNezetElemId);
        }
        if (lathato.isEmpty()) {
            torolSoroltRajzMeta(alapRajz);
            return;
        }

        Map<Integer, Integer> fnMappa = betoltFnMappaMap(mysql, osszesFnId);
        Set<Integer> szuloIds = new HashSet<>();
        for (Integer mappa : fnMappa.values()) {
            if (mappa != null && mappa > 0) {
                szuloIds.add(mappa);
            }
        }
        Map<Integer, String> csoportErtek = betoltSoroltCsoportErtekMap(mysql, szuloIds);

        Map<Integer, List<FalSzinkronJelolo>> csoportJelolok = new HashMap<>();
        for (FalSzinkronJelolo jel : lathato) {
            int mappaId = fnMappa.getOrDefault(jel.falNezetElemId, 0);
            if (mappaId <= 0 || !csoportErtek.containsKey(mappaId)) {
                continue;
            }
            csoportJelolok.computeIfAbsent(mappaId, k -> new ArrayList<>()).add(jel);
        }
        if (csoportJelolok.isEmpty()) {
            torolSoroltRajzMeta(alapRajz);
            return;
        }

        List<Integer> csoportFnIds = new ArrayList<>();
        for (List<FalSzinkronJelolo> lst : csoportJelolok.values()) {
            for (FalSzinkronJelolo jel : lst) {
                csoportFnIds.add(jel.falNezetElemId);
            }
        }
        Map<Integer, KapcsAdat> kapcsMap = betoltKapcsolatAdatMap(mysql, alaprajzId, csoportFnIds);
        Set<Integer> falNezetRajzIds = new HashSet<>();
        for (KapcsAdat ka : kapcsMap.values()) {
            if (ka != null && ka.falNezetRajzId > 0) {
                falNezetRajzIds.add(ka.falNezetRajzId);
            }
        }
        Map<Integer, Double> falHosszMap = betoltFalHosszMap(mysql, falNezetRajzIds);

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
            int falNezetRajzId = 0;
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
                KapcsAdat ka = kapcsMap.get(jel.falNezetElemId);
                if (falNezetRajzId <= 0 && ka != null && ka.falNezetRajzId > 0) {
                    falNezetRajzId = ka.falNezetRajzId;
                }
                double soroltTengely = soroltTengelyMemoria(vizszintes, jel, ka, falHosszMap);
                double fix = vizszintes ? jel.magassagPadloCm : jel.pozicioPeremCm;
                tol = Math.min(tol, soroltTengely);
                ig = Math.max(ig, soroltTengely);
                fixSum += fix;
                fixDb++;
            }
            if (tol == Double.MAX_VALUE) {
                continue;
            }
            double fixCm = fixDb > 0 ? fixSum / fixDb : 0.0;
            String fixCimke = vizszintes ? "padlótól" : "perem";
            String tengely = vizszintes ? "fal mentén" : "magasság";
            int cx = (int) Math.round((double) sumX / jelolok.size());
            int cy = (int) Math.round((double) sumY / jelolok.size());
            double falHossz = falHosszCmForRajz(falNezetRajzId, falHosszMap);
            String[] peremValaszt = szamolCsoportKozelsoPerem(vizszintes, tol, ig, jelolok, kapcsMap, falHossz);

            ujLista.add(new SoroltCsoportRajzInfo(
                    csoportId, jelolok.size(), vizszintes, tol, ig, fixCm, fixCimke, tengely,
                    falHossz, peremValaszt[0], Double.parseDouble(peremValaszt[1]),
                    cx, cy, falElemId, falNezetRajzId, fnIds, List.of()));
            ujRejett.addAll(fnIds);
        }

        alapRajz.soroltCsoportRajzLista.clear();
        alapRajz.soroltRejettFalNezetElemIds.clear();
        if (ujLista.isEmpty()) {
            alapRajz.soroltCsoportRajzEltolas.clear();
            return;
        }
        alapRajz.soroltCsoportRajzLista.addAll(ujLista);
        alapRajz.soroltRejettFalNezetElemIds.addAll(ujRejett);
        alapRajz.soroltCsoportRajzEltolas.clear();
        for (Map.Entry<Integer, String> e : csoportErtek.entrySet()) {
            int[] eltol = SoroltCsoportService.parseAlaprajzJeloloEltolas(e.getValue());
            if (eltol[0] != 0 || eltol[1] != 0) {
                alapRajz.soroltCsoportRajzEltolas.put(e.getKey(), eltol);
            }
        }
    }

    /** Egy falnézeti elem kapcsolat-adatai (batch betöltve, EDT-n már nem kell külön lekérdezés). */
    private static final class KapcsAdat {
        double along;
        double magassagPadlo;
        double magassag;
        int falNezetRajzId;
    }

    /**
     * Sorolt tengely memóriából: vízszintes csoportnál fal mentén (cm), függőlegesnél padlótól (cm).
     * A korábbi {@code soroltTengelyCm}/{@code falMentenCmFromKapcsolat}/{@code padloCmFromKapcsolat}
     * pontos szemantikáját követi, de DB nélkül – előre betöltött {@link KapcsAdat}-ból.
     */
    private static double soroltTengelyMemoria(boolean vizszintes, FalSzinkronJelolo jel,
            KapcsAdat ka, Map<Integer, Double> falHosszMap) {
        if (vizszintes) {
            double along = ka != null ? ka.along : 0.0;
            if (along > 0.0) {
                return along;
            }
            if (jel == null) {
                return 0.0;
            }
            double falHossz = 400.0;
            if (ka != null && ka.falNezetRajzId > 0) {
                Double fh = falHosszMap.get(ka.falNezetRajzId);
                if (fh != null && fh > 0.0) {
                    falHossz = fh;
                }
            }
            if (FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(jel.pozicioOldal)) {
                return Math.max(0.0, falHossz - jel.pozicioPeremCm);
            }
            return jel.pozicioPeremCm;
        }
        double padlo = ka != null ? ka.magassagPadlo : 0.0;
        if (padlo > 0.0) {
            return padlo;
        }
        double mag = ka != null ? ka.magassag : 0.0;
        if (mag > 0.0) {
            return mag;
        }
        return jel != null ? jel.magassagPadloCm : 0.0;
    }

    private static Map<Integer, KapcsAdat> betoltKapcsolatAdatMap(Mysql mysql, int alaprajzId, Collection<Integer> fnIds) {
        Map<Integer, KapcsAdat> map = new HashMap<>();
        if (mysql == null || alaprajzId <= 0 || fnIds == null || fnIds.isEmpty()) {
            return map;
        }
        String in = idInClause(fnIds);
        List<Map<String, Object>> sorok = mysql.lekerAdatok("rajz_elem_kapcsolat",
                Arrays.asList("fal_nezet_elem_id", "pozicio_along_fal_cm", "magassag_padlo_cm",
                        "magassag_cm", "fal_nezet_rajz_id"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_nezet_elem_id IN (" + in + ")");
        if (sorok == null) {
            return map;
        }
        for (Map<String, Object> sor : sorok) {
            int fnId = Funkciok.SzovegSzamma(String.valueOf(sor.get("fal_nezet_elem_id")));
            if (fnId <= 0) {
                continue;
            }
            KapcsAdat ka = new KapcsAdat();
            ka.along = Funkciok.SzovegDoublera(String.valueOf(sor.get("pozicio_along_fal_cm")));
            ka.magassagPadlo = Funkciok.SzovegDoublera(String.valueOf(sor.get("magassag_padlo_cm")));
            ka.magassag = Funkciok.SzovegDoublera(String.valueOf(sor.get("magassag_cm")));
            ka.falNezetRajzId = Funkciok.SzovegSzamma(String.valueOf(sor.get("fal_nezet_rajz_id")));
            map.put(fnId, ka);
        }
        return map;
    }

    private static Map<Integer, Double> betoltFalHosszMap(Mysql mysql, Set<Integer> rajzIds) {
        Map<Integer, Double> map = new HashMap<>();
        if (mysql == null || rajzIds == null || rajzIds.isEmpty()) {
            return map;
        }
        String in = idInClause(rajzIds);
        List<Map<String, Object>> sorok = mysql.lekerAdatok("rajzok",
                Arrays.asList("id", "fal_hossz_cm"), "WHERE id IN (" + in + ")");
        if (sorok == null) {
            return map;
        }
        for (Map<String, Object> sor : sorok) {
            int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
            double fh = Funkciok.SzovegDoublera(String.valueOf(sor.get("fal_hossz_cm")));
            if (id > 0) {
                map.put(id, fh);
            }
        }
        return map;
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

    /**
     * Láthatóság-váltáskor: csoport-jelölők újraszámolása memóriából, legfeljebb 2–3 DB lekérdezés
     * (teljes {@link #frissitAlaprajz} helyett jelölőnkénti N+1 helyett).
     */
    public static void frissitAlaprajzLathatosagGyors(TervRajz alapRajz, Tervezo alapTervezo) {
        if (alapRajz == null || alapTervezo == null || alapTervezo.FoAblak == null) {
            return;
        }
        Mysql mysql = alapTervezo.FoAblak.mysql;
        if (mysql == null) {
            return;
        }
        if (alapRajz.falSzinkronJelolok.isEmpty()) {
            torolSoroltRajzMeta(alapRajz);
            return;
        }

        Map<Integer, Integer> regiFalNezetRajzId = new HashMap<>();
        Map<Integer, Double> regiFalHosszCm = new HashMap<>();
        for (SoroltCsoportRajzInfo info : alapRajz.soroltCsoportRajzLista) {
            if (info == null) {
                continue;
            }
            if (info.falNezetRajzId > 0) {
                regiFalNezetRajzId.put(info.csoportId, info.falNezetRajzId);
            }
            if (info.falHosszCm > 0) {
                regiFalHosszCm.put(info.csoportId, info.falHosszCm);
            }
        }

        List<FalSzinkronJelolo> lathato = new ArrayList<>();
        List<Integer> fnIds = new ArrayList<>();
        for (FalSzinkronJelolo jel : alapRajz.falSzinkronJelolok) {
            if (jel == null || !jel.megjelenit || jel.falNezetTipus != 4 || jel.falNezetElemId <= 0) {
                continue;
            }
            lathato.add(jel);
            fnIds.add(jel.falNezetElemId);
        }
        if (lathato.isEmpty()) {
            torolSoroltRajzMeta(alapRajz);
            return;
        }

        Map<Integer, Integer> fnMappa = betoltFnMappaMap(mysql, fnIds);
        Set<Integer> szuloIds = new HashSet<>();
        for (Integer mappa : fnMappa.values()) {
            if (mappa != null && mappa > 0) {
                szuloIds.add(mappa);
            }
        }
        Map<Integer, String> csoportErtek = betoltSoroltCsoportErtekMap(mysql, szuloIds);

        Map<Integer, List<FalSzinkronJelolo>> csoportJelolok = new HashMap<>();
        for (FalSzinkronJelolo jel : lathato) {
            int mappaId = fnMappa.getOrDefault(jel.falNezetElemId, 0);
            if (mappaId <= 0 || !csoportErtek.containsKey(mappaId)) {
                continue;
            }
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
            Set<Integer> fnIdSet = new HashSet<>();

            for (FalSzinkronJelolo jel : jelolok) {
                fnIdSet.add(jel.falNezetElemId);
                sumX += jel.screenX;
                sumY += jel.screenY;
                if (falElemId <= 0) {
                    falElemId = jel.falElemId;
                }
                double soroltTengely = soroltTengelyMemoriabol(jel, vizszintes, regiFalHosszCm.getOrDefault(csoportId, 0.0));
                double fix = vizszintes ? jel.magassagPadloCm : jel.pozicioPeremCm;
                tol = Math.min(tol, soroltTengely);
                ig = Math.max(ig, soroltTengely);
                fixSum += fix;
                fixDb++;
            }
            if (tol == Double.MAX_VALUE) {
                continue;
            }
            double fixCm = fixDb > 0 ? fixSum / fixDb : 0.0;
            String fixCimke = vizszintes ? "padlótól" : "perem";
            String tengely = vizszintes ? "fal mentén" : "magasság";
            int cx = (int) Math.round((double) sumX / jelolok.size());
            int cy = (int) Math.round((double) sumY / jelolok.size());
            int falNezetRajzId = regiFalNezetRajzId.getOrDefault(csoportId, 0);
            double falHossz = regiFalHosszCm.getOrDefault(csoportId, 0.0);
            String[] peremValaszt = szamolCsoportKozelsoPeremGyors(vizszintes, tol, ig, jelolok, falHossz);

            ujLista.add(new SoroltCsoportRajzInfo(
                    csoportId, jelolok.size(), vizszintes, tol, ig, fixCm, fixCimke, tengely,
                    falHossz, peremValaszt[0], Double.parseDouble(peremValaszt[1]),
                    cx, cy, falElemId, falNezetRajzId, fnIdSet, List.of()));
            ujRejett.addAll(fnIdSet);
        }

        alapRajz.soroltCsoportRajzLista.clear();
        alapRajz.soroltRejettFalNezetElemIds.clear();
        alapRajz.soroltCsoportRajzEltolas.clear();
        if (ujLista.isEmpty()) {
            return;
        }
        alapRajz.soroltCsoportRajzLista.addAll(ujLista);
        alapRajz.soroltRejettFalNezetElemIds.addAll(ujRejett);
        for (Map.Entry<Integer, String> e : csoportErtek.entrySet()) {
            int[] eltol = SoroltCsoportService.parseAlaprajzJeloloEltolas(e.getValue());
            if (eltol[0] != 0 || eltol[1] != 0) {
                alapRajz.soroltCsoportRajzEltolas.put(e.getKey(), eltol);
            }
        }
    }

    private static void torolSoroltRajzMeta(TervRajz rajz) {
        rajz.soroltCsoportRajzLista.clear();
        rajz.soroltRejettFalNezetElemIds.clear();
        rajz.soroltCsoportRajzEltolas.clear();
    }

    private static double soroltTengelyMemoriabol(FalSzinkronJelolo jel, boolean vizszintes, double falHosszCm) {
        if (jel == null) {
            return 0.0;
        }
        if (vizszintes) {
            return balCmAlongFal(jel, null, falHosszCm);
        }
        return jel.magassagPadloCm;
    }

    private static double falHosszCmForRajz(int falNezetRajzId, Map<Integer, Double> falHosszMap) {
        if (falNezetRajzId > 0 && falHosszMap != null) {
            Double fh = falHosszMap.get(falNezetRajzId);
            if (fh != null && fh > 0.0) {
                return fh;
            }
        }
        return 0.0;
    }

    /** Bal oldaltól mért fal menti pozíció (cm), egységes összehasonlításhoz. */
    private static double balCmAlongFal(FalSzinkronJelolo jel, KapcsAdat ka, double falHosszCm) {
        if (ka != null && ka.along > 0.0) {
            return ka.along;
        }
        if (jel == null) {
            return 0.0;
        }
        if (FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(jel.pozicioOldal) && falHosszCm > 0.0) {
            return Math.max(0.0, falHosszCm - jel.pozicioPeremCm);
        }
        return jel.pozicioPeremCm;
    }

    /** [0]=OLDAL_BAL/JOBB, [1]=peremCm szöveg (parse-olható). */
    private static String[] szamolCsoportKozelsoPerem(boolean vizszintes, double tol, double ig,
            List<FalSzinkronJelolo> jelolok, Map<Integer, KapcsAdat> kapcsMap, double falHosszCm) {
        if (vizszintes) {
            return FalMeretSzamitas.valasztKozelsoFalPerem(falHosszCm, (tol + ig) / 2.0);
        }
        double balSum = 0.0;
        int db = 0;
        for (FalSzinkronJelolo jel : jelolok) {
            KapcsAdat ka = kapcsMap != null ? kapcsMap.get(jel.falNezetElemId) : null;
            balSum += balCmAlongFal(jel, ka, falHosszCm);
            db++;
        }
        double centerBal = db > 0 ? balSum / db : 0.0;
        return FalMeretSzamitas.valasztKozelsoFalPerem(falHosszCm, centerBal);
    }

    private static String[] szamolCsoportKozelsoPeremGyors(boolean vizszintes, double tol, double ig,
            List<FalSzinkronJelolo> jelolok, double falHosszCm) {
        if (vizszintes) {
            return FalMeretSzamitas.valasztKozelsoFalPerem(falHosszCm, (tol + ig) / 2.0);
        }
        double balSum = 0.0;
        int db = 0;
        for (FalSzinkronJelolo jel : jelolok) {
            balSum += balCmAlongFal(jel, null, falHosszCm);
            db++;
        }
        double centerBal = db > 0 ? balSum / db : 0.0;
        return FalMeretSzamitas.valasztKozelsoFalPerem(falHosszCm, centerBal);
    }

    private static Map<Integer, Integer> betoltFnMappaMap(Mysql mysql, List<Integer> fnIds) {
        Map<Integer, Integer> map = new HashMap<>();
        if (mysql == null || fnIds == null || fnIds.isEmpty()) {
            return map;
        }
        String in = idInClause(fnIds);
        List<Map<String, Object>> sorok = mysql.lekerAdatok("rajzelem",
                Arrays.asList("id", "mappa"), "WHERE id IN (" + in + ")");
        if (sorok == null) {
            return map;
        }
        for (Map<String, Object> sor : sorok) {
            int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
            int mappa = Funkciok.SzovegSzamma(String.valueOf(sor.get("mappa")));
            if (id > 0) {
                map.put(id, mappa);
            }
        }
        return map;
    }

    private static Map<Integer, String> betoltSoroltCsoportErtekMap(Mysql mysql, Set<Integer> szuloIds) {
        Map<Integer, String> map = new HashMap<>();
        if (mysql == null || szuloIds == null || szuloIds.isEmpty()) {
            return map;
        }
        String in = idInClause(szuloIds);
        List<Map<String, Object>> sorok = mysql.lekerAdatok("rajzelem",
                Arrays.asList("id", "ertek"), "WHERE id IN (" + in + ")");
        if (sorok == null) {
            return map;
        }
        for (Map<String, Object> sor : sorok) {
            int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
            String ertek = sor.get("ertek") != null ? String.valueOf(sor.get("ertek")) : "";
            if (id > 0 && SoroltCsoportService.isSoroltCsoportErtek(ertek)) {
                map.put(id, ertek);
            }
        }
        return map;
    }

    private static String idInClause(Collection<Integer> ids) {
        StringBuilder in = new StringBuilder();
        if (ids == null) {
            return "0";
        }
        for (Integer id : ids) {
            if (id == null || id <= 0) {
                continue;
            }
            if (in.length() > 0) {
                in.append(',');
            }
            in.append(id);
        }
        return in.length() == 0 ? "0" : in.toString();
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
