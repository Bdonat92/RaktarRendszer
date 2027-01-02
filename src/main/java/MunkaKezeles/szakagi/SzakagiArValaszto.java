package MunkaKezeles.szakagi;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Árválasztás a független anyagtörzsben.
 * Szabály: kézi ár, ha van; különben azonos egységű, legutóbbi megbízható nettó internetes ár.
 * Az internetes frissítés a kézi árat nem írja felül.
 */
public final class SzakagiArValaszto {

    public static final String SZABALY =
            "Azonos anyag, azonos egység: ha van kézi ár, az érvényes; különben a rögzített nyilvános forrás legutóbbi megbízható nettó ára. Listás oldalon csak a megnevezett termék ára írható.";

    private SzakagiArValaszto() {
    }

    /** Árak anyagazonosító szerint, a bemeneti sorrend megtartásával. */
    public static Map<Integer, List<SzakagiAnyagAr>> csoportosit(List<SzakagiAnyagAr> arak) {
        Map<Integer, List<SzakagiAnyagAr>> ki = new LinkedHashMap<>();
        if (arak == null) {
            return ki;
        }
        for (SzakagiAnyagAr ar : arak) {
            if (ar == null) {
                continue;
            }
            ki.computeIfAbsent(ar.anyagId, k -> new ArrayList<>()).add(ar);
        }
        return ki;
    }

    public static SzakagiAnyagAr valaszt(List<SzakagiAnyagAr> arak, String kertEgyseg) {
        if (arak == null || arak.isEmpty()) {
            return null;
        }
        SzakagiAnyagAr kezi = null;
        List<SzakagiAnyagAr> internet = new ArrayList<>();
        for (SzakagiAnyagAr ar : arak) {
            if (ar == null || !ar.aktiv || !ar.vanAr()) {
                continue;
            }
            if (!egysegIllik(ar.egyseg, kertEgyseg)) {
                continue;
            }
            if (ar.kezi) {
                if (kezi == null || kesobbi(ar, kezi)) {
                    kezi = ar;
                }
            } else if (ar.internetes) {
                internet.add(ar);
            }
        }
        if (kezi != null) {
            return kezi;
        }
        if (internet.isEmpty()) {
            return null;
        }
        internet.sort(Comparator
                .comparing((SzakagiAnyagAr a) -> a.lekeresIdeje == null ? LocalDateTime.MIN : a.lekeresIdeje)
                .reversed()
                .thenComparingInt(a -> a.id));
        return internet.get(0);
    }

    /** Internetes frissítés csak akkor írhat, ha nincs érvényes kézi ár. */
    public static boolean internetesFrissitesIrhat(List<SzakagiAnyagAr> meglevo) {
        if (meglevo == null) {
            return true;
        }
        for (SzakagiAnyagAr ar : meglevo) {
            if (ar != null && ar.aktiv && ar.kezi && ar.vanAr()) {
                return false;
            }
        }
        return true;
    }

    public static boolean egysegIllik(String arEgyseg, String kertEgyseg) {
        String a = kulcs(arEgyseg);
        String k = kulcs(kertEgyseg);
        if (k.isEmpty()) {
            return true;
        }
        if (a.isEmpty()) {
            return true;
        }
        return a.equals(k);
    }

    private static boolean kesobbi(SzakagiAnyagAr a, SzakagiAnyagAr b) {
        LocalDateTime ai = a.lekeresIdeje == null ? LocalDateTime.MIN : a.lekeresIdeje;
        LocalDateTime bi = b.lekeresIdeje == null ? LocalDateTime.MIN : b.lekeresIdeje;
        int cmp = ai.compareTo(bi);
        if (cmp != 0) {
            return cmp > 0;
        }
        return a.id >= b.id;
    }

    private static String kulcs(String egyseg) {
        if (egyseg == null) {
            return "";
        }
        String k = egyseg.trim().toLowerCase();
        if ("m³".equals(k)) {
            return "m3";
        }
        if ("m²".equals(k)) {
            return "m2";
        }
        if ("t".equals(k) || "to".equals(k) || "tonna".equals(k)) {
            return "t";
        }
        return k;
    }
}
