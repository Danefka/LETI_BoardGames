package ru.leti.boardgames.service;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ru.leti.boardgames.dto.BoardGameDto;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.Publisher;
import ru.leti.boardgames.entity.enums.GameGenre;
import ru.leti.boardgames.entity.enums.GameMechanic;
import ru.leti.boardgames.mapper.BoardGameMapper;
import ru.leti.boardgames.mapper.PublisherMapper;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.PublisherRepository;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {
    @Mock private BoardGameRepository games;
    @Mock private PublisherRepository publishers;
    @Spy private BoardGameMapper gameMapper = Mappers.getMapper(BoardGameMapper.class);
    @Spy private PublisherMapper publisherMapper = Mappers.getMapper(PublisherMapper.class);
    @InjectMocks private CatalogService catalog;

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void returnsTheWholeCatalogWhenTitleIsAbsentOrBlank(String title) {
        when(games.findAll()).thenReturn(List.of(game(1L, "Azul"), game(2L, "Carcassonne")));

        assertThat(catalog.listGames(title)).extracting(BoardGameDto.Response::title)
                .containsExactlyInAnyOrder("Azul", "Carcassonne");
    }

    @Test
    void trimsTheSearchTermAndReturnsGameClassifications() {
        BoardGame match = game(18L, "Azul");
        match.addGenre(GameGenre.FAMILY);
        match.addMechanic(GameMechanic.TILE_PLACEMENT);
        when(games.findByTitleContainingIgnoreCase("zu")).thenReturn(List.of(match));

        assertThat(catalog.listGames("  zu  ")).containsExactly(new BoardGameDto.Response(
                18L, "Azul", null, 2, 4, Set.of(), Set.of(GameGenre.FAMILY), Set.of(GameMechanic.TILE_PLACEMENT)));
    }

    @Test
    void doesNotCreateAGameWhenOnlySomePublishersExist() {
        Publisher known = new Publisher("Next Move");
        ReflectionTestUtils.setField(known, "id", 12L);
        var request = new BoardGameDto.Request("Azul", null, 2, 4, Set.of(12L, 77L), Set.of(), Set.of());
        when(publishers.findAllById(request.publisherIds())).thenReturn(List.of(known));

        assertThatThrownBy(() -> catalog.createGame(request))
                .isInstanceOf(EntityNotFoundException.class).hasMessageContaining("77");
        verify(games, never()).save(any(BoardGame.class));
    }

    private BoardGame game(long id, String title) {
        var game = new BoardGame(title, null, 2, 4);
        ReflectionTestUtils.setField(game, "id", id);
        return game;
    }
}
