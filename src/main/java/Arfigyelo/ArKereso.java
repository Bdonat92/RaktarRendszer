package Arfigyelo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A webshop HTML-jéből kategórialapot és azon belül a saját termékhez hasonló találatot olvas.
 */
public final class ArKereso {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern FORM = Pattern.compile("(?is)<form\\b([^>]*)>(.*?)</form>");
    private static final Pattern INPUT = Pattern.compile("(?is)<input\\b([^>]*)/?>");
    private static final Pattern ANCHOR = Pattern.compile("(?is)<a\\b([^>]*)>(.*?)</a>");
    private static final Pattern SCRIPT = Pattern.compile("(?is)<script\\b[^>]*>(.*?)</script>");
    private static final Pattern ATTR = Pattern.compile(
            "(?is)([\\w:-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+))");
    private static final Pattern SZAM_RESZ = Pattern.compile("([a-z]+)|(\\d+(?:\\.\\d+)?)");
    private static final Pattern CIKKSZAM_CIMKE = Pattern.compile(
            "(?i)cikk(?:sz[aá]m|szam|k[oó]d)\\s*[:#]?\\s*([A-Za-z0-9][A-Za-z0-9./\\-]{1,40})");
    private static final Pattern KOVETKEZO_LINK = Pattern.compile("(?is)<link\\b([^>]*)>");
    private static final int LISTA_LIMIT = 400;
    private static final double TERMEK_KUSZOB = 0.62;
    private static final double KATEGORIA_KUSZOB = 0.6;

    private ArKereso() {
    }

    public static final class Talalat {
        public final String nev;
        public final String url;
        public final String sku;
        public final Double ar;
        final double egyezes;

        Talalat(String nev, String url, Double ar, double egyezes) {
            this(nev, url, null, ar, egyezes);
        }

        Talalat(String nev, String url, String sku, Double ar, double egyezes) {
            this.nev = nev;
            this.url = url;
            this.sku = sku;
            this.ar = ar;
            this.egyezes = egyezes;
        }
    }

    public static final class Valasztas {
        public final Talalat talalat;
        public final int vizsgalt;
        public final int szurt;

        Valasztas(Talalat talalat, int vizsgalt, int szurt) {
            this.talalat = talalat;
            this.vizsgalt = vizsgalt;
            this.szurt = szurt;
        }
    }

    public static final class BelepesUrlap {
        public final String action;
        public final String torzs;

        BelepesUrlap(String action, String torzs) {
            this.action = action;
            this.torzs = torzs;
        }
    }

    public static BelepesUrlap belepesUrlap(String html, String loginUrl, String userMezo, String jelszoMezo,
            String felhasznalo, String jelszo) {
        String jelszoKulcs = ures(jelszoMezo) ? "password" : jelszoMezo.trim();
        String userKulcs = ures(userMezo) ? "email" : userMezo.trim();
        String action = loginUrl;
        Map<String, String> mezok = new LinkedHashMap<>();
        if (html != null) {
            Matcher formak = FORM.matcher(html);
            while (formak.find()) {
                Map<String, String> formMezok = inputok(formak.group(2));
                if (!jelszoMezo(formak.group(2), jelszoKulcs)) {
                    continue;
                }
                mezok = formMezok;
                String formAction = attr(formak.group(1)).get("action");
                action = abszolut(loginUrl, formAction == null || formAction.isBlank() ? loginUrl : formAction);
                break;
            }
        }
        mezok.put(userKulcs, felhasznalo == null ? "" : felhasznalo);
        mezok.put(jelszoKulcs, jelszo == null ? "" : jelszo);
        return new BelepesUrlap(action, torzs(mezok));
    }

    public static boolean belepettOldal(String html) {
        if (html == null || html.isBlank()) {
            return false;
        }
        String szoveg = normal(html);
        boolean kilepes = szoveg.contains("kijelentkez") || szoveg.contains("kilepes")
                || szoveg.contains("logout") || szoveg.contains("sign out")
                || szoveg.contains("fiokom") || szoveg.contains("my account");
        boolean jelszoMezo = Pattern.compile("(?is)<input\\b[^>]*type\\s*=\\s*['\\\"]password['\\\"]").matcher(html).find();
        return kilepes || !jelszoMezo;
    }

