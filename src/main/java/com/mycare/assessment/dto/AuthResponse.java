package com.mycare.assessment.dto;

public record AuthResponse(String token, Long userId, String fullName, String email) {
}
