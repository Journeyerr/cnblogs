package com.example.stocknote.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    private String secret;
    private long accessTtlSeconds = 7200;
    private long refreshTtlSeconds = 604800;
    private String issuer = "stocknote";
}
