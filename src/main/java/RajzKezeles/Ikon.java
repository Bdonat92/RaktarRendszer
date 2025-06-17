package RajzKezeles;


import java.awt.Component;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import static javax.swing.SwingConstants.CENTER;
import static javax.swing.SwingConstants.LEFT;

class Ikon {
    private final String text;
    private final Icon icon;

    public Ikon(String text, Icon icon) {
        this.text = text;
        this.icon = icon;
    }

    public String getText() {
        return text;
    }

    public Icon getIcon() {
        return icon;
    }

    @Override
    public String toString() {
        return text; // Fontos, hogy a név is látszódjon
    }
}

// Egyedi renderer az ikonok és szövegek megjelenítésére
class IconComboBoxRenderer extends JLabel implements ListCellRenderer<Ikon> {
    public IconComboBoxRenderer() {
        setOpaque(true);
        setHorizontalAlignment(LEFT);
        setVerticalAlignment(CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends Ikon> list, Ikon value, int index, boolean isSelected, boolean cellHasFocus) {
        if (value != null) {
            setText(value.getText());
            setIcon(value.getIcon());
        } else {
            setText("");
            setIcon(null);
        }

        if (isSelected) {
            setBackground(list.getSelectionBackground());
            setForeground(list.getSelectionForeground());
        } else {
            setBackground(list.getBackground());
            setForeground(list.getForeground());
        }

        return this;
    }
}