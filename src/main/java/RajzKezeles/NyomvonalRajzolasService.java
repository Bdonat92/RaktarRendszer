package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.awt.Color;

/**
 * Jóváhagyott nyomvonal-terv mentése {@code rajzelem} + szinkron.
 */
public final class NyomvonalRajzolasService {

    private NyomvonalRajzolasService() {
    }

    public static int alkalmaz(Tervezo alap, NyomvonalTerv terv) {
        if (alap == null || terv == null || !(alap.TervRajzLabel instanceof TervRajz alapRajz)) {
            return 0;
        }
        int db = 0;
        Mysql mysql = alap.FoAblak.mysql;
        int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        for (NyomvonalCsoport g : terv.csoportok) {
            if (g.kihagy) {
                continue;
            }
            Color szin = g.szin();
            String szinKod = szin.getRed() + "," + szin.getGreen() + "," + szin.getBlue();
            for (NyomvonalSzakasz sz : terv.geometria) {
                if (sz.csoport != g) {
                    continue;
                }
                Tervezo.TobbEszkozNyomvonalNode fa = (sz.el != null && sz.el.kabelFa != null)
                        ? sz.el.kabelFa : g.kabelFa;
                String primary = fa != null && !fa.nev.isEmpty() ? fa.nev : "Automatikus nyomvonal";
                if (sz.falNezet) {
                    db += mentFalNezetSzakasz(alap, mysql, alaprajzId, sz, primary, fa, szin, szinKod);
                } else {
                    db += mentAlaprajzSzakasz(alap, alapRajz, mysql, sz, primary, fa, szin, szinKod);
                }
            }
        }
        if (alap.Tabla != null && alap.Tabla.fa != null) {
            alap.Tabla.fa.ListaFrissit();
        }
        RajzElemKapcsolatService.refreshAlaprajzJelolok(mysql, alap);
        alap.TervRajzLabel.repaint();
        return db;
    }

    private static int mentAlaprajzSzakasz(Tervezo alap, TervRajz rajz, Mysql mysql, NyomvonalSzakasz sz,
            String primary, Tervezo.TobbEszkozNyomvonalNode fa, Color szin, String szinKod) {
        if (sz.x1 == sz.x2 && sz.y1 == sz.y2) {
            return 0;
        }
        String ertek = PlanWallRules.isFaliSzerelésNev(primary)
                ? PlanWallRules.formatFalMeta(new PlanWallRules.FalOldalMeta())
                : primary;
        int id = mysql.UjAlaprajzElem(alap.RajzId, "2", primary, ertek,
                sz.x1 + "", sz.y1 + "", sz.x2 + "", sz.y2 + "", "0", 0.0, szinKod);
        if (id <= 0) {
            return 0;
        }
        new RajzElem(id, primary, 2, sz.x1, sz.x2, sz.y1, sz.y2, szin, "Szín", 0.0, rajz, 0, ertek, true);
        mentGyerekek(mysql, alap, rajz, false, null, fa, id, sz.x1, sz.y1, sz.x2, sz.y2, 0.0);
        return 1;
    }

    private static int mentFalNezetSzakasz(Tervezo alap, Mysql mysql, int alaprajzId, NyomvonalSzakasz sz,
            String primary, Tervezo.TobbEszkozNyomvonalNode fa, Color szin, String szinKod) {
        int falRajzId = RajzFalNezetService.findFalNezetRajzId(mysql, alaprajzId, sz.falElemId);
        if (falRajzId <= 0) {
            return 0;
        }
        Tervezo falAblak = alap.findNyitottFalNezetAblak(alaprajzId, sz.falElemId);
        TervRajz falRajz = falAblak != null && falAblak.TervRajzLabel instanceof TervRajz t ? t : null;
        String ertek = primary;
        int id = mysql.UjAlaprajzElem(String.valueOf(falRajzId), "2", primary, ertek,
                sz.x1 + "", sz.y1 + "", sz.x2 + "", sz.y2 + "", "0", sz.belmagassag, szinKod);
        if (id <= 0) {
            return 0;
        }
        if (falRajz != null) {
            RajzElem elem = new RajzElem(id, primary, 2, sz.x1, sz.x2, sz.y1, sz.y2, szin, "Szín",
                    sz.belmagassag, falRajz, 0, ertek, true);
            falAblak.ertesitFalNezetSzinkron(id, elem);
            mentGyerekek(mysql, alap, falRajz, true, falAblak, fa, id, sz.x1, sz.y1, sz.x2, sz.y2, sz.belmagassag);
        } else {
            FalNezetKontext ctx = kontextFalhoz(alap, sz.falElemId);
            if (ctx != null) {
                RajzElemKapcsolatService.syncFromFalNezetElementSnapshot(
                        mysql, ctx, falRajzId, id, 2, primary, sz.x1, sz.x2, sz.y1, sz.y2, sz.belmagassag);
            }
            mentGyerekekDbCsak(mysql, String.valueOf(falRajzId), fa, id, sz);
        }
        return 1;
    }

