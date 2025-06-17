package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import FoSzal.TorlesBelso;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class MunkaLista extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(MunkaLista.class.getName());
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
    String feltetel = "";
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    DefaultTreeModel defaultTreeModel;
    List MunkaLista = new ArrayList();
    Map<String, Object> Munkaadatok = null;
    
    public MunkaLista(KezeloFelulet ablak)
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_white_stack.png")));
        FoAblak = ablak;
        Beill();
        Funkciok.MunkaListaLeker(FoAblak, KatFa, "allapot >= '0'");
        LeirasPanel.setVisible(false);
        MunkaIdTxt.setVisible(false);
        KatFa.addTreeSelectionListener(new TreeSelectionListener() {
            
            public void valueChanged(TreeSelectionEvent e) {
                
                TreePath[] teszt = KatFa.getSelectionPaths();
                if(teszt != null) { 
                    String[] SzetBont = teszt[0].toString().substring(1, teszt[0].toString().length()-1).split(", ");
                    if(SzetBont.length == 3 && SzetBont[1].equals("Egyéni megrendelők")) { 
                        String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='2'"); 
                        AdatokAtir(munkaId); 
                    } 
                    else if(SzetBont.length == 3 && SzetBont[1].equals("Generál kivitelezés")) { 
                        String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='"+FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='Generál kivitelezés'")+"'"); 
                        AdatokAtir(munkaId); 
                    } 
                    else if(SzetBont.length == 4) { 
                        String generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='"+SzetBont[2]+"'"); 
                        String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[3]+"' AND general='"+generalId+"'");
                        
                        AdatokAtir(munkaId);
                    }
                    else {
                        LeirasPanel.setVisible(false);
                        MunkaNev.setText("");
                    }
                }
                
            }
        });
        
    }

    public void AdatokAtir(String munkaId) {
        List<String> oszlopok = Arrays.asList("munkanev", "munkacime", "munkatav", "allapot", "napok", "elkezdve", "befejezve", "pluszkm", "bevetel", "general");
        List<Map<String, Object>> lekerdezes = FoAblak.mysql.lekerAdatok("munkak", oszlopok, "WHERE id='"+munkaId+"'");
        Munkaadatok = lekerdezes.get(0);
        MunkaNevTxt.setText(Munkaadatok.get("munkanev").toString());
        MunkaCimTxt.setText(Munkaadatok.get("munkacime").toString());
        TavolsagTxt.setText(Munkaadatok.get("munkatav").toString());
        MunkaIdTxt.setText(munkaId);
        int allapotK = Funkciok.SzovegSzamma(Munkaadatok.get("allapot").toString());
        String allapot = "Árajánlatra vár";
        if(allapotK == 1) {
            allapot = "Árajánlat elküldve";
        }
        else if(allapotK == 2)
        {
            allapot = "Folyamatban";
        }
        else if(allapotK == 3)
        {
            allapot = "Befejezve, kifizetetlen";
        }
        else if(allapotK == 4)
        {
            allapot = "Befejezve, kifizetett";
        }
        MunkaFazisaTxt.setText(allapot);
        
        NapokTxt.setText(Munkaadatok.get("napok").toString());
        if(Munkaadatok.get("elkezdve") == null) {
            ElkezdveTxt.setText("Még nem lett elkezdve.");
        }
        else {
            ElkezdveTxt.setText(Munkaadatok.get("elkezdve").toString());
        }
        if(Munkaadatok.get("befejezve") == null) {
            BefejezveTxt.setText("Még nem lett befejezve.");
        }
        else {
            if(Munkaadatok.get("befejezve").toString().equals("1970-01-01")) {
                BefejezveTxt.setText("Még nem lett befejezve.");
            }
            else {
                BefejezveTxt.setText(Munkaadatok.get("befejezve").toString());
            }
        }
        LeirasPanel.setVisible(true);
    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            for (int i = MunkaLista.size() - 1; i >= 0; i--) {
                MunkaLista.remove(i);
            }
            Funkciok.MunkaListaLeker(FoAblak, KatFa, "allapot >= '0'");
        }
    }
    
    public void AblakFrissit() {
        for (int i = MunkaLista.size() - 1; i >= 0; i--) {
            MunkaLista.remove(i);
        }
        Funkciok.MunkaListaLeker(FoAblak, KatFa, "allapot >= '0'");
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        UjMunkaBtn = new javax.swing.JButton();
        NapBtn = new javax.swing.JButton();
        Text = new javax.swing.JLabel();
        Text1 = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        MunkaNev = new javax.swing.JTextField();
        MunkaCim = new javax.swing.JTextField();
        Tavolsag1 = new javax.swing.JTextField();
        Tavolsag2 = new javax.swing.JTextField();
        MunkaFazis = new javax.swing.JComboBox();
        HozzaDatum1 = new javax.swing.JTextField();
        HozzaDatum2 = new javax.swing.JTextField();
        Napok1 = new javax.swing.JTextField();
        Napok2 = new javax.swing.JTextField();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        Elkezdve2 = new javax.swing.JTextField();
        Elkezdve1 = new javax.swing.JTextField();
        Befejezve2 = new javax.swing.JTextField();
        Befejezve1 = new javax.swing.JTextField();
        jLabel12 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        jLabel15 = new javax.swing.JLabel();
        jLabel16 = new javax.swing.JLabel();
        profit = new javax.swing.JLabel();
        jLabel18 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        LeirasPanel = new javax.swing.JPanel();
        jLabel17 = new javax.swing.JLabel();
        MunkaNevTxt = new javax.swing.JLabel();
        jLabel20 = new javax.swing.JLabel();
        MunkaCimTxt = new javax.swing.JLabel();
        jLabel22 = new javax.swing.JLabel();
        jLabel23 = new javax.swing.JLabel();
        jLabel24 = new javax.swing.JLabel();
        jLabel25 = new javax.swing.JLabel();
        jLabel26 = new javax.swing.JLabel();
        TavolsagTxt = new javax.swing.JLabel();
        MunkaFazisaTxt = new javax.swing.JLabel();
        NapokTxt = new javax.swing.JLabel();
        ElkezdveTxt = new javax.swing.JLabel();
        BefejezveTxt = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        ujNapBtn = new javax.swing.JButton();
        MegnyitBtn = new javax.swing.JButton();
        SzerkesztBtn = new javax.swing.JButton();
        TorolBtn = new javax.swing.JButton();
        MunkaIdTxt = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Munkák");
        setToolTipText("");
        setName("MunkaLista"); // NOI18N

        UjMunkaBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjMunkaBtn.setText("Új munka");
        UjMunkaBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjMunkaBtnActionPerformed(evt);
            }
        });

        NapBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        NapBtn.setText("Új nap");
        NapBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapBtnActionPerformed(evt);
            }
        });

        Text.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text.setForeground(new java.awt.Color(51, 51, 51));
        Text.setText("Munkáink:");

        Text1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text1.setForeground(new java.awt.Color(51, 51, 51));
        Text1.setText("Keresés:");

        jLabel1.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel1.setText("Munka neve:");

        jLabel2.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel2.setText("Munka címe:");

        jLabel3.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel3.setText("Távolság:");

        jLabel4.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel4.setText("Munka fázisa:");

        jLabel5.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel5.setText("Hozzáadott dátum:");

        jLabel6.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel6.setText("Itt dolgozott napok:");

        jLabel7.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel7.setText("Elkezdve:");

        jLabel8.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel8.setText("Befejezve:");

        MunkaNev.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MunkaNevKeyReleased(evt);
            }
        });

        MunkaCim.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MunkaCimKeyReleased(evt);
            }
        });

        Tavolsag1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Tavolsag1KeyReleased(evt);
            }
        });

        Tavolsag2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Tavolsag2KeyReleased(evt);
            }
        });

        MunkaFazis.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Mind", "Árajánlatra vár", "Árajánlat elküldve", "Folyamatban", "Befejezve, kifizetetlen", "Befejezve, kifizetett" }));
        MunkaFazis.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MunkaFazisActionPerformed(evt);
            }
        });

        HozzaDatum1.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                FeltetelBovites(HozzaDatum1, "hozzaDatum", 1);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                FeltetelBovites(HozzaDatum1, "hozzaDatum", 3);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        HozzaDatum1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                HozzaDatum1MouseClicked(evt);
            }
        });
        HozzaDatum1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                HozzaDatum1KeyReleased(evt);
            }
        });

        HozzaDatum2.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                FeltetelBovites(HozzaDatum2, "hozzaDatum", 2);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                FeltetelBovites(HozzaDatum1, "hozzaDatum", 4);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        HozzaDatum2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                HozzaDatum2MouseClicked(evt);
            }
        });
        HozzaDatum2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                HozzaDatum2KeyReleased(evt);
            }
        });

        Napok1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Napok1KeyReleased(evt);
            }
        });

        Napok2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Napok2KeyReleased(evt);
            }
        });

        jLabel9.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel9.setText("-");

        jLabel10.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel10.setText("-");

        jLabel11.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel11.setText("-");

        Elkezdve2.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                FeltetelBovites(Elkezdve2, "elkezdve", 2);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                FeltetelBovites(Elkezdve2, "elkezdve", 4);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        Elkezdve2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                Elkezdve2MouseClicked(evt);
            }
        });
        Elkezdve2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Elkezdve2KeyReleased(evt);
            }
        });

        Elkezdve1.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                FeltetelBovites(Elkezdve1, "elkezdve", 1);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                FeltetelBovites(Elkezdve1, "elkezdve", 3);
                System.out.print("lefut");
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        Elkezdve1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                Elkezdve1MouseClicked(evt);
            }
        });
        Elkezdve1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Elkezdve1KeyReleased(evt);
            }
        });

        Befejezve2.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                FeltetelBovites(Befejezve2, "befejezve", 2);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                FeltetelBovites(Befejezve2, "befejezve", 4);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        Befejezve2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                Befejezve2MouseClicked(evt);
            }
        });
        Befejezve2.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Befejezve2KeyReleased(evt);
            }
        });

        Befejezve1.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                FeltetelBovites(Befejezve1, "befejezve", 1);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                FeltetelBovites(Befejezve1, "befejezve", 3);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        Befejezve1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                Befejezve1MouseClicked(evt);
            }
        });
        Befejezve1.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Befejezve1KeyReleased(evt);
            }
        });

        jLabel12.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel12.setText("-");

        jLabel13.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel13.setText("-");

        jLabel14.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/find.png"))); // NOI18N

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

        jLabel15.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/page_white_stack.png"))); // NOI18N

        jLabel16.setText("Évi profit:");

        profit.setText("0");

        jLabel18.setText("Ft");

        KatFa.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KatFaMouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(KatFa);

        jLabel17.setText("Munka megnevezése:");

        MunkaNevTxt.setText("jLabel19");

        jLabel20.setText("Munka címe:");

        MunkaCimTxt.setText("jLabel21");

        jLabel22.setText("Távolság:");

        jLabel23.setText("Munka fázisa:");

        jLabel24.setText("Itt dolgozott napok:");

        jLabel25.setText("Elkezdve:");

        jLabel26.setText("Befejezve:");

        TavolsagTxt.setText("jLabel27");

        MunkaFazisaTxt.setText("jLabel28");

        NapokTxt.setText("jLabel29");

        ElkezdveTxt.setText("jLabel30");

        BefejezveTxt.setText("jLabel31");

        ujNapBtn.setText("Új nap hozzárendelése");
        ujNapBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujNapBtnActionPerformed(evt);
            }
        });

        MegnyitBtn.setText("Teljes adatlap megnyitása");
        MegnyitBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MegnyitBtnActionPerformed(evt);
            }
        });

        SzerkesztBtn.setText("Munka szerkesztése");
        SzerkesztBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzerkesztBtnActionPerformed(evt);
            }
        });

        TorolBtn.setText("Munka törlése");
        TorolBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TorolBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(MegnyitBtn)
                    .addComponent(ujNapBtn)
                    .addComponent(SzerkesztBtn)
                    .addComponent(TorolBtn))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(ujNapBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MegnyitBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(SzerkesztBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(TorolBtn)
                .addContainerGap(24, Short.MAX_VALUE))
        );

        MunkaIdTxt.setText("Rejtett munkaid");

        javax.swing.GroupLayout LeirasPanelLayout = new javax.swing.GroupLayout(LeirasPanel);
        LeirasPanel.setLayout(LeirasPanelLayout);
        LeirasPanelLayout.setHorizontalGroup(
            LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(LeirasPanelLayout.createSequentialGroup()
                .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(LeirasPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel26)
                            .addComponent(jLabel25)
                            .addComponent(jLabel24)
                            .addComponent(jLabel23)
                            .addComponent(jLabel22)
                            .addComponent(jLabel20)
                            .addComponent(jLabel17))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(ElkezdveTxt)
                            .addComponent(BefejezveTxt)
                            .addComponent(MunkaNevTxt)
                            .addComponent(MunkaCimTxt)
                            .addComponent(TavolsagTxt)
                            .addComponent(MunkaFazisaTxt)
                            .addComponent(NapokTxt)))
                    .addGroup(LeirasPanelLayout.createSequentialGroup()
                        .addGap(99, 99, 99)
                        .addComponent(MunkaIdTxt)))
                .addGap(131, 131, 131)
                .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        LeirasPanelLayout.setVerticalGroup(
            LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(LeirasPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(LeirasPanelLayout.createSequentialGroup()
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel17)
                            .addComponent(MunkaNevTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel20)
                            .addComponent(MunkaCimTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel22)
                            .addComponent(TavolsagTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel23)
                            .addComponent(MunkaFazisaTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel24)
                            .addComponent(NapokTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel25)
                            .addComponent(ElkezdveTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(LeirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel26)
                            .addComponent(BefejezveTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MunkaIdTxt)))
                .addContainerGap(61, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel14)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Text1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(NapBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjMunkaBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jLabel1, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel3, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel2, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(jLabel15)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(Text)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(Tavolsag1, javax.swing.GroupLayout.PREFERRED_SIZE, 53, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel10, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(Tavolsag2, javax.swing.GroupLayout.PREFERRED_SIZE, 53, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(MunkaNev, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 133, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(MunkaCim, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 133, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(28, 28, 28)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel6)
                            .addComponent(jLabel5)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(HozzaDatum1)
                                    .addComponent(Napok1, javax.swing.GroupLayout.PREFERRED_SIZE, 78, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel9, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(HozzaDatum2)
                                    .addComponent(Napok2, javax.swing.GroupLayout.PREFERRED_SIZE, 78, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(MunkaFazis, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(55, 55, 55)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel8)
                            .addComponent(jLabel7)
                            .addComponent(jLabel16))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                    .addComponent(Befejezve1)
                                    .addComponent(Elkezdve1, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(Elkezdve2, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel13, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(Befejezve2, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE))))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(profit)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel18)))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 271, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(LeirasPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(UjMunkaBtn)
                        .addComponent(NapBtn))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(KivalasBtn)
                        .addComponent(BezarBtn)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(5, 5, 5))
                    .addComponent(Text1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel14, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel1)
                            .addComponent(MunkaNev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel2)
                            .addComponent(MunkaCim, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel3)
                            .addComponent(Tavolsag1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(Tavolsag2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel10)))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel5)
                                    .addComponent(HozzaDatum1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(HozzaDatum2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel9))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel6)
                                    .addComponent(Napok1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(Napok2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel11)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel7)
                                    .addComponent(Elkezdve1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(Elkezdve2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel12))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel8)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(Befejezve1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(Befejezve2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel13)))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel4)
                                .addComponent(MunkaFazis, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel16)
                                .addComponent(profit)
                                .addComponent(jLabel18)))))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text)
                    .addComponent(jLabel15))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(LeirasPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 74, Short.MAX_VALUE))
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                .addGap(17, 17, 17))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjMunkaBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjMunkaBtnActionPerformed
        UjMunka UjMunka = new UjMunka(FoAblak);
        UjMunka.show();
    }//GEN-LAST:event_UjMunkaBtnActionPerformed

    private void NapBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapBtnActionPerformed
        UjNapiBejegyzes UjNapiBejegyzes = new UjNapiBejegyzes(FoAblak);
        UjNapiBejegyzes.show();
    }//GEN-LAST:event_NapBtnActionPerformed

    private void HozzaDatum1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_HozzaDatum1MouseClicked
        Naptar naptar = new Naptar(FoAblak,HozzaDatum1);
        naptar.show();
        FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            naptar.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }//GEN-LAST:event_HozzaDatum1MouseClicked

    private void HozzaDatum2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_HozzaDatum2MouseClicked
        Naptar naptar = new Naptar(FoAblak,HozzaDatum2);
        naptar.show();
        FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            naptar.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }//GEN-LAST:event_HozzaDatum2MouseClicked

    private void Elkezdve1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_Elkezdve1MouseClicked
        Naptar naptar = new Naptar(FoAblak,Elkezdve1);
        naptar.show();
        FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            naptar.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }//GEN-LAST:event_Elkezdve1MouseClicked

    private void Elkezdve2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_Elkezdve2MouseClicked
        Naptar naptar = new Naptar(FoAblak,Elkezdve2);
        naptar.show();
        FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            naptar.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }//GEN-LAST:event_Elkezdve2MouseClicked

    private void Befejezve1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_Befejezve1MouseClicked
        Naptar naptar = new Naptar(FoAblak,Befejezve1);
        naptar.show();
        FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            naptar.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }//GEN-LAST:event_Befejezve1MouseClicked

    private void Befejezve2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_Befejezve2MouseClicked
        Naptar naptar = new Naptar(FoAblak,Befejezve2);
        naptar.show();
        FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            naptar.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }//GEN-LAST:event_Befejezve2MouseClicked

    private void MunkaNevKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MunkaNevKeyReleased
        if(MunkaNev.getText().isEmpty()) {
            if(feltetel.split("munkanev").length > 1) {
                int szama = feltetel.split("munkanev LIKE '%")[1].indexOf("%");
                String ujfeltetel = feltetel.split("munkanev")[0] + "munkanev != '' " + feltetel.split("munkanev LIKE '%")[1].substring(szama+2);
                feltetel = ujfeltetel;
            }
        }
        else{
            if(feltetel.equals("")) {
                feltetel = " AND munkanev LIKE '%"+MunkaNev.getText()+"%'";
            }
            else if(feltetel.split("munkanev").length > 1) {
                int szama = feltetel.split("munkanev LIKE '%")[1].indexOf("%");
                String ujfeltetel = feltetel.split("munkanev")[0] + "munkanev LIKE '%"+MunkaNev.getText()+"%'" + feltetel.split("munkanev LIKE '%")[1].substring(szama+2);
                feltetel = ujfeltetel;
            }
            else {
                feltetel += " AND munkanev LIKE '%"+MunkaNev.getText()+"%'";
            }
        }
        AblakFrissit();
    }//GEN-LAST:event_MunkaNevKeyReleased

    private void MunkaCimKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MunkaCimKeyReleased
        if(feltetel.equals("")) {
            feltetel = " AND munkacime LIKE '%"+MunkaCim.getText()+"%'";
        }
        else if(feltetel.split("munkacime").length > 1) {
            int szama = feltetel.split("munkacime LIKE '%")[1].indexOf("%");
            String ujfeltetel = feltetel.split("munkacime")[0] + "munkacime LIKE '%"+MunkaCim.getText()+"%'" + feltetel.split("munkacime LIKE '%")[1].substring(szama+2);
            feltetel = ujfeltetel;
        }
        else {
            feltetel += " AND munkacime LIKE '%"+MunkaCim.getText()+"%'";
        }
        AblakFrissit();
    }//GEN-LAST:event_MunkaCimKeyReleased

    private void Tavolsag1KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Tavolsag1KeyReleased
        String tartalom = Tavolsag1.getText();
        if(Tavolsag1.getText().equals("")) {
            tartalom = "0";
        }
        if(feltetel.equals("")) {
            feltetel = " AND munkatav >= "+tartalom+" ";
        }
        else if(feltetel.split("munkatav >= ").length > 1) {
            int szama = feltetel.split("munkatav >= ")[1].indexOf(" ");
            String ujfeltetel = feltetel.split("munkatav >= ")[0] + "munkatav >= "+tartalom + feltetel.split("munkatav >= ")[1].substring(szama);
            feltetel = ujfeltetel;
        }
        else {
            feltetel += " AND munkatav >= "+tartalom+" ";
        }
        AblakFrissit();
    }//GEN-LAST:event_Tavolsag1KeyReleased

    private void Tavolsag2KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Tavolsag2KeyReleased
        String tartalom = Tavolsag2.getText();
        if(Tavolsag2.getText().equals("")) {
            tartalom = "10000";
        }
        if(feltetel.equals("")) {
            feltetel = " AND munkatav <= "+tartalom + " ";
        }
        else if(feltetel.split("munkatav <= ").length > 1) {
            int szama = feltetel.split("munkatav <= ")[1].indexOf(" ");
            String ujfeltetel = feltetel.split("munkatav <= ")[0] + "munkatav <= "+tartalom + feltetel.split("munkatav <= ")[1].substring(szama);
            feltetel = ujfeltetel;
        }
        else {
            feltetel += " AND munkatav <= "+tartalom+" ";
        }
        AblakFrissit();
    }//GEN-LAST:event_Tavolsag2KeyReleased

    public void FeltetelBovites(JTextField mezo, String neve, int tipus) {
        if(mezo.getText().length() > 3) {
            if(tipus == 1) {
                if(feltetel.equals("")) {
                    feltetel = " AND "+neve+" >= '"+mezo.getText()+"'";
                }
                else if(feltetel.split(neve+" >= '").length > 1) {
                    int szama = feltetel.split(neve+" >= '")[1].indexOf("'");
                    String ujfeltetel = feltetel.split(neve+" >= '")[0] + neve + " >= '"+mezo.getText()+"'" + feltetel.split(neve+" >= '")[1].substring(szama+1);
                    feltetel = ujfeltetel;
                }
                else {
                    feltetel += " AND "+neve+" >= '"+mezo.getText()+"'";
                }
            }
            else if(tipus == 2) {
                if(feltetel.equals("")) {
                    feltetel = " AND "+neve+" <= '"+mezo.getText()+"'";
                }
                else if(feltetel.split(neve+" <= '").length > 1) {
                    int szama = feltetel.split(neve+" <= '")[1].indexOf("'");
                    String ujfeltetel = feltetel.split(neve+" <= '")[0] + neve + " <= '"+mezo.getText()+"'" + feltetel.split(neve+" <= '")[1].substring(szama+1);
                    feltetel = ujfeltetel;
                }
                else {
                    feltetel += " AND "+neve+" <= '"+mezo.getText()+"'";
                }
            }
            else if(tipus == 3) {
                if(feltetel.split(neve+" >= '").length > 1) {
                    int szama = feltetel.split(neve+" >= '")[1].indexOf("'");
                    String ujfeltetel = feltetel.split(neve+" >= '")[0] + feltetel.split(neve+" >= '")[1].substring(szama+1);
                    feltetel = ujfeltetel;
                }
            }
            else if(tipus == 4) {
                if(feltetel.split(neve+" <= '").length > 1) {
                    int szama = feltetel.split(neve+" <= '")[1].indexOf("'");
                    String ujfeltetel = feltetel.split(neve+" <= '")[0] + feltetel.split(neve+" <= '")[1].substring(szama+1);
                    feltetel = ujfeltetel;
                }
            }
            AblakFrissit();
        }
    }
    
    private void HozzaDatum1KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_HozzaDatum1KeyReleased
        HozzaDatum1.setText("");
        if(evt.getKeyCode() != 8) {
            Naptar naptar = new Naptar(FoAblak,Elkezdve1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }//GEN-LAST:event_HozzaDatum1KeyReleased

    private void HozzaDatum2KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_HozzaDatum2KeyReleased
        HozzaDatum2.setText("");
        if(evt.getKeyCode() != 8) {
            Naptar naptar = new Naptar(FoAblak,Elkezdve1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }//GEN-LAST:event_HozzaDatum2KeyReleased

    private void Elkezdve1KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Elkezdve1KeyReleased
        Elkezdve1.setText("");
        if(evt.getKeyCode() != 8) {
            Naptar naptar = new Naptar(FoAblak,Elkezdve1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }//GEN-LAST:event_Elkezdve1KeyReleased

    private void Elkezdve2KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Elkezdve2KeyReleased
        Elkezdve2.setText("");
                if(evt.getKeyCode() != 8) {
            Naptar naptar = new Naptar(FoAblak,Elkezdve1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }//GEN-LAST:event_Elkezdve2KeyReleased

    private void Befejezve1KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Befejezve1KeyReleased
        Befejezve1.setText("");
        if(evt.getKeyCode() != 8) {
            Naptar naptar = new Naptar(FoAblak,Elkezdve1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }//GEN-LAST:event_Befejezve1KeyReleased

    private void Befejezve2KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Befejezve2KeyReleased
        Befejezve2.setText("");
        if(evt.getKeyCode() != 8) {
            Naptar naptar = new Naptar(FoAblak,Elkezdve1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
    }//GEN-LAST:event_Befejezve2KeyReleased

    private void Napok1KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Napok1KeyReleased
        String tartalom = Napok1.getText();
        if(Napok1.getText().equals("")) {
            tartalom = "0";
        }
        if(feltetel.equals("")) {
            feltetel = " AND napok >= "+tartalom+" ";
        }
        else if(feltetel.split("napok >= ").length > 1) {
            int szama = feltetel.split("napok >= ")[1].indexOf(" ");
            String ujfeltetel = feltetel.split("napok >= ")[0] + "napok >= "+tartalom + feltetel.split("napok >= ")[1].substring(szama);
            feltetel = ujfeltetel;
        }
        else {
            feltetel += " AND napok >= "+tartalom+" ";
        }
        AblakFrissit();
    }//GEN-LAST:event_Napok1KeyReleased

    private void Napok2KeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Napok2KeyReleased
        String tartalom = Napok2.getText();
        if(Napok2.getText().equals("")) {
            tartalom = "10000";
        }
        if(feltetel.equals("")) {
            feltetel = " AND napok <= "+tartalom + " ";
        }
        else if(feltetel.split("napok <= ").length > 1) {
            int szama = feltetel.split("napok <= ")[1].indexOf(" ");
            String ujfeltetel = feltetel.split("napok <= ")[0] + "napok <= "+tartalom + feltetel.split("napok <= ")[1].substring(szama);
            feltetel = ujfeltetel;
        }
        else {
            feltetel += " AND napok <= "+tartalom+" ";
        }
        AblakFrissit();
    }//GEN-LAST:event_Napok2KeyReleased

    private void MunkaFazisActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MunkaFazisActionPerformed
        int ertek = MunkaFazis.getSelectedIndex() - 1;
        
        if(ertek != -1) {
            if(feltetel.equals("")) {
                feltetel = " AND allapot='"+ertek + "' ";
            }
            else if(feltetel.split("allapot='").length > 1) {
                int szama = feltetel.split("allapot='")[1].indexOf("'")+1;
                String ujfeltetel = feltetel.split("allapot='")[0] + "allapot='"+ertek + feltetel.split("allapot='")[1].substring(szama)+"'";
                logger.info("ez a régi: " + feltetel.split("allapot='")[0] + " - " + feltetel.split("allapot='")[1].substring(szama)+ "\r\n");
                feltetel = ujfeltetel;
            }
            else {
                feltetel += " AND allapot='"+ertek+"' ";
            }
        }
        else {
            if(feltetel.split(" AND allapot='").length > 1) {
                if(feltetel.length() < 20) {
                    feltetel = "";
                }
                else {
                    int szama = feltetel.split(" AND allapot='")[1].indexOf("'")+1;
                    String ujfeltetel = feltetel.split(" AND allapot='")[0] + feltetel.split(" AND allapot='")[1].substring(szama+1);
                    feltetel = ujfeltetel;
                }
            }
            else if(feltetel.split("AND allapot='").length > 1) {
                if(feltetel.length() < 20) {
                    feltetel = "";
                }
                else {
                    int szama = feltetel.split("AND allapot='")[1].indexOf("'")+1;
                    String ujfeltetel = "";
                    if(feltetel.split("AND allapot='")[1].substring(szama).length() > 3) {
                        ujfeltetel = feltetel.split("AND allapot='")[0] + "AND " + feltetel.split("AND allapot='")[1].substring(szama+6);
                    }
                    else {
                        ujfeltetel = "";
                    }
                    feltetel = ujfeltetel;
                }
            }
        }
        AblakFrissit();
        logger.info(feltetel + " \r\n");
    }//GEN-LAST:event_MunkaFazisActionPerformed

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

    private void MegnyitBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MegnyitBtnActionPerformed
        MunkaAdatlap MunkaAdatlap = new MunkaAdatlap(FoAblak,MunkaIdTxt.getText());
        MunkaAdatlap.AdatlapModosit(Munkaadatok);
        MunkaAdatlap.show();
        MunkaAdatlap.Beill();
    }//GEN-LAST:event_MegnyitBtnActionPerformed

    private void SzerkesztBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_SzerkesztBtnActionPerformed
        String id = MunkaIdTxt.getText();
        String nev = MunkaNevTxt.getText();
        String cim = MunkaCimTxt.getText();
        MunkaSzerkeszt MunkaSzerkeszt = new MunkaSzerkeszt(FoAblak, id, nev, cim);
        MunkaSzerkeszt.show();
    }//GEN-LAST:event_SzerkesztBtnActionPerformed

    private void TorolBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TorolBtnActionPerformed
        String tipus = MunkaNevTxt.getText() + "/" + MunkaCimTxt.getText();
        new TorlesBelso(FoAblak,tipus,5).setVisible(true);
    }//GEN-LAST:event_TorolBtnActionPerformed

    private void ujNapBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujNapBtnActionPerformed
        UjNapiBejegyzes UjNapiBejegyzes = new UjNapiBejegyzes(FoAblak,MunkaIdTxt.getText());
        UjNapiBejegyzes.show();
    }//GEN-LAST:event_ujNapBtnActionPerformed

    private void KatFaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KatFaMouseClicked
        if(evt.getClickCount() == 2) {
            if(KatFa.getLastSelectedPathComponent().toString().equals(MunkaNevTxt.getText())) {
            MunkaAdatlap MunkaAdatlap = new MunkaAdatlap(FoAblak,MunkaIdTxt.getText());
            MunkaAdatlap.AdatlapModosit(Munkaadatok);
            MunkaAdatlap.show();
            MunkaAdatlap.Beill();
            }
        }
    }//GEN-LAST:event_KatFaMouseClicked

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
    private javax.swing.JTextField Befejezve1;
    private javax.swing.JTextField Befejezve2;
    private javax.swing.JLabel BefejezveTxt;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JTextField Elkezdve1;
    private javax.swing.JTextField Elkezdve2;
    private javax.swing.JLabel ElkezdveTxt;
    private javax.swing.JTextField HozzaDatum1;
    private javax.swing.JTextField HozzaDatum2;
    private javax.swing.JTree KatFa;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JPanel LeirasPanel;
    private javax.swing.JButton MegnyitBtn;
    private javax.swing.JTextField MunkaCim;
    private javax.swing.JLabel MunkaCimTxt;
    private javax.swing.JComboBox MunkaFazis;
    private javax.swing.JLabel MunkaFazisaTxt;
    private javax.swing.JLabel MunkaIdTxt;
    private javax.swing.JTextField MunkaNev;
    private javax.swing.JLabel MunkaNevTxt;
    private javax.swing.JButton NapBtn;
    private javax.swing.JTextField Napok1;
    private javax.swing.JTextField Napok2;
    private javax.swing.JLabel NapokTxt;
    private javax.swing.JButton SzerkesztBtn;
    private javax.swing.JTextField Tavolsag1;
    private javax.swing.JTextField Tavolsag2;
    private javax.swing.JLabel TavolsagTxt;
    private javax.swing.JLabel Text;
    private javax.swing.JLabel Text1;
    private javax.swing.JButton TorolBtn;
    private javax.swing.JButton UjMunkaBtn;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel24;
    private javax.swing.JLabel jLabel25;
    private javax.swing.JLabel jLabel26;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel2;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    public javax.swing.JLabel profit;
    private javax.swing.JButton ujNapBtn;
    // End of variables declaration//GEN-END:variables
}
