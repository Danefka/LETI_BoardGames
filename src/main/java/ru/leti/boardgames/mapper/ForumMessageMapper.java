package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.MessageResponse;
import ru.leti.boardgames.entity.ForumMessage;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ForumMessageMapper {
    @Mapping(target = "topicId", source = "topic.id")
    @Mapping(target = "authorId", source = "author.id")
    MessageResponse toResponse(ForumMessage message);
}
