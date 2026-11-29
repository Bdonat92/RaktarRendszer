package Arfigyelo;

import Arfigyelo.ArfigyeloTarolo.Webshop;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vector webshop kosár (BaloBau, Koelner): belépés cookie-val, hozzáadás, törlés, kosár olvasás.
 */
public final class VectorKosarKliens {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern DELETE_ITEM = Pattern.compile(
            "(?is)<[^>]*\\bclass\\s*=\\s*['\"][^'\"]*\\bdeleteitem\\b[^'\"]*['\"][^>]*>");
    private static final Pattern ATTR = Pattern.compile(
            "(?i)\\b(rid|cikkszam|keszletkod|netto|mennyiseg)\\s*=\\s*['\"]([^'\"]*)['\"]");
    private static final Pattern DATA_ITEM = Pattern.compile(
            "(?is)<[^>]*\\bclass\\s*=\\s*['\"][^'\"]*\\bcart-product\\b[^'\"]*['\"][^>]*\\bdata-item\\s*=\\s*['\"]([^'\"]+)['\"][^>]*>");

    private final Webshop shop;
    private ArLekero.Munkamenet munkamenet;

    public VectorKosarKliens(Webshop shop) {
        this.shop = shop;
    }

    public static boolean tamogatott(Webshop shop) {
        if (shop == null) {
            return false;
        }
        String nev = shop.nev == null ? "" : shop.nev.toLowerCase(Locale.ROOT);
        return hostVege(shop.alapUrl, "balobau.hu")
                || hostVege(shop.loginUrl, "balobau.hu")
                || hostVege(shop.alapUrl, "koelner.hu")
                || hostVege(shop.loginUrl, "koelner.hu")
                || nev.contains("balobau")
                || nev.contains("koelner");
    }

    public void kapcsolodik() throws IOException, InterruptedException {
        if (!tamogatott(shop)) {
            throw new IOException("Ez a bolt nem Vector (BaloBau/Koelner) kosár.");
        }
        if (!shop.bejelentkezes) {
            throw new IOException("A kosárhoz kapcsold be a belépést a Webshopok fülön.");
        }
        munkamenet = ArLekero.munkamenet(shop);
        String hiba = munkamenet.belepesHiba();
        if (hiba != null) {
            throw new IOException(hiba);
        }
    }

    public List<KosarTetel> kosarOlvas() throws IOException, InterruptedException {
        biztosKapcsolat();
        String origin = munkamenet.shopEredet();
        String html = munkamenet.getHtml(origin + "/Kosar");
        return parseKosarHtml(html);
    }

    /**
     * Élő kosár mennyiség beállítása: törlés + újra hozzáadás (a Vector API-nak nincs SetQty).
     */
    public MuveletEredmeny mennyisegBeallit(String belsoId, String cikkszam, String megnevezes,
            Double netto, double ujMennyiseg) throws IOException, InterruptedException {
        if (ujMennyiseg <= 0) {
            return MuveletEredmeny.hiba("A mennyiség legyen nagyobb nullánál.");
        }
        torolMegbizhatoan(belsoId, cikkszam, null, netto, ujMennyiseg);
        MuveletEredmeny add = hozzaad(belsoId, cikkszam, megnevezes, ujMennyiseg);
        if (add.ok) {
            return MuveletEredmeny.ok("A kosár mennyisége frissült.");
        }
        return add;
    }

