package FoSzal;

import java.awt.Font;
import java.awt.Frame;
import java.io.File;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;

/**
 * Indulás előtti ellenőrzés. A főablak előtt fut, és csak hiba esetén szól.
 * A gipszkarton táblák, a OneDrive és a dokumentumok.vallalat későbbi funkciók, nem indulási akadályok.
 * Az adatbázis adatai a {@link Mysql} osztályban vannak, külön beállítófájl nincs.
 */
public final class InditasEllenorzes {

    /** Egyezik a pom.xml {@code maven.compiler.release} értékével. */
    static final int KOTELEZO_JAVA = 26;

    private InditasEllenorzes() {
    }

    /**
     * @return false, ha a Java túl régi vagy az adatbázis nem érhető el, és a főablakot nem szabad megnyitni
     */
    public static boolean ellenoriz() {
        return ellenoriz(null);
    }

    /**
     * @param hibaAblakElott a hibaablak előtt fut (például a betöltő bezárása), ha van akadály
     * @return false, ha a Java túl régi vagy az adatbázis nem érhető el, és a főablakot nem szabad megnyitni
     */
    public static boolean ellenoriz(Runnable hibaAblakElott) {
        List<String> hibak = new ArrayList<>();
        boolean javaJo = javaMegfelel(hibak);
        boolean adatbazisJo = adatbazis(hibak);
        naplo(hibak);
        if (hibak.isEmpty()) {
            return true;
        }
        if (hibaAblakElott != null) {
            try {
                hibaAblakElott.run();
            } catch (Throwable ignored) {
                // A hibaablak akkor is megnyíljon, ha a betöltő bezárása nem sikerült.
            }
        }
        boolean megall = !javaJo || !adatbazisJo;
        ablak(hibak, megall, javaJo, adatbazisJo);
        return !megall;
    }

    /**
     * A Hikari pool nem jött létre. Egy hibablak, utána a hívó lép ki az indulásból.
     */
    public static void poolSikertelen(Throwable ok) {
        String okSzoveg = rovidOk(ok);
        String uzenet = "Az adatbázis-kapcsolat nem jött létre.\n\n"
                + "Szerver: " + Mysql.DB_HOST + ":" + Mysql.DB_PORT + "\n"
                + "Séma: " + Mysql.DB_SCHEMA + "\n\n"
                + "Ok: " + okSzoveg + "\n\n"
                + "A program nem indul el.";
        System.err.println(uzenet);
        rendbenGomb();
        try {
            JOptionPane.showMessageDialog(null, szovegmezo(uzenet), "Indítási akadály",
                    JOptionPane.ERROR_MESSAGE);
        } catch (Throwable megjelenites) {
            System.err.println("A hibaablak nem nyílt meg.");
        }
    }

    public static void varatlanHiba(Throwable ex) {
        String uzenet = "Váratlan hiba indításkor, a felület nem tudott felállni."
                + "\n\n" + leiras(ex);
        System.err.println(uzenet);
        rendbenGomb();
        try {
            JTextArea area = szovegmezo(uzenet);
            JOptionPane.showMessageDialog(null, area, "Indítási akadály", JOptionPane.ERROR_MESSAGE);
        } catch (Throwable megjelenites) {
            System.err.println("A hibaablak nem nyílt meg.");
        }
        if (!vanLathatoAblak()) {
            System.exit(1);
        }
    }

    private static boolean javaMegfelel(List<String> hibak) {
        int fut = javaFeature();
        if (fut >= KOTELEZO_JAVA) {
            return true;
        }
        String most = fut > 0 ? Integer.toString(fut) : System.getProperty("java.version", "ismeretlen");
        hibak.add("A futó Java túl régi (most: " + most + ", szükséges: " + KOTELEZO_JAVA + ").");
        return false;
    }

    private static int javaFeature() {
        try {
            return Runtime.version().feature();
        } catch (Throwable ignored) {
            String verzio = System.getProperty("java.specification.version", "");
            if (verzio.startsWith("1.")) {
                verzio = verzio.substring(2);
            }
            int pont = verzio.indexOf('.');
            if (pont >= 0) {
                verzio = verzio.substring(0, pont);
            }
            try {
                return Integer.parseInt(verzio.trim());
            } catch (NumberFormatException ex) {
                return -1;
            }
        }
    }

