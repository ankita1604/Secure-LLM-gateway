package io.github.ankita1604.gateway;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under "gateway." in application.properties. A bad value stops the app at startup.
 *
 * @param blockScore   prompts and answers with this score or higher are blocked
 * @param auditHashKey secret used to hash prompts for the audit log
 */
@Validated
@ConfigurationProperties("gateway")
public record GatewayProperties(
        @Min(1) @Max(100) int blockScore,
        @Size(min = 32, message = "must be at least 32 characters") String auditHashKey) {
}
