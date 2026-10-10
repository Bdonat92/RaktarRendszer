package RajzKezeles;

import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Osztály → automatikus kábel/cső fa ({@link Tervezo.TobbEszkozNyomvonalNode}).
 */
public final class KabelSzabalyMotor {

    public static final int MAX_LANC_DUGALJ = 4;
    public static final double VEZETESI_MAGASSAG_CM = 230.0;
    public static final double MAX_EL_HOSSZ_CM = 2500.0;
    /** Eszköztár mappa: csak ebből a kategóriából választható kábel. */
    public static final String KABEL_KATEGORIA = "Villanyszerelés - kábelek";

    private KabelSzabalyMotor() {
    }

    public static Tervezo.TobbEszkozNyomvonalNode sablon(Mysql mysql, SzerelvenyOsztaly osztaly) {
        List<String> nevek = eszkozNevek(mysql);
        String kabel;
        String cso;
        if (osztaly == SzerelvenyOsztaly.DUGALJ || osztaly == SzerelvenyOsztaly.ELÓSZTÓ) {
            kabel = valaszt(nevek, "nym-j 5x2,5", "nym-j 5x2.5", "5x2,5", "5x2.5",
                    "nym-j 3x2,5", "nym-j 3x2.5", "3x2,5", "3x2.5", "nym");
            cso = valaszt(nevek, "vedocso", "védőcső", "gero", "cső 16", "m16");
        } else {
            kabel = valaszt(nevek, "nym-j 3x1,5", "nym-j 3x1.5", "3x1,5", "3x1.5", "nym");
            cso = valaszt(nevek, "vedocso", "védőcső", "gero", "cső 16", "m16");
        }
        if (kabel == null) {
            return null;
        }
        List<Tervezo.TobbEszkozNyomvonalNode> gy = new ArrayList<>();
        if (cso != null && !cso.equalsIgnoreCase(kabel)) {
            gy.add(new Tervezo.TobbEszkozNyomvonalNode(cso, List.of()));
        }
        return new Tervezo.TobbEszkozNyomvonalNode(kabel, gy);
    }

    public static Tervezo.TobbEszkozNyomvonalNode egyEszkozbol(Mysql mysql, String nev) {
        if (nev == null || nev.isBlank()) {
            return null;
        }
        List<String> nevek = eszkozNevek(mysql);
        String cso = valaszt(nevek, "vedocso", "védőcső", "gero", "cső 16", "m16");
        List<Tervezo.TobbEszkozNyomvonalNode> gy = new ArrayList<>();
        if (cso != null && !cso.equalsIgnoreCase(nev)) {
            gy.add(new Tervezo.TobbEszkozNyomvonalNode(cso, List.of()));
        }
        return new Tervezo.TobbEszkozNyomvonalNode(nev, gy);
    }

    private static String valaszt(List<String> nevek, String... mintak) {
        for (String m : mintak) {
            String nm = norm(m);
            for (String n : nevek) {
                if (norm(n).contains(nm)) {
                    return n;
                }
            }
        }
        return null;
    }

    private static String norm(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('é', 'e').replace('í', 'i')
                .replace('ó', 'o').replace('ö', 'o').replace('ő', 'o')
                .replace('ú', 'u').replace('ü', 'u').replace('ű', 'u')
                .replace(" ", "");
    }

    public static List<String> eszkozNevek(Mysql mysql) {
        List<String> ki = new ArrayList<>();
        if (mysql == null) {
            return ki;
        }
        String katEsc = KABEL_KATEGORIA.replace("'", "''");
        List<Map<String, Object>> sorok = mysql.lekerAdatok("eszkozok", List.of("nev", "tipus"),
                "WHERE (tipus='Egyenes' OR tipus='Egyenes - Magassággal')"
                        + " AND kategoria='" + katEsc + "' ORDER BY nev");
        if (sorok == null || sorok.isEmpty()) {
            // Fallback: kategória név enyhe eltérése (ékezet / kötőjel).
            sorok = mysql.lekerAdatok("eszkozok", List.of("nev", "tipus", "kategoria"),
                    "WHERE (tipus='Egyenes' OR tipus='Egyenes - Magassággal')"
                            + " AND LOWER(kategoria) LIKE '%k%bel%' ORDER BY nev");
        }
        if (sorok == null) {
            return ki;
        }
        for (Map<String, Object> s : sorok) {
            Object n = s.get("nev");
            if (n != null && !String.valueOf(n).isBlank()) {
                ki.add(String.valueOf(n));
            }
        }
        return ki;
    }
}
