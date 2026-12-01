package MunkaKezeles.gipszarajanlat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Gipszkarton árajánlat globális számítási paraméterei.
 * Az óradíj és az áfa a céges alap; az ajánlat felülírhatja az óradíjat, ha az nagyobb nullánál.
 */
public class GipszBeallitas {

    public int id;
    public double oradij = 7000;
    /** E magasságig nincs pótlék. */
    public double magassagViszonyitasM = 3;
    /** Pótlék méterenként a viszonyítás felett (0,08 = 8%). */
    public double magassagPotlek = 0.08;
    /** E fölött a szorzó nem nő tovább, a sor egyedi magasságú. */
    public double magassagPlafonM = 8;
    /** Ingyenes vízszintes hordás. E távolságig a szorzó 1, csak a felette lévő méter emel. */
    public double tavolsagViszonyitasM = 30;
    /** Pótlék 10 méterenként a viszonyítás felett (0,05 = 5%). */
    public double tavolsagPotlek = 0.05;
    /** E fölött a távolságszorzó nem nő tovább, a sor egyedi. */
    public double tavolsagPlafonM = 80;
    /** Emeletenkénti időpótlék. 0,10 = szintenként +10% munkaóra. */
    public double emeletPotlek = 0.10;
    public double utazasKmPerOra = 60;
    /** Ingyenes utazás egy irányban. Csak az e feletti kilométer kerül az órába. */
    public double ingyenesUtazasKm = 30;
    /** Napi munkaóra a munkanap és a kiszállások számához. */
    public double napiOra = 8;
    /** Új árajánlat alap létszáma („hányan végzik”). Legalább 1. */
    public int letszam = 2;
    /** Új árajánlat kézi haszonkulcsa, ha az automatikus görbe ki van kapcsolva. */
    public double haszonSzazalek = 0;
    /**
     * Régi mező, a felületen megmarad. Az automatikus haszonkulcsot a {@link #haszonGorbe} adja.
     */
    public double haszonAlacsony = 130;
    /** Régi mező, a felületen megmarad. Az automatikus árat nem ez adja. */
    public double haszonMagas = 35;
    /** Régi középköltség, Ft. Az automatikus árat nem ez adja. */
    public double haszonC0 = 6000;
    /** Régi meredekség. Az automatikus árat nem ez adja. */
    public double haszonP = 1;
    /**
     * Automatikus haszonkulcs görbéje. Alak: {@code 0:110;2000:105;5500:30}.
     * Üresen az alap pontok érvényesek: 0 Ft → 110%, 2000 Ft → 105%, 5500 Ft → 30%, afölött 30%.
     */
    public String haszonGorbe = "";
    /** Alap görbe, ha még nincs mentett pontsor. */
    public static final String ALAP_HASZON_GORBE = "0:110;2000:105;5500:30";
    /** 27, ha a beallitasok tábla Afa kulcsa nem olvasható. */
    public double afaSzazalek = 27;
    /** Új felület és a norma alap hulladéka. 0,05 = 5%. */
    public double hulladek = 0.05;
    /** Konténer térfogata m3. */
    public double kontenerM3 = 4;
    /** Egy konténer normaára, Ft/db. */
    public double kontenerFt = 45000;
    /** Pakolás óraigénye, óra/m3. */
    public double pakolasOraPerM3 = 0.40;
    /** Elszállítás normaára, Ft/m3. */
    public double elszallitasFtPerM3 = 8000;

    /**
     * Egységnyi bekerülési árhoz tartozó haszonkulcs, százalék.
     * A {@code c} az anyag egységár + munkadíj egységár, haszonkulcs előtt.
     * A mentett görbe pontjai között lineáris. Az első pont előtt a bal szélső,
     * az utolsó után a jobb szélső százalék érvényes. Üres görbénél az alap pontok.
     */
    public double egysegHaszonSzazalek(double egysegKoltseg) {
        return gorbeSzazalek(ertelmezGorbe(haszonGorbe), egysegKoltseg);
    }

    /** Egy húzható pont: egységár forintban, haszonkulcs százalékban. */
    public static final class GorbePont {
        public double ft;
        public double szazalek;

        public GorbePont(double ft, double szazalek) {
            this.ft = ft;
            this.szazalek = szazalek;
        }
    }

    /**
     * A mentett szöveg pontjai, X szerint rendezve. Üres vagy hibás szövegnél az alap görbe.
     */
    public static List<GorbePont> ertelmezGorbe(String szoveg) {
        List<GorbePont> pontok = beolvasGorbe(szoveg);
        if (pontok.isEmpty()) {
            pontok = beolvasGorbe(ALAP_HASZON_GORBE);
        }
        return pontok;
    }

