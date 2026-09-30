package RajzKezeles;

import FoSzal.Mysql;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

/**
 * Előnézet, csoportszűrés, kötés- és kábel-szerkesztés.
 */
public final class NyomvonalTervDialog {

    private NyomvonalTervDialog() {
    }

    public static void mutat(Tervezo alap, NyomvonalTerv terv) {
        JDialog dlg = new JDialog(alap.FoAblak, "Nyomvonal tervezése", false);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        DefaultTreeModel model = new DefaultTreeModel(epitFa(terv));
        JTree tree = new JTree(model);
        tree.setRootVisible(true);
        bontKi(tree);
        tree.addTreeSelectionListener((TreeSelectionEvent e) -> {
            TreePath p = tree.getSelectionPath();
            terv.kivalasztottCsoport = null;
            terv.kivalasztottEl = null;
            if (p != null) {
                DefaultMutableTreeNode n = (DefaultMutableTreeNode) p.getLastPathComponent();
                Object uo = n.getUserObject();
                if (uo instanceof NyomvonalCsoport g) {
                    terv.kivalasztottCsoport = g;
                } else if (uo instanceof NyomvonalEl el) {
                    terv.kivalasztottEl = el;
                    Object pu = ((DefaultMutableTreeNode) n.getParent()).getUserObject();
                    if (pu instanceof NyomvonalCsoport g) {
                        terv.kivalasztottCsoport = g;
                    }
                } else if (n.getParent() instanceof DefaultMutableTreeNode szulo
                        && szulo.getUserObject() instanceof NyomvonalCsoport g) {
                    terv.kivalasztottCsoport = g;
                }
            }
            alap.TervRajzLabel.repaint();
        });
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mutatMenu(e, tree, model, alap, terv);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                mutatMenu(e, tree, model, alap, terv);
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
        long doboz = terv.osszesCsomopont.stream().filter(c -> c.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ).count();
        String inf = "<html>Kattints egy mappára: csak az látszik. Jobb klikk: kötés törlése/hozzáadása, "
                + "kábel (NYM, védőcső) választása. Lámpa a kötődobozból. "
                + terv.helyisegek.size() + " helyiség, " + doboz + " kötődoboz.</html>";
        dlg.getContentPane().add(new JLabel(inf), BorderLayout.NORTH);
        dlg.getContentPane().add(new JScrollPane(tree), BorderLayout.CENTER);
        dlg.getContentPane().add(gombok, BorderLayout.SOUTH);
        dlg.setPreferredSize(new Dimension(620, 560));
        dlg.pack();
        dlg.setLocationRelativeTo(alap);
        dlg.setVisible(true);
    }

    private static void bontKi(JTree tree) {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
    }

