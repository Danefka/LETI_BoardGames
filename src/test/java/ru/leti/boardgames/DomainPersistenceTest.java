package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.CollectionEntry;
import ru.leti.boardgames.entity.ForumMessage;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.Publisher;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.entity.enums.GameGenre;
import ru.leti.boardgames.entity.enums.GameMechanic;
import ru.leti.boardgames.entity.key.CollectionEntryId;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class DomainPersistenceTest extends BaseTest {

    @Test
    void persistsGameCollectionQuestionAndMeeting() {
        ForumUser host = new ForumUser("test_host", "host@example.test", "test-host-hash");
        ForumUser guest = new ForumUser("test_guest", "guest@example.test", "test-guest-hash");
        entityManager.persist(host);
        entityManager.persist(guest);

        Publisher publisher = new Publisher("Test publisher");
        Publisher localPublisher = new Publisher("Local publisher");
        entityManager.persist(publisher);
        entityManager.persist(localPublisher);
        BoardGame game = new BoardGame("Carcassonne", "Build a medieval landscape", 2, 5);
        game.addPublisher(publisher);
        game.addPublisher(localPublisher);
        game.addGenre(GameGenre.STRATEGY);
        game.addGenre(GameGenre.FAMILY);
        game.addMechanic(GameMechanic.TILE_PLACEMENT);
        game.addMechanic(GameMechanic.AREA_CONTROL);
        entityManager.persist(game);
        entityManager.persist(new CollectionEntry(host, game, CollectionStatus.WANT_TO_PLAY));

        Instant createdAt = Instant.now();
        ForumTopic question = ForumTopic.question(game, host, "Scoring roads",
                "When is a road complete?", createdAt);
        ForumMessage reply = question.addMessage(guest, "When both ends are closed.", createdAt.plusSeconds(10));
        question.acceptAnswer(host, reply);
        entityManager.persist(question);

        ForumTopic meeting = ForumTopic.invitation(game, host, "Saturday game",
                "Join a two-player session.", createdAt, createdAt.plusSeconds(3600), "Club", 2);
        meeting.register(guest, createdAt.plusSeconds(20));
        entityManager.persist(meeting);
        flushAndClear();

        BoardGame savedGame = entityManager.find(BoardGame.class, game.getId());
        assertThat(savedGame.getPublishers()).extracting(Publisher::getName)
                .containsExactlyInAnyOrder("Test publisher", "Local publisher");
        assertThat(savedGame.getGenres()).containsExactlyInAnyOrder(GameGenre.FAMILY, GameGenre.STRATEGY);
        assertThat(savedGame.getMechanics()).containsExactlyInAnyOrder(GameMechanic.TILE_PLACEMENT, GameMechanic.AREA_CONTROL);
        assertThat(jdbc.queryForList("select cast(genre as varchar) from game_genres where game_id = ?",
                String.class, game.getId())).containsExactlyInAnyOrder("family", "strategy");
        assertThat(jdbc.queryForList("select cast(mechanic as varchar) from game_mechanics where game_id = ?",
                String.class, game.getId())).containsExactlyInAnyOrder("tile_placement", "area_control");
        savedGame.removeGenre(GameGenre.FAMILY);
        savedGame.removeMechanic(GameMechanic.AREA_CONTROL);

        CollectionEntryId entryId = new CollectionEntryId(host.getId(), game.getId());
        CollectionEntry savedEntry = entityManager.find(CollectionEntry.class, entryId);
        assertThat(savedEntry.getStatus()).isEqualTo(CollectionStatus.WANT_TO_PLAY);
        savedEntry.changeStatus(CollectionStatus.OWNED);

        ForumTopic savedQuestion = entityManager.find(ForumTopic.class, question.getId());
        assertThat(savedQuestion.getMessages()).singleElement().satisfies(message -> {
            assertThat(message.getId()).isEqualTo(reply.getId());
            assertThat(message.isAccepted()).isTrue();
        });

        ForumTopic savedMeeting = entityManager.find(ForumTopic.class, meeting.getId());
        assertThat(savedMeeting.getRegistrations()).extracting(registration -> registration.getUser().getId())
                .containsExactlyInAnyOrder(host.getId(), guest.getId());
        assertThat(savedMeeting.getAvailableSeats()).isZero();
        savedMeeting.withdraw(entityManager.find(ForumUser.class, guest.getId()), createdAt.plusSeconds(30));
        flushAndClear();

        BoardGame updatedGame = entityManager.find(BoardGame.class, game.getId());
        assertThat(updatedGame.getGenres()).containsExactly(GameGenre.STRATEGY);
        assertThat(updatedGame.getMechanics()).containsExactly(GameMechanic.TILE_PLACEMENT);
        assertThat(entityManager.find(CollectionEntry.class, entryId).getStatus()).isEqualTo(CollectionStatus.OWNED);
        assertThat(jdbc.queryForObject(
                "select cast(status as varchar) from collection_entries where user_id = ? and game_id = ?",
                String.class, host.getId(), game.getId())).isEqualTo("owned");
        ForumTopic reopenedMeeting = entityManager.find(ForumTopic.class, meeting.getId());
        assertThat(reopenedMeeting.getRegistrations()).extracting(registration -> registration.getUser().getId())
                .containsExactly(host.getId());
        assertThat(reopenedMeeting.getAvailableSeats()).isOne();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
