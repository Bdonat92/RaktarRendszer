package EpuletTervezo;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.awt.SWT_AWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.internal.DPIUtil;
import org.eclipse.swt.internal.Win32DPIUtils;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

/**
 * Az épülettervező React felülete a Swing ablakba ágyazott Edge WebView2-ben.
 * A motor a gépen lévő WebView2 Runtime, nem egy becsomagolt Chromium.
 * Hiányzó futtatókörnyezetnél a külső böngésző csak a párbeszédablak gombjára nyílik meg.
 */
public final class EpuletTervezoAblak {

    private static final Logger NAPLO = Logger.getLogger(EpuletTervezoAblak.class.getName());
    private static final String WEBVIEW_HIBA_TILTAS = "org.eclipse.swt.browser.DisableWebViewUnavailableDialog";
    private static final String ADAT_MAPPA = "org.eclipse.swt.browser.EdgeDataDir";
    private static final String NYELV = "org.eclipse.swt.browser.EdgeLanguage";
    private static final Object[] GOMBOK = {"Megnyitás böngészőben", "Bezárás"};

    private static final AtomicBoolean SZAL_INDULT = new AtomicBoolean(false);
    private static final CountDownLatch SZAL_KESZ = new CountDownLatch(1);

    private static volatile Display kijelzo;
    private static volatile Throwable inditasiHiba;
    private static volatile JFrame keret;
    private static volatile Browser nezet;
    private static volatile Shell hej;
    private static volatile int betoltottRajz = -1;
    private static boolean foFigyelve;

    static {
        System.setProperty(WEBVIEW_HIBA_TILTAS, "true");
        System.setProperty(NYELV, "hu");
    }

    private EpuletTervezoAblak() {
    }