    private static DefaultMutableTreeNode epitFa(NyomvonalTerv terv) {
        DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Összes csoport (kattints egy mappára)");
        for (Helyiseg h : terv.helyisegek) {
            DefaultMutableTreeNode sz = new DefaultMutableTreeNode(h.nev);
            for (NyomvonalCsoport g : terv.csoportok) {
                if (g.helyisegId == h.id) {
                    sz.add(csoportNode(g));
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
                gyoker.add(csoportNode(g));
            }
        }
        return gyoker;
    }

    private static DefaultMutableTreeNode csoportNode(NyomvonalCsoport g) {
        DefaultMutableTreeNode n = new DefaultMutableTreeNode(g);
        if (g.hub != null) {
            n.add(new DefaultMutableTreeNode("Kötődoboz: " + g.hub.rovidNev()));
        }
        for (NyomvonalEl el : g.elek) {
            n.add(new DefaultMutableTreeNode(el));
        }
        if (g.elek.isEmpty()) {
            n.add(new DefaultMutableTreeNode("(nincs kötés)"));
        }
        return n;
    }

    private static void mutatMenu(MouseEvent e, JTree tree, DefaultTreeModel model,
            Tervezo alap, NyomvonalTerv terv) {
        if (!e.isPopupTrigger()) {
            return;
        }
        TreePath path = tree.getPathForLocation(e.getX(), e.getY());
        if (path == null) {
            return;
        }
        tree.setSelectionPath(path);
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
        Object uo = node.getUserObject();
        JPopupMenu pop = new JPopupMenu();
        if (uo instanceof NyomvonalCsoport g) {
            csoportMenu(pop, g, tree, model, alap, terv);
        } else if (uo instanceof NyomvonalEl el) {
            Object pu = ((DefaultMutableTreeNode) node.getParent()).getUserObject();
            if (pu instanceof NyomvonalCsoport g) {
                elMenu(pop, g, el, tree, model, alap, terv);
            }
        }
        if (pop.getComponentCount() > 0) {
            pop.show(tree, e.getX(), e.getY());
        }
    }

    private static void csoportMenu(JPopupMenu pop, NyomvonalCsoport g, JTree tree, DefaultTreeModel model,
            Tervezo alap, NyomvonalTerv terv) {
        JMenuItem kihagy = new JMenuItem(g.kihagy ? "Vedd vissza a kihagyást" : "Hagyja ki");
        kihagy.addActionListener(ev -> {
            g.kihagy = !g.kihagy;
            NyomvonalTervezoService.frissitGeometriat(alap, terv);
            ujraFa(tree, model, terv);
        });
        JMenuItem neLanc = new JMenuItem(g.neLancolj ? "Láncold a dugaljakat" : "Ne láncold, kösd a dobozhoz");
        neLanc.addActionListener(ev -> {
            g.neLancolj = !g.neLancolj;
            g.keziTopologia = false;
            NyomvonalTervezoService.ujraszamol(alap, terv);
            ujraFa(tree, model, terv);
        });
        JMenuItem ujKotes = new JMenuItem("Új kötés…");
        ujKotes.addActionListener(ev -> ujKotes(g, alap, terv, tree, model));
        JMenuItem kabel = new JMenuItem("Csoport kábele…");
        kabel.addActionListener(ev -> {
            Tervezo.TobbEszkozNyomvonalNode fa = valasztKabelt(alap, g.kabelFa, g.osztaly);
            if (fa != null) {
                g.kabelFa = fa;
                for (NyomvonalEl el : g.elek) {
                    if (el.kabelFa == null) {
                        el.kabelFa = fa.masolat();
                    }
                }
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                ujraFa(tree, model, terv);
            }
        });
        JMenuItem auto = new JMenuItem("Automatikus kötések újra");
        auto.addActionListener(ev -> {
            g.keziTopologia = false;
            NyomvonalTervezoService.ujraszamol(alap, terv);
            ujraFa(tree, model, terv);
        });
        pop.add(kihagy);
        pop.add(neLanc);
        pop.add(ujKotes);
        pop.add(kabel);
        pop.add(auto);
    }

    private static void elMenu(JPopupMenu pop, NyomvonalCsoport g, NyomvonalEl el, JTree tree,
            DefaultTreeModel model, Tervezo alap, NyomvonalTerv terv) {
        JMenuItem kabel = new JMenuItem("Kábel / eszköz…");
        kabel.addActionListener(ev -> {
            Tervezo.TobbEszkozNyomvonalNode fa = valasztKabelt(alap, el.kabelFa, g.osztaly);
            if (fa != null) {
                el.kabelFa = fa;
                g.keziTopologia = true;
                NyomvonalTervezoService.frissitGeometriat(alap, terv);
                ujraFa(tree, model, terv);
            }
        });
        JMenuItem torol = new JMenuItem("Kötés törlése");
        torol.addActionListener(ev -> {
            g.elek.remove(el);
            g.keziTopologia = true;
            NyomvonalTervezoService.frissitGeometriat(alap, terv);
            ujraFa(tree, model, terv);
        });
        pop.add(kabel);
        pop.add(torol);
    }

    private static void ujKotes(NyomvonalCsoport g, Tervezo alap, NyomvonalTerv terv,
            JTree tree, DefaultTreeModel model) {
        if (g.csomopontok.size() < 2) {
            JOptionPane.showMessageDialog(alap, "Ehhez a csoporthoz kevés a szerelvény.");
            return;
        }
        JComboBox<NyomvonalCsomopont> a = new JComboBox<>(g.csomopontok.toArray(NyomvonalCsomopont[]::new));
        JComboBox<NyomvonalCsomopont> b = new JComboBox<>(g.csomopontok.toArray(NyomvonalCsomopont[]::new));
        if (b.getItemCount() > 1) {
            b.setSelectedIndex(1);
        }
        a.setRenderer(new CsomopontListaRenderer());
        b.setRenderer(new CsomopontListaRenderer());
        JPanel p = new JPanel();
        p.add(new JLabel("Honnan:"));
        p.add(a);
        p.add(new JLabel("Hova:"));
        p.add(b);
        int ok = JOptionPane.showConfirmDialog(alap, p, "Új kötés", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        NyomvonalCsomopont ca = (NyomvonalCsomopont) a.getSelectedItem();
        NyomvonalCsomopont cb = (NyomvonalCsomopont) b.getSelectedItem();
        if (ca == null || cb == null || ca == cb) {
            return;
        }
        int ia = g.csomopontok.indexOf(ca);
        int ib = g.csomopontok.indexOf(cb);
        double d = terv.graf != null
                ? terv.graf.tavolsagCm(ca.falElemId, ca.alongCm, cb.falElemId, cb.alongCm)
                : 0;
        NyomvonalElSzerep sz = (ca.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ
                || cb.osztaly == SzerelvenyOsztaly.KÖTŐDOBOZ)
                ? NyomvonalElSzerep.HUB_AG : NyomvonalElSzerep.LANC;
        Tervezo.TobbEszkozNyomvonalNode fa = g.kabelFa != null ? g.kabelFa.masolat() : null;
        g.elek.add(new NyomvonalEl(ia, ib, sz, d, ca.rovidNev() + " → " + cb.rovidNev(), fa));
        g.keziTopologia = true;
        NyomvonalTervezoService.frissitGeometriat(alap, terv);
        ujraFa(tree, model, terv);
    }

    private static Tervezo.TobbEszkozNyomvonalNode valasztKabelt(Tervezo alap,
            Tervezo.TobbEszkozNyomvonalNode jelen, SzerelvenyOsztaly osztaly) {
        Mysql mysql = alap.FoAblak.mysql;
        List<String> nevek = KabelSzabalyMotor.eszkozNevek(mysql);
        if (nevek.isEmpty()) {
            JOptionPane.showMessageDialog(alap, "Nincs Egyenes típusú eszköz a katalógusban.");
            return jelen;
        }
        JComboBox<String> cb = new JComboBox<>(nevek.toArray(String[]::new));
        if (jelen != null && jelen.nev != null) {
            cb.setSelectedItem(jelen.nev);
        } else {
            Tervezo.TobbEszkozNyomvonalNode s = KabelSzabalyMotor.sablon(mysql, osztaly);
            if (s != null) {
                cb.setSelectedItem(s.nev);
            }
        }
        int ok = JOptionPane.showConfirmDialog(alap, cb, "Milyen eszközzel kössük?",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return null;
        }
        Object v = cb.getSelectedItem();
        if (v == null) {
            return null;
        }
        return KabelSzabalyMotor.egyEszkozbol(mysql, String.valueOf(v));
    }

    private static void ujraFa(JTree tree, DefaultTreeModel model, NyomvonalTerv terv) {
        model.setRoot(epitFa(terv));
        bontKi(tree);
    }

    private static final class CsomopontListaRenderer extends javax.swing.DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof NyomvonalCsomopont c) {
                setText(c.rovidNev());
            }
            return this;
        }
    }
}
