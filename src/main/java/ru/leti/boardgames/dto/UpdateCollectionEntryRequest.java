package ru.leti.boardgames.dto;

import jakarta.validation.constraints.NotNull;
import ru.leti.boardgames.entity.enums.CollectionStatus;

public record UpdateCollectionEntryRequest(@NotNull CollectionStatus status) {
}