    /** Pontok szöveges alakja a {@code gipsz_beallitas.haszon_gorbe} mezőbe. */
    public static String gorbeSzoveg(List<GorbePont> pontok) {
        if (pontok == null || pontok.isEmpty()) {
            return ALAP_HASZON_GORBE;
        }
        List<GorbePont> masolat = new ArrayList<>();
        for (GorbePont pont : pontok) {
            if (pont != null && !Double.isNaN(pont.ft) && !Double.isInfinite(pont.ft)
                    && !Double.isNaN(pont.szazalek) && !Double.isInfinite(pont.szazalek) && pont.ft >= 0d) {
                masolat.add(pont);
            }
        }
        masolat.sort(Comparator.comparingDouble(pont -> pont.ft));
        StringBuilder sb = new StringBuilder();
        double elozo = Double.NaN;
        for (GorbePont pont : masolat) {
            if (!Double.isNaN(elozo) && pont.ft <= elozo) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(gorbeSzam(pont.ft)).append(':').append(gorbeSzam(pont.szazalek));
            elozo = pont.ft;
        }
        return sb.length() == 0 ? ALAP_HASZON_GORBE : sb.toString();
    }

    /** Lineáris interpoláció. A lista X szerint rendezett. */
    public static double gorbeSzazalek(List<GorbePont> pontok, double egysegKoltseg) {
        List<GorbePont> gorbe = pontok == null || pontok.isEmpty() ? ertelmezGorbe(null) : pontok;
        double c = egysegKoltseg;
        if (Double.isNaN(c) || Double.isInfinite(c) || c < 0d) {
            c = 0d;
        }
        GorbePont elso = gorbe.get(0);
        if (c <= elso.ft) {
            return elso.szazalek;
        }
        GorbePont utolso = gorbe.get(gorbe.size() - 1);
        if (c >= utolso.ft) {
            return utolso.szazalek;
        }
        for (int i = 0; i < gorbe.size() - 1; i++) {
            GorbePont a = gorbe.get(i);
            GorbePont b = gorbe.get(i + 1);
            if (c > b.ft) {
                continue;
            }
            double tav = b.ft - a.ft;
            if (!(tav > 0d)) {
                return b.szazalek;
            }
            double arany = (c - a.ft) / tav;
            return a.szazalek + (b.szazalek - a.szazalek) * arany;
        }
        return utolso.szazalek;
    }

    private static List<GorbePont> beolvasGorbe(String szoveg) {
        List<GorbePont> pontok = new ArrayList<>();
        if (szoveg == null || szoveg.isBlank()) {
            return pontok;
        }
        for (String darab : szoveg.split(";")) {
            if (darab == null) {
                continue;
            }
            String t = darab.trim();
            int kettospont = t.indexOf(':');
            if (kettospont <= 0 || kettospont >= t.length() - 1) {
                continue;
            }
            Double ft = gorbeSzamOlvas(t.substring(0, kettospont));
            Double szazalek = gorbeSzamOlvas(t.substring(kettospont + 1));
            if (ft == null || szazalek == null || ft < 0d) {
                continue;
            }
            pontok.add(new GorbePont(ft, szazalek));
        }
        pontok.sort(Comparator.comparingDouble(pont -> pont.ft));
        List<GorbePont> tiszta = new ArrayList<>();
        double elozo = Double.NaN;
        for (GorbePont pont : pontok) {
            if (!Double.isNaN(elozo) && pont.ft <= elozo) {
                tiszta.set(tiszta.size() - 1, pont);
                continue;
            }
            tiszta.add(pont);
            elozo = pont.ft;
        }
        return tiszta;
    }

    private static String gorbeSzam(double ertek) {
        if (Double.isNaN(ertek) || Double.isInfinite(ertek)) {
            return "0";
        }
        if (Math.abs(ertek - Math.rint(ertek)) < 1e-6) {
            return Long.toString(Math.round(ertek));
        }
        String szoveg = String.format(Locale.US, "%.2f", ertek);
        int i = szoveg.length();
        while (i > 0 && szoveg.charAt(i - 1) == '0') {
            i--;
        }
        if (i > 0 && szoveg.charAt(i - 1) == '.') {
            i--;
        }
        return szoveg.substring(0, Math.max(i, 1));
    }

    private static Double gorbeSzamOlvas(String szoveg) {
        if (szoveg == null) {
            return null;
        }
        String t = szoveg.trim().replace("\u00a0", "").replace(" ", "").replace(",", ".");
        if (t.isEmpty()) {
            return null;
        }
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                return null;
            }
            return v;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
