package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import TermekKezeles.DisabledItemsComboBox;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.DriverManager;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class MunkaDij extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(MunkaDij.class.getName());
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
    MunkaArakPanel Panel;
    int TablaValt = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public MunkaDij(KezeloFelulet foAblak) {
        FoAblak = foAblak;
        Panel = new MunkaArakPanel(FoAblak,this);
        initComponents();
        MunkaTipusok();
        jScrollPane2.hide();
        Beill();
    }
    
    public void MunkaTipusok() {
        box.addItem("Gipszkarton válaszfalak", true, 0);
        box.addItem("50mm-es vázszerkezetre");
        box.addItem("75mm-es vázszerkezetre");
        box.addItem("100mm-es vázszerkezetre");
        box.addItem("Gipszkarton előtétfalak", true);
        box.addItem("CD profil vázra");
        box.addItem("Ragasztással");
        box.addItem("50mm-es vázszerkezetre");
        box.addItem("75mm-es vázszerkezetre");
        box.addItem("100mm-es vázszerkezetre");
        box.addItem("Gipszkarton mennyezetek", true);
        box.addItem("Léc vázra");
        box.addItem("CD vázra");
        box.addItem("Gipszkarton tetőtér", true);
        box.addItem("Ferde sík");
    }
    

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        hulladek = new javax.swing.JComboBox();
        munkanev = box;
        jLabel7 = new javax.swing.JLabel();
        szigVastag = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        szamitasBtn = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTable1 = Panel.tabla;
        jLabel9 = new javax.swing.JLabel();
        glettValt = new javax.swing.JComboBox();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        FuggTxt = new javax.swing.JLabel();
        Fuggesztes = new javax.swing.JTextField();
        FuggCmTxt = new javax.swing.JLabel();
        FodemTxt = new javax.swing.JLabel();
        Fodem = new javax.swing.JComboBox();
        jLabel4 = new javax.swing.JLabel();
        retegSzam = new javax.swing.JTextField();
        jLabel10 = new javax.swing.JLabel();
        NormalGk = new javax.swing.JRadioButton();
        ImprGk = new javax.swing.JRadioButton();
        TuzgatloGk = new javax.swing.JRadioButton();
        jTextField1 = new javax.swing.JTextField();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        kartonvastag = new javax.swing.JComboBox();

        setClosable(true);
        setIconifiable(true);
        setTitle("Munka díj egység árak");
        setName("MunkaDij"); // NOI18N

        jLabel1.setText("Belmagasság:");

        jLabel2.setText("Munka pontos megnevezése:");

        jLabel5.setText("Körülményekből eredő többlet költség:");

        hulladek.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "1%", "2%", "3%", "4%", "5%", "6%", "7%", "8%", "9%", "10%" }));

        munkanev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                munkanevActionPerformed(evt);
            }
        });

        jLabel7.setText("Szigetelés:");

        szigVastag.setText("0");
        szigVastag.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                szigVastagActionPerformed(evt);
            }
        });

        jLabel8.setText("cm");

        szamitasBtn.setText("Számítás");
        szamitasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                szamitasBtnActionPerformed(evt);
            }
        });

        jScrollPane2.setViewportView(jTable1);

        jLabel9.setText("Glett minőség:");

        glettValt.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nincs", "Q1", "Q2", "Q3" }));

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

        jLabel4.setText("Gk. réteg szám:");

        retegSzam.setText("1");

        jLabel10.setText("/oldal");

        Gk.add(NormalGk);
        NormalGk.setSelected(true);
        NormalGk.setText("Normál gk.");

        Gk.add(ImprGk);
        ImprGk.setText("Impregnált gk.");

        Gk.add(TuzgatloGk);
        TuzgatloGk.setText("Tűzgátló gk.");

        jTextField1.setText("270");

        jLabel11.setText("CM");

        jLabel12.setText("Gk. vastagság:");

        kartonvastag.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "12.5 mm", "15 mm" }));

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(7, 7, 7)
                .addComponent(jScrollPane2)
                .addGap(8, 8, 8))
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(22, 22, 22)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel1)
                            .addComponent(jLabel4)
                            .addComponent(jLabel9))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(glettValt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel11))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(retegSzam, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel10))))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(jLabel5)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(hulladek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 44, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel7)
                            .addComponent(jLabel2)
                            .addComponent(jLabel12))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(munkanev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(szigVastag, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel8)))
                                .addGap(44, 44, 44)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(FuggTxt)
                                    .addComponent(FodemTxt))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(Fodem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(szamitasBtn)
                                        .addGap(0, 0, Short.MAX_VALUE))
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(Fuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, 111, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(FuggCmTxt)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 164, Short.MAX_VALUE)
                                        .addComponent(BezarBtn)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(KivalasBtn))))
                            .addComponent(kartonvastag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(NormalGk)
                        .addGap(18, 18, 18)
                        .addComponent(ImprGk)
                        .addGap(18, 18, 18)
                        .addComponent(TuzgatloGk)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel1)
                            .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel11))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel4)
                            .addComponent(retegSzam, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel10))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel9)
                            .addComponent(glettValt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel5)
                            .addComponent(hulladek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(46, 46, 46))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel2)
                                    .addComponent(munkanev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel7)
                                    .addComponent(szigVastag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel8)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(FuggTxt)
                                        .addComponent(Fuggesztes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(FuggCmTxt))
                                    .addComponent(BezarBtn)
                                    .addComponent(KivalasBtn))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(FodemTxt)
                                    .addComponent(Fodem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(szamitasBtn))))
                        .addGap(12, 12, 12)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel12)
                            .addComponent(kartonvastag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(NormalGk)
                            .addComponent(ImprGk)
                            .addComponent(TuzgatloGk))
                        .addGap(32, 32, 32)))
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 254, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void szamitasBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_szamitasBtnActionPerformed
        jScrollPane2.show();
        repaint();
        revalidate();
        Panel.Torol(1);
        String GkTipus = "RB Normál karton 12,5 mm";
        if(Gk.isSelected(ImprGk.getModel())) {
            GkTipus = "RBI Impregnált karton 12,5 mm";
        }
        else if(Gk.isSelected(TuzgatloGk.getModel())) {
            GkTipus = "RF tüzgátló karton 12,5 mm";
        }
        if(munkanev.getSelectedIndex() == 1) {
            Panel.HAdatok = new String[15];
            Panel.AdatSzam = 15;
            //Panel.Fal(50,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev.getSelectedIndex() == 2) {
            Panel.HAdatok = new String[15];
            Panel.AdatSzam = 15;
            //Panel.Fal(75,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev.getSelectedIndex() == 3) {
            Panel.HAdatok = new String[15];
            Panel.AdatSzam = 15;
            //Panel.Fal(100,Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
        }
        if(munkanev.getSelectedIndex() == 11) {
            Panel.HAdatok = new String[21];
            Panel.AdatSzam = 21;
            if(Funkciok.SzovegSzamma(Fuggesztes.getText()) > 12) {
                //Panel.Mennyezet("Léc",2,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
            else {
                //Panel.Mennyezet("Léc",1,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
        }
        if(munkanev.getSelectedIndex() == 12) {
            Panel.HAdatok = new String[21];
            Panel.AdatSzam = 21;
            if(Funkciok.SzovegSzamma(Fuggesztes.getText()) > 12) {
                //Panel.Mennyezet("Fém",2,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
            else {
                //Panel.Mennyezet("Fém",1,Fodem.getSelectedItem().toString(),Funkciok.SzovegSzamma(Fuggesztes.getText()),Funkciok.SzovegSzamma(retegSzam.getText()),GkTipus);
            }
        }
    }//GEN-LAST:event_szamitasBtnActionPerformed

    private void szigVastagActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_szigVastagActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_szigVastagActionPerformed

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

    private void munkanevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_munkanevActionPerformed
        if(munkanev.getSelectedIndex() == 11 || munkanev.getSelectedIndex() == 12) {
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
    }//GEN-LAST:event_munkanevActionPerformed

    private void FuggesztesKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_FuggesztesKeyReleased
        // TODO add your handling code here:
    }//GEN-LAST:event_FuggesztesKeyReleased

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
    private javax.swing.JRadioButton ImprGk;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JRadioButton NormalGk;
    private javax.swing.JRadioButton TuzgatloGk;
    public javax.swing.JComboBox glettValt;
    private javax.swing.JComboBox hulladek;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JComboBox kartonvastag;
    private javax.swing.JComboBox munkanev;
    private javax.swing.JTextField retegSzam;
    private javax.swing.JButton szamitasBtn;
    public javax.swing.JTextField szigVastag;
    // End of variables declaration//GEN-END:variables
}
