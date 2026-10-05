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
        terv.profil = NyomvonalRoutingProfil.csaladiHaz();
        if (terv.szabalyRendszer == null || terv.szabalyRendszer.csoportok.isEmpty()) {
            terv.szabalyRendszer = NyomvonalSzabalyRendszer.alapertelmezett();
        }
        terv.atjarok.addAll(NyomvonalAtjaroFelismero.gyujt(rajz, terv));
        terv.routingVilag = NyomvonalRoutingVilag.bolTerv(terv);
        Mysql mysql = alap.FoAblak.mysql;
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        NyomvonalCsoportolo.csoportosit(terv, mysql, alaprajzId);
        for (NyomvonalCsoport g : terv.csoportok) {
            g.kabelFa = KabelSzabalyMotor.sablon(mysql, g.osztaly);
            g.tapKabelFa = KabelSzabalyMotor.sablon(mysql, SzerelvenyOsztaly.ELÓSZTÓ);
            if (g.tapKabelFa == null) {
                g.tapKabelFa = g.kabelFa;
            }
        }
        TopologiaOptimalizalo.optimalizal(terv);
        NyomvonalPlanner.tervezGeometriat(terv, rajz, alap.marany);
        return terv;
    }

    public static void ujraszamol(Tervezo alap, NyomvonalTerv terv) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        terv.atjarok.clear();
        terv.atjarok.addAll(NyomvonalAtjaroFelismero.gyujt(rajz, terv));
        terv.routingVilag = NyomvonalRoutingVilag.bolTerv(terv);
        TopologiaOptimalizalo.optimalizal(terv);
        NyomvonalPlanner.tervezGeometriat(terv, rajz, alap.marany);
        alap.TervRajzLabel.repaint();
    }

    public static void frissitGeometriat(Tervezo alap, NyomvonalTerv terv) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        terv.routingVilag = NyomvonalRoutingVilag.bolTerv(terv);
        NyomvonalPlanner.tervezGeometriat(terv, rajz, alap.marany);
        alap.TervRajzLabel.repaint();
    }

    private static void gyujtSzerelvenyek(Tervezo alap, TervRajz rajz, NyomvonalTerv terv) {
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        java.util.Set<Integer> marVan = new java.util.HashSet<>();
        for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
            if (jel == null || !jel.megjelenit) {
                continue;
            }
            boolean ikon = jel.falNezetTipus == 4 || jel.falNezetTipus == 0
                    || (jel.iconRef != null && !jel.iconRef.isBlank());
            if (!ikon) {
                continue;
            }
            if (jel.falNezetElemId > 0 && !marVan.add(jel.falNezetElemId)) {
                continue;
            }
            SzerelvenyOsztaly osz = SzerelvenyTaxonomia.osztalyoz(jel);
            FalMentiGraf.FalEl fal = terv.graf.falById(jel.falElemId);
            double along = jel.pozicioPeremCm;
            if (fal != null && FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(jel.pozicioOldal)) {
                along = Math.max(0.0, fal.hosszCm - jel.pozicioPeremCm);
            }
            int logX = (int) Math.round(jel.screenX / oszto);
            int logY = (int) Math.round(jel.screenY / oszto);
            int hid = HelyisegFelismero.helyisegIdSzerelvenyhez(terv.helyisegek, terv.graf,
                    jel.falElemId, along, jel.pozicioOldal, logX, logY);
            double padlo = jel.magassagPadloCm > 0 ? jel.magassagPadloCm : 30.0;
            String cim = !jel.cimke.isBlank() ? jel.cimke : jel.iconRef;
            terv.osszesCsomopont.add(new NyomvonalCsomopont(
                    jel.falNezetElemId, jel.falElemId, along, padlo, logX, logY, osz, hid, cim, jel.pozicioOldal));
        }
        for (RajzElem e : rajz.Elemek) {
            if (e == null || e.Tipus != 4 || !e.Megjelenit) {
                continue;
            }
            if (e.getId() > 0 && !marVan.add(e.getId())) {
                continue;
            }
            SzerelvenyOsztaly osz = SzerelvenyTaxonomia.osztalyoz(e);
            if (osz == SzerelvenyOsztaly.EGYEB) {
                continue;
            }
            int logX = e.EgyenesX1;
            int logY = e.EgyenesY1;
            FalMentiGraf.FalEl fal = terv.graf.nearestFal(logX, logY);
            int falId = fal != null ? fal.falElemId : 0;
            double along = fal != null ? terv.graf.alongCmAPonton(fal, logX, logY) : 0;
            int hid = HelyisegFelismero.helyisegIdSzerelvenyhez(terv.helyisegek, terv.graf,
                    falId, along, "", logX, logY);
            terv.osszesCsomopont.add(new NyomvonalCsomopont(
                    e.getId(), falId, along, 220, logX, logY, osz, hid, e.nev, ""));
        }
    }
}
