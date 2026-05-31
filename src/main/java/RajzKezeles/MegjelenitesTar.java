package RajzKezeles;

import FoSzal.KezeloFelulet;
import RajzKezeles.RajzMegjelenitesService.EszkozTipusSor;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicInternalFrameUI;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;

/**
 * Megjelenítés dock panel: a rajzon már lerakott eszköztípusok mapparendszere, láthatóság kapcsolóval.
 */
public class MegjelenitesTar extends javax.swing.JInternalFrame {

    public static final class FaBejegyzes {
        public enum Tipus { KATEGORIA, ESZKOZ }

        public final Tipus tipus;
        public final String cimke;
        public final String kategoria;
        public final String eszkozNev;
        public final int darab;
        public int lathatoDb;
        /** Kapcsoláshoz: érintett rajzelem id-k (null = nincs gyors út). */
        public final List<Integer> elemIds;

        FaBejegyzes(Tipus tipus, String cimke, String kategoria, String eszkozNev, int darab, int lathatoDb,
                List<Integer> elemIds) {
            this.tipus = tipus;
            this.cimke = cimke;
            this.kategoria = kategoria;
            this.eszkozNev = eszkozNev;
            this.darab = darab;
            this.lathatoDb = lathatoDb;
            this.elemIds = elemIds;
        }

        static FaBejegyzes kategoria(String kat, List<EszkozTipusSor> gyerekek) {
            int ossz = 0;
            int lath = 0;
            List<Integer> ids = new ArrayList<>();
            for (EszkozTipusSor s : gyerekek) {
                ossz += s.darab;
                lath += s.lathatoDb;
                if (s.elemIds != null) {
                    ids.addAll(s.elemIds);
                }
            }
            return new FaBejegyzes(Tipus.KATEGORIA, kat, kat, null, ossz, lath, ids);
        }

        static FaBejegyzes eszkoz(EszkozTipusSor sor) {
            String felirat = sor.eszkozNev + " (" + sor.darab + " db)";
            return new FaBejegyzes(Tipus.ESZKOZ, felirat, sor.kategoria, sor.eszkozNev, sor.darab, sor.lathatoDb,
                    sor.elemIds);
        }

        boolean teljesenLathato() {
            return darab > 0 && lathatoDb == darab;
        }

        boolean teljesenRejtett() {
            return darab > 0 && lathatoDb == 0;
        }

        void allitsLathatosag(boolean lathato) {
            lathatoDb = lathato ? darab : 0;
        }
    }

    private final KezeloFelulet foAblak;
    private final Tervezo alAblak;
    private final JTree fa = new JTree();
    private final DefaultMutableTreeNode gyoker = new DefaultMutableTreeNode("Rajzon lévő eszköztípusok");
    private final DefaultTreeModel faModell = new DefaultTreeModel(gyoker);
    private Border eredetiBorder;

