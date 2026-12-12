package com.entrelinhas.reader.domain;

import java.util.Locale;

/** Provider-specific rules (Gmail dots, "+tag") are deliberately not applied. */
public final class EmailNormalizer {

	private EmailNormalizer() {
	}

	public static String normalize(String email) {
		return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
	}

}
