package com.entrelinhas.auth.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PasswordViolation {

	TOO_SHORT("PASSWORD_TOO_SHORT", "Password must have at least 15 characters"),
	TOO_LONG("PASSWORD_TOO_LONG", "Password must have at most 64 characters and 72 bytes"),
	TOO_COMMON("PASSWORD_TOO_COMMON", "Password is too common"),
	CONTAINS_PERSONAL_DATA("PASSWORD_CONTAINS_PERSONAL_DATA",
			"Password must not contain the service name or your email"),
	PREDICTABLE("PASSWORD_PREDICTABLE", "Password must not be a repetition or a sequence");

	private final String code;

	private final String detail;

}
