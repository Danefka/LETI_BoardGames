package ru.leti.boardgames;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.CollectionEntryRepository;
import ru.leti.boardgames.repository.ForumMessageRepository;
import ru.leti.boardgames.repository.ForumTopicRepository;
import ru.leti.boardgames.repository.ForumUserRepository;
import ru.leti.boardgames.repository.MeetingRegistrationRepository;
import ru.leti.boardgames.repository.PublisherRepository;
import ru.leti.boardgames.service.ForumContentService;
import ru.leti.boardgames.service.ForumTopicService;
import ru.leti.boardgames.service.ForumUserService;

import javax.sql.DataSource;

@Tag("postgres")
@SpringBootTest(properties = {
        "spring.datasource.url=${BOARDGAMES_TEST_URL:jdbc:postgresql://localhost:5432/boardgames_test}",
        "spring.datasource.username=${BOARDGAMES_TEST_USERNAME:postgres}",
        "spring.datasource.password=${BOARDGAMES_TEST_PASSWORD:}",
        "spring.flyway.default-schema=boardgames_tests",
        "spring.datasource.hikari.schema=boardgames_tests",
        "boardgames.admin.username=",
        "boardgames.admin.email=",
        "boardgames.admin.password="
})
@AutoConfigureMockMvc
public abstract class BaseTest {

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected PasswordEncoder encoder;

    @Autowired protected BoardGameRepository games;
    @Autowired protected PublisherRepository publishers;
    @Autowired protected CollectionEntryRepository collection;
    @Autowired protected ForumUserRepository users;
    @Autowired protected ForumTopicRepository topics;
    @Autowired protected ForumMessageRepository forumMessages;
    @Autowired protected MeetingRegistrationRepository registrations;

    @Autowired protected ForumUserService userService;
    @Autowired protected ForumTopicService topicService;
    @Autowired protected ForumContentService contentService;

    @PersistenceContext protected EntityManager entityManager;
    @Autowired protected TransactionTemplate transactions;
    @Autowired protected DataSource dataSource;
    @Autowired protected JdbcTemplate jdbc;
}
