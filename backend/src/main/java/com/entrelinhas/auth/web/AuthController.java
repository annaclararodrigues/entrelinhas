package com.entrelinhas.auth.web;

import java.net.URI;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.entrelinhas.auth.domain.AuthService;
import com.entrelinhas.auth.domain.AuthSession;
import com.entrelinhas.auth.domain.InvalidRefreshTokenException;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	private final RefreshTokenCookie cookie;

	@PostMapping("/register")
	@Operation(summary = "Create an account and log in")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		return withCookie(ResponseEntity.created(URI.create("/api/readers/me")),
				authService.register(request.name(), request.email(), request.password()));
	}

	@PostMapping("/login")
	@Operation(summary = "Log in with email and password")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		return withCookie(ResponseEntity.ok(), authService.login(request.email(), request.password()));
	}

	@PostMapping("/refresh")
	@Operation(summary = "Get a new access token using the refresh token cookie")
	public ResponseEntity<AuthResponse> refresh(
			@CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken) {
		return withCookie(ResponseEntity.ok(), authService.refresh(refreshToken));
	}

	@PostMapping("/logout")
	@Operation(summary = "End the session on this device")
	public ResponseEntity<Void> logout(
			@CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken) {
		authService.logout(refreshToken);
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.clear()).build();
	}

	// Handled here and not in GlobalExceptionHandler: the response may need to clear the
	// cookie
	@ExceptionHandler(InvalidRefreshTokenException.class)
	ResponseEntity<ProblemDetail> handleInvalidRefreshToken(InvalidRefreshTokenException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
		problem.setProperty("code", ex.getCode());
		ResponseEntity.BodyBuilder response = ResponseEntity.status(ex.getStatus());
		// After a race the browser may already hold the newer cookie, so it is kept
		if (!ex.isRecentlyReplaced()) {
			response.header(HttpHeaders.SET_COOKIE, cookie.clear());
		}
		return response.body(problem);
	}

	private ResponseEntity<AuthResponse> withCookie(ResponseEntity.BodyBuilder response, AuthSession session) {
		return response.header(HttpHeaders.SET_COOKIE, cookie.create(session.refreshToken()))
			.body(AuthResponse.from(session));
	}

}
