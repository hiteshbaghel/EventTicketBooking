package com.hitesh.tickets.booking;

import com.hitesh.tickets.auth.User;
import com.hitesh.tickets.common.ConflictException;
import com.hitesh.tickets.event.Event;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/** JPA entity mapped to the Flyway-managed bookings table. */
@Entity
@Table(name = "bookings")
public class Booking {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "event_id", nullable = false)
	private Event event;

	@Column(nullable = false)
	private int tickets;

	@Column(name = "total_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal totalPrice;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private BookingStatus status;

	@Column(name = "booked_at", nullable = false)
	private Instant bookedAt;

	@Column(name = "cancelled_at")
	private Instant cancelledAt;

	protected Booking() {
	}

	private Booking(
			User user,
			Event event,
			int tickets,
			BigDecimal totalPrice,
			BookingStatus status,
			Instant bookedAt) {
		this.user = user;
		this.event = event;
		this.tickets = tickets;
		this.totalPrice = totalPrice;
		this.status = status;
		this.bookedAt = bookedAt;
	}

	/** Creates a confirmed booking snapshotting totalPrice at the event's current price. */
	public static Booking confirm(User user, Event event, int tickets, Instant bookedAt) {
		BigDecimal snapshotTotal = event.getPrice()
			.multiply(BigDecimal.valueOf(tickets))
			.setScale(2, RoundingMode.HALF_UP);
		return new Booking(user, event, tickets, snapshotTotal, BookingStatus.CONFIRMED, bookedAt);
	}

	/** Cancels a confirmed booking before the event starts; rejects duplicate cancellations. */
	public void cancel(Instant now) {
		if (this.status == BookingStatus.CANCELLED) {
			throw new ConflictException("Booking is already cancelled");
		}
		if (!this.event.getStartsAt().isAfter(now)) {
			throw new ConflictException("Cannot cancel a booking after the event has started");
		}
		this.status = BookingStatus.CANCELLED;
		this.cancelledAt = now;
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public Event getEvent() {
		return event;
	}

	public int getTickets() {
		return tickets;
	}

	public BigDecimal getTotalPrice() {
		return totalPrice;
	}

	public BookingStatus getStatus() {
		return status;
	}

	public Instant getBookedAt() {
		return bookedAt;
	}

	public Instant getCancelledAt() {
		return cancelledAt;
	}

}
