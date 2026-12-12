package com.entrelinhas.auth.domain;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import com.entrelinhas.shared.error.BusinessException;

@Getter
public class InvalidRefreshTokenException extends BusinessException {

	private final boolean recentlyReplaced;

	public InvalidRefreshTokenException(boolean recentlyReplaced) {
		super(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "The session is invalid or has expired");
		this.recentlyReplaced = recentlyReplaced;
	}

}
