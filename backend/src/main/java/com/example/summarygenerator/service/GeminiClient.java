package com.example.summarygenerator.service;

import com.example.summarygenerator.dto.ActionItem;
import com.example.summarygenerator.dto.SummaryDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gemini AI client using Google AI Studio (Generative Language API).
 * Expects environment variables:
 * - GEMINI_API_KEY (required)
 * - GEMINI_API_BASE_URL (default: https://generativelanguage.googleapis.com/v1beta)
 * - GEMINI_API_MODEL (default: gemini-1.5-flash)
 */
public class GeminiClient {

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public String getBaseUrl() { return baseUrl; }
    public String getModel() { return model; }

    /**
     * Lists available model IDs that support generateContent for both v1 and v1beta endpoints.
     * Returns a map of baseUrl -> list of model ids (without the leading "models/").
     */
    public Map<String, List<String>> listAvailableModels() throws Exception {
        Map<String, List<String>> result = new LinkedHashMap<>();
        String v1 = "https://generativelanguage.googleapis.com/v1";
        String v1beta = "https://generativelanguage.googleapis.com/v1beta";
        for (String base : new String[]{v1, v1beta}) {
            String listUrl = base + "/models?key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
            HttpRequest listReq = HttpRequest.newBuilder()
                    .uri(URI.create(listUrl))
                    .timeout(Duration.ofSeconds(30))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> listResp = httpClient.send(listReq, HttpResponse.BodyHandlers.ofString());
            List<String> models = new ArrayList<>();
            if (listResp.statusCode() < 300) {
                JsonNode modelsRoot = mapper.readTree(listResp.body());
                if (modelsRoot.has("models") && modelsRoot.get("models").isArray()) {
                    for (JsonNode mdl : modelsRoot.get("models")) {
                        String name = mdl.path("name").asText(); // "models/gemini-1.5-..."
                        String simple = name.startsWith("models/") ? name.substring("models/".length()) : name;
                        boolean supports = false;
                        JsonNode methods = mdl.path("supportedGenerationMethods");
                        if (methods.isArray()) {
                            for (JsonNode m : methods) {
                                if ("generateContent".equalsIgnoreCase(m.asText())) {
                                    supports = true;
                                    break;
                                }
                            }
                        }
                        if (supports) {
                            models.add(simple);
                        }
                    }
                }
            }
            result.put(base, models);
        }
        return result;
    }

    public GeminiClient() {
        // Resolve API key from several common locations (env and JVM props)
        String k = System.getenv("GEMINI_API_KEY");
        if (k == null || k.isBlank()) k = System.getenv("GOOGLE_API_KEY");           // common alias
        if (k == null || k.isBlank()) k = System.getProperty("GEMINI_API_KEY");      // JVM arg -DGEMINI_API_KEY=...
        if (k == null || k.isBlank()) k = System.getProperty("google.api.key");      // alternative property name
        if (k == null || k.isBlank()) k = System.getenv("AISTUDIO_API_KEY");         // another alias
        this.apiKey = k;

        String bu = System.getenv("GEMINI_API_BASE_URL");
        if (bu == null || bu.isBlank()) bu = System.getProperty("GEMINI_API_BASE_URL");
        if (bu == null || bu.isBlank()) bu = "https://generativelanguage.googleapis.com/v1";
        this.baseUrl = bu;

        String m = System.getenv("GEMINI_API_MODEL");
        if (m == null || m.isBlank()) m = System.getProperty("GEMINI_API_MODEL");
        if (m == null || m.isBlank()) m = "gemini-1.5-pro-latest";
        this.model = m;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public GeminiClient(String apiKey, String baseUrl, String model) {
        this.apiKey = apiKey;
        this.baseUrl = (baseUrl == null || baseUrl.isBlank())
                ? "https://generativelanguage.googleapis.com/v1"
                : baseUrl;
        this.model = (model == null || model.isBlank())
                ? "gemini-1.5-pro-latest"
                : model;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public SummaryDTO generateSummary(String transcript, String ragContext, String sectionHint) throws Exception {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Missing Gemini API key. Set GEMINI_API_KEY (or GOOGLE_API_KEY) as an environment variable, " +
                    "or pass -DGEMINI_API_KEY=<key> as a JVM argument."
            );
        }

        String systemPrompt = "You are a precise meeting summarizer. Extract ONLY facts present in the transcript. "
                + "Never invent names, decisions, or dates. If an owner or due date is not clearly present, set it to \"Unknown\". "
                + "Return a strict JSON object with fields: agenda (array of strings), key_decisions (array of strings), "
                + "action_items (array of objects with keys: owner, task, due_date). Keep items concise.";

        StringBuilder combined = new StringBuilder();
        combined.append(systemPrompt).append("\n\n");
        if (ragContext != null && !ragContext.isBlank()) {
            combined.append("Context from recent related meetings:\n")
                    .append(ragContext)
                    .append("\n--- End of context ---\n\n");
        }
        if (sectionHint != null && !sectionHint.isBlank()) {
            combined.append("Regenerate ONLY the section: ").append(sectionHint)
                    .append(". Keep other sections consistent or mark as Unknown if not present.\n\n");
        }
        combined.append("Transcript:\n").append(transcript).append("\n\n")
                .append("Respond ONLY with valid minified JSON exactly matching:\n")
                .append("{\"agenda\":[\"...\"],\"key_decisions\":[\"...\"],\"action_items\":[{\"owner\":\"...\",\"task\":\"...\",\"due_date\":\"...\"}]}");

        // Build request for Gemini generateContent using ObjectNode/ArrayNode
        com.fasterxml.jackson.databind.node.ObjectNode body = mapper.createObjectNode();

        com.fasterxml.jackson.databind.node.ArrayNode parts = mapper.createArrayNode();
        parts.add(mapper.createObjectNode().put("text", combined.toString()));

        com.fasterxml.jackson.databind.node.ObjectNode userContent = mapper.createObjectNode();
        userContent.put("role", "user");
        userContent.set("parts", parts);

        com.fasterxml.jackson.databind.node.ArrayNode contents = mapper.createArrayNode();
        contents.add(userContent);

        body.set("contents", contents);

        com.fasterxml.jackson.databind.node.ObjectNode generationConfig = mapper.createObjectNode();
        generationConfig.put("temperature", 0.2);
        // Omit response mime type for compatibility across API versions/models; prompt enforces JSON
        body.set("generationConfig", generationConfig);

        // Build a list of base URLs to try (configured first, then alternate version)
        List<String> baseUrlsToTry = new ArrayList<>();
        String normalizedBase = baseUrl == null ? "" : baseUrl.replaceAll("/$", "");
        baseUrlsToTry.add(normalizedBase.isBlank() ? "https://generativelanguage.googleapis.com/v1" : normalizedBase);

        // Add the alternate API version to maximize compatibility
        String altBase = baseUrlsToTry.get(0).endsWith("/v1")
                ? baseUrlsToTry.get(0).replace("/v1", "/v1beta")
                : baseUrlsToTry.get(0).replace("/v1beta", "/v1");
        if (!altBase.equals(baseUrlsToTry.get(0))) {
            baseUrlsToTry.add(altBase);
        }

        // Try requested model first, then a few common variants
        List<String> seedModels = new ArrayList<>();
        if (this.model != null && !this.model.isBlank()) seedModels.add(this.model);
        seedModels.add("gemini-1.5-pro-latest");
        seedModels.add("gemini-1.5-pro");
        seedModels.add("gemini-1.5-flash-latest");
        seedModels.add("gemini-1.5-flash");
        seedModels.add("gemini-pro");

        java.util.concurrent.atomic.AtomicReference<String> lastErrorBody = new java.util.concurrent.atomic.AtomicReference<>(null);
        java.util.concurrent.atomic.AtomicInteger lastStatus = new java.util.concurrent.atomic.AtomicInteger(-1);

        // Helper to attempt a call
        java.util.function.BiFunction<String, String, String> tryCall = (bUrl, mName) -> {
            try {
                String url = bUrl + "/models/" + mName + ":generateContent?key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(60))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 404) {
                    lastErrorBody.set(response.body());
                    lastStatus.set(404);
                    return null; // allow fallback
                }
                if (response.statusCode() >= 300) {
                    lastErrorBody.set(response.body());
                    lastStatus.set(response.statusCode());
                    return null; // continue trying other models/endpoints
                }

                JsonNode root = mapper.readTree(response.body());
                String content = "";
                if (root.has("candidates") && root.get("candidates").isArray() && root.get("candidates").size() > 0) {
                    JsonNode responseParts = root.get("candidates").get(0).path("content").path("parts");
                    if (responseParts.isArray() && responseParts.size() > 0) {
                        content = responseParts.get(0).path("text").asText();
                    }
                }
                if (content == null || content.isBlank()) {
                    lastErrorBody.set(response.body());
                    lastStatus.set(502);
                    return null;
                }
                return content;
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        };

        // 1) Try configured + seed models across base URLs
        java.util.Set<String> tried = new java.util.HashSet<>();
        for (String b : baseUrlsToTry) {
            for (String mName : seedModels) {
                String key = b + "|" + mName;
                if (tried.contains(key)) continue;
                tried.add(key);
                String content = tryCall.apply(b, mName);
                if (content != null) {
                    return parseSummaryJson(content);
                }
            }

            // 2) If still 404s, discover available models from this base and try those
            try {
                String listUrl = b + "/models?key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
                HttpRequest listReq = HttpRequest.newBuilder()
                        .uri(URI.create(listUrl))
                        .timeout(Duration.ofSeconds(30))
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                HttpResponse<String> listResp = httpClient.send(listReq, HttpResponse.BodyHandlers.ofString());
                if (listResp.statusCode() < 300) {
                    JsonNode modelsRoot = mapper.readTree(listResp.body());
                    java.util.List<String> preferred = new java.util.ArrayList<>();
                    java.util.List<String> others = new java.util.ArrayList<>();

                    if (modelsRoot.has("models") && modelsRoot.get("models").isArray()) {
                        for (JsonNode mdl : modelsRoot.get("models")) {
                            String name = mdl.path("name").asText(); // e.g., "models/gemini-1.5-pro-latest"
                            String simple = name.startsWith("models/") ? name.substring("models/".length()) : name;

                            boolean supports = false;
                            JsonNode methods = mdl.path("supportedGenerationMethods");
                            if (methods.isArray()) {
                                for (JsonNode m : methods) {
                                    if ("generateContent".equalsIgnoreCase(m.asText())) {
                                        supports = true;
                                        break;
                                    }
                                }
                            }
                            if (!supports) continue;

                            if (simple.contains("pro")) preferred.add(simple);
                            else others.add(simple);
                        }
                    }

                    java.util.List<String> discovered = new java.util.ArrayList<>();
                    discovered.addAll(preferred);
                    discovered.addAll(others);

                    for (String mName : discovered) {
                        String key2 = b + "|" + mName;
                        if (tried.contains(key2)) continue;
                        tried.add(key2);
                        String content = tryCall.apply(b, mName);
                        if (content != null) {
                            return parseSummaryJson(content);
                        }
                    }
                }
            } catch (Exception ignore) {
                // Ignore discovery failures and move to next base URL
            }
        }

        // If we exhausted all options
        throw new RuntimeException("Gemini API error: " + lastStatus.get() + " - " + (lastErrorBody.get() == null ? "No usable response" : lastErrorBody.get()));
    }

    private SummaryDTO parseSummaryJson(String jsonString) throws Exception {
        JsonNode json = mapper.readTree(jsonString);
        SummaryDTO dto = new SummaryDTO();
        // agenda
        if (json.has("agenda") && json.get("agenda").isArray()) {
            List<String> agenda = new ArrayList<>();
            for (JsonNode n : json.get("agenda")) {
                agenda.add(n.asText());
            }
            dto.setAgenda(agenda);
        }
        // key decisions
        if (json.has("key_decisions") && json.get("key_decisions").isArray()) {
            List<String> decisions = new ArrayList<>();
            for (JsonNode n : json.get("key_decisions")) {
                decisions.add(n.asText());
            }
            dto.setKeyDecisions(decisions);
        }
        // action items
        if (json.has("action_items") && json.get("action_items").isArray()) {
            List<ActionItem> items = new ArrayList<>();
            Iterator<JsonNode> it = json.get("action_items").elements();
            while (it.hasNext()) {
                JsonNode ai = it.next();
                String owner = ai.has("owner") ? ai.get("owner").asText() : "Unknown";
                String task = ai.has("task") ? ai.get("task").asText() : "";
                String due = ai.has("due_date") ? ai.get("due_date").asText() : "Unknown";
                items.add(new ActionItem(owner, task, due));
            }
            dto.setActionItems(items);
        }
        return dto;
    }
}
