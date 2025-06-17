package AlkalmazottKezeles;

import AlkalmazottKezeles.UjLetiltas;
import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import TermekKezeles.TermekLista;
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
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;

public class LetiltasokKezeles extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(LetiltasokKezeles.class.getName());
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
    DefaultTableModel model = null;
    int frissit = 0;
    
    
    public LetiltasokKezeles(KezeloFelulet foAblak) {
        FoAblak = foAblak;
        initComponents();
        model = (DefaultTableModel) Letiltasok.getModel();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png")));
        Beill();
        
        TablaBetolt();
        Letiltasok.getModel().addTableModelListener(new TableModelListener() {
            @Override
            public void tableChanged(TableModelEvent e) {
                //logger.info("Tábla változás\r\n");
                if(frissit == 0) {
                    int row = e.getFirstRow();
                    int column = e.getColumn();
                    TableModel model = (TableModel)e.getSource();
                    String columnName = model.getColumnName(column);
                    Object data = model.getValueAt(row, column);
                    if(column == 2) {
                        FoAblak.mysql.AdatAtir("letiltas", "osszeg", data.toString(), "WHERE id='"+Letiltasok.getValueAt(Letiltasok.getSelectedRow(), 4).toString().split("\\(")[1].split("\\)")[0]+"'");
                    }
                    else if(column == 3) {
                        FoAblak.mysql.AdatAtir("letiltas", "teljes_osszeg", data.toString(), "WHERE id='"+Letiltasok.getValueAt(Letiltasok.getSelectedRow(), 4).toString().split("\\(")[1].split("\\)")[0]+"'");
                    }
                }
                frissit = 0;
            }
            });
    }
    
    public void AblakFrissit() {
        for (int i = model.getRowCount() - 1; i >= 0; i--) {
            frissit = 1;
            model.removeRow(i);
            frissit = 1;
        }
        TablaBetolt();
    }

    public void TablaBetolt() {
         // Lekérjük a letiltás táblából a szükséges oszlopokat
        List<String> oszlopok = Arrays.asList("utolso_letiltas", "id", "osszeg", "teljes_osszeg", "alk_id", "intervallum", "datum_szerint", "datum");
        String feltetel = ""; // nincs további feltétel, minden rekordot lekérünk
        List<Map<String, Object>> letiltasData = FoAblak.mysql.lekerAdatok("letiltas", oszlopok, feltetel);

        // A frissítés jelző változót beállítjuk (feltételezzük, hogy ez globálisan van definiálva)
        frissit = 1;

        for (Map<String, Object> row : letiltasData) {
            // Összeállítjuk a dátum stringet, amely tartalmazza az utolso_letiltas értéket és az id-t
            String datum = String.valueOf(row.get("utolso_letiltas")) + " (" + String.valueOf(row.get("id")) + ") ";
            String osszeg = String.valueOf(row.get("osszeg"));
            String telj_osszeg = String.valueOf(row.get("teljes_osszeg"));
            String AlkId = String.valueOf(row.get("alk_id"));
            String intervallum = String.valueOf(row.get("intervallum"));
            int datumszerint = Funkciok.SzovegSzamma(String.valueOf(row.get("datum_szerint")));
            int Kdatum = Funkciok.SzovegSzamma(String.valueOf(row.get("datum")));

            // Ikon létrehozása
            ImageIcon icon2 = new ImageIcon(getClass().getResource("/Kepek/torol.png"));

            // Tipus meghatározása: ha a datum_szerint 0, akkor az intervallum naponta, egyébként "Minden hó ... napja után"
            String tipus;
            if (datumszerint == 0) {
                tipus = intervallum + " naponta";
            } else {
                tipus = "Minden hó " + Kdatum + ". napja után";
            }

            // Az alkalmazott nevét a Leker metódussal kérjük le a "alkalmazottak" táblából
            String nev = FoAblak.mysql.Leker("alkalmazottak", "Nev", "WHERE id='" + AlkId + "'");

            // Hozzáadjuk a sort a táblázat modellhez
            model.addRow(new Object[]{ nev, tipus, osszeg, telj_osszeg, datum, icon2 });
        }

    }
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jSeparator1 = new javax.swing.JSeparator();
        jScrollPane1 = new javax.swing.JScrollPane();
        Letiltasok = new javax.swing.JTable();
        UjLetiltasBtn = new javax.swing.JButton();
        TablaText = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Letiltások kezelése");
        setName("LetiltasokKezeles"); // NOI18N

        Letiltasok.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Alkalmazott neve", "Típus", "Letiltás összege", "Fent maradt összeg", "Utolsó letiltás", "T"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, true, true, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Letiltasok.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                LetiltasokMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(Letiltasok);

        UjLetiltasBtn.setText("Új letiltás bejegyzése");
        UjLetiltasBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjLetiltasBtnBtnActionPerformed(evt);
            }
        });

        TablaText.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        TablaText.setForeground(new java.awt.Color(0, 102, 153));
        TablaText.setText("Letiltások:");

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
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 821, Short.MAX_VALUE)
                .addContainerGap())
            .addComponent(jSeparator1)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(TablaText)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(UjLetiltasBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(UjLetiltasBtn)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(TablaText)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 367, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjLetiltasBtnBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjLetiltasBtnBtnActionPerformed
        UjLetiltas UjLetiltas = new UjLetiltas(FoAblak);
        UjLetiltas.show();
    }//GEN-LAST:event_UjLetiltasBtnBtnActionPerformed

    private void LetiltasokMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_LetiltasokMouseClicked
        if(evt.getClickCount() == 2) {
            if(Letiltasok.getSelectedColumn() == 5) {
                String tipus = Letiltasok.getValueAt(Letiltasok.getSelectedRow(), 1).toString();
                new TorlesBelso(FoAblak,Letiltasok.getValueAt(Letiltasok.getSelectedRow(), 0).toString()+"_"+Letiltasok.getValueAt(Letiltasok.getSelectedRow(), 4).toString().split("\\(")[1].split("\\)")[0],12).setVisible(true);
            }
        };
    }//GEN-LAST:event_LetiltasokMouseClicked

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
    public javax.swing.JTable Letiltasok;
    private javax.swing.JLabel TablaText;
    private javax.swing.JButton UjLetiltasBtn;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    // End of variables declaration//GEN-END:variables
}
