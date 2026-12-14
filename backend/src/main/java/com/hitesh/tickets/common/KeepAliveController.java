package com.hitesh.tickets.common;

import java.time.Clock;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public keep-alive endpoint invoked periodically to prevent idle backend spin-down. */
@RestController
public class KeepAliveController {

	private final Clock clock;

	public KeepAliveController(Clock clock) {
		this.clock = clock;
	}

	@GetMapping("/api/ping")
	public ResponseEntity<Map<String, String>> ping() {
		return ResponseEntity.ok(Map.of(
			"status", "ALIVE",
			"timestamp", clock.instant().toString()));
	}

}
