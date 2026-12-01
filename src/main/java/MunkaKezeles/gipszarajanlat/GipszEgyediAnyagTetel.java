package MunkaKezeles.gipszarajanlat;

/**
 * Egyedi tétel egyszeri anyagkalkulációjának egy sora (csak az ajánlaton tárolva).
 * Mennyiség: 1 tétel-egységre jutó mennyiség.
 */
public class GipszEgyediAnyagTetel {

    public String megnevezes = "";
    public String egyseg = "";
    /** Mennyiség 1 tétel-egységre. */
    public double mennyisegPerEgyseg;
    /** Nettó egységár Ft. */
    public double egysegar;
    /**
     * Termék törzs, ha a sor eszköz-sablonból jött. Null: kézi sor, az ár csak az ajánlaton él.
     */
    public Integer termekId;
    /** A sablon beszállítója. Null: a termék alap beszállítója, illetve a legutóbbi pozitív ár. */
    public Integer beszallitoId;

    public double sorOsszeg() {
        return mennyisegPerEgyseg * egysegar;
    }
}
