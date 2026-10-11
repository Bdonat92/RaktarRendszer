package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.awt.Color;
import java.awt.Component;

/**
 * Falnézet: kötődoboz / lakáselosztó fölé függőleges drop a vezetési magasságig.
 */
public final class HelyisegDropService {

    private HelyisegDropService() {
    }

    /** Falnézeti elem fölé függőleges szakasz a vezetési magasságig (kábel névvel). */
    public static boolean dropFalNezetElemhez(Tervezo falAblak, int falNezetElemId, String kabelNev) {
        if (falAblak == null || !falAblak.isFalNezetMod() || falNezetElemId <= 0
                || falAblak.getFalNezetKontext() == null) {
            return false;
        }
        RajzElem ikon = HelyisegMappa.keres((TervRajz) falAblak.TervRajzLabel, falNezetElemId);
        if (ikon == null) {
            return false;
        }
        return dropKotodobozhoz(falAblak, ikon, kabelNev) > 0;
    }

    /** @return létrehozott rajzelem id, vagy 0 */
    public static int dropKotodobozhoz(Tervezo falAblak, RajzElem kd, String kabelNev) {
        if (falAblak == null || !falAblak.isFalNezetMod() || kd == null || falAblak.getFalNezetKontext() == null) {
            return 0;
        }
        TervRajz rajz = (TervRajz) falAblak.TervRajzLabel;
        double marany = falAblak.getFalNezetKontext().marany();
        if (marany <= 0.0) {
            marany = falAblak.marany > 0.0 ? falAblak.marany : 1.0;
        }
        // Mennyezetig (fal magasság), nem a 230 cm vezetési magasságig.
        double falMag = falAblak.getFalNezetKontext().falMagassagCm();
        double celCm = falMag > 0.0 ? falMag : KabelSzabalyMotor.VEZETESI_MAGASSAG_CM;
        int yMennyezet = Math.max(1, RajzCmSzamitas.cmToPixel(celCm, marany));
        int x = kd.EgyenesX1 + Math.max(1, kd.EgyenesX2) / 2;
        // Tipus 4: Y1 = padlótól (alsó él), Y2 = magasság (log px) → teteje = Y1+Y2.
        int yAlul = kd.Tipus == 4
                ? kd.EgyenesY1 + Math.max(1, kd.EgyenesY2)
                : Math.max(kd.EgyenesY1, kd.EgyenesY2);
        if (yAlul >= yMennyezet) {
            // Az ikon már a mennyezetnél / felette — rövid stub felfelé nem kell.
            return 0;
        }
        int yFelso = yMennyezet;
        double hosszCm = RajzCmSzamitas.pixelToCm(yFelso - yAlul, marany);
        String nev = kabelNev == null || kabelNev.isBlank() ? "Tápdrop" : kabelNev;
        Color dropSzin = NyomvonalSzinService.biztositDolgozoSzin(falAblak);
        String szin = NyomvonalSzinService.rgbKod(dropSzin);
        // Falnézeten mindig gyökér (0): az ikon mappája lehet árva alaprajzi helyiség-id.
        int mappa = 0;
        int id = falAblak.FoAblak.mysql.UjAlaprajzElem(falAblak.RajzId, "2", nev, nev,
                x + "", yAlul + "", x + "", yFelso + "", String.valueOf(mappa), hosszCm, szin);
        if (id <= 0) {
            return 0;
        }
        RajzElem drop = new RajzElem(id, nev, 2, x, x, yAlul, yFelso,
                dropSzin, szin, hosszCm, rajz, mappa, nev, true);
        falAblak.ertesitFalNezetSzinkron(id, drop);
        rajz.repaint();
        falAblak.frissitHelyiFaKonnyitve();
        return id;
    }

    /** Lakáselosztó falnézetén is drop a mennyezetig. */
    public static boolean dropElosztohoz(Tervezo alap, String kabelNev) {
        int elosztoId = HelyisegAramkorService.keresElosztoElemId(alap);
        if (elosztoId <= 0) {
            return false;
        }
        Tervezo fal = falAblakElosztohoz(alap, elosztoId);
        if (fal == null) {
            return false;
        }
        NyomvonalSzinService.masolSzin(alap, fal);
        return dropFalNezetElemhez(fal, elosztoId, kabelNev);
    }

    /** KD + elosztó drop együtt. */
    public static int dropMindketto(Tervezo alap, Tervezo kdFalAblak, int kdElemId, String kabelNev) {
        Color c = NyomvonalSzinService.biztositDolgozoSzin(alap);
        if (kdFalAblak != null) {
            NyomvonalSzinService.masolSzin(alap, kdFalAblak);
        }
        int db = 0;
        if (dropEgyElemhez(alap, kdFalAblak, kdElemId, kabelNev)) {
            db++;
        }
        if (dropElosztohoz(alap, kabelNev)) {
            db++;
        }
        // Az alaprajzi táp ugyanazt a színt örökölje.
        if (alap != null) {
            alap.DolgozoSzin = c;
            alap.DolgozoSzinN = NyomvonalSzinService.rgbKod(c);
        }
        return db;
    }

