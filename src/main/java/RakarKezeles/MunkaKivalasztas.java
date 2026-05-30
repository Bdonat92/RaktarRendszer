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

public class MunkaKivalasztas extends javax.swing.JDialog {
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
    AblakTipusok AblakTipus;
    public enum AblakTipusok {
        UjAnyagKi,
        UjAnyagVissza,
        UjAnyagEladas
    }

    public void AblakFrissit(int Tipus) {
        if (Tipus == 1) {
        if(FoAblak.mysql.LekerSzam("archivKi") > 0) {
                ArchivBetolt.setVisible(true);
            }
            else {
                ArchivBetolt.setVisible(false);
                if(ablak != null) {
                    ablak.dispose();
                }
            }
        }
        else if(Tipus == 2) {
            switch(AblakTipus) {
                case UjAnyagKi, UjAnyagVissza -> Funkciok.MunkaListaLeker(FoAblak, KatFa1, "allapot='2'");
                case UjAnyagEladas -> Funkciok.VevoListaLeker(FoAblak, KatFa1);
            }
        }
    }
    
    RaktarUjAnyagKi kisablak = null;
    RaktarUjAnyagVissza kisablak2 = null;
    RaktarUjAnyagEladas kisablak3 = null;
    KezeloFelulet FoAblak = null;

