package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import javax.imageio.ImageIO;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.flexdock.docking.DockingManager;
import org.flexdock.perspective.Perspective;
import org.flexdock.perspective.PerspectiveManager;
import ui.theme.AppTheme;

public class Tervezo extends javax.swing.JInternalFrame {
    public static final Logger logger = Logger.getLogger(Tervezo.class.getName());
    private static final double FAL_IKON_SOROLAS_TAV_CM = 7.1; // 71 mm szerelvény középtávolság
    private static final double FAL_IKON_SOROLAS_KUSZOB_PX = 10.0;
    public static final ExecutorService FAL_NEZET_SYNC_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "falnezet-sync");
        t.setDaemon(true);
        return t;
    });
    public static final ExecutorService FAL_NEZET_PERSIST_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "falnezet-persist");
        t.setDaemon(true);
        return t;
    });
    public static final ExecutorService RAJZ_TORLES_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "rajz-torles");
        t.setDaemon(true);
        return t;
    });
    /** Általános DB háttérmunka (AdatAtir, jelölő-betöltés stb.) — egyetlen szál, FIFO sorrend. */
    public static final ExecutorService RAJZ_DB_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "rajz-db");
        t.setDaemon(true);
        return t;
    });

    /**
     * Várja, amíg az összes függőben lévő rajz-DB háttérművelet befejeződik.
     * Kilépés (és igény szerint a "mentés" gomb) előtt hívjuk meg, hogy semmilyen
     * felhasználói módosítás se vesszen el.
     * @param maxVarakozasMs felső korlát; ha lejár, visszatérünk akkor is, ha van még munka.
     */
    public static void varjMindenDbIrasBefejezeset(long maxVarakozasMs) {
        long deadline = System.currentTimeMillis() + Math.max(0, maxVarakozasMs);
        ExecutorService[] sorok = new ExecutorService[]{
                RAJZ_DB_EXECUTOR, FAL_NEZET_PERSIST_EXECUTOR, FAL_NEZET_SYNC_EXECUTOR, RAJZ_TORLES_EXECUTOR
        };
        for (ExecutorService es : sorok) {
            long hatra = deadline - System.currentTimeMillis();
            if (hatra <= 0) {
                hatra = 1;
            }
            try {
                java.util.concurrent.Future<?> jelzo = es.submit(() -> { /* sorvégi jelző */ });
                jelzo.get(hatra, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (java.util.concurrent.TimeoutException te) {
                logger.warning("DB háttérsor időtúllépéssel zárult — lehet, hogy van még feldolgozatlan munka.");
                return;
            } catch (Exception ignore) {
                // a többi sort is megvárjuk
            }
        }
    }
    private static final long FAL_NEZET_MINIMAP_POZICIO_INTERVAL_MS = 250L;
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }
    

    KezeloFelulet FoAblak;
    Border EredetiBorder = null;
    int EredetiH = 0;
    int EredetiW = 0;
    Image EredetiIcon;
    JLabel kep = new JLabel();
    ImageIcon Eicon;
    int allapot = -1;
    /** A méretarány vonala le van zárva, a valós hossz még hiányzik. */
    private boolean meretaranySzakaszKesz;
    /** Árajánlat „Mérés rajzról”: a hosszmérés (allapot 3→4) eredménye méterben. */
    private Consumer<Double> ajanlatHosszMeresKeszen;
    /** Árajánlat „Mérés rajzról”: Escape / megszakítás visszatérés. */
    private Runnable ajanlatHosszMeresMegszakitva;
    int x1 = 0;
    int y1 = 0;
    int x2 = 0;
    int y2 = 0;
    int kijelolesStartX = -1;
    int kijelolesStartY = -1;
    boolean kijelolesHuzas = false;
    /** Pontválasztás közben: késleltetett képernyő-nagyító */
    private RajzPontNagyito pontNagyito;
    /** Jobb egérgomb + húzás: tervrajz görgetése a JScrollPane-ban */
    private boolean jobbGombGorgetAktiv = false;
    private Point jobbGombGorgetUtolsoKepernyo = null;
    /** Nyomvonal: bal egérgomb 1 s a falvonalon → falnézet (jobb gomb = segéd mérés). */
    private static final int FAL_LEFORDULAS_HOSSZU_LENYOM_MS = 1000;
    private static final int FAL_LEFORDULAS_HOSSZU_LENYOM_TOLERANCIA_PX = 12;
    private javax.swing.Timer falLefordulasHosszuLenyomTimer;
    private int falLefordulasLenyomX;
    private int falLefordulasLenyomY;
    private boolean falLefordulasHosszuLenyomLefutott;
    private boolean falLefordulasHosszuLenyomElnyelKlik;
    /** Több eszköz nyomvonal: színek a teljes szakasz lezárásáig (Space folytatás nem vált). */
    private java.util.Random tobbEszkozRajzSzinRand;
    private final LinkedHashMap<String, Color> tobbEszkozRajzSzinPerEszkoz = new LinkedHashMap<>();
    private boolean referenciaMeresAktiv = false;
    private int referenciaMeresX = 0;
    private int referenciaMeresY = 0;
    double marany = 0.0;
    double Belmagassag = 0.0;
    public RajzOlvasoTabla Tabla;
    public EszkozTar EszkozTarAblak;
    public MegjelenitesTar MegjelenitesTarAblak;
    public KedvencekTar KedvencekTarAblak;
    public RajzAlapTar RajzAlapTarAblak;
    int DolgozoTetel = 0;
    public int OlvasTipus;
    Color DolgozoSzin;
    String DolgozoSzinN;
    String MunkaId = "";
    String RajzId = "";
    /** Nem null → falnézet ablak (fázis C); alaprajz meta a rekordban. */
    private FalNezetKontext falNezetKontext;
    /** A megnyitott rajz képfájljának abszolút útvonala (ecset/radír háttér forrása); nem a rajzelem.ertek. */
    private String rajzForrasKepAbszolutUtvonal = "";
    /** A „Háttérkép” mappa rekord id-je (rajzelem); alatta vannak a háttér-vonalak/szövegek. */
    public int hatterMappaId = -1;
    /** A fa szerint a Háttérkép ág aktív-e (szerkesztő eszközök engedélye). */
    private volatile boolean hatterSzerkesztesFokusz = false;
    /** Ecset/radír (állapot 48–49): utolsó háttérkép-pixel pozíció */
    private int hatterEcsetUtolsoIx = -1;
    private int hatterEcsetUtolsoIy = -1;
    /** Háttér vektor mozgatás (53) */
    private RajzElem hatterMozgatElem = null;
    private int hatterMozgatOrigX1;
    private int hatterMozgatOrigX2;
    private int hatterMozgatOrigY1;
    private int hatterMozgatOrigY2;
    private int hatterMozgatStartLX;
    private int hatterMozgatStartLY;
    private boolean szovegAzonnaliPozicionalasAktiv = false;
    private boolean szovegPozicionalasUtanKattintasElnyel = false;
    /** Rajzelem mozgatás (54) – alaprajz és falnézet. */
    private RajzElem elemMozgatElem = null;
    /** 54: háttérréteg (szöveg, vonal, alakzat) – nem szinkron ikon. */
    private boolean elemMozgatHatterReteg = false;
    private int elemMozgatOrigX1;
    private int elemMozgatOrigX2;
    private int elemMozgatOrigY1;
    private int elemMozgatOrigY2;
    private int elemMozgatStartLX;
    private int elemMozgatStartLY;
    /** Falnézet ikon mozgatás: kezdő középpont (logikai, padlótól). */
    private double elemMozgatStartCxLog;
    private double elemMozgatStartCyPadloLog;
    /** Sorolt csoport jelölő mozgatása alaprajzon (54) – csak megjelenítés. */
    private SoroltCsoportRajzInfo soroltMozgatCsoport = null;
    private int soroltMozgatStartX;
    private int soroltMozgatStartY;
    private int soroltMozgatOrigDx;
    private int soroltMozgatOrigDy;
    private FalNezetMinimapAblak falNezetMinimapAblak;
    private SoroltMinimapAblak soroltMinimapAblak;
    /** Csoport tartalom kulcs – ugyanazon csoportId mellett is frissül, ha bővül a csoport. */
    private String soroltMinimapUtolsoKulcs = "";
    private BufferedImage falNezetMinimapKep;
    private boolean falNezetMinimapAdatBeallitva = false;
    private long falNezetMinimapUtolsoPozicionalasMs = 0L;
    private String falNezetMinimapIkonNevCache = null;
    private String falNezetMinimapIkonRefCache = "";
    private java.awt.event.ComponentAdapter falNezetMinimapPozicioFigyelo;
    private InternalFrameAdapter falNezetMinimapAblakFigyelo;
    private javax.swing.Timer falNezetFaFrissitesTimer;
    private javax.swing.Timer falNezetAlaprajzJeloloFrissitesTimer;
    private javax.swing.Timer falNezetAlaprajzFaFrissitesTimer;
    private final Map<String, String> eszkozIkonAdatCache = new HashMap<>();
    private int falNezetIkonSzabadWLog = -1;
    private int falNezetIkonSzabadHLog = -1;
    private boolean falNezetIkonSorolasEloAktiv = false;
    private boolean faliSzerelesTeruletMod = false;
    /** Kijelölt / utoljára rajzolt helyiség-mappa (szerelvény öröklés). */
    int aktivHelyisegMappaId = 0;
    String helyisegRajzNev = "Helyiség";
    boolean helyisegKiegeszites = false;
    boolean helyisegElsoSzoba = false;
    int helyisegVarazsloLepes = 0;
    /** Falnézeten lerakott elem id — alaprajzi pozíció után a varázsló ehhez köt. */
    int helyisegVarazsloFalNezetElemId = 0;
    /** Igaz: kötődoboz falválasztásnál bármely (korábbi) fal is választható, nem csak a helyiség saját falai. */
    boolean helyisegKdBarmelyFal = false;
    final Map<Integer, List<int[]>> helyisegTeglalapok = new HashMap<>();
    /**
     * Ha false, fülváltáskor elég a rajz repaint (a sorolt csoport meta már naprakész).
     * Falnézet / kapcsolat / sorolás módosítás után {@link #jelolAlaprajzSoroltMegjelenitesModosult()}.
     */
    private volatile boolean alaprajzSoroltMegjelenitesFrissitesKell = true;
    private FalIkonElhelyezes falNezetUtolsoIkonElhelyezes = null;
    private int falNezetSorolasEloSzomszedId = -1;
    private int falNezetSorolasEloSzomszedX1;
    private int falNezetSorolasEloSzomszedX2;
    private int falNezetSorolasEloSzomszedY1;
    private int falNezetSorolasEloSzomszedY2;
    /** Ecset/radír egy vonás előtti pixelállapot + DB útvonal (visszavonás) */
    private BufferedImage hatterEcsetUndoSnap = null;
    private String hatterEcsetUndoPath = "";
    /** Ecset/radír méret háttérkép-pixelben. */
    private float hatterEcsetMeretPx = 18f;
    private static final int RAJZ_UNDO_MAX = 3;
    private final ArrayDeque<Runnable> rajzUndoVerem = new ArrayDeque<>(4);
    /** Falnézetből lerakott ikon alaprajzi gyors pozicionálás (63). */
    private int alaprajzGyorsPozFalNezetElemId = -1;
    private int alaprajzGyorsPozFalElemId = -1;
    private int alaprajzGyorsPozJeloloMeretPx = 0;
    private double alaprajzGyorsPozMerolegesOffsetPx = 18.0;
    private double alaprajzGyorsPozFalAlapPontX = 0.0;
    private double alaprajzGyorsPozFalAlapPontY = 0.0;
    private int alaprajzGyorsPozIdeiglenesFalNezetElemId = 0;
    private boolean alaprajzGyorsPozMentesVarValosId = false;
    /** Az a falnézet Tervezo, ahonnan az alaprajzi pozicionálás indult – pozicionálás után ide ugrunk vissza. */
    private Tervezo gyorsPozVisszaFalNezet = null;
    private final AtomicInteger ideiglenesFalNezetElemId = new AtomicInteger(0);
    private final AtomicInteger ideiglenesAlaprajzElemId = new AtomicInteger(0);
    /** Falelem -> kapcsolt falnézet bejegyzések cache; háttérszálon frissül, az EDT csak olvassa. */
    private volatile Map<Integer, List<FalKapcsolatFaBejegyzes>> falKapcsolatCache = java.util.Collections.emptyMap();
    /** Egyszerre csak egy async kapcsolat-frissítés fusson. */
    private final java.util.concurrent.atomic.AtomicBoolean falKapcsolatFrissitesFut = new java.util.concurrent.atomic.AtomicBoolean(false);
    /** Ha a cache-frissítés alatt újabb meghívás jön, jelezze, hogy be kell-e ütemezni egy újabbat. */
    private final java.util.concurrent.atomic.AtomicBoolean falKapcsolatFrissitesUjraKell = new java.util.concurrent.atomic.AtomicBoolean(false);
    String EszkozNev = "";
    /** Igaz, ha a most lerakandó ikon egy villamos szekrény (lakáselosztó) – lerakás után megnyílik a szekrény-nézet. */
    public boolean szekrenyEszkozLerakas = false;
    /** Falnézet: szekrény lerakása után alaprajzi pozicionálás, majd szekrény-nézet megnyitása. */
    private boolean varakozoSzekrenyMegnyitas = false;
    private String varakozoSzekrenyMegnyitasNev;
    /**
     * Több eszköz egy nyomvonalon: amikor üres, csak az {@link #EszkozNev} kerül lerakásra.
     * Amikor nem üres, minden mentett egyenes szakasszal egyszerre létrejön egy-egy szakasz
     * minden további eszközből is (azonos kezdő- és végponttal).
     */
    public final java.util.List<String> tobbEszkozNevek = new java.util.ArrayList<>();
    /** A mini nyomvonal-fa aktuális hierarchiája; mentéskor ez alapján készülnek a rajzelem alárendelések. */
    private TobbEszkozNyomvonalNode tobbEszkozNyomvonalFa = null;

    /** Sima eszközválasztás: ne maradjon aktív a korábbi nyomvonal-csoport. */
    public void torolTobbEszkozRajzMod() {
        tobbEszkozNevek.clear();
        tobbEszkozNyomvonalFa = null;
        torolTobbEszkozSzinMunkamenet();
    }

    public void beallitNyomvonalFat(TobbEszkozNyomvonalNode fa) {
        tobbEszkozNyomvonalFa = fa;
        tobbEszkozNevek.clear();
        if (fa != null) {
            for (TobbEszkozNyomvonalNode gy : fa.gyerekek) {
                if (gy != null && gy.nev != null && !gy.nev.isBlank()) {
                    tobbEszkozNevek.add(gy.nev);
                }
            }
        }
    }

    /**
     * Helyiség-varázsló táp: kábel eszköz aktív, töréspontos rajzolás (bal = következő pont, jobb = kész).
     */
    public void inditTapNyomvonalRajzolast(String kabelNev, TobbEszkozNyomvonalNode fa) {
        if (kabelNev == null || kabelNev.isBlank()) {
            return;
        }
        torolTobbEszkozRajzMod();
        EszkozNev = kabelNev;
        if (fa != null) {
            beallitNyomvonalFat(fa);
        }
        String tipus = FoAblak.mysql.Leker("eszkozok", "tipus",
                "WHERE nev='" + kabelNev.replace("'", "''") + "'");
        boolean magassaggal = "Egyenes - Magassággal".equals(tipus);
        allapot = magassaggal ? 5 : 12;
        helyisegVarazsloLepes = HelyisegVarazslo.LEPES_TAP;
        if (TervRajzLabel instanceof TervRajz rajz) {
            rajz.folyamatos = 0;
            rajz.icon = null;
        }
        if (EszkozTarAblak != null && EszkozTarAblak.magassagpanel != null) {
            EszkozTarAblak.magassagpanel.setVisible(magassaggal);
        }
        if (NyomvonalSzinService.kellUjSzin(DolgozoSzin)) {
            NyomvonalSzinService.alkalmazAutomatikusSzin(this);
        }
        megjegyezUtolsoRajzMod(allapot, "Tápnyomvonal: " + kabelNev);
        frissitAllapotUzenet("Tápnyomvonal (" + kabelNev
                + "): első kattintás = kezdőpont, további bal katt = töréspont, jobb klikk = kész.");
    }

    public String[] helyisegSzinKod() {
        String szin = "0,0,0";
        if (DolgozoSzin != null) {
            szin = DolgozoSzin.getRed() + "," + DolgozoSzin.getGreen() + "," + DolgozoSzin.getBlue();
        }
        return new String[] {"0", szin};
    }

    public static final class TobbEszkozNyomvonalNode {
        public final String nev;
        public final java.util.List<TobbEszkozNyomvonalNode> gyerekek;

        public TobbEszkozNyomvonalNode(String nev, java.util.List<TobbEszkozNyomvonalNode> gyerekek) {
            this.nev = nev == null ? "" : nev;
            this.gyerekek = new java.util.ArrayList<>();
            if (gyerekek != null) {
                for (TobbEszkozNyomvonalNode gy : gyerekek) {
                    if (gy != null && gy.nev != null && !gy.nev.isEmpty()) {
                        this.gyerekek.add(gy);
                    }
                }
            }
        }

        public TobbEszkozNyomvonalNode masolat() {
            java.util.List<TobbEszkozNyomvonalNode> ujGyerekek = new java.util.ArrayList<>();
            for (TobbEszkozNyomvonalNode gy : gyerekek) {
                ujGyerekek.add(gy.masolat());
            }
            return new TobbEszkozNyomvonalNode(nev, ujGyerekek);
        }

        public java.util.List<String> leszarmazottNevek() {
            java.util.List<String> nevek = new java.util.ArrayList<>();
            gyujtLeszarmazottNevek(this, nevek);
            return nevek;
        }

        private static void gyujtLeszarmazottNevek(TobbEszkozNyomvonalNode node, java.util.List<String> nevek) {
            for (TobbEszkozNyomvonalNode gy : node.gyerekek) {
                nevek.add(gy.nev);
                gyujtLeszarmazottNevek(gy, nevek);
            }
        }
    }
    private int utolsoRajzMod = Integer.MIN_VALUE;
    private String utolsoRajzModStatus = "";
    DefaultTreeModel model = null;
    DefaultMutableTreeNode gyoker = null;
    
    public Tervezo(KezeloFelulet foAblak, ImageIcon icon, String Munkaid, String Rajzid) {
        this(foAblak, icon, Munkaid, Rajzid, null, null);
    }

    public Tervezo(KezeloFelulet foAblak, ImageIcon icon, String Munkaid, String Rajzid, String megnyitottRajzKepFajlAbszolutUtvonal) {
        this(foAblak, icon, Munkaid, Rajzid, megnyitottRajzKepFajlAbszolutUtvonal, null);
    }

    public Tervezo(KezeloFelulet foAblak, ImageIcon icon, String Munkaid, String Rajzid,
            String megnyitottRajzKepFajlAbszolutUtvonal, FalNezetKontext falKontext) {
        falNezetKontext = falKontext;
        rajzForrasKepAbszolutUtvonal = "";
        if (megnyitottRajzKepFajlAbszolutUtvonal != null && !megnyitottRajzKepFajlAbszolutUtvonal.trim().isEmpty()) {
            rajzForrasKepAbszolutUtvonal = new File(megnyitottRajzKepFajlAbszolutUtvonal.trim()).getAbsolutePath();
        }
        EredetiIcon = iconToImage(icon);
        MunkaId = Munkaid;
        RajzId = Rajzid;
        Eicon = icon;
        initComponents();
        initKijelolesHuzasListener();
        regisztralAramkorEscBillentyu();
        AppTheme.styleFrameTree(this);
        //balpanel.setVisible(false);
        //kep.setText("próba");
        kep.setLocation(10, 10);
        //kep.setVisible(true);
        kep.setSize(25,25);
        kep.setVisible(false);
        Gorgeto.add(kep,0);
        Gorgeto.repaint();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png")));
        FoAblak = foAblak;
        regisztralFoAblak(foAblak);
        this.setLocation(100, 100);
        Beill();
        MeretBeallitas();
        hatterMappaId = biztositsHatterMappa();
        RajzElem gyokerAdat = new RajzElem(-2, "Projekt rajz", (TervRajz) TervRajzLabel, 0);
        gyoker = new DefaultMutableTreeNode(gyokerAdat);
        RajzElemekGyors(gyoker);
        model = new DefaultTreeModel(gyoker);
        if (falNezetKontext != null) {
            SwingUtilities.invokeLater(this::syncSoroltCsoportok);
        }
        frissitHatterAlapFromDb();
        EredetiH = TervRajzLabel.getIcon().getIconHeight();
        EredetiW = TervRajzLabel.getIcon().getIconWidth();
        ((TervRajz) TervRajzLabel).setMegjelenitettRajzMeret(EredetiW, EredetiH);
        logger.info("Erdeti méretek: " + EredetiH + " - " + EredetiW + "\r\n");
        mentRajzKepMeretAdatbazisba();
        if (falNezetKontext == null) {
            szinkronizalMobilRajzIkonok();
            feltoltMobilRajzElonezet();
        }
        EredetiIcon = iconToImage(TervRajzLabel.getIcon());
        MeretArany.setVisible(false);
        //EszkozTar.setVisible(false);
        int Ikon_m = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzok", "ikon_meret", "WHERE id='"+RajzId+"'"));
        if (Ikon_m <= 0) {
            Ikon_m = alapertelmezettFalNezetIkonMeret();
        }
        ((TervRajz) TervRajzLabel).hosszusag = Ikon_m;
        ((TervRajz) TervRajzLabel).szelesseg = Ikon_m;
        String ikonBase = FoAblak.one_drive == null ? "" : FoAblak.one_drive.trim();
        if ("Nincs".equalsIgnoreCase(ikonBase)) {
            ikonBase = "";
        }
        if (!ikonBase.isEmpty() && !ikonBase.endsWith("\\") && !ikonBase.endsWith("/")) {
            ikonBase = ikonBase + "\\";
        }
        ((TervRajz) TervRajzLabel).ikonAlapMappa = ikonBase.isEmpty() ? "" : ikonBase + "Kepek\\Villamos_icon";
        String maranyS = FoAblak.mysql.Leker("rajzok", "marany", "WHERE id='"+RajzId+"'");
        RajzAlapTarAblak = new RajzAlapTar(FoAblak, this);
        if (falNezetKontext != null) {
            marany = falNezetKontext.marany();
            allapot = -1;
            MeretArany.setVisible(false);
            TervRajz falRajz = (TervRajz) TervRajzLabel;
            falRajz.falNezetMod = true;
            falRajz.falNezetCim = falNezetKontext.falCim();
            falRajz.falNezetFalHosszCm = falNezetKontext.falHosszCm();
            falRajz.falNezetMagassagCm = falNezetKontext.falMagassagCm();
            falRajz.falNezetMarany = falNezetKontext.marany();
            setTitle("Falnézet – " + falNezetKontext.falCim());
            frissitAllapotUzenet("Falnézet: X = fal mentén, Y = magasság. Dupla katt falra: csak alaprajzon.");
        } else if(!maranyS.equals("0")) {
            //marany = Funkciok.SzovegDoublera(maranyS);
            double kulonbseg = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "nagyitas", "WHERE id='"+RajzId+"'")) / RajzAlapTarAblak.nagyito.getValue();
            marany = Funkciok.SzovegDoublera(maranyS) * kulonbseg;
            allapot = -1;
            MeretArany.setVisible(false);
            frissitAllapotUzenet("Rajz betöltve. Dupla kattintás fal szakaszra: falnézet.");
        } else {
            jelezMeretaranyKell();
        }
        RajzAlapTarAblak.nagyito.setValue(Funkciok.SzovegSzamma(FoAblak.mysql.Leker("rajzok", "beall_nagyitas", "WHERE id='"+RajzId+"'")));
        if (falNezetKontext != null) {
            TervRajz falRajz = (TervRajz) TervRajzLabel;
            double vh = FalNezetKoordinata.vaszonLogMagassagPx(
                    falNezetKontext.falMagassagCm(), falNezetKontext.marany());
            for (RajzElem e : falRajz.Elemek) {
                if (e != null && e.getId() > 0) {
                    FalNezetKoordinata.konvertalElemLogPadlora(e, vh);
                }
            }
            ComponentAdapter falNezetMeretFigyelo = new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    meretezFalNezetKitoltesre();
                }
            };
            TervRajzLabel.addComponentListener(falNezetMeretFigyelo);
            if (Gorgeto != null && Gorgeto.getViewport() != null) {
                Gorgeto.getViewport().addComponentListener(falNezetMeretFigyelo);
            }
            int falNezetRajzId = Funkciok.SzovegSzamma(RajzId);
            RajzElemKapcsolatService.applyKapcsolatPoziciokToFalNezetRajz(
                    FoAblak.mysql, falNezetKontext, falNezetRajzId, this);
            javax.swing.SwingUtilities.invokeLater(this::meretezFalNezetKitoltesre);
        }
        if (isAlaprajzMod()) {
            aszinkronFrissitAlaprajzJelolok(this);
            aszinkronFrissitFalKapcsolatCache();
        }
        installRajzNyilGorgetes();
        installRajzVisszavonBillentyu();
        installRajzModIsmetlesBillentyu();
        installRajzMegszakitasBillentyu();
        installRajzTorlesBillentyu();
        //if(FoAblak.mysql.LekerSzam("rajzelem", "WHERE rajzid='"+Rajzid+"'") > 0) {
                Tabla = new RajzOlvasoTabla(FoAblak, this);
                FoAblak.AtadoPanel = Tabla.getContentPane();
                // Tabla.show();
                
                EszkozTarAblak = new EszkozTar(FoAblak, this);
                csatolFalIkonPozicioSav();
                FoAblak.AtadoPanel2 = EszkozTarAblak.getContentPane();
                betoltProjektAlapMagassagCm();
                // EszkozTarAblak.show();

                MegjelenitesTarAblak = new MegjelenitesTar(FoAblak, this);
                FoAblak.AtadoPanel4 = MegjelenitesTarAblak.getContentPane();

                KedvencekTarAblak = new KedvencekTar(FoAblak, this);
                FoAblak.AtadoPanel5 = KedvencekTarAblak.getContentPane();

                FoAblak.AtadoPanel3 = RajzAlapTarAblak.getContentPane();
                // RajzAlapTarAblak.show();
                
                Tabla.fa.tree.setModel(model);

                logger.info("[Tervezo] FlexDock init. dockAktiv=" + FoAblak.isFlexDockUiActive()
                        + ", mentettP5=" + KezeloFelulet.vanMentettP5RajzDockElrendezes());
                if (!FoAblak.isFlexDockUiActive()) {
                    FoAblak.ensureRajzDockUiAttached();
                    DockingManager.setAutoPersist(true);
                    KezeloFelulet.EnsureP5Registered();
                    PerspectiveManager mgr = PerspectiveManager.getInstance();
                    logger.info("[Tervezo] aktuális perspektíva: " + mgr.getCurrentPerspectiveName());
                    if ("p5".equals(mgr.getCurrentPerspectiveName())) {
                        mgr.setCurrentPerspective("p4", false);
                        logger.info("[Tervezo] current p4-re állítva, hogy a loadPerspective ne térjen vissza korán");
                    }
                    boolean vanMentettElrendezes = KezeloFelulet.vanMentettP5RajzDockElrendezes();
                    mgr.loadPerspective("p5", (org.flexdock.docking.DockingPort) FoAblak.viewport, !vanMentettElrendezes);
                    logger.info("[Tervezo] loadPerspective reset=" + !vanMentettElrendezes);
                    mgr.setCurrentPerspective("p5", true);
                    FoAblak.JelenlegiPerspektiva = "p5";
                    FoAblak.ensureRajzDockViewportReady(mgr);
                    java.awt.Rectangle vb = FoAblak.viewport.getBounds();
                    FoAblak.viewport.setBounds(0, 0, Math.max(1, vb.width - 40), vb.height);
                } else {
                    FoAblak.JelenlegiPerspektiva = "p5";
                }
                // Beill() korábban már kiválasztotta a fület, amikor Tabla még null volt → dock tartalom + fül szinkron.
                SwingUtilities.invokeLater(() -> FoAblak.ValtozottValtoAblak());

        EszkozTarAblak.magassagpanel.setVisible(false);
        SwingUtilities.invokeLater(() -> {
            frissitVisszavonGombAllapot();
            if (RajzAlapTarAblak != null) {
                RajzAlapTarAblak.frissitEszkozAllapotok();
            }
        });
    }

    private RajzPontNagyito getPontNagyito() {
        if (pontNagyito == null) {
            java.awt.Window w = SwingUtilities.getWindowAncestor(TervRajzLabel);
            pontNagyito = new RajzPontNagyito(w != null ? w : FoAblak);
        }
        return pontNagyito;
    }

    private void pontNagyitoMozgasFrissit(java.awt.event.MouseEvent evt) {
        getPontNagyito().mozgas(TervRajzLabel, () -> allapot, evt.getX(), evt.getY());
    }

    private void gorgetTervrajzJobbGombbal(int deltaKepernyoX, int deltaKepernyoY) {
        JScrollBar h = Gorgeto.getHorizontalScrollBar();
        JScrollBar v = Gorgeto.getVerticalScrollBar();
        h.setValue(h.getValue() - deltaKepernyoX);
        v.setValue(v.getValue() - deltaKepernyoY);
    }

    /** ESC: az aktív áramkörhöz rendelés bárhonnan lezárható. */
    private void regisztralAramkorEscBillentyu() {
        try {
            javax.swing.JRootPane rp = getRootPane();
            if (rp == null) {
                return;
            }
            javax.swing.KeyStroke esc = javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0);
            rp.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(esc, "aramkorHozzarendelesStop");
            rp.getActionMap().put("aramkorHozzarendelesStop", new javax.swing.AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (AramkorService.isHozzarendelesAktiv()) {
                        AramkorService.leallit();
                        if (TervRajzLabel != null) {
                            TervRajzLabel.repaint();
                        }
                        frissitAllapotUzenet("Áramkörhöz rendelés befejezve (ESC).");
                    }
                }
            });
        } catch (Exception ignore) {
        }
    }

    private void initKijelolesHuzasListener() {
        TervRajzLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent evt) {
                if (SwingUtilities.isRightMouseButton(evt)) {
                    // Nyomvonal / táp: jobb klikk = kész (vagy görgetés), ne segédméret kék pötty.
                    if (nyomvonalRajzolasJobbKlikkLezaras()) {
                        return;
                    }
                    if (referenciaMeresModAktiv()) {
                        referenciaMeresAktiv = true;
                        referenciaMeresX = evt.getX();
                        referenciaMeresY = evt.getY();
                        if (TervRajzLabel instanceof TervRajz rajz) {
                            rajz.referenciaMeresAktiv = true;
                            rajz.referenciaMeresX1 = referenciaMeresX;
                            rajz.referenciaMeresY1 = referenciaMeresY;
                            rajz.referenciaMeresX2 = referenciaMeresX;
                            rajz.referenciaMeresY2 = referenciaMeresY;
                            rajz.referenciaMeresFelirat = "0 cm";
                        }
                        frissitAllapotUzenet("Mérési referencia beállítva. Mozgasd az egeret a távolság méréséhez.");
                        TervRajzLabel.repaint();
                        return;
                    }
                    jobbGombGorgetAktiv = true;
                    jobbGombGorgetUtolsoKepernyo = evt.getLocationOnScreen();
                    TervRajzLabel.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    return;
                }
                TervRajz rajz = (TervRajz) TervRajzLabel;
                if (allapot == -1 && SwingUtilities.isLeftMouseButton(evt)) {
                    kijelolesStartX = evt.getX();
                    kijelolesStartY = evt.getY();
                    kijelolesHuzas = false;
                    elemMozgatElem = null;
                    rajz.kijelolesDobozAktiv = true;
                    rajz.kijelolesX1 = kijelolesStartX;
                    rajz.kijelolesY1 = kijelolesStartY;
                    rajz.kijelolesX2 = kijelolesStartX;
                    rajz.kijelolesY2 = kijelolesStartY;
                }
            }

            @Override
            public void mouseReleased(MouseEvent evt) {
                if (jobbGombGorgetAktiv && evt.getButton() == MouseEvent.BUTTON3) {
                    jobbGombGorgetAktiv = false;
                    jobbGombGorgetUtolsoKepernyo = null;
                    TervRajzLabel.setCursor(Cursor.getDefaultCursor());
                    return;
                }
                if (allapot == -1 && SwingUtilities.isLeftMouseButton(evt)
                        && kijelolesStartX >= 0 && kijelolesStartY >= 0) {
                    TervRajz rajz = (TervRajz) TervRajzLabel;
                    rajz.kijelolesX2 = evt.getX();
                    rajz.kijelolesY2 = evt.getY();
                    int dx = Math.abs(rajz.kijelolesX2 - rajz.kijelolesX1);
                    int dy = Math.abs(rajz.kijelolesY2 - rajz.kijelolesY1);
                    if (dx > 6 || dy > 6) {
                        kijelolesHuzas = true;
                        Rectangle doboz = new Rectangle(
                                Math.min(rajz.kijelolesX1, rajz.kijelolesX2),
                                Math.min(rajz.kijelolesY1, rajz.kijelolesY2),
                                Math.max(1, dx),
                                Math.max(1, dy)
                        );
                        Set<Integer> ids = rajz.elemekADobozban(doboz);
                        for (RajzElem elem : rajz.Elemek) {
                            elem.Kivalasztott = ids.contains(elem.getId()) ? 1 : 0;
                        }
                        Tabla.fa.selectNodeByIds(ids);
                        frissitFalIkonPozicioSavLathato(false);
                        frissitAllapotUzenet(ids.isEmpty() ? "Nincs elem a kijelölési téglalapban." : (ids.size() + " elem kijelölve."));
                    }
                    rajz.kijelolesDobozAktiv = false;
                    kijelolesStartX = -1;
                    kijelolesStartY = -1;
                    TervRajzLabel.repaint();
                }
            }
        });
        TervRajzLabel.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent evt) {
                if (jobbGombGorgetAktiv && jobbGombGorgetUtolsoKepernyo != null) {
                    Point most = evt.getLocationOnScreen();
                    int dx = most.x - jobbGombGorgetUtolsoKepernyo.x;
                    int dy = most.y - jobbGombGorgetUtolsoKepernyo.y;
                    jobbGombGorgetUtolsoKepernyo = most;
                    gorgetTervrajzJobbGombbal(dx, dy);
                    return;
                }
                if (allapot == -1 && kijelolesStartX >= 0 && kijelolesStartY >= 0
                        && (evt.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0) {
                    TervRajz rajz = (TervRajz) TervRajzLabel;
                    rajz.kijelolesDobozAktiv = true;
                    rajz.kijelolesX1 = kijelolesStartX;
                    rajz.kijelolesY1 = kijelolesStartY;
                    rajz.kijelolesX2 = evt.getX();
                    rajz.kijelolesY2 = evt.getY();
                    TervRajzLabel.repaint();
                }
            }
        });
    }
    
    public void RajzElemek(String MappaId, DefaultMutableTreeNode mappa) {
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "rajzelem",
            Arrays.asList("tipus", "id", "nev", "ertek", "x1", "y1", "x2", "y2", "mappa", "belmagassag", "szin", "megjelenit"),
            "WHERE rajzid='" + RajzId + "' AND mappa='" + MappaId + "'"
        );

        for (Map<String, Object> rec : records) {
            int tipus = Funkciok.SzovegSzamma(rec.get("tipus").toString());
            int id = Funkciok.SzovegSzamma(rec.get("id").toString());
            String nev = rec.get("nev").toString();
            String tipus_nev = rec.get("ertek").toString();
            int x1 = Funkciok.SzovegSzamma(rec.get("x1").toString());
            int y1 = Funkciok.SzovegSzamma(rec.get("y1").toString());
            int x2 = Funkciok.SzovegSzamma(rec.get("x2").toString());
            int y2 = Funkciok.SzovegSzamma(rec.get("y2").toString());
            int Mappa = Funkciok.SzovegSzamma(rec.get("mappa").toString());
            double belm = Funkciok.SzovegDoublera(rec.get("belmagassag").toString());
            String szin = rec.get("szin").toString();
            int megjelenit = Funkciok.SzovegSzamma(rec.get("megjelenit").toString());
            boolean latszo = (megjelenit != 0);

            String[] szinTomb = szin.split(",");
            int[] szine = new int[3];
            for (int i = 0; i < 3; i++) {
                szine[i] = Funkciok.SzovegSzamma(szinTomb[i].trim());
            }

            RajzElem elem;
            if (kellGeometriaiKonstruktor(tipus)) {
                elem = new RajzElem(id, nev, tipus, x1, x2, y1, y2,
                                    new Color(szine[0], szine[1], szine[2]), "Szín",
                                    belm, (TervRajz) TervRajzLabel, Mappa, tipus_nev, latszo);
            } else {
                elem = new RajzElem(id, nev, (TervRajz) TervRajzLabel, Mappa);
                elem.Megjelenit = latszo;
                elem.Tipus = tipus;
                elem.Tipus_nev = tipus_nev;
            }

            DefaultMutableTreeNode hozza = new DefaultMutableTreeNode(elem);
            mappa.add(hozza);

            // Rekurzív hívás, ha vannak gyermek elemek
            if (FoAblak.mysql.LekerSzam("rajzelem", "WHERE rajzid='" + RajzId + "' AND mappa='" + id + "'") > 0) {
                RajzElemek(id + "", hozza);
            }
        }

    }
    
    public void RajzElemekGyors(DefaultMutableTreeNode gyokerNode) {
        if (hatterMappaId <= 0) {
            hatterMappaId = biztositsHatterMappa();
        }
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "rajzelem",
            Arrays.asList("tipus", "id", "nev", "ertek", "x1", "y1", "x2", "y2", "mappa", "belmagassag", "szin", "megjelenit"),
            "WHERE rajzid='" + RajzId + "'"
        );
        
        if (records == null || records.isEmpty()) {
            return;
        }
        
        Map<Integer, List<Map<String, Object>>> gyerekekMap = new HashMap<>();
        Set<Integer> idSet = new HashSet<>();
        for (Map<String, Object> rec : records) {
            int parentId = Funkciok.SzovegSzamma(rec.get("mappa").toString());
            gyerekekMap.computeIfAbsent(parentId, k -> new java.util.ArrayList<>()).add(rec);
            idSet.add(Funkciok.SzovegSzamma(rec.get("id").toString()));
        }

        gyokerNode.removeAllChildren();

        Map<String, Object> hatterFolderRec = null;
        for (Map<String, Object> rec : records) {
            if (Funkciok.SzovegSzamma(rec.get("id").toString()) == hatterMappaId) {
                hatterFolderRec = rec;
                break;
            }
        }
        if (hatterFolderRec != null) {
            egyRajzFaCsomopont(hatterFolderRec, gyokerNode, gyerekekMap);
        }

        RajzElem hazElem = new RajzElem(-1, "Ház elemek", (TervRajz) TervRajzLabel, 0);
        ((TervRajz) TervRajzLabel).Elemek.remove(hazElem);
        DefaultMutableTreeNode hazFa = new DefaultMutableTreeNode(hazElem);
        gyokerNode.add(hazFa);

        List<Map<String, Object>> top = gyerekekMap.get(0);
        if (top != null) {
            for (Map<String, Object> rec : top) {
                int rid = Funkciok.SzovegSzamma(rec.get("id").toString());
                if (rid == hatterMappaId) {
                    continue;
                }
                egyRajzFaCsomopont(rec, hazFa, gyerekekMap);
            }
        }

        // Árva mappa (pl. alaprajzi helyiség-id a falnézeten): Ház elemek alá + DB javítás.
        List<Integer> arvaIds = new ArrayList<>();
        for (Map.Entry<Integer, List<Map<String, Object>>> entry : gyerekekMap.entrySet()) {
            int parentId = entry.getKey();
            if (parentId == 0 || idSet.contains(parentId)) {
                continue;
            }
            for (Map<String, Object> rec : entry.getValue()) {
                int rid = Funkciok.SzovegSzamma(rec.get("id").toString());
                if (rid == hatterMappaId) {
                    continue;
                }
                rec.put("mappa", "0");
                egyRajzFaCsomopont(rec, hazFa, gyerekekMap);
                arvaIds.add(rid);
            }
        }
        if (!arvaIds.isEmpty() && FoAblak != null && FoAblak.mysql != null) {
            final List<Integer> javitando = new ArrayList<>(arvaIds);
            RAJZ_DB_EXECUTOR.execute(() -> {
                for (int id : javitando) {
                    try {
                        FoAblak.mysql.AdatAtir("rajzelem", "mappa", "0", "WHERE id='" + id + "'");
                    } catch (Exception ex) {
                        logger.log(Level.WARNING, "Árva falnézet mappa javítás sikertelen: id=" + id, ex);
                    }
                }
            });
        }
    }

    private void egyRajzFaCsomopont(Map<String, Object> rec, DefaultMutableTreeNode parentNode,
            Map<Integer, List<Map<String, Object>>> gyerekekMap) {
        int tipus = Funkciok.SzovegSzamma(rec.get("tipus").toString());
        int id = Funkciok.SzovegSzamma(rec.get("id").toString());
        String nev = rec.get("nev").toString();
        String tipus_nev = rec.get("ertek").toString();
        int x1 = Funkciok.SzovegSzamma(rec.get("x1").toString());
        int y1 = Funkciok.SzovegSzamma(rec.get("y1").toString());
        int x2 = Funkciok.SzovegSzamma(rec.get("x2").toString());
        int y2 = Funkciok.SzovegSzamma(rec.get("y2").toString());
        int mappa = Funkciok.SzovegSzamma(rec.get("mappa").toString());
        double belm = Funkciok.SzovegDoublera(rec.get("belmagassag").toString());
        String szin = rec.get("szin").toString();
        int megjelenit = Funkciok.SzovegSzamma(rec.get("megjelenit").toString());
        boolean latszo = (megjelenit != 0);

        int[] szine = parseRajzSzinRgb(szin);

        RajzElem elem;
        if (kellGeometriaiKonstruktor(tipus)) {
            elem = new RajzElem(id, nev, tipus, x1, x2, y1, y2,
                    new Color(szine[0], szine[1], szine[2]), "Szín",
                    belm, (TervRajz) TervRajzLabel, mappa, tipus_nev, latszo);
        } else {
            elem = new RajzElem(id, nev, (TervRajz) TervRajzLabel, mappa);
            elem.Megjelenit = latszo;
            elem.Tipus = tipus;
            elem.Tipus_nev = tipus_nev;
        }

        DefaultMutableTreeNode ujNode = new DefaultMutableTreeNode(elem);
        parentNode.add(ujNode);
        epitsRajzFa(id, ujNode, gyerekekMap);
        if (isAlaprajzMod() && (PlanWallRules.isFaliSzerelésWall(elem) || elem.Tipus == 1 || elem.Tipus == 2)) {
            epitsFalKapcsolatFaGyerekek(ujNode, id);
        }
    }

    /** A jelenlegi (in-memory) falelem→kapcsolat map. EDT-ről olvasható. */
    public Map<Integer, List<FalKapcsolatFaBejegyzes>> getFalKapcsolatCache() {
        return falKapcsolatCache;
    }

    /**
     * Háttérszálon újratölti a falelem→kapcsolat map-et és EDT-n cseréli a cache-t.
     * Ha látható és időszerű, a fa csomópontjait is újraépíti, miközben megőrzi az expandált állapotot.
     * Ha már fut egy frissítés, csak megjelöli, hogy újra kell.
     */
    public void aszinkronFrissitFalKapcsolatCache() {
        if (!isAlaprajzMod()) {
            falKapcsolatCache = java.util.Collections.emptyMap();
            return;
        }
        if (!falKapcsolatFrissitesFut.compareAndSet(false, true)) {
            falKapcsolatFrissitesUjraKell.set(true);
            return;
        }
        final int alaprajzId = Funkciok.SzovegSzamma(RajzId);
        RAJZ_DB_EXECUTOR.execute(() -> {
            try {
                final Map<Integer, List<FalKapcsolatFaBejegyzes>> friss = RajzElemKapcsolatService
                        .listKapcsolatokForAlaprajz(FoAblak.mysql, alaprajzId);
                javax.swing.SwingUtilities.invokeLater(() -> {
                    falKapcsolatCache = friss;
                    // A fa-t egy következő ListaFrissit hívás úgyis újraépíti a friss cache-szel,
                    // ezért itt nem nyúlunk a tree state-hez (megőrizve az expandált állapotot).
                });
            } finally {
                falKapcsolatFrissitesFut.set(false);
                if (falKapcsolatFrissitesUjraKell.compareAndSet(true, false)) {
                    aszinkronFrissitFalKapcsolatCache();
                }
            }
        });
    }

    /** Fali szerelés / falvonal alá: kapcsolt falnézet tételek a fában. */
    private void epitsFalKapcsolatFaGyerekek(DefaultMutableTreeNode falNode, int falElemId) {
        int alaprajzId = Funkciok.SzovegSzamma(RajzId);
        if (alaprajzId <= 0 || falElemId <= 0) {
            return;
        }
        for (FalKapcsolatFaBejegyzes bejegyzes : RajzElemKapcsolatService.listKapcsolatokForFal(
                FoAblak.mysql, alaprajzId, falElemId)) {
            falNode.add(new DefaultMutableTreeNode(bejegyzes));
        }
    }

    /**
     * Csak a memóriában lévő {@code Elemek} alapján építi újra a fa csomópontjait — semmilyen DB-műveletet nem végez.
     * Ezzel a {@code ListaFrissit} villámgyorsan fut és nem írja felül a függőben lévő (még nem perzisztált) változtatásokat.
     *
     * <p>A fal-kapcsolat bejegyzéseket egy korábban (lehetőleg háttérszálon) betöltött map-ből veszi; ha {@code null},
     * akkor azokat ebben a hívásban nem építi fel — későbbi háttér-frissítés pótolja őket.</p>
     */
    public void rebuildTreeNodesFromMemory(DefaultMutableTreeNode gyokerNode,
            Map<Integer, List<FalKapcsolatFaBejegyzes>> falKapcsolatMap) {
        if (gyokerNode == null) {
            return;
        }
        if (hatterMappaId <= 0) {
            hatterMappaId = biztositsHatterMappa();
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;

        Map<Integer, List<RajzElem>> gyerekekMap = new HashMap<>();
        RajzElem hatterFolder = null;
        for (RajzElem e : rajz.Elemek) {
            if (e == null) {
                continue;
            }
            int eid = e.getId();
            if (eid == -1 || eid == -2) {
                continue;
            }
            gyerekekMap.computeIfAbsent(e.mappa, k -> new java.util.ArrayList<>()).add(e);
            if (eid == hatterMappaId) {
                hatterFolder = e;
            }
        }

        gyokerNode.removeAllChildren();

        if (hatterFolder != null) {
            DefaultMutableTreeNode hf = new DefaultMutableTreeNode(hatterFolder);
            gyokerNode.add(hf);
            epitsRajzFaMemoria(hatterFolder.getId(), hf, gyerekekMap, falKapcsolatMap);
        }

        RajzElem hazElem = new RajzElem(-1, "Ház elemek", rajz, 0);
        rajz.Elemek.remove(hazElem);
        DefaultMutableTreeNode hazFa = new DefaultMutableTreeNode(hazElem);
        gyokerNode.add(hazFa);

        List<RajzElem> top = gyerekekMap.get(0);
        if (top != null) {
            for (RajzElem e : top) {
                if (e.getId() == hatterMappaId) {
                    continue;
                }
                DefaultMutableTreeNode node = new DefaultMutableTreeNode(e);
                hazFa.add(node);
                epitsRajzFaMemoria(e.getId(), node, gyerekekMap, falKapcsolatMap);
                if (isAlaprajzMod() && falKapcsolatMap != null
                        && (PlanWallRules.isFaliSzerelésWall(e) || e.Tipus == 1 || e.Tipus == 2)) {
                    List<FalKapcsolatFaBejegyzes> kapcs = falKapcsolatMap.get(e.getId());
                    if (kapcs != null) {
                        for (FalKapcsolatFaBejegyzes b : kapcs) {
                            node.add(new DefaultMutableTreeNode(b));
                        }
                    }
                }
            }
        }
    }

    private void epitsRajzFaMemoria(int parentId, DefaultMutableTreeNode parentNode,
            Map<Integer, List<RajzElem>> gyerekekMap,
            Map<Integer, List<FalKapcsolatFaBejegyzes>> falKapcsolatMap) {
        List<RajzElem> gyerekek = gyerekekMap.get(parentId);
        if (gyerekek == null || gyerekek.isEmpty()) {
            return;
        }
        for (RajzElem child : gyerekek) {
            DefaultMutableTreeNode node = new DefaultMutableTreeNode(child);
            parentNode.add(node);
            epitsRajzFaMemoria(child.getId(), node, gyerekekMap, falKapcsolatMap);
            if (isAlaprajzMod() && falKapcsolatMap != null
                    && (PlanWallRules.isFaliSzerelésWall(child) || child.Tipus == 1 || child.Tipus == 2)) {
                List<FalKapcsolatFaBejegyzes> kapcs = falKapcsolatMap.get(child.getId());
                if (kapcs != null) {
                    for (FalKapcsolatFaBejegyzes b : kapcs) {
                        node.add(new DefaultMutableTreeNode(b));
                    }
                }
            }
        }
    }
    
    private void epitsRajzFa(int parentId, DefaultMutableTreeNode parentNode, Map<Integer, List<Map<String, Object>>> gyerekekMap) {
        List<Map<String, Object>> gyerekek = gyerekekMap.get(parentId);
        if (gyerekek == null || gyerekek.isEmpty()) {
            return;
        }
        
        for (Map<String, Object> rec : gyerekek) {
            egyRajzFaCsomopont(rec, parentNode, gyerekekMap);
        }
    }
    
    public void AblakFrissit() {
        if (Tabla != null && Tabla.fa != null) {
            Tabla.fa.ListaFrissit();
        }
        if (MegjelenitesTarAblak != null) {
            MegjelenitesTarAblak.frissit();
        }
        if (isAlaprajzMod()) {
            aszinkronFrissitAlaprajzJelolok(this);
        }
        TervRajzLabel.repaint();
    }
    public void AblakFrissit(int Tipus) {
        if(Tipus == 2) {
            EszkozTarAblak.AblakFrissit();
            logger.info("lefut");
        }
    }

    /** Összerakja a rajz képfájl elérési útját munkamappa + rajzok tábla alapján (OneDrive gyökérrel). */
    private String epitRajzForrasKepUtvonalAdatbazisbol() {
        if (RajzId == null || RajzId.isEmpty()) {
            return "";
        }
        String fajlNev = FoAblak.mysql.Leker("rajzok", "fajl_nev", "WHERE id='" + RajzId + "'");
        if (fajlNev == null || fajlNev.isEmpty() || "null".equalsIgnoreCase(fajlNev)) {
            fajlNev = FoAblak.mysql.Leker("rajzok", "alaprajz", "WHERE id='" + RajzId + "'");
        }
        if (fajlNev == null || fajlNev.isEmpty() || "null".equalsIgnoreCase(fajlNev)) {
            return "";
        }
        String munkaId = FoAblak.mysql.Leker("rajzok", "munkaid", "WHERE id='" + RajzId + "'");
        if (munkaId == null || munkaId.isEmpty() || "null".equalsIgnoreCase(munkaId) || "0".equals(munkaId)) {
            return "";
        }
        String munkaMappa = FoAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='" + munkaId + "'");
        if (munkaMappa == null) {
            munkaMappa = "";
        }
        String generalId = FoAblak.mysql.Leker("munkak", "general", "WHERE id='" + munkaId + "'");
        if (generalId == null) {
            generalId = "";
        }
        String generalMappa = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='" + generalId + "'");
        if (generalMappa == null) {
            generalMappa = "";
        }
        String base = FoAblak.one_drive == null ? "" : FoAblak.one_drive.trim();
        if (base.isEmpty() || "Nincs".equalsIgnoreCase(base)) {
            return "";
        }
        if (!base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "\\";
        }
        return base + "Munkák/" + generalMappa + "/" + munkaMappa + "/" + fajlNev;
    }

    private int biztositsHatterMappa() {
        String exist = FoAblak.mysql.Leker("rajzelem", "id",
                "WHERE rajzid='" + RajzId + "' AND tipus='0' AND nev='Háttérkép'");
        if (exist != null && !exist.isEmpty() && !"null".equalsIgnoreCase(exist)) {
            return Funkciok.SzovegSzamma(exist);
        }
        return FoAblak.mysql.UjAlaprajzElem(RajzId, "0", "Háttérkép", "", "0", "0", "0", "0", "0", 0.0, "0,0,0");
    }

    public void frissitHatterAlapFromDb() {
        String path = rajzForrasKepAbszolutUtvonal;
        if (path == null || path.trim().isEmpty()) {
            path = epitRajzForrasKepUtvonalAdatbazisbol();
        } else {
            path = path.trim();
        }
        if (!path.isEmpty()) {
            File f = new File(path);
            if (!f.isFile()) {
                path = epitRajzForrasKepUtvonalAdatbazisbol();
                if (path != null && !path.isEmpty()) {
                    f = new File(path.trim());
                    if (!f.isFile()) {
                        path = "";
                    }
                } else {
                    path = "";
                }
            }
        }
        String normalized = "";
        if (path != null && !path.isEmpty()) {
            File f = new File(path.trim());
            if (f.isFile()) {
                normalized = f.getAbsolutePath();
            }
        }
        ((TervRajz) TervRajzLabel).setHatterAlapUtvonal(normalized);
        if (!normalized.isEmpty()) {
            rajzForrasKepAbszolutUtvonal = normalized;
        }
    }

    /**
     * A megnyitott rajz rasztere: a PDF-ből már kirenderelt PNG, vagy a képfájl.
     * Hiányzó vagy nem raszter útnál null, kivétel nélkül.
     */
    public File hatterRasterFajl() {
        File sajat = rasterFajl(rajzForrasKepAbszolutUtvonal);
        if (sajat != null) {
            return sajat;
        }
        if (TervRajzLabel instanceof TervRajz rajz) {
            File cache = rasterFajl(rajz.getHatterAlapUtvonalCache());
            if (cache != null) {
                return cache;
            }
        }
        if (FoAblak == null || FoAblak.mysql == null || RajzId == null || RajzId.isBlank()) {
            return null;
        }
        try {
            return rasterFajl(epitRajzForrasKepUtvonalAdatbazisbol());
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static File rasterFajl(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        File fajl = new File(path.trim());
        if (!fajl.isFile()) {
            return null;
        }
        String nev = fajl.getName().toLowerCase(Locale.ROOT);
        if (nev.endsWith(".png") || nev.endsWith(".jpg") || nev.endsWith(".jpeg")
                || nev.endsWith(".gif") || nev.endsWith(".bmp") || nev.endsWith(".webp")
                || nev.endsWith(".tif") || nev.endsWith(".tiff")) {
            return fajl;
        }
        return null;
    }

    public void torolHatterKepFajlt() {
        frissitAllapotUzenet("A háttér a megnyitott rajzfájl képe — nem távolítható el külön.");
    }

    public void valasszHatterKepFajlt() {
        frissitHatterAlapFromDb();
        TervRajzLabel.repaint();
        frissitAllapotUzenet("Háttér újratöltve a megnyitott rajzfájl képéből.");
    }

    public boolean isHatterSzerkesztesFokusz() {
        return hatterSzerkesztesFokusz;
    }

    /** A fa kijelölése alapján: a Háttérkép mappa vagy annak gyermekei között vagyunk-e. */
    public void setHatterSzerkesztesFromTree(TreePath[] paths) {
        hatterSzerkesztesFokusz = false;
        if (paths == null || hatterMappaId <= 0) {
            return;
        }
        for (TreePath path : paths) {
            Object last = path.getLastPathComponent();
            if (!(last instanceof DefaultMutableTreeNode)) {
                continue;
            }
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) last;
            while (node != null) {
                Object uo = node.getUserObject();
                if (uo instanceof RajzElem el) {
                    if (el.getId() == hatterMappaId || el.mappa == hatterMappaId) {
                        hatterSzerkesztesFokusz = true;
                        return;
                    }
                }
                node = (DefaultMutableTreeNode) node.getParent();
            }
        }
    }

    private int logikaiX(java.awt.event.MouseEvent evt) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (isFalNezetMod()) {
            return rajz.kepLogKoordFalNezetbol(evt.getX(), evt.getY())[0];
        }
        double o = rajz.Oszto;
        if (o <= 0) {
            o = 1;
        }
        return (int) Math.round(evt.getX() / o);
    }

    private int logikaiY(java.awt.event.MouseEvent evt) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (isFalNezetMod()) {
            return rajz.kepLogKoordFalNezetbol(evt.getX(), evt.getY())[1];
        }
        double o = rajz.Oszto;
        if (o <= 0) {
            o = 1;
        }
        return (int) Math.round(evt.getY() / o);
    }

    public int getHatterEcsetMeretPx() {
        return Math.max(1, Math.round(hatterEcsetMeretPx));
    }

    public void setHatterEcsetMeretPx(int ujMeretPx) {
        hatterEcsetMeretPx = Math.max(1f, Math.min(ujMeretPx, 240));
    }

    private void frissitHatterEcsetKurzor(java.awt.event.MouseEvent evt) {
        if (!(TervRajzLabel instanceof TervRajz r)) {
            return;
        }
        if (evt == null || allapot != 48 && allapot != 49 || !r.vanHatterAlapKep()) {
            r.clearHatterEcsetKurzor();
            return;
        }
        r.setHatterEcsetKurzor(evt.getX(), evt.getY(), hatterEcsetMeretPx, allapot == 49);
    }

    private void hatterEcsetRajzolEsRepaint(TervRajz r, int ix1, int iy1, int ix2, int iy2, boolean radir) {
        Color ec = DolgozoSzin != null ? DolgozoSzin : Color.BLACK;
        Rectangle dirty = r.hatterEcsetSzakasz(ix1, iy1, ix2, iy2, ec, radir, hatterEcsetMeretPx);
        if (dirty != null && dirty.width > 0 && dirty.height > 0) {
            TervRajzLabel.repaint(dirty.x, dirty.y, dirty.width, dirty.height);
        } else {
            TervRajzLabel.repaint();
        }
    }

    private void mozgatHatterElemAktualisPont(MouseEvent evt) {
        if (hatterMozgatElem == null) {
            return;
        }
        int lx = logikaiX(evt);
        int ly = logikaiY(evt);
        int dx = lx - hatterMozgatStartLX;
        int dy = ly - hatterMozgatStartLY;
        RajzElem e = hatterMozgatElem;
        if (e.Tipus == TervRajz.TIPUS_HATTER_SZOVEG) {
            e.EgyenesX1 = hatterMozgatOrigX1 + dx;
            e.EgyenesY1 = hatterMozgatOrigY1 + dy;
        } else {
            e.EgyenesX1 = hatterMozgatOrigX1 + dx;
            e.EgyenesX2 = hatterMozgatOrigX2 + dx;
            e.EgyenesY1 = hatterMozgatOrigY1 + dy;
            e.EgyenesY2 = hatterMozgatOrigY2 + dy;
        }
    }

    private void mentHatterKeziRajz() {
        TervRajz r = (TervRajz) TervRajzLabel;
        if (!r.vanHatterNyitottPixelSzerkesztes()) {
            return;
        }
        String ut = r.getHatterAlapUtvonalCache();
        if (ut == null || ut.isEmpty()) {
            return;
        }
        try {
            File pref = new File(ut);
            File out = pref;
            String nm = pref.getName().toLowerCase(Locale.ROOT);
            if (!nm.endsWith(".png")) {
                String stem = pref.getName().replaceFirst("\\.[^.]+$", "");
                File parent = pref.getParentFile();
                if (parent == null) {
                    parent = new File(".");
                }
                out = new File(parent, stem + "_szerk.png");
            }
            BufferedImage buf = r.getHatterSzerkesztettRasterRef();
            if (buf == null) {
                return;
            }
            ImageIO.write(buf, "png", out);
            r.setHatterAlapUtvonal(out.getAbsolutePath());
            rajzForrasKepAbszolutUtvonal = out.getAbsolutePath();
            frissitAllapotUzenet("Háttérkép (kép) mentve: " + out.getName());
            feltoltMobilRajzElonezet();
        } catch (IOException ex) {
            logger.log(Level.SEVERE, "Háttérkép mentés sikertelen", ex);
            frissitAllapotUzenet("Háttérkép mentése sikertelen.");
        }
    }

    private void hatterElemPozicioAdatbazisba(RajzElem e) {
        if (e == null || e.getId() <= 0) {
            return;
        }
        final int id = e.getId();
        final int x1 = e.EgyenesX1;
        final int x2 = e.EgyenesX2;
        final int y1 = e.EgyenesY1;
        final int y2 = e.EgyenesY2;
        RAJZ_DB_EXECUTOR.execute(() -> {
            FoAblak.mysql.AdatAtir("rajzelem", "x1", String.valueOf(x1), "WHERE id='" + id + "'");
            FoAblak.mysql.AdatAtir("rajzelem", "x2", String.valueOf(x2), "WHERE id='" + id + "'");
            FoAblak.mysql.AdatAtir("rajzelem", "y1", String.valueOf(y1), "WHERE id='" + id + "'");
            FoAblak.mysql.AdatAtir("rajzelem", "y2", String.valueOf(y2), "WHERE id='" + id + "'");
        });
    }

    /** Falnézetben mentett elem → {@code rajz_elem_kapcsolat} + alaprajz jelölő frissítés. */
    void ertesitFalNezetSzinkron(int elemId, RajzElem elem) {
        if (!isFalNezetMod() || falNezetKontext == null || elemId <= 0 || elem == null) {
            return;
        }
        if (!RajzElemKapcsolatService.isSzinkronizalhatoTipus(elem.Tipus)) {
            return;
        }
        final int falNezetRajzId = Funkciok.SzovegSzamma(RajzId);
        final FalNezetKontext ctx = falNezetKontext;
        final int tipus = elem.Tipus;
        final String nev = elem.nev != null ? elem.nev : "";
        final int x1 = elem.EgyenesX1;
        final int x2 = elem.EgyenesX2;
        final int y1 = elem.EgyenesY1;
        final int y2 = elem.EgyenesY2;
        final double belm = elem.Belm != null ? elem.Belm : 0.0;
        TervRajzLabel.repaint();
        FAL_NEZET_SYNC_EXECUTOR.execute(() -> {
            try {
                RajzElemKapcsolatService.syncFromFalNezetElementSnapshot(
                        FoAblak.mysql, ctx, falNezetRajzId, elemId, tipus, nev, x1, x2, y1, y2, belm);
                SwingUtilities.invokeLater(() -> {
                    if (!isDisplayable()) {
                        return;
                    }
                    utemezKapcsoltAlaprajzJeloloFrissitest();
                    utemezKapcsoltAlaprajzFaFrissitest();
                    TervRajzLabel.repaint();
                });
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Falnézet szinkron sikertelen", ex);
                SwingUtilities.invokeLater(() -> frissitAllapotUzenet("Falnézet szinkron sikertelen."));
            }
        });
    }

    private void utemezKapcsoltAlaprajzJeloloFrissitest() {
        if (!isFalNezetMod() || falNezetKontext == null) {
            return;
        }
        if (falNezetAlaprajzJeloloFrissitesTimer == null) {
            falNezetAlaprajzJeloloFrissitesTimer = new javax.swing.Timer(900, e -> frissitKapcsoltAlaprajzJelolok());
            falNezetAlaprajzJeloloFrissitesTimer.setRepeats(false);
        }
        falNezetAlaprajzJeloloFrissitesTimer.restart();
    }

    private void utemezKapcsoltAlaprajzFaFrissitest() {
        if (!isFalNezetMod() || falNezetKontext == null) {
            return;
        }
        if (falNezetAlaprajzFaFrissitesTimer == null) {
            falNezetAlaprajzFaFrissitesTimer = new javax.swing.Timer(3500, e -> frissitKapcsoltAlaprajzFa());
            falNezetAlaprajzFaFrissitesTimer.setRepeats(false);
        }
        falNezetAlaprajzFaFrissitesTimer.restart();
    }

    void frissitKapcsoltAlaprajzFa() {
        if (!isFalNezetMod() || falNezetKontext == null) {
            return;
        }
        Tervezo alap = findNyitottTervezoRajzId(falNezetKontext.alaprajzRajzId());
        if (alap != null && alap.Tabla != null && alap.Tabla.fa != null) {
            alap.Tabla.fa.ListaFrissit();
        }
    }

    void frissitKapcsoltAlaprajzJelolok() {
        if (!isFalNezetMod() || falNezetKontext == null) {
            return;
        }
        Tervezo alap = findNyitottTervezoRajzId(falNezetKontext.alaprajzRajzId());
        if (alap == null) {
            return;
        }
        if (alap.allapot == 63) {
            // Élő alaprajzi pozicionálás közben halasszuk a frissítést.
            utemezKapcsoltAlaprajzJeloloFrissitest();
            return;
        }
        alap.jelolAlaprajzSoroltMegjelenitesModosult();
        aszinkronFrissitAlaprajzJelolok(alap);
    }

    /** Alaprajzi jelölők / sorolt csoport megjelenítés újraszámolása szükséges (falnézet szerkesztés, láthatóság, stb.). */
    public void jelolAlaprajzSoroltMegjelenitesModosult() {
        alaprajzSoroltMegjelenitesFrissitesKell = true;
    }

    void alaprajzSoroltMegjelenitesFrissitve() {
        alaprajzSoroltMegjelenitesFrissitesKell = false;
    }

    /** Háttérszálon betölti a jelölőket és EDT-n alkalmazza — nem blokkolja az UI-t. */
    public static void aszinkronFrissitAlaprajzJelolok(Tervezo alap) {
        if (alap == null || !alap.isAlaprajzMod()) {
            return;
        }
        final int alaprajzId = Funkciok.SzovegSzamma(alap.RajzId);
        final double maranyHint = alap.marany;
        final FoSzal.Mysql mysql = alap.FoAblak.mysql;
        RAJZ_DB_EXECUTOR.execute(() -> {
            final RajzElemKapcsolatService.AlaprajzJelolokSnapshot snap =
                    RajzElemKapcsolatService.loadAlaprajzJelolokSnapshot(mysql, alaprajzId, maranyHint);
            javax.swing.SwingUtilities.invokeLater(() -> {
                if (alap.allapot == 63) {
                    // Ha közben élő pozicionálásba léptünk, ne piszkáljuk a listát; később lefut újra.
                    return;
                }
                RajzElemKapcsolatService.applyAlaprajzJelolokSnapshot(alap, snap);
                alap.TervRajzLabel.repaint();
            });
        });
        // A fa-cache (falelem→kapcsolat) frissítése ugyanezen alapon megy — szintén háttérben.
        alap.aszinkronFrissitFalKapcsolatCache();
    }

    public Tervezo findNyitottTervezoRajzId(int rajzId) {
        if (rajzId <= 0 || FoAblak == null || FoAblak.ValtoAblak == null) {
            return null;
        }
        for (int i = 0; i < FoAblak.ValtoAblak.getTabCount(); i++) {
            Component comp = FoAblak.ValtoAblak.getComponentAt(i);
            if (comp instanceof Tervezo t && Funkciok.SzovegSzamma(t.RajzId) == rajzId) {
                return t;
            }
        }
        return null;
    }

    public Tervezo findNyitottFalNezetAblak(int alaprajzId, int falElemId) {
        if (alaprajzId <= 0 || falElemId <= 0 || FoAblak == null) {
            return null;
        }
        if (FoAblak.ValtoAblak != null) {
            for (int i = 0; i < FoAblak.ValtoAblak.getTabCount(); i++) {
                Tervezo t = falNezetAblakKomponensbol(FoAblak.ValtoAblak.getComponentAt(i), alaprajzId, falElemId);
                if (t != null) {
                    return t;
                }
            }
        }
        if (FoAblak.TartalomTerulet != null) {
            for (javax.swing.JInternalFrame frame : FoAblak.TartalomTerulet.getAllFrames()) {
                Tervezo t = falNezetAblakKomponensbol(frame, alaprajzId, falElemId);
                if (t != null) {
                    return t;
                }
            }
        }
        return null;
    }

    private static Tervezo falNezetAblakKomponensbol(Component comp, int alaprajzId, int falElemId) {
        if (comp instanceof Tervezo t && t.falNezetKontextEgyezik(alaprajzId, falElemId)) {
            return t;
        }
        if (comp instanceof java.awt.Container c) {
            for (Component child : c.getComponents()) {
                if (child instanceof Tervezo t && t.falNezetKontextEgyezik(alaprajzId, falElemId)) {
                    return t;
                }
            }
        }
        return null;
    }

    private boolean falNezetKontextEgyezik(int alaprajzId, int falElemId) {
        return isFalNezetMod() && falNezetKontext != null
                && falNezetKontext.alaprajzRajzId() == alaprajzId
                && falNezetKontext.falElemId() == falElemId;
    }

    private FalSzinkronJelolo keresFalSzinkronJelolo(int falNezetElemId) {
        if (falNezetElemId <= 0 || !(TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
            if (jel != null && jel.falNezetElemId == falNezetElemId) {
                return jel;
            }
        }
        return null;
    }

    private FalSzinkronJelolo keresFalSzinkronJeloloBarmilyenId(int falNezetElemId) {
        if (falNezetElemId == 0 || !(TervRajzLabel instanceof TervRajz rajz)) {
            return null;
        }
        for (FalSzinkronJelolo jel : rajz.falSzinkronJelolok) {
            if (jel != null && jel.falNezetElemId == falNezetElemId) {
                return jel;
            }
        }
        return null;
    }

    private void aktivAblakFule() {
        if (FoAblak == null || FoAblak.ValtoAblak == null) {
            return;
        }
        // A dock-újraépítés (revalidate) különben (0,0)-ra állítaná a rajz görgetését – jegyezzük meg és állítsuk vissza.
        final java.awt.Point megorzottScroll = (Gorgeto != null && Gorgeto.getViewport() != null)
                ? Gorgeto.getViewport().getViewPosition() : null;
        // A tabváltási ChangeListener különben az eredeti (nehéz) ValtozottValtoAblak()-ot futtatná.
        FoAblak.kihagyAdatfrissitestKovetkezoTabValtaskor = true;
        for (int i = 0; i < FoAblak.ValtoAblak.getTabCount(); i++) {
            if (FoAblak.ValtoAblak.getComponentAt(i) == this) {
                FoAblak.ValtoAblak.setSelectedIndex(i);
                break;
            }
        }
        // Biztosítjuk, hogy a flag visszaálljon akkor is, ha nem történt index váltás.
        FoAblak.kihagyAdatfrissitestKovetkezoTabValtaskor = false;
        // Ha már aktív volt a fül, a stateChanged nem futott le → kézzel meghívjuk a könnyű verziót,
        // hogy a panelkapcsolás biztosan megtörténjen.
        FoAblak.ValtozottValtoAblakGyors();
        requestFocusInWindow();
        if (megorzottScroll != null) {
            visszaallitGorgetoPozicio(megorzottScroll);
            // Az aszinkron layout-revalidate után még egyszer (a végleges, helyes pozícióra).
            SwingUtilities.invokeLater(() -> visszaallitGorgetoPozicio(megorzottScroll));
        }
    }

    /** A rajz görgetési pozícióját visszaállítja (érvényes tartományra vágva). */
    private void visszaallitGorgetoPozicio(java.awt.Point p) {
        if (Gorgeto == null || Gorgeto.getViewport() == null || p == null) {
            return;
        }
        java.awt.Dimension view = Gorgeto.getViewport().getViewSize();
        java.awt.Dimension ext = Gorgeto.getViewport().getExtentSize();
        int maxX = Math.max(0, view.width - ext.width);
        int maxY = Math.max(0, view.height - ext.height);
        int x = Math.min(Math.max(0, p.x), maxX);
        int y = Math.min(Math.max(0, p.y), maxY);
        Gorgeto.getViewport().setViewPosition(new java.awt.Point(x, y));
    }

    /**
     * Falnézeti szekrény: alaprajzi pozicionálás után nyitja a szekrény szerkesztőt (nem azonnal lerakáskor).
     */
    private void probalVarakozoSzekrenyMegnyit(int falNezetElemId) {
        if (!varakozoSzekrenyMegnyitas || falNezetElemId <= 0) {
            return;
        }
        varakozoSzekrenyMegnyitas = false;
        String nev = varakozoSzekrenyMegnyitasNev != null ? varakozoSzekrenyMegnyitasNev : EszkozNev;
        varakozoSzekrenyMegnyitasNev = null;
        final int elemId = falNezetElemId;
        final String eszkozNev = nev;
        javax.swing.SwingUtilities.invokeLater(() ->
                SzekrenyService.openSzekrenyFromIcon(FoAblak, Tervezo.this, elemId, eszkozNev));
    }

    /** Falnézeti ikon lerakása: alaprajzi jelölő + kapcsolat (mint a többi szerelvény). */
    private void lerakFalNezetIkonElem(RajzElem elem, String szin, String mappaId,
            FalIkonElhelyezes elhelyezes, boolean szekrenyMegnyitasPozicioUtan) {
        if (elem == null || !isFalNezetMod()) {
            return;
        }
        // Helyiség-varázsló: pozíció után más lépés jön — ne nyíljon meg azonnal a szekrény-nézet.
        boolean varazsloSzekreny = helyisegVarazsloLepes == HelyisegVarazslo.LEPES_SZEKRENY;
        if (szekrenyMegnyitasPozicioUtan && !varazsloSzekreny) {
            varakozoSzekrenyMegnyitas = true;
            varakozoSzekrenyMegnyitasNev = elem.getName();
        }
        if (helyisegVarazsloLepes == HelyisegVarazslo.LEPES_SZEKRENY
                || helyisegVarazsloLepes == HelyisegVarazslo.LEPES_KD) {
            helyisegVarazsloFalNezetElemId = elem.getId();
        }
        inditAlaprajziGyorsPozicionalasAzonnal(elem);
        mentFalNezetIkonAszinkron(elem, szin, mappaId, elhelyezes, true);
    }

    private void inditAlaprajziGyorsPozicionalasFalNezetLerakasUtan(int falNezetElemId) {
        if (!isFalNezetMod() || falNezetKontext == null || falNezetElemId <= 0) {
            return;
        }
        final int alaprajzId = falNezetKontext.alaprajzRajzId();
        final int falElemId = falNezetKontext.falElemId();
        Tervezo alap = findNyitottTervezoRajzId(alaprajzId);
        if (alap == null) {
            return;
        }
        alap.gyorsPozVisszaFalNezet = this;
        // Azonnali indítás (inditAlaprajziGyorsPozicionalasAzonnal) után csak a valós DB-id kell.
        if (alap.allapot == 63) {
            if (alap.alaprajzGyorsPozFalNezetElemId != falNezetElemId) {
                alap.alaprajzGyorsPozFalNezetElemId = falNezetElemId;
                alap.frissitAlaprajziGyorsPozEloNezet();
                alap.TervRajzLabel.repaint();
            }
            return;
        }
        FalSzinkronJelolo jel = alap.keresFalSzinkronJelolo(falNezetElemId);
        if (jel != null) {
            inditAlaprajziGyorsPozicionalasJelolorol(alap, jel, falNezetElemId, falElemId);
            return;
        }
        alap.aszinkronFrissitAlaprajzJelolok(alap);
        javax.swing.Timer varakozo = new javax.swing.Timer(180, null);
        final int[] probalkozas = {0};
        varakozo.addActionListener(e -> {
            probalkozas[0]++;
            FalSzinkronJelolo uj = alap.keresFalSzinkronJelolo(falNezetElemId);
            if (uj != null) {
                inditAlaprajziGyorsPozicionalasJelolorol(alap, uj, falNezetElemId, falElemId);
                varakozo.stop();
                return;
            }
            if (probalkozas[0] >= 10) {
                varakozo.stop();
            }
        });
        varakozo.setRepeats(true);
        varakozo.start();
    }

    private static void inditAlaprajziGyorsPozicionalasJelolorol(Tervezo alap, FalSzinkronJelolo jel,
            int falNezetElemId, int falElemId) {
        alap.alaprajzGyorsPozFalNezetElemId = falNezetElemId;
        alap.alaprajzGyorsPozFalElemId = falElemId;
        alap.alaprajzGyorsPozJeloloMeretPx = jel.alaprajzJeloloMeretPx > 0 ? jel.alaprajzJeloloMeretPx : 22;
        alap.alaprajzGyorsPozMerolegesOffsetPx = Math.abs(jel.alaprajzMerolegesOffsetPx) < 0.1
                ? (FalMeretSzamitas.OLDAL_JOBB.equalsIgnoreCase(jel.pozicioOldal) ? -18.0 : 18.0)
                : jel.alaprajzMerolegesOffsetPx;
        double[] alapPont = alap.alaprajzFalraVetitesPont(jel.screenX, jel.screenY);
        alap.alaprajzGyorsPozFalAlapPontX = alapPont[0];
        alap.alaprajzGyorsPozFalAlapPontY = alapPont[1];
        alap.allapot = 63;
        alap.aktivAblakFule();
        alap.frissitAlaprajziGyorsPozEloNezet();
        alap.frissitAllapotUzenet("Alaprajzi pozicionálás: mozgasd merőlegesen a falhoz, görgő = jelölőméret, kattintás = mentés.");
        alap.TervRajzLabel.repaint();
    }

    private void inditAlaprajziGyorsPozicionalasAzonnal(RajzElem falNezetElem) {
        if (!isFalNezetMod() || falNezetKontext == null || falNezetElem == null) {
            return;
        }
        Tervezo alap = findNyitottTervezoRajzId(falNezetKontext.alaprajzRajzId());
        if (alap == null || !(alap.TervRajzLabel instanceof TervRajz alapRajz)) {
            return;
        }
        RajzElem fal = alap.keresRajzElemId(falNezetKontext.falElemId());
        if (fal == null) {
            return;
        }
        double vaszonW = FalNezetKoordinata.vaszonLogSzelessegPx(falNezetKontext.falHosszCm(), falNezetKontext.marany());
        if (vaszonW <= 0.0) {
            return;
        }
        double cxLog = falNezetElem.EgyenesX1 + Math.max(1, falNezetElem.EgyenesX2) / 2.0;
        double alongCm = Math.max(0.0, Math.min(falNezetKontext.falHosszCm(),
                cxLog / vaszonW * falNezetKontext.falHosszCm()));
        java.awt.Point falPont = RajzElemKapcsolatService.wallPointAtCm(
                fal, alongCm, falNezetKontext.falHosszCm(), alapRajz.Oszto > 0.0 ? alapRajz.Oszto : 1.0);
        double[] n = PlanWallRules.wallNormal(
                fal.EgyenesX1 * alapRajz.Oszto, fal.EgyenesY1 * alapRajz.Oszto,
                fal.EgyenesX2 * alapRajz.Oszto, fal.EgyenesY2 * alapRajz.Oszto);
        int markerX = (int) Math.round(falPont.x + n[0] * 18.0);
        int markerY = (int) Math.round(falPont.y + n[1] * 18.0);
        FalElemMeret meret = FalMeretSzamitas.szamol(
                falNezetElem, falNezetKontext.falHosszCm(), falNezetKontext.falMagassagCm(),
                falNezetKontext.marany(), ((TervRajz) TervRajzLabel).Oszto);
        int tempId = falNezetElem.getId();
        FalSzinkronJelolo jel = new FalSzinkronJelolo(
                falNezetKontext.falElemId(), tempId, markerX, markerY,
                falNezetElem.getName(), meret.meretFelirat, meret.pozicioOldal,
                meret.pozicioPeremCm, meret.magassagPadloCm, falNezetElem.Tipus,
                falNezetElem.Tipus_nev, 18.0, 22);
        jel.megjelenit = falNezetElem.Megjelenit;
        alapRajz.falSzinkronJelolok.add(jel);
        alap.alaprajzGyorsPozFalNezetElemId = tempId;
        alap.alaprajzGyorsPozIdeiglenesFalNezetElemId = tempId;
        alap.alaprajzGyorsPozMentesVarValosId = false;
        alap.alaprajzGyorsPozFalElemId = falNezetKontext.falElemId();
        alap.alaprajzGyorsPozJeloloMeretPx = 22;
        alap.alaprajzGyorsPozMerolegesOffsetPx = 18.0;
        alap.alaprajzGyorsPozFalAlapPontX = falPont.x;
        alap.alaprajzGyorsPozFalAlapPontY = falPont.y;
        alap.allapot = 63;
        alap.gyorsPozVisszaFalNezet = this;
        alap.aktivAblakFule();
        alap.frissitAlaprajziGyorsPozEloNezet();
        alap.frissitAllapotUzenet(varakozoSzekrenyMegnyitas
                ? "Szekrény: alaprajzi pozicionálás – mozgasd merőlegesen a falhoz, görgő = méret, kattintás = mentés."
                : "Alaprajzi pozicionálás: mozgasd merőlegesen a falhoz, kattintás = mentés (utána vissza a falnézetre).");
    }

    private void atalakitAlaprajziGyorsPozValosId(int ideiglenesId, int valosId) {
        if (!isFalNezetMod() || falNezetKontext == null || ideiglenesId >= 0 || valosId <= 0) {
            return;
        }
        Tervezo alap = findNyitottTervezoRajzId(falNezetKontext.alaprajzRajzId());
        if (alap == null || !(alap.TervRajzLabel instanceof TervRajz alapRajz)) {
            return;
        }
        for (int i = 0; i < alapRajz.falSzinkronJelolok.size(); i++) {
            FalSzinkronJelolo jel = alapRajz.falSzinkronJelolok.get(i);
            if (jel == null || jel.falNezetElemId != ideiglenesId) {
                continue;
            }
            FalSzinkronJelolo ujId = new FalSzinkronJelolo(
                    jel.falElemId, valosId, jel.screenX, jel.screenY, jel.cimke, jel.meretFelirat,
                    jel.pozicioOldal, jel.pozicioPeremCm, jel.magassagPadloCm, jel.falNezetTipus, jel.iconRef,
                    jel.alaprajzMerolegesOffsetPx, jel.alaprajzJeloloMeretPx);
            ujId.megjelenit = jel.megjelenit;
            alapRajz.falSzinkronJelolok.set(i, ujId);
            break;
        }
        if (alap.alaprajzGyorsPozFalNezetElemId == ideiglenesId) {
            alap.alaprajzGyorsPozFalNezetElemId = valosId;
        }
        if (alap.alaprajzGyorsPozIdeiglenesFalNezetElemId == ideiglenesId) {
            alap.alaprajzGyorsPozIdeiglenesFalNezetElemId = 0;
            if (alap.alaprajzGyorsPozMentesVarValosId) {
                alap.alaprajzGyorsPozFalNezetElemId = valosId;
                alap.mentesAlaprajziGyorsPozicionalas();
                alap.alaprajzGyorsPozMentesVarValosId = false;
                alap.probalVarakozoSzekrenyMegnyit(valosId);
                alap.alaprajzGyorsPozFalNezetElemId = -1;
                alap.alaprajzGyorsPozFalElemId = -1;
                alap.allapot = -1;
            }
        }
        alap.TervRajzLabel.repaint();
    }

    public void initFalNezetMinimap(Tervezo alaprajzAblak) {
        if (!isFalNezetMod() || falNezetKontext == null || Gorgeto == null) {
            return;
        }
        bezarasFalNezetMinimap();
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(this);
        if (w == null) {
            w = FoAblak;
        }
        falNezetMinimapAblak = new FalNezetMinimapAblak(w);
        falNezetMinimapAdatBeallitva = false;
        falNezetMinimapUtolsoPozicionalasMs = 0L;
        falNezetMinimapKep = masolAlaprajzKep(alaprajzAblak);
        falNezetMinimapPozicioFigyelo = new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (falNezetMinimapAblak != null) {
                    falNezetMinimapAblak.pozicional(Tervezo.this);
                }
            }

            @Override
            public void componentMoved(java.awt.event.ComponentEvent e) {
                if (falNezetMinimapAblak != null) {
                    falNezetMinimapAblak.pozicional(Tervezo.this);
                }
            }
        };
        falNezetMinimapAblakFigyelo = new InternalFrameAdapter() {
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                bezarasFalNezetMinimap();
            }

            @Override
            public void internalFrameDeactivated(InternalFrameEvent e) {
                if (falNezetMinimapAblak != null) {
                    falNezetMinimapAblak.elrejt();
                }
            }

            @Override
            public void internalFrameActivated(InternalFrameEvent e) {
                if (falNezetMinimapAblak != null) {
                    falNezetMinimapAblak.megjelenit(Tervezo.this);
                }
            }

            @Override
            public void internalFrameIconified(InternalFrameEvent e) {
                if (falNezetMinimapAblak != null) {
                    falNezetMinimapAblak.elrejt();
                }
            }
        };
        Gorgeto.addComponentListener(falNezetMinimapPozicioFigyelo);
        addComponentListener(falNezetMinimapPozicioFigyelo);
        addInternalFrameListener(falNezetMinimapAblakFigyelo);
        falNezetMinimapAblak.megjelenit(this);
        frissitFalNezetMinimap(-1, -1);
    }

    /** Csak aktív, látható falnézet ablaknál jelenjen meg a lebegő minimap. */
    public static boolean falNezetMinimapLathato(Tervezo falAblak) {
        if (falAblak == null || !falAblak.isFalNezetMod() || falAblak.falNezetMinimapAblak == null) {
            return false;
        }
        if (!falAblak.isVisible() || !falAblak.isShowing()) {
            return false;
        }
        try {
            return falAblak.isSelected();
        } catch (Exception ex) {
            return false;
        }
    }

    public static void frissitFalNezetMinimapLathatosagOsszes() {
        if (FoAblakReferencia == null || FoAblakReferencia.TartalomTerulet == null) {
            return;
        }
        for (javax.swing.JInternalFrame f : FoAblakReferencia.TartalomTerulet.getAllFrames()) {
            if (f instanceof Tervezo t && t.isFalNezetMod() && t.falNezetMinimapAblak != null) {
                if (falNezetMinimapLathato(t)) {
                    t.falNezetMinimapAblak.megjelenit(t);
                } else {
                    t.falNezetMinimapAblak.elrejt();
                }
            }
        }
    }

    private static KezeloFelulet FoAblakReferencia;

    /** {@link KezeloFelulet} regisztráció – fülváltáskor minimap elrejtéshez. */
    public static void regisztralFoAblak(KezeloFelulet fo) {
        FoAblakReferencia = fo;
    }

    public void bezarasFalNezetMinimap() {
        if (falNezetMinimapPozicioFigyelo != null) {
            if (Gorgeto != null) {
                Gorgeto.removeComponentListener(falNezetMinimapPozicioFigyelo);
            }
            removeComponentListener(falNezetMinimapPozicioFigyelo);
            falNezetMinimapPozicioFigyelo = null;
        }
        if (falNezetMinimapAblakFigyelo != null) {
            removeInternalFrameListener(falNezetMinimapAblakFigyelo);
            falNezetMinimapAblakFigyelo = null;
        }
        if (falNezetMinimapAblak != null) {
            falNezetMinimapAblak.elrejt();
            falNezetMinimapAblak.dispose();
            falNezetMinimapAblak = null;
        }
        falNezetMinimapKep = null;
        falNezetMinimapAdatBeallitva = false;
        falNezetMinimapUtolsoPozicionalasMs = 0L;
    }

    private static BufferedImage masolAlaprajzKep(Tervezo alaprajz) {
        if (alaprajz == null || alaprajz.TervRajzLabel == null) {
            return null;
        }
        TervRajz r = (TervRajz) alaprajz.TervRajzLabel;
        BufferedImage src = r.exportMegjelenitettHatterRaster();
        if (src == null) {
            src = r.exportHatterMegjelenitendoRaster();
            int cw = r.rajzKoordinataSzelesseg();
            int ch = r.rajzKoordinataMagassag();
            if (src != null && cw > 0 && ch > 0
                    && (src.getWidth() != cw || src.getHeight() != ch)) {
                BufferedImage skalalt = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = skalalt.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(src, 0, 0, cw, ch, null);
                g.dispose();
                src = skalalt;
            }
        }
        if (src == null && r.getIcon() instanceof ImageIcon ii && ii.getImage() != null) {
            int cw = Math.max(1, r.rajzKoordinataSzelesseg());
            int ch = Math.max(1, r.rajzKoordinataMagassag());
            src = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = src.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(ii.getImage(), 0, 0, cw, ch, null);
            g.dispose();
        }
        if (src == null) {
            return null;
        }
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = dst.createGraphics();
        g2.drawImage(src, 0, 0, null);
        g2.dispose();
        return dst;
    }

    /** Élő falvonal + aktuális alaprajz Oszto (minimap illeszkedés). */
    private FalNezetKontext aktualisFalNezetMinimapKontext(Tervezo alaprajzAblak) {
        FalNezetKontext k = falNezetKontext;
        if (k == null) {
            return null;
        }
        double o = k.alaprajzOszto() > 0 ? k.alaprajzOszto() : 1.0;
        int x1 = k.falWallLogX1();
        int y1 = k.falWallLogY1();
        int x2 = k.falWallLogX2();
        int y2 = k.falWallLogY2();
        if (alaprajzAblak != null && alaprajzAblak.TervRajzLabel instanceof TervRajz ar) {
            if (ar.Oszto > 0) {
                o = ar.Oszto;
            }
            for (RajzElem e : ar.Elemek) {
                if (e != null && e.getId() == k.falElemId()) {
                    x1 = e.EgyenesX1;
                    y1 = e.EgyenesY1;
                    x2 = e.EgyenesX2;
                    y2 = e.EgyenesY2;
                    break;
                }
            }
        }
        return new FalNezetKontext(k.alaprajzRajzId(), k.falElemId(), k.falCim(), k.falHosszCm(),
                k.falMagassagCm(), k.marany(), x1, y1, x2, y2, o);
    }

    public void frissitFalNezetMinimap(int mouseX, int mouseY) {
        if (falNezetMinimapAblak == null || falNezetKontext == null) {
            return;
        }
        if (!falNezetMinimapLathato(this)) {
            falNezetMinimapAblak.elrejt();
            return;
        }
        FalNezetAlaprajzMinimap panel = falNezetMinimapAblak.panel();
        TervRajz rajz = (TervRajz) TervRajzLabel;
        boolean kurzorFrissites = mouseX >= 0 && mouseY >= 0;
        Tervezo alap = findNyitottTervezoRajzId(falNezetKontext.alaprajzRajzId());

        if (!kurzorFrissites || !falNezetMinimapAdatBeallitva) {
            java.util.List<FalSzinkronJelolo> szurt = new java.util.ArrayList<>();
            if (alap != null) {
                falNezetMinimapKep = masolAlaprajzKep(alap);
                // A jelölőket a már cache-elt listából vesszük; háttérben elindítunk egy frissítést,
                // de nem várjuk meg (a panel egy következő renderelésen automatikusan a friss listát látja).
                aszinkronFrissitAlaprajzJelolok(alap);
                for (FalSzinkronJelolo j : ((TervRajz) alap.TervRajzLabel).falSzinkronJelolok) {
                    if (j.megjelenit && j.falElemId == falNezetKontext.falElemId()) {
                        szurt.add(j);
                    }
                }
            }
            FalNezetKontext ctx = aktualisFalNezetMinimapKontext(alap);
            panel.beallit(falNezetMinimapKep, ctx, ctx.alaprajzOszto(), rajz.ikonAlapMappa, szurt);
            falNezetMinimapAdatBeallitva = true;
        }

        if (kurzorFrissites) {
            if (allapot == 7 && rajz.folyamatos == 3) {
                int iw = Math.max(1, (int) Math.round(rajz.szelesseg));
                int ih = Math.max(1, (int) Math.round(rajz.hosszusag));
                String ref = falNezetMinimapElohnezetiIkonRef();
                panel.frissitElohnezetiIkon(mouseX, mouseY, iw, ih, ref != null ? ref : "", rajz);
            } else {
                panel.frissitKurzorKepbol(mouseX, mouseY, rajz);
            }
        }

        long now = System.currentTimeMillis();
        if (!kurzorFrissites || now - falNezetMinimapUtolsoPozicionalasMs >= FAL_NEZET_MINIMAP_POZICIO_INTERVAL_MS) {
            falNezetMinimapAblak.pozicional(this);
            falNezetMinimapUtolsoPozicionalasMs = now;
        }
    }

    private String falNezetMinimapElohnezetiIkonRef() {
        String nev = EszkozNev != null ? EszkozNev : "";
        if (Objects.equals(nev, falNezetMinimapIkonNevCache)) {
            return falNezetMinimapIkonRefCache;
        }
        falNezetMinimapIkonNevCache = nev;
        String ref = "";
        if (!nev.isBlank() && FoAblak != null && FoAblak.mysql != null) {
            ref = FoAblak.mysql.Leker("eszkozok", "ikon", "WHERE nev='" + nev + "'");
        }
        if (ref != null && ref.startsWith("file:")) {
            ref = ref.substring(5);
        }
        falNezetMinimapIkonRefCache = ref != null ? ref : "";
        return falNezetMinimapIkonRefCache;
    }

    public void tukrozAktualisFal() {
        RajzElem fal = kivalasztottFalElem();
        int alaprajzId = isAlaprajzMod()
                ? Funkciok.SzovegSzamma(RajzId)
                : (falNezetKontext != null ? falNezetKontext.alaprajzRajzId() : 0);
        int falElemId = fal != null ? fal.getId()
                : (isFalNezetMod() && falNezetKontext != null ? falNezetKontext.falElemId() : 0);
        if (alaprajzId <= 0 || falElemId <= 0) {
            frissitAllapotUzenet("Tükrözés: válassz falvonalat (Egyenes) a fában, vagy nyisd meg a falnézetet.");
            return;
        }
        if (PlanFalTukrozService.tukrozFalElemId(FoAblak.mysql, this, alaprajzId, falElemId)) {
            frissitAllapotUzenet(isFalNezetMod()
                    ? "Fal tükrözve (alaprajz + falnézet)."
                    : "Fal tükrözve (falnézet is, ha nyitva van).");
        }
    }

    public void exportPdfAktualisRajz() {
        try {
            java.util.Optional<RajzPdfExporter.ExportOptions> opt = RajzPdfExportDialog.showDialog(
                    this, alapertelmezettPdfExportFajl(), this);
            if (opt.isEmpty()) {
                return;
            }
            RajzPdfExporter.export(this, opt.get());
            frissitAllapotUzenet("PDF export elkészült: " + opt.get().celFajl.getName());
            JOptionPane.showMessageDialog(this, "PDF export elkészült:\n" + opt.get().celFajl.getAbsolutePath(),
                    "PDF export", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "PDF export hiba", ex);
            frissitAllapotUzenet("PDF export sikertelen: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "PDF export sikertelen:\n" + ex.getMessage(),
                    "PDF export", JOptionPane.ERROR_MESSAGE);
        }
    }

    private File alapertelmezettPdfExportFajl() {
        String nev = getTitle() != null && !getTitle().isBlank() ? getTitle() : "rajz";
        nev = nev.replaceAll("[\\\\/:*?\"<>|]+", "_").trim();
        if (nev.isEmpty()) {
            nev = "rajz";
        }
        return new File(System.getProperty("user.home"), nev + ".pdf");
    }

    public void toggleFalVonalLathatosag() {
        RajzElem fal = kivalasztottFalElem();
        if (fal == null || !PlanWallRules.isFalVonal(fal)) {
            frissitAllapotUzenet("Vonal: válassz falvonalat (Egyenes) a fában vagy a rajzon.");
            return;
        }
        String ertek = PlanWallRules.ensureFalMetaErtek(PlanWallRules.elemErtek(fal));
        PlanWallRules.FalOldalMeta meta = PlanWallRules.parseFalMeta(ertek);
        String uj = PlanWallRules.formatFalMeta(PlanWallRules.toggleVonalLathato(meta));
        final int falId = fal.getId();
        final String ujMeta = uj;
        RAJZ_DB_EXECUTOR.execute(() ->
                FoAblak.mysql.AdatAtir("rajzelem", "ertek", ujMeta, "WHERE id='" + falId + "'"));
        fal.Tipus_nev = uj;
        frissitAllapotUzenet(meta.vonalLathato ? "Falvonal elrejtve (ikonok maradnak)." : "Falvonal megjelenítve.");
        TervRajzLabel.repaint();
        Tervezo alap = isAlaprajzMod() ? this : findNyitottTervezoRajzId(
                getFalNezetKontext() != null ? getFalNezetKontext().alaprajzRajzId() : 0);
        if (alap != null) {
            alap.TervRajzLabel.repaint();
        }
    }

    /** Falnézetben: az alaprajzi falvonal (kontextus), ha nincs más kijelölés. */
    public RajzElem falElemAzAlaprajzon(int alaprajzId, int falElemId) {
        if (alaprajzId <= 0 || falElemId <= 0) {
            return null;
        }
        Tervezo alap = findNyitottTervezoRajzId(alaprajzId);
        if (alap == null || !(alap.TervRajzLabel instanceof TervRajz r)) {
            return null;
        }
        for (RajzElem e : r.Elemek) {
            if (e != null && e.getId() == falElemId && (e.Tipus == 1 || e.Tipus == 2)) {
                return e;
            }
        }
        return null;
    }

    private RajzElem kivalasztottFalElem() {
        DefaultMutableTreeNode node = Tabla != null && Tabla.fa != null && Tabla.fa.tree != null
                ? (DefaultMutableTreeNode) Tabla.fa.tree.getLastSelectedPathComponent() : null;
        if (node != null && node.getUserObject() instanceof RajzElem e && (e.Tipus == 1 || e.Tipus == 2)) {
            return e;
        }
        TervRajz rajz = TervRajzLabel instanceof TervRajz ? (TervRajz) TervRajzLabel : null;
        if (rajz != null) {
            for (RajzElem e : rajz.Elemek) {
                if (e != null && e.Kivalasztott == 1 && (e.Tipus == 1 || e.Tipus == 2)) {
                    return e;
                }
            }
        }
        if (isFalNezetMod() && falNezetKontext != null) {
            return falElemAzAlaprajzon(falNezetKontext.alaprajzRajzId(), falNezetKontext.falElemId());
        }
        return null;
    }

    private void elemPozicioAdatbazisba(RajzElem e) {
        // A szinkron variáns is aszinkronra delegál: az EDT-t nem blokkoljuk DB írással.
        elemPozicioAdatbazisbaAszinkron(e);
    }

    private void elemPozicioAdatbazisbaAszinkron(RajzElem e) {
        if (e == null || e.getId() <= 0) {
            return;
        }
        final int id = e.getId();
        final int x1 = e.EgyenesX1;
        final int x2 = e.EgyenesX2;
        final int y1 = e.EgyenesY1;
        final int y2 = e.EgyenesY2;
        FAL_NEZET_PERSIST_EXECUTOR.execute(() -> {
            FoAblak.mysql.AdatAtir("rajzelem", "x1", String.valueOf(x1), "WHERE id='" + id + "'");
            FoAblak.mysql.AdatAtir("rajzelem", "x2", String.valueOf(x2), "WHERE id='" + id + "'");
            FoAblak.mysql.AdatAtir("rajzelem", "y1", String.valueOf(y1), "WHERE id='" + id + "'");
            FoAblak.mysql.AdatAtir("rajzelem", "y2", String.valueOf(y2), "WHERE id='" + id + "'");
        });
    }

    private void torolFalNezetSzinkron(int elemId) {
        if (!isFalNezetMod() || elemId <= 0) {
            return;
        }
        RajzElemKapcsolatService.deleteByFalNezetElem(FoAblak.mysql, elemId);
        FoAblak.AblakFrissit("Tervezo");
    }

    private Set<Integer> gyujtRajzElemFaIds(Set<Integer> gyokerIds) {
        Set<Integer> ids = new HashSet<>();
        if (gyokerIds == null || gyokerIds.isEmpty()) {
            return ids;
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        ArrayDeque<Integer> sor = new ArrayDeque<>();
        for (Integer id : gyokerIds) {
            if (id != null && id > 0 && ids.add(id)) {
                sor.add(id);
            }
        }
        while (!sor.isEmpty()) {
            int aktualis = sor.removeFirst();
            for (RajzElem e : rajz.Elemek) {
                if (e == null || e.getId() <= 0 || e.mappa != aktualis) {
                    continue;
                }
                if (ids.add(e.getId())) {
                    sor.addLast(e.getId());
                }
            }
        }
        return ids;
    }

    private void torolRajzElemekLokalisan(Set<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        rajz.Elemek.removeIf(e -> e != null && ids.contains(e.getId()));
        // Törölt fal / falnézet elem után az árva jelölők ne maradjanak (különben „van elosztó” tévesen).
        if (!rajz.falSzinkronJelolok.isEmpty()) {
            rajz.falSzinkronJelolok.removeIf(jel -> jel != null
                    && (ids.contains(jel.falElemId) || ids.contains(jel.falNezetElemId)));
        }
        if (Tabla != null && Tabla.fa != null && Tabla.fa.tree != null) {
            Tabla.fa.tree.clearSelection();
        }
        frissitFaAzonnal();
        TervRajzLabel.repaint();
    }

    private void torolRajzElemekAdatbazisbanAszinkron(Set<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        final List<Integer> torlendo = new ArrayList<>(ids);
        final boolean falMod = isFalNezetMod();
        final boolean alapMod = isAlaprajzMod();
        RAJZ_TORLES_EXECUTOR.execute(() -> {
            for (Integer tid : torlendo) {
                if (tid == null || tid <= 0) {
                    continue;
                }
                FoAblak.mysql.AdatTorol("rajzelem", "WHERE id='" + tid + "'");
                if (falMod) {
                    RajzElemKapcsolatService.deleteByFalNezetElem(FoAblak.mysql, tid);
                }
                if (alapMod) {
                    // Fal törlésekor a kapcsolt falnézeti jelölések és árva FALNEZET rajzok is menjenek.
                    FoAblak.mysql.ensureRajzElemKapcsolatSchema();
                    FoAblak.mysql.AdatTorol("rajz_elem_kapcsolat", "WHERE fal_elem_id='" + tid + "'");
                    FoAblak.mysql.ensureRajzFalNezetSchema();
                    List<Map<String, Object>> falNezetRajzok = FoAblak.mysql.lekerAdatok(
                            "rajzok", List.of("id"),
                            "WHERE fal_elem_id='" + tid + "' AND UPPER(szemlelet_tipus)='FALNEZET'");
                    if (falNezetRajzok != null) {
                        for (Map<String, Object> fn : falNezetRajzok) {
                            int fnId = Funkciok.SzovegSzamma(String.valueOf(fn.get("id")));
                            if (fnId <= 0) {
                                continue;
                            }
                            FoAblak.mysql.AdatTorol("rajzelem", "WHERE rajzid='" + fnId + "'");
                            FoAblak.mysql.AdatTorol("rajzok", "WHERE id='" + fnId + "'");
                        }
                    }
                }
            }
        });
    }

    /** Rajzon / fában kijelölt (Kivalasztott) elemek – mappa-gyerekek külön, ha a szülő is kijelölt. */
    private List<RajzElem> gyujtKijeloltTorlendoElemek() {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        Set<Integer> kijeloltIds = new HashSet<>();
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.Kivalasztott == 1 && e.getId() > 0) {
                kijeloltIds.add(e.getId());
            }
        }
        List<RajzElem> torlendo = new ArrayList<>();
        for (RajzElem e : rajz.Elemek) {
            if (e == null || e.getId() <= 0 || !kijeloltIds.contains(e.getId())) {
                continue;
            }
            if (e.mappa > 0 && kijeloltIds.contains(e.mappa)) {
                continue;
            }
            if (e.getId() == hatterMappaId) {
                continue;
            }
            torlendo.add(e);
        }
        return torlendo;
    }

    private void torolRajzElemAzonnal(RajzElem elem) {
        if (elem == null || elem.getId() <= 0) {
            return;
        }
        if (elem.getId() == hatterMappaId) {
            frissitAllapotUzenet("A „Háttérkép” mappa nem törölhető — ez a megnyitott rajz háttérképe.");
            return;
        }
        int tid = elem.getId();
        String nev = elem.getName();
        Set<Integer> ids = gyujtRajzElemFaIds(Set.of(tid));
        torolRajzElemekLokalisan(ids);
        SoroltCsoportService.syncAfterIkonValtozas(this, null);
        torolRajzElemekAdatbazisbanAszinkron(ids);
        frissitAllapotUzenet("Eltávolítva: " + nev);
    }

    private void torolRajzElemekAzonnal(List<RajzElem> elemek) {
        if (elemek == null || elemek.isEmpty()) {
            return;
        }
        int n = elemek.size();
        Set<Integer> gyokerek = new HashSet<>();
        for (RajzElem e : elemek) {
            if (e == null || e.getId() <= 0) {
                continue;
            }
            gyokerek.add(e.getId());
        }
        Set<Integer> ids = gyujtRajzElemFaIds(gyokerek);
        torolRajzElemekLokalisan(ids);
        SoroltCsoportService.syncAfterIkonValtozas(this, null);
        torolRajzElemekAdatbazisbanAszinkron(ids);
        frissitAllapotUzenet(n == 1
                ? "Eltávolítva: " + elemek.get(0).getName()
                : n + " elem eltávolítva.");
    }

    /** Egy vagy több rajzelem törlése megerősítéssel (fa / billentyű / gomb). */
    public boolean torolRajzElemekMegerositessel(List<RajzElem> elemek) {
        if (elemek == null || elemek.isEmpty()) {
            return false;
        }
        if (elemek.size() == 1) {
            RajzElem elem = elemek.get(0);
            if ("Háttérkép".equals(elem.getName()) || elem.getId() == hatterMappaId) {
                FoAblak.Informacio("A „Háttérkép” mappa nem törölhető — ez a megnyitott rajz háttérképe.");
                return false;
            }
            String uzenet = "Biztos törölni akarod a '" + elem.getName()
                    + "' nevű elemet és a hozzá tartozó elemeket?";
            if (javax.swing.JOptionPane.showConfirmDialog(this, uzenet, "Törlés",
                    javax.swing.JOptionPane.YES_NO_OPTION) != javax.swing.JOptionPane.YES_OPTION) {
                return false;
            }
            torolRajzElemekAzonnal(elemek);
            return true;
        }
        String uzenet = "Biztos törölni akarod a kijelölt " + elemek.size() + " elemet (és az almappáikat)?";
        int valasz = JOptionPane.showConfirmDialog(this, uzenet, "Törlés", JOptionPane.YES_NO_OPTION);
        if (valasz != JOptionPane.YES_OPTION) {
            return false;
        }
        torolRajzElemekAzonnal(elemek);
        return true;
    }

    private static boolean kellGeometriaiKonstruktor(int tipus) {
        return tipus == 1 || tipus == 2 || tipus == 3 || tipus == 4 || tipus == 5 || tipus == 6
                || (tipus >= TervRajz.TIPUS_HATTER_VONAL && tipus <= TervRajz.TIPUS_HATTER_SZOVEG)
                || tipus == RajzKapcsolatVonal.TIPUS;
    }

    private static String htmlAllapotEsc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Frissíti a fejléc és az alsó, nagyobb állapotsor szövegét. */
    /** Eszköztár falnézet ikon mezői: a vászon és az állapotsor között. */
    public void frissitFalIkonPozicioSavLathato(boolean lathato) {
        if (falIkonPozicioSavHost != null) {
            falIkonPozicioSavHost.setVisible(isFalNezetMod() && (lathato || vanKijeloltFalNezetIkon()));
        }
    }

    private void csatolFalIkonPozicioSav() {
        if (EszkozTarAblak == null || EszkozTarAblak.falIkonPozicioSav == null
                || falIkonPozicioSavHost == null) {
            return;
        }
        falIkonPozicioSavHost.removeAll();
        falIkonPozicioSavHost.setLayout(new java.awt.BorderLayout());
        falIkonPozicioSavHost.add(EszkozTarAblak.falIkonPozicioSav, java.awt.BorderLayout.CENTER);
        falIkonPozicioSavHost.revalidate();
        falIkonPozicioSavHost.repaint();
    }

    /** Helyiség-varázsló: magasság/perem sáv biztosan a falnézet alsó sávjában legyen. */
    public void biztositsFalIkonPozicioSav() {
        csatolFalIkonPozicioSav();
        frissitFalIkonPozicioSavLathato(true);
    }

    void varakozoSzekrenyMegnyitasTorol() {
        varakozoSzekrenyMegnyitas = false;
        varakozoSzekrenyMegnyitasNev = null;
    }

    public void syncSoroltCsoportok() {
        jelolAlaprajzSoroltMegjelenitesModosult();
        SoroltCsoportService.syncAfterIkonValtozas(this, null);
        frissitSoroltCsoportRajzMeta();
        frissitFaAzonnal();
        if (TervRajzLabel != null) {
            TervRajzLabel.repaint();
        }
    }

    /** Megjelenítés panel láthatóság-váltás: sorolt jelölők gyors újraszámolása (nincs N+1 DB). */
    public void frissitSoroltCsoportLathatosagGyors() {
        if (!isAlaprajzMod() || !(TervRajzLabel instanceof TervRajz rajz)) {
            return;
        }
        SoroltCsoportRajzService.frissitAlaprajzLathatosagGyors(rajz, this);
        alaprajzSoroltMegjelenitesFrissitve();
    }

    /** Sorolt csoport jelölők csak az alaprajzon (falnézet eredeti ikonok maradnak). */
    public void frissitSoroltCsoportMegjelenites() {
        if (!alaprajzSoroltMegjelenitesFrissitesKell) {
            if (TervRajzLabel != null) {
                TervRajzLabel.repaint();
            }
            return;
        }
        frissitSoroltCsoportRajzMeta();
        if (TervRajzLabel != null) {
            TervRajzLabel.repaint();
        }
    }

    private void frissitSoroltCsoportRajzMeta() {
        if (!(TervRajzLabel instanceof TervRajz rajz)) {
            return;
        }
        double m = Math.max(0.001, marany);
        if (isFalNezetMod()) {
            SoroltCsoportRajzService.frissitFalNezetUres(rajz);
            if (falNezetKontext != null) {
                Tervezo alap = findNyitottTervezoRajzId(falNezetKontext.alaprajzRajzId());
                if (alap != null && alap.isAlaprajzMod() && alap.TervRajzLabel instanceof TervRajz alapRajz) {
                    SoroltCsoportRajzService.frissitAlaprajz(alapRajz, alap, m);
                    alap.TervRajzLabel.repaint();
                }
            }
        } else if (isAlaprajzMod()) {
            SoroltCsoportRajzService.frissitAlaprajz(rajz, this, m);
            if (soroltMinimapAblak != null && soroltMinimapAblak.isVisible()) {
                elrejtSoroltMinimap();
            } else {
                soroltMinimapUtolsoKulcs = "";
            }
        }
        alaprajzSoroltMegjelenitesFrissitve();
    }

    private void frissitSoroltMinimapHover(java.awt.event.MouseEvent evt) {
        if (!(TervRajzLabel instanceof TervRajz rajz)) {
            elrejtSoroltMinimap();
            return;
        }
        if (!isAlaprajzMod()) {
            elrejtSoroltMinimap();
            return;
        }
        SoroltCsoportRajzInfo info = rajz.talalSoroltCsoportKepponton(evt.getX(), evt.getY());
        if (info == null) {
            elrejtSoroltMinimap();
            return;
        }
        if (soroltMinimapAblak == null) {
            java.awt.Window w = FoAblak != null ? FoAblak
                    : javax.swing.SwingUtilities.getWindowAncestor(this);
            soroltMinimapAblak = new SoroltMinimapAblak(w);
        }
        String kulcs = soroltMinimapTartalomKulcs(info);
        if (kulcs.equals(soroltMinimapUtolsoKulcs) && soroltMinimapAblak.isVisible()) {
            return;
        }
        soroltMinimapUtolsoKulcs = kulcs;
        soroltMinimapAblak.megjelenit(this, info, evt.getX(), evt.getY());
    }

    private static String soroltMinimapTartalomKulcs(SoroltCsoportRajzInfo info) {
        if (info == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(64);
        sb.append(info.csoportId).append('|').append(info.darab).append('|')
                .append(info.falNezetElemIds.size()).append('|');
        java.util.List<Integer> ids = new java.util.ArrayList<>(info.falNezetElemIds);
        java.util.Collections.sort(ids);
        for (int id : ids) {
            sb.append(id).append(',');
        }
        return sb.toString();
    }

    private void elrejtSoroltMinimap() {
        soroltMinimapUtolsoKulcs = "";
        if (soroltMinimapAblak != null) {
            soroltMinimapAblak.elrejt();
        }
    }

    /** Fa-lista azonnali újraépítése memóriából (törlés után; DB nélkül). */
    public void frissitFaAzonnal() {
        if (falNezetFaFrissitesTimer != null && falNezetFaFrissitesTimer.isRunning()) {
            falNezetFaFrissitesTimer.stop();
        }
        if (Tabla != null && Tabla.fa != null) {
            Tabla.fa.ListaFrissit();
        }
    }

    /** Fa újraépítés késleltetve — lerakás / mozgatás után ne blokkolja az EDT-t azonnal. */
    void frissitHelyiFaKonnyitve() {
        if (Tabla == null || Tabla.fa == null) {
            return;
        }
        if (falNezetFaFrissitesTimer == null) {
            falNezetFaFrissitesTimer = new javax.swing.Timer(450, e -> {
                if (Tabla != null && Tabla.fa != null) {
                    Tabla.fa.ListaFrissit();
                }
            });
            falNezetFaFrissitesTimer.setRepeats(false);
        }
        falNezetFaFrissitesTimer.setInitialDelay(450);
        falNezetFaFrissitesTimer.restart();
    }

    public void frissitAllapotUzenet(String uzenet) {
        Txt.setText(uzenet);
        if (allapotSavLabel != null) {
            allapotSavLabel.setText("<html><body style='margin:0'>" + htmlAllapotEsc(uzenet).replace("\n", "<br/>") + "</body></html>");
        }
    }

    public boolean vanBeallitottMeretarany() {
        return marany > 0.0;
    }

    public String meretaranyKotelezoUzenet() {
        return "Kattints az első pontra a rajzon a méretarányhoz.";
    }

    /**
     * Nyitott rajz olvasó / tervező ablakok (fülek + lebegő MDI).
     */
    public static List<Tervezo> nyitottTervezok(KezeloFelulet foAblak) {
        List<Tervezo> lista = new ArrayList<>();
        if (foAblak == null) {
            return lista;
        }
        if (foAblak.ValtoAblak != null) {
            for (int i = 0; i < foAblak.ValtoAblak.getTabCount(); i++) {
                Component c = foAblak.ValtoAblak.getComponentAt(i);
                if (c instanceof Tervezo t && !lista.contains(t)) {
                    lista.add(t);
                }
            }
        }
        if (foAblak.TartalomTerulet != null) {
            for (javax.swing.JInternalFrame frame : foAblak.TartalomTerulet.getAllFrames()) {
                if (frame instanceof Tervezo t && !lista.contains(t)) {
                    lista.add(t);
                }
            }
        }
        return lista;
    }

    /** A {@code rajzok.id}, vagy 0 ha a rajz még nincs elmentve. */
    public int rajzAzonosito() {
        return Funkciok.SzovegSzamma(RajzId);
    }

    /** Rövid megjelenítő név a rajzválasztóhoz. */
    public String rajzMegjelenitoNev() {
        String title = getTitle();
        if (title != null && !title.isBlank() && !"Rajz olvasó".equals(title)) {
            return title.trim();
        }
        if (FoAblak != null && FoAblak.mysql != null && RajzId != null && !RajzId.isBlank()) {
            String fajl = FoAblak.mysql.Leker("rajzok", "fajl_nev", "WHERE id='" + RajzId + "'");
            if (fajl != null && !fajl.isBlank() && !"null".equalsIgnoreCase(fajl)) {
                return fajl;
            }
            String alap = FoAblak.mysql.Leker("rajzok", "alaprajz", "WHERE id='" + RajzId + "'");
            if (alap != null && !alap.isBlank() && !"null".equalsIgnoreCase(alap)) {
                return alap;
            }
        }
        if (title != null && !title.isBlank()) {
            return title.trim();
        }
        return RajzId == null || RajzId.isBlank() ? "Rajz" : ("Rajz #" + RajzId);
    }

    /** Előrehozza a rajz ablakot (fül vagy lebegő keret). */
    public void elorehozAblak() {
        if (FoAblak != null && FoAblak.ValtoAblak != null) {
            for (int i = 0; i < FoAblak.ValtoAblak.getTabCount(); i++) {
                if (FoAblak.ValtoAblak.getComponentAt(i) == this) {
                    aktivAblakFule();
                    return;
                }
            }
        }
        try {
            setSelected(true);
        } catch (PropertyVetoException ignored) {
        }
        toFront();
        requestFocusInWindow();
        if (TervRajzLabel != null) {
            TervRajzLabel.requestFocusInWindow();
        }
    }

    /**
     * Meglévő hosszmérés (allapot 3→4, gumiszalag). A kész hossz méterben a callbacknek megy;
     * Escape / megszakítás a megszakítva Runnable-t hívja, mezőfelülírás nélkül.
     * Méretarányt nem indít újra.
     */
    public boolean inditAjanlatHosszMeres(Consumer<Double> keszen, Runnable megszakitva) {
        torolAjanlatHosszMeresVarakozas();
        if (!vanBeallitottMeretarany()) {
            frissitAllapotUzenet("Nincs beállított méretarány — előbb állítsd be a rajzon.");
            return false;
        }
        ajanlatHosszMeresKeszen = keszen;
        ajanlatHosszMeresMegszakitva = megszakitva;
        torolReferenciaMeres();
        allapot = 3;
        String status = "Hossz mérés az árajánlathoz: válaszd ki az első pontot. Escape = megszakítás.";
        megjegyezUtolsoRajzMod(3, status);
        frissitAllapotUzenet(status);
        frissitRajzAlapTarEszkozAllapotok();
        if (TervRajzLabel instanceof TervRajz rajz) {
            rajz.folyamatos = 0;
            rajz.repaint();
        }
        return true;
    }

    private void torolAjanlatHosszMeresVarakozas() {
        ajanlatHosszMeresKeszen = null;
        ajanlatHosszMeresMegszakitva = null;
    }

    private void ajanlatHosszMeresKesz(double meter) {
        Consumer<Double> keszen = ajanlatHosszMeresKeszen;
        torolAjanlatHosszMeresVarakozas();
        if (keszen != null) {
            keszen.accept(meter);
        }
    }

    private void ajanlatHosszMeresMegszakitasJelzes() {
        Runnable megszakitva = ajanlatHosszMeresMegszakitva;
        torolAjanlatHosszMeresVarakozas();
        if (megszakitva != null) {
            megszakitva.run();
        }
    }

    public void ajanlatARajzbol() {
        if (FoAblak == null || RajzId == null || RajzId.isBlank()) {
            JOptionPane.showMessageDialog(this, "Nincs nyitott rajz.", "Kalkuláció a rajzból", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        MunkaKezeles.gipszarajanlat.GipszArajanlatAblak.megnyitRajzbol(
                FoAblak, MunkaId, RajzId, cmPerTaroltPixel(), Belmagassag);
    }

    public void jelezMeretaranyKell() {
        inditMeretarany();
    }

    /** Két pont és a beírt hossz. Új rajznál és a méretarány gombnál ugyanaz. */
    public void inditMeretarany() {
        allapot = 0;
        meretaranySzakaszKesz = false;
        if (MeretArany != null) {
            MeretArany.setVisible(false);
        }
        if (TervRajzLabel instanceof TervRajz rajz) {
            rajz.folyamatos = 0;
            rajz.repaint();
        }
        frissitAllapotUzenet("Kattints az első pontra a rajzon a méretarányhoz.");
    }

    private void meretaranyHossztKer() {
        if (SzakaszSzamolo() < 2) {
            meretaranySzakaszKesz = false;
            allapot = 1;
            frissitAllapotUzenet("A két pont túl közel van. Kattints távolabb a második pontra.");
            return;
        }
        while (true) {
            String beirt = JOptionPane.showInputDialog(this, "A két pont valós hossza cm-ben:", "Méretarány");
            if (beirt == null) {
                meretaranySzakaszKesz = true;
                allapot = 1;
                frissitAllapotUzenet("A vonal megmaradt. Kattints a hossz megadásához, vagy Escape az újrakezdéshez.");
                return;
            }
            double cm = Funkciok.SzovegDoublera(beirt.trim().replace(" ", "").replace(',', '.'));
            if (beirt.isBlank() || cm <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Adj meg egy nullánál nagyobb hosszt cm-ben.",
                        "Méretarány", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            meretaranyMent(cm);
            return;
        }
    }

    /** A tárolt skála cm / képpont: a cm-ben beírt hossz osztva a két pont pixel-távolságával. */
    private void meretaranyMent(double cm) {
        double pixel = SzakaszSzamolo();
        if (pixel < 2) {
            meretaranySzakaszKesz = false;
            allapot = 1;
            frissitAllapotUzenet("A két pont túl közel van. Kattints távolabb a második pontra.");
            return;
        }
        marany = cm / pixel;
        meretaranySzakaszKesz = false;
        allapot = -1;
        if (MeretArany != null) {
            MeretArany.setVisible(false);
        }
        if (TervRajzLabel instanceof TervRajz rajz) {
            rajz.folyamatos = 0;
            rajz.repaint();
        }
        frissitAllapotUzenet("Méretarány sikeressen beállítva.");
        final String rajzIdLocal = RajzId;
        final double maranyLocal = marany;
        final int nagyitasLocal = RajzAlapTarAblak == null ? 100 : RajzAlapTarAblak.nagyito.getValue();
        RAJZ_DB_EXECUTOR.execute(() -> {
            FoAblak.mysql.AdatAtir("rajzok", "marany", maranyLocal + "", "WHERE id='" + rajzIdLocal + "'");
            FoAblak.mysql.AdatAtir("rajzok", "nagyitas", nagyitasLocal + "", "WHERE id='" + rajzIdLocal + "'");
        });
        if (RajzAlapTarAblak != null) {
            RajzAlapTarAblak.frissitEszkozAllapotok();
        }
    }

    public void megjegyezUtolsoRajzMod(int rajzMod, String status) {
        if (!ismetelhetoRajzMod(rajzMod)) {
            return;
        }
        utolsoRajzMod = rajzMod;
        utolsoRajzModStatus = status == null ? "" : status;
    }

    private boolean ismetelhetoRajzMod(int rajzMod) {
        return switch (rajzMod) {
            case 3, 5, 6, 7, 11, 12, 14, 15, 16, 18, 19, 40, 42, 44, 46, 47, 48, 49, 53, 54, 60, 80, 90 -> true;
            default -> false;
        };
    }

    private void ismetelUtolsoRajzMod() {
        Component focus = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (focus instanceof javax.swing.text.JTextComponent) {
            return;
        }
        if (allapot == 8 || allapot == 13) {
            mentesEgyenesSzakaszEsFolytat(x2, y2);
            return;
        }
        if (utolsoRajzMod == Integer.MIN_VALUE) {
            frissitAllapotUzenet("Még nincs ismételhető rajzeszköz.");
            return;
        }
        if (allapot != -1) {
            frissitAllapotUzenet("Előbb fejezd be az aktuális rajzi műveletet.");
            return;
        }
        if (!vanBeallitottMeretarany()) {
            jelezMeretaranyKell();
            frissitRajzAlapTarEszkozAllapotok();
            return;
        }

        allapot = utolsoRajzMod;
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (EszkozTarAblak != null && EszkozTarAblak.magassagpanel != null) {
            EszkozTarAblak.magassagpanel.setVisible(utolsoRajzMod == 5 || utolsoRajzMod == 12 || utolsoRajzMod == 60);
            EszkozTarAblak.setFaliTeruletGombAllapot(utolsoRajzMod == 12 || utolsoRajzMod == 60, utolsoRajzMod == 60);
        }
        if (utolsoRajzMod == 7) {
            if (EszkozNev == null || EszkozNev.isBlank() || rajz.icon == null) {
                frissitAllapotUzenet("Nincs kiválasztott ikon az ismétléshez.");
                allapot = -1;
                torolReferenciaMeres();
                frissitRajzAlapTarEszkozAllapotok();
                return;
            }
            rajz.folyamatos = 3;
            frissitFalIkonPozicioSavLathato(true);
        } else {
            rajz.folyamatos = 0;
            rajz.icon = null;
            frissitFalIkonPozicioSavLathato(false);
        }
        if (utolsoRajzMod != 48 && utolsoRajzMod != 49) {
            rajz.clearHatterEcsetKurzor();
        }
        torolReferenciaMeres();
        if (Tabla != null && Tabla.fa != null && Tabla.fa.tree != null) {
            setHatterSzerkesztesFromTree(Tabla.fa.tree.getSelectionPaths());
        }
        frissitRajzAlapTarEszkozAllapotok();
        frissitAllapotUzenet(utolsoRajzModStatus.isBlank()
                ? "Utolsó rajzeszköz újra aktív."
                : "Utolsó rajzeszköz újra aktív: " + utolsoRajzModStatus);
        TervRajzLabel.repaint();
    }

    /**
     * Falra-fordulás aktiválása: a frissen megnyitott falnézet egyenes rajzát automatikusan
     * elkezdi a fal tetején a megadott pozíciónál ({@code alongCm} a falhossz mentén).
     *
     * <p>A kezdőpontot logikai egységben rögzítjük ({@link #falLefordulasAlongCm}), mert a falnézet
     * kirajzolásakor még nem feltétlenül kész a komponens layout (Oszto / falBelsőBal). Az
     * újraszámítás minden mouse-moved eseménynél megtörténik, így a kép kirajzolásakor az
     * aktuális layouttal pontosan a kattintott vetített pozíciónál indul a vonal.</p>
     *
     * @param alongCm           pozíció a fal mentén (cm-ben, 0 = bal/első csúcs)
     * @param primaryEszkozNev  elsődleges egyenes eszköz neve (cable/cső/stb.)
     * @param tovabbiEszkozNevek opcionálisan további egyenes eszközök ugyanezen nyomvonalra
     * @param primaryMagassaggal  true, ha az elsődleges eszköz "Egyenes - Magassággal" típus
     */
    public void inditFalnezetEgyenesFalLefordulashoz(double alongCm, String primaryEszkozNev,
            java.util.List<String> tovabbiEszkozNevek, boolean primaryMagassaggal) {
        if (!isFalNezetMod() || falNezetKontext == null) {
            return;
        }
        if (primaryEszkozNev == null || primaryEszkozNev.isEmpty()) {
            return;
        }
        double falHosszCm = falNezetKontext.falHosszCm();
        if (falHosszCm <= 0) {
            return;
        }
        falLefordulasAlongCm = Math.max(0.0, Math.min(falHosszCm, alongCm));
        falLefordulasAktiv = true;
        EszkozNev = primaryEszkozNev;
        tobbEszkozNyomvonalFa = null;
        tobbEszkozNevek.clear();
        if (tovabbiEszkozNevek != null) {
            for (String n : tovabbiEszkozNevek) {
                if (n != null && !n.isEmpty() && !n.equals(primaryEszkozNev)) {
                    tobbEszkozNevek.add(n);
                }
            }
        }
        // allapot=8 ↔ Egyenes-magassággal folyamatban, allapot=13 ↔ Egyenes folyamatban (második kattintás vár)
        allapot = primaryMagassaggal ? 8 : 13;
        TervRajz rajz = (TervRajz) TervRajzLabel;
        // Kezdő képernyő-pozíció kiszámítása az aktuális (még esetleg fallback) layouttal;
        // a frissitFalLefordulasKezdoponttal() később minden mouse-moved-nél újraszámol.
        frissitFalLefordulasKezdopontotKepernyore();
        rajz.X2 = rajz.X1;
        rajz.Y2 = rajz.Y1;
        rajz.folyamatos = 1;
        Txt.setText("Falra fordítva: kattints a végpontra (lefelé, a kábel függőlegesen fut a faltól).");
        if (EszkozTarAblak != null && EszkozTarAblak.magassagpanel != null) {
            EszkozTarAblak.magassagpanel.setVisible(primaryMagassaggal);
        }
        if (DolgozoSzin == null) {
            DolgozoSzin = Color.BLACK;
            DolgozoSzinN = "Fekete";
        }
        megjegyezUtolsoRajzMod(allapot,
                "Falra fordítva: " + primaryEszkozNev
                        + (tobbEszkozNevek.isEmpty() ? "" : " + " + String.join(", ", tobbEszkozNevek)));
        // Miután a falnézet komponensét a Swing tényleg kirakja, egyszer újraszámítjuk a kezdőpontot.
        javax.swing.SwingUtilities.invokeLater(() -> {
            javax.swing.SwingUtilities.invokeLater(() -> {
                if (falLefordulasAktiv) {
                    frissitFalLefordulasKezdopontotKepernyore();
                    TervRajzLabel.repaint();
                }
            });
        });
        TervRajzLabel.repaint();
    }

    public void inditFalnezetEgyenesFalLefordulashoz(double alongCm, TobbEszkozNyomvonalNode nyomvonalFa,
            boolean primaryMagassaggal) {
        if (nyomvonalFa == null || nyomvonalFa.nev == null || nyomvonalFa.nev.isEmpty()) {
            return;
        }
        inditFalnezetEgyenesFalLefordulashoz(alongCm, nyomvonalFa.nev,
                nyomvonalFa.leszarmazottNevek(), primaryMagassaggal);
        tobbEszkozNyomvonalFa = nyomvonalFa.masolat();
    }

    /** Falra-fordulás aktív-e (logikai kezdőpontot tárolunk, képernyőpozíciót dinamikusan számolunk). */
    private boolean falLefordulasAktiv = false;

    /** Nyomvonal / egyenes rajzolás: falra fordulás hosszú bal lenyomással (alaprajz). */
    private boolean nyomvonalFalraForditasModban() {
        if (!isAlaprajzMod() || EszkozNev == null || EszkozNev.isEmpty()
                || PlanWallRules.isFaliSzerelésNev(EszkozNev)) {
            return false;
        }
        return allapot == 12 || allapot == 5 || allapot == 13 || allapot == 8;
    }

    private void inditFalLefordulasHosszuLenyom(int screenX, int screenY) {
        if (!nyomvonalFalraForditasModban()) {
            return;
        }
        megallitFalLefordulasHosszuLenyom();
        falLefordulasLenyomX = screenX;
        falLefordulasLenyomY = screenY;
        falLefordulasHosszuLenyomLefutott = false;
        falLefordulasHosszuLenyomElnyelKlik = false;
        falLefordulasHosszuLenyomTimer = new javax.swing.Timer(FAL_LEFORDULAS_HOSSZU_LENYOM_MS, e -> {
            if (vegrehajtFalLefordulas(screenX, screenY)) {
                falLefordulasHosszuLenyomLefutott = true;
                falLefordulasHosszuLenyomElnyelKlik = true;
            }
        });
        falLefordulasHosszuLenyomTimer.setRepeats(false);
        falLefordulasHosszuLenyomTimer.start();
    }

    private void megallitFalLefordulasHosszuLenyom() {
        if (falLefordulasHosszuLenyomTimer != null) {
            falLefordulasHosszuLenyomTimer.stop();
            falLefordulasHosszuLenyomTimer = null;
        }
    }

    private boolean vegrehajtFalLefordulas(int screenX, int screenY) {
        if (!nyomvonalFalraForditasModban()) {
            return false;
        }
        RajzElem falTalalat = RajzFalNezetService.resolveFalElemFalLefordulashoz(this, screenX, screenY);
        if (falTalalat == null) {
            return false;
        }
        double alongCm = projektaltFalonAlongCm(falTalalat, screenX, screenY);
        String primary = EszkozNev;
        java.util.List<String> tovabbi = new java.util.ArrayList<>(tobbEszkozNevek);
        TobbEszkozNyomvonalNode nyomvonalFa = tobbEszkozNyomvonalFa != null
                ? tobbEszkozNyomvonalFa.masolat() : null;
        boolean magassaggal = (allapot == 5 || allapot == 8);
        boolean folytatas = (allapot == 13 || allapot == 8);
        if (folytatas) {
            double[] vetitett = vetitClickFalra(falTalalat, screenX, screenY);
            int vegX = (int) Math.round(vetitett[0]);
            int vegY = (int) Math.round(vetitett[1]);
            mentesEgyenesSzakasz(vegX, vegY, false);
        }
        allapot = -1;
        tobbEszkozNevek.clear();
        tobbEszkozNyomvonalFa = null;
        torolTobbEszkozSzinMunkamenet();
        ((TervRajz) TervRajzLabel).folyamatos = 0;
        if (nyomvonalFa != null) {
            RajzFalNezetService.openFalNezetFromWallFoldDown(FoAblak, this, falTalalat,
                    alongCm, nyomvonalFa, magassaggal);
        } else {
            RajzFalNezetService.openFalNezetFromWallFoldDown(FoAblak, this, falTalalat,
                    alongCm, primary, tovabbi, magassaggal);
        }
        frissitAllapotUzenet("Falra fordítva: a falnézeten bal kattintással add meg az érkezési pontot.");
        TervRajzLabel.repaint();
        return true;
    }
    /** Falra-fordulás esetén a fal mentén értelmezett kezdőpozíció (cm). */
    private double falLefordulasAlongCm = 0.0;

    /**
     * Falra-fordulás: az x1/y1 (és rajz.X1/Y1) frissítése a tárolt {@link #falLefordulasAlongCm}
     * alapján a most aktuális {@code falVaszonLogW}, {@code Oszto}, {@code falBelsőBal},
     * {@code falBelsőFelso} értékekkel. Ezt minden mouse-moved-nél meghívjuk.
     */
    private void frissitFalLefordulasKezdopontotKepernyore() {
        if (!falLefordulasAktiv || falNezetKontext == null || !isFalNezetMod()) {
            return;
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        rajz.frissitFalNezetLayout();
        double vaszonW = rajz.falVaszonLogW;
        double falHosszCm = falNezetKontext.falHosszCm();
        if (vaszonW <= 0 || falHosszCm <= 0) {
            return;
        }
        double cxLog = falLefordulasAlongCm / falHosszCm * vaszonW;
        int sx = FalNezetKoordinata.logXToScreen((int) Math.round(cxLog), rajz.falBelsőBal, rajz.Oszto);
        int sy = rajz.falBelsőFelso > 0 ? rajz.falBelsőFelso : 6;
        x1 = sx;
        y1 = sy;
        rajz.X1 = sx;
        rajz.Y1 = sy;
    }

    /**
     * Visszaadja a kattintásnak a fal vonalára merőlegesen vett vetített pontját (képernyő-koordináta).
     */
    public double[] vetitClickFalra(RajzElem fal, int screenX, int screenY) {
        if (fal == null) {
            return new double[] {screenX, screenY};
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        double oszto = rajz != null && rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        double sx1 = fal.EgyenesX1 * oszto;
        double sy1 = fal.EgyenesY1 * oszto;
        double sx2 = fal.EgyenesX2 * oszto;
        double sy2 = fal.EgyenesY2 * oszto;
        double dx = sx2 - sx1;
        double dy = sy2 - sy1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return new double[] {sx1, sy1};
        }
        double t = ((screenX - sx1) * dx + (screenY - sy1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        return new double[] {sx1 + t * dx, sy1 + t * dy};
    }

    /**
     * Visszaadja az egér-pozícióhoz tartozó "alongCm" értéket (a fal mentén cm-ben) a megadott
     * falelem szempontjából. A kattintás merőlegesen a fal vonalára vetül.
     */
    public double projektaltFalonAlongCm(RajzElem fal, int screenX, int screenY) {
        if (fal == null) {
            return 0.0;
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        double oszto = rajz != null && rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        double sx1 = fal.EgyenesX1 * oszto;
        double sy1 = fal.EgyenesY1 * oszto;
        double sx2 = fal.EgyenesX2 * oszto;
        double sy2 = fal.EgyenesY2 * oszto;
        double dx = sx2 - sx1;
        double dy = sy2 - sy1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return 0.0;
        }
        double t = ((screenX - sx1) * dx + (screenY - sy1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        double falHosszCm = RajzFalNezetService.wallLengthCm(fal, marany, oszto);
        return t * falHosszCm;
    }

    /**
     * Beállítja a többes-eszköz rajzolási módot: az elsődleges eszközből és a további eszközökből
     * is egyetlen kattintás-sorozattal egyszerre kerülnek le egyenes szakaszok ugyanazon vonal mentén.
     *
     * @param primaryNev   az aktív "fő" eszköz neve (ez biztosítja a vonal viselkedését)
     * @param tovabbi      további eszköznevek (csak egyenes/egyenes-magassággal lehet köztük)
     * @param primaryTipus "Egyenes" vagy "Egyenes - Magassággal"
     */
    public void beallitTobbEszkozRajzMod(String primaryNev, java.util.List<String> tovabbi, String primaryTipus) {
        if (primaryNev == null || primaryNev.isEmpty()) {
            return;
        }
        EszkozNev = primaryNev;
        tobbEszkozNyomvonalFa = null;
        tobbEszkozNevek.clear();
        if (tovabbi != null) {
            for (String n : tovabbi) {
                if (n != null && !n.isEmpty() && !n.equals(primaryNev)) {
                    tobbEszkozNevek.add(n);
                }
            }
        }
        Txt.setText("Első pont: bal kattintás. Falra: bal gomb 1 mp a falvonalon.");
        if ("Egyenes - Magassággal".equals(primaryTipus)) {
            allapot = 5;
        } else {
            allapot = 12;
        }
        ((TervRajz) TervRajzLabel).folyamatos = 0;
        ((TervRajz) TervRajzLabel).icon = null;
        torolReferenciaMeres();
        megjegyezUtolsoRajzMod(allapot,
                "Több eszköz nyomvonala (" + (tobbEszkozNevek.size() + 1) + " db): "
                        + primaryNev + (tobbEszkozNevek.isEmpty() ? "" : " + " + String.join(", ", tobbEszkozNevek))
                        + " — bal: alaprajz, falra: bal gomb 1 mp");
        ujTobbEszkozSzinMunkamenet();
        NyomvonalSzinService.alkalmazAutomatikusSzin(this);
    }

    public void beallitTobbEszkozRajzMod(TobbEszkozNyomvonalNode nyomvonalFa, String primaryTipus) {
        if (nyomvonalFa == null || nyomvonalFa.nev == null || nyomvonalFa.nev.isEmpty()) {
            return;
        }
        beallitTobbEszkozRajzMod(nyomvonalFa.nev, nyomvonalFa.leszarmazottNevek(), primaryTipus);
        tobbEszkozNyomvonalFa = nyomvonalFa.masolat();
    }

    private void mentesEgyenesSzakasz(int vegX, int vegY, boolean folytatas) {
        int eredetiAllapot = allapot;
        x2 = vegX;
        y2 = vegY;
        if (x1 == x2 && y1 == y2) {
            frissitAllapotUzenet("A szakasz hossza 0, adj meg eltérő végpontot.");
            return;
        }
        double hosszCm = isFalNezetMod()
                ? falNezetVonalHosszCmKep(x1, y1, x2, y2)
                : SzakaszSzamolo() * marany;
        double nm = (hosszCm / 100.0) * (Belmagassag / 100.0);
        int tipus = 1;
        if (eredetiAllapot == 8) {
            frissitAllapotUzenet("A felület: " + nm + " nm");
        } else {
            tipus = 2;
            frissitAllapotUzenet("A hossza: " + Math.round(hosszCm) + " cm");
            Belmagassag = 0.0;
        }
        ((TervRajz) TervRajzLabel).folyamatos = 0;
        TervRajz rajz = (TervRajz) TervRajzLabel;
        int UjX1;
        int UjY1;
        int UjX2;
        int UjY2;
        if (isFalNezetMod()) {
            int[] p1 = falNezetMentettVonalPont(x1, y1, rajz);
            int[] p2 = falNezetMentettVonalPont(x2, y2, rajz);
            UjX1 = p1[0];
            UjY1 = p1[1];
            UjX2 = p2[0];
            UjY2 = p2[1];
        } else {
            UjX1 = (int) Math.round(x1 / rajz.Oszto);
            UjX2 = (int) Math.round(x2 / rajz.Oszto);
            UjY1 = (int) Math.round(y1 / rajz.Oszto);
            UjY2 = (int) Math.round(y2 / rajz.Oszto);
        }

        if (EszkozTarAblak != null && EszkozTarAblak.magassagpanel != null) {
            EszkozTarAblak.magassagpanel.setVisible(false);
        }

        String ertek = EszkozNev;
        if (isAlaprajzMod() && PlanWallRules.isFaliSzerelésNev(EszkozNev) && (tipus == 1 || tipus == 2)) {
            ertek = PlanWallRules.formatFalMeta(new PlanWallRules.FalOldalMeta());
        }
        String[] cel = aktualisMappaEsSzin();
        String kivId = cel[0];
        String rajzSzin = cel[1];
        boolean nyomvonal = tipus == 2
                || (tipus == 1 && !PlanWallRules.isFaliSzerelésNev(EszkozNev));
        if (nyomvonal) {
            Color vonalSzin = NyomvonalSzinService.biztositDolgozoSzin(this);
            rajzSzin = NyomvonalSzinService.rgbKod(vonalSzin);
        }
        int id = FoAblak.mysql.UjAlaprajzElem(RajzId, tipus + "", EszkozNev, ertek, UjX1 + "", UjY1 + "", UjX2 + "", UjY2 + "",
                effektivMappaId(kivId), Belmagassag, rajzSzin);
        RajzElem elem = new RajzElem(id, EszkozNev, tipus, UjX1, UjX2, UjY1, UjY2, DolgozoSzin, DolgozoSzinN, Belmagassag,
                (TervRajz) TervRajzLabel, FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kivId)), ertek, true);
        ertesitFalNezetSzinkron(id, elem);
        // Több eszköz egy nyomvonalon — a mini fa szerinti rajzelem-alárendeléssel.
        if (tobbEszkozNyomvonalFa != null && !tobbEszkozNyomvonalFa.gyerekek.isEmpty()) {
            for (TobbEszkozNyomvonalNode gy : tobbEszkozNyomvonalFa.gyerekek) {
                mentTobbEszkozNyomvonalGyerek(gy, id, UjX1, UjY1, UjX2, UjY2, Belmagassag);
            }
        } else if (!tobbEszkozNevek.isEmpty()) {
            for (String tovEszkoz : tobbEszkozNevek) {
                mentTobbEszkozNyomvonalGyerek(new TobbEszkozNyomvonalNode(tovEszkoz, java.util.List.of()),
                        id, UjX1, UjY1, UjX2, UjY2, Belmagassag);
            }
        }
        frissitHelyiFaKonnyitve();
        TervRajzLabel.repaint();

        if (folytatas) {
            x1 = x2;
            y1 = y2;
            rajz.X1 = x1;
            rajz.Y1 = y1;
            rajz.X2 = x1;
            rajz.Y2 = y1;
            allapot = eredetiAllapot;
            rajz.folyamatos = 1;
            if (EszkozTarAblak != null && EszkozTarAblak.magassagpanel != null) {
                EszkozTarAblak.magassagpanel.setVisible(eredetiAllapot == 8);
            }
            frissitAllapotUzenet(helyisegVarazsloLepes == HelyisegVarazslo.LEPES_TAP
                    ? "Táp szakasz mentve. Következő töréspont (bal katt), vagy jobb klikk = kész."
                    : "Szakasz mentve. Add meg a következő befejező pontot.");
        } else {
            allapot = -1;
            torolTobbEszkozSzinMunkamenet();
        }
    }

    private void mentesEgyenesSzakaszEsFolytat(int vegX, int vegY) {
        mentesEgyenesSzakasz(vegX, vegY, true);
    }

    private void ujTobbEszkozSzinMunkamenet() {
        tobbEszkozRajzSzinRand = new java.util.Random();
        tobbEszkozRajzSzinPerEszkoz.clear();
    }

    private void torolTobbEszkozSzinMunkamenet() {
        tobbEszkozRajzSzinRand = null;
        tobbEszkozRajzSzinPerEszkoz.clear();
    }

    private Color szinTobbEszkozNyomvonalhoz(String eszkozNev) {
        if (eszkozNev == null || eszkozNev.isEmpty()) {
            return new Color(231, 76, 60);
        }
        Color cached = tobbEszkozRajzSzinPerEszkoz.get(eszkozNev);
        if (cached != null) {
            return cached;
        }
        if (tobbEszkozRajzSzinRand == null) {
            ujTobbEszkozSzinMunkamenet();
        }
        Color uj = pickSzinTobbEszkozhoz(tobbEszkozRajzSzinRand);
        tobbEszkozRajzSzinPerEszkoz.put(eszkozNev, uj);
        return uj;
    }

    private void mentTobbEszkozNyomvonalGyerek(TobbEszkozNyomvonalNode node, int parentMappaId,
            int x1Log, int y1Log, int x2Log, int y2Log, double belmagassag) {
        if (node == null || node.nev == null || node.nev.isEmpty()) {
            return;
        }
        String nev = node.nev;
        if (FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='" + nev + "'") == 0) {
            return;
        }
        String tipusSzoveg = FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='" + nev + "'");
        int elemTipus;
        if ("Egyenes - Magassággal".equals(tipusSzoveg)) {
            elemTipus = 1;
        } else if ("Egyenes".equals(tipusSzoveg)) {
            elemTipus = 2;
        } else {
            return;
        }
        String elemErtek = nev;
        if (isAlaprajzMod() && PlanWallRules.isFaliSzerelésNev(nev) && (elemTipus == 1 || elemTipus == 2)) {
            elemErtek = PlanWallRules.formatFalMeta(new PlanWallRules.FalOldalMeta());
        }
        Color elemSzin = szinTobbEszkozNyomvonalhoz(nev);
        String elemSzinKod = elemSzin.getRed() + "," + elemSzin.getGreen() + "," + elemSzin.getBlue();
        int mappa = FalNezetKoordinata.effektivMappaId(parentMappaId);
        int elemId = FoAblak.mysql.UjAlaprajzElem(RajzId, elemTipus + "", nev, elemErtek,
                x1Log + "", y1Log + "", x2Log + "", y2Log + "",
                String.valueOf(mappa), belmagassag, elemSzinKod);
        RajzElem gyerekElem = new RajzElem(elemId, nev, elemTipus, x1Log, x2Log, y1Log, y2Log,
                elemSzin, "Szín", belmagassag,
                (TervRajz) TervRajzLabel, mappa, elemErtek, true);
        ertesitFalNezetSzinkron(elemId, gyerekElem);
        for (TobbEszkozNyomvonalNode gy : node.gyerekek) {
            mentTobbEszkozNyomvonalGyerek(gy, elemId, x1Log, y1Log, x2Log, y2Log, belmagassag);
        }
    }

    /** Megkülönböztető szín a többes-eszköz rajzoláshoz (a Színek palettából, fekete elhagyással). */
    private Color pickSzinTobbEszkozhoz(java.util.Random rand) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (rajz == null || rajz.Szinek == null || rajz.Szinek.isEmpty()) {
            return new Color(231, 76, 60);
        }
        for (int proba = 0; proba < 8; proba++) {
            Color c = rajz.Szinek.get(rand.nextInt(rajz.Szinek.size()));
            if (c == null) {
                continue;
            }
            int br = c.getRed() + c.getGreen() + c.getBlue();
            if (br > 90 && br < 720) {
                return c;
            }
        }
        return new Color(231, 76, 60);
    }

    private void installRajzModIsmetlesBillentyu() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "tervezoUtolsoRajzMod");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.SHIFT_DOWN_MASK), "tervezoUtolsoRajzMod");
        am.put("tervezoUtolsoRajzMod", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ismetelUtolsoRajzMod();
            }
        });
    }

    private void installRajzMegszakitasBillentyu() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "tervezoMegszakitRajzMod");
        am.put("tervezoMegszakitRajzMod", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                megszakitAktualisRajzFolyamat();
            }
        });
    }

    private void installRajzTorlesBillentyu() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "tervezoTorlesMegerosit");
        am.put("tervezoTorlesMegerosit", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                torolKijelolteketDeleteBillentyuvel();
            }
        });
    }

    private void megszakitAktualisRajzFolyamat() {
        if (allapot == 0 || allapot == 1) {
            inditMeretarany();
            return;
        }
        if (allapot == -1) {
            return;
        }
        boolean ajanlatMeres = ajanlatHosszMeresKeszen != null || ajanlatHosszMeresMegszakitva != null;
        TervRajz rajz = (TervRajz) TervRajzLabel;

        if (allapot == 48 || allapot == 49) {
            // Folyamatban levő ecsetvonás megszakítása mentés nélkül.
            hatterEcsetUndoSnap = null;
            hatterEcsetUndoPath = "";
            hatterEcsetUtolsoIx = -1;
            hatterEcsetUtolsoIy = -1;
            frissitHatterAlapFromDb();
            rajz.clearHatterEcsetKurzor();
        }

        if (hatterMozgatElem != null) {
            hatterMozgatElem.EgyenesX1 = hatterMozgatOrigX1;
            hatterMozgatElem.EgyenesX2 = hatterMozgatOrigX2;
            hatterMozgatElem.EgyenesY1 = hatterMozgatOrigY1;
            hatterMozgatElem.EgyenesY2 = hatterMozgatOrigY2;
            hatterMozgatElem = null;
        }
        if (elemMozgatElem != null) {
            elemMozgatElem.EgyenesX1 = elemMozgatOrigX1;
            elemMozgatElem.EgyenesX2 = elemMozgatOrigX2;
            elemMozgatElem.EgyenesY1 = elemMozgatOrigY1;
            elemMozgatElem.EgyenesY2 = elemMozgatOrigY2;
            elemMozgatElem = null;
        }

        szovegAzonnaliPozicionalasAktiv = false;
        szovegPozicionalasUtanKattintasElnyel = false;
        kijelolesHuzas = false;
        kijelolesStartX = -1;
        kijelolesStartY = -1;
        alaprajzGyorsPozFalNezetElemId = -1;
        alaprajzGyorsPozFalElemId = -1;

        rajz.folyamatos = 0;
        rajz.X1 = x1;
        rajz.Y1 = y1;
        rajz.X2 = x1;
        rajz.Y2 = y1;
        allapot = -1;
        falLefordulasAktiv = false;
        megallitFalLefordulasHosszuLenyom();
        falLefordulasHosszuLenyomElnyelKlik = false;
        torolTobbEszkozSzinMunkamenet();
        torolReferenciaMeres();
        frissitFalIkonPozicioSavLathato(false);
        if (EszkozTarAblak != null && EszkozTarAblak.magassagpanel != null) {
            EszkozTarAblak.magassagpanel.setVisible(false);
        }
        frissitRajzAlapTarEszkozAllapotok();
        frissitAllapotUzenet("Aktuális eszköz megszakítva.");
        TervRajzLabel.repaint();
        if (ajanlatMeres) {
            ajanlatHosszMeresMegszakitasJelzes();
        }
    }

    private void frissitRajzAlapTarEszkozAllapotok() {
        if (RajzAlapTarAblak != null) {
            RajzAlapTarAblak.frissitEszkozAllapotok();
        }
    }

    private void torolKijelolteketDeleteBillentyuvel() {
        Component focus = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (focus instanceof javax.swing.text.JTextComponent) {
            return;
        }
        if (allapot != -1 && allapot != 54) {
            return;
        }
        List<RajzElem> kijelolt = gyujtKijeloltTorlendoElemek();
        if (kijelolt.isEmpty() && Tabla != null && Tabla.fa != null && Tabla.fa.tree != null) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) Tabla.fa.tree.getLastSelectedPathComponent();
            if (node != null && node.getUserObject() instanceof RajzElem elem && elem.getId() > 0) {
                RajzElem valos = keresRajzElemId(elem.getId());
                if (valos != null && valos.getId() > 0) {
                    kijelolt.add(valos);
                }
            }
        }
        if (kijelolt.isEmpty()) {
            frissitAllapotUzenet("Nincs kijelölt elem törléshez.");
            return;
        }
        boolean torolve = torolRajzElemekMegerositessel(kijelolt);
        if (torolve) {
            allapot = -1;
            frissitFalIkonPozicioSavLathato(false);
            TervRajzLabel.repaint();
            frissitRajzAlapTarEszkozAllapotok();
        }
    }

    public void mentProjektAlapMagassagCm(double cm) {
        if (cm <= 0.0) {
            return;
        }
        Belmagassag = cm;
        final String rajzIdLocal = RajzId;
        final double cmLocal = cm;
        RAJZ_DB_EXECUTOR.execute(() ->
                FoAblak.mysql.AdatAtir("rajzok", "fal_magassag_cm", String.valueOf(cmLocal), "WHERE id='" + rajzIdLocal + "'"));
    }

    public boolean isFaliSzerelesTeruletMod() {
        return faliSzerelesTeruletMod;
    }

    public void setFaliSzerelesTeruletMod(boolean aktiv) {
        faliSzerelesTeruletMod = aktiv;
        if (allapot == 12 || allapot == 60) {
            allapot = aktiv ? 60 : 12;
        }
    }

    private void betoltProjektAlapMagassagCm() {
        if (EszkozTarAblak == null || EszkozTarAblak.Bm == null) {
            return;
        }
        double cm = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "fal_magassag_cm", "WHERE id='" + RajzId + "'"));
        if (cm <= 0.0) {
            cm = Funkciok.SzovegDoublera(EszkozTarAblak.Bm.getText());
        }
        if (cm <= 0.0) {
            cm = 300.0;
        }
        Belmagassag = cm;
        EszkozTarAblak.Bm.setText(String.valueOf((int) Math.round(cm)));
    }

    public List<RajzElem> kijeloltBelmagassagSzerkeszthetoElemek() {
        List<RajzElem> lista = new ArrayList<>();
        if (!(TervRajzLabel instanceof TervRajz rajz)) {
            return lista;
        }
        for (RajzElem elem : rajz.Elemek) {
            if (elem == null || elem.getId() <= 0 || elem.Kivalasztott != 1) {
                continue;
            }
            if (elem.Tipus == 1 || elem.Tipus == 2 || elem.Tipus == 4) {
                lista.add(elem);
            }
        }
        return lista;
    }

    public int alkalmazBelmagassagKijeloltekre(double cm) {
        if (cm <= 0.0) {
            return 0;
        }
        List<RajzElem> lista = kijeloltBelmagassagSzerkeszthetoElemek();
        if (lista.isEmpty()) {
            return 0;
        }
        final double cmLocal = cm;
        for (RajzElem elem : lista) {
            elem.Belm = cm;
            final int eid = elem.getId();
            RAJZ_DB_EXECUTOR.execute(() ->
                    FoAblak.mysql.AdatAtir("rajzelem", "belmagassag", String.valueOf(cmLocal), "WHERE id='" + eid + "'"));
        }
        return lista.size();
    }

    /** Ctrl+Z: utolsó háttér-pixel / háttér-mozgatás visszavonása (max. 3 lépés). */
    private void installRajzVisszavonBillentyu() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "tervezoRajzVisszavon");
        am.put("tervezoRajzVisszavon", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                visszavonUtolso();
            }
        });
    }

    private static BufferedImage klonaBufferedImage(BufferedImage src) {
        if (src == null) {
            return null;
        }
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }

    private static void irRasterFajlba(BufferedImage img, File f) throws IOException {
        if (img == null || f == null) {
            return;
        }
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        String n = f.getName().toLowerCase(Locale.ROOT);
        if (n.endsWith(".png")) {
            ImageIO.write(img, "png", f);
        } else if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            ImageIO.write(img, "jpg", f);
        } else {
            ImageIO.write(img, "png", f);
        }
    }

    private void pushRajzUndo(Runnable r) {
        while (rajzUndoVerem.size() >= RAJZ_UNDO_MAX) {
            rajzUndoVerem.pollFirst();
        }
        rajzUndoVerem.addLast(r);
        frissitVisszavonGombAllapot();
    }

    /** Visszavonás (ikon / Ctrl+Z): háttér ecset–radír mentett vonása vagy háttér elem mozgatása. */
    public void visszavonUtolso() {
        if (rajzUndoVerem.isEmpty()) {
            frissitAllapotUzenet("Nincs visszavonható lépés.");
            return;
        }
        Runnable r = rajzUndoVerem.pollLast();
        try {
            r.run();
            frissitAllapotUzenet("Visszavonva.");
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Rajz visszavonás", ex);
            frissitAllapotUzenet("Visszavonás sikertelen.");
        }
        TervRajzLabel.repaint();
        frissitVisszavonGombAllapot();
    }

    public boolean vanRajzVisszavonas() {
        return !rajzUndoVerem.isEmpty();
    }

    void frissitVisszavonGombAllapot() {
        if (RajzAlapTarAblak != null) {
            RajzAlapTarAblak.frissitVisszavonGombAllapot();
        }
    }

    private void applyUndoHatterPixel(BufferedImage snap, String utvonal) {
        if (snap == null || utvonal == null || utvonal.isEmpty()) {
            return;
        }
        try {
            irRasterFajlba(snap, new File(utvonal));
            ((TervRajz) TervRajzLabel).setHatterAlapUtvonal(utvonal);
            rajzForrasKepAbszolutUtvonal = new File(utvonal).getAbsolutePath();
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Háttér visszavonás (fájl)", ex);
        }
    }

    private RajzElem keresRajzElemId(int id) {
        for (RajzElem e : ((TervRajz) TervRajzLabel).Elemek) {
            if (e != null && e.getId() == id) {
                return e;
            }
        }
        return null;
    }

    private void applyUndoHatterMozgat(int elemId, int x1, int x2, int y1, int y2) {
        RajzElem e = keresRajzElemId(elemId);
        if (e == null) {
            return;
        }
        e.EgyenesX1 = x1;
        e.EgyenesX2 = x2;
        e.EgyenesY1 = y1;
        e.EgyenesY2 = y2;
        hatterElemPozicioAdatbazisba(e);
    }

    private void leptetNagyitasBillentyuvel(int deltaSzazalek) {
        if (RajzAlapTarAblak != null) {
            RajzAlapTarAblak.leptetNagyitas(deltaSzazalek);
        }
    }

    /** Nyílbillentyűk: rajz görgetése a JScrollPane-ban (rajz olvasó nézetben). */
    private void installRajzNyilGorgetes() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke("UP"), "rajzGorgetFel");
        im.put(KeyStroke.getKeyStroke("DOWN"), "rajzGorgetLe");
        im.put(KeyStroke.getKeyStroke("LEFT"), "rajzGorgetBalra");
        im.put(KeyStroke.getKeyStroke("RIGHT"), "rajzGorgetJobbra");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, 0), "rajzNagyitPlusz");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_PLUS, 0), "rajzNagyitPlusz");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.SHIFT_DOWN_MASK), "rajzNagyitPlusz");
        KeyStroke ksPlusTyped = KeyStroke.getKeyStroke('+');
        if (ksPlusTyped != null) {
            im.put(ksPlusTyped, "rajzNagyitPlusz");
        }
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, 0), "rajzNagyitMinusz");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, 0), "rajzNagyitMinusz");
        KeyStroke ksMinusTyped = KeyStroke.getKeyStroke('-');
        if (ksMinusTyped != null) {
            im.put(ksMinusTyped, "rajzNagyitMinusz");
        }
        am.put("rajzGorgetFel", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JScrollBar v = Gorgeto.getVerticalScrollBar();
                int vUnit = Math.max(24, v.getUnitIncrement());
                v.setValue(v.getValue() - vUnit);
            }
        });
        am.put("rajzGorgetLe", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JScrollBar v = Gorgeto.getVerticalScrollBar();
                int vUnit = Math.max(24, v.getUnitIncrement());
                v.setValue(v.getValue() + vUnit);
            }
        });
        am.put("rajzGorgetBalra", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JScrollBar h = Gorgeto.getHorizontalScrollBar();
                int hUnit = Math.max(24, h.getUnitIncrement());
                h.setValue(h.getValue() - hUnit);
            }
        });
        am.put("rajzGorgetJobbra", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JScrollBar h = Gorgeto.getHorizontalScrollBar();
                int hUnit = Math.max(24, h.getUnitIncrement());
                h.setValue(h.getValue() + hUnit);
            }
        });
        am.put("rajzNagyitPlusz", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                leptetNagyitasBillentyuvel(10);
            }
        });
        am.put("rajzNagyitMinusz", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                leptetNagyitasBillentyuvel(-10);
            }
        });
    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Txt = new javax.swing.JLabel();
        MeretArany = new javax.swing.JPanel();
        maranyhossz = new javax.swing.JTextField();
        jButton2 = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        Gorgeto = new javax.swing.JScrollPane();
        TervRajzLabel = new TervRajz();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Rajz olvasó");
        setName("Tervezo"); // NOI18N

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png"))); // NOI18N
        KivalasBtn.setName("Kiválás"); // NOI18N
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        KivalasBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KivalasBtnMouseClicked(evt);
            }
        });

        allapotSavLabel = new javax.swing.JLabel();
        allapotSavLabel.setOpaque(true);
        allapotSavLabel.setBackground(new java.awt.Color(248, 250, 252));
        allapotSavLabel.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, new java.awt.Color(198, 203, 210)),
                javax.swing.BorderFactory.createEmptyBorder(10, 14, 12, 14)));
        allapotSavLabel.setFont(allapotSavLabel.getFont().deriveFont(Font.PLAIN, 13f));
        allapotSavLabel.setVerticalAlignment(javax.swing.SwingConstants.TOP);

        frissitAllapotUzenet("Tájékoztató label");

        falIkonPozicioSavHost = new javax.swing.JPanel();
        falIkonPozicioSavHost.setVisible(false);
        falIkonPozicioSavHost.setBackground(new java.awt.Color(248, 250, 252));
        falIkonPozicioSavHost.setBorder(javax.swing.BorderFactory.createMatteBorder(
                1, 0, 0, 0, new java.awt.Color(198, 203, 210)));

        jButton2.setText("Mentés");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        jLabel1.setText("cm");

        javax.swing.GroupLayout MeretAranyLayout = new javax.swing.GroupLayout(MeretArany);
        MeretArany.setLayout(MeretAranyLayout);
        MeretAranyLayout.setHorizontalGroup(
            MeretAranyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(MeretAranyLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(maranyhossz, javax.swing.GroupLayout.PREFERRED_SIZE, 76, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 10, Short.MAX_VALUE)
                .addComponent(jButton2)
                .addContainerGap())
        );
        MeretAranyLayout.setVerticalGroup(
            MeretAranyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MeretAranyLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(MeretAranyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(maranyhossz, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButton2)
                    .addComponent(jLabel1)))
        );

        Gorgeto.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseMoved(java.awt.event.MouseEvent evt) {
                GorgetoMouseMoved(evt);
            }
        });
        Gorgeto.addMouseWheelListener(new java.awt.event.MouseWheelListener() {
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent evt) {
                GorgetoMouseWheelMoved(evt);
            }
        });
        Gorgeto.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                GorgetoMouseClicked(evt);
            }
        });
        Gorgeto.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                GorgetoKeyPressed(evt);
            }
        });

        TervRajzLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        TervRajzLabel.setIcon(Eicon);
        TervRajzLabel.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        TervRajzLabel.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent evt) {
                TervRajzLabelMouseMoved(evt);
                pontNagyitoMozgasFrissit(evt);
            }

            @Override
            public void mouseDragged(java.awt.event.MouseEvent evt) {
                TervRajzLabelMouseMoved(evt);
                pontNagyitoMozgasFrissit(evt);
            }
        });
        TervRajzLabel.addMouseWheelListener(new java.awt.event.MouseWheelListener() {
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent evt) {
                TervRajzLabelMouseWheelMoved(evt);
            }
        });
        TervRajzLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent evt) {
                TervRajzLabelMousePressed(evt);
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                TervRajzLabelMouseReleased(evt);
            }

            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                TervRajzLabelMouseClicked(evt);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                if (pontNagyito != null) {
                    pontNagyito.elrejt();
                }
                elrejtSoroltMinimap();
                ((TervRajz) TervRajzLabel).clearHatterEcsetKurzor();
            }
        });
        Gorgeto.setViewportView(TervRajzLabel);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Txt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MeretArany, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 670, Short.MAX_VALUE)
                .addComponent(BezarBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KivalasBtn)
                .addContainerGap())
            .addComponent(Gorgeto)
            .addComponent(falIkonPozicioSavHost, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(allapotSavLabel)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(BezarBtn, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(KivalasBtn, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(MeretArany, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(Txt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Gorgeto, javax.swing.GroupLayout.DEFAULT_SIZE, 680, Short.MAX_VALUE)
                        .addComponent(falIkonPozicioSavHost, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(allapotSavLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("Tervezo");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public void MeretBeallitas() {
          frissitAllapotUzenet("Rajz betöltése folyamatban.");
    }
    
    private void BezarBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_BezarBtnMouseClicked
        FoAblak.ValtoAblak.remove(FoAblak.ValtoAblak.getSelectedIndex());
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
            FoAblak.repaint();
        }
    }//GEN-LAST:event_BezarBtnMouseClicked

    private void KivalasBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KivalasBtnMouseClicked
        if(KivalasBtn.getName().equals("Kiválás")) {
            Kivalas();
            BezarBtn.hide();
        }
        else {
            KivalasBtn.setName("Kiválás");
            Beill();
            BezarBtn.show();
        }
    }//GEN-LAST:event_KivalasBtnMouseClicked

    private void GorgetoMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_GorgetoMouseClicked
        
    }//GEN-LAST:event_GorgetoMouseClicked

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        
        if(((x1 - x2) > 10) || ((x1 - x2) < -10) || ((y1 - y2) > 10) || ((y1 - y2) < -10)) {
            double kulonbseg = SzakaszSzamolo();
            logger.info("A kül: " + kulonbseg + "\r\n");
            double beirt = Funkciok.SzovegDoublera(maranyhossz.getText());
            marany = (beirt / kulonbseg);
            frissitAllapotUzenet("Méretarány sikeressen beállítva.");
            MeretArany.setVisible(false);
            logger.info("A méretarány: " + marany + "\r\n");
            final String rajzIdLocal = RajzId;
            final double maranyLocal = marany;
            final int nagyitasLocal = RajzAlapTarAblak.nagyito.getValue();
            RAJZ_DB_EXECUTOR.execute(() -> {
                FoAblak.mysql.AdatAtir("rajzok", "marany", maranyLocal+"", "WHERE id='"+rajzIdLocal+"'");
                FoAblak.mysql.AdatAtir("rajzok", "nagyitas", nagyitasLocal+"", "WHERE id='"+rajzIdLocal+"'");
            });
            if (RajzAlapTarAblak != null) {
                RajzAlapTarAblak.frissitEszkozAllapotok();
            }
        }
        else {
            frissitAllapotUzenet("Hiba a méretarány beállításakor, próbáld újra.");
            allapot = 0;
        }
    }//GEN-LAST:event_jButton2ActionPerformed

    private void TervRajzLabelMousePressed(java.awt.event.MouseEvent evt) {
        if (SwingUtilities.isRightMouseButton(evt)) {
            return;
        }
        if (SwingUtilities.isLeftMouseButton(evt) && nyomvonalFalraForditasModban()) {
            inditFalLefordulasHosszuLenyom(evt.getX(), evt.getY());
        }
        if (allapot == -1 && SwingUtilities.isLeftMouseButton(evt) && TervRajzLabel instanceof TervRajz rajz) {
            RajzElem ikonElem = rajz.LekerMozgatoIkonElem(evt.getX(), evt.getY());
            if (ikonElem != null) {
                inditElemMozgatast(ikonElem, evt);
                return;
            }
        }
        if (allapot == 48 || allapot == 49) {
            if (hatterMappaId <= 0) {
                frissitAllapotUzenet("Háttér mappa hiányzik — nem lehet háttérképet szerkeszteni.");
                return;
            }
            frissitHatterAlapFromDb();
            if (!((TervRajz) TervRajzLabel).vanHatterAlapKep()) {
                frissitAllapotUzenet("Nincs háttérkép — a megnyitott rajzfájl képe nem található az útvonalon.");
                return;
            }
            TervRajz r = (TervRajz) TervRajzLabel;
            hatterEcsetUndoSnap = r.masolHatterMegjelenitendoRaster();
            hatterEcsetUndoPath = r.getHatterAlapUtvonalCache() != null ? r.getHatterAlapUtvonalCache() : "";
            r.ensureHatterSzerkesztettRaster();
            int[] p = new int[2];
            r.komponensbolKepKoordinata(evt.getX(), evt.getY(), p);
            hatterEcsetUtolsoIx = p[0];
            hatterEcsetUtolsoIy = p[1];
            hatterEcsetRajzolEsRepaint(r, p[0], p[1], p[0], p[1], allapot == 49);
            frissitHatterEcsetKurzor(evt);
            return;
        }
        if (allapot == 53) {
            if (szovegAzonnaliPozicionalasAktiv && SwingUtilities.isLeftMouseButton(evt)) {
                return;
            }
            if (hatterMappaId <= 0) {
                return;
            }
            TervRajz r = (TervRajz) TervRajzLabel;
            RajzElem e = r.LekerHatterElem(evt.getX(), evt.getY());
            if (e == null) {
                hatterMozgatElem = null;
                return;
            }
            hatterMozgatElem = e;
            hatterMozgatOrigX1 = e.EgyenesX1;
            hatterMozgatOrigX2 = e.EgyenesX2;
            hatterMozgatOrigY1 = e.EgyenesY1;
            hatterMozgatOrigY2 = e.EgyenesY2;
            hatterMozgatStartLX = logikaiX(evt);
            hatterMozgatStartLY = logikaiY(evt);
        }
        if (allapot == 54) {
            TervRajz r = (TervRajz) TervRajzLabel;
            if (isAlaprajzMod()) {
                SoroltCsoportRajzInfo sorolt = r.talalSoroltCsoportKepponton(evt.getX(), evt.getY());
                if (sorolt != null) {
                    elemMozgatElem = null;
                    soroltMozgatCsoport = sorolt;
                    int[] eltol = r.soroltCsoportRajzEltolas.computeIfAbsent(sorolt.csoportId, k -> new int[] {0, 0});
                    soroltMozgatOrigDx = eltol[0];
                    soroltMozgatOrigDy = eltol[1];
                    soroltMozgatStartX = evt.getX();
                    soroltMozgatStartY = evt.getY();
                    elrejtSoroltMinimap();
                    frissitAllapotUzenet("Sorolt csoport jelölő: húzd odébb (a valós szerelvények helye nem változik).");
                    TervRajzLabel.repaint();
                    return;
                }
            }
            RajzElem e = r.LekerElem(evt.getX(), evt.getY());
            elemMozgatHatterReteg = false;
            if ((e == null || e.getId() <= 0) && isAlaprajzMod() && hatterMappaId > 0) {
                RajzElem hatter = r.LekerHatterElem(evt.getX(), evt.getY());
                if (hatter != null && hatter.getId() > 0) {
                    e = hatter;
                    elemMozgatHatterReteg = true;
                }
            }
            if (e == null || e.getId() <= 0
                    || (!elemMozgatHatterReteg && !RajzElemKapcsolatService.isSzinkronizalhatoTipus(e.Tipus))) {
                elemMozgatElem = null;
                elemMozgatHatterReteg = false;
                soroltMozgatCsoport = null;
                if (isFalNezetMod()) {
                    frissitAllapotUzenet("Mozgatás: kattints egy ikonra vagy vonalra a falnézeten.");
                } else {
                    frissitAllapotUzenet("Mozgatás: kattints egy elemre, szövegre, háttér vonalra/alakzatra vagy sorolt csoport jelölőre.");
                }
                TervRajzLabel.repaint();
                return;
            }
            soroltMozgatCsoport = null;
            for (RajzElem elem : r.Elemek) {
                elem.Kivalasztott = (elem != null && elem.getId() == e.getId()) ? 1 : 0;
            }
            if (Tabla != null && Tabla.fa != null) {
                Tabla.fa.selectNodeById(String.valueOf(e.getId()));
            }
            frissitFalIkonPozicioSavLathato(e.Tipus == 4);
            elemMozgatElem = e;
            if (elemMozgatHatterReteg) {
                frissitAllapotUzenet("Háttér elem: húzd odébb (szöveg / vonal / alakzat).");
            }
            elemMozgatOrigX1 = e.EgyenesX1;
            elemMozgatOrigX2 = e.EgyenesX2;
            elemMozgatOrigY1 = e.EgyenesY1;
            elemMozgatOrigY2 = e.EgyenesY2;
            beallitElemMozgatKezdopont(evt, e, r);
        }
    }

    private void beallitElemMozgatKezdopont(MouseEvent evt, RajzElem e, TervRajz r) {
        int wLog = Math.max(1, e.EgyenesX2);
        int hLog = Math.max(1, e.EgyenesY2);
        if (isFalNezetMod() && e.Tipus == 4) {
            r.frissitFalNezetLayout();
            elemMozgatStartCxLog = e.EgyenesX1 + wLog / 2.0;
            elemMozgatStartCyPadloLog = e.EgyenesY1 + hLog / 2.0;
            elemMozgatStartLX = evt.getX();
            elemMozgatStartLY = evt.getY();
        } else {
            elemMozgatStartLX = logikaiX(evt);
            elemMozgatStartLY = logikaiY(evt);
        }
    }

    private void inditElemMozgatast(RajzElem elem, MouseEvent evt) {
        if (elem == null || elem.getId() <= 0 || !RajzElemKapcsolatService.isSzinkronizalhatoTipus(elem.Tipus)) {
            return;
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        for (RajzElem e : rajz.Elemek) {
            e.Kivalasztott = (e.getId() == elem.getId()) ? 1 : 0;
        }
        elemMozgatElem = elem;
        elemMozgatOrigX1 = elem.EgyenesX1;
        elemMozgatOrigX2 = elem.EgyenesX2;
        elemMozgatOrigY1 = elem.EgyenesY1;
        elemMozgatOrigY2 = elem.EgyenesY2;
        beallitElemMozgatKezdopont(evt, elem, rajz);
        if (Tabla != null && Tabla.fa != null) {
            Tabla.fa.selectNodeById(String.valueOf(elem.getId()));
        }
        allapot = 54;
        frissitFalIkonPozicioSavLathato(elem.Tipus == 4);
        frissitAllapotUzenet("Mozgatás aktív: húzd odébb az elemet.");
        TervRajzLabel.repaint();
    }

    private void TervRajzLabelMouseReleased(java.awt.event.MouseEvent evt) {
        if (SwingUtilities.isRightMouseButton(evt)) {
            return;
        }
        if (SwingUtilities.isLeftMouseButton(evt)) {
            megallitFalLefordulasHosszuLenyom();
        }
        if (allapot == 48 || allapot == 49) {
            boolean voltVonas = hatterEcsetUtolsoIx >= 0;
            BufferedImage undoSnap = hatterEcsetUndoSnap;
            String undoPath = hatterEcsetUndoPath;
            if (voltVonas) {
                mentHatterKeziRajz();
                if (undoSnap != null && undoPath != null && !undoPath.isEmpty()) {
                    final BufferedImage imm = klonaBufferedImage(undoSnap);
                    final String pth = undoPath;
                    pushRajzUndo(() -> applyUndoHatterPixel(imm, pth));
                }
            }
            hatterEcsetUndoSnap = null;
            hatterEcsetUndoPath = "";
            hatterEcsetUtolsoIx = -1;
            hatterEcsetUtolsoIy = -1;
            frissitHatterEcsetKurzor(evt);
            return;
        }
        if (allapot == 53 && hatterMozgatElem != null) {
            if (szovegAzonnaliPozicionalasAktiv && SwingUtilities.isLeftMouseButton(evt)) {
                mozgatHatterElemAktualisPont(evt);
                int szovegId = hatterMozgatElem.getId();
                hatterElemPozicioAdatbazisba(hatterMozgatElem);
                hatterMozgatElem.Kivalasztott = 1;
                hatterMozgatElem = null;
                szovegAzonnaliPozicionalasAktiv = false;
                szovegPozicionalasUtanKattintasElnyel = true;
                allapot = -1;
                if (Tabla != null && Tabla.fa != null) {
                    Tabla.fa.ListaFrissit();
                    Tabla.fa.selectNodeById(String.valueOf(szovegId));
                }
                frissitAllapotUzenet("Szöveg pozíció rögzítve.");
                frissitRajzAlapTarEszkozAllapotok();
                TervRajzLabel.repaint();
                return;
            }
            final int mozgatId = hatterMozgatElem.getId();
            final int ux1 = hatterMozgatOrigX1;
            final int ux2 = hatterMozgatOrigX2;
            final int uy1 = hatterMozgatOrigY1;
            final int uy2 = hatterMozgatOrigY2;
            hatterElemPozicioAdatbazisba(hatterMozgatElem);
            frissitAllapotUzenet("Háttér elem pozíció mentve.");
            pushRajzUndo(() -> applyUndoHatterMozgat(mozgatId, ux1, ux2, uy1, uy2));
            hatterMozgatElem = null;
        }
        if (allapot == 54 && soroltMozgatCsoport != null && isAlaprajzMod()) {
            TervRajz r = (TervRajz) TervRajzLabel;
            int csoportId = soroltMozgatCsoport.csoportId;
            int[] eltol = r.soroltCsoportRajzEltolas.get(csoportId);
            if (eltol != null && FoAblak != null && FoAblak.mysql != null) {
                SoroltCsoportService.mentAlaprajzJeloloEltolas(
                        FoAblak.mysql, csoportId, eltol[0], eltol[1]);
            }
            soroltMozgatCsoport = null;
            frissitAllapotUzenet("Sorolt csoport jelölő áthelyezve és mentve (a valós szerelvények helye változatlan).");
            TervRajzLabel.repaint();
            return;
        }
        if (allapot == 54 && elemMozgatElem != null) {
            boolean pozicioValtozott = elemMozgatElem.EgyenesX1 != elemMozgatOrigX1
                    || elemMozgatElem.EgyenesX2 != elemMozgatOrigX2
                    || elemMozgatElem.EgyenesY1 != elemMozgatOrigY1
                    || elemMozgatElem.EgyenesY2 != elemMozgatOrigY2;
            if (!pozicioValtozott) {
                if (isFalNezetMod()) {
                    frissitAllapotUzenet("Elem kijelölve. Húzd odébb a mozgatáshoz (elem-mozgatás aktív).");
                    TervRajzLabel.repaint();
                    return;
                }
                frissitAllapotUzenet("Elem kijelölve. Húzással lehet mozgatni.");
                elemMozgatElem = null;
                allapot = -1;
                return;
            }
            if (elemMozgatHatterReteg) {
                hatterElemPozicioAdatbazisba(elemMozgatElem);
                frissitAllapotUzenet("Háttér elem áthelyezve.");
            } else {
                if (isFalNezetMod() && elemMozgatElem.Tipus == 4) {
                    sorolFalNezetIkonHaKozeli(elemMozgatElem, elemMozgatElem.getId());
                    SoroltCsoportService.syncAfterIkonValtozas(this, elemMozgatElem);
                }
                elemPozicioAdatbazisba(elemMozgatElem);
                if (isFalNezetMod()) {
                    ertesitFalNezetSzinkron(elemMozgatElem.getId(), elemMozgatElem);
                } else {
                    TervRajzLabel.repaint();
                }
                frissitAllapotUzenet("Elem áthelyezve.");
            }
            elemMozgatElem = null;
            elemMozgatHatterReteg = false;
            allapot = -1;
        }
    }

    public boolean isFalNezetMod() {
        return falNezetKontext != null;
    }

    public FalNezetKontext getFalNezetKontext() {
        return falNezetKontext;
    }

    public boolean isAlaprajzMod() {
        return falNezetKontext == null;
    }

    public void inditNyomvonalTervezot() {
        NyomvonalTervezoService.indit(this);
    }

    public void inditHelyisegRajzot() {
        HelyisegRajzService.inditTeglalapot(this);
    }

    public void inditHelyisegKiegeszitest() {
        HelyisegRajzService.inditKiegeszitest(this);
    }

    /**
     * Falnézet: ikon lerakása kézzel megadott BAL/JOBB perem + padló (cm) értékekből.
     * Eszköztár → magasság panel alatti „Lerak” gomb.
     */
    public void lerakIkonPoziciobol(double pozicioPeremCm, double magassagPadloCm, String pozicioOldal) {
        if (!isFalNezetMod() || falNezetKontext == null || EszkozNev == null || EszkozNev.isEmpty()) {
            frissitAllapotUzenet("Falnézet ikon lerakás: előbb válassz ikont az Eszköztárból.");
            return;
        }
        if (allapot != 7) {
            frissitAllapotUzenet("Falnézet ikon lerakás: előbb válassz „Ikon” típusú eszközt.");
            return;
        }
        TervRajz rajz = (TervRajz) TervRajzLabel;
        int szelesseg = Math.max(1, (int) Math.round(rajz.szelesseg));
        int hosszusag = Math.max(1, (int) Math.round(rajz.hosszusag));
        int[] xy = FalMeretSzamitas.logCoordsFromPosition(
                pozicioOldal, pozicioPeremCm, magassagPadloCm,
                falNezetKontext.falHosszCm(), falNezetKontext.falMagassagCm(), falNezetKontext.marany(),
                szelesseg, hosszusag);
        int ujX1 = xy[0];
        int ujY1 = xy[1];
        boolean szekreny = szekrenyEszkozLerakas;
        if (szekreny) {
            szekrenyEszkozLerakas = false;
        }
        String ikonAdat = szekreny ? SzekrenyService.IKON_MARKER : lekerEszkozIkonAdat(EszkozNev);
        String[] cel = aktualisMappaEsSzin();
        String kivId = cel[0];
        String szin = cel[1];
        rajz.folyamatos = 0;
        RajzElem elem = new RajzElem(kovetkezoIdeiglenesFalNezetElemId(), EszkozNev, 4, ujX1, szelesseg, ujY1, hosszusag,
                DolgozoSzin, DolgozoSzinN, 0.0, rajz, FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kivId)),
                ikonAdat, true);
        sorolFalNezetIkonHaKozeli(elem, elem.getId());
        lerakFalNezetIkonElem(elem, szin, effektivMappaId(kivId), null, szekreny);
        frissitHelyiFaKonnyitve();
        TervRajzLabel.repaint();
        FalElemMeret meret = FalMeretSzamitas.szamol(elem,
                falNezetKontext.falHosszCm(), falNezetKontext.falMagassagCm(), falNezetKontext.marany(), rajz.Oszto);
        frissitAllapotUzenet("Ikon lerakva (középpont): " + meret.meretFelirat
                + " (" + pozicioOldal + " " + Math.round(pozicioPeremCm) + " cm · padló "
                + Math.round(magassagPadloCm) + " cm)");
        allapot = -1;
        torolReferenciaMeres();
    }

    /** Falnézet: a rajzmező kitölti a görgető nézet méretét. */
    public void meretezFalNezetKitoltesre() {
        if (!isFalNezetMod() || Gorgeto == null || TervRajzLabel == null) {
            return;
        }
        Dimension vp = Gorgeto.getViewport().getExtentSize();
        if (vp.width > 0 && vp.height > 0) {
            TervRajzLabel.setPreferredSize(new Dimension(vp.width, vp.height));
            TervRajzLabel.setSize(vp.width, vp.height);
        }
        TervRajz r = (TervRajz) TervRajzLabel;
        r.frissitFalNezetLayout();
        r.invalidateIkonKirajzolasGyorsitotarak();
        Gorgeto.revalidate();
        Gorgeto.repaint();
        TervRajzLabel.repaint();
    }

    private String effektivMappaId(String kiv_id) {
        return String.valueOf(FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id)));
    }

    private boolean letezoRajzElemId(int id) {
        if (id <= 0 || !(TervRajzLabel instanceof TervRajz rajz)) {
            return id == 0;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.getId() == id) {
                return true;
            }
        }
        return false;
    }

    private String[] aktualisMappaEsSzin() {
        String kivId = "0";
        String szin = "0,0,0";
        if (Tabla != null && Tabla.fa != null && Tabla.fa.tree != null) {
            DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) Tabla.fa.tree.getLastSelectedPathComponent();
            if (selectedNode != null && selectedNode.getUserObject() instanceof RajzElem kivalasztott) {
                kivId = String.valueOf(kivalasztott.getId());
                if (!letezoRajzElemId(Funkciok.SzovegSzamma(kivId))) {
                    kivId = "0";
                    Tabla.fa.tree.clearSelection();
                    if (!isFalNezetMod()) {
                        int helyMappa = HelyisegMappa.celMappaId(this);
                        if (helyMappa > 0) {
                            kivId = String.valueOf(helyMappa);
                        }
                    }
                    return new String[] {kivId, biztositsRajzSzin(szin)};
                }
                String helyiSzin = kivalasztott.SzinN == null ? "" : kivalasztott.SzinN.trim();
                if (!helyiSzin.isEmpty()) {
                    szin = helyiSzin;
                } else {
                    int kivElemId = Funkciok.SzovegSzamma(kivId);
                    if (kivElemId > 0) {
                        String dbSzin = FoAblak.mysql.Leker("rajzelem", "szin", "WHERE id='" + kivElemId + "'");
                        if (dbSzin != null && !dbSzin.isBlank()) {
                            szin = dbSzin.trim();
                        }
                    }
                }
            }
        }
        // Falnézeten ne írjuk az alaprajzi helyiség-mappa id-t (árva szülő → üres újratöltés).
        if (!isFalNezetMod()) {
            int helyMappa = HelyisegMappa.celMappaId(this);
            if (helyMappa > 0) {
                kivId = String.valueOf(helyMappa);
            }
        } else if (!letezoRajzElemId(Funkciok.SzovegSzamma(kivId))) {
            kivId = "0";
        }
        return new String[] {kivId, biztositsRajzSzin(szin)};
    }

    private String lekerEszkozIkonAdat(String eszkozNev) {
        if (eszkozNev == null || eszkozNev.isBlank()) {
            return "";
        }
        String trimmedNev = eszkozNev.trim();
        String cachedIkon = eszkozIkonAdatCache.get(trimmedNev);
        if (cachedIkon != null) {
            return cachedIkon;
        }
        String ikonAdat = FoAblak.mysql.Leker("eszkozok", "ikon", "WHERE nev='" + trimmedNev + "'");
        if (ikonAdat == null) {
            ikonAdat = "";
        } else {
            ikonAdat = ikonAdat.trim();
        }
        eszkozIkonAdatCache.put(trimmedNev, ikonAdat);
        return ikonAdat;
    }

    private double alaprajzFalMerolegesOffsetPx(int falElemId, int screenX, int screenY) {
        RajzElem fal = keresRajzElemId(falElemId);
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (fal == null || rajz == null) {
            return alaprajzGyorsPozMerolegesOffsetPx;
        }
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        double sx1 = fal.EgyenesX1 * oszto;
        double sy1 = fal.EgyenesY1 * oszto;
        double sx2 = fal.EgyenesX2 * oszto;
        double sy2 = fal.EgyenesY2 * oszto;
        double dx = sx2 - sx1;
        double dy = sy2 - sy1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return alaprajzGyorsPozMerolegesOffsetPx;
        }
        double t = ((screenX - sx1) * dx + (screenY - sy1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        double px = sx1 + t * dx;
        double py = sy1 + t * dy;
        double[] n = PlanWallRules.wallNormal(sx1, sy1, sx2, sy2);
        return (screenX - px) * n[0] + (screenY - py) * n[1];
    }

    private double[] alaprajzFalraVetitesPont(int screenX, int screenY) {
        RajzElem fal = keresRajzElemId(alaprajzGyorsPozFalElemId);
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (fal == null || rajz == null) {
            return new double[] {screenX, screenY};
        }
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        double sx1 = fal.EgyenesX1 * oszto;
        double sy1 = fal.EgyenesY1 * oszto;
        double sx2 = fal.EgyenesX2 * oszto;
        double sy2 = fal.EgyenesY2 * oszto;
        double dx = sx2 - sx1;
        double dy = sy2 - sy1;
        double len2 = dx * dx + dy * dy;
        if (len2 < 1e-6) {
            return new double[] {sx1, sy1};
        }
        double t = ((screenX - sx1) * dx + (screenY - sy1) * dy) / len2;
        t = Math.max(0.0, Math.min(1.0, t));
        return new double[] {sx1 + t * dx, sy1 + t * dy};
    }

    private void frissitAlaprajziGyorsPozEloNezet() {
        if (!isAlaprajzMod() || alaprajzGyorsPozFalNezetElemId <= 0 || !(TervRajzLabel instanceof TervRajz rajz)) {
            return;
        }
        FalSzinkronJelolo jel = keresFalSzinkronJeloloBarmilyenId(alaprajzGyorsPozFalNezetElemId);
        RajzElem fal = keresRajzElemId(alaprajzGyorsPozFalElemId);
        if (jel == null || fal == null) {
            return;
        }
        double oszto = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        double sx1 = fal.EgyenesX1 * oszto;
        double sy1 = fal.EgyenesY1 * oszto;
        double sx2 = fal.EgyenesX2 * oszto;
        double sy2 = fal.EgyenesY2 * oszto;
        double[] n = PlanWallRules.wallNormal(sx1, sy1, sx2, sy2);
        int ujX = (int) Math.round(alaprajzGyorsPozFalAlapPontX + n[0] * alaprajzGyorsPozMerolegesOffsetPx);
        int ujY = (int) Math.round(alaprajzGyorsPozFalAlapPontY + n[1] * alaprajzGyorsPozMerolegesOffsetPx);
        int ujMeret = Math.max(8, alaprajzGyorsPozJeloloMeretPx);
        String oldal = alaprajzGyorsPozMerolegesOffsetPx < 0.0 ? FalMeretSzamitas.OLDAL_JOBB : FalMeretSzamitas.OLDAL_BAL;
        FalSzinkronJelolo uj = new FalSzinkronJelolo(
                jel.falElemId, jel.falNezetElemId, ujX, ujY, jel.cimke, jel.meretFelirat,
                oldal, jel.pozicioPeremCm, jel.magassagPadloCm, jel.falNezetTipus, jel.iconRef,
                alaprajzGyorsPozMerolegesOffsetPx, ujMeret);
        uj.megjelenit = jel.megjelenit;
        for (int i = 0; i < rajz.falSzinkronJelolok.size(); i++) {
            FalSzinkronJelolo akt = rajz.falSzinkronJelolok.get(i);
            if (akt != null && akt.falNezetElemId == alaprajzGyorsPozFalNezetElemId) {
                rajz.falSzinkronJelolok.set(i, uj);
                break;
            }
        }
        TervRajzLabel.repaint();
    }

    private void mentesAlaprajziGyorsPozicionalas() {
        if (!isAlaprajzMod() || alaprajzGyorsPozFalNezetElemId == 0) {
            return;
        }
        if (alaprajzGyorsPozFalNezetElemId < 0) {
            alaprajzGyorsPozMentesVarValosId = true;
            frissitAllapotUzenet("Pozíció rögzítve, mentés folyamatban...");
            return;
        }
        final int valosId = alaprajzGyorsPozFalNezetElemId;
        final String oldal = alaprajzGyorsPozMerolegesOffsetPx < 0.0
                ? FalMeretSzamitas.OLDAL_JOBB : FalMeretSzamitas.OLDAL_BAL;
        final double offset = alaprajzGyorsPozMerolegesOffsetPx;
        final int meret = alaprajzGyorsPozJeloloMeretPx;
        // A jelölő helyét és méretét már in-memory beállította a frissitAlaprajziGyorsPozEloNezet;
        // a DB-mentés és a jelölőlista újratöltése a háttérben fusson, ne blokkolja az EDT-t.
        FAL_NEZET_PERSIST_EXECUTOR.execute(() -> {
            try {
                FoAblak.mysql.updateRajzElemKapcsolatAlaprajzJelolo(valosId, oldal, offset, meret);
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Alaprajzi pozíció mentése sikertelen", ex);
            }
        });
        TervRajzLabel.repaint();
    }

    /**
     * Ideiglenes (perzisztálás előtti) negatív azonosító — szándékosan a -1000 alatti
     * tartományban, hogy ne ütközzön a "Ház elemek" (-1) és "Projekt rajz" (-2) virtuális
     * mappák ID-jával, amiket a fa-építéskor használunk.
     */
    private int kovetkezoIdeiglenesFalNezetElemId() {
        return -1000 - Math.max(1, ideiglenesFalNezetElemId.incrementAndGet());
    }

    private int kovetkezoIdeiglenesAlaprajzElemId() {
        return -2000 - Math.max(1, ideiglenesAlaprajzElemId.incrementAndGet());
    }

    /** Alaprajz ikon: azonnali megjelenítés, DB + sorolás háttérben. */
    private void lerakAlaprajzIkonAszinkron(int ujX1, int ujY1, int szelesseg, int hosszusag,
            String ikonAdat, String szin, String mappaId) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        rajz.folyamatos = 0;
        int ideiglenesId = kovetkezoIdeiglenesAlaprajzElemId();
        RajzElem elem = new RajzElem(ideiglenesId, EszkozNev, 4, ujX1, szelesseg, ujY1, hosszusag,
                DolgozoSzin, DolgozoSzinN, 0.0, rajz, FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(mappaId)),
                ikonAdat, true);
        TervRajzLabel.repaint();
        kep.setVisible(false);
        frissitHelyiFaKonnyitve();
        final String mappaEff = effektivMappaId(mappaId);
        RAJZ_DB_EXECUTOR.execute(() -> {
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "4", EszkozNev, ikonAdat,
                    String.valueOf(ujX1), String.valueOf(ujY1), String.valueOf(szelesseg), String.valueOf(hosszusag),
                    mappaEff, 0.0, szin);
            if (id > 0) {
                elem.id = id;
                SoroltCsoportService.syncAfterIkonValtozas(Tervezo.this, null);
            }
            final int veglegesId = id;
            SwingUtilities.invokeLater(() -> {
                if (veglegesId <= 0) {
                    rajz.Elemek.remove(elem);
                    frissitAllapotUzenet("Az ikon mentése sikertelen volt.");
                } else {
                    jelolAlaprajzSoroltMegjelenitesModosult();
                    frissitSoroltCsoportMegjelenites();
                }
                frissitHelyiFaKonnyitve();
                TervRajzLabel.repaint();
            });
        });
    }

    private void mentFalNezetIkonAszinkron(RajzElem elem, String szin, String mappaId,
            FalIkonElhelyezes elhelyezes, boolean inditAlaprajzGyorsPoz) {
        if (elem == null || !isFalNezetMod() || falNezetKontext == null) {
            return;
        }
        final int logX1 = elem.EgyenesX1;
        final int logY1 = elem.EgyenesY1;
        final int logW = elem.EgyenesX2;
        final int logH = elem.EgyenesY2;
        final String ikonAdat = elem.Tipus_nev != null ? elem.Tipus_nev : "";
        final String nev = elem.nev != null ? elem.nev : "";
        final double belm = elem.Belm != null ? elem.Belm : 0.0;
        final int falNezetRajzId = Funkciok.SzovegSzamma(RajzId);
        final FalNezetKontext ctx = falNezetKontext;
        final int ideiglenesId = elem.getId();
        FAL_NEZET_PERSIST_EXECUTOR.execute(() -> {
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "4", nev, ikonAdat,
                    String.valueOf(logX1), String.valueOf(logY1), String.valueOf(logW), String.valueOf(logH),
                    mappaId, belm, szin);
            if (id <= 0) {
                SwingUtilities.invokeLater(() -> {
                    ((TervRajz) TervRajzLabel).Elemek.remove(elem);
                    frissitAllapotUzenet("A falnézet elem mentése sikertelen volt.");
                    TervRajzLabel.repaint();
                });
                return;
            }
            elem.id = id;
            RajzElemKapcsolatService.syncFromFalNezetElementSnapshot(
                    FoAblak.mysql, ctx, falNezetRajzId, id, 4, nev, logX1, logW, logY1, logH, belm);
            SoroltCsoportService.syncAfterIkonValtozas(Tervezo.this, null);
            final int veglegesId = id;
            SwingUtilities.invokeLater(() -> {
                if (elem.getId() != veglegesId) {
                    elem.id = veglegesId;
                }
                atalakitAlaprajziGyorsPozValosId(ideiglenesId, veglegesId);
                if (elhelyezes != null) {
                    alkalmazFalNezetSoroltSzomszedMeret(elhelyezes, veglegesId);
                }
                elemPozicioAdatbazisbaAszinkron(elem);
                Tervezo alap = findNyitottTervezoRajzId(ctx.alaprajzRajzId());
                if (alap != null) {
                    alap.jelolAlaprajzSoroltMegjelenitesModosult();
                    alap.frissitSoroltCsoportMegjelenites();
                }
                utemezKapcsoltAlaprajzJeloloFrissitest();
                utemezKapcsoltAlaprajzFaFrissitest();
                if (inditAlaprajzGyorsPoz && ideiglenesId >= 0) {
                    inditAlaprajziGyorsPozicionalasFalNezetLerakasUtan(id);
                }
                frissitHelyiFaKonnyitve();
                TervRajzLabel.repaint();
                // Varázsló: csak megjegyezzük — a folytatás az alaprajzi pozíció kattintása után.
                if (helyisegVarazsloLepes == HelyisegVarazslo.LEPES_KD
                        || helyisegVarazsloLepes == HelyisegVarazslo.LEPES_SZEKRENY) {
                    HelyisegVarazslo.megjegyezLerakottFalNezetElemet(Tervezo.this, elem);
                }
            });
        });
    }

    private boolean meretetTarolVegpontHelyett(RajzElem elem) {
        return elem != null && (elem.Tipus == 4 || elem.Tipus == 5 || elem.Tipus == 6);
    }

    private boolean referenciaMeresModAktiv() {
        // Egyenes / nyomvonal (5,8,12,13): jobb klikk nem segédmérés.
        return switch (allapot) {
            case 3, 4, 6, 7, 9, 14, 15, 16, 17, 19, 20, 40, 41, 42, 43, 44, 45, 46, 90, 91, 92, 93, 94 -> true;
            default -> false;
        };
    }

    /** Táp / egyenes nyomvonal rajzolás: jobb klikk lezárás, ne referencia-mérés. */
    private boolean nyomvonalRajzolasJobbKlikkLezaras() {
        if (helyisegVarazsloLepes == HelyisegVarazslo.LEPES_TAP) {
            return true;
        }
        return allapot == 5 || allapot == 8 || allapot == 12 || allapot == 13;
    }

    public void torolReferenciaMeres() {
        if (szovegAzonnaliPozicionalasAktiv && hatterMozgatElem != null) {
            int szovegId = hatterMozgatElem.getId();
            hatterElemPozicioAdatbazisba(hatterMozgatElem);
            hatterMozgatElem = null;
            szovegAzonnaliPozicionalasAktiv = false;
            if (Tabla != null && Tabla.fa != null) {
                Tabla.fa.ListaFrissit();
                Tabla.fa.selectNodeById(String.valueOf(szovegId));
            }
        }
        referenciaMeresAktiv = false;
        if (TervRajzLabel instanceof TervRajz rajz) {
            rajz.referenciaMeresAktiv = false;
            rajz.referenciaMeresFelirat = "";
            TervRajzLabel.repaint();
        }
    }

    private int[] referenciaMeresAktualisPont(MouseEvent evt) {
        if (allapot == 8 || allapot == 13 || allapot == 20) {
            return new int[] {x2, y2};
        }
        if (allapot == 7 && TervRajzLabel instanceof TervRajz rajz) {
            int sw = Math.max(1, (int) Math.round(rajz.szelesseg * rajz.Oszto));
            int sh = Math.max(1, (int) Math.round(rajz.hosszusag * rajz.Oszto));
            return new int[] {rajz.X1 + sw / 2, rajz.Y1 + sh / 2};
        }
        return new int[] {evt.getX(), evt.getY()};
    }

    private void frissitReferenciaMeres(MouseEvent evt) {
        if (!referenciaMeresAktiv || !referenciaMeresModAktiv() || !(TervRajzLabel instanceof TervRajz rajz)) {
            return;
        }
        int[] p = referenciaMeresAktualisPont(evt);
        rajz.referenciaMeresAktiv = true;
        rajz.referenciaMeresX1 = referenciaMeresX;
        rajz.referenciaMeresY1 = referenciaMeresY;
        rajz.referenciaMeresX2 = p[0];
        rajz.referenciaMeresY2 = p[1];
        double tavCm = isFalNezetMod()
                ? falNezetVonalHosszCmKep(referenciaMeresX, referenciaMeresY, p[0], p[1])
                : HosszSzamolo(referenciaMeresX, p[0], referenciaMeresY, p[1]) * marany;
        rajz.referenciaMeresFelirat = Math.round(tavCm) + " cm";
    }

    private int[] shiftOrtogonalisVegpont(MouseEvent evt, int kezdoX, int kezdoY) {
        int vegX = evt.getX();
        int vegY = evt.getY();
        if (!evt.isShiftDown()) {
            return new int[] {vegX, vegY};
        }
        int dx = vegX - kezdoX;
        int dy = vegY - kezdoY;
        if (Math.abs(dx) >= Math.abs(dy)) {
            vegY = kezdoY;
        } else {
            vegX = kezdoX;
        }
        return new int[] {vegX, vegY};
    }

    private int alapertelmezettFalNezetIkonMeret() {
        int alap = 25;
        if (falNezetKontext != null && falNezetKontext.marany() > 0.0) {
            int sorolashozMax = (int) Math.floor(FAL_IKON_SOROLAS_TAV_CM / falNezetKontext.marany() - 2.0);
            return Math.max(1, Math.min(alap, sorolashozMax));
        }
        return alap;
    }

    private void mentIkonMeretBeallitas(int meret) {
        if (FoAblak == null || FoAblak.mysql == null || RajzId == null || RajzId.isEmpty()) {
            return;
        }
        int m = Math.max(5, meret);
        final String rajzIdLocal = RajzId;
        final int mLocal = m;
        RAJZ_DB_EXECUTOR.execute(() -> {
            try {
                FoAblak.mysql.AdatAtir("rajzok", "ikon_meret", String.valueOf(mLocal), "WHERE id='" + rajzIdLocal + "'");
            } catch (Exception ex) {
                logger.warning("Ikon méret mentése sikertelen: " + ex.getMessage());
            }
        });
    }

    private boolean falNezetIkonMagassagFixalt() {
        return EszkozTarAblak != null && EszkozTarAblak.isFalIkonMagassagFixalt();
    }

    /** Falnézet ikon: padló magasság cm a „Magasság” (Bm) mezőből. */
    private double falNezetIkonPadloCmFromUi() {
        if (EszkozTarAblak == null) {
            return 0.0;
        }
        return EszkozTarAblak.getFalIkonPadloCm();
    }

    /**
     * Falnézet ikon: logikai bal alsó sarok. Rögzített magasságnál Y = Bm; szabadnál kurzor Y is.
     */
    private int[] falNezetIkonLogTopLeftFromScreen(TervRajz rajz, int screenX, int screenY,
            int wLog, int hLog, boolean magassagFixalt, double padloCm) {
        if (falNezetKontext == null) {
            return new int[] {0, 0};
        }
        rajz.frissitFalNezetLayout();
        double marany = Math.max(0.001, falNezetKontext.marany());
        int w = Math.max(1, wLog);
        int h = Math.max(1, hLog);
        double cxLog = FalNezetKoordinata.screenToLogX(screenX, rajz.falBelsőBal, rajz.Oszto);
        int vlw = rajz.falVaszonLogW > 0 ? rajz.falVaszonLogW
                : FalNezetKoordinata.vaszonLogSzelessegPx(falNezetKontext.falHosszCm(), marany);
        vlw = Math.max(1, vlw);
        double minCx = w / 2.0;
        double maxCx = Math.max(minCx, vlw - w / 2.0);
        cxLog = Math.max(minCx, Math.min(maxCx, cxLog));
        double cyPadloLog;
        if (magassagFixalt) {
            cyPadloLog = Math.max(0.0, padloCm) / marany;
        } else {
            cyPadloLog = FalNezetKoordinata.screenBottomToLogYPadlo(
                    screenY, rajz.falBelsőPadloY, rajz.Oszto);
            int vlh = rajz.falVaszonLogH > 0 ? rajz.falVaszonLogH
                    : FalNezetKoordinata.vaszonLogMagassagPx(falNezetKontext.falMagassagCm(), marany);
            vlh = Math.max(1, vlh);
            double minCy = h / 2.0;
            double maxCy = Math.max(minCy, vlh - h / 2.0);
            cyPadloLog = Math.max(minCy, Math.min(maxCy, cyPadloLog));
        }
        return FalMeretSzamitas.logTopLeftFromCenter(cxLog, cyPadloLog, w, h);
    }

    private void alkalmazFalNezetIkonLogTopLeft(RajzElem e, int[] tl, int wLog, int hLog) {
        e.EgyenesX1 = tl[0];
        e.EgyenesY1 = tl[1];
        e.EgyenesX2 = Math.max(1, wLog);
        e.EgyenesY2 = Math.max(1, hLog);
    }

    private static final class FalIkonElhelyezes {
        final int x;
        final int y;
        final int w;
        final int h;
        final boolean sorolt;
        final boolean vizszintes;
        final int anchorElemId;

        FalIkonElhelyezes(int x, int y, int w, int h, boolean sorolt, boolean vizszintes, int anchorElemId) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.sorolt = sorolt;
            this.vizszintes = vizszintes;
            this.anchorElemId = anchorElemId;
        }
    }

    private int falNezetIkonAlapW(TervRajz rajz) {
        if (!falNezetIkonSorolasEloAktiv) {
            falNezetIkonSzabadWLog = Math.max(1, (int) Math.round(rajz.szelesseg));
        }
        return falNezetIkonSzabadWLog > 0 ? falNezetIkonSzabadWLog : Math.max(1, (int) Math.round(rajz.szelesseg));
    }

    private int falNezetIkonAlapH(TervRajz rajz) {
        if (!falNezetIkonSorolasEloAktiv) {
            falNezetIkonSzabadHLog = Math.max(1, (int) Math.round(rajz.hosszusag));
        }
        return falNezetIkonSzabadHLog > 0 ? falNezetIkonSzabadHLog : Math.max(1, (int) Math.round(rajz.hosszusag));
    }

    private void alkalmazFalNezetIkonEloMeret(TervRajz rajz, FalIkonElhelyezes elhelyezes) {
        if (elhelyezes.sorolt) {
            falNezetIkonSorolasEloAktiv = true;
            rajz.szelesseg = elhelyezes.w;
            rajz.hosszusag = elhelyezes.h;
        } else if (falNezetIkonSorolasEloAktiv) {
            rajz.szelesseg = Math.max(1, falNezetIkonSzabadWLog);
            rajz.hosszusag = Math.max(1, falNezetIkonSzabadHLog);
            falNezetIkonSorolasEloAktiv = false;
        }
    }

    private void visszaallitFalNezetIkonSzabadMeret(TervRajz rajz) {
        if (rajz != null && falNezetIkonSorolasEloAktiv) {
            rajz.szelesseg = Math.max(1, falNezetIkonSzabadWLog);
            rajz.hosszusag = Math.max(1, falNezetIkonSzabadHLog);
        }
        falNezetIkonSorolasEloAktiv = false;
        visszaallitFalNezetSorolasEloSzomszed();
    }

    private void alkalmazFalNezetIkonCenter(RajzElem e, double cxLog, double cyPadloLog, int wLog, int hLog) {
        int[] tl = FalMeretSzamitas.logTopLeftFromCenter(cxLog, cyPadloLog, Math.max(1, wLog), Math.max(1, hLog));
        alkalmazFalNezetIkonLogTopLeft(e, tl, wLog, hLog);
    }

    private void visszaallitFalNezetSorolasEloSzomszed() {
        if (falNezetSorolasEloSzomszedId <= 0) {
            return;
        }
        RajzElem szomszed = keresRajzElemId(falNezetSorolasEloSzomszedId);
        if (szomszed != null) {
            szomszed.EgyenesX1 = falNezetSorolasEloSzomszedX1;
            szomszed.EgyenesX2 = falNezetSorolasEloSzomszedX2;
            szomszed.EgyenesY1 = falNezetSorolasEloSzomszedY1;
            szomszed.EgyenesY2 = falNezetSorolasEloSzomszedY2;
        }
        falNezetSorolasEloSzomszedId = -1;
    }

    private void alkalmazFalNezetSorolasEloSzomszed(FalIkonElhelyezes elhelyezes) {
        if (elhelyezes == null || !elhelyezes.sorolt || elhelyezes.anchorElemId <= 0) {
            visszaallitFalNezetSorolasEloSzomszed();
            return;
        }
        if (falNezetSorolasEloSzomszedId > 0 && falNezetSorolasEloSzomszedId != elhelyezes.anchorElemId) {
            visszaallitFalNezetSorolasEloSzomszed();
        }
        RajzElem szomszed = keresRajzElemId(elhelyezes.anchorElemId);
        if (szomszed == null || szomszed.Tipus != 4) {
            visszaallitFalNezetSorolasEloSzomszed();
            return;
        }
        if (falNezetSorolasEloSzomszedId <= 0) {
            falNezetSorolasEloSzomszedId = szomszed.getId();
            falNezetSorolasEloSzomszedX1 = szomszed.EgyenesX1;
            falNezetSorolasEloSzomszedX2 = szomszed.EgyenesX2;
            falNezetSorolasEloSzomszedY1 = szomszed.EgyenesY1;
            falNezetSorolasEloSzomszedY2 = szomszed.EgyenesY2;
        }
        double cx = falNezetSorolasEloSzomszedX1 + Math.max(1, falNezetSorolasEloSzomszedX2) / 2.0;
        double cy = falNezetSorolasEloSzomszedY1 + Math.max(1, falNezetSorolasEloSzomszedY2) / 2.0;
        alkalmazFalNezetIkonCenter(szomszed, cx, cy, Math.max(1, elhelyezes.w), Math.max(1, elhelyezes.h));
    }

    private void alkalmazFalNezetSoroltSzomszedMeret(FalIkonElhelyezes elhelyezes, int ujElemId) {
        if (elhelyezes == null || !elhelyezes.sorolt || elhelyezes.anchorElemId <= 0
                || elhelyezes.anchorElemId == ujElemId) {
            return;
        }
        RajzElem szomszed = keresRajzElemId(elhelyezes.anchorElemId);
        if (szomszed == null || szomszed.Tipus != 4) {
            return;
        }
        int ujW = Math.max(1, elhelyezes.w);
        int ujH = Math.max(1, elhelyezes.h);
        double cx = szomszed.EgyenesX1 + Math.max(1, szomszed.EgyenesX2) / 2.0;
        double cy = szomszed.EgyenesY1 + Math.max(1, szomszed.EgyenesY2) / 2.0;
        alkalmazFalNezetIkonCenter(szomszed, cx, cy, ujW, ujH);
        elemPozicioAdatbazisbaAszinkron(szomszed);
        ertesitFalNezetSzinkron(szomszed.getId(), szomszed);
        falNezetSorolasEloSzomszedId = -1;
    }

    private FalIkonElhelyezes falNezetIkonElhelyezesFromScreen(TervRajz rajz, int screenX, int screenY,
            int wLog, int hLog, boolean magassagFixalt, double padloCm) {
        int[] szabadTl = falNezetIkonLogTopLeftFromScreen(
                rajz, screenX, screenY, wLog, hLog, magassagFixalt, padloCm);
        FalIkonElhelyezes elhelyezes;
        if (!isFalNezetMod() || falNezetKontext == null) {
            elhelyezes = new FalIkonElhelyezes(szabadTl[0], szabadTl[1], wLog, hLog, false, true, 0);
            alkalmazFalNezetSorolasEloSzomszed(elhelyezes);
            falNezetUtolsoIkonElhelyezes = elhelyezes;
            return elhelyezes;
        }
        FalIkonElhelyezes sorolt = falNezetIkonSorolasElo(rajz,
                szabadTl[0] + wLog / 2.0, szabadTl[1] + hLog / 2.0, wLog, hLog);
        elhelyezes = sorolt != null ? sorolt : new FalIkonElhelyezes(szabadTl[0], szabadTl[1], wLog, hLog, false, true, 0);
        alkalmazFalNezetSorolasEloSzomszed(elhelyezes);
        falNezetUtolsoIkonElhelyezes = elhelyezes;
        return elhelyezes;
    }

    private FalIkonElhelyezes falNezetIkonSorolasElo(TervRajz rajz, double cxLog, double cyPadloLog,
            int wLog, int hLog) {
        if (rajz == null || falNezetKontext == null || falNezetKontext.marany() <= 0.0) {
            return null;
        }
        rajz.frissitFalNezetLayout();
        int cxScreen = FalNezetKoordinata.logXToScreen(cxLog, rajz.falBelsőBal, rajz.Oszto);
        int cyScreen = FalNezetKoordinata.logYPadloToScreen(cyPadloLog, rajz.falBelsőPadloY, rajz.Oszto);
        RajzElem legkozelebbi = null;
        double best = Double.MAX_VALUE;
        for (RajzElem e : rajz.Elemek) {
            if (e == null || !e.Megjelenit || e.getId() <= 0 || e.Tipus != 4) {
                continue;
            }
            int[] fk = rajz.falElemKepKord(e);
            Rectangle kozelDoboz = new Rectangle(
                    fk[0] - (int) FAL_IKON_SOROLAS_KUSZOB_PX,
                    fk[1] - (int) FAL_IKON_SOROLAS_KUSZOB_PX,
                    fk[2] + (int) FAL_IKON_SOROLAS_KUSZOB_PX * 2,
                    fk[3] + (int) FAL_IKON_SOROLAS_KUSZOB_PX * 2);
            if (!kozelDoboz.contains(cxScreen, cyScreen)) {
                continue;
            }
            double ex = fk[0] + fk[2] / 2.0;
            double ey = fk[1] + fk[3] / 2.0;
            double d = Math.hypot(cxScreen - ex, cyScreen - ey);
            if (d < best) {
                best = d;
                legkozelebbi = e;
            }
        }
        if (legkozelebbi == null) {
            return null;
        }
        int[] anchorKep = rajz.falElemKepKord(legkozelebbi);
        double anchorCxLog = legkozelebbi.EgyenesX1 + Math.max(1, legkozelebbi.EgyenesX2) / 2.0;
        double anchorCyLog = legkozelebbi.EgyenesY1 + Math.max(1, legkozelebbi.EgyenesY2) / 2.0;
        double anchorScreenX = anchorKep[0] + anchorKep[2] / 2.0;
        double anchorScreenY = anchorKep[1] + anchorKep[3] / 2.0;
        double dx = cxScreen - anchorScreenX;
        double dy = cyScreen - anchorScreenY;
        boolean vizszintes = Math.abs(dx) >= Math.abs(dy);
        double irany = (vizszintes ? dx : -dy) >= 0.0 ? 1.0 : -1.0;
        if (Math.abs(vizszintes ? dx : dy) < 0.001) {
            irany = 1.0;
        }
        double tengelyTavLog = FAL_IKON_SOROLAS_TAV_CM / Math.max(0.001, falNezetKontext.marany());
        int tengelyMaxMeret = Math.max(2, (int) Math.floor(tengelyTavLog - 2.0 / Math.max(0.01, rajz.Oszto)));
        double aranySkala = Math.min(1.0, tengelyMaxMeret / (double) Math.max(1, vizszintes ? wLog : hLog));
        int ujW = Math.max(1, (int) Math.round(wLog * aranySkala));
        int ujH = Math.max(1, (int) Math.round(hLog * aranySkala));
        double ujCx = anchorCxLog;
        double ujCy = anchorCyLog;
        if (vizszintes) {
            ujCx = anchorCxLog + irany * tengelyTavLog;
            ujCy = anchorCyLog;
        } else {
            ujCx = anchorCxLog;
            ujCy = anchorCyLog + irany * tengelyTavLog;
        }
        int vlw = rajz.falVaszonLogW > 0 ? rajz.falVaszonLogW
                : FalNezetKoordinata.vaszonLogSzelessegPx(falNezetKontext.falHosszCm(), falNezetKontext.marany());
        int vlh = rajz.falVaszonLogH > 0 ? rajz.falVaszonLogH
                : FalNezetKoordinata.vaszonLogMagassagPx(falNezetKontext.falMagassagCm(), falNezetKontext.marany());
        ujCx = Math.max(ujW / 2.0, Math.min(Math.max(ujW / 2.0, vlw - ujW / 2.0), ujCx));
        ujCy = Math.max(ujH / 2.0, Math.min(Math.max(ujH / 2.0, vlh - ujH / 2.0), ujCy));
        int[] tl = FalMeretSzamitas.logTopLeftFromCenter(ujCx, ujCy, ujW, ujH);
        return new FalIkonElhelyezes(tl[0], tl[1], ujW, ujH, true, vizszintes, legkozelebbi.getId());
    }

    private List<RajzElem> kijeloltFalNezetIkonok() {
        List<RajzElem> lista = new ArrayList<>();
        if (!isFalNezetMod() || !(TervRajzLabel instanceof TervRajz rajz)) {
            return lista;
        }
        for (RajzElem e : rajz.Elemek) {
            if (e != null && e.Kivalasztott == 1 && e.getId() > 0 && e.Tipus == 4) {
                lista.add(e);
            }
        }
        return lista;
    }

    private boolean vanKijeloltFalNezetIkon() {
        return !kijeloltFalNezetIkonok().isEmpty();
    }

    public void alkalmazFalIkonMagassagKijeloltekre(double padloCm) {
        if (!isFalNezetMod() || falNezetKontext == null) {
            frissitAllapotUzenet("Magasság módosítás: csak falnézetben használható.");
            return;
        }
        List<RajzElem> ikonok = kijeloltFalNezetIkonok();
        if (ikonok.isEmpty()) {
            frissitAllapotUzenet("Magasság módosítás: jelölj ki legalább egy falnézet ikont.");
            return;
        }
        double cyPadloLog = Math.max(0.0, padloCm) / Math.max(0.001, falNezetKontext.marany());
        for (RajzElem e : ikonok) {
            int w = Math.max(1, e.EgyenesX2);
            int h = Math.max(1, e.EgyenesY2);
            double cx = e.EgyenesX1 + w / 2.0;
            alkalmazFalNezetIkonCenter(e, cx, cyPadloLog, w, h);
            elemPozicioAdatbazisba(e);
            ertesitFalNezetSzinkron(e.getId(), e);
        }
        frissitHelyiFaKonnyitve();
        TervRajzLabel.repaint();
        frissitAllapotUzenet(ikonok.size() + " ikon magassága módosítva: " + Math.round(padloCm) + " cm");
    }

    private void sorolFalNezetIkonHaKozeli(RajzElem elem, int excludeFalNezetElemId) {
        if (!isFalNezetMod() || falNezetKontext == null || elem == null || elem.Tipus != 4 || FoAblak == null) {
            return;
        }
        double marany = Math.max(0.001, falNezetKontext.marany());
        int w = Math.max(1, elem.EgyenesX2);
        int h = Math.max(1, elem.EgyenesY2);
        double currentAlongCm = (elem.EgyenesX1 + w / 2.0) * marany;
        double kuszobCm = alaprajziSorolasKuszobCm();
        Double kozel = null;
        RajzElem kozelElem = null;
        double best = Double.MAX_VALUE;
        TervRajz rajz = (TervRajz) TervRajzLabel;
        for (RajzElem e : rajz.Elemek) {
            if (e == null || e.getId() <= 0 || e.getId() == excludeFalNezetElemId || e.Tipus != 4 || !e.Megjelenit) {
                continue;
            }
            double cm = (e.EgyenesX1 + Math.max(1, e.EgyenesX2) / 2.0) * marany;
            double d = Math.abs(currentAlongCm - cm);
            if (d <= kuszobCm && d < best) {
                best = d;
                kozel = cm;
                kozelElem = e;
            }
        }
        List<Double> foglaltCm = betoltFalIkonSorolasPoziciok(excludeFalNezetElemId);
        for (double cm : foglaltCm) {
            double d = Math.abs(currentAlongCm - cm);
            if (d <= kuszobCm && d < best) {
                best = d;
                kozel = cm;
            }
        }
        if (kozel == null) {
            return;
        }
        double irany = currentAlongCm >= kozel ? 1.0 : -1.0;
        if (Math.abs(currentAlongCm - kozel) < 0.001) {
            irany = 1.0;
        }
        double target = kovetkezoSoroltPozicio(kozel, irany, foglaltCm, kuszobCm);
        double cxLog = target / marany;
        double cyPadloLog = elem.EgyenesY1 + h / 2.0;
        int tengelyMaxMeret = Math.max(2, (int) Math.floor(FAL_IKON_SOROLAS_TAV_CM / marany - 2.0));
        double aranySkala = Math.min(1.0, tengelyMaxMeret / (double) Math.max(1, w));
        int ujW = Math.max(1, (int) Math.round(w * aranySkala));
        int ujH = Math.max(1, (int) Math.round(h * aranySkala));
        alkalmazFalNezetIkonCenter(elem, cxLog, cyPadloLog, ujW, ujH);
        if (kozelElem != null && (kozelElem.EgyenesX2 != ujW || kozelElem.EgyenesY2 != ujH)) {
            double anchorCx = kozelElem.EgyenesX1 + Math.max(1, kozelElem.EgyenesX2) / 2.0;
            double anchorCy = kozelElem.EgyenesY1 + Math.max(1, kozelElem.EgyenesY2) / 2.0;
            alkalmazFalNezetIkonCenter(kozelElem, anchorCx, anchorCy, ujW, ujH);
            elemPozicioAdatbazisba(kozelElem);
            ertesitFalNezetSzinkron(kozelElem.getId(), kozelElem);
        }
    }

    private List<Double> betoltFalIkonSorolasPoziciok(int excludeFalNezetElemId) {
        List<Double> lista = new ArrayList<>();
        if (FoAblak == null || FoAblak.mysql == null || falNezetKontext == null) {
            return lista;
        }
        FoAblak.mysql.ensureRajzElemKapcsolatSchema();
        String where = "WHERE alaprajz_id='" + falNezetKontext.alaprajzRajzId()
                + "' AND fal_elem_id='" + falNezetKontext.falElemId()
                + "' AND elem_tipus='4'";
        if (excludeFalNezetElemId > 0) {
            where += " AND fal_nezet_elem_id<>'" + excludeFalNezetElemId + "'";
        }
        List<Map<String, Object>> sorok = FoAblak.mysql.lekerAdatok(
                "rajz_elem_kapcsolat", List.of("pozicio_along_fal_cm"), where);
        if (sorok == null) {
            return lista;
        }
        for (Map<String, Object> sor : sorok) {
            Object v = sor.get("pozicio_along_fal_cm");
            double cm = v instanceof Number ? ((Number) v).doubleValue() : Funkciok.SzovegDoublera(String.valueOf(v));
            if (cm > 0.0) {
                lista.add(cm);
            }
        }
        return lista;
    }

    private double alaprajziSorolasKuszobCm() {
        if (falNezetKontext == null || falNezetKontext.falHosszCm() <= 0.0) {
            return FAL_IKON_SOROLAS_TAV_CM;
        }
        double o = falNezetKontext.alaprajzOszto() > 0.0 ? falNezetKontext.alaprajzOszto() : 1.0;
        double dx = (falNezetKontext.falWallLogX2() - falNezetKontext.falWallLogX1()) * o;
        double dy = (falNezetKontext.falWallLogY2() - falNezetKontext.falWallLogY1()) * o;
        double falPx = Math.hypot(dx, dy);
        if (falPx <= 0.001) {
            return FAL_IKON_SOROLAS_TAV_CM;
        }
        return Math.max(0.1, FAL_IKON_SOROLAS_KUSZOB_PX * falNezetKontext.falHosszCm() / falPx);
    }

    private double kovetkezoSoroltPozicio(double anchorCm, double irany, List<Double> foglaltCm, double kuszobCm) {
        double min = 0.0;
        double max = Math.max(0.0, falNezetKontext != null ? falNezetKontext.falHosszCm() : 0.0);
        double step = FAL_IKON_SOROLAS_TAV_CM * (irany >= 0.0 ? 1.0 : -1.0);
        double utkozesCm = Math.min(kuszobCm, FAL_IKON_SOROLAS_TAV_CM * 0.45);
        double target = anchorCm + step;
        for (int i = 0; i < 200; i++) {
            if (target < min || target > max) {
                step = -step;
                target = anchorCm + step;
            }
            boolean utkozik = false;
            for (double cm : foglaltCm) {
                if (Math.abs(target - cm) <= utkozesCm) {
                    utkozik = true;
                    break;
                }
            }
            if (!utkozik) {
                return Math.max(min, Math.min(max, target));
            }
            target += step;
        }
        return Math.max(min, Math.min(max, target));
    }

    private void mozgatFalNezetIkonAlongFal(RajzElem e, double newCxLog, int wLog, int hLog, double fixedCyPadloLog) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        rajz.frissitFalNezetLayout();
        int w = Math.max(1, wLog);
        int h = Math.max(1, hLog);
        int vlw = rajz.falVaszonLogW > 0 ? rajz.falVaszonLogW
                : (falNezetKontext != null
                ? FalNezetKoordinata.vaszonLogSzelessegPx(falNezetKontext.falHosszCm(), falNezetKontext.marany())
                : w);
        vlw = Math.max(1, vlw);
        double minCx = w / 2.0;
        double maxCx = Math.max(minCx, vlw - w / 2.0);
        newCxLog = Math.max(minCx, Math.min(maxCx, newCxLog));
        int[] tl = FalMeretSzamitas.logTopLeftFromCenter(newCxLog, fixedCyPadloLog, w, h);
        e.EgyenesX1 = tl[0];
        e.EgyenesY1 = tl[1];
        e.EgyenesX2 = w;
        e.EgyenesY2 = h;
    }

    /** Ikon középpontja a kurzor alatt; vissza: logikai bal alsó (x1, y1). */
    private int[] ikonLogTopLeftKozepbol(TervRajz rajz, int screenX, int screenY, int wLog, int hLog) {
        double cxLog;
        double cyLog;
        if (isFalNezetMod()) {
            FalIkonElhelyezes elhelyezes = falNezetIkonElhelyezesFromScreen(rajz, screenX, screenY,
                    wLog, hLog, falNezetIkonMagassagFixalt(), falNezetIkonPadloCmFromUi());
            alkalmazFalNezetIkonEloMeret(rajz, elhelyezes);
            return new int[] {elhelyezes.x, elhelyezes.y};
        } else {
            cxLog = screenX / rajz.Oszto;
            cyLog = screenY / rajz.Oszto;
            double snapDist = 10.0 / Math.max(0.01, rajz.Oszto);
            double[] snap = RajzSegedvonal.snapToGuide(rajz, cxLog, cyLog, snapDist);
            if (snap != null) {
                cxLog = snap[0];
                cyLog = snap[1];
            }
        }
        return FalMeretSzamitas.logTopLeftFromCenter(cxLog, cyLog, wLog, hLog);
    }

    private void ikonElőnézetKurzor(TervRajz rajz, int screenX, int screenY) {
        int wLog = Math.max(1, (int) Math.round(rajz.szelesseg));
        int hLog = Math.max(1, (int) Math.round(rajz.hosszusag));
        if (isFalNezetMod()) {
            wLog = falNezetIkonAlapW(rajz);
            hLog = falNezetIkonAlapH(rajz);
            boolean fix = falNezetIkonMagassagFixalt();
            FalIkonElhelyezes elhelyezes = falNezetIkonElhelyezesFromScreen(rajz, screenX, screenY, wLog, hLog,
                    fix, falNezetIkonPadloCmFromUi());
            alkalmazFalNezetIkonEloMeret(rajz, elhelyezes);
            rajz.frissitFalNezetLayout();
            rajz.X1 = FalNezetKoordinata.logXToScreen(elhelyezes.x, rajz.falBelsőBal, rajz.Oszto);
            rajz.Y1 = FalNezetKoordinata.logYPadloToScreenTop(
                    elhelyezes.y, elhelyezes.h, rajz.falBelsőPadloY, rajz.Oszto);
            return;
        }
        int sw = Math.max(1, (int) Math.round(rajz.szelesseg));
        int sh = Math.max(1, (int) Math.round(rajz.hosszusag));
        int screenW = Math.max(1, (int) Math.round(sw * rajz.Oszto));
        int screenH = Math.max(1, (int) Math.round(sh * rajz.Oszto));
        rajz.X1 = screenX - screenW / 2;
        rajz.Y1 = screenY - screenH / 2;
    }

    private static String biztositsRajzSzin(String szin) {
        if (szin == null || szin.isBlank()) {
            return "0,0,0";
        }
        String[] parts = szin.split(",");
        if (parts.length < 3) {
            return "0,0,0";
        }
        return szin.trim();
    }

    private static int[] parseRajzSzinRgb(String szin) {
        String[] parts = biztositsRajzSzin(szin).split(",");
        int[] rgb = new int[3];
        for (int i = 0; i < 3; i++) {
            rgb[i] = Funkciok.SzovegSzamma(parts[i].trim());
        }
        return rgb;
    }

    private int[] falNezetMentettVonalPont(int screenX, int screenY, TervRajz rajz) {
        rajz.frissitFalNezetLayout();
        int x = (int) Math.round(FalNezetKoordinata.screenToLogX(screenX, rajz.falBelsőBal, rajz.Oszto));
        int y = (int) Math.round(FalNezetKoordinata.screenBottomToLogYPadlo(screenY, rajz.falBelsőPadloY, rajz.Oszto));
        return new int[] {x, y};
    }

    /** Falnézet: két képernyőpont közötti távolság cm-ben (logikai koordináta, Oszto nélkül). */
    private double falNezetVonalHosszCmKep(int sx1, int sy1, int sx2, int sy2) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        rajz.frissitFalNezetLayout();
        double lx1 = FalNezetKoordinata.screenToLogX(sx1, rajz.falBelsőBal, rajz.Oszto);
        double ly1 = FalNezetKoordinata.screenBottomToLogYPadlo(sy1, rajz.falBelsőPadloY, rajz.Oszto);
        double lx2 = FalNezetKoordinata.screenToLogX(sx2, rajz.falBelsőBal, rajz.Oszto);
        double ly2 = FalNezetKoordinata.screenBottomToLogYPadlo(sy2, rajz.falBelsőPadloY, rajz.Oszto);
        return RajzCmSzamitas.logicalHosszCm(lx1, ly1, lx2, ly2, 1.0, marany);
    }

    private void TervRajzLabelMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TervRajzLabelMouseClicked
        if (SwingUtilities.isRightMouseButton(evt)) {
            // Tápnyomvonal töréspontos rajzolás lezárása.
            if (helyisegVarazsloLepes == HelyisegVarazslo.LEPES_TAP
                    && (allapot == 5 || allapot == 8 || allapot == 12 || allapot == 13)) {
                if (TervRajzLabel instanceof TervRajz rajz) {
                    rajz.folyamatos = 0;
                }
                allapot = -1;
                helyisegVarazsloLepes = HelyisegVarazslo.LEPES_NINCS;
                torolReferenciaMeres();
                frissitAllapotUzenet("Tápnyomvonal rajzolás kész.");
                TervRajzLabel.repaint();
            }
            return;
        }
        if (isAlaprajzMod() && allapot != 63
                && HelyisegVarazslo.falKattintas(this, evt.getX(), evt.getY())) {
            return;
        }
        if (falLefordulasHosszuLenyomElnyelKlik) {
            falLefordulasHosszuLenyomElnyelKlik = false;
            return;
        }
        if (szovegPozicionalasUtanKattintasElnyel) {
            szovegPozicionalasUtanKattintasElnyel = false;
            return;
        }
        if (TervRajzLabel instanceof TervRajz tr && tr.nyomvonalTerv != null
                && tr.nyomvonalTerv.szerelvenyValasztasMod
                && NyomvonalTervezoService.kattintasSzerelvenyre(this, tr.nyomvonalTerv, evt.getX(), evt.getY())) {
            return;
        }
        // Áramkörhöz rendelés: aktív hozzárendelés mellett a szerelvény (ikon, tipus 4) kattintás felvesz/levesz.
        if (AramkorService.isHozzarendelesAktiv() && evt.getClickCount() == 1) {
            // Jobb klikkel (vagy ESC-pel) bármikor lezárható a hozzárendelés.
            if (javax.swing.SwingUtilities.isRightMouseButton(evt)) {
                AramkorService.leallit();
                TervRajzLabel.repaint();
                frissitAllapotUzenet("Áramkörhöz rendelés befejezve.");
                return;
            }
            RajzElem korElem = ((TervRajz) TervRajzLabel).LekerElem(evt.getX(), evt.getY());
            if (korElem != null && korElem.Tipus == 4 && korElem.getId() > 0
                    && AramkorService.kattintasFelvesz(FoAblak.mysql, korElem.getId())) {
                TervRajzLabel.repaint();
                frissitAllapotUzenet("Áramkör: '" + korElem.getName()
                        + "' hozzárendelve / levéve. (Befejezés: jobb klikk vagy ESC)");
                return;
            }
            // Falnézeten készült szerelvény az alaprajzon csak szinkron-jelölőként látszik:
            // ezt is engedjük áramkörhöz rendelni a falnézeti elem azonosítója alapján.
            FalSzinkronJelolo jel = ((TervRajz) TervRajzLabel)
                    .talalFalSzinkronJeloloKepponton(evt.getX(), evt.getY());
            if (jel != null && jel.falNezetElemId > 0
                    && AramkorService.kattintasFelvesz(FoAblak.mysql, jel.falNezetElemId)) {
                TervRajzLabel.repaint();
                frissitAllapotUzenet("Áramkör: falnézeti szerelvény ('" + jel.cimke
                        + "') hozzárendelve / levéve. (Befejezés: jobb klikk vagy ESC)");
                return;
            }
        }
        if (allapot == 63 && isAlaprajzMod()) {
            alaprajzGyorsPozMerolegesOffsetPx = alaprajzFalMerolegesOffsetPx(
                    alaprajzGyorsPozFalElemId, evt.getX(), evt.getY());
            frissitAlaprajziGyorsPozEloNezet();
            mentesAlaprajziGyorsPozicionalas();
            jelolAlaprajzSoroltMegjelenitesModosult();
            frissitSoroltCsoportMegjelenites();
            aszinkronFrissitAlaprajzJelolok(this);
            String oldal = alaprajzGyorsPozMerolegesOffsetPx < 0.0 ? "J" : "B";
            // Szekrény-lerakásnál a szekrény-nézet nyílik meg → ne ugorjunk vissza a falnézetre.
            Tervezo visszaFal = gyorsPozVisszaFalNezet;
            gyorsPozVisszaFalNezet = null;
            final int mentettFalNezetElemId = alaprajzGyorsPozFalNezetElemId;
            boolean helyisegVarazslo = HelyisegVarazslo.alaprajzPozicioKesz(this, visszaFal, mentettFalNezetElemId);
            boolean internetNyomvonal = !helyisegVarazslo
                    && InternetAljzatNyomvonalService.alaprajzPozicioUtan(this, visszaFal, mentettFalNezetElemId);
            boolean maradAlaprajzon = helyisegVarazslo || internetNyomvonal;
            boolean szekrenyNyilik = !maradAlaprajzon && visszaFal != null && visszaFal.varakozoSzekrenyMegnyitas;
            if (mentettFalNezetElemId > 0) {
                // Varázsló / internet nyomvonal: ne írjuk felül az állapotüzenetet.
                if (!maradAlaprajzon) {
                    frissitAllapotUzenet("Alaprajzi pozíció mentve (" + oldal + " oldal, "
                            + Math.round(Math.abs(alaprajzGyorsPozMerolegesOffsetPx)) + " px, méret "
                            + alaprajzGyorsPozJeloloMeretPx + " px).");
                    probalVarakozoSzekrenyMegnyit(mentettFalNezetElemId);
                }
                alaprajzGyorsPozFalNezetElemId = -1;
                alaprajzGyorsPozFalElemId = -1;
            }
            frissitHelyiFaKonnyitve();
            allapot = -1;
            TervRajzLabel.repaint();
            // Pozicionálás kész → vissza a falnézetre (varázsló / internet nyomvonal: alaprajzon maradunk).
            if (!maradAlaprajzon && visszaFal != null && !szekrenyNyilik && visszaFal.isDisplayable()) {
                SwingUtilities.invokeLater(visszaFal::aktivAblakFule);
            }
            return;
        }
        if (evt.getClickCount() == 2 && isAlaprajzMod() && allapot == -1 && !hatterSzerkesztesFokusz) {
            RajzElem falElem = RajzFalNezetService.resolveFalElemAlaprajzKattintas(this, evt.getX(), evt.getY());
            if (falElem != null) {
                RajzFalNezetService.openFalNezetFromWall(FoAblak, this, falElem);
                return;
            }
            RajzElem falElemLegacy = ((TervRajz) TervRajzLabel).lekerElemFelhasznaloiKattintas(evt.getX(), evt.getY());
            // Dupla kattintás szekrény-ikonon → szekrény-nézet újranyitása.
            if (falElemLegacy != null && falElemLegacy.Tipus == 4 && falElemLegacy.getId() > 0
                    && SzekrenyService.isSzekrenyIkon(falElemLegacy.getName(), falElemLegacy.Tipus_nev)) {
                SzekrenyService.openSzekrenyFromIcon(FoAblak, this, falElemLegacy.getId(), falElemLegacy.getName());
                return;
            }
            // Dupla kattintás egyéb szerelvényen → áramkör lekérdezés (melyik kismegszakítón van).
            if (falElemLegacy != null && falElemLegacy.Tipus == 4 && falElemLegacy.getId() > 0) {
                String korInfo = AramkorTraceService.resolveLeiras(FoAblak.mysql,
                        Funkciok.SzovegSzamma(RajzId), (TervRajz) TervRajzLabel, falElemLegacy);
                JOptionPane.showMessageDialog(this, korInfo, "Áramkör lekérdezés", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            // Falnézeten készült szerelvény az alaprajzon (szinkron-jelölő).
            FalSzinkronJelolo trJel = ((TervRajz) TervRajzLabel)
                    .talalFalSzinkronJeloloKepponton(evt.getX(), evt.getY());
            if (trJel != null && trJel.falNezetElemId > 0
                    && SzekrenyService.isSzekrenyIkon(trJel.cimke, trJel.iconRef)) {
                SzekrenyService.openSzekrenyFromIcon(FoAblak, this, trJel.falNezetElemId, trJel.cimke);
                return;
            }
            if (trJel != null && trJel.falNezetElemId > 0) {
                String korInfo = AramkorTraceService.resolveLeirasByElemId(FoAblak.mysql,
                        Funkciok.SzovegSzamma(RajzId), trJel.falNezetElemId, trJel.cimke);
                JOptionPane.showMessageDialog(this, korInfo, "Áramkör lekérdezés", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
        }
        // Falnézeten dupla kattintás a szekrény-ikonra → szekrény-nézet újranyitása; egyéb ikonon áramkör lekérdezés.
        if (evt.getClickCount() == 2 && isFalNezetMod() && allapot == -1) {
            RajzElem szekrIkon = ((TervRajz) TervRajzLabel).lekerElemFelhasznaloiKattintas(evt.getX(), evt.getY());
            if (szekrIkon != null && szekrIkon.Tipus == 4 && szekrIkon.getId() > 0
                    && SzekrenyService.isSzekrenyIkon(szekrIkon.getName(), szekrIkon.Tipus_nev)) {
                SzekrenyService.openSzekrenyFromIcon(FoAblak, this, szekrIkon.getId(), szekrIkon.getName());
                return;
            }
            if (szekrIkon != null && szekrIkon.Tipus == 4 && szekrIkon.getId() > 0) {
                int trAlap = getFalNezetKontext() != null ? getFalNezetKontext().alaprajzRajzId() : 0;
                String korInfo = AramkorTraceService.resolveLeiras(FoAblak.mysql, trAlap,
                        (TervRajz) TervRajzLabel, szekrIkon);
                JOptionPane.showMessageDialog(this, korInfo, "Áramkör lekérdezés", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
        }
        getPontNagyito().elrejt();
        if(!EszkozTarAblak.Bm.getText().isEmpty()) {
            Belmagassag = Funkciok.SzovegDoublera(EszkozTarAblak.Bm.getText());
        }
        String[] cel = aktualisMappaEsSzin();
        String kiv_id = cel[0];
        String szin = cel[1];
        /*
        1+2-es állapot méretarány beállítás
        3+4-es állapot szakasz hossz mérés
        5+8-as állapot egyenes eszköz magasággal
        6+9-es állapot terület eszköz
        7-es állapot ikon eszköz
        11-es Törlő eszköz
        12-13-as állapot: egyenes eszköz
        16+17-es állapot: téglalap felület mérés (nem ment a rajzba)
        90+91+92: építész méretvonal (szakasz, majd oldalra tologatás)
        */
        if ((allapot >= 40) && (allapot <= 47) && allapot != 46 && !hatterSzerkesztesFokusz) {
            JOptionPane.showMessageDialog(this,
                    "A háttér szerkesztéséhez válaszd ki a fában a „Háttérkép” mappát (vagy egy elemet alatta).",
                    "Háttér szerkesztés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        if ((allapot == 48 || allapot == 49) && !((TervRajz) TervRajzLabel).vanHatterAlapKep()) {
            JOptionPane.showMessageDialog(this,
                    "A háttér a megnyitott rajz képe; ha nem látszik, töltsd újra a Háttér → kép gombbal.",
                    "Háttérkép", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String hSzin = (szin != null && !szin.isEmpty()) ? szin : "33,33,33";
        String hatterMappaStr = String.valueOf(hatterMappaId);

        if(allapot == 0) {//Méretarány: első pont
            allapot = 1;
            meretaranySzakaszKesz = false;
            x1 = evt.getX();
            y1 = evt.getY();
            x2 = x1;
            y2 = y1;
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.X1 = x1;
            rajz.Y1 = y1;
            rajz.X2 = x1;
            rajz.Y2 = y1;
            rajz.folyamatos = 1;
            rajz.repaint();
            frissitAllapotUzenet("Kattints a második pontra. A vonal a kurzorig húzódik.");
        }
        else if (allapot == 1) //Méretarány: második pont, majd a valós hossz
        {
            if (!meretaranySzakaszKesz) {
                x2 = evt.getX();
                y2 = evt.getY();
                TervRajz rajz = (TervRajz) TervRajzLabel;
                rajz.X1 = x1;
                rajz.Y1 = y1;
                rajz.X2 = x2;
                rajz.Y2 = y2;
                rajz.folyamatos = 1;
                rajz.repaint();
            }
            meretaranyHossztKer();
        }
        else if (allapot == 80) {
            // Kapcsolat-vonal kezdőpontja
            x1 = evt.getX();
            y1 = evt.getY();
            x2 = x1;
            y2 = y1;
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.X1 = x1;
            rajz.Y1 = y1;
            rajz.X2 = x1;
            rajz.Y2 = y1;
            rajz.folyamatos = 5;
            allapot = 81;
            frissitAllapotUzenet("Kapcsolat: kattints a végpontra (pl. lámpára).");
            TervRajzLabel.repaint();
            return;
        }
        else if (allapot == 81) {
            // Kapcsolat-vonal végpontja → görbe kontrollpont húzás kezdete
            x2 = evt.getX();
            y2 = evt.getY();
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.X1 = x1;
            rajz.Y1 = y1;
            rajz.X2 = x2;
            rajz.Y2 = y2;
            rajz.curveCpX = (x1 + x2) / 2;
            rajz.curveCpY = (y1 + y2) / 2;
            rajz.folyamatos = 6;
            allapot = 82;
            frissitAllapotUzenet("Görbe: mozgasd az egeret a görbület beállításához, kattints a rögzítéshez.");
            TervRajzLabel.repaint();
            return;
        }
        else if (allapot == 82) {
            // Kapcsolat-vonal mentése a kontrollponttal
            TervRajz rajz = (TervRajz) TervRajzLabel;
            int cpScreenX = evt.getX();
            int cpScreenY = evt.getY();
            rajz.curveCpX = cpScreenX;
            rajz.curveCpY = cpScreenY;
            double os = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
            int UjX1 = (int) Math.round(x1 / os);
            int UjY1 = (int) Math.round(y1 / os);
            int UjX2 = (int) Math.round(x2 / os);
            int UjY2 = (int) Math.round(y2 / os);
            int CpX = (int) Math.round(cpScreenX / os);
            int CpY = (int) Math.round(cpScreenY / os);
            String[] celKap = aktualisMappaEsSzin();
            String kivIdKap = celKap[0];
            String szinKap = celKap[1];
            String ertek = RajzKapcsolatVonal.formatErtek(CpX, CpY);
            int kapMappaId = FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kivIdKap));
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId,
                    String.valueOf(RajzKapcsolatVonal.TIPUS), "kapcsolat", ertek,
                    String.valueOf(UjX1), String.valueOf(UjY1),
                    String.valueOf(UjX2), String.valueOf(UjY2),
                    effektivMappaId(kivIdKap), 0.0, szinKap);
            new RajzElem(id, "kapcsolat", RajzKapcsolatVonal.TIPUS,
                    UjX1, UjX2, UjY1, UjY2,
                    DolgozoSzin != null ? DolgozoSzin : new Color(155, 89, 182), "Szín",
                    0.0, rajz, kapMappaId, ertek, true);
            rajz.folyamatos = 0;
            allapot = -1;
            frissitHelyiFaKonnyitve();
            String kapcsolatStatus = "Kapcsolat: jelöld ki a kezdőpontot (pl. kapcsolót), majd a végpontot, végül állítsd be a görbét.";
            megjegyezUtolsoRajzMod(80, kapcsolatStatus);
            frissitAllapotUzenet("Kapcsolat mentve. Space = új kapcsolat (göbe összekötő).");
            TervRajzLabel.repaint();
            return;
        }
        if (SwingUtilities.isLeftMouseButton(evt)
                && (allapot == 3 || allapot == 5 || allapot == 6 || allapot == 12 || allapot == 16 || allapot == 60
                || allapot == 19 || allapot == 40 || allapot == 42 || allapot == 44 || allapot == 90
                || allapot == 93)) 
        {
            switch (allapot) {
                case 3 -> {
                    allapot = 4;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 5 -> {
                    allapot = 8;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 12 -> {
                    allapot = 13;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 60 -> {
                    allapot = 62;
                    ((TervRajz) TervRajzLabel).folyamatos = 2;
                }
                case 19 -> {
                    allapot = 20;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 6 -> {
                    allapot = 9;
                    ((TervRajz) TervRajzLabel).folyamatos = 2;
                }
                case 16 -> {
                    allapot = 17;
                    ((TervRajz) TervRajzLabel).folyamatos = 2;
                }
                case 40 -> {
                    allapot = 41;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 42 -> {
                    allapot = 43;
                    ((TervRajz) TervRajzLabel).folyamatos = 2;
                }
                case 44 -> {
                    allapot = 45;
                    ((TervRajz) TervRajzLabel).folyamatos = 4;
                }
                case 90 -> {
                    allapot = 91;
                    ((TervRajz) TervRajzLabel).folyamatos = 1;
                }
                case 93 -> {
                    allapot = 94;
                    ((TervRajz) TervRajzLabel).folyamatos = 2;
                }
                default -> {
                }
            }
            x1 = evt.getX();
            y1 = evt.getY();
            x2 = x1;
            y2 = y1;
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = x1;
            ((TervRajz) TervRajzLabel).Y2 = y1;
            if (allapot == 62) {
                frissitAllapotUzenet("Terület kijelölés: válaszd ki az átellenes sarkot. Tipp: bal alsóból jobb felsőbe húzva a belső oldal JOBB (J).");
            } else if (allapot == 94) {
                frissitAllapotUzenet("Helyiség: válaszd ki az átellenes sarkot.");
            } else if (allapot == 91) {
                frissitAllapotUzenet("Méretvonal: jelöld ki a szakasz másik végét (Shift = vízszintes/függőleges).");
            } else {
                frissitAllapotUzenet("Befejező pont: bal kattintás. Falra fordulás: bal gomb 1 mp a falvonalon.");
            }
        }
        else if (allapot == 4) 
        {
            x2 = evt.getX();
            y2 = evt.getY();

            double hosszCm = aktualisSzakaszCm();
            frissitAllapotUzenet("A szakasz hossza: " + Math.round(hosszCm) + " cm");
            
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            TervRajzLabel.repaint();
            allapot = -1;
            if (ajanlatHosszMeresKeszen != null) {
                double meter = Math.round(meterACmbol(hosszCm) * 1000.0) / 1000.0;
                ajanlatHosszMeresKesz(meter);
            }
        }
        else if (allapot == 91)
        {
            int[] vegpont = shiftOrtogonalisVegpont(evt, x1, y1);
            x2 = vegpont[0];
            y2 = vegpont[1];
            if (HosszSzamolo(x1, x2, y1, y2) < 4) {
                frissitAllapotUzenet("A szakasz túl rövid, jelölj ki két eltérő pontot.");
                return;
            }
            TervRajz rajz = (TervRajz) TervRajzLabel;
            int[] dim = RajzMeretvonal.eltolvaSzakasz(x1, y1, x2, y2, evt.getX(), evt.getY());
            rajz.meretEloSx1 = x1;
            rajz.meretEloSy1 = y1;
            rajz.meretEloSx2 = x2;
            rajz.meretEloSy2 = y2;
            rajz.meretEloDx1 = dim[0];
            rajz.meretEloDy1 = dim[1];
            rajz.meretEloDx2 = dim[2];
            rajz.meretEloDy2 = dim[3];
            rajz.meretEloFelirat = meretvonalFeliratKepernyon();
            rajz.folyamatos = 7;
            allapot = 92;
            frissitAllapotUzenet("Méretvonal: mozgasd oldalra, majd kattints a lerakáshoz. Méret: "
                    + rajz.meretEloFelirat);
            TervRajzLabel.repaint();
        }
        else if (allapot == 92)
        {
            mentesMeretvonal(evt.getX(), evt.getY());
        }
        else if (allapot == 17)
        {
            x2 = evt.getX();
            y2 = evt.getY();
            frissitAllapotUzenet("A felület: " + TeglalapTeruletNm(x1, y1, x2, y2) + " nm");
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            TervRajzLabel.repaint();
            allapot = -1;
        }
        else if (allapot == 41) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            double os = ((TervRajz) TervRajzLabel).Oszto;
            int UjX1 = (int) Math.round(x1 / os);
            int UjX2 = (int) Math.round(x2 / os);
            int UjY1 = (int) Math.round(y1 / os);
            int UjY2 = (int) Math.round(y2 / os);
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(TervRajz.TIPUS_HATTER_VONAL), "háttér vonal", "",
                    String.valueOf(UjX1), String.valueOf(UjY1), String.valueOf(UjX2), String.valueOf(UjY2),
                    hatterMappaStr, 0.0, hSzin);
            Color hc = DolgozoSzin != null ? DolgozoSzin : new Color(51, 51, 51);
            new RajzElem(id, "háttér vonal", TervRajz.TIPUS_HATTER_VONAL, UjX1, UjX2, UjY1, UjY2, hc, "Szín", 0.0,
                    (TervRajz) TervRajzLabel, hatterMappaId, "", true);
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Háttér vonal mentve.");
            allapot = -1;
        }
        else if (allapot == 43) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            double os = ((TervRajz) TervRajzLabel).Oszto;
            int UjX1 = (int) Math.round(x1 / os);
            int UjX2 = (int) Math.round(x2 / os);
            int UjY1 = (int) Math.round(y1 / os);
            int UjY2 = (int) Math.round(y2 / os);
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(TervRajz.TIPUS_HATTER_TEGLALAP), "háttér téglalap", "",
                    String.valueOf(UjX1), String.valueOf(UjY1), String.valueOf(UjX2), String.valueOf(UjY2),
                    hatterMappaStr, 0.0, hSzin);
            Color hc = DolgozoSzin != null ? DolgozoSzin : new Color(51, 51, 51);
            new RajzElem(id, "háttér téglalap", TervRajz.TIPUS_HATTER_TEGLALAP, UjX1, UjX2, UjY1, UjY2, hc, "Szín", 0.0,
                    (TervRajz) TervRajzLabel, hatterMappaId, "", true);
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Háttér téglalap mentve.");
            allapot = -1;
        }
        else if (allapot == 45) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            double os = ((TervRajz) TervRajzLabel).Oszto;
            int UjX1 = (int) Math.round(x1 / os);
            int UjX2 = (int) Math.round(x2 / os);
            int UjY1 = (int) Math.round(y1 / os);
            int UjY2 = (int) Math.round(y2 / os);
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(TervRajz.TIPUS_HATTER_KOR), "háttér kör", "",
                    String.valueOf(UjX1), String.valueOf(UjY1), String.valueOf(UjX2), String.valueOf(UjY2),
                    hatterMappaStr, 0.0, hSzin);
            Color hc = DolgozoSzin != null ? DolgozoSzin : new Color(51, 51, 51);
            new RajzElem(id, "háttér kör", TervRajz.TIPUS_HATTER_KOR, UjX1, UjX2, UjY1, UjY2, hc, "Szín", 0.0,
                    (TervRajz) TervRajzLabel, hatterMappaId, "", true);
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Háttér kör mentve.");
            allapot = -1;
        }
        else if (allapot == 46) {
            int UjX1 = logikaiX(evt);
            int UjY1 = logikaiY(evt);
            String uzenet = JOptionPane.showInputDialog(this, "Szöveg:", "Szöveg hozzáadása", JOptionPane.PLAIN_MESSAGE);
            if (uzenet == null || uzenet.trim().isEmpty()) {
                frissitAllapotUzenet("Szöveg beszúrása megszakítva.");
                allapot = -1;
                torolReferenciaMeres();
                return;
            }
            double fs = 14.0;
            String szovegMappaId = effektivMappaId(kiv_id);
            int szovegMappa = FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id));
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(TervRajz.TIPUS_HATTER_SZOVEG), uzenet.trim(), "szöveg",
                    String.valueOf(UjX1), String.valueOf(UjY1), "0", "0",
                    szovegMappaId, fs, hSzin);
            Color hc = DolgozoSzin != null ? DolgozoSzin : new Color(51, 51, 51);
            TervRajz rajz = (TervRajz) TervRajzLabel;
            RajzElem ujSzoveg = new RajzElem(id, uzenet.trim(), TervRajz.TIPUS_HATTER_SZOVEG, UjX1, 0, UjY1, 0, hc, "Szín", fs,
                    rajz, szovegMappa, "", true);
            for (RajzElem elem : rajz.Elemek) {
                elem.Kivalasztott = 0;
            }
            ujSzoveg.Kivalasztott = 1;
            hatterMozgatElem = ujSzoveg;
            hatterMozgatOrigX1 = ujSzoveg.EgyenesX1;
            hatterMozgatOrigX2 = ujSzoveg.EgyenesX2;
            hatterMozgatOrigY1 = ujSzoveg.EgyenesY1;
            hatterMozgatOrigY2 = ujSzoveg.EgyenesY2;
            hatterMozgatStartLX = UjX1;
            hatterMozgatStartLY = UjY1;
            szovegAzonnaliPozicionalasAktiv = true;
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Szöveg létrehozva. Mozgasd az egérrel, bal kattintással rögzíted.");
            allapot = 53;
        }
        else if (allapot == 47) {
            RajzElem he = ((TervRajz) TervRajzLabel).LekerHatterElem(evt.getX(), evt.getY());
            if (he != null) {
                String nev = he.getName();
                int tid = he.getId();
                if (tid == hatterMappaId) {
                    frissitAllapotUzenet("A „Háttérkép” mappa nem törölhető — ez a megnyitott rajz háttérképe.");
                    TervRajzLabel.repaint();
                    return;
                }
                torolRajzElemAzonnal(he);
                frissitAllapotUzenet("Háttér elem törölve: " + nev);
            } else {
                frissitAllapotUzenet("Nincs háttér elem ezen a ponton.");
            }
            TervRajzLabel.repaint();
        }
        else if (allapot == 20) {
            int[] vegpont = shiftOrtogonalisVegpont(evt, x1, y1);
            x2 = vegpont[0];
            y2 = vegpont[1];
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.folyamatos = 0;
            int UjX1 = (int) Math.round(x1 / rajz.Oszto);
            int UjY1 = (int) Math.round(y1 / rajz.Oszto);
            int UjX2 = (int) Math.round(x2 / rajz.Oszto);
            int UjY2 = (int) Math.round(y2 / rajz.Oszto);
            String segedvonalMappaId = effektivMappaId(kiv_id);
            int segedvonalMappa = FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id));
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(RajzSegedvonal.TIPUS), "segédvonal",
                    RajzSegedvonal.ERTEK, String.valueOf(UjX1), String.valueOf(UjY1), String.valueOf(UjX2), String.valueOf(UjY2),
                    segedvonalMappaId, 0.0, "127,140,141");
            Color sz = new Color(127, 140, 141);
            new RajzElem(id, "segédvonal", RajzSegedvonal.TIPUS, UjX1, UjX2, UjY1, UjY2, sz, "Szín", 0.0,
                    rajz, segedvonalMappa, RajzSegedvonal.ERTEK, true);
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Segédvonal mentve.");
            allapot = -1;
        }
        else if (SwingUtilities.isLeftMouseButton(evt)
                && (allapot == 8 || allapot == 13)) //egyenes eszköz magasággal vagy nélküle
        {
            // Falra-fordulás esetén a kezdőpontot mindenképp a tényleges layouttal frissítjük,
            // különben a mentett szakasz a fallback Osztó/falBelsőBal pixelével indulna.
            if (falLefordulasAktiv) {
                frissitFalLefordulasKezdopontotKepernyore();
            }
            int[] vegpont = shiftOrtogonalisVegpont(evt, x1, y1);
            int vegX = vegpont[0];
            int vegY = vegpont[1];
            // Fal-lefordulás: a végpontot a kezdő X-re kényszerítjük (függőleges drop).
            if (falLefordulasAktiv) {
                vegX = x1;
            }
            // Helyiség táp: bal kattintás töréspont — folytatjuk a vonalat.
            boolean tapTores = helyisegVarazsloLepes == HelyisegVarazslo.LEPES_TAP && !falLefordulasAktiv;
            mentesEgyenesSzakasz(vegX, vegY, tapTores);
            falLefordulasAktiv = false;
        }
        else if (allapot == 9) //terület eszköz
        {
            x2 = evt.getX();
            y2 = evt.getY();
            int hossz1 = x1 - x2;
            if (hossz1 < 0) {
                hossz1 = hossz1 * (-1);
            }
            double oldal1 = hossz1 * marany;
            oldal1 = oldal1 / 100;

            int hossz2 = y1 - y2;
            if (hossz2 < 0) {
                hossz2 = hossz2 * (-1);
            }
            double oldal2 = hossz2 * marany;
            oldal2 = oldal2 / 100;
            double nm = (double)(oldal1)*(double)(oldal2);
            frissitAllapotUzenet("A felület: " + nm + " nm");
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            /*Double MErtek = (double) ((y1-y2) / (x1-x2));
            Double CErtek = (double) (y1 - (x1 * MErtek));*/
            int UjX1 = (int) Math.round(x1/((TervRajz) TervRajzLabel).Oszto);
            int UjX2 = (int) Math.round(x2/((TervRajz) TervRajzLabel).Oszto);
            int UjY1 = (int) Math.round(y1/((TervRajz) TervRajzLabel).Oszto);
            int UjY2 = (int) Math.round(y2/((TervRajz) TervRajzLabel).Oszto);
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "3", EszkozNev, EszkozNev, UjX1+"", UjY1+"", UjX2+"", UjY2+"", effektivMappaId(kiv_id), 0.0,szin);
            RajzElem elem = new RajzElem(id,EszkozNev,3,UjX1,UjX2,UjY1,UjY2,DolgozoSzin,DolgozoSzinN,0.0,(TervRajz) TervRajzLabel,FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id)),EszkozNev, true);
            
            if(OlvasTipus == 0) {
                //double ujErtek = Funkciok.SzovegDoublera(Tabla.Tabla.getModel().getValueAt(DolgozoTetel, 2).toString()) + nm;
                //Tabla.Tabla.getModel().setValueAt(ujErtek, DolgozoTetel, 2);
            }
            Tabla.fa.ListaFrissit();
            TervRajzLabel.repaint();
            allapot = -1;
        }
        else if (allapot == 62) {
            x2 = evt.getX();
            y2 = evt.getY();
            int sxMin = Math.min(x1, x2);
            int sxMax = Math.max(x1, x2);
            int syMin = Math.min(y1, y2);
            int syMax = Math.max(y1, y2);
            if (sxMax - sxMin < 4 || syMax - syMin < 4) {
                frissitAllapotUzenet("A kijelölt terület túl kicsi, adj meg nagyobb téglalapot.");
                ((TervRajz) TervRajzLabel).folyamatos = 0;
                allapot = -1;
                return;
            }
            TervRajz rajz = (TervRajz) TervRajzLabel;
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            int[][] kepPontok = new int[][] {
                {sxMin, syMin}, // TL
                {sxMax, syMin}, // TR
                {sxMax, syMax}, // BR
                {sxMin, syMax}  // BL
            };
            String ertek = PlanWallRules.formatFalMeta(new PlanWallRules.FalOldalMeta());
            int letrehozott = 0;
            for (int i = 0; i < 4; i++) {
                int[] p1 = kepPontok[i];
                int[] p2 = kepPontok[(i + 1) % 4];
                int UjX1;
                int UjY1;
                int UjX2;
                int UjY2;
                if (isFalNezetMod()) {
                    int[] lp1 = falNezetMentettVonalPont(p1[0], p1[1], rajz);
                    int[] lp2 = falNezetMentettVonalPont(p2[0], p2[1], rajz);
                    UjX1 = lp1[0];
                    UjY1 = lp1[1];
                    UjX2 = lp2[0];
                    UjY2 = lp2[1];
                } else {
                    UjX1 = (int) Math.round(p1[0] / rajz.Oszto);
                    UjY1 = (int) Math.round(p1[1] / rajz.Oszto);
                    UjX2 = (int) Math.round(p2[0] / rajz.Oszto);
                    UjY2 = (int) Math.round(p2[1] / rajz.Oszto);
                }
                int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "2", EszkozNev, ertek,
                        UjX1 + "", UjY1 + "", UjX2 + "", UjY2 + "",
                        effektivMappaId(kiv_id), Belmagassag, szin);
                RajzElem elem = new RajzElem(id, EszkozNev, 2, UjX1, UjX2, UjY1, UjY2,
                        DolgozoSzin, DolgozoSzinN, Belmagassag, rajz,
                        FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id)), ertek, true);
                ertesitFalNezetSzinkron(id, elem);
                letrehozott++;
            }
            frissitHelyiFaKonnyitve();
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Területből létrehozva " + letrehozott + " fali szerelés falvonal. Belső oldal: JOBB (J).");
            allapot = -1;
        }
        else if (allapot == 94) {
            HelyisegRajzService.lezarTeglalapot(this, x1, y1, evt.getX(), evt.getY());
        }
        else if (allapot == 7) //ikon eszköz
        {
            x2 = evt.getX();
            y2 = evt.getY();
            TervRajzLabel.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            Gorgeto.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            TervRajz rajz = (TervRajz) TervRajzLabel;
            int szelesseg;
            int hosszusag;
            if (isFalNezetMod()) {
                szelesseg = Math.max(1, (int) Math.round(rajz.szelesseg));
                hosszusag = Math.max(1, (int) Math.round(rajz.hosszusag));
            } else {
                szelesseg = Math.max(1, (int) Math.round(rajz.szelesseg));
                hosszusag = Math.max(1, (int) Math.round(rajz.hosszusag));
            }
            int[] xy = ikonLogTopLeftKozepbol(rajz, x2, y2, szelesseg, hosszusag);
            if (isFalNezetMod()) {
                szelesseg = Math.max(1, (int) Math.round(rajz.szelesseg));
                hosszusag = Math.max(1, (int) Math.round(rajz.hosszusag));
            }
            int UjX1 = xy[0];
            int UjY1 = xy[1];
            // --- Villamos szekrény (lakáselosztó) lerakása ---
            if (szekrenyEszkozLerakas) {
                szekrenyEszkozLerakas = false;
                ((TervRajz) TervRajzLabel).folyamatos = 0;
                if (isFalNezetMod()) {
                    RajzElem elem = new RajzElem(kovetkezoIdeiglenesFalNezetElemId(), EszkozNev, 4,
                            UjX1, szelesseg, UjY1, hosszusag, DolgozoSzin, DolgozoSzinN, 0.0,
                            (TervRajz) TervRajzLabel, FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id)),
                            SzekrenyService.IKON_MARKER, true);
                    lerakFalNezetIkonElem(elem, szin, effektivMappaId(kiv_id), falNezetUtolsoIkonElhelyezes, true);
                    frissitHelyiFaKonnyitve();
                    TervRajzLabel.repaint();
                    kep.setVisible(false);
                    allapot = -1;
                    return;
                }
                String szekrenyErtek = SzekrenyService.IKON_MARKER;
                int id = FoAblak.mysql.UjAlaprajzElem(RajzId, "4", EszkozNev, szekrenyErtek,
                        UjX1 + "", UjY1 + "", szelesseg + "", hosszusag + "",
                        effektivMappaId(kiv_id), 0.0, szin);
                if (id > 0) {
                    new RajzElem(id, EszkozNev, 4, UjX1, szelesseg, UjY1, hosszusag,
                            DolgozoSzin, DolgozoSzinN, 0.0, (TervRajz) TervRajzLabel,
                            FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id)), szekrenyErtek, true);
                    final int ujSzekrenyElemId = id;
                    final String ujSzekrenyNev = EszkozNev;
                    frissitHelyiFaKonnyitve();
                    TervRajzLabel.repaint();
                    kep.setVisible(false);
                    SwingUtilities.invokeLater(() ->
                            SzekrenyService.openSzekrenyFromIcon(FoAblak, this, ujSzekrenyElemId, ujSzekrenyNev));
                }
                allapot = -1;
                return;
            }
            String ikonAdat = lekerEszkozIkonAdat(EszkozNev);
            /*Double MErtek = (double) ((y1-y2) / (x1-x2));
            Double CErtek = (double) (y1 - (x1 * MErtek));*/
            ((TervRajz) TervRajzLabel).folyamatos = 0;
            if (isFalNezetMod()) {
                RajzElem elem = new RajzElem(kovetkezoIdeiglenesFalNezetElemId(), EszkozNev, 4,
                        UjX1, szelesseg, UjY1, hosszusag, DolgozoSzin, DolgozoSzinN, 0.0,
                        (TervRajz) TervRajzLabel, FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(kiv_id)),
                        ikonAdat, true);
                inditAlaprajziGyorsPozicionalasAzonnal(elem);
                mentFalNezetIkonAszinkron(elem, szin, effektivMappaId(kiv_id), falNezetUtolsoIkonElhelyezes, true);
            } else {
                lerakAlaprajzIkonAszinkron(UjX1, UjY1, szelesseg, hosszusag, ikonAdat, szin, effektivMappaId(kiv_id));
            }

            if (isFalNezetMod()) {
                visszaallitFalNezetIkonSzabadMeret(rajz);
                TervRajzLabel.repaint();
                kep.setVisible(false);
            }
            allapot = -1;
        }
        else if (allapot == 14 || allapot == 15) // infó / figyelmeztetés jelölő
        {
            x2 = evt.getX();
            y2 = evt.getY();
            int tipus = (allapot == 14) ? 5 : 6;
            String cimke = (allapot == 14) ? "Infó" : "Figyelmeztetés";
            String jeloloSzinKod = (allapot == 14) ? "52,152,219" : "243,156,18";
            String uzenet = JOptionPane.showInputDialog(this, "Üzenet szövege:", cimke + " hozzáadása", JOptionPane.PLAIN_MESSAGE);
            if (uzenet == null || uzenet.trim().isEmpty()) {
                frissitAllapotUzenet("A jelölő létrehozása megszakítva.");
                allapot = -1;
                torolReferenciaMeres();
                return;
            }
            TervRajz rajzJel = (TervRajz) TervRajzLabel;
            int UjX1;
            int UjY1;
            if (isFalNezetMod()) {
                int[] p = falNezetMentettVonalPont(x2, y2, rajzJel);
                UjX1 = p[0];
                UjY1 = p[1];
            } else {
                UjX1 = (int) Math.round(x2 / rajzJel.Oszto);
                UjY1 = (int) Math.round(y2 / rajzJel.Oszto);
            }
            int jeloloMeret = 24;
            int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(tipus), uzenet.trim(), cimke, String.valueOf(UjX1), String.valueOf(UjY1), String.valueOf(jeloloMeret), String.valueOf(jeloloMeret), "0", 0.0, jeloloSzinKod);
            Color jeloloSzin = (tipus == 5) ? new Color(52, 152, 219) : new Color(243, 156, 18);
            RajzElem jeloloElem = new RajzElem(id, uzenet.trim(), tipus, UjX1, jeloloMeret, UjY1, jeloloMeret, jeloloSzin, cimke, 0.0, (TervRajz) TervRajzLabel, 0, cimke, true);
            ertesitFalNezetSzinkron(id, jeloloElem);
            frissitHelyiFaKonnyitve();
            TervRajzLabel.repaint();
            frissitAllapotUzenet(cimke + " jelölő létrehozva.");
            allapot = -1;
        }
        else if (allapot == 18) {
            List<RajzElem> kijelolt = gyujtKijeloltTorlendoElemek();
            if (!kijelolt.isEmpty()) {
                torolRajzElemekAzonnal(kijelolt);
            } else {
                RajzElem elem = ((TervRajz) TervRajzLabel).LekerElem(evt.getX(), evt.getY());
                if (elem != null) {
                    torolRajzElemAzonnal(elem);
                } else {
                    frissitAllapotUzenet("Nincs elem ezen a ponton.");
                }
            }
            TervRajzLabel.repaint();
        }
        else if (allapot == 11) 
        {
            List<RajzElem> kijelolt = gyujtKijeloltTorlendoElemek();
            if (!kijelolt.isEmpty()) {
                torolRajzElemekMegerositessel(kijelolt);
            } else {
                RajzElem elem = ((TervRajz) TervRajzLabel).LekerElem(evt.getX(), evt.getY());
                if (elem != null) {
                    torolRajzElemekMegerositessel(java.util.List.of(elem));
                } else {
                    frissitAllapotUzenet("Nincs találat, próbáld újra.");
                }
            }
            TervRajzLabel.repaint();
        }
        else if (allapot == -1)
        {
            if (kijelolesHuzas) {
                kijelolesHuzas = false;
                return;
            }
            if (evt.getClickCount() >= 2) {
                return;
            }
            RajzElem elem = ((TervRajz) TervRajzLabel).LekerElem(evt.getX(), evt.getY());
            for (RajzElem e : ((TervRajz) TervRajzLabel).Elemek) {
                e.Kivalasztott = 0;
            }
            if (elem != null) {
                elem.Kivalasztott = 1;
                Tabla.fa.selectNodeById(String.valueOf(elem.getId()));
                if (elem.Tipus == 5 || elem.Tipus == 6) {
                    String cim = (elem.Tipus == 5) ? "Infó" : "Figyelmeztetés";
                    JOptionPane.showMessageDialog(this, elem.getName(), cim, JOptionPane.INFORMATION_MESSAGE);
                    frissitAllapotUzenet(cim + " megnyitva.");
                } else {
                    frissitFalIkonPozicioSavLathato(elem.Tipus == 4);
                    frissitAllapotUzenet("Elem kijelölve: " + elem.getName() + ". Mozgatáshoz kattints a sarok ikonra.");
                }
            } else {
                Tabla.fa.selectNodeByIds(new HashSet<>());
                frissitFalIkonPozicioSavLathato(false);
                frissitAllapotUzenet("Nincs kijelölhető elem ezen a ponton.");
            }
            TervRajzLabel.repaint();
        }
        if (allapot == -1) {
            torolReferenciaMeres();
        }
        frissitRajzAlapTarEszkozAllapotok();
    }//GEN-LAST:event_TervRajzLabelMouseClicked

    public double SzakaszSzamolo() {
        int xnegyzet = (x2-x1)*(x2-x1);
        int ynegyzet = (y2-y1)*(y2-y1);
        double gyokalatt = Math.sqrt((xnegyzet+ynegyzet));
        return gyokalatt;
    }

    /**
     * cm / tárolt rajzpixel. A futó {@code marany} alaprajzon cm / képernyőpixel
     * (a cm-ben beírt hossz / pixel-távolság), a mentett pont pedig képernyő / Oszto.
     * Falnézeten a tárolt pont eleve ebben a cm-skálában van, Oszto csak a kijelzés.
     */
    public double cmPerTaroltPixel() {
        if (isFalNezetMod()) {
            return marany;
        }
        double oszto = 1.0;
        if (TervRajzLabel instanceof TervRajz rajz && rajz.Oszto > 0.0) {
            oszto = rajz.Oszto;
        }
        return marany * oszto;
    }

    /** Képernyőn húzott szakasz cm-ben: ugyanaz a skála, mint a hossz felirat. */
    private double aktualisSzakaszCm() {
        if (isFalNezetMod()) {
            return falNezetVonalHosszCmKep(x1, y1, x2, y2);
        }
        return SzakaszSzamolo() * marany;
    }

    /** Ajánlati hossz méterben. A rajz cm-ben mér (100 cm = 1 m). */
    private static double meterACmbol(double cm) {
        return cm / 100.0;
    }
    
    public double HosszSzamolo(int x1, int x2, int y1, int y2) {
        int xnegyzet = (x2-x1)*(x2-x1);
        int ynegyzet = (y2-y1)*(y2-y1);
        double gyokalatt = Math.sqrt((xnegyzet+ynegyzet));
        return gyokalatt;
    }

    private String meretvonalFeliratKepernyon() {
        double cm = isFalNezetMod()
                ? falNezetVonalHosszCmKep(x1, y1, x2, y2)
                : HosszSzamolo(x1, x2, y1, y2) * marany;
        return RajzMeretvonal.formatFelirat(cm);
    }

    private void frissitMeretvonalEloNezet(int mouseX, int mouseY) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        int[] dim = RajzMeretvonal.eltolvaSzakasz(x1, y1, x2, y2, mouseX, mouseY);
        rajz.meretEloSx1 = x1;
        rajz.meretEloSy1 = y1;
        rajz.meretEloSx2 = x2;
        rajz.meretEloSy2 = y2;
        rajz.meretEloDx1 = dim[0];
        rajz.meretEloDy1 = dim[1];
        rajz.meretEloDx2 = dim[2];
        rajz.meretEloDy2 = dim[3];
        rajz.meretEloFelirat = meretvonalFeliratKepernyon();
        rajz.folyamatos = 7;
    }

    private void mentesMeretvonal(int mouseX, int mouseY) {
        TervRajz rajz = (TervRajz) TervRajzLabel;
        int[] dimScr = RajzMeretvonal.eltolvaSzakasz(x1, y1, x2, y2, mouseX, mouseY);
        int[] src1 = meretvonalLogPont(x1, y1, rajz);
        int[] src2 = meretvonalLogPont(x2, y2, rajz);
        int[] dim1 = meretvonalLogPont(dimScr[0], dimScr[1], rajz);
        int[] dim2 = meretvonalLogPont(dimScr[2], dimScr[3], rajz);
        String felirat = meretvonalFeliratKepernyon();
        String ertek = RajzMeretvonal.formatErtek(src1[0], src1[1], src2[0], src2[1]);
        String[] cel = aktualisMappaEsSzin();
        String mappaId = effektivMappaId(cel[0]);
        int mappa = FalNezetKoordinata.effektivMappaId(Funkciok.SzovegSzamma(cel[0]));
        String szinKod = "44,62,80";
        int id = FoAblak.mysql.UjAlaprajzElem(RajzId, String.valueOf(RajzMeretvonal.TIPUS), felirat,
                ertek, String.valueOf(dim1[0]), String.valueOf(dim1[1]),
                String.valueOf(dim2[0]), String.valueOf(dim2[1]),
                mappaId, 0.0, szinKod);
        new RajzElem(id, felirat, RajzMeretvonal.TIPUS, dim1[0], dim2[0], dim1[1], dim2[1],
                RajzMeretvonal.SZIN, "Szín", 0.0, rajz, mappa, ertek, true);
        rajz.folyamatos = 0;
        if (Tabla != null && Tabla.fa != null) {
            Tabla.fa.ListaFrissit();
        }
        TervRajzLabel.repaint();
        String status = "Méretvonal: jelöld ki a mérendő szakasz első pontját.";
        megjegyezUtolsoRajzMod(90, status);
        allapot = -1;
        frissitAllapotUzenet("Méretvonal mentve (" + felirat + "). Space = új méretvonal.");
    }

    private int[] meretvonalLogPont(int screenX, int screenY, TervRajz rajz) {
        if (isFalNezetMod()) {
            return falNezetMentettVonalPont(screenX, screenY, rajz);
        }
        double os = rajz.Oszto > 0 ? rajz.Oszto : 1.0;
        return new int[] {
                (int) Math.round(screenX / os),
                (int) Math.round(screenY / os)
        };
    }

    /** Téglalap területe négyzetméterben (állapot 9 megfelelő számítása). */
    public double TeglalapTeruletNm(int ax1, int ay1, int ax2, int ay2) {
        int hossz1 = ax1 - ax2;
        if (hossz1 < 0) {
            hossz1 = -hossz1;
        }
        double oldal1 = hossz1 * marany / 100.0;
        int hossz2 = ay1 - ay2;
        if (hossz2 < 0) {
            hossz2 = -hossz2;
        }
        double oldal2 = hossz2 * marany / 100.0;
        return oldal1 * oldal2;
    }
    
    private void TervRajzLabelMouseMoved(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TervRajzLabelMouseMoved
        if (allapot == 63 && isAlaprajzMod() && alaprajzGyorsPozFalElemId > 0) {
            alaprajzGyorsPozMerolegesOffsetPx = alaprajzFalMerolegesOffsetPx(
                    alaprajzGyorsPozFalElemId, evt.getX(), evt.getY());
            frissitAlaprajziGyorsPozEloNezet();
            String oldal = alaprajzGyorsPozMerolegesOffsetPx < 0.0 ? "J" : "B";
            frissitAllapotUzenet("Alaprajzi pozicionálás: " + oldal + " oldal, "
                    + Math.round(Math.abs(alaprajzGyorsPozMerolegesOffsetPx))
                    + " px, görgővel méret: " + alaprajzGyorsPozJeloloMeretPx + " px, kattintás = mentés.");
            frissitReferenciaMeres(evt);
            return;
        }
        if (allapot == 1 && !meretaranySzakaszKesz) {
            x2 = evt.getX();
            y2 = evt.getY();
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.X1 = x1;
            rajz.Y1 = y1;
            rajz.X2 = x2;
            rajz.Y2 = y2;
            rajz.repaint();
            return;
        }
        if(allapot == 4) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
            

            frissitAllapotUzenet("A szakasz hossza: " + Math.round(aktualisSzakaszCm()) + " cm");
        }
        else if (allapot == 91) {
            int[] vegpont = shiftOrtogonalisVegpont(evt, x1, y1);
            x2 = vegpont[0];
            y2 = vegpont[1];
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = x2;
            ((TervRajz) TervRajzLabel).Y2 = y2;
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Méretvonal szakasz: " + meretvonalFeliratKepernyon()
                    + " — kattints a végpontra, utána oldalra tologathatod.");
        }
        else if (allapot == 92) {
            frissitMeretvonalEloNezet(evt.getX(), evt.getY());
            TervRajzLabel.repaint();
            frissitAllapotUzenet("Méretvonal eltolás: " + meretvonalFeliratKepernyon()
                    + " — kattints a lerakáshoz.");
        }
        else if (allapot == 81) {
            // Kapcsolat-vonal előnézet: egyenes szaggatott a kezdőponttól az egérig.
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.X2 = evt.getX();
            rajz.Y2 = evt.getY();
            TervRajzLabel.repaint();
        }
        else if (allapot == 82) {
            // Kapcsolat-vonal görbe-fázis: kontrollpont követi az egeret.
            TervRajz rajz = (TervRajz) TervRajzLabel;
            rajz.curveCpX = evt.getX();
            rajz.curveCpY = evt.getY();
            TervRajzLabel.repaint();
        }
        else if (allapot == 8 || allapot == 13 || allapot == 20) 
        {
            if (falLefordulasAktiv) {
                frissitFalLefordulasKezdopontotKepernyore();
            }
            int[] vegpont = shiftOrtogonalisVegpont(evt, x1, y1);
            x2 = vegpont[0];
            y2 = vegpont[1];
            // Fal-lefordulás: a kábelt függőlegesre kényszerítjük (X = kezdő X), így a hossz csak
            // a fal magasságától a lerakási pontig számolódik (vertikális drop).
            if (falLefordulasAktiv) {
                x2 = x1;
            }
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = x2;
            ((TervRajz) TervRajzLabel).Y2 = y2;
            TervRajzLabel.repaint();
            double hosszCm = isFalNezetMod()
                    ? falNezetVonalHosszCmKep(x1, y1, x2, y2)
                    : SzakaszSzamolo() * marany;
            if(allapot == 8) {
                frissitAllapotUzenet("A felület: " + (hosszCm / 100.0) * (Belmagassag / 100.0) + " nm");
            }
            else {
                frissitAllapotUzenet("A hossza: " + Math.round(hosszCm) + " cm");
            }
        }
        else if (allapot == 7 || allapot == 20) 
        {
            TervRajz rajz = (TervRajz) TervRajzLabel;
            if (allapot == 7) {
                ikonElőnézetKurzor(rajz, evt.getX(), evt.getY());
                if (isFalNezetMod()) {
                    frissitFalNezetMinimap(evt.getX(), evt.getY());
                }
                if (isFalNezetMod() && falNezetKontext != null && rajz.folyamatos == 3) {
                    rajz.frissitFalNezetLayout();
                    int wLog = falNezetIkonAlapW(rajz);
                    int hLog = falNezetIkonAlapH(rajz);
                    boolean fix = falNezetIkonMagassagFixalt();
                    double padloCm = falNezetIkonPadloCmFromUi();
                    FalIkonElhelyezes elhelyezes = falNezetIkonElhelyezesFromScreen(rajz, evt.getX(), evt.getY(),
                            wLog, hLog, fix, padloCm);
                    double cxLog = elhelyezes.x + elhelyezes.w / 2.0;
                    double cyPadlo = elhelyezes.y + elhelyezes.h / 2.0;
                    FalElemMeret meret = FalMeretSzamitas.szamolKozep(cxLog, cyPadlo,
                            falNezetKontext.falHosszCm(), falNezetKontext.falMagassagCm(),
                            falNezetKontext.marany(), rajz.Oszto);
                    String mod = fix ? "magasság rögzítve (Bm " + Math.round(padloCm) + " cm), fal mentén"
                            : "szabad húzás";
                    if (elhelyezes.sorolt) {
                        mod += elhelyezes.vizszintes ? ", sorolás vízszintesen 71 mm" : ", sorolás függőlegesen 71 mm";
                    }
                    frissitAllapotUzenet("Előnézet (" + mod + "): " + meret.meretFelirat);
                }
            } else {
                rajz.X1 = x1;
                rajz.Y1 = y1;
                rajz.X2 = evt.getX();
                rajz.Y2 = evt.getY();
            }
            TervRajzLabel.repaint();
            /*if(allapot == 8) {
                frissitAllapotUzenet("A felület: " + (double)((double)((SzakaszSzamolo() * marany)/100)*(double)(Belmagassag/100)) + " nm");
            }
            else {
                frissitAllapotUzenet("A hossza: " + (double)((double)((SzakaszSzamolo() * marany)/100)) + " cm");
            }*/
        }
        else if (allapot == 9) 
        {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
            int hossz1 = x1 - x2;
            if (hossz1 < 0) {
                hossz1 = hossz1 * (-1);
            }
            double oldal1 = hossz1 * marany;
            oldal1 = oldal1 / 100;

            int hossz2 = y1 - y2;
            if (hossz2 < 0) {
                hossz2 = hossz2 * (-1);
            }
            double oldal2 = hossz2 * marany;
            oldal2 = oldal2 / 100;
            
            frissitAllapotUzenet("A felület: " + (double)(oldal1)*(double)(oldal2) + " nm");
        }
        else if (allapot == 17)
        {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
            frissitAllapotUzenet("A felület: " + TeglalapTeruletNm(x1, y1, x2, y2) + " nm");
        }
        else if (allapot == 62 || allapot == 94) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = x2;
            ((TervRajz) TervRajzLabel).Y2 = y2;
            TervRajzLabel.repaint();
            frissitAllapotUzenet(allapot == 94
                    ? "Helyiség téglalap: kattints a másik sarokra."
                    : "Terület kijelölés aktív. Tipp: bal alsóból jobb felsőbe húzva a belső oldal JOBB (J).");
        }
        else if (allapot == 41) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
        }
        else if (allapot == 43) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
        }
        else if (allapot == 45) {
            x2 = evt.getX();
            y2 = evt.getY();
            ((TervRajz) TervRajzLabel).X1 = x1;
            ((TervRajz) TervRajzLabel).Y1 = y1;
            ((TervRajz) TervRajzLabel).X2 = evt.getX();
            ((TervRajz) TervRajzLabel).Y2 = evt.getY();
            TervRajzLabel.repaint();
        }
        else if (allapot == 48 || allapot == 49) {
            if (hatterEcsetUtolsoIx < 0) {
                frissitHatterEcsetKurzor(evt);
                return;
            }
            boolean balGomb = (evt.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0;
            if (!balGomb && evt.getID() != java.awt.event.MouseEvent.MOUSE_DRAGGED) {
                frissitHatterEcsetKurzor(evt);
                return;
            }
            TervRajz r = (TervRajz) TervRajzLabel;
            int[] p = new int[2];
            r.komponensbolKepKoordinata(evt.getX(), evt.getY(), p);
            hatterEcsetRajzolEsRepaint(r, hatterEcsetUtolsoIx, hatterEcsetUtolsoIy, p[0], p[1], allapot == 49);
            hatterEcsetUtolsoIx = p[0];
            hatterEcsetUtolsoIy = p[1];
            frissitHatterEcsetKurzor(evt);
        }
        else if (allapot == 53 && hatterMozgatElem != null) {
            mozgatHatterElemAktualisPont(evt);
            TervRajzLabel.repaint();
        }
        else if (allapot == 54 && soroltMozgatCsoport != null && isAlaprajzMod()) {
            TervRajz r = (TervRajz) TervRajzLabel;
            int dx = evt.getX() - soroltMozgatStartX;
            int dy = evt.getY() - soroltMozgatStartY;
            int[] eltol = r.soroltCsoportRajzEltolas.computeIfAbsent(
                    soroltMozgatCsoport.csoportId, k -> new int[] {0, 0});
            eltol[0] = soroltMozgatOrigDx + dx;
            eltol[1] = soroltMozgatOrigDy + dy;
            TervRajzLabel.repaint();
        }
        else if (allapot == 54 && elemMozgatElem != null) {
            if (elemMozgatHatterReteg) {
                mozgatHatterElemAktualisPont(evt);
                TervRajzLabel.repaint();
            } else {
            RajzElem e = elemMozgatElem;
            if (isFalNezetMod() && e.Tipus == 4) {
                TervRajz r = (TervRajz) TervRajzLabel;
                r.frissitFalNezetLayout();
                int wLog = Math.max(1, e.EgyenesX2);
                int hLog = Math.max(1, e.EgyenesY2);
                double cxLog = FalNezetKoordinata.screenToLogX(evt.getX(), r.falBelsőBal, r.Oszto);
                double startCxLog = FalNezetKoordinata.screenToLogX(elemMozgatStartLX, r.falBelsőBal, r.Oszto);
                double newCx = elemMozgatStartCxLog + (cxLog - startCxLog);
                double newCy = elemMozgatStartCyPadloLog;
                if (!falNezetIkonMagassagFixalt()) {
                    double cyLog = FalNezetKoordinata.screenBottomToLogYPadlo(
                            evt.getY(), r.falBelsőPadloY, r.Oszto);
                    double startCyLog = FalNezetKoordinata.screenBottomToLogYPadlo(
                            elemMozgatStartLY, r.falBelsőPadloY, r.Oszto);
                    newCy = elemMozgatStartCyPadloLog + (cyLog - startCyLog);
                }
                mozgatFalNezetIkonAlongFal(e, newCx, wLog, hLog, newCy);
            } else {
                int dx = logikaiX(evt) - elemMozgatStartLX;
                int dy = logikaiY(evt) - elemMozgatStartLY;
                e.EgyenesX1 = elemMozgatOrigX1 + dx;
                e.EgyenesY1 = elemMozgatOrigY1 + dy;
                if (meretetTarolVegpontHelyett(e)) {
                    e.EgyenesX2 = elemMozgatOrigX2;
                    e.EgyenesY2 = elemMozgatOrigY2;
                } else {
                    e.EgyenesX2 = elemMozgatOrigX2 + dx;
                    e.EgyenesY2 = elemMozgatOrigY2 + dy;
                }
            }
            TervRajzLabel.repaint();
            if (isFalNezetMod()) {
                frissitFalNezetMinimap(evt.getX(), evt.getY());
            }
            }
        }
        else {
            frissitHatterEcsetKurzor(evt);
        }
        frissitReferenciaMeres(evt);
        if (referenciaMeresAktiv) {
            TervRajzLabel.repaint();
        }
        frissitSoroltMinimapHover(evt);
        /*else if(allapot == 12) {
             Gorgeto.setLayout(null);
             
             PointerInfo a = MouseInfo.getPointerInfo();
            Point b = a.getLocation();
            SwingUtilities.convertPointFromScreen(b, Gorgeto);
            kep.setLocation(b.x, b.y);
             //TervRajzLabel.setIcon(null);
        }*/
    }//GEN-LAST:event_TervRajzLabelMouseMoved

    private void GorgetoKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_GorgetoKeyPressed
       
    }//GEN-LAST:event_GorgetoKeyPressed

    private void GorgetoMouseMoved(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_GorgetoMouseMoved
        if(kep.isVisible()) {
           
        }
    }//GEN-LAST:event_GorgetoMouseMoved

    private void GorgetoMouseWheelMoved(java.awt.event.MouseWheelEvent evt) {//GEN-FIRST:event_GorgetoMouseWheelMoved

    }//GEN-LAST:event_GorgetoMouseWheelMoved

    private void TervRajzLabelMouseWheelMoved(java.awt.event.MouseWheelEvent evt) {//GEN-FIRST:event_TervRajzLabelMouseWheelMoved
        TervRajz rajz = (TervRajz) TervRajzLabel;
        if (allapot == 63 && isAlaprajzMod() && alaprajzGyorsPozFalNezetElemId != 0) {
            evt.consume();
            int rot = evt.getWheelRotation();
            if (rot > 0) {
                alaprajzGyorsPozJeloloMeretPx = Math.max(8, alaprajzGyorsPozJeloloMeretPx - 2);
            } else if (rot < 0) {
                alaprajzGyorsPozJeloloMeretPx = Math.min(72, alaprajzGyorsPozJeloloMeretPx + 2);
            }
            frissitAlaprajziGyorsPozEloNezet();
            frissitAllapotUzenet("Alaprajzi pozicionálás: méret " + alaprajzGyorsPozJeloloMeretPx
                    + " px, kattintás = mentés.");
            return;
        }
        if(rajz.folyamatos == 3) {
            evt.consume();
            int rotation = evt.getWheelRotation();

            int aktualisAlap = isFalNezetMod() ? falNezetIkonAlapW(rajz) : Math.max(1, rajz.szelesseg);
            int ujErtek = aktualisAlap;
            if (rotation > 0) {
                // Lefelé görgetsz: kisebb alap ikonméret.
                ujErtek = aktualisAlap - 5;
            } else if (rotation < 0) {
                // Felfelé görgetsz: nagyobb alap ikonméret.
                ujErtek = aktualisAlap + 5;
            }
            ujErtek = Math.max(5, ujErtek);
            falNezetIkonSorolasEloAktiv = false;
            if (isFalNezetMod()) {
                falNezetIkonSzabadWLog = ujErtek;
                falNezetIkonSzabadHLog = ujErtek;
            }
            rajz.szelesseg = ujErtek;
            rajz.hosszusag = ujErtek;
            mentIkonMeretBeallitas(ujErtek);
            frissitAllapotUzenet("Ikon alapméret mentve: " + ujErtek + " px");
            TervRajzLabel.repaint();
        }
        else {
            JScrollBar verticalBar = Gorgeto.getVerticalScrollBar();
                    int újPozíció = verticalBar.getValue() + (evt.getWheelRotation() * (verticalBar.getUnitIncrement(1)+10));
                    verticalBar.setValue(újPozíció);
        }
    }//GEN-LAST:event_TervRajzLabelMouseWheelMoved

    private void mentRajzKepMeretAdatbazisba() {
        if (RajzId == null || RajzId.isEmpty() || EredetiW <= 0 || EredetiH <= 0) {
            return;
        }
        final String rajzIdLocal = RajzId;
        final int wLocal = EredetiW;
        final int hLocal = EredetiH;
        RAJZ_DB_EXECUTOR.execute(() -> {
            try {
                FoAblak.mysql.AdatAtir("rajzok", "kep_szelesseg", String.valueOf(wLocal), "WHERE id='" + rajzIdLocal + "'");
                FoAblak.mysql.AdatAtir("rajzok", "kep_magassag", String.valueOf(hLocal), "WHERE id='" + rajzIdLocal + "'");
            } catch (Exception ex) {
                logger.warning("Rajz kép méret mentés sikertelen: " + ex.getMessage());
            }
        });
    }

    private void feltoltMobilRajzElonezet() {
        if (RajzId == null || RajzId.isEmpty() || EredetiW <= 0 || EredetiH <= 0) {
            return;
        }
        final String rid = RajzId;
        final int w = EredetiW;
        final int h = EredetiH;
        final java.awt.Image base = EredetiIcon;
        final TervRajz rajz = (TervRajz) TervRajzLabel;
        new Thread(() -> {
            try {
                java.awt.image.BufferedImage bg = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = bg.createGraphics();
                g.setColor(java.awt.Color.WHITE);
                g.fillRect(0, 0, w, h);
                if (base != null) {
                    g.drawImage(base, 0, 0, w, h, null);
                }
                java.awt.image.BufferedImage hatter = rajz.exportHatterMegjelenitendoRaster();
                if (hatter != null) {
                    g.drawImage(hatter, 0, 0, w, h, null);
                }
                g.dispose();
                FoSzal.MobilePlanPreviewSync.uploadPlanPreview(bg, rid);
            } catch (Exception ex) {
                logger.warning("Mobil rajz előnézet összeállítás: " + ex.getMessage());
            }
        }, "mobile-plan-preview-sync").start();
    }

    private void szinkronizalMobilRajzIkonok() {
        String ikonBase = FoAblak.one_drive == null ? "" : FoAblak.one_drive.trim();
        if (ikonBase.isEmpty() || "Nincs".equalsIgnoreCase(ikonBase)) {
            return;
        }
        if (!ikonBase.endsWith("\\") && !ikonBase.endsWith("/")) {
            ikonBase = ikonBase + "\\";
        }
        final java.io.File iconDir = new java.io.File(ikonBase + "Kepek\\Villamos_icon");
        new Thread(() -> {
            int n = FoSzal.MobileIconSync.syncFolder(iconDir);
            if (n > 0) {
                logger.info("Mobil rajz ikon szinkron (tervező): " + n + " fájl");
            }
        }, "mobile-plan-icon-sync-tervezo").start();
    }

    static Image iconToImage(Icon icon) {
   if (icon instanceof ImageIcon) {
      return ((ImageIcon)icon).getImage();
   } 
   else {
      int w = icon.getIconWidth();
      int h = icon.getIconHeight();
      GraphicsEnvironment ge = 
        GraphicsEnvironment.getLocalGraphicsEnvironment();
      GraphicsDevice gd = ge.getDefaultScreenDevice();
      GraphicsConfiguration gc = gd.getDefaultConfiguration();
      BufferedImage image = gc.createCompatibleImage(w, h);
      Graphics2D g = image.createGraphics();
      icon.paintIcon(null, g, 0, 0);
      g.dispose();
      return image;
   }
 }

    public Image getScaledImage(Image srcImg, int w, int h){
        BufferedImage resizedImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = resizedImg.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(srcImg, 0, 0, w, h, null);
        g2.dispose();

        return resizedImg;
}
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        FoAblak.mdIFrameLebegore(this, EredetiBorder);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    public void Beill() {
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        //Termekek.remove(titlePane); 
        //Termekek.setBorder(eredeti);
        //Termekek.add(titlePane);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        if (isAlaprajzMod()) {
            aszinkronFrissitAlaprajzJelolok(this);
            TervRajzLabel.repaint();
        }
        FoAblak.repaint();
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel BezarBtn;
    public javax.swing.JScrollPane Gorgeto;
    private javax.swing.JLabel KivalasBtn;
    public javax.swing.JPanel MeretArany;
    public javax.swing.JLabel TervRajzLabel;
    public javax.swing.JLabel Txt;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JTextField maranyhossz;
    private javax.swing.JLabel allapotSavLabel;
    private javax.swing.JPanel falIkonPozicioSavHost;
    // End of variables declaration//GEN-END:variables
}
