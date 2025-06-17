package MunkaKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.GridLayout;
import java.beans.PropertyVetoException;
import java.util.ArrayList;
import java.util.Vector;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;

public class MunkaArakPanel extends JPanel {
    private static final Logger logger = Logger.getLogger(MunkaArakPanel.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


    
    DefaultComboBoxModel dcbmLegordulo = new DefaultComboBoxModel();
    JComboBox cbLegordulo;
    LegorduloMyComboBoxRenderer rendererLegordulo;
    Vector columnNames = new Vector();
    JTable tabla;
    Vector tabla_adatok = new Vector();
    KezeloFelulet FoAblak;
    MunkaDij AblakAl;
    String[] HAdatok;
    int AdatSzam = 0;
    
    public MunkaArakPanel(KezeloFelulet foAblak, final MunkaDij ListaAblak) {
        HAdatok = new String[15];
        FoAblak = foAblak;
        AblakAl = ListaAblak;
        
        columnNames.add("Megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Egység");
        columnNames.add("Nettó ár");
        columnNames.add("Bruttó ár");
        MyTableModel mtm = new MyTableModel();
        
        tabla = new JTable(mtm);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setSize(750, 200);
        setLayout(new GridLayout(1, 1));
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setSize(750, 200);
        //add(scroll);
        cbLegordulo = new JComboBox(dcbmLegordulo);
        tabla.setRowHeight(25);
        
        TableColumn tc1 = tabla.getColumnModel().getColumn(1);
        cbLegordulo.setRenderer(new LegorduloMyComboBoxRenderer());
        tc1.setCellEditor(new DefaultCellEditor(cbLegordulo));
        
        ListSelectionModel listSelectionModel = tabla.getSelectionModel();
        tabla.setSelectionModel(listSelectionModel);
    }
    
    public void Torol(int teljes) {
        tabla_adatok.removeAllElements();
        tabla.repaint();
        tabla.revalidate();
        if(teljes == 1) {
            HAdatok = new String[AdatSzam];
        }
    }


    

    
    
    class LegorduloMyComboBoxRenderer extends BasicComboBoxRenderer {
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            if (isSelected) {
                setBackground(list.getSelectionBackground());
                setForeground(list.getSelectionForeground());
                
            } else {
                setBackground(list.getBackground());
                setForeground(list.getForeground());
            }
            
            setFont(list.getFont());
            setText((String) value);
            return this;
        }
    }
    
    class MyTableModel extends AbstractTableModel {
        public int getColumnCount() {
            return columnNames.size();
        }
        
        public int getRowCount() {
            return tabla_adatok.size();
        }
        
        public Object getValueAt(int row, int col) {
            
            KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
            
            if (col == 0) {
                return (ka.elso_oszlop != null) ? ka.elso_oszlop : " - ";
            }
            if (col == 1) {
                return ka.masodik_oszlop;
            }
            if (col == 2) {
                return ka.harmadik_oszlop;
            }
            if (col == 3) {
                return ka.negyedik_oszlop;
            }
            if (col == 4) {
                return ka.otodik_oszlop;
            }
            return null;
        }
        
        public Class getColumnClass(int col) {
            if (col == 0) {
                return "".getClass();
            }
            if (col == 1) {
                return "".getClass();
            }
            return " ".getClass();
        }
        
        public void addRow(String Oszlop1, String Oszlop2) {
            KulonbozoAdatok ka_2;
            Vector masodikSor_masodik_adat = new Vector();
            masodikSor_masodik_adat.add("Ice-fruit");
            masodikSor_masodik_adat.add("Norbi-rovarölőszer");
            //ka_2 = new KulonbozoAdatok("ujsor", masodikSor_masodik_adat);
        }
        
        public String getColumnName(int col) {
            return (String) columnNames.get(col);
        }
        
        
        public boolean isCellEditable(int arg0, int arg1) {
            boolean visszater = false;
            return visszater;
        }
    }
    
    class KulonbozoAdatok {
        
        private String elso_oszlop = "";
        private String masodik_oszlop = "";
        public String harmadik_oszlop = "";
        public String negyedik_oszlop = "";
        public String otodik_oszlop = "";
        
        public KulonbozoAdatok(String tetel, String menny, String egyseg, String netto_ar, String brutto_ar) {
            this.elso_oszlop = tetel;
            this.masodik_oszlop = menny;
            this.harmadik_oszlop = egyseg;
            this.negyedik_oszlop = netto_ar;
            this.otodik_oszlop = brutto_ar;
        }
    }
}