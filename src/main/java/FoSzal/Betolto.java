package FoSzal;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Toolkit;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingConstants;

/**
 * Gyors induló ablak. Nem tölt animált képet, és nem építi fel a főablakot:
 * a {@link KezeloFelulet#main} mutatja, amíg a kapcsolat és a felület feláll.
 */
public final class Betolto extends JWindow {

    private final JLabel uzenet;

    private Betolto() {
        JPanel lap = new JPanel(new BorderLayout(0, 12));
        lap.setOpaque(true);
        lap.setBackground(new Color(250, 248, 245));
        lap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(214, 122, 31), 2),
                BorderFactory.createEmptyBorder(18, 28, 16, 28)));

        JLabel logo = logoCimke();
        if (logo != null) {
            lap.add(logo, BorderLayout.CENTER);
        }

        uzenet = new JLabel("Betöltés…", SwingConstants.CENTER);
        uzenet.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        uzenet.setForeground(new Color(55, 55, 55));
        lap.add(uzenet, BorderLayout.SOUTH);

        setContentPane(lap);
        pack();
        setLocationRelativeTo(null);
        setAlwaysOnTop(true);
    }

    /** Megjeleníti és lefesti, még a nehéz indítás előtt. */
    public static Betolto megnyit() {
        Betolto ablak = new Betolto();
        ablak.setVisible(true);
        ablak.toFront();
        try {
            JComponent tartalom = (JComponent) ablak.getContentPane();
            tartalom.paintImmediately(0, 0, tartalom.getWidth(), tartalom.getHeight());
            Toolkit.getDefaultToolkit().sync();
        } catch (Throwable ignored) {
            // A natív festés később is lefut; az indítás ettől még folytatódjon.
        }
        return ablak;
    }

    public boolean nyitva() {
        return isVisible();
    }

    public void bezar() {
        if (!isDisplayable() && !isVisible()) {
            return;
        }
        setVisible(false);
        dispose();
    }

    private static JLabel logoCimke() {
        try {
            URL url = Betolto.class.getResource("/borota-logo.png");
            if (url == null) {
                return null;
            }
            ImageIcon icon = new ImageIcon(url);
            if (icon.getIconWidth() <= 0 || icon.getIconHeight() <= 0) {
                return null;
            }
            JLabel cimke = new JLabel(icon);
            cimke.setHorizontalAlignment(SwingConstants.CENTER);
            return cimke;
        } catch (Throwable ex) {
            return null;
        }
    }
}