    private static boolean adatbazis(List<String> hibak) {
        int indulaskor = hibak.size();
        try {
            Class.forName(Mysql.DB_DRIVER);
        } catch (Throwable ex) {
            hibak.add("A MySQL illesztőprogram nem tölthető be (" + Mysql.DB_DRIVER + ").");
            return false;
        }
        int elozoTimeout = DriverManager.getLoginTimeout();
        DriverManager.setLoginTimeout(8);
        try (Connection conn = DriverManager.getConnection(
                Mysql.inditasiJdbcUrl() + "&socketTimeout=8000",
                Mysql.DB_USER,
                Mysql.inditasiJelszo());
                Statement st = conn.createStatement()) {
            st.setQueryTimeout(8);
            st.execute("SELECT 1");
            String sema = conn.getCatalog();
            if (sema != null && !sema.isBlank() && !Mysql.DB_SCHEMA.equalsIgnoreCase(sema)) {
                hibak.add("A kapcsolat létrejött, de a „" + Mysql.DB_SCHEMA
                        + "” séma nem nyílt meg a " + Mysql.DB_HOST + " szerveren.");
            }
        } catch (SQLException ex) {
            hibak.add(adatbazisUzenet(ex));
        } catch (Throwable ex) {
            hibak.add("Az adatbázis ellenőrzése nem futott le: " + ex.getClass().getSimpleName() + ".");
        } finally {
            DriverManager.setLoginTimeout(elozoTimeout);
        }
        return hibak.size() == indulaskor;
    }

    private static String adatbazisUzenet(SQLException ex) {
        int kod = sqlKod(ex);
        String szoveg = lancSzoveg(ex);
        String hely = Mysql.DB_HOST + ":" + Mysql.DB_PORT
                + ", séma: " + Mysql.DB_SCHEMA
                + ", felhasználó: " + Mysql.DB_USER;
        if (kod == 1045 || szoveg.contains("access denied")) {
            return "Az adatbázis elutasította a belépést (rossz felhasználó vagy jelszó). " + hely + ".";
        }
        if (kod == 1049 || szoveg.contains("unknown database")) {
            return "Ismeretlen adatbázis: a „" + Mysql.DB_SCHEMA + "” séma nem nyílt meg a "
                    + Mysql.DB_HOST + " szerveren.";
        }
        if (kod == 1044) {
            return "A felhasználónak nincs joga a „" + Mysql.DB_SCHEMA + "” sémához ("
                    + Mysql.DB_USER + ", " + Mysql.DB_HOST + ").";
        }
        if (lancban(ex, SocketTimeoutException.class)
                || szoveg.contains("timed out")
                || szoveg.contains("timeout")) {
            return "Időtúllépés az adatbázis-szerver elérésekor (" + Mysql.DB_HOST + ":" + Mysql.DB_PORT + ").";
        }
        if (lancban(ex, UnknownHostException.class) || szoveg.contains("unknown host")) {
            return "Az adatbázis-szerver címe nem található: " + Mysql.DB_HOST + ".";
        }
        if (lancban(ex, ConnectException.class) || szoveg.contains("connection refused")) {
            return "Az adatbázis-szerver visszautasította a kapcsolatot ("
                    + Mysql.DB_HOST + ":" + Mysql.DB_PORT + ").";
        }
        String ok = legbelsoUzenet(ex);
        if (ok.isEmpty()) {
            return "Az adatbázis nem érhető el. " + hely + ".";
        }
        return "Az adatbázis nem érhető el. " + hely + ". Ok: " + ok;
    }

    private static void naplo(List<String> hibak) {
        File mappa = new File("log");
        try {
            if (mappa.exists() && !mappa.isDirectory()) {
                hibak.add("A napló helye nem mappa, a program nem tud naplózni: " + mappa.getAbsolutePath());
                return;
            }
            if (!mappa.exists() && !mappa.mkdirs()) {
                hibak.add("A napló mappa nem hozható létre: " + mappa.getAbsolutePath());
                return;
            }
            if (!mappa.canWrite()) {
                hibak.add("A napló mappa nem írható: " + mappa.getAbsolutePath());
            }
        } catch (SecurityException ex) {
            hibak.add("A napló mappa nem elérhető: " + mappa.getAbsolutePath());
        }
    }

    private static void ablak(List<String> hibak, boolean megall, boolean javaJo, boolean adatbazisJo) {
        String szoveg = uzenet(hibak, javaJo, adatbazisJo);
        rendbenGomb();
        try {
            JOptionPane.showMessageDialog(null, szovegmezo(szoveg), "Indítási akadály",
                    megall ? JOptionPane.ERROR_MESSAGE : JOptionPane.WARNING_MESSAGE);
        } catch (Throwable ex) {
            System.err.println(szoveg);
        }
    }

