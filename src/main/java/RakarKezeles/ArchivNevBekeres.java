package RakarKezeles;

import FoSzal.KezeloFelulet;
import RakarKezeles.RaktarUjAnyag;
import RakarKezeles.RaktarUjAnyagKi;
import RakarKezeles.RaktarUjAnyagVissza;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import javax.swing.JFrame;

public class ArchivNevBekeres extends javax.swing.JDialog {
    int Tipus = 0;
    KezeloFelulet FoAblak = null;
    Component AlAblak;
    public ArchivNevBekeres(int tipus, String nev, KezeloFelulet Ablak, Component alAblak) {
        initComponents();
        Tipus = tipus;
        archiv_nev.setText(nev);
        FoAblak = Ablak;
        AlAblak = alAblak;
        Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();

        int w = this.getSize().width;
        int h = this.getSize().height;

        int x = (dim.width - w) / 2;
        int y = (dim.height - h) / 2;

        this.setLocation(x, (y - (int) (y * 0.6)));
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        archiv_nev = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Archív - Mentés");
        setAlwaysOnTop(true);

        jLabel1.setText("Archív - Későbbi feldolgozás.");

        jLabel2.setText("Archív megnevezés:");

        jButton1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        jButton1.setText("Mentés");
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
                    .addComponent(archiv_nev)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1)
                            .addComponent(jLabel2))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addGap(176, 176, 176)
                .addComponent(jButton1)
                .addContainerGap(185, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(archiv_nev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton1)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        if(Tipus == 1) { //Bejövő archív
            if(FoAblak.mysql.LekerSzam("archivBe", "WHERE nev='"+archiv_nev.getText()+"'")>0) {
                FoAblak.Informacio("Már van ilyen elmentett nevű bevétel archív!");
            }
            else {
                RaktarUjAnyag ablak = (RaktarUjAnyag) AlAblak;
                ablak.ArchivMentes(archiv_nev.getText());
                this.dispose();
            }
        }
        else if(Tipus == 2) { //Kimenő archív
            if(FoAblak.mysql.LekerSzam("archivKi", "WHERE nev='"+archiv_nev.getText()+"'")>0) {
                FoAblak.Informacio("Már van ilyen elmentett nevű bevétel archív!");
            }
            else {
                RaktarUjAnyagKi ablak = (RaktarUjAnyagKi) AlAblak;
                ablak.ArchiKiMentes(archiv_nev.getText());
                this.dispose();
            }
        }
        else if(Tipus == 3) { //Visszajövő archív
            if(FoAblak.mysql.LekerSzam("archivVissza", "WHERE nev='"+archiv_nev.getText()+"'")>0) {
                FoAblak.Informacio("Már van ilyen elmentett nevű visszahozó archív!");
            }
            else {
                RaktarUjAnyagVissza ablak = (RaktarUjAnyagVissza) AlAblak;
                ablak.ArchivMentes(archiv_nev.getText());
                this.dispose();
            }
        }
        else if(Tipus == 4) { //AnyagEladas archív
            if(FoAblak.mysql.LekerSzam("archivEladas", "WHERE nev='"+archiv_nev.getText()+"'")>0) {
                FoAblak.Informacio("Már van ilyen elmentett nevű eladás archív!");
            }
            else {
                RaktarUjAnyagEladas ablak = (RaktarUjAnyagEladas) AlAblak;
                ablak.ArchivMentes(archiv_nev.getText());
                this.dispose();
            }
        }
    }//GEN-LAST:event_jButton1ActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField archiv_nev;
    private javax.swing.JButton jButton1;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    // End of variables declaration//GEN-END:variables
}
