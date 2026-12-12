package com.entrelinhas.auth.domain;

import com.entrelinhas.reader.domain.ReaderModel;

/** A started session: the access token and the reader it belongs to. */
public record AuthSession(AccessToken accessToken, ReaderModel reader) {
}
