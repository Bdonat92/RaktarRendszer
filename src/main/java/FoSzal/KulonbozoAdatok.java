package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;


import java.util.Vector;

public class KulonbozoAdatok {
    private static final Logger logger = Logger.getLogger(KulonbozoAdatok.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }


        
        public String elso_oszlop = "";
        public String masodik_oszlop = "";
        public Vector harmadik_oszlop = new Vector();
        public String kivalHarmadik = "";
        public String negyedik_oszlop = "";
        public String otodik_oszlop = "";
        public String hatodik_oszlop = "";
        
        public KulonbozoAdatok(String nev, String beszallito, Vector lista, String netto_ar, String brutto_ar, String alap_besz) {
            this.elso_oszlop = nev;
            this.masodik_oszlop = beszallito;
            this.harmadik_oszlop = lista;
            this.negyedik_oszlop = netto_ar;
            this.otodik_oszlop = brutto_ar;
            this.hatodik_oszlop = alap_besz;
        }
        
        public String getElso_oszlop() {
            return elso_oszlop;
        }
        
        public void setElso_oszlop(String elso_oszlop) {
            this.elso_oszlop = elso_oszlop;
        }
        
        public Vector getMasodik_oszlop() {
            return harmadik_oszlop;
        }
        
        public void setMasodik_oszlop(Vector harmadik_oszlop) {
            this.harmadik_oszlop = harmadik_oszlop;
        }
    }