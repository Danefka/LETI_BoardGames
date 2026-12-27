package ru.leti.boardgames.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.leti.boardgames.dto.CollectionEntryResponse;
import ru.leti.boardgames.dto.CreateCollectionEntryRequest;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.CollectionEntry;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.entity.key.CollectionEntryId;
import ru.leti.boardgames.mapper.CollectionEntryMapper;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.CollectionEntryRepository;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CollectionEntryServiceTest {
    @Mock private CollectionEntryRepository entries;
    @Mock private ForumUserRepository users;
    @Mock private BoardGameRepository games;
    @Mock private EntityManager entityManager;
    @Spy private CollectionEntryMapper entryMapper = Mappers.getMapper(CollectionEntryMapper.class);
    @InjectMocks private CollectionEntryService service;

    @Test
    void updatingACollectionReplacesTheStatusOfTheSameGame() {
        ForumUser owner = mock(ForumUser.class);
        BoardGame game = mock(BoardGame.class);
        when(owner.getId()).thenReturn(3L);
        when(game.getId()).thenReturn(5L);
        var entry = new CollectionEntry(owner, game, CollectionStatus.WANT_TO_BUY);
        when(entries.findById(new CollectionEntryId(3L, 5L))).thenReturn(Optional.of(entry));

        var updated = service.update(3L, 5L, CollectionStatus.OWNED);

        assertThat(updated).isEqualTo(new CollectionEntryResponse(3L, 5L, CollectionStatus.OWNED));
        assertThat(entry.getStatus()).isEqualTo(CollectionStatus.OWNED);
    }

    @Test
    void creatingAnExistingEntryDoesNotAddASecondStatus() {
        when(entityManager.find(ForumUser.class, 3L, LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(mock(ForumUser.class));
        when(games.findById(5L)).thenReturn(Optional.of(mock(BoardGame.class)));
        when(entries.existsById(new CollectionEntryId(3L, 5L))).thenReturn(true);
        var request = new CreateCollectionEntryRequest(5L, CollectionStatus.FOR_SALE);

        assertThatThrownBy(() -> service.create(3L, request)).isInstanceOf(IllegalStateException.class);
        verify(entityManager, never()).persist(any());
    }

    @Test
    void listingAnUnknownPlayerReportsAMissingCollectionOwner() {
        when(users.existsById(3L)).thenReturn(false);

        assertThatThrownBy(() -> service.list(3L, CollectionStatus.OWNED))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
