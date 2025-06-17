package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class MunkaSzerkeszt extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(MunkaSzerkeszt.class.getName());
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
    String MNev = "";
    String MCim = "";
    String Munkaid = "";
    String generalkod;
    String generalnev = "";
    Border EredetiBorder = null;
    int Brutto_jel = 0;
    BasicInternalFrameUI EredetiUI = null;
   
    public MunkaSzerkeszt(KezeloFelulet ablak, String id, String Nev, String cim) {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png")));
        setTitle("Munka szerkesztése: " + Nev);
        Munkaid = id;
        MNev = Nev;
        MCim = cim;
        FoAblak = ablak;
        logger.info("Az id szama: " + Munkaid);
        MunkaNev.setText(MNev);
        MunkaCim.setText(MCim);
        //Lekérjük a munka távolságát 
        Tavolsag.setText(FoAblak.mysql.Leker("munkak", "munkatav", "WHERE id='"+Munkaid+"'"));
        //Lekérjük a generál kivitelező nevét és beállitjuk a listában
        General_Lista();
        generalkod = (FoAblak.mysql.Leker("munkak", "general", "WHERE id='"+Munkaid+"'"));
        generalnev = (FoAblak.mysql.Leker("general_kivitelezok", "nev", "WHERE id='"+generalkod+"'"));
        generalok.setSelectedItem(generalnev);
        //Lekérjük a mappa nevét
        mappa.setText(FoAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='"+Munkaid+"'"));
        if(Funkciok.SzovegSzamma(FoAblak.mysql.Leker("munkak", "brutto", "WHERE munkanev='"+MNev+"' AND munkacime='"+MCim+"'")) == 1) {
            brutto.setSelected(true);
            Brutto_jel = 1;
        }
        setLocation(100,100);
        Beill();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        MunkaNev = new javax.swing.JTextField();
        MunkaCim = new javax.swing.JTextField();
        Tavolsag = new javax.swing.JTextField();
        ujMunkaBtn = new javax.swing.JButton();
        Text1 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        brutto = new javax.swing.JCheckBox();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        mappa = new javax.swing.JTextField();
        generalok = new javax.swing.JComboBox();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Munka szerkesztése");
        setName("MunkaSzerkeszt"); // NOI18N

        jLabel1.setText("Munka neve:");

        jLabel2.setText("Címe:");

        jLabel3.setText("Távolság:");

        ujMunkaBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        ujMunkaBtn.setText("Mentés");
        ujMunkaBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujMunkaBtnActionPerformed(evt);
            }
        });

        Text1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text1.setForeground(new java.awt.Color(51, 51, 51));
        Text1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Modify.png"))); // NOI18N
        Text1.setText("Szerkesztés:");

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

        brutto.setText("Bruttó anyag költség számítás");

        jLabel4.setText("Generál:");

        jLabel5.setText("Mappa:");

        mappa.setEnabled(false);

        generalok.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                generalokActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(Text1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(0, 188, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addComponent(jSeparator1)))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel1)
                                    .addComponent(jLabel2))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(MunkaCim, javax.swing.GroupLayout.DEFAULT_SIZE, 228, Short.MAX_VALUE)
                                    .addComponent(MunkaNev)))
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addGap(20, 20, 20)
                                .addComponent(jLabel4)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(generalok, 0, 233, Short.MAX_VALUE))
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addGap(25, 25, 25)
                                .addComponent(jLabel5)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(mappa, javax.swing.GroupLayout.PREFERRED_SIZE, 229, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addGap(15, 15, 15)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(ujMunkaBtn)
                                    .addComponent(brutto)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel3)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(Tavolsag, javax.swing.GroupLayout.PREFERRED_SIZE, 228, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(KivalasBtn)
                            .addComponent(BezarBtn))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 5, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(Text1))
                .addGap(18, 18, 18)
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
                    .addComponent(Tavolsag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(5, 5, 5)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(generalok, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(mappa, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(brutto)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ujMunkaBtn)
                .addContainerGap(107, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void ujMunkaBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujMunkaBtnActionPerformed
        String MunkaNeve = MunkaNev.getText();
        String MunkaCime = MunkaCim.getText();
        String MunkaTavolsag  = Tavolsag.getText();
        String General  = Integer.toString(generalok.getSelectedIndex());
        Brutto_jel = 0;
        if(brutto.isSelected()) {
            Brutto_jel = 1;
        }
        if(!MunkaNeve.equals("") && !MunkaCime.equals("") && !MunkaTavolsag.equals(""))
        {
            FoAblak.mysql.AdatAtir("munkak", "munkanev", MunkaNeve, "WHERE id='"+Munkaid+"'");
            FoAblak.mysql.AdatAtir("munkak", "munkacime", MunkaCime, "WHERE id='"+Munkaid+"'");
            FoAblak.mysql.AdatAtir("munkak", "munkatav", MunkaTavolsag, "WHERE id='"+Munkaid+"'");
            FoAblak.mysql.AdatAtir("munkak", "general", General, "WHERE id='"+Munkaid+"'");
            FoAblak.mysql.AdatAtir("munkak", "brutto", Brutto_jel +"", "WHERE id='"+Munkaid+"'");
            FoAblak.InfoPanel("Sikeres - Munka sikeressen módosítva!");
            FoAblak.AblakFrissit("UjNapiBejegyzes",1);
            FoAblak.AblakFrissit("MunkaLista");
            FoAblak.AblakFrissit("MunkaKivalasztas",2);
            MNev = MunkaNeve;
            MCim = MunkaCime;
        }
        else {
            FoAblak.InfoPanel("Sikertelen - Minden adat kitöltése kötelező!");
        }
    }//GEN-LAST:event_ujMunkaBtnActionPerformed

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
    public void General_Lista() {
        try {
            // Lekérdezzük az összes rekordot a general_kivitelezok táblából
            List<Map<String, Object>> genRecords = FoAblak.mysql.lekerAdatok(
                "general_kivitelezok",
                Arrays.asList("nev"),
                ""
            );
            // Iterálunk az eredményeken és csak akkor adjuk hozzá az itemet, ha a "nev" nem "Nem generál munka"
            for (Map<String, Object> record : genRecords) {
                String munkanev = record.get("nev").toString();
                if (!munkanev.equals("Nem generál munka")) {
                    generalok.addItem(munkanev);
                }
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Hiba történt", e);
        }

        generalok.setSelectedItem(generalok.getItemCount()-1);
    }
    private void generalokActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_generalokActionPerformed

    }//GEN-LAST:event_generalokActionPerformed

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
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JTextField MunkaCim;
    private javax.swing.JTextField MunkaNev;
    private javax.swing.JTextField Tavolsag;
    private javax.swing.JLabel Text1;
    private javax.swing.JCheckBox brutto;
    private javax.swing.JComboBox generalok;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JTextField mappa;
    private javax.swing.JButton ujMunkaBtn;
    // End of variables declaration//GEN-END:variables
}