package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.beans.PropertyVetoException;
import java.util.Vector;
import javax.swing.ImageIcon;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class RajzAlapTar extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RajzAlapTar.class.getName());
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
    Tervezo AlAblak;
    Vector columnNames = new Vector();
    
    public RajzAlapTar(KezeloFelulet foAblak, Tervezo kisAblak) {
        FoAblak = foAblak;
        AlAblak = kisAblak;
        
        columnNames.add("Ssz");
        columnNames.add("Tétel megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Szín");
        columnNames.add("Mutat");
        initComponents();
        Indito();
        
        this.setLocation(200, 100);
    }
    
    public void Beill() {
        EredetiUI =  (BasicInternalFrameUI) this.getUI(); 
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
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png")));
        Beill();
        Kivalas();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        Gk1 = new javax.swing.ButtonGroup();
        FajlKivalasztas = new javax.swing.JFileChooser();
        HosszMerBTN = new javax.swing.JButton();
        KicsinyitesPanel = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        nagyito = new javax.swing.JSlider();
        nagyitas_ertek = new javax.swing.JTextField();
        Minusz = new javax.swing.JButton();

        FajlKivalasztas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FajlKivalasztasActionPerformed(evt);
            }
        });

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Táblázat");
        setAlignmentX(100.0F);
        setAlignmentY(100.0F);
        setName("RajzAlapTar"); // NOI18N

        HosszMerBTN.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/szelesseg.png"))); // NOI18N
        HosszMerBTN.setToolTipText("Hossz mérés");
        HosszMerBTN.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                HosszMerBTNActionPerformed(evt);
            }
        });

        jButton1.setText("Mentés");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        nagyito.setMaximum(200);
        nagyito.setValue(100);
        nagyito.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent evt) {
                nagyitoStateChanged(evt);
            }
        });

        nagyitas_ertek.setText("100%");
        nagyitas_ertek.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                nagyitas_ertekActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout KicsinyitesPanelLayout = new javax.swing.GroupLayout(KicsinyitesPanel);
        KicsinyitesPanel.setLayout(KicsinyitesPanelLayout);
        KicsinyitesPanelLayout.setHorizontalGroup(
            KicsinyitesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, KicsinyitesPanelLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(nagyito, javax.swing.GroupLayout.PREFERRED_SIZE, 109, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(171, 171, 171))
            .addGroup(KicsinyitesPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(KicsinyitesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jButton1)
                    .addComponent(nagyitas_ertek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        KicsinyitesPanelLayout.setVerticalGroup(
            KicsinyitesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(KicsinyitesPanelLayout.createSequentialGroup()
                .addComponent(nagyito, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(nagyitas_ertek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton1)
                .addGap(0, 9, Short.MAX_VALUE))
        );

        Minusz.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kuka.png"))); // NOI18N
        Minusz.setToolTipText("Törlés");
        Minusz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MinuszActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(KicsinyitesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 188, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(HosszMerBTN)
                    .addComponent(Minusz))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(HosszMerBTN, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(KicsinyitesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Minusz, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 400, Short.MAX_VALUE))
        );

        getAccessibleContext().setAccessibleName("RajzOlvasoTabla");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    
    private void FajlKivalasztasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlKivalasztasActionPerformed
        
    }//GEN-LAST:event_FajlKivalasztasActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        jButton1.setVisible(false);
        AlAblak.MeretArany.setVisible(true);
        AlAblak.Txt.setText("Kérlek jelölj be a rajzon egy ismert szakaszt, majd annak add meg a hosszát cm-ben.");
        AlAblak.allapot = 0;
    }//GEN-LAST:event_jButton1ActionPerformed

    private void nagyitoStateChanged(javax.swing.event.ChangeEvent evt) {//GEN-FIRST:event_nagyitoStateChanged
        nagyitas_ertek.setText(nagyito.getValue()+"%");
        double Oszto = 100.0 / nagyito.getValue();
        double Oszt = 1.0 / Oszto;
        //logger.info("A nagyitas: " + nagyitas.getSelectedItem().toString() + "\r\n");
        //logger.info("Az osztó2: " + 100 / Funkciok.SzovegSzamma(nagyitas.getSelectedItem().toString().replaceAll("%", "")) + "\r\n");
        double kulonbseg = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "nagyitas", "WHERE id='"+AlAblak.RajzId+"'")) / nagyito.getValue();
        AlAblak.marany = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("rajzok", "marany", "WHERE id='"+AlAblak.RajzId+"'")) * kulonbseg;
        int UjW = (int) Math.round(AlAblak.EredetiW*Oszt);
        int UjH = (int) Math.round(AlAblak.EredetiH*Oszt);
        logger.info("Új méretek: " + UjW + " - " + UjH + "\r\n");
        if(UjW > 0 && UjH > 0) {
            AlAblak.TervRajzLabel.setIcon((new ImageIcon(AlAblak.getScaledImage(AlAblak.EredetiIcon, UjW, UjH))));
            ((TervRajz) AlAblak.TervRajzLabel).Oszto = Oszt;
        }
        FoAblak.mysql.AdatAtir("rajzok", "beall_nagyitas", nagyito.getValue()+"", "WHERE id='"+AlAblak.RajzId+"'");
    }//GEN-LAST:event_nagyitoStateChanged

    private void nagyitas_ertekActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_nagyitas_ertekActionPerformed
        String input = nagyitas_ertek.getText().replaceAll("[^0-9]", ""); // Csak számok megtartása
                if (!input.isEmpty()) {
                    try {
                        int ertek = Funkciok.SzovegSzamma(input);
                        // Érték korlátozása a JSlider határain belül
                        ertek = Math.max(nagyito.getMinimum(), Math.min(ertek, nagyito.getMaximum()));
                        nagyito.setValue(ertek);
                    } catch (NumberFormatException ex) {
                        //JOptionPane.showMessageDialog(frame, "Érvénytelen szám!", "Hiba", JOptionPane.ERROR_MESSAGE);
                        
                    }
                }
    }//GEN-LAST:event_nagyitas_ertekActionPerformed

    private void MinuszActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MinuszActionPerformed
        AlAblak.Txt.setText("Kattints a törölni kívánt szakaszra.");
        AlAblak.allapot = 11;
    }//GEN-LAST:event_MinuszActionPerformed

    private void HosszMerBTNActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_HosszMerBTNActionPerformed
        AlAblak.Txt.setText("Szakasz hossz mérés, kérlek add meg az első pontot.");
        AlAblak.allapot = 3;
    }//GEN-LAST:event_HosszMerBTNActionPerformed
    
    public void Kivalas() {
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER, 0);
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
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JFileChooser FajlKivalasztas;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    public javax.swing.JButton HosszMerBTN;
    public javax.swing.JPanel KicsinyitesPanel;
    public javax.swing.JButton Minusz;
    public javax.swing.JButton jButton1;
    public javax.swing.JTextField nagyitas_ertek;
    public javax.swing.JSlider nagyito;
    // End of variables declaration//GEN-END:variables

}