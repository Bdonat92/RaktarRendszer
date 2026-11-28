package MunkaKezeles.gipszarajanlat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A gipsz normát a meglévő eszkozok / eszkoz_termekek / eszkozkategoriak táblákhoz köti.
 * Az eszkozok oszlopai: nev, kategoria, tipus, ikon. Az anyag sor: eszkoz_id, termek_id, mennyiseg.
 * Az óra, a hulladék és a kiosztás a gipsz_norma soron marad.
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

    static void szinkron(Connection conn) throws SQLException {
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
        Map<Integer, List<GipszNormaAnyag>> anyagok = olvasAnyagok(conn);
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
            anyagotMasol(conn, eszkozId, lista);
        }
        uresGipszKategoria(conn, normak);
    }

    static void alkalmaz(Connection conn, List<GipszNorma> normak) throws SQLException {
        if (normak == null || normak.isEmpty()) {
            return;
        }
        Map<Integer, String[]> eszkoz = new HashMap<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(
                        "SELECT e.id, e.nev, e.kategoria FROM eszkozok e "
                                + "INNER JOIN gipsz_norma n ON n.eszkoz_id=e.id")) {
            while (rs.next()) {
                eszkoz.put(rs.getInt("id"), new String[]{
                    rs.getString("nev") == null ? "" : rs.getString("nev").trim(),
                    rs.getString("kategoria") == null ? "" : rs.getString("kategoria").trim()
                });
            }
        }
        Map<Integer, List<double[]>> menny = new HashMap<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(
                        "SELECT t.eszkoz_id, t.termek_id, t.mennyiseg FROM eszkoz_termekek t "
                                + "INNER JOIN gipsz_norma n ON n.eszkoz_id=t.eszkoz_id")) {
            while (rs.next()) {
                int eszkozId = rs.getInt("eszkoz_id");
                int termekId = rs.getInt("termek_id");
                if (termekId <= 0) {
                    continue;
                }
                double db = szam(rs.getString("mennyiseg"));
                menny.computeIfAbsent(eszkozId, id -> new ArrayList<>()).add(new double[]{termekId, db});
            }
        }
        for (GipszNorma norma : normak) {
            if (norma == null || norma.eszkozId == null || norma.eszkozId <= 0) {
                continue;
            }
            String[] adat = eszkoz.get(norma.eszkozId);
            if (adat == null) {
                continue;
            }
            if (!adat[0].isEmpty()) {
                norma.nev = adat[0];
            }
            norma.eszkozKategoria = adat[1];
            List<double[]> sorok = menny.get(norma.eszkozId);
            if (sorok == null) {
                continue;
            }
            if (norma.anyagok == null) {
                norma.anyagok = new ArrayList<>();
            }
            Set<Integer> megvan = new HashSet<>();
            for (GipszNormaAnyag anyag : norma.anyagok) {
                if (anyag == null || anyag.termekId == null || anyag.termekId <= 0) {
                    continue;
                }
                for (double[] sor : sorok) {
                    if ((int) sor[0] == anyag.termekId) {
                        anyag.mennyisegPerEgyseg = sor[1];
                        megvan.add(anyag.termekId);
                        break;
                    }
                }
            }
            for (double[] sor : sorok) {
                int termekId = (int) sor[0];
                if (megvan.contains(termekId)) {
                    continue;
                }
                GipszNormaAnyag anyag = new GipszNormaAnyag();
                anyag.normaId = norma.id;
                anyag.termekId = termekId;
                anyag.egyseg = "db";
                anyag.mennyisegPerEgyseg = sor[1];
                norma.anyagok.add(anyag);
                megvan.add(termekId);
            }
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
                || kod.startsWith("EF") || kod.startsWith("AK-") || "IV-FAL".equals(kod) || "IV-EF".equals(kod)
                || nev.contains("valaszfal") || nev.contains("elotet") || nev.contains("aknafal");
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
        if (kulcs.startsWith("valaszfal / ") || kulcs.startsWith("almennyezet / ")) {
            return t;
        }
        if (kulcs.endsWith("valaszfal")) {
            return "Válaszfal / " + t;
        }
        int vesszo = t.indexOf(',');
        if (vesszo > 0 && kulcs.startsWith("almennyezet")) {
            return "Álmennyezet / " + t.substring(vesszo + 1).trim();
        }
        return t;
    }

    private static void anyagotMasol(Connection conn, int eszkozId, List<GipszNormaAnyag> anyagok) throws SQLException {
        if (darab(conn, "SELECT COUNT(*) FROM eszkoz_termekek WHERE eszkoz_id=" + eszkozId) > 0) {
            return;
        }
        String sql = "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg) VALUES(?,?,?)";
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

    private static Map<Integer, List<GipszNormaAnyag>> olvasAnyagok(Connection conn) throws SQLException {
        Map<Integer, List<GipszNormaAnyag>> mapa = new HashMap<>();
        String sql = "SELECT norma_id, termek_id, mennyiseg_per_egyseg FROM gipsz_norma_anyag";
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
