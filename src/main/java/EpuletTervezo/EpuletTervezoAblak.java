package EpuletTervezo;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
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
import org.eclipse.swt.browser.BrowserFunction;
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
    private static volatile Canvas vaszonRef;
    private static volatile Browser nezet;
    private static volatile Shell hej;
    private static volatile BrowserFunction kepernyoFuggveny;
    private static volatile int betoltottRajz = -1;
    private static volatile boolean teljes;
    private static volatile Rectangle ablakHely;
    private static volatile long utolsoValtas;
    private static boolean foFigyelve;
    private static boolean billentyuSzuro;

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
            kepernyoAllapot("be");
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
        vaszon.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                illesztKeres();
            }
        });
        vaszonRef = vaszon;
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
        kepernyoAllapot("be");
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
            kepernyoFuggveny = new BrowserFunction(browser, "epuletTeljesKepernyo") {
                @Override
                public Object function(Object[] arguments) {
                    String muvelet = arguments != null && arguments.length > 0 ? String.valueOf(arguments[0]) : "valt";
                    if ("ki".equals(muvelet) && !teljes) {
                        return Boolean.FALSE;
                    }
                    final String kert = muvelet;
                    SwingUtilities.invokeLater(() -> kepernyoAllapot(kert));
                    return Boolean.TRUE;
                }
            };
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
        vaszonRef = null;
        Shell shell = hej;
        hej = null;
        BrowserFunction fuggveny = kepernyoFuggveny;
        kepernyoFuggveny = null;
        betoltottRajz = -1;
        teljes = false;
        Display d = kijelzo;
        if (d != null && !d.isDisposed()) {
            d.asyncExec(() -> {
                if (fuggveny != null && !fuggveny.isDisposed()) {
                    fuggveny.dispose();
                }
                if (shell != null && !shell.isDisposed()) {
                    shell.dispose();
                }
                SwingUtilities.invokeLater(ablak::dispose);
            });
        } else {
            ablak.dispose();
        }
    }

    /**
     * A tervező ablaka nyitáskor teljes képernyő. Az F11 vált, az Esc csak kilép
     * a teljes képernyőből, az ablakot nem zárja be.
     */
    private static void kepernyoAllapot(String muvelet) {
        JFrame ablak = keret;
        if (ablak == null || !ablak.isDisplayable()) {
            return;
        }
        String kert = muvelet == null ? "valt" : muvelet;
        if ("valt".equals(kert) || "toggle".equals(kert)) {
            long most = System.currentTimeMillis();
            if (most - utolsoValtas < 350) {
                return;
            }
            utolsoValtas = most;
            kert = teljes ? "ki" : "be";
        }
        if ("ki".equals(kert) && !teljes) {
            return;
        }
        if ("be".equals(kert) && teljes) {
            illesztKeres();
            return;
        }
        GraphicsDevice device = ablak.getGraphicsConfiguration() == null
                ? GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                : ablak.getGraphicsConfiguration().getDevice();
        try {
            if ("be".equals(kert)) {
                if (ablakHely == null) {
                    ablakHely = ablak.getBounds();
                }
                if (device.isFullScreenSupported()) {
                    device.setFullScreenWindow(ablak);
                } else {
                    ablak.setBounds(device.getDefaultConfiguration().getBounds());
                }
                teljes = true;
            } else {
                if (device.getFullScreenWindow() == ablak) {
                    device.setFullScreenWindow(null);
                }
                teljes = false;
                if (ablakHely != null) {
                    ablak.setBounds(ablakHely);
                }
            }
        } catch (RuntimeException ex) {
            NAPLO.log(Level.WARNING, "Teljes képernyő", ex);
            if ("be".equals(kert)) {
                ablak.setExtendedState(JFrame.MAXIMIZED_BOTH);
                teljes = true;
            } else {
                ablak.setExtendedState(JFrame.NORMAL);
                if (ablakHely != null) {
                    ablak.setBounds(ablakHely);
                }
                teljes = false;
            }
        }
        illesztKeres();
    }

    private static void illesztKeres() {
        Canvas vaszon = vaszonRef;
        Display d = kijelzo;
        if (vaszon == null || d == null || d.isDisposed()) {
            return;
        }
        d.asyncExec(() -> {
            Shell shell = hej;
            if (shell != null && !shell.isDisposed() && vaszon.isDisplayable()) {
                illeszt(shell, vaszon);
            }
        });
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
        if (!billentyuSzuro) {
            billentyuSzuro = true;
            d.addFilter(SWT.KeyDown, event -> {
                if (event.keyCode == SWT.F11) {
                    event.doit = false;
                    SwingUtilities.invokeLater(() -> kepernyoAllapot("valt"));
                } else if (event.keyCode == SWT.ESC && teljes) {
                    event.doit = false;
                    SwingUtilities.invokeLater(() -> kepernyoAllapot("ki"));
                }
            });
            SwingUtilities.invokeLater(() -> KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(event -> {
                if (event.getID() != KeyEvent.KEY_PRESSED) {
                    return false;
                }
                JFrame ablak = keret;
                if (ablak == null || !ablak.isDisplayable()) {
                    return false;
                }
                Component forras = event.getComponent();
                Window tulajdonos = forras == null ? null : SwingUtilities.getWindowAncestor(forras);
                if (tulajdonos != ablak && forras != ablak) {
                    return false;
                }
                if (event.getKeyCode() == KeyEvent.VK_F11) {
                    kepernyoAllapot("valt");
                    return true;
                }
                if (event.getKeyCode() == KeyEvent.VK_ESCAPE && teljes) {
                    kepernyoAllapot("ki");
                    return true;
                }
                return false;
            }));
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
