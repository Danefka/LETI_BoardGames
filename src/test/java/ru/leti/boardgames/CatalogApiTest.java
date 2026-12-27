package ru.leti.boardgames;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.Publisher;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WithMockUser(roles = "ADMIN")
class CatalogApiTest extends BaseTest {

    private final List<Long> publisherIds = new ArrayList<>();
    private Long gameId;

    @Test
    @Transactional
    void searchFindsOnlyGamesWhoseTitlesContainTheTermIgnoringCase() throws Exception {
        BoardGame match = games.save(new BoardGame("Ticket to Ride", null, 2, 5));
        games.saveAndFlush(new BoardGame("Azul", null, 2, 4));

        mvc.perform(get("/api/games").param("title", "  KET TO  "))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(match.getId()))
                .andExpect(jsonPath("$[0].title").value("Ticket to Ride"));
        mvc.perform(get("/api/games").param("title", "No matching game"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void missingGameReturnsNotFound() throws Exception {
        mvc.perform(get("/api/games/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void putReplacesAssociationsAndInvalidRequestsLeaveTheGameIntact() throws Exception {
        long originalPublisher = createPublisher();
        long newPublisher = createPublisher();
        ObjectNode request = json.createObjectNode()
                .put("title", "A tile game").put("minPlayers", 2).put("maxPlayers", 4);
        request.putArray("publisherIds").add(originalPublisher);
        request.putArray("genres").add("FAMILY");
        request.putArray("mechanics").add("DICE_ROLLING");
        byte[] created = mvc.perform(post("/api/games").contentType(APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsByteArray();
        gameId = json.readTree(created).required("id").longValue();

        request.putArray("publisherIds").add(newPublisher);
        request.putArray("genres").add("STRATEGY");
        request.putArray("mechanics").add("TILE_PLACEMENT");
        mvc.perform(put("/api/games/{id}", gameId).contentType(APPLICATION_JSON).content(request.toString()))
                .andExpect(status().isOk());

        ObjectNode invalid = request.deepCopy();
        invalid.withArray("genres").addNull();
        mvc.perform(put("/api/games/{id}", gameId).contentType(APPLICATION_JSON).content(invalid.toString()))
                .andExpect(status().isBadRequest());
        invalid = request.deepCopy().put("title", "Invalid change");
        invalid.withArray("publisherIds").add(Long.MAX_VALUE);
        mvc.perform(put("/api/games/{id}", gameId).contentType(APPLICATION_JSON).content(invalid.toString()))
                .andExpect(status().isNotFound());

        byte[] stored = mvc.perform(get("/api/games/{id}", gameId)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        JsonNode saved = json.readTree(stored);
        assertThat(saved.required("title").textValue()).isEqualTo("A tile game");
        assertThat(saved.required("publisherIds").size()).isOne();
        assertThat(saved.required("publisherIds").required(0).longValue()).isEqualTo(newPublisher);
        assertThat(saved.required("genres")).isEqualTo(request.required("genres"));
        assertThat(saved.required("mechanics")).isEqualTo(request.required("mechanics"));
    }

    private long createPublisher() {
        long id = publishers.save(new Publisher("Catalog test " + UUID.randomUUID())).getId();
        publisherIds.add(id);
        return id;
    }

    @AfterEach
    void removeTestData() {
        if (gameId != null) {
            games.deleteById(gameId);
        }
        publishers.deleteAllById(publisherIds);
    }

}
