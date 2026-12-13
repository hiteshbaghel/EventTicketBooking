package com.hitesh.tickets.auth;

import java.time.Clock;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotently seeds the initial ADMIN account from environment variables on startup so
 * self-registration can remain locked to Role.USER.
 */
@Component
public class AdminSeeder implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final Clock clock;
	private final String adminEmail;
	private final String adminPassword;

	public AdminSeeder(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			Clock clock,
			@Value("${app.admin.email:}") String adminEmail,
			@Value("${app.admin.password:}") String adminPassword) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.clock = clock;
		this.adminEmail = adminEmail;
		this.adminPassword = adminPassword;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (adminEmail.isBlank() || adminPassword.isBlank()) {
			return;
		}
		String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			return;
		}
		userRepository.save(new User(
			"Admin",
			normalizedEmail,
			passwordEncoder.encode(adminPassword),
			Role.ADMIN,
			clock.instant()));
	}

}
