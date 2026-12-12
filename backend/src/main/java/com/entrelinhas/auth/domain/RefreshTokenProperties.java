package com.entrelinhas.auth.domain;

import java.time.Duration;

import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.refresh-token")
public record RefreshTokenProperties(@NotNull Duration ttl, @NotNull Duration reuseGracePeriod) {
}