    public MuveletEredmeny hozzaad(String belsoId, String cikkszam, String megnevezes, double mennyiseg)
            throws IOException, InterruptedException {
        biztosKapcsolat();
        if ((belsoId == null || belsoId.isBlank()) && (cikkszam == null || cikkszam.isBlank())) {
            return MuveletEredmeny.hiba("Hiányzik a bolti azonosító / cikkszám a párosításból.");
        }
        if (mennyiseg <= 0) {
            return MuveletEredmeny.hiba("A mennyiség legyen nagyobb nullánál.");
        }
        String origin = munkamenet.shopEredet();
        String torzs = munkamenet.urlapMezok(
                "id", ures(belsoId) ? "" : belsoId.trim(),
                "cikkszam", ures(cikkszam) ? "" : cikkszam.trim(),
                "cid", "",
                "megnevezes", ures(megnevezes) ? (ures(cikkszam) ? "" : cikkszam.trim()) : megnevezes.trim(),
                "egyseg", "",
                "mennyiseg", mennyisegSzoveg(mennyiseg),
                "kiszereles", "1",
                "bonthato", "1",
                "legkisebbvmenny", "1",
                "arnelkul", "0",
                "keszletkod", "",
                "raktar", "",
                "cikkcsoport", "",
                "keszletkodos", "0",
                "modositott_ar", "",
                "multi", "0",
                "bonuszmentes", "0",
                "pontert", "0",
                "netto", "",
                "defaultValue", "",
                "process_type", "insert");
        try {
            munkamenet.postAjax(origin + "/ajax/kosar/SetConfirmDialogs/", torzs, origin + "/");
        } catch (Exception ignored) {
            // A megerősítő dialógus opcionális; a fő művelet az AddToCart.
        }
        String valasz = munkamenet.postAjax(origin + "/ajax/kosar/AddToCart/", torzs, origin + "/");
        return vectorValasz(valasz, "A tétel bekerült a BaloBau kosárba.");
    }

    public MuveletEredmeny torol(String belsoId, String cikkszam, String keszletkod, Double netto, double mennyiseg)
            throws IOException, InterruptedException {
        return torolMegbizhatoan(belsoId, cikkszam, keszletkod, netto, mennyiseg);
    }

    /**
     * Először a live kosárból kikeresi a sort (pontos rid/keszletkod/mennyiség),
     * törli, majd újraolvassa — így nem kell böngészős lapfrissítés a szerver oldalon.
     */
    public MuveletEredmeny torolMegbizhatoan(String belsoId, String cikkszam, String keszletkod,
            Double netto, double mennyiseg) throws IOException, InterruptedException {
        biztosKapcsolat();
        List<KosarTetel> elozo = kosarOlvas();
        List<KosarTetel> celok = egyezoTetelek(elozo, belsoId, cikkszam);
        if (celok.isEmpty()) {
            // Nincs a live kosárban: egy közvetlen törlés próbálkozás a tárolt adatokkal.
            MuveletEredmeny kozvetlen = deleteFromCart(belsoId, cikkszam, keszletkod, netto, mennyiseg);
            List<KosarTetel> utan = kosarOlvas();
            if (egyezoTetelek(utan, belsoId, cikkszam).isEmpty()) {
                return MuveletEredmeny.ok("A tétel nincs / már nincs a BaloBau kosárban.");
            }
            return kozvetlen.ok ? kozvetlen : MuveletEredmeny.hiba(
                    ures(kozvetlen.uzenet) ? "A tétel nem került ki a kosárból." : kozvetlen.uzenet);
        }
        for (KosarTetel t : celok) {
            MuveletEredmeny egy = deleteFromCart(t.id, t.cikkszam, t.keszletkod, t.netto, t.mennyiseg);
            if (!egy.ok) {
                // Vector néha Success nélkül válaszol; a végső ellenőrzés dönt.
            }
        }
        List<KosarTetel> utan = kosarOlvas();
        if (egyezoTetelek(utan, belsoId, cikkszam).isEmpty()) {
            return MuveletEredmeny.ok("A tétel kikerült a BaloBau kosárból.");
        }
        // Második kör: újra a maradék sorokra.
        for (KosarTetel t : egyezoTetelek(utan, belsoId, cikkszam)) {
            deleteFromCart(t.id, t.cikkszam, t.keszletkod, t.netto, t.mennyiseg);
        }
        List<KosarTetel> vegso = kosarOlvas();
        if (egyezoTetelek(vegso, belsoId, cikkszam).isEmpty()) {
            return MuveletEredmeny.ok("A tétel kikerült a BaloBau kosárból.");
        }
        return MuveletEredmeny.hiba("A tétel a törlés után is a BaloBau kosárban maradt.");
    }

