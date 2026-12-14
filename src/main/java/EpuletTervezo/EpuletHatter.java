package EpuletTervezo;

import FoSzal.KezeloFelulet;
import RajzKezeles.Tervezo;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * A nyitott rajz kalibrált háttere a 2D terv alatt. A modell JSON-jába nem kerül.
 */
public final class EpuletHatter {

    public static final String KEP_URL = "/api/hatter-kep";
    public static final String CONTENT_TYPE = "image/png";

    private EpuletHatter() {
    }

    /** mm/képpont = a rajz aktuális marany értéke (cm/képpont) × 10. */
    public static double mmPerPixel(double maranyCmPerPixel) {
        if (!Double.isFinite(maranyCmPerPixel) || maranyCmPerPixel <= 0.0) {
            return 0.0;
        }
        return maranyCmPerPixel * 10.0;
    }

    public static String json(boolean vanHatter, double mmPerPixel) {
        if (!vanHatter) {
            return "{\"vanHatter\":false}";
        }
        double mm = Double.isFinite(mmPerPixel) && mmPerPixel > 0.0 ? mmPerPixel : 0.0;
        return "{\"vanHatter\":true,\"mmPerPixel\":" + Double.toString(mm)
                + ",\"contentType\":\"" + CONTENT_TYPE + "\",\"kepUrl\":\"" + KEP_URL + "\"}";
    }

    public static final class Allapot {
        public final boolean vanHatter;
        public final double mmPerPixel;
        public final File fajl;

        private Allapot(boolean vanHatter, double mmPerPixel, File fajl) {
            this.vanHatter = vanHatter;
            this.mmPerPixel = mmPerPixel;
            this.fajl = fajl;
        }

        public String json() {
            return EpuletHatter.json(vanHatter, mmPerPixel);
        }
    }

    public static Allapot nincs() {
        return new Allapot(false, 0.0, null);
    }

    /**
     * A tervező munkamenet rajzához tartozó háttér. Nincs fájl → {@code vanHatter: false}, nem dob.
     */
    public static Allapot aRajzhoz(KezeloFelulet fo, int rajzId) {
        if (fo == null || rajzId <= 0) {
            return nincs();
        }
        Tervezo tervezo = null;
        try {
            for (Tervezo jelolt : Tervezo.nyitottTervezok(fo)) {
                if (jelolt == null || jelolt.rajzAzonosito() != rajzId) {
                    continue;
                }
                if (tervezo == null || (tervezo.isFalNezetMod() && jelolt.isAlaprajzMod())) {
                    tervezo = jelolt;
                }
            }
        } catch (RuntimeException ex) {
            return nincs();
        }
        if (tervezo == null) {
            return nincs();
        }
        File fajl;
        double mm;
        try {
            fajl = tervezo.hatterRasterFajl();
            // Forráskép képpontja: a desktop aktuális skálája cmPerTaroltPixel (futó marany × Oszto; a nagyítás átírja a maranyt).
            mm = mmPerPixel(tervezo.cmPerTaroltPixel());
        } catch (RuntimeException ex) {
            return nincs();
        }
        if (fajl == null) {
            return nincs();
        }
        return new Allapot(true, mm, fajl);
    }

    /** A raszter PNG bájtjai. Olvashatatlan fájlnál null, nem dob. */
    public static byte[] png(Allapot allapot) {
        if (allapot == null || !allapot.vanHatter || allapot.fajl == null || !allapot.fajl.isFile()) {
            return null;
        }
        try {
            String nev = allapot.fajl.getName().toLowerCase(Locale.ROOT);
            if (nev.endsWith(".png")) {
                return Files.readAllBytes(allapot.fajl.toPath());
            }
            BufferedImage kep = ImageIO.read(allapot.fajl);
            if (kep == null) {
                return null;
            }
            ByteArrayOutputStream ki = new ByteArrayOutputStream();
            if (!ImageIO.write(kep, "png", ki)) {
                return null;
            }
            return ki.toByteArray();
        } catch (IOException ex) {
            return null;
        }
    }
}
