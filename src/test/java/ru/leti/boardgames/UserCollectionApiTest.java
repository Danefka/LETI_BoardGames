package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.security.ForumPrincipal;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserCollectionApiTest extends BaseTest {

    @Test
    void concealsPasswordsAndPreservesTheHashWhenThePasswordIsOmitted() throws Exception {
        String password = "Ж".repeat(36);
        String email = "profile@example.test";
        String response = mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "profile", "email", email, "password", password))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).get("id").asLong();
        String userUrl = "/api/users/" + id;
        var owner = user(new ForumPrincipal(id, email, "unused"));
        String oldHash = users.findById(id).orElseThrow().getPasswordHash();
        assertThat(encoder.matches(password, oldHash)).isTrue();

        mvc.perform(put(userUrl).with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "renamed", "email", email))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("renamed"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(users.findById(id).orElseThrow().getPasswordHash()).isEqualTo(oldHash);

        mvc.perform(put(userUrl).with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "rejected", "email", email,
                                "password", password + "a"))))
                .andExpect(status().isBadRequest());
        ForumUser unchanged = users.findById(id).orElseThrow();
        assertThat(unchanged.getUsername()).isEqualTo("renamed");
        assertThat(unchanged.getPasswordHash()).isEqualTo(oldHash);

        mvc.perform(put(userUrl).with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "renamed", "email", email,
                                "password", "replacement"))))
                .andExpect(status().isOk());
        assertThat(encoder.matches("replacement", users.findById(id).orElseThrow().getPasswordHash())).isTrue();
        mvc.perform(delete(userUrl).with(owner)).andExpect(status().isNoContent());
        mvc.perform(get(userUrl).with(owner)).andExpect(status().isNotFound());
    }

    @Test
    void duplicatePostPreservesTheOriginalStatusAndPutChangesIt() throws Exception {
        ForumUser user = users.save(new ForumUser("api_collector", "api_collector@example.test", "test-hash"));
        var owner = user(new ForumPrincipal(user.getId(), user.getEmail(), "unused"));
        BoardGame game = games.save(new BoardGame("Collection test", null, 2, 4));
        String collectionUrl = "/api/users/" + user.getId() + "/collection";
        String entryUrl = collectionUrl + "/" + game.getId();

        mvc.perform(post(collectionUrl).with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("gameId", game.getId(), "status", "OWNED"))))
                .andExpect(status().isCreated());
        mvc.perform(post(collectionUrl).with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("gameId", game.getId(), "status", "FOR_TRADE"))))
                .andExpect(status().isConflict());
        mvc.perform(get(entryUrl).with(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OWNED"));

        mvc.perform(put(entryUrl).with(owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FOR_TRADE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FOR_TRADE"));
        mvc.perform(get(collectionUrl).with(owner).param("status", "FOR_TRADE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gameId").value(game.getId()));
        mvc.perform(get(collectionUrl).with(owner).param("status", "OWNED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mvc.perform(delete(entryUrl).with(owner)).andExpect(status().isNoContent());
        mvc.perform(get(entryUrl).with(owner)).andExpect(status().isNotFound());
        users.deleteById(user.getId());
        games.deleteById(game.getId());
    }
}
