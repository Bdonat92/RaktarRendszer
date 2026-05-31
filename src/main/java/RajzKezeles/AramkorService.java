package RajzKezeles;

import FoSzal.Mysql;
import java.awt.Color;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Áramkör (kismegszakító ↔ alaprajzi szerelvények) kezelése és a kattintásos hozzárendelés
 * globális állapota. A szekrény-nézetben kijelölt kismegszakító lesz az "aktív áramkör";
 * ezután az alaprajzon/falnézeten a szerelvényekre kattintva lehet tagokat hozzáadni/elvenni.
 */
public final class AramkorService {

    private static volatile boolean hozzarendelesAktiv = false;
    private static volatile int aktivAramkorId = -1;
    private static volatile int aktivAlaprajzId = -1;
    private static volatile String aktivCim = "";
    private static volatile Color aktivSzin = Color.RED;
    private static volatile SzekrenyTervezo aktivForras = null;
    private static volatile Set<Integer> aktivElemIdk = new HashSet<>();

    private AramkorService() {
    }

    public static synchronized void inditHozzarendeles(Mysql mysql, int aramkorId, int alaprajzId,
            String cim, Color szin, SzekrenyTervezo forras) {
        hozzarendelesAktiv = aramkorId > 0;
        aktivAramkorId = aramkorId;
        aktivAlaprajzId = alaprajzId;
        aktivCim = cim == null ? "" : cim;
        aktivSzin = szin == null ? Color.RED : szin;
        aktivForras = forras;
        frissitElemCache(mysql);
    }

    public static synchronized void leallit() {
        hozzarendelesAktiv = false;
        aktivAramkorId = -1;
        aktivForras = null;
        aktivElemIdk = new HashSet<>();
    }

    public static boolean isHozzarendelesAktiv() {
        return hozzarendelesAktiv && aktivAramkorId > 0;
    }

    public static int aktivAramkorId() {
        return aktivAramkorId;
    }

    public static int aktivAlaprajzId() {
        return aktivAlaprajzId;
    }

    public static String aktivCim() {
        return aktivCim;
    }

    public static Color aktivSzin() {
        return aktivSzin;
    }

    /** A kiemelendő (aktív áramkörhöz tartozó) szerelvény-id-k pillanatképe. */
    public static Set<Integer> aktivElemIdk() {
        return new HashSet<>(aktivElemIdk);
    }

    /**
     * Egy szerelvényre kattintás az alaprajzon/falnézeten. Ha aktív a hozzárendelés, az elemet
     * hozzáadja az áramkörhöz (vagy leveszi, ha már tag). Igazat ad vissza, ha a kattintást elnyelte.
     */
    public static synchronized boolean kattintasFelvesz(Mysql mysql, int elemId) {
        if (!isHozzarendelesAktiv() || mysql == null || elemId <= 0) {
            return false;
        }
        if (aktivElemIdk.contains(elemId)) {
            mysql.aramkorElemTorol(aktivAramkorId, elemId);
        } else {
            mysql.aramkorElemHozzaad(aktivAramkorId, elemId);
        }
        frissitElemCache(mysql);
        if (aktivForras != null) {
            final SzekrenyTervezo f = aktivForras;
            javax.swing.SwingUtilities.invokeLater(f::frissitAramkorPanel);
        }
        return true;
    }

    private static void frissitElemCache(Mysql mysql) {
        if (mysql == null || aktivAramkorId <= 0) {
            aktivElemIdk = new HashSet<>();
            return;
        }
        List<Integer> tagok = mysql.aramkorElemek(aktivAramkorId);
        aktivElemIdk = new HashSet<>(tagok);
    }
}
