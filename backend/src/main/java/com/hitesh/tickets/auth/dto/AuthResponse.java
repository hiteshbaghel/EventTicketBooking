package com.hitesh.tickets.auth.dto;

import com.hitesh.tickets.auth.Role;

public record AuthResponse(String token, String name, String email, Role role) {
}
