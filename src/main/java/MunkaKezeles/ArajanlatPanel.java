package MunkaKezeles;

import FoSzal.Funkciok;
import FoSzal.KezeloFelulet;
import TermekKezeles.NincsTermek;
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
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;

public class ArajanlatPanel extends JPanel {
    private static final Logger logger = Logger.getLogger(ArajanlatPanel.class.getName());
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
    Vector columnNames = new Vector();
    JTable tabla;
    Vector tabla_adatok = new Vector();
    KezeloFelulet FoAblak;
    ArajanlatIras AblakAl;
    public String[] HAdatok;
    int AdatSzam = 0;
    
    public ArajanlatPanel(KezeloFelulet foAblak, final ArajanlatIras ListaAblak) {
        HAdatok = new String[15];
        FoAblak = foAblak;
        AblakAl = ListaAblak;
        
        columnNames.add("Megnevezés");
        columnNames.add("Mennyiség");
        columnNames.add("Egység");
        columnNames.add("Anyag ár");
        columnNames.add("Munkadíj");
        columnNames.add("T");
        MyTableModel mtm = new MyTableModel();
        
        tabla = new JTable(mtm);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setSize(750, 200);
        setLayout(new GridLayout(1, 1));
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setSize(750, 200);
        //add(scroll);
        cbLegordulo = new JComboBox(dcbmLegordulo);
        tabla.setRowHeight(70);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(550);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(50);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(50);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(50);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(50);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(1);
        
        ListSelectionModel listSelectionModel = tabla.getSelectionModel();
        tabla.setSelectionModel(listSelectionModel);
        
        tabla.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if(evt.getClickCount() == 2) {
                    if(tabla.getSelectedColumn() == 5) {
                        tabla_adatok.remove(tabla.getSelectedRow());
                        tabla.repaint();
                        tabla.revalidate();
                    }
                    
                    if(tabla.getSelectedColumn() == 0) {
                        logger.info("FUT ÉS A TARTALOM: " + tabla.getValueAt(tabla.getSelectedRow(),0).toString() + "\r\n");
                        //tabla_adatok.setElementAt(, tabla.getSelectedRow());
                        
                        tabla.setValueAt(tabla.getValueAt(tabla.getSelectedRow(),0).toString().replaceAll("<html>", "").replaceAll("</html>", "").replaceAll("<b>", "").replaceAll("</b>", "").replaceAll("<br>", ""), tabla.getSelectedRow(), 0);
                        tabla.repaint();
                        tabla.revalidate();
                    }
                };
            }
        });
        
    }
    
    public void Torol(int teljes) {
        tabla_adatok.remove(tabla_adatok.size()-1);
        tabla.repaint();
        tabla.revalidate();
        if(teljes == 1) {
            HAdatok = new String[AdatSzam];
        }
    }
    
    public void SorVastagon() {
        if(tabla.getSelectedRow() > -1) {
            if(tabla.getValueAt(tabla.getSelectedRow(),0).toString().indexOf("<b>") > -1) {
                tabla.setValueAt(tabla.getValueAt(tabla.getSelectedRow(),0).toString().replaceAll("<b>", "").replaceAll("</b>", ""), tabla.getSelectedRow(), 0);
            }
            else {
                tabla.setValueAt("<html><b>"+tabla.getValueAt(tabla.getSelectedRow(),0).toString().replaceAll("<html>", "").replaceAll("</html>", "")+"</b></html>", tabla.getSelectedRow(), 0);
            }
            tabla.repaint();
            tabla.revalidate();
        }
    }
    
    public void SorDolve() {
        if(tabla.getSelectedRow() > -1) {
            if(tabla.getValueAt(tabla.getSelectedRow(),0).toString().indexOf("<i>") > -1) {
                tabla.setValueAt(tabla.getValueAt(tabla.getSelectedRow(),0).toString().replaceAll("<i>", "").replaceAll("</i>", ""), tabla.getSelectedRow(), 0);
            }
            else {
                tabla.setValueAt("<html><i>"+tabla.getValueAt(tabla.getSelectedRow(),0).toString().replaceAll("<html>", "").replaceAll("</html>", "")+"</i></html>", tabla.getSelectedRow(), 0);
            }
            tabla.repaint();
            tabla.revalidate();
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
    
    
    
    public void UjAblakElotetFal(int szama, String nev, String egyseg, String arleker, int profil, int szimpla, String Gk)
    {
        logger.info("ÚjAblak");
        NincsTermek NincsTermek = new NincsTermek(FoAblak,szama,this);
        
        NincsTermek.termeknev.setText(nev);
        NincsTermek.egyseg.setText(egyseg);
        NincsTermek.ArLeker = arleker;
        NincsTermek.Beszallitok();
        NincsTermek.tipus = "Előtétfal";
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
        //int besz_id = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem()+"'"));
        double netto;
        double netto_ossz = 0.0;
        String ValtozoSzoveg1 = "";
        String ValtozoSzoveg2 = "";
        String ValtozoSzoveg3 = "";
        String ValtozoSzoveg4 = "";
        String ValtozoSzoveg5 = "";
        KulonbozoAdatok ka_1;
        ArrayList<String> Anyagok = new ArrayList<String>();
        ArrayList<String> nettoAr = new ArrayList<String>();
        ArrayList<String> Egyseg = new ArrayList<String>();
        ArrayList<String> AdatTomb = new ArrayList<String>();
        ArrayList<String> Szorzo = new ArrayList<String>();
        ArrayList<String> Oszto = new ArrayList<String>();
        //UW
        Anyagok.add("UW "+profil+" x 400");
        nettoAr.add("netto_ar2");
        Egyseg.add("fm");
        AdatTomb.add("0");
        Szorzo.add("0.8");
        Oszto.add("1");
        //CW
        Anyagok.add("CW "+profil+" x 300");
        ValtozoSzoveg1 = profil+"";
        nettoAr.add("netto_ar2");
        Egyseg.add("fm");
        AdatTomb.add("1");
        Szorzo.add("2");
        Oszto.add("1");
        int Munkadij = 1250;
        //PAE szalag
        int szalag = profil;
        if(profil == 75) {
            szalag = 70;
        }
        else if(profil == 100) {
            szalag = 95;
        }
        Anyagok.add("Szigetelö szivacs "+szalag+"mm (30méteres)");
        nettoAr.add("netto_ar");
        Egyseg.add("fm");
        AdatTomb.add("2");
        Szorzo.add("1.3");
        Oszto.add("30");
        //Műanyag 6/40-es dűbel
        Anyagok.add("Beütö dübel 6/40 (200-as)");
        nettoAr.add("netto_ar2");
        Egyseg.add("darab");
        AdatTomb.add("3");
        Szorzo.add("1.8");
        Oszto.add("1");
        
        //Dupla, szimpla réteg vizsgálat
        if(szimpla == 1) {
            //Gipszkarton
            ValtozoSzoveg2 = "2x1";
            Anyagok.add(Gk);
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("4");
            Szorzo.add("2");
            Oszto.add("1");
            //25-ös csavar
            Anyagok.add("Fémmenetes csavar 3,5 x 25 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("5");
            Szorzo.add("26");
            Oszto.add("1");
            Munkadij += 750;
        }
        else {
            //Gipszkarton
            Munkadij += 1400;
            ValtozoSzoveg2 = "2x2";
            Anyagok.add(Gk);
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("4");
            Szorzo.add("4");
            Oszto.add("1");
            //25-ös csavar
            Anyagok.add("Fémmenetes csavar 3,5 x 25 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("5");
            Szorzo.add("9");
            Oszto.add("1");
            //35-ös csavar
            Anyagok.add("Fémmenetes csavar 3,5 x 35 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("6");
            Szorzo.add("26");
            Oszto.add("1");
        }
        //Gipsz vizsgálat
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            //Q1
            Munkadij += 225;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q1),";
            Anyagok.add("Knauf Wandspachel (20kg)");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("7");
            Szorzo.add("0.6");
            Oszto.add("20");
            
            //Fibaháló
            Anyagok.add("Fibaháló (90 méter)");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("9");
            Szorzo.add("3.2");
            Oszto.add("1");
        }
        if(AblakAl.glettValt.getSelectedIndex() > 1) {
            //Q2
            Munkadij += 100;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q2),";
            Anyagok.add("Rimano Plus fehér 25 kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("8");
            Szorzo.add("0.2");
            Oszto.add("25");
        }
        if(AblakAl.glettValt.getSelectedIndex() > 2) {
            //Q3
            Munkadij += 400;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q3), csiszolással,";
            Anyagok.add("Rimano Plus fehér 25 kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("8");
            Szorzo.add("0.2");
            Oszto.add("25");
        }
        //Szigetelés vizsgálat
        if(Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()) > 0) {
            //Kiválasztott szigetelés
            ValtozoSzoveg4 = " hőszigeteléssel";
            ValtozoSzoveg5 = ",<br>"+AblakAl.szigVastag.getText()+" cm ásványi szálas hőszigeteléssel";
            Anyagok.add(AblakAl.SzigTipus.getSelectedItem().toString());
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("10");
            Szorzo.add(AblakAl.szigVastag.getText());
            Oszto.add("5");
            Munkadij += 30*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText());
        }
        String tetelNev = "<html>CW fém vázszerkezetre szerelt válaszfal"+ValtozoSzoveg4+","+ValtozoSzoveg3+""+ValtozoSzoveg2+" rtg. "+Gk+" borítással,<br>CW "+ValtozoSzoveg1+"-06 mm vtg. tartóvázzal RIGIPS "+Gk+" "+ValtozoSzoveg5+"</html>";
        for(int a = 0; a < Anyagok.size(); a++) {
            String besz_id = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"'");
            if(besz_id.equals("0")) {
                besz_id = "1";
            }
            /*logger.info("NULL? " + a + " - " + Anyagok.get(a) + " - " + besz_id + " - " + nettoAr.get(a) + " - " + HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] + "\r\n");
            logger.info(FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'").isEmpty() + "\r\n");
            logger.info(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null + "\r\n");
            logger.info((Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'")) == 0)+ "\r\n");
            logger.info(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null + "\r\n");*/
            if((FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null) || (Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null)) {
                UjAblakFal(Funkciok.SzovegSzamma(AdatTomb.get(a)),Anyagok.get(a),Egyseg.get(a),nettoAr.get(a),profil,szimpla,Gk);
            }
            else {
                if(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))])/Funkciok.SzovegDoublera(Oszto.get(a)))*Funkciok.SzovegDoublera(Szorzo.get(a)));
                }
                else {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))/Funkciok.SzovegDoublera(Oszto.get(a))) * Funkciok.SzovegDoublera(Szorzo.get(a)));
                }
                netto_ossz += netto;
                //ka_1 = new KulonbozoAdatok(Anyagok.get(a), Szorzo.get(a), Egyseg.get(a), netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                //tabla_adatok.addElement(ka_1);
            }
        }
        
        double netto_veg = netto_ossz;
        if(AblakAl.hulladek.getSelectedIndex() > 0) {
            double nettoHul = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.hulladek.getSelectedItem().toString().replaceAll("%", ""))/100)));
            netto_veg += nettoHul;
        }
        /*if(Funkciok.SzovegSzamma(AblakAl.haszon.getText()) > 0) {
            double nettoHaszon = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.haszon.getText())/100)));
            netto_veg += nettoHaszon;
        }*/
        netto_veg += Funkciok.SzovegDoublera(AblakAl.haszon.getText());
        ka_1 = new KulonbozoAdatok(tetelNev, "1", "m2", netto_veg+" Ft", Munkadij + " Ft");
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();
    }
    
    public void ElotetFal(int profil, int szimpla, String Gk) {
        //int besz_id = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem()+"'"));
        double netto;
        double netto_ossz = 0.0;
        String ValtozoSzoveg1 = "";
        String ValtozoSzoveg2 = "";
        String ValtozoSzoveg3 = "";
        String ValtozoSzoveg4 = "";
        String ValtozoSzoveg5 = "";
        String ValtozoSzoveg6 = "";
        KulonbozoAdatok ka_1;
        ArrayList<String> Anyagok = new ArrayList<String>();
        ArrayList<String> nettoAr = new ArrayList<String>();
        ArrayList<String> Egyseg = new ArrayList<String>();
        ArrayList<String> AdatTomb = new ArrayList<String>();
        ArrayList<String> Szorzo = new ArrayList<String>();
        ArrayList<String> Oszto = new ArrayList<String>();
        int Munkadij = 1400;
        if(profil != 2) {
            //6/40-es dűbel
            Anyagok.add("Beütö dübel 6/40 (200-as)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("8");
            Szorzo.add("3");
            Oszto.add("1");
        }
        
        if(szimpla == 1) {
            //Gipszkarton 1 rtg.
            ValtozoSzoveg2 = "1";
            Anyagok.add(Gk);
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("3");
            Szorzo.add("1");
            Oszto.add("1");
            if(profil != 2) {
                if(profil != 0) {
                    //25-ös csavar
                    Anyagok.add("Fémmenetes csavar 3,5 x 25 (1000-es)");
                    nettoAr.add("netto_ar2");
                    Egyseg.add("darab");
                    AdatTomb.add("5");
                    Szorzo.add("13");
                    Oszto.add("1");
                }
                else {
                    //35-ös facsavar, léc esetén
                    Anyagok.add("Famenetes csavar 3,5 x 35 (1000-es)");
                    nettoAr.add("netto_ar2");
                    Egyseg.add("darab");
                    AdatTomb.add("4");
                    Szorzo.add("13");
                    Oszto.add("1");
                }
            }
            Munkadij += 450;
        }
        else if(profil != 2) {
            //Gipszkarton 2rtg.
            Munkadij += 800;
            ValtozoSzoveg2 = "2";
            Anyagok.add(Gk);
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("3");
            Szorzo.add("2");
            Oszto.add("1");
                if(profil != 0) {
                    //25-ös csavar
                    Anyagok.add("Fémmenetes csavar 3,5 x 25 (1000-es)");
                    nettoAr.add("netto_ar2");
                    Egyseg.add("darab");
                    AdatTomb.add("5");
                    Szorzo.add("6");
                    Oszto.add("1");
                    //35-ös csavar
                    Anyagok.add("Fémmenetes csavar 3,5 x 35 (1000-es)");
                    nettoAr.add("netto_ar2");
                    Egyseg.add("darab");
                    AdatTomb.add("10");
                    Szorzo.add("13");
                    Oszto.add("1");
                }
                else {
                    //35-ös facsavar, léc esetén
                    Anyagok.add("Famenetes csavar 3,5 x 35 (1000-es)");
                    nettoAr.add("netto_ar2");
                    Egyseg.add("darab");
                    AdatTomb.add("4");
                    Szorzo.add("6");
                    Oszto.add("1");
                    //45-ös facsavar, léc esetén
                    Anyagok.add("Famenetes csavar 3,5 x 45 (500-as)");
                    nettoAr.add("netto_ar2");
                    Egyseg.add("darab");
                    AdatTomb.add("11");
                    Szorzo.add("13");
                    Oszto.add("1");
                }
        }
        
        //Léc és CD váz esetén megegyező anyagok listája
        if(profil == 0 || profil == 1) {
            Munkadij += 75;
            //UD
            Anyagok.add("UD 30 x 300");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("0");
            Szorzo.add("1.3");
            Oszto.add("1");
            //Állítható kengyel - hosszú
            Anyagok.add("Állítható kengyel 9-12 (100-as)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("1");
            Szorzo.add("2.4");
            Oszto.add("1");
        }
        //Léc vázra előtétfal
        if(profil == 0) {
            //Tetőléc
            ValtozoSzoveg1 = "50/30 normál típusú tetőléccel";
            Anyagok.add("Normál tetöléc (4 méteres)");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("6");
            Szorzo.add("2.0");
            Oszto.add("1");
            //35 fa csavar, kengyelt megcsavarozni
            Anyagok.add("Famenetes csavar 3,5 x 35 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("4");
            Szorzo.add("5.0");
            Oszto.add("1");
        }
        //CD vázra előtétfal
        else if(profil == 1) {
            ValtozoSzoveg1 = "CD 60/27 profillal";
            //CD
            Anyagok.add("CD 60 x 400");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("6");
            Szorzo.add("2.0");
            Oszto.add("1");
            //opel csavar, kengyelt megcsavarozni
            Anyagok.add("Opel csavar 4,2 x 13 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("7");
            Szorzo.add("5.0");
            Oszto.add("1");
        }
        //Ragasztás
        else if(profil == 2) {
            Munkadij = 1250;
            //Ragasztó gipsz
            Anyagok.add("Ragasztógipsz Rifix 40kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("17");
            Szorzo.add("4.0");
            Oszto.add("40");
        }
        //Falprofilra előtétfal
        else {
            if(szimpla == 1) {
                Munkadij += 75;
            }
            else
            {
                Munkadij += 50;
            }
            //UW
            Anyagok.add("UW "+profil+" x 400");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("15");
            Szorzo.add("0.8");
            Oszto.add("1");
            //CW
            Anyagok.add("CW "+profil+" x 300");
            ValtozoSzoveg1 = profil+"";
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("16");
            Szorzo.add("2");
            Oszto.add("1");
        }
        
        //PAE szalag
        if(profil != 2) {
            int szalag = profil;
            if(profil == 1 || profil == 0) {
                szalag = 30;
            }
            if(profil == 75) {
                szalag = 70;
            }
            else if(profil == 100) {
                szalag = 95;
            }
            Anyagok.add("Szigetelö szivacs "+szalag+"mm (30méteres)");
            nettoAr.add("netto_ar");
            Egyseg.add("fm");
            AdatTomb.add("2");
            Szorzo.add("1.3");
            Oszto.add("30");
        }
        //Gipsz vizsgálat
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            //Q1
            //Munkadij += 150;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q1),<br>";
            Anyagok.add("Knauf Wandspachel (20kg)");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("9");
            Szorzo.add("0.3");
            Oszto.add("20");
            
            //Fibaháló
            Anyagok.add("Fibaháló (90 méter)");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("12");
            Szorzo.add("1.6");
            Oszto.add("1");
            Munkadij += 150;
        }
        if(AblakAl.glettValt.getSelectedIndex() > 1) {
            //Q2
            Munkadij += 50;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q2),<br>";
            Anyagok.add("Rimano Plus fehér 25 kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("13");
            Szorzo.add("0.1");
            Oszto.add("25");
        }
        if(AblakAl.glettValt.getSelectedIndex() > 2) {
            //Q3
            Munkadij += 250;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q3), csiszolással,<br>";
            Anyagok.add("Rimano Plus fehér 25 kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("13");
            Szorzo.add("0.1");
            Oszto.add("25");
        }
        //Szigetelés vizsgálat
        if(Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()) > 0 && profil != 2) {
            //Kiválasztott szigetelés
            ValtozoSzoveg4 = "<br>bordák között "+AblakAl.szigVastag.getText()+" cm ásványi szálas hőszigeteléssel, ";
            if(profil > 3) {
                ValtozoSzoveg4 = AblakAl.szigVastag.getText()+" cm ásványi szálas hőszigeteléssel, ";
            }
            ValtozoSzoveg5 = "+ "+AblakAl.szigVastag.getText()+" cm szigetelőanyag";
            Anyagok.add(AblakAl.SzigTipus.getSelectedItem().toString());
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("14");
            Szorzo.add(AblakAl.szigVastag.getText());
            Oszto.add("5");
            Munkadij += 30*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText());
        }
        String tetelNev = "";
        //Kengyelre, léc vagy CD vázra
        if(profil == 0 || profil == 1) {
            tetelNev = "<html>Falburkolat készítése állítható kengyellel "+ValtozoSzoveg1+",60 cm-es bordatávolsággal,"+ValtozoSzoveg4+"<br>"+ValtozoSzoveg3+" "+ValtozoSzoveg2+" rétegű gipszkarton borítással, kengyel távolság 3-12 cm között, <br>RIGIPS "+ValtozoSzoveg2+" rtg. "+Gk+" borítással</html>";
        }
        //Szárazvakolat
        else if(profil == 2)
        {
            tetelNev = "<html>Szárazvakolat készítése, gipszkartonlapból, maximális magasság 3,0 m (lapok toldása nem javasolt) <br>"+ValtozoSzoveg3+"RIGIPS "+Gk+" borítással, Rifix ragasztóval</html>";
        }
        //Szabadon álló előtétfal
        else
        {
            tetelNev = "<html>Szabadon álló előtétfal készítése,"+ValtozoSzoveg4+"<br>"+ValtozoSzoveg3+ValtozoSzoveg2+" rtg. gipszkarton borítással,<br>"+profil+" mm széles profilvázra szerelve<br>RIGIPS "+ValtozoSzoveg2+" rtg. "+Gk+" "+ValtozoSzoveg5+"</html>";
            
        }
        for(int a = 0; a < Anyagok.size(); a++) {
            String besz_id = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"'");
            if(besz_id.equals("0")) {
                besz_id = "1";
            }
            //logger.info("NULL? " + a + " - " + Anyagok.get(a) + " - " + besz_id + " - " + nettoAr.get(a) + " - " + HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] + "\r\n");
            //logger.info(FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'").isEmpty() + "\r\n");
            //logger.info(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null + "\r\n");
            //logger.info((Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'")) == 0)+ "\r\n");
            //logger.info(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null + "\r\n");
            if((FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null) || (Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null)) {
                UjAblakElotetFal(Funkciok.SzovegSzamma(AdatTomb.get(a)),Anyagok.get(a),Egyseg.get(a),nettoAr.get(a),profil,szimpla,Gk);
            }
            else {
                if(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))])/Funkciok.SzovegDoublera(Oszto.get(a)))*Funkciok.SzovegDoublera(Szorzo.get(a)));
                }
                else {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))/Funkciok.SzovegDoublera(Oszto.get(a))) * Funkciok.SzovegDoublera(Szorzo.get(a)));
                }
                logger.info(Anyagok.get(a) + " - " + netto +"\r\n");
                netto_ossz += netto;
                //ka_1 = new KulonbozoAdatok(Anyagok.get(a), Szorzo.get(a), Egyseg.get(a), netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                //tabla_adatok.addElement(ka_1);
            }
        }
        
        /*ka_1 = new KulonbozoAdatok("", "", "", "", "");
        tabla_adatok.addElement(ka_1);
        ka_1 = new KulonbozoAdatok("Beszerzési ár", "", "", netto_ossz+" Ft", Math.ceil(netto_ossz*1.27)+" Ft");
        tabla_adatok.addElement(ka_1);*/
        
        
        
        double netto_veg = netto_ossz;
        if(AblakAl.hulladek.getSelectedIndex() > 0) {
            double nettoHul = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.hulladek.getSelectedItem().toString().replaceAll("%", ""))/100)));
            //ka_1 = new KulonbozoAdatok("Hulladék", AblakAl.hulladek.getSelectedItem().toString(), "", nettoHul+" Ft", Math.ceil(nettoHul*1.27)+" Ft");
            netto_veg += nettoHul;
            //tabla_adatok.addElement(ka_1);
        }
        
        /*
         * HASZONKULCS, SZORZÁS
         * if(Funkciok.SzovegSzamma(AblakAl.haszon.getText()) > 0) {
            double nettoHaszon = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.haszon.getText())/100)));
            /*ka_1 = new KulonbozoAdatok("Haszon", AblakAl.haszon.getText()+"%", "", nettoHaszon+" Ft", Math.ceil(nettoHaszon*1.27)+" Ft");
            tabla_adatok.addElement(ka_1);
            netto_veg += nettoHaszon;
        }*/
        netto_veg += Funkciok.SzovegDoublera(AblakAl.haszon.getText());
        ka_1 = new KulonbozoAdatok(tetelNev, "1", "m2", netto_veg+" Ft", Munkadij + " Ft");
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();
    }
    
    public void UresSor() {
        KulonbozoAdatok ka_1;
        ka_1 = new KulonbozoAdatok("", "", "", "", "");
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();
    }
    
    
    public void Kazettas() {
        //int besz_id = Funkciok.SzovegSzamma(FoAblak.mysql.Leker("beszallitok", "id", "WHERE Nev='"+AblakAl.beszalitto.getSelectedItem()+"'"));
        double netto;
        double netto_ossz = 0.0;
        String ValtozoSzoveg1 = "";
        String ValtozoSzoveg2 = "";
        String ValtozoSzoveg3 = "";
        String ValtozoSzoveg4 = "";
        String ValtozoSzoveg5 = "";
        KulonbozoAdatok ka_1;
        ArrayList<String> Anyagok = new ArrayList<String>();
        ArrayList<String> nettoAr = new ArrayList<String>();
        ArrayList<String> Egyseg = new ArrayList<String>();
        ArrayList<String> AdatTomb = new ArrayList<String>();
        ArrayList<String> Szorzo = new ArrayList<String>();
        ArrayList<String> Oszto = new ArrayList<String>();
        /*//UW
        Anyagok.add("UW "+profil+" x 400");
        nettoAr.add("netto_ar2");
        Egyseg.add("fm");
        AdatTomb.add("0");
        Szorzo.add("0.8");
        Oszto.add("1");
        //CW
        Anyagok.add("CW "+profil+" x 300");
        ValtozoSzoveg1 = profil+"";
        nettoAr.add("netto_ar2");
        Egyseg.add("fm");
        AdatTomb.add("1");
        Szorzo.add("2");
        Oszto.add("1");
        int Munkadij = 1050;
        //PAE szalag
        int szalag = profil;
        if(profil == 75) {
            szalag = 70;
        }
        else if(profil == 100) {
            szalag = 95;
        }
        Anyagok.add("Szigetelö szivacs "+szalag+"mm (30méteres)");
        nettoAr.add("netto_ar");
        Egyseg.add("fm");
        AdatTomb.add("2");
        Szorzo.add("1.3");
        Oszto.add("30");
        //Műanyag 6/40-es dűbel
        Anyagok.add("Beütö dübel 6/40 (200-as)");
        nettoAr.add("netto_ar2");
        Egyseg.add("darab");
        AdatTomb.add("3");
        Szorzo.add("1.8");
        Oszto.add("1");
        
        //Dupla, szimpla réteg vizsgálat
        if(szimpla == 1) {
            //Gipszkarton
            ValtozoSzoveg2 = "2x1";
            Anyagok.add(Gk);
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("4");
            Szorzo.add("2");
            Oszto.add("1");
            //25-ös csavar
            Anyagok.add("Fémmenetes csavar 3,5 x 25 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("5");
            Szorzo.add("26");
            Oszto.add("1");
            Munkadij += 475;
        }
        else {
            //Gipszkarton
            Munkadij += 675;
            ValtozoSzoveg2 = "2x2";
            Anyagok.add(Gk);
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("4");
            Szorzo.add("4");
            Oszto.add("1");
            //25-ös csavar
            Anyagok.add("Fémmenetes csavar 3,5 x 25 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("5");
            Szorzo.add("9");
            Oszto.add("1");
            //35-ös csavar
            Anyagok.add("Fémmenetes csavar 3,5 x 35 (1000-es)");
            nettoAr.add("netto_ar2");
            Egyseg.add("darab");
            AdatTomb.add("6");
            Szorzo.add("26");
            Oszto.add("1");
        }
        //Gipsz vizsgálat
        if(AblakAl.glettValt.getSelectedIndex() > 0) {
            //Q1
            Munkadij += 225;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q1),";
            Anyagok.add("Knauf Wandspachel (20kg)");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("7");
            Szorzo.add("0.6");
            Oszto.add("20");
            
            //Fibaháló
            Anyagok.add("Fibaháló (90 méter)");
            nettoAr.add("netto_ar2");
            Egyseg.add("fm");
            AdatTomb.add("9");
            Szorzo.add("3.2");
            Oszto.add("1");
        }
        if(AblakAl.glettValt.getSelectedIndex() > 1) {
            //Q2
            Munkadij += 100;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q2),";
            Anyagok.add("Rimano Plus fehér 25 kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("8");
            Szorzo.add("0.2");
            Oszto.add("25");
        }
        if(AblakAl.glettValt.getSelectedIndex() > 2) {
            //Q3
            Munkadij += 400;
            ValtozoSzoveg3 = "csavarfejek és illesztések glettelve (Q3), csiszolással,";
            Anyagok.add("Rimano Plus fehér 25 kg");
            nettoAr.add("netto_ar");
            Egyseg.add("zsák");
            AdatTomb.add("8");
            Szorzo.add("0.2");
            Oszto.add("25");
        }
        //Szigetelés vizsgálat
        if(Funkciok.SzovegSzamma(AblakAl.szigVastag.getText()) > 0) {
            //Kiválasztott szigetelés
            ValtozoSzoveg4 = " hőszigeteléssel";
            ValtozoSzoveg5 = ",<br>"+AblakAl.szigVastag.getText()+" cm ásványi szálas hőszigeteléssel";
            Anyagok.add(AblakAl.SzigTipus.getSelectedItem().toString());
            nettoAr.add("netto_ar2");
            Egyseg.add("m2");
            AdatTomb.add("10");
            Szorzo.add(AblakAl.szigVastag.getText());
            Oszto.add("5");
            Munkadij += 20*Funkciok.SzovegSzamma(AblakAl.szigVastag.getText());
        }*/
        /*
        String tetelNev = "<html>CW fém vázszerkezetre szerelt válaszfal"+ValtozoSzoveg4+","+ValtozoSzoveg3+""+ValtozoSzoveg2+" rtg. "+Gk+" borítással,<br>CW "+ValtozoSzoveg1+"-06 mm vtg. tartóvázzal RIGIPS "+Gk+" "+ValtozoSzoveg5+"</html>";
        for(int a = 0; a < Anyagok.size(); a++) {
            String besz_id = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"'");
            if(besz_id.equals("0")) {
                besz_id = "1";
            }
            /*logger.info("NULL? " + a + " - " + Anyagok.get(a) + " - " + besz_id + " - " + nettoAr.get(a) + " - " + HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] + "\r\n");
            logger.info(FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'").isEmpty() + "\r\n");
            logger.info(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null + "\r\n");
            logger.info((Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'")) == 0)+ "\r\n");
            logger.info(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null + "\r\n");*/
            /*if((FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'").isEmpty() && HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null) || (Funkciok.SzovegSzamma(FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'")) == 0 && HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] == null)) {
                UjAblakFal(Funkciok.SzovegSzamma(AdatTomb.get(a)),Anyagok.get(a),Egyseg.get(a),nettoAr.get(a),profil,szimpla,Gk);
            }
            else {
                if(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))] != null) {
                    netto = Math.ceil((Funkciok.SzovegDoublera(HAdatok[Funkciok.SzovegSzamma(AdatTomb.get(a))])/Funkciok.SzovegDoublera(Oszto.get(a)))*Funkciok.SzovegDoublera(Szorzo.get(a)));
                }
                else {
                    String alap_besz = FoAblak.mysql.Leker("termekek", "alap_besz", "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+besz_id+"'");
                    netto = Math.ceil((Funkciok.SzovegDoublera(FoAblak.mysql.Leker("termekek", nettoAr.get(a), "WHERE nev='"+Anyagok.get(a)+"' AND besz_id='"+alap_besz+"'").replaceAll("Ft", "").replaceAll(" ", ""))/Funkciok.SzovegDoublera(Oszto.get(a))) * Funkciok.SzovegDoublera(Szorzo.get(a)));
                }
                netto_ossz += netto;
                //ka_1 = new KulonbozoAdatok(Anyagok.get(a), Szorzo.get(a), Egyseg.get(a), netto+" Ft", Math.ceil(netto*1.27)+" Ft");
                //tabla_adatok.addElement(ka_1);
            }
        }
        
        double netto_veg = netto_ossz;
        if(AblakAl.hulladek.getSelectedIndex() > 0) {
            double nettoHul = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.hulladek.getSelectedItem().toString().replaceAll("%", ""))/100)));
            netto_veg += nettoHul;
        }
        /*if(Funkciok.SzovegSzamma(AblakAl.haszon.getText()) > 0) {
            double nettoHaszon = Math.ceil(netto_ossz*((Funkciok.SzovegDoublera(AblakAl.haszon.getText())/100)));
            netto_veg += nettoHaszon;
        }*//*
        netto_veg += Funkciok.SzovegDoublera(AblakAl.haszon.getText());
        ka_1 = new KulonbozoAdatok(tetelNev, "1", "m2", netto_veg+" Ft", Munkadij + " Ft");
        tabla_adatok.addElement(ka_1);
        tabla.repaint();
        tabla.revalidate();*/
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
            if (col == 5) {
                return new javax.swing.ImageIcon(getClass().getResource("/Kepek/torol.png"));
            }
            return null;
        }
        
        public void setValueAt(Object obj, int row, int col) {
            
            KulonbozoAdatok ka = (KulonbozoAdatok) tabla_adatok.get(row);
            
            if (col == 0) {
                ka.elso_oszlop = obj.toString();
            }
            if (col == 1) {
                ka.masodik_oszlop = obj.toString();
            }
            if (col == 2) {
                ka.harmadik_oszlop = obj.toString();
            }
            if (col == 3) {
                ka.negyedik_oszlop = obj.toString();
            }
            if (col == 4) {
                ka.otodik_oszlop = obj.toString();
            }
        }
        
        public Class getColumnClass(int col) {
            if (col == 0) {
                return "".getClass();
            }
            if (col == 1) {
                return "".getClass();
            }
            if (col == 5) {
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
        
        
        public boolean isCellEditable(int arg0, int arg1) {
            boolean visszater = true;
            if(arg1 == 5) {
                visszater = false;
            }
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