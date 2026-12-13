package com.hitesh.tickets.event.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Validated payload for adding seats to an existing event. */
public record AddSeatsRequest(@NotNull @Min(1) Integer seats) {
}
