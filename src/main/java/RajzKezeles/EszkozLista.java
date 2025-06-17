package RajzKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import MunkaKezeles.UjBeszallito;
import TermekKezeles.TermekLista;
import TermekKezeles.UjFoKategoria;
import TermekKezeles.UjTermek;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.KeyEvent;
import java.beans.PropertyVetoException;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

public class EszkozLista extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(EszkozLista.class.getName());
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
    List TermekLista;
    DefaultMutableTreeNode termekek;
    DefaultTreeModel defaultTreeModel;
    String BeszIdFeltet;
    String KatIdFeltet = "id!='0'";
    String TermekIdFeltet = "id!='0'";
    int frissit = 0;
    Border EredetiBorder = null;
    BasicInternalFrameUI EredetiUI = null;
    
    
    public EszkozLista(KezeloFelulet foAblak) {
        FoAblak = foAblak;
        TermekLista = new ArrayList();  
        initComponents();
        //add(Panel);
        
        repaint();
        revalidate();
        Funkciok.TermekListaLeker(FoAblak,AnyagokTabla,"0",0, null);
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/clipboard_text.png")));
        this.setLocation(100, 30);
        KivalasBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        
        KatFa.addTreeSelectionListener(new TreeSelectionListener() {

            public void valueChanged(TreeSelectionEvent e) {
                logger.info("\r\n Lefut "+frissit+"\r\n");
                if(frissit == 1) {
                    frissit = 0;
                }
                else if(KatFa.getSelectionPaths() != null) {
                    TreePath[] kivalasztott = KatFa.getSelectionPaths();
                    String[] SzetBont = kivalasztott[0].toString().substring(1, kivalasztott[0].toString().length()-1).split(", ");
                    if(SzetBont.length == 1) {
                        KatIdFeltet = "id!='0'";
                        TermekIdFeltet = "id!='0'";
                        logger.info("\r\n Lefut egy\r\n");
                    }
                    else if(SzetBont.length == 2) {
                        String KatId = FoAblak.mysql.Leker("eszkozkategoriak", "id", "WHERE nev='"+SzetBont[1]+"'");
                        KatIdFeltet = "kategoria='"+KatId+"'";
                        TermekIdFeltet = "id!='0'";
                        logger.info("\r\n Lefut k\r\n");
                    }
                    else if(SzetBont.length == 3) {
                        String KatId = FoAblak.mysql.Leker("eszkozkategoriak", "id", "WHERE nev='"+SzetBont[1]+"'");
                        logger.info("Katid: " + SzetBont[1]);
                        logger.info("\r\n Lefut h\r\n");
                        KatIdFeltet = "kategoria='"+KatId+"'";

                        TermekIdFeltet = "nev='"+SzetBont[2]+"'";
                    }
                }
            }
        });
        //EgysegHozzaRendel();
        Beill();
        leirasPanel.setVisible(false);
    }
    
    public void AblakFrissit(int Tipus) {
        if(Tipus == 2) {
            frissit = 1;
            Funkciok.TermekListaLeker(FoAblak,AnyagokTabla,"0",0, null);
        }
        
    }
   
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane2 = new javax.swing.JScrollPane();
        KatFa = new javax.swing.JTree(defaultTreeModel);
        UjKatBtn = new javax.swing.JButton();
        UjTermekBtn = new javax.swing.JButton();
        UjSzallBtn = new javax.swing.JButton();
        leirasPanel = new javax.swing.JPanel();
        Text3 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jSeparator3 = new javax.swing.JSeparator();
        jLabel5 = new javax.swing.JLabel();
        nev = new javax.swing.JLabel();
        kategoria = new javax.swing.JLabel();
        tipus = new javax.swing.JLabel();
        ikon = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        AnyagokTabla = new javax.swing.JTable();
        KivalasBtn = new javax.swing.JLabel();
        BezarBtn = new javax.swing.JLabel();
        Text2 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Eszközök listája");
        setMinimumSize(new java.awt.Dimension(600, 368));
        setName("TermekLista"); // NOI18N

        KatFa.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                KatFaMouseClicked(evt);
            }
        });
        KatFa.addTreeSelectionListener(new javax.swing.event.TreeSelectionListener() {
            public void valueChanged(javax.swing.event.TreeSelectionEvent evt) {
                KatFaValueChanged(evt);
            }
        });
        jScrollPane2.setViewportView(KatFa);

        UjKatBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjKatBtn.setText("Új kategória");
        UjKatBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjKatBtnActionPerformed(evt);
            }
        });

        UjTermekBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjTermekBtn.setText("Új eszköz");
        UjTermekBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjTermekBtnActionPerformed(evt);
            }
        });

        UjSzallBtn.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/03.png"))); // NOI18N
        UjSzallBtn.setText("Új beszállító");
        UjSzallBtn.setActionCommand("+ Új beszállító");
        UjSzallBtn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                UjSzallBtnActionPerformed(evt);
            }
        });

        Text3.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Text3.setForeground(new java.awt.Color(51, 51, 51));
        Text3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/16.png"))); // NOI18N
        Text3.setText("Leírás");

        jLabel1.setText("Eszköz neve:");

        jLabel2.setText("Eszköz kategória:");

        jLabel3.setText("Típus:");

        jLabel4.setText("Ikon:");

        jButton1.setText("Szerkesztés");

        jButton2.setText("Törlés");

        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Application.png"))); // NOI18N
        jLabel5.setText("Hozzárendelt anyagok");

        nev.setText("jLabel6");

        kategoria.setText("jLabel7");

        tipus.setText("jLabel8");

        ikon.setText("Ikon");

        AnyagokTabla.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Anyag megnevezés", "Egység", "Szükséges mennyiség"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(AnyagokTabla);

        javax.swing.GroupLayout leirasPanelLayout = new javax.swing.GroupLayout(leirasPanel);
        leirasPanel.setLayout(leirasPanelLayout);
        leirasPanelLayout.setHorizontalGroup(
            leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(leirasPanelLayout.createSequentialGroup()
                .addComponent(Text3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator2))
            .addGroup(leirasPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addComponent(jLabel4)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(ikon)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(leirasPanelLayout.createSequentialGroup()
                                .addComponent(jLabel1)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(nev))
                            .addGroup(leirasPanelLayout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(kategoria))
                            .addGroup(leirasPanelLayout.createSequentialGroup()
                                .addComponent(jLabel3)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(tipus)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jButton1)
                            .addComponent(jButton2, javax.swing.GroupLayout.Alignment.TRAILING)))
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addComponent(jLabel5)
                        .addGap(190, 190, 190)
                        .addComponent(jSeparator3))
                    .addComponent(jScrollPane1))
                .addContainerGap())
        );
        leirasPanelLayout.setVerticalGroup(
            leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(leirasPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text3)
                    .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel1)
                            .addComponent(nev))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel2)
                            .addComponent(kategoria))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel3)
                            .addComponent(tipus)))
                    .addGroup(leirasPanelLayout.createSequentialGroup()
                        .addComponent(jButton1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButton2)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(ikon))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(leirasPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel5)
                    .addComponent(jSeparator3, javax.swing.GroupLayout.PREFERRED_SIZE, 11, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 229, Short.MAX_VALUE)
                .addContainerGap())
        );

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
        Text2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Database.png"))); // NOI18N
        Text2.setText("Eszközök");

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
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(leirasPanel, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                .addComponent(UjTermekBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(UjKatBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(UjSzallBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 180, Short.MAX_VALUE)
                                .addComponent(BezarBtn)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(KivalasBtn)))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(UjTermekBtn)
                        .addComponent(UjKatBtn)
                        .addComponent(UjSzallBtn))
                    .addComponent(BezarBtn)
                    .addComponent(KivalasBtn))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Text2)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 159, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(leirasPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void UjKatBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjKatBtnActionPerformed
        UjFoKategoria UjFoKategoria = new UjFoKategoria(FoAblak);
        UjFoKategoria.show();
    }//GEN-LAST:event_UjKatBtnActionPerformed

    private void UjTermekBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjTermekBtnActionPerformed
        UjTermek UjTermek = new UjTermek(FoAblak);
        UjTermek.show();
    }//GEN-LAST:event_UjTermekBtnActionPerformed

    private void UjSzallBtnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UjSzallBtnActionPerformed
        UjBeszallito UjBeszallito = new UjBeszallito(FoAblak);
        UjBeszallito.show();
    }//GEN-LAST:event_UjSzallBtnActionPerformed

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

    private void BezarBtnMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_BezarBtnMouseClicked
        FoAblak.ValtoAblak.remove(FoAblak.ValtoAblak.getSelectedIndex());
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.hide();
            FoAblak.repaint();
        }
    }//GEN-LAST:event_BezarBtnMouseClicked

    private void KatFaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_KatFaMouseClicked
        
    }//GEN-LAST:event_KatFaMouseClicked

    private void KatFaValueChanged(javax.swing.event.TreeSelectionEvent evt) {//GEN-FIRST:event_KatFaValueChanged
        DefaultTableModel model = (DefaultTableModel) AnyagokTabla.getModel();
        model.setRowCount(0);  // Minden sort töröl
        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) KatFa.getLastSelectedPathComponent();
        if (selectedNode != null) {
            if(FoAblak.mysql.LekerSzam("eszkozok", "WHERE nev='"+selectedNode.getUserObject().toString()+"'") > 0) {
                leirasPanel.setVisible(true);
                nev.setText(selectedNode.getUserObject().toString());
                kategoria.setText(FoAblak.mysql.Leker("eszkozok", "kategoria", "WHERE nev='"+selectedNode.getUserObject().toString()+"'"));
                tipus.setText(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+selectedNode.getUserObject().toString()+"'"));
                String eszkoz_id = FoAblak.mysql.Leker("eszkozok", "id", "WHERE nev='"+selectedNode.getUserObject().toString()+"'");
                //ikon.setText(FoAblak.mysql.Leker("eszkozok", "tipus", "WHERE nev='"+selectedNode.getUserObject().toString()+"'"));
                List<String> oszlopok = Arrays.asList("termek_id", "mennyiseg");
                String feltetel = "WHERE eszkoz_id='" + eszkoz_id + "'";
                List<Map<String, Object>> eszkozTermekekData = FoAblak.mysql.lekerAdatok("eszkoz_termekek", oszlopok, feltetel);

                for (Map<String, Object> row : eszkozTermekekData) {
                    String termek_id = String.valueOf(row.get("termek_id"));
                    String mennyiseg = String.valueOf(row.get("mennyiseg"));

                    // Lekérjük a termék nevét és egységét a termekek táblából
                    String termekNev = FoAblak.mysql.Leker("termekek", "nev", "WHERE id='" + termek_id + "'");
                    String egyseg = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE id='" + termek_id + "'");

                    model.addRow(new Object[]{termekNev, egyseg, mennyiseg});
                }

            }
            else {
                leirasPanel.setVisible(false);
            }
        }
    }//GEN-LAST:event_KatFaValueChanged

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
    private javax.swing.JTable AnyagokTabla;
    private javax.swing.JLabel BezarBtn;
    private javax.swing.JTree KatFa;
    private javax.swing.JLabel KivalasBtn;
    private javax.swing.JLabel Text2;
    private javax.swing.JLabel Text3;
    public javax.swing.JButton UjKatBtn;
    public javax.swing.JButton UjSzallBtn;
    public javax.swing.JButton UjTermekBtn;
    private javax.swing.JLabel ikon;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JScrollPane jScrollPane1;
    public javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSeparator jSeparator3;
    private javax.swing.JLabel kategoria;
    private javax.swing.JPanel leirasPanel;
    private javax.swing.JLabel nev;
    private javax.swing.JLabel tipus;
    // End of variables declaration//GEN-END:variables
}