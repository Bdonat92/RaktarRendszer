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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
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
        public final String belsoId;
        /** A bolti rekord teljes cikkszáma, a végződés levágása nélkül. */
        public final String boltCikkszam;
        public final String kiszereles;
        /** Igaz, ha a nettó ár ehhez a rekordhoz tartozik, és beírható. */
        public final boolean arIrhato;
        /** Igaz, ha a belső azonosítót, a teljes cikkszámot, a nevet és a kiszerelést menteni kell. */
        public final boolean kapcsolatIrhato;
        /** null: a korábbi jóváhagyás marad. */
        public final Boolean jovahagyva;

        public Eredmeny(Double netto, String boltNev, String url, String allapot, String uzenet) {
            this(netto, boltNev, url, allapot, uzenet, List.of(), List.of());
        }

        public Eredmeny(Double netto, String boltNev, String url, String allapot, String uzenet,
                List<LapInfo> lapok, List<TetelInfo> tetelek) {
            this(netto, boltNev, url, allapot, uzenet, lapok, tetelek, null, null, null, false, false, null);
        }

        public Eredmeny(Double netto, String boltNev, String url, String allapot, String uzenet,
                List<LapInfo> lapok, List<TetelInfo> tetelek, String belsoId, String boltCikkszam, String kiszereles,
                boolean arIrhato, boolean kapcsolatIrhato, Boolean jovahagyva) {
            this.netto = netto;
            this.boltNev = boltNev;
            this.url = url;
            this.allapot = allapot;
            this.uzenet = uzenet;
            this.lapok = lapok == null ? List.of() : List.copyOf(lapok);
            this.tetelek = tetelek == null ? List.of() : List.copyOf(tetelek);
            this.belsoId = belsoId;
            this.boltCikkszam = boltCikkszam;
            this.kiszereles = kiszereles;
            this.arIrhato = arIrhato;
            this.kapcsolatIrhato = kapcsolatIrhato;
            this.jovahagyva = jovahagyva;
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
        public final String belsoId;
        public final String atmero;
        public final String hossz;
        public final String kiszereles;
        public final String url;
        public final Double ar;
        public final boolean cikkszamIllik;
        public final double egyezes;
        public final boolean kivalasztva;

        public TetelInfo(String nev, String sku, String belsoId, String atmero, String hossz, String kiszereles, String url,
                Double ar, boolean cikkszamIllik, double egyezes, boolean kivalasztva) {
            this.nev = nev;
            this.sku = sku;
            this.belsoId = belsoId;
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

        /** null, ha a belépés rendben van (vagy nem kellett). */
        public String belepesHiba() {
            return belepesUzenet;
        }

        public String shopEredet() {
            if (hostVege(shop.loginUrl, "balobau.hu") || hostVege(shop.alapUrl, "balobau.hu")
                    || hostVege(shop.loginUrl, "koelner.hu") || hostVege(shop.alapUrl, "koelner.hu")
                    || (shop.userMezo != null && shop.userMezo.equalsIgnoreCase("login_username"))) {
                return vectorEredet(shop, shop.loginUrl);
            }
            String cim = ures(shop.alapUrl) ? shop.loginUrl : shop.alapUrl;
            return eredet(cim);
        }

        public String getHtml(String cim) throws IOException, InterruptedException {
            return letolt(client, cim);
        }

        public String postAjax(String cim, String torzs, String referer)
                throws IOException, InterruptedException {
            return urlapKuldes(client, cim, torzs, referer, true);
        }

        /** JSON body POST (Visimpex Vue/axios vsAjax). */
        public String postJson(String cim, String jsonTorzs, String referer)
                throws IOException, InterruptedException {
            return jsonKuldes(client, cim, jsonTorzs, referer, "POST", null);
        }

        /** JSON POST extra fejlécekkel (pl. Visimpex GetKosar {@code vars} sablonmezők). */
        public String postJson(String cim, String jsonTorzs, String referer, Map<String, String> extraFejlecek)
                throws IOException, InterruptedException {
            return jsonKuldes(client, cim, jsonTorzs, referer, "POST", extraFejlecek);
        }

        public String getJson(String cim, String referer) throws IOException, InterruptedException {
            return jsonKuldes(client, cim, null, referer, "GET", null);
        }

        public String urlapMezok(String... mezok) {
            return urlap(mezok);
        }

        public Eredmeny leker(String termekNev, String kereso, String termekUrl, String cikkszam) {
            return leker(termekNev, kereso, termekUrl, cikkszam, null, null, false);
        }

        public Eredmeny leker(String termekNev, String kereso, String termekUrl, String cikkszam,
                String mentettBelsoId, String mentettBoltCikkszam, boolean jovahagyva) {
            if (belepesUzenet != null) {
                return new Eredmeny(null, null, null, "BELEPES_HIBA", belepesUzenet);
            }
            if (ArfigyeloTarolo.pdfForras(shop)
                    || (termekUrl != null && termekUrl.trim().toLowerCase(Locale.ROOT).startsWith("pdf://"))) {
                return new Eredmeny(null, null, termekUrl, "HIBA",
                        "PDF árlista forrás: használd a PDF árlista betöltést / katalógus frissítést.",
                        List.of(), List.of(), mentettBelsoId, mentettBoltCikkszam, null, false, false, jovahagyva);
            }
            if (ures(termekUrl)) {
                return new Eredmeny(null, null, null, "NINCS_LINK",
                        "Ehhez a bolthoz még nincs rögzített terméklink.");
            }
            return listabol(termekUrl.trim(), elsoNemUres(kereso, termekNev), cikkszam,
                    mentettBelsoId, mentettBoltCikkszam, jovahagyva);
        }

        private Eredmeny listabol(String url, String keresett, String cikkszam,
                String mentettBelsoId, String mentettBoltCikkszam, boolean jovahagyva) {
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
                        return ellenorzes(null, null, url, "HIBA", rovidUzenet(ex), lapok, osszes, keresett, cikkszam,
                                null, false, false, null);
                    }
                    List<ArKereso.Talalat> oldalTermekek = gyujtoTetelek(lapUrl, html);
                    boolean gyujtoLap = oldalTermekek != null;
                    String gyujtoHiba = null;
                    if (oldalTermekek == null) {
                        oldalTermekek = ArKereso.termekLista(html, lapUrl);
                    } else if (oldalTermekek.isEmpty()) {
                        gyujtoHiba = "A gyűjtőlista üresen jött vissza.";
                    } else if (arNelkul(oldalTermekek)) {
                        gyujtoHiba = "A gyűjtőlista megjött, de az ár rejtett maradt.";
                    }
                    if (oldalTermekek.isEmpty() && vanKiemeltAr(html)) {
                        String cim = cimKinyer(html);
                        if (!ures(cim)) {
                            oldalTermekek = List.of(new ArKereso.Talalat(cim, lapUrl, arKinyer(html), 0));
                        }
                    }
                    lapok.add(new LapInfo(lapUrl, cimKinyer(html), html.length(), oldalTermekek.size(), gyujtoHiba, lathatoMinta(html)));
                    osszes.addAll(oldalTermekek);
                    if (gyujtoLap) {
                        break;
                    }
                    String kovetkezo = ArKereso.kovetkezoOldal(html, lapUrl);
                    if (kovetkezo == null || latott.contains(kovetkezo)) {
                        break;
                    }
                    lapUrl = kovetkezo;
                }
                if (hostVege(url, "visimpex.hu")) {
                    List<ArKereso.Talalat> friss = visimpexArakkal(osszes, keresett, cikkszam,
                            mentettBoltCikkszam, url);
                    osszes.clear();
                    osszes.addAll(friss);
                    if (!lapok.isEmpty()) {
                        LapInfo utolso = lapok.get(lapok.size() - 1);
                        String megjegyzes;
                        if (arNelkul(osszes)) {
                            megjegyzes = "A Visimpex nettó ár a belépett keresőből sem jött. "
                                    + "Ellenőrizd, hogy a bolt belépése aktív-e.";
                        } else {
                            megjegyzes = "A Visimpex nettó ár a belépett keresőből jött.";
                        }
                        lapok.set(lapok.size() - 1, new LapInfo(utolso.url, utolso.cim, utolso.meret,
                                osszes.size(), megjegyzes, utolso.minta));
                    }
                }
                boolean mentett = jovahagyva && (!ures(mentettBelsoId) || !ures(mentettBoltCikkszam));
                if (mentett) {
                    // Visimpex családfej-azonosító régebbi párosításból maradhatott meg.
                    // A Cikszám oszlop egyedi változatot azonosít, még azonos méretnél is.
                    boolean pontosSku = hostVege(url, "visimpex.hu") && !ures(mentettBoltCikkszam);
                    ArKereso.Talalat kotott = ArKereso.kotes(osszes, pontosSku ? null : mentettBelsoId, mentettBoltCikkszam);
                    if (kotott == null) {
                        return ellenorzes(null, null, url, "ELLENORZENDO",
                                "A mentett bolti termék nincs a listán. Másik termék árát nem írtam be.",
                                lapok, osszes, keresett, cikkszam, null, false, false, null);
                    }
                    Double ar = kotott.ar;
                    if (ar == null && !ures(kotott.url) && !kotott.url.equals(url)) {
                        ar = arKinyer(lap(kotott.url));
                    }
                    if (ar == null && hostVege(url, "visimpex.hu")) {
                        ar = visimpexEgyAr(elsoNemUres(mentettBoltCikkszam, kotott.sku), url);
                        if (ar != null) {
                            kotott = new ArKereso.Talalat(kotott.nev, kotott.url, kotott.sku, kotott.atmero,
                                    kotott.hossz, kotott.kiszereles, kotott.belsoId, ar, kotott.egyezes);
                        }
                    }
                    String cimke = ArKereso.megjelenites(kotott);
                    if (ar == null) {
                        return ellenorzes(null, cimke, url, "ELLENORZENDO",
                                "A jóváhagyott termékhez most nincs nettó ár: " + cimke,
                                lapok, osszes, keresett, cikkszam, kotott, false, true, Boolean.TRUE);
                    }
                    return ellenorzes(ar, cimke, url, "JOVAHAGYVA", null,
                            lapok, osszes, keresett, cikkszam, kotott, true, true, Boolean.TRUE);
                }
                ArKereso.Valasztas valasztas = ArKereso.azonositas(osszes, keresett, cikkszam);
                if (!valasztas.egyertelmu || valasztas.talalat == null) {
                    String uzenet = valasztas.szurt == 0
                            ? nincsTalalat(cikkszam, valasztas)
                            : "Nincs egyértelmű találat. Az ellenőrző ablakban válaszd ki a bolti terméket. "
                                    + "Másik termék árát nem írtam be.";
                    return ellenorzes(null, null, url, "ELLENORZENDO", uzenet,
                            lapok, osszes, keresett, cikkszam, null, false, false, Boolean.FALSE);
                }
                ArKereso.Talalat talalat = valasztas.talalat;
                Double ar = talalat.ar;
                if (ar == null && !ures(talalat.url) && !talalat.url.equals(url)) {
                    ar = arKinyer(lap(talalat.url));
                }
                if (ar == null && hostVege(url, "visimpex.hu")) {
                    ar = visimpexEgyAr(elsoNemUres(talalat.sku, cikkszam), url);
                    if (ar != null) {
                        talalat = new ArKereso.Talalat(talalat.nev, talalat.url, talalat.sku, talalat.atmero,
                                talalat.hossz, talalat.kiszereles, talalat.belsoId, ar, talalat.egyezes);
                    }
                }
                String cimke = ArKereso.megjelenites(talalat);
                String javaslat = "Egyértelmű javaslat: " + cimke
                        + ". Jóváhagyásig ez nem a mentett bolti ár.";
                return ellenorzes(ar, cimke, url, "ELLENORZENDO", javaslat,
                        lapok, osszes, keresett, cikkszam, talalat, ar != null, true, Boolean.FALSE);
            } catch (Exception ex) {
                return ellenorzes(null, null, url, "HIBA", rovidUzenet(ex), lapok, osszes, keresett, cikkszam,
                        null, false, false, null);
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

        private List<ArKereso.Talalat> gyujtoTetelek(String lapUrl, String html) {
            ArKereso.Gyujto modul = ArKereso.gyujtoModul(html);
            if (modul == null) {
                return null;
            }
            try {
                String json = urlapKuldes(client, eredet(lapUrl) + "/ajax/GyujtoLista/ListTermekek/",
                        ArKereso.gyujtoTorzs(modul), lapUrl);
                return ArKereso.gyujtoTetelek(json, modul, lapUrl);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return null;
            } catch (Exception ex) {
                return null;
            }
        }

        /**
         * A Visimpex termékoldalon az ár gyakran csak JS után jelenik meg.
         * A belépett CikkKereses API adja a nettó partnerárat; a soronkénti Csomagolás
         * (db/doboz + doboz/karton) viszont a család termékoldal HTML-jében van —
         * a CikkKereses MESTRING/GYUJTOMESTRING vendégként és gyakran belépve is üres.
         */
        private List<ArKereso.Talalat> visimpexArakkal(List<ArKereso.Talalat> htmlTetelek, String keresett,
                String cikkszam, String mentettBoltCikkszam, String oldalUrl) {
            List<ArKereso.Talalat> aktualis = htmlTetelek == null ? new ArrayList<>() : new ArrayList<>(htmlTetelek);
            // Áras HTML mellett is kérünk keresőt, ha a kartonos csomagolás hiányzik.
            if (!aktualis.isEmpty() && !vanHianyzoAr(aktualis) && !vanHianyzoVisimpexCsomagolas(aktualis)) {
                return visimpexCsomagolasOldalrol(aktualis, oldalUrl, List.of());
            }
            List<ArKereso.Talalat> osszegyujtott = new ArrayList<>();
            Set<String> latottLekerdezes = new HashSet<>();
            List<String> lekerdezesek = new ArrayList<>();
            if (!ures(cikkszam)) {
                lekerdezesek.add(cikkszam.trim());
            }
            if (!ures(mentettBoltCikkszam)) {
                lekerdezesek.add(mentettBoltCikkszam.trim());
            }
            if (!ures(keresett)) {
                lekerdezesek.add(keresett.trim());
                String rovid = visimpexRovidKereso(keresett);
                if (!ures(rovid)) {
                    lekerdezesek.add(rovid);
                }
            }
            for (ArKereso.Talalat tetel : aktualis) {
                if (tetel != null && !ures(tetel.sku)) {
                    lekerdezesek.add(tetel.sku.trim());
                }
            }
            int hivas = 0;
            for (String lekerdezes : lekerdezesek) {
                if (lekerdezes.length() < 2 || !latottLekerdezes.add(lekerdezes.toLowerCase(Locale.ROOT))) {
                    continue;
                }
                if (hivas >= 16) {
                    break;
                }
                hivas++;
                List<ArKereso.Talalat> talalatok = visimpexKeres(lekerdezes, oldalUrl, 40);
                osszegyujtott.addAll(talalatok);
                aktualis = ArKereso.visimpexArakkal(aktualis, talalatok);
                if (!aktualis.isEmpty() && !vanHianyzoAr(aktualis) && !vanHianyzoVisimpexCsomagolas(aktualis)) {
                    break;
                }
            }
            List<ArKereso.Talalat> arasos = new ArrayList<>();
            Set<String> latottSku = new HashSet<>();
            for (ArKereso.Talalat tetel : osszegyujtott) {
                if (tetel == null || tetel.ar == null) {
                    continue;
                }
                String kulcs = ures(tetel.sku) ? "nev:" + ArKereso.elotag(tetel.nev) : ArKereso.elotag(tetel.sku);
                if (!latottSku.add(kulcs)) {
                    continue;
                }
                arasos.add(tetel);
            }
            // A Csomagolás oszlop a termékoldal HTML-jében van: ha van változatlista,
            // soha ne cseréljük le a kereső ME=„doboz” soraira. Árat továbbra is
            // rámergelünk; üres HTML esetén a kereső árai maradnak, majd a családoldal
            // Csomagolás celláit SKU szerint ráhúzzuk.
            if (aktualis.isEmpty() && !arasos.isEmpty()) {
                aktualis = arasos;
            } else if (!arasos.isEmpty() && arNelkul(aktualis)) {
                aktualis = ArKereso.visimpexArakkal(aktualis, arasos);
            }
            if (!aktualis.isEmpty()) {
                aktualis = visimpexCsomagolasOldalrol(aktualis, oldalUrl, osszegyujtott);
            }
            return aktualis;
        }

        /**
         * Család termékoldal HTML-jéből olvassa a variant-package / Csomagolás cellákat,
         * és SKU szerint rámergeli a már áras CikkKereses sorokra. A vendég CikkKereses
         * MESTRING/GYUJTOMESTRING nélkül jön — enélkül a lekérés soha nem kap kartont.
         */
        private List<ArKereso.Talalat> visimpexCsomagolasOldalrol(List<ArKereso.Talalat> aktualis,
                String oldalUrl, List<ArKereso.Talalat> keresesTalalatok) {
            List<ArKereso.Talalat> cel = aktualis == null ? new ArrayList<>() : new ArrayList<>(aktualis);
            LinkedHashSet<String> urlok = new LinkedHashSet<>();
            Set<String> valasztottSku = new HashSet<>();
            if (!ures(oldalUrl) && hostVege(oldalUrl, "visimpex.hu")) {
                urlok.add(oldalUrl.trim());
            }
            for (ArKereso.Talalat tetel : cel) {
                if (tetel != null && !ures(tetel.sku)) {
                    valasztottSku.add(ArKereso.elotag(tetel.sku));
                }
                if (tetel != null && !ures(tetel.url) && hostVege(tetel.url, "visimpex.hu")) {
                    urlok.add(tetel.url.trim());
                }
            }
            if (keresesTalalatok != null) {
                for (ArKereso.Talalat tetel : keresesTalalatok) {
                    if (tetel != null && valasztottSku.contains(ArKereso.elotag(tetel.sku))
                            && !ures(tetel.url) && hostVege(tetel.url, "visimpex.hu")) {
                        urlok.add(tetel.url.trim());
                    }
                }
            }
            for (String url : urlok) {
                if (!url.equals(oldalUrl) && !visimpexTermekOldalUrl(url)) {
                    continue;
                }
                try {
                    String html = lap(url);
                    List<ArKereso.Talalat> valtozatok = ArKereso.visimpexTermekSorok(html, url);
                    if (valtozatok.isEmpty()) {
                        continue;
                    }
                    cel = ArKereso.visimpexCsomagolasFeltolt(cel, valtozatok);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception ignored) {
                    // következő családoldal
                }
            }
            return cel;
        }

        /** Visimpex termék/család oldal (…-p0343835.html), nem kategória/kereső. */
        private static boolean visimpexTermekOldalUrl(String url) {
            if (ures(url)) {
                return false;
            }
            String t = url.toLowerCase(Locale.ROOT);
            if (t.contains("/kereses") || t.contains("/cikk/lista") || t.contains("/kosar")) {
                return false;
            }
            return t.matches(".*-p0*\\d+\\.html(?:[?#].*)?");
        }

        private Double visimpexEgyAr(String lekerdezes, String oldalUrl) {
            if (ures(lekerdezes) || lekerdezes.trim().length() < 2) {
                return null;
            }
            for (ArKereso.Talalat tetel : visimpexKeres(lekerdezes.trim(), oldalUrl, 8)) {
                if (tetel != null && tetel.ar != null) {
                    if (ures(tetel.sku) || ArKereso.elotag(tetel.sku).equals(ArKereso.elotag(lekerdezes))
                            || ArKereso.cikkszamBenneVan(tetel.nev, tetel.sku, lekerdezes)) {
                        return tetel.ar;
                    }
                }
            }
            return null;
        }

        private List<ArKereso.Talalat> visimpexKeres(String lekerdezes, String oldalUrl, int limit) {
            try {
                String origin = eredet(oldalUrl);
                String torzs = urlap(
                        "q", lekerdezes,
                        "csoport", "1",
                        "limit", String.valueOf(Math.max(8, Math.min(limit, 80))),
                        "focsoportra", "0",
                        "kiftt", "0",
                        "csoport_hossz", "6");
                String json = urlapKuldes(client, origin + "/cikk/lista/CikkKereses", torzs, origin + "/");
                if (ures(json) || json.trim().startsWith("<")) {
                    return List.of();
                }
                return ArKereso.visimpexKereses(json, origin);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return List.of();
            } catch (Exception ex) {
                return List.of();
            }
        }

        private static String visimpexRovidKereso(String keresett) {
            if (ures(keresett)) {
                return null;
            }
            String tisztitott = keresett.replaceAll("(?i)\\([^)]*\\)", " ").replace(',', ' ');
            String[] darabok = tisztitott.trim().split("\\s+");
            if (darabok.length <= 3) {
                return tisztitott.trim();
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(4, darabok.length); i++) {
                if (darabok[i].isBlank()) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(darabok[i]);
            }
            return sb.toString();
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
            String cim = ures(shop.alapUrl) ? login : shop.alapUrl.trim();
            if (vectorBolt(cim, loginHtml, shop)) {
                return vectorBelepes(client, shop, login);
            }
            if (visimpexBolt(cim, loginHtml)) {
                return visimpexBelepes(client, shop, login);
            }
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

    private static boolean vectorBolt(String cim, String html, Webshop shop) {
        if (hostVege(cim, "koelner.hu") || hostVege(cim, "balobau.hu")) {
            return true;
        }
        if (shop.userMezo != null && shop.userMezo.equalsIgnoreCase("login_username")) {
            return true;
        }
        return html != null && html.contains("login_username");
    }

    private static boolean visimpexBolt(String cim, String html) {
        return hostVege(cim, "visimpex.hu") || (html != null && html.contains("EDI_loginnev"));
    }

    private static String vectorBelepes(HttpClient client, Webshop shop, String login) {
        try {
            // A BaloBau marketing oldala balobau.hu, a webshop shop.balobau.hu.
            // A belépési AJAX mindig a belépési cím hostján van.
            String origin = vectorEredet(shop, login);
            String belepesOldal = origin + "/belepes/";
            try {
                letolt(client, belepesOldal);
            } catch (Exception ignored) {
                if (!ures(login)) {
                    letolt(client, login);
                }
            }
            String cim = origin + "/ajax/Belepes/Bejelentkezes";
            String torzs = urlap("login_username", shop.felhasznalo.trim(), "login_password", shop.jelszo, "u", "/");
            String referer = ures(login) ? belepesOldal : login;
            return ArKereso.vectorUzenet(urlapKuldes(client, cim, torzs, referer));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "A belépés megszakadt.";
        } catch (Exception ex) {
            return "A belépés nem sikerült: " + rovidUzenet(ex);
        }
    }

    /** Vector (Koelner/BaloBau): a belépési oldal hostja az irányadó, nem a marketing domain. */
    private static String vectorEredet(Webshop shop, String login) {
        if (!ures(login)) {
            try {
                return eredet(login.trim());
            } catch (Exception ignored) {
            }
        }
        if (!ures(shop.alapUrl)) {
            return eredet(shop.alapUrl.trim());
        }
        throw new IllegalArgumentException("Nincs webshop- vagy belépési cím.");
    }

    private static String visimpexBelepes(HttpClient client, Webshop shop, String login) {
        try {
            String origin = eredet(ures(shop.alapUrl) ? login : shop.alapUrl.trim());
            letolt(client, origin + "/");
            String torzs = urlap("loginname", shop.felhasznalo.trim(), "password", shop.jelszo, "redirect", origin + "/");
            String valasz = htmlUrlapKuldes(client, origin + "/user/Login/Login", torzs, origin + "/", origin);
            if (valasz.contains("Hibás e-mail cím vagy jelszó") || valasz.contains("Hibás felhasználónév vagy jelszó")) {
                return "Hibás e-mail cím vagy jelszó.";
            }
            letolt(client, origin + "/");
            return null;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "A belépés megszakadt.";
        } catch (Exception ex) {
            return "A belépés nem sikerült: " + rovidUzenet(ex);
        }
    }

    private static String urlapKuldes(HttpClient client, String cim, String torzs, String referer)
            throws IOException, InterruptedException {
        return urlapKuldes(client, cim, torzs, referer, true);
    }

    private static String htmlUrlapKuldes(HttpClient client, String cim, String torzs, String referer, String origin)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(cim))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", BONGESZO)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", referer)
                .POST(HttpRequest.BodyPublishers.ofString(torzs));
        if (!ures(origin)) {
            builder.header("Origin", origin);
        }
        HttpResponse<InputStream> valasz = client.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
        String szoveg = szovegge(valasz);
        if (valasz.statusCode() >= 400) {
            throw new IOException("HTTP " + valasz.statusCode());
        }
        return szoveg;
    }

    private static String jsonKuldes(HttpClient client, String cim, String jsonTorzs, String referer, String method,
            Map<String, String> extraFejlecek) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(cim))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", BONGESZO)
                .header("Accept", "application/json, text/plain, */*")
                .header("control_only", "1")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", referer == null ? cim : referer);
        try {
            URI uri = URI.create(cim);
            if (uri.getScheme() != null && uri.getHost() != null) {
                builder.header("Origin", eredet(cim));
            }
        } catch (Exception ignored) {
        }
        if (extraFejlecek != null) {
            for (Map.Entry<String, String> e : extraFejlecek.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    builder.header(e.getKey(), e.getValue());
                }
            }
        }
        if ("GET".equalsIgnoreCase(method) || jsonTorzs == null) {
            builder.GET();
        } else {
            builder.header("Content-Type", "application/json;charset=UTF-8");
            builder.POST(HttpRequest.BodyPublishers.ofString(jsonTorzs));
        }
        HttpResponse<InputStream> valasz = client.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
        String szoveg = szovegge(valasz);
        if (valasz.statusCode() >= 400) {
            throw new IOException("HTTP " + valasz.statusCode());
        }
        return szoveg;
    }

    private static String urlapKuldes(HttpClient client, String cim, String torzs, String referer, boolean ajax)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(cim))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", BONGESZO)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .header("Referer", referer)
                .POST(HttpRequest.BodyPublishers.ofString(torzs));
        if (ajax) {
            builder.header("X-Requested-With", "XMLHttpRequest");
        }
        try {
            URI uri = URI.create(cim);
            if (uri.getScheme() != null && uri.getHost() != null) {
                builder.header("Origin", eredet(cim));
            }
        } catch (Exception ignored) {
        }
        HttpResponse<InputStream> valasz = client.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
        String szoveg = szovegge(valasz);
        if (valasz.statusCode() >= 400) {
            throw new IOException("HTTP " + valasz.statusCode());
        }
        return szoveg;
    }

    private static String urlap(String... mezok) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < mezok.length; i += 2) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(mezok[i], StandardCharsets.UTF_8));
            sb.append('=');
            sb.append(URLEncoder.encode(mezok[i + 1] == null ? "" : mezok[i + 1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static String eredet(String url) {
        URI cim = URI.create(url.trim());
        if (cim.getScheme() == null || cim.getHost() == null) {
            return url;
        }
        int port = cim.getPort();
        if (port > 0 && port != 80 && port != 443) {
            return cim.getScheme() + "://" + cim.getHost() + ":" + port;
        }
        return cim.getScheme() + "://" + cim.getHost();
    }

    private static boolean hostVege(String url, String vege) {
        try {
            String host = URI.create(url.trim()).getHost();
            return host != null && host.toLowerCase(Locale.ROOT).endsWith(vege);
        } catch (Exception ex) {
            return false;
        }
    }

    private static boolean arNelkul(List<ArKereso.Talalat> tetelek) {
        for (ArKereso.Talalat tetel : tetelek) {
            if (tetel.ar != null) {
                return false;
            }
        }
        return true;
    }

    private static boolean vanHianyzoAr(List<ArKereso.Talalat> tetelek) {
        for (ArKereso.Talalat tetel : tetelek) {
            if (tetel != null && tetel.ar == null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hiányzik-e a Visimpex Csomagolás adat. Üres kiszerelés is hiány — a CikkKereses
     * gyakran csak ME=„doboz”-t ad MESTRING nélkül; korábban ezt „késznek” néztük,
     * ezért a családoldal HTML soha nem került be a lekérésbe.
     */
    static boolean vanHianyzoVisimpexCsomagolas(List<ArKereso.Talalat> tetelek) {
        return ArKereso.visimpexCsomagolasHianyos(tetelek);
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
            ArKereso.Talalat kivalasztott, boolean arIrhato, boolean kapcsolatIrhato, Boolean jovahagyva) {
        return new Eredmeny(netto, boltNev, url, allapot, uzenet, lapok,
                tetelInfok(osszes, keresett, cikkszam, kivalasztott),
                kivalasztott == null ? null : kivalasztott.belsoId,
                kivalasztott == null ? null : kivalasztott.sku,
                kivalasztott == null ? null : kivalasztott.kiszereles,
                arIrhato, kapcsolatIrhato, jovahagyva);
    }

    static List<TetelInfo> tetelInfok(List<ArKereso.Talalat> osszes, String keresett, String cikkszam,
            ArKereso.Talalat kivalasztott) {
        List<TetelInfo> lista = new ArrayList<>();
        if (osszes == null) {
            return lista;
        }
        boolean szukites = !ures(cikkszam);
        for (ArKereso.Talalat jelolt : osszes) {
            if (jelolt == null || (ures(jelolt.nev) && ures(jelolt.sku))) {
                continue;
            }
            String megjelenonev = ures(jelolt.nev) ? jelolt.sku : jelolt.nev;
            boolean illik = !szukites || ArKereso.cikkszammalKezdodik(jelolt.nev, jelolt.sku, cikkszam);
            double pont = ArKereso.egyezes(keresett, megjelenonev);
            boolean kivalasztva = false;
            if (kivalasztott != null) {
                if (!ures(jelolt.sku) && !ures(kivalasztott.sku)) {
                    kivalasztva = jelolt.sku.equalsIgnoreCase(kivalasztott.sku);
                } else if (!ures(jelolt.belsoId) && !ures(kivalasztott.belsoId)) {
                    kivalasztva = ugyanaz(jelolt.belsoId, kivalasztott.belsoId);
                } else {
                    kivalasztva = ugyanaz(jelolt.nev, kivalasztott.nev) && ugyanaz(jelolt.url, kivalasztott.url);
                }
            }
            lista.add(new TetelInfo(megjelenonev, jelolt.sku, jelolt.belsoId, jelolt.atmero, jelolt.hossz,
                    jelolt.kiszereles, jelolt.url, jelolt.ar, illik, pont, kivalasztva));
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
