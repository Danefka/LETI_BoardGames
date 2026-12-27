package ru.leti.boardgames.dto;

import java.time.Instant;

public record RegistrationResponse(long topicId, long userId, Instant registeredAt) {
}
