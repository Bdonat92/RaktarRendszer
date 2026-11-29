package MunkaKezeles.gipszarajanlat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A gipsz normát a meglévő eszkozok / eszkoz_termekek / eszkozkategoriak táblákhoz köti.
 * Az anyagok egyetlen forrása az eszkoz_termekek (termek_id, mennyiség, egység, beszállító).
 * A gipsz_norma_anyag nem tükröződik; az óra, a hulladék és a kiosztás a gipsz_norma soron marad.
 */
final class GipszEszkozKapocs {

    static final String RAJZON_MARAD = "Az eszköz a rajz miatt megmarad.";
    static final String GYOKER = "Gipszkartonszerelés";

    private GipszEszkozKapocs() {
    }

    static boolean kesz(Connection conn) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM gipsz_norma n WHERE n.eszkoz_id IS NULL OR n.eszkoz_id<=0 "
                + "OR NOT EXISTS (SELECT 1 FROM eszkozok e WHERE e.id=n.eszkoz_id "
                + "AND e.kategoria LIKE 'Gipszkartonszerelés / %')) "
                + "+ (SELECT COUNT(*) FROM eszkozok e WHERE TRIM(e.kategoria)='Gipszkartonszerelés' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma n WHERE n.eszkoz_id=e.id) "
                + "AND NOT EXISTS (SELECT 1 FROM rajzelem r WHERE r.nev=e.nev OR r.ertek=e.nev))";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    /** Eszköz-kapcsolás; anyagot a régi gipsz_norma_anyagból soha nem másol vissza. */
    static void szinkron(Connection conn) throws SQLException {
        szinkron(conn, false);
    }

