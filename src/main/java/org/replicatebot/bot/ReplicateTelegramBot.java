package org.replicatebot.bot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.replicatebot.config.TelegramProperties;
import org.replicatebot.service.ReplicateService;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
//@Component
@RequiredArgsConstructor
public class ReplicateTelegramBot extends TelegramLongPollingBot {

    private final ReplicateService replicateService;
    private final TelegramProperties telegramProperties;
    private final ExecutorService executorService = Executors.newFixedThreadPool(5);

    // Хранилище сессий пользователей
    private final Map<Long, UserSession> userSessions = new ConcurrentHashMap<>();

    // Доступные модели
    private static final List<BotModel> AVAILABLE_MODELS = List.of(
            new BotModel("sd35", "🎨 SD 3.5", "stability-ai/stable-diffusion-3.5-large", "Лучшая бесплатная модель"),
            new BotModel("flux", "⚡ Flux", "black-forest-labs/flux-1.1-pro", "Новейшая технология"),
            new BotModel("sdxl", "🌟 SDXL", "stability-ai/sdxl", "Высокое качество"),
            new BotModel("anime", "🌸 Аниме", "cjwbw/animagine-xl", "Аниме стиль"),
            new BotModel("play", "🖼️ Playground", "playgroundai/playground-v2.5-1024px-aesthetic", "Для артов")
    );

    @Override
    public void onUpdateReceived(Update update) {
        log.info("📨 Received update type: {}",
                update.hasMessage() ? "message" :
                        update.hasCallbackQuery() ? "callback" :
                                "other");

        if (update.hasMessage() && update.getMessage().hasText()) {
            String text = update.getMessage().getText();
            Long chatId = update.getMessage().getChatId();
            log.info("💬 Message from {}: {}", chatId, text);

            handleTextMessage(update.getMessage());

        } else if (update.hasCallbackQuery()) {
            log.info("🔄 Callback query received");
            handleCallbackQuery(update.getCallbackQuery());

        } else {
            log.warn("⚠️ Unhandled update type");
        }
    }

    /**
     * Обработка текстовых сообщений
     */
    private void handleTextMessage(Message message) {
        Long chatId = message.getChatId();
        String text = message.getText();

        executorService.submit(() -> {
            try {
                if (text.startsWith("/")) {
                    handleCommand(chatId, text);
                } else if (text.startsWith("!")) {
                    handleModelGeneration(chatId, text);
                } else {
                    handleDefaultGeneration(chatId, text);
                }
            } catch (Exception e) {
                log.error("Error handling message for chat {}: {}", chatId, e.getMessage(), e);
                sendMessage(chatId, "❌ *Ошибка:*\n```" + e.getMessage() + "```\n\nПопробуйте еще раз или используйте /help");
            }
        });
    }

    /**
     * Обработка callback запросов
     */
    private void handleCallbackQuery(CallbackQuery callbackQuery) {
        String callbackId = callbackQuery.getId();

        try {
            // Проверяем, доступно ли сообщение
            if (callbackQuery.getMessage() == null) {
                answerCallback(callbackId, "❌ Сообщение не доступно");
                return;
            }

            Long chatId = callbackQuery.getMessage().getChatId();
            String data = callbackQuery.getData();

            // Получаем ID сообщения - нужно проверить тип
            Integer messageId = null;
            if (callbackQuery.getMessage() instanceof org.telegram.telegrambots.meta.api.objects.Message) {
                org.telegram.telegrambots.meta.api.objects.Message message =
                        (org.telegram.telegrambots.meta.api.objects.Message) callbackQuery.getMessage();
                messageId = message.getMessageId();
            } else {
                // Альтернативный способ получения ID
                String messageText = callbackQuery.getMessage().toString();
                // Пытаемся извлечь ID из строки
                if (messageText.contains("messageId=")) {
                    try {
                        String idStr = messageText.split("messageId=")[1].split(",")[0];
                        messageId = Integer.parseInt(idStr);
                    } catch (Exception e) {
                        log.warn("Could not extract messageId from: {}", messageText);
                    }
                }
            }

            if (messageId == null) {
                answerCallback(callbackId, "❌ Не удалось получить ID сообщения");
                return;
            }

            if (data.startsWith("model_")) {
                handleModelSelection(chatId, data, messageId, callbackId);
            } else if (data.equals("show_models")) {
                showModelsList(chatId, messageId);
                answerCallback(callbackId, "Выбор моделей");
            }
        } catch (Exception e) {
            log.error("Error handling callback: {}", e.getMessage(), e);
            answerCallback(callbackId, "❌ Ошибка: " + e.getMessage());
        }
    }

