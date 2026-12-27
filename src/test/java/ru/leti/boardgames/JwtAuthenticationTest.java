package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.CreateUserRequest;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.security.ForumPrincipal;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class JwtAuthenticationTest extends BaseTest {

    @Test
    void credentialsIssueAJwtWithoutCreatingASession() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").with(user("reader").roles("GUEST")))
                .andExpect(status().isForbidden());

        String email = "session@example.test";
        String password = "session-password";
        var created = mvc.perform(post("/api/users").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "session", "email", email, "password", password))))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        long id = json.readTree(created.getContentAsByteArray()).required("id").longValue();

        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", email, "password", "wrong"))))
                .andExpect(status().isUnauthorized());
        var login = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(id))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();
        assertThat(login.getRequest().getSession(false)).isNull();
        assertThat(login.getResponse().getCookies()).isEmpty();
        String token = json.readTree(login.getResponse().getContentAsByteArray()).required("accessToken").asText();
        mvc.perform(get("/api/users").header(AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk());
        int signatureStart = token.lastIndexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, signatureStart) + replacement + token.substring(signatureStart + 1);
        mvc.perform(get("/api/users").header(AUTHORIZATION, "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deletingAnAccountInvalidatesItsTokens() throws Exception {
        String password = "session-password";
        String email = "departing@example.test";
        var account = mvc.perform(post("/api/users").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "departing", "email", email, "password", password))))
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(account.getResponse().getContentAsByteArray()).required("id").longValue();
        byte[] credentials = json.writeValueAsBytes(Map.of("email", email, "password", password));
        String first = signIn(credentials);
        String second = signIn(credentials);

        mvc.perform(delete("/api/users/{id}", id).header(AUTHORIZATION, "Bearer " + first))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/users").header(AUTHORIZATION, "Bearer " + second)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(credentials))
                .andExpect(status().isUnauthorized());

        String nextEmail = "arriving@example.test";
        mvc.perform(post("/api/users").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "arriving", "email", nextEmail, "password", password))))
                .andExpect(status().isCreated());
        signIn(json.writeValueAsBytes(Map.of("email", nextEmail, "password", password)));
    }

    @Test
    void onlyAdminsCanPromoteUsersAndAccessTheCatalog() throws Exception {
        byte[] adminCredentials = json.writeValueAsBytes(Map.of("email", "admin@example.test", "password", "admin-password"));
        userService.createInitialAdmin(new CreateUserRequest("admin", "admin@example.test", "admin-password"));
        String admin = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(adminCredentials))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String adminToken = json.readTree(admin).required("accessToken").asText();

        var registered = mvc.perform(post("/api/users").contentType(APPLICATION_JSON)
                        .content("""
                                {"username":"candidate","email":"candidate@example.test",
                                 "password":"candidate-password","role":"ADMIN"}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER")).andReturn();
        long id = json.readTree(registered.getResponse().getContentAsByteArray()).required("id").longValue();
        String candidate = signIn(json.writeValueAsBytes(Map.of(
                "email", "candidate@example.test", "password", "candidate-password")));
        String promotionPath = "/api/users/" + id + "/admin";

        mvc.perform(get("/api/users").header(AUTHORIZATION, "Bearer " + candidate))
                .andExpect(status().isOk());
        mvc.perform(put(promotionPath).header(AUTHORIZATION, "Bearer " + candidate))
                .andExpect(status().isForbidden());
        Map<String, String> catalogRequests = Map.of(
                "/api/publishers", "{\"name\":\"Admin Publisher\"}",
                "/api/games", """
                        {"title":"Admin Game","minPlayers":2,"maxPlayers":4,
                         "publisherIds":[],"genres":[],"mechanics":[]}
                        """);
        for (var entry : catalogRequests.entrySet()) {
            String path = entry.getKey();
            String body = entry.getValue();
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(post(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header(AUTHORIZATION, "Bearer " + candidate))
                    .andExpect(status().isForbidden());
            mvc.perform(post(path).header(AUTHORIZATION, "Bearer " + candidate)
                            .contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
            mvc.perform(put(path + "/{id}", 1).header(AUTHORIZATION, "Bearer " + candidate)
                            .contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
            for (HttpMethod method : new HttpMethod[]{HttpMethod.GET, HttpMethod.DELETE}) {
                mvc.perform(request(method, path + "/{id}", 1).header(AUTHORIZATION, "Bearer " + candidate))
                        .andExpect(status().isForbidden());
            }
        }

        mvc.perform(put(promotionPath).header(AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
        for (var entry : catalogRequests.entrySet()) {
            mvc.perform(post(entry.getKey()).header(AUTHORIZATION, "Bearer " + candidate)
                            .contentType(APPLICATION_JSON).content(entry.getValue()))
                    .andExpect(status().isCreated());
        }
    }

    private String signIn(byte[] credentials) throws Exception {
        var login = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(credentials))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(login.getResponse().getContentAsByteArray()).required("accessToken").asText();
    }

    @Test
    void aUserCannotChangeAnotherProfileOrActAsAnotherAuthor() throws Exception {
        ForumUser owner = users.save(new ForumUser("topic-owner", "owner@example.test", "unused"));
        ForumUser reader = users.save(new ForumUser("topic-reader", "reader@example.test", "unused"));
        BoardGame game = games.save(new BoardGame("Parks", null, 1, 5));
        ForumTopic topic = topics.save(ForumTopic.question(game, owner, "Setup", "How many cards?", Instant.now()));
        var asReader = user(new ForumPrincipal(reader.getId(), reader.getEmail(), "unused"));

        mvc.perform(put("/api/users/{id}", owner.getId()).with(asReader).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "changed", "email", "changed@example.test"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/topics").with(asReader).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("gameId", game.getId(), "authorId", owner.getId(),
                                "type", "QUESTION", "title", "Setup", "body", "How many cards?"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/topics/{id}/cancel", topic.getId()).with(asReader)
                        .param("actorId", owner.getId().toString()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/topics/{id}", topic.getId()).with(asReader))
                .andExpect(status().isForbidden());
        assertThat(topics.existsById(topic.getId())).isTrue();
        assertThat(users.findById(owner.getId()).orElseThrow().getUsername()).isEqualTo("topic-owner");
    }
}
