package com.hitesh.tickets.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Assigns a correlation ID to every request via MDC and X-Request-Id and emits a structured,
 * secret-free HTTP summary log on request completion.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

	public static final String REQUEST_ID_HEADER = "X-Request-Id";
	public static final String MDC_KEY = "requestId";
	private static final int MAX_REQUEST_ID_LENGTH = 40;
	private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);

	/** Returns the active MDC request ID or generates a fallback ID outside HTTP filter scope. */
	public static String currentOrGenerate() {
		String requestId = MDC.get(MDC_KEY);
		return (requestId != null && !requestId.isBlank()) ? requestId : UUID.randomUUID().toString();
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String requestId = resolveRequestId(request.getHeader(REQUEST_ID_HEADER));
		long startNanos = System.nanoTime();

		MDC.put(MDC_KEY, requestId);
		response.setHeader(REQUEST_ID_HEADER, requestId);
		try {
			filterChain.doFilter(request, response);
		} finally {
			long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
			// Log only method, URI path, status, duration, and requestId; never headers or bodies.
			log.info(
				"http_request method={} path={} status={} durationMs={} requestId={}",
				sanitize(request.getMethod()),
				sanitize(request.getRequestURI()),
				response.getStatus(),
				durationMs,
				requestId);
			// Clear MDC on thread reuse to prevent leaking request IDs across requests.
			MDC.remove(MDC_KEY);
		}
	}

	private static String resolveRequestId(String incoming) {
		if (incoming == null || incoming.isBlank()) {
			return UUID.randomUUID().toString();
		}
		String sanitized = sanitize(incoming).trim();
		if (sanitized.isEmpty()) {
			return UUID.randomUUID().toString();
		}
		return sanitized.length() > MAX_REQUEST_ID_LENGTH
			? sanitized.substring(0, MAX_REQUEST_ID_LENGTH)
			: sanitized;
	}

	private static String sanitize(String value) {
		return value == null ? "" : value.replaceAll("[\\r\\n\\t]", "_");
	}

}
