package ru.leti.boardgames.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateMessageRequest(@NotBlank String body) {
}
