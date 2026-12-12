package com.entrelinhas.auth.web;

import com.entrelinhas.auth.domain.AuthSession;
import com.entrelinhas.reader.web.ReaderResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, ReaderResponse reader) {

	public static AuthResponse from(AuthSession session) {
		return new AuthResponse(session.accessToken().value(), "Bearer", session.accessToken().expiresInSeconds(),
				ReaderResponse.from(session.reader()));
	}

}
