package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

/**
 * Edited from https://coderanch.com/t/346509/java/JTree-drag-drop-tree-Java
 * by Craig Wood and mentioned on
 * https://stackoverflow.com/questions/4588109/drag-and-drop-nodes-in-jtree
 */

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.datatransfer.*;
import java.sql.*;
import java.util.*;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.event.CellEditorListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.*;

public class FaLista {
    private static final Logger logger = Logger.getLogger(FaLista.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


KezeloFelulet FoAblak;
String RajzID = "";
JTree tree = null;
boolean isNodeChangeInProgress = false;
boolean isEditing = false;
RajzElem updatedData = null;
Tervezo AlAblak = null;

    public FaLista(KezeloFelulet Ablak, String RajzId, Tervezo Ablak2) {
        FoAblak = Ablak;
        RajzID = RajzId;
        AlAblak = Ablak2;
    }

public void ListaFrissit() {
    // 1. Eltároljuk a kinyitott csomópontokat és a kijelölést
    Set<String> expandedNodes = getExpandedNodes(tree);
    String selectedNodePath = getSelectedNodePath(tree);

    // 2. A gyökér node biztosítása (in-memory rebuild — DB-t NEM érintünk).
    if (AlAblak.gyoker == null) {
        RajzElem data = new RajzElem(-2, "Projekt rajz", (TervRajz) AlAblak.TervRajzLabel, 0);
        AlAblak.gyoker = new DefaultMutableTreeNode(data);
    }

    // 3. Memóriából újraépítjük a fa csomópontjait — a kapcsolat-cache-szel együtt (DB query nélkül).
    AlAblak.rebuildTreeNodesFromMemory(AlAblak.gyoker, AlAblak.getFalKapcsolatCache());

    // 4. Modell frissítése (csak struktúra-változás, nem új gyökér).
    DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
    if (model.getRoot() != AlAblak.gyoker) {
        model.setRoot(AlAblak.gyoker);
    }
    model.reload(AlAblak.gyoker);

    // 5. Visszaállítjuk a korábbi állapotot
    restoreExpandedNodes(tree, expandedNodes);
    boolean sikeresKijeloles = restoreSelectedNode(tree, selectedNodePath);
    if (!sikeresKijeloles) {
        tree.clearSelection();
        if (AlAblak.Tabla != null) {
            AlAblak.Tabla.torolKivalasztottElemAdatlap();
        }
        for (RajzElem elem : ((TervRajz) AlAblak.TervRajzLabel).Elemek) {
            elem.Kivalasztott = 0;
        }
        AlAblak.setHatterSzerkesztesFromTree(null);
        AlAblak.TervRajzLabel.repaint();
    }
    // A háttérkép-elérés (rajzForrasKepAbszolutUtvonal) általában már be van töltve;
    // ha mégsem, ez maga is gyorsan visszatér.
    AlAblak.frissitHatterAlapFromDb();

    // 6. Háttérben frissítjük a fal-kapcsolat cache-t — a fa pár ms múlva újra renderelődik a friss adatokkal.
    AlAblak.aszinkronFrissitFalKapcsolatCache();
}

// ✅ Segédfüggvények:

// Kinyitott csomópontok eltárolása
private Set<String> getExpandedNodes(JTree tree) {
    Set<String> expandedPaths = new HashSet<>();
    for (int i = 0; i < tree.getRowCount(); i++) {
        TreePath path = tree.getPathForRow(i);
        if (tree.isExpanded(path)) {
            expandedPaths.add(path.toString());
        }
    }
    return expandedPaths;
}

// Kinyitott csomópontok visszaállítása
private void restoreExpandedNodes(JTree tree, Set<String> expandedNodes) {
    for (int i = 0; i < tree.getRowCount(); i++) {
        TreePath path = tree.getPathForRow(i);
        if (expandedNodes.contains(path.toString())) {
            tree.expandPath(path);
        }
    }
}

// Kiválasztott elem eltárolása
private String getSelectedNodePath(JTree tree) {
    //TreePath selectedPath = tree.getSelectionPath();
    DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
    RajzElem kivalasztott = null;
    if (selectedNode != null) {
    kivalasztott = (RajzElem) selectedNode.getUserObject();
            }
    return (selectedNode != null) ? kivalasztott.getId() +"" : null;
}

// Kiválasztott elem visszaállítása
private boolean restoreSelectedNode(JTree tree, String selectedNodeId) {
    if (selectedNodeId == null) return false;

    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    DefaultMutableTreeNode nodeToSelect = findNodeById(root, selectedNodeId);

    if (nodeToSelect != null) {
        TreePath path = new TreePath(nodeToSelect.getPath());
        tree.setSelectionPath(path);
        tree.scrollPathToVisible(path);
        return true;
    }
    return false;
}

// 🔍 Segédfüggvény: Megkeresi a csomópontot az ID alapján
private DefaultMutableTreeNode findNodeById(DefaultMutableTreeNode root, String targetId) {
    Enumeration<?> enumeration = root.depthFirstEnumeration();
    while (enumeration.hasMoreElements()) {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) enumeration.nextElement();
        Object userObject = node.getUserObject();
        
        if (userObject instanceof RajzElem) {
            RajzElem element = (RajzElem) userObject;
            if ((element.getId()+"").equals(targetId)) {  // ID egyezés ellenőrzése
                return node;
            }
        }
    }
    return null; // Ha nincs találat
}

public void selectNodeById(String targetId) {
    if (tree == null || targetId == null) {
        return;
    }
    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    DefaultMutableTreeNode nodeToSelect = findNodeById(root, targetId);
    if (nodeToSelect != null) {
        TreePath path = new TreePath(nodeToSelect.getPath());
        tree.setSelectionPath(path);
        tree.scrollPathToVisible(path);
    }
}

public void selectNodeByIds(Set<Integer> ids) {
    if (tree == null) {
        return;
    }
    tree.clearSelection();
    if (ids == null || ids.isEmpty()) {
        return;
    }
    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    for (Integer id : ids) {
        if (id == null) {
            continue;
        }
        DefaultMutableTreeNode node = findNodeById(root, String.valueOf(id));
        if (node != null) {
            TreePath path = new TreePath(node.getPath());
            tree.addSelectionPath(path);
        }
    }
}


    
  public JScrollPane getContent() {
    
    tree = new JTree();
    tree.setDragEnabled(true);
    tree.setDropMode(DropMode.ON_OR_INSERT);
    tree.setEditable(true); // Az elemek szerkeszthetőek
    tree.setTransferHandler(new TreeTransferHandler(AlAblak));
    tree.getSelectionModel().setSelectionMode(TreeSelectionModel.DISCONTIGUOUS_TREE_SELECTION);

    final JPopupMenu falKontextusMenu = new JPopupMenu();
    JMenuItem miFalTukroz = new JMenuItem("Fal tükrözése");
    miFalTukroz.addActionListener(ev -> AlAblak.tukrozAktualisFal());
    JMenuItem miFalVonal = new JMenuItem("Falvonal elrejtése / megjelenítése");
    miFalVonal.addActionListener(ev -> AlAblak.toggleFalVonalLathatosag());
    falKontextusMenu.add(miFalTukroz);
    falKontextusMenu.add(miFalVonal);
    tree.addMouseListener(new MouseAdapter() {
        private void maybeShowFalMenu(MouseEvent e) {
            if (!e.isPopupTrigger() && e.getButton() != MouseEvent.BUTTON3) {
                return;
            }
            TreePath path = tree.getPathForLocation(e.getX(), e.getY());
            if (path == null) {
                return;
            }
            Object uo = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
            if (!(uo instanceof RajzElem re) || (re.Tipus != 1 && re.Tipus != 2)) {
                return;
            }
            tree.setSelectionPath(path);
            falKontextusMenu.show(e.getComponent(), e.getX(), e.getY());
        }

        @Override
        public void mousePressed(MouseEvent e) {
            maybeShowFalMenu(e);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            maybeShowFalMenu(e);
        }
    });

tree.getCellEditor().addCellEditorListener(new CellEditorListener() {
    @Override
    public void editingStopped(ChangeEvent e) {
        if (isEditing == false) {
        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
        updatedData = (RajzElem) selectedNode.getUserObject();
        isEditing = true;
        }
    }

    @Override
    public void editingCanceled(ChangeEvent e) {
        logger.info("Szerkesztés megszakítva.");
    }
});

// ★ TreeSelectionListener: Figyeljük, melyik elem lett kiválasztva ★
        tree.addTreeSelectionListener(new TreeSelectionListener() {
            @Override
            public void valueChanged(TreeSelectionEvent e) {
                // A tree.getSelectionPaths() tömb tartalmazza az összes kiválasztott elemet.
                TreePath[] selectedPaths = tree.getSelectionPaths();
                if (selectedPaths != null) {
                    int kivalasztott_tipusa = -1;
                    double ossz_terulet = 0.0;
                    double ossz_hossz = 0.0;
                    int a = 0;
                    int lathatoDb = 0;
                    int elemDb = 0;
                    TervRajz rajz = (TervRajz) AlAblak.TervRajzLabel;
                    // Többes kijelölésnél csak egyszer törlünk, különben csak az utolsó maradna kijelölt.
                    for (RajzElem elem : rajz.Elemek) {
                        elem.Kivalasztott = 0;
                    }
                    for (TreePath path : selectedPaths) {
                        a++;
                        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) path.getLastPathComponent();
                        if (selectedNode != null) {
                            Object userObject = selectedNode.getUserObject();
                            if (userObject instanceof FalKapcsolatFaBejegyzes kap) {
                                elemDb++;
                                AlAblak.Tabla.adatlap.setVisible(true);
                                AlAblak.Tabla.nev.setText(kap.nev);
                                AlAblak.Tabla.tipus.setText("Falnézet elem");
                                AlAblak.Tabla.hosszaPanel.setVisible(true);
                                AlAblak.Tabla.hossza.setText(kap.meretFelirat);
                                AlAblak.Tabla.MegjegyzesPanel.setVisible(true);
                                if (AlAblak.isFalNezetMod()) {
                                    for (RajzElem fnElem : rajz.Elemek) {
                                        fnElem.Kivalasztott = fnElem.getId() == kap.falNezetElemId ? 1 : 0;
                                    }
                                }
                                AlAblak.TervRajzLabel.repaint();
                            } else if (userObject instanceof RajzElem) {
                                AlAblak.Tabla.hosszaPanel.setVisible(false);
                                AlAblak.Tabla.hosszaPanel.setVisible(false);
                                AlAblak.Tabla.magassagPanel.setVisible(false);
                                AlAblak.Tabla.hosszaPanel.setVisible(false);
                                AlAblak.Tabla.TeruletPanel.setVisible(false);
                                AlAblak.Tabla.MegjegyzesPanel.setVisible(false);
                                AlAblak.Tabla.adatlap.setVisible(true);
                                RajzElem selectedElem = rajzElemAzElemekben((RajzElem) userObject, rajz);
                                int[] lathatosag = lathatosagOsszesites(selectedNode, selectedElem);
                                elemDb += lathatosag[0];
                                lathatoDb += lathatosag[1];
                                AlAblak.Tabla.nev.setText(selectedElem.nev);
                                AlAblak.Tabla.tipus.setText(selectedElem.Tipus_nev);
                                if(kivalasztott_tipusa == -1 ) {
                                    kivalasztott_tipusa = selectedElem.Tipus;
                                }
                                else if(kivalasztott_tipusa != selectedElem.Tipus) {
                                    kivalasztott_tipusa = 10;
                                }
                                if(selectedElem.Tipus == 0) {
                                    
                                }
                                else if (selectedElem.Tipus == 1 || selectedElem.Tipus == 2) { //Egyenes és egyenes-magasággal eszköz esetén
                                    AlAblak.Tabla.hosszaPanel.setVisible(true);
                                    AlAblak.Tabla.MegjegyzesPanel.setVisible(true);
                                    int ujX1 = (int) Math.round(selectedElem.EgyenesX1 * rajz.Oszto);
                                    int ujY1 = (int) Math.round(selectedElem.EgyenesY1 * rajz.Oszto);
                                    int ujX2 = (int) Math.round(selectedElem.EgyenesX2 * rajz.Oszto);
                                    int ujY2 = (int) Math.round(selectedElem.EgyenesY2 * rajz.Oszto);
                                    double hossza = AlAblak.HosszSzamolo(ujX1, ujX2, ujY1, ujY2) * AlAblak.marany;
                                    AlAblak.Tabla.hossza.setText(hossza+" cm");
                                    ossz_hossz = ossz_hossz + hossza;
                                    if (selectedElem.Tipus == 1 || selectedElem.Tipus == 2) {
                                        AlAblak.Tabla.magassag.setText(selectedElem.Belm+" cm");
                                        AlAblak.Tabla.magassagPanel.setVisible(true);
                                        if (AlAblak.EszkozTarAblak != null) {
                                            AlAblak.EszkozTarAblak.Bm.setText(String.valueOf((int) Math.round(selectedElem.Belm)));
                                            AlAblak.EszkozTarAblak.magassagpanel.setVisible(true);
                                        }
                                    }
                                    if (selectedElem.Tipus == 1) {
                                        AlAblak.Tabla.TeruletPanel.setVisible(true);
                                        double terulet = (hossza/100)*(selectedElem.Belm/100);
                                        AlAblak.Tabla.terulet.setText(terulet+" nm");
                                        ossz_terulet = ossz_terulet + terulet;
                                    }
                                }
                                else if (selectedElem.Tipus == 4) { // Ikon elem (falnézetben lehet belmagasság)
                                    if (selectedElem.Belm != null && selectedElem.Belm > 0) {
                                        AlAblak.Tabla.magassag.setText(selectedElem.Belm + " cm");
                                        AlAblak.Tabla.magassagPanel.setVisible(true);
                                        if (AlAblak.EszkozTarAblak != null) {
                                            AlAblak.EszkozTarAblak.Bm.setText(String.valueOf((int) Math.round(selectedElem.Belm)));
                                            AlAblak.EszkozTarAblak.magassagpanel.setVisible(true);
                                        }
                                    }
                                }
                                else if (selectedElem.Tipus == 3) { //Téglalap eszköz esetén
                                    AlAblak.Tabla.MegjegyzesPanel.setVisible(true);
                                    int ujX1 = (int) Math.round(selectedElem.EgyenesX1 * rajz.Oszto);
                                    int ujY1 = (int) Math.round(selectedElem.EgyenesY1 * rajz.Oszto);
                                    int ujX2 = (int) Math.round(selectedElem.EgyenesX2 * rajz.Oszto);
                                    int ujY2 = (int) Math.round(selectedElem.EgyenesY2 * rajz.Oszto);
                                    double szelesseg = Math.abs(ujX2 - ujX1)*AlAblak.marany/100;
                                    double magassag = Math.abs(ujY2 - ujY1)*AlAblak.marany/100;
                                    double terulet = szelesseg * magassag;
                                    AlAblak.Tabla.TeruletPanel.setVisible(true);
                                    ossz_terulet = ossz_terulet + terulet;
                                    AlAblak.Tabla.terulet.setText(terulet+" nm");
                                }
                                logger.info("Kijelölt id: " + selectedElem.getId() + "\r\n");
                                // Ha az ID 0, minden kijelölés törlése után kilépünk
                                if (selectedElem.getId() != 0) {
                                    // Rekurzív metódus a kapcsolódó elemek kijelölésére
                                    selectedElem.Kivalasztott = 1;
                                    
                                    selectElements(rajz, selectedElem.getId());
                                }

                                // A kiválasztott elem maga is kiválasztott kell legyen
                                
                                
                            }
                            
                        }
                    }
                    if (elemDb == 0) {
                        AlAblak.Tabla.setLathatoJelolo(false, false, "Látható a rajzon");
                    } else if (lathatoDb == elemDb) {
                        AlAblak.Tabla.setLathatoJelolo(true, true, "Látható a rajzon");
                    } else if (lathatoDb == 0) {
                        AlAblak.Tabla.setLathatoJelolo(false, true, "Látható a rajzon");
                    } else {
                        // Vegyes kijelölés: ne írjunk vissza véletlenül rossz állapotot.
                        AlAblak.Tabla.setLathatoJelolo(false, true, "Látható a rajzon (vegyes)");
                    }
                    AlAblak.frissitFalIkonPozicioSavLathato(false);
                    AlAblak.TervRajzLabel.repaint();
                    AlAblak.setHatterSzerkesztesFromTree(selectedPaths);
                    if(a > 1) {
                        AlAblak.Tabla.MegjegyzesPanel.setVisible(false);
                        boolean tobbElemBelmagassag = kivalasztott_tipusa == 1 || kivalasztott_tipusa == 2 || kivalasztott_tipusa == 4;
                        AlAblak.Tabla.magassagPanel.setVisible(tobbElemBelmagassag);
                        if (AlAblak.EszkozTarAblak != null) {
                            AlAblak.EszkozTarAblak.magassagpanel.setVisible(tobbElemBelmagassag);
                        }
                        if(kivalasztott_tipusa == 10) {
                            //Különböző elemek vannak kiválasztva
                            AlAblak.Tabla.nev.setText("Több különböző elem");
                            AlAblak.Tabla.tipus.setText("Különbözőek");
                            AlAblak.Tabla.hosszaPanel.setVisible(false);
                                AlAblak.Tabla.hosszaPanel.setVisible(false);
                                AlAblak.Tabla.hosszaPanel.setVisible(false);
                                AlAblak.Tabla.TeruletPanel.setVisible(false);
                        }
                        else {
                            AlAblak.Tabla.nev.setText("Több egyforma elem");
                            //Több elem van kiválasztva és egyformák
                            if(kivalasztott_tipusa == 1 || kivalasztott_tipusa == 2){//Egyenes és egyenes-magasággal eszköz esetén
                                AlAblak.Tabla.hossza.setText(ossz_hossz+" cm");
                                AlAblak.Tabla.terulet.setText(ossz_terulet+" nm");
                                if (kivalasztott_tipusa == 2) {
                                    AlAblak.Tabla.TeruletPanel.setVisible(false);
                                }
                            }
                            else if (kivalasztott_tipusa == 3) { //Téglalap eszköz esetén
                                AlAblak.Tabla.terulet.setText(ossz_terulet+" nm");
                                AlAblak.Tabla.hosszaPanel.setVisible(false);
                            }
                        }
                    }
                } else {
                    AlAblak.frissitFalIkonPozicioSavLathato(false);
                    AlAblak.setHatterSzerkesztesFromTree(null);
                }
            }
        });

AlAblak.model.addTreeModelListener(new TreeModelListener() {
    @Override
    public void treeNodesChanged(TreeModelEvent e) {
        if (isEditing == true) {
            DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
            if (selectedNode != null) {
                //RajzElem ujData = updatedData;
                RajzElem newData = rajzElemAzElemekben(updatedData, (TervRajz) AlAblak.TervRajzLabel);
                if (newData == null) {
                    isEditing = false;
                    return;
                }
                String ujNev = selectedNode.toString();
                newData.nev = ujNev;
                isEditing = false;
                        selectedNode.setUserObject(newData);

                        // Debug üzenet
                        logger.info("Csomópont RajzElem-re visszaállítva: ID = " + newData.getId() + ", név = " + newData.getName());
                logger.info("Elem átnevezve: ID = " + updatedData.getId() + ", új név = " + newData.getName());

                // Adatbázis frissítése
                FoAblak.mysql.AdatAtir("rajzelem", "nev", newData.getName(), "WHERE id='" + newData.getId() + "'");

                // Modell értesítése
                DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
                model.nodeChanged(selectedNode);
            }
            else {
                   logger.info("HIBA: Az userObject nem RajzElem típusú!");
                }
        }
        
    }

    @Override
    public void treeNodesInserted(TreeModelEvent e) {
        logger.info("Új csomópont lett hozzáadva.");

        // Beszúrt csomópontok lekérése
        Object[] children = e.getChildren();
        if (children != null) {
            for (Object child : children) {
                if (child instanceof DefaultMutableTreeNode) {
                    DefaultMutableTreeNode insertedNode = (DefaultMutableTreeNode) child;

                    // Ellenőrizzük, hogy az insertedNode RajzElem típusú-e
                    if (insertedNode.getUserObject() instanceof RajzElem) {
                        RajzElem insertedElem = (RajzElem) insertedNode.getUserObject();
                        if (insertedElem.getId() <= 0) {
                            continue;
                        }
                        DefaultMutableTreeNode parentNode = (DefaultMutableTreeNode) insertedNode.getParent();
                        if (parentNode != null && parentNode.getUserObject() instanceof RajzElem) {
                            RajzElem parentElem = (RajzElem) parentNode.getUserObject();
                            int mappaId = FalNezetKoordinata.effektivMappaId(parentElem.getId());
                            FoAblak.mysql.AdatAtir("rajzelem", "mappa", String.valueOf(mappaId), "WHERE id='" + insertedElem.getId() + "'");
                            insertedElem.mappa = mappaId;
                            insertedElem.Kivalasztott = 0;
                            RajzElem rajzElem = rajzElemAzElemekben(insertedElem, (TervRajz) AlAblak.TervRajzLabel);
                            rajzElem.mappa = mappaId;
                            rajzElem.Kivalasztott = 0;
                            logger.info("Adatbázis frissítve: mappa = " + mappaId + ", elem ID = " + insertedElem.getId());
                        }
                    }
                }
            }
        }
    }


    @Override
    public void treeNodesRemoved(TreeModelEvent e) {
        /*logger.info("Egy csomópontot töröltek.");
        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
        if (selectedNode != null) {
            logger.info("Új csomópont lett hozzáadva.");
            RajzElem Elem = (RajzElem) selectedNode.getUserObject();
            DefaultMutableTreeNode parentNode = (DefaultMutableTreeNode) selectedNode.getParent();
            RajzElem Mappa = (RajzElem) parentNode.getUserObject();
            
            FoAblak.mysql.AdatAtir("rajzelem", "mappa", Elem.getId()+"", "' WHERE id = '" + Mappa.getId() + "'");
        }*/
    }

    @Override
    public void treeStructureChanged(TreeModelEvent e) {
        logger.info("A fa szerkezete megváltozott.");
    }

});

