package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.MobileIconSync;
import FoSzal.Mysql;
import RajzKezeles.PlanWallRules;
import RajzKezeles.SoroltCsoportService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rajz-alapú költségvetés adatbetöltés: alaprajz + falnézet együtt, batch lekérdezések.
 */
public final class RajzKoltsegvetesService {

    private RajzKoltsegvetesService() {
    }

    public static final class TermekInfo {
        public final String nev;
        public final String egyseg;
        public final String egyseg2;
        public final double atvalto;
        public final double nettoAr;
        public final double nettoAr2;

        TermekInfo(String nev, String egyseg, double nettoAr) {
            this(nev, egyseg, "", 0, nettoAr, 0);
        }

        TermekInfo(String nev, String egyseg, String egyseg2, double atvalto, double nettoAr, double nettoAr2) {
            this.nev = nev == null ? "" : nev;
            String alap = tisztitEgyseg(egyseg);
            this.egyseg = alap.isBlank() ? "db" : alap;
            this.egyseg2 = tisztitEgyseg(egyseg2);
            this.atvalto = atvalto;
            this.nettoAr = nettoAr;
            this.nettoAr2 = nettoAr2;
        }

        /** Üres vagy alap egység: a nagy egység ára. Második egység: a kis ár, vagy a nagy ár / átváltó. */
        public double arValasztottEgysegben(String valasztott) {
            if (masodikEgyseg(valasztott)) {
                if (nettoAr2 > 0) {
                    return nettoAr2;
                }
                if (atvalto > 0 && nettoAr > 0) {
                    return nettoAr / atvalto;
                }
            }
            return nettoAr;
        }

        public String megjelenitoEgyseg(String valasztott) {
            String tiszta = tisztitEgyseg(valasztott);
            if (!tiszta.isBlank()) {
                return tiszta;
            }
            return egyseg;
        }

        private boolean masodikEgyseg(String valasztott) {
            String valasztottTiszta = tisztitEgyseg(valasztott);
            if (valasztottTiszta.isBlank() || egyseg2.isBlank()) {
                return false;
            }
            if (egyseg2.equalsIgnoreCase(egyseg)) {
                return false;
            }
            return egyseg2.equalsIgnoreCase(valasztottTiszta);
        }

        private static String tisztitEgyseg(String szoveg) {
            if (szoveg == null || szoveg.isBlank() || "null".equalsIgnoreCase(szoveg)) {
                return "";
            }
            return szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
        }
    }

    public static final class EszkozTermekSor {
        public final String termekId;
        public final double mennyiseg;
        /** Null: a termék alap egysége. */
        public final String egyseg;

        EszkozTermekSor(String termekId, double mennyiseg) {
            this(termekId, mennyiseg, null);
        }

        EszkozTermekSor(String termekId, double mennyiseg, String egyseg) {
            this.termekId = termekId;
            this.mennyiseg = mennyiseg;
            this.egyseg = egyseg == null || egyseg.isBlank() || "null".equalsIgnoreCase(egyseg) ? null : egyseg;
        }
    }

    public static final class AnyagCache {
        private final Map<String, String> eszkozNevToId = new HashMap<>();
        private final Map<String, String> ikonKulcsToEszkozNev = new HashMap<>();
        private final Map<String, List<EszkozTermekSor>> eszkozIdToTermekek = new HashMap<>();
        private final Map<String, Set<Integer>> eszkozIdToKeretMeretek = new HashMap<>();
        private final Map<String, TermekInfo> termekById = new HashMap<>();

        public String eszkozId(String nev) {
            if (nev == null) {
                return "";
            }
            return eszkozNevToId.getOrDefault(nev, "");
        }

