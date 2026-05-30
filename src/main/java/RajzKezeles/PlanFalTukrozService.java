package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.util.List;
import java.util.Map;

/**
 * Fal tükrözése (alaprajz falvonal + falnézet elemek) – mobil API logika desktopon.
 */
public final class PlanFalTukrozService {

    private PlanFalTukrozService() {
    }

    /**
     * @return true ha sikerült
     */
    public static boolean tukrozFal(Mysql mysql, Tervezo trigger, RajzElem falElem) {
        if (mysql == null || trigger == null || falElem == null || falElem.getId() <= 0) {
            return false;
        }
        if (!PlanWallRules.isFaliSzerelésWall(falElem) && falElem.Tipus != 1 && falElem.Tipus != 2) {
            return false;
        }
        return tukrozFalElemId(mysql, trigger, alaprajzId(trigger), falElem.getId());
    }

    /**
     * Fal tükrözése elem azonosító alapján (alaprajz + nyitott falnézet szinkron).
     */
    public static boolean tukrozFalElemId(Mysql mysql, Tervezo trigger, int alaprajzId, int falElemId) {
        if (mysql == null || trigger == null || alaprajzId <= 0 || falElemId <= 0) {
            return false;
        }

        RajzElem falAlap = trigger.falElemAzAlaprajzon(alaprajzId, falElemId);
        int tipus = falAlap != null ? falAlap.Tipus : 0;
        if (tipus != 1 && tipus != 2) {
            int[] db = falVonalKoordinatakDb(mysql, falElemId);
            if (db == null || (db[4] != 1 && db[4] != 2)) {
                return false;
            }
            tipus = db[4];
        }
        int x1 = falAlap != null ? falAlap.EgyenesX1 : 0;
        int y1 = falAlap != null ? falAlap.EgyenesY1 : 0;
        int x2 = falAlap != null ? falAlap.EgyenesX2 : 0;
        int y2 = falAlap != null ? falAlap.EgyenesY2 : 0;
        String ertek = falAlap != null ? PlanWallRules.elemErtek(falAlap) : "";
        if (falAlap == null || (x1 == 0 && y1 == 0 && x2 == 0 && y2 == 0)) {
            int[] db = falVonalKoordinatakDb(mysql, falElemId);
            if (db != null) {
                x1 = db[0];
                y1 = db[1];
                x2 = db[2];
                y2 = db[3];
                tipus = db[4];
                String dbErtek = falErtekDb(mysql, falElemId);
                if (!dbErtek.isEmpty()) {
                    ertek = dbErtek;
                }
            }
        }

        int x1n = x2;
        int y1n = y2;
        int x2n = x1;
        int y2n = y1;
        if (tipus == 1 || tipus == 2) {
            ertek = PlanWallRules.ensureFalMetaErtek(ertek);
            PlanWallRules.FalOldalMeta meta = PlanWallRules.parseFalMeta(ertek);
            ertek = PlanWallRules.formatFalMeta(PlanWallRules.mirroredMeta(meta));
        }
        mysql.AdatAtir("rajzelem", "x1", String.valueOf(x1n), "WHERE id='" + falElemId + "'");
        mysql.AdatAtir("rajzelem", "y1", String.valueOf(y1n), "WHERE id='" + falElemId + "'");
        mysql.AdatAtir("rajzelem", "x2", String.valueOf(x2n), "WHERE id='" + falElemId + "'");
        mysql.AdatAtir("rajzelem", "y2", String.valueOf(y2n), "WHERE id='" + falElemId + "'");
        mysql.AdatAtir("rajzelem", "ertek", ertek, "WHERE id='" + falElemId + "'");
        if (falAlap != null) {
            falAlap.EgyenesX1 = x1n;
            falAlap.EgyenesY1 = y1n;
            falAlap.EgyenesX2 = x2n;
            falAlap.EgyenesY2 = y2n;
            falAlap.Tipus_nev = ertek;
        }

        double marany = trigger.marany > 0 ? trigger.marany : 1.0;
        Tervezo alapAblak = trigger.findNyitottTervezoRajzId(alaprajzId);
        if (alapAblak != null && alapAblak.marany > 0) {
            marany = alapAblak.marany;
        }
        tukrozFalNezetElemek(mysql, alaprajzId, falElemId, marany);
        szinkronizalTukrozMindenAblak(mysql, trigger, alaprajzId, falElemId);
        return true;
    }

