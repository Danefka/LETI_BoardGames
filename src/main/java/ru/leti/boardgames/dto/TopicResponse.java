package ru.leti.boardgames.dto;

import ru.leti.boardgames.entity.enums.MeetingStatus;
import ru.leti.boardgames.entity.enums.TopicType;

import java.time.Instant;

public record TopicResponse(
        long id, long gameId, long authorId, TopicType type, String title, String body, Instant createdAt,
        Instant startsAt, String location, Integer capacity, MeetingStatus meetingStatus, Integer availableSeats) {
}