    /**
     * Két falnézeti szerelvény fölé függőleges drop (pl. internet aljzat ↔ Modem kötődoboz).
     * Az első ablak opcionális (ha null, jelölő / nyitott falnézet alapján nyit).
     */
    public static int dropKetElemhez(Tervezo alap, Tervezo falAblak1, int elemId1, int elemId2, String kabelNev) {
        Color c = NyomvonalSzinService.biztositDolgozoSzin(alap);
        if (falAblak1 != null) {
            NyomvonalSzinService.masolSzin(alap, falAblak1);
        }
        int db = 0;
        if (dropEgyElemhez(alap, falAblak1, elemId1, kabelNev)) {
            db++;
        }
        if (dropEgyElemhez(alap, null, elemId2, kabelNev)) {
            db++;
        }
        if (alap != null) {
            alap.DolgozoSzin = c;
            alap.DolgozoSzinN = NyomvonalSzinService.rgbKod(c);
        }
        return db;
    }

    private static boolean dropEgyElemhez(Tervezo alap, Tervezo falAblak, int elemId, String kabelNev) {
        if (elemId <= 0) {
            return false;
        }
        if (falAblak != null && falAblak.isFalNezetMod()) {
            NyomvonalSzinService.masolSzin(alap, falAblak);
            if (dropFalNezetElemhez(falAblak, elemId, kabelNev)) {
                return true;
            }
            RajzElem e = HelyisegMappa.keres((TervRajz) falAblak.TervRajzLabel, elemId);
            return e != null && dropKotodobozhoz(falAblak, e, kabelNev) > 0;
        }
        Tervezo fal = falAblakElemhez(alap, elemId);
        if (fal == null) {
            return false;
        }
        NyomvonalSzinService.masolSzin(alap, fal);
        return dropFalNezetElemhez(fal, elemId, kabelNev);
    }

    private static Tervezo falAblakElosztohoz(Tervezo alap, int elosztoId) {
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        FalSzinkronJelolo jel = keresJelolo(alap, elosztoId);
        int falId = jel != null ? jel.falElemId : 0;
        if (falId <= 0) {
            // Nyitott falnézeteken keresünk.
            Tervezo nyitott = keresFalNezetAblakElemhez(alap, elosztoId);
            if (nyitott != null) {
                return nyitott;
            }
            return null;
        }
        Tervezo fal = alap.findNyitottFalNezetAblak(alaprajzId, falId);
        if (fal == null) {
            RajzElem falElem = keresFal(alap, falId);
            if (falElem != null) {
                RajzFalNezetService.openFalNezetFromWall(alap.FoAblak, alap, falElem);
                fal = alap.findNyitottFalNezetAblak(alaprajzId, falId);
            }
        }
        return fal;
    }

    private static Tervezo falAblakElemhez(Tervezo alap, int falNezetElemId) {
        Tervezo nyitott = keresFalNezetAblakElemhez(alap, falNezetElemId);
        if (nyitott != null) {
            return nyitott;
        }
        FalSzinkronJelolo jel = keresJelolo(alap, falNezetElemId);
        if (jel == null || jel.falElemId <= 0) {
            return null;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        Tervezo fal = alap.findNyitottFalNezetAblak(alaprajzId, jel.falElemId);
        if (fal == null) {
            RajzElem falElem = keresFal(alap, jel.falElemId);
            if (falElem != null) {
                RajzFalNezetService.openFalNezetFromWall(alap.FoAblak, alap, falElem);
                fal = alap.findNyitottFalNezetAblak(alaprajzId, jel.falElemId);
            }
        }
        return fal;
    }

    private static Tervezo keresFalNezetAblakElemhez(Tervezo alap, int elemId) {
        if (alap == null || alap.FoAblak == null || KezeloFelulet.ValtoAblak == null || elemId <= 0) {
            return null;
        }
        for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
            Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
            if (c instanceof Tervezo t && t.isFalNezetMod() && t.TervRajzLabel instanceof TervRajz fr) {
                if (HelyisegMappa.keres(fr, elemId) != null) {
                    return t;
                }
            }
        }
        return null;
    }

    private static FalSzinkronJelolo keresJelolo(Tervezo alap, int elemId) {
        if (!(alap.TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
            if (jel != null && jel.falNezetElemId == elemId) {
                return jel;
            }
        }
        return null;
    }

    private static RajzElem keresFal(Tervezo alap, int falId) {
        if (!(alap.TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        return HelyisegMappa.keres(rajz, falId);
    }
}
