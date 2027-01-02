package FoSzal;

import AlkalmazottKezeles.KifizetesBejegyzes;
import Arfigyelo.ArfigyeloAblak;
import Eszkozkezeles.SzerszamLista;
import Eszkozkezeles.UjGepjarmu;
import Eszkozkezeles.UjSzerszamKategoria;
import Eszkozkezeles.UjSzerszam;
import Eszkozkezeles.GepjarmuLista;
import AlkalmazottKezeles.LetiltasokKezeles;
import AlkalmazottKezeles.ElolegBejegyzes;
import RakarKezeles.RaktarAdatlapok;
import RakarKezeles.AiBemondasLista;
import RajzKezeles.EszkozLista;
import AlkalmazottKezeles.SzabadsagBejegyzes;
import AlkalmazottKezeles.Hozzaferesek;
import AlkalmazottKezeles.AlkalmazottLista;
import AlkalmazottKezeles.Ujalkalmazott;
import RajzKezeles.RajzKivalaszt;
import RajzKezeles.UjEszkoz;
import MunkaKezeles.MunkaLista;
import MunkaKezeles.UjMunka;
import MunkaKezeles.UjNapiBejegyzes;
import MunkaKezeles.GeneralLista;
import MunkaKezeles.ujGeneral;
import MunkaKezeles.UjBeszallito;
import RajzKezeles.Tervezo;
import TermekKezeles.TermekLista;
import TermekKezeles.UjFoKategoria;
import TermekKezeles.UjTermek;
import TermekKezeles.BeszalittokLista;
import TermekKezeles.TermekKategoria;
import RakarKezeles.RaktarLeltar;
import RakarKezeles.RaktarUjAnyag;
import RakarKezeles.RaktarUjAnyagEladas;
import RakarKezeles.RaktarUjAnyagKi;
import RakarKezeles.RaktarUjAnyagVissza;
import Vevok.UjVevo;
import Vevok.VevokLista;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import RakarKezeles.NavInvoiceQueueFrame;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetListener;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.awt.event.MouseEvent;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.border.Border;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.UIManager;
import org.flexdock.docking.Dockable;
import org.flexdock.docking.DockingPort;
import org.flexdock.docking.DockableFactory;
import org.flexdock.docking.DockingConstants;
import static org.flexdock.docking.DockingConstants.EAST_REGION;
import static org.flexdock.docking.DockingConstants.CENTER_REGION;
import static org.flexdock.docking.DockingConstants.SOUTH_REGION;
import static org.flexdock.docking.DockingConstants.WEST_REGION;
import org.flexdock.perspective.LayoutSequence;
import org.flexdock.perspective.Perspective;
import org.flexdock.perspective.PerspectiveFactory;
import org.flexdock.perspective.PerspectiveManager;
import org.flexdock.util.SwingUtility;
import org.flexdock.view.View;
import org.flexdock.view.Viewport;
import org.flexdock.docking.DockingManager;
import org.flexdock.docking.state.PersistenceException;
import org.flexdock.perspective.persist.FilePersistenceHandler;
import org.flexdock.perspective.persist.PersistenceHandler;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.TimeZone;
import java.util.prefs.Preferences;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JOptionPane;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import javax.swing.JTable;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import javax.swing.text.JTextComponent;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.table.JTableHeader;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreeCellRenderer;
import ui.theme.AppTheme;
import EmailKezeles.EmailKezelo;



public final class KezeloFelulet extends javax.swing.JFrame {
    //String verzio = "1.1.0";
    String verzio = KezeloFelulet.class.getPackage().getImplementationVersion();
    private static final Logger logger = Logger.getLogger(KezeloFelulet.class.getName());
    
    static {
        // A log mappa elérési útja
        File logMappa = new File("log");
        
        // Ha a mappa nem létezik, létrehozzuk
        if (!logMappa.exists()) {
            boolean sikeres = logMappa.mkdirs();
            if (sikeres) {
                System.out.println("A log mappa sikeresen létrehozva: " + logMappa.getAbsolutePath());
            } else {
                System.err.println("Hiba történt a log mappa létrehozásakor.");
            }
        }
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }
    public int BetuMeret = 14;
    static String RaktarGepNev = "Kassza";
    public Mysql mysql = new Mysql(this);
    JInternalFrame proba;
    public String temp_eleres = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat";
    public String adatok_eleres = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat\\beallitasok.vallalat";
    int AutoNagyAblak = 0;
    int AutoInditas = 0;
    String FajlEleres;
    List<JTabbedPane> ablakok = new ArrayList<>();
    
    String MysqlSorok = "";
    int mysqlSor = 0;
    int betolto = 0;
    public Viewport viewport = new Viewport();
    //Betolto BetoltAblak;
    private final java.util.Timer idozito = new java.util.Timer();
    public String one_drive = "";
    //String temp_mappa = "c:/temp/";
    //int Szerver = 0;
    boolean Frissites = false;
    static KepernyoZar KepernyoZarAblak = null;
    /** A kezdő betöltő alatt a főablak rejtve marad, még teljes képernyős indulásnál is. */
    private static boolean inditasiBetoltes;
    //String BelepettID = "0";
    
    int szel = 1110;
    int hossz = 801;
    
    
    /** FlexDock: {@code new File(System.getProperty("user.home"), "flexdock/perspectives/" + PERSPECTIVE_FILE)} */
    public static String PERSPECTIVE_FILE = "PerspectiveRaktar12.data";
    private static final String MAIN_VIEW = "main.view1";
    private static final String ELEM_TAR = "elem_tar1";
    private static final String PROBLEM_VIEW = "problem";
    private static final String CONSOLE_VIEW = "console";
    public static View mainView = null;
    static PerspectiveManager mgr = null;
    final int[] currentTabIndex = { -1 };
    /** Egy behúzás alatt a kérdés ne jelenjen meg kétszer. */
    private boolean fajlBehuzasAktiv;
    private final Set<Container> fajlFigyelt = new HashSet<>();
    private DropTargetListener fajlBehuzo;

    private String currentApplicationVersion() {
        if (verzio == null || verzio.trim().isEmpty()) {
            return "100.0.0";
        }
        return verzio.trim();
    }

    private void maybeStartUpdaterAndExit() {
        String minimumVersion = mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='verzio'");
        if (!RuntimeSupport.isUpgradeRequired(currentApplicationVersion(), minimumVersion)) {
            return;
        }
        if (RuntimeSupport.startUpdaterAndWaitForHealthyStart("Frissito.jar", logger)) {
            System.exit(0);
            return;
        }
        logger.log(Level.WARNING, "A frissitesi folyamat nem fut, a program folytatodik.");
    }

    public static final String P4 = "p4";
    private static final String P5 = "p5";
    private static final String P6 = "p6";
    /** Régi kulcsok (viewport szélesség arány – össze volt keverve a split választó pozíciójával). */
    private static final String PREF_ALAP_TAR_VIEWPORT_ARANY = "rajz.alap_tar_viewport_arany";
    private static final String PREF_ELEM_TAR_VIEWPORT_ARANY = "rajz.elem_tar_viewport_arany";
    /**
     * FlexDock {@link JSplitPane} választó pozíciója balról (ugyanaz, mint {@link SwingUtility#getDividerProportion}) —
     * nem ugyanaz, mint panel_szélesség/viewport.
     */
    private static final String PREF_ALAP_TAR_SPLIT_PROPORTION = "rajz.alap_tar_split_proportion_v2";
    private static final String PREF_ELEM_TAR_SPLIT_PROPORTION = "rajz.elem_tar_split_proportion_v2";
    private static final String ALAP_TAR_VIEW_ID = "ALAP TÁR";
    private static final String MEGJELENITES_TAR_VIEW_ID = "Megjelenítés";
    private static final String KEDVENCEK_TAR_VIEW_ID = "Kedvencek";
    public static Container AtadoPanel = null;
    public static Container AtadoPanel2 = null;
    public static Container AtadoPanel3 = null;
    public static Container AtadoPanel4 = null;
    public static Container AtadoPanel5 = null;
    public String JelenlegiPerspektiva = "p4";
    /** Alap p4: csak fülek; rajz (p5): FlexDock {@link #viewport} a tartalomban. */
    private boolean flexDockUiActive;
    /** {@link #mainView} üres tartalma, ha {@link #ValtoAblak} nem a dockban van. */
    private final JPanel flexDockMainPlaceholder = new JPanel();
    CustomTabbedPaneUI Ablak = null;
    Kommunikacio Kommunikacio = null;
    private static int rowHeight = 24; // Alapértelmezett sor magasság
    JPopupMenu popupMenu = new JPopupMenu();
    public InaktivKileptetes inaktivKileptetes;
    private LocalAiApiServer localAiApiServer;
    private JPanel betoltesUvegPanel;
    private JLabel betoltesUzenetLabel;
    private JProgressBar betoltesProgressBar;
    private JMenuItem emailMenuItem;
    private JMenu RajzNezetMenu;
    private final LinkedHashMap<String, JCheckBoxMenuItem> rajzDockMenuItems = new LinkedHashMap<>();
    private boolean rajzNezetMenuFrissitesFolyamatban = false;
    private static final String PREF_RAJZ_DOCK_LATHATO = "rajz.dock.lathato.";
    private Timer flexDockMentesTimer;
    /** Utolsó aktív rajz/falnézet Tervező – ismételt fülváltáskor könnyű dock útvonal. */
    private RajzKezeles.Tervezo utolsoRajzDockTervezo;
    private Timer emailMenuRefreshTimer;
    private boolean emailSyncFut;
    private EmailKezelo.IdleWatchHandle emailIdleWatchHandle;
    private static final Color EMAIL_MENU_ALAP_SZIN = new Color(83, 73, 67);
    private static final Color EMAIL_MENU_ELEM_ALAP_SZIN = new Color(62, 101, 128);
    private static final Color EMAIL_MENU_RIASZTAS_SZIN = new Color(185, 28, 28);
    private static final Color EMAIL_TAB_RIASZTAS_HATTER = new Color(255, 232, 232);
    