    /**
     * Обработка команд
     */
    private void handleCommand(Long chatId, String command) {
//        switch (command.toLowerCase()) {
//            case "/start":
//                sendWelcomeMessage(chatId);
//                break;
//
//            case "/help":
//                sendHelpMessage(chatId);
//                break;
//
//            case "/models":
//                showModelsKeyboard(chatId);
//                break;
//
//            case "/generate":
//                sendMessage(chatId, "📝 Отправьте описание изображения или выберите модель через /models");
//                break;
//
//            case "/status":
//                sendStatusMessage(chatId);
//                break;
//
//            case "/clear":
//                userSessions.remove(chatId);
//                sendMessage(chatId, "✅ История очищена");
//                break;
//
//            case "/tips":
//                sendTipsMessage(chatId);
//                break;
//
//            default:
//                sendMessage(chatId, "❓ Неизвестная команда. Используйте /help для списка команд");
//        }
        log.info("🔧 Handling command: {} for chat {}", command, chatId);

        // Простой тестовый ответ
        if (command.equalsIgnoreCase("/start")) {
            String testResponse = """
            🎉 *Бот работает!*
            
            ✅ Команда /start получена
            🤖 ID чата: %s
            ⏰ Время: %s
            
            📝 Отправьте любое сообщение для теста
            """.formatted(chatId, LocalDateTime.now());

            sendMessage(chatId, testResponse);
            log.info("✅ Sent start response to {}", chatId);

        } else if (command.equalsIgnoreCase("/test")) {
            sendMessage(chatId, "✅ Тестовая команда работает!");

        } else {
            sendMessage(chatId, "❓ Неизвестная команда: " + command);
        }
    }

    /**
     * Приветственное сообщение
     */
    private void sendWelcomeMessage(Long chatId) {
        String welcomeMessage = """
            🎨 *Добро пожаловать в AI Image Bot!*
            
            Я создаю изображения с помощью нейросетей *бесплатно*! ✨
            
            ⚡ *Как использовать:*
            1. Просто отправьте описание изображения
            2. Или используйте `!модель` перед промптом
            3. Выберите модель через /models
            
            🚀 *Примеры:*
            • `Космонавт верхом на лошади`
            • `!flux Киберпанк город ночью`
            • `!anime Девушка в сакуре`
            
            📋 *Команды:*
            /help - помощь и инструкции
            /models - выбор модели
            /tips - советы по промптам
            /status - статус бота
            /clear - очистить историю
            """;

        sendMessage(chatId, welcomeMessage);
    }

    /**
     * Сообщение с помощью
     */
    private void sendHelpMessage(Long chatId) {
        String helpMessage = """
            🆘 *Помощь по использованию бота*
            
            📌 *Основные возможности:*
            • Генерация изображений по тексту
            • 5 разных моделей на выбор
            • Высокое качество 1024x1024
            • Полностью бесплатно!
            
            🎯 *Как получить лучший результат:*
            1. Будьте конкретны в описании
            2. Добавляйте стили: `digital art`, `oil painting`, `3D render`
            3. Указывайте освещение и композицию
            
            🔧 *Выбор модели:*
            • `!sd35` - Стандартная, сбалансированная
            • `!flux` - Новейшая, для креативных работ
            • `!sdxl` - Максимальное качество
            • `!anime` - Для аниме стиля
            • `!play` - Для арт-работ
            
            💡 *Пример хорошего промпта:*
            `A majestic dragon flying over snowy mountains at sunset, digital art, epic composition, detailed scales, glowing eyes`
            
            ⏱️ *Время генерации:* 15-60 секунд
            📏 *Размер:* 1024x1024 пикселей
            """;

        sendMessage(chatId, helpMessage);
    }

    /**
     * Сообщение со статусом
     */
    private void sendStatusMessage(Long chatId) {
        String apiStatus = replicateService.getApiStatus();
        String statusMessage = String.format("""
            📊 *Статус бота*
            
            🤖 *Информация о боте:*
            • Имя: %s
            • Время: %s
            • Пользователей: %d
            
            🌐 *API статус:*
            ```%s```
            
            🎨 *Доступные модели:* %d
            ⚡ *Работает:* ✅
            """,
                telegramProperties.getUsername(),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")),
                userSessions.size(),
                apiStatus,
                AVAILABLE_MODELS.size()
        );

        sendMessage(chatId, statusMessage);
    }

