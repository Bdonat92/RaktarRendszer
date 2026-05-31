package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import MunkaKezeles.RajzKoltsegvetesService;
import MunkaKezeles.RajzKoltsegvetesService.AnyagCache;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.swing.SwingWorker;

/**
 * Rajzon lerakott eszköztípusok összesítése és láthatóság kapcsolása (alaprajz + falnézet).
 */
public final class RajzMegjelenitesService {

    public static final class EszkozTipusSor {
        public final String kategoria;
        public final String eszkozNev;
        public final int darab;
        public final int lathatoDb;
        public final List<Integer> elemIds;

        EszkozTipusSor(String kategoria, String eszkozNev, int darab, int lathatoDb, List<Integer> elemIds) {
            this.kategoria = kategoria;
            this.eszkozNev = eszkozNev;
            this.darab = darab;
            this.lathatoDb = lathatoDb;
            this.elemIds = elemIds;
        }

        public boolean teljesenLathato() {
            return darab > 0 && lathatoDb == darab;
        }

        public boolean teljesenRejtett() {
            return darab > 0 && lathatoDb == 0;
        }

        public boolean vegyes() {
            return darab > 0 && lathatoDb > 0 && lathatoDb < darab;
        }
    }

    /** {@link #osszesit} / nyomvonal-kiterjesztés: ugyanarra az alaprajzra ne töltsük újra a teljes elem listát. */
    private static volatile int rajzelemSorCacheAlaprajzId;
    private static volatile List<Map<String, Object>> rajzelemSorCache = List.of();

    private RajzMegjelenitesService() {
    }

    private static List<Map<String, Object>> rajzelemSorokCache(Mysql mysql, int alaprajzId) {
        if (mysql == null || alaprajzId <= 0) {
            return List.of();
        }
        if (rajzelemSorCacheAlaprajzId == alaprajzId && !rajzelemSorCache.isEmpty()) {
            return rajzelemSorCache;
        }
        List<Map<String, Object>> sorok = lekerRajzelemOsszesNevzetben(mysql, rajzIdSet(mysql, alaprajzId));
        rajzelemSorCacheAlaprajzId = alaprajzId;
        rajzelemSorCache = sorok;
        return sorok;
    }

    public static int alaprajzId(Tervezo t) {
        if (t == null) {
            return 0;
        }
        if (t.isFalNezetMod() && t.getFalNezetKontext() != null) {
            return t.getFalNezetKontext().alaprajzRajzId();
        }
        return Funkciok.SzovegSzamma(t.RajzId);
    }

