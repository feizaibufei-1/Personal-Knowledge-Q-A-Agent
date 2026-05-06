package com.personal.knowledge.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "document")
public class DocumentConfig {
    private int chunkSize;
    private int chunkOverlap;
    private String uploadDir;
}
