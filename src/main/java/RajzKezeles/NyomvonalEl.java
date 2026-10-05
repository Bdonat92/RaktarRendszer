package RajzKezeles;

public final class NyomvonalEl {
    public final int aIndex;
    public final int bIndex;
    public NyomvonalElSzerep szerep;
    public final double hosszCm;
    public String cimke;
    public Tervezo.TobbEszkozNyomvonalNode kabelFa;
    public boolean kezi;
    public NyomvonalKotesAllapot allapot = NyomvonalKotesAllapot.AUTO;
    public NyomvonalUtEredmeny utEredmeny;

    public NyomvonalEl(int aIndex, int bIndex, NyomvonalElSzerep szerep, double hosszCm) {
        this(aIndex, bIndex, szerep, hosszCm, "", null);
    }

    public NyomvonalEl(int aIndex, int bIndex, NyomvonalElSzerep szerep, double hosszCm, String cimke) {
        this(aIndex, bIndex, szerep, hosszCm, cimke, null);
    }

    public NyomvonalEl(int aIndex, int bIndex, NyomvonalElSzerep szerep, double hosszCm, String cimke,
            Tervezo.TobbEszkozNyomvonalNode kabelFa) {
        this.aIndex = aIndex;
        this.bIndex = bIndex;
        this.szerep = szerep;
        this.hosszCm = hosszCm;
        this.cimke = cimke == null ? "" : cimke;
        this.kabelFa = kabelFa;
    }

    public String eszkozSzoveg() {
        if (kabelFa == null || kabelFa.nev == null || kabelFa.nev.isEmpty()) {
            return "";
        }
        if (kabelFa.gyerekek.isEmpty()) {
            return kabelFa.nev;
        }
        StringBuilder sb = new StringBuilder(kabelFa.nev);
        for (Tervezo.TobbEszkozNyomvonalNode gy : kabelFa.gyerekek) {
            sb.append(" + ").append(gy.nev);
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        String e = eszkozSzoveg();
        String sz = switch (szerep) {
            case HUB_AG -> "kötődoboz-ág";
            case TAP -> "tápkötés";
            default -> "kötés";
        };
        String lock = kezi || allapot == NyomvonalKotesAllapot.LOCKED || allapot == NyomvonalKotesAllapot.MANUAL
                ? " 🔒" : "";
        String ind = utEredmeny != null ? "  (" + utEredmeny.rovidIndok() + ")" : "";
        return sz + ": " + cimke + (e.isEmpty() ? "" : "  [" + e + "]") + lock + ind;
    }
}
