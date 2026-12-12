package com.entrelinhas.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.entrelinhas.reader.domain.EmailNormalizer;

/**
 * The password rules depend on the email, so they live in
 * {@link com.entrelinhas.auth.domain.PasswordPolicy}.
 */
public record RegisterRequest(@NotBlank @Size(min = 2, max = 100) String name,
		@NotBlank @Email @Size(max = 254) String email, @NotNull String password) {

	public RegisterRequest {
		// Before validation, so surrounding spaces do not count toward the limits
		name = name == null ? null : name.strip();
		email = EmailNormalizer.normalize(email);
	}

}
