package RajzKezeles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Falnézet: alaprajz fal-szakasz kivágása + lerakott elemek + élő kurzor / ikon előnézet.
 */
public final class FalNezetAlaprajzMinimap extends JPanel {

    private static final Map<String, BufferedImage> IKON_CACHE = new ConcurrentHashMap<>();
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 155;
    private static final int MARGIN = 8;
    private static final int CIMKE_SAV = 16;

    private BufferedImage alaprajzKep;
    private FalNezetKontext kontext;
    private java.util.List<FalSzinkronJelolo> jelolok = java.util.List.of();
    private Point kurzorLogikai;
    private Point elohnezetiLogikai;
    private String elohnezetiIkonRef;
    private String ikonAlapMappa = "";
    private double oszto = 1.0;
    private int cropRx;
    private int cropRy;
    private int cropRw = 1;
    private int cropRh = 1;
    private double viewScale = 1.0;
    private int viewDrawX;
    private int viewDrawY;
    private int viewDrawW;
    private int viewDrawH;

    public FalNezetAlaprajzMinimap() {
        setPreferredSize(new Dimension(PANEL_W, PANEL_H));
        setMinimumSize(new Dimension(PANEL_W, PANEL_H));
        setOpaque(true);
        setBackground(new Color(252, 252, 255));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(90, 100, 120), 2),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));
        setToolTipText("Felülnézet – ehhez a falhoz tartozó alaprajz-részlet");
    }

    public void beallit(BufferedImage alaprajz, FalNezetKontext ctx, double alaprajzOszto,
            String ikonMappa, java.util.List<FalSzinkronJelolo> falJelolok) {
        this.alaprajzKep = alaprajz;
        this.kontext = ctx;
        this.oszto = alaprajzOszto > 0 ? alaprajzOszto : 1.0;
        this.ikonAlapMappa = ikonMappa != null ? ikonMappa : "";
        this.jelolok = falJelolok != null ? falJelolok : java.util.List.of();
        szamitKivagas();
        repaint();
    }

    public void frissitKurzorKepbol(int screenX, int screenY, TervRajz falRajz) {
        elohnezetiLogikai = null;
        elohnezetiIkonRef = null;
        if (!falRajz.falNezetMod || kontext == null) {
            kurzorLogikai = null;
            repaint();
            return;
        }
        falRajz.frissitFalNezetLayout();
        double cx = FalNezetKoordinata.screenToLogX(screenX, falRajz.falBelsőBal, falRajz.Oszto);
        kurzorLogikai = RajzElemKapcsolatService.falNezetToAlaprajzPont(kontext, cx, falRajz);
        repaint();
    }

    /** Ikon lerakás előnézet (folyamatos==3) – középpont a falnézet kurzor alatt. */
    public void frissitElohnezetiIkon(int screenX, int screenY, int iconWLog, int iconHLog, String ikonRef,
            TervRajz falRajz) {
        elohnezetiIkonRef = ikonRef;
        if (!falRajz.falNezetMod || kontext == null) {
            elohnezetiLogikai = null;
            repaint();
            return;
        }
        falRajz.frissitFalNezetLayout();
        double cx = FalNezetKoordinata.screenToLogX(screenX, falRajz.falBelsőBal, falRajz.Oszto);
        elohnezetiLogikai = RajzElemKapcsolatService.falNezetToAlaprajzPont(kontext, cx, falRajz);
        kurzorLogikai = elohnezetiLogikai;
        repaint();
    }

    public void torolElohnezeti() {
        elohnezetiLogikai = null;
        elohnezetiIkonRef = null;
        repaint();
    }

    private void szamitKivagas() {
        if (kontext == null) {
            return;
        }
        int sx1 = (int) Math.round(kontext.falWallLogX1() * oszto);
        int sy1 = (int) Math.round(kontext.falWallLogY1() * oszto);
        int sx2 = (int) Math.round(kontext.falWallLogX2() * oszto);
        int sy2 = (int) Math.round(kontext.falWallLogY2() * oszto);
        cropRx = Math.min(sx1, sx2);
        cropRy = Math.min(sy1, sy2);
        int pad = 50;
        cropRx = Math.max(0, cropRx - pad);
        cropRy = Math.max(0, cropRy - pad);
        cropRw = Math.max(60, Math.abs(sx1 - sx2) + pad * 2);
        cropRh = Math.max(60, Math.abs(sy1 - sy2) + pad * 2);
        if (alaprajzKep != null) {
            cropRw = Math.min(cropRw, alaprajzKep.getWidth() - cropRx);
            cropRh = Math.min(cropRh, alaprajzKep.getHeight() - cropRy);
        }
        cropRw = Math.max(1, cropRw);
        cropRh = Math.max(1, cropRh);
        frissitNezetLayout();
    }

    /** Kivágás → panel belső téglalap (arányos skála, mint az alaprajz Oszto-val). */
    private void frissitNezetLayout() {
        int innerW = Math.max(20, getWidth() - 2 * MARGIN);
        int innerH = Math.max(20, getHeight() - 2 * MARGIN - CIMKE_SAV);
        viewScale = Math.min((double) innerW / cropRw, (double) innerH / cropRh);
        viewDrawW = Math.max(1, (int) Math.round(cropRw * viewScale));
        viewDrawH = Math.max(1, (int) Math.round(cropRh * viewScale));
        viewDrawX = MARGIN + (innerW - viewDrawW) / 2;
        viewDrawY = MARGIN + CIMKE_SAV + (innerH - viewDrawH) / 2;
    }

    private int mapX(int screenX) {
        return viewDrawX + (int) Math.round((screenX - cropRx) * viewScale);
    }

    private int mapY(int screenY) {
        return viewDrawY + (int) Math.round((screenY - cropRy) * viewScale);
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        super.setBounds(x, y, width, height);
        frissitNezetLayout();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        frissitNezetLayout();
        g2.setColor(new Color(70, 80, 95));
        g2.setFont(g2.getFont().deriveFont(java.awt.Font.BOLD, 10f));
        g2.drawString("Felülnézet – fal szakasz", MARGIN, 14);
        if (kontext == null || viewDrawW < 4 || viewDrawH < 4) {
            g2.dispose();
            return;
        }
        if (alaprajzKep != null && cropRw > 0 && cropRh > 0) {
            int imgW = alaprajzKep.getWidth();
            int imgH = alaprajzKep.getHeight();
            int rx = Math.min(cropRx, imgW - 1);
            int ry = Math.min(cropRy, imgH - 1);
            int rw = Math.min(cropRw, imgW - rx);
            int rh = Math.min(cropRh, imgH - ry);
            if (rw > 0 && rh > 0) {
                BufferedImage crop = alaprajzKep.getSubimage(rx, ry, rw, rh);
                g2.drawImage(crop, viewDrawX, viewDrawY, viewDrawW, viewDrawH, null);
            }
        } else {
            g2.setColor(new Color(235, 238, 242));
            g2.fillRect(viewDrawX, viewDrawY, viewDrawW, viewDrawH);
        }
        int sx1 = (int) Math.round(kontext.falWallLogX1() * oszto);
        int sy1 = (int) Math.round(kontext.falWallLogY1() * oszto);
        int sx2 = (int) Math.round(kontext.falWallLogX2() * oszto);
        int sy2 = (int) Math.round(kontext.falWallLogY2() * oszto);
        g2.setStroke(new BasicStroke(2.5f));
        g2.setColor(new Color(41, 128, 185));
        g2.drawLine(mapX(sx1), mapY(sy1), mapX(sx2), mapY(sy2));
        for (FalSzinkronJelolo j : jelolok) {
            if (!j.megjelenit || j.falElemId != kontext.falElemId()) {
                continue;
            }
            int jx = mapX(j.screenX);
            int jy = mapY(j.screenY);
            if (j.falNezetTipus == 4 && j.iconRef != null && !j.iconRef.isBlank()) {
                rajzolMiniIkon(g2, jx, jy, j.iconRef, 18);
            } else {
                g2.setColor(new Color(230, 126, 34));
                g2.fillOval(jx - 4, jy - 4, 8, 8);
            }
        }
        if (elohnezetiLogikai != null && elohnezetiIkonRef != null && !elohnezetiIkonRef.isBlank()) {
            rajzolMiniIkon(g2, mapX(elohnezetiLogikai.x), mapY(elohnezetiLogikai.y), elohnezetiIkonRef, 22);
            g2.setColor(new Color(41, 128, 185, 120));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                    new float[] {4f, 3f}, 0f));
            int px = mapX(elohnezetiLogikai.x);
            int py = mapY(elohnezetiLogikai.y);
            g2.drawOval(px - 14, py - 14, 28, 28);
        }
        if (kurzorLogikai != null) {
            int kx = mapX(kurzorLogikai.x);
            int ky = mapY(kurzorLogikai.y);
            g2.setColor(new Color(231, 76, 60));
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(kx - 8, ky, kx + 8, ky);
            g2.drawLine(kx, ky - 8, kx, ky + 8);
            g2.fillOval(kx - 3, ky - 3, 6, 6);
        }
        g2.dispose();
    }

    private void rajzolMiniIkon(Graphics2D g2, int cx, int cy, String ikonRef, int meret) {
        BufferedImage img = betoltIkon(ikonRef);
        if (img != null) {
            g2.drawImage(img, cx - meret / 2, cy - meret / 2, meret, meret, null);
        } else {
            g2.setColor(new Color(230, 126, 34, 200));
            g2.fillOval(cx - meret / 2, cy - meret / 2, meret, meret);
        }
    }

    private BufferedImage betoltIkon(String ikonRef) {
        if (ikonRef == null || ikonRef.isBlank()) {
            return null;
        }
        String path = ikonRef;
        if (!path.contains("\\") && !path.contains("/") && !ikonAlapMappa.isBlank()) {
            path = ikonAlapMappa + (ikonAlapMappa.endsWith("\\") || ikonAlapMappa.endsWith("/") ? "" : "\\")
                    + ikonRef + ".png";
        }
        String cacheKey = ikonAlapMappa + "|" + ikonRef + "|" + path;
        BufferedImage cached = IKON_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            java.io.File f = new java.io.File(path);
            if (f.isFile()) {
                BufferedImage img = javax.imageio.ImageIO.read(f);
                if (img != null) {
                    IKON_CACHE.put(cacheKey, img);
                }
                return img;
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
