package EpuletTervezo;

import FoSzal.KezeloFelulet;
import FoSzal.Mysql;
import RajzKezeles.Tervezo;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Component;
import java.awt.Desktop;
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
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * A Kalkuláció menü belépése. A React felület a program saját ablakában, a gépre
 * telepített Edge WebView2 motorral jelenik meg. Statikus fájlt ad az
 * {@code epulet-tervezo/dist} mappából, a modellt a nyitott rajzhoz menti. Árat nem számol.
 *
 * <p>A beágyazott nézet ugyanerről a portról éri el a modellt:
 * {@code GET /api/model} a JSON, {@code PUT} vagy {@code POST /api/model} a mentés.
 * {@code GET /api/hatter} a megnyitott rajz kalibrált háttere, {@code GET /api/hatter-kep} a raszter.
 * {@code PUT /api/hatter-kep} a felhasználó alaprajza (PNG, JPG vagy PDF első oldala).
 * A PDF eredeti bájtja a raszter mellett marad. A vektoros lap a felületen éles vonal;
 * raszter csak vonal nélkül, megjelenítéskor legfeljebb 300 DPI ({@code ?dpi=}).
 * A tárolt előnézet a kisebb DPI. {@code GET /api/pdf-vonalak} az első oldal
 * egyeneseit adja, a PNG útvonal és a mm/képpont változatlan.
 * {@code GET /api/eszkozok} a Gipszkartonszerelés eszközfa és a burkolati lap termékek. Rajz nélkül a modell a memóriában marad.
 * {@code GET /api/eszkoz-anyag} az eszköz feltöltött anyagképe. {@code PUT} a PNG, JPG vagy WEBP,
 * a minta mérete milliméter. {@code DELETE} a képet törli. Katalógussort nem ír.
 * {@code POST /api/latvany} a szín, mélység és él képből FLUX látványt készít.
 * A kulcs a {@code beallitasok} tábla {@code latvany_flux_key} sora. A böngésző nem küldi.
 * Ez az út a modell tárolóját nem írja.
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
    private static byte[] feltoltottPng;
    /** Az utoljára feltöltött alaprajz PDF bájtja. A PNG tárolót nem írja. */
    private static byte[] feltoltottPdf;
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
                if (rajzId > 0 && rajzId != rajz.id) {
                    feltoltottPng = null;
                    feltoltottPdf = null;
                }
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
        EpuletTervezoAblak.megjelenit(fo, "http://127.0.0.1:" + cimPort + "/", aktualisRajz(),
                () -> bongeszo(fo, cimPort));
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
        if ("/api/pdf-vonalak".equals(ut)) {
            pdfVonalak(csere, modszer);
            return;
        }
        if ("/api/eszkozok".equals(ut)) {
            eszkozok(csere, modszer);
            return;
        }
        if ("/api/eszkoz-anyag".equals(ut)) {
            eszkozAnyag(csere, modszer);
            return;
        }
        if ("/api/villamos-jelek".equals(ut)) {
            villamosJelek(csere, modszer);
            return;
        }
        if ("/api/latvany".equals(ut)) {
            latvany(csere, modszer);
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

    /**
     * FLUX látvány. A kulcs a {@code beallitasok.latvany_flux_key} sor. A választott
     * modell JSON-ját és a mennyiséget nem írja.
     */
    private static void latvany(HttpExchange csere, String modszer) throws IOException {
        if (!"POST".equals(modszer)) {
            latvanyHiba(csere, 400, "A látvány kérése POST.");
            return;
        }
        String test;
        try {
            test = new String(olvasBajt(csere, 24_000_000), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            latvanyHiba(csere, 400, "A kép túl nagy.");
            return;
        }
        try {
            EpuletLatvany.Eredmeny eredmeny = EpuletLatvany.aKeresbol(latvanyKulcs(), test, EpuletLatvany.eloHalozat());
            if (eredmeny.png != null) {
                csere.getResponseHeaders().set("Cache-Control", "no-store");
                valasz(csere, 200, "image/png", eredmeny.png);
                return;
            }
            int status = eredmeny.status == 400 ? 400 : 502;
            String uzenet = eredmeny.hiba == null || eredmeny.hiba.isBlank()
                    ? EpuletLatvany.NEM_KESZULT
                    : eredmeny.hiba;
            latvanyHiba(csere, status, uzenet);
        } catch (Exception ex) {
            latvanyHiba(csere, 502, EpuletLatvany.NEM_KESZULT);
        }
    }

    private static void latvanyHiba(HttpExchange csere, int status, String uzenet) throws IOException {
        String json = "{\"ok\":false,\"message\":\"" + jsonUzenet(uzenet) + "\"}";
        valasz(csere, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    /** A látványkulcs. Üres, ha nincs adatbázis vagy nincs ilyen sor. A kulcsot nem naplózza. */
    private static String latvanyKulcs() {
        KezeloFelulet fo = foAblak;
        if (fo == null || fo.mysql == null) {
            return "";
        }
        try {
            String ertek = fo.mysql.Leker("beallitasok", "ertek",
                    "WHERE megnevezes='latvany_flux_key'");
            return ertek == null ? "" : ertek.trim();
        } catch (RuntimeException ex) {
            return "";
        }
    }

    private static String jsonUzenet(String szoveg) {
        String s = szoveg == null ? "" : szoveg;
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", " ").replace("\n", " ");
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
        if ("PUT".equals(modszer) || "POST".equals(modszer)) {
            hatterKepMentes(csere);
            return;
        }
        if (!"GET".equals(modszer) && !"HEAD".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"vanHatter\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        int dpi = EpuletHatterKep.megjelenitettDpi(
                csere.getRequestURI() == null ? null : csere.getRequestURI().getRawQuery());
        if (dpi > 0) {
            byte[] pdf = taroltPdf();
            if (pdf != null) {
                if ("HEAD".equals(modszer)) {
                    csere.getResponseHeaders().set("Cache-Control", "no-store");
                    valasz(csere, 200, EpuletHatter.CONTENT_TYPE, new byte[0]);
                    return;
                }
                byte[] eles = EpuletHatterKep.megjelenites(pdf, dpi);
                if (eles != null) {
                    csere.getResponseHeaders().set("Cache-Control", "no-store");
                    valasz(csere, 200, EpuletHatter.CONTENT_TYPE, eles);
                    return;
                }
            }
        }
        byte[] png = taroltPng();
        if (png == null) {
            png = EpuletHatter.png(hatterAllapot());
        }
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

    private static void hatterKepMentes(HttpExchange csere) throws IOException {
        String tipus = csere.getRequestHeaders().getFirst("Content-Type");
        byte[] adat;
        try {
            adat = olvasBajt(csere, 32_000_000);
        } catch (IllegalArgumentException ex) {
            valasz(csere, 400, "application/json; charset=utf-8",
                    "{\"ok\":false,\"message\":\"A kép túl nagy.\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] png = EpuletHatterKep.pngga(adat, tipus);
        if (png == null) {
            valasz(csere, 400, "application/json; charset=utf-8",
                    "{\"ok\":false,\"message\":\"A fájl nem PNG, JPG vagy PDF.\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String tarol = csere.getRequestHeaders().getFirst("X-Hatter-Tarol");
        boolean pdf = pdfTipus(tipus, adat);
        synchronized (ALLAPOT) {
            if (tarol == null || !"0".equals(tarol.trim())) {
                feltoltottPng = png;
            }
            if (pdf) {
                feltoltottPdf = adat.clone();
            }
        }
        if (pdf) {
            valasz(csere, 200, EpuletHatterKep.CONTENT_TYPE, png);
            return;
        }
        valasz(csere, 200, "application/json; charset=utf-8",
                "{\"ok\":true,\"contentType\":\"image/png\"}".getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] taroltPng() {
        synchronized (ALLAPOT) {
            return feltoltottPng == null ? null : feltoltottPng.clone();
        }
    }

    private static byte[] taroltPdf() {
        synchronized (ALLAPOT) {
            return feltoltottPdf == null ? null : feltoltottPdf.clone();
        }
    }

    /** Content-Type vagy a %PDF jel. A PNG választ és a mm/képpontot nem módosítja. */
    private static boolean pdfTipus(String tipus, byte[] adat) {
        if (tipus != null && tipus.toLowerCase(Locale.ROOT).contains("pdf")) {
            return true;
        }
        return adat != null
                && adat.length >= 4
                && adat[0] == '%'
                && adat[1] == 'P'
                && adat[2] == 'D'
                && adat[3] == 'F';
    }

    /**
     * A tárolt PDF első oldalának egyenesei. A PNG háttér ettől független.
     * Nincs PDF: üres lista, nem hiba.
     */
    private static void pdfVonalak(HttpExchange csere, String modszer) throws IOException {
        if (!"GET".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"ok\":false,\"vonalak\":[]}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] pdf = taroltPdf();
        if (pdf == null) {
            valasz(csere, 200, "application/json; charset=utf-8",
                    "{\"ok\":false,\"vonalak\":[]}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        try {
            String json = pdfVonalJson(pdf);
            csere.getResponseHeaders().set("Cache-Control", "no-store");
            valasz(csere, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            String uzenet = ex.getMessage() == null || ex.getMessage().isBlank()
                    ? "A PDF nem olvasható."
                    : ex.getMessage();
            valasz(csere, 200, "application/json; charset=utf-8",
                    ("{\"ok\":false,\"message\":\"" + jsonSzoveg(uzenet) + "\",\"vonalak\":[]}")
                            .getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String pdfVonalJson(byte[] pdf) throws IOException {
        double lapMagassag;
        try (PDDocument dokumentum = Loader.loadPDF(pdf)) {
            if (dokumentum.getNumberOfPages() < 1) {
                return "{\"ok\":true,\"lapMagassag\":0,\"pxPerPont\":0,\"vonalak\":[]}";
            }
            PDPage oldal = dokumentum.getPage(0);
            lapMagassag = oldal.getMediaBox().getUpperRightY();
        }
        double pxPerPont = EpuletHatterKep.PDF_DPI / 72.0;
        StringBuilder json = new StringBuilder();
        json.append("{\"ok\":true,\"lapMagassag\":").append(Double.toString(lapMagassag));
        json.append(",\"pxPerPont\":").append(Double.toString(pxPerPont));
        json.append(",\"vonalak\":[");
        boolean elso = true;
        for (EpuletPdfVonalak.Vonal vonal : EpuletPdfVonalak.elsoOldal(pdf)) {
            if (!Double.isFinite(vonal.x1) || !Double.isFinite(vonal.y1)
                    || !Double.isFinite(vonal.x2) || !Double.isFinite(vonal.y2)) {
                continue;
            }
            if (!elso) {
                json.append(',');
            }
            elso = false;
            json.append("{\"x1\":").append(Double.toString(vonal.x1));
            json.append(",\"y1\":").append(Double.toString(vonal.y1));
            json.append(",\"x2\":").append(Double.toString(vonal.x2));
            json.append(",\"y2\":").append(Double.toString(vonal.y2));
            json.append('}');
        }
        json.append("]}");
        return json.toString();
    }

    private static void villamosJelek(HttpExchange csere, String modszer) throws IOException {
        if (!"GET".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    EpuletVillamosJelek.ures(0).getBytes(StandardCharsets.UTF_8));
            return;
        }
        String json = villamosJelJson();
        csere.getResponseHeaders().set("Cache-Control", "no-store");
        valasz(csere, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    /** Olvasás az eseményszálon. A rajz elemeit nem módosítja. */
    private static String villamosJelJson() {
        if (SwingUtilities.isEventDispatchThread()) {
            return EpuletVillamosJelek.aNyitottRajzhoz(foAblak, aktualisRajz());
        }
        String[] doboz = new String[1];
        try {
            SwingUtilities.invokeAndWait(() -> doboz[0] = EpuletVillamosJelek.aNyitottRajzhoz(foAblak, aktualisRajz()));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return EpuletVillamosJelek.ures(0);
        } catch (InvocationTargetException ex) {
            return EpuletVillamosJelek.ures(0);
        }
        return doboz[0] == null ? EpuletVillamosJelek.ures(0) : doboz[0];
    }

    private static void eszkozAnyag(HttpExchange csere, String modszer) throws IOException {
        String query = csere.getRequestURI() == null ? null : csere.getRequestURI().getRawQuery();
        int id = egesz(query, "id");
        KezeloFelulet fo = foAblak;
        Mysql mysql = fo == null ? null : fo.mysql;
        if ("GET".equals(modszer) || "HEAD".equals(modszer)) {
            EpuletAnyagKep.Kep kep = EpuletAnyagKep.olvas(mysql, id);
            if (kep == null) {
                valasz(csere, 404, "application/json; charset=utf-8",
                        "{\"ok\":false,\"message\":\"Nincs anyagkép.\"}".getBytes(StandardCharsets.UTF_8));
                return;
            }
            csere.getResponseHeaders().set("Cache-Control", "no-store");
            if ("HEAD".equals(modszer)) {
                valasz(csere, 200, kep.mime, new byte[0]);
                return;
            }
            valasz(csere, 200, kep.mime, kep.adat);
            return;
        }
        if ("DELETE".equals(modszer)) {
            String hiba = EpuletAnyagKep.torol(mysql, id);
            if (hiba != null) {
                valasz(csere, 400, "application/json; charset=utf-8",
                        ("{\"ok\":false,\"message\":\"" + jsonSzoveg(hiba) + "\"}").getBytes(StandardCharsets.UTF_8));
                return;
            }
            valasz(csere, 200, "application/json; charset=utf-8",
                    "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (!"PUT".equals(modszer) && !"POST".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"ok\":false}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] adat;
        try {
            adat = olvasBajt(csere, EpuletAnyagKep.MAX_BAJT);
        } catch (IllegalArgumentException ex) {
            valasz(csere, 400, "application/json; charset=utf-8",
                    "{\"ok\":false,\"message\":\"A kép túl nagy.\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String hiba = EpuletAnyagKep.ment(mysql, id, egesz(query, "szelessegMm"), egesz(query, "magassagMm"), adat);
        if (hiba != null) {
            valasz(csere, 400, "application/json; charset=utf-8",
                    ("{\"ok\":false,\"message\":\"" + jsonSzoveg(hiba) + "\"}").getBytes(StandardCharsets.UTF_8));
            return;
        }
        valasz(csere, 200, "application/json; charset=utf-8",
                "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
    }

    private static int egesz(String query, String kulcs) {
        if (query == null || kulcs == null) {
            return 0;
        }
        for (String resz : query.split("&")) {
            int egyenlo = resz.indexOf('=');
            if (egyenlo <= 0) {
                continue;
            }
            if (!kulcs.equals(resz.substring(0, egyenlo))) {
                continue;
            }
            try {
                return Integer.parseInt(resz.substring(egyenlo + 1).trim());
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
        return 0;
    }

    private static void eszkozok(HttpExchange csere, String modszer) throws IOException {
        if (!"GET".equals(modszer)) {
            valasz(csere, 405, "application/json; charset=utf-8",
                    "{\"eszkozok\":[]}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        KezeloFelulet fo = foAblak;
        String json = EpuletEszkozLista.jsonValasz(fo == null ? null : fo.mysql);
        csere.getResponseHeaders().set("Cache-Control", "no-store");
        valasz(csere, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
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
                EpuletTervezoAblak.uzenetSzulo(foAblak),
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
        csere.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, PUT, POST, DELETE, OPTIONS");
        csere.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, X-Hatter-Tarol");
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
        return new String(olvasBajt(csere, 5_000_000), StandardCharsets.UTF_8);
    }

    private static byte[] olvasBajt(HttpExchange csere, int max) throws IOException {
        try (InputStream be = csere.getRequestBody()) {
            byte[] adat = be.readNBytes(max + 1);
            if (adat.length > max) {
                throw new IllegalArgumentException("A modell túl nagy.");
            }
            return adat;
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
        String cim = "http://127.0.0.1:" + cimPort + "/";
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
