package com.hitesh.tickets;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@TestPropertySource(properties = {
	"app.jwt.secret=test-only-jwt-secret-key-at-least-32-bytes-long",
	"app.jwt.expiration-ms=3600000",
	"app.admin.email=admin@example.com",
	"app.admin.password=admin-test-pass"
})
public abstract class AbstractIntegrationTest {

	@ServiceConnection
	static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

	static {
		postgres.start();
	}

}
