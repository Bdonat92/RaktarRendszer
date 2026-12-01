package MunkaKezeles.gipszarajanlat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bizonytalan költségvetési sor illesztése a meglévő Gemini kulccsal.
 * A modelllista a levélírásé: előbb gemini-3.5-flash-lite, utána gemini-3.8-flash.
 * Időtúllépés vagy hiba esetén a sor illesztetlen marad.
 */
final class GipszKoltsegvetesGemini {

    private static final Logger NAPLO = Logger.getLogger(GipszKoltsegvetesGemini.class.getName());
    private static final int TIMEOUT_MP = 15;
    private static final List<String> MODELLEK = List.of(
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash");
    private static final Pattern SZAM = Pattern.compile("-?\\d+");

    private final String apiKey;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    private GipszKoltsegvetesGemini(String apiKey) {
        this.apiKey = apiKey;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    }

    /** Null, ha nincs kulcs az e-mail beállításban és a környezetben sem. */
    static GipszKoltsegvetesGemini letrehoz(GipszTarolo tarolo) {
        String kulcs = elso(
                tarolo == null ? "" : tarolo.beallitasSzoveg("email_ai_gemini_key"),
                tarolo == null ? "" : tarolo.beallitasSzoveg("ai_gemini_key"),
                tarolo == null ? "" : tarolo.beallitasSzoveg("gemini_api_key"),
                kornyezet("GEMINI_API_KEY"),
                kornyezet("GOOGLE_API_KEY"),
                kornyezet("EMAIL_AI_GEMINI_KEY"));
        if (kulcs.isEmpty()) {
            return null;
        }
        return new GipszKoltsegvetesGemini(kulcs);
    }

    /**
     * @return a választott norma azonosítója, 0 ha egyik jelölt sem illik, −1 ha a hívás nem sikerült
     */
    int valaszt(String tetel, String egyseg, List<GipszNorma> jeloltek) {
        if (jeloltek == null || jeloltek.isEmpty()) {
            return -1;
        }
        Set<Integer> engedelyezett = new LinkedHashSet<>();
        StringBuilder lista = new StringBuilder();
        int db = 0;
        for (GipszNorma norma : jeloltek) {
            if (norma == null || norma.id <= 0) {
                continue;
            }
            if (!engedelyezett.add(norma.id)) {
                continue;
            }
            String nev = norma.nev == null ? "" : norma.nev.trim();
            if (nev.length() > 140) {
                nev = nev.substring(0, 140);
            }
            String mertek = norma.egyseg == null ? "" : norma.egyseg.trim();
            lista.append(norma.id).append(' ').append(nev).append(" [").append(mertek).append("]\n");
            db++;
            if (db >= 15) {
                break;
            }
        }
        if (engedelyezett.isEmpty()) {
            return -1;
        }
        String szoveg = tetel == null ? "" : tetel.trim();
        if (szoveg.length() > 500) {
            szoveg = szoveg.substring(0, 500);
        }
        String mertek = egyseg == null || egyseg.isBlank() ? "nincs" : egyseg.trim();
        String prompt = "Egy árazatlan költségvetési tételhez válassz egy normát a jelöltek közül.\n"
                + "Tétel: " + szoveg + "\n"
                + "Egység: " + mertek + "\n"
                + "Jelöltek:\n"
                + lista
                + "Ha egyik sem illik, a válasz: 0\n"
                + "Csak egy azonosító számot írj, mást ne.";
        boolean kulcsRossz = false;
        for (String modell : MODELLEK) {
            if (kulcsRossz) {
                break;
            }
            try {
                String valasz = hiv(modell, prompt);
                if (valasz == null) {
                    continue;
                }
                if (valasz.startsWith("HTTP 401") || valasz.startsWith("HTTP 403")) {
                    kulcsRossz = true;
                    NAPLO.info("Költségvetés Gemini: a kulcs elutasítva (" + valasz + ").");
                    continue;
                }
                if (valasz.startsWith("HTTP ") || valasz.startsWith("HIBA")) {
                    NAPLO.info("Költségvetés Gemini " + modell + ": " + rovid(valasz));
                    continue;
                }
                int id = idValasz(valasz, engedelyezett);
                if (id >= 0) {
                    return id;
                }
                NAPLO.info("Költségvetés Gemini " + modell + " nem adott jelöltet: " + rovid(valasz));
            } catch (Exception ex) {
                NAPLO.info("Költségvetés Gemini " + modell + " hiba: " + rovid(ex.getMessage()));
            }
        }
        return -1;
    }

    /** Null: üres válasz, érdemes a következő modellt próbálni. Egyébként a szöveg vagy HTTP/HIBA előtag. */
    private String hiv(String modell, String prompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + modell + ":generateContent";
        Map<String, Object> body = new HashMap<>();
        body.put("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
        body.put("generationConfig", Map.of("temperature", 0, "maxOutputTokens", 16));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(TIMEOUT_MP))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int status = response.statusCode();
        String nyers = response.body() == null ? "" : response.body();
        if (status == 401 || status == 403) {
            return "HTTP " + status;
        }
        if (status < 200 || status >= 300) {
            return "HTTP " + status + " " + rovid(nyers);
        }
        if (nyers.isBlank()) {
            return null;
        }
        JsonNode root = mapper.readTree(nyers);
        String tartalom = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        return tartalom == null || tartalom.isBlank() ? null : tartalom;
    }

    private static int idValasz(String szoveg, Set<Integer> engedelyezett) {
        Matcher m = SZAM.matcher(szoveg);
        Integer elso = null;
        while (m.find()) {
            int ertek;
            try {
                ertek = Integer.parseInt(m.group());
            } catch (NumberFormatException ex) {
                continue;
            }
            if (elso == null) {
                elso = ertek;
            }
            if (ertek > 0 && engedelyezett.contains(ertek)) {
                return ertek;
            }
        }
        if (elso != null && elso == 0) {
            return 0;
        }
        return -1;
    }

    private static String elso(String... ertekek) {
        if (ertekek == null) {
            return "";
        }
        for (String ertek : ertekek) {
            if (ertek != null && !ertek.isBlank()) {
                return ertek.trim();
            }
        }
        return "";
    }

    private static String kornyezet(String kulcs) {
        try {
            String ertek = System.getenv(kulcs);
            return ertek == null ? "" : ertek.trim();
        } catch (SecurityException ex) {
            return "";
        }
    }

    private static String rovid(String szoveg) {
        if (szoveg == null) {
            return "";
        }
        String t = szoveg.replace('\n', ' ').trim();
        return t.length() > 180 ? t.substring(0, 180) : t;
    }
}
