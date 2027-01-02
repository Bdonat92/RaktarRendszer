package MunkaKezeles.gipszarajanlat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * A külső költségvetés forrásazonossága a felülvizsgálattól a mentésig.
 * A számítási képleteket nem érinti.
 */
public final class GipszKoltsegvetesAzonossag {

    private GipszKoltsegvetesAzonossag() {
    }

    /** Megjelenő Forrássor, például {@code Költségvetés!46}. A tárolt sor 0-alapú. */
    public static String forrasSorFelirat(String lapNev, Integer forrasSor) {
        if (forrasSor == null || forrasSor < 0) {
            return "";
        }
        String lap = lapNev == null || lapNev.isBlank() ? "Lap" : lapNev.trim();
        return lap + "!" + (forrasSor + 1);
    }

    public static String forrasSorFelirat(GipszKoltsegvetesSor sor) {
        if (sor == null) {
            return "";
        }
        return forrasSorFelirat(sor.lapNev, sor.forrasSor < 0 ? null : sor.forrasSor);
    }

    public static String forrasSorFelirat(GipszFelulet felulet) {
        if (felulet == null) {
            return "";
        }
        return forrasSorFelirat(felulet.forrasLapNev, felulet.forrasSor);
    }

    /**
     * Igaz, ha az ajánlathoz külső költségvetési fájl tartozik.
     * Saját ajánlaton hamis: ilyenkor a Kiírás oszlop és a visszaírás gomb nem kell.
     */
    public static boolean kulsoFajlMegnyitva(GipszArajanlat ajanlat) {
        if (ajanlat == null) {
            return false;
        }
        if (nemUres(ajanlat.koltsegvetesForrasUt) || nemUres(ajanlat.koltsegvetesMasolatUt)) {
            return true;
        }
        if (ajanlat.helyisegek == null) {
            return false;
        }
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely == null || hely.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : hely.feluletek) {
                if (felulet == null) {
                    continue;
                }
                if (felulet.forrasSor != null || nemUres(felulet.eredetiSzoveg)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A költségvetés kiírás szerinti megnevezése. Üres, ha a sor nem importból jött. */
    public static String kiirasFelirat(GipszFelulet felulet) {
        if (felulet == null || felulet.eredetiSzoveg == null) {
            return "";
        }
        return felulet.eredetiSzoveg.trim();
    }

    /** Beemeléskor a forrásmezők a felületre kerülnek. A {@code nev} ettől független. */
    public static void masolFeluletre(GipszKoltsegvetesSor sor, GipszFelulet felulet) {
        if (sor == null || felulet == null) {
            return;
        }
        felulet.forrasLapNev = uresNull(sor.lapNev);
        felulet.forrasLapIndex = sor.lapIndex < 0 ? null : sor.lapIndex;
        felulet.forrasSor = sor.forrasSor < 0 ? null : sor.forrasSor;
        felulet.tetelszam = uresNull(sor.tetelszam);
        felulet.eredetiSzoveg = sor.eredeti == null ? null : sor.eredeti;
        String egyseg = sor.fajlEgyseg == null || sor.fajlEgyseg.isBlank() ? sor.egyseg : sor.fajlEgyseg;
        felulet.eredetiEgyseg = uresNull(egyseg);
    }

    public static void masolAjanlatra(GipszArajanlat ajanlat, File forras, File masolat,
            String lapNev, int lapIndex) {
        if (ajanlat == null) {
            return;
        }
        ajanlat.koltsegvetesForrasUt = forras == null ? null : forras.getAbsolutePath();
        ajanlat.koltsegvetesMasolatUt = masolat == null ? null : masolat.getAbsolutePath();
        ajanlat.koltsegvetesLapNev = uresNull(lapNev);
        ajanlat.koltsegvetesLapIndex = lapIndex < 0 ? null : lapIndex;
        if (ajanlat.koltsegvetesOszlop != null) {
            if (lapNev != null && !lapNev.isBlank()) {
                ajanlat.koltsegvetesOszlop.lapNev = lapNev;
            }
            if (lapIndex >= 0) {
                ajanlat.koltsegvetesOszlop.lapIndex = lapIndex;
            }
        }
    }

    /**
     * Munkamásolat az alkalmazás adatai mellé, nem a git munkakönyvtárba.
     * Hiba esetén null, az import ettől még mehet.
     */
    public static File munkamasolat(File forras) {
        if (forras == null || !forras.isFile()) {
            return null;
        }
        try {
            File dir = new File(System.getProperty("user.home"),
                    "Local Settings\\Application Data\\Vallalat\\koltsegvetes");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                return null;
            }
            String nev = System.currentTimeMillis() + "_" + biztonsagosNev(forras.getName());
            File cel = new File(dir, nev);
            Files.copy(forras.toPath(), cel.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return cel;
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    /** Fejléc: Forrás: fájl · lap · N tétel. Üres, ha nincs forrás. */
    public static String forrasCimke(GipszArajanlat ajanlat) {
        if (ajanlat == null) {
            return "";
        }
        String ut = ajanlat.koltsegvetesForrasUt;
        if (ut == null || ut.isBlank()) {
            return "";
        }
        String fajl = new File(ut).getName();
        String lap = ajanlat.koltsegvetesLapNev;
        if ((lap == null || lap.isBlank()) && ajanlat.koltsegvetesOszlop != null) {
            lap = ajanlat.koltsegvetesOszlop.lapNev;
        }
        int db = forrasTetelDb(ajanlat);
        StringBuilder sb = new StringBuilder("Forrás: ").append(fajl);
        if (lap != null && !lap.isBlank()) {
            sb.append(" · ").append(lap.trim());
        }
        if (db > 0) {
            sb.append(" · ").append(db).append(" tétel");
        }
        return sb.toString();
    }

    public static int forrasTetelDb(GipszArajanlat ajanlat) {
        if (ajanlat == null || ajanlat.helyisegek == null) {
            return 0;
        }
        int db = 0;
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely == null || hely.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : hely.feluletek) {
                if (felulet != null && felulet.forrasSor != null) {
                    db++;
                }
            }
        }
        return db;
    }

    /**
     * Törlés után a megmaradt sorok forrássora változatlan.
     * A {@code sorrend} újraszámozása ezt nem érinti.
     */
    public static List<Integer> megmaradtForrasSorok(List<GipszFelulet> feluletek) {
        List<Integer> lista = new ArrayList<>();
        if (feluletek == null) {
            return lista;
        }
        for (GipszFelulet felulet : feluletek) {
            lista.add(felulet == null ? null : felulet.forrasSor);
        }
        return lista;
    }

    /** Régi ajánlat: minden forrásmező null. */
    public static boolean regiUresAzonossag(GipszArajanlat ajanlat) {
        if (ajanlat == null) {
            return true;
        }
        if (ajanlat.koltsegvetesForrasUt != null || ajanlat.koltsegvetesMasolatUt != null
                || ajanlat.koltsegvetesLapNev != null || ajanlat.koltsegvetesLapIndex != null) {
            return false;
        }
        if (ajanlat.helyisegek == null) {
            return true;
        }
        for (GipszHelyiseg hely : ajanlat.helyisegek) {
            if (hely == null || hely.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : hely.feluletek) {
                if (felulet == null) {
                    continue;
                }
                if (felulet.forrasLapNev != null || felulet.forrasLapIndex != null
                        || felulet.forrasSor != null || felulet.tetelszam != null
                        || felulet.eredetiSzoveg != null || felulet.eredetiEgyseg != null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean nemUres(String szoveg) {
        return szoveg != null && !szoveg.isBlank();
    }

    private static String uresNull(String szoveg) {
        if (szoveg == null) {
            return null;
        }
        String t = szoveg.trim();
        return t.isEmpty() ? null : t;
    }

    private static String biztonsagosNev(String nev) {
        if (nev == null || nev.isBlank()) {
            return "koltsegvetes";
        }
        return nev.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
