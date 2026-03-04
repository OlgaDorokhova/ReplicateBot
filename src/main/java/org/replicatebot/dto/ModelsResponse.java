package org.replicatebot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class ModelsResponse {
    private List<Model> results;

    @Data
    public static class Model {
        private String url;
        private String owner;
        private String name;
        private String description;
        private String visibility;

        @JsonProperty("run_count")
        private Long runCount;

        @JsonProperty("cover_image_url")
        private String coverImageUrl;

        @JsonProperty("default_example")
        private Object defaultExample;
    }
}
