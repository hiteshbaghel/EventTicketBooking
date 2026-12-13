package com.hitesh.tickets.event.dto;

import com.hitesh.tickets.event.Event;
import com.hitesh.tickets.event.EventCategory;
import java.math.BigDecimal;
import java.time.Instant;

/** Public API representation of an event. */
public record EventResponse(
		Long id,
		String eventCode,
		String name,
		String venue,
		EventCategory category,
		Instant startsAt,
		BigDecimal price,
		int seatsAvailable) {

	public static EventResponse from(Event event) {
		return new EventResponse(
			event.getId(),
			event.getEventCode(),
			event.getName(),
			event.getVenue(),
			event.getCategory(),
			event.getStartsAt(),
			event.getPrice(),
			event.getSeatsAvailable());
	}

}
