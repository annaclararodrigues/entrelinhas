package com.entrelinhas.auth.web;

import jakarta.validation.constraints.NotBlank;

import com.entrelinhas.reader.domain.EmailNormalizer;

public record LoginRequest(@NotBlank String email, @NotBlank String password) {

	public LoginRequest {
		email = EmailNormalizer.normalize(email);
	}

}
