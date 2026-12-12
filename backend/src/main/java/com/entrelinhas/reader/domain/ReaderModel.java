package com.entrelinhas.reader.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * What services hand out instead of the entity: a plain copy, so nothing is lazily loaded
 * after the transaction ends (open-in-view is off).
 */
public record ReaderModel(UUID id, String name, String email, Instant createdAt) {

	public static ReaderModel from(Reader reader) {
		return new ReaderModel(reader.getId(), reader.getName(), reader.getEmail(), reader.getCreatedAt());
	}

}
