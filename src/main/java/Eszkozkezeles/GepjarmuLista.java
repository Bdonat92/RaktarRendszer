package Eszkozkezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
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
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class GepjarmuLista extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(GepjarmuLista.class.getName());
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
    int lefut = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public GepjarmuLista(KezeloFelulet ablak) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Clipboard.png")));
        FoAblak = ablak;
        GepjarmuPark();
        Beill();
    }
    
    public void MindKiszedAlapbol() {
        if(GepjarmuTable.getSelectedColumn() == 0)
            {
                for(int c = 0; c < GepjarmuTable.getRowCount(); c++) {
                        if(GepjarmuTable.getSelectedRow() != c) {
                            GepjarmuTable.setValueAt(false, c, 0);
                        }
                    }
                    if(lefut == 1) {
                        if(FoAblak.mysql.Leker("gepjarmu","alapertelmezett","WHERE tipus='"+GepjarmuTable.getValueAt(GepjarmuTable.getSelectedRow(), 1).toString()+"'").equals("1")) {
                            FoAblak.mysql.AdatAtir("gepjarmu", "alapertelmezett", "0", "WHERE alapertelmezett='1'");
                        }
                        lefut = 0;
                    }
                    else {
                        lefut = 1;
                    }
                    FoAblak.mysql.AdatAtir("gepjarmu", "alapertelmezett", "0", "WHERE alapertelmezett='1'");
                    FoAblak.mysql.AdatAtir("gepjarmu", "alapertelmezett", "1", "WHERE tipus='"+GepjarmuTable.getValueAt(GepjarmuTable.getSelectedRow(), 1).toString()+"'");
            }
    }
    
    public void GepjarmuPark()
    {
        List<String> oszlopok = Arrays.asList("tipus", "rendszam", "atlagfogy", "muszaki", "olajcsere", "alapertelmezett");
        String feltetel = "ORDER BY id ASC";
        List<Map<String, Object>> gepjarmuData = FoAblak.mysql.lekerAdatok("gepjarmu", oszlopok, feltetel);

        DefaultTableModel model = (DefaultTableModel) GepjarmuTable.getModel();

        // Az ikonokat egyszer létrehozzuk, mert minden sorhoz ugyanazokat használjuk
        ImageIcon iconSzerk = new ImageIcon(getClass().getResource("/Kepek/szerk.png"));
        ImageIcon iconTorol = new ImageIcon(getClass().getResource("/Kepek/torol.png"));

        for (Map<String, Object> row : gepjarmuData) {
            String tipus = String.valueOf(row.get("tipus"));
            String rendszam = String.valueOf(row.get("rendszam"));
            String atlagfogy = String.valueOf(row.get("atlagfogy"));
            String muszaki = String.valueOf(row.get("muszaki"));
            String olajcsere = String.valueOf(row.get("olajcsere"));

            boolean alap = false;
            String alapStr = String.valueOf(row.get("alapertelmezett"));
            try {
                alap = Funkciok.SzovegSzamma(alapStr) == 1;
            } catch (NumberFormatException ex) {
                // Ha hiba történik az átalakításnál, alap marad false
            }

            model.addRow(new Object[]{alap, tipus, rendszam, atlagfogy, muszaki, olajcsere, iconSzerk, iconTorol});
        }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        GepjarmuTable = new javax.swing.JTable();
        jButton1 = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Gépjárművek listája");
        setToolTipText("");
        setName("GepjarmuLista"); // NOI18N

        GepjarmuTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Alap.", "Gépjármű Típusa", "Rendszám", "Átlagfogyasztás", "Műszaki lejárata", "Utolsó Olajcsere KM", " ", " "
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Boolean.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                true, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        GepjarmuTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                GepjarmuTableMouseClicked(evt);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                GepjarmuTableMouseReleased(evt);
            }
        });
        jScrollPane1.setViewportView(GepjarmuTable);

        jButton1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        jButton1.setText("Új gépjármű");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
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
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 945, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jButton1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jButton1)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(KivalasBtn)
                        .addComponent(BezarBtn)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 208, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void GepjarmuTableMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_GepjarmuTableMouseClicked
        if (evt.getClickCount() == 2) 
        {
            if(GepjarmuTable.getSelectedColumn() == 6)
            {
                String tipus = GepjarmuTable.getValueAt(GepjarmuTable.getSelectedRow(), 1).toString();
                GepjarmuSzerkeszt Gepjarmusz = new GepjarmuSzerkeszt(FoAblak, tipus);
                Gepjarmusz.show();
            }
            else if(GepjarmuTable.getSelectedColumn() == 7)
            {
                String tipus = GepjarmuTable.getValueAt(GepjarmuTable.getSelectedRow(), 1).toString();
                new TorlesBelso(FoAblak,tipus,4).setVisible(true);
            }
        }
        else {
            MindKiszedAlapbol();
        }
    }//GEN-LAST:event_GepjarmuTableMouseClicked

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        UjGepjarmu UjGepjarmu = new UjGepjarmu(FoAblak);
        UjGepjarmu.show();
    }//GEN-LAST:event_jButton1ActionPerformed

    private void GepjarmuTableMouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_GepjarmuTableMouseReleased
        MindKiszedAlapbol();
    }//GEN-LAST:event_GepjarmuTableMouseReleased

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
    private javax.swing.JTable GepjarmuTable;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton jButton1;
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
}
