package FoSzal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LocalAiApiServer {
    private static final Logger logger = Logger.getLogger(LocalAiApiServer.class.getName());
    private final Mysql mysql;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private ServerSocket serverSocket;
    private ExecutorService pool;
    private volatile boolean running = false;
    private int port;

    public LocalAiApiServer(Mysql mysql) {
        this.mysql = mysql;
    }

    public void start(int preferredPort) {
        if (running) {
            return;
        }
        int[] probePorts = new int[]{preferredPort, preferredPort + 1, preferredPort + 2, preferredPort + 10};
        for (int p : probePorts) {
            try {
                serverSocket = new ServerSocket();
                serverSocket.bind(new InetSocketAddress(p));
                port = p;
                pool = Executors.newFixedThreadPool(6);
                running = true;
                pool.submit(() -> {
                    while (running) {
                        try {
                            Socket client = serverSocket.accept();
                            pool.submit(() -> handleClient(client));
                        } catch (IOException ex) {
                            if (running) {
                                logger.log(Level.WARNING, "API accept hiba", ex);
                            }
                        }
                    }
                });
                logger.info("Local AI API elindult a porton: " + port);
                return;
            } catch (IOException ex) {
                logger.log(Level.WARNING, "Port foglalt vagy hiba: " + p, ex);
            }
        }
        logger.warning("Local AI API nem tudott elindulni.");
    }

    public int getPort() {
        return port;
    }

    public void stop() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
            serverSocket = null;
        }
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
    }

    private byte[] buildHttpJsonResponse(int status, Object obj) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(obj);
        String statusText;
        switch (status) {
            case 200:
                statusText = "OK";
                break;
            case 400:
                statusText = "Bad Request";
                break;
            case 405:
                statusText = "Method Not Allowed";
                break;
            case 500:
                statusText = "Internal Server Error";
                break;
            default:
                statusText = "OK";
                break;
        }
        String header = "HTTP/1.1 " + status + " " + statusText + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Connection: close\r\n\r\n";
        byte[] head = header.getBytes(StandardCharsets.UTF_8);
        byte[] full = new byte[head.length + bytes.length];
        System.arraycopy(head, 0, full, 0, head.length);
        System.arraycopy(bytes, 0, full, head.length, bytes.length);
        return full;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readJsonBody(String body) throws IOException {
        if (body == null || body.trim().isEmpty()) {
            return new HashMap<>();
        }
        return mapper.readValue(body, Map.class);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private Double doubleValue(Object value, Double defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.valueOf(String.valueOf(value).replace(",", "."));
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private Integer intValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty() && !"null".equalsIgnoreCase(value.trim())) {
                return value.trim();
            }
        }
        return "";
    }

    private String normalize(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "";
        }
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s\\.\\-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String normalizeQtyText(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "";
        }
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s\\.\\-,]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Double spokenNumberValue(String token) {
        String normalized = normalizeQtyText(token);
        if (normalized.isEmpty()) {
            return null;
        }
        return switch (normalized) {
            case "egy", "egyet" -> 1.0;
            case "ket", "kett", "ketto", "kettot" -> 2.0;
            case "harom", "harmat" -> 3.0;
            case "negy", "negyet" -> 4.0;
            case "ot", "otot" -> 5.0;
            case "hat", "hatot" -> 6.0;
            case "het", "hetet" -> 7.0;
            case "nyolc", "nyolcat" -> 8.0;
            case "kilenc", "kilencet" -> 9.0;
            case "tiz", "tizet" -> 10.0;
            default -> doubleValue(normalized, null);
        };
    }

    private String canonicalUnit(String rawUnit, String fallback) {
        String normalized = normalize(rawUnit);
        if (normalized.isEmpty()) {
            return fallback;
        }
        if ("db".equals(normalized) || normalized.startsWith("darab")) {
            return "db";
        }
        if (normalized.startsWith("tabla")) {
            return "tabla";
        }
        if (normalized.startsWith("lap")) {
            return "lap";
        }
        if (normalized.startsWith("szal")) {
            return "szal";
        }
        if (normalized.startsWith("doboz")) {
            return "doboz";
        }
        if (normalized.startsWith("zsak")) {
            return "zsak";
        }
        if (normalized.startsWith("tekercs")) {
            return "tekercs";
        }
        if (normalized.startsWith("raklap")) {
            return "raklap";
        }
        if ("fm".equals(normalized) || normalized.startsWith("folyometer")) {
            return "fm";
        }
        if ("m".equals(normalized) || normalized.startsWith("meter")) {
            return "m";
        }
        if ("kg".equals(normalized) || normalized.startsWith("kilogram")) {
            return "kg";
        }
        return fallback;
    }

    private Map<String, Object> extractSpokenQtyAndUnit(String rawText, double defaultQty, String defaultUnit) {
        Map<String, Object> out = new HashMap<>();
        out.put("qty", defaultQty);
        out.put("unit", defaultUnit);

        String qtyText = normalizeQtyText(rawText);
        String qtyToken = "(\\d+(?:[\\.,]\\d+)?|egy|egyet|ketto|kettot|ket|kett|harom|harmat|negy|negyet|ot|otot|hat|hatot|het|hetet|nyolc|nyolcat|kilenc|kilencet|tiz|tizet)";

        java.util.regex.Matcher countMatcher = java.util.regex.Pattern
                .compile("(?<![a-z0-9])" + qtyToken + "\\s*(db|darab\\w*|tabla\\w*|lap\\w*|szal\\w*|doboz\\w*|zsak\\w*|tekercs\\w*|raklap\\w*)(?![a-z])")
                .matcher(qtyText);
        if (countMatcher.find()) {
            Double qty = spokenNumberValue(countMatcher.group(1));
            if (qty != null && qty > 0) {
                out.put("qty", qty);
            }
            out.put("unit", canonicalUnit(countMatcher.group(2), defaultUnit));
            return out;
        }

        java.util.regex.Matcher measureMatcher = java.util.regex.Pattern
                .compile("(?<![a-z0-9])" + qtyToken + "\\s*(fm|folyometer\\w*|m(?![a-z])|meter\\w*|kg|kilogram\\w*)(?![a-z])")
                .matcher(qtyText);
        if (measureMatcher.find()) {
            Double qty = spokenNumberValue(measureMatcher.group(1));
            if (qty != null && qty > 0) {
                out.put("qty", qty);
            }
            out.put("unit", canonicalUnit(measureMatcher.group(2), defaultUnit));
        }
        return out;
    }

    private void applySpeechQtyOverride(String rawText, Map<String, Object> target) {
        if (target == null) {
            return;
        }
        double currentQty = doubleValue(target.get("qty"), 1.0);
        String currentUnit = firstNonBlank(text(target.get("unit")), "db");
        Map<String, Object> spoken = extractSpokenQtyAndUnit(rawText, currentQty, currentUnit);
        Double spokenQty = doubleValue(spoken.get("qty"), null);
        String spokenUnit = text(spoken.get("unit"));
        if (spokenQty != null && spokenQty > 0) {
            target.put("qty", spokenQty);
        }
        if (!spokenUnit.isEmpty()) {
            target.put("unit", spokenUnit);
        }
    }

    private String joinDistinctParts(String first, String second) {
        String a = text(first);
        String b = text(second);
        if (a.isEmpty()) {
            return b;
        }
        if (b.isEmpty()) {
            return a;
        }
        String aNorm = normalize(a);
        String bNorm = normalize(b);
        if (aNorm.contains(bNorm)) {
            return a;
        }
        if (bNorm.contains(aNorm)) {
            return b;
        }
        return a + " " + b;
    }

    private void normalizeExtractorFields(Map<String, Object> item) {
        if (item == null || item.isEmpty()) {
            return;
        }
        if (text(item.get("movement")).isEmpty()) {
            item.put("movement", firstNonBlank(
                    text(item.get("movement_type")),
                    text(item.get("action")),
                    text(item.get("direction"))));
        }
        if (text(item.get("qty")).isEmpty()) {
            Object qtyValue = item.get("quantity");
            if (qtyValue == null) {
                qtyValue = item.get("amount");
            }
            if (qtyValue == null) {
                qtyValue = item.get("count");
            }
            if (qtyValue != null) {
                item.put("qty", qtyValue);
            }
        }
        if (text(item.get("unit")).isEmpty()) {
            String unit = firstNonBlank(
                    text(item.get("measure_unit")),
                    text(item.get("item_unit")),
                    text(item.get("measure")),
                    text(item.get("unit_type")));
            if (!unit.isEmpty()) {
                item.put("unit", unit);
            }
        }
        if (text(item.get("matched_termek_id")).isEmpty()) {
            Object matchedProductId = firstNonBlank(
                    text(item.get("product_id")),
                    text(item.get("selected_product_id")),
                    text(item.get("termek_id")),
                    text(item.get("material_id"))).isEmpty()
                    ? null
                    : firstNonBlank(
                            text(item.get("product_id")),
                            text(item.get("selected_product_id")),
                            text(item.get("termek_id")),
                            text(item.get("material_id")));
            if (matchedProductId != null) {
                item.put("matched_termek_id", matchedProductId);
            }
        }
        if (text(item.get("matched_munka_id")).isEmpty()) {
            Object matchedProjectId = firstNonBlank(
                    text(item.get("project_id")),
                    text(item.get("selected_project_id")),
                    text(item.get("job_id")),
                    text(item.get("munka_id"))).isEmpty()
                    ? null
                    : firstNonBlank(
                            text(item.get("project_id")),
                            text(item.get("selected_project_id")),
                            text(item.get("job_id")),
                            text(item.get("munka_id")));
            if (matchedProjectId != null) {
                item.put("matched_munka_id", matchedProjectId);
            }
        }
        String combinedPhrase = joinDistinctParts(
                firstNonBlank(
                        text(item.get("description")),
                        text(item.get("material")),
                        text(item.get("product")),
                        text(item.get("item")),
                        text(item.get("name")),
                        text(item.get("item_name"))),
                firstNonBlank(text(item.get("item_type")), text(item.get("type"))));
        String productPhrase = firstNonBlank(text(item.get("product_phrase")), combinedPhrase);
        if (!productPhrase.isEmpty()) {
            item.put("product_phrase", productPhrase);
        }
        String projectPhrase = firstNonBlank(
                text(item.get("project_phrase")),
                text(item.get("job_phrase")),
                text(item.get("project")),
                text(item.get("job")));
        if (!projectPhrase.isEmpty()) {
            item.put("project_phrase", projectPhrase);
        }
        if (text(item.get("source_text")).isEmpty()) {
            String built = (text(item.get("qty")) + " " + text(item.get("unit")) + " " + text(item.get("product_phrase")))
                    .replaceAll("\\s+", " ")
                    .trim();
            if (!built.isEmpty()) {
                item.put("source_text", built);
            }
        }
    }

    private Map<String, Object> mergeExtractorResult(Map<String, Object> fallback, Map<String, Object> external) {
        Map<String, Object> merged = new HashMap<>(fallback == null ? new HashMap<>() : fallback);
        if (external == null || external.isEmpty()) {
            return merged;
        }
        for (Map.Entry<String, Object> entry : external.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            String valueText = text(entry.getValue());
            if (entry.getValue() instanceof Number || !valueText.isEmpty()) {
                merged.put(entry.getKey(), entry.getValue());
            }
        }
        return merged;
    }

    private double matcherConfidence(String phrase, boolean projectMode) {
        String value = text(phrase);
        if (value.isEmpty() || mysql == null) {
            return 0.0;
        }
        Map<String, Object> match = projectMode ? mysql.aiLegjobbMunka(value) : mysql.aiLegjobbTermek(value);
        return doubleValue(match.get("confidence"), 0.0);
    }

    private String digitsOnly(String value) {
        return value == null ? "" : value.replaceAll("\\D+", "");
    }

    private String inferProjectPhrase(String rawText, String projectHint) {
        String normalized = normalize(rawText);
        String inferred = text(projectHint);
        java.util.regex.Matcher explicitMatcher = java.util.regex.Pattern
                .compile("([a-z0-9\\- ]{3,120}?)\\s+(?:projektre|munkara)")
                .matcher(normalized);
        if (explicitMatcher.find()) {
            inferred = firstNonBlank(explicitMatcher.group(1), inferred);
        }
        if (!inferred.isEmpty()) {
            return inferred;
        }
        java.util.regex.Matcher leadingMatcher = java.util.regex.Pattern
                .compile("^([a-z0-9\\- ]{2,80}?)\\s+"
                        + "(?:kivittuk|kivittunk|kivittem|vittunk\\s+ki|vittem\\s+ki|viszunk\\s+ki|"
                        + "bevittuk|bevittunk|bevittem|behoztuk|behoztunk|behoztam|hoztunk\\s+be|hoztam\\s+be|"
                        + "vittunk|vittem|hoztunk|hoztam)\\b")
                .matcher(normalized);
        if (leadingMatcher.find()) {
            String candidate = text(leadingMatcher.group(1));
            if (matcherConfidence(candidate, true) >= 0.18) {
                return candidate;
            }
        }
        return "";
    }

    private String chooseVerifiedPhrase(String externalPhrase, String fallbackPhrase, String rawText, boolean projectMode) {
        String external = text(externalPhrase);
        String fallback = text(fallbackPhrase);
        if (external.isEmpty()) {
            return fallback;
        }
        if (fallback.isEmpty()) {
            return external;
        }

        String normalizedRaw = normalize(rawText);
        String normalizedExternal = normalize(external);
        String normalizedFallback = normalize(fallback);
        boolean externalInRaw = !normalizedExternal.isEmpty() && normalizedRaw.contains(normalizedExternal);
        boolean fallbackInRaw = !normalizedFallback.isEmpty() && normalizedRaw.contains(normalizedFallback);
        String rawDigits = digitsOnly(normalizedRaw);
        String externalDigits = digitsOnly(normalizedExternal);
        String fallbackDigits = digitsOnly(normalizedFallback);
        double externalConfidence = matcherConfidence(external, projectMode);
        double fallbackConfidence = matcherConfidence(fallback, projectMode);

        if ((!externalInRaw && fallbackInRaw)
                || (externalConfidence <= 0.0 && fallbackConfidence > 0.0)
                || (fallbackConfidence > externalConfidence + 0.05)
                || (!rawDigits.isEmpty() && externalDigits.isEmpty() && !fallbackDigits.isEmpty())) {
            return fallback;
        }
        return external;
    }

    private Map<String, Object> harmonizeVoiceItem(Map<String, Object> payload, Map<String, Object> fallback,
            Map<String, Object> external) {
        Map<String, Object> merged = mergeExtractorResult(fallback, external);
        String rawText = text(payload.get("raw_text"));
        String inferredProject = inferProjectPhrase(rawText,
                firstNonBlank(text(merged.get("project_phrase")), text(payload.get("project_hint"))));
        merged.put("project_phrase", firstNonBlank(
                chooseVerifiedPhrase(text(external.get("project_phrase")), text(fallback.get("project_phrase")), rawText, true),
                inferredProject,
                text(merged.get("project_phrase")),
                text(payload.get("project_hint"))));
        merged.put("product_phrase", firstNonBlank(
                chooseVerifiedPhrase(text(external.get("product_phrase")), text(fallback.get("product_phrase")), rawText, false),
                text(fallback.get("product_phrase")),
                rawText));
        applySpeechQtyOverride(rawText, merged);
        return merged;
    }

    private String config(String property, String env) {
        return firstNonBlank(System.getProperty(property), System.getenv(env));
    }

    private List<String> ollamaInstalledModels(String baseUrl) {
        List<String> models = new ArrayList<>();
        if (baseUrl == null || baseUrl.isBlank()) {
            return models;
        }
        String url = baseUrl.endsWith("/") ? baseUrl + "api/tags" : baseUrl + "/api/tags";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                return models;
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode arr = root.path("models");
            if (!arr.isArray()) {
                return models;
            }
            for (JsonNode item : arr) {
                String name = firstNonBlank(item.path("name").asText(""), item.path("model").asText(""));
                if (!name.isBlank()) {
                    models.add(name.trim());
                }
            }
        } catch (Exception ex) {
            logger.log(Level.FINE, "Ollama model lista nem elerheto", ex);
        }
        return models;
    }

    private String resolveOllamaModel(String configuredModel, String baseUrl) {
        String model = text(configuredModel);
        if (!model.isEmpty()) {
            return model;
        }
        List<String> installed = ollamaInstalledModels(baseUrl);
        if (installed.isEmpty()) {
            return "";
        }
        // Magyarul jól bíró, asztali gépen reálisan futtatható modellek (preferált sorrend).
        List<String> preferred = List.of(
                "qwen2.5:7b-instruct",
                "qwen2.5:7b",
                "qwen2.5:3b-instruct",
                "qwen2.5:3b",
                "qwen2.5:1.5b",
                "qwen3:8b",
                "qwen3:4b",
                "qwen3:1.7b",
                "gemma2:9b",
                "gemma2:2b",
                "llama3.2:3b",
                "llama3.2:1b",
                "llama3.2");
        for (String candidate : preferred) {
            for (String installedModel : installed) {
                if (candidate.equalsIgnoreCase(installedModel)
                        || installedModel.toLowerCase(Locale.ROOT).startsWith(candidate.toLowerCase(Locale.ROOT) + ":")
                        || installedModel.equalsIgnoreCase(candidate + "-instruct")) {
                    return installedModel;
                }
            }
        }
        for (String installedModel : installed) {
            String normalized = installedModel.toLowerCase(Locale.ROOT);
            if (normalized.contains("qwen2.5") || normalized.contains("qwen3")
                    || normalized.contains("gemma2") || normalized.contains("llama3.2")) {
                return installedModel;
            }
        }
        return installed.get(0);
    }

    /** true, ha az Ollama HTTP API elérhető a baseUrl-en. */
    private boolean ollamaReachable(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return false;
        }
        String url = baseUrl.endsWith("/") ? baseUrl + "api/tags" : baseUrl + "/api/tags";
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception ex) {
            return false;
        }
    }

    private String logSnippet(String text) {
        String value = firstNonBlank(text, "").replaceAll("\\s+", " ").trim();
        // Ne kerüljön teljes API kulcs a logba (query param / hibaüzenet)
        value = value.replaceAll("(?i)([?&]key=)[^&\\s]+", "$1***");
        value = value.replaceAll("(?i)(AIza[0-9A-Za-z_-]{10,})", "AIza***");
        value = value.replaceAll("(?i)(Bearer )\\S+", "$1***");
        if (value.length() <= 220) {
            return value;
        }
        return value.substring(0, 220) + "...";
    }

    private String formatConfidence(Object value) {
        Double confidence = doubleValue(value, null);
        if (confidence == null) {
            return "";
        }
        return String.format(Locale.US, "%.2f", confidence);
    }

    private String formatProductCandidates(String query, int limit) {
        if (mysql == null) {
            return "- none";
        }
        String effectiveQuery = text(query);
        if (effectiveQuery.isEmpty()) {
            return "- none";
        }
        List<Map<String, Object>> candidates = mysql.aiTermekJeloltek(effectiveQuery, limit);
        if (candidates.isEmpty()) {
            return "- none";
        }
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> candidate : candidates) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append("- id=").append(text(candidate.get("id")))
                    .append(" | name=").append(text(candidate.get("nev")))
                    .append(" | unit=").append(text(candidate.get("egyseg")))
                    .append(" | confidence=").append(formatConfidence(candidate.get("confidence")));
            String learnedAlias = text(candidate.get("learned_alias"));
            if (!learnedAlias.isEmpty()) {
                sb.append(" | learned_alias=").append(learnedAlias)
                        .append(" | learned_hits=").append(text(candidate.get("learned_hits")));
            }
        }
        return sb.toString();
    }

    private String formatProjectCandidates(String query, int limit) {
        if (mysql == null) {
            return "- none";
        }
        String effectiveQuery = text(query);
        if (effectiveQuery.isEmpty()) {
            return "- none";
        }
        List<Map<String, Object>> candidates = mysql.aiMunkaJeloltek(effectiveQuery, limit);
        if (candidates.isEmpty()) {
            return "- none";
        }
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> candidate : candidates) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append("- id=").append(text(candidate.get("id")))
                    .append(" | name=").append(text(candidate.get("munkanev")))
                    .append(" | address=").append(text(candidate.get("munkacime")))
                    .append(" | confidence=").append(formatConfidence(candidate.get("confidence")));
            String learnedAlias = text(candidate.get("learned_alias"));
            if (!learnedAlias.isEmpty()) {
                sb.append(" | learned_alias=").append(learnedAlias)
                        .append(" | learned_hits=").append(text(candidate.get("learned_hits")));
            }
        }
        return sb.toString();
    }

    private String singleCandidateContext(Map<String, Object> payload) {
        Map<String, Object> fallback = fallbackExtractVoiceItem(payload);
        String productQuery = firstNonBlank(
                text(fallback.get("product_phrase")),
                text(fallback.get("normalized_text")),
                text(payload.get("raw_text")));
        String projectQuery = firstNonBlank(
                text(fallback.get("project_phrase")),
                text(payload.get("project_hint")));
        return """
                Candidate products (choose matched_termek_id only from this list or null):
                %s

                Candidate projects (choose matched_munka_id only from this list or null):
                %s
                """.formatted(
                formatProductCandidates(productQuery, 8),
                formatProjectCandidates(projectQuery, 6));
    }

    private String batchCandidateContext(Map<String, Object> payload) {
        Map<String, Object> envelope = fallbackExtractBatchEnvelope(payload);
        List<Map<String, Object>> fallbackItems = fallbackExtractBatchItems(payload);
        String projectQuery = firstNonBlank(
                text(envelope.get("project_phrase")),
                text(payload.get("project_hint")));
        StringBuilder sb = new StringBuilder();
        sb.append("""
                Candidate projects for the whole batch (choose matched_munka_id only from this list or null):
                """);
        sb.append('\n').append(formatProjectCandidates(projectQuery, 6)).append("\n\n");
        sb.append("Local batch item hints and candidate products:\n");
        if (fallbackItems.isEmpty()) {
            sb.append("- no local hints");
            return sb.toString();
        }
        int index = 1;
        for (Map<String, Object> item : fallbackItems) {
            String sourceText = firstNonBlank(text(item.get("source_text")), text(item.get("product_phrase")));
            String productQuery = firstNonBlank(
                    text(item.get("product_phrase")),
                    text(item.get("normalized_text")),
                    sourceText);
            sb.append(index)
                    .append(". source_text=").append(sourceText)
                    .append(" | product_phrase_hint=").append(text(item.get("product_phrase")))
                    .append(" | qty_hint=").append(text(item.get("qty")))
                    .append(" | unit_hint=").append(text(item.get("unit")))
                    .append('\n')
                    .append(formatProductCandidates(productQuery, 6))
                    .append("\n\n");
            index++;
        }
        return sb.toString().trim();
    }

    private String extractorPrompt(Map<String, Object> payload, boolean batchMode) {
        String rawText = text(payload.get("raw_text"));
        String movementHint = text(payload.get("movement_type"));
        String projectHint = text(payload.get("project_hint"));
        String qtyHint = text(payload.get("qty"));
        String unitHint = text(payload.get("unit"));
        String alternatives = text(payload.get("speech_alternatives"));
        String candidateContext = batchMode ? batchCandidateContext(payload) : singleCandidateContext(payload);

        if (batchMode) {
            return """
                    You are an extraction engine for Hungarian warehouse voice notes.
                    Interpret the spoken text and return ONLY valid JSON.
                    Do not add markdown, comments or explanation.

                    Goal:
                    - detect movement_type
                    - detect project phrase
                    - split the speech into separate warehouse line items
                    - keep uncertain notes in note fields

                    Expected JSON shape:
                    {
                      "movement": "KI",
                      "project_phrase": "Nyul Schablik",
                      "note": "",
                      "items": [
                        {
                          "source_text": "3 doboz 25 femcsavart",
                          "movement": "KI",
                          "qty": 3,
                          "unit": "doboz",
                          "product_phrase": "25 femcsavar",
                          "project_phrase": "Nyul Schablik",
                          "matched_termek_id": 123,
                          "matched_munka_id": 55,
                          "note": ""
                        }
                      ]
                    }

                    Rules:
                    - output JSON only
                    - if a field is unknown, use empty string or null
                    - keep units as spoken if possible
                    - items must be separate rows
                    - project_phrase should be the best spoken project/job phrase
                    - dimensions like 12,5 mm, 5 meteres, 50 cm belong to product_phrase, not qty/unit
                    - qty/unit must describe moved amount, for example 3 darab, 2 tabla, 4 szal, 1 doboz
                    - do not treat thickness/length inside the product name as moved quantity
                    - matched_termek_id must be one of the provided product candidate ids or null
                    - matched_munka_id must be one of the provided project candidate ids or null
                    - never invent ids that are not present in the candidate lists
                    - keep product_phrase and project_phrase close to the spoken Hungarian text, even when you choose ids

                    Hints:
                    movement_hint=%s
                    project_hint=%s
                    speech_alternatives=%s

                    Candidate context:
                    %s

                    Raw text:
                    %s
                    """.formatted(movementHint, projectHint, alternatives, candidateContext, rawText);
        }

        return """
                You are an extraction engine for Hungarian warehouse voice notes.
                Interpret the spoken text and return ONLY valid JSON.
                Do not add markdown, comments or explanation.

                Expected JSON shape:
                {
                  "movement": "KI",
                  "qty": 3,
                  "unit": "doboz",
                  "product_phrase": "25 femcsavar",
                  "project_phrase": "Nyul Schablik",
                  "matched_termek_id": 123,
                  "matched_munka_id": 55,
                  "normalized_text": "3 doboz 25 femcsavar",
                  "note": ""
                }

                Rules:
                - output JSON only
                - if a field is unknown, use empty string or null
                - keep units as spoken if possible
                - product_phrase should contain only the material/product phrase
                - project_phrase should contain only the project/job phrase
                - dimensions like 12,5 mm, 5 meteres, 50 cm belong to product_phrase, not qty/unit
                - qty/unit must describe moved amount, for example 3 darab, 2 tabla, 4 szal, 1 doboz
                - do not treat thickness/length inside the product name as moved quantity
                - matched_termek_id must be one of the provided product candidate ids or null
                - matched_munka_id must be one of the provided project candidate ids or null
                - never invent ids that are not present in the candidate lists
                - keep product_phrase and project_phrase close to the spoken Hungarian text, even when you choose ids

                Hints:
                movement_hint=%s
                qty_hint=%s
                unit_hint=%s
                project_hint=%s
                speech_alternatives=%s

                Candidate context:
                %s

                Raw text:
                %s
                """.formatted(movementHint, qtyHint, unitHint, projectHint, alternatives, candidateContext, rawText);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseExtractorJson(String jsonText, String aiSource) {
        if (jsonText == null || jsonText.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            Map<String, Object> parsed = mapper.readValue(jsonText, Map.class);
            if (!parsed.isEmpty()) {
                parsed.put("ai_source", firstNonBlank(text(parsed.get("ai_source")), aiSource));
            }
            return parsed;
        } catch (Exception ex) {
            logger.log(Level.WARNING, "Extractor JSON parse hiba. Forras=" + aiSource
                    + ", tartalom=" + logSnippet(jsonText), ex);
            return new HashMap<>();
        }
    }

    private Map<String, Object> fallbackExtractVoiceItem(Map<String, Object> payload) {
        String rawText = text(payload.get("raw_text"));
        String normalized = normalize(rawText);
        String movement = firstNonBlank(text(payload.get("movement_type")).toUpperCase(Locale.ROOT), "KI");
        String unit = firstNonBlank(text(payload.get("unit")), "db");
        double qty = doubleValue(payload.get("qty"), 1.0);
        if (qty <= 0) {
            qty = 1.0;
        }

        if (normalized.contains("bevet") || normalized.contains("bevitel") || normalized.contains("bejovo")
                || normalized.contains("hoztunk be") || normalized.contains("hoztam be")) {
            movement = "BE";
        } else if (normalized.contains("kiad") || normalized.contains("kivitel") || normalized.contains("kimen")
                || normalized.contains("vittunk ki") || normalized.contains("vittem ki")) {
            movement = "KI";
        }

        Map<String, Object> qtyAndUnit = extractSpokenQtyAndUnit(rawText, qty, unit);
        qty = doubleValue(qtyAndUnit.get("qty"), qty);
        unit = firstNonBlank(text(qtyAndUnit.get("unit")), unit);

        String projectHint = text(payload.get("project_hint"));
        String projectPhrase = inferProjectPhrase(rawText, projectHint);

        String productPhrase = normalized
                .replaceAll("[a-z0-9\\- ]{3,120}?\\s+(?:projektre|munkara)", " ")
                .replaceAll("(?:bevet|bevitel|bejovo|kiad|kivitel|kimen|vittunk ki|vittem ki|hoztunk be|hoztam be)", " ")
                .replaceAll("(?:\\d+(?:[\\.,]\\d+)?|egy|egyet|ketto|kettot|ket|kett|harom|harmat|negy|negyet|ot|otot|hat|hatot|het|hetet|nyolc|nyolcat|kilenc|kilencet|tiz|tizet)\\s*(?:db|darab\\w*|tabla\\w*|lap\\w*|szal\\w*|doboz\\w*|zsak\\w*|tekercs\\w*|raklap\\w*|m|meter\\w*|kg|kilogram\\w*)", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (productPhrase.isEmpty()) {
            productPhrase = normalized;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("movement", movement);
        result.put("qty", qty);
        result.put("unit", unit);
        result.put("normalized_text", normalized);
        result.put("product_phrase", productPhrase);
        result.put("project_phrase", projectPhrase);
        result.put("note", "Fallback parser");
        result.put("ai_source", "fallback");
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> tryDirectExtractor(Map<String, Object> payload) {
        String extractorUrl = firstNonBlank(
                System.getProperty("voice.ai.extractor.url"),
                System.getenv("VOICE_AI_EXTRACTOR_URL"));
        if (extractorUrl.isEmpty()) {
            return new HashMap<>();
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(extractorUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                return new HashMap<>();
            }
            Map<String, Object> parsed = mapper.readValue(response.body(), Map.class);
            if (!parsed.isEmpty()) {
                parsed.put("ai_source", firstNonBlank(text(parsed.get("ai_source")), "external-direct"));
                logger.info("AI extractor: direct service");
            }
            return parsed;
        } catch (Exception ex) {
            logger.log(Level.FINE, "Kulso AI extractor nem elerheto, fallback hasznalata", ex);
            return new HashMap<>();
        }
    }

    private Map<String, Object> tryOllamaExtractor(Map<String, Object> payload, boolean batchMode) {
        String enabled = config("voice.ai.ollama.enabled", "VOICE_AI_OLLAMA_ENABLED");
        String baseUrl = firstNonBlank(
                config("voice.ai.ollama.url", "VOICE_AI_OLLAMA_URL"),
                "http://127.0.0.1:11434");
        String model = resolveOllamaModel(config("voice.ai.ollama.model", "VOICE_AI_OLLAMA_MODEL"), baseUrl);
        Integer configuredTimeout = intValue(config(
                batchMode ? "voice.ai.ollama.batchTimeoutSeconds" : "voice.ai.ollama.timeoutSeconds",
                batchMode ? "VOICE_AI_OLLAMA_BATCH_TIMEOUT_SECONDS" : "VOICE_AI_OLLAMA_TIMEOUT_SECONDS"));
        int timeoutSeconds = configuredTimeout != null && configuredTimeout > 0
                ? configuredTimeout
                : (batchMode ? 120 : 45);
        if ("false".equalsIgnoreCase(enabled)) {
            logger.info("AI extractor: Ollama letiltva konfiguracioval.");
            return new HashMap<>();
        }
        if (model.isEmpty()) {
            logger.info("AI extractor: nem talaltam hasznalhato helyi Ollama modellt.");
            return new HashMap<>();
        }
        String url = baseUrl.endsWith("/") ? baseUrl + "api/generate" : baseUrl + "/api/generate";
        long startedAt = System.nanoTime();
        try {
            logger.info("AI extractor: Ollama hivasa indul. Model=" + model
                    + ", batch=" + batchMode
                    + ", timeoutMp=" + timeoutSeconds);
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("prompt", extractorPrompt(payload, batchMode));
            body.put("stream", false);
            body.put("format", "json");
            body.put("options", Map.of("temperature", 0.1));

            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L;
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                logger.warning("AI extractor: Ollama ures vagy hibas valaszt adott. HTTP="
                        + response.statusCode() + ", elapsedMs=" + elapsedMs);
                return new HashMap<>();
            }
            JsonNode root = mapper.readTree(response.body());
            String content = root.path("response").asText("");
            Map<String, Object> parsed = parseExtractorJson(content, "ollama:" + model);
            if (!parsed.isEmpty()) {
                logger.info("AI extractor: Ollama valasz sikeres. Model=" + model + ", elapsedMs=" + elapsedMs);
            } else {
                logger.warning("AI extractor: Ollama valasza nem volt feldolgozhato. Model=" + model
                        + ", elapsedMs=" + elapsedMs
                        + ", tartalom=" + logSnippet(content));
            }
            return parsed;
        } catch (Exception ex) {
            long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L;
            logger.log(Level.WARNING, "AI extractor: Ollama hivas sikertelen. Model=" + model
                    + ", timeoutMp=" + timeoutSeconds
                    + ", elapsedMs=" + elapsedMs
                    + ", uzenet=" + ex.getMessage(), ex);
            return new HashMap<>();
        }
    }

    private Map<String, Object> tryOpenAiCompatibleExtractor(Map<String, Object> payload, boolean batchMode) {
        String baseUrl = firstNonBlank(
                config("voice.ai.cloud.url", "VOICE_AI_CLOUD_URL"),
                config("voice.ai.openai.url", "VOICE_AI_OPENAI_URL"));
        String model = firstNonBlank(
                config("voice.ai.cloud.model", "VOICE_AI_CLOUD_MODEL"),
                config("voice.ai.openai.model", "VOICE_AI_OPENAI_MODEL"));
        if (baseUrl.isEmpty() || model.isEmpty()) {
            return new HashMap<>();
        }
        String apiKey = firstNonBlank(
                config("voice.ai.cloud.key", "VOICE_AI_CLOUD_KEY"),
                config("voice.ai.openai.key", "VOICE_AI_OPENAI_KEY"));
        String endpoint = baseUrl.endsWith("/chat/completions")
                ? baseUrl
                : (baseUrl.endsWith("/") ? baseUrl + "chat/completions" : baseUrl + "/chat/completions");
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("temperature", 0.1);
            body.put("response_format", Map.of("type", "json_object"));
            body.put("messages", List.of(
                    Map.of("role", "system", "content", "You extract warehouse movement data from Hungarian speech. Return JSON only."),
                    Map.of("role", "user", "content", extractorPrompt(payload, batchMode))
            ));

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json; charset=UTF-8");
            if (!apiKey.isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + apiKey);
            }
            HttpRequest request = requestBuilder
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                return new HashMap<>();
            }
            JsonNode root = mapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            Map<String, Object> parsed = parseExtractorJson(content, "openai-compatible:" + model);
            if (!parsed.isEmpty()) {
                logger.info("AI extractor: OpenAI-compatible model=" + model);
            }
            return parsed;
        } catch (Exception ex) {
            logger.log(Level.FINE, "OpenAI-compatible extractor nem elerheto", ex);
            return new HashMap<>();
        }
    }

    private Map<String, Object> tryLanguageModelExtractor(Map<String, Object> payload, boolean batchMode) {
        Map<String, Object> direct = tryDirectExtractor(payload);
        if (!direct.isEmpty()) {
            return direct;
        }
        Map<String, Object> openAi = tryOpenAiCompatibleExtractor(payload, batchMode);
        if (!openAi.isEmpty()) {
            return openAi;
        }
        Map<String, Object> ollama = tryOllamaExtractor(payload, batchMode);
        if (!ollama.isEmpty()) {
            return ollama;
        }
        logger.info("AI extractor: nincs hasznalhato kulso AI valasz, fallback parser lesz hasznalva.");
        return new HashMap<>();
    }

    private Map<String, Object> extractVoiceItemPayload(Map<String, Object> payload) {
        Map<String, Object> fallback = fallbackExtractVoiceItem(payload);
        Map<String, Object> external = tryLanguageModelExtractor(payload, false);
        if (external.isEmpty()) {
            return fallback;
        }
        normalizeExtractorFields(external);
        return harmonizeVoiceItem(payload, fallback, external);
    }

    private Map<String, Object> fallbackExtractBatchEnvelope(Map<String, Object> payload) {
        Map<String, Object> envelope = fallbackExtractVoiceItem(payload);
        String normalized = normalize(text(payload.get("raw_text")));
        envelope.put("project_phrase", inferProjectPhrase(text(payload.get("raw_text")), text(payload.get("project_hint"))));

        if (normalized.contains("kivitt") || normalized.contains("kivitel") || normalized.contains("kiadt")
                || normalized.contains("vittunk ki") || normalized.contains("vittem ki")) {
            envelope.put("movement", "KI");
        } else if (normalized.contains("bevitt") || normalized.contains("bevitel")
                || normalized.contains("behozt") || normalized.contains("visszavitt")
                || normalized.contains("hoztunk be") || normalized.contains("hoztam be")) {
            envelope.put("movement", "BE");
        }
        envelope.put("normalized_text", normalized);
        envelope.put("ai_source", "fallback-batch");
        envelope.put("note", "Fallback batch parser");
        return envelope;
    }

    private List<String> fallbackBatchSegments(String normalizedRawText) {
        List<String> segments = new ArrayList<>();
        if (normalizedRawText == null || normalizedRawText.isBlank()) {
            return segments;
        }
        String qtyToken = "(?:\\d+(?:[\\.,]\\d+)?|egy|egyet|ketto|kettot|ket|kett|harom|harmat|negy|negyet|ot|otot|hat|hatot|het|hetet|nyolc|nyolcat|kilenc|kilencet|tiz|tizet)";
        String itemArea = normalizedRawText
                .replaceAll("^.*?(?:kivittuk|kivittunk|kiviszek|kivittem|vittunk ki|vittem ki|viszunk ki|bevittuk|bevittunk|bevittem|behoztuk|behoztunk|behoztam|hoztunk be|hoztam be)\\s+", "")
                .replaceAll("^.*?(?:projektre|munkara)\\s+", "")
                .replaceAll("\\b(?:megvittunk|meg\\s+vittunk|vittunk\\s+meg|meg\\s+hoztunk|hoztunk\\s+meg|meg\\s+bevittunk|meg\\s+kivittunk|plusz|illetve|tovabba|meg\\s+azt\\s+mondja\\s+hogy)\\b\\s*(?:meg\\s+)?(?:a\\s+)?", ", ")
                .replaceAll("\\s+es\\s+(?=(?:a\\s+)?" + qtyToken + "\\b)", ", ")
                .replaceAll("\\s+es\\s+(?=\\d)", ", ")
                .replaceAll(";", ",")
                .replaceAll("\\s*,\\s*", ", ")
                .trim();
        if (itemArea.isBlank()) {
            itemArea = normalizedRawText;
        }

        String[] rawParts = itemArea.split("\\s*,\\s*");
        for (String part : rawParts) {
            String cleaned = part
                    .replaceAll("^(es|plusz)\\s+", "")
                    .replaceAll("\\s+", " ")
                    .trim();
            if (!cleaned.isEmpty()) {
                segments.add(cleaned);
            }
        }
        return segments;
    }

    private List<Map<String, Object>> fallbackExtractBatchItems(Map<String, Object> payload) {
        Map<String, Object> envelope = fallbackExtractBatchEnvelope(payload);
        String normalized = text(envelope.get("normalized_text"));
        List<Map<String, Object>> items = new ArrayList<>();
        int sequence = 1;
        for (String segment : fallbackBatchSegments(normalized)) {
            Map<String, Object> itemPayload = new HashMap<>(payload);
            itemPayload.put("raw_text", segment);
            itemPayload.put("movement_type", envelope.get("movement"));
            itemPayload.put("project_hint", envelope.get("project_phrase"));
            Map<String, Object> itemExtract = fallbackExtractVoiceItem(itemPayload);
            itemExtract.put("product_phrase", firstNonBlank(text(itemExtract.get("product_phrase")), text(itemExtract.get("query")), segment));
            itemExtract.put("project_phrase", envelope.get("project_phrase"));
            itemExtract.put("movement", envelope.get("movement"));
            itemExtract.put("normalized_text", text(itemExtract.get("query")));
            itemExtract.put("note", "Fallback batch item #" + sequence);
            itemExtract.put("ai_source", "fallback-batch");
            itemExtract.put("source_text", segment);
            itemExtract.put("sequence", sequence);
            items.add(itemExtract);
            sequence++;
        }
        return items;
    }

    private List<Map<String, Object>> extractBatchItemsPayload(Map<String, Object> payload) {
        List<Map<String, Object>> fallbackItems = fallbackExtractBatchItems(payload);
        Map<String, Object> external = tryLanguageModelExtractor(payload, true);
        normalizeExtractorFields(external);
        Object itemsObj = external.get("items");
        String externalMovement = text(external.get("movement"));
        String externalProjectPhrase = text(external.get("project_phrase"));
        Integer externalMatchedMunkaId = intValue(external.get("matched_munka_id"));
        if (itemsObj instanceof List<?> rawList && !rawList.isEmpty()) {
            List<Map<String, Object>> items = new ArrayList<>();
            int sequence = 1;
            for (Object rawItem : rawList) {
                if (!(rawItem instanceof Map<?, ?> rawMap)) {
                    continue;
                }
                Map<String, Object> item = new HashMap<>();
                for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                    if (entry.getKey() != null) {
                        item.put(String.valueOf(entry.getKey()), entry.getValue());
                    }
                }
                normalizeExtractorFields(item);
                String sourceText = firstNonBlank(text(item.get("source_text")), text(item.get("product_phrase")));
                Map<String, Object> itemPayload = new HashMap<>(payload);
                itemPayload.put("raw_text", sourceText);
                itemPayload.put("movement_type", firstNonBlank(text(item.get("movement")), externalMovement, text(payload.get("movement_type")), "KI"));
                itemPayload.put("project_hint", firstNonBlank(text(item.get("project_phrase")), externalProjectPhrase, text(payload.get("project_hint"))));
                Map<String, Object> fallbackItem = fallbackExtractVoiceItem(itemPayload);
                Map<String, Object> mergedItem = harmonizeVoiceItem(itemPayload, fallbackItem, item);
                mergedItem.put("sequence", sequence);
                mergedItem.put("source_text", sourceText);
                mergedItem.put("movement", firstNonBlank(text(mergedItem.get("movement")), externalMovement, text(payload.get("movement_type")), "KI"));
                mergedItem.put("project_phrase", firstNonBlank(
                        text(mergedItem.get("project_phrase")),
                        inferProjectPhrase(text(payload.get("raw_text")), text(payload.get("project_hint"))),
                        externalProjectPhrase,
                        text(payload.get("project_hint"))));
                if (intValue(mergedItem.get("matched_munka_id")) == null && externalMatchedMunkaId != null) {
                    mergedItem.put("matched_munka_id", externalMatchedMunkaId);
                }
                mergedItem.put("ai_source", firstNonBlank(text(item.get("ai_source")), text(mergedItem.get("ai_source")), "external-batch"));
                items.add(mergedItem);
                sequence++;
            }
            if (!items.isEmpty()) {
                if (fallbackItems.size() > items.size() && fallbackItems.size() >= 2) {
                    logger.info("AI batch: fallback item split jobb lett, fallback tetelszam=" + fallbackItems.size()
                            + ", external tetelszam=" + items.size());
                    return fallbackItems;
                }
                return items;
            }
        }
        return fallbackItems;
    }

    private String emailGreeting(String recipientName) {
        String cleanName = text(recipientName);
        if (cleanName.isEmpty() || cleanName.contains("@")) {
            return "Jó napot kívánok!";
        }
        return "Kedves " + cleanName + "!";
    }

    private String emailDraftPrompt(Map<String, Object> payload) {
        String replySubject = text(payload.get("reply_subject"));
        String originalSubject = text(payload.get("original_subject"));
        String originalFrom = text(payload.get("original_from"));
        String originalBody = text(payload.get("original_body"));
        String instruction = text(payload.get("instruction"));
        String recipientName = text(payload.get("recipient_name"));
        String senderName = firstNonBlank(text(payload.get("sender_name")), text(payload.get("company_name")), "Borota KFT");
        String companyName = firstNonBlank(text(payload.get("company_name")), senderName, "Borota KFT");
        String jobName = text(payload.get("job_name"));

        // Magyar üzleti válasz — közös prompt Gemini / Groq / OpenAI-compatible (és opcionális Ollama) felé.
        return """
                Írj rövid, udvarias magyar üzleti email választ.
                CSAK érvényes JSON-t adj vissza. Ne írj magyarázatot, markdownot vagy kódfence-et.

                Elvárt JSON:
                {
                  "subject": "Re: eredeti tárgy",
                  "body": "Kedves ...!\\n\\n...\\n\\nÜdvözlettel,\\nBorota KFT",
                  "tone": "udvarias",
                  "note": ""
                }

                Szabályok:
                - csak JSON
                - a body sima szöveg (nem HTML)
                - magyar nyelv, udvarias, professzionális, rövid
                - ne találj ki árat, határidőt, ígéretet vagy technikai tényt
                - ha az utasítás homályos: köszönő / visszaigazoló / utánkövető válasz
                - a tárgy maradjon közel a reply_subject javaslathoz
                - legyen köszönés és udvarias zárás
                - aláírás: sender_name / company_name alapján

                Kontextus:
                reply_subject=%s
                original_subject=%s
                original_from=%s
                recipient_name=%s
                sender_name=%s
                company_name=%s
                job_name=%s
                instruction=%s

                Bejövő levél törzse:
                %s
                """.formatted(replySubject, originalSubject, originalFrom, recipientName, senderName, companyName, jobName,
                instruction,
                originalBody.isEmpty()
                        ? "(az eredeti levél törzse nem volt kinyerhető — írj rövid, udvarias általános választ a tárgy alapján)"
                        : originalBody);
    }

    private String stripToJsonObject(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.startsWith("```")) {
            s = s.replaceFirst("(?is)^```(?:json)?\\s*", "");
            int fence = s.lastIndexOf("```");
            if (fence >= 0) {
                s = s.substring(0, fence);
            }
            s = s.trim();
        }
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return s.substring(start, end + 1);
        }
        return s;
    }

    private boolean looksLikeEmailBody(String raw) {
        String s = text(raw);
        if (s.length() < 16) {
            return false;
        }
        String lower = s.toLowerCase(Locale.ROOT);
        return lower.contains("üdvözlettel")
                || lower.contains("udvozlettel")
                || lower.contains("kedves ")
                || lower.contains("jó napot")
                || lower.contains("jo napot")
                || lower.contains("tisztelettel")
                || lower.contains("köszönöm")
                || lower.contains("koszonom")
                || lower.contains("megkaptuk")
                || (s.contains("\n") && s.length() > 30);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseEmailDraftJson(String jsonText, String aiSource) {
        if (jsonText == null || jsonText.trim().isEmpty()) {
            logger.info("AI email draft parse: üres modellválasz (" + aiSource + ")");
            return new HashMap<>();
        }
        String cleaned = stripToJsonObject(jsonText);
        try {
            Map<String, Object> parsed = mapper.readValue(cleaned, Map.class);
            if (parsed == null || parsed.isEmpty()) {
                return plainTextEmailDraft(jsonText, aiSource);
            }
            String subject = firstNonBlank(
                    text(parsed.get("subject")),
                    text(parsed.get("targy")),
                    text(parsed.get("reply_subject")),
                    text(parsed.get("title")));
            String body = firstNonBlank(
                    text(parsed.get("body")),
                    text(parsed.get("torzs")),
                    text(parsed.get("message")),
                    text(parsed.get("text")),
                    text(parsed.get("content")),
                    text(parsed.get("reply")));
            Map<String, Object> out = new HashMap<>();
            if (!subject.isEmpty()) {
                out.put("subject", subject);
            }
            if (!body.isEmpty()) {
                out.put("body", body);
            }
            if (out.isEmpty()) {
                logger.info("AI email draft JSON-ben nincs subject/body; forrás=" + aiSource
                        + ", nyers=" + logSnippet(cleaned));
                return plainTextEmailDraft(jsonText, aiSource);
            }
            out.put("tone", firstNonBlank(text(parsed.get("tone")), "udvarias"));
            out.put("note", text(parsed.get("note")));
            out.put("ai_source", firstNonBlank(text(parsed.get("ai_source")), aiSource));
            return out;
        } catch (Exception ex) {
            logger.info("AI email draft JSON parse hiba (" + aiSource + "): " + ex.getMessage()
                    + "; próbálok sima szövegként. nyers=" + logSnippet(cleaned));
            return plainTextEmailDraft(jsonText, aiSource);
        }
    }

    private Map<String, Object> plainTextEmailDraft(String raw, String aiSource) {
        String body = text(raw).replace("```json", "").replace("```", "").trim();
        if (!looksLikeEmailBody(body)) {
            return new HashMap<>();
        }
        Map<String, Object> out = new HashMap<>();
        out.put("body", body);
        out.put("tone", "udvarias");
        out.put("note", "plain-text parse");
        out.put("ai_source", aiSource);
        return out;
    }

    private Map<String, Object> fallbackEmailDraft(Map<String, Object> payload) {
        String subject = firstNonBlank(text(payload.get("reply_subject")), text(payload.get("original_subject")), "Re: üzenet");
        String recipientName = text(payload.get("recipient_name"));
        String senderName = firstNonBlank(text(payload.get("sender_name")), text(payload.get("company_name")), "Borota KFT");

        Map<String, Object> result = new HashMap<>();
        result.put("subject", subject);
        result.put("body", emailGreeting(recipientName)
                + "\n\nKöszönjük az üzenetét. Megkaptuk, és hamarosan visszajelzünk a részletekkel."
                + "\n\nÜdvözlettel,\n" + senderName);
        String keyHint = cloudEmailKeyHint();
        result.put("tone", "udvarias");
        result.put("note", keyHint);
        result.put("ai_source", "fallback-email");
        return result;
    }

    /** beallitasok tábla értéke (Email beállítások / más UI mezők). */
    private String beallitas(String kulcs) {
        if (mysql == null || kulcs == null || kulcs.isBlank()) {
            return "";
        }
        try {
            String esc = kulcs.replace("'", "''");
            return text(mysql.Leker("beallitasok", "ertek", "WHERE megnevezes='" + esc + "'"));
        } catch (Exception ex) {
            return "";
        }
    }

    public static final String EMAIL_AI_KEY_HINT_HU =
            "Nincs felhős AI kulcs. Írd be: Email → Beállítások → Gemini API kulcs "
                    + "(ingyenes: https://aistudio.google.com/apikey), "
                    + "vagy állítsd az env változót: GEMINI_API_KEY / GROQ_API_KEY.";

    private String cloudEmailKeyHint() {
        return EMAIL_AI_KEY_HINT_HU;
    }

    private String resolveGeminiApiKey() {
        return firstNonBlank(
                beallitas("email_ai_gemini_key"),
                beallitas("ai_gemini_key"),
                beallitas("gemini_api_key"),
                config("email.ai.gemini.key", "EMAIL_AI_GEMINI_KEY"),
                System.getenv("GEMINI_API_KEY"),
                System.getenv("GOOGLE_API_KEY"),
                config("voice.ai.cloud.key", "VOICE_AI_CLOUD_KEY"));
    }

    private String resolveGroqApiKey() {
        return firstNonBlank(
                beallitas("email_ai_groq_key"),
                beallitas("ai_groq_key"),
                beallitas("groq_api_key"),
                config("email.ai.groq.key", "EMAIL_AI_GROQ_KEY"),
                System.getenv("GROQ_API_KEY"));
    }

    private boolean hasAnyCloudEmailKey() {
        return !resolveGeminiApiKey().isEmpty()
                || !resolveGroqApiKey().isEmpty()
                || !firstNonBlank(
                        config("email.ai.openai.key", "EMAIL_AI_OPENAI_KEY"),
                        config("voice.ai.openai.key", "VOICE_AI_OPENAI_KEY"),
                        config("voice.ai.cloud.key", "VOICE_AI_CLOUD_KEY"),
                        beallitas("email_ai_openai_key")).isEmpty();
    }

    /**
     * Opcionális helyi Ollama — csak ha EMAIL_AI_OLLAMA_ENABLED=true.
     * Nem elsődleges; a user felhős AI-t kér.
     */
    private Map<String, Object> tryOllamaEmailDraft(Map<String, Object> payload) {
        String enabled = firstNonBlank(
                config("email.ai.ollama.enabled", "EMAIL_AI_OLLAMA_ENABLED"),
                beallitas("email_ai_ollama_enabled"));
        if (!"true".equalsIgnoreCase(enabled)) {
            return new HashMap<>();
        }
        String baseUrl = firstNonBlank(
                config("email.ai.ollama.url", "EMAIL_AI_OLLAMA_URL"),
                config("voice.ai.ollama.url", "VOICE_AI_OLLAMA_URL"),
                "http://127.0.0.1:11434");
        if (!ollamaReachable(baseUrl)) {
            logger.info("AI email draft: opcionális Ollama be van kapcsolva, de nem elérhető (" + baseUrl + ")");
            return new HashMap<>();
        }
        String model = resolveOllamaModel(firstNonBlank(
                config("email.ai.ollama.model", "EMAIL_AI_OLLAMA_MODEL"),
                config("voice.ai.ollama.model", "VOICE_AI_OLLAMA_MODEL"),
                beallitas("email_ai_ollama_model")), baseUrl);
        if (model.isEmpty()) {
            logger.info("AI email draft: opcionális Ollama fut, de nincs modell");
            return new HashMap<>();
        }
        String url = baseUrl.endsWith("/") ? baseUrl + "api/generate" : baseUrl + "/api/generate";
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("prompt", emailDraftPrompt(payload));
            body.put("stream", false);
            body.put("format", "json");
            body.put("options", Map.of("temperature", 0.3));
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                logger.info("AI email draft: Ollama HTTP " + response.statusCode());
                return new HashMap<>();
            }
            JsonNode root = mapper.readTree(response.body());
            String content = root.path("response").asText("");
            if (content.isBlank() && root.path("message").path("content").isTextual()) {
                content = root.path("message").path("content").asText("");
            }
            return parseEmailDraftJson(content, "ollama:" + model);
        } catch (Exception ex) {
            logger.info("AI email draft: Ollama hiba: " + ex.getMessage());
            return new HashMap<>();
        }
    }

    private Map<String, Object> tryOpenAiCompatibleEmailDraft(Map<String, Object> payload,
            String baseUrl, String model, String apiKey, String sourceLabel) {
        if (baseUrl.isEmpty() || model.isEmpty() || apiKey.isEmpty()) {
            return new HashMap<>();
        }
        String endpoint = baseUrl.endsWith("/chat/completions")
                ? baseUrl
                : (baseUrl.endsWith("/") ? baseUrl + "chat/completions" : baseUrl + "/chat/completions");
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("temperature", 0.3);
            body.put("messages", List.of(
                    Map.of("role", "system", "content",
                            "Rövid magyar üzleti email választ írsz. Csak JSON-t adj vissza subject/body mezőkkel."),
                    Map.of("role", "user", "content", emailDraftPrompt(payload))
            ));

            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                logger.info("AI email draft: " + sourceLabel + " HTTP " + response.statusCode()
                        + ", body=" + logSnippet(response.body() == null ? "" : response.body()));
                return new HashMap<>();
            }
            JsonNode root = mapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                logger.info("AI email draft: " + sourceLabel + " üres content. nyers="
                        + logSnippet(response.body()));
                return new HashMap<>();
            }
            Map<String, Object> parsed = parseEmailDraftJson(content, sourceLabel + ":" + model);
            if (!parsed.isEmpty()) {
                logger.info("AI email draft: " + sourceLabel + " sikeres. model=" + model);
            } else {
                logger.info("AI email draft: " + sourceLabel + " parse sikertelen. tartalom="
                        + logSnippet(content));
            }
            return parsed;
        } catch (Exception ex) {
            logger.info("AI email draft: " + sourceLabel + " nem elérhető: " + ex.getMessage());
            return new HashMap<>();
        }
    }

    private Map<String, Object> tryConfiguredOpenAiEmailDraft(Map<String, Object> payload) {
        String baseUrl = firstNonBlank(
                beallitas("email_ai_openai_url"),
                config("email.ai.openai.url", "EMAIL_AI_OPENAI_URL"),
                config("voice.ai.openai.url", "VOICE_AI_OPENAI_URL"),
                config("voice.ai.cloud.url", "VOICE_AI_CLOUD_URL"));
        String model = firstNonBlank(
                beallitas("email_ai_openai_model"),
                config("email.ai.openai.model", "EMAIL_AI_OPENAI_MODEL"),
                config("voice.ai.openai.model", "VOICE_AI_OPENAI_MODEL"),
                config("voice.ai.cloud.model", "VOICE_AI_CLOUD_MODEL"));
        String apiKey = firstNonBlank(
                beallitas("email_ai_openai_key"),
                config("email.ai.openai.key", "EMAIL_AI_OPENAI_KEY"),
                config("voice.ai.openai.key", "VOICE_AI_OPENAI_KEY"),
                config("voice.ai.cloud.key", "VOICE_AI_CLOUD_KEY"));
        if (baseUrl.isEmpty() || model.isEmpty() || apiKey.isEmpty()) {
            return new HashMap<>();
        }
        return tryOpenAiCompatibleEmailDraft(payload, baseUrl, model, apiKey, "openai-compatible");
    }

    /** Ingyenes Groq — Email beállítások / GROQ_API_KEY. */
    private Map<String, Object> tryGroqEmailDraft(Map<String, Object> payload) {
        String apiKey = resolveGroqApiKey();
        if (apiKey.isEmpty()) {
            return new HashMap<>();
        }
        String model = firstNonBlank(
                beallitas("email_ai_groq_model"),
                config("email.ai.groq.model", "EMAIL_AI_GROQ_MODEL"),
                "llama-3.1-8b-instant");
        String baseUrl = firstNonBlank(
                config("email.ai.groq.url", "EMAIL_AI_GROQ_URL"),
                "https://api.groq.com/openai/v1");
        return tryOpenAiCompatibleEmailDraft(payload, baseUrl, model, apiKey, "groq");
    }

    /** Email AI alapértelmezett Gemini modell (gyors, aktuális free API). */
    public static final String DEFAULT_GEMINI_EMAIL_MODEL = "gemini-3.5-flash-lite";

    /** Próbálkozási sorrend: lite előbb (gyors), majd 3.8. Elavult 2.0/1.5 nincs a listán. */
    private static final List<String> GEMINI_EMAIL_MODEL_FALLBACKS = List.of(
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash");

    private static final int GEMINI_HTTP_TIMEOUT_SECONDS = 90;

    /** Google API path: {@code models/NAME} → {@code NAME} (a URL már tartalmazza a models/ előtagot). */
    private static String normalizeGeminiModelId(String model) {
        if (model == null) {
            return "";
        }
        String m = model.trim();
        if (m.regionMatches(true, 0, "models/", 0, 7)) {
            m = m.substring(7).trim();
        }
        return m;
    }

    /**
     * Elavult / visszavont Gemini modellek (2.0, 1.5), amelyek 404-et adnak a free API-n.
     */
    public static boolean isObsoleteGeminiModel(String model) {
        String id = normalizeGeminiModelId(model).toLowerCase(Locale.ROOT);
        if (id.isEmpty()) {
            return false;
        }
        return id.startsWith("gemini-1.5")
                || id.startsWith("gemini-2.0")
                || id.equals("gemini-pro")
                || id.equals("gemini-pro-vision");
    }

    /**
     * Mentett / UI érték → érvényes modell. Üres vagy elavult → {@link #DEFAULT_GEMINI_EMAIL_MODEL}.
     */
    public static String resolveValidGeminiEmailModel(String model) {
        String id = normalizeGeminiModelId(model);
        if (id.isEmpty() || isObsoleteGeminiModel(id)) {
            return DEFAULT_GEMINI_EMAIL_MODEL;
        }
        return id;
    }

    private Map<String, Object> callGeminiGenerate(String apiKey, String model, String promptText) {
        String modelId = normalizeGeminiModelId(model);
        if (modelId.isEmpty()) {
            Map<String, Object> meta = new HashMap<>();
            meta.put("_error", "üres Gemini modell");
            return meta;
        }
        // Kulcs headerben (ne query-ben), hogy exception/log ne tartalmazza a teljes kulcsot
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + modelId + ":generateContent";
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("contents", List.of(Map.of(
                    "parts", List.of(Map.of("text", promptText))
            )));
            body.put("generationConfig", Map.of(
                    "temperature", 0.3,
                    "responseMimeType", "application/json"
            ));
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(GEMINI_HTTP_TIMEOUT_SECONDS))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            Map<String, Object> meta = new HashMap<>();
            meta.put("_http", response.statusCode());
            meta.put("_raw", response.body() == null ? "" : response.body());
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null
                    || response.body().trim().isEmpty()) {
                return meta;
            }
            JsonNode root = mapper.readTree(response.body());
            String content = root.path("candidates").path(0).path("content")
                    .path("parts").path(0).path("text").asText("");
            meta.put("_content", content);
            return meta;
        } catch (Exception ex) {
            Map<String, Object> meta = new HashMap<>();
            meta.put("_error", logSnippet(ex.getMessage()));
            return meta;
        }
    }

    /**
     * Elsődleges: Google Gemini free API (generativelanguage.googleapis.com).
     * Kulcs: Email beállítások → Gemini API kulcs, vagy GEMINI_API_KEY / GOOGLE_API_KEY.
     */
    private Map<String, Object> tryGeminiEmailDraft(Map<String, Object> payload) {
        String apiKey = resolveGeminiApiKey();
        if (apiKey.isEmpty()) {
            logger.info("AI email draft: nincs Gemini kulcs — " + EMAIL_AI_KEY_HINT_HU);
            return new HashMap<>();
        }
        String rawPreferred = firstNonBlank(
                beallitas("email_ai_gemini_model"),
                config("email.ai.gemini.model", "EMAIL_AI_GEMINI_MODEL"),
                DEFAULT_GEMINI_EMAIL_MODEL);
        String preferred = resolveValidGeminiEmailModel(rawPreferred);
        if (!normalizeGeminiModelId(rawPreferred).equalsIgnoreCase(preferred)) {
            logger.info("AI email draft: elavult Gemini modell átírva: "
                    + normalizeGeminiModelId(rawPreferred) + " → " + preferred);
        }
        List<String> models = new ArrayList<>();
        if (!preferred.isEmpty()) {
            models.add(preferred);
        }
        for (String alt : GEMINI_EMAIL_MODEL_FALLBACKS) {
            String id = normalizeGeminiModelId(alt);
            if (!id.isEmpty() && !isObsoleteGeminiModel(id) && !models.contains(id)) {
                models.add(id);
            }
        }
        String promptText = emailDraftPrompt(payload);
        for (String model : models) {
            Map<String, Object> raw = callGeminiGenerate(apiKey, model, promptText);
            Object err = raw.get("_error");
            if (err != null) {
                logger.info("AI email draft: Gemini hiba model=" + model + ": " + err);
                continue;
            }
            int http = raw.get("_http") instanceof Number ? ((Number) raw.get("_http")).intValue() : 0;
            String content = text(raw.get("_content"));
            String bodyRaw = text(raw.get("_raw"));
            if (http == 404 || http == 400) {
                logger.info("AI email draft: Gemini model=" + model + " HTTP " + http
                        + " — következő modell. body=" + logSnippet(bodyRaw));
                continue;
            }
            if (http < 200 || http >= 300) {
                logger.info("AI email draft: Gemini HTTP " + http + " model=" + model
                        + ", body=" + logSnippet(bodyRaw));
                // 401/403: ne próbáljunk más modellt ugyanazzal a rossz kulccsal
                if (http == 401 || http == 403) {
                    return new HashMap<>();
                }
                continue;
            }
            if (content.isBlank()) {
                // Némely válasz JSON-ként a raw body-ban van (nem candidates.text)
                Map<String, Object> fromRaw = parseEmailDraftJson(bodyRaw, "gemini:" + model);
                if (!fromRaw.isEmpty()) {
                    logger.info("AI email draft: Gemini sikeres (raw). model=" + model);
                    return fromRaw;
                }
                logger.info("AI email draft: Gemini üres text. model=" + model
                        + ", nyers=" + logSnippet(bodyRaw));
                continue;
            }
            Map<String, Object> parsed = parseEmailDraftJson(content, "gemini:" + model);
            if (!parsed.isEmpty()) {
                logger.info("AI email draft: Gemini sikeres. model=" + model);
                return parsed;
            }
            logger.info("AI email draft: Gemini parse sikertelen. model=" + model
                    + ", tartalom=" + logSnippet(content));
        }
        return new HashMap<>();
    }

    /**
     * Lánc: Gemini (elsődleges, ingyenes) → Groq → OpenAI-compatible → opcionális Ollama.
     * Kulcsok: beallitasok / env / system property — soha nincs hardcode-olt titok.
     */
    private Map<String, Object> tryLanguageModelEmailDraft(Map<String, Object> payload) {
        Map<String, Object> gemini = tryGeminiEmailDraft(payload);
        if (!gemini.isEmpty()) {
            return gemini;
        }
        Map<String, Object> groq = tryGroqEmailDraft(payload);
        if (!groq.isEmpty()) {
            return groq;
        }
        Map<String, Object> openAi = tryConfiguredOpenAiEmailDraft(payload);
        if (!openAi.isEmpty()) {
            return openAi;
        }
        return tryOllamaEmailDraft(payload);
    }

    public Map<String, Object> draftEmail(Map<String, Object> payload) {
        if (payload == null) {
            payload = new HashMap<>();
        }
        if (text(payload.get("original_body")).isEmpty()) {
            logger.warning("draftEmail: üres original_body; subject="
                    + text(payload.get("original_subject")));
        }
        Map<String, Object> fallback = fallbackEmailDraft(payload);
        Map<String, Object> external = tryLanguageModelEmailDraft(payload);
        if (external.isEmpty()) {
            if (!hasAnyCloudEmailKey()) {
                logger.info("AI email draft: fallback — hiányzó felhős kulcs. " + EMAIL_AI_KEY_HINT_HU);
            } else {
                logger.info("AI email draft: fallback — a felhős modell nem adott használható választ"
                        + " (HTTP/parse hiba; lásd fenti logokat)");
            }
            return fallback;
        }
        Map<String, Object> merged = new HashMap<>(fallback);
        for (Map.Entry<String, Object> entry : external.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            String valueText = text(entry.getValue());
            if (entry.getValue() instanceof Number || !valueText.isEmpty()) {
                merged.put(entry.getKey(), entry.getValue());
            }
        }
        return merged;
    }

    private void processVoiceItemAsync(Map<String, Object> payload) {
        if (pool == null) {
            logger.warning("AI voice feldolgozo pool nem elerheto.");
            return;
        }
        Map<String, Object> payloadCopy = new HashMap<>(payload);
        payloadCopy.put("source_mode", "SINGLE");
        pool.submit(() -> {
            String rawText = text(payloadCopy.get("raw_text"));
            try {
                logger.info("AI voice kereses feldolgozas indul: " + rawText);
                Map<String, Object> extracted = extractVoiceItemPayload(payloadCopy);
                int id = mysql.aiVoiceItemBeiras(payloadCopy, extracted);
                if (id > 0) {
                    logger.info("AI voice kereses elmentve. ID=" + id + ", szoveg=" + rawText);
                } else {
                    logger.warning("AI voice kereses mentese sikertelen: " + rawText);
                }
            } catch (Exception ex) {
                logger.log(Level.WARNING, "AI voice kereses feldolgozasi hiba: " + rawText, ex);
            }
        });
    }

    public Map<String, Object> submitVoiceItemSync(Map<String, Object> payload) {
        Map<String, Object> payloadCopy = payload == null ? new HashMap<>() : new HashMap<>(payload);
        payloadCopy.put("source_mode", "SINGLE");
        Map<String, Object> extracted = extractVoiceItemPayload(payloadCopy);
        int id = mysql.aiVoiceItemBeiras(payloadCopy, extracted);
        Map<String, Object> out = new HashMap<>();
        out.put("accepted", id > 0);
        out.put("id", id);
        out.put("raw_text", text(payloadCopy.get("raw_text")));
        out.put("extracted", extracted);
        if (id > 0) {
            out.put("item", mysql.aiVoiceItemReszlet(id));
        }
        return out;
    }

    private void processVoiceBatchAsync(Map<String, Object> payload) {
        if (pool == null) {
            logger.warning("AI batch feldolgozo pool nem elerheto.");
            return;
        }
        Map<String, Object> payloadCopy = new HashMap<>(payload);
        pool.submit(() -> {
            String rawText = text(payloadCopy.get("raw_text"));
            try {
                logger.info("AI batch feldolgozas indul: " + rawText);
                List<Map<String, Object>> items = extractBatchItemsPayload(payloadCopy);
                Map<String, Object> envelope = fallbackExtractBatchEnvelope(payloadCopy);
                int batchId = mysql.aiVoiceBatchBeiras(payloadCopy, envelope, items.size());
                if (batchId <= 0) {
                    logger.warning("AI batch letrehozasa sikertelen: " + rawText);
                    return;
                }
                int inserted = 0;
                for (Map<String, Object> item : items) {
                    Map<String, Object> itemRequest = new HashMap<>(payloadCopy);
                    itemRequest.put("batch_id", batchId);
                    itemRequest.put("source_mode", "BATCH");
                    itemRequest.put("source_sequence", item.get("sequence"));
                    itemRequest.put("movement_type", firstNonBlank(text(item.get("movement")), text(envelope.get("movement"))));
                    itemRequest.put("project_hint", firstNonBlank(text(item.get("project_phrase")), text(envelope.get("project_phrase"))));
                    itemRequest.put("raw_text", firstNonBlank(text(item.get("source_text")), text(item.get("product_phrase"))));
                    int itemId = mysql.aiVoiceItemBeiras(itemRequest, item);
                    if (itemId > 0) {
                        inserted++;
                    }
                }
                mysql.aiVoiceBatchStatusFrissit(batchId, inserted > 0 ? "READY" : "FAILED", inserted);
                logger.info("AI batch feldolgozas kesz. Batch=" + batchId + ", tetel=" + inserted);
            } catch (Exception ex) {
                logger.log(Level.WARNING, "AI batch feldolgozasi hiba: " + rawText, ex);
            }
        });
    }

    public Map<String, Object> submitVoiceBatchSync(Map<String, Object> payload) {
        Map<String, Object> payloadCopy = payload == null ? new HashMap<>() : new HashMap<>(payload);
        Map<String, Object> out = new HashMap<>();
        List<Map<String, Object>> items = extractBatchItemsPayload(payloadCopy);
        Map<String, Object> envelope = fallbackExtractBatchEnvelope(payloadCopy);
        int batchId = mysql.aiVoiceBatchBeiras(payloadCopy, envelope, items.size());
        List<Map<String, Object>> insertedRows = new ArrayList<>();
        int inserted = 0;
        for (Map<String, Object> item : items) {
            Map<String, Object> itemRequest = new HashMap<>(payloadCopy);
            itemRequest.put("batch_id", batchId);
            itemRequest.put("source_mode", "BATCH");
            itemRequest.put("source_sequence", item.get("sequence"));
            itemRequest.put("movement_type", firstNonBlank(text(item.get("movement")), text(envelope.get("movement"))));
            itemRequest.put("project_hint", firstNonBlank(text(item.get("project_phrase")), text(envelope.get("project_phrase"))));
            itemRequest.put("raw_text", firstNonBlank(text(item.get("source_text")), text(item.get("product_phrase"))));
            int itemId = mysql.aiVoiceItemBeiras(itemRequest, item);
            if (itemId > 0) {
                inserted++;
                insertedRows.add(mysql.aiVoiceItemReszlet(itemId));
            }
        }
        mysql.aiVoiceBatchStatusFrissit(batchId, inserted > 0 ? "READY" : "FAILED", inserted);
        out.put("accepted", batchId > 0 && inserted > 0);
        out.put("batch_id", batchId);
        out.put("item_count", inserted);
        out.put("envelope", envelope);
        out.put("items", insertedRows);
        return out;
    }

    public List<Map<String, Object>> pendingItems() {
        return mysql.aiPendingLista();
    }

    public List<Map<String, Object>> activeProjects() {
        return mysql.aiAktivMunkak();
    }

    private void handleClient(Socket client) {
        try (Socket c = client;
             BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
             OutputStream os = c.getOutputStream()) {

            String requestLine = br.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }
            String[] parts = requestLine.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "/";

            int contentLength = 0;
            String line;
            while ((line = br.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase();
                if (lower.startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.substring("content-length:".length()).trim());
                }
            }

            String body = "";
            if (contentLength > 0) {
                char[] chars = new char[contentLength];
                int read = 0;
                while (read < contentLength) {
                    int r = br.read(chars, read, contentLength - read);
                    if (r < 0) {
                        break;
                    }
                    read += r;
                }
                body = new String(chars, 0, read);
            }

            byte[] response = route(method, path, body);
            os.write(response);
            os.flush();
        } catch (Exception ex) {
            logger.log(Level.WARNING, "API kliens hiba", ex);
        }
    }

    private byte[] route(String method, String rawPath, String body) throws IOException {
        String path = rawPath == null ? "/" : rawPath.split("\\?", 2)[0];
        if ("/api/health".equals(path)) {
            Map<String, Object> out = new HashMap<>();
            out.put("ok", true);
            out.put("service", "local-ai-api");
            out.put("port", port);
            return buildHttpJsonResponse(200, out);
        }

        if ("/api/projects/active".equals(path)) {
            if (!"GET".equalsIgnoreCase(method)) {
                return buildHttpJsonResponse(405, Map.of("ok", false, "error", "Method not allowed"));
            }
            List<Map<String, Object>> rows = mysql.aiAktivMunkak();
            return buildHttpJsonResponse(200, Map.of("ok", true, "items", rows));
        }

        if ("/api/voice-items".equals(path)) {
            if (!"POST".equalsIgnoreCase(method)) {
                return buildHttpJsonResponse(405, Map.of("ok", false, "error", "Method not allowed"));
            }
            Map<String, Object> payload = readJsonBody(body);
            logger.info("AI voice kereses beerkezett. Szoveg=" + text(payload.get("raw_text")));
            processVoiceItemAsync(payload);
            Map<String, Object> out = new HashMap<>();
            out.put("ok", true);
            out.put("accepted", true);
            out.put("message", "Fogadva, feldolgozas folyamatban.");
            out.put("raw_text", text(payload.get("raw_text")));
            return buildHttpJsonResponse(200, out);
        }

        if ("/api/voice-batches".equals(path)) {
            if (!"POST".equalsIgnoreCase(method)) {
                return buildHttpJsonResponse(405, Map.of("ok", false, "error", "Method not allowed"));
            }
            Map<String, Object> payload = readJsonBody(body);
            logger.info("AI batch beerkezett. Szoveg=" + text(payload.get("raw_text")));
            processVoiceBatchAsync(payload);
            Map<String, Object> out = new HashMap<>();
            out.put("ok", true);
            out.put("accepted", true);
            out.put("mode", "BATCH");
            out.put("message", "Batch bemondas fogadva, feldolgozas folyamatban.");
            out.put("raw_text", text(payload.get("raw_text")));
            return buildHttpJsonResponse(200, out);
        }

        if ("/api/voice-items/pending".equals(path)) {
            if (!"GET".equalsIgnoreCase(method)) {
                return buildHttpJsonResponse(405, Map.of("ok", false, "error", "Method not allowed"));
            }
            List<Map<String, Object>> rows = mysql.aiPendingLista();
            return buildHttpJsonResponse(200, Map.of("ok", true, "items", rows));
        }

        if ("/api/voice-items/approve".equals(path)) {
            if (!"POST".equalsIgnoreCase(method)) {
                return buildHttpJsonResponse(405, Map.of("ok", false, "error", "Method not allowed"));
            }
            Map<String, Object> payload = readJsonBody(body);
            int id = intValue(payload.get("id")) == null ? 0 : intValue(payload.get("id"));
            String reviewer = firstNonBlank(text(payload.get("reviewed_by")), "local");
            String note = text(payload.get("note"));
            Integer reviewTermekId = intValue(payload.get("review_termek_id"));
            Integer reviewMunkaId = intValue(payload.get("review_munka_id"));
            Double reviewQty = doubleValue(payload.get("review_qty"), null);
            String reviewUnit = text(payload.get("review_unit"));
            boolean ok = mysql.aiApprove(id, reviewer, note, reviewTermekId, reviewMunkaId, reviewQty, reviewUnit);
            return buildHttpJsonResponse(ok ? 200 : 400, Map.of("ok", ok));
        }

        if ("/api/voice-items/reject".equals(path)) {
            if (!"POST".equalsIgnoreCase(method)) {
                return buildHttpJsonResponse(405, Map.of("ok", false, "error", "Method not allowed"));
            }
            Map<String, Object> payload = readJsonBody(body);
            int id = intValue(payload.get("id")) == null ? 0 : intValue(payload.get("id"));
            String reviewer = firstNonBlank(text(payload.get("reviewed_by")), "local");
            String note = text(payload.get("note"));
            mysql.aiReject(id, reviewer, note);
            return buildHttpJsonResponse(200, Map.of("ok", true));
        }

        return buildHttpJsonResponse(400, Map.of("ok", false, "error", "Unknown route"));
    }
}

