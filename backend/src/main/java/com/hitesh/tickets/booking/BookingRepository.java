package com.hitesh.tickets.booking;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence operations for Booking entities. */
public interface BookingRepository extends JpaRepository<Booking, Long> {

	@Query("SELECT b FROM Booking b JOIN FETCH b.event WHERE b.user.id = :userId ORDER BY b.bookedAt DESC, b.id DESC")
	List<Booking> findAllByUserIdWithEvent(@Param("userId") Long userId);

	/** Acquires a row-level FOR UPDATE lock so concurrent cancellations cannot double-return seats. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT b FROM Booking b WHERE b.id = :id")
	Optional<Booking> findByIdForUpdate(@Param("id") Long id);

}
