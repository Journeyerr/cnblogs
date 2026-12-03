package com.example.stocknote.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String uploadDir;

    private String ossEndpoint;
    private String ossBucket;
    private String ossAccessKeyId;
    private String ossAccessKeySecret;
    private String ossPublicDomain;

    private String deepseekApiKey;
    private String deepseekBaseUrl;
    private String deepseekModel;
}
