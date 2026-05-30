package RakarKezeles;

import FoSzal.Funkciok;
import FoSzal.Funkciok.EgyediTablaSor;
import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import FoSzal.TorlesBelso;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.flexdock.docking.DockingManager;

public class RaktarUjAnyag extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RaktarUjAnyag.class.getName());
    boolean enged = true;
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }

    int szerkesztes = 0;
    KezeloFelulet FoAblak = null;
    int TablaValt = 0;
    Calendar DatumF = Calendar.getInstance();
    SimpleDateFormat Atalakit = new SimpleDateFormat("yyyy.MM.dd");
    int frissit = 0;
    Border EredetiBorder = null;
    DefaultTreeModel defaultTreeModel;
    private Timer longPressTimer;
    private boolean longPressTriggered = false;
    private Map<Integer, String[]> rowComboItems = new HashMap<>();
    ArchivKivalaszto Aablak = null;
    String archivNev = "";
    BeszallitoKivalasztas MunkaAblak = null;
    private Set<Integer> coloredRows = new HashSet<>();

 
    public RaktarUjAnyag(KezeloFelulet ablak, boolean szerkesztesB)  {     
        FoAblak = ablak;
        initComponents();
        // A JFrame glass pane-jének lekérése és aktiválása
        JComponent glassPane = (JComponent) this.getGlassPane();
        glassPane.setVisible(true);

        // Győződj meg róla, hogy a glass pane eseményeket is elfog!
        glassPane.addMouseListener(new MouseAdapter() {});
        glassPane.addKeyListener(new KeyAdapter() {});
        if(!szerkesztesB) {
            MunkaAblak = new BeszallitoKivalasztas(ablak, this);
            DockingManager.registerDockable(MunkaAblak);
        }
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_join_vertical.png")));
        Funkciok.Beszallitok(FoAblak, beszalitto, "");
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
                    //TablazatFrissit(1);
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
            col.setCellRenderer(new EgyediTablaSor(coloredRows, originalRenderer));
        }
  


        // 0: Megnevezés
        // 1: Egység
        // 2: Nettó egység ár
        // 3: Bruttó egység ár
        // 4: Mennyiség
        // 5: Össz nettó ár
        // 6: Össz bruttó ár

        DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();

        // Flag, hogy elkerüljük a rekurzív frissítést
        final boolean[] isUpdating = {false};

        model.addTableModelListener(new TableModelListener() {
           @Override
           public void tableChanged(TableModelEvent e) {
               // Ha épp számolunk, ne reagáljunk az eseményekre
               if (isUpdating[0]) {
                   return;
               }

               int row = e.getFirstRow();
               int column = e.getColumn();
               if (row < 0 || column < 0) {
                   return;
               }

               // Lekérjük az áfa értékét (feltételezve, hogy a string numerikus értéket tartalmaz)
               double vat;
               try {
                   vat = Funkciok.SzovegDoublera(
                       FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'")
                           .replace(',', '.')
                   );
               } catch (NumberFormatException ex) {
                   // Hiba esetén érdemes valamilyen alapértelmezett értéket használni, vagy jelezni a hibát.
                   vat = 0.0;
               }

               // Biztosítsuk, hogy a számítás során a listener ne reagáljon a setValueAt hívásokra
               isUpdating[0] = true;

               try {
                   // Lekérjük a mennyiség értékét, ha üres vagy hibás, akkor alapértelmezett 1-es értékkel dolgozunk
                   double quantity = 1.0;
                   Object qtyObj = model.getValueAt(row, 4);
                   if (qtyObj != null) {
                       try {
                           quantity = Funkciok.SzovegDoublera(qtyObj.toString().replace(',', '.'));
                       } catch (NumberFormatException ex) {
                           // marad az 1.0
                       }
                   }

                   // Ellenőrizzük, melyik cella módosult, és számoljuk ki a többi értéket a VAT alapján.
                   if (column == 1) { // Egység változott
                       // Lekérjük a termék alapértelmezett egységét
                       String defaultUnit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + model.getValueAt(row, 0) + "'");
                       // Lekérjük az átváltó értéket (mint sztring, majd double)
                       double conversionFactor = 1.0;
                       try {
                           conversionFactor = Funkciok.SzovegDoublera(
                               FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + model.getValueAt(row, 0) + "'")
                                   .replace(',', '.')
                           );
                       } catch (NumberFormatException ex) {
                           conversionFactor = 1.0;
                       }
                       // Lekérjük az aktuális nettó egység árat
                       double netUnit = Funkciok.SzovegDoublera(model.getValueAt(row, 2).toString().replace(',', '.'));
                       double newNetUnit = netUnit;
                       // Ha az aktuális kiválasztott egység megegyezik az alapértelmezett egységgel, akkor
                       // elosztjuk a nettó egység árat az átváltó értékkel (Egység1)
                       // különben megszorozzuk vele (Egység2)
                       if (defaultUnit.equals(model.getValueAt(row, 1))) {
                           newNetUnit = netUnit * conversionFactor;
                       } else {
                           newNetUnit = netUnit / conversionFactor;
                       }
                       model.setValueAt(newNetUnit, row, 2);
                       // Újraszámoljuk a bruttó egység árat a VAT alapján
                       double newGrossUnit = newNetUnit * (1 + vat/100);
                       model.setValueAt(newGrossUnit, row, 3);
                       // Számoljuk a teljes nettó és bruttó árakat a mennyiség alapján
                       model.setValueAt(newNetUnit * quantity, row, 5);
                       model.setValueAt(newGrossUnit * quantity, row, 6);
                   }
                   else if (column == 2) { // Nettó egység ár módosítva
                       double netUnit = Funkciok.SzovegDoublera(model.getValueAt(row, 2).toString().replace(',', '.'));
                       double grossUnit = netUnit * (1 + vat/100);
                       model.setValueAt(grossUnit, row, 3);
                       model.setValueAt(netUnit * quantity, row, 5);
                       model.setValueAt(grossUnit * quantity, row, 6);
                   } else if (column == 3) { // Bruttó egység ár módosítva
                       double grossUnit = Funkciok.SzovegDoublera(model.getValueAt(row, 3).toString().replace(',', '.'));
                       double netUnit = grossUnit / (1 + vat/100);
                       model.setValueAt(netUnit, row, 2);
                       model.setValueAt(netUnit * quantity, row, 5);
                       model.setValueAt(grossUnit * quantity, row, 6);
                   } else if (column == 5) { // Össz nettó ár módosítva
                       double totalNet = Funkciok.SzovegDoublera(model.getValueAt(row, 5).toString().replace(',', '.'));
                       double netUnit = totalNet / quantity;
                       double grossUnit = netUnit * (1 + vat/100);
                       model.setValueAt(netUnit, row, 2);
                       model.setValueAt(grossUnit, row, 3);
                       model.setValueAt(grossUnit * quantity, row, 6);
                   } else if (column == 6) { // Össz bruttó ár módosítva
                       double totalGross = Funkciok.SzovegDoublera(model.getValueAt(row, 6).toString().replace(',', '.'));
                       double grossUnit = totalGross / quantity;
                       double netUnit = grossUnit / (1 + vat/100);
                       model.setValueAt(netUnit, row, 2);
                       model.setValueAt(grossUnit, row, 3);
                       model.setValueAt(netUnit * quantity, row, 5);
                   } else if (column == 4) { // Mennyiség módosítva
                       // Itt az aktuális nettó és bruttó egységár alapján számoljuk újra a teljes árakat
                       double netUnit = Funkciok.SzovegDoublera(model.getValueAt(row, 2).toString().replace(',', '.'));
                       double grossUnit = Funkciok.SzovegDoublera(model.getValueAt(row, 3).toString().replace(',', '.'));
                       model.setValueAt(netUnit * quantity, row, 5);
                       model.setValueAt(grossUnit * quantity, row, 6);
                   }
               } catch (Exception ex) {
                   // Hibakezelés: pl. logolás, hibaüzenet megjelenítése, stb.
                   logger.log(Level.SEVERE, "Hiba történt", ex);
               } finally {
                   // Visszakapcsoljuk az eseményfigyelést
                   //model.setValueAt(model.getValueAt(row, 2).toString().replaceAll(",", "."),row,2);
                   if (column != 4 && column != 1 && !model.getValueAt(row, 2).toString().isEmpty() && !model.getValueAt(row, 2).toString().equals("Infinity")) {
                       TorlesBelso ablak = new TorlesBelso(
                           FoAblak,
                           model.getValueAt(row, 0).toString() + "!;" + beszalitto.getSelectedItem() + "!;" + model.getValueAt(row, 2).toString().replaceAll(",", ".") + "!;" + model.getValueAt(row, 1),
                           8
                       );
                       ablak.setVisible(true);
                       DockingManager.registerDockable(ablak);
                   }
                   isUpdating[0] = false;
               }
           }
       });


    }
    
    /**
     * Új sor hozzáadása NAV számla tételéből.
     * @param name        termék megnevezése
     * @param qty         mennyiség
     * @param unitPrice   nettó egységár
     */
    public void addInvoiceRow(String name, double qty, double unitPrice) {
        DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
        ImageIcon icon = new ImageIcon(getClass().getResource("/Kepek/torol.png"));
        double netTotal = unitPrice * qty;
        String qtyStr = String.format("%.2f", qty);
        String priceStr = String.format("%.2f", unitPrice);
        String totalStr = String.format("%.2f Ft", netTotal);
        model.addRow(new Object[]{
            name,
            "db",
            priceStr,
            priceStr,
            qtyStr,
            totalStr,
            totalStr,
            icon
        });
        int newRow = model.getRowCount() - 1;
        rowComboItems.put(newRow, new String[]{"db"});
    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            frissit = 1;
            beszalitto.removeAllItems();
            Funkciok.Beszallitok(FoAblak, beszalitto, "");
        }
        else if(Tipus == 2) {
            frissit = 1;
            Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        Datum_mai = new javax.swing.JCheckBox();
        jLabel2 = new javax.swing.JLabel();
        beszalitto = new javax.swing.JComboBox();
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

        setTitle("Raktár - Új anyag bevitel");
        setName("RaktarUjAnyag"); // NOI18N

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

        jLabel2.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Beszállitó:");

        beszalitto.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        beszalitto.setForeground(new java.awt.Color(51, 51, 51));
        beszalitto.setEnabled(false);
        beszalitto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                beszalittoActionPerformed(evt);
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
        Text3.setText("Bevételezett anyagok");

        jScrollPane1.setBorder(null);

        UjTermekek.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Megnevezés", "Egység", "Nettó egység ár", "Bruttó egység ár", "Mennyiség", "Össz nettó ár", "Össz bruttó ár", " "
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
            };

            boolean[] canEdit = new boolean [] {
                false, true, true, true, true, true, true, true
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
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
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
                        .addComponent(jLabel2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(beszalitto, javax.swing.GroupLayout.PREFERRED_SIZE, 262, javax.swing.GroupLayout.PREFERRED_SIZE)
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
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Text2)
                            .addComponent(jLabel1)
                            .addComponent(Datum_mai)
                            .addComponent(MaiDatumTxt)
                            .addComponent(Datum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(beszalitto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel2))))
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
        DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();

        // A szerkesztett esetére (szerkesztes != 0) lévő archiv rekordok feldolgozása
        if (szerkesztes != 0) {
            try {
                conn = FoAblak.mysql.getConnection();
                conn.setAutoCommit(false);

                // Archiv rekordok egyszeri lekérése
                List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                        "raktar_tortenet",
                        Arrays.asList("termekNev", "beszallito", "egyseg", "mennyiseg", "elotteLeltar"),
                        "WHERE Tid = '" + szerkesztes + "' AND tipus='1'"
                );

                // Készítsünk elő egy PreparedStatement-et a leltár lekérdezéséhez
                String checkLeltarSql = "SELECT mennyiseg FROM leltar WHERE termek_nev = ? AND beszallito = ?";
                PreparedStatement psCheck = conn.prepareStatement(checkLeltarSql);
                // És egy PreparedStatement-et az update-hez
                String updateLeltarSql = "UPDATE leltar SET mennyiseg = ? WHERE termek_nev = ? AND beszallito = ?";
                PreparedStatement psUpdate = conn.prepareStatement(updateLeltarSql);

                for (Map<String, Object> rekord : archivRekordok) {
                    // Beszállító ID lekérése, de ezt egyszerűsítjük: ha ismétlődő beszállító neve, használjuk a cache-t
                    String beszallitoNev = String.valueOf(rekord.get("beszallito"));
                    String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='" + beszallitoNev + "'");
                    if (besz_id == null || besz_id.trim().isEmpty()) {
                        besz_id = "1";
                    }

                    // Leltári adat lekérése az előkészített psCheck használatával
                    psCheck.setString(1, rekord.get("termekNev").toString());
                    psCheck.setString(2, besz_id);
                    double elotteLeltarValue = 0.0;
                    boolean leltarRecordExists = false;
                    try (ResultSet rsCheck = psCheck.executeQuery()) {
                        if (rsCheck.next()) {
                            leltarRecordExists = true;
                            elotteLeltarValue = rsCheck.getDouble("mennyiseg");
                        }
                    }

                    // Egységátváltás: itt már nincs különösebb számítás, csak a beírt mennyiségből
                    String selectedUnit = rekord.get("egyseg").toString();
                    // Az alapértelmezett egységet esetleg cache-elhetjük, de itt egyszerűen meghívjuk
                    String defaultUnit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + rekord.get("termekNev").toString() + "'");
                    double mennyisegDisplayed = Funkciok.SzovegDoublera(rekord.get("mennyiseg").toString().replace(",", "."));
                    double quantityForInventory = mennyisegDisplayed;
                    if (!selectedUnit.equals(defaultUnit)) {
                        try {
                            double conversionFactor = Funkciok.SzovegDoublera(
                                    FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + rekord.get("termekNev").toString() + "'")
                            );
                            quantityForInventory = mennyisegDisplayed / conversionFactor;
                        } catch (Exception ex) {
                            quantityForInventory = mennyisegDisplayed;
                        }
                    }

                    double ujKeszlet = elotteLeltarValue - quantityForInventory;
                    psUpdate.setDouble(1, ujKeszlet);
                    psUpdate.setString(2, rekord.get("termekNev").toString());
                    psUpdate.setString(3, besz_id);
                    psUpdate.executeUpdate();
                }
                psCheck.close();
                psUpdate.close();

                conn.commit();
                FoAblak.mysql.AdatTorol("raktar_tortenet", "WHERE Tid = '" + szerkesztes + "' AND tipus='1'");
            } catch (Exception ex) {
                if (conn != null) {
                    try { conn.rollback(); } catch (SQLException rollbackEx) { logger.log(Level.SEVERE, "Rollback hiba", rollbackEx); }
                }
                FoAblak.InfoPanel("Hiba történt az archiv mentése során, a változtatások vissza lettek vonva.");
                logger.log(Level.SEVERE, "Archiv mentés hiba", ex);
            } finally {
                if (conn != null) {
                    try { conn.setAutoCommit(true); conn.close(); } catch (SQLException e) { logger.log(Level.SEVERE, "Kapcsolat lezárása hiba", e); }
                }
            }
        } // szerkesztes != 0 ág vége

        // Második rész: a bejövő anyagok feldolgozása
        try {
            conn = FoAblak.mysql.getConnection();
            conn.setAutoCommit(false);

            // Dátum meghatározása
            java.sql.Date datumSql;
            if (Datum_mai.isSelected()) {
                datumSql = new java.sql.Date(System.currentTimeMillis());
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date datumDate = sdf.parse(Datum.getText().trim());
                datumSql = new java.sql.Date(datumDate.getTime());
            }

            // Beszállító adat: beszállító neve és ID
            String beszallitoNev = beszalitto.getSelectedItem().toString();
            String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='" + beszallitoNev + "'");

            // Tid meghatározása a raktar_tortenet táblából, típusként 1
            String Tid = "1";
            {
                String sql = "SELECT Tid FROM raktar_tortenet WHERE tipus='1' ORDER BY Tid DESC LIMIT 0,1";
                try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Tid = String.valueOf(rs.getInt("Tid") + 1);
                    }
                }
            }

            // Áfa és szállítási költség lekérése előre
            String afa = "";
            {
                String sql = "SELECT ertek FROM beallitasok WHERE megnevezes = 'Afa'";
                try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        afa = rs.getString("ertek");
                    }
                }
            }
            String szall_kolt = "";
            {
                String sql = "SELECT SzallKolt FROM beszallitok WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, besz_id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            szall_kolt = rs.getString("SzallKolt");
                        }
                    }
                }
            }

            // Készítsük el a cache-t a termékek adatainak lekérésére,
            // hogy ne kelljen többször lekérni ugyanazt.
            Map<String, TermekInfo> termekCache = new HashMap<>();

            // Előre készített PreparedStatement-ek
            String psCheckLeltarSql = "SELECT mennyiseg FROM leltar WHERE termek_nev = ? AND beszallito = ?";
            PreparedStatement psCheckLeltar = conn.prepareStatement(psCheckLeltarSql);

            String psUpdateLeltarSql = "UPDATE leltar SET mennyiseg = ? WHERE termek_nev = ? AND beszallito = ?";
            PreparedStatement psUpdateLeltar = conn.prepareStatement(psUpdateLeltarSql);

            String psInsertLeltarSql = "INSERT INTO leltar (termek_nev, mennyiseg, beszallito) VALUES (?, ?, ?)";
            PreparedStatement psInsertLeltar = conn.prepareStatement(psInsertLeltarSql);

            // INSERT a raktar_tortenet táblába
            String insertRaktarSql = "INSERT INTO raktar_tortenet " +
                    "(Tid, beszallito, datum, termekNev, egyseg, mennyiseg, netto_ar, brutto_ar, ossz_netto, ossz_brutto, elotteLeltar, afa, munka, szall_kolt, tipus, feltolto) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement psInsertRaktar = conn.prepareStatement(insertRaktarSql);

            // Feldolgozzuk a UjTermekek táblázat sorait
            for (int i = 0; i < model.getRowCount(); i++) {
                String termekNev = model.getValueAt(i, 0).toString();
                String selectedUnit = model.getValueAt(i, 1).toString();
                double mennyisegDisplayed;
                try {
                    mennyisegDisplayed = Funkciok.SzovegDoublera(model.getValueAt(i, 4).toString().replace(",", "."));
                } catch (NumberFormatException ex) {
                    continue; // Hibás sor kihagyása
                }

                // Használjuk a cache-t a termék adatainak lekérésére
                TermekInfo ti = termekCache.get(termekNev);
                if (ti == null) {
                    String defUnit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + termekNev + "'");
                    String atvaltoStr = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev='" + termekNev + "'");
                    double convFactor = 1.0;
                    try {
                        convFactor = Funkciok.SzovegDoublera(atvaltoStr);
                    } catch (Exception ex) {}
                    ti = new TermekInfo(defUnit, convFactor);
                    termekCache.put(termekNev, ti);
                }

                double quantityForInventory = mennyisegDisplayed;
                if (!selectedUnit.equals(ti.defaultUnit)) {
                    quantityForInventory = mennyisegDisplayed / ti.conversionFactor;
                }
                double birtMennyiseg = quantityForInventory;

                // Ár-számítás
                String netto_ar = model.getValueAt(i, 2).toString();
                String brutto_ar = model.getValueAt(i, 3).toString();
                double netAr = (netto_ar == null || netto_ar.trim().isEmpty()) ? 0.0 : Funkciok.SzovegDoublera(netto_ar.replace(",", "."));
                double bruttoAr = (brutto_ar == null || brutto_ar.trim().isEmpty()) ? 0.0 : Funkciok.SzovegDoublera(brutto_ar.replace(",", "."));
                double ossz_netto = netAr * mennyisegDisplayed;
                double ossz_brutto = bruttoAr * mennyisegDisplayed;

                // Leltári adat lekérése
                psCheckLeltar.setString(1, termekNev);
                psCheckLeltar.setString(2, besz_id);
                double elotteLeltarValue = 0.0;
                boolean leltarRecordExists = false;
                try (ResultSet rsCheck = psCheckLeltar.executeQuery()) {
                    if (rsCheck.next()) {
                        leltarRecordExists = true;
                        elotteLeltarValue = rsCheck.getDouble("mennyiseg");
                    }
                }
                String sqlOsszesLeltar = "SELECT SUM(mennyiseg) as ossz FROM leltar WHERE termek_nev = ?";
                PreparedStatement psOsszesLeltar = conn.prepareStatement(sqlOsszesLeltar);
                psOsszesLeltar.setString(1, termekNev);
                double teljesKeszlet = 0.0;
                try (ResultSet rs = psOsszesLeltar.executeQuery()) {
                    if (rs.next()) {
                        teljesKeszlet = rs.getDouble("ossz");
                    }
                }

                // Raktár történelem rekord beszúrása
                psInsertRaktar.setInt(1, Funkciok.SzovegSzamma(Tid));
                psInsertRaktar.setString(2, beszallitoNev);
                psInsertRaktar.setDate(3, datumSql);
                psInsertRaktar.setString(4, termekNev);
                psInsertRaktar.setString(5, selectedUnit);
                psInsertRaktar.setString(6, String.valueOf(birtMennyiseg));
                psInsertRaktar.setString(7, String.valueOf(netAr));
                psInsertRaktar.setString(8, String.valueOf(bruttoAr));
                psInsertRaktar.setString(9, String.valueOf(ossz_netto));
                psInsertRaktar.setString(10, String.valueOf(ossz_brutto));
                psInsertRaktar.setString(11, String.valueOf(teljesKeszlet));
                psInsertRaktar.setString(12, afa);
                psInsertRaktar.setInt(13, 0); // munkaId (ha szükséges, itt módosíts!)
                psInsertRaktar.setString(14, szall_kolt);
                psInsertRaktar.setInt(15, 1); // tipus 1 = bejövő anyag
                psInsertRaktar.setString(16, FoAblak.ValtoAblak.getName());
                psInsertRaktar.executeUpdate();

                // Leltár rekord kezelése: új készlet kiszámítása és beszúrás/frissítés
                double ujKeszlet = elotteLeltarValue + quantityForInventory;
                // Opcióként először töröljük a régi leltár rekordot (ha szükséges)
                //FoAblak.mysql.AdatTorol("leltar", "WHERE termek_nev = '" + termekNev + "' AND beszallito = '1'");
                /*String deleteSql = 
                    "DELETE FROM leltar WHERE beszallito = ? AND termek_nev = ?";
                try (PreparedStatement psDelete = conn.prepareStatement(deleteSql)) {
                    psDelete.setString(1, besz_id);
                    psDelete.setString(2, termekNev);
                    psDelete.executeUpdate();
                }*/
                
                if (!leltarRecordExists) {
                    psInsertLeltar.setString(1, termekNev);
                    psInsertLeltar.setDouble(2, ujKeszlet);
                    psInsertLeltar.setString(3, besz_id);
                    psInsertLeltar.executeUpdate();
                } else {
                    psUpdateLeltar.setDouble(1, ujKeszlet);
                    psUpdateLeltar.setString(2, termekNev);
                    psUpdateLeltar.setString(3, besz_id);
                    psUpdateLeltar.executeUpdate();
                }
            } // for ciklus vége

            // Ha archivNev nem üres, töröljük az archivBe rekordokat
            if (!archivNev.isEmpty()) {
                FoAblak.mysql.AdatTorol("archivBe", "WHERE nev='" + archivNev + "'");
                archivNev = "";
            }

            conn.commit();

            // Zárjuk le az előkészített statement-eket
            psCheckLeltar.close();
            psUpdateLeltar.close();
            psInsertLeltar.close();
            psInsertRaktar.close();

            FoAblak.InfoPanel("A bejövő anyagok sikeresen mentve!");
            FoAblak.AblakFrissit("Leltar", 2);
            FoAblak.AblakFrissit("RaktarUjAnyag", 3);
            FoAblak.AblakFrissit("RaktarAdatlapok");
            model.setRowCount(0);
        } catch (Exception ex) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException rollbackEx) { logger.log(Level.SEVERE, "Rollback hiba", rollbackEx); }
            }
            FoAblak.InfoPanel("Hiba történt a mentés során, a változtatások vissza lettek vonva.");
            logger.log(Level.SEVERE, "Hiba a bejövő anyagok mentése során", ex);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException e) { logger.log(Level.SEVERE, "Kapcsolat lezárása hiba", e); }
            }
        }
    }//GEN-LAST:event_MentesBtnActionPerformed

    class TermekInfo {
        String defaultUnit;
        double conversionFactor; // Lehet 1, ha nincs átváltó
        public TermekInfo(String defaultUnit, double conversionFactor) {
            this.defaultUnit = defaultUnit;
            this.conversionFactor = conversionFactor;
        }
    }
    
    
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
        ArchivNevBekeres ablak = new ArchivNevBekeres(1,beszalitto.getSelectedItem()+" - " + maiDatum, FoAblak, this);
        ablak.setVisible(true);
        DockingManager.registerDockable(ablak);
    }//GEN-LAST:event_MentesBtn1ActionPerformed

    private void UjTermekekMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_UjTermekekMouseClicked
        int selectedRow = UjTermekek.getSelectedRow();
        if (selectedRow != -1 && evt.getClickCount() == 2) {
            if (UjTermekek.getSelectedColumn() == 7) {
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

    private void beszalittoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_beszalittoActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_beszalittoActionPerformed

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

    
    
    public void ArchivBetoltes(String archiveName) {
        // Az UjTermekek táblázat ürítése
        archivNev = archiveName;
        DefaultTableModel ujTermekekModel = (DefaultTableModel) UjTermekek.getModel();
        ujTermekekModel.setRowCount(0);

        // Lekérjük az archív rekordokat az "archivBe" táblából
        List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                "archivBe",
                Arrays.asList("component", "data", "archived_at"),
                "WHERE nev='" + archiveName + "' ORDER BY archived_at DESC"
        );

        // Feldolgozzuk a rekordokat
        for (Map<String, Object> rekord : archivRekordok) {
            String component = (rekord.get("component") != null) ? rekord.get("component").toString() : "";
            String data = (rekord.get("data") != null) ? rekord.get("data").toString() : "";

            if (component.equals("UjTermekek")) {
                String[] rowValues = data.split(" \\| ");
                List<Map<String, Object>> adatok = FoAblak.mysql.lekerAdatok("termekek", Arrays.asList("egyseg", "egyseg2"), "WHERE nev='"+rowValues[0]+"'");

                String egyseg = adatok.get(0).get("egyseg").toString();
                String egyseg2 = (adatok.get(0).get("egyseg2") != null) ? adatok.get(0).get("egyseg2").toString() : null;
                List<String> comboList = new ArrayList<>();
                if (egyseg != null && !egyseg.isEmpty()) {
                    comboList.add(egyseg);
                }
                if (egyseg2 != null && !egyseg2.isEmpty()) {
                    comboList.add(egyseg2);
                }
                String[] comboItems = comboList.toArray(new String[0]);

                // Az új sort a modellben a legutolsó indexre adjuk hozzá
                int newRowIndex = ujTermekekModel.getRowCount() - 1;
                rowComboItems.put(newRowIndex, comboItems);
                // Az "UjTermekek" esetén a mentett sort a " | " karakter mentén bontjuk fel.
                
                // Mivel az archiválás csak 7 oszlopot tartalmaz, pótoljuk a törlés ikonját.
                Object[] row = new Object[8];
                System.arraycopy(rowValues, 0, row, 0, rowValues.length);
                row[7] = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
                ujTermekekModel.addRow(row);
            } else if (component.equals("Beszállító ComboBox")) {
                String[] comboItems = data.split(" \\| ");
                for (String item : comboItems) {
                    beszalitto.setSelectedItem(item);
                }
            }
            // További komponensek esetén bővíthető...
        }

        // UI frissítése
        this.repaint();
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
                Arrays.asList("beszallito", "datum", "termekNev", "egyseg", "mennyiseg", "netto_ar", "brutto_ar", "ossz_netto", "ossz_brutto"),
                "WHERE Tid='" + id + "' AND tipus = '1' ORDER by id ASC"
        );

        // Feldolgozzuk a rekordokat
        int a = 0;
        for (Map<String, Object> rekord : archivRekordok) {
            if (a == 0) {
                //String beszallito = rekord.get("beszallito").toString();
                beszalitto.setSelectedItem(rekord.get("beszallito").toString());
                ((JComponent) getGlassPane()).setVisible(false);
                //beszalitto.setSelectedItem(beszalitto.getSelectedItem());
                Datum.setText(rekord.get("datum").toString());
                a++;
            }
            String termekNev = (rekord.get("termekNev") != null) ? rekord.get("termekNev").toString() : "";
            String egyseg = (rekord.get("egyseg") != null) ? rekord.get("egyseg").toString() : "";
            String mennyiseg = (rekord.get("mennyiseg") != null) ? rekord.get("mennyiseg").toString() : "";
            String netto_ar = (rekord.get("netto_ar") != null) ? rekord.get("netto_ar").toString() : "";
            String brutto_ar = (rekord.get("brutto_ar") != null) ? rekord.get("brutto_ar").toString() : "";
            String ossz_netto = (rekord.get("brutto_ar") != null) ? rekord.get("brutto_ar").toString() : "";
            String ossz_brutto = (rekord.get("brutto_ar") != null) ? rekord.get("brutto_ar").toString() : "";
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
            String[] comboItems = comboList.toArray(new String[0]);

            // Mivel az archiválás csak 7 oszlopot tartalmaz, pótoljuk a törlés ikonját.
            Object[] row = new Object[8];
            row[0] = termekNev;
            row[1] = egyseg;
            row[2] = netto_ar;
            row[3] = brutto_ar;
            row[4] = mennyiseg;
            row[5] = ossz_netto;
            row[6] = ossz_brutto;
             
            //System.arraycopy(rowValues, 0, row, 0, rowValues.length);
            row[7] = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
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
                for (int j = 0; j < 7; j++) {
                    sb.append(model.getValueAt(i, j));
                    if (j < 6) {
                        sb.append(" | ");
                    }
                }
                String rowData = sb.toString();
                // Beszúrjuk az archív rekordot
                String insertSql = "INSERT INTO archivBe (nev, component, data) VALUES (?, ?, ?)";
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
            int comboCount = beszalitto.getItemCount();
            for (int i = 0; i < comboCount; i++) {
                comboData.append(beszalitto.getItemAt(i));
                if (i < comboCount - 1) {
                    comboData.append(" | ");
                }
            }
            String insertComboSql = "INSERT INTO archivBe (nev, component, data) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertComboSql)) {
                ps.setString(1, archiveName);
                ps.setString(2, "Beszállító ComboBox");
                ps.setString(3, comboData.toString());
                ps.executeUpdate();
            }
            catch (SQLException rollbackEx) {
                logger.log(Level.SEVERE, "Hiba történt a beírás során", rollbackEx);
            }
            //ArchivBetolt.setVisible(true);
            FoAblak.AblakFrissit("BeszallitoKivalasztas",1);
            FoAblak.AblakFrissit("AcrhivKivalasztoBe");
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
        String termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev = '" + termekNev + "'");
        String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev = '" + beszalitto.getSelectedItem() + "'");

        // Ellenőrizzük, hogy a termék már szerepel-e a UjTermekek táblában
        for (int a = 0; a < UjTermekek.getRowCount(); a++) {
            if (UjTermekek.getValueAt(a, 0).equals(termekNev)) {
                FoAblak.Informacio("Ez a termék már szerepel a táblázatban!");
                return;
            }
        }



        
        List<Map<String, Object>> termek_arak = FoAblak.mysql.lekerAdatok("termek_arak", Arrays.asList("netto_ar", "brutto_ar"), "WHERE termekid = '" + termekId + "' AND besz_id='" + besz_id + "'");
        
        String nettoAr = "";
        String bruttoAr = "";

        if (termek_arak != null && !termek_arak.isEmpty()) {
            Map<String, Object> firstRow = termek_arak.get(0);
            if (firstRow != null) {
                Object nettoObj = firstRow.get("netto_ar");
                Object bruttoObj = firstRow.get("brutto_ar");
                nettoAr = (nettoObj != null) ? nettoObj.toString() : "";
                bruttoAr = (bruttoObj != null) ? bruttoObj.toString() : "";
            }
        }
        // Hozzáadjuk az új sort a táblázat modelljéhez
        DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
        ImageIcon icon = new ImageIcon(getClass().getResource("/Kepek/torol.png"));
        List<Map<String, Object>> adatok = FoAblak.mysql.lekerAdatok("termekek", Arrays.asList("egyseg", "egyseg2"), "WHERE id = '" + termekId + "'");
        String egyseg = adatok.get(0).get("egyseg").toString();
        String egyseg2 = (adatok.get(0).get("egyseg2") != null) ? adatok.get(0).get("egyseg2").toString() : null;
        model.addRow(new Object[]{
            termekNev,
            egyseg,
            nettoAr,
            bruttoAr,
            "0.0",
            "0.0 Ft",
            "0.0 Ft",
            icon
        });
        // Lekérjük az adatokat a mysql osztály lekerAdatok metódusával
        
            
        
        
        List<String> comboList = new ArrayList<>();
        if (egyseg != null && !egyseg.isEmpty()) {
            comboList.add(egyseg);
        }
        if (egyseg2 != null && !egyseg2.isEmpty()) {
            comboList.add(egyseg2);
        }
        String[] comboItems = comboList.toArray(new String[0]);

        // Az új sort a modellben a legutolsó indexre adjuk hozzá
        int newRowIndex = model.getRowCount() - 1;
        rowComboItems.put(newRowIndex, comboItems);
    }

    
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        DockingManager.registerDockable(this);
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
    private javax.swing.JLabel SzamoloGepBtn;
    private javax.swing.JTable TermekLista;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    private javax.swing.JLabel Text4;
    private javax.swing.JLabel Text5;
    private javax.swing.JTable UjTermekek;
    private javax.swing.JPanel balPanel;
    public javax.swing.JComboBox beszalitto;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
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
