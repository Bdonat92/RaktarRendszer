package RajzKezeles;

/**
 * Méretarány: {@code rajzok.marany} = cm / képpont (méretarány beállításnál: beírt_cm / pixel_távolság).
 * Ugyanaz, mint az „A szakasz hossza: … cm” mérőeszköz (állapot 4) – <b>nincs</b> /100 osztó.
 */
public final class RajzCmSzamitas {

    private RajzCmSzamitas() {
    }

    public static double pixelToCm(double pixel, double marany) {
        return pixel * marany;
    }

    public static double logicalToCm(double logical, double oszto, double marany) {
        double o = oszto > 0.0 ? oszto : 1.0;
        return logical * o * marany;
    }

    public static double logicalHosszCm(double x1, double y1, double x2, double y2, double oszto, double marany) {
        double dx = (x2 - x1) * (oszto > 0.0 ? oszto : 1.0);
        double dy = (y2 - y1) * (oszto > 0.0 ? oszto : 1.0);
        return pixelToCm(Math.sqrt(dx * dx + dy * dy), marany);
    }

    public static int cmToPixel(double cm, double marany) {
        if (cm <= 0.0 || marany <= 0.0) {
            return 320;
        }
        return (int) Math.round(cm / marany);
    }

    /** Logikai rajz-egység: {@code cm / (oszto * marany)}. */
    public static double cmToLogical(double cm, double oszto, double marany) {
        if (cm <= 0.0 || marany <= 0.0) {
            return 0.0;
        }
        double o = oszto > 0.0 ? oszto : 1.0;
        return cm / (o * marany);
    }
}
