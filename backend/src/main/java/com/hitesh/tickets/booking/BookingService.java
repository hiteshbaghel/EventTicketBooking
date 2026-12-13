package com.hitesh.tickets.booking;

import com.hitesh.tickets.auth.User;
import com.hitesh.tickets.auth.UserRepository;
import com.hitesh.tickets.booking.dto.BookingResponse;
import com.hitesh.tickets.common.NotFoundException;
import com.hitesh.tickets.common.UnauthorizedException;
import com.hitesh.tickets.event.Event;
import com.hitesh.tickets.event.EventRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transactional booking workflows using row-level locking on events. */
@Service
public class BookingService {

	private final BookingRepository bookingRepository;
	private final EventRepository eventRepository;
	private final UserRepository userRepository;
	private final Clock clock;

	public BookingService(
			BookingRepository bookingRepository,
			EventRepository eventRepository,
			UserRepository userRepository,
			Clock clock) {
		this.bookingRepository = bookingRepository;
		this.eventRepository = eventRepository;
		this.userRepository = userRepository;
		this.clock = clock;
	}

	/** Reserves seats under a PESSIMISTIC_WRITE lock and persists a price-snapshotted booking. */
	@Transactional
	public BookingResponse book(Long eventId, Long userId, int tickets) {
		Instant now = clock.instant();
		Event event = eventRepository.findByIdForUpdate(eventId)
			.orElseThrow(() -> new NotFoundException("Event not found"));
		event.reserve(tickets, now);
		User user = userRepository.findById(userId)
			.orElseThrow(() -> new UnauthorizedException("User not found"));
		Booking saved = bookingRepository.save(Booking.confirm(user, event, tickets, now));
		return BookingResponse.from(saved);
	}

}
