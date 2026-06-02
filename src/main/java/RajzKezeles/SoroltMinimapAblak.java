package RajzKezeles;

import FoSzal.Mysql;
import java.awt.GraphicsConfiguration;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.List;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;

/** Lebegő sorolt-csoport ikon-sor előnézet (alaprajzon egér fölé). */
public final class SoroltMinimapAblak extends JWindow {

    private final SoroltFalNezetMinimap panel;

    public SoroltMinimapAblak(Window owner) {
        super(owner);
        setName("SoroltMinimap");
        setAlwaysOnTop(true);
        setFocusableWindowState(false);
        panel = new SoroltFalNezetMinimap();
        add(panel);
    }

    public void megjelenit(Tervezo alaprajz, SoroltCsoportRajzInfo info, int egerX, int egerY) {
        if (alaprajz == null || info == null || !alaprajz.isAlaprajzMod()) {
            elrejt();
            return;
        }
        Mysql mysql = alaprajz.FoAblak != null ? alaprajz.FoAblak.mysql : null;
        if (mysql == null) {
            elrejt();
            return;
        }
        String ikonMappa = "";
        if (alaprajz.TervRajzLabel instanceof TervRajz alapRajz) {
            ikonMappa = alapRajz.ikonAlapMappa;
        }
        List<RajzElem> ikonok = SoroltCsoportRajzService.gyujtSoroltCsoportIkonokRendezve(alaprajz, info, mysql);
        if (ikonok.isEmpty()) {
            elrejt();
            return;
        }
        panel.beallit(info, ikonok, ikonMappa);
        java.awt.Dimension meret = panel.getPreferredSize();
        if (meret != null && meret.width > 0 && meret.height > 0) {
            panel.setSize(meret);
            setSize(meret);
        }
        pack();
        if (meret != null && meret.width > 0 && meret.height > 0) {
            setSize(meret);
            panel.setSize(meret);
        }
        final Tervezo pozicioAblak = alaprajz;
        final int ex = egerX;
        final int ey = egerY;
        SwingUtilities.invokeLater(() -> {
            if (!(pozicioAblak.TervRajzLabel instanceof TervRajz)) {
                return;
            }
            try {
                java.awt.Point label = pozicioAblak.TervRajzLabel.getLocationOnScreen();
                int x = label.x + ex + 16;
                int y = label.y + ey - getHeight() - 8;
                GraphicsConfiguration gc = pozicioAblak.getGraphicsConfiguration();
                if (gc == null && pozicioAblak.FoAblak != null) {
                    gc = pozicioAblak.FoAblak.getGraphicsConfiguration();
                }
                if (gc != null) {
                    Rectangle scr = gc.getBounds();
                    x = Math.min(x, scr.x + scr.width - getWidth() - 8);
                    y = Math.max(scr.y + 8, y);
                }
                setLocation(x, y);
                setVisible(true);
                toFront();
            } catch (Exception ignored) {
                elrejt();
            }
        });
    }

    public void elrejt() {
        panel.torol();
        setVisible(false);
    }
}
