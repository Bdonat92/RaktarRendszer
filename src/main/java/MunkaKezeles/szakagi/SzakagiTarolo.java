package MunkaKezeles.szakagi;

import FoSzal.Mysql;
import MunkaKezeles.gipszarajanlat.GipszNorma;
import MunkaKezeles.gipszarajanlat.GipszNormaAnyag;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Független szakági anyagtörzs és normák. A raktári {@code termekek} táblát nem írja.
 * A katalógus MySQL-mérvadó: üres törzsbe a classpath SQL fájl kerül, Java lista nem.
 */
public class SzakagiTarolo {

    private static final Logger NAPLO = Logger.getLogger(SzakagiTarolo.class.getName());
    private static final String KATALOGUS_SQL = "/sql/szakagi_gepi_foldmunka_katalogus.sql";
    private static final String FORRAS_SQL = "/sql/szakagi_gepi_foldmunka_forras.sql";
    private static final String ARAK_SQL = "/sql/szakagi_gepi_foldmunka_arak.sql";
    private static final String KOMUVES_KATALOGUS_SQL = "/sql/szakagi_komuves_katalogus.sql";
    private static final String KOMUVES_ARAK_SQL = "/sql/szakagi_komuves_arak.sql";
    private static final String NYILASZARO_KATALOGUS_SQL = "/sql/szakagi_nyilaszaro_katalogus.sql";
    private static final String NYILASZARO_ARAK_SQL = "/sql/szakagi_nyilaszaro_arak.sql";
    private static final String ACS_KATALOGUS_SQL = "/sql/szakagi_acs_katalogus.sql";
    private static final String ACS_ARAK_SQL = "/sql/szakagi_acs_arak.sql";
    private static final String TETOFEDES_KATALOGUS_SQL = "/sql/szakagi_tetofedes_katalogus.sql";
    private static final String TETOFEDES_ARAK_SQL = "/sql/szakagi_tetofedes_arak.sql";
    private static final String BADOGOZAS_KATALOGUS_SQL = "/sql/szakagi_badogozas_katalogus.sql";
    private static final String BADOGOZAS_ARAK_SQL = "/sql/szakagi_badogozas_arak.sql";
    private static final String SZIGETELES_KATALOGUS_SQL = "/sql/szakagi_szigeteles_katalogus.sql";
    private static final String SZIGETELES_ARAK_SQL = "/sql/szakagi_szigeteles_arak.sql";
    private static final String EPULETGEPESZET_KATALOGUS_SQL = "/sql/szakagi_epuletgepeszet_katalogus.sql";
    private static final String EPULETGEPESZET_ARAK_SQL = "/sql/szakagi_epuletgepeszet_arak.sql";
    private static final String KOMBI_FELVONULAS_SQL = "/sql/szakagi_gepi_foldmunka_kombi_felvonulas.sql";
    private static final String KOMUVES_ESZTRICH_SQL = "/sql/szakagi_komuves_esztrich.sql";
    private static volatile boolean semaKesz;
    /** Séma, katalógus, forrás- és ármag folyamatonként egyszer fut le siker után. */
    private static volatile boolean biztositva;
    private static final Object BIZTOSIT_ZAR = new Object();

    private final Mysql mysql;

    public SzakagiTarolo(Mysql mysql) {
        if (mysql == null) {
            throw new IllegalArgumentException("A MySQL kapcsolat hiányzik.");
        }
        this.mysql = mysql;
    }

    public void biztosit() {
        if (biztositva) {
            return;
        }
        synchronized (BIZTOSIT_ZAR) {
            if (biztositva) {
                return;
            }
            try (Connection conn = mysql.getConnection()) {
                if (!semaKesz) {
                    sema(conn);
                    semaKesz = true;
                }
                katalogusSqlHaUres(conn);
                kombiFelvonulasHaHianyzik(conn);
                komuvesKatalogusHaHianyzik(conn);
                komuvesEsztrichHaHianyzik(conn);
                nyilaszaroKatalogusHaHianyzik(conn);
                acsKatalogusHaHianyzik(conn);
                tetofedesKatalogusHaHianyzik(conn);
                badogozasKatalogusHaHianyzik(conn);
                szigetelesKatalogusHaHianyzik(conn);
                epuletgepeszetKatalogusHaHianyzik(conn);
                futtatSqlHa(conn, FORRAS_SQL, false);
                futtatSqlHa(conn, ARAK_SQL, false);
                futtatSqlHa(conn, KOMUVES_ARAK_SQL, false);
                futtatSqlHa(conn, NYILASZARO_ARAK_SQL, false);
                futtatSqlHa(conn, ACS_ARAK_SQL, false);
                futtatSqlHa(conn, TETOFEDES_ARAK_SQL, false);
                futtatSqlHa(conn, BADOGOZAS_ARAK_SQL, false);
                futtatSqlHa(conn, SZIGETELES_ARAK_SQL, false);
                futtatSqlHa(conn, EPULETGEPESZET_ARAK_SQL, false);
                biztositva = true;
            } catch (SQLException ex) {
                throw new IllegalStateException("A szakági táblák biztosítása sikertelen: " + ex.getMessage(), ex);
            }
        }
    }

