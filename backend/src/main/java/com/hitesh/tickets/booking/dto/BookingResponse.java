package com.hitesh.tickets.booking.dto;

import com.hitesh.tickets.booking.Booking;
import com.hitesh.tickets.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** Public API representation of a booking. */
public record BookingResponse(
		Long id,
		Long eventId,
		String eventCode,
		String eventName,
		int tickets,
		BigDecimal totalPrice,
		BookingStatus status,
		Instant bookedAt,
		Instant cancelledAt) {

	public static BookingResponse from(Booking booking) {
		return new BookingResponse(
			booking.getId(),
			booking.getEvent().getId(),
			booking.getEvent().getEventCode(),
			booking.getEvent().getName(),
			booking.getTickets(),
			booking.getTotalPrice(),
			booking.getStatus(),
			booking.getBookedAt(),
			booking.getCancelledAt());
	}

}
