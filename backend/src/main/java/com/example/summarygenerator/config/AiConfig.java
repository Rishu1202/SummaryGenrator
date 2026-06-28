package com.example.summarygenerator.config;

import com.example.summarygenerator.service.GeminiClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class AiConfig {

    // DEV ONLY fallback. Replace with env/property before committing or deploying.
    private static final String DEV_FALLBACK_KEY = "AQ.Ab8RN6LFj-eECQVyl7c7FVmS243gSu6sanYsnWvSN_Qi2x6ZdQ";

    @Bean
    public GeminiClient geminiClient(Environment env) {
        String apiKey = firstNonBlank(
                env.getProperty("ai.gemini.api-key"),
                System.getenv("GEMINI_API_KEY"),
                System.getenv("GOOGLE_API_KEY"),
                System.getProperty("GEMINI_API_KEY"),
                System.getProperty("google.api.key"),
                System.getenv("AISTUDIO_API_KEY")
        );
        if (apiKey == null || apiKey.isBlank()) {
            apiKey = DEV_FALLBACK_KEY; // fallback for local dev
        }
        String baseUrl = defaultIfBlank(env.getProperty("ai.gemini.base-url"), "https://generativelanguage.googleapis.com/v1");
        String model = defaultIfBlank(env.getProperty("ai.gemini.model"), "gemini-1.5-flash-latest");
        return new GeminiClient(apiKey, baseUrl, model);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    private static String defaultIfBlank(String value, String def) {
        return (value == null || value.isBlank()) ? def : value;
    }
}
