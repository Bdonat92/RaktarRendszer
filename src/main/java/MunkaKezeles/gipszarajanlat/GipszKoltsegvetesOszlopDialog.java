package MunkaKezeles.gipszarajanlat;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;

/**
 * Oszlopszerepek felülvizsgálata a munkalap választása után, az illesztés előtt.
 * Az árak azonosítása a későbbi visszaíráshoz kell, a kalkulációt nem árazza.
 */
public final class GipszKoltsegvetesOszlopDialog {

    private static final Font BETU = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Color BIZONYTALAN = new Color(255, 243, 224);
    private static final Color ARAZOTT = new Color(232, 245, 233);

    private GipszKoltsegvetesOszlopDialog() {
    }

    /**
     * Megjeleníti a tippelt szerepeket. A felhasználó felülírhatja.
     * null, ha megszakította.
     */
    public static GipszKoltsegvetesOszlop mutat(Component szulo, GipszKoltsegvetesOlvaso.OszlopKep kep,
            GipszKoltsegvetesOszlop javasolt) {
        if (kep == null) {
            return null;
        }
        GipszKoltsegvetesOszlop mapping = kezdoMapping(kep, javasolt);
        mapping.lapNev = kep.lapNev;
        mapping.lapIndex = kep.lapIndex;
        mapping.fejlecSor = kep.fejlecSor;
        mapping.fejlecSorok = kep.fejlecSorok;
        mapping.fejlecCimkek = new ArrayList<>(kep.fejlecCimkek);

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(szulo),
                "Költségvetés oszlopai", Dialog.ModalityType.APPLICATION_MODAL);
        SzerepModell szerepModell = new SzerepModell(kep, mapping);
        JTable szerepTabla = new JTable(szerepModell);
        szerepTabla.setFont(BETU);
        szerepTabla.setRowHeight(28);
        szerepTabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        szerepTabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        szerepTabla.getColumnModel().getColumn(0).setPreferredWidth(70);
        szerepTabla.getColumnModel().getColumn(1).setPreferredWidth(260);
        szerepTabla.getColumnModel().getColumn(2).setPreferredWidth(240);
        JComboBox<GipszKoltsegvetesOszlop.Szerep> combo = new JComboBox<>(GipszKoltsegvetesOszlop.Szerep.values());
        combo.setFont(BETU);
        TableColumn szerepOszlop = szerepTabla.getColumnModel().getColumn(2);
        szerepOszlop.setCellEditor(new DefaultCellEditor(combo));
        DefaultTableCellRenderer szerepRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    GipszKoltsegvetesOszlop.Szerep szerep = mapping.szerep(row);
                    if ((mapping.bizonytalan || mapping.feloldatlanEgysegarUtkozes())
                            && szerep == GipszKoltsegvetesOszlop.Szerep.NINCS
                            && bizonytalanCimke(kep, row)) {
                        comp.setBackground(BIZONYTALAN);
                    } else if (szerep.arSzerep()) {
                        comp.setBackground(ARAZOTT);
                    } else {
                        comp.setBackground(Color.WHITE);
                    }
                }
                return comp;
            }
        };
        szerepTabla.setDefaultRenderer(Object.class, szerepRenderer);
        szerepTabla.setDefaultRenderer(String.class, szerepRenderer);
        szerepTabla.setDefaultRenderer(GipszKoltsegvetesOszlop.Szerep.class, szerepRenderer);

        ElonezetModell elonezetModell = new ElonezetModell(kep);
        JTable elonezetTabla = new JTable(elonezetModell);
        elonezetTabla.setFont(BETU);
        elonezetTabla.setRowHeight(24);
        elonezetTabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < elonezetTabla.getColumnCount(); i++) {
            elonezetTabla.getColumnModel().getColumn(i).setPreferredWidth(140);
        }

        JLabel sugo = new JLabel("<html>A fejléc alapján tippelt szerepek felülírhatók. Egy oszlop egy szerepet kap. "
                + "Az összegoszlopok elhagyhatók (nincs ilyen oszlop). "
                + "A folytatáshoz a Megnevezés és a Mennyiség kell. "
                + "Ha nincs egységár oszlop, a beemelés akkor is mehet; a későbbi ár-visszaíráshoz viszont kell. "
                + "Két Egységár oszlopnál kézzel kell választani. Az árakat a program most csak azonosítja, "
                + "a kalkuláció árazása változatlan.</html>");
        sugo.setFont(BETU);
        sugo.setBorder(new EmptyBorder(8, 10, 4, 10));

        JLabel allapot = new JLabel();
        allapot.setFont(BETU);
        allapot.setBorder(new EmptyBorder(0, 10, 8, 10));

        JButton folytat = new JButton("Tovább");
        folytat.setFont(BETU);
        JButton megse = new JButton("Mégse");
        megse.setFont(BETU);

        final GipszKoltsegvetesOszlop[] eredmeny = {null};
        Runnable frissit = () -> {
            // setValueAt már lezárta a cellát; innen újra stopCellEditing rekurziót okozna.
            if (!szerepModell.alkalmazasFolyamatban()) {
                szerkesztesLezar(szerepTabla);
            }
            allapot.setText(allapotSzoveg(mapping, kep));
            folytat.setEnabled(mapping.folytathato());
            szerepTabla.repaint();
        };
        szerepModell.setFrissit(frissit);
        frissit.run();

        folytat.addActionListener(e -> {
            szerkesztesLezar(szerepTabla);
            if (!mapping.folytathato()) {
                JOptionPane.showMessageDialog(dialog, mapping.hianyUzenet(),
                        "Költségvetés oszlopai", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            mapping.kezi = mapping.kezi || javasolt != null && javasolt.kezi;
            mapping.bizonytalan = false;
            mapping.bizonytalanOk = "";
            eredmeny[0] = mapping;
            dialog.dispose();
        });
        megse.addActionListener(e -> dialog.dispose());

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        gombok.add(folytat);
        gombok.add(megse);

        JPanel eszaki = new JPanel(new BorderLayout());
        eszaki.add(sugo, BorderLayout.NORTH);
        eszaki.add(allapot, BorderLayout.SOUTH);

        JScrollPane szerepGorgeto = new JScrollPane(szerepTabla);
        szerepGorgeto.setBorder(BorderFactory.createTitledBorder("Oszlopszerepek"));
        JScrollPane elonezetGorgeto = new JScrollPane(elonezetTabla);
        elonezetGorgeto.setBorder(BorderFactory.createTitledBorder("Első adatsorok"));
        JSplitPane osztott = new JSplitPane(JSplitPane.VERTICAL_SPLIT, szerepGorgeto, elonezetGorgeto);
        osztott.setResizeWeight(0.55);
        osztott.setBorder(new EmptyBorder(0, 8, 0, 8));

        dialog.getContentPane().add(eszaki, BorderLayout.NORTH);
        dialog.getContentPane().add(osztott, BorderLayout.CENTER);
        dialog.getContentPane().add(gombok, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(folytat);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setSize(980, 640);
        dialog.setMinimumSize(new Dimension(760, 480));
        dialog.setLocationRelativeTo(szulo);
        dialog.setVisible(true);
        return eredmeny[0];
    }

    private static GipszKoltsegvetesOszlop kezdoMapping(GipszKoltsegvetesOlvaso.OszlopKep kep,
            GipszKoltsegvetesOszlop javasolt) {
        GipszKoltsegvetesOszlop mapping = javasolt == null ? null : GipszKoltsegvetesOszlop.masolat(javasolt);
        if (mapping == null) {
            mapping = GipszKoltsegvetesOszlop.talal(kep.fejlecCimkek);
        }
        return mapping;
    }

    private static boolean bizonytalanCimke(GipszKoltsegvetesOlvaso.OszlopKep kep, int oszlop) {
        if (kep == null || oszlop < 0 || oszlop >= kep.fejlecCimkek.size()) {
            return false;
        }
        GipszKoltsegvetesOszlop.Szerep tipp = GipszKoltsegvetesOszlop.szerepACimkebol(kep.fejlecCimkek.get(oszlop));
        return tipp.egysegarSzerep() || tipp == GipszKoltsegvetesOszlop.Szerep.EGYSEGAR;
    }

    private static String allapotSzoveg(GipszKoltsegvetesOszlop mapping, GipszKoltsegvetesOlvaso.OszlopKep kep) {
        StringBuilder sb = new StringBuilder("<html>");
        if (kep.lapNev != null && !kep.lapNev.isBlank()) {
            sb.append("Munkalap: ").append(escape(kep.lapNev)).append(". ");
        }
        sb.append(escape(mapping.arAllapot(kep)));
        sb.append(' ');
        if (mapping.anyagOsszeg < 0) {
            sb.append("Anyag összeg: nincs ilyen oszlop. ");
        }
        if (mapping.dijOsszeg < 0) {
            sb.append("Díj összeg: nincs ilyen oszlop. ");
        }
        if (mapping.sorosszeg < 0) {
            sb.append("Sorösszeg: nincs ilyen oszlop. ");
        }
        if (mapping.bizonytalan && mapping.bizonytalanOk != null && !mapping.bizonytalanOk.isBlank()) {
            sb.append("<br>").append(escape(mapping.bizonytalanOk));
        }
        String visszaIras = mapping.visszaIrasiFigyelmeztetes();
        if (visszaIras != null && !visszaIras.isBlank()) {
            sb.append("<br>").append(escape(visszaIras));
        }
        if (!mapping.folytathato()) {
            sb.append("<br>").append(escape(mapping.hianyUzenet()));
        }
        sb.append("</html>");
        return sb.toString();
    }

    private static String escape(String szoveg) {
        if (szoveg == null) {
            return "";
        }
        return szoveg.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void szerkesztesLezar(JTable tabla) {
        if (tabla.getModel() instanceof SzerepModell modell && modell.alkalmazasFolyamatban()) {
            return;
        }
        if (tabla.isEditing() && tabla.getCellEditor() != null) {
            tabla.getCellEditor().stopCellEditing();
        }
    }

    static final class SzerepModell extends AbstractTableModel {
        private final GipszKoltsegvetesOlvaso.OszlopKep kep;
        private final GipszKoltsegvetesOszlop mapping;
        private Runnable frissit;
        private boolean alkalmazas;

        SzerepModell(GipszKoltsegvetesOlvaso.OszlopKep kep, GipszKoltsegvetesOszlop mapping) {
            this.kep = kep;
            this.mapping = mapping;
        }

        void setFrissit(Runnable frissit) {
            this.frissit = frissit;
        }

        boolean alkalmazasFolyamatban() {
            return alkalmazas;
        }

        @Override
        public int getRowCount() {
            return kep.fejlecCimkek.size();
        }

        @Override
        public int getColumnCount() {
            return 3;
        }

        @Override
        public String getColumnName(int column) {
            switch (column) {
                case 0:
                    return "Oszlop";
                case 1:
                    return "Fejléc";
                default:
                    return "Szerep";
            }
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 2;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            switch (columnIndex) {
                case 0:
                    return GipszKoltsegvetesOszlop.oszlopBetu(rowIndex);
                case 1:
                    return rowIndex < kep.fejlecCimkek.size() ? kep.fejlecCimkek.get(rowIndex) : "";
                default:
                    return mapping.szerep(rowIndex);
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (columnIndex != 2 || alkalmazas) {
                return;
            }
            GipszKoltsegvetesOszlop.Szerep szerep = aValue instanceof GipszKoltsegvetesOszlop.Szerep
                    ? (GipszKoltsegvetesOszlop.Szerep) aValue
                    : GipszKoltsegvetesOszlop.Szerep.NINCS;
            alkalmazas = true;
            try {
                mapping.oszlopSzerep(rowIndex, szerep);
                // fireTableDataChanged a JTable-ben leállítja a szerkesztést, és újra setValueAt-et hív.
                if (getRowCount() > 0) {
                    fireTableRowsUpdated(0, getRowCount() - 1);
                }
                if (frissit != null) {
                    frissit.run();
                }
            } finally {
                alkalmazas = false;
            }
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 2 ? GipszKoltsegvetesOszlop.Szerep.class : String.class;
        }
    }

    private static final class ElonezetModell extends AbstractTableModel {
        private final GipszKoltsegvetesOlvaso.OszlopKep kep;

        ElonezetModell(GipszKoltsegvetesOlvaso.OszlopKep kep) {
            this.kep = kep;
        }

        @Override
        public int getRowCount() {
            return kep.elonezet.size();
        }

        @Override
        public int getColumnCount() {
            return kep.fejlecCimkek.size();
        }

        @Override
        public String getColumnName(int column) {
            String cimke = column < kep.fejlecCimkek.size() ? kep.fejlecCimkek.get(column) : "";
            return GipszKoltsegvetesOszlop.oszlopBetu(column) + "  " + cimke;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            if (rowIndex < 0 || rowIndex >= kep.elonezet.size()) {
                return "";
            }
            List<String> sor = kep.elonezet.get(rowIndex);
            if (sor == null || columnIndex < 0 || columnIndex >= sor.size()) {
                return "";
            }
            return sor.get(columnIndex);
        }
    }
}
