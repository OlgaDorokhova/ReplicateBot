package org.replicatebot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "generation")
public class GenerationProperties {
    private Integer width = 1024;
    private Integer height = 1024;
    private Integer numOutputs = 1;
    private Integer numInferenceSteps = 30;
    private Double guidanceScale = 7.5;
    private String scheduler = "DPMSolverMultistep";
}
