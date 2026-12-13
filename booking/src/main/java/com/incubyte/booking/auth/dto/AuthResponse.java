package com.incubyte.booking.auth.dto;

public record AuthResponse(String tokenType, String accessToken, String email, String role) {}
