package RajzKezeles;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Sorolt csoport előnézete: a csoport tagjai nagy ikonokkal, falnézet lerakási sorrendben.
 */
public final class SoroltFalNezetMinimap extends JPanel {

    private static final Map<String, BufferedImage> IKON_CACHE = new ConcurrentHashMap<>();
    private static final int MARGIN = 12;
    private static final int CIMKE_SAV = 40;
    private static final int GAP = 8;
    private static final int MAX_SZELESSEG = 340;
    private static final int MAX_SZELESSEG_BOVITETT = 520;
    private static final int ALAP_IKON_MERET = 56;
    private static final int MIN_IKON_MERET = 22;

    private SoroltCsoportRajzInfo info;
    private BufferedImage generaltKep;
    private String ikonAlapMappa = "";

    public SoroltFalNezetMinimap() {
        setOpaque(true);
        setBackground(new Color(252, 252, 255));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(142, 68, 173), 2),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));
    }

    public void beallit(SoroltCsoportRajzInfo csoportInfo, List<RajzElem> csoportIkonok, String ikonMappa) {
        this.info = csoportInfo;
        this.ikonAlapMappa = ikonMappa != null ? ikonMappa : "";
        this.generaltKep = generalIkonSorKep(csoportInfo, csoportIkonok);
        if (generaltKep != null) {
            Dimension meret = new Dimension(generaltKep.getWidth(), generaltKep.getHeight());
            setPreferredSize(meret);
            setMinimumSize(meret);
            setMaximumSize(meret);
            setSize(meret);
        }
        repaint();
    }

    public void torol() {
        info = null;
        generaltKep = null;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (generaltKep != null) {
            g.drawImage(generaltKep, 0, 0, null);
        }
    }

    private BufferedImage generalIkonSorKep(SoroltCsoportRajzInfo csoportInfo, List<RajzElem> ikonok) {
        if (csoportInfo == null || ikonok == null || ikonok.isEmpty()) {
            return null;
        }
        int n = ikonok.size();
        int iconSize = ALAP_IKON_MERET;
        int tartalomSzelesseg = n * iconSize + Math.max(0, n - 1) * GAP;
        int maxTartalom = MAX_SZELESSEG - MARGIN * 2;
        if (tartalomSzelesseg > maxTartalom) {
            iconSize = (maxTartalom - Math.max(0, n - 1) * GAP) / n;
            iconSize = Math.max(MIN_IKON_MERET, iconSize);
            tartalomSzelesseg = n * iconSize + Math.max(0, n - 1) * GAP;
        }
        int panelW = MARGIN * 2 + tartalomSzelesseg;
        if (panelW > MAX_SZELESSEG) {
            panelW = Math.min(MAX_SZELESSEG_BOVITETT, panelW);
            tartalomSzelesseg = panelW - MARGIN * 2;
            iconSize = (tartalomSzelesseg - Math.max(0, n - 1) * GAP) / n;
            iconSize = Math.max(MIN_IKON_MERET, iconSize);
            tartalomSzelesseg = n * iconSize + Math.max(0, n - 1) * GAP;
            panelW = MARGIN * 2 + tartalomSzelesseg;
        }
        int panelH = CIMKE_SAV + MARGIN + iconSize + MARGIN + 4;

        BufferedImage kep = new BufferedImage(panelW, panelH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = kep.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setColor(new Color(252, 252, 255));
        g2.fillRect(0, 0, panelW, panelH);

        g2.setColor(new Color(70, 80, 95));
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 10f));
        g2.drawString("Sorolt szerelvények", MARGIN, 14);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 9f));
        g2.drawString(csoportInfo.teljesCimke(), MARGIN, 28);
        g2.drawString(csoportInfo.jelzoSzoveg() + " · lerakási sorrend", MARGIN, 40);

        int y = CIMKE_SAV + MARGIN;
        int x = MARGIN + (panelW - 2 * MARGIN - tartalomSzelesseg) / 2;
        for (RajzElem ikon : ikonok) {
            if (ikon == null) {
                continue;
            }
            rajzolNagyIkon(g2, x, y, iconSize, ikon.Tipus_nev);
            x += iconSize + GAP;
        }
        g2.dispose();
        return kep;
    }

    private void rajzolNagyIkon(Graphics2D g2, int x, int y, int meret, String ikonRef) {
        BufferedImage img = betoltIkon(ikonRef);
        int r = meret / 2;
        int cx = x + r;
        int cy = y + r;
        g2.setColor(new Color(255, 255, 255));
        g2.fillRoundRect(x - 2, y - 2, meret + 4, meret + 4, 10, 10);
        if (img != null) {
            g2.drawImage(img, x, y, meret, meret, null);
        } else {
            g2.setColor(new Color(142, 68, 173));
            g2.fillRoundRect(x, y, meret, meret, 8, 8);
        }
        g2.setColor(new Color(142, 68, 173));
        g2.drawRoundRect(x, y, meret, meret, 8, 8);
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
        String cacheKey = ikonAlapMappa + "|" + ikonRef;
        BufferedImage cached = IKON_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            File f = new File(path);
            if (f.isFile()) {
                BufferedImage img = ImageIO.read(f);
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