    expandTree(tree); // A fa kibontása
    return new JScrollPane(tree);
}


    private void selectElements(TervRajz rajz, int parentId) {
        for (RajzElem elem : rajz.Elemek) {
            if (elem.mappa == parentId) {  // Ha az elem közvetlenül ebben a mappában van
                elem.Kivalasztott = 1;
                selectElements(rajz, elem.getId()); // Almappák rekurzív bejárása
            }
        }
    }

    private int[] lathatosagOsszesites(DefaultMutableTreeNode node, RajzElem elem) {
        if (elem == null || elem.getId() <= 0) {
            return new int[] {0, 0};
        }
        if (elem.Tipus != 0) {
            return new int[] {1, elem.Megjelenit ? 1 : 0};
        }

        int[] osszes = lathatosagLeszarmazottElemekbol(node);
        if (osszes[0] == 0) {
            return new int[] {1, elem.Megjelenit ? 1 : 0};
        }
        return osszes;
    }

    private RajzElem rajzElemAzElemekben(RajzElem eredeti, TervRajz rajz) {
        if (eredeti == null || rajz == null) {
            return eredeti;
        }
        for (RajzElem elem : rajz.Elemek) {
            if (elem != null && elem.getId() == eredeti.getId()) {
                return elem;
            }
        }
        return eredeti;
    }

    private int[] lathatosagLeszarmazottElemekbol(DefaultMutableTreeNode node) {
        int elemDb = 0;
        int lathatoDb = 0;
        if (node == null) {
            return new int[] {0, 0};
        }
        Enumeration<?> gyerekek = node.children();
        while (gyerekek.hasMoreElements()) {
            Object kov = gyerekek.nextElement();
            if (!(kov instanceof DefaultMutableTreeNode gyerek)) {
                continue;
            }
            Object uo = gyerek.getUserObject();
            if (uo instanceof RajzElem gyerekElem && gyerekElem.getId() > 0) {
                if (gyerekElem.Tipus == 0) {
                    int[] belso = lathatosagLeszarmazottElemekbol(gyerek);
                    elemDb += belso[0];
                    lathatoDb += belso[1];
                } else {
                    elemDb++;
                    if (gyerekElem.Megjelenit) {
                        lathatoDb++;
                    }
                }
            }
        }
        return new int[] {elemDb, lathatoDb};
    }

    private void expandTree(JTree tree) {
        DefaultMutableTreeNode root =
                (DefaultMutableTreeNode)tree.getModel().getRoot();
        Enumeration e = root.breadthFirstEnumeration();
        while(e.hasMoreElements()) {
            DefaultMutableTreeNode node =
                    (DefaultMutableTreeNode)e.nextElement();
            if(node.isLeaf()) continue;
            int row = tree.getRowForPath(new TreePath(node.getPath()));
            tree.expandRow(row);
        }
    }
}