        /**
         * Eszköztár-beli kanonikus név: ikonnál ikonfájl alapján is keres (átnevezett rajzelemekhez).
         */
        public String eszkozNevFelold(Map<String, Object> elem) {
            if (elem == null) {
                return "";
            }
            String nev = elem.get("nev") != null ? String.valueOf(elem.get("nev")).trim() : "";
            String ertek = elem.get("ertek") != null ? String.valueOf(elem.get("ertek")).trim() : "";
            int tipus = elem.get("tipus") != null ? Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus"))) : 0;

            if (tipus == 4) {
                String byIkon = ikonEszkozNev(ertek);
                if (!byIkon.isEmpty()) {
                    return byIkon;
                }
                if (!nev.isEmpty() && !eszkozId(nev).isEmpty()) {
                    return nev;
                }
                return nev;
            }

            if (PlanWallRules.hasFalMeta(ertek)) {
                return nev;
            }
            if (!ertek.isEmpty()) {
                return ertek;
            }
            return nev;
        }

        void regisztralIkon(String ikon, String eszkozNev) {
            if (ikon == null || eszkozNev == null || ikon.isBlank() || eszkozNev.isBlank()) {
                return;
            }
            String nev = eszkozNev.trim();
            regisztralIkonKulcs(RajzKoltsegvetesService.ikonKulcs(ikon), nev);
            regisztralIkonKulcs(RajzKoltsegvetesService.ikonFajlNev(ikon), nev);
            String sanitized = MobileIconSync.sanitizeKey(ikon);
            if (!sanitized.isEmpty()) {
                regisztralIkonKulcs(sanitized.toLowerCase(), nev);
            }
        }

        private void regisztralIkonKulcs(String kulcs, String eszkozNev) {
            if (kulcs == null || kulcs.isEmpty() || eszkozNev == null || eszkozNev.isEmpty()) {
                return;
            }
            ikonKulcsToEszkozNev.putIfAbsent(kulcs, eszkozNev);
            if (kulcs.endsWith(".png")) {
                ikonKulcsToEszkozNev.putIfAbsent(kulcs.substring(0, kulcs.length() - 4), eszkozNev);
            }
        }

        public List<EszkozTermekSor> eszkozTermekek(String eszkozId) {
            if (eszkozId == null || eszkozId.isEmpty()) {
                return List.of();
            }
            return eszkozIdToTermekek.getOrDefault(eszkozId, List.of());
        }

        public TermekInfo termek(String termekId) {
            if (termekId == null) {
                return null;
            }
            return termekById.get(termekId);
        }

        /** Az eszköz anyaglistájában szerepel-e adott méretű szerelvénykeret (pl. „1-es szerelvénykeret”). */
        public boolean eszkozIgenyelKeretMeretet(String eszkozNev, int meret) {
            if (eszkozNev == null || eszkozNev.isBlank()) {
                return false;
            }
            String eszkozId = eszkozId(eszkozNev);
            if (eszkozId.isEmpty()) {
                return false;
            }
            Set<Integer> meretek = eszkozIdToKeretMeretek.get(eszkozId);
            if (meretek == null || meretek.isEmpty()) {
                return false;
            }
            int m = Math.max(1, Math.min(5, meret));
            return meretek.contains(m);
        }

        /** Az eszköz anyaglistájában szerepel-e legalább egy szerelvénykeret (1–5-ös). */
        public boolean eszkozIgenyelBarmilyenKeretet(String eszkozNev) {
            if (eszkozNev == null || eszkozNev.isBlank()) {
                return false;
            }
            String eszkozId = eszkozId(eszkozNev);
            if (eszkozId.isEmpty()) {
                return false;
            }
            Set<Integer> meretek = eszkozIdToKeretMeretek.get(eszkozId);
            return meretek != null && !meretek.isEmpty();
        }

        void regisztralKeretMeret(String eszkozId, int meret) {
            if (eszkozId == null || eszkozId.isBlank()) {
                return;
            }
            eszkozIdToKeretMeretek
                    .computeIfAbsent(eszkozId, k -> new HashSet<>())
                    .add(Math.max(1, Math.min(5, meret)));
        }

