package ru.leti.boardgames.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateMessageRequest(@NotNull @Positive Long authorId, @NotBlank String body) {
}