    static void megjelenit(KezeloFelulet fo, String url, int rajzId, Runnable kulsoBongeszo) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> megjelenit(fo, url, rajzId, kulsoBongeszo));
            return;
        }
        adatMappa();
        if (!swtKesz(fo, kulsoBongeszo)) {
            return;
        }
        foBezaras(fo);
        JFrame meglevo = keret;
        if (meglevo != null && meglevo.isDisplayable()) {
            elore(meglevo);
            if (rajzId != betoltottRajz) {
                betolt(url, rajzId);
            }
            return;
        }
        JFrame ablak = new JFrame("Épülettervező");
        ablak.setName("EpuletTervezo");
        ablak.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        if (fo != null && fo.getIconImages() != null && !fo.getIconImages().isEmpty()) {
            ablak.setIconImages(fo.getIconImages());
        }
        Canvas vaszon = new Canvas();
        vaszon.setBackground(Color.WHITE);
        ablak.getContentPane().add(vaszon, BorderLayout.CENTER);
        Rectangle kepernyo = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int szeles = Math.min(kepernyo.width, Math.max(640, (int) Math.round(kepernyo.width * 0.92)));
        int magas = Math.min(kepernyo.height, Math.max(480, (int) Math.round(kepernyo.height * 0.92)));
        ablak.setMinimumSize(new Dimension(Math.min(800, kepernyo.width), Math.min(600, kepernyo.height)));
        ablak.setBounds(kepernyo.x + (kepernyo.width - szeles) / 2, kepernyo.y + (kepernyo.height - magas) / 2, szeles, magas);
        ablak.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                bezar(ablak);
            }
        });
        keret = ablak;
        ablak.setVisible(true);
        kijelzo.asyncExec(() -> beagyaz(fo, ablak, vaszon, url, rajzId, kulsoBongeszo));
    }

    static Component uzenetSzulo(Component alap) {
        JFrame ablak = keret;
        if (ablak != null && ablak.isDisplayable()) {
            return ablak;
        }
        return alap;
    }

    private static void beagyaz(KezeloFelulet fo, JFrame ablak, Canvas vaszon, String url, int rajzId, Runnable kulsoBongeszo) {
        Shell shell = null;
        try {
            shell = SWT_AWT.new_Shell(kijelzo, vaszon);
            shell.setLayout(new FillLayout());
            Browser browser = new Browser(shell, SWT.EDGE);
            browser.setUrl(url);
            try {
                illeszt(shell, vaszon);
            } catch (Throwable meretHiba) {
                NAPLO.log(Level.WARNING, "Épülettervező méretezés", meretHiba);
            }
            hej = shell;
            nezet = browser;
            betoltottRajz = rajzId;
            SwingUtilities.invokeLater(() -> {
                if (vaszon.isDisplayable()) {
                    vaszon.dispatchEvent(new ComponentEvent(vaszon, ComponentEvent.COMPONENT_RESIZED));
                }
            });
        } catch (Throwable ex) {
            NAPLO.log(Level.SEVERE, "Épülettervező WebView2", ex);
            if (shell != null && !shell.isDisposed()) {
                shell.dispose();
            }
            hej = null;
            nezet = null;
            SwingUtilities.invokeLater(() -> {
                if (keret == ablak) {
                    keret = null;
                }
                ablak.dispose();
                mutatHiba(fo, ex, kulsoBongeszo);
            });
        }
    }

    private static void illeszt(Shell shell, Canvas vaszon) {
        if (shell.isDisposed()) {
            return;
        }
        Dimension meret = vaszon.getSize();
        if (meret.width <= 0 || meret.height <= 0) {
            return;
        }
        shell.setSize(Win32DPIUtils.pixelToPointAsSize(new Point(meret.width, meret.height), DPIUtil.getDeviceZoom()));
        shell.layout(true, true);
    }

    private static void betolt(String url, int rajzId) {
        Display d = kijelzo;
        if (d == null || d.isDisposed()) {
            return;
        }
        d.asyncExec(() -> {
            Browser browser = nezet;
            if (browser == null || browser.isDisposed()) {
                return;
            }
            browser.setUrl(url);
            betoltottRajz = rajzId;
        });
    }

    private static void bezar(JFrame ablak) {
        if (keret != ablak) {
            ablak.dispose();
            return;
        }
        keret = null;
        nezet = null;
        Shell shell = hej;
        hej = null;
        betoltottRajz = -1;
        Display d = kijelzo;
        if (d != null && !d.isDisposed()) {
            d.asyncExec(() -> {
                if (shell != null && !shell.isDisposed()) {
                    shell.dispose();
                }
                SwingUtilities.invokeLater(ablak::dispose);
            });
        } else {
            ablak.dispose();
        }
    }

    private static void elore(JFrame ablak) {
        if ((ablak.getExtendedState() & Frame.ICONIFIED) != 0) {
            ablak.setExtendedState(Frame.NORMAL);
        }
        ablak.setVisible(true);
        ablak.toFront();
        ablak.requestFocus();
    }

    private static void foBezaras(KezeloFelulet fo) {
        if (fo == null || foFigyelve) {
            return;
        }
        foFigyelve = true;
        fo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                JFrame nyitott = keret;
                if (nyitott != null) {
                    nyitott.dispatchEvent(new WindowEvent(nyitott, WindowEvent.WINDOW_CLOSING));
                }
            }
        });
    }

    private static boolean swtKesz(Component szulo, Runnable kulsoBongeszo) {
        if (SZAL_INDULT.compareAndSet(false, true)) {
            Thread szal = new Thread(EpuletTervezoAblak::swtKor, "epulet-tervezo-webview");
            szal.setDaemon(true);
            szal.start();
        }
        try {
            if (!SZAL_KESZ.await(20, TimeUnit.SECONDS)) {
                mutatSzoveg(szulo, "Az épülettervező ablaka nem indult el időben.", false, kulsoBongeszo);
                return false;
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            mutatSzoveg(szulo, "Az épülettervező ablakának indítása megszakadt.", false, kulsoBongeszo);
            return false;
        }
        if (kijelzo == null || kijelzo.isDisposed()) {
            Throwable hiba = inditasiHiba;
            if (hianyzoFuttato(hiba)) {
                mutatSzoveg(szulo, null, true, kulsoBongeszo);
            } else {
                mutatSzoveg(szulo, "Az épülettervező beágyazott ablaka nem indult el." + reszlet(hiba), false, kulsoBongeszo);
            }
            return false;
        }
        return true;
    }

    private static void swtKor() {
        try {
            adatMappa();
            kijelzo = new Display();
        } catch (Throwable ex) {
            inditasiHiba = ex;
            NAPLO.log(Level.SEVERE, "Épülettervező WebView2 indítás", ex);
        } finally {
            SZAL_KESZ.countDown();
        }
        Display d = kijelzo;
        if (d == null) {
            return;
        }
        while (!d.isDisposed()) {
            try {
                if (!d.readAndDispatch()) {
                    d.sleep();
                }
            } catch (Throwable ex) {
                NAPLO.log(Level.WARNING, "Épülettervező WebView2 esemény", ex);
            }
        }
    }

    private static void adatMappa() {
        if (System.getProperty(ADAT_MAPPA) != null) {
            return;
        }
        try {
            Path mappa = Path.of(System.getProperty("user.home"), ".raktar-rendszer", "epulet-tervezo-webview");
            Files.createDirectories(mappa);
            System.setProperty(ADAT_MAPPA, mappa.toAbsolutePath().toString());
        } catch (IOException ex) {
            NAPLO.log(Level.WARNING, "WebView2 adatkönyvtár", ex);
        }
    }

    private static void mutatHiba(Component szulo, Throwable ex, Runnable kulsoBongeszo) {
        if (hianyzoFuttato(ex)) {
            mutatSzoveg(szulo, null, true, kulsoBongeszo);
            return;
        }
        mutatSzoveg(szulo, "Az épülettervező nem nyílt meg a program ablakában." + reszlet(ex), false, kulsoBongeszo);
    }

    private static void mutatSzoveg(Component szulo, String szoveg, boolean hianyzoRuntime, Runnable kulsoBongeszo) {
        String torzs;
        if (hianyzoRuntime) {
            torzs = "A Microsoft Edge WebView2 Runtime nincs telepítve, ezért az épülettervező nem tud megnyílni a program ablakában.\n\n"
                    + "Telepítsd a WebView2 Runtime-ot (Evergreen), majd indítsd újra a programot:\n"
                    + "https://developer.microsoft.com/microsoft-edge/webview2/\n\n"
                    + "A „Megnyitás böngészőben” a tervezőt külön böngészőablakban nyitja meg.";
        } else {
            torzs = szoveg + "\n\nA „Megnyitás böngészőben” a tervezőt külön böngészőablakban nyitja meg.";
        }
        int valasz = JOptionPane.showOptionDialog(szulo, torzs, "Épülettervező",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, GOMBOK, GOMBOK[1]);
        if (valasz == 0 && kulsoBongeszo != null) {
            kulsoBongeszo.run();
        }
    }

    private static boolean hianyzoFuttato(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof SWTError swt && swt.code == SWT.ERROR_NOT_IMPLEMENTED) {
                return true;
            }
            String uzenet = t.getMessage();
            if (uzenet != null && (uzenet.contains("WebView2 runtime not found")
                    || uzenet.contains("no underlying browser available"))) {
                return true;
            }
        }
        return false;
    }

    private static String reszlet(Throwable ex) {
        if (ex == null || ex.getMessage() == null || ex.getMessage().isBlank()) {
            return "";
        }
        String uzenet = ex.getMessage().replace('\r', ' ').replace('\n', ' ').trim();
        if (uzenet.length() > 280) {
            uzenet = uzenet.substring(0, 280) + "…";
        }
        return "\n\n" + uzenet;
    }
}
