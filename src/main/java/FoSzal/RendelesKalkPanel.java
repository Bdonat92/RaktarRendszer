package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;

import java.awt.Component;
import java.awt.GridLayout;
import java.beans.PropertyVetoException;
import java.util.Vector;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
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

public class RendelesKalkPanel extends JPanel {
    private static final Logger logger = Logger.getLogger(RendelesKalkPanel.class.getName());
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
    RendelesKalk AblakAl;
    
    
    public RendelesKalkPanel(KezeloFelulet foAblak, final RendelesKalk ListaAblak) {
        FoAblak = foAblak;
        AblakAl = ListaAblak;
        
        comboAdatCsere(0);
        
        columnNames.add("Megnevezés");
        columnNames.add("Egység");
        columnNames.add("Netto egység ár");
        columnNames.add("Mennyiség");
        columnNames.add("Össz nettó");
        columnNames.add("Össz bruttó");
        columnNames.add(" ");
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
        listSelectionModel.addListSelectionListener(new ListaFigyelo());
        tabla.setSelectionModel(listSelectionModel);
        tabla.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if(evt.getClickCount() == 2) {
                    if(tabla.getSelectedColumn() == 6) {
                        ListaAblak.TablaValt = 1;
                        String nev = tabla.getValueAt(tabla.getSelectedRow(), 0).toString();
                        int hely = 0;
                        for(int x = 0; x < ListaAblak.TermekLista.getItemCount(); x++) {
                            if(ListaAblak.TermekLista.getItemAt(x).equals(nev)) {
                                hely = x;
                                continue;
                            }
                        }

                        ListaAblak.box.removeItemAt(hely);
                        ListaAblak.box.addItem(nev,hely);
                        tabla_adatok.remove(tabla.getSelectedRow());
                        tabla.repaint();
                        tabla.revalidate();
                    }
                };
            }
        });
    }
    
    public void TablaLekeres(RendelesKalk Ablak, String nev, Vector lista, String netto_ar, String brutto_ar) {
        KulonbozoAdatok ka_1 = new KulonbozoAdatok(nev, lista, netto_ar, brutto_ar);
        ka_1.kivalHarmadik = lista.get(0).toString();
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();
    }
    
    
    private void comboAdatCsere(int sor_index) {
        if(tabla_adatok.size() > 0) {
            KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(sor_index);
            Vector aktualis_adatok = ka.getMasodik_oszlop();
            dcbmLegordulo.removeAllElements();
            for (int i = 0; i < aktualis_adatok.size(); i++) {
                dcbmLegordulo.addElement((String) aktualis_adatok.get(i));
            }
            if(tabla != null) {
                AblakAl.logger.info(aktualis_adatok.get(0).toString());
                //ka.kivalHarmadik = aktualis_adatok.get(sor_index).toString();
                //tabla.setValueAt(aktualis_adatok.get(0), 0, 1);
                repaint();
                revalidate();
            }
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
                return (ka.getElso_oszlop() != null) ? ka.getElso_oszlop() : " - ";
            }
            if (col == 1) {
                return ka.kivalHarmadik;
            }
            if (col == 2) {
                return ka.harmadik_oszlop;
            }
            if (col == 3) {
                return ka.mennyiseg;
            }
            if (col == 4) {
                return ka.ossz_netto;
            }
            if (col == 5) {
                return ka.ossz_brutto;
            }
            if (col == 6) {
                ImageIcon icon = new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
                return icon;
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
            if (col == 6) {
                return Icon.class;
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
        
        public void setValueAt(Object obj, int row, int col) {
            if (col == 1) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                
                if(obj != null) {
                    logger.info("ez lefut + " + ka.elso_oszlop + "\r\n");
                    ka.kivalHarmadik = obj.toString();
                    
                    String egyseg1 = FoAblak.mysql.Leker("termekek", "egyseg", "WHERE nev='"+ka.elso_oszlop+"'");
                    if(egyseg1.equals(obj.toString())) {
                        String netto_ar = FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+ka.elso_oszlop+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem().toString()+"'") +"'");
                        String brutto_ar = FoAblak.mysql.Leker("termekek", "brutto_ar", "WHERE nev='"+ka.elso_oszlop+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem().toString()+"'") +"'");
                        if(netto_ar.equals("")) {
                            netto_ar = "Nincs ár";
                        }
                        else {
                            netto_ar = netto_ar + " Ft";
                        }
                        if(brutto_ar.equals("")) {
                            brutto_ar = "Nincs ár";
                        }
                        else {
                            brutto_ar = brutto_ar + " Ft";
                        }
                        ka.harmadik_oszlop = netto_ar;
                        ka.negyedik_oszlop = brutto_ar;
                    }
                    else {
                        String netto_ar = FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+ka.elso_oszlop+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem().toString()+"'") +"'");
                        String brutto_ar = FoAblak.mysql.Leker("termekek", "brutto_ar2", "WHERE nev='"+ka.elso_oszlop+"' AND besz_id='"+FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem().toString()+"'") +"'");
                        if(netto_ar.equals("")) {
                            netto_ar = "Nincs ár";
                        }
                        else {
                            netto_ar = netto_ar + " Ft";
                        }
                        if(brutto_ar.equals("")) {
                            brutto_ar = "Nincs ár";
                        }
                        else {
                            brutto_ar = brutto_ar + " Ft";
                        }
                        ka.harmadik_oszlop = netto_ar;
                        ka.negyedik_oszlop = brutto_ar;
                    }
                    repaint();
                    revalidate();
                }
                //tabla.getModel().setValueAt(obj, row, col);
            }
            if(col == 2) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                if(obj.toString().equals("") || obj.toString().equals(" Ft") || obj.toString().equals("Ft") || obj.toString().equals("0 Ft")) {
                    ka.harmadik_oszlop = "Nincs ár";
                    ka.ossz_netto = "Nincs ár";
                    ka.ossz_brutto = "Nincs ár";
                }
                else {
                    ka.harmadik_oszlop = obj.toString().replaceAll(" Ft", "") + " Ft";
                    if(AblakAl.VeglegesKerdes == 0) {
                        new TorlesBelso(FoAblak,tabla.getValueAt(row, 0).toString()+"!;"+AblakAl.beszalitto.getSelectedItem()+"!;"+obj.toString().replaceAll(" Ft", "") + "!;" + tabla.getValueAt(row, 1).toString(),8).setVisible(true);
                    }
                    if(tabla.getValueAt(row, 2).equals("Nincs ár")) {
                        ka.ossz_netto = "Nincs ár";
                        ka.ossz_brutto = "Nincs ár";
                    }
                    else {
                        double netto_AR = Funkciok.SzovegDoublera(tabla.getValueAt(row, 2).toString().replaceAll(" Ft", ""));
                        double brutto_AR = netto_AR * ((Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))*0.01)+1);
                        ka.ossz_netto = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(ka.mennyiseg) * netto_AR) + " Ft";
                        ka.ossz_brutto = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(ka.mennyiseg) * brutto_AR) + " Ft";
                    }
                    repaint();
                    revalidate();
                }
            }
            if(col == 3) {
                KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
                ka.mennyiseg = obj.toString();
                if(tabla.getValueAt(row, 2).equals("Nincs ár")) {
                    ka.ossz_netto = "Nincs ár";
                    ka.ossz_brutto = "Nincs ár";
                }
                else {
                    double netto_AR = Funkciok.SzovegDoublera(tabla.getValueAt(row, 2).toString().replaceAll(" Ft", "").replaceAll(",","."));
                    double brutto_AR = netto_AR * ((Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'"))*0.01)+1);
                    ka.ossz_netto = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(obj.toString().replaceAll(",", ".")) * netto_AR) + " Ft";
                    ka.ossz_brutto = FoAblak.tizedesjegyD(Funkciok.SzovegDoublera(obj.toString().replaceAll(",", ".")) * brutto_AR) + " Ft";
                }
                repaint();
                revalidate();
            }
        }
        
        public boolean isCellEditable(int arg0, int arg1) {
            boolean visszater = false;
            if(arg1 == 1) {
                visszater = true;
            }
            if(arg1 == 2) {
                visszater = true;
            }
            if(arg1 == 3) {
                visszater = true;
            }
            return visszater;
        }
    }
    
    class ListaFigyelo implements ListSelectionListener {
        public void valueChanged(ListSelectionEvent e) {
            int selectedIndex = tabla.getSelectedRow();
            if(selectedIndex != -1){
                RendelesKalkPanel.logger.info(selectedIndex + "");
                //System.out.print(selectedIndex);
                comboAdatCsere(selectedIndex);
            }
        }
    }
    
    class KulonbozoAdatok {
        
        private String elso_oszlop = "";
        private Vector masodik_oszlop = new Vector();
        private String harmadik_oszlop = "";
        public String kivalHarmadik = "";
        public String mennyiseg = "0";
        public String ossz_netto = "0 Ft";
        public String ossz_brutto = "0 Ft";
        private String negyedik_oszlop = "";
        
        public KulonbozoAdatok(String nev, Vector lista, String netto_ar, String brutto_ar) {
            this.elso_oszlop = nev;
            this.masodik_oszlop = lista;
            this.harmadik_oszlop = netto_ar;
            this.negyedik_oszlop = brutto_ar;
        }
        
        public String getElso_oszlop() {
            return elso_oszlop;
        }
        
        public void setElso_oszlop(String elso_oszlop) {
            this.elso_oszlop = elso_oszlop;
        }
        
        public Vector getMasodik_oszlop() {
            return masodik_oszlop;
        }
        
        public void setMasodik_oszlop(Vector harmadik_oszlop) {
            this.masodik_oszlop = harmadik_oszlop;
        }
    }
}