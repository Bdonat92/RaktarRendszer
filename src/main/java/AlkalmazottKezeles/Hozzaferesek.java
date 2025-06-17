package AlkalmazottKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.ResultSet;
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

public class Hozzaferesek extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(Hozzaferesek.class.getName());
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

    public Hozzaferesek(KezeloFelulet ablak) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Boss.png")));
        FoAblak = ablak;
        ListaLetolt();
        Alkalmazottak();
        Beill();
        AlkTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        AlkTable.getColumnModel().getColumn(1).setPreferredWidth(130);
        AlkTable.getColumnModel().getColumn(2).setPreferredWidth(190);
        AlkTable.getColumnModel().getColumn(3).setPreferredWidth(60);
        AlkTable.getColumnModel().getColumn(4).setPreferredWidth(10);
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
    
    public void Alkalmazottak()
    {
        List<String> oszlopok = Arrays.asList("Nev");
        String feltetel = "WHERE aktiv='1' and felho='1'";
        List<Map<String, Object>> alkalmazottak = FoAblak.mysql.lekerAdatok("alkalmazottak", oszlopok, feltetel);

        AlkLista.addItem("Mindenki");
        for (Map<String, Object> row : alkalmazottak) {
            AlkLista.addItem(String.valueOf(row.get("Nev")));
        }
 
    }

    public void ListaLetolt()
    {
        // Először állítsuk össze a feltételt
        String feltetel = "";
        if (AlkLista.getSelectedIndex() > 0) {
            // Lekérjük azt az email címet, amelyhez tartozik az adott név (aktiv='1')
            String felhoEmail = FoAblak.mysql.Leker("alkalmazottak", "felho_email", "WHERE nev='" + AlkLista.getSelectedItem() + "' and aktiv='1'");
            feltetel = "WHERE email='" + felhoEmail + "'";
        }

        // A hozzaferesek táblából szükséges oszlopok
        List<String> hozzaferesekCols = Arrays.asList("email", "fajlnev", "munka", "datum", "id");

        // Lekérjük a hozzaferesek adatait a connection pool segítségével
        List<Map<String, Object>> hozzaferesekData = FoAblak.mysql.lekerAdatok("hozzaferesek", hozzaferesekCols, feltetel);

        // A táblázat modell lekérése
        DefaultTableModel model = (DefaultTableModel) AlkTable.getModel();

        for (Map<String, Object> row : hozzaferesekData) {
            // Kinyerjük az oszlopok értékeit
            String email = String.valueOf(row.get("email"));
            String fajlNev = String.valueOf(row.get("fajlnev"));
            String munkaId = String.valueOf(row.get("munka"));
            String datum = String.valueOf(row.get("datum"));
            String id = String.valueOf(row.get("id"));

            // Lekérjük az alkalmazott nevét a "alkalmazottak" táblából, ahol felho_email = email
            String nev = FoAblak.mysql.Leker("alkalmazottak", "nev", "WHERE felho_email='" + email + "'");

            // Lekérjük a munkákból azt a general értéket, mely alapján megtudjuk, melyik general_kivitelezőhöz tartozik
            String generalId = FoAblak.mysql.Leker("munkak", "general", "WHERE id='" + munkaId + "'");
            // Ebből a general_kivitelezok táblából kinyerjük a nev értéket
            String generalNev = FoAblak.mysql.Leker("general_kivitelezok", "nev", "WHERE id='" + generalId + "'");

            // Továbbá lekérjük a munkákból a munkanevet és munkacímet
            String munkanev = FoAblak.mysql.Leker("munkak", "munkanev", "WHERE id='" + munkaId + "'");
            String munkacime = FoAblak.mysql.Leker("munkak", "munkacime", "WHERE id='" + munkaId + "'");

            // Összeállítjuk a munkanevet: general név - munkanev - munkacím
            String munkaNevFull = generalNev + " - " + munkanev + " - " + munkacime;

            // Létrehozzuk az ikont
            ImageIcon icon = new ImageIcon(getClass().getResource("/Kepek/kuka.png"));

            // Hozzáadjuk a sort a táblázat modellhez
            model.addRow(new Object[]{nev, fajlNev, munkaNevFull, datum, icon, id});
        }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        AlkTable = new javax.swing.JTable();
        Text = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Text1 = new javax.swing.JLabel();
        AlkLista = new javax.swing.JComboBox();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Hozzáférések");
        setToolTipText("");
        setName("Hozzaferesek"); // NOI18N

        AlkTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Név", "Fájlnév", "Munka", "Megosztva", "", ""
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class, java.lang.Object.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        AlkTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                AlkTableMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(AlkTable);
        AlkTable.removeColumn(AlkTable.getColumnModel().getColumn(5));

        Text.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        Text.setForeground(new java.awt.Color(0, 102, 153));
        Text.setText("Alkalmazott:");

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

        Text1.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        Text1.setForeground(new java.awt.Color(0, 102, 153));
        Text1.setText("Hozzáférések:");

        AlkLista.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        AlkLista.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                AlkListaActionPerformed(evt);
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
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(AlkLista, javax.swing.GroupLayout.PREFERRED_SIZE, 298, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text1)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(Text)
                        .addComponent(AlkLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(18, 18, 18)
                .addComponent(Text1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 256, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void AlkTableMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_AlkTableMouseClicked
        if (evt.getClickCount() == 2) 
        {
            if(AlkTable.getSelectedColumn() == 4)
            {
                String id = AlkTable.getModel().getValueAt(AlkTable.getSelectedRow(),5).toString();
                //FoAblak.Drive.HozzaferesTorles(FoAblak.mysql.Leker("hozzaferesek", "fajlid", "WHERE id='"+id+"'"), FoAblak.mysql.Leker("hozzaferesek", "email", "WHERE id='"+id+"'"));
                FoAblak.mysql.AdatTorol("hozzaferesek", "WHERE id='"+id+"'");
                FoAblak.AblakFrissit("Hozzaferesek",1);
                FoAblak.InfoPanel("Siker - Hozzáférés korlátozva!");
            }
        }
    }//GEN-LAST:event_AlkTableMouseClicked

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

    private void AlkListaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_AlkListaActionPerformed
        AblakFrissit(1);
    }//GEN-LAST:event_AlkListaActionPerformed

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
    public javax.swing.JComboBox AlkLista;
    private javax.swing.JTable AlkTable;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel Text;
    private javax.swing.JLabel Text1;
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
}
