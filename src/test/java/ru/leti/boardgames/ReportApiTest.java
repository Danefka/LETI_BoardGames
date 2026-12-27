package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.CollectionEntry;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.security.ForumPrincipal;

import java.time.Instant;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class ReportApiTest extends BaseTest {

    private ForumPrincipal principal(ForumUser player) {
        return new ForumPrincipal(player.getId(), player.getEmail(), player.getPasswordHash());
    }

    @Test
    void reportsRequireLoginAndValidateLimits() throws Exception {
        mvc.perform(get("/api/reports/schedule")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reports/games?limit=101").with(user("player")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reports/meetings?minSeats=0").with(user("player")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownersAreNotMultipliedByTopics() throws Exception {
        var game = games.save(new BoardGame("Report game", null, 2, 4));
        var host = users.save(new ForumUser("Host", "host@example.org", "hash"));
        var guest = users.save(new ForumUser("Guest", "guest@example.org", "hash"));
        collection.save(new CollectionEntry(host, game, CollectionStatus.OWNED));
        collection.save(new CollectionEntry(guest, game, CollectionStatus.WANT_TO_PLAY));
        topics.save(ForumTopic.question(game, host, "Rules", "How?", Instant.now()));
        topics.saveAndFlush(ForumTopic.discussion(game, guest, "Play", "When?", Instant.now()));
        mvc.perform(get("/api/reports/games?limit=1").with(user(principal(host))))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].gameId").value(game.getId()))
                .andExpect(jsonPath("$[0].owners").value(1))
                .andExpect(jsonPath("$[0].interested").value(1))
                .andExpect(jsonPath("$[0].topicCount").value(2));
    }

    @Test
    void fullMeetingStaysInPersonalScheduleButCancelledMeetingDisappears() throws Exception {
        var game = games.save(new BoardGame("Meeting game", null, 1, 4));
        var host = users.save(new ForumUser("Host", "host@example.org", "hash"));
        var guest = users.save(new ForumUser("Guest", "guest@example.org", "hash"));
        var now = Instant.now();
        var full = topics.save(ForumTopic.invitation(game, host, "Full", "Join", now,
                now.plusSeconds(3600), "Room A", 1));
        var open = topics.save(ForumTopic.invitation(game, guest, "Open", "Join", now,
                now.plusSeconds(7200), "Room B", 3));
        var cancelled = topics.save(ForumTopic.invitation(game, host, "Off", "Join", now,
                now.plusSeconds(8000), "Room C", 4));
        topics.flush();
        cancelled.cancelMeeting(host, now);
        topics.flush();
        mvc.perform(get("/api/reports/meetings?minSeats=2").with(user(principal(host))))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].topicId").value(open.getId()))
                .andExpect(jsonPath("$[0].freeSeats").value(2));
        mvc.perform(get("/api/reports/schedule").with(user(principal(host))))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].topicId").value(full.getId()))
                .andExpect(jsonPath("$[0].freeSeats").value(0));
    }
}
