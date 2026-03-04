package org.replicatebot.bot;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.replicatebot.config.TelegramProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.DefaultBotOptions;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;


@Slf4j
@Component
public class DebugBot extends TelegramLongPollingBot {

    private final TelegramProperties telegramProperties;

    // Конструктор с передачей токена в родительский класс
    public DebugBot(TelegramProperties telegramProperties) {
        super(telegramProperties.getToken()); // ✅ Ключевое исправление
        this.telegramProperties = telegramProperties;

        log.info("🔍 DEBUG BOT CONSTRUCTOR");
        log.info("🔍 Token from properties: {}...",
                telegramProperties.getToken() != null && telegramProperties.getToken().length() > 10 ?
                        telegramProperties.getToken().substring(0, 10) : "null");
    }

    @PostConstruct
    public void init() {
        log.info("🔍 DEBUG BOT INITIALIZED");
        log.info("🔍 Username: {}", telegramProperties.getUsername());
        log.info("🔍 Full token: {}", telegramProperties.getToken());
        log.info("🔍 Bot token in parent: {}", super.getBotToken());
    }

    @Override
    public void onUpdateReceived(Update update) {
        log.info("🔍 DEBUG BOT: UPDATE RECEIVED!");

        if (update.hasMessage() && update.getMessage().hasText()) {
            String text = update.getMessage().getText();
            Long chatId = update.getMessage().getChatId();

            log.info("🔍 Message from {}: {}", chatId, text);

            try {
                SendMessage response = new SendMessage();
                response.setChatId(chatId.toString());
                response.setText("🔍 Debug bot работает! Вы написали: " + text);
                execute(response);
                log.info("🔍 Response sent to {}", chatId);
            } catch (TelegramApiException e) {
                log.error("🔍 Failed to send: {}", e.getMessage());
            }
        }
    }

    @Override
    public String getBotUsername() {
        return telegramProperties.getUsername();
    }

    @Override
    public String getBotToken() {
        return telegramProperties.getToken();
    }
}