        private String ikonEszkozNev(String ikonRef) {
            if (ikonRef == null || ikonRef.isBlank()) {
                return "";
            }
            String[] probak = {
                RajzKoltsegvetesService.ikonKulcs(ikonRef),
                RajzKoltsegvetesService.ikonFajlNev(ikonRef),
                MobileIconSync.sanitizeKey(ikonRef).toLowerCase()
            };
            for (String kulcs : probak) {
                if (kulcs == null || kulcs.isEmpty()) {
                    continue;
                }
                String nev = ikonKulcsToEszkozNev.get(kulcs);
                if (nev != null && !nev.isEmpty()) {
                    return nev;
                }
                if (kulcs.endsWith(".png")) {
                    nev = ikonKulcsToEszkozNev.get(kulcs.substring(0, kulcs.length() - 4));
                    if (nev != null && !nev.isEmpty()) {
                        return nev;
                    }
                }
            }
            return "";
        }
    }

    public static final class AlaprajzCsoport {
        public int alaprajzId;
        public String fajlNev;
        public double marany;
        public final List<Integer> osszesRajzId = new ArrayList<>();
        public final List<Map<String, Object>> elemek = new ArrayList<>();
    }

    /** Kalkulált mennyiség egy rajzelemhez (egység + érték). */
    public static final class ElemMennyiseg {
        public final double mennyiseg;
        public final String egyseg;

        ElemMennyiseg(double mennyiseg, String egyseg) {
            this.mennyiseg = mennyiseg;
            this.egyseg = egyseg == null ? "db" : egyseg;
        }
    }

    /**
     * Költségvetésbe bevett eszköz: fal/vonal/téglalap/ikon (tipus 1–4).
     * Kihagyja a segédvonalakat, háttérréteget, szöveget, kapcsolatot és jelölőket.
     */
    public static boolean koltsegvetesEszkozElem(Map<String, Object> elem) {
        if (elem == null || elem.get("tipus") == null) {
            return false;
        }
        String ertek = elem.get("ertek") != null ? String.valueOf(elem.get("ertek")).trim() : "";
        if (PlanWallRules.hasFalMeta(ertek)) {
            return false;
        }
        int tipus = Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
        return tipus >= 1 && tipus <= 4;
    }

    /** Összefűzött mód: eszköztár-beli típusnév (pl. „Lámpa”, nem a rajzon átnevezett). */
    public static String koltsegvetesOsszefuzesKulcs(Map<String, Object> elem, AnyagCache cache) {
        if (cache == null) {
            return "";
        }
        return cache.eszkozNevFelold(elem);
    }

    /**
     * Megjelenítés panel: vonalaknál (tipus 1–2) előbb az eszköztárban szereplő {@code nev},
     * ne a rajzon eltárolt egyedi {@code ertek} (pl. hossz / címke), hogy a kábelek egy típus alá kerüljenek.
     */
    public static String megjelenitesEszkozKulcs(Map<String, Object> elem, AnyagCache cache) {
        if (elem == null || cache == null) {
            return "";
        }
        String nev = elem.get("nev") != null ? String.valueOf(elem.get("nev")).trim() : "";
        String ertek = elem.get("ertek") != null ? String.valueOf(elem.get("ertek")).trim() : "";
        int tipus = elem.get("tipus") != null ? Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus"))) : 0;

        if (tipus == 4) {
            return cache.eszkozNevFelold(elem);
        }
        if (PlanWallRules.hasFalMeta(ertek)) {
            return nev.isEmpty() ? ertek : nev;
        }
        if (tipus == 1 || tipus == 2) {
            if (!nev.isEmpty() && !cache.eszkozId(nev).isEmpty()) {
                return nev;
            }
            if (!ertek.isEmpty() && !cache.eszkozId(ertek).isEmpty()) {
                return ertek;
            }
        }
        return cache.eszkozNevFelold(elem);
    }