    private static FalNezetKontext kontextFalhoz(Tervezo alap, int falElemId) {
        if (!(alap.TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        RajzElem fal = null;
        for (RajzElem e : rajz.Elemek) {
            if (e.getId() == falElemId) {
                fal = e;
                break;
            }
        }
        if (fal == null) {
            return null;
        }
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        double hossz = RajzFalNezetService.wallLengthCm(fal, alap.marany, oszto);
        double mag = fal.Belm != null && fal.Belm > 0 ? fal.Belm : 250.0;
        return new FalNezetKontext(Funkciok.SzovegSzamma(alap.RajzId), falElemId, fal.nev,
                hossz, mag, alap.marany, fal.EgyenesX1, fal.EgyenesY1, fal.EgyenesX2, fal.EgyenesY2, oszto);
    }

    private static void mentGyerekek(Mysql mysql, Tervezo alap, TervRajz rajz, boolean falNezet,
            Tervezo falAblak, Tervezo.TobbEszkozNyomvonalNode fa, int parentId,
            int x1, int y1, int x2, int y2, double belm) {
        if (fa == null) {
            return;
        }
        for (Tervezo.TobbEszkozNyomvonalNode gy : fa.gyerekek) {
            mentEgyGyerek(mysql, alap, rajz, falNezet, falAblak, gy, parentId, x1, y1, x2, y2, belm);
        }
    }

    private static void mentEgyGyerek(Mysql mysql, Tervezo alap, TervRajz rajz, boolean falNezet,
            Tervezo falAblak, Tervezo.TobbEszkozNyomvonalNode node, int parentId,
            int x1, int y1, int x2, int y2, double belm) {
        if (node == null || node.nev == null || node.nev.isEmpty()) {
            return;
        }
        if (mysql.LekerSzam("eszkozok", "WHERE nev='" + node.nev.replace("'", "''") + "'") == 0) {
            return;
        }
        String tipusSzoveg = mysql.Leker("eszkozok", "tipus", "WHERE nev='" + node.nev.replace("'", "''") + "'");
        int elemTipus = "Egyenes - Magassággal".equals(tipusSzoveg) ? 1 : 2;
        if (!"Egyenes".equals(tipusSzoveg) && !"Egyenes - Magassággal".equals(tipusSzoveg)) {
            return;
        }
        Color elemSzin = new Color(39, 174, 96);
        String kod = elemSzin.getRed() + "," + elemSzin.getGreen() + "," + elemSzin.getBlue();
        int id = mysql.UjAlaprajzElem(falNezet && falAblak != null ? falAblak.RajzId : alap.RajzId,
                elemTipus + "", node.nev, node.nev, x1 + "", y1 + "", x2 + "", y2 + "",
                String.valueOf(parentId), belm, kod);
        if (id <= 0) {
            return;
        }
        RajzElem gy = new RajzElem(id, node.nev, elemTipus, x1, x2, y1, y2, elemSzin, "Szín", belm,
                rajz, parentId, node.nev, true);
        if (falNezet && falAblak != null) {
            falAblak.ertesitFalNezetSzinkron(id, gy);
        }
        for (Tervezo.TobbEszkozNyomvonalNode unoka : node.gyerekek) {
            mentEgyGyerek(mysql, alap, rajz, falNezet, falAblak, unoka, id, x1, y1, x2, y2, belm);
        }
    }

    private static void mentGyerekekDbCsak(Mysql mysql, String falRajzId, Tervezo.TobbEszkozNyomvonalNode fa,
            int parentId, NyomvonalSzakasz sz) {
        if (fa == null) {
            return;
        }
        for (Tervezo.TobbEszkozNyomvonalNode gy : fa.gyerekek) {
            if (mysql.LekerSzam("eszkozok", "WHERE nev='" + gy.nev.replace("'", "''") + "'") == 0) {
                continue;
            }
            mysql.UjAlaprajzElem(falRajzId, "2", gy.nev, gy.nev,
                    sz.x1 + "", sz.y1 + "", sz.x2 + "", sz.y2 + "",
                    String.valueOf(parentId), sz.belmagassag, "39,174,96");
        }
    }
}
