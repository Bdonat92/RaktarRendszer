package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.beans.PropertyVetoException;
import java.io.File;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class UjEszkoz extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjEszkoz.class.getName());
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
    int TablaValt = 0;
    String Feltetel = "";
    JTable tabla;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    List TermekLista = new ArrayList();;
    DefaultMutableTreeNode termekek;
    int frissit = 0;
    JComboBox<Ikon> comboBox;
    
    public UjEszkoz(KezeloFelulet ablak)  {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        this.setLocation(10, 30);
        FoAblak = ablak;
        KategoriaLista();
        
        Funkciok.TermekKategoriaListaLeker(FoAblak,KatFa1,false);
        IkonPanel.setLayout(new FlowLayout());
        IkonPanel.setPreferredSize(new Dimension(220, 50));
        IkonPanel.setMaximumSize(new Dimension(220, 50));
        IkonPanel.setMinimumSize(new Dimension(220, 50));
        IkonPanel.setVisible(false);

// Ikonok betöltése
List<Ikon> ikonLista = loadIconsFromFolder("g:\\valalatadatbazis2~subversion\\RaktarRendszer\\src\\Kepek\\Villamos_icon");

// Ha nincs ikon, adjunk hozzá egy üzenetet
if (ikonLista.isEmpty()) {
    ikonLista.add(new Ikon("Nincs ikon!", UIManager.getIcon("OptionPane.errorIcon")));
}

// JComboBox létrehozása
comboBox = new JComboBox<>(ikonLista.toArray(new Ikon[0]));
comboBox.setRenderer(new IconComboBoxRenderer());
comboBox.setPreferredSize(new Dimension(180, 30));

IkonPanel.add(comboBox);
IkonPanel.revalidate();
IkonPanel.repaint();

// Megjelenítés "Ikon" kiválasztásakor
eszkoz.addActionListener(evt -> {
    if (eszkoz.getSelectedItem().equals("Ikon")) {
        IkonPanel.setVisible(true);
        IkonPanel.revalidate();
        IkonPanel.repaint();
    } else {
        IkonPanel.setVisible(false);
    }
});


            

        KatFa1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if(evt.getClickCount() == 2) {
                    if(frissit == 1) {
                        frissit = 0;
                    }
                    else if(KatFa1.getSelectionPaths() != null) {
                        TreePath[] kivalasztott = KatFa1.getSelectionPaths();
                        String[] SzetBont = kivalasztott[0].toString().substring(1, kivalasztott[0].toString().length()-1).split(", ");
                        int szerepel = 0;
                        
                        if(SzetBont.length == 3) {
                            String termekNev = SzetBont[2];
                            for(int a = 0; a < KellTermekek.getRowCount(); a++) {
                                if(KellTermekek.getValueAt(a, 0).equals(termekNev)) {
                                    a = KellTermekek.getRowCount();
                                    FoAblak.Informacio("Ez a termék már szerepel a táblázatban!");
                                    szerepel = 1;
                                }
                            }
                            if (szerepel == 0) {
                                    DefaultTableModel model = (DefaultTableModel) KellTermekek.getModel();
                                    ImageIcon icon = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
                                    model.addRow(new Object[]{termekNev, FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='"+termekNev+"'"), "0", icon});
                            }
                        }
                    }
                }
            }
        });
        Beill();
    }
    private static List<Ikon> loadIconsFromFolder(String folderPath) {
        List<Ikon> ikonLista = new ArrayList<>();
        File folder = new File(folderPath);

        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".png") || name.toLowerCase().endsWith(".jpg"));

            if (files != null) {
                for (File file : files) {
                    ImageIcon icon = new ImageIcon(file.getAbsolutePath());

                    // Kép méretezése, hogy megfelelően jelenjen meg a JComboBox-ban
                    Image img = icon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
                    icon = new ImageIcon(img);

                    String name = file.getName().replaceFirst("[.][^.]+$", ""); // Fájlnévből levágjuk a kiterjesztést
                    ikonLista.add(new Ikon(name, icon));
                }
            }
        } else {
            System.err.println("Az ikonok mappa nem található!");
        }

        return ikonLista;
    }
   
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            kategoriaLista.removeAllItems();
            KategoriaLista();
        }
        else if(Tipus == 2) {
            Feltetel = "";
            if(KellTermekek.getRowCount() > 0) {
                Feltetel += " WHERE Nev != '"+KellTermekek.getValueAt(0, 0) +"'";
                for(int b = 1; b < KellTermekek.getRowCount(); b++) {
                    Feltetel += " AND Nev != '"+KellTermekek.getValueAt(b, 0) +"'";
                }
            }
        }
    }
    
    public void AblakFrissit(int Tipus, String Adat, String Adat1) {
        if(Tipus == 3) {
            for(int b = 0; b < KellTermekek.getRowCount(); b++) {
                if(KellTermekek.getValueAt(b, 0).equals(Adat)) {
                    TablaValt = 1;
                    KellTermekek.setValueAt(Adat1, b, 0);
                }
            }
        }
        else if(Tipus == 4) {
            DefaultTableModel dm = (DefaultTableModel) KellTermekek.getModel();
            for(int b = 0; b < KellTermekek.getRowCount(); b++) {
                if(KellTermekek.getValueAt(b, 0).equals(Adat)) {
                    TablaValt = 1;
                    dm.removeRow(b);
                }
            }
        }
    }
    

    private void KategoriaLista() {
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "eszkozkategoriak",
            Arrays.asList("nev"),
            ""
        );
        for (Map<String, Object> rec : records) {
            String kategoria = rec.get("nev").toString();
            kategoriaLista.addItem(kategoria);
        }

    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        eszkoz = new javax.swing.JComboBox();
        kategoriaLista = new javax.swing.JComboBox();
        nev = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        KellTermekek = new javax.swing.JTable();
        UjkategBtn = new javax.swing.JButton();
        MentesBtn = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        Text3 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa1 = new javax.swing.JTree();
        IkonPanel = new javax.swing.JPanel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új eszköz felvétele");
        setName("UjEszkoz"); // NOI18N
        setPreferredSize(new java.awt.Dimension(552, 510));

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Eszköz megnevezése:");

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Eszköz kategóriája:");

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Rajz eszköz");

        eszkoz.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        eszkoz.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Egyenes - Magassággal", "Egyenes", "Téglalap", "Ikon" }));
        eszkoz.setMinimumSize(new java.awt.Dimension(28, 20));
        eszkoz.setPreferredSize(new java.awt.Dimension(28, 20));
        eszkoz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                eszkozActionPerformed(evt);
            }
        });

        kategoriaLista.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        nev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        nev.setMinimumSize(new java.awt.Dimension(6, 22));
        nev.setPreferredSize(new java.awt.Dimension(6, 22));

        KellTermekek.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Termék név", "Egység", "Mennyiség", " "
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, true, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        KellTermekek.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KellTermekekMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(KellTermekek);

        UjkategBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjkategBtn.setText("Új kategória");
        UjkategBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjkategBtnActionPerformed(evt);
            }
        });

        MentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesBtn.setText("Mentés");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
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

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png"))); // NOI18N
        Text2.setText("Általános adatok");

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout.png"))); // NOI18N
        Text3.setText("Szükséges anyagok/szolgáltatások");

        jScrollPane2.setViewportView(KatFa1);

        javax.swing.GroupLayout IkonPanelLayout = new javax.swing.GroupLayout(IkonPanel);
        IkonPanel.setLayout(IkonPanelLayout);
        IkonPanelLayout.setHorizontalGroup(
            IkonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 323, Short.MAX_VALUE)
        );
        IkonPanelLayout.setVerticalGroup(
            IkonPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 31, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(35, 35, 35)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel2)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(nev, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(eszkoz, 0, 194, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 134, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(IkonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text3)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(MentesBtn)
                        .addGap(10, 10, 10))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(UjkategBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane1))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addComponent(UjkategBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(nev, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(kategoriaLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(IkonPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 23, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(eszkoz, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 221, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 58, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesBtn)
                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("UjEszkoz");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjkategBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjkategBtnActionPerformed
        UjEszkozKategoria UjEszkozKategoria = new UjEszkozKategoria(FoAblak);
        UjEszkozKategoria.show();
    }//GEN-LAST:event_UjkategBtnActionPerformed

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        if(nev.getText().equals("")) {
            FoAblak.InfoPanel("Sikertelen - Nem adtad meg a termék nevét!");
        }
        else if(nev.getText().length() > 255) {
            FoAblak.InfoPanel("Sikertelen - Túl hosszú az elnevezés, max 255 karakter!");
        }
        else if(FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='"+nev.getText()+"'") > 0) {
            FoAblak.InfoPanel("Sikertelen - Már létezik ilyen elnevezésű termék!");
        }
        else if(kategoriaLista.getSelectedItem() == null) {
            FoAblak.InfoPanel("Sikertelen - Nincs hozzárendelve kategória!");
        }
        else {
            String ikon_nev = "";
            if(eszkoz.getSelectedItem().equals("Ikon")) {
                ikon_nev = comboBox.getSelectedItem().toString();
            }
            long Eszkozid = FoAblak.mysql.UjEszkoz(nev.getText().replaceAll("ő", "ö"),kategoriaLista.getSelectedItem().toString(),eszkoz.getSelectedItem().toString(),ikon_nev);
            for(int a = 0; a < KellTermekek.getRowCount(); a++) {
                FoAblak.mysql.UjEszkozTermek(Eszkozid+"",FoAblak.mysql.Leker("termekek", "id", "WHERE nev='"+KellTermekek.getValueAt(a, 0)+"'"),KellTermekek.getValueAt(a, 2).toString());
            }
            
            
            FoAblak.InfoPanel("Siker - Termék sikeresen hozzáadva!");
            FoAblak.AblakFrissit("Rajz olvasó",2);
            FoAblak.AblakFrissit("Tervezo",2);
            FoAblak.AblakFrissit("EszkozLista",1);
            nev.setText("");
            
        }
    }//GEN-LAST:event_MentesBtnActionPerformed

    private void eszkozActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_eszkozActionPerformed
        if(eszkoz.getSelectedItem().equals("Ikon")) {
            IkonPanel.setVisible(true);
        }
        else {
            IkonPanel.setVisible(false);
        }
    }//GEN-LAST:event_eszkozActionPerformed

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

    private void KellTermekekMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KellTermekekMouseClicked
        if(evt.getClickCount() == 2 && KellTermekek.getSelectedColumn() == 4) {
            DefaultTableModel dm = (DefaultTableModel) KellTermekek.getModel();
            dm.removeRow(KellTermekek.getSelectedRow());
        }
    }//GEN-LAST:event_KellTermekekMouseClicked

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
    private javax.swing.JPanel IkonPanel;
    private javax.swing.JTree KatFa1;
    private javax.swing.JTable KellTermekek;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    private javax.swing.JButton UjkategBtn;
    private javax.swing.JComboBox eszkoz;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    public javax.swing.JComboBox kategoriaLista;
    private javax.swing.JTextField nev;
    // End of variables declaration//GEN-END:variables
}
