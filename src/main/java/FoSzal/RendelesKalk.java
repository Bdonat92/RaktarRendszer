package FoSzal;

import MunkaKezeles.UjBeszallito;
import TermekKezeles.DisabledItemsComboBox;
import TermekKezeles.UjTermek;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Color;
import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.DriverManager;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;

public class RendelesKalk extends javax.swing.JInternalFrame {
    public static final Logger logger = Logger.getLogger(RendelesKalk.class.getName());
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
    DisabledItemsComboBox box = new DisabledItemsComboBox();
    int TablaValt = 0;
    Calendar DatumF = Calendar.getInstance();
    SimpleDateFormat Atalakit = new SimpleDateFormat("yyyy.MM.dd");
    RendelesKalkPanel Panel;
    int BeszalitoBetolt = 0;
    public int VeglegesKerdes = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
 
    public RendelesKalk(KezeloFelulet ablak)  {
        Panel = new RendelesKalkPanel(ablak,this);
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Mobile-phone.png")));
        FoAblak = ablak;
        KategoriaLista();
        Funkciok.Beszallitok(FoAblak, beszalitto, "");
        TeljesErtek.setVisible(false);
        
        /*DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
        model.addTableModelListener(new TableModelListener() {
            public void tableChanged(TableModelEvent e) {
                if(TablaValt == 1) {
                    TablaValt = 0;
                }
                else if(TablaValt == 0 && !UjTermekek.getValueAt(UjTermekek.getSelectedRow(), 2).toString().equals("Nincs ár")) {
                    String TermekNev = UjTermekek.getValueAt(UjTermekek.getSelectedRow(), 0).toString();
                    double netto_ar = Funkciok.SzovegDoublera(UjTermekek.getValueAt(UjTermekek.getSelectedRow(), 2).toString().replaceAll(" Ft", ""));
                    String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE nev='"+beszalitto.getSelectedItem()+"'");
                    double brutto_ar = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "brutto_ar", "WHERE nev='"+TermekNev+"' AND besz_id='"+besz_id+"'"));
                    double mennyiseg = Funkciok.SzovegDoublera(UjTermekek.getValueAt(UjTermekek.getSelectedRow(), 3).toString());
                    
                    double o_netto = mennyiseg * netto_ar;
                    double o_brutto = mennyiseg * brutto_ar;
                    int ossz_netto = (int) Math.round(o_netto);
                    int ossz_brutto = (int) Math.round(o_brutto);
                    TablaValt = 1;
                    UjTermekek.setValueAt(ossz_netto + " Ft", UjTermekek.getSelectedRow(), 4);
                    TablaValt = 1;
                    UjTermekek.setValueAt(ossz_brutto + " Ft", UjTermekek.getSelectedRow(), 5);
                }
                else if(TablaValt == 0 && UjTermekek.getValueAt(UjTermekek.getSelectedRow(), 2).toString().equals("Nincs ár")) {
                    TablaValt = 1;
                    UjTermekek.setValueAt("Nincs ár", UjTermekek.getSelectedRow(), 4);
                    TablaValt = 1;
                    UjTermekek.setValueAt("Nincs ár", UjTermekek.getSelectedRow(), 5);
                }
            }
        });*/
        Beill();
    }
    
