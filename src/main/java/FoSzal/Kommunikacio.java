package FoSzal;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;
import java.io.IOException;
import java.sql.*;
import org.flexdock.docking.DockingManager;

public class Kommunikacio {
    private static final Logger logger = Logger.getLogger(Kommunikacio.class.getName());
    static {
        try {
            FileHandler fh = new FileHandler("log/application.log", 5 * 1024 * 1024, 5, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Hiba történt a logger FileHandler inicializálása közben", e);
        }
    }

    // Referencia a KezeloFelulet példányra, melyben a mysql attribútum elérhető
    private KezeloFelulet FoAblak;
    // Globális változó a legutoljára látott üzenet id-hez
    private static volatile int lastSeenId = 0;

    public Kommunikacio(KezeloFelulet Foablak) {
        this.FoAblak = Foablak;
        try {
            // Az üzenetküldéshez és -fogadásához külön kapcsolatot kérünk a poolból
            // (A pool gondoskodik az újrakapcsolásról, ha szükséges)
            Connection sendConn = FoAblak.mysql.getConnection();
            Connection receiveConn = FoAblak.mysql.getConnection();

            // Indítjuk a fogadó szálat
            Thread receiverThread = new Thread(new MessageReceiver());
            receiverThread.start();

            // Ha a sendConn-et nem szeretnénk tartósan nyitva tartani, akkor is érdemes minden műveletnél új connection-t kérni.
            // Ebben a példában a sendConn-et csak itt példaként szerepeltetjük.
            sendConn.close();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Hiba történt a kapcsolat létrehozása során", e);
        }
    }

    // Üzenetküldő metódus: minden adatbázis műveletnél új connection-t kérünk a poolból
    public void UzenetKuldes(String message) {
        String sender = FoAblak.ValtoAblak.getName();
        String insertSQL = "INSERT INTO uzenetek (kuldo, uzenet) VALUES (?, ?)";
        try (Connection conn = FoAblak.mysql.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
            pstmt.setString(1, sender);
            pstmt.setString(2, message);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Hiba történt az üzenet küldése során.", e);
        }

        // Lock jelzés küldése, hogy a fogadó azonnal értesüljön az új üzenetről
        try (Connection conn = FoAblak.mysql.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT GET_LOCK('chat_lock', 0) AS got_lock")) {
            if (rs.next() && rs.getInt("got_lock") == 1) {
                stmt.executeQuery("SELECT RELEASE_LOCK('chat_lock')");
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Hiba történt a lock kezelés során az üzenetküldésnél.", e);
        }
    }

    // Fogadó szál, amely folyamatosan figyeli az új üzeneteket
    class MessageReceiver implements Runnable {
        @Override
        public void run() {
            while (true) {
                // Lock kezelés: minden alkalommal kérjünk új connection-t
                try (Connection conn = FoAblak.mysql.getConnection();
                     Statement stmt = conn.createStatement();
                     ResultSet rsLock = stmt.executeQuery("SELECT GET_LOCK('chat_lock', 3600) AS got_lock")) {
                    if (rsLock.next() && rsLock.getInt("got_lock") == 1) {
                        try (Statement releaseStmt = conn.createStatement()) {
                            releaseStmt.executeQuery("SELECT RELEASE_LOCK('chat_lock')");
                        }
                    }
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Hiba történt az üzenet fogadás lock kezelésénél.", e);
                }

                // Az új üzenetek lekérdezése: új connection minden lekérdezéshez
                String fetchSQL = "SELECT id, kuldo, uzenet, datum FROM uzenetek WHERE id > ? ORDER BY id ASC LIMIT 2";
                try (Connection conn = FoAblak.mysql.getConnection();
                     PreparedStatement pstmt = conn.prepareStatement(fetchSQL)) {
                    pstmt.setInt(1, lastSeenId);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        while (rs.next()) {
                            int id = rs.getInt("id");
                            String kuldo = rs.getString("kuldo");
                            String uzenet = rs.getString("uzenet");
                            Timestamp ts = rs.getTimestamp("datum");

                            // Csak akkor dolgozzuk fel, ha a küldő nem saját magunk
                            if (!kuldo.equals(FoAblak.ValtoAblak.getName())) {
                                logger.info("[" + ts + "] " + kuldo + ": " + uzenet);

                                if (uzenet.contains("AblakFrissit")) {
                                    FoAblak.Frissites = true;
                                    String[] parts = uzenet.split(";");
                                    if (parts.length == 2) {
                                        FoAblak.AblakFrissit(parts[1]);
                                        logger.info("Called AblakFrissit(String) with: " + parts[1]);
                                    } else if (parts.length == 3) {
                                        try {
                                            int tipus = Funkciok.SzovegSzamma(parts[2]);
                                            FoAblak.AblakFrissit(parts[1], tipus);
                                            logger.info("Called AblakFrissit(String, int) with: " + parts[1] + ", " + tipus);
                                        } catch (NumberFormatException e) {
                                            logger.log(Level.WARNING, "Nem lehet int tipus értéket értelmezni: " + parts[2], e);
                                        }
                                    } else if (parts.length >= 5) {
                                        try {
                                            int tipus = Funkciok.SzovegSzamma(parts[2]);
                                            FoAblak.AblakFrissit(parts[1], tipus, parts[3], parts[4]);
                                            logger.info("Called AblakFrissit(String, int, String, String) with: " 
                                                    + parts[1] + ", " + tipus + ", " + parts[3] + ", " + parts[4]);
                                        } catch (NumberFormatException e) {
                                            logger.log(Level.WARNING, "Nem lehet int tipus értéket értelmezni: " + parts[2], e);
                                        }
                                    }
                                } else if (uzenet.contains("SzoftverFrissit")) {
                                    TorlesBelso ablak = new TorlesBelso(FoAblak, "", 19);
                                    ablak.setVisible(true);
                                    DockingManager.registerDockable(ablak);
                                }
                            }
                            lastSeenId = id;
                        }
                    }
                    // Rövid szünet a következő ciklus előtt
                    Thread.sleep(5000);
                } catch (SQLException | InterruptedException e) {
                    logger.log(Level.SEVERE, "Hiba történt az üzenetek feldolgozása során.", e);
                }
            }
        }
    }

}
