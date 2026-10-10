package RajzKezeles;

import FoSzal.Funkciok;
import java.awt.Color;

/**
 * Falnézet: kötődoboz / lakáselosztó fölé függőleges drop a vezetési magasságig.
 */
public final class HelyisegDropService {

    private HelyisegDropService() {
    }

    public static void dropKotodobozhoz(Tervezo falAblak, RajzElem kd, String kabelNev) {
        if (falAblak == null || !falAblak.isFalNezetMod() || kd == null || falAblak.getFalNezetKontext() == null) {
            return;
        }
        TervRajz rajz = (TervRajz) falAblak.TervRajzLabel;
        double marany = falAblak.getFalNezetKontext().marany();
        double falMag = falAblak.getFalNezetKontext().falMagassagCm();
        double celCm = Math.min(KabelSzabalyMotor.VEZETESI_MAGASSAG_CM, falMag);
        int yPlafon = RajzCmSzamitas.cmToPixel(celCm, marany);
        int x = kd.EgyenesX1 + Math.max(1, kd.EgyenesX2) / 2;
        int yKd = kd.EgyenesY1 + Math.max(1, kd.EgyenesY2);
        if (Math.abs(yPlafon - yKd) < 4) {
            return;
        }
        String nev = kabelNev == null || kabelNev.isBlank() ? "Tápdrop" : kabelNev;
        String szin = "230,126,34";
        int id = falAblak.FoAblak.mysql.UjAlaprajzElem(falAblak.RajzId, "2", nev, nev,
                x + "", yKd + "", x + "", yPlafon + "", "0", 0.0, szin);
        if (id <= 0) {
            return;
        }
        new RajzElem(id, nev, 2, x, x, yKd, yPlafon,
                new Color(230, 126, 34), szin, 0.0, rajz, 0, nev, true);
        falAblak.ertesitFalNezetSzinkron(id, HelyisegMappa.keres(rajz, id));
        rajz.repaint();
    }

    public static void dropElosztohoz(Tervezo alap, String kabelNev) {
        RajzElem el = HelyisegAramkorService.keresEloszto(alap);
        if (el == null) {
            return;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        Tervezo fal = null;
        if (el.Tipus == 4) {
            // Falnézet ikon: a kapcsolt falnézeten drop.
        }
        FalSzinkronJelolo jel = keresJelolo(alap, el.getId());
        int falId = jel != null ? jel.falElemId : 0;
        if (falId <= 0) {
            return;
        }
        fal = alap.findNyitottFalNezetAblak(alaprajzId, falId);
        if (fal == null) {
            RajzElem falElem = keresFal(alap, falId);
            if (falElem != null) {
                RajzFalNezetService.openFalNezetFromWall(alap.FoAblak, alap, falElem);
                fal = alap.findNyitottFalNezetAblak(alaprajzId, falId);
            }
        }
        if (fal == null || !(fal.TervRajzLabel instanceof TervRajz)) {
            return;
        }
        RajzElem kdSzeru = keresIkonFalnezeten(fal, el.getId());
        if (kdSzeru != null) {
            dropKotodobozhoz(fal, kdSzeru, kabelNev);
        }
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

    private static RajzElem keresIkonFalnezeten(Tervezo fal, int id) {
        if (!(fal.TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        return HelyisegMappa.keres(rajz, id);
    }
}
