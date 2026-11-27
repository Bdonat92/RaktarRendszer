package Arfigyelo;

import FoSzal.Mysql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Árfigyelő webshopok és a lekérdezett árak. A jelszavak a céges adatbázisban vannak,
 * a forráskódba nem kerülnek.
 */
public final class ArfigyeloTarolo {

    private final Mysql mysql;

    public ArfigyeloTarolo(Mysql mysql) {
        this.mysql = mysql;
    }

    public void ensureSchema() throws SQLException {
        String webshop = "CREATE TABLE IF NOT EXISTS arfigyelo_webshop ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "nev VARCHAR(120) NOT NULL, "
                + "alap_url VARCHAR(500) NOT NULL, "
                + "kereso_url VARCHAR(500) DEFAULT NULL, "
                + "bejelentkezes TINYINT NOT NULL DEFAULT 0, "
                + "login_url VARCHAR(500) DEFAULT NULL, "
                + "user_mezo VARCHAR(80) DEFAULT NULL, "
                + "jelszo_mezo VARCHAR(80) DEFAULT NULL, "
                + "felhasznalo VARCHAR(190) DEFAULT NULL, "
                + "jelszo VARCHAR(190) DEFAULT NULL, "
                + "aktiv TINYINT NOT NULL DEFAULT 1, "
                + "megjegyzes VARCHAR(255) DEFAULT NULL, "
                + "sorrend INT NOT NULL DEFAULT 0"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String ar = "CREATE TABLE IF NOT EXISTS arfigyelo_ar ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "termek_id INT NOT NULL, "
                + "webshop_id INT NOT NULL, "
                + "kereso VARCHAR(255) DEFAULT NULL, "
                + "termek_url VARCHAR(800) DEFAULT NULL, "
                + "bolt_termek_nev VARCHAR(255) DEFAULT NULL, "
                + "netto_ar DECIMAL(12,2) DEFAULT NULL, "
                + "lekerdezve DATETIME DEFAULT NULL, "
                + "allapot VARCHAR(40) DEFAULT NULL, "
                + "hiba VARCHAR(255) DEFAULT NULL, "
                + "UNIQUE KEY ux_arfigyelo_termek_shop (termek_id, webshop_id), "
                + "KEY ix_arfigyelo_shop (webshop_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = mysql.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(webshop);
            stmt.execute(ar);
        }
    }

    public List<Webshop> webshopok() throws SQLException {
        String sql = "SELECT id, nev, alap_url, kereso_url, bejelentkezes, login_url, user_mezo, jelszo_mezo, "
                + "felhasznalo, jelszo, aktiv, megjegyzes, sorrend "
                + "FROM arfigyelo_webshop ORDER BY sorrend, nev";
        List<Webshop> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(olvasWebshop(rs));
            }
        }
        return lista;
    }

    public int mentWebshop(Webshop shop, boolean jelszoCsere) throws SQLException {
        if (shop.id <= 0) {
            String sql = "INSERT INTO arfigyelo_webshop "
                    + "(nev, alap_url, kereso_url, bejelentkezes, login_url, user_mezo, jelszo_mezo, "
                    + "felhasznalo, jelszo, aktiv, megjegyzes, sorrend) "
                    + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
            try (Connection conn = mysql.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                toltWebshop(ps, shop, true);
                ps.setInt(12, kovetkezoSorrend(conn));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
            return 0;
        }
        String sql = "UPDATE arfigyelo_webshop SET nev=?, alap_url=?, kereso_url=?, bejelentkezes=?, "
                + "login_url=?, user_mezo=?, jelszo_mezo=?, felhasznalo=?, aktiv=?, megjegyzes=? "
                + (jelszoCsere ? ", jelszo=? " : "")
                + "WHERE id=?";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = toltWebshop(ps, shop, false);
            if (jelszoCsere) {
                ps.setString(i++, shop.jelszo);
            }
            ps.setInt(i, shop.id);
            ps.executeUpdate();
        }
        return shop.id;
    }

    public void torolWebshop(int id) throws SQLException {
        try (Connection conn = mysql.getConnection()) {
            try (PreparedStatement ar = conn.prepareStatement("DELETE FROM arfigyelo_ar WHERE webshop_id=?")) {
                ar.setInt(1, id);
                ar.executeUpdate();
            }
            try (PreparedStatement shop = conn.prepareStatement("DELETE FROM arfigyelo_webshop WHERE id=?")) {
                shop.setInt(1, id);
                shop.executeUpdate();
            }
        }
    }

    public List<TermekSor> termekek(int kategoriaId, String kereso) throws SQLException {
        boolean szuro = kategoriaId > 0;
        boolean nevSzuro = kereso != null && !kereso.isBlank();
        String sql = (szuro
                ? "WITH RECURSIVE subcategories AS ( "
                + "SELECT id FROM kategoriak WHERE id = ? "
                + "UNION ALL "
                + "SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id) "
                : "")
                + "SELECT t.id, t.nev, t.egyseg, IFNULL(k.nev, '') AS kategoria, "
                + "(SELECT MIN(ta.netto_ar) FROM termek_arak ta "
                + " WHERE ta.termekid = t.id AND ta.netto_ar > 0) AS sajat "
                + "FROM termekek t "
                + "LEFT JOIN kategoriak k ON k.id = t.kategoria "
                + "WHERE 1=1 "
                + (szuro ? "AND t.kategoria IN (SELECT id FROM subcategories) " : "")
                + (nevSzuro ? "AND t.nev LIKE ? " : "")
                + "ORDER BY kategoria, t.nev";
        List<TermekSor> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            if (szuro) {
                ps.setInt(i++, kategoriaId);
            }
            if (nevSzuro) {
                ps.setString(i, "%" + kereso.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TermekSor sor = new TermekSor();
                    sor.id = rs.getInt("id");
                    sor.nev = rs.getString("nev");
                    sor.egyseg = rs.getString("egyseg");
                    sor.kategoria = rs.getString("kategoria");
                    double sajat = rs.getDouble("sajat");
                    sor.sajatNetto = rs.wasNull() ? null : sajat;
                    lista.add(sor);
                }
            }
        }
        return lista;
    }

    public Map<String, ArSor> arak(Collection<Integer> termekIds) throws SQLException {
        Map<String, ArSor> map = new HashMap<>();
        if (termekIds == null || termekIds.isEmpty()) {
            return map;
        }
        List<Integer> ids = new ArrayList<>();
        for (Integer id : termekIds) {
            if (id != null && id > 0) {
                ids.add(id);
            }
        }
        final int chunk = 400;
        for (int start = 0; start < ids.size(); start += chunk) {
            int vege = Math.min(start + chunk, ids.size());
            StringBuilder jel = new StringBuilder();
            for (int i = start; i < vege; i++) {
                if (i > start) {
                    jel.append(',');
                }
                jel.append('?');
            }
            String sql = "SELECT termek_id, webshop_id, kereso, termek_url, bolt_termek_nev, netto_ar, "
                    + "allapot, hiba, lekerdezve FROM arfigyelo_ar WHERE termek_id IN (" + jel + ")";
            try (Connection conn = mysql.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                int p = 1;
                for (int i = start; i < vege; i++) {
                    ps.setInt(p++, ids.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ArSor sor = new ArSor();
                        sor.termekId = rs.getInt("termek_id");
                        sor.webshopId = rs.getInt("webshop_id");
                        sor.kereso = rs.getString("kereso");
                        sor.url = rs.getString("termek_url");
                        sor.boltNev = rs.getString("bolt_termek_nev");
                        double ar = rs.getDouble("netto_ar");
                        sor.netto = rs.wasNull() ? null : ar;
                        sor.allapot = rs.getString("allapot");
                        sor.hiba = rs.getString("hiba");
                        Timestamp ido = rs.getTimestamp("lekerdezve");
                        sor.lekerdezve = ido == null ? null : ido.toLocalDateTime().toString().replace('T', ' ');
                        map.put(kulcs(sor.termekId, sor.webshopId), sor);
                    }
                }
            }
        }
        return map;
    }

    public void mentAr(ArSor sor) throws SQLException {
        String sql = "INSERT INTO arfigyelo_ar "
                + "(termek_id, webshop_id, kereso, termek_url, bolt_termek_nev, netto_ar, lekerdezve, allapot, hiba) "
                + "VALUES (?,?,?,?,?,?,NOW(),?,?) "
                + "ON DUPLICATE KEY UPDATE kereso=VALUES(kereso), termek_url=VALUES(termek_url), "
                + "bolt_termek_nev=VALUES(bolt_termek_nev), netto_ar=VALUES(netto_ar), lekerdezve=NOW(), "
                + "allapot=VALUES(allapot), hiba=VALUES(hiba)";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sor.termekId);
            ps.setInt(2, sor.webshopId);
            ps.setString(3, uresNull(sor.kereso));
            ps.setString(4, uresNull(sor.url));
            ps.setString(5, uresNull(sor.boltNev));
            if (sor.netto == null) {
                ps.setNull(6, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(6, sor.netto);
            }
            ps.setString(7, uresNull(sor.allapot));
            ps.setString(8, rovid(sor.hiba, 255));
            ps.executeUpdate();
        }
    }

    public static String kulcs(int termekId, int webshopId) {
        return termekId + ":" + webshopId;
    }

    private static Webshop olvasWebshop(ResultSet rs) throws SQLException {
        Webshop shop = new Webshop();
        shop.id = rs.getInt("id");
        shop.nev = rs.getString("nev");
        shop.alapUrl = rs.getString("alap_url");
        shop.keresoUrl = rs.getString("kereso_url");
        shop.bejelentkezes = rs.getInt("bejelentkezes") != 0;
        shop.loginUrl = rs.getString("login_url");
        shop.userMezo = rs.getString("user_mezo");
        shop.jelszoMezo = rs.getString("jelszo_mezo");
        shop.felhasznalo = rs.getString("felhasznalo");
        shop.jelszo = rs.getString("jelszo");
        shop.aktiv = rs.getInt("aktiv") != 0;
        shop.megjegyzes = rs.getString("megjegyzes");
        shop.sorrend = rs.getInt("sorrend");
        return shop;
    }

    /** Beszúrásnál a jelszó is bekerül. Frissítésnél a hívó dönti el. */
    private static int toltWebshop(PreparedStatement ps, Webshop shop, boolean jelszoval) throws SQLException {
        int i = 1;
        ps.setString(i++, shop.nev.trim());
        ps.setString(i++, shop.alapUrl.trim());
        ps.setString(i++, uresNull(shop.keresoUrl));
        ps.setInt(i++, shop.bejelentkezes ? 1 : 0);
        ps.setString(i++, uresNull(shop.loginUrl));
        ps.setString(i++, uresNull(shop.userMezo));
        ps.setString(i++, uresNull(shop.jelszoMezo));
        ps.setString(i++, uresNull(shop.felhasznalo));
        if (jelszoval) {
            ps.setString(i++, uresNull(shop.jelszo));
        }
        ps.setInt(i++, shop.aktiv ? 1 : 0);
        ps.setString(i++, uresNull(shop.megjegyzes));
        return i;
    }

    private static int kovetkezoSorrend(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT IFNULL(MAX(sorrend), 0) + 1 FROM arfigyelo_webshop")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 1;
    }

    private static String uresNull(String ertek) {
        if (ertek == null) {
            return null;
        }
        String t = ertek.trim();
        return t.isEmpty() ? null : t;
    }

    private static String rovid(String ertek, int max) {
        String t = uresNull(ertek);
        if (t == null || t.length() <= max) {
            return t;
        }
        return t.substring(0, max);
    }

    public static final class Webshop {
        public int id;
        public String nev = "";
        public String alapUrl = "";
        public String keresoUrl = "";
        public boolean bejelentkezes;
        public String loginUrl = "";
        public String userMezo = "email";
        public String jelszoMezo = "password";
        public String felhasznalo = "";
        public String jelszo = "";
        public boolean aktiv = true;
        public String megjegyzes = "";
        public int sorrend;

        public String fejlec() {
            return bejelentkezes ? nev + " *" : nev;
        }
    }

    public static final class TermekSor {
        public int id;
        public String nev = "";
        public String egyseg = "";
        public String kategoria = "";
        public Double sajatNetto;
    }

    public static final class ArSor {
        public int termekId;
        public int webshopId;
        public String kereso;
        public String url;
        public String boltNev;
        public Double netto;
        public String allapot;
        public String hiba;
        public String lekerdezve;
    }
}
