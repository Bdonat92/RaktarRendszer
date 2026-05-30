package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class InaktivKileptetes {
    private static final Logger logger = Logger.getLogger(InaktivKileptetes.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    // 10 perc = 600000 ms
    private static final int TIMEOUT = 300000;
    private Timer inactivityTimer;
    private AWTEventListener globalListener;

    public InaktivKileptetes(KezeloFelulet FoAblak) {
        // Létrehozunk egy olyan Timer-t, ami egyszer lefut 10 perc után
        inactivityTimer = new Timer(TIMEOUT, e -> {
            // Kiléptetés inaktivitás esetén
            //logger.info("Nincs tevékenység 10 percig. Kilépés...");
            if(FoAblak.isVisible()) {
                new KepernyoZar(FoAblak, 2 ,"").setVisible(true);
                FoAblak.dispose();
            }
            //FoAblak.KepernyoZarAblak.frame.setVisible(true);
        });
        inactivityTimer.setRepeats(false); // Egyszeri lefutás
        inactivityTimer.start();

        // Globális AWTEventListener a felhasználói események figyelésére
        globalListener = event -> {
            if (event instanceof MouseEvent || event instanceof KeyEvent) {
                // Minden esemény esetén újraindítjuk az időzítőt
                resetTimer();
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(globalListener, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
    }

    private void resetTimer() {
        inactivityTimer.restart();
    }
    
    public void stop() {
        if (inactivityTimer != null) {
            inactivityTimer.stop();
        }
        if (globalListener != null) {
            Toolkit.getDefaultToolkit().removeAWTEventListener(globalListener);
            globalListener = null;
        }
    }
}
