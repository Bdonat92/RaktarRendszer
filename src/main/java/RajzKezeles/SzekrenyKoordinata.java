package RajzKezeles;

/**
 * Villamos szekrény rács koordináta-számítás. A szekrény {@code sor} darab DIN-sínből áll,
 * soronként {@code modulPerSor} férőhellyel (1 modul = 1 TE = 17,5 mm). A modulok balról jobbra
 * (0-indexelt oszlop), a sorok fentről lefelé (0-indexelt) számozódnak.
 */
public final class SzekrenyKoordinata {

    /** Egy modul (TE) szélessége képpontban a vásznon. */
    public static final int MODUL_SZELESSEG_PX = 30;
    /** Egy sor (DIN-sín) magassága képpontban. */
    public static final int SOR_MAGASSAG_PX = 96;
    /** Külső margó a vászon szélén. */
    public static final int MARGO_PX = 28;
    /** Bal oldali sor-felirat sáv szélessége. */
    public static final int SOR_FELIRAT_PX = 34;
    /** Felső modul-skála sáv magassága. */
    public static final int FEJLEC_PX = 24;

    private SzekrenyKoordinata() {
    }

    public static int belsoBal() {
        return MARGO_PX + SOR_FELIRAT_PX;
    }

    public static int belsoFelso() {
        return MARGO_PX + FEJLEC_PX;
    }

    public static int racsSzelessegPx(int modulPerSor) {
        return Math.max(1, modulPerSor) * MODUL_SZELESSEG_PX;
    }

    public static int racsMagassagPx(int sor) {
        return Math.max(1, sor) * SOR_MAGASSAG_PX;
    }

    public static int teljesSzelessegPx(int modulPerSor) {
        return belsoBal() + racsSzelessegPx(modulPerSor) + MARGO_PX;
    }

    public static int teljesMagassagPx(int sor) {
        return belsoFelso() + racsMagassagPx(sor) + MARGO_PX;
    }

    /** Modul-oszlop kezdőindex → képernyő X (bal él). */
    public static int modulToScreenX(int modulIndex) {
        return belsoBal() + modulIndex * MODUL_SZELESSEG_PX;
    }

    /** Sorindex → képernyő Y (felső él). */
    public static int sorToScreenY(int sorIndex) {
        return belsoFelso() + sorIndex * SOR_MAGASSAG_PX;
    }

    /** Képernyő X → modul-oszlop index (lefelé kerekítve), a rácson belülre szorítva. */
    public static int screenToModul(int screenX, int modulPerSor) {
        int rel = screenX - belsoBal();
        int idx = (int) Math.floor(rel / (double) MODUL_SZELESSEG_PX);
        if (idx < 0) {
            idx = 0;
        }
        int max = Math.max(0, modulPerSor - 1);
        return Math.min(idx, max);
    }

    /** Képernyő Y → sorindex, a rácson belülre szorítva. */
    public static int screenToSor(int screenY, int sor) {
        int rel = screenY - belsoFelso();
        int idx = (int) Math.floor(rel / (double) SOR_MAGASSAG_PX);
        if (idx < 0) {
            idx = 0;
        }
        int max = Math.max(0, sor - 1);
        return Math.min(idx, max);
    }

    /** Igaz, ha a (sor, modulKezdo, modulSzelesseg) elem teljesen a rácson belül van. */
    public static boolean racsonBelul(int sorIndex, int modulKezdo, int modulSzelesseg,
            int sor, int modulPerSor) {
        return sorIndex >= 0 && sorIndex < sor
                && modulKezdo >= 0
                && modulSzelesseg >= 1
                && modulKezdo + modulSzelesseg <= modulPerSor;
    }
}
