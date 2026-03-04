package org.replicatebot.controller;

import org.replicatebot.config.ReplicateProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MainController {

    private final ReplicateProperties replicateProperties;

    @GetMapping("/config/check")
    public String checkConfig() {
        return String.format("""
            Проверка конфигурации:
            
            Telegram Bot:
            • Настроен: %s
            
            Replicate API:
            • Base URL: %s
            • Default Model: %s
            • Timeout: %s сек
            • API Key: %s
            """,
                replicateProperties.getApiKey() != null ? "✅" : "❌",
                replicateProperties.getBaseUrl(),
                replicateProperties.getDefaultModel(),
                replicateProperties.getTimeoutSeconds(),
                replicateProperties.getApiKey() != null ?
                        replicateProperties.getApiKey().substring(0, Math.min(10, replicateProperties.getApiKey().length())) + "..." : "не задан"
        );
    }
}
