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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
        String egyseg2 = "";
        double atvalto;
        String alapBesz = "";
        String kulcs = "";
    }

    private GipszTermekParosito() {
    }

    static void parosit(Connection conn) {
        try {
            if (!kellParositani(conn)) {
                return;
            }
            List<Termek> termekek = termekek(conn);
            List<Norma> normak = normak(conn);
            Map<Integer, List<Anyag>> anyagok = anyagok(conn);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE gipsz_norma_anyag SET termek_id=? WHERE id=?")) {
                for (Norma norma : normak) {
                    List<Anyag> lista = anyagok.computeIfAbsent(norma.id, id -> new ArrayList<>());
                    szerepek(conn, norma, lista);
                    for (Anyag anyag : lista) {
                        boolean lapCsere = "LAP".equals(anyag.szerep) && normalLap(norma);
                        if (anyag.termekId != null && !lapCsere) {
                            continue;
                        }
                        Termek talalat = "GYAPOT".equals(anyag.szerep) && valaszfal(norma.kategoria, norma.kod, norma.nev)
                                ? ursaDf39(termekek, norma)
                                : valaszt(termekek, norma, anyag.szerep);
                        if (talalat == null || (anyag.termekId != null && anyag.termekId == talalat.id)) {
                            continue;
                        }
                        anyag.termekId = talalat.id;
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

    /** Egy lekérdezés: csak hiányzó szerep, üres termek_id vagy A10-es normál lap esetén megy tovább a törzs. */
    static boolean kellParositani(Connection conn) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM gipsz_norma_anyag WHERE szerep IS NULL OR szerep='') "
                // Tetőtér: Rigips szerint 35/45 mm famenetes, nem 25 mm CSAVAR25.
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.lap_oldal>0 AND n.lap_reteg>=1 "
                + "AND n.kod NOT LIKE 'TT%' AND IFNULL(n.kategoria,'') NOT LIKE '%etőtér%' "
                + "AND IFNULL(n.kategoria,'') NOT LIKE '%etoter%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='CSAVAR25')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.lap_reteg>=2 "
                + "AND n.kod NOT LIKE 'TT%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='CSAVAR35')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.lap_reteg>=3 "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='CSAVAR45')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE (n.kod LIKE 'TT%' OR n.kategoria LIKE '%etőtér%' OR n.kategoria LIKE '%etoter%') "
                + "AND n.egyseg='m2' AND n.lap_reteg>=1 "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='CSAVAR35')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.oszlop_kiosztas_m>0 "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='LEMEZCSAVAR')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.oszlop_kiosztas_m>0 "
                + "AND n.kod NOT LIKE 'AM-FA-%' AND n.kod NOT LIKE 'AM-ST-%' AND n.kod NOT LIKE 'AM-BE-%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='TIPLI')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.lap_oldal>0 "
                + "AND (n.kategoria LIKE '%lmennyezet%' OR n.kod LIKE 'AM%') "
                + "AND n.kod NOT LIKE 'AM-FA-%' AND n.kod NOT LIKE 'AM-ST-%' AND n.kod NOT LIKE 'AM-BE-%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='FUGESZTO')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.kod LIKE 'AM-FA-S%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='GYORSFUGGESZTO')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE (n.kod LIKE 'AM-ST-S%' OR n.kod LIKE 'AM-BE-S%') "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='DIREKTFUGGESZTO')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE (n.kod LIKE 'AM-FA-D%' OR n.kod LIKE 'AM-ST-D%' OR n.kod LIKE 'AM-BE-D%') "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='PALCA')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE (n.kod LIKE 'AM-FA-%' OR n.kod LIKE 'AM-ST-%') "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='FACSAVAR')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.kod LIKE 'AM-BE-%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='ACELEK')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='m2' AND n.kategoria LIKE '%dupla%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='CDKERESZT')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE n.egyseg='fm' AND (n.kod LIKE '%UA%' OR n.nev LIKE '%UA borda%') "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='LEMEZCSAVAR')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma n WHERE (n.kod LIKE 'VF%' OR n.nev LIKE '%válaszfal%' OR n.nev LIKE '%valaszfal%' "
                + "OR (n.kategoria LIKE '%fal%' AND n.kategoria NOT LIKE '%előtét%' AND n.kategoria NOT LIKE '%Előtét%' AND n.kategoria NOT LIKE '%elotet%')) "
                + "AND n.nev NOT LIKE '%bont%' AND n.kategoria NOT LIKE '%lmennyezet%' "
                + "AND NOT EXISTS (SELECT 1 FROM gipsz_norma_anyag a WHERE a.norma_id=n.id AND a.szerep='GYAPOT')) "
                + "+ (SELECT COUNT(*) FROM gipsz_norma_anyag a JOIN gipsz_norma n ON n.id=a.norma_id "
                + "JOIN termekek t ON t.id=a.termek_id WHERE a.szerep='LAP' "
                + "AND n.kod NOT LIKE '%IMP%' AND n.kod NOT LIKE '%TUZ%' "
                + "AND LOWER(n.nev) NOT LIKE '%impregn%' AND LOWER(n.nev) NOT LIKE '%tűz%' AND LOWER(n.nev) NOT LIKE '%tuz%' "
                + "AND (LOWER(t.nev) LIKE '%a10%' OR LOWER(t.nev) NOT LIKE '%12,5%'))";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    static void felold(Connection conn, List<GipszNorma> normak) {
        if (normak == null || normak.isEmpty()) {
            return;
        }
        List<GipszNorma> kell = new ArrayList<>();
        for (GipszNorma norma : normak) {
            if (norma != null && !norma.anyagFeloldva) {
                kell.add(norma);
            }
        }
        if (kell.isEmpty()) {
            return;
        }
        try {
            Set<Integer> termekIdk = new HashSet<>();
            Set<String> beszallitoIdk = new HashSet<>();
            for (GipszNorma norma : kell) {
                if (norma.anyagok == null) {
                    continue;
                }
                for (GipszNormaAnyag anyag : norma.anyagok) {
                    if (anyag == null || anyag.termekId == null || anyag.termekId <= 0) {
                        continue;
                    }
                    termekIdk.add(anyag.termekId);
                    if (anyag.beszallitoId != null && anyag.beszallitoId > 0) {
                        beszallitoIdk.add(Integer.toString(anyag.beszallitoId));
                    }
                }
            }
            Map<Integer, Termek> termekek = new HashMap<>();
            if (!termekIdk.isEmpty()) {
                for (Termek termek : termekekAzonositoira(conn, termekIdk)) {
                    termekek.put(termek.id, termek);
                }
            }
            for (Termek termek : termekek.values()) {
                if (termek.alapBesz != null && !termek.alapBesz.isBlank()) {
                    beszallitoIdk.add(termek.alapBesz.trim());
                }
            }
            Map<String, String> beszallitoNev = beszallitoIdk.isEmpty()
                    ? new HashMap<>() : beszallitoNevek(conn, beszallitoIdk);
            Map<String, Ar> arBeszallito = termekIdk.isEmpty()
                    ? new HashMap<>() : arakBeszallitora(conn, termekIdk);
            Map<Integer, Ar> arPozitiv = termekIdk.isEmpty()
                    ? new HashMap<>() : arakPozitiv(conn, termekIdk);
            try (PreparedStatement egysegPs = conn.prepareStatement(
                    "UPDATE gipsz_norma_anyag SET ar_egyseg=? WHERE id=? AND (ar_egyseg IS NULL OR ar_egyseg='')")) {
            for (GipszNorma norma : kell) {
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
                    anyag.egysegFo = termek.egyseg == null ? "" : termek.egyseg;
                    anyag.egysegMasodik = tisztitEgyseg(termek.egyseg2);
                    anyag.atvalto = termek.atvalto;
                    String kis = anyag.egysegMasodik.isBlank() ? tisztitEgyseg(termek.egyseg) : anyag.egysegMasodik;
                    if (anyag.arEgyseg == null || anyag.arEgyseg.isBlank()) {
                        anyag.arEgyseg = kis;
                        if (anyag.id > 0 && kis != null && !kis.isBlank()) {
                            egysegPs.setString(1, kis);
                            egysegPs.setInt(2, anyag.id);
                            egysegPs.addBatch();
                        }
                    }
                    anyag.egyseg = kis.isBlank() ? anyag.egyseg : kis;
                    String beszId = anyag.beszallitoId == null ? termek.alapBesz : Integer.toString(anyag.beszallitoId);
                    Ar ar = arBeszallito.get(anyag.termekId + "#" + beszId);
                    if (ar == null || (ar.nagy == 0d && ar.kis == 0d)) {
                        ar = arPozitiv.get(anyag.termekId);
                    }
                    double nagy = ar == null ? 0 : ar.nagy;
                    double kicsi = ar == null ? 0 : ar.kis;
                    if (kicsi == 0d && nagy != 0d && termek.atvalto > 0) {
                        kicsi = nagy / termek.atvalto;
                    }
                    anyag.nettoAr = nagy;
                    anyag.nettoAr2 = kicsi;
                    anyag.egysegar = kicsi;
                    if (anyag.beszallitoId != null) {
                        anyag.beszallitoNev = beszallitoNev.getOrDefault(Integer.toString(anyag.beszallitoId), "");
                    } else if (termek.alapBesz != null && !termek.alapBesz.isBlank()) {
                        anyag.beszallitoNev = beszallitoNev.getOrDefault(termek.alapBesz, "");
                    }
                }
            }
            egysegPs.executeBatch();
            }
            for (GipszNorma norma : kell) {
                norma.anyagFeloldva = true;
            }
        } catch (SQLException ex) {
            // Ár nélkül a sor 0 forinttal jelenik meg.
        }
    }

    private static String tisztitEgyseg(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return "";
        }
        String csupasz = szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
        if (csupasz.equalsIgnoreCase("m2") || csupasz.equalsIgnoreCase("m²")) {
            return "m²";
        }
        return csupasz;
    }

    private static final class Ar {
        final double nagy;
        final double kis;

        Ar(double nagy, double kis) {
            this.nagy = nagy;
            this.kis = kis;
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
        boolean m2 = "m2".equalsIgnoreCase(norma.egyseg);
        boolean mennyezet = cdVaz(norma);
        boolean dupla = kulcs(norma.kategoria).contains("dupla");
        boolean fodem = fodemMennyezet(norma);
        boolean fal = valaszfal(norma.kategoria, norma.kod, norma.nev);
        if (norma.kiosztas > 0) {
            // Rigips 1.2: válaszfal CW 2 + UW 0,8 fm/m²; álmennyezet CD 4 + UD 1,3 fm/m² (hozzávetőleges).
            // Méretes ajánlatnál a GipszSzamitas kiosztásból számol, ez a katalógus-alap.
            if (mennyezet) {
                biztos(conn, norma, megvan, lista, "OSZLOP", "fm", 4d);
                biztos(conn, norma, megvan, lista, "VEZETO", "fm", 1.3d);
            } else {
                biztos(conn, norma, megvan, lista, "OSZLOP", "fm", 2d);
                biztos(conn, norma, megvan, lista, "VEZETO", "fm", fal ? 0.8d : 1.3d);
            }
        }
        if (uaNorma(norma.kod, norma.nev) && norma.kiosztas <= 0) {
            biztos(conn, norma, megvan, lista, "OSZLOP", "fm", 1);
            if ("fm".equalsIgnoreCase(norma.egyseg)) {
                biztos(conn, norma, megvan, lista, "LEMEZCSAVAR", "db", 2);
            }
        }
        if (m2 && norma.lapOldal > 0 && norma.lapReteg >= 1 && !uaNorma(norma.kod, norma.nev)
                && !tetoterNorma(norma)) {
            // Rigips: fal 2×1 → 26 db 25 mm; 2×2 → 26 db 35 + 9 db 25; mennyezet 20 db; előtét ~13 db.
            if (mennyezet) {
                if (norma.lapReteg >= 2) {
                    biztos(conn, norma, megvan, lista, "CSAVAR35", "db", 20d);
                    biztos(conn, norma, megvan, lista, "CSAVAR25", "db", 7d);
                } else {
                    biztos(conn, norma, megvan, lista, "CSAVAR25", "db", 20d);
                }
            } else if (fal) {
                if (norma.lapReteg >= 2) {
                    biztos(conn, norma, megvan, lista, "CSAVAR35", "db", 26d);
                    biztos(conn, norma, megvan, lista, "CSAVAR25", "db", 9d);
                } else {
                    biztos(conn, norma, megvan, lista, "CSAVAR25", "db", 26d);
                }
            } else if (norma.lapReteg >= 2) {
                biztos(conn, norma, megvan, lista, "CSAVAR35", "db", 13d);
                biztos(conn, norma, megvan, lista, "CSAVAR25", "db", 5d);
            } else {
                biztos(conn, norma, megvan, lista, "CSAVAR25", "db", 13d);
            }
            if (norma.lapReteg >= 3) {
                biztos(conn, norma, megvan, lista, "CSAVAR45", "db", mennyezet ? 12d : 12d);
            }
        }
        if (m2 && tetoterNorma(norma) && norma.lapReteg >= 1) {
            // Rigips tetőtéri: 20 db 35 mm + 12 db 45 mm (fa aljzat).
            biztos(conn, norma, megvan, lista, "CSAVAR35", "db", 20d);
            biztos(conn, norma, megvan, lista, "CSAVAR45", "db", 12d);
        }
        if (m2 && norma.kiosztas > 0) {
            biztos(conn, norma, megvan, lista, "LEMEZCSAVAR", "db", mennyezet && dupla ? 3d : 2d);
            if (!fodem) {
                double tipli = fal ? 1.8d : (mennyezet ? 1.6d : 2.4d);
                biztos(conn, norma, megvan, lista, "TIPLI", "db", tipli);
            }
        }
        if (m2 && mennyezet && norma.lapOldal > 0 && !fodem) {
            biztos(conn, norma, megvan, lista, "FUGESZTO", "db", 1.6d);
        }
        if (fodem) {
            fodemAnyag(conn, norma, megvan, lista);
        }
        if (m2 && mennyezet && dupla) {
            biztos(conn, norma, megvan, lista, "CDKERESZT", "fm", 1.6d);
        }
        if (m2 && fal) {
            biztos(conn, norma, megvan, lista, "GYAPOT", "m2", 1d);
        }
    }

    static boolean valaszfal(String kategoria, String kod, String nev) {
        String kat = kulcs(kategoria);
        String k = kod == null ? "" : kod.toUpperCase(Locale.ROOT);
        String n = kulcs(nev);
        if (kat.contains("elotet") || n.contains("elotet") || k.startsWith("EF")) {
            return false;
        }
        if (kat.contains("mennyezet") || kat.contains("tetoter") || k.startsWith("AM")) {
            return false;
        }
        if (n.contains("bont")) {
            return false;
        }
        if (kat.contains("valaszfal")) {
            return true;
        }
        if (k.startsWith("VF")) {
            return true;
        }
        if (kat.contains("fal") && (kat.contains("es fal") || kat.endsWith(" fal"))) {
            return true;
        }
        return n.contains("valaszfal");
    }

    /** Fa, stukatúr vagy beton födémre bontott álmennyezet. A régi AM-1 és társai nem ezek. */
    private static boolean fodemMennyezet(Norma norma) {
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        return kod.startsWith("AM-FA-") || kod.startsWith("AM-ST-") || kod.startsWith("AM-BE-");
    }

    /** Szimpla váz: gyors- vagy direktfüggesztő. Dupla váz: pálca. Fa és stukatúr: facsavar, beton: acélék. */
    private static void fodemAnyag(Connection conn, Norma norma, Map<String, Anyag> megvan, List<Anyag> lista)
            throws SQLException {
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        boolean duplaVaz = kod.contains("-D");
        // Rigips függesztett mennyezet: ~1,6 db/m² gyorsfüggesztő / horgony.
        if (duplaVaz) {
            biztos(conn, norma, megvan, lista, "PALCA", "db", 1.6d);
        } else if (kod.startsWith("AM-FA-")) {
            biztos(conn, norma, megvan, lista, "GYORSFUGGESZTO", "db", 1.6d);
        } else {
            biztos(conn, norma, megvan, lista, "DIREKTFUGGESZTO", "db", 1.6d);
        }
        if (kod.startsWith("AM-BE-")) {
            biztos(conn, norma, megvan, lista, "ACELEK", "db", 1.6d);
        } else {
            biztos(conn, norma, megvan, lista, "FACSAVAR", "db", 6d);
        }
    }

    private static boolean tetoterNorma(Norma norma) {
        if (norma == null) {
            return false;
        }
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        return kod.startsWith("TT") || kulcs(norma.kategoria).contains("tetoter");
    }

    /**
     * Egy normán egy gyapotsor marad. Válaszfalnál ez az URSA DF 39 a vastagság szerint,
     * a meglévő beszállító-választással. Előtét, mennyezet és a külön szigetelés tétel
     * csak akkor változik, ha ugyanazon a során tényleg két gyapot van.
     */
    static void szigetelesRendez(Connection conn) throws SQLException {
        if (!kellSzigetelestRendezni(conn)) {
            return;
        }
        List<Termek> termekek = termekek(conn);
        Map<Integer, Termek> szerint = new HashMap<>();
        for (Termek termek : termekek) {
            szerint.put(termek.id, termek);
        }
        String frissit = "UPDATE gipsz_norma_anyag SET termek_id=?, beszallito_id=?, szerep='GYAPOT', nev=? WHERE id=?";
        String torol = "DELETE FROM gipsz_norma_anyag WHERE id=?";
        Map<Integer, List<Anyag>> anyagMapa = anyagok(conn);
        try (PreparedStatement ps = conn.prepareStatement(frissit);
                PreparedStatement del = conn.prepareStatement(torol)) {
            for (Norma norma : normak(conn)) {
                List<Anyag> lista = anyagMapa.get(norma.id);
                if (lista == null || lista.isEmpty()) {
                    continue;
                }
                List<Anyag> gyapotok = new ArrayList<>();
                for (Anyag anyag : lista) {
                    if (gyapotSor(anyag, szerint)) {
                        gyapotok.add(anyag);
                    }
                }
                if (gyapotok.isEmpty()) {
                    continue;
                }
                boolean fal = valaszfal(norma.kategoria, norma.kod, norma.nev);
                if (!fal && gyapotok.size() < 2) {
                    continue;
                }
                Termek cel = fal ? ursaDf39(termekek, norma) : null;
                Anyag megmarad = valasztGyapot(gyapotok, cel);
                Integer beszallito = megmarad.beszallitoId;
                if (beszallito == null) {
                    for (Anyag anyag : gyapotok) {
                        if (anyag.beszallitoId != null) {
                            beszallito = anyag.beszallitoId;
                            break;
                        }
                    }
                }
                boolean termekCsere = fal && cel != null && (megmarad.termekId == null || megmarad.termekId != cel.id);
                boolean beszCsere = beszallito != null
                        && (megmarad.beszallitoId == null || !beszallito.equals(megmarad.beszallitoId));
                boolean szerepCsere = !"GYAPOT".equals(megmarad.szerep);
                if (termekCsere || beszCsere || szerepCsere) {
                    if (termekCsere) {
                        ps.setInt(1, cel.id);
                        ps.setString(3, cel.nev);
                    } else if (megmarad.termekId == null) {
                        ps.setNull(1, Types.INTEGER);
                        ps.setString(3, megmarad.nev == null ? "" : megmarad.nev);
                    } else {
                        ps.setInt(1, megmarad.termekId);
                        Termek regi = szerint.get(megmarad.termekId);
                        ps.setString(3, regi == null || regi.nev.isBlank() ? megmarad.nev : regi.nev);
                    }
                    if (beszallito == null) {
                        ps.setNull(2, Types.INTEGER);
                    } else {
                        ps.setInt(2, beszallito);
                    }
                    ps.setInt(4, megmarad.id);
                    ps.executeUpdate();
                }
                for (Anyag anyag : gyapotok) {
                    if (anyag.id != megmarad.id) {
                        del.setInt(1, anyag.id);
                        del.executeUpdate();
                    }
                }
            }
        }
    }

    private static Anyag valasztGyapot(List<Anyag> gyapotok, Termek cel) {
        if (cel != null) {
            for (Anyag anyag : gyapotok) {
                if (anyag.termekId != null && anyag.termekId == cel.id) {
                    return anyag;
                }
            }
        }
        Anyag talalat = gyapotok.get(0);
        int pont = -1;
        for (Anyag anyag : gyapotok) {
            int jel = (anyag.termekId != null ? 2 : 0) + (anyag.beszallitoId != null ? 1 : 0);
            if (jel > pont) {
                talalat = anyag;
                pont = jel;
            }
        }
        return talalat;
    }

    private static boolean gyapotSor(Anyag anyag, Map<Integer, Termek> szerint) {
        if (anyag == null) {
            return false;
        }
        if ("GYAPOT".equals(anyag.szerep) || gyapotSzoveg(anyag.nev)) {
            return true;
        }
        if (anyag.termekId == null) {
            return false;
        }
        Termek termek = szerint.get(anyag.termekId);
        return termek != null && gyapotSzoveg(termek.nev);
    }

    private static boolean gyapotSzoveg(String nev) {
        String kulcs = kulcs(nev);
        return kulcs.contains("gyapot") || kulcs.contains("ursa") || kulcs.contains("asvany")
                || kulcs.contains("rockwool") || kulcs.contains("multirock");
    }

    private static Termek ursaDf39(List<Termek> termekek, Norma norma) {
        List<Termek> ursak = new ArrayList<>();
        for (Termek termek : termekek) {
            String nev = termek.kulcs;
            if (nev.contains("ursa") && (nev.contains("df39") || nev.contains("df 39"))) {
                ursak.add(termek);
            }
        }
        if (ursak.isEmpty()) {
            return null;
        }
        int cel = 0;
        try {
            String szam = vastagsag(norma.kod, norma.nev);
            if (!szam.isEmpty()) {
                cel = Integer.parseInt(szam);
            }
        } catch (NumberFormatException ex) {
            cel = 0;
        }
        int[] sorrend = ursaSorrend(cel);
        for (int mm : sorrend) {
            for (Termek termek : ursak) {
                if (vastagsagBenne(termek.kulcs, Integer.toString(mm))) {
                    return termek;
                }
            }
        }
        ursak.sort(Comparator.comparingInt((Termek t) -> t.nev.length()).thenComparing(t -> t.nev));
        return ursak.get(0);
    }

    private static int[] ursaSorrend(int mm) {
        switch (mm) {
            case 50:
                return new int[]{50, 75, 100, 120, 150};
            case 75:
                return new int[]{75, 50, 100, 120, 150};
            case 100:
                return new int[]{100, 120, 75, 150, 50};
            case 125:
                return new int[]{120, 100, 150, 75, 50};
            case 150:
                return new int[]{150, 120, 100, 75, 50};
            default:
                return new int[]{50, 75, 100, 120, 150};
        }
    }

    private static boolean normalLap(Norma norma) {
        String kod = norma.kod == null ? "" : norma.kod.toUpperCase(Locale.ROOT);
        String nev = kulcs(norma.nev);
        return !kod.contains("IMP") && !kod.contains("TUZ") && !nev.contains("impregn") && !nev.contains("tuz");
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
            case "LAPN":
            case "LAPKOZ":
                return lapFajta(nev, false, false);
            case "LAPI":
                return lapFajta(nev, true, false);
            case "LAPT":
                return lapFajta(nev, false, true);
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
            case "CSAVAR25":
                return csavarTn(nev, "25", norma);
            case "CSAVAR35":
                return csavarTn(nev, "35", norma);
            case "CSAVAR45":
                return csavarTn(nev, "45", norma) || csavarTn(nev, "55", norma);
            case "LEMEZCSAVAR":
                return nev.contains("4,2 x 13") || nev.contains("4,2x13") || (nev.contains("opel") && nev.contains("13"));
            case "TIPLI":
                return nev.contains("beutoek") && !nev.contains("tolcser");
            case "FUGESZTO":
                return nev.contains("fuggeszto") && (nev.contains("direkt") || nev.contains("gyors"))
                        && !nev.contains("borda") && !nev.contains("sinhez");
            case "GYORSFUGGESZTO":
                return (nev.contains("gyorsfuggeszto") || (nev.contains("gyors") && nev.contains("fuggeszto")))
                        && !nev.contains("borda") && !nev.contains("sinhez") && !nev.contains("palca");
            case "DIREKTFUGGESZTO":
                return (nev.contains("direktfuggeszto") || (nev.contains("direkt") && nev.contains("fuggeszto")))
                        && !nev.contains("borda") && !nev.contains("sinhez") && !nev.contains("palca");
            case "PALCA":
                return (nev.contains("palcafuggeszto") || nev.contains("palcas fuggeszto")
                        || (nev.contains("palca") && nev.contains("fuggeszto"))
                        || nev.contains("menetes szar") || nev.contains("menetesszar"))
                        && !nev.contains("direkt") && !nev.contains("gyors");
            case "FACSAVAR":
                return (nev.contains("facsavar") || nev.contains("fa csavar") || nev.contains("forgacscsavar"))
                        && !nev.contains("opel") && !nev.contains("lemezcsavar");
            case "ACELEK":
                return (nev.contains("acelek") || (nev.contains("acel") && nev.contains("beuto")))
                        && !nev.contains("tolcser") && !nev.contains("fuggeszto") && !nev.contains("elvedo");
            case "CDKERESZT":
                return nev.startsWith("cd 60") && nev.contains(" x ") && !nev.contains("toldo");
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

    /** Szerep szerint választott lap, a norma nevétől függetlenül. */
    private static boolean lapFajta(String nev, boolean impregn, boolean tuz) {
        if (nev.contains("betetes") || nev.contains("szerelveny") || nev.contains("csavar") || nev.contains("hajlekony")) {
            return false;
        }
        if (tuz) {
            return (nev.contains("tuzgat") || nev.startsWith("rf ")) && !nev.contains("imp") && !nev.contains("15 mm")
                    && !nev.contains("15mm");
        }
        if (impregn) {
            return nev.contains("impregn") && !nev.contains("tuz");
        }
        return (nev.contains("rb") || nev.contains("a13"))
                && (nev.contains("12,5") || nev.contains("12.5") || nev.contains("a13"))
                && !nev.contains("9,5") && !nev.contains("15 mm") && !nev.contains("15mm")
                && !nev.contains("a10") && !nev.contains("impregn") && !nev.contains("tuz");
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
        // Normál lap: RB 12,5 vagy A13. Az A10 és a 9,5 / 15 mm-es lap nem ez.
        return (nev.contains("rb") || nev.contains("a13"))
                && (nev.contains("12,5") || nev.contains("12.5") || nev.contains("a13"))
                && !nev.contains("9,5") && !nev.contains("15 mm") && !nev.contains("15mm")
                && !nev.contains("a10") && !nev.contains("impregn") && !nev.contains("tuz");
    }

    /** 3,5×25 nem egyezik a 3,5×250-nel. */
    private static boolean csavarMeret(String nev, String mm) {
        if (!nev.contains("csavar") || nev.contains("rigidur") || nev.contains("forgacs") || nev.contains("opel")
                || nev.contains("molly")) {
            return false;
        }
        return nev.contains("3,5 x " + mm) || nev.contains("3,5x" + mm) || nev.contains("3.5 x " + mm);
    }

    /** Rigips 212/TN ≈ fémmenetes fémvázra; tetőtér fa aljzatra famenetes. */
    private static boolean csavarTn(String nev, String mm, Norma norma) {
        if (!csavarMeret(nev, mm)) {
            return false;
        }
        if (tetoterNorma(norma)) {
            return nev.contains("famenetes") && !nev.contains("femmenetes");
        }
        return nev.contains("femmenetes");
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

    private static List<Termek> kapcsoltTermekek(Connection conn) throws SQLException {
        String sql = "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2, t.atvalto, t.alap_besz FROM termekek t "
                + "INNER JOIN gipsz_norma_anyag a ON a.termek_id = t.id";
        return termekLista(conn, sql);
    }

    private static List<Termek> termekek(Connection conn) throws SQLException {
        return termekLista(conn, "SELECT id, nev, egyseg, egyseg2, atvalto, alap_besz FROM termekek");
    }

    private static List<Termek> termekLista(Connection conn, String sql) throws SQLException {
        List<Termek> lista = new ArrayList<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Termek termek = new Termek();
                termek.id = rs.getInt("id");
                termek.nev = rs.getString("nev") == null ? "" : rs.getString("nev").trim();
                termek.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg").trim();
                termek.egyseg2 = rs.getString("egyseg2") == null ? "" : rs.getString("egyseg2").trim();
                termek.atvalto = rs.getDouble("atvalto");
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
        String sql = "SELECT id, kod, nev, kategoria, egyseg, lap_oldal, lap_reteg, oszlop_kiosztas_m FROM gipsz_norma";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Norma norma = new Norma();
                norma.id = rs.getInt("id");
                norma.kod = rs.getString("kod") == null ? "" : rs.getString("kod");
                norma.nev = rs.getString("nev") == null ? "" : rs.getString("nev");
                norma.kategoria = rs.getString("kategoria") == null ? "" : rs.getString("kategoria");
                norma.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg");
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
        String sql = "SELECT id, norma_id, nev, szerep, termek_id, beszallito_id, egyseg, mennyiseg_per_egyseg FROM gipsz_norma_anyag";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Anyag anyag = new Anyag();
                anyag.id = rs.getInt("id");
                anyag.nev = rs.getString("nev") == null ? "" : rs.getString("nev");
                anyag.szerep = rs.getString("szerep") == null ? "" : rs.getString("szerep").trim().toUpperCase(Locale.ROOT);
                int termek = rs.getInt("termek_id");
                anyag.termekId = rs.wasNull() || termek <= 0 ? null : termek;
                int beszallito = rs.getInt("beszallito_id");
                anyag.beszallitoId = rs.wasNull() || beszallito <= 0 ? null : beszallito;
                anyag.egyseg = rs.getString("egyseg") == null ? "" : rs.getString("egyseg");
                anyag.mennyiseg = rs.getDouble("mennyiseg_per_egyseg");
                mapa.computeIfAbsent(rs.getInt("norma_id"), id -> new ArrayList<>()).add(anyag);
            }
        }
        return mapa;
    }

    private static boolean kellSzigetelestRendezni(Connection conn) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM gipsz_norma_anyag WHERE (szerep='GYAPOT' OR szerep IS NULL OR szerep='') "
                + "AND (termek_id IS NULL OR termek_id<=0) "
                + "AND (UPPER(IFNULL(szerep,''))='GYAPOT' OR LOWER(nev) LIKE '%gyapot%' OR LOWER(nev) LIKE '%ursa%' "
                + "OR LOWER(nev) LIKE '%ásvány%' OR LOWER(nev) LIKE '%asvany%')) "
                + "+ (SELECT COUNT(*) FROM (SELECT norma_id FROM gipsz_norma_anyag WHERE szerep='GYAPOT' "
                + "GROUP BY norma_id HAVING COUNT(*)>1) d)";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    private static Map<String, String> beszallitoNevek(Connection conn) throws SQLException {
        return beszallitoNevek(conn, null);
    }

    private static Map<String, String> beszallitoNevek(Connection conn, Set<String> idk) throws SQLException {
        Map<String, String> mapa = new HashMap<>();
        String sql = "SELECT id, nev FROM beszallitok";
        if (idk != null) {
            if (idk.isEmpty()) {
                return mapa;
            }
            sql = sql + " WHERE id IN (" + idezo(idk) + ")";
        }
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                mapa.put(Integer.toString(rs.getInt("id")), rs.getString("nev") == null ? "" : rs.getString("nev").trim());
            }
        }
        return mapa;
    }

    private static List<Termek> termekekAzonositoira(Connection conn, Set<Integer> idk) throws SQLException {
        if (idk == null || idk.isEmpty()) {
            return new ArrayList<>();
        }
        StringBuilder sql = new StringBuilder(
                "SELECT id, nev, egyseg, egyseg2, atvalto, alap_besz FROM termekek WHERE id IN (");
        boolean elso = true;
        for (Integer id : idk) {
            if (id == null || id <= 0) {
                continue;
            }
            if (!elso) {
                sql.append(',');
            }
            sql.append(id);
            elso = false;
        }
        if (elso) {
            return new ArrayList<>();
        }
        sql.append(')');
        return termekLista(conn, sql.toString());
    }

    private static Map<String, Ar> arakBeszallitora(Connection conn, Set<Integer> termekIdk) throws SQLException {
        Map<String, Ar> mapa = new HashMap<>();
        if (termekIdk == null || termekIdk.isEmpty()) {
            return mapa;
        }
        String sql = "SELECT a.termekid, a.besz_id, a.netto_ar, a.netto_ar2 FROM termek_arak a "
                + "INNER JOIN (SELECT termekid, besz_id, MAX(id) mid FROM termek_arak "
                + "WHERE termekid IN (" + szamok(termekIdk) + ") GROUP BY termekid, besz_id) u ON a.id = u.mid";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String besz = rs.getString("besz_id") == null ? "" : rs.getString("besz_id").trim();
                mapa.put(rs.getInt("termekid") + "#" + besz, new Ar(rs.getDouble("netto_ar"), rs.getDouble("netto_ar2")));
            }
        }
        return mapa;
    }

    private static Map<Integer, Ar> arakPozitiv(Connection conn, Set<Integer> termekIdk) throws SQLException {
        Map<Integer, Ar> mapa = new HashMap<>();
        if (termekIdk == null || termekIdk.isEmpty()) {
            return mapa;
        }
        String sql = "SELECT a.termekid, a.netto_ar, a.netto_ar2 FROM termek_arak a "
                + "INNER JOIN (SELECT termekid, MAX(id) mid FROM termek_arak WHERE netto_ar > 0 "
                + "AND termekid IN (" + szamok(termekIdk) + ") GROUP BY termekid) u ON a.id = u.mid";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                mapa.put(rs.getInt("termekid"), new Ar(rs.getDouble("netto_ar"), rs.getDouble("netto_ar2")));
            }
        }
        return mapa;
    }

    private static String szamok(Set<Integer> idk) {
        StringBuilder sb = new StringBuilder();
        for (Integer id : idk) {
            if (id == null || id <= 0) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(id);
        }
        return sb.length() == 0 ? "0" : sb.toString();
    }

    private static String idezo(Set<String> idk) {
        StringBuilder sb = new StringBuilder();
        for (String id : idk) {
            if (id == null || id.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append('\'').append(id.replace("'", "''")).append('\'');
        }
        return sb.length() == 0 ? "''" : sb.toString();
    }

    private static Map<String, Ar> arakBeszallitora(Connection conn) throws SQLException {
        Map<String, Ar> mapa = new HashMap<>();
        String sql = "SELECT a.termekid, a.besz_id, a.netto_ar, a.netto_ar2 FROM termek_arak a "
                + "INNER JOIN (SELECT termekid, besz_id, MAX(id) mid FROM termek_arak GROUP BY termekid, besz_id) u "
                + "ON a.id = u.mid";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String besz = rs.getString("besz_id") == null ? "" : rs.getString("besz_id").trim();
                mapa.put(rs.getInt("termekid") + "#" + besz, new Ar(rs.getDouble("netto_ar"), rs.getDouble("netto_ar2")));
            }
        }
        return mapa;
    }

    private static Map<Integer, Ar> arakPozitiv(Connection conn) throws SQLException {
        Map<Integer, Ar> mapa = new HashMap<>();
        String sql = "SELECT a.termekid, a.netto_ar, a.netto_ar2 FROM termek_arak a "
                + "INNER JOIN (SELECT termekid, MAX(id) mid FROM termek_arak WHERE netto_ar > 0 GROUP BY termekid) u "
                + "ON a.id = u.mid";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                mapa.put(rs.getInt("termekid"), new Ar(rs.getDouble("netto_ar"), rs.getDouble("netto_ar2")));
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
        String egyseg = "";
        int lapOldal;
        int lapReteg;
        double kiosztas;
    }

    private static final class Anyag {
        int id;
        String nev = "";
        String szerep = "";
        Integer termekId;
        Integer beszallitoId;
        String egyseg = "";
        double mennyiseg;
    }
}
