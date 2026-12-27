package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.BoardGameDto;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.Publisher;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BoardGameMapper {
    @Mapping(target = "publisherIds", source = "publishers")
    BoardGameDto.Response toResponse(BoardGame game);

    default Long publisherId(Publisher publisher) {
        return publisher.getId();
    }
}
