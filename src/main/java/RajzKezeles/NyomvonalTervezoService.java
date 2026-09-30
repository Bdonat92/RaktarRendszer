package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import javax.swing.JOptionPane;

/**
 * Felismerés + topológia + előnézet + párbeszéd.
 */
public final class NyomvonalTervezoService {

    private NyomvonalTervezoService() {
    }

    public static void indit(Tervezo alap) {
        if (alap == null || !alap.isAlaprajzMod() || !(alap.TervRajzLabel instanceof TervRajz rajz)) {
            return;
        }
        if (!alap.vanBeallitottMeretarany()) {
            alap.jelezMeretaranyKell();
            return;
        }
        NyomvonalTerv terv = epit(alap);
        if (terv.csoportok.isEmpty() && terv.helyisegek.isEmpty()) {
            JOptionPane.showMessageDialog(alap,
                    "Nem találtam fali szerelés falvonalat vagy szerelvényt a nyomvonal-tervezéshez.",
                    "Nyomvonal tervezése", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        rajz.nyomvonalTerv = terv;
        rajz.repaint();
        NyomvonalTervDialog.mutat(alap, terv);
    }

    public static NyomvonalTerv epit(Tervezo alap) {
        NyomvonalTerv terv = new NyomvonalTerv();
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        terv.graf = new FalMentiGraf(rajz, alap.marany);
        terv.helyisegek.addAll(HelyisegFelismero.felismer(rajz, alap.marany));
        gyujtSzerelvenyek(alap, rajz, terv);
        Mysql mysql = alap.FoAblak.mysql;
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        NyomvonalCsoportolo.csoportosit(terv, mysql, alaprajzId);
        for (NyomvonalCsoport g : terv.csoportok) {
            g.kabelFa = KabelSzabalyMotor.sablon(mysql, g.osztaly);
        }
        TopologiaOptimalizalo.optimalizal(terv);
        NyomvonalPlanner.tervezGeometriat(terv, rajz, alap.marany);
        return terv;
    }

    public static void ujraszamol(Tervezo alap, NyomvonalTerv terv) {
        TopologiaOptimalizalo.optimalizal(terv);
        NyomvonalPlanner.tervezGeometriat(terv, (TervRajz) alap.TervRajzLabel, alap.marany);
        alap.TervRajzLabel.repaint();
    }

    private static void gyujtSzerelvenyek(Tervezo alap, TervRajz rajz, NyomvonalTerv terv) {
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
            if (jel == null || !jel.megjelenit || jel.falNezetTipus != 4) {
                continue;
            }
            SzerelvenyOsztaly osz = SzerelvenyTaxonomia.osztalyoz(jel);
            FalMentiGraf.FalEl fal = terv.graf.falById(jel.falElemId);
            double along = jel.pozicioPeremCm;
            if (fal != null && "JOBB".equalsIgnoreCase(jel.pozicioOldal)) {
                along = Math.max(0.0, fal.hosszCm - jel.pozicioPeremCm);
            }
            int logX = (int) Math.round(jel.screenX / oszto);
            int logY = (int) Math.round(jel.screenY / oszto);
            int hid = HelyisegFelismero.helyisegIdSzerelvenyhez(terv.helyisegek, logX, logY, jel.falElemId);
            double padlo = jel.magassagPadloCm > 0 ? jel.magassagPadloCm : 30.0;
            terv.osszesCsomopont.add(new NyomvonalCsomopont(
                    jel.falNezetElemId, jel.falElemId, along, padlo, logX, logY, osz, hid, jel.cimke));
        }
    }
}
