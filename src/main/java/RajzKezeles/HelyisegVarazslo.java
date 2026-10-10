package RajzKezeles;

import FoSzal.KezeloFelulet;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Helyiség kész → plusz terület / falra kattintás (lakáselosztó, majd kötődoboz).
 */
public final class HelyisegVarazslo {

    public static final int LEPES_NINCS = 0;
    public static final int LEPES_KD = 2;
    public static final int LEPES_TAP = 3;
    /** Alaprajzon kattints a falra, ahová a lakáselosztó kerül. */
    public static final int LEPES_FAL_SZEKRENY = 4;
    /** Alaprajzon kattints a falra, ahová a kötődoboz kerül. */
    public static final int LEPES_FAL_KD = 5;
    /** Falnézet: lakáselosztó ikon lerakása. */
    public static final int LEPES_SZEKRENY = 6;

    private HelyisegVarazslo() {
    }

    public static void kerdezTovabb(Tervezo alap, int mappaId) {
        if (alap == null || mappaId <= 0) {
            return;
        }
        alap.aktivHelyisegMappaId = mappaId;
        boolean kellSzekreny = kellLakaseloszto(alap);
        String[] opciok = kellSzekreny
                ? new String[] {"Plusz terület", "Lakáselosztó a falra", "Később"}
                : new String[] {"Plusz terület", "Kötődoboz a falra", "Később"};
        String szoveg = kellSzekreny
                ? "A háztartási helyiség alakja kész?\n"
                        + "Először a lakáselosztót tedd le: kattints a falra az alaprajzon.\n"
                        + "A kötődoboz (ebben a helyiségben is lesz) utána jön, szintén falra kattintva."
                : "A helyiség alakja kész?\n"
                        + "Kötődoboz: kattints a falra az alaprajzon (nem listából).";
        int v = JOptionPane.showOptionDialog(alap, szoveg, "Helyiség",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciok, opciok[1]);
        if (v == 0) {
            alap.helyisegKiegeszites = true;
            alap.allapot = HelyisegRajzService.ALLAPOT_SAROK1;
            alap.frissitAllapotUzenet("Plusz terület: két átellenes sarok.");
            return;
        }
        if (v == 1) {
            if (kellSzekreny) {
                varVarFalKattintasra(alap, mappaId, LEPES_FAL_SZEKRENY,
                        "Kattints a falra, ahová a lakáselosztó kerül. A falnézet a belső oldalról nyílik.");
            } else {
                varVarFalKattintasra(alap, mappaId, LEPES_FAL_KD,
                        "Kattints a falra, ahová a kötődoboz kerül.");
            }
        }
    }

    static boolean kellLakaseloszto(Tervezo alap) {
        return HelyisegAramkorService.keresEloszto(alap) == null;
    }

    public static void varVarFalKattintasra(Tervezo alap, int mappaId, int lepes, String uzenet) {
        alap.aktivHelyisegMappaId = mappaId;
        alap.helyisegVarazsloLepes = lepes;
        alap.allapot = -1;
        alap.frissitAllapotUzenet(uzenet);
    }

    public static boolean falKattintas(Tervezo alap, int sx, int sy) {
        if (alap == null || !alap.isAlaprajzMod()) {
            return false;
        }
        int lepes = alap.helyisegVarazsloLepes;
        if (lepes != LEPES_FAL_SZEKRENY && lepes != LEPES_FAL_KD) {
            return false;
        }
        RajzElem fal = RajzFalNezetService.resolveFalElemAlaprajzKattintas(alap, sx, sy);
        if (fal == null || !PlanWallRules.isFalVonal(fal)) {
            alap.frissitAllapotUzenet("Kattints egy fali szerelés falvonalra ebben a helyiségben.");
            return true;
        }
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        int hid = HelyisegMappa.helyisegIdElemhez(rajz, fal);
        if (alap.aktivHelyisegMappaId > 0 && hid != alap.aktivHelyisegMappaId) {
            alap.frissitAllapotUzenet("Ez a fal másik helyiségé. Kattints a most rajzolt szoba falára.");
            return true;
        }
        nyitFalNezetet(alap, fal, lepes);
        return true;
    }

