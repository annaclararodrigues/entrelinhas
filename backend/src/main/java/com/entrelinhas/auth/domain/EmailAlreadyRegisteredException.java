package com.entrelinhas.auth.domain;

import org.springframework.http.HttpStatus;

import com.entrelinhas.shared.error.BusinessException;

public class EmailAlreadyRegisteredException extends BusinessException {

	public EmailAlreadyRegisteredException() {
		super(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "Email is already registered", "email");
	}

}
