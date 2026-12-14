package EpuletTervezo;

import FoSzal.KezeloFelulet;
import RajzKezeles.Tervezo;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * A Kalkuláció menü belépése. Statikus fájlt ad az {@code epulet-tervezo/dist} mappából,
 * a modellt a nyitott rajzhoz menti. Árat nem számol.
 *
 * <p>A böngésző ugyanerről a portról éri el a modellt:
 * {@code GET /api/model} a JSON, {@code PUT} vagy {@code POST /api/model} a mentés.
 * {@code GET /api/hatter} a megnyitott rajz kalibrált háttere, {@code GET /api/hatter-kep} a raszter.
 * Rajz nélkül a modell a memóriában marad.
 */
public final class EpuletTervezoKapu {

    public static final String RAJZ_KELL = "Előbb nyiss egy rajzot a mentéshez.";
    public static final String NINCS_FELULET = "Az épülettervező felülete még nincs felépítve (epulet-tervezo/dist). "
            + "A modell mentése és a mennyiség beolvasása ettől függetlenül működik.";
    public static final String NINCS_MODELL = "Nincs mentett épületmodell ehhez a rajzhoz.";

    private static final String URES = "{\"schemaVersion\":1,\"walls\":[],\"routes\":[],\"devices\":[]}";
    private static final Object ALLAPOT = new Object();
    private static final AtomicBoolean HIANYZO_RAJZ_UZENET = new AtomicBoolean(false);

    private static HttpServer szerver;
    private static int port;
    private static String memoria = URES;
    private static int rajzId;
    private static JDialog dialog;
    private static JTextArea szerkeszto;
    private static JLabel rajzCimke;
    private static KezeloFelulet foAblak;

    private EpuletTervezoKapu() {
    }

