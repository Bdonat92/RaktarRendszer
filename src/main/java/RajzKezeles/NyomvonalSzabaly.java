package RajzKezeles;

/** Egy összerakható szabály (súly + hard/soft/preference). */
public final class NyomvonalSzabaly {
    public NyomvonalSzabalyKod kod;
    public NyomvonalSzabalyTipus tipus;
    public double suly;
    public boolean aktiv = true;

    public NyomvonalSzabaly() {
    }

    public NyomvonalSzabaly(NyomvonalSzabalyKod kod) {
        this.kod = kod;
        this.tipus = kod.alapTipus;
        this.suly = kod.alapSuly;
    }

    public NyomvonalSzabaly masolat() {
        NyomvonalSzabaly s = new NyomvonalSzabaly();
        s.kod = kod;
        s.tipus = tipus;
        s.suly = suly;
        s.aktiv = aktiv;
        return s;
    }

    @Override
    public String toString() {
        String t = tipus == null ? "" : tipus.name();
        return (aktiv ? "" : "[ki] ") + kod + " · " + t + " · " + suly;
    }
}