    private static String uzenet(List<String> hibak, boolean javaJo, boolean adatbazisJo) {
        StringBuilder sb = new StringBuilder();
        sb.append("A program indításakor ezek az akadályok jelentkeztek:\n\n");
        for (int i = 0; i < hibak.size(); i++) {
            sb.append(i + 1).append(". ").append(hibak.get(i)).append("\n\n");
        }
        if (!javaJo && !adatbazisJo) {
            sb.append("A Java verzió és az adatbázis-kapcsolat miatt a program nem nyílik meg.");
        } else if (!javaJo) {
            sb.append("A Java verzió miatt a program nem nyílik meg.");
        } else if (!adatbazisJo) {
            sb.append("Az adatbázis-kapcsolat miatt a program nem nyílik meg.");
        } else {
            sb.append("A program megnyílik, a hibás rész nélkül.");
        }
        return sb.toString().trim();
    }

    private static void rendbenGomb() {
        UIManager.put("OptionPane.okButtonText", "Rendben");
    }

    private static String rovidOk(Throwable ok) {
        if (ok == null) {
            return "nincs adatbázis-kapcsolat";
        }
        String sajat = tisztit(ok.getMessage());
        if (!sajat.isEmpty()) {
            return sajat;
        }
        String belso = legbelsoUzenet(ok);
        if (!belso.isEmpty()) {
            return belso;
        }
        return ok.getClass().getSimpleName();
    }

    private static JTextArea szovegmezo(String szoveg) {
        JTextArea area = new JTextArea(szoveg);
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        area.setColumns(48);
        return area;
    }

    private static String leiras(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        sb.append(ex.getClass().getSimpleName());
        String uzenet = tisztit(ex.getMessage());
        if (!uzenet.isEmpty()) {
            sb.append(": ").append(uzenet);
        }
        Throwable ok = ex.getCause();
        if (ok != null && ok != ex && ok.getMessage() != null) {
            String okSzoveg = tisztit(ok.getMessage());
            if (!okSzoveg.isEmpty() && !okSzoveg.equals(uzenet)) {
                sb.append("\nOk: ").append(okSzoveg);
            }
        }
        return sb.toString();
    }

    private static String tisztit(String szoveg) {
        if (szoveg == null) {
            return "";
        }
        String tiszta = szoveg.replace(Mysql.DB_JELSZO, "*****");
        tiszta = tiszta.replaceAll("(?i)jdbc:mysql://\\S+", "");
        tiszta = tiszta.replaceAll("[\\r\\n]+", " ").trim();
        if (tiszta.length() > 180) {
            return tiszta.substring(0, 180) + "…";
        }
        return tiszta;
    }

    private static int sqlKod(Throwable ex) {
        Throwable aktualis = ex;
        for (int i = 0; aktualis != null && i < 10; i++) {
            if (aktualis instanceof SQLException sql && sql.getErrorCode() != 0) {
                return sql.getErrorCode();
            }
            Throwable kovetkezo = aktualis.getCause();
            if (kovetkezo == null || kovetkezo == aktualis) {
                break;
            }
            aktualis = kovetkezo;
        }
        return 0;
    }

    private static boolean lancban(Throwable ex, Class<?> tipus) {
        Throwable aktualis = ex;
        for (int i = 0; aktualis != null && i < 10; i++) {
            if (tipus.isInstance(aktualis)) {
                return true;
            }
            Throwable kovetkezo = aktualis.getCause();
            if (kovetkezo == null || kovetkezo == aktualis) {
                break;
            }
            aktualis = kovetkezo;
        }
        return false;
    }

    private static String lancSzoveg(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        Throwable aktualis = ex;
        for (int i = 0; aktualis != null && i < 10; i++) {
            if (aktualis.getMessage() != null) {
                sb.append(aktualis.getMessage()).append('\n');
            }
            Throwable kovetkezo = aktualis.getCause();
            if (kovetkezo == null || kovetkezo == aktualis) {
                break;
            }
            aktualis = kovetkezo;
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private static String legbelsoUzenet(Throwable ex) {
        String utolso = "";
        Throwable aktualis = ex;
        for (int i = 0; aktualis != null && i < 10; i++) {
            if (aktualis.getMessage() != null && !aktualis.getMessage().isBlank()) {
                utolso = aktualis.getMessage();
            }
            Throwable kovetkezo = aktualis.getCause();
            if (kovetkezo == null || kovetkezo == aktualis) {
                break;
            }
            aktualis = kovetkezo;
        }
        return tisztit(utolso);
    }

    private static boolean vanLathatoAblak() {
        for (Frame frame : Frame.getFrames()) {
            if (frame.isVisible() && frame.isDisplayable()) {
                return true;
            }
        }
        return false;
    }
}
