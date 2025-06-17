package TermekKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Cursor;
import java.beans.PropertyVetoException;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class BeszalittoSzerkeszt extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(BeszalittoSzerkeszt.class.getName());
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
    boolean htmlfriss;
    String BeszalittoNeve;
    String koltseg;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public BeszalittoSzerkeszt(KezeloFelulet ablak, String beszalitto) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Modify.png")));
        FoAblak = ablak;
        BeszalittoNeve = beszalitto;
        this.setTitle("Beszálittó szerkesztés " + beszalitto);
        beszalittoNeve.setText(beszalitto);
        adatok();
        Beill();
    }
    
    public void adatok()
    {
        String besz_id = FoAblak.mysql.Leker("beszallitok", "SzallKolt","WHERE Nev='"+BeszalittoNeve+"'");
        koltseg = FoAblak.mysql.Leker("beszallitok", "SzallKolt", "WHERE id='"+besz_id+"'");
        szalitasiKoltseg.setText(koltseg);
    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        beszalittoNeve = new javax.swing.JTextField();
        szalitasiKoltseg = new javax.swing.JTextField();
        BeszalittoSzerk = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Beszálittó szerkesztés");
        setName("BeszalittoSzerkeszt"); // NOI18N

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(51, 51, 51));
        jLabel1.setText("Beszállitó neve:");

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Szállitási költség:");

        beszalittoNeve.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        szalitasiKoltseg.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        BeszalittoSzerk.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        BeszalittoSzerk.setText("Módosítás");
        BeszalittoSzerk.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BeszalittoSzerkActionPerformed(evt);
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

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel1)
                            .addComponent(jLabel2))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(beszalittoNeve, javax.swing.GroupLayout.DEFAULT_SIZE, 147, Short.MAX_VALUE)
                            .addComponent(szalitasiKoltseg))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 24, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(BeszalittoSzerk)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel1)
                        .addComponent(beszalittoNeve, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(szalitasiKoltseg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(BeszalittoSzerk)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void BeszalittoSzerkActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BeszalittoSzerkActionPerformed
        if(!BeszalittoNeve.equals(beszalittoNeve.getText()))
        {
            String besz_id = FoAblak.mysql.Leker("beszallitok", "id","WHERE Nev='"+BeszalittoNeve+"'");
            FoAblak.mysql.AdatAtir("beszallitok", "Nev", beszalittoNeve.getText(), "WHERE id='"+besz_id+"'");
            FoAblak.mysql.AdatAtir("beszallitok", "SzallKolt", szalitasiKoltseg.getText(), "WHERE id='"+besz_id+"'");
            FoAblak.AblakFrissit("BeszalittokLista");
            FoAblak.AblakFrissit("RaktarUjAnyag",1);
            FoAblak.AblakFrissit("TermekLista",1);
            FoAblak.AblakFrissit("TermekLista",2);
            FoAblak.AblakFrissit("UjTermek",3,BeszalittoNeve,beszalittoNeve.getText());
            FoAblak.InfoPanel("Sikeres - módosítva a beszálittó neve!");
            BeszalittoNeve = beszalittoNeve.getText();
            this.setTitle("Beszálittó szerkesztés " + BeszalittoNeve);
        }
        else if(!koltseg.equals(szalitasiKoltseg.getText()))
        {
            String SzallKolt = szalitasiKoltseg.getText();
            if(!szalitasiKoltseg.getText().substring(szalitasiKoltseg.getText().length()-2,szalitasiKoltseg.getText().length()).toLowerCase().equals("ft")) {
                SzallKolt = szalitasiKoltseg.getText() + " Ft";
            }
            String besz_id = FoAblak.mysql.Leker("beszallitok", "SzallKolt","WHERE Nev='"+BeszalittoNeve+"'");
            FoAblak.mysql.AdatAtir("beszallitok", "SzallKolt", SzallKolt, "WHERE id='"+besz_id+"'");
            FoAblak.InfoPanel("Sikeres - módosítva a beszálittó - szállitási költsége!");
            FoAblak.AblakFrissit("BeszalittokLista");
        }
    }//GEN-LAST:event_BeszalittoSzerkActionPerformed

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
    private javax.swing.JButton BeszalittoSzerk;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JTextField beszalittoNeve;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JTextField szalitasiKoltseg;
    // End of variables declaration//GEN-END:variables
}