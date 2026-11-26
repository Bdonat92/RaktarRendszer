package MunkaKezeles.gipszarajanlat;

/**
 * Kapcsolat egy normaszerep és a termekek tábla között.
 * Az ár a termek_arak legutóbbi netto_ar mezője, nem a régi egysegar oszlop.
 */
public class GipszNormaAnyag {

    public int id;
    public int normaId;
    /** LAP, OSZLOP, VEZETO, GYAPOT, GLETT, ELVEDO, CSAVAR, KAZETTA, FOTARTO, KERESZTTARTO, PARAZARO, AKUSZTIKUS. */
    public String szerep = "";
    /** A párosított termék. Null, ha a törzsben nincs találat. */
    public Integer termekId;
    /** Null: a termék alap beszállítója, illetve a legutóbbi pozitív ár. */
    public Integer beszallitoId;
    public String nev = "";
    /** Futásidőben a termék neve. Üres párosításnál nem áforrás. */
    public String termekNev = "";
    public String beszallitoNev = "";
    public String egyseg = "";
    public double mennyisegPerEgyseg;
    /** 0 hulladék: a számítás a norma hulladékát használja. */
    public double hulladek;
    /** A feloldott nettó egységár. A tárolt régi egysegar nem számít. */
    public double egysegar;
}
