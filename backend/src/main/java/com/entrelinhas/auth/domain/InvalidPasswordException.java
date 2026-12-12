package com.entrelinhas.auth.domain;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import com.entrelinhas.shared.error.BusinessException;

@Getter
public class InvalidPasswordException extends BusinessException {

	private final PasswordViolation violation;

	public InvalidPasswordException(PasswordViolation violation) {
		super(HttpStatus.BAD_REQUEST, violation.getCode(), violation.getDetail(), "password");
		this.violation = violation;
	}

}
