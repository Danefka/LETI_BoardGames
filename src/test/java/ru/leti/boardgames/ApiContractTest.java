package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiContractTest extends BaseTest {

    @Test
    void publicDocumentationDescribesEveryOperationAndBothRegistrationOutcomes() throws Exception {
        var response = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk()).andReturn().getResponse();
        var paths = json.readTree(response.getContentAsByteArray()).required("paths");
        paths.forEach(path -> path.forEach(operation ->
                assertThat(operation.path("summary").asText())
                        .as(operation.path("operationId").asText()).isNotBlank()));
        var outcomes = paths.required("/api/topics/{topicId}/registrations/{userId}")
                .required("put").required("responses");
        assertThat(outcomes.has("200")).isTrue();
        assertThat(outcomes.has("201")).isTrue();
    }

    @Test
    @WithMockUser
    void invalidQueryParametersIdentifyTheFieldToCorrect() throws Exception {
        mvc.perform(get("/api/reports/games?limit=101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.limit").isNotEmpty());
        mvc.perform(get("/api/reports/meetings?minSeats=abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.minSeats").isNotEmpty());
        mvc.perform(get("/api/topics/open-invitations"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.gameId").isNotEmpty());
    }

    @Test
    @Transactional
    @WithMockUser(roles = "ADMIN")
    void anOrdinalCannotSilentlySelectAGameGenre() throws Exception {
        long before = games.count();
        mvc.perform(post("/api/games").contentType(APPLICATION_JSON).content("""
                {"title":"Numeric genre","minPlayers":1,"maxPlayers":4,"genres":[1]}
                """))
                .andExpect(status().isBadRequest());
        assertThat(games.count()).isEqualTo(before);
    }
}
