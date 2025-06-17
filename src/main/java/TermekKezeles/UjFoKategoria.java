package TermekKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import javax.swing.DefaultComboBoxModel;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;


public class UjFoKategoria extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjFoKategoria.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    KezeloFelulet FoAblak = null;
    Vector PozicioElemek=new Vector();
    final DefaultComboBoxModel model = new DefaultComboBoxModel(PozicioElemek);
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public UjFoKategoria(KezeloFelulet foAblak) {
        PozicioElemek.add("1");
        model.setSelectedItem(1);
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        FoAblak = foAblak;
        PozicioGombBeallit();
        this.setLocation(200, 100);
        Beill();
        KategoriakBetolt();
    }
    
    public void KategoriakBetolt() {
        Kategoriak.removeAllItems();
        Kategoriak.addItem("Kategóriák (0)");

        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "kategoriak",
            Arrays.asList("nev", "id"),
            "ORDER by pozicio ASC"
        );
        for (Map<String, Object> rec : records) {
            String nev = rec.get("nev").toString();
            String id = rec.get("id").toString();
            Kategoriak.addItem(nev + " (" + id + ")");
        }

    }
    

    public void PozicioGombBeallit() {
        for(int a = PozicioElemek.size()+1; a <= FoAblak.mysql.LekerSzam("kategoriak")+1; a++) {
            PozicioElemek.add(a);
            model.setSelectedItem(PozicioElemek.size());
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        megnevezes = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        pozicio = new javax.swing.JComboBox(model);
        mentes = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel4 = new javax.swing.JLabel();
        Kategoriak = new javax.swing.JComboBox<>();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új kategória felvétele");
        setMinimumSize(new java.awt.Dimension(258, 170));
        setName("UjFoKategoria"); // NOI18N

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Kategória megnevezése:");

        megnevezes.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        megnevezes.setMinimumSize(new java.awt.Dimension(6, 22));
        megnevezes.setPreferredSize(new java.awt.Dimension(6, 22));
        megnevezes.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                megnevezesKeyReleased(evt);
            }
        });

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Pozíció:");

        mentes.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        mentes.setText("Mentés");
        mentes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mentesActionPerformed(evt);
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

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Delivery.png"))); // NOI18N
        Text2.setText("Kategória adatok");

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Fő kategóriája:");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(0, 0, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(Text2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jSeparator1)))
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel3)
                            .addComponent(jLabel2)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(megnevezes, javax.swing.GroupLayout.DEFAULT_SIZE, 165, Short.MAX_VALUE)
                            .addComponent(pozicio, 0, 165, Short.MAX_VALUE)
                            .addComponent(Kategoriak, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addContainerGap(43, Short.MAX_VALUE))))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(mentes)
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
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Text2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(megnevezes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(Kategoriak, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(pozicio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 17, Short.MAX_VALUE)
                .addComponent(mentes)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void megnevezesKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_megnevezesKeyReleased
        if(!megnevezes.getText().equals("")) {
            this.setTitle("Új kategória - " + megnevezes.getText());
        }
        else {
            this.setTitle("Új kategória");
        }
    }//GEN-LAST:event_megnevezesKeyReleased

    private void mentesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mentesActionPerformed
        if(!megnevezes.getText().equals("")) {
            this.setTitle("Új kategória");
            FoAblak.InfoPanel("Sikeresen hozzáadva a(z) \""+megnevezes.getText()+"\" nevű kategória!");
            String text = Kategoriak.getSelectedItem().toString();
            logger.info("hozzáadás:" + text+"\r\n");
            int lastOpen = text.lastIndexOf('(');
            int lastClose = text.lastIndexOf(')');
            // Reguláris kifejezés az utolsó zárójelben lévő szám kinyerésére

            String foid = text.substring(lastOpen + 1, lastClose);
            
            FoAblak.mysql.UjKategoria(megnevezes.getText(), pozicio.getSelectedItem().toString(), foid);
            megnevezes.setText("");
            KategoriakBetolt();
            PozicioGombBeallit();
            FoAblak.AblakFrissit("RaktarUjAnyag",2);
            FoAblak.AblakFrissit("RendelesKalk",2);
            FoAblak.AblakFrissit("RaktarUjAnyagKi",2);
            FoAblak.AblakFrissit("TermekKategoria");
            FoAblak.AblakFrissit("UjTermek",1);
            FoAblak.AblakFrissit("Leltar",1);
            FoAblak.AblakFrissit("TermekLista",1);
        }
        else {
            FoAblak.InfoPanel("Sikertelen - Nem adtál meg elnevezést!");
        }
    }//GEN-LAST:event_mentesActionPerformed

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
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JComboBox<String> Kategoriak;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JTextField megnevezes;
    private javax.swing.JButton mentes;
    private javax.swing.JComboBox pozicio;
    // End of variables declaration//GEN-END:variables
}
