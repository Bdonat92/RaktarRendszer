package MunkaKezeles.gipszarajanlat;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

/**
 * Tétel- és fejezetválasztó az oszlopazonosítás után, a normaillesztés előtt.
 * Az összesítő sor látszik, de nem jelölhető.
 */
public final class GipszKoltsegvetesValasztoDialog {

    private static final Font BETU = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Color SZURKE = new Color(120, 120, 120);

    private GipszKoltsegvetesValasztoDialog() {
    }

    /**
     * A kijelölt tételek. null, ha a felhasználó megszakította.
     * Üres lista nincs: Tovább csak legalább egy tétellel.
     */
    public static List<GipszKoltsegvetesSor> mutat(Component szulo, GipszKoltsegvetesOlvaso.ValasztasiLap lap) {
        if (lap == null || lap.sorok == null || lap.sorok.isEmpty()) {
            return null;
        }
        GipszKoltsegvetesValaszto.Csomopont gyoker = GipszKoltsegvetesValaszto.fa(lap);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(szulo),
                "Tételek kiválasztása", Dialog.ModalityType.APPLICATION_MODAL);

        JTextField keres = new JTextField();
        keres.setFont(BETU);
        JCheckBox csakKijelolt = new JCheckBox("Csak a kijelöltek");
        csakKijelolt.setFont(BETU);
        JCheckBox gipszSzuro = new JCheckBox("Gipszkarton jellegű javaslat");
        gipszSzuro.setFont(BETU);
        gipszSzuro.setToolTipText("Csak szűrő. A többi szakma tétele egyedi tételként továbbra is kijelölhető.");

