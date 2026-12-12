package com.hitesh.tickets.common;

/** Standard JSON error payload returned by all failed API responses. */
public record ApiError(int status, String message, String requestId) {
}
