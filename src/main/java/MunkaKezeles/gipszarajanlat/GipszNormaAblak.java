package MunkaKezeles.gipszarajanlat;

import FoSzal.KezeloFelulet;
import MunkaKezeles.szakagi.SzakagiAnyag;
import MunkaKezeles.szakagi.SzakagiAnyagPanel;
import MunkaKezeles.szakagi.SzakagiArFrissito;
import MunkaKezeles.szakagi.SzakagiArValaszto;
import MunkaKezeles.szakagi.SzakagiAzon;
import MunkaKezeles.szakagi.SzakagiNorma;
import MunkaKezeles.szakagi.SzakagiTarolo;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTree;
import RajzKezeles.UjEszkoz;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreePath;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import ui.theme.AppTheme;

/**
 * Közös kalkulációs normák: gipszkarton és a többi szakág egy fában.
 * A gipszkarton mentése a {@link GipszTarolo} metódusain megy, a szakági
 * tételek a független {@link SzakagiTarolo} törzsben maradnak.
 * A közös óradíj / pótlék / hulladékelszállítás beállítások az árajánlat
 * {@link GipszBeallitasAblak} dialógusában vannak.
 */
public class GipszNormaAblak extends JInternalFrame {

    private static final String MAGYARAZAT =
            "A fa szakáganként nyílik: Gipszkartonszerelés mellett a többi szakág. "
                    + "A tételre kattintva a gyári anyagszükséglet látszik. "
                    + "Az egységár a táblában szerkeszthető. "
                    + "Gipszkartonnál óra = mennyiség × norma × magasság-szorzó × távolság-szorzó × alak-szorzó.";

    private static final String[] KATEGORIAK = {
        "50-es válaszfal", "75-ös válaszfal", "100-as válaszfal", "125-ös válaszfal", "150-es válaszfal",
        "Előtétfal",
        "Álmennyezet, szimpla váz, fafödém", "Álmennyezet, szimpla váz, stukatúr", "Álmennyezet, szimpla váz, beton",
        "Álmennyezet, dupla váz, fafödém", "Álmennyezet, dupla váz, stukatúr", "Álmennyezet, dupla váz, beton",
        "Álmennyezet, egyéb",
        "Dobozolás", "Felár", "Tetőtér", "Szigetelés", "Nyílás és élképzés", "Felületképzés", "Szerelvény",
        "Akna", "Íves", "Egyéb",
        "Rendszerminősített / Válaszfal", "Rendszerminősített / Álmennyezet", "Rendszerminősített / Előtétfal"
    };
    private static final String[] ANYAG_OSZLOP = {
        "Termék", "Egység", "Mennyiség", "Beszállító", "Egységár", "Összesen"
    };

    private final KezeloFelulet foAblak;
    private final Runnable mentve;

    private GipszTarolo tarolo;
    private SzakagiTarolo szakagiTarolo;
    private GipszBeallitas beallitas;
    private final List<GipszNorma> normak = new ArrayList<>();
    private final List<GipszNorma> modositott = new ArrayList<>();
    /** Csak ezeknél írjuk vissza az anyaglistát az eszközre Mentéskor. */
    private final List<GipszNorma> anyagModositott = new ArrayList<>();
    private GipszNorma kijelolt;
    private boolean faTolt;
    private boolean tetelCsend;
    private JTabbedPane ful;
    private SzakagiAnyagPanel szakagiAnyagPanel;
    private CardLayout urlapKartya;
    private JPanel urlapKartyak;
    private CardLayout anyagGombKartya;
    private JPanel anyagGombKartyak;
    private JButton ujNormaGomb;
    private JButton tetelTorolGomb;
    private JButton eszkozGomb;

