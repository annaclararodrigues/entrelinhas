package com.entrelinhas.auth;

import jakarta.validation.constraints.NotBlank;

import com.entrelinhas.reader.EmailNormalizer;

public record LoginRequest(@NotBlank String email, @NotBlank String password) {

	public LoginRequest {
		email = EmailNormalizer.normalize(email);
	}

}
