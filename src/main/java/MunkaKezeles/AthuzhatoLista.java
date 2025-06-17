package MunkaKezeles;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.*;

public class AthuzhatoLista extends JPanel {
    private static final Logger logger = Logger.getLogger(AthuzhatoLista.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    
    DefaultListModel from = new DefaultListModel();
    DefaultListModel move = new DefaultListModel();
    JList dragFrom;
    
    public AthuzhatoLista() {
        TeljesLista();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        dragFrom = new JList(from);
        dragFrom.setTransferHandler(new AthuzhatoLista.FromTransferHandler());
        dragFrom.setPrototypeCellValue("List Item WWWWWW");
        dragFrom.setDragEnabled(true);
        dragFrom.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JLabel label = new JLabel("Választható adatok:");
        label.setAlignmentX(0f);
        add(label);
        JScrollPane sp = new JScrollPane(dragFrom);
        sp.setAlignmentX(0f);
        add(sp);
        
        JList moveTo = new JList(move);
        moveTo.setTransferHandler(new AthuzhatoLista.ToTransferHandler(TransferHandler.MOVE));
        moveTo.setDropMode(DropMode.INSERT);
        moveTo.setDragEnabled(true);
        
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        sp = new JScrollPane(moveTo);
        sp.setAlignmentX(0f);
        add(sp);
        label = new JLabel("Munka megnevezésének mintája:");
        label.setAlignmentX(0f);
        add(label);
        sp.setAlignmentX(0f);
        add(sp);
        setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 0));

    }
    
    void torol() {
        from.removeAllElements();
        move.removeAllElements();
        TeljesLista();
    }
    
    void TeljesLista() {
        from.add(0,"Város");
        from.add(1,"Megrendelő");
        from.add(2,"Év-hó");
        from.add(3,"Épületnév");
        from.add(4,"TeljesCím");
    }
    
    class FromTransferHandler extends TransferHandler {
        public int getSourceActions(JComponent comp) {
            return COPY_OR_MOVE;
        }

        private int index = 0;

        public Transferable createTransferable(JComponent comp) {
            index = dragFrom.getSelectedIndex();
            if (index < 0 || index >= from.getSize()) {
                return null;
            }

            return new StringSelection((String)dragFrom.getSelectedValue());
        }
        
        public void exportDone(JComponent comp, Transferable trans, int action) {
            if (action != MOVE) {
                return;
            }

            from.removeElementAt(index);
        }
    }
    
    class ToTransferHandler extends TransferHandler {
        int action;
        
        public ToTransferHandler(int action) {
            this.action = action;
        }
        
        public boolean canImport(TransferHandler.TransferSupport support) {
            // for the demo, we'll only support drops (not clipboard paste)
            if (!support.isDrop()) {
                return false;
            }

            // we only import Strings
            if (!support.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                return false;
            }

            boolean actionSupported = (action & support.getSourceDropActions()) == action;
            if (actionSupported) {
                support.setDropAction(action);
                return true;
            }

            return false;
        }

        public boolean importData(TransferHandler.TransferSupport support) {
            // if we can't handle the import, say so
            if (!canImport(support)) {
                return false;
            }

            // fetch the drop location
            JList.DropLocation dl = (JList.DropLocation)support.getDropLocation();

            int index = dl.getIndex();

            // fetch the data and bail if this fails
            String data;
            try {
                data = (String)support.getTransferable().getTransferData(DataFlavor.stringFlavor);
            } catch (UnsupportedFlavorException e) {
                return false;
            } catch (java.io.IOException e) {
                return false;
            }

            JList list = (JList)support.getComponent();
            DefaultListModel model = (DefaultListModel)list.getModel();
            model.insertElementAt(data, index);

            Rectangle rect = list.getCellBounds(index, index);
            list.scrollRectToVisible(rect);
            list.setSelectedIndex(index);
            list.requestFocusInWindow();

            return true;
        }  
    } 
}
