package com.entrelinhas.auth.domain;

public enum RevocationReason {

	/** Replaced by a new token in the same family (RN08). */
	ROTATED,

	/** The reader logged out on that device (RN10). */
	LOGOUT,

	/** A replaced token was presented again, so the whole family was revoked (RN09). */
	REUSE

}
