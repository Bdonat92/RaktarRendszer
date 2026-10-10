package RajzKezeles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/**
 * Keskeny rajz-eszköztár ikonjai (Photoshop-szerű egyszerű piktogramok).
 */
public final class RajzBalSavIkonFactory {

    public static final int MERET = 22;

    private RajzBalSavIkonFactory() {
    }

    private static BufferedImage ures() {
        return new BufferedImage(MERET, MERET, BufferedImage.TYPE_INT_ARGB);
    }

    private static ImageIcon skalazErforras(String classpathUtvonal) {
        java.net.URL u = RajzBalSavIkonFactory.class.getResource(classpathUtvonal);
        if (u == null) {
            return null;
        }
        ImageIcon nyers = new ImageIcon(u);
        if (nyers.getIconWidth() <= 0) {
            return null;
        }
        Image img = nyers.getImage().getScaledInstance(MERET, MERET, Image.SCALE_SMOOTH);
        return new ImageIcon(img);
    }

    /** Visszavonás (Ctrl+Z) — balra ívelt nyíl */
    public static ImageIcon visszavonIk() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(210, 210, 210));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(6, 6, 12, 12, 55, 235);
        int[] ax = {5, 10, 10};
        int[] ay = {11, 6, 16};
        g.fillPolygon(ax, ay, 3);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Méretarány / vonalzó két ponttal */
    public static ImageIcon meretarany() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(210, 210, 210));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(3, 17, 18, 5);
        g.fill(new Ellipse2D.Double(1.5, 14.5, 5, 5));
        g.fill(new Ellipse2D.Double(14.5, 2.5, 5, 5));
        g.dispose();
        return new ImageIcon(img);
    }

    /** Kuka – ha van erőforrás, azt skálázza */
    public static ImageIcon torles() {
        ImageIcon i = skalazErforras("/Kepek/kuka.png");
        return i != null ? i : meretarany();
    }

    /** Varázspálca / gyors törlés egy kattintással */
    public static ImageIcon varazsPalca() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(200, 180, 255));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(4, 16, 16, 4);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(new Color(255, 220, 120));
        g.fillOval(14, 2, 6, 6);
        g.setColor(new Color(180, 220, 255));
        g.fillOval(5, 14, 4, 4);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Nagyítás csúszka jelző */
    public static ImageIcon nagyitasCsuszka() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(190, 190, 190));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(4, 4, 12, 12);
        g.drawLine(14, 14, 18, 18);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Képhez igazítás */
    public static ImageIcon kephezIgazit() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(200, 200, 200));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRect(4, 5, 14, 11);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(6, 9, 16, 12);
        g.dispose();
        return new ImageIcon(img);
    }

    /** 1:1 nézet */
    public static ImageIcon egyAzEgyben() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(215, 215, 215));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.drawString("1:1", 3, 15);
        g.dispose();
        return new ImageIcon(img);
    }

    /** PDF export */
    public static ImageIcon pdfExport() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(236, 240, 241));
        g.fillRoundRect(4, 2, 14, 18, 3, 3);
        g.setColor(new Color(192, 57, 43));
        g.fillRect(3, 10, 16, 8);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 6));
        g.drawString("PDF", 5, 16);
        g.setColor(new Color(127, 140, 141));
        g.drawRoundRect(4, 2, 14, 18, 3, 3);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Kijelölés / nyíl */
    public static ImageIcon kijeloles() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(220, 220, 220));
        int[] x = {4, 4, 9, 7, 14, 11, 18};
        int[] y = {4, 14, 14, 11, 18, 11, 11};
        g.fillPolygon(x, y, 7);
        g.setColor(new Color(40, 40, 40));
        g.setStroke(new BasicStroke(0.8f));
        g.drawPolygon(x, y, 7);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon hosszMer() {
        ImageIcon i = skalazErforras("/Kepek/szelesseg.png");
        return i != null ? i : vonal();
    }

    public static ImageIcon feluletMer() {
        ImageIcon i = skalazErforras("/Kepek/Menu/layout.png");
        return i != null ? i : teglalap();
    }

    public static ImageIcon egyenes() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(100, 180, 255));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(3, 17, 18, 4);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Fal tükrözés */
    public static ImageIcon tukrozFal() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(155, 89, 182));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(4, 12, 18, 12);
        g.drawArc(6, 5, 12, 12, 0, 180);
        g.drawArc(6, 11, 12, 12, 180, 180);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Falvonal elrejtése */
    public static ImageIcon falVonalElrejt() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(149, 165, 166));
        float[] dash = {3f, 3f};
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        g.drawLine(3, 11, 18, 11);
        g.setColor(new Color(230, 126, 34));
        g.fillOval(14, 8, 6, 6);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Építész méretvonal – szakasz + középső méretszöveg. */
    public static ImageIcon meretvonal() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(44, 62, 80));
        g.setStroke(new BasicStroke(1.4f));
        g.drawLine(3, 18, 3, 8);
        g.drawLine(19, 18, 19, 8);
        g.drawLine(3, 8, 8, 8);
        g.drawLine(14, 8, 19, 8);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 7));
        g.drawString("cm", 7, 11);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Segédvonal – szaggatott vonal (alaprajz). */
    public static ImageIcon segedvonal() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(149, 165, 166));
        float[] dash = {4f, 3f};
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        g.drawLine(2, 18, 19, 5);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Kapcsolat-vonal – szaggatott görbe (kapcsoló ↔ lámpa). */
    public static ImageIcon kapcsolatVonal() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(155, 89, 182));
        float[] dash = {4f, 3f};
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        java.awt.geom.QuadCurve2D.Float qc = new java.awt.geom.QuadCurve2D.Float(3f, 17f, 11f, -2f, 19f, 6f);
        g.draw(qc);
        g.setColor(new Color(241, 196, 15));
        g.fillOval(1, 15, 5, 5);
        g.setColor(new Color(46, 204, 113));
        g.fillOval(16, 3, 5, 5);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon helyisegTeglalap() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(41, 128, 185));
        g.setStroke(new BasicStroke(2f));
        g.drawRect(3, 4, 14, 12);
        g.setColor(new Color(52, 152, 219));
        g.drawLine(10, 16, 18, 16);
        g.drawLine(18, 16, 18, 9);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon helyisegPlus() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(41, 128, 185));
        g.setStroke(new BasicStroke(2f));
        g.drawRect(2, 5, 11, 10);
        g.setColor(new Color(39, 174, 96));
        g.setStroke(new BasicStroke(2.2f));
        g.drawLine(16, 8, 16, 16);
        g.drawLine(12, 12, 20, 12);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon nyomvonalTerv() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(230, 126, 34));
        float[] dash = {3f, 2f};
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        g.drawLine(3, 16, 10, 8);
        g.drawLine(10, 8, 19, 12);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(new Color(39, 174, 96));
        g.drawOval(8, 5, 6, 6);
        g.setColor(new Color(52, 152, 219));
        g.fillOval(1, 14, 5, 5);
        g.fillOval(16, 10, 5, 5);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Egyenes + magasság jelölés */
    public static ImageIcon egyenesMagassaggal() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(100, 200, 140));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(3, 16, 16, 5);
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(255, 200, 120));
        g.drawLine(17, 5, 17, 17);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon infoJel() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(52, 152, 219));
        g.fillOval(4, 4, 14, 14);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.drawString("i", 9, 16);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon figyelmeztetesJel() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(243, 156, 18));
        g.fillOval(4, 4, 14, 14);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        g.drawString("!", 9, 17);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Rács megjelenítés – ikon checkboxhoz */
    public static ImageIcon racs(boolean kivalasztva) {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color vonal = kivalasztva ? new Color(120, 200, 255) : new Color(150, 150, 150);
        g.setColor(vonal);
        g.setStroke(new BasicStroke(1.2f));
        for (int i = 5; i <= 17; i += 4) {
            g.drawLine(i, 5, i, 17);
            g.drawLine(5, i, 17, i);
        }
        g.dispose();
        return new ImageIcon(img);
    }

    private static ImageIcon vonal() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setColor(Color.LIGHT_GRAY);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(3, 17, 18, 4);
        g.dispose();
        return new ImageIcon(img);
    }

    private static ImageIcon teglalap() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setColor(Color.LIGHT_GRAY);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(4, 6, 14, 10);
        g.dispose();
        return new ImageIcon(img);
    }

    /** Háttér: képfájl választása */
    public static ImageIcon hatterAlapKep() {
        BufferedImage img = ures();
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(120, 170, 210));
        g.fillRoundRect(3, 8, 16, 11, 3, 3);
        g.setColor(new Color(200, 225, 250));
        g.fillOval(6, 5, 10, 7);
        g.dispose();
        return new ImageIcon(img);
    }

    public static ImageIcon hatterVonalIk() {
        return vonal();
    }

    public static ImageIcon hatterTeglIk() {
        return teglalap();
    }

    public static ImageIcon hatterKorIk() {
        BufferedImage im = ures();
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(190, 190, 190));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(4, 4, 14, 14);
        g.dispose();
        return new ImageIcon(im);
    }

    public static ImageIcon hatterSzovegIk() {
        BufferedImage im = ures();
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(210, 210, 210));
        g.setFont(g.getFont().deriveFont(Font.BOLD, 14f));
        g.drawString("T", 7, 17);
        g.dispose();
        return new ImageIcon(im);
    }

    public static ImageIcon hatterTorlesIk() {
        BufferedImage im = ures();
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(230, 120, 120));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(5, 5, 17, 17);
        g.drawLine(17, 5, 5, 17);
        g.dispose();
        return new ImageIcon(im);
    }

    /** Háttérkép pixel ecset */
    public static ImageIcon hatterEcsetIk() {
        BufferedImage im = ures();
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(210, 175, 130));
        g.fillRoundRect(12, 4, 7, 14, 2, 2);
        g.setColor(new Color(90, 140, 200));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(5, 17, 11, 10);
        g.setColor(new Color(70, 110, 170));
        g.fillOval(3, 15, 5, 5);
        g.dispose();
        return new ImageIcon(im);
    }

    /** Háttérkép radír (átlátszóság / pixel törlés) */
    public static ImageIcon hatterRadirIk() {
        BufferedImage im = ures();
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(255, 190, 210));
        g.fillRoundRect(6, 6, 12, 12, 3, 3);
        g.setColor(new Color(200, 120, 150));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(6, 6, 12, 12, 3, 3);
        g.setColor(new Color(180, 90, 110));
        g.drawLine(9, 15, 18, 6);
        g.dispose();
        return new ImageIcon(im);
    }

    /** Háttér vektor elem mozgatása */
    public static ImageIcon hatterMozgatIk() {
        BufferedImage im = ures();
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(200, 200, 200));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(11, 4, 11, 18);
        g.drawLine(4, 11, 18, 11);
        g.drawLine(11, 4, 8, 7);
        g.drawLine(11, 4, 14, 7);
        g.drawLine(11, 18, 8, 15);
        g.drawLine(11, 18, 14, 15);
        g.drawLine(4, 11, 7, 8);
        g.drawLine(4, 11, 7, 14);
        g.drawLine(18, 11, 15, 8);
        g.drawLine(18, 11, 15, 14);
        g.dispose();
        return new ImageIcon(im);
    }
}
