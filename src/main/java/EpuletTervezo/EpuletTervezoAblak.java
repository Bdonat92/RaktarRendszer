package EpuletTervezo;

import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Component;
import java.awt.Frame;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.IllegalComponentStateException;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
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
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.awt.SWT_AWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.events.ControlAdapter;
import org.eclipse.swt.events.ControlEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.internal.Win32DPIUtils;
import org.eclipse.swt.internal.win32.POINT;
import org.eclipse.swt.internal.win32.OS;
import org.eclipse.swt.internal.win32.RECT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Control;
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
    private static volatile BrowserFunction gumiFuggveny;
    private static volatile int betoltottRajz = -1;
    private static volatile boolean teljes;
    /** A felület igazra állítja, amíg a fal gumivonala él. Az Escape akkor azt dobja el. */
    private static volatile boolean gumiVonal;
    private static volatile long utolsoValtas;
    private static boolean foFigyelve;
    private static boolean billentyuSzuro;
    private static int illesztKor;
    private static long illesztIdo;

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
        GraphicsConfiguration gc = kepernyo(fo);
        JFrame meglevo = keret;
        if (meglevo != null && meglevo.isDisplayable()) {
            elore(meglevo);
            belepTeljes(meglevo, gc);
            if (rajzId != betoltottRajz) {
                betolt(url, rajzId);
            }
            return;
        }
        Rectangle kepernyo = gc.getBounds();
        JFrame ablak = new JFrame("Épülettervező", gc);
        ablak.setName("EpuletTervezo");
        ablak.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        ablak.setUndecorated(true);
        ablak.getRootPane().setWindowDecorationStyle(JRootPane.NONE);
        if (fo != null && fo.getIconImages() != null && !fo.getIconImages().isEmpty()) {
            ablak.setIconImages(fo.getIconImages());
        }
        Canvas vaszon = new Canvas();
        vaszon.setBackground(Color.WHITE);
        ComponentAdapter meretFigyelo = new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                illesztUtan();
            }

            @Override
            public void componentShown(ComponentEvent e) {
                illesztUtan();
            }
        };
        vaszon.addComponentListener(meretFigyelo);
        ablak.addComponentListener(meretFigyelo);
        vaszonRef = vaszon;
        ablak.getContentPane().setLayout(new BorderLayout());
        ablak.getContentPane().add(vaszon, BorderLayout.CENTER);
        ablak.setBounds(kepernyo);
        ablak.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                bezar(ablak);
            }
        });
        keret = ablak;
        ablak.setVisible(true);
        belepTeljes(ablak, gc);
        Toolkit.getDefaultToolkit().sync();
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
            hej = shell;
            swtMeretFigyeloLe(vaszon);
            shell.setLayout(new FillLayout());
            Browser browser = new Browser(shell, SWT.EDGE);
            nezet = browser;
            browser.setUrl(url);
            Shell beagyazott = shell;
            beagyazott.addControlListener(new ControlAdapter() {
                @Override
                public void controlResized(ControlEvent e) {
                    bongeszoKitolt(beagyazott);
                }
            });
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
            gumiVonal = false;
            gumiFuggveny = new BrowserFunction(browser, "epuletGumiJelez") {
                @Override
                public Object function(Object[] arguments) {
                    Object elso = arguments != null && arguments.length > 0 ? arguments[0] : Boolean.FALSE;
                    gumiVonal = Boolean.TRUE.equals(elso) || "true".equals(elso);
                    return Boolean.TRUE;
                }
            };
            betoltottRajz = rajzId;
            SwingUtilities.invokeLater(EpuletTervezoAblak::illesztUtan);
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

    /**
     * A SWT héj a Swing vászon natív ablaka. A beépített SWT_AWT figyelő a
     * főmonitor zoomjával számol, és kisebbre húzza a vezérlőt. A saját figyelő
     * a Swing elrendezés és a natív kliens téglalap arányával tölti ki a szülőt.
     */
    private static void swtMeretFigyeloLe(Canvas vaszon) {
        for (ComponentListener figyel : vaszon.getComponentListeners()) {
            if (figyel.getClass().getName().startsWith("org.eclipse.swt.awt.SWT_AWT")) {
                vaszon.removeComponentListener(figyel);
            }
        }
    }

    private static void illesztUtan() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(EpuletTervezoAblak::illesztUtan);
            return;
        }
        illesztKeres();
        SwingUtilities.invokeLater(EpuletTervezoAblak::illesztKeres);
    }

    private static void illesztKeres() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(EpuletTervezoAblak::illesztKeres);
            return;
        }
        Canvas vaszon = vaszonRef;
        JFrame ablak = keret;
        Display d = kijelzo;
        if (vaszon == null || ablak == null || !vaszon.isShowing() || d == null || d.isDisposed()) {
            return;
        }
        java.awt.Point vaszonHely;
        java.awt.Point ablakHely;
        try {
            vaszonHely = vaszon.getLocationOnScreen();
            ablakHely = ablak.getLocationOnScreen();
        } catch (IllegalComponentStateException ex) {
            return;
        }
        int x = vaszonHely.x - ablakHely.x;
        int y = vaszonHely.y - ablakHely.y;
        int w = vaszon.getWidth();
        int h = vaszon.getHeight();
        int keretW = ablak.getWidth();
        int keretH = ablak.getHeight();
        if (w <= 0 || h <= 0 || keretW <= 0 || keretH <= 0) {
            return;
        }
        d.asyncExec(() -> {
            Shell shell = hej;
            if (shell != null && !shell.isDisposed()) {
                try {
                    illeszt(shell, x, y, w, h, keretW, keretH);
                } catch (Throwable meretHiba) {
                    NAPLO.log(Level.WARNING, "Épülettervező méretezés", meretHiba);
                }
            }
        });
    }

    private static void illeszt(Shell shell, int javaX, int javaY, int javaW, int javaH, int keretW, int keretH) {
        if (shell.isDisposed() || javaW <= 0 || javaH <= 0) {
            return;
        }
        long mostIdo = System.currentTimeMillis();
        if (mostIdo - illesztIdo > 500) {
            illesztKor = 0;
        }
        illesztIdo = mostIdo;
        if (illesztKor++ > 6) {
            bongeszoKitolt(shell);
            return;
        }
        long hwnd = shell.handle;
        long szulo = OS.GetParent(hwnd);
        if (szulo == 0) {
            bongeszoKitolt(shell);
            return;
        }
        RECT kliens = new RECT();
        RECT kulso = new RECT();
        if (!OS.GetClientRect(szulo, kliens) || !OS.GetWindowRect(szulo, kulso)) {
            bongeszoKitolt(shell);
            return;
        }
        int natKliensW = kliens.right - kliens.left;
        int natKliensH = kliens.bottom - kliens.top;
        int natKulsoW = kulso.right - kulso.left;
        int natKulsoH = kulso.bottom - kulso.top;
        if (natKliensW <= 0 || natKliensH <= 0 || natKulsoW <= 0 || natKulsoH <= 0) {
            return;
        }
        boolean kitolti = teljes || (Math.abs(javaX) <= 2 && Math.abs(javaY) <= 2
                && javaW >= keretW - 4 && javaH >= keretH - 4);
        int celX;
        int celY;
        int celW;
        int celH;
        if (kitolti) {
            celX = 0;
            celY = 0;
            celW = natKliensW;
            celH = natKliensH;
        } else {
            double sx = natKulsoW / (double) keretW;
            double sy = natKulsoH / (double) keretH;
            POINT eredet = new POINT();
            eredet.x = 0;
            eredet.y = 0;
            int eltolX = 0;
            int eltolY = 0;
            if (OS.ClientToScreen(szulo, eredet)) {
                eltolX = eredet.x - kulso.left;
                eltolY = eredet.y - kulso.top;
            }
            celX = (int) Math.round(javaX * sx) - eltolX;
            celY = (int) Math.round(javaY * sy) - eltolY;
            celW = Math.max(1, (int) Math.round(javaW * sx));
            celH = Math.max(1, (int) Math.round(javaH * sy));
        }
        RECT most = new RECT();
        if (OS.GetWindowRect(hwnd, most)) {
            OS.MapWindowPoints(0, szulo, most, 2);
            int mostW = most.right - most.left;
            int mostH = most.bottom - most.top;
            if (Math.abs(most.left - celX) > 1 || Math.abs(most.top - celY) > 1
                    || Math.abs(mostW - celW) > 1 || Math.abs(mostH - celH) > 1) {
                OS.SetWindowPos(hwnd, 0, celX, celY, celW, celH, OS.SWP_NOZORDER | OS.SWP_NOACTIVATE);
            }
        } else {
            OS.SetWindowPos(hwnd, 0, celX, celY, celW, celH, OS.SWP_NOZORDER | OS.SWP_NOACTIVATE);
        }
        shell.layout(true, true);
        bongeszoKitolt(shell);
    }

    private static void bongeszoKitolt(Shell shell) {
        Browser browser = nezet;
        if (browser == null || browser.isDisposed() || shell == null || shell.isDisposed()) {
            return;
        }
        RECT kliens = new RECT();
        if (!OS.GetClientRect(shell.handle, kliens)) {
            return;
        }
        int w = kliens.right - kliens.left;
        int h = kliens.bottom - kliens.top;
        if (w <= 0 || h <= 0) {
            return;
        }
        RECT most = new RECT();
        if (OS.GetWindowRect(browser.handle, most)) {
            OS.MapWindowPoints(0, shell.handle, most, 2);
            int mostW = most.right - most.left;
            int mostH = most.bottom - most.top;
            if (Math.abs(most.left) <= 1 && Math.abs(most.top) <= 1 && Math.abs(mostW - w) <= 1 && Math.abs(mostH - h) <= 1) {
                return;
            }
        }
        pontMeret(browser, w, h, true);
        OS.SetWindowPos(browser.handle, 0, 0, 0, w, h, OS.SWP_NOZORDER | OS.SWP_NOACTIVATE);
    }

    /** A SWT pontméretét úgy állítja, hogy a natív ablak a kért pixeleket töltse ki. */
    private static void pontMeret(Control vezerlo, int pixelW, int pixelH, boolean hely) {
        if (vezerlo.isDisposed() || pixelW <= 0 || pixelH <= 0) {
            return;
        }
        int zoom = 100;
        Shell shell = vezerlo instanceof Shell sajat ? sajat : vezerlo.getShell();
        if (shell != null && !shell.isDisposed()) {
            int z = shell.getZoom();
            if (z > 0) {
                zoom = z;
            }
        }
        Point pont = Win32DPIUtils.pixelToPointAsSize(new Point(pixelW, pixelH), zoom);
        int pontW = Math.max(1, pont.x);
        int pontH = Math.max(1, pont.y);
        if (hely) {
            vezerlo.setBounds(0, 0, pontW, pontH);
        } else {
            vezerlo.setSize(pontW, pontH);
        }
        RECT nat = new RECT();
        if (!OS.GetWindowRect(vezerlo.handle, nat)) {
            return;
        }
        int kapottW = nat.right - nat.left;
        int kapottH = nat.bottom - nat.top;
        if (kapottW <= 1 || kapottH <= 1 || (Math.abs(kapottW - pixelW) <= 2 && Math.abs(kapottH - pixelH) <= 2)) {
            return;
        }
        int javW = Math.max(1, (int) Math.round(pontW * (pixelW / (double) kapottW)));
        int javH = Math.max(1, (int) Math.round(pontH * (pixelH / (double) kapottH)));
        if (hely) {
            vezerlo.setBounds(0, 0, javW, javH);
        } else {
            vezerlo.setSize(javW, javH);
        }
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
        BrowserFunction gumi = gumiFuggveny;
        gumiFuggveny = null;
        gumiVonal = false;
        betoltottRajz = -1;
        teljes = false;
        illesztKor = 0;
        Display d = kijelzo;
        if (d != null && !d.isDisposed()) {
            d.asyncExec(() -> {
                if (fuggveny != null && !fuggveny.isDisposed()) {
                    fuggveny.dispose();
                }
                if (gumi != null && !gumi.isDisposed()) {
                    gumi.dispose();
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
     * Nyitáskor a raktárablak monitorának teljes téglalapja, címsor nélkül.
     * Az F11 és a felületi kapcsoló a maximalizált állapotra vált, az Esc csak
     * kilép a teljes képernyőből, az ablakot nem zárja be. Nyitott fal-gumivonalnál
     * az Esc a vonalat dobja el, a teljes képernyő és az ablak marad.
     */
    private static void kepernyoAllapot(String muvelet) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> kepernyoAllapot(muvelet));
            return;
        }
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
        if ("ki".equals(kert)) {
            if (!teljes) {
                return;
            }
            kilepMaximalizalt(ablak);
            return;
        }
        GraphicsConfiguration gc = ablak.getGraphicsConfiguration();
        belepTeljes(ablak, gc);
    }

    private static void belepTeljes(JFrame ablak, GraphicsConfiguration cel) {
        GraphicsConfiguration gc = cel != null ? cel : ablak.getGraphicsConfiguration();
        if (gc == null) {
            gc = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        }
        Rectangle screen = gc.getBounds();
        diszites(ablak, true);
        int allapot = ablak.getExtendedState();
        if ((allapot & Frame.ICONIFIED) != 0 || (allapot & Frame.MAXIMIZED_BOTH) != 0) {
            ablak.setExtendedState(Frame.NORMAL);
        }
        ablak.setBounds(screen);
        teljes = true;
        ablak.toFront();
        illesztUtan();
    }

    private static void kilepMaximalizalt(JFrame ablak) {
        GraphicsConfiguration gc = ablak.getGraphicsConfiguration();
        if (gc == null) {
            gc = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        }
        Rectangle munka = munkaterulet(gc);
        int allapot = ablak.getExtendedState();
        if ((allapot & Frame.ICONIFIED) != 0 || (allapot & Frame.MAXIMIZED_BOTH) != 0) {
            ablak.setExtendedState(Frame.NORMAL);
        }
        ablak.setBounds(munka);
        diszites(ablak, false);
        ablak.setExtendedState(Frame.MAXIMIZED_BOTH);
        teljes = false;
        illesztUtan();
    }

    private static void diszites(JFrame ablak, boolean teljesKepernyo) {
        try {
            ablak.getRootPane().setWindowDecorationStyle(teljesKepernyo ? JRootPane.NONE : JRootPane.FRAME);
        } catch (RuntimeException ex) {
            NAPLO.log(Level.FINE, "Ablakdísz", ex);
        }
    }

    private static GraphicsConfiguration kepernyo(Window fo) {
        GraphicsEnvironment kornyezet = GraphicsEnvironment.getLocalGraphicsEnvironment();
        if (fo != null) {
            Rectangle hely = fo.getBounds();
            int kozepX = hely.x + Math.max(hely.width, 1) / 2;
            int kozepY = hely.y + Math.max(hely.height, 1) / 2;
            GraphicsDevice erinto = null;
            for (GraphicsDevice eszkoz : kornyezet.getScreenDevices()) {
                GraphicsConfiguration gc = eszkoz.getDefaultConfiguration();
                if (gc == null) {
                    continue;
                }
                Rectangle teglalap = gc.getBounds();
                if (teglalap.contains(kozepX, kozepY)) {
                    return gc;
                }
                if (teglalap.intersects(hely)) {
                    erinto = eszkoz;
                }
            }
            if (erinto != null) {
                return erinto.getDefaultConfiguration();
            }
            if (fo.getGraphicsConfiguration() != null) {
                return fo.getGraphicsConfiguration();
            }
        }
        return kornyezet.getDefaultScreenDevice().getDefaultConfiguration();
    }

    private static Rectangle munkaterulet(GraphicsConfiguration gc) {
        Rectangle screen = gc.getBounds();
        Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        int x = screen.x + in.left;
        int y = screen.y + in.top;
        int w = Math.max(1, screen.width - in.left - in.right);
        int h = Math.max(1, screen.height - in.top - in.bottom);
        return new Rectangle(x, y, w, h);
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
                } else if (event.keyCode == SWT.ESC && teljes && !gumiVonal) {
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
                    if (gumiVonal) {
                        return false;
                    }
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
