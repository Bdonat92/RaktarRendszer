package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * Nyomvonal-csoportok összerakása + topológia + előnézet (táp / helyiség-varázsló nélkül).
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
        if (terv.csoportok.isEmpty() && terv.osszesCsomopont.isEmpty()) {
            JOptionPane.showMessageDialog(alap,
                    "Nem találtam szerelvényt a nyomvonal-tervezéshez.\n"
                            + "Tedd le a falnézeti ikonokat (dugalj, kapcsoló, lámpa, kötődoboz).",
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
        // Routinghoz kellhet poligon — a helyiség-mappa a forrás, nem varázslós felismerés.
        terv.helyisegek.addAll(HelyisegFelismero.felismer(rajz, alap.marany));
        gyujtSzerelvenyek(alap, rajz, terv);
        terv.engedelyezTap = false;
        terv.tapVarazsloLepes = false;
        terv.aktivHelyisegId = 0;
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
            g.tapMod = NyomvonalTapMod.NINCS;
            g.kabelFa = KabelSzabalyMotor.sablon(mysql, g.osztaly);
            g.tapKabelFa = null;
        }
        return terv;
    }

    /** @deprecated táp nem része az új tervezőnek */
    @Deprecated
    public static void generalHelyiseget(Tervezo alap, NyomvonalTerv terv, int helyisegId) {
        if (terv == null) {
            return;
        }
        terv.engedelyezTap = false;
        for (NyomvonalCsoport g : terv.csoportok) {
            g.kihagy = helyisegId > 0 && g.helyisegId != helyisegId;
            g.keziTopologia = false;
        }
        ujraszamol(alap, terv);
        for (NyomvonalCsoport g : terv.csoportok) {
            if (!g.kihagy) {
                g.keziTopologia = true;
            }
        }
    }

    /** @deprecated */
    @Deprecated
    public static void generalTapot(Tervezo alap, NyomvonalTerv terv) {
        // no-op: tápokat a helyiség-rajzolás intézi
    }

    public static void generalElonezet(Tervezo alap, NyomvonalTerv terv) {
        if (terv == null) {
            return;
        }
        terv.engedelyezTap = false;
        for (NyomvonalCsoport g : terv.csoportok) {
            if (!g.kihagy) {
                g.keziTopologia = false;
            }
        }
        ujraszamol(alap, terv);
        for (NyomvonalCsoport g : terv.csoportok) {
            if (!g.kihagy) {
                g.keziTopologia = true;
            }
        }
    }

    public static NyomvonalCsoport ujCsoport(NyomvonalTerv terv, String cimke, SzerelvenyOsztaly osztaly) {
        if (terv == null) {
            return null;
        }
        SzerelvenyOsztaly o = osztaly == null ? SzerelvenyOsztaly.KAPCSOLÓ : osztaly;
        String kulcs = "kezi-" + System.nanoTime();
        String cim = cimke == null || cimke.isBlank() ? "Új csoport" : cimke.trim();
        NyomvonalCsoport g = new NyomvonalCsoport(kulcs, cim, o, 0, 0);
        g.szabalyCsoportKulcs = o == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "vilagitas";
        g.tapMod = NyomvonalTapMod.NINCS;
        terv.csoportok.add(g);
        return g;
    }

    public static NyomvonalCsoport egyesitCsoportokat(NyomvonalTerv terv, List<NyomvonalCsoport> forrasok) {
        if (terv == null || forrasok == null || forrasok.size() < 2) {
            return null;
        }
        NyomvonalCsoport cel = forrasok.get(0);
        for (int i = 1; i < forrasok.size(); i++) {
            NyomvonalCsoport masik = forrasok.get(i);
            if (masik == null || masik == cel) {
                continue;
            }
            for (NyomvonalCsomopont c : new ArrayList<>(masik.csomopontok)) {
                if (!cel.csomopontok.contains(c)) {
                    cel.csomopontok.add(c);
                }
            }
            if (cel.hub == null) {
                cel.hub = masik.hub;
            }
            if (cel.kabelFa == null) {
                cel.kabelFa = masik.kabelFa;
            }
            masik.csomopontok.clear();
            masik.elek.clear();
            masik.kihagy = true;
            terv.csoportok.remove(masik);
        }
        cel.keziTopologia = false;
        cel.elek.clear();
        cel.cimke = cel.cimke + " (összevont)";
        return cel;
    }

    public static void atmozgatCsomopontot(NyomvonalTerv terv, NyomvonalCsomopont c, NyomvonalCsoport cel) {
        if (terv == null || c == null || cel == null) {
            return;
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g == cel) {
                continue;
            }
            if (g.csomopontok.remove(c)) {
                g.elek.clear();
                g.keziTopologia = false;
            }
            if (g.hub == c) {
                g.hub = null;
            }
        }
        if (c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
            cel.hub = c;
            return;
        }
        if (!cel.csomopontok.contains(c)) {
            cel.csomopontok.add(c);
        }
        cel.elek.clear();
        cel.keziTopologia = false;
    }

    public static void hozzarendelSzerelvenyt(NyomvonalTerv terv, NyomvonalCsomopont c, int helyisegId) {
        if (terv == null || c == null) {
            return;
        }
        if (helyisegId > 0) {
            c.helyisegId = helyisegId;
        }
        NyomvonalCsoport cel = terv.kivalasztottCsoport;
        if (cel == null) {
            for (NyomvonalCsoport g : terv.csoportok) {
                if (g.helyisegId == helyisegId && !g.kihagy) {
                    cel = g;
                    break;
                }
            }
        }
        if (cel != null) {
            atmozgatCsomopontot(terv, c, cel);
        }
    }

    public static void kiveszSzerelvenyt(NyomvonalTerv terv, NyomvonalCsomopont c) {
        if (terv == null || c == null) {
            return;
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            boolean benne = g.csomopontok.remove(c);
            if (g.hub == c) {
                g.hub = null;
            }
            if (benne) {
                g.elek.clear();
                g.keziTopologia = false;
            }
        }
    }

    public static boolean kattintasSzerelvenyre(Tervezo alap, NyomvonalTerv terv, int sx, int sy) {
        if (alap == null || terv == null || !terv.szerelvenyValasztasMod) {
            return false;
        }
        NyomvonalCsomopont c = talalCsomopontot(alap, terv, sx, sy);
        if (c == null) {
            return false;
        }
        if (terv.szerelvenyKattintas != null) {
            terv.szerelvenyKattintas.accept(c);
        }
        return true;
    }

    private static NyomvonalCsomopont talalCsomopontot(Tervezo alap, NyomvonalTerv terv, int sx, int sy) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        FalSzinkronJelolo jel = rajz.talalFalSzinkronJeloloKepponton(sx, sy);
        if (jel != null && jel.falNezetElemId > 0) {
            for (NyomvonalCsomopont c : terv.osszesCsomopont) {
                if (c.falNezetElemId == jel.falNezetElemId) {
                    return c;
                }
            }
        }
        RajzElem elem = rajz.LekerElem(sx, sy);
        if (elem != null && elem.getId() > 0) {
            for (NyomvonalCsomopont c : terv.osszesCsomopont) {
                if (c.falNezetElemId == elem.getId()) {
                    return c;
                }
            }
        }
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        NyomvonalCsomopont best = null;
        double bestD = 22;
        for (NyomvonalCsomopont c : terv.osszesCsomopont) {
            double d = Math.hypot(c.logX * oszto - sx, c.logY * oszto - sy);
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    public static void ujraszamol(Tervezo alap, NyomvonalTerv terv) {
        TervRajz rajz = (TervRajz) alap.TervRajzLabel;
        terv.engedelyezTap = false;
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
            String cim = !jel.cimke.isBlank() ? jel.cimke : jel.iconRef;
            if (InternetAljzatNyomvonalService.isInternetAljzat(cim, jel.iconRef)) {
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
            int hid = HelyisegMappa.helyisegIdFalhoz(rajz, jel.falElemId);
            if (hid <= 0) {
                hid = HelyisegFelismero.helyisegIdSzerelvenyhez(terv.helyisegek, terv.graf,
                        jel.falElemId, along, jel.pozicioOldal, logX, logY);
            }
            double padlo = jel.magassagPadloCm > 0 ? jel.magassagPadloCm : 30.0;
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
            if (InternetAljzatNyomvonalService.isInternetAljzat(e.nev, e.Tipus_nev)) {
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
            int hid = HelyisegMappa.helyisegIdElemhez(rajz, e);
            if (hid <= 0) {
                hid = HelyisegMappa.helyisegIdFalhoz(rajz, falId);
            }
            if (hid <= 0) {
                hid = HelyisegFelismero.helyisegIdSzerelvenyhez(terv.helyisegek, terv.graf,
                        falId, along, "", logX, logY);
            }
            terv.osszesCsomopont.add(new NyomvonalCsomopont(
                    e.getId(), falId, along, 220, logX, logY, osz, hid, e.nev, ""));
        }
    }
}
