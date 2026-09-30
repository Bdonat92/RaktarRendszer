package RajzKezeles;

import java.util.Locale;

/**
 * Név / ikon / típus → {@link SzerelvenyOsztaly}.
 */
public final class SzerelvenyTaxonomia {

    private SzerelvenyTaxonomia() {
    }

    public static SzerelvenyOsztaly osztalyoz(String nev, String tipusNev, String ikonRef) {
        String n = norm(nev) + " " + norm(tipusNev) + " " + norm(ikonRef);
        if (talalat(n, "kotodoboz", "kötődoboz", "kotodobo", "jkd", "kötő doboz", "junction")) {
            return SzerelvenyOsztaly.KÖTŐDOBOZ;
        }
        if (talalat(n, "dugalj", "dugasz", "konnektor", "socket", "schuko", "csatlakozóaljzat")) {
            return SzerelvenyOsztaly.DUGALJ;
        }
        if (talalat(n, "lampa", "lámpa", "mennyezeti", "falikar", "csillár", "spot")) {
            return SzerelvenyOsztaly.LÁMPA;
        }
        if (talalat(n, "101", "kapcsolo", "kapcsoló", "valto", "váltó", "keresztkapcsol", "nyomogomb")) {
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

    private static String norm(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('é', 'e').replace('í', 'i')
                .replace('ó', 'o').replace('ö', 'o').replace('ő', 'o')
                .replace('ú', 'u').replace('ü', 'u').replace('ű', 'u');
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
