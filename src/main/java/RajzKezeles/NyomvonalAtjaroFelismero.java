package RajzKezeles;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Típus 3 téglalap és név alapján ajtó/nyílás a falon.
 */
public final class NyomvonalAtjaroFelismero {

    private NyomvonalAtjaroFelismero() {
    }

    public static List<NyomvonalAtjaro> gyujt(TervRajz rajz, NyomvonalTerv terv) {
        List<NyomvonalAtjaro> ki = new ArrayList<>();
        if (rajz == null || terv == null || terv.graf == null) {
            return ki;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e == null || !e.Megjelenit) {
                continue;
            }
            if (!atjaroE(e)) {
                continue;
            }
            int cx;
            int cy;
            int nyit;
            if (e.Tipus == 3) {
                cx = (e.EgyenesX1 + e.EgyenesX2) / 2;
                cy = (e.EgyenesY1 + e.EgyenesY2) / 2;
                nyit = Math.max(12, Math.min(Math.abs(e.EgyenesX2 - e.EgyenesX1),
                        Math.abs(e.EgyenesY2 - e.EgyenesY1)) / 2);
            } else {
                cx = e.EgyenesX1;
                cy = e.EgyenesY1;
                nyit = 40;
            }
            FalMentiGraf.FalEl fal = terv.graf.nearestFal(cx, cy);
            if (fal == null) {
                continue;
            }
            int[] proj = projekt(fal, cx, cy);
            int[] p1 = alongEltol(fal, proj, -nyit);
            int[] p2 = alongEltol(fal, proj, nyit);
            int[] szobak = ketHelyisegAFalnal(terv, fal, proj[0], proj[1]);
            ki.add(new NyomvonalAtjaro(fal.falElemId, p1[0], p1[1], p2[0], p2[1],
                    szobak[0], szobak[1], true));
        }
        return ki;
    }

    static boolean atjaroE(RajzElem e) {
        if (e.Tipus == 3) {
            return true;
        }
        String n = norm(e.nev) + " " + norm(e.Tipus_nev);
        return n.contains("ajto") || n.contains("nyilas") || n.contains("ablaknyil");
    }

    private static int[] ketHelyisegAFalnal(NyomvonalTerv terv, FalMentiGraf.FalEl fal, int x, int y) {
        int a = 0;
        int b = 0;
        for (Helyiseg h : terv.helyisegek) {
            if (!h.falElemIdk.contains(fal.falElemId) && !h.tartalmazLog(x, y)) {
                continue;
            }
            if (a == 0) {
                a = h.id;
            } else if (h.id != a) {
                b = h.id;
                break;
            }
        }
        if (b == 0) {
            double[] n = PlanWallRules.wallNormal(fal.x1, fal.y1, fal.x2, fal.y2);
            Helyiseg h2 = HelyisegFelismero.helyisegPontnal(terv.helyisegek,
                    (int) Math.round(x + n[0] * 18), (int) Math.round(y + n[1] * 18));
            Helyiseg h3 = HelyisegFelismero.helyisegPontnal(terv.helyisegek,
                    (int) Math.round(x - n[0] * 18), (int) Math.round(y - n[1] * 18));
            if (h2 != null) {
                a = a == 0 ? h2.id : a;
                if (h3 != null && h3.id != a) {
                    b = h3.id;
                }
            } else if (h3 != null) {
                a = a == 0 ? h3.id : a;
            }
        }
        return new int[] {a, b};
    }

    private static int[] projekt(FalMentiGraf.FalEl fal, int x, int y) {
        double dx = fal.x2 - fal.x1;
        double dy = fal.y2 - fal.y1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1) {
            return new int[] {fal.x1, fal.y1};
        }
        double t = ((x - fal.x1) * dx + (y - fal.y1) * dy) / len2;
        t = Math.max(0.08, Math.min(0.92, t));
        return new int[] {(int) Math.round(fal.x1 + t * dx), (int) Math.round(fal.y1 + t * dy)};
    }

    private static int[] alongEltol(FalMentiGraf.FalEl fal, int[] p, int px) {
        double dx = fal.x2 - fal.x1;
        double dy = fal.y2 - fal.y1;
        double len = Math.hypot(dx, dy);
        if (len < 1) {
            return p.clone();
        }
        return new int[] {
                (int) Math.round(p[0] + dx / len * px),
                (int) Math.round(p[1] + dy / len * px)
        };
    }

    private static String norm(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT)
                .replace('á', 'a').replace('é', 'e').replace('í', 'i')
                .replace('ó', 'o').replace('ö', 'o').replace('ő', 'o')
                .replace('ú', 'u').replace('ü', 'u').replace('ű', 'u');
    }
}
