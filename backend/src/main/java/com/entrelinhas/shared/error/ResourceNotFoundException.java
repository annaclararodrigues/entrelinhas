package com.entrelinhas.shared.error;

/**
 * Thrown when a requested resource does not exist. Mapped to 404 by
 * {@link GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String resource, Object id) {
		super("%s %s not found".formatted(resource, id));
	}

}
