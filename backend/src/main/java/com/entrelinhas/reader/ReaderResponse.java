package com.entrelinhas.reader;

import java.time.Instant;
import java.util.UUID;

public record ReaderResponse(UUID id, String name, String email, Instant createdAt) {

	public static ReaderResponse from(Reader reader) {
		return new ReaderResponse(reader.getId(), reader.getName(), reader.getEmail(), reader.getCreatedAt());
	}

}
