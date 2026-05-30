package RakarKezeles;

import FoSzal.KezeloFelulet;
import FoSzal.Funkciok;
import java.util.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

public class NavInvoiceQueueFrame extends javax.swing.JInternalFrame {
    private KezeloFelulet FoAblak;
    Border EredetiBorder = null;
    private JTable table;
    private JButton acceptBtn;
    private JButton deleteBtn;

    public NavInvoiceQueueFrame(KezeloFelulet ablak) {
        this.FoAblak = ablak;
        initComponents();
        loadProducts();
        loadQueue();
        Beill();
    }
    
    public void Beill() {
        EredetiBorder = KezeloFelulet.mdIFrameKeretEltuntetTabhoz(this);
        if(FoAblak.ValtoAblak.getTabCount() == 0) {
            FoAblak.ValtoAblak.show();
        }
        FoAblak.ValtoAblak.addTab(this.getTitle(), this);
        FoAblak.ValtoAblak.setSelectedIndex(FoAblak.ValtoAblak.getTabCount()-1);
        FoAblak.repaint();
    }

    private void initComponents() {
        setClosable(true);
        setIconifiable(true);
        setTitle("NAV számlák");
        setSize(700, 400);
        table = new JTable();
        table.setModel(new DefaultTableModel(
                new Object[][]{},
                new String[]{"ID","Számlaszám","Kód","Megnevezés","Mennyiség","Egységár","Meglévő termék"}
        ) {
            Class[] types = new Class[]{Object.class,Object.class,Object.class,Object.class,Object.class,Object.class,Object.class};
            boolean[] edit = new boolean[]{false,false,false,false,false,false,true};
            public Class getColumnClass(int column){ return types[column]; }
            public boolean isCellEditable(int r,int c){ return edit[c]; }
        });
        JScrollPane sp = new JScrollPane(table);
        acceptBtn = new JButton("Elfogad");
        deleteBtn = new JButton("Törlés");
        acceptBtn.addActionListener(e -> acceptSelected());
        deleteBtn.addActionListener(e -> deleteSelected());
        JPanel south = new JPanel();
        south.add(acceptBtn);
        south.add(deleteBtn);
        getContentPane().add(sp, java.awt.BorderLayout.CENTER);
        getContentPane().add(south, java.awt.BorderLayout.SOUTH);
    }

    private void loadProducts() {
        List<Map<String,Object>> rows = FoAblak.mysql.lekerAdatok("termekek", List.of("nev"), "ORDER BY nev");
        java.util.List<String> names = new ArrayList<>();
        for(Map<String,Object> r : rows) {
            Object n = r.get("nev");
            if(n!=null) names.add(n.toString());
        }
        TableColumn col = table.getColumnModel().getColumn(6);
        col.setCellEditor(new DefaultCellEditor(new JComboBox<>(names.toArray(new String[0]))));
    }

    private void loadQueue() {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        List<Map<String,Object>> rows = FoAblak.mysql.lekerAdatok(
            "nav_invoice_queue",
            List.of("id","invoice_number","product_code","product_description","quantity","unit_price"),
            "WHERE processed=0"
        );
        for(Map<String,Object> r : rows) {
            model.addRow(new Object[]{
                r.get("id"),
                r.get("invoice_number"),
                r.get("product_code"),
                r.get("product_description"),
                r.get("quantity"),
                r.get("unit_price"),
                null
            });
        }
    }

    private void acceptSelected() {
        int row = table.getSelectedRow();
        if(row == -1) return;
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        String name = model.getValueAt(row,6) != null ? model.getValueAt(row,6).toString() : model.getValueAt(row,3).toString();
        double qty = Funkciok.SzovegDoublera(model.getValueAt(row,4).toString());
        double price = Funkciok.SzovegDoublera(model.getValueAt(row,5).toString());
        RaktarUjAnyag win = new RaktarUjAnyag(FoAblak,false);
        win.addInvoiceRow(name, qty, price);
        win.show();
        String id = model.getValueAt(row,0).toString();
        FoAblak.mysql.AdatAtir("nav_invoice_queue","processed","1","WHERE id='"+id+"'");
        model.removeRow(row);
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if(row == -1) return;
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        String id = model.getValueAt(row,0).toString();
        FoAblak.mysql.AdatTorol("nav_invoice_queue","WHERE id='"+id+"'");
        model.removeRow(row);
    }
}