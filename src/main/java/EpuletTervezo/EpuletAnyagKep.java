package EpuletTervezo;

import FoSzal.Mysql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Az eszköz saját anyagképe. A felhasználó tölti fel, a program nem tölt le
 * gyártói mintát és nem ír katalógussort. A méret milliméter: egy 150×900 mm-es
 * lap ennyinként ismétlődik a felületen.
 */
public final class EpuletAnyagKep {

    public static final int MAX_BAJT = 8_000_000;
    public static final int MIN_MM = 1;
    public static final int MAX_MM = 10_000;

    private static final Logger NAPLO = Logger.getLogger(EpuletAnyagKep.class.getName());

    private EpuletAnyagKep() {
    }

    public static final class Kep {
        public final String mime;
        public final int szelessegMm;
        public final int magassagMm;
        public final byte[] adat;

        public Kep(String mime, int szelessegMm, int magassagMm, byte[] adat) {
            this.mime = mime;
            this.szelessegMm = szelessegMm;
            this.magassagMm = magassagMm;
            this.adat = adat;
        }
    }

    public static final class Meret {
        public final int szelessegMm;
        public final int magassagMm;

        public Meret(int szelessegMm, int magassagMm) {
            this.szelessegMm = szelessegMm;
            this.magassagMm = magassagMm;
        }
    }

    /** PNG, JPEG vagy WEBP, különben null. A bájtot nem kicsinyíti. */
    public static String mime(byte[] adat) {
        if (adat == null || adat.length < 8) {
            return null;
        }
        if ((adat[0] & 0xff) == 0x89 && adat[1] == 0x50 && adat[2] == 0x4e && adat[3] == 0x47) {
            return "image/png";
        }
        if ((adat[0] & 0xff) == 0xff && (adat[1] & 0xff) == 0xd8 && (adat[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        if (adat.length >= 12
                && adat[0] == 'R' && adat[1] == 'I' && adat[2] == 'F' && adat[3] == 'F'
                && adat[8] == 'W' && adat[9] == 'E' && adat[10] == 'B' && adat[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    public static boolean meretJo(int mm) {
        return mm >= MIN_MM && mm <= MAX_MM;
    }

    public static Map<Integer, Meret> meretek(Mysql mysql) {
        Map<Integer, Meret> szerint = new LinkedHashMap<>();
        if (mysql == null) {
            return szerint;
        }
        try (Connection conn = mysql.getConnection()) {
            if (!vanTabla(conn)) {
                return szerint;
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT eszkoz_id, szelesseg_mm, magassag_mm FROM eszkoz_anyagkep");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("eszkoz_id");
                    int szel = rs.getInt("szelesseg_mm");
                    int mag = rs.getInt("magassag_mm");
                    if (meretJo(szel) && meretJo(mag)) {
                        szerint.put(id, new Meret(szel, mag));
                    }
                }
            }
        } catch (SQLException | RuntimeException ex) {
            NAPLO.log(Level.WARNING, "anyagkep meret", ex);
        }
        return szerint;
    }

    public static Kep olvas(Mysql mysql, int eszkozId) {
        // A termék katalógus-id negatív: az anyagkép az eszköz azonosítójához kötött.
        if (mysql == null || eszkozId <= 0) {
            return null;
        }
        try (Connection conn = mysql.getConnection()) {
            if (!vanTabla(conn)) {
                return null;
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT mime, szelesseg_mm, magassag_mm, kep FROM eszkoz_anyagkep WHERE eszkoz_id=?")) {
                ps.setInt(1, eszkozId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    byte[] adat = rs.getBytes("kep");
                    String mime = rs.getString("mime");
                    int szel = rs.getInt("szelesseg_mm");
                    int mag = rs.getInt("magassag_mm");
                    if (adat == null || adat.length == 0 || mime == null || !meretJo(szel) || !meretJo(mag)) {
                        return null;
                    }
                    return new Kep(mime, szel, mag, adat);
                }
            }
        } catch (SQLException | RuntimeException ex) {
            NAPLO.log(Level.WARNING, "anyagkep olvas", ex);
            return null;
        }
    }

    /**
     * Mentés. Hiányzó eszköz, rossz kép vagy rossz méret: üzenet, a tábla nem változik.
     * Siker: null.
     */
    public static String ment(Mysql mysql, int eszkozId, int szelessegMm, int magassagMm, byte[] adat) {
        if (mysql == null) {
            return "Nincs adatbázis-kapcsolat.";
        }
        if (eszkozId <= 0) {
            return "Nincs kiválasztott eszköz.";
        }
        if (!meretJo(szelessegMm) || !meretJo(magassagMm)) {
            return "A minta mérete 1 és 10000 mm között legyen.";
        }
        String mime = mime(adat);
        if (mime == null) {
            return "A fájl nem PNG, JPG vagy WEBP.";
        }
        if (adat.length > MAX_BAJT) {
            return "A kép túl nagy.";
        }
        try (Connection conn = mysql.getConnection()) {
            if (!vanEszkoz(conn, eszkozId)) {
                return "Nincs ilyen eszköz.";
            }
            tabla(conn);
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO eszkoz_anyagkep (eszkoz_id, mime, szelesseg_mm, magassag_mm, kep) "
                            + "VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE mime=VALUES(mime), "
                            + "szelesseg_mm=VALUES(szelesseg_mm), magassag_mm=VALUES(magassag_mm), kep=VALUES(kep)")) {
                ps.setInt(1, eszkozId);
                ps.setString(2, mime);
                ps.setInt(3, szelessegMm);
                ps.setInt(4, magassagMm);
                ps.setBytes(5, adat);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException | RuntimeException ex) {
            NAPLO.log(Level.WARNING, "anyagkep ment", ex);
            return "Az anyagkép nem mentődött.";
        }
    }

    public static String torol(Mysql mysql, int eszkozId) {
        if (mysql == null) {
            return "Nincs adatbázis-kapcsolat.";
        }
        if (eszkozId <= 0) {
            return "Nincs kiválasztott eszköz.";
        }
        try (Connection conn = mysql.getConnection()) {
            if (!vanTabla(conn)) {
                return null;
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkoz_anyagkep WHERE eszkoz_id=?")) {
                ps.setInt(1, eszkozId);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException | RuntimeException ex) {
            NAPLO.log(Level.WARNING, "anyagkep torol", ex);
            return "Az anyagkép nem törlődött.";
        }
    }

    private static void tabla(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS eszkoz_anyagkep ("
                    + "eszkoz_id INT NOT NULL PRIMARY KEY, "
                    + "mime VARCHAR(32) NOT NULL, "
                    + "szelesseg_mm INT NOT NULL, "
                    + "magassag_mm INT NOT NULL, "
                    + "kep MEDIUMBLOB NOT NULL)");
        }
    }

    private static boolean vanEszkoz(Connection conn, int eszkozId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM eszkozok WHERE id=?")) {
            ps.setInt(1, eszkozId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static boolean vanTabla(Connection conn) {
        String sql = "SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND LOWER(table_name)=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "eszkoz_anyagkep");
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            return false;
        }
    }
}
