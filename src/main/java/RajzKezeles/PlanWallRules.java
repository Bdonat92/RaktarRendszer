package RajzKezeles;

import java.util.regex.Pattern;

/**
 * Fali szerelés falvonal meta (Android {@code PlanWallRules} port).
 */
public final class PlanWallRules {

    public static final String SEGEDVONAL_ERTEK = "segedvonal";
    public static final String FAL_META_PREFIX = "falmeta:";

    private static final Pattern FALI_SZEREL_PATTERN =
            Pattern.compile("fali\\s*szerel", Pattern.CASE_INSENSITIVE);

    private PlanWallRules() {
    }

    public static boolean isFaliSzerelésNev(String nev) {
        if (nev == null || nev.isBlank()) {
            return false;
        }
        return FALI_SZEREL_PATTERN.matcher(nev).find();
    }

    public static boolean isFaliSzerelésWall(RajzElem e) {
        if (e == null || (e.Tipus != 1 && e.Tipus != 2)) {
            return false;
        }
        return isFaliSzerelésNev(e.nev) || isFaliSzerelésNev(e.Tipus_nev);
    }

    /** Valódi fali szerelés falvonal; sima kábel/cső nyomvonal nem kap B/J iránykezelést. */
    public static boolean isFalVonal(RajzElem e) {
        return e != null && e.Megjelenit && isFaliSzerelésWall(e);
    }

    public static boolean hasFalMeta(String ertek) {
        return ertek != null && ertek.startsWith(FAL_META_PREFIX);
    }

    /** Ha nincs falmeta, alap BAL/JOBB meta (megjelenítéshez és mentéshez). */
    public static String ensureFalMetaErtek(String ertek) {
        if (hasFalMeta(ertek)) {
            return ertek;
        }
        return formatFalMeta(new FalOldalMeta());
    }

    public static boolean isSegedvonal(RajzElem e) {
        return RajzSegedvonal.isSegedvonal(e);
    }

    public static final class FalOldalMeta {
        public final String leftLabel;
        public final String rightLabel;
        public final boolean mirrored;
        public final boolean vonalLathato;

        public FalOldalMeta() {
            this("BAL", "JOBB", false, true);
        }

        public FalOldalMeta(String leftLabel, String rightLabel, boolean mirrored, boolean vonalLathato) {
            this.leftLabel = leftLabel == null || leftLabel.isBlank() ? "BAL" : leftLabel.trim().toUpperCase();
            this.rightLabel = rightLabel == null || rightLabel.isBlank() ? "JOBB" : rightLabel.trim().toUpperCase();
            this.mirrored = mirrored;
            this.vonalLathato = vonalLathato;
        }
    }

    public static FalOldalMeta parseFalMeta(String ertek) {
        if (ertek == null || !ertek.startsWith(FAL_META_PREFIX)) {
            return new FalOldalMeta();
        }
        String left = "BAL";
        String right = "JOBB";
        boolean mirrored = false;
        boolean vonal = true;
        String body = ertek.substring(FAL_META_PREFIX.length());
        for (String part : body.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) {
                continue;
            }
            String key = kv[0].trim().toLowerCase();
            String val = kv[1].trim();
            switch (key) {
                case "left" -> left = val.toUpperCase();
                case "right" -> right = val.toUpperCase();
                case "mirrored" -> mirrored = "1".equals(val) || "true".equalsIgnoreCase(val);
                case "vonal" -> vonal = !"0".equals(val) && !"false".equalsIgnoreCase(val);
                default -> {
                }
            }
        }
        return new FalOldalMeta(left, right, mirrored, vonal);
    }

    public static String formatFalMeta(FalOldalMeta meta) {
        return FAL_META_PREFIX + "left=" + meta.leftLabel + ";right=" + meta.rightLabel
                + ";mirrored=" + (meta.mirrored ? 1 : 0) + ";vonal=" + (meta.vonalLathato ? 1 : 0);
    }

    /**
     * Tükrözés: alaprajzon a B/J a végpont-csere (x1↔x2) miatt cserélődik.
     * Falnézet vászon: B mindig bal, J mindig jobb (nem függ a tükrözéstől).
     */
    public static FalOldalMeta mirroredMeta(FalOldalMeta meta) {
        return new FalOldalMeta(meta.leftLabel, meta.rightLabel, false, meta.vonalLathato);
    }

    /** Kezdővég (x1,y1): bal oldal betűje. */
    public static String facingStartBetu(FalOldalMeta meta) {
        if (meta == null) {
            return "B";
        }
        return falOldalBetujel(meta.leftLabel);
    }

    /** Másik vég (x2,y2): jobb oldal betűje. */
    public static String facingEndBetu(FalOldalMeta meta) {
        if (meta == null) {
            return "J";
        }
        return falOldalBetujel(meta.rightLabel);
    }

    /** Falnézet vászon: B mindig bal szél, J mindig jobb szél (nem tükröződik a felirat). */
    public static void alkalmazFalNezetOldalCimkek(TervRajz rajz, FalOldalMeta meta) {
        if (rajz == null) {
            return;
        }
        rajz.falNezetBalCimke = "B";
        rajz.falNezetJobbCimke = "J";
    }

    public static FalOldalMeta toggleVonalLathato(FalOldalMeta meta) {
        return new FalOldalMeta(meta.leftLabel, meta.rightLabel, meta.mirrored, !meta.vonalLathato);
    }

    public static boolean isVonalLathato(RajzElem e) {
        return parseFalMeta(elemErtek(e)).vonalLathato;
    }

    public static String elemErtek(RajzElem e) {
        if (e == null) {
            return "";
        }
        return e.Tipus_nev != null ? e.Tipus_nev : "";
    }

    /**
     * Falvonal normálvektor: (x1,y1)→(x2,y2) mentén a BAL oldal a +normál irány.
     * @return [nx, ny, falHossz]
     */
    public static double[] wallNormal(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            len = 1.0;
        }
        return new double[] {-(y2 - y1) / len, (x2 - x1) / len, len};
    }

    /**
     * Szembe állva a fallal (irány x1,y1 → x2,y2): a kezdővégén bal oldal, a másik végén jobb oldal címke.
     * @return [balX, balY, jobbX, jobbY] – bal a (x1,y1) végen (+normál), jobb a (x2,y2) végen (−normál)
     */
    public static double[] wallFacingEndpointLabels(double x1, double y1, double x2, double y2, double offset) {
        double[] n = wallNormal(x1, y1, x2, y2);
        double nx = n[0];
        double ny = n[1];
        double len = n[2];
        double dx = x2 - x1;
        double dy = y2 - y1;
        double alongInset = Math.min(offset * 0.35, len * 0.06);
        double ax1 = x1 + dx / len * alongInset;
        double ay1 = y1 + dy / len * alongInset;
        double ax2 = x2 - dx / len * alongInset;
        double ay2 = y2 - dy / len * alongInset;
        return new double[] {
                ax1 + nx * offset, ay1 + ny * offset,
                ax2 - nx * offset, ay2 - ny * offset
        };
    }

    public static String falOldalBetujel(String oldal) {
        if (oldal == null) {
            return "B";
        }
        return FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(oldal.trim()) ? "J" : "B";
    }
}
