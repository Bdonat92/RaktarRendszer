package EpuletTervezo;

import FoSzal.Mysql;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
 * A {@code textura} oszlop idempotens: ha a tábla megvan és az oszlop hiányzik,
 * egy nullable oszlop kerül hozzá. Sort nem illeszt, katalógust nem seedel.
 * A tervező nem írja a geometriát, a választás a dokumentum {@code eszkozTexturak}
 * mezőjében él. A kulcs csak akkor megy a JSON-ba, ha az oszlopban van érték.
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
            List<Sor> sorok = olvas(conn);
            anyagMeret(mysql, sorok);
            return json(sorok);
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
                if (sor.textura != null && !sor.textura.isBlank()) {
                    node.put("textura", sor.textura.trim());
                } else {
                    node.putNull("textura");
                }
                if (sor.anyagSzelessegMm != null && sor.anyagMagassagMm != null
                        && EpuletAnyagKep.meretJo(sor.anyagSzelessegMm) && EpuletAnyagKep.meretJo(sor.anyagMagassagMm)) {
                    node.put("anyagSzelessegMm", sor.anyagSzelessegMm);
                    node.put("anyagMagassagMm", sor.anyagMagassagMm);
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

    private static void anyagMeret(Mysql mysql, List<Sor> sorok) {
        Map<Integer, EpuletAnyagKep.Meret> meretek = EpuletAnyagKep.meretek(mysql);
        if (meretek.isEmpty()) {
            return;
        }
        for (Sor sor : sorok) {
            EpuletAnyagKep.Meret meret = meretek.get(sor.id);
            if (meret == null) {
                continue;
            }
            sor.anyagSzelessegMm = meret.szelessegMm;
            sor.anyagMagassagMm = meret.magassagMm;
        }
    }

    private static void geometria(Connection conn, Map<Integer, Sor> szerint) {
        if (szerint.isEmpty() || !vanTabla(conn, "eszkoz_geometria")) {
            return;
        }
        texturaOszlop(conn);
        if (vanOszlop(conn, "eszkoz_geometria", "textura")) {
            if (toltes(conn, "SELECT eszkoz_id, vastagsag_mm, szerep, textura FROM eszkoz_geometria", szerint)) {
                return;
            }
            if (toltes(conn, "SELECT id AS eszkoz_id, vastagsag_mm, szerep, textura FROM eszkoz_geometria", szerint)) {
                return;
            }
        }
        if (!toltes(conn, "SELECT eszkoz_id, vastagsag_mm, szerep FROM eszkoz_geometria", szerint)) {
            toltes(conn, "SELECT id AS eszkoz_id, vastagsag_mm, szerep FROM eszkoz_geometria", szerint);
        }
    }

    /** Hiányzó oszlop egyszer kerül fel. Már meglévő oszlopnál és jog híján nem dob. */
    private static void texturaOszlop(Connection conn) {
        if (vanOszlop(conn, "eszkoz_geometria", "textura")) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE eszkoz_geometria ADD COLUMN textura VARCHAR(32) NULL");
        } catch (SQLException ex) {
            NAPLO.log(Level.FINE, "textura oszlop", ex);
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
                if (vanMezo(rs, "textura")) {
                    String textura = rs.getString("textura");
                    if (textura != null && !textura.isBlank()) {
                        sor.textura = textura.trim();
                    }
                }
            }
            return true;
        } catch (SQLException ex) {
            return false;
        }
    }

    private static boolean vanOszlop(Connection conn, String tabla, String oszlop) {
        String sql = "SELECT 1 FROM information_schema.columns "
                + "WHERE table_schema = DATABASE() AND LOWER(table_name)=? AND LOWER(column_name)=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tabla.toLowerCase(Locale.ROOT));
            ps.setString(2, oszlop.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            return false;
        }
    }

    private static boolean vanMezo(ResultSet rs, String mezo) {
        try {
            rs.findColumn(mezo);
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
        /** Ismert minta kulcs, vagy null, ha az oszlop üres. */
        public String textura;
        /** Feltöltött anyagkép szélessége milliméterben. Null, ha nincs kép. */
        public Integer anyagSzelessegMm;
        /** Feltöltött anyagkép magassága milliméterben. Null, ha nincs kép. */
        public Integer anyagMagassagMm;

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
