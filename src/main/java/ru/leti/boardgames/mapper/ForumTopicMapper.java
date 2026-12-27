package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.TopicResponse;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.enums.TopicType;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ForumTopicMapper {
    @Mapping(target = "gameId", source = "game.id")
    @Mapping(target = "authorId", source = "author.id")
    @Mapping(target = "availableSeats", source = "topic", qualifiedByName = "availableSeats")
    TopicResponse toResponse(ForumTopic topic);

    @Named("availableSeats")
    default Integer availableSeats(ForumTopic topic) {
        if (topic.getType() != TopicType.INVITATION) {
            return null;
        }
        return topic.getStartsAt().isAfter(Instant.now()) ? topic.getAvailableSeats() : 0;
    }
}
