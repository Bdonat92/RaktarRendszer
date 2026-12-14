package EpuletTervezo;

import FoSzal.Mysql;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A tervező eszközlistája ugyanaz a {@code eszkozok} tábla, amit a gipsz normák
 * használnak: a Gipszkartonszerelés ág. Második katalógust nem hoz létre.
 * Az {@code eszkoz_geometria} csak akkor kerül a válaszba, ha a tábla megvan.
 */
public final class EpuletEszkozLista {

    static final String GYOKER = "Gipszkartonszerelés";
    private static final Logger NAPLO = Logger.getLogger(EpuletEszkozLista.class.getName());
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private EpuletEszkozLista() {
    }

    /** Üres lista, ha nincs adatbázis. Nem dob. */
    public static String jsonValasz(Mysql mysql) {
        if (mysql == null) {
            return json(List.of());
        }
        try (Connection conn = mysql.getConnection()) {
            return json(olvas(conn));
        } catch (SQLException | RuntimeException ex) {
            NAPLO.log(Level.WARNING, "eszkoz lista", ex);
            return json(List.of());
        }
    }

    public static String json(List<Sor> sorok) {
        ObjectNode gyoker = MAPPER.createObjectNode();
        ArrayNode tomb = gyoker.putArray("eszkozok");
        if (sorok != null) {
            for (Sor sor : sorok) {
                if (sor == null) {
                    continue;
                }
                ObjectNode node = tomb.addObject();
                node.put("id", sor.id);
                node.put("name", sor.nev == null ? "" : sor.nev);
                node.put("category", sor.kategoria == null ? "" : sor.kategoria);
                node.put("tipus", sor.tipus == null ? "" : sor.tipus);
                if (sor.vastagsagMm != null && sor.vastagsagMm > 0.0) {
                    node.put("vastagsagMm", sor.vastagsagMm);
                } else {
                    node.putNull("vastagsagMm");
                }
                if (sor.szerep != null && !sor.szerep.isBlank()) {
                    node.put("szerep", sor.szerep);
                } else {
                    node.putNull("szerep");
                }
            }
        }
        try {
            return MAPPER.writeValueAsString(gyoker);
        } catch (Exception ex) {
            return "{\"eszkozok\":[]}";
        }
    }

    static List<Sor> olvas(Connection conn) throws SQLException {
        String sql = "SELECT e.id, e.nev, e.kategoria, e.tipus FROM eszkozok e "
                + "WHERE TRIM(e.kategoria)=? OR e.kategoria LIKE ? "
                + "ORDER BY e.kategoria, e.nev, e.id";
        Map<Integer, Sor> szerint = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, GYOKER);
            ps.setString(2, GYOKER + " / %");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    Sor sor = new Sor(
                            id,
                            szoveg(rs, "nev"),
                            szoveg(rs, "kategoria"),
                            szoveg(rs, "tipus"),
                            null,
                            null);
                    szerint.put(id, sor);
                }
            }
        }
        geometria(conn, szerint);
        return new ArrayList<>(szerint.values());
    }

    private static void geometria(Connection conn, Map<Integer, Sor> szerint) {
        if (szerint.isEmpty() || !vanTabla(conn, "eszkoz_geometria")) {
            return;
        }
        if (!toltes(conn, "SELECT eszkoz_id, vastagsag_mm, szerep FROM eszkoz_geometria", szerint)) {
            toltes(conn, "SELECT id AS eszkoz_id, vastagsag_mm, szerep FROM eszkoz_geometria", szerint);
        }
    }

    private static boolean toltes(Connection conn, String sql, Map<Integer, Sor> szerint) {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("eszkoz_id");
                if (rs.wasNull()) {
                    continue;
                }
                Sor sor = szerint.get(id);
                if (sor == null) {
                    continue;
                }
                double vastagsag = rs.getDouble("vastagsag_mm");
                if (!rs.wasNull() && Double.isFinite(vastagsag) && vastagsag > 0.0) {
                    sor.vastagsagMm = vastagsag;
                }
                String szerep = rs.getString("szerep");
                if (szerep != null && !szerep.isBlank()) {
                    sor.szerep = szerep.trim();
                }
            }
            return true;
        } catch (SQLException ex) {
            return false;
        }
    }

    private static boolean vanTabla(Connection conn, String tabla) {
        String sql = "SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND LOWER(table_name)=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tabla.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            return false;
        }
    }

    private static String szoveg(ResultSet rs, String mezo) throws SQLException {
        String ertek = rs.getString(mezo);
        return ertek == null ? "" : ertek.trim();
    }

    public static final class Sor {
        public final int id;
        public final String nev;
        public final String kategoria;
        public final String tipus;
        public Double vastagsagMm;
        public String szerep;

        public Sor(int id, String nev, String kategoria, String tipus, Double vastagsagMm, String szerep) {
            this.id = id;
            this.nev = nev;
            this.kategoria = kategoria;
            this.tipus = tipus;
            this.vastagsagMm = vastagsagMm;
            this.szerep = szerep;
        }
    }
}
