package com.hitesh.tickets.auth;

import com.hitesh.tickets.auth.dto.AuthResponse;
import com.hitesh.tickets.auth.dto.RegisterRequest;
import com.hitesh.tickets.common.ConflictException;
import java.time.Clock;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final TokenIssuer tokenIssuer;
	private final Clock clock;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			TokenIssuer tokenIssuer,
			Clock clock) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.tokenIssuer = tokenIssuer;
		this.clock = clock;
	}

	/** Registers a new standard USER with normalized email and BCrypt-hashed password. */
	@Transactional
	public AuthResponse register(RegisterRequest request) {
		// Normalize email to match the case-insensitive unique index (ux_users_email).
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new ConflictException("Email already registered");
		}
		// Always assign Role.USER on self-registration; ADMIN is seeded via env vars only.
		User user = new User(
			request.name().trim(),
			normalizedEmail,
			passwordEncoder.encode(request.password()),
			Role.USER,
			clock.instant());
		User saved = userRepository.save(user);
		return new AuthResponse(tokenIssuer.issue(saved), saved.getName(), saved.getEmail(), saved.getRole());
	}

}