class TreeTransferHandler extends TransferHandler {
    DataFlavor nodesFlavor;
    DataFlavor[] flavors = new DataFlavor[1];
    DefaultMutableTreeNode[] nodesToRemove;
    Tervezo AlAblak = null;

    public TreeTransferHandler(Tervezo Ablak) {
        AlAblak = Ablak;
        try {
            String mimeType = DataFlavor.javaJVMLocalObjectMimeType +
                    ";class=\"" +
                    javax.swing.tree.DefaultMutableTreeNode[].class.getName() +
                    "\"";
            nodesFlavor = new DataFlavor(mimeType);
            flavors[0] = nodesFlavor;
        } catch(ClassNotFoundException e) {
            Ablak.logger.info("ClassNotFound: " + e.getMessage());
        }
    }

    public boolean canImport(TransferHandler.TransferSupport support) {
        if(!support.isDrop()) {
            return false;
        }
        support.setShowDropLocation(true);
        if(!support.isDataFlavorSupported(nodesFlavor)) {
            return false;
        }
        // Do not allow a drop on the drag source selections.
        JTree.DropLocation dl =
                (JTree.DropLocation)support.getDropLocation();
        JTree tree = (JTree)support.getComponent();
        int dropRow = tree.getRowForPath(dl.getPath());
        int[] selRows = tree.getSelectionRows();
        for(int i = 0; i < selRows.length; i++) {
            if(selRows[i] == dropRow) {
                return false;
            }
            DefaultMutableTreeNode treeNode =
                    (DefaultMutableTreeNode)tree.getPathForRow(selRows[i]).getLastPathComponent();
            for (TreeNode offspring: Collections.list(treeNode.depthFirstEnumeration())) {
                if (tree.getRowForPath(new TreePath(((DefaultMutableTreeNode)offspring).getPath())) == dropRow) {
                    return false;
                }
            }
        }
        return true;
    }

