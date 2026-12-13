package com.hitesh.tickets.event;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence operations for Event entities. */
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

	boolean existsByEventCode(String eventCode);

	boolean existsByEventCodeAndIdNot(String eventCode, Long id);

	List<Event> findAllByStartsAtAfterOrderByStartsAtAsc(Instant now);

	/** Acquires a row-level FOR UPDATE lock so concurrent bookings serialize on seat counts. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT e FROM Event e WHERE e.id = :id")
	Optional<Event> findByIdForUpdate(@Param("id") Long id);

}
