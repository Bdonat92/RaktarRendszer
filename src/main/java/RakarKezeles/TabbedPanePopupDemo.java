package RakarKezeles;

import javax.swing.*;
import java.awt.event.*;

public class TabbedPanePopupDemo {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TabbedPanePopupDemo().createAndShowGUI());
    }

    private void createAndShowGUI() {
        JFrame frame = new JFrame("TabbedPane Popup Demo");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // JTabbedPane létrehozása és néhány lap hozzáadása
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Lap 1", new JLabel("Tartalom 1"));
        tabbedPane.addTab("Lap 2", new JLabel("Tartalom 2"));
        tabbedPane.addTab("Lap 3", new JLabel("Tartalom 3"));
        tabbedPane.addTab("Lap 4", new JLabel("Tartalom 4"));

        // Popup menü létrehozása két menüponttal
        JPopupMenu popupMenu = new JPopupMenu();
        JMenuItem closeOthersItem = new JMenuItem("Többi lap bezárása");
        JMenuItem closeAllItem = new JMenuItem("Összes lap bezárása");
        popupMenu.add(closeOthersItem);
        popupMenu.add(closeAllItem);

        // Ebben a tömbben (egy elem) tároljuk az aktuális (jobb klikkes) lap indexét
        final int[] currentTabIndex = { -1 };

        // Egységes metódus a popup megjelenítésére
        MouseAdapter mouseAdapter = new MouseAdapter() {
            private void showPopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    currentTabIndex[0] = tabbedPane.indexAtLocation(e.getX(), e.getY());
                    if (currentTabIndex[0] != -1) {
                        popupMenu.show(tabbedPane, e.getX(), e.getY());
                    }
                }
            }
            @Override
            public void mousePressed(MouseEvent e) {
                showPopup(e);
            }
            @Override
            public void mouseReleased(MouseEvent e) {
                showPopup(e);
            }
        };

        // MouseListener hozzáadása a tabbedPane-hez
        tabbedPane.addMouseListener(mouseAdapter);

        // "Többi lap bezárása" opció action listener-je
        closeOthersItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // A jobb-klikkel kiválasztott lap indexe currentTabIndex[0]
                int selectedTab = currentTabIndex[0];
                // Az összes lapot az utolsótól az elejéig töröljük, hogy az indexek ne változzanak közben
                for (int i = tabbedPane.getTabCount() - 1; i >= 0; i--) {
                    if (i != selectedTab) {
                        tabbedPane.removeTabAt(i);
                    }
                }
            }
        });

        // "Összes lap bezárása" opció action listener-je
        closeAllItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tabbedPane.removeAll();
            }
        });

        frame.add(tabbedPane);
        frame.setSize(400, 300);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
