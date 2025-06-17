package TermekKezeles;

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
import java.sql.ResultSet;
import java.sql.SQLException;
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
import javax.swing.tree.DefaultMutableTreeNode;

public class UjTermek extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjTermek.class.getName());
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
    JTable tabla;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    DefaultTableModel ArakM = null;
    
    public UjTermek(KezeloFelulet ablak)  {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        this.setLocation(10, 30);
        FoAblak = ablak;
        //KategoriaLista();
        Egyseg2P.setVisible(false);
        Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
     
        ArakM = new DefaultTableModel(new Object [][] {

    },
    new String [] {
        "Beszállító", "Nettó ár", "Bruttó ár"
    })
 {
    Class[] types = new Class [] {
        java.lang.Object.class, java.lang.Object.class, java.lang.Object.class
    };

    public Class getColumnClass(int columnIndex) {
        return types [columnIndex];
    }
    public boolean isCellEditable(int arg0, int arg1) {
            boolean visszater = true;
            /*if(arg1 == 0) {
                visszater = false;
            }
            else
            {
                visszater = true;
            }
            if(SzerkeszthetoSor == arg0) {
                visszater = true;
            }*/
            return visszater;
        }
};
        EgysegArak.setModel(ArakM);
        
        ArakM.addTableModelListener(new TableModelListener() {
            public void tableChanged(TableModelEvent e) {
                if(TablaValt == 1) {
                    TablaValt = 0;
                }
                else {
                    if(EgysegArak.getSelectedColumn() == 1 && !EgysegArak.getValueAt(EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()).equals("")) {
                        String MezoErtek = EgysegArak.getValueAt(EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()).toString();
                        double netto = Funkciok.SzovegDoublera(MezoErtek.replaceAll(" Ft", "").replaceAll(",", "."));
                        double brutto = netto * (1+(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))/100));
                        //logger.info((1+(Funkciok.SzovegDoublera(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))/100)));
                        if(MezoErtek.length() >= 2) {
                            if(!MezoErtek.substring(MezoErtek.length()-2,MezoErtek.length()).equals("Ft"))
                            {
                                MezoErtek = (MezoErtek + " Ft");  
                            }     
                        }
                        else {
                            MezoErtek = (MezoErtek + " Ft"); 
                        }
                        brutto = FoAblak.tizedesjegyD(brutto);
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(MezoErtek.replaceAll(",", "."), EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn());
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(brutto + " Ft", EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()+1);
                        //Oradij.setText(Oradij.getText() + " Ft");  
                    }
                    if(EgysegArak.getSelectedColumn() == 2 && !EgysegArak.getValueAt(EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()).equals("")) {
                        String MezoErtek = EgysegArak.getValueAt(EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()).toString();
                        double brutto = Funkciok.SzovegDoublera(MezoErtek.replaceAll(" Ft", "").replaceAll(",", "."));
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
                        EgysegArak.getModel().setValueAt(MezoErtek.replaceAll(",","."), EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn());
                        TablaValt = 1;
                        EgysegArak.getModel().setValueAt(netto + " Ft", EgysegArak.getSelectedRow(), EgysegArak.getSelectedColumn()-1);
                        //Oradij.setText(Oradij.getText() + " Ft");  
                    }
                }
            }
        });
        Beill();
        BeszallitokHozzaRendel();
    }
    
   
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
        }
        else if(Tipus == 2) {
            Feltetel = "";
            if(EgysegArak.getRowCount() > 0) {
                Feltetel += " WHERE Nev != '"+EgysegArak.getValueAt(0, 0) +"'";
                for(int b = 1; b < EgysegArak.getRowCount(); b++) {
                    Feltetel += " AND Nev != '"+EgysegArak.getValueAt(b, 0) +"'";
                }
            }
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
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        UjkategBtn = new javax.swing.JButton();
        UjbeszalBtn = new javax.swing.JButton();
        MentesBtn = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        jSplitPane1 = new javax.swing.JSplitPane();
        jPanel1 = new javax.swing.JPanel();
        jSplitPane2 = new javax.swing.JSplitPane();
        jPanel3 = new javax.swing.JPanel();
        Text2 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        nev = new javax.swing.JTextField();
        egyseg1 = new javax.swing.JComboBox();
        Egyseg2P = new javax.swing.JPanel();
        atvalto = new javax.swing.JTextField();
        KerdesTxt = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        Arazas = new javax.swing.JComboBox();
        jLabel1 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        egyseg2 = new javax.swing.JComboBox();
        jPanel4 = new javax.swing.JPanel();
        jLabel8 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree();
        jPanel2 = new javax.swing.JPanel();
        Text3 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        EgysegArak = new javax.swing.JTable(ArakM);
        jLabel9 = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új termék felvétele");
        setName("UjTermek"); // NOI18N
        setPreferredSize(new java.awt.Dimension(552, 510));

        UjkategBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjkategBtn.setText("Új kategória");
        UjkategBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjkategBtnActionPerformed(evt);
            }
        });

        UjbeszalBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjbeszalBtn.setText("Új beszállító");
        UjbeszalBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjbeszalBtnActionPerformed(evt);
            }
        });

        MentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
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

        jSplitPane1.setDividerLocation(250);
        jSplitPane1.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);

        jSplitPane2.setDividerLocation(800);

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png"))); // NOI18N
        Text2.setText("Általános adatok");

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Termék / szolg. megnevezése:");

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Mennyiségi egység 1:*");

        nev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        nev.setMinimumSize(new java.awt.Dimension(6, 22));
        nev.setPreferredSize(new java.awt.Dimension(6, 22));

        egyseg1.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        egyseg1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Darab", "<html>m<sup>2</sup></html>", "Fm", "Szál", "Zsák", "Csomag", "Köteg", "Doboz", "Tábla", "Vödör", "Kg", "<html>m<sup>3</sup></html>" }));
        egyseg1.setMinimumSize(new java.awt.Dimension(28, 20));
        egyseg1.setPreferredSize(new java.awt.Dimension(28, 20));
        egyseg1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                egyseg1ActionPerformed(evt);
            }
        });

        Egyseg2P.setOpaque(false);

        KerdesTxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        KerdesTxt.setForeground(new java.awt.Color(51, 51, 51));
        KerdesTxt.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        KerdesTxt.setText("darab / doboz");

        jLabel6.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(51, 51, 51));
        jLabel6.setText("Árazás egység szerint:");

        Arazas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ArazasActionPerformed(evt);
            }
        });

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setText("Átváltás:");

        javax.swing.GroupLayout Egyseg2PLayout = new javax.swing.GroupLayout(Egyseg2P);
        Egyseg2P.setLayout(Egyseg2PLayout);
        Egyseg2PLayout.setHorizontalGroup(
            Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Egyseg2PLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(atvalto, javax.swing.GroupLayout.PREFERRED_SIZE, 202, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KerdesTxt)
                .addGap(111, 111, 111)
                .addComponent(jLabel6)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Arazas, 0, 120, Short.MAX_VALUE)
                .addContainerGap())
        );
        Egyseg2PLayout.setVerticalGroup(
            Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Egyseg2PLayout.createSequentialGroup()
                .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel6)
                        .addComponent(Arazas, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Egyseg2PLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(KerdesTxt)
                        .addComponent(atvalto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel1)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("Mennyiségi egység 2:");

        jLabel7.setFont(new java.awt.Font("Arial", 0, 10)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(153, 153, 153));
        jLabel7.setText("<html><center>* A nagyobb egységet jelölje Pl.: Gipszkartonnál ne m<sup>2</sup> hanem tábla.</center </html>");

        egyseg2.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        egyseg2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "Darab", "<html>m<sup>2</sup></html>", "Fm", "Szál", "Zsák", "Csomag", "Köteg", "Doboz", "Tábla", "Vödör", "Kg", "<html>m<sup>3</sup></html>" }));
        egyseg2.setMinimumSize(new java.awt.Dimension(28, 20));
        egyseg2.setPreferredSize(new java.awt.Dimension(28, 20));
        egyseg2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                egyseg2ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGap(45, 45, 45)
                        .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 339, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(Egyseg2P, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel3Layout.createSequentialGroup()
                            .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(jPanel3Layout.createSequentialGroup()
                                    .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                        .addComponent(jLabel2)
                                        .addComponent(jLabel4))
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(nev, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(egyseg1, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                .addComponent(Text2))
                            .addGap(19, 19, 19)
                            .addComponent(jLabel5)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(egyseg2, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(16, Short.MAX_VALUE))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Text2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(nev, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(egyseg1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(egyseg2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(9, 9, 9)
                .addComponent(Egyseg2P, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jSplitPane2.setLeftComponent(jPanel3);

        jLabel8.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(51, 51, 51));
        jLabel8.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        jLabel8.setText("Kategória");

        jScrollPane2.setBorder(null);

        KatFa.setBorder(null);
        jScrollPane2.setViewportView(KatFa);

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2)
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(jLabel8)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel4Layout.createSequentialGroup()
                .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 213, Short.MAX_VALUE)
                .addContainerGap())
        );

        jSplitPane2.setRightComponent(jPanel4);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSplitPane2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 887, Short.MAX_VALUE)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSplitPane2, javax.swing.GroupLayout.Alignment.TRAILING)
        );

        jSplitPane1.setTopComponent(jPanel1);

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/coins.png"))); // NOI18N
        Text3.setText("Beárazás");

        EgysegArak.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Beszállító", "Nettó ár", "Bruttó ár"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, true, true
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        EgysegArak.setRowHeight(25);
        jScrollPane1.setViewportView(EgysegArak);

        jLabel9.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        jLabel9.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel9MouseClicked(evt);
            }
        });

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addComponent(jScrollPane1)
                .addGap(1, 1, 1))
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel9))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(Text3)
                    .addComponent(jLabel9))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 230, Short.MAX_VALUE))
        );

        jSplitPane1.setRightComponent(jPanel2);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jSplitPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 887, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(UjkategBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjbeszalBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(MentesBtn)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(UjkategBtn)
                        .addComponent(UjbeszalBtn)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSplitPane1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesBtn)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjkategBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjkategBtnActionPerformed
        UjFoKategoria UjFoKategoria = new UjFoKategoria(FoAblak);
        UjFoKategoria.show();
    }//GEN-LAST:event_UjkategBtnActionPerformed

    private void UjbeszalBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjbeszalBtnActionPerformed
        UjBeszallito UjBeszallito = new UjBeszallito(FoAblak);
        UjBeszallito.show();
    }//GEN-LAST:event_UjbeszalBtnActionPerformed

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        if(nev.getText().equals("")) {
            FoAblak.InfoPanel("Sikertelen - Nem adtad meg a termék nevét!");
        }
        else if(nev.getText().length() > 255) {
            FoAblak.InfoPanel("Sikertelen - Túl hosszú az elnevezés, max 255 karakter!");
        }
        else if(FoAblak.mysql.LekerSzam("termekek", "WHERE nev='"+nev.getText()+"'") > 0) {
            FoAblak.InfoPanel("Sikertelen - Már létezik ilyen elnevezésű termék!");
        }
        /*else if(EgysegArak.getRowCount() == 0) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzáadott beszállító!");
        }*/
        else if(egyseg2.getSelectedIndex() != 0 && atvalto.getText().equals("")) {
            FoAblak.InfoPanel("Sikertelen - Nem írtad be a két egység közti átváltó értéket!");
        }
        else if(KatFa.getSelectionPath() == null || KatFa.getSelectionPath().getLastPathComponent() == null) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzárendelve kategória!");
        }
        else if(FoAblak.mysql.LekerSzam("kategoriak", "WHERE nev='"+KatFa.getSelectionPath().getLastPathComponent().toString()+"'") == 0) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzárendelve kategória!");
        }
        else {
            DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) KatFa.getSelectionPath().getLastPathComponent();
            Funkciok.Category kategoria = (Funkciok.Category) selectedNode.getUserObject();
            String kat_id = kategoria.getId() + "";
            String egyseg2B = egyseg2.getSelectedItem().toString();
            if(egyseg2.getSelectedIndex() == 0) {
                egyseg2B = null;
            }
            long id = FoAblak.mysql.UjTermek(nev.getText().replaceAll("ő", "ö"), kat_id, egyseg1.getSelectedItem().toString(), egyseg2B,atvalto.getText().replaceAll(",", "."),"0");
            for(int a = 0; a < EgysegArak.getRowCount(); a++) {
                String beszid = FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+EgysegArak.getValueAt(a, 0).toString()+"'");
                if(egyseg2.getSelectedIndex() == 0) {
                    FoAblak.mysql.UjTermekAr(id+"",beszid, EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""), EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""), null, null);
                }
                else {
                    if(Arazas.getSelectedItem().equals(egyseg1.getSelectedItem())) {
                        String NettoAr2 = "";
                        String BruttoAr2 = "";
                        if(!EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "").equals("")) {
                            NettoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""))/Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        if(!EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "").equals("")) {
                            BruttoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""))/Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        FoAblak.mysql.UjTermekAr(id+"",beszid, EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""), EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""), NettoAr2, BruttoAr2);                
                    }
                    else {
                        String NettoAr2 = "";
                        String BruttoAr2 = "";
                        if(!EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", "").equals("")) {
                            NettoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""))*Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        if(!EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", "").equals("")) {
                            BruttoAr2 = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""))*Funkciok.SzovegDoublera(atvalto.getText().replaceAll(",", "."))) + "";
                        }
                        FoAblak.mysql.UjTermekAr(id+"",beszid, NettoAr2, BruttoAr2, EgysegArak.getValueAt(a, 1).toString().replaceAll(" Ft", ""), EgysegArak.getValueAt(a, 2).toString().replaceAll(" Ft", ""));
                    }
                }
                TablaValt = 1;
                EgysegArak.setValueAt("", a, 1);
                TablaValt = 1;
                EgysegArak.setValueAt("", a, 2);
            }
            FoAblak.InfoPanel("Siker - Termék sikeresen hozzáadva!");
            FoAblak.AblakFrissit("RaktarUjAnyag",2);
            FoAblak.AblakFrissit("RendelesKalk",2);
            FoAblak.AblakFrissit("RaktarUjAnyagKi",2);
            FoAblak.AblakFrissit("RaktarLeltar",2);
            FoAblak.AblakFrissit("TermekKategoria");
            FoAblak.AblakFrissit("TermekLista",2);
            nev.setText("");
            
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

    private void egyseg1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_egyseg1ActionPerformed
        if(egyseg2.getSelectedIndex() != 0) {
            EgysegPanel();
        }
    }//GEN-LAST:event_egyseg1ActionPerformed

    private void ArazasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ArazasActionPerformed
        // TODO add your handling code here:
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
        ArakM.addRow(new Object[]{null,null,null});
        EgysegArak.setRowSelectionInterval(ArakM.getRowCount()-1, ArakM.getRowCount()-1);
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "beszallitok",
            Arrays.asList("Nev"),
            "ORDER BY Nev LIMIT " + Uhely + ",100"
        );
        for (Map<String, Object> rec : records) {
            String nev = rec.get("Nev").toString();
            int nincs = 1;
            for (int a = 0; a < ArakM.getRowCount(); a++) {
                if (nev.equals(ArakM.getValueAt(a, 0))) {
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

    
    public void BeszallitokHozzaRendel() {
        int vColIndex = 0;
        String[] values = new String[FoAblak.mysql.LekerSzam("beszallitok")];
        
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "beszallitok",
            Arrays.asList("Nev"),
            "ORDER by Nev ASC"
        );
        int a = 0;
        for (Map<String, Object> record : records) {
            values[a] = record.get("Nev").toString();
            logger.info("Alk: " + record.get("Nev").toString() + "\r\n");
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
    
    public void EgysegPanel() {
        Egyseg2P.setVisible(true);
            String egyseg2Val = "";
            if(egyseg2.getSelectedIndex() == 1) {
                egyseg2Val = "darab";
            }
            else if(egyseg2.getSelectedIndex() == 2) {
                egyseg2Val = "m<sup>2</sup>";
            }
            else if(egyseg2.getSelectedIndex() == 3) {
                egyseg2Val = "fm";
            }
            else if(egyseg2.getSelectedIndex() == 4) {
                egyseg2Val = "szál";
            }
            else if(egyseg2.getSelectedIndex() == 5) {
                egyseg2Val = "zsák";
            }
            else if(egyseg2.getSelectedIndex() == 6) {
                egyseg2Val = "csomag";
            }
            else if(egyseg2.getSelectedIndex() == 7) {
                egyseg2Val = "köteg";
            }
            else if(egyseg2.getSelectedIndex() == 8) {
                egyseg2Val = "doboz";
            }
            else if(egyseg2.getSelectedIndex() == 9) {
                egyseg2Val = "tábla";
            }
            KerdesTxt.setText("<html>" + egyseg2Val + "/"+ egyseg1.getSelectedItem().toString().toLowerCase().replaceAll("<html>", "").replaceAll("</html>", "") +"</html>");
            Arazas.removeAllItems();
            Arazas.addItem(egyseg1.getSelectedItem());
            Arazas.addItem(egyseg2.getSelectedItem());
    }
    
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
    private javax.swing.JComboBox Arazas;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JPanel Egyseg2P;
    private javax.swing.JTable EgysegArak;
    private javax.swing.JTree KatFa;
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
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JSplitPane jSplitPane2;
    private javax.swing.JTextField nev;
    // End of variables declaration//GEN-END:variables
}
