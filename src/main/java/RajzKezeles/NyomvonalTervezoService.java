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
        if (HelyisegMappa.vanHelyisegMappa(rajz)) {
            terv.engedelyezTap = false;
        }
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
        if (!terv.helyisegek.isEmpty()) {
            terv.aktivHelyisegId = terv.helyisegek.get(0).id;
        }
        return terv;
    }

    public static void generalHelyiseget(Tervezo alap, NyomvonalTerv terv, int helyisegId) {
        if (terv == null || helyisegId <= 0) {
            return;
        }
        terv.engedelyezTap = false;
        terv.tapVarazsloLepes = false;
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g.helyisegId == helyisegId) {
                g.kihagy = false;
                g.keziTopologia = false;
            } else if (terv.keszHelyisegek.contains(g.helyisegId)) {
                g.kihagy = false;
                g.keziTopologia = true;
            } else {
                g.kihagy = true;
            }
        }
        ujraszamol(alap, terv);
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g.helyisegId == helyisegId) {
                g.keziTopologia = true;
            }
        }
        terv.keszHelyisegek.add(helyisegId);
    }

    public static void generalTapot(Tervezo alap, NyomvonalTerv terv) {
        if (terv == null) {
            return;
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            g.kihagy = false;
            g.keziTopologia = true;
        }
        terv.engedelyezTap = true;
        terv.tapVarazsloLepes = true;
        terv.aktivHelyisegId = 0;
        ujraszamol(alap, terv);
    }

    public static void hozzarendelSzerelvenyt(NyomvonalTerv terv, NyomvonalCsomopont c, int helyisegId) {
        if (terv == null || c == null || helyisegId <= 0) {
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
        c.helyisegId = helyisegId;
        if (c.osztaly == SzerelvenyOsztaly.ELÓSZTÓ || c.osztaly == SzerelvenyOsztaly.EGYEB) {
            return;
        }
        if (c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ) {
            for (NyomvonalCsoport g : terv.csoportok) {
                if (g.helyisegId == helyisegId && g.hub == null) {
                    g.hub = c;
                }
            }
            return;
        }
        SzerelvenyOsztaly csoportOsztaly = (c.osztaly == SzerelvenyOsztaly.KAPCSOLÓ
                || c.osztaly == SzerelvenyOsztaly.LÁMPA)
                ? SzerelvenyOsztaly.KAPCSOLÓ
                : c.osztaly;
        NyomvonalCsoport cel = null;
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g.helyisegId == helyisegId && g.osztaly == csoportOsztaly) {
                cel = g;
                break;
            }
        }
        if (cel == null) {
            String kulcs = "h" + helyisegId + "-" + csoportOsztaly + "-" + c.falNezetElemId;
            Helyiseg h = HelyisegFelismero.byId(terv.helyisegek, helyisegId);
            String szoba = h != null ? h.nev : "Helyiség";
            String tipus = csoportOsztaly == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "világítás";
            cel = new NyomvonalCsoport(kulcs, szoba + " · " + tipus, csoportOsztaly, helyisegId, c.aramkorId);
            cel.szabalyCsoportKulcs = csoportOsztaly == SzerelvenyOsztaly.DUGALJ ? "dugalj" : "vilagitas";
            cel.hub = terv.kotodobozAHelyisegben(helyisegId);
            terv.csoportok.add(cel);
        }
        if (!cel.csomopontok.contains(c)) {
            cel.csomopontok.add(c);
        }
        if (cel.hub == null) {
            cel.hub = terv.kotodobozAHelyisegben(helyisegId);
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
        c.helyisegId = 0;
    }

    public static boolean kattintasSzerelvenyre(Tervezo alap, NyomvonalTerv terv, int sx, int sy) {
        if (alap == null || terv == null || !terv.szerelvenyValasztasMod || terv.aktivHelyisegId <= 0) {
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
            int hid = HelyisegMappa.helyisegIdFalhoz(rajz, jel.falElemId);
            if (hid <= 0) {
                hid = HelyisegFelismero.helyisegIdSzerelvenyhez(terv.helyisegek, terv.graf,
                        jel.falElemId, along, jel.pozicioOldal, logX, logY);
            }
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
