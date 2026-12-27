package ru.leti.boardgames;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.entity.Publisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WithMockUser(roles = "ADMIN")
@Transactional
class PublisherApiTest extends BaseTest {

    @Test
    void publisherCanBeCreatedRenamedAndDeletedAtItsLocation() throws Exception {
        var created = mvc.perform(post("/api/publishers").contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Next Move\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Next Move"))
                .andReturn().getResponse();
        long id = json.readTree(created.getContentAsByteArray()).required("id").longValue();
        String path = "/api/publishers/" + id;
        assertThat(created.getHeader("Location")).endsWith(path);

        mvc.perform(put(path).contentType(APPLICATION_JSON).content("{\"name\":\"Next Move Games\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(path))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Next Move Games"));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void aDuplicatePublisherNameReturnsConflict() throws Exception {
        publishers.saveAndFlush(new Publisher("Days of Wonder"));

        mvc.perform(post("/api/publishers").contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Days of Wonder\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
