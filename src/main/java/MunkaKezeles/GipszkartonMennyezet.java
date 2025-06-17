package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import javax.swing.table.DefaultTableModel;

public class GipszkartonMennyezet extends javax.swing.JPanel {
    private static final Logger logger = Logger.getLogger(GipszkartonMennyezet.class.getName());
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
    double MennyezetHosszusag;
    double MennyezetSzelesseg;
    double MennyezetNegyzet;
    double fuggesztesMelyseg;
    
    double tabla;
    double retegekSzama;
    double tablaszam;
    double tablanegyzet;
    double hulladekSzazaleka;
    double cdprofilSzal;
    double cdprofilMeter1;
    double cdprofilMeter2;
    double cdprofilMeter3;
    double femcsavar1;
    double femcsavar2;
    int direktfuggeszto;
    double valasztottPalca;
    
    public GipszkartonMennyezet(KezeloFelulet ablak) {
        initComponents();
        FoAblak = ablak;
        GKMennyezetPanel.setVisible(false);
        
    }


    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        MSzelesseg = new javax.swing.JTextField();
        MHosszusag = new javax.swing.JTextField();
        Mnegyzet = new javax.swing.JTextField();
        Mszerkezete = new javax.swing.JComboBox();
        Mbordazat = new javax.swing.JComboBox();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        Mhulladek = new javax.swing.JComboBox();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        Mkartonmeret = new javax.swing.JComboBox();
        jLabel11 = new javax.swing.JLabel();
        MretegekSzama = new javax.swing.JComboBox();
        Mfuggesztes = new javax.swing.JTextField();
        MszamitasBTN = new javax.swing.JButton();
        mennyezetPanel = new javax.swing.JPanel();
        jLabel12 = new javax.swing.JLabel();
        hosszusagkep = new javax.swing.JLabel();
        magassagkep = new javax.swing.JLabel();
        falNegyzet = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        suritettborda = new javax.swing.JLabel();
        suritettborda1 = new javax.swing.JLabel();
        suritettborda2 = new javax.swing.JLabel();
        jLabel13 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        retegek = new javax.swing.JLabel();
        GKMennyezetPanel = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        MennyezetTablazat = new javax.swing.JTable();

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(51, 51, 51));
        jLabel1.setText("Mennyezet szélesség:");

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(0, 102, 153));
        jLabel2.setText("A mennyezet méretei:");

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Mennyezet hosszúság:");

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setText("Mennyezet szerkezete:");

        jLabel6.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(51, 51, 51));
        jLabel6.setText("Sűrített bordázat?:");

        MSzelesseg.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MSzelessegKeyReleased(evt);
            }
        });

        MHosszusag.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MHosszusagKeyReleased(evt);
            }
        });

        Mnegyzet.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MnegyzetKeyReleased(evt);
            }
        });

        Mszerkezete.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "fémváz szerkezet", "lécváz szerkezet" }));

        Mbordazat.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nem", "Igen" }));

        jLabel7.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(51, 51, 51));
        jLabel7.setText("Függesztési mélység:");

        jLabel8.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(51, 51, 51));
        jLabel8.setText("Hulladék rászámítás %:");

        Mhulladek.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10" }));

        jLabel9.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(0, 102, 153));
        jLabel9.setText("Gipszkarton adatok:");

        jLabel10.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(51, 51, 51));
        jLabel10.setText("Gipszkarton mérete:");

        Mkartonmeret.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "1,20M * 2M", "1,25M * 2M" }));

        jLabel11.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(51, 51, 51));
        jLabel11.setText("Rétegek száma:");

        MretegekSzama.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "1", "2" }));

        MszamitasBTN.setText("Számítás");
        MszamitasBTN.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MszamitasBTNActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout mennyezetPanelLayout = new javax.swing.GroupLayout(mennyezetPanel);
        mennyezetPanel.setLayout(mennyezetPanelLayout);
        mennyezetPanelLayout.setHorizontalGroup(
            mennyezetPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        mennyezetPanelLayout.setVerticalGroup(
            mennyezetPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 344, Short.MAX_VALUE)
        );

        jLabel12.setText("(cm)");

        hosszusagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szelesseg.png"))); // NOI18N

        magassagkep.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/magasssag.png"))); // NOI18N

        falNegyzet.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        falNegyzet.setForeground(new java.awt.Color(0, 102, 153));
        falNegyzet.setText("<html><u>Mennyezet teljes  m</u><sup>2</sup>:</html>");

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(0, 102, 153));
        jLabel4.setText("A mennyezet adatai:");

        suritettborda.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hammer.png"))); // NOI18N

        suritettborda1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/suritettborda.png"))); // NOI18N

        suritettborda2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/text_horizontalrule.png"))); // NOI18N

        jLabel13.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hulladek.png"))); // NOI18N

        jLabel14.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/gipszmerete.png"))); // NOI18N

        retegek.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/retegekszama.png"))); // NOI18N

        MennyezetTablazat.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Anyag", "Anyag szükséglet I", "Anyag szükséglet II"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(MennyezetTablazat);

        javax.swing.GroupLayout GKMennyezetPanelLayout = new javax.swing.GroupLayout(GKMennyezetPanel);
        GKMennyezetPanel.setLayout(GKMennyezetPanelLayout);
        GKMennyezetPanelLayout.setHorizontalGroup(
            GKMennyezetPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(GKMennyezetPanelLayout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 885, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 33, Short.MAX_VALUE))
        );
        GKMennyezetPanelLayout.setVerticalGroup(
            GKMennyezetPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(GKMennyezetPanelLayout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 92, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(GKMennyezetPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(897, 897, 897)
                        .addComponent(mennyezetPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(jSeparator2))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(suritettborda)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel5))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(suritettborda1, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel6))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addGroup(layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                    .addGroup(layout.createSequentialGroup()
                                                        .addGap(3, 3, 3)
                                                        .addComponent(magassagkep)
                                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                        .addComponent(jLabel1))
                                                    .addComponent(jLabel4))
                                                .addGap(4, 4, 4)
                                                .addComponent(MSzelesseg, javax.swing.GroupLayout.PREFERRED_SIZE, 123, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addGap(10, 10, 10)
                                                .addComponent(hosszusagkep)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(jLabel3))
                                            .addGroup(layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                    .addComponent(Mszerkezete, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel13, javax.swing.GroupLayout.Alignment.TRAILING)
                                                                        .addComponent(suritettborda2, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE))
                                                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel8)
                                                                        .addComponent(jLabel7))
                                                                    .addGap(20, 20, 20))
                                                                .addGroup(layout.createSequentialGroup()
                                                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addGroup(layout.createSequentialGroup()
                                                                            .addComponent(jLabel14)
                                                                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                            .addComponent(jLabel10))
                                                                        .addComponent(jLabel9))
                                                                    .addGap(36, 36, 36)))
                                                            .addGroup(layout.createSequentialGroup()
                                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                    .addComponent(MszamitasBTN)
                                                                    .addGroup(layout.createSequentialGroup()
                                                                        .addComponent(retegek)
                                                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                        .addComponent(jLabel11)))
                                                                .addGap(60, 60, 60)))
                                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                                            .addComponent(Mkartonmeret, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                            .addComponent(Mfuggesztes)
                                                            .addComponent(Mhulladek, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                            .addComponent(MretegekSzama, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                            .addComponent(Mbordazat, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(jLabel12)
                                                .addGap(91, 91, 91)))
                                        .addGap(28, 28, 28)
                                        .addComponent(MHosszusag, javax.swing.GroupLayout.PREFERRED_SIZE, 123, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(Mnegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, 123, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                .addGap(138, 138, 138)))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jSeparator2))
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(falNegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(Mnegyzet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(3, 3, 3)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(magassagkep)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel1)
                                .addComponent(MSzelesseg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel3)
                                .addComponent(MHosszusag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(hosszusagkep))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(suritettborda)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel5)
                        .addComponent(Mszerkezete, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 14, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(Mbordazat, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(suritettborda1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(Mfuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel7)
                        .addComponent(jLabel12))
                    .addComponent(suritettborda2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel13)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel8)
                        .addComponent(Mhulladek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(7, 7, 7)
                .addComponent(jLabel9)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addComponent(jLabel14))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel10)
                            .addComponent(Mkartonmeret, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(MretegekSzama, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel11))
                    .addComponent(retegek))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MszamitasBTN)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 46, Short.MAX_VALUE)
                        .addComponent(mennyezetPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(47, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(GKMennyezetPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void MszamitasBTNActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MszamitasBTNActionPerformed
       if(MSzelesseg.getText().equals("") || MHosszusag.getText().equals("") || Mnegyzet.getText().equals(""))
       {
           FoAblak.InfoPanel("Négyzetméter számításhoz adatok kellenek!");
       }
       else if(Mfuggesztes.getText().equals(""))
       {
           FoAblak.InfoPanel("Meg kell adni a függesztési mélységet!");
       }
       else
       {
           MennyezetSzelesseg = Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")); //mennyezet szélesség
           MennyezetHosszusag = Funkciok.SzovegDoublera(MHosszusag.getText().toString().replaceAll(",", ".")); //mennyezet hosszúság
           
           if(MszamitasBTN.getText().equals("Számítás")) {
               
               MennyezetNegyzet = 0.0;
               tablaszam = 0;
               tablanegyzet = 0;
               tabla = 0;
               hulladekSzazaleka = 0;
               direktfuggeszto = 0;
               
               TablaMegjelenitt();
               //A tábla nem szerkeszthető
               Blokkolas();
               //Módosítjuk a gombot: Szerkesztés
               MszamitasBTN.setText("Szerkesztés");
           }
           //A megnyomott gomb: Szerkesztés
            else
            {
                MennyezetNegyzet = 0.0;
                tablaszam = 0;
                tablanegyzet = 0;
                tabla = 0;
                hulladekSzazaleka = 0;
                direktfuggeszto = 0;
                
                //Eltüntetjük a válaszfal Táblázatot
                GKMennyezetPanel.setVisible(false);

                //Engedélyezzük a mezőket
                Engedelyezes();

                //Visszaírjuk a gombot: Számítás
                MszamitasBTN.setText("Számítás");
            }
       }
    }//GEN-LAST:event_MszamitasBTNActionPerformed

    public void Blokkolas()
    {
        MSzelesseg.setEnabled(false);
        MHosszusag.setEnabled(false);
        Mnegyzet.setEnabled(false);
        Mszerkezete.setEnabled(false);
        Mbordazat.setEnabled(false);
        Mfuggesztes.setEnabled(false);
        Mhulladek.setEnabled(false);
        Mkartonmeret.setEnabled(false);
        MretegekSzama.setEnabled(false);
    }
    public void Engedelyezes()
    {
        MSzelesseg.setEnabled(true);
        MHosszusag.setEnabled(true);
        Mnegyzet.setEnabled(true);
        Mszerkezete.setEnabled(true);
        Mbordazat.setEnabled(true);
        Mfuggesztes.setEnabled(true);
        Mhulladek.setEnabled(true);
        Mkartonmeret.setEnabled(true);
        MretegekSzama.setEnabled(true);
    }
    
    private void MSzelessegKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MSzelessegKeyReleased
        //Ha hosszusag mezőbene van adat:
        if(!MHosszusag.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            Mnegyzet.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(MHosszusag.getText().toString().replaceAll(",", ".")))));
        }
        else if(!Mnegyzet.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            MHosszusag.setText(String.valueOf(Funkciok.SzovegDoublera(Mnegyzet.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", "."))));
        }
    }//GEN-LAST:event_MSzelessegKeyReleased

    private void MHosszusagKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MHosszusagKeyReleased
         //Ha szélesség mezőbene van adat:
        if(!MSzelesseg.getText().equals(""))
        {
            //Módosítjuk a négyzetméter mezőt
            Mnegyzet.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")) * Funkciok.SzovegDoublera(MHosszusag.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_MHosszusagKeyReleased

    private void MnegyzetKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MnegyzetKeyReleased
        //Ha magasság mezőbene van adat:
        if(!MSzelesseg.getText().equals(""))
        {
            //Módosítjuk a hosszúság mezőt
            MHosszusag.setText(String.valueOf(tizedesjegy(Funkciok.SzovegDoublera(Mnegyzet.getText().toString().replaceAll(",", ".")) / Funkciok.SzovegDoublera(MSzelesseg.getText().toString().replaceAll(",", ".")))));
        }
    }//GEN-LAST:event_MnegyzetKeyReleased

    public void TablaMegjelenitt() { 
        GKMennyezetPanel.setVisible(true);
        MennyezetNegyzet = Funkciok.SzovegDoublera(Mnegyzet.getText());
        
        
         //Létrehozzuk a táblázatot
        DefaultTableModel model = (DefaultTableModel) MennyezetTablazat.getModel();
        
        //Üritjük a tábla tartalmát
        for (int i = model.getRowCount() - 1; i >= 0; i--)
        {
            model.removeRow(i);
        }
        
        fuggeszto(); //Kiválasztjuk a megfelelő függesztőt
        GkTablaSzamitas(); //Kiszámoljuk a táblák számát
        hulladekVizsgalata();
        
        //Kiszámoljuk az anyagot
        cdprofilMeter1 = MennyezetNegyzet * 2.5; //nincs függesztés
        cdprofilMeter2 = MennyezetNegyzet * 3.8;//dupla szerkezet
        cdprofilMeter3 = MennyezetNegyzet * 4;//dupla szerkezet
        femcsavar1 = tablaszam * 25; //1rtg
        femcsavar2 = tablaszam * 15; //2rtg
        
        if(Mszerkezete.getSelectedItem() == "fémváz szerkezet")
        {
            //Megjelenítjük a kész táblázatot FÉMVÁZ szerkezetre
            model.addRow(new Object[]{"Gipszkarton lap", tizedesjegy(tablaszam) + " tábla", tizedesjegy(tablanegyzet) +  " m2"});
            model.addRow(new Object[]{"UD profil",(tizedesjegy(MennyezetNegyzet * 0.9) / 3) + " szál", (tizedesjegy(MennyezetNegyzet * 0.9) + " méter")});
            model.addRow(new Object[]{"UD - 6/40-es dübel", (tizedesjegy(MennyezetNegyzet * 1.8) + " db")});
            if(direktfuggeszto == 1)
            {
                if(MretegekSzama.getSelectedIndex() == 0)
                {
                    model.addRow(new Object[]{"CD profil", (tizedesjegy(cdprofilMeter1 / 4) + " szál"), (tizedesjegy(cdprofilMeter1) + " méter")});
                    model.addRow(new Object[]{"CD toldó", (tizedesjegy(MennyezetNegyzet * 0.5) + " db")});
                    model.addRow(new Object[]{"CD keresztösszekötő", "Nincs rá szükség!"});
                    model.addRow(new Object[]{"25mm-es fémcsavar", tizedesjegy(femcsavar1) + " db"});
                    model.addRow(new Object[]{"Direktfüggesztő", (tizedesjegy(MennyezetNegyzet * 2) + " db")});
                    model.addRow(new Object[]{"Opel csavar", (tizedesjegy(MennyezetNegyzet * 2) * 2 + " db")});
                    model.addRow(new Object[]{"Facsavar (rögzitéshez)", (tizedesjegy(MennyezetNegyzet * 2) * 2 + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.3) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    
                }
                
                else
                {
                    model.addRow(new Object[]{"CD profil", (tizedesjegy(cdprofilMeter3 / 4) + " szál"), (tizedesjegy(cdprofilMeter3) + " méter")});
                    model.addRow(new Object[]{"CD toldó", (tizedesjegy(MennyezetNegyzet * 0.5) + " db")});
                    model.addRow(new Object[]{"CD keresztösszekötő", "Nincs rá szükség!"});
                    model.addRow(new Object[]{"25mm-es fémcsavar", tizedesjegy(femcsavar2) + " db"});
                    model.addRow(new Object[]{"35mm-es fémcsavar", tizedesjegy(tablaszam) * 25 + " db"});
                    model.addRow(new Object[]{"Direktfüggesztő", (tizedesjegy(MennyezetNegyzet * 2) + " db")});
                    model.addRow(new Object[]{"Facsavar (rögzitéshez)", (tizedesjegy(MennyezetNegyzet * 2) * 2 + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.3) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                }
            }
            else
            {
                if(MretegekSzama.getSelectedIndex() == 0)
                {
                    //1 Rétegű mennyezet burkolás
                    model.addRow(new Object[]{"CD profil", (tizedesjegy(cdprofilMeter2 / 4) + " szál"), (tizedesjegy(cdprofilMeter2) + " méter")});
                    model.addRow(new Object[]{"CD toldó", (tizedesjegy(MennyezetNegyzet * 0.6) + " db")});
                    model.addRow(new Object[]{"CD keresztösszekötő", (tizedesjegy(MennyezetNegyzet * 3) + " db")});
                    model.addRow(new Object[]{"25mm-es fémcsavar", tizedesjegy(femcsavar1) + " db"});
                    model.addRow(new Object[]{"Pálca " + valasztottPalca + " cm", (tizedesjegy(MennyezetNegyzet * 1.1) + " db")});
                    model.addRow(new Object[]{"beütőék / lyukas dübel", (tizedesjegy(MennyezetNegyzet * 1.1) + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.3) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                }
                else
                {
                    //2 Rétegű mennyezet burkolás
                    model.addRow(new Object[]{"CD profil", (tizedesjegy(cdprofilMeter3 / 4) + " szál"), (tizedesjegy(cdprofilMeter3) + " méter")});
                    model.addRow(new Object[]{"CD toldó", (tizedesjegy(MennyezetNegyzet * 0.7) + " db")});
                    model.addRow(new Object[]{"CD keresztösszekötő", (tizedesjegy(MennyezetNegyzet * 3) + " db")});
                    model.addRow(new Object[]{"25mm-es fémcsavar", tizedesjegy(femcsavar2) + " db"});
                    model.addRow(new Object[]{"35mm-es fémcsavar", tizedesjegy(tablaszam) * 25 + " db"});
                    model.addRow(new Object[]{"Pálca " + valasztottPalca + " cm", (tizedesjegy(MennyezetNegyzet * 1.6) + " db")});
                    model.addRow(new Object[]{"beütőék / lyukas dübel", (tizedesjegy(MennyezetNegyzet * 1.6) + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.5) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                }
            }
            model.addRow(new Object[]{"Hézegerősítő szallag", (tizedesjegy(MennyezetNegyzet * 1.6) + " m")});
            model.addRow(new Object[]{"Szigetelés", (tizedesjegy(MennyezetNegyzet * 1) + " m2")});
        }
        
        
        else if(Mszerkezete.getSelectedItem() == "lécváz szerkezet")
        {
            //Megjelenítjük a kész táblázatot LÉCVÁZ szerkezetre
            model.addRow(new Object[]{"Gipzkarton lap", tizedesjegy(tablaszam) + " tábla", tizedesjegy(tablanegyzet) +  " m2"});
            model.addRow(new Object[]{"UD profil",(tizedesjegy(MennyezetNegyzet * 0.9) / 3) + " szál", (tizedesjegy(MennyezetNegyzet * 0.9) + " méter")});
            model.addRow(new Object[]{"UD - 6/40-es dübel", (tizedesjegy(MennyezetNegyzet * 1.8) + " db")});
            if(direktfuggeszto == 1)
            {
                if(MretegekSzama.getSelectedIndex() == 0)
                {
                    model.addRow(new Object[]{"LÉC", (tizedesjegy(cdprofilMeter1 / 4) + " szál"), (tizedesjegy(cdprofilMeter1) + " méter")});
                    model.addRow(new Object[]{"35mm-es facsavar", tizedesjegy(femcsavar1+8) + " db"});
                    model.addRow(new Object[]{"Direktfüggesztő", (tizedesjegy(MennyezetNegyzet * 2) + " db")});
                    model.addRow(new Object[]{"Facsavar (rögzitéshez)", (tizedesjegy(MennyezetNegyzet * 2) * 2 + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.3) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    
                }
                
                else
                {
                    model.addRow(new Object[]{"LÉC", (tizedesjegy(cdprofilMeter3 / 4) + " szál"), (tizedesjegy(cdprofilMeter3) + " méter")});
                    model.addRow(new Object[]{"35mm-es facsavar", tizedesjegy(femcsavar2) + " db"});
                    model.addRow(new Object[]{"45mm-es facsavar", tizedesjegy(tablaszam) * 25 + " db"});
                    model.addRow(new Object[]{"Direktfüggesztő", (tizedesjegy(MennyezetNegyzet * 2) + " db")});
                    model.addRow(new Object[]{"Facsavar (rögzitéshez)", (tizedesjegy(MennyezetNegyzet * 2) * 2 + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.3) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                }
            }
            else
            {
                if(MretegekSzama.getSelectedIndex() == 0)
                {
                    //1 Rétegű mennyezet burkolás
                    model.addRow(new Object[]{"LÉC", (tizedesjegy(cdprofilMeter2 / 4) + " szál"), (tizedesjegy(cdprofilMeter2) + " méter")});
                    model.addRow(new Object[]{"35mm-es facsavar", tizedesjegy(femcsavar1+10) + " db"});
                    model.addRow(new Object[]{"Pálca " + valasztottPalca + " cm", (tizedesjegy(MennyezetNegyzet * 1.1) + " db")});
                    model.addRow(new Object[]{"beütőék / lyukas dübel", (tizedesjegy(MennyezetNegyzet * 1.1) + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.3) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                }
                else
                {
                    //2 Rétegű mennyezet burkolás
                    model.addRow(new Object[]{"LÉC", (tizedesjegy(cdprofilMeter3 / 4) + " szál"), (tizedesjegy(cdprofilMeter3) + " méter")});
                    model.addRow(new Object[]{"35mm-es facsavar", tizedesjegy(femcsavar2) + " db"});
                    model.addRow(new Object[]{"45mm-es facsavar", tizedesjegy(tablaszam) * 25 + " db"});
                    model.addRow(new Object[]{"Pálca " + valasztottPalca + " cm", (tizedesjegy(MennyezetNegyzet * 1.6) + " db")});
                    model.addRow(new Object[]{"beütőék / lyukas dübel", (tizedesjegy(MennyezetNegyzet * 1.6) + " db")});
                    model.addRow(new Object[]{"Q1", (tizedesjegy(MennyezetNegyzet * 0.5) + " kg")});
                    model.addRow(new Object[]{"Q2", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                    model.addRow(new Object[]{"Q3", (tizedesjegy(MennyezetNegyzet * 0.1) + " kg")});
                }
            }
            model.addRow(new Object[]{"Hézegerősítő szallag", (tizedesjegy(MennyezetNegyzet * 1.6) + " m")});
            model.addRow(new Object[]{"Szigetelés", (tizedesjegy(MennyezetNegyzet * 1) + " m2")});
        }
    }
    
        public void GkTablaSzamitas() {
        if(Mkartonmeret.getSelectedIndex() == 0) {
            
            //1,2 * 2m-es táblák esetén
            tabla = 1.2 * 2;
            retegekSzama = Funkciok.SzovegSzamma(MretegekSzama.getSelectedItem().toString());
            tablaszam = ((Funkciok.SzovegDoublera(Mnegyzet.getText()) * retegekSzama) / tabla);
            
            //Négyzetméterben számoljuk ki, hány m2 gipszkarton kell
            tablanegyzet = tablaszam * tabla;
            
        }
        else {
            //1,25 * 2m-es táblák esetén
            tabla = 1.25 * 2;
            retegekSzama = Funkciok.SzovegSzamma(MretegekSzama.getSelectedItem().toString());
             
            tablaszam = ((Funkciok.SzovegDoublera(Mnegyzet.getText()) * retegekSzama) / tabla);
            
            //Négyzetméterben számoljuk ki, hány m2 gipszkarton kell
            tablanegyzet = tablaszam * tabla;
            
            logger.info("szar");
        }
        
    }
        
     public void hulladekVizsgalata() {
        //A kiválasztott %-os értékkel számolunk
        if(!Mhulladek.getSelectedItem().equals("Nincs"))
        {
            hulladekSzazaleka = (1 + Funkciok.SzovegDoublera(Mhulladek.getSelectedItem().toString()) / 100);
            //hulladék esetén hozzáadjuk a tábla számához
            tablaszam = tablaszam * hulladekSzazaleka;
            tablanegyzet = tablanegyzet * hulladekSzazaleka;
            
            cdprofilMeter1 = cdprofilMeter1 * hulladekSzazaleka;
            cdprofilMeter2 = cdprofilMeter2 * hulladekSzazaleka;
            femcsavar1 = femcsavar1 * hulladekSzazaleka;
            femcsavar2 = femcsavar2 * hulladekSzazaleka;
        }
        else
        {
            hulladekSzazaleka = 1;
        }
    }
        
        
    public double tizedesjegy(double szam) {
        
        double visszater = szam;
        String szamAlakitt = String.valueOf(szam);
        if(szamAlakitt.indexOf(".") != -1)
        {
            int utolsoKarakter = 0;
            if((szamAlakitt.length() - szamAlakitt.indexOf(".")) > 4) {
                utolsoKarakter = szamAlakitt.indexOf(".")+4;
            }
            else
            {
                utolsoKarakter = szamAlakitt.length();
            }
            szamAlakitt = szamAlakitt.substring(0,szamAlakitt.indexOf(".")) + szamAlakitt.substring(szamAlakitt.indexOf("."),utolsoKarakter);
            visszater = Funkciok.SzovegDoublera(szamAlakitt);
            
        }
        return visszater;
    }
    
    public void fuggeszto()
    {
        fuggesztesMelyseg = Funkciok.SzovegDoublera(Mfuggesztes.getText());
        if(fuggesztesMelyseg <= 11.75)
        {
            direktfuggeszto = 1;
        }
        else if(fuggesztesMelyseg <= 14)
        {
            valasztottPalca = 12.5; //12,5 cm-es pálca
        }
        else if(fuggesztesMelyseg <= 27)
        {
            valasztottPalca = 25; //25cm-es pálca
        }
        else if(fuggesztesMelyseg <= 39)
        {
            valasztottPalca = 37.5; //37.5cm-es pálca
        }
        else if(fuggesztesMelyseg <= 52)
        {
            valasztottPalca = 50; //50cm-es pálca
        }
        else if(fuggesztesMelyseg <= 77)
        {
            valasztottPalca = 75; //75cm-es pálca
        }
        else if(fuggesztesMelyseg <= 102)
        {
            valasztottPalca = 100; //100cm-es pálca
        }
        else if(fuggesztesMelyseg <= 152)
        {
            valasztottPalca = 150; //100cm-es pálca
        }
        else if(fuggesztesMelyseg <= 202)
        {
            valasztottPalca = 200; //200cm-es pálca
        }
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel GKMennyezetPanel;
    private javax.swing.JTextField MHosszusag;
    private javax.swing.JTextField MSzelesseg;
    private javax.swing.JComboBox Mbordazat;
    private javax.swing.JTable MennyezetTablazat;
    private javax.swing.JTextField Mfuggesztes;
    private javax.swing.JComboBox Mhulladek;
    private javax.swing.JComboBox Mkartonmeret;
    private javax.swing.JTextField Mnegyzet;
    private javax.swing.JComboBox MretegekSzama;
    private javax.swing.JButton MszamitasBTN;
    private javax.swing.JComboBox Mszerkezete;
    private javax.swing.JLabel falNegyzet;
    private javax.swing.JLabel hosszusagkep;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JLabel magassagkep;
    private javax.swing.JPanel mennyezetPanel;
    private javax.swing.JLabel retegek;
    private javax.swing.JLabel suritettborda;
    private javax.swing.JLabel suritettborda1;
    private javax.swing.JLabel suritettborda2;
    // End of variables declaration//GEN-END:variables
}
