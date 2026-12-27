package ru.leti.boardgames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumMessage;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.key.MeetingRegistrationId;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class ForumRepositoryTest extends BaseTest {

    private final Instant created = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final Instant cutoff = created.plus(3, ChronoUnit.HOURS);

    private BoardGame game;
    private ForumUser host;
    private ForumUser guest;

    @BeforeEach
    void createGameAndPlayers() {
        game = games.save(new BoardGame("Azul", "Tile drafting", 2, 4));
        host = users.save(new ForumUser("repo_host", "repo-host@example.test", "host-hash"));
        guest = users.save(new ForumUser("repo_guest", "repo-guest@example.test", "guest-hash"));
    }

    @Test
    void openInvitationsRequireAnotherSeatAndAFutureStartForTheRequestedGame() {
        Instant firstStart = cutoff.plusSeconds(3600);
        ForumTopic later = topics.save(invitation(game, "Evening session", cutoff.plusSeconds(7200)));
        ForumTopic first = topics.save(invitation(game, "First afternoon table", firstStart));
        ForumTopic second = topics.save(invitation(game, "Second afternoon table", firstStart));

        ForumTopic full = invitation(game, "Full table", firstStart);
        full.register(guest, created.plusSeconds(60));
        topics.save(full);
        ForumTopic cancelled = topics.saveAndFlush(invitation(game, "Cancelled table", firstStart));
        cancelled.cancelMeeting(host, created.plusSeconds(60));
        topics.save(invitation(game, "Started earlier", cutoff.minusSeconds(1)));
        topics.save(invitation(game, "Starting now", cutoff));
        topics.save(ForumTopic.discussion(game, host, "Strategy", "How do you open?", created));
        BoardGame otherGame = games.save(new BoardGame("Hive", "Place your insects", 2, 2));
        topics.save(invitation(otherGame, "Different game", firstStart));
        topics.flush();

        assertThat(topics.findOpenInvitations(game.getId(), cutoff)).extracting(ForumTopic::getId)
                .containsExactly(first.getId(), second.getId(), later.getId());
    }

    @Test
    void gameTopicsAndTopicMessagesUseTheirRespectiveChronologicalOrder() {
        Instant recent = created.plusSeconds(300);
        ForumTopic question = ForumTopic.question(game, host, "Scoring", "How are ties scored?", recent);
        ForumMessage late = question.addMessage(host, "Thanks!", recent.plusSeconds(60));
        ForumMessage first = question.addMessage(guest, "Check the rules.", recent.plusSeconds(30));
        ForumMessage second = question.addMessage(host, "Which page?", recent.plusSeconds(30));
        topics.save(question);

        ForumTopic old = topics.save(ForumTopic.discussion(game, host, "Introductions", "Hello", created));
        ForumTopic tied = ForumTopic.discussion(game, host, "Variants", "Share a variant", recent);
        tied.addMessage(guest, "For another thread", recent);
        topics.save(tied);
        BoardGame otherGame = games.save(new BoardGame("Patchwork", "Sew a quilt", 2, 2));
        topics.saveAndFlush(ForumTopic.discussion(otherGame, host, "Other board", "Hello", recent));

        assertThat(topics.findByGameIdOrderByCreatedAtDescIdDesc(game.getId())).extracting(ForumTopic::getId)
                .containsExactly(tied.getId(), question.getId(), old.getId());
        assertThat(forumMessages.findByTopicIdOrderByCreatedAtAscIdAsc(question.getId())).extracting(ForumMessage::getId)
                .containsExactly(first.getId(), second.getId(), late.getId());
    }

    @Test
    void guestListIsOrderedByRegistrationTimeAndThenByUserId() {
        var other = users.save(new ForumUser("another_guest", "another@example.test", "hash"));
        var last = users.save(new ForumUser("last_guest", "last@example.test", "hash"));
        var meeting = ForumTopic.invitation(game, host, "Afternoon", "Join us", created, cutoff, "Hall", 4);
        meeting.register(last, created.plusSeconds(60));
        meeting.register(other, created.plusSeconds(30));
        meeting.register(guest, created.plusSeconds(30));
        topics.saveAndFlush(meeting);
        entityManager.clear();

        assertThat(topicService.registrations(meeting.getId())).extracting(entry -> entry.userId())
                .containsExactly(host.getId(), guest.getId(), other.getId(), last.getId());
    }

    @Test
    void registrationsBelongToOnePlayerAndAreOrderedBySignupTime() {
        ForumTopic recent = invitation(game, "Recently joined", cutoff);
        recent.register(guest, created.plusSeconds(600));
        topics.save(recent);
        ForumTopic earlier = invitation(game, "Joined earlier", cutoff);
        earlier.register(guest, created.plusSeconds(300));
        topics.save(earlier);
        ForumTopic hostOnly = topics.saveAndFlush(invitation(game, "Not joined", cutoff));

        assertThat(registrations.findByUserIdOrderByRegisteredAtDesc(guest.getId()))
                .extracting(entry -> entry.getTopic().getId())
                .containsExactly(recent.getId(), earlier.getId());
        assertThat(registrations.findById(new MeetingRegistrationId(recent.getId(), guest.getId())))
                .get().satisfies(entry -> assertThat(entry.getRegisteredAt()).isEqualTo(created.plusSeconds(600)));
        assertThat(registrations.findById(new MeetingRegistrationId(hostOnly.getId(), guest.getId()))).isEmpty();
    }

    private ForumTopic invitation(BoardGame boardGame, String title, Instant startsAt) {
        return ForumTopic.invitation(boardGame, host, title, "Two-player game", created, startsAt, "Club", 2);
    }
}
