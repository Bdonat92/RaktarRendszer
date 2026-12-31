package MunkaKezeles.gipszarajanlat;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

/**
 * Felülvizsgálat, mielőtt az árazatlan sorok a kalkulációba kerülnének.
 * A kijelölt tételek eleve be vannak jelölve. A nincs illesztésű sor
 * egyedi tételként megy tovább, hacsak a pipát le nem veszik.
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
                "Külső fájl felülvizsgálata", Dialog.ModalityType.APPLICATION_MODAL);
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
        int[] szel = {130, 340, 90, 80, 320, 150, 90};
        for (int i = 0; i < szel.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(szel[i]);
        }
        DefaultTableCellRenderer jobb = new DefaultTableCellRenderer();
        jobb.setHorizontalAlignment(JLabel.RIGHT);
        tabla.getColumnModel().getColumn(2).setCellRenderer(jobb);
        tabla.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            private final JButton gomb = new JButton();

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                int id = value instanceof Number ? ((Number) value).intValue() : 0;
                gomb.setText(felirat(valasztasok, id));
                gomb.setFont(BETU);
                gomb.setHorizontalAlignment(SwingConstants.LEFT);
                gomb.setMargin(new Insets(1, 8, 1, 8));
                gomb.setFocusable(false);
                gomb.setOpaque(true);
                gomb.setContentAreaFilled(true);
                if (isSelected) {
                    gomb.setBackground(table.getSelectionBackground());
                    gomb.setForeground(table.getSelectionForeground());
                } else {
                    gomb.setForeground(table.getForeground());
                    gomb.setBackground(Color.WHITE);
                }
                return gomb;
            }
        });

        JLabel sugo = new JLabel("<html>A kijelölt tételek be vannak jelölve, és beemeléskor mind bekerülnek. "
                + "A javasolt normára kattintva a normafa nyílik. "
                + "A nincs illesztésű sor egyedi tételként kerül be, az eredeti szöveggel és mennyiséggel, ár nélkül. "
                + "A pipát levenni csak akkor kell, ha a sort mégsem kéri. Az egységeltérés nem vált át mennyiséget. "
                + "A Forrássor a munkalap és az Excel/CSV sor.</html>");
        sugo.setFont(BETU);
        sugo.setBorder(new EmptyBorder(8, 10, 4, 10));

        JLabel osszeg = new JLabel(osszegzes(sorok));
        osszeg.setFont(BETU);
        osszeg.setBorder(new EmptyBorder(0, 10, 8, 10));
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() != 1 || !SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                int viewCol = tabla.columnAtPoint(e.getPoint());
                int viewRow = tabla.rowAtPoint(e.getPoint());
                if (viewRow < 0 || viewCol < 0 || tabla.convertColumnIndexToModel(viewCol) != 4) {
                    return;
                }
                szerkesztesLezar(tabla);
                tabla.setRowSelectionInterval(viewRow, viewRow);
                int modelRow = tabla.convertRowIndexToModel(viewRow);
                GipszKoltsegvetesSor sor = modell.sor(modelRow);
                if (sor == null) {
                    return;
                }
                Integer uj = normaFa(dialog, normak, sor.javasoltNormaId);
                if (uj == null) {
                    return;
                }
                modell.setValueAt(uj, modelRow, 4);
                osszeg.setText(osszegzes(sorok));
            }
        });

        final boolean[] elfogadva = {false};
        JButton biztosak = new JButton("Mindet a biztosakból");
        biztosak.setFont(BETU);
        biztosak.addActionListener(e -> {
            szerkesztesLezar(tabla);
            mindetABiztosakbol(sorok);
            modell.fireTableDataChanged();
            osszeg.setText(osszegzes(sorok));
        });
        JButton beemel = new JButton("Beemelés");
        beemel.setFont(BETU);
        beemel.addActionListener(e -> {
            szerkesztesLezar(tabla);
            if (bejelolt(sorok) == 0) {
                JOptionPane.showMessageDialog(dialog, "Nincs bejelölt sor.", "Külső fájl felülvizsgálata", JOptionPane.INFORMATION_MESSAGE);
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
        dialog.setSize(1240, 560);
        dialog.setMinimumSize(new Dimension(860, 420));
        dialog.setLocationRelativeTo(szulo);
        dialog.setVisible(true);
        return elfogadva[0];
    }

    /**
     * A biztos sorokat bejelöli. A bizonytalan sorokon a felhasználó pipái megmaradnak.
     */
    public static void mindetABiztosakbol(List<GipszKoltsegvetesSor> sorok) {
        if (sorok == null) {
            return;
        }
        for (GipszKoltsegvetesSor sor : sorok) {
            if (sor == null) {
                continue;
            }
            if (sor.biztos && sor.javasoltNormaId > 0) {
                sor.elfogadva = true;
            }
        }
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
        private final String[] fej = {"Forrássor", "Eredeti szöveg", "Mennyiség", "Egység", "Javasolt norma",
            "Bizonyosság", "Elfogadva"};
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
            if (column == 6) {
                return Boolean.class;
            }
            if (column == 4) {
                return Integer.class;
            }
            return String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 6;
        }

        @Override
        public Object getValueAt(int row, int column) {
            GipszKoltsegvetesSor sor = sor(row);
            if (sor == null) {
                return "";
            }
            switch (column) {
                case 0:
                    return GipszKoltsegvetesAzonossag.forrasSorFelirat(sor);
                case 1:
                    return sor.eredeti == null ? "" : sor.eredeti;
                case 2:
                    return GipszArajanlatAblak.szam(sor.mennyiseg);
                case 3:
                    return sor.egyseg == null || sor.egyseg.isBlank() ? "—" : sor.egyseg;
                case 4:
                    return sor.javasoltNormaId;
                case 5:
                    return GipszKoltsegvetesIlleszto.bizonyossagFelirat(sor);
                case 6:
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
            if (column == 6) {
                sor.elfogadva = Boolean.TRUE.equals(value);
            } else if (column == 4) {
                int id = value instanceof Number ? ((Number) value).intValue() : 0;
                GipszKoltsegvetesIlleszto.felhasznaloValaszt(sor, id, normak);
            }
            fireTableRowsUpdated(row, row);
        }
    }

    /**
     * Norma választása a kalkuláció sorához is. Null, ha a felhasználó mégse-t nyom.
     * A 0 az egyedi tétel.
     */
    static Integer normaValaszt(Component szulo, List<GipszNorma> normak, int aktualisId) {
        Window ablak = szulo instanceof Window ? (Window) szulo : SwingUtilities.getWindowAncestor(szulo);
        return normaFa(ablak, normak, aktualisId);
    }

    /**
     * A tétel hozzáadásánál használt normafa. Null, ha a felhasználó mégse-t nyom.
     * A 0 az egyedi tétel.
     */
    private static Integer normaFa(Window szulo, List<GipszNorma> normak, int aktualisId) {
        List<GipszNorma> forras = normak == null ? List.of() : normak;
        JTree fa = new JTree(new DefaultTreeModel(GipszArajanlatAblak.faGyoker(forras, "")));
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        fa.setRowHeight(22);
        fa.setFont(BETU);
        fa.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                    boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
                setFont(BETU);
                if (value instanceof DefaultMutableTreeNode) {
                    Object adat = ((DefaultMutableTreeNode) value).getUserObject();
                    if (adat instanceof GipszNorma) {
                        GipszNorma n = (GipszNorma) adat;
                        setText(ures(n.kod) + "  " + ures(n.nev) + "  " + ures(n.egyseg) + "  "
                                + GipszArajanlatAblak.szam(n.oraPerEgyseg) + " óra");
                    }
                }
                return this;
            }
        });
        final Integer[] eredmeny = {null};
        JDialog valaszto = new JDialog(szulo, "Norma választása", Dialog.ModalityType.APPLICATION_MODAL);
        Runnable kivalaszt = () -> {
            Object utolso = fa.getLastSelectedPathComponent();
            if (!(utolso instanceof DefaultMutableTreeNode)) {
                JOptionPane.showMessageDialog(valaszto, "Válasszon normát a fából.", "Norma választása",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            Object adat = ((DefaultMutableTreeNode) utolso).getUserObject();
            if (!(adat instanceof GipszNorma)) {
                JOptionPane.showMessageDialog(valaszto, "Válasszon normát a fából (ne mappát).", "Norma választása",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            eredmeny[0] = ((GipszNorma) adat).id;
            valaszto.dispose();
        };
        fa.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() != 2) {
                    return;
                }
                TreePath ut = fa.getPathForLocation(e.getX(), e.getY());
                if (ut == null || !(ut.getLastPathComponent() instanceof DefaultMutableTreeNode)) {
                    return;
                }
                Object adat = ((DefaultMutableTreeNode) ut.getLastPathComponent()).getUserObject();
                if (adat instanceof GipszNorma) {
                    kivalaszt.run();
                }
            }
        });
        JTextField keres = new JTextField();
        keres.setFont(BETU);
        keres.setToolTipText("Keresés a kódban, a névben vagy a mappában");
        keres.getDocument().addDocumentListener(new DocumentListener() {
            private void szur() {
                String q = keres.getText() == null ? "" : keres.getText().trim().toLowerCase(new Locale("hu", "HU"));
                ((DefaultTreeModel) fa.getModel()).setRoot(GipszArajanlatAblak.faGyoker(forras, q));
                if (!q.isEmpty()) {
                    Object gyoker = fa.getModel().getRoot();
                    if (gyoker instanceof DefaultMutableTreeNode) {
                        DefaultMutableTreeNode csomo = (DefaultMutableTreeNode) gyoker;
                        for (int i = 0; i < csomo.getChildCount(); i++) {
                            DefaultMutableTreeNode ag = (DefaultMutableTreeNode) csomo.getChildAt(i);
                            if (ag.getChildCount() > 0) {
                                fa.expandPath(new TreePath(ag.getPath()));
                            }
                        }
                    }
                }
                kijeloli(fa, aktualisId);
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                szur();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                szur();
            }
        });
        kijeloli(fa, aktualisId);
        JButton egyedi = new JButton("Egyedi tétel");
        egyedi.setFont(BETU);
        egyedi.addActionListener(e -> {
            eredmeny[0] = 0;
            valaszto.dispose();
        });
        JButton kivalasztGomb = new JButton("Kiválaszt");
        kivalasztGomb.setFont(BETU);
        kivalasztGomb.addActionListener(e -> kivalaszt.run());
        JButton megse = new JButton("Mégse");
        megse.setFont(BETU);
        megse.addActionListener(e -> valaszto.dispose());
        JPanel gombok = new JPanel(new BorderLayout());
        JPanel bal = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bal.add(egyedi);
        JPanel jobb = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        jobb.add(kivalasztGomb);
        jobb.add(megse);
        gombok.add(bal, BorderLayout.WEST);
        gombok.add(jobb, BorderLayout.EAST);
        JPanel tartalom = new JPanel(new BorderLayout(0, 6));
        tartalom.setBorder(new EmptyBorder(8, 8, 8, 8));
        tartalom.add(keres, BorderLayout.NORTH);
        tartalom.add(new JScrollPane(fa), BorderLayout.CENTER);
        tartalom.add(gombok, BorderLayout.SOUTH);
        valaszto.setContentPane(tartalom);
        valaszto.getRootPane().setDefaultButton(kivalasztGomb);
        valaszto.getRootPane().registerKeyboardAction(e -> valaszto.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        valaszto.setSize(560, 640);
        valaszto.setLocationRelativeTo(szulo);
        valaszto.setVisible(true);
        return eredmeny[0];
    }

    private static void kijeloli(JTree fa, int id) {
        if (id <= 0) {
            return;
        }
        Object gyoker = fa.getModel().getRoot();
        if (!(gyoker instanceof DefaultMutableTreeNode)) {
            return;
        }
        DefaultMutableTreeNode talalat = keresNorma((DefaultMutableTreeNode) gyoker, id);
        if (talalat == null) {
            return;
        }
        TreePath ut = new TreePath(talalat.getPath());
        fa.setSelectionPath(ut);
        fa.scrollPathToVisible(ut);
    }

    private static DefaultMutableTreeNode keresNorma(DefaultMutableTreeNode csomo, int id) {
        Object adat = csomo.getUserObject();
        if (adat instanceof GipszNorma && ((GipszNorma) adat).id == id) {
            return csomo;
        }
        for (int i = 0; i < csomo.getChildCount(); i++) {
            DefaultMutableTreeNode talalat = keresNorma((DefaultMutableTreeNode) csomo.getChildAt(i), id);
            if (talalat != null) {
                return talalat;
            }
        }
        return null;
    }

    private static String ures(String szoveg) {
        return szoveg == null ? "" : szoveg;
    }
}
