package EpuletTervezo;

/**
 * Egy mennyiségi sor a tervezőből. A festés és a burkolat helyiség-felülete
 * csak akkor jelenik meg, ha a JSON {@code quantityLines} tömbje hozza;
 * a Java helyiség-felismerés ebben a szeletben nincs bekötve.
 */
public class EpuletMennyisegSor {

    public String discipline = "";
    public String roomName = "";
    /** Null, ha a sor nincs eszközhöz kötve. */
    public Integer eszkozId;
    /** m2, m vagy db. */
    public String unit = "";
    public double quantity;
    public String label = "";
    /** Nyílás mérete méterben. Null, ha a sor nem nyílás vagy a méret hiányzik. */
    public Double szelessegM;
    public Double magassagM;
}
