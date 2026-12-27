package ru.leti.boardgames;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.security.ForumPrincipal;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class ForumApiTest extends BaseTest {

    private BoardGame game;
    private ForumUser host;
    private ForumUser player;
    private RequestPostProcessor asHost;
    private RequestPostProcessor asPlayer;

    @BeforeEach
    void setUp() throws Exception {
        game = games.save(new BoardGame("Tile trails", null, 2, 4));
        host = users.save(new ForumUser("forum-api-host", "forum-api-host@example.test", "unused"));
        player = users.save(new ForumUser("forum-api-player", "forum-api-player@example.test", "unused"));
        asHost = user(new ForumPrincipal(host.getId(), host.getEmail(), "unused"));
        asPlayer = user(new ForumPrincipal(player.getId(), player.getEmail(), "unused"));
    }

    @Test
    void aQuestionAuthorCanAcceptAnotherPlayersReply() throws Exception {
        long topicId = createTopic(Map.of("gameId", game.getId(), "authorId", host.getId(), "type", "QUESTION",
                "title", "Scoring", "body", "When do we score a tile?"));
        String messages = "/api/topics/" + topicId + "/messages";
        var reply = mvc.perform(post(messages).with(asPlayer).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("authorId", player.getId(), "body", "At the end of the turn."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted").value(false))
                .andReturn().getResponse();
        long replyId = json.readTree(reply.getContentAsByteArray()).required("id").asLong();

        mvc.perform(put(messages + "/" + replyId).with(asHost).contentType(APPLICATION_JSON)
                        .content("{\"body\":\"Replaced by another author\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/topics/{id}/accepted-answer/{replyId}", topicId, replyId)
                        .with(asHost).param("actorId", host.getId().toString()))
                .andExpect(status().isNoContent());
        reloadFromDatabase();
        mvc.perform(get(messages + "/" + replyId).with(asPlayer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId").value(player.getId()))
                .andExpect(jsonPath("$.body").value("At the end of the turn."))
                .andExpect(jsonPath("$.accepted").value(true));
    }

    @Test
    void bookingTheLastSeatHidesTheInvitationUntilThePlayerWithdraws() throws Exception {
        long topicId = createTopic(Map.of("type", "INVITATION", "gameId", game.getId(), "authorId", host.getId(),
                "title", "Saturday game", "body", "Join the table", "capacity", 2, "location", "Club",
                "startsAt", Instant.now().plus(1, ChronoUnit.DAYS).toString()));
        String registration = "/api/topics/" + topicId + "/registrations/" + player.getId();
        String openInvitations = "/api/topics/open-invitations";
        mvc.perform(get(openInvitations).with(asPlayer).param("gameId", game.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(topicId))
                .andExpect(jsonPath("$[0].availableSeats").value(1));

        mvc.perform(put(registration).with(asPlayer))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(registration)))
                .andExpect(jsonPath("$.userId").value(player.getId()));
        reloadFromDatabase();
        mvc.perform(put(registration).with(asPlayer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topicId").value(topicId));
        mvc.perform(get(openInvitations).with(asHost).param("gameId", game.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mvc.perform(delete(registration).with(asPlayer)).andExpect(status().isNoContent());
        reloadFromDatabase();
        mvc.perform(get(registration).with(asPlayer)).andExpect(status().isNotFound());
        mvc.perform(get(openInvitations).with(asPlayer).param("gameId", game.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(topicId))
                .andExpect(jsonPath("$[0].availableSeats").value(1));
    }

    @Test
    void anInvitationWithoutMeetingDetailsIsRejectedAndDoesNotAppearInTheForum() throws Exception {
        mvc.perform(post("/api/topics").with(asHost).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("type", "INVITATION", "authorId", host.getId(),
                                "gameId", game.getId(), "title", "Open table", "body", "Join us"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.meetingDetailsValid").exists());
        mvc.perform(get("/api/topics").with(asPlayer).param("gameId", game.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    private long createTopic(Map<String, Object> fields) throws Exception {
        var response = mvc.perform(post("/api/topics").with(asHost).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(fields)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse();
        long id = json.readTree(response.getContentAsByteArray()).required("id").asLong();
        reloadFromDatabase();
        return id;
    }

    private void reloadFromDatabase() {
        entityManager.flush();
        entityManager.clear();
    }
}
