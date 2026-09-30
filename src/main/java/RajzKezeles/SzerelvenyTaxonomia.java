package RajzKezeles;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Név / ikon / típus → {@link SzerelvenyOsztaly}.
 */
public final class SzerelvenyTaxonomia {

    private static final Pattern DOBOZ_NEM_SZEKRENY = Pattern.compile(
            "(kotodoboz|koto.?doboz|kotesdoboz|kotes.?doboz|jkd|osszekotodoboz|sullyesztett.?doboz"
                    + "|elosztodoboz|falidoboz|szerelodoboz|k.?doboz|\\bdoboz\\b|\\bkd\\b|junction)");
    private static final Pattern SZEKRENY = Pattern.compile("szekreny|lakaseloszto");

    private SzerelvenyTaxonomia() {
    }

    public static SzerelvenyOsztaly osztalyoz(String nev, String tipusNev, String ikonRef) {
        if (SzekrenyService.isSzekrenyIkon(nev, tipusNev)
                || SzekrenyService.isSzekrenyIkon(nev, ikonRef)
                || SZEKRENY.matcher(norm(nev) + " " + norm(tipusNev) + " " + norm(ikonRef)).find()) {
            return SzerelvenyOsztaly.ELÓSZTÓ;
        }
        String n = norm(nev) + " " + norm(tipusNev) + " " + norm(ikonRef);
        if (DOBOZ_NEM_SZEKRENY.matcher(n).find()) {
            return SzerelvenyOsztaly.KÖTŐDOBOZ;
        }
        if (talalat(n, "dugalj", "dugasz", "konnektor", "socket", "schuko", "csatlakozoaljzat",
                "aljzat", "2p+f", "2p f")) {
            return SzerelvenyOsztaly.DUGALJ;
        }
        if (talalat(n, "lampa", "vilagit", "mennyezeti", "falikar", "csillar", "spot",
                "downlight", "e27", "gu10", "arnyek")) {
            return SzerelvenyOsztaly.LÁMPA;
        }
        if (talalat(n, "101", "102", "kapcsolo", "valto", "valt", "keresztkapcsol", "nyomogomb", "6os")) {
            return SzerelvenyOsztaly.KAPCSOLÓ;
        }
        return SzerelvenyOsztaly.EGYEB;
    }

    public static SzerelvenyOsztaly osztalyoz(RajzElem elem) {
        if (elem == null) {
            return SzerelvenyOsztaly.EGYEB;
        }
        return osztalyoz(elem.nev, elem.Tipus_nev, elem.Tipus_nev);
    }

    public static SzerelvenyOsztaly osztalyoz(FalSzinkronJelolo jel) {
        if (jel == null) {
            return SzerelvenyOsztaly.EGYEB;
        }
        return osztalyoz(jel.cimke, jel.iconRef, jel.iconRef);
    }

    public static String rovidNev(SzerelvenyOsztaly o, String cimke) {
        String c = cimke == null || cimke.isBlank() ? "" : cimke.trim();
        return switch (o) {
            case DUGALJ -> c.isEmpty() ? "dugalj" : "dugalj (" + rovidit(c) + ")";
            case KAPCSOLÓ -> c.isEmpty() ? "kapcsoló" : "kapcsoló (" + rovidit(c) + ")";
            case LÁMPA -> c.isEmpty() ? "lámpa" : "lámpa (" + rovidit(c) + ")";
            case KÖTŐDOBOZ -> c.isEmpty() ? "kötődoboz" : "kötődoboz (" + rovidit(c) + ")";
            case ELÓSZTÓ -> c.isEmpty() ? "lakáselosztó" : "lakáselosztó (" + rovidit(c) + ")";
            default -> c.isEmpty() ? "szerelvény" : rovidit(c);
        };
    }

    private static String rovidit(String c) {
        return c.length() > 22 ? c.substring(0, 20) + "…" : c;
    }

    private static String norm(String s) {
        if (s == null) {
            return "";
        }
        String t = s.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('é', 'e').replace('í', 'i')
                .replace('ó', 'o').replace('ö', 'o').replace('ő', 'o')
                .replace('ú', 'u').replace('ü', 'u').replace('ű', 'u');
        int slash = Math.max(t.lastIndexOf('/'), t.lastIndexOf('\\'));
        if (slash >= 0 && slash + 1 < t.length()) {
            t = t.substring(slash + 1);
        }
        int dot = t.lastIndexOf('.');
        if (dot > 0) {
            t = t.substring(0, dot) + " " + t.substring(dot + 1);
        }
        return t.replace('_', ' ').replace('-', ' ');
    }

    private static boolean talalat(String hay, String... needles) {
        for (String n : needles) {
            if (n != null && !n.isEmpty() && hay.contains(norm(n))) {
                return true;
            }
        }
        return false;
    }
}
