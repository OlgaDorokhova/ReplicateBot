package org.replicatebot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.replicate")
public class ReplicateProperties {
    private String apiKey;
    private String baseUrl = "https://api.replicate.com/v1";
    private String defaultModel = "stability-ai/stable-diffusion-3.5-large";
    private Integer timeoutSeconds = 180;
    private Integer pollingIntervalMs = 2000;
}
