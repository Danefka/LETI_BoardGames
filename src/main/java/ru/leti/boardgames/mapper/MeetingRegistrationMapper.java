package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.RegistrationResponse;
import ru.leti.boardgames.entity.MeetingRegistration;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MeetingRegistrationMapper {
    @Mapping(target = "topicId", source = "topic.id")
    @Mapping(target = "userId", source = "user.id")
    RegistrationResponse toResponse(MeetingRegistration registration);
}
