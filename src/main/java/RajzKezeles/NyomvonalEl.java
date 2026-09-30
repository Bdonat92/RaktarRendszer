package RajzKezeles;

public final class NyomvonalEl {
    public final int aIndex;
    public final int bIndex;
    public NyomvonalElSzerep szerep;
    public final double hosszCm;

    public NyomvonalEl(int aIndex, int bIndex, NyomvonalElSzerep szerep, double hosszCm) {
        this.aIndex = aIndex;
        this.bIndex = bIndex;
        this.szerep = szerep;
        this.hosszCm = hosszCm;
    }
}
