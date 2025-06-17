package MunkaKezeles;

import FoSzal.KezeloFelulet;
import FoSzal.RendszerB;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;


import java.awt.Cursor;
import java.awt.Desktop;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JFileChooser;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import javax.swing.WindowConstants;
import javax.swing.border.Border;
import javax.swing.event.InternalFrameEvent;
import javax.swing.event.InternalFrameListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public class UjDokumentum extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(UjDokumentum.class.getName());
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
    String MunkaNev;
    String MunkaCim;
    String ujHely = "/";
    String GyokerMappa = "/";
    JFileChooser tallozasAb = new JFileChooser();
    String JelenlegiFajl = "";
    String JelenlegiFajlNev = "";
    private InternalFrameListener FrameListener;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    public UjDokumentum(KezeloFelulet ablak, String NevCim) 
    {
        initComponents();
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/22.png")));
        this.setLocation(50, 70);
        FoAblak = ablak;
        MunkaNev = NevCim.split(" /")[0];
        MunkaCim = NevCim.split(" /")[1].split("/")[0];
        MunkaNevCim.setText(NevCim);
        UjFajlPanel.setVisible(false);
        MentesBtn.setVisible(false);
        FajlElvetBtn.setVisible(false);
        MappaEll();
        
        FrameListener = new InternalFrameListener() {

            @Override
            public void internalFrameOpened(InternalFrameEvent e) {
            }

            @Override
            public void internalFrameClosing(InternalFrameEvent e) {
                FoAblak.InfoPanel("Hiba - Nem mentetted el a dokumentumot!");
            }

            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
            }

            @Override
            public void internalFrameIconified(InternalFrameEvent e) {
            }

            @Override
            public void internalFrameDeiconified(InternalFrameEvent e) {
            }

            @Override
            public void internalFrameActivated(InternalFrameEvent e) {
            }

            @Override
            public void internalFrameDeactivated(InternalFrameEvent e) {
            }
        };
        Beill();
    }

    public static String NevAlakit(String Nev) {
        return Nev == null ? null
            : Normalizer.normalize(Nev, Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
    
    public void MappaEll() {
        String dokumentumok = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat\\dokumentumok.vallalat";
        
        File adat_file = new File(dokumentumok);
        if (adat_file.exists() == false) {
            FoAblak.InfoPanel("Hiba - nincs beállított rendszer dokumentum mappa!");
            dispose();
        }
        else {
            try {
                StringBuilder text = new StringBuilder();
                Scanner scanner = new Scanner(new FileInputStream(dokumentumok), "UTF-8");
                try {
                    text.append(scanner.nextLine());
                    ujHely = text.toString();
                }
                finally{
                    scanner.close();
                }
            }
            catch (FileNotFoundException ex) {
                Logger.getLogger(RendszerB.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        if(!ujHely.equals("/")) {
            File Fotemp_mappa = new File(ujHely + "/" + MunkaNev.replaceAll(" ", "_") + " " + MunkaCim.replaceAll(" ", "_"));
            if (Fotemp_mappa.exists() == false) {
                Fotemp_mappa.mkdirs();
            }
            GyokerMappa = ujHely;
            ujHely = ujHely + "/" + MunkaNev.replaceAll(" ", "_") + " " + MunkaCim.replaceAll(" ", "_");
        }
    }
    
    /*public void FtpFeltolt(String FajlHely, String FajlNev) {
         String hostName = "193.91.69.195";
         String username = "borotakh";
         String password = "tP26C60slm";
         String location = FajlHely;
         FTPClient ftp = null;
 
         InputStream in = null;
         try {
             ftp = new FTPClient();
	     ftp.connect(hostName);
	     ftp.login(username, password);
 
	     ftp.setFileType(FTP.BINARY_FILE_TYPE);
             ftp.changeWorkingDirectory("public_html");
             ftp.changeWorkingDirectory("admin");
             ftp.changeWorkingDirectory("munkak");
             ftp.makeDirectory(NevAlakit(MunkaNev.replaceAll(" ", "_")) + " " + NevAlakit(MunkaCim.replaceAll(" ", "_")));
	     ftp.changeWorkingDirectory(NevAlakit(MunkaNev.replaceAll(" ", "_")) + " " + NevAlakit(MunkaCim.replaceAll(" ", "_")));
 
	     int reply = ftp.getReplyCode();
 
	     File f1 = new File(location);
	     in = new FileInputStream(f1);
             
	     ftp.storeFile(NevAlakit(FajlNev),in);
 
	     ftp.logout();
             ftp.disconnect();
	 } catch (Exception e) {
	    logger.log(Level.SEVERE, "Hiba történt", e);
	 }
    }*/

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        MunkaNevCim = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        hozzarendel = new javax.swing.JComboBox();
        UjFajlPanel = new javax.swing.JPanel();
        UjFajlBtn = new javax.swing.JButton();
        MentesBtn = new javax.swing.JButton();
        FajlElvetBtn = new javax.swing.JButton();
        Feltoltes = new javax.swing.JPanel();
        jLabel4 = new javax.swing.JLabel();
        AFajl = new javax.swing.JTextField();
        tallozas = new javax.swing.JButton();
        feltoltBtn = new javax.swing.JButton();
        DokTipus = new javax.swing.JComboBox();
        jLabel3 = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        KivalasBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Dokumentum hozzá rendelése");
        setName("AfaKulcs"); // NOI18N

        jLabel1.setText("Munka:");

        MunkaNevCim.setText("jLabel2");

        jLabel2.setText("Hozzá rendelés típusa:");

        hozzarendel.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Feltöltés", "Új dokumentum" }));
        hozzarendel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                hozzarendelActionPerformed(evt);
            }
        });

        UjFajlBtn.setText("Létrehozás");
        UjFajlBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjFajlBtnActionPerformed(evt);
            }
        });

        MentesBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Save.png"))); // NOI18N
        MentesBtn.setText("Fájl mentése");
        MentesBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MentesBtnActionPerformed(evt);
            }
        });

        FajlElvetBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kuka.png"))); // NOI18N
        FajlElvetBtn.setText("Fájl elvetése");
        FajlElvetBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FajlElvetBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout UjFajlPanelLayout = new javax.swing.GroupLayout(UjFajlPanel);
        UjFajlPanel.setLayout(UjFajlPanelLayout);
        UjFajlPanelLayout.setHorizontalGroup(
            UjFajlPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(UjFajlPanelLayout.createSequentialGroup()
                .addGap(75, 75, 75)
                .addGroup(UjFajlPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(UjFajlPanelLayout.createSequentialGroup()
                        .addComponent(UjFajlBtn)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(UjFajlPanelLayout.createSequentialGroup()
                        .addComponent(MentesBtn)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 33, Short.MAX_VALUE)
                        .addComponent(FajlElvetBtn)
                        .addGap(92, 92, 92))))
        );
        UjFajlPanelLayout.setVerticalGroup(
            UjFajlPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(UjFajlPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(UjFajlBtn)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(UjFajlPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(MentesBtn)
                    .addComponent(FajlElvetBtn, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(15, Short.MAX_VALUE))
        );

        jLabel4.setText("A fájl:");

        tallozas.setText("Tallózás..");
        tallozas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                tallozasActionPerformed(evt);
            }
        });

        feltoltBtn.setText("Feltöltés");
        feltoltBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                feltoltBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout FeltoltesLayout = new javax.swing.GroupLayout(Feltoltes);
        Feltoltes.setLayout(FeltoltesLayout);
        FeltoltesLayout.setHorizontalGroup(
            FeltoltesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(FeltoltesLayout.createSequentialGroup()
                .addContainerGap(89, Short.MAX_VALUE)
                .addGroup(FeltoltesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(feltoltBtn)
                    .addComponent(tallozas)
                    .addGroup(FeltoltesLayout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(AFajl, javax.swing.GroupLayout.PREFERRED_SIZE, 276, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(48, 48, 48))
        );
        FeltoltesLayout.setVerticalGroup(
            FeltoltesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(FeltoltesLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(FeltoltesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(AFajl, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(tallozas)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(feltoltBtn)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        DokTipus.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Árajánlat", "Tervrajz", "Felmérési napló", "Kivitelezői nyilatkozat", "Teljesítési igazolás", "Egyéb" }));

        jLabel3.setText("Dokumentum típusa:");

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
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Delivery.png"))); // NOI18N
        Text2.setText("Dokumentum létrehozás");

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
                        .addComponent(Text2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jSeparator1))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jLabel2)
                                    .addComponent(jLabel1)
                                    .addComponent(jLabel3))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(MunkaNevCim)
                                    .addComponent(hozzarendel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(DokTipus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(Feltoltes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(UjFajlPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 79, Short.MAX_VALUE))))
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
                    .addComponent(jLabel1)
                    .addComponent(MunkaNevCim))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(hozzarendel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(DokTipus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Feltoltes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(UjFajlPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void tallozasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tallozasActionPerformed
        tallozasAb.setDialogTitle("Tallózás");
        tallozasAb.setCurrentDirectory(new java.io.File("."));
        tallozasAb.setAcceptAllFileFilterUsed(false);
        tallozasAb.showOpenDialog(null);
        File F = tallozasAb.getSelectedFile();
        if(F != null) {
            String Fajl = F.getAbsolutePath();
            AFajl.setText(Fajl);
        }
    }//GEN-LAST:event_tallozasActionPerformed

    private void hozzarendelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_hozzarendelActionPerformed
        if(hozzarendel.getSelectedIndex() == 0) {
            UjFajlPanel.setVisible(false);
            Feltoltes.setVisible(true);
            DokTipus.removeAllItems();
            DokTipus.addItem("Árajánlat");
            DokTipus.addItem("Tervrajz");
            DokTipus.addItem("Felmérési napló");
            DokTipus.addItem("Kivitelezői nyilatkozat");
            DokTipus.addItem("Teljesítési igazolás");
            DokTipus.addItem("Egyéb");
        }
        else {
            Feltoltes.setVisible(false);
            UjFajlPanel.setVisible(true);
            DokTipus.removeItemAt(1);
            DokTipus.removeItemAt(4);
        }
    }//GEN-LAST:event_hozzarendelActionPerformed

    private void UjFajlBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjFajlBtnActionPerformed
        File f2 = null;
        String FajlNev = "";
        if(DokTipus.getSelectedIndex() == 0) {
            try{
                String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+MunkaNev+"' AND munkacime='"+MunkaCim+"'");
                FajlNev = DokTipus.getSelectedItem().toString() + "("+ FoAblak.mysql.LekerSzam("dokumentumok", "WHERE tipus='0' AND munka='"+munkaId+"'") +")"+".doc";

                File f1 = new File(GyokerMappa+"/Minták/Árajánlat.doc");
                f2 = new File(ujHely+"/"+FajlNev);
                InputStream in = new FileInputStream(f1);
                
                OutputStream out = new FileOutputStream(f2);
                
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0){
                    out.write(buf, 0, len);
                }
                in.close();
                out.close();
                Desktop.getDesktop().open(new File(ujHely+"/"+FajlNev));
            }
            catch(FileNotFoundException ex){
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            catch(IOException e){
                logger.log(Level.SEVERE, "Hiba történt", e);
            }
        }
        else if(DokTipus.getSelectedIndex() == 1) {
            //Felmérési napló
            try{
                String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+MunkaNev+"' AND munkacime='"+MunkaCim+"'");
                FajlNev = DokTipus.getSelectedItem().toString() + "("+ FoAblak.mysql.LekerSzam("dokumentumok", "WHERE tipus='2' AND munka='"+munkaId+"'") +")"+".xls";
                File f1 = new File(GyokerMappa+"/Minták/Felmérési_napló.xls");
                f2 = new File(ujHely+"/"+FajlNev);
                InputStream in = new FileInputStream(f1);
                
                OutputStream out = new FileOutputStream(f2);
                
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0){
                    out.write(buf, 0, len);
                }
                in.close();
                out.close();
                Desktop.getDesktop().open(new File(ujHely+"/"+FajlNev));
            }
            catch(FileNotFoundException ex){
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            catch(IOException e){
                logger.log(Level.SEVERE, "Hiba történt", e);
            }
        }
        else if(DokTipus.getSelectedIndex() == 2) {
            //Kivitelezői nyilatkozat
            try{
                String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+MunkaNev+"' AND munkacime='"+MunkaCim+"'");
                FajlNev = DokTipus.getSelectedItem().toString() + "("+ FoAblak.mysql.LekerSzam("dokumentumok", "WHERE tipus='3' AND munka='"+munkaId+"'") +")"+".doc";
                File f1 = new File(GyokerMappa+"/Minták/Kivitelezői_nyilatkozat.doc");
                f2 = new File(ujHely+"/"+FajlNev);
                InputStream in = new FileInputStream(f1);
                
                OutputStream out = new FileOutputStream(f2);
                
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0){
                    out.write(buf, 0, len);
                }
                in.close();
                out.close();
                Desktop.getDesktop().open(new File(ujHely+"/"+FajlNev));
            }
            catch(FileNotFoundException ex){
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            catch(IOException e){
                logger.log(Level.SEVERE, "Hiba történt", e);
            }
        }
        else if(DokTipus.getSelectedIndex() == 3) {
            //Teljesítési igazolás
            try{
                String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+MunkaNev+"' AND munkacime='"+MunkaCim+"'");
                FajlNev = DokTipus.getSelectedItem().toString() + "("+ FoAblak.mysql.LekerSzam("dokumentumok", "WHERE tipus='4' AND munka='"+munkaId+"'") +")"+".doc";
                File f1 = new File(GyokerMappa+"/Minták/Teljesítési_igazolás.doc");
                f2 = new File(ujHely+"/"+FajlNev);
                InputStream in = new FileInputStream(f1);
                
                OutputStream out = new FileOutputStream(f2);
                
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0){
                    out.write(buf, 0, len);
                }
                in.close();
                out.close();
                Desktop.getDesktop().open(new File(ujHely+"/"+FajlNev));
            }
            catch(FileNotFoundException ex){
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            catch(IOException e){
                logger.log(Level.SEVERE, "Hiba történt", e);
            }
        }
        else {
            //nem lehet fájlt létrehozni hiba üzi
        }
        hozzarendel.setEnabled(false);
        DokTipus.setEnabled(false);
        JelenlegiFajl = f2.getPath();
        logger.info(JelenlegiFajl);
        this.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        this.addInternalFrameListener(FrameListener);
        JelenlegiFajlNev = FajlNev;
        UjFajlBtn.setVisible(false);
        MentesBtn.setVisible(true);
        FajlElvetBtn.setVisible(true);
    }//GEN-LAST:event_UjFajlBtnActionPerformed

    private void feltoltBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_feltoltBtnActionPerformed
        String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+MunkaNev+"' AND munkacime='"+MunkaCim+"'");
        String FajlNev = DokTipus.getSelectedItem().toString() + "("+ FoAblak.mysql.LekerSzam("dokumentumok", "WHERE tipus='"+DokTipus.getSelectedIndex()+"' AND munka='"+munkaId+"'") +")"+"."+(AFajl.getText().split("\\.")[AFajl.getText().split("\\.").length-1]);
        if(DokTipus.getSelectedIndex() == 5) {
            FajlNev = tallozasAb.getSelectedFile().getName();
        }
        if(ujHely.equals("/")) {
            FoAblak.InfoPanel("Sikertelen - Nincs kiválasztott dok. hely!");
        }
        else {
            try{
                File f1 = new File(AFajl.getText());
                File f2 = new File(ujHely+"/"+FajlNev);
                InputStream in = new FileInputStream(f1);
                
                OutputStream out = new FileOutputStream(f2);
                
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0){
                    out.write(buf, 0, len);
                }
                in.close();
                out.close();
                FoAblak.mysql.UjDokumentum(FajlNev,DokTipus.getSelectedIndex(),munkaId);
                FoAblak.AblakFrissit("MunkaAdatlap",2);
                FoAblak.InfoPanel("Siker - Fájl feltöltve!");
                //FtpFeltolt(ujHely+"/"+FajlNev, FajlNev);
            }
            catch(FileNotFoundException ex){
                logger.log(Level.SEVERE, "Hiba történt", ex);
            }
            catch(IOException e){
                logger.log(Level.SEVERE, "Hiba történt", e);
            }
        }
    }//GEN-LAST:event_feltoltBtnActionPerformed

    private void MentesBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MentesBtnActionPerformed
        String munkaId = FoAblak.mysql.Leker("munkak", "id", "WHERE munkanev='"+MunkaNev+"' AND munkacime='"+MunkaCim+"'");
        UjFajlBtn.setVisible(true);
        MentesBtn.setVisible(false);
        FajlElvetBtn.setVisible(false);
        hozzarendel.setEnabled(true);
        DokTipus.setEnabled(true);
        FoAblak.InfoPanel("Siker - Fájl elmentve!");
        this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        this.removeInternalFrameListener(FrameListener);
        int szama = DokTipus.getSelectedIndex();
        if(szama > 0) {
            szama++;
        }
        FoAblak.mysql.UjDokumentum(JelenlegiFajlNev,szama,munkaId);
        FoAblak.AblakFrissit("MunkaAdatlap",2);
        
        //FtpFeltolt(JelenlegiFajl, JelenlegiFajlNev);
    }//GEN-LAST:event_MentesBtnActionPerformed

    private void FajlElvetBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlElvetBtnActionPerformed
        UjFajlBtn.setVisible(true);
        MentesBtn.setVisible(false);
        FajlElvetBtn.setVisible(false);
        hozzarendel.setEnabled(true);
        DokTipus.setEnabled(true);
        File f1 = new File(JelenlegiFajl);
        f1.delete();
        FoAblak.InfoPanel("Siker - Fájl elvetve!");
        this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        this.removeInternalFrameListener(FrameListener);
    }//GEN-LAST:event_FajlElvetBtnActionPerformed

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
    private javax.swing.JTextField AFajl;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JComboBox DokTipus;
    private javax.swing.JButton FajlElvetBtn;
    private javax.swing.JPanel Feltoltes;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JButton MentesBtn;
    private javax.swing.JLabel MunkaNevCim;
    private javax.swing.JLabel Text2;
    private javax.swing.JButton UjFajlBtn;
    private javax.swing.JPanel UjFajlPanel;
    private javax.swing.JButton feltoltBtn;
    private javax.swing.JComboBox hozzarendel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JButton tallozas;
    // End of variables declaration//GEN-END:variables
}
