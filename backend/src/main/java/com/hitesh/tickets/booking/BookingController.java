package com.hitesh.tickets.booking;

import com.hitesh.tickets.auth.AuthenticatedUser;
import com.hitesh.tickets.booking.dto.BookRequest;
import com.hitesh.tickets.booking.dto.BookingResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Exposes ticket booking endpoints for authenticated users. */
@RestController
public class BookingController {

	private final BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	@PostMapping("/api/events/{id}/book")
	public ResponseEntity<BookingResponse> book(
			@PathVariable Long id,
			@AuthenticationPrincipal AuthenticatedUser user,
			@Valid @RequestBody BookRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(bookingService.book(id, user.id(), request.tickets()));
	}

	@GetMapping("/api/bookings/me")
	public ResponseEntity<List<BookingResponse>> myBookings(
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(bookingService.listForUser(user.id()));
	}

	@PostMapping("/api/bookings/{id}/cancel")
	public ResponseEntity<BookingResponse> cancel(
			@PathVariable Long id,
			@AuthenticationPrincipal AuthenticatedUser user) {
		return ResponseEntity.ok(bookingService.cancel(id, user.id()));
	}

}
