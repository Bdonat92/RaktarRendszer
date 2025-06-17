package TermekKezeles;

import FoSzal.Funkciok;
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

public class BeszArakPanel extends JPanel {
    private static final Logger logger = Logger.getLogger(BeszArakPanel.class.getName());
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
    BeszArak AblakAl;
    String[] HAdatok;
    int AdatSzam = 0;
    
    public BeszArakPanel(KezeloFelulet foAblak, final BeszArak ListaAblak) {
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

    
    public void UjAblakFal(int szama, String nev, String egyseg, String arleker, int profil, int szimpla, String Gk)
    {
        logger.info("ÚjAblak");
        NincsTermek NincsTermek = new NincsTermek(FoAblak,szama,this);
        
        NincsTermek.termeknev.setText(nev);
        NincsTermek.egyseg.setText(egyseg);
        NincsTermek.ArLeker = arleker;
        NincsTermek.Beszallitok();
        NincsTermek.tipus = "Fal";
        NincsTermek.profil = profil;
        NincsTermek.szimpla = szimpla;
        NincsTermek.Gk = Gk;
        NincsTermek.show();
        FoAblak.TartalomTerulet.add(NincsTermek, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try
        {
            NincsTermek.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }
    
    public void UjAblakMennyezet(int szama, String nev, String egyseg, String arleker, String szerkezet, int szimplaSz, String fodem, int fuggesztes, int retegSz, String Gk)
    {
        logger.info("ÚjAblak");
        NincsTermek NincsTermek = new NincsTermek(FoAblak,szama,this);
        
        NincsTermek.termeknev.setText(nev);
        NincsTermek.egyseg.setText(egyseg);
        NincsTermek.ArLeker = arleker;
        NincsTermek.Beszallitok();
        NincsTermek.tipus = "Mennyezet";
        
        
        NincsTermek.szerkezet = szerkezet;
        NincsTermek.szimplaSz = szimplaSz;
        NincsTermek.fodem = fodem;
        NincsTermek.fuggesztes = fuggesztes;
        NincsTermek.retegSz = retegSz;
        NincsTermek.Gk = Gk;
        NincsTermek.show();
        FoAblak.TartalomTerulet.add(NincsTermek, javax.swing.JLayeredPane.DEFAULT_LAYER);
        try
        {
            NincsTermek.setSelected(true);
        } catch (PropertyVetoException ex) {
            logger.log(Level.SEVERE, "Hiba történt", ex);
        }
    }
    
    public void Fal(int profil, int szimpla, String Gk) {
        int besz_id = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem()+"'"));
        double netto;
        double netto_ossz = 0.0;
        KulonbozoAdatok ka_1;
        logger.info("0 adat: '"+HAdatok[0]+"'");
        if((FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='UW "+profil+" x 400' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[0] == null) || (AblakAl.EBesz.isSelected() && HAdatok[0] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='UW "+profil+" x 400' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[0] == null)) {
            UjAblakFal(0,"UW "+profil+" x 400","fm","netto_ar2",profil,szimpla,Gk);
        }
        else {
        //UW
            if(HAdatok[0] != null) {
                netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[0])*0.8);
            }
            else if(AblakAl.ABesz.isSelected()) {
                String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='UW "+profil+" x 400' AND besz_id='"+besz_id+"'");
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='UW "+profil+" x 400' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.8);
            }
            else {
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='UW "+profil+" x 400' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.8);
            }
            netto_ossz += netto;
            ka_1 = new KulonbozoAdatok("UW"+profil+" profil", "0.8", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
        }
        
        if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CW "+profil+" x 300' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[1] == null || (AblakAl.EBesz.isSelected() && HAdatok[1] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CW "+profil+" x 300' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[1] == null)) {
            UjAblakFal(1,"CW "+profil+" x 300","fm","netto_ar2",profil,szimpla,Gk);
        }
        else {
            //CW
            if(HAdatok[1] != null) {
                netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[1])*2);
            }
            else if(AblakAl.ABesz.isSelected()) {
                String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CW "+profil+" x 300' AND besz_id='"+besz_id+"'");
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CW "+profil+" x 300' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
            }
            else {
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CW "+profil+" x 300' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
            }
            netto_ossz += netto;
            ka_1 = new KulonbozoAdatok("CW"+profil+" profil", "2", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
        }
        
        
        //PAE szalag
        int szalag = profil;
        if(profil == 75) {
            szalag = 70;
        }
        else if(profil == 100) {
            szalag = 95;
        }
        logger.info("0 adat: '"+HAdatok[2]+"'");
        if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Szigetelö szivacs "+szalag+"mm (30méteres)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[2] == null || (AblakAl.EBesz.isSelected() && HAdatok[2] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Szigetelö szivacs "+szalag+"mm (30méteres)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[2] == null)) {
            UjAblakFal(2,"Szigetelö szivacs "+szalag+"mm (30méteres)","darab","netto_ar",profil,szimpla,Gk);
        }
        else {
            if(HAdatok[2] != null) {
                netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[2])/30) * 1.3);
            }
            else if(AblakAl.ABesz.isSelected()) {
                String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Szigetelö szivacs "+szalag+"mm (30méteres)' AND besz_id='"+besz_id+"'");
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Szigetelö szivacs "+szalag+"mm (30méteres)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 30) * 1.3);
            }
            else {
                netto = (Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Szigetelö szivacs "+szalag+"mm (30méteres)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 30) * 1.3);
            }
            netto_ossz += netto;
            ka_1 = new KulonbozoAdatok(szalag+"mm-es PAE szalag", "1.3", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
        }
        
        
        if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[3] == null || (AblakAl.EBesz.isSelected() && HAdatok[3] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[3] == null)) {
            UjAblakFal(3,"Beütö dübel 6/40 (200-as)","darab","netto_ar2",profil,szimpla,Gk);
        }
        else {
            //Műanyag 6/40-es dűbel
            if(HAdatok[3] != null) {
                netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[3])*1.8);
            }
            else if(AblakAl.ABesz.isSelected()) {
                String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'");
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.8);
            }
            else {
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.8);
            }
            netto_ossz += netto;
            ka_1 = new KulonbozoAdatok("Műanyag beütődűbel", "1.8", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
        }
        
        //Dupla, szimpla réteg vizsgálat
        if(szimpla == 1) {
            //Gipszkarton
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[4] == null || (AblakAl.EBesz.isSelected() && HAdatok[4] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[4] == null)) {
                UjAblakFal(4,Gk,"m2","netto_ar2",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[4] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[4])*2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok(Gk, "2", "m2", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            //25-ös csavar
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[5] == null || (AblakAl.EBesz.isSelected() && HAdatok[5] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[5] == null)) {
                UjAblakFal(5,"Fémmenetes csavar 3,5 x 25 (1000-es)","darab","netto_ar2",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[5] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[5])*26);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 26);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 26);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Fémmenetes csavar 3,5 x 25", "26", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        else {
            //Gipszkarton
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[4] == null || (AblakAl.EBesz.isSelected() && HAdatok[4] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[4] == null)) {
                UjAblakFal(4,Gk,"m2","netto_ar2",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[4] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[4])*4);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 4);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 4);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok(Gk, "4", "m2", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            //25-ös csavar
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[5] == null || (AblakAl.EBesz.isSelected() && HAdatok[5] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[5] == null)) {
                UjAblakFal(5,"Fémmenetes csavar 3,5 x 25 (1000-es)","darab","netto_ar2",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[5] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[5])*9);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 9);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 9);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Fémmenetes csavar 3,5 x 25", "9", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            //35-ös csavar
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[6] == null || (AblakAl.EBesz.isSelected() && HAdatok[6] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[6] == null)) {
                UjAblakFal(6,"Fémmenetes csavar 3,5 x 35 (1000-es)","darab","netto_ar2",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[6] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[6])*26);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 26);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 26);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Fémmenetes csavar 3,5 x 35", "26", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        
        //Q1
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[7] == null || (AblakAl.EBesz.isSelected() && HAdatok[7] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[7] == null)) {
                UjAblakFal(7,"Knauf Wandspachel (20kg)","zsák","netto_ar",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[7] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[7])/20)*0.6);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 20) * 0.6);
                }
                else {
                    netto = (Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 20) * 0.6);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Knauf Wandspachel (Q1)", "0.6", "kg", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        //Q2
        if(AblakAl.glettValt.getSelectedIndex() > 1) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[8] == null || (AblakAl.EBesz.isSelected() && HAdatok[8] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[8] == null)) {
                UjAblakFal(8,"Rimano Plus fehér 25 kg","zsák","netto_ar",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[8] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[8])/25)*0.2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 25) * 0.2);
                }
                else {
                    netto = Math.ceil(((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 25) * 0.2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Rimano Plus (Q2)", "0.2", "kg", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        //Q3
        if(AblakAl.glettValt.getSelectedIndex() > 2) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[8] == null || (AblakAl.EBesz.isSelected() && HAdatok[8] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[8] == null)) {
                UjAblakFal(8,"Rimano Plus fehér 25 kg","zsák","netto_ar",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[8] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[8])/25)*0.2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 25) * 0.2);
                }
                else {
                    netto = Math.ceil(((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 25) * 0.2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Rimano Plus (Q3)", "0.2", "kg", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        //FibaHáló
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[9] == null || (AblakAl.EBesz.isSelected() && HAdatok[9] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[9] == null)) {
                UjAblakFal(9,"Fibaháló (90 méter)","fm","netto_ar2",profil,szimpla,Gk);
            }
            else {
                if(HAdatok[9] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[9])*3.2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 3.2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 3.2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Fibaháló", "3.2", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        
        if(Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()) > 0) {
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[10] == null || (AblakAl.EBesz.isSelected() && HAdatok[10] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[10] == null)) {
                    UjAblakFal(10,AblakAl.SzigTipus.getSelectedItem().toString(),"m2","netto_ar2",profil,szimpla,Gk);
                }
                else {
                    if(HAdatok[10] != null) {
                        netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[10])/5)*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()));
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))/5)*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()));
                    }
                    else {
                        netto = Math.ceil(((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", "")))/5)*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()));
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok(AblakAl.SzigTipus.getSelectedItem().toString(), "1", "m2", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
        }
        
        ka_1 = new KulonbozoAdatok("", "", "", "", "");
        tabla_adatok.addElement(ka_1);
        ka_1 = new KulonbozoAdatok("Beszerzési ár", "", "", netto_ossz+" Ft", Math.ceil(netto_ossz*1.27)+" Ft");
        tabla_adatok.addElement(ka_1);
        double netto_veg = netto_ossz;
        if(AblakAl.hulladek.getSelectedIndex() > 0) {
            double nettoHul = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.hulladek.getSelectedItem().toString().replaceAll("%", ""))/100)));
            ka_1 = new KulonbozoAdatok("Hulladék", AblakAl.hulladek.getSelectedItem().toString(), "", nettoHul+" Ft", Math.ceil(nettoHul*1.27)+" Ft");
            netto_veg += nettoHul;
            tabla_adatok.addElement(ka_1);
        }
        if(Funkciok.SzovegSzamma(AblakAl.haszon.getText()) > 0) {
            double nettoHaszon = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.haszon.getText())/100)));
            ka_1 = new KulonbozoAdatok("Haszon", AblakAl.haszon.getText()+"%", "", nettoHaszon+" Ft", Math.ceil(nettoHaszon*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
            netto_veg += nettoHaszon;
        }
        ka_1 = new KulonbozoAdatok("Összesen", "", "", netto_veg+" Ft", Math.ceil(netto_veg*1.27)+" Ft");
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();
    }
    
    public void Mennyezet(String szerkezet, int szimplaSz, String fodem, int fuggesztes, int retegSz, String Gk) {
        int besz_id = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem()+"'"));
        double netto;
        double netto_ossz = 0.0;
        KulonbozoAdatok ka_1;
        logger.info("0 adat: '"+HAdatok[0]+"'");
        //Dupla, szimpla réteg vizsgálat
        if(retegSz == 1) {
            //Gipszkarton
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[0] == null || (AblakAl.EBesz.isSelected() && HAdatok[0] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[0] == null)) {
                UjAblakMennyezet(0,Gk,"m2","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                if(HAdatok[0] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[0])*1);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok(Gk, "1", "m2", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            //Csavar
            if(szerkezet.equals("Fém")) {
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[1] == null || (AblakAl.EBesz.isSelected() && HAdatok[1] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[1] == null)) {
                    UjAblakMennyezet(1,"Fémmenetes csavar 3,5 x 25 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[1] != null) {
                        netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[1])*20);
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    else {
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok("Fémmenetes csavar 3,5 x 25", "20", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
            }
            else {
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[2] == null || (AblakAl.EBesz.isSelected() && HAdatok[2] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[2] == null)) {
                    UjAblakMennyezet(2,"Famenetes csavar 3,5 x 35 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[2] != null) {
                        netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[2])*20);
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    else {
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok("Famenetes csavar 3,5 x 35", "20", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
            }
        }
        else {
            //Gipszkarton
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[0] == null || (AblakAl.EBesz.isSelected() && HAdatok[0] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[0] == null)) {
                UjAblakMennyezet(0,Gk,"m2","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                if(HAdatok[0] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[0])*2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+Gk+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok(Gk, "2", "m2", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(szerkezet.equals("Fém")) {
                //25-ös csavar
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[1] == null || (AblakAl.EBesz.isSelected() && HAdatok[1] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[1] == null)) {
                    UjAblakMennyezet(1,"Fémmenetes csavar 3,5 x 25 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[1] != null) {
                        netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[1])*9);
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 9);
                    }
                    else {
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 25 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 9);
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok("Fémmenetes csavar 3,5 x 25", "9", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }

                //35-ös csavar
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[3] == null || (AblakAl.EBesz.isSelected() && HAdatok[3] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[3] == null)) {
                    UjAblakMennyezet(3,"Fémmenetes csavar 3,5 x 35 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[3] != null) {
                        netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[3])*20);
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    else {
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fémmenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok("Fémmenetes csavar 3,5 x 35", "20", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
            }
            else {
                //35-ös csavar
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[2] == null || (AblakAl.EBesz.isSelected() && HAdatok[2] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[2] == null)) {
                    UjAblakMennyezet(2,"Famenetes csavar 3,5 x 35 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[2] != null) {
                        netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[2])*9);
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 9);
                    }
                    else {
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 9);
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok("Famenetes csavar 3,5 x 35", "9", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
                
                
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 45 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[4] == null || (AblakAl.EBesz.isSelected() && HAdatok[4] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 45 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[4] == null)) {
                    UjAblakMennyezet(4,"Famenetes csavar 3,5 x 45 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[4] != null) {
                        netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[4])*20);
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 45 (1000-es)' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 45 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    else {
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 45 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 20);
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok("Famenetes csavar 3,5 x 45", "20", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
            }
        }
        
        if(szerkezet.equals("Fém") && szimplaSz == 1) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[5] == null || (AblakAl.EBesz.isSelected() && HAdatok[5] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[5] == null)) {
                UjAblakMennyezet(5,"CD 60 x 400","fm","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
            //CD
                if(HAdatok[5] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[5])*2.5);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD 60 x 400' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2.5);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2.5);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("CD profil", "2.5", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[6] == null || (AblakAl.EBesz.isSelected() && HAdatok[6] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[6] == null)) {
                UjAblakMennyezet(6,"CD toldó (100-as)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //CD toldó
                if(HAdatok[6] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[6])*0.5);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD toldó (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.5);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.5);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("CD toldó", "0.5", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[7] == null || (AblakAl.EBesz.isSelected() && HAdatok[7] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[7] == null)) {
                UjAblakMennyezet(7,"Direktfüggesztö (60/125) (100-as)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Direktfügg.
                if(HAdatok[7] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[7])*2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Direktfüggesztő", "2", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        else if(szerkezet.equals("Fém") && szimplaSz == 2) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[5] == null || (AblakAl.EBesz.isSelected() && HAdatok[5] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[5] == null)) {
                UjAblakMennyezet(5,"CD 60 x 400","fm","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
            //CD
                if(HAdatok[5] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[5])*4);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD 60 x 400' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 4);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD 60 x 400' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 4);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("CD profil", "4", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[6] == null || (AblakAl.EBesz.isSelected() && HAdatok[6] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[6] == null)) {
                UjAblakMennyezet(6,"CD toldó (100-as)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //CD toldó
                if(HAdatok[6] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[6])*0.7);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD toldó (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.7);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='CD toldó (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.7);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("CD toldó", "0.7", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Keresztösszekötö (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[8] == null || (AblakAl.EBesz.isSelected() && HAdatok[8] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Keresztösszekötö (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[8] == null)) {
                UjAblakMennyezet(8,"Keresztösszekötö (100-as)","db","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Keresztösszekötö
                if(HAdatok[8] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[8])*3);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Keresztösszekötö (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Keresztösszekötö (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 3);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Keresztösszekötö (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 3);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Keresztösszekötő", "3", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Gyorsfüggesztö fémhez (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[9] == null || (AblakAl.EBesz.isSelected() && HAdatok[9] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Gyorsfüggesztö fémhez (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[9] == null)) {
                UjAblakMennyezet(9,"Gyorsfüggesztö fémhez (100-as)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Gyorsfügg.
                if(HAdatok[9] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[9])*1.6);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Gyorsfüggesztö fémhez (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Gyorsfüggesztö fémhez (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Gyorsfüggesztö fémhez (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Gyorsfüggesztő fémhez", "1.6", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            String Palca = "Pálca "+Palca(fuggesztes)+" mm";
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[10] == null || (AblakAl.EBesz.isSelected() && HAdatok[10] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[10] == null)) {
                UjAblakMennyezet(10,Palca,"darab","netto_ar",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Pálca.
                if(HAdatok[10] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[10])*1.6);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Palca+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok(Palca, "1.6", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        else if(szerkezet.equals("Léc") && szimplaSz == 1) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[11] == null || (AblakAl.EBesz.isSelected() && HAdatok[11] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[11] == null)) {
                UjAblakMennyezet(11,"Normál tetöléc (4 méteres)","fm","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
            //Léc
                if(HAdatok[11] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[11])*2.5);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2.5);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2.5);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Normál tetőléc", "2.5", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[12] == null || (AblakAl.EBesz.isSelected() && HAdatok[12] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[12] == null)) {
                UjAblakMennyezet(12,"Famenetes csavar 3,5 x 55 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Famenetes 55
                if(HAdatok[12] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[12])*1);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Famenetes csavar 3,5 x 55", "1", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[7] == null || (AblakAl.EBesz.isSelected() && HAdatok[7] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[7] == null)) {
                UjAblakMennyezet(7,"Direktfüggesztö (60/125) (100-as)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Direktfügg.
                if(HAdatok[7] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[7])*2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Direktfüggesztö (60/125) (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Direktfüggesztő", "2", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        else if(szerkezet.equals("Léc") && szimplaSz == 2) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[11] == null || (AblakAl.EBesz.isSelected() && HAdatok[11] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[11] == null)) {
                UjAblakMennyezet(11,"Normál tetöléc (4 méteres)","fm","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
            //Léc
                if(HAdatok[11] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[11])*4);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 4);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Normál tetöléc (4 méteres)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 4);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Normál tetőléc", "4", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[12] == null || (AblakAl.EBesz.isSelected() && HAdatok[12] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[12] == null)) {
                UjAblakMennyezet(12,"Famenetes csavar 3,5 x 55 (1000-es)","db","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Famenetes 55
                if(HAdatok[12] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[12])*1.4);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.4);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 55 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.4);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Famenetes csavar 3,5 x 55", "1.4", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Gyorsfüggesztö fához (100-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[13] == null || (AblakAl.EBesz.isSelected() && HAdatok[13] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Gyorsfüggesztö fához (100-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[13] == null)) {
                UjAblakMennyezet(13,"Gyorsfüggesztö fához (100-as)","db","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Gyorsfügg.
                if(HAdatok[13] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[13])*1.6);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Gyorsfüggesztö fához (100-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Gyorsfüggesztö fához (100-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Gyorsfüggesztö fához (100-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Gyorsfüggesztő fához", "1.6", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
            
            String Palca = "Pálca "+Palca(fuggesztes)+" mm";
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[10] == null || (AblakAl.EBesz.isSelected() && HAdatok[10] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[10] == null)) {
                UjAblakMennyezet(10,Palca,"db","netto_ar",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Pálca.
                if(HAdatok[10] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[10])*1.6);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Palca+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='"+Palca+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok(Palca, "1.6", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        
        if(fodem.equals("Beton")) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Acélbeütöék (200-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[14] == null || (AblakAl.EBesz.isSelected() && HAdatok[14] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Acélbeütöék (200-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[14] == null)) {
                UjAblakMennyezet(14,"Acélbeütöék (200-as)","db","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Acélbeütőék
                if(HAdatok[14] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[14])*2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Acélbeütöék (200-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Acélbeütöék (200-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Acélbeütöék (200-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Rögzitőelem (acélbeütőék)", "2", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        else {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[2] == null || (AblakAl.EBesz.isSelected() && HAdatok[2] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[2] == null)) {
                UjAblakMennyezet(2,"Famenetes csavar 3,5 x 35 (1000-es)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                //Famenetes 35
                if(HAdatok[2] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[2])*2);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Famenetes csavar 3,5 x 35 (1000-es)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 2);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Rögzitőelem (facsavar)", "2", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        
        if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='UD 30 x 300' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[15] == null || (AblakAl.EBesz.isSelected() && HAdatok[15] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='UD 30 x 300' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[15] == null)) {
            UjAblakMennyezet(15,"UD 30 x 300","fm","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
        }
        else {
            //UD
            if(HAdatok[15] != null) {
                netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[15])*0.9);
            }
            else if(AblakAl.ABesz.isSelected()) {
                String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='UD 30 x 300' AND besz_id='"+besz_id+"'");
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='UD 30 x 300' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.9);
            }
            else {
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='UD 30 x 300' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 0.9);
            }
            netto_ossz += netto;
            ka_1 = new KulonbozoAdatok("UD profil", "0.9", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
        }
        
        
        if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[16] == null  || (AblakAl.EBesz.isSelected() && HAdatok[16] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[16] == null)) {
            UjAblakMennyezet(16,"Beütö dübel 6/40 (200-as)","darab","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
        }
        else {
            //Műanyag 6/40-es dűbel
            if(HAdatok[16] != null) {
                netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[16])*1.8);
            }
            else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.8);
                }
            else {
                netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Beütö dübel 6/40 (200-as)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.8);
            }
            netto_ossz += netto;
            ka_1 = new KulonbozoAdatok("Műanyag beütődűbel", "1.8", "db", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
        }
        
        //Q1
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[17] == null || (AblakAl.EBesz.isSelected() && HAdatok[17] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[17] == null)) {
                UjAblakMennyezet(17,"Knauf Wandspachel (20kg)","zsák","netto_ar",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                if(HAdatok[17] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[17])/20)*0.3);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 20) * 0.3);
                }
                else {
                    netto = (Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Knauf Wandspachel (20kg)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 20) * 0.3);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Knauf Wandspachel (Q1)", "0.3", "kg", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        //Q2
        if(AblakAl.glettValt.getSelectedIndex() > 1) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[18] == null || (AblakAl.EBesz.isSelected() && HAdatok[18] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[18] == null)) {
                UjAblakMennyezet(18,"Rimano Plus fehér 25 kg","zsák","netto_ar",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                if(HAdatok[18] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[18])/25)*0.1);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 25) * 0.1);
                }
                else {
                    netto = Math.ceil(((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 25) * 0.1);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Rimano Plus (Q2)", "0.1", "kg", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        //Q3
        if(AblakAl.glettValt.getSelectedIndex() > 2) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[18] == null || (AblakAl.EBesz.isSelected() && HAdatok[18] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[18] == null)) {
                UjAblakMennyezet(18,"Rimano Plus fehér 25 kg","zsák","netto_ar",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                if(HAdatok[18] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[18])/25)*0.1);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", "")) / 25) * 0.1);
                }
                else {
                    netto = Math.ceil(((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar", "WHERE nev='Rimano Plus fehér 25 kg' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) / 25) * 0.1);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Rimano Plus (Q3)", "0.1", "kg", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        //FibaHáló
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[19] == null || (AblakAl.EBesz.isSelected() && HAdatok[19] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[19] == null)) {
                UjAblakMennyezet(19,"Fibaháló (90 méter)","fm","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
            }
            else {
                if(HAdatok[19] != null) {
                    netto = Math.ceil(Funkciok.SzovegDoublera(HAdatok[19])*1.6);
                }
                else if(AblakAl.ABesz.isSelected()) {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                else {
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='Fibaháló (90 méter)' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", ""))) * 1.6);
                }
                netto_ossz += netto;
                ka_1 = new KulonbozoAdatok("Fibaháló", "1.6", "fm", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                tabla_adatok.addElement(ka_1);
            }
        }
        
        if(Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()) > 0) {
                if(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[20] == null || (AblakAl.EBesz.isSelected() && HAdatok[20] == null) || (AblakAl.ABesz.isSelected() && Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[20] == null)) {
                    UjAblakMennyezet(20,AblakAl.SzigTipus.getSelectedItem().toString(),"m2","netto_ar2",szerkezet,szimplaSz,fodem,fuggesztes,retegSz,Gk);
                }
                else {
                    if(HAdatok[20] != null) {
                        netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[20])/5)*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()));
                    }
                    else if(AblakAl.ABesz.isSelected()) {
                        String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'");
                        netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))/5)*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()));
                    }
                    else {
                        netto = Math.ceil(((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", "netto_ar2", "WHERE nev='"+AblakAl.SzigTipus.getSelectedItem().toString()+"' AND besz_id='"+besz_id+"'").replaceAll("Ft", "").replaceAll(" ", "")))/5)*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()));
                    }
                    netto_ossz += netto;
                    ka_1 = new KulonbozoAdatok(AblakAl.SzigTipus.getSelectedItem().toString(), "1", "m2", netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                    tabla_adatok.addElement(ka_1);
                }
        }
        
        ka_1 = new KulonbozoAdatok("", "", "", "", "");
        tabla_adatok.addElement(ka_1);
        ka_1 = new KulonbozoAdatok("Beszerzési ár", "", "", netto_ossz+" Ft", Math.ceil(netto_ossz*1.27)+" Ft");
        tabla_adatok.addElement(ka_1);
        double netto_veg = netto_ossz;
        if(AblakAl.hulladek.getSelectedIndex() > 0) {
            double nettoHul = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.hulladek.getSelectedItem().toString().replaceAll("%", ""))/100)));
            ka_1 = new KulonbozoAdatok("Hulladék", AblakAl.hulladek.getSelectedItem().toString(), "", nettoHul+" Ft", Math.ceil(nettoHul*1.27)+" Ft");
            netto_veg += nettoHul;
            tabla_adatok.addElement(ka_1);
        }
        if(Funkciok.SzovegSzamma(AblakAl.haszon.getText()) > 0) {
            double nettoHaszon = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.haszon.getText())/100)));
            ka_1 = new KulonbozoAdatok("Haszon", AblakAl.haszon.getText()+"%", "", nettoHaszon+" Ft", Math.ceil(nettoHaszon*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
            netto_veg += nettoHaszon;
        }
        ka_1 = new KulonbozoAdatok("Összesen", "", "", netto_veg+" Ft", Math.ceil(netto_veg*1.27)+" Ft");
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();
    }
    
    public void SzimplaFalKieg() {
        
    }
    
    public int Palca(int fugg) {
        int adat = 0;
        if(fugg > 150) {
            adat = 2000;
        }
        else if(fugg > 100) {
            adat = 1500;
        }
        else if(fugg > 75) {
            adat = 1000;
        }
        else if(fugg > 50) {
            adat = 750;
        }
        else if(fugg > 38) {
            adat = 500;
        }
        else if(fugg > 25) {
            adat = 375;
        }
        else if(fugg > 10) {
            adat = 250;
        }
        return adat;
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