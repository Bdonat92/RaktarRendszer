package FoSzal;

import AlkalmazottKezeles.KifizetesBejegyzes;
import Eszkozkezeles.SzerszamLista;
import Eszkozkezeles.UjGepjarmu;
import Eszkozkezeles.UjSzerszamKategoria;
import Eszkozkezeles.UjSzerszam;
import Eszkozkezeles.GepjarmuLista;
import AlkalmazottKezeles.LetiltasokKezeles;
import AlkalmazottKezeles.ElolegBejegyzes;
import RakarKezeles.RaktarAdatlapok;
import RajzKezeles.EszkozLista;
import AlkalmazottKezeles.SzabadsagBejegyzes;
import AlkalmazottKezeles.Hozzaferesek;
import AlkalmazottKezeles.AlkalmazottLista;
import AlkalmazottKezeles.Ujalkalmazott;
import RajzKezeles.RajzKivalaszt;
import RajzKezeles.UjEszkoz;
import MunkaKezeles.AnyagKalkulacio;
import MunkaKezeles.MunkaLista;
import MunkaKezeles.UjMunka;
import MunkaKezeles.MunkaDij;
import MunkaKezeles.UjNapiBejegyzes;
import MunkaKezeles.ArajanlatIras;
import MunkaKezeles.GeneralLista;
import MunkaKezeles.ujGeneral;
import MunkaKezeles.UjBeszallito;
import RajzKezeles.Tervezo;
import TermekKezeles.BeszArak;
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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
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
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JPanel;
import javax.swing.UIManager;
import org.apache.http.impl.client.DefaultHttpClient;
import org.flexdock.demos.util.DemoUtility;
import org.flexdock.docking.DockableFactory;
import org.flexdock.docking.DockingConstants;
import static org.flexdock.docking.DockingConstants.EAST_REGION;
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
import org.flexdock.perspective.actions.OpenPerspectiveAction;
import org.flexdock.perspective.persist.FilePersistenceHandler;
import org.flexdock.perspective.persist.PersistenceHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.table.JTableHeader;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreeCellRenderer;
import org.apache.maven.artifact.versioning.ComparableVersion;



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
    DefaultHttpClient httpclient;
    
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
    //String BelepettID = "0";
    
    int szel = 1110;
    int hossz = 801;
    
    
    public static String PERSPECTIVE_FILE = "PerspectiveRaktar12.data";
    private static final String MAIN_VIEW = "main.view1";
    private static final String ELEM_TAR = "elem_tar1";
    private static final String PROBLEM_VIEW = "problem";
    private static final String CONSOLE_VIEW = "console";
    public static View mainView = null;
    static PerspectiveManager mgr = null;
    final int[] currentTabIndex = { -1 };

    public static final String P4 = "p4";
    private static final String P5 = "p5";
    private static final String P6 = "p6";
    public static Container AtadoPanel = null;
    public static Container AtadoPanel2 = null;
    public static Container AtadoPanel3 = null;
    public String JelenlegiPerspektiva = "p4";
    CustomTabbedPaneUI Ablak = null;
    Kommunikacio Kommunikacio = null;
    private static int rowHeight = 24; // Alapértelmezett sor magasság
    JPopupMenu popupMenu = new JPopupMenu();
    
    public KezeloFelulet() {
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
            }
        });

        // "Összes lap bezárása" opció action listener-je
        closeAllItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ValtoAblak.removeAll();
            }
        });
        
        //BetoltAblak = KisAblak;
        if(verzio == null || verzio.equals("")) {
            verzio = "100.0.0";
        }
        ComparableVersion Hasznaltverzio = new ComparableVersion(verzio);
        ComparableVersion MinimumVerzio = new ComparableVersion(mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='verzio'"));
        
        if(MinimumVerzio.compareTo(Hasznaltverzio) > 0) {
            // Frissítés szükséges
            try {
                ProcessBuilder pb = new ProcessBuilder("java", "-jar", "Frissito.jar");
                pb.inheritIO();
                Process process = pb.start();

                // Várunk egy rövid ideig, hogy legyen ideje elindulni a frissítőnek
                Thread.sleep(1000); // 1 másodperc várakozás

                if (process.isAlive()) {
                    // Ha a frissítő folyamat él, kilépünk
                    System.exit(0);
                } else {
                    logger.log(Level.WARNING, "A frissítési folyamat nem fut, a program folytatódik.");
                }
            } catch (Exception ex) {
                logger.log(Level.WARNING, "Nem sikerült elindítani a frissítést.");
            }
        }
         try {//com.jtattoo.plaf.smart.smartl
            // Állítsd be a Synthetica Standard LAF-et
            //UIManager.setLookAndFeel("com.jtattoo.plaf.smart.SmartLookAndFeel");
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | UnsupportedLookAndFeelException ex) {
            logger.log(Level.WARNING, "Hiba a téma beállítása során.");
            ex.printStackTrace();
        }
         
        initComponents();
        Image img = new ImageIcon(getClass().getResource("/Kepek/Database.png")).getImage();
        this.setIconImage(img);
        AblakKozepre(this);
        FajlEllenorzes();
        ablakok.add(ValtoAblak);

        Atmeretez();
        if(AutoNagyAblak == 1) {
            this.dispose();
            this.setUndecorated(true);
            this.setAlwaysOnTop(true);
            this.setLocation(0, 0);
            TeljesAblakMeret(this);
            this.show();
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
        long kulonbseg = mai.getTime() - elozo.getTime();
        final long napok = (kulonbseg / (60 * 60 * 1000))/24;
        //new EnaploOfflineFajl();
        
        

        new SzerverPanel(this);
        //ElolegLeker();
       

        // setup the flexdock configuration
        configureDocking();

        // create out application frame
        SwingUtility.centerOnScreen(this);
        DemoUtility.setCloseOperation(this);
        // load the current layout state into the application frame
        DockingManager.restoreLayout();
        // now show the frame
        setContentPane(createContentPane());
        new OpenPerspectiveAction(P4);
        Kommunikacio = new Kommunikacio(this);
        mysql.AdatTorol("uzenetek", "");
    }
    
    public JPanel createContentPane() {
        JPanel contentPane = new BackgroundPanel("g:\\valalatadatbazis2~subversion\\RaktarRendszer\\src\\Kepek\\hatter2.png");
        contentPane.setLayout(new BorderLayout());
        contentPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        viewport.setOpaque(false);
        viewport.setBackground(new Color(0, 0, 0, 0)); // Átlátszó háttér
        contentPane.add(viewport, BorderLayout.CENTER);

        return contentPane;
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
        PerspectiveManager.setRestoreFloatingOnLoad(true);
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
        // remember to store on shutdown
        DockingManager.setAutoPersist(true);
    }


    private static class DemoPerspectiveFactory2 implements PerspectiveFactory {

        @Override
        public Perspective getPerspective(String persistentId) {
            logger.info("Getperspective betöltődik\r\n");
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
            sequence.add("Eszköz tár", ELEM_TAR, SOUTH_REGION, .6f);
            sequence.add("ALAP TÁR", MAIN_VIEW, WEST_REGION, .1f);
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
            if(MAIN_VIEW.equals(dockableId)) {
                
                return createMainView();
            }
            if(ELEM_TAR.equals(dockableId)) {
                return createView(ELEM_TAR, "Elem tár", "birdView001.png");
            }
            if("Eszköz tár".equals(dockableId)) {
                return createView("Eszköz tár", "Eszköz tár", "msgLog001.png");
            }
            if("ALAP TÁR".equals(dockableId)) {
                return createView("ALAP TÁR", "A", "birdView001.png");
            }
            if(PROBLEM_VIEW.equals(dockableId)) {
                return createView(PROBLEM_VIEW, "Problems", "problems001.png");
            }
            if(CONSOLE_VIEW.equals(dockableId)) {
                return createView(CONSOLE_VIEW, "Console", "console001.png");
            }
            return null;
        }
        
        public static View createMainView() {
            mainView = new View(MAIN_VIEW, null, null);
            mainView.setOpaque(false);
            mainView.setBackground(Color.RED);
            /*JPanel panel = new JPanel();
            panel.add(MozgatoFelulet);*/

            // 🔹 Engedélyezzük az automatikus méretezést, hogy ne takarja el semmi
           /* mainView.setTerritoryBlocked(CENTER_REGION, false);*/
            mainView.setTitlebar(null);
            // 🔹 Hozzáadjuk a tartalmat
            mainView.setContentPane(ValtoAblak);
            logger.info("Main view betöltődik\r\n");

            return mainView;
        }

        private View createView(String id, String text, String iconName) {
            logger.info("View betöltődik\r\n");
            View view = new View(id, text);
            //Dodajemy akcje close to tego view
            view.addAction(DockingConstants.CLOSE_ACTION);
            view.addAction(DockingConstants.PIN_ACTION);

            if(id.equals(ELEM_TAR)) {
                view.setContentPane(AtadoPanel);
                view.setMinimumSize(new Dimension(20, 20));
                view.setPreferredSize(new Dimension(20, 20));
                view.setMaximumSize(new Dimension(20, 20));
            }
            else if(id.equals("Eszköz tár")) {
                view.setContentPane(AtadoPanel2);
                
            }
            else if (id.equals("ALAP TÁR")) {
                view.setContentPane(AtadoPanel3);

                // 🔹 Fix méret beállítása
                view.setMinimumSize(new Dimension(5, 5));
                view.setPreferredSize(new Dimension(5, 5));
                view.setMaximumSize(new Dimension(5, 5));

                view.getViewProperties().setDockingEnabled(false); // Dokkolhatóság letiltása
                //view.getViewProperties().setFloatingEnabled(false); // Úszó mód letiltása


            }

            
            
            view.setOpaque(false);
            view.setBackground(new Color(0,0,0,0));
            /*Icon icon = ResourceManager.createIcon("org/flexdock/demos/view/" + iconName);
            view.setTabIcon(icon);*/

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
    
    public void AblakFrissit(String ablak, int Tipus) {
        for(int a = 0; a < TartalomTerulet.getAllFrames().length; a++) {
            logger.info("Ablak: " + TartalomTerulet.getAllFrames()[a].getName() + " - " + ablak + "\r\n");
            if(TartalomTerulet.getAllFrames()[a].getName().equals(ablak)) {
                java.lang.reflect.Method method = null;
                Object obj = TartalomTerulet.getAllFrames()[a];
                try {
                    method = obj.getClass().getMethod("AblakFrissit", int.class);
                } catch (SecurityException e) {
                      logger.log(Level.SEVERE, "Hiba történt", e);
                }
                catch (NoSuchMethodException e) {
                    logger.log(Level.SEVERE, "Hiba történt", e);
                }
                try {
                    method.invoke(obj,Tipus);
                } catch (IllegalArgumentException e) { 
                logger.log(Level.SEVERE, "Hiba történt", e);
                }
                catch (IllegalAccessException e) {  
                    logger.log(Level.SEVERE, "Hiba történt", e);
                }
                catch (InvocationTargetException ex) {  
                    Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex); 
                }
            }
            if (!Frissites) {
                Kommunikacio.UzenetKuldes("AblakFrissit;"+ablak+";"+Tipus);
            }
            Frissites = false;
        }
        
        for(int a = 0; a < ValtoAblak.getTabCount(); a++) {
            logger.info("Ablak: " + ValtoAblak.getComponentAt(a).getName() + " - " + ablak + "\r\n");
            if(ValtoAblak.getComponentAt(a).getName().equals(ablak)) {
                java.lang.reflect.Method method = null;
                Object obj = ValtoAblak.getComponentAt(a);
                try {
                    method = obj.getClass().getMethod("AblakFrissit", int.class);
                } catch (SecurityException e) {
                      logger.log(Level.SEVERE, "Hiba történt", e);
                }
                catch (NoSuchMethodException e) {
                    logger.log(Level.SEVERE, "Hiba történt", e);
                }
                try {
                    method.invoke(obj,Tipus);
                } catch (IllegalArgumentException e) { 
                logger.log(Level.SEVERE, "Hiba történt", e);
                }
                catch (IllegalAccessException e) {  
                    logger.log(Level.SEVERE, "Hiba történt", e);
                }
                catch (InvocationTargetException ex) {  
                    Logger.getLogger(KezeloFelulet.class.getName()).log(Level.SEVERE, null, ex); 
                }
            }
        }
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
        is.close();
        os.close();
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
        //hatter_img.setLocation(-80, -160); //1920x1080
        hatter_img.setLocation(((1920-dim.width)+80)*(-1), ((1080-dim.height)+160)*(-1)); //1360*1024
        //hatter_img.setLocation(-640, -216); //1360*1024
        MozgatoFelulet.setSize(x,y);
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
        hatter_img = new javax.swing.JLabel();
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
        jMenu9 = new javax.swing.JMenu();
        ArajanlatIrMenu = new javax.swing.JMenuItem();
        RajzKiolvasBtn = new javax.swing.JMenuItem();
        jMenu7 = new javax.swing.JMenu();
        AnyagK = new javax.swing.JMenuItem();
        RendelesKMenu = new javax.swing.JMenuItem();
        RendelesKMenu1 = new javax.swing.JMenuItem();
        RendelesKMenu2 = new javax.swing.JMenuItem();
        KiadasKMenu = new javax.swing.JMenuItem();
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

        hatter_img.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hatter2.png"))); // NOI18N
        MozgatoFelulet.add(hatter_img);
        hatter_img.setBounds(-890, -475, 2120, 1240);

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

        jMenu9.setForeground(new java.awt.Color(83, 73, 67));
        jMenu9.setText("Árajánlat");
        jMenu9.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        ArajanlatIrMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        ArajanlatIrMenu.setForeground(new java.awt.Color(62, 101, 128));
        ArajanlatIrMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/zone_money.png"))); // NOI18N
        ArajanlatIrMenu.setText("Árajánlat írása");
        ArajanlatIrMenu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ArajanlatIrMenuActionPerformed(evt);
            }
        });
        jMenu9.add(ArajanlatIrMenu);

        RajzKiolvasBtn.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RajzKiolvasBtn.setForeground(new java.awt.Color(62, 101, 128));
        RajzKiolvasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Clipboard.png"))); // NOI18N
        RajzKiolvasBtn.setText("Rajz olvasó");
        RajzKiolvasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RajzKiolvasBtnActionPerformed(evt);
            }
        });
        jMenu9.add(RajzKiolvasBtn);

        MenuSav.add(jMenu9);

        jMenu7.setForeground(new java.awt.Color(83, 73, 67));
        jMenu7.setText("Kalkuláció");
        jMenu7.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N

        AnyagK.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        AnyagK.setForeground(new java.awt.Color(62, 101, 128));
        AnyagK.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        AnyagK.setText("Anyag kalkuláció");
        AnyagK.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AnyagKActionPerformed(evt);
            }
        });
        jMenu7.add(AnyagK);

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

        RendelesKMenu1.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RendelesKMenu1.setForeground(new java.awt.Color(62, 101, 128));
        RendelesKMenu1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        RendelesKMenu1.setText("Anyag egység árak");
        RendelesKMenu1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RendelesKMenu1ActionPerformed(evt);
            }
        });
        jMenu7.add(RendelesKMenu1);

        RendelesKMenu2.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        RendelesKMenu2.setForeground(new java.awt.Color(62, 101, 128));
        RendelesKMenu2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        RendelesKMenu2.setText("Munkadíj egység árak");
        RendelesKMenu2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RendelesKMenu2ActionPerformed(evt);
            }
        });
        jMenu7.add(RendelesKMenu2);

        KiadasKMenu.setFont(new java.awt.Font("Calibri Light", 1, BetuMeret));
        KiadasKMenu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Mobile-phone.png"))); // NOI18N
        KiadasKMenu.setText("Kiadás kalkuláció / Hamarossan /");
        KiadasKMenu.setEnabled(false);
        jMenu7.add(KiadasKMenu);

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
            hatter_img.setLocation(-890, -490);
            AblakKozepre(this);
            MozgatoFelulet.setSize(szel,hossz-51);
            TartalomTerulet.setSize(szel-16,hossz-76);
            ValtoAblak.setSize(szel-14,ValtoAblak.getHeight());
            this.show();
        }
    }//GEN-LAST:event_TeljesKepernyoActionPerformed

    private void KilepesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_KilepesActionPerformed
        //new Kilepes(this,true).setVisible(true);
        KilepesBelso KilepesBelso = new KilepesBelso(this);
        DockingManager.registerDockable(KilepesBelso);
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
        KilepesBelso KilepesBelso = new KilepesBelso(this);
        DockingManager.registerDockable(KilepesBelso);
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

    private void AnyagKActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AnyagKActionPerformed
        AnyagKalkulacio AnyagKalkulacio = new AnyagKalkulacio(this);
        AnyagKalkulacio.show();
    }//GEN-LAST:event_AnyagKActionPerformed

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

    private void RendelesKMenu1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RendelesKMenu1ActionPerformed
        BeszArak BeszArak = new BeszArak(this);
        BeszArak.show();
    }//GEN-LAST:event_RendelesKMenu1ActionPerformed

    private void formComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_formComponentResized
        Atmeretez();
    }//GEN-LAST:event_formComponentResized

    private void RendelesKMenu2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RendelesKMenu2ActionPerformed
        MunkaDij MunkaDijKalk = new MunkaDij(this);
        MunkaDijKalk.show();
    }//GEN-LAST:event_RendelesKMenu2ActionPerformed

    private void ujGeneralMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujGeneralMenuActionPerformed
        ujGeneral ujGeneral = new ujGeneral(this);
        ujGeneral.show();
    }//GEN-LAST:event_ujGeneralMenuActionPerformed

    private void GeneralMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_GeneralMenuActionPerformed
        GeneralLista GeneralLista = new GeneralLista(this);
        GeneralLista.show();
    }//GEN-LAST:event_GeneralMenuActionPerformed

    private void ArajanlatIrMenuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ArajanlatIrMenuActionPerformed
        ArajanlatIras ArajanlatIras = new ArajanlatIras(this);
        ArajanlatIras.show();
    }//GEN-LAST:event_ArajanlatIrMenuActionPerformed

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
        ValtozottValtoAblak();
    }//GEN-LAST:event_ValtoAblakStateChanged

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
        ComparableVersion Hasznaltverzio = new ComparableVersion(verzio);
        ComparableVersion MinimumVerzio = new ComparableVersion(mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='verzio'"));
        
        if(MinimumVerzio.compareTo(Hasznaltverzio) > 0) {
            // Frissítés szükséges
            try {
                ProcessBuilder pb = new ProcessBuilder("java", "-jar", "Frissito.jar");
                pb.inheritIO();
                Process process = pb.start();

                // Várunk egy rövid ideig, hogy legyen ideje elindulni a frissítőnek
                Thread.sleep(1000); // 1 másodperc várakozás

                if (process.isAlive()) {
                    // Ha a frissítő folyamat él, kilépünk
                    System.exit(0);
                } else {
                    logger.log(Level.WARNING, "A frissítési folyamat nem fut, a program folytatódik.");
                }
            } catch (Exception ex) {
                logger.log(Level.WARNING, "Nem sikerült elindítani a frissítést.");
            }
        }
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
    private void showPopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    currentTabIndex[0] = ValtoAblak.indexAtLocation(e.getX(), e.getY());
                    if (currentTabIndex[0] != -1) {
                        popupMenu.show(ValtoAblak, e.getX(), e.getY());
                    }
                }
            }
    public void ValtozottValtoAblak() {
                int selectedIndex = ValtoAblak.getSelectedIndex();
                if (selectedIndex != -1) {
                    String selectedTitle = ValtoAblak.getTitleAt(selectedIndex);
                    logger.info("Aktuális fül: " + selectedTitle);

                    if ("Rajz olvasó".equals(selectedTitle) && !JelenlegiPerspektiva.equals("p5")) {
                        Component component = ValtoAblak.getComponentAt(selectedIndex);
                       Tervezo ablak = (Tervezo) component;
                        if(ablak.Tabla != null && ablak.EszkozTarAblak != null && ablak.RajzAlapTarAblak != null) {
                            
                            JelenlegiPerspektiva = "p5";
                            
                            viewport.setBounds(0, 0, viewport.getBounds().width-40,viewport.getBounds().height);
                            AtadoPanel  = ablak.Tabla.getContentPane();
                            AtadoPanel2 = ablak.EszkozTarAblak.getContentPane();
                            AtadoPanel3 = ablak.RajzAlapTarAblak.getContentPane();
                            PerspectiveManager.getInstance().loadPerspective("p5");
                            // Itt írd meg, hogy mit kell tenni, ha a "Rajz olvasó" fül van kiválasztva
                        }
                    } else if(!selectedTitle.equals("Rajz olvasó") && !selectedTitle.equals("Táblázat") && !JelenlegiPerspektiva.equals("p4")) {
                        
                        PerspectiveManager.getInstance().loadPerspective("p4");
                        viewport.setBounds(0, 0, viewport.getBounds().width+40,viewport.getBounds().height);
                        JelenlegiPerspektiva = "p4";
                        // Itt írd meg, hogy mit kell tenni, ha másik fül van kiválasztva
                    }
                }
    }
    
    public void Atmeretez() {
        int x = this.getWidth();
        int y = this.getHeight();
        //logger.info("LEFUTÁTMÉRETEZ\r\n");
        //this.setSize(x, y);
        hatter_img.setLocation(-80, -205); //1920x1080
        viewport.setBounds(0, 0, x-20,y-60); // Ugyanolyan méret, mint a háttér
        //hatter_img.setLocation(((1920-x)+80)*(-1), (((1080-y)+160)*(-1))-15); //1360*1024
        //hatter_img.setLocation(-640, -216); //1360*1024
        MozgatoFelulet.setSize(x,y);
        if(!TeljesKepernyo.getState()) {
            TartalomTerulet.setSize(x-16,y-60);
        }
        ValtoAblak.setSize(x-14,y-87);
        INFOTXT.setLocation(5, y-83);
        ValtoAblak.repaint();
    }

    public static void main(String args[]) {
        System.setProperty("user.timezone", "Europe/Budapest");
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Budapest"));
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                //if(System.getProperty("user.name").equals(RaktarGepNev)) {
                    KezeloFelulet Ablak1 = new KezeloFelulet();
                    KepernyoZarAblak = new KepernyoZar(Ablak1, 1, "");
                    KepernyoZarAblak.setVisible(true);
                    new InaktivKileptetes(Ablak1);
                /*}
                else {
                    Betolto Betolt = new Betolto();
                    Betolt.setVisible(true);
                }*/
            }
        });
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
        jMenu9.setVisible(false);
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
        jMenu9.setVisible(true);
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
    private javax.swing.JMenuItem AnyagK;
    private javax.swing.JMenuItem AnyagVisszaIrMenu;
    private javax.swing.JMenuItem ArajanlatIrMenu;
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
    private javax.swing.JMenuItem KiadasKMenu;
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
    private javax.swing.JMenuItem RaktarAdatlapokMenu4;
    private javax.swing.JMenuItem RaktariGepBeMenu;
    private javax.swing.JMenuItem RendelesKMenu;
    private javax.swing.JMenuItem RendelesKMenu1;
    private javax.swing.JMenuItem RendelesKMenu2;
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
    public javax.swing.JLabel hatter_img;
    private javax.swing.JMenu jMenu10;
    private javax.swing.JMenu jMenu11;
    private javax.swing.JMenu jMenu2;
    private javax.swing.JMenu jMenu3;
    private javax.swing.JMenu jMenu4;
    private javax.swing.JMenu jMenu5;
    private javax.swing.JMenu jMenu6;
    private javax.swing.JMenu jMenu7;
    private javax.swing.JMenu jMenu8;
    private javax.swing.JMenu jMenu9;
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