    static void nyitFalNezetet(Tervezo alap, RajzElem fal, int falLepes) {
        int mappa = alap.aktivHelyisegMappaId;
        int celLepes = falLepes == LEPES_FAL_SZEKRENY ? LEPES_SZEKRENY : LEPES_KD;
        alap.helyisegVarazsloLepes = celLepes;
        RajzFalNezetService.openFalNezetFromWall(alap.FoAblak, alap, fal);
        Tervezo falAblak = alap.findNyitottFalNezetAblak(
                FoSzal.Funkciok.SzovegSzamma(alap.RajzId), fal.getId());
        if (falAblak == null) {
            return;
        }
        falAblak.aktivHelyisegMappaId = mappa;
        falAblak.helyisegVarazsloLepes = celLepes;
        falAblak.helyisegElsoSzoba = alap.helyisegElsoSzoba;
        if (celLepes == LEPES_SZEKRENY && falAblak.EszkozTarAblak != null) {
            falAblak.EszkozTarAblak.alkalmazEszkozValasztas(SzekrenyService.ESZKOZ_NEV);
            falAblak.frissitAllapotUzenet("Tedd a lakáselosztót a falra (belső oldal). Utána a kötődoboz következik.");
        } else if (celLepes == LEPES_KD) {
            String kdNev = kotodobozEszkozNev(alap);
            if (kdNev != null && falAblak.EszkozTarAblak != null) {
                falAblak.EszkozTarAblak.alkalmazEszkozValasztas(kdNev);
            }
            falAblak.frissitAllapotUzenet("Tedd a kötődobozt a falra (belső oldalról nézve).");
        }
    }

    public static void szekrenyLerakva(Tervezo falAblak, RajzElem szekreny) {
        if (falAblak == null || szekreny == null || falAblak.helyisegVarazsloLepes != LEPES_SZEKRENY) {
            return;
        }
        Tervezo alap = alaprajzAblak(falAblak);
        int mappa = alap.aktivHelyisegMappaId;
        falAblak.helyisegVarazsloLepes = LEPES_NINCS;
        varVarFalKattintasra(alap, mappa, LEPES_FAL_KD,
                "Lakáselosztó kész. Kattints a falra, ahová a kötődoboz kerül (a háztartásiban is lesz KD).");
        if (KezeloFelulet.ValtoAblak != null) {
            SwingUtilities.invokeLater(() -> {
                try {
                    KezeloFelulet.ValtoAblak.setSelectedComponent(alap);
                } catch (Exception ignore) {
                }
            });
        }
    }

    public static void kotodobozLerakva(Tervezo falAblak, RajzElem kd) {
        if (falAblak == null || kd == null || falAblak.helyisegVarazsloLepes != LEPES_KD) {
            return;
        }
        Tervezo alap = alaprajzAblak(falAblak);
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
        alap.helyisegElsoSzoba = false;
        if (kabel != null && !kabel.isBlank() && alap.EszkozTarAblak != null) {
            if (KezeloFelulet.ValtoAblak != null) {
                try {
                    KezeloFelulet.ValtoAblak.setSelectedComponent(alap);
                } catch (Exception ignore) {
                }
            }
            alap.EszkozTarAblak.alkalmazEszkozValasztas(kabel);
            if (fa != null) {
                alap.beallitNyomvonalFat(fa);
            }
            alap.frissitAllapotUzenet("Rajzold meg kézzel a tápnyomvonalat a lakáselosztó és a kötődoboz között ("
                    + kabel + ").");
        } else {
            alap.frissitAllapotUzenet("Kötődoboz kész"
                    + (korId > 0 ? ", áramkör #" + korId : "")
                    + ".");
        }
    }

    static Tervezo alaprajzAblak(Tervezo falAblak) {
        if (falAblak.isFalNezetMod() && falAblak.getFalNezetKontext() != null) {
            Tervezo alap = falAblak.findNyitottTervezoRajzId(falAblak.getFalNezetKontext().alaprajzRajzId());
            if (alap != null) {
                return alap;
            }
        }
        return falAblak;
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
