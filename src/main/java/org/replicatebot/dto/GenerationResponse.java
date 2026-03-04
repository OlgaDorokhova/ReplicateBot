package org.replicatebot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class GenerationResponse {
    private String id;
    private String status;
    private String output;

    @JsonProperty("error")
    private String error;

    @JsonProperty("urls")
    private Urls urls;

    @Data
    public static class Urls {
        private String get;
        private String cancel;
    }
}

