package Eszkozkezeles;

import FoSzal.KezeloFelulet;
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
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
public class SzerszamLista extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(SzerszamLista.class.getName());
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
    List MunkaLista = new ArrayList();
    String feltetel = "";
    DefaultTreeModel defaultTreeModel;
    
    public SzerszamLista(KezeloFelulet ablak) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hulladek.png")));
        FoAblak = ablak;
        Beill();
        SzerszamListaLeker();
    }

    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            for (int i = MunkaLista.size() - 1; i >= 0; i--) {
                MunkaLista.remove(i);
            }
            SzerszamListaLeker();
        }
    }
    
    public void SzerszamListaLeker() {
        MunkaLista.add("");
        DefaultMutableTreeNode munkak;
        DefaultMutableTreeNode egyeni;
        DefaultMutableTreeNode general;
        munkak = new DefaultMutableTreeNode("Munkák");
        general = new DefaultMutableTreeNode("Személyhez rendelt szerszám");
        egyeni = new DefaultMutableTreeNode("Általános szerszám");
        munkak.add(general);
        munkak.add(egyeni);
        List<Map<String, Object>> alkalmazottakRecords = FoAblak.mysql.lekerAdatok(
            "alkalmazottak",
            Arrays.asList("nev", "id"),
            "WHERE aktiv='1' ORDER by nev ASC"
        );

        for (Map<String, Object> appRec : alkalmazottakRecords) {
            String general_nev = appRec.get("nev").toString();
            String general_id = appRec.get("id").toString();
            DefaultMutableTreeNode General = new DefaultMutableTreeNode(general_nev);

            String elozo = "";
            List<Map<String, Object>> szerszamRecords = FoAblak.mysql.lekerAdatok(
                "szerszamlista",
                Arrays.asList("nev", "leltar"),
                "WHERE ember='" + general_id + "' ORDER by nev ASC"
            );
            for (Map<String, Object> szRec : szerszamRecords) {
                String munka_nev = szRec.get("nev").toString() + " (Leltár: " + szRec.get("leltar").toString() + " db)";
                if (!elozo.equals(munka_nev)) {
                    DefaultMutableTreeNode munka = new DefaultMutableTreeNode(munka_nev);
                    General.add(munka);
                    MunkaLista.add(munka_nev);
                    elozo = munka_nev;
                }
            }
            general.add(General);
            if (elozo.equals("")) {
                DefaultMutableTreeNode munka = new DefaultMutableTreeNode("Nincs hozzárendelt szerszám");
                General.add(munka);
            }
        }

        List<Map<String, Object>> szerszamkatRecords = FoAblak.mysql.lekerAdatok(
            "szerszamkat",
            Arrays.asList("id", "nev"),
            "ORDER by nev ASC"
        );
        String elozo = "";
        for (Map<String, Object> katRec : szerszamkatRecords) {
            String kat_nev = katRec.get("nev").toString();
            String kat_id = katRec.get("id").toString();
            if (!elozo.equals(kat_nev)) {
                DefaultMutableTreeNode Kategoriak = new DefaultMutableTreeNode(kat_nev);
                egyeni.add(Kategoriak);

                List<Map<String, Object>> szerszamlistaRecords = FoAblak.mysql.lekerAdatok(
                    "szerszamlista",
                    Arrays.asList("nev", "leltar"),
                    "WHERE kat='" + kat_id + "' ORDER by nev ASC"
                );
                for (Map<String, Object> szRec : szerszamlistaRecords) {
                    String szerszam = szRec.get("nev").toString() 
                                      + " (Leltár: " 
                                      + szRec.get("leltar").toString() 
                                      + " db )";
                    DefaultMutableTreeNode munka = new DefaultMutableTreeNode(szerszam);
                    Kategoriak.add(munka);
                    MunkaLista.add(szerszam);
                }

                MunkaLista.add(Kategoriak);
                elozo = kat_nev;
            }
        }

        
        defaultTreeModel = new DefaultTreeModel( munkak );
        KatFa.setModel(defaultTreeModel);
    }
    
    

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        NapBtn = new javax.swing.JButton();
        Text = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        NapBtn1 = new javax.swing.JButton();
        NapBtn2 = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Szerszámok");
        setToolTipText("");
        setName("SzerszamLista"); // NOI18N

        NapBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        NapBtn.setText("Új szerszám felvétele");
        NapBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapBtnActionPerformed(evt);
            }
        });

        Text.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        Text.setForeground(new java.awt.Color(0, 102, 153));
        Text.setText("Szerszámok:");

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

        jScrollPane2.setViewportView(KatFa);

        NapBtn1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        NapBtn1.setText("Szerszám szerkesztése");
        NapBtn1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapBtn1ActionPerformed(evt);
            }
        });

        NapBtn2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        NapBtn2.setText("Szerszám törlése");
        NapBtn2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapBtn2ActionPerformed(evt);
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
                        .addComponent(NapBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(Text)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 643, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(NapBtn1)
                                    .addComponent(NapBtn2))))
                        .addGap(0, 121, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(NapBtn)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Text)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 264, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(NapBtn1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(NapBtn2)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void NapBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapBtnActionPerformed
        UjSzerszam UjSzerszam = new UjSzerszam(FoAblak);
        UjSzerszam.show();
    }//GEN-LAST:event_NapBtnActionPerformed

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

    private void NapBtn1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapBtn1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_NapBtn1ActionPerformed

    private void NapBtn2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapBtn2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_NapBtn2ActionPerformed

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
    private javax.swing.JTree KatFa;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton NapBtn;
    private javax.swing.JButton NapBtn1;
    private javax.swing.JButton NapBtn2;
    private javax.swing.JLabel Text;
    public javax.swing.JScrollPane jScrollPane2;
    // End of variables declaration//GEN-END:variables
}
