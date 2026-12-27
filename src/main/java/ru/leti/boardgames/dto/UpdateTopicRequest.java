package ru.leti.boardgames.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record UpdateTopicRequest(@NotBlank String title, @NotBlank String body,
                                @Future Instant startsAt, String location, @Positive Integer capacity) {
}
