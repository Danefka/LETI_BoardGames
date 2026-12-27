package ru.leti.boardgames.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ru.leti.boardgames.entity.enums.TopicType;

import java.time.Instant;

@Schema(description = "Для приглашения (INVITATION) укажите будущую дату startsAt, место location и число мест capacity. "
        + "Для вопроса или обсуждения опустите эти три поля. Используйте ID существующей игры и автора.",
        example = """
                {"gameId": 1, "authorId": 1, "type": "QUESTION", "title": "Подготовка к партии",
                 "body": "Сколько карт получает каждый игрок в начале партии?"}
                """)
public record CreateTopicRequest(
        @NotNull @Positive Long gameId,
        @NotNull @Positive Long authorId,
        @NotNull TopicType type,
        @NotBlank String title,
        @NotBlank String body,
        @Future Instant startsAt,
        String location,
        @Positive Integer capacity) {

    @Schema(hidden = true)
    @AssertTrue(message = "Supply startsAt, location and capacity for invitations only")
    public boolean isMeetingDetailsValid() {
        if (type == TopicType.INVITATION) {
            return startsAt != null && location != null && !location.isBlank() && capacity != null;
        }
        return startsAt == null && location == null && capacity == null;
    }
}