    public static String kategoriaLink(String html, String alapUrl, String kategoriaNev) {
        if (ures(html) || ures(alapUrl) || ures(kategoriaNev)) {
            return null;
        }
        String legjobb = null;
        double legjobbPont = 0;
        int legjobbHossz = 0;
        Matcher linkek = ANCHOR.matcher(html);
        while (linkek.find()) {
            String href = attr(linkek.group(1)).get("href");
            String szoveg = lathatoSzoveg(linkek.group(2));
            if (ures(href) || href.startsWith("#") || href.toLowerCase(Locale.ROOT).startsWith("javascript")) {
                continue;
            }
            if (szoveg.length() < 3) {
                continue;
            }
            double pont = egyezes(kategoriaNev, szoveg);
            if (pont > legjobbPont || (pont == legjobbPont && szoveg.length() > legjobbHossz)) {
                String cim = abszolut(alapUrl, href);
                if (cim != null) {
                    legjobbPont = pont;
                    legjobbHossz = szoveg.length();
                    legjobb = cim;
                }
            }
        }
        return legjobbPont >= KATEGORIA_KUSZOB ? legjobb : null;
    }

    public static Talalat legjobbTermek(String html, String alapUrl, String sajatNev) {
        return azonositas(termekLista(html, alapUrl), sajatNev, null).talalat;
    }

    /**
     * A listaoldal termékei. A cikkszám, ha meg van adva, csak a vele kezdődő cikknévű
     * tételeket hagyja meg; ezek közül a saját terméknév választ. Üres cikkszámnál a
     * teljes lista a saját névvel azonosítódik. Egyetlen cikkszám-találatnál a név
     * egyezése nem kell.
     */
    public static Valasztas azonositas(List<Talalat> jeloltek, String sajatNev, String cikkszam) {
        List<Talalat> forras = jeloltek == null ? List.of() : jeloltek;
        boolean szukites = !ures(cikkszam);
        List<Talalat> kor = new ArrayList<>();
        for (Talalat jelolt : forras) {
            if (jelolt == null || ures(jelolt.nev)) {
                continue;
            }
            if (szukites && !cikkszammalKezdodik(jelolt.nev, jelolt.sku, cikkszam)) {
                continue;
            }
            kor.add(jelolt);
        }
        Talalat legjobb = null;
        for (Talalat jelolt : kor) {
            double pont = egyezes(sajatNev, jelolt.nev);
            Talalat ertekelt = new Talalat(jelolt.nev, jelolt.url, jelolt.sku, jelolt.ar, pont);
            if (legjobb == null || ertekelt.egyezes > legjobb.egyezes
                    || (ertekelt.egyezes == legjobb.egyezes && jobbAr(ertekelt, legjobb))) {
                legjobb = ertekelt;
            }
        }
        if (legjobb != null && legjobb.egyezes >= TERMEK_KUSZOB) {
            return new Valasztas(legjobb, forras.size(), kor.size());
        }
        if (szukites && kor.size() == 1) {
            Talalat egy = kor.get(0);
            return new Valasztas(new Talalat(egy.nev, egy.url, egy.sku, egy.ar, 1), forras.size(), 1);
        }
        return new Valasztas(null, forras.size(), kor.size());
    }

    public static boolean cikkszammalKezdodik(String nev, String sku, String cikkszam) {
        String kulcs = elotag(cikkszam);
        if (kulcs.length() < 2) {
            return false;
        }
        return elotag(nev).startsWith(kulcs) || elotag(sku).startsWith(kulcs);
    }

