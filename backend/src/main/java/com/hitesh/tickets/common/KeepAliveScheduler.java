package com.hitesh.tickets.common;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically pings the public /api/ping endpoint to keep the hosted backend instance active. */
@Component
public class KeepAliveScheduler {

	private static final Logger log = LoggerFactory.getLogger(KeepAliveScheduler.class);
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

	private final HttpClient httpClient;
	private final String targetUrl;

	@Autowired
	public KeepAliveScheduler(@Value("${app.keepalive.url:${RENDER_EXTERNAL_URL:}}") String baseUrl) {
		this(
			HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build(),
			resolveTargetUrl(baseUrl));
	}

	KeepAliveScheduler(HttpClient httpClient, String targetUrl) {
		this.httpClient = httpClient;
		this.targetUrl = targetUrl;
	}

	@Scheduled(
		fixedDelayString = "${app.keepalive.interval-ms:600000}",
		initialDelayString = "${app.keepalive.initial-delay-ms:600000}")
	public void pingSelf() {
		if (targetUrl == null || targetUrl.isBlank()) {
			return;
		}
		try {
			HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(targetUrl))
				.timeout(REQUEST_TIMEOUT)
				.GET()
				.build();
			HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
			log.info("keepalive_ping status={} target={}", response.statusCode(), targetUrl);
		} catch (Exception ex) {
			if (ex instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			log.warn("keepalive_ping_failed target={} error={}", targetUrl, ex.getMessage());
		}
	}

	private static String resolveTargetUrl(String baseUrl) {
		if (baseUrl == null || baseUrl.isBlank()) {
			return "";
		}
		String trimmed = baseUrl.trim().replaceAll("/+$", "");
		return trimmed.endsWith("/api/ping") ? trimmed : trimmed + "/api/ping";
	}

}
