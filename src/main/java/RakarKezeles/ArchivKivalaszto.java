package RakarKezeles;

import FoSzal.KezeloFelulet;
import FoSzal.TorlesBelso;
import RakarKezeles.RaktarUjAnyag;
import RakarKezeles.RaktarUjAnyagKi;
import RakarKezeles.RaktarUjAnyagVissza;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import org.flexdock.docking.DockingManager;

public class ArchivKivalaszto extends javax.swing.JDialog {
    KezeloFelulet FoAblak;
    private Timer longPressTimer;
    private boolean longPressTriggered = false;
    AblakTipusok Tipus;
    private SimpleDateFormat datumFormatum = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
    Component AlAblak;
    public static enum AblakTipusok {
        UjAnyagBe,
        UjAnyagKi,
        UjAnyagVissza,
        Eladas
    }

    public ArchivKivalaszto(KezeloFelulet foablak, AblakTipusok tipus, Component alAblak) {
        initComponents();
        FoAblak = foablak;
        Tipus = tipus;
        switch (tipus) {
            case Eladas -> setName("AcrhivKivalasztoElad"); // NOI18N
            case UjAnyagBe -> setName("AcrhivKivalasztoBe"); // NOI18N
            case UjAnyagKi -> setName("AcrhivKivalasztoKi"); // NOI18N
            case UjAnyagVissza -> setName("AcrhivKivalasztoVissza"); // NOI18N
            default -> {
            }
        }
        ArchivBetoltes();
        AlAblak = alAblak;
        Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();

        int w = this.getSize().width;
        int h = this.getSize().height;

        int x = (dim.width - w) / 2;
        int y = (dim.height - h) / 2;

        this.setLocation(x, (y - (int) (y * 0.6)));
    }


    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        Tabla = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Archív - Betöltés");
        setAlwaysOnTop(true);
        setName("AcrhivKivalasztoBe"); // NOI18N

        jLabel1.setText("Elmentett bejövő anyagok listája");

        jScrollPane1.setName("ArchivKivalasztoBe"); // NOI18N

