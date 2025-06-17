package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import FoSzal.WriteXLSX;
import TermekKezeles.DisabledItemsComboBox;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class ArajanlatIras extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(ArajanlatIras.class.getName());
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
    DisabledItemsComboBox box = new DisabledItemsComboBox();
    ArajanlatPanel Panel;
    String FajlEleres = "";
    String FajlNev = "";
    
    String KivalMunka = "";
    public ArajanlatIras(KezeloFelulet foAblak) {
        FoAblak = foAblak;
        Panel = new ArajanlatPanel(FoAblak,this);
        initComponents();
        Indito();
        Beill();
    }
    
    public ArajanlatIras(KezeloFelulet foAblak, String munka) {
        FoAblak = foAblak;
        Panel = new ArajanlatPanel(FoAblak,this);
        initComponents();
        KivalMunka = munka;
        Indito();
        Beill();
    }
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png")));
        Munkak();
        MunkaTipusok();
        KazettasPanel.setVisible(false);
        //KazettasLapok();
    }
    
    public void AblakFrissit(int Tipus) {
        
    }
    
    public void MunkaTipusok() {
        List<String> oszlopok = Arrays.asList("nev", "kategoria");
        String feltetel = "ORDER BY tipus ASC";
        List<Map<String, Object>> folyamatok = FoAblak.mysql.lekerAdatok("munka_folyamatok", oszlopok, feltetel);

        int a = 0;
        for (Map<String, Object> row : folyamatok) {
            String nev = String.valueOf(row.get("nev"));
            String kategoria = String.valueOf(row.get("kategoria"));

            // Kiírás a konzolra
            logger.info(nev + "\r\n");

            // Ha a kategoria "1", speciális módon adjuk hozzá az elemet a box-hoz
            if ("1".equals(kategoria)) {
                if (a == 0) {
                    box.addItem(nev, true, 0);
                } else {
                    box.addItem(nev, true);
                }
                a++;
            } else {
                box.addItem(nev);
            }
        }

    }
    
    public void KazettasLapok() {
        List<String> oszlopok = Arrays.asList("nev", "kategoria");
        String feltetel = "ORDER BY tipus ASC";
        List<Map<String, Object>> folyamatok = FoAblak.mysql.lekerAdatok("munka_folyamatok", oszlopok, feltetel);

        int a = 0;
        for (Map<String, Object> row : folyamatok) {
            String nev = String.valueOf(row.get("nev"));
            String kategoria = String.valueOf(row.get("kategoria"));

            if ("1".equals(kategoria)) {
                if (a == 0) {
                    box.addItem(nev, true, 0);
                } else {
                    box.addItem(nev, true);
                }
                a++;
            } else {
                box.addItem(nev);
            }
        }

    }
    
    private void Munkak() {
        MunkaLista.add("");
        DefaultMutableTreeNode munkak;
        DefaultMutableTreeNode egyeni;
        DefaultMutableTreeNode general;
        munkak = new DefaultMutableTreeNode("Munkák");
        general = new DefaultMutableTreeNode("Generál kivitelezők");
        egyeni = new DefaultMutableTreeNode("Egyéni megrendelők");
        munkak.add(general);
        munkak.add(egyeni);
        // Lekérjük a general_kivitelezok adatokat, ahol a nev nem "Nem generál munka", rendezve név szerint
        List<String> generalCols = Arrays.asList("nev", "id");
        String generalFeltetel = "WHERE nev!='Nem generál munka' ORDER BY nev ASC";
        List<Map<String, Object>> generalKivitelezok = FoAblak.mysql.lekerAdatok("general_kivitelezok", generalCols, generalFeltetel);

        for (Map<String, Object> generalRow : generalKivitelezok) {
            String general_nev = String.valueOf(generalRow.get("nev"));
            String general_id = String.valueOf(generalRow.get("id"));
            DefaultMutableTreeNode General = new DefaultMutableTreeNode(general_nev);
            String elozo = "";

            // Lekérjük a munkak adatokat az adott general_id-hoz, ahol allapot=2, rendezve hozzaDatum DESC
            List<String> munkakCols = Arrays.asList("munkanev");
            String munkakFeltetel = "WHERE general='" + general_id + "' AND allapot='2' ORDER BY hozzaDatum DESC";
            List<Map<String, Object>> munkakData = FoAblak.mysql.lekerAdatok("munkak", munkakCols, munkakFeltetel);

            for (Map<String, Object> munkakRow : munkakData) {
                String munka_nev = String.valueOf(munkakRow.get("munkanev"));
                if (!elozo.equals(munka_nev)) {
                    DefaultMutableTreeNode munka = new DefaultMutableTreeNode(munka_nev);
                    General.add(munka);
                    MunkaLista.add(munka_nev);
                    elozo = munka_nev;
                }
            }

            if (!elozo.equals("")) {
                general.add(General);
            }
        }

        String nem_general_id = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='Nem generál munka'");
        List<String> oszlopok = Arrays.asList("munkanev");
        String feltetel = "WHERE general='" + nem_general_id + "' AND allapot='2' ORDER BY hozzaDatum DESC";

        List<Map<String, Object>> munkakData = FoAblak.mysql.lekerAdatok("munkak", oszlopok, feltetel);
        String elozo = "";
        for (Map<String, Object> row : munkakData) {
            String munka_nev = String.valueOf(row.get("munkanev"));
            if (!elozo.equals(munka_nev)) {
                DefaultMutableTreeNode munka = new DefaultMutableTreeNode(munka_nev);
                egyeni.add(munka);
                MunkaLista.add(munka_nev);
                elozo = munka_nev;
            }
        }

        
        defaultTreeModel = new DefaultTreeModel( munkak );
        KatFa.setModel(defaultTreeModel);
    }
    

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        Gk1 = new javax.swing.ButtonGroup();
        jLabel5 = new javax.swing.JLabel();
        MentesNap = new javax.swing.JButton();
        Text = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        jLabel7 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        haszon = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        retegSzam = new javax.swing.JTextField();
        jLabel10 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        glettValt = new javax.swing.JComboBox();
        jLabel2 = new javax.swing.JLabel();
        munkanev2 = box;
        hulladek = new javax.swing.JComboBox();
        jLabel12 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        szigVastag = new javax.swing.JTextField();
        jLabel14 = new javax.swing.JLabel();
        SzigTipus = new javax.swing.JComboBox();
        FuggTxt = new javax.swing.JLabel();
        Fuggesztes = new javax.swing.JTextField();
        FuggCmTxt = new javax.swing.JLabel();
        FodemTxt = new javax.swing.JLabel();
        Fodem = new javax.swing.JComboBox();
        szamitasBtn = new javax.swing.JButton();
        NormalGk = new javax.swing.JRadioButton();
        ImprGk = new javax.swing.JRadioButton();
        TuzgatloGk = new javax.swing.JRadioButton();
        mm12 = new javax.swing.JRadioButton();
        mm15 = new javax.swing.JRadioButton();
        Gorgeto = new javax.swing.JScrollPane();
        jTable1 = Panel.tabla;
        KazettasPanel = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        KazettasLap = new javax.swing.JComboBox();
        jLabel15 = new javax.swing.JLabel();
        KazettasSzerkezet = new javax.swing.JComboBox();
        jLabel8 = new javax.swing.JLabel();
        jLabel16 = new javax.swing.JLabel();
        jLabel17 = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Árajánlat írás");
        setName("ArajanlatIras"); // NOI18N

        jLabel5.setFont(new java.awt.Font("Arial", 1, 10)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("<html>H<br>e<br>l<br>y<br>s<br>z<br>í<br>n</html>");

        MentesNap.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesNap.setText("Mentés");
        MentesNap.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesNapActionPerformed(evt);
            }
        });

        Text.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text.setForeground(new java.awt.Color(51, 51, 51));
        Text.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Boss.png"))); // NOI18N
        Text.setText("Tételek:");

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
        jLabel4.setText("Adatok");

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        jScrollPane2.setViewportView(KatFa);

        jLabel7.setFont(new java.awt.Font("Arial", 1, 10)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(51, 51, 51));
        jLabel7.setText("<html>H<br>e<br>l<br>y<br>s<br>z<br>í<br>n</html>");

        jLabel3.setText("Haszon anyagon:");

        haszon.setText("1200");
        haszon.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                haszonActionPerformed(evt);
            }
        });

        jLabel6.setText("Ft/m2");

        jLabel9.setText("Gk. réteg szám:");

        retegSzam.setText("1");

        jLabel10.setText("/oldal");

        jLabel11.setText("Glett minőség:");

        glettValt.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "Q1", "Q2", "Q3" }));
        glettValt.setSelectedIndex(1);
        glettValt.setToolTipText("");

        jLabel2.setText("Munka pontos megnevezése:");

        munkanev2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                munkanev2ActionPerformed(evt);
            }
        });

        hulladek.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "1%", "2%", "3%", "4%", "5%", "6%", "7%", "8%", "9%", "10%" }));
        hulladek.setSelectedItem("5%");

        jLabel12.setText("Hulladék rászámítás:");

        jLabel13.setText("Szigetelés:");

        szigVastag.setText("0");
        szigVastag.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                szigVastagActionPerformed(evt);
            }
        });

        jLabel14.setText("cm");

        SzigTipus.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Isover Domo Twin 10/5 MPS (18,75m2)", "Isover Eko Double 10/5 (14,4m2)", "Isover Akusto Twin 10/5 MPS (18,75m2)", "Rockwool Multirock (5cm)" }));

        FuggTxt.setText("Függesztési mélység:");

        Fuggesztes.setText("0");
        Fuggesztes.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                FuggesztesKeyReleased(evt);
            }
        });

        FuggCmTxt.setText("cm");

        FodemTxt.setText("Födém:");

        Fodem.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Fa", "Beton" }));

        szamitasBtn.setText("Hozzáad");
        szamitasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                szamitasBtnActionPerformed(evt);
            }
        });

        Gk.add(NormalGk);
        NormalGk.setSelected(true);
        NormalGk.setText("Normál gk.");

        Gk.add(ImprGk);
        ImprGk.setText("Impregnált gk.");

        Gk.add(TuzgatloGk);
        TuzgatloGk.setText("Tűzgátló gk.");

        Gk1.add(mm12);
        mm12.setSelected(true);
        mm12.setText("12,5 mm-es");

        Gk1.add(mm15);
        mm15.setText("15 mm-es");

        Gorgeto.setPreferredSize(new java.awt.Dimension(0, 0));
        Gorgeto.setViewportView(jTable1);

        jLabel1.setText("Álmennyezeti lap:");

        KazettasLap.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jLabel15.setText("Álmennyezeti szerkezet:");

        KazettasSzerkezet.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "AMF", "Rigips Quick-lock" }));

        javax.swing.GroupLayout KazettasPanelLayout = new javax.swing.GroupLayout(KazettasPanel);
        KazettasPanel.setLayout(KazettasPanelLayout);
        KazettasPanelLayout.setHorizontalGroup(
            KazettasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(KazettasPanelLayout.createSequentialGroup()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KazettasLap, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel15)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KazettasSzerkezet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        KazettasPanelLayout.setVerticalGroup(
            KazettasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(KazettasPanelLayout.createSequentialGroup()
                .addGroup(KazettasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(KazettasLap, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel15)
                    .addComponent(KazettasSzerkezet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, Short.MAX_VALUE))
        );

        jLabel8.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jLabel8.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        jLabel8.setText("Üres sor");
        jLabel8.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel8MouseClicked(evt);
            }
        });

        jLabel16.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jLabel16.setText("Félkövér");
        jLabel16.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel16MouseClicked(evt);
            }
        });

        jLabel17.setFont(new java.awt.Font("Tahoma", 2, 11)); // NOI18N
        jLabel17.setText("Dölt");
        jLabel17.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel17MouseClicked(evt);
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
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator2))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text)
                        .addGap(18, 18, 18)
                        .addComponent(jLabel16)
                        .addGap(18, 18, 18)
                        .addComponent(jLabel17)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(11, 11, 11)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel9)
                                    .addComponent(jLabel3)
                                    .addComponent(jLabel11)
                                    .addComponent(jLabel13))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addComponent(haszon)
                                            .addComponent(retegSzam, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(jLabel10)
                                            .addComponent(jLabel6))
                                        .addGap(18, 18, 18)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addGroup(layout.createSequentialGroup()
                                                .addGap(42, 42, 42)
                                                .addComponent(jLabel12))
                                            .addComponent(jLabel2)))
                                    .addComponent(glettValt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(szigVastag, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel14)))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(munkanev2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addGap(40, 40, 40)
                                                .addComponent(FuggTxt))
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(hulladek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                .addComponent(FodemTxt)))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(Fuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(FuggCmTxt))
                                            .addComponent(Fodem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(21, 21, 21)
                                        .addComponent(mm12)
                                        .addGap(45, 45, 45)
                                        .addComponent(mm15))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(NormalGk)
                                        .addGap(18, 18, 18)
                                        .addComponent(ImprGk)
                                        .addGap(18, 18, 18)
                                        .addComponent(TuzgatloGk)))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 96, Short.MAX_VALUE)
                                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(SzigTipus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KazettasPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 242, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(szamitasBtn)
                                .addGap(112, 112, 112)
                                .addComponent(jLabel8)))
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))))
            .addComponent(Gorgeto, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(MentesNap)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(BezarBtn)
                                    .addComponent(KivalasBtn))
                                .addGap(15, 15, 15)
                                .addComponent(jLabel4))
                            .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel7, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGroup(layout.createSequentialGroup()
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(FuggTxt)
                                        .addComponent(Fuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(FuggCmTxt))
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(FodemTxt)
                                        .addComponent(Fodem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGap(12, 12, 12)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(NormalGk)
                                        .addComponent(ImprGk)
                                        .addComponent(TuzgatloGk))
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(mm12)
                                        .addComponent(mm15))))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(haszon, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(jLabel6)
                                            .addComponent(jLabel3))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel9)
                                            .addComponent(retegSzam, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(jLabel10)))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel2)
                                            .addComponent(munkanev2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel12)
                                            .addComponent(hulladek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel11)
                                    .addComponent(glettValt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel13)
                                    .addComponent(szigVastag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel14))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(KazettasPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(SzigTipus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(6, 6, 6))))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(szamitasBtn)
                        .addComponent(jLabel8)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(Text)
                    .addComponent(jLabel16)
                    .addComponent(jLabel17))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Gorgeto, javax.swing.GroupLayout.DEFAULT_SIZE, 229, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesNap))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void MentesNapActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesNapActionPerformed
        TreePath[] mappalista = KatFa.getSelectionPaths();
        String munka = "";
        String munkanev = "";
        String generalId = "";
        if(mappalista != null) {
            String[] SzetBont = mappalista[0].toString().substring(1, mappalista[0].toString().length()-1).split(", ");
            if(SzetBont.length == 3 && SzetBont[1].equals("Egyéni megrendelők")) {
                generalId = "2";
                munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='2'");
                munkanev = SzetBont[2];
            }
            else if(SzetBont.length == 4) {
                generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='"+SzetBont[2]+"'");
                munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[3]+"' AND general='"+generalId+"'");
                munkanev = SzetBont[3];
            }
        }
        if(!munkanev.isEmpty()) {
            try {
                WriteXLSX Fajlba = null;
                String mappa = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='"+generalId+"'") + "/" + FoAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='"+munka+"'")+"/";
                String Minta = "//Borota1/Google Drive/Documents/Minta dokumentumok/Árajánlat_minta.xlsx";
                String Uj = ("//Borota1/Google Drive/Documents/Pályázat/" + mappa + "Árajánlat.xlsx");
                FajlNev = "Árajánlat.xlsx";
                if((new File(Uj)).exists()) {
                    for(int a = 1; a < 10; a++) {
                        Uj = ("//Borota1/Google Drive/Documents/Pályázat/" + mappa + "Árajánlat("+a+").xlsx");
                        FajlNev = "Árajánlat("+a+").xlsx";
                        if(!(new File(Uj)).exists()) {
                            break;
                        }
                    }
                }
                FajlEleres = Uj;
                Fajlba = new WriteXLSX(Minta,Uj);
                String Megrendelo = "";
                if(generalId.equals("2")) {
                    Megrendelo = "";
                }
                else {
                    Megrendelo = FoAblak.mysql.Leker("general_kivitelezok", "nev", "WHERE id='"+generalId+"'");
                }
                int sorszam = 1;
                for(int a = 0; a < Panel.tabla.getRowCount(); a++) {
                    
                    if(!Panel.tabla.getModel().getValueAt(a, 0).toString().isEmpty()) {
                        Fajlba.AdatAtir(2, a+9, Panel.tabla.getModel().getValueAt(a, 0).toString().replaceAll("<html>", "").replaceAll("</html>", "").replaceAll("<br>", ""));
                    }
                    if(!Panel.tabla.getModel().getValueAt(a, 1).toString().isEmpty()) {
                        Fajlba.AdatAtir(1, a+9, sorszam);
                        Fajlba.AdatAtir(3, a+9, Funkciok.SzovegDoublera(Panel.tabla.getModel().getValueAt(a, 1).toString()));
                        sorszam++;
                    }
                    if(!Panel.tabla.getModel().getValueAt(a, 2).toString().isEmpty()) {
                        Fajlba.AdatAtir(4, a+9, Panel.tabla.getModel().getValueAt(a, 2).toString());
                    }
                    if(!Panel.tabla.getModel().getValueAt(a, 3).toString().isEmpty()) {
                        Fajlba.AdatAtir(5, a+9, Funkciok.SzovegDoublera(Panel.tabla.getModel().getValueAt(a, 3).toString().replaceAll(" Ft", "")));
                    }
                    if(!Panel.tabla.getModel().getValueAt(a, 4).toString().isEmpty()) {
                        Fajlba.AdatAtir(6, a+9, Funkciok.SzovegDoublera(Panel.tabla.getModel().getValueAt(a, 4).toString().replaceAll(" Ft", "")));
                    }
                }
                
                
                Fajlba.AdatAtir(4, 0, "Árajánlat: "+Megrendelo);
                Fajlba.AdatAtir(4, 1, FoAblak.mysql.Leker("munkak", "munkacime", "WHERE id='"+munka+"'"));
                Calendar DatumF = Calendar.getInstance();
                SimpleDateFormat Atalakit = new SimpleDateFormat("yyyy-MM-dd");
                
                Fajlba.AdatAtir(1, 69, "Dátum:"+Atalakit.format(DatumF.getTime()));
                for(int a = 0; a < 56-Panel.tabla.getRowCount(); a++) {
                    Fajlba.SorTorles(11+Panel.tabla.getRowCount());
                }
                //Fajlba.AdatAtir(5,0,"Autó megnevezése: " + GepjarmuLista.getSelectedItem());
                Fajlba.UjraSzamol();
                Fajlba.lezaras();
                Desktop.getDesktop().open(new File(Uj));
                new TorlesBelso(FoAblak,this).setVisible(true);
            } catch (IOException ex) {
                Logger.getLogger(ArajanlatIras.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        else {
            FoAblak.InfoPanel("Nincs kiválasztva munka!");
        }
    }//GEN-LAST:event_MentesNapActionPerformed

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

    private void haszonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_haszonActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_haszonActionPerformed

    private void munkanev2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_munkanev2ActionPerformed
        logger.info("kiválasztott: " + munkanev2.getSelectedIndex() + "\r\n");
        if(munkanev2.getSelectedIndex() == 7) {
            haszon.setText("800");
        }
        else {
            haszon.setText("1200");
        }
        if(munkanev2.getSelectedIndex() == 12) {
            KazettasPanel.setVisible(true);
        }
        else
        {
            KazettasPanel.setVisible(false);
        }
        if(munkanev2.getSelectedIndex() == 12 || munkanev2.getSelectedIndex() == 13 || munkanev2.getSelectedIndex() == 14 || munkanev2.getSelectedIndex() == 15 || munkanev2.getSelectedIndex() == 16) {
            FuggCmTxt.setVisible(true);
            FuggTxt.setVisible(true);
            Fuggesztes.setVisible(true);
            FodemTxt.setVisible(true);
            Fodem.setVisible(true);
        }
        else {
            FuggCmTxt.setVisible(false);
            FuggTxt.setVisible(false);
            Fuggesztes.setVisible(false);
            FodemTxt.setVisible(false);
            Fodem.setVisible(false);
        }
        
    }//GEN-LAST:event_munkanev2ActionPerformed

    private void szigVastagActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_szigVastagActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_szigVastagActionPerformed

    private void FuggesztesKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_FuggesztesKeyReleased
        // TODO add your handling code here:
    }//GEN-LAST:event_FuggesztesKeyReleased

    private void szamitasBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_szamitasBtnActionPerformed
        jScrollPane2.show();
        repaint();
        revalidate();
        //Panel.Torol(1);
        String KartonVastag = "12,5 mm";
        if(Gk1.isSelected(mm15.getModel())){
            KartonVastag = "15 mm";
        }
        String GkTipus = "RB Normál karton " + KartonVastag;
        if(Gk.isSelected(ImprGk.getModel())) {
            GkTipus = "RBI Impregnált karton " + KartonVastag;
        }
        else if(Gk.isSelected(TuzgatloGk.getModel())) {
            GkTipus = "RF tüzgátló karton " + KartonVastag;
        }
        //Fal
        if(munkanev2.getSelectedIndex() == 1) {
            Panel.HAdatok = new String[15];
            Panel.AdatSzam = 15;
            Panel.Fal(50,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 2) {
            Panel.HAdatok = new String[15];
            Panel.AdatSzam = 15;
            Panel.Fal(75,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 3) {
            Panel.HAdatok = new String[15];
            Panel.AdatSzam = 15;
            Panel.Fal(100,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        //Előtétfal
        if(munkanev2.getSelectedIndex() == 5) {
            Panel.HAdatok = new String[18];
            Panel.AdatSzam = 18;
            Panel.ElotetFal(0,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 6) {
            Panel.HAdatok = new String[18];
            Panel.AdatSzam = 18;
            Panel.ElotetFal(1,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 7) {
            Panel.HAdatok = new String[18];
            Panel.AdatSzam = 18;
            Panel.ElotetFal(2,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 8) {
            Panel.HAdatok = new String[18];
            Panel.AdatSzam = 18;
            Panel.ElotetFal(50,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 9) {
            Panel.HAdatok = new String[18];
            Panel.AdatSzam = 18;
            Panel.ElotetFal(75,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 10) {
            Panel.HAdatok = new String[18];
            Panel.AdatSzam = 18;
            Panel.ElotetFal(100,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev2.getSelectedIndex() == 12) {
            Panel.HAdatok = new String[21];
            Panel.AdatSzam = 21;
            if(Funkciok.SzovegSzamma(Fuggesztes.getText()) > 12) {
                //Panel.Mennyezet("Léc",2,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
            else {
                //Panel.Mennyezet("Léc",1,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
        }
        
        if(munkanev2.getSelectedIndex() == 11) {
            Panel.HAdatok = new String[21];
            Panel.AdatSzam = 21;
            
            Panel.Kazettas();
            
            /*if(Funkciok.SzovegSzamma(Fuggesztes.getText()) > 12) {
                Panel.Mennyezet("Léc",2,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
            else {
                Panel.Mennyezet("Léc",1,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }*/
        }

    }//GEN-LAST:event_szamitasBtnActionPerformed

    private void jLabel8MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel8MouseClicked
        Panel.UresSor();
    }//GEN-LAST:event_jLabel8MouseClicked

    private void jLabel16MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel16MouseClicked
        Panel.SorVastagon();
    }//GEN-LAST:event_jLabel16MouseClicked

    private void jLabel17MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel17MouseClicked
        Panel.SorDolve();
    }//GEN-LAST:event_jLabel17MouseClicked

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
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JComboBox Fodem;
    private javax.swing.JLabel FodemTxt;
    private javax.swing.JLabel FuggCmTxt;
    private javax.swing.JLabel FuggTxt;
    private javax.swing.JTextField Fuggesztes;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    private javax.swing.JScrollPane Gorgeto;
    private javax.swing.JRadioButton ImprGk;
    private javax.swing.JTree KatFa;
    private javax.swing.JComboBox KazettasLap;
    private javax.swing.JPanel KazettasPanel;
    private javax.swing.JComboBox KazettasSzerkezet;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesNap;
    private javax.swing.JRadioButton NormalGk;
    public javax.swing.JComboBox SzigTipus;
    private javax.swing.JLabel Text;
    private javax.swing.JRadioButton TuzgatloGk;
    public javax.swing.JComboBox glettValt;
    public javax.swing.JTextField haszon;
    public javax.swing.JComboBox hulladek;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JTable jTable1;
    private javax.swing.JRadioButton mm12;
    private javax.swing.JRadioButton mm15;
    private javax.swing.JComboBox munkanev2;
    private javax.swing.JTextField retegSzam;
    private javax.swing.JButton szamitasBtn;
    public javax.swing.JTextField szigVastag;
    // End of variables declaration//GEN-END:variables
}
