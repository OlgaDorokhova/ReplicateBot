package org.replicatebot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.replicatebot.bot.DebugBot;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class TelegramBotConfig {
    private final DebugBot debugBot;

    @Bean
    public TelegramBotsApi telegramBotsApi() throws TelegramApiException {
        log.info("🌐 Creating TelegramBotsApi (Spring Boot 4)");
        return new TelegramBotsApi(DefaultBotSession.class);
    }

    @PostConstruct
    public void registerBot() {
        try {
            TelegramBotsApi botsApi = telegramBotsApi();
            log.info("🔄 Starting bot registration...");
            botsApi.registerBot(debugBot);
            log.info("✅ Bot registered successfully for Spring Boot 4");
            printSuccessMessage(debugBot.getBotUsername());
            log.info("✅ Bot username: {}", debugBot.getBotUsername());

        } catch (TelegramApiException e) {
            log.error("❌ Failed to register bot: {}", e.getMessage(), e);
             throw new RuntimeException("Failed to register Telegram bot", e);
        }
    }

    private void printSuccessMessage(String botName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║                    🤖 BOT STATUS                     ║");
        System.out.println("╠══════════════════════════════════════════════════════╣");
        System.out.println("║  Status:    ✅ ACTIVE AND LISTENING                  ║");
        System.out.printf("║  Name:      %-40s ║\n", botName);
        System.out.println("║  API:       Telegram Long Polling                    ║");
        System.out.println("║  Port:      8080                                     ║");
        System.out.println("║                                                    ║");
        System.out.println("║  📱 NEXT STEP: Send /start to @" + botName + " " +
                " ".repeat(Math.max(0, 30 - botName.length())) + "║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
        System.out.println("\n");
    }
}