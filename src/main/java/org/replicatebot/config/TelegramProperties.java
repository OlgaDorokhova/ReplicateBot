package org.replicatebot.config;

import jakarta.annotation.PostConstruct; // Изменилось с javax на jakarta!
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "telegram.bot")
public class TelegramProperties {

    private String token;
    private String username;

    @PostConstruct
    public void init() {
        log.info("=== TelegramProperties Initialization (Spring Boot 4) ===");

        // Проверка загрузки переменных
        if (token == null || token.isEmpty()) {
            log.error("❌ TELEGRAM_BOT_TOKEN is not set!");
            // Попробуем загрузить из переменных окружения
            token = System.getenv("TELEGRAM_BOT_TOKEN");
            if (token != null) {
                log.info("✅ Token loaded from environment variable");
            }
        } else {
            log.info("✅ Token loaded from application.yml");
        }

        if (username == null || username.isEmpty()) {
            log.error("❌ TELEGRAM_BOT_USERNAME is not set!");
            username = System.getenv("TELEGRAM_BOT_USERNAME");
        } else {
            log.info("✅ Username loaded from application.yml");
        }

        log.info("🤖 Bot username: {}", username);
        log.info("🔑 Token preview: {}",
                token != null && token.length() > 10 ?
                        token.substring(0, 10) + "..." : "null");
    }
}
