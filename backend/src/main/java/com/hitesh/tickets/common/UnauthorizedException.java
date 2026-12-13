package com.hitesh.tickets.common;

/** Thrown when authentication fails due to missing, invalid, or expired credentials (HTTP 401). */
public class UnauthorizedException extends RuntimeException {

	public UnauthorizedException(String message) {
		super(message);
	}

}
