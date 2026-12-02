package Arfigyelo;

import Arfigyelo.ArfigyeloTarolo.ArSor;
import Arfigyelo.ArfigyeloTarolo.Csoport;
import Arfigyelo.ArfigyeloTarolo.KatalogusKat;
import Arfigyelo.ArfigyeloTarolo.PdfImportEredmeny;
import Arfigyelo.ArfigyeloTarolo.PdfTetel;
import Arfigyelo.ArfigyeloTarolo.RendelesTetel;
import Arfigyelo.ArfigyeloTarolo.RogzitettTetel;
import Arfigyelo.ArfigyeloTarolo.TermekSor;
import Arfigyelo.ArfigyeloTarolo.Webshop;
import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.io.File;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EventObject;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.border.EmptyBorder;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import javax.swing.JFileChooser;
import ui.theme.AppTheme;

/**
 * Figyelt termékcsoportok árainak összevetése. A kategóriák a táblában nyithatók / zárhatók,
 * a lekérés a termékhez rögzített webshop-linket nyitja meg.
 */
public class ArfigyeloAblak extends javax.swing.JInternalFrame {

    private static final Color OLCSÓBB = new Color(214, 240, 220);
    private static final Color DRÁGÁBB = new Color(252, 226, 226);
    private static final Color LEGJOBB = new Color(186, 224, 196);
    private static final Color ZEBRA = new Color(248, 250, 252);
    private static final Color KATEGORIA_HATTER = new Color(228, 234, 242);
    private static final Color KATEGORIA_ACCENT = new Color(70, 110, 160);
    private static final Color KARTA_SZEGELY = new Color(210, 218, 228);
    private static final Color BADGE_LEGJOBB = new Color(24, 120, 70);
    private static final Color BADGE_OLCSOBB = new Color(40, 130, 90);
    private static final Color BADGE_DRAGABB = new Color(170, 55, 55);
    /** Rendelésen lévő tétel Kosár / Kosárban jelölése. */
    private static final Color KOSARBAN_SZOVEG = new Color(0, 105, 70);
    private static final Color KOSARBAN_GOMB_HATTER = new Color(190, 235, 210);
    private static final DecimalFormat PENZ = penzFormatum();

