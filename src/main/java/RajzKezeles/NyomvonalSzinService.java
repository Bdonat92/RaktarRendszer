package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.awt.Color;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * Nyomvonalak automatikus, megkülönböztető színei (HSB aranyarány + ütközéskerülés).
 */
public final class NyomvonalSzinService {

    private static final float GOLDEN = 0.61803398875f;
    private static final float SAT = 0.72f;
    private static final float BRI = 0.88f;

    private NyomvonalSzinService() {
    }

    public static boolean kellUjSzin(Color c) {
        return c == null || isNearBlack(c) || isNearWhite(c);
    }

    public static Color alkalmazAutomatikusSzin(Tervezo tervezo) {
        if (tervezo == null) {
            return new Color(230, 126, 34);
        }
        Color c = kovetkezo(tervezo);
        tervezo.DolgozoSzin = c;
        tervezo.DolgozoSzinN = rgbKod(c);
        return c;
    }

    /** Ha már van élénk szín, azt adja; különben újat generál. */
    public static Color biztositDolgozoSzin(Tervezo tervezo) {
        if (tervezo == null) {
            return new Color(230, 126, 34);
        }
        if (!kellUjSzin(tervezo.DolgozoSzin)) {
            return tervezo.DolgozoSzin;
        }
        return alkalmazAutomatikusSzin(tervezo);
    }

    public static void masolSzin(Tervezo forras, Tervezo cel) {
        if (forras == null || cel == null || forras.DolgozoSzin == null) {
            return;
        }
        cel.DolgozoSzin = forras.DolgozoSzin;
        cel.DolgozoSzinN = forras.DolgozoSzinN;
    }

    public static String rgbKod(Color c) {
        if (c == null) {
            return "0,0,0";
        }
        return c.getRed() + "," + c.getGreen() + "," + c.getBlue();
    }

    public static Color kovetkezo(Tervezo tervezo) {
        List<Color> hasznalt = gyujtHasznaltVonalSzinek(tervezo);
        int n = hasznalt.size();
        for (int i = 0; i < 36; i++) {
            float h = ((n + i) * GOLDEN) % 1.0f;
            Color c = Color.getHSBColor(h, SAT, BRI);
            if (!utkozik(c, hasznalt)) {
                return c;
            }
        }
        return Color.getHSBColor((n * GOLDEN) % 1.0f, SAT, BRI);
    }

    /** Automatikus nyomvonal-csoport: kulcs / áramkör alapján stabil, eltérő szín. */
    public static Color szinKulcsbol(String kulcs, int aramkorId, SzerelvenyOsztaly osztaly) {
        int seed = aramkorId > 0 ? aramkorId : (kulcs == null ? 0 : kulcs.hashCode());
        float h = ((Math.floorMod(seed, 10_000) * GOLDEN) % 1.0f);
        // Enyhe osztály-eltolás, hogy dugalj / kapcsoló / egyéb családok is szétváljanak.
        if (osztaly == SzerelvenyOsztaly.DUGALJ) {
            h = (h + 0.08f) % 1.0f;
        } else if (osztaly == SzerelvenyOsztaly.KAPCSOLÓ || osztaly == SzerelvenyOsztaly.LÁMPA) {
            h = (h + 0.55f) % 1.0f;
        } else if (osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ || osztaly == SzerelvenyOsztaly.ELÓSZTÓ) {
            h = (h + 0.33f) % 1.0f;
        }
        return Color.getHSBColor(h, SAT, BRI);
    }

    private static List<Color> gyujtHasznaltVonalSzinek(Tervezo tervezo) {
        List<Color> ki = new ArrayList<>();
        if (tervezo == null) {
            return ki;
        }
        gyujtRajzrol(tervezo.TervRajzLabel instanceof TervRajz t ? t : null, ki);
        if (tervezo.FoAblak != null && KezeloFelulet.ValtoAblak != null) {
            for (int i = 0; i < KezeloFelulet.ValtoAblak.getTabCount(); i++) {
                Component c = KezeloFelulet.ValtoAblak.getComponentAt(i);
                if (c instanceof Tervezo t && t.TervRajzLabel instanceof TervRajz rajz && t != tervezo) {
                    gyujtRajzrol(rajz, ki);
                }
            }
        }
        return ki;
    }

    private static void gyujtRajzrol(TervRajz rajz, List<Color> ki) {
        if (rajz == null || rajz.Elemek == null) {
            return;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e == null || !e.Megjelenit || (e.Tipus != 1 && e.Tipus != 2)) {
                continue;
            }
            if (PlanWallRules.isFaliSzerelésNev(e.nev) || PlanWallRules.isFalVonal(e)) {
                continue;
            }
            if (e.Szin != null && !isNearBlack(e.Szin) && !isNearWhite(e.Szin)) {
                ki.add(e.Szin);
            }
        }
    }

    private static boolean utkozik(Color c, List<Color> hasznalt) {
        for (Color h : hasznalt) {
            if (h == null) {
                continue;
            }
            int dr = c.getRed() - h.getRed();
            int dg = c.getGreen() - h.getGreen();
            int db = c.getBlue() - h.getBlue();
            if (dr * dr + dg * dg + db * db < 55 * 55) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNearBlack(Color c) {
        return c.getRed() + c.getGreen() + c.getBlue() < 70;
    }

    private static boolean isNearWhite(Color c) {
        return c.getRed() + c.getGreen() + c.getBlue() > 720;
    }
}
