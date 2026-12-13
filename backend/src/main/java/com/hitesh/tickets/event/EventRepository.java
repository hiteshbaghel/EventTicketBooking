package com.hitesh.tickets.event;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for Event entities. */
public interface EventRepository extends JpaRepository<Event, Long> {

	boolean existsByEventCode(String eventCode);

	boolean existsByEventCodeAndIdNot(String eventCode, Long id);

	List<Event> findAllByStartsAtAfterOrderByStartsAtAsc(Instant now);

}
