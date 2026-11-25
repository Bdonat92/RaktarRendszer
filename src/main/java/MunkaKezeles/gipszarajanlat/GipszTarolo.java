package MunkaKezeles.gipszarajanlat;

import FoSzal.Mysql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gipszkarton árajánlat, norma és beállítás mentése a meglévő {@link Mysql} kapcsolaton.
 * A táblák és az alapadatok csak üres táblába kerülnek, a későbbi módosítás megmarad.
 */
public class GipszTarolo {

    private static final String KATEGORIA_RENDEZES
            = "CASE kategoria "
            + "WHEN 'Válaszfal' THEN 1 "
            + "WHEN 'Előtétfal' THEN 2 "
            + "WHEN 'Álmennyezet' THEN 3 "
            + "WHEN 'Tetőtér' THEN 4 "
            + "WHEN 'Akna' THEN 5 "
            + "WHEN 'Felületképzés' THEN 6 "
            + "WHEN 'Nyílás és élképzés' THEN 7 "
            + "WHEN 'Egyéb' THEN 8 "
            + "ELSE 100 END";

    private static final String FEJ_OSZLOPOK
            = "id, munkaid, nev, megrendelo, helyszin, datum, ervenyes_nap, utazas_km, "
            + "oradij, afa_szazalek, kedvezmeny_szazalek, megjegyzes";

    private final Mysql mysql;

    public GipszTarolo(Mysql mysql) {
        if (mysql == null) {
            throw new IllegalArgumentException("A MySQL kapcsolat hiányzik.");
        }
        this.mysql = mysql;
    }

