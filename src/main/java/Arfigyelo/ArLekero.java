package Arfigyelo;

import Arfigyelo.ArfigyeloTarolo.Webshop;
import java.io.IOException;
import java.io.InputStream;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Háttérben belép a webshopba, a megadott listaoldal termékei közül kiválasztja a saját tételt,
 * és annak az árát olvassa ki. Cikkszám esetén csak a vele kezdődő cikknévű termékek számítanak.
 */
public final class ArLekero {

    private static final int MAX_BETU = 1_500_000;
    private static final String BONGESZO = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36";
    private static final Pattern ITEMPROP_UTAN = Pattern.compile(
            "itemprop\\s*=\\s*['\\\"]price['\\\"][^>]{0,240}?content\\s*=\\s*['\\\"]([0-9][0-9\\s.,]*)['\\\"]",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ITEMPROP_ELOTT = Pattern.compile(
            "content\\s*=\\s*['\\\"]([0-9][0-9\\s.,]*)['\\\"][^>]{0,240}?itemprop\\s*=\\s*['\\\"]price['\\\"]",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_AR = Pattern.compile(
            "['\\\"]price['\\\"]\\s*:\\s*['\\\"]?([0-9][0-9\\s.,]*)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FT_AR = Pattern.compile(
            "(\\d{1,3}(?:[ \\u00a0.]\\d{3})+(?:,\\d{1,2})?|\\d{1,7}(?:,\\d{1,2})?)\\s*(?:Ft|HUF)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TITLE = Pattern.compile("(?is)<title>(.*?)</title>");

    private ArLekero() {
    }

    public static final class Eredmeny {
        public final Double netto;
        public final String boltNev;
        public final String url;
        public final String allapot;
        public final String uzenet;
        public final List<LapInfo> lapok;
        public final List<TetelInfo> tetelek;

        public Eredmeny(Double netto, String boltNev, String url, String allapot, String uzenet) {
            this(netto, boltNev, url, allapot, uzenet, List.of(), List.of());
        }

        public Eredmeny(Double netto, String boltNev, String url, String allapot, String uzenet,
                List<LapInfo> lapok, List<TetelInfo> tetelek) {
            this.netto = netto;
            this.boltNev = boltNev;
            this.url = url;
            this.allapot = allapot;
            this.uzenet = uzenet;
            this.lapok = lapok == null ? List.of() : List.copyOf(lapok);
            this.tetelek = tetelek == null ? List.of() : List.copyOf(tetelek);
        }
    }

    /** Egy letöltött webshop-oldal, az ellenőrző ablakhoz. */
    public static final class LapInfo {
        public final String url;
        public final String cim;
        public final int meret;
        public final int tetel;
        public final String hiba;
        public final String minta;

        public LapInfo(String url, String cim, int meret, int tetel, String hiba, String minta) {
            this.url = url;
            this.cim = cim;
            this.meret = meret;
            this.tetel = tetel;
            this.hiba = hiba;
            this.minta = minta;
        }
    }

    /** A listából kiolvasott egy tétel, az ellenőrző ablakhoz. */
    public static final class TetelInfo {
        public final String nev;
        public final String sku;
        public final String atmero;
        public final String hossz;
        public final String kiszereles;
        public final String url;
        public final Double ar;
        public final boolean cikkszamIllik;
        public final double egyezes;
        public final boolean kivalasztva;

        public TetelInfo(String nev, String sku, String atmero, String hossz, String kiszereles, String url, Double ar,
                boolean cikkszamIllik, double egyezes, boolean kivalasztva) {
            this.nev = nev;
            this.sku = sku;
            this.atmero = atmero;
            this.hossz = hossz;
            this.kiszereles = kiszereles;
            this.url = url;
            this.ar = ar;
            this.cikkszamIllik = cikkszamIllik;
            this.egyezes = egyezes;
            this.kivalasztva = kivalasztva;
        }
    }

    public static final class Munkamenet {
        private final Webshop shop;
        private final HttpClient client;
        private final Map<String, String> lapok = new HashMap<>();
        private String belepesUzenet;

        private Munkamenet(Webshop shop, HttpClient client) {
            this.shop = shop;
            this.client = client;
        }

        public Eredmeny leker(String termekNev, String kereso, String termekUrl, String cikkszam) {
            if (belepesUzenet != null) {
                return new Eredmeny(null, null, null, "BELEPES_HIBA", belepesUzenet);
            }
            if (ures(termekUrl)) {
                return new Eredmeny(null, null, null, "NINCS_LINK",
                        "Ehhez a bolthoz még nincs rögzített terméklink.");
            }
            return listabol(termekUrl.trim(), elsoNemUres(kereso, termekNev), cikkszam);
        }

        private Eredmeny listabol(String url, String keresett, String cikkszam) {
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                return new Eredmeny(null, null, url, "HIBA", "A cím nem http vagy https.");
            }
            List<LapInfo> lapok = new ArrayList<>();
            List<ArKereso.Talalat> osszes = new ArrayList<>();
            try {
                Set<String> latott = new HashSet<>();
                String lapUrl = url;
                for (int oldal = 0; oldal < 8 && lapUrl != null && latott.add(lapUrl); oldal++) {
                    String html;
                    try {
                        html = lap(lapUrl);
                    } catch (Exception ex) {
                        lapok.add(new LapInfo(lapUrl, null, 0, 0, rovidUzenet(ex), null));
                        return ellenorzes(null, null, url, "HIBA", rovidUzenet(ex), lapok, osszes, keresett, cikkszam, null);
                    }
                    List<ArKereso.Talalat> oldalTermekek = ArKereso.termekLista(html, lapUrl);
                    if (oldalTermekek.isEmpty() && vanKiemeltAr(html)) {
                        String cim = cimKinyer(html);
                        if (!ures(cim)) {
                            oldalTermekek = List.of(new ArKereso.Talalat(cim, lapUrl, arKinyer(html), 0));
                        }
                    }
                    lapok.add(new LapInfo(lapUrl, cimKinyer(html), html.length(), oldalTermekek.size(), null, lathatoMinta(html)));
                    osszes.addAll(oldalTermekek);
                    String kovetkezo = ArKereso.kovetkezoOldal(html, lapUrl);
                    if (kovetkezo == null || latott.contains(kovetkezo)) {
                        break;
                    }
                    lapUrl = kovetkezo;
                }
                ArKereso.Valasztas valasztas = ArKereso.azonositas(osszes, keresett, cikkszam);
                if (valasztas.talalat == null) {
                    return ellenorzes(null, null, url, "NINCS_TERMEK", nincsTalalat(cikkszam, valasztas),
                            lapok, osszes, keresett, cikkszam, null);
                }
                ArKereso.Talalat talalat = valasztas.talalat;
                Double ar = talalat.ar;
                if (ar == null && !ures(talalat.url)) {
                    ar = arKinyer(lap(talalat.url));
                }
                String cimke = ArKereso.megjelenites(talalat);
                if (ar == null) {
                    return ellenorzes(null, cimke, url, "NINCS_AR",
                            "A találat sorából nem olvasható nettó egységár: " + cimke,
                            lapok, osszes, keresett, cikkszam, talalat);
                }
                return ellenorzes(ar, cimke, url, "LEKERVE", null, lapok, osszes, keresett, cikkszam, talalat);
            } catch (Exception ex) {
                return ellenorzes(null, null, url, "HIBA", rovidUzenet(ex), lapok, osszes, keresett, cikkszam, null);
            }
        }

        private String lap(String url) throws IOException, InterruptedException {
            if (lapok.containsKey(url)) {
                return lapok.get(url);
            }
            String html = letolt(client, url);
            lapok.put(url, html);
            return html;
        }
    }

    public static Munkamenet munkamenet(Webshop shop) {
        CookieManager sutik = new CookieManager();
        HttpClient client = HttpClient.newBuilder()
                .cookieHandler(sutik)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(12))
                .build();
        Munkamenet m = new Munkamenet(shop, client);
        if (shop.bejelentkezes) {
            m.belepesUzenet = belepes(client, shop);
        }
        return m;
    }

    /**
     * @return null, ha a belépési űrlap elment; egyébként a hiba szövege
     */
    private static String belepes(HttpClient client, Webshop shop) {
        String login = ures(shop.loginUrl) ? null : shop.loginUrl.trim();
        if (login == null) {
            return "A bolt belépést kér, de a belépési cím üres.";
        }
        if (ures(shop.felhasznalo) || ures(shop.jelszo)) {
            return "A bolt belépést kér, de a felhasználónév vagy a jelszó hiányzik.";
        }
        try {
            String loginHtml = letolt(client, login);
            ArKereso.BelepesUrlap urlap = ArKereso.belepesUrlap(loginHtml, login, shop.userMezo, shop.jelszoMezo,
                    shop.felhasznalo.trim(), shop.jelszo);
            HttpRequest keres = HttpRequest.newBuilder(URI.create(urlap.action))
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", BONGESZO)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Referer", login)
                    .POST(HttpRequest.BodyPublishers.ofString(urlap.torzs))
                    .build();
            HttpResponse<InputStream> valasz = client.send(keres, HttpResponse.BodyHandlers.ofInputStream());
            String html = szovegge(valasz);
            if (valasz.statusCode() >= 400) {
                return "A belépés HTTP " + valasz.statusCode() + " választ adott.";
            }
            if (!ArKereso.belepettOldal(html)) {
                return "A bolt nem engedte be a fiókot. Ellenőrizd a belépési címet és a mezőneveket.";
            }
            return null;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "A belépés megszakadt.";
        } catch (Exception ex) {
            String uzenet = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            return "A belépés nem sikerült: " + uzenet;
        }
    }

