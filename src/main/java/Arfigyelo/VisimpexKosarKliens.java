package Arfigyelo;

import Arfigyelo.ArfigyeloTarolo.Webshop;
import Arfigyelo.VectorKosarKliens.KosarTetel;
import Arfigyelo.VectorKosarKliens.MuveletEredmeny;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Visimpex kosár: belépett munkamenettel Vue/axios végpontok
 * ({@code /kosar/TeddKosarba}, {@code ModositKosar}, {@code GetKosar}).
 */
public final class VisimpexKosarKliens {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int OLDAL_CIKKLISTA = 1;
    private static final int OLDAL_KOSAR_TARTALOM = 101;

    private final Webshop shop;
    private ArLekero.Munkamenet munkamenet;

    public VisimpexKosarKliens(Webshop shop) {
        this.shop = shop;
    }

    public static boolean tamogatott(Webshop shop) {
        if (shop == null) {
            return false;
        }
        String nev = shop.nev == null ? "" : shop.nev.toLowerCase(Locale.ROOT);
        return hostVege(shop.alapUrl, "visimpex.hu")
                || hostVege(shop.loginUrl, "visimpex.hu")
                || nev.contains("visimpex");
    }

    public void kapcsolodik() throws IOException, InterruptedException {
        if (!tamogatott(shop)) {
            throw new IOException("Ez a bolt nem Visimpex kosár.");
        }
        if (!shop.bejelentkezes) {
            throw new IOException("A Visimpex kosárhoz kapcsold be a belépést a Webshopok fülön.");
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
        ObjectNode torzs = JSON.createObjectNode();
        torzs.put("Oldal", OLDAL_KOSAR_TARTALOM);
        String valasz = munkamenet.postJson(origin + "/kosar/GetKosar", torzs.toString(),
                origin + "/rendeles/tartalom");
        return parseGetKosar(valasz);
    }

    public MuveletEredmeny hozzaad(String belsoId, String cikkszam, String megnevezes, double mennyiseg)
            throws IOException, InterruptedException {
        biztosKapcsolat();
        if (ures(belsoId) && ures(cikkszam)) {
            return MuveletEredmeny.hiba("Hiányzik a Visimpex cikAzonosító / cikkszám a párosításból.");
        }
        if (mennyiseg <= 0) {
            return MuveletEredmeny.hiba("A mennyiség legyen nagyobb nullánál.");
        }
        String origin = munkamenet.shopEredet();
        ObjectNode item = JSON.createObjectNode();
        String vegpont;
        if (!ures(belsoId)) {
            putCikkId(item, belsoId);
            putMenny(item, mennyiseg);
            vegpont = "/kosar/TeddKosarba";
        } else {
            item.put("Cikkszam", cikkszam.trim());
            putMenny(item, mennyiseg);
            vegpont = "/kosar/TeddKosarbaCikkszam";
        }
        ArrayNode items = JSON.createArrayNode();
        items.add(item);
        ObjectNode torzs = JSON.createObjectNode();
        torzs.set("Items", items);
        torzs.put("Oldal", OLDAL_CIKKLISTA);
        torzs.put("PreventRedirect", true);
        String valasz = munkamenet.postJson(origin + vegpont, torzs.toString(), origin + "/");
        return parseMuvelet(valasz, "A tétel bekerült a Visimpex kosárba.");
    }

    public MuveletEredmeny mennyisegBeallit(String belsoId, String cikkszam, String megnevezes,
            Double netto, double ujMennyiseg) throws IOException, InterruptedException {
        if (ujMennyiseg <= 0) {
            return MuveletEredmeny.hiba("A mennyiség legyen nagyobb nullánál.");
        }
        List<KosarTetel> elozo = kosarOlvas();
        List<KosarTetel> celok = VectorKosarKliens.egyezoTetelek(elozo, belsoId, cikkszam);
        if (!celok.isEmpty()) {
            MuveletEredmeny utolso = null;
            for (KosarTetel t : celok) {
                utolso = modosít(t.id != null ? t.id : belsoId,
                        t.cikkszam != null ? t.cikkszam : cikkszam,
                        t.kosarTszam, ujMennyiseg);
            }
            if (utolso != null && utolso.ok) {
                return MuveletEredmeny.ok("A kosár mennyisége frissült.");
            }
            if (utolso != null && !utolso.ok) {
                return utolso;
            }
        }
        MuveletEredmeny add = hozzaad(belsoId, cikkszam, megnevezes, ujMennyiseg);
        if (add.ok) {
            return MuveletEredmeny.ok("A kosár mennyisége frissült.");
        }
        return add;
    }

    public MuveletEredmeny torolMegbizhatoan(String belsoId, String cikkszam, String keszletkod,
            Double netto, double mennyiseg) throws IOException, InterruptedException {
        biztosKapcsolat();
        List<KosarTetel> elozo = kosarOlvas();
        List<KosarTetel> celok = VectorKosarKliens.egyezoTetelek(elozo, belsoId, cikkszam);
        if (celok.isEmpty()) {
            return MuveletEredmeny.ok("A tétel nem volt a Visimpex kosárban.");
        }
        MuveletEredmeny utolso = null;
        for (KosarTetel t : celok) {
            // Menny=0 + KosarTszam: így töröl a web UI is.
            utolso = modosít(t.id != null ? t.id : belsoId,
                    t.cikkszam != null ? t.cikkszam : cikkszam,
                    t.kosarTszam, 0);
        }
        List<KosarTetel> utan = kosarOlvas();
        if (VectorKosarKliens.egyezoTetelek(utan, belsoId, cikkszam).isEmpty()) {
            return MuveletEredmeny.ok("A tétel kikerült a Visimpex kosárból.");
        }
        return utolso != null && !utolso.ok ? utolso
                : MuveletEredmeny.hiba("A tétel a törlés után is a kosárban maradt.");
    }

    private MuveletEredmeny modosít(String belsoId, String cikkszam, String kosarTszam, double mennyiseg)
            throws IOException, InterruptedException {
        biztosKapcsolat();
        if (ures(belsoId) && ures(cikkszam)) {
            return MuveletEredmeny.hiba("Hiányzik a Visimpex cikAzonosító / cikkszám.");
        }
        String origin = munkamenet.shopEredet();
        ObjectNode item = JSON.createObjectNode();
        if (!ures(belsoId)) {
            putCikkId(item, belsoId);
        }
        if (!ures(cikkszam)) {
            item.put("Cikkszam", cikkszam.trim());
        }
        if (!ures(kosarTszam)) {
            try {
                item.put("KosarTszam", Long.parseLong(kosarTszam.trim()));
            } catch (NumberFormatException ex) {
                item.put("KosarTszam", kosarTszam.trim());
            }
        }
        putMenny(item, mennyiseg);
        ArrayNode items = JSON.createArrayNode();
        items.add(item);
        ObjectNode torzs = JSON.createObjectNode();
        torzs.set("Items", items);
        torzs.put("Oldal", OLDAL_KOSAR_TARTALOM);
        String valasz = munkamenet.postJson(origin + "/kosar/ModositKosar", torzs.toString(),
                origin + "/rendeles/tartalom");
        return parseMuvelet(valasz, mennyiseg <= 0 ? "Tétel törölve." : "Mennyiség módosítva.");
    }

    private void biztosKapcsolat() throws IOException, InterruptedException {
        if (munkamenet == null || munkamenet.belepesHiba() != null) {
            kapcsolodik();
        }
    }

    static List<KosarTetel> parseGetKosar(String json) throws IOException {
        if (json == null || json.isBlank()) {
            throw new IOException("Üres Visimpex GetKosar válasz.");
        }
        String trim = json.trim();
        if (trim.startsWith("<")) {
            throw new IOException("A Visimpex GetKosar HTML-t adott (valószínűleg kilépett session).");
        }
        try {
            JsonNode root = JSON.readTree(trim);
            JsonNode data = adatCsomo(root);
            if (data.has("IsLogged") && data.get("IsLogged").isBoolean() && !data.get("IsLogged").asBoolean()) {
                throw new IOException("A Visimpex kosárhoz újra be kell jelentkezni.");
            }
            JsonNode rows = sorokNode(data);
            if (rows == null) {
                // Érvényes üres kosár: nincs Rows mező, vagy null.
                if (data.has("Rows") || data.has("KosarTartalom") || data.has("rows")
                        || root.has("Rows") || root.has("Success") || data.has("Success")
                        || data.has("BerendKod") || data.has("NextVisible")) {
                    return List.of();
                }
                throw new IOException("A Visimpex GetKosar válasza nem tartalmaz kosárlistát.");
            }
            List<KosarTetel> lista = new ArrayList<>();
            for (JsonNode row : rows) {
                gyujtTetel(row, lista);
            }
            return lista;
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IOException("A Visimpex GetKosar válasza nem értelmezhető.", ex);
        }
    }

    private static void gyujtTetel(JsonNode row, List<KosarTetel> lista) {
        if (row == null || row.isMissingNode() || row.isNull()) {
            return;
        }
        if (row.has("InsideRows") && row.get("InsideRows").isArray()) {
            for (JsonNode belso : row.get("InsideRows")) {
                gyujtTetel(belso, lista);
            }
            if (row.has("Fej") && !row.get("Fej").isNull()) {
                KosarTetel fej = sorTetel(row.get("Fej"));
                if (fej != null) {
                    lista.add(fej);
                }
            }
            // Csomagfej maga is lehet tétel azonosítókkal.
            KosarTetel csomag = sorTetel(row);
            if (csomag != null && (csomag.id != null || csomag.cikkszam != null)) {
                boolean van = false;
                for (KosarTetel m : lista) {
                    if ((csomag.id != null && csomag.id.equalsIgnoreCase(m.id))
                            || (csomag.cikkszam != null && csomag.cikkszam.equalsIgnoreCase(m.cikkszam))) {
                        van = true;
                        break;
                    }
                }
                if (!van) {
                    lista.add(csomag);
                }
            }
            return;
        }
        KosarTetel t = sorTetel(row);
        if (t != null) {
            lista.add(t);
        }
    }

    private static KosarTetel sorTetel(JsonNode row) {
        if (row == null || row.isMissingNode() || row.isNull()) {
            return null;
        }
        String id = elso(row, "CIKKID", "CikkID", "CikkId", "cikkid", "id");
        String cikk = elso(row, "CIKKSZAM", "Cikkszam", "cikkszam");
        if (ures(id) && ures(cikk)) {
            return null;
        }
        KosarTetel t = new KosarTetel();
        t.id = ures(id) ? null : id;
        t.cikkszam = ures(cikk) ? null : cikk;
        t.kosarTszam = elsoUresNull(row, "TSZAM", "Tszam", "KosarTszam", "kosarTszam");
        t.nev = elso(row, "CIKKNEV", "HTML_CIKKNEV", "nev", "Nev");
        String q = elso(row, "MENNY", "QTY", "Menny", "ErMenny", "QTY");
        try {
            t.mennyiseg = q == null || q.isBlank() ? 1 : Double.parseDouble(q.replace(',', '.'));
        } catch (Exception ex) {
            t.mennyiseg = 1;
        }
        String netto = elso(row, "NETTO", "KEDVARNETTO", "netto");
        try {
            if (!ures(netto)) {
                t.netto = Double.parseDouble(netto.replace(',', '.').replace(" ", ""));
            }
        } catch (Exception ignored) {
        }
        return t;
    }

    static MuveletEredmeny parseMuvelet(String json, String sikerAlap) {
        try {
            JsonNode root = JSON.readTree(json == null ? "" : json);
            JsonNode data = adatCsomo(root);
            JsonNode success = data.has("Success") ? data.get("Success") : root.get("Success");
            boolean ok = true;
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
            String uzenet = uzenetAMessagesbol(data.path("Messages"));
            if (ures(uzenet)) {
                uzenet = elso(data, "MESSAGE", "Message", "HIBA");
            }
            if (!ok) {
                return MuveletEredmeny.hiba(ures(uzenet) ? "A Visimpex kosárművelet sikertelen." : uzenet);
            }
            return MuveletEredmeny.ok(ures(uzenet) ? sikerAlap : uzenet);
        } catch (Exception ex) {
            return MuveletEredmeny.hiba("A Visimpex válasza nem értelmezhető.");
        }
    }

    private static JsonNode adatCsomo(JsonNode root) {
        if (root == null) {
            return JSON.missingNode();
        }
        if (root.has("data") && !root.get("data").isNull()) {
            return root.get("data");
        }
        if (root.has("Data") && !root.get("Data").isNull()) {
            return root.get("Data");
        }
        return root;
    }

    private static JsonNode sorokNode(JsonNode data) {
        if (data == null) {
            return null;
        }
        for (String nev : new String[]{"Rows", "rows", "KosarTartalom", "kosarTartalom", "Items", "TetelLista"}) {
            JsonNode n = data.get(nev);
            if (n != null && n.isArray()) {
                return n;
            }
        }
        return null;
    }

    private static String uzenetAMessagesbol(JsonNode messages) {
        if (messages == null || !messages.isArray() || messages.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (JsonNode m : messages) {
            String msg = elso(m, "Message", "MESSAGE", "Text");
            if (!ures(msg)) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(msg);
            }
        }
        return sb.toString();
    }

    private static void putCikkId(ObjectNode item, String belsoId) {
        try {
            item.put("CikkId", Long.parseLong(belsoId.trim()));
        } catch (NumberFormatException ex) {
            item.put("CikkId", belsoId.trim());
        }
    }

    private static String elso(JsonNode node, String... mezok) {
        String v = elsoUresNull(node, mezok);
        return v == null ? "" : v;
    }

    private static String elsoUresNull(JsonNode node, String... mezok) {
        if (node == null) {
            return null;
        }
        for (String m : mezok) {
            if (node.has(m) && !node.get(m).isNull()) {
                JsonNode ertek = node.get(m);
                String v = ertek.isNumber() ? ertek.numberValue().toString() : ertek.asText("").trim();
                if (!v.isEmpty() && !"null".equalsIgnoreCase(v)) {
                    return v;
                }
            }
        }
        return null;
    }

    private static void putMenny(ObjectNode item, double ertek) {
        if (Math.abs(ertek - Math.rint(ertek)) < 0.0001) {
            item.put("Menny", (long) Math.rint(ertek));
        } else {
            item.put("Menny", ertek);
        }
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
}
