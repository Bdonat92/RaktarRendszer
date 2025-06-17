package AlkalmazottKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class UjLetiltas extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjLetiltas.class.getName());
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
    
    public UjLetiltas(KezeloFelulet foAblak) {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        FoAblak = foAblak;
        this.setLocation(400,300);
        Beill();
        ListaBetolt();
        datum.setVisible(false);
        levonastxt.setVisible(false);
    }
    
    
    public void ListaBetolt() {
        List<Map<String, Object>> alkalmazottakRecords = FoAblak.mysql.lekerAdatok(
            "alkalmazottak",
            Arrays.asList("nev"),
            "WHERE aktiv='1'"
        );
        for (Map<String, Object> record : alkalmazottakRecords) {
            AlkLista.addItem(record.get("nev").toString());
        }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel2 = new javax.swing.JLabel();
        mentes = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        AlkLista = new javax.swing.JComboBox();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        havitxt = new javax.swing.JLabel();
        havi = new javax.swing.JCheckBox();
        osszeg = new javax.swing.JTextField();
        Tosszeg = new javax.swing.JTextField();
        rendszertxt = new javax.swing.JLabel();
        datum = new javax.swing.JTextField();
        levonastxt = new javax.swing.JLabel();
        intervallum = new javax.swing.JTextField();
        naptxt = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új letiltás bejegyzése");
        setName("UjBeszallito"); // NOI18N

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Alkalmazott:");

        mentes.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        mentes.setText("Mentés");
        mentes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mentesActionPerformed(evt);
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
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/calculator.png"))); // NOI18N
        Text2.setText("Letiltás bejegyzés");

        AlkLista.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Alkalmanként levont összeg:");

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setText("Teljes összeg:");

        havitxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        havitxt.setForeground(new java.awt.Color(51, 51, 51));
        havitxt.setText("Havi rendszeresség:");

        havi.setText("igen");
        havi.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                haviActionPerformed(evt);
            }
        });

        rendszertxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        rendszertxt.setForeground(new java.awt.Color(51, 51, 51));
        rendszertxt.setText("Rendszeresség:");

        levonastxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        levonastxt.setForeground(new java.awt.Color(51, 51, 51));
        levonastxt.setText("Levonás dátuma:");

        naptxt.setText("nap");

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
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addComponent(mentes, javax.swing.GroupLayout.Alignment.TRAILING))
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel3)
                            .addComponent(jLabel2)
                            .addComponent(jLabel4)
                            .addComponent(havitxt)
                            .addComponent(rendszertxt)
                            .addComponent(levonastxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(AlkLista, 0, 132, Short.MAX_VALUE)
                            .addComponent(havi)
                            .addComponent(Tosszeg)
                            .addComponent(osszeg)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(intervallum)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(naptxt))
                            .addComponent(datum))
                        .addGap(0, 168, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(AlkLista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(osszeg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(Tosszeg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(havitxt)
                    .addComponent(havi))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(datum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(levonastxt))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(rendszertxt)
                    .addComponent(intervallum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(naptxt))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 121, Short.MAX_VALUE)
                .addComponent(mentes)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void mentesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mentesActionPerformed
        int ures = 0;    
        if(osszeg.getText().equals("") || Tosszeg.getText().equals("")) {
            ures = 1;   
        }
        else if(havi.isSelected() && datum.getText().equals("")) {
            ures = 1;
        }
        else if(!havi.isSelected() && intervallum.getText().equals("")) {
            ures = 1;
        }
        if(ures == 0) {
            
            String intervallumSz = "0";
            String datumSz = "0";
            String DatumSzerinte = "1";
            if(!havi.isSelected()) {
                intervallumSz = intervallum.getText();
                DatumSzerinte = "0";
            }
            if(havi.isSelected()) {
                datumSz = datum.getText();
            }
            
            FoAblak.mysql.LetiltasBeir(FoAblak.mysql.Leker("alkalmazottak", "id", "WHERE Nev='"+AlkLista.getSelectedItem()+"'"), osszeg.getText(), intervallumSz, Tosszeg.getText(), DatumSzerinte, datumSz);
            FoAblak.InfoPanel("Siker - Letiltás bejegyezve!");
            FoAblak.AblakFrissit("LetiltasokKezeles",1);
        }
        else {
            FoAblak.InfoPanel("Sikertelen - Hiányos kitöltés!");
        }
        
    }//GEN-LAST:event_mentesActionPerformed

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

    private void haviActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_haviActionPerformed
        if(havi.isSelected()) {
            rendszertxt.setVisible(false);
            intervallum.setVisible(false);
            naptxt.setVisible(false);
            datum.setVisible(true);
            levonastxt.setVisible(true);
        }
        else {
            datum.setVisible(false);
            levonastxt.setVisible(false);
            rendszertxt.setVisible(true);
            intervallum.setVisible(true);
            naptxt.setVisible(true);
        }
    }//GEN-LAST:event_haviActionPerformed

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
    public javax.swing.JComboBox AlkLista;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JTextField Tosszeg;
    private javax.swing.JTextField datum;
    private javax.swing.JCheckBox havi;
    private javax.swing.JLabel havitxt;
    private javax.swing.JTextField intervallum;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JLabel levonastxt;
    private javax.swing.JButton mentes;
    private javax.swing.JLabel naptxt;
    private javax.swing.JTextField osszeg;
    private javax.swing.JLabel rendszertxt;
    // End of variables declaration//GEN-END:variables
}