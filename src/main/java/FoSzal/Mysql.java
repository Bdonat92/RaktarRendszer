package FoSzal;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.SimpleTimeZone;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class Mysql {

    private HikariDataSource dataSource;
    /** A pool létrehozásának hibája, ha az induláskor nem jött létre kapcsolat. */
    private Throwable kapcsolatHiba;
    private KezeloFelulet FoAblak;
    private static final Logger logger = Logger.getLogger(KepernyoZar.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }

    // Adatbázis konfiguráció. Az indítás előtti ellenőrzés ugyanezeket olvassa.
    static final String DB_HOST = "borota-k.hu";
    static final int DB_PORT = 3306;
    static final String DB_SCHEMA = "borotakh_vallalat";
    static final String DB_USER = "borotakh_root";
    static final String DB_JELSZO = "Borota12";
    static final String DB_JELSZO_EDGAR = "borota";
    static final String DB_DRIVER = "com.mysql.cj.jdbc.Driver";

    private String Hoszt = inditasiJdbcUrl();
    private String Driver = DB_DRIVER;
    private String MysqlNev = DB_USER;
    private String MysqlJelszo = inditasiJelszo();
    /*private String Hoszt = "jdbc:mysql://localhost:3306/vallalat";
    private String Driver = "com.mysql.jdbc.Driver";
    private String MysqlNev = "admin";
    private String MysqlJelszo = "Borota12";*/

    static String inditasiJdbcUrl() {
        return "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_SCHEMA
                + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8&connectTimeout=8000";
    }

    static String inditasiJelszo() {
        if ("Edgar".equals(System.getProperty("user.name"))) {
            return DB_JELSZO_EDGAR;
        }
        return DB_JELSZO;
    }
    
    // Konstruktor
    public Mysql(KezeloFelulet ablak) {
        FoAblak = ablak;
        
        try {
            HikariConfig config = new HikariConfig();
            // autoReconnect nem szükséges, a pool kezeli az újrakapcsolást
            config.setJdbcUrl(Hoszt);
            config.setDriverClassName(Driver);
            config.setUsername(MysqlNev);
            config.setPassword(MysqlJelszo);
            // Egyéb pool-beállítások
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            config.setMaximumPoolSize(20);
            config.setMinimumIdle(5);
            config.setIdleTimeout(300000);
            config.setMaxLifetime(1800000);
            dataSource = new HikariDataSource(config);
            ensureMunkaArchivOszlop();
        } catch (Exception ex) {
            kapcsolatHiba = ex;
            logger.log(Level.SEVERE, "Hiba a connection pool inicializálása során", ex);
        }
    }

    /** Igaz, ha a Hikari pool létrejött és még nincs lezárva. */
    public boolean kapcsolatElerheto() {
        return dataSource != null && !dataSource.isClosed();
    }

    /** A pool indulási hibája, vagy null, ha a pool létrejött. */
    public Throwable kapcsolatHiba() {
        return kapcsolatHiba;
    }

    /** Az indulás megszakad, a főablak és a képernyőzár nem nyílik meg. */
    static final class InditasiHiba extends RuntimeException {
        InditasiHiba(Throwable ok) {
            super(ok);
        }
    }

    /**
     * A visszaállításhoz megjegyzi a fázist, ami az archiválás előtt volt.
     * Üresen marad, ha a munka még nem volt archív, vagy a tömeges archiválás előtt nem volt állapota.
     */
    public void ensureMunkaArchivOszlop() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE munkak ADD COLUMN fazis_archivalas_elott VARCHAR(8) NULL");
        } catch (SQLException ignore) {
        }
    }

    // Segédfüggvény: kapcsolat beszerzése
    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("Nincs adatbázis-kapcsolat (" + DB_HOST + ":" + DB_PORT
                    + ", séma: " + DB_SCHEMA + ", felhasználó: " + DB_USER + ").");
        }
        return dataSource.getConnection();
    }

    // Példa: paraméterezett executeUpdate segédmetódus
    private int executeUpdate(String sql, Object... params) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        }
    }

    // Az alábbi metódusokban a kimenetek nem változnak, de a connection pool, tranzakció, paraméterezett lekérdezések és jobb logolás kerültek alkalmazásra.

    public void AdatAtir(String Tabla, String Mezo, String UjErtek, String feltetel) {
        // Mivel a táblanév és oszlopnév dinamikus, itt nem tudunk PreparedStatement‑et használni azokra,
        // de az értékre igen.
        String query = "UPDATE " + Tabla + " SET " + Mezo + "=? " + feltetel;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            if (UjErtek == null) {
                // A második paraméternél a megfelelő SQL típust kell megadni (például VARCHAR)
                ps.setNull(1, java.sql.Types.VARCHAR);
            } else {
                ps.setString(1, UjErtek);
            }
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "AdatAtir hiba", ex);
        }
    }

    /** Rajzelem láthatóság tömeges frissítése (egy kapcsolat, IN lista darabokban). */
    public void rajzelemMegjelenitTomeges(Collection<Integer> elemIds, int megjelenit) {
        if (elemIds == null || elemIds.isEmpty()) {
            return;
        }
        List<Integer> lista = new ArrayList<>();
        for (Integer id : elemIds) {
            if (id != null && id > 0) {
                lista.add(id);
            }
        }
        if (lista.isEmpty()) {
            return;
        }
        final int ertek = megjelenit != 0 ? 1 : 0;
        final int chunk = 250;
        try (Connection conn = getConnection()) {
            for (int start = 0; start < lista.size(); start += chunk) {
                int vege = Math.min(start + chunk, lista.size());
                StringBuilder in = new StringBuilder();
                for (int i = start; i < vege; i++) {
                    if (in.length() > 0) {
                        in.append(',');
                    }
                    in.append(lista.get(i));
                }
                String sql = "UPDATE rajzelem SET megjelenit=? WHERE id IN (" + in + ")";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, ertek);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "rajzelemMegjelenitTomeges hiba", ex);
        }
    }


    public void AdatTorol(String Tabla, String feltetel) {
        String query = "DELETE FROM " + Tabla + " " + feltetel;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(query);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "AdatTorol hiba", ex);
        }
    }

    public void UjKategoria(String nev, String pozicio, String FoKat) {
        try {
            int poz = 0;
            int valasztot = Funkciok.SzovegSzamma(pozicio);
            if (LekerSzam("kategoriak") < valasztot && LekerSzam("kategoriak") != 0) {
                poz = Funkciok.SzovegSzamma(Leker("kategoriak", "pozicio", "ORDER BY pozicio DESC Limit 0,1")) + 2000;
            } else if (LekerSzam("kategoriak") == 0) {
                poz = 2000;
            } else if (valasztot == 1) {
                poz = (int) Math.floor(Funkciok.SzovegSzamma(Leker("kategoriak", "pozicio", "ORDER BY pozicio ASC Limit 0,1")) / 2);
            } else {
                int elso = (int) Math.floor(Funkciok.SzovegSzamma(Leker("kategoriak", "pozicio", "ORDER BY pozicio ASC Limit " + (valasztot - 1) + ",1")));
                System.out.print(elso);
                int masodik = (int) Math.floor(Funkciok.SzovegSzamma(Leker("kategoriak", "pozicio", "ORDER BY pozicio ASC Limit " + (valasztot - 2) + ",1")));
                int kulonbseg = elso - masodik;
                poz = masodik + (kulonbseg / 2);
            }
            String sql = "INSERT INTO kategoriak(nev,pozicio,fomappa) VALUES(?, ?, ?)";
            executeUpdate(sql, nev, poz, FoKat);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjKategoria hiba", ex);
        }
    }

    public void UjEszkozKategoria(String nev, String pozicio) {
        try {
            int poz = 0;
            int valasztot = Funkciok.SzovegSzamma(pozicio);
            int eszkozkategoriakszama = LekerSzam("eszkozkategoriak");
            if (eszkozkategoriakszama < valasztot && eszkozkategoriakszama != 0) {
                poz = Funkciok.SzovegSzamma(Leker("eszkozkategoriak", "pozicio", "ORDER BY pozicio DESC Limit 0,1")) + 2000;
            } else if (eszkozkategoriakszama == 0) {
                poz = 2000;
            } else if (valasztot == 1) {
                poz = (int) Math.floor(Funkciok.SzovegSzamma(Leker("eszkozkategoriak", "pozicio", "ORDER BY pozicio ASC Limit 0,1")) / 2);
            } else {
                int elso = (int) Math.floor(Funkciok.SzovegSzamma(Leker("eszkozkategoriak", "pozicio", "ORDER BY pozicio ASC Limit " + (valasztot - 1) + ",1")));
                System.out.print(elso);
                int masodik = (int) Math.floor(Funkciok.SzovegSzamma(Leker("eszkozkategoriak", "pozicio", "ORDER BY pozicio ASC Limit " + (valasztot - 2) + ",1")));
                int kulonbseg = elso - masodik;
                poz = masodik + (kulonbseg / 2);
            }
            String sql = "INSERT INTO eszkozkategoriak(nev,pozicio) VALUES(?, ?)";
            executeUpdate(sql, nev, poz);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjEszkozKategoria hiba", ex);
        }
    }

    public boolean EszkozKategoriaAtnevez(String kategoriaId, String regiNev, String ujNev) {
        String updateKategoria = "UPDATE eszkozkategoriak SET nev=? WHERE id=?";
        String updateEszkozok = "UPDATE eszkozok SET kategoria=? WHERE kategoria=?";
        try (Connection conn = getConnection()) {
            boolean eredetiAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateKategoria)) {
                    ps.setString(1, ujNev);
                    ps.setString(2, kategoriaId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(updateEszkozok)) {
                    ps.setString(1, ujNev);
                    ps.setString(2, regiNev);
                    ps.executeUpdate();
                }
                conn.commit();
                conn.setAutoCommit(eredetiAutoCommit);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                conn.setAutoCommit(eredetiAutoCommit);
                logger.log(Level.SEVERE, "EszkozKategoriaAtnevez hiba", ex);
                return false;
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "EszkozKategoriaAtnevez hiba", ex);
            return false;
        }
    }

    public void HozzaferesBeir(String email, String fajlid, String fajlnev, String munka, String megmarado) {
        String sql = "INSERT INTO hozzaferesek(email,fajlid,fajlnev,munka,megmarado) VALUES(?, ?, ?, ?, ?)";
        try {
            executeUpdate(sql, email, fajlid, fajlnev, munka, megmarado);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "HozzaferesBeir hiba", ex);
        }
    }

    public int UjAlaprajzElem(String rajzid, String tipus, String nev, String ertek,
                              String x, String y, String x2, String y2, String mappa, Double Bm, String szin) {
        int generatedId = -1;
        String sql = "INSERT INTO rajzelem(rajzid, tipus, nev, ertek, x1, y1, x2, y2, mappa, belmagassag, szin) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        if (x.isEmpty()) { x = "0"; }
        if (y.isEmpty()) { y = "0"; }
        if (x2.isEmpty()) { x2 = "0"; }
        if (y2.isEmpty()) { y2 = "0"; }
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, rajzid);
            ps.setString(2, tipus);
            ps.setString(3, nev);
            ps.setString(4, ertek);
            ps.setString(5, x);
            ps.setString(6, y);
            ps.setString(7, x2);
            ps.setString(8, y2);
            ps.setString(9, mappa);
            ps.setString(10, Bm.toString());
            ps.setString(11, szin);
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                        System.out.print("Visszatérő id: " + generatedId + "\r\n");
                    }
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjAlaprajzElem hiba", ex);
        }
        return generatedId;
    }

    public void UjAlaprajz(String munkaid, String tipus, String alaprajz) {
        String sql = "INSERT INTO rajzok(munkaid, tipus, fajl_nev) VALUES(?, ?, ?)";
        try {
            executeUpdate(sql, munkaid, tipus, alaprajz);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjAlaprajz hiba", ex);
        }
    }

    /** Falnézet sor: {@code rajzok} – szemlelet_tipus=FALNEZET, hivatkozás alaprajzra és fal elemre. */
    public int UjFalNezetRajz(int alaprajzId, int falElemId, double falHosszCm, double falMagassagCm) {
        ensureRajzFalNezetSchema();
        String sql = "INSERT INTO rajzok(munkaid, tipus, fajl_nev, marany, nagyitas, beall_nagyitas, ikon_meret, "
                + "szemlelet_tipus, alaprajz_id, fal_elem_id, fal_hossz_cm, fal_magassag_cm) "
                + "SELECT munkaid, tipus, CONCAT('fal_', ?), marany, nagyitas, beall_nagyitas, ikon_meret, "
                + "'FALNEZET', ?, ?, ?, ? FROM rajzok WHERE id=? LIMIT 1";
        int generatedId = -1;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, falElemId);
            ps.setInt(2, alaprajzId);
            ps.setInt(3, falElemId);
            ps.setDouble(4, falHosszCm);
            ps.setDouble(5, falMagassagCm);
            ps.setInt(6, alaprajzId);
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjFalNezetRajz hiba", ex);
        }
        return generatedId;
    }

    /** {@code rajzok} falnézet / szemlélet oszlopok – idempotens ALTER (mint API ensure_schema). */
    public void ensureRajzFalNezetSchema() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN szemlelet_tipus VARCHAR(20) NOT NULL DEFAULT 'ALAPRAJZ'");
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN alaprajz_id INT DEFAULT NULL");
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN fal_elem_id INT DEFAULT NULL");
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN fal_magassag_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN fal_hossz_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureRajzFalNezetSchema", ex);
        }
    }

    private void ensureRajzFalNezetColumn(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (SQLException ignore) {
        }
    }

    private static final java.util.concurrent.atomic.AtomicBoolean RAJZ_ELEM_KAPCSOLAT_SCHEMA_DONE =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    public void ensureRajzElemKapcsolatSchema() {
        // A séma elég egyszer per folyamat – ne fusson 7 DDL round-trip minden ikon lerakáskor (EDT lassulás).
        if (RAJZ_ELEM_KAPCSOLAT_SCHEMA_DONE.get()) {
            return;
        }
        String sql = "CREATE TABLE IF NOT EXISTS rajz_elem_kapcsolat ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "alaprajz_id INT NOT NULL, "
                + "fal_nezet_rajz_id INT NOT NULL, "
                + "fal_elem_id INT NOT NULL, "
                + "fal_nezet_elem_id INT NOT NULL, "
                + "pozicio_along_fal_cm DECIMAL(10,2) NOT NULL DEFAULT 0, "
                + "magassag_cm DECIMAL(10,2) NOT NULL DEFAULT 0, "
                + "fuggoleges_hossz_cm DECIMAL(10,2) DEFAULT NULL, "
                + "elem_tipus INT NOT NULL DEFAULT 0, "
                + "elem_nev VARCHAR(255) DEFAULT NULL, "
                + "UNIQUE KEY ux_kapcs_fal_nezet_elem (fal_nezet_elem_id), "
                + "KEY ix_kapcs_alaprajz (alaprajz_id), "
                + "KEY ix_kapcs_fal_elem (fal_elem_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            ensureRajzElemKapcsolatColumn(stmt, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN pozicio_oldal VARCHAR(4) DEFAULT 'BAL'");
            ensureRajzElemKapcsolatColumn(stmt, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN pozicio_perem_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
            ensureRajzElemKapcsolatColumn(stmt, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN magassag_padlo_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
            ensureRajzElemKapcsolatColumn(stmt, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN meret_felirat VARCHAR(64) DEFAULT NULL");
            ensureRajzElemKapcsolatColumn(stmt, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN alaprajz_meroleges_offset_px DECIMAL(10,2) DEFAULT NULL");
            ensureRajzElemKapcsolatColumn(stmt, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN alaprajz_jelolo_meret_px INT DEFAULT NULL");
            RAJZ_ELEM_KAPCSOLAT_SCHEMA_DONE.set(true);
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureRajzElemKapcsolatSchema", ex);
        }
    }

    private void ensureRajzElemKapcsolatColumn(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (SQLException ignore) {
        }
    }

    private static final java.util.concurrent.atomic.AtomicBoolean SZERELVENY_KERET_SEED_DONE =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /**
     * Alap 1–5-ös szerelvénykeret eszközök és hozzájuk tartozó termékek (anyagkalkulációhoz).
     */
    public void ensureSzerelvenyKeretSeed() {
        if (SZERELVENY_KERET_SEED_DONE.get()) {
            return;
        }
        final String katNev = "Villanyszerelés / Szerelvénykeretek";
        final String escKatNev = katNev.replace("'", "''");
        if (LekerSzam("eszkozkategoriak", "WHERE nev='" + escKatNev + "'") == 0) {
            UjEszkozKategoria(katNev, "1");
        }
        if (LekerSzam("kategoriak", "WHERE nev='Szerelvénykeretek'") == 0
                && LekerSzam("kategoriak", "WHERE nev='" + escKatNev + "'") == 0) {
            UjKategoria("Szerelvénykeretek", "1", "0");
        }
        String termekKatId = Leker("kategoriak", "id", "WHERE nev='Szerelvénykeretek'");
        if (termekKatId == null || termekKatId.isBlank()) {
            termekKatId = Leker("kategoriak", "id", "WHERE nev='" + escKatNev + "'");
        }
        if (termekKatId == null || termekKatId.isBlank()) {
            termekKatId = "0";
        }
        boolean mindKomplett = true;
        for (int i = 1; i <= 5; i++) {
            String eszkozNev = i + "-es szerelvénykeret";
            String escNev = eszkozNev.replace("'", "''");
            long eszkozId;
            if (LekerSzam("eszkozok", "WHERE nev='" + escNev + "'") == 0) {
                eszkozId = UjEszkoz(eszkozNev, katNev, "Ikon", "");
            } else {
                eszkozId = Funkciok.SzovegSzamma(Leker("eszkozok", "id", "WHERE nev='" + escNev + "'"));
            }
            if (eszkozId <= 0) {
                mindKomplett = false;
                continue;
            }
            long termekId;
            if (LekerSzam("termekek", "WHERE nev='" + escNev + "'") == 0) {
                termekId = UjTermek(eszkozNev, termekKatId, "db", "db", "1", "0");
            } else {
                termekId = Funkciok.SzovegSzamma(Leker("termekek", "id", "WHERE nev='" + escNev + "'"));
            }
            if (termekId <= 0) {
                mindKomplett = false;
                continue;
            }
            if (LekerSzam("eszkoz_termekek", "WHERE eszkoz_id='" + eszkozId + "' AND termek_id='" + termekId + "'") == 0) {
                UjEszkozTermek(String.valueOf(eszkozId), String.valueOf(termekId), "1");
            }
        }
        if (mindKomplett) {
            SZERELVENY_KERET_SEED_DONE.set(true);
        }
    }

    public void upsertRajzElemKapcsolat(int alaprajzId, int falNezetRajzId, int falElemId, int falNezetElemId,
            double pozicioAlongFalCm, double magassagPadloCm, String pozicioOldal, double pozicioPeremCm,
            Double fuggolegesHosszCm, int elemTipus, String elemNev, String meretFelirat) {
        ensureRajzElemKapcsolatSchema();
        String sql = "INSERT INTO rajz_elem_kapcsolat (alaprajz_id, fal_nezet_rajz_id, fal_elem_id, fal_nezet_elem_id, "
                + "pozicio_along_fal_cm, magassag_cm, magassag_padlo_cm, pozicio_oldal, pozicio_perem_cm, "
                + "fuggoleges_hossz_cm, elem_tipus, elem_nev, meret_felirat) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE alaprajz_id=VALUES(alaprajz_id), fal_nezet_rajz_id=VALUES(fal_nezet_rajz_id), "
                + "fal_elem_id=VALUES(fal_elem_id), pozicio_along_fal_cm=VALUES(pozicio_along_fal_cm), "
                + "magassag_cm=VALUES(magassag_padlo_cm), magassag_padlo_cm=VALUES(magassag_padlo_cm), "
                + "pozicio_oldal=VALUES(pozicio_oldal), pozicio_perem_cm=VALUES(pozicio_perem_cm), "
                + "fuggoleges_hossz_cm=VALUES(fuggoleges_hossz_cm), elem_tipus=VALUES(elem_tipus), "
                + "elem_nev=VALUES(elem_nev), meret_felirat=VALUES(meret_felirat)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alaprajzId);
            ps.setInt(2, falNezetRajzId);
            ps.setInt(3, falElemId);
            ps.setInt(4, falNezetElemId);
            ps.setDouble(5, pozicioAlongFalCm);
            ps.setDouble(6, magassagPadloCm);
            ps.setDouble(7, magassagPadloCm);
            ps.setString(8, pozicioOldal == null || pozicioOldal.isEmpty() ? "BAL" : pozicioOldal);
            ps.setDouble(9, pozicioPeremCm);
            if (fuggolegesHosszCm != null && fuggolegesHosszCm > 0.0) {
                ps.setDouble(10, fuggolegesHosszCm);
            } else {
                ps.setNull(10, java.sql.Types.DECIMAL);
            }
            ps.setInt(11, elemTipus);
            ps.setString(12, elemNev == null ? "" : elemNev);
            ps.setString(13, meretFelirat == null ? "" : meretFelirat);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "upsertRajzElemKapcsolat hiba", ex);
        }
    }

    public void deleteRajzElemKapcsolatByFalNezetElem(int falNezetElemId) {
        if (falNezetElemId <= 0) {
            return;
        }
        try {
            executeUpdate("DELETE FROM rajz_elem_kapcsolat WHERE fal_nezet_elem_id=?", falNezetElemId);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "deleteRajzElemKapcsolatByFalNezetElem hiba", ex);
        }
    }

    public void updateRajzElemKapcsolatAlaprajzJelolo(int falNezetElemId, String pozicioOldal,
            double merolegesOffsetPx, Integer jeloloMeretPx) {
        if (falNezetElemId <= 0) {
            return;
        }
        ensureRajzElemKapcsolatSchema();
        String sql = "UPDATE rajz_elem_kapcsolat SET pozicio_oldal=?, alaprajz_meroleges_offset_px=?, alaprajz_jelolo_meret_px=? "
                + "WHERE fal_nezet_elem_id=?";
        String oldal = pozicioOldal == null || pozicioOldal.isBlank() ? "BAL" : pozicioOldal.trim();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, oldal);
            ps.setDouble(2, merolegesOffsetPx);
            if (jeloloMeretPx != null && jeloloMeretPx > 0) {
                ps.setInt(3, jeloloMeretPx);
            } else {
                ps.setNull(3, java.sql.Types.INTEGER);
            }
            ps.setInt(4, falNezetElemId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "updateRajzElemKapcsolatAlaprajzJelolo hiba", ex);
        }
    }

    // ==================== Villamos szekrény (lakáselosztó) ====================

    private static final java.util.concurrent.atomic.AtomicBoolean SZEKRENY_ESZKOZ_SEED_DONE =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** Idempotens szekrény-oszlopok a {@code rajzok} táblán (a falnézet sémára építve). */
    public void ensureRajzSzekrenySchema() {
        ensureRajzFalNezetSchema();
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN szekreny_sor INT NOT NULL DEFAULT 0");
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN szekreny_modul_per_sor INT NOT NULL DEFAULT 0");
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE rajzok ADD COLUMN szekreny_elem_id INT DEFAULT NULL");
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureRajzSzekrenySchema", ex);
        }
    }

    /** Új szekrény-nézet {@code rajzok} sor – szemlelet_tipus=SZEKRENY, hivatkozás alaprajzra és szekrény-ikonra. */
    public int UjSzekrenyRajz(int alaprajzId, int szekrenyElemId, int sor, int modulPerSor) {
        ensureRajzSzekrenySchema();
        String sql = "INSERT INTO rajzok(munkaid, tipus, fajl_nev, marany, nagyitas, beall_nagyitas, ikon_meret, "
                + "szemlelet_tipus, alaprajz_id, fal_elem_id, szekreny_elem_id, szekreny_sor, szekreny_modul_per_sor) "
                + "SELECT munkaid, tipus, CONCAT('szekreny_', ?), marany, nagyitas, beall_nagyitas, ikon_meret, "
                + "'SZEKRENY', ?, ?, ?, ?, ? FROM rajzok WHERE id=? LIMIT 1";
        int generatedId = -1;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, szekrenyElemId);
            ps.setInt(2, alaprajzId);
            ps.setInt(3, szekrenyElemId);
            ps.setInt(4, szekrenyElemId);
            ps.setInt(5, sor);
            ps.setInt(6, modulPerSor);
            ps.setInt(7, alaprajzId);
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjSzekrenyRajz hiba", ex);
        }
        return generatedId;
    }

    private static final java.util.concurrent.atomic.AtomicBoolean ESZKOZ_TERMEK_EGYSEG =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** A szükséges anyag választott mértékegysége. Üres: a termék alap egysége. */
    public void ensureEszkozTermekEgyseg() {
        if (ESZKOZ_TERMEK_EGYSEG.get()) {
            return;
        }
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE eszkoz_termekek ADD COLUMN egyseg VARCHAR(64) NULL");
            ESZKOZ_TERMEK_EGYSEG.set(true);
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureEszkozTermekEgyseg", ex);
        }
    }

    /** Idempotens {@code eszkozok.modul_szelesseg} oszlop (TE / modulszám szekrény-eszközöknél). */
    public void ensureEszkozModulSzelesseg() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE eszkozok ADD COLUMN modul_szelesseg INT NOT NULL DEFAULT 1");
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureEszkozModulSzelesseg", ex);
        }
    }

    /** Idempotens {@code eszkozok.ajanlat_nev} – marketinges tételmegnevezés az ajánlathoz. */
    public void ensureEszkozAjanlatNev() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            ensureRajzFalNezetColumn(stmt, "ALTER TABLE eszkozok ADD COLUMN ajanlat_nev TEXT NULL");
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureEszkozAjanlatNev", ex);
        }
    }

    /** Alap szekrénybe való eszközök (kismegszakítók, FI-relé, főkapcsoló, stb.) + termék + BOM. */
    public void ensureSzekrenyEszkozSeed() {
        if (SZEKRENY_ESZKOZ_SEED_DONE.get()) {
            return;
        }
        ensureEszkozModulSzelesseg();
        final String katNev = "Villanyszerelés / Elosztószekrény";
        final String escKatNev = katNev.replace("'", "''");
        if (LekerSzam("eszkozkategoriak", "WHERE nev='" + escKatNev + "'") == 0) {
            UjEszkozKategoria(katNev, "1");
        }
        if (LekerSzam("kategoriak", "WHERE nev='Elosztószekrény'") == 0
                && LekerSzam("kategoriak", "WHERE nev='" + escKatNev + "'") == 0) {
            UjKategoria("Elosztószekrény", "1", "0");
        }
        String termekKatId = Leker("kategoriak", "id", "WHERE nev='Elosztószekrény'");
        if (termekKatId == null || termekKatId.isBlank()) {
            termekKatId = Leker("kategoriak", "id", "WHERE nev='" + escKatNev + "'");
        }
        if (termekKatId == null || termekKatId.isBlank()) {
            termekKatId = "0";
        }
        // {név, modulszélesség (TE)}
        Object[][] eszkozok = {
            {"Főkapcsoló (2P)", 2},
            {"Kismegszakító 1P (B16)", 1},
            {"Kismegszakító 1P (C16)", 1},
            {"Kismegszakító 3P", 3},
            {"FI relé 2P (áram-védőkapcsoló)", 2},
            {"FI relé 4P", 4},
            {"Kombinált FI-kismegszakító", 2},
            {"Túlfeszültség-védő (T2)", 2},
            {"Moduláris dugalj", 2},
            {"Jelzőlámpa modul", 1},
            {"Kontaktor (moduláris)", 2},
            {"Időkapcsoló (digitális)", 1},
            {"Sorkapocs / N-PE sín", 1},
            {"Vakmodul", 1},
            {"Lakáselosztó szekrény (doboz)", 0}
        };
        boolean mindKomplett = true;
        for (Object[] e : eszkozok) {
            String eszkozNev = (String) e[0];
            int modulSzel = (Integer) e[1];
            String escNev = eszkozNev.replace("'", "''");
            long eszkozId;
            if (LekerSzam("eszkozok", "WHERE nev='" + escNev + "'") == 0) {
                eszkozId = UjEszkoz(eszkozNev, katNev, "Ikon", "");
            } else {
                eszkozId = Funkciok.SzovegSzamma(Leker("eszkozok", "id", "WHERE nev='" + escNev + "'"));
            }
            if (eszkozId <= 0) {
                mindKomplett = false;
                continue;
            }
            AdatAtir("eszkozok", "modul_szelesseg", String.valueOf(modulSzel),
                    "WHERE id='" + eszkozId + "'");
            long termekId;
            if (LekerSzam("termekek", "WHERE nev='" + escNev + "'") == 0) {
                termekId = UjTermek(eszkozNev, termekKatId, "db", "db", "1", "0");
            } else {
                termekId = Funkciok.SzovegSzamma(Leker("termekek", "id", "WHERE nev='" + escNev + "'"));
            }
            if (termekId <= 0) {
                mindKomplett = false;
                continue;
            }
            if (LekerSzam("eszkoz_termekek", "WHERE eszkoz_id='" + eszkozId + "' AND termek_id='" + termekId + "'") == 0) {
                UjEszkozTermek(String.valueOf(eszkozId), String.valueOf(termekId), "1");
            }
        }
        // A szekrényt lerakó eszköz (tipus 'Szekrény') – ezt választja a felhasználó az eszköztárból.
        String szekrenyToolNev = "Villamos szekrény (lakáselosztó)";
        String escTool = szekrenyToolNev.replace("'", "''");
        long toolId;
        if (LekerSzam("eszkozok", "WHERE nev='" + escTool + "'") == 0) {
            toolId = UjEszkoz(szekrenyToolNev, katNev, "Szekrény", "");
        } else {
            toolId = Funkciok.SzovegSzamma(Leker("eszkozok", "id", "WHERE nev='" + escTool + "'"));
            AdatAtir("eszkozok", "tipus", "Szekrény", "WHERE id='" + toolId + "'");
        }
        if (toolId > 0) {
            AdatAtir("eszkozok", "modul_szelesseg", "0", "WHERE id='" + toolId + "'");
        } else {
            mindKomplett = false;
        }
        if (mindKomplett) {
            SZEKRENY_ESZKOZ_SEED_DONE.set(true);
        }
    }

    /** Áramkör + tagság táblák (kismegszakító ↔ alaprajzi szerelvények). */
    public void ensureAramkorSchema() {
        String sqlKor = "CREATE TABLE IF NOT EXISTS aramkor ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "alaprajz_id INT NOT NULL, "
                + "szekreny_rajz_id INT NOT NULL, "
                + "szekreny_eszkoz_elem_id INT NOT NULL, "
                + "nev VARCHAR(255) DEFAULT NULL, "
                + "sorszam INT NOT NULL DEFAULT 0, "
                + "szin VARCHAR(16) DEFAULT NULL, "
                + "UNIQUE KEY ux_aramkor_eszkoz (szekreny_eszkoz_elem_id), "
                + "KEY ix_aramkor_alaprajz (alaprajz_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String sqlElem = "CREATE TABLE IF NOT EXISTS aramkor_elem ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "aramkor_id INT NOT NULL, "
                + "elem_id INT NOT NULL, "
                + "UNIQUE KEY ux_aramkor_elem (aramkor_id, elem_id), "
                + "KEY ix_aramkor_elem_kor (aramkor_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sqlKor);
            stmt.execute(sqlElem);
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "ensureAramkorSchema", ex);
        }
    }

    /** Megkeresi vagy létrehozza a kismegszakítóhoz tartozó áramkört; visszaadja az áramkör id-ját. */
    public int aramkorFindOrCreate(int alaprajzId, int szekrenyRajzId, int eszkozElemId,
            String nev, int sorszam, String szin) {
        ensureAramkorSchema();
        if (eszkozElemId <= 0) {
            return -1;
        }
        int letezo = Funkciok.SzovegSzamma(Leker("aramkor", "id",
                "WHERE szekreny_eszkoz_elem_id='" + eszkozElemId + "'"));
        if (letezo > 0) {
            return letezo;
        }
        String sql = "INSERT INTO aramkor(alaprajz_id, szekreny_rajz_id, szekreny_eszkoz_elem_id, nev, sorszam, szin) "
                + "VALUES(?, ?, ?, ?, ?, ?)";
        int generatedId = -1;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, alaprajzId);
            ps.setInt(2, szekrenyRajzId);
            ps.setInt(3, eszkozElemId);
            ps.setString(4, nev == null ? "" : nev);
            ps.setInt(5, sorszam);
            ps.setString(6, szin == null ? "" : szin);
            if (ps.executeUpdate() > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aramkorFindOrCreate hiba", ex);
        }
        return generatedId;
    }

    public int aramkorIdByEszkozElem(int eszkozElemId) {
        ensureAramkorSchema();
        return Funkciok.SzovegSzamma(Leker("aramkor", "id",
                "WHERE szekreny_eszkoz_elem_id='" + eszkozElemId + "'"));
    }

    public void aramkorAtnevez(int aramkorId, String nev, String szin) {
        if (aramkorId <= 0) {
            return;
        }
        if (nev != null) {
            AdatAtir("aramkor", "nev", nev, "WHERE id='" + aramkorId + "'");
        }
        if (szin != null) {
            AdatAtir("aramkor", "szin", szin, "WHERE id='" + aramkorId + "'");
        }
    }

    /** Egy elemet (szerelvény) hozzáad az áramkörhöz (duplikátum-védett). */
    public void aramkorElemHozzaad(int aramkorId, int elemId) {
        if (aramkorId <= 0 || elemId <= 0) {
            return;
        }
        ensureAramkorSchema();
        try {
            executeUpdate("INSERT IGNORE INTO aramkor_elem(aramkor_id, elem_id) VALUES(?, ?)",
                    aramkorId, elemId);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aramkorElemHozzaad hiba", ex);
        }
    }

    public void aramkorElemTorol(int aramkorId, int elemId) {
        if (aramkorId <= 0 || elemId <= 0) {
            return;
        }
        try {
            executeUpdate("DELETE FROM aramkor_elem WHERE aramkor_id=? AND elem_id=?", aramkorId, elemId);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aramkorElemTorol hiba", ex);
        }
    }

    public void aramkorTorolByEszkozElem(int eszkozElemId) {
        if (eszkozElemId <= 0) {
            return;
        }
        int korId = aramkorIdByEszkozElem(eszkozElemId);
        if (korId <= 0) {
            return;
        }
        try {
            executeUpdate("DELETE FROM aramkor_elem WHERE aramkor_id=?", korId);
            executeUpdate("DELETE FROM aramkor WHERE id=?", korId);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aramkorTorolByEszkozElem hiba", ex);
        }
    }

    /** Az áramkörhöz rendelt szerelvény {@code rajzelem.id}-k. */
    public List<Integer> aramkorElemek(int aramkorId) {
        List<Integer> eredmeny = new ArrayList<>();
        if (aramkorId <= 0) {
            return eredmeny;
        }
        ensureAramkorSchema();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT elem_id FROM aramkor_elem WHERE aramkor_id=?")) {
            ps.setInt(1, aramkorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eredmeny.add(rs.getInt(1));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aramkorElemek hiba", ex);
        }
        return eredmeny;
    }

    /** Egy alaprajzhoz tartozó összes áramkör (sorszám szerint). */
    public List<Map<String, Object>> aramkorokAlaprajzhoz(int alaprajzId) {
        ensureAramkorSchema();
        return lekerAdatok("aramkor",
                Arrays.asList("id", "szekreny_rajz_id", "szekreny_eszkoz_elem_id", "nev", "sorszam", "szin"),
                "WHERE alaprajz_id='" + alaprajzId + "' ORDER BY sorszam, id");
    }

    public void UjAlkalmazott(String TeljesNev, String Oradij, String szig, String taj, String Jarulek) {
        String sql = "INSERT INTO Alkalmazottak(Nev, Oradij, szig, taj, jarulek) VALUES(?, ?, ?, ?, ?)";
        try {
            executeUpdate(sql, TeljesNev, Oradij, szig, taj, Jarulek);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjAlkalmazott hiba", ex);
        }
    }
    
    public void UjVevo(String TeljesNev) {
        String sql = "INSERT INTO vevok(nev) VALUES(?)";
        try {
            executeUpdate(sql, TeljesNev);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjVevo hiba", ex);
        }
    }


    public void UjSzerszamKat(String Nev) {
        String sql = "INSERT INTO szerszamkat(nev) VALUES(?)";
        try {
            executeUpdate(sql, Nev);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjSzerszamKat hiba", ex);
        }
    }

    public void UjSzerszam(String Nev, String Ember, String kategoria, String leltar) {
        String emberid = "0";
        if (!Ember.equals("Bárki használhatja.")) {
            emberid = Leker("alkalmazottak", "id", "WHERE Nev='" + Ember + "'");
        }
        String Szkategoria = Leker("szerszamkat", "id", "WHERE nev='" + kategoria + "'");
        String sql = "INSERT INTO szerszamlista(nev, ember, kat, leltar) VALUES(?, ?, ?, ?)";
        try {
            executeUpdate(sql, Nev, emberid, Szkategoria, leltar);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjSzerszam hiba", ex);
        }
    }

    public void UjBeszallito(String nev, String szallKolt) {
        String sql = "INSERT INTO beszallitok(Nev, SzallKolt) VALUES(?, ?)";
        try {
            executeUpdate(sql, nev, szallKolt);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjBeszallito hiba", ex);
        }
    }

    public void UjGeneral(String nev, String mappa, String minta) {
        String sql = "INSERT INTO general_kivitelezok(nev, mappa_nev, minta_megnevez) VALUES(?, ?, ?)";
        try {
            executeUpdate(sql, nev, mappa, minta);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjGeneral hiba", ex);
        }
    }

    public long UjEszkoz(String nev, String kategoria, String tipus, String ikon) {
        long generatedId = 0;
        String sql = "INSERT INTO eszkozok(nev, kategoria, tipus, ikon) VALUES(?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nev);
            ps.setString(2, kategoria);
            ps.setString(3, tipus);
            ps.setString(4, ikon);
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getLong(1);
                        System.out.println("Létrehozott sor ID: " + generatedId);
                    } else {
                        logger.log(Level.WARNING, "Nem sikerült visszakérni a létrehozott sor ID-jét.");
                    }
                }
            } else {
                logger.log(Level.WARNING, "Az INSERT nem sikerült.");
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjEszkoz hiba", ex);
        }
        return generatedId;
    }

    public void UjEszkozTermek(String eszkoz_id, String termek_id, String mennyiseg) {
        UjEszkozTermek(eszkoz_id, termek_id, mennyiseg, null);
    }

    public void UjEszkozTermek(String eszkoz_id, String termek_id, String mennyiseg, String egyseg) {
        ensureEszkozTermekEgyseg();
        String sql = "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg, egyseg) VALUES(?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, eszkoz_id);
            ps.setString(2, termek_id);
            ps.setString(3, mennyiseg);
            if (egyseg == null || egyseg.isBlank()) {
                ps.setNull(4, java.sql.Types.VARCHAR);
            } else {
                ps.setString(4, egyseg);
            }
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjEszkozTermek hiba", ex);
        }
    }

    public boolean EszkozModosit(String eszkozId, String nev, String kategoria, String tipus, String ikon,
            List<String[]> anyagok, String regiNev) {
        ensureEszkozTermekEgyseg();
        String updateEszkoz = "UPDATE eszkozok SET nev=?, kategoria=?, tipus=?, ikon=? WHERE id=?";
        String deleteAnyagok = "DELETE FROM eszkoz_termekek WHERE eszkoz_id=?";
        String insertAnyag = "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg, egyseg) VALUES(?, ?, ?, ?)";
        String updateRajzElemNev = "UPDATE rajzelem SET nev=? WHERE nev=?";
        String updateRajzElemErtek = "UPDATE rajzelem SET ertek=? WHERE ertek=?";

        try (Connection conn = getConnection()) {
            boolean eredetiAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateEszkoz)) {
                    ps.setString(1, nev);
                    ps.setString(2, kategoria);
                    ps.setString(3, tipus);
                    ps.setString(4, ikon);
                    ps.setString(5, eszkozId);
                    ps.executeUpdate();
                }
                if (regiNev != null && !regiNev.equals(nev)) {
                    try (PreparedStatement ps = conn.prepareStatement(updateRajzElemNev)) {
                        ps.setString(1, nev);
                        ps.setString(2, regiNev);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(updateRajzElemErtek)) {
                        ps.setString(1, nev);
                        ps.setString(2, regiNev);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(deleteAnyagok)) {
                    ps.setString(1, eszkozId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(insertAnyag)) {
                    for (String[] anyag : anyagok) {
                        if (anyag == null || anyag.length < 2) {
                            continue;
                        }
                        ps.setString(1, eszkozId);
                        ps.setString(2, anyag[0]);
                        ps.setString(3, anyag[1]);
                        String egyseg = anyag.length > 2 ? anyag[2] : null;
                        if (egyseg == null || egyseg.isBlank()) {
                            ps.setNull(4, java.sql.Types.VARCHAR);
                        } else {
                            ps.setString(4, egyseg);
                        }
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
                conn.setAutoCommit(eredetiAutoCommit);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                conn.setAutoCommit(eredetiAutoCommit);
                logger.log(Level.SEVERE, "EszkozModosit hiba", ex);
                return false;
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "EszkozModosit hiba", ex);
            return false;
        }
    }

    public void UjTermekAr(String termek_id, String besz_id, String netto_ar, String brutto_ar, String netto_ar2, String brutto_ar2) {
        if(besz_id.equals(Leker("beszallitok","id","WHERE Nev='Borota KFT'"))) {
                FoAblak.mysql.AdatAtir("termekek", "eladasi", "1",
                            "WHERE id='" + termek_id + "'");
            }
        String sql = "INSERT INTO termek_arak(termekid, besz_id, netto_ar, brutto_ar, netto_ar2, brutto_ar2) VALUES(?, ?, ?, ?, ?, ?)";
        try {
            executeUpdate(sql, termek_id, besz_id, netto_ar, brutto_ar, netto_ar2, brutto_ar2);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjTermekAr hiba", ex);
        }
    }

    public long UjTermek(String nev, String kategoria, String egyseg, String egyseg2, String atvalto, String alap_besz) {
        long generatedId = 0;
        String sql = "INSERT INTO termekek(nev, kategoria, egyseg, egyseg2, atvalto, alap_besz) VALUES(?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nev);
            ps.setString(2, kategoria);
            ps.setString(3, egyseg);
            ps.setString(4, egyseg2);
            ps.setString(5, atvalto);
            ps.setString(6, alap_besz);
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getLong(1);
                        System.out.println("Létrehozott sor ID: " + generatedId);
                    } else {
                        logger.log(Level.WARNING, "Nem sikerült visszakérni a létrehozott sor ID-jét.");
                    }
                }
            } else {
                logger.log(Level.WARNING, "Az INSERT nem sikerült.");
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjTermek hiba", ex);
        }
        return generatedId;
    }

    public void UjMunka(String MunkaNeve, String MunkaCime, String MunkaTavolsag, int brutto, String GeneralId, String Mappa, String Enev, String szall_id) {
        long generatedId = 0;
        Calendar DatumK = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String DatumMa = sdf.format(DatumK.getTime());
        String sql = "INSERT INTO munkak(munkanev, munkacime, munkatav, hozzaDatum, brutto, general, mappa_nev, epulet_nev, szall_id) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, MunkaNeve);
            ps.setString(2, MunkaCime);
            ps.setString(3, MunkaTavolsag);
            ps.setString(4, DatumMa);
            ps.setString(5, Integer.toString(brutto));
            ps.setString(6, GeneralId);
            ps.setString(7, Mappa);
            ps.setString(8, Enev);
            ps.setString(9, szall_id);
            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getLong(1);
                        System.out.println("Létrehozott sor ID: " + generatedId);
                    } else {
                        logger.log(Level.WARNING, "Nem sikerült visszakérni a létrehozott sor ID-jét.");
                    }
                }
            } else {
                logger.log(Level.WARNING, "Az INSERT nem sikerült.");
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjMunka hiba", ex);
        }
        if (GeneralId.equals("25")) {
            String sql2 = "INSERT INTO haz_parameterek(munkaid) VALUES(?)";
            try {
                executeUpdate(sql2, Long.toString(generatedId));
            } catch (SQLException ex) {
                logger.log(Level.SEVERE, "Haz_parameterek beszúrás hiba", ex);
            }
        }
    }

    // Alkalmazott Adatlap

    public int HetiDolgNapok(String AlkId) {
        int NapokSz = 0;
        Calendar Datum = Calendar.getInstance();
        int MaiNap = Datum.get(Calendar.DAY_OF_WEEK);
        if (MaiNap == 1) {
            MaiNap = 7;
        } else if (MaiNap > 1) {
            MaiNap = MaiNap - 1;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd");
        Datum.set(Calendar.DAY_OF_YEAR, Datum.get(Calendar.DAY_OF_YEAR) - MaiNap + 1);
        String HetEleje = sdf.format(Datum.getTime());
        Datum.set(Calendar.DAY_OF_YEAR, Datum.get(Calendar.DAY_OF_YEAR) + 6);
        String HetVege = sdf.format(Datum.getTime());
        String query = "SELECT * FROM napok WHERE alkid=? AND datum>=? AND datum<=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, HetEleje);
            ps.setString(3, HetVege);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NapokSz++;
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "HetiDolgNapok hiba", ex);
        }
        return NapokSz;
    }

    public void NapBeir(String alkid, String oraber, String ora, String helyszin, String datum, String helyszinId, int jarulek, int auto) {
        double Osszeg = Funkciok.SzovegDoublera(ora) * Funkciok.SzovegSzamma(oraber);
        String query = "INSERT INTO napok(alkid, oraber, ora, helyszin, datum, osszeg, helyszinid, jarulek, uzemanyag, auto) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, alkid);
            ps.setString(2, oraber);
            ps.setString(3, ora);
            ps.setString(4, helyszin);
            ps.setString(5, datum);
            ps.setString(6, Double.toString(Osszeg));
            ps.setString(7, helyszinId);
            ps.setInt(8, jarulek);
            // Leker() itt nem paraméterezhető, ezért beágyazzuk az értéket
            ps.setString(9, Leker("beallitasok", "ertek", "WHERE megnevezes='uzemanyag'"));
            ps.setInt(10, auto);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "NapBeir hiba", ex);
        }
    }

    public void szabadsagBeir(String id, String osszeg, String Datum, int unnepe) {
        String sql = "INSERT INTO szabadsag(alkid, osszeg, datum, unnep) VALUES(?, ?, ?, ?)";
        try {
            executeUpdate(sql, id, osszeg, Datum, unnepe);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "szabadsagBeir hiba", ex);
        }
    }

    public int szabadsagLeker(String id) {
        int szabadsagok = 0;
        Calendar DatumK = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy");
        String DatumEv = sdf.format(DatumK.getTime());
        int hasznalt = LekerSzam("szabadsag", "WHERE alkid='" + id + "' AND datum>'" + DatumEv + "-01-01' AND unnep='0'");
        int evi = Funkciok.SzovegSzamma(Leker("alkalmazottak", "evi_szabadsag", "WHERE id='" + id + "'"));
        szabadsagok = evi - hasznalt;
        return szabadsagok;
    }

    public int KifizetetlenOsszegLeker(String AlkId) {
        int Osszeg = 0;
        int DolgOsszeg = 0;
        String query = "SELECT osszeg FROM napok WHERE alkid=? AND datum>?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DolgOsszeg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KifizetetlenOsszegLeker (napok) hiba", ex);
        }
        int eloleg = 0;
        String query2 = "SELECT osszeg FROM eloleg WHERE alkid=? AND datum>? AND fentmarado='0'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query2)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eloleg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KifizetetlenOsszegLeker (eloleg 0) hiba", ex);
        }
        String query3 = "SELECT osszeg FROM eloleg WHERE alkid=? AND datum>=? AND fentmarado='1'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query3)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eloleg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KifizetetlenOsszegLeker (eloleg 1) hiba", ex);
        }
        int letiltas = 0;
        String query4 = "SELECT * FROM letiltas WHERE alk_id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query4)) {
            ps.setString(1, AlkId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int osszegL = Funkciok.SzovegSzamma(rs.getString("osszeg"));
                    int teljes_osszeg = Funkciok.SzovegSzamma(rs.getString("teljes_osszeg"));
                    int datum_szerint = Funkciok.SzovegSzamma(rs.getString("datum_szerint"));
                    int datumVal = Funkciok.SzovegSzamma(rs.getString("datum"));
                    int intervallum = Funkciok.SzovegSzamma(rs.getString("intervallum"));
                    String utolso_letiltas = rs.getString("utolso_letiltas");
                    Calendar DatumK = Calendar.getInstance();
                    SimpleDateFormat sdfMonth = new SimpleDateFormat("MM");
                    String DatumHonap = sdfMonth.format(DatumK.getTime());
                    SimpleDateFormat sdfDay = new SimpleDateFormat("dd");
                    String DatumMa = sdfDay.format(DatumK.getTime());
                    if(datum_szerint == 1) {
                        String letiltas_honap = utolso_letiltas.split("-")[1];
                        if(!letiltas_honap.equals(DatumHonap) && ((Funkciok.SzovegSzamma(DatumMa)) >= datumVal)) {
                            if(teljes_osszeg < osszegL) {
                                letiltas += teljes_osszeg;
                            } else {
                                letiltas += osszegL;
                            }
                        }
                    } else {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd");
                        String Ma = sdf.format(DatumK.getTime());
                        SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy.MM.dd");
                        sdf2.setTimeZone(new SimpleTimeZone(0, ""));
                        Date d1 = null, d2 = null;
                        try {
                            d1 = sdf2.parse(Ma);
                            d2 = sdf2.parse(utolso_letiltas.replaceAll("-", "."));
                        } catch (ParseException ex) {
                            logger.log(Level.SEVERE, "ParseException", ex);
                        }
                        long oneDay = 24 * 3600 * 1000;
                        long kulonbseg = (d1.getTime()-d2.getTime())/oneDay;
                        if(kulonbseg >= intervallum) {
                            if(teljes_osszeg < osszegL) {
                                letiltas += teljes_osszeg;
                            } else {
                                letiltas += osszegL;
                            }
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KifizetetlenOsszegLeker (letiltas) hiba", ex);
        }
        int szabadsag = 0;
        String query5 = "SELECT osszeg FROM szabadsag WHERE alkid=? AND datum>=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query5)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    szabadsag += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KifizetetlenOsszegLeker (szabadsag) hiba", ex);
        }
        Osszeg = DolgOsszeg - eloleg - letiltas + szabadsag;
        return Osszeg;
    }

    public double KifizetetlenOrak(String AlkId) {
        double Orak = 0;
        String query = "SELECT ora FROM napok WHERE alkid=? AND datum>?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Orak += Funkciok.SzovegDoublera(rs.getString("ora"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KifizetetlenOrak hiba", ex);
        }
        return Orak;
    }

    public int OsszElolegLeker(String AlkId) {
        int eloleg = 0;
        String query = "SELECT osszeg FROM eloleg WHERE alkid=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eloleg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "OsszElolegLeker hiba", ex);
        }
        return eloleg;
    }

    public double OsszOrak(String AlkId) {
        double Orak = 0;
        String query = "SELECT ora FROM napok WHERE alkid=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Orak += Funkciok.SzovegDoublera(rs.getString("ora"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "OsszOrak hiba", ex);
        }
        return Orak;
    }

    public void elolegBeir(String id, String osszeg, String Datum) {
        String sql = "INSERT INTO eloleg(alkid, osszeg, datum) VALUES(?, ?, ?)";
        try {
            executeUpdate(sql, id, osszeg, Datum);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "elolegBeir hiba", ex);
        }
    }

    public void elolegBeir(String id, String osszeg, String Datum, int FentMarad) {
        String sql = "INSERT INTO eloleg(alkid, osszeg, datum, fentmarado) VALUES(?, ?, ?, ?)";
        try {
            executeUpdate(sql, id, osszeg, Datum, FentMarad);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "elolegBeir (FentMarad) hiba", ex);
        }
    }

    public int OsszKifizetLeker(String AlkId) {
        int Osszeg = 0;
        String query = "SELECT osszeg FROM napok WHERE alkid=? AND datum<=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Osszeg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "OsszKifizetLeker hiba", ex);
        }
        return Osszeg;
    }

    public int KeresetLeker(String AlkId) {
        int DolgOsszeg = 0;
        String query = "SELECT osszeg FROM napok WHERE alkid=? AND datum>?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DolgOsszeg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "KeresetLeker hiba", ex);
        }
        return DolgOsszeg;
    }

    public int HetiElolegLeker(String AlkId) {
        int eloleg = 0;
        String query = "SELECT osszeg FROM eloleg WHERE alkid=? AND datum>? AND fentmarado='0'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eloleg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "HetiElolegLeker (fentmarado=0) hiba", ex);
        }
        String query2 = "SELECT osszeg FROM eloleg WHERE alkid=? AND datum>=? AND fentmarado='1'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query2)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    eloleg += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "HetiElolegLeker (fentmarado=1) hiba", ex);
        }
        return eloleg;
    }

    public int SzabadOsszFizet(String AlkId) {
        int szabadsag = 0;
        String query = "SELECT osszeg FROM szabadsag WHERE alkid=? AND datum>=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, AlkId);
            ps.setString(2, Leker("alkalmazottak", "utolsofizetes", "WHERE id='" + AlkId + "'"));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    szabadsag += Funkciok.SzovegSzamma(rs.getString("osszeg"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "SzabadOsszFizet hiba", ex);
        }
        return szabadsag;
    }

    public void Kifizetes(String id, int Osszeg, String Datum) {
        String query1 = "INSERT INTO kifizetesek(datum, alkalmazott, osszeg) VALUES(?, ?, ?)";
        String query2 = "UPDATE alkalmazottak SET utolsofizetes=? WHERE id=?";
        // A letiltások kezelése is több lekérdezést érint, itt sem tranzakcióval lehet kezelni,
        // de itt külön-külön futtatjuk a lekérdezéseket.
        try (Connection conn = getConnection()) {
            // Mindkét lekérdezést külön futtatjuk, itt nem alkalmazunk explicit tranzakciót
            try (PreparedStatement ps1 = conn.prepareStatement(query1)) {
                ps1.setString(1, Datum);
                ps1.setString(2, id);
                ps1.setInt(3, Osszeg);
                ps1.executeUpdate();
            }
            try (PreparedStatement ps2 = conn.prepareStatement(query2)) {
                ps2.setString(1, Datum);
                ps2.setString(2, id);
                ps2.executeUpdate();
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "Kifizetes hiba", ex);
        }

        // Letiltások kezelése
        String query3 = "SELECT * FROM letiltas WHERE alk_id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query3)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String idS = rs.getString("id");
                    int osszegL = Funkciok.SzovegSzamma(rs.getString("osszeg"));
                    int teljes_osszeg = Funkciok.SzovegSzamma(rs.getString("teljes_osszeg"));
                    int datum_szerint = Funkciok.SzovegSzamma(rs.getString("datum_szerint"));
                    int datumVal = Funkciok.SzovegSzamma(rs.getString("datum"));
                    int intervallum = Funkciok.SzovegSzamma(rs.getString("intervallum"));
                    String utolso_letiltas = rs.getString("utolso_letiltas");
                    Calendar DatumK = Calendar.getInstance();
                    SimpleDateFormat sdf = new SimpleDateFormat("MM");
                    String DatumHonap = sdf.format(DatumK.getTime());
                    sdf = new SimpleDateFormat("dd");
                    String DatumMa = sdf.format(DatumK.getTime());
                    sdf = new SimpleDateFormat("yyyy-MM-dd");
                    String DatumEgesz = sdf.format(DatumK.getTime());
                    
                    if(datum_szerint == 1) {
                        String letiltas_honap = utolso_letiltas.split("-")[1];
                        if(!letiltas_honap.equals(DatumHonap) && ((Funkciok.SzovegSzamma(DatumMa)) >= datumVal)) {
                            if(teljes_osszeg < osszegL) {
                                FoAblak.Informacio("Törlésre került a " + Leker("alkalmazottak", "nev", "WHERE id='" + id + "'") + " nevű alkalmazott letiltása.");
                                AdatTorol("letiltas", "WHERE id='" + idS + "'");
                            } else {
                                AdatAtir("letiltas", "utolso_letiltas", DatumEgesz, "WHERE id='" + idS + "'");
                                int ujOsszeg = teljes_osszeg - osszegL;
                                AdatAtir("letiltas", "teljes_osszeg", Integer.toString(ujOsszeg), "WHERE id='" + idS + "'");
                            }
                        }
                    } else {
                        sdf = new SimpleDateFormat("yyyy.MM.dd");
                        String Ma = sdf.format(DatumK.getTime());
                        SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy.MM.dd");
                        sdf2.setTimeZone(new SimpleTimeZone(0, ""));
                        Date d1 = null, d2 = null;
                        try {
                            d1 = sdf2.parse(Ma);
                            d2 = sdf2.parse(utolso_letiltas.replaceAll("-", "."));
                        } catch (ParseException ex) {
                            logger.log(Level.SEVERE, "ParseException Kifizetes", ex);
                        }
                        long oneDay = 24 * 3600 * 1000;
                        long kulonbseg = (d1.getTime()-d2.getTime())/oneDay;
                        if(kulonbseg >= intervallum) {
                            if(teljes_osszeg <= osszegL) {
                                AdatTorol("letiltas", "WHERE id='" + idS + "'");
                                FoAblak.Informacio("Törlésre került a " + Leker("alkalmazottak", "nev", "WHERE id='" + id + "'") + " nevű alkalmazott letiltása.");
                            } else {
                                AdatAtir("letiltas", "utolso_letiltas", DatumEgesz, "WHERE id='" + idS + "'");
                                int ujOsszeg = teljes_osszeg - osszegL;
                                AdatAtir("letiltas", "teljes_osszeg", Integer.toString(ujOsszeg), "WHERE id='" + idS + "'");
                            }
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "Kifizetes (letiltas) hiba", ex);
        }

        String query4 = "UPDATE alkalmazottak SET utolsofizetes=? WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query4)) {
            ps.setString(1, Datum);
            ps.setString(2, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "Kifizetes (utolsofizetes update) hiba", ex);
        }
    }

    public void UjGepjarmu(String GepjarmuTipusa, String Rendszam, String AtlagFogy, String Muszaki, String OlajCs) {
        int alapertelmezett = (LekerSzam("gepjarmu") == 0) ? 1 : 0;
        String sql = "INSERT INTO gepjarmu(tipus, rendszam, atlagfogy, muszaki, olajcsere, alapertelmezett) VALUES(?, ?, ?, ?, ?, ?)";
        try {
            executeUpdate(sql, GepjarmuTipusa, Rendszam, AtlagFogy, Muszaki, OlajCs, alapertelmezett);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjGepjarmu hiba", ex);
        }
    }

    public void LetiltasBeir(String alk_id, String osszeg, String intervallum, String teljes_osszeg, String datum_szerint, String datum) {
        String sql = "INSERT INTO letiltas(alk_id, osszeg, intervallum, teljes_osszeg, datum_szerint, datum, utolso_letiltas) VALUES(?, ?, ?, ?, ?, ?, '1970-01-01')";
        try {
            executeUpdate(sql, alk_id, osszeg, intervallum, teljes_osszeg, datum_szerint, datum);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "LetiltasBeir hiba", ex);
        }
    }

    public void UjDokumentum(String FajlNev, int tipus, String munkaId) {
        String sql = "INSERT INTO dokumentumok(fajlnev, tipus, munka) VALUES(?, ?, ?)";
        try {
            executeUpdate(sql, FajlNev, tipus, munkaId);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjDokumentum hiba", ex);
        }
    }

    public void MysqLekeres(String ido) {
        if (ido.split("-").length > 1) {
            String sql = "UPDATE beallitasok SET ertek=? WHERE megnevezes='mysqlido'";
            try {
                executeUpdate(sql, ido);
            } catch (SQLException ex) {
                logger.log(Level.SEVERE, "MysqLekeres hiba", ex);
            }
        } else {
            FoAblak.Informacio("Hiba a program elindítása során, <br>indítsd újra a programot!!");
        }
    }

    public void AfaKulcs(String ertek) {
        int AfaKulcsSzam = LekerSzam("beallitasok", "WHERE megnevezes='Afa'");
        try {
            if (AfaKulcsSzam == 0) {
                String sql = "INSERT INTO beallitasok(megnevezes, ertek) VALUES('Afa', ?)";
                executeUpdate(sql, ertek);
                FoAblak.InfoPanel("Sikeres - Áfa kulcs sikeresen beírva!");
            } else {
                String sql = "UPDATE beallitasok SET ertek=? WHERE megnevezes='Afa'";
                executeUpdate(sql, ertek);
                FoAblak.InfoPanel("Sikeres - Áfa kulcs sikeresen módosítva!");
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "AfaKulcs hiba", ex);
        }
    }

    public int LekerSzam(String tabla) {
        int count = 0;
        String query = "SELECT COUNT(*) FROM " + tabla;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            if (rs.next()) {
                count = rs.getInt(1);
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "LekerSzam hiba", ex);
        }
        return count;
    }

    public int LekerSzam(String tabla, String feltetel, String... params) {
        int count = 0;
        String query = "SELECT COUNT(*) FROM " + tabla + " " + feltetel;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    count = rs.getInt(1);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "LekerSzam hiba", ex);
        }
        return count;
    }

    public String Leker(String tabla, String mezo, String feltetel) {
        String adat = "";
        // Use alias parsing similar to lekerAdatok
        String alias = getAlias(mezo);
        String query = "SELECT " + mezo + " FROM " + tabla + " " + feltetel;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            if (rs.next()) {
                adat = rs.getString(alias);
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "Leker hiba", ex);
        }
        return adat;
    }

    public List<Map<String, Object>> lekerAdatok(String tabla, List<String> oszlopok, String feltetel) {
        List<Map<String, Object>> eredmeny = new ArrayList<>();
        StringBuilder queryBuilder = new StringBuilder("SELECT ");
        // Gyűjtjük az oszlop alias neveket is, melyeket majd a result setből olvasunk
        List<String> aliases = new ArrayList<>();
        for (int i = 0; i < oszlopok.size(); i++) {
            String col = oszlopok.get(i);
            queryBuilder.append(col);
            if (i < oszlopok.size() - 1) {
                queryBuilder.append(", ");
            }
            aliases.add(getAlias(col));
        }
        queryBuilder.append(" FROM ").append(tabla).append(" ").append(feltetel);
        String query = queryBuilder.toString();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                Map<String, Object> sor = new HashMap<>();
                for (String alias : aliases) {
                    sor.put(alias, rs.getObject(alias));
                }
                eredmeny.add(sor);
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "lekerAdatok hiba", ex);
        }
        return eredmeny;
    }
    
    public List<Map<String, Object>> lekerAdatokCustom(String query) {
    List<Map<String, Object>> eredmeny = new ArrayList<>();
    try (Connection conn = getConnection();
         Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(query)) {

         // Lekérjük az oszlopok metaadatait, így dinamikusan tudunk dolgozni az eredménnyel
         ResultSetMetaData meta = rs.getMetaData();
         int oszlopSzam = meta.getColumnCount();
         
         while (rs.next()) {
             Map<String, Object> sor = new HashMap<>();
             // Az oszlopok indexelése 1-től indul
             for (int i = 1; i <= oszlopSzam; i++) {
                 String oszlopNev = meta.getColumnLabel(i);
                 sor.put(oszlopNev, rs.getObject(i));
             }
             eredmeny.add(sor);
         }
    } catch (SQLException ex) {
         logger.log(Level.SEVERE, "lekerAdatokCustom hiba", ex);
    }
    return eredmeny;
}

    public void initAiVoiceTables() {
        String voiceBatchSql = "CREATE TABLE IF NOT EXISTS ai_voice_batch ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "raw_text TEXT NOT NULL, "
                + "movement_type VARCHAR(10) NOT NULL, "
                + "project_hint VARCHAR(255) DEFAULT NULL, "
                + "device_id VARCHAR(120) DEFAULT NULL, "
                + "speech_alternatives TEXT DEFAULT NULL, "
                + "speech_confidence DECIMAL(6,4) DEFAULT 0, "
                + "extracted_project_phrase VARCHAR(255) DEFAULT NULL, "
                + "extracted_note VARCHAR(500) DEFAULT NULL, "
                + "ai_source VARCHAR(40) DEFAULT 'fallback', "
                + "item_count INT NOT NULL DEFAULT 0, "
                + "status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING'"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String voiceItemSql = "CREATE TABLE IF NOT EXISTS ai_voice_item ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "batch_id INT DEFAULT NULL, "
                + "source_mode VARCHAR(20) DEFAULT 'SINGLE', "
                + "source_sequence INT DEFAULT NULL, "
                + "raw_text VARCHAR(500) NOT NULL, "
                + "movement_type VARCHAR(10) NOT NULL, "
                + "qty DECIMAL(12,3) NOT NULL DEFAULT 0, "
                + "unit VARCHAR(20) DEFAULT 'db', "
                + "project_hint VARCHAR(255) DEFAULT NULL, "
                + "device_id VARCHAR(120) DEFAULT NULL, "
                + "speech_alternatives TEXT DEFAULT NULL, "
                + "speech_confidence DECIMAL(6,4) DEFAULT 0, "
                + "parsed_query VARCHAR(300), "
                + "extracted_product_phrase VARCHAR(255) DEFAULT NULL, "
                + "extracted_project_phrase VARCHAR(255) DEFAULT NULL, "
                + "extracted_note VARCHAR(500) DEFAULT NULL, "
                + "ai_source VARCHAR(40) DEFAULT 'fallback', "
                + "matched_termek_id INT DEFAULT NULL, "
                + "matched_termek_nev VARCHAR(255) DEFAULT NULL, "
                + "matched_munka_id INT DEFAULT NULL, "
                + "matched_munkanev VARCHAR(255) DEFAULT NULL, "
                + "product_confidence DECIMAL(6,4) DEFAULT 0, "
                + "project_confidence DECIMAL(6,4) DEFAULT 0, "
                + "confidence DECIMAL(6,4) DEFAULT 0, "
                + "review_termek_id INT DEFAULT NULL, "
                + "review_termek_nev VARCHAR(255) DEFAULT NULL, "
                + "review_munka_id INT DEFAULT NULL, "
                + "review_munkanev VARCHAR(255) DEFAULT NULL, "
                + "review_qty DECIMAL(12,3) DEFAULT NULL, "
                + "review_unit VARCHAR(20) DEFAULT NULL, "
                + "status VARCHAR(20) NOT NULL DEFAULT 'PENDING', "
                + "review_note VARCHAR(500) DEFAULT NULL, "
                + "reviewed_at DATETIME DEFAULT NULL, "
                + "reviewed_by VARCHAR(80) DEFAULT NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String termekAliasSql = "CREATE TABLE IF NOT EXISTS ai_termek_alias ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, "
                + "normalized_alias VARCHAR(255) NOT NULL, "
                + "alias_text VARCHAR(255) NOT NULL, "
                + "termek_id INT NOT NULL, "
                + "hit_count INT NOT NULL DEFAULT 1, "
                + "last_used_at DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "last_source_text VARCHAR(500) DEFAULT NULL, "
                + "UNIQUE KEY uq_ai_termek_alias (normalized_alias, termek_id), "
                + "KEY ix_ai_termek_alias_termek (termek_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String munkaAliasSql = "CREATE TABLE IF NOT EXISTS ai_munka_alias ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, "
                + "normalized_alias VARCHAR(255) NOT NULL, "
                + "alias_text VARCHAR(255) NOT NULL, "
                + "munka_id INT NOT NULL, "
                + "hit_count INT NOT NULL DEFAULT 1, "
                + "last_used_at DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "last_source_text VARCHAR(500) DEFAULT NULL, "
                + "UNIQUE KEY uq_ai_munka_alias (normalized_alias, munka_id), "
                + "KEY ix_ai_munka_alias_munka (munka_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(voiceBatchSql);
            stmt.execute("ALTER TABLE ai_voice_batch CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            stmt.execute(voiceItemSql);
            stmt.execute("ALTER TABLE ai_voice_item CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            stmt.execute(termekAliasSql);
            stmt.execute("ALTER TABLE ai_termek_alias CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            stmt.execute(munkaAliasSql);
            stmt.execute("ALTER TABLE ai_munka_alias CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN batch_id INT DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN source_mode VARCHAR(20) DEFAULT 'SINGLE'");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN source_sequence INT DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN project_hint VARCHAR(255) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN device_id VARCHAR(120) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN speech_alternatives TEXT DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN speech_confidence DECIMAL(6,4) DEFAULT 0");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN extracted_product_phrase VARCHAR(255) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN extracted_project_phrase VARCHAR(255) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN extracted_note VARCHAR(500) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN ai_source VARCHAR(40) DEFAULT 'fallback'");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN matched_munka_id INT DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN matched_munkanev VARCHAR(255) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN product_confidence DECIMAL(6,4) DEFAULT 0");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN project_confidence DECIMAL(6,4) DEFAULT 0");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN review_termek_id INT DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN review_termek_nev VARCHAR(255) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN review_munka_id INT DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN review_munkanev VARCHAR(255) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN review_qty DECIMAL(12,3) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "ALTER TABLE ai_voice_item ADD COLUMN review_unit VARCHAR(20) DEFAULT NULL");
            ensureAiVoiceColumn(stmt, "CREATE INDEX ix_ai_voice_item_batch ON ai_voice_item (batch_id)");
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "initAiVoiceTables hiba", ex);
        }
    }

    private void ensureAiVoiceColumn(Statement stmt, String sql) {
        try {
            stmt.execute(sql);
        } catch (SQLException ignore) {
        }
    }

    /** Bejövő e-mailek gyorsítótára (IMAP szinkronhoz). */
    public void initEmailTables() {
        String sql = "CREATE TABLE IF NOT EXISTS email_cache ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "folder_name VARCHAR(64) NOT NULL DEFAULT 'INBOX', "
                + "msg_uid VARCHAR(128) NOT NULL, "
                + "msg_subject VARCHAR(2048), "
                + "msg_from VARCHAR(1024), "
                + "msg_date DATETIME NULL, "
                + "preview TEXT, "
                + "munka_id INT NULL, "
                + "is_seen TINYINT(1) NOT NULL DEFAULT 0, "
                + "UNIQUE KEY uq_folder_uid (folder_name, msg_uid)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String userSeenSql = "CREATE TABLE IF NOT EXISTS email_user_seen ("
                + "email_id INT NOT NULL, "
                + "user_name VARCHAR(255) NOT NULL, "
                + "seen_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "PRIMARY KEY(email_id, user_name), "
                + "INDEX ix_email_user_seen_user (user_name)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            stmt.execute(userSeenSql);
            stmt.execute(
                    "ALTER TABLE email_cache CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            stmt.execute(
                    "ALTER TABLE email_user_seen CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            try {
                stmt.execute("ALTER TABLE email_cache ADD COLUMN is_seen TINYINT(1) NOT NULL DEFAULT 0");
            } catch (SQLException ignore) {
                // oszlop már létezik
            }
            try {
                stmt.execute("ALTER TABLE email_cache ADD COLUMN msg_message_id VARCHAR(998) NOT NULL DEFAULT ''");
            } catch (SQLException ignore) {
            }
            try {
                stmt.execute("ALTER TABLE email_cache ADD COLUMN msg_in_reply_to VARCHAR(998) NOT NULL DEFAULT ''");
            } catch (SQLException ignore) {
            }
            try {
                stmt.execute("ALTER TABLE email_cache ADD COLUMN msg_references TEXT NULL");
            } catch (SQLException ignore) {
            }
            try {
                stmt.execute("ALTER TABLE email_cache ADD COLUMN is_outbound TINYINT(1) NOT NULL DEFAULT 0");
            } catch (SQLException ignore) {
            }
            try {
                stmt.execute("CREATE INDEX ix_email_cache_msg_mid ON email_cache (msg_message_id(191))");
            } catch (SQLException ignore) {
            }
            try {
                stmt.execute("CREATE INDEX ix_email_cache_irt ON email_cache (msg_in_reply_to(191))");
            } catch (SQLException ignore) {
            }
            try {
                stmt.execute(
                        "DELETE eus FROM email_user_seen eus LEFT JOIN email_cache ec ON ec.id = eus.email_id WHERE ec.id IS NULL");
            } catch (SQLException ignore) {
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "initEmailTables hiba", ex);
        }
    }

    private String aiString(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String aiFirstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty() && !"null".equalsIgnoreCase(value.trim())) {
                return value.trim();
            }
        }
        return "";
    }

    private Double aiDouble(Object value, Double defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.valueOf(String.valueOf(value).replace(",", "."));
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private Integer aiInteger(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private String aiNormalizeText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s\\.\\-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean aiStopword(String token) {
        return switch (token) {
            case "a", "az", "egy", "es", "meg", "ki", "be", "ra", "le", "db", "m", "kg", "zsak", "tekercs",
                    "projekt", "munka", "anyag", "termek", "nekem", "nekunk", "hozza", "ami" -> true;
            default -> false;
        };
    }

    private List<String> aiTokenize(String text) {
        List<String> tokens = new ArrayList<>();
        String normalized = aiNormalizeText(text);
        if (normalized.isEmpty()) {
            return tokens;
        }
        for (String token : normalized.split("\\s+")) {
            if (token.length() < 2 || aiStopword(token)) {
                continue;
            }
            tokens.add(token);
        }
        return tokens;
    }

    private String aiDigits(String text) {
        return text == null ? "" : text.replaceAll("\\D+", "");
    }

    private List<String> aiTokenForms(String token) {
        LinkedHashSet<String> forms = new LinkedHashSet<>();
        String normalized = aiNormalizeText(token);
        if (normalized.isEmpty()) {
            return new ArrayList<>();
        }
        forms.add(normalized);

        String[] suffixes = {
                "kent", "nak", "nek", "val", "vel", "rol", "rol", "bol", "bol", "tol", "tol",
                "ban", "ben", "hoz", "hez", "hoz", "oz", "ez", "ra", "re", "ba", "be", "ig", "on", "en", "an",
                "at", "et", "ot", "t"
        };
        for (String suffix : suffixes) {
            if (normalized.length() - suffix.length() < 4) {
                continue;
            }
            if (normalized.endsWith(suffix)) {
                forms.add(normalized.substring(0, normalized.length() - suffix.length()));
            }
        }
        return new ArrayList<>(forms);
    }

    private boolean aiWeakSignalToken(String token) {
        return switch (token) {
            case "normal", "altalanos", "sima", "direkt", "feher", "zold", "kek", "piros", "fem", "fa" -> true;
            default -> false;
        };
    }

    private boolean aiCandidateMatchesToken(String normalizedCandidate, String token) {
        for (String form : aiTokenForms(token)) {
            if (!form.isEmpty() && normalizedCandidate.contains(form)) {
                return true;
            }
        }
        return false;
    }

    private double aiConfidenceFromScore(double score, int tokenCount) {
        double base = score / Math.max(2.0, tokenCount * 1.8);
        return Math.max(0.05, Math.min(0.99, base));
    }

    private double aiScoreCandidate(String normalizedQuery, List<String> tokens, String normalizedCandidate) {
        if (normalizedQuery.isEmpty() || normalizedCandidate.isEmpty()) {
            return 0.0;
        }
        double score = 0.0;
        int matchedTokens = 0;
        int missedStrongTokens = 0;
        for (String token : tokens) {
            boolean matched = aiCandidateMatchesToken(normalizedCandidate, token);
            boolean weakToken = aiWeakSignalToken(token);
            if (matched) {
                matchedTokens++;
                if (weakToken) {
                    score += 0.35;
                } else {
                    score += token.length() >= 6 ? 1.6 : (token.length() >= 4 ? 1.2 : 0.8);
                }
            } else if (!weakToken && token.length() >= 5) {
                missedStrongTokens++;
            }
        }
        if (matchedTokens > 0) {
            score += (double) matchedTokens / Math.max(1.0, tokens.size());
        }
        score -= missedStrongTokens * 0.9;
        if (normalizedCandidate.contains(normalizedQuery) || normalizedQuery.contains(normalizedCandidate)) {
            score += 1.4;
        }
        String qDigits = aiDigits(normalizedQuery);
        String cDigits = aiDigits(normalizedCandidate);
        if (!qDigits.isEmpty() && !cDigits.isEmpty()) {
            if (qDigits.equals(cDigits)) {
                score += 1.2;
            } else if (qDigits.contains(cDigits) || cDigits.contains(qDigits)) {
                score += 0.6;
            }
        }
        if (!tokens.isEmpty() && normalizedCandidate.startsWith(tokens.get(0))) {
            score += 0.3;
        }
        return Math.max(0.0, score);
    }

    private String aiShortText(String value, int maxLength) {
        String clean = aiString(value);
        if (clean.length() <= maxLength) {
            return clean;
        }
        return clean.substring(0, maxLength).trim();
    }

    private List<String> aiAliasTexts(String... values) {
        LinkedHashSet<String> results = new LinkedHashSet<>();
        for (String value : values) {
            String clean = aiShortText(value, 255);
            String normalized = aiNormalizeText(clean);
            if (normalized.length() < 3) {
                continue;
            }
            if (normalized.split("\\s+").length > 8) {
                continue;
            }
            results.add(clean);
        }
        return new ArrayList<>(results);
    }

    private Map<String, Object> aiTermekAdatById(Integer termekId) {
        Map<String, Object> row = new HashMap<>();
        if (termekId == null || termekId <= 0) {
            return row;
        }
        String sql = "SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, termekId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    row.put("id", rs.getInt("id"));
                    row.put("nev", rs.getString("nev"));
                    row.put("egyseg", rs.getString("egyseg"));
                    row.put("atvalto", aiDouble(rs.getObject("atvalto"), 1.0));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiTermekAdatById hiba", ex);
        }
        return row;
    }

    private Map<String, Object> aiMunkaAdatById(Integer munkaId) {
        Map<String, Object> row = new HashMap<>();
        if (munkaId == null || munkaId <= 0) {
            return row;
        }
        String sql = "SELECT id, munkanev, munkacime FROM munkak WHERE id=? AND IFNULL(allapot,'') <> '5'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, munkaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    row.put("id", rs.getInt("id"));
                    row.put("munkanev", rs.getString("munkanev"));
                    row.put("munkacime", rs.getString("munkacime"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiMunkaAdatById hiba", ex);
        }
        return row;
    }

    private List<Map<String, Object>> aiTanultTermekJeloltek(String query, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();
        String normalizedQuery = aiNormalizeText(query);
        if (normalizedQuery.isEmpty()) {
            return results;
        }
        List<String> tokens = aiTokenize(normalizedQuery);
        if (tokens.isEmpty()) {
            tokens.add(normalizedQuery);
        }
        String sql = "SELECT normalized_alias, alias_text, termek_id, hit_count FROM ai_termek_alias ORDER BY hit_count DESC, last_used_at DESC";
        Map<Integer, Map<String, Object>> bestByTermek = new HashMap<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String normalizedAlias = aiString(rs.getObject("normalized_alias"));
                if (normalizedAlias.isEmpty()) {
                    continue;
                }
                double score = aiScoreCandidate(normalizedQuery, tokens, normalizedAlias);
                if (score <= 0.0 && !normalizedQuery.contains(normalizedAlias) && !normalizedAlias.contains(normalizedQuery)) {
                    continue;
                }
                int termekId = rs.getInt("termek_id");
                int hitCount = Math.max(1, rs.getInt("hit_count"));
                double weightedScore = score + Math.min(3.0, hitCount * 0.6);
                double confidence = Math.max(
                        aiConfidenceFromScore(weightedScore, Math.max(1, tokens.size())),
                        Math.min(0.98, 0.58 + hitCount * 0.08));
                Map<String, Object> current = bestByTermek.get(termekId);
                if (current == null || aiDouble(current.get("confidence"), 0.0) < confidence) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", termekId);
                    row.put("confidence", confidence);
                    row.put("learned_alias", rs.getString("alias_text"));
                    row.put("learned_hits", hitCount);
                    bestByTermek.put(termekId, row);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiTanultTermekJeloltek hiba", ex);
        }
        results.addAll(bestByTermek.values());
        results.sort((a, b) -> Double.compare(
                aiDouble(b.get("confidence"), 0.0),
                aiDouble(a.get("confidence"), 0.0)));
        if (results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }
        return results;
    }

    private List<Map<String, Object>> aiTanultMunkaJeloltek(String query, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();
        String normalizedQuery = aiNormalizeText(query);
        if (normalizedQuery.isEmpty()) {
            return results;
        }
        List<String> tokens = aiTokenize(normalizedQuery);
        if (tokens.isEmpty()) {
            tokens.add(normalizedQuery);
        }
        String sql = "SELECT normalized_alias, alias_text, munka_id, hit_count FROM ai_munka_alias ORDER BY hit_count DESC, last_used_at DESC";
        Map<Integer, Map<String, Object>> bestByMunka = new HashMap<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String normalizedAlias = aiString(rs.getObject("normalized_alias"));
                if (normalizedAlias.isEmpty()) {
                    continue;
                }
                double score = aiScoreCandidate(normalizedQuery, tokens, normalizedAlias);
                if (score <= 0.0 && !normalizedQuery.contains(normalizedAlias) && !normalizedAlias.contains(normalizedQuery)) {
                    continue;
                }
                int munkaId = rs.getInt("munka_id");
                int hitCount = Math.max(1, rs.getInt("hit_count"));
                double weightedScore = score + Math.min(3.0, hitCount * 0.6);
                double confidence = Math.max(
                        aiConfidenceFromScore(weightedScore, Math.max(1, tokens.size())),
                        Math.min(0.98, 0.58 + hitCount * 0.08));
                Map<String, Object> current = bestByMunka.get(munkaId);
                if (current == null || aiDouble(current.get("confidence"), 0.0) < confidence) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", munkaId);
                    row.put("confidence", confidence);
                    row.put("learned_alias", rs.getString("alias_text"));
                    row.put("learned_hits", hitCount);
                    bestByMunka.put(munkaId, row);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiTanultMunkaJeloltek hiba", ex);
        }
        results.addAll(bestByMunka.values());
        results.sort((a, b) -> Double.compare(
                aiDouble(b.get("confidence"), 0.0),
                aiDouble(a.get("confidence"), 0.0)));
        if (results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }
        return results;
    }

    private void aiMergeTanultTermekJeloltek(List<Map<String, Object>> results, String query) {
        Map<Integer, Map<String, Object>> byId = new HashMap<>();
        for (Map<String, Object> row : results) {
            Integer id = aiInteger(row.get("id"));
            if (id != null) {
                byId.put(id, row);
            }
        }
        for (Map<String, Object> learned : aiTanultTermekJeloltek(query, 8)) {
            Integer id = aiInteger(learned.get("id"));
            if (id == null || id <= 0) {
                continue;
            }
            Map<String, Object> existing = byId.get(id);
            if (existing != null) {
                existing.put("confidence", Math.max(
                        aiDouble(existing.get("confidence"), 0.0),
                        aiDouble(learned.get("confidence"), 0.0)));
                existing.put("learned_alias", learned.get("learned_alias"));
                existing.put("learned_hits", learned.get("learned_hits"));
                continue;
            }
            Map<String, Object> termek = aiTermekAdatById(id);
            if (termek.isEmpty()) {
                continue;
            }
            termek.put("confidence", aiDouble(learned.get("confidence"), 0.0));
            termek.put("learned_alias", learned.get("learned_alias"));
            termek.put("learned_hits", learned.get("learned_hits"));
            results.add(termek);
            byId.put(id, termek);
        }
    }

    private void aiMergeTanultMunkaJeloltek(List<Map<String, Object>> results, String query) {
        Map<Integer, Map<String, Object>> byId = new HashMap<>();
        for (Map<String, Object> row : results) {
            Integer id = aiInteger(row.get("id"));
            if (id != null) {
                byId.put(id, row);
            }
        }
        for (Map<String, Object> learned : aiTanultMunkaJeloltek(query, 8)) {
            Integer id = aiInteger(learned.get("id"));
            if (id == null || id <= 0) {
                continue;
            }
            Map<String, Object> existing = byId.get(id);
            if (existing != null) {
                existing.put("confidence", Math.max(
                        aiDouble(existing.get("confidence"), 0.0),
                        aiDouble(learned.get("confidence"), 0.0)));
                existing.put("learned_alias", learned.get("learned_alias"));
                existing.put("learned_hits", learned.get("learned_hits"));
                continue;
            }
            Map<String, Object> munka = aiMunkaAdatById(id);
            if (munka.isEmpty()) {
                continue;
            }
            munka.put("confidence", aiDouble(learned.get("confidence"), 0.0));
            munka.put("learned_alias", learned.get("learned_alias"));
            munka.put("learned_hits", learned.get("learned_hits"));
            results.add(munka);
            byId.put(id, munka);
        }
    }

    private void aiTanulTermekAlias(Connection conn, String aliasText, Integer termekId, String sourceText) throws SQLException {
        if (termekId == null || termekId <= 0) {
            return;
        }
        String cleanAlias = aiShortText(aliasText, 255);
        String normalizedAlias = aiNormalizeText(cleanAlias);
        if (normalizedAlias.length() < 3) {
            return;
        }
        String sql = "INSERT INTO ai_termek_alias(normalized_alias, alias_text, termek_id, hit_count, last_used_at, last_source_text) "
                + "VALUES(?,?,?,1,NOW(),?) "
                + "ON DUPLICATE KEY UPDATE hit_count=hit_count+1, last_used_at=NOW(), alias_text=VALUES(alias_text), last_source_text=VALUES(last_source_text)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedAlias);
            ps.setString(2, cleanAlias);
            ps.setInt(3, termekId);
            ps.setString(4, aiShortText(sourceText, 500));
            ps.executeUpdate();
        }
    }

    private void aiTanulMunkaAlias(Connection conn, String aliasText, Integer munkaId, String sourceText) throws SQLException {
        if (munkaId == null || munkaId <= 0) {
            return;
        }
        String cleanAlias = aiShortText(aliasText, 255);
        String normalizedAlias = aiNormalizeText(cleanAlias);
        if (normalizedAlias.length() < 3) {
            return;
        }
        String sql = "INSERT INTO ai_munka_alias(normalized_alias, alias_text, munka_id, hit_count, last_used_at, last_source_text) "
                + "VALUES(?,?,?,1,NOW(),?) "
                + "ON DUPLICATE KEY UPDATE hit_count=hit_count+1, last_used_at=NOW(), alias_text=VALUES(alias_text), last_source_text=VALUES(last_source_text)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedAlias);
            ps.setString(2, cleanAlias);
            ps.setInt(3, munkaId);
            ps.setString(4, aiShortText(sourceText, 500));
            ps.executeUpdate();
        }
    }

    private void aiTanulJovahagyottTetel(Connection conn, ResultSet rs, Integer termekId, Integer munkaId) throws SQLException {
        String rawText = aiString(rs.getObject("raw_text"));
        String parsedQuery = aiString(rs.getObject("parsed_query"));
        String extractedProductPhrase = aiString(rs.getObject("extracted_product_phrase"));
        String extractedProjectPhrase = aiString(rs.getObject("extracted_project_phrase"));
        String projectHint = aiString(rs.getObject("project_hint"));
        if (termekId != null && termekId > 0) {
            for (String aliasText : aiAliasTexts(extractedProductPhrase, parsedQuery)) {
                aiTanulTermekAlias(conn, aliasText, termekId, rawText);
            }
        }
        if (munkaId != null && munkaId > 0) {
            for (String aliasText : aiAliasTexts(extractedProjectPhrase, projectHint)) {
                aiTanulMunkaAlias(conn, aliasText, munkaId, rawText);
            }
        }
    }

    public Map<String, Object> aiParsoltTetel(String rawText, String movementType, Double qty, String unit) {
        Map<String, Object> parsed = new HashMap<>();
        String szoveg = aiString(rawText);
        String normalized = aiNormalizeText(szoveg);
        String movement = aiFirstNonBlank(aiString(movementType).toUpperCase(Locale.ROOT), "KI");
        String egyseg = aiFirstNonBlank(aiString(unit), "db");
        double menny = aiDouble(qty, 1.0);
        if (menny <= 0) {
            menny = 1.0;
        }

        if (normalized.contains("bevet") || normalized.contains("bevitel") || normalized.contains("bejovo")) {
            movement = "BE";
        } else if (normalized.contains("kiad") || normalized.contains("kivitel") || normalized.contains("kimen")) {
            movement = "KI";
        }

        java.util.regex.Matcher mQty = java.util.regex.Pattern
                .compile("(\\d+(?:[\\.,]\\d+)?)\\s*(db|m|kg|zsak|tekercs)?")
                .matcher(normalized);
        if (mQty.find()) {
            menny = aiDouble(mQty.group(1), menny);
            if (mQty.group(2) != null && !mQty.group(2).isEmpty()) {
                egyseg = mQty.group(2);
            }
        }

        parsed.put("query", normalized);
        parsed.put("movement", movement);
        parsed.put("qty", menny);
        parsed.put("unit", egyseg);
        return parsed;
    }

    public List<Map<String, Object>> aiTermekJeloltek(String query, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();
        String normalizedQuery = aiNormalizeText(query);
        if (normalizedQuery.isEmpty()) {
            return results;
        }
        List<String> tokens = aiTokenize(normalizedQuery);
        if (tokens.isEmpty()) {
            tokens.add(normalizedQuery);
        }

        String sql = "SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek ORDER BY nev ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String nev = rs.getString("nev");
                String normalizedCandidate = aiNormalizeText(nev);
                double score = aiScoreCandidate(normalizedQuery, tokens, normalizedCandidate);
                if (score <= 0.0) {
                    continue;
                }
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("nev", nev);
                row.put("egyseg", rs.getString("egyseg"));
                row.put("atvalto", aiDouble(rs.getObject("atvalto"), 1.0));
                row.put("confidence", aiConfidenceFromScore(score, tokens.size()));
                results.add(row);
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiTermekJeloltek hiba", ex);
        }

        aiMergeTanultTermekJeloltek(results, query);
        results.sort((a, b) -> Double.compare(
                ((Number) b.get("confidence")).doubleValue(),
                ((Number) a.get("confidence")).doubleValue()));
        if (results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }
        return results;
    }

    public List<Map<String, Object>> aiAktivMunkak() {
        return lekerAdatok("munkak",
                Arrays.asList("id", "munkanev", "munkacime"),
                "WHERE allapot='2' ORDER BY munkanev ASC");
    }

    public List<Map<String, Object>> aiMunkaJeloltek(String query, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();
        String normalizedQuery = aiNormalizeText(query);
        if (normalizedQuery.isEmpty()) {
            return results;
        }
        List<String> tokens = aiTokenize(normalizedQuery);
        if (tokens.isEmpty()) {
            tokens.add(normalizedQuery);
        }

        String sql = "SELECT id, munkanev, munkacime FROM munkak WHERE allapot='2' ORDER BY munkanev ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String munkanev = rs.getString("munkanev");
                String munkacime = rs.getString("munkacime");
                String candidateLabel = aiFirstNonBlank(munkanev, "") + " " + aiFirstNonBlank(munkacime, "");
                double score = aiScoreCandidate(normalizedQuery, tokens, aiNormalizeText(candidateLabel));
                if (score <= 0.0) {
                    continue;
                }
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("munkanev", munkanev);
                row.put("munkacime", munkacime);
                row.put("confidence", aiConfidenceFromScore(score, tokens.size()));
                results.add(row);
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiMunkaJeloltek hiba", ex);
        }

        aiMergeTanultMunkaJeloltek(results, query);
        results.sort((a, b) -> Double.compare(
                ((Number) b.get("confidence")).doubleValue(),
                ((Number) a.get("confidence")).doubleValue()));
        if (results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }
        return results;
    }

    public Map<String, Object> aiLegjobbTermek(String query) {
        Map<String, Object> result = new HashMap<>();
        result.put("termek_id", null);
        result.put("termek_nev", null);
        result.put("termek_egyseg", null);
        result.put("confidence", 0.0);
        List<Map<String, Object>> candidates = aiTermekJeloltek(query, 1);
        if (!candidates.isEmpty()) {
            Map<String, Object> best = candidates.get(0);
            result.put("termek_id", best.get("id"));
            result.put("termek_nev", best.get("nev"));
            result.put("termek_egyseg", best.get("egyseg"));
            result.put("confidence", best.get("confidence"));
        }
        return result;
    }

    public Map<String, Object> aiLegjobbMunka(String query) {
        Map<String, Object> result = new HashMap<>();
        result.put("munka_id", null);
        result.put("munkanev", null);
        result.put("confidence", 0.0);
        List<Map<String, Object>> candidates = aiMunkaJeloltek(query, 1);
        if (!candidates.isEmpty()) {
            Map<String, Object> best = candidates.get(0);
            result.put("munka_id", best.get("id"));
            result.put("munkanev", best.get("munkanev"));
            result.put("confidence", best.get("confidence"));
        }
        return result;
    }

    private String aiSerializeAlternatives(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Collection<?> collection) {
            StringBuilder sb = new StringBuilder();
            for (Object item : collection) {
                if (item == null) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(" | ");
                }
                sb.append(String.valueOf(item).trim());
            }
            return sb.toString();
        }
        return aiString(value);
    }

    private List<String> aiVoiceItemColumns() {
        return Arrays.asList(
                "id", "created_at", "batch_id", "source_mode", "source_sequence", "raw_text", "movement_type", "qty", "unit", "project_hint", "device_id",
                "speech_alternatives", "speech_confidence", "parsed_query", "extracted_product_phrase",
                "extracted_project_phrase", "extracted_note", "ai_source", "matched_termek_id",
                "matched_termek_nev", "matched_munka_id", "matched_munkanev", "product_confidence",
                "project_confidence", "confidence", "review_termek_id", "review_termek_nev",
                "review_munka_id", "review_munkanev", "review_qty", "review_unit", "status",
                "review_note", "reviewed_at", "reviewed_by");
    }

    public int aiVoiceBatchBeiras(Map<String, Object> request, Map<String, Object> extracted, int itemCount) {
        Map<String, Object> safeRequest = request == null ? new HashMap<>() : request;
        Map<String, Object> safeExtracted = extracted == null ? new HashMap<>() : extracted;
        String sql = "INSERT INTO ai_voice_batch(raw_text, movement_type, project_hint, device_id, speech_alternatives, speech_confidence, extracted_project_phrase, extracted_note, ai_source, item_count, status) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, aiString(safeRequest.get("raw_text")));
            ps.setString(2, aiFirstNonBlank(aiString(safeExtracted.get("movement")).toUpperCase(Locale.ROOT),
                    aiString(safeRequest.get("movement_type")).toUpperCase(Locale.ROOT), "KI"));
            String projectHint = aiFirstNonBlank(aiString(safeExtracted.get("project_phrase")), aiString(safeRequest.get("project_hint")));
            ps.setString(3, projectHint.isEmpty() ? null : projectHint);
            String deviceId = aiString(safeRequest.get("device_id"));
            ps.setString(4, deviceId.isEmpty() ? null : deviceId);
            String speechAlternatives = aiSerializeAlternatives(safeRequest.get("speech_alternatives"));
            ps.setString(5, speechAlternatives == null || speechAlternatives.isEmpty() ? null : speechAlternatives);
            ps.setDouble(6, aiDouble(safeRequest.get("speech_confidence"), 0.0));
            ps.setString(7, projectHint.isEmpty() ? null : projectHint);
            String note = aiString(safeExtracted.get("note"));
            ps.setString(8, note.isEmpty() ? null : note);
            ps.setString(9, aiFirstNonBlank(aiString(safeExtracted.get("ai_source")), "fallback"));
            ps.setInt(10, Math.max(itemCount, 0));
            ps.setString(11, "PROCESSING");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiVoiceBatchBeiras hiba", ex);
        }
        return -1;
    }

    public void aiVoiceBatchStatusFrissit(int batchId, String status, int itemCount) {
        String sql = "UPDATE ai_voice_batch SET status=?, item_count=? WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, aiFirstNonBlank(status, "PROCESSING"));
            ps.setInt(2, Math.max(itemCount, 0));
            ps.setInt(3, batchId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiVoiceBatchStatusFrissit hiba", ex);
        }
    }

    public int aiVoiceItemBeiras(String rawText, String movementType, Double qty, String unit) {
        Map<String, Object> request = new HashMap<>();
        request.put("raw_text", rawText);
        request.put("movement_type", movementType);
        request.put("qty", qty);
        request.put("unit", unit);
        Map<String, Object> fallback = aiParsoltTetel(rawText, movementType, qty, unit);
        fallback.put("product_phrase", fallback.get("query"));
        fallback.put("project_phrase", "");
        fallback.put("ai_source", "legacy");
        return aiVoiceItemBeiras(request, fallback);
    }

    public int aiVoiceItemBeiras(Map<String, Object> request, Map<String, Object> extracted) {
        Map<String, Object> safeRequest = request == null ? new HashMap<>() : request;
        Map<String, Object> safeExtracted = extracted == null ? new HashMap<>() : extracted;

        Integer batchId = aiInteger(safeRequest.get("batch_id"));
        String sourceMode = aiFirstNonBlank(aiString(safeRequest.get("source_mode")), "SINGLE");
        Integer sourceSequence = aiInteger(safeRequest.get("source_sequence"));
        String rawText = aiString(safeRequest.get("raw_text"));
        String movement = aiFirstNonBlank(aiString(safeExtracted.get("movement")).toUpperCase(Locale.ROOT),
                aiString(safeRequest.get("movement_type")).toUpperCase(Locale.ROOT), "KI");
        double qty = aiDouble(safeExtracted.get("qty"), aiDouble(safeRequest.get("qty"), 1.0));
        if (qty <= 0) {
            qty = 1.0;
        }
        String unit = aiFirstNonBlank(aiString(safeExtracted.get("unit")), aiString(safeRequest.get("unit")), "db");
        String projectHint = aiString(safeRequest.get("project_hint"));
        String deviceId = aiString(safeRequest.get("device_id"));
        String parsedQuery = aiFirstNonBlank(aiString(safeExtracted.get("normalized_text")), aiNormalizeText(rawText));
        String productPhrase = aiFirstNonBlank(aiString(safeExtracted.get("product_phrase")), parsedQuery, rawText);
        String projectPhrase = aiFirstNonBlank(aiString(safeExtracted.get("project_phrase")), projectHint);
        String extractedNote = aiString(safeExtracted.get("note"));
        String aiSource = aiFirstNonBlank(aiString(safeExtracted.get("ai_source")), "fallback");
        Double speechConfidence = aiDouble(safeRequest.get("speech_confidence"), 0.0);
        String speechAlternatives = aiSerializeAlternatives(safeRequest.get("speech_alternatives"));

        Integer explicitTermekId = aiInteger(safeExtracted.get("matched_termek_id"));
        Integer explicitMunkaId = aiInteger(safeExtracted.get("matched_munka_id"));

        Map<String, Object> termekMatch;
        if (explicitTermekId != null && explicitTermekId > 0 && !aiTermekNevById(explicitTermekId).isEmpty()) {
            termekMatch = new HashMap<>();
            termekMatch.put("termek_id", explicitTermekId);
            termekMatch.put("termek_nev", aiTermekNevById(explicitTermekId));
            termekMatch.put("confidence", Math.max(
                    aiDouble(safeExtracted.get("product_confidence"),
                            aiDouble(safeExtracted.get("confidence"), 0.0)),
                    0.85));
        } else {
            termekMatch = aiLegjobbTermek(productPhrase);
        }

        Map<String, Object> munkaMatch;
        if (explicitMunkaId != null && explicitMunkaId > 0 && !aiMunkaNevById(explicitMunkaId).isEmpty()) {
            munkaMatch = new HashMap<>();
            munkaMatch.put("munka_id", explicitMunkaId);
            munkaMatch.put("munkanev", aiMunkaNevById(explicitMunkaId));
            munkaMatch.put("confidence", Math.max(
                    aiDouble(safeExtracted.get("project_confidence"),
                            aiDouble(safeExtracted.get("confidence"), 0.0)),
                    0.85));
        } else {
            munkaMatch = aiLegjobbMunka(projectPhrase);
        }

        Integer matchedTermekId = aiInteger(termekMatch.get("termek_id"));
        Integer matchedMunkaId = aiInteger(munkaMatch.get("munka_id"));
        String matchedTermekNev = aiString(termekMatch.get("termek_nev"));
        String matchedMunkanev = aiString(munkaMatch.get("munkanev"));
        double productConfidence = aiDouble(termekMatch.get("confidence"), 0.0);
        double projectConfidence = aiDouble(munkaMatch.get("confidence"), 0.0);
        double overallConfidence = Math.max(productConfidence, projectConfidence);

        String sql = "INSERT INTO ai_voice_item("
                + "batch_id, source_mode, source_sequence, raw_text, movement_type, qty, unit, project_hint, device_id, speech_alternatives, speech_confidence, "
                + "parsed_query, extracted_product_phrase, extracted_project_phrase, extracted_note, ai_source, "
                + "matched_termek_id, matched_termek_nev, matched_munka_id, matched_munkanev, product_confidence, project_confidence, confidence, "
                + "review_termek_id, review_termek_nev, review_munka_id, review_munkanev, review_qty, review_unit, status)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, 'PENDING')";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (batchId == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, batchId);
            }
            ps.setString(2, sourceMode);
            if (sourceSequence == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, sourceSequence);
            }
            ps.setString(4, rawText);
            ps.setString(5, movement);
            ps.setDouble(6, qty);
            ps.setString(7, unit);
            ps.setString(8, projectHint.isEmpty() ? null : projectHint);
            ps.setString(9, deviceId.isEmpty() ? null : deviceId);
            ps.setString(10, speechAlternatives == null || speechAlternatives.isEmpty() ? null : speechAlternatives);
            ps.setDouble(11, speechConfidence == null ? 0.0 : speechConfidence);
            ps.setString(12, parsedQuery.isEmpty() ? null : parsedQuery);
            ps.setString(13, productPhrase.isEmpty() ? null : productPhrase);
            ps.setString(14, projectPhrase.isEmpty() ? null : projectPhrase);
            ps.setString(15, extractedNote.isEmpty() ? null : extractedNote);
            ps.setString(16, aiSource);
            if (matchedTermekId == null) {
                ps.setNull(17, java.sql.Types.INTEGER);
            } else {
                ps.setInt(17, matchedTermekId);
            }
            ps.setString(18, matchedTermekNev.isEmpty() ? null : matchedTermekNev);
            if (matchedMunkaId == null) {
                ps.setNull(19, java.sql.Types.INTEGER);
            } else {
                ps.setInt(19, matchedMunkaId);
            }
            ps.setString(20, matchedMunkanev.isEmpty() ? null : matchedMunkanev);
            ps.setDouble(21, productConfidence);
            ps.setDouble(22, projectConfidence);
            ps.setDouble(23, overallConfidence);
            if (matchedTermekId == null) {
                ps.setNull(24, java.sql.Types.INTEGER);
            } else {
                ps.setInt(24, matchedTermekId);
            }
            ps.setString(25, matchedTermekNev.isEmpty() ? null : matchedTermekNev);
            if (matchedMunkaId == null) {
                ps.setNull(26, java.sql.Types.INTEGER);
            } else {
                ps.setInt(26, matchedMunkaId);
            }
            ps.setString(27, matchedMunkanev.isEmpty() ? null : matchedMunkanev);
            ps.setDouble(28, qty);
            ps.setString(29, unit);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiVoiceItemBeiras hiba", ex);
        }
        return -1;
    }

    public List<Map<String, Object>> aiPendingLista() {
        return lekerAdatok("ai_voice_item", aiVoiceItemColumns(),
                "WHERE status='PENDING' ORDER BY IFNULL(batch_id, id) DESC, IFNULL(source_sequence, id) ASC, id ASC");
    }

    public Map<String, Object> aiVoiceItemReszlet(int id) {
        List<Map<String, Object>> rows = lekerAdatok("ai_voice_item", aiVoiceItemColumns(),
                "WHERE id='" + id + "' LIMIT 1");
        return rows.isEmpty() ? new HashMap<>() : rows.get(0);
    }

    private String aiTermekNevById(Integer termekId) {
        if (termekId == null || termekId <= 0) {
            return "";
        }
        return aiString(Leker("termekek", "nev", "WHERE id='" + termekId + "'"));
    }

    private String aiMunkaNevById(Integer munkaId) {
        if (munkaId == null || munkaId <= 0) {
            return "";
        }
        return aiString(Leker("munkak", "munkanev", "WHERE id='" + munkaId + "'"));
    }

    public boolean aiVoiceItemReviewMentes(int id, Integer reviewTermekId, Integer reviewMunkaId, Double reviewQty, String reviewUnit) {
        String reviewTermekNev = aiTermekNevById(reviewTermekId);
        String reviewMunkaNev = aiMunkaNevById(reviewMunkaId);
        String sql = "UPDATE ai_voice_item SET review_termek_id=?, review_termek_nev=?, review_munka_id=?, review_munkanev=?, review_qty=?, review_unit=? WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (reviewTermekId == null || reviewTermekId <= 0) {
                ps.setNull(1, java.sql.Types.INTEGER);
                ps.setNull(2, java.sql.Types.VARCHAR);
            } else {
                ps.setInt(1, reviewTermekId);
                ps.setString(2, reviewTermekNev);
            }
            if (reviewMunkaId == null || reviewMunkaId <= 0) {
                ps.setNull(3, java.sql.Types.INTEGER);
                ps.setNull(4, java.sql.Types.VARCHAR);
            } else {
                ps.setInt(3, reviewMunkaId);
                ps.setString(4, reviewMunkaNev);
            }
            if (reviewQty == null || reviewQty <= 0) {
                ps.setNull(5, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(5, reviewQty);
            }
            String safeUnit = aiFirstNonBlank(reviewUnit, "");
            if (safeUnit.isEmpty()) {
                ps.setNull(6, java.sql.Types.VARCHAR);
            } else {
                ps.setString(6, safeUnit);
            }
            ps.setInt(7, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiVoiceItemReviewMentes hiba", ex);
            return false;
        }
    }

    public void aiReject(int id, String reviewer, String note) {
        String sql = "UPDATE ai_voice_item SET status='REJECTED', review_note=?, reviewed_at=NOW(), reviewed_by=? WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, note == null ? "" : note);
            ps.setString(2, reviewer == null ? "local" : reviewer);
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "aiReject hiba", ex);
        }
    }

    public boolean aiApprove(int id, String reviewer, String note, Integer reviewTermekId, Integer reviewMunkaId, Double reviewQty, String reviewUnit) {
        aiVoiceItemReviewMentes(id, reviewTermekId, reviewMunkaId, reviewQty, reviewUnit);
        return aiApprove(id, reviewer, note);
    }

    public boolean aiApprove(int id, String reviewer, String note) {
        String selectSql = "SELECT movement_type, "
                + "COALESCE(review_termek_id, matched_termek_id) AS termek_id, "
                + "COALESCE(review_munka_id, matched_munka_id) AS munka_id, "
                + "COALESCE(review_qty, qty) AS review_qty, "
                + "COALESCE(NULLIF(review_unit,''), unit) AS review_unit, "
                + "raw_text, parsed_query, extracted_product_phrase, extracted_project_phrase, project_hint "
                + "FROM ai_voice_item WHERE id=? AND status='PENDING'";
        String updateSql = "UPDATE ai_voice_item SET status='APPROVED', review_note=?, reviewed_at=NOW(), reviewed_by=? WHERE id=?";

        Connection conn = null;
        try {
            conn = getConnection();
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                psSelect.setInt(1, id);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        conn.setAutoCommit(originalAutoCommit);
                        return false;
                    }
                    Integer termekId = aiInteger(rs.getObject("termek_id"));
                    Integer munkaId = aiInteger(rs.getObject("munka_id"));
                    double qty = aiDouble(rs.getObject("review_qty"), 0.0);
                    String unit = aiFirstNonBlank(aiString(rs.getObject("review_unit")), "db");
                    String movementType = aiFirstNonBlank(aiString(rs.getObject("movement_type")).toUpperCase(Locale.ROOT), "KI");
                    if (termekId == null || termekId <= 0 || munkaId == null || munkaId <= 0 || qty <= 0) {
                        conn.rollback();
                        conn.setAutoCommit(originalAutoCommit);
                        return false;
                    }

                    aiKonyvelRaktarMozgas(conn, termekId, munkaId, movementType, qty, unit, reviewer);
                    aiTanulJovahagyottTetel(conn, rs, termekId, munkaId);

                    try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
                        psUpdate.setString(1, note == null ? "" : note);
                        psUpdate.setString(2, reviewer == null ? "local" : reviewer);
                        psUpdate.setInt(3, id);
                        psUpdate.executeUpdate();
                    }
                    conn.commit();
                    conn.setAutoCommit(originalAutoCommit);
                    return true;
                }
            } catch (Exception ex) {
                conn.rollback();
                conn.setAutoCommit(originalAutoCommit);
                throw ex;
            }
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "aiApprove hiba", ex);
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignore) {
                }
            }
        }
    }

    private int aiKovetkezoTid(Connection conn, int tipus) throws SQLException {
        String sql = "SELECT IFNULL(MAX(Tid), 0) AS max_tid FROM raktar_tortenet WHERE tipus=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tipus);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("max_tid") + 1;
                }
            }
        }
        return 1;
    }

    private void aiKonyvelRaktarMozgas(Connection conn, int termekId, int munkaId, String movementType,
            double qty, String unit, String reviewer) throws SQLException {
        String termekNev = aiTermekNevById(termekId);
        if (termekNev.isEmpty()) {
            throw new SQLException("Hiányzó termék név az AI könyveléshez.");
        }

        int tipus = "BE".equalsIgnoreCase(movementType) ? 1 : 2;
        int tid = aiKovetkezoTid(conn, tipus);
        String defaultUnit = aiFirstNonBlank(Leker("termekek", "egyseg", "WHERE id='" + termekId + "'"), "db");
        String hasznaltUnit = aiFirstNonBlank(unit, defaultUnit);
        double atvalto = aiDouble(Leker("termekek", "atvalto", "WHERE id='" + termekId + "'"), 1.0);
        if (atvalto <= 0) {
            atvalto = 1.0;
        }
        double quantityForInventory = qty;
        if (!hasznaltUnit.equalsIgnoreCase(defaultUnit)) {
            quantityForInventory = qty / atvalto;
        }

        String leltarInfoSql = "SELECT id, beszallito, mennyiseg FROM leltar WHERE termek_nev=? ORDER BY mennyiseg DESC, id ASC";
        String osszLeltarSql = "SELECT IFNULL(SUM(mennyiseg), 0) AS ossz FROM leltar WHERE termek_nev=?";
        String leltarId = "";
        String beszId = "1";
        String beszNev = "AI bemondás";
        double leltarMenny = 0.0;
        try (PreparedStatement ps = conn.prepareStatement(leltarInfoSql)) {
            ps.setString(1, termekNev);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    leltarId = aiString(rs.getObject("id"));
                    beszId = aiFirstNonBlank(aiString(rs.getObject("beszallito")), "1");
                    leltarMenny = aiDouble(rs.getObject("mennyiseg"), 0.0);
                }
            }
        }
        double teljesKeszlet = 0.0;
        try (PreparedStatement ps = conn.prepareStatement(osszLeltarSql)) {
            ps.setString(1, termekNev);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    teljesKeszlet = rs.getDouble("ossz");
                }
            }
        }
        String lookupBeszNev = aiString(Leker("beszallitok", "Nev", "WHERE id='" + beszId + "'"));
        if (!lookupBeszNev.isEmpty()) {
            beszNev = lookupBeszNev;
        }

        double netto = 0.0;
        double brutto = 0.0;
        String arSql = "SELECT IFNULL(netto_ar,0) AS netto_ar, IFNULL(brutto_ar,0) AS brutto_ar FROM termek_arak WHERE termekid=? ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(arSql)) {
            ps.setInt(1, termekId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    netto = aiDouble(rs.getObject("netto_ar"), 0.0);
                    brutto = aiDouble(rs.getObject("brutto_ar"), 0.0);
                }
            }
        }

        String insertTortenet = "INSERT INTO raktar_tortenet(Tid, beszallito, datum, termekNev, egyseg, mennyiseg, netto_ar, brutto_ar, ossz_netto, ossz_brutto, elotteLeltar, afa, munka, szall_kolt, tipus, feltolto) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement psInsert = conn.prepareStatement(insertTortenet)) {
            psInsert.setInt(1, tid);
            psInsert.setString(2, beszNev);
            psInsert.setDate(3, new java.sql.Date(Calendar.getInstance().getTimeInMillis()));
            psInsert.setString(4, termekNev);
            psInsert.setString(5, hasznaltUnit);
            psInsert.setDouble(6, qty);
            psInsert.setDouble(7, netto);
            psInsert.setDouble(8, brutto);
            psInsert.setDouble(9, netto * qty);
            psInsert.setDouble(10, brutto * qty);
            psInsert.setDouble(11, teljesKeszlet);
            psInsert.setInt(12, Funkciok.SzovegSzamma(Leker("beallitasok", "ertek", "WHERE megnevezes='Afa'")));
            psInsert.setInt(13, munkaId);
            psInsert.setDouble(14, 0.0);
            psInsert.setInt(15, tipus);
            psInsert.setString(16, reviewer == null ? "AI mobil" : reviewer);
            psInsert.executeUpdate();
        }

        if (leltarId.isEmpty()) {
            String insertLeltarSql = "INSERT INTO leltar(termek_nev, mennyiseg, beszallito) VALUES(?, ?, ?)";
            try (PreparedStatement psInsert = conn.prepareStatement(insertLeltarSql, Statement.RETURN_GENERATED_KEYS)) {
                psInsert.setString(1, termekNev);
                psInsert.setDouble(2, "BE".equalsIgnoreCase(movementType) ? quantityForInventory : 0.0);
                psInsert.setString(3, beszId);
                psInsert.executeUpdate();
                try (ResultSet rs = psInsert.getGeneratedKeys()) {
                    if (rs.next()) {
                        leltarId = String.valueOf(rs.getInt(1));
                    }
                }
            }
            leltarMenny = "BE".equalsIgnoreCase(movementType) ? quantityForInventory : 0.0;
        }

        double ujLeltar = "BE".equalsIgnoreCase(movementType)
                ? leltarMenny + quantityForInventory
                : leltarMenny - quantityForInventory;
        String updateSql = "UPDATE leltar SET mennyiseg=? WHERE id=?";
        try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
            psUpdate.setDouble(1, ujLeltar);
            psUpdate.setString(2, leltarId);
            psUpdate.executeUpdate();
        }
    }

    public void initMobileApiTables() {
        String annotationSql = "CREATE TABLE IF NOT EXISTS mobile_document_annotation ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "munka_id INT NOT NULL, "
                + "document_id VARCHAR(190) NOT NULL, "
                + "document_name VARCHAR(255) DEFAULT NULL, "
                + "page_number INT DEFAULT NULL, "
                + "anchor_x DECIMAL(10,4) DEFAULT NULL, "
                + "anchor_y DECIMAL(10,4) DEFAULT NULL, "
                + "note VARCHAR(1000) NOT NULL, "
                + "created_by VARCHAR(120) NOT NULL, "
                + "KEY ix_mobile_doc_ann_doc (document_id), "
                + "KEY ix_mobile_doc_ann_job (munka_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(annotationSql);
            stmt.execute("ALTER TABLE mobile_document_annotation CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "initMobileApiTables hiba", ex);
        }
    }

    public Map<String, Object> mobileKeresAlkalmazott(String nev) {
        Map<String, Object> row = new HashMap<>();
        String sql = "SELECT id, Nev FROM alkalmazottak WHERE LOWER(Nev)=LOWER(?) LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nev == null ? "" : nev.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    row.put("id", rs.getInt("id"));
                    row.put("nev", rs.getString("Nev"));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "mobileKeresAlkalmazott hiba", ex);
        }
        return row;
    }

    public List<Map<String, Object>> mobileMunkak(String query) {
        List<Map<String, Object>> rows = new ArrayList<>();
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String sql = "SELECT m.id, m.munkanev, m.munkacime, m.allapot, m.hozzaDatum, m.elkezdve, m.befejezve, "
                + "m.bevetel, m.munkatav, m.pluszkm, m.mappa_nev, g.nev AS general_nev, "
                + "(SELECT COUNT(*) FROM dokumentumok d WHERE d.munka=m.id) AS dokumentum_db, "
                + "(SELECT COUNT(*) FROM rajzok r WHERE r.munkaid=m.id) AS rajz_db "
                + "FROM munkak m "
                + "LEFT JOIN general_kivitelezok g ON g.id=m.general "
                + "WHERE m.allapot IN ('1','2','3') "
                + "AND (?='' OR LOWER(m.munkanev) LIKE ? OR LOWER(m.munkacime) LIKE ?) "
                + "ORDER BY CASE WHEN m.allapot='2' THEN 0 WHEN m.allapot='1' THEN 1 ELSE 2 END, m.munkanev ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + normalizedQuery + "%";
            ps.setString(1, normalizedQuery);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", rs.getInt("id"));
                    row.put("munkanev", rs.getString("munkanev"));
                    row.put("munkacime", rs.getString("munkacime"));
                    row.put("allapot", rs.getString("allapot"));
                    row.put("hozzaDatum", rs.getObject("hozzaDatum"));
                    row.put("elkezdve", rs.getObject("elkezdve"));
                    row.put("befejezve", rs.getObject("befejezve"));
                    row.put("bevetel", rs.getObject("bevetel"));
                    row.put("munkatav", rs.getObject("munkatav"));
                    row.put("pluszkm", rs.getObject("pluszkm"));
                    row.put("mappa_nev", rs.getString("mappa_nev"));
                    row.put("general_nev", rs.getString("general_nev"));
                    row.put("dokumentum_db", rs.getInt("dokumentum_db"));
                    row.put("rajz_db", rs.getInt("rajz_db"));
                    rows.add(row);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "mobileMunkak hiba", ex);
        }
        return rows;
    }

    public Map<String, Object> mobileMunkaReszlet(int munkaId) {
        String sql = "SELECT m.id, m.munkanev, m.munkacime, m.allapot, m.hozzaDatum, m.elkezdve, m.befejezve, "
                + "m.bevetel, m.munkatav, m.pluszkm, m.mappa_nev, m.epulet_nev, g.nev AS general_nev, "
                + "(SELECT COUNT(*) FROM dokumentumok d WHERE d.munka=m.id) AS dokumentum_db, "
                + "(SELECT COUNT(*) FROM rajzok r WHERE r.munkaid=m.id) AS rajz_db "
                + "FROM munkak m LEFT JOIN general_kivitelezok g ON g.id=m.general WHERE m.id=? LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, munkaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", rs.getInt("id"));
                    row.put("munkanev", rs.getString("munkanev"));
                    row.put("munkacime", rs.getString("munkacime"));
                    row.put("allapot", rs.getString("allapot"));
                    row.put("hozzaDatum", rs.getObject("hozzaDatum"));
                    row.put("elkezdve", rs.getObject("elkezdve"));
                    row.put("befejezve", rs.getObject("befejezve"));
                    row.put("bevetel", rs.getObject("bevetel"));
                    row.put("munkatav", rs.getObject("munkatav"));
                    row.put("pluszkm", rs.getObject("pluszkm"));
                    row.put("mappa_nev", rs.getString("mappa_nev"));
                    row.put("epulet_nev", rs.getString("epulet_nev"));
                    row.put("general_nev", rs.getString("general_nev"));
                    row.put("dokumentum_db", rs.getInt("dokumentum_db"));
                    row.put("rajz_db", rs.getInt("rajz_db"));
                    return row;
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "mobileMunkaReszlet hiba", ex);
        }
        return new HashMap<>();
    }

    public List<Map<String, Object>> mobileMunkaDokumentumTipusok(int munkaId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        String sql = "SELECT fajlnev, tipus FROM dokumentumok WHERE munka=? ORDER BY tipus ASC, fajlnev ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, munkaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("fajlnev", rs.getString("fajlnev"));
                    row.put("tipus", rs.getInt("tipus"));
                    rows.add(row);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "mobileMunkaDokumentumTipusok hiba", ex);
        }
        return rows;
    }

    public List<Map<String, Object>> mobileDokumentumMegjegyzesek(String documentId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        String sql = "SELECT id, created_at, munka_id, document_id, document_name, page_number, anchor_x, anchor_y, note, created_by "
                + "FROM mobile_document_annotation WHERE document_id=? ORDER BY created_at DESC, id DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, documentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", rs.getInt("id"));
                    row.put("created_at", rs.getObject("created_at"));
                    row.put("munka_id", rs.getInt("munka_id"));
                    row.put("document_id", rs.getString("document_id"));
                    row.put("document_name", rs.getString("document_name"));
                    row.put("page_number", rs.getObject("page_number"));
                    row.put("anchor_x", rs.getObject("anchor_x"));
                    row.put("anchor_y", rs.getObject("anchor_y"));
                    row.put("note", rs.getString("note"));
                    row.put("created_by", rs.getString("created_by"));
                    rows.add(row);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "mobileDokumentumMegjegyzesek hiba", ex);
        }
        return rows;
    }

    public int mobileDokumentumMegjegyzesLetrehoz(int munkaId, String documentId, String documentName,
            Integer pageNumber, Double anchorX, Double anchorY, String note, String createdBy) {
        String sql = "INSERT INTO mobile_document_annotation(munka_id, document_id, document_name, page_number, anchor_x, anchor_y, note, created_by) "
                + "VALUES(?,?,?,?,?,?,?,?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, munkaId);
            ps.setString(2, documentId);
            ps.setString(3, documentName);
            if (pageNumber == null || pageNumber < 1) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setInt(4, pageNumber);
            }
            if (anchorX == null) {
                ps.setNull(5, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(5, anchorX);
            }
            if (anchorY == null) {
                ps.setNull(6, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(6, anchorY);
            }
            ps.setString(7, note == null ? "" : note.trim());
            ps.setString(8, aiFirstNonBlank(createdBy, "mobile"));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "mobileDokumentumMegjegyzesLetrehoz hiba", ex);
        }
        return -1;
    }

    private String getAlias(String column) {
        // Ellenőrizzük, hogy szerepel-e alias (AS) a kifejezésben, figyelembe véve a nagybetűket
        String lower = column.toLowerCase();
        int index = lower.indexOf(" as ");
        if (index != -1) {
            return column.substring(index + 4).trim();
        } else {
            return column.trim();
        }
    }
}