    public KezeloFelulet() {
        if (!mysql.kapcsolatElerheto()) {
            throw new Mysql.InditasiHiba(mysql.kapcsolatHiba());
        }
        // Popup menü létrehozása két menüponttal
        popupMenu = new JPopupMenu();
        JMenuItem closeOthersItem = new JMenuItem("Többi lap bezárása");
        JMenuItem closeAllItem = new JMenuItem("Összes lap bezárása");
        popupMenu.add(closeOthersItem);
        popupMenu.add(closeAllItem);
        closeOthersItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // A jobb-klikkel kiválasztott lap indexe currentTabIndex[0]
                int selectedTab = currentTabIndex[0];
                // Az összes lapot az utolsótól az elejéig töröljük, hogy az indexek ne változzanak közben
                for (int i = ValtoAblak.getTabCount() - 1; i >= 0; i--) {
                    if (i != selectedTab) {
                        ValtoAblak.removeTabAt(i);
                    }
                }
                FrissitTabKontenerLathatosag();
            }
        });

        // "Összes lap bezárása" opció action listener-je
        closeAllItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ValtoAblak.removeAll();
                FrissitTabKontenerLathatosag();
            }
        });
        
        //BetoltAblak = KisAblak;
        maybeStartUpdaterAndExit();
         try {//com.jtattoo.plaf.smart.smartl
            // Állítsd be a Synthetica Standard LAF-et
            //UIManager.setLookAndFeel("com.jtattoo.plaf.smart.SmartLookAndFeel");
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | UnsupportedLookAndFeelException ex) {
            logger.log(Level.WARNING, "Hiba a téma beállítása során.");
            ex.printStackTrace();
        }
        AppTheme.applyLookAndFeelDefaults();

        initComponents();
        AppTheme.styleFrameTree(this);
        flexDockMainPlaceholder.setOpaque(false);
        // A téma kitölti a lap-/desktop konténereket; különben eltűnik a hatter2.png a háttérben.
        TartalomTerulet.setOpaque(false);
        ValtoAblak.setOpaque(false);
        ValtoAblak.setBackground(new Color(0, 0, 0, 0));
        MozgatoFelulet.moveToBack(hatter_img);
        initBetoltesUvegPanel();
        initLocalAiApi();
        addAiBemondasMenu();
        addDokumentumAlairasMenu();
        addEmailKezeloMenu();
        addArfigyeloMenu();
        initRajzNezetMenu();
        setupFileDropOnMainWindow();
        Image img = new ImageIcon(getClass().getResource("/Kepek/Database.png")).getImage();
        this.setIconImage(img);
        AblakKozepre(this);
        FajlEllenorzes();
        mysql.ensureSzerelvenyKeretSeed();
        mysql.ensureSzekrenyEszkozSeed();
        ablakok.add(ValtoAblak);

        Atmeretez();
        if(AutoNagyAblak == 1) {
            this.dispose();
            this.setUndecorated(true);
            this.setAlwaysOnTop(true);
            this.setLocation(0, 0);
            TeljesAblakMeret(this);
            if (!inditasiBetoltes) {
                this.show();
            }
            TeljesKepernyo.setSelected(true);
            AutoteljKep.setSelected(true);
        }
        String[] FajlEleresT = System.getProperty("user.dir").split(";");
        FajlEleres = FajlEleresT[FajlEleresT.length-1];
        InidoEll();
        String uzemanyagLeker = mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='uzemanyagleker'");
        Date elozo = null;
        Date mai = null;
        Calendar DatumK = Calendar.getInstance();
        SimpleDateFormat Ma = new SimpleDateFormat("yyyy.MM.dd");
        final String DatumMa = Ma.format(DatumK.getTime());    
        try {
            elozo = new SimpleDateFormat("yyyy.MM.dd").parse(uzemanyagLeker);
            mai = new SimpleDateFormat("yyyy.MM.dd").parse(DatumMa);
        } catch (ParseException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
        long kulonbseg = 0;
        if (elozo != null && mai != null) {
            kulonbseg = mai.getTime() - elozo.getTime();
        }
        final long napok = (kulonbseg / (60 * 60 * 1000))/24;
        //new EnaploOfflineFajl();
        
        //ElolegLeker();
       

        // FlexDock (XMLPerspectivesDemo): configureDocking → setContentPane(viewport) → restoreLayout → láthatóság
        configureDocking();

        SwingUtility.centerOnScreen(this);
        kilepesCsakMegerositesUtan(this);
        setContentPane(createContentPane());
        // Alap nézetben nincs FlexDock a fában — a mentett elrendezés a rajz (p5) fül választásakor töltődik.
        FrissitTabKontenerLathatosag();
        getContentPane().revalidate();
        getContentPane().repaint();
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            JelenlegiPerspektiva = P4;
            Atmeretez();
            FrissitTabKontenerLathatosag();
        }));
        Kommunikacio = new Kommunikacio(this);
        mysql.AdatTorol("uzenetek", "");
        inditEmailMenuFigyeles();
        //NavInvoiceImporter.importInvoices(mysql);
    }

    private void initLocalAiApi() {
        try {
            mysql.initEmailTables();
            localAiApiServer = new LocalAiApiServer(mysql);
            logger.info("Publikus mobil API: https://borotakft.hu/raktar-api");
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Publikus API előkészítési hiba", ex);
        }
    }

    public LocalAiApiServer getLocalAiApiServer() {
        return localAiApiServer;
    }

    private void addAiBemondasMenu() {
        javax.swing.JMenuItem aiItem = new javax.swing.JMenuItem("AI bemondott tételek");
        aiItem.addActionListener(evt -> {
            AiBemondasLista ai = new AiBemondasLista(this);
            ai.show();
        });
        jMenu3.addSeparator();
        jMenu3.add(aiItem);
    }

    private void addDokumentumAlairasMenu() {
        javax.swing.JMenuItem alairItem = new javax.swing.JMenuItem("Dokumentum aláírása…");
        alairItem.addActionListener(evt -> {
            try {
                MunkaKezeles.DokumentumAlairas keret = new MunkaKezeles.DokumentumAlairas(this);
                keret.show();
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Dokumentum aláírás megnyitása", ex);
                InfoPanel("Nem sikerült megnyitni az ablakot: " + ex.getMessage());
            }
        });
        jMenu4.addSeparator();
        jMenu4.add(alairItem);
    }

    private void addArfigyeloMenu() {
        javax.swing.JMenuItem megnyitas = new javax.swing.JMenuItem("Árfigyelő");
        megnyitas.setFont(new java.awt.Font("Calibri Light", java.awt.Font.BOLD, BetuMeret));
        megnyitas.setForeground(new java.awt.Color(62, 101, 128));
        megnyitas.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/zone_money.png")));
        megnyitas.addActionListener(evt -> ArfigyeloAblak.megnyit(KezeloFelulet.this));
        jMenu7.add(megnyitas);
    }

    private void addEmailKezeloMenu() {
        emailMenuItem = new javax.swing.JMenuItem("E-mailek kezelése…");
        emailMenuItem.addActionListener(evt -> {
            try {
                EmailKezelo ep = new EmailKezelo(this);
                ep.show();
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "E-mail ablak", ex);
                InfoPanel("Nem sikerült megnyitni: " + ex.getMessage());
            }
        });
        jMenu4.add(emailMenuItem);
    }

    private void inditEmailMenuFigyeles() {
        frissitEmailMenuJelzes();
        inditEmailMenuSzinkron();
        inditEmailIdleFigyelo();
        emailMenuRefreshTimer = new Timer(180_000, evt -> inditEmailMenuSzinkron());
        emailMenuRefreshTimer.setRepeats(true);
        emailMenuRefreshTimer.start();
    }

    private void inditEmailIdleFigyelo() {
        if (emailIdleWatchHandle != null) {
            return;
        }
        emailIdleWatchHandle = EmailKezelo.inditEmailIdleFigyelo(this, this::inditEmailMenuSzinkron);
    }

    private void leallitEmailIdleFigyelo() {
        if (emailIdleWatchHandle == null) {
            return;
        }
        emailIdleWatchHandle.stop();
        emailIdleWatchHandle = null;
    }

    private void inditEmailMenuSzinkron() {
        if (emailSyncFut) {
            return;
        }
        emailSyncFut = true;
        EmailKezelo.inditHatterEmailSzinkron(this, () -> {
            emailSyncFut = false;
            frissitEmailMenuJelzes();
            frissitNyitottEmailAblakok();
        });
    }

    private void frissitNyitottEmailAblakok() {
        if (ValtoAblak == null) {
            return;
        }
        for (int i = 0; i < ValtoAblak.getTabCount(); i++) {
            Component comp = ValtoAblak.getComponentAt(i);
            if (comp instanceof EmailKezelo) {
                ((EmailKezelo) comp).frissitListaKivulrol();
            }
        }
    }

    public String getAktualisFelhasznaloNev() {
        if (ValtoAblak == null || ValtoAblak.getName() == null) {
            return "";
        }
        return ValtoAblak.getName().trim();
    }

    public void frissitEmailMenuJelzes() {
        SwingUtilities.invokeLater(() -> frissitEmailMenuJelzes(EmailKezelo.lekerOlvasatlanEmailDarab(this)));
    }

    private void frissitEmailMenuJelzes(int olvasatlanDb) {
        if (emailMenuItem == null) {
            return;
        }
        if (olvasatlanDb > 0) {
            String ujEmailSzoveg = olvasatlanDb + " új e-mail";
            jMenu4.setText("<html>Munkák <font color='#b91c1c'>(" + ujEmailSzoveg + ")</font></html>");
            jMenu4.setForeground(EMAIL_MENU_RIASZTAS_SZIN);
            emailMenuItem.setText("<html>E-mailek kezelése… <font color='#b91c1c'>(" + olvasatlanDb + " új)</font></html>");
            emailMenuItem.setForeground(EMAIL_MENU_RIASZTAS_SZIN);
            emailMenuItem.setToolTipText(ujEmailSzoveg + " van a bejövő levelek között.");
        } else {
            jMenu4.setText("Munkák");
            jMenu4.setForeground(EMAIL_MENU_ALAP_SZIN);
            emailMenuItem.setText("E-mailek kezelése…");
            emailMenuItem.setForeground(EMAIL_MENU_ELEM_ALAP_SZIN);
            emailMenuItem.setToolTipText(null);
        }
        frissitEmailFulJelzes(olvasatlanDb);
        if (MenuSav != null) {
            MenuSav.revalidate();
            MenuSav.repaint();
        }
    }

    private void frissitEmailFulJelzes(int olvasatlanDb) {
        if (ValtoAblak == null) {
            return;
        }
        for (int i = 0; i < ValtoAblak.getTabCount(); i++) {
            Component comp = ValtoAblak.getComponentAt(i);
            if (!(comp instanceof EmailKezelo)) {
                continue;
            }
            if (olvasatlanDb > 0) {
                ValtoAblak.setTitleAt(i, "E-mailek kezelése (" + olvasatlanDb + " új)");
                ValtoAblak.setForegroundAt(i, EMAIL_MENU_RIASZTAS_SZIN);
                ValtoAblak.setBackgroundAt(i, EMAIL_TAB_RIASZTAS_HATTER);
                ValtoAblak.setToolTipTextAt(i, olvasatlanDb + " olvasatlan e-mail érkezett.");
            } else {
                ValtoAblak.setTitleAt(i, "E-mailek kezelése");
                ValtoAblak.setForegroundAt(i, EMAIL_MENU_ELEM_ALAP_SZIN);
                ValtoAblak.setBackgroundAt(i, UIManager.getColor("TabbedPane.background"));
                ValtoAblak.setToolTipTextAt(i, null);
            }
        }
    }

    /**
     * Behúzott fájlok: táblázat a kalkulációba, egyébként másolás munkához vagy dokumentum aláírás.
     */
    private void setupFileDropOnMainWindow() {
        fajlBehuzo = new DropTargetAdapter() {
            private boolean tablazatHuzas(DropTargetDragEvent e) {
                return e.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            }

            @Override
            public void dragEnter(DropTargetDragEvent e) {
                if (tablazatHuzas(e)) {
                    e.acceptDrag(DnDConstants.ACTION_COPY);
                } else {
                    e.rejectDrag();
                }
            }

            @Override
            public void dragOver(DropTargetDragEvent e) {
                if (tablazatHuzas(e)) {
                    e.acceptDrag(DnDConstants.ACTION_COPY);
                } else {
                    e.rejectDrag();
                }
            }

            @Override
            public void drop(DropTargetDropEvent e) {
                if (!e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    e.rejectDrop();
                    return;
                }
                try {
                    e.acceptDrop(DnDConstants.ACTION_COPY);
                    Object td = e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    @SuppressWarnings("unchecked")
                    List<File> files = (List<File>) td;
                    Component cel = e.getDropTargetContext().getComponent();
                    handleDroppedFiles(files, cel);
                    e.dropComplete(true);
                } catch (Exception ex) {
                    logger.log(Level.WARNING, "Fájl behúzás", ex);
                    e.dropComplete(false);
                }
            }
        };
        setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferHandler.TransferSupport support) {
                return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            }

            @Override
            public boolean importData(TransferHandler.TransferSupport support) {
                if (!canImport(support)) {
                    return false;
                }
                try {
                    Object td = support.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    @SuppressWarnings("unchecked")
                    List<File> files = (List<File>) td;
                    KezeloFelulet.this.handleDroppedFiles(files, support.getComponent());
                    return true;
                } catch (Exception ex) {
                    logger.log(Level.WARNING, "Fájl behúzás", ex);
                    return false;
                }
            }
        });
        SwingUtilities.invokeLater(() -> telepitFajlBehuzas(this));
    }

    /**
     * A szövegmezők saját drop célpontja elnyelné a fájlt. A kalkuláció ablaka is célpont,
     * hogy a táblára ejtett fájl oda érkezzen, és ne kérdezzen kétszer.
     */
    private void telepitFajlBehuzas(Component comp) {
        if (comp instanceof JComponent && fajlCelpontLegyen(comp)) {
            JComponent jc = (JComponent) comp;
            if (!Boolean.TRUE.equals(jc.getClientProperty("fajlCelpont"))) {
                jc.setDropTarget(new DropTarget(jc, DnDConstants.ACTION_COPY, fajlBehuzo, true));
                jc.putClientProperty("fajlCelpont", Boolean.TRUE);
            }
        }
        if (comp instanceof Container) {
            Container doboz = (Container) comp;
            if (fajlFigyelt.add(doboz)) {
                doboz.addContainerListener(new ContainerAdapter() {
                    @Override
                    public void componentAdded(ContainerEvent e) {
                        telepitFajlBehuzas(e.getChild());
                    }
                });
            }
            for (Component gyerek : doboz.getComponents()) {
                telepitFajlBehuzas(gyerek);
            }
        }
    }

    private static boolean fajlCelpontLegyen(Component comp) {
        if (comp instanceof MunkaKezeles.gipszarajanlat.GipszArajanlatAblak) {
            return true;
        }
        if (!(comp instanceof JTextComponent)) {
            return false;
        }
        TransferHandler kezelo = ((JComponent) comp).getTransferHandler();
        return kezelo == null || kezelo.getClass().getName().startsWith("javax.swing.");
    }

    private void handleDroppedFiles(List<File> files, Component forras) {
        if (fajlBehuzasAktiv) {
            return;
        }
        if (files == null || files.isEmpty()) {
            return;
        }
        List<File> rendes = new ArrayList<>();
        for (File f : files) {
            if (f != null && f.isFile()) {
                rendes.add(f);
            }
        }
        if (rendes.isEmpty()) {
            InfoPanel("Nincs érvényes fájl (csak fájlok, nem mappák).");
            return;
        }
        File tablazat = null;
        for (File fajl : rendes) {
            if (tablazatFajl(fajl)) {
                tablazat = fajl;
                break;
            }
        }
        if (tablazat != null) {
            fajlBehuzasAktiv = true;
            try {
                Component szulo = behuzasSzulo(forras);
                int valasz = JOptionPane.showConfirmDialog(szulo,
                        "Megnyitja a fájlt a Kalkulációkészítésben?\n" + tablazat.getName(),
                        "Külső fájl megnyitás",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE);
                if (valasz == JOptionPane.YES_OPTION) {
                    MunkaKezeles.gipszarajanlat.GipszArajanlatAblak.megnyitKulsoFajllal(this, tablazat);
                }
            } finally {
                fajlBehuzasAktiv = false;
            }
            return;
        }
        fajlBehuzasAktiv = true;
        try {
            handleDroppedFilesEgyeb(rendes);
        } finally {
            fajlBehuzasAktiv = false;
        }
    }

    private static boolean tablazatFajl(File fajl) {
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        return nev.endsWith(".xlsx") || nev.endsWith(".xls") || nev.endsWith(".csv");
    }

    private Component behuzasSzulo(Component forras) {
        if (forras instanceof java.awt.Window) {
            return forras;
        }
        if (forras != null) {
            java.awt.Window ablak = SwingUtilities.getWindowAncestor(forras);
            if (ablak != null) {
                return ablak;
            }
        }
        return this;
    }

    private void handleDroppedFilesEgyeb(List<File> rendes) {
        boolean media = fajlAlairashozNyithato(rendes.get(0));
        String[] opcio = media
                ? new String[]{"Másolás munka mappájába", "Megnyitás dokumentum aláírásban", "Rajz olvasó", "Mégse"}
                : new String[]{"Másolás munka mappájába", "Mégse"};
        int val = JOptionPane.showOptionDialog(this,
                rendes.size() + " fájl érkezett. Mit tegyünk?",
                "Behúzott fájlok",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                opcio,
                opcio[0]);
        if (!media) {
            if (val == 1 || val < 0) {
                return;
            }
            if (val == 0) {
                masolBehuzottFajlokMunkahoz(rendes);
            }
            return;
        }
        if (val == 3 || val < 0) {
            return;
        }
        if (val == 0) {
            masolBehuzottFajlokMunkahoz(rendes);
            return;
        }
        File elso = rendes.get(0);
        if (val == 1) {
            try {
                MunkaKezeles.DokumentumAlairas da = new MunkaKezeles.DokumentumAlairas(this);
                da.show();
                da.megnyitKulsoFajl(elso);
                if (rendes.size() > 1) {
                    InfoPanel("Több fájl érkezett — megnyitva: " + elso.getName() + ". A többit másolhatja munkához.");
                }
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Dokumentum aláírás behúzás", ex);
                InfoPanel("Megnyitási hiba: " + ex.getMessage());
            }
            return;
        }
        if (val == 2) {
            try {
                RajzKivalaszt rk = new RajzKivalaszt(this, 3, "");
                rk.setTervrajzUtvonal(elso.getAbsolutePath());
                rk.setSelected(true);
                rk.show();
                rk.megnyitasBehuzottFajllal();
                if (rendes.size() > 1) {
                    InfoPanel("Több fájl érkezett — megnyitva: " + elso.getName() + ". A többit másolhatja munkához.");
                }
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Rajz olvasó behúzás", ex);
                InfoPanel("Rajz olvasó megnyitási hiba: " + ex.getMessage());
            }
        }
    }

    private void masolBehuzottFajlokMunkahoz(List<File> rendes) {
        String mid = FoSzal.MunkaValasztoDialog.showDialog(this, this, "allapot='2'", "Munka — fájlok másolása");
        if (mid == null || mid.isEmpty()) {
            return;
        }
        String gyoker = FoSzal.Funkciok.munkaGyokerMappa(this, mid);
        if (gyoker == null) {
            InfoPanel("Nem sikerült a munka mappa (ellenőrizze a one_drive és munka adatokat).");
            return;
        }
        File celDir = new File(gyoker);
        try {
            if (!celDir.isDirectory()) {
                Files.createDirectories(celDir.toPath());
            }
            int ok = 0;
            for (File src : rendes) {
                File cel = ujEgyediFajl(celDir, src.getName());
                Files.copy(src.toPath(), cel.toPath(), StandardCopyOption.REPLACE_EXISTING);
                ok++;
            }
            InfoPanel(ok + " fájl bemásolva:\n" + celDir.getAbsolutePath());
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Másolás munkához", ex);
            InfoPanel("Másolási hiba: " + ex.getMessage());
        }
    }

    private static boolean fajlAlairashozNyithato(File f) {
        String n = f.getName().toLowerCase();
        return n.endsWith(".pdf") || n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
                || n.endsWith(".gif") || n.endsWith(".bmp") || n.endsWith(".tif") || n.endsWith(".tiff");
    }

    private static File ujEgyediFajl(File dir, String nev) {
        File out = new File(dir, nev);
        int i = 1;
        int dot = nev.lastIndexOf('.');
        String base = dot > 0 ? nev.substring(0, dot) : nev;
        String ext = dot > 0 ? nev.substring(dot) : "";
        while (out.exists()) {
            out = new File(dir, base + "_behuzva_" + i + ext);
            i++;
        }
        return out;
    }
    
        public JPanel createContentPane() {
        JPanel contentPane = new BackgroundPanel();
        contentPane.setLayout(new BorderLayout());
        contentPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        viewport.setOpaque(false);
        viewport.setBackground(new Color(0, 0, 0, 0));
        flexDockUiActive = false;
        contentPane.add(ValtoAblak, BorderLayout.CENTER);
        return contentPane;
    }

    /** Rajz (p5): FlexDock viewport a keretbe; {@link #ValtoAblak} a perspektíva betöltésekor kerül a main view-ba. */
    private void ensureP5DockLayout() {
        if (flexDockUiActive) {
            return;
        }
        Container cp = getContentPane();
        cp.remove(ValtoAblak);
        cp.add(viewport, BorderLayout.CENTER);
        flexDockUiActive = true;
        cp.revalidate();
        cp.repaint();
    }

    /**
     * {@link RajzKezeles.Tervezo} FlexDock init előtt hívandó: különben {@code loadPerspective(p5)} üres/nem látható viewporton fut.
     */
    public void ensureRajzDockUiAttached() {
        ensureP5DockLayout();
    }

    public boolean isFlexDockUiActive() {
        return flexDockUiActive;
    }

    /**
     * p4 egyszerű nézet után a {@link #mainView} továbbra is a {@link #flexDockMainPlaceholder}-t tartalmazhatja;
     * a {@link #ValtoAblak} a főkereten van, de {@code loadPerspective(p5)} nem mindig rakja vissza a központi dockba —
     * ilyenkor csak az eszköztárak látszanak, a rajz/fülek nem.
     */
    private void reattachValtoAblakToMainView() {
        if (mainView == null) {
            return;
        }
        if (mainView.getContentPane() != ValtoAblak) {
            mainView.setContentPane(ValtoAblak);
        }
        ValtoAblak.setVisible(true);
    }

    private boolean isValtoAblakDockedIntoViewport() {
        return ValtoAblak != null
                && viewport != null
                && SwingUtilities.isDescendingFrom(ValtoAblak, viewport);
    }

    public void ensureRajzDockViewportReady(PerspectiveManager pm) {
        reattachValtoAblakToMainView();
        frissitRajzDockPanelek();
        viewport.revalidate();
        viewport.repaint();

        if (isValtoAblakDockedIntoViewport()) {
            if (isAktivRajzTervezoFuil()) {
                SwingUtilities.invokeLater(this::alkalmazRajzDockLathatosagBeallitasok);
            }
            return;
        }

        logger.warning("[RajzDock] A ValtoAblak nincs a viewport alatt, p5 layout visszatöltése.");
        if (pm != null) {
            pm.loadPerspective("p5", (DockingPort) viewport, !vanMentettP5RajzDockElrendezes());
        }
        reattachValtoAblakToMainView();
        frissitRajzDockPanelek();
        viewport.revalidate();
        viewport.repaint();
        if (!isValtoAblakDockedIntoViewport()) {
            rebuildRajzDockLayoutManually();
        }
        logger.info("[RajzDock] viewport komponensek száma: " + viewport.getComponentCount()
                + ", docked=" + isValtoAblakDockedIntoViewport());
        if (isAktivRajzTervezoFuil()) {
            SwingUtilities.invokeLater(this::alkalmazRajzDockLathatosagBeallitasok);
        }
    }

    private void initRajzNezetMenu() {
        RajzNezetMenu = new JMenu("Nézet");
        RajzNezetMenu.setVisible(false);
        RajzNezetMenu.setFont(new Font("Arial", Font.BOLD, 12));
        RajzNezetMenu.setForeground(new Color(83, 73, 67));

        regisztralRajzDockMenuPont(ALAP_TAR_VIEW_ID, "Alap tár");
        regisztralRajzDockMenuPont(ELEM_TAR, "Elem tár");
        regisztralRajzDockMenuPont(MEGJELENITES_TAR_VIEW_ID, "Megjelenítés");
        regisztralRajzDockMenuPont("Eszköz tár", "Eszköz tár");
        regisztralRajzDockMenuPont(KEDVENCEK_TAR_VIEW_ID, "Kedvencek");

        betoltRajzDockLathatosagBeallitasok();

        RajzNezetMenu.addSeparator();
        JMenuItem osszesLathato = new JMenuItem("Összes eszköztár megjelenítése");
        osszesLathato.addActionListener(evt -> beallitRajzDockPanelekMind(true));
        RajzNezetMenu.add(osszesLathato);

        JMenuItem egyikSem = new JMenuItem("Eszköztárak elrejtése");
        egyikSem.addActionListener(evt -> beallitRajzDockPanelekMind(false));
        RajzNezetMenu.add(egyikSem);

        RajzNezetMenu.addSeparator();
        JMenuItem alapElrendezes = new JMenuItem("Alap elrendezés visszaállítása");
        alapElrendezes.addActionListener(evt -> visszaallitRajzDockAlapElrendezes());
        RajzNezetMenu.add(alapElrendezes);

        int beallitasIdx = MenuSav.getComponentCount();
        for (int i = 0; i < MenuSav.getComponentCount(); i++) {
            if (MenuSav.getComponent(i) == BeallitasokBtn) {
                beallitasIdx = i;
                break;
            }
        }
        MenuSav.add(RajzNezetMenu, beallitasIdx);
    }

    private void regisztralRajzDockMenuPont(String dockableId, String cimke) {
        JCheckBoxMenuItem item = new JCheckBoxMenuItem(cimke, true);
        item.setFont(new Font("Calibri Light", Font.PLAIN, BetuMeret));
        item.setForeground(new Color(62, 101, 128));
        item.addActionListener(evt -> {
            if (rajzNezetMenuFrissitesFolyamatban) {
                return;
            }
            alkalmazRajzDockPanelLathatosag(dockableId, item.isSelected());
            mentRajzDockLathatosagBeallitasok();
        });
        rajzDockMenuItems.put(dockableId, item);
        RajzNezetMenu.add(item);
    }

    /** Alaprajz vagy falnézet – aktív {@link RajzKezeles.Tervezo} fül eszköztárakkal. */
    private boolean isAktivRajzTervezoFuil() {
        return aktivRajzTervezo() != null;
    }

    private RajzKezeles.Tervezo aktivRajzTervezo() {
        if (ValtoAblak == null || ValtoAblak.getSelectedIndex() < 0) {
            return null;
        }
        Component c = ValtoAblak.getComponentAt(ValtoAblak.getSelectedIndex());
        if (!(c instanceof RajzKezeles.Tervezo ablak)) {
            return null;
        }
        if (ablak.Tabla == null || ablak.EszkozTarAblak == null || ablak.RajzAlapTarAblak == null) {
            return null;
        }
        return ablak;
    }

    /** Mentett p5 elrendezés (memória vagy flexdock perspektíva fájl). */
    public static boolean vanMentettP5RajzDockElrendezes() {
        PerspectiveManager pm = PerspectiveManager.getInstance();
        if (pm != null) {
            Perspective p5 = pm.getPerspective(P5);
            if (p5 != null && p5.getLayout() != null && p5.getLayout().isInitialized()) {
                return true;
            }
        }
        File f = new File(System.getProperty("user.home"), "flexdock/perspectives/" + PERSPECTIVE_FILE);
        return f.isFile() && f.length() > 200;
    }

    private void ujtemezFlexDockMentes() {
        if (!flexDockUiActive) {
            return;
        }
        if (flexDockMentesTimer != null) {
            flexDockMentesTimer.stop();
        }
        flexDockMentesTimer = new Timer(700, e -> {
            flexDockMentesTimer.stop();
            mentFlexDockAllapot();
        });
        flexDockMentesTimer.setRepeats(false);
        flexDockMentesTimer.start();
    }

    private void frissitRajzNezetMenuLathato() {
        if (RajzNezetMenu == null) {
            return;
        }
        boolean rajzMod = flexDockUiActive && isAktivRajzTervezoFuil();
        RajzNezetMenu.setVisible(rajzMod);
        RajzNezetMenu.setEnabled(rajzMod);
        if (!rajzMod) {
            return;
        }
        rajzNezetMenuFrissitesFolyamatban = true;
        try {
            for (Map.Entry<String, JCheckBoxMenuItem> bej : rajzDockMenuItems.entrySet()) {
                bej.getValue().setSelected(isRajzDockPanelMegjelenitve(bej.getKey()));
            }
        } finally {
            rajzNezetMenuFrissitesFolyamatban = false;
        }
    }

    private boolean isRajzDockPanelMegjelenitve(String dockableId) {
        if (!flexDockUiActive || dockableId == null) {
            return false;
        }
        Dockable d = DockingManager.getDockable(dockableId);
        if (d == null) {
            return false;
        }
        Component c = d.getComponent();
        return c != null && c.isShowing();
    }

    private Container atadoTartalomRajzDockhoz(String dockableId) {
        if (ELEM_TAR.equals(dockableId)) {
            return AtadoPanel;
        }
        if ("Eszköz tár".equals(dockableId)) {
            return AtadoPanel2;
        }
        if (ALAP_TAR_VIEW_ID.equals(dockableId)) {
            return AtadoPanel3;
        }
        if (MEGJELENITES_TAR_VIEW_ID.equals(dockableId)) {
            return AtadoPanel4;
        }
        if (KEDVENCEK_TAR_VIEW_ID.equals(dockableId)) {
            return AtadoPanel5;
        }
        return null;
    }

    private void alkalmazRajzDockPanelLathatosag(String dockableId, boolean lathato) {
        if (!flexDockUiActive || !isAktivRajzTervezoFuil()) {
            return;
        }
        if (lathato) {
            biztositsRajzDockPanelMegjelenitve(dockableId);
        } else {
            Dockable d = DockingManager.getDockable(dockableId);
            if (d != null) {
                DockingManager.close(d);
            }
        }
        if (viewport != null) {
            viewport.revalidate();
            viewport.repaint();
        }
    }

    /** display() + tartalom; ha a mentett layoutban nincs benne (pl. új Megjelenítés), manuálisan dokkoljuk. */
    private void biztositsRajzDockPanelMegjelenitve(String dockableId) {
        ensureRajzDockable(dockableId);
        Container tartalom = atadoTartalomRajzDockhoz(dockableId);
        if (!DockingManager.display(dockableId)) {
            Dockable cel = DockingManager.getDockable(dockableId);
            Dockable main = ensureRajzDockable(MAIN_VIEW);
            Dockable elem = ensureRajzDockable(ELEM_TAR);
            if (cel != null && main != null) {
                if (ALAP_TAR_VIEW_ID.equals(dockableId)) {
                    DockingManager.dock(cel, main, WEST_REGION, 0.065f);
                } else if (ELEM_TAR.equals(dockableId)) {
                    DockingManager.dock(cel, main, EAST_REGION, 0.1f);
                } else if (MEGJELENITES_TAR_VIEW_ID.equals(dockableId) && elem != null) {
                    DockingManager.dock(cel, elem, SOUTH_REGION, 0.28f);
                } else if ("Eszköz tár".equals(dockableId)) {
                    Dockable megj = DockingManager.getDockable(MEGJELENITES_TAR_VIEW_ID);
                    if (megj != null && isRajzDockPanelMegjelenitve(MEGJELENITES_TAR_VIEW_ID)) {
                        DockingManager.dock(cel, megj, SOUTH_REGION, 0.55f);
                    } else if (elem != null) {
                        DockingManager.dock(cel, elem, SOUTH_REGION, 0.6f);
                    }
                } else if (KEDVENCEK_TAR_VIEW_ID.equals(dockableId)) {
                    Dockable eszkoz = DockingManager.getDockable("Eszköz tár");
                    if (eszkoz != null && isRajzDockPanelMegjelenitve("Eszköz tár")) {
                        DockingManager.dock(cel, eszkoz, SOUTH_REGION, 0.35f);
                    } else if (elem != null) {
                        DockingManager.dock(cel, elem, SOUTH_REGION, 0.35f);
                    }
                }
            }
        }
        frissitRajzDockPanel(dockableId, tartalom);
    }

    private void alkalmazRajzDockLathatosagBeallitasok() {
        if (!flexDockUiActive || !isAktivRajzTervezoFuil()) {
            return;
        }
        rajzNezetMenuFrissitesFolyamatban = true;
        try {
            for (Map.Entry<String, JCheckBoxMenuItem> bej : rajzDockMenuItems.entrySet()) {
                alkalmazRajzDockPanelLathatosag(bej.getKey(), bej.getValue().isSelected());
            }
        } finally {
            rajzNezetMenuFrissitesFolyamatban = false;
        }
        frissitRajzNezetMenuLathato();
        ujtemezFlexDockMentes();
    }

    private void beallitRajzDockPanelekMind(boolean lathato) {
        rajzNezetMenuFrissitesFolyamatban = true;
        try {
            for (JCheckBoxMenuItem item : rajzDockMenuItems.values()) {
                item.setSelected(lathato);
            }
        } finally {
            rajzNezetMenuFrissitesFolyamatban = false;
        }
        alkalmazRajzDockLathatosagBeallitasok();
        mentRajzDockLathatosagBeallitasok();
    }

    private void visszaallitRajzDockAlapElrendezes() {
        if (!flexDockUiActive || !isAktivRajzTervezoFuil()) {
            return;
        }
        rebuildRajzDockLayoutManually();
        beallitRajzDockPanelekMind(true);
        mentFlexDockAllapot();
        frissitAllapotUzenet("Rajz eszköztárak: alap elrendezés visszaállítva.");
    }

    private void betoltRajzDockLathatosagBeallitasok() {
        Preferences prefs = Preferences.userNodeForPackage(KezeloFelulet.class);
        rajzNezetMenuFrissitesFolyamatban = true;
        try {
            for (Map.Entry<String, JCheckBoxMenuItem> bej : rajzDockMenuItems.entrySet()) {
                boolean alap = true;
                bej.getValue().setSelected(prefs.getBoolean(PREF_RAJZ_DOCK_LATHATO + bej.getKey(), alap));
            }
        } finally {
            rajzNezetMenuFrissitesFolyamatban = false;
        }
    }

    private void mentRajzDockLathatosagBeallitasok() {
        Preferences prefs = Preferences.userNodeForPackage(KezeloFelulet.class);
        for (Map.Entry<String, JCheckBoxMenuItem> bej : rajzDockMenuItems.entrySet()) {
            prefs.putBoolean(PREF_RAJZ_DOCK_LATHATO + bej.getKey(), bej.getValue().isSelected());
        }
    }

    private void frissitAllapotUzenet(String uzenet) {
        if (INFOTXT != null) {
            INFOTXT.setText("INFO: " + uzenet);
        }
    }

    private Dockable ensureRajzDockable(String dockableId) {
        Dockable existing = DockingManager.getDockable(dockableId);
        if (existing != null) {
            return existing;
        }
        Component created = new ViewFactory().getDockableComponent(dockableId);
        if (created instanceof Dockable dockable) {
            DockingManager.registerDockable(dockable);
            return dockable;
        }
        return DockingManager.getDockable(dockableId);
    }

    private void rebuildRajzDockLayoutManually() {
        logger.warning("[RajzDock] Perspektíva helyett kézi dock layout épül.");
        Dockable main = ensureRajzDockable(MAIN_VIEW);
        Dockable elem = ensureRajzDockable(ELEM_TAR);
        Dockable megjelenites = ensureRajzDockable(MEGJELENITES_TAR_VIEW_ID);
        Dockable eszkoz = ensureRajzDockable("Eszköz tár");
        Dockable kedvencek = ensureRajzDockable(KEDVENCEK_TAR_VIEW_ID);
        Dockable alap = ensureRajzDockable(ALAP_TAR_VIEW_ID);
        if (main == null || elem == null || megjelenites == null || eszkoz == null || kedvencek == null || alap == null) {
            logger.warning("[RajzDock] Kézi layout sikertelen: hiányzó dockable.");
            return;
        }

        viewport.clear();
        DockingManager.dock(main, (DockingPort) viewport, CENTER_REGION);
        DockingManager.dock(elem, main, EAST_REGION, .1f);
        DockingManager.dock(megjelenites, elem, SOUTH_REGION, .28f);
        DockingManager.dock(eszkoz, megjelenites, SOUTH_REGION, .55f);
        DockingManager.dock(kedvencek, eszkoz, SOUTH_REGION, .35f);
        DockingManager.dock(alap, main, WEST_REGION, .065f);

        reattachValtoAblakToMainView();
        frissitRajzDockPanelek();
        viewport.revalidate();
        viewport.repaint();
    }

    /**
     * „Kiválás”: lebegő {@link javax.swing.JInternalFrame}-ek a {@link #TartalomTerulet} desktopon jelennek meg.
     * A konstruktor {@link #setContentPane(createContentPane())} felülírja a NetBeans felületet — a {@code TartalomTerulet}
     * a régi {@link #MozgatoFelület}-tel együtt árván marad (nem a látható fában), ezért a kiválasztott rajz nem látszott.
     * Visszahelyezzük a gyökér {@link JLayeredPane}-re a tartalom terület fölé.
     */
    public void ensureFloatingDesktopVisible() {
        JLayeredPane lp = getLayeredPane();
        if (lp == null) {
            return;
        }
        if (TartalomTerulet.getParent() != lp) {
            Container old = TartalomTerulet.getParent();
            if (old != null) {
                old.remove(TartalomTerulet);
            }
            lp.add(TartalomTerulet, JLayeredPane.PALETTE_LAYER);
        }
        TartalomTerulet.setVisible(true);
        updateFloatingDesktopBounds();
    }

    /** Ha {@link #TartalomTerulet} a layered pane-en van: méret egyezzen a {@link #getContentPane()} méretével. */
    public void updateFloatingDesktopBounds() {
        JLayeredPane lp = getLayeredPane();
        if (lp == null || TartalomTerulet.getParent() != lp) {
            return;
        }
        Container cp = getContentPane();
        Point origin = SwingUtilities.convertPoint(cp, 0, 0, lp);
        TartalomTerulet.setBounds(origin.x, origin.y, cp.getWidth(), cp.getHeight());
    }

    /**
     * Tab/fül nézet előtt: eltávolítja a {@link JInternalFrame} címsorát és üres szegélyre állítja;
     * a korábbi szegélyt adja vissza — kiváláskor {@link #mdIFrameLebegore(JInternalFrame, Border, Integer)} visszaállítja.
     */
    public static Border mdIFrameKeretEltuntetTabhoz(JInternalFrame frame) {
        AppTheme.makeInternalFrameFrameless(frame);
        Border b = frame.getBorder();
        frame.setBorder(null);
        return b;
    }

    /**
     * Programon belüli lebegő MDI: {@link #ensureFloatingDesktopVisible()}, majd keret UI frissítése.
     * Tab nézetnél a címsor le volt véve ({@code setNorthPane(null)}); a lebegő nézethez a LAF
     * {@code updateUI} + {@code updateComponentTreeUI} újratelepíti a címsort, így a keret látszik
     * és a {@link JDesktopPane} alapértelmezett kezelője a címsornál fogja a húzást.
     * @param desktopChildIndex ha nem {@code null}: {@code TartalomTerulet.add(frame, DEFAULT_LAYER, index)} (régi háromparaméteres hívások)
     */
    public void mdIFrameLebegore(JInternalFrame frame, Border eredetiBorder, Integer desktopChildIndex) {
        ensureFloatingDesktopVisible();
        if (desktopChildIndex != null) {
            TartalomTerulet.add(frame, JLayeredPane.DEFAULT_LAYER, desktopChildIndex.intValue());
        } else {
            TartalomTerulet.add(frame, JLayeredPane.DEFAULT_LAYER);
        }
        try {
            frame.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "MDI lebegő megnyitás", ex);
        }
        final Border restoredBorder = eredetiBorder;
        /* Késleltetett UI: add() után a belső keret már a JDesktopPane alatt legyen, különben
         * a címsor (north pane) gyakran üres marad, és nincs mit fogni a húzáshoz. */
        SwingUtilities.invokeLater(() -> {
            try {
                if (frame.isMaximum()) {
                    frame.setMaximum(false);
                }
            } catch (PropertyVetoException ex) {
                logger.log(Level.FINE, "MDI lebegő setMaximum(false)", ex);
            }
            frame.updateUI();
            SwingUtilities.updateComponentTreeUI(frame);
            if (restoredBorder != null) {
                frame.setBorder(restoredBorder);
            }
            frame.revalidate();
            frame.repaint();
            TartalomTerulet.revalidate();
            TartalomTerulet.repaint();
            FrissitTabKontenerLathatosag();
        });
    }

    /** Kétparaméteres {@link javax.swing.JDesktopPane#add(java.awt.Component, Object)} – FlexDock után is. */
    public void mdIFrameLebegore(JInternalFrame frame, Border eredetiBorder) {
        mdIFrameLebegore(frame, eredetiBorder, null);
    }

    /** Vissza alap nézethez: FlexDock kikerül, {@link #ValtoAblak} közvetlenül a háttérpanelen. */
    private void ensureP4SimpleLayout() {
        if (!flexDockUiActive) {
            return;
        }
        mentAlapTarSzelAranySzinkron();
        mentElemTarSzelAranySzinkron();
        try {
            if (mainView != null) {
                mainView.setContentPane(flexDockMainPlaceholder);
            }
        } catch (RuntimeException ex) {
            logger.log(Level.FINE, "mainView placeholder", ex);
        }
        Container cp = getContentPane();
        cp.remove(viewport);
        cp.add(ValtoAblak, BorderLayout.CENTER);
        flexDockUiActive = false;
        // NE loadPerspective(p4): a mentett p4 gyakran üres Layout (<DockingPortNode/>) — eltünteti a tartalmat.
        PerspectiveManager.getInstance().setCurrentPerspective(P4, false);
        ValtoAblak.setVisible(true);
        cp.revalidate();
        cp.repaint();
        SwingUtilities.invokeLater(() -> {
            Atmeretez();
            getContentPane().revalidate();
            repaint();
        });
    }

    public JPanel createContentPane2() {
        JPanel contentPane = new JPanel();
        
        contentPane.setLayout(new BorderLayout());
        contentPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        //tworzymy glowny view port do dokowania
        Viewport viewport = new Viewport();
        viewport.setOpaque(false);
        viewport.setBackground(new Color(0, 0, 0, 0)); // Teljesen átlátszó háttér

        
        
        contentPane.add(viewport, BorderLayout.CENTER);
        //viewport.add(hatter_img);
        return contentPane;
    }

    private JPanel createContentPane3() {
        JPanel contentPane = new JPanel(new BorderLayout());
        contentPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        Viewport viewport = new Viewport();
        contentPane.add(viewport, BorderLayout.CENTER);
        return contentPane;
    }


    public static void configureDocking() {
        // setup the DockingManager to work with our application
        DockingManager.setDockableFactory(new ViewFactory());
        DockingManager.setFloatingEnabled(true);

        // configure the perspective manager
        PerspectiveManager.setFactory(new DemoPerspectiveFactory2());
        // Ha true: induláskor visszajönnek lebegő/teljes dockablakok (pl. eszköztár), ha előzőleg rajz nézetben léptél ki.
        PerspectiveManager.setRestoreFloatingOnLoad(false);
        PerspectiveManager mgr = PerspectiveManager.getInstance();
        mgr.setCurrentPerspective(P4, true);

        // load any previously persisted layouts
        PersistenceHandler persister = FilePersistenceHandler.createDefault(PERSPECTIVE_FILE);
        PerspectiveManager.setPersistenceHandler(persister);
        try {
            DockingManager.loadLayoutModel();
        } catch(IOException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        } catch (PersistenceException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
        EnsureP5Registered();
        // remember to store on shutdown
        DockingManager.setAutoPersist(true);
    }

    /**
     * FlexDock mentés: a {@link #PERSPECTIVE_FILE} főleg a {@link PerspectiveManager#store()} által íródik
     * (osztók, dock méretek); a {@link DockingManager#storeLayoutModel()} a modellréteget is szinkronizálhatja.
     */
    public void mentFlexDockAllapot() {
        try {
            if (PerspectiveManager.getInstance().store()) {
                logger.fine("FlexDock perspektíva fájl mentve.");
            }
        } catch (IOException | PersistenceException ex) {
            logger.log(Level.WARNING, "FlexDock perspektíva mentése sikertelen.", ex);
        }
        try {
            DockingManager.storeLayoutModel();
        } catch (IOException | PersistenceException ex) {
            logger.log(Level.WARNING, "FlexDock layout modell mentése sikertelen.", ex);
        }
    }

    /**
     * Ugyanaz a felosztás-geometria, mint {@link org.flexdock.util.DockingUtility#setSplitProportion(Dockable, float)}:
     * a {@link Dockable} szülő {@link DockingPort}-jának {@link JSplitPane} választója balról (0–1).
     */
    private float readDividerProportionForDockable(Dockable d) {
        if (d == null) {
            return -1f;
        }
        Component comp = d.getComponent();
        if (comp == null) {
            return -1f;
        }
        Container parent = comp.getParent();
        if (parent instanceof JTabbedPane) {
            parent = parent.getParent();
        }
        if (!(parent instanceof DockingPort)) {
            return -1f;
        }
        Container grandParent = parent.getParent();
        if (!(grandParent instanceof JSplitPane)) {
            return -1f;
        }
        return SwingUtility.getDividerProportion((JSplitPane) grandParent);
    }

    /**
     * Az „Elem tár” dock a jobb oszlopban van; felette gyakran egy VÍSZSZINTES {@link JSplitPane} választja el a középső
     * rajzot a jobb oszloptól. A FlexDock közvetlen szülője viszont tipikusan egy FÜGGŐLEGES split (Elem vs Eszköz tár) —
     * ezért a sima {@link #readDividerProportionForDockable} rossz osztót olvasna.
     */
    private JSplitPane findHorizontalSplitForEastColumn(Dockable eastDockable) {
        Component leaf = eastDockable != null ? eastDockable.getComponent() : null;
        if (leaf == null) {
            return null;
        }
        for (Container walk = leaf.getParent(); walk != null; walk = walk.getParent()) {
            if (!(walk instanceof JSplitPane)) {
                continue;
            }
            JSplitPane sp = (JSplitPane) walk;
            if (sp.getOrientation() != JSplitPane.HORIZONTAL_SPLIT) {
                continue;
            }
            Component right = sp.getRightComponent();
            if (right != null && SwingUtilities.isDescendingFrom(leaf, right)) {
                return sp;
            }
        }
        return null;
    }

    private float readEastColumnDividerProportion(Dockable eastDockable) {
        JSplitPane sp = findHorizontalSplitForEastColumn(eastDockable);
        if (sp == null) {
            return -1f;
        }
        return SwingUtility.getDividerProportion(sp);
    }

    private static float clampAlapSplit(float p) {
        return Math.min(0.55f, Math.max(0.06f, p));
    }

    /** Jobb oszlop: keskeny oszlop → választó nagy arány (kb. 0,85–0,98). */
    private static float clampElemSplit(float p) {
        return Math.min(0.995f, Math.max(0.35f, p));
    }

    /** Mentés rajznézetből kilépés előtt – amíg még látszik a dock fa. */
    private void mentAlapTarSzelAranySzinkron() {
        Preferences prefs = Preferences.userNodeForPackage(KezeloFelulet.class);
        Dockable d = DockingManager.getDockable(ALAP_TAR_VIEW_ID);
        float p = readDividerProportionForDockable(d);
        if (p >= 0f && !Float.isNaN(p)) {
            prefs.putFloat(PREF_ALAP_TAR_SPLIT_PROPORTION, clampAlapSplit(p));
            return;
        }
        if (!(d instanceof Component)) {
            return;
        }
        Component c = (Component) d;
        if (c.getWidth() < 24 || viewport.getWidth() < 48) {
            return;
        }
        float ratio = (float) c.getWidth() / (float) Math.max(1, viewport.getWidth());
        prefs.putFloat(PREF_ALAP_TAR_SPLIT_PROPORTION, clampAlapSplit(ratio));
    }

    private void mentElemTarSzelAranySzinkron() {
        Preferences prefs = Preferences.userNodeForPackage(KezeloFelulet.class);
        Dockable d = DockingManager.getDockable(ELEM_TAR);
        float p = readEastColumnDividerProportion(d);
        if (p >= 0f && !Float.isNaN(p)) {
            prefs.putFloat(PREF_ELEM_TAR_SPLIT_PROPORTION, clampElemSplit(p));
            return;
        }
        if (!(d instanceof Component)) {
            return;
        }
        Component c = (Component) d;
        if (c.getWidth() < 24 || viewport.getWidth() < 48) {
            return;
        }
        float ratio = (float) c.getWidth() / (float) Math.max(1, viewport.getWidth());
        float guess = ratio <= 0.48f ? (1f - ratio) : ratio;
        prefs.putFloat(PREF_ELEM_TAR_SPLIT_PROPORTION, clampElemSplit(guess));
    }

    private void applyRajzDockSplitProportionsFromPrefsOnce() {
        Preferences prefs = Preferences.userNodeForPackage(KezeloFelulet.class);
        float alap = prefs.getFloat(PREF_ALAP_TAR_SPLIT_PROPORTION, Float.NaN);
        if (Float.isNaN(alap)) {
            alap = prefs.getFloat(PREF_ALAP_TAR_VIEWPORT_ARANY, 0.065f);
        }
        alap = clampAlapSplit(alap);

        float elem = prefs.getFloat(PREF_ELEM_TAR_SPLIT_PROPORTION, Float.NaN);
        if (Float.isNaN(elem)) {
            float leg = prefs.getFloat(PREF_ELEM_TAR_VIEWPORT_ARANY, 0.10f);
            elem = leg <= 0.48f ? (1f - leg) : leg;
        }
        elem = clampElemSplit(elem);

        Dockable dAlap = DockingManager.getDockable(ALAP_TAR_VIEW_ID);
        if (dAlap != null) {
            try {
                DockingManager.setSplitProportion(dAlap, alap);
            } catch (RuntimeException ex) {
                logger.log(Level.FINE, "Alap tár osztó arány beállítása sikertelen.", ex);
            }
        }
        Dockable dElem = DockingManager.getDockable(ELEM_TAR);
        if (dElem != null) {
            try {
                JSplitPane eastHoriz = findHorizontalSplitForEastColumn(dElem);
                if (eastHoriz != null) {
                    SwingUtility.setSplitDivider(eastHoriz, elem);
                } else {
                    DockingManager.setSplitProportion(dElem, elem);
                }
            } catch (RuntimeException ex) {
                logger.log(Level.FINE, "Elem tár osztó arány beállítása sikertelen.", ex);
            }
        }
        viewport.revalidate();
        viewport.repaint();
    }

    /**
     * Többszöri alkalmazás: a {@code loadPerspective(p5)} és az XML-ből visszatöltött osztók néha felülírják az első
     * {@link DockingManager#setSplitProportion} hívást (még 0×0 méretnél is).
     */
    private void scheduleRajzDockSplitProportionsFromPrefs() {
        int[] delaysMs = { 0, 80, 200, 450 };
        for (int delay : delaysMs) {
            Timer t = new Timer(delay, e -> {
                ((Timer) e.getSource()).stop();
                applyRajzDockSplitProportionsFromPrefsOnce();
            });
            t.setRepeats(false);
            t.start();
        }
        Timer persist = new Timer(480, e -> {
            ((Timer) e.getSource()).stop();
            applyRajzDockSplitProportionsFromPrefsOnce();
            mentFlexDockAllapot();
        });
        persist.setRepeats(false);
        persist.start();
    }

    /**
     * Visszaállítja a bal „ALAP TÁR” és a jobb „Elem tár” közötti {@link JSplitPane} választókat a mentett arányok szerint.
     */
    public void alkalmazMentettAlapTarSzelArany() {
        SwingUtilities.invokeLater(this::scheduleRajzDockSplitProportionsFromPrefs);
    }


    public static void EnsureP5Registered() {
        PerspectiveManager pm = PerspectiveManager.getInstance();
        if (pm.getPerspective(P5) == null) {
            logger.info("[EnsureP5Registered] P5 még nincs, factory-ból létrehozzuk");
            Perspective p5 = new DemoPerspectiveFactory2().getPerspective(P5);
            if (p5 != null) {
                pm.add(p5);
                logger.info("[EnsureP5Registered] P5 hozzáadva");
            } else {
                logger.info("[EnsureP5Registered] Factory null-t adott vissza P5-re!");
            }
        } else {
            logger.info("[EnsureP5Registered] P5 már regisztrált");
        }
    }

    private static class DemoPerspectiveFactory2 implements PerspectiveFactory {

        @Override
        public Perspective getPerspective(String persistentId) {
            logger.info("Getperspective betöltődik (id=" + persistentId + ")\r\n");
            if(P4.equals(persistentId)) {
                return createPerspective1();
            }
            if(P5.equals(persistentId)) {
                return createPerspective2();
            }
            if(P6.equals(persistentId)) {
                return createPerspective3();
            }
            return null;
        }
        

        private Perspective createPerspective1() {
            Perspective perspective = new Perspective(P4, "Perspective1");
            LayoutSequence sequence = perspective.getInitialSequence(true);

            sequence.add(MAIN_VIEW);
            logger.info("P4 betöltődik\r\n");
            //sequence.add(BIRD_VIEW, MAIN_VIEW, WEST_REGION, .1f);
            /*sequence.add(MESSAGE_VIEW, MAIN_VIEW, WEST_REGION, .3f);
            sequence.add(PROBLEM_VIEW, MESSAGE_VIEW);
            sequence.add(CONSOLE_VIEW, MESSAGE_VIEW);*/

            return perspective;
        }

        private Perspective createPerspective2() {
            Perspective perspective = new Perspective(P5, "Perspective2");
            LayoutSequence sequence = perspective.getInitialSequence(true);

            sequence.add(MAIN_VIEW);
            sequence.add(ELEM_TAR, MAIN_VIEW, EAST_REGION, .1f);
            sequence.add(MEGJELENITES_TAR_VIEW_ID, ELEM_TAR, SOUTH_REGION, .28f);
            sequence.add("Eszköz tár", MEGJELENITES_TAR_VIEW_ID, SOUTH_REGION, .55f);
            sequence.add(KEDVENCEK_TAR_VIEW_ID, "Eszköz tár", SOUTH_REGION, .35f);
            sequence.add(ALAP_TAR_VIEW_ID, MAIN_VIEW, WEST_REGION, .065f);
            logger.info("P5 betöltődik\r\n");
            /*sequence.add(MESSAGE_VIEW, BIRD_VIEW, SOUTH_REGION, .5f);
            sequence.add(PROBLEM_VIEW, MESSAGE_VIEW);
            sequence.add(CONSOLE_VIEW, MESSAGE_VIEW, EAST_REGION, .5f);*/

            return perspective;
        }

        private Perspective createPerspective3() {
            Perspective perspective = new Perspective(P6, "Perspective3");

            return perspective;
        }
    }

    private static class ViewFactory extends DockableFactory.Stub {

        @Override
        public Component getDockableComponent(String dockableId) {
            logger.info("[ViewFactory] getDockableComponent kérés: " + dockableId);
            if(MAIN_VIEW.equals(dockableId)) {
                return createMainView();
            }
            if(ELEM_TAR.equals(dockableId)) {
                return createView(ELEM_TAR, "Elem tár", "birdView001.png");
            }
            if("Eszköz tár".equals(dockableId)) {
                return createView("Eszköz tár", "Eszköz tár", "msgLog001.png");
            }
            if(MEGJELENITES_TAR_VIEW_ID.equals(dockableId)) {
                return createView(MEGJELENITES_TAR_VIEW_ID, "Megjelenítés", "birdView001.png");
            }
            if(KEDVENCEK_TAR_VIEW_ID.equals(dockableId)) {
                return createView(KEDVENCEK_TAR_VIEW_ID, "Kedvencek", "birdView001.png");
            }
            if(ALAP_TAR_VIEW_ID.equals(dockableId)) {
                return createView(ALAP_TAR_VIEW_ID, "A", "birdView001.png");
            }
            if(PROBLEM_VIEW.equals(dockableId)) {
                return createView(PROBLEM_VIEW, "Problems", "problems001.png");
            }
            if(CONSOLE_VIEW.equals(dockableId)) {
                return createView(CONSOLE_VIEW, "Console", "console001.png");
            }
            logger.info("[ViewFactory] Ismeretlen ID: " + dockableId);
            return null;
        }

        public static View createMainView() {
            mainView = new View(MAIN_VIEW, null, null);
            mainView.setOpaque(false);
            mainView.setBackground(Color.RED);
            mainView.setTitlebar(null);
            mainView.setContentPane(ValtoAblak);
            logger.info("Main view betöltődik\r\n");
            return mainView;
        }

        /** Rajz megnyitásáig az AtadoPanel* null; a mentett p5 layout restoreLayout() mégis ezeket a view-kat kéri. */
        private static Container atadoVagyUres(Container c) {
            if (c != null) {
                return c;
            }
            JPanel ures = new JPanel();
            ures.setOpaque(false);
            return ures;
        }

        private View createView(String id, String text, String iconName) {
            logger.info("View betöltődik\r\n");
            View view = new View(id, text);
            view.addAction(DockingConstants.CLOSE_ACTION);
            view.addAction(DockingConstants.PIN_ACTION);

            if(id.equals(ELEM_TAR)) {
                view.setContentPane(atadoVagyUres(AtadoPanel));
                // Ne állíts preferred/max méretet: a FlexDock az osztóvonallal tárolja a szélességet;
                // a fix 20×20 / 5×5 korábban felülírta a mentett elrendezést lapváltás és indulás után is.
                view.setMinimumSize(new Dimension(48, 48));
            }
            else if(id.equals("Eszköz tár")) {
                view.setContentPane(atadoVagyUres(AtadoPanel2));
            }
            else if (id.equals(MEGJELENITES_TAR_VIEW_ID)) {
                view.setContentPane(atadoVagyUres(AtadoPanel4));
                view.setMinimumSize(new Dimension(48, 48));
            }
            else if (id.equals(KEDVENCEK_TAR_VIEW_ID)) {
                view.setContentPane(atadoVagyUres(AtadoPanel5));
                view.setMinimumSize(new Dimension(48, 48));
            }
            else if (id.equals(ALAP_TAR_VIEW_ID)) {
                view.setContentPane(atadoVagyUres(AtadoPanel3));
                view.setMinimumSize(new Dimension(48, 48));
            }

            view.setOpaque(false);
            view.setBackground(new Color(0,0,0,0));
            return view;
        }
    }
    
    public static String NevAlakit(String Nev) {
        return Nev == null ? null
            : Normalizer.normalize(Nev, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
    
    public void MappaEll() {
        String dokumentumok = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat\\dokumentumok.vallalat";
        
        File adat_file = new File(dokumentumok);
        if (adat_file.exists() != false) {
            try {
                StringBuilder text = new StringBuilder();
                Scanner scanner = new Scanner(new FileInputStream(dokumentumok), "UTF-8");
                try {
                    text.append(scanner.nextLine());
                    one_drive = text.toString();
                    if(one_drive.equals("Nincs")) {
                        Informacio("Nincs hozzárendelt google drive, a fájl szinkronizáció nem működik!");
                    }
                }
                finally{
                    scanner.close();
                }
            }
            catch (FileNotFoundException ex) {
                Logger.getLogger(RendszerB.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        else {
            RendszerB RendszerB = new RendszerB(this);
            RendszerB.show();
            Informacio("Nem létezik a dokumentumok.vallalat fájl!");
        }
        syncMobilePlanIconsBackground();
    }

    /** Villamos_icon → borotakft.hu/raktar-api/plan_icons (Android rajznéző). */
    private void syncMobilePlanIconsBackground() {
        String base = one_drive == null ? "" : one_drive.trim();
        if (base.isEmpty() || "Nincs".equalsIgnoreCase(base)) {
            return;
        }
        if (!base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "\\";
        }
        final File iconDir = new File(base + "Kepek\\Villamos_icon");
        new Thread(() -> {
            int n = MobileIconSync.syncFolder(iconDir);
            if (n > 0) {
                logger.info("Mobil rajz ikon szinkron: " + n + " fájl");
            }
        }, "mobile-plan-icon-sync").start();
    }
    
    public void Informacio(String tartalom) {
        JelzoAblak ablak = new JelzoAblak("<html><div align='center'>"+tartalom+"</div></html>");
        ablak.setVisible(true);
        DockingManager.registerDockable(ablak);
        ablak.revalidate();
        ablak.repaint();
    }
    
    public void InditoFajl() {    
        String script = "Set sh = CreateObject(\"WScript.Shell\")"
        + "\nSet shortcut = sh.CreateShortcut(\""+System.getProperty("user.home")+"/Start Menu/Programs/Startup/Vallalat.lnk\")"
        + "\nshortcut.TargetPath = \""+FajlEleres+"/Vallalat.jar\""
        + "\nshortcut.Save";

        File file = new File("C:\\temp\\link.vbs");
        if (file.exists() == false) {
            try {
                file.createNewFile();
            } catch (IOException ex) {
                Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        FileOutputStream fo;
        try {
            fo = new FileOutputStream(file);
            try {
                fo.write(script.getBytes());
                fo.close();
            } catch (IOException ex) {
                Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex);
            }
            finally {
                            try {
                                Runtime.getRuntime().exec("wscript.exe " + one_drive + "link.vbs" );
                            } catch (IOException ex) {
                                Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex);
                            }
            }
        } catch (FileNotFoundException ex) {
            Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    public static void MappaTorles(File folder) {
        File[] files = folder.listFiles();
        if(files!=null) { //some JVMs return null for empty dirs
            for(File f: files) {
                if(f.isDirectory()) {
                    MappaTorles(f);
                } else {
                    f.delete();
                }
            }
        }
        folder.delete();
    }
    
    public void TeljesKepernyoKi() {
                try {
                Writer out = new OutputStreamWriter(new FileOutputStream(adatok_eleres), "UTF-8");
                try {
                  out.write("0");
                }
                finally {
                  out.close();
                }
            } catch (IOException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
    }
    
    void TeljesKepernyoBe() {
        try {
                Writer out = new OutputStreamWriter(new FileOutputStream(adatok_eleres), "UTF-8");
                try {
                  out.write("1");
                }
                finally {
                  out.close();
                }
            } catch (IOException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
    }
    
    void BeallitasokOlvas() throws IOException {
        StringBuilder text = new StringBuilder();
        Scanner scanner = new Scanner(new FileInputStream(adatok_eleres), "UTF-8");
        try {
            text.append(scanner.nextLine());
        }
        finally{
            scanner.close();
        }
        AutoNagyAblak = Funkciok.SzovegSzamma(text.toString());
    }
    
    public void InidoEll() {
        File InditoLink = new File(System.getProperty("user.home")+"/Start Menu/Programs/Startup/Vallalat.lnk");
        if (InditoLink.exists() == true) {
            AutoInditas = 1;
            AutoProgramIndit.setSelected(true);
        }
    }
    
    public void FajlEllenorzes() {
        File Fotemp_mappa = new File("C:\\temp");
        if (Fotemp_mappa.exists() == false) {
            Fotemp_mappa.mkdirs();
        }
        File Fomysql_mappa = new File("C:\\temp\\mysql");
        if (Fomysql_mappa.exists() == true) {
            MappaTorles(Fomysql_mappa);
        }
        if (Fomysql_mappa.exists() == false) {
            Fomysql_mappa.mkdirs();
        }
        File temp_mappa = new File(temp_eleres);
        if (temp_mappa.exists() == false) {
            temp_mappa.mkdirs();
        }
        File adat_file = new File(adatok_eleres);
        if (adat_file.exists() == false) {
            try {
                adat_file.createNewFile();
                Writer out = new OutputStreamWriter(new FileOutputStream(adatok_eleres), "UTF-8");
                try {
                  out.write("0");
                }
                finally {
                  out.close();
                }
            } catch (IOException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }
    
    public void InfoPanel(String Tartalom) {
        Informacio(Tartalom);
    }
    
    public void AblakFrissit(String ablak) {
        // Frissítés a TartalomTeruletben lévő JInternalFrame-eknél
        for (javax.swing.JInternalFrame frame : TartalomTerulet.getAllFrames()) {
            if (frame.getName() != null && frame.getName().equals(ablak)) {
                try {
                    java.lang.reflect.Method method = frame.getClass().getMethod("AblakFrissit");
                    method.invoke(frame);
                } catch (SecurityException | NoSuchMethodException | IllegalAccessException | IllegalArgumentException | java.lang.reflect.InvocationTargetException ex) {
                    logger.log(Level.SEVERE, "Hiba történt", ex);
                }
            }
        }
        // Frissítés a ValtoAblak tab komponenseinél
        for (int i = 0; i < ValtoAblak.getTabCount(); i++) {
            Component comp = ValtoAblak.getComponentAt(i);
            if (comp.getName() != null && comp.getName().equals(ablak)) {
                try {
                    java.lang.reflect.Method method = comp.getClass().getMethod("AblakFrissit");
                    method.invoke(comp);
                } catch (SecurityException | NoSuchMethodException | IllegalAccessException | IllegalArgumentException | java.lang.reflect.InvocationTargetException ex) {
                    logger.log(Level.SEVERE, "Hiba történt", ex);
                }
            }
        }
        // Frissítés a megjelenő JDialog-oknál
        for (java.awt.Window w : java.awt.Window.getWindows()) {
            if (w instanceof javax.swing.JDialog) {
                javax.swing.JDialog dialog = (javax.swing.JDialog) w;
                //System.out.print("Ablak neve: " + dialog.getName() + " - " + ablak + "\r\n");
                if (dialog.getName() != null && dialog.getName().equals(ablak)) {
                    //System.out.print("lefut");
                    try {
                        java.lang.reflect.Method method = dialog.getClass().getMethod("AblakFrissit");
                        method.invoke(dialog);
                    } catch (SecurityException | NoSuchMethodException | IllegalAccessException | IllegalArgumentException | java.lang.reflect.InvocationTargetException ex) {
                        logger.log(Level.SEVERE, "Hiba történt", ex);
                    }
                }
            }
        }
        if (!Frissites) {
            Kommunikacio.UzenetKuldes("AblakFrissit;"+ablak);
        }
    }

    
    public void AblakFrissit(String ablak, int Tipus, String Adat, String Adat1) {
        /*if(Szerver == 1 && Frissites == 0) {
            SzOldal.UzenetKlienseknek("AblakFrissit," + ablak + ","+Tipus+","+Adat+","+Adat1);
        }
        else if(Szerver == 0 && Frissites == 0) {
            try {
                KOldal.send("AblakFrissit," + ablak + ","+Tipus+","+Adat+","+Adat1);
            } catch (IOException ex) {
                Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex);
            }
        }*/
        
        for(int a = 0; a < TartalomTerulet.getAllFrames().length; a++) {
            if(TartalomTerulet.getAllFrames()[a].getName().equals(ablak)) {
                if(ablak.equals("UjTermek")) {
                    UjTermek Fablak = (UjTermek) TartalomTerulet.getAllFrames()[a];
                    Fablak.AblakFrissit(Tipus, Adat, Adat1);
                }
            }
        }
        for(int a = 0; a < ValtoAblak.getTabCount(); a++) {
            if(ValtoAblak.getComponentAt(a).getName().equals(ablak)) {
                if(ablak.equals("UjTermek")) {
                    UjTermek Fablak = (UjTermek) ValtoAblak.getComponentAt(a);
                    Fablak.AblakFrissit(Tipus, Adat, Adat1);
                }
            }
        }
        if (!Frissites) {
            Kommunikacio.UzenetKuldes("AblakFrissit;"+ablak+";"+Tipus+";"+Adat+";"+Adat1);
        }
        Frissites = false;
    }
    
    /** Minden nyitott {@link EszkozLista} ablak fa-listájának újratöltése (MDI + fül). */
    public void frissitOsszesEszkozLista(int tipus) {
        for (javax.swing.JInternalFrame frame : TartalomTerulet.getAllFrames()) {
            if (frame instanceof EszkozLista lista) {
                lista.AblakFrissit(tipus);
            }
        }
        for (int i = 0; i < ValtoAblak.getTabCount(); i++) {
            java.awt.Component comp = ValtoAblak.getComponentAt(i);
            if (comp instanceof EszkozLista lista) {
                lista.AblakFrissit(tipus);
            }
        }
    }

    public void AblakFrissit(String ablak, int Tipus) {
        if ("EszkozLista".equals(ablak)) {
            frissitOsszesEszkozLista(Tipus);
            if (!Frissites) {
                Kommunikacio.UzenetKuldes("AblakFrissit;" + ablak + ";" + Tipus);
            }
            Frissites = false;
            return;
        }
        for(int a = 0; a < TartalomTerulet.getAllFrames().length; a++) {
            javax.swing.JInternalFrame frame = TartalomTerulet.getAllFrames()[a];
            String frameName = frame.getName();
            logger.info("Ablak: " + frameName + " - " + ablak + "\r\n");
            if(ablak.equals(frameName)) {
                java.lang.reflect.Method method = null;
                Object obj = frame;
                try {
                    method = obj.getClass().getMethod("AblakFrissit", int.class);
                    if (method != null) {
                        method.invoke(obj, Tipus);
                    }
                } catch (SecurityException | NoSuchMethodException | IllegalAccessException
                        | IllegalArgumentException | java.lang.reflect.InvocationTargetException e) {
                    logger.log(Level.SEVERE, "AblakFrissit hiba: " + ablak, e);
                }
            }
        }
        for (int a = 0; a < ValtoAblak.getTabCount(); a++) {
            java.awt.Component comp = ValtoAblak.getComponentAt(a);
            String compName = comp.getName();
            logger.info("Ablak: " + compName + " - " + ablak + "\r\n");
            if (ablak.equals(compName)) {
                java.lang.reflect.Method method = null;
                try {
                    method = comp.getClass().getMethod("AblakFrissit", int.class);
                    if (method != null) {
                        method.invoke(comp, Tipus);
                    }
                } catch (SecurityException | NoSuchMethodException | IllegalAccessException
                        | IllegalArgumentException | java.lang.reflect.InvocationTargetException e) {
                    logger.log(Level.SEVERE, "AblakFrissit hiba (fül): " + ablak, e);
                }
            }
        }
        if (!Frissites) {
            Kommunikacio.UzenetKuldes("AblakFrissit;" + ablak + ";" + Tipus);
        }
        Frissites = false;
    }
    
    public static void FajlMasolas(File source, File dest) throws IOException {
    InputStream is = null;
    OutputStream os = null;
    try {
        is = new FileInputStream(source);
        os = new FileOutputStream(dest);
        byte[] buffer = new byte[1024];
        int length;
        while ((length = is.read(buffer)) > 0) {
            os.write(buffer, 0, length);
        }
    } finally {
        if (is != null) {
            is.close();
        }
        if (os != null) {
            os.close();
        }
    }
}
    
    public static void AblakKozepre(JFrame ablak) {
        Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();

        int w = ablak.getSize().width;
        int h = ablak.getSize().height;

        int x = (dim.width - w) / 2;
        int y = (dim.height - h) / 2;

        ablak.setLocation(x, (y - (int) (y * 0.6)));
    }
    
    public BigDecimal tizedesjegy(BigDecimal szam) {
        
        double visszater = szam.doubleValue();
        String szamAlakitt = String.valueOf(szam);
        if(szamAlakitt.indexOf(".") != -1)
        {
            int utolsoKarakter = 0;
            if((szamAlakitt.length() - szamAlakitt.indexOf(".")) > 4) {
                utolsoKarakter = szamAlakitt.indexOf(".")+4;
            }
            else
         
{
                utolsoKarakter = szamAlakitt.length();
            }
            szamAlakitt = szamAlakitt.substring(0,szamAlakitt.indexOf(".")) + szamAlakitt.substring(szamAlakitt.indexOf("."),utolsoKarakter);
            visszater = Funkciok.SzovegDoublera(szamAlakitt);
            
        }
        return BigDecimal.valueOf(visszater);
    }
    
    public double tizedesjegyD(double szam) {
        
        double visszater = szam;
        String szamAlakitt = String.valueOf(szam);
        if(szamAlakitt.indexOf(".") != -1)
        {
            int utolsoKarakter = 0;
            if((szamAlakitt.length() - szamAlakitt.indexOf(".")) > 4) {
                utolsoKarakter = szamAlakitt.indexOf(".")+4;
            }
            else
            {
                utolsoKarakter = szamAlakitt.length();
            }
            szamAlakitt = szamAlakitt.substring(0,szamAlakitt.indexOf(".")) + szamAlakitt.substring(szamAlakitt.indexOf("."),utolsoKarakter);
            visszater = Funkciok.SzovegDoublera(szamAlakitt);
            
        }
        return visszater;
    }
    
    public void TeljesAblakMeret(JFrame ablak) {
        Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();

        int x = dim.width;
        int y = dim.height;

        ablak.setSize(x, y);
        MozgatoFelulet.setSize(x,y);
        hatter_img.setBounds(0, 0, x, y);
        TartalomTerulet.setSize(x-16,y-25);
        ValtoAblak.setSize(x-14,ValtoAblak.getHeight());
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        MozgatoFelulet = new javax.swing.JLayeredPane();
        TartalomTerulet = new javax.swing.JDesktopPane();
        ValtoAblak = new javax.swing.JTabbedPane();
        INFOTXT = new javax.swing.JLabel();
        hatter_img = new Hatterkep();
        MenuSav = new javax.swing.JMenuBar();
        FajlMenu = new javax.swing.JMenu();
        TeljesKepernyo = new javax.swing.JCheckBoxMenuItem();
        FiokValtas = new javax.swing.JMenuItem();
        Kilepes = new javax.swing.JMenuItem();
        TermekekMenu = new javax.swing.JMenu();
        TermekekListaja = new javax.swing.JMenuItem();
        UjTermekMenu = new javax.swing.JMenuItem();
        EszkozokListaja = new javax.swing.JMenuItem();
        UjEszkozMenu = new javax.swing.JMenuItem();
        jSeparator1 = new javax.swing.JPopupMenu.Separator();
        TermekKateg = new javax.swing.JMenuItem();
        UjFoKategoriaMenu = new javax.swing.JMenuItem();
        jMenu2 = new javax.swing.JMenu();
        BeszalittokList = new javax.swing.JMenuItem();
        UjBeszallitoBtn = new javax.swing.JMenuItem();
        jMenu11 = new javax.swing.JMenu();
        UjAnyagKiMenu1 = new javax.swing.JMenuItem();
        jSeparator8 = new javax.swing.JPopupMenu.Separator();
        LeltarMenu2 = new javax.swing.JMenuItem();
        LeltarMenu3 = new javax.swing.JMenuItem();
        jSeparator9 = new javax.swing.JPopupMenu.Separator();
        RaktarAdatlapokMenu4 = new javax.swing.JMenuItem();
        jMenu3 = new javax.swing.JMenu();
        UjAnyagBtn = new javax.swing.JMenuItem();
        UjAnyagKiMenu = new javax.swing.JMenuItem();
        AnyagVisszaIrMenu = new javax.swing.JMenuItem();
        jSeparator5 = new javax.swing.JPopupMenu.Separator();
        LeltarMenu = new javax.swing.JMenuItem();
        LeltarMenu1 = new javax.swing.JMenuItem();
        jSeparator6 = new javax.swing.JPopupMenu.Separator();
        RaktarAdatlapokMenu = new javax.swing.JMenuItem();
        RaktarAdatlapokMenu1 = new javax.swing.JMenuItem();
        RaktarAdatlapokMenu2 = new javax.swing.JMenuItem();
        jMenu4 = new javax.swing.JMenu();
        MunkakMenu = new javax.swing.JMenuItem();
        ujMunkabtn = new javax.swing.JMenuItem();
        jSeparator3 = new javax.swing.JPopupMenu.Separator();
        UjNapBtn2 = new javax.swing.JMenuItem();
        jMenu8 = new javax.swing.JMenu();
        GeneralMenu = new javax.swing.JMenuItem();
        ujGeneralMenu = new javax.swing.JMenuItem();
        jMenu5 = new javax.swing.JMenu();
        AlkalmazottakBtn = new javax.swing.JMenuItem();
        UjAlkalmazottBtn = new javax.swing.JMenuItem();
        jSeparator2 = new javax.swing.JPopupMenu.Separator();
        ElolegBtn = new javax.swing.JMenuItem();
        Letiltasok = new javax.swing.JMenuItem();
        KifizetHozzadBtn = new javax.swing.JMenuItem();
        SzabadsabBtn = new javax.swing.JMenuItem();
        jSeparator4 = new javax.swing.JPopupMenu.Separator();
        UjNapBtn = new javax.swing.JMenuItem();
        jSeparator7 = new javax.swing.JPopupMenu.Separator();
        HozzaferesekBtn = new javax.swing.JMenuItem();
        jMenu6 = new javax.swing.JMenu();
        GLista = new javax.swing.JMenuItem();
        UjGepjarmu = new javax.swing.JMenuItem();
        jMenu10 = new javax.swing.JMenu();
        SzerszamLista = new javax.swing.JMenuItem();
        ujKategoria = new javax.swing.JMenuItem();
        ujSzerszam = new javax.swing.JMenuItem();
        RajzKiolvasBtn = new javax.swing.JMenuItem();
        jMenu7 = new javax.swing.JMenu();
        RendelesKMenu = new javax.swing.JMenuItem();
        BeallitasokBtn = new javax.swing.JMenu();
        AfaKulcsBtn = new javax.swing.JMenuItem();
        LogMenu = new javax.swing.JMenuItem();
        AutoteljKep = new javax.swing.JCheckBoxMenuItem();
        AutoProgramIndit = new javax.swing.JCheckBoxMenuItem();
        RendszerBeallitas = new javax.swing.JMenuItem();
        RaktariGepBeMenu = new javax.swing.JMenuItem();
        RendszerBeallitas1 = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("Borota - Vállalkozói adatbázis");
        setName("KezeloFelulet"); // NOI18N
        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                formComponentResized(evt);
            }
        });
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        TartalomTerulet.setOpaque(false);

        ValtoAblak.setBackground(new java.awt.Color(0, 0, 0, 0));
        ValtoAblak.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent evt) {
                ValtoAblakStateChanged(evt);
            }
        });
        ValtoAblak.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent evt) {
                ValtoAblakMousePressed(evt);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                ValtoAblakMouseReleased(evt);
            }
        });
        TartalomTerulet.add(ValtoAblak);
        ValtoAblak.setBounds(0, 0, 1100, 750);

        INFOTXT.setFont(new java.awt.Font("Trebuchet MS", 1, 12)); // NOI18N
        INFOTXT.setText("INFO: Sikeres kapcsolódás");
        TartalomTerulet.add(INFOTXT);
        INFOTXT.setBounds(0, 750, 870, 15);

        MozgatoFelulet.add(TartalomTerulet);
        TartalomTerulet.setBounds(0, 0, 1090, 800);

        MozgatoFelulet.add(hatter_img);
        hatter_img.setBounds(0, 0, 1200, 800);

        MenuSav.setBackground(new java.awt.Color(225, 217, 213));
        MenuSav.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N

        FajlMenu.setForeground(new java.awt.Color(83, 73, 67));
        FajlMenu.setText("Fájl");
        FajlMenu.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        TeljesKepernyo.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        TeljesKepernyo.setForeground(new java.awt.Color(62, 101, 128));
        TeljesKepernyo.setText("Teljes képernyő");
        TeljesKepernyo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Move.png"))); // NOI18N
        TeljesKepernyo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TeljesKepernyoActionPerformed(evt);
            }
        });
        FajlMenu.add(TeljesKepernyo);

        FiokValtas.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        FiokValtas.setForeground(new java.awt.Color(62, 101, 128));
        FiokValtas.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png"))); // NOI18N
        FiokValtas.setText("Fiók váltás");
        FiokValtas.setToolTipText("");
        FiokValtas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FiokValtasActionPerformed(evt);
            }
        });
        FajlMenu.add(FiokValtas);

        Kilepes.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        Kilepes.setForeground(new java.awt.Color(62, 101, 128));
        Kilepes.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/door_in.png"))); // NOI18N
        Kilepes.setText("Kilépés");
        Kilepes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                KilepesActionPerformed(evt);
            }
        });
        FajlMenu.add(Kilepes);

        MenuSav.add(FajlMenu);

        TermekekMenu.setForeground(new java.awt.Color(83, 73, 67));
        TermekekMenu.setText("Termékek");
        TermekekMenu.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        TermekekListaja.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        TermekekListaja.setForeground(new java.awt.Color(62, 101, 128));
        TermekekListaja.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/clipboard_text.png"))); // NOI18N
        TermekekListaja.setText("Termékek/szolg. listája");
        TermekekListaja.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TermekekListajaActionPerformed(evt);
            }
        });
        TermekekMenu.add(TermekekListaja);

        UjTermekMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjTermekMenu.setForeground(new java.awt.Color(95, 128, 62));
        UjTermekMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        UjTermekMenu.setText("Új termék / szolgáltatás");
        UjTermekMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjTermekMenuActionPerformed(evt);
            }
        });
        TermekekMenu.add(UjTermekMenu);

        EszkozokListaja.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        EszkozokListaja.setForeground(new java.awt.Color(62, 101, 128));
        EszkozokListaja.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/clipboard_text.png"))); // NOI18N
        EszkozokListaja.setText("Eszközök listája");
        EszkozokListaja.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                EszkozokListajaActionPerformed(evt);
            }
        });
        TermekekMenu.add(EszkozokListaja);

        UjEszkozMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjEszkozMenu.setForeground(new java.awt.Color(95, 128, 62));
        UjEszkozMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        UjEszkozMenu.setText("Új Eszköz");
        UjEszkozMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjEszkozMenuActionPerformed(evt);
            }
        });
        TermekekMenu.add(UjEszkozMenu);
        TermekekMenu.add(jSeparator1);

        TermekKateg.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        TermekKateg.setForeground(new java.awt.Color(62, 101, 128));
        TermekKateg.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout.png"))); // NOI18N
        TermekKateg.setText("Termék kategóriák");
        TermekKateg.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TermekKategActionPerformed(evt);
            }
        });
        TermekekMenu.add(TermekKateg);

        UjFoKategoriaMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjFoKategoriaMenu.setForeground(new java.awt.Color(95, 128, 62));
        UjFoKategoriaMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        UjFoKategoriaMenu.setText("Új kategória");
        UjFoKategoriaMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjFoKategoriaMenuActionPerformed(evt);
            }
        });
        TermekekMenu.add(UjFoKategoriaMenu);

        MenuSav.add(TermekekMenu);

        jMenu2.setForeground(new java.awt.Color(83, 73, 67));
        jMenu2.setText("Beszállítók");
        jMenu2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        BeszalittokList.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        BeszalittokList.setForeground(new java.awt.Color(62, 101, 128));
        BeszalittokList.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/delivery.png"))); // NOI18N
        BeszalittokList.setText("Beszállítók listája");
        BeszalittokList.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BeszalittokListActionPerformed(evt);
            }
        });
        jMenu2.add(BeszalittokList);

        UjBeszallitoBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjBeszallitoBtn.setForeground(new java.awt.Color(95, 128, 62));
        UjBeszallitoBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        UjBeszallitoBtn.setText("Új beszállító");
        UjBeszallitoBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjBeszallitoBtnActionPerformed(evt);
            }
        });
        jMenu2.add(UjBeszallitoBtn);

        MenuSav.add(jMenu2);

        jMenu11.setForeground(new java.awt.Color(83, 73, 67));
        jMenu11.setText("Eladás");
        jMenu11.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        UjAnyagKiMenu1.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjAnyagKiMenu1.setForeground(new java.awt.Color(128, 53, 53));
        UjAnyagKiMenu1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_split_vertical.png"))); // NOI18N
        UjAnyagKiMenu1.setText("Új anyag eladás");
        UjAnyagKiMenu1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjAnyagKiMenu1ActionPerformed(evt);
            }
        });
        jMenu11.add(UjAnyagKiMenu1);
        jMenu11.add(jSeparator8);

        LeltarMenu2.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        LeltarMenu2.setForeground(new java.awt.Color(62, 101, 128));
        LeltarMenu2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/monitor.png"))); // NOI18N
        LeltarMenu2.setText("Vevők listája");
        LeltarMenu2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                LeltarMenu2ActionPerformed(evt);
            }
        });
        jMenu11.add(LeltarMenu2);

        LeltarMenu3.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        LeltarMenu3.setForeground(new java.awt.Color(62, 101, 128));
        LeltarMenu3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/monitor.png"))); // NOI18N
        LeltarMenu3.setText("Új vevő");
        LeltarMenu3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                LeltarMenu3ActionPerformed(evt);
            }
        });
        jMenu11.add(LeltarMenu3);
        jMenu11.add(jSeparator9);

        RaktarAdatlapokMenu4.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RaktarAdatlapokMenu4.setForeground(new java.awt.Color(62, 101, 128));
        RaktarAdatlapokMenu4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_2_copy.png"))); // NOI18N
        RaktarAdatlapokMenu4.setText("Eladási termékek");
        RaktarAdatlapokMenu4.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RaktarAdatlapokMenu4ActionPerformed(evt);
            }
        });
        jMenu11.add(RaktarAdatlapokMenu4);

        MenuSav.add(jMenu11);

        jMenu3.setForeground(new java.awt.Color(83, 73, 67));
        jMenu3.setText("Raktár");
        jMenu3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        UjAnyagBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjAnyagBtn.setForeground(new java.awt.Color(95, 128, 62));
        UjAnyagBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_join_vertical.png"))); // NOI18N
        UjAnyagBtn.setText("Új anyag bevitel");
        UjAnyagBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjAnyagBtnActionPerformed(evt);
            }
        });
        jMenu3.add(UjAnyagBtn);

        UjAnyagKiMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjAnyagKiMenu.setForeground(new java.awt.Color(128, 53, 53));
        UjAnyagKiMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_split_vertical.png"))); // NOI18N
        UjAnyagKiMenu.setText("Új anyag kivitel");
        UjAnyagKiMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjAnyagKiMenuActionPerformed(evt);
            }
        });
        jMenu3.add(UjAnyagKiMenu);

        AnyagVisszaIrMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        AnyagVisszaIrMenu.setForeground(new java.awt.Color(62, 101, 128));
        AnyagVisszaIrMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/arrow_undo.png"))); // NOI18N
        AnyagVisszaIrMenu.setText("Anyag visszaírás");
        AnyagVisszaIrMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AnyagVisszaIrMenuActionPerformed(evt);
            }
        });
        jMenu3.add(AnyagVisszaIrMenu);
        jMenu3.add(jSeparator5);

        LeltarMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        LeltarMenu.setForeground(new java.awt.Color(62, 101, 128));
        LeltarMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/monitor.png"))); // NOI18N
        LeltarMenu.setText("Leltár (árazott)");
        LeltarMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                LeltarMenuActionPerformed(evt);
            }
        });
        jMenu3.add(LeltarMenu);

        LeltarMenu1.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        LeltarMenu1.setForeground(new java.awt.Color(62, 101, 128));
        LeltarMenu1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/monitor.png"))); // NOI18N
        LeltarMenu1.setText("Leltár");
        LeltarMenu1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                LeltarMenu1ActionPerformed(evt);
            }
        });
        jMenu3.add(LeltarMenu1);
        jMenu3.add(jSeparator6);

        RaktarAdatlapokMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RaktarAdatlapokMenu.setForeground(new java.awt.Color(62, 101, 128));
        RaktarAdatlapokMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_2_copy.png"))); // NOI18N
        RaktarAdatlapokMenu.setText("Raktár adatlapok (árazott)");
        RaktarAdatlapokMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RaktarAdatlapokMenuActionPerformed(evt);
            }
        });
        jMenu3.add(RaktarAdatlapokMenu);

        RaktarAdatlapokMenu1.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RaktarAdatlapokMenu1.setForeground(new java.awt.Color(62, 101, 128));
        RaktarAdatlapokMenu1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_2_copy.png"))); // NOI18N
        RaktarAdatlapokMenu1.setText("Raktár adatlapok");
        RaktarAdatlapokMenu1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RaktarAdatlapokMenu1ActionPerformed(evt);
            }
        });
        jMenu3.add(RaktarAdatlapokMenu1);

        RaktarAdatlapokMenu2.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RaktarAdatlapokMenu2.setForeground(new java.awt.Color(62, 101, 128));
        RaktarAdatlapokMenu2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_2_copy.png"))); // NOI18N
        RaktarAdatlapokMenu2.setText("Számlák");
        RaktarAdatlapokMenu2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RaktarAdatlapokMenu2ActionPerformed(evt);
            }
        });
        jMenu3.add(RaktarAdatlapokMenu2);

        MenuSav.add(jMenu3);

        jMenu4.setForeground(new java.awt.Color(83, 73, 67));
        jMenu4.setText("Munkák");
        jMenu4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        MunkakMenu.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F5, 0));
        MunkakMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        MunkakMenu.setForeground(new java.awt.Color(62, 101, 128));
        MunkakMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_white_stack.png"))); // NOI18N
        MunkakMenu.setText("Munkák listája");
        MunkakMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MunkakMenuActionPerformed(evt);
            }
        });
        jMenu4.add(MunkakMenu);

        ujMunkabtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        ujMunkabtn.setForeground(new java.awt.Color(95, 128, 62));
        ujMunkabtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        ujMunkabtn.setText("Új munka");
        ujMunkabtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujMunkabtnActionPerformed(evt);
            }
        });
        jMenu4.add(ujMunkabtn);
        jMenu4.add(jSeparator3);

        UjNapBtn2.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjNapBtn2.setForeground(new java.awt.Color(95, 128, 62));
        UjNapBtn2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        UjNapBtn2.setText("Új nap felvétele");
        UjNapBtn2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjNapBtn2ActionPerformed(evt);
            }
        });
        jMenu4.add(UjNapBtn2);

        MenuSav.add(jMenu4);

        jMenu8.setForeground(new java.awt.Color(83, 73, 67));
        jMenu8.setText("Generál kivitelezők");
        jMenu8.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        GeneralMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        GeneralMenu.setForeground(new java.awt.Color(62, 101, 128));
        GeneralMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_white_stack.png"))); // NOI18N
        GeneralMenu.setText("Lista");
        GeneralMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                GeneralMenuActionPerformed(evt);
            }
        });
        jMenu8.add(GeneralMenu);

        ujGeneralMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        ujGeneralMenu.setForeground(new java.awt.Color(95, 128, 62));
        ujGeneralMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        ujGeneralMenu.setText("Új generál kivitelező");
        ujGeneralMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujGeneralMenuActionPerformed(evt);
            }
        });
        jMenu8.add(ujGeneralMenu);

        MenuSav.add(jMenu8);

        jMenu5.setForeground(new java.awt.Color(83, 73, 67));
        jMenu5.setText("Alkalmazottak");
        jMenu5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        AlkalmazottakBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        AlkalmazottakBtn.setForeground(new java.awt.Color(62, 101, 128));
        AlkalmazottakBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/user_business.png"))); // NOI18N
        AlkalmazottakBtn.setText("Alkalmazottak");
        AlkalmazottakBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AlkalmazottakBtnActionPerformed(evt);
            }
        });
        jMenu5.add(AlkalmazottakBtn);

        UjAlkalmazottBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjAlkalmazottBtn.setForeground(new java.awt.Color(95, 128, 62));
        UjAlkalmazottBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/vcard.png"))); // NOI18N
        UjAlkalmazottBtn.setText("Új alkalmazott");
        UjAlkalmazottBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjAlkalmazottBtnActionPerformed(evt);
            }
        });
        jMenu5.add(UjAlkalmazottBtn);
        jMenu5.add(jSeparator2);

        ElolegBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        ElolegBtn.setForeground(new java.awt.Color(62, 101, 128));
        ElolegBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/coins.png"))); // NOI18N
        ElolegBtn.setText("Előleg bejegyzése");
        ElolegBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ElolegBtnActionPerformed(evt);
            }
        });
        jMenu5.add(ElolegBtn);

        Letiltasok.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        Letiltasok.setForeground(new java.awt.Color(62, 101, 128));
        Letiltasok.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        Letiltasok.setText("Letiltások kezelése");
        Letiltasok.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                LetiltasokActionPerformed(evt);
            }
        });
        jMenu5.add(Letiltasok);

        KifizetHozzadBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        KifizetHozzadBtn.setForeground(new java.awt.Color(62, 101, 128));
        KifizetHozzadBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/zone_money.png"))); // NOI18N
        KifizetHozzadBtn.setText("Kifizetés bejegyzése");
        KifizetHozzadBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                KifizetHozzadBtnActionPerformed(evt);
            }
        });
        jMenu5.add(KifizetHozzadBtn);

        SzabadsabBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        SzabadsabBtn.setForeground(new java.awt.Color(62, 101, 128));
        SzabadsabBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calendar_2.png"))); // NOI18N
        SzabadsabBtn.setText("Szabadság bejegyzése");
        SzabadsabBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzabadsabBtnActionPerformed(evt);
            }
        });
        jMenu5.add(SzabadsabBtn);
        jMenu5.add(jSeparator4);

        UjNapBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjNapBtn.setForeground(new java.awt.Color(95, 128, 62));
        UjNapBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/weather_sun.png"))); // NOI18N
        UjNapBtn.setText("Új nap felvétele");
        UjNapBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjNapBtnActionPerformed(evt);
            }
        });
        jMenu5.add(UjNapBtn);
        jMenu5.add(jSeparator7);

        HozzaferesekBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        HozzaferesekBtn.setForeground(new java.awt.Color(62, 101, 128));
        HozzaferesekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_white_stack.png"))); // NOI18N
        HozzaferesekBtn.setText("Fájl hozzáférések");
        HozzaferesekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                HozzaferesekBtnActionPerformed(evt);
            }
        });
        jMenu5.add(HozzaferesekBtn);

        MenuSav.add(jMenu5);

        jMenu6.setForeground(new java.awt.Color(83, 73, 67));
        jMenu6.setText("Gépjárművek");
        jMenu6.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        GLista.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        GLista.setForeground(new java.awt.Color(62, 101, 128));
        GLista.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/car.png"))); // NOI18N
        GLista.setText("Gépjárművek listája");
        GLista.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                GListaActionPerformed(evt);
            }
        });
        jMenu6.add(GLista);

        UjGepjarmu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        UjGepjarmu.setForeground(new java.awt.Color(95, 128, 62));
        UjGepjarmu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        UjGepjarmu.setText("Új gépjármű");
        UjGepjarmu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjGepjarmuActionPerformed(evt);
            }
        });
        jMenu6.add(UjGepjarmu);

        MenuSav.add(jMenu6);

        jMenu10.setForeground(new java.awt.Color(83, 73, 67));
        jMenu10.setText("Szerszámok");
        jMenu10.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        SzerszamLista.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        SzerszamLista.setForeground(new java.awt.Color(62, 101, 128));
        SzerszamLista.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout.png"))); // NOI18N
        SzerszamLista.setText("Szerszámok listája");
        SzerszamLista.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzerszamListaActionPerformed(evt);
            }
        });
        jMenu10.add(SzerszamLista);

        ujKategoria.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        ujKategoria.setForeground(new java.awt.Color(95, 128, 62));
        ujKategoria.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        ujKategoria.setText("Új kategória létrehozása");
        ujKategoria.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujKategoriaActionPerformed(evt);
            }
        });
        jMenu10.add(ujKategoria);

        ujSzerszam.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        ujSzerszam.setForeground(new java.awt.Color(95, 128, 62));
        ujSzerszam.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        ujSzerszam.setText("Új szerszám felvitele");
        ujSzerszam.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujSzerszamActionPerformed(evt);
            }
        });
        jMenu10.add(ujSzerszam);

        MenuSav.add(jMenu10);

        jMenu7.setForeground(new java.awt.Color(83, 73, 67));
        jMenu7.setText("Kalkuláció");
        jMenu7.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        javax.swing.JMenuItem gipszArajanlatMenu = new javax.swing.JMenuItem();
        gipszArajanlatMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        gipszArajanlatMenu.setForeground(new java.awt.Color(62, 101, 128));
        gipszArajanlatMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/zone_money.png"))); // NOI18N
        gipszArajanlatMenu.setText("Kalkulációkészítés");
        gipszArajanlatMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                GipszArajanlatMenuActionPerformed(evt);
            }
        });
        jMenu7.add(gipszArajanlatMenu);

        javax.swing.JMenu normakMenu = new javax.swing.JMenu();
        normakMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        normakMenu.setForeground(new java.awt.Color(62, 101, 128));
        normakMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        normakMenu.setText("Normák");

        javax.swing.JMenuItem gipszNormaMenu = new javax.swing.JMenuItem();
        gipszNormaMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        gipszNormaMenu.setForeground(new java.awt.Color(62, 101, 128));
        gipszNormaMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        gipszNormaMenu.setText("Gipszkarton normák");
        gipszNormaMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NormakMenuActionPerformed(evt);
            }
        });
        normakMenu.add(gipszNormaMenu);

        javax.swing.JMenuItem szakagiAnyagMenu = new javax.swing.JMenuItem();
        szakagiAnyagMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        szakagiAnyagMenu.setForeground(new java.awt.Color(62, 101, 128));
        szakagiAnyagMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png")));
        szakagiAnyagMenu.setText("Szakági anyagok");
        szakagiAnyagMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzakagiAnyagMenuActionPerformed(evt);
            }
        });
        normakMenu.add(szakagiAnyagMenu);

        javax.swing.JMenuItem szakagiNormaMenu = new javax.swing.JMenuItem();
        szakagiNormaMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        szakagiNormaMenu.setForeground(new java.awt.Color(62, 101, 128));
        szakagiNormaMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png")));
        szakagiNormaMenu.setText("Szakági munkadíj normák");
        szakagiNormaMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzakagiNormaMenuActionPerformed(evt);
            }
        });
        normakMenu.add(szakagiNormaMenu);
        jMenu7.add(normakMenu);

        RajzKiolvasBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RajzKiolvasBtn.setForeground(new java.awt.Color(62, 101, 128));
        RajzKiolvasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Clipboard.png"))); // NOI18N
        RajzKiolvasBtn.setText("Rajz olvasó");
        RajzKiolvasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RajzKiolvasBtnActionPerformed(evt);
            }
        });
        jMenu7.add(RajzKiolvasBtn);

        javax.swing.JMenuItem epuletTervezoMenu = new javax.swing.JMenuItem();
        epuletTervezoMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        epuletTervezoMenu.setForeground(new java.awt.Color(62, 101, 128));
        epuletTervezoMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        epuletTervezoMenu.setText("Épülettervező");
        epuletTervezoMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                EpuletTervezoMenuActionPerformed(evt);
            }
        });
        jMenu7.add(epuletTervezoMenu);

        RendelesKMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RendelesKMenu.setForeground(new java.awt.Color(62, 101, 128));
        RendelesKMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        RendelesKMenu.setText("Rendelés kalkuláció");
        RendelesKMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RendelesKMenuActionPerformed(evt);
            }
        });
        jMenu7.add(RendelesKMenu);

        MenuSav.add(jMenu7);

        BeallitasokBtn.setForeground(new java.awt.Color(83, 73, 67));
        BeallitasokBtn.setText("Beállítások");
        BeallitasokBtn.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        AfaKulcsBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        AfaKulcsBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Percent.png"))); // NOI18N
        AfaKulcsBtn.setText("ÁFA kulcs");
        AfaKulcsBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AfaKulcsBtnActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(AfaKulcsBtn);

        LogMenu.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F11, 0));
        LogMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        LogMenu.setText("Log előzmények");
        LogMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                LogMenuActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(LogMenu);

        AutoteljKep.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        AutoteljKep.setText("Automatikus teljes képernyő");
        AutoteljKep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Move.png"))); // NOI18N
        AutoteljKep.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AutoteljKepActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(AutoteljKep);

        AutoProgramIndit.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        AutoProgramIndit.setText("Automatikus indítás");
        AutoProgramIndit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AutoProgramInditActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(AutoProgramIndit);

        RendszerBeallitas.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RendszerBeallitas.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png"))); // NOI18N
        RendszerBeallitas.setText("Rendszer beállítások");
        RendszerBeallitas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RendszerBeallitasActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(RendszerBeallitas);

        RaktariGepBeMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RaktariGepBeMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Szgep.png"))); // NOI18N
        RaktariGepBeMenu.setText("Raktári számítógép bekapcsolása");
        RaktariGepBeMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RaktariGepBeMenuActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(RaktariGepBeMenu);

        RendszerBeallitas1.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RendszerBeallitas1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/monitor.png"))); // NOI18N
        RendszerBeallitas1.setText("Szoftver frissítés");
        RendszerBeallitas1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RendszerBeallitas1ActionPerformed(evt);
            }
        });
        BeallitasokBtn.add(RendszerBeallitas1);

        MenuSav.add(BeallitasokBtn);

        setJMenuBar(MenuSav);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(MozgatoFelulet, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 2120, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(MozgatoFelulet, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 1240, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjTermekMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjTermekMenuActionPerformed
        UjTermek UjTermek = new UjTermek(this);
        UjTermek.show();
    }//GEN-LAST:event_UjTermekMenuActionPerformed

    private void TeljesKepernyoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TeljesKepernyoActionPerformed
        if(TeljesKepernyo.getState()) {
            this.dispose();
            this.setUndecorated(true);
            this.setAlwaysOnTop(true);
            this.setLocation(0, 0);
            szel = this.getWidth();
            hossz = this.getHeight();
            TeljesAblakMeret(this);
            this.show();
        }
        else {
            this.dispose();
            this.setUndecorated(false);
            this.setAlwaysOnTop(false);
            this.setSize(szel,hossz);
            AblakKozepre(this);
            MozgatoFelulet.setSize(szel,hossz-51);
            hatter_img.setBounds(0, 0, MozgatoFelulet.getWidth(), MozgatoFelulet.getHeight());
            TartalomTerulet.setSize(szel-16,hossz-76);
            ValtoAblak.setSize(szel-14,ValtoAblak.getHeight());
            this.show();
        }
    }//GEN-LAST:event_TeljesKepernyoActionPerformed

    private void KilepesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_KilepesActionPerformed
        kilepesMegerositese();
    }//GEN-LAST:event_KilepesActionPerformed

    private void UjFoKategoriaMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjFoKategoriaMenuActionPerformed
        UjFoKategoria UjFoKategoria = new UjFoKategoria(this);
        UjFoKategoria.show();
    }//GEN-LAST:event_UjFoKategoriaMenuActionPerformed

    private void UjAlkalmazottBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjAlkalmazottBtnActionPerformed
        Ujalkalmazott Alkalmazott = new Ujalkalmazott(this);
        Alkalmazott.show();
    }//GEN-LAST:event_UjAlkalmazottBtnActionPerformed

    private void TermekKategActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TermekKategActionPerformed
        TermekKategoria Termek = new TermekKategoria(this,false);
        Termek.show();
    }//GEN-LAST:event_TermekKategActionPerformed

    private void UjBeszallitoBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjBeszallitoBtnActionPerformed
        UjBeszallito Beszallito = new UjBeszallito(this);
        Beszallito.show();
    }//GEN-LAST:event_UjBeszallitoBtnActionPerformed

    private void AfaKulcsBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AfaKulcsBtnActionPerformed
        AfaKulcs Afa = new AfaKulcs(this);
        Afa.show();
    }//GEN-LAST:event_AfaKulcsBtnActionPerformed

    private void UjAnyagBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjAnyagBtnActionPerformed
        RaktarUjAnyag Raktar = new RaktarUjAnyag(this,false);
        Raktar.show();
    }//GEN-LAST:event_UjAnyagBtnActionPerformed

    private void TermekekListajaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TermekekListajaActionPerformed
        TermekLista Termekek = new TermekLista(this);
        Termekek.show();
    }//GEN-LAST:event_TermekekListajaActionPerformed

    private void ujMunkabtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujMunkabtnActionPerformed
        UjMunka munkak = new UjMunka(this);
        munkak.show();
    }//GEN-LAST:event_ujMunkabtnActionPerformed

    private void BeszalittokListActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BeszalittokListActionPerformed
        BeszalittokLista beszalittoL = new BeszalittokLista(this);
        beszalittoL.show();
    }//GEN-LAST:event_BeszalittokListActionPerformed

    private void RaktarAdatlapokMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RaktarAdatlapokMenuActionPerformed
        RaktarAdatlapok RaktarAdatlapok = new RaktarAdatlapok(this, true);
        RaktarAdatlapok.show();
    }//GEN-LAST:event_RaktarAdatlapokMenuActionPerformed

    private void UjGepjarmuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjGepjarmuActionPerformed
        UjGepjarmu Gepjarmu = new UjGepjarmu(this);
        Gepjarmu.show();
    }//GEN-LAST:event_UjGepjarmuActionPerformed

    private void AutoteljKepActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AutoteljKepActionPerformed
        if(AutoNagyAblak == 0) {
            TeljesKepernyoBe();
            AutoNagyAblak = 1;
        }
        else if(AutoNagyAblak == 1) {
            TeljesKepernyoKi();
            AutoNagyAblak = 0;
        }
    }//GEN-LAST:event_AutoteljKepActionPerformed

    private void AutoProgramInditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AutoProgramInditActionPerformed
        if(AutoInditas == 1) {
            File f1 = new File(System.getProperty("user.home")+"/Start Menu/Programs/Startup/Vallalat.lnk");
            boolean siker = f1.delete();
            if(siker == true) {
                AutoInditas = 0;
            }
            else {
                AutoProgramIndit.setSelected(true);
            }
        }
        else {
            InditoFajl();
            AutoInditas = 1;
        }
    }//GEN-LAST:event_AutoProgramInditActionPerformed

    private void GListaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_GListaActionPerformed
        GepjarmuLista Gepjarmuvek = new GepjarmuLista(this);
        Gepjarmuvek.show();
    }//GEN-LAST:event_GListaActionPerformed

    private void AlkalmazottakBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AlkalmazottakBtnActionPerformed
        AlkalmazottLista AlkalmazottLista = new AlkalmazottLista(this);
        AlkalmazottLista.show();
    }//GEN-LAST:event_AlkalmazottakBtnActionPerformed

    private void RendszerBeallitasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RendszerBeallitasActionPerformed
        RendszerB RendszerB = new RendszerB(this);
        RendszerB.show();
    }//GEN-LAST:event_RendszerBeallitasActionPerformed

    private void MunkakMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MunkakMenuActionPerformed
        MunkaLista MunkaLista = new MunkaLista(this);
        MunkaLista.show();
    }//GEN-LAST:event_MunkakMenuActionPerformed

    private void KifizetHozzadBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_KifizetHozzadBtnActionPerformed
        KifizetesBejegyzes KifizetesBejegyzes = new KifizetesBejegyzes(this);
        KifizetesBejegyzes.show();
    }//GEN-LAST:event_KifizetHozzadBtnActionPerformed

    private void ElolegBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ElolegBtnActionPerformed
        ElolegBejegyzes ElolegBejegyzes = new ElolegBejegyzes(this);
        ElolegBejegyzes.show();
    }//GEN-LAST:event_ElolegBtnActionPerformed

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        kilepesMegerositese();
    }//GEN-LAST:event_formWindowClosing

    private void SzabadsabBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_SzabadsabBtnActionPerformed
        SzabadsagBejegyzes SzabadsagBejegyzes = new SzabadsagBejegyzes(this);
        SzabadsagBejegyzes.show();
    }//GEN-LAST:event_SzabadsabBtnActionPerformed

    private void UjNapBtn2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjNapBtn2ActionPerformed
        UjNapiBejegyzes UjNapiBejegyzes = new UjNapiBejegyzes(this);
        UjNapiBejegyzes.show();
    }//GEN-LAST:event_UjNapBtn2ActionPerformed

    private void UjNapBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjNapBtnActionPerformed
        UjNapiBejegyzes UjNapiBejegyzes = new UjNapiBejegyzes(this);
        UjNapiBejegyzes.show();
    }//GEN-LAST:event_UjNapBtnActionPerformed

    private void RaktariGepBeMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RaktariGepBeMenuActionPerformed
        //new TorlesBelso(this,"Raktári számítógép",6).show();
    }//GEN-LAST:event_RaktariGepBeMenuActionPerformed

    private void LeltarMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LeltarMenuActionPerformed
        RaktarLeltar RaktarLeltar = new RaktarLeltar(this,1);
        RaktarLeltar.show();
    }//GEN-LAST:event_LeltarMenuActionPerformed

    private void UjAnyagKiMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjAnyagKiMenuActionPerformed
        RaktarUjAnyagKi RaktarUjAnyagKi = new RaktarUjAnyagKi(this, false);
        RaktarUjAnyagKi.show();
    }//GEN-LAST:event_UjAnyagKiMenuActionPerformed

    private void AnyagVisszaIrMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AnyagVisszaIrMenuActionPerformed
        RaktarUjAnyagVissza Raktar = new RaktarUjAnyagVissza(this,false);
        Raktar.show();
    }//GEN-LAST:event_AnyagVisszaIrMenuActionPerformed

    private void RendelesKMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RendelesKMenuActionPerformed
        RendelesKalk RendelesKalk = new RendelesKalk(this);
        RendelesKalk.show();
    }//GEN-LAST:event_RendelesKMenuActionPerformed

    private void LeltarMenu1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LeltarMenu1ActionPerformed
        RaktarLeltar RaktarLeltar = new RaktarLeltar(this,2);
        RaktarLeltar.show();
    }//GEN-LAST:event_LeltarMenu1ActionPerformed

    private void formComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_formComponentResized
        Atmeretez();
    }//GEN-LAST:event_formComponentResized

    private void ujGeneralMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujGeneralMenuActionPerformed
        ujGeneral ujGeneral = new ujGeneral(this);
        ujGeneral.show();
    }//GEN-LAST:event_ujGeneralMenuActionPerformed

    private void GeneralMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_GeneralMenuActionPerformed
        GeneralLista GeneralLista = new GeneralLista(this);
        GeneralLista.show();
    }//GEN-LAST:event_GeneralMenuActionPerformed

    private void GipszArajanlatMenuActionPerformed(java.awt.event.ActionEvent evt) {
        try {
            MunkaKezeles.gipszarajanlat.GipszArajanlatAblak.megnyit(this);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Kalkulációkészítés megnyitása", ex);
            JOptionPane.showMessageDialog(this, "Nem sikerült megnyitni a kalkulációkészítést: " + ex.getMessage(),
                    "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void NormakMenuActionPerformed(java.awt.event.ActionEvent evt) {
        try {
            new MunkaKezeles.gipszarajanlat.GipszNormaAblak(this, null);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Gipszkarton normák megnyitása", ex);
            JOptionPane.showMessageDialog(this, "Nem sikerült megnyitni a gipszkarton normákat: " + ex.getMessage(),
                    "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void SzakagiAnyagMenuActionPerformed(java.awt.event.ActionEvent evt) {
        try {
            new MunkaKezeles.szakagi.SzakagiAnyagAblak(this);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Szakági anyagok megnyitása", ex);
            JOptionPane.showMessageDialog(this, "Nem sikerült megnyitni a szakági anyagokat: " + ex.getMessage(),
                    "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void SzakagiNormaMenuActionPerformed(java.awt.event.ActionEvent evt) {
        try {
            new MunkaKezeles.szakagi.SzakagiNormaAblak(this);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Szakági munkadíj normák megnyitása", ex);
            JOptionPane.showMessageDialog(this, "Nem sikerült megnyitni a szakági munkadíj normákat: " + ex.getMessage(),
                    "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void SzerszamListaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_SzerszamListaActionPerformed
        SzerszamLista SzerszamLista = new SzerszamLista(this);
        SzerszamLista.show();
    }//GEN-LAST:event_SzerszamListaActionPerformed

    private void ujKategoriaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujKategoriaActionPerformed
        UjSzerszamKategoria UjSzerszamKategoria = new UjSzerszamKategoria(this);
        UjSzerszamKategoria.show();
    }//GEN-LAST:event_ujKategoriaActionPerformed

    private void ujSzerszamActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujSzerszamActionPerformed
        UjSzerszam UjSzerszam = new UjSzerszam(this);
        UjSzerszam.show();
    }//GEN-LAST:event_ujSzerszamActionPerformed

    private void HozzaferesekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_HozzaferesekBtnActionPerformed
        Hozzaferesek Hozzaferesek = new Hozzaferesek(this);
        Hozzaferesek.show();
    }//GEN-LAST:event_HozzaferesekBtnActionPerformed

    private void RajzKiolvasBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RajzKiolvasBtnActionPerformed
        try {
            RajzKivalaszt RajzKivalasztas = new RajzKivalaszt(this,1,"");
            RajzKivalasztas.setSelected(true);
            RajzKivalasztas.show();
        } catch (PropertyVetoException ex) {
            Logger.getLogger(RajzKivalaszt.class.getName()).log(Level.SEVERE, null, ex);
        }
        
        
    }//GEN-LAST:event_RajzKiolvasBtnActionPerformed

    private void EpuletTervezoMenuActionPerformed(java.awt.event.ActionEvent evt) {
        try {
            EpuletTervezo.EpuletTervezoKapu.megnyit(this);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Épülettervező megnyitása", ex);
            JOptionPane.showMessageDialog(this, "Nem sikerült megnyitni az épülettervezőt: " + ex.getMessage(),
                    "Hiba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void LetiltasokActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LetiltasokActionPerformed
        try {
            LetiltasokKezeles LetiltasokKezelese = new LetiltasokKezeles(this);
            LetiltasokKezelese.setSelected(true);
            LetiltasokKezelese.show();
        } catch (PropertyVetoException ex) {
            Logger.getLogger(RajzKivalaszt.class.getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_LetiltasokActionPerformed

    private void ValtoAblakStateChanged(javax.swing.event.ChangeEvent evt) {//GEN-FIRST:event_ValtoAblakStateChanged
        FrissitTabKontenerLathatosag();
        // Tabváltáskor csak a panel/dock kapcsolás futna; az adatfa és az eszközfa
        // teljes újratöltése (DB-lekérdezés!) feleslegesen blokkolja az EDT-t.
        // A tényleges adatfrissítés ott történik, ahol módosulnak az adatok
        // (lásd FoAblak.AblakFrissit(...) hívásait), illetve az init pillanatban.
        kihagyAdatfrissitestKovetkezoTabValtaskor = false;
        ValtozottValtoAblakGyors();
    }//GEN-LAST:event_ValtoAblakStateChanged

    /** Programatikus tabváltás előtt beállítható: jelenleg már alapból gyors az átkapcsolás,
     *  ez a flag csak kompatibilitásból marad. */
    public boolean kihagyAdatfrissitestKovetkezoTabValtaskor = false;

    private void EszkozokListajaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_EszkozokListajaActionPerformed
        EszkozLista EszkozLista = new EszkozLista(this);
        EszkozLista.show();
    }//GEN-LAST:event_EszkozokListajaActionPerformed

    private void UjEszkozMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjEszkozMenuActionPerformed
        UjEszkoz UjEszkoz = new UjEszkoz(this);
        UjEszkoz.show();
    }//GEN-LAST:event_UjEszkozMenuActionPerformed

    private void FiokValtasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FiokValtasActionPerformed
        new KepernyoZar(this, 2 ,"").show();
        this.dispose();
    }//GEN-LAST:event_FiokValtasActionPerformed

    private void LogMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LogMenuActionPerformed
        LogMegnezo ablak = new LogMegnezo(this);
        ablak.setVisible(true);
        DockingManager.registerDockable(ablak);
    }//GEN-LAST:event_LogMenuActionPerformed

    private void RaktarAdatlapokMenu1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RaktarAdatlapokMenu1ActionPerformed
       RaktarAdatlapok RaktarAdatlapok = new RaktarAdatlapok(this, false);
        RaktarAdatlapok.show();
    }//GEN-LAST:event_RaktarAdatlapokMenu1ActionPerformed

    private void RendszerBeallitas1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RendszerBeallitas1ActionPerformed
        //BetoltAblak = KisAblak;
        maybeStartUpdaterAndExit();
    }//GEN-LAST:event_RendszerBeallitas1ActionPerformed

    private void UjAnyagKiMenu1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjAnyagKiMenu1ActionPerformed
        RaktarUjAnyagEladas Eladas = new RaktarUjAnyagEladas(this, false);
        Eladas.show();
    }//GEN-LAST:event_UjAnyagKiMenu1ActionPerformed

    private void LeltarMenu2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LeltarMenu2ActionPerformed
        VevokLista Vevok = new VevokLista(this);
        Vevok.show();
    }//GEN-LAST:event_LeltarMenu2ActionPerformed

    private void LeltarMenu3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LeltarMenu3ActionPerformed
        UjVevo UjVevo = new UjVevo(this);
        UjVevo.show();
    }//GEN-LAST:event_LeltarMenu3ActionPerformed

    private void RaktarAdatlapokMenu4ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RaktarAdatlapokMenu4ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_RaktarAdatlapokMenu4ActionPerformed

    private void ValtoAblakMousePressed(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ValtoAblakMousePressed
        showPopup(evt);
    }//GEN-LAST:event_ValtoAblakMousePressed

    private void ValtoAblakMouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ValtoAblakMouseReleased
        showPopup(evt);
    }//GEN-LAST:event_ValtoAblakMouseReleased

    private void RaktarAdatlapokMenu2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RaktarAdatlapokMenu2ActionPerformed
        NavInvoiceQueueFrame frame = new NavInvoiceQueueFrame(this);
        frame.show();
    }//GEN-LAST:event_RaktarAdatlapokMenu2ActionPerformed
    private void showPopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    currentTabIndex[0] = ValtoAblak.indexAtLocation(e.getX(), e.getY());
                    if (currentTabIndex[0] != -1) {
                        popupMenu.show(ValtoAblak, e.getX(), e.getY());
                    }
                }
            }
    /** Sorolt szerelvény csoportok újraszámolása a megadott rajzvászonhoz (törlés után). */
    public void syncSoroltCsoportokForRajz(RajzKezeles.TervRajz rajz) {
        if (rajz == null) {
            return;
        }
        for (int a = 0; a < ValtoAblak.getTabCount(); a++) {
            java.awt.Component c = ValtoAblak.getComponentAt(a);
            if (c instanceof Tervezo t && t.TervRajzLabel == rajz) {
                t.syncSoroltCsoportok();
                return;
            }
        }
    }

    /** A rajz eszköztár View-k tartalmát az aktuális Tervezo panelekre igazítja (fülváltás / reset=false után). */
    public void frissitRajzDockPanelek() {
        frissitRajzDockPanel(ELEM_TAR, AtadoPanel);
        frissitRajzDockPanel("Eszköz tár", AtadoPanel2);
        frissitRajzDockPanel(MEGJELENITES_TAR_VIEW_ID, AtadoPanel4);
        frissitRajzDockPanel(KEDVENCEK_TAR_VIEW_ID, AtadoPanel5);
        frissitRajzDockPanel(ALAP_TAR_VIEW_ID, AtadoPanel3);
    }

    private static void frissitRajzDockPanel(String dockableId, Container tartalom) {
        if (tartalom == null) {
            return;
        }
        Dockable d = DockingManager.getDockable(dockableId);
        if (d instanceof View) {
            View v = (View) d;
            Container jelenlegi = v.getContentPane();
            if (jelenlegi != tartalom) {
                v.setContentPane(tartalom);
            }
        }
    }

    /**
     * Alaprajz és falnézet közös dock: ugyanaz a mentett p5 elrendezés, csak a paneltartalom cserélődik.
     */
    private void alkalmazAktivRajzTervezoDock(RajzKezeles.Tervezo ablak, boolean adatfrissitesIs) {
        boolean dockMarP5 = flexDockUiActive && "p5".equals(JelenlegiPerspektiva);
        boolean gyorsUjraValtas = !adatfrissitesIs && dockMarP5 && ablak == utolsoRajzDockTervezo;

        AtadoPanel = ablak.Tabla.getContentPane();
        AtadoPanel2 = ablak.EszkozTarAblak.getContentPane();
        AtadoPanel3 = ablak.RajzAlapTarAblak.getContentPane();
        if (ablak.MegjelenitesTarAblak != null) {
            AtadoPanel4 = ablak.MegjelenitesTarAblak.getContentPane();
        }
        if (ablak.KedvencekTarAblak != null) {
            AtadoPanel5 = ablak.KedvencekTarAblak.getContentPane();
        }
        frissitRajzDockPanelek();

        if (adatfrissitesIs) {
            ablak.Tabla.AblakFrissit();
            ablak.EszkozTarAblak.AblakFrissit();
            if (ablak.MegjelenitesTarAblak != null) {
                ablak.MegjelenitesTarAblak.frissit();
            }
        }
        if (ablak.isAlaprajzMod()) {
            ablak.frissitSoroltCsoportMegjelenites();
        }

        if (gyorsUjraValtas) {
            Atmeretez();
            utolsoRajzDockTervezo = ablak;
            return;
        }

        ensureP5DockLayout();
        frissitRajzDockPanelek();

        PerspectiveManager pm = PerspectiveManager.getInstance();
        if (!"p5".equals(JelenlegiPerspektiva)) {
            JelenlegiPerspektiva = "p5";
            if ("p5".equals(pm.getCurrentPerspectiveName())) {
                pm.setCurrentPerspective(P4, false);
            }
            pm.loadPerspective("p5", (DockingPort) viewport, false);
            logger.info("[RajzDock] loadPerspective p5 (mentett elrendezés)");
        }

        ensureRajzDockViewportReady(pm);
        if (!gyorsUjraValtas) {
            alkalmazRajzDockLathatosagBeallitasok();
            alkalmazMentettAlapTarSzelArany();
            ujtemezFlexDockMentes();
        }
        Atmeretez();
        utolsoRajzDockTervezo = ablak;
    }

    public void ValtozottValtoAblak() {
        ValtozottValtoAblak(true);
    }

    /**
     * Tabváltás könnyítve: a tartalomkonténereket átkapcsolja, de az adatfa/eszközlista
     * újratöltését (DB lekérdezés) kihagyja. A célzott adatfrissítést a hívó kódnak kell
     * elindítania, ha tényleg módosult valami.
     */
    public void ValtozottValtoAblakGyors() {
        ValtozottValtoAblak(false);
    }

    private void ValtozottValtoAblak(boolean adatfrissitesIs) {
        RajzKezeles.Tervezo.frissitFalNezetMinimapLathatosagOsszes();
        int selectedIndex = ValtoAblak.getSelectedIndex();
        if (selectedIndex == -1) {
            return;
        }
        String selectedTitle = ValtoAblak.getTitleAt(selectedIndex);
        logger.info("Aktuális fül: " + selectedTitle);
        Component selectedComponent = ValtoAblak.getComponentAt(selectedIndex);
        AppTheme.styleFrameTree(selectedComponent);

        RajzKezeles.Tervezo aktivRajz = aktivRajzTervezo();
        if (aktivRajz != null) {
            logger.info("[ValtozottValtoAblak] Rajz/falnézet fül: " + selectedTitle
                    + ", tabHash=" + System.identityHashCode(aktivRajz));
            alkalmazAktivRajzTervezoDock(aktivRajz, adatfrissitesIs);
        } else if (!"Táblázat".equals(selectedTitle) && !"p4".equals(JelenlegiPerspektiva)) {
            ensureP4SimpleLayout();
            JelenlegiPerspektiva = "p4";
            Atmeretez();
            SwingUtilities.invokeLater(() -> mentFlexDockAllapot());
        }
        frissitRajzNezetMenuLathato();
    }

    private void FrissitTabKontenerLathatosag() {
        boolean vanFul = ValtoAblak.getTabCount() > 0;
        /* Üres fülsor mellett a lebegő MDI ablakok a TartalomTerulet-en vannak — ha csak vanFul alapján
         * rejtenénk el, eltűnne az utolsó „kivált” ablak is (csak háttérkép látszana). */
        boolean vanLebegoBelsokeret = TartalomTerulet.getAllFrames().length > 0;
        TartalomTerulet.setOpaque(false);
        ValtoAblak.setOpaque(false);
        ValtoAblak.setBackground(new Color(0, 0, 0, 0));
        ValtoAblak.setVisible(vanFul);
        INFOTXT.setVisible(vanFul);
        TartalomTerulet.setVisible(vanFul || vanLebegoBelsokeret);
        if (!vanFul) {
            TartalomTerulet.revalidate();
            MozgatoFelulet.revalidate();
        }
        MozgatoFelulet.repaint();
        TartalomTerulet.repaint();
    }

    private void AlkalmazTemaMindenFulre() {
        for (int i = 0; i < ValtoAblak.getTabCount(); i++) {
            Component comp = ValtoAblak.getComponentAt(i);
            AppTheme.styleFrameTree(comp);
        }
    }
    
    public void Atmeretez() {
        int x = this.getWidth();
        int y = this.getHeight();
        // Biztonsági mentés (RaktarRenddszer3): háttér MozgatoFelületen offsetelve; viewport méret külön.
        hatter_img.setLocation(-80, -205);
        if (flexDockUiActive) {
            viewport.setBounds(0, 0, x - 20, y - 60);
        }
        MozgatoFelulet.setSize(x, y);
        if (!TeljesKepernyo.getState()) {
            TartalomTerulet.setSize(x - 16, y - 60);
        }
        ValtoAblak.setSize(x - 14, y - 87);
        INFOTXT.setLocation(5, y - 83);
        AlkalmazTemaMindenFulre();
        TartalomTerulet.setOpaque(false);
        ValtoAblak.setOpaque(false);
        ValtoAblak.setBackground(new Color(0, 0, 0, 0));
        MozgatoFelulet.moveToBack(hatter_img);
        ValtoAblak.repaint();
        updateFloatingDesktopBounds();
    }

    public static void main(String args[]) {
        System.setProperty("user.timezone", "Europe/Budapest");
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Budapest"));
        java.awt.EventQueue.invokeLater(() -> {
            final Betolto splash;
            try {
                splash = Betolto.megnyit();
            } catch (Throwable ex) {
                InditasEllenorzes.varatlanHiba(ex);
                return;
            }
            // A festés lefusson, mielőtt a kapcsolatellenőrzés lefoglalja az EDT-t.
            java.awt.EventQueue.invokeLater(() -> inditasABetoltoAlatt(splash));
        });
    }

    private static void inditasABetoltoAlatt(Betolto splash) {
        boolean folytathato;
        try {
            folytathato = InditasEllenorzes.ellenoriz(splash::bezar);
        } catch (Throwable ex) {
            splash.bezar();
            InditasEllenorzes.varatlanHiba(ex);
            return;
        }
        if (!folytathato) {
            splash.bezar();
            System.exit(1);
            return;
        }
        if (!splash.nyitva()) {
            Betolto ujra = Betolto.megnyit();
            java.awt.EventQueue.invokeLater(() -> felepitEsMegjelenit(ujra));
            return;
        }
        felepitEsMegjelenit(splash);
    }

    private static void felepitEsMegjelenit(Betolto splash) {
        inditasiBetoltes = true;
        try {
            KezeloFelulet ablak = new KezeloFelulet();
            java.awt.Window eloterbeHozando;
            if ((ablak.getExtendedState() & javax.swing.JFrame.MAXIMIZED_BOTH) != javax.swing.JFrame.MAXIMIZED_BOTH) {
                ablak.setExtendedState(ablak.getExtendedState() | javax.swing.JFrame.MAXIMIZED_BOTH);
            }
            if (TrustedDeviceService.isTrustedDevice(ablak)) {
                String trustedUser = TrustedDeviceService.getTrustedUserName();
                if (trustedUser != null && !trustedUser.isEmpty()) {
                    ablak.AlkalmazFelhasznaloBeallitasok(trustedUser);
                } else {
                    ablak.Teljes();
                }
                eloterbeHozando = ablak;
            } else {
                ablak.setVisible(false);
                KepernyoZarAblak = new KepernyoZar(ablak, 1, "");
                eloterbeHozando = KepernyoZarAblak.frame;
                ablak.inaktivKileptetes = new InaktivKileptetes(ablak);
            }
            splash.bezar();
            megjelenitEsEloterbeHoz(eloterbeHozando);
        } catch (Mysql.InditasiHiba ex) {
            bezarBetolto(splash);
            InditasEllenorzes.poolSikertelen(ex.getCause());
            System.exit(1);
        } catch (Throwable ex) {
            bezarBetolto(splash);
            InditasEllenorzes.varatlanHiba(ex);
        } finally {
            inditasiBetoltes = false;
        }
    }

    private static void bezarBetolto(Betolto splash) {
        if (splash == null) {
            return;
        }
        try {
            splash.bezar();
        } catch (Throwable ignored) {
            // A hibaablak akkor is megnyíljon, ha a betöltő bezárása nem sikerült.
        }
    }

    private static void megjelenitEsEloterbeHoz(java.awt.Window ablak) {
        ablak.setVisible(true);
        ablak.toFront();
        ablak.requestFocus();
        ablak.setAlwaysOnTop(true);
        ablak.setAlwaysOnTop(false);
    }

    public static void updateAllTablesInAllFrames(Font newFont) {
    for (Frame frame : JFrame.getFrames()) {
        if (frame instanceof JFrame) {
            JFrame jFrame = (JFrame) frame;
            // Frissítsd a teljes komponens fát
            SwingUtilities.updateComponentTreeUI(jFrame);
            // Iterálj végig a tartalomkomponenseken
            updateTablesRecursively(jFrame.getContentPane(), newFont);
        }
    }
}

