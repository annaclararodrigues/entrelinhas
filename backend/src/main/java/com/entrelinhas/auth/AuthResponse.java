package com.entrelinhas.auth;

import com.entrelinhas.reader.ReaderResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, ReaderResponse reader) {

	static AuthResponse of(AccessToken token, ReaderResponse reader) {
		return new AuthResponse(token.value(), "Bearer", token.expiresInSeconds(), reader);
	}

}