    /** Külön tételek mód: rajzon megjelenő elemnév. */
    public static String koltsegvetesRajzElemNev(Map<String, Object> elem) {
        if (elem == null) {
            return "";
        }
        String nev = elem.get("nev") != null ? String.valueOf(elem.get("nev")).trim() : "";
        if (!nev.isEmpty()) {
            return nev;
        }
        String ertek = elem.get("ertek") != null ? String.valueOf(elem.get("ertek")).trim() : "";
        return ertek;
    }

    public static String koltsegvetesEszkozKeresNev(Map<String, Object> elem, AnyagCache cache) {
        return koltsegvetesOsszefuzesKulcs(elem, cache);
    }

    private static String ikonKulcs(String ikon) {
        if (ikon == null) {
            return "";
        }
        String s = ikon.trim();
        if (s.regionMatches(true, 0, "file:", 0, 5)) {
            s = s.substring(5).trim();
        }
        return s.replace('\\', '/').toLowerCase();
    }

    private static String ikonFajlNev(String ikon) {
        String kulcs = ikonKulcs(ikon);
        if (kulcs.isEmpty()) {
            return "";
        }
        int slash = kulcs.lastIndexOf('/');
        return slash >= 0 ? kulcs.substring(slash + 1) : kulcs;
    }

    /**
     * Összefűzött módban: több eszköz nyomvonalának gyerek eleme (pl. kábel gégecső alatt).
     */
    public static boolean osszevontNyomvonalGyerek(Map<String, Object> elem,
            Map<Integer, Map<String, Object>> elemById) {
        if (elem == null || elemById == null) {
            return false;
        }
        int mappa = Funkciok.SzovegSzamma(String.valueOf(elem.get("mappa")));
        if (mappa <= 0) {
            return false;
        }
        Map<String, Object> parent = elemById.get(mappa);
        if (parent == null || !koltsegvetesEszkozElem(parent)) {
            return false;
        }
        int pTipus = Funkciok.SzovegSzamma(String.valueOf(parent.get("tipus")));
        return pTipus >= 1 && pTipus <= 3;
    }

    /**
     * Mappa-alá rendelt eszköz (pl. gégecső alatti kábel) – csak külön tételek módban fa-gyerek.
     */
    public static boolean gyerekEszkozElem(Map<String, Object> elem,
            Map<Integer, Map<String, Object>> elemById) {
        return osszevontNyomvonalGyerek(elem, elemById);
    }

    public static Map<Integer, Map<String, Object>> elemIndex(List<Map<String, Object>> elemek) {
        Map<Integer, Map<String, Object>> elemById = new HashMap<>();
        if (elemek == null) {
            return elemById;
        }
        for (Map<String, Object> elem : elemek) {
            if (elem == null || elem.get("id") == null) {
                continue;
            }
            int id = Funkciok.SzovegSzamma(String.valueOf(elem.get("id")));
            if (id > 0) {
                elemById.put(id, elem);
            }
        }
        return elemById;
    }

    public static Map<Integer, List<Map<String, Object>>> gyerekEszkozMap(
            List<Map<String, Object>> eszkozok, Map<Integer, Map<String, Object>> elemById) {
        Map<Integer, List<Map<String, Object>>> gyerekek = new HashMap<>();
        for (Map<String, Object> elem : eszkozok) {
            if (!gyerekEszkozElem(elem, elemById)) {
                continue;
            }
            int mappa = Funkciok.SzovegSzamma(String.valueOf(elem.get("mappa")));
            gyerekek.computeIfAbsent(mappa, k -> new ArrayList<>()).add(elem);
        }
        return gyerekek;
    }

