package EpuletTervezo;

import FoSzal.Mysql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Egy rajz egy épületmodellje. A séma egyszer jön létre, ugyanazzal a
 * {@code CREATE TABLE IF NOT EXISTS} mintával, mint a többi ensure.
 */
public final class EpuletModellTarolo {

    private static final Logger NAPLO = Logger.getLogger(EpuletModellTarolo.class.getName());
    private static final AtomicBoolean SEMA_KESZ = new AtomicBoolean(false);

    static final String SEMA_SQL = "CREATE TABLE IF NOT EXISTS epulet_modell ("
            + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
            + "rajz_id INT NOT NULL, "
            + "modell_json LONGTEXT NOT NULL, "
            + "frissitve TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, "
            + "UNIQUE KEY uk_epulet_rajz (rajz_id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

    private final Mysql mysql;

    public EpuletModellTarolo(Mysql mysql) {
        this.mysql = mysql;
    }

    public void biztositSema() {
        if (SEMA_KESZ.get()) {
            return;
        }
        if (mysql == null) {
            throw new IllegalStateException("Nincs adatbázis-kapcsolat.");
        }
        try (Connection conn = mysql.getConnection(); Statement st = conn.createStatement()) {
            st.execute(SEMA_SQL);
            SEMA_KESZ.set(true);
        } catch (SQLException ex) {
            NAPLO.log(Level.WARNING, "epulet_modell séma", ex);
            throw new IllegalStateException("Az épületmodell táblája nem hozható létre.", ex);
        }
    }

    /** Null, ha ehhez a rajzhoz még nincs modell. */
    public String betolt(int rajzId) {
        if (rajzId <= 0) {
            return null;
        }
        biztositSema();
        String sql = "SELECT modell_json FROM epulet_modell WHERE rajz_id=?";
        try (Connection conn = mysql.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rajzId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return rs.getString("modell_json");
            }
        } catch (SQLException ex) {
            NAPLO.log(Level.WARNING, "epulet_modell betöltés", ex);
            throw new IllegalStateException("Az épületmodell nem olvasható.", ex);
        }
    }

    /** Beszúr vagy felülír. A rajz azonosító a {@code rajzok.id}. */
    public void ment(int rajzId, String modellJson) {
        if (rajzId <= 0) {
            throw new IllegalArgumentException("Előbb nyiss egy rajzot a mentéshez.");
        }
        if (modellJson == null || modellJson.isBlank()) {
            throw new IllegalArgumentException("Üres épületmodell.");
        }
        biztositSema();
        String sql = "INSERT INTO epulet_modell (rajz_id, modell_json) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE modell_json=VALUES(modell_json)";
        try (Connection conn = mysql.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rajzId);
            ps.setString(2, modellJson);
            ps.executeUpdate();
        } catch (SQLException ex) {
            NAPLO.log(Level.WARNING, "epulet_modell mentés", ex);
            throw new IllegalStateException("Az épületmodell mentése nem sikerült.", ex);
        }
    }
}