    static boolean vanKiemeltAr(String html) {
        if (html == null || html.isBlank()) {
            return false;
        }
        return elsoSzam(ITEMPROP_UTAN, html) != null
                || elsoSzam(ITEMPROP_ELOTT, html) != null
                || elsoSzam(JSON_AR, html) != null;
    }

    static Double arKinyer(String html) {
        if (html == null || html.isBlank()) {
            return null;
        }
        Double ar = elsoSzam(ITEMPROP_UTAN, html);
        if (ar != null) {
            return ar;
        }
        ar = elsoSzam(ITEMPROP_ELOTT, html);
        if (ar != null) {
            return ar;
        }
        ar = elsoSzam(JSON_AR, html);
        if (ar != null) {
            return ar;
        }
        Matcher ft = FT_AR.matcher(html);
        if (ft.find()) {
            return szam(ft.group(1));
        }
        return null;
    }

    private static Double elsoSzam(Pattern minta, String html) {
        Matcher m = minta.matcher(html);
        if (m.find()) {
            return szam(m.group(1));
        }
        return null;
    }

    static Double szam(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.replace('\u00a0', ' ').replace(" ", "").trim();
        if (s.isEmpty()) {
            return null;
        }
        int lastComma = s.lastIndexOf(',');
        int lastDot = s.lastIndexOf('.');
        if (lastComma >= 0 && lastDot >= 0) {
            if (lastComma > lastDot) {
                s = s.replace(".", "").replace(',', '.');
            } else {
                s = s.replace(",", "");
            }
        } else if (lastComma >= 0) {
            s = s.replace(',', '.');
        } else if (lastDot >= 0) {
            int tizedes = s.length() - lastDot - 1;
            if (tizedes == 3) {
                s = s.replace(".", "");
            }
        }
        try {
            double ertek = Double.parseDouble(s);
            if (ertek <= 0 || ertek > 50_000_000d) {
                return null;
            }
            return ertek;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String cimKinyer(String html) {
        Matcher m = TITLE.matcher(html);
        if (!m.find()) {
            return null;
        }
        String cim = m.group(1).replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        if (cim.length() > 180) {
            return cim.substring(0, 180);
        }
        return cim.isEmpty() ? null : cim;
    }

    private static String letolt(HttpClient client, String cim) throws IOException, InterruptedException {
        HttpRequest keres = HttpRequest.newBuilder(URI.create(cim))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", BONGESZO)
                .header("Accept", "text/html,application/xhtml+xml")
                .GET()
                .build();
        HttpResponse<InputStream> valasz = client.send(keres, HttpResponse.BodyHandlers.ofInputStream());
        String html = szovegge(valasz);
        if (valasz.statusCode() >= 400) {
            throw new IOException("HTTP " + valasz.statusCode());
        }
        return html;
    }

    private static String szovegge(HttpResponse<InputStream> valasz) throws IOException {
        Charset kodolas = valasz.headers().firstValue("Content-Type")
                .map(ArLekero::kodolas)
                .orElse(StandardCharsets.UTF_8);
        try (InputStream in = valasz.body()) {
            byte[] buf = in.readNBytes(MAX_BETU);
            return new String(buf, kodolas);
        }
    }

    private static Charset kodolas(String contentType) {
        int i = contentType.toLowerCase().indexOf("charset=");
        if (i < 0) {
            return StandardCharsets.UTF_8;
        }
        String nev = contentType.substring(i + "charset=".length()).trim();
        int vege = nev.indexOf(';');
        if (vege >= 0) {
            nev = nev.substring(0, vege).trim();
        }
        nev = nev.replace("\"", "");
        try {
            return Charset.forName(nev);
        } catch (Exception ex) {
            return StandardCharsets.UTF_8;
        }
    }

    private static Eredmeny ellenorzes(Double netto, String boltNev, String url, String allapot, String uzenet,
            List<LapInfo> lapok, List<ArKereso.Talalat> osszes, String keresett, String cikkszam,
            ArKereso.Talalat kivalasztott) {
        return new Eredmeny(netto, boltNev, url, allapot, uzenet, lapok,
                tetelInfok(osszes, keresett, cikkszam, kivalasztott));
    }

    static List<TetelInfo> tetelInfok(List<ArKereso.Talalat> osszes, String keresett, String cikkszam,
            ArKereso.Talalat kivalasztott) {
        List<TetelInfo> lista = new ArrayList<>();
        if (osszes == null) {
            return lista;
        }
        boolean szukites = !ures(cikkszam);
        for (ArKereso.Talalat jelolt : osszes) {
            if (jelolt == null || ures(jelolt.nev)) {
                continue;
            }
            boolean illik = !szukites || ArKereso.cikkszammalKezdodik(jelolt.nev, jelolt.sku, cikkszam);
            double pont = ArKereso.egyezes(keresett, jelolt.nev);
            boolean kivalasztva = kivalasztott != null
                    && ugyanaz(jelolt.nev, kivalasztott.nev)
                    && ugyanaz(jelolt.url, kivalasztott.url);
            lista.add(new TetelInfo(jelolt.nev, jelolt.sku, jelolt.atmero, jelolt.hossz, jelolt.kiszereles,
                    jelolt.url, jelolt.ar, illik, pont, kivalasztva));
        }
        return lista;
    }

    private static boolean ugyanaz(String a, String b) {
        if (a == null || b == null) {
            return a == null && b == null;
        }
        return a.equals(b);
    }

    private static String lathatoMinta(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String szoveg = html.replaceAll("(?is)<script\\b[^>]*>.*?</script>", " ")
                .replaceAll("(?is)<style\\b[^>]*>.*?</style>", " ")
                .replaceAll("(?is)<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (szoveg.length() > 500) {
            return szoveg.substring(0, 500);
        }
        return szoveg;
    }

    private static String rovidUzenet(Exception ex) {
        String uzenet = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        return uzenet;
    }

    private static String nincsTalalat(String cikkszam, ArKereso.Valasztas valasztas) {
        if (!ures(cikkszam) && valasztas.szurt == 0) {
            return "A linken nincs olyan termék, amelynek a neve a megadott cikkszámmal kezdődik.";
        }
        if (!ures(cikkszam)) {
            return "A cikkszám " + valasztas.szurt + " termék nevére illik, a saját név egyikre sem egyezik.";
        }
        return "A linken " + valasztas.vizsgalt + " termék van, a saját név egyikre sem illik.";
    }

    private static String elsoNemUres(String a, String b) {
        if (!ures(a)) {
            return a.trim();
        }
        return b == null ? "" : b.trim();
    }

    private static boolean ures(String ertek) {
        return ertek == null || ertek.isBlank();
    }

    private static String url(String ertek) {
        return URLEncoder.encode(ertek == null ? "" : ertek, StandardCharsets.UTF_8);
    }
}