        DefaultMutableTreeNode swingGyoker = swingFa(gyoker, "", false, false);
        DefaultTreeModel modell = new DefaultTreeModel(swingGyoker);
        JTree fa = new JTree(modell);
        fa.setRootVisible(true);
        fa.setShowsRootHandles(true);
        fa.setRowHeight(24);
        fa.setFont(BETU);
        fa.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                    boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
                setFont(BETU);
                GipszKoltsegvetesValaszto.Csomopont cs = csomopont(value);
                if (cs == null) {
                    return this;
                }
                String jel = cs.valaszthato() ? (cs.bejelolve ? "☑ " : "☐ ") : "    ";
                setText(jel + cs.cimke + extra(cs));
                if (!cs.valaszthato()) {
                    setForeground(SZURKE);
                } else if (!selected) {
                    setForeground(Color.BLACK);
                }
                return this;
            }
        });
        kibont(fa);

        JLabel osszeg = new JLabel(osszegzes(gyoker));
        osszeg.setFont(BETU);
        osszeg.setBorder(new EmptyBorder(4, 10, 4, 10));

        Runnable ujraepit = () -> {
            String q = keres.getText();
            DefaultMutableTreeNode uj = swingFa(gyoker, q, csakKijelolt.isSelected(), gipszSzuro.isSelected());
            modell.setRoot(uj);
            kibont(fa);
            osszeg.setText(osszegzes(gyoker));
        };
        keres.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                ujraepit.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ujraepit.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ujraepit.run();
            }
        });
        csakKijelolt.addActionListener(e -> ujraepit.run());
        gipszSzuro.addActionListener(e -> ujraepit.run());

        fa.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                TreePath path = fa.getPathForLocation(e.getX(), e.getY());
                if (path == null) {
                    return;
                }
                GipszKoltsegvetesValaszto.Csomopont cs = csomopont(path.getLastPathComponent());
                if (cs == null || !cs.valaszthato()) {
                    return;
                }
                GipszKoltsegvetesValaszto.fejezetBejelol(cs, !cs.bejelolve);
                GipszKoltsegvetesValaszto.frissitSzuloket(gyoker);
                ujraepit.run();
            }
        });

        final List<GipszKoltsegvetesSor>[] eredmeny = listTar();
        JButton minden = new JButton("Minden tétel a mi munkánk");
        minden.setFont(BETU);
        minden.addActionListener(e -> {
            GipszKoltsegvetesValaszto.mindenTetel(gyoker, true);
            ujraepit.run();
        });
        JButton tovabb = new JButton("Tovább");
        tovabb.setFont(BETU);
        tovabb.addActionListener(e -> {
            List<GipszKoltsegvetesSor> kivalasztott = GipszKoltsegvetesValaszto.kivalasztottTetelek(gyoker);
            if (kivalasztott.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nincs kijelölt tétel.",
                        "Tételek kiválasztása", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            eredmeny[0] = kivalasztott;
            dialog.dispose();
        });
        JButton megse = new JButton("Mégse");
        megse.setFont(BETU);
        megse.addActionListener(e -> dialog.dispose());

        JPanel szurok = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        szurok.add(new JLabel("Keresés:"));
        keres.setPreferredSize(new Dimension(220, 26));
        szurok.add(keres);
        szurok.add(csakKijelolt);
        szurok.add(gipszSzuro);

        JLabel sugo = new JLabel("<html>Jelölje ki a fejezeteket vagy a tételeket. A fejezet a hozzá tartozó "
                + "árazható tételeket jelöli. Az összesítő, áthozat, áfa és üres sor látszik, de nem jelölhető. "
                + "A 0 mennyiségű tétel kijelölhető. A gipszkarton javaslat csak szűrő.</html>");
        sugo.setFont(BETU);
        sugo.setBorder(new EmptyBorder(8, 10, 4, 10));

        JPanel eszaki = new JPanel(new BorderLayout());
        eszaki.add(sugo, BorderLayout.NORTH);
        eszaki.add(szurok, BorderLayout.SOUTH);

        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        gombok.add(minden);
        gombok.add(tovabb);
        gombok.add(megse);

        JPanel also = new JPanel(new BorderLayout());
        also.add(osszeg, BorderLayout.WEST);
        also.add(gombok, BorderLayout.EAST);

        JScrollPane gorgeto = new JScrollPane(fa);
        gorgeto.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        dialog.getContentPane().add(eszaki, BorderLayout.NORTH);
        dialog.getContentPane().add(gorgeto, BorderLayout.CENTER);
        dialog.getContentPane().add(also, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(tovabb);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setSize(980, 620);
        dialog.setMinimumSize(new Dimension(760, 460));
        dialog.setLocationRelativeTo(szulo);
        dialog.setVisible(true);
        return eredmeny[0];
    }

    @SuppressWarnings("unchecked")
    private static List<GipszKoltsegvetesSor>[] listTar() {
        return new List[1];
    }

    private static DefaultMutableTreeNode swingFa(GipszKoltsegvetesValaszto.Csomopont csomopont,
            String keres, boolean csakKijelolt, boolean csakGipsz) {
        DefaultMutableTreeNode node = new DefaultMutableTreeNode(csomopont);
        if (csomopont == null) {
            return node;
        }
        for (GipszKoltsegvetesValaszto.Csomopont gyerek : csomopont.gyerekek) {
            if (!GipszKoltsegvetesValaszto.latszik(gyerek, keres, csakKijelolt, csakGipsz)) {
                continue;
            }
            node.add(swingFa(gyerek, keres, csakKijelolt, csakGipsz));
        }
        return node;
    }

    private static GipszKoltsegvetesValaszto.Csomopont csomopont(Object value) {
        if (!(value instanceof DefaultMutableTreeNode)) {
            return null;
        }
        Object adat = ((DefaultMutableTreeNode) value).getUserObject();
        return adat instanceof GipszKoltsegvetesValaszto.Csomopont
                ? (GipszKoltsegvetesValaszto.Csomopont) adat : null;
    }

    private static String extra(GipszKoltsegvetesValaszto.Csomopont cs) {
        if (cs.tipus == GipszKoltsegvetesValaszto.Tipus.GYOKER || cs.tipus == GipszKoltsegvetesValaszto.Tipus.FEJEZET) {
            int db = GipszKoltsegvetesValaszto.tetelDb(cs);
            int ki = GipszKoltsegvetesValaszto.kivalasztottDb(cs);
            return "    " + ki + " / " + db + " tétel";
        }
        return "";
    }

    private static String osszegzes(GipszKoltsegvetesValaszto.Csomopont gyoker) {
        int ki = GipszKoltsegvetesValaszto.kivalasztottDb(gyoker);
        int db = GipszKoltsegvetesValaszto.tetelDb(gyoker);
        return "  " + ki + " tétel kijelölve a " + db + "-ból.";
    }

    private static void kibont(JTree fa) {
        for (int i = 0; i < fa.getRowCount(); i++) {
            fa.expandRow(i);
        }
    }
}
