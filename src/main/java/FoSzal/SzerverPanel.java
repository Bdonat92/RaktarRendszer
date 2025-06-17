package FoSzal;

import TermekKezeles.TermekLista;
import RakarKezeles.RaktarUjAnyagVissza;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class SzerverPanel extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(SzerverPanel.class.getName());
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
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;

    public SzerverPanel(KezeloFelulet ablak) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Percent.png")));
        FoAblak = ablak;
        setLocation(300,300);
        Beill();
        Kivalas();
        hide();
        AblakFrissit(1);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        BezarBtn = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        Adatlapok = new javax.swing.JTable();
        jLabel1 = new javax.swing.JLabel();

        setTitle("Szerver üzenetek");
        setName("SzerverPanel"); // NOI18N

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        Adatlapok.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Név", "Dátum", "Munka", "Tid"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, true
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Adatlapok.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                AdatlapokMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(Adatlapok);
        Adatlapok.removeColumn(Adatlapok.getColumnModel().getColumn(3));

        jLabel1.setText("Új visszaíró adatlap vár ellenőrzésre");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(BezarBtn))
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 492, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(BezarBtn)
                    .addComponent(jLabel1))
                .addGap(7, 7, 7)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 127, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            DefaultTableModel model = (DefaultTableModel) Adatlapok.getModel();
                for (int i = model.getRowCount() - 1; i >= 0; i--) {
                    model.removeRow(i);
                }
            if(!this.isVisible() && FoAblak.mysql.LekerSzam("raktar_tortenet", "WHERE tipus='4'") > 0) {
                show();
            }
                List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
                    "raktar_tortenet",
                    Arrays.asList("Tid", "feltolto", "datum", "munka"),
                    "WHERE tipus='4' ORDER BY Tid DESC"
                );

                String UTid = "0";
                for (Map<String, Object> rec : records) {
                    String Tid = rec.get("Tid").toString();
                    if (!Tid.equals(UTid)) {
                        String feltolto = rec.get("feltolto").toString();
                        String datum = rec.get("datum").toString();
                        String munkaid = rec.get("munka").toString();
                        String munka = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='" + munkaid + "'");
                        model.addRow(new Object[]{feltolto, datum, munka, Tid});
                    }
                    UTid = Tid;
                }

        }
    }
    
    private void BezarBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_BezarBtnMouseClicked
        hide();
    }//GEN-LAST:event_BezarBtnMouseClicked

    private void AdatlapokMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_AdatlapokMouseClicked
        if (evt.getClickCount() == 2) 
        {
            String id = Adatlapok.getModel().getValueAt(Adatlapok.getSelectedRow(),3).toString();
            RaktarUjAnyagVissza Raktar = new RaktarUjAnyagVissza(FoAblak,false);
            Raktar.show();
            //Raktar.VisszaIro(id);
            if(Adatlapok.getRowCount() == 1) {
                hide();
            }
        }
    }//GEN-LAST:event_AdatlapokMouseClicked
    
    public void Kivalas() {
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
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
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
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTable Adatlapok;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
}
