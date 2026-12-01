package MunkaKezeles.gipszarajanlat;

/**
 * Falnyílás. A területe levonandó a m2 mennyiségből, ha nincs kézi mennyiség.
 * A belső kalkuláció emellett saját sorként is számolja (káva / nyílásnorma).
 */
public class GipszNyilas {

    public int id;
    public String nev = "";
    public double szelessegM;
    public double magassagM;

    public double terulet() {
        return szelessegM * magassagM;
    }
}
