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
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Háttérben belép a webshopba, a termék saját kategóriájában megkeresi a megfelelő tételt,
 * és annak az árát olvassa ki.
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

        public Eredmeny(Double netto, String boltNev, String url, String allapot, String uzenet) {
            this.netto = netto;
            this.boltNev = boltNev;
            this.url = url;
            this.allapot = allapot;
            this.uzenet = uzenet;
        }
    }

    public static final class Munkamenet {
        private final Webshop shop;
        private final HttpClient client;
        private final Map<String, String> kategoriaCimek = new HashMap<>();
        private final Map<String, String> lapok = new HashMap<>();
        private String belepesUzenet;
        private String fooldal;

        private Munkamenet(Webshop shop, HttpClient client) {
            this.shop = shop;
            this.client = client;
        }

        public Eredmeny leker(String termekNev, String kereso, String termekUrl, String kategoria) {
            if (belepesUzenet != null) {
                return new Eredmeny(null, null, null, "BELEPES_HIBA", belepesUzenet);
            }
            String keresett = elsoNemUres(kereso, termekNev);
            if (!ures(termekUrl)) {
                return termeklap(termekUrl.trim(), keresett);
            }
            try {
                String katUrl = kategoriaCim(kategoria);
                if (katUrl != null) {
                    ArKereso.Talalat talalat = ArKereso.legjobbTermek(lap(katUrl), katUrl, keresett);
                    if (talalat != null) {
                        return talalatbol(talalat, keresett);
                    }
                }
                String keresoUrl = celUrl(shop, keresett, null, kategoria);
                if (keresoUrl != null) {
                    ArKereso.Talalat talalat = ArKereso.legjobbTermek(lap(keresoUrl), keresoUrl, keresett);
                    if (talalat != null) {
                        return talalatbol(talalat, keresett);
                    }
                }
                if (katUrl == null && keresoUrl == null) {
                    String nev = kategoria == null || kategoria.isBlank() ? "a termék" : kategoria.trim();
                    return new Eredmeny(null, null, null, "NINCS_KATEGORIA",
                            "A bolt nyitólapján nem találtam ehhez illő kategóriát: " + nev);
                }
                return new Eredmeny(null, null, katUrl != null ? katUrl : keresoUrl, "NINCS_TERMEK",
                        "A kategóriában nem találtam egyező terméket.");
            } catch (Exception ex) {
                String uzenet = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                return new Eredmeny(null, null, null, "HIBA", uzenet);
            }
        }

        private Eredmeny talalatbol(ArKereso.Talalat talalat, String keresett) throws IOException, InterruptedException {
            if (talalat.url != null && (talalat.url.startsWith("http://") || talalat.url.startsWith("https://"))) {
                Eredmeny lap = termeklap(talalat.url, keresett);
                if (lap.netto != null) {
                    String nev = lap.boltNev == null || lap.boltNev.isBlank() ? talalat.nev : lap.boltNev;
                    return new Eredmeny(lap.netto, nev, talalat.url, "LEKERVE", null);
                }
            }
            if (talalat.ar == null) {
                return new Eredmeny(null, talalat.nev, talalat.url, "NINCS_AR",
                        "A termék megvan, de az ára nem olvasható.");
            }
            return new Eredmeny(talalat.ar, talalat.nev, talalat.url, "LEKERVE", null);
        }

        private Eredmeny termeklap(String url, String keresett) {
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                return new Eredmeny(null, null, url, "HIBA", "A cím nem http vagy https.");
            }
            try {
                String html = lap(url);
                Double ar = arKinyer(html);
                String cim = cimKinyer(html);
                if (ar == null) {
                    return new Eredmeny(null, cim, url, "NINCS_AR", "A termékoldalról nem olvasható forintár.");
                }
                return new Eredmeny(ar, cim == null ? keresett : cim, url, "LEKERVE", null);
            } catch (Exception ex) {
                String uzenet = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                return new Eredmeny(null, null, url, "HIBA", uzenet);
            }
        }

        private String kategoriaCim(String kategoria) throws IOException, InterruptedException {
            if (ures(kategoria) || ures(shop.alapUrl)) {
                return null;
            }
            String kulcs = kategoria.trim().toLowerCase(Locale.ROOT);
            if (kategoriaCimek.containsKey(kulcs)) {
                return kategoriaCimek.get(kulcs);
            }
            if (fooldal == null) {
                fooldal = lap(shop.alapUrl.trim());
            }
            String cim = ArKereso.kategoriaLink(fooldal, shop.alapUrl.trim(), kategoria);
            kategoriaCimek.put(kulcs, cim);
            return cim;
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

    static String celUrl(Webshop shop, String kereso, String termekUrl, String kategoria) {
        if (!ures(termekUrl)) {
            return termekUrl.trim();
        }
        String sablon = shop.keresoUrl == null ? "" : shop.keresoUrl.trim();
        if (!sablon.contains("{kereso}") && !sablon.contains("{kategoria}")) {
            return null;
        }
        String szo = kereso == null ? "" : kereso.trim();
        String kat = kategoria == null ? "" : kategoria.trim();
        String cim = sablon.replace("{kereso}", url(szo)).replace("{kategoria}", url(kat));
        if (!cim.startsWith("http://") && !cim.startsWith("https://")) {
            return null;
        }
        return cim;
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
