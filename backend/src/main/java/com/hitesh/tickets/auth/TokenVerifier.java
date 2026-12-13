package com.hitesh.tickets.auth;

import java.util.Optional;

/** Verifies bearer tokens and extracts the authenticated principal. */
public interface TokenVerifier {

	Optional<AuthenticatedUser> verify(String token);

}
