package MunkaKezeles.gipszarajanlat;

/** A Borota KFT adatai a vevői és a belső kimenet fejlécében. Egy helyen, hogy a PDF és az Excel ugyanazt írja. */
public final class GipszCegAdat {

    public static final String NEV = "Borota KFT";
    public static final String CIM = "9025 Győr, Bécsi út 14";
    public static final String ADOSZAM = "adószám: 25393837-2-08";
    public static final String EMAIL = "info@borotakft.hu";
    public static final String MOBIL = "mobil: 0630/974-72-02 + 0620/348-77-42";
    public static final String WEB = "www.borotakft.hu";
    /** Belső és anyaglap: egy sor, a teljes elérhetőség nélkül. */
    public static final String ROVID = NEV + ", " + CIM + ", " + ADOSZAM;

    private GipszCegAdat() {
    }
}
