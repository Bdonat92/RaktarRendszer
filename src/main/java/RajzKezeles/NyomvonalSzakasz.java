package RajzKezeles;

import java.awt.Color;

public final class NyomvonalSzakasz {
    public final boolean falNezet;
    public final int falElemId;
    public final int x1;
    public final int y1;
    public final int x2;
    public final int y2;
    public final double belmagassag;
    public final NyomvonalElSzerep szerep;
    public final Color szin;
    public final NyomvonalCsoport csoport;
    public final String felirat;
    public final NyomvonalEl el;

    public NyomvonalSzakasz(boolean falNezet, int falElemId, int x1, int y1, int x2, int y2,
            double belmagassag, NyomvonalElSzerep szerep, Color szin, NyomvonalCsoport csoport) {
        this(falNezet, falElemId, x1, y1, x2, y2, belmagassag, szerep, szin, csoport, "", null);
    }

    public NyomvonalSzakasz(boolean falNezet, int falElemId, int x1, int y1, int x2, int y2,
            double belmagassag, NyomvonalElSzerep szerep, Color szin, NyomvonalCsoport csoport, String felirat) {
        this(falNezet, falElemId, x1, y1, x2, y2, belmagassag, szerep, szin, csoport, felirat, null);
    }

    public NyomvonalSzakasz(boolean falNezet, int falElemId, int x1, int y1, int x2, int y2,
            double belmagassag, NyomvonalElSzerep szerep, Color szin, NyomvonalCsoport csoport,
            String felirat, NyomvonalEl el) {
        this.falNezet = falNezet;
        this.falElemId = falElemId;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.belmagassag = belmagassag;
        this.szerep = szerep;
        this.szin = szin;
        this.csoport = csoport;
        this.felirat = felirat == null ? "" : felirat;
        this.el = el;
    }
}
