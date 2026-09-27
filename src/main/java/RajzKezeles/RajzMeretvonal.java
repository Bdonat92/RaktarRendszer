package RajzKezeles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;

/**
 * Építész méretvonal (tipus 30, ertek=meretvonal:x1,y1,x2,y2) – a mért szakasz
 * végpontjai az ertekben, a kirajzolt méretvonal koordinátái a rajzelem végpontjai.
 */
public final class RajzMeretvonal {

    public static final String ERTEK_PREFIX = "meretvonal:";
    public static final int TIPUS = RajzSegedvonal.TIPUS;
    public static final Color SZIN = new Color(44, 62, 80);

    private RajzMeretvonal() {
    }

    public static boolean isMeretvonal(RajzElem e) {
        if (e == null || e.Tipus != TIPUS) {
            return false;
        }
        String v = e.Tipus_nev;
        return v != null && v.trim().toLowerCase().startsWith(ERTEK_PREFIX);
    }

    public static String formatErtek(int forrasX1, int forrasY1, int forrasX2, int forrasY2) {
        return ERTEK_PREFIX + forrasX1 + "," + forrasY1 + "," + forrasX2 + "," + forrasY2;
    }

    public static String formatFelirat(double cm) {
        return Math.round(cm) + " cm";
    }

    /** Forrásszakasz logikai pontjai, vagy null. */
    public static int[] parseForrasPontok(String ertek) {
        if (ertek == null) {
            return null;
        }
        String v = ertek.trim();
        if (v.length() < ERTEK_PREFIX.length()
                || !v.regionMatches(true, 0, ERTEK_PREFIX, 0, ERTEK_PREFIX.length())) {
            return null;
        }
        String body = v.substring(ERTEK_PREFIX.length()).trim();
        String[] p = body.split(",");
        if (p.length < 4) {
            return null;
        }
        try {
            return new int[] {
                    Integer.parseInt(p[0].trim()),
                    Integer.parseInt(p[1].trim()),
                    Integer.parseInt(p[2].trim()),
                    Integer.parseInt(p[3].trim())
            };
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * A mért szakaszt a kurzor merőleges távolságával eltolja (építész méretvonal).
     * @return [dx1, dy1, dx2, dy2]
     */
    public static int[] eltolvaSzakasz(int x1, int y1, int x2, int y2, int mx, int my) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            return new int[] {x1, y1, x2, y2};
        }
        double nx = -dy / len;
        double ny = dx / len;
        double off = (mx - x1) * nx + (my - y1) * ny;
        return new int[] {
                (int) Math.round(x1 + nx * off),
                (int) Math.round(y1 + ny * off),
                (int) Math.round(x2 + nx * off),
                (int) Math.round(y2 + ny * off)
        };
    }

    public static void rajzol(Graphics2D g2d, int sx1, int sy1, int sx2, int sy2,
            int dx1, int dy1, int dx2, int dy2, String felirat) {
        Stroke regiStroke = g2d.getStroke();
        Font regiFont = g2d.getFont();
        AffineTransform regiAt = g2d.getTransform();
        Color regiSzin = g2d.getColor();

        g2d.setColor(SZIN);
        g2d.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2d.setFont(regiFont.deriveFont(Font.PLAIN, 11f));

        double ex = dx1 - sx1;
        double ey = dy1 - sy1;
        double elen = Math.hypot(ex, ey);
        double ux = elen > 1e-6 ? ex / elen : 0;
        double uy = elen > 1e-6 ? ey / elen : 0;
        int tulnyulas = 7;
        g2d.drawLine(sx1, sy1, (int) Math.round(dx1 + ux * tulnyulas), (int) Math.round(dy1 + uy * tulnyulas));
        g2d.drawLine(sx2, sy2, (int) Math.round(dx2 + ux * tulnyulas), (int) Math.round(dy2 + uy * tulnyulas));

        rajzolVegjel(g2d, dx1, dy1, dx2, dy2);
        rajzolVegjel(g2d, dx2, dy2, dx1, dy1);

        String szoveg = felirat == null ? "" : felirat.trim();
        FontMetrics fm = g2d.getFontMetrics();
        int tw = fm.stringWidth(szoveg);
        double vx = dx2 - dx1;
        double vy = dy2 - dy1;
        double vlen = Math.hypot(vx, vy);
        double mx = (dx1 + dx2) / 2.0;
        double my = (dy1 + dy2) / 2.0;
        if (vlen > 1 && tw > 0 && vlen > tw + 16) {
            double vxn = vx / vlen;
            double vyn = vy / vlen;
            double gap = tw / 2.0 + 5;
            g2d.drawLine(dx1, dy1, (int) Math.round(mx - vxn * gap), (int) Math.round(my - vyn * gap));
            g2d.drawLine((int) Math.round(mx + vxn * gap), (int) Math.round(my + vyn * gap), dx2, dy2);
        } else {
            g2d.drawLine(dx1, dy1, dx2, dy2);
        }

        if (!szoveg.isEmpty()) {
            double szog = vlen > 1e-6 ? Math.atan2(vy, vx) : 0;
            if (szog > Math.PI / 2) {
                szog -= Math.PI;
            } else if (szog < -Math.PI / 2) {
                szog += Math.PI;
            }
            int baseline = fm.getAscent() / 2;
            g2d.translate(mx, my);
            g2d.rotate(szog);
            g2d.setColor(new Color(255, 255, 255, 230));
            g2d.fillRoundRect(-tw / 2 - 3, baseline - fm.getAscent() - 2, tw + 6, fm.getHeight() + 3, 5, 5);
            g2d.setColor(SZIN);
            g2d.drawString(szoveg, -tw / 2, baseline);
        }

        g2d.setTransform(regiAt);
        g2d.setStroke(regiStroke);
        g2d.setFont(regiFont);
        g2d.setColor(regiSzin);
    }

    private static void rajzolVegjel(Graphics2D g2d, int x, int y, int masikX, int masikY) {
        double dx = masikX - x;
        double dy = masikY - y;
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            return;
        }
        double ux = dx / len;
        double uy = dy / len;
        int m = 7;
        int ax = (int) Math.round(x + (-ux + uy) * m);
        int ay = (int) Math.round(y + (-uy - ux) * m);
        int bx = (int) Math.round(x + (-ux - uy) * m);
        int by = (int) Math.round(y + (-uy + ux) * m);
        g2d.drawLine(ax, ay, bx, by);
    }
}
