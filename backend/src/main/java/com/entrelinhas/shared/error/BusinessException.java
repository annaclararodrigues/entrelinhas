package com.entrelinhas.shared.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * A business rule was broken. Becomes a Problem Details response with a stable
 * {@code code}, so the frontend can show its own message (in Portuguese) without parsing
 * the English {@code detail}.
 */
@Getter
public abstract class BusinessException extends RuntimeException {

	private final HttpStatus status;

	private final String code;

	private final String field;

	protected BusinessException(HttpStatus status, String code, String detail) {
		this(status, code, detail, null);
	}

	protected BusinessException(HttpStatus status, String code, String detail, String field) {
		super(detail);
		this.status = status;
		this.code = code;
		this.field = field;
	}

}