    private final AnyagModell anyagModell = new AnyagModell();
    private final JTree normaFa = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("Tételek")));
    private final JTextField normaKeres = new JTextField();
    private final JTable anyagTabla = new JTable(anyagModell);
    private final JTextField tetelKategoria = new JTextField();
    private final JTextField tetelKod = new JTextField();
    private final JTextField tetelNev = new JTextField();
    private final JTextArea tetelAjanlatNev = new JTextArea(3, 28);
    private final JComboBox<String> tetelEgyseg = new JComboBox<>(new String[]{"m2", "fm", "db"});
    private final JTextField tetelOra = new JTextField();
    private final JTextField tetelHull = new JTextField();
    private final JTextField tetelAlak = new JTextField();
    private final JTextField tetelKioszt = new JTextField();
    private final JTextField tetelLapOldal = new JTextField();
    private final JTextField tetelLapReteg = new JTextField();
    private final JCheckBox tetelAktiv = new JCheckBox("Aktív");
    private final JTextField szakSzakag = new JTextField();
    private final JTextField szakKategoria = new JTextField();
    private final JTextField szakKod = new JTextField();
    private final JTextField szakNev = new JTextField();
    private final JTextArea szakAjanlatNev = new JTextArea(3, 28);
    private final JComboBox<String> szakEgyseg = new JComboBox<>(new String[]{"m3", "m2", "fm", "db", "tétel", "óra"});
    private final JTextField szakGep = new JTextField();
    private final JTextField szakGepora = new JTextField();
    private final JTextField szakSzakmunkas = new JTextField();
    private final JTextField szakOra = new JTextField();
    private final JCheckBox szakAktiv = new JCheckBox("Aktív");

    private final List<GipszTermekParosito.Beszallito> beszallitok = new ArrayList<>();
    private final JComboBox<String> beszallitoCombo = new JComboBox<>();
    private final JLabel anyagOsszeg = new JLabel("Anyagár összesen: 0 Ft / egység");
    private final JLabel anyagSegitseg = new JLabel("A termék a törzsből jön. Az ár a beszállító legutóbbi nettó ára.");

    public GipszNormaAblak(KezeloFelulet foAblak, Runnable mentve) {
        super("Normák", true, true, true, true);
        this.foAblak = foAblak;
        this.mentve = mentve;
        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setName("GipszNormaAblak");
        setSize(1080, 680);
        setPreferredSize(new Dimension(1080, 680));
        setMinimumSize(new Dimension(860, 520));
        setLocation(70, 36);
        java.net.URL ikon = getClass().getResource("/Kepek/Menu/calculator.png");
        if (ikon != null) {
            setFrameIcon(new javax.swing.ImageIcon(ikon));
        }
        felepit();
        betolt();
        AppTheme.styleFrameTree(this);
        beill();
    }

    private void felepit() {
        JPanel gyoker = new JPanel(new BorderLayout(8, 8));
        gyoker.setBorder(new EmptyBorder(8, 8, 8, 8));

        JLabel magyarazat = new JLabel("<html>" + MAGYARAZAT + "</html>");
        magyarazat.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        magyarazat.setBorder(new EmptyBorder(2, 4, 6, 4));
        gyoker.add(magyarazat, BorderLayout.NORTH);

        normaFa.setRootVisible(false);
        normaFa.setShowsRootHandles(true);
        normaFa.setRowHeight(22);
        normaFa.setExpandsSelectedPaths(false);
        normaFa.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                    boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
                if (value instanceof DefaultMutableTreeNode) {
                    DefaultMutableTreeNode csomop = (DefaultMutableTreeNode) value;
                    Object adat = csomop.getUserObject();
                    if (adat instanceof GipszNorma) {
                        GipszNorma n = (GipszNorma) adat;
                        setText(ures(n.kod) + "  " + ures(n.nev) + "  " + ures(n.egyseg) + "  "
                                + GipszArajanlatAblak.szam(n.oraPerEgyseg) + " óra");
                    }
                    if (!selected && KalkulacioNormaFa.arazatlanCsomopont(csomop)) {
                        setForeground(Color.RED);
                    }
                }
                return this;
            }
        });
        normaFa.addTreeSelectionListener(e -> normaKivalasztva());
        normaKeres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                faFrissit();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                szur();
            }
        });
        tetelFigyelo();
        szakFigyelo();

        anyagTabla.setRowHeight(24);
        anyagTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        anyagTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        anyagTabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        DefaultTableCellRenderer anyagJobb = new DefaultTableCellRenderer();
        anyagJobb.setHorizontalAlignment(SwingConstants.RIGHT);
        anyagTabla.getColumnModel().getColumn(2).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(4).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(5).setCellRenderer(anyagJobb);
        beszallitoCombo.addItem("Alapértelmezett");
        anyagTablaSzerkesztok();

        JPanel faPanel = new JPanel(new BorderLayout(0, 6));
        faPanel.setBorder(BorderFactory.createTitledBorder("Normák"));
        faPanel.add(normaKeres, BorderLayout.NORTH);
        faPanel.add(new JScrollPane(normaFa), BorderLayout.CENTER);

        JPanel anyagPanel = new JPanel(new BorderLayout(0, 6));
        anyagPanel.setBorder(BorderFactory.createTitledBorder("A kijelölt norma anyagai"));
        anyagGombKartya = new CardLayout();
        anyagGombKartyak = new JPanel(anyagGombKartya);
        JPanel gipszAnyagGomb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        gipszAnyagGomb.add(gomb("Anyag a listából", this::anyagListabol));
        gipszAnyagGomb.add(gomb("Kapcsolat törlése", this::kapcsolatTorol));
        JPanel szakAnyagGomb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        szakAnyagGomb.add(gomb("Kézi ár", this::szakagiKeziAr));
        szakAnyagGomb.add(gomb("Ár internetről", this::szakagiInternetAr));
        szakAnyagGomb.add(gomb("Anyag szerkesztése", this::szakagiAnyagSzerkeszt));
        anyagGombKartyak.add(gipszAnyagGomb, "gipsz");
        anyagGombKartyak.add(szakAnyagGomb, "szakagi");
        JPanel anyagEszkoz = new JPanel(new BorderLayout());
        anyagEszkoz.add(anyagGombKartyak, BorderLayout.NORTH);
        anyagSegitseg.setBorder(new EmptyBorder(0, 6, 4, 6));
        anyagEszkoz.add(anyagSegitseg, BorderLayout.SOUTH);
        anyagOsszeg.setBorder(new EmptyBorder(4, 6, 4, 6));
        urlapKartya = new CardLayout();
        urlapKartyak = new JPanel(urlapKartya);
        urlapKartyak.add(tetelUrlap(), "gipsz");
        urlapKartyak.add(szakagiUrlap(), "szakagi");
        JPanel anyagFej = new JPanel(new BorderLayout(0, 6));
        anyagFej.add(urlapKartyak, BorderLayout.NORTH);
        anyagFej.add(anyagEszkoz, BorderLayout.CENTER);
        anyagPanel.add(anyagFej, BorderLayout.NORTH);
        anyagPanel.add(new JScrollPane(anyagTabla), BorderLayout.CENTER);
        anyagPanel.add(anyagOsszeg, BorderLayout.SOUTH);

        JSplitPane fo = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, faPanel, anyagPanel);
        fo.setResizeWeight(0.42);

        JPanel normaLap = new JPanel(new BorderLayout(8, 8));
        normaLap.add(fo, BorderLayout.CENTER);
        JPanel also = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        ujNormaGomb = gomb("Új norma", this::ujNorma);
        tetelTorolGomb = gomb("Tétel törlése", this::tetelTorol);
        eszkozGomb = gomb("Eszköz szerkesztése", this::eszkozSzerkesztes);
        also.add(ujNormaGomb);
        also.add(tetelTorolGomb);
        also.add(eszkozGomb);
        also.add(gomb("Mentés", this::mentes));
        also.add(gomb("Szakági anyagok és árak", this::szakagiAnyagFul));
        also.add(gomb("Bezárás", this::bezar));
        normaLap.add(also, BorderLayout.SOUTH);

        ful = new JTabbedPane();
        ful.addTab("Normafa", normaLap);
        if (foAblak != null && foAblak.mysql != null) {
            szakagiTarolo = new SzakagiTarolo(foAblak.mysql);
            szakagiAnyagPanel = new SzakagiAnyagPanel(szakagiTarolo, this::szakagiArakFrissit);
            ful.addTab("Szakági anyagok és árak", szakagiAnyagPanel);
        }
        gyoker.add(ful, BorderLayout.CENTER);

        getContentPane().add(gyoker);
        SwingUtilities.invokeLater(() -> fo.setDividerLocation(0.42));
    }

    private void beill() {
        AppTheme.makeInternalFrameFrameless(this);
        setBorder(BorderFactory.createEmptyBorder());
        if (foAblak != null && KezeloFelulet.ValtoAblak != null) {
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(true);
            }
            KezeloFelulet.ValtoAblak.addTab(getTitle(), this);
            int idx = KezeloFelulet.ValtoAblak.getTabCount() - 1;
            KezeloFelulet.ValtoAblak.setSelectedIndex(idx);
            JPanel ful = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            ful.setOpaque(false);
            JButton x = new JButton("✕");
            x.setMargin(new Insets(0, 4, 0, 4));
            x.setFocusable(false);
            x.setToolTipText("Ablak bezárása");
            x.addActionListener(e -> bezar());
            ful.add(new JLabel(getTitle()));
            ful.add(x);
            KezeloFelulet.ValtoAblak.setTabComponentAt(idx, ful);
            foAblak.repaint();
        }
        setVisible(true);
    }

    private void bezar() {
        if (KezeloFelulet.ValtoAblak != null) {
            int idx = KezeloFelulet.ValtoAblak.indexOfComponent(this);
            if (idx >= 0) {
                KezeloFelulet.ValtoAblak.removeTabAt(idx);
            }
            if (KezeloFelulet.ValtoAblak.getTabCount() == 0) {
                KezeloFelulet.ValtoAblak.setVisible(false);
            }
        }
        try {
            setClosed(true);
        } catch (Exception ex) {
            // dispose alább
        }
        dispose();
        if (foAblak != null) {
            foAblak.repaint();
        }
    }

    private void betolt() {
        try {
            tarolo = new GipszTarolo(foAblak.mysql);
            tarolo.biztositTablakEsAlapadatok();
            beallitas = tarolo.beallitas();
            if (szakagiTarolo == null && foAblak != null && foAblak.mysql != null) {
                szakagiTarolo = new SzakagiTarolo(foAblak.mysql);
            }
            katalogusBetolt();
        } catch (Exception ex) {
            hiba(ex);
        }
        if (beallitas == null) {
            beallitas = new GipszBeallitas();
        }
        kijelolt = null;
        faFrissit();
        tetelMezoToltes();
        anyagFrissit();
        modValt();
    }

    private void katalogusBetolt() {
        normak.clear();
        List<GipszNorma> mind = tarolo == null ? null : tarolo.mindenNorma();
        if (mind != null) {
            for (GipszNorma n : mind) {
                if (n != null) {
                    if (n.anyagok == null) {
                        n.anyagok = new ArrayList<>();
                    }
                    normak.add(n);
                }
            }
        }
        if (szakagiTarolo != null) {
            try {
                List<GipszNorma> szak = szakagiTarolo.normakMintGipsz();
                if (szak != null) {
                    for (GipszNorma n : szak) {
                        if (n != null) {
                            if (n.anyagok == null) {
                                n.anyagok = new ArrayList<>();
                            }
                            normak.add(n);
                        }
                    }
                }
            } catch (RuntimeException ex) {
                hiba(ex);
            }
        }
        if (tarolo != null) {
            tarolo.feloldNormak(normak);
        }
    }

    private void ujNorma() {
        szerkesztesLezar();
        if (kijelolt != null && kijelolt.szakagi()) {
            info("Új gipszkarton norma a Gipszkartonszerelés ágon hozható létre. A szakági tételek a katalógusból jönnek.");
            return;
        }
        GipszNorma n = new GipszNorma();
        n.kategoria = kijeloltKategoria();
        n.kod = "";
        n.nev = "";
        n.egyseg = "m2";
        n.oraPerEgyseg = 0;
        n.hulladek = 0;
        n.alakSzorzo = 1;
        n.q2Benne = false;
        n.aktiv = true;
        n.oszlopKiosztasM = 0;
        n.lapOldal = 0;
        n.lapReteg = 0;
        n.sorrend = normak.size() + 1;
        n.anyagok = new ArrayList<>();
        normak.add(n);
        jelol(n);
        kijelolt = n;
        faFrissit();
        nyitKategoria(n);
        tetelMezoToltes();
        anyagFrissit();
    }

    private void tetelTorol() {
        GipszNorma n = kijelolt;
        if (n == null) {
            info("Válasszon tételt.");
            return;
        }
        if (n.szakagi()) {
            info("A szakági tétel a katalógus része; itt nem töröljük.");
            return;
        }
        int valasz = JOptionPane.showConfirmDialog(this, "Töröljük a tételt a normákból?",
                "Normák", JOptionPane.OK_CANCEL_OPTION);
        if (valasz != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            if (n.id > 0 && tarolo != null) {
                String rajz = tarolo.torolNorma(n.id);
                if (rajz != null) {
                    info(rajz);
                }
            }
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        normak.remove(n);
        modositott.remove(n);
        kijelolt = null;
        faFrissit();
        tetelMezoToltes();
        anyagFrissit();
    }

    private void anyagHozzaad() {
        szerkesztesLezar();
        GipszNorma n = kijeloltNorma();
        if (n == null) {
            info("Válasszon normát.");
            return;
        }
        if (n.anyagok == null) {
            n.anyagok = new ArrayList<>();
        }
        GipszNormaAnyag a = new GipszNormaAnyag();
        a.normaId = n.id;
        a.nev = "";
        a.egyseg = "db";
        a.mennyisegPerEgyseg = 0;
        a.egysegar = 0;
        a.hulladek = 0;
        n.anyagok.add(a);
        jelol(n);
        anyagModell.fireTableRowsInserted(n.anyagok.size() - 1, n.anyagok.size() - 1);
    }

    private void anyagTorol() {
        szerkesztesLezar();
        GipszNorma n = kijeloltNorma();
        int row = anyagTabla.getSelectedRow();
        if (n == null || n.anyagok == null || row < 0 || row >= n.anyagok.size()) {
            info("Válasszon anyag sort.");
            return;
        }
        n.anyagok.remove(row);
        jelol(n);
        anyagModell.fireTableDataChanged();
    }

    private void mentes() {
        if (tarolo == null) {
            hiba("Az adattár nem elérhető.");
            return;
        }
        szerkesztesLezar();
        try {
            List<GipszNorma> masolat = new ArrayList<>(modositott);
            for (GipszNorma n : masolat) {
                if (n != null && n.szakagi()) {
                    szakagiMentes(n);
                    continue;
                }
                if (n.anyagok == null) {
                    n.anyagok = new ArrayList<>();
                }
                int sorrend = -1;
                for (int i = 0; i < normak.size(); i++) {
                    if (normak.get(i) == n) {
                        sorrend = i;
                        break;
                    }
                }
                if (sorrend >= 0) {
                    n.sorrend = sorrend + 1;
                }
                // Fej mezők mentése mindig; anyaglista csak ha a normaablakban változott —
                // különben az UjEszkozban mentett lista ne töltődjön vissza a régi memóriából.
                boolean anyagIs = false;
                for (GipszNorma a : anyagModositott) {
                    if (a == n) {
                        anyagIs = true;
                        break;
                    }
                }
                tarolo.mentesNorma(n, anyagIs);
            }
            modositott.clear();
            anyagModositott.clear();
            katalogusBetolt();
            int megmaradt = kijelolt == null ? 0 : kijelolt.id;
            kijelolt = null;
            if (megmaradt > 0) {
                for (GipszNorma n : normak) {
                    if (n != null && n.id == megmaradt) {
                        kijelolt = n;
                        break;
                    }
                }
            }
            faFrissit();
            tetelMezoToltes();
            anyagFrissit();
            modValt();
            info("A módosított normák mentve.");
            if (mentve != null) {
                mentve.run();
            }
        } catch (Exception ex) {
            hiba(ex);
        }
    }

    private void eszkozSzerkesztes() {
        tetelAlkalmaz();
        GipszNorma n = kijelolt;
        if (n != null && n.szakagi()) {
            info("A szakági tételnek nincs raktári eszköze.");
            return;
        }
        if (n == null || n.eszkozId == null || n.eszkozId <= 0) {
            info("Nincs kapcsolt eszköz ehhez a normához.");
            return;
        }
        if (foAblak == null) {
            hiba("A főablak nem elérhető.");
            return;
        }
        // Az eszköz szerkesztő a mérvadó anyagforrás; Mentés ne írjon vissza régi listát.
        anyagModositott.remove(n);
        tarolo.cacheErvenytelenit();
        UjEszkoz uj = new UjEszkoz(foAblak, String.valueOf(n.eszkozId));
        uj.show();
    }

    private void anyagFrissit() {
        if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
            anyagTabla.getCellEditor().stopCellEditing();
        }
        anyagModell.fireTableStructureChanged();
        anyagTablaSzerkesztok();
        anyagOsszegFrissit();
    }

    private void anyagTablaSzerkesztok() {
        if (anyagTabla.getColumnModel().getColumnCount() < 6) {
            return;
        }
        DefaultTableCellRenderer anyagJobb = new DefaultTableCellRenderer();
        anyagJobb.setHorizontalAlignment(SwingConstants.RIGHT);
        anyagTabla.getColumnModel().getColumn(2).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(4).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(5).setCellRenderer(anyagJobb);
        anyagTabla.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(beszallitoCombo));
        JComboBox<String> anyagEgysegCombo = new JComboBox<>();
        anyagTabla.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(anyagEgysegCombo) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                anyagEgysegCombo.removeAllItems();
                if (row >= 0 && row < anyagModell.anyagok().size()) {
                    GipszNormaAnyag a = anyagModell.anyagok().get(row);
                    hozzaEgyseg(anyagEgysegCombo, a.egysegMasodik);
                    hozzaEgyseg(anyagEgysegCombo, a.egysegFo);
                    if (anyagEgysegCombo.getItemCount() == 0) {
                        hozzaEgyseg(anyagEgysegCombo, a.megjelenitoEgyseg());
                    }
                }
                return super.getTableCellEditorComponent(table, value, isSelected, row, column);
            }
        });
    }

    private GipszNorma kijeloltNorma() {
        return kijelolt;
    }

    private void jelol(GipszNorma n) {
        if (n == null) {
            return;
        }
        for (GipszNorma x : modositott) {
            if (x == n) {
                return;
            }
        }
        modositott.add(n);
    }

    private void jelolAnyag(GipszNorma n) {
        jelol(n);
        if (n == null) {
            return;
        }
        for (GipszNorma x : anyagModositott) {
            if (x == n) {
                return;
            }
        }
        anyagModositott.add(n);
    }

    private void szerkesztesLezar() {
        tetelAlkalmaz();
        szakAlkalmaz();
        if (anyagTabla.isEditing() && anyagTabla.getCellEditor() != null) {
            anyagTabla.getCellEditor().stopCellEditing();
        }
    }

    private void hiba(Exception ex) {
        hiba(hibaSzoveg(ex));
    }

    private void hiba(String uzenet) {
        Component szulo = isShowing() ? this : foAblak;
        JOptionPane.showMessageDialog(szulo, uzenet, "Hiba", JOptionPane.ERROR_MESSAGE);
    }

    private void info(String uzenet) {
        Component szulo = isShowing() ? this : foAblak;
        JOptionPane.showMessageDialog(szulo, uzenet, "Normák", JOptionPane.INFORMATION_MESSAGE);
    }

    private static String hibaSzoveg(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        sb.append(ex.getClass().getSimpleName());
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            sb.append(": ").append(ex.getMessage());
        }
        Throwable ok = ex.getCause();
        if (ok != null && ok.getMessage() != null && !ok.getMessage().isBlank()) {
            sb.append("\n").append(ok.getMessage());
        }
        return sb.toString();
    }

    private static int sor(JPanel panel, int y, String cim, JComponent mezo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 8, 3, 8);
        c.weightx = 0;
        panel.add(new JLabel(cim), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(mezo, c);
        return y + 1;
    }

    private static JButton gomb(String szoveg, Runnable tevekenyseg) {
        JButton gomb = new JButton(szoveg);
        gomb.addActionListener(e -> tevekenyseg.run());
        return gomb;
    }

    private JPanel tetelUrlap() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Kijelölt tétel"));
        tetelAjanlatNev.setLineWrap(true);
        tetelAjanlatNev.setWrapStyleWord(true);
        tetelAjanlatNev.setFont(tetelNev.getFont());
        JScrollPane ajanlatGorgo = new JScrollPane(tetelAjanlatNev);
        ajanlatGorgo.setPreferredSize(new Dimension(280, 64));
        int y = 0;
        y = sor(panel, y, "Kategória", tetelKategoria);
        y = sor(panel, y, "Kód", tetelKod);
        y = sor(panel, y, "Név", tetelNev);
        y = sor(panel, y, "Ajánlati megnevezés", ajanlatGorgo);
        y = sor(panel, y, "Egység", tetelEgyseg);
        y = sor(panel, y, "Óra/egység", tetelOra);
        y = sor(panel, y, "Hulladék %", tetelHull);
        y = sor(panel, y, "Alak szorzó", tetelAlak);
        y = sor(panel, y, "Oszlopkiosztás m", tetelKioszt);
        y = sor(panel, y, "Lap oldal", tetelLapOldal);
        y = sor(panel, y, "Lap réteg", tetelLapReteg);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 8, 3, 8);
        panel.add(tetelAktiv, c);
        return panel;
    }

    private JPanel szakagiUrlap() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Kijelölt szakági tétel"));
        szakAjanlatNev.setLineWrap(true);
        szakAjanlatNev.setWrapStyleWord(true);
        szakAjanlatNev.setFont(szakNev.getFont());
        JScrollPane ajanlatGorgo = new JScrollPane(szakAjanlatNev);
        ajanlatGorgo.setPreferredSize(new Dimension(280, 64));
        szakSzakag.setEditable(false);
        szakOra.setEditable(false);
        int y = 0;
        y = sor(panel, y, "Szakág", szakSzakag);
        y = sor(panel, y, "Kategória", szakKategoria);
        y = sor(panel, y, "Kód", szakKod);
        y = sor(panel, y, "Név", szakNev);
        y = sor(panel, y, "Ajánlati megnevezés", ajanlatGorgo);
        y = sor(panel, y, "Egység", szakEgyseg);
        y = sor(panel, y, "Gép", szakGep);
        y = sor(panel, y, "Gépóra/egység", szakGepora);
        y = sor(panel, y, "Szakmunkásóra/egység", szakSzakmunkas);
        y = sor(panel, y, "Óra/egység", szakOra);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 8, 3, 8);
        panel.add(szakAktiv, c);
        return panel;
    }

    private void tetelFigyelo() {
        DocumentListener friss = new DocumentListener() {
            private void kesz() {
                tetelAlkalmaz();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                kesz();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                kesz();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                kesz();
            }
        };
        tetelKategoria.getDocument().addDocumentListener(friss);
        tetelKod.getDocument().addDocumentListener(friss);
        tetelNev.getDocument().addDocumentListener(friss);
        tetelAjanlatNev.getDocument().addDocumentListener(friss);
        tetelOra.getDocument().addDocumentListener(friss);
        tetelHull.getDocument().addDocumentListener(friss);
        tetelAlak.getDocument().addDocumentListener(friss);
        tetelKioszt.getDocument().addDocumentListener(friss);
        tetelLapOldal.getDocument().addDocumentListener(friss);
        tetelLapReteg.getDocument().addDocumentListener(friss);
        tetelEgyseg.addActionListener(e -> tetelAlkalmaz());
        tetelAktiv.addActionListener(e -> tetelAlkalmaz());
        tetelKategoria.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!tetelCsend) {
                    faFrissit();
                }
            }
        });
    }

    private void normaKivalasztva() {
        if (faTolt) {
            return;
        }
        Object utolso = normaFa.getLastSelectedPathComponent();
        GipszNorma n = null;
        if (utolso instanceof DefaultMutableTreeNode) {
            Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
            if (adat instanceof GipszNorma) {
                n = (GipszNorma) adat;
            }
        }
        kijelolt = n;
        if (n != null && !n.szakagi() && tarolo != null) {
            tarolo.feloldNormak(java.util.List.of(n));
            beszallitoHaKell();
        }
        tetelMezoToltes();
        anyagFrissit();
        modValt();
    }

    private void beszallitoHaKell() {
        if (!beszallitok.isEmpty() || tarolo == null) {
            return;
        }
        beszallitok.addAll(tarolo.beszallitok());
        beszallitoCombo.removeAllItems();
        beszallitoCombo.addItem("Alapértelmezett");
        for (GipszTermekParosito.Beszallito beszallito : beszallitok) {
            if (beszallito.nev != null && !beszallito.nev.isBlank()) {
                beszallitoCombo.addItem(beszallito.nev);
            }
        }
    }

    private void faFrissit() {
        String q = normaKeres.getText() == null ? "" : normaKeres.getText().trim().toLowerCase(Locale.ROOT);
        faTolt = true;
        try {
            normaFa.setModel(new DefaultTreeModel(KalkulacioNormaFa.gyoker(normak, q)));
            if (!q.isEmpty()) {
                for (int i = 0; i < normaFa.getRowCount(); i++) {
                    normaFa.expandRow(i);
                }
            } else {
                Object gyoker = normaFa.getModel().getRoot();
                if (gyoker instanceof DefaultMutableTreeNode) {
                    DefaultMutableTreeNode csomo = (DefaultMutableTreeNode) gyoker;
                    for (int i = 0; i < csomo.getChildCount(); i++) {
                        DefaultMutableTreeNode ag = (DefaultMutableTreeNode) csomo.getChildAt(i);
                        normaFa.expandPath(new TreePath(ag.getPath()));
                    }
                }
            }
            if (kijelolt != null) {
                kivalasztCsomopont(kijelolt);
            }
        } finally {
            faTolt = false;
        }
    }

    private void kivalasztCsomopont(GipszNorma n) {
        Object gyoker = normaFa.getModel().getRoot();
        if (!(gyoker instanceof DefaultMutableTreeNode) || n == null) {
            return;
        }
        DefaultMutableTreeNode talalat = keresCsomopont((DefaultMutableTreeNode) gyoker, n);
        if (talalat != null) {
            normaFa.setSelectionPath(new TreePath(talalat.getPath()));
        }
    }

    private void nyitKategoria(GipszNorma n) {
        Object gyoker = normaFa.getModel().getRoot();
        if (!(gyoker instanceof DefaultMutableTreeNode) || n == null) {
            return;
        }
        DefaultMutableTreeNode talalat = keresCsomopont((DefaultMutableTreeNode) gyoker, n);
        if (talalat != null && talalat.getParent() instanceof DefaultMutableTreeNode) {
            normaFa.expandPath(new TreePath(((DefaultMutableTreeNode) talalat.getParent()).getPath()));
            normaFa.setSelectionPath(new TreePath(talalat.getPath()));
        }
    }

    private static DefaultMutableTreeNode keresCsomopont(DefaultMutableTreeNode csomop, GipszNorma n) {
        if (csomop.getUserObject() == n) {
            return csomop;
        }
        for (int i = 0; i < csomop.getChildCount(); i++) {
            DefaultMutableTreeNode talalat = keresCsomopont((DefaultMutableTreeNode) csomop.getChildAt(i), n);
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    private String kijeloltKategoria() {
        Object utolso = normaFa.getLastSelectedPathComponent();
        if (utolso instanceof DefaultMutableTreeNode) {
            Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
            if (adat instanceof GipszNorma) {
                GipszNorma n = (GipszNorma) adat;
                return n.szakagi() ? ures(n.kategoria) : kategoriaSzoveg(n);
            }
            if (adat instanceof String && !"Tételek".equals(adat)
                    && !KalkulacioNormaFa.GIPSZ_SZAKAG.equals(adat)) {
                return (String) adat;
            }
        }
        return "Egyéb";
    }

    private void tetelMezoToltes() {
        tetelCsend = true;
        try {
            GipszNorma n = kijelolt;
            boolean van = n != null;
            tetelKategoria.setEnabled(van);
            tetelKod.setEnabled(van);
            tetelNev.setEnabled(van);
            tetelAjanlatNev.setEnabled(van);
            tetelEgyseg.setEnabled(van);
            tetelOra.setEnabled(van);
            tetelHull.setEnabled(van);
            tetelAlak.setEnabled(van);
            tetelKioszt.setEnabled(van);
            tetelLapOldal.setEnabled(van);
            tetelLapReteg.setEnabled(van);
            tetelAktiv.setEnabled(van);
            tetelKategoria.setText(van ? ures(n.kategoria) : "");
            tetelKod.setText(van ? ures(n.kod) : "");
            tetelNev.setText(van ? ures(n.nev) : "");
            tetelAjanlatNev.setText(van ? ures(n.ajanlatNev) : "");
            if (van) {
                hozzaEgyseg(tetelEgyseg, n.egyseg);
                tetelEgyseg.setSelectedItem(ures(n.egyseg).isEmpty() ? "m2" : n.egyseg);
            }
            tetelOra.setText(van ? GipszArajanlatAblak.szam(n.oraPerEgyseg) : "");
            tetelHull.setText(van ? GipszArajanlatAblak.szam(effektivHulladek(n) * 100d) : "");
            tetelAlak.setText(van ? GipszArajanlatAblak.szam(n.alakSzorzo) : "");
            tetelKioszt.setText(van ? GipszArajanlatAblak.szam(n.oszlopKiosztasM) : "");
            tetelLapOldal.setText(van ? Integer.toString(n.lapOldal) : "");
            tetelLapReteg.setText(van ? Integer.toString(n.lapReteg) : "");
            tetelAktiv.setSelected(van && n.aktiv);
            szakMezoToltes(van && n.szakagi() ? n : null);
        } finally {
            tetelCsend = false;
        }
    }

    private void tetelAlkalmaz() {
        if (tetelCsend || kijelolt == null || kijelolt.szakagi()) {
            return;
        }
        GipszNorma n = kijelolt;
        n.kategoria = tetelKategoria.getText() == null ? "" : tetelKategoria.getText().trim();
        n.kod = tetelKod.getText() == null ? "" : tetelKod.getText().trim();
        n.nev = tetelNev.getText() == null ? "" : tetelNev.getText().trim();
        n.ajanlatNev = tetelAjanlatNev.getText() == null ? "" : tetelAjanlatNev.getText().trim();
        Object egyseg = tetelEgyseg.getSelectedItem();
        if (egyseg != null) {
            n.egyseg = String.valueOf(egyseg).trim();
        }
        Double ora = GipszArajanlatAblak.olvas(tetelOra.getText());
        if (ora != null) {
            n.oraPerEgyseg = ora;
        }
        Double hull = GipszArajanlatAblak.olvas(tetelHull.getText());
        if (hull != null) {
            double alap = alapHulladekMost() * 100d;
            if (!n.hulladekSajat && Math.abs(hull - alap) < 0.05d) {
                n.hulladek = alapHulladekMost();
            } else {
                n.hulladekSajat = true;
                n.hulladek = Math.max(0, hull / 100d);
            }
        }
        Double alak = GipszArajanlatAblak.olvas(tetelAlak.getText());
        if (alak != null) {
            n.alakSzorzo = alak;
        }
        Double kioszt = GipszArajanlatAblak.olvas(tetelKioszt.getText());
        if (kioszt != null) {
            n.oszlopKiosztasM = kioszt;
        }
        Integer oldal = GipszArajanlatAblak.egesz(tetelLapOldal.getText());
        if (oldal != null && oldal >= 0) {
            n.lapOldal = oldal;
        }
        Integer reteg = GipszArajanlatAblak.egesz(tetelLapReteg.getText());
        if (reteg != null && reteg >= 0) {
            n.lapReteg = reteg;
        }
        n.aktiv = tetelAktiv.isSelected();
        jelol(n);
        normaFa.repaint();
        anyagFrissit();
    }

    private static String kategoriaSzoveg(GipszNorma n) {
        if (n != null && n.eszkozKategoria != null && !n.eszkozKategoria.isBlank()) {
            return n.eszkozKategoria.trim();
        }
        if (n == null || n.kategoria == null || n.kategoria.isBlank()) {
            return "Egyéb";
        }
        return n.kategoria.trim();
    }

    private static int katSorrend(String kat) {
        String kulcs = GipszEszkozKapocs.sorrendKulcs(kat);
        for (int i = 0; i < KATEGORIAK.length; i++) {
            if (KATEGORIAK[i].equalsIgnoreCase(kulcs)) {
                return i;
            }
        }
        return KATEGORIAK.length;
    }

    private static String ures(String szoveg) {
        return szoveg == null ? "" : szoveg.trim();
    }

    private double effektivHulladek(GipszNorma n) {
        if (n != null && n.hulladekSajat) {
            return Math.max(0, n.hulladek);
        }
        return alapHulladekMost();
    }

    private double alapHulladekMost() {
        return beallitas == null || beallitas.hulladek < 0 ? 0.05 : beallitas.hulladek;
    }

    private double alapOradijMost() {
        return beallitas == null ? 0 : beallitas.oradij;
    }

    private final class AnyagModell extends AbstractTableModel {
        private List<GipszNormaAnyag> anyagok() {
            GipszNorma n = kijeloltNorma();
            if (n == null || n.anyagok == null) {
                return java.util.Collections.emptyList();
            }
            return n.anyagok;
        }

        @Override
        public int getRowCount() {
            return anyagok().size();
        }

        @Override
        public int getColumnCount() {
            return ANYAG_OSZLOP.length;
        }

        @Override
        public String getColumnName(int column) {
            GipszNorma n = kijeloltNorma();
            if (n != null && n.szakagi()) {
                switch (column) {
                    case 0:
                        return "Anyag";
                    case 3:
                        return "Árforrás";
                    default:
                        return ANYAG_OSZLOP[column];
                }
            }
            return ANYAG_OSZLOP[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            if (rowIndex < 0 || rowIndex >= anyagok().size()) {
                return false;
            }
            GipszNorma n = kijeloltNorma();
            if (n != null && n.szakagi()) {
                return columnIndex == 4;
            }
            return columnIndex == 1 || columnIndex == 3 || columnIndex == 4;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            GipszNormaAnyag a = anyagok().get(rowIndex);
            GipszNorma n = kijeloltNorma();
            boolean szakagi = n != null && n.szakagi();
            switch (columnIndex) {
                case 0:
                    if (szakagi || a.fuggetlen) {
                        if (a.termekNev != null && !a.termekNev.isBlank()) {
                            return a.termekNev;
                        }
                        return a.nev == null || a.nev.isBlank() ? "névtelen szakági anyag" : a.nev;
                    }
                    if (a.termekId != null && a.termekNev != null && !a.termekNev.isBlank()) {
                        return a.termekNev;
                    }
                    return "nincs párosított termék";
                case 1:
                    return szakagi ? (a.egyseg == null || a.egyseg.isBlank() ? a.megjelenitoEgyseg() : a.egyseg)
                            : a.megjelenitoEgyseg();
                case 2:
                    return mennyisegSzoveg(a);
                case 3:
                    if (szakagi || a.fuggetlen) {
                        if (a.arHianyzik) {
                            return "árazatlan";
                        }
                        return a.beszallitoNev == null || a.beszallitoNev.isBlank() ? "internetes" : a.beszallitoNev;
                    }
                    if (a.beszallitoId == null) {
                        return "Alapértelmezett";
                    }
                    return a.beszallitoNev == null || a.beszallitoNev.isBlank()
                            ? "Alapértelmezett" : a.beszallitoNev;
                case 4:
                    if (szakagi || a.fuggetlen) {
                        return a.arHianyzik ? "" : GipszArajanlatAblak.szam(a.egysegar);
                    }
                    return GipszArajanlatAblak.szam(a.megjelenitoAr());
                case 5:
                    Double menny = fixMennyiseg(a);
                    if (menny == null) {
                        return "mérettől függ";
                    }
                    if (szakagi || a.fuggetlen) {
                        if (a.arHianyzik) {
                            return "árazatlan";
                        }
                        double vesztes = a.hulladek > 0 ? a.hulladek : 0;
                        return GipszArajanlatAblak.ft(menny * (1d + vesztes) * a.egysegar);
                    }
                    return GipszArajanlatAblak.ft(a.sorFt(menny));
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            List<GipszNormaAnyag> lista = anyagok();
            if (rowIndex < 0 || rowIndex >= lista.size()) {
                return;
            }
            GipszNormaAnyag a = lista.get(rowIndex);
            String szoveg = aValue == null ? "" : String.valueOf(aValue).trim();
            if (columnIndex == 4) {
                egysegarMent(a, szoveg, rowIndex);
                return;
            }
            if (columnIndex == 1) {
                if (!szoveg.isEmpty()) {
                    a.arEgyseg = szoveg;
                    jelolAnyag(kijeloltNorma());
                    fireTableRowsUpdated(rowIndex, rowIndex);
                }
                return;
            }
            if (columnIndex != 3) {
                return;
            }
            if (szoveg.isEmpty() || "Alapértelmezett".equals(szoveg)) {
                a.beszallitoId = null;
                a.beszallitoNev = "";
            } else {
                a.beszallitoId = null;
                a.beszallitoNev = "";
                for (GipszTermekParosito.Beszallito beszallito : beszallitok) {
                    if (szoveg.equals(beszallito.nev)) {
                        a.beszallitoId = beszallito.id;
                        a.beszallitoNev = beszallito.nev;
                        break;
                    }
                }
            }
            jelolAnyag(kijeloltNorma());
        }
    }

    private String mennyisegSzoveg(GipszNormaAnyag a) {
        Double menny = fixMennyiseg(a);
        if (a == null || menny == null) {
            return "kiosztás szerint";
        }
        double megjelenitett = menny;
        if (a.nagyEgyseg() && a.atvalto > 0) {
            megjelenitett = menny / a.atvalto;
        }
        return GipszArajanlatAblak.szam(megjelenitett);
    }

    private Double fixMennyiseg(GipszNormaAnyag a) {
        // A norma rács az eszközön beállított mennyiséget mutatja (eszkoz_termekek).
        // A hulladék külön mező marad; a lap oldal × réteg és a hulladékszorzó nem írja felül.
        if (a == null) {
            return null;
        }
        return a.mennyisegPerEgyseg;
    }

    private void anyagOsszegFrissit() {
        GipszNorma n = kijeloltNorma();
        double osszeg = 0;
        if (n != null && n.anyagok != null) {
            for (GipszNormaAnyag a : n.anyagok) {
                if (a == null) {
                    continue;
                }
                Double menny = fixMennyiseg(a);
                if (menny != null) {
                    if (n.szakagi() || a.fuggetlen) {
                        if (!a.arHianyzik) {
                            double vesztes = a.hulladek > 0 ? a.hulladek : 0;
                            osszeg += menny * (1d + vesztes) * a.egysegar;
                        }
                    } else {
                        osszeg += a.sorFt(menny);
                    }
                }
            }
        }
        String szoveg = "Anyagár összesen: " + GipszArajanlatAblak.ft(osszeg) + " / egység";
        if (n != null) {
            szoveg += " | munkadíj: "
                    + GipszArajanlatAblak.ft(n.oraPerEgyseg * alapOradijMost());
        }
        if (n != null && n.szakagi() && (n.anyagok == null || n.anyagok.isEmpty())) {
            szoveg = "Nincs anyag: gép- és munkadíjas tétel. | munkadíj: "
                    + GipszArajanlatAblak.ft(n.oraPerEgyseg * alapOradijMost());
        }
        anyagOsszeg.setText(szoveg);
    }

    private void anyagListabol() {
        GipszNorma n = kijeloltNorma();
        if (n != null && n.szakagi()) {
            info("A szakági anyag a független törzsből jön, nem a raktárból.");
            return;
        }
        if (n == null || tarolo == null) {
            info("Válasszon normát.");
            return;
        }
        List<GipszTarolo.TermekSor> termekek;
        List<GipszTarolo.KategoriaSor> kategoriak;
        try {
            termekek = tarolo.termekSorok();
            kategoriak = tarolo.kategoriak();
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        JTree fa = new JTree(new DefaultTreeModel(termekFa(kategoriak, termekek, "")));
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        JTextField keres = new JTextField();
        keres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(java.util.Locale.ROOT);
                ((DefaultTreeModel) fa.getModel()).setRoot(termekFa(kategoriak, termekek, q));
                for (int i = 0; i < fa.getRowCount(); i++) {
                    fa.expandRow(i);
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                szur();
            }
        });
        JTextField menny = new JTextField("1");
        JComboBox<String> egysegValaszto = new JComboBox<>();
        JComboBox<String> besz = new JComboBox<>();
        besz.addItem("Alapértelmezett");
        for (GipszTermekParosito.Beszallito b : beszallitok) {
            if (b.nev != null && !b.nev.isBlank()) {
                besz.addItem(b.nev);
            }
        }
        fa.addTreeSelectionListener(e -> {
            egysegValaszto.removeAllItems();
            Object utolso = fa.getLastSelectedPathComponent();
            if (!(utolso instanceof DefaultMutableTreeNode)) {
                return;
            }
            Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
            if (adat instanceof GipszTarolo.TermekSor) {
                GipszTarolo.TermekSor termek = (GipszTarolo.TermekSor) adat;
                hozzaEgyseg(egysegValaszto, termek.egyseg2);
                hozzaEgyseg(egysegValaszto, termek.egyseg);
            }
        });
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(keres, BorderLayout.NORTH);
        panel.add(new JScrollPane(fa), BorderLayout.CENTER);
        JPanel also = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 4);
        also.add(new JLabel("Mennyiség / egység"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        also.add(menny, c);
        c.gridx = 0;
        c.gridy = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        also.add(new JLabel("Egység"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        also.add(egysegValaszto, c);
        c.gridx = 0;
        c.gridy = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        also.add(new JLabel("Beszállító"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        also.add(besz, c);
        panel.add(also, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(560, 460));
        int valasz = JOptionPane.showConfirmDialog(this, panel, "Anyag a listából",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        Object kijelolt = fa.getLastSelectedPathComponent();
        GipszTarolo.TermekSor termek = null;
        if (kijelolt instanceof DefaultMutableTreeNode
                && ((DefaultMutableTreeNode) kijelolt).getUserObject() instanceof GipszTarolo.TermekSor) {
            termek = (GipszTarolo.TermekSor) ((DefaultMutableTreeNode) kijelolt).getUserObject();
        }
        if (valasz != JOptionPane.OK_OPTION || termek == null) {
            return;
        }
        Double mennyiseg = GipszArajanlatAblak.olvas(menny.getText());
        if (mennyiseg == null) {
            hiba("A mennyiség szám legyen.");
            return;
        }
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.normaId = n.id;
        anyag.termekId = termek.id;
        anyag.termekNev = termek.nev;
        String kis = tisztitEgyseg(termek.egyseg2);
        if (kis.isBlank()) {
            kis = tisztitEgyseg(termek.egyseg);
        }
        anyag.egyseg = kis;
        anyag.egysegFo = tisztitEgyseg(termek.egyseg);
        anyag.egysegMasodik = tisztitEgyseg(termek.egyseg2);
        anyag.atvalto = termek.atvalto;
        Object valasztottEgyseg = egysegValaszto.getSelectedItem();
        anyag.arEgyseg = valasztottEgyseg == null || String.valueOf(valasztottEgyseg).isBlank()
                ? kis : tisztitEgyseg(String.valueOf(valasztottEgyseg));
        anyag.mennyisegPerEgyseg = mennyiseg;
        anyag.szerep = GipszEszkozKapocs.szerepTermekbol(termek.nev);
        String beszNev = besz.getSelectedItem() == null ? "" : String.valueOf(besz.getSelectedItem());
        if (!"Alapértelmezett".equals(beszNev)) {
            for (GipszTermekParosito.Beszallito b : beszallitok) {
                if (beszNev.equals(b.nev)) {
                    anyag.beszallitoId = b.id;
                    anyag.beszallitoNev = b.nev;
                    break;
                }
            }
        }
        if (n.anyagok == null) {
            n.anyagok = new ArrayList<>();
        }
        n.anyagok.add(anyag);
        jelolAnyag(n);
        try {
            tarolo.mentesNorma(n, true);
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        anyagModositott.remove(n);
        if (mentve != null) {
            mentve.run();
        }
        frissNorma(n.id);
    }

    private static void hozzaEgyseg(JComboBox<String> combo, String egyseg) {
        String tiszta = tisztitEgyseg(egyseg);
        if (tiszta.isBlank()) {
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (tiszta.equalsIgnoreCase(combo.getItemAt(i))) {
                return;
            }
        }
        combo.addItem(tiszta);
    }

    private static String tisztitEgyseg(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return "";
        }
        String csupasz = szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
        if (csupasz.equalsIgnoreCase("m2") || csupasz.equalsIgnoreCase("m²")) {
            return "m²";
        }
        return csupasz;
    }

    private DefaultMutableTreeNode termekFa(List<GipszTarolo.KategoriaSor> kategoriak,
            List<GipszTarolo.TermekSor> termekek, String szuro) {
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Termékek");
        java.util.Map<Integer, DefaultMutableTreeNode> csomopok = new java.util.LinkedHashMap<>();
        java.util.Map<Integer, GipszTarolo.KategoriaSor> szerintId = new java.util.HashMap<>();
        if (kategoriak != null) {
            for (GipszTarolo.KategoriaSor kat : kategoriak) {
                if (kat == null) {
                    continue;
                }
                szerintId.put(kat.id, kat);
                csomopok.put(kat.id, new DefaultMutableTreeNode(kat));
            }
            for (GipszTarolo.KategoriaSor kat : kategoriak) {
                if (kat == null) {
                    continue;
                }
                DefaultMutableTreeNode csomop = csomopok.get(kat.id);
                DefaultMutableTreeNode szulo = csomopok.get(kat.fomappa);
                if (szulo == null || kat.fomappa == kat.id) {
                    gyoker.add(csomop);
                } else {
                    szulo.add(csomop);
                }
            }
        }
        String q = szuro == null ? "" : szuro;
        if (termekek != null) {
            for (GipszTarolo.TermekSor termek : termekek) {
                if (termek == null) {
                    continue;
                }
                if (!q.isEmpty() && !termek.nev.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    continue;
                }
                DefaultMutableTreeNode szulo = csomopok.get(termek.kategoria);
                if (szulo == null) {
                    szulo = gyoker;
                }
                szulo.add(new DefaultMutableTreeNode(termek));
            }
        }
        if (!q.isEmpty()) {
            metsziUres(gyoker);
        }
        return gyoker;
    }

    private static void metsziUres(DefaultMutableTreeNode csomop) {
        for (int i = csomop.getChildCount() - 1; i >= 0; i--) {
            DefaultMutableTreeNode gyerek = (DefaultMutableTreeNode) csomop.getChildAt(i);
            metsziUres(gyerek);
            Object adat = gyerek.getUserObject();
            if (!(adat instanceof GipszTarolo.TermekSor) && gyerek.getChildCount() == 0) {
                csomop.remove(i);
            }
        }
    }

    private void kapcsolatTorol() {
        GipszNorma n = kijeloltNorma();
        if (n != null && n.szakagi()) {
            info("A szakági anyagkapcsolat a katalógus része; itt nem töröljük.");
            return;
        }
        int row = anyagTabla.getSelectedRow();
        if (n == null || n.anyagok == null || row < 0 || row >= n.anyagok.size()) {
            info("Válasszon anyagkapcsolatot.");
            return;
        }
        n.anyagok.remove(row);
        jelolAnyag(n);
        try {
            tarolo.mentesNorma(n, true);
        } catch (RuntimeException ex) {
            hiba(ex);
            return;
        }
        anyagModositott.remove(n);
        if (mentve != null) {
            mentve.run();
        }
        frissNorma(n.id);
    }

    private void frissNorma(int id) {
        List<GipszNorma> mind = tarolo.mindenNorma();
        for (int i = 0; i < normak.size(); i++) {
            if (normak.get(i).id == id) {
                for (GipszNorma uj : mind) {
                    if (uj != null && uj.id == id) {
                        if (uj.anyagok == null) {
                            uj.anyagok = new ArrayList<>();
                        }
                        normak.set(i, uj);
                        if (kijelolt != null && kijelolt.id == id) {
                            kijelolt = uj;
                        }
                        break;
                    }
                }
                break;
            }
        }
        faFrissit();
        tetelMezoToltes();
        anyagFrissit();
        modValt();
    }

    private void szakFigyelo() {
        DocumentListener friss = new DocumentListener() {
            private void kesz() {
                szakAlkalmaz();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                kesz();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                kesz();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                kesz();
            }
        };
        szakKategoria.getDocument().addDocumentListener(friss);
        szakKod.getDocument().addDocumentListener(friss);
        szakNev.getDocument().addDocumentListener(friss);
        szakAjanlatNev.getDocument().addDocumentListener(friss);
        szakGep.getDocument().addDocumentListener(friss);
        szakGepora.getDocument().addDocumentListener(friss);
        szakSzakmunkas.getDocument().addDocumentListener(friss);
        szakEgyseg.addActionListener(e -> szakAlkalmaz());
        szakAktiv.addActionListener(e -> szakAlkalmaz());
        szakKategoria.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!tetelCsend) {
                    faFrissit();
                }
            }
        });
    }

    private void szakMezoToltes(GipszNorma n) {
        boolean van = n != null;
        szakSzakag.setEnabled(van);
        szakKategoria.setEnabled(van);
        szakKod.setEnabled(van);
        szakNev.setEnabled(van);
        szakAjanlatNev.setEnabled(van);
        szakEgyseg.setEnabled(van);
        szakGep.setEnabled(van);
        szakGepora.setEnabled(van);
        szakSzakmunkas.setEnabled(van);
        szakOra.setEnabled(van);
        szakAktiv.setEnabled(van);
        szakSzakag.setText(van ? ures(n.szakag) : "");
        szakKategoria.setText(van ? ures(n.kategoria) : "");
        szakKod.setText(van ? ures(n.kod) : "");
        szakNev.setText(van ? ures(n.nev) : "");
        szakAjanlatNev.setText(van ? ures(n.ajanlatNev) : "");
        if (van) {
            hozzaEgyseg(szakEgyseg, n.egyseg);
            szakEgyseg.setSelectedItem(ures(n.egyseg).isEmpty() ? "m3" : n.egyseg);
        }
        szakGep.setText(van ? ures(n.gepTipus) : "");
        szakGepora.setText(van ? GipszArajanlatAblak.szam(n.geporaPerEgyseg) : "");
        szakSzakmunkas.setText(van ? GipszArajanlatAblak.szam(n.szakmunkasOraPerEgyseg) : "");
        szakOra.setText(van ? GipszArajanlatAblak.szam(n.oraPerEgyseg) : "");
        szakAktiv.setSelected(van && n.aktiv);
    }

    private void szakAlkalmaz() {
        if (tetelCsend || kijelolt == null || !kijelolt.szakagi()) {
            return;
        }
        GipszNorma n = kijelolt;
        n.kategoria = szakKategoria.getText() == null ? "" : szakKategoria.getText().trim();
        n.kod = szakKod.getText() == null ? "" : szakKod.getText().trim();
        n.nev = szakNev.getText() == null ? "" : szakNev.getText().trim();
        n.ajanlatNev = szakAjanlatNev.getText() == null ? "" : szakAjanlatNev.getText().trim();
        Object egyseg = szakEgyseg.getSelectedItem();
        if (egyseg != null) {
            n.egyseg = String.valueOf(egyseg).trim();
        }
        n.gepTipus = szakGep.getText() == null ? "" : szakGep.getText().trim();
        Double gep = GipszArajanlatAblak.olvas(szakGepora.getText());
        if (gep != null) {
            n.geporaPerEgyseg = gep;
        }
        Double szak = GipszArajanlatAblak.olvas(szakSzakmunkas.getText());
        if (szak != null) {
            n.szakmunkasOraPerEgyseg = szak;
        }
        n.oraPerEgyseg = n.geporaPerEgyseg + n.szakmunkasOraPerEgyseg;
        n.aktiv = szakAktiv.isSelected();
        n.eszkozKategoria = KalkulacioNormaFa.faUtvonal(n);
        jelol(n);
        szakOra.setText(GipszArajanlatAblak.szam(n.oraPerEgyseg));
        normaFa.repaint();
        anyagFrissit();
    }

    private void modValt() {
        boolean szak = kijelolt != null && kijelolt.szakagi();
        if (urlapKartya != null && urlapKartyak != null) {
            urlapKartya.show(urlapKartyak, szak ? "szakagi" : "gipsz");
        }
        if (anyagGombKartya != null && anyagGombKartyak != null) {
            anyagGombKartya.show(anyagGombKartyak, szak ? "szakagi" : "gipsz");
        }
        anyagSegitseg.setText(szak
                ? "A szakági anyag a független törzsből jön, nem a raktárból. Az egységár a táblában szerkeszthető; a kézi ár felülírja az interneteset, és megmarad."
                : "A termék a törzsből jön. Az egységár a táblában szerkeszthető, és a raktári nettó árat írja.");
        if (ujNormaGomb != null) {
            ujNormaGomb.setEnabled(!szak);
        }
        if (tetelTorolGomb != null) {
            tetelTorolGomb.setEnabled(!szak);
        }
        if (eszkozGomb != null) {
            eszkozGomb.setEnabled(!szak);
        }
    }

    private void szakagiMentes(GipszNorma n) {
        if (szakagiTarolo == null || n == null || !n.szakagi()) {
            return;
        }
        int sid = SzakagiAzon.szakagiId(n.id);
        SzakagiNorma eredeti = null;
        for (SzakagiNorma s : szakagiTarolo.normak(false)) {
            if (s != null && s.id == sid) {
                eredeti = s;
                break;
            }
        }
        if (eredeti == null) {
            throw new IllegalStateException("A szakági norma nem található: " + n.kod);
        }
        eredeti.kategoria = n.kategoria;
        eredeti.kod = n.kod;
        eredeti.nev = n.nev;
        eredeti.ajanlatNev = n.ajanlatNev;
        eredeti.egyseg = n.egyseg;
        eredeti.geporaPerEgyseg = n.geporaPerEgyseg;
        eredeti.szakmunkasOraPerEgyseg = n.szakmunkasOraPerEgyseg;
        eredeti.oraPerEgyseg = n.oraPerEgyseg;
        eredeti.gepTipus = n.gepTipus;
        eredeti.hulladek = n.hulladek;
        eredeti.megjegyzes = n.megjegyzes;
        eredeti.aktiv = n.aktiv;
        szakagiTarolo.mentesNorma(eredeti, System.getProperty("user.name", "ismeretlen"));
    }

    private void szakagiAnyagFul() {
        if (ful == null || szakagiAnyagPanel == null) {
            info("A szakági anyagtörzs nem elérhető.");
            return;
        }
        ful.setSelectedIndex(1);
        GipszNormaAnyag anyag = kijeloltSzakagiAnyag();
        if (anyag != null) {
            szakagiAnyagPanel.anyagKijelol(anyag.szakagiAnyagId);
        }
    }

    private void szakagiArakFrissit() {
        int megmaradt = kijelolt == null ? 0 : kijelolt.id;
        int anyagSor = anyagTabla.getSelectedRow();
        katalogusBetolt();
        kijelolt = null;
        if (megmaradt > 0) {
            for (GipszNorma n : normak) {
                if (n != null && n.id == megmaradt) {
                    kijelolt = n;
                    break;
                }
            }
        }
        faFrissit();
        tetelMezoToltes();
        anyagFrissit();
        modValt();
        if (anyagSor >= 0 && anyagSor < anyagTabla.getRowCount()) {
            anyagTabla.setRowSelectionInterval(anyagSor, anyagSor);
        }
        if (mentve != null) {
            mentve.run();
        }
    }

    /**
     * A kijelölt tétel anyagának egységára. Szakáginál a kézi {@code szakagi_anyag_ar}
     * mentés, gipszkartonnál a raktári {@code termek_arak} út. A haszonképletet nem érinti.
     */
    private void egysegarMent(GipszNormaAnyag anyag, String szoveg, int rowIndex) {
        Double ar = GipszArajanlatAblak.olvas(szoveg);
        if (ar == null || ar <= 0) {
            hiba("Az egységár pozitív szám legyen.");
            anyagModell.fireTableRowsUpdated(rowIndex, rowIndex);
            return;
        }
        GipszNorma n = kijeloltNorma();
        if (n != null && n.szakagi()) {
            szakagiEgysegarMent(anyag, ar, rowIndex);
            return;
        }
        gipszEgysegarMent(anyag, ar, rowIndex);
    }

    private void szakagiEgysegarMent(GipszNormaAnyag anyag, double ar, int rowIndex) {
        if (anyag == null || anyag.szakagiAnyagId == null || anyag.szakagiAnyagId <= 0 || szakagiTarolo == null) {
            hiba("A szakági anyag nem azonosítható.");
            anyagModell.fireTableRowsUpdated(rowIndex, rowIndex);
            return;
        }
        if (!anyag.arHianyzik && Math.abs(anyag.egysegar - ar) < 0.005d) {
            return;
        }
        SzakagiAnyag torzs = szakagiTarolo.anyag(anyag.szakagiAnyagId);
        String egyseg = torzs == null || torzs.egyseg == null || torzs.egyseg.isBlank()
                ? ures(anyag.egyseg) : torzs.egyseg;
        try {
            szakagiTarolo.mentesKeziAr(anyag.szakagiAnyagId, ar, egyseg, "kézi felülírás",
                    System.getProperty("user.name", "ismeretlen"));
        } catch (RuntimeException ex) {
            hiba(ex);
            anyagModell.fireTableRowsUpdated(rowIndex, rowIndex);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            szakagiArakFrissit();
            if (szakagiAnyagPanel != null) {
                szakagiAnyagPanel.ujratolt();
            }
        });
    }

    private void gipszEgysegarMent(GipszNormaAnyag anyag, double ar, int rowIndex) {
        if (anyag == null || anyag.termekId == null || anyag.termekId <= 0 || tarolo == null) {
            hiba("Nincs párosított termék, az ár nem menthető.");
            anyagModell.fireTableRowsUpdated(rowIndex, rowIndex);
            return;
        }
        if (Math.abs(anyag.megjelenitoAr() - ar) < 0.005d) {
            return;
        }
        boolean mentveAr = tarolo.mentesTermekNettoAr(anyag.termekId, anyag.beszallitoId,
                anyag.megjelenitoEgyseg(), ar);
        if (!mentveAr) {
            hiba("Az anyag egységárát nem sikerült menteni.");
            anyagModell.fireTableRowsUpdated(rowIndex, rowIndex);
            return;
        }
        int termekId = anyag.termekId;
        SwingUtilities.invokeLater(() -> gipszArakFrissit(termekId));
    }

    /** A raktári termék új ára után a fa minden érintett gipsz tételét újraolvassa. */
    private void gipszArakFrissit(int termekId) {
        if (termekId <= 0 || tarolo == null) {
            return;
        }
        int anyagSor = anyagTabla.getSelectedRow();
        List<GipszNorma> erintett = new ArrayList<>();
        for (GipszNorma n : normak) {
            if (n == null || n.szakagi() || n.anyagok == null) {
                continue;
            }
            for (GipszNormaAnyag a : n.anyagok) {
                if (a != null && a.termekId != null && a.termekId == termekId) {
                    n.anyagFeloldva = false;
                    erintett.add(n);
                    break;
                }
            }
        }
        if (!erintett.isEmpty()) {
            tarolo.feloldNormak(erintett);
        }
        faFrissit();
        anyagFrissit();
        if (anyagSor >= 0 && anyagSor < anyagTabla.getRowCount()) {
            anyagTabla.setRowSelectionInterval(anyagSor, anyagSor);
        }
        normaFa.repaint();
        if (mentve != null) {
            mentve.run();
        }
    }

    private GipszNormaAnyag kijeloltSzakagiAnyag() {
        GipszNorma n = kijeloltNorma();
        int row = anyagTabla.getSelectedRow();
        if (n == null || !n.szakagi() || n.anyagok == null || row < 0 || row >= n.anyagok.size()) {
            return null;
        }
        return n.anyagok.get(row);
    }

    private void szakagiKeziAr() {
        GipszNormaAnyag anyag = kijeloltSzakagiAnyag();
        if (anyag == null || anyag.szakagiAnyagId == null || szakagiTarolo == null) {
            info("Válasszon szakági anyag sort.");
            return;
        }
        SzakagiAnyag torzs = szakagiTarolo.anyag(anyag.szakagiAnyagId);
        String egyseg = torzs == null || torzs.egyseg == null || torzs.egyseg.isBlank()
                ? ures(anyag.egyseg) : torzs.egyseg;
        String be = JOptionPane.showInputDialog(this,
                "Kézi nettó egységár (Ft/" + egyseg + "). A kézi ár felülírja az interneteset, és megmarad.",
                "");
        if (be == null || be.isBlank()) {
            return;
        }
        try {
            double ar = Double.parseDouble(be.trim().replace(" ", "").replace(',', '.'));
            szakagiTarolo.mentesKeziAr(anyag.szakagiAnyagId, ar, egyseg, "kézi felülírás",
                    System.getProperty("user.name", "ismeretlen"));
            szakagiArakFrissit();
            if (szakagiAnyagPanel != null) {
                szakagiAnyagPanel.ujratolt();
            }
        } catch (NumberFormatException ex) {
            hiba("Az ár nem szám.");
        }
    }

    private void szakagiInternetAr() {
        GipszNormaAnyag anyag = kijeloltSzakagiAnyag();
        if (anyag == null || anyag.szakagiAnyagId == null || szakagiTarolo == null) {
            info("Válasszon szakági anyag sort.");
            return;
        }
        if (!SzakagiArValaszto.internetesFrissitesIrhat(szakagiTarolo.arak(anyag.szakagiAnyagId))) {
            info("Kézi ár van érvényben. Az internetes frissítés nem írja felül.");
            return;
        }
        SzakagiAnyag torzs = szakagiTarolo.anyag(anyag.szakagiAnyagId);
        if (torzs == null) {
            hiba("A szakági anyag nem található.");
            return;
        }
        SzakagiArFrissito.Eredmeny e = SzakagiArFrissito.leker(torzs);
        if (!e.siker) {
            info("Árazatlan marad: " + e.uzenet);
            return;
        }
        szakagiTarolo.mentesInternetesAr(torzs.id, e.netto, e.egyseg, e.url, torzs.gyarto, e.afaJelleg,
                System.getProperty("user.name", "ismeretlen"));
        szakagiArakFrissit();
        if (szakagiAnyagPanel != null) {
            szakagiAnyagPanel.ujratolt();
        }
    }

    private void szakagiAnyagSzerkeszt() {
        szakagiAnyagFul();
    }

}
