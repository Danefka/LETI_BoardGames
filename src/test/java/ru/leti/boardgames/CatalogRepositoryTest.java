package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.CollectionEntry;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.Publisher;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.entity.key.CollectionEntryId;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class CatalogRepositoryTest extends BaseTest {

    @Test
    void searchesTheCatalogByTitleAndPublisher() {
        Publisher publisher = publishers.save(new Publisher("First publisher"));
        Publisher partner = publishers.save(new Publisher("Second publisher"));
        BoardGame boardGame = new BoardGame("Forest Paths", "Build trails", 2, 4);
        boardGame.addPublisher(publisher);
        boardGame.addPublisher(partner);
        games.save(boardGame);
        games.saveAndFlush(new BoardGame("Island", "Explore an island", 2, 5));
        entityManager.clear();

        assertThat(games.findByTitleContainingIgnoreCase("rEsT")).extracting(BoardGame::getId)
                .containsExactly(boardGame.getId());
        assertThat(publishers.findByName("Second publisher")).get().extracting(Publisher::getId)
                .isEqualTo(partner.getId());
        assertThat(games.findByPublishersId(partner.getId())).extracting(BoardGame::getId)
                .containsExactly(boardGame.getId());
    }

    @Test
    void filtersAndUpdatesASingleCollectionEntryByItsCompositeKey() {
        ForumUser player = users.save(new ForumUser("catalog_player", "player@example.test", "test-hash"));
        ForumUser other = users.save(new ForumUser("catalog_other", "other@example.test", "test-hash"));
        BoardGame game = games.save(new BoardGame("Forest Paths", "Build trails", 2, 4));
        BoardGame secondGame = games.save(new BoardGame("Island", "Explore an island", 2, 5));
        CollectionEntryId key = new CollectionEntryId(player.getId(), game.getId());
        collection.save(new CollectionEntry(player, game, CollectionStatus.WANT_TO_BUY));
        collection.save(new CollectionEntry(player, secondGame, CollectionStatus.OWNED));
        collection.saveAndFlush(new CollectionEntry(other, game, CollectionStatus.WANT_TO_BUY));
        entityManager.clear();

        assertThat(users.findByEmail("player@example.test")).get().extracting(ForumUser::getId)
                .isEqualTo(player.getId());
        assertThat(collection.findByUserId(player.getId())).extracting(entry -> entry.getGame().getId())
                .containsExactlyInAnyOrder(game.getId(), secondGame.getId());
        assertThat(collection.findByUserIdAndStatus(player.getId(), CollectionStatus.WANT_TO_BUY))
                .singleElement().satisfies(entry -> {
                    assertThat(entry.getUser().getId()).isEqualTo(player.getId());
                    assertThat(entry.getGame().getId()).isEqualTo(game.getId());
                });

        CollectionEntry entry = collection.findById(key).orElseThrow();
        entry.changeStatus(CollectionStatus.FOR_SALE);
        collection.saveAndFlush(entry);
        entityManager.clear();
        assertThat(collection.findById(key)).get().extracting(CollectionEntry::getStatus)
                .isEqualTo(CollectionStatus.FOR_SALE);
        assertThat(collection.findByUserIdAndStatus(player.getId(), CollectionStatus.WANT_TO_BUY)).isEmpty();
        collection.deleteById(key);
        collection.flush();
        assertThat(collection.findById(key)).isEmpty();
        assertThat(collection.existsById(new CollectionEntryId(other.getId(), game.getId()))).isTrue();
    }
}
