package RajzKezeles;

/**
 * Falnézet koordináták → cm (CAD: bal/jobb perem, padlótól).
 */
public final class FalMeretSzamitas {

    public static final String OLDAL_BAL = "BAL";
    public static final String OLDAL_JOBB = "JOBB";
    /** Ennél kisebb különbségnél nem váltunk automatikusan JOBB-ra (közel a fal közepéhez). */
    private static final double OLDAL_VALASZTAS_KUSZOB_CM = 3.0;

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
        if (balCm + OLDAL_VALASZTAS_KUSZOB_CM < jobbCm) {
            oldal = OLDAL_BAL;
            peremCm = balCm;
        } else if (jobbCm + OLDAL_VALASZTAS_KUSZOB_CM < balCm) {
            oldal = OLDAL_JOBB;
            peremCm = jobbCm;
        } else {
            oldal = OLDAL_BAL;
            peremCm = balCm;
        }
        String felirat = formatMeretFelirat(oldal, peremCm, padloCm);
        return new FalElemMeret(oldal, peremCm, padloCm, balCm, felirat);
    }

    /**
     * Meglévő BAL/JOBB felirat megtartása, ha a pozíció közel van a fal közepéhez (ne „tükröződjön” véletlenül).
     */
    public static FalElemMeret egyeztetMeglevoOldallal(FalElemMeret szamolt, String meglevoOldal, double falHosszCm) {
        if (szamolt == null || meglevoOldal == null || meglevoOldal.isBlank() || falHosszCm <= 0.0) {
            return szamolt;
        }
        double balCm = szamolt.pozicioBalCm;
        double jobbCm = Math.max(0.0, falHosszCm - balCm);
        if (Math.abs(balCm - jobbCm) >= OLDAL_VALASZTAS_KUSZOB_CM) {
            return szamolt;
        }
        if (OLDAL_JOBB.equalsIgnoreCase(meglevoOldal.trim())) {
            return new FalElemMeret(OLDAL_JOBB, jobbCm, szamolt.magassagPadloCm, balCm,
                    formatMeretFelirat(OLDAL_JOBB, jobbCm, szamolt.magassagPadloCm));
        }
        return new FalElemMeret(OLDAL_BAL, balCm, szamolt.magassagPadloCm, balCm,
                formatMeretFelirat(OLDAL_BAL, balCm, szamolt.magassagPadloCm));
    }

    public static String formatMeretFelirat(String oldal, double peremCm, double padloCm) {
        String v = OLDAL_JOBB.equals(oldal) ? "J" : "B";
        return v + Math.round(peremCm) + " · " + Math.round(padloCm);
    }

    /** Csak fal-perem távolság (B/J + cm), pl. sorolt csoport alaprajzi feliratán. */
    public static String formatPeremFeliratCm(String oldal, double peremCm) {
        String v = OLDAL_JOBB.equals(oldal) ? "J" : "B";
        return v + Math.round(peremCm) + " cm";
    }

    /**
     * Középpont bal oldali koordinátájából: a közelebbi falvég távolsága (mint falnézeten).
     * @return [0]=OLDAL_BAL vagy OLDAL_JOBB, [1]=peremCm
     */
    public static String[] valasztKozelsoFalPerem(double falHosszCm, double centerBalCm) {
        if (falHosszCm <= 0.0) {
            return new String[] {OLDAL_BAL, String.valueOf(Math.round(Math.max(0.0, centerBalCm)))};
        }
        double jobbCm = Math.max(0.0, falHosszCm - centerBalCm);
        if (centerBalCm + OLDAL_VALASZTAS_KUSZOB_CM < jobbCm) {
            return new String[] {OLDAL_BAL, String.valueOf(Math.round(centerBalCm))};
        }
        if (jobbCm + OLDAL_VALASZTAS_KUSZOB_CM < centerBalCm) {
            return new String[] {OLDAL_JOBB, String.valueOf(Math.round(jobbCm))};
        }
        return new String[] {OLDAL_BAL, String.valueOf(Math.round(centerBalCm))};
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
        if (balCm + OLDAL_VALASZTAS_KUSZOB_CM < jobbCm) {
            oldal = OLDAL_BAL;
            peremCm = balCm;
        } else if (jobbCm + OLDAL_VALASZTAS_KUSZOB_CM < balCm) {
            oldal = OLDAL_JOBB;
            peremCm = jobbCm;
        } else {
            oldal = OLDAL_BAL;
            peremCm = balCm;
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
    /** Fal mentén tárolt {@code pozicio_along_fal_cm} → ikon bal felső sarok (log). */
    public static int[] logCoordsFromAlongCm(double alongFalCm, double magassagPadloCm,
            double falHosszCm, double falMagassagCm, double marany, int iconWLog, int iconHLog) {
        if (marany <= 0.0) {
            return new int[] {0, 0};
        }
        int w = Math.max(1, iconWLog);
        int h = Math.max(1, iconHLog);
        double alongCm = falHosszCm > 0.0
                ? Math.max(0.0, Math.min(falHosszCm, alongFalCm))
                : Math.max(0.0, alongFalCm);
        int cxLog = (int) Math.round(alongCm / marany);
        int cyPadloLog = (int) Math.round(Math.max(0.0, magassagPadloCm) / marany);
        return new int[] {Math.max(0, cxLog - w / 2), Math.max(0, cyPadloLog - h / 2)};
    }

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
