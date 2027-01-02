package MunkaKezeles;

import java.io.File;

/**
 * Új munka mappája: új névből a szokásos {@code Munkák/generál/mappa} útvonal,
 * vagy a felhasználó által kiválasztott, már létező munkamappa.
 * Meglévő mappa választásakor a program nem hoz létre új könyvtárat.
 */
public final class UjMunkaMappa {

    private UjMunkaMappa() {
    }

    public static final class Dontes {
        public final String mappaNev;
        public final File celMappa;
        public final boolean letrehoz;

        Dontes(String mappaNev, File celMappa, boolean letrehoz) {
            this.mappaNev = mappaNev == null ? "" : mappaNev;
            this.celMappa = celMappa;
            this.letrehoz = letrehoz;
        }
    }

    public static String oneDriveAlap(String oneDrive) {
        if (oneDrive == null) {
            return "";
        }
        String base = oneDrive.trim();
        if (base.isEmpty() || "Nincs".equalsIgnoreCase(base)) {
            return "";
        }
        if (!base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "/";
        }
        return base;
    }

    /** A szokásos új munka mappa: {@code one_drive/Munkák/generál/mappaNev/}. */
    public static File ujMappaUtvonal(String oneDrive, String generalMappa, String mappaNev) {
        String base = oneDriveAlap(oneDrive);
        String general = generalMappa == null ? "" : generalMappa.trim();
        String nev = mappaNev == null ? "" : mappaNev.trim();
        return new File(base + "Munkák/" + general + "/" + nev + "/");
    }

    /** A mappaválasztó kezdőkönyvtára: a generál munkái, vagy a OneDrive gyökér. */
    public static File valasztoKezdoMappa(String oneDrive, String generalMappa) {
        String base = oneDriveAlap(oneDrive);
        if (base.isEmpty()) {
            return null;
        }
        String general = generalMappa == null ? "" : generalMappa.trim();
        if (!general.isEmpty()) {
            File generalMunkak = new File(base + "Munkák/" + general + "/");
            if (generalMunkak.isDirectory()) {
                return generalMunkak;
            }
        }
        File munkak = new File(base + "Munkák/");
        if (munkak.isDirectory()) {
            return munkak;
        }
        File gyoker = new File(base);
        return gyoker.isDirectory() ? gyoker : null;
    }

    /**
     * Ha {@code kivalasztottMeglevo} létező könyvtár, azt használja, és nem kér létrehozást.
     * Egyébként a beírt névből a szokásos új útvonalat adja, létrehozással.
     */
    public static Dontes dontes(String oneDrive, String generalMappa, String beirtMappaNev,
            File kivalasztottMeglevo) {
        if (kivalasztottMeglevo != null && kivalasztottMeglevo.isDirectory()) {
            File meglevo = kivalasztottMeglevo.getAbsoluteFile();
            String nev = meglevo.getName();
            return new Dontes(nev, meglevo, false);
        }
        String nev = beirtMappaNev == null ? "" : beirtMappaNev.trim();
        return new Dontes(nev, ujMappaUtvonal(oneDrive, generalMappa, nev), true);
    }

    /** Csak új mappánál hoz létre könyvtárat. Meglévő választásnál nem nyúl a lemezhez. */
    public static void alkalmaz(Dontes dontes) {
        if (dontes == null || !dontes.letrehoz || dontes.celMappa == null) {
            return;
        }
        dontes.celMappa.mkdir();
    }
}
