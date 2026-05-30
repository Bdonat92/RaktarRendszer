package RajzKezeles;

/**
 * Falnézet belső vászon: X balról, Y padlótól felfelé (0 = padló).
 * A méretvonalak jobb alsó sarka = (falHossz, 0) logikai pont.
 */
public final class FalNezetKoordinata {

    public static final int VASZON_SZELESSEG_MARGO = 8;
    public static final int VASZON_MAGASSAG_CIM_SAV = 22;

    private FalNezetKoordinata() {
    }

    public static int vaszonLogSzelessegPx(double falHosszCm, double marany) {
        return RajzCmSzamitas.cmToPixel(falHosszCm, marany);
    }

    public static int vaszonLogMagassagPx(double falMagassagCm, double marany) {
        return RajzCmSzamitas.cmToPixel(falMagassagCm, marany);
    }

    public static int teljesKepSzelesseg(int vaszonLogW) {
        return vaszonLogW + VASZON_SZELESSEG_MARGO * 2;
    }

    public static int teljesKepMagassag(int vaszonLogH) {
        return vaszonLogH + VASZON_SZELESSEG_MARGO * 2 + VASZON_MAGASSAG_CIM_SAV;
    }

    public static int belsőBal(int komponensSzelesseg, int vaszonLogW, double oszto) {
        int belsőPx = (int) Math.round(vaszonLogW * oszto);
        return Math.max(VASZON_SZELESSEG_MARGO, (komponensSzelesseg - belsőPx) / 2);
    }

    public static int belsőFelso(int vaszonLogH, double oszto) {
        return VASZON_SZELESSEG_MARGO + VASZON_MAGASSAG_CIM_SAV;
    }

    public static int belsőPadloY(int komponensMagassag, int vaszonLogH, double oszto) {
        return belsőFelso(vaszonLogH, oszto) + (int) Math.round(vaszonLogH * oszto);
    }

    /** Falnézet: a belső fal-téglalap kitölti a rendelkezésre álló rajzterületet (arány megőrzése). */
    public static FalNezetKitoltoLayout szamitKitoltoLayout(int komponensW, int komponensH,
            int vaszonLogW, int vaszonLogH) {
        int cw = Math.max(1, komponensW);
        int ch = Math.max(1, komponensH);
        int vlw = Math.max(1, vaszonLogW);
        int vlh = Math.max(1, vaszonLogH);
        int cimSav = VASZON_SZELESSEG_MARGO + VASZON_MAGASSAG_CIM_SAV;
        int availW = Math.max(60, cw - 2 * VASZON_SZELESSEG_MARGO);
        int availH = Math.max(60, ch - cimSav - VASZON_SZELESSEG_MARGO);
        double oW = availW / (double) vlw;
        double oH = availH / (double) vlh;
        double oszto = Math.max(0.05, Math.min(oW, oH));
        int innerW = (int) Math.round(vlw * oszto);
        int innerH = (int) Math.round(vlh * oszto);
        int belsőBal = Math.max(VASZON_SZELESSEG_MARGO, (cw - innerW) / 2);
        int belsőPadloY = ch - VASZON_SZELESSEG_MARGO;
        int belsőFelso = belsőPadloY - innerH;
        int minFelso = cimSav;
        if (belsőFelso < minFelso) {
            belsőFelso = minFelso;
            belsőPadloY = belsőFelso + innerH;
        }
        return new FalNezetKitoltoLayout(oszto, belsőBal, belsőFelso, belsőPadloY, innerW, innerH);
    }

    public static final class FalNezetKitoltoLayout {
        public final double oszto;
        public final int belsőBal;
        public final int belsőFelso;
        public final int belsőPadloY;
        public final int belsőSzelesseg;
        public final int belsőMagassag;

        public FalNezetKitoltoLayout(double oszto, int belsőBal, int belsőFelso, int belsőPadloY,
                int belsőSzelesseg, int belsőMagassag) {
            this.oszto = oszto;
            this.belsőBal = belsőBal;
            this.belsőFelso = belsőFelso;
            this.belsőPadloY = belsőPadloY;
            this.belsőSzelesseg = belsőSzelesseg;
            this.belsőMagassag = belsőMagassag;
        }
    }

    /** Logikai X (balról) → képernyő X. */
    public static int logXToScreen(double xLog, int belsőBal, double oszto) {
        return belsőBal + (int) Math.round(xLog * oszto);
    }

    /** Logikai Y (padlótól felfelé) → képernyő Y (ikon bal felső sarok). */
    public static int logYPadloToScreenTop(double yPadlo, double elemMagLog, int belsőPadloY, double oszto) {
        return belsőPadloY - (int) Math.round((yPadlo + elemMagLog) * oszto);
    }

    public static double screenToLogX(int screenX, int belsőBal, double oszto) {
        double o = oszto > 0 ? oszto : 1.0;
        return (screenX - belsőBal) / o;
    }

    /** Képernyő Y (elem alsó széle) → logikai Y padlótól. */
    public static double screenBottomToLogYPadlo(int screenBottom, int belsőPadloY, double oszto) {
        double o = oszto > 0 ? oszto : 1.0;
        return (belsőPadloY - screenBottom) / o;
    }

    /** Képernyő Y egy padlótól mért logikai Y-hez (vonal/jelölő pont). */
    public static int logYPadloToScreen(double yPadlo, int belsőPadloY, double oszto) {
        return belsőPadloY - (int) Math.round(yPadlo * oszto);
    }

    /** Gyökér mappa: „Ház elemek” virtuális csomópont (id ≤ 0) → 0. */
    public static int effektivMappaId(int mappaId) {
        return mappaId <= 0 ? 0 : mappaId;
    }

    /** Régi (bal felső, Y lefelé) → padlótól felfelé; az új falnézeti mentések már padló-originűek. */
    public static void konvertalElemLogPadlora(RajzElem elem, double vaszonLogMag) {
        // A korábbi automata felismerés magasra tett, már padló-originű elemeket is átfordított
        // (pl. 270 cm falon 240 cm-es ikonból 30 cm lett). Konverziót csak explicit migráció végezhet.
    }

    /** Az automata top-origin felismerés szándékosan tiltva: nem különböztethető meg biztonságosan a magas elemektől. */
    public static boolean kellKonvertalToprolPadlora(RajzElem elem, double vaszonLogMag) {
        return false;
    }
}