private static void updateTablesRecursively(Component comp, Font newFont) {
    if (comp instanceof JTable) {
        JTable table = (JTable) comp;
        table.setFont(newFont);
        table.setRowHeight(newFont.getSize() + 10);
        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setFont(newFont);
        }
        table.updateUI();
    } else if (comp instanceof Container) {
        for (Component child : ((Container) comp).getComponents()) {
            updateTablesRecursively(child, newFont);
        }
    }
}
    
    
    public void BetmuretAtallitas(int fontSize) {
        Font newFont = new Font("Calibri Light", 1, fontSize);
        updateAllTablesInAllFrames(newFont);
        rowHeight = fontSize + 10; // Dinamikusan állítjuk a sor magasságát

        // UIManager beállítások új komponensekhez
        UIManager.put("Label.font", newFont);
        UIManager.put("Button.font", newFont);
        UIManager.put("TextField.font", newFont);
        UIManager.put("TextArea.font", newFont);
        UIManager.put("CheckBox.font", newFont);
        UIManager.put("RadioButton.font", newFont);
        UIManager.put("ComboBox.font", newFont);
        UIManager.put("TabbedPane.font", newFont);
        UIManager.put("Table.font", newFont);
        UIManager.put("List.font", newFont);
        UIManager.put("Tree.font", newFont);
        UIManager.put("Menu.font", newFont);
        UIManager.put("MenuItem.font", newFont);
        UIManager.put("PopupMenu.font", newFont);
        UIManager.put("MenuBar.font", newFont);
        UIManager.put("TableHeader.font", newFont);
        UIManager.put("TabbedPane.tabInsets", new Insets(5, 15, 5, 15));
        // A füleket tartalmazó „tab sáv” körüli margó
        UIManager.put("TabbedPane.tabAreaInsets", new Insets(5, 5, 5, 5));
        // A belső tartalom körüli margó
        UIManager.put("TabbedPane.contentBorderInsets", new Insets(5, 5, 5, 5));


        // UIManager nem támogatja a JTable és JTree sor magasságát, ezért egyedi beállítást kell használni
        UIManager.put("Table.rowHeight", rowHeight);
        UIManager.put("Tree.rowHeight", rowHeight);
        updateMenuFont(MenuSav, newFont);
        System.out.print(UjAnyagBtn.getFont().getSize() + "\r\n");
        // Az összes aktív JFrame frissítése
        for (Frame frame : JFrame.getFrames()) {
            if (frame instanceof JFrame) { // Ellenőrizzük, hogy JFrame típusú-e
                JFrame jFrame = (JFrame) frame;
                SwingUtilities.updateComponentTreeUI(jFrame);
                jFrame.repaint();

                // Menü frissítése
                JMenuBar menuBar = jFrame.getJMenuBar();
                if (menuBar != null) {
                    updateMenuFont(menuBar, newFont);
                }

                // Komponensek frissítése (beleértve JTable és JTree)
                updateComponentFont(jFrame.getContentPane(), newFont);
            }
        }
    }

    private static void updateMenuFont(JComponent component, Font font) {
        component.setFont(font);

        // Ha a komponens JMenu, akkor a getMenuComponents()-et kell használni
        if (component instanceof JMenu) {
            JMenu menu = (JMenu) component;
            for (Component child : menu.getMenuComponents()) {
                if (child instanceof JComponent) {
                    updateMenuFont((JComponent) child, font);
                } else {
                    child.setFont(font);
                }
            }
        } else {
            // Egyéb JComponent esetén a getComponents()-et használjuk
            for (Component child : component.getComponents()) {
                if (child instanceof JComponent) {
                    updateMenuFont((JComponent) child, font);
                } else {
                    child.setFont(font);
                }
            }
        }
    }


    private static void updateComponentFont(Component component, Font font) {
        if (component == null) return;

        component.setFont(font);

        if (component instanceof JLabel) {
            ((JLabel) component).setFont(font);
        } else if (component instanceof JTable) {
            JTable table = (JTable) component;
            table.setFont(font);
            table.setRowHeight(rowHeight);
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setFont(font);
                header.setPreferredSize(new Dimension(header.getPreferredSize().width, rowHeight));
            }
        } else if (component instanceof JTree) {
            JTree tree = (JTree) component;
            tree.setFont(font);
            tree.setRowHeight(rowHeight);
            updateTreeRenderer(tree, font);
        }

        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                updateComponentFont(child, font);
            }
        }
    }

    private static void updateTreeRenderer(JTree tree, Font font) {
        TreeCellRenderer renderer = tree.getCellRenderer();
        if (renderer instanceof DefaultTreeCellRenderer) {
            DefaultTreeCellRenderer treeRenderer = (DefaultTreeCellRenderer) renderer;
            treeRenderer.setFont(font);
            tree.setCellRenderer(treeRenderer);
        }
    }

    // **Ez a metódus garantálja, hogy minden új JTable és JTree is a megfelelő magasságot kapja**
    public static void applyGlobalRowHeight(JComponent component) {
        if (component instanceof JTable) {
            ((JTable) component).setRowHeight(rowHeight);
        } else if (component instanceof JTree) {
            ((JTree) component).setRowHeight(rowHeight);
        }
    }

    public void AlkalmazFelhasznaloBeallitasok(String nev) {
        ValtoAblak.setName(nev);
        logger.info("Belépett: " + nev);
        if (nev.equals("Borota György")) {
            Teljes();
            BorotaGyorgy();
        } else if (nev.equals("Szalai Norbert")) {
            Teljes();
            BorotaGyorgy();
            SzalaiNorbert();
        } else {
            Teljes();
        }
        TeljesKepernyo.setSelected(true);
        MappaEll();
        frissitEmailMenuJelzes();
        frissitNyitottEmailAblakok();
    }

    /** A főablak bezárása csak a Kilépés gomb után történhet meg. */
    public static void kilepesCsakMegerositesUtan(javax.swing.JFrame ablak) {
        if (ablak != null) {
            ablak.setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        }
    }

    private void kilepesMegerositese() {
        kilepesCsakMegerositesUtan(this);
        new KilepesBelso(this);
    }

    public void KilepesMentessel() {
        try {
            if (emailMenuRefreshTimer != null) {
                emailMenuRefreshTimer.stop();
            }
            leallitEmailIdleFigyelo();
            // Biztosítjuk, hogy a háttérben futó rajz-DB írások befejeződnek a kilépés előtt,
            // különben elveszhetnek a friss módosítások (UI az új DB-architektúra szerint
            // nem blokkolt; itt egyszer, kontrolláltan várunk a sor ürítésére).
            try {
                RajzKezeles.Tervezo.varjMindenDbIrasBefejezeset(8000);
            } catch (Exception ignore) { }
            if (flexDockUiActive) {
                mentAlapTarSzelAranySzinkron();
                mentElemTarSzelAranySzinkron();
                PerspectiveManager pm = PerspectiveManager.getInstance();
                if (!P4.equals(pm.getCurrentPerspectiveName())) {
                    pm.loadPerspective(P4, false);
                }
                JelenlegiPerspektiva = P4;
                Atmeretez();
                viewport.revalidate();
                viewport.repaint();
                pm.setCurrentPerspective(P4, true);
            }
            mentFlexDockAllapot();
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Kilépés előtti elrendezésmentés közben hiba történt.", ex);
        } finally {
            try {
                setVisible(false);
                dispose();
            } finally {
                System.exit(0);
            }
        }
    }

    private void initBetoltesUvegPanel() {
        betoltesUvegPanel = new JPanel(new GridBagLayout());
        betoltesUvegPanel.setOpaque(true);
        betoltesUvegPanel.setBackground(new Color(20, 28, 38, 110));
        betoltesUvegPanel.addMouseListener(new MouseAdapter() {});

        JPanel kartya = new JPanel();
        kartya.setLayout(new BoxLayout(kartya, BoxLayout.Y_AXIS));
        kartya.setOpaque(true);
        kartya.setBackground(new Color(245, 250, 255));
        kartya.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(143, 170, 201), 1),
            BorderFactory.createEmptyBorder(18, 26, 18, 26)
        ));

        betoltesProgressBar = new JProgressBar();
        betoltesProgressBar.setIndeterminate(false);
        betoltesProgressBar.setStringPainted(false);
        betoltesProgressBar.setPreferredSize(new Dimension(268, 22));
        betoltesProgressBar.setMaximumSize(new Dimension(340, 24));
        betoltesProgressBar.setAlignmentX(Component.CENTER_ALIGNMENT);

        kartya.add(betoltesProgressBar);
        kartya.add(Box.createVerticalStrut(14));

        betoltesUzenetLabel = new JLabel("Betöltés folyamatban...");
        betoltesUzenetLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        betoltesUzenetLabel.setForeground(new Color(30, 44, 60));
        betoltesUzenetLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        betoltesUzenetLabel.setOpaque(false);
        kartya.add(betoltesUzenetLabel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.anchor = GridBagConstraints.CENTER;
        betoltesUvegPanel.add(kartya, gbc);

        setGlassPane(betoltesUvegPanel);
        betoltesUvegPanel.setVisible(false);
    }

    public void MutatBetoltesUzenet(String uzenet) {
        if (betoltesUvegPanel == null) {
            return;
        }
        betoltesUzenetLabel.setText(uzenet);
        if (betoltesProgressBar != null) {
            betoltesProgressBar.setIndeterminate(true);
        }
        betoltesUvegPanel.setVisible(true);
        betoltesUvegPanel.revalidate();
        betoltesUvegPanel.repaint();
    }

    public void ElrejtBetoltesUzenet() {
        if (betoltesUvegPanel == null) {
            return;
        }
        if (betoltesProgressBar != null) {
            betoltesProgressBar.setIndeterminate(false);
        }
        betoltesUvegPanel.setVisible(false);
    }
    public void SzalaiNorbert() {
        LeltarMenu.setVisible(false);
        RaktarAdatlapokMenu.setVisible(false);
        UjAnyagBtn.setVisible(false);
        TermekekMenu.setVisible(false);
        jMenu4.setVisible(false);
    }
    
    public void BorotaGyorgy() {
        //Font menuFont = new Font("Segoe UI", Font.BOLD, 16);
        int meret = 20;
        BetmuretAtallitas(meret);
        BetuMeret = meret;

        MenuSav.revalidate();
        MenuSav.repaint();

        TermekKateg.setVisible(false);
        UjFoKategoriaMenu.setVisible(false);
        jMenu2.setVisible(false);
        jMenu8.setVisible(false);
        jMenu5.setVisible(false);
        jMenu6.setVisible(false);
        jMenu10.setVisible(false);
        jMenu7.setVisible(false);
        BeallitasokBtn.setVisible(false);
    }
    
    public void Teljes() {
        //BetmuretAtallitas(12);
        int meret = 14;
        BetmuretAtallitas(meret);
        BetuMeret = meret;

        MenuSav.revalidate();
        MenuSav.repaint();

        TermekKateg.setVisible(true);
        UjFoKategoriaMenu.setVisible(true);
        jMenu2.setVisible(true);
        jMenu4.setVisible(true);
        jMenu8.setVisible(true);
        jMenu5.setVisible(true);
        jMenu6.setVisible(true);
        jMenu10.setVisible(true);
        jMenu7.setVisible(true);
        BeallitasokBtn.setVisible(true);
        LeltarMenu.setVisible(true);
        RaktarAdatlapokMenu.setVisible(true);
        UjAnyagBtn.setVisible(true);
        TermekekMenu.setVisible(true);
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JMenuItem AfaKulcsBtn;
    private javax.swing.JMenuItem AlkalmazottakBtn;
    private javax.swing.JMenuItem AnyagVisszaIrMenu;
    private javax.swing.JCheckBoxMenuItem AutoProgramIndit;
    private javax.swing.JCheckBoxMenuItem AutoteljKep;
    private javax.swing.JMenu BeallitasokBtn;
    private javax.swing.JMenuItem BeszalittokList;
    private javax.swing.JMenuItem ElolegBtn;
    private javax.swing.JMenuItem EszkozokListaja;
    private javax.swing.JMenu FajlMenu;
    private javax.swing.JMenuItem FiokValtas;
    private javax.swing.JMenuItem GLista;
    private javax.swing.JMenuItem GeneralMenu;
    private javax.swing.JMenuItem HozzaferesekBtn;
    public javax.swing.JLabel INFOTXT;
    private javax.swing.JMenuItem KifizetHozzadBtn;
    private javax.swing.JMenuItem Kilepes;
    private javax.swing.JMenuItem LeltarMenu;
    private javax.swing.JMenuItem LeltarMenu1;
    private javax.swing.JMenuItem LeltarMenu2;
    private javax.swing.JMenuItem LeltarMenu3;
    private javax.swing.JMenuItem Letiltasok;
    private javax.swing.JMenuItem LogMenu;
    public static javax.swing.JMenuBar MenuSav;
    public static javax.swing.JLayeredPane MozgatoFelulet;
    private javax.swing.JMenuItem MunkakMenu;
    private javax.swing.JMenuItem RajzKiolvasBtn;
    private javax.swing.JMenuItem RaktarAdatlapokMenu;
    private javax.swing.JMenuItem RaktarAdatlapokMenu1;
    private javax.swing.JMenuItem RaktarAdatlapokMenu2;
    private javax.swing.JMenuItem RaktarAdatlapokMenu4;
    private javax.swing.JMenuItem RaktariGepBeMenu;
    private javax.swing.JMenuItem RendelesKMenu;
    private javax.swing.JMenuItem RendszerBeallitas;
    private javax.swing.JMenuItem RendszerBeallitas1;
    private javax.swing.JMenuItem SzabadsabBtn;
    private javax.swing.JMenuItem SzerszamLista;
    public javax.swing.JDesktopPane TartalomTerulet;
    public javax.swing.JCheckBoxMenuItem TeljesKepernyo;
    private javax.swing.JMenuItem TermekKateg;
    private javax.swing.JMenuItem TermekekListaja;
    private javax.swing.JMenu TermekekMenu;
    private javax.swing.JMenuItem UjAlkalmazottBtn;
    private javax.swing.JMenuItem UjAnyagBtn;
    private javax.swing.JMenuItem UjAnyagKiMenu;
    private javax.swing.JMenuItem UjAnyagKiMenu1;
    private javax.swing.JMenuItem UjBeszallitoBtn;
    private javax.swing.JMenuItem UjEszkozMenu;
    private javax.swing.JMenuItem UjFoKategoriaMenu;
    private javax.swing.JMenuItem UjGepjarmu;
    private javax.swing.JMenuItem UjNapBtn;
    private javax.swing.JMenuItem UjNapBtn2;
    private javax.swing.JMenuItem UjTermekMenu;
    public static javax.swing.JTabbedPane ValtoAblak;
    public Hatterkep hatter_img;
    private javax.swing.JMenu jMenu10;
    private javax.swing.JMenu jMenu11;
    private javax.swing.JMenu jMenu2;
    private javax.swing.JMenu jMenu3;
    private javax.swing.JMenu jMenu4;
    private javax.swing.JMenu jMenu5;
    private javax.swing.JMenu jMenu6;
    private javax.swing.JMenu jMenu7;
    private javax.swing.JMenu jMenu8;
    private javax.swing.JPopupMenu.Separator jSeparator1;
    private javax.swing.JPopupMenu.Separator jSeparator2;
    private javax.swing.JPopupMenu.Separator jSeparator3;
    private javax.swing.JPopupMenu.Separator jSeparator4;
    private javax.swing.JPopupMenu.Separator jSeparator5;
    private javax.swing.JPopupMenu.Separator jSeparator6;
    private javax.swing.JPopupMenu.Separator jSeparator7;
    private javax.swing.JPopupMenu.Separator jSeparator8;
    private javax.swing.JPopupMenu.Separator jSeparator9;
    private javax.swing.JMenuItem ujGeneralMenu;
    private javax.swing.JMenuItem ujKategoria;
    private javax.swing.JMenuItem ujMunkabtn;
    private javax.swing.JMenuItem ujSzerszam;
    // End of variables declaration//GEN-END:variables

    
    public String SzamAtir(Double szam) {
        String beir;

        if ((szam / 1000000000) >= 1) {
            logger.info("1-es \r\n");
            beir = Double.toString(szam).substring(0, 7) + "," + Double.toString(szam).substring(7, Double.toString(szam).length());
        } else if ((szam / 100000000) >= 1) {
            logger.info("2-es \r\n");
            beir = Double.toString(szam).substring(0, 6) + "," + Double.toString(szam).substring(6, Double.toString(szam).length());
        } else if ((szam / 10000000) >= 1) {
            logger.info("3-es \r\n");
            beir = Double.toString(szam).substring(0, 2) + "," + Double.toString(szam).substring(2,4) + "," + Double.toString(szam).substring(5, Double.toString(szam).length());
        } else if ((szam / 1000000) >= 1) {
            logger.info("4-es \r\n");
            beir = Double.toString(szam).substring(0, 1) + "," + Double.toString(szam).substring(1,4) + "," + Double.toString(szam).substring(4, Double.toString(szam).length());
    } else if ((szam / 100000) >= 1) {
            beir = Double.toString(szam).substring(0, 3) + "," + Double.toString(szam).substring(3, Double.toString(szam).length());
        } else if ((szam / 10000) >= 1) {
            beir = Double.toString(szam).substring(0, 2) + "," + Double.toString(szam).substring(2, Double.toString(szam).length());
        } else if ((szam / 1000) >= 1) {
            beir = Double.toString(szam).substring(0, 1) + "," + Double.toString(szam).substring(1, Double.toString(szam).length());
        } else {
            beir = Double.toString(szam);
        }
        return beir;
    }
}
