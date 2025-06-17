package Vevok;

import AlkalmazottKezeles.*;
import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import MunkaKezeles.UjNapiBejegyzes;
import RakarKezeles.RaktarUjAnyagEladas;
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

public class VevokLista extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(VevokLista.class.getName());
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

    public VevokLista(KezeloFelulet ablak) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Boss.png")));
        FoAblak = ablak;
        //FoAblak.ElolegLeker();
        ListaLetolt();
        Beill();
    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            DefaultTableModel model = (DefaultTableModel) AlkTable.getModel();
            for (int i = model.getRowCount() - 1; i >= 0; i--) {
                model.removeRow(i);
            }
            ListaLetolt();
        }
    }
    
    public void ListaLetolt()
    {
        // Dinamikusan beállítjuk a feltételt az "aktiv" flag alapján

        // Csak a szükséges oszlopokat kérjük le: "Nev" és "id"
        List<String> oszlopok = Arrays.asList("nev", "id");
        List<Map<String, Object>> alkalmazottak = FoAblak.mysql.lekerAdatok("vevok", oszlopok, "");

        // Az ikon egyszer készüljön el, mivel minden sorhoz ugyanazt használjuk
        ImageIcon icon = new ImageIcon(getClass().getResource("/Kepek/szerk.png"));

        // A táblázat modell lekérése
        DefaultTableModel model = (DefaultTableModel) AlkTable.getModel();

        // Feldolgozzuk az eredményeket
        for (Map<String, Object> row : alkalmazottak) {
            String nev = String.valueOf(row.get("nev"));
            String id = String.valueOf(row.get("id"));

            model.addRow(new Object[]{nev, icon});
        }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        AlkTable = new javax.swing.JTable();
        UjAlkBtn = new javax.swing.JButton();
        NapBtn = new javax.swing.JButton();
        Text = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Vevők");
        setToolTipText("");
        setName("VevokLista"); // NOI18N

        AlkTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Név", ""
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        AlkTable.setRowHeight(25);
        AlkTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                AlkTableMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(AlkTable);

        UjAlkBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjAlkBtn.setText("Új vevő");
        UjAlkBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjAlkBtnActionPerformed(evt);
            }
        });

        NapBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        NapBtn.setText("Új eladás");
        NapBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapBtnActionPerformed(evt);
            }
        });

        Text.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        Text.setForeground(new java.awt.Color(0, 102, 153));
        Text.setText("Vevők:");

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

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 945, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(NapBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjAlkBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(NapBtn)
                        .addComponent(UjAlkBtn))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Text)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 260, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void AlkTableMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_AlkTableMouseClicked
        if (evt.getClickCount() == 2 && AlkTable.getSelectedRow() > -1) 
        {
            if(AlkTable.getSelectedColumn() != 4)
            {
                String id = FoAblak.mysql.Leker("vevok", "id", "WHERE nev='"+AlkTable.getValueAt(AlkTable.getSelectedRow(), 0).toString()+"'");
                VevoAdatlap Vevoadatlap = new VevoAdatlap(FoAblak, id, AlkTable.getValueAt(AlkTable.getSelectedRow(), 0).toString());
                Vevoadatlap.show();
                Vevoadatlap.Beill();
                FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
            }
            else
            {
                String id = FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE Nev='"+AlkTable.getValueAt(AlkTable.getSelectedRow(), 0).toString()+"'");
                AlkalmazottSzerkeszt AlkalmazottSzerkeszt = new AlkalmazottSzerkeszt(FoAblak, id);
                AlkalmazottSzerkeszt.show();
            }
        }
    }//GEN-LAST:event_AlkTableMouseClicked

    private void UjAlkBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjAlkBtnActionPerformed
        UjVevo UjVevo = new UjVevo(FoAblak);
        UjVevo.show();
    }//GEN-LAST:event_UjAlkBtnActionPerformed

    private void NapBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapBtnActionPerformed
        RaktarUjAnyagEladas Eladas = new RaktarUjAnyagEladas(FoAblak, false);
        Eladas.show();
    }//GEN-LAST:event_NapBtnActionPerformed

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
    private javax.swing.JTable AlkTable;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton NapBtn;
    private javax.swing.JLabel Text;
    private javax.swing.JButton UjAlkBtn;
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
}
