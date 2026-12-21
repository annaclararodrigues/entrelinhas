package com.entrelinhas.auth.domain;

import org.springframework.http.HttpStatus;

import com.entrelinhas.shared.error.BusinessException;

public class InvalidCredentialsException extends BusinessException {

	public InvalidCredentialsException() {
		super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
	}

}
