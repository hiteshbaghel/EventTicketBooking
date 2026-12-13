package com.hitesh.tickets.event;

import com.hitesh.tickets.event.dto.EventSearchFilter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Composable JPA Specifications for filtering upcoming events without altering core query logic. */
public final class EventSpecifications {

	private EventSpecifications() {
	}

	public static Specification<Event> from(EventSearchFilter filter, Instant now) {
		// Always restrict search results to upcoming events.
		Specification<Event> spec = isUpcoming(now);
		if (hasText(filter.name())) {
			spec = spec.and(containsIgnoreCase("name", filter.name()));
		}
		if (hasText(filter.venue())) {
			spec = spec.and(containsIgnoreCase("venue", filter.venue()));
		}
		if (filter.category() != null) {
			spec = spec.and(hasCategory(filter.category()));
		}
		if (filter.from() != null) {
			spec = spec.and(startsAtGte(filter.from()));
		}
		if (filter.to() != null) {
			spec = spec.and(startsAtLte(filter.to()));
		}
		if (filter.minPrice() != null) {
			spec = spec.and(priceGte(filter.minPrice()));
		}
		if (filter.maxPrice() != null) {
			spec = spec.and(priceLte(filter.maxPrice()));
		}
		return spec;
	}

	private static Specification<Event> isUpcoming(Instant now) {
		return (root, query, cb) -> cb.greaterThan(root.get("startsAt"), now);
	}

	private static Specification<Event> containsIgnoreCase(String field, String raw) {
		String pattern = "%" + raw.trim().toLowerCase(Locale.ROOT) + "%";
		return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern);
	}

	private static Specification<Event> hasCategory(EventCategory category) {
		return (root, query, cb) -> cb.equal(root.get("category"), category);
	}

	private static Specification<Event> startsAtGte(Instant from) {
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startsAt"), from);
	}

	private static Specification<Event> startsAtLte(Instant to) {
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("startsAt"), to);
	}

	private static Specification<Event> priceGte(BigDecimal minPrice) {
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
	}

	private static Specification<Event> priceLte(BigDecimal maxPrice) {
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

}
