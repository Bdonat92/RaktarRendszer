package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    /** Alaprajzon meglévő kötődoboz jelölő / ikon kiválasztása (összevont táp). */
    public static final int LEPES_KD_MEGLEVO = 7;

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
                : new String[] {"Plusz terület", "Kötődoboz…", "Később"};
        String szoveg = kellSzekreny
                ? "A háztartási helyiség alakja kész?\n"
                        + "Először a lakáselosztót tedd le: kattints a falra az alaprajzon.\n"
                        + "Falnézet → magasság beállítás → lerakás → alaprajzi pozíció → utána kötődoboz."
                : "A helyiség alakja kész?\n"
                        + "Kötődoboz: új (saját / bármely fal), vagy összevont meglévő KD a rajzról.";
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
                inditKotodobozLepest(alap, mappaId);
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
        if (HelyisegAramkorService.keresElosztoElemId(alap) > 0) {
            return false;
        }
        return true;
    }

    /**
     * Kötődoboz módok: új saját falra / új bármely falra / összevont meglévő.
     */
    static void inditKotodobozLepest(Tervezo alap, int mappaId) {
        if (alap == null || mappaId <= 0) {
            return;
        }
        alap.aktivHelyisegMappaId = mappaId;
        String[] opciok = {
                "Új KD – saját falra",
                "Új KD – bármely falra",
                "Összevont: meglévő KD",
                "Később"
        };
        int v = JOptionPane.showOptionDialog(alap,
                "Hogyan legyen a helyiség kötődoboza?\n\n"
                        + "• Saját fal: csak ennek a helyiségnek a falain.\n"
                        + "• Bármely fal: korábban lerakott falra is (pl. szomszédos helyiség fala).\n"
                        + "• Összevont: már lerakott kötődobozhoz rendelés (közös táp).",
                "Kötődoboz",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciok, opciok[0]);
        if (v == 0) {
            alap.helyisegKdBarmelyFal = false;
            varVarFalKattintasra(alap, mappaId, LEPES_FAL_KD,
                    "Kattints a helyiség falára, ahová a kötődoboz kerül.");
        } else if (v == 1) {
            alap.helyisegKdBarmelyFal = true;
            varVarFalKattintasra(alap, mappaId, LEPES_FAL_KD,
                    "Kattints bármely fali szerelés falvonalra (saját vagy korábbi helyiség), ahová a kötődoboz kerül.");
        } else if (v == 2) {
            inditMeglevoKdValasztast(alap, mappaId);
        } else {
            alap.helyisegVarazsloLepes = LEPES_NINCS;
            alap.helyisegKdBarmelyFal = false;
            alap.frissitAllapotUzenet("Kötődoboz lépés későbbre halasztva.");
        }
    }

    static void inditMeglevoKdValasztast(Tervezo alap, int mappaId) {
        List<MeglevoKd> lista = listazMeglevoKotodobozok(alap);
        if (lista.isEmpty()) {
            JOptionPane.showMessageDialog(alap,
                    "Nincs még kötődoboz a rajzon.\nVálassz „Új KD” módot, vagy tedd le előbb egy kötődobozt.",
                    "Összevont kötődoboz", JOptionPane.INFORMATION_MESSAGE);
            inditKotodobozLepest(alap, mappaId);
            return;
        }
        String[] cimkek = new String[lista.size() + 1];
        cimkek[0] = "→ Kattintással a rajzról";
        for (int i = 0; i < lista.size(); i++) {
            cimkek[i + 1] = lista.get(i).cimke;
        }
        Object valaszt = JOptionPane.showInputDialog(alap,
                "Válaszd ki a közös (összevont) kötődobozt,\n"
                        + "vagy kattints a rajzon a jelölőre:",
                "Összevont kötődoboz", JOptionPane.QUESTION_MESSAGE, null, cimkek, cimkek[0]);
        if (valaszt == null) {
            inditKotodobozLepest(alap, mappaId);
            return;
        }
        if (cimkek[0].equals(valaszt)) {
            alap.helyisegKdBarmelyFal = false;
            varVarFalKattintasra(alap, mappaId, LEPES_KD_MEGLEVO,
                    "Kattints a rajzon egy meglévő kötődoboz jelölőjére (összevont táp).");
            return;
        }
        for (MeglevoKd kd : lista) {
            if (kd.cimke.equals(valaszt)) {
                meglévőKdHozzarendel(alap, mappaId, kd.falNezetElemId);
                return;
            }
        }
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
        if (lepes == LEPES_KD_MEGLEVO) {
            return meglevoKdKattintas(alap, sx, sy);
        }
        if (lepes != LEPES_FAL_SZEKRENY && lepes != LEPES_FAL_KD) {
            return false;
        }
        RajzElem fal = RajzFalNezetService.resolveFalElemAlaprajzKattintas(alap, sx, sy);
        if (fal == null || !PlanWallRules.isFalVonal(fal)) {
            alap.frissitAllapotUzenet(lepes == LEPES_FAL_KD && alap.helyisegKdBarmelyFal
                    ? "Kattints egy fali szerelés falvonalra (bármely helyiség)."
                    : "Kattints egy fali szerelés falvonalra ebben a helyiségben.");
            return true;
        }
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        int hid = HelyisegMappa.helyisegIdElemhez(rajz, fal);
        boolean barmelyFal = lepes == LEPES_FAL_KD && alap.helyisegKdBarmelyFal;
        if (!barmelyFal && alap.aktivHelyisegMappaId > 0 && hid != alap.aktivHelyisegMappaId) {
            alap.frissitAllapotUzenet("Ez a fal másik helyiségé. Kattints a most rajzolt szoba falára,"
                    + " vagy válaszd a „bármely falra” módot.");
            return true;
        }
        nyitFalNezetet(alap, fal, lepes);
        return true;
    }

    static boolean meglevoKdKattintas(Tervezo alap, int sx, int sy) {
        if (!(alap.TervRajzLabel instanceof TervRajz rajz)) {
            return true;
        }
        FalSzinkronJelolo jel = rajz.talalFalSzinkronJeloloKepponton(sx, sy);
        if (jel != null && jel.falNezetElemId > 0 && jel.megjelenit
                && SzerelvenyTaxonomia.osztalyoz(jel) == SzerelvenyOsztaly.KÖTŐDOBOZ) {
            meglévőKdHozzarendel(alap, alap.aktivHelyisegMappaId, jel.falNezetElemId);
            return true;
        }
        RajzElem ikon = rajz.LekerElem(sx, sy);
        if (ikon != null && ikon.Tipus == 4 && ikon.Megjelenit
                && SzerelvenyTaxonomia.osztalyoz(ikon) == SzerelvenyOsztaly.KÖTŐDOBOZ) {
            meglévőKdHozzarendel(alap, alap.aktivHelyisegMappaId, ikon.getId());
            return true;
        }
        alap.frissitAllapotUzenet("Kattints egy meglévő kötődoboz jelölőjére / ikonjára az alaprajzon.");
        return true;
    }

    static void nyitFalNezetet(Tervezo alap, RajzElem fal, int falLepes) {
        int mappa = alap.aktivHelyisegMappaId;
        int celLepes = falLepes == LEPES_FAL_SZEKRENY ? LEPES_SZEKRENY : LEPES_KD;
        alap.helyisegVarazsloLepes = celLepes;
        RajzFalNezetService.openFalNezetFromWall(alap.FoAblak, alap, fal);
        Tervezo falAblak = alap.findNyitottFalNezetAblak(
                Funkciok.SzovegSzamma(alap.RajzId), fal.getId());
        if (falAblak == null) {
            return;
        }
        falAblak.aktivHelyisegMappaId = mappa;
        falAblak.helyisegVarazsloLepes = celLepes;
        falAblak.helyisegElsoSzoba = alap.helyisegElsoSzoba;
        falAblak.helyisegVarazsloFalNezetElemId = 0;
        falAblak.helyisegKdBarmelyFal = alap.helyisegKdBarmelyFal;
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
        falAblak.EszkozNev = SzekrenyService.ESZKOZ_NEV;
        falAblak.szekrenyEszkozLerakas = true;
        falAblak.biztositsFalIkonPozicioSav();
        falAblak.frissitFalIkonPozicioSavLathato(true);
        if (falAblak.TervRajzLabel instanceof TervRajz rajz) {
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
        if (falNezetElemId > 0 && alap != null && alap.FoAblak != null) {
            int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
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
        ugorjAlaprajzra(alap);
        inditKotodobozLepest(alap, mappa);
    }

    static void kotodobozPozicioKesz(Tervezo alap, Tervezo falAblak, int falNezetElemId) {
        int mappa = alap.aktivHelyisegMappaId > 0 ? alap.aktivHelyisegMappaId : falAblak.aktivHelyisegMappaId;
        falAblak.helyisegVarazsloLepes = LEPES_NINCS;
        alap.helyisegElsoSzoba = false;
        alap.helyisegKdBarmelyFal = false;

        int korId = HelyisegAramkorService.biztositsKismegszakito(alap, mappa, falNezetElemId);

        String kabel = valasztKabelt(alap);
        if (kabel == null) {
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

        int dropDb = HelyisegDropService.dropMindketto(alap, falAblak, falNezetElemId, kabel);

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

    /** Meglévő KD → opcionális kismegszakító; táp opcionális. */
    static void meglévőKdHozzarendel(Tervezo alap, int mappaId, int kdElemId) {
        if (alap == null || mappaId <= 0 || kdElemId <= 0) {
            return;
        }
        alap.helyisegVarazsloLepes = LEPES_NINCS;
        alap.helyisegKdBarmelyFal = false;
        alap.helyisegElsoSzoba = false;
        alap.aktivHelyisegMappaId = mappaId;

        String[] kismegOp = {"Igen", "Nem"};
        int kismeg = JOptionPane.showOptionDialog(alap,
                "Kell új kismegszakító a lakáselosztóba ehhez az összevont kötődobozhoz?\n"
                        + "Közös tápnál általában NEM kell (már van kismegszakító).",
                "Összevont kötődoboz",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, kismegOp, kismegOp[1]);
        int korId = 0;
        if (kismeg == 0) {
            korId = HelyisegAramkorService.biztositsKismegszakito(alap, mappaId, kdElemId);
        }

        String[] tapOp = {"Igen", "Nem"};
        int tap = JOptionPane.showOptionDialog(alap,
                "A helyiség a meglévő (összevont) kötődobozhoz lett rendelve"
                        + (korId > 0 ? " — áramkör #" + korId : "") + ".\n\n"
                        + "Szeretnél új tápkábelt is rajzolni (lakáselosztó ↔ kötődoboz)?\n"
                        + "Közös tápnál általában NEM kell (a kábel már megvan).",
                "Összevont kötődoboz",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, tapOp, tapOp[1]);
        if (tap == 0) {
            String kabel = valasztKabelt(alap);
            if (kabel != null && !kabel.isBlank()) {
                Tervezo.TobbEszkozNyomvonalNode fa = KabelSzabalyMotor.egyEszkozbol(alap.FoAblak.mysql, kabel);
                HelyisegDropService.dropMindketto(alap, null, kdElemId, kabel);
                alap.helyisegVarazsloLepes = LEPES_TAP;
                ugorjAlaprajzra(alap);
                final String k = kabel;
                final Tervezo.TobbEszkozNyomvonalNode f = fa;
                SwingUtilities.invokeLater(() -> {
                    alap.inditTapNyomvonalRajzolast(k, f);
                    alap.frissitAllapotUzenet("Összevont KD + új táp: rajzold a nyomvonalat (" + k
                            + "). Jobb klikk = kész.");
                });
                return;
            }
        }
        alap.frissitAllapotUzenet("Összevont kötődoboz: a helyiség a meglévő KD-hez van rendelve"
                + (korId > 0 ? " (áramkör #" + korId + ")" : "")
                + (kismeg == 0 ? "" : " — új kismegszakító nélkül") + ".");
        ugorjAlaprajzra(alap);
    }

    static List<MeglevoKd> listazMeglevoKotodobozok(Tervezo alap) {
        Map<Integer, MeglevoKd> map = new LinkedHashMap<>();
        if (alap == null || !(alap.TervRajzLabel instanceof TervRajz rajz)) {
            return new ArrayList<>();
        }
        for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
            if (jel == null || jel.falNezetElemId <= 0 || !jel.megjelenit) {
                continue;
            }
            if (SzerelvenyTaxonomia.osztalyoz(jel) != SzerelvenyOsztaly.KÖTŐDOBOZ) {
                continue;
            }
            String cim = jel.cimke == null || jel.cimke.isBlank()
                    ? ("KD #" + jel.falNezetElemId) : jel.cimke.trim();
            map.putIfAbsent(jel.falNezetElemId, new MeglevoKd(jel.falNezetElemId, cim));
        }
        for (RajzElem e : rajz.Elemek) {
            if (e == null || e.Tipus != 4 || !e.Megjelenit || e.getId() <= 0) {
                continue;
            }
            if (SzerelvenyTaxonomia.osztalyoz(e) != SzerelvenyOsztaly.KÖTŐDOBOZ) {
                continue;
            }
            String cim = e.nev == null || e.nev.isBlank() ? ("KD #" + e.getId()) : e.nev.trim();
            map.putIfAbsent(e.getId(), new MeglevoKd(e.getId(), cim + " (alaprajz)"));
        }
        return new ArrayList<>(map.values());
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
        return valasztKabelt(alap,
                "Válaszd ki a tápkábelt („" + KabelSzabalyMotor.KABEL_KATEGORIA + "”):",
                "Tápnyomvonal kábel");
    }

    static String valasztKabelt(Tervezo alap, String uzenet, String cim) {
        java.util.List<String> nevek = KabelSzabalyMotor.eszkozNevek(alap.FoAblak.mysql);
        if (nevek == null || nevek.isEmpty()) {
            JOptionPane.showMessageDialog(alap,
                    "Nincs eszköz a „" + KabelSzabalyMotor.KABEL_KATEGORIA + "” mappában.",
                    cim, JOptionPane.WARNING_MESSAGE);
            return null;
        }
        Object v = JOptionPane.showInputDialog(alap, uzenet, cim,
                JOptionPane.QUESTION_MESSAGE, null, nevek.toArray(), nevek.get(0));
        return v == null ? null : v.toString();
    }

    static final class MeglevoKd {
        final int falNezetElemId;
        final String cimke;

        MeglevoKd(int falNezetElemId, String cimke) {
            this.falNezetElemId = falNezetElemId;
            this.cimke = cimke;
        }
    }
}
