package com.hitesh.tickets.auth;

/** Authenticated user principal extracted from a verified JWT. */
public record AuthenticatedUser(Long id, String email, Role role) {
}