    private MuveletEredmeny deleteFromCart(String belsoId, String cikkszam, String keszletkod,
            Double netto, double mennyiseg) throws IOException, InterruptedException {
        String origin = munkamenet.shopEredet();
        String torzs = munkamenet.urlapMezok(
                "id", ures(belsoId) ? "" : belsoId.trim(),
                "cikkszam", ures(cikkszam) ? "" : cikkszam.trim(),
                "keszletkod", ures(keszletkod) ? "" : keszletkod.trim(),
                "netto", netto == null ? "" : mennyisegSzoveg(netto),
                "mennyiseg", mennyisegSzoveg(mennyiseg <= 0 ? 1 : mennyiseg),
                "async", "1");
        String valasz = munkamenet.postAjax(origin + "/ajax/kosar/DeleteFromCart", torzs, origin + "/Kosar");
        if (valasz == null || valasz.isBlank()) {
            return MuveletEredmeny.ok("A tétel kikerült a BaloBau kosárból.");
        }
        MuveletEredmeny parsed = vectorValasz(valasz, "A tétel kikerült a BaloBau kosárból.");
        if (parsed.ok) {
            return parsed;
        }
        // A DeleteFromCart gyakran Success mező nélkül jön; a live ellenőrzés dönt.
        try {
            JsonNode node = JSON.readTree(valasz);
            if (!node.has("Success")) {
                return MuveletEredmeny.ok("A tétel kikerült a BaloBau kosárból.");
            }
        } catch (Exception ignored) {
            return MuveletEredmeny.ok("A tétel kikerült a BaloBau kosárból.");
        }
        return parsed;
    }

    static List<KosarTetel> egyezoTetelek(List<KosarTetel> lista, String belsoId, String cikkszam) {
        List<KosarTetel> talalat = new ArrayList<>();
        if (lista == null) {
            return talalat;
        }
        for (KosarTetel t : lista) {
            if (t == null) {
                continue;
            }
            boolean idOk = !ures(belsoId) && (belsoId.equalsIgnoreCase(t.id) || cikkIdEgyezik(belsoId, t.id));
            boolean cikkOk = !ures(cikkszam) && cikkszam.equalsIgnoreCase(t.cikkszam);
            if (idOk || cikkOk) {
                talalat.add(t);
            }
        }
        return talalat;
    }

