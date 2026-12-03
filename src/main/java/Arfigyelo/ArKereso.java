package Arfigyelo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
    private static final Pattern SOR = Pattern.compile("(?is)<tr\\b[^>]*>(.*?)</tr>");
    private static final Pattern CELLA = Pattern.compile("(?is)<t[dh]\\b[^>]*>(.*?)</t[dh]>");
    private static final Pattern MERET_PAR = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*[x×*]\\s*(\\d+(?:[.,]\\d+)?)");
    private static final Pattern ELSO_SZAM = Pattern.compile("\\d+(?:[.,]\\d+)?");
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

        public final String atmero;
        public final String hossz;
        public final String kiszereles;
        /** A webshop saját, stabil termékazonosítója, ha a lista tartalmaz ilyet. */
        public final String belsoId;

        Talalat(String nev, String url, Double ar, double egyezes) {
            this(nev, url, null, ar, egyezes);
        }

        Talalat(String nev, String url, String sku, Double ar, double egyezes) {
            this(nev, url, sku, null, null, null, ar, egyezes);
        }

        Talalat(String nev, String url, String sku, String atmero, String hossz, String kiszereles, Double ar, double egyezes) {
            this(nev, url, sku, atmero, hossz, kiszereles, null, ar, egyezes);
        }

        Talalat(String nev, String url, String sku, String atmero, String hossz, String kiszereles, String belsoId,
                Double ar, double egyezes) {
            this.nev = nev;
            this.url = url;
            this.sku = sku;
            this.atmero = atmero;
            this.hossz = hossz;
            this.kiszereles = kiszereles;
            this.belsoId = ures(belsoId) ? null : belsoId.trim();
            this.ar = ar;
            this.egyezes = egyezes;
        }
    }

    public static final class Valasztas {
        public final Talalat talalat;
        public final int vizsgalt;
        public final int szurt;
        /** Csak akkor igaz, ha egyetlen konkrét bolti rekord maradt, hosszabb cikkszámú testvér nélkül. */
        public final boolean egyertelmu;

        Valasztas(Talalat talalat, int vizsgalt, int szurt) {
            this.talalat = talalat;
            this.vizsgalt = vizsgalt;
            this.szurt = szurt;
            this.egyertelmu = talalat != null;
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
     * A lista termékei. Cikkszám esetén a vele kezdődő sorok maradnak, de a cikkszám végére
     * írt márka (például KOELNER) nem esik le: az rövidebb kód nem azonos a hosszabbal.
     * Ár csak akkor választható automatikusan, ha pontosan egy rekord marad, és nincs
     * nála hosszabb cikkszámú testvére. Több találatnál a hívó ellenőrizendőnek jelöli.
     */
    public static Valasztas azonositas(List<Talalat> jeloltek, String sajatNev, String cikkszam) {
        List<Talalat> forras = jeloltek == null ? List.of() : jeloltek;
        boolean szukites = !ures(cikkszam);
        List<Talalat> kor = new ArrayList<>();
        int szurt = 0;
        for (Talalat jelolt : forras) {
            if (jelolt == null || (ures(jelolt.nev) && ures(jelolt.sku))) {
                continue;
            }
            if (szukites && !cikkszammalKezdodik(jelolt.nev, jelolt.sku, cikkszam)) {
                continue;
            }
            szurt++;
            if (meretUtkozik(sajatNev, jelolt)) {
                continue;
            }
            kor.add(jelolt);
        }
        if (kor.size() != 1) {
            return new Valasztas(null, forras.size(), szurt);
        }
        Talalat egy = kor.get(0);
        if (betuvelHosszabbTestver(egy, forras) || betuvelHosszabbAKeresettnel(egy.sku, cikkszam)) {
            return new Valasztas(null, forras.size(), szurt);
        }
        double pont = egyezes(sajatNev, elsoNemUres(egy.nev, egy.sku));
        if (meretEgyezik(sajatNev, egy)) {
            pont = Math.max(pont, 0.9);
        }
        if (pont >= TERMEK_KUSZOB || szukites) {
            return new Valasztas(masolat(egy, szukites ? Math.max(pont, 1) : pont), forras.size(), szurt);
        }
        return new Valasztas(null, forras.size(), szurt);
    }

    /**
     * A már jóváhagyott kapcsolat. Először a belső azonosító, különben a teljes cikkszám
     * pontos egyezése. A rövidebb kód nem helyettesíti a KOELNER-rel végződőt, és ha a
     * mentett rekord nincs a listán, másik termék nem jön vissza.
     */
    public static Talalat kotes(List<Talalat> jeloltek, String belsoId, String teljesCikkszam) {
        List<Talalat> forras = jeloltek == null ? List.of() : jeloltek;
        if (!ures(belsoId)) {
            List<Talalat> talalatok = new ArrayList<>();
            String keresett = belsoId.trim();
            for (Talalat jelolt : forras) {
                if (jelolt != null && keresett.equals(jelolt.belsoId)) {
                    talalatok.add(jelolt);
                }
            }
            return talalatok.size() == 1 ? talalatok.get(0) : null;
        }
        String kulcs = elotag(teljesCikkszam);
        if (kulcs.length() < 2) {
            return null;
        }
        List<Talalat> talalatok = new ArrayList<>();
        for (Talalat jelolt : forras) {
            if (jelolt != null && kulcs.equals(elotag(jelolt.sku))) {
                talalatok.add(jelolt);
            }
        }
        return talalatok.size() == 1 ? talalatok.get(0) : null;
    }

    /**
     * A beírt kód a bolti cikkszámban vagy a megnevezés elején van.
     * A Koelner a KO FS-3525 kódot a névbe írja, a cikkszám mezőbe pedig egy számot.
     * A KO FS így megtalálja a KO FS-3525 és a KO FS-3525 KOELNER sort, a KO FSC-t nem.
     */
    public static boolean cikkszamBenneVan(String nev, String sku, String keresett) {
        String kulcs = elotag(keresett).replace(".", "");
        if (kulcs.length() < 2) {
            return false;
        }
        return kodElejen(nev, kulcs) || kodElejen(sku, kulcs);
    }

    private static boolean kodElejen(String szoveg, String kulcs) {
        if (szoveg == null || szoveg.isBlank()) {
            return false;
        }
        String norm = Normalizer.normalize(szoveg, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replace('×', 'x').replace('–', '-').replace('—', '-').replace(',', '.');
        StringBuilder kod = new StringBuilder();
        boolean[] elvalasztva = new boolean[norm.length() + 1];
        boolean voltElvalaszto = false;
        for (int i = 0; i < norm.length(); i++) {
            char c = norm.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                elvalasztva[kod.length()] = voltElvalaszto;
                kod.append(c);
                voltElvalaszto = false;
            } else {
                voltElvalaszto = true;
            }
        }
        if (!kod.toString().startsWith(kulcs)) {
            return false;
        }
        if (kod.length() == kulcs.length() || !Character.isLetter(kod.charAt(kulcs.length()))) {
            return true;
        }
        return elvalasztva[kulcs.length()];
    }

    public static boolean cikkszammalKezdodik(String nev, String sku, String cikkszam) {
        String kulcs = elotag(cikkszam);
        if (kulcs.length() < 2) {
            return false;
        }
        return elotag(nev).startsWith(kulcs) || skuKoveti(elotag(sku), kulcs);
    }

    /** A cikkszám folytatódhat számmal, betűs végződéssel (KOELNER) nem. */
    private static boolean skuKoveti(String kod, String kulcs) {
        if (kod.isEmpty() || !kod.startsWith(kulcs)) {
            return false;
        }
        if (kod.length() == kulcs.length()) {
            return true;
        }
        return !Character.isLetter(kod.charAt(kulcs.length()));
    }

    private static boolean betuvelHosszabbAKeresettnel(String sku, String cikkszam) {
        String kulcs = elotag(cikkszam);
        String kod = elotag(sku);
        if (kulcs.length() < 2 || kod.length() <= kulcs.length() || !kod.startsWith(kulcs)) {
            return false;
        }
        return Character.isLetter(kod.charAt(kulcs.length()));
    }

    private static boolean betuvelHosszabbTestver(Talalat jelolt, List<Talalat> forras) {
        String kod = elotag(jelolt == null ? null : jelolt.sku);
        if (kod.length() < 2) {
            return false;
        }
        for (Talalat mas : forras) {
            if (mas == null || mas == jelolt) {
                continue;
            }
            String masik = elotag(mas.sku);
            if (masik.length() > kod.length() && masik.startsWith(kod) && Character.isLetter(masik.charAt(kod.length()))) {
                return true;
            }
        }
        return false;
    }

    static String megjelenites(Talalat t) {
        if (t == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        if (!ures(t.sku)) {
            sb.append(t.sku);
        }
        if (!ures(t.nev) && (ures(t.sku) || !elotag(t.nev).startsWith(elotag(t.sku)))) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(t.nev);
        }
        if (!ures(t.atmero) || !ures(t.hossz)) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(ures(t.atmero) ? "" : t.atmero.trim());
            sb.append('×');
            sb.append(ures(t.hossz) ? "" : t.hossz.trim());
        }
        if (!ures(t.kiszereles)) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(t.kiszereles.trim());
        }
        String szoveg = sb.toString().replace("×", "×").trim();
        return szoveg.isEmpty() ? t.nev : szoveg;
    }

    private static List<Talalat> tablaTermekek(String html, String alapUrl) {
        List<Talalat> osszes = new ArrayList<>();
        if (ures(html)) {
            return osszes;
        }
        for (String tabla : levelTablak(html)) {
            if (osszes.size() >= LISTA_LIMIT) {
                break;
            }
            osszes.addAll(tablaSorok(tabla, alapUrl, LISTA_LIMIT - osszes.size()));
        }
        return osszes;
    }

    private static List<String> levelTablak(String html) {
        List<int[]> levelek = new ArrayList<>();
        gyujtLevelTablak(html.toLowerCase(Locale.ROOT), 0, html.length(), levelek);
        List<String> tablak = new ArrayList<>();
        for (int[] tartomany : levelek) {
            tablak.add(html.substring(tartomany[0], tartomany[1]));
        }
        return tablak;
    }

    private static void gyujtLevelTablak(String lower, int tol, int ig, List<int[]> cel) {
        int i = tol;
        while (i < ig) {
            int start = lower.indexOf("<table", i);
            if (start < 0 || start >= ig) {
                return;
            }
            int depth = 1;
            int pos = start + 6;
            int end = -1;
            while (pos < lower.length() && depth > 0) {
                int nyit = lower.indexOf("<table", pos);
                int zar = lower.indexOf("</table", pos);
                if (zar < 0) {
                    return;
                }
                if (nyit >= 0 && nyit < zar) {
                    depth++;
                    pos = nyit + 6;
                } else {
                    depth--;
                    pos = zar + 8;
                    if (depth == 0) {
                        end = pos;
                    }
                }
            }
            if (end > start) {
                int elotte = cel.size();
                gyujtLevelTablak(lower, start + 6, end - 8, cel);
                if (cel.size() == elotte) {
                    cel.add(new int[]{start, end});
                }
            }
            i = end > start ? end : start + 6;
        }
    }

    private static List<Talalat> tablaSorok(String tabla, String alapUrl, int limit) {
        List<List<String>> sorok = new ArrayList<>();
        Matcher sorKeres = SOR.matcher(tabla);
        while (sorKeres.find()) {
            List<String> cellak = new ArrayList<>();
            Matcher cellaKeres = CELLA.matcher(sorKeres.group(1));
            while (cellaKeres.find()) {
                cellak.add(cellaKeres.group(1));
            }
            if (!cellak.isEmpty()) {
                sorok.add(cellak);
            }
        }
        int fejlec = -1;
        Mezo[] terkep = null;
        for (int i = 0; i < sorok.size() && i < 6; i++) {
            Mezo[] jelolt = terkepHtmlbol(sorok.get(i));
            if (hasznosFejlec(jelolt)) {
                fejlec = i;
                terkep = jelolt;
                break;
            }
        }
        if (fejlec < 0 || terkep == null) {
            return List.of();
        }
        List<Talalat> lista = new ArrayList<>();
        for (int i = fejlec + 1; i < sorok.size() && lista.size() < limit; i++) {
            Talalat sor = sorbol(sorok.get(i), terkep, alapUrl);
            if (sor != null) {
                lista.add(sor);
            }
        }
        return lista;
    }

    private static List<Talalat> racsTermekek(String html, String alapUrl) {
        if (ures(html)) {
            return List.of();
        }
        String szoveg = html.replaceAll("(?is)<script\\b[^>]*>.*?</script>", " ")
                .replaceAll("(?is)<style\\b[^>]*>.*?</style>", " ")
                .replaceAll("(?is)<br\\s*/?>", "\n")
                .replaceAll("(?is)</t[dh]>", "\t")
                .replaceAll("(?is)</tr>", "\n")
                .replaceAll("(?is)</(?:div|li|p|h[1-6])>", "\n")
                .replaceAll("(?is)<[^>]+>", " ");
        szoveg = unescape(szoveg).replace('\u00a0', ' ');
        List<String[]> sorok = new ArrayList<>();
        for (String darab : szoveg.split("\\r?\\n")) {
            String[] cellak = darab.trim().split("\\t+|\\s{2,}");
            List<String> tiszta = new ArrayList<>();
            for (String cella : cellak) {
                String ertek = cella.trim();
                if (!ertek.isEmpty()) {
                    tiszta.add(ertek);
                }
            }
            if (!tiszta.isEmpty()) {
                sorok.add(tiszta.toArray(String[]::new));
            }
        }
        for (int i = 0; i < sorok.size(); i++) {
            if (sorok.get(i).length < 2) {
                continue;
            }
            Mezo[] terkep = terkepSzovegbol(sorok.get(i));
            if (erosFejlec(terkep)) {
                return racsHaAr(racsSorok(sorok, i + 1, terkep));
            }
        }
        for (int i = 0; i < sorok.size(); i++) {
            if (sorok.get(i).length != 1 || mezoSzoveg(sorok.get(i)[0]) == null) {
                continue;
            }
            List<String> fejek = new ArrayList<>();
            int j = i;
            while (j < sorok.size() && sorok.get(j).length == 1 && mezoSzoveg(sorok.get(j)[0]) != null) {
                fejek.add(sorok.get(j)[0]);
                j++;
            }
            Mezo[] terkep = terkepSzovegbol(fejek.toArray(String[]::new));
            if (fejek.size() >= 3 && erosFejlec(terkep)) {
                return racsHaAr(racsOszlopok(sorok, j, fejek.size(), terkep));
            }
            i = Math.max(i, j - 1);
        }
        return List.of();
    }

    private static List<Talalat> racsSorok(List<String[]> sorok, int tol, Mezo[] terkep) {
        List<Talalat> lista = new ArrayList<>();
        for (int i = tol; i < sorok.size() && lista.size() < LISTA_LIMIT; i++) {
            if (hasznosFejlec(terkepSzovegbol(sorok.get(i)))) {
                break;
            }
            List<String> cellak = new ArrayList<>();
            for (String cella : sorok.get(i)) {
                cellak.add(cella);
            }
            Talalat sor = sorbol(cellak, terkep, null);
            if (sor != null) {
                lista.add(sor);
            }
        }
        return lista;
    }

    private static List<Talalat> racsOszlopok(List<String[]> sorok, int tol, int oszlop, Mezo[] terkep) {
        List<Talalat> lista = new ArrayList<>();
        int i = tol;
        while (i + oszlop <= sorok.size() && lista.size() < LISTA_LIMIT) {
            List<String> cellak = new ArrayList<>();
            boolean egyseg = true;
            for (int c = 0; c < oszlop; c++) {
                if (sorok.get(i + c).length != 1) {
                    egyseg = false;
                    break;
                }
                cellak.add(sorok.get(i + c)[0]);
            }
            if (!egyseg) {
                break;
            }
            if (hasznosFejlec(terkepSzovegbol(cellak.toArray(String[]::new)))) {
                break;
            }
            Talalat sor = sorbol(cellak, terkep, null);
            if (sor == null) {
                break;
            }
            lista.add(sor);
            i += oszlop;
        }
        return lista;
    }

    private static Talalat sorbol(List<String> cellak, Mezo[] terkep, String alapUrl) {
        String cikk = mezoErtek(cellak, terkep, Mezo.CIKK);
        String nev = mezoErtek(cellak, terkep, Mezo.NEV);
        String atmero = mezoErtek(cellak, terkep, Mezo.ATMERO);
        String hossz = mezoErtek(cellak, terkep, Mezo.HOSSZ);
        String kiszereles = mezoErtek(cellak, terkep, Mezo.KISZER);
        String kartonOszlop = mezoErtek(cellak, terkep, Mezo.KARTON);
        String arCella = mezoNyers(cellak, terkep, Mezo.AR);
        if (ures(nev) && ures(cikk)) {
            return null;
        }
        String url = elsoHref(mezoNyers(cellak, terkep, Mezo.NEV), alapUrl);
        if (url == null) {
            url = elsoHref(mezoNyers(cellak, terkep, Mezo.CIKK), alapUrl);
        }
        String kiszer = kiszerelesKiegeszit(
                ures(kiszereles) ? null : lathatoSzoveg(kiszereles),
                ures(kartonOszlop) ? null : lathatoSzoveg(kartonOszlop),
                ures(nev) ? null : lathatoSzoveg(nev));
        return new Talalat(ures(nev) ? cikk : lathatoSzoveg(nev), url, ures(cikk) ? null : lathatoSzoveg(cikk),
                ures(atmero) ? null : lathatoSzoveg(atmero), ures(hossz) ? null : lathatoSzoveg(hossz),
                kiszer, arCella(arCella), 0);
    }

    private static String mezoErtek(List<String> cellak, Mezo[] terkep, Mezo mezo) {
        String nyers = mezoNyers(cellak, terkep, mezo);
        return nyers == null ? null : lathatoSzoveg(nyers);
    }

    private static String mezoNyers(List<String> cellak, Mezo[] terkep, Mezo mezo) {
        for (int i = 0; i < terkep.length && i < cellak.size(); i++) {
            if (terkep[i] == mezo) {
                return cellak.get(i);
            }
        }
        return null;
    }

    private static Mezo[] terkepHtmlbol(List<String> cellak) {
        return terkepSzovegbol(cellak.toArray(String[]::new));
    }

    private static Mezo[] terkepSzovegbol(String[] cellak) {
        Mezo[] terkep = new Mezo[cellak.length];
        int arIndex = -1;
        int arPont = -1;
        for (int i = 0; i < cellak.length; i++) {
            Mezo mezo = mezoSzoveg(cellak[i]);
            if (mezo == null) {
                continue;
            }
            if (mezo == Mezo.AR) {
                int pont = arPont(cellak[i]);
                if (pont >= arPont) {
                    if (arIndex >= 0) {
                        terkep[arIndex] = null;
                    }
                    arIndex = i;
                    arPont = pont;
                    terkep[i] = Mezo.AR;
                }
                continue;
            }
            boolean foglalt = false;
            for (Mezo meglevo : terkep) {
                if (meglevo == mezo) {
                    foglalt = true;
                    break;
                }
            }
            if (!foglalt) {
                terkep[i] = mezo;
            }
        }
        return terkep;
    }

    private static boolean hasznosFejlec(Mezo[] terkep) {
        if (terkep == null) {
            return false;
        }
        boolean nev = false;
        boolean cikk = false;
        boolean ar = false;
        boolean meret = false;
        int db = 0;
        for (Mezo mezo : terkep) {
            if (mezo == null) {
                continue;
            }
            db++;
            if (mezo == Mezo.NEV) {
                nev = true;
            } else if (mezo == Mezo.CIKK) {
                cikk = true;
            } else if (mezo == Mezo.AR) {
                ar = true;
            } else if (mezo == Mezo.ATMERO || mezo == Mezo.HOSSZ) {
                meret = true;
            }
        }
        return db >= 2 && (nev || cikk) && (ar || meret || cikk);
    }

    private static boolean erosFejlec(Mezo[] terkep) {
        if (!hasznosFejlec(terkep)) {
            return false;
        }
        int db = 0;
        boolean ar = false;
        boolean atmero = false;
        boolean hossz = false;
        for (Mezo mezo : terkep) {
            if (mezo == null) {
                continue;
            }
            db++;
            if (mezo == Mezo.AR) {
                ar = true;
            } else if (mezo == Mezo.ATMERO) {
                atmero = true;
            } else if (mezo == Mezo.HOSSZ) {
                hossz = true;
            }
        }
        return db >= 3 && (ar || (atmero && hossz));
    }

    private static List<Talalat> racsHaAr(List<Talalat> lista) {
        for (Talalat talalat : lista) {
            if (talalat.ar != null) {
                return lista;
            }
        }
        return List.of();
    }

    private static Mezo mezoSzoveg(String szoveg) {
        String k = fejlecKulcs(szoveg);
        if (k.isEmpty() || (k.contains("brutto") && !k.contains("netto"))) {
            return null;
        }
        if (k.contains("cikkszam") || k.equals("cikk") || k.equals("sku") || k.contains("cikksz")) {
            return Mezo.CIKK;
        }
        if (k.contains("megnevez") || k.contains("termeknev") || k.equals("nev") || k.equals("termek")) {
            return Mezo.NEV;
        }
        if (k.contains("atmero")) {
            return Mezo.ATMERO;
        }
        if (k.contains("hossz")) {
            return Mezo.HOSSZ;
        }
        if (k.contains("kiszer") || k.contains("csomagol")) {
            return Mezo.KISZER;
        }
        if (k.contains("karton") || k.equals("gyujto") || k.contains("gyujtome")) {
            return Mezo.KARTON;
        }
        if (k.contains("egysegar") || k.contains("nettoar") || (k.contains("netto") && k.contains("ar")) || k.equals("ar")) {
            return Mezo.AR;
        }
        return null;
    }

    private static int arPont(String szoveg) {
        String k = fejlecKulcs(szoveg);
        int pont = 0;
        if (k.contains("egysegar")) {
            pont += 4;
        }
        if (k.contains("netto")) {
            pont += 3;
        }
        if (k.equals("ar")) {
            pont += 2;
        }
        return pont;
    }

    private static String fejlecKulcs(String szoveg) {
        return normal(lathatoSzoveg(szoveg)).replaceAll("[^a-z0-9]", "");
    }

    private static Double arCella(String cella) {
        if (ures(cella)) {
            return null;
        }
        String szoveg = lathatoSzoveg(cella);
        Double ar = ArLekero.arKinyer(szoveg);
        if (ar != null) {
            return ar;
        }
        return ArLekero.szam(szoveg.replace("Ft", "").replace("HUF", "").trim());
    }

    private static String elsoHref(String cella, String alapUrl) {
        if (ures(cella) || ures(alapUrl)) {
            return null;
        }
        Matcher link = ANCHOR.matcher(cella);
        if (!link.find()) {
            return null;
        }
        String href = attr(link.group(1)).get("href");
        if (ures(href) || href.startsWith("#") || href.toLowerCase(Locale.ROOT).startsWith("javascript")) {
            return null;
        }
        return abszolut(alapUrl, href);
    }

    private static Talalat masolat(Talalat t, double pont) {
        return new Talalat(t.nev, t.url, t.sku, t.atmero, t.hossz, t.kiszereles, t.belsoId, t.ar, pont);
    }

    private static boolean meretUtkozik(String sajat, Talalat jelolt) {
        Meret a = meretSzovegbol(sajat);
        Meret b = sorMerete(jelolt);
        return a != null && b != null && !a.egyezik(b);
    }

    private static boolean meretEgyezik(String sajat, Talalat jelolt) {
        Meret a = meretSzovegbol(sajat);
        Meret b = sorMerete(jelolt);
        return a != null && b != null && a.egyezik(b);
    }

    private static Meret sorMerete(Talalat jelolt) {
        Double atmero = elsoMeretSzam(jelolt.atmero);
        Double hossz = elsoMeretSzam(jelolt.hossz);
        if (atmero != null && hossz != null) {
            return new Meret(atmero, hossz);
        }
        return meretSzovegbol(jelolt.nev);
    }

    private static Meret meretSzovegbol(String szoveg) {
        if (ures(szoveg)) {
            return null;
        }
        Matcher m = MERET_PAR.matcher(szoveg);
        if (!m.find()) {
            return null;
        }
        Double atmero = ArLekero.szam(m.group(1));
        Double hossz = ArLekero.szam(m.group(2));
        if (atmero == null || hossz == null) {
            return null;
        }
        return new Meret(atmero, hossz);
    }

    private static Double elsoMeretSzam(String szoveg) {
        if (ures(szoveg)) {
            return null;
        }
        Matcher m = ELSO_SZAM.matcher(szoveg);
        if (!m.find()) {
            return null;
        }
        return ArLekero.szam(m.group());
    }

    private enum Mezo {
        CIKK, NEV, ATMERO, HOSSZ, KISZER, KARTON, AR
    }

    private static final class Meret {
        final double atmero;
        final double hossz;

        Meret(double atmero, double hossz) {
            this.atmero = atmero;
            this.hossz = hossz;
        }

        boolean egyezik(Meret mas) {
            return Math.abs(atmero - mas.atmero) < 0.051 && Math.abs(hossz - mas.hossz) < 0.051;
        }
    }

    public static List<Talalat> termekLista(String html, String alapUrl) {
        List<Talalat> ismert = ismertBolt(html, alapUrl);
        if (!ismert.isEmpty()) {
            return ismert;
        }
        List<Talalat> tabla = tablaTermekek(html, alapUrl);
        if (!tabla.isEmpty()) {
            return tabla;
        }
        List<Talalat> racs = racsTermekek(html, alapUrl);
        if (!racs.isEmpty()) {
            return racs;
        }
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
                        elsoNemUres(regi.atmero, jelolt.atmero),
                        elsoNemUres(regi.hossz, jelolt.hossz),
                        elsoNemUres(regi.kiszereles, jelolt.kiszereles),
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

    private static String elsoNemUres(String a, String b, String c) {
        return elsoNemUres(elsoNemUres(a, b), c);
    }

    private static String elsoNemUres(String a, String b, String c, String d) {
        return elsoNemUres(elsoNemUres(a, b, c), d);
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
        Matcher hex = Pattern.compile("&#x([0-9a-fA-F]+);").matcher(s);
        StringBuilder hexSb = new StringBuilder();
        while (hex.find()) {
            int kod = Integer.parseInt(hex.group(1), 16);
            hex.appendReplacement(hexSb, Matcher.quoteReplacement(Character.toString((char) kod)));
        }
        hex.appendTail(hexSb);
        s = hexSb.toString();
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

    /**
     * A Koelner és a BaloBau kategóriaoldalának gyűjtőlistája. A sorok nem a HTML-ben vannak,
     * hanem a data-moduledata utáni ListTermekek válaszban.
     */
    public static final class Gyujto {
        public final String cid;
        public final String afakulcs;
        public final String columnList;
        public final String jellemzoIDs;
        public final Integer atmeroIndex;
        public final Integer hosszIndex;

        Gyujto(String cid, String afakulcs, String columnList, String jellemzoIDs, Integer atmeroIndex, Integer hosszIndex) {
            this.cid = cid;
            this.afakulcs = afakulcs;
            this.columnList = columnList;
            this.jellemzoIDs = jellemzoIDs;
            this.atmeroIndex = atmeroIndex;
            this.hosszIndex = hosszIndex;
        }
    }

    private static final Pattern GYUJTO = Pattern.compile(
            "(?is)class=\"GyujtoListaData\"[^>]*data-moduledata=\"([^\"]+)\"");
    private static final Pattern GYUJTO_FORDITVA = Pattern.compile(
            "(?is)data-moduledata=\"([^\"]+)\"[^>]*class=\"GyujtoListaData\"");
    private static final Pattern AR_TOKEN = Pattern.compile(
            "-?\\d[\\d\\s\\u00a0.]*(?:,\\d+)?|-?\\d[\\d\\s\\u00a0,]*(?:\\.\\d+)?");
    private static final Pattern VISIMPEX_CIKK = Pattern.compile("([0-9]{3}(?:-[0-9A-Za-z]+)+)");
    /** „1000 db/doboz”, „1000 db/dob.”. */
    private static final Pattern DOBOZ = Pattern.compile(
            "(?i)(\\d+(?:[.\\s\\u00a0\\u202f]\\d+)*)\\s*db\\.?\\s*/\\s*dob(?:oz)?\\.?");
    /** Pl. „15000 db/karton”, „12.000 db/kart”, „16e/karton”, „12e db./karton”, „8e./karton”. */
    private static final Pattern KARTON_DB = Pattern.compile(
            "(?i)(\\d+(?:[.\\s\\u00a0\\u202f]\\d+)*)\\s*db\\.?\\s*/\\s*kart(?:on)?");
    private static final Pattern KARTON_EZER = Pattern.compile(
            "(?i)(\\d+(?:[.,]\\d+)?)\\s*e\\.?\\s*(?:db\\.?)?\\s*/\\s*kart(?:on)?");
    /** BaloBau katalógus: „20 000 db/krt”. */
    private static final Pattern KARTON_KRT = Pattern.compile(
            "(?i)(\\d+(?:[.\\s\\u00a0\\u202f]\\d+)*)\\s*db\\.?\\s*/\\s*krt\\b");
    /** BaloBau web: „Karton mennyiség: 20000 db / Karton”, „600 fm / Karton”. */
    private static final Pattern KARTON_MENNY = Pattern.compile(
            "(?i)Karton\\s+mennyis[eé]g\\s*:?\\s*(\\d+(?:[.\\s\\u00a0\\u202f]\\d+)*)\\s*(?:db|fm)?\\s*/\\s*Karton");
    /** Visimpex Csomagolás oszlop: „16 doboz/karton”, „2 dob./karton” (db = dobozméret × ez). */
    private static final Pattern KARTON_DOBOZ = Pattern.compile(
            "(?i)(\\d+(?:[.\\s\\u00a0\\u202f]\\d+)*)\\s*dob(?:oz)?\\.?\\s*/\\s*kart(?:on)?");

    public static Gyujto gyujtoModul(String html) {
        if (ures(html)) {
            return null;
        }
        Matcher m = GYUJTO.matcher(html);
        if (!m.find()) {
            m = GYUJTO_FORDITVA.matcher(html);
            if (!m.find()) {
                return null;
            }
        }
        try {
            JsonNode node = JSON.readTree(unescape(m.group(1)));
            String cid = jsonSzoveg(node.get("cid"));
            if (ures(cid)) {
                return null;
            }
            Integer atmero = null;
            Integer hossz = null;
            for (JsonNode oszlop : node.path("columns")) {
                String data = oszlop.path("data").asText("");
                if (!data.startsWith("jellemzo.")) {
                    continue;
                }
                int index;
                try {
                    index = Integer.parseInt(data.substring("jellemzo.".length()));
                } catch (NumberFormatException ex) {
                    continue;
                }
                String nev = fejlecKulcs(oszlop.path("name").asText(""));
                if (atmero == null && nev.contains("atmero")) {
                    atmero = index;
                } else if (hossz == null && nev.contains("hossz")) {
                    hossz = index;
                }
            }
            return new Gyujto(cid, jsonSzoveg(node.get("afakulcs")), jsonSzoveg(node.get("columnList")),
                    jsonSzoveg(node.get("jellemzoIDs")), atmero, hossz);
        } catch (Exception ex) {
            return null;
        }
    }

    public static String gyujtoTorzs(Gyujto gyujto) {
        String afa = ures(gyujto.afakulcs) ? "1.27" : gyujto.afakulcs;
        String oszlopok = ures(gyujto.columnList) ? "[]" : gyujto.columnList;
        String ids = ures(gyujto.jellemzoIDs) ? "[]" : gyujto.jellemzoIDs;
        return "cid=" + URLEncoder.encode(gyujto.cid, StandardCharsets.UTF_8)
                + "&afakulcs=" + URLEncoder.encode(afa, StandardCharsets.UTF_8)
                + "&columnList=" + URLEncoder.encode(oszlopok, StandardCharsets.UTF_8)
                + "&jellemzoIDs=" + URLEncoder.encode(ids, StandardCharsets.UTF_8);
    }

    public static List<Talalat> gyujtoTetelek(String json, Gyujto gyujto, String oldalUrl) {
        List<Talalat> lista = new ArrayList<>();
        if (ures(json) || gyujto == null) {
            return lista;
        }
        try {
            JsonNode items = JSON.readTree(json).path("Data").path("items");
            if (!items.isArray()) {
                return lista;
            }
            for (JsonNode item : items) {
                if (lista.size() >= LISTA_LIMIT) {
                    break;
                }
                String nev = jsonSzoveg(item.get("megnevezes"));
                if (ures(nev)) {
                    nev = jsonSzoveg(item.get("TEXT"));
                }
                String sku = jsonSzoveg(item.get("cikkszam"));
                if (ures(nev) && ures(sku)) {
                    continue;
                }
                String atmero = jellemzo(item.get("jellemzo"), gyujto.atmeroIndex);
                String hossz = jellemzo(item.get("jellemzo"), gyujto.hosszIndex);
                Double ar = jsonArTobb(item, "netto", "ar-value", "ar");
                String termekNev = ures(nev) ? sku : nev;
                String kiszer = kiszerelesKiegeszit(uresJson(item.get("kiszereles")), termekNev);
                lista.add(new Talalat(termekNev, cikkszamUrl(oldalUrl, sku), ures(sku) ? null : sku,
                        ures(atmero) ? null : atmero, ures(hossz) ? null : hossz,
                        kiszer, jsonBelsoId(item), ar, 0));
            }
        } catch (Exception ex) {
            return lista;
        }
        return lista;
    }

    /**
     * A Visimpex CikkKereses JSON válaszából. A belépett partner nettó ára a KEDVARNETTO,
     * ha az üres, a listaár jön. A termékoldalon a JS-es ár helyett ezt használjuk.
     */
    public static List<Talalat> visimpexKereses(String json, String alapUrl) {
        List<Talalat> lista = new ArrayList<>();
        if (ures(json)) {
            return lista;
        }
        try {
            JsonNode gyoker = JSON.readTree(json);
            JsonNode rows = gyoker.path("Rows");
            if (!rows.isArray()) {
                rows = gyoker.path("rows");
            }
            if (!rows.isArray()) {
                rows = gyoker.path("Data").path("Rows");
            }
            if (!rows.isArray()) {
                return lista;
            }
            for (JsonNode row : rows) {
                if (lista.size() >= LISTA_LIMIT) {
                    break;
                }
                // Családfej (CIKKID < 0): a rendelhető változatok Table / KosarbaAdatok.Table alatt vannak.
                JsonNode valtozatok = visimpexValtozatSorok(row);
                if (valtozatok != null && valtozatok.isArray() && valtozatok.size() > 0) {
                    for (JsonNode valtozat : valtozatok) {
                        if (lista.size() >= LISTA_LIMIT) {
                            break;
                        }
                        Talalat t = visimpexTalalat(valtozat, row, alapUrl);
                        if (t != null) {
                            lista.add(t);
                        }
                    }
                    continue;
                }
                Talalat t = visimpexTalalat(row, null, alapUrl);
                if (t != null) {
                    lista.add(t);
                }
            }
        } catch (Exception ex) {
            return lista;
        }
        return lista;
    }

    /** Table, vagy KosarbaAdatok.Table — a pozitív CIKKID-s eladható sorok. */
    private static JsonNode visimpexValtozatSorok(JsonNode row) {
        if (row == null) {
            return null;
        }
        JsonNode table = row.get("Table");
        if (table != null && table.isArray() && table.size() > 0) {
            return table;
        }
        JsonNode ka = row.get("KosarbaAdatok");
        if (ka != null && ka.isObject()) {
            table = ka.get("Table");
            if (table != null && table.isArray() && table.size() > 0) {
                return table;
            }
        }
        return null;
    }

    private static Talalat visimpexTalalat(JsonNode forras, JsonNode szulo, String alapUrl) {
        if (forras == null || forras.isNull()) {
            return null;
        }
        String nev = elsoNemUres(jsonSzoveg(forras.get("CIKKNEV")),
                szulo == null ? "" : jsonSzoveg(szulo.get("CIKKNEV")));
        String sku = jsonSzoveg(forras.get("CIKKSZAM"));
        if (ures(nev) && ures(sku)) {
            return null;
        }
        Double ar = jsonArTobb(forras, "KEDVARNETTO", "ar_kedvar", "LISTAARNETTO", "KEDVAR");
        if (ar == null && szulo != null) {
            ar = jsonArTobb(szulo, "KEDVARNETTO", "ar_kedvar", "LISTAARNETTO", "KEDVAR");
        }
        String urlNyers = elsoNemUres(jsonSzoveg(forras.get("URL")),
                szulo == null ? "" : jsonSzoveg(szulo.get("URL")));
        String url = abszolut(alapUrl, urlNyers);
        String belso = visimpexPozitivCikkId(forras);
        // ME/ar_me gyakran csak „db”; a tényleges dobozméret a MESTRING-ben van.
        // Ne nyeljük el a MESTRING-et, ha ME=„db” az első nemüres mező.
        String meString = jsonSzoveg(forras.get("MESTRING"));
        String me = elsoNemUres(jsonSzoveg(forras.get("ME")), jsonSzoveg(forras.get("ar_me")));
        String dobozMezo = elsoNemUres(jsonSzoveg(forras.get("DOBOZ")), jsonSzoveg(forras.get("Doboz")));
        String gyujtoMe = elsoNemUres(jsonSzoveg(forras.get("GYUJTOMESTRING")),
                jsonSzoveg(forras.get("GyujtoMeString")), jsonSzoveg(forras.get("GYUJTOME")),
                jsonSzoveg(forras.get("GyujtoMe")));
        String kiszer = null;
        if (vanCsomagolasMennyiseg(meString)) {
            kiszer = meString;
        } else if (!ures(dobozMezo) && dobozMezo.trim().matches("\\d+")) {
            kiszer = dobozMezo.trim() + " db/doboz";
        } else if (!ures(meString)) {
            kiszer = meString;
        } else if (!ures(me) && !me.equalsIgnoreCase("db") && !me.equalsIgnoreCase("doboz")) {
            // ME=„db”/„doboz” önmagában nem csomagolás; a Csomagolás oszlop / MESTRING kell.
            kiszer = me;
        }
        String termekNev = ures(nev) ? sku : nev;
        kiszer = kiszerelesKiegeszit(kiszer, gyujtoMe);
        String atmero = null;
        String hossz = null;
        Matcher par = MERET_PAR.matcher(ures(nev) ? "" : nev);
        if (par.find()) {
            atmero = par.group(1);
            hossz = par.group(2);
        }
        return new Talalat(termekNev, url, ures(sku) ? null : sku, atmero, hossz,
                kiszer, ures(belso) ? null : belso, ar, 0);
    }

    /**
     * Visimpex: a családfej CIKKID negatív (pl. -4622), a kosárba a pozitív változat kell
     * (KosarbaAdatok.CIKKID / Table.CIKKID, pl. 4622).
     */
    static String visimpexPozitivCikkId(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        JsonNode ka = node.get("KosarbaAdatok");
        if (ka != null && ka.isObject()) {
            String kaId = pozitivCikkIdSzoveg(jsonSzoveg(ka.get("CIKKID")));
            if (!ures(kaId)) {
                return kaId;
            }
        }
        for (String mezo : new String[]{"CIKKID", "CikkID", "CikkId", "cikkid"}) {
            String id = pozitivCikkIdSzoveg(jsonSzoveg(node.get(mezo)));
            if (!ures(id)) {
                return id;
            }
        }
        return null;
    }

    /**
     * Üres / 0 → null. Pozitív megmarad.
     * Családfej (−N, tipikusan kis |N|) → +N.
     * GetKosar oldal-CIKKID (pl. −343835) NEM fordítható abszolútra — az nem eladható cikk.
     */
    static String pozitivCikkIdSzoveg(String nyers) {
        if (ures(nyers)) {
            return null;
        }
        String t = nyers.trim();
        try {
            long v = Long.parseLong(t);
            if (v > 0) {
                return Long.toString(v);
            }
            // Családfej (−N): a rendelhető változat gyakran +N, de csak „kis” id-knél.
            // Nagy abszolút érték = termékoldal / CSALADID, nem KA.CIKKID.
            if (v < 0 && -v < 100_000L) {
                return Long.toString(-v);
            }
            return null;
        } catch (NumberFormatException ex) {
            return "0".equals(t) ? null : t;
        }
    }

    /**
     * Van-e Visimpex tétel Csomagolás nélkül (üres kiszerelés), vagy dobozmérettel
     * karton nélkül. Üres kiszerelés is hiány: a CikkKereses ME=„doboz” önmagában nem csomagolás.
     */
    public static boolean visimpexCsomagolasHianyos(List<Talalat> tetelek) {
        if (tetelek == null || tetelek.isEmpty()) {
            return true;
        }
        boolean vanErvenyes = false;
        for (Talalat tetel : tetelek) {
            if (tetel == null) {
                continue;
            }
            vanErvenyes = true;
            if (!vanCsomagolasMennyiseg(tetel.kiszereles)) {
                return true;
            }
            Integer karton = kartonDb(tetel.kiszereles);
            if (karton != null && karton > 1) {
                continue;
            }
            Integer doboz = kiszerelesDb(tetel.kiszereles);
            if (doboz != null && doboz > 1) {
                // Doboz megvan, karton sor még nincs — próbáljuk a családoldalt / API-t.
                return true;
            }
            if (tetel.kiszereles != null && tetel.kiszereles.toLowerCase(Locale.ROOT).contains("doboz/karton")
                    && (doboz == null || doboz <= 1)) {
                return true;
            }
        }
        return !vanErvenyes;
    }

    /**
     * A családoldal HTML Csomagolás celláit SKU/belső ID szerint ráírja az áras listára.
     * Nem dobja el a már megtalált nettó árat; hiányzó SKU-kat a HTML-ből pótolja.
     */
    public static List<Talalat> visimpexCsomagolasFeltolt(List<Talalat> cel, List<Talalat> htmlForras) {
        List<Talalat> forras = htmlForras == null ? List.of() : htmlForras;
        if (forras.isEmpty()) {
            return cel == null ? new ArrayList<>() : new ArrayList<>(cel);
        }
        if (cel == null || cel.isEmpty()) {
            return new ArrayList<>(forras);
        }
        Map<String, Talalat> htmlSku = new LinkedHashMap<>();
        Map<String, Talalat> htmlBelso = new LinkedHashMap<>();
        for (Talalat html : forras) {
            if (html == null) {
                continue;
            }
            if (!ures(html.sku)) {
                htmlSku.merge(elotag(html.sku), html, ArKereso::gazdagabbTalalat);
            }
            if (!ures(html.belsoId)) {
                htmlBelso.merge(html.belsoId.trim(), html, ArKereso::gazdagabbTalalat);
            }
        }
        List<Talalat> ki = new ArrayList<>();
        Set<String> latott = new HashSet<>();
        for (Talalat tetel : cel) {
            if (tetel == null) {
                continue;
            }
            Talalat html = null;
            if (!ures(tetel.sku)) {
                html = htmlSku.get(elotag(tetel.sku));
            }
            if (html == null && !ures(tetel.belsoId)) {
                html = htmlBelso.get(tetel.belsoId.trim());
                if (html != null && !ures(tetel.sku) && !ures(html.sku)
                        && !elotag(html.sku).equals(elotag(tetel.sku))) {
                    html = null;
                }
            }
            if (html == null) {
                ki.add(tetel);
                if (!ures(tetel.sku)) {
                    latott.add(elotag(tetel.sku));
                }
                continue;
            }
            // Egy ténylegesen megtalált változatsor az irányadó akkor is,
            // ha a bolt csak db/doboz adatot ír ki, vagy üresen hagyja a cellát.
            String kiszer = html.kiszereles;
            String sku = elsoNemUres(tetel.sku, html.sku);
            String belso = elsoNemUres(html.belsoId, tetel.belsoId);
            Double ar = tetel.ar != null ? tetel.ar : html.ar;
            ki.add(new Talalat(elsoNemUres(tetel.nev, html.nev), elsoNemUres(tetel.url, html.url),
                    ures(sku) ? null : sku,
                    elsoNemUres(tetel.atmero, html.atmero), elsoNemUres(tetel.hossz, html.hossz),
                    kiszer, ures(belso) ? null : belso, ar, Math.max(tetel.egyezes, html.egyezes)));
            if (!ures(sku)) {
                latott.add(elotag(sku));
            }
        }
        for (Talalat html : forras) {
            if (html == null || ures(html.sku) || !latott.add(elotag(html.sku))) {
                continue;
            }
            if (!vanCsomagolasMennyiseg(html.kiszereles) && html.ar == null) {
                continue;
            }
            ki.add(html);
        }
        return ki;
    }

    /**
     * A HTML-ből kiolvasott Visimpex tételekhez a keresőből jövő nettó árakat írja be
     * a cikkszám alapján. A Csomagolás oszlop (HTML) mindig megmarad; üres HTML-listánál
     * a kereső találatai maradnak.
     */
    public static List<Talalat> visimpexArakkal(List<Talalat> htmlTetelek, List<Talalat> kereses) {
        List<Talalat> forras = htmlTetelek == null ? List.of() : htmlTetelek;
        List<Talalat> arak = kereses == null ? List.of() : kereses;
        if (forras.isEmpty()) {
            return arasosEgyedi(arak);
        }
        if (arak.isEmpty()) {
            return new ArrayList<>(forras);
        }
        Map<String, Talalat> arMap = new LinkedHashMap<>();
        Map<String, Talalat> arBelsoMap = new LinkedHashMap<>();
        for (Talalat ar : arak) {
            if (ar == null) {
                continue;
            }
            // Ár nélküli találat is kell: a GYUJTOMESTRING gyakran csak a keresőben van.
            if (!ures(ar.sku)) {
                arMap.merge(elotag(ar.sku), ar, ArKereso::gazdagabbTalalat);
            }
            if (!ures(ar.belsoId)) {
                arBelsoMap.merge(ar.belsoId.trim(), ar, ArKereso::gazdagabbTalalat);
            }
        }
        List<Talalat> cel = new ArrayList<>();
        boolean vanAr = false;
        boolean htmlCsomagolas = false;
        for (Talalat tetel : forras) {
            if (tetel == null) {
                continue;
            }
            if (vanCsomagolasMennyiseg(tetel.kiszereles)) {
                htmlCsomagolas = true;
            }
            Talalat ar = null;
            if (!ures(tetel.sku)) {
                ar = arMap.get(elotag(tetel.sku));
            }
            if (ar == null && !ures(tetel.belsoId)) {
                ar = arBelsoMap.get(tetel.belsoId.trim());
                if (ar != null && !ures(tetel.sku) && !ures(ar.sku)
                        && !elotag(tetel.sku).equals(elotag(ar.sku))) {
                    ar = null;
                }
            }
            if (ar == null) {
                // Nincs egyező keresősor: a Csomagolás oszlop HTML-je akkor is megmarad.
                if (tetel.ar != null) {
                    vanAr = true;
                }
                cel.add(tetel);
                continue;
            }
            // HTML-ből hiányzó teljes cikkszámot a kereső CIKKSZAM mezőjéből pótoljuk.
            // Csomagolás: a termékoldal Csomagolás oszlopa az elsődleges; az API csak
            // akkor egészíti ki, ha ott tényleg gazdagabb (MESTRING/GYUJTOMESTRING).
            String sku = elsoNemUres(tetel.sku, ar.sku);
            String belso = elsoNemUres(tetel.belsoId, ar.belsoId);
            String kiszer = csomagolasOszlopElsodleges(tetel.kiszereles, ar.kiszereles);
            Double arErtek = tetel.ar != null ? tetel.ar : ar.ar;
            if (arErtek != null) {
                vanAr = true;
            }
            cel.add(new Talalat(tetel.nev, elsoNemUres(tetel.url, ar.url),
                    ures(sku) ? null : sku, tetel.atmero, tetel.hossz, kiszer, ures(belso) ? null : belso,
                    arErtek, tetel.egyezes));
        }
        // Ha a HTML-ben van Csomagolás oszlop (db/doboz vagy karton), soha ne cseréljük
        // API-only ME=„doboz” sorokra. Üres/csomagolás nélküli HTML-nél marad a kereső.
        if (!vanAr && !htmlCsomagolas) {
            List<Talalat> arasos = arasosEgyedi(arak);
            if (!arasos.isEmpty()) {
                return arasos;
            }
        }
        return cel;
    }

    /**
     * Visimpex Csomagolás oszlop elsőbbsége: ha a HTML-ben van db/doboz vagy karton adat,
     * azt tartjuk; az API csak hiányzó karton/doboz pótlására szolgál.
     */
    static String csomagolasOszlopElsodleges(String htmlKiszereles, String apiKiszereles) {
        boolean htmlVan = vanCsomagolasMennyiseg(htmlKiszereles);
        boolean apiVan = vanCsomagolasMennyiseg(apiKiszereles);
        if (htmlVan && (!apiVan || kartonDb(htmlKiszereles) != null
                || (dobozDb(htmlKiszereles) != null && dobozDb(apiKiszereles) != null
                    && !dobozDb(htmlKiszereles).equals(dobozDb(apiKiszereles))))) {
            return htmlKiszereles;
        }
        if (!htmlVan && apiVan) {
            return kiszerelesKiegeszit(apiKiszereles);
        }
        return leggazdagabbKiszereles(htmlKiszereles, apiKiszereles);
    }

    /** Van-e kiolvasható db/doboz vagy karton mennyiség a szövegben. */
    public static boolean vanCsomagolasMennyiseg(String kiszereles) {
        if (ures(kiszereles)) {
            return false;
        }
        if (kiszerelesDb(kiszereles) != null) {
            return true;
        }
        if (kartonDb(kiszereles) != null) {
            return true;
        }
        return dobozPerKarton(kiszereles) != null;
    }

    /**
     * Jóváhagyáskor a kijelölt változat Csomagolás cellája az elsődleges.
     * Ha abban van db/doboz vagy karton, a saját terméknév (pl. másik méret 8e/karton
     * szövege) nem egészítheti / írhatja felül — sibling SKU szennyezés ellen.
     */
    public static String kiszerelesJovahagyashoz(String sorKiszereles, String boltiNev, String sajatNev) {
        if (vanCsomagolasMennyiseg(sorKiszereles)) {
            return kiszerelesKiegeszit(sorKiszereles);
        }
        String kiegeszitett = kiszerelesKiegeszit(sorKiszereles, boltiNev, sajatNev);
        if (!ures(kiegeszitett)) {
            return kiegeszitett;
        }
        return ures(sorKiszereles) ? null : sorKiszereles.trim();
    }

    /**
     * Karton db a Csomagolás/kiszerelés mezőből. Ha a kiszerelésben van csomagolás adat,
     * csak abból számol (null, ha csak db/doboz van, karton sor nélkül) — a névbe írt
     * 8e/karton nem öröklődik másik SKU-ról.
     */
    public static Integer kartonDbCsomagolasElsodleges(String kiszereles, String... nevFallback) {
        if (vanCsomagolasMennyiseg(kiszereles)) {
            Integer db = kartonDb(kiszereles);
            return db != null && db > 0 ? db : null;
        }
        Integer db = kartonDb(osszefuzSzovegek(kiszereles, nevFallback));
        return db != null && db > 0 ? db : null;
    }

    private static List<Talalat> arasosEgyedi(List<Talalat> arak) {
        List<Talalat> cel = new ArrayList<>();
        Set<String> latott = new HashSet<>();
        for (Talalat ar : arak) {
            if (ar == null || ar.ar == null) {
                continue;
            }
            String kulcs = ures(ar.sku) ? "nev:" + elotag(ar.nev) : elotag(ar.sku);
            if (!latott.add(kulcs)) {
                continue;
            }
            cel.add(ar);
        }
        return cel;
    }

    public static String vectorUzenet(String json) {
        try {
            JsonNode node = JSON.readTree(json == null ? "" : json);
            JsonNode success = node.get("Success");
            boolean ok = false;
            if (success != null && !success.isNull()) {
                if (success.isBoolean()) {
                    ok = success.booleanValue();
                } else if (success.isNumber()) {
                    ok = success.intValue() == 1;
                } else {
                    String szoveg = success.asText("");
                    ok = "1".equals(szoveg) || "true".equalsIgnoreCase(szoveg);
                }
            }
            if (!ok) {
                String alert = node.path("Alert").asText("").trim();
                return alert.isEmpty() ? "Sikertelen belépés." : alert;
            }
            if (node.path("Data").path("JELSZOTKELLVALTOZTATNI").asBoolean(false)) {
                return "A shop jelszóváltoztatást kér. Lépj be egyszer böngészőben, utána itt újra próbálhatod.";
            }
            return null;
        } catch (Exception ex) {
            return "A belépés válasza nem JSON.";
        }
    }

    private static List<Talalat> ismertBolt(String html, String alapUrl) {
        if (ures(html)) {
            return List.of();
        }
        List<Talalat> visimpex = visimpexTermekSorok(html, alapUrl);
        if (!visimpex.isEmpty()) {
            return visimpex;
        }
        List<Talalat> balo = balobauKartyak(html, alapUrl);
        if (!balo.isEmpty()) {
            return balo;
        }
        List<Talalat> unas = unasKartyak(html, alapUrl);
        if (!unas.isEmpty()) {
            return unas;
        }
        return onlinevillKartyak(html, alapUrl);
    }

    static List<Talalat> visimpexTermekSorok(String html, String alapUrl) {
        return html.contains("variant-item")
                ? visimpexValtozatok(html, alapUrl) : visimpexEgyTermek(html, alapUrl);
    }

    private static List<Talalat> visimpexValtozatok(String html, String alapUrl) {
        List<Talalat> lista = new ArrayList<>();
        for (String blokk : blokkok(html, "variant-item")) {
            if (lista.size() >= LISTA_LIMIT) {
                break;
            }
            Map<String, String> sorAttr = attr(blokk.substring(0, blokk.indexOf('>') + 1));
            if (sorAttr.containsKey("v-for")) {
                continue;
            }
            String nev = sorAttr.get("title");
            if (ures(nev)) {
                nev = belsoSzoveg(blokk, "variant-name");
            }
            // Vue sablon-sor (item.CIKKNEV / :title) ne kerüljön a listába.
            if (!ures(nev) && (nev.contains("item.") || nev.startsWith("{{"))) {
                continue;
            }
            String sku = visimpexVariantCikkszam(blokk);
            String meret = belsoSzoveg(blokk, "variant-size");
            // Csomagolás oszlop: minden változatnál a teljes cellaszöveg
            // (db/doboz + doboz/karton, ha ki van írva), Vue-nál package-mestring/gyujtome.
            String kiszer = osszesOsztalySzoveg(blokk, "variant-package");
            String meString = elsoNemUres(
                    osszesOsztalySzoveg(blokk, "package-mestring"),
                    osszesOsztalySzoveg(blokk, "package-me"));
            String gyujtoMe = elsoNemUres(
                    osszesOsztalySzoveg(blokk, "package-gyujtome"),
                    osszesOsztalySzoveg(blokk, "package-gyujtomestring"),
                    osszesOsztalySzoveg(blokk, "package-gyujto"));
            // A belépett oldalon a variant-price -netto gyakran csak "-", a tényleges ár
            // a plain variant-price mezőben van (dobozár); ezt db-re osztjuk.
            String arSzoveg = visimpexVariantArSzoveg(blokk);
            if (ures(nev) && ures(sku) && ures(meret)) {
                continue;
            }
            if ("-".equals(meret) && ures(sku) && (ures(kiszer) || "-".equals(kiszer.trim()))) {
                continue;
            }
            String atmero = null;
            String hossz = null;
            Matcher par = MERET_PAR.matcher(meret == null ? "" : meret);
            if (par.find()) {
                atmero = par.group(1);
                hossz = par.group(2);
            } else if (!ures(meret)) {
                hossz = meret;
            }
            String megjeleno = ures(nev) ? meret : nev;
            String belso = elsoNemUres(sorAttr.get("id"), htmlBelsoId(blokk));
            // A Csomagolás oszlopban a bolt egységei maradjanak: a 16 doboz/karton
            // nem „8e/karton”. A darabszámot külön, a Karton db oszlop számítja.
            String kiszerTeljes = (ures(kiszer) ? osszefuzSzovegek(meString, gyujtoMe) : kiszer)
                    .replaceAll("(?U)\\s+", " ").trim();
            if (ures(kiszerTeljes)) {
                kiszerTeljes = null;
            }
            lista.add(new Talalat(megjeleno, alapUrl, ures(sku) ? null : sku, atmero, hossz,
                    kiszerTeljes, ures(belso) ? null : belso,
                    visimpexEgysegar(arSzoveg, kiszerTeljes), 0));
        }
        return lista;
    }

    /**
     * Visimpex mérettábla Cikszám oszlop: {@code variant-no} (pl. 001-003-001-001).
     * Fejléc-szöveget („Cikszám”) kihagyjuk, szükség esetén a blokkból mintával olvassuk.
     */
    static String visimpexVariantCikkszam(String blokk) {
        String sku = belsoSzoveg(blokk, "variant-no");
        if (!ures(sku) && !sku.equalsIgnoreCase("Cikszám") && !sku.equalsIgnoreCase("Cikkszám")
                && !sku.equalsIgnoreCase("Cikszam")) {
            return sku.trim();
        }
        Matcher m = VISIMPEX_CIKK.matcher(blokk == null ? "" : blokk);
        return m.find() ? m.group(1) : null;
    }

    /**
     * A Visimpex mérettábla ára. A variant-price -netto kötőjelet kihagyjuk; a dobozárat
     * a plain variant-price mezőből olvassuk.
     */
    static String visimpexVariantArSzoveg(String blokk) {
        String netto = osztalySzovegPontosan(blokk, "variant-price", "-netto");
        if (hasznosArSzoveg(netto)) {
            return netto;
        }
        String sima = osztalySzovegPontosan(blokk, "variant-price");
        if (hasznosArSzoveg(sima)) {
            return sima;
        }
        String normal = osztalySzoveg(blokk, "price", "-normal");
        return hasznosArSzoveg(normal) ? normal : null;
    }

    /** A Visimpex gyakran a teljes doboz árát írja ki; a nettó egységárhoz db-re osztunk. */
    static Double visimpexEgysegar(String arSzoveg, String kiszereles) {
        Double osszeg = arSzovegbol(arSzoveg);
        if (osszeg == null) {
            return null;
        }
        Integer doboz = dobozDb(kiszereles);
        if (doboz != null && osszeg > doboz) {
            return Math.round(osszeg / doboz * 10000d) / 10000d;
        }
        if (doboz == null && osszeg > 100) {
            return Math.round(osszeg / 100d * 10000d) / 10000d;
        }
        return osszeg;
    }

    /** Kiszerelés szövegből a db/doboz mennyiség (pl. „1000 db/doboz” → 1000). */
    public static Integer kiszerelesDb(String kiszereles) {
        return dobozDb(kiszereles);
    }

    /**
     * Kiszerelés kiegészítése név / HTML szövegből kiolvasott doboz+karton infóval.
     * Pl. ME=„db” + név „… (1000 db/dob. 12e db./karton)” → „1000 db/doboz 12e/karton”.
     * Visimpex: „1000 db/doboz” + „16 doboz/karton” → „1000 db/doboz 16e/karton”.
     */
    public static String kiszerelesKiegeszit(String kiszereles, String... szovegek) {
        String forras = osszefuzSzovegek(kiszereles, szovegek);
        Integer doboz = dobozDb(forras);
        Integer karton = kartonDbEgy(forras);
        Integer dobozPerKarton = dobozPerKarton(forras);
        if (doboz == null && karton == null && dobozPerKarton == null) {
            return ures(kiszereles) ? null : kiszereles.trim();
        }
        StringBuilder sb = new StringBuilder();
        if (doboz != null && doboz > 1) {
            sb.append(doboz).append(" db/doboz");
        } else if (!ures(kiszereles) && !kiszereles.trim().equalsIgnoreCase("db")
                && kartonDbEgy(kiszereles) == null && dobozDb(kiszereles) == null
                && dobozPerKarton(kiszereles) == null) {
            sb.append(kiszereles.trim());
        }
        if (karton != null && karton > 1) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            if (karton % 1000 == 0 && karton >= 1000) {
                sb.append(karton / 1000).append("e/karton");
            } else {
                sb.append(karton).append(" db/karton");
            }
        } else if (dobozPerKarton != null && dobozPerKarton >= 1) {
            // Részleges faktor megőrzése későbbi HTML+API egyesítéshez.
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(dobozPerKarton).append(" doboz/karton");
        }
        if (sb.length() > 0) {
            return sb.toString();
        }
        if (!ures(kiszereles)) {
            return kiszereles.trim();
        }
        return ures(forras) ? null : forras.trim();
    }

    /**
     * A két kiszerelés közül a teljesebb kartonos infót adja (nagyobb kartonDb,
     * vagy a tényezőket együtt tartalmazó szöveg).
     */
    public static String leggazdagabbKiszereles(String a, String b) {
        String egyesitett = kiszerelesKiegeszit(a, b);
        Integer egyesKarton = kartonDb(egyesitett);
        Integer aKarton = kartonDb(a);
        Integer bKarton = kartonDb(b);
        if (egyesKarton != null) {
            if (aKarton != null && aKarton > egyesKarton && (bKarton == null || aKarton >= bKarton)) {
                return kiszerelesKiegeszit(a);
            }
            if (bKarton != null && bKarton > egyesKarton && (aKarton == null || bKarton > aKarton)) {
                return kiszerelesKiegeszit(b);
            }
            return egyesitett;
        }
        if (aKarton != null && (bKarton == null || aKarton >= bKarton)) {
            return kiszerelesKiegeszit(a);
        }
        if (bKarton != null) {
            return kiszerelesKiegeszit(b);
        }
        if (!ures(egyesitett)) {
            return egyesitett;
        }
        return elsoNemUres(ures(a) ? null : a.trim(), ures(b) ? null : b.trim());
    }

    private static Talalat gazdagabbTalalat(Talalat regi, Talalat uj) {
        if (regi == null) {
            return uj;
        }
        if (uj == null) {
            return regi;
        }
        Double ar = regi.ar != null ? regi.ar : uj.ar;
        String kiszer = leggazdagabbKiszereles(regi.kiszereles, uj.kiszereles);
        String sku = elsoNemUres(regi.sku, uj.sku);
        String belso = elsoNemUres(regi.belsoId, uj.belsoId);
        String url = elsoNemUres(regi.url, uj.url);
        String nev = elsoNemUres(regi.nev, uj.nev);
        String atmero = elsoNemUres(regi.atmero, uj.atmero);
        String hossz = elsoNemUres(regi.hossz, uj.hossz);
        return new Talalat(nev, url, sku, atmero, hossz, kiszer, belso, ar, Math.max(regi.egyezes, uj.egyezes));
    }

    /**
     * Terméknév / kiszerelés szövegből a karton darabszám.
     * „16e/karton” → 16000, „15000 db/karton” → 15000, „20000 db/krt” → 20000,
     * „1000 db/doboz” + „16 doboz/karton” → 16000.
     */
    public static Integer kartonDb(String... szovegek) {
        if (szovegek == null) {
            return null;
        }
        for (String szoveg : szovegek) {
            Integer db = kartonDbEgy(szoveg);
            if (db != null) {
                return db;
            }
        }
        // Külön mezők/oszlopok: dobozméret + doboz/karton együtt.
        return kartonDbEgy(osszefuzSzovegek(null, szovegek));
    }

    private static String osszefuzSzovegek(String elso, String... tobbiek) {
        StringBuilder sb = new StringBuilder();
        if (!ures(elso)) {
            sb.append(elso.trim());
        }
        if (tobbiek != null) {
            for (String s : tobbiek) {
                if (ures(s)) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(s.trim());
            }
        }
        return sb.toString();
    }

    /** A már kiválasztott Csomagolás cellából számol, másik mezőt nem használ. */
    static Integer kartonDbCellabol(String csomagolas) {
        String t = csomagolasNormal(csomagolas);
        // A cellában kiírt két tényező határozza meg a kartont akkor is,
        // ha a szöveg egy korábban kiszámított „8e/karton” összesítést is tartalmaz.
        Integer dobozPerKarton = dobozPerKarton(t);
        Matcher doboz = DOBOZ.matcher(t);
        if (dobozPerKarton != null && doboz.find()) {
            Integer dbPerDoboz = egeszCsoportLegalabb(doboz.group(1), 1);
            if (dbPerDoboz == null) {
                return null;
            }
            return kartonSzorzat(dbPerDoboz, dobozPerKarton);
        }
        return kartonDbEgy(t);
    }

    private static Integer kartonDbEgy(String szoveg) {
        if (ures(szoveg)) {
            return null;
        }
        String t = csomagolasNormal(szoveg);
        Matcher ezer = KARTON_EZER.matcher(t);
        if (ezer.find()) {
            try {
                double e = Double.parseDouble(ezer.group(1).replace(',', '.').replace(" ", ""));
                int db = (int) Math.round(e * 1000d);
                return db > 1 ? db : null;
            } catch (NumberFormatException ignored) {
                // folytatás más mintával
            }
        }
        Matcher dbM = KARTON_DB.matcher(t);
        if (dbM.find()) {
            Integer db = egeszCsoportLegalabb(dbM.group(1), 1);
            if (db != null) {
                return db;
            }
        }
        Matcher krt = KARTON_KRT.matcher(t);
        if (krt.find()) {
            Integer db = egeszCsoportLegalabb(krt.group(1), 1);
            if (db != null) {
                return db;
            }
        }
        Matcher menny = KARTON_MENNY.matcher(t);
        if (menny.find()) {
            return egeszCsoport(menny.group(1));
        }
        // Visimpex: „1000 db/doboz” + „16 doboz/karton” → 16000 db/karton.
        // „1000 db” + „16 doboz/karton” és „1 doboz/karton” tényező is érvényes.
        Integer dobozPerKarton = dobozPerKarton(t);
        if (dobozPerKarton != null) {
            Integer dbPerDoboz = dobozDb(t);
            if (dbPerDoboz != null) {
                return kartonSzorzat(dbPerDoboz, dobozPerKarton);
            }
        }
        return null;
    }

    private static Integer kartonSzorzat(int dbPerDoboz, int dobozPerKarton) {
        long db = (long) dbPerDoboz * dobozPerKarton;
        return db <= Integer.MAX_VALUE ? (int) db : null;
    }

    /** „16 doboz/karton” / „2 dob./karton” tényező (legalább 1). */
    private static Integer dobozPerKarton(String szoveg) {
        if (ures(szoveg)) {
            return null;
        }
        Matcher m = KARTON_DOBOZ.matcher(csomagolasNormal(szoveg));
        if (!m.find()) {
            return null;
        }
        return egeszCsoportLegalabb(m.group(1), 1);
    }

    private static Integer egeszCsoport(String nyers) {
        return egeszCsoportLegalabb(nyers, 2);
    }

    private static Integer egeszCsoportLegalabb(String nyers, int min) {
        if (ures(nyers)) {
            return null;
        }
        try {
            String t = nyers.replace(" ", "").replace("\u00a0", "").replace("\u202f", "").replace(".", "");
            int db = Integer.parseInt(t);
            return db >= min ? db : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String csomagolasNormal(String szoveg) {
        return szoveg == null ? "" : szoveg.replace('\u00a0', ' ').replace('\u202f', ' ');
    }

    private static Integer dobozDb(String kiszereles) {
        if (ures(kiszereles)) {
            return null;
        }
        String normal = csomagolasNormal(kiszereles);
        Integer explicit = dobozDbCsakExplicit(normal);
        if (explicit != null) {
            return explicit;
        }
        // A „8000 db/karton” / „8e/karton” / „db/krt” / „doboz/karton” ne legyen dobozméret.
        String tisztitott = KARTON_DB.matcher(normal).replaceAll(" ");
        tisztitott = KARTON_EZER.matcher(tisztitott).replaceAll(" ");
        tisztitott = KARTON_KRT.matcher(tisztitott).replaceAll(" ");
        tisztitott = KARTON_MENNY.matcher(tisztitott).replaceAll(" ");
        tisztitott = KARTON_DOBOZ.matcher(tisztitott).replaceAll(" ");
        Matcher alt = Pattern.compile("(?i)(\\d+(?:[.\\s\\u00a0\\u202f]\\d+)*)\\s*db\\b").matcher(tisztitott);
        if (!alt.find()) {
            return null;
        }
        return egeszCsoport(alt.group(1));
    }

    /** Csak a „N db/doboz” / „N db/dob.” forma — a „doboz/karton” nem számít. */
    private static Integer dobozDbCsakExplicit(String kiszereles) {
        if (ures(kiszereles)) {
            return null;
        }
        Matcher m = DOBOZ.matcher(csomagolasNormal(kiszereles));
        if (!m.find()) {
            return null;
        }
        return egeszCsoport(m.group(1));
    }

    private static boolean hasznosArSzoveg(String szoveg) {
        if (ures(szoveg)) {
            return false;
        }
        String t = szoveg.replace('\u00a0', ' ').trim();
        return !t.equals("-") && !t.equals("–") && !t.equals("—") && AR_TOKEN.matcher(t).find();
    }

    /** Olyan blokk, amelynek class listája pontosan ezeket a tokeneket tartalmazza, nem több kötelezőt. */
    private static String osztalySzovegPontosan(String html, String... kell) {
        Matcher m = Pattern.compile("(?is)<([a-z0-9]+)\\b([^>]*)>").matcher(html == null ? "" : html);
        while (m.find()) {
            if (!osztalyban(m.group(2), kell)) {
                continue;
            }
            // variant-price keresésénél a -netto változatot ne fogjuk el, ha csak variant-price kell
            if (kell.length == 1 && "variant-price".equals(kell[0])) {
                String osztaly = attr(m.group(2)).getOrDefault("class", "");
                if (osztaly.contains("-netto") || osztaly.contains("-normal")) {
                    continue;
                }
            }
            String blokk = kiegyensulyozott(html, m.group(1), m.start());
            if (!blokk.isEmpty()) {
                return lathatoSzoveg(blokk);
            }
        }
        return "";
    }

    private static List<Talalat> visimpexEgyTermek(String html, String alapUrl) {
        String blokk = elsoBlokk(html, "p-item", "-details");
        if (ures(blokk)) {
            return List.of();
        }
        Matcher cim = Pattern.compile("(?is)<h1\\b[^>]*>(.*?)</h1>").matcher(blokk);
        String nev = cim.find() ? lathatoSzoveg(cim.group(1)) : "";
        if (ures(nev)) {
            return List.of();
        }
        String sku = "";
        Matcher cimke = Pattern.compile("(?i)Cikksz(?:ám|&#225;m):").matcher(blokk);
        if (cimke.find()) {
            String utana = blokk.substring(cimke.end(), Math.min(blokk.length(), cimke.end() + 240));
            Matcher kod = VISIMPEX_CIKK.matcher(utana);
            if (kod.find()) {
                sku = kod.group(1);
            }
        }
        if (ures(sku)) {
            Matcher rejtett = Pattern.compile("\"sku\"\\s*:\\s*\"([^\"]+)\"").matcher(html);
            if (rejtett.find()) {
                sku = rejtett.group(1);
            }
        }
        String csomag = osztalySzoveg(blokk, "pd-package-data");
        String kiszer = ures(csomag) ? null : csomag;
        String arSzoveg = osztalySzoveg(blokk, "price", "-netto");
        String atmero = null;
        String hossz = null;
        Matcher par = MERET_PAR.matcher(nev);
        if (par.find()) {
            atmero = par.group(1);
            hossz = par.group(2);
        } else {
            Matcher mm = Pattern.compile("(?i)(\\d+(?:[.,]\\d+)?)\\s*mm").matcher(nev);
            if (mm.find()) {
                hossz = mm.group(1);
            }
        }
        return List.of(new Talalat(nev, alapUrl, ures(sku) ? null : sku, atmero, hossz, kiszer, arSzovegbol(arSzoveg), 0));
    }

    private static List<Talalat> balobauKartyak(String html, String alapUrl) {
        List<Talalat> lista = new ArrayList<>();
        Matcher link = Pattern.compile("(?is)<a\\b([^>]*\\bproducts__link\\b[^>]*)>(.*?)</a>").matcher(html);
        while (link.find() && lista.size() < LISTA_LIMIT) {
            String href = attr(link.group(1)).get("href");
            String nev = lathatoSzoveg(link.group(2));
            if (ures(nev)) {
                continue;
            }
            int tol = Math.max(0, link.start() - 400);
            int ig = Math.min(html.length(), link.end() + 1800);
            String kornyek = html.substring(tol, ig);
            String sku = osztalySzoveg(kornyek, "details-value");
            String arSzoveg = osztalySzoveg(kornyek, "price-value", "netto");
            if (ures(arSzoveg)) {
                arSzoveg = osztalySzoveg(kornyek, "product-price");
            }
            String kiszer = kiszerelesKiegeszit(null, nev, lathatoSzoveg(kornyek));
            lista.add(new Talalat(nev, abszolut(alapUrl, href), ures(sku) ? null : sku, null, null, kiszer,
                    htmlBelsoId(kornyek), arSzovegbol(arSzoveg), 0));
        }
        return lista;
    }

    private static List<Talalat> unasKartyak(String html, String alapUrl) {
        List<Talalat> lista = new ArrayList<>();
        String[] darabok = html.split("(?=<(?:div|article)\\b[^>]*\\bjs-product(?:\\s|\"))");
        for (String darab : darabok) {
            if (lista.size() >= LISTA_LIMIT || !darab.contains("js-product")) {
                continue;
            }
            Matcher sku = Pattern.compile("(?is)data-sku=\"([^\"]*)\"").matcher(darab);
            Matcher nev = Pattern.compile("(?is)class=\"[^\"]*product__name-link[^\"]*\"[^>]*>(.*?)</a>").matcher(darab);
            if (!nev.find()) {
                nev = Pattern.compile("(?is)class=\"[^\"]*product_link_normal[^\"]*\"[^>]*title=\"([^\"]+)\"").matcher(darab);
                if (!nev.find()) {
                    continue;
                }
            }
            Matcher href = Pattern.compile("(?is)class=\"[^\"]*product(?:__name-link|_link_normal)[^\"]*\"[^>]*href=\"([^\"]+)\"").matcher(darab);
            Matcher ar = Pattern.compile("(?is)class=\"[^\"]*price-gross[^\"]*\"[^>]*>\\s*([0-9][0-9\\s]*)").matcher(darab);
            Matcher egyseg = Pattern.compile("(?is)class=\"price-quantity-unit\"[^>]*>\\s*([^<]+)").matcher(darab);
            String nevSzoveg = lathatoSzoveg(nev.group(1));
            String skuSzoveg = sku.find() ? unescape(sku.group(1)).trim() : "";
            if (ures(nevSzoveg) && ures(skuSzoveg)) {
                continue;
            }
            String kiszer = egyseg.find() ? "bruttó / " + lathatoSzoveg(egyseg.group(1)) : null;
            lista.add(new Talalat(nevSzoveg, abszolut(alapUrl, href.find() ? href.group(1) : null),
                    ures(skuSzoveg) ? null : skuSzoveg, null, null, kiszer,
                    ar.find() ? arSzovegbol(ar.group(1)) : null, 0));
        }
        return lista;
    }

    private static List<Talalat> onlinevillKartyak(String html, String alapUrl) {
        List<Talalat> lista = new ArrayList<>();
        String[] darabok = html.split("(?=<div class=\"product-box\\b)");
        for (String darab : darabok) {
            if (lista.size() >= LISTA_LIMIT || !darab.startsWith("<div class=\"product-box")) {
                continue;
            }
            Matcher nev = Pattern.compile("class=\"p-2 text-center flex-1\">([^<]+)").matcher(darab);
            if (!nev.find()) {
                continue;
            }
            Matcher href = Pattern.compile("<a href=\"([^\"]+)\"").matcher(darab);
            Matcher sku = Pattern.compile("Cikkszám:\\s*([^<]+)").matcher(darab);
            Matcher ar = Pattern.compile("class=\"[^\"]*text-cyan[^\"]*\">\\s*([^<]+)").matcher(darab);
            String arSzoveg = ar.find() ? ar.group(1) : "";
            Matcher egyseg = Pattern.compile("/\\s*([A-Za-z]+)").matcher(arSzoveg);
            String kiszer = egyseg.find() ? "bruttó / " + egyseg.group(1).toLowerCase(Locale.ROOT) : null;
            lista.add(new Talalat(unescape(nev.group(1)).trim(),
                    abszolut(alapUrl, href.find() ? href.group(1) : null),
                    sku.find() ? unescape(sku.group(1)).trim() : null,
                    null, null, kiszer, arSzovegbol(arSzoveg), 0));
        }
        return lista;
    }

    private static String elsoBlokk(String html, String... kell) {
        List<String> lista = blokkok(html, kell);
        return lista.isEmpty() ? "" : lista.get(0);
    }

    private static List<String> blokkok(String html, String... kell) {
        List<String> lista = new ArrayList<>();
        Matcher m = Pattern.compile("(?is)<([a-z0-9]+)\\b([^>]*)>").matcher(html == null ? "" : html);
        int hatar = 0;
        while (m.find()) {
            if (m.start() < hatar || !osztalyban(m.group(2), kell)) {
                continue;
            }
            String blokk = kiegyensulyozott(html, m.group(1), m.start());
            if (blokk.isEmpty()) {
                continue;
            }
            lista.add(blokk);
            hatar = m.start() + blokk.length();
        }
        return lista;
    }

    private static boolean osztalyban(String tagBelso, String... kell) {
        String osztaly = attr(tagBelso).getOrDefault("class", "");
        java.util.Set<String> tokenek = new java.util.HashSet<>();
        for (String token : osztaly.split("\\s+")) {
            if (!token.isBlank()) {
                tokenek.add(token);
            }
        }
        for (String kellToken : kell) {
            if (!tokenek.contains(kellToken)) {
                return false;
            }
        }
        return kell.length > 0;
    }

    private static String kiegyensulyozott(String html, String tag, int start) {
        int depth = 0;
        Matcher m = Pattern.compile("(?i)</?" + Pattern.quote(tag) + "\\b").matcher(html);
        m.region(start, html.length());
        while (m.find()) {
            if (m.group().startsWith("</")) {
                depth--;
                if (depth == 0) {
                    int end = html.indexOf('>', m.end());
                    return end < 0 ? "" : html.substring(start, end + 1);
                }
            } else {
                depth++;
            }
        }
        return "";
    }

    private static String belsoSzoveg(String blokk, String osztaly) {
        return osztalySzoveg(blokk, osztaly);
    }

    private static String osztalySzoveg(String html, String... kell) {
        String blokk = elsoBlokk(html, kell);
        return ures(blokk) ? "" : lathatoSzoveg(blokk);
    }

    /** Az összes egyező class-ú elem látható szövegét szóközzel fűzi (sibling package sorok). */
    private static String osszesOsztalySzoveg(String html, String... kell) {
        StringBuilder sb = new StringBuilder();
        for (String blokk : blokkok(html, kell)) {
            String szoveg = lathatoSzoveg(blokk);
            if (ures(szoveg)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(szoveg);
        }
        return sb.toString();
    }

    private static Double arSzovegbol(String szoveg) {
        if (ures(szoveg)) {
            return null;
        }
        String egyszeru = szoveg.toLowerCase(Locale.ROOT);
        if (egyszeru.contains("egyedi ár") || egyszeru.contains("egyedi ar") || egyszeru.contains("hivjon")
                || egyszeru.contains("híjon") || egyszeru.contains("jelentkezzen")) {
            return null;
        }
        Matcher m = AR_TOKEN.matcher(szoveg);
        if (!m.find()) {
            return null;
        }
        return ArLekero.szam(m.group());
    }

    private static final Pattern BELSO_ID = Pattern.compile(
            "(?i)\\bdata-(?:cikkid|product-id|termek-id|termekid)\\s*=\\s*['\\\"]([^'\\\"]+)['\\\"]");

    static String htmlBelsoId(String htmlDarab) {
        if (ures(htmlDarab)) {
            return null;
        }
        Matcher talalat = BELSO_ID.matcher(htmlDarab.length() > 1200 ? htmlDarab.substring(0, 1200) : htmlDarab);
        if (!talalat.find()) {
            return null;
        }
        String ertek = talalat.group(1).trim();
        return ertek.isEmpty() ? null : ertek;
    }

    private static String jsonBelsoId(JsonNode item) {
        if (item == null || !item.isObject()) {
            return null;
        }
        String[] elony = {"cikkid", "cikkId", "CIKKID", "CikkID", "termekid", "termekId", "productId", "product_id", "cikk_id"};
        for (String mezo : elony) {
            String ertek = jsonSzoveg(item.get(mezo));
            if (hasznosAzonosito(ertek)) {
                return ertek;
            }
        }
        var nevek = item.fieldNames();
        while (nevek.hasNext()) {
            String nev = nevek.next();
            String normal = nev.toLowerCase(Locale.ROOT);
            boolean cikkAzonosito = normal.contains("cikk") || normal.contains("termek") || normal.contains("product");
            if (cikkAzonosito && normal.endsWith("id")) {
                String ertek = jsonSzoveg(item.get(nev));
                if (hasznosAzonosito(ertek)) {
                    return ertek;
                }
            }
        }
        return null;
    }

    private static boolean hasznosAzonosito(String ertek) {
        return !ures(ertek) && !"0".equals(ertek);
    }

    private static String jsonSzoveg(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        if (node.isTextual()) {
            return node.asText("").trim();
        }
        if (node.isNumber() || node.isBoolean()) {
            return node.asText("").trim();
        }
        return node.toString();
    }

    private static String uresJson(JsonNode node) {
        String szoveg = jsonSzoveg(node);
        return szoveg.isBlank() ? null : szoveg;
    }

    private static String jellemzo(JsonNode node, Integer index) {
        if (index == null || node == null || !node.isArray() || index < 0 || index >= node.size()) {
            return "";
        }
        return jsonSzoveg(node.get(index));
    }

    private static Double jsonArTobb(JsonNode item, String... mezok) {
        for (String mezo : mezok) {
            JsonNode node = item.get(mezo);
            if (node == null || node.isNull()) {
                continue;
            }
            if (node.isNumber()) {
                double ertek = node.asDouble();
                if (ertek > 0 && ertek <= 50_000_000d) {
                    return ertek;
                }
                continue;
            }
            Double ar = arSzovegbol(node.asText(""));
            if (ar != null) {
                return ar;
            }
        }
        return null;
    }

    private static String cikkszamUrl(String oldal, String sku) {
        if (ures(oldal)) {
            return null;
        }
        if (ures(sku) || oldal.contains("cikkszam=")) {
            return oldal;
        }
        return oldal + (oldal.contains("?") ? "&" : "?") + "cikkszam=" + URLEncoder.encode(sku, StandardCharsets.UTF_8);
    }
}