    private final KezeloFelulet foAblak;
    private final ArfigyeloTarolo tarolo;
    private final JTextField kereses = new JTextField(22);
    private final JCheckBox csakOlcsobb = new JCheckBox("Csak ahol máshol olcsóbb");
    private final JComboBox<EgysegMegjelenites> egysegValaszto = new JComboBox<>(EgysegMegjelenites.values());
    private final JLabel osszegzes = new JLabel(" ");
    private final JLabel allapot = new JLabel(" ");
    /** Visimpex kosárösszeg (GetKosarSumma) — a program forrásigazsága, nem a böngésző Vue. */
    private final JLabel visimpexKosarOsszeg = new JLabel(" ");
    private final JLabel automataIdozito = new JLabel(" ");
    private final JButton lekerGomb = new JButton("Árak lekérése");
    private final JButton ellenorzesGomb = new JButton("Ellenőrzés");
    private List<EllenorzesNaplo> utolsoEllenorzes = List.of();
    private List<ArValtozas> utolsoArValtozasok = List.of();
    private JDialog ellenorzo;
    private JDialog arValtozasAblak;
    private Timer automataOra;
    private boolean automataLekeresInditva;
    private final DefaultTableModel arModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            if (row < 0 || row >= tablaSorok.size() || tablaSorok.get(row).kategoria) {
                return false;
            }
            int oszlopDb = getColumnCount();
            if (column == 1) {
                return true;
            }
            return column >= 3 && column < oszlopDb - 2;
        }

        @Override
        public void setValueAt(Object ertek, int row, int column) {
            if (column == 1 && row >= 0 && row < tablaSorok.size() && !tablaSorok.get(row).kategoria
                    && ertek instanceof EgysegMegjelenites mod) {
                TermekSor termek = tablaSorok.get(row).termek;
                if (termek != null) {
                    termekEgyseg.put(termek.id, mod);
                    SwingUtilities.invokeLater(() -> tablaUjra());
                    return;
                }
            }
            super.setValueAt(ertek, row, column);
        }
    };
    private Timer boltSzerkesztesKeslelteto;
    /** Tábla-koordinátájú kattintás: a szerkesztő ebből találja ki, − / mező / + / Karton / Kosár volt-e. */
    private Point boltSzerkesztesKattintasPont;
    /**
     * Bolti cellánál az első kattintás késleltetve indít szerkesztőt,
     * így a dupla kattintás eléri a táblát (párosítás), nem nyeli el az editor.
     */
    private final JTable arTabla = new JTable(arModel) {
        @Override
        public boolean editCellAt(int row, int column, EventObject e) {
            if (e instanceof MouseEvent me && SwingUtilities.isLeftMouseButton(me)) {
                int modellOszlop = convertColumnIndexToModel(column);
                boolean boltOszlop = modellOszlop >= ELSO_BOLT_OSZLOP
                        && modellOszlop < getColumnCount() - 2;
                if (boltOszlop && me.getClickCount() >= 2) {
                    boltSzerkesztesKesleltetesTorlese();
                    boltSzerkesztesKattintasPont = null;
                    return false;
                }
                if (boltOszlop && me.getClickCount() == 1) {
                    // Rövid késleltetés: dupla kattintás (párosítás) még elválik, de a mező gyorsan szerkeszthető.
                    boltSzerkesztesKesleltetesTorlese();
                    final int r = row;
                    final int c = column;
                    final Point pont = me.getPoint();
                    boltSzerkesztesKeslelteto = new Timer(90, ev -> {
                        if (isShowing() && r >= 0 && r < getRowCount()) {
                            ArfigyeloAblak.this.arTablaEditAzonnal(r, c, pont);
                        }
                    });
                    boltSzerkesztesKeslelteto.setRepeats(false);
                    boltSzerkesztesKeslelteto.start();
                    return false;
                }
            }
            return super.editCellAt(row, column, e);
        }

        /** Csak a terméknév-cella kapjon kijelölés-háttért, ne az egész sor. */
        @Override
        public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
            Object value = getValueAt(row, column);
            boolean isSelected = false;
            boolean hasFocus = false;
            if (!isPaintingForPrint()) {
                boolean cellSelected = isCellSelected(row, column);
                boolean nevOszlop = convertColumnIndexToModel(column) == 0;
                isSelected = cellSelected && nevOszlop;
                boolean rowIsLead = getSelectionModel().getLeadSelectionIndex() == row;
                boolean colIsLead = getColumnModel().getSelectionModel().getLeadSelectionIndex() == column;
                hasFocus = nevOszlop && rowIsLead && colIsLead && isFocusOwner();
            }
            return renderer.getTableCellRendererComponent(this, value, isSelected, hasFocus, row, column);
        }
    };
    private final DefaultTableModel rendelesModel = new DefaultTableModel(
            new Object[]{"Termék", "Bolt", "Cikkszám", "Nettó", "Egység", "Mennyiség", "Állapot", "Megjegyzés"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 4 || column == 5;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            if (columnIndex == 5) {
                return Double.class;
            }
            if (columnIndex == 4) {
                return EgysegMegjelenites.class;
            }
            return Object.class;
        }
    };
    private final JTable rendelesTabla = new JTable(rendelesModel);
    private static final int RENDELES_NETTO_OSZLOP = 3;
    private static final int RENDELES_EGYSEG_OSZLOP = 4;
    private static final int RENDELES_MENNYISEG_OSZLOP = 5;
    private JTabbedPane foFul;
    private Timer kosarPollOra;
    private boolean kosarMuvelesFut;
    private final Map<Integer, ShopKosarKliens> cacheKosarKliensek = new HashMap<>();
    private List<RendelesTetel> rendelesSorok = new ArrayList<>();
    private final DefaultTableModel shopModel = new DefaultTableModel(new Object[]{"Név", "Belépés", "Aktív", "Webcím"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable shopTabla = new JTable(shopModel);
    private final JTextField shopNev = new JTextField();
    private final JTextField shopUrl = new JTextField();
    private final JTextField shopKereso = new JTextField();
    private final JCheckBox shopBelep = new JCheckBox("Ehhez a bolthoz be kell jelentkezni");
    private final JTextField shopLogin = new JTextField();
    private final JTextField shopUserMezo = new JTextField("email");
    private final JTextField shopJelszoMezo = new JTextField("password");
    private final JTextField shopUser = new JTextField();
    private final JPasswordField shopJelszo = new JPasswordField();
    private final JCheckBox shopAktiv = new JCheckBox("Aktív, szerepel az ártáblában", true);
    private final JTextField shopMegjegyzes = new JTextField();
    private final JLabel jelszoAllapot = new JLabel(" ");
    private final List<JTextField> belepesMezok = List.of(shopLogin, shopUserMezo, shopJelszoMezo, shopUser);

    private List<Webshop> shopok = List.of();
    private List<Csoport> csoportok = List.of();
    private List<TermekSor> osszes = List.of();
    private List<TablaSor> tablaSorok = new ArrayList<>();
    private final Map<String, ArSor> arak = new HashMap<>();
    private final Map<Integer, List<TermekSor>> termekekKatSzerint = new HashMap<>();
    private final Map<Integer, EgysegMegjelenites> termekEgyseg = new HashMap<>();
    private final Map<String, Double> rendelesMennyiseg = new HashMap<>();
    /** Rendelés sor egysége (Darab/Doboz), kulcs: termekId:webshopId. */
    private final Map<String, EgysegMegjelenites> rendelesEgyseg = new HashMap<>();
    private boolean rendelesTablaNema;
    private final java.util.Set<String> kinyitottCsoportok = new java.util.HashSet<>();
    private DefaultMutableTreeNode figyeltGyoker = new DefaultMutableTreeNode("Figyelt csoportok");
    private Webshop szerkesztett;
    private boolean lekeresFut;
    private static final int ELSO_BOLT_OSZLOP = 3;
    /** Terméksor: árkártya + badge + mennyiség/Kosár — AppTheme 28px-e ezt összenyomná. */
    private static final int TERMEK_SOR_MAGASSAG = 112;
    private static final int QTY_GOMB_MERET = 30;
    private static final int QTY_MEZO_SZELES = 54;
    private static final int QTY_MEZO_MAGAS = 30;
    private static final int AKCIO_GOMB_MAGAS = 28;
    private static final int KATEGORIA_SOR_MAGASSAG = 34;

    public static void megnyit(KezeloFelulet fo) {
        javax.swing.JTabbedPane lapok = KezeloFelulet.ValtoAblak;
        if (lapok != null) {
            for (int i = 0; i < lapok.getTabCount(); i++) {
                if (lapok.getComponentAt(i) instanceof ArfigyeloAblak) {
                    lapok.setSelectedIndex(i);
                    return;
                }
            }
        }
        new ArfigyeloAblak(fo);
    }

    public ArfigyeloAblak(KezeloFelulet foAblak) {
        super("Árfigyelő", true, true, true, true);
        this.foAblak = foAblak;
        this.tarolo = new ArfigyeloTarolo(foAblak.mysql);
        setSize(1280, 760);
        setLocation(40, 24);
        java.net.URL ikon = getClass().getResource("/Kepek/Menu/zone_money.png");
        if (ikon != null) {
            setFrameIcon(new javax.swing.ImageIcon(ikon));
        }
        setLayout(new BorderLayout());
        foFul = new JTabbedPane();
        foFul.addTab("Összehasonlítás", osszehasonlitas());
        foFul.addTab("Rendelés", rendeles());
        foFul.addTab("Webshopok és belépés", webshopok());
        foFul.addChangeListener(this::rendelesFulValtozott);
        add(foFul, BorderLayout.CENTER);
        shopBelep.addActionListener(e -> belepesMezokAllapot());
        belepesMezokAllapot();
        AppTheme.styleFrameTree(this);
        AppTheme.makeInternalFrameFrameless(this);
        // AppTheme minden JTable-t 28 px-re állít; a bolti celláknak magasabb sor kell.
        arTabla.setRowHeight(TERMEK_SOR_MAGASSAG);
        setBorder(BorderFactory.createEmptyBorder());
        if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
            KezeloFelulet.ValtoAblak.setVisible(true);
        }
        KezeloFelulet.ValtoAblak.addTab(getTitle(), this);
        KezeloFelulet.ValtoAblak.setSelectedIndex(KezeloFelulet.ValtoAblak.getTabCount() - 1);
        foAblak.repaint();
        addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                if (automataOra != null) {
                    automataOra.stop();
                }
                if (kosarPollOra != null) {
                    kosarPollOra.stop();
                }
            }
        });
        try {
            tarolo.ensureSchema();
            tarolo.ensureKezdoCsoport();
            shopokBetolt();
            kategoriaFaBetolt();
            termekekBetolt();
            rendelesTablaBetolt();
            automataOraIndit();
            kosarPollOraIndit();
        } catch (SQLException ex) {
            allapot.setText("Az árfigyelő táblái nem érhetők el: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Az adatbázis nem elérhető, az árfigyelő üresen nyílt meg.\n" + ex.getMessage(),
                    "Árfigyelő", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JPanel osszehasonlitas() {
        JPanel oldal = new JPanel(new BorderLayout(0, 8));
        oldal.setBorder(new EmptyBorder(8, 8, 8, 8));
        oldal.add(eszkozsav(), BorderLayout.NORTH);

        arTabla.putClientProperty("AppTheme.rowHeight", TERMEK_SOR_MAGASSAG);
        arTabla.setRowHeight(TERMEK_SOR_MAGASSAG);
        arTabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        arTabla.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        arTabla.setAutoCreateRowSorter(false);
        // Csak az Árfigyelő összehasonlítás táblája: puha, kevésbé „excel” rács.
        arTabla.setShowVerticalLines(false);
        arTabla.setShowHorizontalLines(true);
        arTabla.setGridColor(new Color(230, 234, 240));
        arTabla.setIntercellSpacing(new Dimension(8, 4));
        arTabla.setBackground(Color.WHITE);
        if (arTabla.getTableHeader() != null) {
            arTabla.getTableHeader().setPreferredSize(new Dimension(10, 36));
            arTabla.getTableHeader().setFont(arTabla.getTableHeader().getFont().deriveFont(Font.BOLD, 13f));
        }
        arTabla.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                arTablaPopup(e);
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() >= 2) {
                    boltSzerkesztesKesleltetesTorlese();
                    tablaSzerkesztesLeallit();
                    int sor = arTabla.rowAtPoint(e.getPoint());
                    int oszlop = arTabla.columnAtPoint(e.getPoint());
                    kapcsolatSzerkesztes(sor, oszlop);
                }
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                arTablaPopup(e);
            }

            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                int sor = arTabla.rowAtPoint(e.getPoint());
                int oszlop = arTabla.columnAtPoint(e.getPoint());
                if (e.getClickCount() == 1 && oszlop == 0) {
                    kategoriaSorKattintas(sor);
                }
            }
        });
        JScrollPane tablaGorgeto = new JScrollPane(arTabla);
        JPanel kozep = new JPanel(new BorderLayout(0, 6));
        kozep.add(magyarazat(), BorderLayout.NORTH);
        kozep.add(tablaGorgeto, BorderLayout.CENTER);
        oldal.add(kozep, BorderLayout.CENTER);
        return oldal;
    }

    private JPanel rendeles() {
        JPanel oldal = new JPanel(new BorderLayout(0, 8));
        oldal.setBorder(new EmptyBorder(8, 8, 8, 8));
        JLabel leiras = new JLabel("<html>A Kosár gomb az összehasonlításban ide teszi a tételt (nem vált fület). "
                + "Egység: <b>Darab</b> vagy <b>Doboz</b>. Mennyiség módosítás a shop kosarat is frissíti, ha már kosárban van. "
                + "<b>Kosárba</b> küldi a kijelölteket a webshop kosárba (BaloBau / Koelner / Visimpex).</html>");
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton kosarba = new JButton("Kosárba");
        JButton torles = new JButton("Törlés");
        JButton frissit = new JButton("Kosár frissítése");
        JButton ajanlatPdf = new JButton("Ajánlat PDF");
        JButton visimpexDiag = new JButton("Visimpex diag");
        JButton visimpexKosar = new JButton("Visimpex kosár");
        JButton visimpexFrissito = new JButton("Visimpex frissítő");
        ajanlatPdf.setToolTipText("Árajánlatkérő PDF a rendelés tételeiből (Borota fejléc).");
        visimpexDiag.setToolTipText(
                "Kézi webshop vs távoli kosárba rakás ellenőrzőpontjai (GetKosar / Summa / frissítő).");
        visimpexKosar.setToolTipText(
                "Elsődleges Visimpex kosár: tételek, nettó/bruttó, sor törlés, ürítés — a program API-jából.");
        visimpexFrissito.setToolTipText(
                "Opcionális (csak PC böngésző): Tampermonkey script a nyitott visimpex.hu laphoz. "
                        + "A munkához nem kell — használd a „Visimpex kosár” gombot.");
        kosarba.addActionListener(e -> rendelesKosarba());
        torles.addActionListener(e -> rendelesTorles());
        frissit.addActionListener(e -> rendelesKosarFrissit(true));
        ajanlatPdf.addActionListener(e -> ajanlatPdfExport());
        visimpexDiag.addActionListener(e -> visimpexKosarDiagnosztika());
        visimpexKosar.addActionListener(e -> visimpexKosarAblak());
        visimpexFrissito.addActionListener(e -> visimpexFrissitoTelepites());
        gombok.add(kosarba);
        gombok.add(torles);
        gombok.add(frissit);
        gombok.add(ajanlatPdf);
        gombok.add(visimpexKosar);
        gombok.add(visimpexDiag);
        gombok.add(visimpexFrissito);
        VisimpexKosarFrissitoJelzo.get().start();
        visimpexKosarOsszeg.setFont(visimpexKosarOsszeg.getFont().deriveFont(Font.BOLD, 13f));
        visimpexKosarOsszeg.setBorder(new EmptyBorder(4, 2, 0, 2));
        visimpexKosarOsszeg.setText("Visimpex kosár: — (Kosárba / Visimpex kosár után a program nettó–bruttója)");
        JPanel fejGombok = new JPanel(new BorderLayout(0, 2));
        fejGombok.add(gombok, BorderLayout.NORTH);
        fejGombok.add(visimpexKosarOsszeg, BorderLayout.SOUTH);
        JPanel fej = new JPanel(new BorderLayout(0, 6));
        fej.add(leiras, BorderLayout.CENTER);
        fej.add(fejGombok, BorderLayout.SOUTH);
        rendelesTabla.setRowHeight(26);
        rendelesTabla.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JComboBox<EgysegMegjelenites> egysegSzerkeszto = new JComboBox<>(new EgysegMegjelenites[]{
            EgysegMegjelenites.DARAB, EgysegMegjelenites.DOBOZ
        });
        rendelesTabla.setDefaultEditor(EgysegMegjelenites.class, new DefaultCellEditor(egysegSzerkeszto));
        rendelesTabla.getModel().addTableModelListener(e -> {
            if (rendelesTablaNema || e.getType() != javax.swing.event.TableModelEvent.UPDATE) {
                return;
            }
            if (e.getColumn() == RENDELES_EGYSEG_OSZLOP) {
                rendelesEgysegMent(e.getFirstRow());
            } else if (e.getColumn() == RENDELES_MENNYISEG_OSZLOP) {
                rendelesMennyisegMent(e.getFirstRow());
            }
        });
        oldal.add(fej, BorderLayout.NORTH);
        oldal.add(new JScrollPane(rendelesTabla), BorderLayout.CENTER);
        return oldal;
    }

    private void arTablaPopup(java.awt.event.MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        int nezetSor = arTabla.rowAtPoint(e.getPoint());
        int nezetOszlop = arTabla.columnAtPoint(e.getPoint());
        if (nezetSor < 0 || nezetOszlop < 0) {
            return;
        }
        if (!arTabla.isRowSelected(nezetSor)) {
            arTabla.setRowSelectionInterval(nezetSor, nezetSor);
        }
        arTabla.setColumnSelectionInterval(nezetOszlop, nezetOszlop);
        int modellOszlop = arTabla.convertColumnIndexToModel(nezetOszlop);
        List<Webshop> aktiv = aktivShopok();
        int shopIndex = modellOszlop - ELSO_BOLT_OSZLOP;
        if (shopIndex < 0 || shopIndex >= aktiv.size()) {
            return;
        }
        if (termekASorbol(arTabla.convertRowIndexToModel(nezetSor)) == null) {
            return;
        }
        JPopupMenu menu = new JPopupMenu();
        JMenuItem parositas = new JMenuItem("Párosítás");
        int sor = nezetSor;
        int oszlop = nezetOszlop;
        parositas.addActionListener(ev -> kapcsolatSzerkesztes(sor, oszlop));
        menu.add(parositas);
        menu.show(arTabla, e.getX(), e.getY());
    }

    private void rendeleshezAd(TermekSor termek, Webshop shop, double mennyiseg) {
        if (termek == null || shop == null) {
            return;
        }
        if (!ShopKosarKliens.tamogatott(shop)) {
            JOptionPane.showMessageDialog(this,
                    "Ehhez a bolthoz nincs kosár támogatás (BaloBau, Koelner, Visimpex).",
                    "Rendelés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (ArfigyeloTarolo.pdfForras(shop)) {
            JOptionPane.showMessageDialog(this, "PDF árlista forráshoz nincs webes kosár.",
                    "Rendelés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ArSor ar = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
        if (ar == null || !ar.jovahagyva || ar.netto == null) {
            JOptionPane.showMessageDialog(this,
                    "Előbb párosítsd és hagyd jóvá az árat (dupla kattintás → Párosítás).",
                    "Rendelés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String belso = szoveg(ar.belsoId);
        String cikk = szoveg(elsoNemUres(ar.boltCikkszam, ar.cikkszam));
        if (belso.isBlank() && cikk.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "A párosításból hiányzik a bolti azonosító / cikkszám.",
                    "Rendelés", JOptionPane.WARNING_MESSAGE);
            return;
        }
        double megjelenitett = mennyiseg > 0 ? mennyiseg : 1;
        EgysegMegjelenites mod = rendelesModTermekhez(termek, shop.id);
        // Helyi DB darabban tárol; Visimpex/Koelner kosárba csomag (doboz) megy.
        double boltDarab = boltMennyisegDarabban(termek, megjelenitett, mod);
        String kulcs = mennyisegKulcs(termek.id, shop.id);
        try {
            RendelesTetel meglevo = rendelesTetel(termek.id, shop.id);
            if (meglevo == null) {
                // Lehet, hogy a lista még nem friss; DB-ből is nézzük.
                rendelesTablaBetolt();
                meglevo = rendelesTetel(termek.id, shop.id);
            }
            if (meglevo != null) {
                tarolo.frissitRendelesMennyiseg(termek.id, shop.id, boltDarab);
                meglevo.mennyiseg = boltDarab;
                meglevo.belsoId = belso.isBlank() ? meglevo.belsoId : belso;
                meglevo.boltCikkszam = cikk.isBlank() ? meglevo.boltCikkszam : cikk;
                meglevo.netto = ar.netto;
                rendelesMennyiseg.put(kulcs, megjelenitett);
                rendelesEgyseg.put(kulcs, mod == EgysegMegjelenites.DOBOZ
                        ? EgysegMegjelenites.DOBOZ : EgysegMegjelenites.DARAB);
                rendelesTablaBetolt();
                String uzenet = "Rendelés frissítve: " + termek.nev + " × " + formatMennyiseg(megjelenitett)
                        + " " + egysegFelirat(mod);
                if (Math.abs(boltDarab - megjelenitett) > 0.0001) {
                    uzenet += " (= " + formatMennyiseg(boltDarab) + " db)";
                }
                allapot.setText(uzenet);
                if ("KOSARBAN".equals(meglevo.allapot)) {
                    kosarMennyisegSzinkron(meglevo);
                }
                return;
            }

            RendelesTetel tetel = new RendelesTetel();
            tetel.termekId = termek.id;
            tetel.webshopId = shop.id;
            tetel.mennyiseg = boltDarab;
            tetel.belsoId = belso.isBlank() ? null : belso;
            tetel.boltCikkszam = cikk.isBlank() ? null : cikk;
            tetel.termekNev = termek.nev;
            tetel.boltNev = shop.nev;
            tetel.netto = ar.netto;
            tetel.allapot = "DRAFT";
            tetel.hiba = null;
            tarolo.mentRendelesTetel(tetel);
            rendelesMennyiseg.put(kulcs, megjelenitett);
            rendelesEgyseg.put(kulcs, mod == EgysegMegjelenites.DOBOZ
                    ? EgysegMegjelenites.DOBOZ : EgysegMegjelenites.DARAB);
            rendelesTablaBetolt();
            String uzenet = "Bekerült a rendelésbe: " + termek.nev + " × " + formatMennyiseg(megjelenitett)
                    + " " + egysegFelirat(mod);
            if (Math.abs(boltDarab - megjelenitett) > 0.0001) {
                uzenet += " (= " + formatMennyiseg(boltDarab) + " db a shopnak)";
            }
            allapot.setText(uzenet);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Rendelés", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** A mezőben megadott mennyiség bolt (darab) mennyiségre váltva. */
    private double boltMennyisegDarabban(TermekSor termek, double megadott) {
        return boltMennyisegDarabban(termek, megadott, termek == null ? EgysegMegjelenites.DARAB : sorEgyseg(termek));
    }

    private double boltMennyisegDarabban(TermekSor termek, double megadott, EgysegMegjelenites mod) {
        double q = megadott > 0 ? megadott : 1;
        if (termek == null) {
            return q;
        }
        Double faktor = atvaltoFaktor(termek, aktivShopok());
        if (faktor == null || faktor <= 0) {
            return q;
        }
        if (mod == EgysegMegjelenites.DOBOZ) {
            return q * faktor;
        }
        if (mod == EgysegMegjelenites.SAJAT && egysegDoboz(termek.egyseg)) {
            return q * faktor;
        }
        return q;
    }

    /** Bolt darab → megjelenített mennyiség (doboz/darab). */
    private double megjelenitettMennyiseg(TermekSor termek, double boltDarab, EgysegMegjelenites mod) {
        double q = boltDarab > 0 ? boltDarab : 1;
        if (termek == null) {
            return q;
        }
        Double faktor = atvaltoFaktor(termek, aktivShopok());
        if (faktor == null || faktor <= 0) {
            return q;
        }
        if (mod == EgysegMegjelenites.DOBOZ) {
            return q / faktor;
        }
        if (mod == EgysegMegjelenites.SAJAT && egysegDoboz(termek.egyseg)) {
            return q / faktor;
        }
        return q;
    }

    private static String egysegFelirat(EgysegMegjelenites mod) {
        if (mod == EgysegMegjelenites.DOBOZ) {
            return "doboz";
        }
        if (mod == EgysegMegjelenites.DARAB) {
            return "db";
        }
        return "egység";
    }

    private TermekSor termekById(int termekId) {
        for (TermekSor t : osszes) {
            if (t.id == termekId) {
                return t;
            }
        }
        return null;
    }

    private RendelesTetel rendelesTetel(int termekId, int webshopId) {
        for (RendelesTetel t : rendelesSorok) {
            if (t.termekId == termekId && t.webshopId == webshopId) {
                return t;
            }
        }
        return null;
    }

    private EgysegMegjelenites rendelesModTermekhez(TermekSor termek, int webshopId) {
        if (termek != null) {
            EgysegMegjelenites mentett = rendelesEgyseg.get(mennyisegKulcs(termek.id, webshopId));
            if (mentett == EgysegMegjelenites.DOBOZ || mentett == EgysegMegjelenites.DARAB) {
                return mentett;
            }
            return rendelesAlapEgyseg(termek);
        }
        return EgysegMegjelenites.DARAB;
    }

    private EgysegMegjelenites rendelesSorEgyseg(RendelesTetel tetel) {
        if (tetel == null) {
            return EgysegMegjelenites.DARAB;
        }
        EgysegMegjelenites mentett = rendelesEgyseg.get(mennyisegKulcs(tetel.termekId, tetel.webshopId));
        if (mentett == EgysegMegjelenites.DOBOZ || mentett == EgysegMegjelenites.DARAB) {
            return mentett;
        }
        return rendelesAlapEgyseg(termekById(tetel.termekId));
    }

    private EgysegMegjelenites rendelesAlapEgyseg(TermekSor termek) {
        if (termek == null) {
            return EgysegMegjelenites.DARAB;
        }
        EgysegMegjelenites s = sorEgyseg(termek);
        if (s == EgysegMegjelenites.DOBOZ || s == EgysegMegjelenites.DARAB) {
            return s;
        }
        return egysegDoboz(termek.egyseg) ? EgysegMegjelenites.DOBOZ : EgysegMegjelenites.DARAB;
    }

    /** Ártábla mennyiségmező változott: ha van rendelés-sor, mentés + kosár szinkron. */
    private void mennyisegValtozottAzArTablaon(TermekSor termek, Webshop shop, double megjelenitett) {
        if (termek == null || shop == null || megjelenitett <= 0) {
            return;
        }
        RendelesTetel meglevo = rendelesTetel(termek.id, shop.id);
        if (meglevo == null) {
            return;
        }
        EgysegMegjelenites mod = rendelesModTermekhez(termek, shop.id);
        double boltDarab = boltMennyisegDarabban(termek, megjelenitett, mod);
        if (Math.abs(meglevo.mennyiseg - boltDarab) < 0.0001) {
            return;
        }
        try {
            tarolo.frissitRendelesMennyiseg(termek.id, shop.id, boltDarab);
            meglevo.mennyiseg = boltDarab;
            rendelesMennyiseg.put(mennyisegKulcs(termek.id, shop.id), megjelenitett);
            allapot.setText("Rendelés mennyiség: " + termek.nev + " × " + formatMennyiseg(megjelenitett)
                    + " " + egysegFelirat(mod)
                    + (Math.abs(boltDarab - megjelenitett) > 0.0001
                    ? " (= " + formatMennyiseg(boltDarab) + " db)" : ""));
            if ("KOSARBAN".equals(meglevo.allapot)) {
                kosarMennyisegSzinkron(meglevo);
            }
        } catch (SQLException ex) {
            allapot.setText("Mennyiség mentése nem sikerült: " + ex.getMessage());
        }
    }

    private void kosarMennyisegSzinkron(RendelesTetel tetel) {
        if (tetel == null || kosarMuvelesFut) {
            if (kosarMuvelesFut) {
                allapot.setText("Kosár foglalt – a helyi mennyiség mentve.");
            }
            return;
        }
        Webshop shop = webshopById(tetel.webshopId);
        if (shop == null || !ShopKosarKliens.tamogatott(shop)) {
            return;
        }
        kosarMuvelesFut = true;
        allapot.setText("Kosár mennyiség frissítése…");
        final RendelesTetel masolat = tetel;
        final double q = webshopKosarMennyiseg(shop, tetel);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ShopKosarKliens kliens = kosarKliens(shop);
                VectorKosarKliens.MuveletEredmeny eredmeny = kliens.mennyisegBeallit(
                        masolat.belsoId, masolat.boltCikkszam, masolat.termekNev, masolat.netto, q);
                if (!eredmeny.ok) {
                    tarolo.frissitRendelesAllapot(masolat.termekId, masolat.webshopId, "HIBA",
                            eredmeny.uzenet, null);
                    return eredmeny.uzenet == null ? "Kosár mennyiség frissítése sikertelen." : eredmeny.uzenet;
                }
                tarolo.frissitRendelesAllapot(masolat.termekId, masolat.webshopId, "KOSARBAN", null,
                        szoveg(elsoNemUres(masolat.belsoId, masolat.boltCikkszam)));
                String egyseg = ShopKosarKliens.csomagMennyiseg(shop) ? "doboz" : "db";
                return "Kosár mennyiség frissítve: " + formatMennyiseg(q) + " " + egyseg;
            }

            @Override
            protected void done() {
                kosarMuvelesFut = false;
                try {
                    allapot.setText(get());
                } catch (Exception ex) {
                    cacheKosarTorles(shop.id);
                    allapot.setText("Kosár mennyiség frissítése megszakadt.");
                }
                rendelesTablaBetolt();
            }
        }.execute();
    }

    private static String mennyisegKulcs(int termekId, int webshopId) {
        return termekId + ":" + webshopId;
    }

    private double mentettMennyiseg(int termekId, int webshopId) {
        Double q = rendelesMennyiseg.get(mennyisegKulcs(termekId, webshopId));
        return q == null || q <= 0 ? 1 : q;
    }

    private static String formatMennyiseg(double q) {
        if (Math.abs(q - Math.rint(q)) < 0.0001) {
            return String.valueOf((long) Math.rint(q));
        }
        return String.valueOf(q);
    }

    private void rendelesTablaBetolt() {
        List<RendelesTetel> tetelek;
        try {
            tetelek = tarolo.rendelesTetelek();
        } catch (SQLException ex) {
            allapot.setText("Rendelés lista nem olvasható: " + ex.getMessage());
            return;
        }
        // A rendelésből kikerült tételek mennyisége az összehasonlító mezőből is törlődjön.
        java.util.Set<String> regiKulcsok = new java.util.HashSet<>();
        for (RendelesTetel t : rendelesSorok) {
            regiKulcsok.add(mennyisegKulcs(t.termekId, t.webshopId));
        }
        rendelesSorok = new ArrayList<>(tetelek);
        java.util.Set<String> ujKulcsok = new java.util.HashSet<>();
        rendelesTablaNema = true;
        try {
            rendelesModel.setRowCount(0);
            for (RendelesTetel t : rendelesSorok) {
                TermekSor termek = termekById(t.termekId);
                EgysegMegjelenites mod = rendelesSorEgyseg(t);
                double megjelenitett = megjelenitettMennyiseg(termek, t.mennyiseg, mod);
                String kulcs = mennyisegKulcs(t.termekId, t.webshopId);
                ujKulcsok.add(kulcs);
                rendelesEgyseg.put(kulcs, mod);
                rendelesMennyiseg.put(kulcs, megjelenitett);
                rendelesModel.addRow(new Object[]{
                    t.termekNev == null ? ("#" + t.termekId) : t.termekNev,
                    t.boltNev == null ? ("#" + t.webshopId) : t.boltNev,
                    szoveg(elsoNemUres(t.boltCikkszam, t.belsoId)),
                    rendelesNettoSzoveg(t, termek, mod),
                    mod,
                    megjelenitett,
                    rendelesAllapotSzoveg(t.allapot),
                    t.hiba == null ? "" : t.hiba
                });
            }
            for (String kulcs : regiKulcsok) {
                if (!ujKulcsok.contains(kulcs)) {
                    rendelesMennyiseg.remove(kulcs);
                    rendelesEgyseg.remove(kulcs);
                }
            }
            rendelesOszlopSzelesseg();
        } finally {
            rendelesTablaNema = false;
        }
        arTabla.repaint();
    }

    /** A tárolt bolti ár darabár; Doboz egységnél × átváltó. */
    private String rendelesNettoSzoveg(RendelesTetel t, TermekSor termek, EgysegMegjelenites mod) {
        if (t == null || t.netto == null) {
            return "—";
        }
        if (mod == EgysegMegjelenites.DOBOZ) {
            Double faktor = termek == null ? null : atvaltoFaktor(termek, aktivShopok());
            if (faktor != null && faktor > 0) {
                return penz(kerekitAr(t.netto * faktor));
            }
        }
        return penz(t.netto);
    }

    private void rendelesOszlopSzelesseg() {
        if (rendelesTabla.getColumnCount() < 8) {
            return;
        }
        int[] szeles = {220, 110, 100, 90, 90, 90, 90, 160};
        for (int i = 0; i < szeles.length && i < rendelesTabla.getColumnCount(); i++) {
            rendelesTabla.getColumnModel().getColumn(i).setPreferredWidth(szeles[i]);
        }
    }

    private void kijelolRendeles(int termekId, int webshopId) {
        for (int i = 0; i < rendelesSorok.size(); i++) {
            RendelesTetel t = rendelesSorok.get(i);
            if (t.termekId == termekId && t.webshopId == webshopId) {
                rendelesTabla.getSelectionModel().setSelectionInterval(i, i);
                rendelesTabla.scrollRectToVisible(rendelesTabla.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private String rendelesAllapotSzoveg(String allapot) {
        if (allapot == null) {
            return "piszkozat";
        }
        return switch (allapot) {
            case "KOSARBAN" -> "kosárban";
            case "HIBA" -> "hiba";
            default -> "piszkozat";
        };
    }

    private void rendelesEgysegMent(int modellSor) {
        if (modellSor < 0 || modellSor >= rendelesSorok.size()) {
            return;
        }
        Object ertek = rendelesModel.getValueAt(modellSor, RENDELES_EGYSEG_OSZLOP);
        EgysegMegjelenites mod = ertek instanceof EgysegMegjelenites m ? m : EgysegMegjelenites.DARAB;
        if (mod != EgysegMegjelenites.DOBOZ && mod != EgysegMegjelenites.DARAB) {
            mod = EgysegMegjelenites.DARAB;
        }
        RendelesTetel t = rendelesSorok.get(modellSor);
        TermekSor termek = termekById(t.termekId);
        String kulcs = mennyisegKulcs(t.termekId, t.webshopId);
        rendelesEgyseg.put(kulcs, mod);
        if (termek != null) {
            termekEgyseg.put(termek.id, mod);
        }
        double megjelenitett = megjelenitettMennyiseg(termek, t.mennyiseg, mod);
        rendelesMennyiseg.put(kulcs, megjelenitett);
        rendelesTablaNema = true;
        try {
            rendelesModel.setValueAt(rendelesNettoSzoveg(t, termek, mod), modellSor, RENDELES_NETTO_OSZLOP);
            rendelesModel.setValueAt(mod, modellSor, RENDELES_EGYSEG_OSZLOP);
            rendelesModel.setValueAt(megjelenitett, modellSor, RENDELES_MENNYISEG_OSZLOP);
        } finally {
            rendelesTablaNema = false;
        }
        allapot.setText("Egység: " + egysegFelirat(mod) + " · nettó "
                + rendelesNettoSzoveg(t, termek, mod)
                + " · " + formatMennyiseg(megjelenitett));
    }

    private void rendelesMennyisegMent(int modellSor) {
        if (modellSor < 0 || modellSor >= rendelesSorok.size()) {
            return;
        }
        Object ertek = rendelesModel.getValueAt(modellSor, RENDELES_MENNYISEG_OSZLOP);
        double megjelenitett;
        try {
            megjelenitett = ertek instanceof Number n ? n.doubleValue()
                    : Double.parseDouble(String.valueOf(ertek).replace(',', '.'));
        } catch (Exception ex) {
            RendelesTetel regi = rendelesSorok.get(modellSor);
            TermekSor termek = termekById(regi.termekId);
            EgysegMegjelenites mod = rendelesSorEgyseg(regi);
            rendelesTablaNema = true;
            try {
                rendelesModel.setValueAt(megjelenitettMennyiseg(termek, regi.mennyiseg, mod),
                        modellSor, RENDELES_MENNYISEG_OSZLOP);
            } finally {
                rendelesTablaNema = false;
            }
            return;
        }
        if (megjelenitett <= 0) {
            megjelenitett = 1;
            rendelesTablaNema = true;
            try {
                rendelesModel.setValueAt(megjelenitett, modellSor, RENDELES_MENNYISEG_OSZLOP);
            } finally {
                rendelesTablaNema = false;
            }
        }
        RendelesTetel t = rendelesSorok.get(modellSor);
        TermekSor termek = termekById(t.termekId);
        EgysegMegjelenites mod = rendelesSorEgyseg(t);
        double boltDarab = boltMennyisegDarabban(termek, megjelenitett, mod);
        t.mennyiseg = boltDarab;
        String kulcs = mennyisegKulcs(t.termekId, t.webshopId);
        rendelesMennyiseg.put(kulcs, megjelenitett);
        rendelesEgyseg.put(kulcs, mod);
        try {
            tarolo.frissitRendelesMennyiseg(t.termekId, t.webshopId, boltDarab);
            allapot.setText("Rendelés mennyiség mentve: " + formatMennyiseg(megjelenitett)
                    + " " + egysegFelirat(mod)
                    + (Math.abs(boltDarab - megjelenitett) > 0.0001
                    ? " (= " + formatMennyiseg(boltDarab) + " db)" : ""));
            if ("KOSARBAN".equals(t.allapot)) {
                kosarMennyisegSzinkron(t);
            }
        } catch (SQLException ex) {
            allapot.setText("Mennyiség mentése nem sikerült: " + ex.getMessage());
        }
    }

    /** A webshop kosárba küldendő mennyiség (BaloBau: db, Visimpex/Koelner: doboz). */
    private double webshopKosarMennyiseg(Webshop shop, RendelesTetel tetel) {
        if (tetel == null) {
            return 1;
        }
        TermekSor termek = termekById(tetel.termekId);
        Double faktor = null;
        if (termek != null) {
            faktor = atvaltoFaktor(termek, shop == null ? aktivShopok() : List.of(shop));
            if (faktor == null) {
                faktor = atvaltoFaktor(termek, aktivShopok());
            }
        }
        return ShopKosarKliens.kosarMennyiseg(shop, tetel.mennyiseg, faktor);
    }

    private List<RendelesTetel> kijeloltRendelesek() {
        int[] sorok = rendelesTabla.getSelectedRows();
        List<RendelesTetel> lista = new ArrayList<>();
        if (sorok.length == 0) {
            lista.addAll(rendelesSorok);
            return lista;
        }
        for (int nezet : sorok) {
            int modell = rendelesTabla.convertRowIndexToModel(nezet);
            if (modell >= 0 && modell < rendelesSorok.size()) {
                lista.add(rendelesSorok.get(modell));
            }
        }
        return lista;
    }

    private Webshop webshopById(int id) {
        for (Webshop shop : shopok) {
            if (shop.id == id) {
                return shop;
            }
        }
        return null;
    }

    private List<Webshop> kosarosShopok() {
        List<Webshop> lista = new ArrayList<>();
        for (Webshop shop : shopok) {
            if (ShopKosarKliens.tamogatott(shop)) {
                lista.add(shop);
            }
        }
        return lista;
    }

    private void rendelesKosarba() {
        if (kosarMuvelesFut) {
            return;
        }
        List<RendelesTetel> tetelek = kijeloltRendelesek();
        if (tetelek.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nincs tétel a rendelés listán.",
                    "Rendelés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Map<Integer, List<RendelesTetel>> csoport = new LinkedHashMap<>();
        for (RendelesTetel t : tetelek) {
            Webshop shop = webshopById(t.webshopId);
            if (shop == null || !ShopKosarKliens.tamogatott(shop)) {
                continue;
            }
            csoport.computeIfAbsent(shop.id, k -> new ArrayList<>()).add(t);
        }
        if (csoport.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Nincs BaloBau / Koelner / Visimpex tétel a kijelölésben.",
                    "Rendelés", JOptionPane.WARNING_MESSAGE);
            return;
        }
        kosarMuvelesFut = true;
        allapot.setText("Kosárba küldés…");
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                int ok = 0;
                int hiba = 0;
                VisimpexKosarKliens.KosarSumma visimpexSumma = null;
                for (Map.Entry<Integer, List<RendelesTetel>> entry : csoport.entrySet()) {
                    Webshop shop = webshopById(entry.getKey());
                    if (shop == null) {
                        continue;
                    }
                    ShopKosarKliens kliens = kosarKliens(shop);
                    for (RendelesTetel t : entry.getValue()) {
                        double kosarQ = webshopKosarMennyiseg(shop, t);
                        VectorKosarKliens.MuveletEredmeny eredmeny;
                        if ("KOSARBAN".equals(t.allapot)) {
                            eredmeny = kliens.mennyisegBeallit(
                                    t.belsoId, t.boltCikkszam, t.termekNev, t.netto, kosarQ);
                        } else {
                            eredmeny = kliens.hozzaad(
                                    t.belsoId, t.boltCikkszam, t.termekNev, kosarQ);
                        }
                        if (eredmeny.ok) {
                            ok++;
                            tarolo.frissitRendelesAllapot(t.termekId, t.webshopId, "KOSARBAN", null,
                                    szoveg(elsoNemUres(t.belsoId, t.boltCikkszam)));
                        } else {
                            hiba++;
                            tarolo.frissitRendelesAllapot(t.termekId, t.webshopId, "HIBA",
                                    eredmeny.uzenet, null);
                        }
                    }
                    if (VisimpexKosarKliens.tamogatott(shop)) {
                        visimpexSumma = kliens.visimpexKosarSumma();
                    }
                }
                return new Object[] {ok + " tétel kosárba, " + hiba + " hiba.", visimpexSumma};
            }

            @Override
            protected void done() {
                kosarMuvelesFut = false;
                try {
                    Object[] r = get();
                    String uzenet = (String) r[0];
                    VisimpexKosarKliens.KosarSumma summa = (VisimpexKosarKliens.KosarSumma) r[1];
                    frissitVisimpexKosarOsszegCimke(summa);
                    if (summa != null && !ures(summa.rovidSor())) {
                        uzenet += " | Visimpex: " + summa.rovidSor();
                        allapot.setText(uzenet);
                        Object[] gombok = {"Visimpex kosár", "OK"};
                        int v = JOptionPane.showOptionDialog(ArfigyeloAblak.this,
                                "Visimpex kosár a programban frissült:\n\n" + summa.rovidSor()
                                        + "\n\nA tételeket, nettót/bruttót és a törlést a "
                                        + "„Visimpex kosár” ablakban kezeld.",
                                "Visimpex kosár",
                                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                                null, gombok, gombok[0]);
                        if (v == 0) {
                            SwingUtilities.invokeLater(ArfigyeloAblak.this::visimpexKosarAblak);
                        }
                    } else {
                        allapot.setText(uzenet);
                    }
                } catch (Exception ex) {
                    cacheKosarTorles(null);
                    allapot.setText("Kosárba küldés megszakadt.");
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this,
                            ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                            "Rendelés", JOptionPane.WARNING_MESSAGE);
                }
                rendelesTablaBetolt();
            }
        }.execute();
    }

    private void frissitVisimpexKosarOsszegCimke(VisimpexKosarKliens.KosarSumma summa) {
        if (summa == null) {
            visimpexKosarOsszeg.setText("Visimpex kosár: —");
            return;
        }
        String sor = summa.rovidSor();
        visimpexKosarOsszeg.setText(ures(sor) ? "Visimpex kosár: üres / nem olvasható"
                : "Visimpex kosár: " + sor);
    }

    /** Opcionális Tampermonkey script — csak PC böngésző kényelem, nem a fő munkafolyamat. */
    private void visimpexFrissitoTelepites() {
        VisimpexKosarFrissitoJelzo jelzo = VisimpexKosarFrissitoJelzo.get();
        jelzo.start();
        String url = jelzo.userscriptUrl();
        Object[] gombok = {"Script megnyitása", "Másolás vágólapra", "Bezárás"};
        int v = JOptionPane.showOptionDialog(this,
                jelzo.telepitesiUtasitas(),
                "Visimpex böngésző frissítő (opcionális)",
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, gombok, gombok[2]);
        if (v == 0) {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(java.net.URI.create(url));
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Nem nyílt meg: " + url + "\n" + ex.getMessage(),
                        "Visimpex frissítő", JOptionPane.WARNING_MESSAGE);
            }
        } else if (v == 1) {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new java.awt.datatransfer.StringSelection(jelzo.telepitesiUtasitas() + "\n" + url), null);
            allapot.setText("Visimpex frissítő utasítás a vágólapra másolva.");
        }
    }

    /** Visimpex: kijelölt rendelés tétel ellenőrzőpontos kosárba rakása + napló. */
    private void visimpexKosarDiagnosztika() {
        if (kosarMuvelesFut) {
            return;
        }
        List<RendelesTetel> tetelek = kijeloltRendelesek();
        RendelesTetel cel = null;
        for (RendelesTetel t : tetelek) {
            Webshop shop = webshopById(t.webshopId);
            if (shop != null && VisimpexKosarKliens.tamogatott(shop)) {
                cel = t;
                break;
            }
        }
        if (cel == null) {
            JOptionPane.showMessageDialog(this,
                    "Jelölj ki egy Visimpex tételt a rendelés listán a diagnosztikához.",
                    "Visimpex diag", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        final RendelesTetel tetel = cel;
        final Webshop shop = webshopById(tetel.webshopId);
        kosarMuvelesFut = true;
        allapot.setText("Visimpex kosár diagnosztika…");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ShopKosarKliens kliens = kosarKliens(shop);
                double kosarQ = webshopKosarMennyiseg(shop, tetel);
                return kliens.visimpexDiagnosztika(tetel.belsoId, tetel.boltCikkszam, kosarQ);
            }

            @Override
            protected void done() {
                kosarMuvelesFut = false;
                try {
                    String naplo = get();
                    allapot.setText("Visimpex diag kész.");
                    mutatVisimpexDiag(naplo);
                    rendelesTablaBetolt();
                } catch (Exception ex) {
                    allapot.setText("Visimpex diag megszakadt.");
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this,
                            ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                            "Visimpex diag", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void mutatVisimpexDiag(String naplo) {
        if (ures(naplo)) {
            return;
        }
        javax.swing.JTextArea area = new javax.swing.JTextArea(naplo, 22, 72);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new javax.swing.JScrollPane(area),
                "Visimpex kosár ellenőrzőpontok (kézi vs távoli)",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void ajanlatPdfExport() {
        List<RendelesTetel> tetelek = kijeloltRendelesek();
        if (tetelek.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nincs tétel a rendelés listán.",
                    "Ajánlat PDF", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<ArfigyeloAjanlatPdf.Tetel> pdfTetelek = new ArrayList<>();
        for (RendelesTetel t : tetelek) {
            TermekSor termek = termekById(t.termekId);
            EgysegMegjelenites mod = rendelesSorEgyseg(t);
            double megjelenitett = megjelenitettMennyiseg(termek, t.mennyiseg, mod);
            String mennyisegSzoveg = formatMennyiseg(megjelenitett) + " " + egysegFelirat(mod);
            if (mod == EgysegMegjelenites.DOBOZ && Math.abs(t.mennyiseg - megjelenitett) > 0.0001) {
                mennyisegSzoveg += "\n(= " + formatMennyiseg(t.mennyiseg) + " db)";
            }
            String megj = "";
            if (!ures(t.boltNev)) {
                megj = t.boltNev;
            }
            if (!ures(t.boltCikkszam)) {
                megj = megj.isBlank() ? t.boltCikkszam : megj + " · " + t.boltCikkszam;
            }
            pdfTetelek.add(new ArfigyeloAjanlatPdf.Tetel(
                    t.termekNev == null ? ("#" + t.termekId) : t.termekNev,
                    mennyisegSzoveg,
                    megj));
        }
        String javasoltNev = "Arajanlatkeres_"
                + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".pdf";
        JFileChooser valaszto = new JFileChooser();
        valaszto.setDialogTitle("Ajánlatkérő PDF mentése");
        valaszto.setSelectedFile(new File(javasoltNev));
        valaszto.setFileFilter(new FileNameExtensionFilter("PDF", "pdf"));
        if (valaszto.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File cel = valaszto.getSelectedFile();
        if (cel == null) {
            return;
        }
        if (!cel.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            cel = new File(cel.getParentFile(), cel.getName() + ".pdf");
        }
        try {
            ArfigyeloAjanlatPdf.ir(cel, pdfTetelek);
            allapot.setText("Ajánlatkérő PDF kész: " + cel.getName());
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(cel);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage() == null ? "PDF készítés sikertelen." : ex.getMessage(),
                    "Ajánlat PDF", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void rendelesTorles() {
        if (kosarMuvelesFut) {
            return;
        }
        int[] sorok = rendelesTabla.getSelectedRows();
        if (sorok.length == 0) {
            JOptionPane.showMessageDialog(this, "Jelölj ki legalább egy tételt a törléshez.",
                    "Rendelés", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<RendelesTetel> tetelek = new ArrayList<>();
        for (int nezet : sorok) {
            int modell = rendelesTabla.convertRowIndexToModel(nezet);
            if (modell >= 0 && modell < rendelesSorok.size()) {
                tetelek.add(rendelesSorok.get(modell));
            }
        }
        boolean voltKosarban = tetelek.stream().anyMatch(t -> "KOSARBAN".equals(t.allapot) || "HIBA".equals(t.allapot));
        int valasz = JOptionPane.showConfirmDialog(this,
                tetelek.size() + " tétel törlése a listáról"
                        + (voltKosarban ? " és a webshop kosárból is (azonnal)?" : "?"),
                "Rendelés", JOptionPane.OK_CANCEL_OPTION);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        kosarMuvelesFut = true;
        allapot.setText("Rendelés tételek törlése…");
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                Map<Integer, ShopKosarKliens> kliensek = new HashMap<>();
                int shopTorolve = 0;
                int shopHiba = 0;
                VisimpexKosarKliens.KosarSumma visimpexSumma = null;
                int helyiTorolve = 0;
                for (RendelesTetel t : tetelek) {
                    Webshop shop = webshopById(t.webshopId);
                    boolean shopKosarbol = shop != null && ShopKosarKliens.tamogatott(shop)
                            && ("KOSARBAN".equals(t.allapot) || "HIBA".equals(t.allapot));
                    if (shopKosarbol) {
                        ShopKosarKliens kliens = kliensek.get(shop.id);
                        if (kliens == null) {
                            try {
                                kliens = kosarKliens(shop);
                                kliensek.put(shop.id, kliens);
                            } catch (Exception ex) {
                                shopHiba++;
                                tarolo.frissitRendelesAllapot(t.termekId, t.webshopId, "HIBA",
                                        "Shop kapcsolat hiba — a tétel a kosárban maradhatott.", null);
                                continue;
                            }
                        }
                        String keresId = elsoNemUres(t.belsoId, t.shopSorKulcs);
                        String keresCikk = elsoNemUres(t.boltCikkszam, t.shopSorKulcs, t.belsoId);
                        VectorKosarKliens.MuveletEredmeny eredmeny = VisimpexKosarKliens.tamogatott(shop)
                                ? kliens.torolEsEllenoriz(keresId, keresCikk, null, t.netto, t.mennyiseg)
                                : kliens.torolMegbizhatoan(t.belsoId, t.boltCikkszam, null, t.netto, t.mennyiseg);
                        if (VisimpexKosarKliens.tamogatott(shop)) {
                            visimpexSumma = kliens.visimpexKosarSumma();
                        }
                        if (!eredmeny.ok) {
                            shopHiba++;
                            tarolo.frissitRendelesAllapot(t.termekId, t.webshopId, "HIBA",
                                    eredmeny.uzenet, null);
                            // Shopban még ott van → helyi sort NEM töröljük.
                            continue;
                        }
                        shopTorolve++;
                    }
                    tarolo.torolRendelesTetel(t.termekId, t.webshopId);
                    helyiTorolve++;
                }
                String uzenet = helyiTorolve + " helyi sor törölve";
                if (shopTorolve > 0) {
                    uzenet += ", " + shopTorolve + " a shop kosárból is.";
                } else {
                    uzenet += ".";
                }
                if (shopHiba > 0) {
                    uzenet += " " + shopHiba + " shop törlés nem sikerült (a sor a listán maradt).";
                }
                if (visimpexSumma != null && !ures(visimpexSumma.rovidSor())) {
                    uzenet += " | Visimpex: " + visimpexSumma.rovidSor();
                } else if (visimpexSumma != null) {
                    uzenet += " | Visimpex kosár üres.";
                }
                return new Object[] {uzenet, visimpexSumma};
            }

            @Override
            protected void done() {
                kosarMuvelesFut = false;
                try {
                    Object[] r = get();
                    allapot.setText((String) r[0]);
                    frissitVisimpexKosarOsszegCimke((VisimpexKosarKliens.KosarSumma) r[1]);
                } catch (Exception ex) {
                    cacheKosarTorles(null);
                    allapot.setText("Törlés megszakadt.");
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this,
                            ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                            "Rendelés", JOptionPane.WARNING_MESSAGE);
                }
                rendelesTablaBetolt();
            }
        }.execute();
    }

    /**
     * Elsődleges Visimpex kosárpanel: tételek + nettó/bruttó + sor törlés / ürítés.
     * A böngésző Mini kosár nem része a munkafolyamatnak.
     */
    private void visimpexKosarAblak() {
        Webshop shop = null;
        for (Webshop s : kosarosShopok()) {
            if (VisimpexKosarKliens.tamogatott(s)) {
                shop = s;
                break;
            }
        }
        if (shop == null) {
            JOptionPane.showMessageDialog(this, "Nincs beállított Visimpex webshop.",
                    "Visimpex kosár", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        final Webshop visimpexShop = shop;

        DefaultTableModel model = new DefaultTableModel(
                new Object[] {"Név", "Cikkszám", "Menny.", "Egységár (nettó)", "Azon."}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        List<VectorKosarKliens.KosarTetel> sorAdatok = new ArrayList<>();
        JTable tabla = new JTable(model);
        tabla.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setRowHeight(22);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(280);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(60);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(90);

        JLabel summaCimke = new JLabel("Betöltés…");
        summaCimke.setFont(summaCimke.getFont().deriveFont(Font.BOLD, 13f));
        JLabel tipp = new JLabel("Forrásigazság: ez a program kosara (API). A böngésző csak opcionális ellenőrzés.");
        tipp.setBorder(new EmptyBorder(4, 0, 0, 0));

        JButton frissitGomb = new JButton("Frissítés");
        JButton torolGomb = new JButton("Törlés kijelölt");
        JButton uritGomb = new JButton("Ürítés");
        JButton elokeszitGomb = new JButton("Rendelés előkészítés (teszt)");
        JButton bezarGomb = new JButton("Bezárás");
        elokeszitGomb.setToolTipText(
                "Dry-run: Visimpex Adatok/Ellenőrzés beolvasása. Nem ad le rendelést. "
                        + "Visszaigazoló e-mail: " + VisimpexKosarKliens.RENDELES_VISSZAIGAZO_EMAIL);

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Visimpex kosár", java.awt.Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        final Timer[] varakozo = {null};
        @SuppressWarnings("unchecked")
        final java.util.function.Consumer<Boolean>[] betolt = new java.util.function.Consumer[1];
        betolt[0] = syncRendeles -> {
            if (varakozo[0] != null) {
                varakozo[0].stop();
                varakozo[0] = null;
            }
            if (kosarMuvelesFut) {
                // Pl. kosárpoll / előző művelet: az ablak nyitva marad, majd betölt.
                summaCimke.setText("Várakozás a folyamatban lévő kosárműveletre…");
                Timer t = new Timer(250, null);
                varakozo[0] = t;
                t.addActionListener(ev -> {
                    if (!dialog.isDisplayable()) {
                        t.stop();
                        varakozo[0] = null;
                        return;
                    }
                    if (!kosarMuvelesFut) {
                        t.stop();
                        varakozo[0] = null;
                        betolt[0].accept(syncRendeles);
                    }
                });
                t.start();
                return;
            }
            kosarMuvelesFut = true;
            frissitGomb.setEnabled(false);
            torolGomb.setEnabled(false);
            uritGomb.setEnabled(false);
            elokeszitGomb.setEnabled(false);
            summaCimke.setText("Betöltés…");
            allapot.setText("Visimpex kosár olvasása…");
            new SwingWorker<Object[], Void>() {
                @Override
                protected Object[] doInBackground() throws Exception {
                    ShopKosarKliens kliens = kosarKliens(visimpexShop);
                    List<VectorKosarKliens.KosarTetel> tetelek = kliens.kosarOlvas();
                    VisimpexKosarKliens.KosarSumma summa = kliens.visimpexKosarSumma();
                    return new Object[] {tetelek, summa};
                }

                @Override
                @SuppressWarnings("unchecked")
                protected void done() {
                    kosarMuvelesFut = false;
                    frissitGomb.setEnabled(true);
                    torolGomb.setEnabled(true);
                    uritGomb.setEnabled(true);
                    elokeszitGomb.setEnabled(true);
                    try {
                        Object[] r = get();
                        List<VectorKosarKliens.KosarTetel> tetelek =
                                (List<VectorKosarKliens.KosarTetel>) r[0];
                        VisimpexKosarKliens.KosarSumma summa = (VisimpexKosarKliens.KosarSumma) r[1];
                        sorAdatok.clear();
                        model.setRowCount(0);
                        for (VectorKosarKliens.KosarTetel t : tetelek) {
                            sorAdatok.add(t);
                            String azon = elsoNemUres(t.nyersCikkId, t.id);
                            model.addRow(new Object[] {
                                    ures(t.nev) ? "(névtelen)" : t.nev,
                                    t.cikkszam == null ? "" : t.cikkszam,
                                    t.mennyiseg,
                                    t.netto == null ? "" : PENZ.format(t.netto) + " Ft",
                                    azon == null ? "" : azon
                            });
                        }
                        String summaSzoveg = summa == null || ures(summa.rovidSor())
                                ? (tetelek.isEmpty() ? "Üres kosár" : "Summa nem olvasható")
                                : summa.rovidSor();
                        summaCimke.setText(summaSzoveg);
                        frissitVisimpexKosarOsszegCimke(summa);
                        allapot.setText("Visimpex kosár: " + summaSzoveg);
                    } catch (Exception ex) {
                        allapot.setText("Visimpex kosár olvasás megszakadt.");
                        summaCimke.setText("Hiba a betöltésnél");
                        JOptionPane.showMessageDialog(dialog,
                                ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                                "Visimpex kosár", JOptionPane.WARNING_MESSAGE);
                    }
                    if (Boolean.TRUE.equals(syncRendeles)) {
                        rendelesKosarFrissit(false);
                    }
                }
            }.execute();
        };

        frissitGomb.addActionListener(e -> betolt[0].accept(false));
        torolGomb.addActionListener(e -> {
            if (kosarMuvelesFut) {
                return;
            }
            int[] nezetSorok = tabla.getSelectedRows();
            if (nezetSorok.length == 0) {
                JOptionPane.showMessageDialog(dialog, "Jelölj ki legalább egy sort.",
                        "Visimpex kosár", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            List<VectorKosarKliens.KosarTetel> celok = new ArrayList<>();
            for (int nezet : nezetSorok) {
                int modell = tabla.convertRowIndexToModel(nezet);
                if (modell >= 0 && modell < sorAdatok.size()) {
                    celok.add(sorAdatok.get(modell));
                }
            }
            if (celok.isEmpty()) {
                return;
            }
            int megerosit = JOptionPane.showConfirmDialog(dialog,
                    celok.size() + " tétel törlése a Visimpex kosárból?",
                    "Törlés", JOptionPane.OK_CANCEL_OPTION);
            if (megerosit != JOptionPane.OK_OPTION) {
                return;
            }
            kosarMuvelesFut = true;
            frissitGomb.setEnabled(false);
            torolGomb.setEnabled(false);
            uritGomb.setEnabled(false);
            allapot.setText("Visimpex kosár törlés…");
            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    ShopKosarKliens kliens = kosarKliens(visimpexShop);
                    int ok = 0;
                    int hiba = 0;
                    for (VectorKosarKliens.KosarTetel t : celok) {
                        String keres = elsoNemUres(t.nyersCikkId, t.id);
                        VectorKosarKliens.MuveletEredmeny r = kliens.torolEsEllenoriz(
                                keres, t.cikkszam, t.keszletkod, t.netto, t.mennyiseg);
                        if (r.ok) {
                            ok++;
                        } else {
                            hiba++;
                        }
                    }
                    return ok + " törölve" + (hiba > 0 ? ", " + hiba + " hiba" : "") + ".";
                }

                @Override
                protected void done() {
                    kosarMuvelesFut = false;
                    try {
                        allapot.setText(get());
                    } catch (Exception ex) {
                        allapot.setText("Visimpex törlés megszakadt.");
                        JOptionPane.showMessageDialog(dialog,
                                ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                                "Visimpex kosár", JOptionPane.WARNING_MESSAGE);
                    }
                    betolt[0].accept(true);
                }
            }.execute();
        });
        uritGomb.addActionListener(e -> {
            if (kosarMuvelesFut) {
                return;
            }
            int ok = JOptionPane.showConfirmDialog(dialog,
                    "Biztosan üríted a Visimpex kosarat?",
                    "Visimpex kosár ürítése", JOptionPane.OK_CANCEL_OPTION);
            if (ok != JOptionPane.OK_OPTION) {
                return;
            }
            kosarMuvelesFut = true;
            frissitGomb.setEnabled(false);
            torolGomb.setEnabled(false);
            uritGomb.setEnabled(false);
            allapot.setText("Visimpex kosár ürítése…");
            new SwingWorker<Object[], Void>() {
                @Override
                protected Object[] doInBackground() throws Exception {
                    ShopKosarKliens kliens = kosarKliens(visimpexShop);
                    VectorKosarKliens.MuveletEredmeny r = kliens.visimpexTorolMind();
                    VisimpexKosarKliens.KosarSumma summa = kliens.visimpexKosarSumma();
                    return new Object[] {r, summa};
                }

                @Override
                protected void done() {
                    kosarMuvelesFut = false;
                    try {
                        Object[] x = get();
                        VectorKosarKliens.MuveletEredmeny r = (VectorKosarKliens.MuveletEredmeny) x[0];
                        VisimpexKosarKliens.KosarSumma summa = (VisimpexKosarKliens.KosarSumma) x[1];
                        frissitVisimpexKosarOsszegCimke(summa);
                        allapot.setText(r.uzenet);
                        if (!r.ok) {
                            JOptionPane.showMessageDialog(dialog, r.uzenet,
                                    "Visimpex kosár ürítése", JOptionPane.WARNING_MESSAGE);
                        }
                    } catch (Exception ex) {
                        allapot.setText("Visimpex ürítés megszakadt.");
                        JOptionPane.showMessageDialog(dialog,
                                ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                                "Visimpex kosár", JOptionPane.WARNING_MESSAGE);
                    }
                    betolt[0].accept(true);
                }
            }.execute();
        });
        elokeszitGomb.addActionListener(e -> {
            if (kosarMuvelesFut) {
                return;
            }
            kosarMuvelesFut = true;
            frissitGomb.setEnabled(false);
            torolGomb.setEnabled(false);
            uritGomb.setEnabled(false);
            elokeszitGomb.setEnabled(false);
            allapot.setText("Visimpex rendelés előkészítés (teszt)…");
            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    return kosarKliens(visimpexShop).visimpexRendelesElokeszitesDryRun();
                }

                @Override
                protected void done() {
                    kosarMuvelesFut = false;
                    frissitGomb.setEnabled(true);
                    torolGomb.setEnabled(true);
                    uritGomb.setEnabled(true);
                    elokeszitGomb.setEnabled(true);
                    try {
                        String naplo = get();
                        allapot.setText("Visimpex rendelés dry-run kész (nincs leadás).");
                        JTextArea area = new JTextArea(naplo, 22, 70);
                        area.setEditable(false);
                        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
                        JOptionPane.showMessageDialog(dialog, new JScrollPane(area),
                                "Visimpex rendelés előkészítés (teszt)",
                                JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        allapot.setText("Visimpex rendelés dry-run megszakadt.");
                        JOptionPane.showMessageDialog(dialog,
                                ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                                "Visimpex rendelés", JOptionPane.WARNING_MESSAGE);
                    }
                }
            }.execute();
        });
        bezarGomb.addActionListener(e -> dialog.dispose());

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        gombok.add(frissitGomb);
        gombok.add(torolGomb);
        gombok.add(uritGomb);
        gombok.add(elokeszitGomb);
        gombok.add(bezarGomb);

        JPanel also = new JPanel(new BorderLayout(0, 4));
        also.setBorder(new EmptyBorder(8, 8, 8, 8));
        also.add(summaCimke, BorderLayout.NORTH);
        also.add(gombok, BorderLayout.CENTER);
        also.add(tipp, BorderLayout.SOUTH);

        JPanel gyoker = new JPanel(new BorderLayout());
        gyoker.add(new JScrollPane(tabla), BorderLayout.CENTER);
        gyoker.add(also, BorderLayout.SOUTH);
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                if (varakozo[0] != null) {
                    varakozo[0].stop();
                    varakozo[0] = null;
                }
            }
        });
        dialog.setContentPane(gyoker);
        dialog.setSize(760, 480);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
        betolt[0].accept(false);
    }

    private void visimpexKosarUrites(Webshop shop) {
        if (kosarMuvelesFut || shop == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
                "Biztosan üríted a Visimpex kosarat?",
                "Visimpex kosár ürítése", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        kosarMuvelesFut = true;
        allapot.setText("Visimpex kosár ürítése…");
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                ShopKosarKliens kliens = kosarKliens(shop);
                VectorKosarKliens.MuveletEredmeny r = kliens.visimpexTorolMind();
                VisimpexKosarKliens.KosarSumma summa = kliens.visimpexKosarSumma();
                return new Object[] {r, summa};
            }

            @Override
            protected void done() {
                kosarMuvelesFut = false;
                try {
                    Object[] x = get();
                    VectorKosarKliens.MuveletEredmeny r = (VectorKosarKliens.MuveletEredmeny) x[0];
                    VisimpexKosarKliens.KosarSumma summa = (VisimpexKosarKliens.KosarSumma) x[1];
                    frissitVisimpexKosarOsszegCimke(summa);
                    allapot.setText(r.uzenet);
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this, r.uzenet,
                            "Visimpex kosár ürítése",
                            r.ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                    rendelesKosarFrissit(false);
                } catch (Exception ex) {
                    allapot.setText("Visimpex ürítés megszakadt.");
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this,
                            ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(),
                            "Visimpex kosár", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void rendelesKosarFrissit(boolean uzenet) {
        if (kosarMuvelesFut) {
            return;
        }
        List<Webshop> shopokFrissit = new ArrayList<>();
        for (Webshop shop : kosarosShopok()) {
            if (uzenet || vanKosarbanRendeles(shop.id)) {
                shopokFrissit.add(shop);
            }
        }
        if (shopokFrissit.isEmpty()) {
            if (uzenet) {
                JOptionPane.showMessageDialog(this,
                        "Nincs BaloBau / Koelner / Visimpex webshop kosár állapottal.",
                        "Rendelés", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        kosarMuvelesFut = true;
        if (uzenet) {
            allapot.setText("Kosár frissítése…");
        }
        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                int osszShop = 0;
                int eltunt = 0;
                VisimpexKosarKliens.KosarSumma visimpexSumma = null;
                for (Webshop shop : shopokFrissit) {
                    ShopKosarKliens kliens = kosarKliens(shop);
                    List<VectorKosarKliens.KosarTetel> shopTetelek = kliens.kosarOlvas();
                    osszShop += shopTetelek.size();
                    for (RendelesTetel helyi : tarolo.rendelesTetelek()) {
                        if (helyi.webshopId != shop.id || !"KOSARBAN".equals(helyi.allapot)) {
                            continue;
                        }
                        if (!kosarbanVan(shopTetelek, helyi)) {
                            tarolo.torolRendelesTetel(helyi.termekId, helyi.webshopId);
                            eltunt++;
                        }
                    }
                    if (VisimpexKosarKliens.tamogatott(shop)) {
                        visimpexSumma = kliens.visimpexKosarSumma();
                    }
                }
                String u = "Kosár frissítve. " + osszShop + " tétel a shop(ok)ban"
                        + (eltunt > 0 ? ", " + eltunt + " eltűnt helyi sor törölve." : ".");
                if (visimpexSumma != null && !ures(visimpexSumma.rovidSor())) {
                    u += " | Visimpex: " + visimpexSumma.rovidSor();
                }
                return new Object[] {u, visimpexSumma};
            }

            @Override
            protected void done() {
                kosarMuvelesFut = false;
                try {
                    Object[] r = get();
                    String u = (String) r[0];
                    frissitVisimpexKosarOsszegCimke((VisimpexKosarKliens.KosarSumma) r[1]);
                    if (uzenet || u.contains("eltűnt")) {
                        allapot.setText(u);
                    }
                    // Mindig újratöltjük: panel-törlés / poll után a KOSARBAN sor is eltűnjön.
                    rendelesTablaBetolt();
                } catch (Exception ex) {
                    cacheKosarTorles(null);
                    String hiba = ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage();
                    // Pollnál is jelezzük — különben a Visimpex törlés „nem reagál”.
                    allapot.setText("Kosár frissítés megszakadt"
                            + (hiba == null || hiba.isBlank() ? "." : ": " + hiba));
                    if (uzenet) {
                        JOptionPane.showMessageDialog(ArfigyeloAblak.this, hiba,
                                "Rendelés", JOptionPane.WARNING_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    private static boolean kosarbanVan(List<VectorKosarKliens.KosarTetel> shopTetelek, RendelesTetel helyi) {
        String cikk = elsoNemUres(helyi.boltCikkszam, helyi.shopSorKulcs);
        if (!VectorKosarKliens.egyezoTetelek(shopTetelek, helyi.belsoId, cikk).isEmpty()) {
            return true;
        }
        if (!ures(helyi.shopSorKulcs)
                && !VectorKosarKliens.egyezoTetelek(shopTetelek, helyi.shopSorKulcs, helyi.shopSorKulcs).isEmpty()) {
            return true;
        }
        // Visimpex: nyers CIKKID / pozitív id / cikkszám egyezés.
        return !VisimpexKosarKliens.visimpexEgyezoTetelek(shopTetelek, helyi.belsoId, cikk).isEmpty()
                || (!ures(helyi.shopSorKulcs)
                && !VisimpexKosarKliens.visimpexEgyezoTetelek(
                        shopTetelek, helyi.shopSorKulcs, helyi.shopSorKulcs).isEmpty());
    }

    private boolean vanKosarbanRendeles(int webshopId) {
        for (RendelesTetel t : rendelesSorok) {
            if (t.webshopId == webshopId && "KOSARBAN".equals(t.allapot)) {
                return true;
            }
        }
        return false;
    }

    private boolean vanBarmelyKosarbanRendeles() {
        for (Webshop shop : kosarosShopok()) {
            if (vanKosarbanRendeles(shop.id)) {
                return true;
            }
        }
        return false;
    }

    private ShopKosarKliens kosarKliens(Webshop shop) throws Exception {
        ShopKosarKliens cache = cacheKosarKliensek.get(shop.id);
        if (cache != null) {
            return cache;
        }
        ShopKosarKliens kliens = ShopKosarKliens.letrehoz(shop);
        cacheKosarKliensek.put(shop.id, kliens);
        return kliens;
    }

    private void cacheKosarTorles(Integer shopId) {
        if (shopId == null) {
            cacheKosarKliensek.clear();
        } else {
            cacheKosarKliensek.remove(shopId);
        }
    }

    private void kosarPollOraIndit() {
        if (kosarPollOra != null) {
            kosarPollOra.stop();
        }
        // Gyors szinkron: ha a shop kosárból törölnek, pár másodpercen belül itt is eltűnik.
        kosarPollOra = new Timer(2500, e -> {
            if (kosarMuvelesFut) {
                return;
            }
            if (!vanBarmelyKosarbanRendeles()) {
                return;
            }
            rendelesKosarFrissit(false);
        });
        kosarPollOra.setRepeats(true);
        kosarPollOra.start();
    }

    private void rendelesFulValtozott(ChangeEvent e) {
        if (foFul == null) {
            return;
        }
        if (foFul.getSelectedIndex() == 1) {
            rendelesTablaBetolt();
            rendelesKosarFrissit(false);
        } else if (foFul.getSelectedIndex() == 0) {
            // Vissza az összehasonlításra: törölt tételek mennyisége is 1-re álljon.
            rendelesTablaBetolt();
        }
    }

    private JPanel eszkozsav() {
        JPanel sav = new JPanel(new BorderLayout());
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton hozzaadas = new JButton("Hozzáadás");
        JButton elvetel = new JButton("Elvétel");
        hozzaadas.setToolTipText("Figyelt kategória felvétele a listára.");
        elvetel.setToolTipText("A kijelölt kategória-ág levétele a figyelőlistáról.");
        hozzaadas.addActionListener(e -> kategoriaHozzaadas());
        elvetel.addActionListener(e -> kategoriaElvetel());
        gombok.add(hozzaadas);
        gombok.add(elvetel);
        gombok.add(new JLabel("Termék"));
        gombok.add(kereses);
        JButton keresGomb = new JButton("Keresés");
        keresGomb.setToolTipText("Minden figyelt kategóriában keres.");
        keresGomb.addActionListener(e -> termekekBetolt());
        kereses.setToolTipText("Keresés az összes figyelt kategóriában.");
        kereses.addActionListener(e -> termekekBetolt());
        gombok.add(keresGomb);
        csakOlcsobb.addActionListener(e -> tablaUjra());
        gombok.add(csakOlcsobb);
        gombok.add(new JLabel("Egység"));
        egysegValaszto.setSelectedItem(EgysegMegjelenites.SAJAT);
        egysegValaszto.setToolTipText("A saját ár gyakran dobozár, a webshopok darabárat adnak. Itt válthatsz, és az összehasonlítás ehhez igazodik.");
        egysegValaszto.addActionListener(e -> tablaUjra());
        gombok.add(egysegValaszto);
        lekerGomb.setToolTipText("A jóváhagyott, rögzített bolti árakat újra lekéri, és jelzi az árváltozást.");
        lekerGomb.addActionListener(e -> arakLekerese(kivalasztottVagyLathato(), false));
        gombok.add(lekerGomb);
        ellenorzesGomb.addActionListener(e -> ellenorzesUjra());
        gombok.add(ellenorzesGomb);
        JButton linkGomb = new JButton("Webshop linkek");
        linkGomb.addActionListener(e -> webshopLinkek());
        gombok.add(linkGomb);
        JButton pdfGomb = new JButton("PDF árlista");
        pdfGomb.setToolTipText("Bau System PDF árlista betöltése / frissítése.");
        pdfGomb.addActionListener(e -> bauPdfBetoltes());
        gombok.add(pdfGomb);
        sav.add(gombok, BorderLayout.NORTH);
        JPanel sor = new JPanel(new BorderLayout());
        JPanel bal = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        bal.add(osszegzes);
        automataIdozito.setForeground(AppTheme.TEXT_SECONDARY);
        bal.add(automataIdozito);
        sor.add(bal, BorderLayout.WEST);
        sor.add(allapot, BorderLayout.EAST);
        sav.add(sor, BorderLayout.SOUTH);
        return sav;
    }

    private JLabel magyarazat() {
        JLabel szoveg = new JLabel("Kategória: ▶/▼.  Egység soronként állítható.  "
                + "Bolti ár alatt mennyiség + Kosár → Rendelés (BaloBau / Koelner / Visimpex).  "
                + "Dupla katt / jobb klikk → Párosítás.");
        szoveg.setForeground(AppTheme.TEXT_SECONDARY);
        return szoveg;
    }

    private JPanel webshopok() {
        JPanel oldal = new JPanel(new BorderLayout(0, 8));
        oldal.setBorder(new EmptyBorder(8, 8, 8, 8));
        JLabel seged = new JLabel("<html>Itt adod meg a boltokat és a belépést. A listaoldal linkjét és a cikkszámot a termék sorában, a Webshop linkek gombbal. "
                + "A jelszó a céges adatbázisban tárolódik, a listában nem látszik.</html>");
        seged.setBorder(new EmptyBorder(0, 0, 8, 0));
        oldal.add(seged, BorderLayout.NORTH);

        shopTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        shopTabla.setRowHeight(26);
        shopTabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                shopFormba();
            }
        });
        JScrollPane lista = new JScrollPane(shopTabla);
        lista.setPreferredSize(new Dimension(420, 400));

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton uj = new JButton("Új bolt");
        JButton ment = new JButton("Mentés");
        JButton torol = new JButton("Törlés");
        uj.addActionListener(e -> ujBolt());
        ment.addActionListener(e -> shopMentes());
        torol.addActionListener(e -> shopTorles());
        gombok.add(uj);
        gombok.add(ment);
        gombok.add(torol);

        JPanel form = new JPanel(new BorderLayout(0, 8));
        form.add(gombok, BorderLayout.NORTH);
        form.add(new JScrollPane(shopUrlap()), BorderLayout.CENTER);

        JSplitPane osztas = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, lista, form);
        osztas.setResizeWeight(0.42);
        oldal.add(osztas, BorderLayout.CENTER);
        return oldal;
    }

    private JPanel shopUrlap() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(8, 8, 8, 8));
        int sor = 0;
        sor = urlapSor(form, sor, "Bolt neve", shopNev);
        sor = urlapSor(form, sor, "Webcím", shopUrl);
        shopUrl.setToolTipText("BaloBau: https://shop.balobau.hu/  ·  Koelner: https://webshop.koelner.hu/  ·  Visimpex: https://www.visimpex.hu/");
        sor = urlapSor(form, sor, "Keresőcím", shopKereso);
        sor = urlapJelolo(form, sor, shopBelep);
        sor = urlapSor(form, sor, "Belépési cím", shopLogin);
        shopLogin.setToolTipText("BaloBau: https://shop.balobau.hu/belepes/  ·  A belépés ezen a hoston történik.");
        sor = urlapSor(form, sor, "Felhasználó mező neve", shopUserMezo);
        sor = urlapSor(form, sor, "Jelszó mező neve", shopJelszoMezo);
        sor = urlapSor(form, sor, "Felhasználónév", shopUser);
        sor = urlapSor(form, sor, "Jelszó", shopJelszo);
        GridBagConstraints c = jel(sor);
        c.gridx = 1;
        form.add(jelszoAllapot, c);
        sor++;
        sor = urlapJelolo(form, sor, shopAktiv);
        urlapSor(form, sor, "Megjegyzés", shopMegjegyzes);
        return form;
    }

    private static int urlapSor(JPanel form, int sor, String cim, JTextField mezo) {
        GridBagConstraints cimC = jel(sor);
        cimC.gridx = 0;
        cimC.weightx = 0;
        form.add(new JLabel(cim), cimC);
        GridBagConstraints mezoC = jel(sor);
        mezoC.gridx = 1;
        mezoC.weightx = 1;
        mezoC.fill = GridBagConstraints.HORIZONTAL;
        mezo.setPreferredSize(new Dimension(360, 28));
        form.add(mezo, mezoC);
        return sor + 1;
    }

    private static int urlapJelolo(JPanel form, int sor, JCheckBox jelolo) {
        GridBagConstraints c = jel(sor);
        c.gridx = 1;
        form.add(jelolo, c);
        return sor + 1;
    }

    private static GridBagConstraints jel(int sor) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = sor;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    private void belepesMezokAllapot() {
        boolean kell = shopBelep.isSelected();
        for (JTextField mezo : belepesMezok) {
            mezo.setEnabled(kell);
        }
        shopJelszo.setEnabled(kell);
    }

    private void kategoriaFaBetolt() throws SQLException {
        csoportok = tarolo.csoportok();
        Map<Integer, List<KatalogusKat>> gyerekek = new HashMap<>();
        for (KatalogusKat kat : tarolo.katalogusKategoriak()) {
            gyerekek.computeIfAbsent(kat.fomappa, k -> new ArrayList<>()).add(kat);
        }
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("Figyelt csoportok");
        Map<Integer, DefaultMutableTreeNode> mentett = new HashMap<>();
        for (Csoport csoport : csoportok) {
            Csoport megjelenitett = csoportMasolat(csoport);
            megjelenitett.figyeltId = csoport.id;
            megjelenitett.eloLeszarmazott = false;
            mentett.put(csoport.id, new DefaultMutableTreeNode(megjelenitett));
        }
        Map<Integer, Csoport> csoportById = new HashMap<>();
        for (Csoport csoport : csoportok) {
            csoportById.put(csoport.id, csoport);
        }
        for (Csoport csoport : csoportok) {
            DefaultMutableTreeNode node = mentett.get(csoport.id);
            if (csoport.szuloId == null || !mentett.containsKey(csoport.szuloId)) {
                root.add(node);
                if (csoport.kategoriaId != null && csoport.kategoriaId > 0) {
                    katalogusAlmappaEpít(node, csoport.kategoriaId, csoport.id, gyerekek);
                }
            } else {
                Csoport szulo = csoportById.get(csoport.szuloId);
                if (szulo != null && (szulo.kategoriaId == null || szulo.kategoriaId <= 0)) {
                    mentett.get(csoport.szuloId).add(node);
                }
            }
        }
        figyeltGyoker = root;
        if (kinyitottCsoportok.isEmpty()) {
            DefaultMutableTreeNode csavar = csavarCsomopont(root);
            if (csavar != null && csavar.getUserObject() instanceof Csoport c) {
                kinyitottCsoportok.add(csoportKulcs(c));
                if (csavar.getParent() instanceof DefaultMutableTreeNode szulo
                        && szulo.getUserObject() instanceof Csoport sz) {
                    kinyitottCsoportok.add(csoportKulcs(sz));
                }
            } else {
                for (int i = 0; i < root.getChildCount(); i++) {
                    DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) root.getChildAt(i);
                    if (gyerek.getUserObject() instanceof Csoport c) {
                        kinyitottCsoportok.add(csoportKulcs(c));
                    }
                }
            }
        }
    }

    private static String csoportKulcs(Csoport csoport) {
        if (csoport == null) {
            return "x";
        }
        if (csoport.kategoriaId != null && csoport.kategoriaId > 0) {
            return "k:" + csoport.kategoriaId;
        }
        return "f:" + (csoport.figyeltId > 0 ? csoport.figyeltId : csoport.id);
    }

    private void katalogusAlmappaEpít(DefaultMutableTreeNode szuloNode, int szuloKategoriaId, int figyeltId,
            Map<Integer, List<KatalogusKat>> gyerekek) {
        List<KatalogusKat> lista = gyerekek.get(szuloKategoriaId);
        if (lista == null) {
            return;
        }
        for (KatalogusKat kat : lista) {
            Csoport csoport = new Csoport();
            csoport.id = -kat.id;
            csoport.nev = kat.nev;
            csoport.kategoriaId = kat.id;
            csoport.szuloId = szuloKategoriaId;
            csoport.figyeltId = figyeltId;
            csoport.eloLeszarmazott = true;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode(csoport);
            szuloNode.add(node);
            katalogusAlmappaEpít(node, kat.id, figyeltId, gyerekek);
        }
    }

    private static Csoport csoportMasolat(Csoport forras) {
        Csoport cel = new Csoport();
        cel.id = forras.id;
        cel.nev = forras.nev;
        cel.szuloId = forras.szuloId;
        cel.kategoriaId = forras.kategoriaId;
        cel.sorrend = forras.sorrend;
        return cel;
    }

    private DefaultMutableTreeNode csavarCsomopont(DefaultMutableTreeNode node) {
        DefaultMutableTreeNode csavar = csavarKeres(node);
        if (csavar != null) {
            return csavar;
        }
        return node.getChildCount() > 0 ? (DefaultMutableTreeNode) node.getChildAt(0) : node;
    }

    private DefaultMutableTreeNode csavarKeres(DefaultMutableTreeNode node) {
        if (node.getUserObject() instanceof Csoport csoport
                && csoport.nev != null
                && csoport.nev.toLowerCase(Locale.ROOT).contains("csavar")) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode talalat = csavarKeres((DefaultMutableTreeNode) node.getChildAt(i));
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    /** Minden figyelt ág kategória-azonosítója. */
    private List<Integer> osszesFigyeltKategoriaIdk() {
        List<Integer> ids = new ArrayList<>();
        gyujtKategoria(figyeltGyoker, ids);
        return ids;
    }

    private void gyujtKategoria(DefaultMutableTreeNode node, List<Integer> ids) {
        if (node.getUserObject() instanceof Csoport csoport && csoport.kategoriaId != null && csoport.kategoriaId > 0) {
            ids.add(csoport.kategoriaId);
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            gyujtKategoria((DefaultMutableTreeNode) node.getChildAt(i), ids);
        }
    }

    private Csoport kijeloltCsoport() {
        int[] sorok = arTabla.getSelectedRows();
        for (int nezet : sorok) {
            int modell = arTabla.convertRowIndexToModel(nezet);
            if (modell >= 0 && modell < tablaSorok.size()) {
                TablaSor sor = tablaSorok.get(modell);
                if (sor.kategoria) {
                    return sor.csoport;
                }
            }
        }
        return null;
    }

    private void kategoriaSorKattintas(int nezetSor) {
        if (nezetSor < 0) {
            return;
        }
        int modell = arTabla.convertRowIndexToModel(nezetSor);
        if (modell < 0 || modell >= tablaSorok.size()) {
            return;
        }
        TablaSor sor = tablaSorok.get(modell);
        if (!sor.kategoria || sor.csoport == null) {
            return;
        }
        String kulcs = csoportKulcs(sor.csoport);
        if (kinyitottCsoportok.contains(kulcs)) {
            kinyitottCsoportok.remove(kulcs);
        } else {
            kinyitottCsoportok.add(kulcs);
        }
        tablaSzerkesztesLeallit();
        tablaUjra();
        if (modell < arTabla.getRowCount()) {
            arTabla.getSelectionModel().setSelectionInterval(modell, modell);
        }
    }

    private void tablaSzerkesztesLeallit() {
        if (arTabla.isEditing()) {
            TableCellEditor editor = arTabla.getCellEditor();
            if (editor != null) {
                editor.cancelCellEditing();
            }
        }
        // Összecsukáskor / újratöltéskor a lebegő mennyiség+Kosár komponensek eltűnjenek.
        arTabla.removeEditor();
    }

    private void kategoriaHozzaadas() {
        JTree valaszto = new JTree();
        Funkciok.TermekKategoriaListaLeker(foAblak, valaszto, false);
        valaszto.expandRow(0);
        JScrollPane gorgeto = new JScrollPane(valaszto);
        gorgeto.setPreferredSize(new Dimension(380, 440));
        int valasz = JOptionPane.showConfirmDialog(this, gorgeto, "Figyelt kategória hozzáadása",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION || valaszto.getSelectionPath() == null) {
            return;
        }
        Object utolso = valaszto.getSelectionPath().getLastPathComponent();
        if (!(utolso instanceof DefaultMutableTreeNode node) || !(node.getUserObject() instanceof Funkciok.Category kategoria)
                || kategoria.getId() <= 0) {
            JOptionPane.showMessageDialog(this, "Válassz egy konkrét termék-kategóriát.", "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            if (tarolo.kategoriaMarFigyelt(kategoria.getId())) {
                JOptionPane.showMessageDialog(this,
                        "Ez a kategória már szerepel a figyelőlistán, vagy egy figyelt ág része.",
                        "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            tarolo.ujCsoport(kategoria.getNev(), null, kategoria.getId());
            kategoriaFaBetolt();
            termekekBetolt();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void kategoriaElvetel() {
        Csoport csoport = kijeloltCsoport();
        if (csoport == null) {
            return;
        }
        int torlendoId = csoport.figyeltId > 0 ? csoport.figyeltId : csoport.id;
        if (torlendoId <= 0) {
            return;
        }
        String uzenet = csoport.eloLeszarmazott
                ? "A(z) " + csoport.nev + " a figyelt katalógus-ág része.\nLeveszed a teljes figyelt ágat a listáról?"
                : "Leveszed a figyelőlistáról: " + csoport.nev + "?";
        int valasz = JOptionPane.showConfirmDialog(this, uzenet, "Árfigyelő", JOptionPane.OK_CANCEL_OPTION);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            tarolo.torolCsoport(torlendoId);
            kategoriaFaBetolt();
            termekekBetolt();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void termekekBetolt() {
        try {
            String szuro = kereses.getText();
            List<Integer> kategoriaIds = osszesFigyeltKategoriaIdk();
            osszes = tarolo.termekek(kategoriaIds, szuro);
            termekekKatSzerint.clear();
            for (TermekSor sor : osszes) {
                termekekKatSzerint.computeIfAbsent(sor.kategoriaId, k -> new ArrayList<>()).add(sor);
            }
            if (szuro != null && !szuro.isBlank()) {
                for (TermekSor sor : osszes) {
                    if (sor.kategoriaId > 0) {
                        kinyitottCsoportok.add("k:" + sor.kategoriaId);
                    }
                }
                for (int i = 0; i < figyeltGyoker.getChildCount(); i++) {
                    DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) figyeltGyoker.getChildAt(i);
                    if (gyerek.getUserObject() instanceof Csoport c) {
                        kinyitottCsoportok.add(csoportKulcs(c));
                        kinyitOsszesLeszarmazott(gyerek);
                    }
                }
            }
            List<Integer> ids = new ArrayList<>();
            for (TermekSor sor : osszes) {
                ids.add(sor.id);
            }
            arak.clear();
            arak.putAll(tarolo.arak(ids));
            tablaUjra();
        } catch (SQLException ex) {
            allapot.setText("A termékek betöltése nem sikerült: " + ex.getMessage());
        }
    }

    private void kinyitOsszesLeszarmazott(DefaultMutableTreeNode node) {
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) node.getChildAt(i);
            if (gyerek.getUserObject() instanceof Csoport c) {
                kinyitottCsoportok.add(csoportKulcs(c));
            }
            kinyitOsszesLeszarmazott(gyerek);
        }
    }

    private void betoltArak() {
        try {
            List<Integer> ids = new ArrayList<>();
            for (TermekSor sor : osszes) {
                ids.add(sor.id);
            }
            arak.clear();
            arak.putAll(tarolo.arak(ids));
            tablaUjra();
        } catch (SQLException ex) {
            allapot.setText("Az árak frissítése nem sikerült: " + ex.getMessage());
        }
    }

    private void tablaUjra() {
        tablaSzerkesztesLeallit();
        arTabla.setRowSorter(null);
        List<Webshop> oszlopok = new ArrayList<>();
        for (Webshop shop : shopok) {
            if (shop.aktiv) {
                oszlopok.add(shop);
            }
        }
        String[] fejek = new String[3 + oszlopok.size() + 2];
        fejek[0] = "Termék / kategória";
        fejek[1] = "Egység";
        fejek[2] = "Saját nettó";
        for (int i = 0; i < oszlopok.size(); i++) {
            fejek[ELSO_BOLT_OSZLOP + i] = oszlopok.get(i).fejlec();
        }
        fejek[fejek.length - 2] = "Legolcsóbb";
        fejek[fejek.length - 1] = "Megtakarítás";
        arModel.setColumnIdentifiers(fejek);
        arModel.setRowCount(0);
        tablaSorok = new ArrayList<>();
        for (int i = 0; i < figyeltGyoker.getChildCount(); i++) {
            faSorokHozzaad((DefaultMutableTreeNode) figyeltGyoker.getChildAt(i), 0, oszlopok);
        }
        int termekDb = 0;
        int olcsobbDb = 0;
        for (TablaSor sor : tablaSorok) {
            if (sor.kategoria) {
                arModel.addRow(kategoriaSorObjektumok(sor, oszlopok.size()));
            } else {
                termekDb++;
                if (olcsobb(sor.termek, oszlopok)) {
                    olcsobbDb++;
                }
                arModel.addRow(sorObjektumok(sor.termek, oszlopok, sor.szint));
            }
        }
        arTabla.getColumnModel().getColumn(0).setPreferredWidth(340);
        arTabla.getColumnModel().getColumn(0).setCellRenderer(new FaCellaRajzolo());
        arTabla.getColumnModel().getColumn(1).setPreferredWidth(72);
        arTabla.getColumnModel().getColumn(1).setMaxWidth(90);
        JComboBox<EgysegMegjelenites> egysegSzerkeszto = new JComboBox<>(EgysegMegjelenites.values());
        arTabla.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(egysegSzerkeszto));
        arTabla.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int modell = table.convertRowIndexToModel(row);
                boolean kat = modell >= 0 && modell < tablaSorok.size() && tablaSorok.get(modell).kategoria;
                if (modell >= 0 && modell < tablaSorok.size() && !kat
                        && tablaSorok.get(modell).termek != null) {
                    TermekSor t = tablaSorok.get(modell).termek;
                    setText(megjelenitettEgysegNev(t, sorEgyseg(t), atvaltoFaktor(t, aktivShopok())));
                } else {
                    setText("");
                }
                if (!isSelected) {
                    setBackground(kat ? KATEGORIA_HATTER : (row % 2 == 0 ? Color.WHITE : ZEBRA));
                }
                setBorder(new EmptyBorder(4, 6, 4, 6));
                return c;
            }
        });
        arTabla.getColumnModel().getColumn(2).setPreferredWidth(110);
        arTabla.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int modell = table.convertRowIndexToModel(row);
                boolean kat = modell >= 0 && modell < tablaSorok.size() && tablaSorok.get(modell).kategoria;
                setHorizontalAlignment(CENTER);
                setFont(getFont().deriveFont(Font.BOLD, 13f));
                if (!isSelected) {
                    setBackground(kat ? KATEGORIA_HATTER : (row % 2 == 0 ? Color.WHITE : ZEBRA));
                }
                setBorder(new EmptyBorder(4, 6, 4, 6));
                return c;
            }
        });
        if (arTabla.getTableHeader() != null) {
            arTabla.getTableHeader().setPreferredSize(new Dimension(10, 36));
            arTabla.getTableHeader().setFont(arTabla.getTableHeader().getFont().deriveFont(Font.BOLD, 13f));
        }
        BoltArRajzolo boltRajzolo = new BoltArRajzolo();
        ArCellaRajzolo megtakaritasRajzolo = new ArCellaRajzolo();
        for (int i = 0; i < oszlopok.size(); i++) {
            arTabla.getColumnModel().getColumn(ELSO_BOLT_OSZLOP + i).setPreferredWidth(186);
            arTabla.getColumnModel().getColumn(ELSO_BOLT_OSZLOP + i).setMinWidth(170);
            arTabla.getColumnModel().getColumn(ELSO_BOLT_OSZLOP + i).setCellRenderer(boltRajzolo);
            arTabla.getColumnModel().getColumn(ELSO_BOLT_OSZLOP + i).setCellEditor(new BoltArSzerkeszto());
        }
        arTabla.getColumnModel().getColumn(fejek.length - 2).setPreferredWidth(140);
        arTabla.getColumnModel().getColumn(fejek.length - 1).setPreferredWidth(120);
        arTabla.getColumnModel().getColumn(fejek.length - 1).setCellRenderer(megtakaritasRajzolo);
        termekSorMagassagBeallit();
        boolean keresesVan = kereses.getText() != null && !kereses.getText().isBlank();
        osszegzes.setText((keresesVan ? "Keresés" : "Figyelt kategóriák")
                + "   ·   " + termekDb + " látható termék   ·   "
                + oszlopok.size() + " webshop   ·   " + olcsobbDb + " helyen olcsóbb kívül");
        arTabla.setAutoCreateRowSorter(false);
    }

    /** Terméksorok magasak (ár + mennyiség), kategória-sorok rövidek. */
    private void termekSorMagassagBeallit() {
        arTabla.putClientProperty("AppTheme.rowHeight", TERMEK_SOR_MAGASSAG);
        arTabla.setRowHeight(TERMEK_SOR_MAGASSAG);
        for (int i = 0; i < tablaSorok.size(); i++) {
            if (tablaSorok.get(i).kategoria) {
                arTabla.setRowHeight(i, KATEGORIA_SOR_MAGASSAG);
            }
        }
    }

    private void faSorokHozzaad(DefaultMutableTreeNode node, int szint, List<Webshop> oszlopok) {
        if (!(node.getUserObject() instanceof Csoport csoport)) {
            return;
        }
        String kulcs = csoportKulcs(csoport);
        boolean kinyitva = kinyitottCsoportok.contains(kulcs);
        TablaSor katSor = new TablaSor();
        katSor.kategoria = true;
        katSor.csoport = csoport;
        katSor.szint = szint;
        katSor.kinyitva = kinyitva;
        tablaSorok.add(katSor);
        if (!kinyitva) {
            return;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            faSorokHozzaad((DefaultMutableTreeNode) node.getChildAt(i), szint + 1, oszlopok);
        }
        if (csoport.kategoriaId != null && csoport.kategoriaId > 0) {
            List<TermekSor> tetelek = termekekKatSzerint.getOrDefault(csoport.kategoriaId, List.of());
            for (TermekSor termek : tetelek) {
                if (csakOlcsobb.isSelected() && !olcsobb(termek, oszlopok)) {
                    continue;
                }
                TablaSor tSor = new TablaSor();
                tSor.kategoria = false;
                tSor.termek = termek;
                tSor.szint = szint + 1;
                tablaSorok.add(tSor);
            }
        }
    }

    private Object[] kategoriaSorObjektumok(TablaSor sor, int shopDb) {
        Object[] row = new Object[3 + shopDb + 2];
        String nyíl = sor.kinyitva ? "▼ " : "▶ ";
        String behuzas = "    ".repeat(Math.max(0, sor.szint));
        row[0] = behuzas + nyíl + (sor.csoport.nev == null ? "" : sor.csoport.nev);
        row[1] = "";
        row[2] = "";
        for (int i = 0; i < shopDb + 2; i++) {
            row[ELSO_BOLT_OSZLOP + i] = "";
        }
        return row;
    }

    private Object[] sorObjektumok(TermekSor termek, List<Webshop> oszlopok, int szint) {
        Object[] sor = new Object[3 + oszlopok.size() + 2];
        EgysegMegjelenites mod = sorEgyseg(termek);
        Double faktor = atvaltoFaktor(termek, oszlopok);
        Double sajat = atvaltottSajat(termek, mod, faktor);
        String behuzas = "    ".repeat(Math.max(0, szint));
        sor[0] = behuzas + termek.nev;
        sor[1] = mod;
        sor[2] = penz(sajat);
        Double legjobb = null;
        String legjobbNev = null;
        for (Webshop shop : oszlopok) {
            ArSor ar = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
            Double bolt = atvaltottBolt(termek, ar, mod, faktor);
            if (bolt != null && (legjobb == null || bolt < legjobb)) {
                legjobb = bolt;
                legjobbNev = shop.nev;
            }
        }
        for (int i = 0; i < oszlopok.size(); i++) {
            Webshop shop = oszlopok.get(i);
            ArSor ar = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
            ArCella cella = arCella(termek, ar, sajat, legjobb, mod, faktor);
            sor[ELSO_BOLT_OSZLOP + i] = new BoltArCella(cella, termek, shop);
        }
        sor[sor.length - 2] = legjobbNev == null ? "—" : legjobbNev;
        if (sajat != null && legjobb != null) {
            double megtakaritas = sajat - legjobb;
            ArCella.Hang hang = megtakaritas > 0.009 ? ArCella.Hang.OLCSOBB
                    : megtakaritas < -0.009 ? ArCella.Hang.DRAGABB : ArCella.Hang.SEMLEGES;
            String szoveg = (megtakaritas > 0 ? "+" : megtakaritas < 0 ? "−" : "") + penz(Math.abs(megtakaritas));
            sor[sor.length - 1] = new ArCella(szoveg,
                    "Saját nettó mínusz a legolcsóbb bolti ár a kiválasztott egységben.", hang);
        } else {
            sor[sor.length - 1] = new ArCella("—", null, ArCella.Hang.SEMLEGES);
        }
        return sor;
    }

    private static boolean arSzamit(ArSor ar) {
        if (ar == null || ar.netto == null || "ELLENORZENDO".equals(ar.allapot)) {
            return false;
        }
        return ar.jovahagyva || "KEZI".equals(ar.allapot);
    }

    private ArCella arCella(TermekSor termek, ArSor ar, Double sajat, Double legjobb,
            EgysegMegjelenites mod, Double faktor) {
        if (ar != null && "ELLENORZENDO".equals(ar.allapot)) {
            return new ArCella("ellenőrizendő", tipp(ar), ArCella.Hang.SEMLEGES);
        }
        if (ar != null && ar.netto != null && !ar.jovahagyva && !"KEZI".equals(ar.allapot)) {
            return new ArCella("ellenőrizendő", tipp(ar), ArCella.Hang.SEMLEGES);
        }
        if (ar == null || ar.netto == null) {
            if (ar != null && ar.url != null && !ar.url.isBlank()
                    && (ar.allapot == null || ar.allapot.isBlank() || "LINK".equals(ar.allapot))) {
                return new ArCella("link megvan", tipp(ar), ArCella.Hang.SEMLEGES);
            }
            if (ar != null && ar.allapot != null && !ar.allapot.isBlank() && !"LINK".equals(ar.allapot)) {
                return new ArCella(rovidAllapot(ar.allapot), tipp(ar), ArCella.Hang.SEMLEGES);
            }
            return new ArCella("link kell", "Add meg ennek a terméknek a linkjét ebben a boltban.", ArCella.Hang.SEMLEGES);
        }
        Double bolt = atvaltottBolt(termek, ar, mod, faktor);
        if (bolt == null) {
            return new ArCella("—", tipp(ar), ArCella.Hang.SEMLEGES);
        }
        String tipp = tipp(ar);
        if (faktor != null && mod != EgysegMegjelenites.DARAB) {
            tipp = (tipp == null ? "" : tipp + "\n") + "Tárolt darabár: " + penz(ar.netto)
                    + "  ·  átváltás: " + formatFaktor(faktor) + " db/doboz";
        }
        ArCella.Hang hang = ArCella.Hang.SEMLEGES;
        if (sajat != null) {
            if (bolt < sajat - 0.009) {
                hang = Math.abs(bolt - (legjobb == null ? bolt : legjobb)) < 0.009
                        ? ArCella.Hang.LEGJOBB : ArCella.Hang.OLCSOBB;
            } else if (bolt > sajat + 0.009) {
                hang = ArCella.Hang.DRAGABB;
            }
        }
        Double szazalek = null;
        if (sajat != null && sajat > 0.009) {
            szazalek = (bolt - sajat) / sajat * 100.0;
        }
        return new ArCella(penz(bolt), tipp, hang, szazalek);
    }

    private EgysegMegjelenites kivalasztottEgyseg() {
        Object ertek = egysegValaszto.getSelectedItem();
        return ertek instanceof EgysegMegjelenites mod ? mod : EgysegMegjelenites.SAJAT;
    }

    private EgysegMegjelenites sorEgyseg(TermekSor termek) {
        if (termek == null) {
            return kivalasztottEgyseg();
        }
        EgysegMegjelenites sajat = termekEgyseg.get(termek.id);
        return sajat == null ? kivalasztottEgyseg() : sajat;
    }

    private Double atvaltoFaktor(TermekSor termek, List<Webshop> oszlopok) {
        if (termek.atvalto != null && termek.atvalto > 1
                && dobozDarabPar(termek.egyseg, termek.egyseg2)) {
            return termek.atvalto;
        }
        for (Webshop shop : oszlopok) {
            ArSor ar = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
            if (ar == null) {
                continue;
            }
            Integer db = ArKereso.kiszerelesDb(ar.kiszereles);
            if (db != null && db > 1) {
                return db.doubleValue();
            }
        }
        return null;
    }

    private static boolean dobozDarabPar(String egyseg, String egyseg2) {
        return (egysegDoboz(egyseg) && egysegDarab(egyseg2))
                || (egysegDarab(egyseg) && egysegDoboz(egyseg2));
    }

    private static boolean egysegDoboz(String egyseg) {
        String n = egyseg == null ? "" : egyseg.toLowerCase(Locale.ROOT);
        return n.contains("doboz") || n.equals("dob") || n.equals("dbx");
    }

    private static boolean egysegDarab(String egyseg) {
        String n = egyseg == null ? "" : egyseg.toLowerCase(Locale.ROOT);
        return n.contains("darab") || n.equals("db") || n.equals("db.") || n.equals("pcs");
    }

    /**
     * A bolti árak darabárként vannak tárolva. Saját ár a termek.egyseg szerint.
     * SAJAT: boltokat a saját egységre váltja (összehasonlítható).
     * DARAB / DOBOZ: mindent arra az egységre.
     */
    private static Double atvaltottSajat(TermekSor termek, EgysegMegjelenites mod, Double faktor) {
        if (termek.sajatNetto == null) {
            return null;
        }
        if (faktor == null) {
            return termek.sajatNetto;
        }
        boolean sajatDoboz = egysegDoboz(termek.egyseg);
        boolean sajatDarab = egysegDarab(termek.egyseg);
        if (mod == EgysegMegjelenites.SAJAT) {
            return termek.sajatNetto;
        }
        if (mod == EgysegMegjelenites.DARAB) {
            return sajatDoboz ? kerekitAr(termek.sajatNetto / faktor) : termek.sajatNetto;
        }
        if (mod == EgysegMegjelenites.DOBOZ) {
            return sajatDarab ? kerekitAr(termek.sajatNetto * faktor) : termek.sajatNetto;
        }
        return termek.sajatNetto;
    }

    private static Double atvaltottBolt(TermekSor termek, ArSor ar, EgysegMegjelenites mod, Double faktor) {
        if (!arSzamit(ar)) {
            return null;
        }
        // Tárolt bolti ár: darabár.
        if (mod == EgysegMegjelenites.DARAB || faktor == null) {
            return ar.netto;
        }
        if (mod == EgysegMegjelenites.DOBOZ) {
            return kerekitAr(ar.netto * faktor);
        }
        // SAJAT: ha a saját egység doboz, a boltot dobozra szorozzuk.
        if (egysegDoboz(termek.egyseg)) {
            return kerekitAr(ar.netto * faktor);
        }
        return ar.netto;
    }

    private enum EgysegMegjelenites {
        SAJAT("Saját egység"),
        DARAB("Darab"),
        DOBOZ("Doboz");

        private final String felirat;

        EgysegMegjelenites(String felirat) {
            this.felirat = felirat;
        }

        @Override
        public String toString() {
            return felirat;
        }
    }

    private static String megjelenitettEgysegNev(TermekSor termek, EgysegMegjelenites mod, Double faktor) {
        if (mod == EgysegMegjelenites.DARAB) {
            return faktor == null && !egysegDarab(termek.egyseg)
                    ? szovegVagy(termek.egyseg, "—") + " (?)"
                    : "Darab";
        }
        if (mod == EgysegMegjelenites.DOBOZ) {
            return faktor == null && !egysegDoboz(termek.egyseg)
                    ? szovegVagy(termek.egyseg, "—") + " (?)"
                    : "Doboz";
        }
        return szovegVagy(termek.egyseg, "—");
    }

    private static double kerekitAr(double ertek) {
        return Math.round(ertek * 10000d) / 10000d;
    }

    private static String formatFaktor(Double faktor) {
        if (faktor == null) {
            return "—";
        }
        if (Math.abs(faktor - Math.rint(faktor)) < 0.0001) {
            return String.valueOf((long) Math.rint(faktor));
        }
        return PENZ.format(faktor);
    }

    private static String tipp(ArSor ar) {
        StringBuilder sb = new StringBuilder();
        if (ar.boltNev != null && !ar.boltNev.isBlank()) {
            sb.append(ar.boltNev);
        }
        if (ar.url != null && !ar.url.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(ar.url);
        }
        if (ar.cikkszam != null && !ar.cikkszam.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Kereső cikkszám: ").append(ar.cikkszam);
        }
        if (ar.boltCikkszam != null && !ar.boltCikkszam.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Bolti cikkszám: ").append(ar.boltCikkszam);
        }
        if (ar.belsoId != null && !ar.belsoId.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Belső azonosító: ").append(ar.belsoId);
        }
        if (ar.kiszereles != null && !ar.kiszereles.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Kiszerelés: ").append(ar.kiszereles);
        }
        if (ar.jovahagyva) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Jóváhagyott kapcsolat.");
        }
        if (ar.lekerdezve != null) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(ar.lekerdezve);
        }
        if (ar.hiba != null && !ar.hiba.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(ar.hiba);
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private static String rovidAllapot(String allapot) {
        if (allapot == null) {
            return "·";
        }
        return switch (allapot) {
            case "NINCS_CIM" -> "nincs cím";
            case "NINCS_AR" -> "nincs ár";
            case "NINCS_TERMEK" -> "nincs találat";
            case "NINCS_KATEGORIA" -> "nincs kategória";
            case "NINCS_LINK" -> "nincs link";
            case "LINK" -> "link megvan";
            case "BELEPES_HIBA" -> "belépés";
            case "HIBA" -> "hiba";
            case "ELLENORZENDO" -> "ellenőrizendő";
            case "JOVAHAGYVA" -> "jóváhagyva";
            default -> "·";
        };
    }

    private boolean olcsobb(TermekSor termek, List<Webshop> oszlopok) {
        EgysegMegjelenites mod = sorEgyseg(termek);
        Double faktor = atvaltoFaktor(termek, oszlopok);
        Double sajat = atvaltottSajat(termek, mod, faktor);
        if (sajat == null) {
            return false;
        }
        for (Webshop shop : oszlopok) {
            ArSor ar = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
            Double bolt = atvaltottBolt(termek, ar, mod, faktor);
            if (bolt != null && bolt < sajat - 0.009) {
                return true;
            }
        }
        return false;
    }

    private List<TermekSor> kivalasztottVagyLathato() {
        int[] sorok = arTabla.getSelectedRows();
        if (sorok.length == 0) {
            return new ArrayList<>(osszes);
        }
        List<TermekSor> cel = new ArrayList<>();
        for (int nezet : sorok) {
            TermekSor termek = termekASorbol(arTabla.convertRowIndexToModel(nezet));
            if (termek != null) {
                cel.add(termek);
            }
        }
        return cel;
    }

    private TermekSor termekASorbol(int modellSor) {
        if (modellSor < 0 || modellSor >= tablaSorok.size()) {
            return null;
        }
        TablaSor sor = tablaSorok.get(modellSor);
        return sor.kategoria ? null : sor.termek;
    }

    private void bauPdfBetoltes() {
        try {
            tarolo.ensureBauSystemShop();
            shopokBetolt();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Webshop bau;
        try {
            bau = tarolo.bauSystemShop();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (bau == null) {
            JOptionPane.showMessageDialog(this, "A Bau System bolt nem található.", "Árfigyelő", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser valaszto = new JFileChooser();
        valaszto.setDialogTitle("Bau System PDF árlista");
        valaszto.setFileFilter(new FileNameExtensionFilter("PDF", "pdf"));
        if (valaszto.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fajl = valaszto.getSelectedFile();
        allapot.setText("PDF beolvasása…");
        new SwingWorker<PdfImportEredmeny, Void>() {
            private String hiba;

            @Override
            protected PdfImportEredmeny doInBackground() {
                try {
                    List<BauPdfParser.Tetel> tetelek = BauPdfParser.fajlbol(fajl);
                    return tarolo.importBauPdf(bau.id, fajl.getName(), tetelek, null);
                } catch (Exception ex) {
                    hiba = ex.getMessage();
                    return null;
                }
            }

            @Override
            protected void done() {
                try {
                    PdfImportEredmeny eredmeny = get();
                    if (eredmeny == null) {
                        allapot.setText("PDF betöltés sikertelen.");
                        JOptionPane.showMessageDialog(ArfigyeloAblak.this,
                                hiba == null ? "Ismeretlen hiba." : hiba,
                                "PDF árlista", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    betoltArak();
                    String uzenet = eredmeny.tetelDb + " tétel a PDF-ből.\n"
                            + eredmeny.ujDb + " új · "
                            + eredmeny.arValtozottDb + " árváltozás · "
                            + eredmeny.elhunytDb + " hiányzik az új listából · "
                            + eredmeny.parositottFrissitve + " párosított ár frissült.";
                    if (!eredmeny.elhunytCikkek.isEmpty()) {
                        uzenet += "\n\nHiányzó példák: "
                                + String.join(", ", eredmeny.elhunytCikkek.subList(0,
                                        Math.min(8, eredmeny.elhunytCikkek.size())));
                    }
                    allapot.setText("Bau PDF betöltve: " + eredmeny.tetelDb + " tétel.");
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this, uzenet, "PDF árlista",
                            JOptionPane.INFORMATION_MESSAGE);
                    if (!eredmeny.arValtozasok.isEmpty()) {
                        List<ArValtozas> valtozasok = new ArrayList<>();
                        for (ArfigyeloTarolo.PdfArValtozas v : eredmeny.arValtozasok) {
                            valtozasok.add(new ArValtozas(
                                    v.nev == null || v.nev.isBlank() ? v.cikkszam : v.nev,
                                    BauPdfParser.BAU_SHOP_NEV,
                                    v.regiNetto,
                                    v.ujNetto));
                        }
                        // Csak párosított tételek; emelkedés és csökkenés egyaránt.
                        arValtozasJelzes(valtozasok);
                    }
                } catch (Exception ex) {
                    allapot.setText("PDF betöltés megszakadt.");
                    JOptionPane.showMessageDialog(ArfigyeloAblak.this, ex.getMessage(),
                            "PDF árlista", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void bauParositas(TermekSor termek, Webshop shop) {
        ArSor meglevo = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
        JTextField kereso = new JTextField(20);
        if (meglevo != null && !ures(meglevo.boltCikkszam)) {
            kereso.setText(meglevo.boltCikkszam);
        } else if (meglevo != null && !ures(meglevo.cikkszam)) {
            kereso.setText(meglevo.cikkszam);
        }
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Cikkszám", "Alt", "Megnevezés", "Egység", "Nettó", "Kiszerelés"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tabla = new JTable(model);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        List<PdfTetel> talalatok = new ArrayList<>();
        Runnable frissit = () -> {
            model.setRowCount(0);
            talalatok.clear();
            try {
                talalatok.addAll(tarolo.pdfTetelek(shop.id, true, kereso.getText()));
                for (PdfTetel t : talalatok) {
                    model.addRow(new Object[]{
                        t.cikkszam,
                        szovegVagy(t.altCikkszam, "—"),
                        t.nev,
                        szovegVagy(t.egyseg, "—"),
                        penz(t.netto),
                        szovegVagy(t.kiszereles, "—")
                    });
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Bau System", JOptionPane.WARNING_MESSAGE);
            }
        };
        JButton keresGomb = new JButton("Keresés");
        keresGomb.addActionListener(e -> frissit.run());
        kereso.addActionListener(e -> frissit.run());
        frissit.run();
        JLabel leiras = new JLabel("<html><body style='width:860px'>Válaszd ki a Bau System PDF tételt a(z) <b>"
                + htmlEscape(termek.nev) + "</b> termékhez.<br>"
                + "A párosítás a cikkszámon marad; új PDF-nél az ár frissül.</body></html>");
        leiras.setBorder(new EmptyBorder(0, 0, 8, 0));
        JPanel keresSor = new JPanel(new BorderLayout(8, 0));
        keresSor.add(new JLabel("PDF cikkszám / név:"), BorderLayout.WEST);
        keresSor.add(kereso, BorderLayout.CENTER);
        keresSor.add(keresGomb, BorderLayout.EAST);
        JPanel fejlec = new JPanel(new BorderLayout(0, 8));
        fejlec.add(leiras, BorderLayout.NORTH);
        fejlec.add(keresSor, BorderLayout.SOUTH);
        JScrollPane tablaGorgeto = new JScrollPane(tabla);
        tablaGorgeto.setPreferredSize(new Dimension(900, 340));
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(4, 4, 4, 4));
        panel.add(fejlec, BorderLayout.NORTH);
        panel.add(tablaGorgeto, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(920, 460));
        Object[] gombok = {"Jóváhagyás", "Mégse"};
        int valasz = JOptionPane.showOptionDialog(this, panel, "Bau System párosítás",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, gombok, gombok[0]);
        if (valasz != 0) {
            return;
        }
        int nezet = tabla.getSelectedRow();
        if (nezet < 0) {
            JOptionPane.showMessageDialog(this, "Jelölj ki egy PDF tételt.", "Bau System", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modell = tabla.convertRowIndexToModel(nezet);
        if (modell < 0 || modell >= talalatok.size()) {
            return;
        }
        PdfTetel valasztott = talalatok.get(modell);
        ArSor mentendo = new ArSor();
        mentendo.termekId = termek.id;
        mentendo.webshopId = shop.id;
        mentendo.kereso = termek.nev;
        mentendo.url = ArfigyeloTarolo.pdfTetelUrl(valasztott.cikkszam);
        mentendo.cikkszam = valasztott.cikkszam;
        mentendo.boltCikkszam = valasztott.cikkszam;
        mentendo.belsoId = valasztott.altCikkszam;
        mentendo.kiszereles = valasztott.kiszereles;
        mentendo.boltNev = valasztott.nev;
        mentendo.netto = valasztott.netto;
        mentendo.jovahagyva = true;
        mentendo.allapot = valasztott.netto == null ? "NINCS_AR" : "JOVAHAGYVA";
        mentendo.hiba = valasztott.aktiv ? null : "A tétel jelenleg nem aktív a PDF katalógusban.";
        try {
            tarolo.mentAr(mentendo);
            betoltArak();
            allapot.setText("Bau párosítva: " + termek.nev + " → " + valasztott.cikkszam);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Bau System", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void boltSzerkesztesKesleltetesTorlese() {
        if (boltSzerkesztesKeslelteto != null) {
            boltSzerkesztesKeslelteto.stop();
            boltSzerkesztesKeslelteto = null;
        }
    }

    /** Szerkesztő indítás késleltetés nélkül (a Timer hívja). */
    private void arTablaEditAzonnal(int nezetSor, int nezetOszlop, Point tablaPont) {
        boltSzerkesztesKesleltetesTorlese();
        boltSzerkesztesKattintasPont = tablaPont;
        arTabla.editCellAt(nezetSor, nezetOszlop);
    }

    private void kapcsolatSzerkesztes(int nezetSor, int nezetOszlop) {
        if (nezetSor < 0 || nezetOszlop < 0) {
            return;
        }
        int modellSor = arTabla.convertRowIndexToModel(nezetSor);
        int modellOszlop = arTabla.convertColumnIndexToModel(nezetOszlop);
        List<Webshop> aktiv = aktivShopok();
        int shopIndex = modellOszlop - ELSO_BOLT_OSZLOP;
        TermekSor termek = termekASorbol(modellSor);
        if (termek == null || shopIndex < 0 || shopIndex >= aktiv.size()) {
            return;
        }
        kapcsolatSzerkesztes(termek, aktiv.get(shopIndex));
    }

    private void kapcsolatSzerkesztes(TermekSor termek, Webshop shop) {
        if (termek == null || shop == null) {
            return;
        }
        boltSzerkesztesKesleltetesTorlese();
        tablaSzerkesztesLeallit();
        if (ArfigyeloTarolo.pdfForras(shop)) {
            bauParositas(termek, shop);
            return;
        }
        ArSor meglevo = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
        JTextField keresoMezo = new JTextField(meglevo != null && meglevo.kereso != null && !meglevo.kereso.isBlank()
                ? meglevo.kereso : termek.nev);
        JTextField urlMezo = new JTextField(meglevo == null || meglevo.url == null ? "" : meglevo.url);
        JTextField cikkMezo = new JTextField(meglevo == null || meglevo.cikkszam == null ? "" : meglevo.cikkszam);
        cikkMezo.setToolTipText("Ha kitöltöd, a lekérés után csak azok a tételek látszanak, "
                + "amelyek cikkszáma tartalmazza. Üresen minden tétel megjelenik.");
        JTextField arMezo = new JTextField(meglevo == null || meglevo.netto == null ? "" : PENZ.format(meglevo.netto));
        JPanel panel = new JPanel(new GridBagLayout());
        int sor = 0;
        sor = urlapSor(panel, sor, "Saját név a listán", keresoMezo);
        sor = urlapSor(panel, sor, "Lista webcíme", urlMezo);
        sor = urlapSor(panel, sor, "Cikkszám", cikkMezo);
        urlapSor(panel, sor, "Kézi nettó ár", arMezo);
        Object[] valasztas = {"Mentés", "Lekérés", "Mégse"};
        int valasz = JOptionPane.showOptionDialog(this, panel, shop.nev + " — " + termek.nev,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, valasztas, valasztas[0]);
        if (valasz == 0 || valasz == 1) {
            ArSor mentendo = new ArSor();
            mentendo.termekId = termek.id;
            mentendo.webshopId = shop.id;
            mentendo.kereso = keresoMezo.getText().trim();
            mentendo.url = urlMezo.getText().trim();
            mentendo.cikkszam = cikkMezo.getText().trim();
            parositasAtvesz(mentendo, meglevo);
            mentendo.boltNev = meglevo == null ? null : meglevo.boltNev;
            if (arMezo.getText().isBlank()) {
                mentendo.netto = meglevo == null ? null : meglevo.netto;
                mentendo.allapot = meglevo == null ? null : meglevo.allapot;
                mentendo.hiba = meglevo == null ? null : meglevo.hiba;
            } else {
                mentendo.netto = ArLekero.szam(arMezo.getText().replace("Ft", ""));
                mentendo.allapot = "KEZI";
            }
            try {
                tarolo.mentAr(mentendo);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (valasz == 1) {
                egyArLekerese(termek, shop, mentendo);
            } else {
                betoltArak();
            }
        }
    }

    private List<Webshop> aktivShopok() {
        List<Webshop> aktiv = new ArrayList<>();
        for (Webshop shop : shopok) {
            if (shop.aktiv) {
                aktiv.add(shop);
            }
        }
        return aktiv;
    }

    private void webshopLinkek() {
        int[] sorok = arTabla.getSelectedRows();
        if (sorok.length != 1) {
            JOptionPane.showMessageDialog(this, "Jelölj ki egy terméket, és add meg a webshopos linkjeit.",
                    "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        TermekSor termek = termekASorbol(arTabla.convertRowIndexToModel(sorok[0]));
        if (termek == null) {
            JOptionPane.showMessageDialog(this, "Jelölj ki egy termék sort (nem kategóriát).",
                    "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<Webshop> aktiv = aktivShopok();
        if (aktiv.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Előbb vegyél fel webshopot a Webshopok és belépés fülön.",
                    "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JPanel form = new JPanel(new GridBagLayout());
        JLabel seged = new JLabel("<html>A link egy listaoldal is lehet. A kereső cikkszám szűkít, "
                + "de a KOELNER-rel végződő cikkszám külön termék: azt nem vágjuk le. "
                + "Webshoponként egy bolti rekordot lehet jóváhagyni. Árfrissítéskor azt a rekordot keressük, "
                + "belső azonosító, teljes cikkszám, megnevezés és kiszerelés alapján.</html>");
        GridBagConstraints segedC = jel(0);
        segedC.gridwidth = 2;
        segedC.fill = GridBagConstraints.HORIZONTAL;
        form.add(seged, segedC);
        List<JTextField> linkMezok = new ArrayList<>();
        List<JTextField> cikkMezok = new ArrayList<>();
        List<JTextField> boltCikkMezok = new ArrayList<>();
        List<JTextField> belsoMezok = new ArrayList<>();
        List<JTextField> kiszerelesMezok = new ArrayList<>();
        List<JTextField> kartonMezok = new ArrayList<>();
        List<JCheckBox> jovahagyasMezok = new ArrayList<>();
        int sor = 1;
        for (Webshop shop : aktiv) {
            ArSor meglevo = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
            JLabel fejlec = new JLabel(shop.nev + (ArfigyeloTarolo.pdfForras(shop) ? " (PDF)" : ""));
            fejlec.setFont(fejlec.getFont().deriveFont(java.awt.Font.BOLD));
            GridBagConstraints fejC = jel(sor);
            fejC.gridwidth = 2;
            form.add(fejlec, fejC);
            sor++;
            if (ArfigyeloTarolo.pdfForras(shop)) {
                JButton bauGomb = new JButton("Bau PDF tétel párosítása…");
                bauGomb.addActionListener(e -> bauParositas(termek, shop));
                GridBagConstraints bauC = jel(sor);
                bauC.gridwidth = 2;
                form.add(bauGomb, bauC);
                sor++;
                JLabel info = new JLabel(meglevo != null && meglevo.jovahagyva
                        ? ("Párosítva: " + szovegVagy(meglevo.boltCikkszam, "—") + " · " + penz(meglevo.netto))
                        : "Még nincs jóváhagyott Bau PDF kapcsolat.");
                GridBagConstraints infoC = jel(sor);
                infoC.gridwidth = 2;
                form.add(info, infoC);
                sor++;
                linkMezok.add(new JTextField(meglevo == null || meglevo.url == null ? "" : meglevo.url));
                cikkMezok.add(new JTextField(meglevo == null || meglevo.cikkszam == null ? "" : meglevo.cikkszam));
                boltCikkMezok.add(new JTextField(meglevo == null || meglevo.boltCikkszam == null ? "" : meglevo.boltCikkszam));
                belsoMezok.add(new JTextField(meglevo == null || meglevo.belsoId == null ? "" : meglevo.belsoId));
                kiszerelesMezok.add(new JTextField(meglevo == null || meglevo.kiszereles == null ? "" : meglevo.kiszereles));
                kartonMezok.add(new JTextField(meglevo != null && meglevo.kartonDb != null ? String.valueOf(meglevo.kartonDb) : ""));
                jovahagyasMezok.add(new JCheckBox("", meglevo != null && meglevo.jovahagyva));
                continue;
            }
            JTextField link = new JTextField(meglevo == null || meglevo.url == null ? "" : meglevo.url);
            JTextField cikk = new JTextField(meglevo == null || meglevo.cikkszam == null ? "" : meglevo.cikkszam);
            JTextField boltCikk = new JTextField(meglevo == null || meglevo.boltCikkszam == null ? "" : meglevo.boltCikkszam);
            JTextField belso = new JTextField(meglevo == null || meglevo.belsoId == null ? "" : meglevo.belsoId);
            JTextField kiszereles = new JTextField(meglevo == null || meglevo.kiszereles == null ? "" : meglevo.kiszereles);
            Integer kartonJavaslat = meglevo != null && meglevo.kartonDb != null
                    ? meglevo.kartonDb
                    : ArKereso.kartonDb(
                            meglevo == null ? null : meglevo.boltNev,
                            meglevo == null ? null : meglevo.kiszereles,
                            termek.nev);
            JTextField karton = new JTextField(kartonJavaslat == null ? "" : String.valueOf(kartonJavaslat));
            karton.setToolTipText("Karton darabszám ehhez a termékhez (pl. 8000 vagy 16000). "
                    + "A Karton gomb ebből emel a kosár mezőben.");
            JCheckBox jovahagyva = new JCheckBox("Jóváhagyott kapcsolat", meglevo != null && meglevo.jovahagyva);
            linkMezok.add(link);
            cikkMezok.add(cikk);
            boltCikkMezok.add(boltCikk);
            belsoMezok.add(belso);
            kiszerelesMezok.add(kiszereles);
            kartonMezok.add(karton);
            jovahagyasMezok.add(jovahagyva);
            sor = urlapSor(form, sor, "Link", link);
            sor = urlapSor(form, sor, "Kereső cikkszám", cikk);
            sor = urlapSor(form, sor, "Teljes bolti cikkszám", boltCikk);
            sor = urlapSor(form, sor, "Belső azonosító", belso);
            sor = urlapSor(form, sor, "Kiszerelés", kiszereles);
            sor = urlapSor(form, sor, "Karton (db)", karton);
            GridBagConstraints jeloloC = jel(sor);
            jeloloC.gridwidth = 2;
            form.add(jovahagyva, jeloloC);
            sor++;
        }
        JScrollPane gorgeto = new JScrollPane(form);
        gorgeto.setPreferredSize(new Dimension(720, Math.min(640, 140 + aktiv.size() * 168)));
        int valasz = JOptionPane.showConfirmDialog(this, gorgeto, "Webshop linkek — " + termek.nev,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            for (int i = 0; i < aktiv.size(); i++) {
                Webshop shop = aktiv.get(i);
                if (ArfigyeloTarolo.pdfForras(shop)) {
                    continue;
                }
                ArSor meglevo = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
                ArSor mentendo = new ArSor();
                mentendo.termekId = termek.id;
                mentendo.webshopId = shop.id;
                mentendo.url = linkMezok.get(i).getText().trim();
                mentendo.cikkszam = cikkMezok.get(i).getText().trim();
                mentendo.boltCikkszam = boltCikkMezok.get(i).getText().trim();
                mentendo.belsoId = belsoMezok.get(i).getText().trim();
                mentendo.kiszereles = kiszerelesMezok.get(i).getText().trim();
                mentendo.kartonDb = parsePozitivEgesz(kartonMezok.get(i).getText());
                mentendo.jovahagyva = jovahagyasMezok.get(i).isSelected()
                        && (!mentendo.boltCikkszam.isEmpty() || !mentendo.belsoId.isEmpty());
                mentendo.kereso = meglevo == null ? termek.nev : meglevo.kereso;
                mentendo.boltNev = meglevo == null ? null : meglevo.boltNev;
                mentendo.netto = mentendo.jovahagyva && meglevo != null ? meglevo.netto : null;
                mentendo.hiba = mentendo.url.isEmpty() ? null : (meglevo == null ? null : meglevo.hiba);
                if (mentendo.jovahagyva) {
                    mentendo.allapot = "JOVAHAGYVA";
                } else if (!mentendo.boltCikkszam.isEmpty() || !mentendo.belsoId.isEmpty()) {
                    mentendo.allapot = "ELLENORZENDO";
                    mentendo.netto = null;
                } else if (mentendo.url.isEmpty()) {
                    mentendo.allapot = null;
                } else if (meglevo != null && "KEZI".equals(meglevo.allapot) && meglevo.netto != null) {
                    mentendo.allapot = "KEZI";
                    mentendo.netto = meglevo.netto;
                } else {
                    mentendo.allapot = "LINK";
                    mentendo.netto = null;
                }
                tarolo.mentAr(mentendo);
            }
            betoltArak();
            allapot.setText("A linkek mentve: " + termek.nev);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void arakLekerese(List<TermekSor> termekek, boolean automata) {
        if (lekeresFut) {
            return;
        }
        List<Webshop> aktiv = aktivShopok();
        if (aktiv.isEmpty()) {
            if (!automata) {
                JOptionPane.showMessageDialog(this, "Nincs aktív webshop. Vedd fel a Webshopok és belépés fülön.",
                        "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        List<Feladat> feladatok = new ArrayList<>();
        if (automata) {
            feladatok.addAll(automataFeladatok(aktiv));
        } else {
            for (TermekSor termek : termekek) {
                for (Webshop shop : aktiv) {
                    ArSor meglevo = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
                    if (rogzitettArEllenorizheto(meglevo)) {
                        feladatok.add(new Feladat(termek, shop, meglevo));
                    }
                }
            }
        }
        if (feladatok.isEmpty()) {
            if (!automata) {
                JOptionPane.showMessageDialog(this,
                        "Nincs jóváhagyott, rögzített bolti ár a kiválasztott termékekhez.\n"
                                + "Először a Webshop linkek / Ellenőrzés gombbal párosítsd és hagyd jóvá a tételeket.",
                        "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        if (!automata && feladatok.size() > 40) {
            int valasz = JOptionPane.showConfirmDialog(this,
                    feladatok.size() + " rögzített ár ellenőrzése indul. Folytatod?",
                    "Árfigyelő", JOptionPane.OK_CANCEL_OPTION);
            if (valasz != JOptionPane.OK_OPTION) {
                return;
            }
        }
        if (automata) {
            allapot.setText("Havi automata árellenőrzés indul (" + feladatok.size() + " tétel)…");
        }
        lekeresIndit(feladatok, true, automata);
    }

    private List<Feladat> automataFeladatok(List<Webshop> aktiv) {
        Map<Integer, Webshop> shopById = new HashMap<>();
        for (Webshop shop : aktiv) {
            shopById.put(shop.id, shop);
        }
        List<Feladat> feladatok = new ArrayList<>();
        try {
            for (RogzitettTetel tetel : tarolo.jovahagyottTetelek()) {
                Webshop shop = shopById.get(tetel.ar.webshopId);
                if (shop == null || !rogzitettArEllenorizheto(tetel.ar)) {
                    continue;
                }
                feladatok.add(new Feladat(tetel.termek, shop, tetel.ar));
            }
        } catch (SQLException ex) {
            allapot.setText("Automata lekérés előkészítése sikertelen: " + ex.getMessage());
        }
        return feladatok;
    }

    private static boolean rogzitettArEllenorizheto(ArSor meglevo) {
        if (meglevo == null || ures(meglevo.url) || !meglevo.jovahagyva) {
            return false;
        }
        return !ures(meglevo.belsoId) || !ures(meglevo.boltCikkszam);
    }

    /** Bau System / PDF forrás: a legutóbbi importált katalógusból frissít. */
    private ArLekero.Eredmeny pdfKataloGusbol(Feladat feladat) {
        String cikk = feladat.meglevo == null ? null : elsoNemUres(
                feladat.meglevo.boltCikkszam, feladat.meglevo.cikkszam, feladat.meglevo.belsoId);
        if (ures(cikk)) {
            return new ArLekero.Eredmeny(null, null, feladat.meglevo == null ? null : feladat.meglevo.url,
                    "NINCS_LINK", "Nincs rögzített Bau cikkszám.", List.of(), List.of(),
                    null, null, null, false, false, true);
        }
        try {
            PdfTetel tetel = tarolo.pdfTetelCikkszam(feladat.shop.id, cikk);
            if (tetel == null || !tetel.aktiv) {
                return new ArLekero.Eredmeny(null, null, ArfigyeloTarolo.pdfTetelUrl(cikk),
                        "NINCS_TERMEK", "Hiányzik az aktuális PDF katalógusból. Tölts be új árlistát.",
                        List.of(), List.of(), null, cikk, null, false, true, true);
            }
            boolean vanAr = tetel.netto != null;
            return new ArLekero.Eredmeny(tetel.netto, tetel.nev, ArfigyeloTarolo.pdfTetelUrl(tetel.cikkszam),
                    vanAr ? "JOVAHAGYVA" : "NINCS_AR",
                    vanAr ? null : "A PDF-ben nincs nettó ár / rendelésre.",
                    List.of(), List.of(), tetel.altCikkszam, tetel.cikkszam, tetel.kiszereles,
                    vanAr, true, true);
        } catch (SQLException ex) {
            return new ArLekero.Eredmeny(null, null, ArfigyeloTarolo.pdfTetelUrl(cikk),
                    "HIBA", ex.getMessage(), List.of(), List.of(),
                    null, cikk, null, false, false, true);
        }
    }

    private static String elsoNemUres(String... ertekek) {
        if (ertekek == null) {
            return null;
        }
        for (String e : ertekek) {
            if (e != null && !e.isBlank()) {
                return e.trim();
            }
        }
        return null;
    }

    private void egyArLekerese(TermekSor termek, Webshop shop, ArSor meglevo) {
        if (lekeresFut) {
            return;
        }
        lekeresIndit(List.of(new Feladat(termek, shop, meglevo)), false, false);
    }

    private void lekeresIndit(List<Feladat> feladatok, boolean arvaltozasEllenorzes, boolean automata) {
        lekeresFut = true;
        lekerGomb.setEnabled(false);
        List<EllenorzesNaplo> naplo = new ArrayList<>();
        List<ArValtozas> valtozasok = new ArrayList<>();
        new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() {
                Map<Integer, ArLekero.Munkamenet> munkamenetek = new HashMap<>();
                int i = 0;
                for (Feladat feladat : feladatok) {
                    i++;
                    publish(i + " / " + feladatok.size() + "   ·   " + feladat.termek.nev + "   ·   " + feladat.shop.nev);
                    String kereso = feladat.meglevo != null && feladat.meglevo.kereso != null && !feladat.meglevo.kereso.isBlank()
                            ? feladat.meglevo.kereso : feladat.termek.nev;
                    String url = feladat.meglevo == null ? null : feladat.meglevo.url;
                    String cikkszam = feladat.meglevo == null ? null : feladat.meglevo.cikkszam;
                    Double regiNetto = feladat.meglevo == null ? null : feladat.meglevo.netto;
                    ArLekero.Eredmeny eredmeny;
                    if (ArfigyeloTarolo.pdfForras(feladat.shop)) {
                        eredmeny = pdfKataloGusbol(feladat);
                    } else {
                        ArLekero.Munkamenet munkamenet = munkamenetek.computeIfAbsent(
                                feladat.shop.id, id -> ArLekero.munkamenet(feladat.shop));
                        eredmeny = munkamenet.leker(feladat.termek.nev, kereso, url, cikkszam,
                                feladat.meglevo == null ? null : feladat.meglevo.belsoId,
                                feladat.meglevo == null ? null : feladat.meglevo.boltCikkszam,
                                feladat.meglevo != null && feladat.meglevo.jovahagyva);
                    }
                    naplo.add(new EllenorzesNaplo(feladat.termek.id, feladat.shop.id, url,
                            feladat.shop.nev, feladat.termek.nev, kereso, cikkszam, eredmeny));
                    ArSor mentendo = new ArSor();
                    mentendo.termekId = feladat.termek.id;
                    mentendo.webshopId = feladat.shop.id;
                    mentendo.kereso = kereso;
                    mentendo.url = url;
                    mentendo.cikkszam = cikkszam;
                    parositasAtvesz(mentendo, feladat.meglevo);
                    if (feladat.meglevo != null) {
                        mentendo.boltNev = feladat.meglevo.boltNev;
                        mentendo.netto = feladat.meglevo.netto;
                        mentendo.allapot = feladat.meglevo.allapot;
                    }
                    if (eredmeny.kapcsolatIrhato) {
                        if (eredmeny.belsoId != null && !eredmeny.belsoId.isBlank()) {
                            mentendo.belsoId = eredmeny.belsoId;
                        }
                        if (eredmeny.boltCikkszam != null && !eredmeny.boltCikkszam.isBlank()) {
                            mentendo.boltCikkszam = eredmeny.boltCikkszam;
                        }
                        if (eredmeny.kiszereles != null && !eredmeny.kiszereles.isBlank()) {
                            mentendo.kiszereles = eredmeny.kiszereles;
                        }
                        if (eredmeny.boltNev != null && !eredmeny.boltNev.isBlank()) {
                            mentendo.boltNev = eredmeny.boltNev;
                        }
                    }
                    if (eredmeny.arIrhato) {
                        mentendo.netto = eredmeny.netto;
                    }
                    if (eredmeny.jovahagyva != null) {
                        mentendo.jovahagyva = eredmeny.jovahagyva;
                    }
                    mentendo.allapot = eredmeny.allapot;
                    mentendo.hiba = eredmeny.uzenet;
                    if (eredmeny.url != null && !eredmeny.url.isBlank()) {
                        mentendo.url = eredmeny.url;
                    }
                    // Termékenként rögzített kartonméret: ha még üres, név/kiszerelésből kitöltjük.
                    if (mentendo.kartonDb == null || mentendo.kartonDb <= 0) {
                        Integer karton = ArKereso.kartonDb(mentendo.boltNev, mentendo.kiszereles, feladat.termek.nev);
                        if (karton != null && karton > 0) {
                            mentendo.kartonDb = karton;
                        }
                    }
                    if ("ELLENORZENDO".equals(eredmeny.allapot) && !eredmeny.arIrhato
                            && !mentendo.jovahagyva) {
                        mentendo.netto = null;
                    }
                    if (eredmeny.arIrhato && eredmeny.netto != null && regiNetto != null
                            && Math.abs(eredmeny.netto - regiNetto) >= 0.005) {
                        valtozasok.add(new ArValtozas(
                                feladat.termek.nev,
                                feladat.shop.nev,
                                regiNetto,
                                eredmeny.netto));
                    }
                    try {
                        tarolo.mentAr(mentendo);
                    } catch (SQLException ex) {
                        publish("Mentési hiba: " + ex.getMessage());
                    }
                }
                return null;
            }

            @Override
            protected void process(List<String> darabok) {
                allapot.setText(darabok.get(darabok.size() - 1));
            }

            @Override
            protected void done() {
                lekeresFut = false;
                lekerGomb.setEnabled(true);
                boolean sikeres = false;
                try {
                    get();
                    sikeres = true;
                    if (arvaltozasEllenorzes) {
                        allapot.setText(valtozasok.isEmpty()
                                ? (automata ? "Havi automata árellenőrzés kész. Nincs árváltozás."
                                        : "Árellenőrzés kész. Nincs árváltozás.")
                                : (automata ? "Havi automata árellenőrzés kész. " : "Árellenőrzés kész. ")
                                        + valtozasok.size() + " árváltozás.");
                    } else {
                        allapot.setText("A lekérés kész.");
                    }
                } catch (Exception ex) {
                    allapot.setText("A lekérés megszakadt.");
                }
                if (sikeres && arvaltozasEllenorzes) {
                    try {
                        tarolo.mentUtolsoAutomataLekeres(LocalDateTime.now());
                    } catch (SQLException ex) {
                        allapot.setText("A lekérés kész, de az időzítő mentése nem sikerült.");
                    }
                    automataLekeresInditva = false;
                    frissitAutomataIdozito();
                }
                betoltArak();
                utolsoEllenorzes = naplo;
                utolsoArValtozasok = List.copyOf(valtozasok);
                if (arvaltozasEllenorzes) {
                    if (!valtozasok.isEmpty()) {
                        arValtozasJelzes(valtozasok);
                    }
                } else if (!naplo.isEmpty()) {
                    ellenorzesMutat(naplo);
                }
            }
        }.execute();
    }

    private void automataOraIndit() {
        frissitAutomataIdozito();
        automataEsedekesIndit();
        if (automataOra != null) {
            automataOra.stop();
        }
        automataOra = new Timer(60_000, e -> {
            frissitAutomataIdozito();
            automataEsedekesIndit();
        });
        automataOra.setRepeats(true);
        automataOra.start();
    }

    private void automataEsedekesIndit() {
        if (lekeresFut || automataLekeresInditva) {
            return;
        }
        try {
            LocalDateTime utolso = tarolo.utolsoAutomataLekeres();
            if (utolso == null) {
                // Első indításkor csak az időzítőt indítjuk, azonnali tömeges lekérés nélkül.
                tarolo.mentUtolsoAutomataLekeres(LocalDateTime.now());
                frissitAutomataIdozito();
                return;
            }
            LocalDateTime hatar = utolso.plusMonths(1);
            if (LocalDateTime.now().isBefore(hatar)) {
                return;
            }
            automataLekeresInditva = true;
            SwingUtilities.invokeLater(() -> arakLekerese(List.of(), true));
        } catch (SQLException ex) {
            automataIdozito.setText("Automata lekérés: időzítő nem olvasható");
        }
    }

    private void frissitAutomataIdozito() {
        try {
            LocalDateTime utolso = tarolo.utolsoAutomataLekeres();
            if (utolso == null) {
                automataIdozito.setText("Következő automata árlékérés: esedékes");
                return;
            }
            LocalDateTime kovetkezo = utolso.plusMonths(1);
            Duration hatralevo = Duration.between(LocalDateTime.now(), kovetkezo);
            if (hatralevo.isNegative() || hatralevo.isZero()) {
                automataIdozito.setText("Következő automata árlékérés: esedékes");
                return;
            }
            long nap = hatralevo.toDays();
            long ora = hatralevo.minusDays(nap).toHours();
            long perc = hatralevo.minusDays(nap).minusHours(ora).toMinutes();
            if (nap > 0) {
                automataIdozito.setText("Következő automata árlékérés: " + nap + " nap " + ora + " óra");
            } else if (ora > 0) {
                automataIdozito.setText("Következő automata árlékérés: " + ora + " óra " + perc + " perc");
            } else {
                automataIdozito.setText("Következő automata árlékérés: " + perc + " perc");
            }
        } catch (SQLException ex) {
            automataIdozito.setText("Automata lekérés: —");
        }
    }

    private void ellenorzesUjra() {
        if (utolsoEllenorzes == null || utolsoEllenorzes.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Még nincs lekérés. Párosításkor vagy az Árak lekérése után itt látod a letöltött oldalakat és tételeket.",
                    "Lekérés ellenőrzése", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ellenorzesMutat(utolsoEllenorzes);
    }

    private void arValtozasJelzes(List<ArValtozas> valtozasok) {
        int emelkedes = 0;
        int csokkenes = 0;
        for (ArValtozas v : valtozasok) {
            if (v.emelkedes) {
                emelkedes++;
            } else {
                csokkenes++;
            }
        }
        String uzenet = valtozasok.size() + " párosított tételnél árváltozás történt.\n"
                + emelkedes + " áremelkedés, " + csokkenes + " árcsökkenés.";
        JOptionPane.showMessageDialog(this, uzenet, "Árváltozás", JOptionPane.WARNING_MESSAGE);
        arValtozasMutat(valtozasok);
    }

    private void arValtozasMutat(List<ArValtozas> valtozasok) {
        if (arValtozasAblak != null) {
            arValtozasAblak.dispose();
        }
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Bolt", "Termék", "Régi nettó", "Új nettó", "Változás", "Irány"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (ArValtozas v : valtozasok) {
            double diff = v.ujNetto - v.regiNetto;
            String elojel = diff > 0 ? "+" : "";
            model.addRow(new Object[]{
                v.shop,
                v.termek,
                penz(v.regiNetto),
                penz(v.ujNetto),
                elojel + penz(diff),
                v.emelkedes ? "Áremelkedés" : "Árcsökkenés"
            });
        }
        JTable tabla = new JTable(model);
        tabla.setAutoCreateRowSorter(true);
        tabla.setRowHeight(24);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(140);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(360);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(120);
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int modell = table.convertRowIndexToModel(row);
                if (!isSelected && modell >= 0 && modell < valtozasok.size()) {
                    c.setBackground(valtozasok.get(modell).emelkedes ? DRÁGÁBB : OLCSÓBB);
                }
                return c;
            }
        });
        JLabel fejlec = new JLabel("Áremelkedések és árcsökkenések a legutóbbi ellenőrzés / PDF import szerint.");
        fejlec.setBorder(new EmptyBorder(8, 8, 8, 8));
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Árváltozások");
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.add(fejlec, BorderLayout.NORTH);
        dialog.add(new JScrollPane(tabla), BorderLayout.CENTER);
        dialog.setSize(980, 420);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        arValtozasAblak = dialog;
        dialog.setVisible(true);
    }

    private void ellenorzesMutat(List<EllenorzesNaplo> naplok) {
        if (ellenorzo != null) {
            ellenorzo.dispose();
        }
        DefaultTableModel lapModel = new DefaultTableModel(
                new Object[]{"Bolt", "Saját termék", "Keresett név", "Cikkszám", "Oldal címe", "Webcím", "Karakter", "Tétel", "Megjegyzés"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        DefaultTableModel tetelModel = new DefaultTableModel(
                new Object[]{"Megnevezés", "Kiszerelés", "Nettó ár"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        List<JovahagyCel> celok = new ArrayList<>();
        int oldalDb = 0;
        int tetelDb = 0;
        int megjelenitett = 0;
        boolean cikkszamSzuro = false;
        int illo = 0;
        int kivalasztott = 0;
        for (EllenorzesNaplo naplo : naplok) {
            if (naplo.lapok.isEmpty()) {
                lapModel.addRow(new Object[]{
                    naplo.shop, naplo.sajat, naplo.kereso, szovegVagy(naplo.cikkszam, "—"),
                    "—", "—", "—", 0, naplo.uzenet == null ? rovidAllapot(naplo.allapot) : naplo.uzenet
                });
            }
            for (int i = 0; i < naplo.lapok.size(); i++) {
                ArLekero.LapInfo lap = naplo.lapok.get(i);
                oldalDb++;
                String megjegyzes = lap.hiba != null ? lap.hiba : (i == 0 ? naplo.uzenet : null);
                lapModel.addRow(new Object[]{
                    naplo.shop, naplo.sajat, naplo.kereso, szovegVagy(naplo.cikkszam, "—"),
                    szovegVagy(lap.cim, "—"), szovegVagy(lap.url, "—"), lap.meret, lap.tetel,
                    szovegVagy(megjegyzes, rovidAllapot(naplo.allapot))
                });
            }
            boolean vanCikkszam = !ures(naplo.cikkszam);
            if (vanCikkszam) {
                cikkszamSzuro = true;
            }
            for (ArLekero.TetelInfo tetel : naplo.tetelek) {
                tetelDb++;
                if (vanCikkszam && !ArKereso.cikkszamBenneVan(tetel.nev, tetel.sku, naplo.cikkszam)) {
                    continue;
                }
                megjelenitett++;
                if (!vanCikkszam || tetel.cikkszamIllik) {
                    illo++;
                }
                if (tetel.kivalasztva) {
                    kivalasztott++;
                }
                tetelModel.addRow(new Object[]{
                    szovegVagy(tetel.nev, "—"),
                    szovegVagy(tetel.kiszereles, "—"),
                    penz(tetel.ar)
                });
                celok.add(new JovahagyCel(naplo, tetel));
            }
        }
        JTable lapTabla = new JTable(lapModel);
        JTable tetelTabla = new JTable(tetelModel);
        lapTabla.setAutoCreateRowSorter(true);
        tetelTabla.setAutoCreateRowSorter(true);
        lapTabla.setRowHeight(24);
        tetelTabla.setRowHeight(24);
        tetelTabla.getColumnModel().getColumn(0).setPreferredWidth(460);
        tetelTabla.getColumnModel().getColumn(1).setPreferredWidth(140);
        tetelTabla.getColumnModel().getColumn(2).setPreferredWidth(120);
        tetelTabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                    int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int modell = table.convertRowIndexToModel(row);
                boolean javasolt = modell >= 0 && modell < celok.size() && celok.get(modell).tetel.kivalasztva;
                if (!isSelected) {
                    c.setBackground(javasolt ? new Color(214, 240, 220) : table.getBackground());
                }
                return c;
            }
        });
        String osszeg = naplok.size() + " lekérés · " + oldalDb + " letöltött oldal · "
                + tetelDb + " kiolvasott tétel";
        if (cikkszamSzuro) {
            osszeg += ", ebből " + megjelenitett + " cikkszáma tartalmazza a beírt kódot";
        }
        osszeg += " · " + illo + " került az azonosításba · " + kivalasztott + " kiválasztva.";
        if (tetelDb == 0) {
            osszeg += " Nem jött ki választható tétel a boltból.";
        }
        JLabel fejlec = new JLabel(osszeg);
        fejlec.setBorder(new EmptyBorder(8, 8, 8, 8));
        JButton jovahagyGomb = new JButton("Kijelölt bolti termék jóváhagyása");
        jovahagyGomb.setToolTipText("A kijelölt bolti tételt jóváhagyja. Dupla kattintás a soron ugyanaz.");
        jovahagyGomb.addActionListener(e -> jovahagyKijelolt(tetelTabla, celok));
        tetelTabla.setToolTipText("Dupla kattintás: a sor jóváhagyása");
        tetelTabla.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() < 2) {
                    return;
                }
                int sor = tetelTabla.rowAtPoint(e.getPoint());
                if (sor < 0) {
                    return;
                }
                tetelTabla.getSelectionModel().setSelectionInterval(sor, sor);
                jovahagyKijelolt(tetelTabla, celok);
            }
        });
        JPanel also = new JPanel(new BorderLayout());
        also.add(new JScrollPane(tetelTabla), BorderLayout.CENTER);
        also.add(jovahagyGomb, BorderLayout.NORTH);
        JSplitPane osztas = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(lapTabla), also);
        osztas.setResizeWeight(0.38);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Lekérés ellenőrzése");
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.add(fejlec, BorderLayout.NORTH);
        dialog.add(osztas, BorderLayout.CENTER);
        dialog.setSize(1100, 680);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        ellenorzo = dialog;
        dialog.setVisible(true);
    }

    private static String szovegVagy(String ertek, String uresHelyett) {
        return ertek == null || ertek.isBlank() ? uresHelyett : ertek;
    }

    private static String htmlEscape(String ertek) {
        if (ertek == null || ertek.isEmpty()) {
            return "";
        }
        return ertek
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private void shopokBetolt() throws SQLException {
        shopok = tarolo.webshopok();
        shopModel.setRowCount(0);
        for (Webshop shop : shopok) {
            shopModel.addRow(new Object[]{
                shop.nev,
                shop.bejelentkezes ? "Kell" : "Nem",
                shop.aktiv ? "Igen" : "Nem",
                shop.alapUrl
            });
        }
        if (!osszes.isEmpty() || arModel.getColumnCount() > 0) {
            tablaUjra();
        }
    }

    private void shopFormba() {
        int sor = shopTabla.getSelectedRow();
        if (sor < 0) {
            return;
        }
        int modell = shopTabla.convertRowIndexToModel(sor);
        if (modell < 0 || modell >= shopok.size()) {
            return;
        }
        szerkesztett = shopok.get(modell);
        shopNev.setText(szoveg(szerkesztett.nev));
        shopUrl.setText(szoveg(szerkesztett.alapUrl));
        shopKereso.setText(szoveg(szerkesztett.keresoUrl));
        shopBelep.setSelected(szerkesztett.bejelentkezes);
        shopLogin.setText(szoveg(szerkesztett.loginUrl));
        shopUserMezo.setText(ures(szerkesztett.userMezo) ? "email" : szerkesztett.userMezo);
        shopJelszoMezo.setText(ures(szerkesztett.jelszoMezo) ? "password" : szerkesztett.jelszoMezo);
        shopUser.setText(szoveg(szerkesztett.felhasznalo));
        shopJelszo.setText("");
        shopAktiv.setSelected(szerkesztett.aktiv);
        shopMegjegyzes.setText(szoveg(szerkesztett.megjegyzes));
        jelszoAllapot.setText(ures(szerkesztett.jelszo) ? "Nincs mentett jelszó." : "Van mentett jelszó. Üresen hagyva megmarad.");
        belepesMezokAllapot();
    }

    private void ujBolt() {
        szerkesztett = null;
        shopTabla.clearSelection();
        shopNev.setText("");
        shopUrl.setText("https://");
        shopKereso.setText("");
        shopBelep.setSelected(false);
        shopLogin.setText("");
        shopUserMezo.setText("email");
        shopJelszoMezo.setText("password");
        shopUser.setText("");
        shopJelszo.setText("");
        shopAktiv.setSelected(true);
        shopMegjegyzes.setText("");
        jelszoAllapot.setText("Új bolt, a jelszó még nincs mentve.");
        belepesMezokAllapot();
        shopNev.requestFocusInWindow();
    }

    private void shopMentes() {
        String nev = shopNev.getText().trim();
        String url = shopUrl.getText().trim();
        if (nev.isEmpty() || url.isEmpty() || "https://".equals(url)) {
            JOptionPane.showMessageDialog(this, "A bolt neve és a webcíme kötelező.", "Árfigyelő", JOptionPane.WARNING_MESSAGE);
            return;
        }
        char[] jelszo = shopJelszo.getPassword();
        boolean ujJelszo = jelszo.length > 0;
        if (shopBelep.isSelected() && (szerkesztett == null || ures(szerkesztett.jelszo)) && !ujJelszo) {
            JOptionPane.showMessageDialog(this, "A belépéshez jelszó is kell.", "Árfigyelő", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Webshop shop = new Webshop();
        shop.id = szerkesztett == null ? 0 : szerkesztett.id;
        shop.nev = nev;
        shop.alapUrl = url;
        shop.keresoUrl = shopKereso.getText().trim();
        shop.bejelentkezes = shopBelep.isSelected();
        shop.loginUrl = shopLogin.getText().trim();
        shop.userMezo = shopUserMezo.getText().trim();
        shop.jelszoMezo = shopJelszoMezo.getText().trim();
        shop.felhasznalo = shopUser.getText().trim();
        shop.jelszo = ujJelszo ? new String(jelszo) : (szerkesztett == null ? "" : szerkesztett.jelszo);
        shop.aktiv = shopAktiv.isSelected();
        shop.megjegyzes = shopMegjegyzes.getText().trim();
        try {
            int id = tarolo.mentWebshop(shop, ujJelszo || shop.id <= 0);
            shopokBetolt();
            kijelolShop(id);
            allapot.setText("A bolt mentve.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
        } finally {
            java.util.Arrays.fill(jelszo, '\0');
        }
    }

    private void shopTorles() {
        if (szerkesztett == null || szerkesztett.id <= 0) {
            return;
        }
        int valasz = JOptionPane.showConfirmDialog(this,
                "Törlöd a(z) " + szerkesztett.nev + " boltot és a hozzá mentett árakat?",
                "Árfigyelő", JOptionPane.OK_CANCEL_OPTION);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            tarolo.torolWebshop(szerkesztett.id);
            szerkesztett = null;
            ujBolt();
            shopokBetolt();
            betoltArak();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void kijelolShop(int id) {
        for (int i = 0; i < shopok.size(); i++) {
            if (shopok.get(i).id == id) {
                int nezet = shopTabla.convertRowIndexToView(i);
                shopTabla.getSelectionModel().setSelectionInterval(nezet, nezet);
                return;
            }
        }
    }

    private static String penz(Double ertek) {
        if (ertek == null) {
            return "—";
        }
        return PENZ.format(ertek) + " Ft";
    }

    private static DecimalFormat penzFormatum() {
        DecimalFormatSymbols jelek = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("hu-HU"));
        DecimalFormat formatum = new DecimalFormat("#,##0.##", jelek);
        return formatum;
    }

    private static String szoveg(String ertek) {
        return ertek == null ? "" : ertek;
    }

    private static boolean ures(String ertek) {
        return ertek == null || ertek.isBlank();
    }

    private static final class Feladat {
        final TermekSor termek;
        final Webshop shop;
        final ArSor meglevo;

        Feladat(TermekSor termek, Webshop shop, ArSor meglevo) {
            this.termek = termek;
            this.shop = shop;
            this.meglevo = meglevo;
        }
    }

    private static final class ArValtozas {
        final String termek;
        final String shop;
        final double regiNetto;
        final double ujNetto;
        final boolean emelkedes;

        ArValtozas(String termek, String shop, double regiNetto, double ujNetto) {
            this.termek = termek;
            this.shop = shop;
            this.regiNetto = regiNetto;
            this.ujNetto = ujNetto;
            this.emelkedes = ujNetto > regiNetto;
        }
    }

    private static void parositasAtvesz(ArSor cel, ArSor forras) {
        if (forras == null) {
            return;
        }
        cel.belsoId = forras.belsoId;
        cel.boltCikkszam = forras.boltCikkszam;
        cel.kiszereles = forras.kiszereles;
        cel.kartonDb = forras.kartonDb;
        cel.jovahagyva = forras.jovahagyva;
    }

    private void jovahagyKijelolt(JTable tetelTabla, List<JovahagyCel> celok) {
        int nezet = tetelTabla.getSelectedRow();
        if (nezet < 0) {
            JOptionPane.showMessageDialog(this, "Jelöld ki a bolti termék sorát.", "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modell = tetelTabla.convertRowIndexToModel(nezet);
        if (modell < 0 || modell >= celok.size()) {
            return;
        }
        JovahagyCel cel = celok.get(modell);
        if (ures(cel.tetel.sku) && ures(cel.tetel.belsoId)) {
            JOptionPane.showMessageDialog(this, "Ehhez a sorhoz nincs teljes cikkszám vagy belső azonosító.",
                    "Árfigyelő", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ArSor mentendo = new ArSor();
        mentendo.termekId = cel.naplo.termekId;
        mentendo.webshopId = cel.naplo.webshopId;
        mentendo.kereso = cel.naplo.kereso;
        mentendo.url = cel.naplo.url;
        mentendo.cikkszam = cel.naplo.cikkszam;
        mentendo.belsoId = cel.tetel.belsoId;
        mentendo.boltCikkszam = cel.tetel.sku;
        mentendo.kiszereles = cel.tetel.kiszereles;
        mentendo.boltNev = cel.tetel.nev;
        mentendo.netto = cel.tetel.ar;
        mentendo.jovahagyva = true;
        mentendo.allapot = "JOVAHAGYVA";
        mentendo.hiba = cel.tetel.ar == null ? "A jóváhagyott tételhez nincs nettó egységár." : null;
        ArSor korabbi = arak.get(ArfigyeloTarolo.kulcs(mentendo.termekId, mentendo.webshopId));
        mentendo.kartonDb = kartonDbKerdes(cel.tetel.nev, cel.tetel.kiszereles,
                korabbi == null ? null : korabbi.kartonDb);
        try {
            tarolo.mentAr(mentendo);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Árfigyelő", JOptionPane.WARNING_MESSAGE);
            return;
        }
        betoltArak();
        String cikk = ures(cel.tetel.sku) ? cel.tetel.belsoId : cel.tetel.sku;
        allapot.setText("Jóváhagyva: " + cel.naplo.sajat + " → " + cikk
                + (mentendo.kartonDb != null ? " · karton " + mentendo.kartonDb + " db" : ""));
    }

    /**
     * Karton db bekérése. Ha a névben van „16e/karton” stb., előtölti.
     * {@code null} = nincs beállítva / megszakítva.
     */
    private Integer kartonDbKerdes(String nev, String kiszereles, Integer meglevo) {
        Integer javasolt = ArKereso.kartonDb(nev, kiszereles);
        if (javasolt == null && (meglevo == null || meglevo <= 0)) {
            return meglevo;
        }
        int kezdo = javasolt != null ? javasolt : (meglevo == null ? 0 : meglevo);
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(Math.max(0, kezdo), 0, 10_000_000, 1000));
        spinner.setPreferredSize(new Dimension(140, 26));
        Object[] uzenet = {
                "<html>Karton tartalom <b>darabban</b> ehhez a termékhez (0 = nincs).<br>"
                        + "Pl. 8e/karton → 8000, 16e/karton → 16000.<br>"
                        + "A Karton gomb ebből emel (darabban vagy dobozra váltva).</html>",
                spinner
        };
        int valasz = JOptionPane.showConfirmDialog(this, uzenet, "Karton mennyiség",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (valasz != JOptionPane.OK_OPTION) {
            return meglevo;
        }
        Object ertek = spinner.getValue();
        int db = ertek instanceof Number n ? n.intValue() : 0;
        return db > 0 ? db : null;
    }

    private static final class EllenorzesNaplo {
        final int termekId;
        final int webshopId;
        final String url;
        final String shop;
        final String sajat;
        final String kereso;
        final String cikkszam;
        final String allapot;
        final String uzenet;
        final List<ArLekero.LapInfo> lapok;
        final List<ArLekero.TetelInfo> tetelek;

        EllenorzesNaplo(int termekId, int webshopId, String url, String shop, String sajat, String kereso,
                String cikkszam, ArLekero.Eredmeny eredmeny) {
            this.termekId = termekId;
            this.webshopId = webshopId;
            this.url = url;
            this.shop = shop;
            this.sajat = sajat;
            this.kereso = kereso;
            this.cikkszam = cikkszam;
            this.allapot = eredmeny.allapot;
            this.uzenet = eredmeny.uzenet;
            this.lapok = eredmeny.lapok;
            this.tetelek = eredmeny.tetelek;
        }
    }

    private static final class JovahagyCel {
        final EllenorzesNaplo naplo;
        final ArLekero.TetelInfo tetel;

        JovahagyCel(EllenorzesNaplo naplo, ArLekero.TetelInfo tetel) {
            this.naplo = naplo;
            this.tetel = tetel;
        }
    }

    private static final class ArCella {
        enum Hang { SEMLEGES, OLCSOBB, DRAGABB, LEGJOBB }

        final String szoveg;
        final String tipp;
        final Hang hang;
        /** Saját nettóhoz képest % (negatív = olcsóbb). */
        final Double szazalek;

        ArCella(String szoveg, String tipp, Hang hang) {
            this(szoveg, tipp, hang, null);
        }

        ArCella(String szoveg, String tipp, Hang hang, Double szazalek) {
            this.szoveg = szoveg;
            this.tipp = tipp;
            this.hang = hang;
            this.szazalek = szazalek;
        }

        @Override
        public String toString() {
            return szoveg;
        }
    }

    private static final class ArCellaRajzolo extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(CENTER);
            setBorder(new EmptyBorder(6, 8, 6, 8));
            if (value instanceof ArCella cella) {
                setText(cella.szoveg);
                setToolTipText(cella.tipp);
                setFont(getFont().deriveFont(Font.BOLD, 13f));
                if (!isSelected) {
                    setBackground(switch (cella.hang) {
                        case OLCSOBB -> OLCSÓBB;
                        case LEGJOBB -> LEGJOBB;
                        case DRAGABB -> DRÁGÁBB;
                        case SEMLEGES -> Color.WHITE;
                    });
                    setForeground(switch (cella.hang) {
                        case LEGJOBB, OLCSOBB -> BADGE_LEGJOBB;
                        case DRAGABB -> BADGE_DRAGABB;
                        case SEMLEGES -> Color.DARK_GRAY;
                    });
                }
            }
            return comp;
        }
    }

    private static final class TablaSor {
        boolean kategoria;
        Csoport csoport;
        TermekSor termek;
        int szint;
        boolean kinyitva;
    }

    private final class FaCellaRajzolo extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            int modell = table.convertRowIndexToModel(row);
            boolean kat = modell >= 0 && modell < tablaSorok.size() && tablaSorok.get(modell).kategoria;
            if (kat) {
                TablaSor sor = tablaSorok.get(modell);
                JPanel panel = new JPanel(new BorderLayout(0, 0)) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setColor(KATEGORIA_ACCENT);
                        g2.fillRect(0, 0, 4, getHeight());
                        g2.dispose();
                    }
                };
                panel.setOpaque(true);
                panel.setBackground(isSelected ? table.getSelectionBackground() : KATEGORIA_HATTER);
                panel.setBorder(new EmptyBorder(4, 10, 4, 8));
                String nyíl = sor.kinyitva ? "▼  " : "▶  ";
                String behuzas = "    ".repeat(Math.max(0, sor.szint));
                String nev = sor.csoport == null || sor.csoport.nev == null ? "" : sor.csoport.nev;
                JLabel cimke = new JLabel(behuzas + nyíl + nev);
                cimke.setFont(cimke.getFont().deriveFont(Font.BOLD, 13f));
                cimke.setForeground(isSelected ? table.getSelectionForeground() : new Color(35, 50, 70));
                cimke.setOpaque(false);
                panel.add(cimke, BorderLayout.CENTER);
                panel.setToolTipText("Kattints a nyitáshoz / záráshoz");
                return panel;
            }
            Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                setBackground(row % 2 == 0 ? Color.WHITE : ZEBRA);
            }
            setFont(getFont().deriveFont(Font.PLAIN, 13f));
            setBorder(new EmptyBorder(4, 10, 4, 6));
            setToolTipText(null);
            return comp;
        }
    }

    private static final class BoltArCella {
        final ArCella cella;
        final TermekSor termek;
        final Webshop shop;

        BoltArCella(ArCella cella, TermekSor termek, Webshop shop) {
            this.cella = cella;
            this.termek = termek;
            this.shop = shop;
        }
    }

    private JPanel boltArPanelKeszit(BoltArCella ertek, boolean szerkeszto) {
        // Kategória / üres cella: sem mennyiség, sem kosár gomb (ne lebegjen a fejléc alatt sem).
        if (ertek == null || ertek.cella == null || ertek.termek == null) {
            JPanel ures = new JPanel(new BorderLayout());
            ures.setOpaque(true);
            ures.setBackground(Color.WHITE);
            ures.setBorder(new EmptyBorder(0, 0, 0, 0));
            return ures;
        }

        Color hatter = switch (ertek.cella.hang) {
            case OLCSOBB -> OLCSÓBB;
            case LEGJOBB -> LEGJOBB;
            case DRAGABB -> DRÁGÁBB;
            case SEMLEGES -> Color.WHITE;
        };
        Color szegely = switch (ertek.cella.hang) {
            case LEGJOBB -> new Color(120, 180, 140);
            case OLCSOBB -> new Color(150, 190, 160);
            case DRAGABB -> new Color(220, 160, 160);
            case SEMLEGES -> KARTA_SZEGELY;
        };

        JPanel kulso = new JPanel(new BorderLayout());
        kulso.setOpaque(true);
        kulso.setBackground(Color.WHITE);
        kulso.setBorder(new EmptyBorder(3, 2, 3, 2));

        JPanel kartya = new JPanel(new BorderLayout(0, 2)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(szegely);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        kartya.setOpaque(false);
        kartya.setBackground(hatter);
        kartya.setBorder(new EmptyBorder(6, 6, 5, 6));

        JLabel arCimke = new JLabel("—", JLabel.CENTER);
        arCimke.setName("arCimke");
        arCimke.setFont(arCimke.getFont().deriveFont(Font.BOLD, 16f));
        arCimke.setOpaque(false);
        kartya.add(arCimke, BorderLayout.NORTH);

        double q = ertek.shop == null ? 1 : mentettMennyiseg(ertek.termek.id, ertek.shop.id);
        boolean balo = ShopKosarKliens.tamogatott(ertek.shop);
        boolean rendelesen = ertek.shop != null && rendelesTetel(ertek.termek.id, ertek.shop.id) != null;
        String kosarFelirat = rendelesen ? "Kosárban" : "Kosár";
        Integer kartonDb = kartonDbAr(ertek.termek, ertek.shop);
        double kartonMegj = kartonMegjelenitettMennyiseg(ertek.termek, ertek.shop);

        JPanel alsoBlokk = new JPanel();
        alsoBlokk.setName("also");
        alsoBlokk.setOpaque(false);
        alsoBlokk.setLayout(new java.awt.GridLayout(2, 1, 0, 3));

        // BorderLayout: − és + mindig a széleken marad, a mező nem „előrenyomódik”.
        JPanel mennyisegSor = new JPanel(new BorderLayout(4, 0));
        mennyisegSor.setOpaque(false);

        // Karton + Kosár: GridLayout 1×2, hogy a „10 karton” ne törje sort és ne nyomja le a Kosarat.
        boolean vanKarton = kartonDb != null && kartonDb > 0;
        JPanel gombSor = new JPanel(vanKarton
                ? new java.awt.GridLayout(1, 2, 4, 0)
                : new FlowLayout(FlowLayout.CENTER, 0, 0));
        gombSor.setOpaque(false);

        Color mezoKeret = new Color(90, 110, 140);
        javax.swing.border.Border mezoBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(mezoKeret, 2),
                new EmptyBorder(2, 4, 2, 4));

        if (szerkeszto) {
            JButton minusGomb = ujCellaGomb("-", "minus", QTY_GOMB_MERET, QTY_GOMB_MERET, "Mennyiség −1");
            minusGomb.setFont(minusGomb.getFont().deriveFont(Font.BOLD, 16f));

            JTextField mennyisegMezo = new JTextField(formatMennyiseg(q));
            mennyisegMezo.setName("mennyiseg");
            mennyisegMezo.setHorizontalAlignment(JTextField.CENTER);
            mennyisegMezo.setPreferredSize(new Dimension(QTY_MEZO_SZELES, QTY_MEZO_MAGAS));
            mennyisegMezo.setMinimumSize(new Dimension(40, QTY_MEZO_MAGAS));
            mennyisegMezo.setFont(mennyisegMezo.getFont().deriveFont(Font.BOLD, 15f));
            mennyisegMezo.setBorder(mezoBorder);
            mennyisegMezo.setBackground(Color.WHITE);
            mennyisegMezo.setOpaque(true);

            JButton plusGomb = ujCellaGomb("+", "plus", QTY_GOMB_MERET, QTY_GOMB_MERET, "Mennyiség +1");
            plusGomb.setFont(plusGomb.getFont().deriveFont(Font.BOLD, 16f));

            mennyisegSor.add(minusGomb, BorderLayout.WEST);
            mennyisegSor.add(mennyisegMezo, BorderLayout.CENTER);
            mennyisegSor.add(plusGomb, BorderLayout.EAST);

            if (vanKarton) {
                JButton kartonGomb = ujCellaGomb(kartonGombFelirat(q, kartonMegj), "karton", 0, AKCIO_GOMB_MAGAS,
                        "Karton mennyiség hozzáadása: +"
                                + formatMennyiseg(kartonMegj)
                                + " (karton " + kartonDb + " db). Többszöri kattintás összeadódik.");
                kartonGomb.setMargin(new Insets(2, 2, 2, 2));
                kartonGomb.setFont(kartonGomb.getFont().deriveFont(Font.BOLD, 11f));
                kartonGomb.setBackground(new Color(230, 240, 255));
                kartonGomb.setOpaque(true);
                kartonGomb.setContentAreaFilled(true);
                gombSor.add(kartonGomb);
            }

            JButton kosarGomb = ujCellaGomb(kosarFelirat, "kosar", vanKarton ? 0 : (rendelesen ? 88 : 72), AKCIO_GOMB_MAGAS,
                    rendelesen
                            ? "Már a rendelésen van — új mennyiséggel frissíthető"
                            : (balo
                            ? "Rendeléshez (Doboz esetén a mennyiség darabra váltva megy a shopnak)"
                            : "Kosár: BaloBau / Koelner / Visimpex"));
            kosarGomb.setMargin(new Insets(2, 2, 2, 2));
            kosarGomb.setEnabled(balo);
            kosarGomb.setFont(kosarGomb.getFont().deriveFont(Font.BOLD, 11f));
            if (rendelesen) {
                kosarGomb.setBackground(KOSARBAN_GOMB_HATTER);
                kosarGomb.setForeground(KOSARBAN_SZOVEG);
                kosarGomb.setOpaque(true);
                kosarGomb.setContentAreaFilled(true);
                kosarGomb.setBorderPainted(true);
            }
            gombSor.add(kosarGomb);
        } else {
            JLabel minusJel = ujMennyisegJel("-", "minus");
            JLabel mezoJel = new JLabel(formatMennyiseg(q), JLabel.CENTER);
            mezoJel.setName("mennyiseg");
            mezoJel.setOpaque(true);
            mezoJel.setBackground(Color.WHITE);
            mezoJel.setFont(mezoJel.getFont().deriveFont(Font.BOLD, 15f));
            mezoJel.setBorder(mezoBorder);
            mezoJel.setPreferredSize(new Dimension(QTY_MEZO_SZELES, QTY_MEZO_MAGAS));
            JLabel plusJel = ujMennyisegJel("+", "plus");
            mennyisegSor.add(minusJel, BorderLayout.WEST);
            mennyisegSor.add(mezoJel, BorderLayout.CENTER);
            mennyisegSor.add(plusJel, BorderLayout.EAST);

            if (vanKarton) {
                JLabel kartonJel = ujAkcioJel(kartonGombFelirat(q, kartonMegj), "karton",
                        new Color(230, 240, 255), new Color(40, 40, 40));
                kartonJel.setPreferredSize(null);
                kartonJel.setMinimumSize(new Dimension(0, AKCIO_GOMB_MAGAS));
                kartonJel.setFont(kartonJel.getFont().deriveFont(Font.BOLD, 11f));
                kartonJel.setToolTipText("Karton: " + kartonDb + " db → kosár mező: +"
                        + formatMennyiseg(kartonMegj) + " / kattintás");
                gombSor.add(kartonJel);
            }
            JLabel kosarJel = ujAkcioJel(kosarFelirat, "kosar",
                    rendelesen ? KOSARBAN_GOMB_HATTER : (balo ? new Color(245, 245, 245) : new Color(235, 235, 235)),
                    rendelesen ? KOSARBAN_SZOVEG : (balo ? new Color(40, 40, 40) : new Color(140, 140, 140)));
            if (vanKarton) {
                kosarJel.setPreferredSize(null);
                kosarJel.setMinimumSize(new Dimension(0, AKCIO_GOMB_MAGAS));
            }
            kosarJel.setFont(kosarJel.getFont().deriveFont(Font.BOLD, 11f));
            gombSor.add(kosarJel);
        }

        alsoBlokk.add(mennyisegSor);
        alsoBlokk.add(gombSor);
        kartya.add(alsoBlokk, BorderLayout.SOUTH);

        String arSzoveg = ertek.cella.szoveg == null || ertek.cella.szoveg.isBlank() ? "—" : ertek.cella.szoveg;
        arCimke.setText(arSzoveg);
        arCimke.setToolTipText(ertek.cella.tipp);
        kulso.add(kartya, BorderLayout.CENTER);
        return kulso;
    }

    private static JButton ujCellaGomb(String felirat, String nev, int szeles, int magas, String tipp) {
        JButton gomb = new JButton(felirat);
        gomb.setName(nev);
        gomb.setMargin(new Insets(2, 6, 2, 6));
        if (szeles > 0) {
            gomb.setPreferredSize(new Dimension(szeles, magas));
            gomb.setMinimumSize(new Dimension(szeles, magas));
            gomb.setMaximumSize(new Dimension(szeles, magas));
        } else {
            // GridLayout: a szélességet a sor osztja, a magasság maradjon fix.
            gomb.setPreferredSize(new Dimension(10, magas));
            gomb.setMinimumSize(new Dimension(0, magas));
        }
        gomb.setFocusable(false);
        gomb.setToolTipText(tipp);
        return gomb;
    }

    /** Renderer −/+ jel: ugyanakkora, mint a szerkesztő gomb, így nem „előugrik” a cella. */
    private static JLabel ujMennyisegJel(String felirat, String nev) {
        JLabel jel = new JLabel(felirat, JLabel.CENTER);
        jel.setName(nev);
        jel.setFont(jel.getFont().deriveFont(Font.BOLD, 16f));
        jel.setOpaque(true);
        jel.setBackground(new Color(245, 245, 245));
        jel.setBorder(BorderFactory.createLineBorder(new Color(170, 170, 170)));
        jel.setPreferredSize(new Dimension(QTY_GOMB_MERET, QTY_GOMB_MERET));
        jel.setMinimumSize(new Dimension(QTY_GOMB_MERET, QTY_GOMB_MERET));
        return jel;
    }

    private static JLabel ujAkcioJel(String felirat, String nev, Color hatter, Color betu) {
        JLabel jel = new JLabel(felirat, JLabel.CENTER);
        jel.setName(nev);
        jel.setFont(jel.getFont().deriveFont(Font.BOLD, 12f));
        jel.setOpaque(true);
        jel.setBackground(hatter);
        jel.setForeground(betu);
        jel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(170, 170, 170)),
                new EmptyBorder(3, 8, 3, 8)));
        jel.setPreferredSize(new Dimension(felirat.length() > 6 ? 88 : 72, AKCIO_GOMB_MAGAS));
        return jel;
    }

    private final class BoltArRajzolo implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            // Ha a sormagasság visszacsúszott 28-ra, azonnal helyreállítjuk.
            int modell = table.convertRowIndexToModel(row);
            boolean kat = modell >= 0 && modell < tablaSorok.size() && tablaSorok.get(modell).kategoria;
            if (!kat && table.getRowHeight(row) < TERMEK_SOR_MAGASSAG - 2) {
                SwingUtilities.invokeLater(() -> termekSorMagassagBeallit());
            }
            return boltArPanelKeszit(value instanceof BoltArCella c ? c : null, false);
        }
    }

    private final class BoltArSzerkeszto extends AbstractCellEditor implements TableCellEditor {
        private JTextField mennyisegMezo;
        private BoltArCella aktualis;
        private JButton kartonGombRef;
        private JButton kosarGombRef;

        @Override
        public boolean isCellEditable(EventObject e) {
            // Dupla kattintás = párosítás, ne szerkesztés.
            if (e instanceof MouseEvent me && me.getClickCount() >= 2) {
                return false;
            }
            return !(e instanceof MouseEvent me) || me.getClickCount() >= 1;
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                int row, int column) {
            aktualis = value instanceof BoltArCella c ? c : null;
            kartonGombRef = null;
            kosarGombRef = null;
            if (aktualis == null || aktualis.termek == null || aktualis.cella == null) {
                mennyisegMezo = null;
                // Üres / kategória cella: ne legyen szerkesztő a fejléc alatt.
                JPanel ures = new JPanel();
                ures.setOpaque(true);
                ures.setBackground(Color.WHITE);
                return ures;
            }
            if (table.getRowHeight(row) < TERMEK_SOR_MAGASSAG - 2) {
                table.setRowHeight(row, TERMEK_SOR_MAGASSAG);
            }
            JPanel panel = boltArPanelKeszit(aktualis, true);
            mennyisegMezo = (JTextField) keresKomponens(panel, "mennyiseg");
            JButton kosarGomb = (JButton) keresKomponens(panel, "kosar");
            JButton minusGomb = (JButton) keresKomponens(panel, "minus");
            JButton plusGomb = (JButton) keresKomponens(panel, "plus");
            JButton kartonGomb = (JButton) keresKomponens(panel, "karton");
            kartonGombRef = kartonGomb;
            kosarGombRef = kosarGomb;
            JLabel arCimke = (JLabel) keresKomponens(panel, "arCimke");
            java.awt.event.MouseAdapter duplaParositas = new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() < 2) {
                        return;
                    }
                    BoltArCella c = aktualis;
                    fireEditingCanceled();
                    if (c != null) {
                        kapcsolatSzerkesztes(c.termek, c.shop);
                    }
                }
            };
            panel.addMouseListener(duplaParositas);
            if (arCimke != null) {
                arCimke.addMouseListener(duplaParositas);
            }
            if (minusGomb != null) {
                minusGomb.addActionListener(e -> {
                    mennyisegLepSzerkesztoben(mennyisegMezo, -1);
                    frissitKartonGombFelirat();
                });
            }
            if (plusGomb != null) {
                plusGomb.addActionListener(e -> {
                    mennyisegLepSzerkesztoben(mennyisegMezo, 1);
                    frissitKartonGombFelirat();
                });
            }
            if (kartonGomb != null) {
                kartonGomb.addActionListener(e -> kartonBeallitSzerkesztoben());
            }
            if (kosarGomb != null) {
                for (var l : kosarGomb.getActionListeners()) {
                    kosarGomb.removeActionListener(l);
                }
                kosarGomb.addActionListener(e -> kosarGombSzerkesztobol());
            }
            if (mennyisegMezo != null) {
                // Enter = elfogad; félrekattintáskor a JTable stopCellEditing-et hív.
                mennyisegMezo.addActionListener(e -> stopCellEditing());
            }

            Point tablaPont = boltSzerkesztesKattintasPont;
            boltSzerkesztesKattintasPont = null;
            final Rectangle cella = table.getCellRect(row, column, false);
            SwingUtilities.invokeLater(() -> {
                if (mennyisegMezo == null) {
                    return;
                }
                String talalat = null;
                if (tablaPont != null && cella != null) {
                    panel.setSize(cella.width, cella.height);
                    panel.doLayout();
                    int x = tablaPont.x - cella.x;
                    int y = tablaPont.y - cella.y;
                    Component hit = SwingUtilities.getDeepestComponentAt(panel, x, y);
                    while (hit != null && hit.getName() == null && hit != panel) {
                        hit = hit.getParent();
                    }
                    talalat = hit == null ? null : hit.getName();
                }
                if ("plus".equals(talalat)) {
                    mennyisegLepSzerkesztoben(mennyisegMezo, 1);
                    frissitKartonGombFelirat();
                    mennyisegMezo.requestFocusInWindow();
                    mennyisegMezo.setCaretPosition(mennyisegMezo.getText().length());
                } else if ("minus".equals(talalat)) {
                    mennyisegLepSzerkesztoben(mennyisegMezo, -1);
                    frissitKartonGombFelirat();
                    mennyisegMezo.requestFocusInWindow();
                    mennyisegMezo.setCaretPosition(mennyisegMezo.getText().length());
                } else if ("karton".equals(talalat) && kartonGombRef != null) {
                    kartonGombRef.doClick();
                    mennyisegMezo.requestFocusInWindow();
                    mennyisegMezo.setCaretPosition(mennyisegMezo.getText().length());
                } else if ("kosar".equals(talalat) && kosarGombRef != null) {
                    kosarGombRef.doClick();
                } else {
                    // Mezőre / üres helyre kattintás: azonnal szerkeszthető, méretváltozás nélkül.
                    mennyisegMezo.requestFocusInWindow();
                    mennyisegMezo.selectAll();
                }
            });
            return panel;
        }

        private void kartonBeallitSzerkesztoben() {
            if (aktualis == null || aktualis.termek == null || aktualis.shop == null || mennyisegMezo == null) {
                return;
            }
            TermekSor termek = aktualis.termek;
            Webshop shop = aktualis.shop;
            Integer karton = kartonDbAr(termek, shop);
            double lepes = kartonMegjelenitettMennyiseg(termek, shop);
            if (karton == null || karton <= 0 || lepes <= 0) {
                allapot.setText("Nincs beállított karton ehhez a bolthoz.");
                return;
            }
            double jelen = 0;
            try {
                jelen = Double.parseDouble(mennyisegMezo.getText().trim().replace(',', '.'));
            } catch (Exception ignored) {
                jelen = 0;
            }
            // Alapértelmezett 1: első Karton = egy teljes karton, ne 1+lepes; további kattintások hozzáadnak.
            if (jelen <= 0 || (Math.abs(jelen - 1.0) < 0.0001 && lepes > 1.0001)) {
                jelen = 0;
            }
            double q = jelen + lepes;
            mennyisegMezo.setText(formatMennyiseg(q));
            mennyisegMezo.setCaretPosition(mennyisegMezo.getText().length());
            rendelesMennyiseg.put(mennyisegKulcs(termek.id, shop.id), q);
            mennyisegValtozottAzArTablaon(termek, shop, q);
            frissitKartonGombFelirat(q, lepes);
            int kartonDbSzam = kartonDbSzam(q, lepes);
            allapot.setText(kartonDbSzam + " karton (+" + formatMennyiseg(lepes)
                    + ") → mező: " + formatMennyiseg(q));
        }

        private void frissitKartonGombFelirat() {
            if (aktualis == null || aktualis.termek == null || aktualis.shop == null || mennyisegMezo == null) {
                return;
            }
            double lepes = kartonMegjelenitettMennyiseg(aktualis.termek, aktualis.shop);
            double q = 0;
            try {
                q = Double.parseDouble(mennyisegMezo.getText().trim().replace(',', '.'));
            } catch (Exception ignored) {
                q = 0;
            }
            frissitKartonGombFelirat(q, lepes);
        }

        private void frissitKartonGombFelirat(double mennyiseg, double lepes) {
            if (kartonGombRef == null) {
                return;
            }
            kartonGombRef.setText(kartonGombFelirat(mennyiseg, lepes));
        }

        private void kosarGombSzerkesztobol() {
            if (aktualis == null || aktualis.termek == null || aktualis.shop == null) {
                fireEditingCanceled();
                return;
            }
            double q = 1;
            try {
                q = Double.parseDouble(mennyisegMezo.getText().trim().replace(',', '.'));
            } catch (Exception ignored) {
                q = 1;
            }
            if (q <= 0) {
                q = 1;
            }
            rendelesMennyiseg.put(mennyisegKulcs(aktualis.termek.id, aktualis.shop.id), q);
            fireEditingStopped();
            rendeleshezAd(aktualis.termek, aktualis.shop, q);
        }

        @Override
        public Object getCellEditorValue() {
            if (aktualis != null && aktualis.termek != null && aktualis.shop != null && mennyisegMezo != null) {
                try {
                    double q = Double.parseDouble(mennyisegMezo.getText().trim().replace(',', '.'));
                    if (q > 0) {
                        String kulcs = mennyisegKulcs(aktualis.termek.id, aktualis.shop.id);
                        Double regi = rendelesMennyiseg.put(kulcs, q);
                        if (regi == null || Math.abs(regi - q) > 0.0001) {
                            mennyisegValtozottAzArTablaon(aktualis.termek, aktualis.shop, q);
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            return aktualis;
        }
    }

    private static Component keresKomponens(Container gyoker, String nev) {
        if (nev.equals(gyoker.getName())) {
            return gyoker;
        }
        for (Component c : gyoker.getComponents()) {
            if (c instanceof Container child) {
                Component talalat = keresKomponens(child, nev);
                if (talalat != null) {
                    return talalat;
                }
            } else if (nev.equals(c.getName())) {
                return c;
            }
        }
        return null;
    }

    /**
     * Termék+bolt rögzített kartonmérete (db). Ha még nincs mentve, név/kiszerelésből olvassa.
     */
    private Integer kartonDbAr(TermekSor termek, Webshop shop) {
        if (termek == null || shop == null) {
            return null;
        }
        ArSor ar = arak.get(ArfigyeloTarolo.kulcs(termek.id, shop.id));
        if (ar != null && ar.kartonDb != null && ar.kartonDb > 0) {
            return ar.kartonDb;
        }
        Integer parsed = ArKereso.kartonDb(
                ar == null ? null : ar.boltNev,
                ar == null ? null : ar.kiszereles,
                termek.nev);
        return parsed != null && parsed > 0 ? parsed : null;
    }

    /** Hány teljes karton van a mezőben (0 → „Karton”, 1 → „1 karton”, …). */
    private static int kartonDbSzam(double mennyiseg, double kartonLepes) {
        if (kartonLepes <= 0 || mennyiseg <= 0) {
            return 0;
        }
        return (int) Math.floor((mennyiseg + 1e-9) / kartonLepes);
    }

    private static String kartonGombFelirat(double mennyiseg, double kartonLepes) {
        int n = kartonDbSzam(mennyiseg, kartonLepes);
        return n < 1 ? "Karton" : (n + " karton");
    }

    /**
     * Egy karton → kosár mező lépés a sor aktuális egységében.
     * A rögzített karton_db (db) az igazság; darab módban +8000/+16000,
     * doboz módban a dobozméret szerinti dobozszám (pl. 8000/1000 → +8).
     */
    private double kartonMegjelenitettMennyiseg(TermekSor termek, Webshop shop) {
        Integer karton = kartonDbAr(termek, shop);
        if (karton == null || karton <= 0) {
            return 1;
        }
        double megj = megjelenitettMennyiseg(termek, karton.doubleValue(), sorEgyseg(termek));
        return Math.max(1, Math.round(megj));
    }

    private void mennyisegLepSzerkesztoben(JTextField mezo, int lepes) {
        if (mezo == null) {
            return;
        }
        double q = 1;
        try {
            q = Double.parseDouble(mezo.getText().trim().replace(',', '.'));
        } catch (Exception ignored) {
            q = 1;
        }
        q = Math.max(1, q + lepes);
        mezo.setText(formatMennyiseg(q));
        mezo.setCaretPosition(mezo.getText().length());
    }

    private static Integer parsePozitivEgesz(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return null;
        }
        try {
            int v = Integer.parseInt(szoveg.trim().replace(" ", "").replace(".", ""));
            return v > 0 ? v : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