    /**
     * Visimpex családfej (−N) ≈ változat (+N), de a GetKosar negatív oldal-id-k
     * (pl. −343835) ne egyezzenek véletlenül.
     */
    private static boolean cikkIdEgyezik(String a, String b) {
        if (ures(a) || ures(b)) {
            return false;
        }
        try {
            long x = Long.parseLong(a.trim());
            long y = Long.parseLong(b.trim());
            if (x == 0 || y == 0) {
                return false;
            }
            long ax = Math.abs(x);
            long ay = Math.abs(y);
            // Család/változat tipikusan kis id (<100k); oldal-CIKKID pl. 343835 ne egyezzen.
            return ax == ay && ax < 100_000L;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    static List<KosarTetel> parseKosarHtml(String html) {
        List<KosarTetel> lista = new ArrayList<>();
        if (html == null || html.isBlank()) {
            return lista;
        }
        Matcher m = DELETE_ITEM.matcher(html);
        while (m.find()) {
            String tag = m.group();
            String id = attr(tag, "rid");
            String cikk = attr(tag, "cikkszam");
            if (ures(id) && ures(cikk)) {
                continue;
            }
            KosarTetel t = new KosarTetel();
            t.id = ures(id) ? null : id.trim();
            t.cikkszam = ures(cikk) ? null : cikk.trim();
            t.keszletkod = ures(attr(tag, "keszletkod")) ? null : attr(tag, "keszletkod").trim();
            t.netto = ArLekero.szam(attr(tag, "netto"));
            Double q = ArLekero.szam(attr(tag, "mennyiseg"));
            t.mennyiseg = q == null ? 1 : q;
            lista.add(t);
        }
        if (!lista.isEmpty()) {
            return lista;
        }
        Matcher di = DATA_ITEM.matcher(html);
        while (di.find()) {
            KosarTetel t = dataItemTetel(htmlDecode(di.group(1)));
            if (t != null) {
                lista.add(t);
            }
        }
        return lista;
    }

    static MuveletEredmeny vectorValasz(String json, String sikerUzenet) {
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
                    String sz = success.asText("");
                    ok = "1".equals(sz) || "true".equalsIgnoreCase(sz);
                }
            }
            JsonNode data = node.path("Data");
            String uzenet = elsoNemUres(
                    data.path("MESSAGE").asText(""),
                    node.path("Alert").asText(""),
                    data.path("HIBA").asText(""));
            if (!ok) {
                return MuveletEredmeny.hiba(ures(uzenet) ? "A kosárművelet sikertelen." : uzenet);
            }
            return MuveletEredmeny.ok(ures(uzenet) ? sikerUzenet : uzenet);
        } catch (Exception ex) {
            return MuveletEredmeny.hiba("A shop válasza nem értelmezhető.");
        }
    }

    private void biztosKapcsolat() throws IOException, InterruptedException {
        if (munkamenet == null || munkamenet.belepesHiba() != null) {
            kapcsolodik();
        }
    }

    private static KosarTetel dataItemTetel(String raw) {
        if (ures(raw)) {
            return null;
        }
        try {
            JsonNode node = JSON.readTree(raw);
            KosarTetel t = new KosarTetel();
            t.id = elsoNemUres(jsonSz(node, "id"), jsonSz(node, "rid"), jsonSz(node, "cikkid"));
            t.cikkszam = elsoNemUres(jsonSz(node, "cikkszam"), jsonSz(node, "c"), jsonSz(node, "sku"));
            t.keszletkod = jsonSz(node, "keszletkod");
            t.nev = elsoNemUres(jsonSz(node, "megnevezes"), jsonSz(node, "n"), jsonSz(node, "name"));
            t.netto = ArLekero.szam(elsoNemUres(jsonSz(node, "netto"), jsonSz(node, "eladasiar")));
            Double q = ArLekero.szam(elsoNemUres(jsonSz(node, "mennyiseg"), jsonSz(node, "qty")));
            t.mennyiseg = q == null ? 1 : q;
            if (ures(t.id) && ures(t.cikkszam)) {
                return null;
            }
            return t;
        } catch (Exception ex) {
            return null;
        }
    }

    private static String attr(String tag, String nev) {
        Matcher m = ATTR.matcher(tag);
        while (m.find()) {
            if (nev.equalsIgnoreCase(m.group(1))) {
                return m.group(2);
            }
        }
        return "";
    }

    private static String jsonSz(JsonNode node, String mezo) {
        if (node == null || !node.has(mezo) || node.get(mezo).isNull()) {
            return "";
        }
        return node.get(mezo).asText("").trim();
    }

    private static String htmlDecode(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")
                .replace("&lt;", "<").replace("&gt;", ">");
    }

    private static String mennyisegSzoveg(double ertek) {
        if (Math.abs(ertek - Math.rint(ertek)) < 0.0001) {
            return String.valueOf((long) Math.rint(ertek));
        }
        return String.valueOf(ertek).replace(',', '.');
    }

    private static boolean hostVege(String url, String vege) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            String host = java.net.URI.create(url.trim()).getHost();
            return host != null && host.toLowerCase(Locale.ROOT).endsWith(vege);
        } catch (Exception ex) {
            return url.toLowerCase(Locale.ROOT).contains(vege);
        }
    }

    private static boolean ures(String s) {
        return s == null || s.isBlank();
    }

    private static String elsoNemUres(String... ertekek) {
        if (ertekek == null) {
            return "";
        }
        for (String e : ertekek) {
            if (!ures(e)) {
                return e.trim();
            }
        }
        return "";
    }

    public static final class KosarTetel {
        public String id;
        public String cikkszam;
        public String keszletkod;
        /** Visimpex kosár tételszám (TSZAM / KosarTszam) — módosításhoz / törléshez. */
        public String kosarTszam;
        /**
         * Visimpex GetKosar nyers {@code CIKKID} (gyakran negatív oldal-id, pl. −343835).
         * A web UI frissítő gomb ezt küldi ModositKosar-ba, nem a pozitív id-t.
         */
        public String nyersCikkId;
        /** Visimpex {@code BERENDKOD} — a web KosarModositClick payload része. */
        public String berendKod;
        public String nev;
        public Double netto;
        public double mennyiseg = 1;
    }

    public static final class MuveletEredmeny {
        public final boolean ok;
        public final String uzenet;

        private MuveletEredmeny(boolean ok, String uzenet) {
            this.ok = ok;
            this.uzenet = uzenet;
        }

        public static MuveletEredmeny ok(String uzenet) {
            return new MuveletEredmeny(true, uzenet);
        }

        public static MuveletEredmeny hiba(String uzenet) {
            return new MuveletEredmeny(false, uzenet);
        }
    }
}
