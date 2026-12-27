package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.PublisherDto;
import ru.leti.boardgames.entity.Publisher;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PublisherMapper {
    PublisherDto.Response toResponse(Publisher publisher);
}