    /**
     * Советы по промптам
     */
    private void sendTipsMessage(Long chatId) {
        String tipsMessage = """
            💡 *Советы по созданию промптов*
            
            🎯 *Структура хорошего промпта:*
            ```
            [Субъект], [действие], [окружение],
            [стиль], [детали], [освещение]
            ```
            
            🌟 *Примеры детализации:*
            • *Плохо:* "Кот"
            • *Хорошо:* "Пушистый мейн-кун сидит на подоконнике утреннего света, детализированная шерсть, кинематографичное освещение"
            
            🎨 *Популярные стили:*
            • `digital art` - цифровое искусство
            • `oil painting` - масляная живопись
            • `watercolor` - акварель
            • `3D render` - 3D рендер
            • `anime` - аниме стиль
            
            ✨ *Добавляйте качество:*
            • `high quality` - высокое качество
            • `detailed` - детализировано
            • `sharp focus` - резкий фокус
            
            🌅 *Освещение и атмосфера:*
            • `golden hour` - золотой час
            • `volumetric lighting` - объемный свет
            • `cinematic lighting` - кинематографичный свет
            """;

        sendMessage(chatId, tipsMessage);
    }

    /**
     * Показ списка моделей с кнопками
     */
    private void showModelsKeyboard(Long chatId) {
        InlineKeyboardMarkup keyboardMarkup = new InlineKeyboardMarkup();
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // Создаем кнопки для каждой модели
        for (BotModel model : AVAILABLE_MODELS) {
            InlineKeyboardButton button = new InlineKeyboardButton();
            button.setText(model.getDisplayName());
            button.setCallbackData("model_" + model.getKey());

            List<InlineKeyboardButton> row = new ArrayList<>();
            row.add(button);
            rows.add(row);
        }

        // Кнопка помощи
        InlineKeyboardButton helpButton = new InlineKeyboardButton();
        helpButton.setText("❓ Как использовать");
        helpButton.setCallbackData("show_models");

        List<InlineKeyboardButton> helpRow = new ArrayList<>();
        helpRow.add(helpButton);
        rows.add(helpRow);

        keyboardMarkup.setKeyboard(rows);

        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("🎨 *Выберите модель для генерации:*\n\nПосле выбора отправьте описание изображения");
        message.setParseMode("Markdown");
        message.setReplyMarkup(keyboardMarkup);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Failed to send models keyboard: {}", e.getMessage(), e);
        }
    }

    /**
     * Обработка выбора модели
     */
    private void handleModelSelection(Long chatId, String data, Integer messageId, String callbackId) {
        String modelKey = data.substring(6); // Убираем "model_"
        BotModel selectedModel = AVAILABLE_MODELS.stream()
                .filter(model -> model.getKey().equals(modelKey))
                .findFirst()
                .orElse(AVAILABLE_MODELS.get(0));

        // Сохраняем выбор пользователя
        UserSession session = userSessions.getOrDefault(chatId, new UserSession(chatId));
        session.setSelectedModel(selectedModel);
        userSessions.put(chatId, session);

        // Обновляем сообщение
        EditMessageText editMessage = new EditMessageText();
        editMessage.setChatId(chatId.toString());
        editMessage.setMessageId(messageId);
        editMessage.setText("✅ *Выбрана модель:* " + selectedModel.getDisplayName() +
                "\n\n" + selectedModel.getDescription() +
                "\n\n📝 *Теперь отправьте описание изображения*");
        editMessage.setParseMode("Markdown");

        try {
            execute(editMessage);
            answerCallback(callbackId, "✅ Выбрана " + selectedModel.getDisplayName());
        } catch (TelegramApiException e) {
            log.error("Failed to edit message: {}", e.getMessage(), e);
        }
    }

    /**
     * Показ списка моделей
     */
    private void showModelsList(Long chatId, Integer messageId) {
        StringBuilder modelsList = new StringBuilder("📋 *Доступные модели:*\n\n");

        for (BotModel model : AVAILABLE_MODELS) {
            modelsList.append("• *")
                    .append(model.getDisplayName())
                    .append("* (`!")
                    .append(model.getKey())
                    .append("`)\n   ")
                    .append(model.getDescription())
                    .append("\n\n");
        }

        modelsList.append("💡 *Использование:*\n")
                .append("1. Выберите модель через кнопки выше\n")
                .append("2. Или используйте `!ключ` перед промптом\n")
                .append("3. Пример: `!flux Космонавт на луне`");

        EditMessageText editMessage = new EditMessageText();
        editMessage.setChatId(chatId.toString());
        editMessage.setMessageId(messageId);
        editMessage.setText(modelsList.toString());
        editMessage.setParseMode("Markdown");

        try {
            execute(editMessage);
        } catch (TelegramApiException e) {
            log.error("Failed to show models list: {}", e.getMessage(), e);
        }
    }

    /**
     * Обработка генерации с указанием модели
     */
    private void handleModelGeneration(Long chatId, String text) {
        String[] parts = text.substring(1).split(" ", 2);
        if (parts.length < 2) {
            sendMessage(chatId, "❌ *Формат:* `!модель ваш промпт`\n\n*Пример:* `!flux Космонавт на луне`\n\nИспользуйте /models для списка моделей");
            return;
        }

        String modelKey = parts[0].toLowerCase();
        String prompt = parts[1];

        BotModel selectedModel = AVAILABLE_MODELS.stream()
                .filter(model -> model.getKey().equals(modelKey))
                .findFirst()
                .orElse(null);

        if (selectedModel == null) {
            sendMessage(chatId, "❌ *Модель не найдена*\n\nДоступные модели: `!sd35`, `!flux`, `!sdxl`, `!anime`, `!play`\n\nИспользуйте /models для подробностей");
            return;
        }

        // Сохраняем выбор
        UserSession session = userSessions.getOrDefault(chatId, new UserSession(chatId));
        session.setSelectedModel(selectedModel);
        userSessions.put(chatId, session);

        // Запускаем генерацию
        startGeneration(chatId, prompt, selectedModel);
    }

    /**
     * Обработка генерации с моделью по умолчанию
     */
    private void handleDefaultGeneration(Long chatId, String prompt) {
        UserSession session = userSessions.get(chatId);
        BotModel selectedModel = (session != null && session.getSelectedModel() != null)
                ? session.getSelectedModel()
                : AVAILABLE_MODELS.get(0); // SD 3.5 по умолчанию

        startGeneration(chatId, prompt, selectedModel);
    }

    /**
     * Запуск процесса генерации
     */
    private void startGeneration(Long chatId, String prompt, BotModel model) {
        // Отправляем сообщение о начале генерации
        Message statusMessage = sendMessageAndGet(chatId,
                "🔄 *Генерация начата*\n\n" +
                        "📝 *Запрос:* `" + truncatePrompt(prompt, 100) + "`\n" +
                        "🎨 *Модель:* " + model.getDisplayName() + "\n" +
                        "⏳ *Ожидайте 15-60 секунд...*\n\n" +
                        "_Это бесплатно благодаря Replicate API_");

        if (statusMessage == null) {
            log.error("Failed to send status message to chat {}", chatId);
            return;
        }

        final Integer statusMessageId = statusMessage.getMessageId();

        // Запускаем генерацию в отдельном потоке
        executorService.submit(() -> {
            try {
                byte[] imageBytes = replicateService.generateImageWithModel(prompt, model.getApiModelName());

                // Удаляем сообщение о статусе
                try {
                    DeleteMessage deleteStatus = new DeleteMessage();
                    deleteStatus.setChatId(chatId.toString());
                    deleteStatus.setMessageId(statusMessageId);
                    execute(deleteStatus);
                } catch (TelegramApiException e) {
                    log.warn("Failed to delete status message: {}", e.getMessage());
                }

                // Отправляем изображение
                sendGeneratedImage(chatId, imageBytes, prompt, model);

                // Обновляем статистику пользователя
                UserSession session = userSessions.getOrDefault(chatId, new UserSession(chatId));
                session.incrementGenerations();
                session.setLastGenerationTime(LocalDateTime.now());
                userSessions.put(chatId, session);

            } catch (Exception e) {
                log.error("Generation failed for chat {}: {}", chatId, e.getMessage(), e);

                // Обновляем сообщение об ошибке
                try {
                    EditMessageText errorMessage = new EditMessageText();
                    errorMessage.setChatId(chatId.toString());
                    errorMessage.setMessageId(statusMessageId);
                    errorMessage.setText("❌ *Генерация не удалась*\n\n" +
                            "📝 Запрос: `" + truncatePrompt(prompt, 100) + "`\n\n" +
                            "🔧 *Ошибка:* `" + e.getMessage() + "`\n\n" +
                            "💡 *Попробуйте:*\n" +
                            "• Изменить запрос\n" +
                            "• Использовать другую модель\n" +
                            "• Подождать несколько минут");
                    errorMessage.setParseMode("Markdown");
                    execute(errorMessage);
                } catch (TelegramApiException ex) {
                    log.error("Failed to send error message: {}", ex.getMessage(), ex);
                }
            }
        });
    }

    /**
     * Отправка сгенерированного изображения
     */
    private void sendGeneratedImage(Long chatId, byte[] imageBytes, String prompt, BotModel model) {
        try {
            SendPhoto photo = new SendPhoto();
            photo.setChatId(chatId.toString());

            InputFile photoFile = new InputFile(
                    new ByteArrayInputStream(imageBytes),
                    "ai_generated_" + System.currentTimeMillis() + ".png"
            );

            photo.setPhoto(photoFile);

            String caption = String.format("""
                    ✅ *Изображение сгенерировано!*
                    
                    📝 *Запрос:* %s
                    🎨 *Модель:* %s
                    🕐 *Время:* %s
                    🆓 *Бесплатно через Replicate API*
                    
                    💡 Используйте /models для смены модели
                    """,
                    truncatePrompt(prompt, 150),
                    model.getDisplayName(),
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            );

            photo.setCaption(caption);
            photo.setParseMode("Markdown");

            execute(photo);
            log.info("Image successfully sent to chat {}", chatId);

        } catch (TelegramApiException e) {
            log.error("Failed to send image: {}", e.getMessage(), e);
            sendMessage(chatId, "❌ Не удалось отправить изображение. Ошибка: " + e.getMessage());
        }
    }

    /**
     * Отправка текстового сообщения (простой вариант)
     */
    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);
        message.setParseMode("Markdown");
        message.setDisableWebPagePreview(true);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}: {}", chatId, e.getMessage(), e);
        }
    }

    /**
     * Отправка текстового сообщения с возвратом Message
     */
    private Message sendMessageAndGet(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);
        message.setParseMode("Markdown");
        message.setDisableWebPagePreview(true);

        try {
            return execute(message); // execute() возвращает Message
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}: {}", chatId, e.getMessage(), e);
            return null;
        }
    }

    /**
     * Ответ на callback запрос
     */
    private void answerCallback(String callbackId, String text) {
        AnswerCallbackQuery answer = new AnswerCallbackQuery();
        answer.setCallbackQueryId(callbackId);
        answer.setText(text);
        answer.setShowAlert(text.startsWith("❌") || text.startsWith("ℹ️"));

        try {
            execute(answer);
        } catch (TelegramApiException e) {
            log.error("Failed to answer callback: {}", e.getMessage(), e);
        }
    }

    /**
     * Обрезка длинного промпта
     */
    private String truncatePrompt(String prompt, int maxLength) {
        if (prompt == null) return "";
        if (prompt.length() <= maxLength) {
            return prompt;
        }
        return prompt.substring(0, maxLength - 3) + "...";
    }

    @Override
    public String getBotUsername() {
        return telegramProperties.getUsername();
    }

    @Override
    public String getBotToken() {
        return telegramProperties.getToken();
    }

    /**
     * Внутренний класс для хранения сессии пользователя
     */
    private static class UserSession {
        private final Long chatId;
        private BotModel selectedModel;
        private int generationsCount;
        private LocalDateTime lastGenerationTime;

        public UserSession(Long chatId) {
            this.chatId = chatId;
            this.generationsCount = 0;
            this.lastGenerationTime = LocalDateTime.now();
        }

        public void setSelectedModel(BotModel model) {
            this.selectedModel = model;
        }

        public BotModel getSelectedModel() {
            return selectedModel;
        }

        public void incrementGenerations() {
            this.generationsCount++;
        }

        public void setLastGenerationTime(LocalDateTime time) {
            this.lastGenerationTime = time;
        }
    }

    /**
     * Внутренний класс для описания модели
     */
    private static class BotModel {
        private final String key;
        private final String displayName;
        private final String apiModelName;
        private final String description;

        public BotModel(String key, String displayName, String apiModelName, String description) {
            this.key = key;
            this.displayName = displayName;
            this.apiModelName = apiModelName;
            this.description = description;
        }

        public String getKey() { return key; }
        public String getDisplayName() { return displayName; }
        public String getApiModelName() { return apiModelName; }
        public String getDescription() { return description; }
    }
}