package com.hitesh.tickets.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Assigns a correlation ID to every request via MDC and X-Request-Id so logs and error
 * responses can be traced end to end.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

	public static final String REQUEST_ID_HEADER = "X-Request-Id";
	public static final String MDC_KEY = "requestId";

	/** Returns the active MDC request ID or generates a fallback ID outside HTTP filter scope. */
	public static String currentOrGenerate() {
		String requestId = MDC.get(MDC_KEY);
		return (requestId != null && !requestId.isBlank()) ? requestId : UUID.randomUUID().toString();
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String incoming = request.getHeader(REQUEST_ID_HEADER);
		String requestId = (incoming != null && !incoming.isBlank()) ? incoming.trim() : UUID.randomUUID().toString();

		MDC.put(MDC_KEY, requestId);
		response.setHeader(REQUEST_ID_HEADER, requestId);
		try {
			filterChain.doFilter(request, response);
		} finally {
			// Clear MDC on thread reuse to prevent leaking request IDs across requests.
			MDC.remove(MDC_KEY);
		}
	}

}
