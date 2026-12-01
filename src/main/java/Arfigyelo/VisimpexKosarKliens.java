package Arfigyelo;

import Arfigyelo.ArfigyeloTarolo.Webshop;
import Arfigyelo.VectorKosarKliens.KosarTetel;
import Arfigyelo.VectorKosarKliens.MuveletEredmeny;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Visimpex kosár + rendelés-előkészítés (dry-run): belépett munkamenettel Vue/axios végpontok.
 * Végleges leadás ({@code Ellenorzes/Next}) szándékosan ki van kapcsolva.
 */
public final class VisimpexKosarKliens {

    private static final ObjectMapper JSON = new ObjectMapper();
    /** enumOldalak: Cikklista=7 (1 = Cikkcsoport — az rossz Oldal ghost sort adhat). */
    private static final int OLDAL_CIKKLISTA = 7;
    /** Mini kosár frissítő gomb (KosarModositClick) Oldal értéke. */
    private static final int OLDAL_MINI_KOSAR = 100;
    private static final int OLDAL_KOSAR_TARTALOM = 101;
    /**
     * Visszaigazoló e-mail a Visimpex rendelés fejlécre (Belépett partner).
     * Élő probe: {@code RendelesFej.Email} már ez a cím.
     */
    public static final String RENDELES_VISSZAIGAZO_EMAIL = "edgarborota@gmail.com";
    /** {@code true} = szabad a végleges {@code Ellenorzes/Next}; alapból tilos. */
    public static final boolean RENDELES_VEGLEGESITES_ELES = false;
    /**
     * Web UI {@code GetKosar} {@code headers.vars} (TemplateVariables): enélkül a szerver
     * csak csonka sort ad (nincs CIKKNEV / BRUTTONETTOERTEK / TOMEG) — a diag netto=null így keletkezett.
     */
    private static final String GET_KOSAR_VARS = String.join(";",
            "ALAPME", "BERENDKOD", "BRUTTONETTOERTEK", "BRUTTONETTOERTEKNINCSDNEMstring",
            "BRUTTONETTOERTEKstring", "BRUTTONETTOKEDVAR", "BRUTTONETTOKEDVARNINCSDNEMstring",
            "CIKKID", "CIKKINDEXKEPURLORNOIMAGE", "CIKKLINK", "CIKKME", "CIKKNEV", "CIKKSZAM",
            "DOBOZ", "ERTMENNY", "GYARTO", "HID", "HTML_CIKKNEV", "KONDICIOID", "KONDICIONEV",
            "KOSARBARAKHATO", "MENNY", "NettoMeArDNEMnelkul", "POZITIV_CIKKID", "QTY",
            "RENDELKEZESREALLAS", "TOMEG", "TSZAM", "WEBDNEM", "modosithato", "torolheto");

    private final Webshop shop;
    private ArLekero.Munkamenet munkamenet;
    /** Utolsó kosárba rakás / diag ellenőrzőpont-naplója (UI + fájl). */
    private String utolsoDiagNaplo = "";

    public VisimpexKosarKliens(Webshop shop) {
        this.shop = shop;
    }

    /** Kézi vs távoli összehasonlító ellenőrzőpontok szövege. */
    public String utolsoDiagNaplo() {
        return utolsoDiagNaplo == null ? "" : utolsoDiagNaplo;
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
        VisimpexKosarFrissitoJelzo.get().start();
    }

    /** Böngésző Mini kosár Vue frissítése (userscript jelző). */
    private static void jelzoFrissites() {
        try {
            VisimpexKosarFrissitoJelzo.get().bump();
        } catch (Exception ignored) {
        }
    }

    public List<KosarTetel> kosarOlvas() throws IOException, InterruptedException {
        biztosKapcsolat();
        return parseGetKosar(getKosarNyers(munkamenet.shopEredet()));
    }

    /** GetKosar a web UI {@code vars} fejlécével — teljes sor (ár, név, tömeg). */
    private String getKosarNyers(String origin) throws IOException, InterruptedException {
        ObjectNode torzs = JSON.createObjectNode();
        torzs.put("Oldal", OLDAL_KOSAR_TARTALOM);
        Map<String, String> fej = new LinkedHashMap<>();
        fej.put("vars", GET_KOSAR_VARS);
        return munkamenet.postJson(origin + "/kosar/GetKosar", torzs.toString(),
                origin + "/rendeles/tartalom", fej);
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
        // Elsődleges: SKU → CIKKID (CikkKereses) → /kosar/TeddKosarba (web UI _GetItems, Oldal=7);
        // ez ad valódi sort nettó/bruttó összeggel. A TeddKosarbaCikkszam csak tartalék
        // (display-only szellem-sort adhat, ezért ghost-gate + rollback + egyszeri újrapróba).
        String origin = munkamenet.shopEredet();
        boolean cikkszammal = visimpexValodiCikkszam(cikkszam);
        String cikkId = null;
        if (cikkszammal) {
            cikkId = cikkIdCikkszambol(origin, cikkszam);
        }
        if (ures(cikkId)) {
            cikkId = ArKereso.pozitivCikkIdSzoveg(belsoId);
        }
        List<String> vegpontok = new ArrayList<>();
        if (!ures(cikkId)) {
            vegpontok.add(VEGPONT_CIKKID);
        }
        if (cikkszammal) {
            vegpontok.add(VEGPONT_CIKKSZAM);
        }
        if (vegpontok.isEmpty()) {
            return MuveletEredmeny.hiba(
                    "Érvénytelen Visimpex azonosító. Párosítsd a konkrét változat cikkszámát "
                            + "(pl. 001-003-001-003), ne a család gk_… kódját.");
        }
        MuveletEredmeny utolso = null;
        for (String vegpont : vegpontok) {
            Kiserlet k = hozzaadVegponton(origin, vegpont, belsoId, cikkId, cikkszam, mennyiseg);
            if (!k.ghost) {
                return k.eredmeny;
            }
            utolso = k.eredmeny;
        }
        return utolso;
    }

    private static final String VEGPONT_CIKKID = "/kosar/TeddKosarba";
    private static final String VEGPONT_CIKKSZAM = "/kosar/TeddKosarbaCikkszam";

    private static final class Kiserlet {
        final MuveletEredmeny eredmeny;
        final boolean ghost;

        Kiserlet(MuveletEredmeny eredmeny, boolean ghost) {
            this.eredmeny = eredmeny;
            this.ghost = ghost;
        }
    }

