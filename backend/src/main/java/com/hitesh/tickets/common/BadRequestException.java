package com.hitesh.tickets.common;

/** Thrown when query parameters or inputs violate request validation rules (HTTP 400). */
public class BadRequestException extends RuntimeException {

	public BadRequestException(String message) {
		super(message);
	}

}
