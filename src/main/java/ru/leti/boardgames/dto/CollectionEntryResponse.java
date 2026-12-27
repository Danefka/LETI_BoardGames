package ru.leti.boardgames.dto;

import ru.leti.boardgames.entity.enums.CollectionStatus;

public record CollectionEntryResponse(Long userId, Long gameId, CollectionStatus status) {
}
