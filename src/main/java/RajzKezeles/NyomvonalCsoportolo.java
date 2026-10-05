package RajzKezeles;

import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Áramkör + helyiség + típus → logikai nyomvonal-csoport.
 */
public final class NyomvonalCsoportolo {

    private NyomvonalCsoportolo() {
    }

    public static void csoportosit(NyomvonalTerv terv, Mysql mysql, int alaprajzId) {
        Map<Integer, Integer> elemToKor = elemAramkorMap(mysql, alaprajzId);
        Map<String, NyomvonalCsoport> map = new HashMap<>();
        List<NyomvonalCsomopont> dobozok = new ArrayList<>();

        for (NyomvonalCsomopont c : terv.osszesCsomopont) {
            int kor = elemToKor.getOrDefault(c.falNezetElemId, 0);
            c.aramkorId = kor;
            if (c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
                dobozok.add(c);
                continue;
            }
            if (c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ || c.osztaly == SzerelvenyOsztaly.EGYEB) {
                continue;
            }
            SzerelvenyOsztaly csoportOsztaly = (c.osztaly == SzerelvenyOsztaly.KAPCSOLÓ
                    || c.osztaly == SzerelvenyOsztaly.LÁMPA)
                    ? SzerelvenyOsztaly.KAPCSOLÓ
                    : c.osztaly;
            String kulcs = kor > 0
                    ? "k" + kor + "-" + csoportOsztaly
                    : "h" + c.helyisegId + "-" + csoportOsztaly;
            NyomvonalCsoport g = map.get(kulcs);
            if (g == null) {
                String cim = csoportCim(c, csoportOsztaly, kor, terv);
                g = new NyomvonalCsoport(kulcs, cim, csoportOsztaly, c.helyisegId, kor);
                g.szabalyCsoportKulcs = csoportOsztaly == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "vilagitas";
                map.put(kulcs, g);
            }
            g.csomopontok.add(c);
        }
        Map<Integer, String> korCimke = aramkorCimkek(mysql, alaprajzId);
        for (NyomvonalCsoport g : map.values()) {
            g.hub = valasszHubot(g, dobozok, terv);
            if (g.hub == null) {
                g.javasoltKotodoboz = "Nincs felismert kötődoboz a helyiségben — tedd falra, vagy nevezd kötődoboznak.";
            }
            terv.csoportok.add(g);
        }
        nevezzHelyisegeket(terv, korCimke);
        for (NyomvonalCsoport g : terv.csoportok) {
            g.cimke = csoportCimFriss(g, terv, korCimke);
        }
        terv.csoportok.sort((a, b) -> a.cimke.compareToIgnoreCase(b.cimke));
    }

    private static NyomvonalCsomopont valasszHubot(NyomvonalCsoport g, List<NyomvonalCsomopont> dobozok,
            NyomvonalTerv terv) {
        NyomvonalCsomopont best = null;
        double bestD = Double.POSITIVE_INFINITY;
        Helyiseg szoba = HelyisegFelismero.byId(terv.helyisegek, g.helyisegId);
        for (NyomvonalCsomopont d : dobozok) {
            boolean ugyanaz = d.helyisegId == g.helyisegId;
            boolean kozosFal = szoba != null && szoba.falElemIdk.contains(d.falElemId);
            if (!ugyanaz && !kozosFal) {
                continue;
            }
            double dcm = tavCsoporthoz(g, d, terv.graf);
            if (dcm < bestD) {
                bestD = dcm;
                best = d;
            }
        }
        if (best != null) {
            return best;
        }
        for (NyomvonalCsomopont d : dobozok) {
            double dcm = tavCsoporthoz(g, d, terv.graf);
            if (dcm < bestD) {
                bestD = dcm;
                best = d;
            }
        }
        return bestD < 800 ? best : null;
    }

    private static double tavCsoporthoz(NyomvonalCsoport g, NyomvonalCsomopont d, FalMentiGraf graf) {
        if (g.csomopontok.isEmpty()) {
            return Double.POSITIVE_INFINITY;
        }
        double min = Double.POSITIVE_INFINITY;
        for (NyomvonalCsomopont c : g.csomopontok) {
            double t = graf != null
                    ? graf.tavolsagCm(d.falElemId, d.alongCm, c.falElemId, c.alongCm)
                    : Math.hypot(d.logX - c.logX, d.logY - c.logY);
            if (t < min) {
                min = t;
            }
        }
        return min;
    }

