package RajzKezeles;

import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Szerelvények → induló nyomvonal-csoportok (helyiség / táp nélkül; internet kimarad).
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
            if (InternetAljzatNyomvonalService.isInternetAljzat(c.cimke, c.cimke)) {
                continue;
            }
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
            String kulcs = "h" + Math.max(0, c.helyisegId) + "-" + csoportOsztaly
                    + (kor > 0 ? "-k" + kor : "");
            NyomvonalCsoport g = map.get(kulcs);
            if (g == null) {
                g = new NyomvonalCsoport(kulcs, csoportCim(c, csoportOsztaly, kor, terv),
                        csoportOsztaly, Math.max(0, c.helyisegId), kor);
                g.szabalyCsoportKulcs = csoportOsztaly == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "vilagitas";
                g.tapMod = NyomvonalTapMod.NINCS;
                map.put(kulcs, g);
            }
            g.csomopontok.add(c);
        }
        Map<Integer, String> korCimke = aramkorCimkek(mysql, alaprajzId);
        terv.aramkorCimkek.clear();
        terv.aramkorCimkek.putAll(korCimke);
        for (NyomvonalCsoport g : map.values()) {
            g.hub = valasszHubot(g, dobozok, terv);
            if (g.hub == null) {
                g.javasoltKotodoboz = "Nincs kötődoboz a közelben — válassz hubot a csoportnál.";
            }
            g.tapMod = NyomvonalTapMod.NINCS;
            g.cimke = csoportCimFriss(g, terv, korCimke);
            terv.csoportok.add(g);
        }
        terv.csoportok.sort((a, b) -> a.cimke.compareToIgnoreCase(b.cimke));
    }

    private static NyomvonalCsomopont valasszHubot(NyomvonalCsoport g, List<NyomvonalCsomopont> dobozok,
            NyomvonalTerv terv) {
        NyomvonalCsomopont best = null;
        double bestD = Double.POSITIVE_INFINITY;
        for (NyomvonalCsomopont d : dobozok) {
            if (g.helyisegId > 0 && d.helyisegId > 0 && d.helyisegId != g.helyisegId) {
                continue;
            }
            double dcm = tavCsoporthoz(g, d, terv.graf);
            if (dcm < bestD) {
                bestD = dcm;
                best = d;
            }
        }
        if (best != null && (g.helyisegId <= 0 || best.helyisegId == g.helyisegId || bestD < 180)) {
            return best;
        }
        best = null;
        bestD = Double.POSITIVE_INFINITY;
        for (NyomvonalCsomopont d : dobozok) {
            double dcm = tavCsoporthoz(g, d, terv.graf);
            if (dcm < bestD) {
                bestD = dcm;
                best = d;
            }
        }
        return bestD < 180 ? best : null;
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

    private static String csoportCimFriss(NyomvonalCsoport g, NyomvonalTerv terv, Map<Integer, String> korCimke) {
        String tipus = g.osztaly == SzerelvenyOsztaly.DUGALJ ? "Dugaljak"
                : (g.osztaly == SzerelvenyOsztaly.KAPCSOLÓ ? "Világítás" : "Csoport");
        String szoba = helyisegNev(terv, g.helyisegId);
        String kor = korCimke.getOrDefault(g.aramkorId, "");
        StringBuilder sb = new StringBuilder();
        if (!szoba.isBlank()) {
            sb.append(szoba).append(" · ");
        }
        sb.append(tipus);
        if (!kor.isBlank()) {
            sb.append(" · ").append(kor);
        } else if (g.csomopontok.size() == 1) {
            sb.append(" · ").append(g.csomopontok.get(0).rovidNev());
        } else {
            sb.append(" (").append(g.csomopontok.size()).append(")");
        }
        return sb.toString();
    }

    private static String csoportCim(NyomvonalCsomopont c, SzerelvenyOsztaly o, int kor, NyomvonalTerv terv) {
        String tipus = o == SzerelvenyOsztaly.DUGALJ ? "Dugaljak" : "Világítás";
        String szoba = helyisegNev(terv, c.helyisegId);
        if (!szoba.isBlank()) {
            return szoba + " · " + tipus;
        }
        return tipus + (kor > 0 ? " · áramkör #" + kor : "");
    }

    private static String helyisegNev(NyomvonalTerv terv, int helyisegId) {
        if (helyisegId <= 0) {
            return "";
        }
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, helyisegId);
        return h != null && h.nev != null ? h.nev.trim() : "";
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
            m.put(korId, nev + (sorszam > 0 ? " " + sorszam + "." : ""));
        }
        return m;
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