    /** @return {x1,y1,x2,y2,tipus} + ertek a [5] indexen String-ként nem, külön visszaadva – egyszerűbb int[] + String[] */
    private static int[] falVonalKoordinatakDb(Mysql mysql, int falElemId) {
        if (mysql == null || falElemId <= 0) {
            return null;
        }
        String x1s = mysql.Leker("rajzelem", "x1", "WHERE id='" + falElemId + "'");
        if (x1s == null || x1s.isEmpty()) {
            return null;
        }
        return new int[] {
                Funkciok.SzovegSzamma(x1s),
                Funkciok.SzovegSzamma(mysql.Leker("rajzelem", "y1", "WHERE id='" + falElemId + "'")),
                Funkciok.SzovegSzamma(mysql.Leker("rajzelem", "x2", "WHERE id='" + falElemId + "'")),
                Funkciok.SzovegSzamma(mysql.Leker("rajzelem", "y2", "WHERE id='" + falElemId + "'")),
                Funkciok.SzovegSzamma(mysql.Leker("rajzelem", "tipus", "WHERE id='" + falElemId + "'"))
        };
    }

    private static String falErtekDb(Mysql mysql, int falElemId) {
        if (mysql == null || falElemId <= 0) {
            return "";
        }
        String e = mysql.Leker("rajzelem", "ertek", "WHERE id='" + falElemId + "'");
        return e != null ? e : "";
    }

    private static int alaprajzId(Tervezo ablak) {
        if (ablak.isAlaprajzMod()) {
            return Funkciok.SzovegSzamma(ablak.RajzId);
        }
        if (ablak.getFalNezetKontext() != null) {
            return ablak.getFalNezetKontext().alaprajzRajzId();
        }
        return 0;
    }

    /** Alaprajz + nyitott falnézet újratöltése és újrarajzolása. */
    private static void szinkronizalTukrozMindenAblak(Mysql mysql, Tervezo trigger, int alaprajzId, int falElemId) {
        Tervezo alap = trigger.findNyitottTervezoRajzId(alaprajzId);
        Tervezo falAblak = trigger.findNyitottFalNezetAblak(alaprajzId, falElemId);

        if (alap != null) {
            if (alap.Tabla != null && alap.Tabla.fa != null) {
                alap.Tabla.fa.ListaFrissit();
            }
            RajzElemKapcsolatService.refreshAlaprajzJelolok(mysql, alap);
            if (alap.TervRajzLabel != null) {
                alap.TervRajzLabel.repaint();
            }
        }

        if (falAblak != null) {
            if (falAblak.Tabla != null && falAblak.Tabla.fa != null) {
                falAblak.Tabla.fa.ListaFrissit();
            }
            konvertalFalNezetElemekPadlora(falAblak);
            if (falAblak.TervRajzLabel != null) {
                falAblak.TervRajzLabel.repaint();
            }
            falAblak.frissitFalNezetMinimap(-1, -1);
            if (alap == null) {
                falAblak.frissitKapcsoltAlaprajzJelolok();
            }
        }

        frissitFalNezetCimkek(mysql, alap, falAblak, alaprajzId, falElemId);

        if (trigger.TervRajzLabel != null) {
            trigger.TervRajzLabel.repaint();
        }
        if (trigger.isFalNezetMod() && alap != null) {
            RajzElemKapcsolatService.refreshAlaprajzJelolok(mysql, alap);
            if (alap.TervRajzLabel != null) {
                alap.TervRajzLabel.repaint();
            }
            if (alap.Tabla != null && alap.Tabla.fa != null) {
                alap.Tabla.fa.ListaFrissit();
            }
        }
        if (trigger.isAlaprajzMod() && falAblak != null) {
            falAblak.frissitKapcsoltAlaprajzFa();
        }
    }

    private static void konvertalFalNezetElemekPadlora(Tervezo falAblak) {
        if (falAblak == null || !falAblak.isFalNezetMod() || falAblak.getFalNezetKontext() == null
                || !(falAblak.TervRajzLabel instanceof TervRajz r)) {
            return;
        }
        double vh = FalNezetKoordinata.vaszonLogMagassagPx(
                falAblak.getFalNezetKontext().falMagassagCm(), falAblak.getFalNezetKontext().marany());
        for (RajzElem e : r.Elemek) {
            if (e != null && e.getId() > 0) {
                FalNezetKoordinata.konvertalElemLogPadlora(e, vh);
            }
        }
    }

