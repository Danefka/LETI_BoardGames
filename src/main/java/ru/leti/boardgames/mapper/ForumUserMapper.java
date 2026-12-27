package ru.leti.boardgames.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import ru.leti.boardgames.dto.UserResponse;
import ru.leti.boardgames.entity.ForumUser;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ForumUserMapper {
    UserResponse toResponse(ForumUser user);
}
