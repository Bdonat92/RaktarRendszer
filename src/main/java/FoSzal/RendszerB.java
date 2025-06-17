package FoSzal;

import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JFileChooser;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class RendszerB extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RendszerB.class.getName());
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
    JFileChooser tallozas = new JFileChooser();
    String UURL = "";
    public String dokumentumok = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat\\dokumentumok.vallalat";
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
            
    public RendszerB(KezeloFelulet ablak) {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png")));
        FoAblak = ablak;
        tallozas.setDialogTitle("Tallózás");
        tallozas.setCurrentDirectory(new java.io.File("."));
        tallozas.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        tallozas.setAcceptAllFileFilterUsed(false);
        UURL = FoAblak.mysql.Leker("beallitasok","ertek","WHERE megnevezes='uzemanyagurl'");
        UzemanyagUrl.setText(UURL);
        jLabel1.setVisible(false);
        dokumentum.setVisible(false);
        Tallozas.setVisible(false);
        jLabel5.setVisible(false);
        fajlolvas();
        Verzio.setText(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='verzio'"));
        DNS.setText(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='dns'"));
        Beill();
        jLabel8.setText(FoAblak.verzio);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        dokumentum = new javax.swing.JTextField();
        Tallozas = new javax.swing.JButton();
        mentesBtn = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        UzemanyagUrl = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        Verzio = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        DNS = new javax.swing.JTextField();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        drive = new javax.swing.JCheckBox();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Rendszer beállitások");
        setName("RendszerB"); // NOI18N

        jLabel1.setText("Dokumentumok helye:");

        Tallozas.setText("Tallózás..");
        Tallozas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                TallozasActionPerformed(evt);
            }
        });

        mentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        mentesBtn.setText("Mentés");
        mentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mentesBtnActionPerformed(evt);
            }
        });

        jLabel2.setText("Üzemanyag lekérő URL:");

        jLabel3.setText("Legfrisebb verzió:");

        jLabel4.setText("Raktári számítógép DNS-e:");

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
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png"))); // NOI18N
        Text2.setText("Rendszer beállítások");

        jLabel5.setText("Google drive, Borota KFT /Documents mappát kell megjelölni");

        jLabel6.setText("Google drive:");

        drive.setText("Van");
        drive.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                driveActionPerformed(evt);
            }
        });

        jLabel7.setText("Használt verzió:");

        jLabel8.setText("jLabel8");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(BezarBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(KivalasBtn)
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(mentesBtn)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel1)
                                    .addComponent(jLabel2)
                                    .addComponent(jLabel3)
                                    .addComponent(jLabel4))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(dokumentum, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(Tallozas))
                                    .addComponent(UzemanyagUrl, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(Verzio, javax.swing.GroupLayout.PREFERRED_SIZE, 99, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel7)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jLabel8))
                                    .addComponent(DNS, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel5)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel6)
                            .addComponent(Text2))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jSeparator1, javax.swing.GroupLayout.DEFAULT_SIZE, 784, Short.MAX_VALUE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(drive)
                                .addGap(0, 0, Short.MAX_VALUE))))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Text2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(drive))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(dokumentum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Tallozas)
                    .addComponent(jLabel5))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(UzemanyagUrl, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(Verzio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel7)
                    .addComponent(jLabel8))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel4)
                    .addComponent(DNS, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(mentesBtn)
                .addContainerGap(69, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public void fajlolvas()
    {
        File adat_file = new File(dokumentumok);
        if (adat_file.exists()) {
            try {
                StringBuilder text = new StringBuilder();
                Scanner scanner = new Scanner(new FileInputStream(dokumentumok), "UTF-8");
                try {
                    text.append(scanner.nextLine());
                    dokumentum.setText(text.toString());
                    if(dokumentum.getText().equals("Nincs")) {
                        drive.setSelected(false);
                        jLabel1.setVisible(false);
                        dokumentum.setVisible(false);
                        Tallozas.setVisible(false);
                        jLabel5.setVisible(false);
                    }
                    else {
                        drive.setSelected(true);
                        jLabel1.setVisible(true);
                        dokumentum.setVisible(true);
                        Tallozas.setVisible(true);
                        jLabel5.setVisible(true);
                    }
                }
                finally{
                    scanner.close();
                }
            }
            catch (FileNotFoundException ex) {
                Logger.getLogger(RendszerB.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private void TallozasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_TallozasActionPerformed
        tallozas.showOpenDialog(null);
        File F = tallozas.getSelectedFile();
        if(F != null) {
            String Fajl = F.getAbsolutePath();
            dokumentum.setText(Fajl+"\\");
        }
    }//GEN-LAST:event_TallozasActionPerformed

    private void mentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mentesBtnActionPerformed
        if(!UURL.equals(UzemanyagUrl.getText())) {
            FoAblak.mysql.AdatAtir("beallitasok", "ertek", UzemanyagUrl.getText(), "WHERE megvezes='uzemanyagurl'");
            UURL = UzemanyagUrl.getText();
        }
        if(!FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='verzio'").equals(Verzio.getText())) {
            FoAblak.mysql.AdatAtir("beallitasok", "ertek", Verzio.getText(), "WHERE megnevezes='verzio'");
            FoAblak.Kommunikacio.UzenetKuldes("SzoftverFrissit");
        }
        FoAblak.mysql.AdatAtir("beallitasok", "ertek", DNS.getText(), "WHERE megnevezes='dns'");
        File adat_file = new File(dokumentumok);
        if (adat_file.exists() == false) {
            try {
                adat_file.createNewFile();
                Writer out = new OutputStreamWriter(new FileOutputStream(dokumentumok), "UTF-8");
                try {
                    if(drive.isSelected()) {
                        out.write(dokumentum.getText());
                    }
                    else {
                        out.write("Nincs");
                    }
                }
                finally {
                  out.close();
                }
            } catch (IOException ex) {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
        else
        {
            try 
            {
                Writer out = new OutputStreamWriter(new FileOutputStream(dokumentumok), "UTF-8");
                try 
                {
                  out.write(dokumentum.getText());
                }
                finally 
                {
                  out.close();
                }
            } catch (IOException ex) 
            {
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
        }
        FoAblak.InfoPanel("A beállítások elmentve!");
        FoAblak.MappaEll();
    }//GEN-LAST:event_mentesBtnActionPerformed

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

    private void driveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_driveActionPerformed
        if(drive.isSelected()) {
            jLabel1.setVisible(true);
            dokumentum.setVisible(true);
            Tallozas.setVisible(true);
            jLabel5.setVisible(true);
        }
        else {
            jLabel1.setVisible(false);
            dokumentum.setVisible(false);
            Tallozas.setVisible(false);
            jLabel5.setVisible(false);
        }
    }//GEN-LAST:event_driveActionPerformed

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
    private javax.swing.JTextField DNS;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton Tallozas;
    private javax.swing.JLabel Text2;
    private javax.swing.JTextField UzemanyagUrl;
    private javax.swing.JTextField Verzio;
    private javax.swing.JTextField dokumentum;
    private javax.swing.JCheckBox drive;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JButton mentesBtn;
    // End of variables declaration//GEN-END:variables
}
