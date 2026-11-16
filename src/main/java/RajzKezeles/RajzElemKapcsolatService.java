package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.Mysql;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Falnézet ↔ alaprajz elem kapcsolatok ({@code rajz_elem_kapcsolat}).
 */
public final class RajzElemKapcsolatService {

    private RajzElemKapcsolatService() {
    }

    public static boolean isSzinkronizalhatoTipus(int tipus) {
        return tipus == 1 || tipus == 2 || tipus == 3 || tipus == 4 || tipus == 5 || tipus == 6;
    }

    /** Falnézet betöltésekor: minden szinkronizálható elem újra mentése (koordináta-javítás után). */
    public static void resyncAllFromFalNezetRajz(Mysql mysql, FalNezetKontext kontext,
            int falNezetRajzId, Tervezo falNezetAblak) {
        if (mysql == null || kontext == null || falNezetRajzId <= 0 || falNezetAblak == null) {
            return;
        }
        TervRajz rajz = (TervRajz) falNezetAblak.TervRajzLabel;
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.getId() > 0 && isSzinkronizalhatoTipus(e.Tipus)) {
                syncFromFalNezetElement(mysql, kontext, falNezetRajzId, e.getId(), e);
            }
        }
    }

    /**
     * Falnézet megnyitásakor: a {@code rajz_elem_kapcsolat} cm-pozíciója az irányadó (ahogy az alaprajzi
     * jelölő is), a falnézeti {@code rajzelem} x/y csak megjelenítési másolat. A betöltéskor futó
     * visszafelé szinkron (régi rajzelem → kapcsolat) eltolta a falnézeti ikont.
     */
    public static void applyKapcsolatPoziciokToFalNezetRajz(Mysql mysql, FalNezetKontext kontext,
            int falNezetRajzId, Tervezo falNezetAblak) {
        if (mysql == null || kontext == null || falNezetRajzId <= 0 || falNezetAblak == null) {
            return;
        }
        if (!(falNezetAblak.TervRajzLabel instanceof TervRajz rajz)) {
            return;
        }
        applyKapcsolatPoziciokToRajz(mysql, falNezetRajzId, rajz,
                kontext.falHosszCm(), kontext.falMagassagCm(), kontext.marany(), true);
    }

    /**
     * A képernyőn látott falnézet forrása a kapcsolat cm-pozíciója, nem a nyers {@code rajzelem} x/y.
     * PDF exportnál {@code persistRajzelem=false}: csak a kirajzolandó másolatot igazítjuk.
     */
    public static void applyKapcsolatPoziciokToRajz(Mysql mysql, int falNezetRajzId, TervRajz rajz,
            double falHosszCm, double falMagassagCm, double marany, boolean persistRajzelem) {
        if (mysql == null || rajz == null || falNezetRajzId <= 0) {
            return;
        }
        if (falHosszCm <= 0.0 || falMagassagCm <= 0.0 || marany <= 0.0) {
            return;
        }
        mysql.ensureRajzElemKapcsolatSchema();
        List<Map<String, Object>> sorok = mysql.lekerAdatok(
                "rajz_elem_kapcsolat",
                List.of("fal_nezet_elem_id", "pozicio_along_fal_cm", "pozicio_oldal", "pozicio_perem_cm",
                        "magassag_padlo_cm", "magassag_cm"),
                "WHERE fal_nezet_rajz_id='" + falNezetRajzId + "' AND elem_tipus='4'");
        if (sorok == null || sorok.isEmpty()) {
            return;
        }
        for (Map<String, Object> sor : sorok) {
            int elemId = toInt(sor.get("fal_nezet_elem_id"));
            if (elemId <= 0) {
                continue;
            }
            RajzElem elem = findElemById(rajz, elemId);
            if (elem == null || elem.Tipus != 4) {
                continue;
            }
            double alongCm = toDouble(sor.get("pozicio_along_fal_cm"));
            String pozOldal = sor.get("pozicio_oldal") != null ? String.valueOf(sor.get("pozicio_oldal")) : "";
            double peremCm = toDouble(sor.get("pozicio_perem_cm"));
            double padloCm = toDouble(sor.get("magassag_padlo_cm"));
            if (padloCm <= 0.0) {
                padloCm = toDouble(sor.get("magassag_cm"));
            }
            int wLog = Math.max(1, elem.EgyenesX2);
            int hLog = Math.max(1, elem.EgyenesY2);
            int[] xy = alongCm > 0.0
                    ? FalMeretSzamitas.logCoordsFromAlongCm(
                            alongCm, padloCm, falHosszCm, falMagassagCm, marany, wLog, hLog)
                    : FalMeretSzamitas.logCoordsFromPosition(
                            pozOldal, peremCm, padloCm, falHosszCm, falMagassagCm, marany, wLog, hLog);
            if (elem.EgyenesX1 == xy[0] && elem.EgyenesY1 == xy[1]) {
                continue;
            }
            elem.EgyenesX1 = xy[0];
            elem.EgyenesY1 = xy[1];
            if (persistRajzelem) {
                mysql.AdatAtir("rajzelem", "x1", String.valueOf(xy[0]), "WHERE id='" + elemId + "'");
                mysql.AdatAtir("rajzelem", "y1", String.valueOf(xy[1]), "WHERE id='" + elemId + "'");
            }
        }
    }

    public static void syncFromFalNezetElement(Mysql mysql, FalNezetKontext kontext,
            int falNezetRajzId, int falNezetElemId, RajzElem elem) {
        if (mysql == null || kontext == null || falNezetElemId <= 0 || elem == null) {
            return;
        }
        if (!isSzinkronizalhatoTipus(elem.Tipus)) {
            return;
        }
        syncFromFalNezetElementSnapshot(mysql, kontext, falNezetRajzId, falNezetElemId,
                elem.Tipus, elem.nev, elem.EgyenesX1, elem.EgyenesX2, elem.EgyenesY1, elem.EgyenesY2,
                elem.Belm != null ? elem.Belm : 0.0);
    }

    public static void syncFromFalNezetElementSnapshot(Mysql mysql, FalNezetKontext kontext,
            int falNezetRajzId, int falNezetElemId, int tipus, String nev,
            int x1, int x2, int y1, int y2, double belmagassag) {
        if (mysql == null || kontext == null || falNezetElemId <= 0 || !isSzinkronizalhatoTipus(tipus)) {
            return;
        }
        RajzFalNezetService.ensureSchema(mysql);
        mysql.ensureRajzElemKapcsolatSchema();

        double marany = kontext.marany();
        FalElemMeret meret = szamolSnapshot(tipus, x1, x2, y1, y2,
                kontext.falHosszCm(), kontext.falMagassagCm(), marany);
        String meglevoOldal = "";
        if (falNezetElemId > 0) {
            String o = mysql.Leker("rajz_elem_kapcsolat", "pozicio_oldal",
                    "WHERE fal_nezet_elem_id='" + falNezetElemId + "'");
            if (o != null) {
                meglevoOldal = o;
            }
        }
        meret = FalMeretSzamitas.egyeztetMeglevoOldallal(meret, meglevoOldal, kontext.falHosszCm());
        Double fuggolegesCm = computeFuggolegesCmSnapshot(tipus, x1, x2, y1, y2, belmagassag, marany);

        String elemNev = nev != null ? nev : "";
        mysql.upsertRajzElemKapcsolat(
                kontext.alaprajzRajzId(),
                falNezetRajzId,
                kontext.falElemId(),
                falNezetElemId,
                meret.pozicioBalCm,
                meret.magassagPadloCm,
                meret.pozicioOldal,
                meret.pozicioPeremCm,
                fuggolegesCm,
                tipus,
                elemNev,
                meret.meretFelirat);
    }

    /** Alaprajz fa: fal alatti kapcsolt falnézet elemek (nem rajzelem gyerek-mappa). */
    public static List<FalKapcsolatFaBejegyzes> listKapcsolatokForFal(Mysql mysql, int alaprajzId, int falElemId) {
        List<FalKapcsolatFaBejegyzes> lista = new ArrayList<>();
        if (mysql == null || alaprajzId <= 0 || falElemId <= 0) {
            return lista;
        }
        mysql.ensureRajzElemKapcsolatSchema();
        List<Map<String, Object>> sorok = mysql.lekerAdatok(
                "rajz_elem_kapcsolat",
                List.of("fal_nezet_elem_id", "elem_nev", "meret_felirat", "pozicio_oldal", "elem_tipus"),
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_elem_id='" + falElemId
                        + "' ORDER BY pozicio_along_fal_cm ASC");
        if (sorok == null) {
            return lista;
        }
        for (Map<String, Object> sor : sorok) {
            int fnId = toInt(sor.get("fal_nezet_elem_id"));
            if (fnId <= 0) {
                continue;
            }
            lista.add(new FalKapcsolatFaBejegyzes(
                    falElemId,
                    fnId,
                    toInt(sor.get("elem_tipus")),
                    sor.get("elem_nev") != null ? String.valueOf(sor.get("elem_nev")) : "",
                    sor.get("meret_felirat") != null ? String.valueOf(sor.get("meret_felirat")) : "",
                    sor.get("pozicio_oldal") != null ? String.valueOf(sor.get("pozicio_oldal")) : ""));
        }
        return lista;
    }

    /** Egyetlen lekérdezéssel betölti az összes falhoz tartozó kapcsolatot az alaprajzon. */
    public static Map<Integer, List<FalKapcsolatFaBejegyzes>> listKapcsolatokForAlaprajz(Mysql mysql, int alaprajzId) {
        Map<Integer, List<FalKapcsolatFaBejegyzes>> map = new java.util.HashMap<>();
        if (mysql == null || alaprajzId <= 0) {
            return map;
        }
        mysql.ensureRajzElemKapcsolatSchema();
        List<Map<String, Object>> sorok = mysql.lekerAdatok(
                "rajz_elem_kapcsolat",
                List.of("fal_elem_id", "fal_nezet_elem_id", "elem_nev", "meret_felirat", "pozicio_oldal", "elem_tipus"),
                "WHERE alaprajz_id='" + alaprajzId + "' ORDER BY fal_elem_id ASC, pozicio_along_fal_cm ASC");
        if (sorok == null) {
            return map;
        }
        for (Map<String, Object> sor : sorok) {
            int falElemId = toInt(sor.get("fal_elem_id"));
            int fnId = toInt(sor.get("fal_nezet_elem_id"));
            if (falElemId <= 0 || fnId <= 0) {
                continue;
            }
            map.computeIfAbsent(falElemId, k -> new ArrayList<>()).add(new FalKapcsolatFaBejegyzes(
                    falElemId,
                    fnId,
                    toInt(sor.get("elem_tipus")),
                    sor.get("elem_nev") != null ? String.valueOf(sor.get("elem_nev")) : "",
                    sor.get("meret_felirat") != null ? String.valueOf(sor.get("meret_felirat")) : "",
                    sor.get("pozicio_oldal") != null ? String.valueOf(sor.get("pozicio_oldal")) : ""));
        }
        return map;
    }

    public static void deleteByFalNezetElem(Mysql mysql, int falNezetElemId) {
        if (mysql == null || falNezetElemId <= 0) {
            return;
        }
        mysql.ensureRajzElemKapcsolatSchema();
        mysql.deleteRajzElemKapcsolatByFalNezetElem(falNezetElemId);
    }

    /** Alaprajz Tervező: jelölők újratöltése a falvonalakra. */
    public static void refreshAlaprajzJelolok(Mysql mysql, Tervezo alaprajz) {
        if (mysql == null || alaprajz == null || !alaprajz.isAlaprajzMod()) {
            return;
        }
        int alaprajzId = Funkciok.SzovegSzamma(alaprajz.RajzId);
        AlaprajzJelolokSnapshot snapshot = loadAlaprajzJelolokSnapshot(mysql, alaprajzId, alaprajz.marany);
        applyAlaprajzJelolokSnapshot(alaprajz, snapshot);
    }

    /** Csak DB-művelet — háttérszálról hívható. */
    public static AlaprajzJelolokSnapshot loadAlaprajzJelolokSnapshot(Mysql mysql, int alaprajzId, double maranyHint) {
        AlaprajzJelolokSnapshot snapshot = new AlaprajzJelolokSnapshot();
        snapshot.alaprajzId = alaprajzId;
        if (mysql == null || alaprajzId <= 0) {
            return snapshot;
        }
        mysql.ensureRajzElemKapcsolatSchema();
        snapshot.sorok = mysql.lekerAdatokCustom(
                "SELECT k.fal_elem_id, k.fal_nezet_elem_id, k.pozicio_along_fal_cm, k.magassag_padlo_cm, k.magassag_cm, "
                        + "k.pozicio_oldal, k.pozicio_perem_cm, k.meret_felirat, k.fuggoleges_hossz_cm, k.elem_nev, "
                        + "k.alaprajz_meroleges_offset_px, k.alaprajz_jelolo_meret_px, "
                        + "fe.tipus AS fn_tipus, fe.ertek AS fn_ertek, fe.megjelenit AS fn_megjelenit, "
                        + "r.fal_hossz_cm AS fal_hossz_cm "
                        + "FROM rajz_elem_kapcsolat k "
                        + "LEFT JOIN rajzelem fe ON fe.id = k.fal_nezet_elem_id "
                        + "LEFT JOIN rajzok r ON r.id = k.fal_nezet_rajz_id "
                        + "WHERE k.alaprajz_id=" + alaprajzId + " "
                        + "ORDER BY k.fal_elem_id, k.pozicio_oldal, k.pozicio_along_fal_cm");
        snapshot.marany = maranyHint;
        if (snapshot.marany <= 0.0) {
            String maranyS = mysql.Leker("rajzok", "marany", "WHERE id='" + alaprajzId + "'");
            snapshot.marany = Funkciok.SzovegDoublera(maranyS);
        }
        return snapshot;
    }

    /** A korábban betöltött snapshot alkalmazása EDT-n: a jelenlegi rajz elemei alapján. */
    public static void applyAlaprajzJelolokSnapshot(Tervezo alaprajz, AlaprajzJelolokSnapshot snapshot) {
        if (alaprajz == null || snapshot == null || !alaprajz.isAlaprajzMod()) {
            return;
        }
        TervRajz rajz = (TervRajz) alaprajz.TervRajzLabel;
        rajz.falSzinkronJelolok.clear();
        List<Map<String, Object>> sorok = snapshot.sorok;
        double marany = snapshot.marany > 0 ? snapshot.marany : Math.max(0.001, alaprajz.marany);
        if (sorok == null || sorok.isEmpty()) {
            SoroltCsoportRajzService.frissitAlaprajz(rajz, alaprajz, marany);
            alaprajz.alaprajzSoroltMegjelenitesFrissitve();
            return;
        }

        for (int i = 0; i < sorok.size();) {
            Map<String, Object> elsoSor = sorok.get(i);
            int csoportFalElemId = toInt(elsoSor.get("fal_elem_id"));
            String csoportOldal = elsoSor.get("pozicio_oldal") != null ? String.valueOf(elsoSor.get("pozicio_oldal")) : "";
            double elozoAlongCm = toDouble(elsoSor.get("pozicio_along_fal_cm"));
            double alongOsszeg = elozoAlongCm;
            int csoportVege = i + 1;
            while (csoportVege < sorok.size()) {
                Map<String, Object> kovSor = sorok.get(csoportVege);
                int kovFalElemId = toInt(kovSor.get("fal_elem_id"));
                String kovOldal = kovSor.get("pozicio_oldal") != null ? String.valueOf(kovSor.get("pozicio_oldal")) : "";
                double kovAlongCm = toDouble(kovSor.get("pozicio_along_fal_cm"));
                if (kovFalElemId != csoportFalElemId
                        || !kovOldal.equals(csoportOldal)
                        || Math.abs(kovAlongCm - elozoAlongCm) > 8.5) {
                    break;
                }
                alongOsszeg += kovAlongCm;
                elozoAlongCm = kovAlongCm;
                csoportVege++;
            }
            int csoportMeret = csoportVege - i;
            double csoportAlongCm = csoportMeret > 1 ? alongOsszeg / csoportMeret : elozoAlongCm;
            for (int csoportIndex = 0; csoportIndex < csoportMeret; csoportIndex++) {
                Map<String, Object> sor = sorok.get(i + csoportIndex);
                addFalSzinkronJeloloSor(rajz, marany, sor, csoportMeret > 1 ? csoportAlongCm : null,
                        csoportMeret > 1 ? csoportIndex : 0);
            }
            i = csoportVege;
        }
        SoroltCsoportRajzService.frissitAlaprajz(rajz, alaprajz, marany);
        alaprajz.alaprajzSoroltMegjelenitesFrissitve();
    }

    /** Alaprajz jelölők DB-snapshotja későbbi EDT-feldolgozáshoz. */
    public static final class AlaprajzJelolokSnapshot {
        public int alaprajzId;
        public double marany;
        public List<Map<String, Object>> sorok;
    }

    private static void addFalSzinkronJeloloSor(TervRajz rajz, double marany, Map<String, Object> sor,
            Double csoportAlongCm, int merolegesIndex) {
            if (toInt(sor.get("fn_megjelenit")) == 0) {
                return;
            }
            int falElemId = toInt(sor.get("fal_elem_id"));
            int falNezetElemId = toInt(sor.get("fal_nezet_elem_id"));
            double alongCm = toDouble(sor.get("pozicio_along_fal_cm"));
            double padloCm = toDouble(sor.get("magassag_padlo_cm"));
            if (padloCm <= 0.0) {
                padloCm = toDouble(sor.get("magassag_cm"));
            }
            String pozOldal = sor.get("pozicio_oldal") != null ? String.valueOf(sor.get("pozicio_oldal")) : "";
            double peremCm = toDouble(sor.get("pozicio_perem_cm"));
            String meretFelirat = sor.get("meret_felirat") != null ? String.valueOf(sor.get("meret_felirat")) : "";
            Double fuggoleges = toDoubleObj(sor.get("fuggoleges_hossz_cm"));
            String elemNev = sor.get("elem_nev") != null ? String.valueOf(sor.get("elem_nev")) : "";
            int fnTipus = toInt(sor.get("fn_tipus"));
            String fnErtek = sor.get("fn_ertek") != null ? String.valueOf(sor.get("fn_ertek")) : "";
            double falHosszCm = toDouble(sor.get("fal_hossz_cm"));
            Double kezioffset = toDoubleSignedObj(sor.get("alaprajz_meroleges_offset_px"));
            Integer kezimeret = toIntObj(sor.get("alaprajz_jelolo_meret_px"));

            RajzElem fal = findElemById(rajz, falElemId);
            if (fal == null) {
                return;
            }
            double o = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
            if (falHosszCm <= 0.0) {
                falHosszCm = RajzFalNezetService.wallLengthCm(fal, marany > 0 ? marany : 1.0, o);
            }
            Point pt = wallPointAtCm(fal, csoportAlongCm != null ? csoportAlongCm : alongCm, falHosszCm, o);
            double offsetPx;
            String oldalRajzolashoz = pozOldal;
            if (kezioffset != null) {
                offsetPx = Math.abs(kezioffset);
                oldalRajzolashoz = kezioffset < 0.0 ? FalMeretSzamitas.OLDAL_JOBB : FalMeretSzamitas.OLDAL_BAL;
            } else {
                offsetPx = 18.0 + merolegesIndex * 24.0;
            }
            pt = offsetPointFromWall(fal, pt, oldalRajzolashoz, offsetPx);
            String cimke = buildCimke(elemNev, meretFelirat, pozOldal, peremCm, padloCm, fuggoleges);
            FalSzinkronJelolo jel = new FalSzinkronJelolo(
                    falElemId, falNezetElemId, pt.x, pt.y, cimke, meretFelirat, pozOldal, peremCm, padloCm,
                    fnTipus, fnErtek, kezioffset != null ? kezioffset : 0.0, kezimeret != null ? kezimeret : 0);
            jel.megjelenit = toInt(sor.get("fn_megjelenit")) != 0;
            rajz.falSzinkronJelolok.add(jel);
    }

    /** Falnézet kurzor / elem → alaprajz pont a fal mentén (logikai koordináta). */
    public static java.awt.Point falNezetToAlaprajzPont(FalNezetKontext kontext, double falNezetCxLog,
            TervRajz falRajz) {
        if (kontext == null || falRajz == null || kontext.falHosszCm() <= 0) {
            return null;
        }
        RajzElem fal = findElemById(falRajz, kontext.falElemId());
        int wx1 = fal != null ? fal.EgyenesX1 : kontext.falWallLogX1();
        int wy1 = fal != null ? fal.EgyenesY1 : kontext.falWallLogY1();
        int wx2 = fal != null ? fal.EgyenesX2 : kontext.falWallLogX2();
        int wy2 = fal != null ? fal.EgyenesY2 : kontext.falWallLogY2();
        double vaszonW = FalNezetKoordinata.vaszonLogSzelessegPx(kontext.falHosszCm(), kontext.marany());
        if (vaszonW <= 0) {
            return null;
        }
        double alongCm = Math.max(0, Math.min(kontext.falHosszCm(),
                falNezetCxLog / vaszonW * kontext.falHosszCm()));
        double o = kontext.alaprajzOszto() > 0 ? kontext.alaprajzOszto() : 1.0;
        return wallPointAtCm(wx1, wy1, wx2, wy2, alongCm, kontext.falHosszCm(), o);
    }

    static Point wallPointAtCm(RajzElem fal, double alongCm, double falHosszCm, double oszto) {
        return wallPointAtCm(fal.EgyenesX1, fal.EgyenesY1, fal.EgyenesX2, fal.EgyenesY2, alongCm, falHosszCm, oszto);
    }

    static Point wallPointAtCm(int x1, int y1, int x2, int y2, double alongCm, double falHosszCm, double oszto) {
        double t = falHosszCm > 0.0 ? alongCm / falHosszCm : 0.0;
        t = Math.max(0.0, Math.min(1.0, t));
        double lx = x1 + t * (x2 - x1);
        double ly = y1 + t * (y2 - y1);
        return new Point((int) Math.round(lx * oszto), (int) Math.round(ly * oszto));
    }

    private static Point offsetPointFromWall(RajzElem fal, Point pt, String pozOldal, double offsetPx) {
        if (fal == null || pt == null || offsetPx <= 0.0) {
            return pt;
        }
        double[] n = PlanWallRules.wallNormal(fal.EgyenesX1, fal.EgyenesY1, fal.EgyenesX2, fal.EgyenesY2);
        double oldalIrany = FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(pozOldal) ? -1.0 : 1.0;
        return new Point(
                (int) Math.round(pt.x + n[0] * offsetPx * oldalIrany),
                (int) Math.round(pt.y + n[1] * offsetPx * oldalIrany));
    }

    private static RajzElem findElemById(TervRajz rajz, int id) {
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.getId() == id) {
                return e;
            }
        }
        return null;
    }

    private static String buildCimke(String elemNev, String meretFelirat, String pozOldal,
            double peremCm, double padloCm, Double fuggolegesCm) {
        String nev = elemNev == null ? "" : elemNev.trim();
        String meret = meretFelirat != null && !meretFelirat.trim().isEmpty()
                ? meretFelirat.trim()
                : FalMeretSzamitas.formatMeretFelirat(
                        pozOldal != null && !pozOldal.isEmpty() ? pozOldal : FalMeretSzamitas.OLDAL_BAL,
                        peremCm, padloCm);
        if (fuggolegesCm != null && fuggolegesCm > 0.0) {
            meret = meret + " ↑" + Math.round(fuggolegesCm);
        }
        if (nev.isEmpty()) {
            return meret;
        }
        return nev + " · " + meret;
    }

    private static FalElemMeret szamolSnapshot(int tipus, int x1, int x2, int y1, int y2,
            double falHosszCm, double falMagassagCm, double marany) {
        double cx;
        double cyPadlo;
        if (tipus == 4 || tipus == 5 || tipus == 6) {
            cx = x1 + Math.max(1, x2) / 2.0;
            cyPadlo = y1 + Math.max(1, y2) / 2.0;
        } else {
            cx = (x1 + x2) / 2.0;
            cyPadlo = (y1 + y2) / 2.0;
        }
        return FalMeretSzamitas.szamolKozep(cx, cyPadlo, falHosszCm, falMagassagCm, marany, 1.0);
    }

    private static Double computeFuggolegesCmSnapshot(int tipus, int x1, int x2, int y1, int y2,
            double belmagassag, double marany) {
        if (tipus == 2) {
            double dx = x2 - x1;
            double dy = y2 - y1;
            if (Math.abs(dy) >= Math.abs(dx)) {
                return RajzCmSzamitas.logicalHosszCm(x1, y1, x2, y2, 1.0, marany);
            }
            return null;
        }
        if (tipus == 4 && belmagassag > 0.0) {
            return belmagassag;
        }
        return null;
    }

    private static int toInt(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number) {
            return ((Number) o).intValue();
        }
        return Funkciok.SzovegSzamma(String.valueOf(o));
    }

    private static double toDouble(Object o) {
        if (o == null) {
            return 0.0;
        }
        if (o instanceof Number) {
            return ((Number) o).doubleValue();
        }
        return Funkciok.SzovegDoublera(String.valueOf(o));
    }

    private static Double toDoubleObj(Object o) {
        if (o == null) {
            return null;
        }
        double v = toDouble(o);
        return v > 0.0 ? v : null;
    }

    private static Double toDoubleSignedObj(Object o) {
        if (o == null) {
            return null;
        }
        return toDouble(o);
    }

    private static Integer toIntObj(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.valueOf(String.valueOf(o));
        } catch (Exception ex) {
            return null;
        }
    }
}
