package ru.leti.boardgames;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.Publisher;
import ru.leti.boardgames.entity.enums.GameGenre;
import ru.leti.boardgames.entity.enums.GameMechanic;
import ru.leti.boardgames.service.CatalogService;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class BatchLoadingTest extends BaseTest {
    @Autowired private CatalogService catalog;

    @Test
    void listingGamesFetchesEachAssociationInOneBatch() {
        var publisher = publishers.save(new Publisher("Batch publisher"));
        for (int i = 1; i <= 12; i++) {
            var game = new BoardGame("Batch game " + i, null, 2, 4);
            game.addPublisher(publisher);
            game.addGenre(GameGenre.FAMILY);
            game.addMechanic(GameMechanic.TILE_PLACEMENT);
            games.save(game);
        }
        entityManager.flush();
        entityManager.clear();

        var stats = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        boolean wasEnabled = stats.isStatisticsEnabled();
        stats.setStatisticsEnabled(true);
        try {
            long before = stats.getPrepareStatementCount();
            var results = catalog.listGames("Batch game");
            assertThat(results).hasSize(12).allSatisfy(game -> {
                assertThat(game.publisherIds()).containsExactly(publisher.getId());
                assertThat(game.genres()).containsExactly(GameGenre.FAMILY);
                assertThat(game.mechanics()).containsExactly(GameMechanic.TILE_PLACEMENT);
            });
            // One select for the games and at most one for each of the three collections.
            assertThat(stats.getPrepareStatementCount() - before).isBetween(1L, 4L);
        } finally {
            stats.setStatisticsEnabled(wasEnabled);
        }
    }
}
