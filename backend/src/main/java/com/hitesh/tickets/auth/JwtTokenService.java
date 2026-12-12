package com.hitesh.tickets.auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Issues HMAC-SHA256 signed JWTs carrying user ID and role claims. */
@Service
public class JwtTokenService implements TokenIssuer {

	private final SecretKey key;
	private final long expirationMs;
	private final Clock clock;

	public JwtTokenService(
			@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.expiration-ms}") long expirationMs,
			Clock clock) {
		this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.expirationMs = expirationMs;
		this.clock = clock;
	}

	@Override
	public String issue(User user) {
		Instant now = clock.instant();
		return Jwts.builder()
			.subject(user.getEmail())
			.claim("uid", user.getId())
			.claim("role", user.getRole().name())
			.issuedAt(Date.from(now))
			.expiration(Date.from(now.plusMillis(expirationMs)))
			.signWith(key)
			.compact();
	}

}