    public MunkaKivalasztas(KezeloFelulet Foablak, RaktarUjAnyagKi KisAblak) {
        //super(FoAblak);
        kisablak = KisAblak;
        FoAblak = Foablak;
        
        initComponents();
        Funkciok.MunkaListaLeker(FoAblak, KatFa1, "allapot='2'");
        setLocation(200, 200);
        if(FoAblak.mysql.LekerSzam("archivKi") == 0) {
            ArchivBetolt.setVisible(false);
        }
        AblakTipus = AblakTipusok.UjAnyagKi;
        //FoAblak.TartalomTerulet.add(this);
        show();
    }
    public MunkaKivalasztas(KezeloFelulet Foablak, RaktarUjAnyagEladas KisAblak) {
        //super(FoAblak);
        kisablak3 = KisAblak;
        FoAblak = Foablak;
        
        initComponents();
        Funkciok.VevoListaLeker(FoAblak, KatFa1);
        szoveg.setText("Válassz vevőt");
        setLocation(200, 200);
        if(FoAblak.mysql.LekerSzam("archivEladas") == 0) {
            ArchivBetolt.setVisible(false);
        }
        AblakTipus = AblakTipusok.UjAnyagEladas;
        //FoAblak.TartalomTerulet.add(this);
        show();
    }
    public MunkaKivalasztas(KezeloFelulet Foablak, RaktarUjAnyagVissza KisAblak) {
        //super(FoAblak);
        kisablak2 = KisAblak;
        FoAblak = Foablak;
        
        initComponents();
        Funkciok.MunkaListaLeker(FoAblak, KatFa1, "allapot='2'");
        setLocation(200, 200);
        if(FoAblak.mysql.LekerSzam("archivVissza") == 0) {
            ArchivBetolt.setVisible(false);
        }
        AblakTipus = AblakTipusok.UjAnyagVissza;
        //FoAblak.TartalomTerulet.add(this);
        show();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa1 = new javax.swing.JTree();
        szoveg = new javax.swing.JLabel();
        MentesBtn = new javax.swing.JButton();
        ArchivBetolt = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Projekt választó");
        setAlwaysOnTop(true);
        setName("MunkaKivalasztas"); // NOI18N
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        jScrollPane2.setBorder(null);

        KatFa1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KatFa1MouseClicked(evt);
            }
            public void mousePressed(java.awt.event.MouseEvent evt) {
                KatFa1MousePressed(evt);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                KatFa1MouseReleased(evt);
            }
        });
        jScrollPane2.setViewportView(KatFa1);

        szoveg.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/delivery.png"))); // NOI18N
        szoveg.setText("Válassz projektet.");

        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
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
                    .addComponent(jScrollPane2)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(szoveg)
                        .addGap(0, 635, Short.MAX_VALUE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(ArchivBetolt)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MentesBtn)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(szoveg)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 325, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(MentesBtn)
                    .addComponent(ArchivBetolt))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        FoAblak.ValtoAblak.remove(kisablak);
        FoAblak.ValtoAblak.remove(kisablak2);
        FoAblak.ValtoAblak.remove(kisablak3);
    }//GEN-LAST:event_formWindowClosing

    private void KatFa1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KatFa1MouseClicked
        //MentesGomb(evt);
    }//GEN-LAST:event_KatFa1MouseClicked

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        MentesGomb(null);
    }//GEN-LAST:event_MentesBtnActionPerformed

    private void ArchivBetoltActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ArchivBetoltActionPerformed
        switch(AblakTipus) {
            case UjAnyagKi -> ablak = new ArchivKivalaszto(FoAblak, ArchivKivalaszto.AblakTipusok.UjAnyagKi, kisablak);
            case UjAnyagVissza -> ablak = new ArchivKivalaszto(FoAblak, ArchivKivalaszto.AblakTipusok.UjAnyagVissza, kisablak2);
            case UjAnyagEladas -> ablak = new ArchivKivalaszto(FoAblak, ArchivKivalaszto.AblakTipusok.Eladas, kisablak3);
        }
        ablak.setVisible(true);
        DockingManager.registerDockable(ablak);
    }//GEN-LAST:event_ArchivBetoltActionPerformed

    private void KatFa1MousePressed(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KatFa1MousePressed
            longPressTriggered = false;
            longPressTimer = new Timer(500, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    longPressTriggered = true;
                    MentesGomb(null);
                }
            });
            longPressTimer.setRepeats(false);
            longPressTimer.start();
    }//GEN-LAST:event_KatFa1MousePressed

    private void KatFa1MouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KatFa1MouseReleased
        TreePath pathUnder = KatFa1.getClosestPathForLocation(evt.getX(), evt.getY());
        if (pathUnder != null) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) pathUnder.getLastPathComponent();
            if (!node.isLeaf()) {
                KatFa1.expandPath(pathUnder);
                if (longPressTimer != null && longPressTimer.isRunning()) {
                    longPressTimer.stop();
                }
                return;
            }
        }
        if (longPressTimer != null && longPressTimer.isRunning()) {
            longPressTimer.stop();
        }
        if (!longPressTriggered && evt.getClickCount() == 1 && pathUnder != null) {
            DefaultMutableTreeNode leafNode = (DefaultMutableTreeNode) pathUnder.getLastPathComponent();
            if (leafNode.isLeaf()) {
                KatFa1.setSelectionPath(pathUnder);
                MentesGomb(null);
            }
        }
    }//GEN-LAST:event_KatFa1MouseReleased
    
    void MentesGomb(java.awt.event.MouseEvent evt) {
        if(evt == null || (evt != null && evt.getClickCount() == 2)) {
            TreePath[] mappalista = KatFa1.getSelectionPaths();

            if(mappalista != null) {
                String[] SzetBont = mappalista[0].toString().substring(1, mappalista[0].toString().length()-1).split(", ");
                if(SzetBont.length == 3 && SzetBont[1].equals("Egyéni megrendelők")) {
                    if(kisablak != null) {
                        kisablak.munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='2'");
                        kisablak.munkanev = SzetBont[2];
                    }
                    else {
                        kisablak2.munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='2'");
                        kisablak2.munkanev = SzetBont[2];
                    }
                }
                else if(SzetBont.length == 3 && SzetBont[1].equals("Generál kivitelezés")) {
                    if(kisablak != null) {
                        kisablak.munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='25'");
                        kisablak.munkanev = SzetBont[2];
                    }
                    else {
                        kisablak2.munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[2]+"' AND general='25'");
                        kisablak2.munkanev = SzetBont[2];
                    }
                }
                else if(SzetBont.length == 4) {
                    if(kisablak != null) {
                        String generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='"+SzetBont[2]+"'");
                        kisablak.munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[3]+"' AND general='"+generalId+"'");
                        kisablak.munkanev = SzetBont[3];
                    }
                    else {
                        String generalId = FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='"+SzetBont[2]+"'");
                        kisablak2.munka = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+SzetBont[3]+"' AND general='"+generalId+"'");
                        kisablak2.munkanev = SzetBont[3];
                    }
                }
                else {
                    if(kisablak3 != null) {
                        kisablak3.munka = FoAblak.mysql.Leker("vevok", "id", "WHERE nev='"+SzetBont[1]+"'");
                        kisablak3.munkanev = SzetBont[1];
                    }
                }

            }
            switch(AblakTipus) {
                case UjAnyagKi:
                    if(!kisablak.munkanev.isEmpty()) {
                    this.hide();
                    ((JComponent) kisablak.getGlassPane()).setVisible(false);
                    kisablak.MunkaMegnevezes.setText(kisablak.MunkaMegnevezes.getText() + kisablak.munkanev);
                }
                break;
                case UjAnyagVissza:
                if(!kisablak2.munkanev.isEmpty()) {
                    this.hide();
                    ((JComponent) kisablak2.getGlassPane()).setVisible(false);
                    kisablak2.MunkaMegnevezes.setText(kisablak2.MunkaMegnevezes.getText() + kisablak2.munkanev);
                }
                break;
                case UjAnyagEladas:
                    if(!kisablak3.munkanev.isEmpty()) {
                        this.hide();
                        ((JComponent) kisablak3.getGlassPane()).setVisible(false);
                        kisablak3.MunkaMegnevezes.setText(kisablak3.MunkaMegnevezes.getText() + kisablak3.munkanev);
                    }
                    break;
            }
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton ArchivBetolt;
    private javax.swing.JTree KatFa1;
    private javax.swing.JButton MentesBtn;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JLabel szoveg;
    // End of variables declaration//GEN-END:variables
}
