package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
@Sql("/report-fixture.sql")
class ReportAccessTest extends BaseTest {

    @Test
    void playerSeesReportsAndPersonalScheduleButCannotManageTheCatalog() throws Exception {
        String player = signIn("player03@example.org", "USER");
        mvc.perform(get("/api/games").header(AUTHORIZATION, player))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/games?limit=1").header(AUTHORIZATION, player))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].owners").value(2));
        mvc.perform(get("/api/reports/meetings").header(AUTHORIZATION, player))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].freeSeats").value(2));
        mvc.perform(get("/api/reports/schedule").header(AUTHORIZATION, player))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].freeSeats").value(0));
    }

    @Test
    void adminSeesTheCatalogAndOnlyTheirOwnMeetings() throws Exception {
        String admin = signIn("player01@example.org", "ADMIN");
        mvc.perform(get("/api/games").header(AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/reports/schedule").header(AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].topicId").value(1));
    }

    private String signIn(String email, String role) throws Exception {
        var credentials = Map.of("email", email, "password", "BoardDemo2026!");
        var result = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(credentials)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value(role)).andReturn();
        return "Bearer " + json.readTree(result.getResponse().getContentAsByteArray()).required("accessToken").asText();
    }
}
