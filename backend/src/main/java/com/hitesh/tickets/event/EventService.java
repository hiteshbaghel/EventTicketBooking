package com.hitesh.tickets.event;

import com.hitesh.tickets.audit.AuditService;
import com.hitesh.tickets.common.BadRequestException;
import com.hitesh.tickets.common.ConflictException;
import com.hitesh.tickets.common.NotFoundException;
import com.hitesh.tickets.event.dto.EventRequest;
import com.hitesh.tickets.event.dto.EventResponse;
import com.hitesh.tickets.event.dto.EventSearchFilter;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for creating, listing, updating, and deleting events. */
@Service
public class EventService {

	private final EventRepository eventRepository;
	private final AuditService auditService;
	private final Clock clock;

	public EventService(EventRepository eventRepository, AuditService auditService, Clock clock) {
		this.eventRepository = eventRepository;
		this.auditService = auditService;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<EventResponse> listUpcoming() {
		return eventRepository.findAllByStartsAtAfterOrderByStartsAtAsc(clock.instant()).stream()
			.map(EventResponse::from)
			.toList();
	}

	/** Searches upcoming events using composable JPA Specifications after range validation. */
	@Transactional(readOnly = true)
	public List<EventResponse> search(EventSearchFilter filter) {
		if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
			throw new BadRequestException("'from' must not be after 'to'");
		}
		if (filter.minPrice() != null
				&& filter.maxPrice() != null
				&& filter.minPrice().compareTo(filter.maxPrice()) > 0) {
			throw new BadRequestException("'minPrice' must not exceed 'maxPrice'");
		}
		return eventRepository.findAll(
				EventSpecifications.from(filter, clock.instant()),
				Sort.by(Sort.Direction.ASC, "startsAt"))
			.stream()
			.map(EventResponse::from)
			.toList();
	}

	@Transactional
	public EventResponse create(EventRequest request) {
		String code = normalizeCode(request.eventCode());
		if (eventRepository.existsByEventCode(code)) {
			throw new ConflictException("Event code already exists");
		}
		Event event = new Event(
			code,
			request.name().trim(),
			request.venue().trim(),
			request.category(),
			request.startsAt(),
			request.price(),
			request.seatsAvailable(),
			clock.instant());
		Event saved = eventRepository.save(event);
		auditService.record("EVENT_CREATE", "EVENT", saved.getId(), "eventCode=" + saved.getEventCode());
		return EventResponse.from(saved);
	}

	@Transactional
	public EventResponse update(Long id, EventRequest request) {
		Event event = eventRepository.findById(id)
			.orElseThrow(() -> new NotFoundException("Event not found"));
		String code = normalizeCode(request.eventCode());
		if (eventRepository.existsByEventCodeAndIdNot(code, id)) {
			throw new ConflictException("Event code already exists");
		}
		event.updateDetails(
			code,
			request.name().trim(),
			request.venue().trim(),
			request.category(),
			request.startsAt(),
			request.price(),
			request.seatsAvailable(),
			clock.instant());
		auditService.record("EVENT_UPDATE", "EVENT", event.getId(), "eventCode=" + event.getEventCode());
		return EventResponse.from(event);
	}

	@Transactional
	public EventResponse addSeats(Long id, int seats) {
		Event event = eventRepository.findByIdForUpdate(id)
			.orElseThrow(() -> new NotFoundException("Event not found"));
		event.addSeats(seats, clock.instant());
		auditService.record(
			"EVENT_ADD_SEATS",
			"EVENT",
			event.getId(),
			"addedSeats=" + seats + ",seatsAvailable=" + event.getSeatsAvailable());
		return EventResponse.from(event);
	}

	@Transactional
	public void delete(Long id) {
		Event event = eventRepository.findById(id)
			.orElseThrow(() -> new NotFoundException("Event not found"));
		eventRepository.delete(event);
		auditService.record("EVENT_DELETE", "EVENT", id, "eventCode=" + event.getEventCode());
	}

	private String normalizeCode(String rawCode) {
		// Store uppercase so case-only duplicates are rejected consistently.
		return rawCode.trim().toUpperCase(Locale.ROOT);
	}

}
