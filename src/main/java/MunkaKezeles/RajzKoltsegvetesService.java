package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import RajzKezeles.SoroltCsoportService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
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
        public final double nettoAr;

        TermekInfo(String nev, String egyseg, double nettoAr) {
            this.nev = nev == null ? "" : nev;
            this.egyseg = egyseg == null ? "db" : egyseg;
            this.nettoAr = nettoAr;
        }
    }

    public static final class EszkozTermekSor {
        public final String termekId;
        public final double mennyiseg;

        EszkozTermekSor(String termekId, double mennyiseg) {
            this.termekId = termekId;
            this.mennyiseg = mennyiseg;
        }
    }

    public static final class AnyagCache {
        private final Map<String, String> eszkozNevToId = new HashMap<>();
        private final Map<String, List<EszkozTermekSor>> eszkozIdToTermekek = new HashMap<>();
        private final Map<String, TermekInfo> termekById = new HashMap<>();

        public String eszkozId(String nev) {
            if (nev == null) {
                return "";
            }
            return eszkozNevToId.getOrDefault(nev, "");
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
    }

    public static final class AlaprajzCsoport {
        public int alaprajzId;
        public String fajlNev;
        public double marany;
        public final List<Integer> osszesRajzId = new ArrayList<>();
        public final List<Map<String, Object>> elemek = new ArrayList<>();
    }

    public static AnyagCache betoltAnyagCache(Mysql mysql) {
        AnyagCache cache = new AnyagCache();
        List<Map<String, Object>> eszkozok = mysql.lekerAdatok("eszkozok", List.of("id", "nev"), "");
        for (Map<String, Object> row : eszkozok) {
            if (row.get("nev") != null && row.get("id") != null) {
                cache.eszkozNevToId.put(String.valueOf(row.get("nev")), String.valueOf(row.get("id")));
            }
        }
        List<Map<String, Object>> kapcsolatok = mysql.lekerAdatok(
                "eszkoz_termekek", List.of("eszkoz_id", "termek_id", "mennyiseg"), "");
        for (Map<String, Object> row : kapcsolatok) {
            String eszkozId = String.valueOf(row.get("eszkoz_id"));
            String termekId = String.valueOf(row.get("termek_id"));
            double menny = Funkciok.SzovegDoublera(String.valueOf(row.get("mennyiseg")));
            cache.eszkozIdToTermekek
                    .computeIfAbsent(eszkozId, k -> new ArrayList<>())
                    .add(new EszkozTermekSor(termekId, menny));
        }
        List<Map<String, Object>> termekek = mysql.lekerAdatok("termekek", List.of("id", "nev", "egyseg"), "");
        for (Map<String, Object> row : termekek) {
            String id = String.valueOf(row.get("id"));
            cache.termekById.put(id, new TermekInfo(
                    String.valueOf(row.get("nev")),
                    String.valueOf(row.get("egyseg")),
                    0.0));
        }
        List<Map<String, Object>> arak = mysql.lekerAdatok(
                "termek_arak", List.of("termekid", "netto_ar"), "WHERE netto_ar > '0'");
        for (Map<String, Object> row : arak) {
            String termekId = String.valueOf(row.get("termekid"));
            TermekInfo info = cache.termekById.get(termekId);
            if (info == null) {
                continue;
            }
            double ar = Funkciok.SzovegDoublera(String.valueOf(row.get("netto_ar")));
            if (ar > info.nettoAr) {
                cache.termekById.put(termekId, new TermekInfo(info.nev, info.egyseg, ar));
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
            if (!"FALNEZET".equals(tipus)) {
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
            if (!"FALNEZET".equals(tipus)) {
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
     * Sorolt csoportok → N-es keret; önálló ikonok (nem sorolt mappában) → 1-es keret.
     */
    public static Map<Integer, Integer> szamolKeretDarabok(List<Map<String, Object>> elemek) {
        Map<Integer, Integer> darab = new HashMap<>();
        if (elemek == null || elemek.isEmpty()) {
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
                if (meta != null) {
                    darab.merge(meta.meret, 1, Integer::sum);
                }
            }
        }
        for (Map<String, Object> elem : elemek) {
            int tipus = Funkciok.SzovegSzamma(String.valueOf(elem.get("tipus")));
            if (tipus != 4) {
                continue;
            }
            int mappa = Funkciok.SzovegSzamma(String.valueOf(elem.get("mappa")));
            if (mappa > 0 && soroltCsoportIds.contains(mappa)) {
                continue;
            }
            darab.merge(1, 1, Integer::sum);
        }
        return darab;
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