    public MegjelenitesTar(KezeloFelulet foAblak, Tervezo alAblak) {
        this.foAblak = foAblak;
        this.alAblak = alAblak;
        setTitle("Megjelenítés");
        JPanel tartalom = new JPanel(new BorderLayout(4, 4));
        tartalom.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JLabel fejlec = new JLabel("<html><b>Megjelenítés</b> – kattintás: típus elrejtése / megjelenítése a rajzon</html>");
        fejlec.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        tartalom.add(fejlec, BorderLayout.NORTH);

        fa.setModel(faModell);
        fa.setRootVisible(false);
        fa.setShowsRootHandles(true);
        fa.setRowHeight(22);
        fa.setCellRenderer(new MegjelenitesCellRenderer());
        fa.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                faKattintas(e);
            }
        });

        JScrollPane gorgeto = new JScrollPane(fa);
        gorgeto.setPreferredSize(new Dimension(220, 280));
        tartalom.add(gorgeto, BorderLayout.CENTER);

        getContentPane().add(tartalom, BorderLayout.CENTER);
        setPreferredSize(new Dimension(240, 320));
        setLocation(220, 120);
        BasicInternalFrameUI ui = (BasicInternalFrameUI) getUI();
        if (ui != null) {
            ui.setNorthPane(null);
        }
        frissit();
    }

    public void frissit() {
        gyoker.removeAllChildren();
        if (alAblak == null || foAblak == null || foAblak.mysql == null) {
            faModell.reload();
            return;
        }
        Map<String, List<EszkozTipusSor>> kategoriak = RajzMegjelenitesService.osszesit(alAblak, foAblak.mysql);
        if (kategoriak.isEmpty()) {
            DefaultMutableTreeNode ures = new DefaultMutableTreeNode(
                    new FaBejegyzes(FaBejegyzes.Tipus.KATEGORIA, "Nincs lerakott eszköz", "", null, 0, 0, null));
            gyoker.add(ures);
        } else {
            for (Map.Entry<String, List<EszkozTipusSor>> bej : kategoriak.entrySet()) {
                String katNev = bej.getKey();
                List<EszkozTipusSor> sorok = bej.getValue();
                if (sorok == null || sorok.isEmpty()) {
                    continue;
                }
                FaBejegyzes katBej = FaBejegyzes.kategoria(katNev, sorok);
                DefaultMutableTreeNode katNode = new DefaultMutableTreeNode(katBej);
                gyoker.add(katNode);
                for (EszkozTipusSor sor : sorok) {
                    katNode.add(new DefaultMutableTreeNode(FaBejegyzes.eszkoz(sor)));
                }
            }
        }
        faModell.reload();
        for (int i = 0; i < fa.getRowCount(); i++) {
            fa.expandRow(i);
        }
    }

    private void faKattintas(MouseEvent e) {
        TreePath path = fa.getPathForLocation(e.getX(), e.getY());
        if (path == null) {
            return;
        }
        Object raw = path.getLastPathComponent();
        if (!(raw instanceof DefaultMutableTreeNode node)) {
            return;
        }
        Object uo = node.getUserObject();
        if (!(uo instanceof FaBejegyzes bej)) {
            return;
        }
        if (bej.darab <= 0 || bej.elemIds == null || bej.elemIds.isEmpty()) {
            return;
        }
        boolean uj = !bej.teljesenLathato();
        if (bej.tipus == FaBejegyzes.Tipus.KATEGORIA) {
            if (bej.kategoria == null || bej.kategoria.isEmpty()) {
                return;
            }
            RajzMegjelenitesService.beallitKategoriaLathatosag(alAblak, foAblak, bej.kategoria, uj, bej.elemIds);
            bej.allitsLathatosag(uj);
            for (int i = 0; i < node.getChildCount(); i++) {
                Object gy = ((DefaultMutableTreeNode) node.getChildAt(i)).getUserObject();
                if (gy instanceof FaBejegyzes gyBej) {
                    gyBej.allitsLathatosag(uj);
                    faModell.nodeChanged((DefaultMutableTreeNode) node.getChildAt(i));
                }
            }
        } else if (bej.eszkozNev != null) {
            RajzMegjelenitesService.beallitEszkozTipusLathatosag(alAblak, foAblak, bej.eszkozNev, uj, bej.elemIds);
            bej.allitsLathatosag(uj);
            DefaultMutableTreeNode szulo = (DefaultMutableTreeNode) node.getParent();
            if (szulo != null && szulo.getUserObject() instanceof FaBejegyzes katBej) {
                int lath = 0;
                for (int i = 0; i < szulo.getChildCount(); i++) {
                    Object gy = ((DefaultMutableTreeNode) szulo.getChildAt(i)).getUserObject();
                    if (gy instanceof FaBejegyzes gyBej) {
                        lath += gyBej.lathatoDb;
                    }
                }
                katBej.lathatoDb = lath;
                faModell.nodeChanged(szulo);
            }
        }
        faModell.nodeChanged(node);
    }

    private static final class MegjelenitesCellRenderer extends DefaultTreeCellRenderer {
        private final JCheckBox jelolo = new JCheckBox();

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded,
                boolean leaf, int row, boolean hasFocus) {
            if (value instanceof DefaultMutableTreeNode dm && dm.getUserObject() instanceof FaBejegyzes bej) {
                if (bej.tipus == FaBejegyzes.Tipus.KATEGORIA && bej.darab <= 0) {
                    jelolo.setText(bej.cimke);
                    jelolo.setSelected(false);
                    jelolo.setEnabled(false);
                    return jelolo;
                }
                jelolo.setText(bej.cimke);
                jelolo.setEnabled(bej.darab > 0);
                if (bej.darab <= 0) {
                    jelolo.setSelected(false);
                } else if (bej.teljesenLathato()) {
                    jelolo.setSelected(true);
                } else if (bej.teljesenRejtett()) {
                    jelolo.setSelected(false);
                } else {
                    jelolo.setSelected(true);
                    jelolo.setText(bej.cimke + " · vegyes");
                }
                return jelolo;
            }
            return super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
        }
    }
}
