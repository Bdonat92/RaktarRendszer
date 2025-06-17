package TermekKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import RakarKezeles.RaktarUjAnyag;
import RakarKezeles.RaktarUjAnyagKi;
import RakarKezeles.RaktarUjAnyagVissza;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class TermekAdatlap extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(TermekAdatlap.class.getName());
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
    int SzabadsagokV = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public TermekAdatlap(KezeloFelulet foAblak, String TermekNev) {
        FoAblak = foAblak;
        initComponents();
        
        setTitle("\""+ TermekNev + "\" adatlapja.");
        Nev.setText(TermekNev);
        String OsszMennyiseg = FoAblak.mysql.Leker("leltar", "SUM(mennyiseg) AS total", "WHERE termek_nev='" + TermekNev + "'");
        raktaron.setText(Funkciok.SzovegDoublera(OsszMennyiseg) + " " + FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='" + TermekNev + "'"));
        
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "raktar_tortenet",
            Arrays.asList("datum", "tid", "egyseg", "mennyiseg", "tipus", "beszallito", "munka", "elotteLeltar"),
                "WHERE termekNev='" + TermekNev + "' AND mennyiseg > 0 ORDER by datum DESC, bejegyzes DESC"
        );

        for (Map<String, Object> rec : records) {
            String datum = rec.get("datum").toString() + "(" + rec.get("tid") + ")";
            String egyseg = rec.get("egyseg").toString();
            String mennyiseg = rec.get("mennyiseg").toString();
            String tipusSz = rec.get("tipus").toString();
            String beszallito = rec.get("beszallito").toString();
            String munkaId = rec.get("munka").toString();
            double elotteLeltar = Funkciok.SzovegDoublera(rec.get("elotteLeltar").toString());

            String tipus = "Behozatal";
            String munka = beszallito;

            
    
            double JelenlegRaktar = elotteLeltar + Funkciok.SzovegDoublera(mennyiseg);

            logger.info("Típus: " + tipusSz + "\r\n");

            if (tipusSz.equals("2")) {
                tipus = "Kivitel";
                munka = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='" + munkaId + "'");
                JelenlegRaktar = elotteLeltar - Funkciok.SzovegDoublera(mennyiseg);
            } else if (tipusSz.equals("3")) {
                tipus = "Visszahozatal";
                munka = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='" + munkaId + "'");
                JelenlegRaktar = elotteLeltar + Funkciok.SzovegDoublera(mennyiseg);
            } else if (tipusSz.equals("4")) {
                tipus = "Eladás";
                munka = FoAblak.mysql.Leker("vevok", "nev", "WHERE id='" + munkaId + "'");
                JelenlegRaktar = elotteLeltar - Funkciok.SzovegDoublera(mennyiseg);
            }
            ImageIcon icon1 = new ImageIcon(Funkciok.class.getResource("/Kepek/szerk.png"));
            DefaultTableModel SzallitasokM = (DefaultTableModel) Szallitasok.getModel();
            SzallitasokM.addRow(new Object[]{
                datum, tipus, munka, egyseg, mennyiseg, JelenlegRaktar, icon1,
            });
        }

        
        //Szallitasok.setModel(MunkaNapok);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jSeparator1 = new javax.swing.JSeparator();
        jScrollPane1 = new javax.swing.JScrollPane();
        Szallitasok = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        Nev = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        raktaron = new javax.swing.JLabel();
        TablaValtas = new javax.swing.JButton();
        TablaText = new javax.swing.JLabel();
        Torol = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setName("AlkalmazottAdatlap"); // NOI18N

        Szallitasok.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Dátum", "Típus", "Munka/Beszállító", "Egység", "Mennyiség", "Raktár érték", "Sz"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, true, false, false, true, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Szallitasok.setRowHeight(26);
        Szallitasok.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                SzallitasokMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(Szallitasok);

        jLabel1.setText("Név:");

        Nev.setText("jLabel10");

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

        jLabel11.setText("Jelenleg raktáron:");

        raktaron.setText("jLabel16");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(81, 81, 81)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel11)
                    .addComponent(jLabel1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(Nev)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(raktaron)
                        .addGap(0, 581, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Nev)
                            .addComponent(jLabel1)))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel11)
                    .addComponent(raktaron))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        TablaValtas.setText("Termék szerkesztése");
        TablaValtas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TablaValtasActionPerformed(evt);
            }
        });

        TablaText.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        TablaText.setForeground(new java.awt.Color(0, 102, 153));
        TablaText.setText("Szállítások:");

        Torol.setText("Termék törlése");
        Torol.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TorolActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSeparator1)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(TablaText)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 821, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addGap(0, 0, Short.MAX_VALUE)
                                .addComponent(Torol)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(TablaValtas)))))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(TablaValtas)
                    .addComponent(Torol))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(TablaText)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 380, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void TablaValtasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TablaValtasActionPerformed
        TermekSzerk ts = new TermekSzerk(FoAblak, Nev.getText());
        ts.show();
    }//GEN-LAST:event_TablaValtasActionPerformed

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

    private void TorolActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TorolActionPerformed
        new TorlesBelso(FoAblak,Nev.getText(),2).setVisible(true);
    }//GEN-LAST:event_TorolActionPerformed

    private void SzallitasokMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_SzallitasokMouseClicked
        if(evt.getClickCount() == 2) {
            if(Szallitasok.getSelectedColumn() == 6) {
               int start = Szallitasok.getValueAt(Szallitasok.getSelectedRow(), 0).toString().indexOf('(');
                int end = Szallitasok.getValueAt(Szallitasok.getSelectedRow(), 0).toString().indexOf(')');
                int tid = Integer.parseInt(Szallitasok.getValueAt(Szallitasok.getSelectedRow(), 0).toString().substring(start + 1, end));
                //System.out.println("TID: " + tid);

               if(Szallitasok.getValueAt(Szallitasok.getSelectedRow(), 1).equals("Behozatal")) {
                   RaktarUjAnyag ablak = new RaktarUjAnyag(FoAblak,true);
                    ablak.RaktarTortenet(tid);
                    ablak.show();
               }
               else if(Szallitasok.getValueAt(Szallitasok.getSelectedRow(), 1).equals("Kivitel")) {
                   RaktarUjAnyagKi ablak = new RaktarUjAnyagKi(FoAblak, true);
                    ablak.RaktarTortenet(tid);
                    ablak.show();
               }
               else if(Szallitasok.getValueAt(Szallitasok.getSelectedRow(), 1).equals("Visszahozatal")) {
                   RaktarUjAnyagVissza ablak = new RaktarUjAnyagVissza(FoAblak, true);
                    ablak.RaktarTortenet(tid);
                    ablak.show();
               }
            }
        }
    }//GEN-LAST:event_SzallitasokMouseClicked

    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try {
            setSelected(true);
        } catch (PropertyVetoException ex) {
            Logger.getLogger(TermekLista.class.getName()).log(Level.SEVERE, null, ex);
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
    private javax.swing.JLabel KivalasBtn;
    public javax.swing.JLabel Nev;
    public javax.swing.JTable Szallitasok;
    private javax.swing.JLabel TablaText;
    private javax.swing.JButton TablaValtas;
    public javax.swing.JButton Torol;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JLabel raktaron;
    // End of variables declaration//GEN-END:variables
}