    public void AdatokUrit() {
        for (int i = Panel.tabla_adatok.size() - 1; i >= 0; i--) {
            Panel.tabla_adatok.remove(i);
        }
        Panel.tabla.repaint();
        Panel.tabla.revalidate();
        box.removeAllItems();
        KategoriaLista();
    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 1) {
            beszalitto.removeAllItems();
            Funkciok.Beszallitok(FoAblak, beszalitto, "");
        }
        else if(Tipus == 2) {
            box.removeAllItems();
            KategoriaLista();
            int hely = 0;
            for(int a = 0; a < jTable1.getRowCount(); a++) {
                for(int b = 0; b < TermekLista.getItemCount(); b++) {
                    if(jTable1.getValueAt(a, 0).toString().equals(TermekLista.getItemAt(b).toString())) {
                        hely = b;
                        break;
                    }
                }
                String nev = TermekLista.getItemAt(hely).toString();
                box.removeItem(nev);
                box.addItem(nev, true, hely);
            }
        }
    }

    private void KategoriaLista() {
        List<Map<String, Object>> kategoriakRecords = FoAblak.mysql.lekerAdatok(
        "kategoriak",
        Arrays.asList("nev", "id"),
        "ORDER by pozicio ASC"
    );

    for (Map<String, Object> katRec : kategoriakRecords) {
        String kat_nev = katRec.get("nev").toString();
        String kat_id = katRec.get("id").toString();
        box.addItem(kat_nev.toUpperCase(), true);

        List<Map<String, Object>> termekRecords = FoAblak.mysql.lekerAdatok(
            "termekek",
            Arrays.asList("nev"),
            "WHERE kategoria='" + kat_id + "' ORDER by nev ASC"
        );

        String elozo = "";
        for (Map<String, Object> termRec : termekRecords) {
            String termek_nev = termRec.get("nev").toString();
            if (!elozo.equals(termek_nev)) {
                box.addItem(termek_nev);
                elozo = termek_nev;
            }
        }
    }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        beszalitto = new javax.swing.JComboBox();
        jLabel4 = new javax.swing.JLabel();
        TermekLista = box;
        ujSzallitoBtn = new javax.swing.JButton();
        ujTermekBtn = new javax.swing.JButton();
        PluszBtn = new javax.swing.JButton();
        jPanel1 = Panel;
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = Panel.tabla;
        TeljesErtek = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        nettoOsz = new javax.swing.JLabel();
        bruttoOsz = new javax.swing.JLabel();
        nincsAr = new javax.swing.JLabel();
        TeljesErtekBtn = new javax.swing.JButton();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        Text3 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jSeparator2 = new javax.swing.JSeparator();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Rendelés kalkuláció");
        setName("RendelesKalk"); // NOI18N

        jLabel2.setText("Beszállitó:");

        beszalitto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                beszalittoActionPerformed(evt);
            }
        });

        jLabel4.setText("Termék lista:");

        ujSzallitoBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        ujSzallitoBtn.setText("Új beszállitó");
        ujSzallitoBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujSzallitoBtnActionPerformed(evt);
            }
        });

        ujTermekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        ujTermekBtn.setText("Új termék");
        ujTermekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujTermekBtnActionPerformed(evt);
            }
        });

        PluszBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        PluszBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                PluszBtnActionPerformed(evt);
            }
        });

        jPanel1.setBackground(new java.awt.Color(102, 102, 255));

        jScrollPane1.setViewportView(jTable1);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 377, Short.MAX_VALUE)
        );

        jLabel1.setText("Teljes nettó összeg:");

        jLabel3.setText("Teljes bruttó összeg:");

        nettoOsz.setText("0 Ft");

        bruttoOsz.setText("0 Ft");

        nincsAr.setText("1 vagy több árú nem került beszámításra, mivel ezen beszállítónál ezen termékekre nincs megadott ár!");

        javax.swing.GroupLayout TeljesErtekLayout = new javax.swing.GroupLayout(TeljesErtek);
        TeljesErtek.setLayout(TeljesErtekLayout);
        TeljesErtekLayout.setHorizontalGroup(
            TeljesErtekLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(TeljesErtekLayout.createSequentialGroup()
                .addGroup(TeljesErtekLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(TeljesErtekLayout.createSequentialGroup()
                        .addGap(28, 28, 28)
                        .addComponent(jLabel1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(nettoOsz)
                        .addGap(30, 30, 30)
                        .addComponent(jLabel3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(bruttoOsz))
                    .addGroup(TeljesErtekLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(nincsAr)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        TeljesErtekLayout.setVerticalGroup(
            TeljesErtekLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(TeljesErtekLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(TeljesErtekLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(TeljesErtekLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel3)
                        .addComponent(bruttoOsz))
                    .addGroup(TeljesErtekLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel1)
                        .addComponent(nettoOsz)))
                .addGap(26, 26, 26)
                .addComponent(nincsAr))
        );

        TeljesErtekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Clipboard.png"))); // NOI18N
        TeljesErtekBtn.setText("Teljes érték kiszámolása");
        TeljesErtekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TeljesErtekBtnActionPerformed(evt);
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

        Text2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text2.setForeground(new java.awt.Color(51, 51, 51));
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png"))); // NOI18N
        Text2.setText("Beállítások");

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Mobile-phone.png"))); // NOI18N
        Text3.setText("Termék táblázat:");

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
                        .addGap(10, 10, 10)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel4)
                            .addComponent(jLabel2))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(beszalitto, javax.swing.GroupLayout.PREFERRED_SIZE, 343, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(TermekLista, javax.swing.GroupLayout.PREFERRED_SIZE, 343, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(PluszBtn)))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Text3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator2))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(ujSzallitoBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(ujTermekBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(TeljesErtek, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(TeljesErtekBtn)))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(ujSzallitoBtn)
                        .addComponent(ujTermekBtn))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(beszalitto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel4)
                        .addComponent(TermekLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(PluszBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text3)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(TeljesErtekBtn, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(TeljesErtek, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void ujSzallitoBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujSzallitoBtnActionPerformed
        UjBeszallito Ujszallito = new UjBeszallito(FoAblak);
        Ujszallito.show();
    }//GEN-LAST:event_ujSzallitoBtnActionPerformed

    private void ujTermekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujTermekBtnActionPerformed
        UjTermek UjTermekHozzaad = new UjTermek(FoAblak);
        UjTermekHozzaad.show();
    }//GEN-LAST:event_ujTermekBtnActionPerformed

    private void PluszBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_PluszBtnActionPerformed
        TablaValt = 1;
        String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE nev='"+beszalitto.getSelectedItem()+"'");
        if(FoAblak.mysql.LekerSzam("termekek", "WHERE nev='"+TermekLista.getSelectedItem()+"' AND besz_id='"+besz_id+"'") > 0) {
            //DefaultTableModel model = (DefaultTableModel) UjTermekek.getModel();
            String netto = FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+TermekLista.getSelectedItem()+"' AND besz_id='"+besz_id+"'") + " Ft";
            if(netto.equals(" Ft") || netto.equals("")) {
                netto = "Nincs ár";
            }
            String brutto = FoAblak.mysql.Leker("termekek", "brutto_ar", "WHERE nev='"+TermekLista.getSelectedItem()+"' AND besz_id='"+besz_id+"'") + " Ft";
            if(brutto.equals(" Ft") || brutto.equals("")) {
                brutto = "Nincs ár";
            }
            Vector Lista = new Vector();
            Lista.add(FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='"+TermekLista.getSelectedItem()+"' AND besz_id='"+besz_id+"'"));
            String egyseg2 = FoAblak.mysql.Leker("termekek", "egyseg2", "WHERE nev='"+TermekLista.getSelectedItem()+"' AND besz_id='"+besz_id+"'");
            if(egyseg2 != null) {
                Lista.add(egyseg2);
            }
            Panel.TablaLekeres(this, TermekLista.getSelectedItem().toString(), Lista, netto, brutto);
            //model.addRow(new Object[]{TermekLista.getSelectedItem(), FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='"+TermekLista.getSelectedItem()+"' AND besz_id='"+besz_id+"'"), netto, '0', "0 Ft", "0 Ft", "Törlés"});
            int hely = TermekLista.getSelectedIndex();
            String nev = TermekLista.getSelectedItem().toString();
            box.removeItem(TermekLista.getSelectedItem());
            box.addItem(nev, true, hely);
        }
    }//GEN-LAST:event_PluszBtnActionPerformed

    private void TeljesErtekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TeljesErtekBtnActionPerformed
        
        double osszNetto = 0;
        double osszBrutto = 0;
        int nincsAru = 0;
        for(int b = 0; b < Panel.tabla.getRowCount(); b++) {
            if(!Panel.tabla.getValueAt(b, 4).toString().equals("Nincs ár")) {
                osszNetto += Funkciok.SzovegDoublera(Panel.tabla.getValueAt(b, 4).toString().replaceAll(" Ft", ""));
                osszBrutto += Funkciok.SzovegDoublera(Panel.tabla.getValueAt(b, 5).toString().replaceAll(" Ft", ""));
            }
            else 
            {
                nincsAru = 1;
            }
        }
        if(nincsAru == 1) {
            nincsAr.setVisible(true);
        }
        else {
            nincsAr.setVisible(false);
        }
        nettoOsz.setText(osszNetto + " Ft");
        bruttoOsz.setText(osszBrutto + " Ft");
        TeljesErtek.setVisible(true);
    }//GEN-LAST:event_TeljesErtekBtnActionPerformed

    private void beszalittoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_beszalittoActionPerformed
        if(BeszalitoBetolt != 1) {
            String besz_id = FoAblak.mysql.Leker("beszallitok", "id", "WHERE nev='"+beszalitto.getSelectedItem()+"'");
            int nincs_ar = 0;
            for(int b = 0; b < Panel.tabla.getRowCount(); b++) {
                nincs_ar = 0;
                double netto_ar = 0.0;
                if(Panel.tabla.getValueAt(b,1).toString().equals(FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='"+Panel.tabla.getValueAt(b, 0).toString()+"' AND besz_id='"+besz_id+"'"))) {
                    if(!FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Panel.tabla.getValueAt(b, 0).toString()+"' AND besz_id='"+besz_id+"'").equals("")) {
                        netto_ar = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Panel.tabla.getValueAt(b, 0).toString()+"' AND besz_id='"+besz_id+"'"));
                    }
                    else {
                        nincs_ar = 1;
                    }
                }
                else {
                    if(!FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Panel.tabla.getValueAt(b, 0).toString()+"' AND besz_id='"+besz_id+"'").equals("")) {
                        netto_ar = Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Panel.tabla.getValueAt(b, 0).toString()+"' AND besz_id='"+besz_id+"'"));
                    }
                    else {
                        nincs_ar = 1;
                    }
                    
                }
                VeglegesKerdes = 1;
                if(nincs_ar == 0) {
                    Panel.tabla.setValueAt(netto_ar + " Ft", b, 2);
                    logger.info("EZ LEFUTTAT2\r\n");
                }
                else {
                    Panel.tabla.setValueAt("", b, 2);
                    logger.info("EZ LEFUTTAT\r\n");
                }
                //Panel.tabla.setValueAt(netto_ar * Funkciok.SzovegDoublera(Panel.tabla.getValueAt(b, 3).toString().replaceAll(",", ".")) + " Ft", b, 4);
                //Panel.tabla.setValueAt((netto_ar*1.27) * Funkciok.SzovegDoublera(Panel.tabla.getValueAt(b, 3).toString().replaceAll(",", ".")) + " Ft", b, 4);
            }
        }
        else {
            BeszalitoBetolt = 0;
        }
    }//GEN-LAST:event_beszalittoActionPerformed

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
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton PluszBtn;
    private javax.swing.JPanel TeljesErtek;
    private javax.swing.JButton TeljesErtekBtn;
    public javax.swing.JComboBox TermekLista;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    public javax.swing.JComboBox beszalitto;
    private javax.swing.JLabel bruttoOsz;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JTable jTable1;
    private javax.swing.JLabel nettoOsz;
    private javax.swing.JLabel nincsAr;
    private javax.swing.JButton ujSzallitoBtn;
    private javax.swing.JButton ujTermekBtn;
    // End of variables declaration//GEN-END:variables
}
