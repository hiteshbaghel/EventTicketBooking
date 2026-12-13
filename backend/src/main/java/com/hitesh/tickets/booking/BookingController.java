package com.hitesh.tickets.booking;

import com.hitesh.tickets.auth.AuthenticatedUser;
import com.hitesh.tickets.booking.dto.BookRequest;
import com.hitesh.tickets.booking.dto.BookingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

}
