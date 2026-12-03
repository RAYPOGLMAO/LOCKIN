package com.lockin.model;

public record ProfileUpdateRequest(
        String username,
        String email,
        String currentPassword,
        String newPassword) {
}
