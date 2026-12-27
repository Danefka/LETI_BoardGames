package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.CollectionEntryResponse;
import ru.leti.boardgames.entity.CollectionEntry;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CollectionEntryMapper {
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "gameId", source = "game.id")
    CollectionEntryResponse toResponse(CollectionEntry entry);
}
