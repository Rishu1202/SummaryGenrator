package com.example.summarygenerator.controller;

import com.example.summarygenerator.service.GeminiClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiClient geminiClient;

    public AiController(GeminiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    @GetMapping("/models")
    public ResponseEntity<Map<String, Object>> listModels() {
        try {
            Map<String, Object> resp = new HashMap<>();
            resp.put("configuredBaseUrl", geminiClient.getBaseUrl());
            resp.put("configuredModel", geminiClient.getModel());
            resp.put("available", geminiClient.listAvailableModels());
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of(
                    "error", "Failed to list models",
                    "message", e.getMessage()
            ));
        }
    }
}
