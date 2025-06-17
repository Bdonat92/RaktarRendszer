package AlkalmazottKezeles;

import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class SzabadsagBejegyzes extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(SzabadsagBejegyzes.class.getName());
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
    public SzabadsagBejegyzes(KezeloFelulet foAblak) {
        initComponents();
        FoAblak = foAblak;
        ListaBetolt();
        maidatum.setVisible(false);
        this.setLocation(100, 100);
        Beill();
    }
    
    public void ListaBetolt() {
        List<Map<String, Object>> alkalmazottakRecords = FoAblak.mysql.lekerAdatok(
            "alkalmazottak",
            Arrays.asList("nev"),
            "WHERE aktiv='1'"
        );
        for (Map<String, Object> record : alkalmazottakRecords) {
            AlkLista.addItem(record.get("nev").toString());
        }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel7 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        jLabel15 = new javax.swing.JLabel();
        mae = new javax.swing.JCheckBox();
        SzabadsagOsszeg = new javax.swing.JTextField();
        AlkLista = new javax.swing.JComboBox();
        SzabadsagElkuldBtn1 = new javax.swing.JButton();
        maidatum = new javax.swing.JTextField();
        jLabel16 = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        unnep = new javax.swing.JCheckBox();
        tappenz = new javax.swing.JCheckBox();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Szabadság bejegyzése");
        setName("SzabadsagBejegyzes"); // NOI18N

        jLabel7.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel7.setText("Név:");

        jLabel14.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel14.setText("Összeg:");

        jLabel15.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel15.setText("Dátum:");

        mae.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        mae.setSelected(true);
        mae.setText("Mai nap");
        mae.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                maeActionPerformed(evt);
            }
        });

        SzabadsagOsszeg.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N

        AlkLista.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N

        SzabadsagElkuldBtn1.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        SzabadsagElkuldBtn1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        SzabadsagElkuldBtn1.setText("Mentés");
        SzabadsagElkuldBtn1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SzabadsagElkuldBtn1ActionPerformed(evt);
            }
        });

        maidatum.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N

        jLabel16.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel16.setText("Ft");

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
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Boss.png"))); // NOI18N
        Text2.setText("Szabadság bejegyzése");

        unnep.setText("Fizetett ünnep");
        unnep.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                unnepActionPerformed(evt);
            }
        });

        tappenz.setText("Beteg szabadság");
        tappenz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                tappenzActionPerformed(evt);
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
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jSeparator1))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn)
                                .addContainerGap())))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(SzabadsagElkuldBtn1)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel7)
                                    .addComponent(jLabel14)
                                    .addComponent(jLabel15))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(AlkLista, javax.swing.GroupLayout.PREFERRED_SIZE, 132, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(SzabadsagOsszeg, javax.swing.GroupLayout.PREFERRED_SIZE, 83, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel16))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(mae)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(maidatum, javax.swing.GroupLayout.PREFERRED_SIZE, 106, javax.swing.GroupLayout.PREFERRED_SIZE))))
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addGap(2, 2, 2)
                                .addComponent(unnep)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(tappenz)))
                        .addContainerGap(96, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(BezarBtn)
                            .addComponent(KivalasBtn))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(Text2))
                .addGap(19, 19, 19)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7)
                    .addComponent(AlkLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel14)
                    .addComponent(SzabadsagOsszeg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel16))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel15)
                    .addComponent(mae)
                    .addComponent(maidatum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(unnep)
                    .addComponent(tappenz))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(SzabadsagElkuldBtn1)
                .addContainerGap(37, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void maeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_maeActionPerformed
        if(!mae.isSelected()) {
            Naptar naptar = new Naptar(FoAblak,maidatum);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            maidatum.setVisible(true);
            this.repaint();
            naptar.show();
        }
        else {
            maidatum.setVisible(false);
        }
    }//GEN-LAST:event_maeActionPerformed

    private void SzabadsagElkuldBtn1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_SzabadsagElkuldBtn1ActionPerformed
        if(!SzabadsagOsszeg.getText().equals("") && !SzabadsagOsszeg.getText().equals("0")) {
            Calendar DatumK = Calendar.getInstance();
            SimpleDateFormat Atalait = new SimpleDateFormat("yyyy.MM.dd");
            String Datum = Atalait.format(DatumK.getTime());
            if(!mae.isSelected()) {
                Datum = maidatum.getText();
            }
            String id = FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+AlkLista.getSelectedItem()+"' AND aktiv='1'");
            int unnepsz = 0;
            if(unnep.isSelected()) {
                unnepsz = 1;
            }
            else if(tappenz.isSelected()) {
                unnepsz = 2;
            }
            FoAblak.mysql.szabadsagBeir(id, SzabadsagOsszeg.getText(), Datum,unnepsz);
            
            SzabadsagOsszeg.setText("");
            FoAblak.InfoPanel("Siker - Szabadság sikeressen bejegyezve!");
            FoAblak.AblakFrissit("AlkalmazottAdatlap"+id,1);
            FoAblak.AblakFrissit("AlkalmazottLista",1);
        }
        else {
            FoAblak.InfoPanel("Sikertelen - Nem írtál be összeget!");
        }
    }//GEN-LAST:event_SzabadsagElkuldBtn1ActionPerformed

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

    private void tappenzActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tappenzActionPerformed
        unnep.setSelected(false);
    }//GEN-LAST:event_tappenzActionPerformed

    private void unnepActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_unnepActionPerformed
        tappenz.setSelected(false);
    }//GEN-LAST:event_unnepActionPerformed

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
    public javax.swing.JComboBox AlkLista;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton SzabadsagElkuldBtn1;
    public javax.swing.JTextField SzabadsagOsszeg;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JCheckBox mae;
    public javax.swing.JTextField maidatum;
    private javax.swing.JCheckBox tappenz;
    private javax.swing.JCheckBox unnep;
    // End of variables declaration//GEN-END:variables
}
