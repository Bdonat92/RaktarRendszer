package RajzKezeles;

import FoSzal.Mysql;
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
        Map<Integer, NyomvonalCsomopont> hubBySzoba = new HashMap<>();

        for (NyomvonalCsomopont c : terv.osszesCsomopont) {
            if (c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
                hubBySzoba.putIfAbsent(c.helyisegId, c);
                continue;
            }
            if (c.osztaly == SzerelvenyOsztaly.EGYEB) {
                continue;
            }
            int kor = elemToKor.getOrDefault(c.falNezetElemId, 0);
            c.aramkorId = kor;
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
                map.put(kulcs, g);
            }
            g.csomopontok.add(c);
        }
        for (NyomvonalCsoport g : map.values()) {
            NyomvonalCsomopont hub = hubBySzoba.get(g.helyisegId);
            g.hub = hub;
            if (hub == null) {
                g.javasoltKotodoboz = "Javasolt kötődoboz (ajtó felőli fal, ~230 cm)";
            }
            terv.csoportok.add(g);
        }
        terv.csoportok.sort((a, b) -> a.cimke.compareToIgnoreCase(b.cimke));
    }

    private static String csoportCim(NyomvonalCsomopont c, SzerelvenyOsztaly o, int kor, NyomvonalTerv terv) {
        Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, c.helyisegId);
        String szoba = h != null ? h.nev : "Helyiség";
        String tipus = o == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "világítás";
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
