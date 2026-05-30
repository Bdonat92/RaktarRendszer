package RajzKezeles;

/**
 * Falnézet ablak metaadatai (nem perzisztált – a {@code rajzok} sor tartja az igazságot).
 */
public record FalNezetKontext(
        int alaprajzRajzId,
        int falElemId,
        String falCim,
        double falHosszCm,
        double falMagassagCm,
        double marany,
        int falWallLogX1,
        int falWallLogY1,
        int falWallLogX2,
        int falWallLogY2,
        double alaprajzOszto
) {
    public FalNezetKontext(int alaprajzRajzId, int falElemId, String falCim,
            double falHosszCm, double falMagassagCm, double marany) {
        this(alaprajzRajzId, falElemId, falCim, falHosszCm, falMagassagCm, marany, 0, 0, 0, 0, 1.0);
    }
}
