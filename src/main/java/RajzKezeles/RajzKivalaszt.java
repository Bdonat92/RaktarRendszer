package RajzKezeles;

import FoSzal.KezeloFelulet;
import FoSzal.RendszerB;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.filechooser.FileSystemView;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBufferedFile;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import ui.theme.AppTheme;

public class RajzKivalaszt extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RajzKivalaszt.class.getName());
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
    File File;
    int Tipus = 0;
    String MunkaId = "";
    String ujHely = "";
    String KivalMunka = "";
    public RajzKivalaszt(KezeloFelulet foAblak, int tipus, String id) {
        FoAblak = foAblak;
        initComponents();
        AppTheme.styleFrameTree(this);
        Indito();
        MunkaId = id;
        Tipus = tipus;
        if(tipus == 2) {
            jLabel4.setText("Ehhez a munkához nem tartozik még alaprajz, töltsd fel.");
            kivalaszt.setVisible(false);
        }
        if (tipus == 3) {
            jLabel4.setText("Külső fájl megtekintése — nem kerül automatikusan munkához mentésre.");
        }
        MappaEll();
    }

    /** Behúzott / külső fájl útvonala a Megnyitás előtt (abszolút elérési út). */
    public void setTervrajzUtvonal(String absPath) {
        if (absPath != null && !absPath.isEmpty()) {
            FajlUrl.setText(absPath);
        }
    }

    /** Ugyanaz, mint a Megnyitás gomb: PDF → kép, majd Tervező (Tipus 2: munkához, Tipus 3: csak nézet). */
    public void megnyitasBehuzottFajllal() {
        jButton1ActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "behuzas"));
    }
    
    public void MappaEll() {
        String dokumentumok = System.getProperty("user.home") + "\\Local Settings\\Application Data\\Vallalat\\dokumentumok.vallalat";
        
        File adat_file = new File(dokumentumok);
        if (adat_file.exists() == false && Tipus == 2) {
            FoAblak.InfoPanel("Hiba - Nincs beállított dokumentum hely!");
            //TablazatTart.setSelectedIndex(0);
            this.hide();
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
        if ((ujHely == null || ujHely.isEmpty()) && Tipus == 3) {
            ujHely = System.getProperty("java.io.tmpdir");
            if (!ujHely.endsWith(File.separator)) {
                ujHely = ujHely + File.separator;
            }
        }
    }
    
    public void Beill() {
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        //Termekek.setBorder(eredeti);
        //Termekek.add(titlePane);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        FoAblak.repaint();
    }
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png")));
        Beill();
        Kivalas();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        Gk1 = new javax.swing.ButtonGroup();
        FajlKivalasztas = new javax.swing.JFileChooser();
        jLabel8 = new javax.swing.JLabel();
        kivalaszt = new javax.swing.JComboBox<>();
        jLabel4 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        Belmagassag = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        FajlUrl = new javax.swing.JTextField();
        jButton2 = new javax.swing.JButton();

        FajlKivalasztas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FajlKivalasztasActionPerformed(evt);
            }
        });

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Kiválasztás");
        setAlignmentX(100.0F);
        setAlignmentY(100.0F);
        setName("ArajanlatIras"); // NOI18N

        kivalaszt.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Általános mérések", "Anyag kalkuláció", "Árajánlat írás" }));
        kivalaszt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                kivalasztActionPerformed(evt);
            }
        });

        jLabel4.setText("Rajz olvasás célja:");

        jButton1.setText("Megnyitás");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        jLabel5.setText("Tervrajz:");

        jButton2.setText("Kiválasztás");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout BelmagassagLayout = new javax.swing.GroupLayout(Belmagassag);
        Belmagassag.setLayout(BelmagassagLayout);
        BelmagassagLayout.setHorizontalGroup(
            BelmagassagLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(BelmagassagLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(FajlUrl, javax.swing.GroupLayout.PREFERRED_SIZE, 251, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton2)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        BelmagassagLayout.setVerticalGroup(
            BelmagassagLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(BelmagassagLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(BelmagassagLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(FajlUrl, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButton2))
                .addContainerGap(14, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap(379, Short.MAX_VALUE)
                .addComponent(jLabel8)
                .addGap(101, 101, 101))
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addGap(18, 18, 18)
                        .addComponent(kivalaszt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 241, Short.MAX_VALUE))
                    .addComponent(Belmagassag, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addGap(156, 156, 156)
                .addComponent(jButton1)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(kivalaszt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Belmagassag, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jButton1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 90, Short.MAX_VALUE)
                .addComponent(jLabel8))
        );

        getAccessibleContext().setAccessibleName("RajzKivalaszt");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void kivalasztActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_kivalasztActionPerformed
        if(kivalaszt.getSelectedIndex() == 0) {
            Belmagassag.setVisible(true);
        }
        else if(kivalaszt.getSelectedIndex() == 1) {
            Belmagassag.setVisible(true);
        }
        else if(kivalaszt.getSelectedIndex() == 2) {
            Belmagassag.setVisible(false);
        }
    }//GEN-LAST:event_kivalasztActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        String eleres = FajlUrl.getText();
        if(getExtension(eleres).equals("pdf")) {
           eleres = PDFKeppe();
           if (eleres == null || eleres.isEmpty()) {
               FoAblak.InfoPanel("Hiba a PDF beolvasás közben.");
               return;
           }
        }
        Image image = (Toolkit.getDefaultToolkit().getImage(eleres));
        ImageIcon icon = new ImageIcon(image); 
        
        if(Tipus == 2) {
            this.hide();
            File source = new File(eleres);
            String Munka_mappa = FoAblak.mysql.Leker("munkak", "mappa_nev", "WHERE id='"+MunkaId+"'");
            String General_nev = FoAblak.mysql.Leker("general_kivitelezok", "mappa_nev", "WHERE id='"+FoAblak.mysql.Leker("munkak", "general", "WHERE id='"+MunkaId+"'")+"'");
            File dest = new File(ujHely + "Elnyert_munkák/" + General_nev + "/" + Munka_mappa + "/alaprajz." + getExtension(eleres));
            InputStream is = null;
            OutputStream os = null;
            try {
                is = new FileInputStream(source);
                os = new FileOutputStream(dest);
                
                byte[] buffer = new byte[1024];
                int length;
                while ((length = is.read(buffer)) > 0) {
                    os.write(buffer, 0, length);
                }
            }
            catch (FileNotFoundException ex) {
                    Logger.getLogger(RajzKivalaszt.class.getName()).log(Level.SEVERE, null, ex);
                }
            catch (IOException ex) {
                    Logger.getLogger(RajzKivalaszt.class.getName()).log(Level.SEVERE, null, ex);
                }
            finally {
                try {
                    is.close();
                    os.close();
                } catch (IOException ex) {
                    Logger.getLogger(RajzKivalaszt.class.getName()).log(Level.SEVERE, null, ex);
                }
                
            }
            //FoAblak.mysql.AdatAtir("munkak", "alaprajz", "alaprajz."+getExtension(eleres), "WHERE id='"+MunkaId+"'");
            FoAblak.mysql.UjAlaprajz(MunkaId, "alaprajz", "alaprajz."+getExtension(eleres));
            String Rajzid = FoAblak.mysql.Leker("rajzok", "id", "WHERE munkaid='"+MunkaId+"' AND alaprajz='"+"alaprajz."+getExtension(eleres)+"'");
            Tervezo RajzOlvaso = new Tervezo(FoAblak, icon, MunkaId, Rajzid, dest.getAbsolutePath());
            RajzOlvaso.show();
            RajzOlvaso.OlvasTipus = kivalaszt.getSelectedIndex();
        } else if (Tipus == 3) {
            this.hide();
            Tervezo RajzOlvaso = new Tervezo(FoAblak, icon, "", "", new File(eleres).getAbsolutePath());
            RajzOlvaso.show();
            RajzOlvaso.OlvasTipus = kivalaszt.getSelectedIndex();
        }
    }//GEN-LAST:event_jButton1ActionPerformed

    public static String getExtension(String filename) {
        if (filename == null) {
            return null;
        }
        int extensionPos = filename.lastIndexOf('.');
        int lastUnixPos = filename.lastIndexOf('/');
        int lastWindowsPos = filename.lastIndexOf('\\');
        int lastSeparator = Math.max(lastUnixPos, lastWindowsPos);

        int index = lastSeparator > extensionPos ? -1 : extensionPos;
        if (index == -1) {
            return "";
        } else {
            return filename.substring(index + 1);
        }
    }
    
    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        File alapertelmezett = new File("H:/");
        FajlKivalasztas.setCurrentDirectory(alapertelmezett);
        int returnVal = FajlKivalasztas.showOpenDialog(FoAblak);
 
            if (returnVal == JFileChooser.APPROVE_OPTION) {
                File = FajlKivalasztas.getSelectedFile();
                FajlUrl.setText(File.getPath());
            } 
    }//GEN-LAST:event_jButton2ActionPerformed

    private void FajlKivalasztasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlKivalasztasActionPerformed
        
    }//GEN-LAST:event_FajlKivalasztasActionPerformed

    private static final float PDF_RENDER_DPI = 180f;
    
    public String PDFKeppe() {
        String sourceDir = FajlUrl.getText(); // PDF fájl elérési útvonala
        String fileName = null;
        String root = (ujHely != null && !ujHely.isEmpty())
                ? ujHely
                : System.getProperty("java.io.tmpdir") + File.separator;
        if (!root.endsWith("/") && !root.endsWith("\\")) {
            root = root + File.separator;
        }
        String destinationDir = root + "Temp/PDFKeppe/"; // A képek célmappája

        File sourceFile = new File(sourceDir);
        File destinationFile = new File(destinationDir);
        
        // Ha nem létezik a célmappa, akkor létrehozzuk
        if (!destinationFile.exists()) {
            destinationFile.mkdir();
            logger.info("Folder Created -> " + destinationFile.getAbsolutePath());
        }

        // Ha létezik a PDF fájl
        if (sourceFile.exists()) {
            try (PDDocument document = Loader.loadPDF(new RandomAccessReadBufferedFile(sourceFile))) {
                logger.info("Images copied to Folder: " + destinationFile.getName());

                if (document.getNumberOfPages() == 0) {
                    logger.warning("A PDF nem tartalmaz oldalakat: " + sourceFile.getAbsolutePath());
                    return null;
                }
                
                // Csak az első oldalt rendereljük, mert ezt használja a rajz alapképként.
                PDFRenderer pdfRenderer = new PDFRenderer(document);
                BufferedImage bim = pdfRenderer.renderImageWithDPI(0, PDF_RENDER_DPI, ImageType.RGB);
                fileName = destinationDir + "page_1.png";
                ImageIO.write(bim, "png", new File(fileName));
                logger.info("Image Created -> " + fileName);
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Hiba a PDF képpé alakítás közben", e);
            }
        } else {
            logger.warning("File not found -> " + sourceFile.getAbsolutePath());
        }

        return fileName; // Visszaadja a képek mappáját
    }

    
    public void Kivalas() {
        //Ablak vizsgálat
        FoAblak.mdIFrameLebegore(this, EredetiBorder, Integer.valueOf(0));
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
        }
        this.setSize(this.getPreferredSize().width, this.getPreferredSize().height);
        FoAblak.repaint();
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel Belmagassag;
    private javax.swing.JFileChooser FajlKivalasztas;
    private javax.swing.JTextField FajlUrl;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JComboBox<String> kivalaszt;
    // End of variables declaration//GEN-END:variables
}
