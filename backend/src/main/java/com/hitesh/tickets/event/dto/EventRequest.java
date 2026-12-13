package com.hitesh.tickets.event.dto;

import com.hitesh.tickets.event.EventCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/** Validated payload for creating or updating an event. */
public record EventRequest(
		@NotBlank @Size(max = 30) String eventCode,
		@NotBlank @Size(max = 150) String name,
		@NotBlank @Size(max = 150) String venue,
		@NotNull EventCategory category,
		@NotNull Instant startsAt,
		@NotNull @DecimalMin("0.00") BigDecimal price,
		@Min(0) int seatsAvailable) {
}
