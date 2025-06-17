package Vevok;

import AlkalmazottKezeles.*;
import FoSzal.Funkciok;
import FoSzal.KepernyoZar;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import RakarKezeles.AnyagEladasPDF;
import RakarKezeles.RaktarUjAnyagEladas;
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
import javax.swing.JComponent;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class VevoAdatlap extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(VevoAdatlap.class.getName());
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
    String VevoID;
    
    DefaultTableModel Ajanlatok = new DefaultTableModel(
        new Object [][] {
        },
        new String [] {
            "Dátum", "Megnevezés", "Tételek száma", "Összeg"
        }
    ) {
        boolean[] canEdit = new boolean [] {
            false, false, false, false
        };

        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return canEdit [columnIndex];
        }
    };
    DefaultTableModel Kiirt = new DefaultTableModel(
        new Object [][] {
        },
        new String [] {
            "Dátum", "Megnevezés", "Tételek száma", "Összeg"
        }
    ) {
        boolean[] canEdit = new boolean [] {
            false, false, false, false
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
    
    public VevoAdatlap(KezeloFelulet foAblak, String id, String nev) {
        FoAblak = foAblak;
        VevoID = id;
        initComponents();
        KiirtAnyagokLeker();
        AjanlatokLeker();
        this.setTitle(nev + " vevő adatlapja");
        Nev.setText(nev);
    }
    
    public void KiirtAnyagokLeker() {
        // Az anyag kiírásokhoz szükséges oszlopok: Tid és datum
        List<String> oszlopok = Arrays.asList("Tid", "datum");
        // Feltétel: az adott vevő azonosító (VevoID) szerepel a "munka" oszlopban,
        // valamint a rekord típusának 4-nek kell lennie. Csoportosítunk Tid szerint,
        // így egy-egy anyag kiírás (szállítás) kerül egy sorba.
        String feltetel = "WHERE munka='" + VevoID + "' AND tipus='4' GROUP BY Tid ORDER BY datum DESC";
        System.out.println(feltetel);

        // Lekérjük az egyedi szállítási rekordokat (csoportosítva Tid alapján)
        List<Map<String, Object>> shipments = FoAblak.mysql.lekerAdatok("raktar_tortenet", oszlopok, feltetel);

        double teljesOsszeg = 0.0;
        // Feltételezzük, hogy a táblázat oszlopai: [Dátum, Szállítási azonosító (Tid), Tételek száma, Összeg]
        for (Map<String, Object> shipmentRow : shipments) {
            String Tid = String.valueOf(shipmentRow.get("Tid"));
            String datum = String.valueOf(shipmentRow.get("datum"));

            // Aggregáló SQL lekérdezés: számolja meg a tételeket és adja össze az "ossz_brutto" értékeket
            String aggQuery = "SELECT COUNT(*) AS tetelszam, " +
                              "SUM(ossz_brutto) AS osszeg " +
                              "FROM raktar_tortenet " +
                              "WHERE Tid = '" + Tid + "' AND tipus='4'";
            List<Map<String, Object>> aggResult = FoAblak.mysql.lekerAdatokCustom(aggQuery);

            int ossz_tetelszam = 0;
            double osszeg = 0.0;
            if (!aggResult.isEmpty()) {
                Map<String, Object> aggRow = aggResult.get(0);
                ossz_tetelszam = Integer.parseInt(String.valueOf(aggRow.get("tetelszam")));
                String osszegStr = String.valueOf(aggRow.get("osszeg"));
                if (osszegStr != null && !osszegStr.equals("null")) {
                    osszeg = Double.parseDouble(osszegStr);
                }
                teljesOsszeg += osszeg;
            }

            // Hozzáadjuk az aktuális szállítás adatait a táblázat modelljéhez
            Kiirt.addRow(new Object[]{datum, Tid, ossz_tetelszam, osszeg});
        }

        // Beállítjuk a KiirtAnyagok JTable modelljét
        NapokL.setModel(Kiirt);
        // Ha szükséges, megjeleníthető a teljes összeg is, pl. egy JLabel-ben:
        OsszVasarlas.setText(teljesOsszeg + " Ft");
    }

    
    public void AjanlatokLeker() {
        // Az ajánlatokhoz szükséges oszlopok: név, component, data, archived_at
        List<String> oszlopok = Arrays.asList("nev", "component", "data", "archived_at");
        // Feltételezzük, hogy a mentett "MunkaID" sorban a data mezőben van az adott vevő azonosítója
        String feltetel = "WHERE component='MunkaID' AND data='" + VevoID + "' ORDER BY archived_at DESC";
        System.out.print(feltetel + "\r\n");
        // Lekérdezzük a vevőhöz tartozó ajánlatokat (azaz a MunkaID rekordokat)
        List<Map<String, Object>> ajanlatok = FoAblak.mysql.lekerAdatok("archivEladas", oszlopok, feltetel);
        // A táblázat oszlopai: [Dátum, Ajánlat neve, Tételek száma, Összeg]
        for (Map<String, Object> row : ajanlatok) {
            String offerName = String.valueOf(row.get("nev"));
            // A dátum mező lehet archived_at, ne feledd, hogy a lekérdezésben ennek a neve is szerepel!
            String datum = String.valueOf(row.get("archived_at"));

            // SQL lekérdezés a tételek számának és összegének kiszámolásához az adott ajánlat (offerName) alapján
            String aggQuery = "SELECT COUNT(*) AS tetelszam, " +
                              "SUM(CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(data, ' | ', 7), ' | ', -1) AS DECIMAL(10,2))) AS osszeg " +
                              "FROM archivEladas " +
                              "WHERE nev = '" + offerName + "' AND component = 'UjTermekekKi'";
            List<Map<String, Object>> aggResult = FoAblak.mysql.lekerAdatokCustom(aggQuery);

            int ossz_tetelszam = 0;
            double osszeg = 0.0;
            if (!aggResult.isEmpty()) {
                Map<String, Object> aggRow = aggResult.get(0);
                // Átalakítás, ha az érték nem NULL
                ossz_tetelszam = Integer.parseInt(String.valueOf(aggRow.get("tetelszam")));
                // Figyelem: ha az osszeg NULL, azt célszerű 0.0-ként kezelni
                String osszegStr = String.valueOf(aggRow.get("osszeg"));
                if (osszegStr != null && !osszegStr.equals("null")) {
                    osszeg = Double.parseDouble(osszegStr);
                }
            }
            // Hozzáadjuk a sorokat a táblázathoz (pl. Ajanlatok táblamodelhez)
            Ajanlatok.addRow(new Object[]{datum, offerName, ossz_tetelszam, osszeg});
        }
        //OsszVasarlas.setText(teljesOsszeg + " Ft");
        // Beállítjuk a NapokL (vagy a megfelelő JTable) modelljét
        NapokL.setModel(Ajanlatok); 
    }

    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            Ajanlatok.setRowCount(0);
            AjanlatokLeker();
        }
        else {
            Kiirt.setRowCount(0);
            KiirtAnyagokLeker();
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
        jLabel7 = new javax.swing.JLabel();
        Nev = new javax.swing.JLabel();
        OsszVasarlas = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        TablaValtas = new javax.swing.JButton();
        TablaText = new javax.swing.JLabel();
        Torol = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setName("VevoAdatlap"); // NOI18N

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
        NapokL.setRowHeight(25);
        NapokL.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                NapokLMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(NapokL);

        jLabel1.setText("Név:");

        jLabel7.setText("Összes nettó vásárlás:");

        Nev.setText("jLabel10");

        OsszVasarlas.setText("jLabel11");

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
                .addGap(118, 118, 118)
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(Nev)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 254, Short.MAX_VALUE)
                .addComponent(jLabel7)
                .addGap(18, 18, 18)
                .addComponent(OsszVasarlas)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 146, Short.MAX_VALUE)
                .addComponent(BezarBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KivalasBtn)
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(Nev)
                                .addComponent(jLabel1))
                            .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel7)
                                .addComponent(OsszVasarlas))))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        TablaValtas.setText("Kiírt anyagok");
        TablaValtas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TablaValtasActionPerformed(evt);
            }
        });

        TablaText.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        TablaText.setForeground(new java.awt.Color(0, 102, 153));
        TablaText.setText("Árajánlatok:");

        Torol.setText("Vevő törlése");
        Torol.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TorolActionPerformed(evt);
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
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(TablaText)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(Torol)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(TablaValtas)))
                        .addGap(0, 0, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(Torol)
                    .addComponent(TablaValtas))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(TablaText)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 256, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void TablaValtasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TablaValtasActionPerformed
        if(TablaText.getText().equals("Árajánlatok:")) {
            TablaText.setText("Kiírt anyagok:");
            TablaValtas.setText("Árajánlatok");
            Kiirt.setRowCount(0);
            KiirtAnyagokLeker();
        }
        else {
            TablaText.setText("Árajánlatok:");
            TablaValtas.setText("Kiírt anyagok");
            Ajanlatok.setRowCount(0);
            AjanlatokLeker();
        }
        
        /*int AlkID = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+ Nev.getText() +"'"));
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
        }*/
    }//GEN-LAST:event_TablaValtasActionPerformed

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
        //new TorlesBelso(FoAblak,Nev.getText(),11).setVisible(true);
    }//GEN-LAST:event_TorolActionPerformed

    private void NapokLMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_NapokLMouseClicked
        if(evt.getClickCount() == 2 && NapokL.getSelectedRow() > -1) {
            if(TablaText.getText().equals("Árajánlatok:")) {
                 RaktarUjAnyagEladas AlAblak = new RaktarUjAnyagEladas(FoAblak, false);
                AlAblak.show();
                RaktarUjAnyagEladas kisAblak = (RaktarUjAnyagEladas) AlAblak;
                kisAblak.MunkaAblak.dispose();
                ((JComponent) kisAblak.getGlassPane()).setVisible(false);
                kisAblak.ArchiKiBetoltes(NapokL.getModel().getValueAt(NapokL.getSelectedRow(), 1).toString());
                    
            }
            else {
                new AnyagEladasPDF(FoAblak,NapokL.getValueAt(NapokL.getSelectedRow(), 1).toString(), true);
            }
        }
    }//GEN-LAST:event_NapokLMouseClicked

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
    private javax.swing.JLabel KivalasBtn;
    public javax.swing.JTable NapokL;
    public javax.swing.JLabel Nev;
    public javax.swing.JLabel OsszVasarlas;
    private javax.swing.JLabel TablaText;
    private javax.swing.JButton TablaValtas;
    public javax.swing.JButton Torol;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    // End of variables declaration//GEN-END:variables
}
