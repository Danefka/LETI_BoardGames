package ru.leti.boardgames.dto;

import java.time.Instant;

public record MeetingSummary(long topicId, long gameId, String gameTitle, Instant startsAt,
                             String location, int capacity, long registered, long freeSeats) {}
