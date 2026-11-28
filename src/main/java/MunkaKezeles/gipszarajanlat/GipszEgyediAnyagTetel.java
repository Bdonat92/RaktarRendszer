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

    public double sorOsszeg() {
        return mennyisegPerEgyseg * egysegar;
    }
}
