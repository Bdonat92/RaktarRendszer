package RakarKezeles;

import FoSzal.KezeloFelulet;
import RakarKezeles.AnyagKiPDF;
import RakarKezeles.AnyagBePDF;
import RakarKezeles.AnyagVisszaPDF;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class RaktarAdatlapok extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RaktarAdatlapok.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }

    private static final ImageIcon icon1 = new ImageIcon(RaktarAdatlapok.class.getResource("/Kepek/Menu/arrow_undo.png"));
    KezeloFelulet FoAblak;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    javax.swing.table.DefaultTableModel model1 = new javax.swing.table.DefaultTableModel(
    new Object [][] {

    },
    new String [] {
        "Sorszám", "Dátum", "Beszállító", "Tételek száma", "Feltöltő", "Szerkesztés"
    }
) {
    Class[] types = new Class [] {
        java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
    };
    public Class getColumnClass(int columnIndex) {
        return types [columnIndex];
    }
    boolean[] canEdit = new boolean [] {
        false, false, false, false, false, false
    };

    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return canEdit [columnIndex];
    }
};
        javax.swing.table.DefaultTableModel model2 = new javax.swing.table.DefaultTableModel(
    new Object [][] {

    },
    new String [] {
        "Sorszám", "Dátum", "Cél", "Tételek száma", "Feltöltő", "Szerkesztés"
    }
) {
    Class[] types = new Class [] {
        java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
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
};
        javax.swing.table.DefaultTableModel model3 = new javax.swing.table.DefaultTableModel(
    new Object [][] {

    },
    new String [] {
        "Sorszám", "Dátum", "Munka", "Tételek száma", "Feltöltő", "Szerkesztés"
    }
) {
    Class[] types = new Class [] {
        java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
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
};
        boolean Arazott;
    
    public RaktarAdatlapok(KezeloFelulet foAblak, boolean arazott) {
        initComponents();
        Arazott = arazott;
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png")));
        FoAblak = foAblak;
        setLocation(200,200);
        AdatlapokBetolt();
        Beill();
        if(arazott) {
            this.setTitle("Raktár adatlapok - árazott");
        }
    }
    
    public void AblakFrissit() {
        DefaultTableModel dm = (DefaultTableModel) Adatlapok.getModel();
            for (int i = dm.getRowCount() - 1; i >= 0; i--) {
                dm.removeRow(i);
            }
        AdatlapokBetolt();
    }
    
    public void AdatlapokBetolt() {
        //DefaultTableModel model = null;
        List<Map<String, Object>> records = null;

        if (tipus.getSelectedIndex() == 0) {
            Adatlapok.setModel(model1);
            //model = model1;

            // Lekérdezzük az adatokat egyszer (csoportosítva Tid szerint)
            records = FoAblak.mysql.lekerAdatok(
                    "raktar_tortenet",
                    Arrays.asList("datum", "Tid", "beszallito", "feltolto"),
                    "WHERE tipus='1' GROUP BY Tid ORDER BY datum DESC"
            );

            // Egyetlen lekérdezéssel összegyűjtjük a tételek számát is a megfelelő Tid-okhoz
            List<Map<String, Object>> countsList = FoAblak.mysql.lekerAdatok(
                    "raktar_tortenet",
                    Arrays.asList("Tid", "COUNT(*) AS tetelszam"),
                    "WHERE tipus='1' GROUP BY Tid"
            );
            Map<String, String> countsMap = new HashMap<>();
            for (Map<String, Object> cnt : countsList) {
                countsMap.put(cnt.get("Tid").toString(), cnt.get("tetelszam").toString());
            }

            // Minden rekordot hozzáadunk a táblához, most már a countsMap-ből olvasva a tételek számát
            for (Map<String, Object> rec : records) {
                String datum = rec.get("datum").toString();
                String Tid = rec.get("Tid").toString();
                String beszallito = rec.get("beszallito").toString();
                String feltolto = rec.get("feltolto").toString();
                String tetelszam = countsMap.containsKey(Tid) ? countsMap.get(Tid) : "0";
                model1.addRow(new Object[]{
                    Tid,
                    datum,
                    beszallito,
                    tetelszam,
                    feltolto,
                    icon1
                });
            }
        }  else if (tipus.getSelectedIndex() == 1) {
        Adatlapok.setModel(model2);
        //model = model2;
        // Egyetlen lekérdezés, amellyel összekötjük a raktar_tortenet és munkak táblákat, valamint kiszámoljuk a tételek számát
        records = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet RT LEFT JOIN munkak M ON RT.munka = M.id",
                Arrays.asList("RT.Tid as Tid", 
                              "RT.datum as datum", 
                              "RT.feltolto as feltolto", 
                              "M.munkanev as munkanev", 
                              "M.munkacime as munkacime", 
                              "COUNT(RT.Tid) AS tetelszam"),
                "WHERE RT.tipus='2' GROUP BY RT.Tid, RT.datum, RT.feltolto, M.munkanev, M.munkacime ORDER BY RT.datum DESC"
        );
        for (Map<String, Object> rec : records) {
            String datum = rec.get("datum").toString();
            String Tid = rec.get("Tid").toString();
            String feltolto = rec.get("feltolto").toString();
            String munkanev = rec.get("munkanev") != null ? rec.get("munkanev").toString() : "";
            String munkacime = rec.get("munkacime") != null ? rec.get("munkacime").toString() : "";
            String tetelszam = rec.get("tetelszam").toString();
            String munka = munkanev + " /" + munkacime + "/";
            model2.addRow(new Object[]{
                Tid,
                datum,
                munka,
                tetelszam,
                feltolto,
                    icon1
            });
        }
    }  else if(tipus.getSelectedIndex() == 2) {
        Adatlapok.setModel(model3);
       // model = model3;
        // Egyetlen lekérdezés, amely összekapcsolja a raktar_tortenet (RT) és a munkak (M) táblákat,
        // és kiszámolja a tételek számát alias "tetelszam" néven
        records = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet RT LEFT JOIN munkak M ON RT.munka = M.id",
                Arrays.asList("RT.Tid as Tid", 
                              "RT.datum as datum", 
                              "RT.feltolto as feltolto", 
                              "M.munkanev as munkanev", 
                              "M.munkacime as munkacime", 
                              "COUNT(RT.Tid) AS tetelszam"),
                "WHERE RT.tipus='3' GROUP BY RT.Tid, RT.datum, RT.feltolto, M.munkanev, M.munkacime ORDER BY RT.datum DESC"
        );
        for (Map<String, Object> rec : records) {
            String datum = rec.get("datum").toString();
            String Tid = rec.get("Tid").toString();
            String feltolto = rec.get("feltolto").toString();
            String munkanev = rec.get("munkanev") != null ? rec.get("munkanev").toString() : "";
            String munkacime = rec.get("munkacime") != null ? rec.get("munkacime").toString() : "";
            String tetelszam = rec.get("tetelszam").toString();
            String munka = munkanev + " /" + munkacime + "/";
            model3.addRow(new Object[]{
                Tid,
                datum,
                munka,
                tetelszam,
                feltolto,
                    icon1
            });
        }

    }
    else {
        Adatlapok.setModel(model2);
        //model = model2;
        // Egyetlen lekérdezés, amellyel összekötjük a raktar_tortenet és munkak táblákat, valamint kiszámoljuk a tételek számát
        records = FoAblak.mysql.lekerAdatok(
                "raktar_tortenet RT LEFT JOIN vevok M ON RT.munka = M.id",
                Arrays.asList("RT.Tid as Tid", 
                              "RT.datum as datum", 
                              "RT.feltolto as feltolto", 
                              "M.nev as munkanev", 
                              "COUNT(RT.Tid) AS tetelszam"),
                "WHERE RT.tipus='4' GROUP BY RT.Tid, RT.datum, RT.feltolto, M.nev ORDER BY RT.datum DESC"
        );
        for (Map<String, Object> rec : records) {
            String datum = rec.get("datum").toString();
            String Tid = rec.get("Tid").toString();
            String feltolto = rec.get("feltolto").toString();
            String munkanev = rec.get("munkanev") != null ? rec.get("munkanev").toString() : "";
            String tetelszam = rec.get("tetelszam").toString();
            String munka = munkanev;
            model2.addRow(new Object[]{
                Tid,
                datum,
                munka,
                tetelszam,
                feltolto,
                    icon1
            });
        }
    }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        Adatlapok = new javax.swing.JTable();
        jLabel1 = new javax.swing.JLabel();
        tipus = new javax.swing.JComboBox();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        Text3 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Raktár adatlapok");
        setName("RaktarAdatlapok"); // NOI18N
        setPreferredSize(new java.awt.Dimension(665, 252));

        Adatlapok.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Ssz.", "Dátum", "Beszállító", "Tételek száma", "Feltöltő", "Szerkesztés"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, Icon.class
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
        Adatlapok.setRowHeight(26);
        Adatlapok.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                AdatlapokMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(Adatlapok);

        jLabel1.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        jLabel1.setText("Típus:");

        tipus.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Behozatal", "Kivitel", "Visszahozatal", "Eladás" }));
        tipus.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                tipusActionPerformed(evt);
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
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/find.png"))); // NOI18N
        Text2.setText("Adatlap keresés");

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/shape_group.png"))); // NOI18N
        Text3.setText("Adatlapok");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addComponent(jLabel1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(tipus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator2, javax.swing.GroupLayout.DEFAULT_SIZE, 558, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane1)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(Text2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jSeparator1, javax.swing.GroupLayout.DEFAULT_SIZE, 522, Short.MAX_VALUE)
                                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                        .addGap(0, 0, Short.MAX_VALUE)
                                        .addComponent(BezarBtn)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(KivalasBtn)))))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(BezarBtn)
                            .addComponent(KivalasBtn))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 5, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(Text2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(tipus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 5, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Text3))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 121, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void AdatlapokMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_AdatlapokMouseClicked
        if(evt.getClickCount() == 2) { 
            if(Adatlapok.getSelectedColumn() == 5) {
                if(tipus.getSelectedIndex() == 0) {
                    RaktarUjAnyag ablak = new RaktarUjAnyag(FoAblak,true);
                    ablak.RaktarTortenet(FoSzal.Funkciok.SzovegSzamma(Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString()));
                    ablak.show();
                }
                else if(tipus.getSelectedIndex() == 1) {
                    RaktarUjAnyagKi ablak = new RaktarUjAnyagKi(FoAblak, true);
                    ablak.RaktarTortenet(FoSzal.Funkciok.SzovegSzamma(Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString()));
                    ablak.show();
                }
                else if(tipus.getSelectedIndex() == 2) { 
                    RaktarUjAnyagVissza ablak = new RaktarUjAnyagVissza(FoAblak, true);
                    ablak.RaktarTortenet(FoSzal.Funkciok.SzovegSzamma(Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString()));
                    ablak.show();
                } 
            }
            else {
               if(tipus.getSelectedIndex() == 0) {
                    new AnyagBePDF(FoAblak,Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString(), Arazott);
                }
                else if(tipus.getSelectedIndex() == 1) {
                    new AnyagKiPDF(FoAblak,Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString(), Arazott);
                }
                else if(tipus.getSelectedIndex() == 3) {
                    new AnyagEladasPDF(FoAblak,Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString(), Arazott);
                }
                else if(tipus.getSelectedIndex() == 2) {
                    new AnyagVisszaPDF(FoAblak,Adatlapok.getValueAt(Adatlapok.getSelectedRow(), 0).toString(), Arazott);
                } 
            }
        }
    }//GEN-LAST:event_AdatlapokMouseClicked

    private void tipusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tipusActionPerformed
        DefaultTableModel dm = (DefaultTableModel) Adatlapok.getModel();
            for (int i = dm.getRowCount() - 1; i >= 0; i--) {
                dm.removeRow(i);
            }
        AdatlapokBetolt();
    }//GEN-LAST:event_tipusActionPerformed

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
    private javax.swing.JTable Adatlapok;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JComboBox tipus;
    // End of variables declaration//GEN-END:variables
}
