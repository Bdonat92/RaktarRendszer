package ui.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDesktopPane;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import FoSzal.Hatterkep;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import javax.swing.plaf.basic.BasicInternalFrameUI;

public final class AppTheme {
    private AppTheme() {}

    public static final Color BG_APP = new Color(245, 248, 252);
    public static final Color BG_CARD = new Color(255, 255, 255);
    public static final Color BG_MENU = new Color(236, 242, 249);
    public static final Color ACCENT = new Color(40, 98, 162);
    public static final Color ACCENT_SOFT = new Color(217, 231, 246);
    public static final Color TEXT_PRIMARY = new Color(24, 32, 41);
    public static final Color TEXT_SECONDARY = new Color(75, 90, 107);
    public static final Color BORDER = new Color(206, 218, 232);
    public static final Color TABLE_HEADER = new Color(232, 240, 250);
    public static final Color TABLE_SELECTION = new Color(210, 228, 248);

    public static final Font FONT_NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_STRONG = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_MENU = new Font("Segoe UI", Font.BOLD, 13);

    public static void applyLookAndFeelDefaults() {
        UIManager.put("OptionPane.yesButtonText", "Igen");
        UIManager.put("OptionPane.noButtonText", "Nem");
        UIManager.put("OptionPane.okButtonText", "Rendben");
        UIManager.put("OptionPane.cancelButtonText", "Mégse");

        UIManager.put("Panel.background", BG_APP);
        UIManager.put("Label.foreground", TEXT_PRIMARY);
        UIManager.put("Label.font", FONT_NORMAL);

        UIManager.put("MenuBar.background", BG_MENU);
        UIManager.put("Menu.background", BG_MENU);
        UIManager.put("Menu.selectionBackground", ACCENT_SOFT);
        UIManager.put("Menu.selectionForeground", TEXT_PRIMARY);
        UIManager.put("Menu.foreground", TEXT_PRIMARY);
        UIManager.put("Menu.font", FONT_MENU);

        UIManager.put("MenuItem.background", BG_CARD);
        UIManager.put("MenuItem.selectionBackground", ACCENT_SOFT);
        UIManager.put("MenuItem.selectionForeground", TEXT_PRIMARY);
        UIManager.put("MenuItem.foreground", TEXT_PRIMARY);
        UIManager.put("MenuItem.font", FONT_NORMAL);

        UIManager.put("Button.font", FONT_NORMAL);
        UIManager.put("Button.background", BG_CARD);
        UIManager.put("Button.foreground", TEXT_PRIMARY);
        UIManager.put("Button.margin", new Insets(6, 12, 6, 12));

        UIManager.put("TextField.font", FONT_NORMAL);
        UIManager.put("TextArea.font", FONT_NORMAL);
        UIManager.put("TextField.background", BG_CARD);
        UIManager.put("TextField.foreground", TEXT_PRIMARY);
        UIManager.put("TextField.caretForeground", TEXT_PRIMARY);
        UIManager.put("ComboBox.font", FONT_NORMAL);

        UIManager.put("Table.font", FONT_NORMAL);
        UIManager.put("Table.foreground", TEXT_PRIMARY);
        UIManager.put("Table.background", BG_CARD);
        UIManager.put("Table.selectionBackground", TABLE_SELECTION);
        UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("TableHeader.font", FONT_STRONG);
        UIManager.put("TableHeader.background", TABLE_HEADER);
        UIManager.put("TableHeader.foreground", TEXT_PRIMARY);

        UIManager.put("TabbedPane.font", FONT_STRONG);
        UIManager.put("TabbedPane.background", BG_APP);
        UIManager.put("TabbedPane.foreground", TEXT_PRIMARY);
        UIManager.put("TabbedPane.tabInsets", new Insets(6, 14, 6, 14));
        UIManager.put("TabbedPane.tabAreaInsets", new Insets(4, 4, 4, 4));

        UIManager.put("ScrollPane.background", BG_CARD);
        UIManager.put("Viewport.background", BG_CARD);
        UIManager.put("Tree.font", FONT_NORMAL);
        UIManager.put("List.font", FONT_NORMAL);
    }

    public static void styleFrameTree(Component root) {
        if (root == null) {
            return;
        }
        styleRecursively(root);
    }