    /** Egy hozzáadási próba; ghost esetén a sort visszagörgeti és ghost=true-t jelez. */
    private Kiserlet hozzaadVegponton(String origin, String vegpont, String belsoId, String cikkId,
            String cikkszam, double mennyiseg) throws IOException, InterruptedException {
        ObjectNode item = JSON.createObjectNode();
        ObjectNode torzs = JSON.createObjectNode();
        ArrayNode items = JSON.createArrayNode();
        if (VEGPONT_CIKKSZAM.equals(vegpont)) {
            item.put("Cikkszam", cikkszam.trim());
            putMenny(item, mennyiseg);
            items.add(item);
            torzs.set("Items", items);
            // A web UI nem küld Oldal/PreventRedirect mezőket erre a végpontra.
        } else {
            // Web UI _GetItems: CikkId, Menny, KondicioId, GartipusId, FizmodId, CsomagFocikkId,
            // KosarTszam, HasznaltCikkId (+ Vue item objektum — azt kihagyjuk).
            putCikkId(item, cikkId);
            putMenny(item, mennyiseg);
            item.putNull("KondicioId");
            item.putNull("GartipusId");
            item.putNull("FizmodId");
            item.putNull("CsomagFocikkId");
            item.putNull("KosarTszam");
            item.putNull("HasznaltCikkId");
            items.add(item);
            torzs.set("Items", items);
            torzs.put("Oldal", OLDAL_CIKKLISTA);
            torzs.put("CikkReszletesOldal", false);
            torzs.put("PreventRedirect", true);
            torzs.putNull("RedirectUrl");
        }
        StringBuilder diag = new StringBuilder();
        diagPont(diag, "0", "Session", "origin=" + origin + " vegpont=" + vegpont);
        diagPont(diag, "1", "Tedd kérés (távoli)", torzs.toString());
        diagPont(diag, "1b", "Kézi webshop Tedd",
                "Items: CikkId+Menny+null mezők, Oldal=7 (Cikklista); siker után VueKosarUpdate → GetKosarSumma");
        String valasz = munkamenet.postJson(origin + vegpont, torzs.toString(), origin + "/");
        diagPont(diag, "2", "Tedd válasz", rovidValaszDiag(valasz));
        // KFoglalt=0 a Visimpexnél gyakran így jön (kézi és távoli); a web _MennyisegekEgyeznek ezt nézi.
        diagPont(diag, "2b", "GetKosar vars fejléc",
                "küldve (" + GET_KOSAR_VARS.split(";").length + " mező) — enélkül a sor ár/név/tömeg üres");
        MuveletEredmeny eredmeny = parseMuvelet(valasz, "A tétel bekerült a Visimpex kosárba.");
        if (!eredmeny.ok) {
            mentDiag(diag, "FAIL Tedd");
            return new Kiserlet(eredmeny, false);
        }
        // A válasz TetelLista cikkId-je a helyes változat (GetKosar POZITIV_CIKKID).
        String valaszCikkId = tetelCikkIdAValaszbol(valasz);
        List<KosarTetel> utan = kosarOlvas();
        List<KosarTetel> talalt = VectorKosarKliens.egyezoTetelek(utan,
                elsoNemUres(valaszCikkId, cikkId), cikkszam);
        if (talalt.isEmpty() && !ures(belsoId)) {
            talalt = VectorKosarKliens.egyezoTetelek(utan, belsoId, cikkszam);
        }
        diagPont(diag, "3", "GetKosar egyező sorok", sorokDiag(talalt));
        if (talalt.isEmpty()) {
            mentDiag(diag, "FAIL GetKosar üres");
            return new Kiserlet(MuveletEredmeny.hiba(
                    "A Visimpex nem tette a kosárba a tételt (GetKosar üres a CIKKID/cikkszámra)."), true);
        }
        boolean vanTszam = false;
        for (KosarTetel t : talalt) {
            if (!ures(t.kosarTszam)) {
                vanTszam = true;
                break;
            }
        }
        Double osszeg = kosarSummaNetto();
        diagPont(diag, "4", "GetKosarSumma Tedd után",
                "netto=" + osszeg + " (kézi web: VueKosarUpdate ezt hívja; távoli: csak API)");
        // GetKosarSumma null = gyanús (nem „OK”); a Mini kosár 0 Ft-ja így jön létre.
        boolean ghost = !vanTszam || osszeg == null || osszeg <= 0.0001;
        if (ghost) {
            // Rollback: POZITIV_CIKKID (t.id) + TSZAM minden egyező sorra; a negatív oldal-id nem használható.
            String tartalekId = elsoNemUres(valaszCikkId, cikkId);
            for (KosarTetel t : talalt) {
                try {
                    modosít(elsoNemUres(t.id, tartalekId), elsoNemUres(t.cikkszam, cikkszam), t.kosarTszam, 0);
                } catch (Exception ignored) {
                }
            }
            mentDiag(diag, "FAIL ghost (TSZAM/summa)");
            return new Kiserlet(MuveletEredmeny.hiba(
                    "A Visimpex szellem-sort adott (sor látszik, nettó/bruttó 0 Ft). "
                            + "Párosítsd újra a konkrét változatot (001-… cikkszám), majd rakd be újra."), true);
        }
        // Háttérben ugyanaz, mint a doboz melletti frissítő ikon (KosarModositClick) — oldal nem nyílik.
        try {
            String frissitoTorzs = kosarSorFrissitoGomb(origin, elsoNemUres(valaszCikkId, cikkId), cikkszam);
            diagPont(diag, "5", "Frissítő gomb Modosit (háttér)",
                    frissitoTorzs == null ? "(nincs sor)" : frissitoTorzs);
        } catch (Exception ex) {
            diagPont(diag, "5", "Frissítő gomb HIBA", String.valueOf(ex.getMessage()));
        }
        Double osszegUtan = kosarSummaNetto();
        diagPont(diag, "6", "GetKosarSumma frissítő után", "netto=" + osszegUtan);
        diagPont(diag, "7", "Kézi vs távoli eltérés",
                "Kézi: Tedd Success → VueKosarUpdate → böngésző GetKosarSumma → fejléc/lábléc."
                        + " Távoli: szerver Summa OK, de a nyitott Visimpex lap Vue-ja nem kap VueKosarUpdate-et"
                        + " — ezért 0 Ft, amíg a doboz melletti frissítő / F5 le nem fut a böngészőben.");
        if (osszegUtan == null || osszegUtan <= 0.0001) {
            mentDiag(diag, "FAIL summa 0 frissítő után");
            return new Kiserlet(MuveletEredmeny.hiba(
                    "A Visimpex kosárba került a tétel, de a nettó összeg 0 Ft maradt (frissítő után is)."),
                    true);
        }
        mentDiag(diag, "OK szerver summa=" + osszegUtan);
        jelzoFrissites();
        String nettoSzoveg = String.format(Locale.GERMAN, "%,.0f", osszegUtan).replace('\u00a0', ' ');
        return new Kiserlet(MuveletEredmeny.ok(
                "A tétel bekerült a Visimpex kosárba (nettó " + nettoSzoveg + " Ft)."), false);
    }

