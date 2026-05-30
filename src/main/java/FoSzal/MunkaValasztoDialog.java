package FoSzal;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;

/**
 * Felugró ablak: ugyanaz a fa-struktúra, mint a „Munkák listája” nézetben ({@link Funkciok#MunkaListaLeker}).
 */
public final class MunkaValasztoDialog extends JDialog {

    private final KezeloFelulet fo;
    private final JTree tree = new JTree();
    private String selectedMunkaId;

    private MunkaValasztoDialog(Window owner, KezeloFelulet fo, String sqlFeltetel, String cim) {
        super(owner, cim == null ? "Munka kiválasztása" : cim, ModalityType.APPLICATION_MODAL);
        this.fo = fo;
        Funkciok.MunkaListaLeker(fo, tree, sqlFeltetel != null ? sqlFeltetel : "allapot='2'");

        JLabel fejlec = new JLabel("Válasszon munkát a fában (egy klikk a munkára vagy OK).");
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                TreePath path = tree.getClosestPathForLocation(e.getX(), e.getY());
                if (path == null) {
                    return;
                }
                DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
                if (!node.isLeaf()) {
                    tree.expandPath(path);
                    return;
                }
                if (e.getClickCount() != 1) {
                    return;
                }
                tree.setSelectionPath(path);
                probalKivalaszt();
            }
        });

        JButton btnOk = new JButton("OK");
        JButton btnMegse = new JButton("Mégse");
        btnOk.addActionListener(e -> probalKivalaszt());
        btnMegse.addActionListener(e -> {
            selectedMunkaId = null;
            dispose();
        });

        JPanel also = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        also.add(btnOk);
        also.add(btnMegse);

        JPanel tartalom = new JPanel(new BorderLayout(6, 6));
        tartalom.add(fejlec, BorderLayout.NORTH);
        tartalom.add(new JScrollPane(tree), BorderLayout.CENTER);
        tartalom.add(also, BorderLayout.SOUTH);

        setContentPane(tartalom);
        setPreferredSize(new Dimension(560, 440));
        pack();
        setLocationRelativeTo(owner);
    }

    private void probalKivalaszt() {
        TreePath path = tree.getSelectionPath();
        String id = Funkciok.munkaIdFaKivalasztasbol(fo, path);
        if (id == null || id.isEmpty()) {
            fo.InfoPanel("Válasszon egy konkrét munkát (nem csoportosító csomópontot).");
            return;
        }
        selectedMunkaId = id;
        dispose();
    }

    /**
     * @param sqlFeltetel pl. {@code allapot='2'} — ugyanaz, mint a raktár „projekt választó”
     * @return munka id vagy null
     */
    public static String showDialog(Window owner, KezeloFelulet fo, String sqlFeltetel, String ablakCim) {
        MunkaValasztoDialog d = new MunkaValasztoDialog(owner, fo, sqlFeltetel, ablakCim);
        d.setVisible(true);
        return d.selectedMunkaId;
    }
}