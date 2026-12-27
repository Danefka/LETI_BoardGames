package ru.leti.boardgames.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ru.leti.boardgames.entity.enums.GameGenre;
import ru.leti.boardgames.entity.enums.GameMechanic;

import java.util.Set;

public final class BoardGameDto {
    private BoardGameDto() {
    }

    @Schema(name = "BoardGameRequest", example = """
            {"title":"Путь к маяку","description":"Игра о морских путешествиях",
             "minPlayers":2,"maxPlayers":4,"publisherIds":[],
             "genres":["FAMILY"],"mechanics":["TILE_PLACEMENT"]}
            """)
    public record Request(
            @NotBlank String title,
            String description,
            @NotNull @Positive Integer minPlayers,
            @NotNull @Positive Integer maxPlayers,
            Set<@NotNull @Positive Long> publisherIds,
            Set<@NotNull GameGenre> genres,
            Set<@NotNull GameMechanic> mechanics
    ) {
        public Request {
            publisherIds = publisherIds == null ? Set.of() : publisherIds;
            genres = genres == null ? Set.of() : genres;
            mechanics = mechanics == null ? Set.of() : mechanics;
        }
    }

    @Schema(name = "BoardGameResponse")
    public record Response(long id, String title, String description, int minPlayers, int maxPlayers,
                           Set<Long> publisherIds, Set<GameGenre> genres, Set<GameMechanic> mechanics) {
        public Response {
            publisherIds = Set.copyOf(publisherIds);
            genres = Set.copyOf(genres);
            mechanics = Set.copyOf(mechanics);
        }
    }
}
