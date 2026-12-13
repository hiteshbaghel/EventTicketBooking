package com.hitesh.tickets.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Validated payload for booking tickets on an event. */
public record BookRequest(@NotNull @Min(1) Integer tickets) {
}