    public static void megnyit(KezeloFelulet fo) {
        foAblak = fo;
        RajzValasztas rajz = kivalasztottRajz(fo, true);
        String betoltott = null;
        String dbHiba = null;
        if (rajz.id > 0 && fo != null && fo.mysql != null) {
            try {
                betoltott = new EpuletModellTarolo(fo.mysql).betolt(rajz.id);
            } catch (RuntimeException ex) {
                dbHiba = ex.getMessage();
            }
        }
        synchronized (ALLAPOT) {
            if (rajz.id > 0) {
                if (betoltott != null && !betoltott.isBlank()) {
                    memoria = betoltott;
                } else if (rajzId > 0 && rajzId != rajz.id) {
                    memoria = URES;
                }
                rajzId = rajz.id;
                HIANYZO_RAJZ_UZENET.set(false);
            }
        }
        int cimPort = szerverIndit();
        ablak(fo, rajz, aktualisModell());
        bongeszo(fo, cimPort);
        if (!vanFelulet()) {
            JOptionPane.showMessageDialog(fo, NINCS_FELULET, "Épülettervező", JOptionPane.INFORMATION_MESSAGE);
        }
        if (dbHiba != null && !dbHiba.isBlank()) {
            JOptionPane.showMessageDialog(fo, dbHiba, "Épülettervező", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** A tervező munkamenetének rajza. 0, ha nincs rajz, amihez az épületmodell tartozik. */
    public static int nyitottRajzId() {
        synchronized (ALLAPOT) {
            return rajzId;
        }
    }

    /** A rajzhoz tartozó, még csak memóriában lévő modell. Más rajzra null. */
    public static String memoriaHa(int rajz) {
        synchronized (ALLAPOT) {
            if (rajz > 0 && rajz == rajzId && memoria != null && !memoria.isBlank()) {
                return memoria;
            }
            return null;
        }
    }

    private static String aktualisModell() {
        synchronized (ALLAPOT) {
            return memoria == null || memoria.isBlank() ? URES : memoria;
        }
    }

    private static int aktualisRajz() {
        synchronized (ALLAPOT) {
            return rajzId;
        }
    }

    private static void allapot(int rajz, String json) {
        synchronized (ALLAPOT) {
            rajzId = rajz;
            memoria = json;
        }
    }

    private static int szerverIndit() {
        synchronized (ALLAPOT) {
            if (szerver != null) {
                return port;
            }
            try {
                HttpServer inditott = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
                inditott.createContext("/", EpuletTervezoKapu::keres);
                inditott.setExecutor(Executors.newCachedThreadPool(r -> {
                    Thread szal = new Thread(r, "epulet-tervezo-http");
                    szal.setDaemon(true);
                    return szal;
                }));
                inditott.start();
                szerver = inditott;
                port = inditott.getAddress().getPort();
                return port;
            } catch (IOException ex) {
                throw new IllegalStateException("Az épülettervező helyi kiszolgálója nem indult el.", ex);
            }
        }
    }

    private static void keres(HttpExchange csere) {
        try {
            String ut = csere.getRequestURI() == null ? "/" : csere.getRequestURI().getPath();
            if (ut != null && ut.startsWith("/api/")) {
                api(csere, ut);
            } else {
                statikus(csere, ut == null ? "/" : ut);
            }
        } catch (Exception ex) {
            try {
                valasz(csere, 500, "text/plain; charset=utf-8", "Hiba".getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignore) {
                csere.close();
            }
        }
    }

    private static void api(HttpExchange csere, String ut) throws IOException {
        String modszer = csere.getRequestMethod() == null ? "GET" : csere.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(modszer)) {
            valasz(csere, 204, "text/plain", new byte[0]);
            return;
        }
        if ("/api/hatter".equals(ut)) {
            hatter(csere, modszer);
            return;
        }
        if ("/api/hatter-kep".equals(ut)) {
            hatterKep(csere, modszer);
            return;
        }
        if (!"/api/model".equals(ut)) {
            valasz(csere, 404, "application/json; charset=utf-8",
                    "{\"ok\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if ("GET".equals(modszer)) {
            byte[] test = aktualisModell().getBytes(StandardCharsets.UTF_8);
            csere.getResponseHeaders().set("X-Rajz-Id", Integer.toString(aktualisRajz()));
            valasz(csere, 200, "application/json; charset=utf-8", test);
            return;
        }
        if (!"PUT".equals(modszer) && !"POST".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"ok\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String test;
        try {
            test = olvas(csere);
            EpuletMennyiseg.ellenoriz(test);
        } catch (IllegalArgumentException ex) {
            String uzenet = ex.getMessage() == null ? "A modell JSON nem olvasható." : ex.getMessage();
            valasz(csere, 400, "application/json; charset=utf-8",
                    ("{\"ok\":false,\"message\":\"" + jsonSzoveg(uzenet) + "\"}").getBytes(StandardCharsets.UTF_8));
            return;
        }
        int rajz = aktualisRajz();
        frissitSzerkeszto(test);
        if (rajz <= 0) {
            synchronized (ALLAPOT) {
                memoria = test;
            }
            hianyzoRajzUzenet();
            valasz(csere, 200, "application/json; charset=utf-8",
                    ("{\"ok\":false,\"saved\":false,\"message\":\"" + jsonSzoveg(RAJZ_KELL) + "\"}")
                            .getBytes(StandardCharsets.UTF_8));
            return;
        }
        try {
            mentes(rajz, test);
            valasz(csere, 200, "application/json; charset=utf-8",
                    ("{\"ok\":true,\"saved\":true,\"rajzId\":" + rajz + "}").getBytes(StandardCharsets.UTF_8));
        } catch (RuntimeException ex) {
            String uzenet = ex.getMessage() == null ? "A mentés nem sikerült." : ex.getMessage();
            valasz(csere, 500, "application/json; charset=utf-8",
                    ("{\"ok\":false,\"saved\":false,\"message\":\"" + jsonSzoveg(uzenet) + "\"}")
                            .getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void hatter(HttpExchange csere, String modszer) throws IOException {
        if (!"GET".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"vanHatter\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        EpuletHatter.Allapot allapot = hatterAllapot();
        csere.getResponseHeaders().set("Cache-Control", "no-store");
        valasz(csere, 200, "application/json; charset=utf-8", allapot.json().getBytes(StandardCharsets.UTF_8));
    }

    private static void hatterKep(HttpExchange csere, String modszer) throws IOException {
        if (!"GET".equals(modszer) && !"HEAD".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"vanHatter\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] png = EpuletHatter.png(hatterAllapot());
        if (png == null) {
            valasz(csere, 404, "application/json; charset=utf-8",
                    "{\"vanHatter\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        csere.getResponseHeaders().set("Cache-Control", "no-store");
        if ("HEAD".equals(modszer)) {
            valasz(csere, 200, EpuletHatter.CONTENT_TYPE, new byte[0]);
            return;
        }
        valasz(csere, 200, EpuletHatter.CONTENT_TYPE, png);
    }

    private static EpuletHatter.Allapot hatterAllapot() {
        if (SwingUtilities.isEventDispatchThread()) {
            return EpuletHatter.aRajzhoz(foAblak, aktualisRajz());
        }
        EpuletHatter.Allapot[] doboz = new EpuletHatter.Allapot[1];
        try {
            SwingUtilities.invokeAndWait(() -> doboz[0] = EpuletHatter.aRajzhoz(foAblak, aktualisRajz()));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return EpuletHatter.nincs();
        } catch (InvocationTargetException ex) {
            return EpuletHatter.nincs();
        }
        return doboz[0] == null ? EpuletHatter.nincs() : doboz[0];
    }

    private static void mentes(int rajz, String test) {
        KezeloFelulet fo = foAblak;
        if (fo == null || fo.mysql == null) {
            throw new IllegalStateException("Nincs adatbázis-kapcsolat.");
        }
        new EpuletModellTarolo(fo.mysql).ment(rajz, test);
        allapot(rajz, test);
    }

    private static void hianyzoRajzUzenet() {
        if (!HIANYZO_RAJZ_UZENET.compareAndSet(false, true)) {
            return;
        }
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                dialog != null && dialog.isDisplayable() ? dialog : foAblak,
                RAJZ_KELL, "Épülettervező", JOptionPane.INFORMATION_MESSAGE));
    }

    private static void statikus(HttpExchange csere, String ut) throws IOException {
        String modszer = csere.getRequestMethod() == null ? "GET" : csere.getRequestMethod().toUpperCase(Locale.ROOT);
        if (!"GET".equals(modszer) && !"HEAD".equals(modszer)) {
            valasz(csere, 405, "text/plain; charset=utf-8", "Csak GET".getBytes(StandardCharsets.UTF_8));
            return;
        }
        Path gyoker = distKonyvtar();
        String rel = ut;
        while (rel.startsWith("/")) {
            rel = rel.substring(1);
        }
        if (rel.isEmpty()) {
            rel = "index.html";
        }
        Path index = gyoker.resolve("index.html").normalize();
        boolean vanIndex = Files.isRegularFile(index);
        if (rel.contains("..") || rel.indexOf(':') >= 0 || rel.indexOf('\\') >= 0) {
            valasz(csere, 400, "text/plain; charset=utf-8", "Hibás útvonal".getBytes(StandardCharsets.UTF_8));
            return;
        }
        Path cel = gyoker.resolve(rel).normalize();
        if (!cel.startsWith(gyoker)) {
            valasz(csere, 403, "text/plain; charset=utf-8", "Tiltott útvonal".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (!Files.isRegularFile(cel)) {
            int utolsoPont = rel.lastIndexOf('.');
            int utolsoPer = rel.lastIndexOf('/');
            boolean kiterjesztes = utolsoPont > utolsoPer;
            if (vanIndex && !kiterjesztes) {
                cel = index;
            } else if (!vanIndex && ("index.html".equals(rel) || rel.isEmpty())) {
                byte[] helyettes = helyettesLap();
                if ("HEAD".equals(modszer)) {
                    valasz(csere, 200, "text/html; charset=utf-8", new byte[0]);
                } else {
                    valasz(csere, 200, "text/html; charset=utf-8", helyettes);
                }
                return;
            } else {
                valasz(csere, 404, "text/plain; charset=utf-8", "Nincs ilyen fájl".getBytes(StandardCharsets.UTF_8));
                return;
            }
        }
        String mime = mime(cel.getFileName().toString());
        if ("HEAD".equals(modszer)) {
            csere.getResponseHeaders().set("Content-Type", mime);
            csere.sendResponseHeaders(200, -1);
            csere.close();
            return;
        }
        byte[] adat = Files.readAllBytes(cel);
        valasz(csere, 200, mime, adat);
    }

    private static byte[] helyettesLap() {
        String html = "<!DOCTYPE html><html lang=\"hu\"><meta charset=\"utf-8\"><title>Épülettervező</title>"
                + "<p>Az épülettervező felülete még nincs felépítve (epulet-tervezo/dist).</p></html>";
        return html.getBytes(StandardCharsets.UTF_8);
    }

    private static boolean vanFelulet() {
        return Files.isRegularFile(distKonyvtar().resolve("index.html"));
    }

    static Path distKonyvtar() {
        List<Path> jeloltek = new ArrayList<>();
        jeloltek.add(Path.of(System.getProperty("user.dir", "."), "epulet-tervezo", "dist"));
        try {
            URI helyUri = EpuletTervezoKapu.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path hely = Path.of(helyUri);
            Path szulo = hely.getParent();
            if ("classes".equalsIgnoreCase(String.valueOf(hely.getFileName())) && hely.getParent() != null
                    && hely.getParent().getParent() != null) {
                jeloltek.add(hely.getParent().getParent().resolve("epulet-tervezo").resolve("dist"));
            }
            if (szulo != null) {
                jeloltek.add(szulo.resolve("epulet-tervezo").resolve("dist"));
            }
        } catch (Exception ignore) {
        }
        for (Path jelolt : jeloltek) {
            Path norm = jelolt.toAbsolutePath().normalize();
            if (Files.isRegularFile(norm.resolve("index.html"))) {
                return norm;
            }
        }
        return jeloltek.get(0).toAbsolutePath().normalize();
    }

    private static void valasz(HttpExchange csere, int status, String mime, byte[] test) throws IOException {
        csere.getResponseHeaders().set("Content-Type", mime);
        csere.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        csere.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, PUT, POST, OPTIONS");
        csere.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if (test == null || test.length == 0) {
            csere.sendResponseHeaders(status, -1);
            csere.close();
            return;
        }
        csere.sendResponseHeaders(status, test.length);
        try (OutputStream ki = csere.getResponseBody()) {
            ki.write(test);
        }
    }

    private static String olvas(HttpExchange csere) throws IOException {
        try (InputStream be = csere.getRequestBody()) {
            byte[] adat = be.readNBytes(5_000_001);
            if (adat.length > 5_000_000) {
                throw new IllegalArgumentException("A modell túl nagy.");
            }
            return new String(adat, StandardCharsets.UTF_8);
        }
    }

    private static String jsonSzoveg(String szoveg) {
        return szoveg.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String mime(String nev) {
        String n = nev.toLowerCase(Locale.ROOT);
        if (n.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (n.endsWith(".js") || n.endsWith(".mjs")) {
            return "text/javascript; charset=utf-8";
        }
        if (n.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (n.endsWith(".json") || n.endsWith(".map")) {
            return "application/json";
        }
        if (n.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (n.endsWith(".webp")) {
            return "image/webp";
        }
        if (n.endsWith(".ico")) {
            return "image/x-icon";
        }
        if (n.endsWith(".woff2")) {
            return "font/woff2";
        }
        if (n.endsWith(".woff")) {
            return "font/woff";
        }
        if (n.endsWith(".ttf")) {
            return "font/ttf";
        }
        if (n.endsWith(".wasm")) {
            return "application/wasm";
        }
        return "application/octet-stream";
    }

    private static void bongeszo(Component szulo, int cimPort) {
        String cim = "http://localhost:" + cimPort + "/";
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(cim));
                return;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(szulo, "A böngésző nem nyílt meg. Cím: " + cim,
                    "Épülettervező", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(szulo, "A böngésző nem nyitható. Cím: " + cim,
                "Épülettervező", JOptionPane.INFORMATION_MESSAGE);
    }

    private static void ablak(KezeloFelulet fo, RajzValasztas rajz, String modell) {
        if (dialog != null && dialog.isDisplayable()) {
            rajzCimke.setText(rajzFelirat(rajz));
            szerkeszto.setText(modell);
            szerkeszto.setCaretPosition(0);
            dialog.toFront();
            return;
        }
        JDialog ablak = new JDialog(fo, "Épülettervező", false);
        ablak.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JLabel cimke = new JLabel(rajzFelirat(rajz));
        cimke.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 4, 8));
        JTextArea terulet = new JTextArea(modell);
        terulet.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        terulet.setLineWrap(true);
        terulet.setWrapStyleWord(false);
        JScrollPane gorgeto = new JScrollPane(terulet);
        JPanel gombok = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton mentes = new JButton("Mentés");
        mentes.addActionListener(e -> mentesGomb(fo, terulet));
        JButton bongeszo = new JButton("Megnyitás böngészőben");
        bongeszo.addActionListener(e -> {
            int cimPort = szerverIndit();
            bongeszo(ablak, cimPort);
            if (!vanFelulet()) {
                JOptionPane.showMessageDialog(ablak, NINCS_FELULET, "Épülettervező", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        gombok.add(mentes);
        gombok.add(bongeszo);
        JPanel keret = new JPanel(new BorderLayout());
        keret.add(cimke, BorderLayout.NORTH);
        keret.add(gorgeto, BorderLayout.CENTER);
        keret.add(gombok, BorderLayout.SOUTH);
        ablak.setContentPane(keret);
        ablak.setSize(new Dimension(720, 480));
        ablak.setLocationRelativeTo(fo);
        dialog = ablak;
        szerkeszto = terulet;
        rajzCimke = cimke;
        ablak.setVisible(true);
    }

    private static String rajzFelirat(RajzValasztas rajz) {
        if (rajz == null || rajz.id <= 0) {
            return "Nincs nyitott rajz. A modell a memóriában marad.";
        }
        String nev = rajz.nev == null || rajz.nev.isBlank() ? "Rajz" : rajz.nev;
        return "Rajz: " + nev + " (#" + rajz.id + ")";
    }

    private static void mentesGomb(KezeloFelulet fo, JTextArea terulet) {
        String test = terulet.getText();
        try {
            EpuletMennyiseg.ellenoriz(test);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Épülettervező", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int rajz = aktualisRajz();
        if (rajz <= 0) {
            RajzValasztas uj = kivalasztottRajz(fo, true);
            rajz = uj.id;
        }
        if (rajz <= 0) {
            synchronized (ALLAPOT) {
                memoria = test;
            }
            JOptionPane.showMessageDialog(dialog, RAJZ_KELL, "Épülettervező", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            mentes(rajz, test);
            HIANYZO_RAJZ_UZENET.set(false);
            if (rajzCimke != null) {
                rajzCimke.setText("Rajz #" + rajz + " — mentve");
            }
            JOptionPane.showMessageDialog(dialog, "Az épületmodell mentve.", "Épülettervező", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Épülettervező", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static void frissitSzerkeszto(String test) {
        SwingUtilities.invokeLater(() -> {
            if (szerkeszto != null && dialog != null && dialog.isDisplayable()) {
                szerkeszto.setText(test);
                szerkeszto.setCaretPosition(0);
            }
        });
    }

    private static RajzValasztas kivalasztottRajz(KezeloFelulet fo, boolean kerdez) {
        if (fo == null) {
            return new RajzValasztas(0, "");
        }
        Tervezo kijelolt = kijeloltTervezo(fo);
        if (kijelolt != null && kijelolt.rajzAzonosito() > 0) {
            return new RajzValasztas(kijelolt.rajzAzonosito(), kijelolt.rajzMegjelenitoNev());
        }
        Map<Integer, Tervezo> nyitott = new LinkedHashMap<>();
        for (Tervezo tervezo : Tervezo.nyitottTervezok(fo)) {
            if (tervezo == null) {
                continue;
            }
            int id = tervezo.rajzAzonosito();
            if (id > 0) {
                nyitott.putIfAbsent(id, tervezo);
            }
        }
        if (nyitott.isEmpty()) {
            return new RajzValasztas(0, "");
        }
        if (nyitott.size() == 1) {
            Tervezo egy = nyitott.values().iterator().next();
            return new RajzValasztas(egy.rajzAzonosito(), egy.rajzMegjelenitoNev());
        }
        if (!kerdez) {
            return new RajzValasztas(0, "");
        }
        Tervezo[] tomb = nyitott.values().toArray(new Tervezo[0]);
        String[] nevek = new String[tomb.length];
        for (int i = 0; i < tomb.length; i++) {
            nevek[i] = tomb[i].rajzMegjelenitoNev();
        }
        Object valasz = JOptionPane.showInputDialog(fo, "Melyik nyitott rajzhoz tartozik az épületmodell?",
                "Épülettervező", JOptionPane.QUESTION_MESSAGE, null, nevek, nevek[0]);
        if (!(valasz instanceof String nev)) {
            return new RajzValasztas(0, "");
        }
        for (int i = 0; i < nevek.length; i++) {
            if (nevek[i].equals(nev)) {
                return new RajzValasztas(tomb[i].rajzAzonosito(), nevek[i]);
            }
        }
        return new RajzValasztas(0, "");
    }

    private static Tervezo kijeloltTervezo(KezeloFelulet fo) {
        if (KezeloFelulet.ValtoAblak != null) {
            Component c = KezeloFelulet.ValtoAblak.getSelectedComponent();
            if (c instanceof Tervezo tervezo && tervezo.rajzAzonosito() > 0) {
                return tervezo;
            }
        }
        if (fo.TartalomTerulet != null) {
            JInternalFrame keret = fo.TartalomTerulet.getSelectedFrame();
            if (keret instanceof Tervezo tervezo && tervezo.rajzAzonosito() > 0) {
                return tervezo;
            }
        }
        return null;
    }

    private static final class RajzValasztas {
        final int id;
        final String nev;

        RajzValasztas(int id, String nev) {
            this.id = id;
            this.nev = nev == null ? "" : nev;
        }
    }
}
