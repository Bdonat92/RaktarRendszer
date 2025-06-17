package TermekKezeles;

import MunkaKezeles.ArajanlatPanel;
import FoSzal.KezeloFelulet;
import TermekKezeles.BeszArakPanel;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.sql.DriverManager;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import javax.swing.table.DefaultTableModel;

public class NincsTermek extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(NincsTermek.class.getName());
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
    DisabledItemsComboBox box = new DisabledItemsComboBox();
    BeszArakPanel Panel;
    int TablaValt = 0;
    int Szama = 0;
    public String ArLeker = "";
    BeszArakPanel ElozoAblak;
    ArajanlatPanel ElozoAblak2;
    public String tipus;
    public int profil;
    public int szimpla;
    public String szerkezet;
    public int szimplaSz;
    public String fodem;
    public int fuggesztes;
    public int retegSz;
    public String Gk;
    public int arajanlat = 0;
    
    public NincsTermek(KezeloFelulet foAblak, int szama, BeszArakPanel ablak) {
        FoAblak = foAblak;
        //Panel = new BeszArakPanel(FoAblak,this);
        Szama = szama;
        initComponents();
        ElozoAblak = ablak;
        ElozoAblak.HAdatok[Szama] = "0";
    }
    
    public NincsTermek(KezeloFelulet foAblak, int szama, ArajanlatPanel ablak) {
        arajanlat = 1;
        FoAblak = foAblak;
        //Panel = new BeszArakPanel(FoAblak,this);
        Szama = szama;
        initComponents();
        ElozoAblak2 = ablak;
        ElozoAblak2.HAdatok[Szama] = "0";
    }
    
    public void Beszallitok() {
            // Lekérdezzük a termekek táblából azokat a rekordokat, amelyeknél
            // a "nev" megegyezik a termeknev.text értékével, és az ArLeker oszlop értéke nagyobb, mint 0.
            List<Map<String, Object>> termekRecords = FoAblak.mysql.lekerAdatok(
                "termekek",
                Arrays.asList("besz_id", ArLeker),
                "WHERE nev='" + termeknev.getText() + "' AND " + ArLeker + ">'0'"
            );

            // Végigiterálunk a lekért rekordokon
            for (Map<String, Object> record : termekRecords) {
                String beszid = record.get("besz_id").toString();
                String ar = record.get(ArLeker).toString();
                // Lekérdezzük a beszallitok táblából a beszid alapján a beszállító nevét
                String beszallitok = FoAblak.mysql.Leker("beszallitok", "Nev", "WHERE id='" + beszid + "'");
                Beszallito.addItem(beszallitok + " - " + ar + " Ft");
            }


    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        buttonGroup1 = new javax.swing.ButtonGroup();
        jLabel1 = new javax.swing.JLabel();
        termeknev = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        egyseg = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        egyeniar = new javax.swing.JRadioButton();
        besz = new javax.swing.JRadioButton();
        EgyeniArTxt = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        Beszallito = new javax.swing.JComboBox();
        AlkalmazBtn = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("NincsTermek");
        setName("NincsTermek"); // NOI18N

        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("Ennél a beszállítónál nincs beárazva az alábbi termék:");

        termeknev.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        termeknev.setText("TermékNév");

        jLabel3.setText("Egyéni nettó ár megadás:");

        jLabel4.setText("Egység:");

        egyseg.setText("Fm");

        jLabel2.setText("Más beszállító használata:");

        buttonGroup1.add(egyeniar);

        buttonGroup1.add(besz);
        besz.setSelected(true);

        EgyeniArTxt.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                EgyeniArTxtKeyReleased(evt);
            }
        });

        jLabel5.setText("Ft");

        Beszallito.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BeszallitoActionPerformed(evt);
            }
        });

        AlkalmazBtn.setText("Alkalmaz");
        AlkalmazBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AlkalmazBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(termeknev, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, 371, Short.MAX_VALUE))
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addGap(21, 21, 21)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel2)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                            .addComponent(jLabel4)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(egyseg))
                        .addComponent(jLabel3, javax.swing.GroupLayout.Alignment.TRAILING)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(AlkalmazBtn)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(besz)
                            .addComponent(egyeniar, javax.swing.GroupLayout.Alignment.TRAILING))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(Beszallito, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(EgyeniArTxt, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel5)))))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(termeknev)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel4)
                            .addComponent(egyseg))
                        .addGap(11, 11, 11)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(egyeniar, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                            .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(13, 13, 13))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(EgyeniArTxt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel5))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)))
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                        .addComponent(besz, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                        .addComponent(jLabel2, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(Beszallito, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 37, Short.MAX_VALUE)
                .addComponent(AlkalmazBtn)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void EgyeniArTxtKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_EgyeniArTxtKeyReleased
        buttonGroup1.setSelected(egyeniar.getModel(), true);
    }//GEN-LAST:event_EgyeniArTxtKeyReleased

    private void BeszallitoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BeszallitoActionPerformed
        buttonGroup1.setSelected(besz.getModel(), true);
    }//GEN-LAST:event_BeszallitoActionPerformed

    private void AlkalmazBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AlkalmazBtnActionPerformed
        if(arajanlat == 0) {
            if(buttonGroup1.isSelected(egyeniar.getModel())) {
                ElozoAblak.HAdatok[Szama] = EgyeniArTxt.getText();
            }
            else {
                ElozoAblak.HAdatok[Szama] = Beszallito.getSelectedItem().toString().split(" - ")[1].split(" Ft")[0];
            }
            ElozoAblak.Torol(0);
            if(tipus.equals("Fal")) {
                ElozoAblak.Fal(profil,szimpla,Gk);    
            }
            else if(tipus.equals("Mennyezet")) {
                ElozoAblak.Mennyezet(szerkezet, szimplaSz, fodem, fuggesztes, retegSz, Gk);    
            }
        }
        else {
            if(buttonGroup1.isSelected(egyeniar.getModel())) {
                ElozoAblak2.HAdatok[Szama] = EgyeniArTxt.getText();
            }
            else {
                ElozoAblak2.HAdatok[Szama] = Beszallito.getSelectedItem().toString().split(" - ")[1].split(" Ft")[0];
            }
            ElozoAblak2.Torol(0);
            if(tipus.equals("Fal")) {
                ElozoAblak2.Fal(profil,szimpla,Gk);    
            }
            else if(tipus.equals("Mennyezet")) {
               //ElozoAblak2.Mennyezet(szerkezet, szimplaSz, fodem, fuggesztes, retegSz, Gk);    
            }
            else if(tipus.equals("Előtétfal")) {
               ElozoAblak2.ElotetFal(profil,szimpla,Gk);  
            }
        }
        hide();
        FoAblak.repaint();
    }//GEN-LAST:event_AlkalmazBtnActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton AlkalmazBtn;
    private javax.swing.JComboBox Beszallito;
    private javax.swing.JTextField EgyeniArTxt;
    private javax.swing.JRadioButton besz;
    private javax.swing.ButtonGroup buttonGroup1;
    private javax.swing.JRadioButton egyeniar;
    public javax.swing.JLabel egyseg;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    public javax.swing.JLabel termeknev;
    // End of variables declaration//GEN-END:variables
}
