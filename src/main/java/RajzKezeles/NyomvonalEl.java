package RajzKezeles;

public final class NyomvonalEl {
    public final int aIndex;
    public final int bIndex;
    public NyomvonalElSzerep szerep;
    public final double hosszCm;
    public final String cimke;

    public NyomvonalEl(int aIndex, int bIndex, NyomvonalElSzerep szerep, double hosszCm) {
        this(aIndex, bIndex, szerep, hosszCm, "");
    }

    public NyomvonalEl(int aIndex, int bIndex, NyomvonalElSzerep szerep, double hosszCm, String cimke) {
        this.aIndex = aIndex;
        this.bIndex = bIndex;
        this.szerep = szerep;
        this.hosszCm = hosszCm;
        this.cimke = cimke == null ? "" : cimke;
    }
}
