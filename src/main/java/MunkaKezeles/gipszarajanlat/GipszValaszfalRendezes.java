package MunkaKezeles.gipszarajanlat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * A szimpla válaszfal 50/75/100 nyolc változata, és a külön duplaszerkezet 2+2 / 2+1+2.
 * A 125-ös, a 150-es és a többi válaszfaltétel kikerül a választóból.
 */
final class GipszValaszfalRendezes {

    private static final Logger NAPLO = Logger.getLogger("GipszValaszfalRendezes");
    private static final int[] VASTAGSAG = {50, 75, 100};

    private GipszValaszfalRendezes() {
    }

    static void rendez(Connection conn) throws SQLException {
        List<Termek> termekek = termekek(conn);
        double csavar25 = csavar(conn, "CSAVAR25", 28d);
        double csavar35 = csavar(conn, "CSAVAR35", csavar25);
        Set<String> megmarad = new HashSet<>();
        int sorrend = 1;
        for (int vastag : VASTAGSAG) {
            String szam = Integer.toString(vastag);
            String kat = szam + (vastag == 50 ? "-es" : vastag == 75 ? "-ös" : "-as") + " válaszfal";
            double ora1 = ora(conn, "VF" + szam + "-N1", "VF" + szam + "-11", 0.8d);
            double ora2 = ora(conn, "VF" + szam + "-N2", "VF" + szam + "-22", 1.1d);
            String[] kod = {
                "VF" + szam + "-N1", "VF" + szam + "-N2",
                "VF" + szam + "-NI1", "VF" + szam + "-NI2",
                "VF" + szam + "-I1", "VF" + szam + "-I2",
                "VF" + szam + "-T1", "VF" + szam + "-T2"
            };
            String[] nev = nevek(szam);
            String[] lap = {"N", "N", "NI", "NI", "I", "I", "T", "T"};
            int[] reteg = {1, 2, 1, 2, 1, 2, 1, 2};
            for (int i = 0; i < kod.length; i++) {
                megmarad.add(kod[i]);
                int id = upsert(conn, kod[i], kat, nev[i], reteg[i] == 1 ? ora1 : ora2,
                        lapOldal(lap[i]), reteg[i], 0.625d, sorrend++);
                List<Sor> anyag = szimplaAnyag(lap[i], reteg[i], csavar25, csavar35);
                anyagCsere(conn, id, anyag, termekek, szam);
                eszkoz(conn, id, nev[i], kat);
            }
            String dkat = "Duplaszerkezetű válaszfal / " + szam + (vastag == 50 ? "-es" : vastag == 75 ? "-ös" : "-as")
                    + " duplaszerkezet";
            String elotag = szam + (vastag == 50 ? "-es" : vastag == 75 ? "-ös" : "-as") + " duplaszerkezet";
            String d1 = "DV" + szam + "-22";
            String d2 = "DV" + szam + "-212";
            megmarad.add(d1);
            megmarad.add(d2);
            int id22 = upsert(conn, d1, dkat, elotag + ", 2+2 réteg, normál, szigetelt", 1.4d, 2, 2, 0.625d, 1);
            anyagCsere(conn, id22, duplaAnyag(false, csavar25, csavar35), termekek, szam);
            eszkoz(conn, id22, elotag + ", 2+2 réteg, normál, szigetelt", dkat);
            int id212 = upsert(conn, d2, dkat, elotag + ", 2+1+2 réteg, normál, szigetelt", 1.6d, 2, 2, 0.625d, 2);
            anyagCsere(conn, id212, duplaAnyag(true, csavar25, csavar35), termekek, szam);
            eszkoz(conn, id212, elotag + ", 2+1+2 réteg, normál, szigetelt", dkat);
            sorrend = 1;
        }
        kivezet(conn, megmarad);
    }

    private static String[] nevek(String szam) {
        String p = szam + ( "50".equals(szam) ? "-es" : "75".equals(szam) ? "-ös" : "-as");
        return new String[] {
            p + " váz, 1 réteg/oldal, normál, szigetelt",
            p + " váz, 2 réteg/oldal, normál, szigetelt",
            p + " váz, 1 réteg/oldal, normál+impr., szigetelt",
            p + " váz, 2 réteg/oldal, normál+impr., szigetelt",
            p + " váz, 1 réteg/oldal, impregnált, szigetelt",
            p + " váz, 2 réteg/oldal, impregnált, szigetelt",
            p + " váz, 1 réteg/oldal, tűzgátló, szigetelt",
            p + " váz, 2 réteg/oldal, tűzgátló, szigetelt"
        };
    }

