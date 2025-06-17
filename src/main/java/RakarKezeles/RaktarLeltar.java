package RakarKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import TermekKezeles.TermekLista;
import MunkaKezeles.UjBeszallito;
import TermekKezeles.UjFoKategoria;
import TermekKezeles.UjTermek;
import java.awt.Component;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.beans.PropertyVetoException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.border.Border;
import javax.swing.event.CellEditorListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;

public class RaktarLeltar extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(TermekLista.class.getName());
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
    List TermekLista;
    String BeszIdFeltet;
    String KatIdFeltet = "0";
    String TermekIdFeltet = "t.id!='0'";
    int frissit = 0;
    Border EredetiBorder = null;
    int AblakTipus;
    BasicInternalFrameUI EredetiUI = null;
    
    
    public RaktarLeltar(KezeloFelulet foAblak, int Tipus) {
        FoAblak = foAblak;
        TermekLista = new ArrayList();  
        AblakTipus = Tipus;
        initComponents();
        //add(Panel);
        
        repaint();
        revalidate();
        Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/clipboard_text.png")));
        this.setLocation(100, 30);
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        
        KatFa.addTreeSelectionListener(new TreeSelectionListener() {

            public void valueChanged(TreeSelectionEvent e) {
                if(frissit == 1) {
                    frissit = 0;
                }
                else if(KatFa.getSelectionPaths() != null) {
                    TreePath selectedPath = e.getPath();
                    DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) selectedPath.getLastPathComponent();

                    // 🔥 2. Csak a kiválasztott csomópontot nyissuk ki
                    if (!selectedNode.isLeaf()) {
                        KatFa.expandPath(selectedPath);
                    }
                    Funkciok.Category kategoria = (Funkciok.Category) selectedNode.getUserObject();
                    String KatId = kategoria.getId() + "";
                    KatIdFeltet = KatId;
                    TablazatFrissit(1);
                }
            }
        });
        if(Tipus == 1) {
            //Árazott listát kérünk le
            Funkciok.TermekListaLeker(FoAblak,Termekek,KatIdFeltet, 2, nettoErtek);
        }
        else {
            //Árnélküli listát kérünk le
            Funkciok.TermekListaLeker(FoAblak,Termekek,KatIdFeltet, 3, null);
            nettoErtek.setVisible(false);
            Arazas.setVisible(false);
        }
        //EgysegHozzaRendel();
        //Beszallitok();
        Beill();
        KategoriakBetolt();
        
        // Feltételezzük, hogy a jTable1 első (0. indexű) oszlopa tartalmazza a termék nevét.
        DefaultCellEditor cellEditor = (DefaultCellEditor) Termekek.getDefaultEditor(String.class);
        // Egy tömb, amiben tároljuk a szerkesztés megkezdésekor a régi értéket.
        final String[] oldNameHolder = new String[1];

        // Rögzítjük a régi értéket, amikor a szerkesztés megkezdődik.
        Component editorComponent = cellEditor.getComponent();
        editorComponent.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                int row = Termekek.getSelectedRow();
                int col = Termekek.getSelectedColumn();
                // Csak az első sor "nev" cellájára reagálunk (feltételezzük, hogy ez a 0. oszlop)
                if (row == 0 && col == 0) {
                    oldNameHolder[0] = Termekek.getModel().getValueAt(row, col).toString();
                }
            }
        });

