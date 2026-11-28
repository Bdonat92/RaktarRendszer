package TermekKezeles;
import ui.theme.AppTheme;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import MunkaKezeles.UjBeszallito;
import java.awt.Color;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.DriverManager;
import static java.sql.Types.NULL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

public class TermekSzerk extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(TermekSzerk.class.getName());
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
    String Feltetel = "";
    String TermekNev = "";
    Border EredetiBorder = null;
    Map<String, Object> termek = null;
    
    public TermekSzerk(KezeloFelulet ablak, String Termeknev)  {
        initComponents();
        TermekNev = Termeknev;
        setTitle("Termék szerkesztése: " + TermekNev);
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/application_edit.png")));
        this.setLocation(10, 30);
        FoAblak = ablak;
        KategoriaLista();
        
        nev.setText(Termeknev);
        List<Map<String, Object>> res = FoAblak.mysql.lekerAdatok(
        "termekek", 
        Arrays.asList("id", "egyseg", "egyseg2", "atvalto"), 
        "WHERE nev='" + TermekNev + "'"
        );
        if (!res.isEmpty()) {
            termek = res.get(0);
            String egyseg1Value = termek.get("egyseg") != null ? termek.get("egyseg").toString() : "";
            egyseg1.setSelectedItem(egyseg1Value);
            if (termek.get("egyseg2") == null || termek.get("egyseg2").toString().equals("null")) {
                Egyseg2P.setVisible(false);
            } else {
                String egyseg2Value = termek.get("egyseg2").toString();
                egyseg2.setSelectedItem(egyseg2Value);
                EgysegPanel();
                Arazas.setSelectedIndex(0);
                String atvaltoValue = termek.get("atvalto") != null ? termek.get("atvalto").toString() : "";
                atvalto.setText(atvaltoValue);
            }
        }
        BeszallitoLista();
        DefaultTableModel model = (DefaultTableModel) EgysegArak.getModel();
        model.addTableModelListener(new TableModelListener() {
            public void tableChanged(TableModelEvent e) {
                if(TablaValt == 1) {
                    TablaValt = 0;
                }
                else {
                    if(EgysegArak.getSelectedColumn() == 1) {
                        String MezoErtek = EgysegArak.getValueAt(EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()).toString();
                        double netto = Funkciok.SzovegDoublera(MezoErtek.replaceAll(" Ft", "").replaceAll(",", "."));
                        double brutto = netto * (1+(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))/100));
                        //logger.info((1+(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))/100)));
                        brutto = FoAblak.tizedesjegyD(brutto);
                        if(MezoErtek.length() >= 2) {
                            if(!MezoErtek.substring(MezoErtek.length()-2,MezoErtek.length()).equals("Ft"))
                            {
                                MezoErtek = (MezoErtek + " Ft");  
                            }     
                        }
                        else {
                            MezoErtek = (MezoErtek + " Ft"); 
                        }
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(MezoErtek, EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn());
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(brutto + " Ft", EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()+1);
                        //Oradij.setText(Oradij.getText() + " Ft");  
                    }
                    if(EgysegArak.getSelectedColumn() == 2) {
                        String MezoErtek = EgysegArak.getValueAt(EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()).toString();
                        double brutto = Funkciok.SzovegDoublera(MezoErtek.replaceAll(" Ft", ""));
                        double netto = brutto / (1+(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))/100));
                        //logger.info((1+(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))/100)));
                        netto = FoAblak.tizedesjegyD(netto);
                        if(MezoErtek.length() >= 2) {
                            if(!MezoErtek.substring(MezoErtek.length()-2,MezoErtek.length()).equals("Ft"))
                            {
                                MezoErtek = (MezoErtek + " Ft");  
                            }     
                        }
                        else {
                            MezoErtek = (MezoErtek + " Ft"); 
                        }
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(MezoErtek, EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn());
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(netto + " Ft", EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()-1);
                        //Oradij.setText(Oradij.getText() + " Ft");  
                    }
                }
            }
        });
        
        BeszallitokHozzaRendel();

        Beill();
    }
    
        
    public void BeszallitokHozzaRendel() {
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "beszallitok",
            Arrays.asList("Nev"),
            "ORDER by Nev ASC"
        );
        if (records == null) {
            records = Arrays.asList();
        }
        String[] values = new String[records.size()];
        int a = 0;
        for (Map<String, Object> record : records) {
            Object nevObj = record.get("Nev");
            values[a] = nevObj == null ? "" : nevObj.toString();
            logger.info("Alk: " + values[a] + "\r\n");
            a++;
        }

        JComboBox Lista = new JComboBox(values);
        TableColumn col = EgysegArak.getColumnModel().getColumn(0);
        col.setCellEditor(new MyComboBoxEditor(values,Lista,1));
        col.setCellRenderer(new MyComboBoxRenderer(values));
        
        EgysegArak.repaint();
        EgysegArak.revalidate();
    }
    
        class MyComboBoxRenderer extends JComboBox implements TableCellRenderer {
      public MyComboBoxRenderer(String[] items) {
        super(items);
      }

      public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
          boolean hasFocus, int row, int column) {
        if (isSelected) {
          setForeground(Color.BLACK);
          super.setBackground(table.getSelectionBackground());
        } else {
          setForeground(Color.BLACK);
          setBackground(table.getBackground());
        }
        setSelectedItem(value);
        return this;
      }
    }
        
   public class MyComboBoxEditor extends DefaultCellEditor {
    public JComboBox Kombo = null;

    public MyComboBoxEditor(String[] items, final JComboBox kombo, final int tipus) {
        super(kombo);
        
        Kombo = kombo;

        kombo.addItemListener(new java.awt.event.ItemListener() {
    public void itemStateChanged(java.awt.event.ItemEvent evt) {
            if(kombo.getSelectedIndex() != -1) {
                int vanilyen = 0;
                for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                    
                    
                    if(a != EgysegArak.getSelectedRow() && EgysegArak.getValueAt(a, 0) != null) {
                        String nev = EgysegArak.getValueAt(a,0).toString();
                        if(nev.equals(kombo.getSelectedItem()))
                        {
                            vanilyen = 1;
                        }
                    }
                }
                if(vanilyen == 1) {
                    //kombo.setSelectedIndex(kombo.getSelectedIndex()+1);
                    FoAblak.InfoPanel("Már van ilyen hozzáadott beszállító!");
                }
                
            }
    }
});
    }
}
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            kategoriaLista.removeAllItems();
            KategoriaLista();
        }
        else if(Tipus == 2) {
            Feltetel = "";
            if(EgysegArak.getRowCount() > 0) {
                Feltetel += " WHERE Nev != '"+EgysegArak.getValueAt(0, 0) +"'";
                for(int b = 1; b < EgysegArak.getRowCount(); b++) {
                    Feltetel += " AND Nev != '"+EgysegArak.getValueAt(b, 0) +"'";
                }
            }
            BeszallitoLista();
        }
    }
    
    public void AblakFrissit(int Tipus, String Adat, String Adat1) {
        if(Tipus == 3) {
            for(int b = 0; b < EgysegArak.getRowCount(); b++) {
                if(EgysegArak.getValueAt(b, 0).equals(Adat)) {
                    TablaValt = 1;
                    EgysegArak.setValueAt(Adat1, b, 0);
                }
            }
        }
        else if(Tipus == 4) {
            DefaultTableModel dm = (DefaultTableModel) EgysegArak.getModel();
            for(int b = 0; b < EgysegArak.getRowCount(); b++) {
                if(EgysegArak.getValueAt(b, 0).equals(Adat)) {
                    TablaValt = 1;
                    dm.removeRow(b);
                }
            }
        }
    }

    private void KategoriaLista() {
        List<Map<String, Object>> kategoriakRecords = FoAblak.mysql.lekerAdatok(
            "kategoriak",
            Arrays.asList("nev", "id"),
            ""
        );
        for (Map<String, Object> rec : kategoriakRecords) {
            String kategoria = rec.get("nev").toString();
            int kategoriaId = Funkciok.SzovegSzamma(rec.get("id").toString());
            kategoriaLista.addItem(kategoria);
        }
        kategoriaLista.setSelectedItem(FoAblak.mysql.Leker("kategoriak", "nev", "WHERE id='"+FoAblak.mysql.Leker("termekek", "kategoria", "WHERE nev='"+TermekNev+"'")+"'"));
    }
    
    public void BeszallitoLista () {
        DefaultTableModel model = (DefaultTableModel) EgysegArak.getModel();
        if (termek == null || termek.get("id") == null) {
            return;
        }
        List<Map<String, Object>> TermekArakRecords = FoAblak.mysql.lekerAdatok(
            "termek_arak",
            Arrays.asList("besz_id", "netto_ar", "brutto_ar"),
            "WHERE termekid='"+termek.get("id").toString()+"'"
        );
        for (Map<String, Object> rec : TermekArakRecords) {
            Object beszIdObj = rec.get("besz_id");
            String beszId = beszIdObj == null ? "" : beszIdObj.toString().trim();
            String beszNev = "nincs beszállító";
            if (!beszId.isEmpty() && !"0".equals(beszId)) {
                List<Map<String, Object>> beszallitokRecords = FoAblak.mysql.lekerAdatok(
                    "beszallitok",
                    Arrays.asList("Nev", "id"),
                    "WHERE id = '"+beszId+"'"
                );
                if (beszallitokRecords != null && !beszallitokRecords.isEmpty()
                        && beszallitokRecords.get(0).get("Nev") != null) {
                    beszNev = beszallitokRecords.get(0).get("Nev").toString();
                }
            }
            model.addRow(new Object[]{beszNev, rec.get("netto_ar") + " Ft", rec.get("brutto_ar") + " Ft"});
        }
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        MentesBtn = new javax.swing.JButton();
        egyseg2 = new javax.swing.JComboBox();
        jLabel5 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        Egyseg2P = new javax.swing.JPanel();
        atvalto = new javax.swing.JTextField();
        KerdesTxt = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        Arazas = new javax.swing.JComboBox();
        jLabel1 = new javax.swing.JLabel();
        UjbeszalBtn = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        EgysegArak = new javax.swing.JTable();
        jLabel4 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        nev = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        kategoriaLista = new javax.swing.JComboBox();
        UjkategBtn = new javax.swing.JButton();
        egyseg1 = new javax.swing.JComboBox();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        Text3 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Termék szerkesztése");
        setName("UjTermek"); // NOI18N

        MentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
            }
        });

        egyseg2.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        egyseg2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "Darab", "<html>m<sup>2</sup></html>", "Fm", "Szál", "Zsák", "Csomag", "Köteg", "Doboz", "Tábla" }));
        egyseg2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                egyseg2ActionPerformed(evt);
            }
        });

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("Mennyiségi egység 2:");

        jLabel7.setFont(new java.awt.Font("Arial", 0, 10)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(153, 153, 153));
        jLabel7.setText("<html><center>* A nagyobb egységet jelölje Pl.: Gipszkartonnál ne m<sup>2</sup> hanem tábla.</center </html>");

        Egyseg2P.setOpaque(false);

        KerdesTxt.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        KerdesTxt.setText("darab / doboz");

        jLabel6.setText("Árazás a következő egység szerint:");

        Arazas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ArazasActionPerformed(evt);
            }
        });

        jLabel1.setText("Átváltás:");

        javax.swing.GroupLayout Egyseg2PLayout = new javax.swing.GroupLayout(Egyseg2P);
        Egyseg2P.setLayout(Egyseg2PLayout);
        Egyseg2PLayout.setHorizontalGroup(
            Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Egyseg2PLayout.createSequentialGroup()
                .addGap(0, 61, Short.MAX_VALUE)
                .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel6, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel1, javax.swing.GroupLayout.Alignment.TRAILING))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(Arazas, 0, 202, Short.MAX_VALUE)
                    .addComponent(atvalto))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KerdesTxt, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(141, 141, 141))
        );
        Egyseg2PLayout.setVerticalGroup(
            Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Egyseg2PLayout.createSequentialGroup()
                .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(atvalto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(KerdesTxt)
                    .addComponent(jLabel1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(Arazas, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        UjbeszalBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjbeszalBtn.setText("Új beszállító");
        UjbeszalBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjbeszalBtnActionPerformed(evt);
            }
        });

        EgysegArak.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Beszállító", "Nettó ár", "Bruttó ár"
            }
        ));
        EgysegArak.setRowHeight(25);
        jScrollPane1.setViewportView(EgysegArak);

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Mennyiségi egység 1:*");

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Kategória besorolás:");

        nev.setBackground(new java.awt.Color(233, 230, 221));
        nev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        nev.setMinimumSize(new java.awt.Dimension(6, 22));
        nev.setPreferredSize(new java.awt.Dimension(6, 22));

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Termék megnevezése:");

        kategoriaLista.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        UjkategBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjkategBtn.setText("Új kategória");
        UjkategBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjkategBtnActionPerformed(evt);
            }
        });

        egyseg1.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        egyseg1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Darab", "<html>m<sup>2</sup></html>", "Fm", "Szál", "Zsák", "Csomag", "Köteg", "Doboz", "Tábla" }));
        egyseg1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                egyseg1ActionPerformed(evt);
            }
        });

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

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png"))); // NOI18N
        Text2.setText("Általános adatok");

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/coins.png"))); // NOI18N
        Text3.setText("Beárazás");

        jLabel9.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        jLabel9.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel9MouseClicked(evt);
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
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(UjbeszalBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(UjkategBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addGap(0, 0, Short.MAX_VALUE)
                                .addComponent(MentesBtn))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(Egyseg2P, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(34, 34, 34)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addComponent(jLabel4)
                                            .addComponent(jLabel2))
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(layout.createSequentialGroup()
                                                .addGap(220, 220, 220)
                                                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 325, javax.swing.GroupLayout.PREFERRED_SIZE))
                                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                    .addComponent(nev, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                    .addComponent(egyseg1, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                                                .addGap(13, 13, 13)
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                                    .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, 125, Short.MAX_VALUE)
                                                    .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                                    .addComponent(kategoriaLista, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                    .addComponent(egyseg2, 0, 190, Short.MAX_VALUE))))))
                                .addGap(0, 3, Short.MAX_VALUE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(Text3)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jLabel9)))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(UjbeszalBtn)
                        .addComponent(UjkategBtn)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(nev, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(egyseg2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(egyseg1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(25, 25, 25)
                .addComponent(Egyseg2P, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text3)
                    .addComponent(jLabel9))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 213, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesBtn, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        if(nev.getText().equals("")) {
            FoAblak.InfoPanel("Sikertelen - Nem adtad meg a termék nevét!");
        }
        else if(nev.getText().length() > 255) {
            FoAblak.InfoPanel("Sikertelen - Túl hosszú az elnevezés, max 255 karakter!");
        }
        else if(kategoriaLista.getSelectedItem() == null) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzárendelve kategória!");
        }
        else if(egyseg2.getSelectedIndex() != 0 && atvalto.getText().equals("")) {
            FoAblak.InfoPanel("Sikertelen - Nem írtad be a két egység közti átváltó értéket!");
        }
        else {
            FoAblak.mysql.AdatAtir("termekek", "kategoria", FoAblak.mysql.Leker("kategoriak", "id", "WHERE nev='"+kategoriaLista.getSelectedItem().toString()+"'"), "WHERE nev='"+TermekNev+"'");
            FoAblak.mysql.AdatAtir("leltar", "termek_nev", nev.getText(), "WHERE termek_nev='"+TermekNev+"'");
            FoAblak.mysql.AdatAtir("termekek", "atvalto", atvalto.getText().replaceAll(",", "."), "WHERE nev='"+TermekNev+"'");
            if(egyseg2.getSelectedIndex() == 0) {
                FoAblak.mysql.AdatAtir("termekek", "egyseg", egyseg1.getSelectedItem().toString(), "WHERE nev='"+TermekNev+"'");
                FoAblak.mysql.AdatAtir("termekek", "egyseg2", null, "WHERE nev='"+TermekNev+"'");
                FoAblak.mysql.AdatTorol("termek_arak", "WHERE termekid='"+termek.get("id").toString()+"'");
                for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                    String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0).toString()+"'");
                    if(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "") != null && EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "") != "" && EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "") != null && EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "") != "") {
                        FoAblak.mysql.UjTermekAr(termek.get("id").toString(), besz_id, EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""), EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""), null, null);
                    }
                }
            }
            else {
                if(Arazas.getSelectedItem().equals(egyseg1.getSelectedItem())) {
                    FoAblak.mysql.AdatAtir("termekek", "egyseg", egyseg1.getSelectedItem().toString(), "WHERE nev='"+TermekNev+"'");
                    FoAblak.mysql.AdatAtir("termekek", "egyseg2", egyseg2.getSelectedItem().toString(), "WHERE nev='"+TermekNev+"'");
                    FoAblak.mysql.AdatTorol("termek_arak", "WHERE termekid='"+termek.get("id").toString()+"'");
                    for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                        String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0).toString()+"'");
                        String NettoAr2 = "";
                        String BruttoAr2 = "";
                        if(!EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "").equals("")) {
                            //logger.info("sor: " + a + "\r\n");
                            NettoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""))/Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        if(!EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "").equals("")) {
                            BruttoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""))/Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        if(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "") != null && EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "") != "" && EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "") != null && EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "") != "") {
                            FoAblak.mysql.UjTermekAr(termek.get("id").toString(), besz_id, EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""), EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""), NettoAr2, BruttoAr2);
                        }
                    }
                }
                else {
                    FoAblak.mysql.AdatAtir("termekek", "egyseg", egyseg1.getSelectedItem().toString(), "WHERE nev='"+TermekNev+"'");
                    FoAblak.mysql.AdatAtir("termekek", "egyseg2", egyseg2.getSelectedItem().toString(), "WHERE nev='"+TermekNev+"'");
                    FoAblak.mysql.AdatTorol("termek_arak", "WHERE termekid='"+termek.get("id").toString()+"'");
                    for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                        String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0).toString()+"'");
                        String NettoAr2 = "";
                        String BruttoAr2 = "";
                        //logger.info("sor: " + a + "\r\n");
                        if(!EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "").equals("")) {
                            NettoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""))*Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        if(!EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "").equals("")) {
                            BruttoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""))*Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        if(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "") != null && EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "") != "" && EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "") != null && EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "") != "") {
                            FoAblak.mysql.UjTermekAr(termek.get("id").toString(), besz_id, EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""), EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""), NettoAr2, BruttoAr2);
                        }
                    }
                }
            }
            FoAblak.mysql.AdatAtir("termekek", "nev", nev.getText(), "WHERE nev='"+TermekNev+"'");
            FoAblak.InfoPanel("Siker - Termék sikeresen szerkesztve!");
            FoAblak.AblakFrissit("RaktarUjAnyag",2);
            FoAblak.AblakFrissit("TermekKategoria");
            FoAblak.AblakFrissit("TermekLista",2);
            FoAblak.AblakFrissit("RaktarLeltar",2);
            FoAblak.AblakFrissit("RaktarUjAnyagKi",2);
            FoAblak.AblakFrissit("RaktarUjAnyag",2);
            TermekNev = nev.getText();
            setTitle("Termék szerkesztése: " + TermekNev);
        }
    }//GEN-LAST:event_MentesBtnActionPerformed

    private void egyseg2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_egyseg2ActionPerformed
        if(egyseg2.getSelectedIndex() == 0) {
            Egyseg2P.setVisible(false);
            atvalto.setText("");
        }
        else {
            EgysegPanel();
        }
    }//GEN-LAST:event_egyseg2ActionPerformed

    public void EgysegPanel() {
        Egyseg2P.setVisible(true);
            String egyseg2Val = "";
            if(egyseg2.getSelectedIndex() == 1) {
                egyseg2Val = "darabnak";
            }
            else if(egyseg2.getSelectedIndex() == 2) {
                egyseg2Val = "m<sup>2</sup>-nek";
            }
            else if(egyseg2.getSelectedIndex() == 3) {
                egyseg2Val = "fm-nek";
            }
            else if(egyseg2.getSelectedIndex() == 4) {
                egyseg2Val = "szálnak";
            }
            else if(egyseg2.getSelectedIndex() == 5) {
                egyseg2Val = "zsáknak";
            }
            else if(egyseg2.getSelectedIndex() == 6) {
                egyseg2Val = "csomagnak";
            }
            else if(egyseg2.getSelectedIndex() == 7) {
                egyseg2Val = "kötegnek";
            }
            else if(egyseg2.getSelectedIndex() == 8) {
                egyseg2Val = "doboznak";
            }
            else if(egyseg2.getSelectedIndex() == 9) {
                egyseg2Val = "táblának";
            }
            KerdesTxt.setText("<html>" + egyseg2Val + "/" + egyseg1.getSelectedItem().toString().toLowerCase().replaceAll("<html>", "").replaceAll("</html>", "") +"</html>");
            Arazas.removeAllItems();
            Arazas.addItem(egyseg1.getSelectedItem());
            Arazas.addItem(egyseg2.getSelectedItem());
    }
    
    private void UjbeszalBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjbeszalBtnActionPerformed
        UjBeszallito UjBeszallito = new UjBeszallito(FoAblak);
        UjBeszallito.show();
    }//GEN-LAST:event_UjbeszalBtnActionPerformed

    private void UjkategBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjkategBtnActionPerformed
        UjFoKategoria UjFoKategoria = new UjFoKategoria(FoAblak);
        UjFoKategoria.show();
    }//GEN-LAST:event_UjkategBtnActionPerformed

    private void egyseg1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_egyseg1ActionPerformed
        if(egyseg2.getSelectedIndex() != 0) {
            EgysegPanel();
        }
    }//GEN-LAST:event_egyseg1ActionPerformed

    private void ArazasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ArazasActionPerformed
        if(Arazas.getSelectedIndex() == 1) {
            for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                EgysegArak.setValueAt(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+TermekNev+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0) +"'") +"'"), a, 1);
                EgysegArak.setValueAt(FoAblak.mysql.Leker("termekek", "brutto_ar2", "WHERE nev='"+TermekNev+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0) +"'") +"'"), a, 2);
            }
        }
        else {
            for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                EgysegArak.setValueAt(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+TermekNev+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0) +"'") +"'"), a, 1);
                EgysegArak.setValueAt(FoAblak.mysql.Leker("termekek", "brutto_ar", "WHERE nev='"+TermekNev+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0) +"'") +"'"), a, 2);
            }
        }
    }//GEN-LAST:event_ArazasActionPerformed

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

    private void jLabel9MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel9MouseClicked
        int Uhely = 0;
        int beszallitokSzama = FoAblak.mysql.LekerSzam("beszallitok");

        if (EgysegArak.getRowCount() > 1) {
            List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
                "beszallitok",
                Arrays.asList("Nev"),
                "ORDER BY Nev"
            );
            for (Map<String, Object> record : records) {
                String nev = record.get("Nev").toString();
                if (EgysegArak.getValueAt(EgysegArak.getRowCount() - 1, 0).equals(nev)) {
                    Uhely++;
                    break;
                }
                Uhely++;
            }

        }

        if (Uhely >= beszallitokSzama) {
            Uhely = 0;
        }
        DefaultTableModel model = (DefaultTableModel) EgysegArak.getModel();
        model.addRow(new Object[]{null,null,null});
        EgysegArak.setRowSelectionInterval(model.getRowCount()-1, model.getRowCount()-1);
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "beszallitok",
            Arrays.asList("Nev"),
            "ORDER BY Nev LIMIT " + Uhely + ",100"
        );
        for (Map<String, Object> rec : records) {
            String nev = rec.get("Nev").toString();
            int nincs = 1;
            for (int a = 0; a < model.getRowCount(); a++) {
                if (nev.equals(model.getValueAt(a, 0))) {
                    nincs = 0;
                    break;
                }
            }
            if (nincs == 1) {
                int row = EgysegArak.getRowCount() - 1;
                EgysegArak.setRowSelectionInterval(row, EgysegArak.getModel().getRowCount() - 1);
                DefaultCellEditor editor = (DefaultCellEditor) EgysegArak.getColumnModel().getColumn(0).getCellEditor();
                JComboBox combo = (JComboBox) editor.getComponent();
                combo.setSelectedItem(nev);
                EgysegArak.setValueAt(nev, row, 0);
                break;
            }
        }
    }//GEN-LAST:event_jLabel9MouseClicked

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
        AppTheme.makeInternalFrameFrameless(this);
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
    private javax.swing.JComboBox Arazas;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JPanel Egyseg2P;
    private javax.swing.JTable EgysegArak;
    private javax.swing.JLabel KerdesTxt;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    private javax.swing.JButton UjbeszalBtn;
    private javax.swing.JButton UjkategBtn;
    private javax.swing.JTextField atvalto;
    private javax.swing.JComboBox egyseg1;
    private javax.swing.JComboBox egyseg2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JComboBox kategoriaLista;
    private javax.swing.JTextField nev;
    // End of variables declaration//GEN-END:variables
}