    private static void nevezzHelyisegeket(NyomvonalTerv terv, Map<Integer, String> korCimke) {
        for (Helyiseg h : terv.helyisegek) {
            java.util.LinkedHashSet<String> nevek = new java.util.LinkedHashSet<>();
            for (NyomvonalCsomopont c : terv.osszesCsomopont) {
                if (c.helyisegId != h.id) {
                    continue;
                }
                String n = korCimke.get(c.aramkorId);
                if (n != null && !n.isBlank()) {
                    nevek.add(n);
                }
            }
            for (NyomvonalCsoport g : terv.csoportok) {
                if (g.helyisegId != h.id) {
                    continue;
                }
                String n = korCimke.get(g.aramkorId);
                if (n != null && !n.isBlank()) {
                    nevek.add(n);
                }
                if (g.hub != null) {
                    String hn = korCimke.get(g.hub.aramkorId);
                    if (hn != null && !hn.isBlank()) {
                        nevek.add(hn);
                    }
                }
            }
            if (!nevek.isEmpty()) {
                h.nev = String.join(" + ", nevek);
            }
        }
    }

    private static String csoportCimFriss(NyomvonalCsoport g, NyomvonalTerv terv, Map<Integer, String> korCimke) {
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, g.helyisegId);
        String szoba = h != null ? h.nev : "Helyiség";
        String tipus = g.osztaly == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "világítás";
        String kor = korCimke.getOrDefault(g.aramkorId, "");
        if (!kor.isBlank() && !szoba.contains(kor)) {
            return szoba + " · " + tipus + " · " + kor;
        }
        return szoba + " · " + tipus;
    }

    private static Map<Integer, String> aramkorCimkek(Mysql mysql, int alaprajzId) {
        Map<Integer, String> m = new HashMap<>();
        if (mysql == null || alaprajzId <= 0) {
            return m;
        }
        List<Map<String, Object>> korok = mysql.aramkorokAlaprajzhoz(alaprajzId);
        if (korok == null) {
            return m;
        }
        for (Map<String, Object> k : korok) {
            Object idObj = k.get("id");
            int korId = idObj instanceof Number n ? n.intValue() : 0;
            if (korId <= 0) {
                continue;
            }
            String nev = k.get("nev") != null ? String.valueOf(k.get("nev")).trim() : "";
            int sorszam = 0;
            Object so = k.get("sorszam");
            if (so instanceof Number n) {
                sorszam = n.intValue();
            }
            if (nev.isBlank()) {
                nev = "Áramkör";
            }
            m.put(korId, nev + " " + (sorszam > 0 ? sorszam : 1) + ". kismegszakító");
        }
        return m;
    }

    private static String csoportCim(NyomvonalCsomopont c, SzerelvenyOsztaly o, int kor, NyomvonalTerv terv) {
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, c.helyisegId);
        String szoba = h != null ? h.nev : "Helyiség";
        String tipus = o == SzerelvenyOsztaly.DUGALJ ? "dugalj-lánc" : "világítás (kapcsoló–lámpa)";
        if (kor > 0) {
            return szoba + " · " + tipus + " · áramkör #" + kor;
        }
        return szoba + " · " + tipus;
    }

    private static Map<Integer, Integer> elemAramkorMap(Mysql mysql, int alaprajzId) {
        Map<Integer, Integer> m = new HashMap<>();
        if (mysql == null || alaprajzId <= 0) {
            return m;
        }
        List<Map<String, Object>> korok = mysql.aramkorokAlaprajzhoz(alaprajzId);
        if (korok == null) {
            return m;
        }
        for (Map<String, Object> k : korok) {
            Object idObj = k.get("id");
            int korId = idObj instanceof Number n ? n.intValue() : 0;
            if (korId <= 0) {
                continue;
            }
            for (int elemId : mysql.aramkorElemek(korId)) {
                m.put(elemId, korId);
            }
        }
        return m;
    }
}
