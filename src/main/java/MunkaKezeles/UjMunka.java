package MunkaKezeles;
import ui.theme.AppTheme;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Cursor;
import java.beans.PropertyVetoException;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import javax.swing.JFileChooser;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class UjMunka extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjMunka.class.getName());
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
    String Nev_minta = "";
    /** A felhasználó által kiválasztott, már létező munkamappa; null, ha új mappa készül. */
    File kivalasztottMeglevoMappa = null;
    boolean mappaNevProgramozott = false;
    
    public void AblakFrissit() {
        General_Lista();
    }
    
    public UjMunka(KezeloFelulet ablak) {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png")));
        FoAblak = ablak;
        setLocation(100,100);
        General_lista.setVisible(false);
        EpuletTxt.setVisible(false);
        EpuletNev.setVisible(false);
        General_Lista();
        Nev_minta = FoAblak.mysql.Leker("general_kivitelezok", "minta_megnevez", "WHERE nev='Nem generál munka'");
        MappaNev.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                mappaNevKezzelValtozott();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                mappaNevKezzelValtozott();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                mappaNevKezzelValtozott();
            }
        });
        Beill();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel5 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        MunkaNev = new javax.swing.JTextField();
        MunkaCim = new javax.swing.JTextField();
        Tavolsag = new javax.swing.JTextField();
        ujMunkaBtn = new javax.swing.JButton();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel6 = new javax.swing.JLabel();
        GeneralE = new javax.swing.JCheckBox();
        General_lista = new javax.swing.JComboBox();
        jLabel7 = new javax.swing.JLabel();
        MappaNev = new javax.swing.JTextField();
        MeglevoMappaBtn = new javax.swing.JButton();
        MegrendeloTxt = new javax.swing.JLabel();
        Megrendelo_nev = new javax.swing.JTextField();
        EpuletTxt = new javax.swing.JLabel();
        EpuletNev = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        GeneralE1 = new javax.swing.JCheckBox();

        jLabel5.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(51, 51, 51));
        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/vcard.png"))); // NOI18N
        jLabel5.setText("Munka adatok");

        jSeparator2.setForeground(new java.awt.Color(204, 204, 204));

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Új munka hozzáadása");
        setName("UjMunka"); // NOI18N

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(51, 51, 51));
        jLabel1.setText("Munka megnevezése:");

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(51, 51, 51));
        jLabel2.setText("Munka címe:");

        jLabel3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(51, 51, 51));
        jLabel3.setText("Távolság (km):");

        MunkaNev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        MunkaNev.setMinimumSize(new java.awt.Dimension(6, 22));
        MunkaNev.setPreferredSize(new java.awt.Dimension(6, 22));

        MunkaCim.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        MunkaCim.setMinimumSize(new java.awt.Dimension(6, 22));
        MunkaCim.setPreferredSize(new java.awt.Dimension(6, 22));
        MunkaCim.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                MunkaCimKeyReleased(evt);
            }
        });

        Tavolsag.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        Tavolsag.setMinimumSize(new java.awt.Dimension(6, 22));
        Tavolsag.setPreferredSize(new java.awt.Dimension(6, 22));

        ujMunkaBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        ujMunkaBtn.setText("Új munka hozzáadása");
        ujMunkaBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ujMunkaBtnActionPerformed(evt);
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

        jLabel4.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(51, 51, 51));
        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/vcard.png"))); // NOI18N
        jLabel4.setText("Munka adatok");

        jSeparator1.setForeground(new java.awt.Color(204, 204, 204));

        jLabel6.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(51, 51, 51));
        jLabel6.setText("Generál kivitelező:");

        GeneralE.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                GeneralEActionPerformed(evt);
            }
        });

        General_lista.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                General_listaActionPerformed(evt);
            }
        });

        jLabel7.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(51, 51, 51));
        jLabel7.setText("Mappa megnevezése:");

        MappaNev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        MappaNev.setMinimumSize(new java.awt.Dimension(6, 22));
        MappaNev.setPreferredSize(new java.awt.Dimension(6, 22));

        MeglevoMappaBtn.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        MeglevoMappaBtn.setText("Meglévő mappa kiválasztása");
        MeglevoMappaBtn.setToolTipText("Már létező munkamappa. A program ekkor nem hoz létre új mappát.");
        MeglevoMappaBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MeglevoMappaBtnActionPerformed(evt);
            }
        });

        MegrendeloTxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        MegrendeloTxt.setForeground(new java.awt.Color(51, 51, 51));
        MegrendeloTxt.setText("Megrendelő neve:");

        Megrendelo_nev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        Megrendelo_nev.setMinimumSize(new java.awt.Dimension(6, 22));
        Megrendelo_nev.setPreferredSize(new java.awt.Dimension(6, 22));
        Megrendelo_nev.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                Megrendelo_nevKeyReleased(evt);
            }
        });

        EpuletTxt.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        EpuletTxt.setForeground(new java.awt.Color(51, 51, 51));
        EpuletTxt.setText("Épület megnevezése:");

        EpuletNev.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        EpuletNev.setMinimumSize(new java.awt.Dimension(6, 22));
        EpuletNev.setPreferredSize(new java.awt.Dimension(6, 22));
        EpuletNev.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                EpuletNevKeyReleased(evt);
            }
        });

        jLabel8.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(51, 51, 51));
        jLabel8.setText("Generál kivitelezés:");

        GeneralE1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                GeneralE1ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(0, 0, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(41, 41, 41)
                                .addComponent(jLabel6)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(General_lista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(GeneralE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addComponent(jLabel8)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(GeneralE1)))
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(86, 86, 86)
                                .addComponent(ujMunkaBtn))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(19, 19, 19)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel2)
                                    .addComponent(MegrendeloTxt)
                                    .addComponent(EpuletTxt)
                                    .addComponent(jLabel1)
                                    .addComponent(jLabel3)
                                    .addComponent(jLabel7))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(Megrendelo_nev, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(MunkaCim, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(EpuletNev, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(MunkaNev, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(Tavolsag, javax.swing.GroupLayout.PREFERRED_SIZE, 186, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(MappaNev, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(MeglevoMappaBtn))))
                        .addGap(1, 31, Short.MAX_VALUE))))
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
                    .addComponent(jLabel4)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel6)
                            .addComponent(GeneralE)
                            .addComponent(GeneralE1))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(General_lista, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel2)
                            .addComponent(MunkaCim, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Megrendelo_nev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(MegrendeloTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(EpuletNev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(EpuletTxt))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(MunkaNev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel1))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Tavolsag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel3))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(MappaNev, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel7))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(MeglevoMappaBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(ujMunkaBtn))
                    .addComponent(jLabel8))
                .addContainerGap(31, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void ujMunkaBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ujMunkaBtnActionPerformed
        String MunkaNeve = MunkaNev.getText().replaceAll("ő", "ö");
        String MunkaCime = MunkaCim.getText();
        String MunkaTavolsag  = Tavolsag.getText();
        if(FoAblak.mysql.LekerSzam("munkak", "WHERE munkanev='"+MunkaNeve+"' AND munkacime='"+MunkaCime+"'") > 0) {
            FoAblak.InfoPanel("Sikertelen - Már létezik ilyen nevű munka, amelyik ugyanezen a címen van!");
        }
        else if(!MunkaNeve.equals("") && !MunkaCime.equals("") && !MunkaTavolsag.equals(""))
        {
            int brutto_jel = 1;
            String General_nev = "Nem generál munka";
            String Enev = Megrendelo_nev.getText();
            if(GeneralE.isSelected()) {
                General_nev = General_lista.getSelectedItem().toString();
                Enev = EpuletNev.getText();
            }
            if(GeneralE1.isSelected()) {
                General_nev = "Generál kivitelezés";
                //Enev = EpuletNev.getText();
            }
            String General_mappa = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE nev='"+General_nev+"'");
            UjMunkaMappa.Dontes mappaDontes = UjMunkaMappa.dontes(
                    FoAblak.one_drive, General_mappa, MappaNev.getText(), kivalasztottMeglevoMappa);
            logger.info("Pályázat: " + (mappaDontes.celMappa == null ? "" : mappaDontes.celMappa.getPath()) +" \r\n");
            try{
                UjMunkaMappa.alkalmaz(mappaDontes);
             } catch(SecurityException se){
             }
            String SzallitoMId = "";
            FoAblak.mysql.UjMunka(MunkaNeve,MunkaCime,MunkaTavolsag,brutto_jel,FoAblak.mysql.Leker("general_kivitelezok", "id", "WHERE nev='"+General_nev+"'"),mappaDontes.mappaNev,Enev,SzallitoMId);
            FoAblak.InfoPanel("Sikeres - Új munka hozzáadva adatbázishoz!");
            UjMunkaListaFrissites.frissit(FoAblak);
        }
        else {
            FoAblak.InfoPanel("Sikertelen - Minden adat kitöltése kötelező!");
        }
    }//GEN-LAST:event_ujMunkaBtnActionPerformed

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

    private void GeneralEActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_GeneralEActionPerformed
        GeneralE1.setSelected(false);
        if(GeneralE.isSelected()) {
            General_lista.setVisible(true);
            Nev_minta = FoAblak.mysql.Leker("general_kivitelezok", "minta_megnevez", "WHERE nev='"+General_lista.getSelectedItem()+"'");
            Megrendelo_nev.setVisible(false);
            MegrendeloTxt.setVisible(false);
            EpuletTxt.setVisible(true);
            EpuletNev.setVisible(true);
        }
        else {
            General_lista.setVisible(false);
            Nev_minta = FoAblak.mysql.Leker("general_kivitelezok", "minta_megnevez", "WHERE nev='Nem generál munka'");
            EpuletTxt.setVisible(false);
            EpuletNev.setVisible(false);
            Megrendelo_nev.setVisible(true);
            MegrendeloTxt.setVisible(true);
        }
    }//GEN-LAST:event_GeneralEActionPerformed

    private void General_listaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_General_listaActionPerformed
        Nev_minta = FoAblak.mysql.Leker("general_kivitelezok", "minta_megnevez", "WHERE nev='"+General_lista.getSelectedItem()+"'");
    }//GEN-LAST:event_General_listaActionPerformed

    private void MunkaCimKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_MunkaCimKeyReleased
        MunkaNevAtir();
    }//GEN-LAST:event_MunkaCimKeyReleased

    private void Megrendelo_nevKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_Megrendelo_nevKeyReleased
        MunkaNevAtir();
    }//GEN-LAST:event_Megrendelo_nevKeyReleased

    private void EpuletNevKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_EpuletNevKeyReleased
        MunkaNevAtir();
    }//GEN-LAST:event_EpuletNevKeyReleased

    private void GeneralE1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_GeneralE1ActionPerformed
         GeneralE.setSelected(false);
            General_lista.setVisible(false);
            Nev_minta = FoAblak.mysql.Leker("general_kivitelezok", "minta_megnevez", "WHERE nev='Generál kivitelezés'");
            EpuletTxt.setVisible(false);
            EpuletNev.setVisible(false);
            Megrendelo_nev.setVisible(true);
            MegrendeloTxt.setVisible(true);
    }//GEN-LAST:event_GeneralE1ActionPerformed

    public void MunkaNevAtir() {
        String[] mintak = Nev_minta.split(" ");
        String[] Msorrend = new String[10];
        Msorrend[0] = "Város";
        Msorrend[1] = "Megrendelő";
        Msorrend[2] = "Év-hó";
        Msorrend[3] = "Épületnév";
        Msorrend[4] = "TeljesCím";
        String[] MAdatok = new String[10];
        
        Calendar DatumK = Calendar.getInstance();
        SimpleDateFormat Ma = new SimpleDateFormat("yyyy%MM");
        final String Honap = Ma.format(DatumK.getTime());    
       
        String varos = MunkaCim.getText().split(" ")[0].replaceAll(",", "");
        String megrendelo = Megrendelo_nev.getText();
        String munka_nev = "";
        MAdatok[0] = varos;
        MAdatok[1] = megrendelo;
        MAdatok[2] = Honap;
        MAdatok[3] = EpuletNev.getText();
        MAdatok[4] = MunkaCim.getText().replaceAll(", ", "-").replaceAll(",", "-");
         
         for(int a = 0; a < mintak.length; a++) {
             String utolso = "-";
             if(a == mintak.length-1) {
                 utolso = "";
             }
             munka_nev += MAdatok[Arrays.asList(Msorrend).indexOf(mintak[a])] + utolso;
         }
         
        MunkaNev.setText(munka_nev.replaceAll("%", "-"));
        if (kivalasztottMeglevoMappa == null) {
            mappaNevProgramozott = true;
            try {
                MappaNev.setText(munka_nev.replaceAll(" ", "_").replaceAll("-", "_").replaceAll("%", "-"));
            } finally {
                mappaNevProgramozott = false;
            }
        }
    }

    private void mappaNevKezzelValtozott() {
        if (!mappaNevProgramozott) {
            kivalasztottMeglevoMappa = null;
            MappaNev.setToolTipText(null);
        }
    }

    private String aktualisGeneralNev() {
        if (GeneralE.isSelected() && General_lista.getSelectedItem() != null) {
            return General_lista.getSelectedItem().toString();
        }
        if (GeneralE1.isSelected()) {
            return "Generál kivitelezés";
        }
        return "Nem generál munka";
    }

    private void MeglevoMappaBtnActionPerformed(java.awt.event.ActionEvent evt) {
        String generalNev = aktualisGeneralNev();
        String generalMappa = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE nev='"+generalNev+"'");
        JFileChooser valaszto = new JFileChooser();
        valaszto.setDialogTitle("Meglévő munkamappa kiválasztása");
        valaszto.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        valaszto.setAcceptAllFileFilterUsed(false);
        File kezdo = UjMunkaMappa.valasztoKezdoMappa(FoAblak.one_drive, generalMappa);
        if (kezdo != null) {
            valaszto.setCurrentDirectory(kezdo);
        }
        if (kivalasztottMeglevoMappa != null) {
            valaszto.setSelectedFile(kivalasztottMeglevoMappa);
        }
        if (valaszto.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File valasztott = valaszto.getSelectedFile();
        if (valasztott == null || !valasztott.isDirectory()) {
            FoAblak.InfoPanel("Sikertelen - Válasszon létező mappát!");
            return;
        }
        kivalasztottMeglevoMappa = valasztott.getAbsoluteFile();
        mappaNevProgramozott = true;
        try {
            MappaNev.setText(kivalasztottMeglevoMappa.getName());
        } finally {
            mappaNevProgramozott = false;
        }
        MappaNev.setToolTipText(kivalasztottMeglevoMappa.getPath());
    }
    
    public void General_Lista() {
        General_lista.removeAllItems();
        List<Map<String, Object>> records = FoAblak.mysql.lekerAdatok(
            "general_kivitelezok",
            Arrays.asList("nev"),
            "ORDER BY nev ASC"
        );
        for (Map<String, Object> rec : records) {
            String munkanev = rec.get("nev").toString();
            if (!munkanev.equals("Nem generál munka")) {
                General_lista.addItem(munkanev);
            }
        }

        General_lista.setSelectedItem(General_lista.getItemCount()-1);
    }
    
    public void Kivalas() {
        KivalasBtn.setName("Beillesztés");
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/beill.png")));
        //Ablak vizsgálat
        FoAblak.mdIFrameLebegore(this, EredetiBorder);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    public void Beill() {
        KivalasBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kival.png")));
        AppTheme.makeInternalFrameFrameless(this);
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
    private javax.swing.JTextField EpuletNev;
    private javax.swing.JLabel EpuletTxt;
    private javax.swing.JCheckBox GeneralE;
    private javax.swing.JCheckBox GeneralE1;
    private javax.swing.JComboBox General_lista;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JTextField MappaNev;
    private javax.swing.JButton MeglevoMappaBtn;
    private javax.swing.JLabel MegrendeloTxt;
    private javax.swing.JTextField Megrendelo_nev;
    private javax.swing.JTextField MunkaCim;
    private javax.swing.JTextField MunkaNev;
    private javax.swing.JTextField Tavolsag;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JButton ujMunkaBtn;
    // End of variables declaration//GEN-END:variables
}