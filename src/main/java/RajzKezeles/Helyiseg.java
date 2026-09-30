package RajzKezeles;

import java.awt.Polygon;
import java.util.ArrayList;
import java.util.List;

public final class Helyiseg {
    public final int id;
    public String nev;
    public final Polygon poligon;
    public final List<Integer> falElemIdk;

    public Helyiseg(int id, String nev, Polygon poligon, List<Integer> falElemIdk) {
        this.id = id;
        this.nev = nev == null ? ("Helyiség " + id) : nev;
        this.poligon = poligon;
        this.falElemIdk = falElemIdk != null ? new ArrayList<>(falElemIdk) : new ArrayList<>();
    }

    public boolean tartalmazLog(int x, int y) {
        return poligon != null && poligon.contains(x, y);
    }

    public int[] kozepLog() {
        if (poligon == null || poligon.npoints < 1) {
            return null;
        }
        long sx = 0;
        long sy = 0;
        for (int i = 0; i < poligon.npoints; i++) {
            sx += poligon.xpoints[i];
            sy += poligon.ypoints[i];
        }
        return new int[] {(int) (sx / poligon.npoints), (int) (sy / poligon.npoints)};
    }
}
