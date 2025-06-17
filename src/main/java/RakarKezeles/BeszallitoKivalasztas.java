package RakarKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import RakarKezeles.RaktarUjAnyagKi;
import RakarKezeles.RaktarUjAnyagVissza;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import org.flexdock.docking.DockingManager;

public class BeszallitoKivalasztas extends javax.swing.JDialog {
    private static final Logger logger = Logger.getLogger(MunkaKivalasztas.class.getName());
    ArchivKivalaszto ablak = null;
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }
    private Timer longPressTimer;
    private boolean longPressTriggered = false;

    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            Funkciok.Beszallitok(FoAblak, beszalitto, "");
        }
        else if(Tipus == 2) {
            if(FoAblak.mysql.LekerSzam("archivBe") == 0)
                ArchivBetolt.setVisible(false);
            else 
                ArchivBetolt.setVisible(true);
        }
    }
    
    RaktarUjAnyag kisablak = null;
    KezeloFelulet FoAblak = null;

    public BeszallitoKivalasztas(KezeloFelulet Foablak, RaktarUjAnyag KisAblak) {
        //super(FoAblak);
        kisablak = KisAblak;
        FoAblak = Foablak;
        
        initComponents();
        setLocation(200, 200);
        //FoAblak.TartalomTerulet.add(this);
        Funkciok.Beszallitok(FoAblak, beszalitto, "");
        show();
        if(FoAblak.mysql.LekerSzam("archivBe") == 0) {
            ArchivBetolt.setVisible(false);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        MentesBtn = new javax.swing.JButton();
        beszalitto = new javax.swing.JComboBox();
        ArchivBetolt = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Beszállító választó");
        setAlwaysOnTop(true);
        setName("BeszallitoKivalasztas"); // NOI18N
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/delivery.png"))); // NOI18N
        jLabel1.setText("Válassz beszállítót.");

        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
            }
        });

        beszalitto.setFont(new java.awt.Font("Calibri Light", 1, FoAblak.BetuMeret));
        beszalitto.setForeground(new java.awt.Color(51, 51, 51));
        beszalitto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                beszalittoActionPerformed(evt);
            }
        });

        ArchivBetolt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Clipboard.png"))); // NOI18N
        ArchivBetolt.setText("Archív betöltés");
        ArchivBetolt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ArchivBetoltActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(ArchivBetolt)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MentesBtn))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(beszalitto, javax.swing.GroupLayout.PREFERRED_SIZE, 273, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel1))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(beszalitto, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(MentesBtn)
                    .addComponent(ArchivBetolt))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        FoAblak.ValtoAblak.remove(kisablak);
    }//GEN-LAST:event_formWindowClosing

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        MentesGomb();
    }//GEN-LAST:event_MentesBtnActionPerformed

    private void beszalittoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_beszalittoActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_beszalittoActionPerformed

    private void ArchivBetoltActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ArchivBetoltActionPerformed
        ablak = new ArchivKivalaszto(FoAblak, ArchivKivalaszto.AblakTipusok.UjAnyagBe, kisablak);
            ablak.setVisible(true);
            ablak.setName("ArchivKivalasztoBe"); 
           DockingManager.registerDockable(ablak);  
        
    }//GEN-LAST:event_ArchivBetoltActionPerformed
    
    void MentesGomb() {

                    this.hide();
                    ((JComponent) kisablak.getGlassPane()).setVisible(false);
                    kisablak.beszalitto.setSelectedItem(beszalitto.getSelectedItem());
            
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton ArchivBetolt;
    private javax.swing.JButton MentesBtn;
    public javax.swing.JComboBox beszalitto;
    private javax.swing.JLabel jLabel1;
    // End of variables declaration//GEN-END:variables
}