    public void biztositTablakEsAlapadatok() {
        try (Connection conn = mysql.getConnection()) {
            sema(conn);
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (darab(conn, "SELECT COUNT(*) FROM gipsz_beallitas") == 0) {
                    beszurBeallitas(conn, alapBeallitas(conn));
                }
                if (darab(conn, "SELECT COUNT(*) FROM gipsz_norma") == 0) {
                    for (GipszNorma norma : alapNormak()) {
                        mentesNormaBelso(conn, norma);
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                visszaAutoCommit(conn, auto);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A gipsz táblák biztosítása sikertelen: " + ex.getMessage(), ex);
        }
        GipszSzamitas.frissitNormak(lekerNormak());
    }

    public GipszBeallitas beallitas() {
        biztositTablakEsAlapadatok();
        try (Connection conn = mysql.getConnection()) {
            GipszBeallitas meglevo = olvasBeallitas(conn);
            if (meglevo != null) {
                return meglevo;
            }
            return alapBeallitas(conn);
        } catch (SQLException ex) {
            throw new IllegalStateException("A gipsz beállítás olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public void mentesBeallitas(GipszBeallitas beallitas) {
        if (beallitas == null) {
            throw new IllegalArgumentException("A beállítás hiányzik.");
        }
        biztositTablakEsAlapadatok();
        try (Connection conn = mysql.getConnection()) {
            if (beallitas.id <= 0) {
                GipszBeallitas meglevo = olvasBeallitas(conn);
                if (meglevo != null) {
                    beallitas.id = meglevo.id;
                }
            }
            if (beallitas.id > 0) {
                String sql = "UPDATE gipsz_beallitas SET oradij=?, magassag_viszonyitas_m=?, magassag_potlek=?, "
                        + "magassag_plafon_m=?, tavolsag_viszonyitas_m=?, tavolsag_potlek=?, tavolsag_plafon_m=?, "
                        + "utazas_km_per_ora=?, afa_szazalek=? WHERE id=?";
                int frissult;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    beallitasParameterek(ps, beallitas);
                    ps.setInt(10, beallitas.id);
                    frissult = ps.executeUpdate();
                }
                if (frissult == 0) {
                    beallitas.id = 0;
                    beszurBeallitas(conn, beallitas);
                }
            } else {
                beszurBeallitas(conn, beallitas);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A gipsz beállítás mentése sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** Aktív normák, kategória majd sorrend szerint, anyagokkal. */
    public List<GipszNorma> normak() {
        List<GipszNorma> aktiv = new ArrayList<>();
        for (GipszNorma norma : mindenNorma()) {
            if (norma.aktiv) {
                aktiv.add(norma);
            }
        }
        return aktiv;
    }

    /** Szerkesztőlista, az inaktív normák is benne vannak. */
    public List<GipszNorma> mindenNorma() {
        biztositTablakEsAlapadatok();
        List<GipszNorma> lista = lekerNormak();
        GipszSzamitas.frissitNormak(lista);
        return new ArrayList<>(lista);
    }

    /** Új norma, ha az id 0, különben frissítés. Az anyagokat cseréli. */
    public void mentesNorma(GipszNorma norma) {
        if (norma == null) {
            throw new IllegalArgumentException("A norma hiányzik.");
        }
        biztositTablakEsAlapadatok();
        try (Connection conn = mysql.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                mentesNormaBelso(conn, norma);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                visszaAutoCommit(conn, auto);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A norma mentése sikertelen: " + ex.getMessage(), ex);
        }
        GipszSzamitas.frissitNormak(lekerNormak());
    }

    /** A teljes fát menti, és visszaadja az árajánlat id-ját. */
    public int mentesArajanlat(GipszArajanlat arajanlat) {
        if (arajanlat == null) {
            throw new IllegalArgumentException("Az árajánlat hiányzik.");
        }
        biztositTablakEsAlapadatok();
        int regiId = arajanlat.id;
        try (Connection conn = mysql.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int id = mentesFej(conn, arajanlat);
                torolFa(conn, id);
                mentesFa(conn, id, arajanlat);
                conn.commit();
                arajanlat.id = id;
                return id;
            } catch (SQLException ex) {
                conn.rollback();
                arajanlat.id = regiId;
                throw ex;
            } finally {
                visszaAutoCommit(conn, auto);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Az árajánlat mentése sikertelen: " + ex.getMessage(), ex);
        }
    }

    public GipszArajanlat betolt(int id) {
        if (id <= 0) {
            return null;
        }
        biztositTablakEsAlapadatok();
        try (Connection conn = mysql.getConnection()) {
            GipszArajanlat arajanlat = olvasFej(conn, id);
            if (arajanlat == null) {
                return null;
            }
            arajanlat.helyisegek = olvasHelyisegek(conn, id);
            return arajanlat;
        } catch (SQLException ex) {
            throw new IllegalStateException("Az árajánlat betöltése sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** Fejadatok id, név és dátum szerint, helyiségek nélkül. */
    public List<GipszArajanlat> fejek() {
        biztositTablakEsAlapadatok();
        String sql = "SELECT " + FEJ_OSZLOPOK + " FROM gipsz_arajanlat ORDER BY id DESC";
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<GipszArajanlat> lista = new ArrayList<>();
            while (rs.next()) {
                GipszArajanlat arajanlat = olvasFejSor(rs);
                arajanlat.helyisegek = new ArrayList<>();
                lista.add(arajanlat);
            }
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("Az árajánlatok olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** Friss beállítás és a teljes normakatalógus alapján számol. */
    public GipszSzamitasEredmeny szamol(GipszArajanlat arajanlat) {
        return GipszSzamitas.szamol(arajanlat, beallitas(), mindenNorma());
    }

    private void sema(Connection conn) throws SQLException {
        String[] tablak = new String[]{
            "CREATE TABLE IF NOT EXISTS gipsz_beallitas ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "oradij DOUBLE NOT NULL DEFAULT 7500, "
            + "magassag_viszonyitas_m DOUBLE NOT NULL DEFAULT 3, "
            + "magassag_potlek DOUBLE NOT NULL DEFAULT 0.08, "
            + "magassag_plafon_m DOUBLE NOT NULL DEFAULT 8, "
            + "tavolsag_viszonyitas_m DOUBLE NOT NULL DEFAULT 15, "
            + "tavolsag_potlek DOUBLE NOT NULL DEFAULT 0.05, "
            + "tavolsag_plafon_m DOUBLE NOT NULL DEFAULT 80, "
            + "utazas_km_per_ora DOUBLE NOT NULL DEFAULT 60, "
            + "afa_szazalek DOUBLE NOT NULL DEFAULT 27"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_norma ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "kategoria VARCHAR(80) NOT NULL DEFAULT '', "
            + "kod VARCHAR(40) NOT NULL DEFAULT '', "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT 'm2', "
            + "ora_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "hulladek DOUBLE NOT NULL DEFAULT 0.08, "
            + "alak_szorzo DOUBLE NOT NULL DEFAULT 1, "
            + "q2_benne TINYINT(1) NOT NULL DEFAULT 0, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "aktiv TINYINT(1) NOT NULL DEFAULT 1, "
            + "oszlop_kiosztas_m DOUBLE NOT NULL DEFAULT 0, "
            + "lap_oldal INT NOT NULL DEFAULT 0, "
            + "lap_reteg INT NOT NULL DEFAULT 0, "
            + "KEY ix_gipsz_norma_lista (aktiv, sorrend)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_norma_anyag ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "norma_id INT NOT NULL, "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT '', "
            + "mennyiseg_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "egysegar DOUBLE NOT NULL DEFAULT 0, "
            + "hulladek DOUBLE NOT NULL DEFAULT 0, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "KEY ix_gipsz_norma_anyag_norma (norma_id, sorrend)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_arajanlat ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "munkaid INT NULL, "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "megrendelo VARCHAR(255) NOT NULL DEFAULT '', "
            + "helyszin VARCHAR(255) NOT NULL DEFAULT '', "
            + "datum DATE NULL, "
            + "ervenyes_nap INT NOT NULL DEFAULT 0, "
            + "utazas_km DOUBLE NOT NULL DEFAULT 0, "
            + "oradij DOUBLE NOT NULL DEFAULT 0, "
            + "afa_szazalek DOUBLE NOT NULL DEFAULT 27, "
            + "kedvezmeny_szazalek DOUBLE NOT NULL DEFAULT 0, "
            + "megjegyzes TEXT NULL, "
            + "KEY ix_gipsz_arajanlat_munka (munkaid)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_helyiseg ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "arajanlat_id INT NOT NULL, "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "belmagassag_m DOUBLE NOT NULL DEFAULT 0, "
            + "hordasi_tavolsag_m DOUBLE NOT NULL DEFAULT 0, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "KEY ix_gipsz_helyiseg_ajanlat (arajanlat_id, sorrend)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_felulet ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "helyiseg_id INT NOT NULL, "
            + "norma_id INT NOT NULL DEFAULT 0, "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "hossz_m DOUBLE NOT NULL DEFAULT 0, "
            + "magassag_m DOUBLE NOT NULL DEFAULT 0, "
            + "mennyiseg_kezi DOUBLE NULL, "
            + "munkamagassag_m DOUBLE NULL, "
            + "hordasi_tavolsag_m DOUBLE NULL, "
            + "alak_szorzo DOUBLE NOT NULL DEFAULT 0, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "KEY ix_gipsz_felulet_helyiseg (helyiseg_id, sorrend)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_nyilas ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "felulet_id INT NOT NULL, "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "szelesseg_m DOUBLE NOT NULL DEFAULT 0, "
            + "magassag_m DOUBLE NOT NULL DEFAULT 0, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "KEY ix_gipsz_nyilas_felulet (felulet_id, sorrend)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
        };
        try (Statement st = conn.createStatement()) {
            for (String sql : tablak) {
                st.execute(sql);
            }
        }
    }

    private GipszBeallitas alapBeallitas(Connection conn) {
        GipszBeallitas beallitas = new GipszBeallitas();
        beallitas.afaSzazalek = afaOlvas(conn);
        return beallitas;
    }

    private double afaOlvas(Connection conn) {
        String sql = "SELECT ertek FROM beallitasok WHERE megnevezes='Afa' LIMIT 1";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) {
                return 27;
            }
            return szamSzoveg(rs.getString(1), 27);
        } catch (SQLException ex) {
            return 27;
        }
    }

    private GipszBeallitas olvasBeallitas(Connection conn) throws SQLException {
        String sql = "SELECT id, oradij, magassag_viszonyitas_m, magassag_potlek, magassag_plafon_m, "
                + "tavolsag_viszonyitas_m, tavolsag_potlek, tavolsag_plafon_m, utazas_km_per_ora, afa_szazalek "
                + "FROM gipsz_beallitas ORDER BY id LIMIT 1";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) {
                return null;
            }
            GipszBeallitas beallitas = new GipszBeallitas();
            beallitas.id = rs.getInt("id");
            beallitas.oradij = rs.getDouble("oradij");
            beallitas.magassagViszonyitasM = rs.getDouble("magassag_viszonyitas_m");
            beallitas.magassagPotlek = rs.getDouble("magassag_potlek");
            beallitas.magassagPlafonM = rs.getDouble("magassag_plafon_m");
            beallitas.tavolsagViszonyitasM = rs.getDouble("tavolsag_viszonyitas_m");
            beallitas.tavolsagPotlek = rs.getDouble("tavolsag_potlek");
            beallitas.tavolsagPlafonM = rs.getDouble("tavolsag_plafon_m");
            beallitas.utazasKmPerOra = rs.getDouble("utazas_km_per_ora");
            beallitas.afaSzazalek = rs.getDouble("afa_szazalek");
            return beallitas;
        }
    }

    private void beszurBeallitas(Connection conn, GipszBeallitas beallitas) throws SQLException {
        String sql = "INSERT INTO gipsz_beallitas (oradij, magassag_viszonyitas_m, magassag_potlek, "
                + "magassag_plafon_m, tavolsag_viszonyitas_m, tavolsag_potlek, tavolsag_plafon_m, "
                + "utazas_km_per_ora, afa_szazalek) VALUES (?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            beallitasParameterek(ps, beallitas);
            ps.executeUpdate();
            beallitas.id = ujId(ps);
        }
    }

    private static void beallitasParameterek(PreparedStatement ps, GipszBeallitas beallitas) throws SQLException {
        ps.setDouble(1, beallitas.oradij);
        ps.setDouble(2, beallitas.magassagViszonyitasM);
        ps.setDouble(3, beallitas.magassagPotlek);
        ps.setDouble(4, beallitas.magassagPlafonM);
        ps.setDouble(5, beallitas.tavolsagViszonyitasM);
        ps.setDouble(6, beallitas.tavolsagPotlek);
        ps.setDouble(7, beallitas.tavolsagPlafonM);
        ps.setDouble(8, beallitas.utazasKmPerOra);
        ps.setDouble(9, beallitas.afaSzazalek);
    }

    private void mentesNormaBelso(Connection conn, GipszNorma norma) throws SQLException {
        if (norma.id > 0 && frissitNorma(conn, norma) == 0) {
            norma.id = 0;
        }
        if (norma.id <= 0) {
            beszurNorma(conn, norma);
        }
        torolNormaAnyagok(conn, norma.id);
        if (norma.anyagok == null) {
            return;
        }
        int sorrend = 0;
        for (GipszNormaAnyag anyag : norma.anyagok) {
            if (anyag == null) {
                continue;
            }
            anyag.normaId = norma.id;
            beszurAnyag(conn, anyag, sorrend);
            sorrend++;
        }
    }

    private int beszurNorma(Connection conn, GipszNorma norma) throws SQLException {
        String sql = "INSERT INTO gipsz_norma (kategoria, kod, nev, egyseg, ora_per_egyseg, hulladek, "
                + "alak_szorzo, q2_benne, sorrend, aktiv, oszlop_kiosztas_m, lap_oldal, lap_reteg) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            normaParameterek(ps, norma);
            ps.executeUpdate();
            norma.id = ujId(ps);
            return norma.id;
        }
    }

    private int frissitNorma(Connection conn, GipszNorma norma) throws SQLException {
        String sql = "UPDATE gipsz_norma SET kategoria=?, kod=?, nev=?, egyseg=?, ora_per_egyseg=?, hulladek=?, "
                + "alak_szorzo=?, q2_benne=?, sorrend=?, aktiv=?, oszlop_kiosztas_m=?, lap_oldal=?, lap_reteg=? "
                + "WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            normaParameterek(ps, norma);
            ps.setInt(14, norma.id);
            return ps.executeUpdate();
        }
    }

    private static void normaParameterek(PreparedStatement ps, GipszNorma norma) throws SQLException {
        ps.setString(1, ures(norma.kategoria));
        ps.setString(2, ures(norma.kod));
        ps.setString(3, ures(norma.nev));
        ps.setString(4, ures(norma.egyseg));
        ps.setDouble(5, norma.oraPerEgyseg);
        ps.setDouble(6, norma.hulladek);
        ps.setDouble(7, norma.alakSzorzo);
        ps.setBoolean(8, norma.q2Benne);
        ps.setInt(9, norma.sorrend);
        ps.setBoolean(10, norma.aktiv);
        ps.setDouble(11, norma.oszlopKiosztasM);
        ps.setInt(12, norma.lapOldal);
        ps.setInt(13, norma.lapReteg);
    }

    private void torolNormaAnyagok(Connection conn, int normaId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_norma_anyag WHERE norma_id=?")) {
            ps.setInt(1, normaId);
            ps.executeUpdate();
        }
    }

    private void beszurAnyag(Connection conn, GipszNormaAnyag anyag, int sorrend) throws SQLException {
        String sql = "INSERT INTO gipsz_norma_anyag (norma_id, nev, egyseg, mennyiseg_per_egyseg, egysegar, "
                + "hulladek, sorrend) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, anyag.normaId);
            ps.setString(2, ures(anyag.nev));
            ps.setString(3, ures(anyag.egyseg));
            ps.setDouble(4, anyag.mennyisegPerEgyseg);
            ps.setDouble(5, anyag.egysegar);
            ps.setDouble(6, anyag.hulladek);
            ps.setInt(7, sorrend);
            ps.executeUpdate();
            anyag.id = ujId(ps);
        }
    }

    private List<GipszNorma> lekerNormak() {
        try (Connection conn = mysql.getConnection()) {
            return lekerNormak(conn);
        } catch (SQLException ex) {
            throw new IllegalStateException("A normák olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    private List<GipszNorma> lekerNormak(Connection conn) throws SQLException {
        List<GipszNorma> lista = new ArrayList<>();
        String sql = "SELECT id, kategoria, kod, nev, egyseg, ora_per_egyseg, hulladek, alak_szorzo, "
                + "q2_benne, sorrend, aktiv, oszlop_kiosztas_m, lap_oldal, lap_reteg "
                + "FROM gipsz_norma ORDER BY " + KATEGORIA_RENDEZES + ", sorrend, id";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(olvasNorma(rs));
            }
        }
        if (lista.isEmpty()) {
            return lista;
        }
        Map<Integer, GipszNorma> szerintId = new HashMap<>();
        for (GipszNorma norma : lista) {
            szerintId.put(norma.id, norma);
        }
        String anyagSql = "SELECT id, norma_id, nev, egyseg, mennyiseg_per_egyseg, egysegar, hulladek "
                + "FROM gipsz_norma_anyag ORDER BY norma_id, sorrend, id";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(anyagSql)) {
            while (rs.next()) {
                GipszNormaAnyag anyag = olvasAnyag(rs);
                GipszNorma norma = szerintId.get(anyag.normaId);
                if (norma != null) {
                    norma.anyagok.add(anyag);
                }
            }
        }
        return lista;
    }

    private static GipszNorma olvasNorma(ResultSet rs) throws SQLException {
        GipszNorma norma = new GipszNorma();
        norma.id = rs.getInt("id");
        norma.kategoria = ures(rs.getString("kategoria"));
        norma.kod = ures(rs.getString("kod"));
        norma.nev = ures(rs.getString("nev"));
        norma.egyseg = ures(rs.getString("egyseg"));
        norma.oraPerEgyseg = rs.getDouble("ora_per_egyseg");
        norma.hulladek = rs.getDouble("hulladek");
        norma.alakSzorzo = rs.getDouble("alak_szorzo");
        norma.q2Benne = rs.getBoolean("q2_benne");
        norma.sorrend = rs.getInt("sorrend");
        norma.aktiv = rs.getBoolean("aktiv");
        norma.oszlopKiosztasM = rs.getDouble("oszlop_kiosztas_m");
        norma.lapOldal = rs.getInt("lap_oldal");
        norma.lapReteg = rs.getInt("lap_reteg");
        return norma;
    }

    private static GipszNormaAnyag olvasAnyag(ResultSet rs) throws SQLException {
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.id = rs.getInt("id");
        anyag.normaId = rs.getInt("norma_id");
        anyag.nev = ures(rs.getString("nev"));
        anyag.egyseg = ures(rs.getString("egyseg"));
        anyag.mennyisegPerEgyseg = rs.getDouble("mennyiseg_per_egyseg");
        anyag.egysegar = rs.getDouble("egysegar");
        anyag.hulladek = rs.getDouble("hulladek");
        return anyag;
    }

    private int mentesFej(Connection conn, GipszArajanlat arajanlat) throws SQLException {
        if (arajanlat.id > 0) {
            String sql = "UPDATE gipsz_arajanlat SET munkaid=?, nev=?, megrendelo=?, helyszin=?, datum=?, "
                    + "ervenyes_nap=?, utazas_km=?, oradij=?, afa_szazalek=?, kedvezmeny_szazalek=?, megjegyzes=? "
                    + "WHERE id=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                fejParameterek(ps, arajanlat);
                ps.setInt(12, arajanlat.id);
                if (ps.executeUpdate() > 0) {
                    return arajanlat.id;
                }
            }
        }
        String sql = "INSERT INTO gipsz_arajanlat (munkaid, nev, megrendelo, helyszin, datum, ervenyes_nap, "
                + "utazas_km, oradij, afa_szazalek, kedvezmeny_szazalek, megjegyzes) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fejParameterek(ps, arajanlat);
            ps.executeUpdate();
            arajanlat.id = ujId(ps);
            return arajanlat.id;
        }
    }

    private static void fejParameterek(PreparedStatement ps, GipszArajanlat arajanlat) throws SQLException {
        if (arajanlat.munkaid == null) {
            ps.setNull(1, Types.INTEGER);
        } else {
            ps.setInt(1, arajanlat.munkaid);
        }
        ps.setString(2, ures(arajanlat.nev));
        ps.setString(3, ures(arajanlat.megrendelo));
        ps.setString(4, ures(arajanlat.helyszin));
        if (arajanlat.datum == null) {
            ps.setNull(5, Types.DATE);
        } else {
            ps.setDate(5, arajanlat.datum);
        }
        ps.setInt(6, arajanlat.ervenyesNap);
        ps.setDouble(7, arajanlat.utazasKm);
        ps.setDouble(8, arajanlat.oradij);
        ps.setDouble(9, arajanlat.afaSzazalek);
        ps.setDouble(10, arajanlat.kedvezmenySzazalek);
        ps.setString(11, ures(arajanlat.megjegyzes));
    }

    private void torolFa(Connection conn, int arajanlatId) throws SQLException {
        String nyilas = "DELETE n FROM gipsz_nyilas n "
                + "INNER JOIN gipsz_felulet f ON f.id = n.felulet_id "
                + "INNER JOIN gipsz_helyiseg h ON h.id = f.helyiseg_id "
                + "WHERE h.arajanlat_id=?";
        String felulet = "DELETE f FROM gipsz_felulet f "
                + "INNER JOIN gipsz_helyiseg h ON h.id = f.helyiseg_id "
                + "WHERE h.arajanlat_id=?";
        String helyiseg = "DELETE FROM gipsz_helyiseg WHERE arajanlat_id=?";
        try (PreparedStatement ps = conn.prepareStatement(nyilas)) {
            ps.setInt(1, arajanlatId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(felulet)) {
            ps.setInt(1, arajanlatId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(helyiseg)) {
            ps.setInt(1, arajanlatId);
            ps.executeUpdate();
        }
    }

    private void mentesFa(Connection conn, int arajanlatId, GipszArajanlat arajanlat) throws SQLException {
        if (arajanlat.helyisegek == null) {
            return;
        }
        String helySql = "INSERT INTO gipsz_helyiseg (arajanlat_id, nev, belmagassag_m, hordasi_tavolsag_m, sorrend) "
                + "VALUES (?,?,?,?,?)";
        String felSql = "INSERT INTO gipsz_felulet (helyiseg_id, norma_id, nev, hossz_m, magassag_m, "
                + "mennyiseg_kezi, munkamagassag_m, hordasi_tavolsag_m, alak_szorzo, sorrend) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?)";
        String nySql = "INSERT INTO gipsz_nyilas (felulet_id, nev, szelesseg_m, magassag_m, sorrend) "
                + "VALUES (?,?,?,?,?)";
        for (GipszHelyiseg helyiseg : arajanlat.helyisegek) {
            if (helyiseg == null) {
                continue;
            }
            try (PreparedStatement ps = conn.prepareStatement(helySql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, arajanlatId);
                ps.setString(2, ures(helyiseg.nev));
                ps.setDouble(3, helyiseg.belmagassagM);
                ps.setDouble(4, helyiseg.hordasiTavolsagM);
                ps.setInt(5, helyiseg.sorrend);
                ps.executeUpdate();
                helyiseg.id = ujId(ps);
            }
            if (helyiseg.feluletek == null) {
                continue;
            }
            for (GipszFelulet felulet : helyiseg.feluletek) {
                if (felulet == null) {
                    continue;
                }
                try (PreparedStatement ps = conn.prepareStatement(felSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, helyiseg.id);
                    ps.setInt(2, felulet.normaId);
                    ps.setString(3, ures(felulet.nev));
                    ps.setDouble(4, felulet.hosszM);
                    ps.setDouble(5, felulet.magassagM);
                    setNullableDouble(ps, 6, felulet.mennyisegKezi);
                    setNullableDouble(ps, 7, felulet.munkamagassagM);
                    setNullableDouble(ps, 8, felulet.hordasiTavolsagM);
                    ps.setDouble(9, felulet.alakSzorzo);
                    ps.setInt(10, felulet.sorrend);
                    ps.executeUpdate();
                    felulet.id = ujId(ps);
                }
                if (felulet.nyilasok == null) {
                    continue;
                }
                int sorrend = 0;
                for (GipszNyilas nyilas : felulet.nyilasok) {
                    if (nyilas == null) {
                        continue;
                    }
                    try (PreparedStatement ps = conn.prepareStatement(nySql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, felulet.id);
                        ps.setString(2, ures(nyilas.nev));
                        ps.setDouble(3, nyilas.szelessegM);
                        ps.setDouble(4, nyilas.magassagM);
                        ps.setInt(5, sorrend);
                        ps.executeUpdate();
                        nyilas.id = ujId(ps);
                    }
                    sorrend++;
                }
            }
        }
    }

    private GipszArajanlat olvasFej(Connection conn, int id) throws SQLException {
        String sql = "SELECT " + FEJ_OSZLOPOK + " FROM gipsz_arajanlat WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return olvasFejSor(rs);
            }
        }
    }

    private static GipszArajanlat olvasFejSor(ResultSet rs) throws SQLException {
        GipszArajanlat arajanlat = new GipszArajanlat();
        arajanlat.id = rs.getInt("id");
        int munkaid = rs.getInt("munkaid");
        arajanlat.munkaid = rs.wasNull() ? null : munkaid;
        arajanlat.nev = ures(rs.getString("nev"));
        arajanlat.megrendelo = ures(rs.getString("megrendelo"));
        arajanlat.helyszin = ures(rs.getString("helyszin"));
        arajanlat.datum = rs.getDate("datum");
        arajanlat.ervenyesNap = rs.getInt("ervenyes_nap");
        arajanlat.utazasKm = rs.getDouble("utazas_km");
        arajanlat.oradij = rs.getDouble("oradij");
        arajanlat.afaSzazalek = rs.getDouble("afa_szazalek");
        arajanlat.kedvezmenySzazalek = rs.getDouble("kedvezmeny_szazalek");
        arajanlat.megjegyzes = ures(rs.getString("megjegyzes"));
        return arajanlat;
    }

    private List<GipszHelyiseg> olvasHelyisegek(Connection conn, int arajanlatId) throws SQLException {
        List<GipszHelyiseg> lista = new ArrayList<>();
        String sql = "SELECT id, nev, belmagassag_m, hordasi_tavolsag_m, sorrend FROM gipsz_helyiseg "
                + "WHERE arajanlat_id=? ORDER BY sorrend, id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, arajanlatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GipszHelyiseg helyiseg = new GipszHelyiseg();
                    helyiseg.id = rs.getInt("id");
                    helyiseg.nev = ures(rs.getString("nev"));
                    helyiseg.belmagassagM = rs.getDouble("belmagassag_m");
                    helyiseg.hordasiTavolsagM = rs.getDouble("hordasi_tavolsag_m");
                    helyiseg.sorrend = rs.getInt("sorrend");
                    lista.add(helyiseg);
                }
            }
        }
        Map<Integer, GipszHelyiseg> szerintId = new HashMap<>();
        for (GipszHelyiseg helyiseg : lista) {
            szerintId.put(helyiseg.id, helyiseg);
        }
        olvasFeluletek(conn, arajanlatId, szerintId);
        return lista;
    }

    private void olvasFeluletek(Connection conn, int arajanlatId, Map<Integer, GipszHelyiseg> helyisegek)
            throws SQLException {
        String sql = "SELECT f.id, f.helyiseg_id, f.norma_id, f.nev, f.hossz_m, f.magassag_m, f.mennyiseg_kezi, "
                + "f.munkamagassag_m, f.hordasi_tavolsag_m, f.alak_szorzo, f.sorrend "
                + "FROM gipsz_felulet f INNER JOIN gipsz_helyiseg h ON h.id = f.helyiseg_id "
                + "WHERE h.arajanlat_id=? ORDER BY f.helyiseg_id, f.sorrend, f.id";
        Map<Integer, GipszFelulet> feluletek = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, arajanlatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GipszFelulet felulet = new GipszFelulet();
                    felulet.id = rs.getInt("id");
                    int helyisegId = rs.getInt("helyiseg_id");
                    felulet.normaId = rs.getInt("norma_id");
                    felulet.nev = ures(rs.getString("nev"));
                    felulet.hosszM = rs.getDouble("hossz_m");
                    felulet.magassagM = rs.getDouble("magassag_m");
                    felulet.mennyisegKezi = nullableDouble(rs, "mennyiseg_kezi");
                    felulet.munkamagassagM = nullableDouble(rs, "munkamagassag_m");
                    felulet.hordasiTavolsagM = nullableDouble(rs, "hordasi_tavolsag_m");
                    felulet.alakSzorzo = rs.getDouble("alak_szorzo");
                    felulet.sorrend = rs.getInt("sorrend");
                    GipszHelyiseg helyiseg = helyisegek.get(helyisegId);
                    if (helyiseg != null) {
                        helyiseg.feluletek.add(felulet);
                    }
                    feluletek.put(felulet.id, felulet);
                }
            }
        }
        olvasNyilasok(conn, arajanlatId, feluletek);
    }

    private void olvasNyilasok(Connection conn, int arajanlatId, Map<Integer, GipszFelulet> feluletek)
            throws SQLException {
        String sql = "SELECT n.id, n.felulet_id, n.nev, n.szelesseg_m, n.magassag_m "
                + "FROM gipsz_nyilas n "
                + "INNER JOIN gipsz_felulet f ON f.id = n.felulet_id "
                + "INNER JOIN gipsz_helyiseg h ON h.id = f.helyiseg_id "
                + "WHERE h.arajanlat_id=? ORDER BY n.felulet_id, n.sorrend, n.id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, arajanlatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GipszNyilas nyilas = new GipszNyilas();
                    nyilas.id = rs.getInt("id");
                    int feluletId = rs.getInt("felulet_id");
                    nyilas.nev = ures(rs.getString("nev"));
                    nyilas.szelessegM = rs.getDouble("szelesseg_m");
                    nyilas.magassagM = rs.getDouble("magassag_m");
                    GipszFelulet felulet = feluletek.get(feluletId);
                    if (felulet != null) {
                        felulet.nyilasok.add(nyilas);
                    }
                }
            }
        }
    }

    private static List<GipszNorma> alapNormak() {
        List<GipszNorma> lista = new ArrayList<>();
        hozzaad(lista, "Válaszfal", "VF75-11", "CW 75, 1 réteg/oldal", "m2", 0.70, 0.08, 1, true, 2, 1, 0.60);
        hozzaad(lista, "Válaszfal", "VF100-11", "CW 100, 1 réteg/oldal", "m2", 0.70, 0.08, 1, true, 2, 1, 0.60);
        hozzaad(lista, "Válaszfal", "VF75-22", "CW 75, 2 réteg/oldal", "m2", 1.05, 0.08, 1, true, 2, 2, 0.60);
        hozzaad(lista, "Válaszfal", "VF100-22", "CW 100, 2 réteg/oldal", "m2", 1.05, 0.08, 1, true, 2, 2, 0.60);
        hozzaad(lista, "Válaszfal", "VF75-11-SZ", "CW 75, 1 réteg + szigetelés", "m2", 0.78, 0.08, 1, true, 2, 1, 0.60,
                anyag("Ásványgyapot", "m2", 1));
        hozzaad(lista, "Válaszfal", "VF75-11-IMP", "Impregnált válaszfal, 1 réteg/oldal", "m2", 0.75, 0.10, 1, true, 2, 1, 0.60);
        hozzaad(lista, "Előtétfal", "EF-RAG", "Előtétfal, ragasztott, 1 réteg", "m2", 0.40, 0.08, 1, true, 1, 1, 0);
        hozzaad(lista, "Előtétfal", "EF-11", "Előtétfal, vázas, 1 réteg", "m2", 0.55, 0.08, 1, true, 1, 1, 0.60);
        hozzaad(lista, "Előtétfal", "EF-22", "Előtétfal, vázas, 2 réteg", "m2", 0.85, 0.08, 1, true, 1, 2, 0.60);
        hozzaad(lista, "Álmennyezet", "AM-1", "Függesztett álmennyezet, 1 réteg", "m2", 0.75, 0.08, 1, true, 1, 1, 0.40);
        hozzaad(lista, "Álmennyezet", "AM-2", "Függesztett álmennyezet, 2 réteg", "m2", 1.05, 0.08, 1, true, 1, 2, 0.40);
        hozzaad(lista, "Álmennyezet", "AM-K", "Kazettás álmennyezet", "m2", 0.55, 0.05, 1, true, 0, 0, 0,
                anyag("Kazetta", "m2", 1), anyag("Főtartó", "fm", 0.8));
        hozzaad(lista, "Tetőtér", "TT-1", "Tetőtér ferde, 1 réteg", "m2", 0.90, 0.10, 1.25, true, 1, 1, 0.40);
        hozzaad(lista, "Tetőtér", "TT-2", "Tetőtér ferde, 2 réteg", "m2", 1.20, 0.10, 1.25, true, 1, 2, 0.40);
        hozzaad(lista, "Akna", "AK-2", "Aknafal, 2 réteg", "m2", 1.15, 0.08, 1, true, 1, 2, 0.40);
        hozzaad(lista, "Felületképzés", "Q3", "Q3 glett", "m2", 0.25, 0, 1, false, 0, 0, 0,
                anyag("Glett", "kg", 0.8));
        hozzaad(lista, "Felületképzés", "Q4", "Q4 glett", "m2", 0.45, 0, 1, false, 0, 0, 0,
                anyag("Glett", "kg", 1.4));
        hozzaad(lista, "Nyílás és élképzés", "KAVA", "Káva képzés", "fm", 0.35, 0.08, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "ELV", "Élvédő", "fm", 0.12, 0, 1, false, 0, 0, 0,
                anyag("Élvédő", "fm", 1));
        hozzaad(lista, "Nyílás és élképzés", "DIL", "Dilatáció / árnyékfuga", "fm", 0.15, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "ATH", "Ajtó áthidaló", "db", 0.40, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "KIV", "Szerelvénykivágás", "db", 0.15, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "REV", "Revíziós ajtó beépítés", "db", 0.50, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Egyéb", "SZIG", "Szigetelés utólag", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("Ásványgyapot", "m2", 1));
        hozzaad(lista, "Egyéb", "BONT", "Gipszkarton bontás", "m2", 0.30, 0, 1, false, 0, 0, 0);
        return lista;
    }

    private static void hozzaad(List<GipszNorma> lista, String kategoria, String kod, String nev, String egyseg,
            double ora, double hulladek, double alak, boolean q2, int lapOldal, int lapReteg, double kiosztas,
            GipszNormaAnyag... anyagok) {
        GipszNorma norma = new GipszNorma();
        norma.kategoria = kategoria;
        norma.kod = kod;
        norma.nev = nev;
        norma.egyseg = egyseg;
        norma.oraPerEgyseg = ora;
        norma.hulladek = hulladek;
        norma.alakSzorzo = alak;
        norma.q2Benne = q2;
        norma.aktiv = true;
        norma.lapOldal = lapOldal;
        norma.lapReteg = lapReteg;
        norma.oszlopKiosztasM = kiosztas;
        int sorrend = 1;
        for (GipszNorma meglevo : lista) {
            if (kategoria.equals(meglevo.kategoria)) {
                sorrend++;
            }
        }
        norma.sorrend = sorrend;
        if (anyagok != null) {
            for (GipszNormaAnyag anyag : anyagok) {
                if (anyag != null) {
                    norma.anyagok.add(anyag);
                }
            }
        }
        lista.add(norma);
    }

    private static GipszNormaAnyag anyag(String nev, String egyseg, double mennyiseg) {
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.nev = nev;
        anyag.egyseg = egyseg;
        anyag.mennyisegPerEgyseg = mennyiseg;
        anyag.egysegar = 0;
        anyag.hulladek = 0;
        return anyag;
    }

    private static int darab(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static int ujId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Nem kaptunk generált azonosítót.");
    }

    private static void setNullableDouble(PreparedStatement ps, int index, Double ertek) throws SQLException {
        if (ertek == null) {
            ps.setNull(index, Types.DOUBLE);
        } else {
            ps.setDouble(index, ertek);
        }
    }

    private static Double nullableDouble(ResultSet rs, String oszlop) throws SQLException {
        double ertek = rs.getDouble(oszlop);
        if (rs.wasNull()) {
            return null;
        }
        return ertek;
    }

    private static String ures(String szoveg) {
        return szoveg == null ? "" : szoveg;
    }

    private static double szamSzoveg(String ertek, double alap) {
        if (ertek == null) {
            return alap;
        }
        String tisztitott = ertek.trim().replace(',', '.');
        StringBuilder szam = new StringBuilder();
        boolean pont = false;
        for (int i = 0; i < tisztitott.length(); i++) {
            char c = tisztitott.charAt(i);
            if (c >= '0' && c <= '9') {
                szam.append(c);
            } else if (c == '.' && !pont) {
                pont = true;
                szam.append(c);
            } else if (c == '-' && szam.length() == 0) {
                szam.append(c);
            }
        }
        if (szam.length() == 0 || "-".equals(szam.toString()) || ".".equals(szam.toString()) || "-.".equals(szam.toString())) {
            return alap;
        }
        try {
            double szamErtek = Double.parseDouble(szam.toString());
            if (Double.isNaN(szamErtek) || Double.isInfinite(szamErtek)) {
                return alap;
            }
            return szamErtek;
        } catch (NumberFormatException ex) {
            return alap;
        }
    }

    private static void visszaAutoCommit(Connection conn, boolean auto) {
        try {
            conn.setAutoCommit(auto);
        } catch (SQLException ignore) {
        }
    }
}