    public static List<Talalat> termekLista(String html, String alapUrl) {
        List<Talalat> nyers = new ArrayList<>();
        if (!ures(html)) {
            jsonTermekek(html, alapUrl, nyers);
            horgonyTermekek(html, alapUrl, nyers);
        }
        Map<String, Talalat> egyedi = new LinkedHashMap<>();
        for (Talalat jelolt : nyers) {
            if (jelolt == null || ures(jelolt.nev)) {
                continue;
            }
            String kulcs = ures(jelolt.url) ? "nev:" + elotag(jelolt.nev) : jelolt.url;
            Talalat regi = egyedi.get(kulcs);
            if (regi == null) {
                egyedi.put(kulcs, jelolt);
            } else {
                egyedi.put(kulcs, new Talalat(
                        elsoNemUres(regi.nev, jelolt.nev),
                        elsoNemUres(regi.url, jelolt.url),
                        elsoNemUres(regi.sku, jelolt.sku),
                        regi.ar != null ? regi.ar : jelolt.ar,
                        0));
            }
        }
        return new ArrayList<>(egyedi.values());
    }

    public static String kovetkezoOldal(String html, String aktualis) {
        if (ures(html) || ures(aktualis)) {
            return null;
        }
        Matcher linkek = KOVETKEZO_LINK.matcher(html);
        while (linkek.find()) {
            Map<String, String> adat = attr(linkek.group(1));
            if ("next".equalsIgnoreCase(adat.getOrDefault("rel", ""))) {
                String cim = abszolut(aktualis, adat.get("href"));
                if (hasznosKovetkezo(aktualis, cim)) {
                    return cim;
                }
            }
        }
        Matcher horgonyok = ANCHOR.matcher(html);
        while (horgonyok.find()) {
            Map<String, String> adat = attr(horgonyok.group(1));
            String szoveg = normal(lathatoSzoveg(horgonyok.group(2)));
            String rel = adat.getOrDefault("rel", "").toLowerCase(Locale.ROOT);
            boolean next = rel.contains("next") || "kovetkezo".equals(szoveg) || "next".equals(szoveg)
                    || ">>".equals(szoveg) || "»".equals(szoveg.trim()) || "›".equals(szoveg.trim());
            if (!next) {
                continue;
            }
            String cim = abszolut(aktualis, adat.get("href"));
            if (hasznosKovetkezo(aktualis, cim)) {
                return cim;
            }
        }
        return null;
    }

    static double egyezes(String sajat, String bolt) {
        List<String> a = tokenek(sajat);
        List<String> b = tokenek(bolt);
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        if (vanSzam(a) && !szamEgyezik(a, b)) {
            return 0;
        }
        int kozosA = 0;
        for (String token : a) {
            if (benne(token, b)) {
                kozosA++;
            }
        }
        int kozosB = 0;
        for (String token : b) {
            if (benne(token, a)) {
                kozosB++;
            }
        }
        return ((kozosA / (double) a.size()) + (kozosB / (double) b.size())) / 2.0;
    }

