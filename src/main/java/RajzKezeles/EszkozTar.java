package RajzKezeles;

import FoSzal.KezeloFelulet;
import RajzKezeles.Tervezo;
import RajzKezeles.TervRajz;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Color;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.beans.PropertyVetoException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Vector;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class EszkozTar extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(EszkozTar.class.getName());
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
    Tervezo AlAblak;
    Vector columnNames = new Vector();
    
    public EszkozTar(KezeloFelulet foAblak, Tervezo kisAblak) {
        FoAblak = foAblak;
        AlAblak = kisAblak;
        
        columnNames.add("Ssz");
        columnNames.add("Tétel megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Szín");
        columnNames.add("Mutat");
        initComponents();
        Indito();
        
        this.setLocation(200, 100);
        EszkozokLeker();
    }
    
    public void EszkozokLeker() {
        DefaultMutableTreeNode eszkozokNode = new DefaultMutableTreeNode("Eszközök");

        // Lekérjük az eszkozkategoriák adatait (nev, id) rendezve pozicio szerint
        List<String> katOszlopok = Arrays.asList("nev", "id");
        String katFeltetel = "ORDER BY pozicio ASC";
        List<Map<String, Object>> kategoriak = FoAblak.mysql.lekerAdatok("eszkozkategoriak", katOszlopok, katFeltetel);

        for (Map<String, Object> katRow : kategoriak) {
            String kat_nev = String.valueOf(katRow.get("nev"));
            // String kat_id = String.valueOf(katRow.get("id")); // ha szükséges
            DefaultMutableTreeNode kategoriaNode = new DefaultMutableTreeNode(kat_nev);
            eszkozokNode.add(kategoriaNode);

            // Lekérjük az adott kategóriához tartozó eszközök (csak a nev oszlopot), rendezve név szerint
            List<String> eszOszlopok = Arrays.asList("nev");
            String eszFeltetel = "WHERE kategoria='" + kat_nev + "' ORDER BY nev ASC";
            List<Map<String, Object>> eszkozokData = FoAblak.mysql.lekerAdatok("eszkozok", eszOszlopok, eszFeltetel);

            String elozo = "";
            for (Map<String, Object> eszRow : eszkozokData) {
                String termek_nev = String.valueOf(eszRow.get("nev"));
                if (!elozo.equals(termek_nev)) {
                    DefaultMutableTreeNode termekNode = new DefaultMutableTreeNode(termek_nev);
                    kategoriaNode.add(termekNode);
                    elozo = termek_nev;
                }
            }
        }

        DefaultTreeModel defaultTreeModel = new DefaultTreeModel( eszkozokNode );
        Eszkozok.setModel(defaultTreeModel);
    }
    
    public void Beill() {
        EredetiUI =  (BasicInternalFrameUI) this.getUI(); 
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
    
    public void AblakFrissit() {
        DefaultMutableTreeNode root = (DefaultMutableTreeNode) Eszkozok.getModel().getRoot();
        root.removeAllChildren();
        ((DefaultTreeModel) Eszkozok.getModel()).reload();
        EszkozokLeker();
        /*if(Tipus == 1) {
            for (int i = MunkaLista.size() - 1; i >= 0; i--) {
                MunkaLista.remove(i);
            }
            MunkaListaLeker();
        }*/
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
        jScrollPane2 = new javax.swing.JScrollPane();
        Eszkozok = new javax.swing.JTree();
        magassagpanel = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        Bm = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();

        FajlKivalasztas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                FajlKivalasztasActionPerformed(evt);
            }
        });

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Táblázat");
        setAlignmentX(100.0F);
        setAlignmentY(100.0F);
        setName("RajzOlvasoTabla"); // NOI18N

        Eszkozok.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                EszkozokMouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(Eszkozok);

        jLabel3.setText("Magasság:");

        Bm.setText("300");
        Bm.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                BmKeyReleased(evt);
            }
        });

        jLabel6.setText("cm");

        javax.swing.GroupLayout magassagpanelLayout = new javax.swing.GroupLayout(magassagpanel);
        magassagpanel.setLayout(magassagpanelLayout);
        magassagpanelLayout.setHorizontalGroup(
            magassagpanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(magassagpanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Bm, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel6)
                .addContainerGap(200, Short.MAX_VALUE))
        );
        magassagpanelLayout.setVerticalGroup(
            magassagpanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(magassagpanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(magassagpanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, 25, Short.MAX_VALUE)
                    .addComponent(Bm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel6))
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 331, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(magassagpanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 204, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(magassagpanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        getAccessibleContext().setAccessibleName("RajzOlvasoTabla");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    
    private void FajlKivalasztasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlKivalasztasActionPerformed
        
    }//GEN-LAST:event_FajlKivalasztasActionPerformed

    private void EszkozokMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_EszkozokMouseClicked
        if (evt.getClickCount() == 2) { // Dupla kattintás
                    TreePath selectedPath = Eszkozok.getSelectionPath();
                    if (selectedPath != null) {
                        DefaultMutableTreeNode selectedNode = 
                            (DefaultMutableTreeNode) selectedPath.getLastPathComponent();
                        String eszkozNev = selectedNode.getUserObject().toString();
                        AlAblak.EszkozNev = eszkozNev;
                        if(FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='"+eszkozNev+"'") > 0) {
                                AlAblak.Txt.setText("Kérlek jelöld ki az első pontot.");
                                magassagpanel.setVisible(false);
                                if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Egyenes - Magassággal")) {
                                    magassagpanel.setVisible(true);
                                    AlAblak.allapot = 5;
                                }
                                else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Egyenes")) {
                                    //magassagpanel.setVisible(true);
                                    AlAblak.allapot = 12;
                                }
                                else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Téglalap")) {
                                    AlAblak.allapot = 6;
                                }
                                else if(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+eszkozNev+"'").equals("Ikon")) {
                                    AlAblak.allapot = 7;
                                    ((TervRajz) AlAblak.TervRajzLabel).folyamatos = 3;
                                    ((TervRajz) AlAblak.TervRajzLabel).icon = new ImageIcon("g:\\valalatadatbazis2~subversion\\RaktarRendszer\\src\\Kepek\\Villamos_icon\\"+FoAblak.mysql.Leker("eszkozok", "ikon", "WHERE nev='"+eszkozNev+"'")+".png");;
                                }

                                this.hide();
                                /*if(AlAblak.Tabla == null) {
                                    AlAblak.Tabla = new RajzAlAblakTabla(FoAblak, AlAblak);
                                    AlAblak.Tabla.show();
                                }*/

                                //AlAblak.DolgozoTetel = AlAblak.Tabla.Tabla.getModel().getRowCount();
                                Random rand = new Random();

                                int  szam = rand.nextInt(((TervRajz) AlAblak.TervRajzLabel).Szinek.size());
                                AlAblak.DolgozoSzin = Color.BLACK;
                                AlAblak.DolgozoSzinN = "Fekete";
                                //model.addRow(new Object[]{AlAblak.Tabla.Tabla.getModel().getRowCount()+1, kivalaszt.getSelectedItem(), "0", ((TervRajz) AlAblak.TervRajzLabel).SzinekN.get(szam), true});
                                //AlAblak.Tabla.UjSor((AlAblak.Tabla.Tabla.getModel().getRowCount()+1) + "", kivalaszt.getSelectedItem().toString(), "0", ((TervRajz) AlAblak.TervRajzLabel).SzinekN.get(szam), true);


                                /*((TervRajz) AlAblak.TervRajzLabel).Szinek.remove(szam);
                                ((TervRajz) AlAblak.TervRajzLabel).SzinekN.remove(szam);*/
                                /*AlAblak.Plusz1.setVisible(true);
                                AlAblak.Minusz.setVisible(true);*/
                        }
                    }
                }
    }//GEN-LAST:event_EszkozokMouseClicked

    private void BmKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BmKeyReleased
        // TODO add your handling code here:
    }//GEN-LAST:event_BmKeyReleased
    
    public void Kivalas() {
        //Ablak vizsgálat
        FoAblak.TartalomTerulet.add(this, javax.swing.JLayeredPane.DEFAULT_LAYER, 0);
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
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    public javax.swing.JTextField Bm;
    public javax.swing.JTree Eszkozok;
    private javax.swing.JFileChooser FajlKivalasztas;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    public javax.swing.JLabel jLabel3;
    public javax.swing.JLabel jLabel6;
    private javax.swing.JScrollPane jScrollPane2;
    public javax.swing.JPanel magassagpanel;
    // End of variables declaration//GEN-END:variables

}