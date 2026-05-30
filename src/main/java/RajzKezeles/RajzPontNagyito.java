package RajzKezeles;

import java.awt.AWTException;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.function.IntSupplier;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Pontválasztás közben: ha az egér ~1,6 másodpercig nem mozog a rajzon,
 * megjelenik egy nagyító. Megjelenés után a kurzor egy kis körben mozoghat:
 * a nagyító látható marad és a kép követi; a körből kilépve eltűnik.
 */
public final class RajzPontNagyito {

    /** Késleltetés mozdulatlan egér után (ms). */
    private static final int KESLELTETES_MS = 1600;
    /** A nagyító megjelenésekor rögzített kurzorpozíciótól ennyi px (képernyő) távolságig marad felül. */
    private static final int MOZGAS_TOLERANCIA_PX = 10;
    private static final long MOZGAS_TOLERANCIA_NEYZET = (long) MOZGAS_TOLERANCIA_PX * MOZGAS_TOLERANCIA_PX;

    /** A képernyőről levágott nézet oldala (px). */
    private static final int FORRAS_MERET = 72;
    /** A nagyító ablakban megjelenő méret (px). */
    private static final int NAGYITAS_MERET = 220;

    private final JWindow ablak;
    private final JLabel kep;
    private final Timer idozito;
    private Robot robot;
    private IntSupplier allapotForras;
    private java.awt.Component rajzCimke;
    private int utolsoLabelX;
    private int utolsoLabelY;
    /** Nagyító megjelenésekor a kurzor képernyőkoordinátái (a tolerancia kör középpontja). */
    private int kotegeloSX;
    private int kotegeloSY;

    public RajzPontNagyito(Window owner) {
        ablak = new JWindow(owner);
        ablak.setName("RajzPontNagyito");
        ablak.setAlwaysOnTop(true);
        ablak.setFocusableWindowState(false);
        kep = new JLabel();
        kep.setOpaque(true);
        kep.setBackground(Color.WHITE);
        kep.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 55, 55), 1),
                BorderFactory.createEmptyBorder(2, 2, 2, 2)));
        kep.setPreferredSize(new Dimension(NAGYITAS_MERET, NAGYITAS_MERET));
        ablak.add(kep);
        ablak.pack();

        idozito = new Timer(KESLELTETES_MS, this::idoUtan);
        idozito.setRepeats(false);

        try {
            robot = new Robot();
            robot.setAutoDelay(0);
        } catch (AWTException ex) {
            robot = null;
        }
    }

    /**
     * Állapotok, amikor érdemes a nagyítót használni (pont / sarok keresése a rajzon).
     */
    public static boolean aktivPontValasztasAllapot(int allapot) {
        return switch (allapot) {
            case 0, 1, 3, 4, 5, 6, 7, 8, 9, 11, 12, 13, 14, 15, 16, 17, 18,
                    40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 53 -> true;
            default -> false;
        };
    }

    /**
     * Egér mozgott a rajzcímkén.
     */
    public void mozgas(java.awt.Component label, IntSupplier allapotSupplier, int labelX, int labelY) {
        this.rajzCimke = label;
        this.allapotForras = allapotSupplier;
        this.utolsoLabelX = labelX;
        this.utolsoLabelY = labelY;

        if (robot == null || allapotForras == null || !aktivPontValasztasAllapot(allapotForras.getAsInt())) {
            elrejt();
            return;
        }

        Point kepernyo = new Point(labelX, labelY);
        SwingUtilities.convertPointToScreen(kepernyo, label);

        if (ablak.isVisible()) {
            long dx = (long) kepernyo.x - kotegeloSX;
            long dy = (long) kepernyo.y - kotegeloSY;
            if (dx * dx + dy * dy <= MOZGAS_TOLERANCIA_NEYZET) {
                feltoltNagyitoKep(kepernyo);
                return;
            }
            idozito.stop();
            ablak.setVisible(false);
        }

        idozito.stop();
        idozito.restart();
    }

    public void elrejt() {
        idozito.stop();
        ablak.setVisible(false);
    }

    private void idoUtan(ActionEvent e) {
        if (robot == null || rajzCimke == null || !rajzCimke.isShowing()
                || allapotForras == null || !aktivPontValasztasAllapot(allapotForras.getAsInt())) {
            return;
        }
        Point kepernyo = new Point(utolsoLabelX, utolsoLabelY);
        SwingUtilities.convertPointToScreen(kepernyo, rajzCimke);

        kotegeloSX = kepernyo.x;
        kotegeloSY = kepernyo.y;

        if (!feltoltNagyitoKep(kepernyo)) {
            return;
        }

        pozicionalAblak(kepernyo);
        ablak.setVisible(true);
    }

    /** Kirajzolja a nagyított képet a kurzor szerint; az ablak pozícióját nem változtatja. */
    private boolean feltoltNagyitoKep(Point kepernyo) {
        int fel = FORRAS_MERET / 2;
        Rectangle akar = new Rectangle(kepernyo.x - fel, kepernyo.y - fel, FORRAS_MERET, FORRAS_MERET);
        Rectangle egyesitett = egyesitettKepernyoHatar();
        Rectangle vag = akar.intersection(egyesitett);
        if (vag.width < 8 || vag.height < 8) {
            return false;
        }

        BufferedImage nyers = robot.createScreenCapture(vag);
        BufferedImage nagy = new BufferedImage(NAGYITAS_MERET, NAGYITAS_MERET, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = nagy.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(nyers, 0, 0, NAGYITAS_MERET, NAGYITAS_MERET, null);
            int kx = (int) Math.round((double) (kepernyo.x - vag.x) / vag.width * NAGYITAS_MERET);
            int ky = (int) Math.round((double) (kepernyo.y - vag.y) / vag.height * NAGYITAS_MERET);
            kx = Math.max(0, Math.min(NAGYITAS_MERET - 1, kx));
            ky = Math.max(0, Math.min(NAGYITAS_MERET - 1, ky));
            g2.setColor(Color.RED);
            g2.drawLine(kx - 8, ky, kx + 8, ky);
            g2.drawLine(kx, ky - 8, kx, ky + 8);
        } finally {
            g2.dispose();
        }

        kep.setIcon(new ImageIcon(nagy));
        ablak.pack();
        return true;
    }

    private void pozicionalAblak(Point kepernyo) {
        int mx = kepernyo.x + 28;
        int my = kepernyo.y + 28;
        Dimension ss = Toolkit.getDefaultToolkit().getScreenSize();
        if (mx + ablak.getWidth() > ss.width - 4) {
            mx = kepernyo.x - ablak.getWidth() - 28;
        }
        if (my + ablak.getHeight() > ss.height - 4) {
            my = kepernyo.y - ablak.getHeight() - 28;
        }
        mx = Math.max(0, mx);
        my = Math.max(0, my);
        ablak.setLocation(mx, my);
    }

    private static Rectangle egyesitettKepernyoHatar() {
        Rectangle unio = null;
        for (GraphicsDevice gd : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            GraphicsConfiguration gc = gd.getDefaultConfiguration();
            Rectangle b = gc.getBounds();
            unio = unio == null ? new Rectangle(b) : unio.union(b);
        }
        return unio != null ? unio : new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
    }
}