    static String elotag(String szoveg) {
        String n = Normalizer.normalize(szoveg == null ? "" : szoveg, Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        n = n.replace('×', 'x').replace('–', '-').replace('—', '-').replace(',', '.');
        return n.replaceAll("[^a-z0-9.]", "");
    }

    private static String cikkszamSzovegbol(String html) {
        Matcher m = CIKKSZAM_CIMKE.matcher(html == null ? "" : html);
        if (!m.find()) {
            return null;
        }
        return lathatoSzoveg(m.group(1));
    }

    private static boolean hasznosKovetkezo(String aktualis, String cim) {
        if (ures(cim) || cim.equals(aktualis)) {
            return false;
        }
        try {
            URI innen = URI.create(aktualis.trim());
            URI oda = URI.create(cim.trim());
            return innen.getHost() != null && innen.getHost().equalsIgnoreCase(oda.getHost());
        } catch (Exception ex) {
            return false;
        }
    }

    private static String elsoNemUres(String a, String b) {
        if (!ures(a)) {
            return a;
        }
        return ures(b) ? null : b;
    }

    private static boolean jobbAr(Talalat uj, Talalat regi) {
        return uj.ar != null && regi.ar == null;
    }

    private static void jsonTermekek(String html, String alapUrl, List<Talalat> cel) {
        Matcher scriptek = SCRIPT.matcher(html);
        while (scriptek.find() && cel.size() < LISTA_LIMIT) {
            String belso = scriptek.group(1).trim();
            if (!belso.contains("Product") && !belso.contains("product")) {
                continue;
            }
            try {
                gyujtJson(JSON.readTree(belso), alapUrl, cel);
            } catch (Exception ignored) {
            }
        }
    }

    private static void gyujtJson(JsonNode node, String alapUrl, List<Talalat> cel) {
        if (node == null || cel.size() >= LISTA_LIMIT) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode gyerek : node) {
                gyujtJson(gyerek, alapUrl, cel);
            }
            return;
        }
        if (!node.isObject()) {
            return;
        }
        if (termekTipus(node)) {
            String nev = node.path("name").asText("");
            String url = abszolut(alapUrl, node.path("url").asText(""));
            String sku = node.path("sku").asText("");
            if (sku.isBlank()) {
                sku = node.path("productID").asText("");
            }
            Double ar = jsonAr(node.get("offers"));
            if (!nev.isBlank()) {
                cel.add(new Talalat(nev, url, sku.isBlank() ? null : sku, ar, 0));
            }
        }
        if (node.has("@graph")) {
            gyujtJson(node.get("@graph"), alapUrl, cel);
        }
    }

    private static boolean termekTipus(JsonNode node) {
        JsonNode tipus = node.get("@type");
        if (tipus == null) {
            return false;
        }
        if (tipus.isArray()) {
            for (JsonNode elem : tipus) {
                if (elem.asText("").toLowerCase(Locale.ROOT).contains("product")) {
                    return true;
                }
            }
            return false;
        }
        return tipus.asText("").toLowerCase(Locale.ROOT).contains("product");
    }

    private static Double jsonAr(JsonNode offers) {
        if (offers == null || offers.isNull()) {
            return null;
        }
        if (offers.isArray()) {
            return offers.isEmpty() ? null : jsonAr(offers.get(0));
        }
        JsonNode ar = offers.get("price");
        if (ar == null || ar.isNull()) {
            ar = offers.get("lowPrice");
        }
        if (ar == null || ar.isNull()) {
            return null;
        }
        return ArLekero.szam(ar.asText());
    }

    private static void horgonyTermekek(String html, String alapUrl, List<Talalat> cel) {
        String scriptNelkul = SCRIPT.matcher(html).replaceAll(" ");
        Matcher linkek = ANCHOR.matcher(scriptNelkul);
        while (linkek.find() && cel.size() < LISTA_LIMIT) {
            String href = attr(linkek.group(1)).get("href");
            String nev = lathatoSzoveg(linkek.group(2));
            if (ures(href) || href.startsWith("#") || href.toLowerCase(Locale.ROOT).startsWith("javascript")) {
                continue;
            }
            if (tokenek(nev).size() < 2) {
                continue;
            }
            int tol = linkek.end();
            int ig = scriptNelkul.indexOf("<a", tol);
            if (ig < 0 || ig > tol + 450) {
                ig = Math.min(scriptNelkul.length(), tol + 450);
            }
            String kornyek = linkek.group(2) + " " + scriptNelkul.substring(tol, ig);
            Double ar = ArLekero.arKinyer(kornyek);
            cel.add(new Talalat(nev, abszolut(alapUrl, href), cikkszamSzovegbol(kornyek), ar, 0));
        }
    }

    private static boolean jelszoMezo(String formBelso, String jelszoKulcs) {
        Matcher inputok = INPUT.matcher(formBelso);
        while (inputok.find()) {
            Map<String, String> adat = attr(inputok.group(1));
            String tipus = adat.getOrDefault("type", "").toLowerCase(Locale.ROOT);
            String nev = adat.getOrDefault("name", "");
            if ("password".equals(tipus) || nev.equalsIgnoreCase(jelszoKulcs)) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, String> inputok(String formBelso) {
        Map<String, String> mezok = new LinkedHashMap<>();
        Matcher inputok = INPUT.matcher(formBelso);
        while (inputok.find()) {
            Map<String, String> adat = attr(inputok.group(1));
            String nev = adat.get("name");
            if (ures(nev)) {
                continue;
            }
            String tipus = adat.getOrDefault("type", "text").toLowerCase(Locale.ROOT);
            if ("submit".equals(tipus) || "button".equals(tipus) || "image".equals(tipus) || "reset".equals(tipus)) {
                continue;
            }
            mezok.put(nev, adat.getOrDefault("value", ""));
        }
        return mezok;
    }

    private static String torzs(Map<String, String> mezok) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> mezo : mezok.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(mezo.getKey(), StandardCharsets.UTF_8));
            sb.append('=');
            sb.append(URLEncoder.encode(mezo.getValue() == null ? "" : mezo.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static Map<String, String> attr(String tag) {
        Map<String, String> adat = new LinkedHashMap<>();
        Matcher m = ATTR.matcher(tag == null ? "" : tag);
        while (m.find()) {
            String ertek = m.group(2) != null ? m.group(2) : m.group(3) != null ? m.group(3) : m.group(4);
            adat.put(m.group(1).toLowerCase(Locale.ROOT), unescape(ertek == null ? "" : ertek));
        }
        return adat;
    }

    static String abszolut(String alap, String href) {
        if (ures(href)) {
            return null;
        }
        String cim = unescape(href.trim());
        if (cim.startsWith("http://") || cim.startsWith("https://")) {
            return cim;
        }
        try {
            URI b = URI.create(alap.trim());
            if (b.getPath() == null || b.getPath().isEmpty()) {
                b = URI.create(alap.trim() + "/");
            }
            return b.resolve(cim).toString();
        } catch (Exception ex) {
            return null;
        }
    }

    private static String lathatoSzoveg(String html) {
        String szoveg = html == null ? "" : html.replaceAll("(?is)<[^>]+>", " ");
        return unescape(szoveg).replaceAll("\\s+", " ").trim();
    }

    private static List<String> tokenek(String szoveg) {
        String normal = normal(szoveg).replaceAll("(\\d),(\\d)", "$1.$2");
        String[] darabok = normal.split("[^a-z0-9.]+");
        List<String> tokenek = new ArrayList<>();
        for (String darab : darabok) {
            if (darab.isBlank() || stop(darab)) {
                continue;
            }
            Matcher resz = SZAM_RESZ.matcher(darab);
            List<String> bontott = new ArrayList<>();
            while (resz.find()) {
                String elem = resz.group();
                if (!elem.isBlank() && !stop(elem)) {
                    bontott.add(elem);
                }
            }
            if (bontott.size() > 1) {
                tokenek.addAll(bontott);
            } else if (!bontott.isEmpty()) {
                tokenek.add(bontott.get(0));
            } else if (darab.length() > 1) {
                tokenek.add(darab);
            }
        }
        return tokenek;
    }

    private static boolean stop(String token) {
        return "es".equals(token) || "az".equals(token) || "egy".equals(token)
                || "db".equals(token) || "darab".equals(token) || "csomag".equals(token);
    }

    private static boolean vanSzam(List<String> tokenek) {
        for (String token : tokenek) {
            if (szam(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean szamEgyezik(List<String> sajat, List<String> bolt) {
        for (String token : sajat) {
            if (szam(token) && !pontosanBenne(token, bolt)) {
                return false;
            }
        }
        return true;
    }

    private static boolean pontosanBenne(String token, List<String> masik) {
        for (String jelolt : masik) {
            if (jelolt.equals(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean szam(String token) {
        for (int i = 0; i < token.length(); i++) {
            if (Character.isDigit(token.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean benne(String token, List<String> masik) {
        for (String jelolt : masik) {
            if (jelolt.equals(token)) {
                return true;
            }
            if (token.length() >= 3 && (jelolt.contains(token) || token.contains(jelolt))) {
                return true;
            }
        }
        return false;
    }

    private static String normal(String szoveg) {
        String n = Normalizer.normalize(szoveg == null ? "" : szoveg, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static String unescape(String szoveg) {
        String s = szoveg.replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">");
        Matcher m = Pattern.compile("&#(\\d+);").matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            int kod = Integer.parseInt(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(Character.toString((char) kod)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static boolean ures(String ertek) {
        return ertek == null || ertek.isBlank();
    }
}
