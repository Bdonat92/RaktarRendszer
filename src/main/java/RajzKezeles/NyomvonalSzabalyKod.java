package RajzKezeles;

/** Katalógus: új szabály = új kód, a motor a súlyt olvassa. */
public enum NyomvonalSzabalyKod {
    HOSSZ("Vezetékhossz", NyomvonalSzabalyTipus.SOFT, 1,
            "Minél nagyobb a szám, annál inkább a rövidebb kábelt választja. "
                    + "1 = a méter számít, 0 = a hossz szinte mindegy."),
    FAL_ATTORES("Faláttörés kerülése", NyomvonalSzabalyTipus.SOFT, 800,
            "Tömör falon áthaladni drága. Magas érték: inkább kerülő a folyosón/ajtón, "
                    + "mint átfúrni a szobák közti falat."),
    MAX_ATTORES("Max. faláttörés (darab)", NyomvonalSzabalyTipus.HARD, 0,
            "Ennél több tömör faláttörést a program nem tervez. 0 = tilos átmenni a falon; "
                    + "csak ajtó / folyosó. 1 = maximum egy áttörés."),
    AJTO("Ajtó / nyílás előny", NyomvonalSzabalyTipus.PREFERENCE, 50,
            "Az ajtón vagy falnyíláson átmenő út előnyt kap. Magasabb = inkább az ajtót használja, "
                    + "ne a vak fal közepét."),
    FOLYOSO("Folyosó / közlekedő előny", NyomvonalSzabalyTipus.PREFERENCE, 70,
            "A keskeny/hosszú helyiséget és a „folyosó/közlekedő” nevű szobát előnyben részesíti. "
                    + "A tápnak tipikusan itt kellene futnia, nem a hálószobákon át."),
    HELYISEG_VALTAS("Helyiségváltás", NyomvonalSzabalyTipus.SOFT, 12,
            "Minden szobaváltás (ajtóval is) ennyi plusz költség. Magasabb = kevesebb szobán menjen át."),
    TORES("Derékszögű törés", NyomvonalSzabalyTipus.SOFT, 2,
            "Minden 90°-os kanyar ennyi plusz. Magasabb = kevesebb törés, egyenesebb vezetés."),
    FALON_VEZETES("Falra fordulás, fal menti vezetés", NyomvonalSzabalyTipus.HARD, 1,
            "A szerelvény a falon van: a kábel ott fordul le a falra, és a fal mentén megy, "
                    + "nem a szoba közepén átlósan. 0 = ez a viselkedés kikapcsolható.");

    public final String cimke;
    public final NyomvonalSzabalyTipus alapTipus;
    public final double alapSuly;
    public final String magyarazat;

    NyomvonalSzabalyKod(String cimke, NyomvonalSzabalyTipus alapTipus, double alapSuly, String magyarazat) {
        this.cimke = cimke;
        this.alapTipus = alapTipus;
        this.alapSuly = alapSuly;
        this.magyarazat = magyarazat;
    }

    @Override
    public String toString() {
        return cimke;
    }
}
