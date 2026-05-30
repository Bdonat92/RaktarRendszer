package RajzKezeles;

/**
 * Falnézet koordináták → cm (CAD: bal/jobb perem, padlótól).
 */
public final class FalMeretSzamitas {

    public static final String OLDAL_BAL = "BAL";
    public static final String OLDAL_JOBB = "JOBB";

    private FalMeretSzamitas() {
    }

    public static FalElemMeret szamol(RajzElem elem, double falHosszCm, double falMagassagCm, double marany, double oszto) {
        if (elem == null || marany <= 0.0 || falHosszCm <= 0.0 || falMagassagCm <= 0.0) {
            return new FalElemMeret(OLDAL_BAL, 0, 0, 0, "");
        }
        if (elem.Tipus == 4) {
            return szamolKozep(elemKozepXLog(elem), elemKozepYPadlo(elem), falHosszCm, falMagassagCm, marany, oszto);
        }
        double cx = elemKozepXLog(elem);
        double cyPadlo = elemKozepYPadlo(elem);
        return szamolKozep(cx, cyPadlo, falHosszCm, falMagassagCm, marany, oszto);
    }

    /** Logikai koordináták (DB) – nincs Oszto szorzó a cm-ben. */
    private static final double LOG_OSZTO = 1.0;

    public static FalElemMeret szamolKozep(double cxLog, double cyLog, double falHosszCm, double falMagassagCm,
            double marany, double oszto) {
        if (marany <= 0.0 || falHosszCm <= 0.0 || falMagassagCm <= 0.0) {
            return new FalElemMeret(OLDAL_BAL, 0, 0, 0, "");
        }
        double balCm = RajzCmSzamitas.logicalToCm(cxLog, LOG_OSZTO, marany);
        double jobbCm = Math.max(0.0, falHosszCm - balCm);
        double padloCm = Math.max(0.0, RajzCmSzamitas.logicalToCm(cyLog, LOG_OSZTO, marany));

        String oldal;
        double peremCm;
        if (balCm <= jobbCm) {
            oldal = OLDAL_BAL;
            peremCm = balCm;
        } else {
            oldal = OLDAL_JOBB;
            peremCm = jobbCm;
        }
        String felirat = formatMeretFelirat(oldal, peremCm, padloCm);
        return new FalElemMeret(oldal, peremCm, padloCm, balCm, felirat);
    }

    public static String formatMeretFelirat(String oldal, double peremCm, double padloCm) {
        String v = OLDAL_JOBB.equals(oldal) ? "J" : "B";
        return v + Math.round(peremCm) + " · " + Math.round(padloCm);
    }

    /** Ikon / elem jobb alsó sarka → J·padlótól (origó a fal jobb alsó sarkán). */
    public static FalElemMeret szamolJobbAlsoSarok(double xLog, double yPadloAlja, double elemW,
            double falHosszCm, double falMagassagCm, double marany) {
        if (marany <= 0.0 || falHosszCm <= 0.0 || falMagassagCm <= 0.0) {
            return new FalElemMeret(OLDAL_BAL, 0, 0, 0, "");
        }
        double jobbXLog = xLog + Math.max(0, elemW);
        double balCm = RajzCmSzamitas.logicalToCm(xLog, LOG_OSZTO, marany);
        double jobbCm = Math.max(0.0, falHosszCm - RajzCmSzamitas.logicalToCm(jobbXLog, LOG_OSZTO, marany));
        double padloCm = Math.max(0.0, RajzCmSzamitas.logicalToCm(yPadloAlja, LOG_OSZTO, marany));
        String oldal;
        double peremCm;
        if (balCm <= jobbCm) {
            oldal = OLDAL_BAL;
            peremCm = balCm;
        } else {
            oldal = OLDAL_JOBB;
            peremCm = jobbCm;
        }
        return new FalElemMeret(oldal, peremCm, padloCm, balCm, formatMeretFelirat(oldal, peremCm, padloCm));
    }

    private static double elemKozepXLog(RajzElem elem) {
        if (elem.Tipus == 4) {
            return elem.EgyenesX1 + elem.EgyenesX2 / 2.0;
        }
        return (elem.EgyenesX1 + elem.EgyenesX2) / 2.0;
    }

    /** Y a padlótól (falnézet tárolás). */
    private static double elemKozepYPadlo(RajzElem elem) {
        if (elem.Tipus == 4) {
            return elem.EgyenesY1 + elem.EgyenesY2 / 2.0;
        }
        return (elem.EgyenesY1 + elem.EgyenesY2) / 2.0;
    }

    /** Képernyő koordináták (CAD vonalak) – falnézet vászon. */
    public static int elemKozepXScreen(RajzElem elem, double oszto) {
        return (int) Math.round(elemKozepXLog(elem) * oszto);
    }

    public static int elemKozepYScreen(RajzElem elem, double oszto) {
        return (int) Math.round(elemKozepYPadlo(elem) * oszto);
    }

    /**
     * BAL/JOBB perem + padló cm → logikai x1,y1 (ikon középpontja a megadott cm pozíción).
     * y1 = bal alsó sarok padlótól (FalNezetKoordinata).
     */
    public static int[] logCoordsFromPosition(String pozicioOldal, double pozicioPeremCm, double magassagPadloCm,
            double falHosszCm, double falMagassagCm, double marany, int iconWLog, int iconHLog) {
        if (marany <= 0.0) {
            return new int[] {0, 0};
        }
        int w = Math.max(1, iconWLog);
        int h = Math.max(1, iconHLog);
        double alongCm = OLDAL_JOBB.equals(pozicioOldal)
                ? Math.max(0.0, falHosszCm - pozicioPeremCm)
                : pozicioPeremCm;
        int cxLog = (int) Math.round(alongCm / marany);
        int cyPadloLog = (int) Math.round(Math.max(0.0, magassagPadloCm) / marany);
        int x1 = Math.max(0, cxLog - w / 2);
        int y1 = Math.max(0, cyPadloLog - h / 2);
        return new int[] {x1, y1};
    }

    /** Logikai középpont → bal alsó sarok (ikon lerakás DB-ben). */
    public static int[] logTopLeftFromCenter(double cxLog, double cyPadloLog, int iconWLog, int iconHLog) {
        int w = Math.max(1, iconWLog);
        int h = Math.max(1, iconHLog);
        return new int[] {
            Math.max(0, (int) Math.round(cxLog - w / 2.0)),
            Math.max(0, (int) Math.round(cyPadloLog - h / 2.0))
        };
    }
}
