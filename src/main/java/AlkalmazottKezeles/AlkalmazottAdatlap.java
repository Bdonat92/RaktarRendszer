package AlkalmazottKezeles;

import FoSzal.Funkciok;
import FoSzal.KepernyoZar;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import TermekKezeles.TermekLista;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class AlkalmazottAdatlap extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(AlkalmazottAdatlap.class.getName());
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
    int SzabadsagokV = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    DefaultTableModel MunkaNapok = new DefaultTableModel(
        new Object [][] {
        },
        new String [] {
            "Dátum", "Órák száma", "Órabér", "Összeg", "Helyszín"
        }
    ) {
        boolean[] canEdit = new boolean [] {
            false, false, false, false, false
        };

        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return canEdit [columnIndex];
        }
    };
    DefaultTableModel Elolegek = new DefaultTableModel(
        new Object [][] {
        },
        new String [] {
            "Dátum", "Összeg"
        }
    ) {
        boolean[] canEdit = new boolean [] {
            false, false
        };

        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return canEdit [columnIndex];
        }
    };
    DefaultTableModel Szabadsagok = new DefaultTableModel(
        new Object [][] {
        },
        new String [] {
            "Dátum", "Összeg"
        }
    ) {
        boolean[] canEdit = new boolean [] {
            false, false
        };

        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return canEdit [columnIndex];
        }
    };
    
    public AlkalmazottAdatlap(KezeloFelulet foAblak) {
        FoAblak = foAblak;
        initComponents();
        KilepBtn.setVisible(false);
        if(!FoAblak.MenuSav.isVisible()){
            Kirug.setVisible(false);
            KilepBtn.setVisible(true);
        }
        /*NapokL.setRowHeight(0,20);
        NapokL.setRowHeight(1,20);
        NapokL.setRowHeight(2,20);
        NapokL.setRowHeight(3,20);
        NapokL.setRowHeight(4,200);*/
    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            DefaultTableModel model = (DefaultTableModel) NapokL.getModel();
            for (int i = model.getRowCount() - 1; i >= 0; i--) {
                model.removeRow(i);
            }
            AlkalmazottAdatlap Adatlap = this;
            Calendar DatumK = Calendar.getInstance();
            SimpleDateFormat Atalait = new SimpleDateFormat("yyyy");
            String Ev = Atalait.format(DatumK.getTime());

            int AlkID = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+ Adatlap.Nev.getText() +"' and aktiv='1'"));
            this.setName("AlkalmazottAdatlap"+AlkID);
            Adatlap.Cim.setText(FoAblak.mysql.Leker("alkalmazottak", "cim", "WHERE id='"+ AlkID +"'"));
            Adatlap.Oraber.setText(FoAblak.mysql.Leker("alkalmazottak", "Oradij", "WHERE id='"+ AlkID +"'") + " Ft");
            Adatlap.HetiEloleg.setText(FoAblak.mysql.HetiElolegLeker(AlkID + "") + " Ft");
            Adatlap.KifetlenOsszeg.setText(FoAblak.mysql.KifizetetlenOsszegLeker(AlkID + "") + " Ft");
            Adatlap.KifetlenOrak.setText(FoAblak.mysql.KifizetetlenOrak(AlkID + "") + "");
            Adatlap.OsszEloleg.setText(FoAblak.mysql.OsszElolegLeker(AlkID + "") + " Ft");
            Adatlap.OsszOra.setText(FoAblak.mysql.OsszOrak(AlkID + "") + "");
            Adatlap.OsszKifOsszeg.setText(FoAblak.mysql.OsszKifizetLeker(AlkID + "") + " Ft");
            Adatlap.KeresettOsszeg.setText(FoAblak.mysql.KeresetLeker(AlkID + "") + " Ft");
            Adatlap.SzabadEv.setText(FoAblak.mysql.LekerSzam("szabadsag", "WHERE alkid='"+AlkID+"' AND datum>='"+Ev+"-01-01' AND datum <= '"+Ev+"-12-31'") + "");
            Adatlap.SzabadFizet.setText(FoAblak.mysql.LekerSzam("szabadsag", "WHERE alkid='"+AlkID+"' AND datum>'"+FoAblak.mysql.Leker("alkalmazottak", "utolsofizetes", "WHERE id='"+ AlkID +"'")+"' AND datum <= '"+Ev+"-12-31'") + "");
            Adatlap.SzabadOsszFizet.setText(FoAblak.mysql.SzabadOsszFizet(AlkID + "") + " Ft");

            for(int b = 0; b < FoAblak.mysql.LekerSzam("napok", "WHERE alkid='"+AlkID+"'"); b++) {
                String datum = FoAblak.mysql.Leker("napok", "datum", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                String orak = FoAblak.mysql.Leker("napok", "ora", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                String oraber = FoAblak.mysql.Leker("napok", "oraber", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1") + " Ft";
                String Osszeg = (Funkciok.SzovegDoublera(orak.split(" Ft")[0])*Funkciok.SzovegSzamma(oraber.split(" Ft")[0])) + " Ft";
                String helyszin = FoAblak.mysql.Leker("napok", "helyszin", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                Adatlap.MunkaNapok.addRow(new Object[]{datum,orak,oraber,Osszeg,helyszin});
            }
            Adatlap.NapokL.setModel(Adatlap.MunkaNapok);
            Adatlap.NapokL.getColumn("Helyszín").setPreferredWidth(400);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jSeparator1 = new javax.swing.JSeparator();
        jScrollPane1 = new javax.swing.JScrollPane();
        NapokL = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        Nev = new javax.swing.JLabel();
        Cim = new javax.swing.JLabel();
        Oraber = new javax.swing.JLabel();
        HetiEloleg = new javax.swing.JLabel();
        KifetlenOsszeg = new javax.swing.JLabel();
        KifetlenOrak = new javax.swing.JLabel();
        OsszEloleg = new javax.swing.JLabel();
        OsszOra = new javax.swing.JLabel();
        OsszKifOsszeg = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        KeresettOsszeg = new javax.swing.JLabel();
        SzabadEvT = new javax.swing.JLabel();
        SzabadEv = new javax.swing.JLabel();
        SzabadFT = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        SzabadFizet = new javax.swing.JLabel();
        SzabadOsszFizet = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        TablaValtas = new javax.swing.JButton();
        Kirug = new javax.swing.JButton();
        SzabadsagokG = new javax.swing.JToggleButton();
        TablaText = new javax.swing.JLabel();
        Torol = new javax.swing.JButton();
        KilepBtn = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setName("AlkalmazottAdatlap"); // NOI18N

        NapokL.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Dátum", "Órák száma", "Órabér", "Összeg", "Helyszín"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(NapokL);

        jLabel1.setText("Név:");

        jLabel2.setText("Cím:");

        jLabel3.setText("Összes ledolgozott óra:");

        jLabel4.setText("Kifizetetlen összeg:");

        jLabel5.setText("Összes kifizetett összeg:");

        jLabel6.setText("Kifizetetlen órák száma:");

        jLabel7.setText("Összes előleg:");

        jLabel8.setText("Jelenlegi órabér:");

        jLabel9.setText("Előleg:");

        Nev.setText("jLabel10");

        Cim.setText("jLabel10");

        Oraber.setText("jLabel10");

        HetiEloleg.setText("jLabel10");

        KifetlenOsszeg.setText("jLabel10");

        KifetlenOrak.setText("jLabel11");

        OsszEloleg.setText("jLabel11");

        OsszOra.setText("jLabel11");

        OsszKifOsszeg.setText("jLabel11");

        jLabel10.setText("Utolsó kifizetés óta keresett összeg:");

        KeresettOsszeg.setText("jLabel11");

        SzabadEvT.setText("Szabadságok idén:");

        SzabadEv.setText("jLabel11");

        SzabadFT.setText("Szabadságok az utolsó fizetés óta:");

        jLabel12.setText("Szabadságok összege az utolsó fizetés óta:");

        SzabadFizet.setText("jLabel13");

        SzabadOsszFizet.setText("jLabel14");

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

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel6)
                    .addComponent(jLabel4)
                    .addComponent(jLabel9)
                    .addComponent(jLabel8)
                    .addComponent(jLabel2)
                    .addComponent(jLabel1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(HetiEloleg)
                    .addComponent(Oraber)
                    .addComponent(Nev)
                    .addComponent(Cim)
                    .addComponent(KifetlenOsszeg)
                    .addComponent(KifetlenOrak))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel12)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addGap(35, 35, 35)
                            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(jLabel5)
                                .addComponent(jLabel7)
                                .addComponent(jLabel3)
                                .addComponent(jLabel10)
                                .addComponent(SzabadEvT)))
                        .addGroup(jPanel1Layout.createSequentialGroup()
                            .addGap(42, 42, 42)
                            .addComponent(SzabadFT))))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(OsszOra)
                            .addComponent(SzabadEv)
                            .addComponent(OsszKifOsszeg)
                            .addComponent(KeresettOsszeg)
                            .addComponent(SzabadFizet)
                            .addComponent(SzabadOsszFizet))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(OsszEloleg)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(Nev)
                                    .addComponent(jLabel1))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(Cim)
                                    .addComponent(jLabel2))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(Oraber)
                                    .addComponent(jLabel8))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel9)
                                    .addComponent(HetiEloleg))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel4)
                                    .addComponent(KifetlenOsszeg))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel6)
                                    .addComponent(KifetlenOrak)))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel7)
                                    .addComponent(OsszEloleg))
                                .addGap(10, 10, 10)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel3)
                                    .addComponent(OsszOra))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel5)
                                    .addComponent(OsszKifOsszeg))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel10)
                                    .addComponent(KeresettOsszeg))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(SzabadEvT)
                                    .addComponent(SzabadEv))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(SzabadFT)
                                    .addComponent(SzabadFizet)))))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel12)
                    .addComponent(SzabadOsszFizet)))
        );

        TablaValtas.setText("Előlegek megtekintése");
        TablaValtas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TablaValtasActionPerformed(evt);
            }
        });

        Kirug.setText("Felmondás");
        Kirug.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                KirugActionPerformed(evt);
            }
        });

        SzabadsagokG.setText("Szabadságok megtekintése");
        SzabadsagokG.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzabadsagokGActionPerformed(evt);
            }
        });

        TablaText.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        TablaText.setForeground(new java.awt.Color(0, 102, 153));
        TablaText.setText("Napok:");

        Torol.setText("Alkalmazott törlése");
        Torol.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TorolActionPerformed(evt);
            }
        });

        KilepBtn.setText("Kijelentkezés");
        KilepBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                KilepBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 821, Short.MAX_VALUE)
                .addContainerGap())
            .addComponent(jSeparator1)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(Kirug)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KilepBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(Torol)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(SzabadsagokG)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(TablaValtas)
                        .addGap(44, 44, 44))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(TablaText)
                        .addGap(0, 0, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(TablaValtas)
                    .addComponent(Kirug)
                    .addComponent(SzabadsagokG)
                    .addComponent(Torol)
                    .addComponent(KilepBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(TablaText)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 256, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void TablaValtasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TablaValtasActionPerformed
        int AlkID = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+ Nev.getText() +"'"));
        if(TablaValtas.getText().equals("Előlegek megtekintése")) {
            TablaValtas.setText("Napok megtekintése");
            TablaText.setText("Előlegek:");
            while (Elolegek.getRowCount()>0){
                Elolegek.removeRow(0);
            }
            // Az oszlopok, amiket le szeretnénk kérdezni
            List<String> oszlopok = Arrays.asList("datum", "osszeg");

            // A feltétel tartalmazza az alkid szűrést és az eredmény rendezését
            String feltetel = "WHERE alkid='" + AlkID + "' ORDER BY datum DESC";

            // Lekérjük az adatokat a mysql osztály lekerAdatok metódusával
            List<Map<String, Object>> adatok = FoAblak.mysql.lekerAdatok("eloleg", oszlopok, feltetel);

            // Végigiterálunk az eredményeken és a táblázat modellhez hozzáadjuk a sorokat
            for (Map<String, Object> sor : adatok) {
                String datum = String.valueOf(sor.get("datum"));
                String osszeg = String.valueOf(sor.get("osszeg"));
                Elolegek.addRow(new Object[]{datum, osszeg + " Ft"});
            }

            NapokL.setModel(Elolegek);
        }
        else {
            TablaValtas.setText("Előlegek megtekintése");
            TablaText.setText("Napok:");
            while (MunkaNapok.getRowCount()>0){
                MunkaNapok.removeRow(0);
            }
            for(int b = 0; b < FoAblak.mysql.LekerSzam("napok", "WHERE alkid='"+AlkID+"'"); b++) {
                String datum = FoAblak.mysql.Leker("napok", "datum", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                String orak = FoAblak.mysql.Leker("napok", "ora", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                String oraber = FoAblak.mysql.Leker("napok", "oraber", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1") + " Ft";
                String Osszeg = (Funkciok.SzovegDoublera(orak.split(" Ft")[0])*Funkciok.SzovegSzamma(oraber.split(" Ft")[0])) + " Ft";
                String helyszin = FoAblak.mysql.Leker("napok", "helyszin", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                MunkaNapok.addRow(new Object[]{datum,orak,oraber,Osszeg,helyszin});
            }
            NapokL.setModel(MunkaNapok);
        }
    }//GEN-LAST:event_TablaValtasActionPerformed

    private void KirugActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_KirugActionPerformed
        int AlkID = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+ Nev.getText() +"'"));
        new TorlesBelso(FoAblak,"AlkSzerk!;" + AlkID + "!;" + Nev.getText(),9).show();
    }//GEN-LAST:event_KirugActionPerformed

    private void SzabadsagokGActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_SzabadsagokGActionPerformed
        int AlkID = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+ Nev.getText() +"'"));
        if(SzabadsagokV == 0) {
            TablaText.setText("Szabadságok:");
            TablaValtas.setVisible(false);
            while (Szabadsagok.getRowCount()>0){
                Szabadsagok.removeRow(0);
            }
            for(int b = 0; b < FoAblak.mysql.LekerSzam("szabadsag", "WHERE alkid='"+AlkID+"'"); b++) {
                String datum = FoAblak.mysql.Leker("szabadsag", "datum", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                String osszeg = FoAblak.mysql.Leker("szabadsag", "osszeg", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                Szabadsagok.addRow(new Object[]{datum,osszeg + " Ft"});
            }
            NapokL.setModel(Szabadsagok);
            SzabadsagokV = 1;
        }
        else {
            TablaValtas.setVisible(true);
            SzabadsagokV = 0;
            if(!TablaValtas.getText().equals("Előlegek megtekintése")) {
                //TablaValtas.setText("Napok megtekintése");
                TablaText.setText("Előlegek:");
                while (Elolegek.getRowCount()>0){
                    Elolegek.removeRow(0);
                }
                for(int b = 0; b < FoAblak.mysql.LekerSzam("eloleg", "WHERE alkid='"+AlkID+"'"); b++) {
                    String datum = FoAblak.mysql.Leker("eloleg", "datum", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                    String osszeg = FoAblak.mysql.Leker("eloleg", "osszeg", "WHERE alkid='"+AlkID+"' ORDER by datum DESC LIMIT "+b+",1");
                    Elolegek.addRow(new Object[]{datum,osszeg + " Ft"});
                }
                NapokL.setModel(Elolegek);
            }
            else {
                //TablaValtas.setText("Előlegek megtekintése");
                TablaText.setText("Napok:");
                while (MunkaNapok.getRowCount()>0){
                    MunkaNapok.removeRow(0);
                }
                List<String> oszlopok = Arrays.asList("datum", "ora", "oraber", "helyszin");
                String feltetel = "WHERE alkid='" + AlkID + "' ORDER BY datum DESC";

                List<Map<String, Object>> napokData = FoAblak.mysql.lekerAdatok("napok", oszlopok, feltetel);

                for (Map<String, Object> row : napokData) {
                    String datum = String.valueOf(row.get("datum"));
                    String orak = String.valueOf(row.get("ora"));
                    String oraber = String.valueOf(row.get("oraber"));
                    String helyszin = String.valueOf(row.get("helyszin"));

                    // Számoljuk ki az összeget, feltételezve, hogy az értékek "Ft" utótaggal rendelkeznek
                    String Osszeg;
                    try {
                        double orakVal = Funkciok.SzovegDoublera(orak.split(" Ft")[0]);
                        int oraberVal = Funkciok.SzovegSzamma(oraber.split(" Ft")[0]);
                        Osszeg = (orakVal * oraberVal) + " Ft";
                    } catch (Exception ex) {
                        // Hiba esetén opcionálisan logolhatod a kivételt
                        Osszeg = "Hiba";
                    }

                    MunkaNapok.addRow(new Object[]{datum, orak, oraber, Osszeg, helyszin});
                }

                NapokL.setModel(MunkaNapok);
            }
        }
    }//GEN-LAST:event_SzabadsagokGActionPerformed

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

    private void TorolActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TorolActionPerformed
        new TorlesBelso(FoAblak,Nev.getText(),11).setVisible(true);
    }//GEN-LAST:event_TorolActionPerformed

    private void KilepBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_KilepBtnActionPerformed
        new KepernyoZar(FoAblak, 2 ,"").show();
        FoAblak.dispose();
    }//GEN-LAST:event_KilepBtnActionPerformed

    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            Logger.getLogger(TermekLista.class.getName()).log(Level.SEVERE, null, ex);
        }
        this.setBorder(EredetiBorder);
        this.setUI(EredetiUI);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(772, 575);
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
    public javax.swing.JLabel Cim;
    public javax.swing.JLabel HetiEloleg;
    public javax.swing.JLabel KeresettOsszeg;
    public javax.swing.JLabel KifetlenOrak;
    public javax.swing.JLabel KifetlenOsszeg;
    private javax.swing.JButton KilepBtn;
    private javax.swing.JButton Kirug;
    private javax.swing.JLabel KivalasBtn;
    public javax.swing.JTable NapokL;
    public javax.swing.JLabel Nev;
    public javax.swing.JLabel Oraber;
    public javax.swing.JLabel OsszEloleg;
    public javax.swing.JLabel OsszKifOsszeg;
    public javax.swing.JLabel OsszOra;
    public javax.swing.JLabel SzabadEv;
    private javax.swing.JLabel SzabadEvT;
    private javax.swing.JLabel SzabadFT;
    public javax.swing.JLabel SzabadFizet;
    public javax.swing.JLabel SzabadOsszFizet;
    private javax.swing.JToggleButton SzabadsagokG;
    private javax.swing.JLabel TablaText;
    private javax.swing.JButton TablaValtas;
    public javax.swing.JButton Torol;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    // End of variables declaration//GEN-END:variables
}
