package com.entrelinhas.auth.domain;

import com.entrelinhas.reader.domain.ReaderModel;

/** A started or renewed session. The refresh token never goes in a response body. */
public record AuthSession(AccessToken accessToken, ReaderModel reader, String refreshToken) {
}
