package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.beans.PropertyVetoException;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Vector;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import javax.swing.DropMode;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.TransferHandler;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

public class EszkozTar extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(EszkozTar.class.getName());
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
    Tervezo AlAblak;
    Vector columnNames = new Vector();
    private final DefaultMutableTreeNode tobbEszkozRoot = new DefaultMutableTreeNode("Nyomvonal csoportok");
    private final DefaultTreeModel tobbEszkozModel = new DefaultTreeModel(tobbEszkozRoot);
    private final javax.swing.JTree tobbEszkozFa = new javax.swing.JTree(tobbEszkozModel);
    private final javax.swing.JScrollPane jScrollPaneTobbEszkozFa = new javax.swing.JScrollPane(tobbEszkozFa);
    private final javax.swing.JPanel tobbEszkozPanel = new javax.swing.JPanel();
    private final javax.swing.JButton btnTobbEszkozTorol = new javax.swing.JButton("Kijelölt eltávolítása");
    private final javax.swing.JButton btnTobbEszkozUrit = new javax.swing.JButton("Lista ürítése");
    /** Falnézet ikon: Tervező alsó sáv (BezarBtn és állapot között). */
    public javax.swing.JPanel falIkonPozicioSav;
    private javax.swing.JTextField txtFalPadloCm;
    private javax.swing.JTextField txtPeremCm;
    private javax.swing.JRadioButton rbBalOldal;
    private javax.swing.JRadioButton rbJobbOldal;
    private javax.swing.ButtonGroup falOldalGroup;
    private javax.swing.JButton btnLerakPozicio;
    
    public EszkozTar(KezeloFelulet foAblak, Tervezo kisAblak) {
        FoAblak = foAblak;
        AlAblak = kisAblak;
        
        columnNames.add("Ssz");
        columnNames.add("Tétel megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Szín");
        columnNames.add("Mutat");
        initComponents();
        initTobbEszkozNyomvonalPanel();
        epitEszkozTarFoeLayout();
        btnFaliTeruletMod.setVisible(false);
        btnFaliTeruletMod.setSelected(AlAblak != null && AlAblak.isFaliSzerelesTeruletMod());
        initFalIkonPozicioSav();
        Indito();
        
        this.setLocation(200, 100);
        EszkozokLeker();
        initKereso();
    }
    
    public void EszkozokLeker() {
        EszkozokLeker(txtKereses.getText().trim());
    }

    /** Eszköz-katalógus gyorsítótár (kategórianevek pozíció szerint + kategória→eszköznevek). Munkamenet alatt stabil. */
    private static volatile List<String> katalogusKategoriak;
    private static volatile Map<String, List<String>> katalogusEszkozokKatSzerint;
    private static volatile long katalogusTimestampMs;
    private static final long KATALOGUS_TTL_MS = 15000;

    /** Eszköz-katalógus szerkesztése után: a következő építés frissen tölt. */
    public static void invalidateKatalogus() {
        katalogusKategoriak = null;
        katalogusEszkozokKatSzerint = null;
    }

    private void betoltKatalogusHaKell() {
        long now = System.currentTimeMillis();
        if (katalogusKategoriak != null && katalogusEszkozokKatSzerint != null
                && (now - katalogusTimestampMs) < KATALOGUS_TTL_MS) {
            return;
        }
        // 2 lekérdezés a korábbi 1 + N (kategóriánkénti) helyett.
        List<Map<String, Object>> katSorok = FoAblak.mysql.lekerAdatok(
                "eszkozkategoriak", Arrays.asList("nev", "id"), "ORDER BY pozicio ASC");
        List<String> katNevek = new java.util.ArrayList<>();
        for (Map<String, Object> katRow : katSorok) {
            katNevek.add(String.valueOf(katRow.get("nev")));
        }
        Map<String, List<String>> eszkozokKat = new java.util.HashMap<>();
        List<Map<String, Object>> eszSorok = FoAblak.mysql.lekerAdatok(
                "eszkozok", Arrays.asList("nev", "kategoria"), "ORDER BY kategoria ASC, nev ASC");
        for (Map<String, Object> eszRow : eszSorok) {
            String nev = String.valueOf(eszRow.get("nev"));
            String kat = String.valueOf(eszRow.get("kategoria"));
            eszkozokKat.computeIfAbsent(kat, k -> new java.util.ArrayList<>()).add(nev);
        }
        katalogusKategoriak = katNevek;
        katalogusEszkozokKatSzerint = eszkozokKat;
        katalogusTimestampMs = now;
    }

    private void EszkozokLeker(String szuro) {
        DefaultMutableTreeNode eszkozokNode = new DefaultMutableTreeNode("Eszközök");
        String szuroKisbetu = szuro == null ? "" : szuro.toLowerCase();

        betoltKatalogusHaKell();
        List<String> kategoriak = katalogusKategoriak;
        Map<String, List<String>> eszkozokKat = katalogusEszkozokKatSzerint;
        if (kategoriak == null || eszkozokKat == null) {
            return;
        }

        java.util.Map<String, DefaultMutableTreeNode> mappak = new java.util.LinkedHashMap<>();
        for (String kat_nev : kategoriak) {
            List<String> eszkozokData = eszkozokKat.getOrDefault(kat_nev, List.of());
            DefaultMutableTreeNode kategoriaNode = null;
            String elozo = "";
            for (String termek_nev : eszkozokData) {
                boolean megfelelSzuronek = szuroKisbetu.isEmpty()
                        || termek_nev.toLowerCase().contains(szuroKisbetu)
                        || kat_nev.toLowerCase().contains(szuroKisbetu);
                if (megfelelSzuronek && !elozo.equals(termek_nev)) {
                    if (kategoriaNode == null) {
                        kategoriaNode = rajzMappa(eszkozokNode, mappak, kat_nev);
                    }
                    kategoriaNode.add(new DefaultMutableTreeNode(termek_nev));
                    elozo = termek_nev;
                }
            }
        }

        DefaultTreeModel defaultTreeModel = new DefaultTreeModel( eszkozokNode );
        Eszkozok.setModel(defaultTreeModel);
    }

    /** A „ / ” kategóriaútvonal mappákra bomlik. A levél az eszköz neve marad. */
    private static DefaultMutableTreeNode rajzMappa(DefaultMutableTreeNode gyoker,
            java.util.Map<String, DefaultMutableTreeNode> mappak, String utvonal) {
        String[] reszek = (utvonal == null || utvonal.isBlank() ? "Egyéb" : utvonal).split(" / ");
        StringBuilder ut = new StringBuilder();
        DefaultMutableTreeNode szulo = gyoker;
        for (String resz : reszek) {
            String cim = resz == null ? "" : resz.trim();
            if (cim.isEmpty()) {
                continue;
            }
            if (ut.length() > 0) {
                ut.append(" / ");
            }
            ut.append(cim);
            String kulcs = ut.toString();
            DefaultMutableTreeNode node = mappak.get(kulcs);
            if (node == null) {
                node = new DefaultMutableTreeNode(cim);
                szulo.add(node);
                mappak.put(kulcs, node);
            }
            szulo = node;
        }
        return szulo;
    }

    private String sqlEscape(String ertek) {
        return ertek == null ? "" : ertek.replace("'", "''");
    }

    private void initKereso() {
        txtKereses.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                EszkozokLeker();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                EszkozokLeker();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                EszkozokLeker();
            }
        });
    }
    
    public void Beill() {
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        //Termekek.setBorder(eredeti);
        //Termekek.add(titlePane);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        FoAblak.repaint();
    }
    
    public void AblakFrissit() {
        DefaultMutableTreeNode root = (DefaultMutableTreeNode) Eszkozok.getModel().getRoot();
        root.removeAllChildren();
        ((DefaultTreeModel) Eszkozok.getModel()).reload();
        EszkozokLeker();
        /*if(Tipus == 1) {
            for (int i = MunkaLista.size() - 1; i >= 0; i--) {
                MunkaLista.remove(i);
            }
            MunkaListaLeker();
        }*/
    }
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png")));
        // Beill();
        // Kivalas();
    }

    /** Falnézet + ikon: egy sorban magasság, perem, rögzítés, BAL/JOBB, Lerak (Tervező alsó sáv). */
    private void initFalIkonPozicioSav() {
        falIkonPozicioSav = new javax.swing.JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        falIkonPozicioSav.add(new javax.swing.JLabel("Magasság:"));
        txtFalPadloCm = new javax.swing.JTextField("120", 5);
        falIkonPozicioSav.add(txtFalPadloCm);
        falIkonPozicioSav.add(new javax.swing.JLabel("cm"));
        falIkonPozicioSav.add(new javax.swing.JLabel("Perem:"));
        txtPeremCm = new javax.swing.JTextField("0", 4);
        falIkonPozicioSav.add(txtPeremCm);
        falIkonPozicioSav.add(new javax.swing.JLabel("cm"));
        chkFalMagassagFix = new javax.swing.JCheckBox("Magasság rögzítése", true);
        falIkonPozicioSav.add(chkFalMagassagFix);
        rbBalOldal = new javax.swing.JRadioButton("BAL", true);
        rbJobbOldal = new javax.swing.JRadioButton("JOBB");
        falOldalGroup = new javax.swing.ButtonGroup();
        falOldalGroup.add(rbBalOldal);
        falOldalGroup.add(rbJobbOldal);
        falIkonPozicioSav.add(rbBalOldal);
        falIkonPozicioSav.add(rbJobbOldal);
        btnLerakPozicio = new javax.swing.JButton("Lerak");
        btnLerakPozicio.addActionListener(evt -> {
            double perem = 0.0;
            try {
                perem = Double.parseDouble(txtPeremCm.getText().trim().replace(',', '.'));
            } catch (NumberFormatException ignored) {
            }
            String oldal = rbJobbOldal.isSelected() ? FalMeretSzamitas.OLDAL_JOBB : FalMeretSzamitas.OLDAL_BAL;
            AlAblak.lerakIkonPoziciobol(perem, getFalIkonPadloCm(), oldal);
        });
        falIkonPozicioSav.add(btnLerakPozicio);
        javax.swing.JButton btnMagassagAlkalmaz = new javax.swing.JButton("Magasság alkalmaz");
        btnMagassagAlkalmaz.addActionListener(evt -> AlAblak.alkalmazFalIkonMagassagKijeloltekre(getFalIkonPadloCm()));
        falIkonPozicioSav.add(btnMagassagAlkalmaz);
        javax.swing.JButton btnFalTukroz = new javax.swing.JButton("Tükröz fal");
        btnFalTukroz.addActionListener(e -> AlAblak.tukrozAktualisFal());
        falIkonPozicioSav.add(btnFalTukroz);
    }

    public double getFalIkonPadloCm() {
        if (txtFalPadloCm == null) {
            return 0.0;
        }
        try {
            return Double.parseDouble(txtFalPadloCm.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    /** Falnézet ikon: true = csak fal mentén húzás, magasság a mezőből (alapértelmezés). */
    public boolean isFalIkonMagassagFixalt() {
        return chkFalMagassagFix == null || chkFalMagassagFix.isSelected();
    }

    private void initTobbEszkozNyomvonalPanel() {
        Eszkozok.setDragEnabled(true);
        Eszkozok.setTransferHandler(new EszkozFaExportTransferHandler());
        Eszkozok.getSelectionModel().setSelectionMode(TreeSelectionModel.DISCONTIGUOUS_TREE_SELECTION);

        tobbEszkozFa.setRootVisible(true);
        tobbEszkozFa.setShowsRootHandles(true);
        tobbEszkozFa.setDragEnabled(false);
        tobbEszkozFa.setDropMode(DropMode.ON_OR_INSERT);
        tobbEszkozFa.setTransferHandler(new TobbEszkozFaTransferHandler());
        tobbEszkozFa.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tobbEszkozFa.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    btnTobbEszkozModActionPerformed(null);
                }
            }
        });

        btnTobbEszkozMod.setText("Kijelölt nyomvonal rajzolása");
        btnTobbEszkozMod.setToolTipText(
                "Húzd ide az eszközöket az eszköztárból. A kijelölt node a fő eszköz, "
                        + "az alatta lévő eszközök ugyanazon a nyomvonalon készülnek el. "
                        + "Ugyanaz az eszköz többször is behúzható (pl. több azonos kábel).");
        btnTobbEszkozTorol.addActionListener(evt -> torolKijeloltTobbEszkozNode());
        btnTobbEszkozUrit.addActionListener(evt -> {
            tobbEszkozRoot.removeAllChildren();
            tobbEszkozModel.reload();
        });

        tobbEszkozPanel.setBorder(javax.swing.BorderFactory.createTitledBorder("Több eszköz nyomvonalon"));
        javax.swing.GroupLayout tobbLayout = new javax.swing.GroupLayout(tobbEszkozPanel);
        tobbEszkozPanel.setLayout(tobbLayout);
        tobbLayout.setHorizontalGroup(
                tobbLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(jScrollPaneTobbEszkozFa, javax.swing.GroupLayout.DEFAULT_SIZE, 307, Short.MAX_VALUE)
                        .addComponent(btnTobbEszkozMod, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(tobbLayout.createSequentialGroup()
                                .addComponent(btnTobbEszkozTorol, javax.swing.GroupLayout.DEFAULT_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnTobbEszkozUrit, javax.swing.GroupLayout.DEFAULT_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        tobbLayout.setVerticalGroup(
                tobbLayout.createSequentialGroup()
                        .addComponent(jScrollPaneTobbEszkozFa, javax.swing.GroupLayout.PREFERRED_SIZE, 112,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnTobbEszkozMod)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(tobbLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(btnTobbEszkozTorol)
                                .addComponent(btnTobbEszkozUrit))
        );

        tobbEszkozFa.expandPath(new TreePath(tobbEszkozRoot.getPath()));
    }

    /** Eszköztár fő elrendezés: keresés, fa, nyomvonal-csoport (kedvencek külön dock panel). */
    private void epitEszkozTarFoeLayout() {
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jLabelKereses)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtKereses)
                                .addContainerGap())
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 331, Short.MAX_VALUE)
                        .addComponent(tobbEszkozPanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(magassagpanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addContainerGap()));
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabelKereses)
                                        .addComponent(txtKereses, javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 260, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(tobbEszkozPanel, javax.swing.GroupLayout.PREFERRED_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(magassagpanel, javax.swing.GroupLayout.PREFERRED_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
    }

    /** Kijelölt eszköz neve az eszközfában (kedvencekhez). */
    public String kivalasztottEszkozNev() {
        javax.swing.tree.TreePath path = Eszkozok.getSelectionPath();
        if (path == null) {
            return null;
        }
        Object node = path.getLastPathComponent();
        if (!(node instanceof DefaultMutableTreeNode dm)) {
            return null;
        }
        Object uo = dm.getUserObject();
        if (uo == null) {
            return null;
        }
        String nev = String.valueOf(uo);
        if (FoAblak == null || FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='" + nev.replace("'", "''") + "'") == 0) {
            return null;
        }
        return nev;
    }

    private void torolKijeloltTobbEszkozNode() {
        TreePath path = tobbEszkozFa.getSelectionPath();
        if (path == null) {
            return;
        }
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
        if (node == tobbEszkozRoot) {
            tobbEszkozRoot.removeAllChildren();
            tobbEszkozModel.reload();
            return;
        }
        tobbEszkozModel.removeNodeFromParent(node);
    }

    private void frissitFalPozicioPanelLathatosag(boolean ikonEszkoz) {
        boolean fal = AlAblak != null && AlAblak.isFalNezetMod() && ikonEszkoz;
        if (magassagpanel != null) {
            magassagpanel.setVisible(AlAblak != null && AlAblak.allapot == 5);
        }
        if (AlAblak != null) {
            AlAblak.frissitFalIkonPozicioSavLathato(fal);
        }
    }

    public void setFaliTeruletGombAllapot(boolean lathato, boolean kijelolt) {
        if (btnFaliTeruletMod == null) {
            return;
        }
        btnFaliTeruletMod.setVisible(lathato);
        btnFaliTeruletMod.setSelected(kijelolt);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        Gk1 = new javax.swing.ButtonGroup();
        FajlKivalasztas = new javax.swing.JFileChooser();
        jLabelKereses = new javax.swing.JLabel();
        txtKereses = new javax.swing.JTextField();
        jScrollPane2 = new javax.swing.JScrollPane();
        Eszkozok = new javax.swing.JTree();
        magassagpanel = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        Bm = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();
        btnFaliTeruletMod = new javax.swing.JToggleButton();

        FajlKivalasztas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FajlKivalasztasActionPerformed(evt);
            }
        });

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Táblázat");
        setAlignmentX(100.0F);
        setAlignmentY(100.0F);
        setName("RajzOlvasoTabla"); // NOI18N

        jLabelKereses.setText("Keresés:");

        Eszkozok.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                EszkozokMouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(Eszkozok);

        btnTobbEszkozMod = new javax.swing.JButton();
        btnTobbEszkozMod.setText("Több eszköz egy nyomvonalon");
        btnTobbEszkozMod.setToolTipText(
                "Tartsd Ctrl-t és kattints több egyenes eszközre a fában, majd nyomd meg ezt. "
                        + "Egy húzással mindegyik eszközből készül egy szakasz.");
        btnTobbEszkozMod.addActionListener(evt -> btnTobbEszkozModActionPerformed(evt));

        Eszkozok.getSelectionModel().setSelectionMode(
                javax.swing.tree.TreeSelectionModel.DISCONTIGUOUS_TREE_SELECTION);

        jLabel3.setText("Magasság:");

        Bm.setText("300");
        Bm.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                BmKeyReleased(evt);
            }
        });

        jLabel6.setText("cm");
        btnFaliTeruletMod.setText("Fali terület (4 fal)");
        btnFaliTeruletMod.setFocusable(false);
        btnFaliTeruletMod.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFaliTeruletModActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout magassagpanelLayout = new javax.swing.GroupLayout(magassagpanel);
        magassagpanel.setLayout(magassagpanelLayout);
        magassagpanelLayout.setHorizontalGroup(
            magassagpanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(magassagpanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Bm, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel6)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnFaliTeruletMod)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        magassagpanelLayout.setVerticalGroup(
            magassagpanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(magassagpanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(magassagpanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, 25, Short.MAX_VALUE)
                    .addComponent(Bm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6)
                    .addComponent(btnFaliTeruletMod))
                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("RajzOlvasoTabla");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    
    private void FajlKivalasztasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlKivalasztasActionPerformed
        
    }//GEN-LAST:event_FajlKivalasztasActionPerformed

    private void EszkozokMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_EszkozokMouseClicked
        if (evt.getClickCount() == 2) { // Dupla kattintás
                    TreePath selectedPath = Eszkozok.getSelectionPath();
                    if (selectedPath != null) {
                        DefaultMutableTreeNode selectedNode = 
                            (DefaultMutableTreeNode) selectedPath.getLastPathComponent();
                        if (selectedNode.getChildCount() > 0) {
                            return;
                        }
                        String eszkozNev = selectedNode.getUserObject().toString();
                        alkalmazEszkozValasztas(eszkozNev);
                    }
                }
    }//GEN-LAST:event_EszkozokMouseClicked

    private void BmKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BmKeyReleased
        double cm = parseMagassagCm(Bm.getText());
        if (cm <= 0.0) {
            return;
        }
        if (AlAblak != null) {
            AlAblak.mentProjektAlapMagassagCm(cm);
        }
        int frissitett = AlAblak != null ? AlAblak.alkalmazBelmagassagKijeloltekre(cm) : 0;
        if (frissitett == 0) {
            return;
        }
        if (AlAblak != null && AlAblak.Tabla != null) {
            AlAblak.Tabla.magassag.setText(cm + " cm");
            AlAblak.Tabla.magassagPanel.setVisible(true);
        }
        if (AlAblak != null && AlAblak.TervRajzLabel != null) {
            AlAblak.TervRajzLabel.repaint();
        }
    }//GEN-LAST:event_BmKeyReleased

    private void btnFaliTeruletModActionPerformed(java.awt.event.ActionEvent evt) {
        if (AlAblak == null) {
            return;
        }
        boolean aktiv = btnFaliTeruletMod.isSelected();
        AlAblak.setFaliSzerelesTeruletMod(aktiv);
        if (AlAblak.allapot == 12 || AlAblak.allapot == 60) {
            AlAblak.allapot = aktiv ? 60 : 12;
        }
        if (aktiv) {
            AlAblak.frissitAllapotUzenet("Fali szerelés terület mód aktív. Jelölj ki egy téglalapot (bal alsó -> jobb felső ajánlott).");
        } else {
            AlAblak.frissitAllapotUzenet("Fali szerelés egyenes mód aktív.");
        }
    }

    private void btnTobbEszkozModActionPerformed(java.awt.event.ActionEvent evt) {
        if (AlAblak == null) {
            return;
        }
        DefaultMutableTreeNode primaryNode = kivalasztottTobbEszkozFoNode();
        if (primaryNode == null) {
            JOptionPane.showMessageDialog(this,
                    "Húzz be legalább egy fő eszközt a nyomvonal fába, majd jelöld ki azt.",
                    "Több eszköz egy nyomvonalon", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String primary = String.valueOf(primaryNode.getUserObject());
        String primaryTipus = lekerEszkozTipus(primary);
        if (!egyenesEszkozTipus(primaryTipus)) {
            JOptionPane.showMessageDialog(this,
                    "A fő eszköz csak egyenes vagy egyenes-magassággal típus lehet: " + primary,
                    "Több eszköz egy nyomvonalon", JOptionPane.WARNING_MESSAGE);
            return;
        }
        java.util.List<String> kihagyottak = new java.util.ArrayList<>();
        int egyenesLeszarmazottDb = szamolTobbEszkozEgyenesLeszarmazottak(primaryNode, primary, kihagyottak);
        if (egyenesLeszarmazottDb == 0) {
            JOptionPane.showMessageDialog(this,
                    "A kijelölt fő eszköz alá húzz be legalább egy alárendelt egyenes eszközt. "
                            + (kihagyottak.isEmpty() ? "" : "\nKihagyva (nem egyenes): " + String.join(", ", kihagyottak)),
                    "Több eszköz egy nyomvonalon", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Tervezo.TobbEszkozNyomvonalNode nyomvonalFa = tobbEszkozNodeFromTree(primaryNode);
        AlAblak.beallitTobbEszkozRajzMod(nyomvonalFa, primaryTipus);
        magassagpanel.setVisible("Egyenes - Magassággal".equals(primaryTipus)
                || PlanWallRules.isFaliSzerelésNev(primary));
        btnFaliTeruletMod.setVisible(false);
        frissitFalPozicioPanelLathatosag(false);
        this.hide();
    }

    public void alkalmazEszkozValasztas(String eszkozNev) {
        AlAblak.torolTobbEszkozRajzMod();
        AlAblak.EszkozNev = eszkozNev;
        if(FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='"+eszkozNev+"'") > 0) {
            AlAblak.Txt.setText("Első pont: bal kattintás. Falra: bal gomb 1 mp a falvonalon.");
            magassagpanel.setVisible(false);
            frissitFalPozicioPanelLathatosag(false);
            btnFaliTeruletMod.setVisible(false);
            if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Egyenes - Magassággal")) {
                magassagpanel.setVisible(true);
                btnFaliTeruletMod.setVisible(false);
                AlAblak.allapot = 5;
            }
            else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Egyenes")) {
                boolean faliSzereles = PlanWallRules.isFaliSzerelésNev(eszkozNev);
                magassagpanel.setVisible(faliSzereles);
                btnFaliTeruletMod.setVisible(faliSzereles);
                btnFaliTeruletMod.setSelected(AlAblak.isFaliSzerelesTeruletMod());
                AlAblak.allapot = faliSzereles && AlAblak.isFaliSzerelesTeruletMod() ? 60 : 12;
                if (faliSzereles && AlAblak.isFaliSzerelesTeruletMod()) {
                    AlAblak.frissitAllapotUzenet("Fali terület mód: jelöld ki a terület két átellenes sarkát.");
                }
            }
            else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Téglalap")) {
                AlAblak.allapot = 6;
            }
            else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Ikon")) {
                AlAblak.allapot = 7;
                frissitFalPozicioPanelLathatosag(true);
                AlAblak.frissitAllapotUzenet(
                        "Falnézet ikon: magasság / perem az alsó sávban; pipa = rögzített magasság. „Lerak” = perem+magasság.");
                ((TervRajz) AlAblak.TervRajzLabel).folyamatos = 3;
                String ikonAdat = FoAblak.mysql.Leker("eszkozok", "ikon", "WHERE nev='"+eszkozNev+"'");
                String ikonPath = ikonAdat;
                if (ikonAdat != null && ikonAdat.startsWith("file:")) {
                    ikonPath = ikonAdat.substring(5);
                } else if (ikonAdat != null && !(ikonAdat.contains("\\") || ikonAdat.contains("/"))) {
                    String base = FoAblak.one_drive == null ? "" : FoAblak.one_drive.trim();
                    if ("Nincs".equalsIgnoreCase(base)) {
                        base = "";
                    }
                    if (!base.isEmpty() && !base.endsWith("\\") && !base.endsWith("/")) {
                        base = base + "\\";
                    }
                    ikonPath = base + "Kepek\\Villamos_icon\\" + ikonAdat + ".png";
                }
                ((TervRajz) AlAblak.TervRajzLabel).icon = new ImageIcon(ikonPath);
            }
            else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Szekrény")) {
                // Villamos szekrény: falnézeten ikon + magasság/perem sáv, mint a többi ikonnál.
                AlAblak.allapot = 7;
                AlAblak.szekrenyEszkozLerakas = true;
                frissitFalPozicioPanelLathatosag(true);
                AlAblak.frissitAllapotUzenet(
                        "Lakáselosztó: magasság / perem az alsó sávban; a kurzor alatt az ikon. Lerakás után az alaprajzon pozicionálod.");
                ((TervRajz) AlAblak.TervRajzLabel).folyamatos = 3;
                ((TervRajz) AlAblak.TervRajzLabel).icon = SzekrenyService.elonezetIkon(FoAblak);
            }
            else {
                ((TervRajz) AlAblak.TervRajzLabel).folyamatos = 0;
                ((TervRajz) AlAblak.TervRajzLabel).icon = null;
            }
            AlAblak.torolReferenciaMeres();
            AlAblak.megjegyezUtolsoRajzMod(AlAblak.allapot, AlAblak.Txt.getText());
            this.hide();
            String tipus = FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='" + eszkozNev + "'");
            boolean kabelVonal = ("Egyenes".equals(tipus) || "Egyenes - Magassággal".equals(tipus))
                    && !PlanWallRules.isFaliSzerelésNev(eszkozNev);
            if (kabelVonal) {
                NyomvonalSzinService.alkalmazAutomatikusSzin(AlAblak);
            } else {
                AlAblak.DolgozoSzin = Color.BLACK;
                AlAblak.DolgozoSzinN = "Fekete";
            }
        }
    }
    
    public void Kivalas() {
        //Ablak vizsgálat
        FoAblak.mdIFrameLebegore(this, EredetiBorder, Integer.valueOf(0));
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }

    private DefaultMutableTreeNode kivalasztottTobbEszkozFoNode() {
        TreePath path = tobbEszkozFa.getSelectionPath();
        if (path == null) {
            return tobbEszkozRoot.getChildCount() > 0
                    ? (DefaultMutableTreeNode) tobbEszkozRoot.getFirstChild() : null;
        }
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
        if (node == tobbEszkozRoot) {
            return tobbEszkozRoot.getChildCount() > 0
                    ? (DefaultMutableTreeNode) tobbEszkozRoot.getFirstChild() : null;
        }
        return node;
    }

    /** Egyenes típusú leszármazottak száma (ismétlődő név is külön számít). */
    private int szamolTobbEszkozEgyenesLeszarmazottak(DefaultMutableTreeNode node, String primary,
            java.util.List<String> kihagyottak) {
        int db = 0;
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode child = (DefaultMutableTreeNode) node.getChildAt(i);
            String nev = String.valueOf(child.getUserObject());
            String tipus = lekerEszkozTipus(nev);
            if (egyenesEszkozTipus(tipus)) {
                if (!nev.equals(primary)) {
                    db++;
                }
            } else if (letezoEszkoz(nev)) {
                kihagyottak.add(nev);
            }
            db += szamolTobbEszkozEgyenesLeszarmazottak(child, primary, kihagyottak);
        }
        return db;
    }

    private Tervezo.TobbEszkozNyomvonalNode tobbEszkozNodeFromTree(DefaultMutableTreeNode node) {
        if (node == null) {
            return null;
        }
        java.util.List<Tervezo.TobbEszkozNyomvonalNode> gyerekek = new java.util.ArrayList<>();
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode child = (DefaultMutableTreeNode) node.getChildAt(i);
            Tervezo.TobbEszkozNyomvonalNode gy = tobbEszkozNodeFromTree(child);
            if (gy != null) {
                gyerekek.add(gy);
            }
        }
        return new Tervezo.TobbEszkozNyomvonalNode(String.valueOf(node.getUserObject()), gyerekek);
    }

    private boolean letezoEszkoz(String nev) {
        return nev != null && !nev.isBlank()
                && FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='" + sqlEscape(nev) + "'") > 0;
    }

    private String lekerEszkozTipus(String nev) {
        if (nev == null || nev.isBlank()) {
            return "";
        }
        return FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='" + sqlEscape(nev) + "'");
    }

    private boolean egyenesEszkozTipus(String tipus) {
        return "Egyenes".equals(tipus) || "Egyenes - Magassággal".equals(tipus);
    }

    private final class EszkozFaExportTransferHandler extends TransferHandler {
        @Override
        protected Transferable createTransferable(JComponent c) {
            TreePath[] paths = Eszkozok.getSelectionPaths();
            if (paths == null || paths.length == 0) {
                return null;
            }
            Set<String> nevek = new LinkedHashSet<>();
            for (TreePath path : paths) {
                Object last = path.getLastPathComponent();
                if (!(last instanceof DefaultMutableTreeNode node)) {
                    continue;
                }
                String nev = String.valueOf(node.getUserObject());
                if (letezoEszkoz(nev)) {
                    nevek.add(nev);
                }
            }
            return nevek.isEmpty() ? null : new StringSelection(String.join("\n", nevek));
        }

        @Override
        public int getSourceActions(JComponent c) {
            return COPY;
        }
    }

    private final class TobbEszkozFaTransferHandler extends TransferHandler {
        @Override
        public boolean canImport(TransferSupport support) {
            if (!support.isDrop() || !support.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                return false;
            }
            support.setShowDropLocation(true);
            javax.swing.JTree.DropLocation dl = (javax.swing.JTree.DropLocation) support.getDropLocation();
            return dl != null && dl.getPath() != null;
        }

        @Override
        public boolean importData(TransferSupport support) {
            if (!canImport(support)) {
                return false;
            }
            String adat;
            try {
                adat = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
            } catch (UnsupportedFlavorException | IOException ex) {
                logger.log(Level.WARNING, "Több eszköz drag-drop hiba", ex);
                return false;
            }
            javax.swing.JTree.DropLocation dl = (javax.swing.JTree.DropLocation) support.getDropLocation();
            DefaultMutableTreeNode parent = (DefaultMutableTreeNode) dl.getPath().getLastPathComponent();
            int index = dl.getChildIndex();
            if (index < 0) {
                index = parent.getChildCount();
            }
            int beszurt = 0;
            for (String sor : adat.split("\\R")) {
                String nev = sor == null ? "" : sor.trim();
                if (nev.isEmpty() || !letezoEszkoz(nev)) {
                    continue;
                }
                DefaultMutableTreeNode uj = new DefaultMutableTreeNode(nev);
                tobbEszkozModel.insertNodeInto(uj, parent, Math.min(index + beszurt, parent.getChildCount()));
                beszurt++;
            }
            if (beszurt > 0) {
                tobbEszkozFa.expandPath(new TreePath(parent.getPath()));
            }
            return beszurt > 0;
        }
    }

    private double parseMagassagCm(String szoveg) {
        if (szoveg == null) {
            return -1.0;
        }
        try {
            return Double.parseDouble(szoveg.trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            return -1.0;
        }
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JTextField Bm;
    public javax.swing.JTree Eszkozok;
    private javax.swing.JFileChooser FajlKivalasztas;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    private javax.swing.JToggleButton btnFaliTeruletMod;
    private javax.swing.JButton btnTobbEszkozMod;
    public javax.swing.JLabel jLabel3;
    public javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabelKereses;
    private javax.swing.JScrollPane jScrollPane2;
    public javax.swing.JPanel magassagpanel;
    private javax.swing.JCheckBox chkFalMagassagFix;
    private javax.swing.JTextField txtKereses;
    // End of variables declaration//GEN-END:variables

}