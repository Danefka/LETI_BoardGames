package ru.leti.boardgames.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class PublisherDto {
    private PublisherDto() {
    }

    @Schema(name = "PublisherRequest")
    public record Request(@NotBlank String name) {
    }

    @Schema(name = "PublisherResponse")
    public record Response(long id, String name) {
    }
}
