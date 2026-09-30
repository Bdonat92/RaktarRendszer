package RajzKezeles;

public final class NyomvonalCsomopont {
    public final int falNezetElemId;
    public final int falElemId;
    public final double alongCm;
    public final double padloCm;
    public final int logX;
    public final int logY;
    public final SzerelvenyOsztaly osztaly;
    public final int helyisegId;
    public int aramkorId;
    public final String cimke;
    public final String pozicioOldal;

    public NyomvonalCsomopont(int falNezetElemId, int falElemId, double alongCm, double padloCm,
            int logX, int logY, SzerelvenyOsztaly osztaly, int helyisegId, String cimke) {
        this(falNezetElemId, falElemId, alongCm, padloCm, logX, logY, osztaly, helyisegId, cimke, "");
    }

    public NyomvonalCsomopont(int falNezetElemId, int falElemId, double alongCm, double padloCm,
            int logX, int logY, SzerelvenyOsztaly osztaly, int helyisegId, String cimke, String pozicioOldal) {
        this.falNezetElemId = falNezetElemId;
        this.falElemId = falElemId;
        this.alongCm = alongCm;
        this.padloCm = padloCm;
        this.logX = logX;
        this.logY = logY;
        this.osztaly = osztaly;
        this.helyisegId = helyisegId;
        this.cimke = cimke == null ? "" : cimke;
        this.pozicioOldal = pozicioOldal == null ? "" : pozicioOldal;
    }

    public String rovidNev() {
        return SzerelvenyTaxonomia.rovidNev(osztaly, cimke);
    }

    @Override
    public String toString() {
        return rovidNev();
    }
}