    public static ElemMennyiseg szamolMennyiseg(Map<String, Object> elem, double marany) {
        if (elem == null) {
            return new ElemMennyiseg(0.0, "db");
        }
        int tipus = Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
        double belm = elem.get("belmagassag") != null
                ? Funkciok.SzovegDoublera(String.valueOf(elem.get("belmagassag"))) : 0.0;

        if (tipus == 1 || tipus == 2) {
            int ujX1 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("x1"))));
            int ujY1 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("y1"))));
            int ujX2 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("x2"))));
            int ujY2 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("y2"))));
            double hossza = vonalHossz(ujX1, ujX2, ujY1, ujY2) * marany;
            if (tipus == 1) {
                return new ElemMennyiseg((hossza / 100.0) * (belm / 100.0), "nm");
            }
            return new ElemMennyiseg(hossza, "cm");
        }
        if (tipus == 3) {
            int ujX1 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("x1"))));
            int ujY1 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("y1"))));
            int ujX2 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("x2"))));
            int ujY2 = (int) Math.round(Funkciok.SzovegSzamma(String.valueOf(elem.get("y2"))));
            double szelesseg = Math.abs(ujX2 - ujX1) * marany / 100.0;
            double magassag = Math.abs(ujY2 - ujY1) * marany / 100.0;
            return new ElemMennyiseg(szelesseg * magassag, "nm");
        }
        if (tipus == 4) {
            return new ElemMennyiseg(1.0, "db");
        }
        return new ElemMennyiseg(0.0, "db");
    }

    private static double vonalHossz(int x1, int x2, int y1, int y2) {
        int xnegyzet = (x2 - x1) * (x2 - x1);
        int ynegyzet = (y2 - y1) * (y2 - y1);
        return Math.sqrt(xnegyzet + ynegyzet);
    }

    private static volatile AnyagCache anyagCacheInstance;
    private static volatile long anyagCacheTimestampMs;
    private static final long ANYAG_CACHE_TTL_MS = 15000;

    /**
     * Anyag/termék katalógus betöltése – ez 4 teljes tábla-szken (eszkozok, termekek, eszkoz_termekek,
     * termek_arak), ami minden rajz-/falnézet-megnyitáskor és láthatóság-számításkor lefutott. A katalógus
     * munkamenet közben ritkán változik, ezért rövid TTL-es gyorsítótárral tartjuk.
     */
    public static AnyagCache betoltAnyagCache(Mysql mysql) {
        long now = System.currentTimeMillis();
        AnyagCache c = anyagCacheInstance;
        if (c != null && (now - anyagCacheTimestampMs) < ANYAG_CACHE_TTL_MS) {
            return c;
        }
        AnyagCache friss = betoltAnyagCacheNyers(mysql);
        anyagCacheInstance = friss;
        anyagCacheTimestampMs = now;
        return friss;
    }

    /** Katalógus szerkesztése után: a következő lekérés frissen tölt. */
    public static void invalidateAnyagCache() {
        anyagCacheInstance = null;
    }

    private static AnyagCache betoltAnyagCacheNyers(Mysql mysql) {
        mysql.ensureEszkozTermekEgyseg();
        AnyagCache cache = new AnyagCache();
        List<Map<String, Object>> eszkozok = mysql.lekerAdatok("eszkozok", List.of("id", "nev", "ikon"), "");
        for (Map<String, Object> row : eszkozok) {
            if (row.get("nev") != null && row.get("id") != null) {
                String eszkozNev = String.valueOf(row.get("nev")).trim();
                cache.eszkozNevToId.put(eszkozNev, String.valueOf(row.get("id")));
                if (row.get("ikon") != null) {
                    cache.regisztralIkon(String.valueOf(row.get("ikon")), eszkozNev);
                }
            }
        }
        List<Map<String, Object>> termekek = mysql.lekerAdatok(
                "termekek", List.of("id", "nev", "egyseg", "egyseg2", "atvalto"), "");
        for (Map<String, Object> row : termekek) {
            String id = String.valueOf(row.get("id"));
            cache.termekById.put(id, new TermekInfo(
                    String.valueOf(row.get("nev")),
                    String.valueOf(row.get("egyseg")),
                    row.get("egyseg2") == null ? "" : String.valueOf(row.get("egyseg2")),
                    Funkciok.SzovegDoublera(String.valueOf(row.get("atvalto"))),
                    0.0,
                    0.0));
        }
        List<Map<String, Object>> kapcsolatok = mysql.lekerAdatok(
                "eszkoz_termekek", List.of("eszkoz_id", "termek_id", "mennyiseg", "egyseg"), "");
        for (Map<String, Object> row : kapcsolatok) {
            String eszkozId = String.valueOf(row.get("eszkoz_id"));
            String termekId = String.valueOf(row.get("termek_id"));
            double menny = Funkciok.SzovegDoublera(String.valueOf(row.get("mennyiseg")));
            String egyseg = row.get("egyseg") == null ? null : String.valueOf(row.get("egyseg"));
            cache.eszkozIdToTermekek
                    .computeIfAbsent(eszkozId, k -> new ArrayList<>())
                    .add(new EszkozTermekSor(termekId, menny, egyseg));
            TermekInfo termek = cache.termekById.get(termekId);
            if (termek != null) {
                Integer keretMeret = keretMeretTermekNevbol(termek.nev);
                if (keretMeret != null) {
                    cache.regisztralKeretMeret(eszkozId, keretMeret);
                }
            }
        }
        List<Map<String, Object>> arak = mysql.lekerAdatok(
                "termek_arak", List.of("termekid", "netto_ar", "netto_ar2"), "WHERE netto_ar > '0'");
        for (Map<String, Object> row : arak) {
            String termekId = String.valueOf(row.get("termekid"));
            TermekInfo info = cache.termekById.get(termekId);
            if (info == null) {
                continue;
            }
            double ar = Funkciok.SzovegDoublera(String.valueOf(row.get("netto_ar")));
            double ar2 = Funkciok.SzovegDoublera(String.valueOf(row.get("netto_ar2")));
            if (ar > info.nettoAr) {
                cache.termekById.put(termekId, new TermekInfo(
                        info.nev, info.egyseg, info.egyseg2, info.atvalto, ar, ar2));
            }
        }
        return cache;
    }

    public static List<AlaprajzCsoport> betoltAlaprajzCsoportok(Mysql mysql, String munkaId) {
        mysql.ensureRajzFalNezetSchema();
        String escMunkaId = munkaId == null ? "" : munkaId.replace("'", "''");
        List<Map<String, Object>> rajzok = mysql.lekerAdatok(
                "rajzok",
                Arrays.asList("id", "fajl_nev", "marany", "nagyitas", "szemlelet_tipus", "alaprajz_id"),
                "WHERE munkaid='" + escMunkaId + "'");
        if (rajzok == null || rajzok.isEmpty()) {
            return List.of();
        }

        Map<Integer, AlaprajzCsoport> csoportByAlaprajzId = new HashMap<>();
        Map<Integer, Integer> rajzIdToAlaprajzId = new HashMap<>();
        List<Integer> osszesRajzIdLista = new ArrayList<>();

        for (Map<String, Object> rec : rajzok) {
            int rid = Funkciok.SzovegSzamma(String.valueOf(rec.get("id")));
            if (rid <= 0) {
                continue;
            }
            osszesRajzIdLista.add(rid);
            String tipus = rec.get("szemlelet_tipus") != null
                    ? String.valueOf(rec.get("szemlelet_tipus")).trim().toUpperCase() : "ALAPRAJZ";
            if (!"FALNEZET".equals(tipus) && !"SZEKRENY".equals(tipus)) {
                AlaprajzCsoport csoport = csoportByAlaprajzId.computeIfAbsent(rid, id -> {
                    AlaprajzCsoport uj = new AlaprajzCsoport();
                    uj.alaprajzId = id;
                    uj.fajlNev = rec.get("fajl_nev") != null ? String.valueOf(rec.get("fajl_nev")) : "";
                    uj.marany = szamoltMarany(rec);
                    return uj;
                });
                if (!csoport.osszesRajzId.contains(rid)) {
                    csoport.osszesRajzId.add(rid);
                }
                rajzIdToAlaprajzId.put(rid, rid);
            }
        }
        for (Map<String, Object> rec : rajzok) {
            int rid = Funkciok.SzovegSzamma(String.valueOf(rec.get("id")));
            if (rid <= 0) {
                continue;
            }
            String tipus = rec.get("szemlelet_tipus") != null
                    ? String.valueOf(rec.get("szemlelet_tipus")).trim().toUpperCase() : "ALAPRAJZ";
            if (!"FALNEZET".equals(tipus) && !"SZEKRENY".equals(tipus)) {
                continue;
            }
            int alaprajzId = Funkciok.SzovegSzamma(String.valueOf(rec.get("alaprajz_id")));
            if (alaprajzId <= 0) {
                continue;
            }
            AlaprajzCsoport csoport = csoportByAlaprajzId.get(alaprajzId);
            if (csoport == null) {
                csoport = new AlaprajzCsoport();
                csoport.alaprajzId = alaprajzId;
                csoport.fajlNev = mysql.Leker("rajzok", "fajl_nev", "WHERE id='" + alaprajzId + "'");
                if (csoport.fajlNev == null) {
                    csoport.fajlNev = "Alaprajz #" + alaprajzId;
                }
                Map<String, Object> alapRec = null;
                for (Map<String, Object> r : rajzok) {
                    if (Funkciok.SzovegSzamma(String.valueOf(r.get("id"))) == alaprajzId) {
                        alapRec = r;
                        break;
                    }
                }
                csoport.marany = alapRec != null ? szamoltMarany(alapRec) : 0.0;
                csoportByAlaprajzId.put(alaprajzId, csoport);
            }
            if (!csoport.osszesRajzId.contains(rid)) {
                csoport.osszesRajzId.add(rid);
            }
            if (!csoport.osszesRajzId.contains(alaprajzId)) {
                csoport.osszesRajzId.add(alaprajzId);
            }
            rajzIdToAlaprajzId.put(rid, alaprajzId);
        }

        if (osszesRajzIdLista.isEmpty()) {
            return List.of();
        }

        String inLista = inLista(osszesRajzIdLista);
        List<Map<String, Object>> elemek = mysql.lekerAdatok(
                "rajzelem",
                Arrays.asList("id", "rajzid", "ertek", "nev", "tipus", "belmagassag", "x1", "y1", "x2", "y2", "mappa"),
                "WHERE rajzid IN (" + inLista + ") ORDER BY rajzid, ertek DESC");

        for (Map<String, Object> elem : elemek) {
            int rajzId = Funkciok.SzovegSzamma(String.valueOf(elem.get("rajzid")));
            Integer alaprajzId = rajzIdToAlaprajzId.get(rajzId);
            if (alaprajzId == null) {
                continue;
            }
            AlaprajzCsoport csoport = csoportByAlaprajzId.get(alaprajzId);
            if (csoport != null) {
                csoport.elemek.add(elem);
            }
        }

        // Minden SZEKRENY rajzhoz egy szekrénydoboz tétel a szülő alaprajz csoportjába.
        for (Map<String, Object> rec : rajzok) {
            String tipus = rec.get("szemlelet_tipus") != null
                    ? String.valueOf(rec.get("szemlelet_tipus")).trim().toUpperCase() : "ALAPRAJZ";
            if (!"SZEKRENY".equals(tipus)) {
                continue;
            }
            int szekrenyRajzId = Funkciok.SzovegSzamma(String.valueOf(rec.get("id")));
            int alaprajzId = Funkciok.SzovegSzamma(String.valueOf(rec.get("alaprajz_id")));
            AlaprajzCsoport csoport = csoportByAlaprajzId.get(alaprajzId);
            if (csoport == null) {
                continue;
            }
            Map<String, Object> doboz = new HashMap<>();
            doboz.put("id", -1000 - szekrenyRajzId);
            doboz.put("rajzid", szekrenyRajzId);
            doboz.put("tipus", "4");
            doboz.put("nev", "Lakáselosztó szekrény (doboz)");
            doboz.put("ertek", "");
            doboz.put("belmagassag", "0");
            doboz.put("x1", "0");
            doboz.put("y1", "0");
            doboz.put("x2", "1");
            doboz.put("y2", "1");
            doboz.put("mappa", "0");
            csoport.elemek.add(doboz);
        }

        List<AlaprajzCsoport> eredmeny = new ArrayList<>();
        for (AlaprajzCsoport csoport : csoportByAlaprajzId.values()) {
            if (!csoport.elemek.isEmpty()) {
                eredmeny.add(csoport);
            }
        }
        eredmeny.sort((a, b) -> a.fajlNev.compareToIgnoreCase(b.fajlNev));
        return eredmeny;
    }

    /**
     * Sorolt csoportok → N-es keret (ha van bármilyen keret az eszköz anyaglistájában);
     * önálló ikonok → 1-es keret, ha az anyaglistában szerepel az 1-es szerelvénykeret.
     */
    public static Map<Integer, Integer> szamolKeretDarabok(List<Map<String, Object>> elemek, AnyagCache cache) {
        Map<Integer, Integer> darab = new HashMap<>();
        if (elemek == null || elemek.isEmpty() || cache == null) {
            return darab;
        }
        Set<Integer> soroltCsoportIds = new HashSet<>();
        for (Map<String, Object> elem : elemek) {
            int tipus = Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
            String ertek = elem.get("ertek") != null ? String.valueOf(elem.get("ertek")) : "";
            if (tipus == 0 && SoroltCsoportService.isSoroltCsoportErtek(ertek)) {
                int id = Funkciok.SzovegSzamma(String.valueOf(elem.get("id")));
                if (id > 0) {
                    soroltCsoportIds.add(id);
                }
                SoroltCsoportService.CsoportMeta meta = SoroltCsoportService.parseCsoportMeta(ertek);
                if (meta != null && csoportIgenyelKeretet(elemek, id, cache)) {
                    darab.merge(meta.meret, 1, Integer::sum);
                }
            }
        }
        for (Map<String, Object> elem : elemek) {
            int tipus = Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
            if (tipus != 4 || !koltsegvetesEszkozElem(elem)) {
                continue;
            }
            int mappa = Funkciok.SzovegSzamma(String.valueOf(elem.get("mappa")));
            if (mappa > 0 && soroltCsoportIds.contains(mappa)) {
                continue;
            }
            String eszkozNev = cache.eszkozNevFelold(elem);
            if (cache.eszkozIgenyelKeretMeretet(eszkozNev, 1)) {
                darab.merge(1, 1, Integer::sum);
            }
        }
        return darab;
    }

    private static boolean csoportIgenyelKeretet(List<Map<String, Object>> elemek, int csoportId,
            AnyagCache cache) {
        if (csoportId <= 0) {
            return false;
        }
        for (Map<String, Object> elem : elemek) {
            if (Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus"))) != 4) {
                continue;
            }
            if (Funkciok.SzovegSzamma(String.valueOf(elem.get("mappa"))) != csoportId) {
                continue;
            }
            String eszkozNev = cache.eszkozNevFelold(elem);
            if (cache.eszkozIgenyelBarmilyenKeretet(eszkozNev)) {
                return true;
            }
        }
        return false;
    }

    private static Integer keretMeretTermekNevbol(String termekNev) {
        if (termekNev == null || termekNev.isBlank()) {
            return null;
        }
        for (int i = 1; i <= 5; i++) {
            if (SoroltCsoportService.keretEszkozNev(i).equalsIgnoreCase(termekNev.trim())) {
                return i;
            }
        }
        return null;
    }

    private static double szamoltMarany(Map<String, Object> rajzRec) {
        double maranyS = Funkciok.SzovegDoublera(String.valueOf(rajzRec.get("marany")));
        if (maranyS == 0.0) {
            return 0.0;
        }
        double nagyitas = Funkciok.SzovegDoublera(String.valueOf(rajzRec.get("nagyitas")));
        return maranyS * (nagyitas / 100.0);
    }

    private static String inLista(List<Integer> ids) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(ids.get(i));
        }
        return sb.toString();
    }
}
