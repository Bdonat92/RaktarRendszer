package EpuletTervezo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * FLUX.2 [max] látvány a Black Forest Labsnél. A kulcs a hívótól jön, nem a
 * kérésből. A hálózat a {@link Halozat} felületen érkezik, ezért a teszt nem
 * megy ki a netre. A modell tárolóját ez az osztály nem írja.
 *
 * <p>A hivatalos út: {@code POST https://api.bfl.ai/v1/flux-2-max}, fejléc
 * {@code x-key}. A válasz {@code polling_url} mezőjét kérdezi, amíg a
 * {@code status} Ready, majd a {@code result.sample} képet tölti le.
 */
public final class EpuletLatvany {

    /** A geometriát tartó első mondat. A FLUX prompt ezzel kezdődik. */
    public static final String TARTO_MONDAT = "A fal, az ablak, az ajtó, a tető és a helyiség kontúrja "
            + "maradjon a képen ott, ahol a szín- és a mélységkép mutatja.";
    public static final String NINCS_KULCS = "Nincs látványterv-kulcs.";
    public static final String NEM_KESZULT = "A látvány nem készült el.";
    public static final String CSOMAG = "A látvány képcsomagja nem teljes.";

    private static final String VEGPONT = "https://api.bfl.ai/v1/flux-2-max";
    private static final long POLL_MS = 500L;
    private static final long HATAR_MS = 90_000L;
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Logger NAPLO = Logger.getLogger(EpuletLatvany.class.getName());

    private EpuletLatvany() {
    }

    /**
     * Egy HTTP kör. A teszt saját megvalósítást ad, az éles hívás az
     * {@link #eloHalozat()}.
     */
    public interface Halozat {
        Valasz kuldes(String url, String modszer, String xKey, String jsonTest)
                throws IOException, InterruptedException;
    }

    /** HTTP státusz és nyers test. A kulcs nincs a testben. */
    public static final class Valasz {
        public final int status;
        public final byte[] test;

        public Valasz(int status, byte[] test) {
            this.status = status;
            this.test = test == null ? new byte[0] : test;
        }
    }

    /** Siker esetén PNG bájt, különben magyar hiba és 400 vagy 502. */
    public static final class Eredmeny {
        public final byte[] png;
        public final String hiba;
        public final int status;

        private Eredmeny(byte[] png, String hiba, int status) {
            this.png = png;
            this.hiba = hiba;
            this.status = status;
        }

        static Eredmeny kep(byte[] png) {
            return new Eredmeny(png, null, 200);
        }

        static Eredmeny hiba(int status, String uzenet) {
            return new Eredmeny(null, uzenet, status);
        }

        public boolean siker() {
            return png != null && status == 200;
        }
    }

    /** Éles hálózat. Átirányításkor a kulcsos kérés nem követi a másik gépet. */
    public static Halozat eloHalozat() {
        return EloHalozat.PELDANY;
    }

    /**
     * A böngésző JSON-ja: {@code szin}, {@code melyseg}, {@code el}, {@code szoveg}.
     * Üres kulcsnál nincs hívás.
     */
    public static Eredmeny aKeresbol(String kulcs, String json, Halozat halozat) {
        if (kulcs == null || kulcs.isBlank()) {
            return Eredmeny.hiba(400, NINCS_KULCS);
        }
        try {
            JsonNode root = MAPPER.readTree(json == null ? "" : json);
            if (root == null || !root.isObject()) {
                return Eredmeny.hiba(400, CSOMAG);
            }
            return keszit(kulcs, mezo(root, "szin"), mezo(root, "melyseg"), mezo(root, "el"),
                    mezo(root, "szoveg"), halozat);
        } catch (Exception ex) {
            return Eredmeny.hiba(400, CSOMAG);
        }
    }

    /**
     * Szín, mélység és él PNG, base64, {@code data:} előtag nélkül megy a FLUX-nak.
     * Üres kulcs: {@link #NINCS_KULCS}, hálózat nélkül. Hálózat, időtúllépés vagy
     * hibás válasz: {@link #NEM_KESZULT}. Nem dob a felületre.
     */
    public static Eredmeny keszit(String kulcs, String szin, String melyseg, String el, String szoveg, Halozat halozat) {
        if (kulcs == null || kulcs.isBlank()) {
            return Eredmeny.hiba(400, NINCS_KULCS);
        }
        String szin64 = nyersKep(szin);
        String mely64 = nyersKep(melyseg);
        String el64 = nyersKep(el);
        if (szin64.isEmpty() || mely64.isEmpty() || el64.isEmpty()) {
            return Eredmeny.hiba(400, CSOMAG);
        }
        if (halozat == null) {
            return Eredmeny.hiba(502, NEM_KESZULT);
        }
        String tisztaKulcs = kulcs.trim();
        try {
            String test = kerestest(prompt(szoveg), szin64, mely64, el64);
            Valasz inditas = halozat.kuldes(VEGPONT, "POST", tisztaKulcs, test);
            if (inditas.status < 200 || inditas.status >= 300) {
                return Eredmeny.hiba(502, NEM_KESZULT);
            }
            JsonNode root = MAPPER.readTree(inditas.test);
            String polling = root.path("polling_url").asText("").trim();
            if (!biztonsagos(polling)) {
                return Eredmeny.hiba(502, NEM_KESZULT);
            }
            byte[] png = varakozik(halozat, tisztaKulcs, polling);
            if (png == null) {
                return Eredmeny.hiba(502, NEM_KESZULT);
            }
            return Eredmeny.kep(png);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Eredmeny.hiba(502, NEM_KESZULT);
        } catch (Exception ex) {
            NAPLO.log(Level.INFO, "A látvány hívása megszakadt: {0}", ex.getClass().getSimpleName());
            return Eredmeny.hiba(502, NEM_KESZULT);
        }
    }

    static String prompt(String szoveg) {
        String t = szoveg == null ? "" : szoveg.trim();
        if (t.startsWith(TARTO_MONDAT)) {
            return t;
        }
        if (t.isEmpty()) {
            return TARTO_MONDAT;
        }
        return TARTO_MONDAT + " " + t;
    }

    /** A {@code data:image/...;base64,} előtag és a whitespace lekerül. */
    static String nyersKep(String kep) {
        if (kep == null) {
            return "";
        }
        String t = kep.trim();
        int vesszo = t.indexOf(',');
        if (t.regionMatches(true, 0, "data:", 0, 5) && vesszo >= 0) {
            t = t.substring(vesszo + 1);
        }
        StringBuilder ki = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (!Character.isWhitespace(c)) {
                ki.append(c);
            }
        }
        return ki.toString();
    }

    private static String mezo(JsonNode root, String nev) {
        JsonNode node = root.get(nev);
        if (node == null || node.isNull()) {
            return "";
        }
        return node.asText("");
    }

    private static String kerestest(String prompt, String szin, String melyseg, String el) throws IOException {
        ObjectNode body = MAPPER.createObjectNode();
        body.put("prompt", prompt);
        body.put("prompt_upsampling", false);
        body.put("input_image", szin);
        body.put("input_image_2", melyseg);
        body.put("input_image_3", el);
        body.put("output_format", "png");
        return MAPPER.writeValueAsString(body);
    }

    private static byte[] varakozik(Halozat halozat, String kulcs, String polling)
            throws IOException, InterruptedException {
        long hatar = System.nanoTime() + Duration.ofMillis(HATAR_MS).toNanos();
        for (int kor = 0; kor < 180; kor++) {
            String xKey = bflHost(polling) ? kulcs : null;
            Valasz valasz = halozat.kuldes(polling, "GET", xKey, null);
            if (valasz.status < 200 || valasz.status >= 300) {
                return null;
            }
            JsonNode root;
            try {
                root = MAPPER.readTree(valasz.test);
            } catch (Exception ex) {
                return null;
            }
            String status = root.path("status").asText("");
            if ("Ready".equalsIgnoreCase(status)) {
                return letolt(halozat, root.path("result").path("sample").asText(""));
            }
            if (lezartHiba(status) || System.nanoTime() >= hatar) {
                return null;
            }
            Thread.sleep(POLL_MS);
        }
        return null;
    }

    private static byte[] letolt(Halozat halozat, String sample) throws IOException, InterruptedException {
        String cim = sample == null ? "" : sample.trim();
        if (cim.isEmpty()) {
            return null;
        }
        if (cim.regionMatches(true, 0, "data:image/", 0, 11) || !cim.contains("://")) {
            return pngVagySemmi(dekodal(nyersKep(cim)));
        }
        if (!biztonsagos(cim)) {
            return null;
        }
        Valasz kep = halozat.kuldes(cim, "GET", null, null);
        if (kep.status < 200 || kep.status >= 300) {
            return null;
        }
        return pngVagySemmi(kep.test);
    }

    private static byte[] pngVagySemmi(byte[] adat) {
        if (adat == null || adat.length < 8) {
            return null;
        }
        boolean png = (adat[0] & 0xFF) == 0x89
                && adat[1] == 0x50
                && adat[2] == 0x4E
                && adat[3] == 0x47
                && adat[4] == 0x0D
                && adat[5] == 0x0A
                && adat[6] == 0x1A
                && adat[7] == 0x0A;
        return png ? adat : null;
    }

    private static byte[] dekodal(String base64) {
        try {
            return java.util.Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static boolean lezartHiba(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String s = status.trim().toLowerCase(Locale.ROOT);
        return "error".equals(s)
                || "failed".equals(s)
                || "request moderated".equals(s)
                || "content moderated".equals(s)
                || "task not found".equals(s);
    }

    private static boolean bflHost(String url) {
        String host = host(url);
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        return "bfl.ai".equals(h) || h.endsWith(".bfl.ai");
    }

    /** https, felhasználónév nélkül, nem helyi és nem magáncím. */
    private static boolean biztonsagos(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null) {
            return false;
        }
        String host = uri.getHost();
        if (host == null || host.isBlank() || privatHost(host)) {
            return false;
        }
        return true;
    }

    private static String host(String url) {
        try {
            return URI.create(url).getHost();
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static boolean privatHost(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        if ("localhost".equals(h) || h.endsWith(".localhost") || h.endsWith(".local")
                || "127.0.0.1".equals(h) || "0.0.0.0".equals(h) || "::1".equals(h) || "[::1]".equals(h)) {
            return true;
        }
        String[] resz = h.split("\\.");
        if (resz.length != 4) {
            return false;
        }
        int[] okt = new int[4];
        for (int i = 0; i < 4; i++) {
            if (resz[i].isEmpty() || !csakSzam(resz[i])) {
                return false;
            }
            try {
                okt[i] = Integer.parseInt(resz[i]);
            } catch (NumberFormatException ex) {
                return true;
            }
            if (okt[i] < 0 || okt[i] > 255) {
                return true;
            }
        }
        if (okt[0] == 10 || okt[0] == 127 || okt[0] == 0) {
            return true;
        }
        if (okt[0] == 169 && okt[1] == 254) {
            return true;
        }
        if (okt[0] == 192 && okt[1] == 168) {
            return true;
        }
        return okt[0] == 172 && okt[1] >= 16 && okt[1] <= 31;
    }

    private static boolean csakSzam(String szoveg) {
        for (int i = 0; i < szoveg.length(); i++) {
            char c = szoveg.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private static final class EloHalozat implements Halozat {
        static final EloHalozat PELDANY = new EloHalozat();
        private final HttpClient api = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        private final HttpClient letoltes = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        @Override
        public Valasz kuldes(String url, String modszer, String xKey, String jsonTest)
                throws IOException, InterruptedException {
            boolean kulcs = xKey != null && !xKey.isBlank();
            HttpRequest.Builder kerdes = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(60));
            if (kulcs) {
                kerdes.header("x-key", xKey);
                kerdes.header("accept", "application/json");
            }
            if ("POST".equals(modszer)) {
                kerdes.header("Content-Type", "application/json; charset=UTF-8");
                String test = jsonTest == null ? "{}" : jsonTest;
                kerdes.POST(HttpRequest.BodyPublishers.ofString(test, StandardCharsets.UTF_8));
            } else {
                kerdes.GET();
            }
            HttpClient kliens = kulcs ? api : letoltes;
            HttpResponse<byte[]> valasz = kliens.send(kerdes.build(), HttpResponse.BodyHandlers.ofByteArray());
            byte[] test = valasz.body();
            return new Valasz(valasz.statusCode(), test == null ? new byte[0] : test);
        }
    }
}
