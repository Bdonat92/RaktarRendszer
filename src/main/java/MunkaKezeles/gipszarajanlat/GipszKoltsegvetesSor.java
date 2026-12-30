package MunkaKezeles.gipszarajanlat;

/** Egy beolvasott árazatlan költségvetési sor, illesztés és felülvizsgálat után. */
public class GipszKoltsegvetesSor {

    /** A megnevezés oszlop szövege, ahogy a fájlban áll. */
    public String eredeti = "";
    public String tetelszam = "";
    /** Üres, ha a fájlban nincs fejezet / munkanem oszlop. */
    public String fejezet = "";
    public double mennyiseg;
    /** A fájl nyers egysége. */
    public String fajlEgyseg = "";
    /** Megjelenő egység a felülvizsgálóban. */
    public String egyseg = "";
    public int javasoltNormaId;
    /** Az automatikus illesztés javaslata. Ehhez képest számít a szótárba írás. */
    public int eredetiJavaslatId;
    /** biztos, kozepes, gyenge vagy nincs. */
    public String bizonyossag = "nincs";
    /** Magas bizonyosság az aktuális választásra. */
    public boolean biztos;
    /** Az automatikus illesztés magas bizonyosságú volt. */
    public boolean eredetilegBiztos;
    public boolean elfogadva;
    /** Üres, ha a fájl egysége és a norma egysége összeillik. */
    public String figyelmeztetes = "";
    /** szotar, szabaly, gemini vagy üres. */
    public String forras = "";
    public int szabalyPont;
    public int szabalyNormaId;
    /** A forrásmunkalap neve. Üres, ha a hívó nem töltötte. */
    public String lapNev = "";
    /** A forrásmunkalap 0-alapú indexe. CSV-nél 0. */
    public int lapIndex = -1;
    /** A forrás 0-alapú sora a munkalapon vagy a CSV táblában. */
    public int forrasSor = -1;
    /** Igaz, ha a sor fejezet- vagy címsor, nem árazandó tétel. */
    public boolean szakasz;
    /** Igaz, ha összesítő, áthozat vagy áfa sor. Látszik, de nem jelölhető. */
    public boolean osszesito;
    /** Igaz, ha a sor üres. Látszik, de nem jelölhető. */
    public boolean ures;
    /**
     * Munkakör-kijelölés. A felülvizsgáló {@link #elfogadva} jelölőjétől független.
     * Összesítő, üres és címsor soha nem kerül a kalkulációba.
     */
    public boolean kivalasztva;
    /** A fájlban már szereplő egységár, ha az oszlopazonosítás talált ilyet. */
    public Double meglevoEgysegar;
    public Double meglevoAnyagEgysegar;
    public Double meglevoDijEgysegar;

    /** Árazható tétel: van mennyiség (a 0 is), nem címsor, nem összesítő, nem üres. */
    public boolean tetel() {
        return !szakasz && !osszesito && !ures;
    }

    public boolean valaszthato() {
        return tetel();
    }

    /** Stabil azonosító: munkalap indexe és a 0-alapú forrássor. */
    public String sorAzonosito() {
        return lapIndex + ":" + forrasSor;
    }
}
