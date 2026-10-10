package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;

/**
 * Falnézet rajzok létrehozása / megnyitása (fázis C – desktop v1).
 */
public final class RajzFalNezetService {

    private static final Logger LOG = Logger.getLogger(RajzFalNezetService.class.getName());
    private static final double DEFAULT_FAL_MAGASSAG_CM = 270.0;
    private static final int MIN_CANVAS_PX = 320;

    private RajzFalNezetService() {
    }

    public static void ensureSchema(Mysql mysql) {
        if (mysql == null) {
            return;
        }
        mysql.ensureRajzFalNezetSchema();
    }

    /**
     * Dupla kattintás egy fal szakaszra (tipus 1–2) az alaprajz Tervezőben.
     */
    /**
     * "Fal-lefordulás": megnyitja a fal falnézetét, és a falnézet egyenes-rajzolóját automatikusan
     * elindítja a fal tetején, az alaprajzi kattintásnak megfelelő pozíciónál. Ha a falnézet már
     * létezik, akkor azt aktiválja és ugyancsak elindítja az egyenes rajzolást.
     */
    public static void openFalNezetFromWallFoldDown(KezeloFelulet fo, Tervezo alaprajzAblak, RajzElem falElem,
            double alongCm, String primaryEszkozNev, java.util.List<String> tovabbiEszkozNevek,
            boolean primaryMagassaggal) {
        Tervezo falTervezo = openOrFocusFalNezet(fo, alaprajzAblak, falElem);
        if (falTervezo == null) {
            return;
        }
        final Tervezo target = falTervezo;
        javax.swing.SwingUtilities.invokeLater(() -> {
            target.inditFalnezetEgyenesFalLefordulashoz(alongCm, primaryEszkozNev,
                    tovabbiEszkozNevek, primaryMagassaggal);
        });
    }

    public static void openFalNezetFromWallFoldDown(KezeloFelulet fo, Tervezo alaprajzAblak, RajzElem falElem,
            double alongCm, Tervezo.TobbEszkozNyomvonalNode nyomvonalFa, boolean primaryMagassaggal) {
        Tervezo falTervezo = openOrFocusFalNezet(fo, alaprajzAblak, falElem);
        if (falTervezo == null || nyomvonalFa == null) {
            return;
        }
        final Tervezo target = falTervezo;
        final Tervezo.TobbEszkozNyomvonalNode faMasolat = nyomvonalFa.masolat();
        javax.swing.SwingUtilities.invokeLater(() ->
                target.inditFalnezetEgyenesFalLefordulashoz(alongCm, faMasolat, primaryMagassaggal));
    }

