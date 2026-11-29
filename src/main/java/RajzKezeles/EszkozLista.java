package RajzKezeles;

import FoSzal.KezeloFelulet;
import MunkaKezeles.UjBeszallito;
import TermekKezeles.TermekLista;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.KeyEvent;
import java.beans.PropertyVetoException;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class EszkozLista extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(EszkozLista.class.getName());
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
    List TermekLista;
    DefaultMutableTreeNode termekek;
    DefaultTreeModel defaultTreeModel;
    String BeszIdFeltet;
    String KatIdFeltet = "id!='0'";
    String TermekIdFeltet = "id!='0'";
    int frissit = 0;
    Border EredetiBorder = null;

    private static class EszkozFaElem {
        static final int ROOT = 0;
        static final int KATEGORIA = 1;
        static final int ESZKOZ = 2;

        final int tipus;
        final String id;
        final String nev;
        final String kategoriaNev;

        EszkozFaElem(int tipus, String id, String nev, String kategoriaNev) {
            this.tipus = tipus;
            this.id = id;
            this.nev = nev;
            this.kategoriaNev = kategoriaNev;
        }

        @Override
        public String toString() {
            return nev;
        }
    }
    
    
    public EszkozLista(KezeloFelulet foAblak) {
        FoAblak = foAblak;
        TermekLista = new ArrayList();  
        initComponents();
        //add(Panel);
        
        repaint();
        revalidate();
        EszkozFaBetolt();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/clipboard_text.png")));
        this.setLocation(100, 30);
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        
        KatFa.addTreeSelectionListener(new TreeSelectionListener() {

            public void valueChanged(TreeSelectionEvent e) {
                logger.info("\r\n Lefut "+frissit+"\r\n");
                if(frissit == 1) {
                    frissit = 0;
                }
                else if(KatFa.getSelectionPaths() != null) {
                    EszkozFaElem elem = kivalasztottFaElem();
                    if (elem == null || elem.tipus == EszkozFaElem.ROOT) {
                        KatIdFeltet = "id!='0'";
                        TermekIdFeltet = "id!='0'";
                        logger.info("\r\n Lefut egy\r\n");
                    }
                    else if(elem.tipus == EszkozFaElem.KATEGORIA) {
                        String ut = elem.kategoriaNev == null || elem.kategoriaNev.isBlank() ? elem.nev : elem.kategoriaNev;
                        String esc = sqlEscape(ut);
                        KatIdFeltet = "(kategoria='"+esc+"' OR kategoria LIKE '"+esc+" / %')";
                        TermekIdFeltet = "id!='0'";
                        logger.info("\r\n Lefut k\r\n");
                    }
                    else if(elem.tipus == EszkozFaElem.ESZKOZ) {
                        logger.info("Katid: " + elem.kategoriaNev);
                        logger.info("\r\n Lefut h\r\n");
                        KatIdFeltet = "kategoria='"+sqlEscape(elem.kategoriaNev)+"'";

                        TermekIdFeltet = "nev='"+sqlEscape(elem.nev)+"'";
                    }
                }
            }
        });
        //EgysegHozzaRendel();
        Beill();
        leirasPanel.setVisible(false);
    }
    
    public void AblakFrissit(int Tipus) {
        frissit = 1;
        EszkozFaBetolt();
        EszkozFaElem elem = kivalasztottFaElem();
        if (elem == null || elem.tipus != EszkozFaElem.ESZKOZ) {
            leirasPanel.setVisible(false);
        }
    }

    public void AblakFrissit() {
        AblakFrissit(1);
    }

    private void EszkozFaBetolt() {
        List<String> kibontottUtvonalak = mentettKibontottUtvonalak();
        String kivalasztottId = null;
        String kivalasztottNev = null;
        String kivalasztottKat = null;
        int kivalasztottTipus = -1;
        EszkozFaElem kivalasztott = kivalasztottFaElem();
        if (kivalasztott != null) {
            kivalasztottId = kivalasztott.id;
            kivalasztottNev = kivalasztott.nev;
            kivalasztottKat = kivalasztott.kategoriaNev;
            kivalasztottTipus = kivalasztott.tipus;
        }

        DefaultMutableTreeNode root = new DefaultMutableTreeNode(new EszkozFaElem(EszkozFaElem.ROOT, "0", "Eszközök", ""));
        java.util.Map<String, DefaultMutableTreeNode> mappak = new java.util.LinkedHashMap<>();
        List<Map<String, Object>> kategoriak = FoAblak.mysql.lekerAdatok(
                "eszkozkategoriak",
                Arrays.asList("id", "nev"),
                "ORDER BY pozicio ASC, nev ASC"
        );
        for (Map<String, Object> katRow : kategoriak) {
            String katId = String.valueOf(katRow.get("id"));
            String katNev = String.valueOf(katRow.get("nev"));
            DefaultMutableTreeNode katNode = mappa(root, mappak, katNev, katId);
            List<Map<String, Object>> eszkozok = FoAblak.mysql.lekerAdatok(
                    "eszkozok",
                    Arrays.asList("id", "nev"),
                    "WHERE kategoria='" + sqlEscape(katNev) + "' ORDER BY nev ASC"
            );
            for (Map<String, Object> eszkozRow : eszkozok) {
                String eszkozId = String.valueOf(eszkozRow.get("id"));
                String eszkozNev = String.valueOf(eszkozRow.get("nev"));
                katNode.add(new DefaultMutableTreeNode(new EszkozFaElem(EszkozFaElem.ESZKOZ, eszkozId, eszkozNev, katNev)));
            }
        }
        defaultTreeModel = new DefaultTreeModel(root);
        KatFa.setModel(defaultTreeModel);

        kibontottUtvonalakVissza(root, kibontottUtvonalak);
        kijelolesVissza(root, kivalasztottId, kivalasztottNev, kivalasztottKat, kivalasztottTipus);
    }

    /** Kibontott kategória-útvonalak (EszkozFaElem.kategoriaNev) mentése frissítés előtt. */
    private List<String> mentettKibontottUtvonalak() {
        Set<String> utvonalak = new LinkedHashSet<>();
        // Első betöltéskor a JTree még null modellel jön létre (initComponents).
        if (KatFa == null
                || KatFa.getModel() == null
                || KatFa.getModel().getRoot() == null
                || !(KatFa.getModel().getRoot() instanceof DefaultMutableTreeNode root)) {
            return new ArrayList<>();
        }
        Enumeration<TreePath> kibontottak = KatFa.getExpandedDescendants(new TreePath(root.getPath()));
        if (kibontottak == null) {
            return new ArrayList<>();
        }
        while (kibontottak.hasMoreElements()) {
            TreePath path = kibontottak.nextElement();
            Object last = path.getLastPathComponent();
            if (!(last instanceof DefaultMutableTreeNode node)
                    || !(node.getUserObject() instanceof EszkozFaElem elem)) {
                continue;
            }
            if (elem.tipus == EszkozFaElem.KATEGORIA
                    && elem.kategoriaNev != null
                    && !elem.kategoriaNev.isBlank()) {
                utvonalak.add(elem.kategoriaNev);
            }
        }
        return new ArrayList<>(utvonalak);
    }

    private void kibontottUtvonalakVissza(DefaultMutableTreeNode root, List<String> utvonalak) {
        KatFa.expandPath(new TreePath(root.getPath()));
        if (utvonalak == null) {
            return;
        }
        for (String ut : utvonalak) {
            DefaultMutableTreeNode node = keresKategoriaUtvonal(root, ut);
            if (node != null) {
                KatFa.expandPath(new TreePath(node.getPath()));
            } else {
                // Átnevezett / részben törölt útvonal: a még létező szülő prefixeket nyitjuk.
                kibontPrefixek(root, ut);
            }
        }
    }

    private void kibontPrefixek(DefaultMutableTreeNode root, String utvonal) {
        if (utvonal == null || utvonal.isBlank()) {
            return;
        }
        String[] reszek = utvonal.split(" / ");
        StringBuilder ut = new StringBuilder();
        for (String resz : reszek) {
            String cim = resz == null ? "" : resz.trim();
            if (cim.isEmpty()) {
                continue;
            }
            if (ut.length() > 0) {
                ut.append(" / ");
            }
            ut.append(cim);
            DefaultMutableTreeNode node = keresKategoriaUtvonal(root, ut.toString());
            if (node != null) {
                KatFa.expandPath(new TreePath(node.getPath()));
            }
        }
    }

    private void kijelolesVissza(DefaultMutableTreeNode root, String id, String nev,
            String kategoriaNev, int tipus) {
        if (tipus < 0) {
            return;
        }
        DefaultMutableTreeNode talalat = null;
        if (tipus == EszkozFaElem.ROOT) {
            talalat = root;
        } else if (tipus == EszkozFaElem.KATEGORIA) {
            String ut = (kategoriaNev != null && !kategoriaNev.isBlank()) ? kategoriaNev : nev;
            talalat = keresKategoriaUtvonal(root, ut);
            if (talalat == null && id != null && !"0".equals(id)) {
                talalat = keresKategoriaId(root, id);
            }
        } else if (tipus == EszkozFaElem.ESZKOZ) {
            talalat = keresEszkoz(root, id, nev, kategoriaNev);
            if (talalat == null) {
                // Törölt / áthelyezett elem: a szülő kategória maradjon nyitva.
                DefaultMutableTreeNode szulo = keresKategoriaUtvonal(root, kategoriaNev);
                if (szulo != null) {
                    KatFa.expandPath(new TreePath(szulo.getPath()));
                }
                return;
            }
        }
        if (talalat == null) {
            return;
        }
        TreePath path = new TreePath(talalat.getPath());
        TreePath parent = path.getParentPath();
        if (parent != null) {
            KatFa.expandPath(parent);
        }
        KatFa.setSelectionPath(path);
        KatFa.scrollPathToVisible(path);
    }

    private DefaultMutableTreeNode keresKategoriaUtvonal(DefaultMutableTreeNode node, String utvonal) {
        if (utvonal == null || utvonal.isBlank() || node == null) {
            return null;
        }
        if (node.getUserObject() instanceof EszkozFaElem elem
                && elem.tipus == EszkozFaElem.KATEGORIA
                && utvonal.equals(elem.kategoriaNev)) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode talalat =
                    keresKategoriaUtvonal((DefaultMutableTreeNode) node.getChildAt(i), utvonal);
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    private DefaultMutableTreeNode keresKategoriaId(DefaultMutableTreeNode node, String id) {
        if (id == null || node == null) {
            return null;
        }
        if (node.getUserObject() instanceof EszkozFaElem elem
                && elem.tipus == EszkozFaElem.KATEGORIA
                && id.equals(elem.id)) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode talalat =
                    keresKategoriaId((DefaultMutableTreeNode) node.getChildAt(i), id);
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    private DefaultMutableTreeNode keresEszkoz(DefaultMutableTreeNode node, String id,
            String nev, String kategoriaNev) {
        if (node == null) {
            return null;
        }
        if (node.getUserObject() instanceof EszkozFaElem elem && elem.tipus == EszkozFaElem.ESZKOZ) {
            if (id != null && !id.isBlank() && id.equals(elem.id)) {
                return node;
            }
            if (nev != null && nev.equals(elem.nev)
                    && (kategoriaNev == null || kategoriaNev.equals(elem.kategoriaNev))) {
                return node;
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode talalat =
                    keresEszkoz((DefaultMutableTreeNode) node.getChildAt(i), id, nev, kategoriaNev);
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    /** A „ / ” útvonal mappa, a levél a teljes kategórianév. */
    private DefaultMutableTreeNode mappa(DefaultMutableTreeNode gyoker,
            java.util.Map<String, DefaultMutableTreeNode> mappak, String utvonal, String katId) {
        String[] reszek = (utvonal == null || utvonal.isBlank() ? "Egyéb" : utvonal).split(" / ");
        StringBuilder ut = new StringBuilder();
        DefaultMutableTreeNode szulo = gyoker;
        for (int i = 0; i < reszek.length; i++) {
            String cim = reszek[i] == null ? "" : reszek[i].trim();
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
                boolean level = i == reszek.length - 1;
                node = new DefaultMutableTreeNode(new EszkozFaElem(
                        EszkozFaElem.KATEGORIA, level ? katId : "0", cim, kulcs));
                szulo.add(node);
                mappak.put(kulcs, node);
            }
            szulo = node;
        }
        return szulo;
    }

    private EszkozFaElem kivalasztottFaElem() {
        if (KatFa == null
                || KatFa.getModel() == null
                || KatFa.getModel().getRoot() == null) {
            return null;
        }
        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) KatFa.getLastSelectedPathComponent();
        if (selectedNode == null || !(selectedNode.getUserObject() instanceof EszkozFaElem)) {
            return null;
        }
        return (EszkozFaElem) selectedNode.getUserObject();
    }

    private String sqlEscape(String ertek) {
        return ertek == null ? "" : ertek.replace("'", "''");
    }
   
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        UjKatBtn = new javax.swing.JButton();
        SzerkKatBtn = new javax.swing.JButton();
        UjTermekBtn = new javax.swing.JButton();
        UjSzallBtn = new javax.swing.JButton();
        leirasPanel = new javax.swing.JPanel();
        Text3 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jSeparator3 = new javax.swing.JSeparator();
        jLabel5 = new javax.swing.JLabel();
        nev = new javax.swing.JLabel();
        kategoria = new javax.swing.JLabel();
        tipus = new javax.swing.JLabel();
        ikon = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        AnyagokTabla = new javax.swing.JTable();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Eszközök listája");
        setMinimumSize(new java.awt.Dimension(600, 368));
        setName("EszkozLista"); // NOI18N

        KatFa.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KatFaMouseClicked(evt);
            }
        });
        KatFa.addTreeSelectionListener(new javax.swing.event.TreeSelectionListener() {
            public void valueChanged(javax.swing.event.TreeSelectionEvent evt) {
                KatFaValueChanged(evt);
            }
        });
        jScrollPane2.setViewportView(KatFa);

        UjKatBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjKatBtn.setText("Új kategória");
        UjKatBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjKatBtnActionPerformed(evt);
            }
        });

        SzerkKatBtn.setText("Kategória szerkesztése");
        SzerkKatBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzerkKatBtnActionPerformed(evt);
            }
        });

        UjTermekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjTermekBtn.setText("Új eszköz");
        UjTermekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjTermekBtnActionPerformed(evt);
            }
        });

        UjSzallBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjSzallBtn.setText("Új beszállító");
        UjSzallBtn.setActionCommand("+ Új beszállító");
        UjSzallBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjSzallBtnActionPerformed(evt);
            }
        });

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png"))); // NOI18N
        Text3.setText("Leírás");

        jLabel1.setText("Eszköz neve:");

        jLabel2.setText("Eszköz kategória:");

        jLabel3.setText("Típus:");

        jLabel4.setText("Ikon:");

        jButton1.setText("Szerkesztés");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        jButton2.setText("Törlés");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png"))); // NOI18N
        jLabel5.setText("Hozzárendelt anyagok");

        nev.setText("jLabel6");

        kategoria.setText("jLabel7");

        tipus.setText("jLabel8");

        ikon.setText("Ikon");

        AnyagokTabla.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Anyag megnevezés", "Egység", "Szükséges mennyiség"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(AnyagokTabla);

        javax.swing.GroupLayout leirasPanelLayout = new javax.swing.GroupLayout(leirasPanel);
        leirasPanel.setLayout(leirasPanelLayout);
        leirasPanelLayout.setHorizontalGroup(
            leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(leirasPanelLayout.createSequentialGroup()
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator2))
            .addGroup(leirasPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(ikon)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(leirasPanelLayout.createSequentialGroup()
                                .addComponent(jLabel1)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(nev))
                            .addGroup(leirasPanelLayout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(kategoria))
                            .addGroup(leirasPanelLayout.createSequentialGroup()
                                .addComponent(jLabel3)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(tipus)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jButton1)
                            .addComponent(jButton2, javax.swing.GroupLayout.Alignment.TRAILING)))
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addComponent(jLabel5)
                        .addGap(190, 190, 190)
                        .addComponent(jSeparator3))
                    .addComponent(jScrollPane1))
                .addContainerGap())
        );
        leirasPanelLayout.setVerticalGroup(
            leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(leirasPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text3)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel1)
                            .addComponent(nev))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel2)
                            .addComponent(kategoria))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel3)
                            .addComponent(tipus)))
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addComponent(jButton1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButton2)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(ikon))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel5)
                    .addComponent(jSeparator3, javax.swing.GroupLayout.PREFERRED_SIZE, 11, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 229, Short.MAX_VALUE)
                .addContainerGap())
        );

        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png"))); // NOI18N
        KivalasBtn.setName("Kiválás"); // NOI18N
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        KivalasBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KivalasBtnMouseClicked(evt);
            }
        });

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        Text2.setText("Eszközök");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(leirasPanel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addComponent(UjTermekBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(UjKatBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(SzerkKatBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(UjSzallBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 42, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn)))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(UjTermekBtn)
                        .addComponent(UjKatBtn)
                        .addComponent(SzerkKatBtn)
                        .addComponent(UjSzallBtn))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 159, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(leirasPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjKatBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjKatBtnActionPerformed
        UjEszkozKategoria ujEszkozKategoria = new UjEszkozKategoria(FoAblak);
        ujEszkozKategoria.show();
    }//GEN-LAST:event_UjKatBtnActionPerformed

    private void SzerkKatBtnActionPerformed(java.awt.event.ActionEvent evt) {
        kategoriaSzerkesztes();
    }

    private void UjTermekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjTermekBtnActionPerformed
        UjEszkoz ujEszkoz = new UjEszkoz(FoAblak);
        ujEszkoz.show();
    }//GEN-LAST:event_UjTermekBtnActionPerformed

    private void UjSzallBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjSzallBtnActionPerformed
        UjBeszallito UjBeszallito = new UjBeszallito(FoAblak);
        UjBeszallito.show();
    }//GEN-LAST:event_UjSzallBtnActionPerformed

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

    private void BezarBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_BezarBtnMouseClicked
        FoAblak.ValtoAblak.remove(FoAblak.ValtoAblak.getSelectedIndex());
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
            FoAblak.repaint();
        }
    }//GEN-LAST:event_BezarBtnMouseClicked

    private void KatFaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KatFaMouseClicked
        if (evt.getClickCount() == 2) {
            EszkozFaElem elem = kivalasztottFaElem();
            if (elem != null && elem.tipus == EszkozFaElem.KATEGORIA) {
                kategoriaSzerkesztes();
            }
        }
    }//GEN-LAST:event_KatFaMouseClicked

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {
        EszkozFaElem elem = kivalasztottFaElem();
        if (elem == null) {
            return;
        }
        if (elem.tipus == EszkozFaElem.KATEGORIA) {
            kategoriaSzerkesztes();
            return;
        }
        if (elem.tipus != EszkozFaElem.ESZKOZ) {
            return;
        }
        UjEszkoz ujEszkoz = new UjEszkoz(FoAblak, elem.id);
        ujEszkoz.show();
    }

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {
        EszkozFaElem elem = kivalasztottFaElem();
        if (elem == null || elem.tipus != EszkozFaElem.ESZKOZ) {
            return;
        }
        int valasz = JOptionPane.showConfirmDialog(
                this,
                "Biztosan törlöd ezt az eszközt?\n" + elem.nev,
                "Eszköz törlés",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (valasz != JOptionPane.YES_OPTION) {
            return;
        }
        FoAblak.mysql.AdatTorol("eszkoz_termekek", "WHERE eszkoz_id='" + elem.id + "'");
        FoAblak.mysql.AdatTorol("eszkozok", "WHERE id='" + elem.id + "'");
        leirasPanel.setVisible(false);
        AblakFrissit(1);
        FoAblak.frissitOsszesEszkozLista(1);
        EszkozTar.invalidateKatalogus();
        FoAblak.AblakFrissit("EszkozTar");
    }

    private void KatFaValueChanged(javax.swing.event.TreeSelectionEvent evt) {//GEN-FIRST:event_KatFaValueChanged
        DefaultTableModel model = (DefaultTableModel) AnyagokTabla.getModel();
        model.setRowCount(0);  // Minden sort töröl
        EszkozFaElem elem = kivalasztottFaElem();
        if (elem != null) {
            if(elem.tipus == EszkozFaElem.ESZKOZ) {
                leirasPanel.setVisible(true);
                nev.setText(elem.nev);
                kategoria.setText(FoAblak.mysql.Leker("eszkozok", "kategoria", "WHERE id='"+elem.id+"'"));
                tipus.setText(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE id='"+elem.id+"'"));
                String eszkoz_id = elem.id;
                ikon.setText(FoAblak.mysql.Leker("eszkozok", "ikon", "WHERE id='"+elem.id+"'"));
                FoAblak.mysql.ensureEszkozTermekEgyseg();
                List<String> oszlopok = Arrays.asList("termek_id", "mennyiseg", "egyseg");
                String feltetel = "WHERE eszkoz_id='" + eszkoz_id + "'";
                List<Map<String, Object>> eszkozTermekekData = FoAblak.mysql.lekerAdatok("eszkoz_termekek", oszlopok, feltetel);

                for (Map<String, Object> row : eszkozTermekekData) {
                    String termek_id = String.valueOf(row.get("termek_id"));
                    String mennyiseg = String.valueOf(row.get("mennyiseg"));

                    // Lekérjük a termék nevét és egységét a termekek táblából
                    String termekNev = FoAblak.mysql.Leker("termekek", "nev", "WHERE id='" + termek_id + "'");
                    Object mentettEgyseg = row.get("egyseg");
                    String egyseg = mentettEgyseg == null ? "" : String.valueOf(mentettEgyseg).trim();
                    if ("null".equals(egyseg)) {
                        egyseg = "";
                    }
                    if (egyseg.isEmpty()) {
                        egyseg = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE id='" + termek_id + "'");
                    }

                    model.addRow(new Object[]{termekNev, egyseg, mennyiseg});
                }

            }
            else {
                leirasPanel.setVisible(false);
            }
        }
    }//GEN-LAST:event_KatFaValueChanged

    private void kategoriaSzerkesztes() {
        EszkozFaElem elem = kivalasztottFaElem();
        if (elem == null || elem.tipus != EszkozFaElem.KATEGORIA) {
            FoAblak.InfoPanel("Sikertelen - Jelölj ki egy kategóriát!");
            return;
        }
        String ujNev = JOptionPane.showInputDialog(this, "Új kategórianév:", elem.nev);
        if (ujNev == null) {
            return;
        }
        ujNev = ujNev.trim();
        if (ujNev.isEmpty()) {
            FoAblak.InfoPanel("Sikertelen - Nem adtál meg elnevezést!");
            return;
        }
        if (ujNev.length() > 255) {
            FoAblak.InfoPanel("Sikertelen - Túl hosszú az elnevezés, max 255 karakter!");
            return;
        }
        if (ujNev.equals(elem.nev)) {
            return;
        }
        if (FoAblak.mysql.LekerSzam("eszkozkategoriak", "WHERE nev='" + sqlEscape(ujNev) + "' AND id!='" + elem.id + "'") > 0) {
            FoAblak.InfoPanel("Sikertelen - Már létezik ilyen nevű kategória!");
            return;
        }

        if (!FoAblak.mysql.EszkozKategoriaAtnevez(elem.id, elem.nev, ujNev)) {
            FoAblak.InfoPanel("Sikertelen - A kategória módosítása nem sikerült!");
            return;
        }
        FoAblak.InfoPanel("Siker - Kategória módosítva!");
        leirasPanel.setVisible(false);
        FoAblak.AblakFrissit("UjEszkoz", 1);
        FoAblak.AblakFrissit("EszkozLista", 1);
        FoAblak.AblakFrissit("EszkozTar");
    }

    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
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
        //Termekek.setBorder(eredeti);
        //Termekek.add(titlePane);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        FoAblak.repaint();
    }
       
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTable AnyagokTabla;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JTree KatFa;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    public javax.swing.JButton UjKatBtn;
    public javax.swing.JButton UjSzallBtn;
    public javax.swing.JButton UjTermekBtn;
    private javax.swing.JLabel ikon;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSeparator jSeparator3;
    private javax.swing.JLabel kategoria;
    private javax.swing.JPanel leirasPanel;
    private javax.swing.JLabel nev;
    private javax.swing.JButton SzerkKatBtn;
    private javax.swing.JLabel tipus;
    // End of variables declaration//GEN-END:variables
}