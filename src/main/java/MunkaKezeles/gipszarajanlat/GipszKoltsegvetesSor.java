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
}
