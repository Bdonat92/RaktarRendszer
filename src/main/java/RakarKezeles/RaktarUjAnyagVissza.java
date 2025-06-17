package RakarKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import MunkaKezeles.UjBeszallito;
import TermekKezeles.UjTermek;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.MouseAdapter;
import java.beans.PropertyVetoException;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Vector;
import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.flexdock.docking.DockingManager;

public class RaktarUjAnyagVissza extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RaktarUjAnyagVissza.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    KezeloFelulet FoAblak = null;
    int TablaValt = 0;
    Calendar DatumF = Calendar.getInstance();
    SimpleDateFormat Atalakit = new SimpleDateFormat("yyyy.MM.dd");
    int frissit = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    DefaultTreeModel defaultTreeModel;
    private Timer longPressTimer;
    private boolean longPressTriggered = false;
    private Map<Integer, String[]> rowComboItems = new HashMap<>();
    ArchivKivalaszto Aablak = null;
    String archivNev = "";
    public MunkaKivalasztas MunkaAblak = null;
    String munka = "";
    String munkanev = "";
    private Set<Integer> coloredRows = new HashSet<>();
    int szerkesztes = 0;

 
    public RaktarUjAnyagVissza(KezeloFelulet ablak, boolean szerkesztes)  {     
        FoAblak = ablak;
        // A JFrame glass pane-jének lekérése és aktiválása
        JComponent glassPane = (JComponent) this.getGlassPane();
        glassPane.setVisible(true);

        // Győződj meg róla, hogy a glass pane eseményeket is elfog!
        glassPane.addMouseListener(new MouseAdapter() {});
        glassPane.addKeyListener(new KeyAdapter() {});
        if(!szerkesztes) {
            MunkaAblak = new MunkaKivalasztas(ablak, this);
            DockingManager.registerDockable(MunkaAblak);
        }
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_join_vertical.png")));
        Datum.hide();
        Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
        MaiDatumTxt.setText("- " + Atalakit.format(DatumF.getTime()));

        Beill();
        Funkciok.TermekListaLeker(FoAblak, TermekLista, "0", 0, null);
        KatFa.addTreeSelectionListener(new TreeSelectionListener() {

            public void valueChanged(TreeSelectionEvent e) {
                if(frissit == 1) {
                    frissit = 0;
                }
                else if(KatFa.getSelectionPaths() != null) {
                    TreePath selectedPath = e.getPath();
                    DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) selectedPath.getLastPathComponent();
                    logger.info(selectedNode + "\r\n");

                    // 🔥 2. Csak a kiválasztott csomópontot nyissuk ki
                    if (!selectedNode.isLeaf()) {
                        KatFa.expandPath(selectedPath);
                    }
                    String KatIdFeltet = "";
                    // 🔥 2. Csak a kiválasztott csomópontot nyissuk ki
                    if (!selectedNode.isLeaf()) {
                        KatFa.expandPath(selectedPath);
                    }
                    Funkciok.Category kategoria = (Funkciok.Category) selectedNode.getUserObject();
                    String KatId = kategoria.getId() + "";
                    KatIdFeltet = KatId;
                    Funkciok.TermekListaLeker(FoAblak, TermekLista, KatIdFeltet, 0, null);
                }
            }
        });
        // Tegyük fel, hogy rowComboItems egy Map<Integer, String[]> típusú változó, 
        // ami a sor indexéhez tartozó legördülő lista elemeit tartalmazza.

        JComboBox<String> editorCombo = new JComboBox<>();
        DefaultCellEditor cellEditor = new DefaultCellEditor(editorCombo) {
            private Object eredetiErtek;

            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
                // Eltároljuk az eredeti értéket
                eredetiErtek = value;
                // Frissítjük az editorCombo tartalmát az aktuális sorhoz
                String[] items = rowComboItems.get(row);
                editorCombo.removeAllItems();
                if (items != null) {
                    for (String item : items) {
                        editorCombo.addItem(item);
                    }
                }
                // Beállítjuk a jelenlegi értéket
                editorCombo.setSelectedItem(value);
                return editorCombo;
            }

            @Override
            public boolean stopCellEditing() {
                Object ujErtek = getCellEditorValue();
                // Ha az új érték megegyezik az eredetivel, visszavonjuk a szerkesztést
                if ((eredetiErtek == null && ujErtek == null) ||
                    (eredetiErtek != null && eredetiErtek.equals(ujErtek))) {
                    cancelCellEditing();
                    return false;
                }
                return super.stopCellEditing();
            }
        };

        UjTermekek.getColumnModel().getColumn(1).setCellEditor(cellEditor);
        UjTermekek.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer());
        for (int i = 0; i < UjTermekek.getColumnCount(); i++) {
            TableColumn col = UjTermekek.getColumnModel().getColumn(i);
            TableCellRenderer originalRenderer = col.getCellRenderer();
            if (originalRenderer == null) {
                originalRenderer = UjTermekek.getDefaultRenderer(UjTermekek.getColumnClass(i));
            }
            col.setCellRenderer(new Funkciok.EgyediTablaSor(coloredRows, originalRenderer));
        }

    }
    
    // Feltételezve, hogy rowComboItems egy Map<Integer, String[]> típusú változó
        private void updateRowComboItems(int deletedRow) {
            updateColoredRows(deletedRow);
            Map<Integer, String[]> newRowComboItems = new HashMap<>();
            for (Map.Entry<Integer, String[]> entry : rowComboItems.entrySet()) {
                int key = entry.getKey();
                if (key < deletedRow) {
                    newRowComboItems.put(key, entry.getValue());
                } else if (key > deletedRow) {
                    newRowComboItems.put(key - 1, entry.getValue());
                }
            }
            rowComboItems = newRowComboItems;
        }

    
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 2) {
            frissit = 1;
            Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        Datum_mai = new javax.swing.JCheckBox();
        MaiDatumTxt = new javax.swing.JLabel();
        ujSzallitoBtn = new javax.swing.JButton();
        ujTermekBtn = new javax.swing.JButton();
        Datum = new javax.swing.JTextField();
        MentesBtn = new javax.swing.JButton();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        SzamoloGepBtn = new javax.swing.JLabel();
        jSplitPane1 = new javax.swing.JSplitPane();
        balPanel = new javax.swing.JPanel();
        jScrollPane3 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        Text4 = new javax.swing.JLabel();
        jobbPanel = new javax.swing.JPanel();
        jSplitPane2 = new javax.swing.JSplitPane();
        jPanel1 = new javax.swing.JPanel();
        Text5 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        TermekLista = new javax.swing.JTable();
        jPanel2 = new javax.swing.JPanel();
        Text3 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        UjTermekek = new javax.swing.JTable();
        MentesBtn1 = new javax.swing.JButton();
        MunkaMegnevezes = new javax.swing.JLabel();

        setTitle("Raktár - Új anyag visszaírás");
        setName("RaktarUjAnyagVissza"); // NOI18N

        jLabel1.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        jLabel1.setForeground(new java.awt.Color(51, 51, 51));
        jLabel1.setText("Dátum:");

        Datum_mai.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Datum_mai.setSelected(true);
        Datum_mai.setText("Mai dátum");
        Datum_mai.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                Datum_maiActionPerformed(evt);
            }
        });

        MaiDatumTxt.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        MaiDatumTxt.setForeground(new java.awt.Color(153, 153, 153));
        MaiDatumTxt.setText("- 2013.01.06");

        ujSzallitoBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        ujSzallitoBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        ujSzallitoBtn.setText("Új beszállitó");
        ujSzallitoBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujSzallitoBtnActionPerformed(evt);
            }
        });

        ujTermekBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        ujTermekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        ujTermekBtn.setText("Új termék");
        ujTermekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujTermekBtnActionPerformed(evt);
            }
        });

        Datum.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));

        MentesBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        MentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
            }
        });

        KivalasBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png"))); // NOI18N
        KivalasBtn.setName("Kiválás"); // NOI18N
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        KivalasBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KivalasBtnMouseClicked(evt);
            }
        });

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        Text2.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png"))); // NOI18N
        Text2.setText("Beállítások");

        SzamoloGepBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        SzamoloGepBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Mobile-phone.png"))); // NOI18N
        SzamoloGepBtn.setName("Kiválás"); // NOI18N
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        SzamoloGepBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                SzamoloGepBtnMouseClicked(evt);
            }
        });

        jSplitPane1.setDividerLocation(250);

        jScrollPane3.setBorder(null);

        KatFa.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        KatFa.setRowHeight(UIManager.getInt("Table.rowHeight"));
        jScrollPane3.setViewportView(KatFa);

        Text4.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Text4.setForeground(new java.awt.Color(51, 51, 51));
        Text4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/find.png"))); // NOI18N
        Text4.setText("Termék keresés");

        javax.swing.GroupLayout balPanelLayout = new javax.swing.GroupLayout(balPanel);
        balPanel.setLayout(balPanelLayout);
        balPanelLayout.setHorizontalGroup(
            balPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane3)
            .addGroup(balPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text4)
                .addContainerGap(144, Short.MAX_VALUE))
        );
        balPanelLayout.setVerticalGroup(
            balPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, balPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 543, Short.MAX_VALUE))
        );

        jSplitPane1.setLeftComponent(balPanel);

        jSplitPane2.setDividerLocation(300);
        jSplitPane2.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);

        Text5.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Text5.setForeground(new java.awt.Color(51, 51, 51));
        Text5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        Text5.setText("Termékek");

        jScrollPane2.setBorder(null);

        TermekLista.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        TermekLista.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Megnevezés"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        TermekLista.setRowHeight(35);
        TermekLista.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent evt) {
                TermekListaMousePressed(evt);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                TermekListaMouseReleased(evt);
            }
        });
        jScrollPane2.setViewportView(TermekLista);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text5)
                .addGap(0, 0, Short.MAX_VALUE))
            .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 904, Short.MAX_VALUE)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 266, Short.MAX_VALUE)
                .addContainerGap())
        );

        jSplitPane2.setTopComponent(jPanel1);

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Delivery.png"))); // NOI18N
        Text3.setText("Visszahozott anyagok:");

        jScrollPane1.setBorder(null);

        UjTermekek.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Megnevezés", "Egység", "Mennyiség", "Kivitt menny.", " "
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class,java.lang.Object.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, true, true, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        UjTermekek.setRowHeight(UIManager.getInt("Table.rowHeight"));
        UjTermekek.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                UjTermekekMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(UjTermekek);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text3)
                .addGap(0, 0, Short.MAX_VALUE))
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 904, Short.MAX_VALUE)
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 232, Short.MAX_VALUE)
                .addContainerGap())
        );

        jSplitPane2.setRightComponent(jPanel2);

        javax.swing.GroupLayout jobbPanelLayout = new javax.swing.GroupLayout(jobbPanel);
        jobbPanel.setLayout(jobbPanelLayout);
        jobbPanelLayout.setHorizontalGroup(
            jobbPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSplitPane2)
        );
        jobbPanelLayout.setVerticalGroup(
            jobbPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSplitPane2, javax.swing.GroupLayout.Alignment.TRAILING)
        );

        jSplitPane1.setRightComponent(jobbPanel);

        MentesBtn1.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        MentesBtn1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        MentesBtn1.setText("Archíválás");
        MentesBtn1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtn1ActionPerformed(evt);
            }
        });

        MunkaMegnevezes.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        MunkaMegnevezes.setText("Anyag vissza: ");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jSplitPane1)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(MentesBtn1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MentesBtn))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(ujSzallitoBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(ujTermekBtn)
                        .addGap(141, 141, 141)
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(Datum_mai)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MaiDatumTxt)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Datum, javax.swing.GroupLayout.PREFERRED_SIZE, 106, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MunkaMegnevezes, javax.swing.GroupLayout.PREFERRED_SIZE, 326, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(SzamoloGepBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(ujSzallitoBtn)
                        .addComponent(ujTermekBtn))
                    .addComponent(SzamoloGepBtn)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(Text2)
                        .addComponent(jLabel1)
                        .addComponent(Datum_mai)
                        .addComponent(MaiDatumTxt)
                        .addComponent(Datum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(MunkaMegnevezes)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSplitPane1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(MentesBtn)
                    .addComponent(MentesBtn1))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void Datum_maiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_Datum_maiActionPerformed
        if(!Datum_mai.isSelected()) {
            Datum.show();
            Naptar naptar = new Naptar(FoAblak,Datum);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            Datum.setText("");
            MaiDatumTxt.setVisible(false);
        }
        else {
            MaiDatumTxt.setVisible(true);
            Datum.hide();
            this.repaint();
        }
    }//GEN-LAST:event_Datum_maiActionPerformed

    private void ujSzallitoBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujSzallitoBtnActionPerformed
        UjBeszallito Ujszallito = new UjBeszallito(FoAblak);
        Ujszallito.show();
    }//GEN-LAST:event_ujSzallitoBtnActionPerformed

    private void ujTermekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujTermekBtnActionPerformed
        UjTermek UjTermekHozzaad = new UjTermek(FoAblak);
        UjTermekHozzaad.show();
    }//GEN-LAST:event_ujTermekBtnActionPerformed

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        Connection conn = null;
        if(szerkesztes != 0) {
            List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                    "raktar_tortenet",
                    Arrays.asList("termekNev", "beszallito", "egyseg", "mennyiseg", "elotteLeltar"),
                    "WHERE Tid = '"+szerkesztes+"' AND tipus='3'"
            );
            
            
            // Feldolgozzuk a rekordokat
            int i = 0;
            for (Map<String, Object> rekord : archivRekordok) {
                try {
                    // 1. Kapcsolat és tranzakció indítása
                    conn = FoAblak.mysql.getConnection();
                    conn.setAutoCommit(false);
                    String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='" + rekord.get("beszallito") + "'");
                    if(besz_id == null || besz_id.equals("")) {
                        besz_id = "1";
                    }
                    if(FoAblak.mysql.LekerSzam("leltar", "WHERE termek_nev = '"+rekord.get("termekNev").toString()+"' AND beszallito = '"+besz_id+"'") < 1) {
                        besz_id = FoAblak.mysql.Leker("leltar", "beszallito", "WHERE termek_nev = '"+rekord.get("termekNev").toString()+"'");
                    }
                    double elotteLeltarValue = 0.0;
                    boolean leltarRecordExists = false;
                    System.out.print("SELECT mennyiseg FROM leltar WHERE termek_nev = "+rekord.get("termekNev").toString()+" AND beszallito = "+besz_id);
                    String checkLeltarSql = "SELECT mennyiseg FROM leltar WHERE termek_nev = ? AND beszallito = ?";
                    try (PreparedStatement psCheck = conn.prepareStatement(checkLeltarSql)) {
                        psCheck.setString(1, rekord.get("termekNev").toString());
                        psCheck.setString(2, besz_id);
                        try (ResultSet rsCheck = psCheck.executeQuery()) {
                            if (rsCheck.next()) {
                                leltarRecordExists = true;
                                elotteLeltarValue = rsCheck.getDouble("mennyiseg");
                            }
                        }
                    }
                    //String termekNev = model.getValueAt(i, 0).toString();
                    // Lekérjük a kiválasztott egységet a sorból
                    String selectedUnit = rekord.get("egyseg").toString();
                    // Lekérjük az alapértelmezett egységet a termékhez a mysql-ből
                    String defaultUnit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + rekord.get("termekNev").toString() + "'");
                    double mennyisegDisplayed = Funkciok.SzovegDoublera(rekord.get("mennyiseg").toString().replaceAll(",", "."));
                    double quantityForInventory = mennyisegDisplayed;
                    if (!selectedUnit.equals(defaultUnit)) {
                        try {
                            double conversionFactor = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + rekord.get("termekNev").toString() + "'"));
                            // az átváltó érték segítségével (pl. ha 1000g = 1kg, akkor 1000/1000 = 1 kg)
                            quantityForInventory = mennyisegDisplayed / conversionFactor;
                        } catch (Exception ex) {
                            // fallback: marad az eredeti érték
                            quantityForInventory = mennyisegDisplayed;
                        }
                    }
                    double ujKeszlet = elotteLeltarValue - quantityForInventory;
                    System.out.print("Átírjuk a leltár értéket: " + elotteLeltarValue + "- "+ quantityForInventory +" -" + ujKeszlet + "\r\n");
                    String updateLeltarSql = "UPDATE leltar SET mennyiseg = ? WHERE termek_nev = ? AND beszallito = ?";
                    try (PreparedStatement psUpdate = conn.prepareStatement(updateLeltarSql)) {
                        psUpdate.setDouble(1, ujKeszlet);
                        psUpdate.setString(2, rekord.get("termekNev").toString());
                        psUpdate.setString(3, besz_id);
                        psUpdate.executeUpdate();
                    }
                    i++;
                }
                catch (Exception ex) {
                    if (conn != null) {
                        try {
                            conn.rollback();
                        } catch (SQLException rollbackEx) {
                            logger.log(Level.SEVERE, "Hiba történt a rollback során", rollbackEx);
                        }
                    }
                    FoAblak.InfoPanel("Hiba történt a mentés során, a változtatások vissza lettek vonva.");
                    logger.log(Level.SEVERE, "Hiba a bejövő anyagok mentése során", ex);
                } finally {
                    if (conn != null) {
                        try {
                            conn.setAutoCommit(true);
                            conn.close();
                        } catch (SQLException e) {
                            logger.log(Level.SEVERE, "Hiba történt a kapcsolat lezárása során", e);
                        }
                    }
                }
            }
            FoAblak.mysql.AdatTorol("raktar_tortenet", "WHERE Tid = '"+szerkesztes+"' AND tipus='3'");
        }
        try {
            // 1. Kapcsolat és tranzakció indítása
            conn = FoAblak.mysql.getConnection();
            conn.setAutoCommit(false);

            // 2. Dátum meghatározása: ha a "Mai dátum" kiválasztott, akkor használjuk a mai napot, különben a Datum szövegét
            java.sql.Date datumSql;
            if (Datum_mai.isSelected()) {
                datumSql = new java.sql.Date(Calendar.getInstance().getTimeInMillis());
            } else {
                // Feltételezzük, hogy a Datum szöveg "yyyy-MM-dd" formátumú
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date datumDate = sdf.parse(Datum.getText().trim());
                datumSql = new java.sql.Date(datumDate.getTime());
            }

            // 3. Beszállító lekérése: beszállító neve és id

            // 4. Tid meghatározása a raktar_tortenet táblából (tipus = 1 bejövő anyagok)
            String Tid = "1";
            {
                String sql = "SELECT Tid FROM raktar_tortenet WHERE tipus='1' ORDER BY Tid DESC LIMIT 0,1";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Tid = String.valueOf(rs.getInt("Tid") + 1);
                    }
                }
            }

            // 5. Áfa lekérése
            String afa = "";
            {
                String sql = "SELECT ertek FROM beallitasok WHERE megnevezes = 'Afa'";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        afa = rs.getString("ertek");
                    }
                }
            }

                        // 7. Feldolgozzuk a bejövő anyagokat tartalmazó UjTermekek táblázat sorait
                        DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
                        for (int i = 0; i < model.getRowCount(); i++) {
                            String termekNev = model.getValueAt(i, 0).toString();
                            String termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev='"+termekNev+"'");
                            
                            // Lekérjük a kiválasztott egységet a sorból
                            String selectedUnit = model.getValueAt(i, 1).toString();
                            // Lekérjük az alapértelmezett egységet a termékhez a mysql-ből
                            String defaultUnit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + termekNev + "'");
                            
                            // A beírt mennyiség (amit a felhasználó beállított a táblázatban)
                            double mennyisegDisplayed = 0.0;
                            try {
                                mennyisegDisplayed = Funkciok.SzovegDoublera(model.getValueAt(i, 2).toString());
                            } catch (NumberFormatException ex) {
                                // Hibás sor esetén ezt a sort kihagyjuk
                                continue;
                            }
                            // Átszámoljuk a mennyiséget alap mértékegységre, ha szükséges
                            double quantityForInventory = mennyisegDisplayed;
                            double beirtMennyiseg = quantityForInventory;
                            if (!selectedUnit.equals(defaultUnit)) {
                                try {
                                    double conversionFactor = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + termekNev + "'"));
                                    // az átváltó érték segítségével (pl. ha 1000g = 1kg, akkor 1000/1000 = 1 kg)
                                    quantityForInventory = mennyisegDisplayed / conversionFactor;
                                } catch (Exception ex) {
                                    // fallback: marad az eredeti érték
                                    quantityForInventory = mennyisegDisplayed;
                                }
                            }
                            String beszallitoNev = FoAblak.mysql.Leker("raktar_tortenet", "beszallito", "WHERE munka='"+munka+"' AND termekNev = '"+termekNev+"'");
                            String beszallitoID = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+beszallitoNev+"'");
                            System.out.print("A beszállító id-je: " + beszallitoID + " \r\n ");
                            if(beszallitoID == null || beszallitoID.equals("")) {
                                beszallitoID = FoAblak.mysql.Leker("leltar", "beszallito", "WHERE termek_nev='"+termekNev+"'");
                                System.out.print("Üres volt \r\n ");
                            }
                            // Az eredeti ár-számítás a számlázáshoz (változatlan)
                            String egyseg = selectedUnit;
                            String netto_ar = FoAblak.mysql.Leker("termek_arak","netto_ar","WHERE termekid='"+termekId+"' AND besz_id='"+beszallitoID+"'");
                            String brutto_ar = FoAblak.mysql.Leker("termek_arak","brutto_ar","WHERE termekid='"+termekId+"' AND besz_id='"+beszallitoID+"'");
                            double netAr = (netto_ar == null || netto_ar.trim().isEmpty()) ? 0.0 : Funkciok.SzovegDoublera(netto_ar.replaceAll(",", "."));
                            double bruttoAr = (brutto_ar == null || brutto_ar.trim().isEmpty()) ? 0.0 : Funkciok.SzovegDoublera(brutto_ar.replaceAll(",", "."));
                            double ossz_netto = netAr * mennyisegDisplayed;
                            double ossz_brutto = bruttoAr * mennyisegDisplayed;
            
                            // Lekérjük a leltári adatokat: előző készlet
                            double elotteLeltarValue = 0.0;
                            boolean leltarRecordExists = false;
                            
                                String checkLeltarSql = "SELECT mennyiseg FROM leltar WHERE beszallito = ? AND termek_nev = ?";
                                try (PreparedStatement psCheck = conn.prepareStatement(checkLeltarSql)) {
                                    psCheck.setString(1, beszallitoID);
                                    psCheck.setString(2, termekNev);
                                    try (ResultSet rsCheck = psCheck.executeQuery()) {
                                        if (rsCheck.next()) {
                                            leltarRecordExists = true;
                                            elotteLeltarValue = rsCheck.getDouble("mennyiseg");
                                        }
                                    }
                                }
                            
            
            
                            // 8. Beszúrjuk a raktar_tortenet rekordot a bejövő anyagokra (tipus = 1)
                            String insertSql = "INSERT INTO raktar_tortenet "
                                    + "(Tid, beszallito, datum, termekNev, egyseg, mennyiseg, netto_ar, brutto_ar, ossz_netto, ossz_brutto, elotteLeltar, afa, munka, szall_kolt, tipus, feltolto) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                                ps.setInt(1, Funkciok.SzovegSzamma(Tid));
                                ps.setString(2, beszallitoNev);
                                ps.setDate(3, datumSql);
                                ps.setString(4, termekNev);
                                ps.setString(5, egyseg);
                                // Itt mentjük a leltári mennyiséget az alapértelmezett egységben
                                ps.setString(6, String.valueOf(beirtMennyiseg));
                                ps.setString(7, String.valueOf(netAr));
                                ps.setString(8, String.valueOf(bruttoAr));
                                ps.setString(9, String.valueOf(ossz_netto));
                                ps.setString(10, String.valueOf(ossz_brutto));
                                ps.setString(11, String.valueOf(elotteLeltarValue));
                                ps.setString(12, afa);
                                ps.setInt(13, Funkciok.SzovegSzamma(munka));
                                ps.setString(14, "");
                                ps.setInt(15, 3); // tipus 3 = visszajövő anyag
                                ps.setString(16, FoAblak.ValtoAblak.getName());
                                ps.executeUpdate();
                            }
            
                            // 8.1. Leltár rekord kezelése
                            if (!leltarRecordExists) {
                                String insertLeltarSql = "INSERT INTO leltar (termek_nev, mennyiseg, beszallito) VALUES (?, ?, ?)";
                                try (PreparedStatement psInsert = conn.prepareStatement(insertLeltarSql)) {
                                    if(beszallitoID == null || beszallitoID.isEmpty() || beszallitoID.equals("0")) {
                                        beszallitoID = "1";
                                    }
                                    psInsert.setString(1, termekNev);
                                    psInsert.setDouble(2, quantityForInventory);
                                    psInsert.setString(3, beszallitoID);
                                    psInsert.executeUpdate();
                                }
                            } else {
                                double ujKeszlet = elotteLeltarValue + quantityForInventory;
                                String updateLeltarSql = "UPDATE leltar SET mennyiseg = ? WHERE termek_nev = ? AND beszallito = ?";
                                try (PreparedStatement psUpdate = conn.prepareStatement(updateLeltarSql)) {
                                    psUpdate.setDouble(1, ujKeszlet);
                                    psUpdate.setString(2, termekNev);
                                    psUpdate.setString(3, beszallitoID);
                                    psUpdate.executeUpdate();
                                }
                            }
                        } // for vége

            // Ha archivNev nem üres, töröljük az archivBe táblából
            if (!archivNev.isEmpty()) {
                FoAblak.mysql.AdatTorol("archivVissza", "WHERE nev='" + archivNev + "'");
                archivNev = "";
            }

            // 9. Commit a tranzakciót
            conn.commit();

            FoAblak.InfoPanel("A bejövő anyagok sikeresen mentve!");
            FoAblak.AblakFrissit("RaktarLeltar", 2);
            FoAblak.AblakFrissit("RaktarUjAnyag", 3);
            FoAblak.AblakFrissit("RaktarAdatlapok");
            model.setRowCount(0);
        } catch (Exception ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.log(Level.SEVERE, "Hiba történt a rollback során", rollbackEx);
                }
            }
            FoAblak.InfoPanel("Hiba történt a mentés során, a változtatások vissza lettek vonva.");
            logger.log(Level.SEVERE, "Hiba a bejövő anyagok mentése során", ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Hiba történt a kapcsolat lezárása során", e);
                }
            }
        }

    }//GEN-LAST:event_MentesBtnActionPerformed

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

    private void SzamoloGepBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_SzamoloGepBtnMouseClicked
        try {
            // Windows natív számológép indítása
            Process process = Runtime.getRuntime().exec("calc");
            
            // Pár milliszekundumos késleltetés, hogy az ablak biztosan megnyíljon

            // PowerShell parancs a gyorsbillentyű elküldésére
            String psScript = "powershell -Command \""
                    + "$wshell = New-Object -ComObject WScript.Shell;"
                    + "$wshell.AppActivate('Calculator');"
                    + "Start-Sleep -Milliseconds 500;"
                    + "$wshell.SendKeys('%{UP}')\"";

            // PowerShell parancs futtatása
            Runtime.getRuntime().exec(psScript);

        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }
    }//GEN-LAST:event_SzamoloGepBtnMouseClicked

    private void TermekListaMousePressed(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TermekListaMousePressed
        longPressTriggered = false;
            longPressTimer = new Timer(500, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    longPressTriggered = true;
                    TermekHozzaadas();
                }
            });
            longPressTimer.setRepeats(false);
            longPressTimer.start();
    }//GEN-LAST:event_TermekListaMousePressed

    private void TermekListaMouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TermekListaMouseReleased
        if (longPressTimer != null && longPressTimer.isRunning()) {
            longPressTimer.stop();
        }
        if (evt.getClickCount() == 2 && !longPressTriggered && TermekLista.getSelectedRow() > -1) {
            TermekHozzaadas();
        }
    }//GEN-LAST:event_TermekListaMouseReleased

    private void MentesBtn1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtn1ActionPerformed
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String maiDatum = sdf.format(new Date());
        ArchivNevBekeres ablak = new ArchivNevBekeres(3,"Vissza - " + munkanev+" - " + maiDatum, FoAblak, this);
        ablak.setVisible(true);
        DockingManager.registerDockable(ablak);
    }//GEN-LAST:event_MentesBtn1ActionPerformed

    private void UjTermekekMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_UjTermekekMouseClicked
        int selectedRow = UjTermekek.getSelectedRow();
        if (selectedRow != -1 && evt.getClickCount() == 2) {
            if (UjTermekek.getSelectedColumn() == 4) {
                //((DefaultTableModel) UjTermekek.getModel()).removeRow(UjTermekek.getSelectedRow());
                ((DefaultTableModel) UjTermekek.getModel()).removeRow(selectedRow);
                updateRowComboItems(selectedRow);
                UjTermekek.repaint();
            }
            else if (UjTermekek.getSelectedColumn() == 0) {
                // Sor színezésének toggle-zása
                if (coloredRows.contains(selectedRow)) {
                    coloredRows.remove(selectedRow);
                } else {
                    coloredRows.add(selectedRow);
                }
                UjTermekek.repaint();
            }
        }
    }//GEN-LAST:event_UjTermekekMouseClicked

    private void updateColoredRows(int deletedRow) {
        Set<Integer> newColoredRows = new HashSet<>();
        for (Integer rowIndex : coloredRows) {
             if (rowIndex < deletedRow) {
                  newColoredRows.add(rowIndex);
             } else if (rowIndex > deletedRow) {
                  newColoredRows.add(rowIndex - 1);
             }
             // Ha rowIndex == deletedRow, kihagyjuk
        }
        coloredRows.clear();
        coloredRows.addAll(newColoredRows);
    }
    
    public void RaktarTortenet(int id) {
        jPanel1.setVisible(false);
        // Az UjTermekek táblázat ürítése
        DefaultTableModel ujTermekekModel = (DefaultTableModel) UjTermekek.getModel();
        ujTermekekModel.setRowCount(0);
        //ujTermekekModel.
        // Lekérjük az archív rekordokat az "archivBe" táblából
        List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet",
                Arrays.asList("beszallito", "datum", "termekNev", "egyseg", "mennyiseg", "munka"),
                "WHERE Tid='" + id + "' AND tipus = '3' ORDER by id ASC"
        );

        // Feldolgozzuk a rekordokat
        int a = 0;
        for (Map<String, Object> rekord : archivRekordok) {
            if (a == 0) {
                //String beszallito = rekord.get("beszallito").toString();
                munka = rekord.get("munka").toString();
                munkanev = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='"+munka+"'");
                ((JComponent) getGlassPane()).setVisible(false);
                MunkaMegnevezes.setText(MunkaMegnevezes.getText() + munkanev);
                Datum.setText(rekord.get("datum").toString());
                a++;
            }
            String termekNev = (rekord.get("termekNev") != null) ? rekord.get("termekNev").toString() : "";
            String egyseg = (rekord.get("egyseg") != null) ? rekord.get("egyseg").toString() : "";
            String mennyiseg = (rekord.get("mennyiseg") != null) ? rekord.get("mennyiseg").toString() : "";
            List<Map<String, Object>> egysegadatok = FoAblak.mysql.lekerAdatok("termekek", Arrays.asList("egyseg", "egyseg2"), "WHERE nev='"+termekNev+"'");
            
            String egyseg1 = egysegadatok.get(0).get("egyseg").toString();
            String egyseg2 = (egysegadatok.get(0).get("egyseg2") != null) ? egysegadatok.get(0).get("egyseg2").toString() : null;
            List<String> comboList = new ArrayList<>();
            if (egyseg1 != null && !egyseg1.isEmpty()) {
            comboList.add(egyseg1);
            }
            if (egyseg2 != null && !egyseg2.isEmpty()) {
            comboList.add(egyseg2);
            }
            Double kivitt_menny = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("raktar_tortenet", "SUM(mennyiseg)", "WHERE termekNev = '" + termekNev + "' AND munka='"+munka+"' AND tipus='2'"));
            Double visszahozott = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("raktar_tortenet", "SUM(mennyiseg)", "WHERE termekNev = '" + termekNev + "' AND munka='"+munka+"' AND tipus='3'"));
            Double kivitt = kivitt_menny - visszahozott;
            String[] comboItems = comboList.toArray(new String[0]);

            Object[] row = new Object[5];
            row[0] = termekNev;
            row[1] = egyseg;
            row[2] = mennyiseg;
            row[3] = kivitt;
            //System.arraycopy(rowValues, 0, row, 0, rowValues.length);
            row[4] = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
            ujTermekekModel.addRow(row);
                        // Az új sort a modellben a legutolsó indexre adjuk hozzá
                int newRowIndex = ujTermekekModel.getRowCount() - 1;
                rowComboItems.put(newRowIndex, comboItems);
            // További komponensek esetén bővíthető...
        }
        szerkesztes = id;
        // UI frissítése
        this.repaint();
    }
    
    public void ArchivBetoltes(String archiveName) {
        // Az UjTermekek táblázat ürítése
        archivNev = archiveName;
        DefaultTableModel ujTermekekModel = (DefaultTableModel) UjTermekek.getModel();
        ujTermekekModel.setRowCount(0);

        // Lekérjük az archív rekordokat az "archivBe" táblából
        List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                "archivVissza",
                Arrays.asList("component", "data", "archived_at"),
                "WHERE nev='" + archiveName + "' ORDER BY archived_at DESC"
        );

        // Feldolgozzuk a rekordokat
        for (Map<String, Object> rekord : archivRekordok) {
            String component = (rekord.get("component") != null) ? rekord.get("component").toString() : "";
            String data = (rekord.get("data") != null) ? rekord.get("data").toString() : "";

            if (component.equals("UjTermekek")) {
                // Az "UjTermekek" esetén a mentett sort a " | " karakter mentén bontjuk fel.
                String[] rowValues = data.split(" \\| ");
                // Mivel az archiválás csak 7 oszlopot tartalmaz, pótoljuk a törlés ikonját.
                Object[] row = new Object[5];
                System.arraycopy(rowValues, 0, row, 0, rowValues.length);
                Double kivitt_menny = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("raktar_tortenet", "SUM(mennyiseg)", "WHERE termekNev = '" + rowValues[0] + "' AND munka='"+munka+"' AND tipus='2'"));
                Double visszahozott = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("raktar_tortenet", "SUM(mennyiseg)", "WHERE termekNev = '" + rowValues[0] + "' AND munka='"+munka+"' AND tipus='3'"));
                Double kivitt = kivitt_menny - visszahozott;
                row[3] = kivitt;
                row[4] = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
                //row[1] = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev = '" + row[0] + "'");
                DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
                model.addRow(row);
                String egyseg = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev = '" + row[0] + "'");
                String egyseg2 = FoAblak.mysql.Leker("termekek", "egyseg2", "WHERE nev = '" + row[0] + "'");
                List<String> comboList = new ArrayList<>();
                if (egyseg != null && !egyseg.isEmpty()) {
                    comboList.add(egyseg);
                }
                if (egyseg2 != null && !egyseg2.isEmpty()) {
                    comboList.add(egyseg2);
                }
                String[] comboItems = comboList.toArray(new String[0]);
                int newRowIndex = model.getRowCount() - 1;
                rowComboItems.put(newRowIndex, comboItems);
            } else if (component.equals("Munka")) {
                String[] comboItems = data.split(" \\| ");
                for (String item : comboItems) {
                    munka = item;
                    munkanev = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id = '"+munka+"'");
                    MunkaMegnevezes.setText(MunkaMegnevezes.getText() + munkanev);
                }
            }
            // További komponensek esetén bővíthető...
        }

        // UI frissítése
        this.repaint();
    }

    
    
    public void ArchivMentes(String archiveName) {
        Connection conn = null;
        try {
            conn = FoAblak.mysql.getConnection();
            conn.setAutoCommit(false);

            // Archiváljuk az UjTermekek táblázat sorait
            DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
            for (int i = 0; i < model.getRowCount(); i++) {
                StringBuilder sb = new StringBuilder();
                // Csak az első 7 oszlopot archiváljuk (az összegek is benne vannak)
                for (int j = 0; j < 3; j++) {
                    sb.append(model.getValueAt(i, j));
                    if (j < 2) {
                        sb.append(" | ");
                    }
                }
                String rowData = sb.toString();
                // Beszúrjuk az archív rekordot
                String insertSql = "INSERT INTO archivVissza (nev, component, data) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, archiveName);
                    ps.setString(2, "UjTermekek");
                    ps.setString(3, rowData);
                    ps.executeUpdate();
                }
                catch (SQLException rollbackEx) {
                    logger.log(Level.SEVERE, "Hiba történt a beírás során", rollbackEx);
                }
            }

            // Archiváljuk a beszállító comboBox aktuális elemeit
            StringBuilder comboData = new StringBuilder();
            int comboCount = 1;
            for (int i = 0; i < comboCount; i++) {
                comboData.append(munka);
                if (i < comboCount - 1) {
                    comboData.append(" | ");
                }
            }
            String insertComboSql = "INSERT INTO archivVissza (nev, component, data) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertComboSql)) {
                ps.setString(1, archiveName);
                ps.setString(2, "Munka");
                ps.setString(3, comboData.toString());
                ps.executeUpdate();
            }
            catch (SQLException rollbackEx) {
                logger.log(Level.SEVERE, "Hiba történt a beírás során", rollbackEx);
            }
            FoAblak.AblakFrissit("AcrhivKivalasztoVissza");
            conn.commit();
            
        } catch (Exception ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.log(Level.SEVERE, "Hiba történt a rollback során", rollbackEx);
                }
            }
            FoAblak.InfoPanel("Hiba történt az archív mentés során, a változtatások vissza lettek vonva.");
            logger.log(Level.SEVERE, "Archív mentés hiba", ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException se) {
                    logger.log(Level.SEVERE, "Hiba történt a kapcsolat lezárása során", se);
                }
            }
        }
    }

    
    private void TermekHozzaadas() {
        int selectedRow = TermekLista.getSelectedRow();
        if (selectedRow < 0) return;

        String termekNev = TermekLista.getValueAt(selectedRow, 0).toString();
        // Ellenőrizzük, hogy a termék már szerepel-e a UjTermekek táblában
        for (int a = 0; a < UjTermekek.getRowCount(); a++) {
            if (UjTermekek.getValueAt(a, 0).equals(termekNev)) {
                FoAblak.Informacio("Ez a termék már szerepel a táblázatban!");
                return;
            }
        }
        String termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev = '" + termekNev + "'");
        String beszallitoNev = FoAblak.mysql.Leker("raktar_tortenet", "beszallito", "WHERE munka='"+munka+"' AND termekNev = '"+termekNev+"'");
        String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+beszallitoNev+"'");
        if(besz_id == null) {
            besz_id = FoAblak.mysql.Leker("leltar", "beszallito", "WHERE termek_nev='"+termekNev+"'");
        }
        Double kivitt_menny = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("raktar_tortenet", "SUM(mennyiseg)", "WHERE termekNev = '" + termekNev + "' AND munka='"+munka+"' AND tipus='2'"));
        Double visszahozott = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("raktar_tortenet", "SUM(mennyiseg)", "WHERE termekNev = '" + termekNev + "' AND munka='"+munka+"' AND tipus='3'"));
        Double kivitt = kivitt_menny - visszahozott;

        // Lekérjük a combo elemeket: "egyseg" és opcionálisan "egyseg2"
        String egyseg = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE id = '" + termekId + "'");
        String egyseg2 = FoAblak.mysql.Leker("termekek", "egyseg2", "WHERE id = '" + termekId + "'");
        List<String> comboList = new ArrayList<>();
        if (egyseg != null && !egyseg.isEmpty()) {
            comboList.add(egyseg);
        }
        if (egyseg2 != null && !egyseg2.isEmpty()) {
            comboList.add(egyseg2);
        }
        String[] comboItems = comboList.toArray(new String[0]);

        // Hozzáadjuk az új sort a táblázat modelljéhez
        DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
        ImageIcon icon = new ImageIcon(getClass().getResource("/Kepek/torol.png"));
        model.addRow(new Object[]{
            termekNev,
            egyseg,
            "0.0",
            kivitt,
            icon
        });

        // Az új sort a modellben a legutolsó indexre adjuk hozzá
        int newRowIndex = model.getRowCount() - 1;
        rowComboItems.put(newRowIndex, comboItems);
    }

    
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        DockingManager.registerDockable(this);
        //Ablak vizsgálat
        //FoAblak.TartalomTerulet.add(this);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
        this.setBorder(EredetiBorder);
        this.setUI(EredetiUI);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    public void Beill() {
        EredetiUI =  (BasicInternalFrameUI) this.getUI(); 
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        ((BasicInternalFrameUI) this.getUI()).setNorthPane(null);
        //((BasicInternalFrameUI) Termekek.getUI()).setNorthPane(null);  
        EredetiBorder = this.getBorder();
        
        //Termekek.remove(titlePane); 
        this.setBorder(null);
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
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JTextField Datum;
    private javax.swing.JCheckBox Datum_mai;
    private javax.swing.JTree KatFa;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel MaiDatumTxt;
    private javax.swing.JButton MentesBtn;
    private javax.swing.JButton MentesBtn1;
    public javax.swing.JLabel MunkaMegnevezes;
    private javax.swing.JLabel SzamoloGepBtn;
    private javax.swing.JTable TermekLista;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    private javax.swing.JLabel Text4;
    private javax.swing.JLabel Text5;
    private javax.swing.JTable UjTermekek;
    private javax.swing.JPanel balPanel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    public javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JSplitPane jSplitPane2;
    private javax.swing.JPanel jobbPanel;
    private javax.swing.JButton ujSzallitoBtn;
    private javax.swing.JButton ujTermekBtn;
    // End of variables declaration//GEN-END:variables
}
