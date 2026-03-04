package org.replicatebot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import java.util.Map;
@Data
@Builder
@AllArgsConstructor
public class GenerationRequest {
    private String version;

    @JsonProperty("input")
    private Map<String, Object> input;

    // Конструктор по умолчанию
    public GenerationRequest() {
    }

    // Конструктор для быстрого создания
    public static GenerationRequest createDefault(String prompt) {
        return GenerationRequest.builder()
                .version("stability-ai/stable-diffusion-3.5-large:600a5d76f0ed4f5a15c6c6baf2b72b4d7c2b8efd2f6d8d8c5c5b5c5a5d5c5b5a5")
                .input(Map.of(
                        "prompt", prompt,
                        "width", 1024,
                        "height", 1024,
                        "num_outputs", 1,
                        "num_inference_steps", 30
                ))
                .build();
    }
}