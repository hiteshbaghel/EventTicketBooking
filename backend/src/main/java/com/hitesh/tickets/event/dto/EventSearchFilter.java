package com.hitesh.tickets.event.dto;

import com.hitesh.tickets.event.EventCategory;
import java.math.BigDecimal;
import java.time.Instant;

/** Filter parameters for searching upcoming events. */
public record EventSearchFilter(
		String name,
		String venue,
		EventCategory category,
		Instant from,
		Instant to,
		BigDecimal minPrice,
		BigDecimal maxPrice) {
}
