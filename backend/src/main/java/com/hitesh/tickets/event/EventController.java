package com.hitesh.tickets.event;

import com.hitesh.tickets.event.dto.AddSeatsRequest;
import com.hitesh.tickets.event.dto.EventRequest;
import com.hitesh.tickets.event.dto.EventResponse;
import com.hitesh.tickets.event.dto.EventSearchFilter;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Exposes event listing for logged-in users and event management for admins. */
@RestController
@RequestMapping("/api/events")
public class EventController {

	private final EventService eventService;

	public EventController(EventService eventService) {
		this.eventService = eventService;
	}

	@GetMapping
	public ResponseEntity<List<EventResponse>> list() {
		return ResponseEntity.ok(eventService.listUpcoming());
	}

	@GetMapping("/search")
	public ResponseEntity<List<EventResponse>> search(
			@RequestParam(required = false) String name,
			@RequestParam(required = false) String venue,
			@RequestParam(required = false) EventCategory category,
			@RequestParam(required = false) Instant from,
			@RequestParam(required = false) Instant to,
			@RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice) {
		return ResponseEntity.ok(eventService.search(
			new EventSearchFilter(name, venue, category, from, to, minPrice, maxPrice)));
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(eventService.create(request));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<EventResponse> update(
			@PathVariable Long id, @Valid @RequestBody EventRequest request) {
		return ResponseEntity.ok(eventService.update(id, request));
	}

	@PostMapping("/{id}/add-seats")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<EventResponse> addSeats(
			@PathVariable Long id, @Valid @RequestBody AddSeatsRequest request) {
		return ResponseEntity.ok(eventService.addSeats(id, request.seats()));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		eventService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
