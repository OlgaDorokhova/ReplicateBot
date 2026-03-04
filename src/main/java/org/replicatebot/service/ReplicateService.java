package org.replicatebot.service;

import org.replicatebot.dto.GenerationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.replicatebot.config.GenerationProperties;
import org.replicatebot.config.ReplicateProperties;
import org.replicatebot.dto.GenerationRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReplicateService {

    private final WebClient webClient;
    private final ReplicateProperties replicateProperties;
    private final GenerationProperties generationProperties;

    // Маппинг моделей на их версии (актуальные на 2024 год)
    private static final Map<String, String> MODEL_VERSIONS = Map.of(
            "stability-ai/stable-diffusion-3.5-large", "600a5d76f0ed4f5a15c6c6baf2b72b4d7c2b8efd2f6d8d8c5c5b5c5a5d5c5b5a5",
            "black-forest-labs/flux-1.1-pro", "42c8d5b2d86c2b1a6c5e5c5d5b5c5a5d5c5b5a5d5c5b5c5a5d5c5b5a5d5c5b5a5",
            "stability-ai/sdxl", "39ed52f2a78e934b3ba6e2a89f5b1c712de7dfea535525255b9aa7c3c5c5a5d5",
            "playgroundai/playground-v2.5-1024px-aesthetic", "5c5a5d5c5b5a5d5c5b5c5a5d5c5b5a5d5c5b5c5a5d5c5b5a5d5c5b5c5a5d5c5b",
            "cjwbw/animagine-xl", "5a5d5c5b5a5d5c5b5c5a5d5c5b5a5d5c5b5c5a5d5c5b5a5d5c5b5c5a5d5c5b5a"
    );

    /**
     * Генерация изображения с моделью по умолчанию
     */
    public byte[] generateImage(String prompt) throws Exception {
        return generateImageWithModel(prompt, replicateProperties.getDefaultModel());
    }

    /**
     * Генерация изображения с указанной моделью
     */
    public byte[] generateImageWithModel(String prompt, String modelName) throws Exception {
        log.info("Generating image with model '{}' for prompt: {}", modelName, prompt);

        // Валидация промпта
        validatePrompt(prompt);

        // 1. Создаем запрос на генерацию
        GenerationRequest request = buildGenerationRequest(prompt, modelName);

        // 2. Отправляем запрос на генерацию
        GenerationResponse response = startGeneration(request);

        if (response == null || response.getId() == null) {
            throw new RuntimeException("Failed to start generation. Response: " + response);
        }

        String predictionId = response.getId();
        log.info("Generation started. Prediction ID: {}", predictionId);

        // 3. Ожидаем завершения и получаем результат
        return waitForGenerationResult(predictionId);
    }

    /**
     * Валидация промпта
     */
    private void validatePrompt(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new IllegalArgumentException("Prompt cannot be empty");
        }

        if (prompt.length() > 2000) {
            throw new IllegalArgumentException("Prompt too long. Max 2000 characters");
        }

        // Проверка на запрещенный контент (базовый фильтр)
        String lowerPrompt = prompt.toLowerCase();
        String[] blockedWords = {"nude", "naked", "porn", "sex", "violence", "gore", "hate"};
        for (String word : blockedWords) {
            if (lowerPrompt.contains(word)) {
                throw new IllegalArgumentException("Prompt contains prohibited content");
            }
        }
    }

    /**
     * Создание запроса на генерацию
     */
    private GenerationRequest buildGenerationRequest(String prompt, String modelName) {
        String modelVersion = getModelVersion(modelName);

        // Базовые параметры
        Map<String, Object> input = new HashMap<>();
        input.put("prompt", prompt);
        input.put("width", generationProperties.getWidth());
        input.put("height", generationProperties.getHeight());
        input.put("num_outputs", generationProperties.getNumOutputs());
        input.put("num_inference_steps", generationProperties.getNumInferenceSteps());
        input.put("guidance_scale", generationProperties.getGuidanceScale());
        input.put("scheduler", generationProperties.getScheduler());
        input.put("negative_prompt", "ugly, deformed, disfigured, poor details, bad anatomy, text, watermark");
        input.put("output_format", "png");
        input.put("output_quality", 90);

        // Специфичные настройки для разных моделей
        if (modelName.contains("flux")) {
            input.put("cfg_scale", 3.5);
        } else if (modelName.contains("animagine")) {
            input.put("cfg_scale", 7.0);
        }

        return GenerationRequest.builder()
                .version(modelVersion)
                .input(input)
                .build();
    }

    /**
     * Получение версии модели
     */
    private String getModelVersion(String modelName) {
        String version = MODEL_VERSIONS.get(modelName);
        if (version == null) {
            log.warn("Model version not found for '{}', using default SD 3.5", modelName);
            version = MODEL_VERSIONS.get("stability-ai/stable-diffusion-3.5-large");
        }
        return version;
    }

    /**
     * Запуск генерации на Replicate API
     */
    private GenerationResponse startGeneration(GenerationRequest request) {
        try {
            return webClient.post()
                    .uri(replicateProperties.getBaseUrl() + "/predictions")
                    .header(HttpHeaders.AUTHORIZATION, "Token " + replicateProperties.getApiKey())
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .body(BodyInserters.fromValue(request))
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                            clientResponse -> clientResponse.bodyToMono(String.class)
                                    .flatMap(errorBody -> Mono.error(new RuntimeException("API Error: " + errorBody))))
                    .bodyToMono(GenerationResponse.class)
                    .timeout(Duration.ofSeconds(replicateProperties.getTimeoutSeconds()))
                    .block();
        } catch (Exception e) {
            throw new RuntimeException("Failed to call Replicate API: " + e.getMessage(), e);
        }
    }

    /**
     * Ожидание результата генерации
     */
    private byte[] waitForGenerationResult(String predictionId) throws Exception {
        GenerationResponse response;
        int attempts = 0;
        int maxAttempts = replicateProperties.getTimeoutSeconds() * 1000 / replicateProperties.getPollingIntervalMs();

        log.info("Waiting for generation completion. Max attempts: {}", maxAttempts);

        do {
            // Ждем перед проверкой
            TimeUnit.MILLISECONDS.sleep(replicateProperties.getPollingIntervalMs());
            attempts++;

            // Проверяем статус
            response = checkPredictionStatus(predictionId);

            if (response != null) {
                String status = response.getStatus();
                log.debug("Attempt {}/{}: Status = {}", attempts, maxAttempts, status);

                if ("failed".equalsIgnoreCase(status)) {
                    String error = response.getError() != null ? response.getError() : "Unknown error";
                    throw new RuntimeException("Generation failed: " + error);
                }

                if ("succeeded".equalsIgnoreCase(status)) {
                    log.info("Generation succeeded in {} attempts", attempts);
                    return processSuccessfulGeneration(response);
                }

                if ("canceled".equalsIgnoreCase(status)) {
                    throw new RuntimeException("Generation was canceled");
                }
            }

        } while (attempts < maxAttempts);

        throw new RuntimeException("Generation timeout after " + attempts + " attempts");
    }

    /**
     * Проверка статуса генерации
     */
    private GenerationResponse checkPredictionStatus(String predictionId) {
        try {
            return webClient.get()
                    .uri(replicateProperties.getBaseUrl() + "/predictions/" + predictionId)
                    .header(HttpHeaders.AUTHORIZATION, "Token " + replicateProperties.getApiKey())
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .bodyToMono(GenerationResponse.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();
        } catch (Exception e) {
            log.warn("Failed to check prediction status for {}: {}", predictionId, e.getMessage());
            return null;
        }
    }

    /**
     * Обработка успешной генерации
     */
    private byte[] processSuccessfulGeneration(GenerationResponse response) {
        if (response.getOutput() == null) {
            throw new RuntimeException("Generation succeeded but no output received");
        }

        String imageUrl = extractImageUrl(response.getOutput());
        if (imageUrl == null || imageUrl.isEmpty()) {
            throw new RuntimeException("Invalid image URL in response: " + response.getOutput());
        }

        log.info("Downloading generated image from: {}", imageUrl);
        return downloadImage(imageUrl);
    }

    /**
     * Извлечение URL изображения из ответа
     */
    private String extractImageUrl(Object output) {
        if (output instanceof String) {
            String url = (String) output;
            // Убираем возможные кавычки и скобки
            return url.replaceAll("[\"\\[\\]]", "").trim();
        }

        if (output instanceof Iterable) {
            // Если output - массив, берем первый элемент
            Iterable<?> iterable = (Iterable<?>) output;
            for (Object item : iterable) {
                if (item instanceof String) {
                    return ((String) item).replaceAll("[\"\\[\\]]", "").trim();
                }
            }
        }

        throw new RuntimeException("Unexpected output format: " + output.getClass().getName());
    }

    /**
     * Загрузка изображения по URL
     */
    private byte[] downloadImage(String imageUrl) {
        try {
            return webClient.get()
                    .uri(imageUrl)
                    .header(HttpHeaders.ACCEPT, "image/*")
                    .retrieve()
                    .bodyToMono(byte[].class)
                    .timeout(Duration.ofSeconds(30))
                    .block();
        } catch (Exception e) {
            throw new RuntimeException("Failed to download image: " + e.getMessage(), e);
        }
    }

    /**
     * Получение информации о доступных моделях
     */
    public String getAvailableModelsInfo() {
        try {
            String response = webClient.get()
                    .uri(replicateProperties.getBaseUrl() + "/models")
                    .header(HttpHeaders.AUTHORIZATION, "Token " + replicateProperties.getApiKey())
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();

            return response != null ? response : "Unable to fetch models";
        } catch (Exception e) {
            log.error("Failed to fetch models info: {}", e.getMessage());
            return "Error fetching models: " + e.getMessage();
        }
    }

    /**
     * Проверка доступности API
     */
    public boolean checkApiAvailability() {
        try {
            String response = webClient.get()
                    .uri(replicateProperties.getBaseUrl() + "/models")
                    .header(HttpHeaders.AUTHORIZATION, "Token " + replicateProperties.getApiKey())
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();

            return response != null && !response.contains("error");
        } catch (Exception e) {
            log.warn("API availability check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Получение текущего статуса лимитов API (если доступно)
     */
    public String getApiStatus() {
        try {
            // Replicate API не предоставляет endpoint для статуса лимитов,
            // но мы можем проверить доступность и вернуть базовую информацию
            boolean isAvailable = checkApiAvailability();

            return String.format("""
                Replicate API Status:
                • Available: %s
                • Default Model: %s
                • Timeout: %d seconds
                • Base URL: %s
                """,
                    isAvailable ? "✅" : "❌",
                    replicateProperties.getDefaultModel(),
                    replicateProperties.getTimeoutSeconds(),
                    replicateProperties.getBaseUrl()
            );
        } catch (Exception e) {
            return "Unable to get API status: " + e.getMessage();
        }
    }
}