    /**
     * Fül/szálas nézet: „lap” kinézet (nincs címsor). Lebegő MDI esetén a keret a {@link JDesktopPane}
     * közvetlen gyerekeként van — ott meg kell tartani a LAF keretet és a címsort (mozgatás, bezárás).
     */
    public static void makeInternalFrameFrameless(JInternalFrame frame) {
        if (frame.getParent() instanceof JDesktopPane) {
            return;
        }
        frame.setBorder(null);
        if (frame.getUI() instanceof BasicInternalFrameUI) {
            BasicInternalFrameUI ui = (BasicInternalFrameUI) frame.getUI();
            ui.setNorthPane(null);
        }
    }

    private static void styleRecursively(Component component) {
        if (component == null) {
            return;
        }

        component.setFont(FONT_NORMAL);

        // JLayeredPane (JDesktopPane, stb.): ne fessük ki teli háttérrel — eltakarja a háttérképet / rétegeket.
        // Hatterkep: saját paintComponent, ne írjuk felül egy színnel.
        if (component instanceof JPanel && !(component instanceof JLayeredPane) && !(component instanceof Hatterkep)) {
            component.setBackground(BG_APP);
        }

        if (component instanceof JInternalFrame) {
            JInternalFrame frame = (JInternalFrame) component;
            makeInternalFrameFrameless(frame);

            // Some legacy windows restore their own frame UI later; keep stripping titlebar/border.
            if (frame.getClientProperty("borotaFramelessHook") == null) {
                frame.putClientProperty("borotaFramelessHook", Boolean.TRUE);
                frame.addPropertyChangeListener("UI", evt -> makeInternalFrameFrameless(frame));
                frame.addHierarchyListener(evt -> SwingUtilities.invokeLater(() -> makeInternalFrameFrameless(frame)));
            }
        }

        if (component instanceof JLabel) {
            component.setForeground(TEXT_PRIMARY);
        }

        if (component instanceof JButton) {
            JButton button = (JButton) component;
            button.setBackground(BG_CARD);
            button.setForeground(TEXT_PRIMARY);
            button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(6, 12, 6, 12)
            ));
            button.setFocusPainted(false);
        }

        if (component instanceof JTextField) {
            JTextField textField = (JTextField) component;
            textField.setBackground(BG_CARD);
            textField.setForeground(TEXT_PRIMARY);
            textField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(5, 8, 5, 8)
            ));
        }

        if (component instanceof JComboBox) {
            JComboBox<?> comboBox = (JComboBox<?>) component;
            comboBox.setBackground(BG_CARD);
            comboBox.setForeground(TEXT_PRIMARY);
        }

        if (component instanceof JMenuBar) {
            JMenuBar menuBar = (JMenuBar) component;
            menuBar.setBackground(BG_MENU);
            menuBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        }

        if (component instanceof JMenuItem) {
            JMenuItem menuItem = (JMenuItem) component;
            menuItem.setForeground(TEXT_PRIMARY);
            menuItem.setFont(FONT_NORMAL);
        }

        if (component instanceof JTable) {
            JTable table = (JTable) component;
            Object egyediMagassag = table.getClientProperty("AppTheme.rowHeight");
            // setRowHeight(int) mindig törli a per-row magasságokat — csak akkor hívjuk,
            // ha a tábla alap magassága tényleg változik (pl. Árfigyelő kategória-sorok).
            int celMagassag = (egyediMagassag instanceof Integer mag && mag > 0) ? mag : 28;
            if (table.getRowHeight() != celMagassag) {
                table.setRowHeight(celMagassag);
            }
            table.setBackground(BG_CARD);
            table.setForeground(TEXT_PRIMARY);
            table.setSelectionBackground(TABLE_SELECTION);
            table.setGridColor(BORDER);
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setBackground(TABLE_HEADER);
                header.setForeground(TEXT_PRIMARY);
                header.setFont(FONT_STRONG);
                header.setPreferredSize(new Dimension(header.getPreferredSize().width, 30));
            }
        }

        if (component instanceof JTree) {
            JTree tree = (JTree) component;
            tree.setRowHeight(26);
            tree.setBackground(BG_CARD);
            tree.setForeground(TEXT_PRIMARY);
        }

        if (component instanceof JScrollPane) {
            JScrollPane scrollPane = (JScrollPane) component;
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            scrollPane.getViewport().setBackground(BG_CARD);
        }

        if (component instanceof JTabbedPane) {
            JTabbedPane tabbedPane = (JTabbedPane) component;
            tabbedPane.setBackground(BG_APP);
            tabbedPane.setForeground(TEXT_PRIMARY);
        }

        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                styleRecursively(child);
            }
        }
    }
}
