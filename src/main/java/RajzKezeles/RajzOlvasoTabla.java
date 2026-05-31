package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Color;
import java.beans.PropertyVetoException;
import java.util.Vector;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JColorChooser;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.flexdock.docking.Dockable;
import org.flexdock.docking.DockingManager;

public class RajzOlvasoTabla extends javax.swing.JInternalFrame {
    private static final Logger logger = Logger.getLogger(RajzOlvasoTabla.class.getName());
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
    Tervezo AlAblak2;
    Vector columnNames = new Vector();
    Vector tabla_adatok = new Vector();
    FaLista fa = null;
    private boolean lathatoFrissitesFolyamatban = false;
    
    public RajzOlvasoTabla(KezeloFelulet foAblak, Tervezo kisAblak) {
        FoAblak = foAblak;
        AlAblak2 = kisAblak;
        
        columnNames.add("Ssz");
        columnNames.add("Tétel megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Szín");
        columnNames.add("Mutat");
        fa = new FaLista(FoAblak,AlAblak2.RajzId, kisAblak);
        initComponents();
        Indito();
        adatlap.setVisible(false);
        this.setLocation(200, 100);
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
    
    /*public void UjSor(String Ssz, String Tetel_nev, String Mennyiseg, String Szin, boolean Mutat) {
        KulonbozoAdatok ka_1 = new KulonbozoAdatok(Ssz, Tetel_nev, Mennyiseg, Szin, Mutat);
        tabla_adatok.addElement(ka_1);
        
        Tabla.repaint();
        Tabla.revalidate();
        Tabla.getSelectionModel().setSelectionInterval(tabla_adatok.size()-1, tabla_adatok.size());
    }*/
    
    public void AblakFrissit() {
        fa.ListaFrissit();
        /*if(Tipus == 1) {
            for (int i = MunkaLista.size() - 1; i >= 0; i--) {
                MunkaLista.remove(i);
            }
            MunkaListaLeker();
        }*/
    }
    
    public void Indito() {
        setFrameIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ajtok.png")));
        // Beill();
        // Kivalas();
        jScrollPane2.setBorder(javax.swing.BorderFactory.createTitledBorder("Rajzelemek"));
        adatlap.setBorder(javax.swing.BorderFactory.createTitledBorder("Kiválasztott elem adatai"));
        lathato.setText("Látható a rajzon");
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Gk = new javax.swing.ButtonGroup();
        Gk1 = new javax.swing.ButtonGroup();
        FajlKivalasztas = new javax.swing.JFileChooser();
        jScrollPane2 = fa.getContent();
        Plusz = new javax.swing.JButton();
        Plusz1 = new javax.swing.JButton();
        Minusz = new javax.swing.JButton();
        Plusz2 = new javax.swing.JButton();
        adatlap = new javax.swing.JPanel();
        nevTxt = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        szin_kod = new javax.swing.JTextField();
        jLabel1 = new javax.swing.JLabel();
        nev = new javax.swing.JLabel();
        tipus = new javax.swing.JLabel();
        lathato = new javax.swing.JCheckBox();
        hosszaPanel = new javax.swing.JPanel();
        hossza = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        magassagPanel = new javax.swing.JPanel();
        magassag = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        TeruletPanel = new javax.swing.JPanel();
        terulet = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        MegjegyzesPanel = new javax.swing.JPanel();
        megjegyzes = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();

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

        Plusz.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/add.png"))); // NOI18N
        Plusz.setToolTipText("Új tétel");
        Plusz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                PluszActionPerformed(evt);
            }
        });

        Plusz1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/ujanyag.png"))); // NOI18N
        Plusz1.setToolTipText("Új mérés");
        Plusz1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                Plusz1ActionPerformed(evt);
            }
        });

        Minusz.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/kuka.png"))); // NOI18N
        Minusz.setToolTipText("Törlés");
        Minusz.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                MinuszActionPerformed(evt);
            }
        });

        Plusz2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/Menu/layout_join_vertical.png"))); // NOI18N
        Plusz2.setToolTipText("Új mappa");
        Plusz2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                Plusz2ActionPerformed(evt);
            }
        });

        nevTxt.setText("Név:");

        jLabel3.setText("Típus:");

        jLabel2.setText("Szín:");

        szin_kod.setText("0,0,0");

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Kepek/suritettborda.png"))); // NOI18N
        jLabel1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel1MouseClicked(evt);
            }
        });

        nev.setText("Név");

        tipus.setText("Típus");

        lathato.setText("Látható");
        lathato.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                lathatoActionPerformed(evt);
            }
        });

        hossza.setText("Hossza");

        jLabel4.setText("Hossza:");

        javax.swing.GroupLayout hosszaPanelLayout = new javax.swing.GroupLayout(hosszaPanel);
        hosszaPanel.setLayout(hosszaPanelLayout);
        hosszaPanelLayout.setHorizontalGroup(
            hosszaPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(hosszaPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(hossza)
                .addContainerGap(150, Short.MAX_VALUE))
        );
        hosszaPanelLayout.setVerticalGroup(
            hosszaPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, hosszaPanelLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(hosszaPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(hossza)))
        );

        magassag.setText("Hossza");

        jLabel8.setText("Magasság:");

        javax.swing.GroupLayout magassagPanelLayout = new javax.swing.GroupLayout(magassagPanel);
        magassagPanel.setLayout(magassagPanelLayout);
        magassagPanelLayout.setHorizontalGroup(
            magassagPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(magassagPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel8)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(magassag)
                .addContainerGap(150, Short.MAX_VALUE))
        );
        magassagPanelLayout.setVerticalGroup(
            magassagPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, magassagPanelLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(magassagPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel8)
                    .addComponent(magassag)))
        );

        terulet.setText("Hossza");

        jLabel9.setText("Terület:");

        javax.swing.GroupLayout TeruletPanelLayout = new javax.swing.GroupLayout(TeruletPanel);
        TeruletPanel.setLayout(TeruletPanelLayout);
        TeruletPanelLayout.setHorizontalGroup(
            TeruletPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(TeruletPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel9)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(terulet)
                .addContainerGap(150, Short.MAX_VALUE))
        );
        TeruletPanelLayout.setVerticalGroup(
            TeruletPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, TeruletPanelLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(TeruletPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel9)
                    .addComponent(terulet)))
        );

        megjegyzes.setText("Megjegyzés");

        jLabel10.setText("Megjegyzés:");

        javax.swing.GroupLayout MegjegyzesPanelLayout = new javax.swing.GroupLayout(MegjegyzesPanel);
        MegjegyzesPanel.setLayout(MegjegyzesPanelLayout);
        MegjegyzesPanelLayout.setHorizontalGroup(
            MegjegyzesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(MegjegyzesPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel10)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(megjegyzes)
                .addContainerGap(150, Short.MAX_VALUE))
        );
        MegjegyzesPanelLayout.setVerticalGroup(
            MegjegyzesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, MegjegyzesPanelLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(MegjegyzesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel10)
                    .addComponent(megjegyzes)))
        );

        javax.swing.GroupLayout adatlapLayout = new javax.swing.GroupLayout(adatlap);
        adatlap.setLayout(adatlapLayout);
        adatlapLayout.setHorizontalGroup(
            adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(adatlapLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(adatlapLayout.createSequentialGroup()
                        .addComponent(jLabel3)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(tipus))
                    .addComponent(magassagPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(adatlapLayout.createSequentialGroup()
                        .addComponent(jLabel2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(szin_kod, javax.swing.GroupLayout.PREFERRED_SIZE, 76, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel1))
                    .addComponent(TeruletPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(MegjegyzesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addGroup(adatlapLayout.createSequentialGroup()
                            .addComponent(nevTxt)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(nev)
                            .addGap(188, 188, 188))
                        .addComponent(hosszaPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(lathato))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        adatlapLayout.setVerticalGroup(
            adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(adatlapLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lathato)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(nevTxt)
                    .addComponent(nev))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(tipus))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(hosszaPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(magassagPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(TeruletPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(MegjegyzesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel1)
                    .addGroup(adatlapLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel2)
                        .addComponent(szin_kod, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(9, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2)
                    .addComponent(adatlap, javax.swing.GroupLayout.PREFERRED_SIZE, 270, Short.MAX_VALUE))
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Plusz2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Plusz1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Plusz)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Minusz)
                .addContainerGap(164, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 266, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(Minusz, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Plusz1, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Plusz, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Plusz2, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(adatlap, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("RajzOlvasoTabla");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    
    private void FajlKivalasztasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_FajlKivalasztasActionPerformed
        
    }//GEN-LAST:event_FajlKivalasztasActionPerformed

    private void PluszActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_PluszActionPerformed
        /*try {
            if(TetelKivalasztas == null) {
                TetelKivalasztas = new TetelKivalaszt(FoAblak, this);
                TetelKivalasztas.setSelected(true);
            }
            else {
                TetelKivalasztas.setSelected(true);
                TetelKivalasztas.Indito();
            }
        } catch (PropertyVetoException ex) {
            Logger.getLogger(RajzOlvaso.class.getName()).log(Level.SEVERE, null, ex);
        }*/
    }//GEN-LAST:event_PluszActionPerformed

    private void Plusz1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_Plusz1ActionPerformed
        /*Txt.setText("Kérlek jelöld ki az első pontot.");
        RajzElem elem = (RajzElem) Tabla.Tabla.getValueAt(Tabla.Tabla.getSelectedRow(), 5);
        if(elem.Tipus == 1) {
            allapot = 5;
            Belmagassag = elem.Belm;
        }
        else if(elem.Tipus == 2) {
            allapot = 6;
        }
        else if(elem.Tipus == 3) {
            allapot = 7;
        }

        DolgozoTetel = Tabla.Tabla.getSelectedRow();
        DolgozoSzin = elem.Szin;
        DolgozoSzinN = elem.SzinN;*/
    }//GEN-LAST:event_Plusz1ActionPerformed

    private void MinuszActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_MinuszActionPerformed
        TreePath[] selectedPaths = fa.tree.getSelectionPaths();
        if (selectedPaths == null || selectedPaths.length == 0) {
            return;
        }
        java.util.List<RajzElem> torlendo = new java.util.ArrayList<>();
        for (TreePath path : selectedPaths) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
            if (node == null || !(node.getUserObject() instanceof RajzElem)) {
                continue;
            }
            RajzElem elem = (RajzElem) node.getUserObject();
            if (elem.getId() <= 0) {
                continue;
            }
            if (elem.getId() == AlAblak2.hatterMappaId) {
                FoAblak.Informacio("A „Háttérkép” mappa nem törölhető — ez a megnyitott rajz háttérképe.");
                continue;
            }
            boolean szuloIsKijelolt = false;
            for (TreePath p2 : selectedPaths) {
                DefaultMutableTreeNode n2 = (DefaultMutableTreeNode) p2.getLastPathComponent();
                if (n2 != null && n2.getUserObject() instanceof RajzElem) {
                    RajzElem szulo = (RajzElem) n2.getUserObject();
                    if (szulo.getId() > 0 && elem.mappa == szulo.getId()) {
                        szuloIsKijelolt = true;
                        break;
                    }
                }
            }
            if (!szuloIsKijelolt) {
                torlendo.add(elem);
            }
        }
        if (torlendo.isEmpty()) {
            return;
        }
        if (torlendo.size() == 1) {
            if (!AlAblak2.torolRajzElemekMegerositessel(torlendo)) {
                return;
            }
            fa.tree.clearSelection();
            fa.ListaFrissit();
            AlAblak2.TervRajzLabel.repaint();
            return;
        }
        String uzenet = "Biztos törölni akarod a kijelölt " + torlendo.size() + " elemet (és az almappáikat)?";
        if (javax.swing.JOptionPane.showConfirmDialog(AlAblak2, uzenet, "Törlés",
                javax.swing.JOptionPane.YES_NO_OPTION) != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        java.util.Set<Integer> gyokerek = new java.util.HashSet<>();
        for (RajzElem elem : torlendo) {
            if (elem != null && elem.getId() > 0) {
                gyokerek.add(elem.getId());
            }
        }
        java.util.Set<Integer> ids = gyujtRajzElemFaIds(gyokerek);
        for (RajzElem elem : torlendo) {
            if (elem != null && elem.getId() > 0) {
                elem.Torles((TervRajz) AlAblak2.TervRajzLabel, elem.getId(), FoAblak);
            }
        }
        fa.tree.clearSelection();
        AlAblak2.syncSoroltCsoportok();
        fa.ListaFrissit();
        torolRajzElemeketAdatbazisbanAszinkron(ids);
        AlAblak2.TervRajzLabel.repaint();
    }//GEN-LAST:event_MinuszActionPerformed

    private void jLabel1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel1MouseClicked
        SwingUtilities.invokeLater(() -> {
            Color selectedColor = JColorChooser.showDialog(null, "Válassz színt", Color.BLACK);
            if (selectedColor != null) {
                // Szín átalakítása megfelelő formátumra (pl. "255,0,0")
                String szin = selectedColor.toString();
                String inner = szin.substring(szin.indexOf('[') + 1, szin.indexOf(']'));
                String result = inner.replace("r=", "").replace("g=", "").replace("b=", "");
                szin_kod.setText(result);

                // Kijelölt elemek tömbjének lekérése
                TreePath[] selectedPaths = fa.tree.getSelectionPaths();

                if (selectedPaths != null) {
                    for (TreePath path : selectedPaths) {
                        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) path.getLastPathComponent();
                        if (selectedNode != null) {
                            RajzElem kivalasztott = (RajzElem) selectedNode.getUserObject();
                            Szinezes((TervRajz) this.AlAblak2.TervRajzLabel, kivalasztott.getId(), result);
                        }
                    }
                    fa.ListaFrissit();
                    AlAblak2.TervRajzLabel.repaint();
                }
            }
        });

    }//GEN-LAST:event_jLabel1MouseClicked

    private void lathatoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_lathatoActionPerformed
        if (lathatoFrissitesFolyamatban) {
            return;
        }
        TreePath[] selectedPaths = fa.tree.getSelectionPaths();
        if (selectedPaths == null || selectedPaths.length == 0) {
            return;
        }
        boolean ujLathatosag = lathato.isSelected();
        int ujDbErtek = ujLathatosag ? 1 : 0;
        TervRajz rajz = (TervRajz) this.AlAblak2.TervRajzLabel;
        for (TreePath path : selectedPaths) {
            DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) path.getLastPathComponent();
            if (selectedNode == null || !(selectedNode.getUserObject() instanceof RajzElem)) {
                continue;
            }
            RajzElem kivalasztott = (RajzElem) selectedNode.getUserObject();
            Lathatosag(rajz, kivalasztott.getId(), ujLathatosag, ujDbErtek);
            kivalasztott.Megjelenit = ujLathatosag;
        }
        fa.ListaFrissit();
        if (AlAblak2.isAlaprajzMod()) {
            RajzElemKapcsolatService.refreshAlaprajzJelolok(FoAblak.mysql, AlAblak2);
        } else if (AlAblak2.isFalNezetMod()) {
            AlAblak2.frissitKapcsoltAlaprajzJelolok();
        }
        AlAblak2.TervRajzLabel.repaint();

    }//GEN-LAST:event_lathatoActionPerformed

    public void setLathatoJelolo(Boolean allapot, boolean engedelyezett, String cimke) {
        lathatoFrissitesFolyamatban = true;
        if (allapot != null) {
            lathato.setSelected(allapot);
        }
        lathato.setEnabled(engedelyezett);
        lathato.setText(cimke);
        lathatoFrissitesFolyamatban = false;
    }

    public void torolKivalasztottElemAdatlap() {
        adatlap.setVisible(false);
        hosszaPanel.setVisible(false);
        magassagPanel.setVisible(false);
        TeruletPanel.setVisible(false);
        MegjegyzesPanel.setVisible(false);
        nev.setText("Név");
        tipus.setText("Típus");
        hossza.setText("");
        magassag.setText("");
        terulet.setText("");
        megjegyzes.setText("");
        szin_kod.setText("0,0,0");
        setLathatoJelolo(false, false, "Látható a rajzon");
    }

    private java.util.Set<Integer> gyujtRajzElemFaIds(java.util.Set<Integer> gyokerIds) {
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        if (gyokerIds == null || gyokerIds.isEmpty()) {
            return ids;
        }
        TervRajz rajz = (TervRajz) AlAblak2.TervRajzLabel;
        java.util.ArrayDeque<Integer> sor = new java.util.ArrayDeque<>();
        for (Integer id : gyokerIds) {
            if (id != null && id > 0 && ids.add(id)) {
                sor.add(id);
            }
        }
        while (!sor.isEmpty()) {
            int aktualis = sor.removeFirst();
            for (RajzElem e : rajz.Elemek) {
                if (e == null || e.getId() <= 0 || e.mappa != aktualis) {
                    continue;
                }
                if (ids.add(e.getId())) {
                    sor.addLast(e.getId());
                }
            }
        }
        return ids;
    }

    private void torolRajzElemeketAdatbazisbanAszinkron(java.util.Set<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        java.util.List<Integer> torlendo = new java.util.ArrayList<>(ids);
        new javax.swing.SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                for (Integer tid : torlendo) {
                    if (tid == null || tid <= 0) {
                        continue;
                    }
                    FoAblak.mysql.AdatTorol("rajzelem", "WHERE id='" + tid + "'");
                    if (AlAblak2 != null && AlAblak2.isFalNezetMod()) {
                        RajzElemKapcsolatService.deleteByFalNezetElem(FoAblak.mysql, tid);
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                // A rajz és a fa már lokálisan frissült; a teljes ablakfrissítés itt feleslegesen megakasztaná a munkát.
            }
        }.execute();
    }

    private void Plusz2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_Plusz2ActionPerformed
        String nev = "Mappa";
        int UjMappaID = FoAblak.mysql.UjAlaprajzElem(AlAblak2.RajzId, "0", nev, "", "","","", "","0",0.0,"0,0,0");
        RajzElem data = new RajzElem(UjMappaID, nev, (TervRajz) this.AlAblak2.TervRajzLabel,0);
        DefaultMutableTreeNode almappa = new DefaultMutableTreeNode(data);
        fa.AlAblak.gyoker.add(almappa);
        fa.ListaFrissit();
    }//GEN-LAST:event_Plusz2ActionPerformed
    
    private void Lathatosag(TervRajz rajz, int parentId, Boolean lathato, int megjelenit) {
        for (RajzElem elem : rajz.Elemek) {
            if (elem.mappa == parentId) {  // Ha az elem közvetlenül ebben a mappában van
                elem.Megjelenit = lathato;
                Lathatosag(rajz, elem.getId(), lathato, megjelenit); // Almappák rekurzív bejárása
                FoAblak.mysql.AdatAtir("rajzelem", "megjelenit", megjelenit+"", "WHERE id='"+elem.getId()+"' OR mappa='"+elem.getId()+"'");
            }
        }
        FoAblak.mysql.AdatAtir("rajzelem", "megjelenit", megjelenit+"", "WHERE id='"+parentId+"'");
    }
    
    private void Szinezes(TervRajz rajz, int parentId, String szin) {
        for (RajzElem elem : rajz.Elemek) {
            if (elem.mappa == parentId) {  // Ha az elem közvetlenül ebben a mappában van
                Szinezes(rajz, elem.getId(), szin); // Almappák rekurzív bejárása
                //FoAblak.mysql.AdatAtir("rajzelem", "megjelenit", megjelenit+"", "WHERE id='"+elem.getId()+"' OR mappa='"+elem.getId()+"'");
                FoAblak.mysql.AdatAtir("rajzelem", "szin", szin, "WHERE id='"+elem.getId()+"' OR mappa='"+elem.getId()+"'");
            }
        }
        FoAblak.mysql.AdatAtir("rajzelem", "szin", szin, "WHERE id='"+parentId+"'");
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
    private javax.swing.JFileChooser FajlKivalasztas;
    private javax.swing.ButtonGroup Gk;
    private javax.swing.ButtonGroup Gk1;
    public javax.swing.JPanel MegjegyzesPanel;
    public javax.swing.JButton Minusz;
    private javax.swing.JButton Plusz;
    public javax.swing.JButton Plusz1;
    private javax.swing.JButton Plusz2;
    public javax.swing.JPanel TeruletPanel;
    public javax.swing.JPanel adatlap;
    public javax.swing.JLabel hossza;
    public javax.swing.JPanel hosszaPanel;
    public javax.swing.JLabel jLabel1;
    public javax.swing.JLabel jLabel10;
    public javax.swing.JLabel jLabel2;
    public javax.swing.JLabel jLabel3;
    public javax.swing.JLabel jLabel4;
    public javax.swing.JLabel jLabel8;
    public javax.swing.JLabel jLabel9;
    private javax.swing.JScrollPane jScrollPane2;
    public javax.swing.JCheckBox lathato;
    public javax.swing.JLabel magassag;
    public javax.swing.JPanel magassagPanel;
    public javax.swing.JLabel megjegyzes;
    public javax.swing.JLabel nev;
    public javax.swing.JLabel nevTxt;
    public javax.swing.JTextField szin_kod;
    public javax.swing.JLabel terulet;
    public javax.swing.JLabel tipus;
    // End of variables declaration//GEN-END:variables

class MyTableModel extends AbstractTableModel {
        public int getColumnCount() {
            return columnNames.size();
        }
        
        public int getRowCount() {
            return tabla_adatok.size();
        }
        
        public Object getValueAt(int row, int col) {
            
            KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
            
            if (col == 0) {
                return ka.Ssz;
            }
            if (col == 1) {
                return ka.Tetel_nev;
            }
            if (col == 2) {
                return ka.Mennyiseg;
            }
            if (col == 3) {
                return ka.Szin;
            }
            if (col == 4) {
                return ka.Mutat;
            }
            
            if (col == 5) {
                return ka.elem;
            }
            return null;
        }
        
        public Class getColumnClass(int col) {
            if (col == 0) {
                return int.class;
            }
            if (col == 4) {
                return Boolean.class;
            }
            return " ".getClass();
        }
        
        public String getColumnName(int col) {
            return (String) columnNames.get(col);
        }

        public void setValueAt(Object obj, int row, int col) {
            if(col == 1) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                ka.Tetel_nev = obj.toString();
                repaint();
                revalidate();
            }
            if(col == 2) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                ka.Mennyiseg = obj.toString();
                repaint();
                revalidate();
            }
            if(col == 4) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                ka.Mutat = (boolean) obj;
                //Itt tudjuk feldolgozni ha elrejtjük a színt.
                if(AlAblak2 != null) {
                    for(int sorszam = 0; sorszam < ((TervRajz) AlAblak2.TervRajzLabel).Elemek.size(); sorszam++) {
                        if(((TervRajz) AlAblak2.TervRajzLabel).Elemek.get(sorszam).SzinN.equals(ka.Szin)) {
                            ((TervRajz) AlAblak2.TervRajzLabel).Elemek.get(sorszam).Megjelenit = Boolean.parseBoolean(obj.toString());
                        }
                    }
                }
                

                repaint();
                revalidate();
                if(AlAblak2 != null) {
                    ((TervRajz) AlAblak2.TervRajzLabel).repaint();
                }
            }
            if(col == 5) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                ka.elem = (RajzElem) obj;
            }
        }
        
        public boolean isCellEditable(int arg0, int arg1) {
            boolean visszater = false;
            if(arg1 == 1) {
                visszater = true;
            }
            if(arg1 == 4) {
                visszater = true;
            }
            return visszater;
        }
    }
    
    class KulonbozoAdatok {
        
        private String Ssz = "";
        private String Tetel_nev = "";
        public String Mennyiseg = "0.0";
        public String Szin = "";
        public boolean Mutat = true;
        public RajzElem elem = null;
        
        public KulonbozoAdatok(String Ssz, String Tetel_nev, String Mennyiseg, String Szin, boolean Mutat) {
            this.Ssz = Ssz;
            this.Tetel_nev = Tetel_nev;
            this.Mennyiseg = Mennyiseg;
            this.Szin = Szin;
            this.Mutat = Mutat;
        }
    }
}