        Tabla.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Megnevezés", "Mentés ideje", "Törlés"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, Icon.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Tabla.setRowHeight(35);
        Tabla.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent evt) {
                TablaMousePressed(evt);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                TablaMouseReleased(evt);
            }
        });
        jScrollPane1.setViewportView(Tabla);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 736, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 324, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        jScrollPane1.getAccessibleContext().setAccessibleName("ArchivKivalasztoBe");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void TablaMousePressed(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TablaMousePressed
            longPressTriggered = false;
            longPressTimer = new Timer(500, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    longPressTriggered = true;
                    if(Tabla.getSelectedColumn() == 2) {
                        //Törölni akarunk
                        ArchivTorol();
                    }
                    else {
                        ArchivBetolt();
                    }
                }
            });
            longPressTimer.setRepeats(false);
            longPressTimer.start();
    }//GEN-LAST:event_TablaMousePressed

    private void TablaMouseReleased(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_TablaMouseReleased
        if (longPressTimer != null && longPressTimer.isRunning()) {
            longPressTimer.stop();
        }
        if (evt.getClickCount() == 2 && !longPressTriggered && Tabla.getSelectedRow() > -1) {
            if(Tabla.getSelectedColumn() == 2) {
                //Törölni akarunk
                ArchivTorol();
            }
            else {
                ArchivBetolt();
            }
        }
    }//GEN-LAST:event_TablaMouseReleased

    private void ArchivTorol() {
        switch (Tipus) {
            case UjAnyagBe:{
                TorlesBelso ablak = new TorlesBelso(FoAblak,Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString(),16);
                ablak.setVisible(true);
                DockingManager.registerDockable(ablak);
                    break;
                }
            case UjAnyagKi:{
                TorlesBelso ablak = new TorlesBelso(FoAblak,Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString(),17);
                ablak.setVisible(true);
                DockingManager.registerDockable(ablak);
                    break;
                }
            case UjAnyagVissza:{
                TorlesBelso ablak = new TorlesBelso(FoAblak,Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString(),18);
                ablak.setVisible(true);
                DockingManager.registerDockable(ablak);
                    break;
                }
            case Eladas:{
                TorlesBelso ablak = new TorlesBelso(FoAblak,Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString(),21);
                ablak.setVisible(true);
                DockingManager.registerDockable(ablak);
                    break;
                }
            default:
                break;
        }
    }
    
    private void ArchivBetolt() {
        if(null != Tipus) switch (Tipus) {
            case UjAnyagBe:
                ((RaktarUjAnyag) AlAblak).ArchivBetoltes(Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString());
                (((RaktarUjAnyag) AlAblak).getGlassPane()).setVisible(false);
                ((RaktarUjAnyag) AlAblak).MunkaAblak.dispose();
                //kisablak.beszalitto.setSelectedItem(beszalitto.getSelectedItem());
                break;
            case UjAnyagKi:{
                RaktarUjAnyagKi kisAblak = (RaktarUjAnyagKi) AlAblak;
                kisAblak.MunkaAblak.dispose();
                ((JComponent) kisAblak.getGlassPane()).setVisible(false);
                kisAblak.ArchiKiBetoltes(Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString());
                
                //kisAblak.MunkaMegnevezes.setText(kisAblak.MunkaMegnevezes.getText() + kisAblak.munkanev);
                    break;
                }
            case UjAnyagVissza:{
                RaktarUjAnyagVissza kisAblak = (RaktarUjAnyagVissza) AlAblak;
                kisAblak.MunkaAblak.dispose();
                ((JComponent) kisAblak.getGlassPane()).setVisible(false);
                kisAblak.ArchivBetoltes(Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString());
                
                //kisAblak.MunkaMegnevezes.setText(kisAblak.MunkaMegnevezes.getText() + kisAblak.munkanev);
                    break;
                }
            case Eladas:{
                RaktarUjAnyagEladas kisAblak = (RaktarUjAnyagEladas) AlAblak;
                kisAblak.MunkaAblak.dispose();
                ((JComponent) kisAblak.getGlassPane()).setVisible(false);
                kisAblak.ArchiKiBetoltes(Tabla.getModel().getValueAt(Tabla.getSelectedRow(), 0).toString());
                    break;
                }
            default:
                break;
        }
        this.dispose();
    }
    
    public void AblakFrissit() {
        System.out.print("lefut"); 
        ArchivBetoltes();
    }
    
    private void ArchivBetoltes() {
        String tabla = "";
        switch (Tipus) {
            case UjAnyagKi -> tabla = "archivKi";
            case UjAnyagVissza -> tabla = "archivVissza";
            case UjAnyagBe -> tabla = "archivBe";
            case Eladas -> tabla = "archivEladas";
        }
        ImageIcon icon = new ImageIcon(getClass().getResource("/Kepek/torol.png"));
        DefaultTableModel tablaModell = (DefaultTableModel) Tabla.getModel();
        // Lekérjük az archiv táblából a "nev" és "archived_at" oszlopokat, időrendi sorrendben (legújabb elsőként)
        List<Map<String, Object>> archivAdatok = FoAblak.mysql.lekerAdatok(
                tabla,
                Arrays.asList("nev", "archived_at"),
                "ORDER BY archived_at DESC"
        );

        // Tábla ürítése
        tablaModell.setRowCount(0);
        // HashSet az azonos nevű sorok kizárásához
        Set<String> addedNames = new HashSet<>();
        for (Map<String, Object> rekord : archivAdatok) {
            String nev = (rekord.get("nev") != null) ? rekord.get("nev").toString() : "";
            // Ha már szerepel ez a név, akkor kihagyjuk
            if (addedNames.contains(nev)) {
                continue;
            }
            addedNames.add(nev);

            String datum = "";
            if (rekord.get("archived_at") != null) {
                datum = datumFormatum.format(rekord.get("archived_at"));
            }

            tablaModell.addRow(new Object[]{nev, datum, icon});
        }
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTable Tabla;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
}