    private static int lapOldal(String lap) {
        return "N".equals(lap) ? 2 : 0;
    }

    private static List<Sor> szimplaAnyag(String lap, int reteg, double cs25, double cs35) {
        List<Sor> lista = new ArrayList<>();
        lista.add(new Sor("OSZLOP", "fm", 0));
        lista.add(new Sor("VEZETO", "fm", 0));
        lista.add(new Sor("GYAPOT", "m2", 1));
        double lap1 = reteg == 1 ? 1d : 2d;
        double lap2 = reteg == 1 ? 2d : 4d;
        if ("N".equals(lap)) {
            lista.add(new Sor("LAP", "m2", lap2));
        } else if ("I".equals(lap)) {
            lista.add(new Sor("LAPI", "m2", lap2));
        } else if ("T".equals(lap)) {
            lista.add(new Sor("LAPT", "m2", lap2));
        } else {
            lista.add(new Sor("LAPN", "m2", lap1));
            lista.add(new Sor("LAPI", "m2", lap1));
        }
        lista.add(new Sor("CSAVAR25", "db", cs25));
        if (reteg >= 2) {
            lista.add(new Sor("CSAVAR35", "db", cs35));
        }
        return lista;
    }

    private static List<Sor> duplaAnyag(boolean kozep, double cs25, double cs35) {
        List<Sor> lista = new ArrayList<>();
        lista.add(new Sor("OSZLOP", "fm", 0));
        lista.add(new Sor("VEZETO", "fm", 0));
        lista.add(new Sor("GYAPOT", "m2", 2));
        lista.add(new Sor("LAP", "m2", 4));
        if (kozep) {
            lista.add(new Sor("LAPKOZ", "m2", 1));
        }
        lista.add(new Sor("CSAVAR25", "db", cs25 * 2d + (kozep ? cs25 / 2d : 0d)));
        lista.add(new Sor("CSAVAR35", "db", cs35 * 2d));
        return lista;
    }

    private static double ora(Connection conn, String ujKod, String regiKod, double hiany) throws SQLException {
        double meglevo = egyOra(conn, ujKod);
        if (meglevo > 0) {
            return meglevo;
        }
        double regi = egyOra(conn, regiKod);
        return regi > 0 ? regi : hiany;
    }

