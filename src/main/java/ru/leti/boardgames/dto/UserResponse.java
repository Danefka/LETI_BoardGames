package ru.leti.boardgames.dto;

import ru.leti.boardgames.entity.enums.UserRole;

import java.time.Instant;

public record UserResponse(Long id, String username, String email, Instant createdAt, UserRole role) {
}
