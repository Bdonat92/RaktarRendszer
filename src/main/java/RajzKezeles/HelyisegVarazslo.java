package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * Helyiség kész → plusz terület / kötődoboz falnézetben → kismegszakító → drop → kézi táp.
 */
public final class HelyisegVarazslo {

    public static final int LEPES_NINCS = 0;
    public static final int LEPES_KD = 2;
    public static final int LEPES_TAP = 3;

    private HelyisegVarazslo() {
    }

    public static void kerdezTovabb(Tervezo alap, int mappaId) {
        if (alap == null || mappaId <= 0) {
            return;
        }
        alap.aktivHelyisegMappaId = mappaId;
        String[] opciok = {"Plusz terület", "Kötődoboz lerakása", "Később"};
        int v = JOptionPane.showOptionDialog(alap,
                "A helyiség alakja kész?\nPlusz terület: a szoba külső körvonala bővül, a belső élek kiesnek.\n"
                        + "Kötődoboz: megnyílik a választott fal falnézete.",
                "Helyiség", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciok, opciok[1]);
        if (v == 0) {
            alap.helyisegKiegeszites = true;
            alap.allapot = HelyisegRajzService.ALLAPOT_SAROK1;
            alap.frissitAllapotUzenet("Plusz terület: két átellenes sarok.");
            return;
        }
        if (v == 1) {
            inditKotodobozt(alap, mappaId);
        }
    }

    public static void inditKotodobozt(Tervezo alap, int mappaId) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        List<RajzElem> falak = HelyisegMappa.falak(rajz, mappaId);
        if (falak.isEmpty()) {
            JOptionPane.showMessageDialog(alap, "Ehhez a helyiséghez még nincs fal.",
                    "Kötődoboz", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String[] cimkek = new String[falak.size()];
        for (int i = 0; i < falak.size(); i++) {
            RajzElem f = falak.get(i);
            cimkek[i] = (i + 1) + ". fal  (" + f.EgyenesX1 + "," + f.EgyenesY1
                    + " → " + f.EgyenesX2 + "," + f.EgyenesY2 + ")";
        }
        Object valaszt = JOptionPane.showInputDialog(alap,
                "Melyik falra kerül a kötődoboz?",
                "Kötődoboz helye", JOptionPane.QUESTION_MESSAGE, null, cimkek, cimkek[0]);
        if (valaszt == null) {
            return;
        }
        int idx = 0;
        for (int i = 0; i < cimkek.length; i++) {
            if (cimkek[i].equals(valaszt)) {
                idx = i;
                break;
            }
        }
        RajzElem fal = falak.get(idx);
        alap.helyisegVarazsloLepes = LEPES_KD;
        alap.aktivHelyisegMappaId = mappaId;
        RajzFalNezetService.openFalNezetFromWall(alap.FoAblak, alap, fal);
        Tervezo falAblak = alap.findNyitottFalNezetAblak(
                FoSzal.Funkciok.SzovegSzamma(alap.RajzId), fal.getId());
        String kdNev = kotodobozEszkozNev(alap);
        if (falAblak != null && falAblak.EszkozTarAblak != null && kdNev != null) {
            falAblak.EszkozTarAblak.alkalmazEszkozValasztas(kdNev);
            falAblak.helyisegVarazsloLepes = LEPES_KD;
            falAblak.aktivHelyisegMappaId = mappaId;
            falAblak.frissitAllapotUzenet("Tedd a kötődobozt a falra. Utána jön a kismegszakító és a tápnyomvonal.");
        } else if (kdNev != null && alap.EszkozTarAblak != null) {
            alap.frissitAllapotUzenet("Nyisd a falnézetet, és tedd le: " + kdNev);
        }
    }

    public static void kotodobozLerakva(Tervezo falAblak, RajzElem kd) {
        if (falAblak == null || kd == null || falAblak.helyisegVarazsloLepes != LEPES_KD) {
            return;
        }
        Tervezo alap = falAblak.isFalNezetMod() && falAblak.getFalNezetKontext() != null
                ? falAblak.findNyitottTervezoRajzId(falAblak.getFalNezetKontext().alaprajzRajzId())
                : falAblak;
        if (alap == null) {
            alap = falAblak;
        }
        int mappa = alap.aktivHelyisegMappaId;
        int kdId = kd.getId();
        int korId = HelyisegAramkorService.biztositsKismegszakito(alap, mappa, kdId);
        Tervezo.TobbEszkozNyomvonalNode fa = KabelSzabalyMotor.sablon(
                alap.FoAblak.mysql, SzerelvenyOsztaly.ELÓSZTÓ);
        String kabel = fa != null ? fa.nev : valasztKabelt(alap);
        HelyisegDropService.dropKotodobozhoz(falAblak, kd, kabel);
        if (alap != falAblak) {
            HelyisegDropService.dropElosztohoz(alap, kabel);
        }
        falAblak.helyisegVarazsloLepes = LEPES_NINCS;
        alap.helyisegVarazsloLepes = LEPES_TAP;
        if (kabel != null && !kabel.isBlank() && alap.EszkozTarAblak != null) {
            if (KezeloFelulet.ValtoAblak != null) {
                KezeloFelulet.ValtoAblak.setSelectedComponent(alap);
            }
            alap.EszkozTarAblak.alkalmazEszkozValasztas(kabel);
            if (fa != null) {
                alap.beallitNyomvonalFat(fa);
            }
            alap.frissitAllapotUzenet("Rajzold meg kézzel a tápnyomvonalat a lakáselosztó és a kötődoboz között ("
                    + kabel + "). Az automata később csak a helyiségen belül köt.");
        } else {
            alap.frissitAllapotUzenet("Kötődoboz kész"
                    + (korId > 0 ? ", áramkör #" + korId : "")
                    + ". Rajzold meg a tápnyomvonalat az alaprajzon.");
        }
    }

    static String kotodobozEszkozNev(Tervezo alap) {
        String n = alap.FoAblak.mysql.Leker("eszkozok", "nev",
                "WHERE LOWER(nev) LIKE '%kötődoboz%' OR LOWER(nev) LIKE '%kotodoboz%' LIMIT 1");
        if (n != null && !n.isBlank() && !"null".equalsIgnoreCase(n)) {
            return n.trim();
        }
        n = alap.FoAblak.mysql.Leker("eszkozok", "nev",
                "WHERE LOWER(nev) LIKE '%doboz%' AND tipus='Ikon' LIMIT 1");
        if (n != null && !n.isBlank() && !"null".equalsIgnoreCase(n)) {
            return n.trim();
        }
        return null;
    }

    static String valasztKabelt(Tervezo alap) {
        java.util.List<String> nevek = KabelSzabalyMotor.eszkozNevek(alap.FoAblak.mysql);
        if (nevek.isEmpty()) {
            return "NYM-J";
        }
        Object v = JOptionPane.showInputDialog(alap, "Tápkábel az alaprajzra:",
                "Tápnyomvonal", JOptionPane.QUESTION_MESSAGE, null, nevek.toArray(), nevek.get(0));
        return v == null ? nevek.get(0) : v.toString();
    }
}