    private static void frissitFalNezetCimkek(Mysql mysql, Tervezo alap, Tervezo falAblak,
            int alaprajzId, int falElemId) {
        if (alap == null) {
            alap = falAblak != null ? falAblak.findNyitottTervezoRajzId(alaprajzId) : null;
        }
        String ertek = "";
        if (alap != null && alap.TervRajzLabel instanceof TervRajz ar) {
            for (RajzElem e : ar.Elemek) {
                if (e != null && e.getId() == falElemId) {
                    ertek = PlanWallRules.elemErtek(e);
                    break;
                }
            }
        }
        if (ertek.isEmpty() && mysql != null) {
            ertek = falErtekDb(mysql, falElemId);
        }
        if (ertek.isEmpty()) {
            return;
        }
        PlanWallRules.FalOldalMeta meta = PlanWallRules.parseFalMeta(
                PlanWallRules.ensureFalMetaErtek(ertek));
        if (falAblak != null && falAblak.TervRajzLabel instanceof TervRajz fr) {
            PlanWallRules.alkalmazFalNezetOldalCimkek(fr, meta);
        }
    }

    private static void tukrozFalNezetElemek(Mysql mysql, int alaprajzId, int falElemId, double marany) {
        String fnRajzIdS = mysql.Leker("rajzok", "id",
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_elem_id='" + falElemId
                        + "' AND UPPER(szemlelet_tipus)='FALNEZET' LIMIT 1");
        int fnRajzId = Funkciok.SzovegSzamma(fnRajzIdS);
        if (fnRajzId <= 0) {
            return;
        }
        mysql.ensureRajzElemKapcsolatSchema();
        List<Map<String, Object>> kapcsolatok = mysql.lekerAdatok(
                "rajz_elem_kapcsolat", List.of("id", "pozicio_oldal"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_nezet_rajz_id='" + fnRajzId + "'");
        if (kapcsolatok != null) {
            for (Map<String, Object> k : kapcsolatok) {
                int kid = Funkciok.SzovegSzamma(String.valueOf(k.get("id")));
                String oldal = k.get("pozicio_oldal") != null ? String.valueOf(k.get("pozicio_oldal")) : "BAL";
                String uj = FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(oldal)
                        ? FalMeretSzamitas.OLDAL_BAL : FalMeretSzamitas.OLDAL_JOBB;
                mysql.AdatAtir("rajz_elem_kapcsolat", "pozicio_oldal", uj, "WHERE id='" + kid + "'");
            }
        }

        double m = marany > 0 ? marany : 1.0;
        String falHosszS = mysql.Leker("rajzok", "fal_hossz_cm", "WHERE id='" + fnRajzId + "'");
        double falHosszCm = Funkciok.SzovegDoublera(falHosszS);
        if (falHosszCm <= 0) {
            falHosszCm = Funkciok.SzovegDoublera(mysql.Leker("rajzok", "fal_hossz_cm", "WHERE id='" + alaprajzId + "'"));
        }
        int vlw = falHosszCm > 0 && m > 0 ? Math.max(1, (int) Math.round(falHosszCm / m)) : 1;

        List<Map<String, Object>> elems = mysql.lekerAdatok(
                "rajzelem", List.of("id", "tipus", "x1", "y1", "x2", "y2"),
                "WHERE rajzid='" + fnRajzId + "'");
        if (elems == null) {
            return;
        }
        for (Map<String, Object> row : elems) {
            int id = Funkciok.SzovegSzamma(String.valueOf(row.get("id")));
            int tipus = Funkciok.SzovegSzamma(String.valueOf(row.get("tipus")));
            int x1 = Funkciok.SzovegSzamma(String.valueOf(row.get("x1")));
            int x2 = Funkciok.SzovegSzamma(String.valueOf(row.get("x2")));
            if (id <= 0) {
                continue;
            }
            if (tipus == 4 || tipus == 5 || tipus == 6) {
                int w = Math.max(1, x2);
                double cx = x1 + w / 2.0;
                double nx = vlw - cx;
                int nx1 = Math.max(0, (int) Math.round(nx - w / 2.0));
                mysql.AdatAtir("rajzelem", "x1", String.valueOf(nx1), "WHERE id='" + id + "'");
            } else if (tipus == 1 || tipus == 2) {
                int nx1 = vlw - x2;
                int nx2 = vlw - x1;
                mysql.AdatAtir("rajzelem", "x1", String.valueOf(nx1), "WHERE id='" + id + "'");
                mysql.AdatAtir("rajzelem", "x2", String.valueOf(nx2), "WHERE id='" + id + "'");
            }
        }
    }

}