    protected Transferable createTransferable(JComponent c) {
        JTree tree = (JTree) c;
        TreePath[] paths = tree.getSelectionPaths();
        if (paths == null) {
            return null;
        }
        // Make up a node array of copies for transfer and
        // another for/of the nodes that will be removed in
        // exportDone after a successful drop.
        List<DefaultMutableTreeNode> copies =
                new ArrayList<DefaultMutableTreeNode>();
        List<DefaultMutableTreeNode> toRemove =
                new ArrayList<DefaultMutableTreeNode>();
        DefaultMutableTreeNode firstNode =
                (DefaultMutableTreeNode) paths[0].getLastPathComponent();
        HashSet<TreeNode> doneItems = new LinkedHashSet<>(paths.length);
        DefaultMutableTreeNode copy = copy(firstNode, doneItems, tree);
        copies.add(copy);
        toRemove.add(firstNode);
        for (int i = 1; i < paths.length; i++) {
            DefaultMutableTreeNode next =
                    (DefaultMutableTreeNode) paths[i].getLastPathComponent();
            if (doneItems.contains(next)) {
                continue;
            }
            // Do not allow higher level nodes to be added to list.
            if (next.getLevel() < firstNode.getLevel()) {
                break;
            } else if (next.getLevel() > firstNode.getLevel()) {  // child node
                copy.add(copy(next, doneItems, tree));
                // node already contains child
            } else {                                        // sibling
                copies.add(copy(next, doneItems, tree));
                toRemove.add(next);
            }
            doneItems.add(next);
        }
        DefaultMutableTreeNode[] nodes =
                copies.toArray(new DefaultMutableTreeNode[copies.size()]);
        nodesToRemove =
                toRemove.toArray(new DefaultMutableTreeNode[toRemove.size()]);
        return new NodesTransferable(nodes);
    }

private DefaultMutableTreeNode copy(DefaultMutableTreeNode node, HashSet<TreeNode> doneItems, JTree tree) {
    // Az eredeti node userObject-jének másolása
    Object userObject = node.getUserObject();
    DefaultMutableTreeNode copy;

    // Ellenőrizzük, hogy a userObject RajzElem-e
    if (userObject instanceof RajzElem) {
        RajzElem originalData = (RajzElem) userObject;
        RajzElem newData = rajzElemAzElemekben(originalData);
        copy = new DefaultMutableTreeNode(newData); // Új csomópont a másolt RajzElem-mel
    } else {
        // Ha nem RajzElem, egyszerűen másoljuk az userObject-et
        copy = new DefaultMutableTreeNode(userObject);
    }

    // Hozzáadjuk a doneItems-hez, hogy ne legyen végtelen ciklus
    doneItems.add(node);

    // Rekurzívan másoljuk a gyerekeket
    for (int i = 0; i < node.getChildCount(); i++) {
        DefaultMutableTreeNode childNode = (DefaultMutableTreeNode) node.getChildAt(i);
        copy.add(copy(childNode, doneItems, tree));
    }

    // Kibontjuk a másolt csomópontot
    int row = tree.getRowForPath(new TreePath(copy.getPath()));
    tree.expandRow(row);

    return copy;
}


