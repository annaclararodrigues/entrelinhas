package com.entrelinhas.auth.web;

import java.time.Duration;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import com.entrelinhas.auth.domain.RefreshTokenProperties;

/**
 * Out of JavaScript's reach (httpOnly) and sent only to the auth routes of this same site
 * (SameSite=Strict, Path=/api/auth), which contains both XSS and CSRF (ADR 005).
 */
@Component
@RequiredArgsConstructor
class RefreshTokenCookie {

	static final String NAME = "refresh_token";

	private final RefreshTokenProperties properties;

	String create(String refreshToken) {
		return build(refreshToken, properties.ttl());
	}

	String clear() {
		return build("", Duration.ZERO);
	}

	private static String build(String value, Duration maxAge) {
		return ResponseCookie.from(NAME, value)
			.httpOnly(true)
			.secure(true)
			.sameSite("Strict")
			.path("/api/auth")
			.maxAge(maxAge)
			.build()
			.toString();
	}

}