// A cella szerkesztő eseménykezelője, amikor befejeződik a szerkesztés.
cellEditor.addCellEditorListener(new CellEditorListener() {
    @Override
    public void editingStopped(ChangeEvent e) {
        int row = Termekek.getSelectedRow();
        int col = Termekek.getSelectedColumn();
        if (row == 0 && col == 0) {
            String newName = Termekek.getValueAt(row, col).toString();
            String oldName = oldNameHolder[0];
            // Ha a név valóban változott
            if (!newName.equals(oldName)) {
                // Ellenőrizzük, hogy már létezik-e ilyen nevű termék az adatbázisban.
                Object existingProduct = FoAblak.mysql.Leker("termekek", "nev", "WHERE nev='" + newName + "'");
                if (existingProduct != null) {
                    // Ha létezik, figyelmeztetjük a felhasználót és visszaállítjuk a régi értéket.
                    FoAblak.Informacio("Már létezik ilyen nevű termék!");
                    Termekek.setValueAt(oldName, row, col);
                } else {
                    // Ha nem létezik, az adatbázisban a régi név alapján frissítjük a rekordot.
                    FoAblak.mysql.AdatAtir("termekek", "nev", newName, "WHERE nev='" + oldName + "'");
                }
            }
        }
    }
    
    @Override
    public void editingCanceled(ChangeEvent e) {
        // Szerkesztés megszakítása esetén opcionálisan visszaállíthatjuk a régi értéket
    }
});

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
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            /*frissit = 1;
            String regi = beszalitto.getSelectedItem().toString();
            beszalitto.removeAllItems();
            beszalitto.addItem("Mindegyik");
            Beszallitok();
            beszalitto.setSelectedItem(regi);*/
            Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa,false);
        }
        else if(Tipus == 2) {
            frissit = 1;
            
            TablazatFrissit(0);
        }
        
    }
    
    public void TablazatFrissit(int tipus) {
        if(AblakTipus == 1) {
            Funkciok.TermekListaLeker(FoAblak,Termekek,KatIdFeltet, 2, nettoErtek);
        }
        else {
            Funkciok.TermekListaLeker(FoAblak,Termekek,KatIdFeltet, 3, null);
        }
    }
    

    


    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        UjKatBtn = new javax.swing.JButton();
        UjTermekBtn = new javax.swing.JButton();
        UjSzallBtn = new javax.swing.JButton();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        jSplitPane1 = new javax.swing.JSplitPane();
        jPanel2 = new javax.swing.JPanel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree();
        jPanel3 = new javax.swing.JPanel();
        jSeparator2 = new javax.swing.JSeparator();
        jScrollPane1 = new javax.swing.JScrollPane();
        Termekek = new javax.swing.JTable();
        Text3 = new javax.swing.JLabel();
        Arazas = new javax.swing.JLabel();
        nettoErtek = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        Kategoriak = new javax.swing.JComboBox<>();
        jButton2 = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Raktár - Leltár");
        setMinimumSize(new java.awt.Dimension(600, 368));
        setName("Leltar"); // NOI18N

        UjKatBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjKatBtn.setText("Új kategória");
        UjKatBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjKatBtnActionPerformed(evt);
            }
        });

        UjTermekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjTermekBtn.setText("Új termék");
        UjTermekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjTermekBtnActionPerformed(evt);
            }
        });

        UjSzallBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjSzallBtn.setText("Új beszállító");
        UjSzallBtn.setActionCommand("+ Új beszállító");
        UjSzallBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjSzallBtnActionPerformed(evt);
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

        BezarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        BezarBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/bezaro.png"))); // NOI18N
        BezarBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                BezarBtnMouseClicked(evt);
            }
        });

        jSplitPane1.setDividerLocation(280);
        jSplitPane1.setMinimumSize(new java.awt.Dimension(200, 205));

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/find.png"))); // NOI18N
        Text2.setText("Termék keresés");

        jScrollPane2.setBorder(null);
        jScrollPane2.setViewportView(KatFa);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addComponent(jScrollPane2))
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 509, Short.MAX_VALUE))
        );

        jSplitPane1.setTopComponent(jPanel2);

        jScrollPane1.setBorder(null);

        Termekek.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4", "Title 5", "Title 6", "Title 7", "Title 8"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class,java.lang.Object.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Termekek.setRowHeight(30);
        jScrollPane1.setViewportView(Termekek);

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        Text3.setText("Termékek");

        Arazas.setText("Teljes nettó érték:");

        nettoErtek.setText("130000000 Ft");

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(Text3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Arazas)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(nettoErtek, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jScrollPane1))
                .addContainerGap())
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(Text3)
                        .addComponent(Arazas)
                        .addComponent(nettoErtek)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 502, Short.MAX_VALUE)
                .addContainerGap())
        );

        jSplitPane1.setRightComponent(jPanel3);

        jLabel1.setText("Áthelyezés ide:");

        jButton1.setText("Termék(ek) törlése");

        Kategoriak.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jButton2.setText("Áthelyez");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(UjTermekBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjKatBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjSzallBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(Kategoriak, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButton2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jButton1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addComponent(jSplitPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 834, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(UjTermekBtn)
                        .addComponent(UjKatBtn)
                        .addComponent(UjSzallBtn)
                        .addComponent(jLabel1)
                        .addComponent(jButton1)
                        .addComponent(Kategoriak, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jButton2))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSplitPane1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjKatBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjKatBtnActionPerformed
        UjFoKategoria UjFoKategoria = new UjFoKategoria(FoAblak);
        UjFoKategoria.show();
    }//GEN-LAST:event_UjKatBtnActionPerformed

    private void UjTermekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjTermekBtnActionPerformed
        UjTermek UjTermek = new UjTermek(FoAblak);
        UjTermek.show();
    }//GEN-LAST:event_UjTermekBtnActionPerformed

    private void UjSzallBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjSzallBtnActionPerformed
        UjBeszallito UjBeszallito = new UjBeszallito(FoAblak);
        UjBeszallito.show();
    }//GEN-LAST:event_UjSzallBtnActionPerformed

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

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
       String kat_id = FoAblak.mysql.Leker("kategoriak", "id", "WHERE nev='" + Kategoriak.getSelectedItem().toString().split(" \\(")[0] + "'");


                        // Lekérjük a jTable1-ben kijelölt sorok indexeit
                        int[] selectedRows = Termekek.getSelectedRows();

                        // Végigiterálunk a kijelölt sorokon
                        for (int row : selectedRows) {
                            // Az adott sor 0. oszlopából lekérjük a nev értéket, ami azonosítóként szolgálhat
                            Object cellValue = Termekek.getValueAt(row, 0);

                            // Feltételezzük, hogy a cellValue String típusú (ha nem, akkor konvertálni kell)
                            String condition = "WHERE nev='" + cellValue.toString() + "'";

                            // Frissítjük a termekek tábla "kategoria" oszlopát az új kategória id-jával
                            FoAblak.mysql.AdatAtir("termekek", "kategoria", kat_id, condition);
                        }
                        TablazatFrissit(0);
    }//GEN-LAST:event_jButton2ActionPerformed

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
    private javax.swing.JLabel Arazas;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JTree KatFa;
    private javax.swing.JComboBox<String> Kategoriak;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JTable Termekek;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    public javax.swing.JButton UjKatBtn;
    public javax.swing.JButton UjSzallBtn;
    public javax.swing.JButton UjTermekBtn;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JLabel nettoErtek;
    // End of variables declaration//GEN-END:variables
}