package TermekKezeles;

import java.awt.Color;
import java.awt.Component;
import java.util.HashSet;
import java.util.Set;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.plaf.basic.BasicComboBoxRenderer;

public class DisabledItemsComboBox extends JComboBox {
    
    public DisabledItemsComboBox() {
        super();
        super.setRenderer(new DisabledItemsRenderer());
    }
    
    private Set disabled_items = new HashSet();
    
    public void addItem(Object anObject, boolean disabled) {
        super.addItem(anObject);
        if (disabled) {
            disabled_items.add(getItemCount() - 1);
        }
    }
    
    public void addItem(Object anObject, boolean disabled, int hely) {
        DisabledItemsComboBox klon = new DisabledItemsComboBox();
        int minusz = 0;
        for(int a = 0; a < super.getItemCount(); a++) {
            klon.addItem(getItemAt(a));
        }

        super.removeAllItems();
        for(int b = 0; b <= klon.getItemCount(); b++) {
            if(hely == b) {
                addItem(anObject,true);
                minusz++;
            }
            else {
                super.addItem(klon.getItemAt(b-minusz));
            }
        }
        
        if (disabled) {
            disabled_items.add(anObject);
        }
    }
    
    public void addItem(Object anObject, int hely) {
        DisabledItemsComboBox klon = new DisabledItemsComboBox();
        int minusz = 0;
        for(int a = 0; a < super.getItemCount(); a++) {
            klon.addItem(getItemAt(a));
        }

        super.removeAllItems();
        for(int b = 0; b <= klon.getItemCount(); b++) {
            if(hely == b) {
                addItem(anObject);
                minusz++;
            }
            else {
                super.addItem(klon.getItemAt(b-minusz));
            }
        }
    }
    
    @Override
    public void removeAllItems() {
        super.removeAllItems();
        disabled_items = new HashSet();
    }
    
    @Override
    public void removeItemAt(final int anIndex) {
        super.removeItemAt(anIndex);
        disabled_items.remove(anIndex);
    }
    @Override
    public void removeItem(final Object anObject) {
        for (int i = 0; i < getItemCount(); i++) {
        if (getItemAt(i) == anObject) {
            disabled_items.remove(i);
        }
    }
        super.removeItem(anObject);
    }
    
    @Override
    public void setSelectedIndex(int index) {
        if (!disabled_items.contains(index)) {
            super.setSelectedIndex(index);
        }
    }
    
    private class DisabledItemsRenderer extends BasicComboBoxRenderer {
        
        @Override
        public Component getListCellRendererComponent(JList list,
        Object value,
        int index,
        boolean isSelected,
        boolean cellHasFocus) {
            
            if (isSelected) {
                setBackground(list.getSelectionBackground());
                setForeground(list.getSelectionForeground());
            } else {
                setBackground(list.getBackground());
                setForeground(list.getForeground());
            }
            if (disabled_items.contains(index)) {
                setBackground(new Color(164, 207, 215));
                setForeground(new Color(31, 65, 71));
            }
            setFont(list.getFont());
            setText((value == null) ? "" : value.toString());
            return this;
        }
    }
}


