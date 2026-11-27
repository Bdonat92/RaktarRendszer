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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Egy webshop termékoldaláról vagy keresőlapjáról kiolvassa az első hihető forintárat.
 * A belépés űrlapos (felhasználónév- és jelszómező), sütit a lekérés idejére megőriz.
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
        private String belepesUzenet;

        private Munkamenet(Webshop shop, HttpClient client) {
            this.shop = shop;
            this.client = client;
        }

        public Eredmeny leker(String termekNev, String kereso, String termekUrl) {
            String cel = celUrl(shop, elsoNemUres(kereso, termekNev), termekUrl);
            if (cel == null) {
                return new Eredmeny(null, null, null, "NINCS_CIM",
                        "Nincs termékcím, és a boltnak nincs {kereso} keresősablonja.");
            }
            if (!cel.startsWith("http://") && !cel.startsWith("https://")) {
                return new Eredmeny(null, null, cel, "HIBA", "A cím nem http vagy https.");
            }
            if (belepesUzenet != null) {
                return new Eredmeny(null, null, cel, "BELEPES_HIBA", belepesUzenet);
            }
            try {
                String html = letolt(client, cel);
                Double ar = arKinyer(html);
                String cim = cimKinyer(html);
                if (ar == null) {
                    return new Eredmeny(null, cim, cel, "NINCS_AR",
                            "A lap megjött, de forintár nem olvasható róla.");
                }
                return new Eredmeny(ar, cim, cel, "LEKERVE", null);
            } catch (Exception ex) {
                String uzenet = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                return new Eredmeny(null, null, cel, "HIBA", uzenet);
            }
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
        String userMezo = ures(shop.userMezo) ? "email" : shop.userMezo.trim();
        String jelszoMezo = ures(shop.jelszoMezo) ? "password" : shop.jelszoMezo.trim();
        String form = url(userMezo) + "=" + url(shop.felhasznalo.trim())
                + "&" + url(jelszoMezo) + "=" + url(shop.jelszo);
        try {
            HttpRequest keres = HttpRequest.newBuilder(URI.create(login))
                    .timeout(Duration.ofSeconds(20))
                    .header("User-Agent", BONGESZO)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<Void> valasz = client.send(keres, HttpResponse.BodyHandlers.discarding());
            if (valasz.statusCode() >= 400) {
                return "A belépés HTTP " + valasz.statusCode() + " választ adott.";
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

    static String celUrl(Webshop shop, String kereso, String termekUrl) {
        if (!ures(termekUrl)) {
            return termekUrl.trim();
        }
        String sablon = shop.keresoUrl == null ? "" : shop.keresoUrl.trim();
        if (sablon.contains("{kereso}")) {
            String szo = kereso == null ? "" : kereso.trim();
            return sablon.replace("{kereso}", url(szo));
        }
        return null;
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
        if (valasz.statusCode() >= 400) {
            valasz.body().close();
            throw new IOException("HTTP " + valasz.statusCode());
        }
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
