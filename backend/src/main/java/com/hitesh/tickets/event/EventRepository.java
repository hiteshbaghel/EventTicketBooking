package com.hitesh.tickets.event;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Persistence operations for Event entities. */
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

	boolean existsByEventCode(String eventCode);

	boolean existsByEventCodeAndIdNot(String eventCode, Long id);

	List<Event> findAllByStartsAtAfterOrderByStartsAtAsc(Instant now);

}
