package RajzKezeles;

import FoSzal.KezeloFelulet;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class RajzElem {
    private static final Logger logger = Logger.getLogger(RajzElem.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


        public int EgyenesX1 = 0;
        public int EgyenesX2 = 0;
        public int EgyenesY1 = 0;
        public int EgyenesY2 = 0;
        public int Tipus = 0;
        public Color Szin = null;
        public String SzinN = "";
        public Boolean Megjelenit = true;
        public Double Belm = 0.0;
        /*public Double Mvalt = 0.0;
        public Double Cvalt = 0.0;*/
        public int sorszam = 0;
        public String nev;
        public String Tipus_nev = "Mappa";
        public int id = 0;
        public int mappa = 0;
        int Kivalasztott = 0;
        //int Megjelenit = 0;
        public TervRajz FoAblak;

        /** Ikon elemek kirajzolásának gyorsítótára (nem perzisztált). */
        transient BufferedImage ikonKirajzolasGyorsitotar;
        transient double ikonGyorsOszto = -1;
        transient int ikonGyorsW = -1;
        transient int ikonGyorsH = -1;
        transient int ikonGyorsSzinRgb = Integer.MIN_VALUE;
        transient String ikonGyorsTipusNev = null;

        public void ikonKirajzolasGyorsitotarTorol() {
            ikonKirajzolasGyorsitotar = null;
            ikonGyorsOszto = -1;
            ikonGyorsW = -1;
            ikonGyorsH = -1;
            ikonGyorsSzinRgb = Integer.MIN_VALUE;
            ikonGyorsTipusNev = null;
        }
        
        public RajzElem(int tipus, int x, int y, Color szin, TervRajz ablak, int Mappa) {
            Tipus = tipus;
            EgyenesX1 = x;
            EgyenesY1 = y;
            FoAblak = ablak;
            mappa = Mappa;
            Szin = szin;
            sorszam = FoAblak.Elemek.size();
            FoAblak.Elemek.add(this);
        }
        /*public RajzElem(int ID, String Nev) {
            id = ID;
            nev = Nev;
        }*/
        public RajzElem(int ID, String Nev, TervRajz ablak, int Mappa) {
            id = ID;
            nev = Nev;
            FoAblak = ablak;
            mappa = Mappa;
            sorszam = FoAblak.Elemek.size();
            FoAblak.Elemek.add(this);
        }

    //RajzElem(int ID, String Nev, int tipus, int x1, int x2, int y1, int y2, Color DolgozoSzin, String DolgozoSzinN, double Belmagassag, Double MErtek, Double CErtek, TervRajz ablak, int Mappa, String tipus_nev, Boolean lathato) {
    RajzElem(int ID, String Nev, int tipus, int x1, int x2, int y1, int y2, Color DolgozoSzin, String DolgozoSzinN, double Belmagassag, TervRajz ablak, int Mappa, String tipus_nev, Boolean lathato) {
        id = ID;
        nev = Nev;
        mappa = Mappa;
        Tipus_nev = tipus_nev;
        Tipus = tipus;
        Megjelenit = lathato;
            EgyenesX1 = x1;
            EgyenesX2 = x2;
            EgyenesY1 = y1;
            EgyenesY2 = y2;
            Szin = DolgozoSzin;
            SzinN = DolgozoSzinN;
            Belm = Belmagassag;
            /*Mvalt = MErtek;
            Cvalt = CErtek;*/
            FoAblak = ablak;
            sorszam = FoAblak.Elemek.size();
            FoAblak.Elemek.add(this);
    }
    
    public void Torles(TervRajz Ablak, int id, KezeloFelulet NagyAblak) {
        logger.info("Törlés " + FoAblak.Elemek.size() + "\r\n");
        Ablak.Elemek.remove(this);
        logger.info("Törlés " + Ablak.Elemek.size() + "\r\n");

        List<RajzElem> torlendoGyerekek = new ArrayList<>();
        for (RajzElem elem : new ArrayList<>(Ablak.Elemek)) {
            if (elem.mappa == id) {  // Ha az elem közvetlenül ebben a mappában van
                torlendoGyerekek.add(elem);
            }
        }
        for (RajzElem elem : torlendoGyerekek) {
            elem.Torles(Ablak, elem.getId(), NagyAblak); // Almappák rekurzív bejárása
        }
        Ablak.repaint();
    }
    
    public String toString() {
        return nev; // Ez jelenik meg a JTree-ben
    }
    
    public int getId() {
        return id;
    }

    public String getName() {
        return nev;
    }
}
