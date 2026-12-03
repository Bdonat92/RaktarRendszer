package Arfigyelo;

import FoSzal.Mysql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
                + "karton_db INT DEFAULT NULL, "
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
        String meta = "CREATE TABLE IF NOT EXISTS arfigyelo_meta ("
                + "kulcs VARCHAR(64) PRIMARY KEY, "
                + "ertek VARCHAR(255) NOT NULL"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String pdfImport = "CREATE TABLE IF NOT EXISTS arfigyelo_pdf_import ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "webshop_id INT NOT NULL, "
                + "fajlnev VARCHAR(255) NOT NULL, "
                + "importalva DATETIME NOT NULL, "
                + "tetel_db INT NOT NULL DEFAULT 0, "
                + "ervenyesseg VARCHAR(255) DEFAULT NULL, "
                + "KEY ix_pdf_import_shop (webshop_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String pdfTetel = "CREATE TABLE IF NOT EXISTS arfigyelo_pdf_tetel ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "webshop_id INT NOT NULL, "
                + "cikkszam VARCHAR(80) NOT NULL, "
                + "alt_cikkszam VARCHAR(80) DEFAULT NULL, "
                + "nev VARCHAR(500) NOT NULL, "
                + "egyseg VARCHAR(40) DEFAULT NULL, "
                + "netto_ar DECIMAL(12,2) DEFAULT NULL, "
                + "kiszereles VARCHAR(120) DEFAULT NULL, "
                + "utolso_import_id INT DEFAULT NULL, "
                + "aktiv TINYINT NOT NULL DEFAULT 1, "
                + "UNIQUE KEY ux_pdf_tetel_cikk (webshop_id, cikkszam), "
                + "KEY ix_pdf_tetel_shop (webshop_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        String rendeles = "CREATE TABLE IF NOT EXISTS arfigyelo_rendeles_tetel ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "termek_id INT NOT NULL, "
                + "webshop_id INT NOT NULL, "
                + "mennyiseg DECIMAL(12,3) NOT NULL DEFAULT 1, "
                + "bolt_cikkszam VARCHAR(190) DEFAULT NULL, "
                + "belso_id VARCHAR(64) DEFAULT NULL, "
                + "termek_nev VARCHAR(255) DEFAULT NULL, "
                + "bolt_nev VARCHAR(120) DEFAULT NULL, "
                + "netto_ar DECIMAL(12,2) DEFAULT NULL, "
                + "allapot VARCHAR(40) NOT NULL DEFAULT 'DRAFT', "
                + "hiba VARCHAR(255) DEFAULT NULL, "
                + "shop_sor_kulcs VARCHAR(120) DEFAULT NULL, "
                + "frissitve DATETIME DEFAULT NULL, "
                + "UNIQUE KEY ux_rendeles_termek_shop (termek_id, webshop_id), "
                + "KEY ix_rendeles_shop (webshop_id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = mysql.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(webshop);
            stmt.execute(ar);
            stmt.execute(csoport);
            stmt.execute(meta);
            stmt.execute(pdfImport);
            stmt.execute(pdfTetel);
            stmt.execute(rendeles);
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN cikkszam VARCHAR(80) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN belso_id VARCHAR(64) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN bolt_cikkszam VARCHAR(190) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN kiszereles VARCHAR(120) DEFAULT NULL");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN jovahagyva TINYINT NOT NULL DEFAULT 0");
            oszlop(stmt, "ALTER TABLE arfigyelo_ar ADD COLUMN karton_db INT DEFAULT NULL");
        }
        ensureBauSystemShop();
    }

    public List<RendelesTetel> rendelesTetelek() throws SQLException {
        String sql = "SELECT r.id, r.termek_id, r.webshop_id, r.mennyiseg, r.bolt_cikkszam, r.belso_id, "
                + "r.termek_nev, r.bolt_nev, r.netto_ar, r.allapot, r.hiba, r.shop_sor_kulcs, r.frissitve, "
                + "IFNULL(t.nev, r.termek_nev) AS termek_nev_db, IFNULL(w.nev, r.bolt_nev) AS bolt_nev_db "
                + "FROM arfigyelo_rendeles_tetel r "
                + "LEFT JOIN termekek t ON t.id = r.termek_id "
                + "LEFT JOIN arfigyelo_webshop w ON w.id = r.webshop_id "
                + "ORDER BY r.frissitve DESC, r.id DESC";
        List<RendelesTetel> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(olvasRendeles(rs));
            }
        }
        return lista;
    }

    public void mentRendelesTetel(RendelesTetel tetel) throws SQLException {
        String sql = "INSERT INTO arfigyelo_rendeles_tetel "
                + "(termek_id, webshop_id, mennyiseg, bolt_cikkszam, belso_id, termek_nev, bolt_nev, "
                + "netto_ar, allapot, hiba, shop_sor_kulcs, frissitve) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,NOW()) "
                + "ON DUPLICATE KEY UPDATE mennyiseg=VALUES(mennyiseg), bolt_cikkszam=VALUES(bolt_cikkszam), "
                + "belso_id=VALUES(belso_id), termek_nev=VALUES(termek_nev), bolt_nev=VALUES(bolt_nev), "
                + "netto_ar=VALUES(netto_ar), allapot=VALUES(allapot), hiba=VALUES(hiba), "
                + "shop_sor_kulcs=VALUES(shop_sor_kulcs), frissitve=NOW()";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tetel.termekId);
            ps.setInt(2, tetel.webshopId);
            ps.setDouble(3, tetel.mennyiseg <= 0 ? 1 : tetel.mennyiseg);
            ps.setString(4, uresNull(tetel.boltCikkszam));
            ps.setString(5, uresNull(tetel.belsoId));
            ps.setString(6, uresNull(tetel.termekNev));
            ps.setString(7, uresNull(tetel.boltNev));
            if (tetel.netto == null) {
                ps.setNull(8, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(8, tetel.netto);
            }
            ps.setString(9, tetel.allapot == null || tetel.allapot.isBlank() ? "DRAFT" : tetel.allapot);
            ps.setString(10, uresNull(tetel.hiba));
            ps.setString(11, uresNull(tetel.shopSorKulcs));
            ps.executeUpdate();
        }
    }

    public void torolRendelesTetel(int termekId, int webshopId) throws SQLException {
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM arfigyelo_rendeles_tetel WHERE termek_id=? AND webshop_id=?")) {
            ps.setInt(1, termekId);
            ps.setInt(2, webshopId);
            ps.executeUpdate();
        }
    }

    public void frissitRendelesAllapot(int termekId, int webshopId, String allapot, String hiba,
            String shopSorKulcs) throws SQLException {
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE arfigyelo_rendeles_tetel SET allapot=?, hiba=?, shop_sor_kulcs=?, frissitve=NOW() "
                             + "WHERE termek_id=? AND webshop_id=?")) {
            ps.setString(1, allapot);
            ps.setString(2, uresNull(hiba));
            ps.setString(3, uresNull(shopSorKulcs));
            ps.setInt(4, termekId);
            ps.setInt(5, webshopId);
            ps.executeUpdate();
        }
    }

    public void frissitRendelesMennyiseg(int termekId, int webshopId, double mennyiseg) throws SQLException {
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE arfigyelo_rendeles_tetel SET mennyiseg=?, frissitve=NOW() "
                             + "WHERE termek_id=? AND webshop_id=?")) {
            ps.setDouble(1, mennyiseg <= 0 ? 1 : mennyiseg);
            ps.setInt(2, termekId);
            ps.setInt(3, webshopId);
            ps.executeUpdate();
        }
    }

    private static RendelesTetel olvasRendeles(ResultSet rs) throws SQLException {
        RendelesTetel t = new RendelesTetel();
        t.id = rs.getInt("id");
        t.termekId = rs.getInt("termek_id");
        t.webshopId = rs.getInt("webshop_id");
        t.mennyiseg = rs.getDouble("mennyiseg");
        t.boltCikkszam = rs.getString("bolt_cikkszam");
        t.belsoId = rs.getString("belso_id");
        String nevDb = rs.getString("termek_nev_db");
        t.termekNev = nevDb != null && !nevDb.isBlank() ? nevDb : rs.getString("termek_nev");
        String boltDb = rs.getString("bolt_nev_db");
        t.boltNev = boltDb != null && !boltDb.isBlank() ? boltDb : rs.getString("bolt_nev");
        double ar = rs.getDouble("netto_ar");
        t.netto = rs.wasNull() ? null : ar;
        t.allapot = rs.getString("allapot");
        t.hiba = rs.getString("hiba");
        t.shopSorKulcs = rs.getString("shop_sor_kulcs");
        Timestamp fr = rs.getTimestamp("frissitve");
        t.frissitve = fr == null ? null : fr.toLocalDateTime();
        return t;
    }

    public static boolean pdfForras(Webshop shop) {
        if (shop == null) {
            return false;
        }
        String url = shop.alapUrl == null ? "" : shop.alapUrl.trim().toLowerCase(java.util.Locale.ROOT);
        return url.startsWith("pdf://");
    }

    public static String pdfTetelUrl(String cikkszam) {
        String cikk = cikkszam == null ? "" : cikkszam.trim();
        return BauPdfParser.BAU_PDF_URL + "/" + cikk;
    }

    public void ensureBauSystemShop() throws SQLException {
        String sql = "SELECT id FROM arfigyelo_webshop WHERE alap_url=? OR LOWER(nev)=LOWER(?) LIMIT 1";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, BauPdfParser.BAU_PDF_URL);
            ps.setString(2, BauPdfParser.BAU_SHOP_NEV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        Webshop shop = new Webshop();
        shop.nev = BauPdfParser.BAU_SHOP_NEV;
        shop.alapUrl = BauPdfParser.BAU_PDF_URL;
        shop.keresoUrl = "";
        shop.bejelentkezes = false;
        shop.loginUrl = "";
        shop.userMezo = "";
        shop.jelszoMezo = "";
        shop.felhasznalo = "";
        shop.jelszo = "";
        shop.aktiv = true;
        shop.megjegyzes = "PDF árlista (Bau92)";
        mentWebshop(shop, true);
    }

    public Webshop bauSystemShop() throws SQLException {
        for (Webshop shop : webshopok()) {
            if (pdfForras(shop) || BauPdfParser.BAU_SHOP_NEV.equalsIgnoreCase(shop.nev)) {
                return shop;
            }
        }
        return null;
    }

    public PdfImportEredmeny importBauPdf(int webshopId, String fajlnev, List<BauPdfParser.Tetel> tetelek,
            String ervenyesseg) throws SQLException {
        PdfImportEredmeny eredmeny = new PdfImportEredmeny();
        if (tetelek == null) {
            tetelek = List.of();
        }
        Map<String, PdfTetel> regi = pdfTetelekMap(webshopId);
        int importId;
        String insertImport = "INSERT INTO arfigyelo_pdf_import (webshop_id, fajlnev, importalva, tetel_db, ervenyesseg) "
                + "VALUES (?,?,NOW(),?,?)";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(insertImport, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, webshopId);
            ps.setString(2, fajlnev == null ? "" : fajlnev);
            ps.setInt(3, tetelek.size());
            ps.setString(4, uresNull(ervenyesseg));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("PDF import azonosító nem jött létre.");
                }
                importId = keys.getInt(1);
            }
        }
        eredmeny.importId = importId;
        eredmeny.tetelDb = tetelek.size();

        String upsert = "INSERT INTO arfigyelo_pdf_tetel "
                + "(webshop_id, cikkszam, alt_cikkszam, nev, egyseg, netto_ar, kiszereles, utolso_import_id, aktiv) "
                + "VALUES (?,?,?,?,?,?,?,?,1) "
                + "ON DUPLICATE KEY UPDATE alt_cikkszam=VALUES(alt_cikkszam), nev=VALUES(nev), egyseg=VALUES(egyseg), "
                + "netto_ar=VALUES(netto_ar), kiszereles=VALUES(kiszereles), utolso_import_id=VALUES(utolso_import_id), aktiv=1";
        java.util.Set<String> latott = new java.util.HashSet<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(upsert)) {
            for (BauPdfParser.Tetel tetel : tetelek) {
                if (tetel == null || tetel.cikkszam == null || tetel.cikkszam.isBlank()) {
                    continue;
                }
                String kulcs = tetel.cikkszam.trim().toUpperCase(java.util.Locale.ROOT);
                latott.add(kulcs);
                PdfTetel regiTetel = regi.get(kulcs);
                boolean uj = regiTetel == null;
                boolean arValtozott = !uj && !duplaEgyenlo(regiTetel.netto, tetel.netto);
                ps.setInt(1, webshopId);
                ps.setString(2, tetel.cikkszam.trim());
                ps.setString(3, uresNull(tetel.altCikkszam));
                ps.setString(4, tetel.nev == null || tetel.nev.isBlank() ? tetel.cikkszam.trim() : tetel.nev.trim());
                ps.setString(5, uresNull(tetel.egyseg));
                if (tetel.netto == null) {
                    ps.setNull(6, java.sql.Types.DECIMAL);
                } else {
                    ps.setDouble(6, tetel.netto);
                }
                ps.setString(7, uresNull(tetel.kiszereles));
                ps.setInt(8, importId);
                ps.executeUpdate();
                if (uj) {
                    eredmeny.ujDb++;
                    eredmeny.ujCikkek.add(tetel.cikkszam.trim());
                } else if (arValtozott) {
                    eredmeny.arValtozottDb++;
                    eredmeny.arValtozottCikkek.add(tetel.cikkszam.trim());
                }
                // Árváltozás-ablak csak párosított tételeknél: emelkedés és csökkenés is.
                String cikk = tetel.cikkszam.trim();
                String megjelenitettNev = tetel.nev == null || tetel.nev.isBlank() ? cikk : tetel.nev.trim();
                for (ParositottPdfAr par : parositottPdfArak(webshopId, cikk)) {
                    if (par.netto != null && tetel.netto != null && !duplaEgyenlo(par.netto, tetel.netto)) {
                        String nev = par.termekNev != null && !par.termekNev.isBlank()
                                ? par.termekNev : megjelenitettNev;
                        eredmeny.arValtozasok.add(new PdfArValtozas(cikk, nev, par.netto, tetel.netto));
                    }
                }
                eredmeny.parositottFrissitve += frissitParositottPdfAr(webshopId, tetel);
            }
        }

        for (Map.Entry<String, PdfTetel> e : regi.entrySet()) {
            if (latott.contains(e.getKey())) {
                continue;
            }
            PdfTetel regiTetel = e.getValue();
            if (!regiTetel.aktiv) {
                continue;
            }
            try (Connection conn = mysql.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE arfigyelo_pdf_tetel SET aktiv=0 WHERE webshop_id=? AND cikkszam=?")) {
                ps.setInt(1, webshopId);
                ps.setString(2, regiTetel.cikkszam);
                ps.executeUpdate();
            }
            eredmeny.elhunytDb++;
            eredmeny.elhunytCikkek.add(regiTetel.cikkszam);
            jelezHianyzoPdfParositas(webshopId, regiTetel.cikkszam);
        }
        return eredmeny;
    }

    private List<ParositottPdfAr> parositottPdfArak(int webshopId, String cikkszam) throws SQLException {
        String sql = "SELECT a.termek_id, a.netto_ar, t.nev AS termek_nev "
                + "FROM arfigyelo_ar a "
                + "LEFT JOIN termekek t ON t.id = a.termek_id "
                + "WHERE a.webshop_id=? AND a.jovahagyva=1 AND ("
                + "UPPER(a.bolt_cikkszam)=UPPER(?) OR UPPER(IFNULL(a.belso_id,''))=UPPER(?) "
                + "OR UPPER(IFNULL(a.cikkszam,''))=UPPER(?))";
        List<ParositottPdfAr> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, webshopId);
            ps.setString(2, cikkszam);
            ps.setString(3, cikkszam);
            ps.setString(4, cikkszam);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ParositottPdfAr par = new ParositottPdfAr();
                    par.termekId = rs.getInt("termek_id");
                    double ar = rs.getDouble("netto_ar");
                    par.netto = rs.wasNull() ? null : ar;
                    par.termekNev = rs.getString("termek_nev");
                    lista.add(par);
                }
            }
        }
        return lista;
    }

    private int frissitParositottPdfAr(int webshopId, BauPdfParser.Tetel tetel) throws SQLException {
        String sql = "UPDATE arfigyelo_ar SET bolt_termek_nev=?, kiszereles=COALESCE(?, kiszereles), "
                + "netto_ar=?, lekerdezve=NOW(), allapot=?, hiba=? "
                + "WHERE webshop_id=? AND jovahagyva=1 AND ("
                + "UPPER(bolt_cikkszam)=UPPER(?) OR UPPER(IFNULL(belso_id,''))=UPPER(?) "
                + "OR UPPER(IFNULL(cikkszam,''))=UPPER(?))";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uresNull(tetel.nev));
            ps.setString(2, uresNull(tetel.kiszereles));
            if (tetel.netto == null) {
                ps.setNull(3, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(3, tetel.netto);
            }
            if (tetel.rendelésre || tetel.netto == null) {
                ps.setString(4, "NINCS_AR");
                ps.setString(5, "Az új PDF-ben nincs nettó ár / rendelésre.");
            } else {
                ps.setString(4, "JOVAHAGYVA");
                ps.setString(5, null);
            }
            ps.setInt(6, webshopId);
            ps.setString(7, tetel.cikkszam);
            ps.setString(8, tetel.cikkszam);
            ps.setString(9, tetel.cikkszam);
            return ps.executeUpdate();
        }
    }

    private static final class ParositottPdfAr {
        int termekId;
        Double netto;
        String termekNev;
    }

    private void jelezHianyzoPdfParositas(int webshopId, String cikkszam) throws SQLException {
        String sql = "UPDATE arfigyelo_ar SET allapot='NINCS_TERMEK', hiba=?, lekerdezve=NOW() "
                + "WHERE webshop_id=? AND jovahagyva=1 AND ("
                + "UPPER(bolt_cikkszam)=UPPER(?) OR UPPER(belso_id)=UPPER(?) OR UPPER(cikkszam)=UPPER(?))";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "Hiányzik az új PDF-ből.");
            ps.setInt(2, webshopId);
            ps.setString(3, cikkszam);
            ps.setString(4, cikkszam);
            ps.setString(5, cikkszam);
            ps.executeUpdate();
        }
    }

    public List<PdfTetel> pdfTetelek(int webshopId, boolean csakAktiv, String kereso) throws SQLException {
        boolean szuro = kereso != null && !kereso.isBlank();
        String sql = "SELECT id, webshop_id, cikkszam, alt_cikkszam, nev, egyseg, netto_ar, kiszereles, "
                + "utolso_import_id, aktiv FROM arfigyelo_pdf_tetel WHERE webshop_id=? "
                + (csakAktiv ? "AND aktiv=1 " : "")
                + (szuro ? "AND (cikkszam LIKE ? OR alt_cikkszam LIKE ? OR nev LIKE ?) " : "")
                + "ORDER BY cikkszam";
        List<PdfTetel> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setInt(i++, webshopId);
            if (szuro) {
                String like = "%" + kereso.trim() + "%";
                ps.setString(i++, like);
                ps.setString(i++, like);
                ps.setString(i, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(olvasPdfTetel(rs));
                }
            }
        }
        return lista;
    }

    public PdfTetel pdfTetelCikkszam(int webshopId, String cikkszam) throws SQLException {
        if (cikkszam == null || cikkszam.isBlank()) {
            return null;
        }
        String sql = "SELECT id, webshop_id, cikkszam, alt_cikkszam, nev, egyseg, netto_ar, kiszereles, "
                + "utolso_import_id, aktiv FROM arfigyelo_pdf_tetel "
                + "WHERE webshop_id=? AND (UPPER(cikkszam)=UPPER(?) OR UPPER(IFNULL(alt_cikkszam,''))=UPPER(?)) "
                + "ORDER BY aktiv DESC LIMIT 1";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, webshopId);
            ps.setString(2, cikkszam.trim());
            ps.setString(3, cikkszam.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return olvasPdfTetel(rs);
                }
            }
        }
        return null;
    }

    private Map<String, PdfTetel> pdfTetelekMap(int webshopId) throws SQLException {
        Map<String, PdfTetel> map = new HashMap<>();
        for (PdfTetel tetel : pdfTetelek(webshopId, false, null)) {
            map.put(tetel.cikkszam.toUpperCase(java.util.Locale.ROOT), tetel);
        }
        return map;
    }

    private static PdfTetel olvasPdfTetel(ResultSet rs) throws SQLException {
        PdfTetel tetel = new PdfTetel();
        tetel.id = rs.getInt("id");
        tetel.webshopId = rs.getInt("webshop_id");
        tetel.cikkszam = rs.getString("cikkszam");
        tetel.altCikkszam = rs.getString("alt_cikkszam");
        tetel.nev = rs.getString("nev");
        tetel.egyseg = rs.getString("egyseg");
        double ar = rs.getDouble("netto_ar");
        tetel.netto = rs.wasNull() ? null : ar;
        tetel.kiszereles = rs.getString("kiszereles");
        int imp = rs.getInt("utolso_import_id");
        tetel.utolsoImportId = rs.wasNull() ? null : imp;
        tetel.aktiv = rs.getInt("aktiv") != 0;
        return tetel;
    }

    private static boolean duplaEgyenlo(Double a, Double b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return Math.abs(a - b) < 0.005;
    }

    private static final String META_UTOLSO_AUTOMATA = "utolso_automata_lekeres";
    private static final DateTimeFormatter META_IDO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public LocalDateTime utolsoAutomataLekeres() throws SQLException {
        String ertek = metaErtek(META_UTOLSO_AUTOMATA);
        if (ertek == null || ertek.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(ertek.trim(), META_IDO);
        } catch (Exception ex) {
            return null;
        }
    }

    public void mentUtolsoAutomataLekeres(LocalDateTime ido) throws SQLException {
        if (ido == null) {
            return;
        }
        mentMeta(META_UTOLSO_AUTOMATA, META_IDO.format(ido));
    }

    public List<RogzitettTetel> jovahagyottTetelek() throws SQLException {
        String sql = "SELECT a.termek_id, a.webshop_id, a.kereso, a.termek_url, a.cikkszam, a.belso_id, "
                + "a.bolt_cikkszam, a.kiszereles, a.karton_db, a.jovahagyva, a.bolt_termek_nev, a.netto_ar, a.allapot, a.hiba, "
                + "a.lekerdezve, t.nev AS termek_nev, t.egyseg, IFNULL(k.nev, '') AS kategoria "
                + "FROM arfigyelo_ar a "
                + "INNER JOIN termekek t ON t.id = a.termek_id "
                + "LEFT JOIN kategoriak k ON k.id = t.kategoria "
                + "WHERE a.jovahagyva = 1 "
                + "AND a.termek_url IS NOT NULL AND TRIM(a.termek_url) <> '' "
                + "AND ((a.belso_id IS NOT NULL AND TRIM(a.belso_id) <> '') "
                + " OR (a.bolt_cikkszam IS NOT NULL AND TRIM(a.bolt_cikkszam) <> '')) "
                + "ORDER BY t.nev, a.webshop_id";
        List<RogzitettTetel> lista = new ArrayList<>();
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RogzitettTetel tetel = new RogzitettTetel();
                tetel.termek = new TermekSor();
                tetel.termek.id = rs.getInt("termek_id");
                tetel.termek.nev = rs.getString("termek_nev");
                tetel.termek.egyseg = rs.getString("egyseg");
                tetel.termek.kategoria = rs.getString("kategoria");
                tetel.ar = new ArSor();
                tetel.ar.termekId = tetel.termek.id;
                tetel.ar.webshopId = rs.getInt("webshop_id");
                tetel.ar.kereso = rs.getString("kereso");
                tetel.ar.url = rs.getString("termek_url");
                tetel.ar.cikkszam = rs.getString("cikkszam");
                tetel.ar.belsoId = rs.getString("belso_id");
                tetel.ar.boltCikkszam = rs.getString("bolt_cikkszam");
                tetel.ar.kiszereles = rs.getString("kiszereles");
                int karton = rs.getInt("karton_db");
                tetel.ar.kartonDb = rs.wasNull() ? null : karton;
                tetel.ar.jovahagyva = rs.getInt("jovahagyva") != 0;
                tetel.ar.boltNev = rs.getString("bolt_termek_nev");
                double ar = rs.getDouble("netto_ar");
                tetel.ar.netto = rs.wasNull() ? null : ar;
                tetel.ar.allapot = rs.getString("allapot");
                tetel.ar.hiba = rs.getString("hiba");
                Timestamp ido = rs.getTimestamp("lekerdezve");
                tetel.ar.lekerdezve = ido == null ? null : ido.toLocalDateTime().toString().replace('T', ' ');
                lista.add(tetel);
            }
        }
        return lista;
    }

    private String metaErtek(String kulcs) throws SQLException {
        String sql = "SELECT ertek FROM arfigyelo_meta WHERE kulcs=?";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kulcs);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        return null;
    }

    private void mentMeta(String kulcs, String ertek) throws SQLException {
        String sql = "INSERT INTO arfigyelo_meta (kulcs, ertek) VALUES (?,?) "
                + "ON DUPLICATE KEY UPDATE ertek=VALUES(ertek)";
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kulcs);
            ps.setString(2, ertek);
            ps.executeUpdate();
        }
    }

    /**
     * Üres figyelőlistán a katalógus „Gipszkarton anyagok” ágát veszi fel gyökérként.
     * A fa a kategoriak.fomappa élő hierarchiájából épül, ezért az almappák
     * (pl. Csavarok) és az új termékek automatikusan megjelennek.
     */
    public void ensureKezdoCsoport() throws SQLException {
        migracioLaposGipszFa();
        javitHibasGipszGyoker();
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
     * a köztes Csavarok mappa nélkül. Ezt a „Gipszkarton anyagok” élő gyökérre cseréli.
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
            // Csak a régi, ellapított seedet migráljuk (szintetikus gyökér gyerekekkel).
            if (!szintetikus) {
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
            frissitFigyeltGyoker(csoport.id, gipsz);
        }
    }

    /**
     * A hibás gyökérválasztás (pl. „Gipszkarton betétes ajtók”) helyett
     * visszaállítja a „Gipszkarton anyagok” ágat, ha a jelenlegi figyelt mappa
     * annak leszármazottja, de nincs alatta Csavarok.
     */
    private void javitHibasGipszGyoker() throws SQLException {
        Kat anyagok = keresGipszGyoker();
        if (anyagok == null) {
            return;
        }
        List<Kat> kats = kategoriak();
        Map<Integer, Kat> byId = new HashMap<>();
        Map<Integer, List<Kat>> gyerekek = new HashMap<>();
        for (Kat kat : kats) {
            byId.put(kat.id, kat);
            gyerekek.computeIfAbsent(kat.szulo, k -> new ArrayList<>()).add(kat);
        }
        if (!vanNevLeszarmazott(anyagok.id, "csavar", gyerekek, byId)) {
            return;
        }
        for (Csoport csoport : csoportok()) {
            if (csoport.szuloId != null || csoport.kategoriaId == null) {
                continue;
            }
            if (csoport.kategoriaId == anyagok.id) {
                continue;
            }
            Kat aktualis = byId.get(csoport.kategoriaId);
            if (aktualis == null) {
                continue;
            }
            if (!leszarmazottja(aktualis.id, anyagok.id, byId)) {
                continue;
            }
            // Szándékos Csavarok-ág figyelmét nem nyúljuk meg.
            if (vanNevLeszarmazott(aktualis.id, "csavar", gyerekek, byId)
                    || (aktualis.nev != null && aktualis.nev.toLowerCase(java.util.Locale.ROOT).contains("csavar"))) {
                continue;
            }
            frissitFigyeltGyoker(csoport.id, anyagok);
        }
    }

    private void frissitFigyeltGyoker(int csoportId, Kat gipsz) throws SQLException {
        try (Connection conn = mysql.getConnection();
             PreparedStatement upd = conn.prepareStatement(
                     "UPDATE arfigyelo_csoport SET nev=?, kategoria_id=?, szulo_id=NULL WHERE id=?")) {
            upd.setString(1, gipsz.nev);
            upd.setInt(2, gipsz.id);
            upd.setInt(3, csoportId);
            upd.executeUpdate();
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
        Map<Integer, List<Kat>> gyerekek = new HashMap<>();
        for (Kat kat : kategoriak) {
            byId.put(kat.id, kat);
            gyerekek.computeIfAbsent(kat.szulo, k -> new ArrayList<>()).add(kat);
        }
        Kat pontos = null;
        Kat anyag = null;
        Kat csavarosGyoker = null;
        Kat fomappaNull = null;
        for (Kat kat : kategoriak) {
            String nev = kat.nev == null ? "" : kat.nev.toLowerCase(java.util.Locale.ROOT);
            if (!nev.contains("gipsz")) {
                continue;
            }
            if (nev.equals("gipszkarton anyagok") || nev.equals("gipszkarton anyag")) {
                pontos = kat;
                break;
            }
            if (nev.contains("anyag") && (anyag == null || kat.szulo < anyag.szulo
                    || (kat.szulo == anyag.szulo && kat.pozicio < anyag.pozicio))) {
                anyag = kat;
            }
            if (vanNevLeszarmazott(kat.id, "csavar", gyerekek, byId)) {
                if (csavarosGyoker == null
                        || melyseg(kat, byId) < melyseg(csavarosGyoker, byId)
                        || (melyseg(kat, byId) == melyseg(csavarosGyoker, byId) && kat.pozicio < csavarosGyoker.pozicio)) {
                    csavarosGyoker = kat;
                }
            }
            if (kat.szulo <= 0 && (fomappaNull == null || kat.pozicio < fomappaNull.pozicio)) {
                fomappaNull = kat;
            }
        }
        if (pontos != null) {
            return pontos;
        }
        if (anyag != null) {
            return anyag;
        }
        if (csavarosGyoker != null) {
            return csavarosGyoker;
        }
        return fomappaNull;
    }

    private static boolean leszarmazottja(int katId, int oseId, Map<Integer, Kat> byId) {
        int aktualis = katId;
        for (int guard = 0; aktualis > 0 && guard < 40; guard++) {
            if (aktualis == oseId) {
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

    private static int melyseg(Kat kat, Map<Integer, Kat> byId) {
        int m = 0;
        int id = kat.id;
        for (int guard = 0; id > 0 && guard < 40; guard++) {
            Kat aktualis = byId.get(id);
            if (aktualis == null) {
                break;
            }
            if (aktualis.szulo <= 0) {
                return m;
            }
            m++;
            id = aktualis.szulo;
        }
        return m;
    }

    private static boolean vanNevLeszarmazott(int gyokerId, String reszlet,
            Map<Integer, List<Kat>> gyerekek, Map<Integer, Kat> byId) {
        String kulcs = reszlet.toLowerCase(java.util.Locale.ROOT);
        List<Integer> verem = new ArrayList<>();
        verem.add(gyokerId);
        for (int i = 0; i < verem.size() && i < 5000; i++) {
            int id = verem.get(i);
            List<Kat> alatta = gyerekek.get(id);
            if (alatta == null) {
                continue;
            }
            for (Kat gyerek : alatta) {
                String nev = gyerek.nev == null ? "" : gyerek.nev.toLowerCase(java.util.Locale.ROOT);
                if (nev.contains(kulcs)) {
                    return true;
                }
                verem.add(gyerek.id);
            }
        }
        return false;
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
                + "SELECT t.id, t.nev, t.egyseg, t.egyseg2, t.atvalto, t.kategoria AS kategoria_id, "
                + "IFNULL(k.nev, '') AS kategoria, "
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
                    sor.egyseg2 = rs.getString("egyseg2");
                    double atvalto = rs.getDouble("atvalto");
                    sor.atvalto = rs.wasNull() || atvalto <= 0 ? null : atvalto;
                    int katId = rs.getInt("kategoria_id");
                    sor.kategoriaId = rs.wasNull() ? 0 : katId;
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
                    + "kiszereles, karton_db, jovahagyva, bolt_termek_nev, netto_ar, allapot, hiba, lekerdezve "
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
                        int karton = rs.getInt("karton_db");
                        sor.kartonDb = rs.wasNull() ? null : karton;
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
                + "(termek_id, webshop_id, kereso, termek_url, cikkszam, belso_id, bolt_cikkszam, kiszereles, karton_db, "
                + "jovahagyva, bolt_termek_nev, netto_ar, lekerdezve, allapot, hiba) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,NOW(),?,?) "
                + "ON DUPLICATE KEY UPDATE kereso=VALUES(kereso), termek_url=VALUES(termek_url), "
                + "cikkszam=VALUES(cikkszam), belso_id=VALUES(belso_id), bolt_cikkszam=VALUES(bolt_cikkszam), "
                + "kiszereles=VALUES(kiszereles), karton_db=VALUES(karton_db), jovahagyva=VALUES(jovahagyva), "
                + "bolt_termek_nev=VALUES(bolt_termek_nev), netto_ar=VALUES(netto_ar), lekerdezve=NOW(), "
                + "allapot=VALUES(allapot), hiba=VALUES(hiba)";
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
            if (sor.kartonDb == null || sor.kartonDb <= 0) {
                ps.setNull(9, java.sql.Types.INTEGER);
            } else {
                ps.setInt(9, sor.kartonDb);
            }
            ps.setInt(10, sor.jovahagyva ? 1 : 0);
            ps.setString(11, uresNull(sor.boltNev));
            if (sor.netto == null) {
                ps.setNull(12, java.sql.Types.DECIMAL);
            } else {
                ps.setDouble(12, sor.netto);
            }
            ps.setString(13, uresNull(sor.allapot));
            ps.setString(14, rovid(sor.hiba, 255));
            ps.executeUpdate();
        }
    }

    /** Termék–webshop ár/párosítás rekord teljes törlése. */
    public void torolAr(int termekId, int webshopId) throws SQLException {
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM arfigyelo_ar WHERE termek_id=? AND webshop_id=?")) {
            ps.setInt(1, termekId);
            ps.setInt(2, webshopId);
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

    public static final class RogzitettTetel {
        public TermekSor termek = new TermekSor();
        public ArSor ar = new ArSor();
    }

    public static final class PdfTetel {
        public int id;
        public int webshopId;
        public String cikkszam = "";
        public String altCikkszam;
        public String nev = "";
        public String egyseg;
        public Double netto;
        public String kiszereles;
        public Integer utolsoImportId;
        public boolean aktiv = true;

        @Override
        public String toString() {
            String ar = netto == null ? "—" : netto + " Ft";
            return cikkszam + " · " + nev + " · " + ar;
        }
    }

    public static final class PdfArValtozas {
        public final String cikkszam;
        public final String nev;
        public final double regiNetto;
        public final double ujNetto;

        public PdfArValtozas(String cikkszam, String nev, double regiNetto, double ujNetto) {
            this.cikkszam = cikkszam;
            this.nev = nev;
            this.regiNetto = regiNetto;
            this.ujNetto = ujNetto;
        }
    }

    public static final class PdfImportEredmeny {
        public int importId;
        public int tetelDb;
        public int ujDb;
        public int arValtozottDb;
        public int elhunytDb;
        public int parositottFrissitve;
        public final List<String> ujCikkek = new ArrayList<>();
        public final List<String> arValtozottCikkek = new ArrayList<>();
        public final List<String> elhunytCikkek = new ArrayList<>();
        public final List<PdfArValtozas> arValtozasok = new ArrayList<>();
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
        public String egyseg2 = "";
        /** Másodlagos egység darabszáma 1 saját egységben (pl. Doboz→Darab: 1000). */
        public Double atvalto;
        public int kategoriaId;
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
        /** Egy karton darabszáma (pl. 16000 a „16e/karton” alapján). */
        public Integer kartonDb;
        public boolean jovahagyva;
        public String boltNev;
        public Double netto;
        public String allapot;
        public String hiba;
        public String lekerdezve;
    }

    public static final class RendelesTetel {
        public int id;
        public int termekId;
        public int webshopId;
        public double mennyiseg = 1;
        public String boltCikkszam;
        public String belsoId;
        public String termekNev;
        public String boltNev;
        public Double netto;
        public String allapot = "DRAFT";
        public String hiba;
        public String shopSorKulcs;
        public LocalDateTime frissitve;
    }
}
