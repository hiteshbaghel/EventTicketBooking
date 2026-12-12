package com.hitesh.tickets.auth;

/** Abstraction for issuing auth tokens so AuthService stays decoupled from JWT libraries. */
public interface TokenIssuer {

	String issue(User user);

}