    public List<SzakagiAnyag> anyagok(String szakag, String kategoria, String keres) {
        biztosit();
        String sql = "SELECT id, szakag, gyarto, cikkszam, nev, kategoria, egyseg, kiszereles, "
                + "adatlap_url, kereso_url, megjegyzes, aktiv FROM szakagi_anyag WHERE 1=1";
        List<Object> args = new ArrayList<>();
        if (szakag != null && !szakag.isBlank()) {
            sql += " AND szakag=?";
            args.add(szakag.trim());
        }
        if (kategoria != null && !kategoria.isBlank()) {
            sql += " AND kategoria=?";
            args.add(kategoria.trim());
        }
        if (keres != null && !keres.isBlank()) {
            sql += " AND (nev LIKE ? OR cikkszam LIKE ? OR gyarto LIKE ?)";
            String like = "%" + keres.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql += " ORDER BY szakag, kategoria, nev, id";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < args.size(); i++) {
                ps.setObject(i + 1, args.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<SzakagiAnyag> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(olvasAnyag(rs));
                }
                return lista;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági anyagok olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public SzakagiAnyag anyag(int id) {
        biztosit();
        String sql = "SELECT id, szakag, gyarto, cikkszam, nev, kategoria, egyseg, kiszereles, "
                + "adatlap_url, kereso_url, megjegyzes, aktiv FROM szakagi_anyag WHERE id=?";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? olvasAnyag(rs) : null;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági anyag olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public int mentesAnyag(SzakagiAnyag anyag, String irta) {
        if (anyag == null) {
            throw new IllegalArgumentException("Az anyag hiányzik.");
        }
        biztosit();
        try (Connection conn = mysql.getConnection()) {
            if (anyag.id <= 0) {
                String sql = "INSERT INTO szakagi_anyag (szakag, gyarto, cikkszam, nev, kategoria, egyseg, "
                        + "kiszereles, adatlap_url, kereso_url, megjegyzes, aktiv) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    kotAnyag(ps, anyag);
                    ps.executeUpdate();
                    anyag.id = ujId(ps);
                }
                naplo(conn, anyag.id, irta, "anyag", "", anyag.nev);
                return anyag.id;
            }
            SzakagiAnyag regi = anyag(anyag.id);
            String sql = "UPDATE szakagi_anyag SET szakag=?, gyarto=?, cikkszam=?, nev=?, kategoria=?, egyseg=?, "
                    + "kiszereles=?, adatlap_url=?, kereso_url=?, megjegyzes=?, aktiv=? WHERE id=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                kotAnyag(ps, anyag);
                ps.setInt(12, anyag.id);
                ps.executeUpdate();
            }
            if (regi != null) {
                naploValtozas(conn, anyag.id, irta, "nev", regi.nev, anyag.nev);
                naploValtozas(conn, anyag.id, irta, "cikkszam", regi.cikkszam, anyag.cikkszam);
                naploValtozas(conn, anyag.id, irta, "egyseg", regi.egyseg, anyag.egyseg);
                naploValtozas(conn, anyag.id, irta, "kategoria", regi.kategoria, anyag.kategoria);
            }
            return anyag.id;
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági anyag mentése sikertelen: " + ex.getMessage(), ex);
        }
    }

    public List<SzakagiAnyagAr> arak(int anyagId) {
        biztosit();
        String sql = "SELECT id, anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, "
                + "beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv "
                + "FROM szakagi_anyag_ar WHERE anyag_id=? ORDER BY kezi DESC, lekeres_ideje DESC, id DESC";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, anyagId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SzakagiAnyagAr> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(olvasAr(rs));
                }
                return lista;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági árak olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public SzakagiAnyagAr valasztottAr(int anyagId, String egyseg) {
        return SzakagiArValaszto.valaszt(arak(anyagId), egyseg);
    }

    /** Az összes szakági ár egy lekérdezéssel, anyagazonosító szerint. */
    public List<SzakagiAnyagAr> arakMind() {
        biztosit();
        try (Connection conn = mysql.getConnection()) {
            return arakMindNyers(conn);
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági árak olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** Listaárak tömegesen: anyagazonosító → érvényes ár. Nincs anyagonkénti lekérdezés. */
    public Map<Integer, SzakagiAnyagAr> valasztottArak(List<SzakagiAnyag> anyagok) {
        Map<Integer, List<SzakagiAnyagAr>> csoport = SzakagiArValaszto.csoportosit(arakMind());
        Map<Integer, SzakagiAnyagAr> ki = new LinkedHashMap<>();
        if (anyagok == null) {
            return ki;
        }
        for (SzakagiAnyag anyag : anyagok) {
            if (anyag == null) {
                continue;
            }
            ki.put(anyag.id, SzakagiArValaszto.valaszt(csoport.get(anyag.id), anyag.egyseg));
        }
        return ki;
    }

    public void mentesKeziAr(int anyagId, double netto, String egyseg, String megjegyzes, String irta) {
        if (netto <= 0 || Double.isNaN(netto) || Double.isInfinite(netto)) {
            throw new IllegalArgumentException("A kézi nettó egységár legyen pozitív.");
        }
        biztosit();
        try (Connection conn = mysql.getConnection()) {
            SzakagiAnyag anyag = anyag(anyagId);
            String egy = egyseg == null || egyseg.isBlank()
                    ? (anyag == null ? "" : anyag.egyseg) : egyseg.trim();
            SzakagiAnyagAr elozo = SzakagiArValaszto.valaszt(arak(anyagId), egy);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE szakagi_anyag_ar SET aktiv=0 WHERE anyag_id=? AND kezi=1 AND aktiv=1")) {
                ps.setInt(1, anyagId);
                ps.executeUpdate();
            }
            String sql = "INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, "
                    + "lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv) "
                    + "VALUES (?,?,?,?,?,?,?,?,1,0,?,1)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, anyagId);
                ps.setDouble(2, netto);
                ps.setString(3, "HUF");
                ps.setString(4, egy);
                ps.setString(5, "");
                ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
                ps.setString(7, "kézi felülírás");
                ps.setString(8, "nettó");
                ps.setString(9, megjegyzes == null ? "" : megjegyzes);
                ps.executeUpdate();
            }
            String regi = elozo == null || elozo.nettoEgysegar == null ? "" : String.valueOf(elozo.nettoEgysegar);
            naplo(conn, anyagId, irta, "kezi_ar", regi, String.valueOf(netto));
        } catch (SQLException ex) {
            throw new IllegalStateException("A kézi ár mentése sikertelen: " + ex.getMessage(), ex);
        }
    }

    /**
     * Internetes ár mentése. Ha van aktív kézi ár, csendben nem ír felül: hamisat ad vissza.
     */
    public boolean mentesInternetesAr(int anyagId, double netto, String egyseg, String forrasUrl,
            String beszallito, String afaJelleg, String irta) {
        if (netto <= 0 || Double.isNaN(netto) || Double.isInfinite(netto)) {
            return false;
        }
        if (forrasUrl == null || forrasUrl.isBlank()) {
            return false;
        }
        biztosit();
        List<SzakagiAnyagAr> meglevo = arak(anyagId);
        if (!SzakagiArValaszto.internetesFrissitesIrhat(meglevo)) {
            try (Connection conn = mysql.getConnection()) {
                naplo(conn, anyagId, irta, "internetes_ar", "kézi ár érvényben",
                        "kihagyva: " + netto + " " + forrasUrl);
            } catch (SQLException ex) {
                NAPLO.warning("A kézi ár védelmének naplózása sikertelen: " + ex.getMessage());
            }
            return false;
        }
        try (Connection conn = mysql.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE szakagi_anyag_ar SET aktiv=0 WHERE anyag_id=? AND internetes=1 AND kezi=0 AND aktiv=1")) {
                ps.setInt(1, anyagId);
                ps.executeUpdate();
            }
            String sql = "INSERT INTO szakagi_anyag_ar (anyag_id, netto_egysegar, penznem, egyseg, forras_url, "
                    + "lekeres_ideje, beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv) "
                    + "VALUES (?,?,?,?,?,?,?,?,0,1,?,1)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, anyagId);
                ps.setDouble(2, netto);
                ps.setString(3, "HUF");
                ps.setString(4, egyseg == null ? "" : egyseg);
                ps.setString(5, forrasUrl.trim());
                ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
                ps.setString(7, beszallito == null ? "" : beszallito);
                ps.setString(8, afaJelleg == null || afaJelleg.isBlank() ? "nettó" : afaJelleg);
                ps.setString(9, SzakagiArValaszto.SZABALY);
                ps.executeUpdate();
            }
            naplo(conn, anyagId, irta, "internetes_ar", "", netto + " | " + forrasUrl);
            return true;
        } catch (SQLException ex) {
            throw new IllegalStateException("Az internetes ár mentése sikertelen: " + ex.getMessage(), ex);
        }
    }

    public List<SzakagiAnyagNaplo> naplok(int anyagId) {
        biztosit();
        String sql = "SELECT id, anyag_id, irta, mikor, mezo, regi_ertek, uj_ertek "
                + "FROM szakagi_anyag_naplo WHERE anyag_id=? ORDER BY mikor DESC, id DESC";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, anyagId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SzakagiAnyagNaplo> lista = new ArrayList<>();
                while (rs.next()) {
                    SzakagiAnyagNaplo n = new SzakagiAnyagNaplo();
                    n.id = rs.getInt("id");
                    int aid = rs.getInt("anyag_id");
                    n.anyagId = rs.wasNull() ? null : aid;
                    n.irta = ures(rs.getString("irta"));
                    Timestamp t = rs.getTimestamp("mikor");
                    n.mikor = t == null ? null : t.toLocalDateTime();
                    n.mezo = ures(rs.getString("mezo"));
                    n.regiErtek = ures(rs.getString("regi_ertek"));
                    n.ujErtek = ures(rs.getString("uj_ertek"));
                    lista.add(n);
                }
                return lista;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A módosítási napló olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public List<SzakagiNorma> normak(boolean csakAktiv) {
        biztosit();
        String sql = "SELECT id, szakag, kategoria, kod, nev, ajanlat_nev, egyseg, gepora_per_egyseg, "
                + "szakmunkas_ora_per_egyseg, ora_per_egyseg, gep_tipus, hulladek, megjegyzes, ora_indoklas, "
                + "sorrend, aktiv FROM szakagi_norma";
        if (csakAktiv) {
            sql += " WHERE aktiv=1";
        }
        sql += " ORDER BY szakag, kategoria, sorrend, id";
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<SzakagiNorma> lista = new ArrayList<>();
            Map<Integer, SzakagiNorma> szerint = new LinkedHashMap<>();
            while (rs.next()) {
                SzakagiNorma n = olvasNorma(rs);
                lista.add(n);
                szerint.put(n.id, n);
            }
            olvasNormaAnyagok(conn, szerint);
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági normák olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public List<SzakagiNorma> normakAnyaghoz(int anyagId) {
        biztosit();
        String sql = "SELECT DISTINCT n.id, n.szakag, n.kategoria, n.kod, n.nev, n.ajanlat_nev, n.egyseg, "
                + "n.gepora_per_egyseg, n.szakmunkas_ora_per_egyseg, n.ora_per_egyseg, n.gep_tipus, n.hulladek, "
                + "n.megjegyzes, n.ora_indoklas, n.sorrend, n.aktiv "
                + "FROM szakagi_norma n INNER JOIN szakagi_norma_anyag na ON na.norma_id = n.id "
                + "WHERE na.anyag_id=? ORDER BY n.szakag, n.kategoria, n.sorrend, n.id";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, anyagId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SzakagiNorma> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(olvasNorma(rs));
                }
                return lista;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A kapcsolt normák olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public void mentesNorma(SzakagiNorma norma, String irta) {
        if (norma == null || norma.id <= 0) {
            throw new IllegalArgumentException("A norma azonosítója hiányzik.");
        }
        biztosit();
        String sql = "UPDATE szakagi_norma SET kategoria=?, kod=?, nev=?, ajanlat_nev=?, egyseg=?, "
                + "gepora_per_egyseg=?, szakmunkas_ora_per_egyseg=?, ora_per_egyseg=?, gep_tipus=?, "
                + "hulladek=?, megjegyzes=?, ora_indoklas=?, aktiv=? WHERE id=?";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ures(norma.kategoria));
            ps.setString(2, ures(norma.kod));
            ps.setString(3, ures(norma.nev));
            ps.setString(4, ures(norma.ajanlatNev));
            ps.setString(5, ures(norma.egyseg));
            ps.setDouble(6, norma.geporaPerEgyseg);
            ps.setDouble(7, norma.szakmunkasOraPerEgyseg);
            ps.setDouble(8, norma.oraPerEgyseg);
            ps.setString(9, ures(norma.gepTipus));
            ps.setDouble(10, norma.hulladek);
            ps.setString(11, ures(norma.megjegyzes));
            ps.setString(12, ures(norma.oraIndoklas));
            ps.setBoolean(13, norma.aktiv);
            ps.setInt(14, norma.id);
            ps.executeUpdate();
            naplo(conn, null, irta, "norma", "", norma.kod);
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági norma mentése sikertelen: " + ex.getMessage(), ex);
        }
    }

    public List<GipszNorma> normakMintGipsz() {
        List<SzakagiNorma> forras = normak(false);
        List<GipszNorma> lista = new ArrayList<>();
        for (SzakagiNorma n : forras) {
            lista.add(mintGipsz(n));
        }
        return lista;
    }

    public static GipszNorma mintGipsz(SzakagiNorma n) {
        GipszNorma g = new GipszNorma();
        g.id = SzakagiAzon.kalkulacioId(n.id);
        g.szakag = n.szakag;
        g.szakagi = true;
        g.kategoria = n.kategoria;
        g.eszkozKategoria = SzakagiAzon.normaFaUtvonal(n.szakag, n.kategoria);
        g.kod = n.kod;
        g.nev = n.nev;
        g.ajanlatNev = n.ajanlatNev == null || n.ajanlatNev.isBlank() ? n.nev : n.ajanlatNev;
        g.egyseg = n.egyseg;
        g.oraPerEgyseg = n.oraPerEgyseg > 0 ? n.oraPerEgyseg : (n.geporaPerEgyseg + n.szakmunkasOraPerEgyseg);
        g.geporaPerEgyseg = n.geporaPerEgyseg;
        g.szakmunkasOraPerEgyseg = n.szakmunkasOraPerEgyseg;
        g.gepTipus = n.gepTipus;
        g.hulladek = n.hulladek;
        g.hulladekSajat = true;
        g.megjegyzes = n.megjegyzes;
        g.sorrend = n.sorrend;
        g.aktiv = n.aktiv;
        g.anyagFeloldva = true;
        g.anyagok = new ArrayList<>();
        if (n.anyagok != null) {
            for (SzakagiNormaAnyag a : n.anyagok) {
                if (a == null) {
                    continue;
                }
                GipszNormaAnyag ga = new GipszNormaAnyag();
                ga.id = a.id;
                ga.normaId = g.id;
                ga.szerep = a.szerep;
                ga.nev = a.anyagNev;
                ga.termekNev = a.anyagNev;
                ga.egyseg = a.egyseg == null || a.egyseg.isBlank() ? a.anyagEgyseg : a.egyseg;
                ga.mennyisegPerEgyseg = a.mennyisegPerEgyseg;
                ga.hulladek = a.veszteseg;
                ga.fuggetlen = true;
                ga.szakagiAnyagId = a.anyagId;
                ga.termekId = null;
                ga.egysegar = a.nettoEgysegar == null ? 0 : a.nettoEgysegar;
                ga.arHianyzik = a.arHianyzik || ga.egysegar <= 0;
                ga.beszallitoNev = a.keziAr ? "kézi ár" : (a.arHianyzik ? "árazatlan" : a.arForras);
                g.anyagok.add(ga);
            }
        }
        return g;
    }

    public List<String> szakagak() {
        return distinct("SELECT szakag FROM ("
                + "SELECT DISTINCT szakag FROM szakagi_anyag WHERE szakag<>'' "
                + "UNION SELECT DISTINCT szakag FROM szakagi_norma WHERE szakag<>''"
                + ") s ORDER BY szakag");
    }

    public List<String> kategoriak(String szakag) {
        biztosit();
        String sql = "SELECT DISTINCT kategoria FROM szakagi_anyag WHERE kategoria<>''";
        if (szakag != null && !szakag.isBlank()) {
            sql += " AND szakag=?";
        }
        sql += " ORDER BY kategoria";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            if (szakag != null && !szakag.isBlank()) {
                ps.setString(1, szakag.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<String> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(ures(rs.getString(1)));
                }
                return lista;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági kategóriák olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    private List<String> distinct(String sql) {
        biztosit();
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<String> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(ures(rs.getString(1)));
            }
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("A szakági lista olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    private void olvasNormaAnyagok(Connection conn, Map<Integer, SzakagiNorma> szerint) throws SQLException {
        String sql = "SELECT na.id, na.norma_id, na.anyag_id, na.szerep, na.mennyiseg_per_egyseg, na.egyseg, "
                + "na.veszteseg, na.sorrend, a.nev, a.egyseg AS anyag_egyseg "
                + "FROM szakagi_norma_anyag na INNER JOIN szakagi_anyag a ON a.id = na.anyag_id "
                + "ORDER BY na.norma_id, na.sorrend, na.id";
        Map<Integer, List<SzakagiAnyagAr>> arak = SzakagiArValaszto.csoportosit(arakMindNyers(conn));
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                SzakagiNorma norma = szerint.get(rs.getInt("norma_id"));
                if (norma == null) {
                    continue;
                }
                SzakagiNormaAnyag a = new SzakagiNormaAnyag();
                a.id = rs.getInt("id");
                a.normaId = rs.getInt("norma_id");
                a.anyagId = rs.getInt("anyag_id");
                a.szerep = ures(rs.getString("szerep"));
                a.mennyisegPerEgyseg = rs.getDouble("mennyiseg_per_egyseg");
                a.egyseg = ures(rs.getString("egyseg"));
                a.veszteseg = rs.getDouble("veszteseg");
                a.sorrend = rs.getInt("sorrend");
                a.anyagNev = ures(rs.getString("nev"));
                a.anyagEgyseg = ures(rs.getString("anyag_egyseg"));
                SzakagiAnyagAr ar = SzakagiArValaszto.valaszt(arak.get(a.anyagId),
                        a.egyseg.isBlank() ? a.anyagEgyseg : a.egyseg);
                if (ar != null && ar.vanAr()) {
                    a.nettoEgysegar = ar.nettoEgysegar;
                    a.arHianyzik = false;
                    a.keziAr = ar.kezi;
                    a.arForras = ar.kezi ? "kézi ár" : ures(ar.forrasUrl);
                } else {
                    a.nettoEgysegar = null;
                    a.arHianyzik = true;
                }
                norma.anyagok.add(a);
            }
        }
    }

    private List<SzakagiAnyagAr> arakMindNyers(Connection conn) throws SQLException {
        String sql = "SELECT id, anyag_id, netto_egysegar, penznem, egyseg, forras_url, lekeres_ideje, "
                + "beszallito, afa_jelleg, kezi, internetes, megjegyzes, aktiv "
                + "FROM szakagi_anyag_ar ORDER BY anyag_id, kezi DESC, lekeres_ideje DESC, id DESC";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            List<SzakagiAnyagAr> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(olvasAr(rs));
            }
            return lista;
        }
    }

    private void sema(Connection conn) throws SQLException {
        String[] sql = {
            "CREATE TABLE IF NOT EXISTS szakagi_anyag ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "szakag VARCHAR(80) NOT NULL DEFAULT '', "
            + "gyarto VARCHAR(160) NOT NULL DEFAULT '', "
            + "cikkszam VARCHAR(80) NOT NULL DEFAULT '', "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "kategoria VARCHAR(80) NOT NULL DEFAULT '', "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT '', "
            + "kiszereles VARCHAR(80) NOT NULL DEFAULT '', "
            + "adatlap_url VARCHAR(800) NOT NULL DEFAULT '', "
            + "kereso_url VARCHAR(800) NOT NULL DEFAULT '', "
            + "megjegyzes TEXT NULL, "
            + "aktiv TINYINT(1) NOT NULL DEFAULT 1, "
            + "KEY ix_szakagi_anyag_lista (szakag, kategoria, nev)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS szakagi_norma ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "szakag VARCHAR(80) NOT NULL DEFAULT '', "
            + "kategoria VARCHAR(80) NOT NULL DEFAULT '', "
            + "kod VARCHAR(40) NOT NULL DEFAULT '', "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "ajanlat_nev VARCHAR(500) NOT NULL DEFAULT '', "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT 'm3', "
            + "gepora_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "szakmunkas_ora_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "ora_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "gep_tipus VARCHAR(80) NOT NULL DEFAULT '', "
            + "hulladek DOUBLE NOT NULL DEFAULT 0, "
            + "megjegyzes TEXT NULL, "
            + "ora_indoklas TEXT NULL, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "aktiv TINYINT(1) NOT NULL DEFAULT 1, "
            + "UNIQUE KEY ux_szakagi_norma_kod (szakag, kod), "
            + "KEY ix_szakagi_norma_lista (aktiv, szakag, kategoria, sorrend)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS szakagi_norma_anyag ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "norma_id INT NOT NULL, "
            + "anyag_id INT NOT NULL, "
            + "szerep VARCHAR(40) NOT NULL DEFAULT '', "
            + "mennyiseg_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT '', "
            + "veszteseg DOUBLE NOT NULL DEFAULT 0, "
            + "sorrend INT NOT NULL DEFAULT 0, "
            + "KEY ix_szakagi_norma_anyag (norma_id, sorrend), "
            + "KEY ix_szakagi_norma_anyag_anyag (anyag_id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS szakagi_anyag_ar ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "anyag_id INT NOT NULL, "
            + "netto_egysegar DOUBLE NULL, "
            + "penznem VARCHAR(8) NOT NULL DEFAULT 'HUF', "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT '', "
            + "forras_url VARCHAR(800) NOT NULL DEFAULT '', "
            + "lekeres_ideje DATETIME NULL, "
            + "beszallito VARCHAR(160) NOT NULL DEFAULT '', "
            + "afa_jelleg VARCHAR(40) NOT NULL DEFAULT 'nettó', "
            + "kezi TINYINT(1) NOT NULL DEFAULT 0, "
            + "internetes TINYINT(1) NOT NULL DEFAULT 0, "
            + "megjegyzes VARCHAR(500) NOT NULL DEFAULT '', "
            + "aktiv TINYINT(1) NOT NULL DEFAULT 1, "
            + "KEY ix_szakagi_anyag_ar (anyag_id, aktiv, kezi)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS szakagi_anyag_naplo ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "anyag_id INT NULL, "
            + "irta VARCHAR(120) NOT NULL DEFAULT '', "
            + "mikor DATETIME NOT NULL, "
            + "mezo VARCHAR(80) NOT NULL DEFAULT '', "
            + "regi_ertek TEXT NULL, "
            + "uj_ertek TEXT NULL, "
            + "KEY ix_szakagi_naplo_anyag (anyag_id, mikor)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
        };
        try (Statement st = conn.createStatement()) {
            for (String s : sql) {
                st.execute(s);
            }
        }
    }

    private void katalogusSqlHaUres(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_GEPI_FOLDMUNKA) > 0) {
            return;
        }
        futtatSqlHa(conn, KATALOGUS_SQL, false);
        NAPLO.info("Szakági katalógus SQL betöltve.");
    }

    /**
     * Már betöltött földmunka törzsbe a kombi-traktor ki-be állás tételét teszi be, ha hiányzik,
     * meglévő GF-FEL-KOMBI sornál pedig a saját lábon érkező ki-be állás tartalmát írja.
     * Az üres kapu ezt nem pótolja. Azonosítás: szakág + kód. Más GF sort nem ír.
     */
    private void kombiFelvonulasHaHianyzik(Connection conn) throws SQLException {
        futtatSqlHa(conn, KOMBI_FELVONULAS_SQL, false);
        NAPLO.info("Kombi-traktor ki-be állás norma biztosítva.");
    }

    /** Kőműves: csak akkor tölt, ha ennek a szakágnak még nincs normája. Második indulás nem dupláz. */
    private void komuvesKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_KOMUVES) > 0) {
            return;
        }
        futtatSqlHa(conn, KOMUVES_KATALOGUS_SQL, false);
        NAPLO.info("Kőműves katalógus SQL betöltve.");
    }

    /**
     * Már betöltött kőműves törzsbe az esztrich beton tételét teszi be, ha hiányzik.
     * Az üres kapu ezt nem pótolja. Azonosítás: szakág + kód. Más KM sort nem ír.
     */
    private void komuvesEsztrichHaHianyzik(Connection conn) throws SQLException {
        futtatSqlHa(conn, KOMUVES_ESZTRICH_SQL, false);
        NAPLO.info("Kőműves esztrich beton norma biztosítva.");
    }

    /** Nyílászáró: csak akkor tölt, ha ennek a szakágnak még nincs normája. Második indulás nem dupláz. */
    private void nyilaszaroKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_NYILASZARO) > 0) {
            return;
        }
        futtatSqlHa(conn, NYILASZARO_KATALOGUS_SQL, false);
        NAPLO.info("Nyílászáró katalógus SQL betöltve.");
    }

    /** Ács: csak akkor tölt, ha ennek a szakágnak még nincs normája. */
    private void acsKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_ACS) > 0) {
            return;
        }
        futtatSqlHa(conn, ACS_KATALOGUS_SQL, false);
        NAPLO.info("Ács katalógus SQL betöltve.");
    }

    /** Tetőfedés: csak akkor tölt, ha ennek a szakágnak még nincs normája. */
    private void tetofedesKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_TETOFEDES) > 0) {
            return;
        }
        futtatSqlHa(conn, TETOFEDES_KATALOGUS_SQL, false);
        NAPLO.info("Tetőfedés katalógus SQL betöltve.");
    }

    /** Bádogozás: csak akkor tölt, ha ennek a szakágnak még nincs normája. */
    private void badogozasKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_BADOGOZAS) > 0) {
            return;
        }
        futtatSqlHa(conn, BADOGOZAS_KATALOGUS_SQL, false);
        NAPLO.info("Bádogozás katalógus SQL betöltve.");
    }

    /** Szigetelés: csak akkor tölt, ha ennek a szakágnak még nincs normája. */
    private void szigetelesKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_SZIGETELES) > 0) {
            return;
        }
        futtatSqlHa(conn, SZIGETELES_KATALOGUS_SQL, false);
        NAPLO.info("Szigetelés katalógus SQL betöltve.");
    }

    /** Épületgépészet: csak akkor tölt, ha ennek a szakágnak még nincs normája. */
    private void epuletgepeszetKatalogusHaHianyzik(Connection conn) throws SQLException {
        if (darabSzakag(conn, SzakagiAzon.SZAKAG_EPULETGEPESZET) > 0) {
            return;
        }
        futtatSqlHa(conn, EPULETGEPESZET_KATALOGUS_SQL, false);
        NAPLO.info("Épületgépészet katalógus SQL betöltve.");
    }

    /** Teszthez: a folyamatonkénti gyorsítótár ürítése, hogy a második biztosítás újra fusson. */
    void ujraBiztositTesztnek() {
        synchronized (BIZTOSIT_ZAR) {
            biztositva = false;
        }
        biztosit();
    }

    private void futtatSqlHa(Connection conn, String eroforras, boolean csakUresUrl) throws SQLException {
        if (csakUresUrl && darab(conn,
                "SELECT COUNT(*) FROM szakagi_anyag WHERE kereso_url IS NULL OR kereso_url=''") == 0) {
            return;
        }
        InputStream in = SzakagiTarolo.class.getResourceAsStream(eroforras);
        if (in == null) {
            NAPLO.warning("A szakági SQL nem található: " + eroforras);
            return;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String sor;
            while ((sor = br.readLine()) != null) {
                String t = sor.trim();
                if (t.isEmpty() || t.startsWith("--")) {
                    continue;
                }
                sb.append(sor).append('\n');
            }
        } catch (Exception ex) {
            throw new SQLException("A szakági SQL olvasása sikertelen: " + ex.getMessage(), ex);
        }
        String[] reszek = sb.toString().split(";");
        try (Statement st = conn.createStatement()) {
            for (String resz : reszek) {
                String sql = resz.trim();
                if (!sql.isEmpty()) {
                    st.executeUpdate(sql);
                }
            }
        }
    }

    private static void kotAnyag(PreparedStatement ps, SzakagiAnyag anyag) throws SQLException {
        ps.setString(1, ures(anyag.szakag));
        ps.setString(2, ures(anyag.gyarto));
        ps.setString(3, ures(anyag.cikkszam));
        ps.setString(4, ures(anyag.nev));
        ps.setString(5, ures(anyag.kategoria));
        ps.setString(6, ures(anyag.egyseg));
        ps.setString(7, ures(anyag.kiszereles));
        ps.setString(8, ures(anyag.adatlapUrl));
        ps.setString(9, ures(anyag.keresoUrl));
        ps.setString(10, ures(anyag.megjegyzes));
        ps.setBoolean(11, anyag.aktiv);
    }

    private static SzakagiAnyag olvasAnyag(ResultSet rs) throws SQLException {
        SzakagiAnyag a = new SzakagiAnyag();
        a.id = rs.getInt("id");
        a.szakag = ures(rs.getString("szakag"));
        a.gyarto = ures(rs.getString("gyarto"));
        a.cikkszam = ures(rs.getString("cikkszam"));
        a.nev = ures(rs.getString("nev"));
        a.kategoria = ures(rs.getString("kategoria"));
        a.egyseg = ures(rs.getString("egyseg"));
        a.kiszereles = ures(rs.getString("kiszereles"));
        a.adatlapUrl = ures(rs.getString("adatlap_url"));
        a.keresoUrl = ures(rs.getString("kereso_url"));
        a.megjegyzes = ures(rs.getString("megjegyzes"));
        a.aktiv = rs.getBoolean("aktiv");
        return a;
    }

    private static SzakagiNorma olvasNorma(ResultSet rs) throws SQLException {
        SzakagiNorma n = new SzakagiNorma();
        n.id = rs.getInt("id");
        n.szakag = ures(rs.getString("szakag"));
        n.kategoria = ures(rs.getString("kategoria"));
        n.kod = ures(rs.getString("kod"));
        n.nev = ures(rs.getString("nev"));
        n.ajanlatNev = ures(rs.getString("ajanlat_nev"));
        n.egyseg = ures(rs.getString("egyseg"));
        n.geporaPerEgyseg = rs.getDouble("gepora_per_egyseg");
        n.szakmunkasOraPerEgyseg = rs.getDouble("szakmunkas_ora_per_egyseg");
        n.oraPerEgyseg = rs.getDouble("ora_per_egyseg");
        n.gepTipus = ures(rs.getString("gep_tipus"));
        n.hulladek = rs.getDouble("hulladek");
        n.megjegyzes = ures(rs.getString("megjegyzes"));
        n.oraIndoklas = ures(rs.getString("ora_indoklas"));
        n.sorrend = rs.getInt("sorrend");
        n.aktiv = rs.getBoolean("aktiv");
        n.anyagok = new ArrayList<>();
        return n;
    }

    private static SzakagiAnyagAr olvasAr(ResultSet rs) throws SQLException {
        SzakagiAnyagAr a = new SzakagiAnyagAr();
        a.id = rs.getInt("id");
        a.anyagId = rs.getInt("anyag_id");
        double netto = rs.getDouble("netto_egysegar");
        a.nettoEgysegar = rs.wasNull() ? null : netto;
        a.penznem = ures(rs.getString("penznem"));
        a.egyseg = ures(rs.getString("egyseg"));
        a.forrasUrl = ures(rs.getString("forras_url"));
        Timestamp t = rs.getTimestamp("lekeres_ideje");
        a.lekeresIdeje = t == null ? null : t.toLocalDateTime();
        a.beszallito = ures(rs.getString("beszallito"));
        a.afaJelleg = ures(rs.getString("afa_jelleg"));
        a.kezi = rs.getBoolean("kezi");
        a.internetes = rs.getBoolean("internetes");
        a.megjegyzes = ures(rs.getString("megjegyzes"));
        a.aktiv = rs.getBoolean("aktiv");
        return a;
    }

    private void naploValtozas(Connection conn, Integer anyagId, String irta, String mezo, String regi, String uj)
            throws SQLException {
        if (ures(regi).equals(ures(uj))) {
            return;
        }
        naplo(conn, anyagId, irta, mezo, regi, uj);
    }

    private void naplo(Connection conn, Integer anyagId, String irta, String mezo, String regi, String uj)
            throws SQLException {
        String sql = "INSERT INTO szakagi_anyag_naplo (anyag_id, irta, mikor, mezo, regi_ertek, uj_ertek) "
                + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (anyagId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, anyagId);
            }
            ps.setString(2, irta == null || irta.isBlank() ? "ismeretlen" : irta);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(4, mezo);
            ps.setString(5, regi);
            ps.setString(6, uj);
            ps.executeUpdate();
        }
    }

    private static int darab(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static int darabSzakag(Connection conn, String szakag) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM szakagi_norma WHERE szakag=?")) {
            ps.setString(1, szakag);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static int ujId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Nincs új azonosító.");
    }

    private static String ures(String s) {
        return s == null ? "" : s;
    }
}