    protected void exportDone(JComponent source, Transferable data, int action) {
        if((action & MOVE) == MOVE) {
            JTree tree = (JTree)source;
            DefaultTreeModel model = (DefaultTreeModel)tree.getModel();
            // Remove nodes saved in nodesToRemove in createTransferable.
            for(int i = 0; i < nodesToRemove.length; i++) {
                model.removeNodeFromParent(nodesToRemove[i]);
            }
            if (AlAblak != null && AlAblak.Tabla != null && AlAblak.Tabla.fa != null) {
                SwingUtilities.invokeLater(() -> AlAblak.Tabla.fa.ListaFrissit());
            }
        }
    }

    private RajzElem rajzElemAzElemekben(RajzElem eredeti) {
        if (eredeti == null || AlAblak == null || !(AlAblak.TervRajzLabel instanceof TervRajz rajz)) {
            return eredeti;
        }
        for (RajzElem elem : rajz.Elemek) {
            if (elem != null && elem.getId() == eredeti.getId()) {
                return elem;
            }
        }
        return eredeti;
    }

    public int getSourceActions(JComponent c) {
        return COPY_OR_MOVE;
    }

    public boolean importData(TransferHandler.TransferSupport support) {
        if(!canImport(support)) {
            return false;
        }
        // Extract transfer data.
        DefaultMutableTreeNode[] nodes = null;
        try {
            Transferable t = support.getTransferable();
            nodes = (DefaultMutableTreeNode[])t.getTransferData(nodesFlavor);
        } catch(UnsupportedFlavorException ufe) {
            AlAblak.logger.info("UnsupportedFlavor: " + ufe.getMessage());
        } catch(java.io.IOException ioe) {
            AlAblak.logger.info("I/O error: " + ioe.getMessage());
        }
        // Get drop location info.
        JTree.DropLocation dl =
                (JTree.DropLocation)support.getDropLocation();
        int childIndex = dl.getChildIndex();
        TreePath dest = dl.getPath();
        DefaultMutableTreeNode parent =
                (DefaultMutableTreeNode)dest.getLastPathComponent();
        JTree tree = (JTree)support.getComponent();
        DefaultTreeModel model = (DefaultTreeModel)tree.getModel();
        // Configure for drop mode.
        int index = childIndex;    // DropMode.INSERT
        if(childIndex == -1) {     // DropMode.ON
            index = parent.getChildCount();
        }
        // Add data to model.
        for(int i = 0; i < nodes.length; i++) {
            model.insertNodeInto(nodes[i], parent, index++);
        }
        return true;
    }

    public String toString() {
        return getClass().getName();
    }

    public class NodesTransferable implements Transferable {
        DefaultMutableTreeNode[] nodes;

        public NodesTransferable(DefaultMutableTreeNode[] nodes) {
            this.nodes = nodes;
        }

        public Object getTransferData(DataFlavor flavor)
                throws UnsupportedFlavorException {
            if(!isDataFlavorSupported(flavor))
                throw new UnsupportedFlavorException(flavor);
            return nodes;
        }

        public DataFlavor[] getTransferDataFlavors() {
            return flavors;
        }

        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return nodesFlavor.equals(flavor);
        }
    }
}