package com.entrelinhas.auth.web;

import java.net.URI;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.entrelinhas.auth.domain.AuthService;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@PostMapping("/register")
	@Operation(summary = "Create an account and log in")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		AuthResponse response = AuthResponse
			.from(authService.register(request.name(), request.email(), request.password()));
		return ResponseEntity.created(URI.create("/api/readers/me")).body(response);
	}

	@PostMapping("/login")
	@Operation(summary = "Log in with email and password")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return AuthResponse.from(authService.login(request.email(), request.password()));
	}

}
