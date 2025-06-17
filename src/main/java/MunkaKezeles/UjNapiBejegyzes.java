package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import Eszkozkezeles.UjGepjarmu;
import AlkalmazottKezeles.Ujalkalmazott;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class UjNapiBejegyzes extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjNapiBejegyzes.class.getName());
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
    BasicInternalFrameUI EredetiUI = null;
    DefaultTreeModel defaultTreeModel;
    List MunkaLista = new ArrayList();
    int SzerkeszthetoSor = -1;
    
    
    DefaultTableModel EmberekM = new DefaultTableModel(new Object [][] {

    },
    new String [] {
        "Név", "Alapértelmezett óra bér", "Óra bér", "Órák száma"
    })
 {
    Class[] types = new Class [] {
        java.lang.Object.class, java.lang.Boolean.class, java.lang.Object.class, java.lang.Object.class
    };

    public Class getColumnClass(int columnIndex) {
        return types [columnIndex];
    }
    public boolean isCellEditable(int arg0, int arg1) {
            boolean visszater = false;
            if(arg1 == 0) {
                visszater = false;
            }
            else
            {
                visszater = true;
            }
            if(SzerkeszthetoSor == arg0) {
                visszater = true;
            }
            return visszater;
        }
};
    
    String KivalMunka = "";
    public UjNapiBejegyzes(KezeloFelulet foAblak) {
        initComponents();
        FoAblak = foAblak;
        Indito();
        Beill();
    }
    
    public UjNapiBejegyzes(KezeloFelulet foAblak, String munka) {
        initComponents();
        FoAblak = foAblak;
        KivalMunka = munka;
        Indito();
        Beill();
    }
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png")));
        EmberekT.setModel(EmberekM);
        //EmberekM.addRow(new Object[]{null,true,null,null});
        EmberekT.setRowHeight(25);
        UjEmberIcon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        TorolEmberIcon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        EmberekHozzaRendel();
        UjNapDatum.setVisible(false);
        if(FoAblak.mysql.LekerSzam("munkak", "WHERE allapot='2'") > 0) {
            PluszKm.setVisible(true);
            PluszKmTxt.setVisible(true);
            UjGepjarmu.setVisible(true);
            GepjarmuLista.setVisible(true);
            GepjarmuTxt.setVisible(true);
        }
        Munkak();
        GepjarmuLista();
        EmberekM.addRow(new Object[]{null,true,null,OrakSz.getText()});
        EmberekT.setRowHeight(0, 1);
        
        EmberekT.setRowSelectionInterval(0, 0);
                List<Map<String, Object>> employeeRecords = FoAblak.mysql.lekerAdatok(
            "alkalmazottak",
            Arrays.asList("nev"),
            "WHERE aktiv='1' ORDER BY nev"
        );
        for (Map<String, Object> record : employeeRecords) {
            String nev = record.get("nev").toString();
            int nincs = 1;
            for (int a = 0; a < EmberekM.getRowCount(); a++) {
                if (nev.equals(EmberekM.getValueAt(a, 0))) {
                    nincs = 0;
                    break;
                }
            }
            if (nincs == 1) {
                // Select the last row in EmberekT
                int lastRow = EmberekM.getRowCount() - 1;
                EmberekT.setRowSelectionInterval(lastRow, lastRow);
                // Reset the editor's selection in the first column
                DefaultCellEditor editor = (DefaultCellEditor) EmberekT.getColumnModel().getColumn(0).getCellEditor();
                JComboBox combo = (JComboBox) editor.getComponent();
                combo.setSelectedItem(null);
                // Clear the cell value in the table model for the first column of the last row
                EmberekM.setValueAt(null, lastRow, 0);
                break;
            }
        }

    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            for (int i = MunkaLista.size() - 1; i >= 0; i--) {
                MunkaLista.remove(i);
            }
            Munkak();
            if(FoAblak.mysql.LekerSzam("munkak", "WHERE allapot='2'") > 0) {
                PluszKm.setVisible(true);
                PluszKmTxt.setVisible(true);
                UjGepjarmu.setVisible(true);
                GepjarmuLista.setVisible(true);
                GepjarmuTxt.setVisible(true);
            }
        }
        else if(Tipus == 2) {
            GepjarmuLista.removeAllItems();
            GepjarmuLista();
        }
        else if(Tipus == 3) {
            EmberekHozzaRendel();
        }
    }
    
    private void GepjarmuLista() {
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "gepjarmu",
            Arrays.asList("tipus"),
            "ORDER by id ASC"
        );
        for (Map<String, Object> rec : records) {
            String tipus = rec.get("tipus").toString();
            GepjarmuLista.addItem(tipus);
        }
        GepjarmuLista.setSelectedItem(
            FoAblak.mysql.Leker("gepjarmu", "tipus", "WHERE alapertelmezett='1'")
        );

    }
    
    private void Munkak() {
        MunkaLista.add("");
        DefaultMutableTreeNode munkak = new DefaultMutableTreeNode("Munkák");
        DefaultMutableTreeNode general = new DefaultMutableTreeNode("Generál kivitelezők");
        DefaultMutableTreeNode generalK = new DefaultMutableTreeNode("Generál kivitelezés");
        DefaultMutableTreeNode egyeni = new DefaultMutableTreeNode("Egyéni megrendelők");
        munkak.add(general);
        munkak.add(generalK);
        munkak.add(egyeni);
        
        List<Map<String, Object>> generalRecords = FoAblak.mysql.lekerAdatok(
            "general_kivitelezok",
            Arrays.asList("nev", "id"),
            "WHERE nev!='Nem generál munka' ORDER by nev ASC"
        );

        for (Map<String, Object> genRec : generalRecords) {
            String general_nev = genRec.get("nev").toString();
            String general_id = genRec.get("id").toString();
            DefaultMutableTreeNode generalNode = new DefaultMutableTreeNode(general_nev);
            String elozo = "";

            List<Map<String, Object>> munkakRecords = FoAblak.mysql.lekerAdatok(
                "munkak",
                Arrays.asList("munkanev"),
                "WHERE general='" + general_id + "' AND allapot='2' ORDER by hozzaDatum DESC"
            );

            for (Map<String, Object> munkRec : munkakRecords) {
                String munka_nev = munkRec.get("munkanev").toString();
                if (!elozo.equals(munka_nev)) {
                    DefaultMutableTreeNode munkaNode = new DefaultMutableTreeNode(munka_nev);
                    generalNode.add(munkaNode);
                    MunkaLista.add(munka_nev);
                    elozo = munka_nev;
                }
            }
            if (!elozo.equals("")) {
                general.add(generalNode);
            }
        }

        String nem_general_id = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='Nem generál munka'");
        List<Map<String, Object>> munkakRecords = FoAblak.mysql.lekerAdatok(
            "munkak",
            Arrays.asList("munkanev"),
            "WHERE general='" + nem_general_id + "' AND allapot='2' ORDER by hozzaDatum DESC"
        );
        String elozo = "";
        for (Map<String, Object> record : munkakRecords) {
            String munka_nev = record.get("munkanev").toString();
            if (!elozo.equals(munka_nev)) {
                DefaultMutableTreeNode munka = new DefaultMutableTreeNode(munka_nev);
                egyeni.add(munka);
                MunkaLista.add(munka_nev);
                elozo = munka_nev;
            }
        }

        String sajat_general_id = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='Generál kivitelezés'");
        List<Map<String, Object>> munkakRecords2 = FoAblak.mysql.lekerAdatok(
            "munkak",
            Arrays.asList("munkanev"),
            "WHERE general='" + sajat_general_id + "' AND allapot='2' ORDER by hozzaDatum DESC"
        );
        String elozo2 = "";
        for (Map<String, Object> record : munkakRecords2) {
            String munka_nev = record.get("munkanev").toString();
            if (!elozo2.equals(munka_nev)) {
                DefaultMutableTreeNode munka = new DefaultMutableTreeNode(munka_nev);
                generalK.add(munka);
                MunkaLista.add(munka_nev);
                elozo2 = munka_nev;
            }
        }

        defaultTreeModel = new DefaultTreeModel( munkak );
        KatFa.setModel(defaultTreeModel);
                //KatFa.setSelectionInterval(7, 8);
        
        if(!KivalMunka.equals("")) {
            MunkaNevTxt.setVisible(true);
            ujMunkaBtn.setVisible(true);
            munka.setVisible(true);
            munka.setText(FoAblak.mysql.Leker("general_kivitelezok", "nev", "WHERE id='"+FoAblak.mysql.Leker("munkak", "general", "WHERE id='"+KivalMunka+"'")+"'") + " - " + FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='"+KivalMunka+"'"));
            KatFa.setEnabled(false);
            ujMunkaBtn.setVisible(true);
        }
        else {
            MunkaNevTxt.setVisible(false);
            ujMunkaBtn.setVisible(false);
            munka.setVisible(false);
            KatFa.setEnabled(true);
            ujMunkaBtn.setVisible(false);
        }
        
    }
    
    public void EmberekHozzaRendel() {
        int vColIndex = 0;
        String[] values = new String[FoAblak.mysql.LekerSzam("alkalmazottak", "WHERE aktiv='1'")];
        
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "alkalmazottak",
            Arrays.asList("nev"),
            "WHERE aktiv='1' ORDER by nev ASC"
        );
        int a = 0;
        for (Map<String, Object> record : records) {
            values[a] = record.get("nev").toString();
            logger.info("Alk: " + record.get("nev").toString() + "\r\n");
            a++;
        }

        JComboBox Lista = new JComboBox(values);
        TableColumn col = EmberekT.getColumnModel().getColumn(0);
        col.setCellEditor(new MyComboBoxEditor(values,Lista,1));
        col.setCellRenderer(new MyComboBoxRenderer(values));
        
        EmberekT.repaint();
        EmberekT.revalidate();
    }
    

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        TorolEmberIcon = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        MentesNap = new javax.swing.JButton();
        jLabel8 = new javax.swing.JLabel();
        NapMaE = new javax.swing.JCheckBox();
        Text = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        EmberekT = new javax.swing.JTable(EmberekM);
        jLabel10 = new javax.swing.JLabel();
        OrakSz = new javax.swing.JTextField();
        UjNapDatum = new javax.swing.JTextField();
        PluszKmTxt = new javax.swing.JLabel();
        PluszKm = new javax.swing.JTextField();
        GepjarmuTxt = new javax.swing.JLabel();
        GepjarmuLista = new javax.swing.JComboBox();
        jButton1 = new javax.swing.JButton();
        UjGepjarmu = new javax.swing.JButton();
        UjAlkBtn = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        UjEmberIcon = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jSeparator3 = new javax.swing.JSeparator();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        jLabel7 = new javax.swing.JLabel();
        MunkaNevTxt = new javax.swing.JLabel();
        munka = new javax.swing.JLabel();
        ujMunkaBtn = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új nap bejegyzése");
        setName("UjNapiBejegyzes"); // NOI18N
        setPreferredSize(new java.awt.Dimension(502, 506));

        TorolEmberIcon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol_ember.png"))); // NOI18N
        TorolEmberIcon.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                TorolEmberIconMouseClicked(evt);
            }
        });

        jLabel5.setFont(new java.awt.Font("Arial", 1, 10)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("<html>H<br>e<br>l<br>y<br>s<br>z<br>í<br>n</html>");

        jLabel6.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(51, 51, 51));
        jLabel6.setText("Dátum:");

        MentesNap.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesNap.setText("Mentés");
        MentesNap.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesNapActionPerformed(evt);
            }
        });

        NapMaE.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        NapMaE.setSelected(true);
        NapMaE.setText("Mai nap");
        NapMaE.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapMaEActionPerformed(evt);
            }
        });

        Text.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text.setForeground(new java.awt.Color(51, 51, 51));
        Text.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Boss.png"))); // NOI18N
        Text.setText("Alkalmazottak napi bejegyzése:");

        EmberekT.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                EmberekTMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(EmberekT);

        jLabel10.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(51, 51, 51));
        jLabel10.setText("Órák száma:");

        OrakSz.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                OrakSzKeyReleased(evt);
            }
        });

        UjNapDatum.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N

        PluszKmTxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        PluszKmTxt.setForeground(new java.awt.Color(51, 51, 51));
        PluszKmTxt.setText("Plusz km:");

        GepjarmuTxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        GepjarmuTxt.setForeground(new java.awt.Color(51, 51, 51));
        GepjarmuTxt.setText("Gépjármű:");

        jButton1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        jButton1.setText("Új munka");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        UjGepjarmu.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjGepjarmu.setText("Új gépjármű");
        UjGepjarmu.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjGepjarmuActionPerformed(evt);
            }
        });

        UjAlkBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjAlkBtn.setText("Új alkalmazott");
        UjAlkBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjAlkBtnActionPerformed(evt);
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

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/vcard.png"))); // NOI18N
        jLabel4.setText("Napi adatok");

        UjEmberIcon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hozaad ember.png"))); // NOI18N
        UjEmberIcon.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                UjEmberIconMouseClicked(evt);
            }
        });

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        jScrollPane2.setViewportView(KatFa);

        jLabel7.setFont(new java.awt.Font("Arial", 1, 10)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(51, 51, 51));
        jLabel7.setText("<html>H<br>e<br>l<br>y<br>s<br>z<br>í<br>n</html>");

        MunkaNevTxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        MunkaNevTxt.setForeground(new java.awt.Color(51, 51, 51));
        MunkaNevTxt.setText("Kiválasztott munka:");

        munka.setText("jLabel1");

        ujMunkaBtn.setText("Új munka kiválasztása");
        ujMunkaBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujMunkaBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(MentesNap)
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jScrollPane1)
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator2))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 119, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjAlkBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjGepjarmu)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(724, 724, 724)
                        .addComponent(jSeparator1, javax.swing.GroupLayout.DEFAULT_SIZE, 24, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel8)
                        .addGap(27, 27, 27))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(Text)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jSeparator3))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(10, 10, 10)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(32, 32, 32)
                                        .addComponent(jLabel6)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(NapMaE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(UjNapDatum))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addComponent(GepjarmuTxt)
                                            .addComponent(jLabel10)
                                            .addComponent(PluszKmTxt)
                                            .addComponent(MunkaNevTxt))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(OrakSz, javax.swing.GroupLayout.PREFERRED_SIZE, 194, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(GepjarmuLista, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(PluszKm, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(munka)))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(10, 10, 10)
                                        .addComponent(ujMunkaBtn)))
                                .addGap(32, 32, 32)
                                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 242, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 7, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(TorolEmberIcon)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjEmberIcon)
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jButton1)
                        .addComponent(UjAlkBtn)
                        .addComponent(UjGepjarmu))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel4)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(NapMaE)
                            .addComponent(UjNapDatum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel6))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(OrakSz, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel10))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(GepjarmuTxt)
                            .addComponent(GepjarmuLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(PluszKmTxt)
                            .addComponent(PluszKm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(MunkaNevTxt)
                            .addComponent(munka))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(ujMunkaBtn)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                .addComponent(Text)
                                .addComponent(TorolEmberIcon))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(40, 40, 40)
                                .addComponent(jSeparator3, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                        .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, 189, Short.MAX_VALUE)
                        .addComponent(jLabel7))
                    .addComponent(UjEmberIcon, javax.swing.GroupLayout.Alignment.TRAILING))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 156, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel8)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesNap)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void MentesNapActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesNapActionPerformed
        TreePath[] teszt = KatFa.getSelectionPaths();
        if(teszt == null) {
            FoAblak.InfoPanel("Hiba - Nincs kiválasztott munka!");
        }
        else if(OrakSz.getText().equals("")) {
            FoAblak.InfoPanel("Hiba - Nem töltötted ki az órák számát!");
        }
        else if(GepjarmuLista.getSelectedIndex() == -1) {
            FoAblak.InfoPanel("Hiba - Nincs hozzárendelt gépjármű!");
        }
        else {
            Calendar DatumK = Calendar.getInstance();
            SimpleDateFormat Atalait = new SimpleDateFormat("yyyy.MM.dd");
            String Datum = Atalait.format(DatumK.getTime());
            String generalId = "";
            String munkaid = "";
            int nemMunka = 0;
            String[] SzetBont = teszt[0].toString().substring(1, teszt[0].toString().length()-1).split(", ");
            if(SzetBont.length == 3 && SzetBont[1].equals("Egyéni megrendelők")) {
                generalId = "2";
                munkaid = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='2'");
            }
            else if(SzetBont.length == 4) {
                generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='"+SzetBont[2]+"'");
                munkaid = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[3]+"' AND general='"+generalId+"'");
            }
            else {
                nemMunka = 1;
            }
            if(!KivalMunka.isEmpty() && !KatFa.isEnabled()) {
                munkaid = KivalMunka;
                generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE id='"+FoAblak.mysql.Leker("munkak", "general", "WHERE id='"+munkaid+"'")+"'");
            }
           
            if(!PluszKm.getText().equals("")) {
                int PluszA = Funkciok.SzovegSzamma(PluszKm.getText());
                int ujkm = PluszA + Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "pluszkm", "WHERE id='"+munkaid+"'"));
                FoAblak.mysql.AdatAtir("munkak", "pluszkm", ujkm + "", "WHERE id='"+munkaid+"'");
            }
            if(FoAblak.mysql.Leker("munkak", "elkezdve", "WHERE id='"+munkaid+"'") == null || FoAblak.mysql.Leker("munkak", "elkezdve", "WHERE id='"+munkaid+"'").equals("")) {
                FoAblak.mysql.AdatAtir("munkak", "elkezdve", Datum, "WHERE id='"+munkaid+"'");
            }
            if(nemMunka == 0) {
                String GeneralNev = FoAblak.mysql.Leker("general_kivitelezok", "nev", "WHERE id='"+generalId+"'");
                String munkaNev = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='"+munkaid+"'");
                int autoId = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("gepjarmu", "id", "WHERE tipus='"+GepjarmuLista.getSelectedItem().toString()+"'"));
                DatumK.set(Funkciok.SzovegSzamma(Datum.split("\\.")[0]), Funkciok.SzovegSzamma(Datum.split("\\.")[1]), Funkciok.SzovegSzamma(Datum.split("\\.")[2]));
                if(!NapMaE.isSelected()) {
                    Datum = UjNapDatum.getText();
                }
                int napokSz = DatumK.getActualMaximum(Calendar.DAY_OF_MONTH);

                for(int b = 0; b < EmberekT.getRowCount(); b++) {
                    if(EmberekT.getValueAt(b, 0) != null) {
                        String oraber = FoAblak.mysql.Leker("alkalmazottak", "Oradij", "WHERE nev='"+EmberekT.getValueAt(b, 0).toString()+"' AND aktiv='1'").replaceAll(" Ft", "");
                        if(EmberekT.getValueAt(b, 1).toString().equals("false")) {
                            oraber = EmberekT.getValueAt(b, 2).toString().replaceAll(" Ft", "");
                        }

                        int jarulekHo = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("alkalmazottak", "jarulek", "WHERE nev='"+EmberekT.getValueAt(b, 0).toString()+"' AND aktiv='1'"));
                        int jarulekNap = jarulekHo / napokSz;
                        String id = FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+EmberekT.getValueAt(b, 0).toString()+"' AND aktiv='1'");
                        FoAblak.mysql.NapBeir(id, oraber, EmberekT.getValueAt(b, 3).toString(), GeneralNev+"("+munkaNev+")", Datum, FoAblak.mysql.Leker("munkak", "id", "WHERE id='"+munkaid+"'"), jarulekNap, autoId);
                        if(b == 1) {
                            FoAblak.mysql.AdatAtir("munkak", "napok", (Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "napok", "WHERE id='"+munkaid+"'"))+1)+"", "WHERE id='"+munkaid+"'");
                        }
                        FoAblak.AblakFrissit("AlkalmazottAdatlap"+id,1);
                    }
                }
                KatFa.setSelectionRow(0);
                OrakSz.setText("");
                while (EmberekM.getRowCount()>1){
                    EmberekM.removeRow(1);
                }
                FoAblak.AblakFrissit("MunkaAdatlap",1);
                FoAblak.AblakFrissit("MunkaLista",1);
                
                FoAblak.AblakFrissit("AlkalmazottLista",1);
                ///EmberekM.addRow(new Object[]{null,true,null,OrakSz.getText()});
                FoAblak.InfoPanel("Siker - Napi bejegyzés sikeressen hozzáadva!");
            }
            else {
                FoAblak.InfoPanel("Hiba - Nincs kiválasztott munka!");
            }
        }
    }//GEN-LAST:event_MentesNapActionPerformed

    private void UjEmberIconMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_UjEmberIconMouseClicked
        SzerkeszthetoSor = -1;
        int alkalmazottakSzama = FoAblak.mysql.LekerSzam("alkalmazottak", "WHERE aktiv='1'");
        int Uhely = 0;

        // Ha több mint egy sor van a táblázatban, keresd meg a következő alkalmazottat
        if (EmberekT.getRowCount() > 1) {
            List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
                "alkalmazottak",
                Arrays.asList("nev"),
                "WHERE aktiv='1' ORDER BY nev"
            );
            for (Map<String, Object> record : records) {
                String nev = record.get("nev").toString();
                if (EmberekT.getValueAt(EmberekT.getRowCount() - 1, 0).equals(nev)) {
                    Uhely++;
                    break;
                }
                Uhely++;
            }

        }

        // Ha az utolsó alkalmazottat elértük, ugorjunk vissza az elsőre
        if (Uhely >= alkalmazottakSzama) {
            Uhely = 0;
        }

        // Új sor hozzáadása
        EmberekM.addRow(new Object[]{null, true, null, OrakSz.getText()});
        EmberekT.setRowSelectionInterval(EmberekM.getRowCount() - 1, EmberekM.getRowCount() - 1);

        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "alkalmazottak",
            Arrays.asList("nev"),
            "WHERE aktiv='1' ORDER BY nev LIMIT " + Uhely + ",100"
        );
        if (!records.isEmpty()) {
            Map<String, Object> record = records.get(0);
            String nev = record.get("nev").toString();
            EmberekM.setValueAt(nev, EmberekM.getRowCount() - 1, 0);

            // Set the current value of the ComboBox in the table editor
            DefaultCellEditor editor = (DefaultCellEditor) EmberekT.getColumnModel().getColumn(0).getCellEditor();
            JComboBox combo = (JComboBox) editor.getComponent();
            combo.setSelectedItem(nev);
        }


    }//GEN-LAST:event_UjEmberIconMouseClicked

    private void NapMaEActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapMaEActionPerformed
        if(!NapMaE.isSelected()) {
            Naptar naptar = new Naptar(FoAblak,UjNapDatum);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            UjNapDatum.setVisible(true);
        }
        else {
            UjNapDatum.setVisible(false);
        }
    }//GEN-LAST:event_NapMaEActionPerformed

    private void OrakSzKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_OrakSzKeyReleased
        for(int s = 0; s < EmberekM.getRowCount(); s++) {
            EmberekM.setValueAt(OrakSz.getText(), s, 3);
        }
    }//GEN-LAST:event_OrakSzKeyReleased

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        UjMunka UjMunka = new UjMunka(FoAblak);
        UjMunka.show();
    }//GEN-LAST:event_jButton1ActionPerformed

    private void UjGepjarmuActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjGepjarmuActionPerformed
        UjGepjarmu UjGepjarmu = new UjGepjarmu(FoAblak);
        UjGepjarmu.show();
    }//GEN-LAST:event_UjGepjarmuActionPerformed

    private void UjAlkBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjAlkBtnActionPerformed
        Ujalkalmazott Alkalmazott = new Ujalkalmazott(FoAblak);
        Alkalmazott.show();
    }//GEN-LAST:event_UjAlkBtnActionPerformed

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

    private void TorolEmberIconMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TorolEmberIconMouseClicked
        if(EmberekM.getRowCount() > 1) {
            EmberekM.removeRow(EmberekM.getRowCount()-1);
        }
    }//GEN-LAST:event_TorolEmberIconMouseClicked

    private void EmberekTMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_EmberekTMouseClicked
        SzerkeszthetoSor = EmberekT.getSelectedRow();
    }//GEN-LAST:event_EmberekTMouseClicked

    private void ujMunkaBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujMunkaBtnActionPerformed
        MunkaNevTxt.setVisible(false);
            ujMunkaBtn.setVisible(false);
            munka.setVisible(false);
            KatFa.setEnabled(true);
            ujMunkaBtn.setVisible(false);
    }//GEN-LAST:event_ujMunkaBtnActionPerformed

    class MyComboBoxRenderer extends JComboBox implements TableCellRenderer {
      public MyComboBoxRenderer(String[] items) {
        super(items);
      }

      public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
          boolean hasFocus, int row, int column) {
        if (isSelected) {
          setForeground(table.getSelectionForeground());
          super.setBackground(table.getSelectionBackground());
        } else {
          setForeground(table.getForeground());
          setBackground(table.getBackground());
        }
        setSelectedItem(value);
        return this;
      }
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

    public class MyComboBoxEditor extends DefaultCellEditor {
    public JComboBox Kombo = null;
    public MyComboBoxEditor(String[] items, final JComboBox kombo, final int tipus) {
        super(kombo);
        Kombo = kombo;

        kombo.addItemListener(new java.awt.event.ItemListener() {
    public void itemStateChanged(java.awt.event.ItemEvent evt) {
            if(kombo.getSelectedIndex() != -1) {
                int vanilyen = 0;
                EmberekT.setValueAt(FoAblak.mysql.Leker("alkalmazottak", "Oradij", "WHERE nev='"+kombo.getSelectedItem()+"' AND aktiv='1'"), EmberekT.getSelectedRow(), 2);
                for(int a = 0; a < EmberekT.getRowCount(); a++) {
                    
                    
                    if(a != EmberekT.getSelectedRow() && EmberekT.getValueAt(a, 0) != null) {
                        String nev = EmberekT.getValueAt(a,0).toString();
                        if(nev.equals(kombo.getSelectedItem()))
                        {
                            vanilyen = 1;
                        }
                    }
                }
                if(vanilyen == 1) {
                    //kombo.setSelectedIndex(kombo.getSelectedIndex()+1);
                    FoAblak.InfoPanel("Már van ilyen hozzáadott alkalmazott!");
                }
                
            }
    }
});
    }
}
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JTable EmberekT;
    private javax.swing.JComboBox GepjarmuLista;
    private javax.swing.JLabel GepjarmuTxt;
    private javax.swing.JTree KatFa;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesNap;
    private javax.swing.JLabel MunkaNevTxt;
    private javax.swing.JCheckBox NapMaE;
    private javax.swing.JTextField OrakSz;
    private javax.swing.JTextField PluszKm;
    private javax.swing.JLabel PluszKmTxt;
    private javax.swing.JLabel Text;
    private javax.swing.JLabel TorolEmberIcon;
    private javax.swing.JButton UjAlkBtn;
    private javax.swing.JLabel UjEmberIcon;
    private javax.swing.JButton UjGepjarmu;
    public javax.swing.JTextField UjNapDatum;
    private javax.swing.JButton jButton1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSeparator jSeparator3;
    private javax.swing.JLabel munka;
    private javax.swing.JButton ujMunkaBtn;
    // End of variables declaration//GEN-END:variables
}
