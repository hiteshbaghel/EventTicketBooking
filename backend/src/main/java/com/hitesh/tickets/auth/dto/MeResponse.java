package com.hitesh.tickets.auth.dto;

import com.hitesh.tickets.auth.Role;

/** Authenticated user profile returned by GET /api/auth/me. */
public record MeResponse(Long id, String email, Role role) {
}
