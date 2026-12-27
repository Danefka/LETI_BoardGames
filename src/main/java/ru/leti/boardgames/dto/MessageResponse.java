package ru.leti.boardgames.dto;

import java.time.Instant;

public record MessageResponse(long id, long topicId, long authorId, String body, Instant createdAt, boolean accepted) {
}
