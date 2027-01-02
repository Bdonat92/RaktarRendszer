package MunkaKezeles.gipszarajanlat;

import FoSzal.Mysql;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.logging.Logger;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Gipszkarton árajánlat, norma és beállítás mentése a meglévő {@link Mysql} kapcsolaton.
 * A normák listája a Gipszkartonszerelés eszközlistából jön; a gipsz_norma csak kiegészítő
 * (óra, hulladék, kód). Üres gipsz_norma táblába egyszer kerül alapkatalógus; anyagot
 * a futó kód nem másol vissza az eszközre.
 */
public class GipszTarolo {

    private static final Logger NAPLO = Logger.getLogger(GipszTarolo.class.getName());
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<List<GipszEgyediAnyagTetel>> EGYEDI_ANYAG_TIPUS
            = new TypeReference<List<GipszEgyediAnyagTetel>>() { };

    private static final String FEJ_OSZLOPOK
            = "id, munkaid, nev, megrendelo, helyszin, datum, ervenyes_nap, utazas_km, "
            + "oradij, afa_szazalek, kedvezmeny_szazalek, megjegyzes, letszam, napi_ora, "
            + "haszon_szazalek, hulladek_elszallitas, vizszintes_hordas_m, emelet, tipus, haszon_kezi, "
            + "anyag_kedvezmeny_szazalek, munkadij_kedvezmeny_szazalek, forras_rajz_id, lift, "
            + "koltsegvetes_oszlop_json, koltsegvetes_forras_ut, koltsegvetes_masolat_ut, "
            + "koltsegvetes_lap_nev, koltsegvetes_lap_index, euro_kimenet, euro_arfolyam";

    private static volatile boolean semaKesz;
    /** A kész katalógus karbantartása folyamatonként egyszer fut. */
    private static volatile boolean katalogusKesz;

    private final Mysql mysql;
    private boolean biztositva;
    private List<GipszNorma> normakCache;

    public GipszTarolo(Mysql mysql) {
        if (mysql == null) {
            throw new IllegalArgumentException("A MySQL kapcsolat hiányzik.");
        }
        this.mysql = mysql;
    }

    public void biztositTablakEsAlapadatok() {
        if (biztositva) {
            return;
        }
        long kezdet = System.currentTimeMillis();
        try (Connection conn = mysql.getConnection()) {
            if (!semaKesz) {
                long semaKezdet = System.currentTimeMillis();
                sema(conn);
                semaKesz = true;
                NAPLO.info("Gipsz séma: " + (System.currentTimeMillis() - semaKezdet) + " ms");
            }
            new MunkaKezeles.szakagi.SzakagiTarolo(mysql).biztosit();
            if (katalogusKesz) {
                normakCache = lekerNormak(conn);
                GipszSzamitas.frissitNormak(normakCache);
                biztositva = true;
                NAPLO.info("Gipsz katalógus kész, csak olvasás: " + (System.currentTimeMillis() - kezdet) + " ms");
                return;
            }
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (darab(conn, "SELECT COUNT(*) FROM gipsz_beallitas") == 0) {
                    beszurBeallitas(conn, alapBeallitas(conn));
                }
                if (darab(conn, "SELECT COUNT(*) FROM gipsz_norma") == 0) {
                    // Üres katalógus: egyszeri mag a régi anyagtáblába a párosításhoz,
                    // majd az eszköz listára másolódik; utána a futó kód nem ír oda.
                    for (GipszNorma norma : alapNormak()) {
                        magNormaAnyagokkal(conn, norma);
                    }
                    rendezKatalogus(conn);
                    GipszTermekParosito.szigetelesRendez(conn);
                    GipszTermekParosito.parosit(conn);
                    // Üres katalógus: egyszeri seed → eszköz anyaglista feltöltés.
                    GipszEszkozKapocs.szinkron(conn, true);
                } else {
                    // A kész (nem üres) katalógust indításkor csak olvassuk:
                    // nincs hiányzó-kód beszúrás, nincs anyag-/eszköz-felülírás.
                    // A rendszerminősített (RM-*) tételek anyaglistája kizárólag az
                    // eszkoz_termekekben él; az indítás nem párosít rájuk újra.
                    NAPLO.info("Gipsz katalógus meglévő, felülírás kihagyva");
                }
                conn.commit();
                katalogusKesz = true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                visszaAutoCommit(conn, auto);
            }
            normakCache = lekerNormak(conn);
        } catch (SQLException ex) {
            throw new IllegalStateException("A gipsz táblák biztosítása sikertelen: " + ex.getMessage(), ex);
        }
        GipszSzamitas.frissitNormak(normakCache);
        biztositva = true;
        NAPLO.info("Gipsz katalógus betöltve: " + (System.currentTimeMillis() - kezdet) + " ms");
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
                        + "utazas_km_per_ora=?, afa_szazalek=?, napi_ora=?, hulladek=?, kontener_m3=?, "
                        + "kontener_ft=?, pakolas_ora_per_m3=?, elszallitas_ft_per_m3=?, emelet_potlek=?, "
                        + "ingyenes_utazas_km=?, letszam=?, haszon_szazalek=?, "
                        + "haszon_alacsony=?, haszon_magas=?, haszon_c0=?, haszon_p=?, haszon_gorbe=? WHERE id=?";
                int frissult;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    beallitasParameterek(ps, beallitas);
                    ps.setInt(25, beallitas.id);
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

    /** Gipszkarton + szakági normák a kalkulációhoz. A normaablak továbbra is a gipsz listát kapja. */
    public List<GipszNorma> mindenNormaKalkulaciohoz() {
        List<GipszNorma> lista = mindenNorma();
        try {
            lista.addAll(new MunkaKezeles.szakagi.SzakagiTarolo(mysql).normakMintGipsz());
        } catch (RuntimeException ex) {
            NAPLO.warning("A szakági normák betöltése sikertelen: " + ex.getMessage());
        }
        return lista;
    }

    /** Szerkesztőlista, az inaktív normák is benne vannak. */
    public List<GipszNorma> mindenNorma() {
        biztositTablakEsAlapadatok();
        if (normakCache != null) {
            return new ArrayList<>(normakCache);
        }
        List<GipszNorma> lista = lekerNormak();
        normakCache = lista;
        GipszSzamitas.frissitNormak(lista);
        return new ArrayList<>(lista);
    }

