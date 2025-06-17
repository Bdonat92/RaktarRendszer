package AlkalmazottKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import FoSzal.Naptar;
import FoSzal.WriteXLSX;
import RakarKezeles.RaktarUjAnyagKi;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.SimpleTimeZone;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

public class KifizetesBejegyzes extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(KifizetesBejegyzes.class.getName());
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
    
    DefaultTableModel EmberekKif = new DefaultTableModel(new Object [][] {

    },
    new String [] {
        "Név", "Járó összeg", "Kifizetett összeg", "Ebből juttatás"
    })
 {
    Class[] types = new Class [] {
        java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class
    };

    public Class getColumnClass(int columnIndex) {
        return types [columnIndex];
    }
};
    public KifizetesBejegyzes(KezeloFelulet foAblak) {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png")));
        FoAblak = foAblak;
        //FoAblak.ElolegLeker();
        EmberekFiz.setModel(EmberekKif);
        EmberekKif.addRow(new Object[]{null,null,null,"0"});
        EmberekFiz.setRowHeight(25);
        UjEmberIcon1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        EmberekHozzaRendel();
        UjNapDatum1.setVisible(false);
        Beill();
    }
    
    public void EmberekHozzaRendel() {
        int vColIndex = 0;
        List<String> oszlopok = Arrays.asList("nev");
        String feltetel = "WHERE aktiv='1'";
        List<Map<String, Object>> alkalmazottakData = FoAblak.mysql.lekerAdatok("alkalmazottak", oszlopok, feltetel);

        // Az eredmény listájából tömböt készítünk
        String[] values = new String[alkalmazottakData.size()];
        for (int i = 0; i < alkalmazottakData.size(); i++) {
            values[i] = String.valueOf(alkalmazottakData.get(i).get("nev"));
        }

        
        TableColumn col2 = EmberekFiz.getColumnModel().getColumn(vColIndex);

        col2.setCellEditor(new MyComboBoxEditor(values, new JComboBox(values),1));
        col2.setCellRenderer(new MyComboBoxRenderer(values));
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jSeparator2 = new javax.swing.JSeparator();
        MentesNap1 = new javax.swing.JButton();
        UjEmberIcon1 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        NapMaE1 = new javax.swing.JCheckBox();
        jScrollPane2 = new javax.swing.JScrollPane();
        EmberekFiz = new javax.swing.JTable(EmberekKif);
        UjNapDatum1 = new javax.swing.JTextField();
        Text = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text1 = new javax.swing.JLabel();
        Nyomtat = new javax.swing.JCheckBox();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Kifizetés bejegyzése");
        setName("KifizetesBejegyzes"); // NOI18N

        MentesNap1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesNap1.setText("Mentés");
        MentesNap1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesNap1ActionPerformed(evt);
            }
        });

        UjEmberIcon1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/hozaad ember.png"))); // NOI18N
        UjEmberIcon1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                UjEmberIcon1MouseClicked(evt);
            }
        });

        NapMaE1.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        NapMaE1.setForeground(new java.awt.Color(0, 102, 153));
        NapMaE1.setSelected(true);
        NapMaE1.setText("Mai nap");
        NapMaE1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NapMaE1ActionPerformed(evt);
            }
        });

        EmberekFiz.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Boolean.class, java.lang.Object.class, java.lang.Object.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane2.setViewportView(EmberekFiz);

        UjNapDatum1.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N

        Text.setFont(new java.awt.Font("Tahoma", 0, 13)); // NOI18N
        Text.setForeground(new java.awt.Color(0, 102, 153));
        Text.setText("Alkalmazottak:");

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

        Text1.setFont(new java.awt.Font("Tahoma", 1, 13)); // NOI18N
        Text1.setForeground(new java.awt.Color(0, 102, 153));
        Text1.setText("Dátum:");

        Nyomtat.setText("Nyomtatás");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jSeparator2, javax.swing.GroupLayout.Alignment.TRAILING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(NapMaE1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(UjNapDatum1, javax.swing.GroupLayout.PREFERRED_SIZE, 106, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(Nyomtat)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(MentesNap1))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(6, 6, 6)
                        .addComponent(Text)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel12)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(UjEmberIcon1))
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 750, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(NapMaE1)
                        .addComponent(UjNapDatum1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(Text1)
                        .addComponent(Nyomtat))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(KivalasBtn)
                        .addComponent(BezarBtn)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(UjEmberIcon1)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(39, 39, 39)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(Text)
                            .addComponent(jLabel12))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 303, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MentesNap1)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void MentesNap1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesNap1ActionPerformed
        for(int b = 0; b < EmberekKif.getRowCount(); b++) {
            if(EmberekKif.getValueAt(b, 0) != null) {
                String AlkId = FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+EmberekKif.getValueAt(b, 0).toString()+"' AND aktiv='1'");
                WriteXLSX Fajlba;
                Calendar DatumK = Calendar.getInstance();
                SimpleDateFormat Atalait = new SimpleDateFormat("yyyy-MM-dd");
                String mappa = Atalait.format(DatumK.getTime());
                if(!NapMaE1.isSelected()) {
                    mappa = UjNapDatum1.getText().replaceAll("\\.", "-");
                }

                String Minta = "//Borota1/Google Drive/Documents/Minta dokumentumok/Szállítólevelek/Fizetési_adatlap.xlsx";
                String Uj = ("//Borota1/Google Drive/Documents/Fizetési adatlapok/" + mappa + "/"+EmberekKif.getValueAt(b, 0).toString()+".xlsx");
                File Fo_mappa = new File("//Borota1/Google Drive/Documents/Fizetési adatlapok/" + mappa);
                if (Fo_mappa.exists() == false) {
                    Fo_mappa.mkdirs();
                }

                
                Fajlba = new WriteXLSX(Minta,Uj);
                Fajlba.AdatAtir(1, 0, EmberekKif.getValueAt(b, 0).toString()+" - Személyes pénzkövető");
                int FentMarado = 0;
                if(FoAblak.mysql.LekerSzam("eloleg", "WHERE alkid='"+AlkId+"' AND datum>='"+FoAblak.mysql.Leker("alkalmazottak","utolsofizetes","WHERE id='"+AlkId+"'")+"' AND fentmarado='1'") > 0) {
                    FentMarado = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("eloleg", "osszeg", "WHERE alkid='"+AlkId+"' AND datum>='"+FoAblak.mysql.Leker("alkalmazottak","utolsofizetes","WHERE id='"+AlkId+"'")+"' AND fentmarado='1'"));
                }
                
                Fajlba.AdatAtir(2, 1, (FentMarado*-1));
                Fajlba.AdatAtir(3, 28, (FentMarado*-1));

                int c = 0;
                // 1. Lekérdezés: "napok" tábla
                String utolsofizetes = FoAblak.mysql.Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'");
                String napokFeltetel = "WHERE alkid='" + AlkId + "' AND datum>'" + utolsofizetes + "' ORDER BY datum ASC";
                List<String> napokCols = Arrays.asList("datum", "ora", "oraber");
                List<Map<String, Object>> napokData = FoAblak.mysql.lekerAdatok("napok", napokCols, napokFeltetel);

                String Datum = "";
                for (Map<String, Object> row : napokData) {
                    String datum = String.valueOf(row.get("datum"));
                    if (!Datum.equals(datum)) {
                        double ora = Funkciok.SzovegDoublera(String.valueOf(row.get("ora")));
                        int oraber = Funkciok.SzovegSzamma(String.valueOf(row.get("oraber")));
                        Fajlba.AdatAtir(1, 5 + c, datum);
                        Fajlba.AdatAtir(2, 5 + c, "Munkavégzés");
                        Fajlba.AdatAtir(3, 5 + c, ora);
                        Fajlba.AdatAtir(4, 5 + c, oraber);
                        c++;
                        Datum = datum;
                    } else {
                        double orap = Funkciok.SzovegDoublera(String.valueOf(row.get("ora")));
                        int ora = Funkciok.SzovegSzamma(Fajlba.AdatLeker(4, 4 + c));
                        String oraber = String.valueOf(row.get("oraber"));
                        String oraberR = Fajlba.AdatLeker(5, 6 + c - 1);
                        if (!oraber.equals(oraberR)) {
                            FoAblak.Informacio("Eltérés az adott nap órabére között, hibás lehet a kalkuláció <br> " 
                                + EmberekKif.getValueAt(b, 0).toString() + " embernél.");
                        }
                        Fajlba.AdatAtir(3, 5 + c, (ora + orap) + "");
                    }
                }

                // 2. Lekérdezés: "szabadsag" tábla
                String szabadsagFeltetel = "WHERE alkid='" + AlkId + "' AND datum>'" + utolsofizetes + "' ORDER BY datum ASC";
                List<String> szabadsagCols = Arrays.asList("datum", "osszeg", "unnep");
                List<Map<String, Object>> szabadsagData = FoAblak.mysql.lekerAdatok("szabadsag", szabadsagCols, szabadsagFeltetel);

                int szabadsagOssz = 0;
                Datum = "";
                for (Map<String, Object> row : szabadsagData) {
                    String datum = String.valueOf(row.get("datum"));
                    if (!Datum.equals(datum)) {
                        int osszeg = Funkciok.SzovegSzamma(String.valueOf(row.get("osszeg")));
                        int unnep = Funkciok.SzovegSzamma(String.valueOf(row.get("unnep")));
                        Fajlba.AdatAtir(1, 5 + c, datum);
                        String szoveg = "Szabadság";
                        if (unnep == 1) {
                            szoveg = "Fizetett ünnep";
                        } else if (unnep == 2) {
                            szoveg = "Beteg szabadság";
                        }
                        Fajlba.AdatAtir(2, 5 + c, szoveg);
                        szabadsagOssz += osszeg;
                        Fajlba.AdatAtir(3, 5 + c, 1);
                        Fajlba.AdatAtir(4, 5 + c, osszeg);
                        c++;
                        Datum = datum;
                    } else {
                        FoAblak.Informacio("Ugyanarra a napra több szabadság van bejegyezve <br>" 
                            + EmberekKif.getValueAt(b, 0).toString() + " embernél.");
                    }
                }

                // 3. Lekérdezés: "eloleg" tábla
                String elolegFeltetel = "WHERE alkid='" + AlkId + "' AND datum>'" + utolsofizetes + "' ORDER BY datum ASC";
                List<String> elolegCols = Arrays.asList("datum", "osszeg");
                List<Map<String, Object>> elolegData = FoAblak.mysql.lekerAdatok("eloleg", elolegCols, elolegFeltetel);

                int h = 0;
                int elolegOssz = 0;
                for (Map<String, Object> row : elolegData) {
                    String datum = String.valueOf(row.get("datum"));
                    int osszeg = Funkciok.SzovegSzamma(String.valueOf(row.get("osszeg")));
                    elolegOssz += osszeg;
                    Fajlba.AdatAtir(1, 16 + h, datum);
                    Fajlba.AdatAtir(3, 16 + h, osszeg);
                    h++;
                }

                // 4. Lekérdezés: "letiltas" tábla
                List<String> letiltasCols = Arrays.asList("osszeg", "teljes_osszeg", "datum_szerint", "datum", "intervallum", "utolso_letiltas");
                String letiltasFeltetel = "WHERE alk_id='" + AlkId + "'";
                List<Map<String, Object>> letiltasData = FoAblak.mysql.lekerAdatok("letiltas", letiltasCols, letiltasFeltetel);

                int letiltas = 0;
                // Feltételezzük, hogy DatumK és Atalait már inicializálva vannak a környezetben
                for (Map<String, Object> row : letiltasData) {
                    int osszeg = Funkciok.SzovegSzamma(String.valueOf(row.get("osszeg")));
                    int teljes_osszeg = Funkciok.SzovegSzamma(String.valueOf(row.get("teljes_osszeg")));
                    int datum_szerint = Funkciok.SzovegSzamma(String.valueOf(row.get("datum_szerint")));
                    int datumVal = Funkciok.SzovegSzamma(String.valueOf(row.get("datum")));
                    int intervallum = Funkciok.SzovegSzamma(String.valueOf(row.get("intervallum")));
                    String utolso_letiltas = String.valueOf(row.get("utolso_letiltas"));

                    Atalait = new SimpleDateFormat("MM");
                    String DatumHonap = Atalait.format(DatumK.getTime());
                    Atalait = new SimpleDateFormat("dd");
                    String DatumMa = Atalait.format(DatumK.getTime());

                    if (datum_szerint == 1) {
                        // Dátum szerinti letiltás esetén
                        String letiltas_honap = utolso_letiltas.split("-")[1];
                        if (!letiltas_honap.equals(DatumHonap) && (Funkciok.SzovegSzamma(DatumMa) >= datumVal)) {
                            if (teljes_osszeg < osszeg) {
                                letiltas += teljes_osszeg;
                            } else {
                                letiltas += osszeg;
                            }
                        }
                    } else {
                        // Dátumtól független, időintervallumos letiltás esetén
                        Atalait = new SimpleDateFormat("yyyy.MM.dd");
                        String Ma = Atalait.format(DatumK.getTime());
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd");
                        sdf.setTimeZone(new SimpleTimeZone(0, ""));
                        java.util.Date d1 = null;
                        java.util.Date d2 = null;
                        try {
                            d1 = sdf.parse(Ma);
                            d2 = sdf.parse(utolso_letiltas.replaceAll("-", "."));
                        } catch (ParseException ex) {
                            logger.log(Level.SEVERE, "Hiba történt", ex);
                        }
                        long oneDay = 24 * 3600 * 1000;
                        long kulonbseg = (d1.getTime() - d2.getTime()) / oneDay;
                        if (kulonbseg >= intervallum) {
                            if (teljes_osszeg < osszeg) {
                                letiltas += teljes_osszeg;
                            } else {
                                letiltas += osszeg;
                            }
                        }
                    }
                }

                    
                    Fajlba.AdatAtir(3,36,Funkciok.SzovegSzamma(EmberekKif.getValueAt(b, 2).toString()));
                    Fajlba.AdatAtir(3,30,szabadsagOssz);
                    Fajlba.AdatAtir(3,31,elolegOssz);
                    Fajlba.AdatAtir(3,32,letiltas);
                    Fajlba.AdatAtir(3,33,Funkciok.SzovegSzamma(EmberekKif.getValueAt(b, 3).toString()));
                    Fajlba.AdatAtir(3,38,FoAblak.mysql.szabadsagLeker(AlkId)+"");
                    Fajlba.UjraSzamol();
                    
                    
                    //Fajlba.SorokTorles(16+h,23,-1);
                    if(h == 0) {
                        Fajlba.SorTorles(24);
                    }
                    for(int a = 0; a < 8-h; a++) {
                        //Kitöröljük a felesleges sorokat az előlegnél.
                        int sorszam = 16+h;
                        //logger.info("Törlöm a következő sort: " + sorszam + "( sorok száma"+(8-h)+" )\r\n");
                        Fajlba.SorTorles(sorszam);
                    }
                    if(h == 0) {
                        //Amennyiben nem volt előleg az egész előleg részt töröljük.
                        //logger.info("Törlöm a következő sort: 15\r\n");
                        //logger.info("Törlöm a következő sort: 14 \r\n");
                        Fajlba.SorTorles(15);
                        Fajlba.SorTorles(14);
                    }
                    //Fajlba.SorokTorles(5+c,12,-1);
                    for(int a = 0; a < 8-c; a++) {
                        int sorszam = 5+c;
                        //Kitöröljük a felesleges sorokat a napi bejegyzésnél.
                        //logger.info("Törlöm a következő sort: " + sorszam + "( sorok száma"+(8-c)+" )\r\n");
                        Fajlba.SorTorles(sorszam);
                    }
                Fajlba.lezaras();
                if(Nyomtat.isSelected()) {
                    try {
                        Desktop.getDesktop().print(new File(Uj));
                    } catch (IOException ex) {
                        Logger.getLogger(RaktarUjAnyagKi.class.getName()).log(Level.SEVERE, null, ex);
                    }

                }


                Atalait = new SimpleDateFormat("yyyy.MM.dd");
                String Datum2 = Atalait.format(DatumK.getTime());
                int Osszeg = Funkciok.SzovegSzamma(EmberekKif.getValueAt(b, 1).toString()) - Funkciok.SzovegSzamma(EmberekKif.getValueAt(b, 2).toString()) + Funkciok.SzovegSzamma(EmberekKif.getValueAt(b, 3).toString());
                int OsszegBe = Funkciok.SzovegSzamma(EmberekKif.getValueAt(b, 2).toString());
                String id = FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+EmberekKif.getValueAt(b, 0).toString()+"' AND aktiv='1'");
                if(!NapMaE1.isSelected()) {
                    Datum = UjNapDatum1.getText();
                }
                if(Osszeg < 0) {
                    FoAblak.mysql.elolegBeir(id, Osszeg*(-1)+"", Datum2, 1);
                }
                FoAblak.mysql.Kifizetes(id, OsszegBe, Datum2);
                FoAblak.AblakFrissit("AlkalmazottAdatlap"+id,1);
            }
        }
        while (EmberekKif.getRowCount()>0){
            EmberekKif.removeRow(0);
        }
        EmberekKif.addRow(new Object[]{null,null,null,"0"});
        FoAblak.InfoPanel("Siker - Kifizetés sikeressen bejegyezve!");
        
        FoAblak.AblakFrissit("AlkalmazottLista",1);
        //vezerlo.TablazatFrissit();
        
        
        
    }//GEN-LAST:event_MentesNap1ActionPerformed

    private void UjEmberIcon1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_UjEmberIcon1MouseClicked
        EmberekKif.addRow(new Object[]{null,null,null,"0"});
    }//GEN-LAST:event_UjEmberIcon1MouseClicked

    private void NapMaE1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_NapMaE1ActionPerformed
        if(!NapMaE1.isSelected()) {
            Naptar naptar = new Naptar(FoAblak,UjNapDatum1);
            naptar.show();
            FoAblak.TartalomTerulet.add(naptar, javax.swing.JLayeredPane.DEFAULT_LAYER);
            try {
                naptar.setSelected(true);
            } catch (PropertyVetoException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            UjNapDatum1.setVisible(true);
        }
        else {
            UjNapDatum1.setVisible(false);
        }
    }//GEN-LAST:event_NapMaE1ActionPerformed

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

    public class MyComboBoxRenderer extends JComboBox implements TableCellRenderer {
    public MyComboBoxRenderer(String[] items) {
        super(items);
    }

    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
        if (isSelected) {
            setForeground(table.getSelectionForeground());
            super.setBackground(table.getSelectionBackground());
        } else {
            setForeground(table.getForeground());
            setBackground(table.getBackground());
        }

        // Select the current value
        setSelectedItem(value);
        return this;
    }
}

public class MyComboBoxEditor extends DefaultCellEditor {
    public MyComboBoxEditor(String[] items, final JComboBox kombo, final int tipus) {
        super(kombo);
        kombo.addItemListener(new java.awt.event.ItemListener() {
    public void itemStateChanged(java.awt.event.ItemEvent evt) {
        
            if(kombo.getSelectedIndex() != -1) {
                EmberekKif.setValueAt(FoAblak.mysql.KifizetetlenOsszegLeker(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE nev='"+kombo.getItemAt(kombo.getSelectedIndex())+"' AND aktiv='1'")), EmberekFiz.getSelectedRow(), 1);
            }
    }
});
    }
}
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
    private javax.swing.JTable EmberekFiz;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesNap1;
    private javax.swing.JCheckBox NapMaE1;
    private javax.swing.JCheckBox Nyomtat;
    private javax.swing.JLabel Text;
    private javax.swing.JLabel Text1;
    private javax.swing.JLabel UjEmberIcon1;
    public javax.swing.JTextField UjNapDatum1;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator2;
    // End of variables declaration//GEN-END:variables
}
