package org.replicatebot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
public class GenerationStatusResponse {
    @JsonProperty("generations_by_pk")
    private GenerationDetails generationDetails;

    @Data
    public static class GenerationDetails {
        @JsonProperty("id")
        private String id;

        @JsonProperty("status")
        private String status;

        @JsonProperty("generated_images")
        private List<GeneratedImage> generatedImages;

        @JsonProperty("failure_reason")
        private String failureReason;
    }

    @Data
    public static class GeneratedImage {
        @JsonProperty("id")
        private String id;

        @JsonProperty("url")
        private String url;

        @JsonProperty("nsfw")
        private Boolean nsfw;

        @JsonProperty("likeCount")
        private Integer likeCount;
    }
}
