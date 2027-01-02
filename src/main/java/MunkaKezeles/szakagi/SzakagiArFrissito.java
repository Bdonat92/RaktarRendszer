package MunkaKezeles.szakagi;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Nyilvános magyar oldalról nettó árat olvas. Kitalált árat nem ír.
 * Listás oldalon csak a megnevezett termékhez tartozó árat fogadja el.
 * Ha a termék nem azonosítható, a sor árazatlan marad.
 */
public final class SzakagiArFrissito {

    private static final String BONGESZO = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36";
    private static final Pattern NETTO_AR = Pattern.compile(
            "(?i)nett[oó]\\s*ár\\s*:\\s*([0-9][0-9\\s.,]*)");
    private static final Pattern BRUTTO_AR = Pattern.compile(
            "(?i)brutt[oó]\\s*ár\\s*:\\s*([0-9][0-9\\s.,]*)");
    private static final Pattern PLUSZ_AFA = Pattern.compile(
            "([0-9][0-9\\s.,]*)\\s*(?:Ft(?:/\\s*(?:t|to|tonna|m3|m³))?)?\\s*\\+\\s*Áfa",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern TABLA_SZAM = Pattern.compile(
            ">\\s*([0-9]{2,7}(?:[.,][0-9]{1,2})?)\\s*(?:,-)?\\s*(?:Ft\\s*/\\s*m[³3])?\\s*<");
    private static final Pattern NETTO = Pattern.compile("(?i)nett[oó]");
    private static final Pattern BRUTTO = Pattern.compile("(?i)brutt[oó]|\\bbrutto\\b");
    private static final Pattern TORT = Pattern.compile("\\d+\\s*/\\s*\\d+");

    private SzakagiArFrissito() {
    }

    public static final class Eredmeny {
        public final boolean siker;
        public final Double netto;
        public final String egyseg;
        public final String url;
        public final String uzenet;
        public final String afaJelleg;

        public Eredmeny(boolean siker, Double netto, String egyseg, String url, String uzenet, String afaJelleg) {
            this.siker = siker;
            this.netto = netto;
            this.egyseg = egyseg;
            this.url = url;
            this.uzenet = uzenet;
            this.afaJelleg = afaJelleg;
        }
    }

    public static Eredmeny leker(SzakagiAnyag anyag) {
        if (anyag == null) {
            return new Eredmeny(false, null, "", "", "Nincs anyag.", "");
        }
        String url = anyag.keresoUrl == null ? "" : anyag.keresoUrl.trim();
        if (url.isEmpty()) {
            url = anyag.adatlapUrl == null ? "" : anyag.adatlapUrl.trim();
        }
        if (url.isEmpty()) {
            return new Eredmeny(false, null, anyag.egyseg, "",
                    "Nincs nyilvános forrás URL, az ár árazatlan marad.", "");
        }
        try {
            String html = letolt(url);
            return ertelmez(html, anyag, url);
        } catch (Exception ex) {
            return new Eredmeny(false, null, anyag.egyseg, url, "Lekérés sikertelen: " + ex.getMessage(), "");
        }
    }

    static Eredmeny ertelmez(String html, SzakagiAnyag anyag, String url) {
        if (html == null || html.isBlank()) {
            return new Eredmeny(false, null, anyag.egyseg, url, "A forrás nem adott tartalmat.", "");
        }
        if (!azonosithato(html, anyag)) {
            return new Eredmeny(false, null, anyag.egyseg, url,
                    "A termék a forráson nem azonosítható, ár nem írható.", "");
        }
        ArTalalat talalat = termekAr(html, anyag);
        if (talalat == null || talalat.nyers == null || talalat.nyers <= 0) {
            return new Eredmeny(false, null, anyag.egyseg, url,
                    "A megnevezett termékhez nem olvasható egyértelmű ár.", "");
        }
        if (!egysegIllik(talalat.egysegJel, anyag.egyseg)) {
            return new Eredmeny(false, null, anyag.egyseg, url,
                    "A forrás egysége nem egyezik az anyag egységével, ár nem írható.", "");
        }
        boolean nettoJel = talalat.netto || NETTO.matcher(talalat.ablak).find() || NETTO.matcher(html).find();
        boolean bruttoJel = talalat.brutto || BRUTTO.matcher(talalat.ablak).find();
        double netto = talalat.nyers;
        String afa = "nettó";
        if (talalat.netto) {
            netto = talalat.nyers;
            afa = "nettó";
        } else if (!nettoJel && bruttoJel) {
            netto = talalat.nyers / 1.27d;
            afa = "bruttóból 27% ÁFÁ-val nettósítva";
        } else if (!nettoJel && !bruttoJel) {
            return new Eredmeny(false, null, anyag.egyseg, url,
                    "Az oldal nem jelöli, hogy az ár nettó-e, ezért nem írunk árat.", "");
        } else if (!talalat.netto && bruttoJel && !NETTO.matcher(talalat.ablak).find()) {
            netto = talalat.nyers / 1.27d;
            afa = "bruttóból 27% ÁFÁ-val nettósítva";
        }
        return new Eredmeny(true, kerek(netto), anyag.egyseg, url, "Azonosított nettó ár.", afa);
    }

    public static List<String> frissitMind(SzakagiTarolo tarolo, String irta) {
        List<String> jelentes = new ArrayList<>();
        for (SzakagiAnyag anyag : tarolo.anyagok(null, null, null)) {
            if (anyag == null || !anyag.aktiv) {
                continue;
            }
            List<SzakagiAnyagAr> meglevo = tarolo.arak(anyag.id);
            if (!SzakagiArValaszto.internetesFrissitesIrhat(meglevo)) {
                jelentes.add(anyag.nev + ": kézi ár érvényben, internetes frissítés kihagyva.");
                continue;
            }
            Eredmeny e = leker(anyag);
            if (!e.siker) {
                jelentes.add(anyag.nev + ": árazatlan — " + e.uzenet);
                continue;
            }
            boolean irt = tarolo.mentesInternetesAr(anyag.id, e.netto, e.egyseg, e.url, anyag.gyarto, e.afaJelleg, irta);
            jelentes.add(anyag.nev + (irt ? ": internetes ár mentve." : ": kézi ár miatt nem íródott felül."));
        }
        return jelentes;
    }

    static boolean azonosithato(String html, SzakagiAnyag anyag) {
        return !kulcsHelyek(html, anyag).isEmpty();
    }

    static Double elsoAr(String html) {
        Matcher m = NETTO_AR.matcher(html);
        if (m.find()) {
            return szam(m.group(1));
        }
        return null;
    }

    private static ArTalalat termekAr(String html, SzakagiAnyag anyag) {
        List<Integer> helyek = kulcsHelyek(html, anyag);
        if (helyek.isEmpty()) {
            return null;
        }
        Set<String> latott = new LinkedHashSet<>();
        ArTalalat egyedi = null;
        for (int hely : helyek) {
            String ablak = ablak(html, hely);
            ArTalalat jelolt = arAzAblakban(ablak, anyag.egyseg);
            if (jelolt == null || jelolt.nyers == null) {
                continue;
            }
            String kulcs = kerek(jelolt.nyers) + "|" + ures(jelolt.egysegJel) + "|" + jelolt.netto;
            if (latott.add(kulcs)) {
                if (egyedi != null) {
                    return null;
                }
                egyedi = jelolt;
            }
        }
        return egyedi;
    }

    private static ArTalalat arAzAblakban(String ablak, String kertEgyseg) {
        Matcher netto = NETTO_AR.matcher(ablak);
        if (netto.find()) {
            ArTalalat t = new ArTalalat();
            t.nyers = szam(netto.group(1));
            t.netto = true;
            t.ablak = ablak;
            t.egysegJel = egysegAzAblakban(ablak);
            return t;
        }
        Matcher plusz = PLUSZ_AFA.matcher(ablak);
        if (plusz.find()) {
            ArTalalat t = new ArTalalat();
            t.nyers = szam(plusz.group(1));
            t.netto = true;
            t.ablak = ablak;
            t.egysegJel = egysegAzAblakban(ablak);
            return t;
        }
        List<Double> szamok = tablaSzamok(ablak);
        if (!szamok.isEmpty()) {
            ArTalalat t = new ArTalalat();
            t.ablak = ablak;
            t.netto = NETTO.matcher(ablak).find();
            t.brutto = BRUTTO.matcher(ablak).find();
            String kert = kulcsEgyseg(kertEgyseg);
            if ("m3".equals(kert) && szamok.size() >= 2) {
                t.nyers = szamok.get(szamok.size() - 1);
                t.egysegJel = "m3";
            } else if ("t".equals(kert)) {
                t.nyers = szamok.get(0);
                t.egysegJel = "t";
            } else if (szamok.size() == 1) {
                t.nyers = szamok.get(0);
                t.egysegJel = egysegAzAblakban(ablak);
            } else {
                return null;
            }
            return t;
        }
        Matcher brutto = BRUTTO_AR.matcher(ablak);
        if (brutto.find()) {
            ArTalalat t = new ArTalalat();
            t.nyers = szam(brutto.group(1));
            t.brutto = true;
            t.ablak = ablak;
            t.egysegJel = egysegAzAblakban(ablak);
            return t;
        }
        return null;
    }

    private static List<Double> tablaSzamok(String ablak) {
        List<Double> lista = new ArrayList<>();
        Matcher m = TABLA_SZAM.matcher(ablak);
        while (m.find()) {
            Double d = szam(m.group(1));
            if (d != null && d >= 10) {
                lista.add(d);
            }
        }
        return lista;
    }

    private static List<Integer> kulcsHelyek(String html, SzakagiAnyag anyag) {
        String lap = html.toLowerCase(Locale.ROOT);
        List<Integer> helyek = new ArrayList<>();
        for (String kulcs : kulcsok(anyag)) {
            int start = 0;
            String k = kulcs.toLowerCase(Locale.ROOT);
            while (start < lap.length()) {
                int i = lap.indexOf(k, start);
                if (i < 0) {
                    break;
                }
                helyek.add(i);
                start = i + k.length();
            }
            if (!helyek.isEmpty()) {
                return helyek;
            }
        }
        return helyek;
    }

    static List<String> kulcsok(SzakagiAnyag anyag) {
        List<String> lista = new ArrayList<>();
        if (anyag.cikkszam != null && !anyag.cikkszam.isBlank()
                && anyag.cikkszam.trim().length() >= 4
                && !anyag.cikkszam.toUpperCase(Locale.ROOT).startsWith("GF-")) {
            lista.add(anyag.cikkszam.trim());
        }
        if (anyag.nev != null) {
            Matcher m = TORT.matcher(anyag.nev);
            if (m.find()) {
                lista.add(m.group().replace(" ", ""));
                lista.add(m.group().replace(" ", "").replace('/', '-'));
            }
            String nev = anyag.nev.trim();
            if (nev.length() >= 8) {
                lista.add(nev);
            }
        }
        if (anyag.cikkszam != null && anyag.cikkszam.toUpperCase(Locale.ROOT).contains("SITT")) {
            lista.add("VEGYES ÉPÍTÉSI ÉS BONTÁSI TÖRMELÉK</td>");
            lista.add("VEGYES ÉPÍTÉSI ÉS BONTÁSI TÖRMELÉK");
        }
        return lista;
    }

    private static String ablak(String html, int hely) {
        int vege = Math.min(html.length(), hely + 900);
        int sorVege = html.indexOf("</tr>", hely);
        if (sorVege > hely && sorVege - hely < 900) {
            vege = Math.min(vege, sorVege + 5);
        }
        return html.substring(hely, vege);
    }

    private static String egysegAzAblakban(String ablak) {
        String a = ablak.toLowerCase(Locale.ROOT);
        if (a.contains("m³") || a.contains("m3") || a.contains("m&sup3;")) {
            return "m3";
        }
        if (a.contains("tonna") || a.contains("/ to") || a.contains("/to") || a.contains("ft/t")) {
            return "t";
        }
        return "";
    }

    private static boolean egysegIllik(String forrasEgyseg, String kertEgyseg) {
        String f = kulcsEgyseg(forrasEgyseg);
        String k = kulcsEgyseg(kertEgyseg);
        if (f.isEmpty() || k.isEmpty()) {
            return true;
        }
        return f.equals(k);
    }

    private static String kulcsEgyseg(String egyseg) {
        if (egyseg == null) {
            return "";
        }
        String k = egyseg.trim().toLowerCase(Locale.ROOT);
        if ("m³".equals(k) || "m3".equals(k)) {
            return "m3";
        }
        if ("t".equals(k) || "to".equals(k) || "tonna".equals(k)) {
            return "t";
        }
        return k;
    }

    private static String letolt(String url) throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", BONGESZO)
                .GET()
                .build();
        HttpResponse<byte[]> valasz = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (valasz.statusCode() < 200 || valasz.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + valasz.statusCode());
        }
        Charset cs = StandardCharsets.UTF_8;
        return new String(valasz.body(), cs);
    }

    private static Double szam(String nyers) {
        if (nyers == null) {
            return null;
        }
        String t = nyers.replace("\u00a0", "").replace(" ", "").replace(".-", "");
        if (t.contains(",") && t.contains(".")) {
            t = t.replace(".", "").replace(',', '.');
        } else if (t.contains(",")) {
            t = t.replace(',', '.');
        } else if (t.matches("\\d{1,3}(\\.\\d{3})+")) {
            t = t.replace(".", "");
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static double kerek(double ertek) {
        return Math.round(ertek * 100d) / 100d;
    }

    private static String ures(String s) {
        return s == null ? "" : s;
    }

    private static final class ArTalalat {
        Double nyers;
        boolean netto;
        boolean brutto;
        String egysegJel = "";
        String ablak = "";
    }
}