    /**
     * @param egyszeriAnyagMasolas csak az üres katalógus első feltöltésénél true:
     *        akkor tölti az üres eszkoz_termekeket a seed gipsz_norma_anyagból.
     *        Mentéskor / indításkor false — az eszköz a mérvadó, a norma nem tölt vissza.
     */
    static void szinkron(Connection conn, boolean egyszeriAnyagMasolas) throws SQLException {
        if (kesz(conn)) {
            return;
        }
        regiGipszTorles(conn);
        Map<String, Integer> nevSzerint = new HashMap<>();
        Set<Integer> letezo = new HashSet<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT id, nev FROM eszkozok")) {
            while (rs.next()) {
                int id = rs.getInt("id");
                letezo.add(id);
                String nev = kulcs(rs.getString("nev"));
                if (!nev.isEmpty()) {
                    nevSzerint.putIfAbsent(nev, id);
                }
            }
        }
        List<GipszNorma> normak = olvasNormak(conn);
        Map<Integer, List<GipszNormaAnyag>> anyagok = egyszeriAnyagMasolas
                ? olvasAnyagok(conn) : Map.of();
        Set<Integer> foglalt = new HashSet<>();
        for (GipszNorma norma : normak) {
            if (norma.eszkozId != null && norma.eszkozId > 0) {
                foglalt.add(norma.eszkozId);
            }
        }
        for (GipszNorma norma : normak) {
            List<GipszNormaAnyag> lista = anyagok.getOrDefault(norma.id, new ArrayList<>());
            int eredeti = norma.eszkozId == null ? 0 : norma.eszkozId;
            int eszkozId = eredeti;
            if (eszkozId > 0 && !letezo.contains(eszkozId)) {
                eszkozId = 0;
            }
            String ut = kategoriaUtvonal(norma.kategoria);
            String tipus = rajzTipus(norma);
            String nev = eszkozNev(norma);
            kategoriaBiztos(conn, ut);
            if (eszkozId <= 0) {
                Integer talalat = nevSzerint.get(kulcs(nev));
                if (talalat == null) {
                    talalat = nevSzerint.get(kulcs(norma.kod));
                }
                if (talalat != null && !foglalt.contains(talalat)) {
                    eszkozId = talalat;
                } else {
                    if (talalat != null) {
                        nev = szabadNev(nev, norma.kod, nevSzerint);
                    }
                    eszkozId = beszurEszkoz(conn, nev, ut, tipus);
                    letezo.add(eszkozId);
                    nevSzerint.put(kulcs(nev), eszkozId);
                    kategoriaFrissit(conn, eszkozId, ut);
                }
            }
            if (eredeti > 0 && eredeti == eszkozId) {
                kategoriaFrissit(conn, eszkozId, ut);
            }
            foglalt.add(eszkozId);
            if (norma.eszkozId == null || norma.eszkozId != eszkozId) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE gipsz_norma SET eszkoz_id=? WHERE id=?")) {
                    ps.setInt(1, eszkozId);
                    ps.setInt(2, norma.id);
                    ps.executeUpdate();
                }
            }
            if (!egyszeriAnyagMasolas) {
                continue;
            }
            // Rendszerminősített (RM-*): az anyaglista az eszkoz_termekeken van;
            // üres gipsz_norma_anyagból ne írjon vissza régi / seed párosítást.
            if (norma.kod != null && norma.kod.toUpperCase(Locale.ROOT).startsWith("RM-")) {
                continue;
            }
            anyagotMasol(conn, eszkozId, lista);
        }
        uresGipszKategoria(conn, normak);
    }

    /**
     * A normák anyaglistáját kizárólag az eszkoz_termekekből tölti.
     * Név/kategória az eszközről jön; szerep a terméknévből következik futásidőben.
     */
    static void alkalmaz(Connection conn, List<GipszNorma> normak) throws SQLException {
        if (normak == null || normak.isEmpty()) {
            return;
        }
        biztosEszkozTermekOszlopok(conn);
        biztosAjanlatNevOszlop(conn);
        Map<Integer, String[]> eszkoz = new HashMap<>();
        boolean vanAjanlatNev = vanOszlop(conn, "eszkozok", "ajanlat_nev");
        String eszkozSql = vanAjanlatNev
                ? "SELECT e.id, e.nev, e.kategoria, e.ajanlat_nev FROM eszkozok e "
                    + "INNER JOIN gipsz_norma n ON n.eszkoz_id=e.id"
                : "SELECT e.id, e.nev, e.kategoria FROM eszkozok e "
                    + "INNER JOIN gipsz_norma n ON n.eszkoz_id=e.id";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(eszkozSql)) {
            while (rs.next()) {
                String ajanlat = "";
                if (vanAjanlatNev) {
                    ajanlat = rs.getString("ajanlat_nev") == null ? "" : rs.getString("ajanlat_nev").trim();
                }
                eszkoz.put(rs.getInt("id"), new String[]{
                    rs.getString("nev") == null ? "" : rs.getString("nev").trim(),
                    rs.getString("kategoria") == null ? "" : rs.getString("kategoria").trim(),
                    ajanlat
                });
            }
        }
        boolean vanBeszallito = vanOszlop(conn, "eszkoz_termekek", "beszallito_id");
        Map<Integer, LinkedHashMap<Integer, EszkozAnyagSor>> menny = new HashMap<>();
        String anyagSql = vanBeszallito
                ? "SELECT t.eszkoz_id, t.termek_id, t.mennyiseg, t.egyseg, t.beszallito_id, p.nev AS termek_nev "
                    + "FROM eszkoz_termekek t "
                    + "INNER JOIN gipsz_norma n ON n.eszkoz_id=t.eszkoz_id "
                    + "LEFT JOIN termekek p ON p.id=t.termek_id"
                : "SELECT t.eszkoz_id, t.termek_id, t.mennyiseg, t.egyseg, p.nev AS termek_nev "
                    + "FROM eszkoz_termekek t "
                    + "INNER JOIN gipsz_norma n ON n.eszkoz_id=t.eszkoz_id "
                    + "LEFT JOIN termekek p ON p.id=t.termek_id";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(anyagSql)) {
            while (rs.next()) {
                int eszkozId = rs.getInt("eszkoz_id");
                int termekId = rs.getInt("termek_id");
                if (termekId <= 0) {
                    continue;
                }
                LinkedHashMap<Integer, EszkozAnyagSor> sorok = menny.computeIfAbsent(eszkozId, id -> new LinkedHashMap<>());
                if (sorok.containsKey(termekId)) {
                    continue;
                }
                Integer besz = null;
                if (vanBeszallito) {
                    int b = rs.getInt("beszallito_id");
                    if (!rs.wasNull() && b > 0) {
                        besz = b;
                    }
                }
                sorok.put(termekId, new EszkozAnyagSor(termekId, szam(rs.getString("mennyiseg")),
                        rs.getString("egyseg"), besz, rs.getString("termek_nev")));
            }
        }
        for (GipszNorma norma : normak) {
            if (norma == null) {
                continue;
            }
            if (norma.eszkozId == null || norma.eszkozId <= 0) {
                norma.anyagok = new ArrayList<>();
                continue;
            }
            String[] adat = eszkoz.get(norma.eszkozId);
            if (adat != null) {
                if (!adat[0].isEmpty()) {
                    norma.nev = adat[0];
                }
                norma.eszkozKategoria = adat[1];
                norma.ajanlatNev = adat.length > 2 ? adat[2] : "";
            }
            LinkedHashMap<Integer, EszkozAnyagSor> sorok = menny.getOrDefault(norma.eszkozId, new LinkedHashMap<>());
            List<GipszNormaAnyag> uj = new ArrayList<>();
            for (EszkozAnyagSor sor : sorok.values()) {
                GipszNormaAnyag ki = new GipszNormaAnyag();
                ki.normaId = norma.id;
                ki.termekId = sor.termekId;
                ki.mennyisegPerEgyseg = sor.mennyiseg;
                ki.egyseg = sor.egyseg == null || sor.egyseg.isBlank() ? "db" : sor.egyseg;
                if (sor.egyseg != null && !sor.egyseg.isBlank()) {
                    ki.arEgyseg = sor.egyseg;
                }
                ki.beszallitoId = sor.beszallitoId;
                ki.termekNev = sor.termekNev == null ? "" : sor.termekNev;
                ki.nev = ki.termekNev;
                ki.szerep = szerepTermekbol(ki.termekNev);
                uj.add(ki);
            }
            norma.anyagok = uj;
            norma.anyagFeloldva = false;
        }
    }

    /** A norma memóriabeli anyaglistáját az eszköz eszkoz_termekek soraira cseréli. */
    static void mentesAnyagok(Connection conn, GipszNorma norma) throws SQLException {
        if (norma == null || norma.eszkozId == null || norma.eszkozId <= 0) {
            return;
        }
        biztosEszkozTermekOszlopok(conn);
        boolean vanBeszallito = vanOszlop(conn, "eszkoz_termekek", "beszallito_id");
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkoz_termekek WHERE eszkoz_id=?")) {
            ps.setInt(1, norma.eszkozId);
            ps.executeUpdate();
        }
        String sql = vanBeszallito
                ? "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg, egyseg, beszallito_id) VALUES(?,?,?,?,?)"
                : "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg, egyseg) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            Set<Integer> mentett = new HashSet<>();
            if (norma.anyagok == null) {
                return;
            }
            for (GipszNormaAnyag anyag : norma.anyagok) {
                if (anyag == null || anyag.termekId == null || anyag.termekId <= 0
                        || mentett.contains(anyag.termekId)) {
                    continue;
                }
                mentett.add(anyag.termekId);
                ps.setInt(1, norma.eszkozId);
                ps.setInt(2, anyag.termekId);
                ps.setString(3, dupla(anyag.mennyisegPerEgyseg));
                String egyseg = anyag.arEgyseg != null && !anyag.arEgyseg.isBlank()
                        ? anyag.arEgyseg.trim()
                        : (anyag.egyseg == null ? "" : anyag.egyseg.trim());
                if (egyseg.isBlank()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, egyseg);
                }
                if (vanBeszallito) {
                    if (anyag.beszallitoId == null || anyag.beszallitoId <= 0) {
                        ps.setNull(5, Types.INTEGER);
                    } else {
                        ps.setInt(5, anyag.beszallitoId);
                    }
                }
                ps.executeUpdate();
            }
        }
    }

    /** Új norma mentése után visszatölti az eszkoz_id-t a gipsz_norma sorból. */
    static void frissitEszkozId(Connection conn, GipszNorma norma) throws SQLException {
        if (norma == null || norma.id <= 0) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT eszkoz_id FROM gipsz_norma WHERE id=?")) {
            ps.setInt(1, norma.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int eszkoz = rs.getInt("eszkoz_id");
                    norma.eszkozId = rs.wasNull() || eszkoz <= 0 ? null : eszkoz;
                }
            }
        }
    }

    /** A norma űrlapján szerkesztett ajánlati megnevezést az eszközre írja. */
    static void mentesAjanlatNev(Connection conn, GipszNorma norma) throws SQLException {
        if (norma == null || norma.eszkozId == null || norma.eszkozId <= 0) {
            return;
        }
        biztosAjanlatNevOszlop(conn);
        try (PreparedStatement ps = conn.prepareStatement("UPDATE eszkozok SET ajanlat_nev=? WHERE id=?")) {
            String szoveg = norma.ajanlatNev == null ? "" : norma.ajanlatNev.trim();
            if (szoveg.isEmpty()) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, szoveg);
            }
            ps.setInt(2, norma.eszkozId);
            ps.executeUpdate();
        }
    }

    private static void biztosAjanlatNevOszlop(Connection conn) {
        if (vanOszlop(conn, "eszkozok", "ajanlat_nev")) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE eszkozok ADD COLUMN ajanlat_nev TEXT NULL");
        } catch (SQLException ignore) {
        }
    }

    static String szerepTermekbol(String nev) {
        String kulcs = nev == null ? "" : nev.toLowerCase(Locale.ROOT);
        if (kulcs.contains("3,5 x 25") || kulcs.contains("3,5x25")) {
            return "CSAVAR25";
        }
        if (kulcs.contains("3,5 x 35") || kulcs.contains("3,5x35")) {
            return "CSAVAR35";
        }
        if (kulcs.contains("3,5 x 45") || kulcs.contains("3,5x45") || kulcs.contains("3,5 x 55")) {
            return "CSAVAR45";
        }
        if (kulcs.contains("4,2 x 13") || kulcs.contains("opel")) {
            return "LEMEZCSAVAR";
        }
        if (kulcs.contains("beüt") || kulcs.contains("beut") || kulcs.contains("tipli")) {
            return "TIPLI";
        }
        if (kulcs.contains("gyorsfüggeszt") || kulcs.contains("gyorsfuggesz")) {
            return "GYORSFUGGESZTO";
        }
        if (kulcs.contains("direktfüggeszt") || kulcs.contains("direktfuggesz")) {
            return "DIREKTFUGGESZTO";
        }
        if (kulcs.contains("pálca") || kulcs.contains("palca") || kulcs.contains("menetes szár")
                || kulcs.contains("menetes szar")) {
            return "PALCA";
        }
        if (kulcs.contains("facsavar") || kulcs.contains("fa csavar")) {
            return "FACSAVAR";
        }
        if (kulcs.contains("acélék") || kulcs.contains("acelek") || (kulcs.contains("acel") && kulcs.contains("beut"))) {
            return "ACELEK";
        }
        if (kulcs.contains("függeszt") || kulcs.contains("fuggesz")) {
            return "FUGESZTO";
        }
        if (kulcs.contains("rb ") || kulcs.contains("gipszkarton") || kulcs.contains("karton")
                || kulcs.contains("gkb") || kulcs.contains("gkf") || kulcs.contains("gkb-i")) {
            return "LAP";
        }
        if (kulcs.contains("cw ") || kulcs.startsWith("cw") || kulcs.contains("cd ") || kulcs.startsWith("cd ")
                || kulcs.contains("ua ") || kulcs.startsWith("ua ") || kulcs.contains("-ua ")
                || kulcs.contains(" knauf-fix-cw") || kulcs.contains(" knauf-fix-cd")
                || kulcs.contains(" knauf-fix-ua")) {
            return "OSZLOP";
        }
        if (kulcs.contains("uw ") || kulcs.startsWith("uw") || kulcs.contains("ud ") || kulcs.startsWith("ud ")
                || kulcs.contains(" knauf-fix-uw") || kulcs.contains(" knauf-fix-ud")) {
            return "VEZETO";
        }
        if (kulcs.contains("ursa") || kulcs.contains("rockwool") || kulcs.contains("gyapot")
                || kulcs.contains("ásvány") || kulcs.contains("asvany")) {
            return "GYAPOT";
        }
        if (kulcs.contains("glett") || kulcs.contains("hézag") || kulcs.contains("hezag")) {
            return "GLETT";
        }
        if (kulcs.contains("élvéd") || kulcs.contains("elved")) {
            return "ELVEDO";
        }
        if (kulcs.contains("kazetta")) {
            return "KAZETTA";
        }
        if (kulcs.contains("főtartó") || kulcs.contains("fotarto")) {
            return "FOTARTO";
        }
        if (kulcs.contains("kereszttartó") || kulcs.contains("kereszttarto") || kulcs.contains("keresztarto")) {
            return "KERESZTTARTO";
        }
        if (kulcs.contains("párazáró") || kulcs.contains("parazaro")) {
            return "PARAZARO";
        }
        if (kulcs.contains("akuszt") || kulcs.contains("perfor")) {
            return "AKUSZTIKUS";
        }
        return "";
    }

    private static void biztosEszkozTermekOszlopok(Connection conn) {
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE eszkoz_termekek ADD COLUMN egyseg VARCHAR(64) NULL");
        } catch (SQLException ignore) {
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE eszkoz_termekek ADD COLUMN beszallito_id INT NULL");
        } catch (SQLException ignore) {
        }
    }

    private static boolean vanOszlop(Connection conn, String tabla, String oszlop) {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tabla, oszlop)) {
            if (rs.next()) {
                return true;
            }
        } catch (SQLException ignore) {
        }
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tabla.toUpperCase(Locale.ROOT),
                oszlop.toUpperCase(Locale.ROOT))) {
            return rs.next();
        } catch (SQLException ignore) {
            return false;
        }
    }

    private static final class EszkozAnyagSor {
        final int termekId;
        final double mennyiseg;
        final String egyseg;
        final Integer beszallitoId;
        final String termekNev;

        EszkozAnyagSor(int termekId, double mennyiseg, String egyseg, Integer beszallitoId, String termekNev) {
            this.termekId = termekId;
            this.mennyiseg = mennyiseg;
            this.egyseg = egyseg == null || egyseg.isBlank() || "null".equalsIgnoreCase(egyseg) ? null : egyseg.trim();
            this.beszallitoId = beszallitoId;
            this.termekNev = termekNev == null ? "" : termekNev.trim();
        }
    }

    /** Null, ha az eszköz is törölhető volt. Különben a rajzos mondat. */
    static String torolEszkozt(Connection conn, int eszkozId) throws SQLException {
        if (eszkozId <= 0) {
            return null;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM gipsz_norma WHERE eszkoz_id=?")) {
            ps.setInt(1, eszkozId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return null;
                }
            }
        }
        String nev = "";
        try (PreparedStatement ps = conn.prepareStatement("SELECT nev FROM eszkozok WHERE id=?")) {
            ps.setInt(1, eszkozId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getString(1) != null) {
                    nev = rs.getString(1).trim();
                }
            }
        }
        if (!nev.isEmpty() && rajzonVan(conn, nev)) {
            return RAJZON_MARAD;
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkoz_termekek WHERE eszkoz_id=?")) {
            ps.setInt(1, eszkozId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkozok WHERE id=?")) {
            ps.setInt(1, eszkozId);
            ps.executeUpdate();
        }
        return null;
    }

    static String rajzTipus(GipszNorma norma) {
        String egyseg = norma.egyseg == null ? "" : norma.egyseg.trim().toLowerCase(Locale.ROOT);
        if ("db".equals(egyseg)) {
            return "Ikon";
        }
        if ("fm".equals(egyseg)) {
            return "Egyenes";
        }
        String kat = kulcs(norma.kategoria);
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String nev = kulcs(norma.nev);
        boolean fal = kat.contains("valaszfal") || kat.contains("elotet") || kod.startsWith("VF")
                || kod.startsWith("DV") || kod.startsWith("EF") || kod.startsWith("AK-")
                || "IV-FAL".equals(kod) || "IV-EF".equals(kod)
                || nev.contains("valaszfal") || nev.contains("elotet") || nev.contains("aknafal")
                || nev.contains("duplaszerkezet");
        if (fal) {
            return "Egyenes - Magassággal";
        }
        return "Téglalap";
    }

    static String kategoriaUtvonal(String kategoria) {
        String t = csupaszGyoker(kategoria);
        if (t.isEmpty()) {
            return GYOKER + " / Egyéb";
        }
        String belso = belsoUtvonal(t);
        belso = csupaszGyoker(belso);
        if (belso.isEmpty()) {
            return GYOKER + " / Egyéb";
        }
        return GYOKER + " / " + belso;
    }

    static String sorrendKulcs(String megjelenites) {
        if (megjelenites == null) {
            return "";
        }
        String t = csupaszGyoker(megjelenites);
        if (t.startsWith("Válaszfal / ")) {
            return t.substring("Válaszfal / ".length());
        }
        if (t.startsWith("Álmennyezet / ")) {
            return "Álmennyezet, " + t.substring("Álmennyezet / ".length());
        }
        return t;
    }

    /** A norma-átmásolás előtti, gipsz_norma-hoz nem kötött Gipszkartonszerelés tételek. */
    private static void regiGipszTorles(Connection conn) throws SQLException {
        String sql = "SELECT e.id, e.nev, e.kategoria FROM eszkozok e "
                + "WHERE NOT EXISTS (SELECT 1 FROM gipsz_norma n WHERE n.eszkoz_id=e.id)";
        List<int[]> azon = new ArrayList<>();
        List<String> nevek = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String kat = rs.getString("kategoria") == null ? "" : rs.getString("kategoria").trim();
                if (!regiGipszMappa(kat)) {
                    continue;
                }
                azon.add(new int[]{rs.getInt("id")});
                nevek.add(rs.getString("nev") == null ? "" : rs.getString("nev").trim());
            }
        }
        for (int i = 0; i < azon.size(); i++) {
            String nev = nevek.get(i);
            if (!nev.isEmpty() && rajzonVan(conn, nev)) {
                continue;
            }
            int id = azon.get(i)[0];
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkoz_termekek WHERE eszkoz_id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkozok WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
    }

    private static boolean regiGipszMappa(String kategoria) {
        return GYOKER.equalsIgnoreCase(kategoria == null ? "" : kategoria.trim());
    }

    private static void kategoriaFrissit(Connection conn, int eszkozId, String ut) throws SQLException {
        String sql = "UPDATE eszkozok SET kategoria=? WHERE id=? AND (kategoria IS NULL OR kategoria<>?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ut);
            ps.setInt(2, eszkozId);
            ps.setString(3, ut);
            ps.executeUpdate();
        }
    }

    private static void uresGipszKategoria(Connection conn, List<GipszNorma> normak) throws SQLException {
        Set<String> regi = new HashSet<>();
        regi.add(GYOKER);
        for (GipszNorma norma : normak) {
            String belso = belsoUtvonal(csupaszGyoker(norma.kategoria));
            if (!belso.isEmpty()) {
                regi.add(belso);
            }
        }
        for (String nev : regi) {
            if (nev.startsWith(GYOKER + " / ")) {
                continue;
            }
            if (darab(conn, "SELECT COUNT(*) FROM eszkozok WHERE kategoria='" + nev.replace("'", "''") + "'") > 0) {
                continue;
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkozkategoriak WHERE nev=?")) {
                ps.setString(1, nev);
                ps.executeUpdate();
            }
        }
    }

    private static String csupaszGyoker(String kategoria) {
        String t = kategoria == null ? "" : kategoria.trim();
        String prefix = GYOKER + " / ";
        while (t.startsWith(prefix)) {
            t = t.substring(prefix.length()).trim();
        }
        if (GYOKER.equalsIgnoreCase(t)) {
            return "";
        }
        return t;
    }

    private static String belsoUtvonal(String kategoria) {
        String t = kategoria == null ? "" : kategoria.trim();
        if (t.isEmpty()) {
            return "Egyéb";
        }
        String kulcs = kulcs(t);
        if (kulcs.startsWith("duplaszerkezet")) {
            return "Válaszfal / " + t;
        }
        if (kulcs.startsWith("valaszfal / ") || kulcs.startsWith("almennyezet / ")
                || kulcs.startsWith("elotetfal / ") || kulcs.startsWith("rendszerminositett")) {
            return t;
        }
        if (kulcs.endsWith("valaszfal") && !kulcs.contains("duplaszerkezet")) {
            return "Válaszfal / " + t;
        }
        int vesszo = t.indexOf(',');
        if (vesszo > 0 && kulcs.startsWith("almennyezet")) {
            return "Álmennyezet / " + t.substring(vesszo + 1).trim();
        }
        return t;
    }

    /**
     * Egyszeri átállás: ha az eszköz anyaglistája üres, a régi gipsz_norma_anyag
     * termék-sorait bemásolja. Utána a futó kód csak az eszkoz_termekeket használja.
     */
    private static void anyagotMasol(Connection conn, int eszkozId, List<GipszNormaAnyag> anyagok) throws SQLException {
        if (darab(conn, "SELECT COUNT(*) FROM eszkoz_termekek WHERE eszkoz_id=" + eszkozId) > 0) {
            return;
        }
        biztosEszkozTermekOszlopok(conn);
        String sql = "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg, egyseg) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            Set<Integer> mentett = new HashSet<>();
            for (GipszNormaAnyag anyag : anyagok) {
                if (anyag == null || anyag.termekId == null || anyag.termekId <= 0 || mentett.contains(anyag.termekId)) {
                    continue;
                }
                mentett.add(anyag.termekId);
                ps.setInt(1, eszkozId);
                ps.setInt(2, anyag.termekId);
                ps.setString(3, dupla(anyag.mennyisegPerEgyseg));
                String egyseg = anyag.arEgyseg != null && !anyag.arEgyseg.isBlank()
                        ? anyag.arEgyseg.trim()
                        : (anyag.egyseg == null ? "" : anyag.egyseg.trim());
                if (egyseg.isBlank()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, egyseg);
                }
                ps.executeUpdate();
            }
        }
    }

    private static int beszurEszkoz(Connection conn, String nev, String kategoria, String tipus) throws SQLException {
        String sql = "INSERT INTO eszkozok(nev, kategoria, tipus, ikon) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nev);
            ps.setString(2, kategoria);
            ps.setString(3, tipus);
            ps.setString(4, "");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Az eszköz azonosítója nem jött létre.");
    }

    private static String szabadNev(String nev, String kod, Map<String, Integer> nevSzerint) {
        String toldalek = kod == null || kod.isBlank() ? "gipsz" : kod.trim();
        String jelolt = nev + " (" + toldalek + ")";
        int i = 2;
        while (nevSzerint.containsKey(kulcs(jelolt))) {
            jelolt = nev + " (" + toldalek + " " + i + ")";
            i++;
        }
        return jelolt;
    }

    private static void kategoriaBiztos(Connection conn, String nev) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM eszkozkategoriak WHERE nev=?")) {
            ps.setString(1, nev);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        int pozicio = 1000;
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(pozicio), 0) FROM eszkozkategoriak")) {
            if (rs.next()) {
                pozicio = rs.getInt(1) + 1000;
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO eszkozkategoriak(nev, pozicio) VALUES(?, ?)")) {
            ps.setString(1, nev);
            ps.setInt(2, pozicio);
            ps.executeUpdate();
        }
    }

    private static boolean rajzonVan(Connection conn, String nev) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rajzelem WHERE nev=? OR ertek=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nev);
            ps.setString(2, nev);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static List<GipszNorma> olvasNormak(Connection conn) throws SQLException {
        List<GipszNorma> lista = new ArrayList<>();
        String sql = "SELECT id, kategoria, kod, nev, egyseg, eszkoz_id FROM gipsz_norma";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                GipszNorma norma = new GipszNorma();
                norma.id = rs.getInt("id");
                norma.kategoria = rs.getString("kategoria") == null ? "" : rs.getString("kategoria");
                norma.kod = rs.getString("kod") == null ? "" : rs.getString("kod");
                norma.nev = rs.getString("nev") == null ? "" : rs.getString("nev");
                norma.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg");
                int eszkoz = rs.getInt("eszkoz_id");
                norma.eszkozId = rs.wasNull() || eszkoz <= 0 ? null : eszkoz;
                lista.add(norma);
            }
        }
        return lista;
    }

    /** Csak az egyszeri eszköz-feltöltéshez (szinkron → anyagotMasol); a futó forrás az eszkoz_termekek. */
    private static Map<Integer, List<GipszNormaAnyag>> olvasAnyagok(Connection conn) throws SQLException {
        Map<Integer, List<GipszNormaAnyag>> mapa = new HashMap<>();
        String sql = "SELECT norma_id, termek_id, mennyiseg_per_egyseg, egyseg, ar_egyseg "
                + "FROM gipsz_norma_anyag";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int termek = rs.getInt("termek_id");
                if (rs.wasNull() || termek <= 0) {
                    continue;
                }
                GipszNormaAnyag anyag = new GipszNormaAnyag();
                anyag.normaId = rs.getInt("norma_id");
                anyag.termekId = termek;
                anyag.mennyisegPerEgyseg = rs.getDouble("mennyiseg_per_egyseg");
                anyag.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg");
                String arEgyseg = rs.getString("ar_egyseg");
                anyag.arEgyseg = arEgyseg == null ? "" : arEgyseg.trim();
                mapa.computeIfAbsent(anyag.normaId, id -> new ArrayList<>()).add(anyag);
            }
        }
        return mapa;
    }

    private static String eszkozNev(GipszNorma norma) {
        String nev = norma.nev == null ? "" : norma.nev.trim();
        if (!nev.isEmpty()) {
            return nev;
        }
        String kod = norma.kod == null ? "" : norma.kod.trim();
        return kod.isEmpty() ? "Gipsz tétel" : kod;
    }

    private static String kulcs(String szoveg) {
        if (szoveg == null) {
            return "";
        }
        String eredeti = szoveg.trim().toLowerCase(Locale.ROOT);
        StringBuilder ki = new StringBuilder();
        for (int i = 0; i < eredeti.length(); i++) {
            char c = eredeti.charAt(i);
            switch (c) {
                case 'á':
                case 'à':
                    ki.append('a');
                    break;
                case 'é':
                    ki.append('e');
                    break;
                case 'í':
                    ki.append('i');
                    break;
                case 'ó':
                case 'ö':
                case 'ő':
                    ki.append('o');
                    break;
                case 'ú':
                case 'ü':
                case 'ű':
                    ki.append('u');
                    break;
                default:
                    ki.append(c);
                    break;
            }
        }
        return ki.toString();
    }

    private static int darab(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static double szam(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return 0;
        }
        try {
            return Double.parseDouble(szoveg.trim().replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String dupla(double ertek) {
        if (Math.rint(ertek) == ertek) {
            return Long.toString((long) ertek);
        }
        return Double.toString(ertek);
    }
}