    /**
     * Lépésenkénti ellenőrzőpontok: ugyanazt csinálja, mint a kosárba rakás, és visszaadja
     * a kézi webshop vs távoli API összehasonlító naplót (fájlba is írja).
     */
    public String diagnosztika(String belsoId, String cikkszam, double mennyiseg)
            throws IOException, InterruptedException {
        MuveletEredmeny r = hozzaad(belsoId, cikkszam, "diag", mennyiseg);
        StringBuilder sb = new StringBuilder();
        sb.append("Eredmény: ").append(r.ok ? "OK" : "HIBA").append(" — ").append(r.uzenet).append('\n');
        sb.append(utolsoDiagNaplo());
        sb.append("\nNapló fájl: ").append(diagFajlUt());
        return sb.toString();
    }

    /**
     * A kosár / Mini kosár során lévő frissítő ikon ({@code KosarModositClick}) szerverhívása
     * háttérben: {@code ModositKosar} a GetKosar nyers {@code CIKKID}-jével (gyakran negatív),
     * {@code KosarTszam}, {@code BerendKod}, {@code ErMenny}; Oldal=101 majd 100.
     *
     * @return az utolsó elküldött Modosit JSON (diag), vagy null
     */
    private String kosarSorFrissitoGomb(String origin, String pozitivCikkId, String cikkszam)
            throws IOException, InterruptedException {
        String gk = getKosarNyers(origin);
        JsonNode root = JSON.readTree(gk == null ? "{}" : gk);
        JsonNode data = adatCsomo(root);
        String berendFej = elsoUresNull(data, "BerendKod", "BERENDKOD");
        JsonNode rows = sorokNode(data);
        if (rows == null || !rows.isArray()) {
            return null;
        }
        String utolsoTorzs = null;
        for (JsonNode row : rows) {
            JsonNode inside = row.path("InsideRows");
            if (!inside.isArray()) {
                continue;
            }
            for (JsonNode ir : inside) {
                String poz = elsoUresNull(ir, "POZITIV_CIKKID", "Pozitiv_CikkId");
                String sku = elsoUresNull(ir, "CIKKSZAM", "Cikkszam", "cikkszam");
                boolean egyezik = (!ures(pozitivCikkId) && pozitivCikkId.equalsIgnoreCase(poz))
                        || (!ures(cikkszam) && cikkszam.equalsIgnoreCase(sku));
                if (!egyezik) {
                    continue;
                }
                ObjectNode item = frissitoItemASorbol(ir, poz, sku);
                if (!item.has("BerendKod") || item.get("BerendKod").isNull()) {
                    if (!ures(berendFej)) {
                        try {
                            item.put("BerendKod", Long.parseLong(berendFej.trim()));
                        } catch (NumberFormatException ex) {
                            item.put("BerendKod", berendFej.trim());
                        }
                    }
                }
                // Először kosár tartalom (101), aztán Mini kosár (100) — mindkét UI Oldal értéke.
                for (int oldal : new int[] {OLDAL_KOSAR_TARTALOM, OLDAL_MINI_KOSAR}) {
                    ArrayNode items = JSON.createArrayNode();
                    items.add(item.deepCopy());
                    ObjectNode torzs = JSON.createObjectNode();
                    torzs.set("Items", items);
                    torzs.put("Oldal", oldal);
                    utolsoTorzs = torzs.toString();
                    String modValasz = munkamenet.postJson(origin + "/kosar/ModositKosar", utolsoTorzs,
                            origin + "/rendeles/tartalom");
                    // Diag: NeedReload/NeedRefresh csak a böngészőben hat (window.location.reload).
                    JsonNode md = adatCsomo(JSON.readTree(modValasz == null ? "{}" : modValasz));
                    utolsoTorzs = utolsoTorzs + " → Success=" + md.path("Success")
                            + " NeedReload=" + md.path("NeedReload")
                            + " NeedRefresh=" + md.path("NeedRefresh");
                }
            }
        }
        return utolsoTorzs;
    }

    /** KosarModositClick Items[] elem — megegyezik a web UI mezőivel. */
    private static ObjectNode frissitoItemASorbol(JsonNode ir, String poz, String sku) {
        ObjectNode item = JSON.createObjectNode();
        String nyersCikkId = elsoUresNull(ir, "CIKKID", "CikkID", "CikkId");
        if (!ures(nyersCikkId)) {
            putCikkId(item, nyersCikkId);
        } else if (!ures(poz)) {
            putCikkId(item, poz);
        }
        if (!ures(sku)) {
            item.put("Cikkszam", sku);
        }
        String tszam = elsoUresNull(ir, "TSZAM", "Tszam", "KosarTszam");
        if (!ures(tszam)) {
            try {
                item.put("KosarTszam", Long.parseLong(tszam.trim()));
            } catch (NumberFormatException ex) {
                item.put("KosarTszam", tszam.trim());
            }
        }
        String berend = elsoUresNull(ir, "BERENDKOD", "BerendKod", "berendkod");
        if (!ures(berend)) {
            try {
                item.put("BerendKod", Long.parseLong(berend.trim()));
            } catch (NumberFormatException ex) {
                item.put("BerendKod", berend.trim());
            }
        } else {
            item.putNull("BerendKod");
        }
        String doboz = elsoUresNull(ir, "DOBOZ", "Doboz", "KosarDoboz");
        if (!ures(doboz)) {
            item.put("KosarDoboz", doboz);
        } else {
            item.putNull("KosarDoboz");
        }
        String menny = elsoUresNull(ir, "MENNY", "Menny", "QTY");
        double q = 1;
        try {
            if (!ures(menny)) {
                q = Double.parseDouble(menny.replace(',', '.'));
            }
        } catch (Exception ignored) {
        }
        putMenny(item, q);
        item.put("ErMenny", q);
        item.putNull("FizmodId");
        String hid = elsoUresNull(ir, "HID", "HasznaltCikkId");
        if (!ures(hid)) {
            try {
                item.put("HasznaltCikkId", Long.parseLong(hid.trim()));
            } catch (NumberFormatException ex) {
                item.putNull("HasznaltCikkId");
            }
        } else {
            item.putNull("HasznaltCikkId");
        }
        item.putNull("Megj");
        return item;
    }

    /** GET /kosar/GetKosarSumma — a lábléc nettója; null ha nem olvasható. */
    Double kosarSummaNetto() {
        KosarSumma s = kosarSumma();
        return s == null ? null : s.netto;
    }

