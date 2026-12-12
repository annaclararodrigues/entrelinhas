package com.entrelinhas.reader.web;

import java.time.Instant;
import java.util.UUID;

import com.entrelinhas.reader.domain.ReaderModel;

public record ReaderResponse(UUID id, String name, String email, Instant createdAt) {

	public static ReaderResponse from(ReaderModel reader) {
		return new ReaderResponse(reader.id(), reader.name(), reader.email(), reader.createdAt());
	}

}
