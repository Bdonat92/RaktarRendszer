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
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;

/**
 * Felülvizsgálat, mielőtt az árazatlan sorok a kalkulációba kerülnének.
 * A biztos sorok eleve be vannak jelölve. A nincs illesztésű sor csak bejelölve,
 * egyedi tételként megy tovább.
 */
public final class GipszKoltsegvetesDialog {

    private static final Font BETU = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Color FIGYELMEZTETES = new Color(255, 243, 224);
    private static final Color URES = new Color(245, 245, 245);

    private GipszKoltsegvetesDialog() {
    }

    /** Igaz, ha a felhasználó a Beemelést választotta és van bejelölt sor. */
    public static boolean mutat(Component szulo, List<GipszKoltsegvetesSor> sorok, List<GipszNorma> normak) {
        if (sorok == null || sorok.isEmpty()) {
            return false;
        }
        List<Valaszt> valasztasok = valasztasok(normak);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(szulo),
                "Árazatlan költségvetés", Dialog.ModalityType.APPLICATION_MODAL);
        Modell modell = new Modell(sorok, normak);
        JTable tabla = new JTable(modell) {
            @Override
            public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                Component comp = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row) && comp instanceof JComponent) {
                    GipszKoltsegvetesSor sor = modell.sor(row);
                    if (sor != null && sor.figyelmeztetes != null && !sor.figyelmeztetes.isEmpty()) {
                        comp.setBackground(FIGYELMEZTETES);
                    } else if (sor != null && sor.javasoltNormaId <= 0) {
                        comp.setBackground(URES);
                    } else {
                        comp.setBackground(Color.WHITE);
                    }
                }
                if (comp instanceof JComponent && modell.sor(row) != null) {
                    ((JComponent) comp).setToolTipText(GipszKoltsegvetesIlleszto.sugo(modell.sor(row)));
                }
                return comp;
            }
        };
        tabla.setFont(BETU);
        tabla.setRowHeight(28);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        int[] szel = {340, 90, 80, 320, 150, 90};
        for (int i = 0; i < szel.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(szel[i]);
        }
        DefaultTableCellRenderer jobb = new DefaultTableCellRenderer();
        jobb.setHorizontalAlignment(JLabel.RIGHT);
        tabla.getColumnModel().getColumn(1).setCellRenderer(jobb);
        tabla.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                int id = value instanceof Number ? ((Number) value).intValue() : 0;
                return super.getTableCellRendererComponent(table, felirat(valasztasok, id), isSelected, hasFocus, row, column);
            }
        });
        TableCellEditor szerkeszto = new NormaSzerkeszto(valasztasok);
        if (szerkeszto instanceof javax.swing.DefaultCellEditor) {
            ((javax.swing.DefaultCellEditor) szerkeszto).setClickCountToStart(1);
        }
        tabla.getColumnModel().getColumn(3).setCellEditor(szerkeszto);

        JLabel sugo = new JLabel("<html>A biztos sorok be vannak jelölve. A nincs illesztésű sor egyedi tételként kerül be, ha bejelöli, "
                + "az eredeti szöveggel és mennyiséggel, ár nélkül. Az egységeltérés nem vált át mennyiséget.</html>");
        sugo.setFont(BETU);
        sugo.setBorder(new EmptyBorder(8, 10, 4, 10));

        JLabel osszeg = new JLabel(osszegzes(sorok));
        osszeg.setFont(BETU);
        osszeg.setBorder(new EmptyBorder(0, 10, 8, 10));

        final boolean[] elfogadva = {false};
        JButton biztosak = new JButton("Mindet a biztosakból");
        biztosak.setFont(BETU);
        biztosak.addActionListener(e -> {
            szerkesztesLezar(tabla);
            for (GipszKoltsegvetesSor sor : sorok) {
                if (sor == null) {
                    continue;
                }
                sor.elfogadva = sor.biztos && sor.javasoltNormaId > 0;
            }
            modell.fireTableDataChanged();
            osszeg.setText(osszegzes(sorok));
        });
        JButton beemel = new JButton("Beemelés");
        beemel.setFont(BETU);
        beemel.addActionListener(e -> {
            szerkesztesLezar(tabla);
            if (bejelolt(sorok) == 0) {
                JOptionPane.showMessageDialog(dialog, "Nincs bejelölt sor.", "Árazatlan költségvetés", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            elfogadva[0] = true;
            dialog.dispose();
        });
        JButton megse = new JButton("Mégse");
        megse.setFont(BETU);
        megse.addActionListener(e -> dialog.dispose());

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        gombok.add(biztosak);
        gombok.add(beemel);
        gombok.add(megse);

        JPanel eszaki = new JPanel(new BorderLayout());
        eszaki.add(sugo, BorderLayout.NORTH);
        eszaki.add(osszeg, BorderLayout.SOUTH);

        JScrollPane gorgeto = new JScrollPane(tabla);
        gorgeto.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        dialog.getContentPane().add(eszaki, BorderLayout.NORTH);
        dialog.getContentPane().add(gorgeto, BorderLayout.CENTER);
        dialog.getContentPane().add(gombok, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(beemel);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setSize(1120, 560);
        dialog.setMinimumSize(new Dimension(860, 420));
        dialog.setLocationRelativeTo(szulo);
        dialog.setVisible(true);
        return elfogadva[0];
    }

    private static void szerkesztesLezar(JTable tabla) {
        if (tabla.isEditing() && tabla.getCellEditor() != null) {
            tabla.getCellEditor().stopCellEditing();
        }
    }

    private static int bejelolt(List<GipszKoltsegvetesSor> sorok) {
        int db = 0;
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor != null && sor.elfogadva) {
                db++;
            }
        }
        return db;
    }

    private static String osszegzes(List<GipszKoltsegvetesSor> sorok) {
        int biztos = 0;
        int javasolt = 0;
        int nincs = 0;
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor == null) {
                continue;
            }
            if (sor.eredetilegBiztos) {
                biztos++;
            }
            if (sor.javasoltNormaId > 0) {
                javasolt++;
            } else {
                nincs++;
            }
        }
        return "  " + sorok.size() + " sor, " + biztos + " biztos, " + javasolt + " javaslattal, " + nincs + " illesztés nélkül.";
    }

    private static String felirat(List<Valaszt> valasztasok, int id) {
        for (Valaszt valaszt : valasztasok) {
            if (valaszt.id == id) {
                return valaszt.felirat;
            }
        }
        return id <= 0 ? "— egyedi tétel —" : "Norma #" + id;
    }

    private static List<Valaszt> valasztasok(List<GipszNorma> normak) {
        List<Valaszt> lista = new ArrayList<>();
        lista.add(new Valaszt(0, "— egyedi tétel —"));
        if (normak == null) {
            return lista;
        }
        java.util.Set<String> nevek = new java.util.HashSet<>();
        java.util.Set<String> dupla = new java.util.HashSet<>();
        for (GipszNorma norma : normak) {
            if (norma == null || !norma.aktiv) {
                continue;
            }
            String nev = norma.nev == null ? "" : norma.nev.trim();
            if (!nevek.add(nev)) {
                dupla.add(nev);
            }
        }
        for (GipszNorma norma : normak) {
            if (norma == null || !norma.aktiv || norma.id <= 0) {
                continue;
            }
            lista.add(new Valaszt(norma.id, normaFelirat(norma, dupla)));
        }
        return lista;
    }

    private static String normaFelirat(GipszNorma norma, java.util.Set<String> duplaNevek) {
        String nev = norma.nev == null ? "" : norma.nev.trim();
        String egyseg = norma.egyseg == null ? "" : norma.egyseg.trim();
        String alap = nev.isEmpty() ? ("Norma #" + norma.id) : nev;
        if (!egyseg.isEmpty()) {
            alap = alap + " (" + egyseg + ")";
        }
        String nevKulcs = norma.nev == null ? "" : norma.nev.trim();
        if (duplaNevek.contains(nevKulcs)) {
            String kat = norma.eszkozKategoria != null && !norma.eszkozKategoria.isBlank()
                    ? norma.eszkozKategoria.trim()
                    : (norma.kategoria == null ? "" : norma.kategoria.trim());
            if (!kat.isEmpty()) {
                return kat + " — " + alap;
            }
        }
        if (norma.kod != null && !norma.kod.isBlank()) {
            return norma.kod.trim() + "  " + alap;
        }
        return alap;
    }

    private static final class Valaszt {
        final int id;
        final String felirat;

        Valaszt(int id, String felirat) {
            this.id = id;
            this.felirat = felirat == null ? "" : felirat;
        }

        @Override
        public String toString() {
            return felirat;
        }
    }

    private static final class Modell extends AbstractTableModel {
        private final String[] fej = {"Eredeti szöveg", "Mennyiség", "Egység", "Javasolt norma", "Bizonyosság", "Elfogadva"};
        private final List<GipszKoltsegvetesSor> sorok;
        private final List<GipszNorma> normak;

        Modell(List<GipszKoltsegvetesSor> sorok, List<GipszNorma> normak) {
            this.sorok = sorok;
            this.normak = normak == null ? List.of() : normak;
        }

        GipszKoltsegvetesSor sor(int row) {
            if (row < 0 || row >= sorok.size()) {
                return null;
            }
            return sorok.get(row);
        }

        @Override
        public int getRowCount() {
            return sorok.size();
        }

        @Override
        public int getColumnCount() {
            return fej.length;
        }

        @Override
        public String getColumnName(int column) {
            return fej[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            if (column == 5) {
                return Boolean.class;
            }
            if (column == 3) {
                return Integer.class;
            }
            return String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 3 || column == 5;
        }

        @Override
        public Object getValueAt(int row, int column) {
            GipszKoltsegvetesSor sor = sor(row);
            if (sor == null) {
                return "";
            }
            switch (column) {
                case 0:
                    return sor.eredeti == null ? "" : sor.eredeti;
                case 1:
                    return GipszArajanlatAblak.szam(sor.mennyiseg);
                case 2:
                    return sor.egyseg == null || sor.egyseg.isBlank() ? "—" : sor.egyseg;
                case 3:
                    return sor.javasoltNormaId;
                case 4:
                    return GipszKoltsegvetesIlleszto.bizonyossagFelirat(sor);
                case 5:
                    return sor.elfogadva;
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            GipszKoltsegvetesSor sor = sor(row);
            if (sor == null) {
                return;
            }
            if (column == 5) {
                sor.elfogadva = Boolean.TRUE.equals(value);
            } else if (column == 3) {
                int id = value instanceof Number ? ((Number) value).intValue() : 0;
                GipszKoltsegvetesIlleszto.felhasznaloValaszt(sor, id, normak);
            }
            fireTableRowsUpdated(row, row);
        }
    }

    private static final class NormaSzerkeszto extends javax.swing.DefaultCellEditor {
        private final JComboBox<Valaszt> combo;
        private final List<Valaszt> valasztasok;

        NormaSzerkeszto(List<Valaszt> valasztasok) {
            super(new JComboBox<>(valasztasok.toArray(new Valaszt[0])));
            this.combo = (JComboBox<Valaszt>) getComponent();
            this.combo.setEditable(true);
            this.combo.setFont(BETU);
            this.valasztasok = valasztasok;
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            Component comp = super.getTableCellEditorComponent(table, value, isSelected, row, column);
            int id = value instanceof Number ? ((Number) value).intValue() : 0;
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (combo.getItemAt(i).id == id) {
                    combo.setSelectedIndex(i);
                    break;
                }
            }
            return comp;
        }

        @Override
        public Object getCellEditorValue() {
            Object szerkesztett = combo.getEditor().getItem();
            if (szerkesztett instanceof Valaszt) {
                return ((Valaszt) szerkesztett).id;
            }
            String szoveg = szerkesztett == null ? "" : szerkesztett.toString().trim();
            if (szoveg.isEmpty() || szoveg.startsWith("—")) {
                return 0;
            }
            Valaszt pontos = null;
            Valaszt reszleges = null;
            String keres = szoveg.toLowerCase(new java.util.Locale("hu", "HU"));
            for (Valaszt valaszt : valasztasok) {
                if (valaszt.felirat.equalsIgnoreCase(szoveg)) {
                    pontos = valaszt;
                    break;
                }
                if (reszleges == null && valaszt.id > 0 && valaszt.felirat.toLowerCase(new java.util.Locale("hu", "HU")).contains(keres)) {
                    reszleges = valaszt;
                }
            }
            if (pontos != null) {
                return pontos.id;
            }
            if (reszleges != null) {
                return reszleges.id;
            }
            Object kijelolt = combo.getSelectedItem();
            if (kijelolt instanceof Valaszt) {
                return ((Valaszt) kijelolt).id;
            }
            return 0;
        }
    }
}