    /** Egy lekérdezés a termekek táblából, a normaablak anyagválasztójához. */
    public List<TermekSor> termekSorok() {
        String sql = "SELECT id, nev, egyseg, egyseg2, atvalto, kategoria FROM termekek "
                + "WHERE nev IS NOT NULL AND nev<>'' ORDER BY nev";
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<TermekSor> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new TermekSor(rs.getInt("id"), ures(rs.getString("nev")).trim(),
                        ures(rs.getString("egyseg")).trim(), ures(rs.getString("egyseg2")).trim(),
                        rs.getDouble("atvalto"), rs.getInt("kategoria")));
            }
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("A terméklista olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** Új norma / frissítés; az anyaglistát is az eszközre írja. */
    public void mentesNorma(GipszNorma norma) {
        mentesNorma(norma, true);
    }

    /**
     * @param anyagokatIs ha false, csak a norma fej + eszköz-kapcsolat + ajánlati név mentődik;
     *        az eszkoz_termekek érintetlen marad (az eszköz a mérvadó).
     */
    public void mentesNorma(GipszNorma norma, boolean anyagokatIs) {
        if (norma == null) {
            throw new IllegalArgumentException("A norma hiányzik.");
        }
        biztositTablakEsAlapadatok();
        try (Connection conn = mysql.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                mentesNormaBelso(conn, norma);
                // Mentéskor soha nem másol vissza a régi gipsz_norma_anyagból.
                GipszEszkozKapocs.szinkron(conn, false);
                GipszEszkozKapocs.frissitEszkozId(conn, norma);
                if (anyagokatIs) {
                    GipszEszkozKapocs.mentesAnyagok(conn, norma);
                }
                GipszEszkozKapocs.mentesAjanlatNev(conn, norma);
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
        normakCache = lekerNormak();
        GipszSzamitas.frissitNormak(normakCache);
    }

    /** A cache elavult, ha az eszközt máshol (UjEszkoz) módosították. */
    public void cacheErvenytelenit() {
        normakCache = null;
        biztositva = false;
    }

    /**
     * A kijelölt norma és a kapcsolt eszköz. Az ajánlat sorainak normaId-ja megmarad.
     * @return null, ha a kapcsolt eszköz is törölhető volt; különben a rajzos mondat
     */
    public String torolNorma(int id) {
        if (id <= 0) {
            return null;
        }
        biztositTablakEsAlapadatok();
        String uzenet = null;
        try (Connection conn = mysql.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int eszkozId = 0;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT eszkoz_id FROM gipsz_norma WHERE id=?")) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            eszkozId = rs.getInt("eszkoz_id");
                            if (rs.wasNull()) {
                                eszkozId = 0;
                            }
                        }
                    }
                }
                torolNormaAnyagok(conn, id);
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_norma WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                uzenet = GipszEszkozKapocs.torolEszkozt(conn, eszkozId);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                visszaAutoCommit(conn, auto);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("A norma törlése sikertelen: " + ex.getMessage(), ex);
        }
        normakCache = lekerNormak();
        GipszSzamitas.frissitNormak(normakCache);
        return uzenet;
    }

    /** Meglévő ajánlat felülírása, vagy új rekord, ha még nincs azonosító. */
    public int mentesArajanlat(GipszArajanlat arajanlat) {
        return mentesArajanlat(arajanlat, false);
    }

    /** Mindig új ajánlat ugyanahhoz a munkához. A régi rekord és a fái megmaradnak. */
    public int mentesMaskent(GipszArajanlat arajanlat) {
        return mentesArajanlat(arajanlat, true);
    }

    private int mentesArajanlat(GipszArajanlat arajanlat, boolean maskent) {
        if (arajanlat == null) {
            throw new IllegalArgumentException("Az árajánlat hiányzik.");
        }
        biztositTablakEsAlapadatok();
        int regiId = arajanlat.id;
        try (Connection conn = mysql.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (maskent) {
                    arajanlat.id = 0;
                }
                int id = mentesFej(conn, arajanlat);
                if (!maskent) {
                    torolFa(conn, id);
                }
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

    /** Egy munkához tartozó árajánlatok és felmérési naplók, helyiségek nélkül. */
    public List<GipszArajanlat> fejekMunkahoz(int munkaid) {
        if (munkaid <= 0) {
            return new ArrayList<>();
        }
        biztositTablakEsAlapadatok();
        String sql = "SELECT " + FEJ_OSZLOPOK + " FROM gipsz_arajanlat WHERE munkaid=? ORDER BY id DESC";
        try (Connection conn = mysql.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, munkaid);
            try (ResultSet rs = ps.executeQuery()) {
                List<GipszArajanlat> lista = new ArrayList<>();
                while (rs.next()) {
                    GipszArajanlat arajanlat = olvasFejSor(rs);
                    arajanlat.helyisegek = new ArrayList<>();
                    lista.add(arajanlat);
                }
                return lista;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Az árajánlatok olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    /**
     * Mentett árajánlat vagy felmérési napló törlése a helyiségeivel, felületeivel és nyílásaival.
     * A munkát, a normát és a beállítást nem törli.
     */
    public void torolArajanlat(int id) {
        if (id <= 0) {
            return;
        }
        biztositTablakEsAlapadatok();
        try (Connection conn = mysql.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                torolFa(conn, id);
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_arajanlat WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                visszaAutoCommit(conn, auto);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Az árajánlat törlése sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** A munkak tábla sorai, a general oszlop és a general_kivitelezok név szerint. */
    public List<MunkaSor> listazMunkak() {
        String sql = "SELECT m.id, m.munkanev, m.munkacime, m.allapot, m.general, g.nev AS general_nev "
                + "FROM munkak m LEFT JOIN general_kivitelezok g ON g.id = m.general "
                + "ORDER BY m.munkanev ASC, m.id ASC";
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<MunkaSor> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new MunkaSor(
                        rs.getInt("id"),
                        ures(rs.getString("munkanev")),
                        ures(rs.getString("munkacime")),
                        allapotSzam(rs.getString("allapot")),
                        ures(rs.getString("general")),
                        ures(rs.getString("general_nev"))));
            }
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("A munkák olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    private static int allapotSzam(String nyers) {
        if (nyers == null || nyers.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(nyers.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     * Új munka a meglévő munkak sémával. Állapot 0: ajánlatra vár.
     * A többi oszlop a {@code Mysql.UjMunka} beszúrásának felel meg.
     */
    public int ujMunka(String nev, String cim) {
        return ujMunka(nev, cim, "Nem generál munka");
    }

    /** Új munka a megadott general_kivitelezok névvel. A general oszlopba az id kerül. */
    public int ujMunka(String nev, String cim, String kivitelezoNev) {
        String tisztaNev = nev == null ? "" : nev.trim();
        String tisztaCim = cim == null ? "" : cim.trim();
        if (tisztaNev.isEmpty() || tisztaCim.isEmpty()) {
            throw new IllegalArgumentException("A munka neve és a címe kötelező.");
        }
        String sql = "INSERT INTO munkak (munkanev, munkacime, munkatav, hozzaDatum, brutto, general, "
                + "mappa_nev, epulet_nev, szall_id, allapot) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = mysql.getConnection()) {
            if (munkaLetezik(conn, tisztaNev, tisztaCim)) {
                throw new IllegalStateException("Már van ilyen nevű munka ugyanezen a címen.");
            }
            String keresett = kivitelezoNev == null || kivitelezoNev.isBlank()
                    ? "Nem generál munka" : kivitelezoNev.trim();
            String generalId = generalId(conn, keresett);
            if (generalId == null) {
                generalId = generalId(conn, "Nem generál munka");
            }
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, tisztaNev);
                ps.setString(2, tisztaCim);
                ps.setString(3, "0");
                ps.setString(4, LocalDate.now().toString());
                ps.setString(5, "0");
                if (generalId == null) {
                    ps.setNull(6, Types.VARCHAR);
                } else {
                    ps.setString(6, generalId);
                }
                ps.setString(7, "");
                ps.setString(8, "");
                ps.setString(9, "");
                ps.setString(10, "0");
                ps.executeUpdate();
                return ujId(ps);
            }
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new IllegalStateException("A munka létrehozása sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** A general_kivitelezok nevei, a fa és az új munka ugyanebből választ. */
    public List<String> kivitelezok() {
        String sql = "SELECT nev FROM general_kivitelezok ORDER BY nev ASC";
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<String> lista = new ArrayList<>();
            while (rs.next()) {
                String nev = ures(rs.getString("nev")).trim();
                if (!nev.isEmpty()) {
                    lista.add(nev);
                }
            }
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("A kivitelezők olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    public String munkaNev(int munkaid) {
        if (munkaid <= 0) {
            return "";
        }
        String sql = "SELECT munkanev FROM munkak WHERE id=?";
        try (Connection conn = mysql.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, munkaid);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "";
                }
                return ures(rs.getString("munkanev")).trim();
            }
        } catch (SQLException ex) {
            return "";
        }
    }

    /**
     * A munka létező mappája, ugyanazzal a one_drive + mappa_nev felépítéssel,
     * mint a munka adatlap dokumentumai. Ha egyik jelölt sem létezik, null.
     */
    public File letezoMunkaMappa(int munkaid, String oneDrive) {
        if (munkaid <= 0) {
            return null;
        }
        String base = oneDriveAlap(oneDrive);
        if (base.isEmpty()) {
            return null;
        }
        String sql = "SELECT m.mappa_nev AS munka_mappa, g.nev AS general_nev, g.mappa_nev AS general_mappa "
                + "FROM munkak m LEFT JOIN general_kivitelezok g ON g.id = m.general WHERE m.id=?";
        try (Connection conn = mysql.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, munkaid);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String munkaMappa = ures(rs.getString("munka_mappa")).trim();
                String generalNev = ures(rs.getString("general_nev")).trim();
                String generalMappa = ures(rs.getString("general_mappa")).trim();
                if (munkaMappa.isEmpty()) {
                    return null;
                }
                for (File jelolt : munkaMappak(base, munkaMappa, generalNev, generalMappa)) {
                    if (jelolt.isDirectory()) {
                        return jelolt;
                    }
                }
                return null;
            }
        } catch (SQLException ex) {
            return null;
        }
    }

    private static String oneDriveAlap(String oneDrive) {
        if (oneDrive == null) {
            return "";
        }
        String base = oneDrive.trim();
        if (base.isEmpty() || "Nincs".equalsIgnoreCase(base)) {
            return "";
        }
        if (!base.endsWith("\\") && !base.endsWith("/")) {
            base = base + "/";
        }
        return base;
    }

    private static List<File> munkaMappak(String base, String munkaMappa, String generalNev, String generalMappa) {
        List<File> jeloltek = new ArrayList<>();
        if ("Generál kivitelezés".equalsIgnoreCase(generalNev)) {
            if (!generalMappa.isEmpty()) {
                jeloltek.add(new File(base + generalMappa + "/Generál_kivitelezés/" + munkaMappa));
                jeloltek.add(new File(base + generalMappa + "/Generál kivitelezés/" + munkaMappa));
                jeloltek.add(new File(base + generalMappa + "/Generál_kivitelezés"));
                jeloltek.add(new File(base + generalMappa + "/Generál kivitelezés"));
            }
            jeloltek.add(new File(base + "Generál_kivitelezés/" + munkaMappa));
            jeloltek.add(new File(base + "Generál kivitelezés/" + munkaMappa));
        }
        if (!generalMappa.isEmpty()) {
            jeloltek.add(new File(base + "Munkák/" + generalMappa + "/" + munkaMappa));
        }
        return jeloltek;
    }

    /** Friss beállítás és a teljes normakatalógus alapján számol. */
    public GipszSzamitasEredmeny szamol(GipszArajanlat arajanlat) {
        biztositTablakEsAlapadatok();
        List<GipszNorma> katalogus = mindenNormaKalkulaciohoz();
        feloldAjanlat(arajanlat, katalogus);
        return GipszSzamitas.szamol(arajanlat, beallitas(), katalogus);
    }

    /** Csak a megadott normák termékeit, árait és beszállítóit olvassa be. */
    public void feloldNormak(List<GipszNorma> normak) {
        if (normak == null || normak.isEmpty()) {
            return;
        }
        List<GipszNorma> kell = new ArrayList<>();
        for (GipszNorma norma : normak) {
            if (norma != null && !norma.anyagFeloldva && !norma.szakagi()) {
                kell.add(norma);
            }
        }
        if (kell.isEmpty()) {
            return;
        }
        try (Connection conn = mysql.getConnection()) {
            GipszTermekParosito.felold(conn, kell);
        } catch (SQLException ex) {
            NAPLO.warning("A kijelölt norma anyagainak feloldása sikertelen: " + ex.getMessage());
        }
    }

    /** Az ajánlat tételein és nyílásain lévő anyagok ára, a saját katalóguson. */
    public void feloldAjanlat(GipszArajanlat fej) {
        feloldAjanlat(fej, normakCache);
    }

    /**
     * Beszállítói nettó árat tölt azokra a norma-példányokra, amelyekből a számítás olvas.
     * A normaablak fa-kiválasztása ugyanezt a {@link GipszTermekParosito#felold} utat járja,
     * de csak a saját listáján; a kalkulációnak a számított katalógust kell feloldania.
     */
    public void feloldAjanlat(GipszArajanlat fej, List<GipszNorma> katalogus) {
        if (fej == null || katalogus == null) {
            return;
        }
        feloldNormak(GipszSzamitas.erintettNormak(fej, katalogus));
    }

    private void sema(Connection conn) throws SQLException {
        String[] tablak = new String[]{
            "CREATE TABLE IF NOT EXISTS gipsz_beallitas ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "oradij DOUBLE NOT NULL DEFAULT 7000, "
            + "magassag_viszonyitas_m DOUBLE NOT NULL DEFAULT 3, "
            + "magassag_potlek DOUBLE NOT NULL DEFAULT 0.08, "
            + "magassag_plafon_m DOUBLE NOT NULL DEFAULT 8, "
            + "tavolsag_viszonyitas_m DOUBLE NOT NULL DEFAULT 30, "
            + "tavolsag_potlek DOUBLE NOT NULL DEFAULT 0.05, "
            + "tavolsag_plafon_m DOUBLE NOT NULL DEFAULT 80, "
            + "utazas_km_per_ora DOUBLE NOT NULL DEFAULT 60, "
            + "afa_szazalek DOUBLE NOT NULL DEFAULT 27, "
            + "napi_ora DOUBLE NOT NULL DEFAULT 8, "
            + "hulladek DOUBLE NOT NULL DEFAULT 0.05, "
            + "kontener_m3 DOUBLE NOT NULL DEFAULT 4, "
            + "kontener_ft DOUBLE NOT NULL DEFAULT 45000, "
            + "pakolas_ora_per_m3 DOUBLE NOT NULL DEFAULT 0.40, "
            + "elszallitas_ft_per_m3 DOUBLE NOT NULL DEFAULT 8000, "
            + "emelet_potlek DOUBLE NOT NULL DEFAULT 0.10, "
            + "ingyenes_utazas_km DOUBLE NOT NULL DEFAULT 30, "
            + "letszam INT NOT NULL DEFAULT 2, "
            + "haszon_szazalek DOUBLE NOT NULL DEFAULT 0, "
            + "haszon_alacsony DOUBLE NOT NULL DEFAULT 130, "
            + "haszon_magas DOUBLE NOT NULL DEFAULT 35, "
            + "haszon_c0 DOUBLE NOT NULL DEFAULT 6000, "
            + "haszon_p DOUBLE NOT NULL DEFAULT 1, "
            + "haszon_gorbe VARCHAR(4000) NOT NULL DEFAULT ''"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_norma ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "kategoria VARCHAR(80) NOT NULL DEFAULT '', "
            + "kod VARCHAR(40) NOT NULL DEFAULT '', "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "egyseg VARCHAR(16) NOT NULL DEFAULT 'm2', "
            + "ora_per_egyseg DOUBLE NOT NULL DEFAULT 0, "
            + "hulladek DOUBLE NOT NULL DEFAULT 0.05, "
            + "hulladek_sajat TINYINT(1) NOT NULL DEFAULT 0, "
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
            + "szerep VARCHAR(32) NOT NULL DEFAULT '', "
            + "termek_id INT NULL, "
            + "beszallito_id INT NULL, "
            + "ar_egyseg VARCHAR(32) NULL, "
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
            + "letszam INT NOT NULL DEFAULT 2, "
            + "napi_ora DOUBLE NOT NULL DEFAULT 8, "
            + "haszon_szazalek DOUBLE NOT NULL DEFAULT 0, "
            + "hulladek_elszallitas TINYINT(1) NOT NULL DEFAULT 0, "
            + "vizszintes_hordas_m DOUBLE NOT NULL DEFAULT 0, "
            + "emelet INT NOT NULL DEFAULT 0, "
            + "lift TINYINT(1) NOT NULL DEFAULT 0, "
            + "tipus VARCHAR(40) NOT NULL DEFAULT 'Árajánlat', "
            + "haszon_kezi TINYINT(1) NOT NULL DEFAULT 0, "
            + "anyag_kedvezmeny_szazalek DOUBLE NULL, "
            + "munkadij_kedvezmeny_szazalek DOUBLE NULL, "
            + "forras_rajz_id INT NULL, "
            + "koltsegvetes_oszlop_json MEDIUMTEXT NULL, "
            + "koltsegvetes_forras_ut TEXT NULL, "
            + "koltsegvetes_masolat_ut TEXT NULL, "
            + "koltsegvetes_lap_nev VARCHAR(255) NULL, "
            + "koltsegvetes_lap_index INT NULL, "
            + "euro_kimenet TINYINT(1) NOT NULL DEFAULT 0, "
            + "euro_arfolyam DOUBLE NOT NULL DEFAULT 0, "
            + "KEY ix_gipsz_arajanlat_munka (munkaid)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",
            "CREATE TABLE IF NOT EXISTS gipsz_helyiseg ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "arajanlat_id INT NOT NULL, "
            + "nev VARCHAR(255) NOT NULL DEFAULT '', "
            + "belmagassag_m DOUBLE NOT NULL DEFAULT 0, "
            + "hordasi_tavolsag_m DOUBLE NOT NULL DEFAULT 0, "
            + "oradij DOUBLE NOT NULL DEFAULT 0, "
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
            + "egyedi TINYINT(1) NOT NULL DEFAULT 0, "
            + "egyedi_egyseg VARCHAR(16) NOT NULL DEFAULT '', "
            + "egyedi_ora DOUBLE NOT NULL DEFAULT 0, "
            + "egyedi_anyag_ar DOUBLE NOT NULL DEFAULT 0, "
            + "ajanlat_nev TEXT NULL, "
            + "egyedi_anyag_json MEDIUMTEXT NULL, "
            + "munkadij_egyseg_kezi DOUBLE NULL, "
            + "anyag_egyseg_kezi DOUBLE NULL, "
            + "hulladek DOUBLE NOT NULL DEFAULT 0.05, "
            + "munkamagassag_kezi TINYINT(1) NOT NULL DEFAULT 0, "
            + "haszon_szazalek_kezi DOUBLE NULL, "
            + "anyag_egysegar_vegleges TINYINT(1) NOT NULL DEFAULT 0, "
            + "kedvezmenyes_anyag_kezi DOUBLE NULL, "
            + "kedvezmenyes_munkadij_kezi DOUBLE NULL, "
            + "forras_lap_nev VARCHAR(255) NULL, "
            + "forras_lap_index INT NULL, "
            + "forras_sor INT NULL, "
            + "tetelszam VARCHAR(80) NULL, "
            + "eredeti_szoveg TEXT NULL, "
            + "eredeti_egyseg VARCHAR(32) NULL, "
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
        biztositKoltsegvetesSzotar(conn);
        feluletOszlopok(conn);
    }

    /**
     * Árazatlan költségvetés megtanult mondatai. A {@code fraze} a normalizált forrásszöveg,
     * az {@code eszkoz_id} a választott gipszkartonos eszköz, a {@code norma_id} a tartalék kulcs.
     */
    static void biztositKoltsegvetesSzotar(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS gipsz_koltsegvetes_szotar ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "fraze VARCHAR(191) NOT NULL, "
                + "eszkoz_id INT NULL, "
                + "norma_id INT NOT NULL DEFAULT 0, "
                + "UNIQUE KEY ux_gipsz_koltsegvetes_fraze (fraze)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    /** A {@code beallitasok.ertek} mező, üres ha nincs ilyen kulcs. */
    public String beallitasSzoveg(String megnevezes) {
        if (megnevezes == null || megnevezes.isBlank()) {
            return "";
        }
        try {
            String ertek = mysql.Leker("beallitasok", "ertek",
                    "WHERE megnevezes='" + megnevezes.replace("'", "''") + "'");
            return ertek == null ? "" : ertek.trim();
        } catch (Exception ex) {
            return "";
        }
    }

    /**
     * Normalizált mondat → {@code [eszkozId, normaId]}. Az eszkozId 0, ha csak norma van tárolva.
     */
    public Map<String, int[]> koltsegvetesSzotar() throws SQLException {
        Map<String, int[]> map = new HashMap<>();
        try (Connection conn = mysql.getConnection()) {
            biztositKoltsegvetesSzotar(conn);
            try (Statement st = conn.createStatement();
                    ResultSet rs = st.executeQuery(
                            "SELECT fraze, eszkoz_id, norma_id FROM gipsz_koltsegvetes_szotar")) {
                while (rs.next()) {
                    String fraze = rs.getString("fraze");
                    if (fraze == null || fraze.isBlank()) {
                        continue;
                    }
                    int eszkoz = rs.getInt("eszkoz_id");
                    if (rs.wasNull()) {
                        eszkoz = 0;
                    }
                    map.put(fraze, new int[]{eszkoz, rs.getInt("norma_id")});
                }
            }
        }
        return map;
    }

    /** Felülírja a mondathoz tartozó eszközt. Üres mondatot és üres célt nem ír. */
    public void koltsegvetesSzotarMent(String fraze, int eszkozId, int normaId) throws SQLException {
        if (fraze == null || fraze.isBlank() || (eszkozId <= 0 && normaId <= 0)) {
            return;
        }
        String kulcs = fraze.trim();
        if (kulcs.length() > 180) {
            kulcs = kulcs.substring(0, 180).trim();
        }
        String sql = "INSERT INTO gipsz_koltsegvetes_szotar (fraze, eszkoz_id, norma_id) VALUES (?,?,?) "
                + "ON DUPLICATE KEY UPDATE eszkoz_id=VALUES(eszkoz_id), norma_id=VALUES(norma_id)";
        try (Connection conn = mysql.getConnection()) {
            biztositKoltsegvetesSzotar(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, kulcs);
                if (eszkozId > 0) {
                    ps.setInt(2, eszkozId);
                } else {
                    ps.setNull(2, Types.INTEGER);
                }
                ps.setInt(3, Math.max(0, normaId));
                ps.executeUpdate();
            }
        }
    }

    private void feluletOszlopok(Connection conn) throws SQLException {
        oszlopHaHianyzik(conn, "gipsz_felulet", "egyedi", "TINYINT(1) NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_felulet", "egyedi_egyseg", "VARCHAR(16) NOT NULL DEFAULT ''");
        oszlopHaHianyzik(conn, "gipsz_felulet", "egyedi_ora", "DOUBLE NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_felulet", "egyedi_anyag_ar", "DOUBLE NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_felulet", "ajanlat_nev", "TEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "egyedi_anyag_json", "MEDIUMTEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "munkadij_egyseg_kezi", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "anyag_egyseg_kezi", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "letszam", "INT NOT NULL DEFAULT 2");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "napi_ora", "DOUBLE NOT NULL DEFAULT 8");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "napi_ora", "DOUBLE NOT NULL DEFAULT 8");
        oszlopHaHianyzik(conn, "gipsz_norma_anyag", "szerep", "VARCHAR(32) NOT NULL DEFAULT ''");
        oszlopHaHianyzik(conn, "gipsz_norma_anyag", "termek_id", "INT NULL");
        oszlopHaHianyzik(conn, "gipsz_norma_anyag", "beszallito_id", "INT NULL");
        oszlopHaHianyzik(conn, "gipsz_norma_anyag", "ar_egyseg", "VARCHAR(32) NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "hulladek", "DOUBLE NOT NULL DEFAULT 0.05");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "haszon_szazalek", "DOUBLE NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "hulladek_elszallitas", "TINYINT(1) NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "hulladek", "DOUBLE NOT NULL DEFAULT 0.05");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "kontener_m3", "DOUBLE NOT NULL DEFAULT 4");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "kontener_ft", "DOUBLE NOT NULL DEFAULT 45000");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "pakolas_ora_per_m3", "DOUBLE NOT NULL DEFAULT 0.40");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "elszallitas_ft_per_m3", "DOUBLE NOT NULL DEFAULT 8000");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "emelet_potlek", "DOUBLE NOT NULL DEFAULT 0.10");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "ingyenes_utazas_km", "DOUBLE NOT NULL DEFAULT 30");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "letszam", "INT NOT NULL DEFAULT 2");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "haszon_szazalek", "DOUBLE NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "vizszintes_hordas_m", "DOUBLE NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "emelet", "INT NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "lift", "TINYINT(1) NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "tipus", "VARCHAR(40) NOT NULL DEFAULT 'Árajánlat'");
        oszlopHaHianyzik(conn, "gipsz_norma", "hulladek_sajat", "TINYINT(1) NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_norma", "eszkoz_id", "INT NULL");
        oszlopHaHianyzik(conn, "eszkozok", "ajanlat_nev", "TEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "haszon_alacsony", "DOUBLE NOT NULL DEFAULT 130");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "haszon_magas", "DOUBLE NOT NULL DEFAULT 35");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "haszon_c0", "DOUBLE NOT NULL DEFAULT 6000");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "haszon_p", "DOUBLE NOT NULL DEFAULT 1");
        oszlopHaHianyzik(conn, "gipsz_beallitas", "haszon_gorbe", "VARCHAR(4000) NOT NULL DEFAULT ''");
        oszlopHaHianyzik(conn, "gipsz_felulet", "haszon_szazalek_kezi", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "anyag_kedvezmeny_szazalek", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "munkadij_kedvezmeny_szazalek", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "forras_rajz_id", "INT NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "anyag_egysegar_vegleges", "TINYINT(1) NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_felulet", "kedvezmenyes_anyag_kezi", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "kedvezmenyes_munkadij_kezi", "DOUBLE NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "koltsegvetes_oszlop_json", "MEDIUMTEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "koltsegvetes_forras_ut", "TEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "koltsegvetes_masolat_ut", "TEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "koltsegvetes_lap_nev", "VARCHAR(255) NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "koltsegvetes_lap_index", "INT NULL");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "euro_kimenet", "TINYINT(1) NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_arajanlat", "euro_arfolyam", "DOUBLE NOT NULL DEFAULT 0");
        oszlopHaHianyzik(conn, "gipsz_felulet", "forras_lap_nev", "VARCHAR(255) NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "forras_lap_index", "INT NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "forras_sor", "INT NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "tetelszam", "VARCHAR(80) NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "eredeti_szoveg", "TEXT NULL");
        oszlopHaHianyzik(conn, "gipsz_felulet", "eredeti_egyseg", "VARCHAR(32) NULL");
        oszlopHaHianyzik(conn, "gipsz_helyiseg", "oradij", "DOUBLE NOT NULL DEFAULT 0");
        feluletNevText(conn);
        munkamagassagKeziOszlop(conn);
        haszonKeziOszlop(conn);
        regiHaszonKeziVissza(conn);
    }

    /**
     * Ajánlat szintű kézi kapcsoló. Az alap automatikus: a haszonkulcs a görbéből jön.
     * A tétel saját százaléka a {@code haszon_szazalek_kezi} oszlop, azt ez nem írja.
     */
    private void haszonKeziOszlop(Connection conn) throws SQLException {
        String letezik = "SHOW COLUMNS FROM gipsz_arajanlat LIKE 'haszon_kezi'";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(letezik)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE gipsz_arajanlat ADD COLUMN haszon_kezi TINYINT(1) NOT NULL DEFAULT 0");
        }
    }

    /**
     * Az első {@code haszon_kezi} migráció minden nem nulla százalékú ajánlatot kézire tett.
     * Az a szám a régi átalány volt (a beállítás 30%-a), nem a felhasználó által a sorba írt érték,
     * és emiatt minden tétel a görbe helyett 30%-on maradt. Egyszer visszavesszük automatikusra.
     * A sor {@code haszon_szazalek_kezi} mezője, ha a felhasználó beírta, változatlan marad.
     */
    private void regiHaszonKeziVissza(Connection conn) throws SQLException {
        String letezik = "SHOW COLUMNS FROM gipsz_beallitas LIKE 'haszon_kezi_vissza'";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(letezik)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE gipsz_beallitas ADD COLUMN haszon_kezi_vissza TINYINT(1) NOT NULL DEFAULT 1");
            st.executeUpdate("UPDATE gipsz_arajanlat SET haszon_kezi=0");
        }
    }

    /** A már beírt munkamagasság kézi marad, amikor az oszlop először megjelenik. */
    private void munkamagassagKeziOszlop(Connection conn) throws SQLException {
        String letezik = "SHOW COLUMNS FROM gipsz_felulet LIKE 'munkamagassag_kezi'";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(letezik)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE gipsz_felulet ADD COLUMN munkamagassag_kezi TINYINT(1) NOT NULL DEFAULT 0");
            st.executeUpdate("UPDATE gipsz_felulet SET munkamagassag_kezi=1 WHERE munkamagassag_m IS NOT NULL");
        }
    }

    /** D11: a hosszú egyedi/eredeti megnevezés ne vágódjon VARCHAR(255)-re. */
    private static void feluletNevText(Connection conn) throws SQLException {
        String letezik = "SHOW COLUMNS FROM gipsz_felulet LIKE 'nev'";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(letezik)) {
            if (!rs.next()) {
                return;
            }
            String tipus = rs.getString("Type");
            if (tipus == null || !tipus.toLowerCase(Locale.ROOT).startsWith("varchar")) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE gipsz_felulet MODIFY COLUMN nev TEXT NOT NULL");
        }
    }

    private static void oszlopHaHianyzik(Connection conn, String tabla, String oszlop, String definicio)
            throws SQLException {
        String letezik = "SHOW COLUMNS FROM " + tabla + " LIKE '" + oszlop + "'";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(letezik)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE " + tabla + " ADD COLUMN " + oszlop + " " + definicio);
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
                + "tavolsag_viszonyitas_m, tavolsag_potlek, tavolsag_plafon_m, utazas_km_per_ora, afa_szazalek, "
                + "napi_ora, hulladek, kontener_m3, kontener_ft, pakolas_ora_per_m3, elszallitas_ft_per_m3, "
                + "emelet_potlek, ingyenes_utazas_km, letszam, haszon_szazalek, "
                + "haszon_alacsony, haszon_magas, haszon_c0, haszon_p, haszon_gorbe "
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
            beallitas.napiOra = rs.getDouble("napi_ora");
            if (beallitas.napiOra <= 0) {
                beallitas.napiOra = 8;
            }
            beallitas.hulladek = rs.getDouble("hulladek");
            beallitas.kontenerM3 = rs.getDouble("kontener_m3");
            beallitas.kontenerFt = rs.getDouble("kontener_ft");
            beallitas.pakolasOraPerM3 = rs.getDouble("pakolas_ora_per_m3");
            beallitas.elszallitasFtPerM3 = rs.getDouble("elszallitas_ft_per_m3");
            beallitas.emeletPotlek = rs.getDouble("emelet_potlek");
            beallitas.ingyenesUtazasKm = rs.getDouble("ingyenes_utazas_km");
            beallitas.letszam = rs.getInt("letszam");
            if (beallitas.letszam < 1) {
                beallitas.letszam = 2;
            }
            beallitas.haszonSzazalek = rs.getDouble("haszon_szazalek");
            beallitas.haszonAlacsony = rs.getDouble("haszon_alacsony");
            beallitas.haszonMagas = rs.getDouble("haszon_magas");
            beallitas.haszonC0 = rs.getDouble("haszon_c0");
            beallitas.haszonP = rs.getDouble("haszon_p");
            String gorbe = rs.getString("haszon_gorbe");
            beallitas.haszonGorbe = gorbe == null ? "" : gorbe.trim();
            return beallitas;
        }
    }

    private void beszurBeallitas(Connection conn, GipszBeallitas beallitas) throws SQLException {
        String sql = "INSERT INTO gipsz_beallitas (oradij, magassag_viszonyitas_m, magassag_potlek, "
                + "magassag_plafon_m, tavolsag_viszonyitas_m, tavolsag_potlek, tavolsag_plafon_m, "
                + "utazas_km_per_ora, afa_szazalek, napi_ora, hulladek, kontener_m3, kontener_ft, "
                + "pakolas_ora_per_m3, elszallitas_ft_per_m3, emelet_potlek, ingyenes_utazas_km, "
                + "letszam, haszon_szazalek, haszon_alacsony, haszon_magas, haszon_c0, haszon_p, haszon_gorbe) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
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
        ps.setDouble(10, beallitas.napiOra > 0 ? beallitas.napiOra : 8);
        ps.setDouble(11, beallitas.hulladek);
        ps.setDouble(12, beallitas.kontenerM3 > 0 ? beallitas.kontenerM3 : 4);
        ps.setDouble(13, beallitas.kontenerFt);
        ps.setDouble(14, beallitas.pakolasOraPerM3);
        ps.setDouble(15, beallitas.elszallitasFtPerM3);
        ps.setDouble(16, beallitas.emeletPotlek);
        ps.setDouble(17, beallitas.ingyenesUtazasKm < 0 ? 0 : beallitas.ingyenesUtazasKm);
        ps.setInt(18, beallitas.letszam < 1 ? 2 : beallitas.letszam);
        ps.setDouble(19, beallitas.haszonSzazalek);
        ps.setDouble(20, beallitas.haszonAlacsony);
        ps.setDouble(21, beallitas.haszonMagas);
        ps.setDouble(22, beallitas.haszonC0);
        ps.setDouble(23, beallitas.haszonP);
        ps.setString(24, beallitas.haszonGorbe == null ? "" : beallitas.haszonGorbe);
    }

    private void mentesNormaBelso(Connection conn, GipszNorma norma) throws SQLException {
        if (norma.id > 0 && frissitNorma(conn, norma) == 0) {
            norma.id = 0;
        }
        if (norma.id <= 0) {
            beszurNorma(conn, norma);
        }
        // Az anyagok az eszkoz_termekekbe kerülnek (mentesNorma → mentesAnyagok).
    }

    /** Csak az üres katalógus első feltöltéséhez: mag a párosítóhoz, utána eszközre másolódik. */
    private void magNormaAnyagokkal(Connection conn, GipszNorma norma) throws SQLException {
        beszurNorma(conn, norma);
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
                + "alak_szorzo, q2_benne, sorrend, aktiv, oszlop_kiosztas_m, lap_oldal, lap_reteg, hulladek_sajat) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            normaParameterek(ps, norma);
            ps.executeUpdate();
            norma.id = ujId(ps);
            return norma.id;
        }
    }

    private int frissitNorma(Connection conn, GipszNorma norma) throws SQLException {
        String sql = "UPDATE gipsz_norma SET kategoria=?, kod=?, nev=?, egyseg=?, ora_per_egyseg=?, hulladek=?, "
                + "alak_szorzo=?, q2_benne=?, sorrend=?, aktiv=?, oszlop_kiosztas_m=?, lap_oldal=?, lap_reteg=?, "
                + "hulladek_sajat=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            normaParameterek(ps, norma);
            ps.setInt(15, norma.id);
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
        ps.setBoolean(14, norma.hulladekSajat);
    }

    private void torolNormaAnyagok(Connection conn, int normaId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM gipsz_norma_anyag WHERE norma_id=?")) {
            ps.setInt(1, normaId);
            ps.executeUpdate();
        }
    }

    private void beszurAnyag(Connection conn, GipszNormaAnyag anyag, int sorrend) throws SQLException {
        String sql = "INSERT INTO gipsz_norma_anyag (norma_id, nev, egyseg, mennyiseg_per_egyseg, egysegar, "
                + "hulladek, sorrend, szerep, termek_id, beszallito_id, ar_egyseg) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, anyag.normaId);
            ps.setString(2, ures(anyag.termekNev == null || anyag.termekNev.isBlank() ? anyag.nev : anyag.termekNev));
            ps.setString(3, ures(anyag.egyseg));
            ps.setDouble(4, anyag.mennyisegPerEgyseg);
            ps.setDouble(5, 0);
            ps.setDouble(6, anyag.hulladek);
            ps.setInt(7, sorrend);
            ps.setString(8, ures(anyag.szerep));
            if (anyag.termekId == null || anyag.termekId <= 0) {
                ps.setNull(9, Types.INTEGER);
            } else {
                ps.setInt(9, anyag.termekId);
            }
            if (anyag.beszallitoId == null || anyag.beszallitoId <= 0) {
                ps.setNull(10, Types.INTEGER);
            } else {
                ps.setInt(10, anyag.beszallitoId);
            }
            if (anyag.arEgyseg == null || anyag.arEgyseg.isBlank()) {
                ps.setNull(11, Types.VARCHAR);
            } else {
                ps.setString(11, anyag.arEgyseg);
            }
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
        // Lista forrása: eszkozok (Gipszkartonszerelés); gipsz_norma csak kiegészítő mezők.
        List<GipszNorma> lista = GipszEszkozKapocs.olvasEszkozAlapu(conn);
        if (lista.isEmpty()) {
            return lista;
        }
        for (GipszNorma norma : lista) {
            if (norma.anyagok == null) {
                norma.anyagok = new ArrayList<>();
            } else {
                norma.anyagok.clear();
            }
        }
        // Anyagforrás: eszkoz_termekek (nem a gipsz_norma_anyag).
        GipszEszkozKapocs.alkalmaz(conn, lista);
        return lista;
    }

    public List<GipszTermekParosito.Beszallito> beszallitok() {
        try (Connection conn = mysql.getConnection()) {
            return GipszTermekParosito.beszallitok(conn);
        } catch (SQLException ex) {
            return new ArrayList<>();
        }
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
        norma.hulladekSajat = rs.getInt("hulladek_sajat") != 0;
        int eszkoz = rs.getInt("eszkoz_id");
        norma.eszkozId = rs.wasNull() || eszkoz <= 0 ? null : eszkoz;
        return norma;
    }

    private static GipszNormaAnyag olvasAnyag(ResultSet rs) throws SQLException {
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.id = rs.getInt("id");
        anyag.normaId = rs.getInt("norma_id");
        anyag.nev = ures(rs.getString("nev"));
        anyag.egyseg = ures(rs.getString("egyseg"));
        anyag.mennyisegPerEgyseg = rs.getDouble("mennyiseg_per_egyseg");
        anyag.egysegar = 0;
        anyag.hulladek = rs.getDouble("hulladek");
        anyag.szerep = ures(rs.getString("szerep")).trim().toUpperCase(Locale.ROOT);
        int termek = rs.getInt("termek_id");
        anyag.termekId = rs.wasNull() || termek <= 0 ? null : termek;
        int beszallito = rs.getInt("beszallito_id");
        anyag.beszallitoId = rs.wasNull() || beszallito <= 0 ? null : beszallito;
        anyag.arEgyseg = ures(rs.getString("ar_egyseg")).trim();
        return anyag;
    }

    private int mentesFej(Connection conn, GipszArajanlat arajanlat) throws SQLException {
        if (arajanlat.id > 0) {
            String sql = "UPDATE gipsz_arajanlat SET munkaid=?, nev=?, megrendelo=?, helyszin=?, datum=?, "
                    + "ervenyes_nap=?, utazas_km=?, oradij=?, afa_szazalek=?, kedvezmeny_szazalek=?, megjegyzes=?, "
                    + "letszam=?, napi_ora=?, haszon_szazalek=?, hulladek_elszallitas=?, "
                    + "vizszintes_hordas_m=?, emelet=?, tipus=?, haszon_kezi=?, "
                    + "anyag_kedvezmeny_szazalek=?, munkadij_kedvezmeny_szazalek=?, forras_rajz_id=?, lift=?, "
                    + "koltsegvetes_oszlop_json=?, koltsegvetes_forras_ut=?, koltsegvetes_masolat_ut=?, "
                    + "koltsegvetes_lap_nev=?, koltsegvetes_lap_index=?, euro_kimenet=?, euro_arfolyam=? WHERE id=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                fejParameterek(ps, arajanlat);
                ps.setInt(31, arajanlat.id);
                if (ps.executeUpdate() > 0) {
                    return arajanlat.id;
                }
            }
        }
        String sql = "INSERT INTO gipsz_arajanlat (munkaid, nev, megrendelo, helyszin, datum, ervenyes_nap, "
                + "utazas_km, oradij, afa_szazalek, kedvezmeny_szazalek, megjegyzes, letszam, napi_ora, "
                + "haszon_szazalek, hulladek_elszallitas, vizszintes_hordas_m, emelet, tipus, haszon_kezi, "
                + "anyag_kedvezmeny_szazalek, munkadij_kedvezmeny_szazalek, forras_rajz_id, lift, "
                + "koltsegvetes_oszlop_json, koltsegvetes_forras_ut, koltsegvetes_masolat_ut, "
                + "koltsegvetes_lap_nev, koltsegvetes_lap_index, euro_kimenet, euro_arfolyam) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fejParameterek(ps, arajanlat);
            ps.executeUpdate();
            arajanlat.id = ujId(ps);
            return arajanlat.id;
        }
    }

    private static void fejParameterek(PreparedStatement ps, GipszArajanlat arajanlat) throws SQLException {
        if (arajanlat.munkaid == null || arajanlat.munkaid <= 0) {
            arajanlat.munkaid = null;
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
        ps.setInt(12, arajanlat.letszam < 1 ? 2 : arajanlat.letszam);
        ps.setDouble(13, arajanlat.napiOra > 0 ? arajanlat.napiOra : 8);
        ps.setDouble(14, arajanlat.haszonSzazalek);
        ps.setBoolean(15, arajanlat.hulladekElszallitas);
        ps.setDouble(16, Math.max(0, arajanlat.vizszintesHordasM));
        ps.setInt(17, Math.max(0, arajanlat.emelet));
        ps.setString(18, arajanlat.dokumentumCim());
        ps.setBoolean(19, arajanlat.haszonKezi);
        setNullableDouble(ps, 20, arajanlat.anyagKedvezmenySzazalek);
        setNullableDouble(ps, 21, arajanlat.munkadijKedvezmenySzazalek);
        if (arajanlat.forrasRajzId == null || arajanlat.forrasRajzId <= 0) {
            ps.setNull(22, Types.INTEGER);
        } else {
            ps.setInt(22, arajanlat.forrasRajzId);
        }
        ps.setBoolean(23, arajanlat.lift);
        String oszlopJson = arajanlat.koltsegvetesOszlop == null ? null : arajanlat.koltsegvetesOszlop.json();
        if (oszlopJson == null || oszlopJson.isBlank()) {
            ps.setNull(24, Types.VARCHAR);
        } else {
            ps.setString(24, oszlopJson);
        }
        setNullableString(ps, 25, arajanlat.koltsegvetesForrasUt);
        setNullableString(ps, 26, arajanlat.koltsegvetesMasolatUt);
        setNullableString(ps, 27, arajanlat.koltsegvetesLapNev);
        if (arajanlat.koltsegvetesLapIndex == null) {
            ps.setNull(28, Types.INTEGER);
        } else {
            ps.setInt(28, arajanlat.koltsegvetesLapIndex);
        }
        ps.setBoolean(29, arajanlat.euroKimenet);
        ps.setDouble(30, arajanlat.euroArfolyam > 0d ? arajanlat.euroArfolyam : 0d);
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
        String helySql = helyisegMentesSql();
        String felSql = "INSERT INTO gipsz_felulet (helyiseg_id, norma_id, nev, hossz_m, magassag_m, "
                + "mennyiseg_kezi, munkamagassag_m, hordasi_tavolsag_m, alak_szorzo, sorrend, "
                + "egyedi, egyedi_egyseg, egyedi_ora, egyedi_anyag_ar, ajanlat_nev, egyedi_anyag_json, "
                + "munkadij_egyseg_kezi, anyag_egyseg_kezi, hulladek, munkamagassag_kezi, haszon_szazalek_kezi, "
                + "anyag_egysegar_vegleges, kedvezmenyes_anyag_kezi, kedvezmenyes_munkadij_kezi, "
                + "forras_lap_nev, forras_lap_index, forras_sor, tetelszam, eredeti_szoveg, eredeti_egyseg) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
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
                ps.setDouble(5, helyiseg.oradij);
                ps.setInt(6, helyiseg.sorrend);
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
                    ps.setBoolean(11, felulet.egyedi);
                    ps.setString(12, ures(felulet.egyediEgyseg));
                    ps.setDouble(13, felulet.egyediOra);
                    ps.setDouble(14, felulet.egyediAnyagAr);
                    ps.setString(15, ures(felulet.ajanlatNev));
                    String anyagJson = egyediAnyagJson(felulet);
                    if (anyagJson == null || anyagJson.isBlank()) {
                        ps.setNull(16, Types.LONGVARCHAR);
                    } else {
                        ps.setString(16, anyagJson);
                    }
                    setNullableDouble(ps, 17, felulet.munkadijEgysegKezi);
                    setNullableDouble(ps, 18, felulet.anyagEgysegKezi);
                    ps.setDouble(19, felulet.hulladek < 0 ? 0 : felulet.hulladek);
                    ps.setBoolean(20, felulet.munkamagassagKezi);
                    setNullableDouble(ps, 21, felulet.haszonSzazalekKezi);
                    ps.setBoolean(22, felulet.anyagEgysegVegleges && felulet.anyagEgysegKezi != null);
                    setNullableDouble(ps, 23, felulet.kedvezmenyesAnyagKezi);
                    setNullableDouble(ps, 24, felulet.kedvezmenyesMunkadijKezi);
                    setNullableString(ps, 25, felulet.forrasLapNev);
                    setNullableInt(ps, 26, felulet.forrasLapIndex);
                    setNullableInt(ps, 27, felulet.forrasSor);
                    setNullableString(ps, 28, felulet.tetelszam);
                    setNullableString(ps, 29, felulet.eredetiSzoveg);
                    setNullableString(ps, 30, felulet.eredetiEgyseg);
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
        arajanlat.letszam = rs.getInt("letszam");
        if (arajanlat.letszam < 1) {
            arajanlat.letszam = 2;
        }
        arajanlat.napiOra = rs.getDouble("napi_ora");
        if (arajanlat.napiOra <= 0) {
            arajanlat.napiOra = 8;
        }
        arajanlat.haszonSzazalek = rs.getDouble("haszon_szazalek");
        arajanlat.haszonKezi = rs.getInt("haszon_kezi") != 0;
        arajanlat.hulladekElszallitas = rs.getInt("hulladek_elszallitas") != 0;
        arajanlat.vizszintesHordasM = rs.getDouble("vizszintes_hordas_m");
        arajanlat.emelet = Math.max(0, rs.getInt("emelet"));
        arajanlat.lift = rs.getInt("lift") != 0;
        String tipus = ures(rs.getString("tipus"));
        arajanlat.tipus = "Felmérési napló".equals(tipus) ? tipus : "Árajánlat";
        arajanlat.anyagKedvezmenySzazalek = nullableDouble(rs, "anyag_kedvezmeny_szazalek");
        arajanlat.munkadijKedvezmenySzazalek = nullableDouble(rs, "munkadij_kedvezmeny_szazalek");
        int rajz = rs.getInt("forras_rajz_id");
        arajanlat.forrasRajzId = rs.wasNull() || rajz <= 0 ? null : rajz;
        arajanlat.koltsegvetesOszlop = koltsegvetesOszlopJsonbol(rs.getString("koltsegvetes_oszlop_json"));
        arajanlat.koltsegvetesForrasUt = nullableString(rs, "koltsegvetes_forras_ut");
        arajanlat.koltsegvetesMasolatUt = nullableString(rs, "koltsegvetes_masolat_ut");
        arajanlat.koltsegvetesLapNev = nullableString(rs, "koltsegvetes_lap_nev");
        arajanlat.koltsegvetesLapIndex = nullableInt(rs, "koltsegvetes_lap_index");
        arajanlat.euroKimenet = rs.getInt("euro_kimenet") != 0;
        arajanlat.euroArfolyam = rs.getDouble("euro_arfolyam");
        if (arajanlat.euroArfolyam < 0d || Double.isNaN(arajanlat.euroArfolyam)) {
            arajanlat.euroArfolyam = 0d;
        }
        return arajanlat;
    }

    /** Régi ajánlat: null JSON. Hibás JSON szintén mapping nélkül töltődik. */
    static GipszKoltsegvetesOszlop koltsegvetesOszlopJsonbol(String json) {
        return GipszKoltsegvetesOszlop.jsonbol(json);
    }

    static String ajanlatFejOszlopokSql() {
        return FEJ_OSZLOPOK;
    }

    static String feluletMentesSql() {
        return "INSERT INTO gipsz_felulet (helyiseg_id, norma_id, nev, hossz_m, magassag_m, "
                + "mennyiseg_kezi, munkamagassag_m, hordasi_tavolsag_m, alak_szorzo, sorrend, "
                + "egyedi, egyedi_egyseg, egyedi_ora, egyedi_anyag_ar, ajanlat_nev, egyedi_anyag_json, "
                + "munkadij_egyseg_kezi, anyag_egyseg_kezi, hulladek, munkamagassag_kezi, haszon_szazalek_kezi, "
                + "anyag_egysegar_vegleges, kedvezmenyes_anyag_kezi, kedvezmenyes_munkadij_kezi, "
                + "forras_lap_nev, forras_lap_index, forras_sor, tetelszam, eredeti_szoveg, eredeti_egyseg)";
    }

    static String feluletOlvasasSql() {
        return "f.forras_lap_nev, f.forras_lap_index, f.forras_sor, f.tetelszam, f.eredeti_szoveg, f.eredeti_egyseg";
    }

    static String helyisegMentesSql() {
        return "INSERT INTO gipsz_helyiseg (arajanlat_id, nev, belmagassag_m, hordasi_tavolsag_m, oradij, sorrend) "
                + "VALUES (?,?,?,?,?,?)";
    }

    static String helyisegOlvasasSql() {
        return "SELECT id, nev, belmagassag_m, hordasi_tavolsag_m, oradij, sorrend FROM gipsz_helyiseg "
                + "WHERE arajanlat_id=? ORDER BY sorrend, id";
    }

    private List<GipszHelyiseg> olvasHelyisegek(Connection conn, int arajanlatId) throws SQLException {
        List<GipszHelyiseg> lista = new ArrayList<>();
        String sql = helyisegOlvasasSql();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, arajanlatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GipszHelyiseg helyiseg = new GipszHelyiseg();
                    helyiseg.id = rs.getInt("id");
                    helyiseg.nev = ures(rs.getString("nev"));
                    helyiseg.belmagassagM = rs.getDouble("belmagassag_m");
                    helyiseg.hordasiTavolsagM = rs.getDouble("hordasi_tavolsag_m");
                    helyiseg.oradij = rs.getDouble("oradij");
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
                + "f.munkamagassag_m, f.hordasi_tavolsag_m, f.alak_szorzo, f.sorrend, "
                + "f.egyedi, f.egyedi_egyseg, f.egyedi_ora, f.egyedi_anyag_ar, "
                + "f.ajanlat_nev, f.egyedi_anyag_json, "
                + "f.munkadij_egyseg_kezi, f.anyag_egyseg_kezi, f.hulladek, f.munkamagassag_kezi, "
                + "f.haszon_szazalek_kezi, f.anyag_egysegar_vegleges, "
                + "f.kedvezmenyes_anyag_kezi, f.kedvezmenyes_munkadij_kezi, "
                + "f.forras_lap_nev, f.forras_lap_index, f.forras_sor, f.tetelszam, "
                + "f.eredeti_szoveg, f.eredeti_egyseg "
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
                    felulet.egyedi = rs.getBoolean("egyedi");
                    felulet.egyediEgyseg = ures(rs.getString("egyedi_egyseg"));
                    felulet.egyediOra = rs.getDouble("egyedi_ora");
                    felulet.egyediAnyagAr = rs.getDouble("egyedi_anyag_ar");
                    felulet.ajanlatNev = ures(rs.getString("ajanlat_nev"));
                    felulet.egyediAnyagTetelek = egyediAnyagOlvas(rs.getString("egyedi_anyag_json"));
                    felulet.munkadijEgysegKezi = nullableDouble(rs, "munkadij_egyseg_kezi");
                    felulet.anyagEgysegKezi = nullableDouble(rs, "anyag_egyseg_kezi");
                    felulet.hulladek = rs.getDouble("hulladek");
                    felulet.munkamagassagKezi = rs.getInt("munkamagassag_kezi") != 0;
                    felulet.haszonSzazalekKezi = nullableDouble(rs, "haszon_szazalek_kezi");
                    felulet.anyagEgysegVegleges = rs.getInt("anyag_egysegar_vegleges") != 0;
                    felulet.kedvezmenyesAnyagKezi = nullableDouble(rs, "kedvezmenyes_anyag_kezi");
                    felulet.kedvezmenyesMunkadijKezi = nullableDouble(rs, "kedvezmenyes_munkadij_kezi");
                    felulet.forrasLapNev = nullableString(rs, "forras_lap_nev");
                    felulet.forrasLapIndex = nullableInt(rs, "forras_lap_index");
                    felulet.forrasSor = nullableInt(rs, "forras_sor");
                    felulet.tetelszam = nullableString(rs, "tetelszam");
                    felulet.eredetiSzoveg = nullableString(rs, "eredeti_szoveg");
                    felulet.eredetiEgyseg = nullableString(rs, "eredeti_egyseg");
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

    /**
     * Meglévő kódok óráját és anyagárát nem írja. Kategóriát és sorrendet csak a fal-
     * és álmennyezet-bontásnál, az UA tételnél a nevet és az egységet.
     */
    private void rendezKatalogus(Connection conn) throws SQLException {
        Map<String, GipszNorma> minta = new HashMap<>();
        for (GipszNorma norma : alapNormak()) {
            String kod = kodKulcs(norma.kod);
            if (!kod.isEmpty()) {
                minta.put(kod, norma);
            }
        }
        List<NormaAllapot> sorok = olvasNormaAllapot(conn);
        for (NormaAllapot sor : sorok) {
            String kod = kodKulcs(sor.kod);
            GipszNorma cel = minta.get(kod);
            String ujKat = null;
            Integer ujSorrend = null;
            if (cel != null && atcsoportositando(kod)) {
                ujKat = cel.kategoria;
                ujSorrend = cel.sorrend;
            } else if ("Válaszfal".equals(sor.kategoria)) {
                ujKat = vastagsagKategoria(kod, sor.nev);
            } else if ("Álmennyezet".equals(sor.kategoria)) {
                ujKat = mennyezetKategoria(kod, sor.nev);
            }
            if (ujKat == null) {
                continue;
            }
            int sorrend;
            if (ujSorrend == null) {
                if (ujKat.equals(sor.kategoria)) {
                    continue;
                }
                sorrend = kovetkezoSorrend(conn, ujKat);
            } else {
                sorrend = ujSorrend;
                if (ujKat.equals(sor.kategoria) && sorrend == sor.sorrend) {
                    continue;
                }
            }
            kategoriaSorrend(conn, sor.id, ujKat, sorrend);
        }
        rendezUa(conn, sorok);
    }

    private static boolean atcsoportositando(String kod) {
        return kod.startsWith("vf50")
                || kod.startsWith("vf75")
                || kod.startsWith("vf100")
                || kod.startsWith("vf125")
                || kod.startsWith("vf150")
                || kod.startsWith("am-");
    }

    private static String vastagsagKategoria(String kod, String nev) {
        String szoveg = kod + " " + (nev == null ? "" : nev.toLowerCase(Locale.ROOT));
        int[] vastagsag = {150, 125, 100, 75, 50};
        String[] kategoria = {"150-es válaszfal", "125-ös válaszfal", "100-as válaszfal", "75-ös válaszfal", "50-es válaszfal"};
        for (int i = 0; i < vastagsag.length; i++) {
            String szam = Integer.toString(vastagsag[i]);
            if (kod.startsWith("vf" + szam) || szoveg.contains("cw " + szam) || szoveg.contains("cw" + szam)) {
                return kategoria[i];
            }
        }
        return null;
    }

    private static String mennyezetKategoria(String kod, String nev) {
        String szoveg = (kod + " " + (nev == null ? "" : nev)).toLowerCase(Locale.ROOT);
        if (szoveg.contains("fafödém") || szoveg.contains("fafodem")) {
            return szoveg.contains("dupla") ? "Álmennyezet, dupla váz, fafödém" : "Álmennyezet, szimpla váz, fafödém";
        }
        if (szoveg.contains("stukatúr") || szoveg.contains("stukatur")) {
            return szoveg.contains("dupla") ? "Álmennyezet, dupla váz, stukatúr" : "Álmennyezet, szimpla váz, stukatúr";
        }
        if (szoveg.contains("beton")) {
            return szoveg.contains("dupla") ? "Álmennyezet, dupla váz, beton" : "Álmennyezet, szimpla váz, beton";
        }
        return "Álmennyezet, egyéb";
    }

    private void rendezUa(Connection conn, List<NormaAllapot> sorok) throws SQLException {
        NormaAllapot talalat = null;
        int pont = 0;
        for (NormaAllapot sor : sorok) {
            int jelolt = uaPont(sor.kod, sor.nev);
            if (jelolt > pont) {
                pont = jelolt;
                talalat = sor;
            }
        }
        if (talalat == null) {
            GipszNorma ua = new GipszNorma();
            ua.kategoria = "Nyílás és élképzés";
            ua.kod = "UA-BORDA";
            ua.nev = "UA borda";
            ua.egyseg = "fm";
            ua.oraPerEgyseg = 0.15;
            ua.hulladek = 0;
            ua.alakSzorzo = 1;
            ua.aktiv = true;
            ua.sorrend = kovetkezoSorrend(conn, ua.kategoria);
            mentesNormaBelso(conn, ua);
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE gipsz_norma SET nev=?, egyseg=? WHERE id=?")) {
            ps.setString(1, "UA borda");
            ps.setString(2, "fm");
            ps.setInt(3, talalat.id);
            ps.executeUpdate();
        }
        if (Math.abs(talalat.ora) < 1e-9) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE gipsz_norma SET ora_per_egyseg=? WHERE id=?")) {
                ps.setDouble(1, 0.15);
                ps.setInt(2, talalat.id);
                ps.executeUpdate();
            }
        }
    }

    private static int uaPont(String kod, String nev) {
        String kulcs = kodKulcs(kod);
        if ("ath-ua".equals(kulcs)) {
            return 3;
        }
        if ("ua-borda".equals(kulcs)) {
            return 2;
        }
        String szoveg = nev == null ? "" : nev.toLowerCase(Locale.ROOT);
        if (szoveg.contains("ua") && (szoveg.contains("borda") || szoveg.contains("áthidal") || szoveg.contains("athidal"))) {
            return 1;
        }
        return 0;
    }

    private List<NormaAllapot> olvasNormaAllapot(Connection conn) throws SQLException {
        List<NormaAllapot> lista = new ArrayList<>();
        String sql = "SELECT id, kod, nev, kategoria, sorrend, ora_per_egyseg FROM gipsz_norma";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                NormaAllapot sor = new NormaAllapot();
                sor.id = rs.getInt("id");
                sor.kod = ures(rs.getString("kod"));
                sor.nev = ures(rs.getString("nev"));
                sor.kategoria = ures(rs.getString("kategoria"));
                sor.sorrend = rs.getInt("sorrend");
                sor.ora = rs.getDouble("ora_per_egyseg");
                lista.add(sor);
            }
        }
        return lista;
    }

    private int kovetkezoSorrend(Connection conn, String kategoria) throws SQLException {
        String sql = "SELECT COALESCE(MAX(sorrend), 0) FROM gipsz_norma WHERE kategoria=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kategoria);
            try (ResultSet rs = ps.executeQuery()) {
                return (rs.next() ? rs.getInt(1) : 0) + 1;
            }
        }
    }

    private void kategoriaSorrend(Connection conn, int id, String kategoria, int sorrend) throws SQLException {
        String sql = "UPDATE gipsz_norma SET kategoria=?, sorrend=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kategoria);
            ps.setInt(2, sorrend);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    private boolean hianyzoNormakBeszurasa(Connection conn) throws SQLException {
        Set<String> meglevo = new HashSet<>();
        Map<String, Integer> maxSorrend = new HashMap<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT kod, kategoria, sorrend FROM gipsz_norma")) {
            while (rs.next()) {
                String kod = kodKulcs(rs.getString("kod"));
                if (!kod.isEmpty()) {
                    meglevo.add(kod);
                }
                String kat = ures(rs.getString("kategoria"));
                int sorrend = rs.getInt("sorrend");
                Integer eddig = maxSorrend.get(kat);
                if (eddig == null || sorrend > eddig) {
                    maxSorrend.put(kat, sorrend);
                }
            }
        }
        Map<String, Integer> kovetkezo = new HashMap<>();
        for (GipszNorma norma : alapNormak()) {
            String kod = kodKulcs(norma.kod);
            if (kod.isEmpty() || meglevo.contains(kod)) {
                continue;
            }
            String kat = norma.kategoria == null ? "" : norma.kategoria;
            int sorrend = kovetkezo.getOrDefault(kat, maxSorrend.getOrDefault(kat, 0)) + 1;
            kovetkezo.put(kat, sorrend);
            norma.sorrend = sorrend;
            mentesNormaBelso(conn, norma);
            meglevo.add(kod);
        }
        return !kovetkezo.isEmpty();
    }

    private static boolean munkaLetezik(Connection conn, String nev, String cim) throws SQLException {
        String sql = "SELECT COUNT(*) FROM munkak WHERE munkanev=? AND munkacime=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nev);
            ps.setString(2, cim);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static String generalId(Connection conn, String nev) throws SQLException {
        String sql = "SELECT id FROM general_kivitelezok WHERE nev=? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nev);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String id = rs.getString("id");
                return id == null || id.isBlank() ? null : id;
            }
        }
    }

    private void valaszfalKategoria(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("UPDATE gipsz_norma SET kategoria='50-es válaszfal' WHERE kategoria='50-es fal'");
            st.executeUpdate("UPDATE gipsz_norma SET kategoria='75-ös válaszfal' WHERE kategoria='75-ös fal'");
            st.executeUpdate("UPDATE gipsz_norma SET kategoria='100-as válaszfal' WHERE kategoria='100-as fal'");
            st.executeUpdate("UPDATE gipsz_norma SET kategoria='125-ös válaszfal' WHERE kategoria='125-ös fal'");
            st.executeUpdate("UPDATE gipsz_norma SET kategoria='150-es válaszfal' WHERE kategoria='150-es fal'");
        }
    }

    /** A válaszfal neve egyszer mondja, hogy szigetelt. A kódot és az órát nem írja. */
    private static String szigeteltNev(String nev) {
        String t = nev == null ? "" : nev.trim();
        t = t.replaceAll("(?i)\\s*\\+\\s*szigetel[eé]s", "");
        t = t.replaceAll("(?i)\\s*\\+\\s*ásványgyapot", "");
        t = t.replaceAll("(?i)\\s*\\+\\s*asvanygyapot", "");
        t = t.replaceAll("(?i)(,\\s*szigetelt)(?:\\s*,\\s*szigetelt)+", "$1");
        t = t.replaceAll("\\s+,", ",").replaceAll(",\\s*,", ",").replaceAll("\\s{2,}", " ").trim();
        t = t.replaceAll("^,+\\s*", "").replaceAll("\\s*,+$", "").trim();
        String low = t.toLowerCase(Locale.ROOT);
        if (!low.contains("szigetelt") && !low.contains("szigetelés") && !low.contains("szigeteles")) {
            t = t.isEmpty() ? "szigetelt" : t + ", szigetelt";
        }
        return t;
    }

    private void valaszfalKarbantartas(Connection conn) throws SQLException {
        String sql = "SELECT id, kategoria, kod, nev, oszlop_kiosztas_m FROM gipsz_norma";
        List<int[]> azonositok = new ArrayList<>();
        List<String> nevek = new ArrayList<>();
        List<Double> kiosztasok = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                if (!GipszTermekParosito.valaszfal(rs.getString("kategoria"), rs.getString("kod"), rs.getString("nev"))) {
                    continue;
                }
                azonositok.add(new int[]{rs.getInt("id")});
                nevek.add(ures(rs.getString("nev")));
                kiosztasok.add(rs.getDouble("oszlop_kiosztas_m"));
            }
        }
        String frissit = "UPDATE gipsz_norma SET nev=?, oszlop_kiosztas_m=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(frissit)) {
            for (int i = 0; i < azonositok.size(); i++) {
                String nev = nevek.get(i);
                String ujNev = szigeteltNev(nev);
                double kiosztas = kiosztasok.get(i);
                double ujKiosztas = Math.abs(kiosztas - 0.60d) < 0.011d ? 0.625d : kiosztas;
                if (ujNev.equals(nev) && Math.abs(ujKiosztas - kiosztas) < 1e-9) {
                    continue;
                }
                ps.setString(1, ujNev);
                ps.setDouble(2, ujKiosztas);
                ps.setInt(3, azonositok.get(i)[0]);
                ps.executeUpdate();
            }
        }
    }

    private static String kodKulcs(String kod) {
        return kod == null ? "" : kod.trim().toLowerCase(Locale.ROOT);
    }

    private static List<GipszNorma> alapNormak() {
        List<GipszNorma> lista = new ArrayList<>();
        GipszNormaAnyag gyapot = anyag("GYAPOT", "m2", 1);
        hozzaad(lista, "Előtétfal", "EF-RAG", "Előtétfal, ragasztott, 1 réteg", "m2", 0.40, 0.08, 1, true, 1, 1, 0);
        hozzaad(lista, "Előtétfal", "EF-CD-11", "CD vázas előtétfal, 1 réteg", "m2", 0.55, 0.08, 1, true, 1, 1, 0.60);
        hozzaad(lista, "Előtétfal", "EF-CD-22", "CD vázas előtétfal, 2 réteg", "m2", 0.85, 0.08, 1, true, 1, 2, 0.60);
        hozzaad(lista, "Előtétfal", "EF-CW-11", "CW vázas előtétfal, 1 réteg", "m2", 0.58, 0.08, 1, true, 1, 1, 0.60);
        hozzaad(lista, "Előtétfal", "EF-CW-22", "CW vázas előtétfal, 2 réteg", "m2", 0.88, 0.08, 1, true, 1, 2, 0.60);
        hozzaad(lista, "Előtétfal", "EF-SZ-11", "Szigetelt előtétfal, 1 réteg + ásványgyapot", "m2", 0.70, 0.08, 1, true, 1, 1, 0.60, gyapot);
        hozzaad(lista, "Előtétfal", "EF-SZ-22", "Szigetelt előtétfal, 2 réteg + ásványgyapot", "m2", 0.98, 0.08, 1, true, 1, 2, 0.60, gyapot);
        hozzaad(lista, "Előtétfal", "EF-HG", "Független előtétfal, hanggátló, 2 réteg + ásványgyapot", "m2", 1.05, 0.08, 1, true, 1, 2, 0.60, gyapot);
        hozzaad(lista, "Előtétfal", "EF-IMP", "Impregnált előtétfal, 1 réteg", "m2", 0.62, 0.10, 1, true, 1, 1, 0.60);
        hozzaad(lista, "Előtétfal", "EF-11", "Előtétfal, vázas, 1 réteg", "m2", 0.55, 0.08, 1, true, 1, 1, 0.60);
        hozzaad(lista, "Előtétfal", "EF-22", "Előtétfal, vázas, 2 réteg", "m2", 0.85, 0.08, 1, true, 1, 2, 0.60);

        GipszNormaAnyag gyors = anyag("GYORSFUGGESZTO", "db", 3);
        GipszNormaAnyag direkt = anyag("DIREKTFUGGESZTO", "db", 3);
        GipszNormaAnyag palca = anyag("PALCA", "db", 3);
        GipszNormaAnyag facsavar = anyag("FACSAVAR", "db", 6);
        GipszNormaAnyag acelek = anyag("ACELEK", "db", 3);
        hozzaad(lista, "Álmennyezet, szimpla váz, fafödém", "AM-FA-S1",
                "Új fafödém, gyorsfüggesztő, szimpla váz, 1 réteg", "m2", 0.65, 0.08, 1, true, 1, 1, 0.40, gyors, facsavar);
        hozzaad(lista, "Álmennyezet, szimpla váz, stukatúr", "AM-ST-S1",
                "Stukatúr födém, direktfüggesztő, facsavar, szimpla váz, 1 réteg", "m2", 0.85, 0.08, 1, true, 1, 1, 0.40, direkt, facsavar);
        hozzaad(lista, "Álmennyezet, szimpla váz, beton", "AM-BE-S1",
                "Betonfödém, acélék és direktfüggesztő, szimpla váz, 1 réteg", "m2", 0.95, 0.08, 1, true, 1, 1, 0.40, direkt, acelek);
        hozzaad(lista, "Álmennyezet, szimpla váz, fafödém", "AM-FA-S2",
                "Új fafödém, gyorsfüggesztő, szimpla váz, 2 réteg", "m2", 0.95, 0.08, 1, true, 1, 2, 0.40, gyors, facsavar);
        hozzaad(lista, "Álmennyezet, szimpla váz, stukatúr", "AM-ST-S2",
                "Stukatúr födém, direktfüggesztő, facsavar, szimpla váz, 2 réteg", "m2", 1.15, 0.08, 1, true, 1, 2, 0.40, direkt, facsavar);
        hozzaad(lista, "Álmennyezet, szimpla váz, beton", "AM-BE-S2",
                "Betonfödém, acélék és direktfüggesztő, szimpla váz, 2 réteg", "m2", 1.25, 0.08, 1, true, 1, 2, 0.40, direkt, acelek);
        hozzaad(lista, "Álmennyezet, dupla váz, fafödém", "AM-FA-D1",
                "Új fafödém, pálcás függesztő, dupla váz, 1 réteg", "m2", 0.90, 0.08, 1, true, 1, 1, 0.40, palca, facsavar);
        hozzaad(lista, "Álmennyezet, dupla váz, stukatúr", "AM-ST-D1",
                "Stukatúr födém, pálcás függesztő, facsavar, dupla váz, 1 réteg", "m2", 1.10, 0.08, 1, true, 1, 1, 0.40, palca, facsavar);
        hozzaad(lista, "Álmennyezet, dupla váz, beton", "AM-BE-D1",
                "Betonfödém, acélék és pálcás függesztő, dupla váz, 1 réteg", "m2", 1.25, 0.08, 1, true, 1, 1, 0.40, palca, acelek);
        hozzaad(lista, "Álmennyezet, dupla váz, fafödém", "AM-FA-D2",
                "Új fafödém, pálcás függesztő, dupla váz, 2 réteg", "m2", 1.20, 0.08, 1, true, 1, 2, 0.40, palca, facsavar);
        hozzaad(lista, "Álmennyezet, dupla váz, stukatúr", "AM-ST-D2",
                "Stukatúr födém, pálcás függesztő, facsavar, dupla váz, 2 réteg", "m2", 1.40, 0.08, 1, true, 1, 2, 0.40, palca, facsavar);
        hozzaad(lista, "Álmennyezet, dupla váz, beton", "AM-BE-D2",
                "Betonfödém, acélék és pálcás függesztő, dupla váz, 2 réteg", "m2", 1.55, 0.08, 1, true, 1, 2, 0.40, palca, acelek);
        hozzaad(lista, "Álmennyezet, egyéb", "AM-TUZ", "Tűzgátló álmennyezet, 2 réteg", "m2", 1.20, 0.08, 1, true, 1, 2, 0.40);
        hozzaad(lista, "Álmennyezet, egyéb", "AM-AK", "Perforált akusztikus álmennyezet, 1 réteg", "m2", 0.95, 0.08, 1, true, 1, 1, 0.40,
                anyag("AKUSZTIKUS", "m2", 1));
        hozzaad(lista, "Álmennyezet, egyéb", "AM-K", "Kazettás álmennyezet 60×60", "m2", 0.55, 0.08, 1, true, 0, 0, 0,
                anyag("KAZETTA", "m2", 1), anyag("FOTARTO", "fm", 0.80), anyag("KERESZTTARTO", "fm", 1.60));
        hozzaad(lista, "Álmennyezet, egyéb", "AM-DOBOZ", "Mennyezeti doboz / sziget, 1 réteg", "m2", 1.10, 0.08, 1, true, 1, 1, 0.40);
        hozzaad(lista, "Álmennyezet, egyéb", "AM-PARK", "Rejtett világítás párkány", "fm", 0.45, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Álmennyezet, egyéb", "AM-DIL", "Mennyezeti dilatáció", "fm", 0.18, 0, 1, false, 0, 0, 0);

        hozzaad(lista, "Tetőtér", "TT-1", "Tetőtér ferde, 1 réteg", "m2", 0.90, 0.10, 1.25, true, 1, 1, 0.40);
        hozzaad(lista, "Tetőtér", "TT-2", "Tetőtér ferde, 2 réteg", "m2", 1.20, 0.10, 1.25, true, 1, 2, 0.40);
        hozzaad(lista, "Tetőtér", "TT-TERD", "Térdfal borítás, 1 réteg", "m2", 0.85, 0.08, 1.10, true, 1, 1, 0.60);
        hozzaad(lista, "Tetőtér", "TT-FOGO", "Fogópár borítás, 1 réteg", "m2", 1.00, 0.10, 1.25, true, 1, 1, 0.40);
        hozzaad(lista, "Tetőtér", "TT-PARA", "Párazáró fólia", "m2", 0.12, 0, 1, false, 0, 0, 0,
                anyag("PARAZARO", "m2", 1.05));

        hozzaad(lista, "Szigetelés", "SZ-URSA-50", "URSA DF39 50 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-URSA-75", "URSA DF39 75 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-URSA-100", "URSA DF39 100 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-URSA-120", "URSA DF39 120 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-URSA-150", "URSA DF39 150 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-RW-50", "Rockwool Multirock 50 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-RW-75", "Rockwool Multirock 75 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-RW-100", "Rockwool Multirock 100 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-RW-120", "Rockwool Multirock 120 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Szigetelés", "SZ-RW-150", "Rockwool Multirock 150 mm", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));

        hozzaad(lista, "Akna", "AK-1", "Aknafal, 1 réteg", "m2", 0.80, 0.08, 1, true, 1, 1, 0.40);
        hozzaad(lista, "Akna", "AK-2", "Aknafal, 2 réteg", "m2", 1.15, 0.08, 1, true, 1, 2, 0.40);
        hozzaad(lista, "Akna", "ST-DOBOZ", "Strang / csődoboz, 1 réteg", "m2", 1.20, 0.08, 1, true, 1, 1, 0.40);
        hozzaad(lista, "Akna", "PIL-TAK", "Pillér takarás", "m2", 1.10, 0.08, 1, true, 1, 1, 0);
        hozzaad(lista, "Akna", "GER-TAK", "Gerenda takarás", "fm", 0.55, 0, 1, false, 0, 0, 0);

        hozzaad(lista, "Felületképzés", "Q1", "Hézagolás Q1", "m2", 0.12, 0, 1, false, 0, 0, 0,
                anyag("GLETT", "kg", 0.3));
        hozzaad(lista, "Felületképzés", "Q2", "Glettelés Q2", "m2", 0.18, 0, 1, false, 0, 0, 0,
                anyag("GLETT", "kg", 0.4));
        hozzaad(lista, "Felületképzés", "Q3", "Q3 glett", "m2", 0.25, 0, 1, false, 0, 0, 0,
                anyag("GLETT", "kg", 0.8));
        hozzaad(lista, "Felületképzés", "Q4", "Q4 glett", "m2", 0.45, 0, 1, false, 0, 0, 0,
                anyag("GLETT", "kg", 1.4));
        hozzaad(lista, "Felületképzés", "TELJES", "Teljes felületi glett", "m2", 0.35, 0, 1, false, 0, 0, 0,
                anyag("GLETT", "kg", 1.0));
        hozzaad(lista, "Felületképzés", "CSIZ", "Csiszolás", "m2", 0.10, 0, 1, false, 0, 0, 0);

        hozzaad(lista, "Nyílás és élképzés", "KAVA", "Káva képzés", "fm", 0.35, 0.08, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "KAVA-1", "Káva, egy oldal", "fm", 0.28, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "KAVA-2", "Káva, két oldal", "fm", 0.45, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "KAVA-AJ", "Ajtókáva", "fm", 0.40, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "KAVA-AB", "Ablakkáva", "fm", 0.38, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "ELV", "Élvédő", "fm", 0.12, 0, 1, false, 0, 0, 0,
                anyag("ELVEDO", "fm", 1));
        hozzaad(lista, "Nyílás és élképzés", "ELV-IV", "Íves élvédő", "fm", 0.28, 0, 1.40, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "ARNY", "Árnyékfuga", "fm", 0.16, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "HOLK", "Holker / negatív él", "fm", 0.14, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "DIL", "Dilatáció / árnyékfuga", "fm", 0.15, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "ATH", "Ajtó áthidaló", "db", 0.40, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "KIV", "Szerelvénykivágás", "db", 0.15, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Nyílás és élképzés", "REV", "Revíziós ajtó beépítés", "db", 0.50, 0, 1, false, 0, 0, 0);

        hozzaad(lista, "Szerelvény", "KIV-DUG", "Dugalj kivágás", "db", 0.12, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "KIV-KAP", "Kapcsoló kivágás", "db", 0.12, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "KIV-SPOT", "Spotlámpa kivágás", "db", 0.18, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "KIV-SZELL", "Szellőzőrács kivágás", "db", 0.25, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "MEG-FUG", "Függeszték megerősítés", "db", 0.35, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "TRAV-MOSDÓ", "Mosdó traverz", "db", 0.80, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "INST-WC", "WC / mosdó installációs előtét", "db", 1.60, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "REV20", "Revíziós ajtó 20×20", "db", 0.35, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "REV30", "Revíziós ajtó 30×30", "db", 0.40, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "REV40", "Revíziós ajtó 40×40", "db", 0.45, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "REV50", "Revíziós ajtó 50×50", "db", 0.55, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Szerelvény", "REV60", "Revíziós ajtó 60×60", "db", 0.70, 0, 1, false, 0, 0, 0);

        hozzaad(lista, "Íves", "IV-FAL", "Íves válaszfal, 1 réteg/oldal, szigetelt", "m2", 1.40, 0.15, 1.40, true, 2, 1, 0.30, gyapot);
        hozzaad(lista, "Íves", "IV-EF", "Íves előtétfal, 1 réteg", "m2", 1.15, 0.15, 1.40, true, 1, 1, 0.30);
        hozzaad(lista, "Íves", "IV-AM", "Íves álmennyezet, 1 réteg", "m2", 1.35, 0.15, 1.40, true, 1, 1, 0.30);

        hozzaad(lista, "Egyéb", "LEP-AL", "Lépcső alatti borítás", "m2", 1.10, 0.10, 1.20, true, 1, 1, 0.40);
        hozzaad(lista, "Egyéb", "SZIG", "Szigetelés utólag", "m2", 0.20, 0.05, 1, false, 0, 0, 0,
                anyag("GYAPOT", "m2", 1));
        hozzaad(lista, "Egyéb", "BONT", "Gipszkarton bontás", "m2", 0.30, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Egyéb", "BONT-FAL", "Válaszfal bontás", "m2", 0.35, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Egyéb", "BONT-AM", "Álmennyezet bontás", "m2", 0.40, 0, 1, false, 0, 0, 0);
        hozzaad(lista, "Egyéb", "BONT-EF", "Előtétfal bontás", "m2", 0.25, 0, 1, false, 0, 0, 0);

        hozzaad(lista, "Dobozolás", "DOB-2", "Kétoldali dobozolás", "fm", 0.55, 0.05, 1, false, 2, 1, 0.40);
        hozzaad(lista, "Dobozolás", "DOB-3", "Háromoldali dobozolás", "fm", 0.70, 0.05, 1, false, 3, 1, 0.40);
        hozzaad(lista, "Dobozolás", "DOB-4", "Négyoldali dobozolás", "fm", 0.85, 0.05, 1, false, 4, 1, 0.40);
        hozzaad(lista, "Dobozolás", "DOB-WC", "Rejtett WC tartály eldobozolása, 2 réteg", "fm", 1.60, 0.05, 1, false, 2, 2, 0.40);
        hozzaad(lista, "Dobozolás", "DOB-FUG", "Rejtett függönykarnis dobozolásban", "fm", 0.65, 0.05, 1, false, 2, 1, 0);
        hozzaad(lista, "Dobozolás", "DOB-VIL", "Rejtett világítás dobozolásban", "fm", 0.70, 0.05, 1, false, 2, 1, 0);
        hozzaad(lista, "Dobozolás", "DOB-2-VIL", "Kétoldali doboz rejtett világítással", "fm", 0.90, 0.05, 1, false, 2, 1, 0.40);
        hozzaad(lista, "Felár", "FEL-IMP", "Impregnált gipszkarton felár", "m2", 0.05, 0.05, 1, false, 0, 0, 0);
        hozzaad(lista, "Felár", "FEL-TUZ", "Tűzgátló gipszkarton felár", "m2", 0.08, 0.05, 1, false, 0, 0, 0);
        hozzaad(lista, "Álmennyezet, egyéb", "AM-FUG", "Rejtett függönykarnis kialakítása álmennyezetben", "fm", 0.45, 0.05, 1, false, 0, 0, 0);
        hozzaad(lista, "Álmennyezet, egyéb", "AM-VIL", "Rejtett világítás kialakítása álmennyezetben", "fm", 0.50, 0.05, 1, false, 0, 0, 0);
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
                    norma.anyagok.add(masolatAnyag(anyag));
                }
            }
        }
        lista.add(norma);
    }

    private static GipszNormaAnyag masolatAnyag(GipszNormaAnyag forras) {
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.szerep = forras.szerep;
        anyag.nev = forras.nev;
        anyag.egyseg = forras.egyseg;
        anyag.mennyisegPerEgyseg = forras.mennyisegPerEgyseg;
        anyag.egysegar = 0;
        anyag.hulladek = forras.hulladek;
        anyag.termekId = forras.termekId;
        anyag.beszallitoId = forras.beszallitoId;
        return anyag;
    }

    private static GipszNormaAnyag anyag(String szerep, String egyseg, double mennyiseg) {
        GipszNormaAnyag anyag = new GipszNormaAnyag();
        anyag.szerep = szerep;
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

    private static Integer nullableInt(ResultSet rs, String oszlop) throws SQLException {
        int ertek = rs.getInt(oszlop);
        if (rs.wasNull()) {
            return null;
        }
        return ertek;
    }

    private static String nullableString(ResultSet rs, String oszlop) throws SQLException {
        String ertek = rs.getString(oszlop);
        if (ertek == null) {
            return null;
        }
        String t = ertek.trim();
        return t.isEmpty() ? null : t;
    }

    private static void setNullableString(PreparedStatement ps, int index, String ertek) throws SQLException {
        if (ertek == null || ertek.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, ertek);
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer ertek) throws SQLException {
        if (ertek == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, ertek);
        }
    }

    private static String ures(String szoveg) {
        return szoveg == null ? "" : szoveg;
    }

    /** Egyedi tétel anyagbontása JSON-ként a gipsz_felulet.egyedi_anyag_json mezőbe. */
    private static String egyediAnyagJson(GipszFelulet felulet) {
        if (felulet == null || felulet.egyediAnyagTetelek == null || felulet.egyediAnyagTetelek.isEmpty()) {
            return null;
        }
        List<GipszEgyediAnyagTetel> tiszta = new ArrayList<>();
        for (GipszEgyediAnyagTetel tetel : felulet.egyediAnyagTetelek) {
            if (tetel == null) {
                continue;
            }
            String nev = tetel.megnevezes == null ? "" : tetel.megnevezes.trim();
            if (nev.isEmpty() && tetel.mennyisegPerEgyseg == 0 && tetel.egysegar == 0) {
                continue;
            }
            GipszEgyediAnyagTetel masolat = new GipszEgyediAnyagTetel();
            masolat.megnevezes = nev;
            masolat.egyseg = tetel.egyseg == null ? "" : tetel.egyseg.trim();
            masolat.mennyisegPerEgyseg = tetel.mennyisegPerEgyseg;
            masolat.egysegar = tetel.egysegar;
            if (tetel.termekId != null && tetel.termekId > 0) {
                masolat.termekId = tetel.termekId;
                if (tetel.beszallitoId != null && tetel.beszallitoId > 0) {
                    masolat.beszallitoId = tetel.beszallitoId;
                }
            }
            tiszta.add(masolat);
        }
        if (tiszta.isEmpty()) {
            return null;
        }
        try {
            return JSON.writeValueAsString(tiszta);
        } catch (Exception ex) {
            NAPLO.warning("Egyedi anyag JSON írás sikertelen: " + ex.getMessage());
            return null;
        }
    }

    private static List<GipszEgyediAnyagTetel> egyediAnyagOlvas(String json) {
        List<GipszEgyediAnyagTetel> lista = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return lista;
        }
        try {
            List<GipszEgyediAnyagTetel> olvasott = JSON.readValue(json, EGYEDI_ANYAG_TIPUS);
            if (olvasott == null) {
                return lista;
            }
            for (GipszEgyediAnyagTetel tetel : olvasott) {
                if (tetel == null) {
                    continue;
                }
                if (tetel.megnevezes == null) {
                    tetel.megnevezes = "";
                }
                if (tetel.egyseg == null) {
                    tetel.egyseg = "";
                }
                lista.add(tetel);
            }
        } catch (Exception ex) {
            NAPLO.warning("Egyedi anyag JSON olvasás sikertelen: " + ex.getMessage());
        }
        return lista;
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

    private static final class NormaAllapot {
        int id;
        String kod;
        String nev;
        String kategoria;
        int sorrend;
        double ora;
    }

    private static void visszaAutoCommit(Connection conn, boolean auto) {
        try {
            conn.setAutoCommit(auto);
        } catch (SQLException ignore) {
        }
    }

    /**
     * A kalkuláció által olvasott legutóbbi beszállítói nettó ár.
     * Először a megadott (vagy az alap) beszállító legnagyobb azonosítójú sora,
     * ha az üres, akkor a termék legutóbbi pozitív {@code netto_ar} sora.
     */
    public TermekNettoAr lekerTermekNettoAr(int termekId, Integer beszallitoId) {
        if (termekId <= 0) {
            return null;
        }
        try (Connection conn = mysql.getConnection()) {
            return lekerTermekNettoAr(conn, termekId, beszallitoId);
        } catch (SQLException ex) {
            NAPLO.warning("Termék nettó ár olvasás sikertelen: " + ex.getMessage());
            return null;
        }
    }

    /**
     * A megadott megjelenített nettó egységárat a {@code termek_arak} táblába írja,
     * ugyanarra a beszállító-párra, amelyet a kalkuláció legutóbbi árnál olvas.
     * A nagy egység a {@code netto_ar}, a kisebb a {@code netto_ar2}; a másikat az átváltó
     * számolja, a bruttót az áfa. Más terméket és mennyiséget nem módosít.
     *
     * @return true, ha a sor frissült vagy létrejött
     */
    public boolean mentesTermekNettoAr(int termekId, Integer beszallitoId, String megjelenitoEgyseg, double nettoMegjelenitett) {
        if (termekId <= 0 || Double.isNaN(nettoMegjelenitett) || Double.isInfinite(nettoMegjelenitett)) {
            return false;
        }
        try (Connection conn = mysql.getConnection()) {
            TermekNettoAr jelen = lekerTermekNettoAr(conn, termekId, beszallitoId);
            if (jelen == null || jelen.beszallitoId == null || jelen.beszallitoId <= 0) {
                return false;
            }
            boolean fo = jelen.foEgyseg(megjelenitoEgyseg);
            BigDecimal atvalto = jelen.atvalto > 0d
                    ? new BigDecimal(Double.toString(jelen.atvalto)) : BigDecimal.ZERO;
            BigDecimal nettoFo;
            BigDecimal nettoKis;
            if (fo) {
                nettoFo = penz(nettoMegjelenitett);
                nettoKis = atvalto.signum() > 0
                        ? nettoFo.divide(atvalto, 2, RoundingMode.HALF_UP) : nettoFo;
            } else {
                nettoKis = penz(nettoMegjelenitett);
                nettoFo = atvalto.signum() > 0
                        ? nettoKis.multiply(atvalto).setScale(2, RoundingMode.HALF_UP) : nettoKis;
            }
            double afa = afaOlvas(conn);
            BigDecimal bruttoFo = brutto(nettoFo, afa);
            BigDecimal bruttoKis = brutto(nettoKis, afa);
            String frissit = "UPDATE termek_arak SET netto_ar=?, brutto_ar=?, netto_ar2=?, brutto_ar2=? "
                    + "WHERE termekid=? AND besz_id=?";
            int erintett;
            try (PreparedStatement ps = conn.prepareStatement(frissit)) {
                ps.setBigDecimal(1, nettoFo);
                ps.setBigDecimal(2, bruttoFo);
                ps.setBigDecimal(3, nettoKis);
                ps.setBigDecimal(4, bruttoKis);
                ps.setInt(5, termekId);
                ps.setInt(6, jelen.beszallitoId);
                erintett = ps.executeUpdate();
            }
            if (erintett > 0) {
                return true;
            }
            String beszur = "INSERT INTO termek_arak(termekid, besz_id, netto_ar, brutto_ar, netto_ar2, brutto_ar2) "
                    + "VALUES(?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(beszur)) {
                ps.setInt(1, termekId);
                ps.setInt(2, jelen.beszallitoId);
                ps.setBigDecimal(3, nettoFo);
                ps.setBigDecimal(4, bruttoFo);
                ps.setBigDecimal(5, nettoKis);
                ps.setBigDecimal(6, bruttoKis);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException ex) {
            NAPLO.warning("Termék nettó ár mentés sikertelen: " + ex.getMessage());
            return false;
        }
    }

    private TermekNettoAr lekerTermekNettoAr(Connection conn, int termekId, Integer beszallitoId) throws SQLException {
        String egyseg = "";
        String egyseg2 = "";
        double atvalto = 0;
        Integer alap = null;
        String sqlTermek = "SELECT egyseg, egyseg2, atvalto, alap_besz FROM termekek WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sqlTermek)) {
            ps.setInt(1, termekId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                egyseg = ures(rs.getString("egyseg"));
                egyseg2 = ures(rs.getString("egyseg2"));
                atvalto = szamSzoveg(rs.getString("atvalto"), 0);
                alap = egeszId(rs.getString("alap_besz"));
            }
        }
        Integer kert = beszallitoId != null && beszallitoId > 0 ? beszallitoId : alap;
        ArSor sor = null;
        if (kert != null) {
            sor = legutobbiAr(conn, termekId, kert);
            if (sor != null && sor.nettoAr == 0d && sor.nettoAr2 == 0d) {
                sor = null;
            }
        }
        if (sor == null) {
            sor = legutobbiPozitivAr(conn, termekId);
        }
        Integer besz = sor != null && sor.beszallitoId != null ? sor.beszallitoId : kert;
        double netto = sor == null ? 0d : sor.nettoAr;
        double netto2 = sor == null ? 0d : sor.nettoAr2;
        return new TermekNettoAr(termekId, besz, netto, netto2, atvalto, egyseg, egyseg2);
    }

    private static ArSor legutobbiAr(Connection conn, int termekId, int beszallitoId) throws SQLException {
        String sql = "SELECT besz_id, netto_ar, netto_ar2 FROM termek_arak "
                + "WHERE termekid=? AND besz_id=? ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, termekId);
            ps.setInt(2, beszallitoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return arSor(rs);
            }
        }
    }

    private static ArSor legutobbiPozitivAr(Connection conn, int termekId) throws SQLException {
        String sql = "SELECT besz_id, netto_ar, netto_ar2 FROM termek_arak "
                + "WHERE termekid=? AND netto_ar > 0 ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, termekId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return arSor(rs);
            }
        }
    }

    private static ArSor arSor(ResultSet rs) throws SQLException {
        ArSor sor = new ArSor();
        sor.beszallitoId = egeszId(rs.getString("besz_id"));
        sor.nettoAr = rs.getDouble("netto_ar");
        if (rs.wasNull()) {
            sor.nettoAr = 0d;
        }
        sor.nettoAr2 = rs.getDouble("netto_ar2");
        if (rs.wasNull()) {
            sor.nettoAr2 = 0d;
        }
        return sor;
    }

    private static BigDecimal penz(double ertek) {
        return new BigDecimal(Double.toString(ertek)).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal brutto(BigDecimal netto, double afaSzazalek) {
        BigDecimal szazalek = BigDecimal.valueOf(afaSzazalek);
        BigDecimal szorzo = BigDecimal.ONE.add(szazalek.divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP));
        return netto.multiply(szorzo).setScale(2, RoundingMode.HALF_UP);
    }

    private static Integer egeszId(String szoveg) {
        if (szoveg == null) {
            return null;
        }
        String t = szoveg.trim();
        if (t.isEmpty()) {
            return null;
        }
        try {
            int id = Integer.parseInt(t);
            return id > 0 ? Integer.valueOf(id) : null;
        } catch (NumberFormatException ex) {
            double d = szamSzoveg(t, 0);
            int id = (int) d;
            return id > 0 ? Integer.valueOf(id) : null;
        }
    }

    private static String egysegTisztit(String szoveg) {
        if (szoveg == null || szoveg.isBlank()) {
            return "";
        }
        String csupasz = szoveg.replaceAll("(?i)<[^>]+>", "").replace("&nbsp;", " ").trim();
        if (csupasz.equalsIgnoreCase("m2") || csupasz.equalsIgnoreCase("m²")) {
            return "m²";
        }
        return csupasz;
    }

    private static final class ArSor {
        Integer beszallitoId;
        double nettoAr;
        double nettoAr2;
    }

    /**
     * A {@code termek_arak} legutóbbi nettó ára, abban az egységben, ahogyan a kalkuláció olvassa.
     */
    public static final class TermekNettoAr {
        public final int termekId;
        public final Integer beszallitoId;
        public final double nettoAr;
        public final double nettoAr2;
        public final double atvalto;
        public final String egyseg;
        public final String egyseg2;

        TermekNettoAr(int termekId, Integer beszallitoId, double nettoAr, double nettoAr2,
                double atvalto, String egyseg, String egyseg2) {
            this.termekId = termekId;
            this.beszallitoId = beszallitoId;
            this.nettoAr = nettoAr;
            this.nettoAr2 = nettoAr2;
            this.atvalto = atvalto;
            this.egyseg = egyseg == null ? "" : egyseg;
            this.egyseg2 = egyseg2 == null ? "" : egyseg2;
        }

        /** A termék nagy (elsődleges) egysége, nem a kisebbik. */
        public boolean foEgyseg(String megjelenitoEgyseg) {
            String fo = egysegTisztit(egyseg);
            String masodik = egysegTisztit(egyseg2);
            String megj = egysegTisztit(megjelenitoEgyseg);
            return !fo.isEmpty() && fo.equalsIgnoreCase(megj)
                    && (masodik.isEmpty() || !fo.equalsIgnoreCase(masodik));
        }

        /** A sorban látható egységár: nagy egységnél {@code netto_ar}, különben a kisebb. */
        public double megjelenito(String megjelenitoEgyseg) {
            if (foEgyseg(megjelenitoEgyseg) && nettoAr > 0d) {
                return nettoAr;
            }
            if (nettoAr2 > 0d) {
                return nettoAr2;
            }
            if (atvalto > 0d && nettoAr != 0d) {
                return nettoAr / atvalto;
            }
            return nettoAr;
        }
    }

    /** Egy kategória a kategoriak táblából. A fomappa a szülő azonosítója, 0 a gyökér. */
    public static final class KategoriaSor {
        public final int id;
        public final String nev;
        public final int fomappa;

        public KategoriaSor(int id, String nev, int fomappa) {
            this.id = id;
            this.nev = nev == null ? "" : nev;
            this.fomappa = fomappa;
        }

        @Override
        public String toString() {
            return nev;
        }
    }

    public List<KategoriaSor> kategoriak() {
        String sql = "SELECT id, nev, fomappa FROM kategoriak ORDER BY pozicio, nev";
        try (Connection conn = mysql.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            List<KategoriaSor> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new KategoriaSor(rs.getInt("id"), ures(rs.getString("nev")).trim(), rs.getInt("fomappa")));
            }
            return lista;
        } catch (SQLException ex) {
            throw new IllegalStateException("A termékkategóriák olvasása sikertelen: " + ex.getMessage(), ex);
        }
    }

    /** Egy sor a termekek táblából a norma anyagválasztójához. */
    public static final class TermekSor {
        public final int id;
        public final String nev;
        public final String egyseg;
        public final String egyseg2;
        public final double atvalto;
        public final int kategoria;

        public TermekSor(int id, String nev, String egyseg, String egyseg2, double atvalto, int kategoria) {
            this.id = id;
            this.nev = nev == null ? "" : nev;
            this.egyseg = egyseg == null ? "" : egyseg;
            this.egyseg2 = egyseg2 == null ? "" : egyseg2;
            this.atvalto = atvalto;
            this.kategoria = kategoria;
        }

        @Override
        public String toString() {
            return nev + (egyseg.isBlank() ? "" : "  (" + egyseg + ")");
        }
    }

    /** Egy sor a munkak táblából, a general kapcsolat nevével. */
    public static final class MunkaSor {
        public final int id;
        public final String nev;
        public final String cim;
        /** 0 ajánlatra vár, 1 elküldve, 2 folyamatban, 3 kifizetetlen, 4 kifizetett. */
        public final int allapot;
        /** A munkak.general értéke. Üres, ha nincs kivitelező. */
        public final String generalId;
        /** A general_kivitelezok.nev. Üres, ha a kapcsolat nincs kitöltve. */
        public final String generalNev;

        public MunkaSor(int id, String nev, String cim, int allapot, String generalId, String generalNev) {
            this.id = id;
            this.nev = nev == null ? "" : nev;
            this.cim = cim == null ? "" : cim;
            this.allapot = allapot;
            this.generalId = generalId == null ? "" : generalId;
            this.generalNev = generalNev == null ? "" : generalNev;
        }

        public String felirat() {
            String bal = nev.trim();
            String jobb = cim.trim();
            if (bal.isEmpty()) {
                return "#" + id + (jobb.isEmpty() ? "" : "  " + jobb);
            }
            if (jobb.isEmpty()) {
                return "#" + id + "  " + bal;
            }
            return "#" + id + "  " + bal + " — " + jobb;
        }
    }
}
