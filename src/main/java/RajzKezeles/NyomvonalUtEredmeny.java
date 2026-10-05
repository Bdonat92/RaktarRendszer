package RajzKezeles;

import java.util.ArrayList;
import java.util.List;

/** Fizikai út + költségindoklás (a logikai kötéstől külön). */
public final class NyomvonalUtEredmeny {
    public final List<int[]> pontok = new ArrayList<>();
    public double koltseg;
    public double hosszLog;
    public int falAttores;
    public int helyisegValtas;
    public int tores;
    public int ajtoDb;
    public boolean folyoson;
    /** Fal mentén vezetett út: ne L-átlózza a szoba közepét. */
    public boolean falMenti;
    public String indoklas = "";
    public NyomvonalKotesAllapot allapot = NyomvonalKotesAllapot.AUTO;
    public final List<NyomvonalUtEredmeny> alternativak = new ArrayList<>();

    public String rovidIndok() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%.0f u.", hosszLog));
        if (ajtoDb > 0) {
            sb.append(", ").append(ajtoDb).append(" ajtó");
        }
        if (falAttores > 0) {
            sb.append(", ").append(falAttores).append(" áttörés");
        }
        if (folyoson) {
            sb.append(", folyosó");
        }
        return sb.toString();
    }
}