    /**
     * Kategória → eszköztípus sorok, csak a rajzon ténylegesen előforduló típusokkal.
     */
    public static Map<String, List<EszkozTipusSor>> osszesit(Tervezo t, Mysql mysql) {
        Map<String, List<EszkozTipusSor>> ures = new LinkedHashMap<>();
        if (t == null || mysql == null) {
            return ures;
        }
        int alaprajzId = alaprajzId(t);
        if (alaprajzId <= 0) {
            return ures;
        }

        List<Map<String, Object>> sorok = rajzelemSorokCache(mysql, alaprajzId);
        // Üres / eszköz nélküli rajznál ne töltsük be a teljes anyag-katalógust (4 tábla-szken).
        boolean vanEszkozElem = false;
        for (Map<String, Object> sor : sorok) {
            if (RajzKoltsegvetesService.koltsegvetesEszkozElem(sor)) {
                vanEszkozElem = true;
                break;
            }
        }
        if (!vanEszkozElem) {
            return ures;
        }

        AnyagCache cache = RajzKoltsegvetesService.betoltAnyagCache(mysql);
        Map<String, String> eszkozKategoria = betoltEszkozKategoriaMap(mysql);
        Map<String, KategoriaOsszesito> tipusok = new LinkedHashMap<>();

        for (Map<String, Object> sor : sorok) {
            if (!RajzKoltsegvetesService.koltsegvetesEszkozElem(sor)) {
                continue;
            }
            String feloldottNev = RajzKoltsegvetesService.megjelenitesEszkozKulcs(sor, cache);
            if (feloldottNev == null || feloldottNev.isBlank()) {
                feloldottNev = RajzKoltsegvetesService.koltsegvetesRajzElemNev(sor);
            }
            if (feloldottNev.isBlank()) {
                continue;
            }
            final String eszkozNev = feloldottNev;
            String kat = kategoriaForEszkozKulcs(eszkozNev, sor, eszkozKategoria);
            KategoriaOsszesito ko = tipusok.computeIfAbsent(eszkozNev, k -> new KategoriaOsszesito(kat, eszkozNev));
            int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
            if (id <= 0) {
                continue;
            }
            ko.elemIds.add(id);
            if (toInt(sor.get("megjelenit")) != 0) {
                ko.lathatoDb++;
            }
        }

        Map<String, Integer> katPozicio = betoltKategoriaPozicio(mysql);
        List<KategoriaOsszesito> rendezett = new ArrayList<>(tipusok.values());
        rendezett.sort(Comparator
                .comparingInt((KategoriaOsszesito k) -> katPozicio.getOrDefault(k.kategoria, 9999))
                .thenComparing(k -> k.eszkozNev, String.CASE_INSENSITIVE_ORDER));

        Map<String, List<EszkozTipusSor>> eredmeny = new LinkedHashMap<>();
        for (KategoriaOsszesito ko : rendezett) {
            if (ko.elemIds.isEmpty()) {
                continue;
            }
            eredmeny.computeIfAbsent(ko.kategoria, c -> new ArrayList<>())
                    .add(new EszkozTipusSor(ko.kategoria, ko.eszkozNev, ko.elemIds.size(), ko.lathatoDb, ko.elemIds));
        }
        return eredmeny;
    }