    private static double egyOra(Connection conn, String kod) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT ora_per_egyseg FROM gipsz_norma WHERE kod=? AND ora_per_egyseg>0")) {
            ps.setString(1, kod);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }
        return 0;
    }

    private static double csavar(Connection conn, String szerep, double hiany) throws SQLException {
        double uj = csavarMint(conn, szerep, "VF%-N1");
        if (uj > 0) {
            return uj;
        }
        double regi = csavarMint(conn, szerep, "VF%-11");
        return regi > 0 ? regi : hiany;
    }

    private static double csavarMint(Connection conn, String szerep, String kodMinta) throws SQLException {
        String sql = "SELECT a.mennyiseg_per_egyseg FROM gipsz_norma_anyag a "
                + "JOIN gipsz_norma n ON n.id=a.norma_id WHERE a.szerep=? AND n.kod LIKE ? "
                + "AND a.mennyiseg_per_egyseg>0 ORDER BY n.kod LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, szerep);
            ps.setString(2, kodMinta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }
        return 0;
    }

    private static int upsert(Connection conn, String kod, String kategoria, String nev, double ora,
            int lapOldal, int lapReteg, double kiosztas, int sorrend) throws SQLException {
        Integer id = null;
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM gipsz_norma WHERE kod=?")) {
            ps.setString(1, kod);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    id = rs.getInt(1);
                }
            }
        }
        if (id == null) {
            String sql = "INSERT INTO gipsz_norma (kategoria, kod, nev, egyseg, ora_per_egyseg, hulladek, "
                    + "alak_szorzo, q2_benne, sorrend, aktiv, oszlop_kiosztas_m, lap_oldal, lap_reteg, hulladek_sajat) "
                    + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, kategoria);
                ps.setString(2, kod);
                ps.setString(3, nev);
                ps.setString(4, "m2");
                ps.setDouble(5, ora);
                ps.setDouble(6, 0.05d);
                ps.setDouble(7, 1d);
                ps.setBoolean(8, true);
                ps.setInt(9, sorrend);
                ps.setBoolean(10, true);
                ps.setDouble(11, kiosztas);
                ps.setInt(12, lapOldal);
                ps.setInt(13, lapReteg);
                ps.setBoolean(14, true);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            throw new SQLException("A válaszfal nem jött létre: " + kod);
        }
        String sql = "UPDATE gipsz_norma SET kategoria=?, nev=?, egyseg='m2', ora_per_egyseg=?, hulladek=0.05, "
                + "alak_szorzo=1, q2_benne=1, sorrend=?, aktiv=1, oszlop_kiosztas_m=?, lap_oldal=?, lap_reteg=?, "
                + "hulladek_sajat=1 WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kategoria);
            ps.setString(2, nev);
            ps.setDouble(3, ora);
            ps.setInt(4, sorrend);
            ps.setDouble(5, kiosztas);
            ps.setInt(6, lapOldal);
            ps.setInt(7, lapReteg);
            ps.setInt(8, id);
            ps.executeUpdate();
        }
        return id;
    }

    private static void anyagCsere(Connection conn, int normaId, List<Sor> anyag, List<Termek> termekek, String vastag)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_norma_anyag WHERE norma_id=?")) {
            ps.setInt(1, normaId);
            ps.executeUpdate();
        }
        String sql = "INSERT INTO gipsz_norma_anyag (norma_id, nev, egyseg, mennyiseg_per_egyseg, egysegar, "
                + "hulladek, sorrend, szerep, termek_id, beszallito_id, ar_egyseg) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int sorrend = 0;
            for (Sor sor : anyag) {
                Termek termek = termek(termekek, sor.szerep, vastag);
                ps.setInt(1, normaId);
                ps.setString(2, termek == null ? "" : termek.nev);
                ps.setString(3, sor.egyseg);
                ps.setDouble(4, sor.menny);
                ps.setDouble(5, 0);
                ps.setDouble(6, 0);
                ps.setInt(7, sorrend++);
                ps.setString(8, sor.szerep);
                if (termek == null) {
                    ps.setNull(9, Types.INTEGER);
                    ps.setNull(11, Types.VARCHAR);
                } else {
                    ps.setInt(9, termek.id);
                    if (termek.arEgyseg == null || termek.arEgyseg.isBlank()) {
                        ps.setNull(11, Types.VARCHAR);
                    } else {
                        ps.setString(11, termek.arEgyseg);
                    }
                }
                ps.setNull(10, Types.INTEGER);
                ps.executeUpdate();
            }
        }
    }

    private static void eszkoz(Connection conn, int normaId, String nev, String kategoria) throws SQLException {
        String ut = GipszEszkozKapocs.kategoriaUtvonal(kategoria);
        GipszNorma minta = new GipszNorma();
        minta.kategoria = kategoria;
        minta.kod = "";
        minta.nev = nev;
        minta.egyseg = "m2";
        String tipus = GipszEszkozKapocs.rajzTipus(minta);
        int eszkozId = 0;
        try (PreparedStatement ps = conn.prepareStatement("SELECT eszkoz_id FROM gipsz_norma WHERE id=?")) {
            ps.setInt(1, normaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    eszkozId = rs.getInt(1);
                    if (rs.wasNull()) {
                        eszkozId = 0;
                    }
                }
            }
        }
        if (eszkozId <= 0 || !letezik(conn, "eszkozok", eszkozId)) {
            eszkozId = eszkozNev(conn, nev);
        }
        if (eszkozId <= 0) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO eszkozok(nev, kategoria, tipus, ikon) VALUES (?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, nev);
                ps.setString(2, ut);
                ps.setString(3, tipus);
                ps.setString(4, "");
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        eszkozId = rs.getInt(1);
                    }
                }
            }
        } else {
            String regi = "";
            try (PreparedStatement ps = conn.prepareStatement("SELECT nev FROM eszkozok WHERE id=?")) {
                ps.setInt(1, eszkozId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getString(1) != null) {
                        regi = rs.getString(1).trim();
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE eszkozok SET nev=?, kategoria=?, tipus=? WHERE id=?")) {
                ps.setString(1, nev);
                ps.setString(2, ut);
                ps.setString(3, tipus);
                ps.setInt(4, eszkozId);
                ps.executeUpdate();
            }
            if (!regi.isEmpty() && !regi.equals(nev)) {
                atnevezRajz(conn, regi, nev);
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE gipsz_norma SET eszkoz_id=? WHERE id=?")) {
            ps.setInt(1, eszkozId);
            ps.setInt(2, normaId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkoz_termekek WHERE eszkoz_id=?")) {
            ps.setInt(1, eszkozId);
            ps.executeUpdate();
        }
        String sql = "INSERT INTO eszkoz_termekek(eszkoz_id, termek_id, mennyiseg, egyseg) "
                + "SELECT ?, termek_id, mennyiseg_per_egyseg, ar_egyseg FROM gipsz_norma_anyag "
                + "WHERE norma_id=? AND termek_id IS NOT NULL AND termek_id>0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eszkozId);
            ps.setInt(2, normaId);
            ps.executeUpdate();
        }
    }

    private static void kivezet(Connection conn, Set<String> megmarad) throws SQLException {
        String sql = "SELECT id, kod, nev, kategoria, eszkoz_id FROM gipsz_norma";
        List<int[]> torlendo = new ArrayList<>();
        List<String> nevek = new ArrayList<>();
        List<Integer> eszkozok = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String kod = rs.getString("kod") == null ? "" : rs.getString("kod").trim();
                if (megmarad.contains(kod)) {
                    continue;
                }
                if (!GipszTermekParosito.valaszfal(rs.getString("kategoria"), kod, rs.getString("nev"))) {
                    continue;
                }
                if (kod.toUpperCase(Locale.ROOT).startsWith("DV")) {
                    continue;
                }
                String kat = rs.getString("kategoria") == null ? "" : rs.getString("kategoria").toLowerCase(Locale.ROOT);
                if (kat.contains("duplaszerkezet")) {
                    continue;
                }
                torlendo.add(new int[]{rs.getInt("id")});
                nevek.add(rs.getString("nev") == null ? kod : rs.getString("nev"));
                int eszkoz = rs.getInt("eszkoz_id");
                eszkozok.add(rs.wasNull() ? 0 : eszkoz);
            }
        }
        for (int i = 0; i < torlendo.size(); i++) {
            int id = torlendo.get(i)[0];
            int eszkozId = eszkozok.get(i);
            boolean hivatkozas = darab(conn, "SELECT COUNT(*) FROM gipsz_felulet WHERE norma_id=" + id) > 0;
            if (hivatkozas) {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE gipsz_norma SET aktiv=0 WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_norma_anyag WHERE norma_id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("UPDATE gipsz_norma SET eszkoz_id=NULL WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_norma WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            }
            if (eszkozId <= 0) {
                continue;
            }
            String nev = eszkozNevSzoveg(conn, eszkozId);
            if (!nev.isEmpty() && rajzon(conn, nev)) {
                NAPLO.info("A válaszfal eszköze a rajz miatt megmarad: " + nev);
                continue;
            }
            if (darab(conn, "SELECT COUNT(*) FROM gipsz_norma WHERE eszkoz_id=" + eszkozId) > 0) {
                continue;
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkoz_termekek WHERE eszkoz_id=?")) {
                ps.setInt(1, eszkozId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM eszkozok WHERE id=?")) {
                ps.setInt(1, eszkozId);
                ps.executeUpdate();
            }
        }
    }

    private static Termek termek(List<Termek> lista, String szerep, String vastag) {
        Termek talalat = null;
        for (Termek termek : lista) {
            if (!illik(termek.kulcs, szerep, vastag)) {
                continue;
            }
            if (talalat == null || termek.nev.length() < talalat.nev.length()) {
                talalat = termek;
            }
        }
        return talalat;
    }

    private static boolean illik(String nev, String szerep, String vastag) {
        switch (szerep) {
            case "LAP":
            case "LAPN":
            case "LAPKOZ":
                return nev.contains("rb") && (nev.contains("12,5") || nev.contains("12.5"))
                        && !nev.contains("impregn") && !nev.contains("tuz") && !nev.contains("a10");
            case "LAPI":
                return nev.contains("impregn") && (nev.contains("12,5") || nev.contains("12.5")) && !nev.contains("tuz");
            case "LAPT":
                return (nev.contains("tuzgat") || nev.startsWith("rf ")) && !nev.contains("imp");
            case "OSZLOP":
                return nev.startsWith("cw " + vastag + " ");
            case "VEZETO":
                return nev.startsWith("uw " + vastag + " ");
            case "GYAPOT":
                return nev.contains("ursa") && nev.contains("df39") && nev.contains(vastag);
            case "CSAVAR25":
                return nev.contains("csavar") && (nev.contains("3,5 x 25") || nev.contains("3,5x25"))
                        && !nev.contains("3,5 x 250") && !nev.contains("3,5x250");
            case "CSAVAR35":
                return nev.contains("csavar") && (nev.contains("3,5 x 35") || nev.contains("3,5x35"));
            default:
                return false;
        }
    }

    private static List<Termek> termekek(Connection conn) throws SQLException {
        List<Termek> lista = new ArrayList<>();
        String sql = "SELECT id, nev, egyseg, egyseg2 FROM termekek WHERE nev IS NOT NULL AND nev<>''";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String nev = rs.getString("nev");
                if (nev == null || nev.isBlank()) {
                    continue;
                }
                Termek termek = new Termek();
                termek.id = rs.getInt("id");
                termek.nev = nev.trim();
                termek.kulcs = kulcs(nev);
                termek.arEgyseg = kisEgyseg(rs.getString("egyseg"), rs.getString("egyseg2"));
                lista.add(termek);
            }
        }
        return lista;
    }

    private static String kisEgyseg(String egyseg, String egyseg2) {
        String masodik = tiszt(egyseg2);
        String elso = tiszt(egyseg);
        if (mertek(masodik)) {
            return masodik;
        }
        if (mertek(elso)) {
            return elso;
        }
        return masodik.isEmpty() ? elso : masodik;
    }

    private static boolean mertek(String egyseg) {
        String t = egyseg.toLowerCase(Locale.ROOT);
        return t.equals("m2") || t.equals("m²") || t.equals("nm") || t.equals("db") || t.equals("darab");
    }

    private static String tiszt(String szoveg) {
        if (szoveg == null) {
            return "";
        }
        return szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
    }

    private static String kulcs(String szoveg) {
        String t = szoveg == null ? "" : szoveg.toLowerCase(Locale.ROOT);
        return t.replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ö", "o")
                .replace("ő", "o").replace("ú", "u").replace("ü", "u").replace("ű", "u");
    }

    private static boolean letezik(Connection conn, String tabla, int id) throws SQLException {
        return darab(conn, "SELECT COUNT(*) FROM " + tabla + " WHERE id=" + id) > 0;
    }

    private static int eszkozNev(Connection conn, String nev) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM eszkozok WHERE nev=?")) {
            ps.setString(1, nev);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    private static String eszkozNevSzoveg(Connection conn, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT nev FROM eszkozok WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getString(1) != null) {
                    return rs.getString(1).trim();
                }
            }
        }
        return "";
    }

    private static boolean rajzon(Connection conn, String nev) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM rajzelem WHERE nev=? OR ertek=?")) {
            ps.setString(1, nev);
            ps.setString(2, nev);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static void atnevezRajz(Connection conn, String regi, String uj) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE rajzelem SET nev=? WHERE nev=?")) {
            ps.setString(1, uj);
            ps.setString(2, regi);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE rajzelem SET ertek=? WHERE ertek=?")) {
            ps.setString(1, uj);
            ps.setString(2, regi);
            ps.executeUpdate();
        }
    }

    private static int darab(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static final class Sor {
        final String szerep;
        final String egyseg;
        final double menny;

        Sor(String szerep, String egyseg, double menny) {
            this.szerep = szerep;
            this.egyseg = egyseg;
            this.menny = menny;
        }
    }

    private static final class Termek {
        int id;
        String nev = "";
        String kulcs = "";
        String arEgyseg = "";
    }
}
