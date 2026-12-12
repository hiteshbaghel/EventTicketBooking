package com.hitesh.tickets.common;

/** Thrown when an operation violates a uniqueness or state-transition business rule (HTTP 409). */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}

}
