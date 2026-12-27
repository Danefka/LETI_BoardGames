package ru.leti.boardgames.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ru.leti.boardgames.entity.enums.CollectionStatus;

public record CreateCollectionEntryRequest(@NotNull @Positive Long gameId, @NotNull CollectionStatus status) {
}
