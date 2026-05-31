package RajzKezeles;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

/**
 * Elemfa drag-and-drop: elemek áthelyezése mappákba (rajzelem.mappa).
 */
final class TreeTransferHandler extends TransferHandler {

    private final DataFlavor nodesFlavor;
    private final DataFlavor[] flavors;
    private DefaultMutableTreeNode[] nodesToRemove;
    private final Tervezo alAblak;

    TreeTransferHandler(Tervezo ablak) {
        alAblak = ablak;
        DataFlavor flavor;
        try {
            String mimeType = DataFlavor.javaJVMLocalObjectMimeType
                    + ";class=\"" + DefaultMutableTreeNode[].class.getName() + "\"";
            flavor = new DataFlavor(mimeType);
        } catch (ClassNotFoundException e) {
            ablak.logger.info("ClassNotFound: " + e.getMessage());
            flavor = null;
        }
        nodesFlavor = flavor;
        flavors = flavor != null ? new DataFlavor[] {flavor} : new DataFlavor[0];
    }

    @Override
    public boolean canImport(TransferHandler.TransferSupport support) {
        if (nodesFlavor == null || !support.isDrop()) {
            return false;
        }
        support.setShowDropLocation(true);
        if (!support.isDataFlavorSupported(nodesFlavor)) {
            return false;
        }
        JTree.DropLocation dl = (JTree.DropLocation) support.getDropLocation();
        if (dl == null || dl.getPath() == null) {
            return false;
        }
        JTree tree = (JTree) support.getComponent();
        int dropRow = tree.getRowForPath(dl.getPath());
        if (dropRow < 0) {
            return false;
        }
        int[] selRows = tree.getSelectionRows();
        if (selRows == null) {
            return true;
        }
        for (int selRow : selRows) {
            if (selRow == dropRow) {
                return false;
            }
            DefaultMutableTreeNode treeNode = (DefaultMutableTreeNode) tree.getPathForRow(selRow)
                    .getLastPathComponent();
            for (TreeNode offspring : Collections.list(treeNode.depthFirstEnumeration())) {
                if (tree.getRowForPath(new TreePath(((DefaultMutableTreeNode) offspring).getPath())) == dropRow) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    protected Transferable createTransferable(JComponent c) {
        if (nodesFlavor == null) {
            return null;
        }
        JTree tree = (JTree) c;
        TreePath[] paths = tree.getSelectionPaths();
        if (paths == null || paths.length == 0) {
            return null;
        }
        List<DefaultMutableTreeNode> copies = new ArrayList<>();
        List<DefaultMutableTreeNode> toRemove = new ArrayList<>();
        DefaultMutableTreeNode firstNode = (DefaultMutableTreeNode) paths[0].getLastPathComponent();
        if (!mozgathatoFaNode(firstNode)) {
            return null;
        }
        HashSet<TreeNode> doneItems = new LinkedHashSet<>(paths.length);
        DefaultMutableTreeNode copy = copyNode(firstNode, doneItems, tree);
        copies.add(copy);
        toRemove.add(firstNode);
        for (int i = 1; i < paths.length; i++) {
            DefaultMutableTreeNode next = (DefaultMutableTreeNode) paths[i].getLastPathComponent();
            if (doneItems.contains(next) || !mozgathatoFaNode(next)) {
                continue;
            }
            if (next.getLevel() < firstNode.getLevel()) {
                break;
            } else if (next.getLevel() > firstNode.getLevel()) {
                copy.add(copyNode(next, doneItems, tree));
            } else {
                copies.add(copyNode(next, doneItems, tree));
                toRemove.add(next);
            }
            doneItems.add(next);
        }
        if (copies.isEmpty()) {
            return null;
        }
        DefaultMutableTreeNode[] nodes = copies.toArray(new DefaultMutableTreeNode[0]);
        nodesToRemove = toRemove.toArray(new DefaultMutableTreeNode[0]);
        return new NodesTransferable(nodes, flavors, nodesFlavor);
    }

    private static boolean mozgathatoFaNode(DefaultMutableTreeNode node) {
        if (!(node.getUserObject() instanceof RajzElem elem)) {
            return false;
        }
        return elem.getId() > 0;
    }

    private DefaultMutableTreeNode copyNode(DefaultMutableTreeNode node, HashSet<TreeNode> doneItems, JTree tree) {
        Object userObject = node.getUserObject();
        DefaultMutableTreeNode copy;
        if (userObject instanceof RajzElem originalData) {
            RajzElem newData = rajzElemAzElemekben(originalData);
            copy = new DefaultMutableTreeNode(newData);
        } else {
            copy = new DefaultMutableTreeNode(userObject);
        }
        doneItems.add(node);
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode childNode = (DefaultMutableTreeNode) node.getChildAt(i);
            copy.add(copyNode(childNode, doneItems, tree));
        }
        int row = tree.getRowForPath(new TreePath(copy.getPath()));
        if (row >= 0) {
            tree.expandRow(row);
        }
        return copy;
    }

    @Override
    protected void exportDone(JComponent source, Transferable data, int action) {
        if ((action & MOVE) != MOVE || nodesToRemove == null) {
            return;
        }
        JTree tree = (JTree) source;
        DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
        for (DefaultMutableTreeNode node : nodesToRemove) {
            model.removeNodeFromParent(node);
        }
        if (alAblak != null && alAblak.Tabla != null && alAblak.Tabla.fa != null) {
            SwingUtilities.invokeLater(() -> alAblak.Tabla.fa.ListaFrissit());
        }
    }

    private RajzElem rajzElemAzElemekben(RajzElem eredeti) {
        if (eredeti == null || alAblak == null || !(alAblak.TervRajzLabel instanceof TervRajz rajz)) {
            return eredeti;
        }
        for (RajzElem elem : rajz.Elemek) {
            if (elem != null && elem.getId() == eredeti.getId()) {
                return elem;
            }
        }
        return eredeti;
    }

    @Override
    public int getSourceActions(JComponent c) {
        return nodesFlavor != null ? COPY_OR_MOVE : NONE;
    }

    @Override
    public boolean importData(TransferHandler.TransferSupport support) {
        if (!canImport(support)) {
            return false;
        }
        DefaultMutableTreeNode[] nodes;
        try {
            Transferable t = support.getTransferable();
            nodes = (DefaultMutableTreeNode[]) t.getTransferData(nodesFlavor);
        } catch (UnsupportedFlavorException | IOException ex) {
            alAblak.logger.info("Fa DnD import hiba: " + ex.getMessage());
            return false;
        }
        if (nodes == null || nodes.length == 0) {
            return false;
        }
        JTree.DropLocation dl = (JTree.DropLocation) support.getDropLocation();
        TreePath dest = dl.getPath();
        DefaultMutableTreeNode parent = (DefaultMutableTreeNode) dest.getLastPathComponent();
        JTree tree = (JTree) support.getComponent();
        DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
        int childIndex = dl.getChildIndex();
        int index = childIndex >= 0 ? childIndex : parent.getChildCount();
        for (DefaultMutableTreeNode node : nodes) {
            model.insertNodeInto(node, parent, index++);
            frissitMappaAzAlmappaban(node, parent);
        }
        return true;
    }

    /** Mappa mező frissítése DB-ben és a rajz Elemek listában (fa DnD után). */
    private void frissitMappaAzAlmappaban(DefaultMutableTreeNode node, DefaultMutableTreeNode szuloFaNode) {
        int szuloMappaId = 0;
        if (szuloFaNode.getUserObject() instanceof RajzElem szulo) {
            szuloMappaId = FalNezetKoordinata.effektivMappaId(szulo.getId());
        }
        alkalmazMappaRekurziv(node, szuloMappaId);
    }

    private void alkalmazMappaRekurziv(DefaultMutableTreeNode node, int szuloMappaId) {
        if (node.getUserObject() instanceof RajzElem elem && elem.getId() > 0) {
            elem.mappa = szuloMappaId;
            RajzElem live = rajzElemAzElemekben(elem);
            if (live != null) {
                live.mappa = szuloMappaId;
            }
            if (alAblak != null && alAblak.FoAblak != null) {
                alAblak.FoAblak.mysql.AdatAtir("rajzelem", "mappa", String.valueOf(szuloMappaId),
                        "WHERE id='" + elem.getId() + "'");
            }
            int almappaId = elem.getId();
            for (int i = 0; i < node.getChildCount(); i++) {
                alkalmazMappaRekurziv((DefaultMutableTreeNode) node.getChildAt(i), almappaId);
            }
        }
    }

    /** Drag-and-drop átvitel – statikus belső osztály (ClassLoader számára). */
    static final class NodesTransferable implements Transferable {
        private final DefaultMutableTreeNode[] nodes;
        private final DataFlavor[] flavors;
        private final DataFlavor nodesFlavor;

        NodesTransferable(DefaultMutableTreeNode[] nodes, DataFlavor[] flavors, DataFlavor nodesFlavor) {
            this.nodes = nodes;
            this.flavors = flavors;
            this.nodesFlavor = nodesFlavor;
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) {
                throw new UnsupportedFlavorException(flavor);
            }
            return nodes;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return flavors.clone();
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return nodesFlavor != null && nodesFlavor.equals(flavor);
        }
    }
}
