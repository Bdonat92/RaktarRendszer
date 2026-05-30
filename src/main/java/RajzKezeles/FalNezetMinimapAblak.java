package RajzKezeles;

import java.awt.Window;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;

/**
 * Lebegő „felülnézet nagyító” a falnézet ablak jobb alsó sarkában (mindig látható).
 */
public final class FalNezetMinimapAblak extends JWindow {

    private final FalNezetAlaprajzMinimap panel;

    public FalNezetMinimapAblak(Window owner) {
        super(owner);
        setName("FalNezetMinimap");
        setAlwaysOnTop(false);
        setFocusableWindowState(false);
        panel = new FalNezetAlaprajzMinimap();
        add(panel);
        pack();
    }

    public FalNezetAlaprajzMinimap panel() {
        return panel;
    }

    public void pozicional(Tervezo falAblak) {
        if (falAblak == null || falAblak.Gorgeto == null) {
            return;
        }
        if (!Tervezo.falNezetMinimapLathato(falAblak)) {
            elrejt();
            return;
        }
        SwingUtilities.invokeLater(() -> {
            if (!Tervezo.falNezetMinimapLathato(falAblak)) {
                elrejt();
                return;
            }
            java.awt.Point gorgeto = falAblak.Gorgeto.getLocationOnScreen();
            java.awt.Dimension meret = falAblak.Gorgeto.getSize();
            int x = gorgeto.x + Math.max(0, meret.width - getWidth() - 12);
            int y = gorgeto.y + Math.max(0, meret.height - getHeight() - 12);
            setLocation(x, y);
            if (!isVisible()) {
                setVisible(true);
            }
        });
    }

    public void elrejt() {
        setVisible(false);
    }

    public void megjelenit(Tervezo falAblak) {
        if (!Tervezo.falNezetMinimapLathato(falAblak)) {
            elrejt();
            return;
        }
        setVisible(true);
        pozicional(falAblak);
    }
}
