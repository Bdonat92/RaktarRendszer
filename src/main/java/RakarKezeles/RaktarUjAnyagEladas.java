package RakarKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import FoSzal.TorlesBelso;
import MunkaKezeles.UjMunka;
import TermekKezeles.UjTermek;
import java.awt.Component;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.Timer;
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
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.flexdock.docking.DockingManager;

public class RaktarUjAnyagEladas extends javax.swing.JInternalFrame {
    int szerkesztes = 0;
    private static final Logger logger = Logger.getLogger(RaktarUjAnyagEladas.class.getName());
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
    Calendar DatumF = Calendar.getInstance();
    SimpleDateFormat Atalakit = new SimpleDateFormat("yyyy-MM-dd");
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;

    
    int frissit = 0;
    String munka = "";
    String munkanev = "";
    private Timer longPressTimer;
    private boolean longPressTriggered = false;
    public MunkaKivalasztas MunkaAblak = null;
    String archivNev = "";
    private Map<Integer, String[]> rowComboItems = new HashMap<>();
    private Set<Integer> coloredRows = new HashSet<>();
 
    public RaktarUjAnyagEladas(KezeloFelulet ablak, boolean szerkesztes)  {
        FoAblak = ablak;
        initComponents();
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
        
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_split_vertical.png")));
        Datum.hide();
        MaiDatumTxt.setText("- " + Atalakit.format(DatumF.getTime()));
        UjTermekek.setAutoResizeMode(4);
        UjTermekek.getColumnModel().getColumn(0).setPreferredWidth(80);
        UjTermekek.getColumnModel().getColumn(1).setPreferredWidth(50);
        UjTermekek.getColumnModel().getColumn(2).setPreferredWidth(50);
        UjTermekek.getColumnModel().getColumn(3).setPreferredWidth(50);
        UjTermekek.getColumnModel().getColumn(4).setPreferredWidth(50);
        Beill();
        Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,true);
        Funkciok.TermekListaLeker(FoAblak, TermekLista, "0",4, null);
        KatFa.addTreeSelectionListener(new TreeSelectionListener() {

            public void valueChanged(TreeSelectionEvent e) {
                if(frissit == 1) {
                    frissit = 0;
                }
                else if(KatFa.getSelectionPaths() != null) {
                    TreePath selectedPath = e.getPath();
                    DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) selectedPath.getLastPathComponent();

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
                    Funkciok.TermekListaLeker(FoAblak, TermekLista, KatIdFeltet,4, null);
                    TermekLista.updateUI();
                }
            }
        });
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
                           model.getValueAt(row, 0).toString() + "!;Borota KFT!;" + model.getValueAt(row, 2).toString().replaceAll(",", ".") + "!;" + model.getValueAt(row, 1),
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
    
    
    private void TermekHozzaadas() {
        int selectedRow = TermekLista.getSelectedRow();
        if (selectedRow < 0) return;

        String termekNev = TermekLista.getValueAt(selectedRow, 0).toString();
        String termekId = FoAblak.mysql.Leker("termekek", "id", "WHERE nev = '" + termekNev + "'");
        String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev = 'Borota KFT'");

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

    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            frissit = 1;
        }
        else if(Tipus == 2) {
            frissit = 1;
            Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,true);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        Datum_mai = new javax.swing.JCheckBox();
        MaiDatumTxt = new javax.swing.JLabel();
        ujMunkaBtn = new javax.swing.JButton();
        ujTermekBtn = new javax.swing.JButton();
        Datum = new javax.swing.JTextField();
        MentesBtn = new javax.swing.JButton();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        NyomtatasBtn = new javax.swing.JButton();
        SzamoloGepBtn = new javax.swing.JLabel();
        jSplitPane1 = new javax.swing.JSplitPane();
        jPanel3 = new javax.swing.JPanel();
        jScrollPane3 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree();
        Text6 = new javax.swing.JLabel();
        jSplitPane2 = new javax.swing.JSplitPane();
        jPanel5 = new javax.swing.JPanel();
        Text8 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        TermekLista = new javax.swing.JTable();
        jPanel2 = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        UjTermekek = new javax.swing.JTable();
        Text4 = new javax.swing.JLabel();
        MunkaMegnevezes = new javax.swing.JLabel();
        NyomtatasBtn1 = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Raktár - Új anyag kivitel");
        setName("RaktarUjAnyagKi"); // NOI18N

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

        ujMunkaBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        ujMunkaBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        ujMunkaBtn.setText("Új munka");
        ujMunkaBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujMunkaBtnActionPerformed(evt);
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

        jSeparator1.setPreferredSize(new java.awt.Dimension(50, 9));

        NyomtatasBtn.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        NyomtatasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        NyomtatasBtn.setText("Archíválás");
        NyomtatasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NyomtatasBtnActionPerformed(evt);
            }
        });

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

        KatFa.setBorder(null);
        KatFa.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        KatFa.setRowHeight(25);
        jScrollPane3.setViewportView(KatFa);

        Text6.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Text6.setForeground(new java.awt.Color(51, 51, 51));
        Text6.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/find.png"))); // NOI18N
        Text6.setText("Termék keresés");

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text6)
                .addContainerGap(144, Short.MAX_VALUE))
            .addComponent(jScrollPane3, javax.swing.GroupLayout.Alignment.TRAILING)
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text6)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 442, Short.MAX_VALUE))
        );

        jSplitPane1.setLeftComponent(jPanel3);

        jSplitPane2.setDividerSize(20);
        jSplitPane2.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);

        Text8.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Text8.setForeground(new java.awt.Color(51, 51, 51));
        Text8.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        Text8.setText("Termékek");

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

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text8)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 700, Short.MAX_VALUE)
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text8)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 363, Short.MAX_VALUE))
        );

        jSplitPane2.setLeftComponent(jPanel5);

        jScrollPane1.setBorder(null);

        UjTermekek.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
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
                false, true, true, true, true, true, true, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        UjTermekek.setRowHeight(35);
        UjTermekek.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                UjTermekekMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(UjTermekek);

        Text4.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        Text4.setForeground(new java.awt.Color(51, 51, 51));
        Text4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Delivery.png"))); // NOI18N
        Text4.setText("Kiírt anyagok");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text4)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 700, Short.MAX_VALUE)
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 31, Short.MAX_VALUE))
        );

        jSplitPane2.setRightComponent(jPanel2);

        jSplitPane1.setRightComponent(jSplitPane2);

        MunkaMegnevezes.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        MunkaMegnevezes.setText("Anyag kiírás: ");

        NyomtatasBtn1.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        NyomtatasBtn1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/22.png"))); // NOI18N
        NyomtatasBtn1.setText("PDF generálás");
        NyomtatasBtn1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NyomtatasBtn1ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jSplitPane1)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(ujMunkaBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(ujTermekBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(MunkaMegnevezes)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(Text2)
                                .addGap(18, 18, 18)
                                .addComponent(jLabel1)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(Datum_mai)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(MaiDatumTxt)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(Datum, javax.swing.GroupLayout.PREFERRED_SIZE, 106, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(SzamoloGepBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn)))
                        .addContainerGap())
                    .addComponent(jSeparator1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(NyomtatasBtn1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(NyomtatasBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesBtn)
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
                        .addComponent(ujMunkaBtn)
                        .addComponent(ujTermekBtn)
                        .addComponent(MunkaMegnevezes)
                        .addComponent(jLabel1)
                        .addComponent(Datum_mai)
                        .addComponent(MaiDatumTxt)
                        .addComponent(Datum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(Text2))
                    .addComponent(SzamoloGepBtn))
                .addGap(13, 13, 13)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSplitPane1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(MentesBtn)
                    .addComponent(NyomtatasBtn)
                    .addComponent(NyomtatasBtn1))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void ujMunkaBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujMunkaBtnActionPerformed
        UjMunka UjMunka = new UjMunka(FoAblak);
        UjMunka.show();
    }//GEN-LAST:event_ujMunkaBtnActionPerformed

    private void ujTermekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujTermekBtnActionPerformed
        UjTermek UjTermekHozzaad = new UjTermek(FoAblak);
        UjTermekHozzaad.show();
    }//GEN-LAST:event_ujTermekBtnActionPerformed

    private void Datum_maiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_Datum_maiActionPerformed
        if(!Datum_mai.isSelected()) {
            Datum.setVisible(true);
            Naptar naptar = new Naptar(FoAblak,Datum);
            naptar.setVisible(true);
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
            Datum.setVisible(false);
            this.repaint();
        }
    }//GEN-LAST:event_Datum_maiActionPerformed

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        Mentes(0);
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

    private void NyomtatasBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NyomtatasBtnActionPerformed
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String maiDatum = sdf.format(new Date());
        // Feltételezzük, hogy a 'munkanev' változó tartalmazza a kiválasztott munka nevét
        String archiveName = "Archiv_" + munkanev + "_" + maiDatum;
        ArchivNevBekeres ablak = new ArchivNevBekeres(4, archiveName, FoAblak, this);
        ablak.setVisible(true);
        DockingManager.registerDockable(ablak);
    }//GEN-LAST:event_NyomtatasBtnActionPerformed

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

    private void TermekListaMouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TermekListaMouseReleased
        if (longPressTimer != null && longPressTimer.isRunning()) {
            longPressTimer.stop();
        }
        if (evt.getClickCount() == 2 && !longPressTriggered && TermekLista.getSelectedRow() > -1) {
            TermekHozzaadas();
        }
    }//GEN-LAST:event_TermekListaMouseReleased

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

    private void NyomtatasBtn1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NyomtatasBtn1ActionPerformed
        // Példa: a "temp" könyvtár az outputDirectory (lehet akár a one_drive/temp mappa, hasonlóan az eredeti AnyagEladasPDF esetében)
        String outputDirectory = FoAblak.one_drive + "temp";
        new ArajanlatPDF(UjTermekek, outputDirectory);

    }//GEN-LAST:event_NyomtatasBtn1ActionPerformed
    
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

    
    
    public void Mentes(int nyomtat) {
        Connection conn = null;
        // Készítünk egy mély másolatot az UjTermekek táblázat modelljéről
        DefaultTableModel originalModel = new DefaultTableModel();
        DefaultTableModel currentModel = (DefaultTableModel) UjTermekek.getModel();
        // Másoljuk a column neveket is
        for (int col = 0; col < currentModel.getColumnCount(); col++) {
            originalModel.addColumn(currentModel.getColumnName(col));
        }
        // Másoljuk a sorokat
        for (int i = 0; i < currentModel.getRowCount(); i++) {
            Vector row = (Vector) ((Vector) currentModel.getDataVector().get(i)).clone();
            originalModel.addRow(row);
        }

        // Első lépés: érvényesítjük a mennyiség oszlop (index 3) értékeit:
        for (int b = 0; b < currentModel.getRowCount(); ) {
            String cell = currentModel.getValueAt(b, 4).toString().trim().replaceAll(",", ".");
            if (cell.isEmpty()) {
                // Ha üres, akkor 0-t állítunk be
                currentModel.setValueAt("0", b, 4);
            } else {
                try {
                    Funkciok.SzovegDoublera(cell);
                } catch (NumberFormatException ex) {
                    // Ha a cella nem konvertálható double-é (pl. betűk vannak benne), akkor töröljük ezt a sort
                    FoAblak.InfoPanel("Törölve lett egy sor, mert nem kezelhető érték volt benne: " + currentModel.getValueAt(b, 0));
                    currentModel.removeRow(b);
                    
                    continue; // a sor eltávolítása miatt ne növeljük b értékét
                }
            }
            b++;
        }
        if(szerkesztes != 0) {
            List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                    "raktar_tortenet",
                    Arrays.asList("termekNev", "beszallito", "egyseg", "mennyiseg", "elotteLeltar"),
                    "WHERE Tid = '"+szerkesztes+"' AND tipus='2'"
            );
            
            
            // Feldolgozzuk a rekordokat
            int i = 0;
            for (Map<String, Object> rekord : archivRekordok) {
                try {
                    // 1. Kapcsolat és tranzakció indítása
                    conn = FoAblak.mysql.getConnection();
                    conn.setAutoCommit(false);
                    String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='Borota KFT'");
                    if(besz_id == null || besz_id.equals("")) {
                        besz_id = "1";
                    }
                    /*if(FoAblak.mysql.LekerSzam("leltar", "WHERE termek_nev = '"+rekord.get("termekNev").toString()+"' AND beszallito = '"+besz_id+"'") < 1) {
                        besz_id = FoAblak.mysql.Leker("leltar", "beszallito", "WHERE termek_nev = '"+rekord.get("termekNev").toString()+"'");
                    }*/
                    double elotteLeltarValue = 0.0;
                    boolean leltarRecordExists = false;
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
                    if(!leltarRecordExists) {
                            String insertLeltarSql = "INSERT INTO leltar (termek_nev, mennyiseg, beszallito) VALUES (?, ?, ?)";
                        try (PreparedStatement psInsert = conn.prepareStatement(insertLeltarSql)) {
                            psInsert.setString(1, rekord.get("termekNev").toString());
                            psInsert.setDouble(2, ujKeszlet);
                            psInsert.setString(3, besz_id);
                            psInsert.executeUpdate();

                        }
                    }
                    else {
                        String updateLeltarSql = "UPDATE leltar SET mennyiseg = ? WHERE termek_nev = ? AND beszallito = ?";
                        try (PreparedStatement psUpdate = conn.prepareStatement(updateLeltarSql)) {
                            psUpdate.setDouble(1, ujKeszlet);
                            psUpdate.setString(2, rekord.get("termekNev").toString());
                            psUpdate.setString(3, besz_id);
                            psUpdate.executeUpdate();
                        }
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
                    logger.log(Level.SEVERE, "Hiba a kimenő anyagok mentése során", ex);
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
            FoAblak.mysql.AdatTorol("raktar_tortenet", "WHERE Tid = '"+szerkesztes+"' AND tipus='2'");
        }

        try {
            // Beszerzünk egy adatbázis kapcsolatot és tranzakciós módba állítjuk
            conn = FoAblak.mysql.getConnection();
            conn.setAutoCommit(false);

            // 1. Lépés: Dátum meghatározása
            String datum = Atalakit.format(DatumF.getTime());
            if (!Datum_mai.isSelected()) {
                datum = Datum.getText();
            }

            // 2. Lépés: Alapadatok lekérése a munkák és beállítások táblából
            String general = "";
            {
                String sql = "SELECT general FROM munkak WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, munka);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            general = rs.getString("general");
                        }
                    }
                }
            }
            String munkamappa = "";
            {
                String sql = "SELECT mappa_nev FROM munkak WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, munka);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            munkamappa = rs.getString("mappa_nev");
                        }
                    }
                }
            }
            String generalMappa = "";
            {
                String sql = "SELECT mappa_nev FROM general_kivitelezok WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, general);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            generalMappa = rs.getString("mappa_nev");
                        }
                    }
                }
            }
            String mappa = generalMappa + "/" + munkamappa + "/";
            String afa = "";
            {
                String sql = "SELECT ertek FROM beallitasok WHERE megnevezes = 'Afa'";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            afa = rs.getString("ertek");
                        }
                    }
                }
            }

            // 3. Lépés: A szállító mappa ellenőrzése, létrehozása ha szükséges
            File Szallitomappa = new File("//Borota1/Google Drive/Documents/Elnyert_munkák/" + mappa + "Szállítólevelek");
            if (!Szallitomappa.exists()) {
                Szallitomappa.mkdirs();
            }

            // 4. Lépés: Tid meghatározása
            String Tid = "1";
            {
                String sql = "SELECT Tid FROM raktar_tortenet WHERE tipus='4' ORDER BY Tid DESC LIMIT 0,1";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Tid = String.valueOf(rs.getInt("Tid") + 1);
                    }
                }
            }

            // 5. Lépés: A UjTermekek táblázat sorainak feldolgozása
            for (int b = 0; b < currentModel.getRowCount(); b++) {
                String termekNev = currentModel.getValueAt(b, 0).toString();
                String egyseg = currentModel.getValueAt(b, 1).toString();
                double kivon = Funkciok.SzovegDoublera(currentModel.getValueAt(b, 4).toString().replaceAll(",", "."));
                
                // Új rész: Ha a kiválasztott egység nem egyezik az alapértelmezettel,
                // akkor átszámoljuk a beírt mennyiséget az átváltó segítségével.
                double birtMennyiseg = kivon;
                String defaultUnit = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev = '" + termekNev + "'");
                if (!egyseg.equals(defaultUnit)) {
                    String atvaltoStr = FoAblak.mysql.Leker("termekek", "atvalto", "WHERE nev = '" + termekNev + "'");
                    double atvalto = 1.0;
                    try {
                        atvalto = Funkciok.SzovegDoublera(atvaltoStr);
                    } catch (Exception ex) {
                        // Hibakezelés: ha a konverzió sikertelen, az érték marad 1.0
                    }
                    // A mysql-ben a leltár az alapértelmezett egységben van tárolva,
                    // így a kisebb egységből (egyseg2) a mennyiséget az átváltóval szorozva kapjuk meg
                    // a megfelelő értéket az alapértelmezett egységre.
                    kivon = kivon / atvalto;
                }
                
                // ... folytatódik a sorok feldolgozása, pl. a leltári adatok lekérése, 
                // a raktár_tortenet rekord beszúrása, stb.
                // Lekérdezzük a leltári adatokat a termékhez (beszállító és aktuális készlet)
                String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='Borota KFT'");  // alapértelmezett érték
                double leltarMenny = 0;
                String leltarId = "";
                {
                    String sql = "SELECT id, beszallito, mennyiseg FROM leltar WHERE termek_nev = ? LIMIT 1";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setString(1, termekNev);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                besz_id = rs.getString("beszallito");
                                leltarMenny = rs.getDouble("mennyiseg");
                                leltarId = rs.getString("id");
                            }
                        }
                    }
                }
                // Ha nincs leltári rekord, akkor beszúrjuk
                if (leltarId.isEmpty()) {
                    String insertSql = "INSERT INTO leltar(termek_nev, mennyiseg, beszallito) VALUES(?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, termekNev);
                        ps.setDouble(2, 0.0); // Kezdeti készlet 0
                        ps.setInt(3, Integer.parseInt(besz_id));      // Alapértelmezett beszállító id
                        ps.executeUpdate();
                        try (ResultSet rs = ps.getGeneratedKeys()) {
                            if (rs.next()) {
                                leltarId = rs.getString(1);
                                leltarMenny = 0.0;
                            }
                        }
                    }
                }

                // Lekérdezzük a termék áradatait
                String brutto_ar = currentModel.getValueAt(b, 3).toString();
                String netto_ar = currentModel.getValueAt(b, 2).toString();
                
                // Ha nincs megadva ár, akkor 0.0 értéket használunk
                double nettoValue = (netto_ar == null || netto_ar.trim().isEmpty()) ? 0.0 : Funkciok.SzovegDoublera(netto_ar.replaceAll(",", "."));
                double bruttoValue = (brutto_ar == null || brutto_ar.trim().isEmpty()) ? 0.0 : Funkciok.SzovegDoublera(brutto_ar.replaceAll(",", "."));

                double ossz_netto = nettoValue * kivon;
                double ossz_brutto = bruttoValue * kivon;

                // Lekérdezzük a beszállító nevét
                String beszallitonev = "Borota KFT";

                // 6. Lépés: Beszúrjuk a raktár történelem rekordot (UjRaktarTortenetKi)
                {
                    String sql = "INSERT INTO raktar_tortenet(Tid, beszallito, datum, termekNev, egyseg, mennyiseg, netto_ar, brutto_ar, ossz_netto, ossz_brutto, elotteLeltar, afa, munka, szall_kolt, tipus, feltolto) " +
                                 "VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '0', '4', ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setString(1, Tid);
                        ps.setString(2, beszallitonev);
                        ps.setString(3, datum);
                        ps.setString(4, termekNev);
                        ps.setString(5, egyseg);
                        ps.setString(6, String.valueOf(birtMennyiseg));
                        ps.setString(7, String.valueOf(nettoValue));
                        ps.setString(8, String.valueOf(bruttoValue));
                        ps.setDouble(9, ossz_netto);
                        ps.setDouble(10, ossz_brutto);
                        ps.setString(11, String.valueOf(leltarMenny));
                        ps.setString(12, afa);
                        ps.setString(13, munka);
                        ps.setString(14, FoAblak.ValtoAblak.getName());
                        ps.executeUpdate();
                    }
                }


                // 8. Lépés: Frissítjük a leltár táblát – csökkentjük a készletet
                if (!leltarId.isEmpty()) {
                    String updateSql = "UPDATE leltar SET mennyiseg = ? WHERE id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                        BigDecimal newLeltarMenny = BigDecimal.valueOf(leltarMenny).subtract(BigDecimal.valueOf(kivon));
                        ps.setString(1, newLeltarMenny.toString());
                        ps.setString(2, leltarId);
                        ps.executeUpdate();
                    }
                }
            } // for vége

            // 9. Lépés: Ha minden lépés sikeres, commitoljuk a tranzakciót
            if (!archivNev.isEmpty()) {
                FoAblak.mysql.AdatTorol("archivEladas", "WHERE nev='" + archivNev + "'");
                archivNev = "";
            }
            conn.commit();
            DefaultTableModel clearedModel = (DefaultTableModel) UjTermekek.getModel();
            clearedModel.setRowCount(0);
            FoAblak.InfoPanel("Az anyag kivitel sikeresen mentve!");
            FoAblak.AblakFrissit("RaktarLeltar", 2);
            FoAblak.AblakFrissit("RaktarAdatlapok");
            FoAblak.AblakFrissit("VevoAdatlap", 2);
            //FoAblak.AblakFrissit("MunkaAdatlap", 1);
        } catch (Exception ex) {
            // Hiba esetén rollback
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    logger.log(Level.SEVERE, "Hiba történt", rollbackEx);
                }
            }
            // Visszaállítjuk a táblázatot az eredeti modellre
            UjTermekek.setModel(originalModel);
            FoAblak.InfoPanel("Hiba történt a mentés során, a változtatások vissza lettek vonva.");
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, null, ex);
        } finally {
            // Visszaállítjuk az autocommit állapotot és lezárjuk a kapcsolatot
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Hiba történt", e);
                }
            }
        }
    }

    public void RaktarTortenet(int id) {
        jPanel5.setVisible(false);
        // Az UjTermekek táblázat ürítése
        DefaultTableModel ujTermekekModel = (DefaultTableModel) UjTermekek.getModel();
        ujTermekekModel.setRowCount(0);
        //ujTermekekModel.
        // Lekérjük az archív rekordokat az "archivBe" táblából
        List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet",
                Arrays.asList("munka", "datum", "termekNev", "egyseg", "mennyiseg"),
                "WHERE Tid='" + id + "' AND tipus = '2' ORDER by id ASC"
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
            String[] comboItems = comboList.toArray(new String[0]);

            // Mivel az archiválás csak 7 oszlopot tartalmaz, pótoljuk a törlés ikonját.
            Object[] row = new Object[5];
            row[0] = termekNev;
            row[1] = egyseg;
            row[2] = FoAblak.mysql.Leker("leltar", "SUM(mennyiseg)", "WHERE termek_nev = '" + termekNev + "'");
            row[3] = mennyiseg;
             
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

    public void ArchivMentes(String archiveName) {
        Connection conn = null;
        try {
            conn = FoAblak.mysql.getConnection();
            conn.setAutoCommit(false);

            // Archiváljuk az UjTermekek táblázat sorait
            DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
            for (int i = 0; i < model.getRowCount(); i++) {
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < 7; j++) {
                    sb.append(model.getValueAt(i, j));
                    if (j < 6) {
                        sb.append(" | ");
                    }
                }
                String rowData = sb.toString();
                String insertSql = "INSERT INTO archivEladas (nev, component, data) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, archiveName);
                    ps.setString(2, "UjTermekekKi");
                    ps.setString(3, rowData);
                    ps.executeUpdate();
                }
            }

            // Új sor beszúrása, ami kizárólag a munka id-t tartalmazza
            String insertMunkaIdSql = "INSERT INTO archivEladas (nev, component, data) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertMunkaIdSql)) {
                ps.setString(1, archiveName);
                ps.setString(2, "MunkaID");
                ps.setString(3, String.valueOf(munka)); // A 'munka' változó értéke
                ps.executeUpdate();
            }

            conn.commit();
            FoAblak.InfoPanel("Az archív mentés sikeres!");
            FoAblak.AblakFrissit("VevoAdatlap", 1);
            FoAblak.AblakFrissit("MunkaKivalasztas", 1);
        } catch (Exception ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Rollback hiba", e);
                }
            }
            FoAblak.InfoPanel("Hiba történt az archív mentés során, vissza lett vonva a változtatások!");
            logger.log(Level.SEVERE, "ArchiKiMentes hiba", ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException se) {
                    logger.log(Level.SEVERE, "Kapcsolat lezárása hiba", se);
                }
            }
        }
    }

    public void ArchiKiBetoltes(String archiveName) {
       // Az UjTermekek táblázat törlése, mielőtt betöltenénk az adatok archiválásakor eltárolt sorait
       archivNev = archiveName;
       DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
       model.setRowCount(0);

       // Az archiKi táblából betöltjük a mentett rekordokat
       List<Map<String, Object>> archivRekordok = FoAblak.mysql.lekerAdatok(
               "archivEladas",
               Arrays.asList("component", "data", "archived_at"),
               "WHERE nev='" + archiveName + "' ORDER BY archived_at DESC"
       );

       // Változó a munka id tárolásához, ha szükséges
       int mentettMunkaId = -1;

       for (Map<String, Object> rekord : archivRekordok) {
           String component = (rekord.get("component") != null) ? rekord.get("component").toString() : "";
           String data = (rekord.get("data") != null) ? rekord.get("data").toString() : "";

           if (component.equals("MunkaID")) {
               // A mentett munka id beolvasása
               mentettMunkaId = Funkciok.SzovegSzamma(data);
               munka = mentettMunkaId + "";
               munkanev = FoAblak.mysql.Leker("vevok", "nev", "WHERE id='"+munka+"'");
               MunkaMegnevezes.setText(MunkaMegnevezes.getText() + munkanev);
           }
           else if (component.equals("UjTermekekKi")) {
               // Az adatok " | " karakter mentén lettek mentve
               String[] rowValues = data.split(" \\| ");
               List<Map<String, Object>> egysegadatok = FoAblak.mysql.lekerAdatok("termekek", Arrays.asList("egyseg", "egyseg2"), "WHERE nev='"+rowValues[0]+"'");
            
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

               // Az új táblázat 5 oszlopos: az első 4 oszlopot töltjük be, 
               // az 5. oszlopban pedig a törlés ikonját pótoljuk
               Object[] row = new Object[8];
               System.arraycopy(rowValues, 0, row, 0, Math.min(7, rowValues.length));
               row[7] = new ImageIcon(getClass().getResource("/Kepek/torol.png"));
               model.addRow(row);
               int newRowIndex = model.getRowCount() - 1;
               rowComboItems.put(newRowIndex, comboItems);
           }
       }
       this.repaint();

       // Ha szükséges, itt használhatod a mentettMunkaId értékét
       // például FoAblak.InfoPanel("A mentett munka id: " + mentettMunkaId);
   }


    /*
    public void Mentes(int nyomtat) {
        //String fajlEleres = null;
        WriteXLSX Fajlba = null;
        String datum = Atalakit.format(DatumF.getTime());
        if(!Datum_mai.isSelected()) {
            datum = Datum.getText();
        }

        String munkacime = FoAblak.mysql.Leker("munkak", "munkacime", "WHERE id='"+munka+"'");
        String general = FoAblak.mysql.Leker("munkak", "general", "WHERE id='"+munka+"'");
        String mappa = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='"+general+"'") + "/" + FoAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='"+munka+"'")+"/";
        String afa = FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'");
        File Szallitomappa = new File("//Borota1/Google Drive/Documents/Elnyert_munkák/" + mappa + "Szállítólevelek");
        if (Szallitomappa.exists() == false) {
            Szallitomappa.mkdirs();
        }
        int ellenor = 0;
        for(int b = 0; b < UjTermekek.getRowCount(); b++) {
            if(Funkciok.SzovegDoublera(UjTermekek.getValueAt(b, 2).toString()) < Funkciok.SzovegDoublera(UjTermekek.getValueAt(b, 3).toString())) {
                ellenor = 1;
                break;
            }
        }
        if(ellenor == 1) {
            FoAblak.InfoPanel("Sikertelen - A kivitt anyag több mint amennyi a raktárban van!");
        }
        else if(munka.isEmpty()) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzárendelt munka!");
        }
        else {
            String Tid = "1";
            if(FoAblak.mysql.LekerSzam("raktar_tortenet", "WHERE tipus='2'") > 0) {
                Tid = (Funkciok.SzovegSzamma(FoAblak.mysql.Leker("raktar_tortenet", "Tid", "WHERE tipus='2' ORDER by Tid DESC limit 0,1"))+1) + "";
            }
            String Uj = "";
            for(int b = 0; b < UjTermekek.getRowCount(); b++) {
                String besz_id = FoAblak.mysql.Leker("leltar", "beszallito", "WHERE termek_nev='"+UjTermekek.getValueAt(b, 0)+"' AND mennyiseg > 0");

                if(besz_id.equals("0")) {
                    besz_id = "1";
                }
                logger.info("WHERE nev='"+UjTermekek.getValueAt(b, 0)+"' AND besz_id='"+besz_id+"'");
                String brutto_ar = FoAblak.mysql.Leker("termekek", "brutto_ar", "WHERE nev='"+UjTermekek.getValueAt(b, 0)+"' AND besz_id='"+besz_id+"'");
                String netto_ar = FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+UjTermekek.getValueAt(b, 0)+"' AND besz_id='"+besz_id+"'");
                final String elotteLeltar = FoAblak.mysql.Leker("leltar", "mennyiseg", "WHERE termek_nev='"+UjTermekek.getValueAt(b, 0).toString()+"' AND beszallito='"+besz_id+"'");
                // Lekérjük a termékhez tartozó mennyiséget
                double szam = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("leltar", "mennyiseg", "WHERE termek_nev='"+UjTermekek.getValueAt(b, 0).toString()+"' AND beszallito='"+besz_id+"'"));
                // Összeadjuk a régi és új értéket
                double kivon = Funkciok.SzovegDoublera(UjTermekek.getValueAt(b, 3).toString().replaceAll(",", "."));
                int lefut = 0;
                if(szam < kivon) {
                    kivon = szam;
                    lefut = 1;
                }
                double ossz_netto = Funkciok.SzovegDoublera(netto_ar) * kivon;
                double ossz_brutto = Funkciok.SzovegDoublera(brutto_ar) * kivon;
                FoAblak.mysql.UjRaktarTortenetKi(Tid, FoAblak.mysql.Leker("beszallitok", "Nev", "WHERE id='"+besz_id+"'"), datum, UjTermekek.getValueAt(b, 0).toString(), UjTermekek.getValueAt(b, 1).toString(), kivon+"", netto_ar, brutto_ar, ossz_netto, ossz_brutto, elotteLeltar, afa, munka);
                //double UjErtek = (double) );
                UjTermekek.setValueAt((BigDecimal.valueOf(Funkciok.SzovegDoublera(UjTermekek.getValueAt(b, 2).toString()) - kivon)), b, 2);
                UjTermekek.setValueAt(Funkciok.SzovegDoublera(UjTermekek.getValueAt(b, 3).toString()) - kivon, b, 3);
                String id = FoAblak.mysql.Leker("leltar","id","WHERE termek_nev='"+UjTermekek.getValueAt(b, 0).toString()+"' AND beszallito='"+besz_id+"'");
                FoAblak.mysql.AdatAtir("leltar", "mennyiseg", BigDecimal.valueOf(szam - kivon) + "", "WHERE id='"+id+"'"); 
                
                if(b == 0 && lefut == 0) {
                    String Minta = "//Borota1/Google Drive/Documents/Minta dokumentumok/Szállítólevelek/Anyag_kivitel.xlsx";
                    Uj = ("//Borota1/Google Drive/Documents/Elnyert_munkák/" + mappa + "Szállítólevelek/RaktarKivitel-"+datum +".xlsx");
                    if((new File(Uj)).exists()) {
                        for(int a = 1; a < 10; a++) {
                            Uj = ("//Borota1/Google Drive/Documents/Elnyert_munkák/" + mappa + "Szállítólevelek/RaktarKivitel-"+datum +"("+a+").xlsx");
                            if(!(new File(Uj)).exists()) {
                                break;
                            }
                        }
                    }
                    Fajlba = new WriteXLSX(Minta,Uj);
                    
                    Fajlba.AdatAtir(1, 1, "Munka megnevezése: "+munkanev);
                    Fajlba.AdatAtir(1, 2, "Címe:"+munkacime);
                    
                    Fajlba.AdatAtir(1, 3, "Dátum:"+datum);
                    //Fajlba.AdatAtir(5,0,"Autó megnevezése: " + GepjarmuLista.getSelectedItem());  
                }
                if(Fajlba != null) {
                    Fajlba.AdatAtir(1 ,8+b, UjTermekek.getValueAt(b, 0).toString());
                    Fajlba.AdatAtir(2, 8+b, UjTermekek.getValueAt(b, 1).toString().replaceAll("<html>m<sup>2</sup></html>", "m2"));
                    Fajlba.AdatAtir(3, 8+b, (Funkciok.SzovegDoublera(UjTermekek.getValueAt(b, 3).toString())+kivon)+"");
                    Fajlba.AdatAtir(4, 8+b, "□");
                    Fajlba.AdatAtir(5, 8+b, "□");
                }
               if(lefut == 1) {
                    b = b - 1;
                }
               
            }
            Fajlba.Fajl.setPrintArea(0, 0, 8, 0, UjTermekek.getRowCount()+10);
            Fajlba.lezaras();

            if(nyomtat == 1) {
                try {
                    Desktop.getDesktop().print(new File(Uj));
                } catch (IOException ex) {
                    Logger.getLogger(RaktarUjAnyagKi.class.getName()).log(Level.SEVERE, null, ex);
                }

            }
                    
            FoAblak.InfoPanel("Az anyag kivitel sikeressen mentve!");
            FoAblak.AblakFrissit("RaktarLeltar",2);
            FoAblak.AblakFrissit("RaktarAdatlapok");
            FoAblak.AblakFrissit("MunkaAdatlap",3);
            FoAblak.AblakFrissit("MunkaAdatlap",1);
            
        }
    }*/
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER);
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
    public javax.swing.JLabel MunkaMegnevezes;
    private javax.swing.JButton NyomtatasBtn;
    private javax.swing.JButton NyomtatasBtn1;
    private javax.swing.JLabel SzamoloGepBtn;
    private javax.swing.JTable TermekLista;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text4;
    private javax.swing.JLabel Text6;
    private javax.swing.JLabel Text8;
    private javax.swing.JTable UjTermekek;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    public javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JSplitPane jSplitPane2;
    private javax.swing.JButton ujMunkaBtn;
    private javax.swing.JButton ujTermekBtn;
    // End of variables declaration//GEN-END:variables
}
