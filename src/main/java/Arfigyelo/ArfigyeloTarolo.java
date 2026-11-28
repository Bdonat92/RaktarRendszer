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
                + "cikkszam VARCHAR(80) DEFAULT NULL, "
                + "belso_id VARCHAR(64) DEFAULT NULL, "
                + "bolt_cikkszam VARCHAR(190) DEFAULT NULL, "
                + "kiszereles VARCHAR(120) DEFAULT NULL, "
                + "jovahagyva TINYINT NOT NULL DEFAULT 0, "
                + "bolt_termek_nev VARCHAR(255) DEFAULT NULL, "
                + "netto_ar DECIMAL(12,2) DEFAULT NULL, "
                + "lekerdezve DATETIME DEFAULT NULL, "
                + "allapot VARCHAR(40) DEFAULT NULL, "
                + "hiba VARCHAR(255) DEFAULT NULL, "
                + "UNIQUE KEY ux_arfigyelo_termek_shop (termek_id, webshop_id), "
                + "KEY ix_arfigyelo_shop (webshop_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String csoport = "CREATE TABLE IF NOT EXISTS arfigyelo_csoport ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "nev VARCHAR(160) NOT NULL, "
                + "szulo_id INT DEFAULT NULL, "
                + "kategoria_id INT DEFAULT NULL, "
                + "sorrend INT NOT NULL DEFAULT 0"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = mysql.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(webshop);
            stmt.execute(ar);
            stmt.execute(csoport);
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN cikkszam VARCHAR(80) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN belso_id VARCHAR(64) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN bolt_cikkszam VARCHAR(190) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN kiszereles VARCHAR(120) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN jovahagyva TINYINT NOT NULL DEFAULT 0");
        }
    }

    /**
     * Üres figyelőlistán a katalógus „Gipszkarton anyagok” ágát veszi fel gyökérként.
     * A fa a kategoriak.fomappa élő hierarchiájából épül, ezért az almappák
     * (pl. Csavarok) és az új termékek automatikusan megjelennek.
     */
    public void ensureKezdoCsoport() throws SQLException {
        migracioLaposGipszFa();
        try (Connection conn = mysql.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM arfigyelo_csoport")) {
            if (rs.next() && rs.getInt(1) > 0) {
                nevekSzinkron();
                return;
            }
        }
        Kat gipsz = keresGipszGyoker();
        if (gipsz != null) {
            ujCsoport(gipsz.nev, null, gipsz.id);
        } else {
            ujCsoport("Gipszkarton anyagok", null, null);
        }
    }

    /**
     * A régi seed a Gipszkarton alá közvetlenül a csavar-leveleket tette,
     * a köztes Csavarok mappa nélkül. Ezt egy élő katalógus-gyökérre cseréli.
     */
    private void migracioLaposGipszFa() throws SQLException {
        List<Csoport> mind = csoportok();
        Kat gipsz = keresGipszGyoker();
        if (gipsz == null) {
            return;
        }
        for (Csoport csoport : mind) {
            if (csoport.szuloId != null) {
                continue;
            }
            String nev = csoport.nev == null ? "" : csoport.nev.toLowerCase(java.util.Locale.ROOT);
            boolean gipszNev = nev.contains("gipsz");
            boolean szintetikus = csoport.kategoriaId == null && gipszNev;
            boolean masKat = csoport.kategoriaId != null && csoport.kategoriaId != gipsz.id && gipszNev;
            if (!szintetikus && !masKat) {
                continue;
            }
            List<Integer> gyerekek = new ArrayList<>();
            gyujtCsoport(csoport.id, mind, gyerekek);
            try (Connection conn = mysql.getConnection();
                 PreparedStatement del = conn.prepareStatement("DELETE FROM arfigyelo_csoport WHERE id=?")) {
                for (int i = gyerekek.size() - 1; i >= 0; i--) {
                    int id = gyerekek.get(i);
                    if (id == csoport.id) {
                        continue;
                    }
                    del.setInt(1, id);
                    del.executeUpdate();
                }
            }
            try (Connection conn = mysql.getConnection();
                 PreparedStatement upd = conn.prepareStatement(
                         "UPDATE arfigyelo_csoport SET nev=?, kategoria_id=?, szulo_id=NULL WHERE id=?")) {
                upd.setString(1, gipsz.nev);
                upd.setInt(2, gipsz.id);
                upd.setInt(3, csoport.id);
                upd.executeUpdate();
            }
        }
        // A gipsz ág alá tartozó, külön figyelt levelek feleslegesek, ha a gyökér már figyelve van.
        mind = csoportok();
        boolean vanGipszGyoker = false;
        for (Csoport csoport : mind) {
            if (csoport.szuloId == null && csoport.kategoriaId != null && csoport.kategoriaId == gipsz.id) {
                vanGipszGyoker = true;
                break;
            }
        }
        if (!vanGipszGyoker) {
            return;
        }
        Map<Integer, Kat> byId = new HashMap<>();
        for (Kat kat : kategoriak()) {
            byId.put(kat.id, kat);
        }
        for (Csoport csoport : new ArrayList<>(csoportok())) {
            if (csoport.kategoriaId == null || csoport.kategoriaId == gipsz.id) {
                continue;
            }
            Kat kat = byId.get(csoport.kategoriaId);
            if (kat != null && gipszAg(kat, byId)) {
                torolCsoport(csoport.id);
            }
        }
    }

    private void nevekSzinkron() throws SQLException {
        Map<Integer, Kat> byId = new HashMap<>();
        for (Kat kat : kategoriak()) {
            byId.put(kat.id, kat);
        }
        for (Csoport csoport : csoportok()) {
            if (csoport.kategoriaId == null) {
                continue;
            }
            Kat kat = byId.get(csoport.kategoriaId);
            if (kat == null || kat.nev == null || kat.nev.equals(csoport.nev)) {
                continue;
            }
            try (Connection conn = mysql.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE arfigyelo_csoport SET nev=? WHERE id=?")) {
                ps.setString(1, kat.nev);
                ps.setInt(2, csoport.id);
                ps.executeUpdate();
            }
        }
    }

    private Kat keresGipszGyoker() throws SQLException {
        List<Kat> kategoriak = kategoriak();
        Map<Integer, Kat> byId = new HashMap<>();
        for (Kat kat : kategoriak) {
            byId.put(kat.id, kat);
        }
        Kat jelolt = null;
        for (Kat kat : kategoriak) {
            String nev = kat.nev == null ? "" : kat.nev.toLowerCase(java.util.Locale.ROOT);
            if (!nev.contains("gipsz")) {
                continue;
            }
            if (!gipszAg(kat, byId)) {
                continue;
            }
            // A legfelső gipsz nevű mappa a katalógusban.
            Kat szulo = byId.get(kat.szulo);
            String szuloNev = szulo == null || szulo.nev == null
                    ? "" : szulo.nev.toLowerCase(java.util.Locale.ROOT);
            if (szulo == null || kat.szulo <= 0 || !szuloNev.contains("gipsz")) {
                if (jelolt == null || kat.pozicio < jelolt.pozicio) {
                    jelolt = kat;
                }
            }
        }
        return jelolt;
    }

    /** Igaz, ha a kategória már figyelt gyökér, vagy egy figyelt gyökér élő leszármazottja. */
    public boolean kategoriaMarFigyelt(int kategoriaId) throws SQLException {
        if (kategoriaId <= 0) {
            return false;
        }
        if (csoportLetezikKategoria(kategoriaId)) {
            return true;
        }
        Map<Integer, Kat> byId = new HashMap<>();
        for (Kat kat : kategoriak()) {
            byId.put(kat.id, kat);
        }
        List<Integer> figyeltGyokerKat = new ArrayList<>();
        for (Csoport csoport : csoportok()) {
            if (csoport.szuloId == null && csoport.kategoriaId != null && csoport.kategoriaId > 0) {
                figyeltGyokerKat.add(csoport.kategoriaId);
            }
        }
        int aktualis = kategoriaId;
        for (int guard = 0; aktualis > 0 && guard < 40; guard++) {
            if (figyeltGyokerKat.contains(aktualis)) {
                return true;
            }
            Kat kat = byId.get(aktualis);
            if (kat == null) {
                return false;
            }
            aktualis = kat.szulo;
        }
        return false;
    }

    public List<KatalogusKat> katalogusKategoriak() throws SQLException {
        List<KatalogusKat> lista = new ArrayList<>();
        for (Kat kat : kategoriak()) {
            KatalogusKat sor = new KatalogusKat();
            sor.id = kat.id;
            sor.nev = kat.nev;
            sor.fomappa = kat.szulo;
            sor.pozicio = kat.pozicio;
            lista.add(sor);
        }
        return lista;
    }

    public List<Csoport> csoportok() throws SQLException {
        String sql = "SELECT id, nev, szulo_id, kategoria_id, sorrend FROM arfigyelo_csoport ORDER BY sorrend, nev";
        List<Csoport> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Csoport csoport = new Csoport();
                csoport.id = rs.getInt("id");
                csoport.nev = rs.getString("nev");
                int szulo = rs.getInt("szulo_id");
                csoport.szuloId = rs.wasNull() ? null : szulo;
                int kat = rs.getInt("kategoria_id");
                csoport.kategoriaId = rs.wasNull() ? null : kat;
                csoport.sorrend = rs.getInt("sorrend");
                lista.add(csoport);
            }
        }
        return lista;
    }

    public int ujCsoport(String nev, Integer szuloId, Integer kategoriaId) throws SQLException {
        int sorrend = 1;
        try (Connection conn = mysql.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT IFNULL(MAX(sorrend), 0) + 1 FROM arfigyelo_csoport")) {
            if (rs.next()) {
                sorrend = rs.getInt(1);
            }
        }
        String sql = "INSERT INTO arfigyelo_csoport (nev, szulo_id, kategoria_id, sorrend) VALUES (?,?,?,?)";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nev);
            if (szuloId == null) {
                ps.setNull(2, java.sql.Types.INTEGER);
            } else {
                ps.setInt(2, szuloId);
            }
            if (kategoriaId == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, kategoriaId);
            }
            ps.setInt(4, sorrend);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return 0;
    }

    public void torolCsoport(int id) throws SQLException {
        List<Csoport> mind = csoportok();
        List<Integer> torlendo = new ArrayList<>();
        gyujtCsoport(id, mind, torlendo);
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM arfigyelo_csoport WHERE id=?")) {
            for (int i = torlendo.size() - 1; i >= 0; i--) {
                ps.setInt(1, torlendo.get(i));
                ps.executeUpdate();
            }
        }
    }

    public boolean csoportLetezikKategoria(int kategoriaId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM arfigyelo_csoport WHERE kategoria_id=?";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, kategoriaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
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

    public List<TermekSor> termekek(Collection<Integer> kategoriaIds, String kereso) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        if (kategoriaIds != null) {
            for (Integer id : kategoriaIds) {
                if (id != null && id > 0) {
                    ids.add(id);
                }
            }
        }
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        boolean nevSzuro = kereso != null && !kereso.isBlank();
        StringBuilder jel = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                jel.append(',');
            }
            jel.append('?');
        }
        String sql = "WITH RECURSIVE subcategories AS ( "
                + "SELECT id FROM kategoriak WHERE id IN (" + jel + ") "
                + "UNION ALL "
                + "SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id) "
                + "SELECT t.id, t.nev, t.egyseg, IFNULL(k.nev, '') AS kategoria, "
                + "(SELECT MIN(ta.netto_ar) FROM termek_arak ta "
                + " WHERE ta.termekid = t.id AND ta.netto_ar > 0) AS sajat "
                + "FROM termekek t "
                + "LEFT JOIN kategoriak k ON k.id = t.kategoria "
                + "WHERE t.kategoria IN (SELECT id FROM subcategories) "
                + (nevSzuro ? "AND t.nev LIKE ? " : "")
                + "ORDER BY kategoria, t.nev";
        List<TermekSor> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            for (Integer id : ids) {
                ps.setInt(i++, id);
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
            String sql = "SELECT termek_id, webshop_id, kereso, termek_url, cikkszam, belso_id, bolt_cikkszam, "
                    + "kiszereles, jovahagyva, bolt_termek_nev, netto_ar, allapot, hiba, lekerdezve "
                    + "FROM arfigyelo_ar WHERE termek_id IN (" + jel + ")";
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
                        sor.cikkszam = rs.getString("cikkszam");
                        sor.belsoId = rs.getString("belso_id");
                        sor.boltCikkszam = rs.getString("bolt_cikkszam");
                        sor.kiszereles = rs.getString("kiszereles");
                        sor.jovahagyva = rs.getInt("jovahagyva") != 0;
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
                + "(termek_id, webshop_id, kereso, termek_url, cikkszam, belso_id, bolt_cikkszam, kiszereles, jovahagyva, "
                + "bolt_termek_nev, netto_ar, lekerdezve, allapot, hiba) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,NOW(),?,?) "
                + "ON DUPLICATE KEY UPDATE kereso=VALUES(kereso), termek_url=VALUES(termek_url), "
                + "cikkszam=VALUES(cikkszam), belso_id=VALUES(belso_id), bolt_cikkszam=VALUES(bolt_cikkszam), "
                + "kiszereles=VALUES(kiszereles), jovahagyva=VALUES(jovahagyva), bolt_termek_nev=VALUES(bolt_termek_nev), "
                + "netto_ar=VALUES(netto_ar), lekerdezve=NOW(), allapot=VALUES(allapot), hiba=VALUES(hiba)";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sor.termekId);
            ps.setInt(2, sor.webshopId);
            ps.setString(3, uresNull(sor.kereso));
            ps.setString(4, uresNull(sor.url));
            ps.setString(5, uresNull(sor.cikkszam));
            ps.setString(6, uresNull(sor.belsoId));
            ps.setString(7, uresNull(sor.boltCikkszam));
            ps.setString(8, uresNull(sor.kiszereles));
            ps.setInt(9, sor.jovahagyva ? 1 : 0);
            ps.setString(10, uresNull(sor.boltNev));
            if (sor.netto == null) {
                ps.setNull(11, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(11, sor.netto);
            }
            ps.setString(12, uresNull(sor.allapot));
            ps.setString(13, rovid(sor.hiba, 255));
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

    private static void oszlop(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (SQLException marLetezik) {
        }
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

    private List<Kat> kategoriak() throws SQLException {
        List<Kat> lista = new ArrayList<>();
        String sql = "SELECT id, nev, fomappa, IFNULL(pozicio, 0) AS pozicio FROM kategoriak ORDER BY pozicio, nev";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Kat kat = new Kat();
                kat.id = rs.getInt("id");
                kat.nev = rs.getString("nev");
                kat.szulo = rs.getInt("fomappa");
                kat.pozicio = rs.getInt("pozicio");
                lista.add(kat);
            }
        }
        return lista;
    }

    private static boolean gipszAg(Kat kat, Map<Integer, Kat> byId) {
        int id = kat.id;
        for (int guard = 0; id > 0 && guard < 30; guard++) {
            Kat aktualis = byId.get(id);
            if (aktualis == null) {
                return false;
            }
            String nev = aktualis.nev == null ? "" : aktualis.nev.toLowerCase(java.util.Locale.ROOT);
            if (nev.contains("gipsz")) {
                return true;
            }
            id = aktualis.szulo;
        }
        return false;
    }

    private static void gyujtCsoport(int id, List<Csoport> mind, List<Integer> cel) {
        cel.add(id);
        for (Csoport csoport : mind) {
            if (csoport.szuloId != null && csoport.szuloId == id) {
                gyujtCsoport(csoport.id, mind, cel);
            }
        }
    }

    private static final class Kat {
        int id;
        String nev;
        int szulo;
        int pozicio;
    }

    public static final class KatalogusKat {
        public int id;
        public String nev = "";
        public int fomappa;
        public int pozicio;
    }

    public static final class Csoport {
        public int id;
        public String nev = "";
        public Integer szuloId;
        public Integer kategoriaId;
        public int sorrend;
        /** A figyelőlista gyökér sorának azonosítója (elvételhez). */
        public int figyeltId;
        /** Élő katalógus-almappa, nem külön mentett figyelőlista-sor. */
        public boolean eloLeszarmazott;

        @Override
        public String toString() {
            return nev;
        }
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
        public String cikkszam;
        public String belsoId;
        public String boltCikkszam;
        public String kiszereles;
        public boolean jovahagyva;
        public String boltNev;
        public Double netto;
        public String allapot;
        public String hiba;
        public String lekerdezve;
    }
}
