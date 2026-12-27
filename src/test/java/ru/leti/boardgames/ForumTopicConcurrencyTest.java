package ru.leti.boardgames;

import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.MeetingRegistration;
import ru.leti.boardgames.entity.key.MeetingRegistrationId;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ForumTopicConcurrencyTest extends BaseTest {

    @Test
    void twoUsersCompetingForOneSeatLeaveExactlyOneRegistration() throws Exception {
        Fixture fixture = transactions.execute(status -> createFixture());
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        try {
            Future<Attempt> first = pool.submit(() -> attempt(fixture.topicId(), fixture.firstGuest(), start));
            Future<Attempt> second = pool.submit(() -> attempt(fixture.topicId(), fixture.secondGuest(), start));
            List<Attempt> attempts = List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertThat(attempts).extracting(Attempt::registered).containsExactlyInAnyOrder(true, false);
            long winner = attempts.stream().filter(Attempt::registered).findFirst().orElseThrow().userId();
            long loser = winner == fixture.firstGuest() ? fixture.secondGuest() : fixture.firstGuest();
            Instant after = Instant.now().plusMillis(1);

            transactions.executeWithoutResult(status -> {
                ForumTopic saved = entityManager.find(ForumTopic.class, fixture.topicId());
                assertThat(saved.getAvailableSeats()).isZero();
                assertThat(saved.getRegistrations()).extracting(entry -> entry.getUser().getId())
                        .containsExactlyInAnyOrder(fixture.hostId(), winner);
                MeetingRegistration entry = entityManager.find(MeetingRegistration.class,
                        new MeetingRegistrationId(fixture.topicId(), winner));
                assertThat(entry.getRegisteredAt()).isBetween(before, after);
                assertThat(entityManager.find(MeetingRegistration.class,
                        new MeetingRegistrationId(fixture.topicId(), loser))).isNull();
            });
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(15, TimeUnit.SECONDS);
            transactions.executeWithoutResult(status -> removeFixture(fixture));
        }
    }

    private Attempt attempt(long topicId, long userId, CyclicBarrier start) {
        try {
            transactions.executeWithoutResult(status -> {
                try {
                    start.await(10, TimeUnit.SECONDS);
                } catch (Exception failure) {
                    throw new AssertionError("Both transactions must reach the start", failure);
                }
                topicService.register(topicId, userId);
                ForumTopic topic = entityManager.find(ForumTopic.class, topicId);
                assertThat(entityManager.getLockMode(topic)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
            });
            return new Attempt(userId, true);
        } catch (IllegalStateException full) {
            assertThat(full).hasMessage("Meeting is full");
            return new Attempt(userId, false);
        }
    }

    private Fixture createFixture() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        ForumUser host = createUser("host_" + suffix);
        ForumUser first = createUser("first_" + suffix);
        ForumUser second = createUser("second_" + suffix);
        BoardGame game = new BoardGame("Two-player game", "Concurrency test", 2, 2);
        entityManager.persist(game);
        Instant now = Instant.now();
        ForumTopic topic = ForumTopic.invitation(game, host, "Two seats", "Host takes the first seat",
                now, now.plusSeconds(3600), "Club", 2);
        entityManager.persist(topic);
        return new Fixture(topic.getId(), game.getId(), host.getId(), first.getId(), second.getId());
    }

    private ForumUser createUser(String name) {
        ForumUser user = new ForumUser(name, name + "@example.test", "test-hash");
        entityManager.persist(user);
        return user;
    }

    private void removeFixture(Fixture fixture) {
        entityManager.remove(entityManager.find(ForumTopic.class, fixture.topicId()));
        entityManager.flush();
        entityManager.remove(entityManager.find(BoardGame.class, fixture.gameId()));
        for (long userId : List.of(fixture.hostId(), fixture.firstGuest(), fixture.secondGuest())) {
            entityManager.remove(entityManager.find(ForumUser.class, userId));
        }
    }

    private record Fixture(long topicId, long gameId, long hostId, long firstGuest, long secondGuest) {}
    private record Attempt(long userId, boolean registered) {}
}
