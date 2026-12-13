package com.hitesh.tickets.booking;

import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for Booking entities. */
public interface BookingRepository extends JpaRepository<Booking, Long> {
}
