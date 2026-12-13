package com.hitesh.tickets.event;

import com.hitesh.tickets.common.BadRequestException;
import com.hitesh.tickets.common.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** JPA entity mapped to the Flyway-managed events table. */
@Entity
@Table(name = "events")
public class Event {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "event_code", nullable = false, unique = true, length = 30)
	private String eventCode;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(nullable = false, length = 150)
	private String venue;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EventCategory category;

	@Column(name = "starts_at", nullable = false)
	private Instant startsAt;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(name = "seats_available", nullable = false)
	private int seatsAvailable;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Event() {
	}

	public Event(
			String eventCode,
			String name,
			String venue,
			EventCategory category,
			Instant startsAt,
			BigDecimal price,
			int seatsAvailable,
			Instant now) {
		this.eventCode = eventCode;
		this.name = name;
		this.venue = venue;
		this.category = category;
		this.startsAt = startsAt;
		this.price = price;
		this.seatsAvailable = seatsAvailable;
		this.createdAt = now;
		this.updatedAt = now;
	}

	/** Applies admin edits to event metadata and refreshes updatedAt. */
	public void updateDetails(
			String eventCode,
			String name,
			String venue,
			EventCategory category,
			Instant startsAt,
			BigDecimal price,
			int seatsAvailable,
			Instant now) {
		this.eventCode = eventCode;
		this.name = name;
		this.venue = venue;
		this.category = category;
		this.startsAt = startsAt;
		this.price = price;
		this.seatsAvailable = seatsAvailable;
		this.updatedAt = now;
	}

	/** Reserves seats atomically after verifying event start time and remaining capacity. */
	public void reserve(int tickets, Instant now) {
		if (!startsAt.isAfter(now)) {
			throw new ConflictException("Cannot book a past or started event");
		}
		if (tickets < 1) {
			throw new BadRequestException("Tickets must be at least 1");
		}
		if (tickets > seatsAvailable) {
			throw new ConflictException("Not enough seats available");
		}
		this.seatsAvailable -= tickets;
		this.updatedAt = now;
	}

	/** Increases available seats for admin additions or booking cancellations. */
	public void addSeats(int seats, Instant now) {
		if (seats < 1) {
			throw new BadRequestException("Seats must be at least 1");
		}
		this.seatsAvailable += seats;
		this.updatedAt = now;
	}

	public Long getId() {
		return id;
	}

	public String getEventCode() {
		return eventCode;
	}

	public String getName() {
		return name;
	}

	public String getVenue() {
		return venue;
	}

	public EventCategory getCategory() {
		return category;
	}

	public Instant getStartsAt() {
		return startsAt;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public int getSeatsAvailable() {
		return seatsAvailable;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

}