    /**
     * Gyors út: előre ismert elem id-k – memória + rajz azonnal, DB mentés háttérben.
     */
    public static void beallitElemIdsLathatosag(Tervezo t, KezeloFelulet fo, Collection<Integer> elemIds, boolean lathato) {
        if (t == null || fo == null || fo.mysql == null || elemIds == null || elemIds.isEmpty()) {
            return;
        }
        Set<Integer> ids = new HashSet<>();
        for (Integer id : elemIds) {
            if (id != null && id > 0) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        int alaprajzId = alaprajzId(t);
        if (!lathato && alaprajzId > 0) {
            ids = bovitNyomvonalKapcsoltIdkkel(fo.mysql, alaprajzId, ids);
        }
        frissitLathatosagMemoriabanEsRajz(fo, ids, lathato);
        mentMegjelenitHatterben(fo.mysql, ids, lathato);
    }

    /** Eszköztípus láthatóságának kapcsolása az alaprajz összes nézetén (falnézet ikonokkal együtt). */
    public static void beallitEszkozTipusLathatosag(Tervezo t, KezeloFelulet fo, String eszkozNev, boolean lathato) {
        beallitEszkozTipusLathatosag(t, fo, eszkozNev, lathato, null);
    }

    /** Eszköztípus láthatóság – ha {@code elemIds} megadva, nincs DB újraszkennelés. */
    public static void beallitEszkozTipusLathatosag(Tervezo t, KezeloFelulet fo, String eszkozNev, boolean lathato,
            Collection<Integer> elemIds) {
        if (t == null || fo == null || fo.mysql == null || eszkozNev == null || eszkozNev.isBlank()) {
            return;
        }
        if (elemIds != null && !elemIds.isEmpty()) {
            beallitElemIdsLathatosag(t, fo, elemIds, lathato);
            return;
        }
        int alaprajzId = alaprajzId(t);
        if (alaprajzId <= 0) {
            return;
        }
        AnyagCache cache = RajzKoltsegvetesService.betoltAnyagCache(fo.mysql);
        Set<Integer> frissitettIds = new TreeSet<>();

        for (Map<String, Object> sor : rajzelemSorokCache(fo.mysql, alaprajzId)) {
            if (!RajzKoltsegvetesService.koltsegvetesEszkozElem(sor)) {
                continue;
            }
            if (!egyezikEszkozTipussal(sor, eszkozNev, cache)) {
                continue;
            }
            int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
            if (id > 0) {
                frissitettIds.add(id);
            }
        }
        if (!frissitettIds.isEmpty()) {
            beallitElemIdsLathatosag(t, fo, frissitettIds, lathato);
        }
    }

    /** Kategória alatti összes eszköztípus láthatósága. */
    public static void beallitKategoriaLathatosag(Tervezo t, KezeloFelulet fo, String kategoria, boolean lathato) {
        beallitKategoriaLathatosag(t, fo, kategoria, lathato, null);
    }

    public static void beallitKategoriaLathatosag(Tervezo t, KezeloFelulet fo, String kategoria, boolean lathato,
            Collection<Integer> elemIds) {
        if (t == null || fo == null || kategoria == null) {
            return;
        }
        int alaprajzId = alaprajzId(t);
        if (alaprajzId <= 0) {
            return;
        }
        Set<Integer> ids = gyujtKategoriaElemIds(fo.mysql, alaprajzId, kategoria);
        if (elemIds != null) {
            for (Integer id : elemIds) {
                if (id != null && id > 0) {
                    ids.add(id);
                }
            }
        }
        if (!ids.isEmpty()) {
            beallitElemIdsLathatosag(t, fo, ids, lathato);
        }
    }

    private static Set<Integer> gyujtKategoriaElemIds(Mysql mysql, int alaprajzId, String kategoria) {
        Set<Integer> ids = new TreeSet<>();
        if (mysql == null || alaprajzId <= 0 || kategoria == null || kategoria.isBlank()) {
            return ids;
        }
        AnyagCache cache = RajzKoltsegvetesService.betoltAnyagCache(mysql);
        Map<String, String> eszkozKategoria = betoltEszkozKategoriaMap(mysql);
        for (Map<String, Object> sor : rajzelemSorokCache(mysql, alaprajzId)) {
            if (!RajzKoltsegvetesService.koltsegvetesEszkozElem(sor)) {
                continue;
            }
            String kulcs = RajzKoltsegvetesService.megjelenitesEszkozKulcs(sor, cache);
            if (kategoria.equals(kategoriaForEszkozKulcs(kulcs, sor, eszkozKategoria))) {
                int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
                if (id > 0) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    private static void mentMegjelenitHatterben(Mysql mysql, Set<Integer> elemIds, boolean lathato) {
        final int megjelenit = lathato ? 1 : 0;
        final Set<Integer> ids = new HashSet<>(elemIds);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                mysql.rajzelemMegjelenitTomeges(ids, megjelenit);
                return null;
            }
        }.execute();
    }

    private static void frissitLathatosagMemoriabanEsRajz(KezeloFelulet fo, Set<Integer> elemIds, boolean lathato) {
        if (fo == null || fo.ValtoAblak == null || elemIds == null || elemIds.isEmpty()) {
            return;
        }
        final Set<Integer> idSet = elemIds instanceof HashSet
                ? elemIds : new HashSet<>(elemIds);
        Set<java.awt.Component> repaintek = new HashSet<>();
        Set<Tervezo> soroltFrissitendo = new HashSet<>();
        for (int i = 0; i < fo.ValtoAblak.getTabCount(); i++) {
            java.awt.Component c = fo.ValtoAblak.getComponentAt(i);
            if (!(c instanceof Tervezo ter) || !(ter.TervRajzLabel instanceof TervRajz rajz)) {
                continue;
            }
            boolean valtozott = false;
            for (RajzElem elem : rajz.Elemek) {
                if (elem != null && elem.getId() > 0 && idSet.contains(elem.getId())) {
                    elem.Megjelenit = lathato;
                    valtozott = true;
                }
            }
            for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
                if (jel != null && jel.falNezetElemId > 0 && idSet.contains(jel.falNezetElemId)) {
                    jel.megjelenit = lathato;
                    valtozott = true;
                }
            }
            if (valtozott) {
                repaintek.add(ter.TervRajzLabel);
                if (ter.isAlaprajzMod()) {
                    soroltFrissitendo.add(ter);
                } else if (ter.isFalNezetMod() && ter.getFalNezetKontext() != null) {
                    Tervezo alap = ter.findNyitottTervezoRajzId(ter.getFalNezetKontext().alaprajzRajzId());
                    if (alap != null && alap.isAlaprajzMod()) {
                        soroltFrissitendo.add(alap);
                    }
                }
            }
        }
        for (Tervezo alap : soroltFrissitendo) {
            alap.frissitSoroltCsoportLathatosagGyors();
            if (alap.TervRajzLabel != null) {
                repaintek.add(alap.TervRajzLabel);
            }
        }
        for (java.awt.Component c : repaintek) {
            c.repaint();
        }
    }

    private static List<Map<String, Object>> lekerRajzelemOsszesNevzetben(Mysql mysql, Set<Integer> rajzIds) {
        if (mysql == null || rajzIds == null || rajzIds.isEmpty()) {
            return List.of();
        }
        StringBuilder in = new StringBuilder();
        for (int id : rajzIds) {
            if (id <= 0) {
                continue;
            }
            if (in.length() > 0) {
                in.append(',');
            }
            in.append(id);
        }
        if (in.length() == 0) {
            return List.of();
        }
        List<Map<String, Object>> sorok = mysql.lekerAdatok(
                "rajzelem",
                Arrays.asList("id", "nev", "ertek", "tipus", "megjelenit", "rajzid", "mappa", "x1", "y1", "x2", "y2"),
                "WHERE rajzid IN (" + in + ")");
        return sorok != null ? sorok : List.of();
    }

    private static String kategoriaForEszkozKulcs(String kulcs, Map<String, Object> sor,
            Map<String, String> eszkozKategoria) {
        if (kulcs != null && !kulcs.isBlank()) {
            String kat = eszkozKategoria.get(kulcs);
            if (kat != null) {
                return kat;
            }
        }
        String nev = sor.get("nev") != null ? String.valueOf(sor.get("nev")).trim() : "";
        if (!nev.isEmpty()) {
            return eszkozKategoria.getOrDefault(nev, "Egyéb");
        }
        return "Egyéb";
    }

    private static boolean egyezikEszkozTipussal(Map<String, Object> sor, String eszkozNev, AnyagCache cache) {
        if (eszkozNev == null || eszkozNev.isBlank() || sor == null) {
            return false;
        }
        String kulcs = RajzKoltsegvetesService.megjelenitesEszkozKulcs(sor, cache);
        if (eszkozNev.equals(kulcs)) {
            return true;
        }
        String nev = sor.get("nev") != null ? String.valueOf(sor.get("nev")).trim() : "";
        return eszkozNev.equals(nev);
    }

    /**
     * Több eszköz egy nyomvonalon: rejtéskor a szülő vonal és az összes alárendelt vonal is kapcsolódjon.
     */
    private static Set<Integer> bovitNyomvonalKapcsoltIdkkel(Mysql mysql, int alaprajzId, Set<Integer> elemIds) {
        if (mysql == null || alaprajzId <= 0 || elemIds == null || elemIds.isEmpty()) {
            return elemIds;
        }
        List<Map<String, Object>> sorok = rajzelemSorokCache(mysql, alaprajzId);
        Map<Integer, Map<String, Object>> elemById = RajzKoltsegvetesService.elemIndex(sorok);
        Map<Integer, List<Integer>> gyerekekMappaSzerint = new HashMap<>();
        for (Map<String, Object> sor : sorok) {
            int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
            int mappa = Funkciok.SzovegSzamma(String.valueOf(sor.get("mappa")));
            if (id > 0 && mappa > 0) {
                gyerekekMappaSzerint.computeIfAbsent(mappa, k -> new ArrayList<>()).add(id);
            }
        }

        Set<Integer> kiterjesztett = new HashSet<>(elemIds);
        boolean valtozott = true;
        while (valtozott) {
            valtozott = false;
            for (Map<String, Object> sor : sorok) {
                int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
                if (id <= 0 || !kiterjesztett.contains(id)) {
                    continue;
                }
                int mappa = Funkciok.SzovegSzamma(String.valueOf(sor.get("mappa")));
                if (mappa > 0) {
                    Map<String, Object> szulo = elemById.get(mappa);
                    if (szulo != null && vonalTipus(szulo) && vonalTipus(sor)
                            && azonosVonalGeometria(szulo, sor) && kiterjesztett.add(mappa)) {
                        valtozott = true;
                    }
                }
            }
            for (Map.Entry<Integer, List<Integer>> bej : gyerekekMappaSzerint.entrySet()) {
                int szuloId = bej.getKey();
                if (!kiterjesztett.contains(szuloId)) {
                    continue;
                }
                for (Integer gyerekId : bej.getValue()) {
                    Map<String, Object> gyerek = elemById.get(gyerekId);
                    if (gyerek != null && RajzKoltsegvetesService.osszevontNyomvonalGyerek(gyerek, elemById)
                            && kiterjesztett.add(gyerekId)) {
                        valtozott = true;
                    }
                }
            }
        }
        return kiterjesztett;
    }

    private static boolean vonalTipus(Map<String, Object> elem) {
        if (elem == null || elem.get("tipus") == null) {
            return false;
        }
        int tipus = Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
        return tipus == 1 || tipus == 2;
    }

    private static boolean azonosVonalGeometria(Map<String, Object> a, Map<String, Object> b) {
        return a != null && b != null
                && elemKoord(a, "x1") == elemKoord(b, "x1")
                && elemKoord(a, "y1") == elemKoord(b, "y1")
                && elemKoord(a, "x2") == elemKoord(b, "x2")
                && elemKoord(a, "y2") == elemKoord(b, "y2");
    }

    private static int elemKoord(Map<String, Object> elem, String mezo) {
        return elem.get(mezo) != null ? Funkciok.SzovegSzamma(String.valueOf(elem.get(mezo))) : 0;
    }

    private static Set<Integer> rajzIdSet(Mysql mysql, int alaprajzId) {
        Set<Integer> ids = new TreeSet<>();
        ids.add(alaprajzId);
        List<Map<String, Object>> falRajzok = mysql.lekerAdatok(
                "rajzok",
                Arrays.asList("id"),
                "WHERE alaprajz_id='" + alaprajzId + "'");
        if (falRajzok != null) {
            for (Map<String, Object> sor : falRajzok) {
                int id = Funkciok.SzovegSzamma(String.valueOf(sor.get("id")));
                if (id > 0) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    private static Map<String, String> betoltEszkozKategoriaMap(Mysql mysql) {
        Map<String, String> map = new HashMap<>();
        List<Map<String, Object>> sorok = mysql.lekerAdatok("eszkozok", Arrays.asList("nev", "kategoria"), "");
        if (sorok != null) {
            for (Map<String, Object> sor : sorok) {
                String nev = sor.get("nev") != null ? String.valueOf(sor.get("nev")).trim() : "";
                String kat = sor.get("kategoria") != null ? String.valueOf(sor.get("kategoria")).trim() : "Egyéb";
                if (!nev.isEmpty()) {
                    map.putIfAbsent(nev, kat.isEmpty() ? "Egyéb" : kat);
                }
            }
        }
        return map;
    }

    private static Map<String, Integer> betoltKategoriaPozicio(Mysql mysql) {
        Map<String, Integer> map = new HashMap<>();
        List<Map<String, Object>> sorok = mysql.lekerAdatok(
                "eszkozkategoriak",
                Arrays.asList("nev", "pozicio"),
                "ORDER BY pozicio ASC");
        if (sorok != null) {
            int i = 0;
            for (Map<String, Object> sor : sorok) {
                String nev = sor.get("nev") != null ? String.valueOf(sor.get("nev")).trim() : "";
                if (!nev.isEmpty()) {
                    map.put(nev, i++);
                }
            }
        }
        map.putIfAbsent("Egyéb", 9998);
        return map;
    }

    private static int toInt(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number n) {
            return n.intValue();
        }
        return Funkciok.SzovegSzamma(String.valueOf(o));
    }

    private static final class KategoriaOsszesito {
        final String kategoria;
        final String eszkozNev;
        final List<Integer> elemIds = new ArrayList<>();
        int lathatoDb;

        KategoriaOsszesito(String kategoria, String eszkozNev) {
            this.kategoria = kategoria;
            this.eszkozNev = eszkozNev;
        }
    }
}
