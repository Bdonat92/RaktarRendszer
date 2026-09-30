package RajzKezeles;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

/**
 * Előnézet jóváhagyása, csoportfa szerkesztése.
 */
public final class NyomvonalTervDialog {

    private NyomvonalTervDialog() {
    }

    public static void mutat(Tervezo alap, NyomvonalTerv terv) {
        JDialog dlg = new JDialog(alap.FoAblak, "Nyomvonal tervezése", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Csoportok");
        for (Helyiseg h : terv.helyisegek) {
            DefaultMutableTreeNode sz = new DefaultMutableTreeNode(h.nev);
            for (NyomvonalCsoport g : terv.csoportok) {
                if (g.helyisegId == h.id) {
                    sz.add(new DefaultMutableTreeNode(g));
                }
            }
            if (sz.getChildCount() > 0) {
                gyoker.add(sz);
            }
        }
        for (NyomvonalCsoport g : terv.csoportok) {
            boolean van = false;
            for (int i = 0; i < gyoker.getChildCount(); i++) {
                DefaultMutableTreeNode n = (DefaultMutableTreeNode) gyoker.getChildAt(i);
                for (int j = 0; j < n.getChildCount(); j++) {
                    if (((DefaultMutableTreeNode) n.getChildAt(j)).getUserObject() == g) {
                        van = true;
                    }
                }
            }
            if (!van) {
                gyoker.add(new DefaultMutableTreeNode(g));
            }
        }
        JTree tree = new JTree(new DefaultTreeModel(gyoker));
        tree.setRootVisible(true);
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mutatCsoportMenu(e, tree, alap, terv);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                mutatCsoportMenu(e, tree, alap, terv);
            }
        });
        JPanel gombok = new JPanel();
        JButton alkalmaz = new JButton("Alkalmaz");
        JButton megse = new JButton("Mégsem");
        alkalmaz.addActionListener(e -> {
            int db = NyomvonalRajzolasService.alkalmaz(alap, terv);
            ((TervRajz) alap.TervRajzLabel).nyomvonalTerv = null;
            alap.TervRajzLabel.repaint();
            alap.frissitAllapotUzenet("Nyomvonal-terv alkalmazva (" + db + " szakasz).");
            dlg.dispose();
        });
        megse.addActionListener(e -> {
            ((TervRajz) alap.TervRajzLabel).nyomvonalTerv = null;
            alap.TervRajzLabel.repaint();
            dlg.dispose();
        });
        dlg.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                if (alap.TervRajzLabel instanceof TervRajz r && r.nyomvonalTerv == terv) {
                    r.nyomvonalTerv = null;
                    r.repaint();
                }
            }
        });
        gombok.add(alkalmaz);
        gombok.add(megse);
        String inf = terv.helyisegek.size() + " helyiség, " + terv.csoportok.size() + " csoport. "
                + "Jobb klikk: kihagyás / lánc. Az alaprajzon szaggatott előnézet.";
        dlg.getContentPane().add(new javax.swing.JLabel(inf), BorderLayout.NORTH);
        dlg.getContentPane().add(new JScrollPane(tree), BorderLayout.CENTER);
        dlg.getContentPane().add(gombok, BorderLayout.SOUTH);
        dlg.setPreferredSize(new Dimension(480, 420));
        dlg.pack();
        dlg.setLocationRelativeTo(alap);
        dlg.setVisible(true);
    }

    private static void mutatCsoportMenu(MouseEvent e, JTree tree, Tervezo alap, NyomvonalTerv terv) {
        if (!e.isPopupTrigger()) {
            return;
        }
        TreePath path = tree.getPathForLocation(e.getX(), e.getY());
        if (path == null) {
            return;
        }
        tree.setSelectionPath(path);
        Object uo = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
        if (!(uo instanceof NyomvonalCsoport g)) {
            return;
        }
        JPopupMenu pop = new JPopupMenu();
        JMenuItem kihagy = new JMenuItem(g.kihagy ? "Vedd vissza a kihagyást" : "Hagyja ki");
        kihagy.addActionListener(ev -> {
            g.kihagy = !g.kihagy;
            NyomvonalTervezoService.ujraszamol(alap, terv);
            tree.repaint();
        });
        JMenuItem neLanc = new JMenuItem(g.neLancolj ? "Láncold a dugaljakat" : "Ne láncold, kösd a dobozhoz");
        neLanc.addActionListener(ev -> {
            g.neLancolj = !g.neLancolj;
            NyomvonalTervezoService.ujraszamol(alap, terv);
        });
        pop.add(kihagy);
        pop.add(neLanc);
        pop.show(tree, e.getX(), e.getY());
    }
}
