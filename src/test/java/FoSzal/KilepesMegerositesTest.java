package FoSzal;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import org.flexdock.demos.util.DemoUtility;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class KilepesMegerositesTest {

    @Test
    void aFoAblakBezarasaMegerositestKer() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        AtomicReference<Integer> muvelet = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame ablak = new JFrame();
            DemoUtility.setCloseOperation(ablak);
            KezeloFelulet.kilepesCsakMegerositesUtan(ablak);
            muvelet.set(ablak.getDefaultCloseOperation());
            ablak.dispose();
        });
        assertEquals(WindowConstants.DO_NOTHING_ON_CLOSE, muvelet.get());
    }

    @Test
    void megsemUtanAProgramNyitvaMarad() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        AtomicBoolean kilepett = new AtomicBoolean(false);
        AtomicReference<JFrame> fo = new AtomicReference<>();
        Thread valasz = gombKattintas("Mégsem");
        valasz.start();
        SwingUtilities.invokeAndWait(() -> {
            JFrame ablak = ujFoAblak(kilepett);
            fo.set(ablak);
            ablak.dispatchEvent(new WindowEvent(ablak, WindowEvent.WINDOW_CLOSING));
        });
        valasz.join(5000);
        assertFalse(kilepett.get());
        assertTrue(fo.get().isDisplayable());
        SwingUtilities.invokeAndWait(() -> fo.get().dispose());
    }

    @Test
    void kilepesGombUtanTenylegesenKilep() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        AtomicBoolean kilepett = new AtomicBoolean(false);
        AtomicReference<JFrame> fo = new AtomicReference<>();
        Thread valasz = gombKattintas("Kilépés");
        valasz.start();
        SwingUtilities.invokeAndWait(() -> {
            JFrame ablak = ujFoAblak(kilepett);
            fo.set(ablak);
            ablak.dispatchEvent(new WindowEvent(ablak, WindowEvent.WINDOW_CLOSING));
        });
        valasz.join(5000);
        assertTrue(kilepett.get());
        SwingUtilities.invokeAndWait(() -> fo.get().dispose());
    }

    private static JFrame ujFoAblak(AtomicBoolean kilepett) {
        JFrame ablak = new JFrame("Kilépés próba");
        KezeloFelulet.kilepesCsakMegerositesUtan(ablak);
        ablak.setSize(320, 200);
        ablak.setVisible(true);
        ablak.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                new KilepesBelso(ablak, () -> kilepett.set(true));
            }
        });
        return ablak;
    }

    private static Thread gombKattintas(String felirat) {
        return new Thread(() -> {
            long hatar = System.currentTimeMillis() + 4000;
            while (System.currentTimeMillis() < hatar) {
                for (Window ablak : Window.getWindows()) {
                    if (ablak instanceof JDialog dialog
                            && dialog.isVisible()
                            && "Kilépés megerősítés".equals(dialog.getTitle())) {
                        SwingUtilities.invokeLater(() -> kattints(dialog, felirat));
                        return;
                    }
                }
                try {
                    Thread.sleep(40);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "kilepes-valasz");
    }

    private static void kattints(JDialog dialog, String felirat) {
        for (java.awt.Component elem : dialog.getContentPane().getComponents()) {
            if (kattintsHaGomb(elem, felirat)) {
                return;
            }
            if (elem instanceof java.awt.Container tarolo) {
                for (java.awt.Component gyerek : tarolo.getComponents()) {
                    if (kattintsHaGomb(gyerek, felirat)) {
                        return;
                    }
                }
            }
        }
    }

    private static boolean kattintsHaGomb(java.awt.Component elem, String felirat) {
        if (elem instanceof JButton gomb && felirat.equals(gomb.getText())) {
            gomb.doClick();
            return true;
        }
        return false;
    }
}
