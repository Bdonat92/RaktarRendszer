package MunkaKezeles;


import FoSzal.KezeloFelulet;
import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class ujGeneral extends javax.swing.JInternalFrame {
    KezeloFelulet FoAblak;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    AthuzhatoLista ValPanel;
    
    public ujGeneral(KezeloFelulet ablak) {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        FoAblak = ablak;
        setLocation(100,100);
        Beill();
        ValPanel = new AthuzhatoLista();
        ValPanel.setSize(200,200);
        ValPanel.setLocation(50, 110);
        ValPanel.setVisible(true);
        add(ValPanel);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel5 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel2 = new javax.swing.JLabel();
        GeneralNev = new javax.swing.JTextField();
        ujGeneralBtn = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel7 = new javax.swing.JLabel();
        MappaNev = new javax.swing.JTextField();
        jButton1 = new javax.swing.JButton();

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/vcard.png"))); // NOI18N
        jLabel5.setText("Munka adatok");

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új generál kivitelező hozzáadása");
        setName("ujGeneral"); // NOI18N

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Megnevezés:");

        GeneralNev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        GeneralNev.setMinimumSize(new java.awt.Dimension(6, 22));
        GeneralNev.setPreferredSize(new java.awt.Dimension(6, 22));
        GeneralNev.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                GeneralNevKeyReleased(evt);
            }
        });

        ujGeneralBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        ujGeneralBtn.setText("Új generál hozzáadása");
        ujGeneralBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujGeneralBtnActionPerformed(evt);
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
        jLabel4.setText("Adatok");

        jSeparator1.setForeground(new java.awt.Color(204, 204, 204));

        jLabel7.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(51, 51, 51));
        jLabel7.setText("Mappa megnevezése:");

        MappaNev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        MappaNev.setMinimumSize(new java.awt.Dimension(6, 22));
        MappaNev.setPreferredSize(new java.awt.Dimension(6, 22));

        jButton1.setText("Vissza állít");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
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
                        .addGap(86, 86, 86)
                        .addComponent(ujGeneralBtn)
                        .addGap(86, 135, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(GeneralNev, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addComponent(jSeparator1)))))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addComponent(jLabel7)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(MappaNev, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButton1))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel4)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(GeneralNev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7)
                    .addComponent(MappaNev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton1)
                .addGap(182, 182, 182)
                .addComponent(ujGeneralBtn)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void ujGeneralBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujGeneralBtnActionPerformed
        String Nev = GeneralNev.getText();
        String Mappa_nev = MappaNev.getText();
        if(FoAblak.mysql.LekerSzam("general_kivitelezok", "WHERE nev='"+Nev+"' OR mappa_nev='"+Mappa_nev+"'") > 0) {
            FoAblak.InfoPanel("Sikertelen - Már létezik ilyen nevű vagy mappájú generál!");
        }
        else if(!Nev.equals("") && !Mappa_nev.equals("") && !ValPanel.move.isEmpty())
        {
            String minta = "";
            String utolso = " ";
            for(int a = 0; a < ValPanel.move.getSize(); a++) {
                if(a == ValPanel.move.getSize()-1) {
                    utolso = "";
                }
                minta += ValPanel.move.getElementAt(a)+utolso;
            }
            FoAblak.mysql.UjGeneral(Nev,Mappa_nev,minta);
            FoAblak.InfoPanel("Sikeres - Új generál hozzáadva adatbázishoz!");
            String Palyazat_mappa = FoAblak.one_drive + "Munkák/" + Mappa_nev + "/";
            //String Elnyert_mappa = FoAblak.one_drive + "Elnyert_munkák/" + Mappa_nev + "/";
            File Palyazat = new File(Palyazat_mappa);
            //File Elnyert = new File(Elnyert_mappa);
            try{
                Palyazat.mkdir();
                //Elnyert.mkdir();
             } catch(SecurityException se){
             }
            
            FoAblak.AblakFrissit("GeneralLista");
            FoAblak.AblakFrissit("UjMunka");
            GeneralNev.setText("");
            MappaNev.setText("");
            ValPanel.torol();
        }
        else {
            FoAblak.InfoPanel("Sikertelen - Minden adat kitöltése kötelező!");
        }
    }//GEN-LAST:event_ujGeneralBtnActionPerformed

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

    private void GeneralNevKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_GeneralNevKeyReleased
        MappaNevAtir();
    }//GEN-LAST:event_GeneralNevKeyReleased

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        ValPanel.torol();
    }//GEN-LAST:event_jButton1ActionPerformed

    public void MappaNevAtir() {
        MappaNev.setText(GeneralNev.getText().replaceAll(" ", "_").replaceAll("-", "_"));
    }
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            ex.printStackTrace();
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
    private javax.swing.JTextField GeneralNev;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JTextField MappaNev;
    private javax.swing.JButton jButton1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JButton ujGeneralBtn;
    // End of variables declaration//GEN-END:variables
}