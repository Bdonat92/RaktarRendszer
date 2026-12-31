package MunkaKezeles.gipszarajanlat;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.AbstractAction;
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
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeCellRenderer;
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
        fa.setRowHeight(26);
        fa.setFont(BETU);
        fa.setCellRenderer(new JeloloRenderer());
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
        Runnable jelolesUtan = () -> {
            if (csakKijelolt.isSelected()) {
                ujraepit.run();
            } else {
                fa.repaint();
                osszeg.setText(osszegzes(gyoker));
            }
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
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                TreePath path = fa.getPathForLocation(e.getX(), e.getY());
                if (path == null) {
                    return;
                }
                Rectangle bounds = fa.getPathBounds(path);
                if (bounds != null && e.getX() < bounds.x) {
                    return;
                }
                if (jelol(gyoker, path)) {
                    fa.setSelectionPath(path);
                    jelolesUtan.run();
                }
            }
        });
        fa.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "tetelJelol");
        fa.getActionMap().put("tetelJelol", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TreePath path = fa.getSelectionPath();
                if (path != null && jelol(gyoker, path)) {
                    jelolesUtan.run();
                }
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

    private static boolean jelol(GipszKoltsegvetesValaszto.Csomopont gyoker, TreePath path) {
        GipszKoltsegvetesValaszto.Csomopont cs = csomopont(path.getLastPathComponent());
        if (cs == null || !cs.valaszthato()) {
            return false;
        }
        boolean be = GipszKoltsegvetesValaszto.jelAllapot(cs) != 2;
        GipszKoltsegvetesValaszto.fejezetBejelol(cs, be);
        GipszKoltsegvetesValaszto.frissitSzuloket(gyoker);
        return true;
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

    private static final class JeloloRenderer extends JPanel implements TreeCellRenderer {
        private final JeloloDoboz doboz = new JeloloDoboz();
        private final JLabel cimke = new JLabel();

        JeloloRenderer() {
            super(new BorderLayout(6, 0));
            setOpaque(true);
            doboz.setPreferredSize(new Dimension(22, 22));
            cimke.setFont(BETU);
            add(doboz, BorderLayout.WEST);
            add(cimke, BorderLayout.CENTER);
        }

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                boolean leaf, int row, boolean hasFocus) {
            GipszKoltsegvetesValaszto.Csomopont cs = csomopont(value);
            int allapot = GipszKoltsegvetesValaszto.jelAllapot(cs);
            doboz.setVisible(allapot >= 0);
            doboz.allapot = Math.max(allapot, 0);
            doboz.engedelyezett = cs != null && cs.valaszthato();
            cimke.setText(cs == null ? String.valueOf(value) : cs.cimke + extra(cs));
            Color hatter = selected
                    ? szin("Tree.selectionBackground", new Color(184, 207, 229))
                    : (tree.getBackground() == null ? Color.WHITE : tree.getBackground());
            setBackground(hatter);
            doboz.setBackground(hatter);
            if (cs != null && !cs.valaszthato()) {
                cimke.setForeground(SZURKE);
            } else if (selected) {
                cimke.setForeground(szin("Tree.selectionForeground", Color.BLACK));
            } else {
                cimke.setForeground(Color.BLACK);
            }
            return this;
        }

        private static Color szin(String kulcs, Color tartalek) {
            Color szin = UIManager.getColor(kulcs);
            return szin == null ? tartalek : szin;
        }
    }

    private static final class JeloloDoboz extends JComponent {
        int allapot;
        boolean engedelyezett = true;

        JeloloDoboz() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int meret = 15;
            int x = Math.max(0, (getWidth() - meret) / 2);
            int y = Math.max(0, (getHeight() - meret) / 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x, y, meret, meret);
            g2.setColor(engedelyezett ? new Color(50, 50, 50) : SZURKE);
            g2.drawRect(x, y, meret, meret);
            if (allapot == 2) {
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x + 3, y + 8, x + 6, y + 11);
                g2.drawLine(x + 6, y + 11, x + 12, y + 4);
            } else if (allapot == 1) {
                g2.fillRect(x + 3, y + 6, meret - 6, 3);
            }
            g2.dispose();
        }
    }
}
