package MunkaKezeles.gipszarajanlat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A gipsz norma anyagait a meglévő termekek és termek_arak táblához köti.
 * Termékazonosítót nem talál ki: ha a névminta nem illik, a kapcsolat üres marad.
 */
final class GipszTermekParosito {

    static final class Beszallito {
        final int id;
        final String nev;

        Beszallito(int id, String nev) {
            this.id = id;
            this.nev = nev == null ? "" : nev;
        }
    }

    private static final class Termek {
        int id;
        String nev = "";
        String egyseg = "";
        String alapBesz = "";
        String kulcs = "";
    }

    private GipszTermekParosito() {
    }

    static void parosit(Connection conn) {
        try {
            oszlop(conn, "szerep", "VARCHAR(32) NOT NULL DEFAULT ''");
            oszlop(conn, "termek_id", "INT NULL");
            oszlop(conn, "beszallito_id", "INT NULL");
            List<Termek> termekek = termekek(conn);
            List<Norma> normak = normak(conn);
            Map<Integer, List<Anyag>> anyagok = anyagok(conn);
            for (Norma norma : normak) {
                List<Anyag> lista = anyagok.computeIfAbsent(norma.id, id -> new ArrayList<>());
                szerepek(conn, norma, lista);
                for (Anyag anyag : lista) {
                    if (anyag.termekId != null) {
                        continue;
                    }
                    Termek talalat = valaszt(termekek, norma, anyag.szerep);
                    if (talalat == null) {
                        continue;
                    }
                    anyag.termekId = talalat.id;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE gipsz_norma_anyag SET termek_id=? WHERE id=? AND termek_id IS NULL")) {
                        ps.setInt(1, talalat.id);
                        ps.setInt(2, anyag.id);
                        ps.executeUpdate();
                    }
                }
            }
        } catch (SQLException ex) {
            // A termék törzs nélkül az ajánlat számolható marad, 0 anyagárral.
        }
    }

    static void felold(Connection conn, List<GipszNorma> normak) {
        if (normak == null || normak.isEmpty()) {
            return;
        }
        try {
            Map<Integer, Termek> termekek = new HashMap<>();
            for (Termek termek : termekek(conn)) {
                termekek.put(termek.id, termek);
            }
            Map<String, String> beszallitoNev = beszallitoNevek(conn);
            Map<String, Double> arBeszallito = arakBeszallitora(conn);
            Map<Integer, Double> arPozitiv = arakPozitiv(conn);
            for (GipszNorma norma : normak) {
                if (norma == null || norma.anyagok == null) {
                    continue;
                }
                for (GipszNormaAnyag anyag : norma.anyagok) {
                    if (anyag == null) {
                        continue;
                    }
                    anyag.egysegar = 0;
                    anyag.termekNev = "";
                    anyag.beszallitoNev = "";
                    if (anyag.termekId == null) {
                        continue;
                    }
                    Termek termek = termekek.get(anyag.termekId);
                    if (termek == null) {
                        anyag.termekId = null;
                        continue;
                    }
                    anyag.termekNev = termek.nev;
                    if (termek.egyseg != null && !termek.egyseg.isBlank()) {
                        anyag.egyseg = termek.egyseg;
                    }
                    String beszId = anyag.beszallitoId == null ? termek.alapBesz : Integer.toString(anyag.beszallitoId);
                    Double ar = arBeszallito.get(anyag.termekId + "#" + beszId);
                    if (ar == null || ar == 0d) {
                        ar = arPozitiv.get(anyag.termekId);
                    }
                    anyag.egysegar = ar == null ? 0 : ar;
                    if (anyag.beszallitoId != null) {
                        anyag.beszallitoNev = beszallitoNev.getOrDefault(Integer.toString(anyag.beszallitoId), "");
                    } else if (termek.alapBesz != null && !termek.alapBesz.isBlank()) {
                        anyag.beszallitoNev = beszallitoNev.getOrDefault(termek.alapBesz, "");
                    }
                }
            }
        } catch (SQLException ex) {
            // Ár nélkül a sor 0 forinttal jelenik meg.
        }
    }

    static List<Beszallito> beszallitok(Connection conn) throws SQLException {
        List<Beszallito> lista = new ArrayList<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT id, nev FROM beszallitok ORDER BY nev")) {
            while (rs.next()) {
                lista.add(new Beszallito(rs.getInt("id"), rs.getString("nev")));
            }
        }
        return lista;
    }

    private static void szerepek(Connection conn, Norma norma, List<Anyag> lista) throws SQLException {
        Map<String, Anyag> megvan = new HashMap<>();
        for (Anyag anyag : lista) {
            if (anyag.szerep == null || anyag.szerep.isBlank()) {
                anyag.szerep = szerepRegiNevbol(anyag.nev);
                if (!anyag.szerep.isBlank()) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE gipsz_norma_anyag SET szerep=? WHERE id=?")) {
                        ps.setString(1, anyag.szerep);
                        ps.setInt(2, anyag.id);
                        ps.executeUpdate();
                    }
                }
            }
            if (!anyag.szerep.isBlank() && !megvan.containsKey(anyag.szerep)) {
                megvan.put(anyag.szerep, anyag);
            }
        }
        if (norma.lapOldal > 0 && norma.lapReteg > 0) {
            biztos(conn, norma, megvan, lista, "LAP", "m2", norma.lapOldal * norma.lapReteg);
        }
        if (norma.kiosztas > 0) {
            biztos(conn, norma, megvan, lista, "OSZLOP", "fm", 0);
            biztos(conn, norma, megvan, lista, "VEZETO", "fm", 0);
        }
        if (uaNorma(norma.kod, norma.nev) && norma.kiosztas <= 0) {
            biztos(conn, norma, megvan, lista, "OSZLOP", "fm", 1);
        }
    }

    private static void biztos(Connection conn, Norma norma, Map<String, Anyag> megvan, List<Anyag> lista,
            String szerep, String egyseg, double mennyiseg) throws SQLException {
        if (megvan.containsKey(szerep)) {
            return;
        }
        String sql = "INSERT INTO gipsz_norma_anyag (norma_id, nev, egyseg, mennyiseg_per_egyseg, egysegar, "
                + "hulladek, sorrend, szerep, termek_id, beszallito_id) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, norma.id);
            ps.setString(2, "");
            ps.setString(3, egyseg);
            ps.setDouble(4, mennyiseg);
            ps.setDouble(5, 0);
            ps.setDouble(6, 0);
            ps.setInt(7, megvan.size() + 1);
            ps.setString(8, szerep);
            ps.setNull(9, Types.INTEGER);
            ps.setNull(10, Types.INTEGER);
            ps.executeUpdate();
            Anyag anyag = new Anyag();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    anyag.id = rs.getInt(1);
                }
            }
            anyag.szerep = szerep;
            anyag.egyseg = egyseg;
            anyag.mennyiseg = mennyiseg;
            megvan.put(szerep, anyag);
            if (lista != null) {
                lista.add(anyag);
            }
        }
    }

    /**
     * Névkulcs: ékezet nélkül, kisbetű. A vastagság csak önálló számként illik, a 150 nem 50.
     * Több találatnál a legrövidebb név a legpontosabb.
     */
    private static Termek valaszt(List<Termek> termekek, Norma norma, String szerep) {
        if (szerep == null || szerep.isBlank()) {
            return null;
        }
        List<Termek> jeloltek = new ArrayList<>();
        for (Termek termek : termekek) {
            if (illik(termek, norma, szerep)) {
                jeloltek.add(termek);
            }
        }
        if (jeloltek.isEmpty()) {
            return null;
        }
        jeloltek.sort(Comparator.comparingInt((Termek t) -> t.nev.length()).thenComparing(t -> t.nev));
        return jeloltek.get(0);
    }

    private static boolean illik(Termek termek, Norma norma, String szerep) {
        String nev = termek.kulcs;
        String vastag = vastagsag(norma.kod, norma.nev);
        switch (szerep) {
            case "LAP":
                return lapIllik(nev, norma);
            case "OSZLOP":
                if (uaNorma(norma.kod, norma.nev)) {
                    // UA profil szál, a rögzítő darab nem a borda.
                    return nev.startsWith("ua ") && nev.contains(" x ") && !nev.contains("rogzit");
                }
                if (cdVaz(norma)) {
                    // Álmennyezet és CD előtét: a szokásos CD 60 profil, nem a toldó.
                    return nev.startsWith("cd 60") && nev.contains(" x ") && !nev.contains("toldo");
                }
                return nev.startsWith("cw " + vastag + " ") && !vastag.isEmpty();
            case "VEZETO":
                if (cdVaz(norma)) {
                    return nev.startsWith("ud ") && nev.contains(" x ");
                }
                return !vastag.isEmpty() && nev.startsWith("uw " + vastag + " ");
            case "GYAPOT":
                return gyapotIllik(nev, norma, vastag);
            case "GLETT":
                if (hezugolo(norma)) {
                    return nev.contains("hezagol");
                }
                return nev.contains("glett") && !nev.contains("csavar");
            case "ELVEDO":
                return nev.contains("elvedo") && !nev.contains("halos") && !nev.contains("hajlekony");
            case "CSAVAR":
                return nev.contains("csavar") && (nev.contains("gipsz") || nev.contains("famenet"))
                        && !nev.contains("molly") && !nev.contains("rigidur");
            case "KAZETTA":
                return nev.contains("kazetta") && !nev.contains("fotarto") && !nev.contains("kereszt");
            case "FOTARTO":
                return nev.contains("fotarto");
            case "KERESZTTARTO":
                return nev.contains("keresztarto") || nev.contains("kereszttarto");
            case "PARAZARO":
                return nev.contains("parazaro");
            case "AKUSZTIKUS":
                return nev.contains("akuszt") || nev.contains("perfor");
            default:
                return false;
        }
    }

    /** Normál lap: gipszkarton, nem impregnált és nem tűz. IMP: impregnált karton. TUZ: RF tűzgátló, nem RFI. */
    private static boolean lapIllik(String nev, Norma norma) {
        if (nev.contains("betetes") || nev.contains("szerelveny") || nev.contains("csavar") || nev.contains("hajlekony")) {
            return false;
        }
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String normaNev = kulcs(norma.nev);
        if (kod.contains("IMP") || normaNev.contains("impregn")) {
            return nev.contains("impregn") && !nev.contains("tuz");
        }
        if (kod.contains("TUZ") || normaNev.contains("tuz")) {
            return (nev.contains("tuzgat") || nev.startsWith("rf ")) && !nev.contains("imp") && !nev.contains("15 mm")
                    && !nev.contains("15mm");
        }
        return nev.contains("gipszkarton") && (nev.contains("normal") || nev.contains("a10"))
                && !nev.contains("impregn") && !nev.contains("tuz");
    }

    /** URSA DF39 a névben és a vastagság. Rockwool Multirock: 50 mm = 5 cm, 100 = 10 cm, 150 = 15 cm. */
    private static boolean gyapotIllik(String nev, Norma norma, String vastag) {
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String normaNev = kulcs(norma.nev);
        if (kod.contains("URSA") || normaNev.contains("ursa")) {
            return nev.contains("ursa") && nev.contains("df39") && vastagsagBenne(nev, vastag);
        }
        if (kod.contains("RW") || normaNev.contains("rockwool") || normaNev.contains("multirock")) {
            return (nev.contains("rockwool") || nev.contains("multirock")) && vastagsagBenne(nev, vastag);
        }
        return nev.contains("gyapot") || nev.contains("asvanygyapot");
    }

    private static boolean vastagsagBenne(String nev, String mm) {
        if (mm.isEmpty()) {
            return false;
        }
        if (szamSzo(nev, mm)) {
            return true;
        }
        String cm = cmSzoveg(mm);
        return !cm.isEmpty() && (nev.contains("(" + cm + ")") || nev.contains(" " + cm) || nev.contains(cm + ")"));
    }

    private static String cmSzoveg(String mm) {
        switch (mm) {
            case "50":
                return "5cm";
            case "75":
                return "7,5cm";
            case "100":
                return "10cm";
            case "120":
                return "12cm";
            case "150":
                return "15cm";
            default:
                return "";
        }
    }

    private static boolean szamSzo(String szoveg, String szam) {
        int tol = 0;
        while (tol <= szoveg.length() - szam.length()) {
            int hely = szoveg.indexOf(szam, tol);
            if (hely < 0) {
                return false;
            }
            boolean bal = hely == 0 || !Character.isDigit(szoveg.charAt(hely - 1));
            int jobb = hely + szam.length();
            boolean jobbJo = jobb >= szoveg.length() || !Character.isDigit(szoveg.charAt(jobb));
            if (bal && jobbJo) {
                return true;
            }
            tol = hely + 1;
        }
        return false;
    }

    private static boolean cdVaz(Norma norma) {
        String kat = kulcs(norma.kategoria);
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String nev = kulcs(norma.nev);
        return kat.contains("almennyezet") || kod.startsWith("AM") || kod.contains("CD") || nev.contains(" cd");
    }

    private static boolean uaNorma(String kod, String nev) {
        String k = kod == null ? "" : kod.toUpperCase(Locale.ROOT);
        String n = kulcs(nev);
        return k.contains("UA") || n.contains("ua borda") || n.contains("ua ");
    }

    private static boolean hezugolo(Norma norma) {
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String nev = kulcs(norma.nev);
        return "Q1".equals(kod) || nev.contains("hezagol");
    }

    private static String vastagsag(String kod, String nev) {
        String szoveg = ((kod == null ? "" : kod) + " " + (nev == null ? "" : nev)).toUpperCase(Locale.ROOT);
        String[] szamok = {"150", "125", "120", "100", "75", "50"};
        for (String szam : szamok) {
            if (szamSzo(szoveg, szam)) {
                return szam;
            }
        }
        return "";
    }

    private static String szerepRegiNevbol(String nev) {
        String kulcs = kulcs(nev);
        if (kulcs.contains("akuszt")) {
            return "AKUSZTIKUS";
        }
        if (kulcs.contains("gipszkarton lap") || kulcs.equals("lap")) {
            return "LAP";
        }
        if (kulcs.contains("oszlop") || kulcs.contains("cw/cd")) {
            return "OSZLOP";
        }
        if (kulcs.contains("vezeto") || kulcs.contains("uw/ud")) {
            return "VEZETO";
        }
        if (kulcs.contains("gyapot") || kulcs.contains("ursa") || kulcs.contains("rockwool")) {
            return "GYAPOT";
        }
        if (kulcs.contains("glett") || kulcs.contains("hezagol")) {
            return "GLETT";
        }
        if (kulcs.contains("elvedo")) {
            return "ELVEDO";
        }
        if (kulcs.contains("kazetta")) {
            return "KAZETTA";
        }
        if (kulcs.contains("fotarto")) {
            return "FOTARTO";
        }
        if (kulcs.contains("kereszttarto") || kulcs.contains("keresztarto")) {
            return "KERESZTTARTO";
        }
        if (kulcs.contains("parazaro")) {
            return "PARAZARO";
        }
        if (kulcs.contains("csavar")) {
            return "CSAVAR";
        }
        return "";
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

    private static List<Termek> termekek(Connection conn) throws SQLException {
        List<Termek> lista = new ArrayList<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT id, nev, egyseg, alap_besz FROM termekek")) {
            while (rs.next()) {
                Termek termek = new Termek();
                termek.id = rs.getInt("id");
                termek.nev = rs.getString("nev") == null ? "" : rs.getString("nev").trim();
                termek.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg").trim();
                termek.alapBesz = rs.getString("alap_besz") == null ? "" : rs.getString("alap_besz").trim();
                termek.kulcs = kulcs(termek.nev);
                if (!termek.nev.isEmpty()) {
                    lista.add(termek);
                }
            }
        }
        return lista;
    }

    private static List<Norma> normak(Connection conn) throws SQLException {
        List<Norma> lista = new ArrayList<>();
        String sql = "SELECT id, kod, nev, kategoria, lap_oldal, lap_reteg, oszlop_kiosztas_m FROM gipsz_norma";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Norma norma = new Norma();
                norma.id = rs.getInt("id");
                norma.kod = rs.getString("kod") == null ? "" : rs.getString("kod");
                norma.nev = rs.getString("nev") == null ? "" : rs.getString("nev");
                norma.kategoria = rs.getString("kategoria") == null ? "" : rs.getString("kategoria");
                norma.lapOldal = rs.getInt("lap_oldal");
                norma.lapReteg = rs.getInt("lap_reteg");
                norma.kiosztas = rs.getDouble("oszlop_kiosztas_m");
                lista.add(norma);
            }
        }
        return lista;
    }

    private static Map<Integer, List<Anyag>> anyagok(Connection conn) throws SQLException {
        Map<Integer, List<Anyag>> mapa = new HashMap<>();
        String sql = "SELECT id, norma_id, nev, szerep, termek_id, egyseg, mennyiseg_per_egyseg FROM gipsz_norma_anyag";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Anyag anyag = new Anyag();
                anyag.id = rs.getInt("id");
                anyag.nev = rs.getString("nev") == null ? "" : rs.getString("nev");
                anyag.szerep = rs.getString("szerep") == null ? "" : rs.getString("szerep").trim().toUpperCase(Locale.ROOT);
                int termek = rs.getInt("termek_id");
                anyag.termekId = rs.wasNull() || termek <= 0 ? null : termek;
                anyag.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg");
                anyag.mennyiseg = rs.getDouble("mennyiseg_per_egyseg");
                mapa.computeIfAbsent(rs.getInt("norma_id"), id -> new ArrayList<>()).add(anyag);
            }
        }
        return mapa;
    }

    private static Map<String, String> beszallitoNevek(Connection conn) throws SQLException {
        Map<String, String> mapa = new HashMap<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT id, nev FROM beszallitok")) {
            while (rs.next()) {
                mapa.put(Integer.toString(rs.getInt("id")), rs.getString("nev") == null ? "" : rs.getString("nev").trim());
            }
        }
        return mapa;
    }

    private static Map<String, Double> arakBeszallitora(Connection conn) throws SQLException {
        Map<String, Double> mapa = new HashMap<>();
        String sql = "SELECT a.termekid, a.besz_id, a.netto_ar FROM termek_arak a "
                + "INNER JOIN (SELECT termekid, besz_id, MAX(id) mid FROM termek_arak GROUP BY termekid, besz_id) u "
                + "ON a.id = u.mid";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String besz = rs.getString("besz_id") == null ? "" : rs.getString("besz_id").trim();
                mapa.put(rs.getInt("termekid") + "#" + besz, rs.getDouble("netto_ar"));
            }
        }
        return mapa;
    }

    private static Map<Integer, Double> arakPozitiv(Connection conn) throws SQLException {
        Map<Integer, Double> mapa = new HashMap<>();
        String sql = "SELECT a.termekid, a.netto_ar FROM termek_arak a "
                + "INNER JOIN (SELECT termekid, MAX(id) mid FROM termek_arak WHERE netto_ar > 0 GROUP BY termekid) u "
                + "ON a.id = u.mid";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                mapa.put(rs.getInt("termekid"), rs.getDouble("netto_ar"));
            }
        }
        return mapa;
    }

    private static void oszlop(Connection conn, String nev, String definicio) throws SQLException {
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SHOW COLUMNS FROM gipsz_norma_anyag LIKE '" + nev + "'")) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE gipsz_norma_anyag ADD COLUMN " + nev + " " + definicio);
        }
    }

    private static final class Norma {
        int id;
        String kod = "";
        String nev = "";
        String kategoria = "";
        int lapOldal;
        int lapReteg;
        double kiosztas;
    }

    private static final class Anyag {
        int id;
        String nev = "";
        String szerep = "";
        Integer termekId;
        String egyseg = "";
        double mennyiseg;
    }
}
