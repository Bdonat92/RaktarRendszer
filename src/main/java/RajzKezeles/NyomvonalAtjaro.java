package RajzKezeles;

/** Ajtó / falnyílás: a falon átjárható szakasz. */
public final class NyomvonalAtjaro {
    public final int falElemId;
    public final int x1;
    public final int y1;
    public final int x2;
    public final int y2;
    public final int helyisegA;
    public final int helyisegB;
    public final boolean ajto;

    public NyomvonalAtjaro(int falElemId, int x1, int y1, int x2, int y2,
            int helyisegA, int helyisegB, boolean ajto) {
        this.falElemId = falElemId;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.helyisegA = helyisegA;
        this.helyisegB = helyisegB;
        this.ajto = ajto;
    }

    public int[] kozep() {
        return new int[] {(x1 + x2) / 2, (y1 + y2) / 2};
    }

    public int masikHelyiseg(int hid) {
        if (hid == helyisegA) {
            return helyisegB;
        }
        if (hid == helyisegB) {
            return helyisegA;
        }
        return 0;
    }
}
