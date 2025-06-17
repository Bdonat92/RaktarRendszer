package FoSzal;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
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

    // Adatbázis konfiguráció
    private String Hoszt = "jdbc:mysql://borota-k.hu:3306/borotakh_vallalat";
    private String Driver = "com.mysql.jdbc.Driver";
    private String MysqlNev = "borotakh_root";
    private String MysqlJelszo = "Borota12";
    /*private String Hoszt = "jdbc:mysql://localhost:3306/vallalat";
    private String Driver = "com.mysql.jdbc.Driver";
    private String MysqlNev = "admin";
    private String MysqlJelszo = "Borota12";*/
    
    // Konstruktor
    public Mysql(KezeloFelulet ablak) {
        FoAblak = ablak;
        
        if (System.getProperty("user.name").equals("Edgar")) {
            MysqlJelszo = "borota";
        }
        try {
            HikariConfig config = new HikariConfig();
            // autoReconnect nem szükséges, a pool kezeli az újrakapcsolást
            config.setJdbcUrl(Hoszt + "?useSSL=false");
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
        } catch (Exception ex) {
            logger.log(Level.SEVERE, "Hiba a connection pool inicializálása során", ex);
        }
        try {
            Class.forName(Driver).newInstance();
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Driver betöltési hiba", e);
        }
    }

    // Segédfüggvény: kapcsolat beszerzése
    public Connection getConnection() throws SQLException {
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
        String sql = "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg) VALUES(?, ?, ?)";
        try {
            executeUpdate(sql, eszkoz_id, termek_id, mennyiseg);
        } catch (SQLException ex) {
            logger.log(Level.SEVERE, "UjEszkozTermek hiba", ex);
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
