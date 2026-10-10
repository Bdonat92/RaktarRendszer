package RajzKezeles;

import FoSzal.KezeloFelulet;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Helyiség kész → falra kattintás → falnézet lerakás → alaprajzi pozíció → kapcsolat (választható kábel).
 */
public final class HelyisegVarazslo {

    public static final int LEPES_NINCS = 0;
    public static final int LEPES_KD = 2;
    public static final int LEPES_TAP = 3;
    /** Alaprajzon kattints a falra, ahová a lakáselosztó kerül. */
    public static final int LEPES_FAL_SZEKRENY = 4;
    /** Alaprajzon kattints a falra, ahová a kötődoboz kerül. */
    public static final int LEPES_FAL_KD = 5;
    /** Falnézet + alaprajzi pozicionálás: lakáselosztó. */
    public static final int LEPES_SZEKRENY = 6;

    private HelyisegVarazslo() {
    }

    public static void kerdezTovabb(Tervezo alap, int mappaId) {
        if (alap == null || mappaId <= 0) {
            return;
        }
        alap.aktivHelyisegMappaId = mappaId;
        boolean kellSzekreny = kellLakaseloszto(alap, mappaId);
        String[] opciok = kellSzekreny
                ? new String[] {"Plusz terület", "Lakáselosztó a falra", "Később"}
                : new String[] {"Plusz terület", "Kötődoboz a falra", "Később"};
        String szoveg = kellSzekreny
                ? "A háztartási helyiség alakja kész?\n"
                        + "Először a lakáselosztót tedd le: kattints a falra az alaprajzon.\n"
                        + "Falnézet → magasság beállítás → lerakás → alaprajzi pozíció → utána kötődoboz."
                : "A helyiség alakja kész?\n"
                        + "Kötődoboz: kattints a falra. Lerakás után az alaprajzon véglegesíted a pozíciót, majd választhatsz kábelt.";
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

    /** Lakáselosztó kell, ha a rajzon nincs élő (nem törölt) elosztó. */
    static boolean kellLakaseloszto(Tervezo alap) {
        return kellLakaseloszto(alap, alap != null ? alap.aktivHelyisegMappaId : 0);
    }

    static boolean kellLakaseloszto(Tervezo alap, int mappaId) {
        if (alap == null) {
            return true;
        }
        // Élő elosztó: alaprajzi ikon / élő falhoz kötött jelölő / érvényes falnézet.
        if (HelyisegAramkorService.keresElosztoElemId(alap) > 0) {
            return false;
        }
        // Nincs élő elosztó → mindig lakáselosztó (háztartási / újrarajzolás törlés után).
        return true;
    }

    public static void varVarFalKattintasra(Tervezo alap, int mappaId, int lepes, String uzenet) {
        alap.aktivHelyisegMappaId = mappaId;
        alap.helyisegVarazsloLepes = lepes;
        alap.helyisegVarazsloFalNezetElemId = 0;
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
        falAblak.helyisegVarazsloFalNezetElemId = 0;
        SwingUtilities.invokeLater(() -> {
            if (celLepes == LEPES_SZEKRENY) {
                aktivalSzekrenyEszkozt(falAblak);
            } else {
                aktivalKotodobozEszkozt(falAblak);
            }
        });
    }

    /** Falnézet: lakáselosztó eszköz + magasság sáv + látható ikon a kurzor alatt. */
    public static void aktivalSzekrenyEszkozt(Tervezo falAblak) {
        if (falAblak == null || !falAblak.isFalNezetMod()) {
            return;
        }
        if (falAblak.FoAblak != null && falAblak.FoAblak.mysql != null) {
            SzekrenyService.ensureSchema(falAblak.FoAblak.mysql);
        }
        if (falAblak.EszkozTarAblak != null) {
            falAblak.EszkozTarAblak.alkalmazEszkozValasztas(SzekrenyService.ESZKOZ_NEV);
        }
        // Biztosan beállítjuk, ha az eszköztárban nem volt találat / hiányzott az ikon.
        falAblak.EszkozNev = SzekrenyService.ESZKOZ_NEV;
        falAblak.allapot = 7;
        falAblak.szekrenyEszkozLerakas = true;
        falAblak.biztositsFalIkonPozicioSav();
        falAblak.frissitFalIkonPozicioSavLathato(true);
        if (falAblak.TervRajzLabel instanceof TervRajz rajz) {
            rajz.folyamatos = 3;
            rajz.icon = SzekrenyService.elonezetIkon(falAblak.FoAblak);
            rajz.repaint();
        }
        falAblak.frissitAllapotUzenet(
                "Lakáselosztó: állíts magasságot / peremet az alsó sávban, tedd a falra. Utána az alaprajzon véglegesíted a pozíciót.");
    }

    public static void aktivalKotodobozEszkozt(Tervezo falAblak) {
        if (falAblak == null || !falAblak.isFalNezetMod()) {
            return;
        }
        String kdNev = kotodobozEszkozNev(falAblak);
        if (kdNev != null && falAblak.EszkozTarAblak != null) {
            falAblak.EszkozTarAblak.alkalmazEszkozValasztas(kdNev);
        }
        falAblak.biztositsFalIkonPozicioSav();
        falAblak.frissitFalIkonPozicioSavLathato(true);
        falAblak.frissitAllapotUzenet(
                "Kötődoboz: magasság / perem az alsó sávban, tedd a falra. Utána az alaprajzon véglegesíted a pozíciót, majd kábel.");
    }

    /**
     * Falnézeti mentés után: még ne lépjünk tovább — várjuk az alaprajzi pozíció kattintását.
     */
    public static void megjegyezLerakottFalNezetElemet(Tervezo falAblak, RajzElem elem) {
        if (falAblak == null || elem == null) {
            return;
        }
        int lepes = falAblak.helyisegVarazsloLepes;
        if (lepes != LEPES_SZEKRENY && lepes != LEPES_KD) {
            return;
        }
        falAblak.helyisegVarazsloFalNezetElemId = elem.getId();
        Tervezo alap = alaprajzAblak(falAblak);
        if (alap != null) {
            alap.helyisegVarazsloLepes = lepes;
            alap.helyisegVarazsloFalNezetElemId = elem.getId();
            alap.aktivHelyisegMappaId = falAblak.aktivHelyisegMappaId;
        }
    }

    /** Alaprajzi gyors pozíció (állapot 63) mentése után — kapcsolat / következő lépés. */
    public static boolean alaprajzPozicioKesz(Tervezo alap, Tervezo falAblak, int falNezetElemId) {
        if (alap == null) {
            return false;
        }
        Tervezo forras = falAblak != null ? falAblak : alap;
        int lepes = forras.helyisegVarazsloLepes;
        if (lepes != LEPES_SZEKRENY && lepes != LEPES_KD) {
            lepes = alap.helyisegVarazsloLepes;
        }
        int elemId = falNezetElemId > 0 ? falNezetElemId : forras.helyisegVarazsloFalNezetElemId;
        if (lepes == LEPES_SZEKRENY) {
            szekrenyPozicioKesz(alap, forras, elemId);
            return true;
        }
        if (lepes == LEPES_KD) {
            kotodobozPozicioKesz(alap, forras, elemId);
            return true;
        }
        return false;
    }

    static void szekrenyPozicioKesz(Tervezo alap, Tervezo falAblak, int falNezetElemId) {
        int mappa = alap.aktivHelyisegMappaId > 0 ? alap.aktivHelyisegMappaId
                : (falAblak != null ? falAblak.aktivHelyisegMappaId : 0);
        if (falAblak != null) {
            falAblak.helyisegVarazsloLepes = LEPES_NINCS;
            falAblak.varakozoSzekrenyMegnyitasTorol();
        }
        // Sor × modul BEKÉRÉS most (kötődoboz / kismeg előtt), különben a kismeg 2×12-t lopna be.
        if (falNezetElemId > 0 && alap != null && alap.FoAblak != null) {
            int alaprajzId = FoSzal.Funkciok.SzovegSzamma(alap.RajzId);
            if (alap.isFalNezetMod() && alap.getFalNezetKontext() != null) {
                alaprajzId = alap.getFalNezetKontext().alaprajzRajzId();
            }
            int szekrenyRajzId = SzekrenyService.biztositsSzekrenyRajz(
                    alap.FoAblak.mysql, alaprajzId, falNezetElemId,
                    SzekrenyService.ESZKOZ_NEV, alap);
            if (szekrenyRajzId <= 0) {
                alap.frissitAllapotUzenet("Lakáselosztó méret megadása megszakítva — később a szekrény "
                        + "dupla kattintásával is beállítható. Most a kötődoboz következik.");
            }
        }
        // Szerkesztő nézet csak a kismegszakítónál nyílik — most a kötődoboz falválasztása jön.
        ugorjAlaprajzra(alap);
        JOptionPane.showMessageDialog(alap,
                "Lakáselosztó pozíciója kész.\n\n"
                        + "Következő lépés: kötődoboz.\n"
                        + "Kattints a falra az alaprajzon, ahová a kötődoboz kerül.\n"
                        + "A falnézeten magasság / perem, majd ismét alaprajzi pozíció.",
                "Kötődoboz lerakása", JOptionPane.INFORMATION_MESSAGE);
        varVarFalKattintasra(alap, mappa, LEPES_FAL_KD,
                "Kattints a falra, ahová a kötődoboz kerül.");
    }

    static void kotodobozPozicioKesz(Tervezo alap, Tervezo falAblak, int falNezetElemId) {
        int mappa = alap.aktivHelyisegMappaId > 0 ? alap.aktivHelyisegMappaId : falAblak.aktivHelyisegMappaId;
        falAblak.helyisegVarazsloLepes = LEPES_NINCS;
        alap.helyisegElsoSzoba = false;

        // 1) Kismegszakító a lakáselosztóba (láthatóan is frissül a szekrény-nézet).
        int korId = HelyisegAramkorService.biztositsKismegszakito(alap, mappa, falNezetElemId);

        // 2) Kábel választás.
        String kabel = valasztKabelt(alap);
        if (kabel == null) {
            // Mégsem — de a kismegszakító már bent van.
            alap.helyisegVarazsloLepes = LEPES_NINCS;
            alap.frissitAllapotUzenet("Kábelválasztás megszakítva. A kismegszakító a lakáselosztóban van"
                    + (korId > 0 ? " (áramkör #" + korId + ")" : "") + ".");
            ugorjAlaprajzra(alap);
            return;
        }
        if (kabel.isBlank()) {
            kabel = "NYM-J";
        }
        Tervezo.TobbEszkozNyomvonalNode fa = KabelSzabalyMotor.egyEszkozbol(alap.FoAblak.mysql, kabel);
        if (fa == null) {
            fa = KabelSzabalyMotor.sablon(alap.FoAblak.mysql, SzerelvenyOsztaly.ELÓSZTÓ);
            if (fa != null) {
                kabel = fa.nev;
            }
        }

        // 3) Automatikus függőleges drop a KD és a lakáselosztó falnézetén.
        int dropDb = HelyisegDropService.dropMindketto(alap, falAblak, falNezetElemId, kabel);

        // 4) Alaprajz: töréspontos tápnyomvonal rajzolás.
        alap.helyisegVarazsloLepes = LEPES_TAP;
        ugorjAlaprajzra(alap);
        final String kabelFinal = kabel;
        final Tervezo.TobbEszkozNyomvonalNode faFinal = fa;
        final int korFinal = korId;
        final int dropFinal = dropDb;
        SwingUtilities.invokeLater(() -> {
            alap.inditTapNyomvonalRajzolast(kabelFinal, faFinal);
            alap.frissitAllapotUzenet("Táp: falnézeti drop "
                    + (dropFinal > 0 ? dropFinal + " db kész. " : "nem jött létre — ellenőrizd a falnézetet. ")
                    + (korFinal > 0 ? "Áramkör #" + korFinal + ". " : "")
                    + "Alaprajz: kattints a kezdőpontra, majd a töréspontokra (" + kabelFinal
                    + "). Jobb klikk = kész.");
        });
    }

    static void ugorjAlaprajzra(Tervezo alap) {
        if (alap == null || KezeloFelulet.ValtoAblak == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                KezeloFelulet.ValtoAblak.setSelectedComponent(alap);
            } catch (Exception ignore) {
            }
        });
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
        if (nevek == null || nevek.isEmpty()) {
            JOptionPane.showMessageDialog(alap,
                    "Nincs eszköz a „" + KabelSzabalyMotor.KABEL_KATEGORIA + "” mappában.",
                    "Tápnyomvonal kábel", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        Object v = JOptionPane.showInputDialog(alap,
                "Válaszd ki a tápkábelt („" + KabelSzabalyMotor.KABEL_KATEGORIA + "”):",
                "Tápnyomvonal kábel", JOptionPane.QUESTION_MESSAGE, null, nevek.toArray(), nevek.get(0));
        return v == null ? null : v.toString();
    }
}