    /** Teljes Visimpex kosárösszeg (nettó / bruttó / tömeg / tételszám) — ugyanez a Mini kosár lábléce. */
    public KosarSumma kosarSumma() {
        try {
            biztosKapcsolat();
            String origin = munkamenet.shopEredet();
            String valasz = munkamenet.getJson(origin + "/kosar/GetKosarSumma", origin + "/rendeles/tartalom");
            return parseSumma(valasz);
        } catch (Exception ex) {
            return null;
        }
    }

    /** Visimpex GetKosarSumma mezői (web Mini kosár Össztömeg / Nettó / Bruttó). */
    public static final class KosarSumma {
        public Double netto;
        public Double brutto;
        public Double tomegKg;
        public Integer tetelszam;
        public String nettoSzoveg;
        public String bruttoSzoveg;
        public String tomegSzoveg;

        public String rovidSor() {
            StringBuilder sb = new StringBuilder();
            if (tetelszam != null) {
                sb.append(tetelszam).append(" tétel");
            }
            if (netto != null) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append("Nettó ").append(formatFt(netto)).append(" Ft");
            }
            if (brutto != null) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append("Bruttó ").append(formatFt(brutto)).append(" Ft");
            }
            if (tomegKg != null) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(String.format(Locale.GERMAN, "%.2f", tomegKg).replace('\u00a0', ' '))
                        .append(" kg");
            }
            return sb.toString();
        }

        private static String formatFt(double v) {
            return String.format(Locale.GERMAN, "%,.0f", v).replace('\u00a0', ' ');
        }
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
                jelzoFrissites();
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
        MuveletEredmeny utolso = null;
        boolean voltTalalat = false;
        // Több kör: a web TetelTorlesClick Menny=0 + nyers CIKKID + ErMenny=eredeti MENNY.
        for (int kor = 0; kor < 3; kor++) {
            List<KosarTetel> elozo = kosarOlvas();
            List<KosarTetel> celok = keresCelok(elozo, belsoId, cikkszam);
            if (celok.isEmpty()) {
                break;
            }
            voltTalalat = true;
            for (KosarTetel t : celok) {
                utolso = torolSorWebSzerint(t);
            }
        }
        List<KosarTetel> utan = kosarOlvas();
        if (keresCelok(utan, belsoId, cikkszam).isEmpty()) {
            if (voltTalalat) {
                jelzoFrissites();
            }
            return MuveletEredmeny.ok(voltTalalat
                    ? "A tétel kikerült a Visimpex kosárból."
                    : "A tétel nem volt a Visimpex kosárban.");
        }
        return utolso != null && !utolso.ok ? utolso
                : MuveletEredmeny.hiba("A tétel a törlés után is a Visimpex kosárban maradt.");
    }

    /**
     * Törlés + ellenőrzés: a tételnek tényleg ki kell kerülnie a GetKosar listából.
     * Ha eleve nem volt bent, {@code ok} (már üres). Ha marad, {@code hiba}.
     */
    public MuveletEredmeny torolEsEllenoriz(String belsoId, String cikkszam)
            throws IOException, InterruptedException {
        biztosKapcsolat();
        List<KosarTetel> elozo = kosarOlvas();
        List<KosarTetel> celok = keresCelok(elozo, belsoId, cikkszam);
        if (celok.isEmpty()) {
            return MuveletEredmeny.ok("A tétel nem volt a Visimpex kosárban.");
        }
        MuveletEredmeny utolso = null;
        for (int kor = 0; kor < 3; kor++) {
            List<KosarTetel> lista = kosarOlvas();
            List<KosarTetel> akt = keresCelok(lista, belsoId, cikkszam);
            if (akt.isEmpty()) {
                break;
            }
            for (KosarTetel t : akt) {
                // Mindig a GetKosar sor nyers CIKKID-jével törlünk (web TetelTorles).
                utolso = torolSorWebSzerint(t);
            }
        }
        if (keresCelok(kosarOlvas(), belsoId, cikkszam).isEmpty()) {
            jelzoFrissites();
            return MuveletEredmeny.ok("A tétel kikerült a Visimpex kosárból.");
        }
        return utolso != null && !utolso.ok ? utolso
                : MuveletEredmeny.hiba("A tétel a törlés után is a Visimpex kosárban maradt.");
    }

    private static List<KosarTetel> keresCelok(List<KosarTetel> lista, String belsoId, String cikkszam) {
        List<KosarTetel> celok = visimpexEgyezoTetelek(lista, belsoId, cikkszam);
        if (!celok.isEmpty()) {
            return celok;
        }
        if (!ures(belsoId)) {
            celok = visimpexEgyezoTetelek(lista, belsoId, null);
            if (!celok.isEmpty()) {
                return celok;
            }
        }
        if (!ures(cikkszam)) {
            return visimpexEgyezoTetelek(lista, null, cikkszam);
        }
        return celok;
    }

    /**
     * Rendelés előkészítés dry-run: Adatok + Ellenőrzés adatok beolvasása.
     * Nem hívja az {@code Adatok/Next} / {@code Ellenorzes/Next} véglegesítőket.
     */
    public String rendelesElokeszitesDryRun() throws IOException, InterruptedException {
        biztosKapcsolat();
        String origin = munkamenet.shopEredet();
        StringBuilder sb = new StringBuilder();
        sb.append("Visimpex rendelés előkészítés (TESZT / dry-run)\n");
        sb.append("==============================================\n");
        sb.append("Véglegesítés ELES: ")
                .append(RENDELES_VEGLEGESITES_ELES ? "IGEN" : "NEM (biztonság)")
                .append('\n');
        sb.append("Elvárt visszaigazoló e-mail: ").append(RENDELES_VISSZAIGAZO_EMAIL).append('\n');

        KosarSumma summa = kosarSumma();
        if (summa != null && !ures(summa.rovidSor())) {
            sb.append("Kosár: ").append(summa.rovidSor()).append('\n');
        } else {
            sb.append("Kosár: üres / summa nem olvasható\n");
        }

        String adatokNyers = munkamenet.postJson(origin + "/Rendeles/Adatok/GetRendelesAdatok",
                "{}", origin + "/rendeles/adatok");
        JsonNode adatok = adatCsomo(JSON.readTree(adatokNyers == null ? "{}" : adatokNyers));
        JsonNode ad = adatok.path("Adatok");
        sb.append('\n').append("--- Adatok lépés ---\n");
        sb.append("Partner: ").append(szovegMezo(ad, "partnernev")).append('\n');
        sb.append("BerendKod: ").append(szovegMezo(adatok.path("Row"), "berendkod"));
        if (ures(szovegMezo(adatok.path("Row"), "berendkod"))) {
            sb.append(szovegMezo(adatok, "BerendKod"));
        }
        sb.append('\n');
        appendValaszto(sb, "Szállítás", ad.path("szallmodokAdatok"));
        appendValaszto(sb, "Fizetés", ad.path("fizmodAdatok"));

        String ellNyers = munkamenet.postJson(origin + "/rendeles/Ellenorzes/GetRendelesAdatok",
                "{}", origin + "/rendeles/ellenorzes");
        JsonNode ell = adatCsomo(JSON.readTree(ellNyers == null ? "{}" : ellNyers));
        JsonNode fej = ell.path("RendelesFej");
        sb.append('\n').append("--- Ellenőrzés (összefoglaló) ---\n");
        String email = szovegMezo(fej, "Email");
        sb.append("RendelesFej.Email: ").append(ures(email) ? "(üres)" : email).append('\n');
        if (RENDELES_VISSZAIGAZO_EMAIL.equalsIgnoreCase(email)) {
            sb.append("E-mail egyezés: OK — a visszaigazolás erre a címre menne.\n");
        } else {
            sb.append("E-mail FIGYELEM: nem egyezik az elvárttal (")
                    .append(RENDELES_VISSZAIGAZO_EMAIL).append(").\n");
            sb.append("A Visimpex a belépett partner e-mailjét használja; ellenőrizd a fiókot.\n");
        }
        sb.append("Partner: ").append(szovegMezo(fej, "PartnerNev")).append('\n');
        sb.append("Szállítás: ").append(elsoNemUresSzoveg(
                szovegMezo(fej, "WebszallmodNev"), szovegMezo(fej, "SzallmodNev"))).append('\n');
        sb.append("Cím: ").append(elsoNemUresSzoveg(
                szovegMezo(fej, "SzallitasiAtveteliCim"), szovegMezo(fej, "SzallitasiCim"))).append('\n');
        sb.append("Dátum: ").append(elsoNemUresSzoveg(
                szovegMezo(fej, "SzallitasiAtveteliDatum"), szovegMezo(fej, "SzallDatum"))).append('\n');
        sb.append("Fizetés: ").append(szovegMezo(fej, "Fizmod")).append('\n');

        sb.append('\n').append("Leadási lánc (még NEM hívva):\n");
        sb.append("1) /Rendeles/Adatok/Next  (_RendelesAdatok payload)\n");
        sb.append("2) /rendeles/Ellenorzes/Next  ← ez a végleges megrendelés\n");
        sb.append('\n').append("Ez a dry-run nem adott le rendelést.\n");
        return sb.toString();
    }

    private static void appendValaszto(StringBuilder sb, String cimke, JsonNode valaszto) {
        if (valaszto == null || valaszto.isMissingNode() || valaszto.isNull()) {
            sb.append(cimke).append(": (nincs)\n");
            return;
        }
        String selected = szovegMezo(valaszto, "SelectedValue");
        sb.append(cimke).append(" kiválasztott id: ")
                .append(ures(selected) ? "(nincs)" : selected).append('\n');
        JsonNode ds = valaszto.path("DataSource");
        if (ds.isArray()) {
            int n = 0;
            for (JsonNode row : ds) {
                if (n++ >= 8) {
                    sb.append("  …\n");
                    break;
                }
                String id = elsoNemUresSzoveg(
                        szovegMezo(row, "fizmodid"),
                        szovegMezo(row, "WEBSZALLMODID"),
                        szovegMezo(row, "webszallmodid"),
                        szovegMezo(row, "partnercimid"));
                String nev = elsoNemUresSzoveg(
                        szovegMezo(row, "fizmodnev"),
                        szovegMezo(row, "WEBSZALLMODNEV"),
                        szovegMezo(row, "webszallmodnev"),
                        szovegMezo(row, "cim"));
                sb.append("  - ").append(ures(id) ? "?" : id).append(": ")
                        .append(ures(nev) ? "?" : nev).append('\n');
            }
        }
    }

    private static String szovegMezo(JsonNode n, String mezo) {
        if (n == null || n.isMissingNode() || n.isNull() || mezo == null) {
            return "";
        }
        JsonNode v = n.get(mezo);
        if (v == null || v.isNull()) {
            return "";
        }
        String s = v.asText();
        return s == null ? "" : s.trim();
    }

    private static String elsoNemUresSzoveg(String... ertekek) {
        if (ertekek == null) {
            return "";
        }
        for (String e : ertekek) {
            if (e != null && !e.isBlank()) {
                return e.trim();
            }
        }
        return "";
    }

    /** Visimpex kosár teljes ürítése (minden sor Menny=0, web TetelTorles payload). */
    public MuveletEredmeny torolMind() throws IOException, InterruptedException {
        biztosKapcsolat();
        int torolve = 0;
        for (int kor = 0; kor < 5; kor++) {
            List<KosarTetel> lista = kosarOlvas();
            if (lista.isEmpty()) {
                break;
            }
            for (KosarTetel t : lista) {
                MuveletEredmeny r = torolSorWebSzerint(t);
                if (r.ok) {
                    torolve++;
                }
            }
        }
        int maradt = kosarOlvas().size();
        if (maradt == 0) {
            if (torolve > 0) {
                jelzoFrissites();
            }
            return MuveletEredmeny.ok(torolve == 0
                    ? "A Visimpex kosár már üres volt."
                    : "Visimpex kosár ürítve (" + torolve + " törlés).");
        }
        return MuveletEredmeny.hiba("Visimpex kosár ürítés után még " + maradt + " sor maradt.");
    }

    /**
     * Web {@code TetelTorlesClick}: Menny=0, ErMenny=eredeti MENNY, CikkId=nyers CIKKID (gyakran negatív),
     * Oldal=101 majd 100.
     */
    private MuveletEredmeny torolSorWebSzerint(KosarTetel t) throws IOException, InterruptedException {
        String origin = munkamenet.shopEredet();
        String keresId = elsoNemUres(t.nyersCikkId, t.id);
        ObjectNode item = modositoItemGetKosarbol(origin, keresId, t.cikkszam, t.kosarTszam, 0);
        // TetelTorles: ErMenny = eredeti sor MENNY, ne 0.
        if (t.mennyiseg > 0.0001) {
            item.put("ErMenny", t.mennyiseg);
        }
        putMenny(item, 0);
        MuveletEredmeny utolso = null;
        for (int oldal : new int[] {OLDAL_KOSAR_TARTALOM, OLDAL_MINI_KOSAR}) {
            ArrayNode items = JSON.createArrayNode();
            items.add(item.deepCopy());
            ObjectNode torzs = JSON.createObjectNode();
            torzs.set("Items", items);
            torzs.put("Oldal", oldal);
            String valasz = munkamenet.postJson(origin + "/kosar/ModositKosar", torzs.toString(),
                    origin + "/rendeles/tartalom");
            utolso = parseMuvelet(valasz, "Tétel törölve.");
        }
        return utolso == null ? MuveletEredmeny.hiba("Üres törlés válasz.") : utolso;
    }

    /** Egyezés id / pozitív id / nyers CIKKID / cikkszám alapján (UI + törlés + szinkron). */
    public static List<KosarTetel> visimpexEgyezoTetelek(List<KosarTetel> lista, String belsoId, String cikkszam) {
        List<KosarTetel> talalat = VectorKosarKliens.egyezoTetelek(lista, belsoId, cikkszam);
        if (lista == null) {
            return talalat;
        }
        if (!talalat.isEmpty()) {
            return talalat;
        }
        List<KosarTetel> nyers = new ArrayList<>();
        for (KosarTetel t : lista) {
            if (t == null) {
                continue;
            }
            boolean idNyers = !ures(belsoId) && (
                    egyezikAzon(belsoId, t.nyersCikkId)
                            || egyezikAzon(belsoId, t.id)
                            || egyezikAzon(belsoId, t.kosarTszam));
            boolean cikkNyers = !ures(cikkszam) && (
                    egyezikAzon(cikkszam, t.cikkszam)
                            || egyezikAzon(cikkszam, t.id)
                            || egyezikAzon(cikkszam, t.nyersCikkId));
            if (idNyers || cikkNyers) {
                nyers.add(t);
            }
        }
        return nyers;
    }

    private static boolean egyezikAzon(String a, String b) {
        if (ures(a) || ures(b)) {
            return false;
        }
        String x = a.trim();
        String y = b.trim();
        return x.equalsIgnoreCase(y);
    }

    private MuveletEredmeny modosít(String belsoId, String cikkszam, String kosarTszam, double mennyiseg)
            throws IOException, InterruptedException {
        biztosKapcsolat();
        if (ures(belsoId) && ures(cikkszam)) {
            return MuveletEredmeny.hiba("Hiányzik a Visimpex cikAzonosító / cikkszám.");
        }
        if (mennyiseg <= 0.0001) {
            // Törlés mindig a web TetelTorles payloadon menjen (ErMenny ≠ 0).
            List<KosarTetel> celok = visimpexEgyezoTetelek(kosarOlvas(), belsoId, cikkszam);
            if (celok.isEmpty()) {
                return MuveletEredmeny.ok("A tétel nem volt a Visimpex kosárban.");
            }
            MuveletEredmeny utolso = null;
            for (KosarTetel t : celok) {
                utolso = torolSorWebSzerint(t);
            }
            return utolso == null ? MuveletEredmeny.ok("Tétel törölve.") : utolso;
        }
        String origin = munkamenet.shopEredet();
        // Web KosarModositClick: nyers CIKKID (negatív) + BerendKod + ErMenny + …
        ObjectNode item = modositoItemGetKosarbol(origin, belsoId, cikkszam, kosarTszam, mennyiseg);
        ArrayNode items = JSON.createArrayNode();
        items.add(item);
        ObjectNode torzs = JSON.createObjectNode();
        torzs.set("Items", items);
        torzs.put("Oldal", OLDAL_KOSAR_TARTALOM);
        String valasz = munkamenet.postJson(origin + "/kosar/ModositKosar", torzs.toString(),
                origin + "/rendeles/tartalom");
        return parseMuvelet(valasz, "Mennyiség módosítva.");
    }

    /**
     * GetKosar sorból építi a web {@code KosarModositClick} Items elemét.
     * Menny = új mennyiség (QTY); ErMenny = sor eredeti MENNY.
     */
    private ObjectNode modositoItemGetKosarbol(String origin, String belsoId, String cikkszam,
            String kosarTszam, double ujMenny) throws IOException, InterruptedException {
        String gk = getKosarNyers(origin);
        JsonNode data = adatCsomo(JSON.readTree(gk == null ? "{}" : gk));
        JsonNode rows = sorokNode(data);
        if (rows != null && rows.isArray()) {
            for (JsonNode row : rows) {
                JsonNode inside = row.path("InsideRows");
                if (!inside.isArray()) {
                    continue;
                }
                for (JsonNode ir : inside) {
                    String poz = elsoUresNull(ir, "POZITIV_CIKKID", "Pozitiv_CikkId");
                    String sku = elsoUresNull(ir, "CIKKSZAM", "Cikkszam", "cikkszam");
                    String tszam = elsoUresNull(ir, "TSZAM", "Tszam", "KosarTszam");
                    boolean idOk = !ures(belsoId) && (belsoId.equalsIgnoreCase(poz)
                            || belsoId.equalsIgnoreCase(elsoUresNull(ir, "CIKKID", "CikkID", "CikkId")));
                    boolean skuOk = !ures(cikkszam) && cikkszam.equalsIgnoreCase(sku);
                    boolean tszOk = ures(kosarTszam) || kosarTszam.equals(tszam);
                    if (!(idOk || skuOk) || !tszOk) {
                        continue;
                    }
                    ObjectNode item = frissitoItemASorbol(ir, poz, sku);
                    putMenny(item, ujMenny);
                    // ErMenny marad a sor MENNY-je (frissitoItemASorbol már beírta).
                    return item;
                }
            }
        }
        // Tartalék: pozitív id (régi út), ha GetKosar nem talál sort.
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
        putMenny(item, ujMenny);
        item.put("ErMenny", ujMenny);
        item.putNull("BerendKod");
        item.putNull("KosarDoboz");
        item.putNull("FizmodId");
        item.putNull("HasznaltCikkId");
        item.putNull("Megj");
        return item;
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
            // Tipus/Fej csomagsor: csak ha van TSZAM / pozitív id — különben false-positive KOSARBAN.
            KosarTetel csomag = sorTetel(row);
            if (csomag != null && !ures(csomag.kosarTszam)
                    && (csomag.id != null || csomag.cikkszam != null)) {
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
        // GetKosar InsideRows: CIKKID = negatív oldal-id (−343835); csak POZITIV_CIKKID a valódi cikk.
        String nyers = elsoUresNull(row, "CIKKID", "CikkID", "CikkId", "cikkid", "id");
        String id = elso(row, "POZITIV_CIKKID", "Pozitiv_CikkId", "pozitiv_cikkid");
        if (ures(id)) {
            // Pozitív CIKKID vagy kis családfej (−N→+N); nagy oldal-id → null.
            id = ArKereso.pozitivCikkIdSzoveg(nyers);
        }
        String cikk = elso(row, "CIKKSZAM", "Cikkszam", "cikkszam");
        if (ures(id) && ures(cikk)) {
            return null;
        }
        KosarTetel t = new KosarTetel();
        t.id = ures(id) ? null : id;
        t.nyersCikkId = nyers;
        t.berendKod = elsoUresNull(row, "BERENDKOD", "BerendKod", "berendkod");
        t.cikkszam = ures(cikk) ? null : cikk;
        t.kosarTszam = elsoUresNull(row, "TSZAM", "Tszam", "KosarTszam", "kosarTszam");
        t.nev = elso(row, "CIKKNEV", "HTML_CIKKNEV", "nev", "Nev");
        String q = elso(row, "MENNY", "QTY", "Menny", "ErMenny", "QTY");
        try {
            t.mennyiseg = q == null || q.isBlank() ? 1 : Double.parseDouble(q.replace(',', '.'));
        } catch (Exception ex) {
            t.mennyiseg = 1;
        }
        // vars fejléc nélkül ezek üresek; vele: BRUTTONETTOKEDVAR (dobozár), BRUTTONETTOERTEK (sorösszeg).
        String netto = elso(row, "BRUTTONETTOKEDVAR", "KEDVARNETTO", "NETTO", "NettoMeArDNEMnelkul", "netto");
        try {
            if (!ures(netto)) {
                t.netto = Double.parseDouble(netto.replace(',', '.').replace(" ", "")
                        .replace("\u00a0", "").replace("&nbsp;", ""));
            }
        } catch (Exception ignored) {
        }
        return t;
    }

    static MuveletEredmeny parseMuvelet(String json, String sikerAlap) {
        try {
            JsonNode root = JSON.readTree(json == null ? "" : json);
            JsonNode data = adatCsomo(root);
            String redirect = elso(data, "Redirect");
            if (ures(redirect)) {
                redirect = elso(root, "Redirect");
            }
            if (!ures(redirect) && redirect.toLowerCase(Locale.ROOT).contains("login")) {
                return MuveletEredmeny.hiba("A Visimpex session lejárt — jelentkezz be újra a Webshopok fülön.");
            }
            JsonNode success = data.has("Success") ? data.get("Success")
                    : (root.has("Success") ? root.get("Success") : null);
            Boolean okFlag = null;
            if (success != null && !success.isNull()) {
                if (success.isBoolean()) {
                    okFlag = success.booleanValue();
                } else if (success.isNumber()) {
                    okFlag = success.intValue() == 1;
                } else {
                    String sz = success.asText("");
                    okFlag = "1".equals(sz) || "true".equalsIgnoreCase(sz);
                }
            }
            String uzenet = uzenetAMessagesbol(data.path("Messages"));
            if (ures(uzenet)) {
                uzenet = uzenetAMessagesbol(root.path("Messages"));
            }
            if (ures(uzenet)) {
                uzenet = elso(data, "MESSAGE", "Message", "HIBA");
            }
            if (vanHibaUzenet(data.path("Messages")) || vanHibaUzenet(root.path("Messages"))) {
                return MuveletEredmeny.hiba(ures(uzenet) ? "A Visimpex kosárművelet sikertelen." : uzenet);
            }
            boolean vanTetel = tetelTszamAValaszbol(json) != null
                    || (data.path("TetelLista").isArray() && data.path("TetelLista").size() > 0)
                    || (root.path("TetelLista").isArray() && root.path("TetelLista").size() > 0);
            if (okFlag != null && !okFlag) {
                return MuveletEredmeny.hiba(ures(uzenet) ? "A Visimpex kosárművelet sikertelen." : uzenet);
            }
            // Success hiányzik: csak TetelLista esetén fogadjuk el (különben ghost / hamis OK).
            if (okFlag == null && !vanTetel) {
                return MuveletEredmeny.hiba(ures(uzenet)
                        ? "A Visimpex nem igazolta a kosárműveletet (nincs Success)."
                        : uzenet);
            }
            return MuveletEredmeny.ok(ures(uzenet) ? sikerAlap : uzenet);
        } catch (Exception ex) {
            return MuveletEredmeny.hiba("A Visimpex válasza nem értelmezhető.");
        }
    }

    static Double parseSummaNetto(String json) {
        KosarSumma s = parseSumma(json);
        return s == null ? null : s.netto;
    }

    static KosarSumma parseSumma(String json) {
        try {
            JsonNode root = JSON.readTree(json == null ? "" : json);
            JsonNode data = adatCsomo(root);
            KosarSumma s = new KosarSumma();
            s.netto = elsoSzam(data, "nettoTextDnemNelkul", "nettoText", "NettoOsszeg", "NETTOOSSZEG",
                    "OsszegNetto", "Netto", "NETTO");
            if (s.netto == null) {
                s.netto = nettoMezo(data);
            }
            if (s.netto == null) {
                s.netto = nettoMezo(root);
            }
            s.brutto = elsoSzam(data, "bruttoTextDnemNelkul", "bruttoText", "BruttoOsszeg", "BRUTTOOSSZEG",
                    "OsszegBrutto", "Brutto", "BRUTTO");
            s.tomegKg = elsoSzam(data, "tomegTextMeNelkul", "tomegText", "Tomeg", "TOMEG");
            Double tetel = elsoSzam(data, "Tetelszam", "TETELSZAM", "tetelszam");
            if (tetel != null) {
                s.tetelszam = (int) Math.round(tetel);
            }
            s.nettoSzoveg = elsoUresNull(data, "nettoTextDnemNelkul", "nettoText");
            s.bruttoSzoveg = elsoUresNull(data, "bruttoTextDnemNelkul", "bruttoText");
            s.tomegSzoveg = elsoUresNull(data, "tomegTextMeNelkul", "tomegText");
            if (s.netto == null && s.brutto == null && (s.tetelszam == null || s.tetelszam == 0)) {
                return s.tetelszam != null && s.tetelszam == 0 ? s : null;
            }
            return s;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Double elsoSzam(JsonNode data, String... mezok) {
        if (data == null) {
            return null;
        }
        for (String m : mezok) {
            Double v = szamNode(data.get(m));
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    private static Double nettoMezo(JsonNode data) {
        if (data == null || !data.isObject()) {
            return null;
        }
        for (String mezo : new String[]{
            "nettoTextDnemNelkul", "nettoText", "FizetendoOsszegstringNettoDnemNelkul",
            "NettoOsszeg", "NETTOOSSZEG", "OsszegNetto",
            "Netto", "NETTO", "nettoOsszeg", "SumNetto", "Osszeg", "ERTEK", "Ertek", "NettoBrutto"
        }) {
            Double v = szamNode(data.get(mezo));
            if (v != null) {
                return v;
            }
        }
        // Tetelszam=0 egyértelműen üres összeg.
        JsonNode tetelSzam = data.get("Tetelszam");
        if (tetelSzam != null && !tetelSzam.isNull()) {
            Double n = szamNode(tetelSzam);
            if (n != null && n <= 0.0001) {
                return 0.0;
            }
        }
        return null;
    }

    private static Double szamNode(JsonNode n) {
        if (n == null || n.isNull()) {
            return null;
        }
        try {
            if (n.isNumber()) {
                return n.asDouble();
            }
            String sz = n.asText("")
                    .replace("&nbsp;", " ")
                    .replace('\u00a0', ' ')
                    .replace("Ft", "")
                    .replace("ft", "")
                    .trim()
                    .replace(" ", "")
                    .replace(',', '.');
            if (sz.isEmpty()) {
                return null;
            }
            return Double.parseDouble(sz.replaceAll("[^0-9.\\-]", ""));
        } catch (Exception ex) {
            return null;
        }
    }

    private static String tetelTszamAValaszbol(String json) {
        try {
            JsonNode root = JSON.readTree(json == null ? "" : json);
            JsonNode data = adatCsomo(root);
            JsonNode lista = data.path("TetelLista");
            if (!lista.isArray() || lista.isEmpty()) {
                lista = root.path("TetelLista");
            }
            if (!lista.isArray()) {
                return null;
            }
            for (JsonNode t : lista) {
                String tszam = elsoUresNull(t, "Tszam", "TSZAM", "KosarTszam", "tszam");
                if (!ures(tszam)) {
                    return tszam;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String tetelCikkIdAValaszbol(String json) {
        try {
            JsonNode root = JSON.readTree(json == null ? "" : json);
            JsonNode data = adatCsomo(root);
            JsonNode lista = data.path("TetelLista");
            if (!lista.isArray() || lista.isEmpty()) {
                lista = root.path("TetelLista");
            }
            if (!lista.isArray()) {
                return null;
            }
            for (JsonNode t : lista) {
                String id = elsoUresNull(t, "cikkId", "CikkId", "CIKKID");
                String pozitiv = ArKereso.pozitivCikkIdSzoveg(id);
                if (!ures(pozitiv)) {
                    return pozitiv;
                }
                JsonNode kosarRow = t.get("KosarRow");
                if (kosarRow != null && kosarRow.isObject()) {
                    String cikk = elsoUresNull(kosarRow, "Cikkszam", "CIKKSZAM");
                    // Cikkid a KosarRow-ban 0 lehet; a cikkId a TetelLista elemén a helyes.
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * CikkKereses: a SKU-hoz tartozó Table/KosarbaAdatok CIKKID (változat),
     * ne a család KA első sora vakon.
     */
    private String cikkIdCikkszambol(String origin, String cikkszam) {
        if (ures(cikkszam) || !visimpexValodiCikkszam(cikkszam)) {
            return null;
        }
        try {
            String json = munkamenet.postAjax(origin + "/cikk/lista/CikkKereses",
                    munkamenet.urlapMezok("q", cikkszam.trim(), "csoport", "1", "limit", "8",
                            "focsoportra", "0", "kiftt", "0", "csoport_hossz", "6"),
                    origin + "/");
            List<ArKereso.Talalat> talalatok = ArKereso.visimpexKereses(json, origin);
            String keresett = cikkszam.trim();
            for (ArKereso.Talalat t : talalatok) {
                if (t != null && keresett.equalsIgnoreCase(t.sku) && !ures(t.belsoId)) {
                    return ArKereso.pozitivCikkIdSzoveg(t.belsoId);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** 001-003-001-003 jellegű SKU — nem családkód (gk_…). */
    static boolean visimpexValodiCikkszam(String cikkszam) {
        if (ures(cikkszam)) {
            return false;
        }
        String t = cikkszam.trim();
        if (t.toLowerCase(Locale.ROOT).startsWith("gk_")) {
            return false;
        }
        // Család / belső kódok gyakran betűsek; a bolti SKU számot tartalmaz.
        return t.chars().anyMatch(Character::isDigit) && (t.contains("-") || t.chars().filter(Character::isDigit).count() >= 3);
    }

    private static String elsoNemUres(String a, String b) {
        if (!ures(a)) {
            return a;
        }
        if (!ures(b)) {
            return b;
        }
        return null;
    }

    private static boolean vanHibaUzenet(JsonNode messages) {
        if (messages == null || !messages.isArray()) {
            return false;
        }
        for (JsonNode m : messages) {
            JsonNode tipus = m.get("Type");
            if (tipus != null && tipus.isNumber() && tipus.intValue() == 2) {
                return true;
            }
            if (tipus != null && "2".equals(tipus.asText())) {
                return true;
            }
        }
        return false;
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

    private static void diagPont(StringBuilder diag, String kod, String cim, String reszlet) {
        diag.append("[CP").append(kod).append("] ").append(cim).append(": ").append(reszlet).append('\n');
    }

    private void mentDiag(StringBuilder diag, String vegallas) {
        diag.append("[VÉG] ").append(vegallas).append('\n');
        diag.append("Idő: ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .append('\n');
        utolsoDiagNaplo = diag.toString();
        try {
            Files.writeString(diagFajlUt(), utolsoDiagNaplo, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static Path diagFajlUt() {
        return Path.of(System.getProperty("java.io.tmpdir"), "visimpex_kosar_diag.txt");
    }

    private static String sorokDiag(List<KosarTetel> talalt) {
        if (talalt == null || talalt.isEmpty()) {
            return "(üres)";
        }
        StringBuilder sb = new StringBuilder();
        for (KosarTetel t : talalt) {
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append("id=").append(t.id)
                    .append(" nyersCIKKID=").append(t.nyersCikkId)
                    .append(" sku=").append(t.cikkszam)
                    .append(" tszam=").append(t.kosarTszam)
                    .append(" berend=").append(t.berendKod)
                    .append(" q=").append(t.mennyiseg)
                    .append(" netto=").append(t.netto);
        }
        return sb.toString();
    }

    private static String rovidValaszDiag(String valasz) {
        try {
            JsonNode data = adatCsomo(JSON.readTree(valasz == null ? "{}" : valasz));
            StringBuilder sb = new StringBuilder();
            sb.append("Success=").append(data.path("Success"));
            sb.append(" NeedReload=").append(data.path("NeedReload"));
            sb.append(" NeedRefresh=").append(data.path("NeedRefresh"));
            JsonNode lista = data.path("TetelLista");
            if (lista.isArray() && lista.size() > 0) {
                JsonNode t0 = lista.get(0);
                sb.append(" TetelLista[0]={cikkId=").append(elso(t0, "cikkId", "CikkId"));
                sb.append(" Tszam=").append(elso(t0, "Tszam", "TSZAM"));
                sb.append(" KosarbaKerult=").append(elso(t0, "KosarbaKerult"));
                sb.append(" KFoglalt=").append(elso(t0, "KFoglalt"));
                sb.append('}');
            }
            return sb.toString();
        } catch (Exception ex) {
            return valasz == null ? "(null)" : valasz.substring(0, Math.min(240, valasz.length()));
        }
    }
}
