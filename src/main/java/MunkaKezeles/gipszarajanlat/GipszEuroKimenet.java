package MunkaKezeles.gipszarajanlat;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A kalkuláció forintban marad. Ez csak a mentett kimeneti fájl
 * forintösszegét váltja euróra a megadott árfolyammal.
 * Az árfolyam: 1 euró hány forint.
 */
public final class GipszEuroKimenet {

    private GipszEuroKimenet() {
    }

    public static boolean aktiv(GipszArajanlat ajanlat) {
        return ajanlat != null && ajanlat.euroKimenet && ajanlat.euroArfolyam > 0d
                && !Double.isNaN(ajanlat.euroArfolyam) && !Double.isInfinite(ajanlat.euroArfolyam);
    }

    public static boolean aktiv(boolean euroKimenet, double euroArfolyam) {
        return euroKimenet && euroArfolyam > 0d
                && !Double.isNaN(euroArfolyam) && !Double.isInfinite(euroArfolyam);
    }

    /** Üres, ha a kimenet mehet. Különben a hiányzó árfolyam üzenete. */
    public static String ellenorzes(GipszArajanlat ajanlat) {
        if (ajanlat == null || !ajanlat.euroKimenet) {
            return "";
        }
        if (!aktiv(ajanlat)) {
            return "Az euró kimenethez adja meg az árfolyamot: 1 euró hány forint.";
        }
        return "";
    }

    /** Forintból euró, két tizedesre. Ha a kimenet nem eurós, a forintérték marad. */
    public static double kimenetiOsszeg(double forint, GipszArajanlat ajanlat) {
        if (!aktiv(ajanlat)) {
            return forint;
        }
        return euro(forint, ajanlat.euroArfolyam);
    }

    public static double kimenetiOsszeg(double forint, boolean euroKimenet, double euroArfolyam) {
        if (!aktiv(euroKimenet, euroArfolyam)) {
            return forint;
        }
        return euro(forint, euroArfolyam);
    }

    public static Double kimenetiOsszeg(Double forint, boolean euroKimenet, double euroArfolyam) {
        if (forint == null) {
            return null;
        }
        return kimenetiOsszeg(forint.doubleValue(), euroKimenet, euroArfolyam);
    }

    public static double euro(double forint, double arfolyam) {
        if (!(arfolyam > 0d) || Double.isNaN(forint) || Double.isInfinite(forint)) {
            return 0d;
        }
        return BigDecimal.valueOf(forint)
                .divide(BigDecimal.valueOf(arfolyam), 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static String megjegyzes(GipszArajanlat ajanlat) {
        if (!aktiv(ajanlat)) {
            return "";
        }
        return "Az árak euróban szerepelnek. Árfolyam: 1 EUR = "
                + arfolyamSzoveg(ajanlat.euroArfolyam) + " Ft.";
    }

    private static String arfolyamSzoveg(double arfolyam) {
        BigDecimal ertek = BigDecimal.valueOf(arfolyam).stripTrailingZeros();
        return ertek.toPlainString().replace('.', ',');
    }
}
