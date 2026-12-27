package ru.leti.boardgames.dto;

public record LoginResponse(long userId, String email, String role, String accessToken) {
}
