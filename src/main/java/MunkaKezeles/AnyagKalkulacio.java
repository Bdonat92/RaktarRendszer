package MunkaKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import javax.swing.JCheckBox;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class AnyagKalkulacio extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(AnyagKalkulacio.class.getName());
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
    GipszkartonFal kartonPanel = null;
    GipszkartonMennyezet GipszMennyezet = null;
    Szarazvakolat SzarazVakolat = null;
    kazettasMennyezet kazettas = null;
    Tetoter Teto = null;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public AnyagKalkulacio(KezeloFelulet ablak) 
    {
        FoAblak = ablak;
        initComponents();
        Beill();
    }
    

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel3 = new javax.swing.JLabel();
        valaszto = new javax.swing.JComboBox();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Anyag Kalkulácó");
        setName("AnyagKalkulacio"); // NOI18N

        jLabel3.setText("Elvégezendő munka:");

        valaszto.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Válassz", "Válaszfal", "Gipszkarton mennyezet", "Kazettás mennyezet", "Szárazvakolat", "Tetőtér", "Előtétfal" }));
        valaszto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                valasztoActionPerformed(evt);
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
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(valaszto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 611, Short.MAX_VALUE)
                .addComponent(BezarBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KivalasBtn)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel3)
                        .addComponent(valaszto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(352, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void valasztoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_valasztoActionPerformed
        if(valaszto.getSelectedItem().equals("Válassz"))
        {
                mindenAblakTuntet();
        }
        // Amennyiben válaszfalat építtünk, megjelenitjük a főpanelt
        else if(valaszto.getSelectedItem().equals("Válaszfal"))
        {
            if(kartonPanel == null) {
                kartonPanel = new GipszkartonFal(FoAblak);
                kartonPanel.setLocation(5, 40);
                kartonPanel.setSize(900, 900);
                this.add(kartonPanel);
            }
            mindenAblakTuntet();
            kartonPanel.setVisible(true);
            repaint();
            revalidate();
        }
        else if(valaszto.getSelectedItem().equals("Gipszkarton mennyezet"))
        {
                if(GipszMennyezet == null) {
                GipszMennyezet = new GipszkartonMennyezet(FoAblak);
                GipszMennyezet.setLocation(5, 40);
                GipszMennyezet.setSize(900, 900);
                this.add(GipszMennyezet);
            }
            mindenAblakTuntet();
            GipszMennyezet.setVisible(true);
            repaint();
            revalidate();
        }
        else if(valaszto.getSelectedItem().equals("Kazettás mennyezet"))
        {
                if(kazettas == null) {
                kazettas = new kazettasMennyezet(FoAblak);
                kazettas.setLocation(5, 40);
                kazettas.setSize(900, 900);
                this.add(kazettas);
                }
            mindenAblakTuntet();
            kazettas.setVisible(true);
            repaint();
            revalidate();
        }
        else if(valaszto.getSelectedItem().equals("Szárazvakolat"))
        {
                if(SzarazVakolat == null) {
                SzarazVakolat = new Szarazvakolat(FoAblak);
                SzarazVakolat.setLocation(5, 40);
                SzarazVakolat.setSize(900, 900);
                this.add(SzarazVakolat);
                }
            mindenAblakTuntet();
            SzarazVakolat.setVisible(true);
            repaint();
            revalidate();
        }
        else if(valaszto.getSelectedItem().equals("Tetőtér"))
        {
                if(Teto == null) {
                Teto = new Tetoter(FoAblak);
                Teto.setLocation(5, 40);
                Teto.setSize(900, 900);
                this.add(Teto);
                }
            mindenAblakTuntet();
            Teto.setVisible(true);
            repaint();
            revalidate();
        }
    }//GEN-LAST:event_valasztoActionPerformed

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

    public void mindenAblakTuntet()
    {
        if(kartonPanel != null) {
            kartonPanel.setVisible(false);
        }
        if(GipszMennyezet != null) {
            GipszMennyezet.setVisible(false);
        }
        if(kazettas != null) {
            kazettas.setVisible(false);
        }
        if(SzarazVakolat != null) {
            SzarazVakolat.setVisible(false);
        }
        if(Teto != null) {
            Teto.setVisible(false);
        }
    }
    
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
    private javax.swing.JLabel jLabel3;
    private javax.swing.JComboBox valaszto;
    // End of variables declaration//GEN-END:variables
}
