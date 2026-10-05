package RajzKezeles;

import java.awt.Polygon;
import java.util.ArrayList;
import java.util.List;

public final class Helyiseg {
    public final int id;
    public String nev;
    /** Lakáselosztó kismegszakító (áramkör), amivel a helyiséget azonosítjuk. */
    public int aramkorId;
    public final Polygon poligon;
    public final List<Integer> falElemIdk;

    public Helyiseg(int id, String nev, Polygon poligon, List<Integer> falElemIdk) {
        this.id = id;
        this.nev = nev == null ? ("Helyiség " + id) : nev;
        this.poligon = poligon;
        this.falElemIdk = falElemIdk != null ? new ArrayList<>(falElemIdk) : new ArrayList<>();
    }

    public boolean folyosoE() {
        if (nev == null) {
            return false;
        }
        String n = nev.toLowerCase(java.util.Locale.ROOT)
                .replace('ö', 'o').replace('ő', 'o').replace('ü', 'u').replace('ű', 'u')
                .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u');
        return n.contains("folyoso") || n.contains("kozlekedo") || n.contains("eloter")
                || n.contains("kozlekedo") || nyultPoligon();
    }

    /** Hosszú, keskeny helyiség ≈ közlekedő. */
    public boolean nyultPoligon() {
        if (poligon == null || poligon.npoints < 3) {
            return false;
        }
        java.awt.Rectangle r = poligon.getBounds();
        double a = Math.max(r.width, r.height);
        double b = Math.max(1, Math.min(r.width, r.height));
        return a / b >= 2.15;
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
