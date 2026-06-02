package RajzKezeles;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Sorolt szerelvénycsoport megjelenítési adatai (alaprajz / falnézet). */
public final class SoroltCsoportRajzInfo {

    public final int csoportId;
    public final int darab;
    public final boolean vizszintes;
    public final double tolCm;
    public final double igCm;
    public final double fixCm;
    public final String fixCimke;
    public final String tengelyCimke;
    /** Fal hossz cm (közelebbi perem B/J választáshoz). */
    public final double falHosszCm;
    /** Közelebbi falvég (BAL/JOBB) – függőleges csoport perem-feliratához. */
    public final String pozicioOldal;
    public final double pozicioPeremCm;
    public final int rajzX;
    public final int rajzY;
    public final int falElemId;
    /** Kapcsolt falnézet rajz id (minimap / ikon betöltés). */
    public final int falNezetRajzId;
    public final Set<Integer> falNezetElemIds;
    public final List<RajzElem> falNezetIkonok;

    public SoroltCsoportRajzInfo(int csoportId, int darab, boolean vizszintes,
            double tolCm, double igCm, double fixCm, String fixCimke, String tengelyCimke,
            double falHosszCm, String pozicioOldal, double pozicioPeremCm,
            int rajzX, int rajzY, int falElemId, int falNezetRajzId, Set<Integer> falNezetElemIds,
            List<RajzElem> falNezetIkonok) {
        this.csoportId = csoportId;
        this.darab = Math.max(1, darab);
        this.vizszintes = vizszintes;
        this.tolCm = tolCm;
        this.igCm = igCm;
        this.fixCm = fixCm;
        this.fixCimke = fixCimke == null ? "" : fixCimke;
        this.tengelyCimke = tengelyCimke == null ? "" : tengelyCimke;
        this.falHosszCm = Math.max(0.0, falHosszCm);
        this.pozicioOldal = pozicioOldal == null ? "" : pozicioOldal;
        this.pozicioPeremCm = pozicioPeremCm;
        this.rajzX = rajzX;
        this.rajzY = rajzY;
        this.falElemId = falElemId;
        this.falNezetRajzId = falNezetRajzId;
        this.falNezetElemIds = falNezetElemIds == null ? Set.of() : Set.copyOf(falNezetElemIds);
        this.falNezetIkonok = falNezetIkonok == null
                ? List.of() : Collections.unmodifiableList(new ArrayList<>(falNezetIkonok));
    }

    public String meretFelirat() {
        int a = (int) Math.round(Math.min(tolCm, igCm));
        int b = (int) Math.round(Math.max(tolCm, igCm));
        if (vizszintes && !pozicioOldal.isBlank()) {
            if (FalMeretSzamitas.OLDAL_JOBB.equals(pozicioOldal) && falHosszCm > 0) {
                a = (int) Math.round(Math.max(0, falHosszCm - igCm));
                b = (int) Math.round(Math.max(0, falHosszCm - tolCm));
                if (a > b) {
                    int t = a;
                    a = b;
                    b = t;
                }
            }
            String irany = FalMeretSzamitas.OLDAL_JOBB.equals(pozicioOldal) ? "J" : "B";
            return irany + a + "–" + b + " cm";
        }
        return a + "–" + b + " cm";
    }

    public String fixFelirat() {
        if (!vizszintes && !pozicioOldal.isBlank()) {
            return FalMeretSzamitas.formatPeremFeliratCm(pozicioOldal, pozicioPeremCm);
        }
        if (fixCimke.isBlank()) {
            return Math.round(fixCm) + " cm";
        }
        return fixCimke + ": " + Math.round(fixCm) + " cm";
    }

    public String teljesCimke() {
        return meretFelirat() + " · " + fixFelirat();
    }

    public String jelzoSzoveg() {
        return darab + "+";
    }

    public boolean tartalmazKeppontot(int x, int y, int sugar) {
        int r = Math.max(12, sugar);
        return Math.hypot(x - rajzX, y - rajzY) <= r;
    }
}