    /**
     * Megnyitja vagy aktiválja a fal falnézet ablakát, és visszaadja a Tervezőjét. A logika
     * megegyezik {@link #openFalNezetFromWall(KezeloFelulet, Tervezo, RajzElem)}-val.
     */
    /**
     * Alaprajzi kattintásból meghatározza, melyik fal nyíljon meg (falnézet). Előbb falnézeti
     * szinkron-jelölő / szerelvény-ikon, nem a kábel nyomvonal (tipus 2, nem fali szerelés).
     */
    public static RajzElem resolveFalElemAlaprajzKattintas(Tervezo alaprajzAblak, int screenX, int screenY) {
        if (alaprajzAblak == null || !alaprajzAblak.isAlaprajzMod()
                || !(alaprajzAblak.TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        FalSzinkronJelolo jel = rajz.talalFalSzinkronJeloloKepponton(screenX, screenY);
        if (jel != null && jel.falElemId > 0) {
            RajzElem fal = findElemById(rajz, jel.falElemId);
            if (fal != null && PlanWallRules.isFalVonal(fal)) {
                return fal;
            }
        }
        RajzElem talalt = rajz.lekerElemFelhasznaloiKattintas(screenX, screenY);
        if (talalt == null) {
            return null;
        }
        if (PlanWallRules.isFalVonal(talalt)) {
            return talalt;
        }
        if (talalt.Tipus == 4 || talalt.Tipus == 5 || talalt.Tipus == 6) {
            return findWallForSzerelveny(rajz, talalt);
        }
        return null;
    }

    /**
     * Fali eszköz „falra fordulás”: csak a falvonal geometriája (nem szinkron-jelölő / másik
     * fal sarkán lévő ikon). Saroknál a rajzolás kezdőpontja és iránya dönt.
     */
    public static RajzElem resolveFalElemFalLefordulashoz(Tervezo alaprajzAblak, int screenX, int screenY) {
        if (alaprajzAblak == null || !alaprajzAblak.isAlaprajzMod()
                || !(alaprajzAblak.TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        int anchorX = -1;
        int anchorY = -1;
        boolean masodikPont = alaprajzAblak.allapot == 13 || alaprajzAblak.allapot == 8;
        if (masodikPont && rajz.folyamatos > 0) {
            anchorX = rajz.X1;
            anchorY = rajz.Y1;
        }
        RajzElem fal = valasztFalVonalRajzolashoz(rajz, screenX, screenY, anchorX, anchorY, 22.0, false);
        if (fal != null) {
            return fal;
        }
        // Első kattintás: saroknál ne másik fal jelölője nyissa meg a falnézetet – csak belső szakasz.
        if (!masodikPont) {
            return valasztFalVonalRajzolashoz(rajz, screenX, screenY, -1, -1, 22.0, true);
        }
        return null;
    }

    private static final class SzakaszProjekcio {
        final double t;
        final double tav;

        SzakaszProjekcio(double t, double tav) {
            this.t = t;
            this.tav = tav;
        }
    }

    private static SzakaszProjekcio projekcioSzakaszra(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return new SzakaszProjekcio(0.0, Math.hypot(px - x1, py - y1));
        }
        double t = ((px - x1) * dx + (py - y1) * dy) / len2;
        double tClamped = Math.max(0.0, Math.min(1.0, t));
        double qx = x1 + tClamped * dx;
        double qy = y1 + tClamped * dy;
        return new SzakaszProjekcio(t, Math.hypot(px - qx, py - qy));
    }

    /**
     * Több fal találkozásánál pontszám alapján választ (távolság, sarok, rajzolás iránya).
     */
    private static RajzElem valasztFalVonalRajzolashoz(TervRajz rajz, int screenX, int screenY,
            int anchorX, int anchorY, double maxTavPx, boolean csakBelsoSzakasz) {
        RajzElem legjobb = null;
        double legjobbPontszam = Double.MAX_VALUE;
        double tolerancia = Math.max(6.0, maxTavPx);
        boolean vanHorgony = anchorX >= 0 && anchorY >= 0;

        for (RajzElem e : rajz.Elemek) {
            if (e == null || !e.Megjelenit || e.getId() <= 0 || !PlanWallRules.isFalVonal(e)) {
                continue;
            }
            double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
            double x1 = e.EgyenesX1 * oszto;
            double y1 = e.EgyenesY1 * oszto;
            double x2 = e.EgyenesX2 * oszto;
            double y2 = e.EgyenesY2 * oszto;
            SzakaszProjekcio klikk = projekcioSzakaszra(screenX, screenY, x1, y1, x2, y2);
            if (klikk.tav > tolerancia) {
                continue;
            }
            if (csakBelsoSzakasz && (klikk.t < 0.15 || klikk.t > 0.85)) {
                continue;
            }

            double pontszam = klikk.tav;
            double vegTav = Math.min(Math.hypot(screenX - x1, screenY - y1), Math.hypot(screenX - x2, screenY - y2));
            if (vegTav < 14.0) {
                pontszam += 18.0;
            } else if (klikk.t > 0.08 && klikk.t < 0.92) {
                pontszam -= 4.0;
            }

            if (vanHorgony) {
                SzakaszProjekcio horg = projekcioSzakaszra(anchorX, anchorY, x1, y1, x2, y2);
                if (horg.tav > tolerancia + 8.0) {
                    pontszam += 80.0;
                } else {
                    pontszam += 0.35 * horg.tav;
                    double tMin = Math.min(klikk.t, horg.t);
                    double tMax = Math.max(klikk.t, horg.t);
                    if (tMax - tMin > 0.02) {
                        pontszam -= 6.0;
                    }
                }
                double vx = screenX - anchorX;
                double vy = screenY - anchorY;
                double vLen = Math.hypot(vx, vy);
                double fLen = Math.hypot(x2 - x1, y2 - y1);
                if (vLen > 4.0 && fLen > 1e-6) {
                    double falIx = (x2 - x1) / fLen;
                    double falIy = (y2 - y1) / fLen;
                    double dot = Math.abs((vx * falIx + vy * falIy) / vLen);
                    if (dot > 0.82) {
                        pontszam -= 8.0;
                    } else if (dot < 0.45) {
                        pontszam += 12.0;
                    }
                }
            }

            if (pontszam < legjobbPontszam) {
                legjobbPontszam = pontszam;
                legjobb = e;
            }
        }
        return legjobb;
    }

    /** Szerelvény (pl. kötődoboz ikon) → hozzá tartozó fali szerelés falvonal. */
    private static RajzElem findWallForSzerelveny(TervRajz rajz, RajzElem szerelveny) {
        if (rajz == null || szerelveny == null) {
            return null;
        }
        if (szerelveny.mappa > 0) {
            RajzElem parent = findElemById(rajz, szerelveny.mappa);
            if (parent != null && PlanWallRules.isFalVonal(parent)) {
                return parent;
            }
        }
        double cx = szerelveny.EgyenesX1 + szerelveny.EgyenesX2 / 2.0;
        double cy = szerelveny.EgyenesY1 + szerelveny.EgyenesY2 / 2.0;
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        int kx = (int) Math.round(cx * oszto);
        int ky = (int) Math.round(cy * oszto);
        return legkozelebbiFalVonal(rajz, kx, ky, 80.0);
    }

    private static RajzElem legkozelebbiFalVonal(TervRajz rajz, int screenX, int screenY) {
        return legkozelebbiFalVonal(rajz, screenX, screenY, 80.0);
    }

    private static RajzElem legkozelebbiFalVonal(TervRajz rajz, int screenX, int screenY, double maxTavPx) {
        RajzElem legjobb = null;
        double legjobbTav = Double.MAX_VALUE;
        double tolerancia = Math.max(5.0, maxTavPx);
        for (RajzElem e : rajz.Elemek) {
            if (e == null || !e.Megjelenit || e.getId() <= 0 || !PlanWallRules.isFalVonal(e)) {
                continue;
            }
            double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
            double x1 = e.EgyenesX1 * oszto;
            double y1 = e.EgyenesY1 * oszto;
            double x2 = e.EgyenesX2 * oszto;
            double y2 = e.EgyenesY2 * oszto;
            double tav = tavolsagPonttolSzakaszig(screenX, screenY, x1, y1, x2, y2);
            if (tav < legjobbTav && tav <= tolerancia) {
                legjobbTav = tav;
                legjobb = e;
            }
        }
        return legjobb;
    }

    private static double tavolsagPonttolSzakaszig(double px, double py, double x1, double y1, double x2, double y2) {
        return projekcioSzakaszra(px, py, x1, y1, x2, y2).tav;
    }

    private static RajzElem findElemById(TervRajz rajz, int id) {
        if (rajz == null || id <= 0) {
            return null;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.getId() == id) {
                return e;
            }
        }
        return null;
    }

    static Tervezo openOrFocusFalNezet(KezeloFelulet fo, Tervezo alaprajzAblak, RajzElem falElem) {
        if (fo == null || alaprajzAblak == null || falElem == null) {
            return null;
        }
        if (!PlanWallRules.isFalVonal(falElem)) {
            return null;
        }
        if (falElem.Tipus != 1 && falElem.Tipus != 2) {
            return null;
        }
        if (falElem.getId() <= 0) {
            return null;
        }
        if (alaprajzAblak.isFalNezetMod()) {
            return null;
        }
        double marany = alaprajzAblak.marany;
        if (marany <= 0.0) {
            return null;
        }

        Mysql mysql = fo.mysql;
        ensureSchema(mysql);

        int alaprajzId = Funkciok.SzovegSzamma(alaprajzAblak.RajzId);
        int falElemId = falElem.getId();
        if (alaprajzId <= 0) {
            return null;
        }
        Tervezo nyitott = focusNyitottFalNezet(fo, alaprajzAblak, alaprajzId, falElemId);
        if (nyitott != null) {
            return nyitott;
        }
        int falNezetRajzId = findFalNezetRajzId(mysql, alaprajzId, falElemId);
        double oszto = ((TervRajz) alaprajzAblak.TervRajzLabel).Oszto;
        if (oszto <= 0.0) {
            oszto = 1.0;
        }
        double falHosszCm = wallLengthCm(falElem, marany, oszto);
        double falMagassagCm = falMagassagCmFromWallElem(mysql, falElem);

        if (falNezetRajzId > 0) {
            frissitFalHosszCmHaKell(mysql, falNezetRajzId, falHosszCm);
            if (falMagassagCm <= 0.0) {
                falMagassagCm = readFalMagassagCm(mysql, falNezetRajzId);
            }
            if (falMagassagCm <= 0.0) {
                falMagassagCm = promptFalMagassagCm(alaprajzAblak);
                if (falMagassagCm <= 0.0) {
                    return null;
                }
                mysql.AdatAtir("rajzok", "fal_magassag_cm", String.valueOf(falMagassagCm),
                        "WHERE id='" + falNezetRajzId + "'");
            } else {
                mysql.AdatAtir("rajzok", "fal_magassag_cm", String.valueOf(falMagassagCm),
                        "WHERE id='" + falNezetRajzId + "'");
            }
        } else {
            if (falMagassagCm <= 0.0) {
                falMagassagCm = promptFalMagassagCm(alaprajzAblak);
                if (falMagassagCm <= 0.0) {
                    return null;
                }
            }
            falNezetRajzId = mysql.UjFalNezetRajz(alaprajzId, falElemId, falHosszCm, falMagassagCm);
            if (falNezetRajzId <= 0) {
                return null;
            }
        }

        String falCim = buildFalCim(falElem, falHosszCm, falMagassagCm);
        int vaszonW = FalNezetKoordinata.vaszonLogSzelessegPx(falHosszCm, marany);
        int vaszonH = FalNezetKoordinata.vaszonLogMagassagPx(falMagassagCm, marany);
        int displayW = FalNezetKoordinata.teljesKepSzelesseg(vaszonW);
        int displayH = FalNezetKoordinata.teljesKepMagassag(vaszonH);
        BufferedImage ures = new BufferedImage(displayW, displayH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = ures.createGraphics();
        g.setColor(new Color(248, 248, 252));
        g.fillRect(0, 0, displayW, displayH);
        g.dispose();

        double alapOszto = ((TervRajz) alaprajzAblak.TervRajzLabel).Oszto;
        if (alapOszto <= 0.0) {
            alapOszto = 1.0;
        }
        FalNezetKontext kontext = new FalNezetKontext(
                alaprajzId, falElemId, falCim, falHosszCm, falMagassagCm, marany,
                falElem.EgyenesX1, falElem.EgyenesY1, falElem.EgyenesX2, falElem.EgyenesY2, alapOszto);
        Tervezo falAblak = new Tervezo(fo, new ImageIcon(ures), alaprajzAblak.MunkaId,
                String.valueOf(falNezetRajzId), null, kontext);
        PlanWallRules.FalOldalMeta falMeta = PlanWallRules.parseFalMeta(
                PlanWallRules.ensureFalMetaErtek(PlanWallRules.elemErtek(falElem)));
        TervRajz falRajz = (TervRajz) falAblak.TervRajzLabel;
        PlanWallRules.alkalmazFalNezetOldalCimkek(falRajz, falMeta);
        falAblak.initFalNezetMinimap(alaprajzAblak);
        falAblak.show();
        falAblak.OlvasTipus = 0;
        return falAblak;
    }

    /** Ha már nyitva van ugyanez a falnézet, fókuszálja a fület. */
    private static Tervezo focusNyitottFalNezet(KezeloFelulet fo, Tervezo alaprajzAblak,
            int alaprajzId, int falElemId) {
        Tervezo nyitott = alaprajzAblak.findNyitottFalNezetAblak(alaprajzId, falElemId);
        if (nyitott == null) {
            return null;
        }
        try {
            if (fo != null && fo.ValtoAblak != null) {
                fo.ValtoAblak.setSelectedComponent(nyitott);
            }
        } catch (Exception ignored) {
            // Fül fókusz opcionális
        }
        return nyitott;
    }

    public static void openFalNezetFromWall(KezeloFelulet fo, Tervezo alaprajzAblak, RajzElem falElem) {
        if (fo == null || alaprajzAblak == null || falElem == null) {
            return;
        }
        if (!PlanWallRules.isFalVonal(falElem)) {
            return;
        }
        if (falElem.Tipus != 1 && falElem.Tipus != 2) {
            return;
        }
        if (falElem.getId() <= 0) {
            JOptionPane.showMessageDialog(alaprajzAblak,
                    "A fal még nincs elmentve. Előbb mentsd a rajzot.",
                    "Falnézet", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (alaprajzAblak.isFalNezetMod()) {
            return;
        }
        double marany = alaprajzAblak.marany;
        if (marany <= 0.0) {
            JOptionPane.showMessageDialog(alaprajzAblak,
                    "A falnézethez előbb állíts be méretarányt az alaprajzon.",
                    "Falnézet", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Mysql mysql = fo.mysql;
        ensureSchema(mysql);

        int alaprajzId = Funkciok.SzovegSzamma(alaprajzAblak.RajzId);
        int falElemId = falElem.getId();
        if (alaprajzId <= 0) {
            return;
        }
        if (focusNyitottFalNezet(fo, alaprajzAblak, alaprajzId, falElemId) != null) {
            return;
        }

        int falNezetRajzId = findFalNezetRajzId(mysql, alaprajzId, falElemId);
        double oszto = ((TervRajz) alaprajzAblak.TervRajzLabel).Oszto;
        if (oszto <= 0.0) {
            oszto = 1.0;
        }
        double falHosszCm = wallLengthCm(falElem, marany, oszto);
        double falMagassagCm = falMagassagCmFromWallElem(mysql, falElem);

        if (falNezetRajzId > 0) {
            frissitFalHosszCmHaKell(mysql, falNezetRajzId, falHosszCm);
            if (falMagassagCm <= 0.0) {
                falMagassagCm = readFalMagassagCm(mysql, falNezetRajzId);
            }
            if (falMagassagCm <= 0.0) {
                falMagassagCm = promptFalMagassagCm(alaprajzAblak);
                if (falMagassagCm <= 0.0) {
                    return;
                }
                mysql.AdatAtir("rajzok", "fal_magassag_cm", String.valueOf(falMagassagCm),
                        "WHERE id='" + falNezetRajzId + "'");
            } else {
                mysql.AdatAtir("rajzok", "fal_magassag_cm", String.valueOf(falMagassagCm),
                        "WHERE id='" + falNezetRajzId + "'");
            }
        } else {
            if (falMagassagCm <= 0.0) {
                falMagassagCm = promptFalMagassagCm(alaprajzAblak);
                if (falMagassagCm <= 0.0) {
                    return;
                }
            }
            falNezetRajzId = mysql.UjFalNezetRajz(alaprajzId, falElemId, falHosszCm, falMagassagCm);
            if (falNezetRajzId <= 0) {
                JOptionPane.showMessageDialog(alaprajzAblak,
                        "A falnézet rajz létrehozása nem sikerült.",
                        "Falnézet", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        String falCim = buildFalCim(falElem, falHosszCm, falMagassagCm);
        int vaszonW = FalNezetKoordinata.vaszonLogSzelessegPx(falHosszCm, marany);
        int vaszonH = FalNezetKoordinata.vaszonLogMagassagPx(falMagassagCm, marany);
        int displayW = FalNezetKoordinata.teljesKepSzelesseg(vaszonW);
        int displayH = FalNezetKoordinata.teljesKepMagassag(vaszonH);
        BufferedImage ures = new BufferedImage(displayW, displayH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = ures.createGraphics();
        g.setColor(new Color(248, 248, 252));
        g.fillRect(0, 0, displayW, displayH);
        g.dispose();

        double alapOszto = ((TervRajz) alaprajzAblak.TervRajzLabel).Oszto;
        if (alapOszto <= 0.0) {
            alapOszto = 1.0;
        }
        FalNezetKontext kontext = new FalNezetKontext(
                alaprajzId, falElemId, falCim, falHosszCm, falMagassagCm, marany,
                falElem.EgyenesX1, falElem.EgyenesY1, falElem.EgyenesX2, falElem.EgyenesY2, alapOszto);
        Tervezo falAblak = new Tervezo(fo, new ImageIcon(ures), alaprajzAblak.MunkaId,
                String.valueOf(falNezetRajzId), null, kontext);
        PlanWallRules.FalOldalMeta falMeta = PlanWallRules.parseFalMeta(
                PlanWallRules.ensureFalMetaErtek(PlanWallRules.elemErtek(falElem)));
        TervRajz falRajz = (TervRajz) falAblak.TervRajzLabel;
        PlanWallRules.alkalmazFalNezetOldalCimkek(falRajz, falMeta);
        falAblak.initFalNezetMinimap(alaprajzAblak);
        falAblak.show();
        falAblak.OlvasTipus = 0;
    }

    static int findFalNezetRajzId(Mysql mysql, int alaprajzId, int falElemId) {
        String id = mysql.Leker("rajzok", "id",
                "WHERE alaprajz_id='" + alaprajzId + "' AND fal_elem_id='" + falElemId
                        + "' AND szemlelet_tipus='" + RajzSzemleletTipus.FALNEZET + "' ORDER BY id DESC LIMIT 1");
        return Funkciok.SzovegSzamma(id);
    }

    private static double readFalMagassagCm(Mysql mysql, int falNezetRajzId) {
        return Funkciok.SzovegDoublera(mysql.Leker("rajzok", "fal_magassag_cm",
                "WHERE id='" + falNezetRajzId + "'"));
    }

    /**
     * Egyenes magassággal (tipus 1) → {@code belmagassag}; egyébként DB mező.
     */
    private static double falMagassagCmFromWallElem(Mysql mysql, RajzElem falElem) {
        if (falElem == null) {
            return 0.0;
        }
        if (falElem.Belm > 0.0) {
            return falElem.Belm;
        }
        if (falElem.getId() > 0 && mysql != null) {
            double db = Funkciok.SzovegDoublera(mysql.Leker("rajzelem", "belmagassag",
                    "WHERE id='" + falElem.getId() + "'"));
            if (db > 0.0) {
                return db;
            }
        }
        return 0.0;
    }

    private static double promptFalMagassagCm(java.awt.Component parent) {
        String input = JOptionPane.showInputDialog(parent,
                "Fal magassága (cm) – belmagasság / mennyezet:",
                String.valueOf((int) DEFAULT_FAL_MAGASSAG_CM));
        if (input == null || input.trim().isEmpty()) {
            return 0.0;
        }
        double cm = Funkciok.SzovegDoublera(input.trim());
        return cm > 0.0 ? cm : 0.0;
    }

    /**
     * Fal hossza cm-ben: logikai koordináta × aktuális {@code Oszto} × méretarány
     * (ugyanaz a képlet, mint a Tervező szakaszmérésnél).
     */
    static double wallLengthCm(RajzElem fal, double marany, double oszto) {
        if (fal == null || marany <= 0.0) {
            return 0.0;
        }
        return RajzCmSzamitas.logicalHosszCm(
                fal.EgyenesX1, fal.EgyenesY1, fal.EgyenesX2, fal.EgyenesY2, oszto, marany);
    }

    private static void frissitFalHosszCmHaKell(Mysql mysql, int falNezetRajzId, double ujHosszCm) {
        if (ujHosszCm <= 0.0) {
            return;
        }
        double regi = Funkciok.SzovegDoublera(mysql.Leker("rajzok", "fal_hossz_cm",
                "WHERE id='" + falNezetRajzId + "'"));
        if (regi <= 0.0 || Math.abs(regi - ujHosszCm) > 0.5) {
            mysql.AdatAtir("rajzok", "fal_hossz_cm", String.valueOf(ujHosszCm),
                    "WHERE id='" + falNezetRajzId + "'");
        }
    }

    private static String buildFalCim(RajzElem fal, double hosszCm, double magassagCm) {
        String nev = fal.nev != null && !fal.nev.trim().isEmpty() ? fal.nev.trim() : ("Fal #" + fal.getId());
        return nev + " (" + Math.round(hosszCm) + "×" + Math.round(magassagCm) + " cm)";
    }
}
