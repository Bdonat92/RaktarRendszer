package RajzKezeles;

/**
 * A csoport kötődoboza hova kapjon tápkötést: elosztó, konkrét szerelvény vagy másik csoport.
 */
public enum NyomvonalTapMod {
    ELOSZTO("Lakáselosztó (legközelebbi)"),
    ESZKOZ("Konkrét szerelvény"),
    CSOPORT("Másik csoport kötődoboza"),
    NINCS("Nincs tápkötés");

    public final String cimke;

    NyomvonalTapMod(String cimke) {
        this.cimke = cimke;
    }

    @Override
    public String toString() {
        return cimke;
    }
}
