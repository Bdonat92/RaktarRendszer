package FoSzal;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import javax.swing.ImageIcon;
import javax.swing.JPanel;

/**
 * Rajzolt háttér: halvány mintakép, vízjel grafika és Borota KFT felirat ({@code borota_logo.png} opcionális).
 */
public final class Hatterkep extends JPanel {

    static final float BACKGROUND_IMAGE_ALPHA = 0.22f;
    static final float WATERMARK_ALPHA = 0.22f;
    static final float TEXT_ALPHA = 0.18f;
    static final float LOGO_ALPHA = 0.30f;

    private final Image backgroundImage;
    private final Image companyLogo;

    public Hatterkep() {
        java.net.URL bgUrl = Hatterkep.class.getResource("/Kepek/hatter2.png");
        this.backgroundImage = bgUrl != null ? new ImageIcon(bgUrl).getImage() : null;
        java.net.URL logoUrl = Hatterkep.class.getResource("/Kepek/borota_logo.png");
        this.companyLogo = logoUrl != null ? new ImageIcon(logoUrl).getImage() : null;
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth();
        int h = getHeight();

        GradientPaint gp = new GradientPaint(0, 0, new Color(242, 246, 251), 0, h, new Color(229, 236, 245));
        g2.setPaint(gp);
        g2.fillRect(0, 0, w, h);

        if (backgroundImage != null) {
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.BACKGROUND_IMAGE_ALPHA));
            g2.drawImage(backgroundImage, 0, 0, w, h, this);
        }

        int cx = w / 2;
        int topY = Math.max(70, h / 8);
        int leftX = cx - Math.max(180, w / 5);
        int rightX = cx + Math.max(180, w / 5);
        int baseY = topY + Math.max(90, h / 10);

        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.WATERMARK_ALPHA));
        g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(166, 39, 39));
        g2.drawLine(leftX, baseY, cx, topY);
        g2.drawLine(cx, topY, rightX, baseY);

        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(138, 102, 70));
        g2.drawLine(leftX + 30, baseY - 10, cx, topY + 20);
        g2.drawLine(cx, topY + 20, rightX - 30, baseY - 10);

        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.TEXT_ALPHA));
        g2.setColor(new Color(62, 73, 86));
        int titleSize = Math.max(36, Math.min(84, w / 16));
        int subSize = Math.max(16, Math.min(26, w / 55));
        g2.setFont(new Font("Segoe UI", Font.BOLD, titleSize));
        String title = "Borota KFT";
        int tw = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, (w - tw) / 2, baseY + Math.max(110, h / 8));

        g2.setFont(new Font("Segoe UI", Font.PLAIN, subSize));
        String subtitle = "Építőipari Vállalkozói Adatbázis";
        int sw = g2.getFontMetrics().stringWidth(subtitle);
        g2.drawString(subtitle, (w - sw) / 2, baseY + Math.max(145, h / 7));

        if (companyLogo != null) {
            int logoW = Math.max(130, Math.min(240, w / 6));
            int logoH = (int) Math.round(logoW * 0.78);
            int lx = w - logoW - 26;
            int ly = 20;
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.LOGO_ALPHA));
            g2.drawImage(companyLogo, lx, ly, logoW, logoH, this);
        }

        g2.dispose();
    }
}

/**
 * A FlexDock {@code Viewport} szülője: {@link BorderLayout} + {@code setOpaque(false)}, így a dokkoló
 * megtartja a méretét (ellentétben a kézi bounds-olással {@link JLayeredPane}-en).
 */
final class BackgroundPanel extends JPanel {
    private final Image backgroundImage;
    private final Image companyLogo;

    BackgroundPanel() {
        java.net.URL bgUrl = BackgroundPanel.class.getResource("/Kepek/hatter2.png");
        this.backgroundImage = bgUrl != null ? new ImageIcon(bgUrl).getImage() : null;
        java.net.URL logoUrl = BackgroundPanel.class.getResource("/Kepek/borota_logo.png");
        this.companyLogo = logoUrl != null ? new ImageIcon(logoUrl).getImage() : null;
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth();
        int h = getHeight();

        GradientPaint gp = new GradientPaint(0, 0, new Color(242, 246, 251), 0, h, new Color(229, 236, 245));
        g2.setPaint(gp);
        g2.fillRect(0, 0, w, h);

        if (backgroundImage != null) {
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.BACKGROUND_IMAGE_ALPHA));
            g2.drawImage(backgroundImage, 0, 0, w, h, this);
        }

        int cx = w / 2;
        int topY = Math.max(70, h / 8);
        int leftX = cx - Math.max(180, w / 5);
        int rightX = cx + Math.max(180, w / 5);
        int baseY = topY + Math.max(90, h / 10);

        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.WATERMARK_ALPHA));
        g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(166, 39, 39));
        g2.drawLine(leftX, baseY, cx, topY);
        g2.drawLine(cx, topY, rightX, baseY);

        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(138, 102, 70));
        g2.drawLine(leftX + 30, baseY - 10, cx, topY + 20);
        g2.drawLine(cx, topY + 20, rightX - 30, baseY - 10);

        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.TEXT_ALPHA));
        g2.setColor(new Color(62, 73, 86));
        int titleSize = Math.max(36, Math.min(84, w / 16));
        int subSize = Math.max(16, Math.min(26, w / 55));
        g2.setFont(new Font("Segoe UI", Font.BOLD, titleSize));
        String title = "Borota KFT";
        int tw = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, (w - tw) / 2, baseY + Math.max(110, h / 8));

        g2.setFont(new Font("Segoe UI", Font.PLAIN, subSize));
        String subtitle = "Építőipari Vállalkozói Adatbázis";
        int sw = g2.getFontMetrics().stringWidth(subtitle);
        g2.drawString(subtitle, (w - sw) / 2, baseY + Math.max(145, h / 7));

        if (companyLogo != null) {
            int logoW = Math.max(130, Math.min(240, w / 6));
            int logoH = (int) Math.round(logoW * 0.78);
            int lx = w - logoW - 26;
            int ly = 20;
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Hatterkep.LOGO_ALPHA));
            g2.drawImage(companyLogo, lx, ly, logoW, logoH, this);
        }

        g2.dispose();
    }
}
